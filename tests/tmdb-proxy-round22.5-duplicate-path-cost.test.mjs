/**
 * Round 22.5 — duplicate TMDB path parameters must be charged conservatively.
 * Offline only: fake rate-limit stores; invalid duplicate paths are rejected
 * before any upstream TMDB request can be made.
 */
import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';

import { createRootApp } from '../api/[...path].ts';
import { createStandaloneHandler } from '../tmdb-proxy-service/api/[...path].ts';

function listen(server) {
  return new Promise((resolve) => {
    server.listen(0, '127.0.0.1', () => resolve(server.address().port));
  });
}

function close(server) {
  return new Promise((resolve) => server.close(resolve));
}

function recordingStore() {
  const costs = [];
  return {
    costs,
    async consume({ cost }) {
      costs.push(cost);
      return { allowed: true, remaining: 60 - cost, retryAfterSeconds: 0 };
    },
  };
}

test('R22.5: duplicate path values use the highest rate cost in both handlers, regardless of order', async () => {
  const duplicateOrders = [
    ['/search/movie', '/discover/movie'],
    ['/discover/movie', '/search/movie'],
  ];

  for (const [first, second] of duplicateOrders) {
    for (const kind of ['root', 'standalone']) {
      const store = recordingStore();
      const handler = kind === 'root'
        ? createRootApp(store)
        : (req, res) => createStandaloneHandler(store)(req, res);
      const server = http.createServer(handler);
      const port = await listen(server);
      try {
        const query = new URLSearchParams();
        query.append('path', first);
        query.append('path', second);
        const response = await fetch(`http://127.0.0.1:${port}/api/tmdb?${query}`, {
          headers: { 'x-vercel-forwarded-for': '203.0.113.250' },
        });
        assert.equal(response.status, 400, `${kind}: duplicate path must be rejected`);
        assert.deepEqual(store.costs, [2], `${kind}: max duplicate endpoint cost must be charged`);
      } finally {
        await close(server);
      }
    }
  }
});
