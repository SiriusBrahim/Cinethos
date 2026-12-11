/**
 * F5.2-02 / B-21 — App state ↔ yerel kalıcılık koordinasyonu.
 *
 * Autosave effect'i, kirli işaret kararı ve profil bazlı en-iyi-çaba yazımı
 * tek bir hook'ta toplanır. Plan saf `persistence-plan.ts` içinde üretilir;
 * B-21 ile yazımlar `local-write-scheduler.ts` üzerinden birleştirilir ve
 * sekme gizlenirken/kapanırken bekleyen yazım flush edilir.
 *
 * Veri güvenliği: kota dolduğunda hiçbir alan kırpılmaz, eski değer korunur
 * ve başarısız yazım kullanıcıya bildirilir (`onWriteFailure`).
 */

import { useCallback, useEffect, useRef } from 'react';
import type { MutableRefObject } from 'react';
import type { Profile, SavedItem } from '../../core/cinetrack-core.ts';
import { saveUserListsIdb } from '../../services/storage-idb.ts';
import { stage3Persistence } from '../../services/stage3-persistence.ts';
import { isNativeAndroid } from '../../services/native-android.ts';
import { DIRTY_KEY, listStorageKey } from '../profile-storage.ts';
import {
  applyStorageWrites,
  buildProfileWritePlans,
  decideDirtyAfterSync,
  type ApplyStorageResult,
  type PersistenceSnapshot,
} from './persistence-plan.ts';
import { StorageWriteScheduler } from './local-write-scheduler.ts';

export interface AppPersistenceRefs {
  hydratedRef: MutableRefObject<boolean>;
  applyingRemoteSnapshotRef: MutableRefObject<boolean>;
  isDirtyRef: MutableRefObject<boolean>;
  localEditedDuringStartupRef: MutableRefObject<boolean>;
}

export interface UseAppPersistenceParams extends PersistenceSnapshot {
  serverSyncReady: boolean;
  refs: AppPersistenceRefs;
  /** Kota/yazma hatası olduğunda çağrılır; kullanıcıya bildirim için. */
  onWriteFailure?: (failedKeys: string[]) => void;
  /** Yeniden başarılı yazımda çağrılır (uyarıyı temizlemek için). */
  onWriteSuccess?: () => void;
}

function browserStorage(): Storage | null {
  try {
    return typeof localStorage !== 'undefined' ? localStorage : null;
  } catch {
    return null;
  }
}

export interface PersistenceWriteResult { ok: boolean; failures: string[] }

export interface AppPersistenceController {
  persistProfilesBestEffort: (profilesList: Profile[]) => Promise<PersistenceWriteResult>;
  /** Bekleyen yazımı hemen uygular. */
  flushPending: () => ApplyStorageResult | null;
}

export interface PersistProfileSnapshotsDeps {
  /** Android mi? Android'de Browser Storage'a hiç yazılmaz. */
  isAndroid: boolean;
  /** Web/PWA Browser Storage; Android'de null olabilir. */
  storage: Storage | null;
  /** Room (Stage 3 facade) yazımı. */
  roomWrite: (group: 'preferences' | 'favoriteActors' | 'tombstones' | 'savedItems' | 'profiles', scopeId: string, records: readonly { key: string; payload: unknown }[]) => Promise<unknown>;
  /** Web/PWA IndexedDB kullanıcı listesi yazımı. */
  writeUserLists: (profileId: string, items: SavedItem[]) => Promise<unknown>;
}

/**
 * Profil anlık görüntülerini platforma göre yazar (React'ten bağımsız, test
 * edilebilir). Dönen liste başarısız anahtarlardır; boş değilse yazım başarılı
 * sayılmaz. Android'de localStorage ve saveUserListsIdb çağrılmaz.
 */
export async function persistProfileSnapshots(
  profilesList: Profile[],
  deps: PersistProfileSnapshotsDeps,
): Promise<string[]> {
  const failures: string[] = [];
  const plans = buildProfileWritePlans(profilesList);

  if (deps.isAndroid) {
    // Önce `profiles` kaydı yazılır: gerçek Room profil satırları bu yazımla
    // oluşur/güncellenir. Satırlar yokken grup yazımı PROFILE_NOT_FOUND alır.
    if (plans.length > 0) {
      try {
        await deps.roomWrite('profiles', 'global', [{ key: 'profiles', payload: profilesList }]);
      } catch (error) {
        const reason = String((error as { message?: unknown })?.message ?? error);
        failures.push(`room:${reason}`);
        console.warn('Stage 3 persistence write failed:', reason);
        return failures;
      }
    }
    const pendingWrites: Promise<unknown>[] = [];
    for (const plan of plans) {
      const profile = profilesList.find((p) => p.id === plan.profileId);
      // Her profilin kendi kapsamındaki kayıtları yazılır; böylece profil
      // değişiminde hedef profil verisi Room'da hazır olur.
      pendingWrites.push(
        deps.roomWrite('preferences', plan.profileId, [
          { key: 'preferences', payload: profile?.preferences ?? {} },
        ]),
        deps.roomWrite('favoriteActors', plan.profileId, [
          { key: 'favoriteActors', payload: profile?.favoriteActors ?? [] },
        ]),
        deps.roomWrite('tombstones', plan.profileId, [
          { key: 'tombstones', payload: profile?.deleted_keys ?? {} },
        ]),
        deps.roomWrite('savedItems', plan.profileId, [
          { key: 'savedItems', payload: plan.items },
        ]),
      );
    }
    const results = await Promise.allSettled(pendingWrites);
    // Promise.allSettled sonuçlarının her biri kontrol edilir; herhangi bir
    // Room yazımı başarısızsa hata persistence hata mekanizmasına iletilir.
    for (const result of results) {
      if (result.status === 'rejected') {
        const reason = String((result.reason as { message?: unknown })?.message ?? result.reason);
        failures.push(`room:${reason}`);
        console.warn('Stage 3 persistence write failed:', reason);
      }
    }
    return failures;
  }

  const pendingWrites: Promise<unknown>[] = [];
  for (const plan of plans) {
    if (deps.storage) {
      const result = applyStorageWrites(deps.storage, plan.writes);
      failures.push(...result.failed.map((failure) => failure.key));
      // B-21: kota hatasında liste kırpılarak yazılmaz; hata raporlanır ve
      // tam veri React state'inde + IndexedDB'de korunur.
      try {
        deps.storage.setItem(listStorageKey(plan.profileId), JSON.stringify(plan.items));
      } catch (error) {
        failures.push(listStorageKey(plan.profileId));
        console.warn('LocalStorage save warning:', error);
      }
    }
    // Web/PWA: IndexedDB kullanıcı listeleri yazımı (Android'de çağrılmaz).
    pendingWrites.push(deps.writeUserLists(plan.profileId, plan.items));
  }
  const results = await Promise.allSettled(pendingWrites);
  for (const result of results) {
    if (result.status === 'rejected') {
      const reason = String((result.reason as { message?: unknown })?.message ?? result.reason);
      failures.push(`room:${reason}`);
      console.warn('Stage 3 persistence write failed:', reason);
    }
  }
  return failures;
}

export function useAppPersistence({
  serverSyncReady,
  refs,
  onWriteFailure,
  onWriteSuccess,
  ...snapshot
}: UseAppPersistenceParams): AppPersistenceController {
  const { hydratedRef, applyingRemoteSnapshotRef, isDirtyRef, localEditedDuringStartupRef } = refs;
  const onWriteFailureRef = useRef(onWriteFailure);
  onWriteFailureRef.current = onWriteFailure;
  const onWriteSuccessRef = useRef(onWriteSuccess);
  onWriteSuccessRef.current = onWriteSuccess;

  const schedulerRef = useRef<StorageWriteScheduler | null>(null);
  if (schedulerRef.current === null && browserStorage() && !isNativeAndroid()) {
    schedulerRef.current = new StorageWriteScheduler({
      storage: browserStorage() as Storage,
      delayMs: 250,
      onResult: (result) => {
        if (result.failed.length > 0) {
          onWriteFailureRef.current?.(result.failed.map((failure) => failure.key));
        } else {
          onWriteSuccessRef.current?.();
        }
      },
    });
  }
  const snapshotRef = useRef<PersistenceSnapshot>(snapshot);
  snapshotRef.current = snapshot;

  const flushPending = useCallback((): ApplyStorageResult | null => {
    return schedulerRef.current?.flush() ?? null;
  }, []);

  useEffect(() => {
    // Android: Browser Storage yazımları devre dışı; Room facade kullanılır.
    if (isNativeAndroid()) return;
    const storage = browserStorage();
    const scheduler = schedulerRef.current;
    if (!storage || !scheduler) return;

    scheduler.request({
      profiles: snapshot.profiles,
      activeProfileId: snapshot.activeProfileId,
      profileName: snapshot.profileName,
      preferences: snapshot.preferences,
      favoriteActors: snapshot.favoriteActors,
      deletedKeys: snapshot.deletedKeys,
      savedItems: snapshot.savedItems,
    });

    const decision = decideDirtyAfterSync({
      hydrated: hydratedRef.current,
      applyingRemoteSnapshot: applyingRemoteSnapshotRef.current,
      serverSyncReady,
    });

    if (!hydratedRef.current) {
      hydratedRef.current = true;
      return;
    }
    if (applyingRemoteSnapshotRef.current) {
      applyingRemoteSnapshotRef.current = false;
      return;
    }
    if (decision.markDirty) {
      isDirtyRef.current = true;
      if (decision.editedDuringStartup) {
        localEditedDuringStartupRef.current = true;
      } else {
        try {
          storage.setItem(DIRTY_KEY, '1');
        } catch {
          // Kota doluysa kirli işareti bellekte tutulur.
        }
      }
    }
  }, [
    snapshot.profiles,
    snapshot.activeProfileId,
    snapshot.profileName,
    snapshot.savedItems,
    snapshot.preferences,
    snapshot.favoriteActors,
    snapshot.deletedKeys,
    serverSyncReady,
    hydratedRef,
    applyingRemoteSnapshotRef,
    isDirtyRef,
    localEditedDuringStartupRef,
  ]);

  // B-21: sekme gizlenirken veya kapanırken bekleyen yazım kaybolmaz.
  useEffect(() => {
    if (typeof document === 'undefined' || typeof window === 'undefined') return;
    const flush = () => {
      flushPending();
    };
    const handleVisibilityChange = () => {
      if (document.visibilityState === 'hidden') flush();
    };
    document.addEventListener('visibilitychange', handleVisibilityChange);
    window.addEventListener('pagehide', flush);
    return () => {
      document.removeEventListener('visibilitychange', handleVisibilityChange);
      window.removeEventListener('pagehide', flush);
      flush();
    };
  }, [flushPending]);

  const persistProfilesBestEffort = useCallback(async (profilesList: Profile[]): Promise<PersistenceWriteResult> => {
    // Android: Browser Storage yazımları devre dışı; Room facade kullanılır.
    // saveUserListsIdb Android'de çağrılmaz.
    const failures = await persistProfileSnapshots(profilesList, {
      isAndroid: isNativeAndroid(),
      storage: isNativeAndroid() ? null : browserStorage(),
      roomWrite: (group, scopeId, records) => stage3Persistence.write(group, scopeId, records),
      writeUserLists: (profileId, items) => saveUserListsIdb(profileId, items),
    });
    if (failures.length > 0) {
      onWriteFailureRef.current?.(failures);
    } else {
      onWriteSuccessRef.current?.();
    }
    // Critical callers can fail closed; legacy autosave callers may ignore
    // the result without producing unhandled promise rejections.
    return { ok: failures.length === 0, failures };
  }, []);

  return { persistProfilesBestEffort, flushPending };
}
