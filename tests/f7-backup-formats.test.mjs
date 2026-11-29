import test from 'node:test';
import assert from 'node:assert/strict';

import {
  BACKUP_FORMATS,
  MAX_EXCEL_IMPORT_BYTES,
  buildBackupDownloadName,
  formatFromFileName,
  getBackupFormat,
  looksLikeZipArchive,
  validateBackupFile,
} from '../src/core/backup-file.ts';

test('BACKUP_FORMATS: JSON/Excel/CSV tek listede tanımlı', () => {
  assert.deepEqual(
    BACKUP_FORMATS.map((format) => format.id),
    ['json', 'xlsx', 'csv']
  );
  for (const format of BACKUP_FORMATS) {
    assert.ok(format.label);
    assert.ok(format.accept.includes(format.extension));
    assert.equal(format.supportsImport, true);
    assert.ok(format.importCoverage.length > 20);
  }
});

test('formatFromFileName: uzantıya göre biçim, .xls desteklenmez', () => {
  assert.equal(formatFromFileName('yedek.JSON'), 'json');
  assert.equal(formatFromFileName('liste.csv'), 'csv');
  assert.equal(formatFromFileName('arsiv.xlsx'), 'xlsx');
  assert.equal(formatFromFileName('eski.xls'), null);
  assert.equal(formatFromFileName('dosya.zip'), null);
});

test('validateBackupFile: boş dosya reddedilir', () => {
  const result = validateBackupFile({ name: 'yedek.json', size: 0 });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'empty_file');
});

test('validateBackupFile: sınırı aşan dosya reddedilir', () => {
  const result = validateBackupFile({ name: 'yedek.json', size: 30 * 1024 * 1024 });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'too_large');
});

test('validateBackupFile: bilinmeyen uzantı reddedilir', () => {
  const result = validateBackupFile({ name: 'yedek.txt', size: 10 });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'unknown_extension');
});

test('validateBackupFile: seçilen biçim ile uzantı uyuşmazsa reddedilir', () => {
  const result = validateBackupFile({ name: 'yedek.csv', size: 10, expectedFormat: 'json' });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'format_mismatch');
});

test('validateBackupFile: .xlsx uzantılı ama arşiv olmayan dosya reddedilir', () => {
  const bytes = new Uint8Array([0x3c, 0x68, 0x74, 0x6d]); // "<htm"
  const result = validateBackupFile({
    name: 'yedek.xlsx',
    size: 100,
    expectedFormat: 'xlsx',
    headBytes: bytes,
  });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'not_xlsx_archive');
});

test('validateBackupFile: gerçek ZIP imzası taşıyan .xlsx kabul edilir', () => {
  const bytes = new Uint8Array([0x50, 0x4b, 0x03, 0x04, 0x14, 0x00]);
  assert.equal(looksLikeZipArchive(bytes), true);
  const result = validateBackupFile({
    name: 'yedek.xlsx',
    size: 2048,
    expectedFormat: 'xlsx',
    headBytes: bytes,
    maxBytes: MAX_EXCEL_IMPORT_BYTES,
  });
  assert.deepEqual(result, { ok: true, format: 'xlsx' });
});

test('validateBackupFile: JSON olmayan .json dosyası reddedilir', () => {
  const result = validateBackupFile({
    name: 'yedek.json',
    size: 20,
    textSample: '<html></html>',
  });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'not_json');
});

test('validateBackupFile: BOM içeren JSON kabul edilir', () => {
  const result = validateBackupFile({
    name: 'yedek.json',
    size: 20,
    textSample: '\uFEFF{"version":4}',
  });
  assert.deepEqual(result, { ok: true, format: 'json' });
});

test('validateBackupFile: ikili veri içeren CSV reddedilir', () => {
  const result = validateBackupFile({
    name: 'liste.csv',
    size: 20,
    textSample: 'title\u0000name',
  });
  assert.equal(result.ok, false);
  assert.equal(result.code, 'binary_csv');
});

test('buildBackupDownloadName: biçim uzantısı ve güvenli profil kimliği', () => {
  const name = buildBackupDownloadName('xlsx', {
    nowIso: '2026-11-28T12:00:00.000Z',
    profileId: 'profil/../1',
  });
  assert.match(name, /^cinethos-backup-profil1-2026-11-28\.xlsx$/);
  assert.equal(
    buildBackupDownloadName('json', { nowIso: '2026-11-28T12:00:00.000Z' }),
    'cinethos-backup-2026-11-28.json'
  );
});

test('getBackupFormat: bilinmeyen kimlik hata verir', () => {
  assert.throws(() => getBackupFormat('pdf'), /Bilinmeyen yedek biçimi/);
});
