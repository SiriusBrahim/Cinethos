/**
 * Aşama 7.1 — Bulut oturumu ve senkronizasyon görüntüsünün kalıcılığı.
 *
 * Oturum belirteçleri yalnızca cihazın kendi deposunda tutulur (localStorage);
 * loglanmaz, hata mesajlarına eklenmez ve dışa aktarılan yedeklere yazılmaz.
 * `base` görüntüsü, çakışma planlayıcısının "ne değişti" kararını verebilmesi
 * için son başarılı turun sunucu kopyasını saklar.
 */

import type { CloudRecord, CloudSession } from './types.ts';

export const CLOUD_STATE_KEY = 'cinethos.cloud.state.v1';
export const CLOUD_DEVICE_KEY = 'cinethos.cloud.device.v1';

/** localStorage ile uyumlu en küçük depo sözleşmesi (testlerde enjekte edilir). */
export interface CloudStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export interface StoredCloudState {
  readonly session: CloudSession | null;
  readonly base: Readonly<Record<string, CloudRecord>>;
  readonly lastSyncAt: string | null;
  /** Son tur gönderilemediyse (çevrimdışı/5xx) dolu kalır. */
  readonly pendingSince: string | null;
}

/** localStorage'da tutulacak en fazla kayıt (kota koruması). */
export const MAX_STORED_BASE_RECORDS = 4000;

export const EMPTY_CLOUD_STATE: StoredCloudState = Object.freeze({
  session: null,
  base: {},
  lastSyncAt: null,
  pendingSince: null,
});

function isSession(value: unknown): value is CloudSession {
  if (!value || typeof value !== 'object') return false;
  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.userId === 'string' &&
    candidate.userId.length > 0 &&
    typeof candidate.accessToken === 'string' &&
    candidate.accessToken.length > 0 &&
    typeof candidate.refreshToken === 'string' &&
    typeof candidate.expiresAt === 'number' &&
    Number.isFinite(candidate.expiresAt)
  );
}

function isRecord(value: unknown): value is CloudRecord {
  if (!value || typeof value !== 'object') return false;
  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.id === 'string' &&
    candidate.id.length > 0 &&
    typeof candidate.profileId === 'string' &&
    (candidate.kind === 'profile' || candidate.kind === 'item') &&
    typeof candidate.key === 'string' &&
    typeof candidate.revision === 'number'
  );
}

/** Depodaki kayıt sayısını sınırlar; en eski güncellemeler önce düşer. */
export function pruneBase(
  base: Readonly<Record<string, CloudRecord>>,
  limit = MAX_STORED_BASE_RECORDS
): Record<string, CloudRecord> {
  const entries = Object.entries(base);
  if (entries.length <= limit) return { ...base };
  entries.sort((a, b) => (b[1].updatedAt || '').localeCompare(a[1].updatedAt || ''));
  return Object.fromEntries(entries.slice(0, limit));
}

/** Depodan durumu okur; bozuk/eksik alanlar güvenli varsayılanlara düşer. */
export function readCloudState(storage: CloudStorage): StoredCloudState {
  let raw: string | null = null;
  try {
    raw = storage.getItem(CLOUD_STATE_KEY);
  } catch {
    return EMPTY_CLOUD_STATE;
  }
  if (!raw) return EMPTY_CLOUD_STATE;

  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    return EMPTY_CLOUD_STATE;
  }
  if (!parsed || typeof parsed !== 'object') return EMPTY_CLOUD_STATE;

  const candidate = parsed as Record<string, unknown>;
  const session = isSession(candidate.session) ? candidate.session : null;
  const rawBase =
    candidate.base && typeof candidate.base === 'object'
      ? (candidate.base as Record<string, unknown>)
      : {};
  const base: Record<string, CloudRecord> = {};
  for (const [id, record] of Object.entries(rawBase)) {
    if (isRecord(record) && record.id === id) base[id] = record;
  }

  return {
    session,
    base: pruneBase(base),
    lastSyncAt:
      typeof candidate.lastSyncAt === 'string' && candidate.lastSyncAt
        ? candidate.lastSyncAt
        : null,
    pendingSince:
      typeof candidate.pendingSince === 'string' && candidate.pendingSince
        ? candidate.pendingSince
        : null,
  };
}

/** Durumu yazar. Kota hatasında `false` döner (çağıran kullanıcıya bildirir). */
export function writeCloudState(storage: CloudStorage, state: StoredCloudState): boolean {
  try {
    storage.setItem(
      CLOUD_STATE_KEY,
      JSON.stringify({
        session: state.session,
        base: pruneBase(state.base),
        lastSyncAt: state.lastSyncAt,
        pendingSince: state.pendingSince,
      })
    );
    return true;
  } catch {
    return false;
  }
}

/** Çıkış: oturum ve görüntü silinir (cihaz kimliği korunur). */
export function clearCloudState(storage: CloudStorage): void {
  try {
    storage.removeItem(CLOUD_STATE_KEY);
  } catch {
    /* depo kapalıysa yapılacak bir şey yok */
  }
}

/**
 * Cihaz kimliği: çakışma raporlarında hangi cihazın yazdığını gösterir.
 * Rastgelelik enjekte edilebilir; testler deterministik çalışır.
 */
export function getOrCreateDeviceId(
  storage: CloudStorage,
  random: () => number = Math.random
): string {
  try {
    const existing = storage.getItem(CLOUD_DEVICE_KEY);
    if (existing && /^[A-Za-z0-9_-]{6,64}$/.test(existing)) return existing;
    const generated = `dev-${Math.floor(random() * 0xffffffff).toString(36)}${Date.now().toString(36)}`;
    storage.setItem(CLOUD_DEVICE_KEY, generated);
    return generated;
  } catch {
    return `dev-memory-${Date.now().toString(36)}`;
  }
}
