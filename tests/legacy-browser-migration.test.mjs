import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { buildLegacyBrowserMigrationDocument } from '../src/services/legacy-browser-migration.ts';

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
    { key: 'ct:cinema-kunye', value: JSON.stringify({ schemaVersion: 1, updatedAt: '2026-01-01T00:00:00.000Z', entries: { 'arrival-2016': { contentId: 'arrival-2016', title: 'Arrival', year: 2016, mediaType: 'movie', updatedAt: '2026-01-01T00:00:00.000Z' } } }) },
    { key: 'cinetrack_hide_listed_items', value: '0' },
    { key: 'cinetrack.profile.v1', value: 'A' },
  ];
  const stores = [
    { databaseName: 'cinetrack-user-lists-db', storeName: 'ct_user_lists', keyCount: 1, entries: [{ key: 'lists:PROFILE-A', value: items }] },
    { databaseName: 'cinetrack-profile-db', storeName: 'ct_profile', keyCount: 1, entries: [{ key: 'profile:PROFILE-A', value: { profileId: 'PROFILE-A', theme: 'dark-navy', preferences } }] },
  ];
  return {
    format: 'cinethos-legacy-browser-snapshot',
    formatVersion: 1,
    capturedAt: '2026-12-09T19:59:23.774Z',
    localStorage: { entryCount: entries.length, entries },
    indexedDb: { databaseCount: 2, storeCount: stores.length, entryCount: 2, stores },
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

  it('rejects duplicate or invalid list records before creating an import document', () => {
    const value = makeSnapshot();
    const list = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.PROFILE-A.watchlist.v1');
    list.value = JSON.stringify([
      { id: 11, media_type: 'movie', title: 'Arrival', status: 'completed' },
      { id: 11, media_type: 'movie', title: 'Duplicate', status: 'watchlist' },
    ]);
    assert.throws(() => buildLegacyBrowserMigrationDocument(value), /duplicate:items:movie:11/);
  });
});
