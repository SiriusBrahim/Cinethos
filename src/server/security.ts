import crypto from 'node:crypto';
import net from 'node:net';
import type { Request, Response, NextFunction } from 'express';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const proxyaddr = require('proxy-addr') as {
  (req: unknown, trust: unknown): string;
  compile: (value: unknown) => (addr: string, index: number) => boolean;
};
import { isAiStudioContainerEnv } from './config.ts';
import { getTmdbRequestCost } from './tmdb-proxy.ts';

export interface SecurityOptions {
  /**
   * Optional bearer/header token required on /api/data mutations (and reads if requireTokenForReads is true).
   * Defaults to process.env.CINETRACK_TOKEN || ''.
   */
  authToken?: string;
  /**
   * Whether GET /api/data (or other guarded GET routes) also requires CINETRACK_TOKEN when configured.
   */
  requireTokenForReads?: boolean;
  /**
   * Effective bind host of the server (defaults to '127.0.0.1').
   * When bound to a non-loopback address without CINETRACK_TOKEN, mutations fail closed with 503 auth_required.
   */
  bindHost?: string;
  /**
   * Whether X-Forwarded-Host and X-Forwarded-For headers from a reverse proxy are trusted.
   * Defaults to false unless CINETRACK_TRUST_PROXY=true or app 'trust proxy' is enabled.
   * Accepts Express-style trust proxy values (boolean, hop count, CIDR string/array,
   * or a predicate function) for compatibility.
   */
  trustProxy?: boolean | number | string | string[] | ((address: string, index: number) => boolean);
  /**
   * Maximum /api/tmdb requests per IP within rateLimitWindowMs.
   * Defaults to 0 (disabled) on loopback and 60 req/min on non-loopback hosts.
   */
  rateLimitMaxRequests?: number;
  tmdbRateLimitMax?: number;
  /**
   * Sliding window duration in ms for /api/tmdb rate limiting. Defaults to 60_000 (1 minute).
   */
  rateLimitWindowMs?: number;
  tmdbRateLimitWindowMs?: number;
  /**
   * Additional explicitly allowed origins for state-changing requests.
   */
  allowedOrigins?: string[];
}

function extractRequestToken(req: Request): string {
  const headerToken = req.headers['x-cinetrack-token'];
  if (typeof headerToken === 'string' && headerToken.trim()) {
    return headerToken.trim();
  }
  const authHeader = req.headers.authorization;
  if (typeof authHeader === 'string' && authHeader.toLowerCase().startsWith('bearer ')) {
    return authHeader.slice(7).trim();
  }
  return '';
}

export function timingSafeTokenMatches(provided: string, expected: string): boolean {
  if (!provided || !expected) return false;
  const digestProvided = crypto.createHash('sha256').update(provided, 'utf8').digest();
  const digestExpected = crypto.createHash('sha256').update(expected, 'utf8').digest();
  return crypto.timingSafeEqual(digestProvided, digestExpected);
}

/**
 * B-33 — Katı CSP üretir (geliştirme/üretim ayrı).
 *
 * Kurallar:
 * - `script-src` yalnızca aynı origin; `'unsafe-inline'` **yalnızca** geliştirme
 *   modunda (Vite HMR preamble'ı satır içi script enjekte eder).
 * - `connect-src` yalnızca gerçekten çağrılan origin'leri içerir. Wildcard
 *   (`https://*.google.com`, `https://*.run.app`) ve şema çapında `ws:` izni
 *   kaldırıldı; WebSocket yalnızca geliştirmede (HMR) açılır.
 * - `frame-ancestors` varsayılan olarak `'self'`; AI Studio konteynerinde
 *   gömülü önizleme için gerekli origin'ler açıkça eklenir.
 * - Bulut/API origin'leri çağıran tarafından verilir (env), böylece CSP
 *   yapılandırmaya göre genişlemez.
 */
export interface ContentSecurityPolicyOptions {
  allowInlineScripts?: boolean;
  /** Vite HMR WebSocket'i (yalnızca geliştirme). */
  allowDevWebSockets?: boolean;
  /** Ek `connect-src` origin'leri (bulut/API). Tam origin olmalıdır. */
  extraConnectSrc?: readonly string[];
  /** AI Studio önizleme çerçevesi için gerekli `frame-ancestors` origin'leri. */
  allowAiStudioEmbedding?: boolean;
}

const DEFAULT_CONNECT_SRC = ['https://api.themoviedb.org', 'https://api4.thetvdb.com'] as const;
const DEFAULT_IMG_SRC = [
  'https://image.tmdb.org',
  'https://img.tmdb.org',
  'https://artworks.thetvdb.com',
] as const;
const AI_STUDIO_FRAME_ANCESTORS = [
  'https://aistudio.google.com',
  'https://*.google.com',
  'https://*.googleusercontent.com',
  'https://*.run.app',
] as const;

/** Yalnızca https (veya yerel geliştirme http) origin'lerini geçirir. */
export function sanitizeConnectOrigins(origins: readonly string[] | undefined): string[] {
  if (!origins) return [];
  const result = new Set<string>();
  for (const raw of origins) {
    const value = String(raw || '').trim();
    if (!value) continue;
    try {
      const parsed = new URL(value);
      const loopback = parsed.hostname === 'localhost' || parsed.hostname === '127.0.0.1';
      if (parsed.protocol !== 'https:' && !(parsed.protocol === 'http:' && loopback)) continue;
      result.add(parsed.origin);
    } catch {
      // Geçersiz değer sessizce atlanır: CSP'ye çöp origin yazılmaz.
    }
  }
  return [...result];
}

export function createContentSecurityPolicy(options: ContentSecurityPolicyOptions = {}): string {
  const scriptSrc = options.allowInlineScripts
    ? "script-src 'self' 'unsafe-inline'"
    : "script-src 'self'";
  const connectSrc = new Set<string>(["'self'", ...DEFAULT_CONNECT_SRC]);
  for (const origin of sanitizeConnectOrigins(options.extraConnectSrc)) connectSrc.add(origin);
  if (options.allowDevWebSockets) {
    connectSrc.add('ws:');
    connectSrc.add('wss:');
  }
  const frameAncestors = ["'self'"];
  const aiStudioEmbedding = options.allowAiStudioEmbedding ?? isAiStudioContainerEnv(process.env);
  if (aiStudioEmbedding) frameAncestors.push(...AI_STUDIO_FRAME_ANCESTORS);
  if (options.allowDevWebSockets) frameAncestors.push('http://localhost:*', 'http://127.0.0.1:*');
  return [
    "default-src 'self'",
    scriptSrc,
    "script-src-attr 'none'",
    "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
    "font-src 'self' https://fonts.gstatic.com data:",
    `img-src 'self' data: blob: ${DEFAULT_IMG_SRC.join(' ')}`,
    `connect-src ${[...connectSrc].join(' ')}`,
    "worker-src 'self' blob:",
    "manifest-src 'self'",
    "object-src 'none'",
    "frame-src 'none'",
    `frame-ancestors ${frameAncestors.join(' ')}`,
    "base-uri 'self'",
    "form-action 'self'",
  ].join('; ');
}

function normalizeHostValue(raw: string | undefined): string {
  if (!raw) return '';
  return raw.split(',')[0].trim().toLowerCase();
}

export function isLoopbackHostname(hostname: string): boolean {
  const clean = hostname.replace(/^\[|\]$/g, '').trim().toLowerCase();
  return clean === 'localhost' || clean === '127.0.0.1' || clean === '::1';
}

type TrustProxyFunction = (address: string, index: number) => boolean;

function resolveTrustProxySetting(
  req: Request,
  options?: Pick<SecurityOptions, 'trustProxy'>
): unknown {
  if (options?.trustProxy !== undefined) return options.trustProxy;
  if (
    !isAiStudioContainerEnv(process.env) &&
    process.env.CINETRACK_TRUST_PROXY?.trim().toLowerCase() === 'true'
  ) {
    return true;
  }
  const appTrustFn = req.app?.get?.('trust proxy fn');
  if (typeof appTrustFn === 'function') return appTrustFn;
  const appTrustValue = req.app?.get?.('trust proxy');
  if (appTrustValue !== undefined) return appTrustValue;
  return undefined;
}

export function compileTrustProxyValue(value: unknown): TrustProxyFunction | null {
  if (value === undefined || value === null) return null;
  if (value === false) return () => false;
  if (value === true) return () => true;
  if (typeof value === 'number') {
    if (!Number.isFinite(value) || value < 0) return () => false;
    const hopCount = Math.trunc(value);
    return (_address, index) => index < hopCount;
  }
  if (typeof value === 'string') {
    const parts = value
      .split(',')
      .map((part) => part.trim())
      .filter(Boolean);
    if (parts.length === 0) return () => false;
    try {
      return proxyaddr.compile(parts);
    } catch {
      return () => false;
    }
  }
  if (Array.isArray(value)) {
    if (value.length === 0) return () => false;
    try {
      return proxyaddr.compile(value);
    } catch {
      return () => false;
    }
  }
  if (typeof value === 'function') {
    // Express trust proxy callback semantiği: (address, hopIndex) => boolean.
    // Tek parametreli callback'ler de address alır; Request callback API'si
    // bilinçli olarak desteklenmez, çünkü imza belirsizliği güven sınırını bozar.
    const trustFunction = value as (address: string, index: number) => unknown;
    return (address, index) => {
      try {
        return Boolean(trustFunction(address, index));
      } catch {
        return false;
      }
    };
  }
  return null;
}


function isVercelRuntime(): boolean {
  return (
    process.env.VERCEL === '1' ||
    Boolean(process.env.VERCEL_ENV) ||
    Boolean(process.env.VERCEL_URL) ||
    Boolean(process.env.VERCEL_DEPLOYMENT_ID)
  );
}

function isTrustedProxyEnabled(
  req: Request,
  options?: Pick<SecurityOptions, 'trustProxy'>
): boolean {
  if (options?.trustProxy === false) return false;
  const trust = compileTrustProxyValue(resolveTrustProxySetting(req, options));
  if (!trust) return false;
  const socketAddress = req.socket?.remoteAddress ?? '';
  try {
    return Boolean(trust(socketAddress, 0));
  } catch {
    return false;
  }
}

function shouldTrustPlatformIpHeaders(
  req: Request,
  options?: Pick<SecurityOptions, 'trustProxy'>
): boolean {
  if (options?.trustProxy === false) return false;
  // Platform başlıkları yalnızca Vercel'in güvenilir ingress katmanında veya
  // açıkça trustPlatformHeaders verildiğinde güvenilirdir.
  return isVercelRuntime();
}

/**
 * Validates Origin/Referer against Host for state-changing requests (PUT, POST, DELETE, PATCH).
 * Allows non-browser CLI/server requests that omit Origin & Referer, and allows loopback equivalence
 * (localhost <-> 127.0.0.1 on the same port) for local desktop usage.
 */
export function verifyOriginGuard(
  req: Request,
  allowedOrigins: string[] = [],
  options?: Pick<SecurityOptions, 'trustProxy'>
): { ok: boolean; reason?: string } {
  const method = req.method.toUpperCase();
  if (method === 'GET' || method === 'HEAD' || method === 'OPTIONS') {
    return { ok: true };
  }

  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin.trim() : '';
  const refererHeader = typeof req.headers.referer === 'string' ? req.headers.referer.trim() : '';
  const candidateUrlRaw = originHeader || refererHeader;

  if (!candidateUrlRaw) {
    // Non-browser local client or same-origin request without Origin header
    return { ok: true };
  }

  if (originHeader === 'null') {
    return { ok: false, reason: 'Geçersiz kaynak (null Origin) reddedildi.' };
  }

  let parsedOrigin: URL;
  try {
    parsedOrigin = new URL(candidateUrlRaw);
  } catch {
    return { ok: false, reason: 'Origin başlığı çözümlenemedi.' };
  }

  const normalizedAllowed = new Set(
    allowedOrigins.map((item) => item.trim().toLowerCase()).filter(Boolean)
  );
  for (const envUrl of [process.env.APP_URL, process.env.SHARED_APP_URL]) {
    if (envUrl) {
      try {
        normalizedAllowed.add(new URL(envUrl).origin.toLowerCase());
      } catch {
        // ignore invalid URL
      }
    }
  }
  if (normalizedAllowed.has(parsedOrigin.origin.toLowerCase())) {
    return { ok: true };
  }

  const trustProxy = isTrustedProxyEnabled(req, options);
  const forwardedHost = trustProxy
    ? normalizeHostValue(req.headers['x-forwarded-host'] as string | undefined)
    : '';
  const hostHeader = forwardedHost || normalizeHostValue(req.headers.host);
  if (!hostHeader) {
    return { ok: true };
  }

  if (parsedOrigin.host.toLowerCase() === hostHeader) {
    return { ok: true };
  }

  // Allow localhost <-> 127.0.0.1 when port matches, and AI Studio preview origins when proxied to loopback
  let expectedHostUrl: URL | null = null;
  try {
    expectedHostUrl = new URL(`http://${hostHeader}`);
  } catch {
    expectedHostUrl = null;
  }

  if (
    expectedHostUrl &&
    isLoopbackHostname(parsedOrigin.hostname) &&
    isLoopbackHostname(expectedHostUrl.hostname) &&
    (parsedOrigin.port || '80') === (expectedHostUrl.port || '80')
  ) {
    return { ok: true };
  }

  if (
    expectedHostUrl &&
    isLoopbackHostname(expectedHostUrl.hostname) &&
    parsedOrigin.protocol === 'https:' &&
    /^ais-(?:dev|pre)-[a-z0-9-]+-\d+\.[a-z0-9-]+\.run\.app$/i.test(parsedOrigin.hostname) &&
    isAiStudioContainerEnv(process.env)
  ) {
    return { ok: true };
  }

  return {
    ok: false,
    reason: `CSRF koruması: '${parsedOrigin.origin}' kaynağı '${hostHeader}' sunucusuyla eşleşmiyor.`,
  };
}

export function createOriginMiddleware(options: SecurityOptions = {}) {
  const allowedOrigins = options.allowedOrigins || [];
  return (req: Request, res: Response, next: NextFunction): void => {
    const check = verifyOriginGuard(req, allowedOrigins, { trustProxy: options.trustProxy });
    if (!check.ok) {
      res.status(403).json({
        status_message: check.reason || 'Kaynak doğrulaması başarısız.',
        code: 'csrf_origin_mismatch',
      });
      return;
    }
    next();
  };
}

export function createTokenAuthMiddleware(options: SecurityOptions = {}) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const fallbackEnvToken = isAiStudioContainerEnv(process.env)
      ? ''
      : process.env.CINETRACK_TOKEN ?? '';
    const configuredToken = (options.authToken ?? fallbackEnvToken).trim();
    const bindHost = (options.bindHost ?? '127.0.0.1').trim() || '127.0.0.1';
    const isRead = req.method === 'GET' || req.method === 'HEAD' || req.method === 'OPTIONS';

    if (!configuredToken) {
      if (!isLoopbackHostname(bindHost) && (!isRead || options.requireTokenForReads)) {
        res.status(503).json({
          ok: false,
          error: 'auth_required',
          code: 'auth_required',
          status_message:
            'Uzaktan erişim modunda mutasyonlar için CINETRACK_TOKEN yapılandırması zorunludur.',
        });
        return;
      }
      next();
      return;
    }

    if (isRead && !options.requireTokenForReads) {
      next();
      return;
    }

    const provided = extractRequestToken(req);
    if (!timingSafeTokenMatches(provided, configuredToken)) {
      res.status(401).json({
        status_message: 'Yetkisiz istek: Geçerli CINETRACK_TOKEN gerekli.',
        code: 'unauthorized_token',
      });
      return;
    }
    next();
  };
}

/**
 * Vercel platformunun ürettiği ve istemcinin değiştiremediği kabul edilen
 * IP başlıkları. `X-Forwarded-For` burada bilinçli olarak yer almaz: istemci
 * bu başlığı kendisi gönderebilir ve ilk değer güvenilir değildir.
 */
export const TRUSTED_PLATFORM_IP_HEADERS = [
  'x-vercel-forwarded-for',
  'x-real-ip',
] as const;

export function isValidClientIp(value: unknown): value is string {
  return typeof value === 'string' && net.isIP(value.trim()) !== 0;
}

/**
 * Ham IP değerini deterministik bir anahtara normalize eder.
 * - Tırnak, köşeli parantez ve port ayıklanır.
 * - IPv4-mapped IPv6 (`::ffff:203.0.113.5`) düz IPv4'e çevrilir; böylece
 *   aynı istemci iki farklı kova oluşturamaz.
 * - IPv6 küçük harfe çevrilir.
 * - Geçersiz veya boş değer null döner.
 */
export function normalizeClientIp(value: unknown): string | null {
  if (typeof value !== 'string') return null;
  let raw = value.trim();
  if (!raw) return null;
  if ((raw.startsWith('"') && raw.endsWith('"')) || (raw.startsWith("'") && raw.endsWith("'"))) {
    raw = raw.slice(1, -1).trim();
  }
  if (!raw) return null;
  let host = raw;
  const bracketed = /^\[([^\]]+)\](?::\d+)?$/.exec(raw);
  if (bracketed) {
    host = bracketed[1];
  } else if (/^\d{1,3}(?:\.\d{1,3}){3}:\d+$/.test(raw)) {
    host = raw.slice(0, raw.lastIndexOf(':'));
  }
  host = host.trim().toLowerCase();
  if (host.startsWith('::ffff:') && net.isIP(host.slice(7)) === 4) {
    host = host.slice(7);
  }
  if (net.isIP(host) === 0) return null;
  return host;
}

function extractHeaderIps(value: unknown): string[] {
  if (typeof value !== 'string') return [];
  const result: string[] = [];
  for (const part of value.split(',')) {
    const normalized = normalizeClientIp(part);
    if (normalized) result.push(normalized);
  }
  return result;
}

export interface ClientIpOptions {
  trustProxy?: SecurityOptions['trustProxy'];
  /**
   * Yalnız Vercel serverless handler gibi platformun güvenilir ingress
   * katmanının arkasında çalıştığı kesin olan kod yollarında true verilir.
   */
  trustPlatformHeaders?: boolean;
}

/**
 * İstemci IP'sini güven sınırına göre çıkarır.
 *
 * Vercel serverless yolu (`trustPlatformHeaders: true`):
 * - Önce `x-vercel-forwarded-for`, sonra `x-real-ip` okunur. Bu başlıkları
 *   Vercel kenar katmanı yazar. Değerin soldaki ilk geçerli IP'si seçilir.
 * - İstemcinin `X-Forwarded-For` başlığı kullanılmaz.
 * - Platform başlığı yoksa/geçersizse soket adresi, o da yoksa 'unknown'.
 *
 * Genel Express/standalone yolu:
 * - Varsayılan: yalnız soket adresi (`req.socket.remoteAddress`).
 * - `trustProxy` açıkça etkinse Express'in hesapladığı `req.ip` kullanılır
 *   (Express, X-Forwarded-For zincirini kendi trust proxy kuralına göre çözer).
 * - Platform başlıkları yalnız Vercel çalışma ortamı algılanırsa veya
 *   `trustPlatformHeaders` açıkça verilirse güvenilir sayılır.
 */
export function getTrustedClientIp(
  req: Request,
  options?: ClientIpOptions
): string {
  const trustPlatform =
    options?.trustPlatformHeaders ??
    shouldTrustPlatformIpHeaders(req, options);

  if (trustPlatform) {
    for (const headerName of TRUSTED_PLATFORM_IP_HEADERS) {
      const ips = extractHeaderIps(req.headers?.[headerName]);
      // Deterministik seçim: soldaki ilk geçerli IP.
      if (ips.length > 0) return ips[0];
    }
  }

  // Genel Express/standalone güven sınırı: Express'in trust proxy politikasını
  // aynen uygula. Ham X-Forwarded-For listesinden gelişigüzel IP seçme.
  const trustSetting = resolveTrustProxySetting(req, options);
  const trustFunction = compileTrustProxyValue(trustSetting);
  const effectiveTrust = trustFunction ?? (() => false);
  let resolvedIp: string | null = null;
  try {
    resolvedIp = normalizeClientIp(proxyaddr(req, effectiveTrust));
  } catch {
    resolvedIp = null;
  }
  if (resolvedIp) return resolvedIp;

  const socketIp = normalizeClientIp(req.socket?.remoteAddress);
  if (socketIp) return socketIp;
  return 'unknown';
}

const MAX_TRACKED_CLIENTS = 2000;

export class SlidingWindowRateLimiter {
  private readonly maxRequests: number;
  private readonly windowMs: number;
  private readonly hits = new Map<string, number[]>();

  constructor(maxRequests = 180, windowMs = 60_000) {
    // Invalid numeric configuration must not silently disable the limiter.
    this.maxRequests = Number.isFinite(maxRequests)
      ? Math.max(1, Math.floor(maxRequests))
      : 180;
    this.windowMs = Number.isFinite(windowMs)
      ? Math.max(1_000, Math.floor(windowMs))
      : 60_000;
  }

  check(
    key: string,
    now = Date.now(),
    cost = 1
  ): { allowed: boolean; remaining: number; retryAfterSeconds: number } {
    const safeNow = Number.isFinite(now) ? now : Date.now();
    const safeCost = Number.isSafeInteger(cost) && cost > 0 ? cost : 1;
    const cutoff = safeNow - this.windowMs;
    const existing = this.hits.get(key) || [];
    const active = existing.filter((ts) => Number.isFinite(ts) && ts > cutoff);

    if (active.length + safeCost > this.maxRequests) {
      const oldest = active.length > 0 ? active[0] : safeNow;
      const retryAfterMs = Math.max(1_000, oldest + this.windowMs - safeNow);
      this.hits.set(key, active);
      return {
        allowed: false,
        remaining: 0,
        retryAfterSeconds: Math.max(1, Math.ceil(retryAfterMs / 1000)),
      };
    }

    for (let i = 0; i < safeCost; i += 1) active.push(safeNow);
    // LRU: aktif istemci her isteğinde sona taşınır; tahliye en uzun süredir
    // görülmeyen anahtardan yapılır, böylece IP rotasyonu meşru kullanıcıyı atamaz.
    this.hits.delete(key);
    this.hits.set(key, active);
    while (this.hits.size > MAX_TRACKED_CLIENTS) {
      const oldestKey = this.hits.keys().next().value;
      if (oldestKey === undefined) break;
      this.hits.delete(oldestKey);
    }

    return {
      allowed: true,
      remaining: Math.max(0, this.maxRequests - active.length),
      retryAfterSeconds: 0,
    };
  }
}

/**
 * Deployment-wide rate-limit port (P1-2 / Aşama B).
 *
 * `InMemoryRateLimitStore` keeps the current single-instance behaviour. A
 * future Redis/Upstash adapter must implement the same atomic `consume`
 * contract: one operation checks and records the cost, returns a positive
 * integer `retryAfterSeconds` when blocked, and rejects on infrastructure
 * failure. Callers must fail closed (503) when the store rejects; the limiter
 * must never fail open silently.
 */
export interface RateLimitRequest {
  /** Normalized, non-raw client key (already IP-normalized by the caller). */
  key: string;
  /** Endpoint cost; defaults to 1 when invalid. */
  cost: number;
  /** Epoch milliseconds. */
  now: number;
}

export interface RateLimitDecision {
  allowed: boolean;
  remaining: number;
  retryAfterSeconds: number;
}

export interface RateLimitStore {
  consume(request: RateLimitRequest): Promise<RateLimitDecision>;
}

export class InMemoryRateLimitStore implements RateLimitStore {
  private readonly limiter: SlidingWindowRateLimiter;

  constructor(maxRequests = 180, windowMs = 60_000) {
    this.limiter = new SlidingWindowRateLimiter(maxRequests, windowMs);
  }

  async consume(request: RateLimitRequest): Promise<RateLimitDecision> {
    const key = typeof request?.key === 'string' && request.key.trim()
      ? request.key.trim()
      : 'unknown';
    const now = Number.isFinite(request?.now) ? request.now : Date.now();
    const cost = Number.isSafeInteger(request?.cost) && request.cost > 0 ? request.cost : 1;
    return this.limiter.check(key, now, cost);
  }
}

export const RATE_LIMIT_UNAVAILABLE_RETRY_AFTER_SECONDS = 5;

/** Safe fail-closed response used when a rate-limit store rejects. */
export function rateLimitUnavailablePayload(): { retryAfterSeconds: number; body: Record<string, unknown> } {
  return {
    retryAfterSeconds: RATE_LIMIT_UNAVAILABLE_RETRY_AFTER_SECONDS,
    body: {
      status_message: 'Hız sınırı deposu geçici olarak kullanılamıyor. Lütfen kısa süre sonra tekrar deneyin.',
      code: 'rate_limit_unavailable',
      retryAfterSeconds: RATE_LIMIT_UNAVAILABLE_RETRY_AFTER_SECONDS,
    },
  };
}

export function createTmdbRateLimitMiddleware(options: SecurityOptions = {}) {
  const bindHost = (options.bindHost ?? '127.0.0.1').trim() || '127.0.0.1';
  const rawEnvLimit = isAiStudioContainerEnv(process.env)
    ? undefined
    : process.env.CINETRACK_TMDB_RATE_LIMIT;
  const parsedEnvLimit =
    rawEnvLimit !== undefined && rawEnvLimit.trim() !== '' ? Number(rawEnvLimit) : NaN;

  const defaultMaxReq = !isLoopbackHostname(bindHost) ? 60 : 0;
  const configuredMaxReq =
    options.tmdbRateLimitMax !== undefined
      ? options.tmdbRateLimitMax
      : options.rateLimitMaxRequests !== undefined
        ? options.rateLimitMaxRequests
        : Number.isFinite(parsedEnvLimit) && parsedEnvLimit >= 0
          ? parsedEnvLimit
          : undefined;
  // Keep the advertised limit identical to the effective limiter configuration.
  // Explicit zero/negative values retain the documented disabled behavior.
  const maxReq =
    configuredMaxReq === undefined || !Number.isFinite(configuredMaxReq)
      ? defaultMaxReq
      : configuredMaxReq <= 0
        ? 0
        : Math.max(1, Math.floor(configuredMaxReq));

  // Localhost personal default: disabled (no-op) unless explicitly enabled via options, env, or non-loopback host
  if (maxReq <= 0) {
    return (_req: Request, _res: Response, next: NextFunction): void => {
      next();
    };
  }

  const windowMs =
    options.tmdbRateLimitWindowMs ??
    options.rateLimitWindowMs ??
    (Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS) > 0
      ? Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS)
      : 60_000);
  const limiter = new SlidingWindowRateLimiter(maxReq, windowMs);

  return (req: Request, res: Response, next: NextFunction): void => {
    const clientIp = getTrustedClientIp(req, options);

    const rawPath = (req as Request & { query?: Record<string, unknown> }).query?.path;
    const endpoint = typeof rawPath === 'string' ? rawPath : '';
    const verdict = limiter.check(clientIp, Date.now(), getTmdbRequestCost(endpoint));
    res.setHeader('X-RateLimit-Limit', String(maxReq));
    res.setHeader('X-RateLimit-Remaining', String(verdict.remaining));

    if (!verdict.allowed) {
      const retryAfter = Number.isFinite(verdict.retryAfterSeconds) && verdict.retryAfterSeconds > 0
        ? Math.trunc(verdict.retryAfterSeconds)
        : 1;
      res.setHeader('Retry-After', String(retryAfter));
      res.setHeader('X-CineTrack-Source', 'error');
      res.status(429).json({
        status_message: `Çok fazla TMDB isteği gönderildi. Lütfen ${verdict.retryAfterSeconds} saniye sonra tekrar deneyin.`,
        code: 'rate_limit_exceeded',
        retryAfterSeconds: Number.isFinite(verdict.retryAfterSeconds) && verdict.retryAfterSeconds > 0
          ? Math.trunc(verdict.retryAfterSeconds)
          : 1,
      });
      return;
    }
    next();
  };
}
