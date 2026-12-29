import test from 'node:test';
import assert from 'node:assert/strict';

import {
  CloudConfigurationError,
  CloudRequestError,
  SupabaseCloudGateway,
  assertClientSafeKey,
  decodeJwtPayload,
  redactSensitive,
  sanitizeCloudError,
} from '../src/cloud/supabase-rest.ts';

function fakeJwt(payload) {
  const encode = (value) =>
    Buffer.from(JSON.stringify(value), 'utf8').toString('base64url');
  return `${encode({ alg: 'HS256', typ: 'JWT' })}.${encode(payload)}.signature`;
}

const ANON_KEY = fakeJwt({ role: 'anon', iss: 'supabase' });
const SERVICE_KEY = fakeJwt({ role: 'service_role', iss: 'supabase' });

const SESSION = {
  userId: 'user-1',
  email: 'user@example.com',
  accessToken: 'access-token',
  refreshToken: 'refresh-token',
  expiresAt: Date.now() + 3_600_000,
};

function mockFetch(handlers) {
  const calls = [];
  const fetchImpl = async (url, init = {}) => {
    calls.push({ url: String(url), init });
    const handler = handlers.find((entry) => String(url).includes(entry.match));
    if (!handler) {
      return new Response('{}', { status: 404, headers: { 'content-type': 'application/json' } });
    }
    return handler.respond(String(url), init);
  };
  return { fetchImpl, calls };
}

test('assertClientSafeKey: service_role anahtarını reddeder', () => {
  assert.throws(() => assertClientSafeKey(SERVICE_KEY), CloudConfigurationError);
  assert.doesNotThrow(() => assertClientSafeKey(ANON_KEY));
});

test('gateway yapıcısı: service_role anahtarıyla oluşturulamaz', () => {
  assert.throws(
    () => new SupabaseCloudGateway({ url: 'https://x.supabase.co', anonKey: SERVICE_KEY }),
    CloudConfigurationError
  );
});

test('gateway yapıcısı: https olmayan adresi reddeder', () => {
  assert.throws(
    () => new SupabaseCloudGateway({ url: 'http://ornek.com', anonKey: ANON_KEY }),
    CloudConfigurationError
  );
});

test('signInWithPassword: oturumu ve kullanıcı kimliğini döndürür', async () => {
  const { fetchImpl, calls } = mockFetch([
    {
      match: '/auth/v1/token?grant_type=password',
      respond: () =>
        new Response(
          JSON.stringify({
            access_token: 'a',
            refresh_token: 'r',
            expires_in: 3600,
            user: { id: 'user-9', email: 'x@example.com' },
          }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        ),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  const result = await gateway.signInWithPassword('x@example.com', 'gizli-sifre');

  assert.equal(result.session.userId, 'user-9');
  assert.equal(result.session.accessToken, 'a');
  assert.equal(result.session.refreshToken, 'r');
  assert.ok(calls[0].init.headers.apikey === ANON_KEY);
  // Şifre yalnızca istek gövdesinde; başlıklarda değil.
  assert.ok(!JSON.stringify(calls[0].init.headers).includes('gizli-sifre'));
});

test('signUpWithPassword: e-posta onayı açıkken oturum null döner', async () => {
  const { fetchImpl } = mockFetch([
    {
      match: '/auth/v1/signup',
      respond: () =>
        new Response(JSON.stringify({ id: 'user-9', email: 'x@example.com' }), {
          status: 200,
          headers: { 'content-type': 'application/json' },
        }),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  const result = await gateway.signUpWithPassword('x@example.com', 'Sifre123!');
  assert.equal(result.session, null);
  assert.equal(result.emailVerificationRequired, true);
});

test('pullRecords: kullanıcı kimliği sorgusu oturumdan gelir', async () => {
  const { fetchImpl, calls } = mockFetch([
    {
      match: '/rest/v1/cloud_records',
      respond: () =>
        new Response(
          JSON.stringify([
            {
              id: 'p1:item:movie:1',
              profile_id: 'p1',
              kind: 'item',
              record_key: 'movie:1',
              revision: 3,
              updated_at: '2026-11-01T00:00:00.000Z',
              deleted_at: null,
              device_id: 'device-a',
              payload: { title: 'x' },
            },
          ]),
          { status: 200, headers: { 'content-type': 'application/json' } }
        ),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  const records = await gateway.pullRecords(SESSION);

  assert.equal(records.length, 1);
  assert.equal(records[0].revision, 3);
  assert.ok(calls[0].url.includes('user_id=eq.user-1'));
  assert.equal(calls[0].init.headers.Authorization, 'Bearer access-token');
});

test('pushRecords: iyimser RPC beklenen sürümü gönderir ve istemci user_id göndermez', async () => {
  const { fetchImpl, calls } = mockFetch([
    {
      match: '/rest/v1/rpc/push_cloud_records',
      respond: () =>
        new Response(JSON.stringify({ accepted: ['p1:item:movie:1'], conflicts: [] }), {
          status: 200,
          headers: { 'content-type': 'application/json' },
        }),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  const result = await gateway.pushRecords(
    SESSION,
    [
      {
        id: 'p1:item:movie:1',
        profileId: 'p1',
        kind: 'item',
        key: 'movie:1',
        revision: 2,
        updatedAt: '2026-11-01T00:00:00.000Z',
        deletedAt: null,
        deviceId: 'device-a',
        payload: { title: 'x', user_id: 'saldirgan' },
      },
    ],
    { 'p1:item:movie:1': 1 }
  );

  assert.equal(calls[0].url, 'https://x.supabase.co/rest/v1/rpc/push_cloud_records');
  assert.equal(calls[0].init.headers.Authorization, 'Bearer access-token');
  const body = JSON.parse(calls[0].init.body);
  assert.equal(body.p_records[0].expected_revision, 1);
  assert.equal(body.p_records[0].user_id, undefined);
  assert.deepEqual(result.acceptedIds, ['p1:item:movie:1']);
  assert.deepEqual(result.conflicts, []);
});

test('pushRecords: sunucu sürüm çakışmasını güncel kayıtla döndürür', async () => {
  const remote = {
    id: 'p1:item:movie:1',
    profile_id: 'p1',
    kind: 'item',
    record_key: 'movie:1',
    revision: 2,
    updated_at: '2026-11-02T00:00:00.000Z',
    deleted_at: null,
    device_id: 'device-b',
    payload: { title: 'server' },
  };
  const { fetchImpl } = mockFetch([
    {
      match: '/rest/v1/rpc/push_cloud_records',
      respond: () =>
        new Response(
          JSON.stringify({ accepted: [], conflicts: [{ id: 'p1:item:movie:1', reason: 'revision-mismatch', remote }] }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        ),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  const result = await gateway.pushRecords(
    SESSION,
    [{
      id: 'p1:item:movie:1',
      profileId: 'p1',
      kind: 'item',
      key: 'movie:1',
      revision: 2,
      updatedAt: '2026-11-01T00:00:00.000Z',
      deletedAt: null,
      deviceId: 'device-a',
      payload: { title: 'local' },
    }],
    { 'p1:item:movie:1': 1 }
  );
  assert.equal(result.conflicts.length, 1);
  assert.equal(result.conflicts[0].reason, 'revision-mismatch');
  assert.equal(result.conflicts[0].remote.revision, 2);
  assert.equal(result.conflicts[0].remote.payload.title, 'server');
});

test('pushRecords: eksik veya hatalı RPC yanıtı başarılı sayılmaz', async () => {
  const { fetchImpl } = mockFetch([
    {
      match: '/rest/v1/rpc/push_cloud_records',
      respond: () =>
        new Response(JSON.stringify({ accepted: ['baska-kayit'], conflicts: [] }), {
          status: 200,
          headers: { 'content-type': 'application/json' },
        }),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  await assert.rejects(
    () => gateway.pushRecords(SESSION, [{
      id: 'p1:item:movie:1',
      profileId: 'p1',
      kind: 'item',
      key: 'movie:1',
      revision: 1,
      updatedAt: '2026-11-01T00:00:00.000Z',
      deletedAt: null,
      deviceId: 'device-a',
      payload: { title: 'x' },
    }]),
    (error) => error instanceof CloudRequestError && error.code === 'invalid_response'
  );
});

test('pullRecords: hata mesajı belirteç sızdırmaz', async () => {
  const leakedToken = 'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyLTEifQ.abcdefghij';
  const { fetchImpl } = mockFetch([
    {
      match: '/rest/v1/cloud_records',
      respond: () =>
        new Response(
          JSON.stringify({ message: `invalid token ${leakedToken} for user@example.com` }),
          { status: 401, headers: { 'content-type': 'application/json' } }
        ),
    },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });

  await assert.rejects(
    () => gateway.pullRecords(SESSION),
    (error) => {
      assert.ok(error instanceof CloudRequestError);
      assert.equal(error.status, 401);
      assert.equal(error.retryable, false);
      assert.ok(!error.message.includes(leakedToken));
      assert.ok(!error.message.includes('user@example.com'));
      return true;
    }
  );
});

test('pullRecords: ağ hatası yeniden denenebilir olarak işaretlenir', async () => {
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl: async () => {
      throw new TypeError('fetch failed');
    },
  });
  await assert.rejects(
    () => gateway.pullRecords(SESSION),
    (error) => error instanceof CloudRequestError && error.retryable === true
  );
});

test('deleteAccount: kullanıcı RPC yalnızca kendi oturumuyla çağrılır', async () => {
  const { fetchImpl, calls } = mockFetch([
    { match: '/rest/v1/rpc/delete_my_account', respond: () => new Response('{}', { status: 200 }) },
  ]);
  const gateway = new SupabaseCloudGateway({
    url: 'https://x.supabase.co',
    anonKey: ANON_KEY,
    fetchImpl,
  });
  await gateway.deleteAccount(SESSION);
  assert.equal(calls[0].init.headers.Authorization, 'Bearer access-token');
  assert.equal(calls[0].init.body, '{}');
});

test('sanitizeCloudError: kod ve mesajı güvenli biçimde birleştirir', () => {
  assert.equal(
    sanitizeCloudError(400, { code: 'invalid_grant', message: 'Invalid login credentials' }),
    'invalid_grant: Invalid login credentials'
  );
  assert.equal(sanitizeCloudError(500, null), 'Bulut isteği başarısız (HTTP 500).');
});

test('redactSensitive: JWT, e-posta ve token alanlarını temizler', () => {
  const text = 'token: abc123 user@example.com eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abcdefg';
  const redacted = redactSensitive(text);
  assert.ok(!redacted.includes('user@example.com'));
  assert.ok(!redacted.includes('eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0'));
  assert.ok(redacted.includes('[redacted-email]'));
});

test('decodeJwtPayload: bozuk belirteçte null döner', () => {
  assert.equal(decodeJwtPayload('bozuk'), null);
  assert.equal(decodeJwtPayload(''), null);
});
