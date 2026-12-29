/**
 * Aşama 7 — Bulut senkronizasyonu: sağlayıcıdan bağımsız sözleşmeler.
 *
 * Bu katman hiçbir sağlayıcıya (Supabase, vb.) bağlı değildir; sağlayıcı
 * adaptörü yalnızca `CloudGateway` arayüzünü uygular. Böylece bulut deposu
 * değiştirildiğinde senkronizasyon ve çakışma mantığı yeniden yazılmaz.
 */

/** Bulut kaydının ait olduğu veri türü. */
export type CloudRecordKind = 'profile' | 'item';

/**
 * Tek bir bulut kaydı. `id` deterministiktir (`<profileId>:<kind>:<key>`),
 * bu sayede aynı kayıt iki cihazda da aynı kimliği taşır ve sunucuda
 * `on_conflict=user_id,id` ile idempotent yazılır.
 */
export interface CloudRecord {
  /** Determinist anahtar: `${profileId}:${kind}:${key}` */
  readonly id: string;
  readonly profileId: string;
  readonly kind: CloudRecordKind;
  /** Medya anahtarı (item) veya `'preferences'` (profil). */
  readonly key: string;
  /** İçerik değiştiğinde artan sürüm; cihazdan bağımsız. */
  readonly revision: number;
  /** Son yazma zamanı (ISO-8601, UTC). */
  readonly updatedAt: string;
  /** Silme işareti (tombstone). Dolu ise kayıt "silinmiş" sayılır. */
  readonly deletedAt?: string | null;
  /** Yazmayı yapan cihaz; çakışma raporunda kullanıcıya gösterilir. */
  readonly deviceId: string;
  /** Kaydın kendisi; silinmiş kayıtlarda `null`. */
  readonly payload: Record<string, unknown> | null;
}

export interface CloudSession {
  readonly userId: string;
  readonly email: string | null;
  readonly accessToken: string;
  /** Epoch ms. */
  readonly expiresAt: number;
  readonly refreshToken: string;
}

export interface AuthResult {
  readonly session: CloudSession;
  /** E-posta doğrulaması gerekiyorsa kullanıcıya gösterilecek bilgi. */
  readonly emailVerificationRequired: boolean;
}

/**
 * Kayıt sonucu: e-posta onayı açıkken sunucu oturum döndürmez, bu yüzden
 * `session` null olabilir ve kullanıcıya "e-postanı doğrula" bilgisi verilir.
 */
export interface SignUpResult {
  readonly session: CloudSession | null;
  readonly emailVerificationRequired: boolean;
}

export interface CloudAuthGateway {
  signUpWithPassword(email: string, password: string): Promise<SignUpResult>;
  signInWithPassword(email: string, password: string): Promise<AuthResult>;
  refreshSession(refreshToken: string): Promise<CloudSession>;
  signOut(accessToken: string): Promise<void>;
  requestPasswordReset(email: string): Promise<void>;
}

export type SyncConflictReason =
  | 'both-modified'
  | 'deleted-remotely-but-edited-locally'
  | 'revision-mismatch';

/** Kullanıcıya gösterilecek çakışma; sessiz veri kaybı yerine karar noktası. */
export interface SyncConflict {
  readonly id: string;
  readonly reason: SyncConflictReason;
  readonly local: CloudRecord | null;
  readonly remote: CloudRecord;
}

/** Sunucunun iyimser yazma yanıtı. */
export interface CloudPushResult {
  readonly acceptedIds: readonly string[];
  readonly conflicts: readonly SyncConflict[];
}

export interface CloudDataGateway {
  /** Sunucudaki tüm kayıtlar (RLS ile yalnızca oturum sahibinin satırları). */
  pullRecords(session: CloudSession): Promise<CloudRecord[]>;
  /**
   * Kayıtları iyimser eşzamanlılıkla yazar. `expectedRevisions` her kayıt
   * için istemcinin gördüğü sunucu sürümüdür (0 yeni kayıt). Sunucu sürümü
   * uyuşmazsa yazım reddedilir ve güncel sunucu kaydı çakışma olarak döner.
   */
  pushRecords(
    session: CloudSession,
    records: readonly CloudRecord[],
    expectedRevisions?: Readonly<Record<string, number>>
  ): Promise<CloudPushResult | void>;
  /** Hesabı ve tüm bulut verisini siler (kullanıcı talebiyle). */
  deleteAccount(session: CloudSession): Promise<void>;
}

export type CloudGateway = CloudAuthGateway & CloudDataGateway;

export interface SyncPlan {
  /** Yerelde uygulanacak sunucu kayıtları. */
  readonly pull: CloudRecord[];
  /** Sunucuya gönderilecek yerel kayıtlar. */
  readonly push: CloudRecord[];
  /** Otomatik çözülmeyen çakışmalar. */
  readonly conflicts: SyncConflict[];
  readonly stats: {
    readonly localCount: number;
    readonly remoteCount: number;
    readonly unchanged: number;
    readonly pulled: number;
    readonly pushed: number;
    readonly conflicts: number;
  };
}

export interface SyncRunReport {
  readonly ok: boolean;
  readonly pulled: number;
  readonly pushed: number;
  readonly conflicts: SyncConflict[];
  readonly retryable: boolean;
  readonly error?: string;
}
