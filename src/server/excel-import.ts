/**
 * Aşama 7 — Excel (.xlsx) yedeğini içe aktarma ayrıştırıcısı.
 *
 * Dışa aktarılan çalışma kitabıyla aynı sayfa/başlık düzenini okur
 * (`Özet`, `İzlenen`, `İzlenecek`, `İzleniyor`, `İlgilenmiyorum`).
 * Ayrıştırma **hiçbir veriyi yazmaz**; yalnızca önizleme için kayıt listesi
 * üretir. Uygulama adımı kullanıcı onayından sonra mevcut içe aktarma
 * akışıyla yapılır.
 *
 * Güvenlik: yalnızca gerçek OOXML arşivi kabul edilir (ZIP imzası), dosya
 * boyutu ve satır sayısı sınırlıdır, her satır tek tek doğrulanır ve hatalı
 * satırlar atlanır (bozuk bir satır tüm dosyayı düşürmez).
 */

import ExcelJS from 'exceljs';
import { normalizeSavedItem } from '../core/cinetrack-core.ts';
import type { SavedItem } from '../core/media/types.ts';

export const EXCEL_SHEET_STATUS: Readonly<Record<string, SavedItem['status']>> = Object.freeze({
  İzlenen: 'completed',
  İzlenecek: 'watchlist',
  İzleniyor: 'watching',
});

/** Okunabilecek en fazla veri satırı (bellek sınırı). */
export const MAX_EXCEL_IMPORT_ROWS = 50_000;

export interface ExcelSheetSummary {
  readonly sheet: string;
  readonly status: SavedItem['status'];
  readonly rowsRead: number;
  readonly imported: number;
  readonly skipped: number;
}

export interface ExcelImportParseResult {
  readonly items: SavedItem[];
  readonly sheets: ExcelSheetSummary[];
  readonly skippedRows: number;
  readonly warnings: string[];
}

export class ExcelImportError extends Error {
  readonly code: string;
  constructor(code: string, message: string) {
    super(message);
    this.name = 'ExcelImportError';
    this.code = code;
  }
}

const ZIP_MAGIC = [0x50, 0x4b, 0x03, 0x04];

export function isZipArchive(buffer: Buffer): boolean {
  if (!buffer || buffer.length < 4) return false;
  return ZIP_MAGIC.every((value, index) => buffer[index] === value);
}

function cellText(value: ExcelJS.CellValue): string {
  if (value === null || value === undefined) return '';
  if (typeof value === 'string') return value.trim();
  if (typeof value === 'number' || typeof value === 'boolean') return String(value);
  if (value instanceof Date) return value.toISOString();
  if (typeof value === 'object') {
    const record = value as unknown as Record<string, unknown>;
    if (typeof record.text === 'string') return record.text.trim();
    if (Array.isArray(record.richText)) {
      return record.richText
        .map((part) => (typeof (part as { text?: unknown }).text === 'string' ? (part as { text: string }).text : ''))
        .join('')
        .trim();
    }
    if (typeof record.result !== 'undefined') return cellText(record.result as ExcelJS.CellValue);
    if (typeof record.hyperlink === 'string' && typeof record.text === 'string') return record.text;
  }
  return '';
}

function cellNumber(value: ExcelJS.CellValue): number | null {
  const text = cellText(value).replace(',', '.');
  if (!text) return null;
  const parsed = Number(text.replace(/[^0-9.+-]/g, ''));
  return Number.isFinite(parsed) ? parsed : null;
}

/** 'FİLM' / 'DİZİ' (veya movie/tv) → medya türü. */
export function parseMediaTypeLabel(raw: string): 'movie' | 'tv' | null {
  // Türkçe 'İ'.toLowerCase() birleşik nokta üretir (i + U+0307); bu yüzden
  // aksan işaretleri ayrıştırılıp atılır, aksi halde 'FİLM' eşleşmez.
  const value = String(raw || '')
    .trim()
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
  if (!value) return null;
  if (value.includes('dizi') || value.includes('tv') || value.includes('series')) return 'tv';
  if (value.includes('film') || value.includes('movie')) return 'movie';
  return null;
}

/** 'movie:603' / 'tv-1399' gibi medya anahtarından tür + kimlik. */
export function parseMediaKeyValue(raw: string): { mediaType: 'movie' | 'tv'; id: string } | null {
  const match = String(raw || '').trim().match(/^(movie|tv)\s*[:\-_/]\s*(.+)$/i);
  if (!match) return null;
  const mediaType = match[1].toLowerCase() === 'tv' ? 'tv' : 'movie';
  const id = match[2].trim();
  if (!id) return null;
  return { mediaType, id };
}

/** Tarih hücresini ISO'ya çevirir; çözümlenemezse null. */
export function parseDateCell(value: ExcelJS.CellValue): string | null {
  if (value instanceof Date && !Number.isNaN(value.getTime())) return value.toISOString();
  const text = cellText(value);
  if (!text) return null;
  const direct = new Date(text);
  if (!Number.isNaN(direct.getTime()) && /\d{4}/.test(text)) return direct.toISOString();
  // GG.AA.YYYY / GG/AA/YYYY
  const match = text.match(/^(\d{1,2})[./](\d{1,2})[./](\d{4})$/);
  if (match) {
    const [, day, month, year] = match;
    const parsed = new Date(Date.UTC(Number(year), Number(month) - 1, Number(day)));
    if (!Number.isNaN(parsed.getTime())) return parsed.toISOString();
  }
  return null;
}

function findHeaderRow(sheet: ExcelJS.Worksheet): { rowNumber: number; columns: Map<string, number> } | null {
  const maxScan = Math.min(12, Math.max(1, sheet.rowCount));
  for (let rowNumber = 1; rowNumber <= maxScan; rowNumber += 1) {
    const row = sheet.getRow(rowNumber);
    const columns = new Map<string, number>();
    row.eachCell({ includeEmpty: false }, (cell, colNumber) => {
      const label = cellText(cell.value);
      if (label) columns.set(label.toLocaleLowerCase('tr-TR'), colNumber);
    });
    const hasTitle = columns.has('i̇çerik adı') || columns.has('içerik adı') || columns.has('içerik');
    const hasKey = columns.has('medya anahtarı');
    const hasId = columns.has('tmdb id');
    if (hasTitle && (hasKey || hasId)) {
      return { rowNumber, columns };
    }
  }
  return null;
}

function readRow(
  row: ExcelJS.Row,
  columns: Map<string, number>,
  status: SavedItem['status']
): SavedItem | null {
  const at = (label: string): ExcelJS.CellValue => {
    const col = columns.get(label.toLocaleLowerCase('tr-TR'));
    return col ? row.getCell(col).value : null;
  };

  const title = cellText(at('İçerik Adı')) || cellText(at('İçerik'));
  if (!title) return null;

  const keyText = cellText(at('Medya Anahtarı'));
  const parsedKey = parseMediaKeyValue(keyText);
  const typeLabel = cellText(at('Tür'));
  const mediaType = parsedKey?.mediaType ?? parseMediaTypeLabel(typeLabel);
  if (!mediaType) return null;

  const tmdbIdNumber = cellNumber(at('TMDB ID'));
  const id = parsedKey?.id ?? (tmdbIdNumber !== null ? String(Math.trunc(tmdbIdNumber)) : '');
  if (!id) return null;

  const yearNumber = cellNumber(at('Yıl'));
  const ratingNumber = cellNumber(at('TMDB Puanı'));
  const personalRating = cellNumber(at('Kişisel Puan'));
  const genresText = cellText(at('Türler / Kategoriler'));
  const overview = cellText(at('Kullanıcı Notu'));
  const addedAt = parseDateCell(at('Listeye Eklenme Tarihi'));
  const updatedAt = parseDateCell(at('Son Güncelleme'));

  const year = yearNumber && yearNumber >= 1870 && yearNumber <= 2200 ? Math.trunc(yearNumber) : null;

  const candidate: Record<string, unknown> = {
    id,
    media_type: mediaType,
    title,
    ...(mediaType === 'tv'
      ? { name: title, ...(year ? { first_air_date: `${year}-01-01` } : {}) }
      : { ...(year ? { release_date: `${year}-01-01` } : {}) }),
    vote_average: ratingNumber !== null ? Math.min(10, Math.max(0, ratingNumber)) : 0,
    vote_count: 0,
    popularity: 0,
    genre_ids: [],
    ...(genresText
      ? { genres: genresText.split(/[,;/]/).map((entry) => entry.trim()).filter(Boolean) }
      : {}),
    status,
    personal_rating:
      personalRating !== null && personalRating >= 1 && personalRating <= 10
        ? Math.round(personalRating)
        : '',
    ...(overview ? { overview } : {}),
    ...(addedAt ? { addedAt } : {}),
    ...(updatedAt ? { updatedAt } : {}),
  };

  return normalizeSavedItem(candidate);
}

/**
 * Çalışma kitabını ayrıştırır. Yinelenen kayıtlar (aynı medya anahtarı) tek
 * kez döndürülür; ilk görülen durum korunur.
 */
export async function parseExcelBackupBuffer(buffer: Buffer): Promise<ExcelImportParseResult> {
  if (!Buffer.isBuffer(buffer) || buffer.length === 0) {
    throw new ExcelImportError('empty_file', 'Excel dosyası boş.');
  }
  if (!isZipArchive(buffer)) {
    throw new ExcelImportError(
      'not_xlsx_archive',
      'Dosya geçerli bir Excel (.xlsx) arşivi değil. Eski .xls biçimi desteklenmez.'
    );
  }

  const workbook = new ExcelJS.Workbook();
  try {
    await workbook.xlsx.load(buffer as unknown as ArrayBuffer);
  } catch {
    throw new ExcelImportError('corrupt_workbook', 'Excel çalışma kitabı okunamadı (dosya bozuk olabilir).');
  }

  const warnings: string[] = [];
  const sheets: ExcelSheetSummary[] = [];
  const items: SavedItem[] = [];
  const seen = new Set<string>();
  let skippedRows = 0;
  let totalRows = 0;

  for (const [sheetName, status] of Object.entries(EXCEL_SHEET_STATUS)) {
    const sheet = workbook.getWorksheet(sheetName);
    if (!sheet) {
      warnings.push(`'${sheetName}' sayfası bulunamadı; atlandı.`);
      continue;
    }
    const header = findHeaderRow(sheet);
    if (!header) {
      warnings.push(`'${sheetName}' sayfasında başlık satırı bulunamadı; atlandı.`);
      continue;
    }

    let imported = 0;
    let skipped = 0;
    for (let rowNumber = header.rowNumber + 1; rowNumber <= sheet.rowCount; rowNumber += 1) {
      if (totalRows >= MAX_EXCEL_IMPORT_ROWS) {
        warnings.push(
          `Satır sınırı (${MAX_EXCEL_IMPORT_ROWS}) aşıldı; kalan satırlar okunmadı.`
        );
        break;
      }
      totalRows += 1;
      const row = sheet.getRow(rowNumber);
      let item: SavedItem | null = null;
      try {
        item = readRow(row, header.columns, status);
      } catch {
        item = null;
      }
      if (!item) {
        const hasAny = row.values && Array.isArray(row.values) && row.values.some((value) => cellText(value as ExcelJS.CellValue));
        if (hasAny) {
          skipped += 1;
          skippedRows += 1;
        }
        continue;
      }
      const dedupeKey = `${item.media_type}:${String(item.id)}`;
      if (seen.has(dedupeKey)) {
        skipped += 1;
        continue;
      }
      seen.add(dedupeKey);
      items.push(item);
      imported += 1;
    }

    sheets.push({
      sheet: sheetName,
      status,
      rowsRead: Math.max(0, sheet.rowCount - header.rowNumber),
      imported,
      skipped,
    });
  }

  if (sheets.length === 0) {
    throw new ExcelImportError(
      'no_supported_sheet',
      'Çalışma kitabında desteklenen sayfa (İzlenen, İzlenecek, İzleniyor) bulunamadı.'
    );
  }

  return { items, sheets, skippedRows, warnings };
}
