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
