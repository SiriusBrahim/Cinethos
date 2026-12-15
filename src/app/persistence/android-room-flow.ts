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
  const profiles = findPayload(profileRows, 'profiles');
  if (!Array.isArray(profiles) || profiles.length === 0) {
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
  const views: RoomProfileView[] = [];
  try {
    for (const profile of snapshot.profiles) {
      views.push(await readView(profile.id));
    }
  } catch (error) {
    if (isProfileNotFoundError(error)) {
      return {
        status: 'needs-registration',
        profiles: snapshot.profiles,
        activeProfileId: snapshot.activeProfileId,
      };
    }
    throw error;
  }

  const legacyRecovery = planLegacyRecovery(snapshot.profiles, views, legacySource);
  if (legacyRecovery) {
    return {
      status: 'needs-registration',
      profiles: legacyRecovery.profiles,
      activeProfileId: snapshot.activeProfileId,
      legacyProfileIds: legacyRecovery.recoveredProfileIds,
      legacyRecords: legacyRecovery.records,
    };
  }

  return {
    status: 'loaded',
    profiles: snapshot.profiles.map((profile, index) => mergeRoomView(profile, views[index])),
    activeProfileId: snapshot.activeProfileId,
  };
}

interface LegacyRecoveryPlan {
  /** Room'a yazılacak tam profil listesi; kimlikler benzersizdir. */
  profiles: Profile[];
  /** Kayıtları eski sürüm verisiyle doldurulacak profil kimlikleri. */
  recoveredProfileIds: string[];
  /** Yalnızca eksik/boş olan ve eski kaynakta anlamlı veri bulunan grup kayıtları. */
  records: RoomRecordWrite[];
}

type RecoveryGroup = 'savedItems' | 'preferences' | 'favoriteActors' | 'tombstones';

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
 * Room dolu olsa bile eski sürümün profilleri veya tek tek veri grupları
 * eksik kalabilir: önceki hatalı APK ilk açılışta yalnızca varsayılan profil
 * kabuğu oluşturmuş olabilir.
 *
 * Her eski profil ve her veri grubu (savedItems, preferences, favoriteActors,
 * tombstones) bağımsız değerlendirilir:
 * - Room'da aynı grup doluysa korunur, üzerine yazılmaz ve yazılmaz.
 * - Room'da grup boşsa ve eski kaynakta anlamlı veri varsa yalnızca o grup
 *   kurtarılır.
 * - Room'da hiç profil yoksa eklenir ve başlangıç grupları yazılır.
 * - Mevcut profilin ad, kimlik ve oluşturma tarihi korunur; ikinci satır
 *   eklenmez ve kimlik yinelenmez.
 * Bir grubun dolu olması diğer grupların kurtarılmasını engellemez.
 */
function planLegacyRecovery(
  roomProfiles: readonly Profile[],
  views: readonly RoomProfileView[],
  legacySource: LegacyProfileSource | null,
): LegacyRecoveryPlan | null {
  if (!legacySource?.hasData()) return null;
  const legacyProfiles = dedupeProfiles(legacySource.load());
  if (legacyProfiles.length === 0) return null;
  const roomIndex = new Map(roomProfiles.map((profile, index) => [profile.id, index]));
  const completed = new Map<string, Profile>();
  const recoveredIds = new Set<string>();
  const appended: Profile[] = [];
  const records: RoomRecordWrite[] = [];
  for (const legacyProfile of legacyProfiles) {
    const index = roomIndex.get(legacyProfile.id);
    if (index === undefined) {
      appended.push(legacyProfile);
      recoveredIds.add(legacyProfile.id);
      records.push(...profileGroupRecords(legacyProfile));
      continue;
    }
    const view = views[index];
    if (!view) {
      // Okuma yoksa boş kabul edip yazma: fail-closed.
      throw new Error(`Room profil görünümü okunamadı: ${legacyProfile.id}`);
    }
    const recoverItems = !hasMeaningfulItems(view.items) && hasMeaningfulItems(legacyProfile.items);
    const recoverPreferences =
      !hasMeaningfulPreferences(view.preferences) && hasMeaningfulPreferences(legacyProfile.preferences);
    const recoverFavorites =
      !hasMeaningfulFavoriteActors(view.favoriteActors) &&
      hasMeaningfulFavoriteActors(legacyProfile.favoriteActors);
    const recoverTombstones =
      !hasMeaningfulDeletedKeys(view.deletedKeys) && hasMeaningfulDeletedKeys(legacyProfile.deleted_keys);
    if (!recoverItems && !recoverPreferences && !recoverFavorites && !recoverTombstones) continue;

    const deletedKeys = recoverTombstones ? legacyProfile.deleted_keys : view.deletedKeys;
    const { deleted_keys: _staleDeletedKeys, ...roomBase } = roomProfiles[index];
    const merged: Profile = {
      ...roomBase,
      items: recoverItems ? (legacyProfile.items as SavedItem[]) : view.items,
      preferences: recoverPreferences
        ? (legacyProfile.preferences as Preferences)
        : view.preferences,
      favoriteActors: recoverFavorites
        ? (legacyProfile.favoriteActors as FavoriteActorInfo[])
        : view.favoriteActors,
      ...(hasMeaningfulDeletedKeys(deletedKeys) ? { deleted_keys: deletedKeys } : {}),
    };
    completed.set(legacyProfile.id, merged);
    recoveredIds.add(legacyProfile.id);
    if (recoverItems) records.push(groupRecord('savedItems', legacyProfile.id, legacyProfile.items));
    if (recoverPreferences) {
      records.push(groupRecord('preferences', legacyProfile.id, legacyProfile.preferences));
    }
    if (recoverFavorites) {
      records.push(groupRecord('favoriteActors', legacyProfile.id, legacyProfile.favoriteActors));
    }
    if (recoverTombstones) {
      records.push(groupRecord('tombstones', legacyProfile.id, legacyProfile.deleted_keys));
    }
  }
  if (recoveredIds.size === 0) return null;
  const profiles = roomProfiles.map((profile) => completed.get(profile.id) ?? profile);
  for (const profile of appended) {
    if (profiles.some((existing) => existing.id === profile.id)) continue;
    profiles.push(profile);
  }
  return { profiles, recoveredProfileIds: [...recoveredIds], records };
}

function canonicalJson(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value) ?? 'undefined';
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  const record = value as Record<string, unknown>;
  return `{${Object.keys(record).sort().map((key) => `${JSON.stringify(key)}:${canonicalJson(record[key])}`).join(',')}}`;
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
  const items = findPayload(savedRows, 'savedItems');
  const prefs = findPayload(prefRows, 'preferences');
  const favs = findPayload(favRows, 'favoriteActors');
  const tombs = findPayload(tombRows, 'tombstones');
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
}

/**
 * Profil JSON aynasından (veya eski sürüm verisinden) gerçek Room satırlarını
 * ve kayıtlarını kurar. `verify` verilirse yazım sonrası Room'dan readback
 * yapılır; doğrulama geçmezse hata fırlatır ve çağıran başarı göstermemelidir.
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
  if (verify?.recordGroups) {
    const scopes = new Set<string>();
    for (const record of verify.recordGroups) {
      if (
        record.group !== 'savedItems' &&
        record.group !== 'preferences' &&
        record.group !== 'favoriteActors' &&
        record.group !== 'tombstones'
      ) {
        throw new Error('Geçersiz aktarım kayıt grubu.');
      }
      if (!profiles.some((profile) => profile.id === record.scopeId)) {
        throw new Error('Aktarılacak profil bulunamadı.');
      }
      scopes.add(record.scopeId);
    }
    if (scopes.size === 0) {
      throw new Error('Aktarılacak kayıt bulunamadı.');
    }
    records = [...verify.recordGroups];
    writeProfiles = profiles.filter((profile) => scopes.has(profile.id));
  } else {
    writeProfiles = verify?.recordProfileIds
      ? profiles.filter((profile) => verify.recordProfileIds?.includes(profile.id))
      : [...profiles];
    if (verify && writeProfiles.length === 0) {
      throw new Error('Aktarılacak profil bulunamadı.');
    }
    records = writeProfiles.flatMap(profileGroupRecords);
  }
  assertCreateResult(await create({ profiles: [...profiles], activeProfileId, records }), activeProfileId);
  if (!verify) return;

  const profileRows = await verify.read<Profile[]>('profiles', 'global');
  const storedProfiles = findPayload(profileRows, 'profiles');
  if (!Array.isArray(storedProfiles)) {
    throw new Error('Room profil listesi doğrulanamadı.');
  }
  const storedIds = new Set(storedProfiles.map((profile) => profile.id));
  for (const profile of writeProfiles) {
    if (!storedIds.has(profile.id)) {
      throw new Error(`Profil Room'dan doğrulanamadı: ${profile.id}`);
    }
  }
  const activeRows = await verify.read<string>('activeProfile', 'global');
  if (findPayload(activeRows, 'activeProfile') !== activeProfileId) {
    throw new Error('Room aktif profil doğrulanamadı.');
  }
  for (const profile of writeProfiles) {
    const view = await readRoomProfileView(verify.read, profile.id);
    if (canonicalJson(view.items) !== canonicalJson(Array.isArray(profile.items) ? profile.items : [])) {
      throw new Error(`Profil kayıtları Room'dan doğrulanamadı: ${profile.id}`);
    }
    if (canonicalJson(view.preferences) !== canonicalJson(profile.preferences ?? emptyPreferences())) {
      throw new Error(`Profil tercihleri Room'dan doğrulanamadı: ${profile.id}`);
    }
    if (canonicalJson(view.favoriteActors) !== canonicalJson(profile.favoriteActors ?? [])) {
      throw new Error(`Profil favorileri Room'dan doğrulanamadı: ${profile.id}`);
    }
    if (canonicalJson(view.deletedKeys) !== canonicalJson(profile.deleted_keys ?? {})) {
      throw new Error(`Profil silme kayıtları Room'dan doğrulanamadı: ${profile.id}`);
    }
  }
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
