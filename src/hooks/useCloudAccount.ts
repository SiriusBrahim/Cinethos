/**
 * Aşama 7.1 — Bulut hesabı ve senkronizasyon bağlantısı (React).
 *
 * Bileşenler yalnızca bu kancayı kullanır; ağ/plan/persist mantığı
 * `src/cloud/*` modüllerinde ve testlerle doğrulanır. Kanca:
 * - oturumu ve son senkronizasyon görüntüsünü cihazda saklar,
 * - giriş/çıkış, kayıt, şifre sıfırlama, e-posta doğrulama bilgisini yönetir,
 * - oturum belirdiğinde (ilk açılış *veya* sonradan giriş) ilk turu başlatır,
 * - yerel veri değiştiğinde debounce edilmiş otomatik tur başlatır,
 * - yerel değişiklikleri gönderir, sunucu değişikliklerini uygular,
 * - başarısız turu kontrollü üstel geri çekilmeyle yeniden dener
 *   (`src/cloud/sync-retry.ts`); çevrimdışıyken bekler, bağlantı gelince sürer,
 * - çakışmaları otomatik çözmez; kullanıcıya seçenek sunar.
 */

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { DataDocument, Profile } from '../core/media/types.ts';
import { CURRENT_SCHEMA_VERSION, ENGINE_VERSION } from '../core/media/document-types.ts';
import { resolveCloudConfig } from '../cloud/cloud-config.ts';
import {
  clearCloudState,
  getOrCreateDeviceId,
  readCloudState,
  writeCloudState,
  type StoredCloudState,
} from '../cloud/session-store.ts';
import { applyConflictChoice, runCloudRound } from '../cloud/sync-runner.ts';
import {
  createAutoSyncDebouncer,
  decideSessionStart,
  fingerprintLocalData,
  shouldAutoSync,
  type AutoSyncDebouncer,
} from '../cloud/sync-schedule.ts';
import { createSyncRetrier, type SyncRetrier } from '../cloud/sync-retry.ts';
import { deriveCloudStatus, type CloudStatusView } from '../cloud/sync-status.ts';
import { SupabaseCloudGateway, CloudRequestError } from '../cloud/supabase-rest.ts';
import type { CloudSession, SyncConflict } from '../cloud/types.ts';

export interface UseCloudAccountOptions {
  readonly profiles: readonly Profile[];
  readonly activeProfileId: string;
  /** Sunucudan gelen kayıtlar uygulandığında tam belge (mevcut birleştirme yolu). */
  readonly onDocument: (document: DataDocument) => void;
}

export interface CloudAccountApi {
  readonly configured: boolean;
  readonly configurationHint: string;
  readonly session: CloudSession | null;
  readonly busy: boolean;
  readonly status: CloudStatusView;
  readonly conflicts: SyncConflict[];
  readonly counts: { readonly pulled: number; readonly pushed: number } | null;
  readonly lastSyncAt: string | null;
  readonly pending: boolean;
  readonly online: boolean;
  readonly error: string | null;
  readonly notice: string | null;
  readonly emailVerificationRequired: boolean;
  readonly signUp: (email: string, password: string) => Promise<void>;
  readonly signIn: (email: string, password: string) => Promise<void>;
  readonly signOut: () => Promise<void>;
  readonly requestPasswordReset: (email: string) => Promise<void>;
  readonly deleteAccount: () => Promise<void>;
  readonly syncNow: () => Promise<void>;
  readonly resolve: (conflictId: string, choice: 'keep-local' | 'use-remote') => Promise<void>;
  readonly dismissNotice: () => void;
}

const EMPTY_STATE: StoredCloudState = {
  session: null,
  base: {},
  lastSyncAt: null,
  pendingSince: null,
};

function safeStorage(): Storage | null {
  try {
    if (typeof localStorage === 'undefined') return null;
    return localStorage;
  } catch {
    return null;
  }
}

function errorText(error: unknown): string {
  if (error instanceof CloudRequestError) return error.message;
  if (error instanceof Error) return error.message;
  return String(error);
}

function buildDocument(profiles: readonly Profile[], activeProfileId: string, nowIso: string): DataDocument {
  return {
    version: 3,
    schemaVersion: CURRENT_SCHEMA_VERSION,
    engineVersion: ENGINE_VERSION,
    activeProfileId,
    profiles: profiles as Profile[],
    updatedAt: nowIso,
  };
}

export function useCloudAccount(options: UseCloudAccountOptions): CloudAccountApi {
  const config = useMemo(() => resolveCloudConfig(), []);
  const gateway = useMemo(
    () => (config.ok ? new SupabaseCloudGateway({ url: config.config.url, anonKey: config.config.anonKey }) : null),
    [config]
  );

  const storageRef = useRef<Storage | null>(null);
  const deviceIdRef = useRef<string>('');
  if (storageRef.current === null) storageRef.current = safeStorage();
  if (!deviceIdRef.current) {
    const storage = storageRef.current;
    deviceIdRef.current = storage
      ? getOrCreateDeviceId(storage)
      : getOrCreateDeviceId({ getItem: () => null, setItem: () => {}, removeItem: () => {} });
  }

  const [stored, setStored] = useState<StoredCloudState>(() => {
    const storage = storageRef.current;
    return storage ? readCloudState(storage) : EMPTY_STATE;
  });
  const [busy, setBusy] = useState(false);
  const [conflicts, setConflicts] = useState<SyncConflict[]>([]);
  const [counts, setCounts] = useState<{ pulled: number; pushed: number } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [emailVerificationRequired, setEmailVerificationRequired] = useState(false);
  const [online, setOnline] = useState(() =>
    typeof navigator === 'undefined' ? true : navigator.onLine !== false
  );

  const profilesRef = useRef(options.profiles);
  const activeProfileIdRef = useRef(options.activeProfileId);
  const onDocumentRef = useRef(options.onDocument);
  profilesRef.current = options.profiles;
  activeProfileIdRef.current = options.activeProfileId;
  onDocumentRef.current = options.onDocument;

  // Tur, güncel durumu kapanıştan değil bu referanstan okur; böylece
  // `syncNow` kimliği her durum değişikliğinde değişmez ve efekt döngüsü olmaz.
  const storedRef = useRef(stored);
  const inFlightRef = useRef(false);

  // Tur sonucu bu referanslardan güncel durumu okur: yeniden deneme kararı eski
  // bir kapanıştaki bağlantı/çakışma bilgisine göre verilmez.
  const onlineRef = useRef(online);
  const conflictsRef = useRef(conflicts.length);
  onlineRef.current = online;
  conflictsRef.current = conflicts.length;

  // Otomatik yeniden deneme zamanlayıcısının sahibi bu denetleyicidir. Eski
  // `pendingSince` tabanlı effect, ikinci hatada aynı değeri gördüğü için
  // denemeyi yeniden kurmuyordu; burada her tur sonucu açıkça bildirilir.
  const syncNowRef = useRef<() => void>(() => {});
  const retrierRef = useRef<SyncRetrier | null>(null);
  if (retrierRef.current === null) {
    retrierRef.current = createSyncRetrier({
      run: () => syncNowRef.current(),
      getUserId: () => storedRef.current.session?.userId ?? null,
    });
  }

  const persist = useCallback((next: StoredCloudState) => {
    storedRef.current = next;
    setStored(next);
    const storage = storageRef.current;
    if (storage) writeCloudState(storage, next);
  }, []);

  const session = stored.session;

  /** Başarılı turda yerel verinin izini kaydeder; otomatik tur tekrarını önler. */
  const lastSyncedFingerprintRef = useRef<string | null>(null);
  const lastStartedUserIdRef = useRef<string | null>(null);
  const autoSyncRunRef = useRef<() => void>(() => {});
  const autoSyncRef = useRef<AutoSyncDebouncer | null>(null);

  const syncNow = useCallback(async () => {
    const current = storedRef.current.session;
    if (!gateway || !current) return;
    if (inFlightRef.current) return;
    // Her tur (manuel veya otomatik) bekleyen geri çekilme beklemesini iptal
    // eder: kullanıcı "Şimdi eşitle" dediğinde eski bekleme engel olmaz.
    retrierRef.current?.manual();
    inFlightRef.current = true;
    const baseAtStart = storedRef.current.base;
    const profilesAtStart = profilesRef.current;
    const activeProfileAtStart = activeProfileIdRef.current;
    setBusy(true);
    setError(null);
    try {
      const result = await runCloudRound({
        gateway,
        session: current,
        profiles: profilesAtStart,
        activeProfileId: activeProfileAtStart,
        deviceId: deviceIdRef.current,
        base: baseAtStart,
      });
      setConflicts(result.conflicts);
      setCounts({ pulled: result.pulled, pushed: result.pushed });
      if (result.applied) {
        onDocumentRef.current(
          buildDocument(result.profiles, result.activeProfileId, new Date().toISOString())
        );
      }
      const nowIso = new Date().toISOString();
      const previous = storedRef.current;
      persist({
        session: result.session,
        base: result.base,
        lastSyncAt: result.ok ? nowIso : previous.lastSyncAt,
        pendingSince: result.ok ? null : (previous.pendingSince ?? nowIso),
      });
      if (result.ok) {
        lastSyncedFingerprintRef.current = fingerprintLocalData(
          result.applied ? result.profiles : profilesAtStart,
          result.applied ? result.activeProfileId : activeProfileAtStart
        );
      } else {
        setError(result.error ?? 'Eşitleme tamamlanamadı.');
      }
      retrierRef.current?.settle({
        ok: result.ok,
        retryable: result.retryable,
        gate: {
          configured: Boolean(gateway),
          signedIn: true,
          online: onlineRef.current,
          busy: false,
          conflicts: result.conflicts.length,
        },
      });
    } catch (cause) {
      setError(errorText(cause));
      const previous = storedRef.current;
      persist({ ...previous, pendingSince: previous.pendingSince ?? new Date().toISOString() });
      retrierRef.current?.settle({
        ok: false,
        retryable: true,
        gate: {
          configured: Boolean(gateway),
          signedIn: true,
          online: onlineRef.current,
          busy: false,
          conflicts: conflictsRef.current,
        },
      });
    } finally {
      inFlightRef.current = false;
      setBusy(false);
    }
  }, [gateway, persist]);

  // Debounce zamanlayıcısı kanca ömrü boyunca tek kez kurulur; çalıştırdığı
  // eylem her zaman güncel `syncNow`u çağırır.
  autoSyncRunRef.current = () => void syncNow();
  syncNowRef.current = () => void syncNow();
  if (autoSyncRef.current === null) {
    autoSyncRef.current = createAutoSyncDebouncer({ run: () => autoSyncRunRef.current() });
  }

  // Oturum belirdiğinde ilk turu başlat. Oturum yokken bayrak tüketilmez:
  // kullanıcı sonradan giriş yaparsa senkronizasyon kesin olarak başlar.
  useEffect(() => {
    const decision = decideSessionStart({
      configured: Boolean(gateway),
      sessionUserId: stored.session?.userId ?? null,
      lastStartedUserId: lastStartedUserIdRef.current,
    });
    lastStartedUserIdRef.current = decision.nextUserId;
    if (!stored.session) {
      lastSyncedFingerprintRef.current = null;
      retrierRef.current?.reset();
    }
    if (decision.start) {
      // Yeni oturum/hesap: önceki hesabın deneme sayacı devralınmaz.
      retrierRef.current?.reset();
      void syncNow();
    }
  }, [gateway, stored.session, syncNow]);

  // Yerel veri değişikliğini izle: son eşitlenen veriden farklıysa debounce
  // edilmiş tek tur başlat. Aynı içerik (yeni dizi kimliği) tur açmaz.
  const localFingerprint = useMemo(
    () => fingerprintLocalData(options.profiles, options.activeProfileId),
    [options.profiles, options.activeProfileId]
  );

  useEffect(() => {
    if (lastSyncedFingerprintRef.current === null) {
      // İlk yüklemede referans alınır; ilk turu oturum açma yolu başlatır.
      lastSyncedFingerprintRef.current = localFingerprint;
      return;
    }
    const autoSync = autoSyncRef.current;
    if (!autoSync) return;
    if (
      !shouldAutoSync({
        configured: config.ok,
        signedIn: Boolean(session),
        online,
        busy,
        pending: Boolean(stored.pendingSince),
        conflicts: conflicts.length,
        lastSyncedFingerprint: lastSyncedFingerprintRef.current,
        currentFingerprint: localFingerprint,
      })
    ) {
      autoSync.cancel();
      return;
    }
    autoSync.schedule();
    return () => autoSync.cancel();
  }, [
    localFingerprint,
    config.ok,
    session,
    online,
    busy,
    stored.pendingSince,
    conflicts.length,
  ]);

  // Çevrimdışı → çevrimiçi geçişinde bekleyen turu tekrar dene.
  useEffect(() => {
    if (typeof window === 'undefined') return;
    const goOnline = () => setOnline(true);
    const goOffline = () => setOnline(false);
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);
    return () => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
    };
  }, []);

  // Yeniden deneme zamanlayıcısı yalnızca çevrimiçiyken çalışır: çevrimdışına
  // geçişte durur, bağlantı geri geldiğinde kalan sayaçla kontrollü biçimde sürer.
  const wasOnlineRef = useRef(online);
  useEffect(() => {
    const retrier = retrierRef.current;
    const wasOnline = wasOnlineRef.current;
    wasOnlineRef.current = online;
    if (!retrier) return;
    if (!online) {
      retrier.pause();
      return;
    }
    if (wasOnline) return;
    retrier.resume({
      configured: config.ok,
      signedIn: Boolean(session),
      online: true,
      busy: false,
      conflicts: conflictsRef.current,
    });
  }, [online, config.ok, session]);

  const signIn = useCallback(
    async (email: string, password: string) => {
      if (!gateway) {
        setError('Bulut yapılandırılmadı.');
        return;
      }
      setBusy(true);
      setError(null);
      setNotice(null);
      try {
        const result = await gateway.signInWithPassword(email.trim(), password);
        persist({ session: result.session, base: {}, lastSyncAt: null, pendingSince: null });
        setEmailVerificationRequired(result.emailVerificationRequired);
        setNotice('Giriş yapıldı. Yerel veriler bulutla eşitleniyor.');
      } catch (cause) {
        setError(errorText(cause));
      } finally {
        setBusy(false);
      }
    },
    [gateway, persist]
  );

  const signUp = useCallback(
    async (email: string, password: string) => {
      if (!gateway) {
        setError('Bulut yapılandırılmadı.');
        return;
      }
      setBusy(true);
      setError(null);
      setNotice(null);
      try {
        const result = await gateway.signUpWithPassword(email.trim(), password);
        setEmailVerificationRequired(result.emailVerificationRequired);
        if (result.session) {
          persist({ session: result.session, base: {}, lastSyncAt: null, pendingSince: null });
          setNotice('Hesap oluşturuldu. Yerel verileriniz korunarak buluta aktarılacak.');
        } else {
          setNotice('Hesap oluşturuldu. Devam etmek için e-postanızdaki doğrulama bağlantısına tıklayın.');
        }
      } catch (cause) {
        setError(errorText(cause));
      } finally {
        setBusy(false);
      }
    },
    [gateway, persist]
  );

  const signOut = useCallback(async () => {
    if (gateway && storedRef.current.session) {
      try {
        await gateway.signOut(storedRef.current.session.accessToken);
      } catch {
        /* sunucuya ulaşılamasa da yerel oturum kapatılır */
      }
    }
    const storage = storageRef.current;
    if (storage) clearCloudState(storage);
    persist(EMPTY_STATE);
    lastStartedUserIdRef.current = null;
    lastSyncedFingerprintRef.current = null;
    autoSyncRef.current?.cancel();
    retrierRef.current?.reset();
    setConflicts([]);
    setCounts(null);
    setEmailVerificationRequired(false);
    setNotice('Çıkış yapıldı. Yerel verileriniz cihazda kalmaya devam eder.');
  }, [gateway, persist]);

  const requestPasswordReset = useCallback(
    async (email: string) => {
      if (!gateway) {
        setError('Bulut yapılandırılmadı.');
        return;
      }
      setBusy(true);
      setError(null);
      try {
        await gateway.requestPasswordReset(email.trim());
        setNotice('Şifre sıfırlama bağlantısı e-posta adresinize gönderildi.');
      } catch (cause) {
        setError(errorText(cause));
      } finally {
        setBusy(false);
      }
    },
    [gateway]
  );

  const deleteAccount = useCallback(async () => {
    const current = storedRef.current.session;
    if (!gateway || !current) return;
    setBusy(true);
    setError(null);
    try {
      await gateway.deleteAccount(current);
      const storage = storageRef.current;
      if (storage) clearCloudState(storage);
      persist(EMPTY_STATE);
      lastStartedUserIdRef.current = null;
      lastSyncedFingerprintRef.current = null;
      autoSyncRef.current?.cancel();
      retrierRef.current?.reset();
      setConflicts([]);
      setNotice('Bulut hesabınız ve bulut verileriniz silindi. Yerel veriler cihazda duruyor.');
    } catch (cause) {
      setError(errorText(cause));
    } finally {
      setBusy(false);
    }
  }, [gateway, persist]);

  const resolve = useCallback(
    async (conflictId: string, choice: 'keep-local' | 'use-remote') => {
      const conflict = conflicts.find((entry) => entry.id === conflictId);
      const current = storedRef.current;
      if (!conflict || !gateway || !current.session) return;
      setBusy(true);
      setError(null);
      try {
        const resolution = applyConflictChoice({
          profiles: profilesRef.current,
          activeProfileId: activeProfileIdRef.current,
          conflict,
          choice,
          deviceId: deviceIdRef.current,
        });
        const nextBase = { ...current.base };
        if (resolution.push) {
          const result = await gateway.pushRecords(
            current.session,
            [resolution.push],
            { [resolution.push.id]: conflict.remote.revision }
          );
          if (result && result.conflicts && result.conflicts.length > 0) {
            const updated = result.conflicts[0];
            setConflicts((entries) =>
              entries.map((entry) =>
                entry.id === conflictId ? { ...entry, reason: updated.reason, remote: updated.remote } : entry
              )
            );
            setError('Sunucu kaydı bu sırada değişti; çakışma güncellendi.');
            return;
          }
          nextBase[resolution.push.id] = resolution.push;
        }
        if (resolution.pull) {
          nextBase[resolution.pull.id] = resolution.pull;
          onDocumentRef.current(
            buildDocument(resolution.profiles, resolution.activeProfileId, new Date().toISOString())
          );
        }
        persist({ ...current, base: nextBase, pendingSince: null });
        retrierRef.current?.reset();
        if (resolution.pull) {
          lastSyncedFingerprintRef.current = fingerprintLocalData(
            resolution.profiles,
            resolution.activeProfileId
          );
        } else {
          // Yerel sürüm korundu: yerel veri değişmedi, yalnızca sunucuya yazıldı.
          lastSyncedFingerprintRef.current = fingerprintLocalData(
            profilesRef.current,
            activeProfileIdRef.current
          );
        }
        setConflicts((entries) => entries.filter((entry) => entry.id !== conflictId));
        setNotice(
          choice === 'keep-local'
            ? 'Bu cihazdaki sürüm korundu ve buluta gönderildi.'
            : 'Sunucudaki sürüm uygulandı.'
        );
      } catch (cause) {
        setError(errorText(cause));
      } finally {
        setBusy(false);
      }
    },
    [conflicts, gateway, persist]
  );

  const status = useMemo(
    () =>
      deriveCloudStatus({
        configured: config.ok,
        signedIn: Boolean(session),
        busy,
        online,
        pending: Boolean(stored.pendingSince) || conflicts.length > 0,
        conflicts: conflicts.length,
        lastSyncAt: stored.lastSyncAt,
        error,
      }),
    [config.ok, session, busy, online, stored.pendingSince, stored.lastSyncAt, conflicts.length, error]
  );

  return {
    configured: config.ok,
    configurationHint: config.ok ? '' : config.hint,
    session,
    busy,
    status,
    conflicts,
    counts,
    lastSyncAt: stored.lastSyncAt,
    pending: Boolean(stored.pendingSince),
    online,
    error,
    notice,
    emailVerificationRequired,
    signUp,
    signIn,
    signOut,
    requestPasswordReset,
    deleteAccount,
    syncNow,
    resolve,
    dismissNotice: () => setNotice(null),
  };
}
