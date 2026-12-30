/**
 * Round 22 — Güvenilir istemci IP'si, Retry-After ve header güvenlik testleri.
 *
 * Çevrimdışıdır; gerçek TMDB veya Vercel davranışını doğrulamaz.
 */

import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import express from 'express';

import {
  getTrustedClientIp,
  isValidClientIp,
  SlidingWindowRateLimiter,
  createTmdbRateLimitMiddleware,
} from '../src/server/security.ts';
import { createTmdbProxyService } from '../src/server/tmdb-proxy.ts';
import handler from '../tmdb-proxy-service/api/[...path].ts';

const SERVER_KEY = 'round22-server-key';

function fakeReq(headers = {}, socketAddress = '203.0.113.9') {
  return {
    headers: Object.fromEntries(
      Object.entries(headers).map(([key, value]) => [key.toLowerCase(), value])
    ),
    socket: { remoteAddress: socketAddress },
    ip: socketAddress,
  };
}

test('R22: güvenilir platform IP başlığı kullanılır; spoofed X-Forwarded-For yok sayılır', () => {
  const req = fakeReq({
    'x-vercel-forwarded-for': '2001:db8::42',
    'x-forwarded-for': '198.51.100.7, 198.51.100.8',
  });
  assert.equal(getTrustedClientIp(req, { trustPlatformHeaders: true }), '2001:db8::42');

  const spoofed = fakeReq({
    'x-forwarded-for': '198.51.100.7, 198.51.100.8',
  });
  assert.equal(getTrustedClientIp(spoofed, { trustPlatformHeaders: true }), '203.0.113.9');
});

test('R22: boş, geçersiz ve çoklu IP başlıkları güvenli fallback kullanır', () => {
  assert.equal(isValidClientIp(''), false);
  assert.equal(isValidClientIp('not-an-ip'), false);
  assert.equal(isValidClientIp('203.0.113.9'), true);
  assert.equal(isValidClientIp('2001:db8::1'), true);

  assert.equal(getTrustedClientIp(fakeReq({ 'x-real-ip': '' }), { trustPlatformHeaders: true }), '203.0.113.9');
  assert.equal(getTrustedClientIp(fakeReq({ 'x-real-ip': 'definitely-not-ip' }), { trustPlatformHeaders: true }), '203.0.113.9');
  assert.equal(
    getTrustedClientIp(fakeReq({ 'x-vercel-forwarded-for': 'bad, 198.51.100.5' }), { trustPlatformHeaders: true }),
    '198.51.100.5'
  );
  assert.equal(getTrustedClientIp(fakeReq({}, '2001:db8::7')), '2001:db8::7');
});

test('R22: başlık değiştirerek kota aşma girişimi aynı fallback kovasında kalır', () => {
  const limiter = new SlidingWindowRateLimiter(2, 60_000);
  const now = 1_000_000;
  const ip = getTrustedClientIp(fakeReq({ 'x-forwarded-for': '198.51.100.1' }));
  assert.equal(limiter.check(ip, now, 1).allowed, true);
  const rotatedIp = getTrustedClientIp(fakeReq({ 'x-forwarded-for': '198.51.100.2' }));
  assert.equal(rotatedIp, ip);
  assert.equal(limiter.check(rotatedIp, now + 1, 2).allowed, false);
});

test('R22: Retry-After boş aktif kayıt ve yüksek maliyet durumunda geçerlidir', () => {
  const limiter = new SlidingWindowRateLimiter(2, 60_000);
  const now = 2_000_000;
  const blocked = limiter.check('client', now, 5);
  assert.equal(blocked.allowed, false);
  assert.equal(Number.isFinite(blocked.retryAfterSeconds), true);
  assert.equal(blocked.retryAfterSeconds >= 1, true);
  assert.equal(blocked.retryAfterSeconds <= 60, true);
});

test('R22: rate limit değeri 1 ve pencere sınır durumları güvenli kalır', () => {
  const limiter = new SlidingWindowRateLimiter(1, 60_000);
  const now = 3_000_000;
  assert.equal(limiter.check('c', now, 1).allowed, true);
  const full = limiter.check('c', now + 1, 1);
  assert.equal(full.allowed, false);
  assert.equal(full.retryAfterSeconds >= 1, true);

  // Pencere dolmak üzere: kalan süre 1 ms olsa bile en az 1 sn döner.
  const near = new SlidingWindowRateLimiter(1, 60_000);
  const base = 4_000_000;
  assert.equal(near.check('c2', base, 1).allowed, true);
  const nearBlocked = near.check('c2', base + 59_999, 1);
  assert.equal(nearBlocked.allowed, false);
  assert.equal(nearBlocked.retryAfterSeconds, 1);

  // Pencere tamamen dolmuş: eski kayıt düşer, istek kabul edilir.
  const expired = new SlidingWindowRateLimiter(1, 60_000);
  assert.equal(expired.check('c3', base, 1).allowed, true);
  assert.equal(expired.check('c3', base + 60_001, 1).allowed, true);
});

test('R22: Vercel handler Retry-After değeri NaN/Infinity/0/negatif olamaz', async () => {
  const ip = '203.0.113.99';
  const server = http.createServer((req, res) => handler(req, res));
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    // search/multi maliyeti 2'dir; varsayılan limit 60 olduğu için 31 istek yeter.
    const url = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/search/multi')}&query=matrix`;
    const responses = [];
    for (let i = 0; i < 35; i += 1) {
      responses.push(await fetch(url, { headers: { 'x-vercel-forwarded-for': ip } }));
    }
    const limited = responses.find((res) => res.status === 429);
    assert.ok(limited, 'rate limit tetiklenmeli');
    const retryAfter = limited.headers.get('retry-after');
    const retryAfterNumber = Number(retryAfter);
    assert.equal(retryAfter !== null, true);
    assert.equal(Number.isFinite(retryAfterNumber), true);
    assert.equal(retryAfterNumber > 0, true);
    assert.equal(Number.isInteger(retryAfterNumber), true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22: istemci başlıkları upstream TMDB isteğine taşınmaz', async () => {
  const calls = [];
  const service = createTmdbProxyService({
    tmdbApiKey: SERVER_KEY,
    fetchImpl: async (url, init) => {
      calls.push({ url: String(url), init });
      return new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      });
    },
  });
  const app = express();
  app.get('/api/tmdb', service.handleTmdb);
  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    const res = await fetch(`http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/discover/movie')}`, {
      headers: {
        Authorization: 'Bearer attacker-token',
        'X-CineTrack-Token': 'attacker-token',
        'X-Forwarded-Host': 'evil.example',
        Host: 'evil.example',
        Cookie: 'session=attacker',
      },
    });
    assert.equal(res.status, 200);
    assert.equal(calls.length, 1);
    assert.equal(calls[0].init?.headers, undefined);
    assert.equal(calls[0].url.includes('attacker-token'), false);
    assert.equal(calls[0].url.includes('evil.example'), false);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});

test('R22: Express rate limit middleware güvenilir IP kullanır ve 429 Retry-After üretir', async () => {
  const app = express();
  app.get(
    '/api/tmdb',
    createTmdbRateLimitMiddleware({
      bindHost: '0.0.0.0',
      tmdbRateLimitMax: 2,
      tmdbRateLimitWindowMs: 60_000,
    }),
    (_req, res) => res.json({ ok: true })
  );
  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    const url = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`;
    const r1 = await fetch(url, { headers: { 'x-forwarded-for': '198.51.100.9' } });
    const r2 = await fetch(url, { headers: { 'x-forwarded-for': '198.51.100.10' } });
    const r3 = await fetch(url, { headers: { 'x-forwarded-for': '198.51.100.11' } });
    assert.equal(r1.status, 200);
    assert.equal(r2.status, 200);
    assert.equal(r3.status, 429);
    const retryAfter = Number(r3.headers.get('retry-after'));
    assert.equal(Number.isInteger(retryAfter) && retryAfter > 0, true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
