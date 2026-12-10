import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import 'fake-indexeddb/auto';
import {
  captureLegacyBrowserSnapshot,
  createLegacyBrowserSnapshotExport,
  LegacySnapshotError,
  summarizeLegacyBrowserSnapshot,
} from '../src/services/legacy-browser-snapshot.ts';

let databaseSequence = 0;
function makeDatabaseName() {
  databaseSequence += 1;
  return `cinethos-snapshot-test-${databaseSequence}`;
}

function requestResult(request) {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function createDatabase(name, records) {
  const openRequest = globalThis.indexedDB.open(name, 1);
  openRequest.onupgradeneeded = () => {
    const store = openRequest.result.createObjectStore('records');
    for (const [key, value] of records) store.put(value, key);
  };
  const database = await requestResult(openRequest);
  database.close();
}

async function createMultiStoreDatabase(name, stores) {
  const openRequest = globalThis.indexedDB.open(name, 1);
  openRequest.onupgradeneeded = () => {
    const database = openRequest.result;
    for (const [storeName, records] of Object.entries(stores)) {
      const store = database.createObjectStore(storeName);
      for (const [key, value] of records) store.put(value, key);
    }
  };
  const database = await requestResult(openRequest);
  database.close();
}

async function deleteDatabase(name) {
  await requestResult(globalThis.indexedDB.deleteDatabase(name));
}

async function createEmptyDatabase(name) {
  const openRequest = globalThis.indexedDB.open(name, 1);
  const database = await requestResult(openRequest);
  database.close();
}


function installWindowStorage(entries = { theme: 'dark' }) {
  const values = new Map(Object.entries(entries));
  Object.defineProperty(globalThis, 'window', {
    configurable: true,
    value: {
      localStorage: {
        get length() { return values.size; },
        key(index) { return [...values.keys()][index] ?? null; },
        getItem(key) { return values.has(key) ? values.get(key) : null; },
      },
    },
  });
}

describe('legacy browser snapshot serialization safety', () => {
  it('captures JSON-safe localStorage and IndexedDB values with stable counts', async () => {
    const name = makeDatabaseName();
    installWindowStorage({ theme: 'dark', activeProfile: 'profile-1' });
    await createDatabase(name, [
      ['profile', { id: 'profile-1', labels: ['A', 'B'], enabled: true }],
      ['counter', 7],
    ]);

    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      assert.equal(snapshot.localStorage.entryCount, 2);
      assert.equal(snapshot.indexedDb.databaseCount, 1);
      assert.deepEqual(snapshot.indexedDb.databaseNames, [name]);
      assert.equal(snapshot.indexedDb.storeCount, 1);
      assert.equal(snapshot.indexedDb.entryCount, 2);
      assert.deepEqual(snapshot.indexedDb.stores[0].entries.map((entry) => entry.key), ['counter', 'profile']);
      assert.deepEqual(
        summarizeLegacyBrowserSnapshot(snapshot),
        {
          localStorageEntryCount: 2,
          indexedDbDatabaseCount: 1,
          indexedDbStoreCount: 1,
          indexedDbEntryCount: 2,
          totalEntryCount: 4,
        },
      );
    } finally {
      await deleteDatabase(name);
    }
  });

  it('reads every store in a database through one readonly transaction per verification pass', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createMultiStoreDatabase(name, {
      alpha: [['generation', 7]],
      beta: [['generation', 7]],
      gamma: [['generation', 7]],
    });

    const originalTransaction = globalThis.IDBDatabase.prototype.transaction;
    const readonlyScopes = [];
    globalThis.IDBDatabase.prototype.transaction = function (storeNames, mode, options) {
      if (mode === 'readonly') {
        readonlyScopes.push(Array.isArray(storeNames) ? [...storeNames].sort() : [storeNames]);
      }
      return originalTransaction.call(this, storeNames, mode, options);
    };

    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      assert.deepEqual(readonlyScopes, [
        ['alpha', 'beta', 'gamma'],
        ['alpha', 'beta', 'gamma'],
      ], 'one complete read transaction is required for each drift-verification pass');
      assert.deepEqual(
        snapshot.indexedDb.stores.map((store) => store.entries[0].value),
        [7, 7, 7],
      );
    } finally {
      globalThis.IDBDatabase.prototype.transaction = originalTransaction;
      await deleteDatabase(name);
    }
  });

  it('never returns a mixed multi-store generation during concurrent writes', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createMultiStoreDatabase(name, {
      alpha: [['generation', 0]],
      beta: [['generation', 0]],
    });

    const database = await requestResult(globalThis.indexedDB.open(name));
    let writerError = null;
    const writer = (async () => {
      for (let generation = 1; generation <= 30; generation += 1) {
        await new Promise((resolve, reject) => {
          const transaction = database.transaction(['alpha', 'beta'], 'readwrite');
          transaction.objectStore('alpha').put(generation, 'generation');
          transaction.objectStore('beta').put(generation, 'generation');
          transaction.oncomplete = resolve;
          transaction.onerror = () => reject(transaction.error);
          transaction.onabort = () => reject(transaction.error ?? new Error('writer aborted'));
        });
      }
    })().catch((error) => { writerError = error; });

    try {
      const result = await captureLegacyBrowserSnapshot().then(
        (snapshot) => ({ snapshot, error: null }),
        (error) => ({ snapshot: null, error }),
      );
      await writer;
      assert.equal(writerError, null);
      if (result.snapshot) {
        const values = result.snapshot.indexedDb.stores
          .flatMap((store) => store.entries.map((entry) => entry.value));
        assert.equal(values.length, 2);
        assert.equal(values[0], values[1], 'a returned snapshot must never mix generations');
      } else {
        assert.ok(
          result.error instanceof LegacySnapshotError &&
          ['SOURCE_CHANGED', 'INDEXEDDB_READ_FAILED'].includes(result.error.code),
          'a concurrent source change must fail closed rather than return partial data',
        );
      }
    } finally {
      database.close();
      await deleteDatabase(name);
    }
  });

  it('rejects the whole snapshot when an IndexedDB readonly transaction aborts', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createMultiStoreDatabase(name, {
      alpha: [['generation', 1]],
      beta: [['generation', 1]],
    });
    const originalTransaction = globalThis.IDBDatabase.prototype.transaction;
    let aborted = false;
    globalThis.IDBDatabase.prototype.transaction = function (storeNames, mode, options) {
      const transaction = originalTransaction.call(this, storeNames, mode, options);
      if (mode === 'readonly' && !aborted) {
        aborted = true;
        queueMicrotask(() => transaction.abort());
      }
      return transaction;
    };
    try {
      await assert.rejects(
        captureLegacyBrowserSnapshot(),
        (error) => error instanceof LegacySnapshotError && error.code === 'INDEXEDDB_READ_FAILED',
      );
    } finally {
      globalThis.IDBDatabase.prototype.transaction = originalTransaction;
      await deleteDatabase(name);
    }
  });

  it('rejects when localStorage changes between the source verification passes', async () => {
    const name = makeDatabaseName();
    let value = 'before';
    let reads = 0;
    Object.defineProperty(globalThis, 'window', {
      configurable: true,
      value: {
        localStorage: {
          get length() { return 1; },
          key(index) { return index === 0 ? 'profile-setting' : null; },
          getItem(key) {
            if (key !== 'profile-setting') return null;
            reads += 1;
            return reads === 1 ? value : 'after';
          },
        },
      },
    });
    await createEmptyDatabase(name);
    try {
      await assert.rejects(
        captureLegacyBrowserSnapshot(),
        (error) => error instanceof LegacySnapshotError && error.code === 'SOURCE_CHANGED',
      );
    } finally {
      value = 'before';
      await deleteDatabase(name);
    }
  });

  it('creates a validated standalone JSON export without mutating the snapshot', async () => {
    const name = makeDatabaseName();
    installWindowStorage({ theme: 'dark' });
    await createDatabase(name, [['profile', { id: 'profile-1', enabled: true }]]);

    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      const before = JSON.stringify(snapshot);
      const exported = createLegacyBrowserSnapshotExport(snapshot);
      const json = await exported.blob.text();
      const parsed = JSON.parse(json);
      assert.match(exported.fileName, /^cinethos-legacy-browser-snapshot-2026-.*\.json$/);
      assert.equal(exported.mimeType, 'application/json');
      assert.equal(exported.byteLength, new TextEncoder().encode(json).byteLength);
      assert.equal(parsed.format, 'cinethos-legacy-browser-snapshot');
      assert.equal(parsed.indexedDb.entryCount, 1);
      assert.equal(JSON.stringify(snapshot), before);
    } finally {
      await deleteDatabase(name);
    }
  });

  it('exports a valid IndexedDB database that has no object stores', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createEmptyDatabase(name);

    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      assert.equal(snapshot.indexedDb.databaseCount, 1);
      assert.equal(snapshot.indexedDb.storeCount, 0);
      const exported = createLegacyBrowserSnapshotExport(snapshot);
      const parsed = JSON.parse(await exported.blob.text());
      assert.equal(parsed.indexedDb.databaseCount, 1);
      assert.deepEqual(parsed.indexedDb.stores, []);
    } finally {
      await deleteDatabase(name);
    }
  });

  it('rejects an export when declared snapshot counts do not match the records', () => {
    const snapshot = {
      format: 'cinethos-legacy-browser-snapshot',
      formatVersion: 1,
      capturedAt: '2026-12-01T00:00:00.000Z',
      localStorage: { entryCount: 2, entries: [{ key: 'theme', value: 'dark' }] },
      indexedDb: { databaseCount: 0, storeCount: 0, entryCount: 0, stores: [] },
    };
    assert.throws(
      () => createLegacyBrowserSnapshotExport(snapshot),
      (error) => error instanceof LegacySnapshotError && error.code === 'UNSERIALIZABLE_VALUE',
    );
  });

  it('fails closed instead of converting Date values to strings', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createDatabase(name, [['date', new Date('2025-01-02T03:04:05.000Z')]]);

    try {
      await assert.rejects(
        captureLegacyBrowserSnapshot(),
        (error) => error instanceof LegacySnapshotError && error.code === 'UNSERIALIZABLE_VALUE',
      );
    } finally {
      await deleteDatabase(name);
    }
  });

  it('fails closed instead of silently dropping Map contents', async () => {
    const name = makeDatabaseName();
    installWindowStorage({});
    await createDatabase(name, [['map', new Map([['important', 'value']])]]);

    try {
      await assert.rejects(
        captureLegacyBrowserSnapshot(),
        (error) => error instanceof LegacySnapshotError && error.code === 'UNSERIALIZABLE_VALUE',
      );
    } finally {
      await deleteDatabase(name);
    }
  });
});
