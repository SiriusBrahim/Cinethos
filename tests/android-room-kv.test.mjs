import test from 'node:test';
import assert from 'node:assert/strict';

const { androidRoomGet, androidRoomSet, androidRoomDelete } = await import(
  '../src/services/android-room-kv.ts'
);
const { androidDepotTarget: storageTarget } = await import('../src/services/storage-idb.ts');
const { androidDepotTarget: clientTarget } = await import('../src/services/client-depots.ts');

/** Stage 3 facade davranışını taklit eden bellek içi arka uç. */
function fakeFacade() {
  const groups = new Map();
  const state = { failWrite: false, failRead: false };
  const keyOf = (group, scopeId) => `${group}:${scopeId}`;
  return {
    groups,
    state,
    async read(group, scopeId) {
      if (state.failRead) throw new Error('room read failed');
      return (groups.get(keyOf(group, scopeId)) ?? []).map((row) => ({ ...row }));
    },
    async write(group, scopeId, records) {
      if (state.failWrite) throw new Error('room write failed');
      groups.set(keyOf(group, scopeId), records.map((row) => ({ ...row })));
    },
  };
}

test('Android Room KV: kayıt yazılır ve geri okunur', async () => {
  const facade = fakeFacade();
  const result = await androidRoomSet('uiPreferences', 'PROFILE-A', 'uiPreferences', { sort: 'new' }, facade);
  assert.deepEqual(result, { persisted: true });
  assert.deepEqual(await androidRoomGet('uiPreferences', 'PROFILE-A', 'uiPreferences', facade), { sort: 'new' });
});

test('Android Room KV: profil kapsamları izoledir', async () => {
  const facade = fakeFacade();
  await androidRoomSet('skipLog', 'PROFILE-A', 'skipLog', [{ key: 'movie:1' }], facade);
  await androidRoomSet('skipLog', 'PROFILE-B', 'skipLog', [{ key: 'movie:2' }], facade);
  assert.deepEqual(await androidRoomGet('skipLog', 'PROFILE-A', 'skipLog', facade), [{ key: 'movie:1' }]);
  assert.deepEqual(await androidRoomGet('skipLog', 'PROFILE-B', 'skipLog', facade), [{ key: 'movie:2' }]);
});

test('Android Room KV: eksik kayıt null döner, okuma hatası fırlatır', async () => {
  const facade = fakeFacade();
  assert.equal(await androidRoomGet('tasteMap', 'PROFILE-A', 'tasteMap', facade), null);
  facade.state.failRead = true;
  await assert.rejects(androidRoomGet('tasteMap', 'PROFILE-A', 'tasteMap', facade), /room read failed/);
});

test('Android Room KV: yazma hatası başarı sayılmaz ve yutulmaz', async () => {
  const facade = fakeFacade();
  facade.state.failWrite = true;
  const result = await androidRoomSet('stockUserData', 'global', 'stock', { movies: [] }, facade);
  assert.equal(result.persisted, false);
  assert.match(result.error, /room write failed/);
});

test('Android Room KV: silme yalnızca hedef kaydı kaldırır', async () => {
  const facade = fakeFacade();
  await androidRoomSet('candidatePoolUserData', 'PROFILE-A', 'movie', { items: [1] }, facade);
  await androidRoomSet('candidatePoolUserData', 'PROFILE-A', 'tv', { items: [2] }, facade);
  const deleted = await androidRoomDelete('candidatePoolUserData', 'PROFILE-A', 'movie', facade);
  assert.deepEqual(deleted, { persisted: true });
  assert.equal(await androidRoomGet('candidatePoolUserData', 'PROFILE-A', 'movie', facade), null);
  assert.deepEqual(await androidRoomGet('candidatePoolUserData', 'PROFILE-A', 'tv', facade), { items: [2] });
});

test('Android Room KV: silme native tek kayıt silme kullanır', async () => {
  const removed = [];
  const facade = {
    async read() {
      return [];
    },
    async write() {
      throw new Error('write çağrılmamalı');
    },
    async remove(group, scopeId, recordKey) {
      removed.push([group, scopeId, recordKey]);
    },
  };
  const result = await androidRoomDelete('candidatePoolUserData', 'PROFILE-A', 'movie', facade);
  assert.deepEqual(result, { persisted: true });
  assert.deepEqual(removed, [['candidatePoolUserData', 'PROFILE-A', 'movie']]);
});

test('Android Room KV: eşzamanlı yazımlar tüm kayıtları korur', async () => {
  const stores = new Map();
  const keyOf = (group, scopeId) => `${group}:${scopeId}`;
  const facade = {
    async read(group, scopeId) {
      return [...(stores.get(keyOf(group, scopeId))?.values() ?? [])];
    },
    async write(group, scopeId, records) {
      const store = stores.get(keyOf(group, scopeId)) ?? new Map();
      for (const row of records) store.set(row.key, { ...row });
      stores.set(keyOf(group, scopeId), store);
    },
  };

  await Promise.all([
    androidRoomSet('candidatePoolUserData', 'PROFILE-A', 'movie', { items: [1] }, facade),
    androidRoomSet('candidatePoolUserData', 'PROFILE-A', 'tv', { items: [2] }, facade),
  ]);

  assert.deepEqual(await androidRoomGet('candidatePoolUserData', 'PROFILE-A', 'movie', facade), { items: [1] });
  assert.deepEqual(await androidRoomGet('candidatePoolUserData', 'PROFILE-A', 'tv', facade), { items: [2] });
});

test('Android Room KV: aynı kapsam eşzamanlı yazımları sıraya alınır, örtüşmez', async () => {
  const order = [];
  let active = 0;
  let overlap = false;
  const facade = {
    async read() {
      return [];
    },
    async write(group, scopeId, records) {
      if (active > 0) overlap = true;
      active += 1;
      order.push(`start:${records[0].payload.v}`);
      await new Promise((resolve) => setTimeout(resolve, 10));
      order.push(`end:${records[0].payload.v}`);
      active -= 1;
    },
  };
  await Promise.all([
    androidRoomSet('preferences', 'PROFILE-A', 'preferences', { v: 1 }, facade),
    androidRoomSet('preferences', 'PROFILE-A', 'preferences', { v: 2 }, facade),
  ]);
  assert.equal(overlap, false, 'aynı kapsam yazımları üst üste çalışmamalı');
  assert.deepEqual(order, ['start:1', 'end:1', 'start:2', 'end:2']);
});

test('Android depo eşlemesi: global gruplar global kapsamda kalır', () => {
  assert.deepEqual(storageTarget('ct_stock', 'stock_main'), {
    group: 'stockUserData', scopeId: 'global', recordKey: 'stock',
  });
  assert.deepEqual(storageTarget('ct_surfaced', 'surfaced_entries'), {
    group: 'surfacedHistory', scopeId: 'global', recordKey: 'surfaced_entries',
  });
  assert.deepEqual(storageTarget('ct_series_index', 'series_index_main'), {
    group: 'seriesIndexUserData', scopeId: 'global', recordKey: 'seriesIndex',
  });
  assert.equal(storageTarget('ct_surfaced', 'unexpected'), null);
});

test('Android depo eşlemesi: profil verileri doğru profil kapsamına gider', () => {
  assert.deepEqual(storageTarget('ct_user_lists', 'lists:PROFILE-A'), {
    group: 'savedItems', scopeId: 'PROFILE-A', recordKey: 'savedItems',
  });
  assert.deepEqual(clientTarget('ct_skip_log', 'skip:PROFILE-A'), {
    group: 'skipLog', scopeId: 'PROFILE-A', recordKey: 'skipLog',
  });
  assert.deepEqual(clientTarget('ct_ui_prefs', 'ui_prefs:PROFILE-B'), {
    group: 'uiPreferences', scopeId: 'PROFILE-B', recordKey: 'uiPreferences',
  });
  assert.equal(clientTarget('ct_actor_credits', 'actor:1'), null);
});
