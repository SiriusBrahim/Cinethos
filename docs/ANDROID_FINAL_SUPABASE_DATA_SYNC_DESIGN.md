
# Android_final — Supabase hedef veri ve senkronizasyon sözleşmesi

**Durum:** Aşama 0 tasarım taslağı — uygulanmadı.  
**Tarih:** 12 Aralık 2026  
**Kapsam:** Native Kotlin/Compose; tek yerel profil, isteğe bağlı tek Supabase hesabı, Room local-first.  
**Kapsam dışı:** Çok profilli bulut/yedek içe aktarma, profil seçimi ve profil dönüştürme. Bu konular için özel akış tasarlanmayacak.

Bu belge hedef sözleşmedir. SQL taslağı Supabase projesinde çalıştırılmamıştır. Mevcut master web şeması değiştirilmemiştir.

## 1. Mimari kararlar

1. Room uygulamanın tek doğruluk kaynağıdır. Kullanıcı işlemi önce Room transaction ile kalıcı olur; ağ hatası UI işlemini geri almaz.
2. Supabase hesapla ilişkilendirilmiş bulut kopyası ve cihazlar arası senkronizasyon içindir; katalog/TMDB verisi burada tutulmaz.
3. Android'de en fazla bir yerel profil ve kullanıcı başına tek bulut profil kaydı bulunur. Profil kimliği cihazda oluşturulan kararlı UUID'dir; hesap sahipliği auth.uid() ile belirlenir.
4. Logout yalnızca oturumu/bağlantıyı temizler; Room verisini silmez. Hesap silme, bulut bağlantısını kesme ve yerel veri silme ayrı, açık onaylı eylemlerdir.
5. Offline outbox kalıcıdır. WorkManager ağ uygun olduğunda retry yapar.
6. Sunucu revision/sequence değerleri sıralamada otoritatiftir; cihaz saati conflict kararı vermez.
7. Supabase kota/erişim hataları Room yazmalarını ve offline kullanımı durduramaz.

## 2. Bulut tablosu sözleşmesi

Tek tablo yaklaşımı korunabilir: public.cloud_records. Her satır profil tercihleri (kind=profile) veya tek film/dizi kullanıcı kaydı (kind=item) taşır.

| Alan | Tür | Kural |
|---|---|---|
| user_id | uuid | auth.users FK; yalnız auth.uid() |
| id | text | profileId/kind/key'den deterministik |
| profile_id | text | tek yerel profil UUID |
| kind | text | profile veya item |
| record_key | text | preferences veya canonical movie:id / tv:id |
| revision | bigint | 1'den başlar; değişimde +1 |
| updated_at | timestamptz | sunucu tarafından atanır |
| change_seq | bigint | sunucu sequence; artımlı pull cursor |
| deleted_at | timestamptz nullable | tombstone |
| device_id | text | opaque cihaz kimliği |
| payload | jsonb nullable | tam typed domain payload; tombstone'da null |

Anahtarlar:
- PRIMARY KEY (user_id, id): aynı deterministik ID farklı hesaplarda çakışmaz.
- UNIQUE (user_id, profile_id, kind, record_key): aynı mantıksal kayıt farklı ID ile çoğaltılamaz.\n- UNIQUE INDEX (user_id) WHERE kind='profile': bir Auth hesabı için tek profil kaydı; ürünün tek profil kuralı DB'de de korunur.
- kind ve revision için CHECK kısıtları.
- Canlı kayıt: deleted_at IS NULL ve payload IS NOT NULL. Tombstone: deleted_at IS NOT NULL ve payload IS NULL.
- İndeksler: (user_id, change_seq), (user_id, profile_id).

id üretiminde profileId sabit olmalı. user_id id içine yazılmaz; sahiplik composite key + RLS ile sağlanır.

## 3. Migration SQL taslağı

Bu yeni/temiz native şema için taslaktır; mevcut global PK'ye doğrudan uygulanacak migration değildir. Upgrade/rollback ayrıca hazırlanmalıdır.

```sql
create sequence if not exists public.cloud_records_change_seq;

create table public.cloud_records (
  user_id uuid not null references auth.users(id) on delete cascade,
  id text not null,
  profile_id text not null,
  kind text not null check (kind in ('profile', 'item')),
  record_key text not null,
  revision bigint not null check (revision > 0),
  updated_at timestamptz not null default now(),
  change_seq bigint not null default nextval('public.cloud_records_change_seq'),
  deleted_at timestamptz,
  device_id text not null,
  payload jsonb,
  primary key (user_id, id),
  unique (user_id, profile_id, kind, record_key),
  check (
    (deleted_at is null and payload is not null)
    or (deleted_at is not null and payload is null)
  )
);

create unique index cloud_records_one_profile_per_user_idx
  on public.cloud_records (user_id) where kind = 'profile';
create index cloud_records_user_seq_idx
  on public.cloud_records (user_id, change_seq);
create index cloud_records_user_profile_idx
  on public.cloud_records (user_id, profile_id);

alter table public.cloud_records enable row level security;
alter table public.cloud_records force row level security;

revoke all on public.cloud_records from anon, authenticated;
grant select on public.cloud_records to authenticated;

create policy cloud_records_select_own
  on public.cloud_records for select to authenticated
  using ((select auth.uid()) = user_id);
```

**Yazma izinleri:** İstemciye doğrudan INSERT/UPDATE/DELETE verilmesi CAS kuralını atlatabilir. Yalnız authenticated kullanıcının çağırabildiği dar RPC üzerinden yazma önerilir. RPC user_id parametresi kabul etmez; auth.uid() kullanır. SECURITY DEFINER gerekirse search_path boş sabitlenmeli, tüm nesneler tam nitelikli yazılmalı, null auth.uid() reddedilmeli, EXECUTE public/anon'dan revoke edilip authenticated'a grant edilmeli ve her sorgu user_id=auth.uid() ile sınırlandırılmalıdır. Bu fonksiyonun RLS'i bypass etme ihtimali nedeniyle ayrıca güvenlik incelemesi ve iki hesapla negatif test zorunludur.

## 4. Revision compare-and-swap

Blind POST on_conflict=id / merge-duplicates kullanılmayacak. Upsert beklenen eski revision'ı doğrulamaz; iki cihazın aynı base sürümünden yazdığı yarışta veri ezilebilir.

RPC girdileri: id, profile_id, kind, record_key, expected_revision, payload veya tombstone, device_id. İstemci user_id, updated_at veya change_seq gönderemez.

- Yeni profil kaydı: kullanıcı başına profile satırı yoksa expected_revision null ve revision=1 ile insert; partial unique index ikinci profil satırını engeller. Yeni item kaydı da aynı kullanıcının mevcut profile_id'siyle eşleşmelidir. Unique key mevcutsa conflict döndür.
- Güncelleme: yalnız user_id=auth.uid(), id ve revision=expected_revision eşleşirse revision +1.
- Başarılı yazmada updated_at=now() ve change_seq=nextval(...) sunucu tarafından atanır.
- Sonuç applied veya conflict olmalı; conflict mevcut sunucu kaydını/revision'ını döndürmeli.
- Conflict'te yerel outbox korunur; otomatik last-write-wins yok.
- Aynı istek tekrarlanırsa idempotent sonuç üretilmeli. İstek kimliği saklanabilir veya aynı expected_revision nedeniyle ikinci çağrı conflict dönüp içerik eşitliği kontrol edilebilir.
- Insert ve update tek transaction içinde olmalı.

## 5. Tombstone ve conflict kuralları

- Silme Room transaction içinde item kaldırma + tombstone/outbox üretme olarak yapılır.
- Sunucuya tombstone gönderilir; fiziksel DELETE kullanılmaz.
- Saklama süresi/temizleme politikası belirlenmeden tombstone otomatik temizlenmez.
- Aynı base'den iki farklı canlı düzenleme: kullanıcıya conflict.
- Silme ve düzenleme yarışı: kullanıcıya conflict; cihaz timestamp'iyle otomatik karar yok.
- Silme seçilirse yeni revision ile tombstone; düzenleme seçilirse payload yeni revision ile geri yüklenir.
- updated_at/deleted_at UTC metadata'dır; sıralama revision/change_seq ile yapılır.

## 6. İlk pull ve artımlı pull

Tek istekte select=* ile tüm tabloyu çekmek yok.

**İlk senkronizasyon:**
1. Kullanıcıya ait MAX(change_seq) high-water mark alınır.
2. change_seq <= high-water satırları (change_seq,id) stabil sırasıyla sayfalanır.
3. Her sayfa Room transaction içinde uygulanır.
4. Sayfa verisi ve checkpoint aynı Room transaction içinde yazılır.
5. Tüm sayfalar bitince high-water checkpoint olarak kaydedilir.
6. İlk tur sırasında değişen kayıtların yeni sequence'i high-water üstünde olacağından sonraki artımlı turda alınır.

**Sonraki turlar:** change_seq > last_checkpoint koşuluyla sayfalı pull. Sayfa Room'a başarıyla yazılmadan checkpoint ilerlemez. Ağ/Room hatasında aynı sayfa tekrar alınır. Sequence boşlukları normaldir. Tombstone'lar cursor kapsamındadır.

**Push:** Outbox kayıtları batch'lenir; her kayıt CAS RPC ile yazılır. Yalnız sunucudan onaylanan kayıtlar Room transaction ile tamamlandı işaretlenir. 429/5xx/ağ retry; 401 refresh/reauth; 403/RLS ve şema hataları kalıcı hata olarak sınıflandırılır. Batch ortasında kesinti olursa onaylanmayan kayıtlar pending kalır.

## 7. Tek profil ve hesap bağlama

- Yerel profil yoksa kişisel yazma işlemleri profil oluşturma akışına yönelir.
- Bulutta profil yoksa mevcut yerel profile ait kayıtlar ilk push için hazırlanır; kullanıcıya hesap ve yükleme özeti gösterilir.
- Bulutta profil varsa aynı hesapta bağlı cihaz varsayılır; pull + conflict planı uygulanır. Yerel profile ait ID farklıysa otomatik overwrite yerine açık bağlama kararı gerekir.
- Çok profilli bulut seçimi/dönüşümü yok.
- Hesap değiştirmeden önce outbox durumu gösterilir; logout Room'u silmez. Yeni hesaba otomatik upload yapılmaz.

## 8. Auth ve cihaz güvenliği

- Auth/Data gateway arkasında Supabase entegrasyonu.
- Access token kısa ömürlü bellekte; refresh token Android Keystore ile korunan şifreli depoda. DataStore tek başına şifreleme değildir.
- Logcat/analytics/crash loglarında token, parola, e-posta veya payload bulunmaz.
- Publishable/anon key mobil uygulamada gizli değildir; güvenlik RLS ve dar izinlerdir. service_role/secret key APK'ya asla konmaz.
- E-posta doğrulama/password reset deep link'leri allowlist ile doğrulanır.
- Hesap silme yeniden kimlik doğrulama ve açık onay gerektirir.

## 9. Kotlin SDK kararı

Supabase Kotlin SDK'sı supabase-kt Auth ve PostgREST modülleriyle Android'i destekliyor. Resmî v4 kurulum belgesi v4'ü alpha olarak işaretliyor ve Android min SDK 26 notu veriyor; mevcut proje minSdk 23. Bu nedenle v4 şu an sabitlenmeyecek.

Aşama 0 kararı:
- Kararlı 3.x sürüm hattı öncelikli aday.
- Kesin BOM/Ktor sürümü kodlama öncesinde Gradle/Kotlin/Compose uyumluluk matrisiyle sabitlenecek.
- İlk aşamada yalnız Auth + PostgREST; Realtime zorunlu değil.
- Session storage Keystore korumasına uyarlanamazsa SDK varsayılan session storage doğrudan kullanılmayacak.
- Sırf SDK nedeniyle minSdk 26'ya çıkarılmayacak; desugaring/uyumluluk test edilecek.

## 10. RLS ve veri bütünlüğü test matrisi

| Senaryo | Beklenen |
|---|---|
| Anon SELECT/INSERT/UPDATE/DELETE | Erişim yok |
| Auth A kendi kaydını okur/yazar | Başarılı |
| A, B kaydını okur | Satır görünmez |
| A, B user_id ile yazmayı dener | Reddedilir |
| A ve B aynı profileId/id ile insert | İki bağımsız satır |
| Aynı kullanıcı aynı mantıksal key'i farklı id ile ekler | Unique violation |
| İki cihaz aynı expected_revision ile farklı payload yazar | Biri başarılı, diğeri conflict |
| Eski revision retry | Veri ezilmez |
| Silme/düzenleme aynı base'de yarışır | Conflict |
| Cihaz saati ileri/geri | Conflict sonucu değişmez |
| Pull ikinci sayfada kesilir | Checkpoint ilk sayfada kalır |
| Room yazımı başarısız | Checkpoint ilerlemez |
| Push ortasında kesinti | Yalnız onaylı outbox öğeleri tamamlanır |
| Tombstone pull edilir | Room kaydı silinir, tombstone korunur |
| 401/429/5xx/403 | Reauth/retry/permanent ayrımı |
| Logout | Token gider, Room verisi kalır |
| Hesap silme | Açık onayla yalnız ilgili hesap verisi silinir |

RLS testleri pgTAP/supabase test db ile iki authenticated JWT subject kullanılarak yapılmalı. Başarılı yazma RETURNING ile satır değişimini doğrulamalı; reddedilen UPDATE'in sıfır satır döndürmesi de assert edilmeli.

## 11. A0 tasarım çıktısı ve A2 doğrulama kapıları

**A0'da dokümante edilen tasarım çıktıları:**
- [x] Mevcut global PK'den composite PK'ye geçiş için upgrade/rollback yaklaşımı tanımlandı; migration çalıştırılmadı.
- [x] Kullanıcı başına tek profil ve item/profile ilişkisinin RPC içinde doğrulanması gereksinimi tanımlandı.
- [x] CAS RPC imzası, SECURITY DEFINER güvenlik sınırları ve idempotency gereksinimleri belgelendi; test edilmedi.
- [x] İki kullanıcı RLS ve same-ID cross-account test matrisi tanımlandı; pgTAP çalıştırılmadı.
- [x] Pull high-water/cursor ve Room checkpoint transaction tasarımı belgelendi.
- [x] Room outbox state machine ve retry sınıflandırması tasarlandı.
- [x] Keystore token storage yönü ve minSdk 23 uyumluluk PoC gereksinimleri belgelendi.
- [x] Gradle/Kotlin/Supabase-kt/Ktor sürüm matrisi için aday/uyumluluk kapıları kaydedildi; dependency PoC çalıştırılmadı.
- [x] CI/build/signing/upgrade incelemesi dokümante edildi.

**A2'de gerçek ortamda doğrulanacaklar:**
- [ ] Migration SQL, owner/grant ve rollback staging veritabanında uygulanıp doğrulanacak.
- [ ] CAS RPC ve RLS/iki kullanıcı/concurrent revision testleri pgTAP ile çalıştırılacak.
- [ ] supabase-kt SessionManager + Keystore PoC, process-death restore ve API 23–25 uyumluluğu test edilecek.
- [ ] Gerçek Gradle dependency resolution ve clean build, native proje iskeleti oluşturulduktan sonra yapılacak.

## 12. Kaynaklar

- Supabase RLS: https://supabase.com/docs/guides/database/postgres/row-level-security
- Supabase Kotlin install: https://supabase.com/docs/reference/kotlin/installing
- Supabase Kotlin v4 status: https://supabase.com/docs/reference/kotlin/v4
- Android Kotlin quickstart: https://supabase.com/docs/guides/getting-started/quickstarts/kotlin
- PostgREST upsert conflict target: https://docs.postgrest.org/en/stable/references/api/tables_views.html
- Mevcut web kaynakları: master/supabase/schema.sql, src/cloud/supabase-rest.ts, src/cloud/sync-engine.ts, src/cloud/record-mapping.ts, src/cloud/merge.ts.


## 13. Ayrıntılı teknik ek

Migration, CAS RPC güvenliği, pgTAP, Room outbox/checkpoint, SDK uyumluluğu ve CI bulguları: [ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md](ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md).
