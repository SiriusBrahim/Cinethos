/**
 * Aşama 7.1 — Senkronizasyon durumunun kullanıcıya gösterimi (saf fonksiyon).
 *
 * Arayüz tek bir durum satırı gösterir: yapılandırma yok, oturum yok,
 * eşitleniyor, çevrimdışı, bekleyen değişiklik, çakışma veya hata. Metinler
 * burada üretilir; bileşen yalnızca gösterir.
 */

export type CloudStatusKind =
  | 'not-configured'
  | 'signed-out'
  | 'syncing'
  | 'conflicts'
  | 'offline'
  | 'pending'
  | 'error'
  | 'idle';

export interface CloudStatusInput {
  readonly configured: boolean;
  readonly signedIn: boolean;
  readonly busy: boolean;
  readonly online: boolean;
  readonly pending: boolean;
  readonly conflicts: number;
  readonly lastSyncAt: string | null;
  readonly error?: string | null;
}

export interface CloudStatusView {
  readonly kind: CloudStatusKind;
  readonly headline: string;
  readonly detail: string;
  /** Arayüzün durum rengi (CSS sınıfı ile eşleşir). */
  readonly tone: 'neutral' | 'info' | 'success' | 'warning' | 'danger';
}

function formatTimestamp(iso: string | null): string {
  if (!iso) return 'henüz yok';
  const cleaned = iso.slice(0, 19).replace('T', ' ');
  return cleaned || 'henüz yok';
}

export function deriveCloudStatus(input: CloudStatusInput): CloudStatusView {
  if (!input.configured) {
    return {
      kind: 'not-configured',
      headline: 'Bulut bağlantısı yapılandırılmadı',
      detail:
        'VITE_CLOUD_URL ve VITE_CLOUD_ANON_KEY tanımlanmadan hesap ve senkronizasyon kapalı kalır. Yerel kullanım ve dosya yedekleri etkilenmez.',
      tone: 'neutral',
    };
  }
  if (!input.signedIn) {
    return {
      kind: 'signed-out',
      headline: 'Bulut hesabına giriş yapılmadı',
      detail: 'Giriş yaptığınızda verileriniz hesabınıza bağlanır ve cihazlar arasında eşitlenir.',
      tone: 'neutral',
    };
  }
  if (input.busy) {
    return {
      kind: 'syncing',
      headline: 'Eşitleniyor…',
      detail: 'Yerel ve bulut kayıtları karşılaştırılıyor; silinen kayıtlar geri getirilmez.',
      tone: 'info',
    };
  }
  if (input.conflicts > 0) {
    return {
      kind: 'conflicts',
      headline: `${input.conflicts} çakışma karar bekliyor`,
      detail:
        'Aynı kayıt iki cihazda farklı değişti. Otomatik seçim yapılmaz; aşağıdan hangi sürümün korunacağını seçin.',
      tone: 'warning',
    };
  }
  if (!input.online) {
    return {
      kind: 'offline',
      headline: 'Çevrimdışı — değişiklikler yerelde',
      detail: input.pending
        ? 'Bağlantı gelince bekleyen değişiklikler otomatik gönderilecek.'
        : 'Uygulama çevrimdışı çalışmaya devam eder; bağlantı gelince eşitlenir.',
      tone: 'warning',
    };
  }
  if (input.pending) {
    return {
      kind: 'pending',
      headline: 'Gönderilmeyi bekleyen değişiklikler var',
      detail: 'Son tur tamamlanmadı. "Şimdi eşitle" ile yeniden deneyin.',
      tone: 'warning',
    };
  }
  if (input.error) {
    return {
      kind: 'error',
      headline: 'Son eşitleme başarısız',
      detail: input.error,
      tone: 'danger',
    };
  }
  return {
    kind: 'idle',
    headline: 'Eşitlendi',
    detail: `Son başarılı eşitleme: ${formatTimestamp(input.lastSyncAt)}.`,
    tone: 'success',
  };
}

/** Kısa sayaç satırı: "3 gönderildi · 2 alındı · 60 sn önce". */
export function describeCloudRound(
  counts: { readonly pulled: number; readonly pushed: number } | null,
  lastSyncAt: string | null
): string {
  const pulled = counts?.pulled ?? 0;
  const pushed = counts?.pushed ?? 0;
  const when = lastSyncAt ? `son eşitleme ${formatTimestamp(lastSyncAt)}` : 'henüz eşitlenmedi';
  return `${pushed} gönderildi · ${pulled} alındı · ${when}`;
}
