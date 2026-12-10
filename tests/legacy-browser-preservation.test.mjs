import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import 'fake-indexeddb/auto';
import {
  buildLegacyBrowserPreservationArchive,
  restoreLegacyBrowserPreservationArchive,
  LEGACY_PRESERVED_USER_STORES,
} from '../src/services/legacy-browser-preservation.ts';

function requestResult(request) {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function createEmptyStore(databaseName, storeName) {
  const request = globalThis.indexedDB.open(databaseName, 1);
  request.onupgradeneeded = () => request.result.createObjectStore(storeName);
  const database = await requestResult(request);
  database.close();
}

async function readStore(databaseName, storeName) {
  const database = await requestResult(globalThis.indexedDB.open(databaseName));
  try {
    const transaction = database.transaction(storeName, 'readonly');
    const store = transaction.objectStore(storeName);
    const [keys, values] = await Promise.all([
      requestResult(store.getAllKeys()),
      requestResult(store.getAll()),
    ]);
    return keys.map((key, index) => ({ key, value: values[index] }));
  } finally {
    database.close();
  }
}

function installMemoryLocalStorage(seed = []) {
  const values = new Map(seed);
  Object.defineProperty(globalThis, 'window', {
    configurable: true,
    value: {
      localStorage: {
        getItem(key) { return values.has(key) ? values.get(key) : null; },
        setItem(key, value) { values.set(key, String(value)); },
        removeItem(key) { values.delete(key); },
      },
    },
  });
  return values;
}

async function deleteDatabase(databaseName) {
  await requestResult(globalThis.indexedDB.deleteDatabase(databaseName));
}

function canonicalJson(value) {
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  if (value && typeof value === 'object') {
    const record = value;
    return `{${Object.keys(record).sort().map((key) =>
      `${JSON.stringify(key)}:${canonicalJson(record[key])}`
    ).join(',')}}`;
  }
  return JSON.stringify(value) ?? 'undefined';
}

function testChecksum(value) {
  const input = canonicalJson(value);
  let hash = 0x811c9dc5;
  for (let index = 0; index < input.length; index += 1) {
    hash ^= input.charCodeAt(index);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(16).padStart(8, '0');
}

function makeSnapshot() {
  const databaseNames = LEGACY_PRESERVED_USER_STORES.map((store) => store.databaseName);
  const stores = [
    [
      { key: 'cinetrack_taste_map_PROFILE-A', value: {
        profileId: 'PROFILE-A',
        updatedAt: '2026-12-09T00:00:00.000Z',
        entries: { 'movie:11': { mediaKey: 'movie:11', shownCount: 3, skippedCount: 1, impressionHistory: [{ shownAt: '2026-12-01' }] } },
        archivedEntries: { 'tv:22': { mediaKey: 'tv:22', status: 'hidden' } },
        lastRecommendedKeys: ['movie:11'],
        lastBatchTimestamp: '2026-12-09T00:00:00.000Z',
      } },
    ],
    [
      { key: 'latest_offline_snapshot', value: {
        queuedAt: '2026-12-09T00:00:00.000Z',
        baseRevision: 12,
        profileRef: { profileId: 'PROFILE-A', revision: 12 },
        attempts: 2,
        lastAttemptAt: '2026-12-09T00:01:00.000Z',
        payload: { activeProfileId: 'PROFILE-A', profiles: [{ id: 'PROFILE-A', items: [{ id: 11, media_type: 'movie' }] }] },
      } },
    ],
    [
      { key: 'surfaced_entries', value: [{ key: 'movie:11', surfacedAt: 1765238400000 }] },
      { key: 'surfaced_keys', value: ['movie:11'] },
    ],
    [
      { key: 'skip:PROFILE-A', value: [{ key: 'tv:22', skippedAt: 1765238400000, count: 2 }] },
    ],
    [
      { key: 'ui_prefs:PROFILE-A', value: {
        profileId: 'PROFILE-A',
        selectedType: 'movie',
        selectedSort: 'rating',
        selectedGenre: '878',
        hideListedItems: true,
        forYouSubTab: 'series',
        updatedAt: '2026-12-09T00:00:00.000Z',
      } },
    ],
  ];
  return {
    format: 'cinethos-legacy-browser-snapshot',
    formatVersion: 1,
    capturedAt: '2026-12-09T19:59:23.774Z',
    localStorage: {
      entryCount: 3,
      entries: [
        { key: 'cinetrack_offline_sync_queue_v1', value: '{"queuedAt":"2026-12-09T00:00:00.000Z","payload":{"activeProfileId":"PROFILE-A"}}' },
        { key: 'cinetrack_taste_map_PROFILE-A', value: '{"profileId":"PROFILE-A","entries":{},"archivedEntries":{},"lastRecommendedKeys":[]}' },
        { key: 'cinetrack_hide_listed_items', value: '1' },
      ],
    },
    indexedDb: {
      databaseCount: databaseNames.length,
      databaseNames,
      storeCount: stores.length,
      entryCount: stores.reduce((count, entries) => count + entries.length, 0),
      stores: stores.map((entries, index) => ({
        databaseName: LEGACY_PRESERVED_USER_STORES[index].databaseName,
        storeName: LEGACY_PRESERVED_USER_STORES[index].storeName,
        keyCount: entries.length,
        entries,
      })),
    },
  };
}

describe('legacy user-state sidecar archive', () => {
  it('round-trips exact keys and payloads for every protected user-data store', async () => {
    const snapshot = makeSnapshot();
    const archive = buildLegacyBrowserPreservationArchive(snapshot);
    assert.equal(archive.stores.length, 5);
    assert.deepEqual(
      archive.stores.map((store) => store.entryCount),
      [1, 1, 2, 1, 1],
    );

    for (const store of LEGACY_PRESERVED_USER_STORES) {
      await createEmptyStore(store.databaseName, store.storeName);
    }

    const localStorageValues = installMemoryLocalStorage();
    try {
      const report = await restoreLegacyBrowserPreservationArchive(archive);
      assert.equal(report.restoredStores, 5);
      assert.equal(report.restoredEntries, 6);
      assert.equal(report.unchangedStores, 0);
      assert.equal(report.restoredLocalStorageEntries, 3);
      for (const entry of archive.localStorageEntries) {
        assert.equal(localStorageValues.get(entry.key), entry.value);
      }

      for (let index = 0; index < archive.stores.length; index += 1) {
        const expected = archive.stores[index];
        const actual = await readStore(expected.databaseName, expected.storeName);
        assert.deepEqual(actual, expected.entries, `${expected.databaseName}/${expected.storeName}`);
      }

      const repeated = await restoreLegacyBrowserPreservationArchive(archive);
      assert.equal(repeated.restoredStores, 0);
      assert.equal(repeated.unchangedStores, 5);
      assert.equal(repeated.unchangedEntries, 6);
      assert.equal(repeated.unchangedLocalStorageEntries, 3);
    } finally {
      for (const store of LEGACY_PRESERVED_USER_STORES) {
        await deleteDatabase(store.databaseName);
      }
    }
  });

  it('rejects duplicate IndexedDB archive keys before writing any target', async () => {
    const archive = buildLegacyBrowserPreservationArchive(makeSnapshot());
    const first = archive.stores[0];
    first.entries.push({ key: first.entries[0].key, value: { profileId: 'DUPLICATE' } });
    first.entryCount = first.entries.length;
    first.checksum = testChecksum(first.entries);

    for (const store of LEGACY_PRESERVED_USER_STORES) {
      await createEmptyStore(store.databaseName, store.storeName);
    }
    const localStorageValues = installMemoryLocalStorage();
    try {
      await assert.rejects(
        restoreLegacyBrowserPreservationArchive(archive),
        /arşivi bozuk veya eksik/,
      );
      assert.equal(localStorageValues.size, 0, 'localStorage must remain untouched');
      assert.deepEqual(await readStore(first.databaseName, first.storeName), [], 'IndexedDB target must remain empty');
    } finally {
      for (const store of LEGACY_PRESERVED_USER_STORES) {
        await deleteDatabase(store.databaseName);
      }
    }
  });

  it('refuses a conflicting non-empty restore target without overwriting it', async () => {
    const snapshot = makeSnapshot();
    const archive = buildLegacyBrowserPreservationArchive(snapshot);
    const first = archive.stores[0];
    installMemoryLocalStorage(archive.localStorageEntries.map((entry) => [entry.key, entry.value]));
    await createEmptyStore(first.databaseName, first.storeName);
    const database = await requestResult(globalThis.indexedDB.open(first.databaseName));
    const transaction = database.transaction(first.storeName, 'readwrite');
    transaction.objectStore(first.storeName).put({ profileId: 'OTHER' }, 'existing');
    await new Promise((resolve, reject) => {
      transaction.oncomplete = resolve;
      transaction.onerror = () => reject(transaction.error);
    });
    database.close();

    try {
      await assert.rejects(
        restoreLegacyBrowserPreservationArchive(archive),
        /hedefi boş değil ve arşivle eşleşmiyor/,
      );
      assert.deepEqual(await readStore(first.databaseName, first.storeName), [
        { key: 'existing', value: { profileId: 'OTHER' } },
      ]);
    } finally {
      await deleteDatabase(first.databaseName);
    }
  });
});
