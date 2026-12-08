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
  readonly code: 'STORAGE_UNAVAILABLE' | 'INDEXEDDB_ENUMERATION_UNAVAILABLE' | 'INDEXEDDB_READ_FAILED' | 'SNAPSHOT_TOO_LARGE' | 'UNSERIALIZABLE_VALUE';

  constructor(code: LegacySnapshotError['code'], message: string) {
    super(message);
    this.name = 'LegacySnapshotError';
    this.code = code;
  }
}

const MAX_SNAPSHOT_BYTES = 24 * 1024 * 1024;

function requestResult<T>(request: IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error('IndexedDB request failed.'));
  });
}

async function readDatabase(name: string): Promise<LegacyIndexedDbStoreSnapshot[]> {
  return new Promise((resolve, reject) => {
    let database: IDBDatabase;
    try {
      const request = indexedDB.open(name);
      request.onerror = () => reject(request.error ?? new Error('IndexedDB open failed.'));
      request.onblocked = () => reject(new Error('IndexedDB open was blocked.'));
      // If a listed database disappeared between enumeration and open, abort
      // the implicit create/upgrade rather than leaving a new empty database.
      request.onupgradeneeded = () => {
        request.transaction?.abort();
        reject(new Error('IndexedDB database changed during snapshot capture.'));
      };
      request.onsuccess = async () => {
        database = request.result;
        try {
          const snapshots: LegacyIndexedDbStoreSnapshot[] = [];
          for (const storeName of Array.from(database.objectStoreNames)) {
            const transaction = database.transaction(storeName, 'readonly');
            const completed = new Promise<void>((done, fail) => {
              transaction.oncomplete = () => done();
              transaction.onerror = () => fail(transaction.error ?? new Error('IndexedDB transaction failed.'));
              transaction.onabort = () => fail(transaction.error ?? new Error('IndexedDB transaction aborted.'));
            });
            const store = transaction.objectStore(storeName);
            const [keys, values] = await Promise.all([
              requestResult(store.getAllKeys()),
              requestResult(store.getAll()),
            ]);
            await completed;
            snapshots.push({
              databaseName: name,
              storeName,
              keyCount: keys.length,
              entries: keys.map((key, index) => ({ key, value: values[index] })),
            });
          }
          resolve(snapshots);
        } catch (error) {
          reject(error);
        } finally {
          database.close();
        }
      };
    } catch (error) {
      reject(error);
    }
  });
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
    const localEntries: LegacyLocalStorageEntry[] = [];
    for (let index = 0; index < window.localStorage.length; index += 1) {
      const key = window.localStorage.key(index);
      if (key !== null) {
        const value = window.localStorage.getItem(key);
        if (value !== null) localEntries.push({ key, value });
      }
    }
    localEntries.sort((a, b) => a.key.localeCompare(b.key));

    const databases = (await indexedDB.databases())
      .filter((database): database is IDBDatabaseInfo & { name: string } => typeof database.name === 'string')
      .sort((a, b) => a.name.localeCompare(b.name));

    const stores: LegacyIndexedDbStoreSnapshot[] = [];
    for (const database of databases) {
      stores.push(...await readDatabase(database.name));
    }
    stores.sort((a, b) =>
      a.databaseName.localeCompare(b.databaseName) || a.storeName.localeCompare(b.storeName)
    );

    const snapshot: LegacyBrowserSnapshot = {
      format: 'cinethos-legacy-browser-snapshot',
      formatVersion: 1,
      capturedAt: new Date().toISOString(),
      localStorage: { entryCount: localEntries.length, entries: localEntries },
      indexedDb: {
        databaseCount: databases.length,
        storeCount: stores.length,
        entryCount: stores.reduce((total, store) => total + store.keyCount, 0),
        stores,
      },
    };

    let serialized: string;
    try {
      serialized = JSON.stringify(snapshot);
    } catch {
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
