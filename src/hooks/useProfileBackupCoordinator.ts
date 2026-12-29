import { useCallback } from 'react';
import type { Dispatch, MutableRefObject, SetStateAction } from 'react';
import {
  CURRENT_SCHEMA_VERSION,
  ENGINE_VERSION,
  normalizeDeletedKeys,
  parseBackupText,
  type FavoriteActorInfo,
  type ParsedBackupDocument,
  type Preferences,
  type Profile,
  type SavedItem,
} from '../core/cinetrack-core.ts';
import { reconcileUserDataDocumentsLossless } from '../core/user-data-merge.ts';
import {
  enrichSavedItemsFromCinemaKunye,
  extractCinemaKunyeFromItems,
  mergeCinemaKunyeDocumentsLossless,
} from '../core/cinema-kunye.ts';
import { buildBackupFileName, buildLocalBackupDocument } from '../app/profile-backup.ts';
import type { BackupImportMode } from '../app/profile-backup.ts';
import { favActorsStorageKey } from '../app/profile-storage.ts';
import { importNativeBackupDocument, inspectNativeBackupDocument, isNativeAndroid } from '../services/native-android.ts';
import { stage3Persistence } from '../services/stage3-persistence.ts';
import { loadRoomProfileHydration, readRoomProfileView } from '../app/persistence/android-room-flow.ts';

export interface UseProfileBackupCoordinatorOptions {
  activeProfileId: string;
  profileName: string;
  savedItems: SavedItem[];
  preferences: Preferences;
  favoriteActors: FavoriteActorInfo[];
  favoriteActorsRef: MutableRefObject<FavoriteActorInfo[] | null>;
  genresMap: Record<number, string>;
  cinemaKunye: any;
  isDemo: boolean;
  pendingBackup: ParsedBackupDocument | null;
  setPendingBackup: Dispatch<SetStateAction<ParsedBackupDocument | null>>;
  setSavedItems: Dispatch<SetStateAction<SavedItem[]>>;
  savedItemsRef: MutableRefObject<SavedItem[] | null>;
  lastForYouQueryKeyRef: MutableRefObject<string | null>;
  setForYouItems: Dispatch<SetStateAction<any[]>>;
  setPreferences: Dispatch<SetStateAction<Preferences>>;
  setFavoriteActors: Dispatch<SetStateAction<FavoriteActorInfo[]>>;
  setProfiles: Dispatch<SetStateAction<Profile[]>>;
  setProfileOpen: Dispatch<SetStateAction<boolean>>;
  confirmNextBulkSyncRef: MutableRefObject<boolean | null>;
  mergeIncomingCinemaKunye: (document: any) => any;
  replaceCinemaKunye: (document: any) => any;
  handleSaveProfileName: (name: string) => void;
  showToast: (message: string) => void;
  // Aşama 1 — tam belge (çoklu profil + tombstone) içe aktarma desteği.
  profiles: Profile[];
  deletedKeys: Record<string, string>;
  setActiveProfileId: (id: string) => void;
  setDeletedKeys: (keys: Record<string, string>) => void;
  setProfileName: (name: string) => void;
  persistProfiles?: (profiles: Profile[]) => Promise<unknown> | void;
  revision?: number;
}

/**
 * Aşama 1 (B-05, B-06, B-07) — yedek içe aktarma artık **tam belge** üzerinden
 * yürür:
 * - v4 ve v3 tam belgelerindeki bütün profiller, tombstone'lar ve aktif profil
 *   korunur; `merge` modunda mevcut veriyle kayıpsız birleştirilir.
 * - Tek profil yedekleri (v1–v3) geriye dönük uyumlu kalır: `overwrite`
 *   yalnızca aktif profili değiştirir, diğer profillere dokunmaz.
 */
function stableBackupValue(value: unknown): string {
  return JSON.stringify(value, (_key, item) => item && typeof item === 'object' && !Array.isArray(item)
    ? Object.fromEntries(Object.keys(item).sort().map((key) => [key, item[key]])) : item);
}

/** Kalıcılık sonucu açıkça başarısızsa hata üretir; başarısız import başarı sayılmaz. */
export function backupPersistenceFailure(result: unknown): string | null {
  if (!result || typeof result !== 'object') return null;
  const candidate = result as { ok?: unknown; failures?: unknown };
  if (candidate.ok !== false) return null;
  const failures = Array.isArray(candidate.failures)
    ? candidate.failures.map((failure) => String(failure)).filter(Boolean).join(', ')
    : '';
  return failures || 'Yedek kalıcılığı doğrulanamadı.';
}

function verifyRoomBackup(expected: Profile[], activeId: string, actual: Awaited<ReturnType<typeof loadRoomProfileHydration>>) {
  if (actual.status !== 'loaded' || actual.activeProfileId !== activeId || actual.profiles.length !== expected.length) throw new Error('Room readback profil kümesi doğrulanamadı.');
  for (const profile of expected) {
    const stored = actual.profiles.find((item) => item.id === profile.id);
    if (!stored || stored.name !== profile.name || stored.createdAt !== profile.createdAt ||
      stableBackupValue(stored.preferences) !== stableBackupValue(profile.preferences) ||
      stableBackupValue(stored.items) !== stableBackupValue(profile.items) ||
      stableBackupValue(stored.favoriteActors || []) !== stableBackupValue(profile.favoriteActors || []) ||
      stableBackupValue(normalizeDeletedKeys(stored.deleted_keys)) !== stableBackupValue(normalizeDeletedKeys(profile.deleted_keys))) throw new Error('Room profil readback eşleşmedi: ' + profile.id);
  }
}

export function useProfileBackupCoordinator(options: UseProfileBackupCoordinatorOptions) {
  const {
    activeProfileId, profileName, savedItems, preferences, favoriteActorsRef,
    genresMap, cinemaKunye, isDemo, pendingBackup, setPendingBackup, setSavedItems,
    savedItemsRef, lastForYouQueryKeyRef, setForYouItems, setPreferences, setFavoriteActors,
    setProfiles, setProfileOpen, confirmNextBulkSyncRef,
    replaceCinemaKunye, showToast, profiles, deletedKeys, setActiveProfileId, setDeletedKeys,
    setProfileName, persistProfiles, revision,
  } = options;

  const handleExportBackup = useCallback(() => {
    const nowIso = new Date().toISOString();
    const exportedKunye = mergeCinemaKunyeDocumentsLossless(
      cinemaKunye,
      extractCinemaKunyeFromItems(savedItems, genresMap)
    );
    const enrichedExportItems = enrichSavedItemsFromCinemaKunye(savedItems, exportedKunye);
    const backup = buildLocalBackupDocument({
      profileId: activeProfileId,
      profileName: profileName,
      items: enrichedExportItems,
      cinemaKunye: exportedKunye,
      preferences: preferences,
      favoriteActors: favoriteActorsRef.current || [],
      isDemo: isDemo,
      nowIso,
      profiles,
      deletedKeys,
      ...(typeof revision === 'number' ? { revision } : {}),
    });
    const blob = new Blob([JSON.stringify(backup, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = buildBackupFileName(nowIso);
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }, [
    cinemaKunye,
    savedItems,
    genresMap,
    activeProfileId,
    profileName,
    preferences,
    favoriteActorsRef,
    isDemo,
    profiles,
    deletedKeys,
    revision,
  ]);

  const handleImportBackupFile = useCallback(async (file: File) => {
    try {
      const text = await file.text();
      setPendingBackup(parseBackupText(text));
    } catch (error) {
      showToast(error instanceof Error ? error.message : 'Yedek dosyası okunamadı.');
    }
  }, [setPendingBackup, showToast]);

  const applyBackupDocument = useCallback(async (document: ParsedBackupDocument, mode: BackupImportMode) => {
    const nowIso = new Date().toISOString();
    const backupProfiles: Profile[] = document.profiles.map((profile) => ({
      id: profile.id,
      name: profile.name,
      createdAt: profile.createdAt || nowIso,
      preferences: profile.preferences,
      items: profile.items,
      favoriteActors: profile.favoriteActors,
      ...(profile.deleted_keys && Object.keys(profile.deleted_keys).length > 0
        ? { deleted_keys: profile.deleted_keys }
        : {}),
      isDemo: profile.isDemo,
    }));

    const backupDoc = {
      version: 3 as const,
      schemaVersion: CURRENT_SCHEMA_VERSION,
      engineVersion: ENGINE_VERSION,
      activeProfileId: document.activeProfileId,
      profiles: backupProfiles,
      revision: document.revision ?? 0,
      updatedAt: nowIso,
    };

    let nextProfiles: Profile[];
    let nextActiveId: string;

    if (!document.containsFullDocument && mode === 'overwrite') {
      // Tek profil yedeği: yalnızca aktif profil değişir, diğer profiller korunur.
      const incoming = backupProfiles[0];
      const currentActive = profiles.find((profile) => profile.id === activeProfileId);
      const targetProfile: Profile = {
        ...(currentActive || {
          id: activeProfileId,
          name: 'Profilim',
          createdAt: nowIso,
          preferences: incoming.preferences,
          items: [],
        }),
        ...incoming,
        id: activeProfileId,
        name: incoming.name || currentActive?.name || 'Profilim',
      };
      nextProfiles = [
        ...profiles.filter((profile) => profile.id !== activeProfileId),
        targetProfile,
      ];
      nextActiveId = activeProfileId;
    } else if (mode === 'overwrite') {
      nextProfiles = backupProfiles;
      nextActiveId = document.activeProfileId;
    } else {
      const currentDoc = {
        version: 3 as const,
        schemaVersion: CURRENT_SCHEMA_VERSION,
        engineVersion: ENGINE_VERSION,
        activeProfileId,
        profiles,
        revision: revision ?? 0,
        updatedAt: nowIso,
      };
      const { mergedDoc } = reconcileUserDataDocumentsLossless(backupDoc, currentDoc, {
        authoritativeScalarSide: 'local',
      });
      nextProfiles = mergedDoc.profiles;
      nextActiveId = mergedDoc.activeProfileId;
    }

    const active =
      nextProfiles.find((profile) => profile.id === nextActiveId) ?? nextProfiles[0];
    if (!active) {
      showToast('Yedekte içe aktarılabilecek profil bulunamadı.');
      return;
    }

    const effectiveKunye = mode === 'merge'
      ? mergeCinemaKunyeDocumentsLossless(cinemaKunye, document.cinemaKunye)
      : document.cinemaKunye;
    const importedItems = enrichSavedItemsFromCinemaKunye(active.items, effectiveKunye);

    const nextProfilesWithKunye = nextProfiles.map((profile) => ({
      ...profile, items: enrichSavedItemsFromCinemaKunye(profile.items, effectiveKunye),
    }));
    const nextActive = nextProfilesWithKunye.find((profile) => profile.id === nextActiveId)!;
    try {
      if (isNativeAndroid()) {
        if (nextProfilesWithKunye.some((p) => !/^(PROFILE-[A-Z0-9_-]{1,60}|PROFIL-[A-Z0-9_-]{1,60}|P[0-9]{1,10})$/.test(p.id))) throw new Error('Profil kimliği native yedek biçimiyle uyumlu değil.');
        const content = JSON.stringify({ version: 4, schemaVersion: CURRENT_SCHEMA_VERSION, engineVersion: ENGINE_VERSION, activeProfileId: nextActiveId, profiles: nextProfilesWithKunye, cinemaKunye: effectiveKunye, revision: document.revision ?? 0, updatedAt: nowIso, exportedAt: nowIso });
        const input = { content, fileName: 'cinethos-import.json', mode: 'REPLACE_ALL' as const };
        const preview = await inspectNativeBackupDocument(input);
        if (preview.profileCount !== nextProfilesWithKunye.length || preview.activeProfileId !== nextActiveId) throw new Error('Native yedek önizlemesi uyuşmadı.');
        const result = await importNativeBackupDocument({ ...input, confirmed: true });
        if (result.profileCount !== nextProfilesWithKunye.length || result.activeProfileId !== nextActiveId) throw new Error('Room import sonucu uyuşmadı.');
        // Doğrulama yalnızca Room'un gerçek içeriğini okur; eski WebView
        // kaynağı burada kurtarma planı tetiklememeli.
        const view = await loadRoomProfileHydration(
          stage3Persistence.read,
          (id) => readRoomProfileView(stage3Persistence.read, id),
          null,
        );
        verifyRoomBackup(nextProfilesWithKunye, nextActiveId, view);
      } else {
        const persistResult = await persistProfiles?.(nextProfilesWithKunye);
        const persistFailure = backupPersistenceFailure(persistResult);
        if (persistFailure) throw new Error(persistFailure);
      }
    } catch (error) {
      showToast('Yedek içe aktarılamadı: ' + (error instanceof Error ? error.message : 'Room kalıcılık hatası.') + ' Mevcut profil ekranı korundu.');
      return;
    }
    if (mode === 'overwrite') confirmNextBulkSyncRef.current = true;
    replaceCinemaKunye(effectiveKunye);
    savedItemsRef.current = nextActive.items;
    setSavedItems(nextActive.items);
    lastForYouQueryKeyRef.current = '';
    setForYouItems([]);
    setProfiles(nextProfilesWithKunye);
    setActiveProfileId(nextActive.id);
    setProfileName(nextActive.name || 'Profilim');
    setPreferences(nextActive.preferences);
    setDeletedKeys(normalizeDeletedKeys(nextActive.deleted_keys));
    setFavoriteActors(nextActive.favoriteActors || []);
    // Android: favori oyuncular Room'a yazılır; tarayıcı deposuna düşülmez.
    if (!isNativeAndroid()) {
      try {
        localStorage.setItem(
          favActorsStorageKey(nextActive.id),
          JSON.stringify(nextActive.favoriteActors || [])
        );
      } catch {}
    }

    setPendingBackup(null);
    setProfileOpen(false);
    showToast(
      `Yedek başarıyla içe aktarıldı (${nextProfilesWithKunye.length} profil, ${importedItems.length} içerik)!`
    );
  }, [
    confirmNextBulkSyncRef,
    cinemaKunye,
    replaceCinemaKunye,
    activeProfileId,
    profiles,
    revision,
    savedItemsRef,
    setSavedItems,
    lastForYouQueryKeyRef,
    setForYouItems,
    setProfiles,
    persistProfiles,
    setActiveProfileId,
    setProfileName,
    setPreferences,
    setDeletedKeys,
    setFavoriteActors,
    setPendingBackup,
    setProfileOpen,
    showToast,
  ]);

  const handleConfirmImport = useCallback(
    (mode: BackupImportMode) => {
      if (!pendingBackup) return;
      void applyBackupDocument(pendingBackup, mode);
    },
    [pendingBackup, applyBackupDocument]
  );

  /**
   * Aşama 7 — Birleşik yedek penceresinden doğrudan uygulama: kullanıcı
   * dosyayı seçip önizlemeyi onayladığında mod değiştirme penceresi tekrar
   * açılmaz, seçilen mod ile doğrudan uygulanır.
   */
  const handleImportBackupFileWithMode = useCallback(async (file: File, mode: BackupImportMode) => {
    try {
      const text = await file.text();
      await applyBackupDocument(parseBackupText(text), mode);
    } catch (error) {
      showToast(error instanceof Error ? error.message : 'Yedek dosyası okunamadı.');
    }
  }, [applyBackupDocument, showToast]);

  return {
    handleExportBackup,
    handleImportBackupFile,
    handleConfirmImport,
    handleImportBackupFileWithMode,
  };
}

