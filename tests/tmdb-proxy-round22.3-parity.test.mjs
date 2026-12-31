/**
 * Round 22.3 — proxy parity and handler contract regression tests.
 *
 * Offline only: fake upstream fetch, no live TMDB or Vercel calls.
 */
import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import express from 'express';

import { createTmdbProxyService } from '../src/server/tmdb-proxy.ts';
import rootHandler from '../api/[...path].ts';
import standaloneHandler from '../tmdb-proxy-service/api/[...path].ts';

const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');

function listen(server) {
  return new Promise((resolve) => {
    server.listen(0, '127.0.0.1', () => resolve(server.address().port));
  });
}

function close(server) {
  return new Promise((resolve) => server.close(resolve));
}

async function startProxy(fetchImpl) {
  const calls = [];
  const service = createTmdbProxyService({
    tmdbApiKey: 'parity-test-key',
    fetchImpl: async (url, init) => {
      calls.push({ url: String(url), init });
      return fetchImpl(url, init);
    },
  });
  const app = express();
  app.get('/api/tmdb', service.handleTmdb);
  const server = http.createServer(app);
  const port = await listen(server);
  return {
    baseUrl: `http://127.0.0.1:${port}/api/tmdb`,
    calls,
    close: () => close(server),
  };
}

test('R22.3: shared proxy source files are identical in root and standalone packages', () => {
  for (const relative of ['security.ts', 'tmdb-proxy.ts']) {
    const root = fs.readFileSync(path.join(repoRoot, 'src/server', relative), 'utf8');
    const standalone = fs.readFileSync(
      path.join(repoRoot, 'tmdb-proxy-service/src/server', relative),
      'utf8'
    );
    assert.equal(standalone, root, `${relative} drifted between root and standalone copies`);
  }
});

test('R22.3: standalone and root package/lock proxy-addr declarations stay consistent', () => {
  const rootPkg = JSON.parse(fs.readFileSync(path.join(repoRoot, 'package.json'), 'utf8'));
  const rootLock = JSON.parse(fs.readFileSync(path.join(repoRoot, 'package-lock.json'), 'utf8'));
  const standalonePkg = JSON.parse(
    fs.readFileSync(path.join(repoRoot, 'tmdb-proxy-service/package.json'), 'utf8')
  );
  const standaloneLock = JSON.parse(
    fs.readFileSync(path.join(repoRoot, 'tmdb-proxy-service/package-lock.json'), 'utf8')
  );

  assert.equal(standalonePkg.dependencies['proxy-addr'], rootPkg.dependencies['proxy-addr']);
  assert.equal(rootPkg.engines.node, '>=22.18.0');
  assert.equal(rootLock.packages[''].engines.node, rootPkg.engines.node);
  assert.equal(standalonePkg.engines.node, '>=22.18.0 <23');
  assert.equal(standaloneLock.packages[''].engines.node, standalonePkg.engines.node);
  assert.equal(standaloneLock.packages[''].dependencies['proxy-addr'], standalonePkg.dependencies['proxy-addr']);
  assert.ok(standaloneLock.packages['node_modules/proxy-addr'], 'standalone lock must pin proxy-addr');
  assert.equal(rootLock.packages[''].dependencies['proxy-addr'], rootPkg.dependencies['proxy-addr']);
  assert.ok(rootLock.packages['node_modules/proxy-addr'], 'root lock must pin proxy-addr');
});

test('R22.3: _vercel_share preview parameter is ignored and not forwarded upstream', async () => {
  const ctx = await startProxy(
    async () =>
      new Response(JSON.stringify({ page: 1, results: [] }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
  );
  try {
    const res = await fetch(
      `${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}&page=1&_vercel_share=preview-token`
    );
    assert.equal(res.status, 200);
    assert.equal(ctx.calls.length, 1);
    const upstream = new URL(ctx.calls[0].url);
    assert.equal(upstream.pathname, '/3/discover/movie');
    assert.equal(upstream.searchParams.has('_vercel_share'), false);
  } finally {
    await ctx.close();
  }
});

test('R22.3: upstream redirects are not followed (manual redirect mode)', async () => {
  const ctx = await startProxy(async () => {
    return new Response(null, {
      status: 302,
      headers: { Location: 'https://evil.example/movie/550' },
    });
  });
  try {
    const res = await fetch(`${ctx.baseUrl}?path=${encodeURIComponent('/discover/movie')}`, {
      redirect: 'manual',
    });
    assert.equal(ctx.calls.length, 1);
    assert.equal(ctx.calls[0].init?.redirect, 'manual');
    assert.equal(res.status, 302);
    assert.equal(res.headers.get('x-cinetrack-source'), 'error');
    assert.equal(res.headers.get('location'), null);
  } finally {
    await ctx.close();
  }
});

test('R22.3: status checks do not consume TMDB rate-limit quota in either handler', async () => {
  const standaloneServer = http.createServer((req, res) => standaloneHandler(req, res));
  const standalonePort = await listen(standaloneServer);
  try {
    const headers = { 'x-vercel-forwarded-for': '203.0.113.201' };
    const statusBase = `http://127.0.0.1:${standalonePort}/api/tmdb-status`;
    for (let i = 0; i < 65; i += 1) {
      const statusRes = await fetch(statusBase, { headers });
      assert.equal(statusRes.status, 200, `status request ${i + 1} must not be rate limited`);
    }
    const proxyRes = await fetch(
      `http://127.0.0.1:${standalonePort}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`,
      { headers }
    );
    assert.notEqual(proxyRes.status, 429, 'first proxy request after status checks must be allowed');
    assert.equal(proxyRes.headers.get('x-ratelimit-remaining'), '59');
  } finally {
    await close(standaloneServer);
  }

  const rootServer = http.createServer(rootHandler);
  const rootPort = await listen(rootServer);
  try {
    const headers = { 'x-vercel-forwarded-for': '203.0.113.202' };
    const statusBase = `http://127.0.0.1:${rootPort}/api/tmdb-status`;
    for (let i = 0; i < 65; i += 1) {
      const statusRes = await fetch(statusBase, { headers });
      assert.equal(statusRes.status, 200, `root status request ${i + 1} must not be rate limited`);
    }
    const proxyRes = await fetch(
      `http://127.0.0.1:${rootPort}/api/tmdb?path=${encodeURIComponent('/genre/movie/list')}`,
      { headers }
    );
    assert.notEqual(proxyRes.status, 429, 'first root proxy request after status checks must be allowed');
    assert.equal(proxyRes.headers.get('x-ratelimit-remaining'), '59');
  } finally {
    await close(rootServer);
  }
});


test('R22.4: standalone Vercel function bundles all imported server TypeScript modules', () => {
  const config = JSON.parse(
    fs.readFileSync(path.join(repoRoot, 'tmdb-proxy-service/vercel.json'), 'utf8')
  );
  const includeFiles = config.functions['api/[...path].ts'].includeFiles;
  assert.equal(includeFiles, 'src/server/**/*.ts');

  const serverDir = path.join(repoRoot, 'tmdb-proxy-service/src/server');
  for (const relative of ['config.ts', 'security.ts', 'tmdb-proxy.ts']) {
    assert.equal(
      fs.existsSync(path.join(serverDir, relative)),
      true,
      `standalone server module missing from source tree: ${relative}`
    );
  }

  const entry = fs.readFileSync(
    path.join(repoRoot, 'tmdb-proxy-service/api/[...path].ts'),
    'utf8'
  );
  assert.match(entry, /from ['"]\.\.\/src\/server\/security\.ts['"]/);
  assert.match(entry, /from ['"]\.\.\/src\/server\/tmdb-proxy\.ts['"]/);
});
