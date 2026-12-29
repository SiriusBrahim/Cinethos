/**
 * Round 21 — TMDB proxy güvenlik testleri (çevrimdışı, Mock/In-memory).
 *
 * Bu testler gerçek TMDB'ye çıkmaz; canlı bağlantı kanıtı değildir.
 * Kapsam: endpoint allowlist, path traversal/URL manipülasyonu, query ve
 * header doğrulaması, boyut/uzunluk/eşzamanlılık sınırları, güvenli hata
 * yanıtları ve hız sınırı (429 + Retry-After).
 */

import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import express from 'express';

import {
  createTmdbProxyService,
  getAllowedQueryKeys,
  getTmdbRequestCost,
  MAX_TMDB_REQUEST_URL_LENGTH,
  validateTmdbParam,
} from '../src/server/tmdb-proxy.ts';
import {
  SlidingWindowRateLimiter,
  createTmdbRateLimitMiddleware,
} from '../src/server/security.ts';

const SERVER_KEY = 'server-secret-test-key-123';
const ATTACKER_TOKEN = 'supersecrettoken-987654321';

async function startProxy(fetchImpl, extraOptions = {}) {
  const calls = [];
  const service = createTmdbProxyService({
    tmdbApiKey: SERVER_KEY,
    ...extraOptions,
    fetchImpl: async (url, init) => {
      calls.push({ url: String(url), init });
      return fetchImpl(url, init);
    },
  });
  const app = express();
  app.get('/api/tmdb', service.handleTmdb);
  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  return {
    baseUrl: `http://127.0.0.1:${port}/api/tmdb`,
    calls,
    async close() {
      await new Promise((resolve) => server.close(resolve));
    },
  };
}

function jsonResponse(body, status = 200, headers = {}) {
  return new Response(typeof body === 'string' ? body : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', ...headers },
  });
}

test('R21: izinli endpointler proxy üzerinden çalışır; hedef host sabittir', async () => {
  const ctx = await startProxy(async () => jsonResponse({ ok: true }));
  try {
    const allowed = [
      ['/discover/movie', 'with_genres=28&sort_by=primary_release_date.desc'],
      ['/discover/tv', 'with_genres=18&sort_by=first_air_date.asc'],
      ['/search/multi', 'query=matrix&page=1&include_adult=false'],
      ['/movie/550', 'append_to_response=credits,videos'],
      ['/tv/1399', 'append_to_response=credits'],
      ['/movie/550/similar', 'page=1'],
      ['/tv/1399/recommendations', 'page=1'],
      ['/movie/550/watch/providers', ''],
      ['/tv/1399/keywords', ''],
      ['/movie/550/external_ids', ''],
      ['/movie/27205/credits', ''],
      ['/tv/1399/season/1', ''],
      ['/genre/movie/list', 'language=tr-TR'],
      ['/person/101', ''],
      ['/person/101/combined_credits', ''],
      ['/trending/all/day', 'page=1'],
      ['/collection/155', ''],
      ['/movie/popular', 'page=1'],
      ['/movie/top_rated', 'page=1'],
      ['/movie/upcoming', 'page=1'],
      ['/movie/now_playing', 'page=1'],
      ['/tv/popular', 'page=1'],
      ['/tv/top_rated', 'page=1'],
      ['/tv/on_the_air', 'page=1'],
    ];

    for (const [path, query] of allowed) {
      const res = await fetch(
        `${ctx.baseUrl}?path=${encodeURIComponent(path)}${query ? `&${query}` : ''}`
      );
      assert.equal(res.status, 200, `izinli uç başarısız: ${path}`);
    }
    assert.equal(ctx.calls.length, allowed.length);
    for (const call of ctx.calls) {
      const upstream = new URL(call.url);
      assert.equal(upstream.protocol, 'https:');
      assert.equal(upstream.hostname, 'api.themoviedb.org');
      assert.equal(upstream.pathname.startsWith('/3/'), true);
      assert.equal(upstream.searchParams.get('api_key'), SERVER_KEY);
    }
  } finally {
    await ctx.close();
  }
});

test('R21: izin verilmeyen endpointler, path traversal ve URL manipülasyonu reddedilir', async () => {
  const ctx = await startProxy(async () => jsonResponse({ ok: true }));
  try {
    const badPaths = [
      '/account',
      '/configuration',
      '/find/123',
      '/authentication/token/new',
      '/search/person',
      '/movie/on_the_air',
      '/tv/now_playing',
      '/movie/550/images',
      '/movie/550/../account',
      '/movie/550/../../account',
      '//evil.example/movie/550',
      'https://evil.example/movie/550',
      'http://api.themoviedb.org/3/account',
      '/movie/550\\..\\account',
      '/movie/550%2F../account',
      'movie/550',
      '',
    ];
    for (const path of badPaths) {
      const res = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent(path)}`);
      assert.equal(res.status, 400, `reddedilmeli: ${path}`);
      assert.equal(res.headers.get('x-cinetrack-source'), 'error');
    }

    // Çift kodlanmış ve encoded slash varyantları.
    const doubleEncoded = [
      `${ctx.baseUrl}?path=%2Fdiscover%252Fmovie`,
      `${ctx.baseUrl}?path=%2Fmovie%2F550%2F..%2Faccount`,
      `${ctx.baseUrl}?path=%252Faccount`,
      `${ctx.baseUrl}?path=%2Fmovie%2F550%5C..%5Caccount`,
    ];
    for (const url of doubleEncoded) {
      const res = await fetch(url);
      assert.equal(res.status, 400, `manipülasyon reddedilmeli: ${url}`);
    }
    assert.equal(ctx.calls.length, 0, 'geçersiz istekler upstream\'e gitmemeli');
  } finally {
    await ctx.close();
  }
});

test('R21: api_key, yetkisiz header ve bilinmeyen parametreler reddedilir veya iletilmez', async () => {
  const ctx = await startProxy(async () => jsonResponse({ ok: true }));
  try {
    const apiKeyAttempt = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&api_key=${encodeURIComponent(ATTACKER_TOKEN)}`
    );
    assert.equal(apiKeyAttempt.status, 400);

    const authQuery = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&Authorization=${encodeURIComponent('Bearer x')}`
    );
    assert.equal(authQuery.status, 400);

    const hostQuery = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&Host=evil.example`
    );
    assert.equal(hostQuery.status, 400);

    const unknown = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&foo=bar`
    );
    assert.equal(unknown.status, 400);
    assert.equal(ctx.calls.length, 0);

    // İstemci başlıkları upstream'e taşınmaz; anahtar yalnız sunucudan gelir.
    const res = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}`, {
      headers: {
        Authorization: `Bearer ${ATTACKER_TOKEN}`,
        'X-CineTrack-Token': ATTACKER_TOKEN,
        'X-Forwarded-Host': 'evil.example',
      },
    });
    assert.equal(res.status, 200);
    assert.equal(ctx.calls.length, 1);
    const call = ctx.calls[0];
    const upstream = new URL(call.url);
    assert.equal(upstream.searchParams.get('api_key'), SERVER_KEY);
    assert.equal(upstream.toString().includes(ATTACKER_TOKEN), false);
    assert.equal(call.url.includes('evil.example'), false);
    assert.equal(call.init?.headers, undefined);
  } finally {
    await ctx.close();
  }
});

test('R21: yinelenen parametreler, endpoint dışı parametre ve aşırı uzun istek reddedilir', async () => {
  const ctx = await startProxy(async () => jsonResponse({ ok: true }));
  try {
    const duplicatePath = await fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Fmovie&path=%2Faccount`);
    assert.equal(duplicatePath.status, 400);

    const duplicateLanguage = await fetch(
      `${ctx.baseUrl}?path=%2Fdiscover%2Fmovie&language=tr-TR&language=en-US`
    );
    assert.equal(duplicateLanguage.status, 400);

    const paramForWrongEndpoint = [
      `${ctx.baseUrl}?path=%2Fgenre%2Fmovie%2Flist&query=x`,
      `${ctx.baseUrl}?path=%2Fsearch%2Fmulti&append_to_response=credits`,
      `${ctx.baseUrl}?path=%2Fmovie%2F550&page=1`,
      `${ctx.baseUrl}?path=%2Fdiscover%2Fmovie&append_to_response=credits`,
    ];
    for (const url of paramForWrongEndpoint) {
      const res = await fetch(url);
      assert.equal(res.status, 400, `endpoint dışı parametre reddedilmeli: ${url}`);
    }

    const tooLongQuery = await fetch(
      `${ctx.baseUrl}?path=%2Fsearch%2Fmulti&query=${'a'.repeat(121)}`
    );
    assert.equal(tooLongQuery.status, 400);

    const tooLongUrl = await fetch(
      `${ctx.baseUrl}?path=%2Fdiscover%2Fmovie&query=${'a'.repeat(MAX_TMDB_REQUEST_URL_LENGTH)}`
    );
    assert.equal(tooLongUrl.status, 400);
    assert.equal(ctx.calls.length, 0);

    // sort_by: Android için gerekli tarih sıralamaları kabul, bilinmeyen red.
    assert.equal(validateTmdbParam('sort_by', 'primary_release_date.desc'), '');
    assert.equal(validateTmdbParam('sort_by', 'first_air_date.asc'), '');
    assert.notEqual(validateTmdbParam('sort_by', 'original_title.desc'), '');
    assert.equal(getAllowedQueryKeys('/search/multi').has('query'), true);
    assert.equal(getAllowedQueryKeys('/genre/movie/list').has('query'), false);
  } finally {
    await ctx.close();
  }
});

test('R21: aşırı büyük upstream yanıtı (Content-Length ve akış) sınırlandırılır', async () => {
  const ctx = await startProxy(
    async () => new Response('{}\n', { status: 200, headers: { 'Content-Type': 'application/json' } }),
    { maxUpstreamBytes: 64 }
  );
  try {
    const small = await fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Fmovie`);
    assert.equal(small.status, 200);
  } finally {
    await ctx.close();
  }

  const declaredTooLarge = await startProxy(
    async () =>
      new Response('{"ok":true}', {
        status: 200,
        headers: { 'Content-Type': 'application/json', 'Content-Length': '999999' },
      }),
    { maxUpstreamBytes: 64 }
  );
  try {
    const res = await fetch(`${declaredTooLarge.baseUrl}?path=%2Fdiscover%2Fmovie`);
    assert.equal(res.status, 502);
    assert.equal(res.headers.get('x-cinetrack-source'), 'error');
    const text = await res.text();
    assert.equal(text.includes(SERVER_KEY), false);
    assert.equal(text.includes('themoviedb.org'), false);
    assert.equal(text.includes('upstream_error'), false);
  } finally {
    await declaredTooLarge.close();
  }

  const streamedTooLarge = await startProxy(
    async () =>
      new Response(JSON.stringify({ data: 'x'.repeat(500) }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    { maxUpstreamBytes: 64 }
  );
  try {
    const res = await fetch(`${streamedTooLarge.baseUrl}?path=%2Fdiscover%2Fmovie`);
    assert.equal(res.status, 502);
    assert.equal(res.headers.get('x-cinetrack-source'), 'error');
    const body = await res.json();
    assert.equal(body.code, 'upstream_payload_too_large');
    assert.equal(JSON.stringify(body).includes(SERVER_KEY), false);
  } finally {
    await streamedTooLarge.close();
  }
});

test('R21: upstream 400/401/403/404/500/502/503 güvenli hata döner, hassas bilgi sızdırmaz', async () => {
  const leakyBody = JSON.stringify({
    status_code: 7,
    status_message: `Invalid API key ${SERVER_KEY} at https://api.themoviedb.org/3/x?api_key=${SERVER_KEY} Authorization: Bearer ${ATTACKER_TOKEN}`,
    debug: `internal ${SERVER_KEY}`,
    url: `https://api.themoviedb.org/3/movie/550?api_key=${SERVER_KEY}`,
  });
  for (const status of [400, 401, 403, 404, 500, 502, 503]) {
    const ctx = await startProxy(async () => jsonResponse(leakyBody, status));
    try {
      const res = await fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Fmovie`);
      assert.equal(res.status, status, `upstream durumu korunmalı: ${status}`);
      assert.equal(res.headers.get('x-cinetrack-source'), 'error');
      const text = await res.text();
      assert.equal(text.includes(SERVER_KEY), false, `anahtar sızıntısı (${status})`);
      assert.equal(text.includes(ATTACKER_TOKEN), false, `token sızıntısı (${status})`);
      assert.equal(text.includes('themoviedb.org'), false, `dahili URL sızıntısı (${status})`);
      assert.equal(text.includes('api_key'), false, `api_key alanı sızıntısı (${status})`);
      assert.equal(text.includes('Bearer'), false, `Bearer başlığı sızıntısı (${status})`);
      assert.equal(text.includes('debug'), false, `bilinmeyen alan sızıntısı (${status})`);
      const body = JSON.parse(text);
      assert.equal(typeof body.status_message, 'string');
      assert.equal(body.status_message.length > 0, true);
      assert.equal(body.status_message.length <= 200, true);
    } finally {
      await ctx.close();
    }
  }
});

test('R21: upstream 429 Retry-After başlığı korunur ve gövde güvenli kalır', async () => {
  const ctx = await startProxy(async () =>
    jsonResponse(
      { status_message: 'rate limited', debug: `api_key=${SERVER_KEY}` },
      429,
      { 'Retry-After': '17' }
    )
  );
  try {
    const res = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent('/discover/tv')}`);
    assert.equal(res.status, 429);
    assert.equal(res.headers.get('retry-after'), '17');
    const body = await res.json();
    assert.deepEqual(body, { status_message: 'rate limited' });
  } finally {
    await ctx.close();
  }
});

test('R21: upstream timeout ve ağ hatası güvenli 502 üretir, ham mesaj sızdırmaz', async () => {
  const failureCases = [
    {
      expectedCode: 'upstream_timeout',
      fail: async () => {
        const error = new Error(`timeout while fetching https://api.themoviedb.org/3/x?api_key=${SERVER_KEY}`);
        error.name = 'TimeoutError';
        throw error;
      },
    },
    {
      expectedCode: 'upstream_unreachable',
      fail: async () => {
        throw new Error(`connect ECONNREFUSED api_key=${SERVER_KEY} ${ATTACKER_TOKEN}`);
      },
    },
  ];

  for (const { expectedCode, fail } of failureCases) {
    const ctx = await startProxy(fail);
    try {
      const res = await fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Fmovie`);
      assert.equal(res.status, 502);
      assert.equal(res.headers.get('x-cinetrack-source'), 'error');
      const text = await res.text();
      assert.equal(text.includes(SERVER_KEY), false);
      assert.equal(text.includes(ATTACKER_TOKEN), false);
      assert.equal(text.includes('themoviedb.org'), false);
      assert.equal(text.includes('ECONNREFUSED'), false);
      assert.equal(text.includes('upstream_error'), false);
      assert.equal(JSON.parse(text).code, expectedCode);
    } finally {
      await ctx.close();
    }
  }
});

test('R21: eşzamanlı upstream istek sınırı 429 + Retry-After verir', async () => {
  let release;
  const gate = new Promise((resolve) => {
    release = resolve;
  });
  const ctx = await startProxy(
    async () => {
      await gate;
      return jsonResponse({ ok: true });
    },
    { maxConcurrentRequests: 1 }
  );
  try {
    const firstPromise = fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Fmovie`);
    while (ctx.calls.length === 0) {
      await new Promise((resolve) => setTimeout(resolve, 5));
    }
    const second = await fetch(`${ctx.baseUrl}?path=%2Fdiscover%2Ftv`);
    assert.equal(second.status, 429);
    assert.equal(second.headers.get('retry-after'), '1');
    const secondBody = await second.json();
    assert.equal(secondBody.code, 'concurrency_limit_exceeded');

    release();
    const first = await firstPromise;
    assert.equal(first.status, 200);
  } finally {
    await ctx.close();
  }
});

test('R21: hız sınırı aşımında 429 + Retry-After; endpoint maliyeti kota tüketimini ağırlaştırır', async () => {
  assert.equal(getTmdbRequestCost('/search/multi'), 2);
  assert.equal(getTmdbRequestCost('/movie/550'), 2);
  assert.equal(getTmdbRequestCost('/person/101/combined_credits'), 3);
  assert.equal(getTmdbRequestCost('/genre/movie/list'), 1);

  const limiter = new SlidingWindowRateLimiter(4, 60_000);
  const now = 1_000_000;
  assert.equal(limiter.check('ip', now, 2).allowed, true);
  assert.equal(limiter.check('ip', now + 1, 2).allowed, true);
  const blocked = limiter.check('ip', now + 2, 1);
  assert.equal(blocked.allowed, false);
  assert.equal(blocked.retryAfterSeconds >= 1, true);

  const app = express();
  app.get(
    '/api/tmdb',
    createTmdbRateLimitMiddleware({
      bindHost: '0.0.0.0',
      tmdbRateLimitMax: 3,
      tmdbRateLimitWindowMs: 60_000,
    }),
    (_req, res) => {
      res.json({ ok: true });
    }
  );
  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  try {
    const url = `http://127.0.0.1:${port}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`;
    const r1 = await fetch(url);
    const r2 = await fetch(url);
    const r3 = await fetch(url);
    assert.equal(r1.status, 200);
    assert.equal(r2.status, 200);
    assert.equal(r3.status, 200);
    const limited = await fetch(url);
    assert.equal(limited.status, 429);
    assert.equal(Number(limited.headers.get('retry-after')) >= 1, true);
    const body = await limited.json();
    assert.equal(body.code, 'rate_limit_exceeded');
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
