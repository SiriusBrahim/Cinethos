import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import express from 'express';

import { getTrustedClientIp, compileTrustProxyValue } from '../src/server/security.ts';
import { createTmdbRateLimitMiddleware, SlidingWindowRateLimiter } from '../src/server/security.ts';

function listen(app) {
  return new Promise((resolve) => {
    const server = http.createServer(app);
    server.listen(0, '127.0.0.1', () => resolve({ server, port: server.address().port }));
  });
}

test('R22.2: trustProxy false iken sahte XFF yeni kova oluşturmaz', async () => {
  const app = express();
  app.set('trust proxy', false);
  app.get('/api/tmdb', createTmdbRateLimitMiddleware({ bindHost: '0.0.0.0', tmdbRateLimitMax: 2, tmdbRateLimitWindowMs: 60000 }), (_req, res) => res.json({ ok: true }));
  const { server, port } = await listen(app);
  try {
    const base = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`;
    const r1 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.1' } });
    const r2 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.2' } });
    const r3 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.3' } });
    assert.equal(r1.status, 200);
    assert.equal(r2.status, 200);
    assert.equal(r3.status, 429);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22.2: trustProxy true iken XFF zinciri Express politikasıyla çözülür', async () => {
  const app = express();
  app.set('trust proxy', true);
  app.get('/api/tmdb', createTmdbRateLimitMiddleware({ bindHost: '0.0.0.0', tmdbRateLimitMax: 2, tmdbRateLimitWindowMs: 60000 }), (_req, res) => res.json({ ok: true }));
  const { server, port } = await listen(app);
  try {
    const base = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`;
    const r1 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.1' } });
    const r2 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.2' } });
    const r3 = await fetch(base, { headers: { 'x-forwarded-for': '198.51.100.3' } });
    assert.equal(r1.status, 200);
    assert.equal(r2.status, 200);
    assert.equal(r3.status, 200);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22.2: güvenilmeyen proxy CIDR XFF değerini yok sayar', () => {
  const req = {
    headers: { 'x-forwarded-for': '198.51.100.7' },
    socket: { remoteAddress: '127.0.0.1' },
    app: { get: (key) => (key === 'trust proxy' ? '10.0.0.0/8' : undefined) },
  };
  // socket 127.0.0.1 güvenilmeyen proxy ağında değil; XFF yok sayılmalı
  assert.equal(getTrustedClientIp(req), '127.0.0.1');
});

test('R22.2: hop count yalnızca güvenilir proxy sayısını kullanır', () => {
  const trust = compileTrustProxyValue(1);
  assert.equal(typeof trust, 'function');
  const req = {
    headers: { 'x-forwarded-for': '198.51.100.1, 198.51.100.2' },
    socket: { remoteAddress: '127.0.0.1' },
  };
  // 1 hop güven: en sağdaki proxy adresi istemci olarak kalır
  const ip = getTrustedClientIp(req, { trustProxy: 1 });
  assert.equal(ip, '198.51.100.2');
});

test('R22.2: predicate false iken XFF yok sayılır', () => {
  const req = {
    headers: { 'x-forwarded-for': '198.51.100.9' },
    socket: { remoteAddress: '203.0.113.5' },
  };
  assert.equal(getTrustedClientIp(req, { trustProxy: () => false }), '203.0.113.5');
});

test('R22.2: platform header açıkken spoofed XFF yok sayılır', () => {
  const req = {
    headers: {
      'x-vercel-forwarded-for': '2001:db8::42',
      'x-forwarded-for': '198.51.100.7, 198.51.100.8',
    },
    socket: { remoteAddress: '203.0.113.9' },
  };
  assert.equal(getTrustedClientIp(req, { trustPlatformHeaders: true, trustProxy: false }), '2001:db8::42');
});


test('R22.3: tek parametreli Express callback address alır', async () => {
  const app = express();
  app.set('trust proxy', (address) => address === '127.0.0.1');
  app.get('/client-ip', (req, res) => res.json({ ip: getTrustedClientIp(req) }));
  const { server, port } = await listen(app);
  try {
    const response = await fetch(`http://127.0.0.1:${port}/client-ip`, {
      headers: { 'x-forwarded-for': '198.51.100.77' },
    });
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), { ip: '198.51.100.77' });
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22.3: tek parametreli callback false döndürürse socket IP korunur', () => {
  const trust = compileTrustProxyValue((address) => address === '10.0.0.1');
  assert.equal(trust?.('127.0.0.1', 0), false);
});

test('R22.3: iki parametreli callback address ve hop index alır', () => {
  const calls = [];
  const trust = compileTrustProxyValue((address, index) => {
    calls.push([address, index]);
    return address === '127.0.0.1' && index === 0;
  });
  assert.equal(trust?.('127.0.0.1', 0), true);
  assert.equal(trust?.('198.51.100.2', 1), false);
  assert.deepEqual(calls, [['127.0.0.1', 0], ['198.51.100.2', 1]]);
});

test('R22.3: trust callback exception güvenli biçimde false kabul edilir', () => {
  const trust = compileTrustProxyValue(() => {
    throw new Error('untrusted callback failure');
  });
  assert.equal(trust?.('127.0.0.1', 0), false);
});


test('R22.4: invalid limiter configuration falls back to safe defaults', () => {
  const limiter = new SlidingWindowRateLimiter(Number.NaN, Number.POSITIVE_INFINITY);
  for (let i = 0; i < 180; i += 1) {
    assert.equal(limiter.check('client-a', 10_000).allowed, true);
  }
  const blocked = limiter.check('client-a', 10_000);
  assert.equal(blocked.allowed, false);
  assert.equal(blocked.remaining, 0);
});

test('R22.4: fractional request limits are rounded down', () => {
  const limiter = new SlidingWindowRateLimiter(1.9, 1_000);
  assert.equal(limiter.check('client-b', 20_000).allowed, true);
  assert.equal(limiter.check('client-b', 20_000).allowed, false);
});


test('R22.5: invalid middleware limit uses and advertises the safe host default', async () => {
  const app = express();
  app.get('/api/tmdb', createTmdbRateLimitMiddleware({ bindHost: '0.0.0.0', tmdbRateLimitMax: Number.POSITIVE_INFINITY }), (_req, res) => res.json({ ok: true }));
  const { server, port } = await listen(app);
  try {
    const response = await fetch(`http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`);
    assert.equal(response.status, 200);
    assert.equal(response.headers.get('x-ratelimit-limit'), '60');
    assert.equal(response.headers.get('x-ratelimit-remaining'), '59');
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22.5: fractional middleware limit is normalized consistently', async () => {
  const app = express();
  app.get('/api/tmdb', createTmdbRateLimitMiddleware({ bindHost: '0.0.0.0', tmdbRateLimitMax: 1.9 }), (_req, res) => res.json({ ok: true }));
  const { server, port } = await listen(app);
  try {
    const url = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`;
    const first = await fetch(url);
    const second = await fetch(url);
    assert.equal(first.status, 200);
    assert.equal(first.headers.get('x-ratelimit-limit'), '1');
    assert.equal(second.status, 429);
    assert.equal(second.headers.get('x-ratelimit-limit'), '1');
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
