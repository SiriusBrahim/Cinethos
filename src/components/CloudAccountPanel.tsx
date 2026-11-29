import React, { useState } from 'react';
import type { DataDocument, Profile } from '../core/media/types.ts';
import { useCloudAccount } from '../hooks/useCloudAccount.ts';
import { describeCloudRound } from '../cloud/sync-status.ts';
import { readStoredApiOrigin, storeApiOrigin } from '../app/api-origin.ts';
import { resolveApiOrigin } from '../services/api-client.ts';

/**
 * Aşama 7.1 — Bulut hesabı ve cihazlar arası senkronizasyon paneli.
 *
 * Tek yerden: hesap oluşturma, giriş, çıkış, e-posta doğrulama bilgisi, şifre
 * sıfırlama, eşitleme durumu, çakışma kararı ve hesap silme. Ağ mantığı
 * `useCloudAccount` kancasında; bu bileşen yalnızca gösterir.
 */

export interface CloudAccountPanelProps {
  readonly profiles: readonly Profile[];
  readonly activeProfileId: string;
  readonly onMergeSyncedDocument?: (document: DataDocument) => void;
}

type AuthMode = 'sign-in' | 'sign-up';

export const CloudAccountPanel: React.FC<CloudAccountPanelProps> = ({
  profiles,
  activeProfileId,
  onMergeSyncedDocument,
}) => {
  const cloud = useCloudAccount({ profiles, activeProfileId, onDocument: onMergeSyncedDocument ?? (() => {}) });
  const [mode, setMode] = useState<AuthMode>('sign-in');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [serverInput, setServerInput] = useState(() =>
    typeof localStorage === 'undefined' ? '' : readStoredApiOrigin(localStorage)
  );
  const [serverMessage, setServerMessage] = useState('');
  const activeOrigin = resolveApiOrigin();

  const submitAuth = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!email.trim() || !password) return;
    if (mode === 'sign-in') await cloud.signIn(email, password);
    else await cloud.signUp(email, password);
    setPassword('');
  };

  return (
    <div className="profile-tools-section cloud-account-panel">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <strong className="profile-tools-heading">Bulut Hesabı ve Senkronizasyon</strong>
        <span className={`github-sync-banner tone-${cloud.status.tone}`} style={{ padding: '2px 8px' }}>
          {cloud.status.headline}
        </span>
      </div>

      <p className="provider-message">{cloud.status.detail}</p>

      {!cloud.configured && (
        <p className="github-sync-warning" role="alert">
          {cloud.configurationHint} Yerel kullanım, dosya yedekleri ve JSON/CSV/Excel aktarımı
          bundan etkilenmez.
        </p>
      )}

      {cloud.notice && (
        <p className="provider-message" role="status" aria-live="polite">
          {cloud.notice}{' '}
          <button type="button" className="btn btn-sm" onClick={cloud.dismissNotice}>
            Kapat
          </button>
        </p>
      )}

      {cloud.error && (
        <p className="github-sync-warning" role="alert">
          {cloud.error}
        </p>
      )}

      {cloud.configured && !cloud.session && (
        <form onSubmit={submitAuth} className="grid gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              className={`btn btn-sm ${mode === 'sign-in' ? 'btn-primary' : ''}`}
              onClick={() => setMode('sign-in')}
            >
              Giriş yap
            </button>
            <button
              type="button"
              className={`btn btn-sm ${mode === 'sign-up' ? 'btn-primary' : ''}`}
              onClick={() => setMode('sign-up')}
            >
              Hesap oluştur
            </button>
          </div>
          <label className="text-xs">
            E-posta
            <input
              type="email"
              className="mt-1 w-full rounded border px-2 py-1 text-sm"
              value={email}
              autoComplete="email"
              required
              onChange={(event) => setEmail(event.target.value)}
            />
          </label>
          <label className="text-xs">
            Şifre
            <input
              type="password"
              className="mt-1 w-full rounded border px-2 py-1 text-sm"
              value={password}
              autoComplete={mode === 'sign-in' ? 'current-password' : 'new-password'}
              minLength={8}
              required
              onChange={(event) => setPassword(event.target.value)}
            />
          </label>
          <div className="flex flex-wrap items-center gap-2">
            <button type="submit" className="btn btn-primary btn-sm" disabled={cloud.busy}>
              {cloud.busy ? 'İşleniyor…' : mode === 'sign-in' ? 'Giriş yap' : 'Hesap oluştur'}
            </button>
            <button
              type="button"
              className="btn btn-sm"
              disabled={cloud.busy || !email.trim()}
              onClick={() => void cloud.requestPasswordReset(email)}
            >
              Şifremi unuttum
            </button>
          </div>
          {cloud.emailVerificationRequired && (
            <p className="cache-reset-note">
              E-posta doğrulaması gerekiyor: gelen kutunuzdaki bağlantıya tıkladıktan sonra giriş
              yapın. Doğrulanmamış hesapla senkronizasyon başlatılmaz.
            </p>
          )}
        </form>
      )}

      {cloud.session && (
        <div className="grid gap-2">
          <div className="github-sync-target-meta tabular-nums">
            <span>
              Hesap: <strong>{cloud.session.email || cloud.session.userId.slice(0, 8)}</strong>
            </span>
            <span aria-hidden="true">·</span>
            <span>{cloud.online ? 'Bağlantı var' : 'Çevrimdışı'}</span>
            <span aria-hidden="true">·</span>
            <span>{describeCloudRound(cloud.counts, cloud.lastSyncAt)}</span>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              className="btn btn-primary btn-sm"
              disabled={cloud.busy || !cloud.online}
              onClick={() => void cloud.syncNow()}
            >
              {cloud.busy ? 'Eşitleniyor…' : 'Şimdi eşitle'}
            </button>
            <button
              type="button"
              className="btn btn-sm"
              disabled={cloud.busy}
              onClick={() => void cloud.signOut()}
            >
              Çıkış yap
            </button>
            {!confirmingDelete ? (
              <button
                type="button"
                className="btn btn-sm"
                disabled={cloud.busy}
                onClick={() => setConfirmingDelete(true)}
              >
                Hesabı sil…
              </button>
            ) : (
              <span className="flex flex-wrap items-center gap-2 text-xs">
                <strong>Bulut hesabı ve bulut verileri silinsin mi? Yerel veriler kalır.</strong>
                <button
                  type="button"
                  className="btn btn-sm"
                  disabled={cloud.busy}
                  onClick={() => void cloud.deleteAccount().then(() => setConfirmingDelete(false))}
                >
                  Evet, sil
                </button>
                <button
                  type="button"
                  className="btn btn-sm"
                  disabled={cloud.busy}
                  onClick={() => setConfirmingDelete(false)}
                >
                  Vazgeç
                </button>
              </span>
            )}
          </div>

          {cloud.conflicts.length > 0 && (
            <div className="github-sync-confirm-box" role="alert">
              <div className="github-sync-confirm-title">
                Çakışan kayıtlar ({cloud.conflicts.length})
              </div>
              <p className="github-sync-confirm-desc">
                Aynı kayıt iki cihazda farklı değişti. Otomatik seçim yapılmaz; her kayıt için hangi
                sürümün korunacağını seçin.
              </p>
              <ul className="grid gap-2">
                {cloud.conflicts.map((conflict) => (
                  <li key={conflict.id} className="rounded border p-2 text-xs tabular-nums">
                    <div>
                      <strong>{conflict.id}</strong>
                      {conflict.reason === 'deleted-remotely-but-edited-locally'
                        ? ' · Diğer cihazda silinmiş, bu cihazda düzenlenmiş'
                        : ' · İki cihazda da değiştirilmiş'}
                    </div>
                    <div className="mt-1 flex flex-wrap gap-2">
                      <button
                        type="button"
                        className="btn btn-sm"
                        disabled={cloud.busy}
                        onClick={() => void cloud.resolve(conflict.id, 'keep-local')}
                      >
                        Bu cihazdaki sürümü koru
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm"
                        disabled={cloud.busy}
                        onClick={() => void cloud.resolve(conflict.id, 'use-remote')}
                      >
                        Sunucudaki sürümü kullan
                      </button>
                    </div>
                  </li>
                ))}
              </ul>
            </div>
          )}

          {cloud.pending && (
            <p className="cache-reset-note">
              Gönderilmemiş değişiklikler var.{" "}
              {cloud.online
                ? 'Bağlantı sağlandığında otomatik olarak yeniden denenecek.'
                : 'İnternet bağlantısı gelince otomatik olarak gönderilecek.'}
            </p>
          )}
        </div>
      )}

      <div className="grid gap-2">
        <strong className="profile-tools-heading">Sunucu adresi (Android/web kurulumu)</strong>
        <p className="provider-message">
          Masaüstü ve tarayıcı sürümünde istekler aynı origin&apos;e gider. APK içinde TMDB ve
          bulut çağrıları için sunucu adresi gerekir; adres cihazda saklanır ve derlemeyi
          yeniden yapmayı gerektirmez.
        </p>
        <div className="github-sync-target-meta tabular-nums">
          <span>
            Etkin sunucu: <strong>{activeOrigin || 'aynı origin (göreli /api)'}</strong>
          </span>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <input
            type="url"
            className="min-w-[16rem] flex-1 rounded border px-2 py-1 text-sm"
            placeholder="https://sunucu-ornegi.example"
            value={serverInput}
            onChange={(event) => setServerInput(event.target.value)}
          />
          <button
            type="button"
            className="btn btn-sm"
            onClick={() => {
              const result = storeApiOrigin(
                typeof localStorage === 'undefined' ? null : localStorage,
                serverInput
              );
              setServerMessage(
                result.ok
                  ? result.origin
                    ? `Sunucu adresi kaydedildi: ${result.origin}. Uygulamayı yeniden açın.`
                    : 'Sunucu adresi temizlendi. Uygulamayı yeniden açın.'
                  : result.error || 'Sunucu adresi kaydedilemedi.'
              );
            }}
          >
            Kaydet
          </button>
          <button
            type="button"
            className="btn btn-sm"
            onClick={() => {
              setServerInput('');
              const result = storeApiOrigin(
                typeof localStorage === 'undefined' ? null : localStorage,
                ''
              );
              setServerMessage(result.ok ? 'Sunucu adresi temizlendi.' : 'Temizlenemedi.');
            }}
          >
            Temizle
          </button>
        </div>
        {serverMessage && (
          <p className="cache-reset-note" role="status">
            {serverMessage}
          </p>
        )}
      </div>

      <p className="cache-reset-note">
        Bulut hesabı isteğe bağlıdır: çevrimdışı kullanım ve dosya yedekleri (JSON/CSV/Excel)
        bulut olmadan da çalışır. Silinen kayıtlar tombstone ile işaretlenir ve diğer cihazlarda
        kendiliğinden geri gelmez.
      </p>
    </div>
  );
};
