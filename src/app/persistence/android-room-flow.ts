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
  options?: { includeMissingProfile?: boolean },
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
  /** Room'da grup kaydı var mı? Kayıt varsa boş payload bile otoritatiftir. */
  present?: Record<RecoveryGroup, boolean>;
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
  // Grup içerikleri yalnızca Room görünümünden gelir; eski JSON aynası boş
  // bir tercih/tombstone grubunu geri getiremez.
  const { deleted_keys: _staleDeletedKeys, ...profileBase } = profile;
  return {
    ...profileBase,
    items: view.items,
    preferences: view.preferences,
    favoriteActors: view.favoriteActors,
    ...(Object.keys(view.deletedKeys).length > 0
      ? { deleted_keys: view.deletedKeys }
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
        const legacyRecovery = await planLegacyRecovery([], [], legacySource, read);
        if (legacyRecovery) {
          return {
            status: 'needs-registration',
            profiles: legacyRecovery.profiles,
            activeProfileId,
            legacyProfileIds: legacyRecovery.recoveredProfileIds,
            legacyRecords: legacyRecovery.records,
            ...(legacyRecovery.missingProfileIds.length > 0
              ? { missingProfileIds: legacyRecovery.missingProfileIds }
              : {}),
          };
        }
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

  const legacyRecovery = await planLegacyRecovery(
    snapshot.profiles,
    states,
    legacySource,
    read,
  );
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

/**
 * Room'da grup kaydı varlığını döndürür. Kayıt yoksa false; kayıt varsa
 * payload boş olsa bile true. Özel görünüm sağlayan eski çağıranlar için
 * `present` yoksa içerik var kabul edilir (güvenli: boş veri ezilmez).
 */
function isGroupPresent(view: RoomProfileView, group: RecoveryGroup): boolean {
  return view.present ? view.present[group] !== false : true;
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
async function planLegacyRecovery(
  roomProfiles: readonly Profile[],
  states: readonly ProfileRoomState[],
  legacySource: LegacyProfileSource | null,
  read: Stage3ReadFn,
): Promise<LegacyRecoveryPlan | null> {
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

    // Yalnızca Room'da hiç satırı olmayan grup kurtarılabilir. Kayıt mevcut
    // ve payload boşsa (kullanıcı temizlemiş veya yedekten boş gelmiş olabilir)
    // bu değer otoritatiftir; eski kaynaktan doldurulmaz.
    if (!isGroupPresent(view, 'savedItems')) {
      if (hasMeaningfulItems(legacyProfile?.items)) {
        recoverItems = true;
        itemsValue = legacyProfile?.items;
      } else if (missingRow && hasMeaningfulItems(roomProfile.items)) {
        recoverItems = true;
        itemsValue = roomProfile.items;
      }
    }
    if (!isGroupPresent(view, 'preferences')) {
      if (hasMeaningfulPreferences(legacyProfile?.preferences)) {
        recoverPreferences = true;
        preferencesValue = legacyProfile?.preferences;
      } else if (missingRow && hasMeaningfulPreferences(roomProfile.preferences)) {
        recoverPreferences = true;
        preferencesValue = roomProfile.preferences;
      }
    }
    if (!isGroupPresent(view, 'favoriteActors')) {
      if (hasMeaningfulFavoriteActors(legacyProfile?.favoriteActors)) {
        recoverFavorites = true;
        favoritesValue = legacyProfile?.favoriteActors;
      } else if (missingRow && hasMeaningfulFavoriteActors(roomProfile.favoriteActors)) {
        recoverFavorites = true;
        favoritesValue = roomProfile.favoriteActors;
      }
    }
    if (!isGroupPresent(view, 'tombstones')) {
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
    // Room satırı olmayan eski profilin mevcut Stage 3 grupları korunur;
    // yalnızca hiç satırı olmayan gruplar eski profilden kurtarılır.
    const legacyView = await readTolerantProfileView(read, legacyProfile.id);
    const existingItems = isGroupPresent(legacyView, 'savedItems');
    const existingPreferences = isGroupPresent(legacyView, 'preferences');
    const existingFavorites = isGroupPresent(legacyView, 'favoriteActors');
    const existingTombstones = isGroupPresent(legacyView, 'tombstones');
    const appendItems = !existingItems && hasMeaningfulItems(legacyProfile.items);
    const appendPreferences = !existingPreferences && hasMeaningfulPreferences(legacyProfile.preferences);
    const appendFavorites = !existingFavorites && hasMeaningfulFavoriteActors(legacyProfile.favoriteActors);
    const appendTombstones = !existingTombstones && hasMeaningfulDeletedKeys(legacyProfile.deleted_keys);
    const deletedKeys = existingTombstones
      ? legacyView.deletedKeys
      : appendTombstones
        ? (legacyProfile.deleted_keys as Record<string, string>)
        : legacyView.deletedKeys;
    const { deleted_keys: _staleLegacyDeletedKeys, ...legacyBase } = legacyProfile;
    const merged: Profile = {
      ...legacyBase,
      items: existingItems ? legacyView.items : appendItems ? (legacyProfile.items as SavedItem[]) : [],
      preferences: existingPreferences
        ? legacyView.preferences
        : appendPreferences
          ? (legacyProfile.preferences as Preferences)
          : emptyPreferences(),
      favoriteActors: existingFavorites
        ? legacyView.favoriteActors
        : appendFavorites
          ? (legacyProfile.favoriteActors as FavoriteActorInfo[])
          : [],
      ...(hasMeaningfulDeletedKeys(deletedKeys) ? { deleted_keys: deletedKeys } : {}),
    };
    appended.push(merged);
    recoveredIds.add(legacyProfile.id);
    // Room profil satırı olmayan eski profil de eksik satır hedefidir; yalnızca
    // bu satırın oluşturulmasına izin verilir.
    missingIds.add(legacyProfile.id);
    if (appendItems) records.push(groupRecord('savedItems', legacyProfile.id, legacyProfile.items));
    if (appendPreferences) {
      records.push(groupRecord('preferences', legacyProfile.id, legacyProfile.preferences));
    }
    if (appendFavorites) {
      records.push(groupRecord('favoriteActors', legacyProfile.id, legacyProfile.favoriteActors));
    }
    if (appendTombstones) {
      records.push(groupRecord('tombstones', legacyProfile.id, legacyProfile.deleted_keys));
    }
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
  const hasRow = (rows: readonly Stage3RecordLike<unknown>[] | null, key: string) =>
    rows !== null && rows.some((row) => row && row.key === key);
  return {
    items: Array.isArray(items) ? items : [],
    preferences:
      prefs && typeof prefs === 'object' && !Array.isArray(prefs) ? prefs : emptyPreferences(),
    favoriteActors: Array.isArray(favs) ? favs : [],
    deletedKeys: tombs && typeof tombs === 'object' ? tombs : {},
    present: {
      savedItems: hasRow(savedRows, 'savedItems'),
      preferences: hasRow(prefRows, 'preferences'),
      favoriteActors: hasRow(favRows, 'favoriteActors'),
      tombstones: hasRow(tombRows, 'tombstones'),
    },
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
    // Eksik profil satırında bile mevcut grup kayıtları korunur.
    return await read<T>(group, profileId, { includeMissingProfile: true });
  } catch (error) {
    if (isProfileNotFoundError(error)) return null;
    throw error;
  }
}

/** Profilin gerçek Room satırı yoksa true döner; diğer okuma hataları fırlatılır. */
async function isProfileRowMissing(read: Stage3ReadFn, profileId: string): Promise<boolean> {
  try {
    await readRoomProfileView(read, profileId);
    return false;
  } catch (error) {
    if (isProfileNotFoundError(error)) return true;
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
  /**
   * Yalnızca Room'a eklenecek eksik/yeni profil satırları. Mevcut profiller
   * bu listeye konmaz; native taraf mevcut satırları asla yeniden yazmaz.
   */
  profiles: readonly Profile[];
  activeProfileId: string;
  /** Yeni/onarılan profil veya boş grubu kurtarılan profil için grup kayıtları. */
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
 * Yeni profil oluşturma girdisi. Native tarafa yalnızca yeni profil satırı
 * gönderilir; mevcut profillerin Room domain satırları yeniden yazılmaz.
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
    profiles: [newProfile],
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
  /** Yalnızca Room satırı eksik olan bu profiller insert edilir; diğer satırlar yazılmaz. */
  createProfileIds?: readonly string[];
}

function profileDomainSnapshot(profile: Profile): Record<string, unknown> {
  const raw = profile as unknown as Record<string, unknown>;
  return {
    id: raw.id,
    name: raw.name,
    createdAt: raw.createdAt,
    preferences: raw.preferences,
    isDemo: raw.isDemo ?? false,
    sourceSchemaVersion: raw.sourceSchemaVersion,
  };
}

function profileCoreDomainSnapshot(profile: Profile): Record<string, unknown> {
  const raw = profile as unknown as Record<string, unknown>;
  const rawName = typeof raw.name === 'string' ? raw.name.trim().slice(0, 40) : raw.name;
  const rawCreatedAt =
    typeof raw.createdAt === 'string' ? raw.createdAt.slice(0, 40) : raw.createdAt;
  return {
    id: raw.id,
    name: rawName || 'Profilim',
    createdAt: rawCreatedAt,
    preferences: raw.preferences ?? emptyPreferences(),
    isDemo: raw.isDemo ?? false,
  };
}

async function readStoredProfiles(read: Stage3ReadFn): Promise<Profile[]> {
  const rows = await read<Profile[]>('profiles', 'global');
  const payload = findPayload(rows, 'profiles');
  if (payload === undefined) return [];
  if (!Array.isArray(payload)) throw new Error('Room profil listesi doğrulanamadı.');
  return payload;
}

function indexStoredProfiles(storedProfiles: readonly Profile[]): Map<string, Profile> {
  const result = new Map<string, Profile>();
  for (const stored of storedProfiles) {
    if (!stored || typeof stored.id !== 'string' || result.has(stored.id)) {
      throw new Error('Room profil listesi yinelenen kimlik içeriyor.');
    }
    result.set(stored.id, stored);
  }
  return result;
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
  let createTargets: Profile[] = [];
  let records: RoomRecordWrite[];
  const createIds = new Set<string>();
  const hasSelector = Boolean(
    verify &&
      (verify.recordGroups !== undefined ||
        verify.recordProfileIds !== undefined ||
        verify.createProfileIds !== undefined),
  );
  if (verify && !hasSelector) {
    throw new Error('Room profil onarımı için hedef kayıt belirlenemedi.');
  }
  if (verify) {
    const seenRecords = new Set<string>();
    const targetRecordIds = new Set<string>();
    const groups = verify.recordGroups ?? [];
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
      targetRecordIds.add(record.scopeId);
    }
    const recordProfiles: Profile[] = [];
    if (verify.recordProfileIds !== undefined) {
      for (const id of verify.recordProfileIds) {
        assertProfileId(id);
        const profile = profiles.find((candidate) => candidate.id === id);
        if (!profile) throw new Error('Aktarılacak profil bulunamadı.');
        if (recordProfiles.some((existing) => existing.id === id)) {
          throw new Error('Aktarılacak profil yineleniyor.');
        }
        recordProfiles.push(profile);
        targetRecordIds.add(id);
      }
      for (const record of recordProfiles.flatMap(profileGroupRecords)) {
        const recordKey = `${record.group}:${record.scopeId}:${record.key}`;
        if (seenRecords.has(recordKey)) throw new Error('Aktarılacak kayıt yineleniyor.');
        seenRecords.add(recordKey);
      }
    }
    for (const id of verify.createProfileIds ?? []) {
      assertProfileId(id);
      if (!profiles.some((profile) => profile.id === id)) {
        throw new Error('Kurtarılacak profil bulunamadı.');
      }
      createIds.add(id);
    }
    records = [
      ...groups,
      ...recordProfiles.flatMap(profileGroupRecords),
    ];
    if (createIds.size === 0 && records.length === 0) {
      throw new Error('Aktarılacak kayıt bulunamadı.');
    }
    if (targetRecordIds.size === 0 && records.length > 0) {
      throw new Error('Aktarılacak profil bulunamadı.');
    }
  } else {
    createTargets = [...profiles];
    records = profiles.flatMap(profileGroupRecords);
  }

  // Yazım öncesi Room profil satırları ve tüm grup görünümleri saklanır.
  // Hedef olmayan profillerin domain satırları ile grup içeriklerinin
  // sonradan değişmediği doğrulanır.
  let beforeProfiles: Map<string, Profile> | null = null;
  const beforeViews = new Map<string, RoomProfileView>();
  if (verify) {
    beforeProfiles = indexStoredProfiles(await readStoredProfiles(verify.read));
    // recordProfileIds yalnızca grup yazımını seçer; Room satırı yoksa bu
    // seçilen profil de hedeflenen eksik satırdır, var olan satır hedef olmaz.
    if (verify.createProfileIds === undefined && verify.recordProfileIds !== undefined) {
      for (const id of verify.recordProfileIds) {
        if (!beforeProfiles.has(id)) createIds.add(id);
      }
    }
    createTargets = profiles.filter((profile) => createIds.has(profile.id));
    const expectedIds = new Set(profiles.map((profile) => profile.id));
    for (const profile of profiles) {
      if (createIds.has(profile.id)) {
        if (beforeProfiles.has(profile.id)) {
          // `profiles` aynası satırı içerebilir; gerçek Room satırı yoksa
          // eksik satır olarak onarılır, varsa ikinci satır/ezme engellenir.
          if (!(await isProfileRowMissing(verify.read, profile.id))) {
            throw new Error(`Profil satırı zaten Room'da var: ${profile.id}`);
          }
          beforeProfiles.delete(profile.id);
        }
      } else if (!beforeProfiles.has(profile.id)) {
        throw new Error(`Room profil satırı eksik: ${profile.id}`);
      }
    }
    for (const storedId of beforeProfiles.keys()) {
      if (!expectedIds.has(storedId)) {
        throw new Error(`Beklenmeyen Room profili: ${storedId}`);
      }
    }
    for (const profile of profiles) {
      beforeViews.set(profile.id, await readTolerantProfileView(verify.read, profile.id));
    }
  }

  assertCreateResult(
    await create({ profiles: createTargets, activeProfileId, records }),
    activeProfileId,
  );
  if (!verify || !beforeProfiles) return;

  const afterProfiles = indexStoredProfiles(await readStoredProfiles(verify.read));
  const expectedIds = new Set(profiles.map((profile) => profile.id));
  for (const profile of profiles) {
    if (!afterProfiles.has(profile.id)) {
      throw new Error(`Profil Room'dan doğrulanamadı: ${profile.id}`);
    }
  }
  for (const storedId of afterProfiles.keys()) {
    if (!expectedIds.has(storedId)) {
      throw new Error(`Beklenmeyen Room profili: ${storedId}`);
    }
  }
  for (const target of createTargets) {
    const stored = afterProfiles.get(target.id);
    if (
      !stored ||
      canonicalJson(profileCoreDomainSnapshot(stored)) !==
        canonicalJson(profileCoreDomainSnapshot(target))
    ) {
      throw new Error(`Profil alanları Room'dan doğrulanamadı: ${target.id}`);
    }
  }
  for (const [storedId, beforeProfile] of beforeProfiles) {
    const afterProfile = afterProfiles.get(storedId);
    if (
      !afterProfile ||
      canonicalJson(profileDomainSnapshot(afterProfile)) !==
        canonicalJson(profileDomainSnapshot(beforeProfile))
    ) {
      throw new Error(`Korunan profil alanları değişti: ${storedId}`);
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
      verify.createProfileIds = hydration.missingProfileIds;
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
