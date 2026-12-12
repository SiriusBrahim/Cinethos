# Android_final — Aşama 0 devamı: Supabase migration, CAS, outbox ve build kapıları

**Tarih:** 12 Aralık 2026  
**Durum:** Tasarım/inceleme belgesi; SQL çalıştırılmadı, Android kodu veya CI değiştirilmedi.  
**Kapsam:** Tek yerel profil + hesap başına tek bulut profil; native Kotlin/Compose; Room local-first. Çok profilli yedek/bulut dönüştürme kapsam dışıdır.

## 1. Mevcut dal ile hedef native mimari arasındaki fark

Salt okunur GitHub incelemesinde `Android_final` dalındaki:
- `android/app/build.gradle` Capacitor Android plugin, `:capacitor-android` ve Cordova plugin bağımlılıklarını kullanıyor.
- `android/settings.gradle` Capacitor settings ve Cordova modülünü dahil ediyor.
- `android/variables.gradle` minSdk 23 / compileSdk 35 / targetSdk 35 tanımlıyor.
- `AndroidManifest.xml` `allowBackup=true` ve Capacitor Activity düzenini taşıyor.
- `.github/workflows/android.yml` Node kuruyor, web build + `npx cap sync android` çalıştırıyor; native Kotlin/Compose build doğrulaması değildir.
- Bu iş akışı push için `main, master` dallarını hedefliyor; `Android_final` push'u tetiklemiyor.

Buna karşılık `ANDROID_NATIVE` referans dalında Kotlin/Compose, Room, WorkManager, Java 21 ve TMDB anahtarını APK'ya koymayan native build taslağı bulunuyor. Native referansın gözlenen sürümleri: AGP 8.7.2, Kotlin 2.0.21, Gradle 8.11.1, minSdk 23, compileSdk/targetSdk 35, Compose BOM 2024.12.01, Room 2.6.1, DataStore 1.1.1, WorkManager 2.10.0, Java/JVM 21 ve core library desugaring. Bu yalnızca referans dalın envanteridir; Android_final'e aktarılmış veya derlenmiş sayılmaz.

**Kapı:** Android_final için gerçek native build pipeline ancak native kaynaklar bu dala kullanıcı onayıyla alındıktan sonra yazılmalı. Pipeline yalnız `:app:assembleDebug`, lint, unit/Robolectric, Room migration/backup testleri ve gerekiyorsa emulator smoke test çalıştırmalı; `npm` veya Capacitor sync adımı içermemeli. Workflow push filtresinde Android_final açıkça yer almalı; PR event tüm hedef dalları doğrulamalı.

## 2. Mevcut Supabase şemasından composite primary key'e upgrade

Mevcut `master/supabase/schema.sql` tablosu:
- `id text primary key` (global, kullanıcılar arası ortak ID çakışmasını engeller),
- `user_id uuid not null`,
- `revision integer`,
- `updated_at`, `deleted_at`, `device_id`, `payload`
alanlarını içeriyor. `change_seq` yok. Mevcut web istemcisi `on_conflict=id` kullanıyor ve blind upsert yapıyor.

Hedef:
- `PRIMARY KEY (user_id, id)`,
- `revision bigint`,
- server sequence tabanlı `change_seq bigint`,
- `UNIQUE (user_id, profile_id, kind, record_key)`,
- `UNIQUE INDEX (user_id) WHERE kind='profile'`,
- canlı satır/tombstone payload CHECK'i.

### 2.1 Zorunlu preflight — herhangi bir DDL'den önce

Migration aşağıdaki sorguların her birinin sıfır satır döndürmesini şart koşmalı; aksi halde durmalı ve elle veri uzlaştırması yapılmalı. Otomatik profil birleştirme veya kayıt silme yoktur.

```sql
-- Mantıksal anahtar tekrarları
select user_id, profile_id, kind, record_key, count(*)
from public.cloud_records
group by user_id, profile_id, kind, record_key
having count(*) > 1;

-- Kullanıcı başına birden fazla profil (hedef invariant ile uyumsuz)
select user_id, count(*)
from public.cloud_records
where kind = 'profile'
group by user_id
having count(*) > 1;

-- Tombstone/live payload tutarsızlığı
select id, user_id
from public.cloud_records
where (deleted_at is null and payload is null)
   or (deleted_at is not null and payload is not null);

-- Eksik/bozuk kimlik ve revision
select id, user_id
from public.cloud_records
where user_id is null or id is null or revision is null or revision < 1;
```

Eski global PK nedeniyle `(user_id,id)` tekrarları bugün zaten mümkün değildir. Buna rağmen preflight, bozuk/elle değiştirilmiş veri ve mantıksal key çakışmalarını yakalamak için gereklidir. Profil tekrarları bulunursa migration otomatik devam etmemelidir.

### 2.2 Kesintili bakım penceresinde migration sırası

1. Eski web istemcisi yazmalarını durdur; tüm istemci sürümlerinin eski `on_conflict=id` davranışını kullanmadığını doğrula. Eski istemciyle yeni composite PK/CAS şeması karışık çalıştırılmamalıdır.
2. Supabase point-in-time backup / geri dönüş noktası al ve geri yükleme prosedürünü doğrula.
3. Preflight sorgularını çalıştır; sonuçları migration kaydına ekle.
4. `public.cloud_records_change_seq` sequence oluştur; `change_seq` kolonunu `nextval` default'u ile ekle. Mevcut satırların sequence değerlerini üret ve sequence'i maksimum değerin üzerine `setval` ile konumlandır.
5. `revision` kolonunu `bigint`'e dönüştür.
6. Mevcut PK constraint adını `pg_constraint` üzerinden doğrula; eski global PK constraint'ini kaldır ve `PRIMARY KEY (user_id,id)` ekle.
7. Mantıksal unique constraint, partial unique profile index, CHECK constraint ve `(user_id,change_seq)` indeksini ekle.
8. RLS + FORCE RLS ve SELECT policy'yi yeniden doğrula. İstemciye doğrudan INSERT/UPDATE/DELETE grant verme.
9. CAS RPC fonksiyonunu, grant/revoke'ları ve testlerini aynı release setinde uygula.
10. Commit sonrası PostgREST schema cache yenile: `NOTIFY pgrst, 'reload schema';`. API üzerinden composite key metadata'sının yenilendiğini doğrula.
11. İki farklı Auth kullanıcısı, aynı `id`, CAS yarışları ve sayfalı pull testleri geçmeden trafiği açma.

Sequence için örnek iskelet:

```sql
create sequence if not exists public.cloud_records_change_seq;

alter table public.cloud_records
  add column if not exists change_seq bigint;

update public.cloud_records
set change_seq = nextval('public.cloud_records_change_seq')
where change_seq is null;

select setval(
  'public.cloud_records_change_seq',
  greatest(coalesce((select max(change_seq) from public.cloud_records), 0), 1),
  true
);

alter table public.cloud_records
  alter column change_seq set default nextval('public.cloud_records_change_seq'),
  alter column change_seq set not null,
  alter column revision type bigint;
```

Bu parça tek başına migration değildir; PK/constraint dönüşümü ve bakım kilidiyle tek kontrollü migration transaction'ına alınmalıdır. Büyük tabloda uzun `ACCESS EXCLUSIVE` kilitleri ve index build süresi ölçülmelidir.

### 2.3 Rollback koşulları

- Rollback, yeni şemayla yazma başlamadan önce en güvenlidir: eski PK geri eklenir, yeni kolon/sequence/constraint'ler kaldırılır.
- Composite PK aktifken farklı kullanıcılar aynı `id` ile kayıt oluşturmuş olabilir. Eski global PK'ye dönmeden önce aşağıdaki kontrol sıfır satır vermelidir:

```sql
select id, count(distinct user_id)
from public.cloud_records
group by id
having count(distinct user_id) > 1;
```

- Sonuç varsa global PK'ye rollback yapılamaz; kullanıcı verisini silerek çözüm üretme. Önce yedekten geri dönüş veya kontrollü forward-fix kararı gerekir.
- CAS ile revision artırıldıktan sonra eski istemcinin blind upsert'ine dönmek veri kaybı riski doğurur. Şema rollback'i, uygulama sürümü rollback'iyle aynı şey değildir.
- Migration öncesi snapshot ve doğrulanmış restore yoksa üretim migration'ı başlatılmamalıdır.

## 3. CAS RPC — dar yetkili yazma sözleşmesi

İstemci `user_id`, `updated_at`, `change_seq` göndermez. Fonksiyon `auth.uid()` ile kimliği alır; null kimliği reddeder. RPC girdileri: `id, profile_id, kind, record_key, expected_revision, payload, deleted, device_id`.

Kurallar:
- Yeni kayıt: `expected_revision IS NULL`; revision 1.
- Güncelleme/silme: yalnız beklenen revision ile atomik UPDATE; revision +1.
- `updated_at=clock_timestamp()` ve `change_seq=nextval(...)` sunucuda atanır.
- Item yazımı için aynı `user_id/profile_id` altında canlı profile kaydı bulunmalı.
- Profile kaydı yalnız bir defa oluşturulabilir; ikinci profile unique constraint ve RPC doğrulamasıyla reddedilir.
- Tombstone için payload NULL; canlı kayıt için payload NOT NULL.
- Revision eşleşmezse `conflict` ve mevcut remote row/revision döner. Otomatik LWW yok.
- Idempotency key veya eşdeğer request fingerprint tasarlanmalı; aynı network retry ikinci bir mantıksal yazma üretmemeli.

**Güvenlik tercihi:** RPC için SECURITY DEFINER gerekebilir; tablo yazma grant'leri istemciden kaldırıldığı için invoker fonksiyon tabloya yazamaz. SECURITY DEFINER fonksiyonunun sahibi migration sırasında açıkça seçilmeli (tercihen yalnız bu fonksiyon için kullanılan, login olmayan, minimum yetkili owner); varsayılan `postgres` sahibi otomatik kabul edilmemeli. FORCE RLS, tablo sahibi davranışını tek başına güvenli kılmaz; superuser/BYPASSRLS rolleri RLS'i aşabilir. Bu nedenle fonksiyon içindeki her SELECT/UPDATE/INSERT'te `user_id = auth.uid()` zorunludur. `search_path = ''`, tüm tablo/sequence/fonksiyon referansları tam nitelikli, dynamic SQL yok, `auth.uid() IS NULL` fail-closed olmalı. `EXECUTE` önce PUBLIC/anon/authenticated'dan revoke edilmeli, sonra yalnız authenticated'a grant edilmeli. Fonksiyon owner'ının RLS/grant davranışı staging'de iki kullanıcı JWT'siyle test edilmeden prod'a alınmamalı.

Aşağıdaki SQL yalnızca imza ve kontrol akışı taslağıdır; doğrudan çalıştırılabilir migration değildir:

```sql
create or replace function public.apply_cloud_record_cas(
  p_id text,
  p_profile_id text,
  p_kind text,
  p_record_key text,
  p_expected_revision bigint,
  p_payload jsonb,
  p_deleted boolean,
  p_device_id text
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_row public.cloud_records%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = '28000';
  end if;

  if p_kind not in ('profile', 'item')
     or p_id is null or p_profile_id is null
     or p_record_key is null or p_device_id is null then
    raise exception 'invalid_record' using errcode = '22023';
  end if;

  if (p_deleted and p_payload is not null)
     or (not p_deleted and p_payload is null) then
    raise exception 'invalid_tombstone_payload' using errcode = '22023';
  end if;

  if p_kind = 'item' and not exists (
    select 1 from public.cloud_records p
    where p.user_id = v_uid
      and p.profile_id = p_profile_id
      and p.kind = 'profile'
      and p.deleted_at is null
      and p.payload is not null
  ) then
    raise exception 'profile_required' using errcode = '23503';
  end if;

  if p_expected_revision is null then
    insert into public.cloud_records (
      user_id, id, profile_id, kind, record_key, revision,
      updated_at, change_seq, deleted_at, device_id, payload
    ) values (
      v_uid, p_id, p_profile_id, p_kind, p_record_key, 1,
      clock_timestamp(), nextval('public.cloud_records_change_seq'),
      case when p_deleted then clock_timestamp() else null end,
      p_device_id, p_payload
    )
    on conflict do nothing
    returning * into v_row;

    if found then
      return jsonb_build_object('status', 'applied', 'record', to_jsonb(v_row));
    end if;
  else
    update public.cloud_records r
       set revision = r.revision + 1,
           updated_at = clock_timestamp(),
           change_seq = nextval('public.cloud_records_change_seq'),
           deleted_at = case when p_deleted then clock_timestamp() else null end,
           device_id = p_device_id,
           payload = p_payload
     where r.user_id = v_uid
       and r.id = p_id
       and r.profile_id = p_profile_id
       and r.kind = p_kind
       and r.record_key = p_record_key
       and r.revision = p_expected_revision
    returning * into v_row;

    if found then
      return jsonb_build_object('status', 'applied', 'record', to_jsonb(v_row));
    end if;
  end if;

  select r.* into v_row
    from public.cloud_records r
   where r.user_id = v_uid
     and (r.id = p_id or (
       r.profile_id = p_profile_id
       and r.kind = p_kind
       and r.record_key = p_record_key
     ))
   order by r.change_seq desc
   limit 1;

  return jsonb_build_object(
    'status', 'conflict',
    'record', case when v_row.id is null then null else to_jsonb(v_row) end
  );
end;
$$;

-- Owner, schema grants and execute grants are deliberately separate deployment steps.
revoke all on function public.apply_cloud_record_cas(
  text, text, text, text, bigint, jsonb, boolean, text
) from public, anon, authenticated;
grant execute on function public.apply_cloud_record_cas(
  text, text, text, text, bigint, jsonb, boolean, text
) to authenticated;
```

**Önemli eksikler tamamlanmadan bu taslak kabul edilmez:** profile insert yalnız `record_key='profile'` ve `id/profile_id` tutarlılığını doğrulamalı; profile tombstone/delete engellenmeli; unique logical key çakışmasında doğru mevcut satır dönmeli; eşzamanlı insert yarışları ve aynı request retry idempotency'si çözülmeli; fonksiyon owner/sequence/table grants kesinleştirilmeli. Yukarıdaki iskelet bu nedenle uygulanabilir final SQL değildir.

### 3.1 pgTAP / SQL kabul testleri

Ayrı test DB'de en az şu kontroller olmalı:
1. anon RPC execute ve tablo SELECT reddedilir.
2. Auth A kendi profile/item kaydını oluşturur; Auth B aynı `id` ile bağımsız satır oluşturabilir.
3. A, B'nin kaydını SELECT edemez; B'nin user_id'sini parametre olarak gönderme yolu yoktur.
4. A'nın item'i başka profile_id altında insert edilemez; profile satırı olmadan item insert reddedilir.
5. Aynı kullanıcı ikinci profile satırı oluşturamaz.
6. Aynı expected_revision ile iki paralel yazmada yalnız biri applied, diğeri conflict olur.
7. Eski revision retry mevcut veriyi ezmez.
8. Silme/düzenleme yarışı conflict üretir; tombstone payload NULL'dır.
9. Clock skew sonucu değiştirmez; sıralama revision/change_seq ile yapılır.
10. Fonksiyon sahibi ve authenticated çağrısı FORCE RLS altında test edilir; çapraz kullanıcı satırına update/delete sıfır etki yapar.
11. SQLSTATE/JSON response şekli client contract fixture'larıyla eşleşir.

## 4. Room outbox ve sync checkpoint modeli

Bu model Room şema artışı için taslaktır; mevcut native Room v2 üzerinde henüz migration yazılmadı.

### 4.1 Önerilen tablolar

**SyncOutboxEntity**
- `operationId: UUID PRIMARY KEY`
- `profileId`
- `accountSubject: String?` (Supabase `auth.uid()`; token değil)
- `recordKind`, `recordKey`, `operation` (UPSERT/TOMBSTONE)
- `baseRevision: Long?`, `payloadJson`
- `idempotencyKey: UUID UNIQUE`
- `state`: PENDING / IN_FLIGHT / RETRY_WAIT / CONFLICT / BLOCKED
- `attemptCount`, `nextAttemptAt`, `leaseUntil`
- `lastErrorCode`, `createdAt`, `updatedAt`

**SyncCursorEntity**
- Composite key: `(accountSubject, profileId)`
- `lastAppliedChangeSeq: Long`
- `initialSyncHighWater: Long?`
- `initialSyncInProgress: Boolean`
- `updatedAt`

**RemoteRevisionEntity** (alternatif: kayıt entity'sinin typed kolonları)
- `profileId, recordKind, recordKey` composite key
- `remoteRevision`, `remoteChangeSeq`, `remoteUpdatedAt`, `remoteDeletedAt`
- yerel payload ve remote revision birbirinden ayrılmalı; cloud metadata kaybolmamalı.

### 4.2 Transaction kuralları

- Kullanıcı değişikliği: Room transaction içinde domain kaydı + outbox operation aynı anda yazılır. Biri başarısızsa ikisi de rollback.
- Worker kayıtları kısa bir transaction ile IN_FLIGHT lease alır; ağ çağrısı Room transaction dışında yapılır.
- CAS applied cevabı geldikten sonra Room transaction içinde revision metadata güncellenir ve yalnız aynı operationId/idempotencyKey satırı tamamlanır.
- Conflict durumunda outbox korunur; UI çözüm bekleyen çakışma gösterir. Conflict verisi kullanıcı kararı olmadan ezilmez.
- Pull sayfası: remote kayıtları, tombstone'ları ve `lastAppliedChangeSeq` aynı Room transaction içinde uygulanır. Transaction rollback olursa cursor da ilerlemez.
- İlk pull için sabit high-water mark alınır; sayfalar `change_seq <= highWater` ile tamamlanır. Ardından high-water cursor kaydedilir; arada oluşan yeni sequence'ler sonraki incremental turda alınır.
- Push ve pull aynı anda aynı logical record üzerinde çalışırsa repository tek kayıt için sıralı kilit/serial queue kullanmalı.

### 4.3 Worker ve retry

- WorkManager unique work: profile/account başına tek sync chain; paralel worker aynı outbox satırını işleyemez.
- IN_FLIGHT lease süresi dolarsa worker yeniden PENDING yapabilir; CAS/idempotency duplicate network request'i güvenli kılar.
- Ağ yok / timeout / 429 / 5xx: exponential backoff + jitter; Retry-After varsa öncelikli.
- 401: bir kez session refresh; başarısızsa AUTH_REQUIRED ve kullanıcı girişi.
- 403/RLS/schema/validation: otomatik sonsuz retry yok; BLOCKED ve tanı kodu.
- Conflict: CONFLICT; kullanıcı çözmeden push edilmez.
- Logout: worker durur; Room/outbox silinmez. Başka hesaba otomatik yeniden bağlanmaz.
- Hesap A outbox'ı hesap B oturumundayken gönderilemez. AccountSubject eşleşmesi yoksa BLOCKED/WAITING_FOR_ACCOUNT.
- Token, e-posta, payload veya kişisel veri loglanmaz.

### 4.4 Room migration ve test

Room version 2 → 3 (veya o tarihteki güncel schema) migration'ı non-destructive olmalı; outbox/cursor/revision tabloları eklenmeli. Mevcut SavedItem satırları için remote revision varsayımı otomatik uydurulmamalı; ilk hesap bağlantısında remote eşleştirme/pull/push planı belirlenmeli.

Testler: atomik domain+outbox; duplicate enqueue; process death IN_FLIGHT lease recovery; same account only; account switch; pull page interruption; Room write failure checkpoint rollback; tombstone replay; CAS conflict; retry/backoff; logout local data retention; WorkManager unique chain.

## 5. SDK, token storage ve sürüm uyumluluğu

Supabase Kotlin quickstart örneği Kotlin 2.2.21 + supabase-kt BOM 3.5.0 + Ktor 3.0.3 gösterse de bu örnek en yeni sürüm anlamına gelmez. 12 Aralık 2026 tarihinde GitHub changelog/release envanterinde 3.9.0 en yeni stable sürüm, 4.0.0 ise prerelease olarak listeleniyor. Kurulum belgesi Android min SDK 26 notu veriyor; daha düşük API için core library desugaring gerektiğini belirtiyor. Native referansta desugaring açık ve minSdk 23. Bu nedenle başlangıç adayı 3.9.0 stable olarak güncellendi; minSdk 23'ü otomatik yükseltme kararı verilmedi. Kesin kombinasyon dependency resolution ve API 23/24/25 testleri geçmeden kilitlenmeyecek.

Aday başlangıç matrisi (kilitlenmiş karar değildir):
- Kotlin/Kotlin Compose/Serialization plugin: 2.2.21 (aday; mevcut native referans 2.0.21)
- AGP: 8.7.2 ve Gradle wrapper 8.11.1 (referans değer; 3.9.0 ile birlikte yeniden doğrulanmalı)
- JDK: 21
- supabase-kt: 3.9.0 stable adayı; yalnız auth-kt + postgrest-kt
- Ktor: 3.x Android engine; 3.0.3 quickstart örneği, kesin sürüm 3.9.0 dependency metadata ile çözülecek
- minSdk 23 + core library desugaring açık; API 23/24/25 doğrulaması zorunlu

Kotlin resmi uyumluluk tablosunda KGP 2.2.20–2.2.21 için Gradle 8.14'e ve AGP 8.11.1'e kadar destek aralığı listeleniyor; bu aday kombinasyonun AGP/Gradle tarafı bu aralıkta kalıyor. Bununla birlikte kesin sürüm seçimi clean CI build, dependency resolution, minSdk cihaz testleri ve auth persistence PoC geçmeden yapılmayacak.

**Token saklama kararı:**
- Android Keystore API 23'te mevcut; AES/GCM/NoPadding anahtarı AndroidKeyStore içinde non-exportable üretilip refresh token ciphertext'i + IV DataStore'da tutulabilir.
- Access token yalnız bellekte tutulmalı; refresh token şifreli saklanmalı.
- `EncryptedSharedPreferences` ve Security Crypto `MasterKey` API'leri deprecated; yeni tasarımın varsayılanı yapılmamalı.
- Supabase Auth SDK'nın session storage/custom storage arayüzüne Keystore-backed adapter bağlanabildiği küçük bir PoC ile doğrulanmalı. SDK varsayılanı düz metin kalıcı saklama yapıyorsa doğrudan kullanılmamalı.
- Keystore anahtarı kayıp/invalidated ise token'ı kurtarmaya çalışma; güvenli biçimde session temizle ve yeniden giriş iste. Room verisini koru.
- Token depolaması Android Auto Backup dışında tutulmalı; ciphertext'in anahtarsız başka cihaza restore edilmesi geçersiz session üretir.

## 6. CI, signing, applicationId ve upgrade

- Native referans `applicationId=app.cinethos.mobile`; Android_final mevcut Capacitor build dosyasında da aynı applicationId görülüyor. Aynı ID tek başına upgrade uyumluluğunu kanıtlamaz.
- Android update için applicationId + imza sertifikası + versionCode monoton artışı gerekir. Eski dağıtılan APK'nın signing certificate SHA-256 parmak izi ve versionCode geçmişi doğrulanmadan release/upgrade garantisi verilmemeli.
- Native referans CI JDK 21 ve Android platform/build-tools 35 kullanıyor; kalıcı test signing key secret'ları opsiyonel. Secret yoksa ephemeral debug key ile üretilen APK'nın önceki kurulum üzerine update edilemeyeceği workflow'da belirtilmiş.
- Native workflow `ANDROID_NATIVE` dalını tetikliyor ama `Android_final` dalını değil; ayrıca `contents: write` izni gereksinimi yeniden incelenmeli ve mümkünse read-only yapılmalı.
- Release signing konfigürasyonu, Play App Signing sahipliği, upload key ve key rotation ayrı doğrulanmalı. Keystore veya şifre depoda/loglarda olmamalı.
- CI en az native assemble, lint, unit/Robolectric, Room migration tests, APK identity/signature, secret scan ve test artifact içermeli. Gerçek cihaz/upgrade testleri CI build'inden ayrı kabul kapısıdır.
- Kullanıcı önceki kritik gerçek cihaz hatası nedeniyle uninstall/clear data/reinstall, yeni profil veya veri yazma deneyi yapılmaması talimatını verdi; bu A0 denetiminde bu testler yapılmayacaktır.

## 7. A0 tasarım çıktısı ve sonraki doğrulama kapıları

**A0 kapsamında tamamlanan dokümantasyon:**
- [x] Android_final ile native hedef arasındaki Capacitor/CI çelişkisi ve tamamen native Kotlin/Compose hedefi belgelendi.
- [x] Eski global PK → composite PK upgrade, preflight, rollback ve PostgREST schema reload için migration taslağı hazırlandı.
- [x] CAS RPC imza/güvenlik sözleşmesi, riskleri ve SQL test matrisi tanımlandı; final SQL'in staging'de çalıştırılmadığı açıkça kaydedildi.
- [x] Room outbox/cursor/revision state modeli ve transaction/retry kuralları tasarlandı.
- [x] Supabase/Ktor/Gradle/JDK aday matrisi ve minSdk/desugaring değerlendirmesi belgelendi.
- [x] Keystore token storage tasarlandı; SessionManager/Keystore PoC'nin A2 işi olduğu ayrıldı.
- [x] CI/signing/applicationId/upgrade kapıları belgelendi.
- [x] Supabase Free genel kota ve offline-first etkisi belgelendi; gerçek proje dashboard ölçümü yapılmadı.

**A0 dışına bırakılan uygulama/kanıt işleri:**
- [ ] **A1:** Kotlin/Compose proje iskeleti ve native Gradle/CI clean build/lint.
- [ ] **A2:** CAS RPC final SQL, owner/grant/idempotency, staging migration ve pgTAP güvenlik testleri.
- [ ] **A2:** supabase-kt Auth SessionManager + Keystore PoC ve API 23–25 uyumluluk doğrulaması.
- [ ] **A2 / yayın öncesi:** Gerçek Supabase dashboard kota ölçümü ve kullanıcı hacmine göre egress tahmini.
- [ ] **Yayın öncesi, koşullu:** Eski production dağıtımı güncellenecekse imza sertifikası SHA-256 ve versionCode geçmişi; kanıt bulunamazsa ayrı applicationId/temiz kurulum kararı.

**Bu belgede/committe:** yalnızca Android_final/docs içindeki mevcut dokümanlar düzenlenir. Uygulama kodu, başka dal, PR, release signing veya canlı Supabase değişikliği yapılmaz.

## 8. Doğrulanan resmî teknik kaynaklar

- Supabase Android Kotlin quickstart (Kotlin 2.2.21 / supabase-kt 3.5.0 / Ktor 3.0.3 örneği): https://supabase.com/docs/guides/getting-started/quickstarts/kotlin
- Supabase Kotlin installation (Android min SDK 26 notu, lower API için desugaring, supabase-kt 3.x ve Ktor 3): https://supabase.com/docs/reference/kotlin/installing
- supabase-kt 3.x → Ktor 3 geçiş notu: https://github.com/supabase/supabase-kt/blob/master/MIGRATION.md
- Kotlin Gradle Plugin / Gradle / AGP uyumluluk tablosu: https://kotlinlang.org/docs/gradle-configure-project.html
- Android Gradle Plugin / Gradle gereksinimleri: https://developer.android.com/build/releases/about-agp
- Android Keystore `KeyGenParameterSpec` ve AES-GCM örneği (API 23): https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec
- EncryptedSharedPreferences deprecated bilgisi: https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences
- Supabase RLS: https://supabase.com/docs/guides/database/postgres/row-level-security
- PostgREST table/view ve upsert referansı: https://docs.postgrest.org/en/stable/references/api/tables_views.html


## 9. A0 devamı — CI, release imzası ve upgrade kanıtı (12 Aralık 2026)

Bu bölüm yalnız ANDROID_NATIVE referans dosyalarının salt okunur incelenmesine ve GitHub Releases envanterine dayanır. Hiçbir dosya Android_final dalına kopyalanmadı.

### 9.1 Referans build kimliği

- Kaynak: ANDROID_NATIVE/android/app/build.gradle.
- namespace ve applicationId: app.cinethos.mobile.
- minSdk 23, targetSdk 35, compileSdk 35; Java source/target ve Kotlin JVM target 21.
- versionCode, GITHUB_RUN_NUMBER değerinden üretiliyor; yerel build'de varsayılan 1. versionName aynı run numarasını 1.0.x biçiminde kullanıyor.
- Bu değerler native referans dalın mevcut yapılandırmasıdır; Android_final için kabul edilmiş final sürüm matrisi değildir.

### 9.2 CI workflow davranışı

- Kaynak: ANDROID_NATIVE/.github/workflows/android.yml.
- Push branch filtresi main, master ve ANDROID_NATIVE; Android_final dahil değil.
- Pull request tetikleyicisi android/**, workflow ve docs/** değişikliklerini kapsıyor.
- Workflow JDK 21 ve Android SDK 35 kurup native :app:assembleDebug, lint ve Robolectric testlerini çalıştırıyor; TMDB kimlik bilgisinin APK'ya girmediğini kontrol ediyor.
- Workflow permissions alanında contents: write var; son aşamada softprops/action-gh-release@v2 ile test prerelease APK yayımlıyor. Bu nedenle yazma izni release yayınlama adımına bağlı. Yeni workflow tasarımında bu izin mümkünse yalnız publish job/step kapsamına daraltılmalı; build/test job'ları read-only kalmalı.
- Kalıcı test debug keystore dört CINETHOS_DEBUG_* secret'ı birlikte sağlanırsa kullanılıyor. Sağlanmazsa ephemeral debug key ile APK üretiliyor; bu APK mevcut kurulumu güncelleme garantisi vermez.

### 9.3 Release envanteri ve imza sonucu

- GitHub Releases API incelemesinde 65 release kaydı bulundu; 65'inin tamamı prerelease android-test-* etiketiyle ve master target'ıyla yayımlanmış. İncelenen listede stable/production release yok.
- Örnek en yeni kayıtlar android-test-516, android-test-515 ve android-test-514; her biri app-debug.apk içeriyor.
- Bu bulgu test APK'larının production imzasını veya Play App Signing sertifikasını kanıtlamaz. Public repository içeriğinden production keystore, SHA-256 signing certificate fingerprint veya gerçek kullanıcı sürümlerinin versionCode geçmişi doğrulanamadı.
- applicationId eşleşmesi tek başına Android update/upgrade uyumluluğu değildir. Upgrade için aynı imza sertifikası/uyumlu signing lineage ve daha yüksek versionCode gerekir.

### 9.4 A0 kararı ve kalan kapı

1. Native build/CI dosyaları referans olarak bağlantı/yol düzeyinde tutulur; Android_final'e kopyalanmaz.
2. Android_final native uygulama kodu için onaylandığında workflow, Capacitor adımları olmadan Kotlin/Compose build/test gereksinimleriyle yeniden tasarlanır. Push branch filtresi Android_final'i kapsar; PR doğrulaması hedef branch bağımsız çalışır.
3. contents: write yalnız prerelease/release yayımlayan ayrı job'a verilir; build ve test işleri read-only kalır.
4. Eski production imza sertifikası ve dağıtım versionCode geçmişi güvenilir kaynaktan elde edilmeden eski uygulama üzerine update garantisi verilmez. Kanıt bulunamazsa ayrı applicationId veya temiz kurulum stratejisi kullanıcı onayıyla seçilir.
5. Kullanıcının cihazında uninstall, clear data, reinstall veya veri yazan upgrade deneyi yapılmaz. Cihaz testleri A0'ı kapatmak için zorunlu değildir; ileride güvenli kabul planında ayrıca ele alınır.

**Referans bağlantıları:**
- https://github.com/SiriusBrahim/Cinethos/blob/ANDROID_NATIVE/android/app/build.gradle
- https://github.com/SiriusBrahim/Cinethos/blob/ANDROID_NATIVE/.github/workflows/android.yml
- https://github.com/SiriusBrahim/Cinethos/releases

**Bu incelemede değiştirilenler:** yalnızca Android_final/docs içindeki bu teknik belge ve yol haritası. Native referans dal, mevcut uygulama kodu, workflow, release, PR ve Supabase projesi değiştirilmedi.

## 10. Supabase Free plan — güncel kota ve offline-first etkisi (12 Aralık 2026)

Resmî Supabase pricing/billing ve platform dokümanları 12 Aralık 2026 tarihinde kontrol edildi. Bu bölüm genel plan limitlerini kaydeder; kullanıcının gerçek projesinin dashboard kullanım ölçümlerini içermez.

### 10.1 Güncel Free plan sınırları

- Ücret: $0/ay.
- En fazla 2 Free proje; 1 hafta hareketsizlikten sonra proje otomatik pause edilebilir.
- Auth: 50.000 aylık aktif kullanıcı (MAU).
- Database size kotası: proje başına 500 MB.
- Fiziksel Free disk: sabit 2 GB, autoscale yok. Disk kullanımının %95 seviyesinde veritabanı read-only moda alınır; disk tamamen dolarsa Postgres durabilir.
- Egress: 5 GB uncached + 5 GB cached egress/ay. Cached egress ayrı kota; genel plan tablosundaki 5 GB database/uncached egress ifadesiyle karıştırılmamalı.
- Storage: 1 GB.
- Edge Functions: 500.000 invocation/ay.
- Realtime: 2 milyon mesaj/ay ve 200 peak bağlantı.
- Otomatik database backup ve Point-in-Time Recovery Free plan içinde yer almıyor.

**Önemli ayrım:** 500 MB database size kotası ile 2 GB fiziksel disk aynı ölçüm değildir. Supabase dokümanı 500 MB database quota'nın tek başına %95 disk read-only tetikleyicisi olmadığını; disk kullanımının ayrı değerlendirildiğini belirtiyor. WAL da fiziksel disk tüketimine eklenir.

### 10.2 Cinethos mimarisine etkisi

1. Room tek gerçek kullanıcı veri kaynağı olmaya devam eder. Supabase kota, pause, auth, ağ veya servis hatası yerel okuma/yazmayı engellemez.
2. Cloud sync yalnız Room outbox üzerinden yapılır. 402, 429, 5xx, timeout, paused project ve kota/şema hataları yerel işlemi geri almaz; uygun retry/blocked durumu ve kullanıcıya anlaşılır senkronizasyon durumu gösterilir.
3. Pull sorguları yalnız gereken kolonları ve sayfaları almalı; tam tablo select ve gereksiz payload transferi egress tüketimini artırır.
4. Katalog görselleri Supabase Storage'a kopyalanmamalı; TMDB/CDN kaynakları ve yerel cache kullanılmalı. Kullanıcı yedeği/kişisel medya yükleme gibi Storage gereksinimleri ayrı kota hesabına tabi olmalı.
5. Tombstone, outbox ve revision metadata büyümesi ölçülmeli. Tombstone retention/compaction politikası veri kurtarma ve cihazların uzun süre offline kalma senaryoları netleşmeden otomatik silme yapmamalı.
6. Free plan otomatik backup/PITR sağlamadığından Supabase yedeği tek kurtarma yöntemi sayılamaz. Kullanıcının yerel JSON export ve uygulama içi yedek akışı korunmalı; migration öncesi manuel backup/restore doğrulaması ayrıca gerekir.
7. 1 hafta hareketsizlik pause davranışı, uzun süre açılmayan geliştirme/test projesinde ilk sync gecikmesi oluşturabilir. Uygulama proje erişilemezliğini veri kaybı olarak göstermemeli; offline kullanım sürmeli.
8. Bu limitler Free planı geliştirme ve erken test için uygun kılar; üretim erişilebilirliği, otomatik yedek ve operasyon garantisi sağlamaz. Trafik ve gerçek dashboard kullanımı ölçülmeden uzun vadeli üretim kararı verilmemeli.

### 10.3 A0 için kalan doğrulama

- [ ] Gerçek Supabase projesinin dashboard'undan database size, egress/cached egress, Storage, MAU ve pause durumunu doğrula; bu denetimde proje hesabına erişilmedi.
- [ ] Beklenen kullanıcı/kütüphane hacmiyle profile/item JSON boyutu, ilk sync ve incremental sync egress tahmini çıkar.
- [ ] Free planı aşan kullanımda yükseltme veya bekleme kararı kullanıcıya bırakılmalı; hiçbir otomatik ücretli plana geçiş yapılmamalı.

**Resmî kaynaklar:**
- https://supabase.com/pricing
- https://supabase.com/docs/guides/platform/billing-on-supabase
- https://supabase.com/docs/guides/platform/database-size
- https://supabase.com/docs/guides/platform/manage-your-usage/egress
- https://supabase.com/kb/faqs/platform/exceed-egress-quota

## 11. supabase-kt Auth session storage — API desteği bulundu, PoC hâlâ gerekli

12 Aralık 2026 tarihli resmî supabase-kt dokümantasyon/release incelemesinde:
- 3.9.0 stable release changelog'da listeleniyor; 4.0.0 prerelease ve farklı Maven group/package geçişi içeriyor. Bu proje için prerelease 4.x seçilmeyecek.
- Auth modülü özel SessionManager arayüzü sunuyor. Resmî troubleshooting dokümanı arayüzün saveSession, loadSession ve deleteSession metotlarından oluştuğunu; Auth config içinden sessionManager olarak verilebildiğini belirtiyor.
- Dolayısıyla Keystore-backed custom SessionManager teknik olarak desteklenen entegrasyon yoludur; varsayılan storage'a mecbur değiliz. Ancak doküman desteği, AndroidKeyStore/DataStore adaptörünün güvenli ve doğru çalıştığını kanıtlamaz.
- Serialization kullanılırsa UserSession serileştirmesinde encodeDefaults=true gerekli; aksi halde default değerli alanlar restore edilen session'da kaybolabilir.
- Custom manager platform katmanında uygulanmalı; refresh token ciphertext + IV Keystore AES-GCM ile korunmalı, access token yalnız bellekte tutulmalı. Logout/session clear Room ve outbox verisini silmemeli.

PoC kabul ölçütleri:
1. supabase-kt 3.9.0 stable ile Kotlin/AGP/Gradle/Ktor dependency resolution clean build geçer.
2. SessionManager save/load/delete akışları process death ve uygulama yeniden başlatma sonrası doğrulanır.
3. encodeDefaults=true ile UserSession round-trip fixture testi geçer.
4. API 23, 24, 25 ve 26+ ortamlarında Keystore AES-GCM key generation/encrypt/decrypt davranışı doğrulanır; invalidated/lost key güvenli yeniden girişe döner.
5. Token veya kişisel veri logcat'e yazılmaz; refresh token plaintext DataStore/SharedPreferences içinde bulunmaz.
6. Logout yerel Room kütüphanesini ve bekleyen outbox kayıtlarını silmez; başka hesap oturumunda eski accountSubject outbox'ı gönderilmez.

Bu PoC A0'da yalnızca tasarım/kanıt planıdır; bu committe Android kaynak kodu veya dependency dosyası eklenmedi.

Resmî kaynaklar:
- https://github.com/supabase/supabase-kt/blob/master/TROUBLESHOOTING.md
- https://github.com/supabase/supabase-kt/blob/master/CHANGELOG.md
- https://github.com/supabase/supabase-kt/releases
- https://supabase.com/docs/reference/kotlin/installing