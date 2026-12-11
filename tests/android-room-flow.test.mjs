import test from 'node:test';
import assert from 'node:assert/strict';

// Browser Storage erişimi bu dosyada yasaktır: herhangi bir okuma/yazma
// çağrısı testi başarısız yapar.
const storageCalls = [];
globalThis.localStorage = {
  getItem: (key) => {
    storageCalls.push(['getItem', key]);
    throw new Error(`unexpected Browser Storage read: ${key}`);
  },
  setItem: (key) => {
    storageCalls.push(['setItem', key]);
    throw new Error(`unexpected Browser Storage write: ${key}`);
  },
  removeItem: (key) => {
    storageCalls.push(['removeItem', key]);
  },
  clear: () => {
    storageCalls.push(['clear']);
  },
  key: () => null,
  get length() { return 0; },
};

const {
  loadRoomProfileHydration,
  readRoomProfileView,
  writeRoomSavedItems,
  writeRoomActiveProfile,
} = await import('../src/app/persistence/android-room-flow.ts');
const { persistProfileSnapshots } = await import('../src/app/persistence/use-app-persistence.ts');

function readStub(table) {
  const calls = [];
  const read = async (group, scopeId) => {
    calls.push([group, scopeId]);
    const value = table[`${group}:${scopeId}`];
    if (value instanceof Error) throw value;
    return value ?? [];
  };
  return { read, calls };
}

function fakeProfile(overrides = {}) {
  return {
    id: 'profile-a',
    name: 'Profil A',
    createdAt: '2026-01-01T00:00:00.000Z',
    preferences: { disliked: [], providers: [], mood: '', reminders: false, notified: [] },
    items: [],
    favoriteActors: [],
    ...overrides,
  };
}

test('Android hydration: Room okuma hatası fırlatır ve hiçbir veri yazmaz', async () => {
  const writes = [];
  const { read } = readStub({
    'profiles:global': new Error('room read failed'),
  });
  await assert.rejects(loadRoomProfileHydration(read), /room read failed/);
  assert.deepEqual(writes, [], 'okuma hatasında yazım yapılmamalı');
});

test('Android hydration: Room boşsa ilk kurulum olarak ayrılır ve yazım yapılmaz', async () => {
  const { read } = readStub({
    'profiles:global': [],
    'activeProfile:global': [],
  });
  assert.deepEqual(await loadRoomProfileHydration(read), { status: 'empty' });
  assert.deepEqual(storageCalls, []);
});

test('Android hydration: okunan profil ve aktif profil kimliği döner', async () => {
  const profiles = [fakeProfile(), fakeProfile({ id: 'profile-b', name: 'Profil B' })];
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'profile-b' }],
  });
  assert.deepEqual(await loadRoomProfileHydration(read), {
    status: 'loaded',
    profiles,
    activeProfileId: 'profile-b',
  });
});

test('Android hydration: geçersiz aktif profil ilk profile düşer', async () => {
  const profiles = [fakeProfile()];
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'missing' }],
  });
  const result = await loadRoomProfileHydration(read);
  assert.equal(result.status, 'loaded');
  assert.equal(result.activeProfileId, 'profile-a');
});

test('Android profil değişimi: görünüm yalnızca Room verisinden okunur', async () => {
  const { read, calls } = readStub({
    'savedItems:profile-b': [{ key: 'savedItems', payload: [{ id: 2, media_type: 'tv' }] }],
    'preferences:profile-b': [{ key: 'preferences', payload: { mood: 'sakin' } }],
    'favoriteActors:profile-b': [{ key: 'favoriteActors', payload: [{ id: 9 }] }],
    'tombstones:profile-b': [{ key: 'tombstones', payload: { 'movie:1': '2026-01-01' } }],
  });
  const view = await readRoomProfileView(read, 'profile-b');
  assert.deepEqual(view.items, [{ id: 2, media_type: 'tv' }]);
  assert.deepEqual(view.preferences, { mood: 'sakin' });
  assert.deepEqual(view.favoriteActors, [{ id: 9 }]);
  assert.deepEqual(view.deletedKeys, { 'movie:1': '2026-01-01' });
  // Yalnızca hedef profil kapsamı okunur; başka profil veya global kapsam yok.
  assert.ok(calls.every(([, scopeId]) => scopeId === 'profile-b'));
  assert.deepEqual(storageCalls, [], 'Browser Storage okunmamalı');
});

test('Android profil değişimi: okuma hatası fırlatır ve kısmi durum üretmez', async () => {
  const { read } = readStub({
    'savedItems:profile-b': [{ key: 'savedItems', payload: [] }],
    'preferences:profile-b': new Error('room read failed'),
    'favoriteActors:profile-b': [],
    'tombstones:profile-b': [],
  });
  await assert.rejects(readRoomProfileView(read, 'profile-b'), /room read failed/);
  assert.deepEqual(storageCalls, []);
});

test('Android profil görünümü: kayıt yoksa boş ama güvenli varsayılanlar döner', async () => {
  const { read } = readStub({});
  const view = await readRoomProfileView(read, 'profile-new');
  assert.deepEqual(view.items, []);
  assert.deepEqual(view.favoriteActors, []);
  assert.deepEqual(view.deletedKeys, {});
  assert.deepEqual(view.preferences.disliked, []);
});

test('Android yazımları Room grubuna ve profile scope una gider', async () => {
  const writes = [];
  const write = async (group, scopeId, records) => {
    writes.push([group, scopeId, records]);
  };
  await writeRoomSavedItems(write, 'profile-b', [{ id: 1 }]);
  await writeRoomActiveProfile(write, 'profile-b');
  assert.deepEqual(writes, [
    ['savedItems', 'profile-b', [{ key: 'savedItems', payload: [{ id: 1 }] }]],
    ['activeProfile', 'global', [{ key: 'activeProfile', payload: 'profile-b' }]],
  ]);
  assert.deepEqual(storageCalls, []);
});

test('Android yazım hatası başarı sayılmaz: hata çağırana iletilir', async () => {
  const write = async () => {
    throw new Error('room write failed');
  };
  await assert.rejects(writeRoomSavedItems(write, 'profile-a', []), /room write failed/);
  await assert.rejects(writeRoomActiveProfile(write, 'profile-a'), /room write failed/);
});

test('persistProfileSnapshots Android: Room yazar, Browser Storage ve saveUserLists çağrılmaz', async () => {
  const roomWrites = [];
  const userListWrites = [];
  const storageWrites = [];
  const failures = await persistProfileSnapshots([fakeProfile()], {
    isAndroid: true,
    storage: {
      setItem: (key) => storageWrites.push(key),
      getItem: () => null,
      removeItem: () => {},
      clear: () => {},
      key: () => null,
      length: 0,
    },
    roomWrite: async (group, scopeId) => {
      roomWrites.push([group, scopeId]);
    },
    writeUserLists: async (profileId) => {
      userListWrites.push(profileId);
    },
  });
  assert.deepEqual(failures, []);
  assert.deepEqual(userListWrites, [], 'saveUserListsIdb Android de çağrılmamalı');
  assert.deepEqual(storageWrites, [], 'localStorage yazımı olmamalı');
  assert.ok(roomWrites.some(([group]) => group === 'preferences'));
  assert.ok(roomWrites.some(([group]) => group === 'favoriteActors'));
  assert.ok(roomWrites.some(([group]) => group === 'tombstones'));
  assert.ok(roomWrites.some(([group]) => group === 'profiles'));
});

test('persistProfileSnapshots Android: tek Room yazımı başarısızsa başarısızlık raporlanır', async () => {
  const failures = await persistProfileSnapshots([fakeProfile()], {
    isAndroid: true,
    storage: null,
    roomWrite: async (group) => {
      if (group === 'tombstones') throw new Error('room write failed');
    },
    writeUserLists: async () => {},
  });
  assert.equal(failures.length, 1);
  assert.match(failures[0], /room write failed/);
});

test('persistProfileSnapshots Web: Browser Storage ve saveUserLists korunur, Room çağrılmaz', async () => {
  const roomWrites = [];
  const userListWrites = [];
  const storageWrites = [];
  const failures = await persistProfileSnapshots([fakeProfile()], {
    isAndroid: false,
    storage: {
      setItem: (key) => storageWrites.push(key),
      getItem: () => null,
      removeItem: () => {},
      clear: () => {},
      key: () => null,
      length: 0,
    },
    roomWrite: async (group) => {
      roomWrites.push(group);
    },
    writeUserLists: async (profileId) => {
      userListWrites.push(profileId);
    },
  });
  assert.deepEqual(failures, []);
  assert.deepEqual(roomWrites, [], 'Web/PWA Room yazımı yapmamalı');
  assert.deepEqual(userListWrites, ['profile-a']);
  assert.ok(storageWrites.length > 0, 'Web/PWA localStorage yazımı korunmalı');
});
