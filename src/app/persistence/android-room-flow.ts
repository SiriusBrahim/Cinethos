/**
 * Android Room akışları (Stage 3 facade üzerinden).
 *
 * Kurallar:
 * - Bu modül Browser Storage'a hiç dokunmaz. Okuma/yazma yalnızca verilen
 *   Stage 3 okuyucu/yazıcısı üzerinden yapılır.
 * - Okuma hatası ile "Room'da profil yok" durumu ayrılır. Okuma hatası
 *   fırlatılır; çağıran taraf mevcut durumu korur ve yazımları kapatır.
 * - Room'da hiç profil yoksa ilk kurulum kabul edilir ve hiçbir şey yazılmaz.
 */

import type {
  FavoriteActorInfo,
  Preferences,
  Profile,
  SavedItem,
} from '../../core/cinetrack-core.ts';
import type { Stage3Group } from '../../services/native-android.ts';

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
  | { status: 'empty' };

function findPayload<T>(rows: Stage3RecordLike<T>[], key: string): T | undefined {
  return rows.find((row) => row && row.key === key)?.payload;
}

/**
 * Açılış hidrasyonu. Okuma hatası fırlatılır; boş sonuç "ilk kurulum" demektir.
 */
export async function loadRoomProfileHydration(
  read: Stage3ReadFn,
): Promise<RoomProfileHydration> {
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

export interface RoomProfileView {
  items: SavedItem[];
  preferences: Preferences;
  favoriteActors: FavoriteActorInfo[];
  deletedKeys: Record<string, string>;
}

function emptyPreferences(): Preferences {
  return { disliked: [], providers: [], mood: '', reminders: false, notified: [] };
}

function assertProfileId(profileId: string): void {
  if (typeof profileId !== 'string' || !profileId.trim()) {
    throw new Error('Android profil kimliği geçersiz.');
  }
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
