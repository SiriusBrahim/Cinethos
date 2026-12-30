import type { IncomingMessage, ServerResponse } from 'node:http';
import type { Request, Response } from 'express';
import { createTmdbProxyService, getTmdbRequestCostFromQueryValue } from '../src/server/tmdb-proxy.ts';
import {
  getTrustedClientIp,
  InMemoryRateLimitStore,
  rateLimitUnavailablePayload,
  type RateLimitStore,
} from '../src/server/security.ts';

type QueryValue = string | string[];
type ProxyRequest = Request & { query: Record<string, QueryValue> };

function readQuery(req: IncomingMessage): Record<string, QueryValue> {
  const url = new URL(req.url ?? '/', 'https://cinethos.invalid');
  const query: Record<string, QueryValue> = {};
  for (const [key, value] of url.searchParams.entries()) {
    if (key === '_vercel_share') continue;
    const previous = query[key];
    if (previous === undefined) query[key] = value;
    else if (Array.isArray(previous)) previous.push(value);
    else query[key] = [previous, value];
  }
  return query;
}

function createResponseAdapter(res: ServerResponse): Response {
  const adapter = {
    setHeader(name: string, value: string | number | readonly string[]) {
      res.setHeader(name, value);
      return adapter;
    },
    status(code: number) {
      res.statusCode = code;
      return adapter;
    },
    json(value: unknown) {
      if (!res.hasHeader('Content-Type')) {
        res.setHeader('Content-Type', 'application/json; charset=utf-8');
      }
      res.end(JSON.stringify(value));
      return adapter;
    },
    send(value: string | Buffer) {
      res.end(value);
      return adapter;
    },
  };
  return adapter as unknown as Response;
}

const proxy = createTmdbProxyService({ tmdbApiKey: process.env.TMDB_API_KEY ?? '' });
const configuredLimit = Number(process.env.CINETRACK_TMDB_RATE_LIMIT ?? 60);
const rateLimitMax = Number.isSafeInteger(configuredLimit) && configuredLimit > 0 ? configuredLimit : 60;
const configuredWindow = Number(process.env.CINETRACK_TMDB_RATE_WINDOW_MS ?? 60_000);
const rateLimitWindowMs = Number.isSafeInteger(configuredWindow) && configuredWindow > 0 ? configuredWindow : 60_000;
export function createStandaloneHandler(
  rateLimitStore: RateLimitStore
): (req: IncomingMessage, res: ServerResponse) => Promise<void> {
  return async function handler(req: IncomingMessage, res: ServerResponse): Promise<void> {
  if (req.method !== 'GET') {
    res.statusCode = 405;
    res.setHeader('Allow', 'GET');
    res.end('Method Not Allowed');
    return;
  }

  const requestUrl = new URL(req.url ?? '/', 'https://cinethos.invalid');
  const requestPath = requestUrl.pathname;
  const proxyReq = Object.assign(req, { query: readQuery(req) }) as ProxyRequest;
  const proxyRes = createResponseAdapter(res);

  if (requestPath === '/api/tmdb-status') {
    // Status is a cheap local read; it must not consume the upstream TMDB quota.
    proxy.handleStatus(proxyReq, proxyRes);
    return;
  }
  if (requestPath !== '/api/tmdb' && requestPath !== '/api/tmdb-image') {
    res.statusCode = 404;
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify({ error: 'Not Found' }));
    return;
  }

  // Rate limit only endpoints that call upstream TMDB, matching the root handler.
  const endpointParams = requestUrl.searchParams.getAll('path');
  const cost = getTmdbRequestCostFromQueryValue(endpointParams);
  const clientIp = getTrustedClientIp(req as unknown as Request, {
    trustPlatformHeaders: true,
    trustProxy: false,
  });
  res.setHeader('X-RateLimit-Limit', String(rateLimitMax));

  let verdict;
  try {
    verdict = await rateLimitStore.consume({
      key: clientIp,
      cost,
      now: Date.now(),
    });
  } catch {
    // Store failure must not silently disable protection: fail closed.
    const unavailable = rateLimitUnavailablePayload();
    res.statusCode = 503;
    res.setHeader('Retry-After', String(unavailable.retryAfterSeconds));
    res.setHeader('X-RateLimit-Remaining', '0');
    res.setHeader('X-CineTrack-Source', 'error');
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify(unavailable.body));
    return;
  }
  res.setHeader('X-RateLimit-Remaining', String(verdict.remaining));

  if (!verdict.allowed) {
    const retryAfter = Number.isFinite(verdict.retryAfterSeconds) && verdict.retryAfterSeconds > 0
      ? Math.trunc(verdict.retryAfterSeconds)
      : 1;
    res.statusCode = 429;
    res.setHeader('Retry-After', String(retryAfter));
    res.setHeader('X-RateLimit-Remaining', '0');
    res.setHeader('X-CineTrack-Source', 'error');
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.end(JSON.stringify({
      status_message: 'Çok fazla TMDB isteği gönderildi. Lütfen daha sonra tekrar deneyin.',
      code: 'rate_limit_exceeded',
      retryAfterSeconds: retryAfter,
    }));
    return;
  }

  if (requestPath === '/api/tmdb') {
    await proxy.handleTmdb(proxyReq, proxyRes);
    return;
  }
  await proxy.handleTmdbImage(proxyReq, proxyRes);
  };
}

export default createStandaloneHandler(new InMemoryRateLimitStore(rateLimitMax, rateLimitWindowMs));
