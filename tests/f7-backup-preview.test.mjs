import test from 'node:test';
import assert from 'node:assert/strict';

import { mediaKeyForItem, summarizeBackupApply } from '../src/app/backup-preview.ts';

function item(overrides = {}) {
  return {
    id: 603,
    media_type: 'movie',
    title: 'The Matrix',
    vote_average: 8.2,
    vote_count: 100,
    popularity: 5,
    genre_ids: [28],
    status: 'completed',
    personal_rating: 9,
    ...overrides,
  };
}

test('summarizeBackupApply: boş mevcut listeye tüm kayıtlar eklenir', () => {
  const preview = summarizeBackupApply({ current: [], incoming: [item(), item({ id: 604 })], mode: 'merge' });
  assert.equal(preview.added, 2);
  assert.equal(preview.updated, 0);
  assert.equal(preview.removed, 0);
  assert.equal(preview.incomingTotal, 2);
  assert.equal(preview.currentTotal, 0);
});

test('summarizeBackupApply: aynı içerik "değişmeyecek" sayılır', () => {
  const preview = summarizeBackupApply({ current: [item()], incoming: [item()], mode: 'merge' });
  assert.equal(preview.unchanged, 1);
  assert.equal(preview.added, 0);
  assert.equal(preview.updated, 0);
});

test('summarizeBackupApply: puan değişikliği güncelleme sayılır', () => {
  const preview = summarizeBackupApply({
    current: [item()],
    incoming: [item({ personal_rating: 10 })],
    mode: 'merge',
  });
  assert.equal(preview.updated, 1);
});

test('summarizeBackupApply: merge modunda hiçbir kayıt kaldırılmaz', () => {
  const preview = summarizeBackupApply({
    current: [item(), item({ id: 604 })],
    incoming: [item()],
    mode: 'merge',
  });
  assert.equal(preview.removed, 0);
});

test('summarizeBackupApply: overwrite modunda dosyada olmayan kayıt kaldırılır', () => {
  const preview = summarizeBackupApply({
    current: [item(), item({ id: 604 })],
    incoming: [item()],
    mode: 'overwrite',
  });
  assert.equal(preview.removed, 1);
});

test('summarizeBackupApply: geçersiz kayıtlar sayılır, uygulanmaz', () => {
  const preview = summarizeBackupApply({
    current: [],
    incoming: [item(), { id: null, media_type: 'movie' }, { id: 5, media_type: 'book' }, null],
    mode: 'merge',
  });
  assert.equal(preview.added, 1);
  assert.equal(preview.incomingInvalid, 3);
});

test('summarizeBackupApply: film ve dizi aynı sayısal kimlikte ayrı kayıttır', () => {
  const preview = summarizeBackupApply({
    current: [item({ id: 100, media_type: 'movie' })],
    incoming: [item({ id: 100, media_type: 'tv', title: 'Dizi' })],
    mode: 'merge',
  });
  assert.equal(preview.added, 1);
  assert.equal(preview.updated, 0);
});

test('mediaKeyForItem: geçersiz kayıtta çöker değil, anahtar üretir', () => {
  assert.equal(mediaKeyForItem({ media_type: 'movie', id: 603 }), 'movie:603');
  assert.equal(mediaKeyForItem({}), 'movie:');
});

test('summarizeBackupApply: girdi listelerini değiştirmez', () => {
  const current = [item()];
  const incoming = [item({ personal_rating: 1 })];
  const currentCopy = JSON.parse(JSON.stringify(current));
  const incomingCopy = JSON.parse(JSON.stringify(incoming));
  summarizeBackupApply({ current, incoming, mode: 'overwrite' });
  assert.deepEqual(current, currentCopy);
  assert.deepEqual(incoming, incomingCopy);
});
