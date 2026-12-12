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


## 10. TypeScript → Kotlin/Room alan eşlemesi (kaynak incelemesi, 12 Aralık 2026)

İncelenen web kaynakları: `master/src/core/media/types.ts`, `master/src/core/media/document-normalize.ts`, `master/src/app/profile-storage.ts`, `master/src/app/profile-backup.ts`. Native kaynaklar: `ANDROID_NATIVE` altındaki ilgili Room entity'leri, `CinethosDao.kt` ve `CinethosBackupCodec.kt`.

### 10.1 Profil ve tercih alanları

| Web sözleşmesi | Native karşılığı | Durum / not |
|---|---|---|
| `Profile.id` | `ProfileEntity.profileId` | Eşleşiyor; çoklu satıra izin verilmesi tek profil kararına aykırı |
| `Profile.name` | `ProfileEntity.name` | Eşleşiyor; web normalizer 40 karaktere sınırlar |
| `Profile.createdAt` | `ProfileEntity.createdAt` | Eşleşiyor |
| `Profile.isDemo` | `ProfileEntity.isDemo` | Eşleşiyor |
| `Profile.preferences` | `ProfileEntity.preferencesJson` | JSON olarak korunuyor; typed domain model ve normalizasyon testleri gerekli |
| `Preferences.disliked` | preferences JSON / tombstone değil | Medya anahtar listesi; canonical `movie:id` / `tv:id`, maksimum 500 |
| `Preferences.hidden` | preferences JSON | Ayrı gizleme listesi; disliked ile aynı alan sayılmamalı |
| `Preferences.providers` | preferences JSON | Kullanıcı tercihi olarak saklanabilir; kullanıcının kararı gereği öneri algoritması skoruna/platform uygunluğu sinyali olarak girmemeli |
| `Preferences.mood` | preferences JSON | Ruh hâli tercih alanı |
| `Preferences.reminders` | preferences JSON | Hatırlatma tercihi |
| `Preferences.notified` | preferences JSON | Bildirim/hatırlatma işaretleri |
| `Profile.favoriteActors[]` | `FavoriteActorEntity` + payload | Anahtar `profileId + actorId`; web normalizer en fazla 100 oyuncu tutar |
| `Profile.deleted_keys` | `TombstoneEntity` | `profileId + mediaKey + deletedAt`; aynı profil için canlı kayıt ve tombstone birlikte bulunmamalı |
| `DataDocument.activeProfileId` | `DocumentMetadataEntity(activeProfileId)` | Tek profil modelinde aktif profil seçimi gereksizleşir; eski yedek parse için geriye dönük okunmalı |
| `DataDocument.revision / updatedAt` | `DocumentMetadataEntity` | Yerel belge/senkronizasyon revizyonu olarak korunmalı; profil alanlarıyla karıştırılmamalı |

### 10.2 SavedItem alanları

Native `SavedItemEntity` yalnızca `profileId, mediaType, mediaId, title, status, personalRating, updatedAt` alanlarını relational tutuyor. Diğer alanlar `payloadJson` içinde round-trip korunuyor. Bu, yedek uyumluluğu için yararlı ancak Home/Library/Recommendation sorguları için bütün alanların yalnız JSON içinde kalması uygun değildir.

| Web SavedItem alanı | Native saklama / değerlendirme |
|---|---|
| `id + media_type` | `mediaId + mediaType`; composite PK ile doğru ayrıştırılmış |
| `title` | Relational `title` |
| `status` | Relational `status`; yalnız `watching / watchlist / completed` kabul edilir |
| `personal_rating` | Relational nullable Double; web 1–10 aralığı ve boş değer/temizlendi semantiğini destekler |
| `personal_rating_cleared` | JSON payload; boş puan ile bilinçli puan silmeyi ayırmak için korunmalı |
| `status_changed_at, rating_changed_at, ratedAt, watchedAt, completedAt` | JSON payload; senkronizasyon alan bazlı çakışma çözümü için ayrı ayrı korunmalı |
| `addedAt, firstAddedAt, updatedAt` | updatedAt ayrıca kolon; diğerleri payload; tarih semantiği test edilmeli |
| `season_progress, season_episode_counts, watched_episodes, progress_updated_at` | JSON payload; dizi bölüm ilerlemesi için kritik, kayıp olmamalı |
| `current_season, episodes_watched, next_episode` | JSON payload; bazıları türetilmiş/legacy alanlar, normalizer ile tutarlı tutulmalı |
| `next_episode_to_air` | JSON payload; tarih ve bölüm numarası doğrulaması gerekli |
| `vote_average, vote_count, popularity, release_date, first_air_date, last_air_date` | JSON payload; katalog cache ile kullanıcı kütüphanesi sorumluluğu ayrıştırılmalı |
| `poster_url, poster_path, backdrop_path, overview, genre_ids, genres, runtime, episode_run_time, number_of_seasons, number_of_episodes` | JSON payload; UI/cache gereksinimine göre katalog cache ile tekrar eden alanlar azaltılabilir |
| `cast, crew` | JSON payload; web normalizer cast'i 12, crew'ü 10 kayıtla sınırlar; V3 oyuncu etkisi için cast kimlikleri kayıpsız kalmalı |
| `custom, isDemo` | JSON payload |
| öneri açıklama alanları `tasteFit, tasteReason, tasteTags, tasteConfidence, tasteComputedAt` | Tipte tanımlı ancak normalizer'ın standart SavedItem çıktısında kalıcı alan olarak tutulmuyor; geçici/kalıcı öneri metadatası ayrı kararlaştırılmalı |

### 10.3 Eşleme sonucu ve önerilen native model

1. `payloadJson` mevcut yedek round-trip koruması için korunmalı; ancak Home ve Library'nin ihtiyaç duyduğu `status`, `personalRating`, zaman damgaları ve bölüm ilerlemesi için typed domain mapper zorunlu.
2. `SavedItemEntity` için relational alan genişletmesi hemen yapılmamalı. Önce sorgu/indeks ihtiyacı ölçülmeli; alan eklenirse Room migration ve eski payload ile çift kaynak tutarlılık testi yazılmalı.
3. `Preferences` için JSON'a serbest erişim yerine Kotlin typed data class + tek normalizer oluşturulmalı. Bilinmeyen JSON alanları yedek round-trip için korunabilir.
4. `providers` kullanıcı tercihi olarak tutulabilir; ancak Cinethos öneri skoruna platform uygunluğu sinyali olarak dahil edilmeyecek.
5. `deleted_keys` → tombstone dönüşümünde medya anahtarları kanonikleştirilmeli; canlı kayıtla çakışan silme girdisi otomatik uygulanmamalı.
6. Dizi bölüm ilerlemesi sadece `episodes_watched` toplamına indirgenemez. Sezon bazlı harita, sırasız izlenen bölüm işaretleri ve bölüm ilerleme zaman damgaları korunmalı.
7. Web normalizer eski alanları geri dolduruyor (ör. `current_season / episodes_watched` → `season_progress`). Kotlin mapper bu legacy backfill davranışını fixture testleriyle eşlemeli.
8. Favorite actor kimliği `actorId` üzerinden tekilleştirilmeli; oyuncu adı tek başına kimlik kabul edilmemeli.

### 10.4 Tek profilli ürün için v4 yedek uyumluluğu

- Web v4 yedeği `profiles[]`, `activeProfileId`, her profilin `items/preferences/favoriteActors/deleted_keys` alanları ve geriye dönük aktif profil üst seviye kopyasını taşır.
- Native codec v4'ü ve v1–v3 tek profilli yedekleri okur; v4 için 1–20 profil sınırı vardır.
- Yeni uygulama tek yerel profil tutacağından export v4 biçimini koruyup `profiles` dizisine yalnızca tek profili yazabilir. Bu, eski okuyucuların v4 sözleşmesiyle uyumluluğu ayrıca test edilmelidir.
- v1–v3 yedeğinde tek profil vardır: o profil yeni cihazın tek profili olarak içe aktarılabilir; mevcut profil varsa MERGE/REPLACE önizlemesi gerekir.
- v4 çok profilli yedekte kullanıcı profil seçmeden içe aktarma yapılmamalı. Seçilen profilin ilişkili item, actor, tombstone ve preferences kayıtları birlikte aktarılmalı; diğer profiller atlandığı açıkça raporlanmalı.
- Profil kimliği farklıysa, içerik başka hesaba bağlanmış gibi varsayılmamalı. Supabase hesabı ve yerel profil bağı ayrıca doğrulanmalı.
- Codec'in mevcut `MAX_PROFILES=20` kuralı eski yedek okuma sınırı olarak kalabilir; yeni uygulamanın yerel profil sayısı kuralı değildir.

### 10.5 Test fixture matrisi — Aşama 0 çıktısı

Uygulama kodlaması başlamadan önce aşağıdaki fixture türleri planlanmalıdır:
- v1, v2, v3 tek profilli backup: temel film/dizi, rating, preferences ve bölüm ilerlemesi.
- v4 tek profilli backup: tombstone ve revision dahil.
- v4 çok profilli backup: aynı film ID'si movie/tv ayrımı, iki farklı profilin farklı durumları.
- Aynı profile aynı medya anahtarı için canlı kayıt + tombstone: fail-safe beklenen sonuç.
- Eski alanlar: `releaseDate`, `poster`, `rating`, `current_season`, `episodes_watched`.
- Sezon bazlı izleme ve sırasız bölüm işaretleri.
- Puanın bilinçli temizlenmesi ve puan değişikliği zaman damgası.
- 100+ favori oyuncu, yinelenen actorId ve geçersiz actor kaydı.
- 500+ disliked/hidden anahtar ve eski tireli medya anahtarlarının kanonikleştirilmesi.
- Bozuk JSON, geçersiz tarih, negatif/çok büyük sayılar ve desteklenmeyen gelecek backup sürümü.

Bu fixture'lar gerçek kaynaklardan üretilip Android mapper/codec testlerine girdi olmalıdır; yalnızca elle yazılmış birkaç örnekle parity kanıtlanmış sayılmaz.


## 11. Mevcut Supabase şeması ve web senkronizasyonu — güvenlik/veri bütünlüğü denetimi (12 Aralık 2026)

İncelenen web kaynakları (`master`):
- `supabase/schema.sql`
- `docs/CLOUD_SETUP.md`
- `src/cloud/types.ts`
- `src/cloud/supabase-rest.ts`
- `src/cloud/record-mapping.ts`
- `src/cloud/merge.ts`
- `src/cloud/sync-engine.ts`
- `src/cloud/sync-runner.ts`
- `src/cloud/session-store.ts`
- `src/cloud/sync-schedule.ts`

Bu kaynaklar mevcut web uygulamasının bulut yaklaşımını gösterir; Android için hazır/kanıtlanmış entegrasyon olarak kabul edilmez. Canlı Supabase projesi ve iki hesaplı test ortamı bu incelemede kullanılmadı.

### 11.1 Mevcut tasarımın iyi tarafları

- `cloud_records` tek kayıt yaklaşımı kullanır; profil tercihleri ve kütüphane öğeleri ayrı satırlardır.
- RLS etkin ve FORCE ROW LEVEL SECURITY açık; SELECT/INSERT/UPDATE/DELETE politikaları `auth.uid() = user_id` sahiplik kontrolü yapar.
- Anon rolüne doğrudan tablo erişimi kaldırılmıştır.
- İstemci adaptörü service-role / supabase_admin rolü taşıyan anahtarları reddeder.
- Kullanıcı kimliği istemci çağrısından değil oturum/JWT subject bilgisinden türetilir; satır yazımında RLS ayrıca sahipliği doğrular.
- Silme fiziksel DELETE yerine tombstone (`deleted_at`) olarak modellenmiştir.
- Aynı içerik için deterministik kayıt kimliği ve batch upsert yaklaşımı yinelenen satır oluşmasını azaltır.
- Senkronizasyon önce sunucuyu okur, plan çıkarır, pull uygular, ardından push yapar; başarısız push başarılı sayılmaz.
- Eşzamanlı değişiklikler için kullanıcıya açık conflict akışı vardır; genel yaklaşım sessiz “son yazan kazanır” davranışından kaçınır.
- Oturum/base/pending durumunun yerel saklanması ve çevrimdışı tekrar deneme fikri vardır.

### 11.2 Kritik risk — kayıt kimliği kullanıcı kapsamlı değil

Mevcut SQL'de `id text primary key`; web kayıt eşlemesi ise `id = profileId + kind + key` üretir. `user_id` deterministik ID'nin parçası değildir. Bu nedenle iki farklı Auth kullanıcısı aynı profileId ve kayıt anahtarını kullanırsa global primary key çakışması oluşabilir. RLS başka kullanıcının satırını göstermese de INSERT/UPSERT çakışma veya izin hatasına dönüşebilir; kullanıcılar arası güvenli ve bağımsız kayıt alanı garantilenmez.

**Native hedef için zorunlu tasarım:** `PRIMARY KEY (user_id, id)` veya eşdeğer `UNIQUE(user_id, id)`; PostgREST upsert conflict hedefi `user_id,id` olmalıdır. Eski tekil PK'den geçiş migration'ı ve iki farklı kullanıcıda aynı profileId/item key ile entegrasyon testi hazırlanmalıdır. Bu değişiklik mevcut canlı veritabanına kullanıcı onayı ve yedek/geri dönüş planı olmadan uygulanmayacaktır.

### 11.3 Kritik risk — upsert revision karşılaştırması yapmıyor

Web adaptörü `on_conflict=id` ile `resolution=merge-duplicates` kullanıyor. SQL satırında `revision` alanı olsa da upsert işlemi beklenen eski revision ile koşullu güncelleme yapmıyor. İki cihaz aynı anda aynı base sürümünü okuyup farklı içerikleri yazarsa, client-side conflict kontrolünden sonra oluşan yarışta bir yazma diğerini ezebilir.

**Öneri:** Revision kontrolü sunucu tarafında atomik olmalı. Örneğin transaction içinde beklenen revision ile mevcut revision karşılaştıran RPC/işlev veya eşdeğer koşullu update sözleşmesi kullanılmalı. Beklenmeyen revision durumunda güncelleme yapılmamalı ve güncel kayıt istemciye conflict olarak dönmeli. Yalnızca istemci tarafında pull-then-push sırası bu yarış penceresini kapatmaz.

### 11.4 Kritik risk — silme/zaman damgası cihaz saatine bağlı

Mevcut merge mantığında tombstone ile canlı kayıt arasındaki üstünlük `deletedAt >= candidate.updatedAt` ISO tarih karşılaştırmasıyla belirleniyor. İki cihazın saatleri farklıysa eski bir silme yeni bir düzenleme gibi veya tersi algılanabilir. Bu, sessiz veri kaybına yol açabilir.

**Öneri:** Base'e göre iki tarafta da değişiklik varsa ve bir taraf silme diğer taraf düzenleme ise saat kıyasına dayanarak otomatik silme uygulanmamalı; kullanıcıya silme/düzenleme çakışması gösterilmeli. Sunucu revision/sequence değeri otoritatif olmalı; cihaz zamanı yalnızca denetim/açıklama metadata'sı olarak kullanılmalı. Zaman damgaları UTC saklanmalı fakat conflict sıralamasının tek otoritesi olmamalı.

### 11.5 Kritik risk — tam tablo pull ve sayfalama

Mevcut `pullRecords` çağrısı `select=*` ile tüm kayıtları tek istekte istiyor; sayfalama/cursor görünmüyor. PostgREST yanıt limitleri nedeniyle büyük kütüphanelerde tüm kayıtların geldiği garanti değil. 1000+ satır durumunda sessiz eksik senkronizasyon riski test edilmeli. Ayrıca her turda tüm kayıtları çekmek gereksiz ağ ve kota tüketir.

**Öneri:** İlk senkronizasyonda deterministik sayfalama (stabil `id` sıralaması + Range/cursor) ve tüm sayfalar tamamlanmadan checkpoint ilerletmeme; sonraki turlarda sunucu tarafı `updated_at`/sequence cursor ile artımlı pull. Tombstone'lar da silme saklama politikası süresince cursor kapsamına dahil olmalı. Checkpoint yalnız tüm sayfalar ve yerel Room transaction başarıyla tamamlandıktan sonra atomik ilerlemeli.

### 11.6 Kritik risk — web eşlemesi çoklu profili otomatik oluşturabiliyor

`applyCloudRecordsToProfiles` sunucuda yerelde olmayan profileId görünce yeni profil oluşturuyor. Bu web'in çoklu profil modelinde anlamlı; fakat Android ürün kararı tek yerel profil. Eski web hesabında birden fazla profil varsa native ilk bağlantı/ilk pull aşamasında bunların hepsini otomatik Room'a yazamaz.

**Öneri:** Android hesap bağlama öncesinde bulut profil envanteri çıkarılmalı. Bulutta sıfır profil varsa mevcut yerel profil bağlanmalı; bir profil varsa yerel profil ile kimlik/bağlama ve veri birleştirme önizlemesi yapılmalı; birden fazla profil varsa kullanıcı bir profil seçmeli. Seçilmeyen profil verileri silinmemeli; bulutta korunmalı ve kullanıcıya hangi profilin bu cihaza bağlandığı açıkça gösterilmeli. Yerel tek profil invariant'ı pull transaction'ında da enforce edilmeli.

### 11.7 Oturum ve cihaz depolaması

Web `session-store.ts` access/refresh token'ı localStorage içinde saklıyor. Bu web davranışı Android'e kopyalanmamalı. Android'de refresh token ve oturum materyali Android Keystore tabanlı şifreli depolama ile korunmalı; DataStore tek başına şifreleme garantisi sayılmamalı. Token, e-posta, parola veya hassas payload logcat/crash loglarına yazılmamalı. Logout oturumu siler ama Room profil/kütüphane verisine dokunmaz.

### 11.8 Hesap silme RPC'si için güvenlik gözden geçirmesi

Mevcut `delete_my_account()` SECURITY DEFINER fonksiyonu authenticated kullanıcı çağrısıyla `auth.users` satırını doğrudan siliyor. Fonksiyon `auth.uid()` ile çağıranı sınırlandırıyor ve EXECUTE iznini authenticated role veriyor; ancak bu yüksek etkili işlem için canlı projede bağımsız güvenlik testi, tekrar doğrulama/yeniden kimlik doğrulama, aktif oturumların geçersizleşmesi, ilişkili verilerin cascade davranışı ve başarısızlıkta kısmi durum test edilmelidir. Android istemcisi service-role anahtarı alamaz. Hesap silme ile yalnız bulut bağlantısını kesme ayrı işlemler olmalıdır.

### 11.9 Native Supabase veri sözleşmesi için önerilen hedef

- Kullanıcı kapsamlı benzersiz anahtar: `(user_id, id)`.
- `profile` kaydı: tek yerel profilin adı, tercihleri, favori oyuncuları ve senkronize edilecek profil metadata'sı.
- `item` kaydı: tek film/dizi kullanıcı durumu; sezon/bölüm ilerlemesi dahil tam payload.
- `deleted_at` tombstone: fiziksel silme yerine kalıcı/retention politikası açıkça tanımlanmış silme işareti.
- Sunucu tarafında revision compare-and-swap; blind upsert tek başına yeterli değil.
- İlk pull sayfalı; sonraki pull cursor tabanlı; checkpoint Room transaction ile birlikte güvenli ilerler.
- Tek profil için hesap bağlama/ilk pull önizlemesi; birden çok bulut profilini otomatik yerel profile dönüştürme yok.
- RLS kullanıcı izolasyon testleri iki Auth hesabıyla; aynı profileId/key çakışma testi; eşzamanlı revision yarışı; cihaz saati sapması; yarım sayfa/yarım batch kesintisi testleri.
- Android token depolaması Keystore korumalı; web localStorage yaklaşımı taşınmaz.
- Supabase Free kota/erişim hataları local-first Room işlemlerini engellemez.

### 11.10 Bu denetimin sınırları

- SQL ve TypeScript kaynakları GitHub'dan okundu; canlı Supabase projesinde SQL çalıştırılmadı.
- RLS politikaları, PK çakışması ve RPC davranışı iki gerçek Auth hesabıyla denenmedi.
- PostgREST pagination davranışı canlı projede ölçülmedi.
- Android Supabase entegrasyonu veya migration kodu yazılmadı.
- Bu bölümdeki öneriler mevcut web şemasını sessizce değiştirme talimatı değildir; native uygulama için hedef sözleşme ve risk kaydıdır.


## 12. Native Supabase hedef tasarımı ve kapsam kararı

[Native Supabase veri/senkronizasyon sözleşmesi](ANDROID_FINAL_SUPABASE_DATA_SYNC_DESIGN.md) oluşturuldu. Tek profil hedefi doğrultusunda çok profilli bulut/yedek içe aktarma ve eski çok profilli bulut hesaplarını dönüştürme bu çalışmanın kapsamından çıkarıldı.

Hedef tasarım:
- `(user_id, id)` composite primary key ve mantıksal kayıt için kullanıcı kapsamlı unique constraint.
- CAS RPC ile revision kontrolü; blind upsert yok.
- Tombstone; cihaz timestamp'i conflict sıralaması için otorite değil.
- change_seq high-water mark ile sayfalı pull; Room sayfa transaction'ı ile checkpoint atomik.
- Room outbox ve WorkManager retry; yalnız sunucudan onaylanan push tamamlandı işaretlenir.
- Auth token Keystore korumalı depoda.
- Supabase Kotlin v4 alpha/minSdk 26 notu nedeniyle mevcut minSdk 23 üzerinde doğrudan sürüm seçimi yapılmadı; kararlı 3.x uyumluluğu ayrıca doğrulanacak.

SQL yalnızca dokümantasyon taslağıdır; canlı veritabanına uygulanmadı.


## 13. Aşama 0 devamı — Supabase migration, Room outbox ve CI/build (12 Aralık 2026)

Ayrıntılı yeni ek: [ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md](ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md).

Salt okunur karşılaştırma, hedef `Android_final` dalında Gradle/settings/Manifest ve Android workflow'un hâlâ Capacitor/Cordova içerdiğini gösterdi. Native Kotlin/Compose build pipeline bu dala henüz entegre değil. Android workflow Node/web build/Capacitor sync yapıyor ve Android_final push filtresini kapsamıyor. Bu nedenle native build başarılı/başarısız olarak raporlanamaz; henüz çalıştırılmadı.

Supabase tarafında mevcut global PK'den composite PK'ye kontrollü migration, veri preflight, rollback ön koşulları ve `NOTIFY pgrst, 'reload schema'` adımı tasarlandı. CAS RPC için auth.uid, SECURITY DEFINER owner ve FORCE RLS etkileşimi, dar EXECUTE grant'leri ve iki kullanıcıyla pgTAP testleri belgelendi. SQL henüz final değil ve canlı veritabanında çalıştırılmadı.

Room outbox/cursor/revision tabloları, domain + outbox atomik yazımı, sayfa + checkpoint transaction'ı, account subject partition, WorkManager lease ve retry sınıflandırması tasarlandı. Token saklama için API 23'teki Android Keystore AES-GCM + DataStore ciphertext yaklaşımı tercih adayı; deprecated EncryptedSharedPreferences yeni tasarımın varsayılanı olmayacak.

Sürüm adayı ve test kapıları yeni teknik ekte yer alır. Hiçbir native kaynak, CI, başka dal veya PR değiştirilmedi.
