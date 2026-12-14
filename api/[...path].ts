import express from 'express';
import { createTmdbProxyService } from '../src/server/tmdb-proxy.ts';
import { createTmdbRateLimitMiddleware } from '../src/server/security.ts';

// Dedicated Vercel Node Function. Android remains disconnected until explicitly configured.
const app = express();
app.disable('x-powered-by');
app.set('trust proxy', 1);

const configuredLimit = Number(process.env.CINETRACK_TMDB_RATE_LIMIT ?? 60);
const rateLimitMax = Number.isSafeInteger(configuredLimit) && configuredLimit > 0 ? configuredLimit : 60;
const configuredWindow = Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS ?? 60_000);
const rateLimitWindowMs = Number.isSafeInteger(configuredWindow) && configuredWindow > 0 ? configuredWindow : 60_000;

const proxy = createTmdbProxyService({ tmdbApiKey: process.env.TMDB_API_KEY ?? '' });
const rateLimit = createTmdbRateLimitMiddleware({
  bindHost: '0.0.0.0',
  trustProxy: true,
  tmdbRateLimitMax: rateLimitMax,
  tmdbRateLimitWindowMs: rateLimitWindowMs,
});

app.get('/api/tmdb-status', proxy.handleStatus);
app.get('/api/tmdb', rateLimit, proxy.handleTmdb);
app.get('/api/tmdb-image', rateLimit, proxy.handleTmdbImage);

export default app;
