import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const REPO_ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');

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
  hydrateRoomProfilesForStartup,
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
  // Mevcut profil satırı native tarafa gönderilmez; yalnızca yeni satır gider.
  assert.deepEqual(calls[0].profiles, [second]);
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
function emptyGroupPayload(payload) {
  if (Array.isArray(payload)) return payload.length === 0;
  if (payload === null || typeof payload !== 'object') return false;
  return Object.keys(payload).length === 0 || !payload.mood &&
    !(payload.disliked?.length) && !(payload.hidden?.length) &&
    !(payload.providers?.length) && !payload.reminders && !(payload.notified?.length);
}

/** Native insert-only davranışı: hedef satırlar eklenir, mevcut satırlar korunur. */
function insertTargetProfileRows(table, targetProfiles) {
  const current = table['profiles:global']?.[0]?.payload ?? [];
  const ids = new Set(current.map((profile) => profile.id));
  const next = [...current];
  for (const profile of targetProfiles) {
    if (ids.has(profile.id)) throw new Error('PROFILE_ALREADY_EXISTS');
    ids.add(profile.id);
    next.push(profile);
  }
  table['profiles:global'] = [{ key: 'profiles', payload: next }];
  return next;
}

function registerRoomStub({ dropItems = false } = {}) {
  const table = {};
  const calls = [];
  const create = async (input) => {
    calls.push(input);
    insertTargetProfileRows(table, input.profiles);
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
  room.table['profiles:global'] = [{ key: 'profiles', payload: [defaultProfile] }];
  room.table['activeProfile:global'] = [{ key: 'activeProfile', payload: 'PROFILE-DEFAULT' }];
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
  // Mevcut profil satırı native tarafa gönderilmez; yalnızca eksik/onarılan satır gider.
  assert.deepEqual(room.calls[0].profiles, [legacy]);
  assert.equal(room.table['profiles:global'][0].payload.length, 2);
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

/** Room'da grup satırını tamamen kaldırır: gerçekten eksik migration kaydı. */
function removeRoomGroups(harness, profileId, groups) {
  for (const group of groups) delete harness.table[`${group}:${profileId}`];
}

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
    insertTargetProfileRows(table, input.profiles);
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
  // Kabuk yalnızca profil satırıdır; grup satırları hiç yoktur (eksik migration).
  removeRoomGroups(harness, 'PROFILE-B', ['savedItems', 'preferences', 'favoriteActors', 'tombstones']);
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
  removeRoomGroups(harness, 'PROFILE-DEFAULT', ['savedItems', 'preferences', 'favoriteActors', 'tombstones']);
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
  // Var olan varsayılan satır yeniden yazılmaz; yalnızca grup kaydı doldurulur.
  assert.equal(harness.calls[0].profiles.length, 0);
  assert.equal(harness.table['profiles:global'][0].payload.length, 1);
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
  assert.equal(harness.calls[0].profiles.some((profile) => profile.id === 'PROFILE-A'), false);
  assert.deepEqual(
    harness.table['profiles:global'][0].payload.find((profile) => profile.id === 'PROFILE-A'),
    roomA,
  );
});

test('Kurtarma 8: kurtarma sonrası ikinci açılış yeniden import etmez', async () => {
  const shell = fakeProfile({ id: 'PROFILE-A', name: 'Profilim' });
  const legacyA = fakeProfile({ id: 'PROFILE-A', items: [{ id: 1 }] });
  const legacyB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const harness = roomHarness({ profiles: [shell] });
  removeRoomGroups(harness, 'PROFILE-A', ['savedItems', 'preferences', 'favoriteActors', 'tombstones']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['tombstones']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['preferences']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['savedItems']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors', 'tombstones']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors', 'tombstones']);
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
  // Mevcut profil satırı native tarafa gönderilmez; Room domain alanları korunur.
  assert.deepEqual(harness.calls[0].profiles, []);
  const recoveredProfile = harness.table['profiles:global'][0].payload.find((profile) => profile.id === 'PROFILE-A');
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
  removeRoomGroups(harness, 'PROFILE-A', ['preferences']);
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
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors']);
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

// ----------------------- bağımsız denetim: eksik Room profil satırı onarımı
// Bir profilin gerçek Room satırı eksik olsa bile diğer profillerin kayıtları
// yazılmaz; eksik profilin mevcut Stage 3 grupları korunur ve yalnızca
// gerçekten kurtarılması gereken gruplar yazılır.

const AUDIT_GROUPS = ['savedItems', 'preferences', 'favoriteActors', 'tombstones'];

const groupPayloads = (table, profileId) =>
  Object.fromEntries(
    AUDIT_GROUPS.map((group) => [
      group,
      table[`${group}:${profileId}`]?.map((row) => row.payload) ?? null,
    ]),
  );

/**
 * Gerçek Room davranışını taklit eder: Room profil tablosu eksik satırı
 * içermez; eksik profil ancak eski sürüm kaynağından gelir. Profil satırı
 * eksik olan profilin yalnızca verilen grupları okunabilir; diğer grup
 * okumaları PROFILE_NOT_FOUND döner. Hedef satırlar INSERT edilir, mevcut
 * satırlar hiçbir zaman upsert edilmez; `profiles` aynası gerçek Room
 * satırlarından yeniden kurulur.
 */
function auditHarness({
  profiles,
  views = {},
  activeProfileId = profiles[0]?.id ?? '',
  missingRowIds = [],
  missingRowGroups = {},
  roomProfileOverrides = {},
  tamperOnCreate = {},
  tamperProfileDomainOnCreate = {},
}) {
  const roomProfiles = profiles
    .filter((profile) => !missingRowIds.includes(profile.id))
    .map((profile) => ({ ...profile, ...(roomProfileOverrides[profile.id] ?? {}) }));
  const profileRows = new Set(roomProfiles.map((profile) => profile.id));
  const table = {
    'profiles:global': [{ key: 'profiles', payload: roomProfiles }],
    'activeProfile:global': [{ key: 'activeProfile', payload: activeProfileId }],
  };
  for (const profile of profiles) {
    const missing = missingRowIds.includes(profile.id);
    const seeded = missing
      ? new Set(missingRowGroups[profile.id] ?? [])
      : new Set(AUDIT_GROUPS);
    const roomProfile = roomProfiles.find((candidate) => candidate.id === profile.id);
    const defaultView = roomProfile
      ? {
          items: Array.isArray(roomProfile.items) ? roomProfile.items : [],
          preferences: roomProfile.preferences ?? emptyView().preferences,
          favoriteActors: Array.isArray(roomProfile.favoriteActors) ? roomProfile.favoriteActors : [],
          deletedKeys: roomProfile.deleted_keys ?? {},
        }
      : emptyView();
    const view = views[profile.id] ?? defaultView;
    if (seeded.has('savedItems')) {
      table[`savedItems:${profile.id}`] = [{ key: 'savedItems', payload: view.items }];
    }
    if (seeded.has('preferences')) {
      table[`preferences:${profile.id}`] = [{ key: 'preferences', payload: view.preferences }];
    }
    if (seeded.has('favoriteActors')) {
      table[`favoriteActors:${profile.id}`] = [{ key: 'favoriteActors', payload: view.favoriteActors }];
    }
    if (seeded.has('tombstones')) {
      table[`tombstones:${profile.id}`] = [{ key: 'tombstones', payload: view.deletedKeys }];
    }
  }
  const legacySource = legacySourceStub(profiles.map((profile) => ({ ...profile })), activeProfileId);
  const calls = [];
  const create = async (input) => {
    calls.push(input);
    const roomList = table['profiles:global'][0].payload;
    for (const target of input.profiles) {
      if (profileRows.has(target.id)) throw new Error('PROFILE_ALREADY_EXISTS');
      profileRows.add(target.id);
      roomList.push({ ...target });
    }
    for (const record of input.records) {
      const existing = table[`${record.group}:${record.scopeId}`];
      if (existing && existing.some((row) => row.key === record.key && !emptyGroupPayload(row.payload))) {
        throw new Error('STAGE3_RECORD_EXISTS');
      }
      table[`${record.group}:${record.scopeId}`] = [{ key: record.key, payload: record.payload }];
    }
    table['activeProfile:global'] = [{ key: 'activeProfile', payload: input.activeProfileId }];
    for (const [profileId, mutations] of Object.entries(tamperOnCreate)) {
      for (const [group, payload] of Object.entries(mutations)) {
        table[`${group}:${profileId}`] = [{ key: group, payload }];
      }
    }
    for (const [profileId, mutations] of Object.entries(tamperProfileDomainOnCreate)) {
      const index = roomList.findIndex((profile) => profile.id === profileId);
      if (index >= 0) roomList[index] = { ...roomList[index], ...mutations };
    }
    return { activeProfileId: input.activeProfileId };
  };
  const read = async (group, scopeId) => {
    const row = table[`${group}:${scopeId}`];
    if (group !== 'profiles' && group !== 'activeProfile' && !profileRows.has(scopeId)) {
      if (row) return row;
      const error = new Error('İstenen profil bulunamadı.');
      error.code = 'PROFILE_NOT_FOUND';
      throw error;
    }
    return row ?? [];
  };
  return { table, calls, create, read, legacySource };
}

const runAuditStartup = (harness, extra = {}) =>
  hydrateRoomProfilesForStartup({
    read: harness.read,
    create: harness.create,
    legacySource: harness.legacySource,
    ...extra,
  });

test('Denetim 1: yalnızca Room satırı eksik profil onarılır, diğer profilin kayıtlarına yazılmaz', async () => {
  const fullViewA = {
    items: [{ id: 1, title: 'A korunan' }],
    preferences: meaningfulPrefs('room'),
    favoriteActors: [{ id: 11 }],
    deletedKeys: { 'movie:1': '2026-01-02' },
  };
  const mirrorA = fakeProfile({
    id: 'PROFILE-A',
    name: 'A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 99 }],
    deleted_keys: { 'movie:99': '2026-01-01' },
  });
  const mirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    items: [{ id: 2 }],
    preferences: meaningfulPrefs('mirror'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:2': '2026-02-02' },
  });
  const harness = auditHarness({
    profiles: [mirrorA, mirrorB],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': fullViewA },
    missingRowIds: ['PROFILE-B'],
  });
  const beforeA = groupPayloads(harness.table, 'PROFILE-A');
  const result = await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(
    [...new Set(harness.calls[0].records.map((record) => record.scopeId))],
    ['PROFILE-B'],
  );
  assert.deepEqual(groupsOf(harness.calls[0].records), AUDIT_GROUPS.slice().sort());
  assert.deepEqual(harness.calls[0].profiles.map((profile) => profile.id), ['PROFILE-B']);
  assert.deepEqual(groupPayloads(harness.table, 'PROFILE-A'), beforeA);
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, mirrorB.items);
  assert.deepEqual(harness.table['preferences:PROFILE-B'][0].payload, mirrorB.preferences);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-B'][0].payload, mirrorB.favoriteActors);
  assert.deepEqual(harness.table['tombstones:PROFILE-B'][0].payload, mirrorB.deleted_keys);
  assertUniqueIds(harness.table['profiles:global'][0].payload);
  assert.deepEqual(profileIds(result.profiles), ['PROFILE-A', 'PROFILE-B']);
  assert.equal(result.activeProfileId, 'PROFILE-A');
});

test('Denetim 2: eksik profilin dolu grupları korunur, yalnızca boş gruplar yazılır', async () => {
  const existingItems = [{ id: 10, title: 'Room B öğesi' }];
  const existingPrefs = meaningfulPrefs('room');
  const mirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    items: [{ id: 99, title: 'Eski ayna' }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const harness = auditHarness({
    profiles: [mirrorB],
    activeProfileId: 'PROFILE-B',
    views: {
      'PROFILE-B': { ...emptyView(), items: existingItems, preferences: existingPrefs },
    },
    missingRowIds: ['PROFILE-B'],
    missingRowGroups: { 'PROFILE-B': ['savedItems', 'preferences'] },
  });
  const beforeItems = JSON.stringify(harness.table['savedItems:PROFILE-B'][0].payload);
  const beforePrefs = JSON.stringify(harness.table['preferences:PROFILE-B'][0].payload);
  const result = await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors', 'tombstones']);
  assert.deepEqual(
    [...new Set(harness.calls[0].records.map((record) => record.scopeId))],
    ['PROFILE-B'],
  );
  assert.equal(JSON.stringify(harness.table['savedItems:PROFILE-B'][0].payload), beforeItems);
  assert.equal(JSON.stringify(harness.table['preferences:PROFILE-B'][0].payload), beforePrefs);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-B'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['tombstones:PROFILE-B'][0].payload, { 'movie:3': '2026-02-01' });
  assert.equal(result.activeProfileId, 'PROFILE-B');
  assert.deepEqual(profileIds(result.profiles), ['PROFILE-B']);
});

test('Denetim 3: korunan diğer profillerin dört grubu birebir aynı kalır', async () => {
  const fullView = (label) => ({
    items: [{ id: label, title: `Korunan ${label}` }],
    preferences: meaningfulPrefs(`room-${label}`),
    favoriteActors: [{ id: label + 100 }],
    deletedKeys: { [`movie:${label}`]: '2026-03-03' },
  });
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1 }] });
  const roomC = fakeProfile({ id: 'PROFILE-C', name: 'C', items: [{ id: 3 }] });
  const mirrorB = fakeProfile({ id: 'PROFILE-B', name: 'B', items: [{ id: 2 }] });
  const harness = auditHarness({
    profiles: [roomA, mirrorB, roomC],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': fullView(1), 'PROFILE-C': fullView(3) },
    missingRowIds: ['PROFILE-B'],
  });
  const beforeA = JSON.stringify(groupPayloads(harness.table, 'PROFILE-A'));
  const beforeC = JSON.stringify(groupPayloads(harness.table, 'PROFILE-C'));
  await runAuditStartup(harness);
  assert.deepEqual(
    [...new Set(harness.calls[0].records.map((record) => record.scopeId))],
    ['PROFILE-B'],
  );
  assert.equal(JSON.stringify(groupPayloads(harness.table, 'PROFILE-A')), beforeA);
  assert.equal(JSON.stringify(groupPayloads(harness.table, 'PROFILE-C')), beforeC);
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, [{ id: 2 }]);
});

test('Denetim 4: PROFILE_NOT_FOUND dışındaki okuma hatası yazım başlatmaz', async () => {
  const mirrorB = fakeProfile({ id: 'PROFILE-B', items: [{ id: 2 }] });
  const harness = auditHarness({
    profiles: [mirrorB],
    activeProfileId: 'PROFILE-B',
    views: { 'PROFILE-B': { ...emptyView(), preferences: meaningfulPrefs('room') } },
    missingRowIds: ['PROFILE-B'],
    missingRowGroups: { 'PROFILE-B': ['preferences'] },
  });
  const read = async (group, scopeId) => {
    if (scopeId === 'PROFILE-B' && group === 'savedItems') {
      throw new Error('disk okuma hatası');
    }
    return harness.read(group, scopeId);
  };
  const before = JSON.stringify(harness.table);
  await assert.rejects(
    hydrateRoomProfilesForStartup({ read, create: harness.create, legacySource: harness.legacySource }),
    /disk okuma hatası/,
  );
  assert.equal(harness.calls.length, 0, 'okuma hatasında yazım başlamamalı');
  assert.equal(JSON.stringify(harness.table), before);
});

test('Denetim 5: profil JSON aynası eski olsa bile mevcut Room kayıtları ezilmez', async () => {
  const roomItems = [{ id: 7, title: 'Room gerçek öğesi' }];
  const roomPrefs = meaningfulPrefs('room');
  const mirrorA = fakeProfile({
    id: 'PROFILE-A',
    name: 'A',
    items: [{ id: 77, title: 'Eski ayna öğesi' }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 77 }],
    deleted_keys: { 'movie:77': '2025-01-01' },
  });
  const mirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    items: [{ id: 88, title: 'Eski B aynası' }],
    preferences: meaningfulPrefs('eski-b'),
  });
  const harness = auditHarness({
    profiles: [mirrorA, mirrorB],
    activeProfileId: 'PROFILE-A',
    views: {
      'PROFILE-A': {
        ...emptyView(),
        items: roomItems,
        preferences: roomPrefs,
        favoriteActors: [{ id: 8 }],
        deletedKeys: { 'movie:8': '2026-05-05' },
      },
    },
    missingRowIds: ['PROFILE-B'],
  });
  const before = groupPayloads(harness.table, 'PROFILE-A');
  await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(groupPayloads(harness.table, 'PROFILE-A'), before);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, roomItems);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, roomPrefs);
  assert.deepEqual(harness.table['savedItems:PROFILE-B'][0].payload, mirrorB.items);
});

test('Denetim 6: A eksik ve B aktifken aktif profil B olarak kalır', async () => {
  const missingA = fakeProfile({
    id: 'PROFILE-A',
    name: 'A',
    items: [{ id: 2 }],
    preferences: meaningfulPrefs('a'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:2': '2026-02-02' },
  });
  const roomB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    createdAt: '2024-04-04T00:00:00.000Z',
    preferences: meaningfulPrefs('room-b'),
    items: [{ id: 1 }],
  });
  const activeHarness = auditHarness({
    profiles: [missingA, roomB],
    activeProfileId: 'PROFILE-B',
    missingRowIds: ['PROFILE-A'],
  });
  const beforeB = structuredClone(activeHarness.table['profiles:global'][0].payload[0]);
  const beforeBGroups = groupPayloads(activeHarness.table, 'PROFILE-B');
  const activeResult = await runAuditStartup(activeHarness);
  assert.equal(activeResult.activeProfileId, 'PROFILE-B');
  assert.equal(activeHarness.table['activeProfile:global'][0].payload, 'PROFILE-B');
  assert.equal(activeHarness.table['savedItems:PROFILE-A'][0].payload[0].id, 2);
  assert.deepEqual(activeHarness.table['profiles:global'][0].payload[0], beforeB);
  assert.deepEqual(groupPayloads(activeHarness.table, 'PROFILE-B'), beforeBGroups);
  assert.deepEqual(activeHarness.calls[0].profiles.map((profile) => profile.id), ['PROFILE-A']);
  assertUniqueIds(activeHarness.table['profiles:global'][0].payload);

  // Eksik profil aktif değil; mevcut aktif A korunur.
  const mirrorPassive = fakeProfile({ id: 'PROFILE-B', name: 'B', items: [{ id: 2 }] });
  const passiveHarness = auditHarness({
    profiles: [fakeProfile({ id: 'PROFILE-A', name: 'A' }), mirrorPassive],
    activeProfileId: 'PROFILE-A',
    missingRowIds: ['PROFILE-B'],
  });
  passiveHarness.table['savedItems:PROFILE-A'] = [{ key: 'savedItems', payload: [{ id: 1 }] }];
  const passiveResult = await runAuditStartup(passiveHarness);
  assert.equal(passiveResult.activeProfileId, 'PROFILE-A');
  assert.equal(passiveHarness.table['activeProfile:global'][0].payload, 'PROFILE-A');
  assert.equal(passiveHarness.table['savedItems:PROFILE-B'][0].payload[0].id, 2);
  assert.deepEqual(passiveHarness.table['savedItems:PROFILE-A'][0].payload, [{ id: 1 }]);
  assertUniqueIds(passiveHarness.table['profiles:global'][0].payload);
});

test('Denetim 7: eksik satır senaryosu ikinci açılışta tekrarlanmaz', async () => {
  const mirrorA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1 }] });
  const mirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    items: [{ id: 2 }],
    preferences: meaningfulPrefs('b'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:2': '2026-02-02' },
  });
  const harness = auditHarness({
    profiles: [mirrorA, mirrorB],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 1 }] } },
    missingRowIds: ['PROFILE-B'],
  });
  const beforeA = groupPayloads(harness.table, 'PROFILE-A');
  const first = await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(profileIds(first.profiles), ['PROFILE-A', 'PROFILE-B']);
  assert.deepEqual(groupPayloads(harness.table, 'PROFILE-A'), beforeA);
  const afterFirst = JSON.stringify(harness.table);

  const second = await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1, 'ikinci açılışta yazım olmamalı');
  assert.deepEqual(profileIds(second.profiles), ['PROFILE-A', 'PROFILE-B']);
  assertUniqueIds(second.profiles);
  assert.equal(JSON.stringify(harness.table), afterFirst);
  assert.equal(harness.table['profiles:global'][0].payload.length, 2);
});

test('Denetim 8: readback uyuşmazlığı başarı dönmez (yazılan ve korunan gruplar)', async () => {
  const mirrorB = fakeProfile({ id: 'PROFILE-B', name: 'B', items: [{ id: 2 }] });
  const writtenMismatch = auditHarness({
    profiles: [fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1 }] }), mirrorB],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 1 }] } },
    missingRowIds: ['PROFILE-B'],
    tamperOnCreate: { 'PROFILE-B': { savedItems: [] } },
  });
  await assert.rejects(
    runAuditStartup(writtenMismatch),
    /kayıtları Room'dan doğrulanamadı/,
  );

  const protectedMismatch = auditHarness({
    profiles: [fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1 }] }), mirrorB],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 1 }] } },
    missingRowIds: ['PROFILE-B'],
    tamperOnCreate: { 'PROFILE-A': { savedItems: [] } },
  });
  await assert.rejects(
    runAuditStartup(protectedMismatch),
    /Korunan profil kayıtları değişti/,
  );
});

test('Denetim 10: A eksik, B Room alanları eski JSON aynasından farklıysa B Room değerleri korunur', async () => {
  const staleMirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'Eski Ayna B',
    createdAt: '2020-01-01T00:00:00.000Z',
    preferences: meaningfulPrefs('eski-ayna'),
    isDemo: true,
  });
  const missingA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 2 }] });
  const roomBPreferences = meaningfulPrefs('room-gercek');
  const harness = auditHarness({
    profiles: [missingA, staleMirrorB],
    activeProfileId: 'PROFILE-B',
    missingRowIds: ['PROFILE-A'],
    roomProfileOverrides: {
      'PROFILE-B': {
        name: 'Room B',
        createdAt: '2024-06-06T00:00:00.000Z',
        preferences: roomBPreferences,
        isDemo: false,
        sourceSchemaVersion: 3,
      },
    },
  });
  const beforeB = structuredClone(harness.table['profiles:global'][0].payload[0]);
  const beforeBGroups = structuredClone(groupPayloads(harness.table, 'PROFILE-B'));
  await runAuditStartup(harness);
  assert.deepEqual(harness.calls[0].profiles.map((profile) => profile.id), ['PROFILE-A']);
  const storedB = harness.table['profiles:global'][0].payload.find((profile) => profile.id === 'PROFILE-B');
  assert.deepEqual(storedB, beforeB);
  assert.equal(storedB.name, 'Room B');
  assert.equal(storedB.createdAt, '2024-06-06T00:00:00.000Z');
  assert.deepEqual(storedB.preferences, roomBPreferences);
  assert.equal(storedB.isDemo, false);
  assert.deepEqual(groupPayloads(harness.table, 'PROFILE-B'), beforeBGroups);
  assertUniqueIds(harness.table['profiles:global'][0].payload);
});

test('Denetim 11: hedef olmayan profilin name, createdAt, preferencesJson ve isDemo alanları değişmez', async () => {
  const roomB = fakeProfile({
    id: 'PROFILE-B',
    name: 'Korunan Ad',
    createdAt: '2023-07-07T00:00:00.000Z',
    preferences: meaningfulPrefs('korunan'),
    isDemo: true,
  });
  const missingA = fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 2 }] });
  const harness = auditHarness({
    profiles: [missingA, roomB],
    activeProfileId: 'PROFILE-B',
    missingRowIds: ['PROFILE-A'],
  });
  const beforeB = structuredClone(harness.table['profiles:global'][0].payload[0]);
  await runAuditStartup(harness);
  const afterB = harness.table['profiles:global'][0].payload.find((profile) => profile.id === 'PROFILE-B');
  assert.deepEqual(afterB, beforeB);
  assert.deepEqual(harness.calls[0].profiles.map((profile) => profile.id), ['PROFILE-A']);
  assert.equal(harness.table['profiles:global'][0].payload.length, 2);
});

test('Denetim 12: readback sırasında hedef olmayan profilin domain alanı değişirse başarı dönmez', async () => {
  const mirrorB = fakeProfile({ id: 'PROFILE-B', name: 'B', items: [{ id: 2 }] });
  const harness = auditHarness({
    profiles: [fakeProfile({ id: 'PROFILE-A', name: 'A', items: [{ id: 1 }] }), mirrorB],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': { ...emptyView(), items: [{ id: 1 }] } },
    missingRowIds: ['PROFILE-B'],
    tamperProfileDomainOnCreate: { 'PROFILE-A': { name: 'Bozulmuş Ad' } },
  });
  await assert.rejects(
    runAuditStartup(harness),
    /Korunan profil alanları değişti/,
  );
});

test('Denetim 13: native köprü ve DAO hedef satırları INSERT eder, tüm profilleri upsert etmez', () => {
  const dao = fs.readFileSync(
    path.join(REPO_ROOT, 'android/app/src/main/java/app/cinethos/mobile/data/local/dao/CinethosDao.kt'),
    'utf8',
  );
  const plugin = fs.readFileSync(
    path.join(REPO_ROOT, 'android/app/src/main/java/app/cinethos/mobile/bridge/CinethosNativePlugin.kt'),
    'utf8',
  );
  const registerBlock = dao.slice(
    dao.indexOf('suspend fun registerProfilesWithRecords'),
    dao.indexOf('private const val PROFILE_REGISTRATION_OPERATION'),
  );
  assert.match(registerBlock, /insertProfile\(profile\)/);
  assert.doesNotMatch(registerBlock, /upsertProfiles\(/);
  assert.match(registerBlock, /PROFILE_ALREADY_EXISTS/);
  assert.match(plugin, /dao\.registerProfilesWithRecords\(/);
  assert.doesNotMatch(plugin, /dao\.createProfilesWithRecords\(/);
  assert.match(
    fs.readFileSync(path.join(REPO_ROOT, 'android/app/src/test/java/app/cinethos/mobile/bridge/Stage3ProfilePersistenceTest.kt'), 'utf8'),
    /repairingMissingProfileRowPreservesOtherProfileDomainFieldsActiveProfileAndGroups/,
  );
});

test('Denetim 14: platfom davranışı — profil satırı yokken dolu gruplar korunur ve yalnızca eksik satırlar eklenir', async () => {
  const mirrorA = fakeProfile({
    id: 'PROFILE-A',
    name: 'A',
    items: [{ id: 1 }],
    preferences: meaningfulPrefs('mirror-a'),
    favoriteActors: [{ id: 3 }],
    deleted_keys: { 'movie:1': '2026-01-01' },
  });
  const mirrorB = fakeProfile({
    id: 'PROFILE-B',
    name: 'B',
    items: [{ id: 2 }],
    preferences: meaningfulPrefs('mirror-b'),
    favoriteActors: [{ id: 4 }],
    deleted_keys: { 'movie:2': '2026-02-02' },
  });
  const groups = {};
  for (const profile of [mirrorA, mirrorB]) {
    groups[`savedItems:${profile.id}`] = [{ key: 'savedItems', payload: profile.items }];
    groups[`preferences:${profile.id}`] = [{ key: 'preferences', payload: profile.preferences }];
    groups[`favoriteActors:${profile.id}`] = [{ key: 'favoriteActors', payload: profile.favoriteActors }];
    groups[`tombstones:${profile.id}`] = [{ key: 'tombstones', payload: profile.deleted_keys }];
  }
  const realProfiles = [];
  const calls = [];
  // Native köprü davranışı: satır eksikken normal okuma PROFILE_NOT_FOUND döner;
  // mevcut gruplar yalnızca includeMissingProfile isteğiyle okunur.
  const read = async (group, scopeId, options = {}) => {
    if (group === 'profiles' && scopeId === 'global') {
      return [{ key: 'profiles', payload: realProfiles.length > 0 ? realProfiles : [mirrorA, mirrorB] }];
    }
    if (group === 'activeProfile' && scopeId === 'global') {
      return [{ key: 'activeProfile', payload: 'PROFILE-B' }];
    }
    const hasRow = realProfiles.some((profile) => profile.id === scopeId);
    if (!hasRow && !options?.includeMissingProfile) {
      const error = new Error('İstenen profil bulunamadı.');
      error.code = 'PROFILE_NOT_FOUND';
      throw error;
    }
    return groups[`${group}:${scopeId}`] ?? [];
  };
  const create = async (input) => {
    calls.push(input);
    for (const target of input.profiles) {
      if (realProfiles.some((profile) => profile.id === target.id)) throw new Error('PROFILE_ALREADY_EXISTS');
      realProfiles.push({ ...target });
    }
    for (const record of input.records) {
      const key = `${record.group}:${record.scopeId}`;
      if (groups[key]?.some((row) => row.key === record.key && !emptyGroupPayload(row.payload))) {
        throw new Error('STAGE3_RECORD_EXISTS');
      }
      groups[key] = [{ key: record.key, payload: record.payload }];
    }
    return { activeProfileId: input.activeProfileId };
  };
  const beforeGroups = structuredClone(groups);
  const result = await hydrateRoomProfilesForStartup({
    read,
    create,
    legacySource: { hasData: () => false, load: () => [], activeProfileId: () => '' },
  });
  assert.equal(calls.length, 1);
  assert.deepEqual(calls[0].profiles.map((profile) => profile.id).sort(), ['PROFILE-A', 'PROFILE-B']);
  assert.equal(calls[0].records.length, 0, 'dolu gruplar yeniden yazılmamalı');
  assert.deepEqual(groups, beforeGroups, 'mevcut dolu grup kayıtları değişmemeli');
  assert.equal(result.activeProfileId, 'PROFILE-B');
  assert.deepEqual(profileIds(result.profiles), ['PROFILE-A', 'PROFILE-B']);
  assertUniqueIds(result.profiles);
});

test('Denetim 15: profil güncellemesi yalnızca etkin profil satırını ve gruplarını yazar', async () => {
  const active = fakeProfile({
    id: 'PROFILE-A',
    name: 'Yeni Ad',
    preferences: meaningfulPrefs('guncel'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:1': '2026-01-01' },
    isDemo: true,
  });
  const writes = [];
  const failures = await persistProfileSnapshots([active], {
    isAndroid: true,
    storage: null,
    roomWrite: async (group, scopeId, records) => {
      writes.push([group, scopeId, records]);
    },
    writeUserLists: async () => {},
  });
  assert.deepEqual(failures, []);
  assert.deepEqual([...new Set(writes.map(([, scopeId]) => scopeId))].sort(), ['PROFILE-A', 'global']);
  assert.equal(writes[0][0], 'profiles');
  assert.deepEqual(writes[0][2][0].payload, [active]);
  const payloadOf = (group) => writes.find(([candidate]) => candidate === group)[2][0].payload;
  assert.deepEqual(payloadOf('preferences'), active.preferences);
  assert.deepEqual(payloadOf('favoriteActors'), active.favoriteActors);
  assert.deepEqual(payloadOf('tombstones'), active.deleted_keys);
  assert.deepEqual(payloadOf('savedItems'), []);
});

test('Denetim 16: App.tsx etkin profil değişikliklerini Room\'a tek profille yazar', () => {
  const source = fs.readFileSync(path.join(REPO_ROOT, 'src/App.tsx'), 'utf8');
  assert.match(source, /persistProfilesBestEffort\(\[snapshot\]\)/);
  assert.match(source, /Profil değişiklikleri Room\\'a kaydedilemedi/);
  assert.match(source, /roomProfileSyncSignatureRef/);
});

test('Denetim 17: mevcut Room satırında boş tercih/tombstone grubu eski JSON aynasından doldurulmaz', async () => {
  const mirrorA = fakeProfile({
    id: 'PROFILE-A',
    name: 'A',
    items: [{ id: 1 }],
    preferences: meaningfulPrefs('eski-ayna'),
    favoriteActors: [{ id: 2 }],
    deleted_keys: { 'movie:1': '2025-01-01' },
  });
  const empty = emptyView();
  const harness = auditHarness({
    profiles: [mirrorA],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': empty },
  });
  // Eski WebView kaynağı yok: yalnızca gerçek Room grup kayıtları geçerli.
  const result = await runAuditStartup(harness, { legacySource: null });
  assert.equal(harness.calls.length, 0, 'mevcut satır için yazım yapılmamalı');
  assert.deepEqual(result.profiles[0].preferences, empty.preferences);
  assert.deepEqual(result.profiles[0].items, []);
  assert.deepEqual(result.profiles[0].favoriteActors, []);
  assert.equal(result.profiles[0].deleted_keys, undefined);
});

test('P0 1: mevcut satırda boş savedItems, dolu legacy watchlist ile korunur', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  const legacy = fakeProfile({ id: 'PROFILE-A', items: [{ id: 99, title: 'Eski kayıt' }] });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0, 'boş kayıt mevcut olduğu için yazım yapılmamalı');
  assert.deepEqual(hydration.profiles[0].items, []);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, []);
});

test('P0 2: mevcut satırda boş preferences, dolu legacy tercihleri ile korunur', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  const legacy = fakeProfile({ id: 'PROFILE-A', preferences: meaningfulPrefs('eski') });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0);
  assert.deepEqual(hydration.profiles[0].preferences, emptyView().preferences);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, emptyView().preferences);
});

test('P0 3: mevcut satırda boş favoriteActors, dolu legacy favorileri ile korunur', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  const legacy = fakeProfile({ id: 'PROFILE-A', favoriteActors: [{ id: 77, name: 'Eski Oyuncu' }] });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0);
  assert.deepEqual(hydration.profiles[0].favoriteActors, []);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, []);
});

test('P0 4: mevcut satırda boş tombstones, dolu legacy tombstone ile korunur', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  const legacy = fakeProfile({ id: 'PROFILE-A', deleted_keys: { 'movie:77': '2025-01-01' } });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0);
  assert.equal(hydration.profiles[0].deleted_keys, undefined);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, {});
});

test('P0 5: yalnızca tamamen eksik grup legacy kaynaktan kurtarılır', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors']);
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const hydration = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(hydration.status, 'needs-registration');
  assert.deepEqual(groupsOf(hydration.legacyRecords), ['favoriteActors']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors']);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, []);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, emptyView().preferences);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, {});
});

test('P0 6: dört grup da mevcut ve boşken hiçbir legacy veri geri gelmez', async () => {
  const roomA = fakeProfile({ id: 'PROFILE-A', name: 'Room A' });
  const harness = roomHarness({ profiles: [roomA] });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-02-01' },
  });
  const beforeProfiles = JSON.stringify(harness.table['profiles:global'][0].payload);
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0);
  assert.deepEqual(hydration.profiles[0].items, []);
  assert.deepEqual(hydration.profiles[0].preferences, emptyView().preferences);
  assert.deepEqual(hydration.profiles[0].favoriteActors, []);
  assert.equal(hydration.profiles[0].deleted_keys, undefined);
  assert.equal(JSON.stringify(harness.table['profiles:global'][0].payload), beforeProfiles);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, []);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, emptyView().preferences);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, []);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, {});
});

test('P0 7: migration sonrası watchlist temizlenince yeniden açılışta eski kayıtlar dönmez', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  removeRoomGroups(harness, 'PROFILE-A', ['savedItems', 'preferences', 'favoriteActors', 'tombstones']);
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99, title: 'Eski kayıt' }],
    favoriteActors: [{ id: 5 }],
  });
  const first = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(first.status, 'needs-registration');
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, [{ id: 99, title: 'Eski kayıt' }]);
  assert.equal(harness.calls.length, 1);

  // Kullanıcı tüm watchlist'i temizler: Room'da boş kayıt yazılır.
  harness.table['savedItems:PROFILE-A'] = [{ key: 'savedItems', payload: [] }];
  const second = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(second.status, 'loaded');
  assert.equal(harness.calls.length, 1, 'temizleme sonrası legacy tekrar yazılmamalı');
  assert.deepEqual(second.profiles[0].items, []);
  assert.deepEqual(harness.table['savedItems:PROFILE-A'][0].payload, []);
});

test('P0 8: migration sonrası tercihler temizlenince yeniden açılışta eski tercihler dönmez', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  removeRoomGroups(harness, 'PROFILE-A', ['preferences']);
  const legacy = fakeProfile({ id: 'PROFILE-A', preferences: meaningfulPrefs('eski') });
  const first = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(first.status, 'needs-registration');
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, meaningfulPrefs('eski'));
  assert.equal(harness.calls.length, 1);

  harness.table['preferences:PROFILE-A'] = [{ key: 'preferences', payload: emptyView().preferences }];
  const second = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(second.status, 'loaded');
  assert.equal(harness.calls.length, 1, 'temizlenen tercihler legacy ile doldurulmamalı');
  assert.deepEqual(second.profiles[0].preferences, emptyView().preferences);
  assert.deepEqual(harness.table['preferences:PROFILE-A'][0].payload, emptyView().preferences);
});

test('P0 9: native backup overwrite ile boş grup sonrası legacy veri geri gelmez', async () => {
  // REPLACE_ALL importu profil satırıyla birlikte dört boş grup kaydı yazar.
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A', name: 'Yedek Profil' })] });
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-03-03' },
  });
  const hydration = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(hydration.status, 'loaded');
  assert.equal(harness.calls.length, 0);
  assert.deepEqual(hydration.profiles[0].items, []);
  assert.deepEqual(hydration.profiles[0].preferences, emptyView().preferences);
  assert.deepEqual(hydration.profiles[0].favoriteActors, []);
  assert.equal(hydration.profiles[0].deleted_keys, undefined);
});

test('P0 10: profil satırı eksikken mevcut Stage 3 grupları korunur, yalnız eksikler kurtarılır', async () => {
  const existingItems = [{ id: 10, title: 'Mevcut Room öğesi' }];
  const existingPrefs = meaningfulPrefs('room');
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    name: 'Eski A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-03-03' },
  });
  const harness = auditHarness({
    profiles: [legacy],
    activeProfileId: 'PROFILE-A',
    views: { 'PROFILE-A': { ...emptyView(), items: existingItems, preferences: existingPrefs } },
    missingRowIds: ['PROFILE-A'],
    missingRowGroups: { 'PROFILE-A': ['savedItems', 'preferences'] },
  });
  const beforeItems = JSON.stringify(harness.table['savedItems:PROFILE-A'][0].payload);
  const beforePrefs = JSON.stringify(harness.table['preferences:PROFILE-A'][0].payload);
  const result = await runAuditStartup(harness);
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(harness.calls[0].profiles.map((profile) => profile.id), ['PROFILE-A']);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors', 'tombstones']);
  assert.equal(JSON.stringify(harness.table['savedItems:PROFILE-A'][0].payload), beforeItems);
  assert.equal(JSON.stringify(harness.table['preferences:PROFILE-A'][0].payload), beforePrefs);
  assert.deepEqual(harness.table['favoriteActors:PROFILE-A'][0].payload, [{ id: 5 }]);
  assert.deepEqual(harness.table['tombstones:PROFILE-A'][0].payload, { 'movie:3': '2026-03-03' });
  assert.deepEqual(profileIds(result.profiles), ['PROFILE-A']);
});

test('P0 11: aynı migration iki kez çalışınca duplicate veya veri dirilmesi oluşmaz', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  removeRoomGroups(harness, 'PROFILE-A', ['savedItems', 'preferences', 'favoriteActors', 'tombstones']);
  const legacy = fakeProfile({
    id: 'PROFILE-A',
    items: [{ id: 99 }],
    preferences: meaningfulPrefs('eski'),
    favoriteActors: [{ id: 5 }],
    deleted_keys: { 'movie:3': '2026-03-03' },
  });
  const first = await recoverAndRegister(harness, [legacy], 'PROFILE-A');
  assert.equal(first.status, 'needs-registration');
  assert.equal(harness.calls.length, 1);
  assert.deepEqual(groupsOf(harness.calls[0].records), ['favoriteActors', 'preferences', 'savedItems', 'tombstones']);

  const second = await loadRoomProfileHydration(
    harness.read,
    harness.readView,
    legacySourceStub([legacy], 'PROFILE-A'),
  );
  assert.equal(second.status, 'loaded');
  assert.equal(second.legacyRecords, undefined);
  assert.equal(harness.calls.length, 1, 'ikinci migration yazım yapmamalı');
  assert.deepEqual(profileIds(second.profiles), ['PROFILE-A']);
  for (const group of ['savedItems', 'preferences', 'favoriteActors', 'tombstones']) {
    assert.equal(harness.table[`${group}:PROFILE-A`].length, 1, `${group} tekil kalmalı`);
  }
});

test('P0 12: legacy kaynak bozuksa fail-closed olur, yazım yapılmaz ve kaynak değişmez', async () => {
  const harness = roomHarness({ profiles: [fakeProfile({ id: 'PROFILE-A' })] });
  removeRoomGroups(harness, 'PROFILE-A', ['favoriteActors']);
  const before = JSON.stringify(harness.table);
  const legacy = fakeProfile({ id: 'PROFILE-A', favoriteActors: [{ id: 5 }] });
  const legacyBefore = JSON.stringify(legacy);
  const corruptSource = {
    hasData: () => true,
    load: () => {
      throw new Error('legacy verisi geçersiz JSON; kurtarma durduruldu.');
    },
    activeProfileId: () => 'PROFILE-A',
  };
  await assert.rejects(
    loadRoomProfileHydration(harness.read, harness.readView, corruptSource),
    /legacy verisi geçersiz JSON/,
  );
  assert.equal(harness.calls.length, 0);
  assert.equal(JSON.stringify(harness.table), before);
  assert.equal(JSON.stringify(legacy), legacyBefore);
});

test('Denetim 9: App.tsx açılışı seçicisiz tam kayıt çağırmadan startup akışını kullanır', () => {
  const source = fs.readFileSync(path.join(REPO_ROOT, 'src/App.tsx'), 'utf8');
  assert.match(source, /hydrateRoomProfilesForStartup\(/);
  assert.doesNotMatch(source, /\bregisterRoomProfiles\s*\(/);
  assert.doesNotMatch(source, /\bloadRoomProfileHydration\s*\(/);
});
