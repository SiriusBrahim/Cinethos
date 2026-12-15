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
  createRoomProfile,
  ensureInitialRoomProfile,
  loadRoomProfileHydration,
  profileGroupRecords,
  readRoomProfileView,
  registerRoomProfiles,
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

test('Android upgrade: Room boşken eski APK profil verisi yalnızca okunur ve needs-registration döner', async () => {
  const previousStorage = globalThis.localStorage;
  globalThis.__CINETHOS_FORCE_NATIVE_ANDROID__ = true;
  const values = new Map([
    ['cinetrack.profiles.v1', JSON.stringify([{ id: 'profile-old', name: 'Eski Profil', createdAt: '2025-01-01' }, { id: 'profile-second', name: 'İkinci Profil', createdAt: '2025-02-01' }])],
    ['cinetrack.activeProfile.v1', 'profile-second'],
    ['cinetrack.profile.profile-old.watchlist.v1', JSON.stringify([{ id: 88, media_type: 'movie', title: 'Eski Film', status: 'completed' }])],
    ['cinetrack.profile.profile-old.preferences.v1', JSON.stringify({ mood: 'dark' })],
    ['cinetrack.profile.profile-second.watchlist.v1', JSON.stringify([{ id: 89, media_type: 'tv', name: 'Eski Dizi', status: 'watching' }])],
  ]);
  globalThis.localStorage = {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, String(value)),
    removeItem: (key) => values.delete(key),
    key: (index) => Array.from(values.keys())[index] ?? null,
    get length() { return values.size; },
  };
  try {
    const { read } = readStub({ 'profiles:global': [], 'activeProfile:global': [] });
    const result = await loadRoomProfileHydration(read, async () => { throw new Error('legacy import should not read Room profile groups yet'); });
    assert.equal(result.status, 'needs-registration');
    assert.equal(result.activeProfileId, 'PROFILE-SECOND');
    assert.equal(result.profiles.length, 2);
    assert.equal(result.profiles[0].items[0].id, 88);
    assert.equal(result.profiles[1].items[0].id, 89);
    assert.equal(result.profiles[0].preferences.mood, 'dark');
    assert.equal(values.has('cinetrack.profile.profile-old.watchlist.v1'), true, 'legacy source must remain intact');
    assert.equal(values.get('cinetrack.activeProfile.v1'), 'profile-second', 'active profile source must remain intact');
  } finally {
    globalThis.localStorage = previousStorage;
    delete globalThis.__CINETHOS_FORCE_NATIVE_ANDROID__;
  }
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
    roomWrite: async (group, scopeId, records) => {
      roomWrites.push([group, scopeId, records]);
    },
    writeUserLists: async (profileId) => {
      userListWrites.push(profileId);
    },
  });
  assert.deepEqual(failures, []);
  assert.deepEqual(userListWrites, [], 'saveUserListsIdb Android de çağrılmamalı');
  assert.deepEqual(storageWrites, [], 'localStorage yazımı olmamalı');
  // Profil satırı önce yazılmalı; grup yazımları satırın varlığına bağlıdır.
  assert.deepEqual(roomWrites[0][0], 'profiles');
  assert.ok(roomWrites.some(([group]) => group === 'preferences'));
  assert.ok(roomWrites.some(([group]) => group === 'favoriteActors'));
  assert.ok(roomWrites.some(([group]) => group === 'tombstones'));
  assert.ok(roomWrites.some(([group]) => group === 'savedItems'));
});

test('persistProfileSnapshots Android: profil yazımı başarısızsa grup yazımı denenmez', async () => {
  const roomWrites = [];
  const failures = await persistProfileSnapshots([fakeProfile({ items: [{ id: 1 }] })], {
    isAndroid: true,
    storage: null,
    roomWrite: async (group, scopeId, records) => {
      roomWrites.push([group, scopeId, records]);
      if (group === 'profiles') throw new Error('profile row write failed');
    },
    writeUserLists: async () => {},
  });
  assert.equal(roomWrites.length, 1);
  assert.equal(roomWrites[0][0], 'profiles');
  assert.equal(failures.length, 1);
  assert.match(failures[0], /profile row write failed/);
});

test('Android hidrasyon: aktif profil grup kayıtları Room görünümünden birleştirilir', async () => {
  const profiles = [
    fakeProfile({ items: [{ id: 1 }] }),
    fakeProfile({ id: 'profile-b', name: 'Profil B', items: [{ id: 2 }] }),
  ];
  const views = {
    'profile-a': { items: [{ id: 7 }], preferences: { mood: 'sakin' }, favoriteActors: [{ id: 3 }], deletedKeys: { 'movie:1': '2026-01-01' } },
    'profile-b': { items: [{ id: 8 }], preferences: { mood: 'hizli' }, favoriteActors: [], deletedKeys: {} },
  };
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'profile-b' }],
  });
  const result = await loadRoomProfileHydration(read, async (profileId) => views[profileId]);
  assert.equal(result.status, 'loaded');
  assert.equal(result.activeProfileId, 'profile-b');
  assert.deepEqual(result.profiles.map((profile) => profile.items), [[{ id: 7 }], [{ id: 8 }]]);
  assert.equal(result.profiles[0].preferences.mood, 'sakin');
  assert.deepEqual(result.profiles[0].deleted_keys, { 'movie:1': '2026-01-01' });
  assert.deepEqual(storageCalls, []);
});

test('Android hidrasyon: gerçek Room satırı yoksa kayıt onarımı istenir', async () => {
  const profiles = [fakeProfile()];
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'profile-a' }],
  });
  const result = await loadRoomProfileHydration(read, async () => {
    const error = new Error('profil yok');
    error.code = 'PROFILE_NOT_FOUND';
    throw error;
  });
  assert.equal(result.status, 'needs-registration');
  assert.deepEqual(result.profiles, profiles);
});

test('Android hidrasyon: grup okuma hatası fail-closed kalır', async () => {
  const profiles = [fakeProfile()];
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'profile-a' }],
  });
  await assert.rejects(
    loadRoomProfileHydration(read, async () => {
      throw new Error('room group read failed');
    }),
    /room group read failed/,
  );
});

test('İlk kurulum: varsayılan profil gerçek Room satırı ve başlangıç kayıtlarıyla oluşturulur', async () => {
  const calls = [];
  const profile = fakeProfile();
  await ensureInitialRoomProfile(async (input) => {
    calls.push(input);
    return { activeProfileId: input.activeProfileId };
  }, profile);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].activeProfileId, 'profile-a');
  assert.deepEqual(calls[0].profiles, [profile]);
  assert.deepEqual(
    calls[0].records.map((record) => record.group).sort(),
    ['favoriteActors', 'preferences', 'savedItems', 'tombstones'],
  );
  assert.deepEqual(storageCalls, []);
});

test('İkinci profil: mevcut profiller korunur, yeni profil kayıtları tek çağrıda yazılır', async () => {
  const calls = [];
  const first = fakeProfile({ items: [{ id: 1 }] });
  const second = fakeProfile({ id: 'profile-b', name: 'Profil B' });
  await createRoomProfile(async (input) => {
    calls.push(input);
    return { activeProfileId: input.activeProfileId };
  }, [first, second], second);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].activeProfileId, 'profile-b');
  // Mevcut profil boş veriyle ezilmez.
  assert.deepEqual(calls[0].profiles, [first, second]);
  assert.ok(calls[0].records.every((record) => record.scopeId === 'profile-b'));
  assert.deepEqual(storageCalls, []);
});

test('Room profil oluşturma hatası: hata iletilir, Browser Storage fallback yok', async () => {
  const profile = fakeProfile();
  await assert.rejects(
    createRoomProfile(async () => {
      throw new Error('room profile create failed');
    }, [profile], profile),
    /room profile create failed/,
  );
  await assert.rejects(
    ensureInitialRoomProfile(async () => ({ activeProfileId: 'yanlis' }), profile),
    /aktif profil yanıtı/,
  );
  assert.deepEqual(storageCalls, []);
});

test('Kayıt onarımı: tüm profillerin grup kayıtları tek çağrıda yazılır', async () => {
  const calls = [];
  const profiles = [fakeProfile({ items: [{ id: 1 }] }), fakeProfile({ id: 'profile-b', items: [{ id: 2 }] })];
  await registerRoomProfiles(async (input) => {
    calls.push(input);
    return { activeProfileId: input.activeProfileId };
  }, profiles, 'profile-b');
  assert.equal(calls.length, 1);
  const scopes = new Set(calls[0].records.map((record) => record.scopeId));
  assert.deepEqual([...scopes].sort(), ['profile-a', 'profile-b']);
  assert.equal(calls[0].records.length, profiles.length * 4);
});

test('profilGroupRecords: boş profil dört boş grup kaydı üretir', () => {
  const records = profileGroupRecords(fakeProfile());
  assert.deepEqual(records.map((record) => [record.group, record.key]), [
    ['preferences', 'preferences'],
    ['favoriteActors', 'favoriteActors'],
    ['tombstones', 'tombstones'],
    ['savedItems', 'savedItems'],
  ]);
  assert.deepEqual(records[3].payload, []);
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

// --------------------------------------------------- eski sürüm profil kurtarma
// Room dolu olsa bile önceki hatalı APK'nın bıraktığı boş varsayılan profil
// eski sürüm verisinin keşfini engellememelidir.
const legacySourceStub = (profiles, activeId) => ({
  hasData: () => true,
  load: () => profiles,
  activeProfileId: () => activeId,
});

test('Eski sürüm kurtarma: Room yalnızca boş varsayılan kabuk içeriyorsa profiller kayıt için iletilir', async () => {
  const defaultProfile = fakeProfile({ id: 'PROFILE-DEFAULT', name: 'Profilim' });
  const legacyA = fakeProfile({ id: 'PROFILE-A', name: 'Eski A', items: [{ id: 1 }] });
  const legacyB = fakeProfile({ id: 'PROFILE-B', name: 'Eski B', favoriteActors: [{ id: 5 }] });
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: [defaultProfile] }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'PROFILE-DEFAULT' }],
  });
  const hydration = await loadRoomProfileHydration(
    read,
    async () => ({ items: [], preferences: { disliked: [], providers: [], mood: '', reminders: false, notified: [] }, favoriteActors: [], deletedKeys: {} }),
    legacySourceStub([legacyA, legacyB], 'PROFILE-B'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(hydration.profiles.map((profile) => profile.id), ['PROFILE-DEFAULT', 'PROFILE-A', 'PROFILE-B']);
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-A', 'PROFILE-B']);
  // Mevcut Room seçimi korunur.
  assert.equal(hydration.activeProfileId, 'PROFILE-DEFAULT');
});

test('Eski sürüm kurtarma: bir eski profil Room’da veriyle duruyorsa yeniden aktarım yapılmaz', async () => {
  const migrated = fakeProfile({ id: 'PROFILE-A', items: [{ id: 9 }] });
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: [migrated] }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'PROFILE-A' }],
  });
  const hydration = await loadRoomProfileHydration(
    read,
    async () => ({ items: [{ id: 9 }], preferences: { disliked: [], providers: [], mood: '', reminders: false, notified: [] }, favoriteActors: [], deletedKeys: {} }),
    legacySourceStub([fakeProfile({ id: 'PROFILE-A', items: [{ id: 9 }] })], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(hydration.activeProfileId, 'PROFILE-A');
});

test('Eski sürüm kurtarma: Room boşken aktif profil kimliği eski sürümden gelir', async () => {
  const legacyA = fakeProfile({ id: 'PROFILE-A' });
  const legacyB = fakeProfile({ id: 'PROFILE-B' });
  const { read } = readStub({ 'profiles:global': [], 'activeProfile:global': [] });
  const hydration = await loadRoomProfileHydration(
    read,
    async () => ({ items: [], preferences: { disliked: [], providers: [], mood: '', reminders: false, notified: [] }, favoriteActors: [], deletedKeys: {} }),
    legacySourceStub([legacyA, legacyB], 'PROFILE-B'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.equal(hydration.activeProfileId, 'PROFILE-B');
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-A', 'PROFILE-B']);
});

/** Kayıt köprüsünü taklit eder: yazılan satırlar tabloda tutulur. */
function registerRoomStub({ dropItems = false } = {}) {
  const table = {};
  const calls = [];
  const create = async (input) => {
    calls.push(input);
    table['profiles:global'] = [{ key: 'profiles', payload: input.profiles }];
    table['activeProfile:global'] = [{ key: 'activeProfile', payload: input.activeProfileId }];
    for (const record of input.records) {
      table[`${record.group}:${record.scopeId}`] = [{
        key: record.key,
        payload: record.group === 'savedItems' && dropItems ? [] : record.payload,
      }];
    }
    return { activeProfileId: input.activeProfileId };
  };
  return { table, calls, create };
}

test('Kayıt onarımı: yalnızca eski profillerin kayıtları yazılır ve readback doğrulanır', async () => {
  const defaultProfile = fakeProfile({ id: 'PROFILE-DEFAULT', name: 'Profilim' });
  const legacy = fakeProfile({ id: 'PROFILE-A', name: 'Eski A', items: [{ id: 1 }] });
  const room = registerRoomStub();
  const read = async (group, scopeId) => room.table[`${group}:${scopeId}`] ?? [];
  await registerRoomProfiles(room.create, [defaultProfile, legacy], 'PROFILE-DEFAULT', {
    read,
    recordProfileIds: ['PROFILE-A'],
  });
  assert.equal(room.calls.length, 1);
  assert.deepEqual(
    [...new Set(room.calls[0].records.map((record) => record.scopeId))],
    ['PROFILE-A'],
  );
  assert.equal(room.calls[0].profiles.length, 2);
});

test('Kayıt onarımı: Room readback eşleşmezse hata fırlatır', async () => {
  const legacy = fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] });
  const room = registerRoomStub({ dropItems: true });
  const read = async (group, scopeId) => room.table[`${group}:${scopeId}`] ?? [];
  await assert.rejects(
    registerRoomProfiles(room.create, [legacy], 'PROFILE-A', { read, recordProfileIds: ['PROFILE-A'] }),
    /kayıtları Room'dan doğrulanamadı/,
  );
});

test('Kayıt onarımı: ikinci açılışta aynı profiller yeniden yazılmaz (duplicate yok)', async () => {
  const legacy = fakeProfile({ id: 'PROFILE-A', name: 'Eski A', items: [{ id: 1 }] });
  const room = registerRoomStub();
  const read = async (group, scopeId) => room.table[`${group}:${scopeId}`] ?? [];
  await registerRoomProfiles(room.create, [legacy], 'PROFILE-A', { read, recordProfileIds: ['PROFILE-A'] });
  const hydration = await loadRoomProfileHydration(
    read,
    (profileId) => readRoomProfileView(read, profileId),
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(hydration.profiles.length, 1);
  assert.deepEqual(hydration.profiles[0].items, [{ id: 1 }]);
});

test('persistProfileSnapshots Android: başarısız yazım ok=false sonucu üretir', async () => {
  const failures = await persistProfileSnapshots([fakeProfile()], {
    isAndroid: true,
    storage: null,
    roomWrite: async (group) => {
      if (group === 'savedItems') throw new Error('room write failed');
    },
    writeUserLists: async () => {},
  });
  assert.equal(failures.length, 1);
  assert.match(failures[0], /room write failed/);
});

// -------------------------------------- eski sürüm kurtarma: profil başına karar
// Her eski profil ayrı değerlendirilir. Aktarılmış bir profil diğerlerini
// durdurmaz; boş Room kabuğu ikinci satır olarak eklenmez.

const emptyView = () => ({
  items: [],
  preferences: { disliked: [], providers: [], mood: '', reminders: false, notified: [] },
  favoriteActors: [],
  deletedKeys: {},
});

/**
 * Room tablosunu, kayıt köprüsünü ve okuyucuyu birlikte taklit eder. `views`
 * verilen profillerin grup kayıtlarını tabloya yazar; verilmeyen gruplar boştur.
 */
function roomHarness({ profiles, views = {}, dropGroups = [] }) {
  const table = {
    'profiles:global': [{ key: 'profiles', payload: profiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: profiles[0]?.id ?? '' }],
  };
  for (const profile of profiles) {
    const view = views[profile.id] ?? emptyView();
    table[`savedItems:${profile.id}`] = [{ key: 'savedItems', payload: view.items }];
    table[`preferences:${profile.id}`] = [{ key: 'preferences', payload: view.preferences }];
    table[`favoriteActors:${profile.id}`] = [{ key: 'favoriteActors', payload: view.favoriteActors }];
    table[`tombstones:${profile.id}`] = [{ key: 'tombstones', payload: view.deletedKeys }];
  }
  const calls = [];
  const create = async (input) => {
    calls.push(input);
    table['profiles:global'] = [{ key: 'profiles', payload: input.profiles }];
    table['activeProfile:global'] = [{ key: 'activeProfile', payload: input.activeProfileId }];
    for (const record of input.records) {
      let payload = record.payload;
      if (dropGroups.includes(record.group)) {
        if (record.group === 'savedItems' || record.group === 'favoriteActors') payload = [];
        else if (record.group === 'preferences') payload = emptyView().preferences;
        else if (record.group === 'tombstones') payload = {};
      }
      table[`${record.group}:${record.scopeId}`] = [{ key: record.key, payload }];
    }
    return { activeProfileId: input.activeProfileId };
  };
  const read = async (group, scopeId) => table[`${group}:${scopeId}`] ?? [];
  return { table, calls, create, read, readView: (profileId) => readRoomProfileView(read, profileId) };
}

const roomSnapshot = (profiles) => ({
  'profiles:global': [{ key: 'profiles', payload: profiles }],
  'activeProfile:global': [{ key: 'activeProfile', payload: profiles[0].id }],
});

function profileIds(profiles) {
  return profiles.map((profile) => profile.id);
}

function assertUniqueIds(profiles) {
  assert.equal(new Set(profileIds(profiles)).size, profiles.length, 'profil kimlikleri benzersiz olmalı');
}

test('Kurtarma 1: Room A dolu, B eksik -> yalnızca B kurtarılır', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 9 }] });
  const legacyA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 9 }] });
  const legacyB = fakeProfile({ id: 'PROFILE-B', name: 'B', items: [{ id: 2 }] });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 9 }] } },
  });
  const { read } = readStub(roomSnapshot([roomA]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    legacySourceStub([legacyA, legacyB], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(profileIds(hydration.profiles), ['PROFILE-A', 'PROFILE-B']);
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-B']);
  assert.equal(hydration.activeProfileId, 'PROFILE-A');

  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assert.equal(harness.calls.length, 1);
  assertUniqueIds(harness.calls[0].profiles);
  assert.deepEqual([...new Set(harness.calls[0].records.map((record) => record.scopeId))], ['PROFILE-B']);
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, [{ id: 2 }]);
  // A'nın kayıtları yeniden yazılmaz.
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, [{ id: 9 }]);
});

test('Kurtarma 2: Room A dolu, B boş kabuk -> eski veri kabuğa aktarılır', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A', items: [{ id: 9 }] });
  const shellB = fakeProfile({ id: 'PROFILE-B', name: 'Profilim' });
  const legacyB = fakeProfile({
    id: 'PROFILE-B',
    name: 'Eski B',
    items: [{ id: 2 }],
    preferences: { disliked: [], providers: [], mood: 'sakin', reminders: false, notified: [] },
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const harness = roomHarness({
    profiles: [roomA, shellB],
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 9 }] } },
  });
  const { read } = readStub(roomSnapshot([roomA, shellB]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    legacySourceStub([fakeProfile({ id: 'PROFILE-A', items: [{ id: 9 }] }), legacyB], 'PROFILE-B'),
  );
  assert.equal(hydration.status, 'needs-registration');
  // Kabuk ikinci kez listeye eklenmez.
  assert.deepEqual(profileIds(hydration.profiles), ['PROFILE-A', 'PROFILE-B']);
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-B']);
  const completed = hydration.profiles[1];
  assert.equal(completed.name, 'Profilim', 'Room kabuk satırı korunur');
  assert.deepEqual(completed.items, [{ id: 2 }]);
  assert.equal(completed.preferences.mood, 'sakin');
  assert.deepEqual(completed.favoriteActors, [{ id: 5 }]);
  assert.deepEqual(completed.deleted_keys, { 'movie:3': '2026-02-01' });

  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assertUniqueIds(harness.calls[0].profiles);
  assert.deepEqual([...new Set(harness.calls[0].records.map((record) => record.scopeId))], ['PROFILE-B']);
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, [{ id: 2 }]);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-B'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['tombstones:PROFILE-B'][0].payload, { 'movie:3': '2026-02-01' });
});

test('Kurtarma 3: Room A ve B dolu -> tekrar migration yapılmaz', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] });
  const roomB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const full = (id) => ({ ...emptyView(), items: [{ id }] });
  const harness = roomHarness({ profiles: [roomA, roomB], views: { 'PROFILE-A': full(1), 'PROFILE-B': full(2) } });
  const { read } = readStub(roomSnapshot([roomA, roomB]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    legacySourceStub([
      fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] }),
      fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] }),
    ], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(hydration.legacyProfileIds, undefined);
  assert.equal(harness.calls.length, 0, 'hiçbir Room yazımı yapılmamalı');
});

test('Kurtarma 4: varsayılan kabuk ile aynı kimlikli eski profil duplicate üretmez', async () => {
  const shell = fakeProfile({ id: 'PROFILE-DEFAULT', name: 'Profilim' });
  const legacy = fakeProfile({ id: 'PROFILE-DEFAULT', name: 'Eski Profil', items: [{ id: 7 }] });
  const harness = roomHarness({ profiles: [shell] });
  const { read } = readStub(roomSnapshot([shell]));
  const hydration = await loadRoomProfileHydration(read, harness.readView, legacySourceStub([legacy], 'PROFILE-DEFAULT'));
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(profileIds(hydration.profiles), ['PROFILE-DEFAULT']);
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-DEFAULT']);
  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assert.equal(harness.calls.length, 1);
  assertUniqueIds(harness.calls[0].profiles);
  assert.equal(harness.calls[0].profiles.length, 1);
  assert.deepEqual(harness.table['savedItems:PROFILE-DEFAULT'][0].payload, [{ id: 7 }]);
});

test('Kurtarma 5: birden fazla eksik profil birlikte kurtarılır', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] });
  const legacyB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const legacyC = fakeProfile({ id: 'PROFILE-C', favoriteActors: [{ id: 3 }] });
  const harness = roomHarness({ profiles: [roomA], views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 1 }] } } });
  const { read } = readStub(roomSnapshot([roomA]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    legacySourceStub([fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] }), legacyB, legacyC], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(profileIds(hydration.profiles), ['PROFILE-A', 'PROFILE-B', 'PROFILE-C']);
  assert.deepEqual([...hydration.legacyProfileIds].sort(), ['PROFILE-B', 'PROFILE-C']);
  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assert.deepEqual(
    [...new Set(harness.calls[0].records.map((record) => record.scopeId))].sort(),
    ['PROFILE-B', 'PROFILE-C'],
  );
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, [{ id: 2 }]);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-C'][0].payload, [{ id: 3 }]);
});

test('Kurtarma 6: kurtarma sonrası profil listesinde duplicate kimlik yok', async () => {
  const shellA = fakeProfile({ id: 'PROFILE-A', name: 'Profilim' });
  const roomB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const harness = roomHarness({ profiles: [shellA, roomB], views: { 'PROFILE-B': { ...emptyView(), items: [{ id: 2 }] } } });
  const { read } = readStub(roomSnapshot([shellA, roomB]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    legacySourceStub([
      fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] }),
      fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] }),
      fakeProfile({ id: 'PROFILE-C', items: [{ id: 3 }] }),
    ], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(profileIds(hydration.profiles), ['PROFILE-A', 'PROFILE-B', 'PROFILE-C']);
  assertUniqueIds(hydration.profiles);
  // Benzersiz liste kayıt köprüsünün doğrulamasından geçer.
  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assertUniqueIds(harness.calls[0].profiles);
  assertUniqueIds(harness.table['profiles:global'][0].payload);
});

test('Kurtarma 7: dolu Room profilinin kayıtları değişmez', async () => {
  const fullView = {
    items: [{ id: 1, title: 'Korunan' }],
    preferences: { disliked: [4], providers: ['netflix'], mood: 'sakin', reminders: true, notified: [9] },
    favoriteActors: [{ id: 5 }],
    deletedKeys: { 'movie:3': '2026-02-01' },
  };
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1, title: 'Korunan' }] });
  const harness = roomHarness({ profiles: [roomA], views: { 'PROFILE-A': fullView } });
  const before = {
    savedItems: [...harness.table['savedItems:PROFILE-A'][0].payload],
    preferences: { ...harness.table['preferences:PROFILE-A'][0].payload },
    favoriteActors: [...harness.table['favoriteActors:PROFILE-A'][0].payload],
    tombstones: { ...harness.table['tombstones:PROFILE-A'][0].payload },
  };
  const { read } = readStub(roomSnapshot([roomA]));
  const hydration = await loadRoomProfileHydration(
    read,
    harness.readView,
    // Eski sürüm A için farklı veri taşısa bile Room'daki dolu veri ezilmez.
    legacySourceStub([
      fakeProfile({ id: 'PROFILE-A', items: [{ id: 99 }], favoriteActors: [{ id: 77 }] }),
      fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] }),
    ], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-B']);
  const roomAInList = hydration.profiles.find((profile) => profile.id === 'PROFILE-A');
  assert.deepEqual(roomAInList, roomA, 'dolu Room profil satırı aynen kalır');
  await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
    read: harness.read,
    recordProfileIds: hydration.legacyProfileIds,
  });
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, before.savedItems);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, before.preferences);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, before.favoriteActors);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, before.tombstones);
  assert.deepEqual(harness.calls[0].profiles.find((profile) => profile.id === 'PROFILE-A'), roomA);
});

test('Kurtarma 8: kurtarma sonrası ikinci açılış yeniden import etmez', async () => {
  const shell = fakeProfile({ id: 'PROFILE-A', name: 'Profilim' });
  const legacyA = fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] });
  const legacyB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const harness = roomHarness({ profiles: [shell] });
  const firstRead = readStub(roomSnapshot([shell]));
  const first = await loadRoomProfileHydration(firstRead.read, harness.readView, legacySourceStub([legacyA, legacyB], 'PROFILE-A'));
  assert.equal(first.status, 'needs-registration');
  await registerRoomProfiles(harness.create, first.profiles, first.activeProfileId, {
    read: harness.read,
    recordProfileIds: first.legacyProfileIds,
  });
  assert.equal(harness.calls.length, 1);

  const second = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacyA, legacyB], 'PROFILE-A'),
  );
  assert.equal(second.status, 'loaded');
  assert.equal(second.legacyProfileIds, undefined);
  assertUniqueIds(second.profiles);
  assert.deepEqual(profileIds(second.profiles), ['PROFILE-A', 'PROFILE-B']);
  assert.deepEqual(second.profiles[0].items, [{ id: 1 }]);
  assert.deepEqual(second.profiles[1].items, [{ id: 2 }]);
  assert.equal(harness.calls.length, 1, 'ikinci açılışta yeni yazım olmamalı');
  assert.equal(harness.table['profiles:global'][0].payload.length, 2);
});

// ------------------------------- eski sürüm kurtarma: grup bazlı bütünlük
// Her profil için savedItems, preferences, favoriteActors ve tombstones ayrı
// değerlendirilir. Dolu Room grubu korunur ve yazılmaz; yalnızca Room'da boş
// olup eski kaynakta anlamlı veri bulunan gruplar Room'a gönderilir.

const meaningfulPrefs = (mood = 'sakin') => ({
  disliked: [1],
  providers: ['netflix'],
  mood,
  reminders: true,
  notified: [2],
});

/** Kurtarma planını alır ve uygunsa yalnızca kurtarılacak kayıt gruplarını yazar. */
async function recoverAndRegister(harness, legacyProfiles, activeId) {
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub(legacyProfiles, activeId),
  );
  if (hydration.status === 'needs-registration') {
    await registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
      read: harness.read,
      ...(hydration.legacyRecords
        ? { recordGroups: hydration.legacyRecords }
        : hydration.legacyProfileIds && hydration.legacyProfileIds.length > 0
          ? { recordProfileIds: hydration.legacyProfileIds }
          : {}),
    });
  }
  return hydration;
}

const groupsOf = (records) => records.map((record) => record.group).sort();

test('Grup kurtarma 1: savedItems dolu, favorites boş -> yalnız favoriteActors kurtarılır', async () => {
  const roomItems = [{ id: 1, title: 'Room öğesi' }];
  const roomA = fakeProfile({ id: 'PROFILE-A', items: roomItems });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: roomItems } },
  });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99, title: 'Eski öğe' }],
    favoriteActors: [{ id: 5 }],
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(hydration.legacyProfileIds, ['PROFILE-A']);
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['favoriteActors']);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors']);
  assert.equal(harness.calls[0].records[0].scopeId, 'PROFILE-A');
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, emptyView().preferences);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, {});
  assert.deepEqual(hydration.profiles[0].items, roomItems);
  assert.deepEqual(hydration.profiles[0].favoriteActors, [{ id: 5 }]);
});

test('Grup kurtarma 2: savedItems dolu, tombstones boş -> yalnız tombstones kurtarılır', async () => {
  const roomItems = [{ id: 1, title: 'Room öğesi' }];
  const roomA = fakeProfile({ id: 'PROFILE-A', items: roomItems });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: roomItems } },
  });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['tombstones']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['tombstones']);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, { 'movie:3': '2026-02-01' });
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, []);
  assert.deepEqual(hydration.profiles[0].items, roomItems);
});

test('Grup kurtarma 3: savedItems dolu, preferences boş -> yalnız preferences kurtarılır', async () => {
  const roomItems = [{ id: 1, title: 'Room öğesi' }];
  const roomA = fakeProfile({ id: 'PROFILE-A', items: roomItems });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: roomItems } },
  });
  const legacyPrefs = meaningfulPrefs('eski');
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: legacyPrefs,
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['preferences']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['preferences']);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, legacyPrefs);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, []);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, {});
  assert.deepEqual(hydration.profiles[0].preferences, legacyPrefs);
});

test('Grup kurtarma 4: favoriteActors dolu, savedItems boş -> yalnız savedItems kurtarılır', async () => {
  const roomFavorites = [{ id: 1, name: 'Room oyuncusu' }];
  const roomA = fakeProfile({ id: 'PROFILE-A', favoriteActors: roomFavorites });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), favoriteActors: roomFavorites } },
  });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 7 }],
    favoriteActors: [{ id: 9 }],
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['savedItems']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['savedItems']);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, [{ id: 7 }]);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, roomFavorites);
  assert.deepEqual(hydration.profiles[0].favoriteActors, roomFavorites);
});

test('Grup kurtarma 5: birden fazla boş grup -> yalnız eksik gruplar kurtarılır', async () => {
  const roomItems = [{ id: 1, title: 'Room öğesi' }];
  const roomPrefs = meaningfulPrefs('room');
  const roomA = fakeProfile({
    id: 'PROFILE-A',
    items: roomItems,
    preferences: roomPrefs,
  });
  const harness = roomHarness({
    profiles: [roomA],
    views: {
      'PROFILE-A': {
        ...emptyView(),
        items: roomItems,
        preferences: roomPrefs,
      },
    },
  });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['favoriteActors', 'tombstones']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors', 'tombstones']);
  assert.equal(harness.calls[0].records.length, 2);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, roomPrefs);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, { 'movie:3': '2026-02-01' });
});

test('Grup kurtarma 6: tüm gruplar dolu -> hiçbir kurtarma yazımı yapılmaz', async () => {
  const fullView = {
    items: [{ id: 1, title: 'Korunan' }],
    preferences: meaningfulPrefs('room'),
    favoriteActors: [{ id: 5 }],
    deletedKeys: { 'movie:3': '2026-02-01' },
  };
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'A' });
  const harness = roomHarness({ profiles: [roomA], views: { 'PROFILE-A': fullView } });
  const before = JSON.stringify(harness.table);
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 77 }],
    deleted_keys: { 'movie:99': '2026-03-01' },
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(hydration.status, 'loaded');
  assert.equal(hydration.legacyProfileIds, undefined);
  assert.equal(hydration.legacyRecords, undefined);
  assert.equal(harness.calls.length, 0, 'tüm gruplar doluyken yazım yapılmamalı');
  assert.equal(JSON.stringify(harness.table), before);
});

test('Grup kurtarma 7: mevcut dolu grupların içeriği değişmez, profil kimliği korunur', async () => {
  const roomItems = [{ id: 1, title: 'Korunan öğe' }];
  const roomPrefs = meaningfulPrefs('room');
  const roomA = fakeProfile({
    id: 'PROFILE-A',
    name: 'Room Adı',
    createdAt: '2024-05-05T00:00:00.000Z',
    items: roomItems,
    preferences: roomPrefs,
  });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: roomItems, preferences: roomPrefs } },
  });
  const beforeItems = JSON.stringify(harness.table['savedItems:PROFILE-A'][0].payload);
  const beforePrefs = JSON.stringify(harness.table['preferences:PROFILE-A'][0].payload);
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    name: 'Eski Ad',
    createdAt: '2020-01-01T00:00:00.000Z',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors', 'tombstones']);
  assert.equal(JSON.stringify(harness.table['savedItems:PROFILE-A'][0].payload), beforeItems);
  assert.equal(JSON.stringify(harness.table['preferences:PROFILE-A'][0].payload), beforePrefs);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, { 'movie:3': '2026-02-01' });
  const recoveredProfile = harness.calls[0].profiles.find((profile) => profile.id === 'PROFILE-A');
  assert.equal(recoveredProfile.name, 'Room Adı');
  assert.equal(recoveredProfile.createdAt, '2024-05-05T00:00:00.000Z');
  assert.deepEqual(recoveredProfile.items, roomItems);
  assert.deepEqual(recoveredProfile.preferences, roomPrefs);
});

test('Grup kurtarma 8: preferences readback uyuşmazlığı hata üretir', async () => {
  const shell = fakeProfile({ id: 'PROFILE-A', name: 'Profilim' });
  const harness = roomHarness({
    profiles: [shell],
    dropGroups: ['preferences'],
  });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    preferences: meaningfulPrefs('eski'),
  });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'needs-registration');
  await assert.rejects(
    registerRoomProfiles(harness.create, hydration.profiles, hydration.activeProfileId, {
      read: harness.read,
      recordGroups: hydration.legacyRecords,
    }),
    /tercihleri Room'dan doğrulanamadı/,
  );
});

test('Grup kurtarma 9: Room grup okuma hatası boş veri kabul edilmez (fail-closed)', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A' });
  const { read } = readStub({
    'profiles:global': [{ key: 'profiles', payload: [roomA] }],
    'activeProfile:global': [{ key: 'activeProfile', payload: 'PROFILE-A' }],
    'savedItems:PROFILE-A': new Error('room read failed'),
    'preferences:PROFILE-A': [],
    'favoriteActors:PROFILE-A': [],
    'tombstones:PROFILE-A': [],
  });
  const legacy = [fakeProfile({ id: 'PROFILE-A', favoriteActors: [{ id: 5 }] })];
  const before = JSON.stringify(legacy);
  await assert.rejects(
    loadRoomProfileHydration(
      read,
      (profileId) => readRoomProfileView(read, profileId),
      legacySourceStub(legacy, 'PROFILE-A'),
    ),
    /room read failed/,
  );
  assert.equal(JSON.stringify(legacy), before, 'eski kaynak değişmemeli');
});

test('Grup kurtarma 10: ikinci açılış duplicate veya tekrar import oluşturmaz', async () => {
  const roomItems = [{ id: 1, title: 'Room öğesi' }];
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: roomItems });
  const harness = roomHarness({
    profiles: [roomA],
    views: { 'PROFILE-A': { ...emptyView(), items: roomItems } },
  });
  const legacy = [
    fakeProfile({
      id: 'PROFILE-A',
      items: [{ id: 99 }],
      favoriteActors: [{ id: 5 }],
    }),
  ];
  const legacyBefore = JSON.stringify(legacy);
  const first = await recoverAndRegister(harness, legacy, 'PROFILE-A');
  assert.equal(first.status, 'needs-registration');
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors']);
  assert.equal(harness.calls.length, 1);
  assert.equal(JSON.stringify(legacy), legacyBefore, 'eski kaynak değişmemeli');

  const second = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub(legacy, 'PROFILE-A'),
  );
  assert.equal(second.status, 'loaded');
  assert.equal(second.legacyProfileIds, undefined);
  assert.equal(second.legacyRecords, undefined);
  assert.equal(harness.calls.length, 1, 'ikinci açılışta yazım olmamalı');
  assert.deepEqual(profileIds(second.profiles), ['PROFILE-A']);
  assert.equal(harness.table['profiles:global'][0].payload.length, 1);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
});
