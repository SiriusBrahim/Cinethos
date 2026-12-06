/**
 * Aşama 7.3 — Otomatik yeniden deneme (retry) mekanizması testleri.
 *
 * Regresyon: eski retry effect'i `pendingSince` değerine bağlıydı; ikinci
 * başarısız turda değer değişmediği için otomatik denemeler duruyordu. Yeni
 * denetleyici her tur sonucunu açıkça işler ve bekleme süresini üstel geri
 * çekilmeyle hesaplar. Burada kararlar sahte zamanlayıcıyla, ağ ve Supabase
 * olmadan doğrulanır.
 *
 * Ayrıca tur sürerken yerel verinin değişmesi durumu incelenir: profil
 * snapshot'ı ağ isteği sürerken eskiyebilir; uygulanan tur sonucu canlı yerel
 * veriyle kayıpsız birleştirilir (aynı `mergeRemoteDocument` yolu).
 */

import test from 'node:test';
import assert from 'node:assert/strict';

import {
  INITIAL_RETRY_STATE,
  RETRY_BASE_DELAY_MS,
  RETRY_MAX_ATTEMPTS,
  RETRY_MAX_DELAY_MS,
  canScheduleRetry,
  createSyncRetrier,
  planRetry,
  retryDelayMs,
} from '../src/cloud/sync-retry.ts';
import { runCloudRound } from '../src/cloud/sync-runner.ts';
import { mergeRemoteDocument } from '../src/app/server-sync.ts';
import {
  CURRENT_SCHEMA_VERSION,
  ENGINE_VERSION,
} from '../src/core/media/document-types.ts';

const GATE = Object.freeze({
  configured: true,
  signedIn: true,
  online: true,
  busy: false,
  conflicts: 0,
});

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
    id: 'PROFILE-1',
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

/** Sahte zamanlayıcı: gerçek süre beklemeden kurulum/iptal/ateşleme izlenir. */
function fakeClock() {
  let time = 1_000_000;
  const timers = [];
  const clock = {
    now: () => time,
    setTimeoutFn: (handler, ms) => {
      const timer = { at: time + ms, ms, handler, cancelled: false, fired: false };
      timers.push(timer);
      return timer;
    },
    clearTimeoutFn: (handle) => {
      if (handle) handle.cancelled = true;
    },
    active: () => timers.filter((timer) => !timer.cancelled && !timer.fired),
    created: timers,
    advance(ms) {
      time += ms;
      for (const timer of [...timers]) {
        if (timer.cancelled || timer.fired) continue;
        if (timer.at <= time) {
          timer.fired = true;
          timer.handler();
        }
      }
    },
  };
  return clock;
}

function makeRetrier(userId = 'user-1') {
  const clock = fakeClock();
  const runs = [];
  let currentUser = userId;
  const retrier = createSyncRetrier({
    run: () => runs.push(clock.now()),
    getUserId: () => currentUser,
    now: clock.now,
    setTimeoutFn: clock.setTimeoutFn,
    clearTimeoutFn: clock.clearTimeoutFn,
  });
  return {
    clock,
    runs,
    retrier,
    setUser: (next) => {
      currentUser = next;
    },
  };
}

function fail() {
  return { ok: false, retryable: true, gate: GATE };
}

// --- 1. İlk hata sonrası planlama -----------------------------------------

test('ilk geçici hatadan sonra otomatik deneme planlanır ve bir kez koşar', () => {
  const { clock, runs, retrier } = makeRetrier();
  assert.deepEqual(retrier.snapshot(), { ...INITIAL_RETRY_STATE, scheduled: false });

  const afterFailure = retrier.settle(fail());
  assert.equal(afterFailure.attempt, 1);
  assert.equal(afterFailure.scheduled, true, 'zamanlayıcı kurulur');
  assert.equal(afterFailure.nextRetryAt, clock.now() + RETRY_BASE_DELAY_MS);

  clock.advance(RETRY_BASE_DELAY_MS - 1);
  assert.deepEqual(runs, [], 'süre dolmadan çalışmaz');

  clock.advance(1);
  assert.equal(runs.length, 1, 'tek deneme');
  assert.deepEqual(retrier.snapshot(), { attempt: 1, nextRetryAt: null, scheduled: false });
});

test('kalıcı hata otomatik deneme planlamaz', () => {
  const { clock, runs, retrier } = makeRetrier();
  const snapshot = retrier.settle({ ok: false, retryable: false, gate: GATE });
  assert.equal(snapshot.attempt, 0, 'sayaç sıfırlanır');
  assert.equal(snapshot.scheduled, false);
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, []);
  assert.equal(planRetry({ attempt: 0, retryable: false, now: 0 }), null);
});

// --- 2. Artan bekleme -----------------------------------------------------

test('tekrarlanan hatada bekleme kademeli artar', () => {
  const { clock, retrier } = makeRetrier();
  const delays = [];
  for (let index = 0; index < 5; index += 1) {
    const before = clock.now();
    const snapshot = retrier.settle(fail());
    delays.push(snapshot.nextRetryAt - before);
    assert.equal(snapshot.attempt, index + 1);
  }
  assert.deepEqual(delays, [5_000, 10_000, 20_000, 40_000, 80_000]);
  assert.deepEqual(
    [1, 2, 3, 4, 5, 6].map(retryDelayMs),
    [5_000, 10_000, 20_000, 40_000, 80_000, 120_000]
  );
});

test('bekleme süresi üst sınırı aşmaz', () => {
  assert.equal(retryDelayMs(6), RETRY_MAX_DELAY_MS);
  assert.equal(retryDelayMs(20), RETRY_MAX_DELAY_MS);
  assert.equal(retryDelayMs(1_000), RETRY_MAX_DELAY_MS);
  assert.equal(retryDelayMs(0), 0);
  assert.equal(retryDelayMs(Number.NaN), 0);
});

test('deneme sınırı dolunca sık istek döngüsü durur', () => {
  const { clock, runs, retrier } = makeRetrier();
  for (let index = 0; index < RETRY_MAX_ATTEMPTS; index += 1) {
    const snapshot = retrier.settle(fail());
    assert.equal(snapshot.scheduled, true, `${index + 1}. deneme planlanır`);
  }
  const exhausted = retrier.settle(fail());
  assert.equal(exhausted.scheduled, false, 'yeni zamanlayıcı kurulmaz');
  assert.equal(exhausted.nextRetryAt, null);
  assert.equal(exhausted.attempt, RETRY_MAX_ATTEMPTS);
  clock.advance(RETRY_MAX_DELAY_MS * 3);
  assert.equal(runs.length, 0, 'bekleyen bir zamanlayıcı yok');
});

// --- 3. Başarıda sıfırlama ------------------------------------------------

test('başarılı senkronizasyondan sonra sayaç ve bekleme sıfırlanır', () => {
  const { clock, runs, retrier } = makeRetrier();
  retrier.settle(fail());
  retrier.settle(fail());
  assert.equal(retrier.snapshot().attempt, 2);

  const success = retrier.settle({ ok: true, retryable: false, gate: GATE });
  assert.deepEqual(success, { attempt: 0, nextRetryAt: null, scheduled: false });
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, [], 'planlanmış deneme iptal edilir');

  const nextFailure = retrier.settle(fail());
  assert.equal(nextFailure.attempt, 1, 'sonraki hata yine ilk basamaktan başlar');
  assert.equal(nextFailure.nextRetryAt, clock.now() + RETRY_BASE_DELAY_MS);
});

// --- 4. Manuel senkronizasyon ---------------------------------------------

test('manuel senkronizasyon retry beklemesini beklemeden çalışır', () => {
  const { clock, runs, retrier } = makeRetrier();
  retrier.settle(fail());
  retrier.settle(fail());
  assert.equal(retrier.snapshot().scheduled, true);

  const manual = retrier.manual();
  assert.equal(manual.scheduled, false, 'bekleyen bekleme iptal edilir');
  assert.equal(manual.nextRetryAt, null);
  assert.equal(manual.attempt, 2, 'geçmiş deneme sayısı korunur');

  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, [], 'iptal edilen zamanlayıcı sonradan çalışmaz');

  // Manuel tur da başarısız olursa geri çekilme kaldığı yerden sürer.
  const afterManualFailure = retrier.settle(fail());
  assert.equal(afterManualFailure.attempt, 3);
  assert.equal(afterManualFailure.nextRetryAt, clock.now() + 20_000);
});

test('süren bir tur varken otomatik deneme kurulmaz', () => {
  const { retrier } = makeRetrier();
  const snapshot = retrier.settle({ ok: false, retryable: true, gate: { ...GATE, busy: true } });
  assert.equal(snapshot.scheduled, false);
  assert.equal(snapshot.nextRetryAt, null);
  assert.equal(canScheduleRetry({ ...GATE, retryable: true, busy: true }), false);
});

// --- 5. Çevrimdışı / çevrimiçi -------------------------------------------

test('çevrimdışıyken zamanlayıcı kurulmaz, var olan durdurulur', () => {
  const { clock, runs, retrier } = makeRetrier();
  const offline = retrier.settle({ ok: false, retryable: true, gate: { ...GATE, online: false } });
  assert.equal(offline.scheduled, false, 'çevrimdışıyken denenmez');
  assert.equal(offline.nextRetryAt, null);
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, []);

  // Çevrimiçiyken kurulmuş zamanlayıcı, bağlantı kesilince durur.
  const armed = retrier.settle(fail());
  assert.equal(armed.scheduled, true);
  const paused = retrier.pause();
  assert.equal(paused.scheduled, false);
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, [], 'çevrimdışında ateşlenmez');
});

test('yeniden çevrimiçi olunca deneme kalan sayaçla kontrollü biçimde sürer', () => {
  const { clock, runs, retrier } = makeRetrier();
  retrier.settle(fail());
  retrier.settle(fail());
  retrier.pause();

  const resumed = retrier.resume({ ...GATE, online: true });
  assert.equal(resumed.scheduled, true);
  assert.equal(resumed.attempt, 2, 'sayaç korunur');
  assert.equal(resumed.nextRetryAt, clock.now() + 10_000, 'kalan basamakla devam eder');

  clock.advance(10_000);
  assert.equal(runs.length, 1);
});

test('hiç başarısız tur yokken resume boşuna tur açmaz', () => {
  const { clock, runs, retrier } = makeRetrier();
  const resumed = retrier.resume({ ...GATE, online: true });
  assert.equal(resumed.scheduled, false);
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, []);
});

// --- 6. Çıkış / hesap değişimi -------------------------------------------

test('çıkış ve hesap değişiminde eski retry işlemi çalışmaz', () => {
  const first = makeRetrier('user-1');
  first.retrier.settle(fail());
  first.setUser(null);
  first.clock.advance(RETRY_BASE_DELAY_MS);
  assert.deepEqual(first.runs, [], 'oturum kapandıysa ateşlenmez');

  const second = makeRetrier('user-1');
  second.retrier.settle(fail());
  second.setUser('user-2');
  second.clock.advance(RETRY_BASE_DELAY_MS);
  assert.deepEqual(second.runs, [], 'hesap değiştiyse eski hesabın denemesi çalışmaz');

  const reset = second.retrier.reset();
  assert.deepEqual(reset, { attempt: 0, nextRetryAt: null, scheduled: false });
});

test('aynı anda birden fazla retry zamanlayıcısı kurulmaz', () => {
  const { clock, runs, retrier } = makeRetrier();
  retrier.settle(fail());
  retrier.settle(fail());
  assert.equal(clock.active().length, 1, 'tek aktif zamanlayıcı');
  retrier.settle(fail());
  assert.equal(clock.active().length, 1);

  clock.advance(RETRY_MAX_DELAY_MS);
  assert.equal(runs.length, 1, 'yalnızca son planlanan deneme koşar');
});

test('çakışma varken otomatik retry yapılmaz', () => {
  const { clock, runs, retrier } = makeRetrier();
  const snapshot = retrier.settle({ ok: false, retryable: true, gate: { ...GATE, conflicts: 1 } });
  assert.equal(snapshot.scheduled, false);
  assert.equal(snapshot.nextRetryAt, null);
  clock.advance(RETRY_MAX_DELAY_MS);
  assert.deepEqual(runs, []);
  assert.equal(canScheduleRetry({ ...GATE, retryable: true, conflicts: 2 }), false);
});

// --- 7. Tur sürerken yerel veri değişirse --------------------------------

function memoryGateway() {
  const records = new Map();
  const gateway = {
    records,
    pullCalls: 0,
    pushCalls: 0,
    pullHook: null,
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
    async deleteAccount() {},
    async pullRecords() {
      gateway.pullCalls += 1;
      if (gateway.pullHook) await gateway.pullHook();
      return [...records.values()];
    },
    async pushRecords(_session, batch) {
      gateway.pushCalls += 1;
      for (const entry of batch) records.set(entry.id, entry);
    },
  };
  return gateway;
}

function document(profiles, updatedAt) {
  return {
    version: 3,
    schemaVersion: CURRENT_SCHEMA_VERSION,
    engineVersion: ENGINE_VERSION,
    activeProfileId: 'PROFILE-1',
    profiles,
    updatedAt,
  };
}

test('tur sürerken yapılan yerel düzenleme uygulanan sonuç tarafından ezilmez', async () => {
  const gateway = memoryGateway();
  const first = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: '2026-11-01T00:00:00.000Z' })] })],
    activeProfileId: 'PROFILE-1',
    deviceId: 'device-a',
    nowIso: '2026-11-01T00:00:00.000Z',
  });
  assert.equal(first.ok, true);

  // Diğer cihaz aynı kaydı günceller (base'den yeni, yerel düzenlemeden eski).
  const remoteAt = '2026-11-02T00:00:00.000Z';
  gateway.records.set('PROFILE-1:item:movie:1', {
    ...gateway.records.get('PROFILE-1:item:movie:1'),
    revision: 2,
    updatedAt: remoteAt,
    deviceId: 'device-a',
    payload: item(1, {
      status: 'watching',
      status_changed_at: remoteAt,
      updatedAt: remoteAt,
    }),
  });

  let signalPull;
  const pullStarted = new Promise((resolve) => {
    signalPull = resolve;
  });
  let releasePull;
  const holdPull = new Promise((resolve) => {
    releasePull = resolve;
  });
  gateway.pullHook = async () => {
    signalPull();
    await holdPull;
  };

  // Tur, eski profil snapshot'ıyla başlar (yerelde hâlâ "watchlist").
  const roundPromise = runCloudRound({
    gateway,
    session: session(),
    profiles: first.profiles,
    activeProfileId: 'PROFILE-1',
    deviceId: 'device-b',
    base: first.base,
    nowIso: '2026-11-02T00:05:00.000Z',
  });

  await pullStarted;

  // Ağ isteği sürerken kullanıcı kaydı tamamlar ve yeni bir kayıt ekler.
  const liveAt = '2026-11-03T00:00:00.000Z';
  const liveProfiles = [
    profile({
      items: [
        item(1, { status: 'completed', status_changed_at: liveAt, updatedAt: liveAt }),
        item(2, { updatedAt: liveAt }),
      ],
      updatedAt: liveAt,
    }),
  ];
  releasePull();

  const result = await roundPromise;
  assert.equal(result.applied, true, 'sunucu kaydı uygulanır');
  assert.equal(result.profiles[0].items.find((entry) => entry.id === 1)?.status, 'watching');

  // Kanca sonucu aynı birleştirme yolundan uygular (`mergeRemoteDocument`).
  const merged = mergeRemoteDocument(
    document(liveProfiles, liveAt),
    document(result.profiles, '2026-11-02T00:05:00.000Z'),
    { preferActiveFrom: 'local', keepDirtyIfLocalAhead: true }
  );
  assert.ok(merged);
  const mergedItems = merged.mergedDoc.profiles[0].items;
  const target = mergedItems.find((entry) => entry.id === 1);
  assert.equal(target?.status, 'completed', 'tur sürerken yapılan düzenleme korunur');
  assert.ok(
    mergedItems.some((entry) => entry.id === 2),
    'tur sürerken eklenen kayıt kaybolmaz'
  );

  // Sonraki tur yerel sürümü sunucuya taşır: veri kaybı yok.
  const followUp = await runCloudRound({
    gateway,
    session: session(),
    profiles: merged.mergedDoc.profiles,
    activeProfileId: 'PROFILE-1',
    deviceId: 'device-b',
    base: result.base,
    nowIso: '2026-11-03T00:05:00.000Z',
  });
  assert.equal(followUp.ok, true);
  assert.equal(
    gateway.records.get('PROFILE-1:item:movie:1')?.payload.status,
    'completed',
    'yerel sürüm sonraki turda sunucuya yazılır'
  );
  assert.ok(gateway.records.get('PROFILE-1:item:movie:2'), 'yeni kayıt sunucuya yazılır');
});

test('tur sürerken silinen kayıt uygulanan sonuçla geri gelmez', async () => {
  const gateway = memoryGateway();
  const first = await runCloudRound({
    gateway,
    session: session(),
    profiles: [profile({ items: [item(1, { updatedAt: '2026-11-01T00:00:00.000Z' })] })],
    activeProfileId: 'PROFILE-1',
    deviceId: 'device-a',
    nowIso: '2026-11-01T00:00:00.000Z',
  });
  assert.equal(first.ok, true);

  const remoteAt = '2026-11-02T00:00:00.000Z';
  gateway.records.set('PROFILE-1:item:movie:1', {
    ...gateway.records.get('PROFILE-1:item:movie:1'),
    revision: 2,
    updatedAt: remoteAt,
    payload: item(1, { title: 'Uzak başlık', updatedAt: remoteAt }),
  });

  let signalPull;
  const pullStarted = new Promise((resolve) => {
    signalPull = resolve;
  });
  let releasePull;
  const holdPull = new Promise((resolve) => {
    releasePull = resolve;
  });
  gateway.pullHook = async () => {
    signalPull();
    await holdPull;
  };

  const roundPromise = runCloudRound({
    gateway,
    session: session(),
    profiles: first.profiles,
    activeProfileId: 'PROFILE-1',
    deviceId: 'device-b',
    base: first.base,
    nowIso: '2026-11-02T00:05:00.000Z',
  });

  await pullStarted;

  // Tombstone süresi dolmasın: test verisini her çalıştırmada güncel tut.
  const deletedAt = new Date(Date.now() - 60_000).toISOString();
  const liveProfiles = [
    profile({ items: [], deleted_keys: { 'movie:1': deletedAt }, updatedAt: deletedAt }),
  ];
  releasePull();

  const result = await roundPromise;
  assert.equal(result.applied, true);

  const merged = mergeRemoteDocument(
    document(liveProfiles, deletedAt),
    document(result.profiles, '2026-11-02T00:05:00.000Z'),
    { preferActiveFrom: 'local', keepDirtyIfLocalAhead: true }
  );
  assert.ok(merged);
  const mergedProfile = merged.mergedDoc.profiles[0];
  assert.equal(mergedProfile.items.length, 0, 'tur sürerken silinen kayıt geri gelmez');
  assert.equal(mergedProfile.deleted_keys['movie:1'], deletedAt, 'mezar taşı korunur');
});
