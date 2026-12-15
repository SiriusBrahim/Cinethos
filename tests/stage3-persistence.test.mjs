import test from 'node:test';
import assert from 'node:assert/strict';

function storageStub() {
  const values = new Map();
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, String(value)),
    removeItem: (key) => values.delete(key),
    clear: () => values.clear(),
    key: (index) => [...values.keys()][index] ?? null,
    get length() { return values.size; },
    values,
  };
}

globalThis.localStorage = storageStub();
const { stage3Persistence } = await import('../src/services/stage3-persistence.ts');

test('Stage 3 web adapter round-trips opaque payloads without normalization', async () => {
  const input = [{ key: 'snapshot', payload: { entries: [{ id: 'movie:1', unknown: { keep: true } }], algorithmVersion: 7 } }];
  await stage3Persistence.write('discoveryHistory', 'profile-a', input);
  assert.deepEqual(await stage3Persistence.read('discoveryHistory', 'profile-a'), input);
});

test('Stage 3 web adapter isolates profile scopes', async () => {
  await stage3Persistence.write('skipLog', 'profile-a', [{ key: 'movie:1', payload: { count: 2 } }]);
  assert.deepEqual(await stage3Persistence.read('skipLog', 'profile-b'), []);
  assert.equal((await stage3Persistence.read('skipLog', 'profile-a')).length, 1);
});

test('Stage 3 web adapter rejects duplicate and malformed keys', async () => {
  await assert.rejects(
    stage3Persistence.write('preferences', 'profile-a', [
      { key: 'same', payload: {} },
      { key: 'same', payload: {} },
    ]),
    /invalid or duplicated/,
  );
});

test('Stage 3 web adapter fails closed on corrupt persisted JSON', async () => {
  globalThis.localStorage.setItem('cinethos.stage3.offlineQueue.global.v1', '{broken');
  await assert.rejects(stage3Persistence.read('offlineQueue', 'global'));
});

test('Stage 3 web adapter round-trips savedItems payload', async () => {
  const items = [{ id: 1, media_type: 'movie', title: 'Film', status: 'watchlist' }];
  await stage3Persistence.write('savedItems', 'profile-a', [{ key: 'savedItems', payload: items }]);
  const read = await stage3Persistence.read('savedItems', 'profile-a');
  assert.deepEqual(read, [{ key: 'savedItems', payload: items }]);
});

test('Stage 3 web adapter isolates savedItems across profiles', async () => {
  await stage3Persistence.write('savedItems', 'profile-a', [{ key: 'savedItems', payload: [{ id: 1 }] }]);
  await stage3Persistence.write('savedItems', 'profile-b', [{ key: 'savedItems', payload: [{ id: 2 }] }]);
  const a = await stage3Persistence.read('savedItems', 'profile-a');
  const b = await stage3Persistence.read('savedItems', 'profile-b');
  assert.deepEqual(a[0].payload, [{ id: 1 }]);
  assert.deepEqual(b[0].payload, [{ id: 2 }]);
});

test('Stage 3 web adapter rejects empty/malformed record keys', async () => {
  await assert.rejects(
    stage3Persistence.write('savedItems', 'profile-a', [{ key: '   ', payload: [] }]),
    /invalid or duplicated/
  );
});
