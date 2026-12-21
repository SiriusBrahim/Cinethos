# Cinethos Android — Native Kotlin / Jetpack Compose Geçiş Planı

**Durum:** Mimari karar ve uygulama planı  
**Hedef:** Kurulabilir, yerel çalışabilen Android uygulaması  
**Dağıtım:** Şimdilik yalnızca Android APK. Web sitesi, domain, hosting veya Vercel dağıtımı kapsam dışıdır.  
**Mevcut Android:** Capacitor 7 + React/Vite + WebView  
**Hedef Android:** Kotlin + Jetpack Compose; WebView ve Capacitor bağımlılığı olmayan native uygulama  
**Paket kimliği:** app.cinethos.mobile korunacak.

## 1. Mimari kararlar

1. Android istemcisi Kotlin ile yazılacak; ana ekranların tamamı Jetpack Compose olacak.
2. WebView, Capacitor Bridge veya React web ekranı kullanılmayacak.
3. Uygulama local-first olacak. Kullanıcı kayıt/giriş yapmadan yerel profillerini ve kataloglarını kullanabilecek.
4. Android kalıcı veri deposu Room (SQLite) olacak. UI doğrudan veritabanına erişmeyecek; Repository ve Use Case katmanları kullanılacak.
5. DataStore yalnızca tema, son seçili profil ve benzeri küçük ayarlar için kullanılacak.
6. Ağ yokken uygulama açılacak; yerel kayıtlar görüntülenip düzenlenebilecek. Ağ işlemleri güvenli biçimde ertelenecek.
7. Bulut hesabı/senkronizasyon yerel kullanımın ön koşulu olmayacak. Supabase ayrı ve isteğe bağlı adaptör olacak; canlı yapılandırma olmadan çalışıyor gibi gösterilmeyecek.
8. Domain veya kendi sunucumuz varsayılmayacak. Mevcut Express API'si Android'in çalışması için zorunlu tutulmayacak.
9. Paket kimliği korunacak; imzalama anahtarları depoya konmayacak.
10. Mevcut web istemcisi ve veri şeması bu geçiş sırasında silinmeyecek veya geriye dönük kırılmayacak.

## 2. Mevcut yapıdan doğrulanan durum

- capacitor.config.ts içinde webDir: dist tanımlı.
- android/app/build.gradle Capacitor Android modülünü bağımlılık olarak kullanıyor.
- android/app/src/main/java/app/cinethos/mobile/MainActivity.java yalnızca BridgeActivity türetiyor.
- Native Kotlin MainActivity.kt mevcut değil.
- Android manifesti INTERNET izni içeriyor; APK, Vite/React üretim dosyalarını Capacitor ile paketliyor.
- Web uygulamasının bazı işlevleri Express API uçlarına bağlı. APK içinde VITE_API_ORIGIN veya çalışma zamanı sunucu adresi yoksa bu uçlar cihaz içi native servise dönüşmez.
- Supabase için TypeScript adaptörü ve senkronizasyon mantığı mevcut; bu kod Kotlin'den doğrudan kullanılamaz. Veri sözleşmeleri ve davranışlar kontrollü biçimde taşınmalı veya HTTP sözleşmesiyle yeniden uygulanmalı.

## 3. Hedef Android mimarisi

Önerilen kaynak ayrımı:

    android/app/src/main/java/app/cinethos/mobile/
      CinethosApplication.kt
      MainActivity.kt
      core/
        database/
        datastore/
        navigation/
        designsystem/
        network/
        backup/
      data/
        local/dao/
        local/entity/
        local/migration/
        remote/tmdb/
        remote/supabase/
        repository/
      domain/
        model/
        repository/
        usecase/
      feature/
        home/
        catalog/
        search/
        details/
        watchlist/
        profile/
        preferences/
        backup/
        cloud/

Bu şema başlangıç hedefidir; gerçek dosya yerleşimi mevcut Gradle/Android yapılandırması incelendikten sonra uyarlanır. Gereksiz modül ve soyutlama üretilmez.

### Teknoloji tercihleri

| Alan | Tercih |
|---|---|
| Dil | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigasyon | Navigation Compose |
| Yerel veritabanı | Room |
| Küçük ayarlar | DataStore |
| Arka plan işleri | WorkManager |
| Asenkron iş | Kotlin Coroutines + Flow |
| HTTP | Uyumlu coroutine destekli HTTP istemcisi; seçim uygulama öncesi doğrulanacak |
| JSON | Kotlin serialization veya ekosistemle uyumlu tek serializer |
| Poster/görsel | Compose uyumlu görsel yükleme, önbellek ve placeholder |
| Test | JUnit, Room testleri, Compose UI testleri, gerektiğinde MockWebServer |

Sürümler, mevcut Android Gradle Plugin, Gradle Wrapper, JDK ve SDK ile uyumlu kararlı sürümler olarak birlikte sabitlenecek; rastgele yükseltme yapılmayacak.

## 4. Yerel veri modeli ve güvenlik

Room şeması tasarlanmadan önce mevcut TypeScript veri tipleri, SQLite/JSON kalıcılık yolları ve JSON yedek şeması çıkarılacak. En az şu kavramlar kapsanacak:

- Profiller ve aktif profil
- Film/dizi kayıtları ve içerik kimlikleri
- İzlenen, izlenecek, izleniyor, ilgilenilmiyor/gizlenen durumları
- Puanlar, izleme tarihleri ve kullanıcı eylem zamanları
- Favori oyuncular/kişiler
- Zevk profili ve türetilmiş profil verileri
- Silme işaretleri/tombstone ve senkronizasyon metadata'sı (bulut açıldığında)
- Kullanıcı tercihleri

Kurallar:
1. Kullanıcı verisi açılışta veya migration sırasında otomatik silinmez.
2. Room migration'ları sürümlü ve testli olur; destructive migration kullanılmaz.
3. JSON tam yedeği mevcut yedek şemasının anlamını koruyarak içe/dışa aktarılır.
4. CSV/Excel'in tam ilişkisel yedek olmadığı açıkça belirtilir.
5. İçe aktarma önizleme ve sayım gösterir; üzerine yazma açık onay ister.
6. Geri yükleme öncesi snapshot alınır; bozuk dosya/yarım işlem mevcut veriyi bozmaz.
7. Testler geçici Room veritabanı ve fixture'larla çalışır; gerçek kullanıcı verisi kullanılmaz.

## 5. Domain ve sunucu olmadan çalışma sınırı

- Yerel katalog, profil, izleme listeleri, puanlar, yerel arama, kayıtlı sinyallerden öneri ve JSON yedekleme cihazda çalışır.
- TMDB gibi dış katalog servisleri internet ve geçerli API kimlik bilgisi gerektirir. Gizli sunucu anahtarı APK'ya gömülmez.
- Uzak katalog erişimi ayrı Network DataSource olur; yapılandırılmamışsa yerel katalog çalışmaya devam eder ve neden uzak aramanın kullanılamadığı açıklanır.
- Supabase hesabı/senkronizasyonu isteğe bağlıdır. Bulut yapılandırması yoksa giriş zorunlu tutulmaz.
- Kendi API sunucumuz/domainimiz kurulana kadar Express uçları Android'in yerel veri deposu gibi kullanılmaz.
- Gelecekte backend/domain eklenirse remote adapter ve yapılandırma eklenir; yerel veri modeli buna bağımlı hale getirilmez.

## 6. Ekran ve UX kapsamı

1. **Uygulama kabuğu:** tema, sistem çubukları, gezinme, geri tuşu, yükleme/hata/boş durumları.
2. **Ana sayfa:** yerel özet, devam edenler ve hızlı erişim.
3. **Katalog ve listeler:** izlenen, izlenecek, izleniyor, ilgilenilmiyor/gizlenen; film/dizi filtreleri.
4. **Arama:** önce yerel katalog; uzaktaki arama ayrı bağlantı durumuyla.
5. **İçerik detay:** poster, başlık, yıl, tür, özet, puan, durum işlemleri, oyuncu/yönetmen, franchise ilişkileri ve benzer içerikler. Desteklenmeyen ilişki uydurulmaz.
6. **Profil:** profil yönetimi ve görüntüleme tercihleri; Android'e uygun sade navigasyon.
7. **Yedekleme:** JSON/CSV/Excel seçimi, Android Storage Access Framework ile dosya seçimi, önizleme, onay ve güvenli aktarım.
8. **Ayarlar:** tema, yerel depolama bilgisi, isteğe bağlı bulut hesabı/senkronizasyon durumu.

Mobil ilkeler:
- Ekran boyutuna uyarlanabilir navigasyon.
- Erişilebilir dokunma hedefleri.
- Poster listelerinde lazy list/grid.
- Ekran döndürme ve süreç yeniden oluşturma durumunda ekran/form durumunu koruma.
- Sistem geri hareketi ve klavye davranışını doğru yönetme.
- Hata, boş ve çevrimdışı durumlarını açıkça gösterme.

## 7. Aşamalı uygulama planı

### N-01 — Native Android temeli
- Gradle Wrapper, Android Gradle Plugin, JDK, SDK ve CI yapılandırmasını doğrula.
- Capacitor'dan bağımsız Kotlin Android uygulama iskeleti oluştur.
- Compose, Material 3, Navigation, Room, DataStore ve test bağımlılıklarını uyumlu sürümlerle ekle.
- MainActivity.kt, Application, tema ve navigation shell oluştur.
- Paket kimliğini, ikonları, splash ekranını ve uygulama adını koru.
- WebView/Capacitor olmadan açılan ilk debug APK'yı üret.

**Kabul:** Temiz checkout'tan Gradle build ve debug APK başarılı; açılışta WebView/Capacitor kullanılmıyor.

### N-02 — Veri envanteri ve Room şeması
- TypeScript tiplerini, SQLite/JSON kalıcılık yollarını, backup şemasını ve merge kurallarını envanterle.
- Alan eşleme tablosu hazırla.
- Room entity/DAO/database ve migration testlerini ekle.
- Eski JSON yedeğinden Room'a kayıpsız import prototipi geliştir.

**Kabul:** Çok profilli fixture round-trip; kayıt, durum, puan, tarih, favori kişi ve tombstone eşitliği doğrulanır.

### N-03 — Yerel kullanım dikey dilimi
- Profil seçimi/oluşturma.
- Katalog listeleri ve temel içerik detay ekranı.
- İzleme durumu ve puan düzenleme.
- Yerel arama/filtreleme.
- Uygulama yeniden başlatma ve çevrimdışı kullanım testleri.

**Kabul:** Ağ kapalıyken uygulama açılır, yerel kayıtlar görüntülenir ve düzenlemeler kalıcıdır.

### N-04 — Yedekleme ve geri yükleme
- JSON tam yedek import/export.
- CSV/Excel kapsamı ve önizleme.
- Storage Access Framework entegrasyonu.
- Snapshot, onay, hata halinde rollback.

**Kabul:** JSON round-trip kayıpsız; bozuk/uyumsuz dosya mevcut veriye dokunmaz.

### N-05 — Katalog ve öneri özellikleri
- Yerel öneri motoru ve mevcut kuralların Kotlin'e aktarımı.
- TMDB remote adapter; API anahtarı ve kullanım şartları güvenli biçimde değerlendirilir.
- Poster önbelleği, sayfalama ve hata yönetimi.
- Detay sayfasında franchise/benzer içerik alanları.

**Kabul:** Yerel özellikler uzaktan servis olmadan çalışır; uzak servis kapalıyken uygulama çökmek yerine yerel davranışa döner.

### N-06 — İsteğe bağlı bulut senkronizasyonu
- Mevcut Supabase şema ve veri sözleşmelerini gözden geçir.
- Kotlin CloudGateway adaptörü veya belgelenmiş HTTP istemcisi.
- Oturum, ilk senkron, offline queue, tombstone, retry/backoff, çakışma çözümü.
- Gerçek Supabase/RLS ve iki cihaz testi yalnızca ayrı test projesi/hesapla.

**Kabul:** Bulut kapalıyken yerel uygulama etkilenmez; ağ kesintisi veri kaybı yaratmaz; iki cihaz testi gerçek ortamda kanıtlanır.

### N-07 — Cihaz testi ve APK teslimi
- Emülatör ve gerçek Android cihazda kurulum/açılış.
- Küçük/büyük ekran, karanlık tema, klavye, geri tuşu, süreç öldürme.
- Çevrimdışı, zayıf ağ, dosya import/export, büyük katalog ve poster performansı.
- Debug APK; release imzalama yönergesi ve anahtarları depoya koymayan pipeline.

**Kabul:** Test matrisi raporlanır; APK gerçek cihazda temel senaryoları tamamlar. Build başarısı tek başına cihaz testi sayılmaz.

## 8. Kesinlikle yapılmayacaklar

- Kullanıcı istemedikçe web sitesi/domain/hosting kurmak.
- Native uygulamayı Vercel veya kendi Express sunucusuna bağlamak.
- API secret/service-role key değerlerini APK'ya gömmek.
- Eski kullanıcı verisini veya JSON yedeklerini sessizce silmek/kırpmak.
- Web uygulamasını bu aşamada kaldırmak veya mevcut PR düzeltmelerini geri almak.
- APK derlendi diye TMDB, bulut, dosya erişimi veya gerçek cihaz davranışını doğrulanmış saymak.
- WebView ve Compose'u iki üretim arayüzü olarak sürdürmek.

## 9. Git ve çalışma kuralları

- PR #65, 29.11.2026 tarihinde kullanıcı onayıyla master dalına birleştirilmiştir.
- Native Android geliştirmeleri `ANDROID_NATIVE` dalında yürütülür; `master` doğrudan değiştirilmez.
- Her aşama ayrı commit, test kanıtı ve sonuç belgesiyle ilerler.
- Force push, reset, rebase veya geçmişi yeniden yazma yapılmaz.
- Native Android işi devam eden senkronizasyon/branch konsolidasyonu işleriyle çakıştırılmaz. Aynı dosyalarda eşzamanlı değişiklik varsa önce çalışma durumu uzlaştırılır.
- Kullanıcı verisi üzerinde test yapılmaz; data/ dizini korunur.
- Eksik canlı servis/cihaz yapılandırmaları açıkça “doğrulanmadı” olarak raporlanır.
- Hiçbir PR kullanıcı açıkça onaylamadan merge edilmez.

## 10. İlk uygulama adımı teslimatı

İlk kod değişikliğinden önce şu envanter raporlanmalı:
- Gradle Wrapper ve Android Gradle Plugin sürümü
- JDK, compileSdk, targetSdk, minSdk
- Mevcut Android kaynak/dosya yapısı
- CI APK workflow'unun Capacitor bağımlılıkları
- Mevcut uygulama kimliği, ikon/splash kaynakları
- Room migration için kullanılacak JSON/SQLite kaynak şemaları
- Yerel uygulamanın Express API'sine bağımlı işlevleri

Ardından N-01 uygulanır. N-02 tamamlanmadan mevcut kullanıcı verisini native veritabanına taşıyan üretim akışı etkinleştirilmez.


## 11. Uygulama ilerleme kaydı

### N-01 — İlk native iskelet (başlatıldı)

- [x] Android Gradle ayarları Capacitor modülünden ayrıldı.
- [x] Kotlin 2.0.21 ve Jetpack Compose derleme eklentileri eklendi.
- [x] Compose Material 3, Navigation Compose, Room, DataStore ve WorkManager bağımlılıkları eklendi.
- [x] Native `CinethosApplication` ve Kotlin `MainActivity` oluşturuldu.
- [x] İlk Compose navigasyon kabuğu (Ana sayfa, Katalog, Profil) oluşturuldu.
- [x] Uygulama kimliği `app.cinethos.mobile` korundu.
- [x] Capacitor BridgeActivity ve Capacitor Gradle bağlantıları native Android derlemesinden çıkarıldı.
- [x] Android APK komutları doğrudan Gradle native derlemesine yönlendirildi.
- [x] Native debug APK için mevcut Android APK workflow'u native Gradle derlemesine dönüştürüldü; eski Capacitor sync adımı kaldırıldı.
- [ ] Temiz CI ortamında Gradle derlemesi ve APK üretimi doğrulanacak.
- [ ] APK gerçek Android cihazda kurulup açılacak.

**Not:** Bu teslimat yalnızca native uygulama iskeletidir. Katalog, kullanıcı verisi, Room şeması ve gerçek cihaz davranışı henüz uygulanmış/doğrulanmış değildir. Bu aşamada kullanıcı verisine dokunulmamıştır.


### N-02 — Veri envanteri ve Room v1 (uygulama tamamlandı, CI doğrulaması sürüyor)

- [x] Kanonik `DataDocument`, `Profile`, `SavedItem`, `Preferences`, favori oyuncu ve tombstone tipleri incelendi.
- [x] JSON yedek v1–v4 sözleşmeleri ve geriye dönük aktif profil alanları incelendi.
- [x] CinemaKunye belge seviyesinde ayrı veri olarak envantere alındı.
- [x] Room entity, DAO ve database v1 sınıfları eklendi; destructive migration yok.
- [x] Alan eşleme tablosu ve IndexedDB yan depo envanteri belgelendi.
- [x] v1–v3 tek profil ve v4 çoklu profil JSON codec'i eklendi.
- [x] Profil kimliği normalizasyonu, yinelenen kayıt denetimi, 25 MiB/20 profil/25.000 kayıt sınırları eklendi.
- [x] REPLACE_ALL ve MERGE aktarım modları tek Room transaction içinde uygulandı.
- [x] Dışa aktarma, tutarlı Room snapshot transaction'ı içinde v4 yedek üretir.
- [x] Bilinmeyen SavedItem, favori oyuncu ve CinemaKunye alanları JSON payload içinde korunur.
- [x] v1–v4, çoklu profil, merge/replace, bozuk dosya, duplicate ID ve round-trip Robolectric JVM testleri eklendi.
- [x] Linux runner'da KVM bulunmadığı doğrulandı; emülatör bağımlılığı kaldırılarak Room testleri Robolectric/JVM'e taşındı. Room schema export doğrulama ve artifact arşivleme adımı eklendi.
- [x] Android debug APK derlemesi başarılı (`60e5e8b`; sonrasında yalnızca üretilen şema dosyası eklendi).
- [x] Room/backup Robolectric JVM testleri başarılı (`:app:testDebugUnitTest`).
- [x] CI tarafından üretilen Room v1 schema JSON dosyası `android/app/schemas/.../1.json` yolunda depoya eklendi.

**N-02 durumu: TAMAMLANDI.** Room v1 şeması depoda, v1–v4 JSON codec ve transactional import/export hazır; Robolectric testleri ve APK CI doğrulaması başarılı. Storage Access Framework üzerinden kullanıcıya sunulan dosya seçimi/önizleme/onay UX'i N-04 kapsamındadır. N-04'te Storage Access Framework üzerinden kullanıcıya sunulan dosya seçimi/önizleme/onay UX'i ayrıca yapılacaktır.

### N-03 — Yerel kullanım dikey dilimi (uygulama sürüyor)

- [x] Room tabanlı yerel repository eklendi; UI veritabanına doğrudan erişmiyor.
- [x] İlk açılışta boş veritabanı için varsayılan profil oluşturma eklendi.
- [x] Profil oluşturma, profil listesi ve aktif profil seçimi eklendi.
- [x] Profil bazlı yerel katalog listesi ve film/dizi filtreleri eklendi.
- [x] Başlık/kimlik üzerinden yerel arama eklendi.
- [x] İçerik detay ekranı ve izleme durumu işlemleri eklendi.
- [x] Kişisel puan verme, değiştirme ve temizleme eklendi.
- [x] İlgilenmiyorum/gizle sinyalleri profil tercih JSON'unda korunarak uygulanıyor.
- [x] Profil, durum, puan, özel sinyal ve profil izolasyonu için Robolectric testleri eklendi.
- [ ] Android CI derlemesi ve Robolectric testleri başarılı sonuçla doğrulanacak.
- [ ] Uygulama yeniden başlatma/çevrimdışı akışının gerçek cihazda doğrulanması yapılacak.

**Kapsam notu:** Bu dikey dilim Room'da bulunan yerel kayıtları yönetir. Uzak TMDB kataloğundan yeni film/dizi keşfi, poster indirme ve öneri motoru N-05 kapsamındadır. Dosya seçimi ve JSON yedek önizlemesi N-04 kapsamındadır.

### N-04 — SAF JSON yedekleme (uygulama tamamlandı)

- [x] `data/backup/BackupFileGateway.kt`: `content://` okuma/yazma, 64 KiB tampon, 25 MiB üst sınırı, tipli `BackupFailure`/`BackupFailureCode`.
- [x] `data/backup/JsonBackupService.kt`: export, `inspect` önizlemesi, `confirmed` zorunlu import, snapshot + doğrulama + rollback.
- [x] Önizleme alanları: dosya adı, sürüm, aktif profil, `exportedAt`, yedekteki profil/kayıt/favori/tombstone sayıları, cihazdaki toplamlar, `added/updated/unchanged/removed`, seçili mod.
- [x] MERGE yalnız upsert eder (`removed=0`); REPLACE_ALL silinecek kayıtları önizlemede `removed` olarak gösterir.
- [x] Yıkıcı onay: `confirmed=false` çağrısı `CONFIRMATION_REQUIRED` ile reddedilir; REPLACE_ALL seçiliyken ekran `AlertDialog` gösterir.
- [x] Import sırasında dosya yeniden okunur (önizleme ile uygulama arasında değişebilir); aynı anda `snapshot()` alınır ve hata hâlinde `applyBackupAtomically(replaceAll = true)` ile geri yazılıp sayılar doğrulanır.
- [x] Hata kodları: `EMPTY_FILE`, `TOO_LARGE`, `INVALID_DOCUMENT`, `CONFIRMATION_REQUIRED`, `READ_FAILED`, `WRITE_FAILED`, `ROLLED_BACK`, `ROLLBACK_FAILED`.
- [x] UX köprüsü: `ui/contract/AndroidBackupGateway`, `JsonBackupService`'e delege eder; SAF `CreateDocument`/`OpenDocument` launcher'ları, önizleme, yıkıcı onay ve ilerleme/başarı/hata durumları UX katmanında (`ui/screens/BackupScreen.kt`).
- [x] Kanonik codec/repository (N-03) yeniden yazılmadı; v1–v4 okuma ve v4 yazma aynı `CinethosBackupCodec` ile yapılıyor.
- CSV/Excel: **kapsam dışı bırakıldı** — mevcut sözleşmeler tam ilişkisel yedeği (CinemaKunye, tombstone, metadata, bilinmeyen payload alanları) CSV/Excel'de ifade etmiyor; uydurma bir kapsam sunulmadı.

### N-05 — TMDB kataloğu ve yerel öneri (uygulama tamamlandı)

- [x] `core/network/*`: OkHttp + kotlinx-serialization DTO'ları, sayfa eşlemesi, `CatalogError` (NotConfigured/Unauthorized/RateLimited/Network/Http/Parse).
- [x] `TmdbConfig`: `TMDB_API_KEY`/`tmdb.apiKey` → `BuildConfig`; anahtar depoda yok, yoksa `NotConfigured` durumu gösterilir.
- [x] `TmdbCatalogRepository`: popüler/trend/keşif/arama sayfalaması, detay, `catalog_cache` üzerinden çevrimdışı geri dönüş, 429 `Retry-After` soğuması.
- [x] Room v2: yalnızca `catalog_cache` tablosu + `MIGRATION_1_2`; destructive fallback yok (`fallbackToDestructiveMigration` kodda bulunmuyor).
- [x] `RecommendationEngineV3` + `TasteProfileBuilder` + `LocalRecommendationUseCase`: kanonik TypeScript ağırlıkları, profil izolasyonu, hidden/disliked filtresi. `lovedSim` nötr 0.5 (web'in sevilen-içerik feature indeksi taşınmadı).
- [x] UX köprüsü: `ui/contract/TmdbCatalogGateway` sözleşmeyi `TmdbCatalogRepository`'ye bağlar; keşif filtreleri (`popular/top_rated/now_playing/upcoming`) TMDB `sort_by` değerlerine eşlenir. Ekranlar ve poster placeholder/iptal davranışı UX katmanında (`ui/screens/DiscoverScreen.kt`, `SearchScreen.kt`, `DetailScreen.kt`).

### Doğrulama kanıtı (N-04/N-05)

Komut: `cd android && ./gradlew --no-daemon assembleDebug testDebugUnitTest`
Sonuç: **BUILD SUCCESSFUL**, `app-debug.apk` üretildi (~16 MB).

Test sonuçları (UX katmanı birleştirildikten sonra, `app/build/test-results/testDebugUnitTest`,
57 test, 0 hata, 0 atlandı):

| Test sınıfı | Test |
|---|---|
| `CinethosBackupRepositoryTest` | 7 |
| `JsonBackupServiceTest` | 5 |
| `CinethosDatabaseTest` | 2 |
| `CinethosLocalRepositoryTest` | 4 |
| `TmdbPagingMappingTest` | 4 |
| `RecommendationEngineTest` | 9 |
| `LocalRecommendationUseCaseTest` | 4 |
| `ContractTest`, `MediaUiTest`, `NavigationUiTest`, `ScreenUiTest` (UX) | 21 |
| `ExampleUnitTest` | 1 |

`JsonBackupServiceTest` kapsamı: SAF gateway üzerinden export + v4 doğrulaması, önizlemede MERGE/REPLACE_ALL farkı, onaysız import reddi, boş/bozuk/gelecek sürüm dosyalarında verinin korunması, `saved_items` üzerinde enjekte edilmiş SQLite hatasında rollback ve önceki snapshot'ın geri yüklenmesi.

**Doğrulanmadı:** gerçek cihaz/emülatör, gerçek SAF belge sağlayıcısı, canlı TMDB anahtarı, gerçek kullanıcı yedeği. Bu maddeler "doğrulanmadı" olarak raporlanır.
