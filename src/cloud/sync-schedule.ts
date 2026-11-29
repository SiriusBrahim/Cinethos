/**
 * Aşama 7.2 — Senkronizasyonun *ne zaman* başlayacağına ilişkin saf kararlar.
 *
 * İki sorun burada, React'ten bağımsız ve test edilebilir biçimde çözülür:
 * 1. Oturum açma sırası: uygulama oturum olmadan açılsa bile, kullanıcı sonradan
 *    giriş yaptığında ilk tur **kesin olarak** başlar. Karar kullanıcı kimliğine
 *    bağlıdır; "bir kez çalıştı" bayrağı yoktur.
 * 2. Yerel veri değişikliği: son eşitlenen veriyle aynı parmak izi taşıyan
 *    değişiklikler tur başlatmaz; farklıysa debounce edilmiş tek bir tur başlar.
 */

import { stableStringify } from './merge.ts';
import type { Profile } from '../core/media/types.ts';

/** Yerel değişiklikten sonra tur başlatmadan önce beklenen süre (ms). */
export const AUTO_SYNC_DEBOUNCE_MS = 2_000;

/** Başarısız turun otomatik yeniden deneme aralığı (ms). */
export const AUTO_SYNC_RETRY_MS = 5_000;

export interface SessionStartInput {
  readonly configured: boolean;
  readonly sessionUserId: string | null;
  /** Bu kanca ömründe eşitlemesi başlatılmış son kullanıcı kimliği. */
  readonly lastStartedUserId: string | null;
}

export interface SessionStartDecision {
  /** İlk tur şimdi başlatılmalı mı? */
  readonly start: boolean;
  /** Çağıranın saklayacağı yeni "başlatıldı" kimliği. */
  readonly nextUserId: string | null;
}

/**
 * Oturum belirdiğinde ilk senkronizasyonu başlatır. Oturum yoksa durum
 * sıfırlanır; böylece aynı kullanıcı çıkış yapıp yeniden girdiğinde de tur
 * başlar. Zaten başlatılmış kullanıcı için tekrar tetiklenmez (döngü yok).
 */
export function decideSessionStart(input: SessionStartInput): SessionStartDecision {
  if (!input.sessionUserId) return { start: false, nextUserId: null };
  if (!input.configured) {
    return { start: false, nextUserId: input.lastStartedUserId };
  }
  if (input.lastStartedUserId === input.sessionUserId) {
    return { start: false, nextUserId: input.lastStartedUserId };
  }
  return { start: true, nextUserId: input.sessionUserId };
}

function fnv1a(text: string): string {
  let hash = 0x811c9dc5;
  for (let index = 0; index < text.length; index += 1) {
    hash ^= text.charCodeAt(index);
    hash = Math.imul(hash, 0x01000193) >>> 0;
  }
  return hash.toString(16).padStart(8, '0');
}

/**
 * Yerel verinin ucuz parmak izi. Amaç kriptografik özet değil, "veri değişti
 * mi?" sorusudur: aynı içerik yeniden üretildiğinde (yeni dizi kimliği) aynı
 * iz üretilir, gerçek bir düzenlemede farklı iz üretilir.
 */
export function fingerprintLocalData(
  profiles: readonly Profile[],
  activeProfileId: string
): string {
  const text = stableStringify({ activeProfileId, profiles });
  return `${text.length.toString(36)}:${fnv1a(text)}`;
}

export interface AutoSyncInput {
  readonly configured: boolean;
  readonly signedIn: boolean;
  readonly online: boolean;
  readonly busy: boolean;
  /** Önceki tur gönderilemediyse: bekleyen yol ayrıca yeniden dener. */
  readonly pending: boolean;
  readonly conflicts: number;
  /** Son başarılı turda sunucuyla eşitlenen verinin izi. */
  readonly lastSyncedFingerprint: string | null;
  readonly currentFingerprint: string;
}

/**
 * Yerel veri değişikliğinin otomatik tur başlatıp başlatmayacağı.
 *
 * - Oturum yok / yapılandırma yok / çevrimdışı / tur sürüyorsa başlamaz.
 * - Bekleyen başarısız tur veya çözülmemiş çakışma varsa başlamaz; o durumlar
 *   kendi yeniden deneme/karar yollarından ilerler (gereksiz tekrar olmaz).
 * - Veri son eşitlenen izle aynıysa başlamaz (salt yeniden render turu açmaz).
 */
export function shouldAutoSync(input: AutoSyncInput): boolean {
  if (!input.configured || !input.signedIn || !input.online || input.busy) return false;
  if (input.pending || input.conflicts > 0) return false;
  if (!input.lastSyncedFingerprint) return false;
  return input.lastSyncedFingerprint !== input.currentFingerprint;
}

export interface AutoSyncDebouncerOptions {
  readonly run: () => void;
  readonly delayMs?: number;
  readonly setTimeoutFn?: (handler: () => void, ms: number) => unknown;
  readonly clearTimeoutFn?: (handle: unknown) => void;
}

export interface AutoSyncDebouncer {
  /** Turu planlar; tekrar çağrılırsa süreyi baştan başlatır (tek koşu). */
  schedule(): void;
  /** Planlanan turu iptal eder. */
  cancel(): void;
  pending(): boolean;
}

/**
 * Kontrollü debounce: hızlı ardışık değişiklikler tek tura iner, tur
 * başladıktan sonra yeniden planlanmaz.
 */
export function createAutoSyncDebouncer(options: AutoSyncDebouncerOptions): AutoSyncDebouncer {
  const delayMs = options.delayMs ?? AUTO_SYNC_DEBOUNCE_MS;
  const setTimer =
    options.setTimeoutFn ??
    ((handler: () => void, ms: number) => setTimeout(handler, ms) as unknown);
  const clearTimer =
    options.clearTimeoutFn ??
    ((handle: unknown) => clearTimeout(handle as ReturnType<typeof setTimeout>));
  let handle: unknown = null;

  const cancel = () => {
    if (handle === null) return;
    clearTimer(handle);
    handle = null;
  };

  return {
    schedule() {
      cancel();
      handle = setTimer(() => {
        handle = null;
        options.run();
      }, delayMs);
    },
    cancel,
    pending: () => handle !== null,
  };
}
