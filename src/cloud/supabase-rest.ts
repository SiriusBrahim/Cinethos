/**
 * Aşama 7 — Supabase REST adaptörü.
 *
 * Neden ayrı bir SDK bağımlılığı yok: GoTrue (kimlik doğrulama) ve PostgREST
 * (veri) zaten HTTP/JSON API'leridir. `fetch` ile konuşmak paket boyutunu
 * büyütmez, sürüm uyumsuzluğu riskini azaltır ve anahtarların istemci
 * paketine gömülmesini engeller (anahtar çalışma zamanında verilir).
 *
 * Güvenlik kuralları (testlerle doğrulanır):
 * - `service_role` anahtarı istemcide kullanılamaz; yapıcı bunu reddeder.
 * - Kullanıcı kimliği her zaman oturum belirtecinden (`sub`) alınır; çağıran
 *   taraf kullanıcı kimliği veremez.
 * - Hata mesajları yalnızca `code`/`message` alanlarına indirgenir; belirteç,
 *   e-posta veya şifre hata metnine sızmaz.
 */

import type {
  AuthResult,
  CloudGateway,
  CloudPushResult,
  CloudRecord,
  CloudSession,
  SignUpResult,
  SyncConflict,
} from './types.ts';

export interface SupabaseCloudOptions {
  /** Örn. https://<proje>.supabase.co */
  readonly url: string;
  /** Public anon anahtarı. Yalnızca RLS ile korunan erişim için. */
  readonly anonKey: string;
  /** Test için enjekte edilebilir fetch. */
  readonly fetchImpl?: typeof fetch;
  /** Tablo adı (varsayılan: cloud_records). */
  readonly table?: string;
}

export class CloudConfigurationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'CloudConfigurationError';
  }
}

export class CloudRequestError extends Error {
  readonly status: number;
  readonly code: string;
  readonly retryable: boolean;
  constructor(message: string, status: number, code = 'cloud_request_failed') {
    super(message);
    this.name = 'CloudRequestError';
    this.status = status;
    this.code = code;
    this.retryable = status === 0 || status === 408 || status === 429 || status >= 500;
  }
}

/** JWT yükünü (imza doğrulamadan) okur; yalnızca rol kontrolü için. */
export function decodeJwtPayload(token: string): Record<string, unknown> | null {
  const parts = token.split('.');
  if (parts.length < 2) return null;
  try {
    const normalized = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=');
    const json = typeof atob === 'function'
      ? atob(padded)
      : Buffer.from(padded, 'base64').toString('binary');
    const parsed = JSON.parse(json);
    return parsed && typeof parsed === 'object' ? parsed : null;
  } catch {
    return null;
  }
}

/**
 * İstemcide kullanılamayacak anahtarları reddeder. Supabase anon anahtarı
 * `role: "anon"` taşır; `service_role` anahtarı RLS'i tamamen atlar ve
 * tarayıcıya asla gönderilmemelidir.
 */
export function assertClientSafeKey(anonKey: string): void {
  const payload = decodeJwtPayload(anonKey);
  const role = payload && typeof payload.role === 'string' ? payload.role : '';
  if (role === 'service_role' || role === 'supabase_admin') {
    throw new CloudConfigurationError(
      'service_role anahtarı istemcide kullanılamaz. Yalnızca public anon anahtarı yapılandırın.'
    );
  }
}

function normalizeBaseUrl(raw: string): string {
  const trimmed = String(raw || '').trim();
  if (!trimmed) throw new CloudConfigurationError('Bulut adresi (URL) yapılandırılmamış.');
  let parsed: URL;
  try {
    parsed = new URL(trimmed);
  } catch {
    throw new CloudConfigurationError('Bulut adresi geçerli bir URL değil.');
  }
  if (parsed.protocol !== 'https:' && parsed.hostname !== 'localhost' && parsed.hostname !== '127.0.0.1') {
    throw new CloudConfigurationError('Bulut adresi HTTPS olmalıdır (yerel geliştirme hariç).');
  }
  return parsed.origin;
}

/** Sunucudan gelen hata gövdesini güvenli, sızdırmayan bir metne indirger. */
export function sanitizeCloudError(status: number, body: unknown): string {
  if (body && typeof body === 'object') {
    const record = body as Record<string, unknown>;
    const code = typeof record.code === 'string' ? record.code : '';
    const message =
      typeof record.msg === 'string'
        ? record.msg
        : typeof record.message === 'string'
          ? record.message
          : typeof record.error_description === 'string'
            ? record.error_description
            : typeof record.error === 'string'
              ? record.error
              : '';
    const safeMessage = redactSensitive(message);
    if (safeMessage) return code ? `${code}: ${safeMessage}` : safeMessage;
    if (code) return code;
  }
  return `Bulut isteği başarısız (HTTP ${status}).`;
}

/** Belirteç/e-posta/şifre benzeri değerleri hata metninden temizler. */
export function redactSensitive(text: string): string {
  return String(text || '')
    .replace(/eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{5,}/g, '[redacted-jwt]')
    .replace(/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g, '[redacted-email]')
    .replace(/(password|passwd|şifre|token|secret|apikey|api_key)"?\s*[:=]\s*"?[^\s",}]+/gi, '$1=[redacted]');
}

interface SupabaseSessionResponse {
  access_token?: string;
  refresh_token?: string;
  expires_in?: number;
  expires_at?: number;
  user?: { id?: string; email?: string | null; email_confirmed_at?: string | null };
}

function toSession(body: SupabaseSessionResponse, now: number): CloudSession {
  const accessToken = String(body.access_token || '');
  const refreshToken = String(body.refresh_token || '');
  const userId = String(body.user?.id || decodeJwtPayload(accessToken)?.sub || '');
  if (!accessToken || !refreshToken || !userId) {
    throw new CloudRequestError('Oturum bilgisi eksik döndü.', 200, 'incomplete_session');
  }
  const expiresAt =
    typeof body.expires_at === 'number'
      ? body.expires_at * 1000
      : now + Math.max(30, Number(body.expires_in) || 3600) * 1000;
  return {
    userId,
    email: body.user?.email ?? null,
    accessToken,
    refreshToken,
    expiresAt,
  };
}

function mapRecordRow(row: Record<string, unknown>): CloudRecord | null {
  const id = typeof row.id === 'string' ? row.id : '';
  const profileId = typeof row.profile_id === 'string' ? row.profile_id : '';
  const key = typeof row.record_key === 'string' ? row.record_key : '';
  const kind = row.kind === 'profile' || row.kind === 'item' ? row.kind : null;
  if (!id || !profileId || !key || !kind) return null;
  return {
    id,
    profileId,
    kind,
    key,
    revision: Number.isFinite(Number(row.revision)) ? Number(row.revision) : 1,
    updatedAt: typeof row.updated_at === 'string' ? row.updated_at : new Date(0).toISOString(),
    deletedAt: typeof row.deleted_at === 'string' ? row.deleted_at : null,
    deviceId: typeof row.device_id === 'string' ? row.device_id : 'unknown',
    payload:
      row.payload && typeof row.payload === 'object'
        ? (row.payload as Record<string, unknown>)
        : null,
  };
}

function mapRecordToRow(record: CloudRecord): Record<string, unknown> {
  return {
    id: record.id,
    profile_id: record.profileId,
    kind: record.kind,
    record_key: record.key,
    revision: record.revision,
    updated_at: record.updatedAt,
    deleted_at: record.deletedAt ?? null,
    device_id: record.deviceId,
    payload: record.payload,
  };
}

export class SupabaseCloudGateway implements CloudGateway {
  private readonly baseUrl: string;
  private readonly anonKey: string;
  private readonly fetchImpl: typeof fetch;
  private readonly table: string;

  constructor(options: SupabaseCloudOptions) {
    this.baseUrl = normalizeBaseUrl(options.url);
    this.anonKey = String(options.anonKey || '').trim();
    if (!this.anonKey) throw new CloudConfigurationError('Bulut public anahtarı yapılandırılmamış.');
    assertClientSafeKey(this.anonKey);
    this.fetchImpl = options.fetchImpl ?? globalThis.fetch.bind(globalThis);
    this.table = options.table || 'cloud_records';
  }

  private async request<T>(
    path: string,
    init: { method?: string; body?: unknown; accessToken?: string; headers?: Record<string, string> } = {}
  ): Promise<T> {
    const headers: Record<string, string> = {
      apikey: this.anonKey,
      'Content-Type': 'application/json',
      Accept: 'application/json',
      ...(init.headers || {}),
    };
    if (init.accessToken) headers.Authorization = `Bearer ${init.accessToken}`;
    let response: Response;
    try {
      response = await this.fetchImpl(`${this.baseUrl}${path}`, {
        method: init.method || 'GET',
        headers,
        ...(init.body === undefined ? {} : { body: JSON.stringify(init.body) }),
      });
    } catch {
      throw new CloudRequestError('Bulut servisine ulaşılamadı (çevrimdışı olabilir).', 0);
    }
    const text = await response.text().catch(() => '');
    let parsed: unknown = null;
    if (text) {
      try {
        parsed = JSON.parse(text);
      } catch {
        parsed = null;
      }
    }
    if (!response.ok) {
      throw new CloudRequestError(
        sanitizeCloudError(response.status, parsed),
        response.status,
        (parsed as Record<string, unknown> | null)?.code as string || 'cloud_request_failed'
      );
    }
    return parsed as T;
  }

  async signUpWithPassword(email: string, password: string): Promise<SignUpResult> {
    const body = await this.request<SupabaseSessionResponse>('/auth/v1/signup', {
      method: 'POST',
      body: { email, password },
    });
    if (!body.access_token || !body.refresh_token) {
      // Supabase e-posta onayı açıkken oturum dönmez.
      return { session: null, emailVerificationRequired: true };
    }
    const session = toSession(body, Date.now());
    return { session, emailVerificationRequired: !body.user?.email_confirmed_at };
  }

  async signInWithPassword(email: string, password: string): Promise<AuthResult> {
    const body = await this.request<SupabaseSessionResponse>('/auth/v1/token?grant_type=password', {
      method: 'POST',
      body: { email, password },
    });
    return { session: toSession(body, Date.now()), emailVerificationRequired: false };
  }

  async refreshSession(refreshToken: string): Promise<CloudSession> {
    const body = await this.request<SupabaseSessionResponse>(
      '/auth/v1/token?grant_type=refresh_token',
      { method: 'POST', body: { refresh_token: refreshToken } }
    );
    const session = toSession(body, Date.now());
    return { ...session, refreshToken: session.refreshToken || refreshToken };
  }

  async signOut(accessToken: string): Promise<void> {
    await this.request<unknown>('/auth/v1/logout', { method: 'POST', accessToken });
  }


  async requestPasswordReset(email: string): Promise<void> {
    await this.request<unknown>('/auth/v1/recover', { method: 'POST', body: { email } });
  }

  async pullRecords(session: CloudSession): Promise<CloudRecord[]> {
    const pageSize = 500;
    const records = new Map<string, CloudRecord>();
    let offset = 0;
    for (let page = 0; page < 100; page += 1) {
      const rows = await this.request<Record<string, unknown>[]>(
        `/rest/v1/${this.table}?select=*&user_id=eq.${encodeURIComponent(session.userId)}` +
          `&order=user_id.asc,id.asc&limit=${pageSize}&offset=${offset}`,
        { accessToken: session.accessToken }
      );
      if (!Array.isArray(rows)) {
        throw new CloudRequestError('Bulut kayıt yanıtı geçersiz.', 200, 'invalid_response');
      }
      if (rows.length > pageSize) {
        throw new CloudRequestError('Bulut sayfası beklenenden büyük.', 200, 'invalid_response');
      }
      for (const row of rows) {
        const record = row && typeof row === 'object' ? mapRecordRow(row) : null;
        if (!record) {
          throw new CloudRequestError('Bulut kayıt yanıtı geçersiz.', 200, 'invalid_response');
        }
        if (!records.has(record.id)) records.set(record.id, record);
      }
      if (rows.length < pageSize) return [...records.values()];
      offset += pageSize;
    }
    throw new CloudRequestError('Bulut kayıt sayısı güvenli sınırı aştı.', 200, 'too_many_records');
  }

  async pushRecords(
    session: CloudSession,
    records: readonly CloudRecord[],
    expectedRevisions: Readonly<Record<string, number>> = {}
  ): Promise<CloudPushResult> {
    if (records.length === 0) return { acceptedIds: [], conflicts: [] };
    const sentIds = new Set(records.map((record) => record.id));
    if (sentIds.size !== records.length) {
      throw new CloudRequestError('Aynı kayıt tek istekte iki kez gönderilemez.', 400, 'invalid_record');
    }
    const rows = records.map((record) => {
      const expected = expectedRevisions[record.id] ?? 0;
      if (!Number.isInteger(expected) || expected < 0) {
        throw new CloudRequestError('Geçersiz beklenen sürüm.', 400, 'invalid_record');
      }
      return { ...mapRecordToRow(record), expected_revision: expected };
    });
    const response = await this.request<Record<string, unknown>>(
      '/rest/v1/rpc/push_cloud_records',
      {
        method: 'POST',
        accessToken: session.accessToken,
        body: { p_records: rows },
      }
    );
    if (!response || !Array.isArray(response.accepted) || !Array.isArray(response.conflicts)) {
      throw new CloudRequestError('Bulut yazma yanıtı geçersiz.', 200, 'invalid_response');
    }
    const acceptedIds: string[] = [];
    for (const value of response.accepted) {
      if (typeof value !== 'string' || !sentIds.has(value)) {
        throw new CloudRequestError('Bulut yazma yanıtı geçersiz.', 200, 'invalid_response');
      }
      acceptedIds.push(value);
    }
    const conflicts: SyncConflict[] = [];
    for (const value of response.conflicts) {
      const entry = value && typeof value === 'object' ? (value as Record<string, unknown>) : null;
      const id = entry && typeof entry.id === 'string' ? entry.id : '';
      const reason = entry && typeof entry.reason === 'string' ? entry.reason : '';
      const remoteRow = entry && entry.remote && typeof entry.remote === 'object'
        ? mapRecordRow(entry.remote as Record<string, unknown>)
        : null;
      if (!id || !sentIds.has(id) || !reason || !remoteRow || remoteRow.id !== id) {
        throw new CloudRequestError('Bulut yazma yanıtı geçersiz.', 200, 'invalid_response');
      }
      conflicts.push({
        id,
        reason: reason as SyncConflict['reason'],
        local: null,
        remote: remoteRow,
      });
    }
    const conflictIds = new Set(conflicts.map((conflict) => conflict.id));
    if (conflictIds.size !== conflicts.length ||
        acceptedIds.some((id) => conflictIds.has(id)) ||
        acceptedIds.length + conflicts.length !== sentIds.size) {
      throw new CloudRequestError('Bulut yazma yanıtı geçersiz.', 200, 'invalid_response');
    }
    return { acceptedIds, conflicts };
  }

  async deleteAccount(session: CloudSession): Promise<void> {
    // Hesap silme sunucu tarafında SECURITY DEFINER fonksiyonla yapılır;
    // istemci yalnızca kendi oturumuyla çağırır (bkz. supabase/schema.sql).
    await this.request<unknown>('/rest/v1/rpc/delete_my_account', {
      method: 'POST',
      accessToken: session.accessToken,
      body: {},
    });
  }
}
