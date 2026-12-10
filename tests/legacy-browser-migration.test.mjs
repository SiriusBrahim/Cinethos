import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { buildLegacyBrowserMigrationDocument } from '../src/services/legacy-browser-migration.ts';
import { inspectLegacyBrowserSnapshot, compareLegacySnapshotToRoomDocument, validateLegacyMigrationTarget } from '../src/services/legacy-browser-comparison.ts';

function makeSnapshot(overrides = {}) {
  const items = [{ id: 11, media_type: 'movie', title: 'Arrival', status: 'completed' }];
  const preferences = { disliked: ['movie:99'], hidden: [], providers: [], mood: '', reminders: false, notified: [] };
  const entries = [
    { key: 'cinetrack.profiles.v1', value: JSON.stringify([{ id: 'PROFILE-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false }]) },
    { key: 'cinetrack.activeProfile.v1', value: 'PROFILE-A' },
    { key: 'cinetrack.profile.PROFILE-A.watchlist.v1', value: JSON.stringify(items) },
    { key: 'cinetrack.profile.PROFILE-A.preferences.v1', value: JSON.stringify(preferences) },
    { key: 'cinetrack_fav_actors_PROFILE-A', value: '[]' },
    { key: 'cinetrack_deleted_keys_PROFILE-A', value: '{}' },
    { key: 'ct:cinema-kunye', value: JSON.stringify({ schemaVersion: 1, updatedAt: '2026-01-01T00:00:00.000Z', entries: { 'arrival-2016': { contentId: 'arrival-2016', title: 'Arrival', year: 2016, mediaType: 'movie', tmdbId: 329865, genreIds: [18, 878], genres: [], actors: [], updatedAt: '2026-01-01T00:00:00.000Z' } } }) },
    { key: 'cinetrack_hide_listed_items', value: '0' },
    { key: 'cinetrack.profile.v1', value: 'A' },
  ];
  const stores = [
    { databaseName: 'cinetrack-user-lists-db', storeName: 'ct_user_lists', keyCount: 1, entries: [{ key: 'lists:PROFILE-A', value: items }] },
    { databaseName: 'cinetrack-profile-db', storeName: 'ct_profile', keyCount: 1, entries: [{ key: 'profile:PROFILE-A', value: { profileId: 'PROFILE-A', name: 'A', theme: 'dark-navy', preferences, favoriteActors: [] } }] },
  ];
  return {
    format: 'cinethos-legacy-browser-snapshot',
    formatVersion: 1,
    capturedAt: '2026-12-09T19:59:23.774Z',
    localStorage: { entryCount: entries.length, entries },
    indexedDb: { databaseCount: 2, databaseNames: ['cinetrack-user-lists-db', 'cinetrack-profile-db'], storeCount: stores.length, entryCount: 2, stores },
    ...overrides,
  };
}

describe('legacy browser migration document builder', () => {
  it('builds a v4 document from authoritative localStorage and verifies mirrors without merging them', () => {
    const document = buildLegacyBrowserMigrationDocument(makeSnapshot());
    assert.equal(document.version, 4);
    assert.equal(document.schemaVersion, 3);
    assert.equal(document.activeProfileId, 'PROFILE-A');
    assert.equal(document.profiles.length, 1);
    assert.equal(document.profiles[0].id, 'PROFILE-A');
    assert.deepEqual(document.profiles[0].items.map((item) => item.id), [11]);
    assert.deepEqual(document.profiles[0].preferences.disliked, ['movie:99']);
    assert.equal(document.profiles[0].preferences.theme, 'dark-navy');
    assert.equal(Object.keys(document.cinemaKunye.entries).length, 1);
  });

  it('uses the legacy active-profile scalar when the current active key is absent', () => {
    const value = makeSnapshot();
    value.localStorage.entries = value.localStorage.entries.filter((entry) => entry.key !== 'cinetrack.activeProfile.v1');
    const legacy = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.v1');
    legacy.value = 'PROFILE-A';
    const document = buildLegacyBrowserMigrationDocument(value);
    assert.equal(document.activeProfileId, 'PROFILE-A');
    assert.equal(document.profiles.length, 1);
  });

  it('preserves the observed 900-item / 19-preference / 455-CinemaKunye source shape', () => {
    const value = makeSnapshot();
    const profileDefinitions = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profiles.v1');
    profileDefinitions.value = JSON.stringify([
      { id: 'PROFILE-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false },
      { id: 'PROFILE-B', name: 'B', createdAt: '2026-01-02T00:00:00.000Z', isDemo: false },
    ]);
    value.localStorage.entries.push(
      { key: 'cinetrack.profile.PROFILE-B.watchlist.v1', value: '[]' },
      { key: 'cinetrack.profile.PROFILE-B.preferences.v1', value: '{}' },
      { key: 'cinetrack_fav_actors_PROFILE-B', value: '[]' },
      { key: 'cinetrack_deleted_keys_PROFILE-B', value: '{}' },
    );
    value.localStorage.entryCount += 4;
    value.indexedDb.stores[0].entries.push({ key: 'lists:PROFILE-B', value: [] });
    value.indexedDb.stores[0].keyCount += 1;
    const items = Array.from({ length: 900 }, (_, index) => ({
      id: index + 1,
      media_type: index % 4 === 0 ? 'tv' : 'movie',
      title: `Title ${index + 1}`,
      status: index % 3 === 0 ? 'watchlist' : index % 3 === 1 ? 'completed' : 'watching',
    }));
    const preferences = {
      disliked: Array.from({ length: 19 }, (_, index) => `movie:${1000 + index}`),
      hidden: [],
      providers: [],
      mood: '',
      reminders: false,
      notified: [],
    };
    const cinemaEntries = Object.fromEntries(Array.from({ length: 455 }, (_, index) => {
      const key = `title-${index + 1}`;
      return [key, { contentId: key, title: `Cinema ${index + 1}`, year: 2000, mediaType: 'movie', tmdbId: index + 1, genreIds: [], genres: [], actors: [], updatedAt: '2026-01-01T00:00:00.000Z' }];
    }));
    const setLocal = (key, nextValue) => {
      const entry = value.localStorage.entries.find((item) => item.key === key);
      entry.value = JSON.stringify(nextValue);
    };
    setLocal('cinetrack.profile.PROFILE-A.watchlist.v1', items);
    setLocal('cinetrack.profile.PROFILE-A.preferences.v1', preferences);
    setLocal('ct:cinema-kunye', { schemaVersion: 1, updatedAt: '2026-01-01T00:00:00.000Z', entries: cinemaEntries });
    value.indexedDb.stores[0].entries[0].value = items;
    value.indexedDb.stores[1].entries[0].value.preferences = preferences;
    const document = buildLegacyBrowserMigrationDocument(value);
    assert.equal(document.profiles.length, 1, 'tek profilli Android aktarımı yalnızca aktif profili taşır');
    assert.equal(document.profiles[0].id, 'PROFILE-A');
    assert.equal(document.profiles[0].items.length, 900);
    assert.equal(document.profiles[0].preferences.disliked.length, 19);
    assert.equal(Object.keys(document.cinemaKunye.entries).length, 455);
  });

  it('rejects a populated inactive profile instead of silently dropping its data', () => {
    const value = makeSnapshot();
    const definitions = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profiles.v1');
    definitions.value = JSON.stringify([
      { id: 'PROFILE-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false },
      { id: 'PROFILE-B', name: 'B', createdAt: '2026-01-02T00:00:00.000Z', isDemo: false },
    ]);
    value.localStorage.entries.push(
      { key: 'cinetrack.profile.PROFILE-B.watchlist.v1', value: JSON.stringify([{ id: 22, media_type: 'movie', title: 'Arrival', status: 'completed' }]) },
      { key: 'cinetrack.profile.PROFILE-B.preferences.v1', value: '{}' },
      { key: 'cinetrack_fav_actors_PROFILE-B', value: '[]' },
      { key: 'cinetrack_deleted_keys_PROFILE-B', value: '{}' },
    );
    value.localStorage.entryCount += 4;
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /Tek profil aktarımı güvenli değil/);
  });

  it('rejects unknown localStorage keys instead of silently omitting possible user data', () => {
    const value = makeSnapshot();
    value.localStorage.entries.push({ key: 'unknown-user-setting', value: 'important' });
    value.localStorage.entryCount += 1;
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /Sınıflandırılmamış localStorage/);
  });

  it('rejects a list mirror that differs from the authoritative localStorage records', () => {
    const value = makeSnapshot();
    value.indexedDb.stores[0].entries[0].value = [];
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /localStorage \/ ct_user_lists kayıtları uyuşmuyor/);
  });

  it('rejects non-default UI settings until their native persistence is mapped', () => {
    const value = makeSnapshot();
    const setting = value.localStorage.entries.find((entry) => entry.key === 'cinetrack_hide_listed_items');
    setting.value = '1';
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /UI tercihi için ayrı aktarım/);
  });

  it('classifies service-worker poster LRU metadata as rebuildable system state', () => {
    const value = makeSnapshot();
    value.indexedDb.databaseNames.push('cinetrack-sw-poster-meta');
    value.indexedDb.databaseCount += 1;
    value.indexedDb.stores.push({
      databaseName: 'cinetrack-sw-poster-meta',
      storeName: 'poster_lru',
      keyCount: 3,
      entries: [
        { key: 'poster-1', value: { url: 'https://image.example/1.jpg', lastAccessed: 1, size: 10 } },
        { key: 'poster-2', value: { url: 'https://image.example/2.jpg', lastAccessed: 2, size: 10 } },
        { key: 'poster-3', value: { url: 'https://image.example/3.jpg', lastAccessed: 3, size: 10 } },
      ],
    });
    value.indexedDb.storeCount += 1;
    value.indexedDb.entryCount += 3;
    const inventory = inspectLegacyBrowserSnapshot(value);
    const posterStore = inventory.indexedDbStores.find((store) => store.databaseName === 'cinetrack-sw-poster-meta');
    assert.equal(posterStore.classification, 'system-metadata');
    assert.equal(posterStore.decision, 'skip-system');
    assert.equal(posterStore.blocking, false);
    assert.equal(inventory.issues.length, 0);
  });

  it('classifies every currently known IndexedDB store identity', () => {
    const value = makeSnapshot();
    const known = [
      ['cinetrack-stock-db', 'ct_stock'],
      ['cinetrack-surfaced-db', 'ct_surfaced'],
      ['cinetrack-series-index-db', 'ct_series_index'],
      ['cinetrack-offline-queue-db', 'cinetrack_offline_queue_store'],
      ['cinetrack-candidate-pool-db', 'ct_candidate_pool'],
      ['cinetrack-discovery-history-db', 'ct_discovery_history'],
      ['cinetrack-skip-log-db', 'ct_skip_log'],
      ['cinetrack-ui-prefs-db', 'ct_ui_prefs'],
      ['cinetrack-actor-credits-db', 'ct_actor_credits'],
      ['cinetrack-encodings-db', 'ct_encodings'],
      ['cinetrack-relationship-cache', 'graphs'],
      ['cinetrack-relationship-cache', 'features'],
      ['cinetrack-relationship-cache', 'edges'],
      ['cinetrack-poster-lru-db', 'ct_poster_lru'],
      ['cinetrack-sw-poster-meta', 'poster_lru'],
      ['workbox-expiration', 'cache-entries'],
    ];
    for (const [databaseName, storeName] of known) {
      if (!value.indexedDb.databaseNames.includes(databaseName)) {
        value.indexedDb.databaseNames.push(databaseName);
        value.indexedDb.databaseCount += 1;
      }
      value.indexedDb.stores.push({ databaseName, storeName, keyCount: 0, entries: [] });
    }
    value.indexedDb.storeCount = value.indexedDb.stores.length;
    const inventory = inspectLegacyBrowserSnapshot(value);
    assert.equal(inventory.indexedDbStores.length, known.length + 2);
    assert.equal(inventory.indexedDbStores.some((store) => store.classification === 'unknown'), false);
    assert.equal(inventory.issues.length, 0);
  });

  it('blocks a database with no object stores and snapshots without a complete database-name list', () => {
    const emptyDatabase = makeSnapshot();
    emptyDatabase.indexedDb.databaseNames.push('cinetrack-empty-database');
    emptyDatabase.indexedDb.databaseCount += 1;
    const emptyInventory = inspectLegacyBrowserSnapshot(emptyDatabase);
    assert.equal(emptyInventory.indexedDbDatabases.at(-1).classification, 'unknown');
    assert.equal(emptyInventory.indexedDbDatabases.at(-1).blocking, true);
    assert.throws(() => buildLegacyBrowserMigrationDocument(emptyDatabase), /no classifiable object store/);

    const oldSnapshot = makeSnapshot();
    delete oldSnapshot.indexedDb.databaseNames;
    assert.throws(() => buildLegacyBrowserMigrationDocument(oldSnapshot), /database names are missing or incomplete/);
  });

  it('blocks unknown IndexedDB object stores even when they are empty', () => {
    const value = makeSnapshot();
    value.indexedDb.databaseNames.push('cinetrack-unknown-db');
    value.indexedDb.databaseCount += 1;
    value.indexedDb.stores.push({
      databaseName: 'cinetrack-unknown-db',
      storeName: 'opaque_records',
      keyCount: 0,
      entries: [],
    });
    value.indexedDb.storeCount += 1;
    const inventory = inspectLegacyBrowserSnapshot(value);
    assert.equal(inventory.indexedDbStores.at(-1).classification, 'unknown');
    assert.equal(inventory.indexedDbStores.at(-1).decision, 'block');
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /IndexedDB.*opaque_records/);
  });

  it('blocks non-empty offline queues and discovery history instead of treating them as cache', () => {
    for (const [databaseName, storeName] of [
      ['cinetrack-offline-queue-db', 'cinetrack_offline_queue_store'],
      ['cinetrack-discovery-history-db', 'ct_discovery_history'],
      ['cinetrack-surfaced-db', 'ct_surfaced'],
      ['cinetrack-skip-log-db', 'ct_skip_log'],
      ['cinetrack-ui-prefs-db', 'ct_ui_prefs'],
    ]) {
      const value = makeSnapshot();
      value.indexedDb.databaseNames.push(databaseName);
      value.indexedDb.databaseCount += 1;
      value.indexedDb.stores.push({
        databaseName, storeName, keyCount: 1,
        entries: [{ key: 'pending-or-user-state', value: { payload: 'must-preserve' } }],
      });
      value.indexedDb.storeCount += 1;
      value.indexedDb.entryCount += 1;
      assert.throws(() => buildLegacyBrowserMigrationDocument(value), new RegExp(databaseName));
    }
  });

  it('rejects profile mirror metadata and favorite-actor mismatches', () => {
    const nameMismatch = makeSnapshot();
    const profileMirror = nameMismatch.indexedDb.stores.find((store) => store.storeName === 'ct_profile').entries[0].value;
    profileMirror.name = 'Unexpected';
    assert.throws(() => buildLegacyBrowserMigrationDocument(nameMismatch), /profil adı uyuşmuyor/);

    const actorMismatch = makeSnapshot();
    const actorMirror = actorMismatch.indexedDb.stores.find((store) => store.storeName === 'ct_profile').entries[0].value;
    actorMirror.favoriteActors = [{ id: 77, name: 'Unexpected Actor' }];
    assert.throws(() => buildLegacyBrowserMigrationDocument(actorMismatch), /favori oyuncuları uyuşmuyor/);
  });

  it('rejects extra mirror profile records not present in profile definitions', () => {
    const value = makeSnapshot();
    value.indexedDb.stores[0].entries.push({ key: 'lists:PROFILE-GHOST', value: [] });
    value.indexedDb.stores[0].keyCount += 1;
    value.indexedDb.entryCount += 1;
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /profil tanımlarında bulunmayan mirror kaydı/);
  });

  it('compares profile name, createdAt and demo metadata after deterministic date normalization', () => {
    const snapshot = makeSnapshot();
    const items = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.watchlist.v1').value);
    const preferences = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.preferences.v1').value);
    const cinemaKunye = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'ct:cinema-kunye').value);
    const room = {
      version: 4,
      activeProfileId: 'PROFILE-A',
      profiles: [{
        id: 'PROFILE-A',
        name: 'A',
        createdAt: '2026-01-01T03:00:00+03:00',
        isDemo: false,
        preferences: { ...preferences, theme: 'dark-navy' },
        items,
        favoriteActors: [],
        deleted_keys: {},
      }],
      cinemaKunye,
    };
    const exact = compareLegacySnapshotToRoomDocument(snapshot, JSON.stringify(room));
    assert.equal(exact.profileMetadataMatch, true);
    assert.equal(exact.userPreferencesMatch, true);
    assert.equal(exact.sourceTargetEqual, true);

    room.profiles[0].name = 'Renamed';
    room.profiles[0].createdAt = '2026-01-02T00:00:00.000Z';
    room.profiles[0].isDemo = true;
    const mismatch = compareLegacySnapshotToRoomDocument(snapshot, JSON.stringify(room));
    assert.equal(mismatch.profileMetadataMatch, false);
    assert.deepEqual(mismatch.profiles[0].profileMetadata.mismatches, ['name', 'createdAt', 'isDemo']);
    assert.equal(mismatch.sourceTargetEqual, false);

    const missingSourceField = makeSnapshot();
    const definitionsEntry = missingSourceField.localStorage.entries.find((entry) => entry.key === 'cinetrack.profiles.v1');
    const definitions = JSON.parse(definitionsEntry.value);
    delete definitions[0].isDemo;
    definitionsEntry.value = JSON.stringify(definitions);
    const roomWithDefault = { ...room, profiles: [{ ...room.profiles[0], isDemo: false }] };
    const missing = compareLegacySnapshotToRoomDocument(missingSourceField, JSON.stringify(roomWithDefault));
    assert.equal(missing.profiles[0].profileMetadata.match, false);
    assert.equal(missing.profiles[0].profileMetadata.mismatches.includes('isDemo'), true);
  });

  it('reports watch-status differences separately from general item payload conflicts', () => {
    const snapshot = makeSnapshot();
    const items = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.watchlist.v1').value);
    const preferences = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.preferences.v1').value);
    const cinemaKunye = JSON.parse(snapshot.localStorage.entries.find((entry) => entry.key === 'ct:cinema-kunye').value);
    const room = {
      version: 4,
      activeProfileId: 'PROFILE-A',
      profiles: [{
        id: 'PROFILE-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false,
        preferences: { ...preferences, theme: 'dark-navy' },
        items: items.map((item) => ({ ...item, status: 'watchlist' })),
        favoriteActors: [], deleted_keys: {},
      }],
      cinemaKunye,
    };
    const comparison = compareLegacySnapshotToRoomDocument(snapshot, JSON.stringify(room));
    assert.deepEqual(comparison.profiles[0].statusConflicts, ['movie:11']);
    assert.equal(comparison.sourceTargetEqual, false);
  });

  it('rejects duplicate or invalid list records before creating an import document', () => {
    const value = makeSnapshot();
    const list = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.watchlist.v1');
    list.value = JSON.stringify([
      { id: 11, media_type: 'movie', title: 'Arrival', status: 'completed' },
      { id: 11, media_type: 'movie', title: 'Duplicate', status: 'watchlist' },
    ]);
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /duplicate:items:movie:11/);
  });
  it('uses one acceptance contract and keeps populated user-state stores as hard blockers', () => {
    const source = makeSnapshot();
    const document = buildLegacyBrowserMigrationDocument(source);
    const matched = validateLegacyMigrationTarget(source, JSON.stringify(document));
    assert.equal(matched.accepted, true);
    assert.deepEqual(matched.blockers, []);

    const recaptured = { ...source, capturedAt: '2026-12-10T16:30:00.000Z' };
    const unchanged = validateLegacyMigrationTarget(recaptured, JSON.stringify(document), source);
    assert.equal(unchanged.accepted, true, 'capture timestamps do not count as source data changes');

    const changedDuringImport = JSON.parse(JSON.stringify(recaptured));
    changedDuringImport.localStorage.entries.push({ key: 'new-user-state', value: '1' });
    changedDuringImport.localStorage.entryCount += 1;
    const drifted = validateLegacyMigrationTarget(changedDuringImport, JSON.stringify(document), source);
    assert.equal(drifted.accepted, false);
    assert.ok(drifted.blockers.some((reason) => reason.includes('import öncesi ve sonrası snapshot arasında değişti')));

    source.indexedDb.databaseNames.push('cinetrack-discovery-history-db');
    source.indexedDb.databaseCount += 1;
    source.indexedDb.stores.push({
      databaseName: 'cinetrack-discovery-history-db',
      storeName: 'ct_discovery_history',
      keyCount: 1,
      entries: [{
        key: 'cinetrack_taste_map_PROFILE-A',
        value: {
          profileId: 'PROFILE-A',
          entries: { 'movie:11': { mediaKey: 'movie:11', shownCount: 1 } },
          archivedEntries: {},
          lastRecommendedKeys: ['movie:11'],
        },
      }],
    });
    source.indexedDb.storeCount += 1;
    source.indexedDb.entryCount += 1;

    const blocked = validateLegacyMigrationTarget(source, JSON.stringify(document));
    assert.equal(blocked.accepted, false);
    assert.ok(blocked.blockers.some((reason) => reason.includes('cinetrack-discovery-history-db/ct_discovery_history')));
  });

});
