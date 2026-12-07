/**
 * Aşama 7.3 — Başarısız senkronizasyon turunun otomatik yeniden denenmesi.
 *
 * Tespit edilen hata: eski retry effect'i yalnızca `pendingSince` değeri
 * değiştiğinde yeniden kuruluyordu. İlk hatada `null` → zaman damgası geçişi
 * zamanlayıcıyı kuruyor, ama ikinci hata aynı değeri yazdığı için effect bir
 * daha çalışmıyor ve otomatik denemeler bağlantı açıkken bile duruyordu.
 *
 * Yeni davranış: her tur sonucu açıkça raporlanır (`settle`) ve bekleme süresi
 * kontrollü üstel geri çekilme (exponential backoff) ile hesaplanır. Kararlar
 * saf fonksiyonlardadır; zamanlayıcı sahipliği küçük bir denetleyicide kalır.
 * Kurallar:
 * - yalnızca geçici hatalar otomatik denenir (kalıcı hata anında durur),
 * - bekleme her başarısız turda ikiye katlanır ve üst sınırla kırpılır,
 * - üst üste `RETRY_MAX_ATTEMPTS` denemeden sonra durur (sık istek döngüsü yok),
 * - başarılı tur sayacı sıfırlar,
 * - çevrimdışıyken zamanlayıcı durur, bağlantı gelince kalan sayaçla sürer,
 * - çıkış/hesap değişiminde sayaç ve zamanlayıcı sıfırlanır, ayrıca zamanlayıcı
 *   ateşlendiğinde oturum sahibi değişmişse tur başlatılmaz,
 * - manuel tur bekleyen beklemeyi iptal eder (kullanıcıyı bekletmez),
 * - çakışma varken otomatik tur açılmaz (karar kullanıcıya aittir).
 */

/** İlk otomatik denemeden önceki bekleme (ms). */
export const RETRY_BASE_DELAY_MS = 5_000;

/** Bekleme süresinin üst sınırı (ms). */
export const RETRY_MAX_DELAY_MS = 120_000;

/** Üst üste en fazla otomatik deneme sayısı. */
export const RETRY_MAX_ATTEMPTS = 6;

export interface RetryState {
  /** Üst üste başarısız tur sayısı (başarıda sıfırlanır). */
  readonly attempt: number;
  /** Planlanmış bir sonraki denemenin zamanı (epoch ms) veya bekleme yoksa null. */
  readonly nextRetryAt: number | null;
}

export const INITIAL_RETRY_STATE: RetryState = Object.freeze({ attempt: 0, nextRetryAt: null });

/**
 * `attempt`. (1 tabanlı) otomatik denemenin bekleme süresi:
 * 5 sn → 10 sn → 20 sn → 40 sn → 80 sn → 120 sn (üst sınır).
 */
export function retryDelayMs(attempt: number): number {
  if (!Number.isFinite(attempt) || attempt < 1) return 0;
  const raw = RETRY_BASE_DELAY_MS * 2 ** (Math.min(Math.floor(attempt), 32) - 1);
  return Math.min(raw, RETRY_MAX_DELAY_MS);
}

export interface RetryPlanInput {
  /** Şu ana kadar üst üste başarısız tur sayısı. */
  readonly attempt: number;
  /** Son hata geçici mi? Kalıcı hatada otomatik deneme yapılmaz. */
  readonly retryable: boolean;
  readonly now: number;
}

export interface RetryPlan extends RetryState {
  readonly delayMs: number;
  /** Deneme sınırı doldu: plan yok, kullanıcı manuel denemeli. */
  readonly exhausted: boolean;
}

/**
 * Başarısız turdan sonra bir sonraki denemenin planı. `null` → otomatik deneme
 * yok (kalıcı hata). Sınır dolduğunda `exhausted: true` ve `nextRetryAt: null`.
 */
export function planRetry(input: RetryPlanInput): RetryPlan | null {
  if (!input.retryable) return null;
  const previous = Number.isFinite(input.attempt) && input.attempt > 0 ? Math.floor(input.attempt) : 0;
  const nextAttempt = previous + 1;
  if (nextAttempt > RETRY_MAX_ATTEMPTS) {
    return { attempt: previous, delayMs: 0, nextRetryAt: null, exhausted: true };
  }
  const delayMs = retryDelayMs(nextAttempt);
  return { attempt: nextAttempt, delayMs, nextRetryAt: input.now + delayMs, exhausted: false };
}

export interface RetryGate {
  readonly configured: boolean;
  readonly signedIn: boolean;
  readonly online: boolean;
  readonly busy: boolean;
  readonly conflicts: number;
  readonly retryable: boolean;
}

/**
 * Otomatik denemenin kurulup kurulmayacağı. Çevrimdışıyken zamanlayıcı
 * kurulmaz (bağlantı gelince `resume` devreye girer); çakışma varken tur
 * açılmaz; süren bir tur varken ikinci istek başlatılmaz.
 */
export function canScheduleRetry(gate: RetryGate): boolean {
  if (!gate.configured || !gate.signedIn || !gate.online || gate.busy) return false;
  if (gate.conflicts > 0) return false;
  return gate.retryable;
}

export interface RetrySettleInput {
  readonly ok: boolean;
  readonly retryable: boolean;
  readonly gate: Omit<RetryGate, 'retryable'>;
}

export interface SyncRetrierSnapshot extends RetryState {
  /** Şu anda kurulu bir zamanlayıcı var mı? */
  readonly scheduled: boolean;
}

export interface SyncRetrierOptions {
  /** Zamanlayıcı dolduğunda tek tur başlatır (çağıran eşzamanlılığı korur). */
  readonly run: () => void;
  /** Zamanlayıcı ateşlendiğinde oturum sahibi buradan okunur. */
  readonly getUserId: () => string | null;
  readonly now?: () => number;
  readonly setTimeoutFn?: (handler: () => void, ms: number) => unknown;
  readonly clearTimeoutFn?: (handle: unknown) => void;
}

export interface SyncRetrier {
  /** Tur sonucunu işler: başarıda sıfırlar, geçici hatada geri çekilmeyle planlar. */
  settle(input: RetrySettleInput): SyncRetrierSnapshot;
  /** Manuel tur: bekleyen beklemeyi iptal eder, sayacı korur. */
  manual(): SyncRetrierSnapshot;
  /** Çevrimdışı: zamanlayıcı durur, sayaç korunur. */
  pause(): SyncRetrierSnapshot;
  /** Yeniden çevrimiçi: kalan sayaçla kontrollü biçimde devam eder. */
  resume(gate: Omit<RetryGate, 'retryable'>): SyncRetrierSnapshot;
  /** Çıkış/hesap değişimi: zamanlayıcı ve sayaç sıfırlanır. */
  reset(): SyncRetrierSnapshot;
  snapshot(): SyncRetrierSnapshot;
}

/**
 * Zamanlayıcı sahibi küçük denetleyici. React'ten bağımsızdır; testlerde sahte
 * zamanlayıcı ve sahte kullanıcı kimliği enjekte edilir.
 */
export function createSyncRetrier(options: SyncRetrierOptions): SyncRetrier {
  const now = options.now ?? (() => Date.now());
  const setTimer =
    options.setTimeoutFn ?? ((handler: () => void, ms: number) => setTimeout(handler, ms) as unknown);
  const clearTimerFn =
    options.clearTimeoutFn ??
    ((handle: unknown) => clearTimeout(handle as ReturnType<typeof setTimeout>));

  let attempt = 0;
  let nextRetryAt: number | null = null;
  let handle: unknown = null;
  let armedUserId: string | null = null;

  const clearTimer = () => {
    if (handle !== null) clearTimerFn(handle);
    handle = null;
    armedUserId = null;
  };

  const snapshot = (): SyncRetrierSnapshot => ({
    attempt,
    nextRetryAt,
    scheduled: handle !== null,
  });

  const disarm = (): SyncRetrierSnapshot => {
    clearTimer();
    nextRetryAt = null;
    return snapshot();
  };

  const resetState = (): SyncRetrierSnapshot => {
    attempt = 0;
    return disarm();
  };

  const schedule = (delayMs: number): SyncRetrierSnapshot => {
    const userId = options.getUserId();
    if (!userId) return disarm();
    clearTimer();
    armedUserId = userId;
    nextRetryAt = now() + delayMs;
    handle = setTimer(() => {
      handle = null;
      nextRetryAt = null;
      const armed = armedUserId;
      armedUserId = null;
      // Oturum kapandı veya hesap değişti: eski hesabın denemesi çalışmaz.
      if (!armed || options.getUserId() !== armed) return;
      options.run();
    }, delayMs);
    return snapshot();
  };

  return {
    settle(input) {
      if (input.ok) return resetState();
      if (!canScheduleRetry({ ...input.gate, retryable: input.retryable })) {
        // Kalıcı hatada sayaç da sıfırlanır; sonraki geçici hata 5 sn ile başlar.
        if (!input.retryable) attempt = 0;
        return disarm();
      }
      const plan = planRetry({ attempt, retryable: input.retryable, now: now() });
      if (!plan) {
        attempt = 0;
        return disarm();
      }
      if (plan.exhausted) {
        attempt = plan.attempt;
        return disarm();
      }
      attempt = plan.attempt;
      return schedule(plan.delayMs);
    },
    manual() {
      return disarm();
    },
    pause() {
      return disarm();
    },
    resume(gate) {
      // Yalnızca daha önce planlanmış/başarısız bir tur varsa devam eder.
      if (attempt < 1) return snapshot();
      if (!canScheduleRetry({ ...gate, retryable: true })) return snapshot();
      const level = Math.max(1, Math.min(attempt, RETRY_MAX_ATTEMPTS));
      attempt = level;
      return schedule(retryDelayMs(level));
    },
    reset() {
      return resetState();
    },
    snapshot,
  };
}
