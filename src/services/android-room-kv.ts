/**
 * Android Room depo köprüsü.
 *
 * Android'de IndexedDB/localStorage yerine Stage 3 facade üzerinden Room
 * kullanılır. Okuma/yazma hataları yutulmaz; çağıran başarısızlığı görür ve
 * Browser Storage'a sessizce düşülmez.
 *
 * Yazma gerçek upsert'tir: yalnızca verilen kayıt yazılır, aynı grup/kapsam
 * altındaki diğer kayıtlar korunur. Silme yalnızca istenen kaydı kaldırır.
 * Aynı grup/kapsam için yazma ve silme işlemleri sıraya alınır; eşzamanlı
 * çağrılar birbirinin güncellemesini kaybetmez.
 *
 * Bu modül yalnızca okuma/yazma yardımcılarını içerir. Servisler kendi
 * kapsamlarını (profil/global) ve kayıt anahtarlarını açıkça verir.
 */

import { deleteNativeStage3Record, isNativeAndroid, type Stage3Group } from './native-android.ts';
import { stage3Persistence } from './stage3-persistence.ts';

export interface AndroidRoomWriteResult {
  persisted: boolean;
  error?: string;
}

/** Stage 3 facade sözleşmesi; testlerde sahte bir arka uç enjekte edilebilir. */
export interface RoomFacade {
  read<T = unknown>(group: Stage3Group, scopeId: string): Promise<{ key: string; payload: T }[]>;
  write<T = unknown>(
    group: Stage3Group,
    scopeId: string,
    records: readonly { key: string; payload: T }[],
  ): Promise<unknown>;
  /** Tek kaydı siler. Verilmezse okuma + kalanları yazma yoluna düşülür. */
  remove?(group: Stage3Group, scopeId: string, recordKey: string): Promise<unknown>;
}

export function androidRoomEnabled(): boolean {
  return isNativeAndroid();
}

/** Enjekte edilen sahte facade testlerde platform kontrolünü atlar. */
function ensureEnabled(facade?: RoomFacade): void {
  if (facade) return;
  if (!isNativeAndroid()) throw new Error('Android Room deposu etkin değil.');
}

function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

/**
 * Aynı grup/kapsam için işlemleri sıraya alır. Room yazımı upsert olsa da
 * okuma-değiştirme-yazma ve silme adımları arasında yarış olmamalıdır.
 */
const scopeChains = new Map<string, Promise<unknown>>();

async function serializeScope<T>(
  group: Stage3Group,
  scopeId: string,
  task: () => Promise<T>,
): Promise<T> {
  const chainKey = `${group}\u0000${scopeId}`;
  const previous = scopeChains.get(chainKey) ?? Promise.resolve();
  const run = previous.then(task, task);
  scopeChains.set(
    chainKey,
    run.then(
      () => undefined,
      () => undefined,
    ),
  );
  return run;
}

/** Tek kaydı Room'dan okur; kayıt yoksa null döner. Okuma hatası fırlatılır. */
export async function androidRoomGet<T>(
  group: Stage3Group,
  scopeId: string,
  recordKey: string,
  facade: RoomFacade = stage3Persistence,
): Promise<T | null> {
  ensureEnabled(facade === stage3Persistence ? undefined : facade);
  const rows = await facade.read<T>(group, scopeId);
  const row = rows.find((entry) => entry && entry.key === recordKey);
  return row ? row.payload : null;
}

/**
 * Tek kaydı Room'a yazar. Hata fırlatılmaz; sonuç açıkça `persisted:false`
 * olarak döner ve çağıran bunu başarı saymaz.
 */
export async function androidRoomSet<T>(
  group: Stage3Group,
  scopeId: string,
  recordKey: string,
  payload: T,
  facade: RoomFacade = stage3Persistence,
): Promise<AndroidRoomWriteResult> {
  if (facade === stage3Persistence && !isNativeAndroid()) {
    return { persisted: false, error: 'Android Room deposu etkin değil.' };
  }
  try {
    await serializeScope(group, scopeId, () =>
      facade.write<T>(group, scopeId, [{ key: recordKey, payload }]),
    );
    return { persisted: true };
  } catch (error) {
    const message = errorMessage(error);
    console.warn(`[AndroidRoom] Write failed for ${group}/${scopeId}/${recordKey}:`, message);
    return { persisted: false, error: message };
  }
}

/** Tek kaydı siler: gruptaki diğer kayıtlar korunur. Okuma hatası fırlatılır. */
export async function androidRoomDelete(
  group: Stage3Group,
  scopeId: string,
  recordKey: string,
  facade: RoomFacade = stage3Persistence,
): Promise<AndroidRoomWriteResult> {
  if (facade === stage3Persistence && !isNativeAndroid()) {
    return { persisted: false, error: 'Android Room deposu etkin değil.' };
  }
  try {
    await serializeScope(group, scopeId, async () => {
      if (facade === stage3Persistence) {
        await deleteNativeStage3Record(group, scopeId, recordKey);
        return;
      }
      if (facade.remove) {
        await facade.remove(group, scopeId, recordKey);
        return;
      }
      // Sahte facade geri dönüşü: yalnızca hedef kayıt çıkarılır.
      const rows = await facade.read(group, scopeId);
      const remaining = rows
        .filter((entry) => entry && entry.key !== recordKey)
        .map((entry) => ({ key: entry.key, payload: entry.payload }));
      if (rows.length === remaining.length) return;
      await facade.write(group, scopeId, remaining);
    });
    return { persisted: true };
  } catch (error) {
    const message = errorMessage(error);
    console.warn(`[AndroidRoom] Delete failed for ${group}/${scopeId}/${recordKey}:`, message);
    return { persisted: false, error: message };
  }
}
