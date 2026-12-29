#!/usr/bin/env node
/**
 * Canonical source lives in src/server/{security,tmdb-proxy}.ts.
 * tmdb-proxy-service is a standalone deploy package; this script mirrors the
 * two shared files byte-for-byte. Use `--check` in CI/tests to fail on drift.
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const FILES = ['security.ts', 'tmdb-proxy.ts'];
const checkOnly = process.argv.includes('--check');
let drift = false;

for (const file of FILES) {
  const source = path.join(repoRoot, 'src/server', file);
  const target = path.join(repoRoot, 'tmdb-proxy-service/src/server', file);
  const canonical = fs.readFileSync(source, 'utf8');
  let current = '';
  try {
    current = fs.readFileSync(target, 'utf8');
  } catch {
    current = '';
  }
  if (current !== canonical) {
    drift = true;
    if (checkOnly) {
      console.error(`drift: ${path.relative(repoRoot, target)} differs from ${path.relative(repoRoot, source)}`);
    } else {
      fs.mkdirSync(path.dirname(target), { recursive: true });
      fs.writeFileSync(target, canonical);
      console.log(`synced: ${path.relative(repoRoot, target)}`);
    }
  }
}

if (checkOnly) {
  if (!drift) console.log('tmdb proxy sources are in sync');
  process.exit(drift ? 1 : 0);
}
