import express, { type RequestHandler } from 'express';
import { createTmdbProxyService, getTmdbRequestCost } from '../src/server/tmdb-proxy.ts';

// Dedicated Vercel Node Function. Android remains disconnected until explicitly configured.
const app = express();
app.disable('x-powered-by');

const configuredLimit = Number(process.env.CINETRACK_TMDB_RATE_LIMIT ?? 60);
const rateLimitMax = Number.isSafeInteger(configuredLimit) && configuredLimit > 0 ? configuredLimit : 60;
const configuredWindow = Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS ?? 60_000);
const rateLimitWindowMs = Number.isSafeInteger(configuredWindow) && configuredWindow > 0 ? configuredWindow : 60_000;

// Vercel provides x-forwarded-for. This in-memory limiter is per warm function
// instance; use Vercel Firewall for a deployment-wide limit if traffic grows.
const requestTimes = new Map<string, number[]>();
const rateLimit: RequestHandler = (req, res, next) => {
  const forwardedFor = req.headers['x-forwarded-for'];
  const clientIp = (typeof forwardedFor === 'string' ? forwardedFor.split(',')[0].trim() : '') ||
    req.socket.remoteAddress ||
    'unknown';
  const now = Date.now();
  const active = (requestTimes.get(clientIp) ?? []).filter((timestamp) => timestamp > now - rateLimitWindowMs);
  const rawPath = (req.query as Record<string, unknown> | undefined)?.path;
  const endpoint = typeof rawPath === 'string' ? rawPath : '';
  const cost = getTmdbRequestCost(endpoint);

  if (active.length + cost > rateLimitMax) {
    const retryAfter = Math.max(1, Math.ceil((active[0] + rateLimitWindowMs - now) / 1000));
    res.setHeader('Retry-After', String(retryAfter));
    res.setHeader('X-RateLimit-Limit', String(rateLimitMax));
    res.setHeader('X-RateLimit-Remaining', '0');
    res.setHeader('X-CineTrack-Source', 'error');
    res.status(429).json({
      status_message: 'Çok fazla TMDB isteği gönderildi. Lütfen daha sonra tekrar deneyin.',
      code: 'rate_limit_exceeded',
      retryAfterSeconds: retryAfter,
    });
    return;
  }

  for (let i = 0; i < cost; i += 1) active.push(now);
  requestTimes.set(clientIp, active);
  if (requestTimes.size > 5_000) {
    for (const [ip, times] of requestTimes) {
      if (!times.some((timestamp) => timestamp > now - rateLimitWindowMs)) requestTimes.delete(ip);
    }
  }
  res.setHeader('X-RateLimit-Limit', String(rateLimitMax));
  res.setHeader('X-RateLimit-Remaining', String(Math.max(0, rateLimitMax - active.length)));
  next();
};

const proxy = createTmdbProxyService({ tmdbApiKey: process.env.TMDB_API_KEY ?? '' });

app.get('/api/tmdb-status', proxy.handleStatus);
app.get('/api/tmdb', rateLimit, proxy.handleTmdb);
app.get('/api/tmdb-image', rateLimit, proxy.handleTmdbImage);

export default app;
