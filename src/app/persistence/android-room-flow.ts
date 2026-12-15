/**
 * Android Room akışları (Stage 3 facade üzerinden).
 *
 * Kurallar:
 * - Bu modül Browser Storage'a hiç dokunmaz. Okuma/yazma yalnızca verilen
 *   Stage 3 okuyucu/yazıcısı ve profil oluşturucu üzerinden yapılır.
 * - Tek doğruluk kaynağı gerçek Room `profiles` tablosudur. Stage 3 `profiles`
 *   JSON kaydı yalnızca uyumluluk aynasıdır; profil yalnızca JSON yazılarak
 *   oluşturulmuş sayılmaz.
 * - Okuma hatası ile "Room'da profil yok" durumu ayrılır. Okuma hatası
 *   fırlatılır; çağıran taraf mevcut durumu korur ve yazımları kapatır.
 * - Room'da hiç profil yoksa ilk kurulum kabul edilir ve varsayılan profil
 *   gerçek Room satırıyla oluşturulur.
 */

import type {
  FavoriteActorInfo,
  Preferences,
  Profile,
  SavedItem,
} from '../../core/cinetrack-core.ts';
import { isNativeAndroid, type Stage3Group } from '../../services/native-android.ts';
import { hasLegacyProfileDataForAndroid, loadLegacyActiveProfileId, loadLegacyProfilesForAndroid } from '../profile-storage.ts';

export interface Stage3RecordLike<T> {
  key: string;
  payload: T;
}

type RecoveryGroup = 'savedItems' | 'preferences' | 'favoriteActors' | 'tombstones';

const ROOM_GROUPS: readonly RecoveryGroup[] = [
  'savedItems',
  'preferences',
  'favoriteActors',
  'tombstones',
];

export type Stage3ReadFn = <T = unknown>(
  group: Stage3Group,
  scopeId: string,
) => Promise<Stage3RecordLike<T>[]>;

export type Stage3WriteFn = (
  group: Stage3Group,
  scopeId: string,
  records: readonly { key: string; payload: unknown }[],
) => Promise<unknown>;

export type RoomProfileHydration =
  | { status: 'loaded'; profiles: Profile[]; activeProfileId: string }
  | { status: 'empty' }
  /**
   * Profil JSON aynası var ama gerçek Room satırları yok ya da eski sürümün
   * profilleri Room'da eksik. `legacyProfileIds` yalnızca bu eski profillerin
   * kayıtlarının yazılacağını belirtir; dolu Room verisi ezilmez.
   */
  | {
      status: 'needs-registration';
      profiles: Profile[];
      activeProfileId: string;
      legacyProfileIds?: string[];
      /** Yalnızca kurtarılması gereken grup kayıtları; dolu Room grupları yazılmaz. */
      legacyRecords?: RoomRecordWrite[];
      /** Gerçek Room profil satırı eksik olup yalnızca satırı yeniden oluşturulacak profiller. */
      missingProfileIds?: string[];
    };

/** Eski sürümün WebView profil kaynağı (salt okunur). */
export interface LegacyProfileSource {
  hasData(): boolean;
  load(): Profile[];
  activeProfileId(profiles: Profile[]): string;
}

function androidLegacyProfileSource(): LegacyProfileSource | null {
  if (!isNativeAndroid()) return null;
  return {
    hasData: hasLegacyProfileDataForAndroid,
    load: loadLegacyProfilesForAndroid,
    activeProfileId: loadLegacyActiveProfileId,
  };
}

export interface RoomProfileView {
  items: SavedItem[];
  preferences: Preferences;
  favoriteActors: FavoriteActorInfo[];
  deletedKeys: Record<string, string>;
}

export type ProfileViewFn = (profileId: string) => Promise<RoomProfileView>;

function findPayload<T>(rows: Stage3RecordLike<T>[], key: string): T | undefined {
  return rows.find((row) => row && row.key === key)?.payload;
}

function emptyPreferences(): Preferences {
  return { disliked: [], providers: [], mood: '', reminders: false, notified: [] };
}

function assertProfileId(profileId: string): void {
  if (typeof profileId !== 'string' || !/^[A-Za-z0-9_-]{1,100}$/.test(profileId)) {
    throw new Error('Android profil kimliği geçersiz.');
  }
}

function isProfileNotFoundError(error: unknown): boolean {
  return Boolean(
    error &&
      typeof error === 'object' &&
      (error as { code?: unknown }).code === 'PROFILE_NOT_FOUND',
  );
}

function hasMeaningfulPreferences(preferences: Preferences | undefined): boolean {
  if (!preferences) return false;
  return (
    (preferences.disliked?.length || 0) > 0 ||
    (preferences.hidden?.length || 0) > 0 ||
    (preferences.providers?.length || 0) > 0 ||
    Boolean(preferences.mood) ||
    Boolean(preferences.reminders) ||
    (preferences.notified?.length || 0) > 0
  );
}

/**
 * Profil kaydı ile profil kapsamlı grup kayıtlarını birleştirir. Grup kayıtları
 * (savedItems, preferences, favoriteActors, tombstones) esastır.
 */
function mergeRoomView(profile: Profile, view: RoomProfileView): Profile {
  const preferences = hasMeaningfulPreferences(view.preferences)
    ? view.preferences
    : profile.preferences ?? view.preferences;
  const deletedKeys =
    Object.keys(view.deletedKeys).length > 0 ? view.deletedKeys : profile.deleted_keys;
  return {
    ...profile,
    items: view.items,
    preferences,
    favoriteActors: view.favoriteActors,
    ...(deletedKeys && Object.keys(deletedKeys).length > 0
      ? { deleted_keys: deletedKeys }
      : {}),
  };
}

async function readProfileSnapshot(read: Stage3ReadFn): Promise<RoomProfileHydration> {
  const profileRows = await read<Profile[]>('profiles', 'global');
  const activeRows = await read<string>('activeProfile', 'global');
  const storedProfiles = findPayload(profileRows, 'profiles');
  if (!Array.isArray(storedProfiles) || storedProfiles.length === 0) {
    return { status: 'empty' };
  }
  // Yinelenen kimlikler tekilleştirilir; aynı profil için ikinci satır yazılmaz.
  const profiles = dedupeProfiles(storedProfiles);
  if (profiles.length === 0) {
    return { status: 'empty' };
  }
  const storedActive = findPayload(activeRows, 'activeProfile');
  const activeProfileId =
    typeof storedActive === 'string' && profiles.some((profile) => profile.id === storedActive)
      ? storedActive
      : profiles[0].id;
  return { status: 'loaded', profiles, activeProfileId };
}

/**
 * Açılış hidrasyonu.
 *
 * - Okuma hatası fırlatılır; çağıran fail-closed davranır.
 * - Hiç profil yoksa `empty` (ilk kurulum).
 * - Profiller var ama gerçek Room satırları yoksa `needs-registration`.
 * - Her profilin savedItems/preferences/favoriteActors/tombstones grupları da
 *   Room'dan okunur; açılış ile profil değiştirme aynı kuralı kullanır.
 */
export async function loadRoomProfileHydration(
  read: Stage3ReadFn,
  readView?: ProfileViewFn,
  legacySource: LegacyProfileSource | null = androidLegacyProfileSource(),
): Promise<RoomProfileHydration> {
  const snapshot = await readProfileSnapshot(read);
  if (snapshot.status === 'empty') {
    // Yükseltme uyumluluğu: Room profil tablosu boşsa eski APK'nın WebView
    // profil anlık görüntüsü yalnızca okunur ve kayıt için yukarı iletilir.
    if (legacySource?.hasData()) {
      const profiles = dedupeProfiles(legacySource.load());
      const activeProfileId = legacySource.activeProfileId(profiles);
      if (profiles.length > 0 && profiles.some((profile) => profile.id === activeProfileId)) {
        return {
          status: 'needs-registration',
          profiles,
          activeProfileId,
          legacyProfileIds: profiles.map((profile) => profile.id),
        };
      }
    }
    return snapshot;
  }
  if (!readView) return snapshot;
  // PROFILE_NOT_FOUND profil bazında ele alınır: bir profilin okuma hatası
  // diğer profillerin görünümlerini düşürmez. PROFILE_NOT_FOUND dışındaki her
  // okuma hatası fırlar (fail-closed).
  const states: ProfileRoomState[] = [];
  for (const profile of snapshot.profiles) {
    states.push(await readProfileRoomState(read, readView, profile.id));
  }

  const legacyRecovery = planLegacyRecovery(snapshot.profiles, states, legacySource);
  if (legacyRecovery) {
    return {
      status: 'needs-registration',
      profiles: legacyRecovery.profiles,
      activeProfileId: snapshot.activeProfileId,
      legacyProfileIds: legacyRecovery.recoveredProfileIds,
      legacyRecords: legacyRecovery.records,
      ...(legacyRecovery.missingProfileIds.length > 0
        ? { missingProfileIds: legacyRecovery.missingProfileIds }
        : {}),
    };
  }

  return {
    status: 'loaded',
    profiles: snapshot.profiles.map((profile, index) => mergeRoomView(profile, states[index].view)),
    activeProfileId: snapshot.activeProfileId,
  };
}

interface LegacyRecoveryPlan {
  /** Room'a yazılacak tam profil listesi; kimlikler benzersizdir. */
  profiles: Profile[];
  /** Kayıtları eski sürüm verisiyle doldurulacak profil kimlikleri. */
  recoveredProfileIds: string[];
  /** Gerçek Room profil satırı eksik olduğu tespit edilen profiller. */
  missingProfileIds: string[];
  /** Yalnızca eksik/boş olan ve eski kaynakta anlamlı veri bulunan grup kayıtları. */
  records: RoomRecordWrite[];
}

interface ProfileRoomState {
  view: RoomProfileView;
  profileMissing: boolean;
}

/**
 * Profil görünümünü okur. Yalnızca PROFILE_NOT_FOUND bu profilin gerçek Room
 * satırının eksik olduğunu gösterir; bu durumda profil bazlı grup okumasıyla
 * mevcut Stage 3 grupları korunur. Diğer tüm okuma hataları fırlatılır.
 */
async function readProfileRoomState(
  read: Stage3ReadFn,
  readView: ProfileViewFn,
  profileId: string,
): Promise<ProfileRoomState> {
  try {
    return { view: await readView(profileId), profileMissing: false };
  } catch (error) {
    if (!isProfileNotFoundError(error)) throw error;
    return { view: await readTolerantProfileView(read, profileId), profileMissing: true };
  }
}

function hasMeaningfulItems(items: SavedItem[] | undefined): boolean {
  return Array.isArray(items) && items.length > 0;
}

function hasMeaningfulFavoriteActors(favoriteActors: FavoriteActorInfo[] | undefined): boolean {
  return Array.isArray(favoriteActors) && favoriteActors.length > 0;
}

function hasMeaningfulDeletedKeys(deletedKeys: Record<string, string> | undefined): boolean {
  return Boolean(
    deletedKeys &&
      typeof deletedKeys === 'object' &&
      !Array.isArray(deletedKeys) &&
      Object.keys(deletedKeys).length > 0,
  );
}

function groupRecord(group: RecoveryGroup, profileId: string, payload: unknown): RoomRecordWrite {
  return { group, scopeId: profileId, key: group, payload };
}

/** Kimliğe göre ilk kaydı tutar; yinelenen kimlikler listeye girmez. */
function dedupeProfiles(profiles: readonly Profile[]): Profile[] {
  const seen = new Set<string>();
  const result: Profile[] = [];
  for (const profile of profiles) {
    if (!profile || typeof profile.id !== 'string' || seen.has(profile.id)) continue;
    seen.add(profile.id);
    result.push(profile);
  }
  return result;
}

/**
 * Room dolu olsa bile eski sürümün profilleri, tek tek veri grupları veya bir
 * profilin gerçek Room satırı eksik kalabilir.
 *
 * Her profil ve her veri grubu (savedItems, preferences, favoriteActors,
 * tombstones) bağımsız değerlendirilir:
 * - Gerçek Room satırı eksik olsa bile mevcut okunabilen Stage 3 grupları korunur.
 * - Room'da aynı grup doluysa korunur, üzerine yazılmaz ve yazılmaz.
 * - Yalnızca boş/eksik grupta anlamlı kaynak verisi varsa o grup kurtarılır.
 * - Eksik satırlı profilde kaynak olarak eski sürüm profili, yoksa profil JSON
 *   aynası kullanılır; dolu Room grupları hiçbir koşulda ezilmez.
 * - Room'da hiç profil yoksa eski profiller eklenir ve başlangıç grupları yazılır.
 * - Mevcut profilin ad, kimlik ve oluşturma tarihi korunur; ikinci satır
 *   eklenmez ve kimlik yinelenmez.
 */
function planLegacyRecovery(
  roomProfiles: readonly Profile[],
  states: readonly ProfileRoomState[],
  legacySource: LegacyProfileSource | null,
): LegacyRecoveryPlan | null {
  const legacyProfiles = legacySource?.hasData() ? dedupeProfiles(legacySource.load()) : [];
  const legacyById = new Map(legacyProfiles.map((profile) => [profile.id, profile]));
  const roomIds = new Set(roomProfiles.map((profile) => profile.id));
  const completed = new Map<string, Profile>();
  const recoveredIds = new Set<string>();
  const missingIds = new Set<string>();
  const appended: Profile[] = [];
  const records: RoomRecordWrite[] = [];

  for (let index = 0; index < roomProfiles.length; index += 1) {
    const roomProfile = roomProfiles[index];
    const state = states[index];
    if (!state) {
      // Okuma yoksa boş kabul edip yazma: fail-closed.
      throw new Error(`Room profil görünümü okunamadı: ${roomProfile.id}`);
    }
    const view = state.view;
    const legacyProfile = legacyById.get(roomProfile.id);
    const missingRow = state.profileMissing;
    if (missingRow) missingIds.add(roomProfile.id);

    let recoverItems = false;
    let itemsValue: SavedItem[] | undefined;
    let recoverPreferences = false;
    let preferencesValue: Preferences | undefined;
    let recoverFavorites = false;
    let favoritesValue: FavoriteActorInfo[] | undefined;
    let recoverTombstones = false;
    let tombstonesValue: Record<string, string> | undefined;

    if (!hasMeaningfulItems(view.items)) {
      if (hasMeaningfulItems(legacyProfile?.items)) {
        recoverItems = true;
        itemsValue = legacyProfile?.items;
      } else if (missingRow && hasMeaningfulItems(roomProfile.items)) {
        recoverItems = true;
        itemsValue = roomProfile.items;
      }
    }
    if (!hasMeaningfulPreferences(view.preferences)) {
      if (hasMeaningfulPreferences(legacyProfile?.preferences)) {
        recoverPreferences = true;
        preferencesValue = legacyProfile?.preferences;
      } else if (missingRow && hasMeaningfulPreferences(roomProfile.preferences)) {
        recoverPreferences = true;
        preferencesValue = roomProfile.preferences;
      }
    }
    if (!hasMeaningfulFavoriteActors(view.favoriteActors)) {
      if (hasMeaningfulFavoriteActors(legacyProfile?.favoriteActors)) {
        recoverFavorites = true;
        favoritesValue = legacyProfile?.favoriteActors;
      } else if (missingRow && hasMeaningfulFavoriteActors(roomProfile.favoriteActors)) {
        recoverFavorites = true;
        favoritesValue = roomProfile.favoriteActors;
      }
    }
    if (!hasMeaningfulDeletedKeys(view.deletedKeys)) {
      if (hasMeaningfulDeletedKeys(legacyProfile?.deleted_keys)) {
        recoverTombstones = true;
        tombstonesValue = legacyProfile?.deleted_keys;
      } else if (missingRow && hasMeaningfulDeletedKeys(roomProfile.deleted_keys)) {
        recoverTombstones = true;
        tombstonesValue = roomProfile.deleted_keys;
      }
    }

    const recoveredGroup = recoverItems || recoverPreferences || recoverFavorites || recoverTombstones;
    if (!missingRow && !recoveredGroup) continue;

    const deletedKeys = recoverTombstones ? tombstonesValue : view.deletedKeys;
    const { deleted_keys: _staleDeletedKeys, ...roomBase } = roomProfile;
    const merged: Profile = {
      ...roomBase,
      items: recoverItems ? (itemsValue as SavedItem[]) : view.items,
      preferences: recoverPreferences
        ? (preferencesValue as Preferences)
        : view.preferences,
      favoriteActors: recoverFavorites
        ? (favoritesValue as FavoriteActorInfo[])
        : view.favoriteActors,
      ...(hasMeaningfulDeletedKeys(deletedKeys) ? { deleted_keys: deletedKeys } : {}),
    };
    completed.set(roomProfile.id, merged);
    recoveredIds.add(roomProfile.id);
    if (recoverItems) records.push(groupRecord('savedItems', roomProfile.id, itemsValue));
    if (recoverPreferences) {
      records.push(groupRecord('preferences', roomProfile.id, preferencesValue));
    }
    if (recoverFavorites) {
      records.push(groupRecord('favoriteActors', roomProfile.id, favoritesValue));
    }
    if (recoverTombstones) {
      records.push(groupRecord('tombstones', roomProfile.id, tombstonesValue));
    }
  }

  for (const legacyProfile of legacyProfiles) {
    if (roomIds.has(legacyProfile.id)) continue;
    if (appended.some((profile) => profile.id === legacyProfile.id)) continue;
    appended.push(legacyProfile);
    recoveredIds.add(legacyProfile.id);
    records.push(...profileGroupRecords(legacyProfile));
  }

  if (recoveredIds.size === 0 && missingIds.size === 0) return null;
  const profiles = roomProfiles.map((profile) => completed.get(profile.id) ?? profile);
  for (const profile of appended) {
    if (profiles.some((existing) => existing.id === profile.id)) continue;
    profiles.push(profile);
  }
  const seenRecords = new Set<string>();
  const uniqueRecords = records.filter((record) => {
    const key = `${record.group}:${record.scopeId}:${record.key}`;
    if (seenRecords.has(key)) return false;
    seenRecords.add(key);
    return true;
  });
  return {
    profiles,
    recoveredProfileIds: [...recoveredIds],
    missingProfileIds: [...missingIds],
    records: uniqueRecords,
  };
}

function canonicalJson(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value) ?? 'undefined';
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  const record = value as Record<string, unknown>;
  return `{${Object.keys(record).sort().map((key) => `${JSON.stringify(key)}:${canonicalJson(record[key])}`).join(',')}}`;
}

function buildRoomProfileView(
  savedRows: Stage3RecordLike<SavedItem[]>[] | null,
  prefRows: Stage3RecordLike<Preferences>[] | null,
  favRows: Stage3RecordLike<FavoriteActorInfo[]>[] | null,
  tombRows: Stage3RecordLike<Record<string, string>>[] | null,
): RoomProfileView {
  const items = savedRows ? findPayload(savedRows, 'savedItems') : undefined;
  const prefs = prefRows ? findPayload(prefRows, 'preferences') : undefined;
  const favs = favRows ? findPayload(favRows, 'favoriteActors') : undefined;
  const tombs = tombRows ? findPayload(tombRows, 'tombstones') : undefined;
  if (items !== undefined && !Array.isArray(items)) {
    throw new Error('Room kayıtlı öğe verisi bozuk.');
  }
  if (favs !== undefined && !Array.isArray(favs)) {
    throw new Error('Room favori oyuncu verisi bozuk.');
  }
  if (tombs !== undefined && (typeof tombs !== 'object' || tombs === null || Array.isArray(tombs))) {
    throw new Error('Room silme kaydı verisi bozuk.');
  }
  if (prefs !== undefined && (typeof prefs !== 'object' || prefs === null || Array.isArray(prefs))) {
    throw new Error('Room tercih verisi bozuk.');
  }
  return {
    items: Array.isArray(items) ? items : [],
    preferences:
      prefs && typeof prefs === 'object' && !Array.isArray(prefs) ? prefs : emptyPreferences(),
    favoriteActors: Array.isArray(favs) ? favs : [],
    deletedKeys: tombs && typeof tombs === 'object' ? tombs : {},
  };
}

/**
 * Hedef profilin görünüm durumunu yalnızca Room'dan okur.
 * Hiçbir Browser Storage anahtarına düşmez. Herhangi bir okuma hatası fırlatılır.
 */
export async function readRoomProfileView(
  read: Stage3ReadFn,
  profileId: string,
): Promise<RoomProfileView> {
  assertProfileId(profileId);
  const [savedRows, prefRows, favRows, tombRows] = await Promise.all([
    read<SavedItem[]>('savedItems', profileId),
    read<Preferences>('preferences', profileId),
    read<FavoriteActorInfo[]>('favoriteActors', profileId),
    read<Record<string, string>>('tombstones', profileId),
  ]);
  return buildRoomProfileView(savedRows, prefRows, favRows, tombRows);
}

/** Tek grup okur; yalnızca PROFILE_NOT_FOUND null (eksik/okunamaz) sayılır. */
async function readGroupOrMissing<T>(
  read: Stage3ReadFn,
  group: RecoveryGroup,
  profileId: string,
): Promise<Stage3RecordLike<T>[] | null> {
  try {
    return await read<T>(group, profileId);
  } catch (error) {
    if (isProfileNotFoundError(error)) return null;
    throw error;
  }
}

/**
 * Profil satırı eksik olsa bile okunabilen Stage 3 gruplarını koruyarak
 * görünümü okur. PROFILE_NOT_FOUND dışındaki okuma hataları fırlatılır.
 */
async function readTolerantProfileView(
  read: Stage3ReadFn,
  profileId: string,
): Promise<RoomProfileView> {
  assertProfileId(profileId);
  try {
    return await readRoomProfileView(read, profileId);
  } catch (error) {
    if (!isProfileNotFoundError(error)) throw error;
  }
  const [savedRows, prefRows, favRows, tombRows] = await Promise.all([
    readGroupOrMissing<SavedItem[]>(read, 'savedItems', profileId),
    readGroupOrMissing<Preferences>(read, 'preferences', profileId),
    readGroupOrMissing<FavoriteActorInfo[]>(read, 'favoriteActors', profileId),
    readGroupOrMissing<Record<string, string>>(read, 'tombstones', profileId),
  ]);
  return buildRoomProfileView(savedRows, prefRows, favRows, tombRows);
}

function viewGroupValue(view: RoomProfileView, group: RecoveryGroup): unknown {
  if (group === 'savedItems') return view.items;
  if (group === 'preferences') return view.preferences;
  if (group === 'favoriteActors') return view.favoriteActors;
  return view.deletedKeys;
}

function roomGroupMismatchMessage(profileId: string, group: RecoveryGroup): string {
  if (group === 'savedItems') return `Profil kayıtları Room'dan doğrulanamadı: ${profileId}`;
  if (group === 'preferences') return `Profil tercihleri Room'dan doğrulanamadı: ${profileId}`;
  if (group === 'favoriteActors') return `Profil favorileri Room'dan doğrulanamadı: ${profileId}`;
  return `Profil silme kayıtları Room'dan doğrulanamadı: ${profileId}`;
}

/** Profilin kayıtlı öğelerini Room'a yazar. Hata çağırana iletilir. */
export async function writeRoomSavedItems(
  write: Stage3WriteFn,
  profileId: string,
  items: SavedItem[],
): Promise<void> {
  assertProfileId(profileId);
  await write('savedItems', profileId, [{ key: 'savedItems', payload: items }]);
}

/** Aktif profil kimliğini Room'a (global) yazar. Hata çağırana iletilir. */
export async function writeRoomActiveProfile(
  write: Stage3WriteFn,
  profileId: string,
): Promise<void> {
  assertProfileId(profileId);
  await write('activeProfile', 'global', [{ key: 'activeProfile', payload: profileId }]);
}

export interface RoomRecordWrite {
  group: Stage3Group;
  scopeId: string;
  key: string;
  payload: unknown;
}

export interface RoomProfileCreateInput {
  /** Tüm profil listesi; mevcut profiller aynen korunur. */
  profiles: readonly Profile[];
  activeProfileId: string;
  /** Yeni/onarılan profil için başlangıç grup kayıtları. */
  records: readonly RoomRecordWrite[];
}

/**
 * Gerçek Room profil satırlarını ve başlangıç kayıtlarını tek transaction'da
 * yazan köprü. Hata fırlatırsa Room'da hiçbir satır kalmaz.
 */
export type RoomProfileCreateFn = (
  input: RoomProfileCreateInput,
) => Promise<{ activeProfileId: string }>;

/** Bir profilin başlangıç grup kayıtları. Boş profil boş listelerle yazılır. */
export function profileGroupRecords(profile: Profile): RoomRecordWrite[] {
  assertProfileId(profile.id);
  return [
    { group: 'preferences', scopeId: profile.id, key: 'preferences', payload: profile.preferences ?? emptyPreferences() },
    { group: 'favoriteActors', scopeId: profile.id, key: 'favoriteActors', payload: profile.favoriteActors ?? [] },
    { group: 'tombstones', scopeId: profile.id, key: 'tombstones', payload: profile.deleted_keys ?? {} },
    { group: 'savedItems', scopeId: profile.id, key: 'savedItems', payload: Array.isArray(profile.items) ? profile.items : [] },
  ];
}

function assertProfile(profile: Profile): void {
  assertProfileId(profile.id);
  if (typeof profile.name !== 'string' || !profile.name.trim()) {
    throw new Error('Profil adı geçersiz.');
  }
}

function assertUniqueProfiles(profiles: readonly Profile[]): void {
  if (!Array.isArray(profiles) || profiles.length === 0 || profiles.length > 20) {
    throw new Error('Profil listesi geçersiz.');
  }
  const ids = new Set<string>();
  for (const profile of profiles) {
    assertProfile(profile);
    if (ids.has(profile.id)) throw new Error('Profil kimliği yineleniyor.');
    ids.add(profile.id);
  }
}

function assertCreateResult(
  result: { activeProfileId: string } | null | undefined,
  expected: string,
): void {
  if (!result || result.activeProfileId !== expected) {
    throw new Error('Room aktif profil yanıtı eşleşmiyor.');
  }
}

/**
 * Yeni profil oluşturma girdisi. Mevcut profil listesi olduğu gibi gönderilir:
 * mevcut profillerin kayıtları boş veriyle ezilmez.
 */
export function buildProfileCreateInput(
  profiles: readonly Profile[],
  newProfile: Profile,
): RoomProfileCreateInput {
  assertUniqueProfiles(profiles);
  assertProfile(newProfile);
  if (!profiles.some((profile) => profile.id === newProfile.id)) {
    throw new Error('Yeni profil listeye eklenmedi.');
  }
  return {
    profiles: [...profiles],
    activeProfileId: newProfile.id,
    records: profileGroupRecords(newProfile),
  };
}

/** Yeni profili gerçek Room satırı ve başlangıç kayıtlarıyla oluşturur. */
export async function createRoomProfile(
  create: RoomProfileCreateFn,
  profiles: readonly Profile[],
  newProfile: Profile,
): Promise<void> {
  const input = buildProfileCreateInput(profiles, newProfile);
  assertCreateResult(await create(input), newProfile.id);
}

export interface RoomRegistrationVerification {
  read: Stage3ReadFn;
  /** Yalnızca bu profillerin tüm grup kayıtları yazılır; diğer Room verisi korunur. */
  recordProfileIds?: readonly string[];
  /** Yalnızca bu grup kayıtları yazılır; dolu Room gruplarına write yapılmaz. */
  recordGroups?: readonly RoomRecordWrite[];
  /** Gerçek Room satırı eksik olduğu için yalnızca satırı oluşturulacak profiller. */
  missingProfileIds?: readonly string[];
}

/**
 * Profil JSON aynasından (veya eski sürüm verisinden) gerçek Room satırlarını
 * ve kayıtlarını kurar. `verify` verilirse yazım öncesi korunan profillerin
 * kayıtları anlık görüntülenir; yazım sonrası readback hem yazılan grupları
 * hem de korunan diğer profillerin kayıtlarının değişmediğini doğrular.
 * Doğrulama geçmezse hata fırlatır ve çağıran başarı göstermemelidir.
 */
export async function registerRoomProfiles(
  create: RoomProfileCreateFn,
  profiles: readonly Profile[],
  activeProfileId: string,
  verify?: RoomRegistrationVerification,
): Promise<void> {
  assertUniqueProfiles(profiles);
  assertProfileId(activeProfileId);
  if (!profiles.some((profile) => profile.id === activeProfileId)) {
    throw new Error('Aktif profil listede yok.');
  }
  let writeProfiles: Profile[];
  let records: RoomRecordWrite[];
  const hasGroupSelection = verify?.recordGroups !== undefined || verify?.missingProfileIds !== undefined;
  if (verify && hasGroupSelection) {
    const groups = verify.recordGroups ?? [];
    const missingIds = verify.missingProfileIds ?? [];
    const targetIds = new Set<string>();
    const seenRecords = new Set<string>();
    for (const record of groups) {
      if (!ROOM_GROUPS.includes(record.group as RecoveryGroup)) {
        throw new Error('Geçersiz aktarım kayıt grubu.');
      }
      if (!profiles.some((profile) => profile.id === record.scopeId)) {
        throw new Error('Aktarılacak profil bulunamadı.');
      }
      const recordKey = `${record.group}:${record.scopeId}:${record.key}`;
      if (seenRecords.has(recordKey)) {
        throw new Error('Aktarılacak kayıt yineleniyor.');
      }
      seenRecords.add(recordKey);
      targetIds.add(record.scopeId);
    }
    for (const id of missingIds) {
      assertProfileId(id);
      if (!profiles.some((profile) => profile.id === id)) {
        throw new Error('Kurtarılacak profil bulunamadı.');
      }
      targetIds.add(id);
    }
    if (targetIds.size === 0) {
      throw new Error('Aktarılacak kayıt bulunamadı.');
    }
    records = [...groups];
    writeProfiles = profiles.filter((profile) => targetIds.has(profile.id));
  } else {
    writeProfiles = verify?.recordProfileIds
      ? profiles.filter((profile) => verify.recordProfileIds?.includes(profile.id))
      : [...profiles];
    if (verify && writeProfiles.length === 0) {
      throw new Error('Aktarılacak profil bulunamadı.');
    }
    records = writeProfiles.flatMap(profileGroupRecords);
  }

  // Yazım öncesi tüm profillerin mevcut Room kayıtları saklanır. Korunan
  // profillerin ve yazılmayan grupların sonradan değişmediği doğrulanır.
  const beforeViews = new Map<string, RoomProfileView>();
  if (verify) {
    for (const profile of profiles) {
      beforeViews.set(profile.id, await readTolerantProfileView(verify.read, profile.id));
    }
  }

  assertCreateResult(await create({ profiles: [...profiles], activeProfileId, records }), activeProfileId);
  if (!verify) return;

  const profileRows = await verify.read<Profile[]>('profiles', 'global');
  const storedProfiles = findPayload(profileRows, 'profiles');
  if (!Array.isArray(storedProfiles)) {
    throw new Error('Room profil listesi doğrulanamadı.');
  }
  const storedIds = new Set<string>();
  for (const stored of storedProfiles) {
    if (!stored || typeof stored.id !== 'string' || storedIds.has(stored.id)) {
      throw new Error('Room profil listesi yinelenen kimlik içeriyor.');
    }
    storedIds.add(stored.id);
  }
  for (const profile of profiles) {
    if (!storedIds.has(profile.id)) {
      throw new Error(`Profil Room'dan doğrulanamadı: ${profile.id}`);
    }
  }
  const activeRows = await verify.read<string>('activeProfile', 'global');
  if (findPayload(activeRows, 'activeProfile') !== activeProfileId) {
    throw new Error('Room aktif profil doğrulanamadı.');
  }

  const afterViews = new Map<string, RoomProfileView>();
  for (const profile of profiles) {
    afterViews.set(profile.id, await readTolerantProfileView(verify.read, profile.id));
  }
  for (const record of records) {
    const view = afterViews.get(record.scopeId);
    const group = record.group as RecoveryGroup;
    if (!view || canonicalJson(viewGroupValue(view, group)) !== canonicalJson(record.payload)) {
      throw new Error(roomGroupMismatchMessage(record.scopeId, group));
    }
  }
  const writtenGroups = new Map<string, Set<RecoveryGroup>>();
  for (const record of records) {
    const group = record.group as RecoveryGroup;
    let groups = writtenGroups.get(record.scopeId);
    if (!groups) {
      groups = new Set<RecoveryGroup>();
      writtenGroups.set(record.scopeId, groups);
    }
    groups.add(group);
  }
  for (const profile of profiles) {
    const before = beforeViews.get(profile.id);
    const after = afterViews.get(profile.id);
    if (!before || !after) {
      throw new Error(`Profil Room'dan doğrulanamadı: ${profile.id}`);
    }
    const written = writtenGroups.get(profile.id) ?? new Set<RecoveryGroup>();
    for (const group of ROOM_GROUPS) {
      if (written.has(group)) continue;
      if (canonicalJson(viewGroupValue(after, group)) !== canonicalJson(viewGroupValue(before, group))) {
        throw new Error(`Korunan profil kayıtları değişti: ${profile.id} (${group})`);
      }
    }
  }
}

export interface RoomStartupInput {
  read: Stage3ReadFn;
  readView?: ProfileViewFn;
  create: RoomProfileCreateFn;
  legacySource?: LegacyProfileSource | null;
  initialProfile?: Profile;
}

export interface RoomStartupResult {
  profiles: Profile[];
  activeProfileId: string;
}

/**
 * App.tsx'in Android açılışında kullandığı tek yol: profil/aktif profil ve grup
 * görünümlerini okur, gerekiyorsa yalnızca hedeflenen profil kayıtlarını
 * kaydeder ve readback ile doğrular. Seçicisiz tam kayıt yolu yoktur.
 */
export async function hydrateRoomProfilesForStartup(
  input: RoomStartupInput,
): Promise<RoomStartupResult> {
  const readView =
    input.readView ?? ((profileId: string) => readRoomProfileView(input.read, profileId));
  const hydration = await loadRoomProfileHydration(input.read, readView, input.legacySource);
  if (hydration.status === 'empty') {
    const initial = input.initialProfile;
    if (!initial) throw new Error('Varsayılan profil bulunamadı.');
    await ensureInitialRoomProfile(input.create, initial);
    return { profiles: [initial], activeProfileId: initial.id };
  }
  if (hydration.status === 'needs-registration') {
    const verify: RoomRegistrationVerification = { read: input.read };
    let hasTarget = false;
    if (hydration.legacyRecords !== undefined) {
      verify.recordGroups = hydration.legacyRecords;
      hasTarget = true;
    } else if (hydration.legacyProfileIds && hydration.legacyProfileIds.length > 0) {
      verify.recordProfileIds = hydration.legacyProfileIds;
      hasTarget = true;
    }
    if (hydration.missingProfileIds && hydration.missingProfileIds.length > 0) {
      verify.missingProfileIds = hydration.missingProfileIds;
      hasTarget = true;
    }
    if (!hasTarget) {
      // Hedef belirlenemeden tüm profilleri yazmak veri kaybı riskidir: durdur.
      throw new Error('Room profil onarımı için hedef kayıt belirlenemedi.');
    }
    await registerRoomProfiles(input.create, hydration.profiles, hydration.activeProfileId, verify);
    return { profiles: hydration.profiles, activeProfileId: hydration.activeProfileId };
  }
  return { profiles: hydration.profiles, activeProfileId: hydration.activeProfileId };
}

/** İlk kurulum: varsayılan profil gerçek Room satırıyla oluşturulur. */
export async function ensureInitialRoomProfile(
  create: RoomProfileCreateFn,
  profile: Profile,
): Promise<void> {
  assertProfile(profile);
  assertCreateResult(
    await create({
      profiles: [profile],
      activeProfileId: profile.id,
      records: profileGroupRecords(profile),
    }),
    profile.id,
  );
}
