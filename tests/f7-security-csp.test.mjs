import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

import {
  createContentSecurityPolicy,
  sanitizeConnectOrigins,
} from '../src/server/security.ts';

function directive(policy, name) {
  const entry = policy
    .split(';')
    .map((part) => part.trim())
    .find((part) => part.startsWith(`${name} `));
  return entry || '';
}

test('üretim CSP: satır içi script ve WebSocket izni yok', () => {
  const policy = createContentSecurityPolicy({ allowInlineScripts: false, allowAiStudioEmbedding: false });
  assert.ok(!directive(policy, 'script-src').includes('unsafe-inline'));
  assert.ok(!directive(policy, 'connect-src').includes('ws:'));
  assert.ok(!directive(policy, 'connect-src').includes('wss:'));
});

test('geliştirme CSP: HMR için ws/wss ve satır içi script açık', () => {
  const policy = createContentSecurityPolicy({
    allowInlineScripts: true,
    allowDevWebSockets: true,
    allowAiStudioEmbedding: false,
  });
  assert.ok(directive(policy, 'script-src').includes("'unsafe-inline'"));
  assert.ok(directive(policy, 'connect-src').includes('ws:'));
  assert.ok(directive(policy, 'connect-src').includes('wss:'));
});

test('CSP: wildcard google/run.app connect-src izni kaldırıldı', () => {
  const policy = createContentSecurityPolicy({ allowAiStudioEmbedding: false });
  const connect = directive(policy, 'connect-src');
  assert.ok(!connect.includes('*.google.com'));
  assert.ok(!connect.includes('*.run.app'));
  assert.ok(connect.includes("'self'"));
  assert.ok(connect.includes('https://api.themoviedb.org'));
  assert.ok(connect.includes('https://api4.thetvdb.com'));
});

test('CSP: frame-ancestors yalnızca gerekli olduğunda genişler', () => {
  const strict = createContentSecurityPolicy({ allowAiStudioEmbedding: false });
  assert.equal(directive(strict, 'frame-ancestors'), "frame-ancestors 'self'");

  const embedded = createContentSecurityPolicy({ allowAiStudioEmbedding: true });
  const frameAncestors = directive(embedded, 'frame-ancestors');
  assert.ok(frameAncestors.includes('https://aistudio.google.com'));
  assert.ok(!frameAncestors.includes('http://localhost:*'));
});

test('CSP: ek origin yalnızca açıkça verilirse eklenir ve normalize edilir', () => {
  const policy = createContentSecurityPolicy({
    extraConnectSrc: ['https://abc.supabase.co/', 'https://api.ornek.com/yol', 'gecersiz', 'http://uzak.com'],
  });
  const connect = directive(policy, 'connect-src');
  assert.ok(connect.includes('https://abc.supabase.co'));
  assert.ok(connect.includes('https://api.ornek.com'));
  assert.ok(!connect.includes('/yol'));
  assert.ok(!connect.includes('gecersiz'));
  assert.ok(!connect.includes('http://uzak.com'));
});

test('CSP: tehlikeli direktifler kapalı', () => {
  const policy = createContentSecurityPolicy();
  assert.equal(directive(policy, 'object-src'), "object-src 'none'");
  assert.equal(directive(policy, 'frame-src'), "frame-src 'none'");
  assert.equal(directive(policy, 'base-uri'), "base-uri 'self'");
  assert.equal(directive(policy, 'form-action'), "form-action 'self'");
});

test('sanitizeConnectOrigins: yinelenenleri tekilleştirir', () => {
  assert.deepEqual(
    sanitizeConnectOrigins(['https://a.example', 'https://a.example/', 'https://b.example']),
    ['https://a.example', 'https://b.example']
  );
});

test('şema: RLS her işlem için etkin ve anon erişimi kapalı', () => {
  const sql = readFileSync(new URL('../supabase/schema.sql', import.meta.url), 'utf8');
  assert.match(sql, /alter table public\.cloud_records enable row level security/i);
  assert.match(sql, /force row level security/i);
  for (const operation of ['select', 'insert', 'update', 'delete']) {
    assert.match(sql, new RegExp(`for ${operation}[\\s\\S]*?auth\\.uid\\(\\)\\) = user_id`, 'i'));
  }
  assert.match(sql, /revoke all on public\.cloud_records from anon/i);
  assert.match(sql, /create or replace function public\.delete_my_account/i);
  assert.match(sql, /create or replace function public\.export_my_data/i);
  assert.match(sql, /security definer/i);
  // Optimistic concurrency RPC'si: auth.uid(), kilitli satır, yalnızca authenticated.
  assert.match(sql, /create or replace function public\.push_cloud_records\(p_records jsonb\)/i);
  assert.match(sql, /security invoker/i);
  assert.match(sql, /set search_path = public, pg_temp/i);
  assert.match(sql, /for update/i);
  assert.match(sql, /auth\.uid\(\)/i);
  assert.match(sql, /grant execute on function public\.push_cloud_records\(jsonb\) to authenticated/i);
  assert.match(sql, /revoke all on function public\.push_cloud_records\(jsonb\) from anon/i);
  // Eski koşulsuz upsert istemci sözleşmesi kalmamalı.
  assert.ok(!/merge-duplicates/i.test(sql));
  // Servis rolü anahtarı istemci şemasında yer almamalı.
  assert.ok(!/service_role/i.test(sql.replace(/--.*$/gm, '')));
});

test('migration: push RPC eski şema üzerinde güvenli ve yıkıcı değil', () => {
  const migration = readFileSync(
    new URL('../supabase/migrations/202612290002_cloud_records_push_rpc.sql', import.meta.url),
    'utf8'
  );
  assert.match(migration, /create or replace function public\.push_cloud_records\(p_records jsonb\)/i);
  assert.match(migration, /security invoker/i);
  assert.match(migration, /for update/i);
  assert.match(migration, /auth\.uid\(\)/i);
  assert.match(migration, /revoke all on function public\.push_cloud_records\(jsonb\) from public/i);
  assert.match(migration, /grant execute on function public\.push_cloud_records\(jsonb\) to authenticated/i);
  const withoutComments = migration.replace(/--.*$/gm, '');
  assert.ok(!/\bdelete\s+from\b/i.test(withoutComments), 'migration veri silmemeli');
  assert.ok(!/\bdrop\s+table\b/i.test(withoutComments), 'migration tablo düşürmemeli');
  assert.ok(!/\btruncate\b/i.test(withoutComments), 'migration tabloyu boşaltmamalı');
  assert.ok(!/service_role/i.test(withoutComments), 'service_role istemci sözleşmesinde yok');
});
