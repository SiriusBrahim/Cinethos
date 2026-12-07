import test from 'node:test';
import assert from 'node:assert/strict';
import ExcelJS from 'exceljs';

import {
  MAX_EXCEL_IMPORT_ROWS,
  ExcelImportError,
  isZipArchive,
  parseExcelBackupBuffer,
  parseMediaKeyValue,
  parseMediaTypeLabel,
} from '../src/server/excel-import.ts';

const HEADERS = [
  'Poster',
  'Tür',
  'İçerik Adı',
  'Yıl',
  'TMDB Puanı',
  'Kişisel Puan',
  'Türler / Kategoriler',
  'TMDB ID',
  'Listeye Eklenme Tarihi',
  'Kullanıcı Notu',
  'Son Güncelleme',
  'Süre / İlerleme',
  'Medya Anahtarı',
];

async function buildWorkbook(sheets) {
  const workbook = new ExcelJS.Workbook();
  for (const [name, rows] of Object.entries(sheets)) {
    const sheet = workbook.addWorksheet(name);
    sheet.getRow(1).getCell(1).value = `${name} listesi`;
    const header = sheet.getRow(4);
    HEADERS.forEach((label, index) => {
      header.getCell(index + 1).value = label;
    });
    rows.forEach((row, rowIndex) => {
      const target = sheet.getRow(5 + rowIndex);
      Object.entries(row).forEach(([columnIndex, value]) => {
        target.getCell(Number(columnIndex)).value = value;
      });
    });
  }
  return Buffer.from(await workbook.xlsx.writeBuffer());
}

test('parseMediaTypeLabel: Türkçe ve İngilizce etiketleri tanır', () => {
  assert.equal(parseMediaTypeLabel('FİLM'), 'movie');
  assert.equal(parseMediaTypeLabel('DİZİ'), 'tv');
  assert.equal(parseMediaTypeLabel('movie'), 'movie');
  assert.equal(parseMediaTypeLabel('tv'), 'tv');
  assert.equal(parseMediaTypeLabel('belgesel'), null);
  assert.equal(parseMediaTypeLabel(''), null);
});

test('parseMediaKeyValue: medya anahtarını çözer', () => {
  assert.deepEqual(parseMediaKeyValue('movie:603'), { mediaType: 'movie', id: '603' });
  assert.deepEqual(parseMediaKeyValue('tv-1399'), { mediaType: 'tv', id: '1399' });
  assert.equal(parseMediaKeyValue('603'), null);
  assert.equal(parseMediaKeyValue('movie:'), null);
});

test('parseExcelBackupBuffer: sayfalardaki satırları doğru durumla okur', async () => {
  const buffer = await buildWorkbook({
    İzlenen: [
      {
        2: 'FİLM',
        3: 'The Matrix',
        4: 1999,
        5: 8.2,
        6: 9,
        7: 'Aksiyon, Bilim Kurgu',
        8: 603,
        10: 'Klasik',
        13: 'movie:603',
      },
    ],
    İzlenecek: [
      {
        2: 'DİZİ',
        3: 'The Wire',
        4: 2002,
        5: 8.6,
        8: 1438,
        13: 'tv:1438',
      },
    ],
  });

  const result = await parseExcelBackupBuffer(buffer);
  assert.equal(result.items.length, 2);
  const matrix = result.items.find((item) => item.id === 603 || item.id === '603');
  assert.ok(matrix);
  assert.equal(matrix.media_type, 'movie');
  assert.equal(matrix.status, 'completed');
  assert.equal(matrix.personal_rating, 9);
  assert.equal(matrix.title, 'The Matrix');

  const wire = result.items.find((item) => String(item.id) === '1438');
  assert.ok(wire);
  assert.equal(wire.media_type, 'tv');
  assert.equal(wire.status, 'watchlist');

  assert.deepEqual(
    result.sheets.map((sheet) => sheet.sheet),
    ['İzlenen', 'İzlenecek']
  );
});

test('parseExcelBackupBuffer: aynı kayıt iki sayfada varsa tek kez alınır', async () => {
  const buffer = await buildWorkbook({
    İzlenen: [{ 2: 'FİLM', 3: 'Aynı', 8: 42, 13: 'movie:42' }],
    İzleniyor: [{ 2: 'FİLM', 3: 'Aynı', 8: 42, 13: 'movie:42' }],
  });
  const result = await parseExcelBackupBuffer(buffer);
  assert.equal(result.items.length, 1);
  assert.equal(result.items[0].status, 'completed');
});

test('parseExcelBackupBuffer: çok bozuk satırlar atlanır, geçerli satır korunur', async () => {
  const buffer = await buildWorkbook({
    İzlenen: [
      { 3: 'Kimliksiz kayıt' },
      { 2: 'FİLM', 3: 'Geçerli', 8: 7, 13: 'movie:7' },
    ],
  });
  const result = await parseExcelBackupBuffer(buffer);
  assert.equal(result.items.length, 1);
  assert.equal(result.skippedRows, 1);
});

test('parseExcelBackupBuffer: desteklenen sayfa yoksa hata verir', async () => {
  const workbook = new ExcelJS.Workbook();
  const sheet = workbook.addWorksheet('Başka');
  sheet.getRow(1).getCell(1).value = 'x';
  const buffer = Buffer.from(await workbook.xlsx.writeBuffer());
  await assert.rejects(
    () => parseExcelBackupBuffer(buffer),
    (error) => error instanceof ExcelImportError && error.code === 'no_supported_sheet'
  );
});

test('parseExcelBackupBuffer: eksik sayfa uyarı olarak raporlanır', async () => {
  const buffer = await buildWorkbook({ İzlenen: [{ 2: 'FİLM', 3: 'Tek', 8: 1, 13: 'movie:1' }] });
  const result = await parseExcelBackupBuffer(buffer);
  assert.ok(result.warnings.some((warning) => warning.includes('İzlenecek')));
});

test('parseExcelBackupBuffer: ZIP imzası olmayan dosya reddedilir', async () => {
  const buffer = Buffer.from('<html>bu bir excel degil</html>', 'utf8');
  assert.equal(isZipArchive(buffer), false);
  await assert.rejects(
    () => parseExcelBackupBuffer(buffer),
    (error) => error instanceof ExcelImportError && error.code === 'not_xlsx_archive'
  );
});

test('parseExcelBackupBuffer: boş dosya reddedilir', async () => {
  await assert.rejects(
    () => parseExcelBackupBuffer(Buffer.alloc(0)),
    (error) => error instanceof ExcelImportError && error.code === 'empty_file'
  );
});

test('parseExcelBackupBuffer: satır sınırı tanımlı ve makul', () => {
  assert.equal(MAX_EXCEL_IMPORT_ROWS, 50_000);
});
