import test from 'node:test';
import assert from 'node:assert/strict';

import { ensureFreshSession, runCloudSync } from '../src/cloud/sync-engine.ts';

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

function record(id, overrides = {}) {
  return {
    id,
    profileId: 'p1',
    kind: 'item',
    key: id,
    revision: 1,
    updatedAt: '2026-11-01T00:00:00.000Z',
    deletedAt: null,
    deviceId: 'device-a',
    payload: { title: id },
    ...overrides,
  };
}

function fakeGateway(overrides = {}) {
  const calls = { pulled: 0, pushed: [], refreshed: 0 };
  const gateway = {
    signUpWithPassword: async () => {
      throw new Error('kullanılmamalı');
    },
    signInWithPassword: async () => {
      throw new Error('kullanılmamalı');
    },
    refreshSession: async (refreshToken) => {
      calls.refreshed += 1;
      return session({ accessToken: 'new-access', refreshToken });
    },
    signOut: async () => {},
    requestPasswordReset: async () => {},
    pullRecords: async () => {
      calls.pulled += 1;
      return [];
    },
    pushRecords: async (_session, records) => {
      calls.pushed.push(records.map((entry) => entry.id));
    },
    deleteAccount: async () => {},
    ...overrides,
  };
  return { gateway, calls };
}

test('runCloudSync: sunucudaki kayıtları uygular ve yerel yenileri gönderir', async () => {
  const { gateway } = fakeGateway({
    pullRecords: async () => [record('remote-1')],
  });
  const applied = [];
  const result = await runCloudSync({
    gateway,
    session: session(),
    localRecords: [record('local-1')],
    applyPull: (records) => {
      applied.push(...records.map((entry) => entry.id));
    },
  });

  assert.equal(result.ok, true);
  assert.deepEqual(applied, ['remote-1']);
  assert.equal(result.pulled, 1);
  assert.equal(result.pushed, 1);
});

test('runCloudSync: çevrimdışı hatada yerel veri değişmez ve yeniden denenebilir', async () => {
  const { gateway } = fakeGateway({
    pullRecords: async () => {
      const error = new Error('ağ yok');
      error.retryable = true;
      throw error;
    },
  });
  let applied = 0;
  const result = await runCloudSync({
    gateway,
    session: session(),
    localRecords: [record('local-1')],
    applyPull: () => {
      applied += 1;
    },
  });

  assert.equal(result.ok, false);
  assert.equal(result.retryable, true);
  assert.equal(applied, 0);
  assert.equal(result.pushed, 0);
});

test('runCloudSync: gönderim hatası yarım kalan turu raporlar', async () => {
  const { gateway, calls } = fakeGateway({
    pushRecords: async (_session, records) => {
      calls.pushed.push(records.map((entry) => entry.id));
      const error = new Error('sunucu hatası');
      error.status = 503;
      throw error;
    },
  });
  const result = await runCloudSync({
    gateway,
    session: session(),
    localRecords: [record('local-1'), record('local-2')],
    applyPull: () => {},
    batchSize: 1,
  });

  assert.equal(result.ok, false);
  assert.equal(result.retryable, true);
  assert.equal(result.pushed, 0);
});

test('runCloudSync: büyük değişiklikler parti parti gönderilir', async () => {
  const { gateway, calls } = fakeGateway();
  const locals = Array.from({ length: 7 }, (_, index) => record(`local-${index}`));
  const result = await runCloudSync({
    gateway,
    session: session(),
    localRecords: locals,
    applyPull: () => {},
    batchSize: 3,
  });
  assert.equal(result.ok, true);
  assert.equal(result.pushed, 7);
  assert.deepEqual(calls.pushed.map((batch) => batch.length), [3, 3, 1]);
});

test('runCloudSync: çakışmalar geri çağırmaya iletilir, sessizce çözülmez', async () => {
  const base = record('r1', { revision: 1 });
  const { gateway } = fakeGateway({
    pullRecords: async () => [
      record('r1', { revision: 2, updatedAt: '2026-11-03T00:00:00.000Z', payload: { title: 'uzak' } }),
    ],
  });
  const conflicts = [];
  const result = await runCloudSync({
    gateway,
    session: session(),
    localRecords: [
      record('r1', { revision: 2, updatedAt: '2026-11-02T00:00:00.000Z', payload: { title: 'yerel' } }),
    ],
    base: { r1: base },
    applyPull: () => {},
    onConflicts: (list) => conflicts.push(...list),
  });

  assert.equal(result.ok, true);
  assert.equal(conflicts.length, 1);
  assert.equal(result.pushed, 0);
  assert.equal(result.pulled, 0);
});

test('ensureFreshSession: süresi dolmuş oturumu yeniler', async () => {
  const { gateway, calls } = fakeGateway();
  const refreshed = await ensureFreshSession(
    gateway,
    session({ expiresAt: Date.now() - 1000 }),
    Date.now()
  );
  assert.equal(calls.refreshed, 1);
  assert.equal(refreshed.accessToken, 'new-access');
  assert.equal(refreshed.refreshToken, 'refresh-token');
});

test('ensureFreshSession: geçerli oturumu yenilemez', async () => {
  const { gateway, calls } = fakeGateway();
  const current = session();
  const result = await ensureFreshSession(gateway, current, Date.now());
  assert.equal(calls.refreshed, 0);
  assert.equal(result.accessToken, current.accessToken);
});
