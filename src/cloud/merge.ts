/**
 * Aşama 7 — Çakışma güvenli senkronizasyon planlayıcısı (saf fonksiyonlar).
 *
 * Bilinçli olarak "son yazan kazanır" uygulanmaz:
 * - İki cihaz aynı kaydı değiştirdiyse kayıt otomatik ezilmez; çakışma
 *   listesine düşer ve kullanıcı karar verir.
 * - Silme işaretleri (tombstone) her zaman taşınır; bir cihazda silinen kayıt
 *   diğer cihazda kendiliğinden geri gelmez.
 * - Silinmiş bir kayıt sonradan düzenlendiyse bu da çakışmadır; silme sessizce
 *   geri alınmaz.
 */

import type { CloudRecord, SyncConflict, SyncPlan } from './types.ts';

export interface PlanSyncInput {
  readonly local: readonly CloudRecord[];
  readonly remote: readonly CloudRecord[];
  /**
   * Son başarılı senkronizasyondan kalan sunucu görüntüsü. Bilinmeyen kayıtlar
   * "hiç senkronize edilmemiş" sayılır.
   */
  readonly base?: Readonly<Record<string, CloudRecord>>;
}

function indexById(records: readonly CloudRecord[]): Map<string, CloudRecord> {
  const map = new Map<string, CloudRecord>();
  for (const record of records) {
    if (!record || typeof record.id !== 'string' || !record.id) continue;
    map.set(record.id, record);
  }
  return map;
}

/** Bir kaydın içerik olarak değişip değişmediğini sürüm/yazma zamanıyla anlar. */
function changedSinceBase(
  record: CloudRecord | undefined,
  base: CloudRecord | undefined
): boolean {
  if (!record) return false;
  if (!base) return true;
  if (record.revision !== base.revision) return true;
  return record.updatedAt !== base.updatedAt || (record.deletedAt ?? null) !== (base.deletedAt ?? null);
}

function isDeleted(record: CloudRecord | undefined): boolean {
  return Boolean(record && record.deletedAt);
}

/** Silme işareti, karşı taraftaki canlı kaydın son düzenlemesinden sonra mı? */
function deleteSupersedes(record: CloudRecord, candidate: CloudRecord): boolean {
  if (!record.deletedAt) return false;
  return record.deletedAt >= (candidate.updatedAt || '');
}

/**
 * Yerel ve sunucu kayıtlarını karşılaştırıp uygulanacak işlemleri üretir.
 * Girdi dizilerini değiştirmez; sonuç deterministiktir.
 */
export function planSync(input: PlanSyncInput): SyncPlan {
  const local = indexById(input.local);
  const remote = indexById(input.remote);
  const base = input.base ?? {};

  const pull: CloudRecord[] = [];
  const push: CloudRecord[] = [];
  const conflicts: SyncConflict[] = [];
  let unchanged = 0;

  const allIds = new Set<string>([...local.keys(), ...remote.keys()]);
  for (const id of [...allIds].sort()) {
    const localRecord = local.get(id);
    const remoteRecord = remote.get(id);
    const baseRecord = base[id];

    // Yalnızca yerelde var: sunucuya gönderilir (yeni veya yerel güncelleme).
    if (!remoteRecord) {
      if (localRecord) push.push(localRecord);
      continue;
    }

    // Sunucuda silinmiş (tombstone).
    if (isDeleted(remoteRecord)) {
      if (!localRecord) {
        unchanged += 1;
        continue;
      }
      if (isDeleted(localRecord)) {
        unchanged += 1;
        continue;
      }
      if (deleteSupersedes(remoteRecord, localRecord)) {
        // Silme, yerel düzenlemeden sonra: silme uygulanır, kayıt geri gelmez.
        pull.push(remoteRecord);
        continue;
      }
      // Yerel düzenleme silmeden sonra: sessizce silmeyiz, kullanıcıya sorarız.
      conflicts.push({
        id,
        reason: 'deleted-remotely-but-edited-locally',
        local: localRecord,
        remote: remoteRecord,
      });
      continue;
    }

    // Yalnızca sunucuda var (başka cihazda oluşturulmuş veya bu cihazda yok).
    if (!localRecord) {
      pull.push(remoteRecord);
      continue;
    }

    // Yerelde silinmiş, sunucuda canlı: silme işareti gönderilir.
    if (isDeleted(localRecord) && !isDeleted(remoteRecord)) {
      if (deleteSupersedes(localRecord, remoteRecord)) {
        push.push(localRecord);
      } else {
        conflicts.push({
          id,
          reason: 'both-modified',
          local: localRecord,
          remote: remoteRecord,
        });
      }
      continue;
    }

    const localChanged = changedSinceBase(localRecord, baseRecord);
    const remoteChanged = changedSinceBase(remoteRecord, baseRecord);

    if (!localChanged && !remoteChanged) {
      unchanged += 1;
      continue;
    }
    if (localChanged && !remoteChanged) {
      push.push(localRecord);
      continue;
    }
    if (!localChanged && remoteChanged) {
      pull.push(remoteRecord);
      continue;
    }

    // İki taraf da değişti. Aynı içerikse çakışma yok; yalnızca sürüm eşitlenir.
    if (recordsEquivalent(localRecord, remoteRecord)) {
      unchanged += 1;
      continue;
    }
    conflicts.push({ id, reason: 'both-modified', local: localRecord, remote: remoteRecord });
  }

  return {
    pull,
    push,
    conflicts,
    stats: {
      localCount: local.size,
      remoteCount: remote.size,
      unchanged,
      pulled: pull.length,
      pushed: push.length,
      conflicts: conflicts.length,
    },
  };
}

/** İçerik karşılaştırması: sürüm/zaman damgası dışındaki her şey. */
export function recordsEquivalent(a: CloudRecord, b: CloudRecord): boolean {
  if (a.kind !== b.kind || a.profileId !== b.profileId || a.key !== b.key) return false;
  if ((a.deletedAt ?? null) !== (b.deletedAt ?? null)) return false;
  if (a.payload === null || b.payload === null) return a.payload === b.payload;
  return stableStringify(a.payload) === stableStringify(b.payload);
}

/** Anahtar sırasından bağımsız JSON serileştirme (deterministik hash için). */
export function stableStringify(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value) ?? 'null';
  if (Array.isArray(value)) return `[${value.map((entry) => stableStringify(entry)).join(',')}]`;
  const record = value as Record<string, unknown>;
  const keys = Object.keys(record).sort();
  return `{${keys
    .filter((key) => record[key] !== undefined)
    .map((key) => `${JSON.stringify(key)}:${stableStringify(record[key])}`)
    .join(',')}}`;
}

/**
 * Bir çakışmayı kullanıcının seçimiyle sonuçlandırır: yerel kopyayı koru
 * (yerel kayıt yeni sürümle gönderilir) veya sunucu kopyasını uygula.
 */
export function resolveConflict(
  conflict: SyncConflict,
  choice: 'keep-local' | 'use-remote'
): { readonly push: CloudRecord | null; readonly pull: CloudRecord | null } {
  if (choice === 'use-remote') return { push: null, pull: conflict.remote };
  if (!conflict.local) return { push: null, pull: conflict.remote };
  const nextRevision = Math.max(conflict.local.revision, conflict.remote.revision) + 1;
  return {
    push: { ...conflict.local, revision: nextRevision, updatedAt: conflict.remote.updatedAt },
    pull: null,
  };
}
