import type { LegacyBrowserSnapshot, LegacyIndexedDbStoreSnapshot } from './legacy-browser-snapshot.ts';

export const LEGACY_PRESERVED_USER_STORES = [
  { databaseName: 'cinetrack-discovery-history-db', storeName: 'ct_discovery_history', purpose: 'profile-taste-map' },
  { databaseName: 'cinetrack-offline-queue-db', storeName: 'cinetrack_offline_queue_store', purpose: 'pending-sync-document' },
  { databaseName: 'cinetrack-surfaced-db', storeName: 'ct_surfaced', purpose: 'recommendation-exposure-history' },
  { databaseName: 'cinetrack-skip-log-db', storeName: 'ct_skip_log', purpose: 'profile-skip-feedback' },
  { databaseName: 'cinetrack-ui-prefs-db', storeName: 'ct_ui_prefs', purpose: 'profile-ui-preferences' },
] as const;

export interface LegacyPreservedStoreArchive {
  databaseName: string;
  storeName: string;
  purpose: typeof LEGACY_PRESERVED_USER_STORES[number]['purpose'];
  databasePresent: boolean;
  storePresent: boolean;
  entryCount: number;
  entries: Array<{ key: unknown; value: unknown }>;
  checksum: string;
}

export interface LegacyBrowserPreservationArchive {
  format: 'cinethos-legacy-user-state-archive';
  formatVersion: 1;
  capturedAt: string;
  localStorageEntries: Array<{ key: string; value: string }>;
  localStorageChecksum: string;
  stores: LegacyPreservedStoreArchive[];
}

export interface LegacyArchiveRestoreReport {
  restoredStores: number;
  unchangedStores: number;
  restoredEntries: number;
  unchangedEntries: number;
  restoredLocalStorageEntries: number;
  unchangedLocalStorageEntries: number;
}

function canonicalJson(value: unknown): string {
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  if (value && typeof value === 'object') {
    const record = value as Record<string, unknown>;
    return `{${Object.keys(record).sort().map((key) =>
      `${JSON.stringify(key)}:${canonicalJson(record[key])}`
    ).join(',')}}`;
  }
  return JSON.stringify(value) ?? 'undefined';
}

/** Non-cryptographic corruption checksum; equality is always checked on payloads too. */
function checksum(value: unknown): string {
  const input = canonicalJson(value);
  let hash = 0x811c9dc5;
  for (let index = 0; index < input.length; index += 1) {
    hash ^= input.charCodeAt(index);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(16).padStart(8, '0');
}

function findStore(snapshot: LegacyBrowserSnapshot, databaseName: string, storeName: string) {
  return snapshot.indexedDb.stores.find((store) =>
    store.databaseName === databaseName && store.storeName === storeName
  );
}

/**
 * Creates a separate, lossless sidecar for user-owned IndexedDB state.
 * The source snapshot is not modified. This archive does not authorize migration:
 * all five stores remain hard blockers until a native destination is approved.
 */
export function buildLegacyBrowserPreservationArchive(
  snapshot: LegacyBrowserSnapshot,
): LegacyBrowserPreservationArchive {
  if (!Array.isArray(snapshot.indexedDb.databaseNames)) {
    throw new Error('Tam IndexedDB database envanteri bulunmadığı için kullanıcı verisi arşivi oluşturulamadı.');
  }
  const databaseNames = new Set(snapshot.indexedDb.databaseNames);
  const stores = LEGACY_PRESERVED_USER_STORES.map((policy) => {
    const source: LegacyIndexedDbStoreSnapshot | undefined =
      findStore(snapshot, policy.databaseName, policy.storeName);
    const databasePresent = databaseNames.has(policy.databaseName);
    const entries = source ? source.entries.map(({ key, value }) => ({ key, value })) : [];
    if (source && source.keyCount !== entries.length) {
      throw new Error(`Arşiv kayıt sayısı uyuşmuyor: ${policy.databaseName}/${policy.storeName}`);
    }
    return {
      ...policy,
      databasePresent,
      storePresent: Boolean(source),
      entryCount: entries.length,
      entries,
      checksum: checksum(entries),
    };
  });
  const localStorageEntries = snapshot.localStorage.entries
    .filter(({ key }) =>
      key === 'cinetrack_offline_sync_queue_v1' ||
      key === 'cinetrack_hide_listed_items' ||
      key.startsWith('cinetrack_taste_map_')
    )
    .map(({ key, value }) => ({ key, value }))
    .sort((left, right) => left.key.localeCompare(right.key));
  return {
    format: 'cinethos-legacy-user-state-archive',
    formatVersion: 1,
    capturedAt: snapshot.capturedAt,
    localStorageEntries,
    localStorageChecksum: checksum(localStorageEntries),
    stores,
  };
}

/** Stable, type-aware identity for IndexedDB valid keys (not ordinary JSON). */
function indexedDbKeyIdentity(key: unknown): string {
  if (typeof key === 'string') return `string:${JSON.stringify(key)}`;
  if (typeof key === 'number' && Number.isFinite(key)) return `number:${Object.is(key, -0) ? '0' : String(key)}`;
  if (key instanceof Date && Number.isFinite(key.getTime())) return `date:${key.getTime()}`;
  if (key instanceof ArrayBuffer) {
    const bytes = new Uint8Array(key);
    return `binary:${Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('')}`;
  }
  if (Array.isArray(key)) return `array:[${key.map(indexedDbKeyIdentity).join(',')}]`;
  throw new Error('Kullanıcı verisi arşivinde geçersiz IndexedDB anahtarı var.');
}

function validateArchive(archive: LegacyBrowserPreservationArchive): void {
  if (!archive || archive.format !== 'cinethos-legacy-user-state-archive' || archive.formatVersion !== 1) {
    throw new Error('Desteklenmeyen kullanıcı verisi arşivi.');
  }
  if (!Number.isFinite(Date.parse(archive.capturedAt)) || !Array.isArray(archive.stores) || !Array.isArray(archive.localStorageEntries)) {
    throw new Error('Kullanıcı verisi arşiv başlığı geçersiz.');
  }
  if (archive.stores.length !== LEGACY_PRESERVED_USER_STORES.length) {
    throw new Error('Kullanıcı verisi arşivi beklenen tüm depoları içermiyor.');
  }
  if (
    archive.localStorageEntries.some((entry) =>
      !entry || typeof entry.key !== 'string' || typeof entry.value !== 'string' ||
      !(entry.key === 'cinetrack_offline_sync_queue_v1' ||
        entry.key === 'cinetrack_hide_listed_items' ||
        entry.key.startsWith('cinetrack_taste_map_'))
    ) ||
    new Set(archive.localStorageEntries.map((entry) => entry.key)).size !== archive.localStorageEntries.length ||
    checksum(archive.localStorageEntries) !== archive.localStorageChecksum
  ) {
    throw new Error('Kullanıcı verisi localStorage arşivi bozuk veya eksik.');
  }
  for (const [index, policy] of LEGACY_PRESERVED_USER_STORES.entries()) {
    const store = archive.stores[index];
    if (
      store.databaseName !== policy.databaseName ||
      store.storeName !== policy.storeName ||
      store.purpose !== policy.purpose ||
      !Number.isSafeInteger(store.entryCount) ||
      store.entryCount < 0 ||
      !Array.isArray(store.entries) ||
      store.entryCount !== store.entries.length ||
      checksum(store.entries) !== store.checksum ||
      new Set(store.entries.map((entry) => indexedDbKeyIdentity(entry?.key))).size !== store.entries.length ||
      store.entries.some((entry) => !entry || !('key' in entry) || !('value' in entry)) ||
      (!store.databasePresent && store.storePresent) ||
      (!store.storePresent && store.entryCount !== 0)
    ) {
      throw new Error(`Kullanıcı verisi arşivi bozuk veya eksik: ${policy.databaseName}/${policy.storeName}`);
    }
  }
}


async function restoreOneStore(
  archiveStore: LegacyPreservedStoreArchive,
): Promise<'restored' | 'unchanged'> {
  if (!archiveStore.databasePresent || !archiveStore.storePresent) return 'unchanged';

  const knownDatabases = await indexedDB.databases();
  if (!knownDatabases.some((database) => database.name === archiveStore.databaseName)) {
    throw new Error(`Arşiv hedef veritabanı yok; otomatik veritabanı oluşturulmadı: ${archiveStore.databaseName}`);
  }

  const database = await new Promise<IDBDatabase>((resolve, reject) => {
    const request = indexedDB.open(archiveStore.databaseName);
    request.onupgradeneeded = () => {
      request.transaction?.abort();
      reject(new Error(`Arşiv hedef veritabanı şeması değişti: ${archiveStore.databaseName}`));
    };
    request.onerror = () => reject(request.error ?? new Error('IndexedDB open failed.'));
    request.onsuccess = () => resolve(request.result);
  });

  try {
    if (!database.objectStoreNames.contains(archiveStore.storeName)) {
      throw new Error(`Arşiv hedef object store yok: ${archiveStore.databaseName}/${archiveStore.storeName}`);
    }
    return await new Promise<'restored' | 'unchanged'>((resolve, reject) => {
      const transaction = database.transaction(archiveStore.storeName, 'readwrite');
      const store = transaction.objectStore(archiveStore.storeName);
      const keysRequest = store.getAllKeys();
      const valuesRequest = store.getAll();
      let decision: 'restored' | 'unchanged' | null = null;
      let failed = false;
      const fail = (error: unknown) => {
        if (failed) return;
        failed = true;
        try { transaction.abort(); } catch { /* transaction may already be inactive */ }
        reject(error instanceof Error ? error : new Error('Arşiv geri yüklemesi başarısız.'));
      };
      const compareOrRestore = () => {
        if (decision !== null || keysRequest.readyState !== 'done' || valuesRequest.readyState !== 'done') return;
        const existing = keysRequest.result.map((key, index) => ({ key, value: valuesRequest.result[index] }));
        const existingByKey = new Map(existing.map((entry) => [canonicalJson(entry.key), entry.value]));
        const archiveByKey = new Map(archiveStore.entries.map((entry) => [canonicalJson(entry.key), entry.value]));
        const exact = existing.length === archiveStore.entries.length &&
          [...archiveByKey].every(([key, value]) =>
            existingByKey.has(key) && canonicalJson(existingByKey.get(key)) === canonicalJson(value)
          );
        if (exact) {
          decision = 'unchanged';
          return;
        }
        if (existing.length !== 0) {
          fail(new Error(`Arşiv hedefi boş değil ve arşivle eşleşmiyor: ${archiveStore.databaseName}/${archiveStore.storeName}`));
          return;
        }
        try {
          for (const entry of archiveStore.entries) store.put(entry.value, entry.key as IDBValidKey);
          decision = 'restored';
        } catch (error) {
          fail(error);
        }
      };
      keysRequest.onsuccess = compareOrRestore;
      valuesRequest.onsuccess = compareOrRestore;
      keysRequest.onerror = () => fail(keysRequest.error);
      valuesRequest.onerror = () => fail(valuesRequest.error);
      transaction.oncomplete = () => {
        if (decision === null) reject(new Error('Arşiv transaction tamamlandı ancak karar üretilemedi.'));
        else resolve(decision);
      };
      transaction.onerror = () => fail(transaction.error);
      transaction.onabort = () => {
        if (!failed) reject(transaction.error ?? new Error('Arşiv transaction iptal edildi.'));
      };
    });
  } finally {
    database.close();
  }
}

/**
 * Restores only into an already-existing, empty store (or accepts an exact
 * idempotent match). Conflicting/non-empty targets fail closed. Each database
 * is transactional independently; retries are safe if a later database fails.
 */
export async function restoreLegacyBrowserPreservationArchive(
  archive: LegacyBrowserPreservationArchive,
): Promise<LegacyArchiveRestoreReport> {
  validateArchive(archive);
  let restoredStores = 0;
  let unchangedStores = 0;
  let restoredEntries = 0;
  let unchangedEntries = 0;
  let restoredLocalStorageEntries = 0;
  let unchangedLocalStorageEntries = 0;
  if (archive.localStorageEntries.length > 0) {
    if (typeof window === 'undefined' || !window.localStorage) {
      throw new Error('Arşiv localStorage hedefi kullanılamıyor; localStorage verisi geri yüklenmedi.');
    }
    const localStoragePlan = archive.localStorageEntries.map((entry) => ({
      ...entry,
      existing: window.localStorage.getItem(entry.key),
    }));
    const conflict = localStoragePlan.find((entry) =>
      entry.existing !== null && entry.existing !== entry.value
    );
    if (conflict) {
      throw new Error(`Arşiv localStorage hedefi boş değil ve eşleşmiyor: ${conflict.key}`);
    }
    for (const entry of localStoragePlan) {
      if (entry.existing === entry.value) {
        unchangedLocalStorageEntries += 1;
      } else {
        window.localStorage.setItem(entry.key, entry.value);
        if (window.localStorage.getItem(entry.key) !== entry.value) {
          throw new Error(`Arşiv localStorage geri yüklemesi doğrulanamadı: ${entry.key}`);
        }
        restoredLocalStorageEntries += 1;
      }
    }
  }
  for (const store of archive.stores) {
    const result = await restoreOneStore(store);
    if (result === 'restored') {
      restoredStores += 1;
      restoredEntries += store.entryCount;
    } else {
      unchangedStores += 1;
      unchangedEntries += store.entryCount;
    }
  }
  return { restoredStores, unchangedStores, restoredEntries, unchangedEntries, restoredLocalStorageEntries, unchangedLocalStorageEntries };
}
