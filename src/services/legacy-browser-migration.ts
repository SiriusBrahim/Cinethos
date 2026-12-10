import { normalizeProfileId } from '../core/profile-id.ts';
import type { LegacyBrowserSnapshot } from './legacy-browser-snapshot.ts';
import { inspectLegacyBrowserSnapshot } from './legacy-browser-comparison.ts';

export interface LegacyBrowserMigrationProfile {
  id: string;
  name: string;
  createdAt: string;
  preferences: Record<string, unknown>;
  items: Record<string, unknown>[];
  favoriteActors: Record<string, unknown>[];
  deleted_keys: Record<string, string>;
  isDemo: boolean;
}

export interface LegacyBrowserMigrationDocument {
  version: 4;
  schemaVersion: 3;
  engineVersion: string;
  activeProfileId: string;
  profiles: LegacyBrowserMigrationProfile[];
  cinemaKunye: Record<string, unknown>;
  exportedAt: string;
}

const MAX_PROFILES = 20;
const MAX_ITEMS_PER_PROFILE = 25_000;
const MAX_FAVORITE_ACTORS = 100;
const MAX_TOMBSTONES = 2_000;
const MAX_DOCUMENT_BYTES = 25 * 1024 * 1024;
const ITEM_ID_PATTERN = /^([1-9][0-9]{0,11}|custom-[A-Za-z0-9_-]{1,80})$/;
const MEDIA_KEY_PATTERN = /^(movie|tv)[:-]([1-9][0-9]{0,11}|custom-[A-Za-z0-9_-]{1,80})$/;

// These are device, cache, legacy-fallback or default UI metadata, not profile data.
// A non-default hide-listed setting is rejected because it needs a separate UI-preference migration.
const NON_PROFILE_KEYS = new Set([
  'cinethos.cloud.device.v1',
  'cinetrack.profile.v1',
  'cinetrack_hide_listed_items',
  'cinetrack_idb_depot_versions_v1',
  'ct:auto-backup-meta',
  'cinetrack.dirty.v2',
  'cinetrack_disliked_cache',
]);

function asRecord(value: unknown, label: string): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    throw new Error(`${label} bir nesne olmalı.`);
  }
  return value as Record<string, unknown>;
}

function parseStoredJson(value: string | undefined, label: string): unknown {
  if (value === undefined) throw new Error(`${label} kaynağı bulunamadı.`);
  try {
    return JSON.parse(value) as unknown;
  } catch {
    throw new Error(`${label} geçerli JSON değil.`);
  }
}

function canonicalJson(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value) ?? 'undefined';
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  const record = value as Record<string, unknown>;
  return `{${Object.keys(record).sort().map((key) => `${JSON.stringify(key)}:${canonicalJson(record[key])}`).join(',')}}`;
}

function itemKey(item: Record<string, unknown>, label: string): string {
  const mediaType = item.media_type;
  const id = item.id;
  const validId = typeof id === 'number'
    ? Number.isSafeInteger(id) && id > 0
    : typeof id === 'string' && ITEM_ID_PATTERN.test(id);
  if ((mediaType !== 'movie' && mediaType !== 'tv') || !validId) {
    throw new Error(`${label}: geçersiz medya türü veya kimliği.`);
  }
  if (!['watching', 'watchlist', 'completed'].includes(String(item.status))) {
    throw new Error(`${label}: geçersiz izleme durumu.`);
  }
  return `${mediaType}:${String(id)}`;
}

function indexedDbStore(
  snapshot: LegacyBrowserSnapshot,
  databaseName: string,
  storeName: string,
) {
  return snapshot.indexedDb.stores.find((store) =>
    store.databaseName === databaseName && store.storeName === storeName
  );
}

function verifyMirrorInventory(snapshot: LegacyBrowserSnapshot, profileIds: string[]): void {
  const expectedIds = new Set(profileIds);
  const policies = [
    { databaseName: 'cinetrack-user-lists-db', storeName: 'ct_user_lists', prefix: 'lists:' },
    { databaseName: 'cinetrack-profile-db', storeName: 'ct_profile', prefix: 'profile:' },
  ];
  for (const policy of policies) {
    const store = indexedDbStore(snapshot, policy.databaseName, policy.storeName);
    if (!store) continue;
    for (const entry of store.entries) {
      if (typeof entry.key !== 'string' || !entry.key.startsWith(policy.prefix)) {
        throw new Error(`${policy.databaseName}/${policy.storeName} içinde tanınmayan mirror anahtarı var.`);
      }
      const profileId = entry.key.slice(policy.prefix.length);
      if (!profileId || !expectedIds.has(profileId)) {
        throw new Error(`${policy.databaseName}/${policy.storeName} içinde profil tanımlarında bulunmayan mirror kaydı var: ${entry.key}`);
      }
    }
  }
}

function verifyKnownMirrors(
  snapshot: LegacyBrowserSnapshot,
  profileId: string,
  items: Record<string, unknown>[],
  favoriteActors: Record<string, unknown>[],
  preferences: Record<string, unknown>,
  profileName: string,
): string | null {
  const listStore = indexedDbStore(snapshot, 'cinetrack-user-lists-db', 'ct_user_lists');
  const mirrorList = listStore?.entries.find((entry) => entry.key === `lists:${profileId}`)?.value;
  if (mirrorList !== undefined) {
    if (!Array.isArray(mirrorList)) throw new Error(`ct_user_lists aynası dizi değil: ${profileId}`);
    const sourceMap = new Map(items.map((item) => [itemKey(item, profileId), String(item.status)]));
    const mirrorMap = new Map<string, string>();
    for (const [index, raw] of mirrorList.entries()) {
      const item = asRecord(raw, `ct_user_lists[${profileId}][${index}]`);
      const key = itemKey(item, `ct_user_lists[${profileId}][${index}]`);
      if (mirrorMap.has(key)) throw new Error(`ct_user_lists aynasında yinelenen kayıt: ${key}`);
      mirrorMap.set(key, String(item.status));
    }
    if (sourceMap.size !== mirrorMap.size || [...sourceMap].some(([key, status]) => mirrorMap.get(key) !== status)) {
      throw new Error(`localStorage / ct_user_lists kayıtları uyuşmuyor: ${profileId}`);
    }
  }

  const profileStore = indexedDbStore(snapshot, 'cinetrack-profile-db', 'ct_profile');
  const mirrorProfile = profileStore?.entries.find((entry) => entry.key === `profile:${profileId}`)?.value;
  if (mirrorProfile !== undefined) {
    const mirror = asRecord(mirrorProfile, `ct_profile[${profileId}]`);
    if (mirror.profileId !== undefined && mirror.profileId !== profileId) {
      throw new Error(`ct_profile profil kimliği uyuşmuyor: ${profileId}`);
    }
    if (mirror.name !== undefined && (typeof mirror.name !== 'string' || mirror.name.trim() !== profileName.trim())) {
      throw new Error(`localStorage / ct_profile profil adı uyuşmuyor: ${profileId}`);
    }
    const mirrorPreferences = asRecord(mirror.preferences, `ct_profile.preferences[${profileId}]`);
    if (canonicalJson(preferences) !== canonicalJson(mirrorPreferences)) {
      throw new Error(`localStorage / ct_profile tercihleri uyuşmuyor: ${profileId}`);
    }
    if (mirror.favoriteActors !== undefined) {
      if (!Array.isArray(mirror.favoriteActors)) {
        throw new Error(`ct_profile favori oyuncu aynası dizi değil: ${profileId}`);
      }
      const actorSignature = (values: Record<string, unknown>[], label: string) => values.map((actor, index) => {
        const id = actor.id;
        const name = actor.name;
        if (!(typeof id === 'number' || typeof id === 'string') || !String(id).trim() ||
          typeof name !== 'string' || !name.trim()) {
          throw new Error(`${label}[${index}] geçersiz oyuncu kaydı.`);
        }
        return `${String(id)}:${name.trim()}`;
      }).sort();
      const mirrorActors = mirror.favoriteActors.map((actor, index) =>
        asRecord(actor, `ct_profile.favoriteActors[${profileId}][${index}]`)
      );
      if (canonicalJson(actorSignature(favoriteActors, 'localStorage.favoriteActors')) !==
        canonicalJson(actorSignature(mirrorActors, 'ct_profile.favoriteActors'))) {
        throw new Error(`localStorage / ct_profile favori oyuncuları uyuşmuyor: ${profileId}`);
      }
    }
    if (mirror.theme !== undefined && typeof mirror.theme !== 'string') {
      throw new Error(`ct_profile tema değeri geçersiz: ${profileId}`);
    }
    return typeof mirror.theme === 'string' && mirror.theme.trim() ? mirror.theme : null;
  }
  return null;
}

/**
 * Builds a strict, read-only v4 import document from the authoritative browser
 * localStorage records. IndexedDB list/profile mirrors are consistency checks,
 * never a second import source. No browser or Room storage is mutated.
 */
export function buildLegacyBrowserMigrationDocument(
  snapshot: LegacyBrowserSnapshot,
): LegacyBrowserMigrationDocument {
  const inventory = inspectLegacyBrowserSnapshot(snapshot);
  if (inventory.issues.length) {
    throw new Error(`Tarayıcı kaynağında doğrulama sorunu var: ${inventory.issues.join('; ')}`);
  }
  if (inventory.profiles.length === 0 || inventory.profiles.length > MAX_PROFILES) {
    throw new Error(`Profil sayısı 1-${MAX_PROFILES} aralığında olmalı.`);
  }
  if (!inventory.activeProfileId || !inventory.profiles.some((profile) => profile.rawProfileId === inventory.activeProfileId)) {
    throw new Error('Aktif profil kimliği, tarayıcı profil listesiyle eşleşmiyor.');
  }

  verifyMirrorInventory(snapshot, inventory.profiles.map((profile) => profile.rawProfileId));
  const values = new Map(snapshot.localStorage.entries.map(({ key, value }) => [key, value]));
  const unclassified = inventory.unclassifiedLocalStorageKeys.filter((key) => !NON_PROFILE_KEYS.has(key));
  if (unclassified.length) {
    throw new Error(`Sınıflandırılmamış localStorage anahtarları var: ${unclassified.join(', ')}`);
  }
  const hideListed = values.get('cinetrack_hide_listed_items');
  if (hideListed !== undefined && hideListed !== '0') {
    throw new Error('cinetrack_hide_listed_items varsayılan dışı; UI tercihi için ayrı aktarım gerekir.');
  }

  // Android Cinethos is intentionally single-profile. Keep the active source
  // profile (the one owning the user's library); discard only genuinely empty
  // secondary shells. Never silently drop data from another profile.
  const activeSource = inventory.profiles.find((profile) => profile.rawProfileId === inventory.activeProfileId);
  if (!activeSource) throw new Error('Aktif profil kaynağı bulunamadı.');
  const hasMeaningfulValue = (value: unknown): boolean => {
    if (value == null || value === false || value === 0) return false;
    if (typeof value === 'string') return value.trim().length > 0;
    if (Array.isArray(value)) return value.length > 0;
    if (typeof value === 'object') return Object.values(value as Record<string, unknown>).some(hasMeaningfulValue);
    return value === true;
  };
  const secondaryProfiles = inventory.profiles.filter((profile) => profile.rawProfileId !== activeSource.rawProfileId);
  const populatedSecondary = secondaryProfiles.filter((profile) =>
    profile.counts.items > 0 ||
    profile.counts.favoriteActors > 0 ||
    profile.counts.tombstones > 0 ||
    hasMeaningfulValue(profile.preferences) ||
    hasMeaningfulValue(profile.theme)
  );
  if (populatedSecondary.length > 0) {
    throw new Error(
      `Tek profil aktarımı güvenli değil: aktif olmayan profillerde veri var (${populatedSecondary.map((profile) => profile.rawProfileId).join(', ')}). Önce bu kayıtlar için açık bir birleştirme kararı gerekir.`
    );
  }
  const profiles: LegacyBrowserMigrationProfile[] = [activeSource].map((source) => {
    const canonicalId = normalizeProfileId(source.rawProfileId);
    if (!canonicalId || canonicalId !== source.rawProfileId) {
      throw new Error(`Profil kimliği otomatik normalizasyon gerektiriyor; eşleme onayı olmadan aktarılamaz: ${source.rawProfileId}`);
    }
    const definition = asRecord(
      parseStoredJson(values.get('cinetrack.profiles.v1'), 'cinetrack.profiles.v1') instanceof Array
        ? (parseStoredJson(values.get('cinetrack.profiles.v1'), 'cinetrack.profiles.v1') as unknown[]).find((entry) =>
            entry && typeof entry === 'object' && !Array.isArray(entry) && (entry as Record<string, unknown>).id === source.rawProfileId
          )
        : undefined,
      `Profil tanımı ${source.rawProfileId}`,
    );
    const itemsRaw = parseStoredJson(values.get(source.storageKeys.items) ?? '[]', source.storageKeys.items);
    const actorsRaw = parseStoredJson(values.get(source.storageKeys.favoriteActors) ?? '[]', source.storageKeys.favoriteActors);
    const preferences = asRecord(
      parseStoredJson(values.get(source.storageKeys.preferences) ?? '{}', source.storageKeys.preferences),
      source.storageKeys.preferences,
    );
    const tombstones = asRecord(
      parseStoredJson(values.get(source.storageKeys.tombstones) ?? '{}', source.storageKeys.tombstones),
      source.storageKeys.tombstones,
    );
    for (const field of ['disliked', 'hidden'] as const) {
      const rawKeys = preferences[field];
      if (rawKeys === undefined) continue;
      if (!Array.isArray(rawKeys) || rawKeys.length > 500) {
        throw new Error(`${source.rawProfileId}: ${field} tercih listesi geçersiz veya sınırı aşıyor.`);
      }
      const seenKeys = new Set<string>();
      for (const rawKey of rawKeys) {
        if (typeof rawKey !== 'string') {
          throw new Error(`${source.rawProfileId}: ${field} içinde metin olmayan medya anahtarı var.`);
        }
        const match = rawKey.match(MEDIA_KEY_PATTERN);
        if (!match || rawKey !== `${match[1]}:${match[2]}` || seenKeys.has(rawKey)) {
          throw new Error(`${source.rawProfileId}: ${field} içinde geçersiz veya yinelenen medya anahtarı var: ${rawKey}`);
        }
        seenKeys.add(rawKey);
      }
    }
    if (!Array.isArray(itemsRaw) || itemsRaw.length > MAX_ITEMS_PER_PROFILE) {
      throw new Error(`${source.rawProfileId}: items dizisi geçersiz veya sınırı aşıyor.`);
    }
    if (!Array.isArray(actorsRaw) || actorsRaw.length > MAX_FAVORITE_ACTORS) {
      throw new Error(`${source.rawProfileId}: favoriteActors dizisi geçersiz veya sınırı aşıyor.`);
    }

    const items = itemsRaw.map((raw, index) => asRecord(raw, `${source.rawProfileId}.items[${index}]`));
    const seenItems = new Set<string>();
    for (const [index, item] of items.entries()) {
      const key = itemKey(item, `${source.rawProfileId}.items[${index}]`);
      if (seenItems.has(key)) throw new Error(`${source.rawProfileId}: yinelenen medya kaydı ${key}`);
      seenItems.add(key);
    }

    const favoriteActors = actorsRaw.map((raw, index) => {
      const actor = asRecord(raw, `${source.rawProfileId}.favoriteActors[${index}]`);
      if (!Number.isSafeInteger(actor.id) || Number(actor.id) <= 0 || typeof actor.name !== 'string' || !actor.name.trim()) {
        throw new Error(`${source.rawProfileId}: geçersiz favori oyuncu kaydı.`);
      }
      return actor;
    });

    const deletedKeys: Record<string, string> = {};
    if (Object.keys(tombstones).length > MAX_TOMBSTONES) {
      throw new Error(`${source.rawProfileId}: tombstone sınırı aşılıyor.`);
    }
    for (const [key, timestamp] of Object.entries(tombstones)) {
      const match = key.match(MEDIA_KEY_PATTERN);
      if (!match || typeof timestamp !== 'string' || !timestamp.trim()) {
        throw new Error(`${source.rawProfileId}: geçersiz tombstone ${key}`);
      }
      const canonicalKey = `${match[1]}:${match[2]}`;
      if (seenItems.has(canonicalKey)) {
        throw new Error(`${source.rawProfileId}: canlı kayıt ve tombstone çakışıyor: ${canonicalKey}`);
      }
      deletedKeys[canonicalKey] = timestamp;
    }

    const legacyTheme = verifyKnownMirrors(snapshot, source.rawProfileId, items, favoriteActors, preferences, source.name);
    const preservedPreferences = legacyTheme ? { ...preferences, theme: legacyTheme } : preferences;
    return {
      id: source.rawProfileId,
      name: source.name || (typeof definition.name === 'string' ? definition.name : 'Profilim'),
      createdAt: typeof definition.createdAt === 'string' ? definition.createdAt : '',
      preferences: preservedPreferences,
      items,
      favoriteActors,
      deleted_keys: deletedKeys,
      isDemo: Boolean(definition.isDemo),
    };
  });

  const rawCinema = parseStoredJson(values.get('ct:cinema-kunye'), 'ct:cinema-kunye');
  const cinemaKunye = asRecord(rawCinema, 'ct:cinema-kunye');
  const entries = asRecord(cinemaKunye.entries, 'ct:cinema-kunye.entries');
  for (const [key, raw] of Object.entries(entries)) {
    const entry = asRecord(raw, `ct:cinema-kunye.entries[${key}]`);
    if (
      !key ||
      entry.contentId !== key ||
      typeof entry.title !== 'string' ||
      !entry.title.trim() ||
      (entry.mediaType !== 'movie' && entry.mediaType !== 'tv') ||
      typeof entry.updatedAt !== 'string' ||
      !Array.isArray(entry.genreIds) ||
      !Array.isArray(entry.genres) ||
      !Array.isArray(entry.actors) ||
      (entry.year !== null && !Number.isInteger(entry.year)) ||
      (entry.tmdbId !== null && !Number.isSafeInteger(entry.tmdbId))
    ) {
      throw new Error(`CinemaKunye kaydı geçersiz veya Room dönüşümünde değişebilir: ${key}`);
    }
  }

  const document: LegacyBrowserMigrationDocument = {
    version: 4,
    schemaVersion: 3,
    engineVersion: '',
    activeProfileId: inventory.activeProfileId,
    profiles,
    cinemaKunye,
    exportedAt: snapshot.capturedAt,
  };
  const serialized = JSON.stringify(document);
  if (new TextEncoder().encode(serialized).byteLength > MAX_DOCUMENT_BYTES) {
    throw new Error('Oluşturulan v4 aktarım belgesi 25 MiB sınırını aşıyor.');
  }
  return document;
}
