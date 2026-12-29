/**
 * Profil kalıcılığı — localStorage okuma/yazma anahtarları ve başlangıç yüklemesi.
 *
 * React'ten bağımsızdır; `App` yalnızca bu modülün ürettiği normalize edilmiş
 * profil anlık görüntüsünü başlangıç durumu olarak kullanır. Eski ham profil
 * kimlikleriyle yazılmış anahtarlar okunmaya devam eder (`normalizeProfileId`),
 * böylece geçiş sırasında kullanıcı listeleri kaybolmaz.
 */

import {
  type FavoriteActorInfo,
  type Preferences,
  type Profile,
  type SavedItem,
  dedupeItems,
  normalizeDeletedKeys,
  normalizeFavoriteActors,
  normalizePreferences,
  normalizeSavedItem,
} from '../core/cinetrack-core.ts';
import { normalizeProfileId } from '../core/profile-id.ts';
import { isNativeAndroid } from '../services/native-android.ts';
import { MOOD_GENRES } from '../utils/helpers.ts';

export const PROFILES_STORAGE = 'cinetrack.profiles.v1';
export const ACTIVE_PROFILE_STORAGE = 'cinetrack.activeProfile.v1';
export const PROFILE_STORAGE = 'cinetrack.profile.v1';
export const DIRTY_KEY = 'cinetrack.dirty.v2';
export const HIDE_LISTED_STORAGE_KEY = 'cinetrack_hide_listed_items';
export const DISLIKED_CACHE_STORAGE = 'cinetrack_disliked_cache';

export const EMPTY_PREFERENCES: Preferences = {
  disliked: [],
  providers: [],
  mood: '',
  reminders: false,
  notified: [],
};

export function listStorageKey(profileId: string): string {
  return `cinetrack.profile.${profileId}.watchlist.v1`;
}

export function preferencesStorageKey(profileId: string): string {
  return `cinetrack.profile.${profileId}.preferences.v1`;
}

export function favActorsStorageKey(profileId: string): string {
  return `cinetrack_fav_actors_${profileId}`;
}

export function deletedKeysStorageKey(profileId: string): string {
  return `cinetrack_deleted_keys_${profileId}`;
}

export function hasPersistedProfilesInStorage(): boolean {
  try {
    const stored = JSON.parse(localStorage.getItem(PROFILES_STORAGE) || 'null');
    return Array.isArray(stored) && stored.length > 0;
  } catch {
    return false;
  }
}

function parseLegacyJson(raw: string, label: string, strict: boolean): unknown {
  try {
    return JSON.parse(raw);
  } catch {
    if (strict) {
      throw new Error(`${label} verisi geçersiz JSON; kurtarma durduruldu.`);
    }
    return undefined;
  }
}

function normalizeLegacyPreferences(parsed: unknown, label: string, strict: boolean): Preferences {
  if (strict && (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed))) {
    throw new Error(`${label} verisi nesne değil; kurtarma durduruldu.`);
  }
  return normalizePreferences(parsed, { knownMoods: Object.keys(MOOD_GENRES) });
}

function normalizeLegacyItems(parsed: unknown, label: string, strict: boolean): SavedItem[] {
  if (strict && !Array.isArray(parsed)) {
    throw new Error(`${label} verisi dizi değil; kurtarma durduruldu.`);
  }
  return Array.isArray(parsed)
    ? (parsed
        .filter(
          (item) =>
            item && (item.media_type === 'movie' || item.media_type === 'tv') && item.id != null
        )
        .map(normalizeSavedItem)
        .filter(Boolean) as SavedItem[])
    : [];
}

function normalizeLegacyFavoriteActors(parsed: unknown, label: string, strict: boolean): FavoriteActorInfo[] {
  if (strict && !Array.isArray(parsed)) {
    throw new Error(`${label} verisi dizi değil; kurtarma durduruldu.`);
  }
  return normalizeFavoriteActors(parsed);
}

function normalizeLegacyDeletedKeys(parsed: unknown, label: string, strict: boolean): Record<string, string> {
  if (strict && (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed))) {
    throw new Error(`${label} verisi nesne değil; kurtarma durduruldu.`);
  }
  return normalizeDeletedKeys(parsed);
}

export function loadProfilePreferences(profileId: string): Preferences {
  try {
    return normalizePreferences(
      JSON.parse(localStorage.getItem(preferencesStorageKey(profileId)) || '{}'),
      { knownMoods: Object.keys(MOOD_GENRES) }
    );
  } catch {
    return { ...EMPTY_PREFERENCES };
  }
}

export function loadProfileItems(profileId: string): SavedItem[] {
  try {
    const stored = localStorage.getItem(listStorageKey(profileId)) || '[]';
    const parsed = JSON.parse(stored);
    return Array.isArray(parsed)
      ? (parsed
          .filter(
            (item) =>
              item && (item.media_type === 'movie' || item.media_type === 'tv') && item.id != null
          )
          .map(normalizeSavedItem)
          .filter(Boolean) as SavedItem[])
      : [];
  } catch {
    return [];
  }
}

export function loadFavoriteActors(profileId: string): FavoriteActorInfo[] {
  try {
    const stored = localStorage.getItem(favActorsStorageKey(profileId));
    return stored ? normalizeFavoriteActors(JSON.parse(stored)) : [];
  } catch {
    return [];
  }
}

export function loadDeletedKeys(profileId: string): Record<string, string> {
  try {
    const stored = localStorage.getItem(deletedKeysStorageKey(profileId));
    return stored ? normalizeDeletedKeys(JSON.parse(stored)) : {};
  } catch {
    return {};
  }
}

/** Salt okunur Android kurtarma kaynağı: bozuk JSON sessizce boş sayılmaz. */
function loadProfilePreferencesStrict(profileId: string): Preferences {
  const raw = localStorage.getItem(preferencesStorageKey(profileId));
  if (raw === null) return { ...EMPTY_PREFERENCES };
  const label = preferencesStorageKey(profileId);
  return normalizeLegacyPreferences(parseLegacyJson(raw, label, true), label, true);
}

function loadProfileItemsStrict(profileId: string): SavedItem[] {
  const raw = localStorage.getItem(listStorageKey(profileId));
  if (raw === null) return [];
  const label = listStorageKey(profileId);
  return normalizeLegacyItems(parseLegacyJson(raw, label, true), label, true);
}

function loadFavoriteActorsStrict(profileId: string): FavoriteActorInfo[] {
  const raw = localStorage.getItem(favActorsStorageKey(profileId));
  if (raw === null) return [];
  const label = favActorsStorageKey(profileId);
  return normalizeLegacyFavoriteActors(parseLegacyJson(raw, label, true), label, true);
}

function loadDeletedKeysStrict(profileId: string): Record<string, string> {
  const raw = localStorage.getItem(deletedKeysStorageKey(profileId));
  if (raw === null) return {};
  const label = deletedKeysStorageKey(profileId);
  return normalizeLegacyDeletedKeys(parseLegacyJson(raw, label, true), label, true);
}

function createDefaultProfile(name: string): Profile {
  return {
    id: 'PROFILE-DEFAULT',
    name,
    createdAt: new Date().toISOString(),
    preferences: { ...EMPTY_PREFERENCES },
    items: [],
  };
}

/**
 * localStorage'daki profil tanımlarını, izole liste/tercih anahtarlarıyla
 * birleştirerek yükler. Aynı kanonik kimliğe düşen kayıtlar kayıpsız birleştirilir.
 */
function loadProfilesFromBrowserStorage(strict = false): Profile[] {
  try {
    const readPreferences = strict ? loadProfilePreferencesStrict : loadProfilePreferences;
    const readItems = strict ? loadProfileItemsStrict : loadProfileItems;
    const readFavoriteActors = strict ? loadFavoriteActorsStrict : loadFavoriteActors;
    const readDeletedKeys = strict ? loadDeletedKeysStrict : loadDeletedKeys;
    let stored: unknown = null;
    const rawProfiles = localStorage.getItem(PROFILES_STORAGE);
    if (rawProfiles !== null) {
      const parsedProfiles = parseLegacyJson(rawProfiles, PROFILES_STORAGE, strict);
      if (parsedProfiles !== undefined) {
        if (strict && !Array.isArray(parsedProfiles)) {
          throw new Error(`${PROFILES_STORAGE} verisi dizi değil; kurtarma durduruldu.`);
        }
        stored = parsedProfiles;
      }
    }
    const profiles: Profile[] = [];
    if (Array.isArray(stored)) {
      for (const p of stored) {
        const canonicalId = normalizeProfileId(p?.id);
        if (!p || !canonicalId || typeof p.name !== 'string') continue;
        // Eski localStorage anahtarları ham profileId ile yazılmış olabilir;
        // ilk açılışta veriyi eski anahtardan oku, sonraki kayıt kanonik anahtarı yazar.
        const storageId = p.id as string;
        const delKeys = readDeletedKeys(storageId);
        const loaded: Profile = {
          id: canonicalId,
          name: p.name.slice(0, 40),
          createdAt: p.createdAt || '',
          isDemo: Boolean(p.isDemo),
          preferences: readPreferences(storageId),
          items: readItems(storageId),
          favoriteActors: readFavoriteActors(storageId),
          ...(Object.keys(delKeys).length > 0 ? { deleted_keys: delKeys } : {}),
        };
        const existing = profiles.find((profile) => profile.id === canonicalId);
        if (existing) {
          existing.items = dedupeItems([...existing.items, ...loaded.items]);
          existing.favoriteActors = normalizeFavoriteActors([
            ...(existing.favoriteActors || []),
            ...(loaded.favoriteActors || []),
          ]);
          existing.preferences = normalizePreferences({
            ...existing.preferences,
            disliked: [...(existing.preferences.disliked || []), ...(loaded.preferences.disliked || [])],
            hidden: [...(existing.preferences.hidden || []), ...(loaded.preferences.hidden || [])],
            providers: [...(existing.preferences.providers || []), ...(loaded.preferences.providers || [])],
            mood: existing.preferences.mood || loaded.preferences.mood,
            reminders: existing.preferences.reminders || loaded.preferences.reminders,
            notified: [...(existing.preferences.notified || []), ...(loaded.preferences.notified || [])],
          });
          const mergedDeleted = normalizeDeletedKeys({
            ...(existing.deleted_keys || {}),
            ...(loaded.deleted_keys || {}),
          });
          if (Object.keys(mergedDeleted).length) existing.deleted_keys = mergedDeleted;
          existing.isDemo = Boolean(existing.isDemo && loaded.isDemo);
        } else {
          profiles.push(loaded);
        }
      }
    }
    if (profiles.length) return profiles;
    // Very old installs may have profile-scoped keys but no profiles[] index.
    // Discover every supported profile data family, not only watchlist/preferences:
    // a profile may legitimately contain only favorite actors or tombstones.
    const legacyIds = collectLegacyProfileStorageIds();
    for (const storageId of legacyIds) {
      const id = normalizeProfileId(storageId);
      if (!id) continue;
      const legacyDeletedKeys = readDeletedKeys(storageId);
      profiles.push({
        id, name: 'Profilim', createdAt: '', preferences: readPreferences(storageId),
        items: readItems(storageId), favoriteActors: readFavoriteActors(storageId),
        ...(Object.keys(legacyDeletedKeys).length ? { deleted_keys: legacyDeletedKeys } : {}),
      });
    }
    if (profiles.length) return profiles;
    const legacyName = localStorage.getItem(PROFILE_STORAGE) || '';
    return [createDefaultProfile(legacyName || 'Profilim')];
  } catch (error) {
    if (strict) throw error;
    return [createDefaultProfile('Profilim')];
  }
}

export function loadInitialProfiles(): Profile[] {
  return isNativeAndroid() ? [] : loadProfilesFromBrowserStorage();
}

/** Read-only compatibility source used only when Android Room has no profiles. */
function collectLegacyProfileStorageIds(): Set<string> {
  const ids = new Set<string>();
  const profilePrefix = 'cinetrack.profile.';
  const profileSuffixes = ['.watchlist.v1', '.preferences.v1'];
  const favoritePrefix = 'cinetrack_fav_actors_';
  const deletedPrefix = 'cinetrack_deleted_keys_';

  for (let index = 0; index < localStorage.length; index += 1) {
    const key = localStorage.key(index) || '';
    if (key.startsWith(profilePrefix)) {
      const suffix = profileSuffixes.find((candidate) => key.endsWith(candidate));
      if (suffix) ids.add(key.slice(profilePrefix.length, -suffix.length));
    } else if (key.startsWith(favoritePrefix)) {
      ids.add(key.slice(favoritePrefix.length));
    } else if (key.startsWith(deletedPrefix)) {
      ids.add(key.slice(deletedPrefix.length));
    }
  }
  return ids;
}

/** Read-only compatibility source used only when Android Room has no profiles. */
export function hasLegacyProfileDataForAndroid(): boolean {
  try {
    if (
      hasPersistedProfilesInStorage() ||
      localStorage.getItem(PROFILE_STORAGE) ||
      localStorage.getItem(PROFILES_STORAGE) !== null
    ) {
      return true;
    }
    return collectLegacyProfileStorageIds().size > 0;
  } catch {
    return false;
  }
}

export function loadLegacyProfilesForAndroid(): Profile[] {
  // Bozuk JSON sessizce boş sayılmaz; hata raporlanır ve Room'a yazım yapılmaz.
  return loadProfilesFromBrowserStorage(true);
}

export function loadLegacyActiveProfileId(profiles: Profile[]): string {
  try {
    const active = normalizeProfileId(localStorage.getItem(ACTIVE_PROFILE_STORAGE));
    return active && profiles.some((profile) => profile.id === active) ? active : profiles[0]?.id ?? '';
  } catch {
    return profiles[0]?.id ?? '';
  }
}

export function loadActiveProfileId(profiles: Profile[]): string {
  // Android: Browser Storage'dan aktif profil okunmaz; Room facade kullanılır.
  if (isNativeAndroid()) return profiles[0]?.id ?? '';
  try {
    const active = normalizeProfileId(localStorage.getItem(ACTIVE_PROFILE_STORAGE));
    return active && profiles.some((p) => p.id === active) ? active : profiles[0].id;
  } catch {
    return profiles[0].id;
  }
}

export function loadDislikedCache(): unknown[] {
  // Android: türetilmiş önbellek tarayıcı deposundan okunmaz.
  if (isNativeAndroid()) return [];
  try {
    const cache = JSON.parse(localStorage.getItem(DISLIKED_CACHE_STORAGE) || '{}');
    return Object.values(cache);
  } catch {
    return [];
  }
}
