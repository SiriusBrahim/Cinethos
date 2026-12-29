import type { IncomingMessage, ServerResponse } from 'node:http';
import type { Request, Response } from 'express';
import { createTmdbProxyService, getTmdbRequestCost } from '../src/server/tmdb-proxy.ts';
import { getTrustedClientIp } from '../src/server/security.ts';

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
const requestTimes = new Map<string, number[]>();

export default async function handler(req: IncomingMessage, res: ServerResponse): Promise<void> {
  if (req.method !== 'GET') {
    res.statusCode = 405;
    res.setHeader('Allow', 'GET');
    res.end('Method Not Allowed');
    return;
  }

  const requestUrl = new URL(req.url ?? '/', 'https://cinethos.invalid');
  const endpointParam = requestUrl.searchParams.get('path');
  const cost = getTmdbRequestCost(endpointParam ?? '');
  const clientIp = getTrustedClientIp(req as unknown as Request, {
    trustPlatformHeaders: true,
    trustProxy: false,
  });
  const now = Date.now();
  const active = (requestTimes.get(clientIp) ?? []).filter(
    (timestamp) => timestamp > now - rateLimitWindowMs
  );

  if (active.length + cost > rateLimitMax) {
    const oldest = active.length > 0 ? active[0] : now;
    const retryAfterMs = oldest + rateLimitWindowMs - now;
    const retryAfter =
      Number.isFinite(retryAfterMs) && retryAfterMs > 0
        ? Math.max(1, Math.ceil(retryAfterMs / 1000))
        : 1;
    res.statusCode = 429;
    res.setHeader('Retry-After', String(retryAfter));
    res.setHeader('X-RateLimit-Limit', String(rateLimitMax));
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

  for (let i = 0; i < cost; i += 1) active.push(now);
  requestTimes.set(clientIp, active);
  if (requestTimes.size > 5_000) {
    for (const [ip, times] of requestTimes) {
      if (!times.some((timestamp) => timestamp > now - rateLimitWindowMs)) requestTimes.delete(ip);
    }
  }

  res.setHeader('X-RateLimit-Limit', String(rateLimitMax));
  res.setHeader('X-RateLimit-Remaining', String(Math.max(0, rateLimitMax - active.length)));

  const proxyReq = Object.assign(req, { query: readQuery(req) }) as ProxyRequest;
  const proxyRes = createResponseAdapter(res);
  const requestPath = requestUrl.pathname;

  if (requestPath === '/api/tmdb-status') {
    proxy.handleStatus(proxyReq, proxyRes);
    return;
  }
  if (requestPath === '/api/tmdb') {
    await proxy.handleTmdb(proxyReq, proxyRes);
    return;
  }
  if (requestPath === '/api/tmdb-image') {
    await proxy.handleTmdbImage(proxyReq, proxyRes);
    return;
  }

  res.statusCode = 404;
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.end(JSON.stringify({ error: 'Not Found' }));
}
