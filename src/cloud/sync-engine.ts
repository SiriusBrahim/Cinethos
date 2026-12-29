/**
 * Aşama 7 — Senkronizasyon yürütücüsü.
 *
 * Sıra önemlidir: önce sunucu okunur, çakışma planı hesaplanır, sunucu
 * kayıtları yerel veriye uygulanır ve ancak ondan sonra yerel değişiklikler
 * gönderilir. Herhangi bir adım başarısız olursa hiçbir yerel kayıt
 * "gönderildi" sayılmaz; bir sonraki denemede tekrar gönderilir. Gönderim
 * `on_conflict=user_id,id` ile idempotent olduğundan yarım kalan bir tur çift kayıt
 * üretmez.
 */

import { planSync } from './merge.ts';
import type {
  CloudRecord,
  CloudSession,
  SyncConflict,
  SyncPlan,
  SyncRunReport,
} from './types.ts';
import type { CloudGateway } from './types.ts';

/** Oturum süresi dolmuşsa yeniler; hata durumunda aynı oturumu döndürür. */
export async function ensureFreshSession(
  gateway: Pick<CloudGateway, 'refreshSession'>,
  session: CloudSession,
  nowMs: number = Date.now(),
  skewMs = 60_000
): Promise<CloudSession> {
  if (session.expiresAt - skewMs > nowMs) return session;
  const refreshed = await gateway.refreshSession(session.refreshToken);
  return {
    ...refreshed,
    // Yenileme yanıtı refresh token döndürmezse mevcut olan korunur.
    refreshToken: refreshed.refreshToken || session.refreshToken,
  };
}

export interface RunCloudSyncInput {
  readonly gateway: CloudGateway;
  readonly session: CloudSession;
  readonly localRecords: readonly CloudRecord[];
  /** Son başarılı senkronizasyonun sunucu görüntüsü. */
  readonly base?: Readonly<Record<string, CloudRecord>>;
  /** Sunucudan gelen kayıtları yerel veriye yazan geri çağırma. */
  readonly applyPull: (records: CloudRecord[]) => Promise<void> | void;
  /** Çakışmaları kullanıcıya göstermek için (otomatik çözülmez). */
  readonly onConflicts?: (conflicts: SyncConflict[]) => void;
  /** Aynı anda gönderilecek kayıt sayısı. */
  readonly batchSize?: number;
  readonly nowMs?: number;
}

export interface RunCloudSyncResult extends SyncRunReport {
  readonly session: CloudSession;
  readonly plan?: SyncPlan;
}

/**
 * Tam bir senkronizasyon turu çalıştırır. Hata fırlatmaz; sonucu raporlar
 * (`retryable` alanı çevrimdışı/5xx için `true`).
 */
export async function runCloudSync(input: RunCloudSyncInput): Promise<RunCloudSyncResult> {
  let session = input.session;
  try {
    session = await ensureFreshSession(input.gateway, session, input.nowMs ?? Date.now());
  } catch (error) {
    return {
      ok: false,
      pulled: 0,
      pushed: 0,
      conflicts: [],
      retryable: true,
      error: errorMessage(error),
      session,
    };
  }

  let remote: CloudRecord[];
  try {
    remote = await input.gateway.pullRecords(session);
  } catch (error) {
    return {
      ok: false,
      pulled: 0,
      pushed: 0,
      conflicts: [],
      retryable: isRetryable(error),
      error: errorMessage(error),
      session,
    };
  }

  const plan = planSync({ local: input.localRecords, remote, base: input.base });
  if (plan.conflicts.length > 0) input.onConflicts?.(plan.conflicts);

  if (plan.pull.length > 0) {
    try {
      await input.applyPull(plan.pull);
    } catch (error) {
      return {
        ok: false,
        pulled: 0,
        pushed: 0,
        conflicts: plan.conflicts,
        retryable: false,
        error: `Yerel veri güncellenemedi: ${errorMessage(error)}`,
        session,
        plan,
      };
    }
  }

  const batchSize = Math.max(1, Math.min(200, input.batchSize ?? 100));
  const allConflicts: SyncConflict[] = [...plan.conflicts];
  let pushed = 0;
  for (let index = 0; index < plan.push.length; index += batchSize) {
    const batch = plan.push.slice(index, index + batchSize);
    const expectedRevisions: Record<string, number> = {};
    for (const record of batch) expectedRevisions[record.id] = input.base?.[record.id]?.revision ?? 0;
    try {
      const result = await input.gateway.pushRecords(session, batch, expectedRevisions);
      if (result && Array.isArray(result.conflicts) && result.conflicts.length > 0) {
        allConflicts.push(...result.conflicts);
        input.onConflicts?.(result.conflicts);
      }
      pushed += result && Array.isArray(result.acceptedIds) ? result.acceptedIds.length : batch.length;
    } catch (error) {
      return {
        ok: false,
        pulled: plan.pull.length,
        pushed,
        conflicts: allConflicts,
        retryable: isRetryable(error),
        error: errorMessage(error),
        session,
        plan,
      };
    }
  }

  return {
    ok: true,
    pulled: plan.pull.length,
    pushed,
    conflicts: allConflicts,
    retryable: false,
    session,
    plan,
  };
}

function errorMessage(error: unknown): string {
  if (error instanceof Error) return error.message;
  return String(error);
}

function isRetryable(error: unknown): boolean {
  const candidate = error as { retryable?: unknown; status?: unknown };
  if (typeof candidate?.retryable === 'boolean') return candidate.retryable;
  const status = Number(candidate?.status);
  return !Number.isFinite(status) || status === 0 || status === 408 || status === 429 || status >= 500;
}
