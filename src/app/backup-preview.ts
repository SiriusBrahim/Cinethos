/**
 * Aşama 7 — Geri yükleme öncesi etki özeti (saf fonksiyonlar).
 *
 * Kullanıcı dosyayı seçtikten sonra **uygulamadan önce** kaç kaydın
 * ekleneceğini, güncelleneceğini, değişmeyeceğini ve (üzerine yazma modunda)
 * kaç kaydın kaldırılacağını görür. Aynı zamanda hatalı/boş dosyanın mevcut
 * veriye dokunmadığını garanti eden doğrulama noktasıdır.
 */

import { makeMediaKey } from '../core/keys.ts';
import type { SavedItem } from '../core/media/types.ts';
import { stableStringify } from '../cloud/merge.ts';

export type BackupApplyMode = 'merge' | 'overwrite';

export interface BackupApplyPreview {
  readonly mode: BackupApplyMode;
  readonly added: number;
  readonly updated: number;
  readonly unchanged: number;
  /** Yalnızca `overwrite` modunda anlamlıdır; `merge` modunda her zaman 0. */
  readonly removed: number;
  readonly incomingTotal: number;
  readonly currentTotal: number;
  readonly incomingInvalid: number;
}

export function mediaKeyForItem(item: SavedItem): string {
  try {
    const key = makeMediaKey(item?.media_type as SavedItem['media_type'], item?.id as SavedItem['id']);
    // Geçersiz/girişsiz kayıtlarda çekirdek 'unknown:' üretir; bu bir anahtar değildir.
    if (key && key.includes(':') && !key.startsWith('unknown:')) return key;
  } catch {
    /* aşağıdaki yedek anahtara düşülür */
  }
  return `${item?.media_type ?? 'movie'}:${String(item?.id ?? '')}`;
}

function isUsableItem(item: unknown): item is SavedItem {
  if (!item || typeof item !== 'object') return false;
  const candidate = item as Partial<SavedItem>;
  if (candidate.id === undefined || candidate.id === null || candidate.id === '') return false;
  if (candidate.media_type !== 'movie' && candidate.media_type !== 'tv') return false;
  return true;
}

/**
 * Mevcut ve içe aktarılacak listeyi karşılaştırır. Girdiler değiştirilmez.
 * Geçersiz kayıtlar sayılır ve uygulanmaz; bu sayı arayüzde gösterilir.
 */
export function summarizeBackupApply(input: {
  readonly current: readonly SavedItem[];
  readonly incoming: readonly SavedItem[];
  readonly mode: BackupApplyMode;
}): BackupApplyPreview {
  const currentByKey = new Map<string, SavedItem>();
  for (const item of input.current) {
    if (!isUsableItem(item)) continue;
    currentByKey.set(mediaKeyForItem(item), item);
  }

  let added = 0;
  let updated = 0;
  let unchanged = 0;
  let incomingInvalid = 0;
  const incomingKeys = new Set<string>();

  for (const item of input.incoming) {
    if (!isUsableItem(item)) {
      incomingInvalid += 1;
      continue;
    }
    const key = mediaKeyForItem(item);
    incomingKeys.add(key);
    const existing = currentByKey.get(key);
    if (!existing) {
      added += 1;
      continue;
    }
    // Sadece "kullanıcıya görünen" alanlar karşılaştırılır; türetilmiş
    // zaman damgaları tek başına "güncellendi" sayılmaz.
    if (comparableSnapshot(existing) === comparableSnapshot(item)) unchanged += 1;
    else updated += 1;
  }

  let removed = 0;
  if (input.mode === 'overwrite') {
    for (const key of currentByKey.keys()) {
      if (!incomingKeys.has(key)) removed += 1;
    }
  }

  return {
    mode: input.mode,
    added,
    updated,
    unchanged,
    removed,
    incomingTotal: input.incoming.length,
    currentTotal: input.current.length,
    incomingInvalid,
  };
}

const COMPARED_FIELDS = [
  'id',
  'media_type',
  'title',
  'name',
  'status',
  'personal_rating',
  'overview',
  'release_date',
  'first_air_date',
  'vote_average',
  'watched_episodes',
  'season_progress',
  'episodes_watched',
  'current_season',
  'genre_ids',
  'custom',
] as const;

function comparableSnapshot(item: SavedItem): string {
  const picked: Record<string, unknown> = {};
  for (const field of COMPARED_FIELDS) {
    const value = (item as unknown as Record<string, unknown>)[field];
    if (value !== undefined) picked[field] = value;
  }
  return stableStringify(picked);
}
