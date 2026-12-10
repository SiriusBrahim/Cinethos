import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  compareLegacySnapshotToRoomDocument,
  inspectLegacyBrowserSnapshot,
} from '../src/services/legacy-browser-comparison.ts';

function snapshot(overrides = {}) {
  const entries = [
    { key: 'cinetrack.profiles.v1', value: JSON.stringify([{ id: 'Profile-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false }]) },
    { key: 'cinetrack.profile.Profile-A.watchlist.v1', value: JSON.stringify([{ id: 11, media_type: 'movie', title: 'Arrival' }]) },
    { key: 'cinetrack.profile.Profile-A.preferences.v1', value: JSON.stringify({ mood: 'sci-fi', disliked: ['horror'] }) },
    { key: 'cinetrack_fav_actors_Profile-A', value: JSON.stringify([{ id: 42, name: 'Actor A' }]) },
    { key: 'cinetrack_deleted_keys_Profile-A', value: JSON.stringify({ 'tv:99': '2026-01-01T00:00:00.000Z' }) },
    { key: 'cinetrack.activeProfile.v1', value: 'Profile-A' },
    { key: 'ct:cinema-kunye', value: JSON.stringify({ schemaVersion: 1, updatedAt: '2026-12-01T00:00:00.000Z', entries: { 'arrival-2016': { contentId: 'arrival-2016', title: 'Arrival', year: 2016, mediaType: 'movie', updatedAt: '2026-12-01T00:00:00.000Z' } } }) },
    { key: 'unclassified-cache-key', value: 'keep-me-visible' },
  ];
  return {
    format: 'cinethos-legacy-browser-snapshot',
    formatVersion: 1,
    capturedAt: '2026-12-01T00:00:00.000Z',
    localStorage: { entryCount: entries.length, entries },
    indexedDb: { databaseCount: 2, databaseNames: ['cinetrack-user-lists-db', 'cinetrack-profile-db'], storeCount: 2, entryCount: 2, stores: [
      { databaseName: 'cinetrack-user-lists-db', storeName: 'ct_user_lists', keyCount: 1, entries: [{ key: 'lists:Profile-A', value: [{ id: 11, media_type: 'movie', title: 'Arrival' }] }] },
      { databaseName: 'cinetrack-profile-db', storeName: 'ct_profile', keyCount: 1, entries: [{ key: 'profile:Profile-A', value: { profileId: 'Profile-A', name: 'A', preferences: { mood: 'sci-fi', disliked: ['horror'] }, favoriteActors: [{ id: 42, name: 'Actor A' }], theme: 'dark-navy' } }] },
    ] },
    ...overrides,
  };
}

function roomDocument(profileId = 'Profile-A') {
  return JSON.stringify({
    version: 4,
    activeProfileId: profileId,
    cinemaKunye: { schemaVersion: 1, updatedAt: '2026-12-01T00:00:00.000Z', entries: { 'arrival-2016': { contentId: 'arrival-2016', title: 'Arrival', year: 2016, mediaType: 'movie', updatedAt: '2026-12-01T00:00:00.000Z' } } },
    profiles: [{
      id: profileId,
      name: 'A',
      createdAt: '2026-01-01T00:00:00.000Z',
      isDemo: false,
      preferences: { mood: 'sci-fi', disliked: ['horror'], theme: 'dark-navy' },
      items: [{ id: 11, media_type: 'movie', title: 'Arrival' }],
      favoriteActors: [{ id: 42, name: 'Actor A' }],
      deleted_keys: { 'tv:99': '2026-01-01T00:00:00.000Z' },
    }],
  });
}

describe('legacy browser inventory and Room comparison', () => {
  it('inventories raw profile IDs, profile records, unknown keys and IndexedDB stores', () => {
    const report = inspectLegacyBrowserSnapshot(snapshot());
    assert.equal(report.profileDefinitionCount, 1);
    assert.equal(report.activeProfileId, 'Profile-A');
    assert.equal(report.cinemaKunyeCount, 1);
    assert.equal(report.profiles[0].rawProfileId, 'Profile-A');
    assert.deepEqual(report.profiles[0].counts, { items: 1, favoriteActors: 1, tombstones: 1 });
    assert.deepEqual(report.unclassifiedLocalStorageKeys, ['unclassified-cache-key']);
    assert.deepEqual(report.indexedDbStores.map(({ databaseName, storeName, entryCount }) => ({ databaseName, storeName, entryCount })), [
      { databaseName: 'cinetrack-user-lists-db', storeName: 'ct_user_lists', entryCount: 1 },
      { databaseName: 'cinetrack-profile-db', storeName: 'ct_profile', entryCount: 1 },
    ]);
    assert.deepEqual(report.issues, []);
  });

  it('accepts an empty v4 Room snapshot before the first migration', () => {
    const report = compareLegacySnapshotToRoomDocument(
      snapshot(),
      JSON.stringify({ version: 4, activeProfileId: null, profiles: [], cinemaKunye: { entries: {} } }),
    );
    assert.equal(report.roomProfileCount, 0);
    assert.equal(report.profiles[0].status, 'missing-in-room');
    assert.deepEqual(report.profiles[0].items.missingInRoom, ['movie:11']);
    assert.equal(report.activeProfileStatus, 'missing-in-room');
    assert.equal(report.migrationReady, false);
  });

  it('compares only the active profile and explicitly reports empty secondary shells', () => {
    const value = snapshot();
    const definitions = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profiles.v1');
    definitions.value = JSON.stringify([
      { id: 'Profile-A', name: 'A', createdAt: '2026-01-01T00:00:00.000Z', isDemo: false },
      { id: 'Profile-B', name: 'Empty shell', createdAt: '2026-01-02T00:00:00.000Z', isDemo: false },
    ]);
    value.localStorage.entries.push(
      { key: 'cinetrack.profile.Profile-B.watchlist.v1', value: '[]' },
      { key: 'cinetrack.profile.Profile-B.preferences.v1', value: JSON.stringify({ disliked: [], hidden: [], providers: [], mood: '', reminders: false, notified: [] }) },
      { key: 'cinetrack_fav_actors_Profile-B', value: '[]' },
      { key: 'cinetrack_deleted_keys_Profile-B', value: '{}' },
    );
    value.localStorage.entryCount = value.localStorage.entries.length;

    const report = compareLegacySnapshotToRoomDocument(value, roomDocument());
    assert.equal(report.sourceDefinitionCount, 2);
    assert.equal(report.sourceProfileCount, 1);
    assert.deepEqual(report.ignoredEmptyProfileIds, ['Profile-B']);
    assert.equal(report.profiles.length, 1);
    assert.equal(report.profiles[0].rawProfileId, 'Profile-A');
    assert.equal(report.profiles[0].status, 'matched');
    assert.deepEqual(report.inventoryIssues, []);
  });

  it('reports exact key and payload equality without declaring migration ready', () => {
    const report = compareLegacySnapshotToRoomDocument(snapshot(), roomDocument());
    assert.equal(report.profiles[0].status, 'matched');
    assert.deepEqual(report.profiles[0].items, {
      sourceCount: 1, roomCount: 1, missingInRoom: [], extraInRoom: [], payloadConflicts: [],
    });
    assert.deepEqual(report.profiles[0].favoriteActors.missingInRoom, []);
    assert.deepEqual(report.profiles[0].tombstones.extraInRoom, []);
    assert.equal(report.profiles[0].preferencesMatch, true);
    assert.equal(report.profiles[0].themeMatch, true);
    assert.deepEqual(report.cinemaKunye, { sourceCount: 1, roomCount: 1, missingInRoom: [], extraInRoom: [], payloadConflicts: [] });
    assert.equal(report.sourceActiveProfileId, 'Profile-A');
    assert.equal(report.roomActiveProfileId, 'Profile-A');
    assert.equal(report.activeProfileStatus, 'matched');
    assert.equal(report.migrationReady, false);
  });

  it('reports missing, extra and conflicting records separately', () => {
    const document = JSON.parse(roomDocument());
    document.profiles[0].items = [
      { id: 11, media_type: 'movie', title: 'Arrival (changed)' },
      { id: 12, media_type: 'tv', title: 'Extra' },
    ];
    const report = compareLegacySnapshotToRoomDocument(snapshot(), JSON.stringify(document));
    assert.deepEqual(report.profiles[0].items.missingInRoom, []);
    assert.deepEqual(report.profiles[0].items.extraInRoom, ['tv:12']);
    assert.deepEqual(report.profiles[0].items.payloadConflicts, ['movie:11']);
  });

  it('retains source key counts when a profile is absent from Room', () => {
    const report = compareLegacySnapshotToRoomDocument(snapshot(), JSON.stringify({ version: 4, profiles: [{ id: 'Other', items: [], favoriteActors: [], deleted_keys: {} }] }));
    assert.equal(report.profiles[0].status, 'missing-in-room');
    assert.equal(report.profiles[0].items.sourceCount, 1);
    assert.deepEqual(report.profiles[0].items.missingInRoom, ['movie:11']);
    assert.equal(report.profiles[0].favoriteActors.sourceCount, 1);
    assert.deepEqual(report.profiles[0].tombstones.missingInRoom, ['tv:99']);
  });

  it('does not silently equate raw IDs that only differ by normalization', () => {
    const report = compareLegacySnapshotToRoomDocument(snapshot(), roomDocument('profile-a'));
    assert.equal(report.profiles[0].status, 'unresolved-id-mapping');
    assert.deepEqual(report.profiles[0].items.missingInRoom, ['movie:11']);
    assert.deepEqual(report.profiles[0].favoriteActors.missingInRoom, ['42']);
    assert.deepEqual(report.profiles[0].tombstones.missingInRoom, ['tv:99']);
    assert.deepEqual(report.roomOnlyProfileIds, ['profile-a']);
    assert.equal(report.activeProfileStatus, 'unresolved-id-mapping');
  });

  it('flags duplicate source media keys instead of silently collapsing them', () => {
    const value = snapshot();
    const list = value.localStorage.entries.find((entry) => entry.key === 'cinetrack.profile.Profile-A.watchlist.v1');
    list.value = JSON.stringify([
      { id: 11, media_type: 'movie', title: 'Arrival' },
      { id: 11, media_type: 'movie', title: 'Arrival duplicate' },
    ]);
    const report = inspectLegacyBrowserSnapshot(value);
    assert.ok(report.issues.some((issue) => issue.includes('duplicate:items:movie:11')));
  });

  it('rejects legacy single-profile documents as an incomplete comparison baseline', () => {
    assert.throws(
      () => compareLegacySnapshotToRoomDocument(snapshot(), JSON.stringify({ version: 3, items: [] })),
      /full version 4 backup document/,
    );
  });
});
