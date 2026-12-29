import express, { type RequestHandler } from 'express';
import { createTmdbProxyService, getTmdbRequestCost } from '../src/server/tmdb-proxy.ts';
import { getTrustedClientIp, SlidingWindowRateLimiter } from '../src/server/security.ts';

// Dedicated Vercel Node Function. Android remains disconnected until explicitly configured.
const app = express();
app.disable('x-powered-by');

const configuredLimit = Number(process.env.CINETRACK_TMDB_RATE_LIMIT ?? 60);
const rateLimitMax = Number.isSafeInteger(configuredLimit) && configuredLimit > 0 ? configuredLimit : 60;
const configuredWindow = Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS ?? 60_000);
const rateLimitWindowMs = Number.isSafeInteger(configuredWindow) && configuredWindow > 0 ? configuredWindow : 60_000;

// Vercel provides the trusted platform IP headers. This in-memory limiter is per
// warm function instance; use Vercel Firewall for a deployment-wide limit if
// traffic grows. The shared limiter keeps the same LRU bound as the Express app.
const limiter = new SlidingWindowRateLimiter(rateLimitMax, rateLimitWindowMs);
const rateLimit: RequestHandler = (req, res, next) => {
  const clientIp = getTrustedClientIp(req as any, {
    trustPlatformHeaders: true,
    trustProxy: false,
  });
  const rawPath = (req.query as Record<string, unknown> | undefined)?.path;
  const endpoint = typeof rawPath === 'string' ? rawPath : '';
  const verdict = limiter.check(clientIp, Date.now(), getTmdbRequestCost(endpoint));
  res.setHeader('X-RateLimit-Limit', String(rateLimitMax));
  res.setHeader('X-RateLimit-Remaining', String(verdict.remaining));

  if (!verdict.allowed) {
    const retryAfter = verdict.retryAfterSeconds;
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
};

const proxy = createTmdbProxyService({ tmdbApiKey: process.env.TMDB_API_KEY ?? '' });

app.get('/api/tmdb-status', proxy.handleStatus);
app.get('/api/tmdb', rateLimit, proxy.handleTmdb);
app.get('/api/tmdb-image', rateLimit, proxy.handleTmdbImage);

export default app;
