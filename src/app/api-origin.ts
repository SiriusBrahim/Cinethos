/**
 * Aşama 7.2 — Sunucu (API) origin çözümlemesi.
 *
 * Masaüstü/tarayıcı sürümünde `/api/...` aynı origin'e gider. Android APK'da
 * varlıklar `https://localhost` üzerinden yüklenir; göreli istekler sunucuya
 * ulaşmaz. Bu yüzden origin üç kaynaktan çözülür (öncelik sırası):
 *
 *   1. `globalThis.__CINETHOS_API_ORIGIN__` (dağıtım/otomasyon),
 *   2. cihazda saklanan ayar (`Ayarlar → Sunucu adresi`),
 *   3. derleme zamanı `VITE_API_ORIGIN`.
 *
 * Yalnızca HTTPS (yerel geliştirme için http + loopback) kabul edilir; kimlik
 * bilgisi içeren, yol/sorgu taşıyan veya farklı şemalı adresler reddedilir.
 */

export const API_ORIGIN_STORAGE_KEY = 'cinethos.api.origin.v1';
export const CLOUD_CONNECT_HINT =
  'Sunucu adresi https:// ile başlamalı (yerel geliştirme için http://localhost kabul edilir).';

function isLoopbackHost(hostname: string): boolean {
  return hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '[::1]';
}

/** Geçerliyse normalize edilmiş origin, değilse boş dize. */
export function normalizeApiOrigin(raw: unknown): string {
  const trimmed = String(raw ?? '').trim().replace(/\/+$/, '');
  if (!trimmed) return '';
  let parsed: URL;
  try {
    parsed = new URL(trimmed);
  } catch {
    return '';
  }
  const schemeAllowed = parsed.protocol === 'https:' || (parsed.protocol === 'http:' && isLoopbackHost(parsed.hostname));
  if (!schemeAllowed) return '';
  if (parsed.username || parsed.password) return '';
  // Yol/sorgu/fragment taşıyan adresler kabul edilmez: origin beklenir.
  if (parsed.pathname !== '/' || parsed.search || parsed.hash) return '';
  return parsed.origin;
}

/** Depodan okunan adres; geçersizse boş dize. */
export function readStoredApiOrigin(
  storage: Pick<Storage, 'getItem'> | null | undefined
): string {
  if (!storage) return '';
  try {
    return normalizeApiOrigin(storage.getItem(API_ORIGIN_STORAGE_KEY));
  } catch {
    return '';
  }
}

export interface StoreApiOriginResult {
  readonly ok: boolean;
  readonly origin: string;
  readonly error?: string;
}

/** Cihazda saklar; boş değer ayarı temizler. Geçersiz adres yazılmaz. */
export function storeApiOrigin(
  storage: Pick<Storage, 'setItem' | 'removeItem'> | null | undefined,
  raw: string
): StoreApiOriginResult {
  const trimmed = String(raw ?? '').trim();
  if (!trimmed) {
    try {
      storage?.removeItem(API_ORIGIN_STORAGE_KEY);
    } catch {
      /* depo kapalı */
    }
    return { ok: true, origin: '' };
  }
  const normalized = normalizeApiOrigin(trimmed);
  if (!normalized) return { ok: false, origin: '', error: CLOUD_CONNECT_HINT };
  try {
    storage?.setItem(API_ORIGIN_STORAGE_KEY, normalized);
  } catch {
    return { ok: false, origin: '', error: 'Sunucu adresi kaydedilemedi (cihaz depolaması kapalı).' };
  }
  return { ok: true, origin: normalized };
}

/** Öncelik sırasına göre geçerli ilk origin. */
export function resolveApiOriginFrom(input: {
  readonly runtime?: unknown;
  readonly stored?: unknown;
  readonly env?: unknown;
}): string {
  return (
    normalizeApiOrigin(input.runtime) ||
    normalizeApiOrigin(input.stored) ||
    normalizeApiOrigin(input.env)
  );
}
