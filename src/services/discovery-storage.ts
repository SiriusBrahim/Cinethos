import {
  get as idbGet,
  set as idbSet,
  del as idbDel,
  keys as idbKeys,
  createStore as createIdbStore,
  type UseStore,
} from 'idb-keyval';
import type {
  PersistentTasteMapData,
  TasteMapEntry,
  PersistentCandidatePoolData,
} from '../core/cinetrack-core.ts';
import {
  getTasteMapStorageKey,
  createDefaultTasteMapData,
  createDefaultPoolCursors,
  createDefaultPoolData,
  canonicalizeMediaKey,
  canonicalizeMediaKeyList,
  inferLifecycleRing,
  sanitizeTasteMapEntryImpressions,
  pruneArchivedTasteEntries,
  syncPoolCandidatesWithTasteMap,
  MAX_IMPRESSION_HISTORY_PER_ENTRY,
  POOL_TARGET_CAPACITY,
} from '../core/cinetrack-core.ts';
import { migratePersistentTasteMapData } from '../core/keys.ts';
import { normalizeProfileId } from '../core/profile-id.ts';
import { registerCandidatePoolStorePort } from '../core/candidate-pool-store-port.ts';
import { isNativeAndroid } from './native-android.ts';
import { androidRoomGet, androidRoomSet, androidRoomDelete } from './android-room-kv.ts';

let discoveryHistoryIdbStore: UseStore | undefined;
let candidatePoolIdbStore: UseStore | undefined;
const idbHydratedTasteMaps = new Map<string, PersistentTasteMapData>();
const idbHydratedPools = new Map<string, PersistentCandidatePoolData>();
const inMemoryTasteMapFallback = new Map<string, { storageRef: Storage | null; raw: string }>();
const inMemoryPoolFallback = new Map<string, { storageRef: unknown; raw: string }>();
const pendingCoreIdbWrites = new Set<Promise<void>>();

export function getDiscoveryHistoryIdbStore(): UseStore | undefined {
  // Android: keşif/zevk verisi tarayıcı depolarından değil Room'dan okunur.
  if (isNativeAndroid()) return undefined;
  if (typeof indexedDB === 'undefined') return undefined;
  if (!discoveryHistoryIdbStore) {
    discoveryHistoryIdbStore = createIdbStore('cinetrack-discovery-history-db', 'ct_discovery_history');
  }
  return discoveryHistoryIdbStore;
}

export function getCandidatePoolIdbStore(): UseStore | undefined {
  if (isNativeAndroid()) return undefined;
  if (typeof indexedDB === 'undefined') return undefined;
  if (!candidatePoolIdbStore) {
    candidatePoolIdbStore = createIdbStore('cinetrack-candidate-pool-db', 'ct_candidate_pool');
  }
  return candidatePoolIdbStore;
}


const TASTE_MAP_KEY_PREFIX = 'cinetrack_taste_map_';

/**
 * P0-01-B: Yerel depoda bulunan TÜM zevk haritası profil kimlikleri.
 * Restore sırasında yetim (arşiv dışı) kayıtları fark edebilmek için gerekir.
 */
export async function listPersistentTasteMapProfileIdsAsync(): Promise<string[]> {
  const ids = new Set<string>();

  try {
    if (typeof localStorage !== 'undefined') {
      for (let index = 0; index < localStorage.length; index += 1) {
        const key = localStorage.key(index);
        if (key && key.startsWith(TASTE_MAP_KEY_PREFIX)) {
          ids.add(key.slice(TASTE_MAP_KEY_PREFIX.length));
        }
      }
    }
  } catch {
    // localStorage kapalıysa IDB taraması yeterli
  }

  const store = getDiscoveryHistoryIdbStore();
  if (store) {
    try {
      const allKeys = await idbKeys(store);
      for (const key of allKeys) {
        if (typeof key === 'string' && key.startsWith(TASTE_MAP_KEY_PREFIX)) {
          ids.add(key.slice(TASTE_MAP_KEY_PREFIX.length));
        }
      }
    } catch {
      // IDB taranamıyorsa bellekteki kopyalar kullanılır
    }
  }

  for (const key of idbHydratedTasteMaps.keys()) {
    if (key.startsWith(TASTE_MAP_KEY_PREFIX)) ids.add(key.slice(TASTE_MAP_KEY_PREFIX.length));
  }

  return [...ids];
}

/** Zevk haritasını her iki depodan siler ve silindiğini geri okuyarak doğrular. */
export async function deletePersistentTasteMap(profileId: string): Promise<boolean> {
  const key = getTasteMapStorageKey(profileId);
  const canonicalProfileId = normalizeProfileId(profileId);
  idbHydratedTasteMaps.delete(key);
  inMemoryTasteMapFallback.delete(key);

  if (isNativeAndroid()) {
    if (!canonicalProfileId) return false;
    const deleted = await androidRoomDelete('tasteMap', canonicalProfileId, 'tasteMap');
    if (!deleted.persisted) return false;
    // Geri okuma: kayıt gerçekten gitmiş mi?
    const remaining = await androidRoomGet('tasteMap', canonicalProfileId, 'tasteMap');
    return remaining === null;
  }

  try {
    if (typeof localStorage !== 'undefined') localStorage.removeItem(key);
  } catch {
    // localStorage kapalıysa IDB kontrolü yeterli
  }

  const store = getDiscoveryHistoryIdbStore();
  if (store) {
    try {
      await idbDel(key, store);
    } catch {
      return false;
    }
  }

  // Geri okuma: kayıt gerçekten gitmiş mi?
  try {
    if (typeof localStorage !== 'undefined' && localStorage.getItem(key)) return false;
  } catch {
    // okunamıyorsa IDB kontrolüne devam
  }
  if (store) {
    try {
      const remaining = await idbGet(key, store);
      if (remaining !== undefined && remaining !== null) return false;
    } catch {
      return false;
    }
  }
  return true;
}

/** Yazılan zevk haritasının gerçekten kalıcı olduğunu geri okuyarak doğrular. */
export async function verifyPersistentTasteMap(
  profileId: string,
  expected: PersistentTasteMapData
): Promise<boolean> {
  const key = getTasteMapStorageKey(profileId);
  const expectedJson = JSON.stringify(expected);
  if (isNativeAndroid()) {
    const canonicalProfileId = normalizeProfileId(profileId);
    if (!canonicalProfileId) return false;
    const stored = await androidRoomGet<PersistentTasteMapData>('tasteMap', canonicalProfileId, 'tasteMap');
    return Boolean(stored) && JSON.stringify(stored) === expectedJson;
  }
  const store = getDiscoveryHistoryIdbStore();
  if (store) {
    try {
      const stored = await idbGet<PersistentTasteMapData>(key, store);
      if (!stored) return false;
      return JSON.stringify(stored) === expectedJson;
    } catch {
      return false;
    }
  }
  try {
    if (typeof localStorage === 'undefined') return false;
    return localStorage.getItem(key) === expectedJson;
  } catch {
    return false;
  }
}

export function trackCoreIdbWrite(promise: Promise<void>): void {
  pendingCoreIdbWrites.add(promise);
  void promise.finally(() => {
    pendingCoreIdbWrites.delete(promise);
  });
}

export async function flushCoreIdbWrites(): Promise<void> {
  await Promise.allSettled(Array.from(pendingCoreIdbWrites));
}

export function resetCoreIdbMirrorsForTests(): void {
  idbHydratedTasteMaps.clear();
  idbHydratedPools.clear();
  inMemoryTasteMapFallback.clear();
  inMemoryPoolFallback.clear();
  discoveryHistoryIdbStore = undefined;
  candidatePoolIdbStore = undefined;
}

function compactTasteMapForQuota(data: PersistentTasteMapData): PersistentTasteMapData {
  const lastKeysSet = new Set(canonicalizeMediaKeyList(data.lastRecommendedKeys || []));
  const compactEntries: Record<string, TasteMapEntry> = {};
  for (const [k, v] of Object.entries(data.entries || {})) {
    if (!v) continue;
    compactEntries[k] = {
      ...v,
      overview: lastKeysSet.has(k)
        ? (v.overview || '').slice(0, 320)
        : (v.overview || '').slice(0, 120),
      impressionHistory: Array.isArray(v.impressionHistory) ? v.impressionHistory.slice(-10) : [],
    };
  }

  const prunedArchived = pruneArchivedTasteEntries(data.archivedEntries || {}, 100);
  const compactArchived: Record<string, TasteMapEntry> = {};
  for (const [k, v] of Object.entries(prunedArchived)) {
    if (!v) continue;
    if (v.status === 'active' && (v.shownCount || 0) === 0 && (v.skippedCount || 0) === 0) {
      continue;
    }
    compactArchived[k] = {
      ...v,
      overview: '',
      impressionHistory: Array.isArray(v.impressionHistory) ? v.impressionHistory.slice(-5) : [],
    };
  }

  return {
    ...data,
    entries: compactEntries,
    archivedEntries: compactArchived,
  };
}

export function sanitizeLoadedTasteMapObject(
  profileId: string,
  rawParsed: any
): { loadedData: PersistentTasteMapData; needsMigrationWrite: boolean } | null {
  if (!rawParsed || typeof rawParsed.entries !== 'object') return null;
  const migration = migratePersistentTasteMapData(rawParsed, MAX_IMPRESSION_HISTORY_PER_ENTRY);
  const parsed = migration.data;
  const lastRecommendedKeys: string[] = canonicalizeMediaKeyList(parsed.lastRecommendedKeys || []);
  let needsMigrationWrite = migration.changed;

  const sanitizedEntries: Record<string, TasteMapEntry> = {};
  for (const [k, v] of Object.entries(parsed.entries || {})) {
    const sanitized = sanitizeTasteMapEntryImpressions(v as TasteMapEntry);
    const mediaKey = canonicalizeMediaKey(sanitized.mediaKey || k);
    const inferredRing = inferLifecycleRing(mediaKey, sanitized, lastRecommendedKeys);
    if (sanitized.ring !== inferredRing || sanitized.initialRing !== 'ring0' || k !== mediaKey) {
      needsMigrationWrite = true;
    }
    sanitizedEntries[mediaKey] = {
      ...sanitized,
      mediaKey,
      ring: inferredRing,
      initialRing: 'ring0',
    };
  }

  const sanitizedArchived: Record<string, TasteMapEntry> = {};
  if (parsed.archivedEntries && typeof parsed.archivedEntries === 'object') {
    for (const [k, v] of Object.entries(parsed.archivedEntries)) {
      const sanitized = sanitizeTasteMapEntryImpressions(v as TasteMapEntry);
      const mediaKey = canonicalizeMediaKey(sanitized.mediaKey || k);
      if (sanitizedEntries[mediaKey]) {
        needsMigrationWrite = true;
        continue;
      }
      const inferredRing = inferLifecycleRing(mediaKey, sanitized, lastRecommendedKeys);
      if (sanitized.ring !== inferredRing || sanitized.initialRing !== 'ring0' || k !== mediaKey) {
        needsMigrationWrite = true;
      }
      sanitizedArchived[mediaKey] = {
        ...sanitized,
        mediaKey,
        ring: inferredRing,
        initialRing: 'ring0',
      };
    }
  }

  const loadedData: PersistentTasteMapData = {
    profileId,
    profileSignature: parsed.profileSignature || '',
    profileSnapshot: parsed.profileSnapshot || undefined,
    algorithmVersion: parsed.algorithmVersion || undefined,
    weightsSignature: parsed.weightsSignature || undefined,
    updatedAt: parsed.updatedAt || new Date().toISOString(),
    entries: sanitizedEntries,
    archivedEntries: sanitizedArchived,
    lastRecommendedKeys,
    lastBatchTimestamp: parsed.lastBatchTimestamp || null,
    cachedBalancedItems: Array.isArray(parsed.cachedBalancedItems) ? parsed.cachedBalancedItems : undefined,
    lastTargetType: parsed.lastTargetType || undefined,
    lastExplanation: parsed.lastExplanation || undefined,
    summary: parsed.summary || undefined,
  };
  return { loadedData, needsMigrationWrite };
}

export async function hydrateDiscoveryHistoryIdb(profileId: string): Promise<PersistentTasteMapData> {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) return createDefaultTasteMapData(profileId);
  const key = getTasteMapStorageKey(canonicalProfileId);
  if (isNativeAndroid()) {
    // Android: zevk haritası yalnızca Room'dan okunur.
    const raw = await androidRoomGet<PersistentTasteMapData>('tasteMap', canonicalProfileId, 'tasteMap');
    if (raw && typeof raw.entries === 'object') {
      const sanitized = sanitizeLoadedTasteMapObject(canonicalProfileId, raw);
      if (sanitized) {
        idbHydratedTasteMaps.set(key, sanitized.loadedData);
        return sanitized.loadedData;
      }
    }
    return createDefaultTasteMapData(canonicalProfileId);
  }
  const store = getDiscoveryHistoryIdbStore();
  if (store) {
    try {
      let sourceKey = key;
      let idbVal = await idbGet<PersistentTasteMapData>(key, store);
      if (!idbVal) {
        const allKeys = await idbKeys(store);
        const legacyKey = allKeys.find(
          (candidate) =>
            typeof candidate === 'string' &&
            candidate.startsWith(TASTE_MAP_KEY_PREFIX) &&
            normalizeProfileId(candidate.slice(TASTE_MAP_KEY_PREFIX.length)) === canonicalProfileId
        );
        if (typeof legacyKey === 'string') {
          sourceKey = legacyKey;
          idbVal = await idbGet<PersistentTasteMapData>(legacyKey, store);
        }
      }
      if (idbVal && typeof idbVal.entries === 'object') {
        const sanitized = sanitizeLoadedTasteMapObject(canonicalProfileId, idbVal);
        if (sanitized) {
          idbHydratedTasteMaps.set(key, sanitized.loadedData);
          if (sourceKey !== key || sanitized.needsMigrationWrite) {
            savePersistentTasteMap(canonicalProfileId, sanitized.loadedData);
          }
          return sanitized.loadedData;
        }
      }
    } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
  }
  return loadPersistentTasteMap(canonicalProfileId);
}

export function loadPersistentTasteMap(profileId: string): PersistentTasteMapData {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) return createDefaultTasteMapData(profileId);
  const key = getTasteMapStorageKey(canonicalProfileId);
  // Room'dan hidrasyon bellekteki kopyayı doldurur; Android'de başka kaynak yok.
  if (idbHydratedTasteMaps.has(key)) {
    return idbHydratedTasteMaps.get(key) as PersistentTasteMapData;
  }
  if (isNativeAndroid()) return createDefaultTasteMapData(canonicalProfileId);
  const store = getDiscoveryHistoryIdbStore();

  try {
    if (typeof localStorage !== 'undefined') {
      const fallback = inMemoryTasteMapFallback.get(key);
      let sourceKey = key;
      let raw = localStorage.getItem(key);
      if (!raw) {
        for (let index = 0; index < localStorage.length; index += 1) {
          const candidate = localStorage.key(index);
          if (
            candidate &&
            candidate.startsWith(TASTE_MAP_KEY_PREFIX) &&
            normalizeProfileId(candidate.slice(TASTE_MAP_KEY_PREFIX.length)) === canonicalProfileId
          ) {
            sourceKey = candidate;
            raw = localStorage.getItem(candidate);
            break;
          }
        }
      }
      if (fallback && fallback.storageRef === localStorage && sourceKey === key) {
        raw = fallback.raw;
      } else if (fallback && fallback.storageRef !== localStorage) {
        inMemoryTasteMapFallback.delete(key);
      }
      if (raw) {
        const rawParsed = JSON.parse(raw);
        const sanitized = sanitizeLoadedTasteMapObject(canonicalProfileId, rawParsed);
        if (sanitized) {
          if (store || sanitized.needsMigrationWrite || sourceKey !== key) {
            savePersistentTasteMap(canonicalProfileId, sanitized.loadedData);
          }
          return sanitized.loadedData;
        }
      }
    }
  } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
  return createDefaultTasteMapData(profileId);
}

export function savePersistentTasteMap(profileId: string, data: PersistentTasteMapData): void {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) throw new Error('Geçersiz profil kimliği; zevk haritası kaydedilemedi.');
  const key = getTasteMapStorageKey(canonicalProfileId);
  const normalizedData: PersistentTasteMapData = {
    ...data,
    profileId: canonicalProfileId,
    lastRecommendedKeys: canonicalizeMediaKeyList(data.lastRecommendedKeys || []),
    archivedEntries: pruneArchivedTasteEntries(data.archivedEntries || {}),
  };

  if (isNativeAndroid()) {
    idbHydratedTasteMaps.set(key, normalizedData);
    inMemoryTasteMapFallback.delete(key);
    trackCoreIdbWrite(
      androidRoomSet('tasteMap', canonicalProfileId, 'tasteMap', normalizedData).then((result) => {
        if (!result.persisted) {
          console.error('[AndroidRoom] Taste map write failed:', result.error);
        }
      })
    );
    return;
  }

  const store = getDiscoveryHistoryIdbStore();
  if (store) {
    idbHydratedTasteMaps.set(key, normalizedData);
    inMemoryTasteMapFallback.delete(key);
    try {
      if (typeof localStorage !== 'undefined') {
        localStorage.removeItem(key);
      }
    } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
    trackCoreIdbWrite(
      idbSet(key, normalizedData, store).catch((err) => {
        console.warn('[Cinethos] Discovery history IDB write failed:', err);
      })
    );
    return;
  }

  if (typeof localStorage === 'undefined') return;

  const serialized = JSON.stringify(normalizedData);
  try {
    localStorage.setItem(key, serialized);
    inMemoryTasteMapFallback.delete(key);
    return;
  } catch {
    const compacted = compactTasteMapForQuota(normalizedData);
    const compactSerialized = JSON.stringify(compacted);
    try {
      localStorage.setItem(key, compactSerialized);
      inMemoryTasteMapFallback.delete(key);
    } catch {
      inMemoryTasteMapFallback.set(key, {
        storageRef: localStorage,
        raw: compactSerialized,
      });
    }
  }
}

export async function hydrateCandidatePoolsIdb(
  profileId: string
): Promise<{ movie: PersistentCandidatePoolData; tv: PersistentCandidatePoolData }> {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) {
    return { movie: createDefaultPoolData('movie'), tv: createDefaultPoolData('tv') };
  }
  if (isNativeAndroid()) {
    // Android: aday havuzları yalnızca Room'dan okunur.
    for (const mediaType of ['movie', 'tv'] as const) {
      const stored = await androidRoomGet<PersistentCandidatePoolData>(
        'candidatePoolUserData',
        canonicalProfileId,
        mediaType
      );
      if (stored && stored.mediaType === mediaType && Array.isArray(stored.items)) {
        idbHydratedPools.set(`cinetrack_pool_${mediaType}_${canonicalProfileId}`, {
          mediaType,
          updatedAt: stored.updatedAt || new Date().toISOString(),
          items: stored.items,
          cursors: { ...createDefaultPoolCursors(), ...(stored.cursors || {}) },
        });
      }
    }
    return {
      movie: loadPersistentPoolData(canonicalProfileId, 'movie'),
      tv: loadPersistentPoolData(canonicalProfileId, 'tv'),
    };
  }
  const store = getCandidatePoolIdbStore();
  if (store) {
    for (const mediaType of ['movie', 'tv'] as const) {
      const prefix = `cinetrack_pool_${mediaType}_`;
      const key = `${prefix}${canonicalProfileId}`;
      try {
        let sourceKey = key;
        let idbVal = await idbGet<PersistentCandidatePoolData>(key, store);
        if (!idbVal) {
          const allKeys = await idbKeys(store);
          const legacyKey = allKeys.find(
            (candidate) =>
              typeof candidate === 'string' &&
              candidate.startsWith(prefix) &&
              normalizeProfileId(candidate.slice(prefix.length)) === canonicalProfileId
          );
          if (typeof legacyKey === 'string') {
            sourceKey = legacyKey;
            idbVal = await idbGet<PersistentCandidatePoolData>(legacyKey, store);
          }
        }
        if (idbVal && idbVal.mediaType === mediaType && Array.isArray(idbVal.items)) {
          const normalizedPool = {
            mediaType,
            updatedAt: idbVal.updatedAt || new Date().toISOString(),
            items: idbVal.items,
            cursors: {
              ...createDefaultPoolCursors(),
              ...(idbVal.cursors || {}),
            },
          } as PersistentCandidatePoolData;
          idbHydratedPools.set(key, normalizedPool);
          if (sourceKey !== key) savePersistentPoolData(canonicalProfileId, normalizedPool);
          try {
            if (typeof localStorage !== 'undefined') localStorage.removeItem(key);
          } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
        }
      } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
    }
  }
  return {
    movie: loadPersistentPoolData(canonicalProfileId, 'movie'),
    tv: loadPersistentPoolData(canonicalProfileId, 'tv'),
  };
}

export function loadPersistentPoolData(
  profileId: string,
  mediaType: 'movie' | 'tv'
): PersistentCandidatePoolData {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) return createDefaultPoolData(mediaType);
  const key = `cinetrack_pool_${mediaType}_${canonicalProfileId}`;
  if (idbHydratedPools.has(key)) {
    const cached = idbHydratedPools.get(key) as PersistentCandidatePoolData;
    const tasteMap = loadPersistentTasteMap(profileId);
    const syncedItems = syncPoolCandidatesWithTasteMap(cached.items || [], tasteMap);
    return {
      mediaType,
      updatedAt: cached.updatedAt || new Date().toISOString(),
      items: syncedItems,
              cursors: {
          ...createDefaultPoolCursors(),
          ...(cached.cursors || {}),
        },
      };
    }

  if (isNativeAndroid()) return createDefaultPoolData(mediaType);
  const store = getCandidatePoolIdbStore();

  try {
    if (typeof localStorage !== 'undefined') {
      const fallback = inMemoryPoolFallback.get(key);
      let sourceKey = key;
      let raw = localStorage.getItem(key);
      if (!raw) {
        const prefix = `cinetrack_pool_${mediaType}_`;
        for (let index = 0; index < localStorage.length; index += 1) {
          const candidate = localStorage.key(index);
          if (
            candidate &&
            candidate.startsWith(prefix) &&
            normalizeProfileId(candidate.slice(prefix.length)) === canonicalProfileId
          ) {
            sourceKey = candidate;
            raw = localStorage.getItem(candidate);
            break;
          }
        }
      }
      if (fallback && fallback.storageRef === localStorage && sourceKey === key) {
        raw = fallback.raw;
      } else if (fallback && fallback.storageRef !== localStorage) {
        inMemoryPoolFallback.delete(key);
      }
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && parsed.mediaType === mediaType && Array.isArray(parsed.items)) {
          const tasteMap = loadPersistentTasteMap(profileId);
          const syncedItems = syncPoolCandidatesWithTasteMap(parsed.items, tasteMap);
          const loadedPool: PersistentCandidatePoolData = {
            mediaType,
            updatedAt: parsed.updatedAt || new Date().toISOString(),
            items: syncedItems,
            cursors: {
              ...createDefaultPoolCursors(),
              ...(parsed.cursors || {}),
            },
          };
          if (store || sourceKey !== key) {
            savePersistentPoolData(canonicalProfileId, loadedPool);
          }
          return loadedPool;
        }
      }
    }
  } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
  return createDefaultPoolData(mediaType);
}

export function savePersistentPoolData(
  profileId: string,
  data: PersistentCandidatePoolData
): void {
  const canonicalProfileId = normalizeProfileId(profileId);
  if (!canonicalProfileId) throw new Error('Geçersiz profil kimliği; aday havuzu kaydedilemedi.');
  const key = `cinetrack_pool_${data.mediaType}_${canonicalProfileId}`;
  const updatedAt = new Date().toISOString();
  const sliced = data.items.slice(0, POOL_TARGET_CAPACITY);
  const poolRecord: PersistentCandidatePoolData = {
    mediaType: data.mediaType,
    updatedAt,
    items: sliced,
    cursors: data.cursors,
  };

  if (isNativeAndroid()) {
    idbHydratedPools.set(key, poolRecord);
    inMemoryPoolFallback.delete(key);
    trackCoreIdbWrite(
      androidRoomSet('candidatePoolUserData', canonicalProfileId, data.mediaType, poolRecord).then((result) => {
        if (!result.persisted) {
          console.error('[AndroidRoom] Candidate pool write failed:', result.error);
        }
      })
    );
    return;
  }

  const store = getCandidatePoolIdbStore();
  if (store) {
    idbHydratedPools.set(key, poolRecord);
    inMemoryPoolFallback.delete(key);
    try {
      if (typeof localStorage !== 'undefined') {
        localStorage.removeItem(key);
      }
    } catch { /* opsiyonel adım: hata ana akışı etkilemez */ }
    trackCoreIdbWrite(
      idbSet(key, poolRecord, store).catch((err) => {
        console.warn('[Cinethos] Candidate pool IDB write failed:', err);
      })
    );
    return;
  }

  if (typeof localStorage === 'undefined') return;
  const fullPayload = JSON.stringify(poolRecord);
  try {
    localStorage.setItem(key, fullPayload);
    inMemoryPoolFallback.delete(key);
  } catch {
    const compactPayload = JSON.stringify({
      mediaType: data.mediaType,
      updatedAt,
      items: sliced.map((it) => ({
        ...it,
        overview: (it.overview || '').slice(0, 140),
      })),
      cursors: data.cursors,
    });
    try {
      localStorage.setItem(key, compactPayload);
      inMemoryPoolFallback.delete(key);
    } catch {
      inMemoryPoolFallback.set(key, {
        storageRef: localStorage,
        raw: compactPayload,
      });
    }
  }
}

registerCandidatePoolStorePort({
  hydrateDiscoveryHistory: hydrateDiscoveryHistoryIdb,
  hydrateCandidatePools: hydrateCandidatePoolsIdb,
  loadPool: loadPersistentPoolData,
  savePool: savePersistentPoolData,
  resetMirrors: resetCoreIdbMirrorsForTests,
});
