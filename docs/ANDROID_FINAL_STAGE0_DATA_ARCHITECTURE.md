# Android_final — Aşama 0 Teknik Ek: Native Veri Modeli ve Build İncelemesi

**Tarih:** 12 Aralık 2026  
**Hedef dal:** `Android_final`  
**Tür:** Uygulama blueprint'ini tamamlayan teknik inceleme eki  
**Durum:** İnceleme sürüyor; mimari kararların tamamı kullanıcı onayına açık  
**Kapsam:** Salt okunur kaynak incelemesi. Uygulama kodu, Gradle dosyaları veya korunan dallar değiştirilmedi.

Bu belge, `ANDROID_FINAL_APPLICATION_BLUEPRINT.md` içindeki Aşama 0 bulgularını veri modeli, tek profil invariant'ı, Room ve native build altyapısı bakımından derinleştirir. Kullanıcının kesin mimari kısıtı bütün değerlendirmelerin üstündedir: Cinethos yalnızca Kotlin + Jetpack Compose ile geliştirilecek; React/HTML UI, WebView, Capacitor ve hibrit runtime kullanılmayacaktır.

## 1. Kesin mimari sınır

- Android uygulamasının runtime ve UI katmanı tamamen native Kotlin + Jetpack Compose olacaktır.
- `master` içindeki TypeScript yalnızca ürün davranışı, veri alanları ve iş kurallarını anlamak için okunabilir referanstır.
- React bileşenleri, HTML, CSS, DOM, WebView, Capacitor bridge veya JavaScript runtime Android uygulamasına taşınmayacaktır.
- `android-v2` ve `feature/android-v2-stage3-integration` içindeki Room persistence fikirleri/testleri incelenebilir; hibrit köprü mimarisi kesinlikle taşınmayacaktır.
- Native kaynak için `ANDROID_NATIVE` birincil adaydır; PR #71 açık olduğundan merge edilmiş kabul edilmez. Dosyalar ancak ayrı entegrasyon kararı ve kullanıcı onayıyla aktarılabilir.

## 2. Native Gradle / Android yapılandırması

İncelenen kaynak: `ANDROID_NATIVE/android/app/build.gradle`, `android/settings.gradle`, `android/gradle/wrapper/gradle-wrapper.properties`, `android/app/src/main/AndroidManifest.xml`.

| Alan | Native referansta gözlenen değer | Aşama 0 değerlendirmesi |
|---|---|---|
| Android namespace / applicationId | `app.cinethos.mobile` | Mevcut kimlik korunmaya aday; yayın/upgrade ve imza geçmişi ayrıca doğrulanmalı |
| compileSdk | 35 | Güncel araç zinciriyle tekrar doğrulanmalı |
| minSdk | 23 | Eski cihaz uyumluluğu; desugaring kullanımıyla birlikte test edilmeli |
| targetSdk | 35 | Yayın hedefi seçilirken güncel Play gereklilikleri kontrol edilmeli |
| Java / Kotlin bytecode | Java 21 / JVM target 21 | CI JDK sürümüyle birebir eşleştirilmeli |
| Gradle wrapper | 8.11.1 | Android Gradle Plugin ve Kotlin plugin sürümleriyle uyumluluk kontrolü gerekli |
| Compose | Compose plugin ve Compose BOM 2024.12.01 | Çalışan native referans; sürümler tek merkezden yönetilmeli |
| UI / navigation | Activity Compose, Material 3, Navigation Compose | Native hedefle uyumlu |
| Local persistence | Room 2.6.1, DataStore Preferences 1.1.1 | Local-first mimariye uygun; migration testleri zorunlu |
| Background work | WorkManager 2.10.0 | Supabase senkronizasyonu için aday |
| Serialization / HTTP | kotlinx.serialization 1.7.3, OkHttp 4.12.0 | DTO ve HTTP altyapısı için mevcut |
| Manifest | INTERNET izni; Android Auto Backup kapalı | JSON yedekleme akışı ayrı; yükseltme ve veri kurtarma testleri gerekli |
| Gradle modules | `:app`, `:legacy-fixture` | Fixture modülünün yalnız test/upgrade doğrulama amacı ve release APK'ya etkisi netleştirilmeli |

**Önemli bulgu:** Bu native Gradle yapılandırmasında Supabase Android/Kotlin istemci bağımlılığı, Auth repository, remote profile/library repository veya sync worker görünmüyor. Supabase entegrasyonu hazır kabul edilemez; native Kotlin katmanında ayrıca tasarlanmalıdır.

**TMDB güvenlik bulgusu:** Native referans, TMDB gizli anahtarını APK BuildConfig içine gömmemek üzere yapılandırılmıştır. Proxy modu veya yapılandırılmamış katalog durumu bulunur. Bu güvenlik sınırı korunmalı; istemciye sır dağıtılmamalıdır.

## 3. Room veri modeli — doğrudan doğrulananlar

İncelenen kaynaklar:
- `android/app/src/main/java/app/cinethos/mobile/data/local/CinethosDatabase.kt`
- `.../data/local/dao/CinethosDao.kt`
- `.../data/local/entity/ProfileEntity.kt`
- `.../data/local/entity/SavedItemEntity.kt`

### 3.1 Şema

- Native referans Room şeması sürüm 2'dir.
- Entity'ler: `ProfileEntity`, `SavedItemEntity`, `FavoriteActorEntity`, `TombstoneEntity`, `CinemaKunyeEntity`, `DocumentMetadataEntity`, `CatalogCacheEntity`.
- v1 → v2 migration yalnız katalog cache tablosu ekler; destructive migration yapılandırılmamıştır.
- `SavedItemEntity` anahtarı `(profileId, mediaType, mediaId)`; film ve dizi aynı katalog ID'sini kullansa bile ayrı kayıt olabilir.
- `SavedItemEntity` profil foreign key'iyle `ProfileEntity` tablosuna bağlıdır; profil silme davranışı NO_ACTION olarak tanımlıdır.
- Sık sorgulanan alanlar relational tutulurken geri kalan payload JSON olarak korunur. Bu kayıp azaltır ancak alan düzeyinde şema doğrulaması ve migration gereksinimini ortadan kaldırmaz.

### 3.2 Tek profil kuralıyla çelişen mevcut native davranış

`ProfileEntity.profileId` birincil anahtardır; fakat bu tek başına tabloda yalnızca bir satır bulunmasını garanti etmez. DAO'da:
- profil listesi gözlemi ve tüm profilleri okuma sorguları,
- `insertProfiles` ve `upsertProfiles`,
- `upsertProfile`,
- `countProfiles`,
- `deleteAllProfiles`,
- çoklu profilleri kabul eden yedek uygulama akışı
bulunuyor.

`applyBackupAtomically` en az bir profil gerektiriyor; ancak birden fazla profili de kabul ediyor. REPLACE_ALL akışı bütün profilleri yeniden yazabiliyor. Dolayısıyla mevcut native model tek yerel profil kararımızı karşılamıyor.

**Gerekli tasarım kuralı (henüz kodlanmadı):**
1. Tek profil invariant'ı UI dışında domain + repository + Room transaction seviyelerinde zorlanmalı.
2. Aynı anda iki profil oluşturma isteği yarışsa bile yalnız bir işlem başarılı olmalı.
3. Profil seçici/aktif profil değiştirme akışı kaldırılmalı; kullanıcı cihazda tek profille çalışmalı.
4. Profil yokken katalog salt-okunur kullanılabilmeli; kişisel veri yazma işlemi profil oluşturma akışını açıkça başlatmalı.
5. Silme, hesap ayırma ve online oturumdan çıkış birbirinden ayrı işlemler olmalı; çıkış yerel profil/kütüphaneyi silmemeli.
6. Singleton satır yaklaşımı, sabit singleton anahtarı veya DB trigger/constraint gibi gerçek veritabanı garantisi seçenekleri karşılaştırılmalı. Sadece `countProfiles()` kontrolüyle uygulama seviyesinde yarışa açık çözüm kabul edilmemeli.

## 4. Kütüphane kayıt sözleşmesi için doğrulanan başlangıç

Native `SavedItemEntity` şu alanları relational olarak tutuyor: `profileId`, `mediaType`, `mediaId`, `title`, `status`, `personalRating`, `updatedAt`, `payloadJson`.

Web referansındaki `src/app/profile-storage.ts` profilleri `cinetrack.profiles.v1` anahtarından okuyor; profile-scoped kayıtlar ayrı anahtarlar altında yükleniyor. Kütüphane kayıtları `media_type` ve `id` alanlarıyla normalize ediliyor. Profil nesnesinde ad, oluşturulma zamanı, tercihler, kayıtlar, favori oyuncular ve silinmiş kayıt anahtarları bulunabiliyor.

Bu, başlangıç alan eşlemesini gösterir; tam ve kayıpsız TypeScript → Kotlin alan sözleşmesi henüz tamamlanmış değildir. Özellikle sezon/bölüm ilerlemesi, özel kullanıcı durumları, tercihlerin alt alanları, zaman damgaları, tombstone/revision ve eski alan adları kaynak tipler ve fixture'larla tek tek eşlenmelidir. JSON payload saklanması tek başına yeterli doğrulama sayılmayacaktır.

## 5. Yedek uyumluluğu — açık karar

Native backup codec v1–v4 desteği ve çok profilli v4 veri yapısı içeriyor. Room backup uygulaması birden fazla profili kabul ediyor. Ürün kararımız ise cihazda tek yerel profil.

Bu nedenle:
- Eski yedek formatları sessizce düşürülmemeli veya otomatik olarak tek profile karıştırılmamalı.
- Çok profilli yedek için içe aktarma önizlemesi zorunlu olmalı.
- Aday politika: kullanıcıya yedekteki profillerden birini seçtirip yalnız seçilen profilin verisini içe aktarmak; alternatif olarak birleştirme ancak alan bazlı çakışma ve veri kaybı kuralları kanıtlanırsa değerlendirilir.
- Kullanıcı kararı alınmadan yedek davranışı kesinleştirilmiş sayılmaz.
- MERGE / REPLACE_ALL işlemleri atomik olmalı; başarı bildirimi ancak Room readback doğrulamasından sonra verilmeli.
- Bozuk/eksik zaman damgası, tombstone ve çakışan kayıtlar için fail-safe kurallar belgelenmeli.

## 6. Supabase — native uygulama için tasarım gereksinimi

Kullanıcı kararı: Supabase, geliştirme aşamasında Free planla profil oluşturma/saklama ve kütüphane senkronizasyonu için kullanılacak bulut altyapısıdır.

Native kaynak incelemesinde Supabase Kotlin entegrasyonu bulunmadığı için aşağıdaki yapı yeni tasarlanmalıdır:
- Auth: Supabase kullanıcı oturumu ve güvenli token saklama/yenileme.
- Profile: tek yerel profil ile tek online kullanıcı bağının doğrulanması.
- Library: film/dizi kayıtları, izleme durumları, kişisel puan, bölüm ilerlemesi, gizle/ilgilenmiyorum ve gerekli tercih alanları.
- Sync: Room yerel kaynak; Supabase bulut kopyası. Artımlı, idempotent ve yeniden başlatılabilir senkronizasyon.
- Offline queue: ağ yokken yerel işlem başarılı şekilde kaydedilir; WorkManager bağlantı geri geldiğinde güvenli retry yapar.
- Conflict: iki cihazın aynı kaydı değiştirmesi için sürüm/revision ve alan bazlı veya açıkça tanımlı birleştirme politikası gerekir.
- Delete: tombstone/silme bilgisi senkronize edilmeli; eski bulut kopyası silinmiş veriyi geri diriltememeli.
- RLS: tüm kullanıcı verisi `auth.uid()` sahipliğiyle izole edilmeli; kullanıcı A, kullanıcı B'nin profil/kütüphane satırlarına erişememeli.
- Account lifecycle: çıkış yerel veriyi korur; hesap değiştirme/bağlantı kaldırma ve bulut verisi silme açık onaylı ayrı akışlardır.
- Free plan: kota/erişim sınırı uygulamaya sabit limit olarak gömülmez; Supabase hatası local-first akışı durdurmaz.

**Güvenlik notu:** Supabase service-role anahtarı Android APK'ya asla konulmaz. İstemci yalnız public anon/publishable yapılandırması ve kullanıcı oturumuyla, RLS arkasındaki erişim kullanır. RLS politikaları canlı entegrasyon testleriyle doğrulanmadan bulut güvenliği tamamlandı sayılmaz.

## 7. Aşama 0 dosya bazlı karar öncesi kontrol listesi

| Alan | Mevcut kanıt | Açık iş |
|---|---|---|
| Native Gradle / SDK / JDK | ANDROID_NATIVE build.gradle, settings.gradle, wrapper ve manifest incelendi | Android_final'e taşınacak proje dosyalarının kesin listesi; CI JDK/SDK ve imza uyumu |
| Room şeması | v2 entity/DAO/database incelendi | Tek profil invariant'ı, migration, alan bazlı veri sözleşmesi |
| Kütüphane | SavedItemEntity ve web profile storage başlangıç alanları incelendi | Tam TypeScript → Kotlin mapping ve kayıpsız fixture testleri |
| Backup | Native v1–v4 ve multi-profile uygulama davranışı tespit edildi | Çok profilli yedek için kullanıcı seçimi/merge politikası |
| Supabase | Native Gradle'da Supabase SDK/remote/sync katmanı görünmüyor | Kotlin istemci seçimi, Auth, SQL şeması, RLS, sync, conflict ve test planı |
| Legacy data | WebView depoları ve korunan IndexedDB kayıtları daha önce envantere alındı | Eski kurulumdan tek seferlik veri aktarımının kapsamı ve fiziksel cihaz kanıtı |
| Test | Native JVM/Robolectric/Compose/emulator testleri var | Tek profil yarış testi, Room migration, offline queue, RLS ve cihaz test planı |

## 8. Bu turda yapılmayanlar

- Uygulama kaynak kodu değiştirilmedi.
- Gradle/build/test komutu çalıştırılmadı.
- APK üretilmedi veya cihaza kurulmadı.
- Hiçbir dalda kod commit'i, merge, cherry-pick veya rebase yapılmadı.
- PR #71, #75 ve #68 değiştirilmedi veya merge edilmedi.
- Supabase projesine, veritabanına veya kullanıcı verisine erişilmedi.

## 9. Aşama 0'ın kalan işleri

1. Web TypeScript veri tipleri ve yedek fixture'ları üzerinden eksiksiz Kotlin/Room alan eşlemesi.
2. Tek profil için kesin DB invariant'ı ve eski çok profilli yedek içe aktarma kararı.
3. Supabase Auth/profile/library SQL şeması, RLS policy taslağı, sync checkpoint, idempotency ve conflict sözleşmesi.
4. Android_final native proje temeli için dosya bazlı Gradle/JDK/SDK/applicationId/signing/CI planı.
5. Legacy data migration güvenlik kapıları ve fiziksel cihaz kabul testleri.
6. Mimari kararların kullanıcı tarafından onaylanması.

**Aşama 0 tamamlanmış değildir.** Bu ek, yalnızca yeni doğrulanmış bulguları ve açık işleri kayda geçirir. Aşama 1'e ve uygulama kodlamasına geçiş için ayrıca kullanıcı onayı gerekir.
