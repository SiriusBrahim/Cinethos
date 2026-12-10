/**
 * Read-only inventory and snapshot of legacy browser persistence.
 *
 * This module deliberately does not write to, migrate, or delete browser data.
 * It captures localStorage verbatim and every existing IndexedDB object store
 * so migration can be planned against the actual source rather than assumptions.
 */

export interface LegacyLocalStorageEntry {
  key: string;
  value: string;
}

export interface LegacyIndexedDbStoreSnapshot {
  databaseName: string;
  storeName: string;
  keyCount: number;
  entries: Array<{ key: unknown; value: unknown }>;
}

export interface LegacyBrowserSnapshot {
  format: 'cinethos-legacy-browser-snapshot';
  formatVersion: 1;
  capturedAt: string;
  localStorage: {
    entryCount: number;
    entries: LegacyLocalStorageEntry[];
  };
  indexedDb: {
    databaseCount: number;
    /** Database names are retained so empty databases can also be classified. */
    databaseNames?: string[];
    storeCount: number;
    entryCount: number;
    stores: LegacyIndexedDbStoreSnapshot[];
  };
}

export interface LegacySnapshotSummary {
  localStorageEntryCount: number;
  indexedDbDatabaseCount: number;
  indexedDbStoreCount: number;
  indexedDbEntryCount: number;
  totalEntryCount: number;
}

export class LegacySnapshotError extends Error {
  readonly code: 'STORAGE_UNAVAILABLE' | 'INDEXEDDB_ENUMERATION_UNAVAILABLE' | 'INDEXEDDB_READ_FAILED' | 'SOURCE_CHANGED' | 'SNAPSHOT_TOO_LARGE' | 'UNSERIALIZABLE_VALUE';

  constructor(code: LegacySnapshotError['code'], message: string) {
    super(message);
    this.name = 'LegacySnapshotError';
    this.code = code;
  }
}

const MAX_SNAPSHOT_BYTES = 24 * 1024 * 1024;

/**
 * IndexedDB uses the structured-clone algorithm, which supports values that
 * JSON.stringify silently changes (Date, Blob, Map, Set, typed arrays, etc.).
 * Until the snapshot format has a tagged round-trip codec, accept only JSON
 * values and fail closed on everything else.
 */
function assertJsonSafe(value: unknown, path: string, ancestors = new WeakSet<object>()): void {
  if (value === null || typeof value === 'string' || typeof value === 'boolean') return;
  if (typeof value === 'number') {
    if (!Number.isFinite(value)) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `JSON dışı sayı bulundu: ${path}`);
    }
    return;
  }
  if (typeof value !== 'object') {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `JSON tarafından korunamayan değer bulundu: ${path}`);
  }
  if (ancestors.has(value)) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `Döngüsel veri bulundu: ${path}`);
  }

  const prototype = Object.getPrototypeOf(value);
  const isArray = Array.isArray(value);
  if (isArray ? prototype !== Array.prototype : prototype !== Object.prototype && prototype !== null) {
    throw new LegacySnapshotError(
      'UNSERIALIZABLE_VALUE',
      `JSON dışı yapılandırılmış veri türü bulundu: ${path}`
    );
  }

  ancestors.add(value);
  try {
    const ownKeys = Reflect.ownKeys(value);
    if (ownKeys.some((key) => typeof key === 'symbol')) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `Sembol anahtarlı veri bulundu: ${path}`);
    }

    if (isArray) {
      const array = value as unknown[];
      if (ownKeys.length !== array.length + 1) {
        throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `Ek özellikli veya seyrek dizi bulundu: ${path}`);
      }
      for (let index = 0; index < array.length; index += 1) {
        if (!Object.prototype.hasOwnProperty.call(array, index)) {
          throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `Seyrek dizi bulundu: ${path}[${index}]`);
        }
        assertJsonSafe(array[index], `${path}[${index}]`, ancestors);
      }
      return;
    }

    for (const key of ownKeys as string[]) {
      const descriptor = Object.getOwnPropertyDescriptor(value, key);
      if (!descriptor?.enumerable || !('value' in descriptor)) {
        throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `JSON dışı nesne özelliği bulundu: ${path}.${key}`);
      }
      assertJsonSafe(descriptor.value, `${path}.${key}`, ancestors);
    }
  } finally {
    ancestors.delete(value);
  }
}

function requestResult<T>(request: IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error('IndexedDB request failed.'));
  });
}

async function readDatabase(name: string): Promise<LegacyIndexedDbStoreSnapshot[]> {
  return new Promise((resolve, reject) => {
    let settled = false;
    let database: IDBDatabase | undefined;
    const fail = (error: unknown) => {
      if (settled) return;
      settled = true;
      database?.close();
      reject(error instanceof Error ? error : new Error('IndexedDB read failed.'));
    };
    const succeed = (value: LegacyIndexedDbStoreSnapshot[]) => {
      if (settled) return;
      settled = true;
      database?.close();
      resolve(value);
    };

    try {
      const request = indexedDB.open(name);
      request.onerror = () => fail(request.error ?? new Error('IndexedDB open failed.'));
      request.onblocked = () => fail(new Error('IndexedDB open was blocked.'));
      // If a listed database disappeared between enumeration and open, abort
      // the implicit create/upgrade rather than leaving a new empty database.
      request.onupgradeneeded = () => {
        request.transaction?.abort();
        fail(new Error('IndexedDB database changed during snapshot capture.'));
      };
      request.onsuccess = () => {
        database = request.result;
        database.onversionchange = () => database?.close();
        try {
          const storeNames = Array.from(database.objectStoreNames).sort((a, b) => a.localeCompare(b));
          if (storeNames.length === 0) {
            succeed([]);
            return;
          }

          // One transaction spanning every object store gives this database
          // one consistent readonly view. Never combine independently-timed
          // per-store transactions into a single snapshot.
          const transaction = database.transaction(storeNames, 'readonly');
          const completed = new Promise<void>((done, failTransaction) => {
            transaction.oncomplete = () => done();
            transaction.onerror = () => failTransaction(
              transaction.error ?? new Error('IndexedDB transaction failed.')
            );
            transaction.onabort = () => failTransaction(
              transaction.error ?? new Error('IndexedDB transaction aborted.')
            );
          });

          const reads = storeNames.map((storeName) => {
            const store = transaction.objectStore(storeName);
            const keysRequest = store.getAllKeys();
            const valuesRequest = store.getAll();
            return Promise.all([
              requestResult(keysRequest),
              requestResult(valuesRequest),
            ]).then(([keys, values]) => {
              if (keys.length !== values.length) {
                throw new Error(`IndexedDB key/value count mismatch: ${name}.${storeName}`);
              }
              return {
                databaseName: name,
                storeName,
                keyCount: keys.length,
                entries: keys.map((key, index) => ({ key, value: values[index] })),
              } satisfies LegacyIndexedDbStoreSnapshot;
            });
          });

          void Promise.all([Promise.all(reads), completed])
            .then(([snapshots]) => succeed(snapshots))
            .catch(fail);
        } catch (error) {
          fail(error);
        }
      };
    } catch (error) {
      fail(error);
    }
  });
}

function readLocalStorageEntries(): LegacyLocalStorageEntry[] {
  const entries: LegacyLocalStorageEntry[] = [];
  for (let index = 0; index < window.localStorage.length; index += 1) {
    const key = window.localStorage.key(index);
    if (key !== null) {
      const value = window.localStorage.getItem(key);
      if (value !== null) entries.push({ key, value });
    }
  }
  return entries.sort((a, b) => a.key.localeCompare(b.key));
}

async function listDatabaseNames(): Promise<string[]> {
  const databases = await indexedDB.databases();
  if (databases.some((database) => typeof database.name !== 'string' || !database.name)) {
    throw new LegacySnapshotError(
      'INDEXEDDB_ENUMERATION_UNAVAILABLE',
      'IndexedDB veritabanlarından birinin adı okunamadı; envanter eksik kabul edildi.'
    );
  }
  const names = databases.map((database) => database.name as string);
  if (new Set(names).size !== names.length) {
    throw new LegacySnapshotError(
      'INDEXEDDB_ENUMERATION_UNAVAILABLE',
      'IndexedDB envanterinde yinelenen veritabanı adı bulundu.'
    );
  }
  return names.sort((a, b) => a.localeCompare(b));
}

function stableJson(value: unknown): string {
  if (Array.isArray(value)) return `[${value.map(stableJson).join(',')}]`;
  if (value && typeof value === 'object') {
    const record = value as Record<string, unknown>;
    return `{${Object.keys(record).sort().map((key) =>
      `${JSON.stringify(key)}:${stableJson(record[key])}`
    ).join(',')}}`;
  }
  return JSON.stringify(value) ?? 'undefined';
}

async function readIndexedDbPass(databaseNames: string[]): Promise<LegacyIndexedDbStoreSnapshot[]> {
  const stores: LegacyIndexedDbStoreSnapshot[] = [];
  for (const name of databaseNames) {
    stores.push(...await readDatabase(name));
  }
  return stores.sort((a, b) =>
    a.databaseName.localeCompare(b.databaseName) || a.storeName.localeCompare(b.storeName)
  );
}

/**
 * Captures all currently accessible browser storage without changing it.
 * Fails closed if the browser cannot enumerate IndexedDB databases or if the
 * snapshot exceeds the documented safety limit; it never returns a partial
 * snapshot as if it were complete.
 */
export async function captureLegacyBrowserSnapshot(): Promise<LegacyBrowserSnapshot> {
  if (typeof window === 'undefined' || !window.localStorage || typeof indexedDB === 'undefined') {
    throw new LegacySnapshotError('STORAGE_UNAVAILABLE', 'Tarayıcı depolama alanlarına erişilemiyor.');
  }
  if (typeof indexedDB.databases !== 'function') {
    throw new LegacySnapshotError(
      'INDEXEDDB_ENUMERATION_UNAVAILABLE',
      'Bu WebView IndexedDB veritabanlarını listelemeyi desteklemiyor; eksiksiz anlık görüntü alınamadı.'
    );
  }

  try {
    // localStorage and IndexedDB do not share a transaction boundary. Capture
    // the complete source twice and reject if any database inventory, record,
    // key, or localStorage value changes between the two passes. This detects
    // concurrent writes without pretending the browser offers a global lock.
    const localEntries = readLocalStorageEntries();
    const databaseNames = await listDatabaseNames();
    const stores = await readIndexedDbPass(databaseNames);

    const verificationLocalEntries = readLocalStorageEntries();
    const verificationDatabaseNames = await listDatabaseNames();
    const verificationStores = await readIndexedDbPass(verificationDatabaseNames);
    if (
      stableJson(localEntries) !== stableJson(verificationLocalEntries) ||
      stableJson(databaseNames) !== stableJson(verificationDatabaseNames) ||
      stableJson(stores) !== stableJson(verificationStores)
    ) {
      throw new LegacySnapshotError(
        'SOURCE_CHANGED',
        'Snapshot alınırken Browser Storage değişti. Kısmi veya farklı zamanlardan birleşmiş veri kabul edilmedi; yeniden deneyin.'
      );
    }

    const snapshot: LegacyBrowserSnapshot = {
      format: 'cinethos-legacy-browser-snapshot',
      formatVersion: 1,
      capturedAt: new Date().toISOString(),
      localStorage: { entryCount: localEntries.length, entries: localEntries },
      indexedDb: {
        databaseCount: databaseNames.length,
        databaseNames,
        storeCount: stores.length,
        entryCount: stores.reduce((total, store) => total + store.keyCount, 0),
        stores,
      },
    };

    for (const store of stores) {
      for (let index = 0; index < store.entries.length; index += 1) {
        assertJsonSafe(store.entries[index].key, `indexedDb.${store.databaseName}.${store.storeName}.keys[${index}]`);
        assertJsonSafe(store.entries[index].value, `indexedDb.${store.databaseName}.${store.storeName}.values[${index}]`);
      }
    }

    let serialized: string;
    try {
      serialized = JSON.stringify(snapshot);
      if (typeof serialized !== 'string') throw new Error('Snapshot JSON serialization returned no data.');
    } catch (error) {
      if (error instanceof LegacySnapshotError) throw error;
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB içinde JSON olarak saklanamayan bir değer bulundu.');
    }
    const byteLength = new TextEncoder().encode(serialized).byteLength;
    if (byteLength > MAX_SNAPSHOT_BYTES) {
      throw new LegacySnapshotError(
        'SNAPSHOT_TOO_LARGE',
        `Anlık görüntü 24 MiB sınırını aşıyor (${byteLength} bayt); eksik görüntü döndürülmedi.`
      );
    }
    return snapshot;
  } catch (error) {
    if (error instanceof LegacySnapshotError) throw error;
    throw new LegacySnapshotError(
      'INDEXEDDB_READ_FAILED',
      error instanceof Error ? error.message : 'IndexedDB anlık görüntüsü okunamadı.'
    );
  }
}

export interface LegacyBrowserSnapshotExport {
  fileName: string;
  mimeType: 'application/json';
  byteLength: number;
  blob: Blob;
}

/**
 * Builds a standalone JSON export without touching browser storage.
 * Revalidates the complete snapshot so callers cannot accidentally export a
 * partial or JSON-lossy object assembled outside captureLegacyBrowserSnapshot.
 */
export function createLegacyBrowserSnapshotExport(snapshot: LegacyBrowserSnapshot): LegacyBrowserSnapshotExport {
  if (!snapshot || typeof snapshot !== 'object') {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntü nesnesi geçersiz.');
  }
  try {
    assertJsonSafe(snapshot, 'snapshot');
  } catch (error) {
    if (error instanceof LegacySnapshotError) throw error;
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntü JSON açısından güvenli değil.');
  }
  if (snapshot.format !== 'cinethos-legacy-browser-snapshot' || snapshot.formatVersion !== 1) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Desteklenmeyen anlık görüntü biçimi veya sürümü.');
  }
  if (!Number.isFinite(Date.parse(snapshot.capturedAt))) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntü tarihi geçersiz.');
  }
  if (!snapshot.localStorage || !Array.isArray(snapshot.localStorage.entries)) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'localStorage anlık görüntüsü geçersiz.');
  }
  if (snapshot.localStorage.entries.some((entry) =>
    !entry || typeof entry.key !== 'string' || typeof entry.value !== 'string'
  )) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'localStorage anahtar/değer biçimi geçersiz.');
  }
  if (!snapshot.indexedDb || !Array.isArray(snapshot.indexedDb.stores)) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB anlık görüntüsü geçersiz.');
  }
  if (![snapshot.indexedDb.databaseCount, snapshot.indexedDb.storeCount, snapshot.indexedDb.entryCount]
    .every((count) => Number.isSafeInteger(count) && count >= 0)) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB kayıt sayıları geçersiz.');
  }
  if (snapshot.localStorage.entryCount !== snapshot.localStorage.entries.length) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'localStorage kayıt sayısı anlık görüntüyle uyuşmuyor.');
  }
  if (new Set(snapshot.localStorage.entries.map((entry) => entry.key)).size !== snapshot.localStorage.entries.length) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntüde yinelenen localStorage anahtarı bulundu.');
  }
  if (snapshot.indexedDb.storeCount !== snapshot.indexedDb.stores.length) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB store sayısı anlık görüntüyle uyuşmuyor.');
  }

  if (snapshot.indexedDb.databaseNames !== undefined) {
    if (!Array.isArray(snapshot.indexedDb.databaseNames) ||
      snapshot.indexedDb.databaseNames.length !== snapshot.indexedDb.databaseCount ||
      snapshot.indexedDb.databaseNames.some((name) => typeof name !== 'string' || !name) ||
      new Set(snapshot.indexedDb.databaseNames).size !== snapshot.indexedDb.databaseNames.length) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB database envanteri geçersiz.');
    }
  }
  const databaseNames = new Set(snapshot.indexedDb.stores.map((store) => store.databaseName));
  if (snapshot.indexedDb.databaseCount < databaseNames.size) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB database sayısı, store kayıtlarıyla uyuşmuyor.');
  }

  if (snapshot.indexedDb.databaseNames !== undefined &&
    snapshot.indexedDb.stores.some((store) => !snapshot.indexedDb.databaseNames?.includes(store.databaseName))) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB store, bildirilen database envanterinde bulunmuyor.');
  }
  const storeNames = new Set<string>();
  let indexedDbEntryCount = 0;
  for (const store of snapshot.indexedDb.stores) {
    if (!store || typeof store.databaseName !== 'string' || typeof store.storeName !== 'string'
      || !Number.isSafeInteger(store.keyCount) || store.keyCount < 0 || !Array.isArray(store.entries)) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB store kaydı geçersiz.');
    }
    const storeIdentity = JSON.stringify([store.databaseName, store.storeName]);
    if (storeNames.has(storeIdentity)) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntüde yinelenen IndexedDB store bulundu.');
    }
    storeNames.add(storeIdentity);
    if (store.keyCount !== store.entries.length) {
      throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', `IndexedDB kayıt sayısı uyuşmuyor: ${store.databaseName}.${store.storeName}`);
    }
    indexedDbEntryCount += store.keyCount;
    for (let index = 0; index < store.entries.length; index += 1) {
      assertJsonSafe(store.entries[index].key, `indexedDb.${store.databaseName}.${store.storeName}.keys[${index}]`);
      assertJsonSafe(store.entries[index].value, `indexedDb.${store.databaseName}.${store.storeName}.values[${index}]`);
    }
  }
  if (snapshot.indexedDb.entryCount !== indexedDbEntryCount) {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'IndexedDB toplam kayıt sayısı anlık görüntüyle uyuşmuyor.');
  }

  let serialized: string;
  try {
    serialized = JSON.stringify(snapshot, null, 2);
  } catch {
    throw new LegacySnapshotError('UNSERIALIZABLE_VALUE', 'Anlık görüntü JSON biçimine dönüştürülemedi.');
  }
  const byteLength = new TextEncoder().encode(serialized).byteLength;
  if (byteLength > MAX_SNAPSHOT_BYTES) {
    throw new LegacySnapshotError(
      'SNAPSHOT_TOO_LARGE',
      `Dışa aktarılacak anlık görüntü 24 MiB sınırını aşıyor (${byteLength} bayt).`
    );
  }

  const timestamp = snapshot.capturedAt.replace(/[^0-9T]/g, '-').replace(/-+/g, '-');
  return {
    fileName: `cinethos-legacy-browser-snapshot-${timestamp}.json`,
    mimeType: 'application/json',
    byteLength,
    blob: new Blob([serialized], { type: 'application/json;charset=utf-8' }),
  };
}

export function summarizeLegacyBrowserSnapshot(snapshot: LegacyBrowserSnapshot): LegacySnapshotSummary {
  const localStorageEntryCount = snapshot.localStorage.entryCount;
  const indexedDbEntryCount = snapshot.indexedDb.entryCount;
  return {
    localStorageEntryCount,
    indexedDbDatabaseCount: snapshot.indexedDb.databaseCount,
    indexedDbStoreCount: snapshot.indexedDb.storeCount,
    indexedDbEntryCount,
    totalEntryCount: localStorageEntryCount + indexedDbEntryCount,
  };
}
