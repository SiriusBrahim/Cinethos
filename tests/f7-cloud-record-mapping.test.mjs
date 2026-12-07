import test from 'node:test';
import assert from 'node:assert/strict';

import {
  applyCloudRecordsToProfiles,
  buildCloudRecords,
  itemRecordId,
  mediaKeyOfItem,
  profileRecordId,
  snapshotRecordDigest,
} from '../src/cloud/record-mapping.ts';

function profile(overrides = {}) {
  return {
    id: 'p1',
    name: 'Profilim',
    createdAt: '2026-01-01T00:00:00.000Z',
    preferences: { disliked: [], hidden: [], providers: [], mood: '', reminders: false, notified: [] },
    items: [
      {
        id: 603,
        media_type: 'movie',
        title: 'The Matrix',
        vote_average: 8.2,
        vote_count: 1,
        popularity: 1,
        genre_ids: [],
        status: 'completed',
        personal_rating: 9,
        updatedAt: '2026-11-01T00:00:00.000Z',
      },
    ],
    favoriteActors: [],
    isDemo: false,
    ...overrides,
  };
}

test('buildCloudRecords: profil + her yapım için deterministik kayıt üretir', () => {
  const records = buildCloudRecords({ profiles: [profile()], deviceId: 'd1', nowIso: '2026-11-20T00:00:00.000Z' });
  const ids = records.map((record) => record.id).sort();
  assert.deepEqual(ids, [itemRecordId('p1', 'movie:603'), profileRecordId('p1')]);
  assert.equal(records.every((record) => record.revision === 1), true);
  assert.equal(records.find((record) => record.kind === 'item').key, 'movie:603');
});

test('buildCloudRecords: aynı içerik yeniden üretildiğinde sürüm artmaz', () => {
  const first = buildCloudRecords({ profiles: [profile()], deviceId: 'd1', nowIso: '2026-11-20T00:00:00.000Z' });
  const previous = Object.fromEntries(first.map((record) => [record.id, record]));
  const second = buildCloudRecords({
    profiles: [profile()],
    deviceId: 'd1',
    nowIso: '2026-11-21T00:00:00.000Z',
    previous,
  });
  assert.deepEqual(
    second.map((record) => record.revision),
    first.map((record) => record.revision)
  );
  assert.equal(snapshotRecordDigest(second), snapshotRecordDigest(first));
});

test('buildCloudRecords: içerik değiştiğinde sürüm bir artar', () => {
  const first = buildCloudRecords({ profiles: [profile()], deviceId: 'd1', nowIso: '2026-11-20T00:00:00.000Z' });
  const previous = Object.fromEntries(first.map((record) => [record.id, record]));
  const changed = profile();
  changed.items[0].personal_rating = 10;
  const second = buildCloudRecords({
    profiles: [changed],
    deviceId: 'd1',
    nowIso: '2026-11-21T00:00:00.000Z',
    previous,
  });
  const item = second.find((record) => record.kind === 'item');
  assert.equal(item.revision, 2);
});

test('buildCloudRecords: silme işaretleri tombstone kaydına dönüşür', () => {
  const records = buildCloudRecords({
    profiles: [profile({ deleted_keys: { 'movie:99': '2026-11-10T00:00:00.000Z' } })],
    deviceId: 'd1',
    nowIso: '2026-11-20T00:00:00.000Z',
  });
  const tombstone = records.find((record) => record.key === 'movie:99');
  assert.ok(tombstone);
  assert.equal(tombstone.deletedAt, '2026-11-10T00:00:00.000Z');
  assert.equal(tombstone.payload, null);
});

test('applyCloudRecordsToProfiles: ilk girişte bulut verisi yerele alınır', () => {
  const records = [
    {
      id: profileRecordId('p2'),
      profileId: 'p2',
      kind: 'profile',
      key: 'preferences',
      revision: 1,
      updatedAt: '2026-11-20T00:00:00.000Z',
      deletedAt: null,
      deviceId: 'd2',
      payload: {
        name: 'Bulut Profili',
        createdAt: '2026-10-01T00:00:00.000Z',
        preferences: { disliked: ['movie:1'], hidden: [], providers: [], mood: '', reminders: false, notified: [] },
        favoriteActors: [{ id: 5, name: 'Oyuncu' }],
        isDemo: false,
      },
    },
    {
      id: itemRecordId('p2', 'tv:1399'),
      profileId: 'p2',
      kind: 'item',
      key: 'tv:1399',
      revision: 1,
      updatedAt: '2026-11-20T00:00:00.000Z',
      deletedAt: null,
      deviceId: 'd2',
      payload: { id: 1399, media_type: 'tv', title: 'Dizi', status: 'watching' },
    },
  ];

  const result = applyCloudRecordsToProfiles({
    profiles: [],
    activeProfileId: 'p1',
    records,
    nowIso: '2026-11-21T00:00:00.000Z',
  });

  assert.equal(result.profiles.length, 1);
  assert.equal(result.profiles[0].name, 'Bulut Profili');
  assert.equal(result.profiles[0].items.length, 1);
  assert.equal(result.profiles[0].items[0].media_type, 'tv');
  assert.deepEqual(result.profiles[0].preferences.disliked, ['movie:1']);
  assert.equal(result.activeProfileId, 'p2');
  assert.equal(result.appliedItems, 1);
});

test('applyCloudRecordsToProfiles: tombstone kaydı yerelden siler ve tekrar diriltmez', () => {
  const result = applyCloudRecordsToProfiles({
    profiles: [profile()],
    activeProfileId: 'p1',
    records: [
      {
        id: itemRecordId('p1', 'movie:603'),
        profileId: 'p1',
        kind: 'item',
        key: 'movie:603',
        revision: 2,
        updatedAt: '2026-11-25T00:00:00.000Z',
        deletedAt: '2026-11-25T00:00:00.000Z',
        deviceId: 'd2',
        payload: null,
      },
    ],
    nowIso: '2026-11-26T00:00:00.000Z',
  });

  assert.equal(result.profiles[0].items.length, 0);
  assert.equal(result.removedItems, 1);
  assert.equal(result.profiles[0].deleted_keys['movie:603'], '2026-11-25T00:00:00.000Z');
});

test('applyCloudRecordsToProfiles: mevcut kayıt güncellenir, yenisi çoğaltılmaz', () => {
  const result = applyCloudRecordsToProfiles({
    profiles: [profile()],
    activeProfileId: 'p1',
    records: [
      {
        id: itemRecordId('p1', 'movie:603'),
        profileId: 'p1',
        kind: 'item',
        key: 'movie:603',
        revision: 2,
        updatedAt: '2026-11-25T00:00:00.000Z',
        deletedAt: null,
        deviceId: 'd2',
        payload: { id: 603, media_type: 'movie', title: 'The Matrix', status: 'watchlist', personal_rating: 7 },
      },
    ],
    nowIso: '2026-11-26T00:00:00.000Z',
  });

  assert.equal(result.profiles[0].items.length, 1);
  assert.equal(result.profiles[0].items[0].status, 'watchlist');
  assert.equal(result.profiles[0].items[0].title, 'The Matrix');
  assert.equal(result.appliedItems, 0);
});

test('applyCloudRecordsToProfiles: girdi profilleri değiştirilmez', () => {
  const current = profile();
  const before = JSON.parse(JSON.stringify(current));
  applyCloudRecordsToProfiles({
    profiles: [current],
    activeProfileId: 'p1',
    records: [
      {
        id: itemRecordId('p1', 'movie:603'),
        profileId: 'p1',
        kind: 'item',
        key: 'movie:603',
        revision: 2,
        updatedAt: '2026-11-25T00:00:00.000Z',
        deletedAt: '2026-11-25T00:00:00.000Z',
        deviceId: 'd2',
        payload: null,
      },
    ],
    nowIso: '2026-11-26T00:00:00.000Z',
  });
  assert.deepEqual(current, before);
});

test('mediaKeyOfItem: film ve dizi anahtarlarını ayırır', () => {
  assert.equal(mediaKeyOfItem({ media_type: 'movie', id: 100 }), 'movie:100');
  assert.equal(mediaKeyOfItem({ media_type: 'tv', id: 100 }), 'tv:100');
});
