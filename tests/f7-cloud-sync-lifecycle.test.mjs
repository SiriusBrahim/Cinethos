/**
 * Aşama 7.2 — Senkronizasyon yaşam döngüsü testleri.
 *
 * İki kod incelemesi bulgusunun regresyon testleri:
 * 1. Oturum olmadan açılış, sonradan giriş yapıldığında ilk senkronizasyonu
 *    engellemez.
 * 2. Yerel veri değişikliği debounce edilmiş otomatik tur başlatır; aynı veri
 *    yeniden üretildiğinde gereksiz tur açılmaz.
 *
 * Ayrıca iki cihazı taklit eden ortak bir sahte sunucu üzerinde:
 * değiştirme, silme (tombstone), çakışma ve çakışma çözümü; çevrimdışı
 * değişikliklerin bağlantı gelince gönderilmesi; başarısız turun yerel veriyi
 * ve base görüntüsünü kaybetmemesi doğrulanır.
 */

import test from 'node:test';
import assert from 'node:assert/strict';

import {
  AUTO_SYNC_DEBOUNCE_MS,
  createAutoSyncDebouncer,
  decideSessionStart,
  fingerprintLocalData,
  shouldAutoSync,
} from '../src/cloud/sync-schedule.ts';
import { applyConflictChoice, runCloudRound } from '../src/cloud/sync-runner.ts';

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

/** Ortak sunucu: iki cihaz aynı kayıt deposuna yazar/okur. */
function serverGateway({ seed = [], offline = false, failPush = false } = {}) {
  const state = {
    records: new Map(seed.map((entry) => [entry.id, entry])),
    pulls: 0,
    pushCalls: 0,
    offline,
    failPush,
  };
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
      if (state.offline) {
        const error = new Error('Bulut servisine ulaşılamadı');
        error.status = 0;
        throw error;
      }
      state.pulls += 1;
      return [...state.records.values()];
    },
    async pushRecords(_session, records) {
      if (state.offline) {
        const error = new Error('Bulut servisine ulaşılamadı');
        error.status = 0;
        throw error;
      }
      if (state.failPush) {
        const error = new Error('Sunucu geçici olarak kullanılamıyor');
        error.status = 503;
        throw error;
      }
      state.pushCalls += 1;
      for (const entry of records) state.records.set(entry.id, entry);
    },
    async deleteAccount() {},
  };
}

// --- 1. Oturum açma sırası (regresyon) -----------------------------------

test('oturum olmadan açılış ilk senkronizasyon kapısını tüketmez', () => {
  const boot = decideSessionStart({ configured: true, sessionUserId: null, lastStartedUserId: null });
  assert.equal(boot.start, false);
  assert.equal(boot.nextUserId, null, 'oturum yokken bayrak işaretlenmez');

  const signIn = decideSessionStart({
    configured: true,
    sessionUserId: 'user-1',
    lastStartedUserId: boot.nextUserId,
  });
  assert.equal(signIn.start, true, 'sonradan giriş ilk turu başlatır');
  assert.equal(signIn.nextUserId, 'user-1');

  const again = decideSessionStart({
    configured: true,
    sessionUserId: 'user-1',
    lastStartedUserId: signIn.nextUserId,
  });
  assert.equal(again.start, false, 'aynı oturum turu tekrarlamaz');

  const signedOut = decideSessionStart({
    configured: true,
    sessionUserId: null,
    lastStartedUserId: again.nextUserId,
  });
  assert.equal(signedOut.nextUserId, null);

  const reSignIn = decideSessionStart({
    configured: true,
    sessionUserId: 'user-1',
    lastStartedUserId: signedOut.nextUserId,
  });
  assert.equal(reSignIn.start, true, 'çıkıştan sonra yeniden giriş yine eşitler');
});

test('yapılandırma yokken oturum ilk turu başlatmaz ve kapıyı kapatmaz', () => {
  const decision = decideSessionStart({
    configured: false,
    sessionUserId: 'user-1',
    lastStartedUserId: null,
  });
  assert.equal(decision.start, false);
  assert.equal(decision.nextUserId, null);
});

// --- 2. Otomatik senkronizasyon kararı -----------------------------------

test('yerel veri parmak izi: aynı içerik aynı izi verir, gerçek değişiklik izi değiştirir', () => {
  const first = fingerprintLocalData([profile({ items: [item(1)] })], 'p1');
  const rebuilt = fingerprintLocalData([profile({ items: [item(1)] })], 'p1');
  assert.equal(first, rebuilt, 'yeni dizi kimliği tur açmaz');

  const edited = fingerprintLocalData(
    [profile({ items: [item(1, { status: 'completed' })] })],
    'p1'
  );
  assert.notEqual(first, edited, 'gerçek düzenleme farklı iz üretir');

  const otherProfile = fingerprintLocalData([profile({ items: [item(1)] })], 'p2');
  assert.notEqual(first, otherProfile, 'aktif profil değişikliği izlenir');
});

test('otomatik tur yalnızca giriş/bağlantı/veri değişikliği birlikteyken başlar', () => {
  const base = {
    configured: true,
    signedIn: true,
    online: true,
    busy: false,
    pending: false,
    conflicts: 0,
    lastSyncedFingerprint: 'a',
    currentFingerprint: 'b',
  };
  assert.equal(shouldAutoSync(base), true);
  assert.equal(shouldAutoSync({ ...base, currentFingerprint: 'a' }), false, 'değişiklik yok');
  assert.equal(shouldAutoSync({ ...base, signedIn: false }), false);
  assert.equal(shouldAutoSync({ ...base, configured: false }), false);
  assert.equal(shouldAutoSync({ ...base, online: false }), false);
  assert.equal(shouldAutoSync({ ...base, busy: true }), false);
  assert.equal(shouldAutoSync({ ...base, pending: true }), false, 'bekleyen tur kendi yolundan dener');
  assert.equal(shouldAutoSync({ ...base, conflicts: 1 }), false, 'çakışma kullanıcı kararı bekler');
  assert.equal(shouldAutoSync({ ...base, lastSyncedFingerprint: null }), false);
});

test('debounce: hızlı ardışık değişiklikler tek tura iner, iptal çalışmaz', () => {
  const timers = [];
  let cleared = 0;
  const debouncer = createAutoSyncDebouncer({
    delayMs: AUTO_SYNC_DEBOUNCE_MS,
    run: () => runs.push('run'),
    setTimeoutFn: (handler, ms) => {
      const timer = { handler, ms };
      timers.push(timer);
      return timer;
    },
    clearTimeoutFn: () => {
      cleared += 1;
    },
  });
  const runs = [];

  debouncer.schedule();
  debouncer.schedule();
  debouncer.schedule();
  assert.equal(debouncer.pending(), true);
  assert.equal(timers.length, 3);
  assert.equal(cleared, 2, 'önceki zamanlayıcılar temizlenir');
  assert.equal(runs.length, 0, 'süre dolmadan çalışmaz');

  const last = timers[timers.length - 1];
  assert.equal(last.ms, AUTO_SYNC_DEBOUNCE_MS);
  last.handler();
  assert.deepEqual(runs, ['run'], 'tek tur');
  assert.equal(debouncer.pending(), false);

  debouncer.schedule();
  debouncer.cancel();
  assert.equal(debouncer.pending(), false);
});

// --- 3. İki cihaz: değiştirme, silme, çakışma ----------------------------

test('iki cihaz aynı kaydı değiştirdiğinde çakışma bildirilir ve sunucu sessizce ezilmez', async () => {
  const gateway = serverGateway();
  const t1 = '2026-11-20T09:00:00.000Z';

  const deviceA = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { title: 'Ortak', updatedAt: t1 })] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: t1,
  });
  assert.equal(deviceA.ok, true);
  assert.equal(deviceA.pushed, 2, 'profil + içerik');

  const id = 'p1:item:movie:1';
  const baseAfterA = deviceA.base;
  assert.equal(gateway.state.records.get(id)?.payload.title, 'Ortak');

  // Cihaz B buluttan başlar (aynı base + aynı veri): tur boş geçer.
  const deviceBBaseline = await runCloudRound({
    gateway,
    session: session(),
    profiles: deviceA.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: baseAfterA,
    nowIso: '2026-11-20T09:05:00.000Z',
  });
  assert.equal(deviceBBaseline.pulled, 0);
  assert.equal(deviceBBaseline.profiles[0].items.length, 1);

  // B kaydı değiştirir ve gönderir.
  const deviceB = await runCloudRound({
    gateway,
    session: session(),
    profiles: [
      profile({ items: [item(1, { title: 'B sürümü', updatedAt: '2026-11-20T10:00:00.000Z' })] }),
    ],
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceBBaseline.base,
    nowIso: '2026-11-20T10:00:00.000Z',
  });
  assert.equal(deviceB.ok, true);
  assert.ok(deviceB.pushed >= 1, 'B değişikliği sunucuya yazılır');
  assert.equal(gateway.state.records.get(id)?.payload.title, 'B sürümü');

  // A kendi (eski base'li) sürümünü değiştirir: çakışma, gönderim yok.
  const deviceAConflict = await runCloudRound({
    gateway,
    session: session(),
    profiles: [
      profile({ items: [item(1, { title: 'A sürümü', updatedAt: '2026-11-20T11:00:00.000Z' })] }),
    ],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    base: baseAfterA,
    nowIso: '2026-11-20T11:00:00.000Z',
  });
  assert.equal(deviceAConflict.conflicts.length, 1);
  assert.equal(deviceAConflict.conflicts[0].reason, 'both-modified');
  assert.equal(deviceAConflict.pushed, 0, 'çakışan kayıt otomatik gönderilmez');
  assert.equal(
    gateway.state.records.get(id)?.payload.title,
    'B sürümü',
    'sunucudaki sürüm sessizce ezilmez'
  );

  // A "bu cihazdaki sürümü koru" der: sürüm artırılıp gönderilir.
  const resolution = applyConflictChoice({
    profiles: [profile({ items: [item(1, { title: 'A sürümü', updatedAt: '2026-11-20T11:00:00.000Z' })] })],
    activeProfileId: 'p1',
    conflict: deviceAConflict.conflicts[0],
    choice: 'keep-local',
    deviceId: 'device-a',
    nowIso: '2026-11-20T11:05:00.000Z',
  });
  assert.ok(resolution.push);
  await gateway.pushRecords(session(), [resolution.push]);
  assert.equal(resolution.push.revision, 3);
  assert.equal(gateway.state.records.get(id)?.payload.title, 'A sürümü');

  // B bir sonraki turda A'nın kararını alır.
  const deviceBCatchUp = await runCloudRound({
    gateway,
    session: session(),
    profiles: deviceB.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceB.base,
    nowIso: '2026-11-20T11:10:00.000Z',
  });
  assert.equal(deviceBCatchUp.applied, true);
  assert.equal(deviceBCatchUp.profiles[0].items[0].title, 'A sürümü');
});

test('bir cihazda silinen kayıt diğer cihazda yayılır ve geri gelmez', async () => {
  const gateway = serverGateway();
  const t1 = '2026-11-21T09:00:00.000Z';

  const deviceA = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: t1 })] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: t1,
  });
  assert.equal(deviceA.ok, true);

  const deviceBBaseline = await runCloudRound({
    gateway,
    session: session(),
    profiles: deviceA.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceA.base,
    nowIso: '2026-11-21T09:05:00.000Z',
  });
  assert.equal(deviceBBaseline.profiles[0].items.length, 1);

  const deletionAt = '2026-11-21T10:00:00.000Z';
  const deviceADelete = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [], deleted_keys: { 'movie:1': deletionAt }, updatedAt: deletionAt })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    base: deviceA.base,
    nowIso: deletionAt,
  });
  assert.equal(deviceADelete.ok, true);
  assert.equal(gateway.state.records.get('p1:item:movie:1')?.deletedAt, deletionAt);

  const deviceBPull = await runCloudRound({
    gateway,
    session: session(),
    profiles: deviceBBaseline.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceBBaseline.base,
    nowIso: '2026-11-21T10:05:00.000Z',
  });
  assert.equal(deviceBPull.applied, true);
  assert.equal(deviceBPull.profiles[0].items.length, 0, 'silme diğer cihaza uygulanır');
  assert.equal(deviceBPull.profiles[0].deleted_keys['movie:1'], deletionAt);

  const deviceBAgain = await runCloudRound({
    gateway,
    session: session(),
    profiles: deviceBPull.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceBPull.base,
    nowIso: '2026-11-21T10:10:00.000Z',
  });
  assert.equal(deviceBAgain.pulled, 0, 'tombstone sonrası yeni iş yok');
  assert.equal(deviceBAgain.profiles[0].items.length, 0, 'silinen kayıt geri gelmez');
  assert.equal(
    gateway.state.records.get('p1:item:movie:1')?.deletedAt,
    deletionAt,
    'sunucudaki tombstone korunur'
  );
  assert.equal(
    deviceBAgain.base['p1:item:movie:1']?.deletedAt,
    deletionAt,
    'base görüntüsü tombstone taşır'
  );
});

test('diğer cihazda silinen ama burada düzenlenen kayıt sessizce silinmez', async () => {
  const gateway = serverGateway();
  const t1 = '2026-11-22T09:00:00.000Z';
  const deviceA = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: t1 })] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: t1,
  });

  const deletionAt = '2026-11-22T10:00:00.000Z';
  await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [], deleted_keys: { 'movie:1': deletionAt }, updatedAt: deletionAt })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    base: deviceA.base,
    nowIso: deletionAt,
  });

  // B, A'nın silmesini hiç görmeden kaydı düzenler (base eski).
  const deviceB = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { title: 'B düzenlemesi', updatedAt: '2026-11-22T11:00:00.000Z' })] })],
    activeProfileId: 'p1',
    deviceId: 'device-b',
    base: deviceA.base,
    nowIso: '2026-11-22T11:00:00.000Z',
  });
  assert.equal(deviceB.conflicts.length, 1);
  assert.equal(deviceB.conflicts[0].reason, 'deleted-remotely-but-edited-locally');
  assert.equal(deviceB.profiles[0].items.length, 1, 'yerel kayıt korunur');
  assert.equal(deviceB.pushed, 0);

  const keep = applyConflictChoice({
    profiles: deviceB.profiles,
    activeProfileId: 'p1',
    conflict: deviceB.conflicts[0],
    choice: 'keep-local',
    deviceId: 'device-b',
    nowIso: '2026-11-22T11:05:00.000Z',
  });
  assert.equal(keep.pull, null);
  assert.equal(keep.push?.deletedAt, null, 'canlı sürüm gönderilir');
  assert.equal(keep.profiles[0].items.length, 1);
});

// --- 4. Çevrimdışı ve başarısız tur güvenliği -----------------------------

test('çevrimdışı değişiklikler bağlantı gelince gönderilir ve bu arada kaybolmaz', async () => {
  const gateway = serverGateway({ offline: true });
  const profiles = [profile({ items: [item(1, { updatedAt: '2026-11-23T09:00:00.000Z' })] })];

  const offlineRound = await runCloudRound({
    gateway,
    session: session(),
    profiles,
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: '2026-11-23T09:00:00.000Z',
  });
  assert.equal(offlineRound.ok, false);
  assert.equal(offlineRound.retryable, true);
  assert.equal(offlineRound.pushed, 0);
  assert.deepEqual(offlineRound.base, {}, 'başarısız turda base ilerlemez');
  assert.equal(offlineRound.profiles[0].items.length, 1, 'yerel veri korunur');
  assert.equal(gateway.state.records.size, 0);

  gateway.state.offline = false;
  const onlineRound = await runCloudRound({
    gateway,
    session: session(),
    profiles: offlineRound.profiles,
    activeProfileId: offlineRound.activeProfileId,
    deviceId: 'device-a',
    base: offlineRound.base,
    nowIso: '2026-11-23T09:10:00.000Z',
  });
  assert.equal(onlineRound.ok, true);
  assert.equal(onlineRound.pushed, 2);
  assert.equal(gateway.state.records.get('p1:item:movie:1')?.payload.title, 'Film 1');
  assert.equal(Object.keys(onlineRound.base).length, 2);
});

test('gönderim hatası yerel veriyi ve önceki base kayıtlarını kaybettirmez', async () => {
  const remote = record({
    id: 'p1:item:movie:2',
    key: 'movie:2',
    revision: 3,
    updatedAt: '2026-11-24T08:00:00.000Z',
    payload: item(2, { title: 'Diğer cihazdan' }),
  });
  const gateway = serverGateway({ seed: [remote], failPush: true });

  const failed = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: '2026-11-24T09:00:00.000Z' })] })],
    activeProfileId: 'p1',
    deviceId: 'device-a',
    nowIso: '2026-11-24T09:00:00.000Z',
  });

  assert.equal(failed.ok, false);
  assert.equal(failed.retryable, true);
  assert.equal(failed.pulled, 1);
  assert.equal(failed.pushed, 0);
  assert.equal(failed.applied, true, 'okunan sunucu kaydı uygulanır');
  assert.equal(failed.profiles[0].items.length, 2, 'yerel + sunucu kaydı birlikte durur');
  assert.ok(failed.base[remote.id], 'başarıyla alınan kayıt base görüntüsünde kalır');
  assert.equal(failed.base['p1:item:movie:1'], undefined, 'gönderilemeyen kayıt base yazılmaz');

  gateway.state.failPush = false;
  const retried = await runCloudRound({
    gateway,
    session: session(),
    profiles: failed.profiles,
    activeProfileId: 'p1',
    deviceId: 'device-a',
    base: failed.base,
    nowIso: '2026-11-24T09:10:00.000Z',
  });

  assert.equal(retried.ok, true);
  // Profil + gönderilemeyen içerik yeniden yazılır; önceki turda alınan kayıt da
  // taşıdığı içerik zaman damgası nedeniyle idempotent biçimde tazelenir
  // (`on_conflict=id`, yeni satır oluşmaz).
  assert.equal(retried.pushed, 3);
  assert.equal(gateway.state.records.size, 3, 'aynı kimlik yeniden yazılır, satır çoğalmaz');
  assert.equal(gateway.state.records.get('p1:item:movie:1')?.payload.title, 'Film 1');
  assert.ok(retried.base['p1:item:movie:1']);
  assert.ok(retried.base[remote.id]);
  assert.equal(retried.profiles[0].items.length, 2);
});
