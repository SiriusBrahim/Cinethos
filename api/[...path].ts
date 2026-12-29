import express, { type RequestHandler } from 'express';
import { createTmdbProxyService, getTmdbRequestCost } from '../src/server/tmdb-proxy.ts';
import {
  getTrustedClientIp,
  InMemoryRateLimitStore,
  rateLimitUnavailablePayload,
} from '../src/server/security.ts';

// Dedicated Vercel Node Function. Android remains disconnected until explicitly configured.
const app = express();
app.disable('x-powered-by');

const configuredLimit = Number(process.env.CINETRACK_TMDB_RATE_LIMIT ?? 60);
const rateLimitMax = Number.isSafeInteger(configuredLimit) && configuredLimit > 0 ? configuredLimit : 60;
const configuredWindow = Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS ?? 60_000);
const rateLimitWindowMs = Number.isSafeInteger(configuredWindow) && configuredWindow > 0 ? configuredWindow : 60_000;

// Vercel provides the trusted platform IP headers. This in-memory store is per
// warm function instance; a future RateLimitStore adapter (Redis/Upstash) can
// replace it without changing the endpoint contract. Store failures fail closed.
const rateLimitStore = new InMemoryRateLimitStore(rateLimitMax, rateLimitWindowMs);
const rateLimit: RequestHandler = (req, res, next) => {
  const clientIp = getTrustedClientIp(req as any, {
    trustPlatformHeaders: true,
    trustProxy: false,
  });
  const rawPath = (req.query as Record<string, unknown> | undefined)?.path;
  const endpoint = typeof rawPath === 'string' ? rawPath : '';
  res.setHeader('X-RateLimit-Limit', String(rateLimitMax));

  void rateLimitStore
    .consume({
      key: clientIp,
      cost: getTmdbRequestCost(endpoint),
      now: Date.now(),
    })
    .then((verdict) => {
      res.setHeader('X-RateLimit-Remaining', String(verdict.remaining));
      if (!verdict.allowed) {
        const retryAfter = Number.isFinite(verdict.retryAfterSeconds) && verdict.retryAfterSeconds > 0
          ? Math.trunc(verdict.retryAfterSeconds)
          : 1;
        res.setHeader('Retry-After', String(retryAfter));
        res.setHeader('X-CineTrack-Source', 'error');
        res.status(429).json({
          status_message: 'Çok fazla TMDB isteği gönderildi. Lütfen daha sonra tekrar deneyin.',
          code: 'rate_limit_exceeded',
          retryAfterSeconds: retryAfter,
        });
        return;
      }
      next();
    })
    .catch(() => {
      const unavailable = rateLimitUnavailablePayload();
      res.setHeader('Retry-After', String(unavailable.retryAfterSeconds));
      res.setHeader('X-RateLimit-Remaining', '0');
      res.setHeader('X-CineTrack-Source', 'error');
      res.status(503).json(unavailable.body);
    });
};

const proxy = createTmdbProxyService({ tmdbApiKey: process.env.TMDB_API_KEY ?? '' });

app.get('/api/tmdb-status', proxy.handleStatus);
app.get('/api/tmdb', rateLimit, proxy.handleTmdb);
app.get('/api/tmdb-image', rateLimit, proxy.handleTmdbImage);

export default app;
