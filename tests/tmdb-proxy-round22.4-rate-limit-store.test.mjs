/**
 * Round 22.4 — RateLimitStore port contract and proxy mirror sync check.
 *
 * Offline only; no Redis/Upstash or live services are contacted.
 */
import test from 'node:test';
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import {
  InMemoryRateLimitStore,
  RATE_LIMIT_UNAVAILABLE_RETRY_AFTER_SECONDS,
  rateLimitUnavailablePayload,
} from '../src/server/security.ts';
import {
  getTmdbRequestCost,
  createTmdbProxyService,
} from '../src/server/tmdb-proxy.ts';
import handler, { createStandaloneHandler } from '../tmdb-proxy-service/api/[...path].ts';
import { createRateLimitMiddleware, createRootApp } from '../api/[...path].ts';

const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');

test('R22.4: InMemoryRateLimitStore implements the async RateLimitStore contract', async () => {
  const store = new InMemoryRateLimitStore(2, 60_000);
  const now = 10_000_000;
  const first = await store.consume({ key: '203.0.113.7', cost: 1, now });
  const second = await store.consume({ key: '203.0.113.7', cost: 1, now: now + 1 });
  const blocked = await store.consume({ key: '203.0.113.7', cost: 1, now: now + 2 });
  assert.equal(first.allowed, true);
  assert.equal(first.remaining, 1);
  assert.equal(second.allowed, true);
  assert.equal(second.remaining, 0);
  assert.equal(blocked.allowed, false);
  assert.equal(blocked.remaining, 0);
  assert.equal(Number.isInteger(blocked.retryAfterSeconds), true);
  assert.equal(blocked.retryAfterSeconds > 0, true);
  assert.equal(blocked.retryAfterSeconds <= 60, true);
});

test('R22.4: store isolates keys and rejects cost above the limit', async () => {
  const store = new InMemoryRateLimitStore(3, 60_000);
  const now = 20_000_000;
  const a = await store.consume({ key: 'a', cost: 3, now });
  const b = await store.consume({ key: 'b', cost: 1, now });
  assert.equal(a.allowed, true);
  assert.equal(b.allowed, true);
  const tooCostly = await store.consume({ key: 'c', cost: 10, now });
  assert.equal(tooCostly.allowed, false);
  assert.equal(tooCostly.remaining, 0);
});

test('R22.4: sanitizes invalid request fields instead of disabling the limiter', async () => {
  const store = new InMemoryRateLimitStore(1, 60_000);
  const now = 30_000_000;
  const first = await store.consume({ key: '', cost: 0, now: Number.NaN });
  const second = await store.consume({ key: '', cost: -5, now: now + 1 });
  assert.equal(first.allowed, true, 'first request in the unknown bucket is allowed');
  assert.equal(second.allowed, false, 'invalid cost must be coerced to 1, not unlimited');
});

test('R22.4: fail-closed payload has a safe error code and positive Retry-After', () => {
  const payload = rateLimitUnavailablePayload();
  assert.equal(RATE_LIMIT_UNAVAILABLE_RETRY_AFTER_SECONDS, 5);
  assert.equal(payload.retryAfterSeconds, 5);
  assert.equal(payload.body.code, 'rate_limit_unavailable');
  assert.equal(payload.body.retryAfterSeconds, 5);
  assert.equal(JSON.stringify(payload.body).includes('http'), false);
});

test('R22.4: root and standalone proxy source mirror is drift-free', () => {
  const output = execFileSync(
    process.execPath,
    [path.join(repoRoot, 'scripts/sync-tmdb-proxy.mjs'), '--check'],
    { cwd: repoRoot, encoding: 'utf8' }
  );
  assert.match(output, /in sync/);
});

test('R22.4: status and 404 paths stay free while proxy costs match between handlers', async () => {
  assert.equal(getTmdbRequestCost('/search/multi'), 2);
  assert.equal(getTmdbRequestCost('/movie/550'), 2);
  assert.equal(getTmdbRequestCost('/movie/550/similar'), 2);
  assert.equal(getTmdbRequestCost('/discover/movie'), 1);

  // Standalone handler: status checks do not consume quota and 404s do not either.
  const server = http.createServer((req, res) => handler(req, res));
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    const headers = { 'x-vercel-forwarded-for': '203.0.113.241' };
    for (let i = 0; i < 65; i += 1) {
      const status = await fetch(`http://127.0.0.1:${port}/api/tmdb-status`, { headers });
      assert.equal(status.status, 200);
      const missing = await fetch(`http://127.0.0.1:${port}/api/not-found`, { headers });
      assert.equal(missing.status, 404);
    }
    // First real proxy request must still see the full 60-request quota.
    // No upstream key is configured in tests, so the proxy returns demo data
    // (status 200) without external network access.
    const res = await fetch(
      `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`,
      { headers }
    );
    assert.notEqual(res.status, 429);
    assert.equal(res.headers.get('x-ratelimit-remaining'), '59');
    assert.equal(res.headers.get('x-ratelimit-limit'), '60');
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22.4: rejecting store returns fail-closed 503 with safe body on both real handlers', async () => {
  for (const kind of ['root', 'standalone']) {
    const calls = [];
    const rejectingStore = {
      async consume(request) {
        calls.push(request);
        throw new Error('store down secret-store-token https://redis.internal.example');
      },
    };
    const appOrHandler = kind === 'root'
      ? createRootApp(rejectingStore)
      : createStandaloneHandler(rejectingStore);
    const server = http.createServer(appOrHandler);
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
    const { port } = server.address();
    try {
      const res = await fetch(
        `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/search/multi?query=x')}`,
        { headers: { 'x-vercel-forwarded-for': '203.0.113.242' } }
      );
      assert.equal(res.status, 503, `${kind}: store rejection must fail closed`);
      assert.equal(res.headers.get('retry-after'), '5', `${kind}: Retry-After must be 5`);
      assert.equal(res.headers.get('x-ratelimit-remaining'), '0');
      assert.equal(res.headers.get('x-ratelimit-limit'), '60');
      assert.equal(res.headers.get('x-cinetrack-source'), 'error');
      const body = await res.json();
      assert.equal(body.code, 'rate_limit_unavailable');
      assert.equal(body.retryAfterSeconds, 5);
      assert.equal(typeof body.status_message, 'string');
      assert.ok(body.status_message.length > 0);
      const serialized = JSON.stringify(body);
      assert.equal(serialized.includes('secret-store-token'), false);
      assert.equal(serialized.includes('redis.internal.example'), false);
      assert.equal(serialized.includes('http'), false);
      assert.equal(serialized.includes('Error'), false);
      assert.equal(calls.length, 1);
      assert.equal(calls[0].cost, 2, 'search requests must keep cost 2');
    } finally {
      await new Promise((resolve) => server.close(resolve));
    }
  }
});

test('R22.4: next() errors are forwarded to Express, not converted to rate_limit_unavailable', async () => {
  const middleware = createRateLimitMiddleware(new InMemoryRateLimitStore(10, 60_000), 10);
  const headers = new Map();
  const res = {
    statusCode: undefined,
    body: undefined,
    setHeader(name, value) {
      headers.set(name, String(value));
      return res;
    },
    status(code) {
      res.statusCode = code;
      return res;
    },
    json(value) {
      res.body = value;
      return res;
    },
  };
  const req = {
    query: { path: '/discover/movie' },
    headers: { 'x-vercel-forwarded-for': '203.0.113.243' },
    socket: {},
  };
  const errors = [];
  let nextCalls = 0;
  const next = (error) => {
    nextCalls += 1;
    if (error) {
      errors.push(error);
      return;
    }
    throw new Error('downstream failed');
  };

  middleware(req, res, next);
  await new Promise((resolve) => setTimeout(resolve, 20));

  assert.equal(nextCalls, 2, 'first next() throws, second next(error) forwards it');
  assert.equal(errors.length, 1);
  assert.match(String(errors[0]), /downstream failed/);
  assert.equal(res.statusCode, undefined, 'downstream failure must not send 503');
  assert.equal(res.body, undefined, 'downstream failure must not write rate_limit_unavailable');
});

test('R22.4: proxy service keeps manual redirect and does not leak upstream error secrets', async () => {
  const calls = [];
  const service = createTmdbProxyService({
    tmdbApiKey: 'secret-store-test-key',
    fetchImpl: async (url, init) => {
      calls.push({ url: String(url), init });
      return new Response(
        JSON.stringify({ status_message: 'upstream failed at https://api.themoviedb.org/3?api_key=secret-store-test-key' }),
        { status: 500, headers: { 'Content-Type': 'application/json' } }
      );
    },
  });
  const express = (await import('express')).default;
  const app = express();
  app.get('/api/tmdb', service.handleTmdb);
  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    const res = await fetch(
      `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/discover/movie')}`
    );
    assert.equal(calls.length, 1);
    assert.equal(calls[0].init?.redirect, 'manual');
    const body = await res.text();
    assert.equal(body.includes('secret-store-test-key'), false);
    assert.equal(body.includes('api.themoviedb.org'), false);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
