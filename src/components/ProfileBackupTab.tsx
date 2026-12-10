import React, { useRef, useState } from 'react';
import type { Preferences, Profile, SavedItem } from '../core/cinetrack-core.ts';
import { parseBackupText } from '../core/cinetrack-core.ts';
import type { CinemaKunyeDocument } from '../core/cinema-kunye.ts';
import {
  exportItemsToCsv,
  importItemsFromCsv,
  type CsvImportResult,
  type CsvProfileBlock,
} from '../core/exporters.ts';
import type { BackupFormatId } from '../core/backup-file.ts';
import { summarizeBackupApply, type BackupApplyMode, type BackupApplyPreview } from '../app/backup-preview.ts';
import {
  createProfileBackupExport,
  downloadVerifiedBackupBinary,
  previewExcelBackupImport,
  type ProfileBackupExportReportClient,
  type ServerBackupMetadata,
} from '../services/api.ts';
import { recordManualBackupSuccess } from '../services/auto-backup-service.ts';
import { brandProfileFileName } from '../shared/brand.ts';
import { BackupRestorePanel } from './BackupRestorePanel.tsx';
import {
  captureLegacyBrowserSnapshot,
  createLegacyBrowserSnapshotExport,
  summarizeLegacyBrowserSnapshot,
} from '../services/legacy-browser-snapshot.ts';
import {
  exportNativeDocument,
  importNativeBackupDocument,
  inspectNativeBackupDocument,
  isNativeAndroid,
  saveNativeTextFile,
  type NativeBackupPreview,
} from '../services/native-android.ts';
import { buildLegacyBrowserMigrationDocument } from '../services/legacy-browser-migration.ts';
import { buildLegacyBrowserPreservationArchive } from '../services/legacy-browser-preservation.ts';
import { compareLegacySnapshotToRoomDocument, inspectLegacyBrowserSnapshot, validateLegacyMigrationTarget, type CategoryComparison, type LegacyBrowserInventory, type LegacyRoomComparison } from '../services/legacy-browser-comparison.ts';
import type { LegacyBrowserSnapshot } from '../services/legacy-browser-snapshot.ts';

function stableRoomSnapshotFingerprint(json: string): string {
  const parsed = JSON.parse(json) as Record<string, unknown>;
  delete parsed.exportedAt;
  const canonicalize = (value: unknown): unknown => {
    if (Array.isArray(value)) return value.map(canonicalize);
    if (value && typeof value === 'object') {
      return Object.fromEntries(
        Object.entries(value as Record<string, unknown>)
          .sort(([left], [right]) => left.localeCompare(right))
          .map(([key, nested]) => [key, canonicalize(nested)])
      );
    }
    return value;
  };
  return JSON.stringify(canonicalize(parsed));
}

function summarizeComparisonCategory(category: CategoryComparison): string {
  const examples = [...new Set([
    ...category.missingInRoom,
    ...category.extraInRoom,
    ...category.payloadConflicts,
  ])].slice(0, 8);
  return `${category.sourceCount} kaynak / ${category.roomCount} Room · ${category.missingInRoom.length} eksik · ${category.extraInRoom.length} fazla · ${category.payloadConflicts.length} içerik uyuşmazlığı${examples.length ? ` · örnek anahtarlar: ${examples.join(', ')}` : ''}`;
}

interface ProfileBackupTabProps {
  activeProfileId: string;
  effectiveActiveProfile: Profile;
  savedItems: SavedItem[];
  preferences: Preferences;
  dislikedItems?: Array<Record<string, unknown>>;
  genresMap: Record<number, string>;
  cinemaKunye?: CinemaKunyeDocument | null;
  serverBackups: ServerBackupMetadata[];
  loadingBackups: boolean;
  backupMessage: string;
  onExportBackup: () => void;
  /** Birleşik pencereden JSON içe aktarma (mod doğrudan uygulanır). */
  onImportBackupFileWithMode: (file: File, mode: BackupApplyMode) => Promise<void>;
  onImportCsvItems?: (
    items: SavedItem[],
    cinemaKunye?: CinemaKunyeDocument,
    profileBlock?: CsvProfileBlock | null
  ) => void;
  onCreateInstantBackup: () => Promise<void>;
  onLoadServerBackups: () => Promise<void>;
  onRestoreSnapshot: (id: string) => Promise<void>;
  onCreateSqliteArchive?: () => Promise<void>;
  onRestoreSqliteArchive?: (file: File) => Promise<void>;
}

/**
 * Aşama 7 — JSON / Excel / CSV işlemleri tek "Yedekleme ve Geri Yükleme"
 * penceresinde birleştirildi. Bu bileşen biçime özgü iş mantığını (dosya
 * üretme, ayrıştırma, önizleme) yürütür; arayüz `BackupRestorePanel`'dedir.
 */
export const ProfileBackupTab: React.FC<ProfileBackupTabProps> = ({
  activeProfileId,
  effectiveActiveProfile,
  savedItems,
  dislikedItems,
  genresMap,
  cinemaKunye,
  serverBackups,
  loadingBackups,
  backupMessage,
  onExportBackup,
  onImportBackupFileWithMode,
  onImportCsvItems,
  onCreateInstantBackup,
  onLoadServerBackups,
  onRestoreSnapshot,
  onCreateSqliteArchive,
  onRestoreSqliteArchive,
}) => {
  const [sqliteStatus, setSqliteStatus] = useState('');
  const [sqliteBusy, setSqliteBusy] = useState<'export' | 'restore' | null>(null);
  const sqliteInputRef = useRef<HTMLInputElement>(null);
  const [excelExportReport, setExcelExportReport] = useState<ProfileBackupExportReportClient | null>(null);
  const [legacySnapshotBusy, setLegacySnapshotBusy] = useState(false);
  const [legacySnapshotStatus, setLegacySnapshotStatus] = useState('');
  const [roomSnapshotBusy, setRoomSnapshotBusy] = useState(false);
  const [roomSnapshotStatus, setRoomSnapshotStatus] = useState('');
  const [legacyMigrationBusy, setLegacyMigrationBusy] = useState<'preview' | 'import' | null>(null);
  const [legacyMigrationStatus, setLegacyMigrationStatus] = useState('');
  const [legacyMigrationPreview, setLegacyMigrationPreview] = useState<NativeBackupPreview | null>(null);
  const [legacyMigrationDocument, setLegacyMigrationDocument] = useState<string | null>(null);
  const [legacyMigrationSnapshot, setLegacyMigrationSnapshot] = useState<LegacyBrowserSnapshot | null>(null);
  const [legacyMigrationDislikedCount, setLegacyMigrationDislikedCount] = useState(0);
  const [legacyMigrationRoomFingerprint, setLegacyMigrationRoomFingerprint] = useState<string | null>(null);
  const [legacyMigrationInventory, setLegacyMigrationInventory] = useState<LegacyBrowserInventory | null>(null);
  const [legacyMigrationBaselineComparison, setLegacyMigrationBaselineComparison] = useState<LegacyRoomComparison | null>(null);
  const [legacyMigrationSourceCounts, setLegacyMigrationSourceCounts] = useState<{ watchlist: number; completed: number; watching: number; items: number; favorites: number; tombstones: number; cinemaKunye: number } | null>(null);

  const pendingCsvRef = useRef<CsvImportResult | null>(null);
  const pendingExcelItemsRef = useRef<SavedItem[] | null>(null);

  const handleLegacySnapshotDownload = async () => {
    setLegacySnapshotBusy(true);
    setLegacySnapshotStatus('Tarayıcı verileri salt okunur olarak taranıyor…');
    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      const exported = createLegacyBrowserSnapshotExport(snapshot);
      if (isNativeAndroid()) {
        const json = await exported.blob.text();
        const saved = await saveNativeTextFile({
          fileName: exported.fileName,
          mimeType: 'application/json',
          content: json,
        });
        const summary = summarizeLegacyBrowserSnapshot(snapshot);
        setLegacySnapshotStatus(
          `Snapshot cihaza kaydedildi: ${saved.fileName} (${saved.byteLength.toLocaleString('tr-TR')} bayt). ${summary.localStorageEntryCount} LocalStorage kaydı, ${summary.indexedDbDatabaseCount} IndexedDB veritabanı, ${summary.indexedDbStoreCount} tablo ve ${summary.indexedDbEntryCount} IndexedDB kaydı. İndirmeler/Cinethos klasörünü kontrol edin. Kaynak veriler değiştirilmedi.`
        );
      } else {
        const url = URL.createObjectURL(exported.blob);
        try {
          const link = document.createElement('a');
          link.href = url;
          link.download = exported.fileName;
          link.style.display = 'none';
          document.body.appendChild(link);
          link.click();
          link.remove();
        } finally {
          window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
        }
        const summary = summarizeLegacyBrowserSnapshot(snapshot);
        setLegacySnapshotStatus(
          `Snapshot indirme işlemi başlatıldı: ${summary.localStorageEntryCount} LocalStorage kaydı, ${summary.indexedDbDatabaseCount} IndexedDB veritabanı, ${summary.indexedDbStoreCount} tablo ve ${summary.indexedDbEntryCount} IndexedDB kaydı. Dosyayı cihazınıza kaydedip saklayın. Kaynak veriler değiştirilmedi.`
        );
      }
    } catch (error) {
      setLegacySnapshotStatus(
        error instanceof Error
          ? `Snapshot oluşturulamadı: ${error.message}`
          : 'Snapshot oluşturulamadı; mevcut veriler değiştirilmedi.'
      );
    } finally {
      setLegacySnapshotBusy(false);
    }
  };

  const handleLegacyUserStateArchiveDownload = async () => {
    setLegacySnapshotBusy(true);
    setLegacySnapshotStatus('Kullanıcı davranışı ve senkronizasyon verileri arşivleniyor…');
    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      const archive = buildLegacyBrowserPreservationArchive(snapshot);
      const content = JSON.stringify(archive, null, 2);
      const stamp = new Date().toISOString().replace(/[:.]/g, '-');
      const fileName = `cinethos-legacy-user-state-archive-${stamp}.json`;
      const blob = new Blob([content], { type: 'application/json;charset=utf-8' });
      if (isNativeAndroid()) {
        const saved = await saveNativeTextFile({
          fileName,
          mimeType: 'application/json',
          content,
        });
        const entryCount = archive.stores.reduce((total, store) => total + store.entryCount, 0);
        setLegacySnapshotStatus(
          `Koruma arşivi kaydedildi: ${saved.fileName}. ${archive.stores.length} IndexedDB deposu, ${entryCount} kayıt ve ${archive.localStorageEntries.length} localStorage yedeği. Bu arşiv migration engelini kaldırmaz; kaynak depolar değiştirilmedi.`
        );
      } else {
        const url = URL.createObjectURL(blob);
        try {
          const link = document.createElement('a');
          link.href = url;
          link.download = fileName;
          link.style.display = 'none';
          document.body.appendChild(link);
          link.click();
          link.remove();
        } finally {
          window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
        }
        const entryCount = archive.stores.reduce((total, store) => total + store.entryCount, 0);
        setLegacySnapshotStatus(
          `Koruma arşivi indirme işlemi başlatıldı: ${archive.stores.length} IndexedDB deposu, ${entryCount} kayıt ve ${archive.localStorageEntries.length} localStorage yedeği. Arşiv migration engelini kaldırmaz; kaynak depolar değiştirilmedi.`
        );
      }
    } catch (error) {
      setLegacySnapshotStatus(
        error instanceof Error
          ? `Kullanıcı verisi arşivi oluşturulamadı: ${error.message}`
          : 'Kullanıcı verisi arşivi oluşturulamadı; mevcut veriler değiştirilmedi.'
      );
    } finally {
      setLegacySnapshotBusy(false);
    }
  };

  const handleRoomSnapshotDownload = async () => {
    setRoomSnapshotBusy(true);
    setRoomSnapshotStatus('Room veritabanı salt okunur olarak dışa aktarılıyor…');
    try {
      const snapshot = await exportNativeDocument();
      const now = new Date();
      const stamp = now.toISOString().replace(/[:.]/g, '-');
      const saved = await saveNativeTextFile({
        fileName: `cinethos-room-snapshot-${stamp}.json`,
        mimeType: 'application/json',
        content: snapshot.json,
      });
      setRoomSnapshotStatus(
        `Room snapshot kaydedildi: ${saved.fileName} (${saved.byteLength.toLocaleString('tr-TR')} bayt). ${snapshot.profileCount} profil, ${snapshot.itemCount} izleme kaydı. İndirmeler/Cinethos klasörünü kontrol edin. Room ve tarayıcı verileri değiştirilmedi.`
      );
    } catch (error) {
      setRoomSnapshotStatus(
        error instanceof Error
          ? `Room snapshot oluşturulamadı: ${error.message}`
          : 'Room snapshot oluşturulamadı; mevcut veriler değiştirilmedi.'
      );
    } finally {
      setRoomSnapshotBusy(false);
    }
  };

  const handleLegacyRoomMigrationPreview = async () => {
    setLegacyMigrationBusy('preview');
    setLegacyMigrationStatus('Tarayıcı verileri doğrulanıyor; Room veritabanına henüz yazılmıyor…');
    setLegacyMigrationPreview(null);
    setLegacyMigrationDocument(null);
    setLegacyMigrationSnapshot(null);
    setLegacyMigrationDislikedCount(0);
    setLegacyMigrationRoomFingerprint(null);
    setLegacyMigrationInventory(null);
    setLegacyMigrationBaselineComparison(null);
    setLegacyMigrationSourceCounts(null);
    try {
      const snapshot = await captureLegacyBrowserSnapshot();
      const inventory = inspectLegacyBrowserSnapshot(snapshot);
      setLegacyMigrationInventory(inventory);
      const activeSourceProfile = inventory.profiles.find(
        (profile) => profile.rawProfileId === inventory.activeProfileId
      );
      const sourceListRaw = activeSourceProfile
        ? snapshot.localStorage.entries.find((entry) => entry.key === activeSourceProfile.storageKeys.items)?.value
        : undefined;
      let sourceItems: Record<string, unknown>[] = [];
      try {
        const parsed = sourceListRaw === undefined ? [] : JSON.parse(sourceListRaw) as unknown;
        if (Array.isArray(parsed)) sourceItems = parsed.filter(
          (item): item is Record<string, unknown> => !!item && typeof item === 'object' && !Array.isArray(item)
        );
      } catch {
        // The inventory issue below remains visible; malformed source data is not treated as a valid count.
      }
      const sourcePreferences = activeSourceProfile?.preferences && typeof activeSourceProfile.preferences === 'object'
        ? activeSourceProfile.preferences as Record<string, unknown>
        : {};
      const dislikedCount = Array.isArray(sourcePreferences.disliked) ? sourcePreferences.disliked.length : 0;
      setLegacyMigrationDislikedCount(dislikedCount);
      setLegacyMigrationSourceCounts({
        watchlist: sourceItems.filter((item) => item.status === 'watchlist').length,
        completed: sourceItems.filter((item) => item.status === 'completed').length,
        watching: sourceItems.filter((item) => item.status === 'watching').length,
        items: activeSourceProfile?.counts.items ?? 0,
        favorites: activeSourceProfile?.counts.favoriteActors ?? 0,
        tombstones: activeSourceProfile?.counts.tombstones ?? 0,
        cinemaKunye: inventory.cinemaKunyeCount,
      });
      const roomBeforePreview = await exportNativeDocument();
      const baselineComparison = compareLegacySnapshotToRoomDocument(snapshot, roomBeforePreview.json);
      setLegacyMigrationBaselineComparison(baselineComparison);
      const migrationDocument = buildLegacyBrowserMigrationDocument(snapshot);
      const content = JSON.stringify(migrationDocument);
      const proposedValidation = validateLegacyMigrationTarget(snapshot, content);
      if (!proposedValidation.accepted) {
        throw new Error(`Önerilen aktarım ortak doğrulama sözleşmesini geçemedi: ${proposedValidation.blockers.join('; ')}`);
      }
      const stamp = new Date().toISOString().slice(0, 10);
      const fileName = `cinethos-legacy-migration-${stamp}.json`;
      const preview = await inspectNativeBackupDocument({
        content,
        fileName,
        mode: 'REPLACE_ALL',
      });
      const roomBeforeImport = await exportNativeDocument();
      if (stableRoomSnapshotFingerprint(roomBeforePreview.json) !== stableRoomSnapshotFingerprint(roomBeforeImport.json)) {
        throw new Error('Room verisi önizleme sırasında değişti. Yeni önizleme oluşturun.');
      }
      const roomBeforeDocument = JSON.parse(roomBeforeImport.json) as {
        cinemaKunye?: { entries?: Record<string, unknown> };
      };
      const roomCinemaCount = Object.keys(roomBeforeDocument.cinemaKunye?.entries ?? {}).length;
      if (
        roomBeforeImport.profileCount !== preview.currentProfileCount ||
        roomBeforeImport.itemCount !== preview.currentItemCount ||
        roomCinemaCount !== preview.currentCinemaKunyeCount
      ) {
        throw new Error('Room verisi önizleme sırasında değişti. Yeni önizleme oluşturun.');
      }
      setLegacyMigrationRoomFingerprint(stableRoomSnapshotFingerprint(roomBeforeImport.json));
      setLegacyMigrationSnapshot(snapshot);
      setLegacyMigrationDislikedCount(dislikedCount);
      setLegacyMigrationDocument(content);
      setLegacyMigrationPreview(preview);
      setLegacyMigrationStatus('Önizleme hazır. Bu adımda Room ve tarayıcı verileri değiştirilmedi.');
    } catch (error) {
      setLegacyMigrationStatus(
        error instanceof Error
          ? `Aktarım önizlemesi oluşturulamadı: ${error.message}`
          : 'Aktarım önizlemesi oluşturulamadı; mevcut veriler değiştirilmedi.'
      );
    } finally {
      setLegacyMigrationBusy(null);
    }
  };

  const handleLegacyRoomMigrationImport = async () => {
    if (!legacyMigrationDocument || !legacyMigrationSnapshot || !legacyMigrationPreview) return;
    setLegacyMigrationBusy('import');
    setLegacyMigrationStatus('Room verileri aktarılıyor ve tüm veri tabloları doğrulanıyor…');
    try {
      const latestSnapshot = await captureLegacyBrowserSnapshot();
      const latestDocument = buildLegacyBrowserMigrationDocument(latestSnapshot);
      const pendingExportedAt = (JSON.parse(legacyMigrationDocument) as { exportedAt: string }).exportedAt;
      latestDocument.exportedAt = pendingExportedAt;
      const preImportValidation = validateLegacyMigrationTarget(latestSnapshot, JSON.stringify(latestDocument));
      if (!preImportValidation.accepted) {
        throw new Error(`İçe aktarma öncesi ortak doğrulama başarısız: ${preImportValidation.blockers.join('; ')}`);
      }
      const currentRoomBeforeImport = await exportNativeDocument();
      if (
        JSON.stringify(latestDocument) !== legacyMigrationDocument ||
        !legacyMigrationRoomFingerprint ||
        stableRoomSnapshotFingerprint(currentRoomBeforeImport.json) !== legacyMigrationRoomFingerprint
      ) {
        setLegacyMigrationPreview(null);
        setLegacyMigrationDocument(null);
        setLegacyMigrationSnapshot(null);
        setLegacyMigrationRoomFingerprint(null);
        throw new Error('Önizleme sonrasında tarayıcı veya Room kaynağı değişti. Yeni önizleme oluşturup tekrar kontrol edin.');
      }
      const imported = await importNativeBackupDocument({
        content: legacyMigrationDocument,
        fileName: legacyMigrationPreview.fileName,
        mode: 'REPLACE_ALL',
        confirmed: true,
      });
      const postImportSourceSnapshot = await captureLegacyBrowserSnapshot();
      const roomSnapshot = await exportNativeDocument();
      const postImportValidation = validateLegacyMigrationTarget(
        postImportSourceSnapshot,
        roomSnapshot.json,
        latestSnapshot,
      );
      const comparison = postImportValidation.comparison;
      setLegacyMigrationBaselineComparison(comparison);
      setLegacyMigrationPreview(null);
      setLegacyMigrationDocument(null);
      setLegacyMigrationSnapshot(null);
      setLegacyMigrationRoomFingerprint(null);
      setLegacyMigrationDislikedCount(0);

      if (postImportValidation.accepted) {
        setLegacyMigrationStatus(
          `Room aktarımı ve ortak kaynak-hedef doğrulaması başarılı: ${imported.profileCount} aktif profil, ${imported.itemCount} izleme kaydı, ${imported.favoriteActorCount} favori oyuncu, ${imported.tombstoneCount} silme işareti ve ${imported.cinemaKunyeCount} sinema künyesi. ${comparison.ignoredEmptyProfileIds.length} boş ikincil profil kabuğu tek-profil tasarımı nedeniyle aktarılmadı. Tarayıcı verileri korunuyor. Uygulamanın canlı ekranları Stage 3 tamamlanana kadar tarayıcı deposunu kullanmaya devam eder.`
        );
      } else {
        setLegacyMigrationStatus(
          `Room aktarımı yapıldı ancak ortak doğrulama başarısız: ${postImportValidation.blockers.join('; ')}. Tarayıcı verilerini kesinlikle silmeyin; Stage 2 doğrulaması tamamlanmadan Stage 3’e geçmeyin.`
        );
      }
    } catch (error) {
      setLegacyMigrationStatus(
        error instanceof Error
          ? `Room aktarımı başarısız: ${error.message}. Kaynak tarayıcı verileri değiştirilmedi.`
          : 'Room aktarımı başarısız; kaynak tarayıcı verileri değiştirilmedi.'
      );
    } finally {
      setLegacyMigrationBusy(null);
    }
  };

  const handleDownloadCsv = () => {
    const csvContent = exportItemsToCsv(savedItems, {
      profile: effectiveActiveProfile,
      activeProfileId,
      cinemaKunye,
      genreMap: genresMap,
    });
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `cinethos-${activeProfileId}-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  const handleExportFormattedBackup = async () => {
    setExcelExportReport(null);
    const report = await createProfileBackupExport({
      profileId: activeProfileId,
      exportMode: 'xlsx_only',
      includeTasteDnaSheet: true,
      profileSnapshot: effectiveActiveProfile,
      dislikedItemsHint: dislikedItems,
      genresMap,
    });
    setExcelExportReport(report);
    recordManualBackupSuccess();
    if (!report.excelBackup.ok) {
      throw new Error(report.excelBackup.error || 'Excel yedeği oluşturulamadı.');
    }
    if (!report.excelBackup.downloadUrl) return;

    const verified = await downloadVerifiedBackupBinary({
      downloadUrl: report.excelBackup.downloadUrl,
      fileName: report.excelBackup.fileName || brandProfileFileName('xlsx'),
      kind: 'xlsx',
      expectedSizeBytes: report.excelBackup.sizeBytes,
      expectedSha256: report.excelBackup.sha256,
      fallbackStreamPayload: {
        profileId: activeProfileId,
        profileSnapshot: effectiveActiveProfile,
        dislikedItemsHint: dislikedItems,
        genresMap,
        includeTasteDnaSheet: true,
        exportMode: 'xlsx_only',
      },
    });
    const blobUrl = URL.createObjectURL(verified.blob);
    const link = document.createElement('a');
    link.href = blobUrl;
    link.download = verified.fileName;
    link.click();
    setTimeout(() => URL.revokeObjectURL(blobUrl), 1000);
  };

  const handleDownload = async (format: BackupFormatId) => {
    if (format === 'json') {
      onExportBackup();
      return;
    }
    if (format === 'csv') {
      handleDownloadCsv();
      return;
    }
    await handleExportFormattedBackup();
  };

  const handlePreview = async (
    format: BackupFormatId,
    file: File,
    mode: BackupApplyMode
  ): Promise<BackupApplyPreview> => {
    if (format === 'json') {
      const parsed = parseBackupText(await file.text());
      const active = parsed.profiles.find((profile) => profile.id === parsed.activeProfileId);
      const incoming = (active?.items || parsed.profiles[0]?.items || []) as SavedItem[];
      return summarizeBackupApply({ current: savedItems, incoming, mode });
    }
    if (format === 'csv') {
      const result = importItemsFromCsv(await file.text());
      pendingCsvRef.current = result;
      return summarizeBackupApply({
        current: savedItems,
        incoming: result.importedItems,
        mode: 'merge',
      });
    }
    const result = await previewExcelBackupImport(file);
    const items = result.items as SavedItem[];
    pendingExcelItemsRef.current = items;
    return summarizeBackupApply({ current: savedItems, incoming: items, mode: 'merge' });
  };

  const handleConfirm = async (
    format: BackupFormatId,
    mode: BackupApplyMode,
    _preview: BackupApplyPreview,
    file: File
  ) => {
    if (format === 'json') {
      await onImportBackupFileWithMode(file, mode);
      return;
    }
    if (format === 'csv') {
      const result = pendingCsvRef.current;
      pendingCsvRef.current = null;
      if (!result || !onImportCsvItems) {
        throw new Error('CSV içe aktarma sonucu bulunamadı.');
      }
      onImportCsvItems(result.importedItems, result.cinemaKunye, result.profileBlock);
      return;
    }
    const items = pendingExcelItemsRef.current;
    pendingExcelItemsRef.current = null;
    if (!items || !onImportCsvItems) {
      throw new Error('Excel içe aktarma sonucu bulunamadı.');
    }
    onImportCsvItems(items, undefined, null);
  };

  const handleCreateSqliteArchive = async () => {
    if (!onCreateSqliteArchive) return;
    setSqliteBusy('export');
    setSqliteStatus('Profil, stok ve stok posterleri tek bir SQLite dosyasına yazılıyor…');
    try {
      await onCreateSqliteArchive();
      setSqliteStatus('SQLite arşivi indirildi: profil + stok + görseller tek dosyada.');
    } catch (error: any) {
      setSqliteStatus(error?.message || 'SQLite arşivi oluşturulamadı.');
    } finally {
      setSqliteBusy(null);
    }
  };

  const handleSqliteFileChange = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file || !onRestoreSqliteArchive) return;
    setSqliteBusy('restore');
    setSqliteStatus('SQLite arşivi okunuyor; içerik özeti hazırlanıyor…');
    try {
      await onRestoreSqliteArchive(file);
      setSqliteStatus(
        'Arşiv incelendi. Onay penceresinde içeriği kontrol edip geri yüklemeyi başlatın.'
      );
    } catch (error: any) {
      setSqliteStatus(error?.message || 'SQLite arşivi geri yüklenemedi.');
    } finally {
      setSqliteBusy(null);
    }
  };

  return (
    <div className="profile-tab-panel">
      <section className="profile-tools-section" aria-labelledby="legacy-browser-snapshot-title">
        <strong className="profile-tools-heading" id="legacy-browser-snapshot-title">
          Android geçişi için tarayıcı verisi kopyası
        </strong>
        <p className="provider-message">
          Room verilerine geçişten önce bu cihazdaki LocalStorage ve IndexedDB kayıtlarının
          salt okunur bir kopyasını JSON dosyası olarak dışa aktarır. Bu işlem uygulama verilerini
          değiştirmez, taşımaz veya silmez.
        </p>
        <div className="csv-actions-row">
          <button
            type="button"
            className="btn btn-primary whitespace-nowrap shrink-0"
            disabled={legacySnapshotBusy}
            onClick={() => void handleLegacySnapshotDownload()}
          >
            {legacySnapshotBusy ? 'Tarayıcı verileri taranıyor…' : 'Tarayıcı Verisi Snapshot İndir'}
          </button>
          <button
            type="button"
            className="btn btn-secondary whitespace-nowrap shrink-0"
            disabled={legacySnapshotBusy}
            onClick={() => void handleLegacyUserStateArchiveDownload()}
          >
            Korunan Kullanıcı Verisi Arşivi İndir
          </button>
        </div>
        {legacySnapshotStatus && (
          <p className="provider-message mt-2" role="status" aria-live="polite">
            {legacySnapshotStatus}
          </p>
        )}
      </section>

      {isNativeAndroid() && (
        <section className="profile-tools-section" aria-labelledby="room-snapshot-title">
          <strong className="profile-tools-heading" id="room-snapshot-title">
            Android Room veritabanı kopyası
          </strong>
          <p className="provider-message">
            Android'in yerel Room veritabanındaki profilleri, izleme kayıtlarını, favori oyuncuları,
            silme işaretlerini ve sinema künyelerini salt okunur JSON snapshot olarak dışa aktarır.
            Tarayıcı snapshot'ından ayrı bir dosyadır; hiçbir veriyi içe aktarmaz, değiştirmez veya silmez.
          </p>
          <div className="csv-actions-row">
            <button
              type="button"
              className="btn btn-primary whitespace-nowrap shrink-0"
              disabled={roomSnapshotBusy}
              onClick={() => void handleRoomSnapshotDownload()}
            >
              {roomSnapshotBusy ? 'Room verileri dışa aktarılıyor…' : 'Room Verisi Snapshot İndir'}
            </button>
          </div>
          {roomSnapshotStatus && (
            <p className="provider-message mt-2" role="status" aria-live="polite">
              {roomSnapshotStatus}
            </p>
          )}
        </section>
      )}

      {isNativeAndroid() && (
        <section className="profile-tools-section" aria-labelledby="legacy-room-migration-title">
          <strong className="profile-tools-heading" id="legacy-room-migration-title">
            Tarayıcı verisini Room'a güvenli aktar
          </strong>
          <p className="provider-message">
            Önceki tarayıcı deposundaki profilleri, izleme kayıtlarını, tercihleri ve CinemaKunye
            kayıtlarını Room'a kopyalar. Önizleme aşaması salt okunurdur. Onay verirseniz
            Room'daki mevcut profiller ve veriler tamamen değiştirilecek; tarayıcıdaki kaynak kayıtlar
            silinmeyecek. Uygulamanın canlı ekranları Stage 3 tamamlanana kadar tarayıcı deposunu kullanır.
          </p>
          <div className="csv-actions-row">
            <button
              type="button"
              className="btn btn-primary whitespace-nowrap shrink-0"
              disabled={legacyMigrationBusy !== null}
              onClick={() => void handleLegacyRoomMigrationPreview()}
            >
              {legacyMigrationBusy === 'preview' ? 'Aktarım önizlemesi hazırlanıyor…' : 'Room Aktarımını Önizle'}
            </button>
          </div>
          {legacyMigrationInventory && (
            <div className="provider-message mt-3" role="status">
              <p>
                <strong>Kaynak envanteri:</strong> {legacyMigrationInventory.profileDefinitionCount} profil tanımı ·{' '}
                aktif profil {legacyMigrationInventory.activeProfileId ?? 'belirsiz'} ·{' '}
                {legacyMigrationInventory.indexedDbDatabases.length} IndexedDB veritabanı ·{' '}
                {legacyMigrationInventory.indexedDbStores.length} object store.
              </p>
              {legacyMigrationSourceCounts && (
                <p>
                  <strong>Kaynak listeler:</strong> {legacyMigrationSourceCounts.items} kayıt
                  ({legacyMigrationSourceCounts.watchlist} Watchlist / {legacyMigrationSourceCounts.completed} Completed / {legacyMigrationSourceCounts.watching} Watching) ·{' '}
                  {legacyMigrationSourceCounts.favorites} favori oyuncu · {legacyMigrationDislikedCount} olumsuz tercih ·{' '}
                  {legacyMigrationSourceCounts.tombstones} tombstone · {legacyMigrationSourceCounts.cinemaKunye} CinemaKunye.
                </p>
              )}
              <ul>
                {legacyMigrationInventory.indexedDbDatabases.map((database) => (
                  <li key={database.databaseName}>
                    <strong>{database.databaseName}</strong>: {database.storeNames.length} store · {database.entryCount} kayıt · {database.classification} · {database.decision}
                    {database.blocking ? ' · ENGEL' : ''}
                  </li>
                ))}
              </ul>
              <ul>
                {legacyMigrationInventory.indexedDbStores.map((store) => (
                  <li key={`${store.databaseName}/${store.storeName}`}>
                    {store.databaseName}/{store.storeName}: {store.entryCount} kayıt · {store.classification} · {store.decision}
                    {store.blocking ? ' · ENGEL' : ''}
                  </li>
                ))}
              </ul>
              {legacyMigrationInventory.issues.length > 0 && (
                <p><strong>Migration engelleri:</strong> {legacyMigrationInventory.issues.join(' · ')}</p>
              )}
              {legacyMigrationInventory.unclassifiedLocalStorageKeys.length > 0 && (
                <p><strong>Sınıflandırılmamış LocalStorage:</strong> {legacyMigrationInventory.unclassifiedLocalStorageKeys.join(', ')}</p>
              )}
              {legacyMigrationBaselineComparison && (
                <>
                  <p>
                    <strong>Mevcut Room karşılaştırması:</strong>{' '}
                    {legacyMigrationBaselineComparison.sourceTargetEqual ? 'Kaynakla eşit' : 'Henüz eşit değil / aktarım gerekiyor'} ·{' '}
                    kaynak profil {legacyMigrationBaselineComparison.sourceProfileCount} / Room profil {legacyMigrationBaselineComparison.roomProfileCount} ·{' '}
                    aktif profil {legacyMigrationBaselineComparison.activeProfileStatus}.
                  </p>
                  {legacyMigrationBaselineComparison.profiles.map((profile) => (
                    <div key={profile.rawProfileId}>
                      <p>
                        <strong>{profile.rawProfileId} metadata:</strong>{' '}
                        {profile.profileMetadata.match ? 'eşit' : `farklı (${profile.profileMetadata.mismatches.join(', ')})`} ·{' '}
                        tercihler {profile.preferencesMatch === true ? 'eşit' : 'farklı'} · tema {profile.themeMatch === true ? 'eşit' : 'farklı'}.
                      </p>
                      <p>İzleme kayıtları: {summarizeComparisonCategory(profile.items)} · durum uyuşmazlığı {profile.statusConflicts.length}{profile.statusConflicts.length ? ` (${profile.statusConflicts.slice(0, 8).join(', ')})` : ''}.</p>
                      <p>Favori oyuncular: {summarizeComparisonCategory(profile.favoriteActors)}.</p>
                      <p>Tombstone kayıtları: {summarizeComparisonCategory(profile.tombstones)}.</p>
                    </div>
                  ))}
                  <p>CinemaKunye: {summarizeComparisonCategory(legacyMigrationBaselineComparison.cinemaKunye)}.</p>
                  {legacyMigrationBaselineComparison.ignoredEmptyProfileIds.length > 0 && (
                    <p>Tek profil tasarımı nedeniyle aktarılmayacak boş ikincil profil kabukları: {legacyMigrationBaselineComparison.ignoredEmptyProfileIds.join(', ')}.</p>
                  )}
                  {legacyMigrationBaselineComparison.roomOnlyProfileIds.length > 0 && (
                    <p>Kaynakta bulunmayan Room profilleri: {legacyMigrationBaselineComparison.roomOnlyProfileIds.join(', ')}.</p>
                  )}
                </>
              )}
            </div>
          )}
          {legacyMigrationPreview && (
            <div className="provider-message mt-3" role="status">
              <p>
                <strong>Yedek v{legacyMigrationPreview.version}</strong> · {legacyMigrationPreview.profileCount} profil ·{' '}
                aktif profil {legacyMigrationPreview.activeProfileId} · {legacyMigrationPreview.itemCount} izleme kaydı · {legacyMigrationDislikedCount} olumsuz tercih · {legacyMigrationPreview.favoriteActorCount} favori oyuncu ·{' '}
                {legacyMigrationPreview.tombstoneCount} silme işareti · {legacyMigrationPreview.cinemaKunyeCount} sinema künyesi
              </p>
              <p>
                Room'da şu an {legacyMigrationPreview.currentProfileCount} profil, {legacyMigrationPreview.currentItemCount} izleme kaydı
                ve {legacyMigrationPreview.currentCinemaKunyeCount} sinema künyesi var.{' '}
                İzleme kayıtlarında: {legacyMigrationPreview.added} yeni, {legacyMigrationPreview.updated} güncellenecek,{' '}
                {legacyMigrationPreview.unchanged} aynı; {legacyMigrationPreview.removed} kaldırılacak.
              </p>
              <p>
                <strong>Dikkat:</strong> Onay, Room veritabanındaki mevcut profilleri ve tüm yedek kapsamındaki tabloları
                gelen belgeyle değiştirecek. Bu işlem geri alınamaz bir tarayıcı silme işlemi değildir;
                ancak Room'daki mevcut verinin yerini alır.
              </p>
              <div className="csv-actions-row">
                <button
                  type="button"
                  className="btn btn-primary whitespace-nowrap shrink-0"
                  disabled={legacyMigrationBusy !== null || !legacyMigrationDocument}
                  onClick={() => void handleLegacyRoomMigrationImport()}
                >
                  {legacyMigrationBusy === 'import' ? "Room'a aktarılıyor…" : 'Room Aktarımını Onayla'}
                </button>
                <button
                  type="button"
                  className="btn whitespace-nowrap shrink-0"
                  disabled={legacyMigrationBusy !== null}
                  onClick={() => {
                    setLegacyMigrationPreview(null);
                    setLegacyMigrationDocument(null);
                    setLegacyMigrationSnapshot(null);
                    setLegacyMigrationDislikedCount(0);
                    setLegacyMigrationRoomFingerprint(null);
                    setLegacyMigrationInventory(null);
                    setLegacyMigrationBaselineComparison(null);
                    setLegacyMigrationSourceCounts(null);
                    setLegacyMigrationStatus('Önizleme iptal edildi; hiçbir veri değiştirilmedi.');
                  }}
                >
                  İptal
                </button>
              </div>
            </div>
          )}
          {legacyMigrationStatus && (
            <p className="provider-message mt-2" role="status" aria-live="polite">
              {legacyMigrationStatus}
            </p>
          )}
        </section>
      )}

      <BackupRestorePanel
        onDownload={handleDownload}
        onPreview={handlePreview}
        onConfirm={handleConfirm}
      />

      {excelExportReport?.excelBackup.ok && (
        <p className="provider-message tabular-nums">
          Excel yedeği: {excelExportReport.excelBackup.totalItemsCount ?? 0} kayıt ·{' '}
          {((excelExportReport.excelBackup.sizeBytes || 0) / (1024 * 1024)).toFixed(2)} MB ·{' '}
          {excelExportReport.excelBackup.embeddedPostersCount ?? 0} gömülü poster
        </p>
      )}

      {onCreateSqliteArchive && (
        <div className="profile-tools-section">
          <strong className="profile-tools-heading">SQLite Arşivi (.sqlite)</strong>
          <p className="provider-message">
            Tüm profillerin tam kaydını (izleme listeleri, puanlar, tercihler, favori oyuncular,
            zevk haritaları), film/dizi stoklarını ve <strong>stok posterlerinin kendisini</strong>{' '}
            tek bir <code>.sqlite</code> dosyasında saklar. Bu dosyadan tüm veriler eksiksiz geri
            yüklenebilir.
          </p>
          <div className="csv-actions-row">
            <button
              type="button"
              className="btn btn-primary whitespace-nowrap shrink-0"
              disabled={sqliteBusy !== null}
              onClick={() => void handleCreateSqliteArchive()}
            >
              {sqliteBusy === 'export' ? 'SQLite arşivi hazırlanıyor…' : 'SQLite Arşivi İndir'}
            </button>
            <button
              type="button"
              className="btn whitespace-nowrap shrink-0"
              disabled={sqliteBusy !== null || !onRestoreSqliteArchive}
              onClick={() => sqliteInputRef.current?.click()}
            >
              {sqliteBusy === 'restore' ? 'Geri yükleniyor…' : 'SQLite Arşivinden Geri Yükle'}
            </button>
            <input
              ref={sqliteInputRef}
              type="file"
              aria-label="SQLite arşiv dosyası seç"
              accept=".sqlite,application/vnd.sqlite3,application/octet-stream"
              className="file-input-hidden"
              onChange={(e) => void handleSqliteFileChange(e)}
            />
          </div>
          {sqliteStatus && <p className="provider-message mt-2">{sqliteStatus}</p>}
        </div>
      )}

      <div className="profile-tools-section">
        <strong className="profile-tools-heading">Sunucu Yedekleri ve Geri Yükleme</strong>
        <p className="provider-message">
          Sunucuda saklanan otomatik ve anlık yedek noktalarını görüntüleyin veya seçili yedeğe dönün.
        </p>
        <div className="csv-actions-row">
          <button
            type="button"
            className="btn btn-primary whitespace-nowrap"
            disabled={loadingBackups}
            onClick={() => void onCreateInstantBackup()}
          >
            {loadingBackups ? 'İşleniyor…' : 'Şimdi Yedek Al (Snapshot)'}
          </button>
          <button
            type="button"
            className="btn whitespace-nowrap"
            disabled={loadingBackups}
            onClick={() => void onLoadServerBackups()}
          >
            {loadingBackups ? 'Yedekler okunuyor…' : 'Sunucu Yedeklerini Listele'}
          </button>
        </div>
        {backupMessage && <p className="provider-message mt-2">{backupMessage}</p>}
        {serverBackups.length > 0 && (
          <div className="backups-list mt-3">
            {serverBackups.map((b) => (
              <div key={b.id} className="backup-row">
                <div>
                  <div className="backup-meta tabular-nums">
                    {b.createdAt.slice(0, 19).replace('T', ' ')} · rev-{b.revision} ·{' '}
                    {b.itemsCount} içerik
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-sm whitespace-nowrap"
                  disabled={loadingBackups}
                  onClick={() => void onRestoreSnapshot(b.id)}
                >
                  Bu Yedeğe Dön
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
