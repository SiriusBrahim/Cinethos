import test from 'node:test';
import assert from 'node:assert/strict';

import {
  CLOUD_ANON_KEY_ENV,
  CLOUD_URL_ENV,
  readCloudConfig,
} from '../src/cloud/cloud-config.ts';
import {
  CLOUD_DEVICE_KEY,
  CLOUD_STATE_KEY,
  clearCloudState,
  getOrCreateDeviceId,
  pruneBase,
  readCloudState,
  writeCloudState,
} from '../src/cloud/session-store.ts';
import { applyConflictChoice, runCloudRound } from '../src/cloud/sync-runner.ts';
import { deriveCloudStatus, describeCloudRound } from '../src/cloud/sync-status.ts';

const PREFS = {
  disliked: [],
  hidden: [],
  providers: [],
  mood: '',
  reminders: false,
  notified: [],
};

function profile(overrides = {}) {
  return {
    id: 'p1',
    name: 'Profilim',
    createdAt: '2026-01-01T00:00:00.000Z',
    preferences: { ...PREFS },
    items: [],
    favoriteActors: [],
    ...overrides,
  };
}

function item(id, overrides = {}) {
  return {
    id,
    media_type: 'movie',
    title: `Film ${id}`,
    status: 'watchlist',
    vote_average: 7,
    updatedAt: '2026-11-01T00:00:00.000Z',
    ...overrides,
  };
}

function record(overrides = {}) {
  return {
    id: 'p1:item:movie:1',
    profileId: 'p1',
    kind: 'item',
    key: 'movie:1',
    revision: 1,
    updatedAt: '2026-11-01T00:00:00.000Z',
    deletedAt: null,
    deviceId: 'device-remote',
    payload: item(1),
    ...overrides,
  };
}

function session(overrides = {}) {
  return {
    userId: 'user-1',
    email: 'user@example.com',
    accessToken: 'access-token',
    refreshToken: 'refresh-token',
    expiresAt: Date.now() + 3_600_000,
    ...overrides,
  };
}

function memoryStorage() {
  const map = new Map();
  return {
    map,
    getItem: (key) => (map.has(key) ? map.get(key) : null),
    setItem: (key, value) => map.set(key, String(value)),
    removeItem: (key) => map.delete(key),
  };
}

function fakeGateway({ remote = [], pushError = null, pullError = null } = {}) {
  const state = { pushed: [], pulled: 0 };
  return {
    state,
    async signUpWithPassword() {
      throw new Error('kullanılmamalı');
    },
    async signInWithPassword() {
      throw new Error('kullanılmamalı');
    },
    async refreshSession() {
      throw new Error('kullanılmamalı');
    },
    async signOut() {},
    async requestPasswordReset() {},
    async pullRecords() {
      if (pullError) throw pullError;
      state.pulled += 1;
      return remote;
    },
    async pushRecords(_session, records) {
      if (pushError) throw pushError;
      state.pushed.push(...records);
    },
    async deleteAccount() {},
  };
}

// --- Yapılandırma ---------------------------------------------------------

test('bulut yapılandırması: eksik değişkenler varsayılmaz, açıkça bildirilir', () => {
  const missingAll = readCloudConfig({});
  assert.equal(missingAll.ok, false);
  assert.deepEqual([...missingAll.missing].sort(), [CLOUD_ANON_KEY_ENV, CLOUD_URL_ENV].sort());
  assert.match(missingAll.hint, /VITE_CLOUD_URL/);

  const missingKey = readCloudConfig({ [CLOUD_URL_ENV]: 'https://proj.supabase.co' });
  assert.equal(missingKey.ok, false);
  assert.deepEqual([...missingKey.missing], [CLOUD_ANON_KEY_ENV]);
});

test('bulut yapılandırması: geçersiz ve güvensiz URL reddedilir', () => {
  const invalid = readCloudConfig({
    [CLOUD_URL_ENV]: 'supabase-degil',
    [CLOUD_ANON_KEY_ENV]: 'anon-key',
  });
  assert.equal(invalid.ok, false);
  assert.match(invalid.hint, /geçerli bir URL/);

  const insecure = readCloudConfig({
    [CLOUD_URL_ENV]: 'http://ornek.supabase.co',
    [CLOUD_ANON_KEY_ENV]: 'anon-key',
  });
  assert.equal(insecure.ok, false);
  assert.match(insecure.hint, /HTTPS/);
});

test('bulut yapılandırması: geçerli değerler origin olarak normalize edilir', () => {
  const result = readCloudConfig({
    [CLOUD_URL_ENV]: 'https://abc.supabase.co/yol?x=1',
    [CLOUD_ANON_KEY_ENV]: 'anon-key',
  });
  assert.equal(result.ok, true);
  assert.equal(result.config.url, 'https://abc.supabase.co');
  assert.equal(result.config.anonKey, 'anon-key');
});

// --- Oturum deposu --------------------------------------------------------

test('oturum deposu: durum gidiş-dönüşü ve oturum alanları korunur', () => {
  const storage = memoryStorage();
  const state = {
    session: session(),
    base: { 'p1:item:movie:1': record() },
    lastSyncAt: '2026-11-20T10:00:00.000Z',
    pendingSince: null,
  };
  assert.equal(writeCloudState(storage, state), true);
  const read = readCloudState(storage);
  assert.equal(read.session?.userId, 'user-1');
  assert.equal(read.lastSyncAt, '2026-11-20T10:00:00.000Z');
  assert.equal(read.base['p1:item:movie:1']?.revision, 1);
  assert.equal(read.pendingSince, null);
});

test('oturum deposu: bozuk JSON ve eksik oturum güvenli varsayılana düşer', () => {
  const storage = memoryStorage();
  storage.setItem(CLOUD_STATE_KEY, '{bozuk');
  const empty = readCloudState(storage);
  assert.equal(empty.session, null);
  assert.deepEqual(empty.base, {});

  storage.setItem(CLOUD_STATE_KEY, JSON.stringify({ session: { userId: 'x' }, base: {} }));
  assert.equal(readCloudState(storage).session, null, 'eksik alanlı oturum reddedilir');
});

test('oturum deposu: base sınırlandırılır ve çıkışta temizlenir', () => {
  const base = {};
  for (let index = 0; index < 10; index += 1) {
    const id = `p1:item:movie:${index}`;
    base[id] = record({ id, key: `movie:${index}`, updatedAt: `2026-11-0${index % 9 + 1}T00:00:00.000Z` });
  }
  const pruned = pruneBase(base, 3);
  assert.equal(Object.keys(pruned).length, 3);

  const storage = memoryStorage();
  writeCloudState(storage, { session: session(), base, lastSyncAt: null, pendingSince: null });
  clearCloudState(storage);
  assert.equal(readCloudState(storage).session, null);
  assert.equal(storage.map.has(CLOUD_STATE_KEY), false);
});

test('cihaz kimliği kalıcıdır ve biçimi güvenlidir', () => {
  const storage = memoryStorage();
  const first = getOrCreateDeviceId(storage, () => 0.5);
  const second = getOrCreateDeviceId(storage, () => 0.9);
  assert.equal(first, second);
  assert.match(first, /^[A-Za-z0-9_-]{6,64}$/);
  assert.equal(storage.getItem(CLOUD_DEVICE_KEY), first);
});

// --- Senkronizasyon turu --------------------------------------------------

test('ilk eşitleme: yerel kayıtlar buluta gönderilir ve base oluşur', async () => {
  const gateway = fakeGateway();
  const localProfiles = [profile({ items: [item(1), item(2)] })];

  const result = await runCloudRound({
    gateway,
    session: session(),
    profiles: localProfiles,
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });

  assert.equal(result.ok, true);
  assert.equal(result.pushed, 3, 'profil kaydı + iki içerik');
  assert.equal(result.pulled, 0);
  assert.equal(gateway.state.pushed.length, 3);
  assert.equal(Object.keys(result.base).length, 3);
  assert.equal(result.conflicts.length, 0);
});

test('başka cihazın eklediği kayıt yerel veriye uygulanır', async () => {
  const gateway = fakeGateway({ remote: [record()] });
  const result = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile()],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });

  assert.equal(result.ok, true);
  assert.equal(result.applied, true);
  assert.equal(result.pulled, 1);
  assert.equal(result.profiles[0].items.length, 1);
  assert.equal(result.profiles[0].items[0].id, 1);
});

test('sunucudaki tombstone yerel kaydı siler ve geri getirmez', async () => {
  const deleted = record({
    revision: 2,
    updatedAt: '2026-11-10T00:00:00.000Z',
    deletedAt: '2026-11-10T00:00:00.000Z',
    payload: null,
  });
  const base = { [record().id]: record() };
  const gateway = fakeGateway({ remote: [deleted] });

  const first = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: '2026-11-01T00:00:00.000Z' })] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    base,
    nowIso: '2026-11-25T09:00:00.000Z',
  });

  assert.equal(first.ok, true);
  assert.equal(first.profiles[0].items.length, 0, 'silinen kayıt listeden çıkar');
  assert.equal(first.profiles[0].deleted_keys?.['movie:1'], '2026-11-10T00:00:00.000Z');

  // İkinci tur: tombstones taşındığı için kayıt yeniden eklenmez.
  const second = await runCloudRound({
    gateway: fakeGateway({ remote: [deleted] }),
    session: session(),
    profiles: first.profiles,
    activeProfileId: first.activeProfileId,
    deviceId: 'device-a',
    base: first.base,
    nowIso: '2026-11-25T09:05:00.000Z',
  });
  assert.equal(second.profiles[0].items.length, 0);
});

test('çevrimdışı/5xx hatası turu başarısız raporlar ve tekrar denenebilir', async () => {
  const offline = Object.assign(new Error('Bulut servisine ulaşılamadı'), { status: 0 });
  const gateway = fakeGateway({ pullError: offline });
  const result = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1)] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });
  assert.equal(result.ok, false);
  assert.equal(result.retryable, true);
  assert.equal(result.pushed, 0);
  assert.equal(gateway.state.pushed.length, 0, 'başarısız turda hiçbir şey gönderilmez');
});

// --- Çakışma çözümü -------------------------------------------------------

test('çakışma: "bu cihazdaki sürümü koru" sürümü artırıp gönderir', () => {
  const local = record({ revision: 4, updatedAt: '2026-11-20T00:00:00.000Z', payload: item(1, { title: 'Yerel' }) });
  const remote = record({ revision: 5, updatedAt: '2026-11-21T00:00:00.000Z', payload: item(1, { title: 'Sunucu' }) });
  const resolution = applyConflictChoice({
    profiles: [profile({ items: [item(1, { title: 'Yerel' })] })],
    activeProfileId: 'p1',
    conflict: { id: local.id, reason: 'both-modified', local, remote },
    choice: 'keep-local',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });

  assert.equal(resolution.pull, null);
  assert.ok(resolution.push);
  assert.equal(resolution.push.revision, 6);
  assert.equal(resolution.push.payload.title, 'Yerel');
  assert.equal(resolution.push.deviceId, 'device-a');
});

test('çakışma: "sunucudaki sürümü kullan" yerel kaydı sunucu sürümüyle değiştirir', () => {
  const local = record({ revision: 4, payload: item(1, { title: 'Yerel' }) });
  const remote = record({ revision: 5, payload: item(1, { title: 'Sunucu' }) });
  const resolution = applyConflictChoice({
    profiles: [profile({ items: [item(1, { title: 'Yerel' })] })],
    activeProfileId: 'p1',
    conflict: { id: local.id, reason: 'both-modified', local, remote },
    choice: 'use-remote',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });

  assert.equal(resolution.push, null);
  assert.equal(resolution.pull?.id, remote.id);
  assert.equal(resolution.profiles[0].items[0].title, 'Sunucu');
});

test('çakışma: diğer cihazda silinen ama burada düzenlenen kayıt sessizce silinmez', () => {
  const local = record({ revision: 3, updatedAt: '2026-11-22T00:00:00.000Z' });
  const remote = record({
    revision: 4,
    updatedAt: '2026-11-21T00:00:00.000Z',
    deletedAt: '2026-11-21T00:00:00.000Z',
    payload: null,
  });
  const resolution = applyConflictChoice({
    profiles: [profile({ items: [item(1)] })],
    activeProfileId: 'p1',
    conflict: { id: local.id, reason: 'deleted-remotely-but-edited-locally', local, remote },
    choice: 'keep-local',
    deviceId: 'device-a',
    nowIso: '2026-11-25T09:00:00.000Z',
  });
  assert.equal(resolution.pull, null);
  assert.equal(resolution.profiles[0].items.length, 1, 'yerel kayıt korunur');
  assert.equal(resolution.push?.deletedAt, null, 'gönderilen kayıt canlı sürüm');
});

// --- Durum gösterimi ------------------------------------------------------

test('durum metinleri her senaryoyu ayırt eder', () => {
  const base = {
    configured: true,
    signedIn: true,
    busy: false,
    online: true,
    pending: false,
    conflicts: 0,
    lastSyncAt: '2026-11-20T10:00:00.000Z',
    error: null,
  };
  assert.equal(deriveCloudStatus({ ...base, configured: false }).kind, 'not-configured');
  assert.equal(deriveCloudStatus({ ...base, signedIn: false }).kind, 'signed-out');
  assert.equal(deriveCloudStatus({ ...base, busy: true }).kind, 'syncing');
  assert.equal(deriveCloudStatus({ ...base, conflicts: 2 }).kind, 'conflicts');
  assert.equal(deriveCloudStatus({ ...base, online: false }).kind, 'offline');
  assert.equal(deriveCloudStatus({ ...base, pending: true }).kind, 'pending');
  assert.equal(deriveCloudStatus({ ...base, error: 'hata' }).kind, 'error');
  const idle = deriveCloudStatus(base);
  assert.equal(idle.kind, 'idle');
  assert.match(idle.detail, /2026-11-20 10:00:00/);
});

test('tur özeti sayaçları okunur biçimde verir', () => {
  assert.match(describeCloudRound({ pulled: 2, pushed: 3 }, null), /3 gönderildi · 2 alındı/);
  assert.match(describeCloudRound(null, null), /henüz eşitlenmedi/);
});
