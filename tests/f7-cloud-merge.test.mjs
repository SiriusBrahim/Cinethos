import test from 'node:test';
import assert from 'node:assert/strict';

import { planSync, resolveConflict, stableStringify } from '../src/cloud/merge.ts';

function rec(id, overrides = {}) {
  return {
    id,
    profileId: 'p1',
    kind: 'item',
    key: id.split(':').pop(),
    revision: 1,
    updatedAt: '2026-11-01T10:00:00.000Z',
    deletedAt: null,
    deviceId: 'device-a',
    payload: { title: id },
    ...overrides,
  };
}

test('planSync: yerelde yeni kayıt sunucuya gönderilir', () => {
  const plan = planSync({ local: [rec('p1:item:movie:1')], remote: [] });
  assert.equal(plan.push.length, 1);
  assert.equal(plan.pull.length, 0);
  assert.deepEqual(plan.conflicts, []);
});

test('planSync: sunucuda yeni kayıt yerele alınır', () => {
  const plan = planSync({ local: [], remote: [rec('p1:item:movie:1')] });
  assert.equal(plan.pull.length, 1);
  assert.equal(plan.push.length, 0);
});

test('planSync: iki cihaz aynı kaydı değiştirdiyse sessizce ezilmez, çakışma üretir', () => {
  const base = rec('p1:item:movie:1', { revision: 1 });
  const local = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-02T10:00:00.000Z',
    payload: { title: 'yerel' },
  });
  const remote = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-02T11:00:00.000Z',
    deviceId: 'device-b',
    payload: { title: 'uzak' },
  });

  const plan = planSync({ local: [local], remote: [remote], base: { [base.id]: base } });
  assert.equal(plan.push.length, 0);
  assert.equal(plan.pull.length, 0);
  assert.equal(plan.conflicts.length, 1);
  assert.equal(plan.conflicts[0].reason, 'both-modified');
});

test('planSync: iki taraf da aynı içeriği değiştirdiyse çakışma yok', () => {
  const base = rec('p1:item:movie:1', { revision: 1 });
  const local = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-02T10:00:00.000Z',
    payload: { title: 'aynı' },
  });
  const remote = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-02T10:00:00.000Z',
    deviceId: 'device-b',
    payload: { title: 'aynı' },
  });
  const plan = planSync({ local: [local], remote: [remote], base: { [base.id]: base } });
  assert.equal(plan.conflicts.length, 0);
  assert.equal(plan.push.length, 0);
  assert.equal(plan.pull.length, 0);
  assert.equal(plan.stats.unchanged, 1);
});

test('planSync: sunucudaki tombstone yerele uygulanır, silinen kayıt geri gelmez', () => {
  const local = rec('p1:item:movie:1', { updatedAt: '2026-11-01T10:00:00.000Z' });
  const remote = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-03T10:00:00.000Z',
    deletedAt: '2026-11-03T10:00:00.000Z',
    payload: null,
  });
  const plan = planSync({ local: [local], remote: [remote] });
  assert.equal(plan.pull.length, 1);
  assert.equal(plan.pull[0].deletedAt, '2026-11-03T10:00:00.000Z');
  assert.equal(plan.push.length, 0);
});

test('planSync: yerelde silinen kayıt tombstone olarak gönderilir', () => {
  const local = rec('p1:item:movie:1', {
    revision: 2,
    deletedAt: '2026-11-03T10:00:00.000Z',
    updatedAt: '2026-11-03T10:00:00.000Z',
    payload: null,
  });
  const remote = rec('p1:item:movie:1');
  const plan = planSync({ local: [local], remote: [remote] });
  assert.equal(plan.push.length, 1);
  assert.ok(plan.push[0].deletedAt);
});

test('planSync: silinmiş kayıt sonradan düzenlendiyse çakışma bildirilir', () => {
  const local = rec('p1:item:movie:1', {
    revision: 3,
    updatedAt: '2026-11-04T10:00:00.000Z',
    payload: { title: 'sonradan düzenlendi' },
  });
  const remote = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-03T10:00:00.000Z',
    deletedAt: '2026-11-03T10:00:00.000Z',
    payload: null,
  });
  const plan = planSync({ local: [local], remote: [remote] });
  assert.equal(plan.conflicts.length, 1);
  assert.equal(plan.conflicts[0].reason, 'deleted-remotely-but-edited-locally');
});

test('planSync: aynı durumda ikinci tur hiçbir iş üretmez (tekrarlanan istek)', () => {
  const base = rec('p1:item:movie:1', { revision: 2 });
  const plan = planSync({
    local: [base],
    remote: [base],
    base: { [base.id]: base },
  });
  assert.equal(plan.push.length, 0);
  assert.equal(plan.pull.length, 0);
  assert.equal(plan.conflicts.length, 0);
});

test('planSync: değişmemiş yerel kayıt sunucu güncellemesiyle çakışmaz', () => {
  const base = rec('p1:item:movie:1', { revision: 1 });
  const remote = rec('p1:item:movie:1', {
    revision: 2,
    updatedAt: '2026-11-05T10:00:00.000Z',
    deviceId: 'device-b',
    payload: { title: 'uzak' },
  });
  const plan = planSync({ local: [base], remote: [remote], base: { [base.id]: base } });
  assert.equal(plan.pull.length, 1);
  assert.equal(plan.push.length, 0);
});

test('resolveConflict: yerel kopya korunursa sürüm artırılarak gönderilir', () => {
  const local = rec('p1:item:movie:1', { revision: 2, payload: { title: 'yerel' } });
  const remote = rec('p1:item:movie:1', { revision: 3, payload: { title: 'uzak' } });
  const result = resolveConflict(
    { id: local.id, reason: 'both-modified', local, remote },
    'keep-local'
  );
  assert.equal(result.push.revision, 4);
  assert.equal(result.pull, null);
});

test('stableStringify: anahtar sırasından bağımsız', () => {
  assert.equal(stableStringify({ b: 1, a: [2, { d: 4, c: 3 }] }), stableStringify({ a: [2, { c: 3, d: 4 }], b: 1 }));
});
