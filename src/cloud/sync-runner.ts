/**
 * Aşama 7.1 — Oturum + yerel profil verisini tek bir senkronizasyon turuna
 * bağlayan yürütücü.
 *
 * `runCloudSync` (sağlayıcıdan bağımsız) yalnızca kayıt listeleriyle çalışır.
 * Bu modül onu uygulama verisiyle birleştirir:
 *   yerel profiller → bulut kayıtları → plan → sunucu kayıtlarını profillere
 *   uygula → yerel değişiklikleri gönder.
 * Ayrıca sonraki turun "base" görüntüsünü üretir ve çakışma çözümünü
 * (yereli koru / sunucuyu kullan) saf fonksiyon olarak sunar. Böylece React'ten
 * bağımsız olarak test edilebilir.
 */

import { planSync, resolveConflict } from './merge.ts';
import { applyCloudRecordsToProfiles, buildCloudRecords } from './record-mapping.ts';
import { pruneBase } from './session-store.ts';
import { runCloudSync } from './sync-engine.ts';
import type {
  CloudGateway,
  CloudRecord,
  CloudSession,
  SyncConflict,
} from './types.ts';
import type { Profile } from '../core/media/types.ts';

export interface CloudRoundInput {
  readonly gateway: CloudGateway;
  readonly session: CloudSession;
  readonly profiles: readonly Profile[];
  readonly activeProfileId: string;
  readonly deviceId: string;
  readonly base?: Readonly<Record<string, CloudRecord>>;
  readonly nowIso?: string;
  readonly batchSize?: number;
}

export interface CloudRoundResult {
  readonly ok: boolean;
  readonly retryable: boolean;
  readonly error?: string;
  readonly session: CloudSession;
  readonly profiles: Profile[];
  readonly activeProfileId: string;
  readonly base: Record<string, CloudRecord>;
  readonly pulled: number;
  readonly pushed: number;
  readonly conflicts: SyncConflict[];
  /** Sunucu kayıtları yerel veriye uygulandı mı? (arayüz belgeyi yeniler) */
  readonly applied: boolean;
}

/**
 * Tek tur. Hata fırlatmaz: sonucu raporlar; `retryable` true ise çağıran
 * turu çevrimdışı kuyruğa alır ve bağlantı gelince tekrar dener.
 */
export async function runCloudRound(input: CloudRoundInput): Promise<CloudRoundResult> {
  const nowIso = input.nowIso ?? new Date().toISOString();
  const localRecords = buildCloudRecords({
    profiles: input.profiles,
    deviceId: input.deviceId,
    nowIso,
    previous: input.base,
  });

  let appliedResult = {
    profiles: [...input.profiles] as Profile[],
    activeProfileId: input.activeProfileId,
    appliedItems: 0,
    removedItems: 0,
    createdProfiles: 0,
  };
  let applied = false;

  const report = await runCloudSync({
    gateway: input.gateway,
    session: input.session,
    localRecords,
    base: input.base,
    batchSize: input.batchSize,
    nowMs: Date.parse(nowIso) || Date.now(),
    applyPull: (records) => {
      appliedResult = applyCloudRecordsToProfiles({
        profiles: input.profiles,
        activeProfileId: input.activeProfileId,
        records,
        nowIso,
      });
      applied = true;
    },
  });

  // Base görüntüsü yalnızca başarıyla uygulanan/gönderilen kayıtlarla güncellenir.
  const nextBase: Record<string, CloudRecord> = { ...(input.base ?? {}) };
  if (report.plan) {
    for (const record of report.plan.pull) nextBase[record.id] = record;
    for (const record of report.plan.push.slice(0, report.pushed)) nextBase[record.id] = record;
  }

  return {
    ok: report.ok,
    retryable: report.retryable,
    ...(report.error ? { error: report.error } : {}),
    session: report.session,
    profiles: applied ? appliedResult.profiles : [...input.profiles],
    activeProfileId: applied ? appliedResult.activeProfileId : input.activeProfileId,
    base: pruneBase(nextBase),
    pulled: report.pulled,
    pushed: report.pushed,
    conflicts: report.conflicts,
    applied,
  };
}

export type ConflictChoice = 'keep-local' | 'use-remote';

export interface ResolveConflictInput {
  readonly profiles: readonly Profile[];
  readonly activeProfileId: string;
  readonly conflict: SyncConflict;
  readonly choice: ConflictChoice;
  /** `keep-local` seçildiğinde yeni sürümü yazacak cihaz kimliği. */
  readonly deviceId: string;
  readonly nowIso?: string;
}

export interface ResolveConflictResult {
  readonly profiles: Profile[];
  readonly activeProfileId: string;
  /** Sunucuya gönderilecek kayıt (yereli koru). */
  readonly push: CloudRecord | null;
  /** Yerel veriye uygulanacak kayıt (sunucuyu kullan). */
  readonly pull: CloudRecord | null;
  /** Yeni base görüntüsüne yazılacak kayıt. */
  readonly baseEntry: CloudRecord | null;
}

/**
 * Kullanıcının çakışma kararını uygulanabilir işleme çevirir. "Son yazan
 * kazanır" yok: karar açıkça kullanıcıdan gelir. Yereli koru seçildiğinde
 * sürüm her iki taraftan büyük olacak şekilde artırılır ve kayıt yeniden
 * gönderilir; böylece diğer cihaz bir sonraki turda bunu alır.
 */
export function applyConflictChoice(input: ResolveConflictInput): ResolveConflictResult {
  const nowIso = input.nowIso ?? new Date().toISOString();
  const outcome = resolveConflict(input.conflict, input.choice);

  if (outcome.pull) {
    const appliedResult = applyCloudRecordsToProfiles({
      profiles: input.profiles,
      activeProfileId: input.activeProfileId,
      records: [outcome.pull],
      nowIso,
    });
    return {
      profiles: appliedResult.profiles,
      activeProfileId: appliedResult.activeProfileId,
      push: null,
      pull: outcome.pull,
      baseEntry: outcome.pull,
    };
  }

  if (!outcome.push) {
    return {
      profiles: [...input.profiles],
      activeProfileId: input.activeProfileId,
      push: null,
      pull: null,
      baseEntry: null,
    };
  }

  const push: CloudRecord = {
    ...outcome.push,
    // `resolveConflict` sürümü zaten iki taraftan büyük olacak şekilde artırır.
    revision: Math.max(outcome.push.revision, input.conflict.remote.revision + 1),
    updatedAt: nowIso,
    deviceId: input.deviceId,
  };
  return {
    profiles: [...input.profiles],
    activeProfileId: input.activeProfileId,
    push,
    pull: null,
    baseEntry: push,
  };
}

/** Arayüzün yeniden hesaplaması için planı önizler (istek göndermez). */
export function previewCloudPlan(
  input: Omit<CloudRoundInput, 'gateway' | 'session'>
): ReturnType<typeof planSync> {
  const nowIso = input.nowIso ?? new Date().toISOString();
  const localRecords = buildCloudRecords({
    profiles: input.profiles,
    deviceId: input.deviceId,
    nowIso,
    previous: input.base,
  });
  const remote = Object.values(input.base ?? {});
  return planSync({ local: localRecords, remote, base: input.base });
}
