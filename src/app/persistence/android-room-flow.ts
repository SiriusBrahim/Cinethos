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
  /** Profil JSON aynası var ama gerçek Room satırları yok. */
  | { status: 'needs-registration'; profiles: Profile[]; activeProfileId: string };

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
): Promise<RoomProfileHydration> {
  const snapshot = await readProfileSnapshot(read);
  if (snapshot.status === 'empty') {
    // Upgrade compatibility: only when the authoritative Room profile table is
    // empty, recover the previous APK's WebView profile snapshot read-only.
    if (isNativeAndroid() && hasLegacyProfileDataForAndroid()) {
      const profiles = loadLegacyProfilesForAndroid();
      const activeProfileId = loadLegacyActiveProfileId(profiles);
      if (profiles.length > 0 && profiles.some((profile) => profile.id === activeProfileId)) {
        return { status: 'needs-registration', profiles, activeProfileId };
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
  return {
    status: 'loaded',
    profiles: snapshot.profiles.map((profile, index) => mergeRoomView(profile, views[index])),
    activeProfileId: snapshot.activeProfileId,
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

/** Profil JSON aynasından gerçek Room satırlarını ve kayıtlarını yeniden kurar. */
export async function registerRoomProfiles(
  create: RoomProfileCreateFn,
  profiles: readonly Profile[],
  activeProfileId: string,
): Promise<void> {
  assertUniqueProfiles(profiles);
  assertProfileId(activeProfileId);
  if (!profiles.some((profile) => profile.id === activeProfileId)) {
    throw new Error('Aktif profil listede yok.');
  }
  const records = profiles.flatMap(profileGroupRecords);
  assertCreateResult(await create({ profiles: [...profiles], activeProfileId, records }), activeProfileId);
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
