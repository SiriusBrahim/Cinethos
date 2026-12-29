import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import express from 'express';

import { getTrustedClientIp, compileTrustProxyValue } from '../src/server/security.ts';
import { createTmdbRateLimitMiddleware } from '../src/server/security.ts';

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
