import React, { useRef, useState } from 'react';
import {
  BACKUP_FORMATS,
  MAX_EXCEL_IMPORT_BYTES,
  getBackupFormat,
  validateBackupFile,
  type BackupFormatId,
} from '../core/backup-file.ts';
import type { BackupApplyMode, BackupApplyPreview } from '../app/backup-preview.ts';

/**
 * Aşama 7 — Birleşik "Yedekleme ve Geri Yükleme" penceresi.
 *
 * Önceki arayüzde JSON, Excel ve CSV için ayrı ayrı indirme/yükleme
 * düğmeleri vardı. Artık tek biçim seçimi, tek "Yedeği İndir" ve tek
 * "Dosya Seç ve Yükle" düğmesi var; yükleme öncesinde dosya doğrulanır ve
 * etkilenecek kayıt sayıları gösterilir. Kullanıcı onaylamadan hiçbir veri
 * değişmez.
 */

export interface SelectedBackupFile {
  readonly name: string;
  readonly sizeBytes: number;
  readonly format: BackupFormatId;
}

export interface BackupRestorePanelProps {
  readonly onDownload: (format: BackupFormatId) => Promise<void> | void;
  readonly onPreview: (
    format: BackupFormatId,
    file: File,
    mode: BackupApplyMode
  ) => Promise<BackupApplyPreview>;
  readonly onConfirm: (
    format: BackupFormatId,
    mode: BackupApplyMode,
    preview: BackupApplyPreview,
    file: File
  ) => Promise<void> | void;
  readonly onCancel?: () => void;
}

function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export const BackupRestorePanel: React.FC<BackupRestorePanelProps> = ({
  onDownload,
  onPreview,
  onConfirm,
  onCancel,
}) => {
  const [format, setFormat] = useState<BackupFormatId>('json');
  const [mode, setMode] = useState<BackupApplyMode>('merge');
  const [busy, setBusy] = useState<'download' | 'preview' | 'apply' | null>(null);
  const [status, setStatus] = useState<{ kind: 'info' | 'error' | 'ok'; text: string } | null>(null);
  const [selectedFile, setSelectedFile] = useState<SelectedBackupFile | null>(null);
  const [preview, setPreview] = useState<BackupApplyPreview | null>(null);
  const [pendingFile, setPendingFile] = useState<File | null>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  const spec = getBackupFormat(format);
  const supportsOverwrite = format === 'json';

  const resetPreview = () => {
    setPreview(null);
    setPendingFile(null);
    setSelectedFile(null);
    onCancel?.();
  };

  const handleFormatChange = (next: BackupFormatId) => {
    setFormat(next);
    setMode('merge');
    setStatus(null);
    resetPreview();
  };

  const handleDownload = async () => {
    setBusy('download');
    setStatus({ kind: 'info', text: 'Yedek oluşturuluyor…' });
    try {
      await onDownload(format);
      setStatus({
        kind: 'ok',
        text: `${spec.label} yedeği indirildi (${spec.extension}).`,
      });
    } catch (error) {
      setStatus({
        kind: 'error',
        text: error instanceof Error ? error.message : 'Yedek indirilemedi.',
      });
    } finally {
      setBusy(null);
    }
  };

  const handlePick = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;

    setBusy('preview');
    setPreview(null);
    setPendingFile(null);
    setSelectedFile(null);
    try {
      const headBytes = new Uint8Array(await file.slice(0, 4).arrayBuffer());
      const textSample =
        format === 'json' || format === 'csv' ? await file.slice(0, 8192).text() : null;
      const validation = validateBackupFile({
        name: file.name,
        size: file.size,
        expectedFormat: format,
        headBytes,
        textSample,
        ...(format === 'xlsx' ? { maxBytes: MAX_EXCEL_IMPORT_BYTES } : {}),
      });
      if (!validation.ok) {
        setStatus({ kind: 'error', text: validation.error });
        return;
      }

      setSelectedFile({ name: file.name, sizeBytes: file.size, format: validation.format });
      setStatus({ kind: 'info', text: 'Dosya doğrulandı; içerik özeti hazırlanıyor…' });
      const result = await onPreview(validation.format, file, mode);
      if (result.incomingTotal === 0) {
        setStatus({
          kind: 'error',
          text: 'Dosyada içe aktarılabilir kayıt bulunamadı. Mevcut veriye dokunulmadı.',
        });
        return;
      }
      setPreview(result);
      setPendingFile(file);
      setStatus({
        kind: 'info',
        text: 'Özeti inceleyin. Onaylamadan hiçbir kayıt değiştirilmez.',
      });
    } catch (error) {
      setStatus({
        kind: 'error',
        text: error instanceof Error ? error.message : 'Dosya okunamadı.',
      });
    } finally {
      setBusy(null);
    }
  };

  const handleModeChange = async (next: BackupApplyMode) => {
    setMode(next);
    if (!pendingFile) return;
    setBusy('preview');
    try {
      setPreview(await onPreview(format, pendingFile, next));
      setStatus(null);
    } catch (error) {
      setStatus({
        kind: 'error',
        text: error instanceof Error ? error.message : 'Önizleme güncellenemedi.',
      });
    } finally {
      setBusy(null);
    }
  };

  const handleConfirm = async () => {
    if (!pendingFile || !preview) return;
    setBusy('apply');
    setStatus({ kind: 'info', text: 'Yedek uygulanıyor…' });
    try {
      await onConfirm(format, mode, preview, pendingFile);
      setStatus({
        kind: 'ok',
        text: `Yedek uygulandı: ${preview.added} eklendi, ${preview.updated} güncellendi${
          preview.removed > 0 ? `, ${preview.removed} kaldırıldı` : ''
        }.`,
      });
      resetPreview();
    } catch (error) {
      setStatus({
        kind: 'error',
        text:
          error instanceof Error
            ? `Yükleme tamamlanmadı: ${error.message}`
            : 'Yükleme tamamlanmadı; mevcut veri korundu.',
      });
    } finally {
      setBusy(null);
    }
  };

  return (
    <div className="profile-tools-section backup-restore-section">
      <strong className="profile-tools-heading">Yedekleme ve Geri Yükleme</strong>
      <p className="provider-message">
        Tek yerden yedek alın ve geri yükleyin. JSON tam yedek, Excel incelenebilir çalışma
        kitabı, CSV tablo aktarımı içindir.
      </p>

      <div className="backup-format-row">
        <label className="backup-format-label" htmlFor="backupFormatSelect">
          Biçim
        </label>
        <select
          id="backupFormatSelect"
          className="backup-format-select"
          value={format}
          disabled={busy !== null}
          onChange={(event) => handleFormatChange(event.target.value as BackupFormatId)}
        >
          {BACKUP_FORMATS.map((entry) => (
            <option key={entry.id} value={entry.id}>
              {entry.label}
            </option>
          ))}
        </select>
      </div>

      <p className="provider-message">{spec.description}</p>
      <p className="provider-message backup-import-coverage">
        <strong>İçe aktarmada desteklenenler:</strong> {spec.importCoverage}
      </p>

      {format === 'xlsx' && (
        <p className="cache-reset-note backup-import-scope" role="note">
          <strong>Excel içe aktarma kapsamı:</strong> yalnızca üç durum sayfası okunur —{' '}
          <em>İzlenen</em>, <em>İzlenecek</em> ve <em>İzleniyor</em>. <em>Özet</em>,{' '}
          <em>İlgilenmiyorum</em> ve <em>tasteDna</em> sayfaları, posterler ve biçimlendirme
          aktarılmaz; bu veriler için JSON tam yedeğini kullanın.
        </p>
      )}

      <div className="csv-actions-row">
        <button
          type="button"
          className="btn btn-primary whitespace-nowrap shrink-0"
          disabled={busy !== null}
          onClick={() => void handleDownload()}
        >
          {busy === 'download' ? 'Yedek hazırlanıyor…' : 'Yedeği İndir'}
        </button>
        <button
          type="button"
          className="btn whitespace-nowrap shrink-0"
          disabled={busy !== null}
          onClick={() => inputRef.current?.click()}
        >
          {busy === 'preview' ? 'Dosya inceleniyor…' : 'Dosya Seç ve Yükle'}
        </button>
        <input
          ref={inputRef}
          type="file"
          aria-label={`${spec.label} dosyası seç`}
          accept={spec.accept}
          className="file-input-hidden"
          onChange={(event) => void handlePick(event)}
        />
      </div>

      {selectedFile && (
        <p className="provider-message tabular-nums">
          Seçilen dosya: <strong>{selectedFile.name}</strong> ·{' '}
          {getBackupFormat(selectedFile.format).extension} · {formatBytes(selectedFile.sizeBytes)}
        </p>
      )}

      {status && (
        <p
          className={`provider-message mt-2${status.kind === 'error' ? ' backup-status-error' : ''}`}
          role="status"
          aria-live="polite"
        >
          {status.text}
        </p>
      )}

      {preview && (
        <div className="excel-backup-report tabular-nums mt-3" role="group" aria-label="Yükleme önizlemesi">
          <div className="excel-backup-metrics-grid">
            <div className="excel-metric-cell">
              <span className="excel-metric-label">Eklenecek</span>
              <strong className="excel-metric-val">{preview.added}</strong>
            </div>
            <div className="excel-metric-cell">
              <span className="excel-metric-label">Güncellenecek</span>
              <strong className="excel-metric-val">{preview.updated}</strong>
            </div>
            <div className="excel-metric-cell">
              <span className="excel-metric-label">Değişmeyecek</span>
              <strong className="excel-metric-val">{preview.unchanged}</strong>
            </div>
            <div className="excel-metric-cell">
              <span className="excel-metric-label">
                {preview.mode === 'overwrite' ? 'Kaldırılacak' : 'Kaldırılacak (birleştirme)'}
              </span>
              <strong className="excel-metric-val">{preview.removed}</strong>
            </div>
          </div>
          <p className="provider-message mt-2">
            Dosyadaki kayıt: {preview.incomingTotal} · Mevcut kayıt: {preview.currentTotal}
            {preview.incomingInvalid > 0
              ? ` · Geçersiz olduğu için atlanacak: ${preview.incomingInvalid}`
              : ''}
          </p>

          {supportsOverwrite ? (
            <div className="backup-mode-row" role="radiogroup" aria-label="Yükleme modu">
              <label className="choice-option">
                <input
                  type="radio"
                  name="backupApplyMode"
                  value="merge"
                  checked={mode === 'merge'}
                  disabled={busy !== null}
                  onChange={() => void handleModeChange('merge')}
                />{' '}
                Mevcut veriyle birleştir (önerilen)
              </label>
              <label className="choice-option">
                <input
                  type="radio"
                  name="backupApplyMode"
                  value="overwrite"
                  checked={mode === 'overwrite'}
                  disabled={busy !== null}
                  onChange={() => void handleModeChange('overwrite')}
                />{' '}
                Mevcut verinin üzerine yaz
              </label>
            </div>
          ) : (
            <p className="provider-message mt-2">
              {getBackupFormat(format).label} içe aktarımı kayıpsız birleştirme ile yapılır; mevcut
              kayıtlar silinmez.
            </p>
          )}

          {mode === 'overwrite' && preview.removed > 0 && (
            <p className="provider-message backup-status-error mt-2">
              Dikkat: {preview.removed} kayıt bu dosyada bulunmadığı için kaldırılacak.
            </p>
          )}

          <div className="csv-actions-row mt-2">
            <button
              type="button"
              className="btn btn-primary whitespace-nowrap shrink-0"
              disabled={busy !== null}
              onClick={() => void handleConfirm()}
            >
              {busy === 'apply' ? 'Uygulanıyor…' : 'Onayla ve Yükle'}
            </button>
            <button
              type="button"
              className="btn whitespace-nowrap shrink-0"
              disabled={busy !== null}
              onClick={() => {
                resetPreview();
                setStatus(null);
              }}
            >
              Vazgeç
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
