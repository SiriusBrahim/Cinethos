/**
 * A1 / P1-8: TMDB proxy sözleşmesi.
 *
 * Proxy istemciden gelen yolu ve sorgu parametrelerini aynen iletir, kimlik
 * bilgisini sunucuda ekler, durum kodunu ve 429 `Retry-After` başlığını korur.
 */

import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import express from 'express';

import { createTmdbProxyService, validateTmdbParam } from '../src/server/tmdb-proxy.ts';

async function startProxy(fetchImpl) {
  const calls = [];
  const service = createTmdbProxyService({
    fetchImpl: async (url, init) => {
      calls.push(String(url));
      return fetchImpl(url, init);
    },
    tmdbApiKey: 'server-side-test-key',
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

test('A1: proxy yolu ve sorguyu iletir, anahtarı sunucuda ekler', async () => {
  const ctx = await startProxy(
    async () =>
      new Response(JSON.stringify({ page: 1, results: [] }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
  );
  try {
    const res = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&with_genres=28&page=2`
    );
    assert.equal(res.status, 200);
    const upstream = new URL(ctx.calls[0]);
    assert.equal(upstream.pathname, '/3/discover/movie');
    assert.equal(upstream.searchParams.get('with_genres'), '28');
    assert.equal(upstream.searchParams.get('page'), '2');
    assert.equal(upstream.searchParams.get('api_key'), 'server-side-test-key');
  } finally {
    await ctx.close();
  }
});

test('A1: 429 durum kodu ve Retry-After başlığı korunur', async () => {
  const ctx = await startProxy(
    async () =>
      new Response(JSON.stringify({ status_message: 'rate limited' }), {
        status: 429,
        headers: { 'Content-Type': 'application/json', 'Retry-After': '17' },
      })
  );
  try {
    const res = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent('/discover/tv')}`);
    assert.equal(res.status, 429);
    assert.equal(res.headers.get('retry-after'), '17');
    assert.deepEqual(await res.json(), { status_message: 'rate limited' });
  } finally {
    await ctx.close();
  }
});

test('A1: izinli olmayan yol ve parametre reddedilir', async () => {
  const ctx = await startProxy(async () => new Response('{}', { status: 200 }));
  try {
    const badPath = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent('/account/1')}`);
    assert.equal(badPath.status, 400);

    const badParam = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&api_key=stolen`
    );
    assert.equal(badParam.status, 400);
    assert.equal(ctx.calls.length, 0, 'geçersiz istek upstream\'e gitmemeli');
  } finally {
    await ctx.close();
  }
});


test('Android details append_to_response supports similar and recommendations', () => {
  assert.equal(
    validateTmdbParam('append_to_response', 'credits,similar,recommendations'),
    ''
  );
  assert.notEqual(
    validateTmdbParam('append_to_response', 'credits,unlisted'),
    ''
  );
});

test('Vercel catch-all route capture is ignored by TMDB query allowlist', async () => {
  const ctx = await startProxy(
    async () =>
      new Response(JSON.stringify({ page: 1, results: [] }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
  );
  try {
    const res = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&...path=tmdb&page=1`
    );
    assert.equal(res.status, 200);
    assert.equal(new URL(ctx.calls[0]).pathname, '/3/discover/movie');
  } finally {
    await ctx.close();
  }
});
