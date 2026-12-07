/**
 * Aşama 7 — Yedekleme/geri yükleme dosya biçimleri (tek kaynak).
 *
 * Arayüz üç biçimi tek pencerede sunar; bu modül hangi biçimin ne işe
 * yaradığını, hangi uzantıların kabul edildiğini ve bir dosyanın gerçekten
 * seçilen biçime uyup uymadığını tek yerden belirler. Böylece "yanlış uzantı",
 * "boş dosya", "bozuk arşiv" kontrolleri arayüz kopyalarına dağılmaz.
 */

import { DEFAULT_MAX_DATA_BYTES } from './limits.ts';

export type BackupFormatId = 'json' | 'csv' | 'xlsx';

/**
 * Excel içe aktarma sınırı: dosya base64 olarak gönderildiği için istek
 * gövdesi ~%33 büyür. 15 MiB, 25 MiB'lık veri sınırının altında güvenli kalır.
 */
export const MAX_EXCEL_IMPORT_BYTES = 15 * 1024 * 1024;

export interface BackupFormatSpec {
  readonly id: BackupFormatId;
  readonly label: string;
  readonly extension: string;
  /** `<input type="file" accept>` değeri. */
  readonly accept: string;
  /** Bu biçimin gerçekten taşıdığı veri kapsamı. */
  readonly dataScope: 'full-backup' | 'table-rows' | 'human-readable';
  readonly supportsImport: boolean;
  readonly description: string;
  /** İçe aktarmada hangi alanların okunduğu (kullanıcıya açıkça gösterilir). */
  readonly importCoverage: string;
}

export const BACKUP_FORMATS: readonly BackupFormatSpec[] = Object.freeze([
  {
    id: 'json',
    label: 'JSON — Tam yedek',
    extension: '.json',
    accept: '.json,application/json',
    dataScope: 'full-backup',
    supportsImport: true,
    description:
      'Tüm profiller, izleme listeleri, tercihler, favori oyuncular, sinema künyesi ve silme işaretleri tek dosyada. Geri yükleme için önerilen biçim.',
    importCoverage:
      'Tüm alanlar: profiller, içerikler, puanlar, ilerleme, tercihler, favori oyuncular, künye, silme işaretleri.',
  },
  {
    id: 'xlsx',
    label: 'Excel — İncelenebilir çalışma kitabı',
    extension: '.xlsx',
    accept: '.xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    dataScope: 'human-readable',
    supportsImport: true,
    description:
      'Poster, yıl, puan, türler ve notlarla sekmeli çalışma kitabı. Excel/LibreOffice ile açılıp düzenlenebilir.',
    importCoverage:
      'Yalnızca üç durum sayfası okunur: İzlenen, İzlenecek, İzleniyor. Sütunlar: Tür (Film/Dizi), İçerik Adı, Yıl, TMDB Puanı, Kişisel Puan, Türler, TMDB ID, Listeye Eklenme Tarihi, Kullanıcı Notu, Son Güncelleme, Medya Anahtarı. Özet, İlgilenmiyorum ve tasteDna sayfaları ile poster görselleri ve biçimlendirme içe aktarılmaz.',
  },
  {
    id: 'csv',
    label: 'CSV — Tablo aktarımı',
    extension: '.csv',
    accept: '.csv,text/csv',
    dataScope: 'table-rows',
    supportsImport: true,
    description:
      'Tek tablo halinde içerik aktarımı (Letterboxd/IMDb uyumlu). İlişkisel verinin tamamını taşıdığı iddia edilmez.',
    importCoverage:
      'İçe aktarmada okunanlar: medya türü, TMDB/IMDb kimliği, başlık, yıl, durum, puan, not ve izleme ilerlemesi. Tercihler, favori oyuncular ve künye taşınmaz.',
  },
]);

export function getBackupFormat(id: BackupFormatId): BackupFormatSpec {
  const found = BACKUP_FORMATS.find((format) => format.id === id);
  if (!found) throw new Error(`Bilinmeyen yedek biçimi: ${id}`);
  return found;
}

/** Dosya adından biçim çıkarır; bilinmeyen uzantıda `null`. */
export function formatFromFileName(fileName: string): BackupFormatId | null {
  const lower = String(fileName || '').trim().toLowerCase();
  if (lower.endsWith('.json')) return 'json';
  if (lower.endsWith('.csv')) return 'csv';
  if (lower.endsWith('.xlsx')) return 'xlsx';
  // .xls (eski ikili biçim) desteklenmez: ayrıştırıcı yalnızca OOXML okur.
  return null;
}

export type BackupFileValidation =
  | { readonly ok: true; readonly format: BackupFormatId }
  | { readonly ok: false; readonly code: BackupFileErrorCode; readonly error: string };

export type BackupFileErrorCode =
  | 'empty_file'
  | 'too_large'
  | 'unknown_extension'
  | 'format_mismatch'
  | 'not_xlsx_archive'
  | 'not_json'
  | 'binary_csv';

export interface ValidateBackupFileInput {
  readonly name: string;
  readonly size: number;
  /** Seçilen biçim (arayüzdeki seçim). Dosya uzantısıyla eşleşmelidir. */
  readonly expectedFormat?: BackupFormatId;
  /** Dosyanın ilk baytları (mümkünse). */
  readonly headBytes?: Uint8Array | null;
  /** JSON/CSV için ilk birkaç KB metin. */
  readonly textSample?: string | null;
  readonly maxBytes?: number;
}

const ZIP_MAGIC = [0x50, 0x4b, 0x03, 0x04];

export function looksLikeZipArchive(bytes: Uint8Array | null | undefined): boolean {
  if (!bytes || bytes.length < 4) return false;
  return ZIP_MAGIC.every((value, index) => bytes[index] === value);
}

/** Bir dosyanın boyut/uzantı/imza açısından yedek olarak kabul edilip edilmediği. */
export function validateBackupFile(input: ValidateBackupFileInput): BackupFileValidation {
  const maxBytes = input.maxBytes ?? DEFAULT_MAX_DATA_BYTES;
  const size = Number(input.size);
  if (!Number.isFinite(size) || size <= 0) {
    return { ok: false, code: 'empty_file', error: 'Seçilen dosya boş.' };
  }
  if (size > maxBytes) {
    return {
      ok: false,
      code: 'too_large',
      error: `Dosya izin verilen sınırı (${Math.round(maxBytes / (1024 * 1024))} MB) aşıyor.`,
    };
  }

  const detected = formatFromFileName(input.name);
  if (!detected) {
    return {
      ok: false,
      code: 'unknown_extension',
      error: 'Desteklenmeyen dosya uzantısı. Yalnızca .json, .csv ve .xlsx kabul edilir.',
    };
  }
  if (input.expectedFormat && detected !== input.expectedFormat) {
    return {
      ok: false,
      code: 'format_mismatch',
      error: `Seçilen biçim (${getBackupFormat(input.expectedFormat).extension}) ile dosya uzantısı (${getBackupFormat(detected).extension}) uyuşmuyor.`,
    };
  }

  if (detected === 'xlsx' && input.headBytes && !looksLikeZipArchive(input.headBytes)) {
    return {
      ok: false,
      code: 'not_xlsx_archive',
      error: 'Dosya geçerli bir Excel (.xlsx) arşivi değil. Eski .xls biçimi desteklenmez.',
    };
  }

  const sample = typeof input.textSample === 'string' ? input.textSample : null;
  if (detected === 'json' && sample !== null) {
    const trimmed = sample.replace(/^\uFEFF/, '').trimStart();
    if (trimmed && !trimmed.startsWith('{') && !trimmed.startsWith('[')) {
      return {
        ok: false,
        code: 'not_json',
        error: 'Dosya JSON biçiminde değil (ilk karakter { veya [ olmalı).',
      };
    }
  }
  if (detected === 'csv' && sample !== null && sample.includes('\u0000')) {
    return {
      ok: false,
      code: 'binary_csv',
      error: 'CSV dosyası ikili veri içeriyor; metin tabanlı bir CSV seçin.',
    };
  }

  return { ok: true, format: detected };
}

/** İndirilen dosya adı: marka + biçim + tarih (+ profil kimliği). */
export function buildBackupDownloadName(
  format: BackupFormatId,
  options: { readonly nowIso?: string; readonly profileId?: string; readonly scope?: 'backup' | 'export' } = {}
): string {
  const nowIso = options.nowIso ?? new Date().toISOString();
  const date = nowIso.slice(0, 10);
  const scope = options.scope ?? 'backup';
  const profile = String(options.profileId || '')
    .replace(/[^A-Za-z0-9_-]/g, '')
    .slice(0, 32);
  const parts = ['cinethos', scope];
  if (profile) parts.push(profile);
  parts.push(date);
  return `${parts.join('-')}${getBackupFormat(format).extension}`;
}
