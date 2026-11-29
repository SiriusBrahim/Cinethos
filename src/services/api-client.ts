/**
 * İstemci taraflı API yardımcıları (SEC-02, SEC-03).
 *
 * - `ApiError`: HTTP durumunu ve sunucu `code`'unu koruyan tek hata tipi.
 *   Böylece 401/503/ağ hatası birbirinden ayrılabilir (tek `null` dönüşü yerine).
 * - LAN/uzak modda sunucu `CINETRACK_TOKEN` ister; istemci tokenı yalnızca
 *   `sessionStorage`'da tutar, `localStorage`'a yazılmaz.
 * - 401/503 yanıtında `cinetrack:auth-required` olayı yayınlanır; App token
 *   istemini gösterir.
 */

import {
  fetchWithHttpRetry,
  type HttpRetryOptions,
} from './http-retry.ts';
import { registerApiFetchPort } from '../core/ports/api-port.ts';

export class ApiError extends Error {
  readonly status: number;
  readonly code?: string;

  constructor(message: string, status: number, code?: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
  }

  get isAuthError(): boolean {
    return this.status === 401 || this.status === 503;
  }

  get isTransient(): boolean {
    return this.status === 0 || this.status === 429 || this.status >= 500;
  }
}

const CLIENT_TOKEN_KEY = 'cinetrack_client_token_v1';
export const AUTH_REQUIRED_EVENT = 'cinetrack:auth-required';

export function getClientAuthToken(): string {
  try {
    return sessionStorage.getItem(CLIENT_TOKEN_KEY) || '';
  } catch {
    return '';
  }
}

export function setClientAuthToken(token: string): void {
  try {
    const clean = token.trim();
    if (clean) sessionStorage.setItem(CLIENT_TOKEN_KEY, clean);
    else sessionStorage.removeItem(CLIENT_TOKEN_KEY);
  } catch {
    /* oturum deposu kapalıysa token yalnızca bellekte tutulamaz */
  }
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('cinetrack:auth-token-changed'));
  }
}

export function clearClientAuthToken(): void {
  setClientAuthToken('');
}

function withClientAuth(headers: HeadersInit | undefined): HeadersInit {
  const token = getClientAuthToken();
  if (headers instanceof Headers) {
    const merged = new Headers(headers);
    if (token && !merged.has('X-CineTrack-Token')) merged.set('X-CineTrack-Token', token);
    return merged;
  }
  if (Array.isArray(headers)) {
    const merged = new Map(headers as Array<[string, string]>);
    if (token && !merged.has('X-CineTrack-Token')) merged.set('X-CineTrack-Token', token);
    return Array.from(merged.entries());
  }
  // Düz nesne biçimini koru: çağıranlar ve testler başlıkları `obj['If-Match']` gibi okuyor.
  const plain: Record<string, string> = { ...((headers as Record<string, string>) || {}) };
  if (token && !('X-CineTrack-Token' in plain)) plain['X-CineTrack-Token'] = token;
  return plain;
}

/** 401/503'te kullanıcıya token istemi göstermek için olay yayınlar. */
export function notifyAuthRequired(status: number): void {
  if (typeof window === 'undefined') return;
  window.dispatchEvent(new CustomEvent(AUTH_REQUIRED_EVENT, { detail: { status } }));
}

/**
 * Aşama 7 — Paketlenmiş (Android/WebView) istemcinin API origin'i.
 *
 * Tarayıcıda `/api/...` aynı origin'e gider. APK içinde ise varlıklar
 * `https://localhost` üzerinden yüklendiği için göreli istekler sunucuya
 * ulaşmaz; bu durumda `VITE_API_ORIGIN` (derleme zamanı) veya çalışma zamanı
 * `__CINETHOS_API_ORIGIN__` değeri kullanılır. Değer yalnızca https (veya
 * yerel geliştirme) kabul eder; geçersiz değer sessizce yok sayılır.
 */
export function resolveApiOrigin(): string {
  let raw = '';
  try {
    const env = (import.meta as unknown as { env?: Record<string, unknown> }).env;
    if (env && typeof env.VITE_API_ORIGIN === 'string') raw = env.VITE_API_ORIGIN;
  } catch {
    /* import.meta.env yoksa yok sayılır */
  }
  const runtime = (globalThis as unknown as { __CINETHOS_API_ORIGIN__?: unknown })
    .__CINETHOS_API_ORIGIN__;
  if (!raw && typeof runtime === 'string') raw = runtime;
  const trimmed = String(raw || '').trim().replace(/\/+$/, '');
  if (!trimmed) return '';
  try {
    const parsed = new URL(trimmed);
    const isLoopback = parsed.hostname === 'localhost' || parsed.hostname === '127.0.0.1';
    if (parsed.protocol !== 'https:' && !(parsed.protocol === 'http:' && isLoopback)) return '';
    return parsed.origin;
  } catch {
    return '';
  }
}

/** `/api/...` yolunu yapılandırılmış origin ile birleştirir (yoksa aynen döner). */
export function resolveApiUrl(input: RequestInfo | URL): RequestInfo | URL {
  const origin = resolveApiOrigin();
  if (!origin) return input;
  if (typeof input === 'string') {
    return input.startsWith('/api/') ? `${origin}${input}` : input;
  }
  if (input instanceof URL) {
    if (typeof window !== 'undefined' && input.origin === window.location.origin && input.pathname.startsWith('/api/')) {
      return new URL(`${origin}${input.pathname}${input.search}`);
    }
    return input;
  }
  return input;
}

/**
 * `fetch` sarmalayıcısı: token ekler ve kimlik hatasını tek yerden bildirir.
 * Çağıranlar `response.ok` kontrolünü korur; ağ hatası `ApiError(0)` olarak döner.
 */
export async function apiFetch(
  input: RequestInfo | URL,
  init: RequestInit = {},
  retryOptions: HttpRetryOptions = {}
): Promise<Response> {
  let response: Response;
  try {
    // B-30: yalnızca güvenle tekrarlanabilir istekler (varsayılan GET) 429/5xx
    // ve ağ hatasında sınırlı backoff ile yeniden denenir.
    response = await fetchWithHttpRetry(
      resolveApiUrl(input),
      { ...init, headers: withClientAuth(init.headers) },
      { signal: init.signal ?? undefined, ...retryOptions }
    );
  } catch (error: any) {
    if (error?.name === 'AbortError') throw error;
    throw new ApiError(
      'Yerel Cinethos sunucusuna ulaşılamadı. Sunucunun çalıştığını doğrulayın.',
      0
    );
  }
  if (response.status === 401 || response.status === 503) {
    notifyAuthRequired(response.status);
  }
  return response;
}

/** Hata gövdesinden okunabilir mesaj + `code` çıkarır. */
export async function readApiErrorMessage(
  response: Response,
  fallback: string
): Promise<{ message: string; code?: string }> {
  try {
    const body = await response.json();
    return {
      message: String(body?.status_message || body?.error || fallback),
      code: typeof body?.code === 'string' ? body.code : undefined,
    };
  } catch {
    return { message: fallback };
  }
}

/** F5-04: çekirdek API portunu bu adaptörle besler (davranış aynı). */
registerApiFetchPort(apiFetch);
