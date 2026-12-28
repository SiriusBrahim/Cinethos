# Cinethos Android Native — Uygulama İlerleme ve Kabul Takip Dosyası

> **Amaç:** HTML → Android Native aktarımını, mimari iyileştirmeleri, testleri ve yayın öncesi kabul kapılarını tek bir takip noktasından yönetmek. Bu dosya ana yol haritasının yerine geçmez; günlük/oturum bazlı ilerleme kaydı ve karar panosudur.

**Son değerlendirme:** 2026-12-29  
**Takip deposu:** `SiriusBrahim/Project-Laboratory` — `archive_v2`  
**Kaynak Android deposu:** `SiriusBrahim/Cinethos` — `ANDROID_NATIVE`  
**Ana yol haritası:** [ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md](https://github.com/SiriusBrahim/Cinethos/blob/ANDROID_NATIVE/docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md)  
**Hedef dosya ağacı:** [uygulama ağacı.txt](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/uygulama%20a%C4%9Fac%C4%B1.txt)

---

## 1. Nasıl kullanılacak?

- **Bu dosya:** Fazların genel durumu, sıradaki işler, engeller, test/cihaz kabulü ve oturum kayıtları.
- **Ana yol haritası:** HTML kaynak dosyası → Android hedefi eşlemesi, ayrıntılı iş listeleri, A1–A14 denetim bulguları, teknik kabul ölçütleri ve tarihsel çalışma kayıtları.
- **Uygulama ağacı:** Hedef paket/dosya organizasyonu. Bu ağaçta bulunması planlanan bir dosya, yalnızca listede yer aldığı için uygulanmış sayılmaz.
- Her ilerleme güncellemesinde ilgili kod/PR/commit, test kanıtı ve cihaz sonucu eklenir. Kanıt yoksa durum tamamlandıya yükseltilmez.
- Ana yol haritasındaki tarihsel kayıtlar silinmez veya geriye dönük yeniden yazılmaz. Yeni kanıtlar yeni tarihli kayıt olarak eklenir.

### Durum sözlüğü

| Durum | Anlamı |
|---|---|
| **TAMAMLANDI** | İşlev, kalıcı veri akışı, hata/boş/yükleme durumları ve gerekli testler doğrulandı; varsa cihaz kabulü de geçti. |
| **KOD TAMAM / CİHAZ BEKLİYOR** | Kod ve otomatik testler kabul edilebilir; gerçek cihaz/emülatör kontrolü henüz yapılmadı. |
| **DEVAM EDİYOR** | İşin bir bölümü uygulandı; kabul ölçütlerinin tamamı karşılanmadı. |
| **BEKLİYOR** | Başlanmadı veya önceki bağımlılıkların kapanması gerekiyor. |
| **ENGELLİ** | Dış karar, erişim, secret, servis veya fiziksel cihaz gibi engel var. |
| **KAPSAM DIŞI / TAŞINMAZ** | Web'e özgü davranış native karşılıkla ele alınıyor; HTML kodu taşınmıyor. |

**Kabul ilkesi:** Atlanan test başarı sayılmaz. JVM/Robolectric testi fiziksel cihaz testi yerine geçmez. Sadece ekranın açılması, HTML parity'nin tamamlandığını kanıtlamaz.

---

## 2. Genel ilerleme panosu

Aşağıdaki durumlar 2026-12-29 tarihinde ana yol haritasında bulunan en son yazılı kanıtlardan aktarılmıştır; bu takip dosyasının hazırlanması sırasında Android kaynak kodunun tamamına yeniden denetim yapılmış değildir.

| Faz | Kapsam | Başlangıç değerlendirmesi | Kalan temel kabul kapısı |
|---|---|---|---|
| 0 | Referans sabitleme ve parity baseline | **TAMAMLANDI** | Yeni HTML/Android değişikliklerinde baseline ve fixture sürümünü güncel tut |
| 1 | Ortak veri sözleşmeleri ve local-first temel | **KOD TAMAM / CİHAZ BEKLİYOR** | Eski/gerçek cihaz yükseltme ve tüm veri koruma senaryoları |
| 2 | Kütüphane, arama ve kart etkileşimi | **KOD TAMAM / CİHAZ BEKLİYOR** | Gerçek cihazda arama → kaydet → değiştir → yeniden aç regresyonu |
| 3 | Tasarım sistemi ve uygulama kabuğu | **KOD TAMAM / CİHAZ BEKLİYOR** | Faz 13'e devredilen screenshot, TalkBack ve cihaz kontrolleri |
| 4 | Ana sayfa ve keşfet | **DEVAM EDİYOR** | Sana Özel / öneri motoru bağlantısı, filtre kapsamı ve uçtan uca parity |
| 5 | Öneri motoru veri ve algoritma parity | **DEVAM EDİYOR** | 15 ağırlık, metadata enrichment, aday havuzu, cooldown, Top-N ve web/native karşılaştırması |
| 6 | İçerik detay, kişi, fragman ve yayın bilgileri | **BEKLİYOR** | Film/dizi detaylarının tüm veri ve etkileşim kapsamı |
| 7 | Profil, Sinema Kimliği ve Wrapped | **BEKLİYOR** | Profil sekmeleri, metrik kanıtları, Wrapped ve fixture parity |
| 8 | Zevk Haritası | **BEKLİYOR** | Ring lifecycle, kanıt defteri, kalıcılık ve profil izolasyonu |
| 9 | İlişki Keşfi | **BEKLİYOR** | Graph/edge semantiği, kanıt, erişilebilir liste ve fixture parity |
| 10 | Seriler, Evrenler ve yayın takvimi | **BEKLİYOR** | Kaynak güveni, izleme sırası, sezon takvimi ve TVDB/TMDB doğrulaması |
| 11 | İşlem Merkezi ve içerik zekâsı | **BEKLİYOR** | Kalıcı görev kuyruğu, retry/cancel, idempotency ve arka plan davranışı |
| 12 | Yedekleme, bulut ve GitHub senkronizasyonu | **DEVAM EDİYOR** | Yerel yedek güvenliği, Excel dışa aktarma ve isteğe bağlı Supabase hesabı/yedek |
| 13 | Yayın öncesi cihaz, görsel, güvenlik ve release kabulü | **BEKLİYOR** | Fiziksel cihaz matrisi, APK üstüne güncelleme, imza/sürüm ve erişilebilirlik |

> Faz 1–3 için “kod tamam” ifadesi, yol haritasındaki otomatik test/inceleme kayıtlarının kabul edilebilir olduğunu belirtir; fiziksel cihaz, gerçek eski APK veya görsel erişilebilirlik kontrollerinin tamamlandığı anlamına gelmez.

---

## 3. Öncelikli açık işler

Aşağıdaki liste bir sonraki çalışma oturumunun önerilen sırasıdır. Ayrıntılı maddeler ana yol haritasındaki ilgili faz/A-bulgu altında tutulur; burada ikinci bir görev envanteri oluşturulmaz.

### P0 — Veri güvenliği ve yükseltme

- [ ] **Gerçek eski WebView/Capacitor APK yükseltmesi:** Eski APK ve fiziksel cihaz üzerinde IndexedDB/localStorage → Room göçünü doğrula. Eski APK yoksa bu kısıtı ve JSON dışa/içe aktarma alternatifini açıkça raporla. (Roadmap: A1)
- [ ] **Profil ve kütüphane veri koruması:** Profil değişimi, tombstone, hidden/disliked, favori oyuncu, JSON v1–v4 ve MERGE/REPLACE_ALL senaryolarını cihaz/entegrasyon testleriyle doğrula. (A2, A3 ve Faz 1)
- [ ] **Room migration kabulü:** Her şema geçişinde eski DB fixture'ı, veri sayımı/checksum ve rollback kanıtı üret; destructive migration kullanma.
- [ ] **Yedek geri yükleme emniyeti:** REPLACE_ALL öncesi snapshot, başarısız importta rollback ve import sonrası aktif profil tutarlılığı.

### P1 — Ana ürün deneyimi ve öneri kalitesi

- [ ] **Faz 4'ü kapat:** Ana sayfa/keşfet için eksik raf, filtre, mood/provider kapsamı, pagination, offline/empty/error ve gerçek veri kaynağı kabulünü tamamla.
- [ ] **Faz 5 parity raporu:** HTML ve Android aynı fixture'larda skor bileşenleri, sıralama, Top-N overlap ve rank correlation sonuçlarını karşılaştır.
- [ ] **Öneri tekrarı ve çeşitlilik:** Film/dizi kotası, 20 sonuç hedefi, library/hidden/disliked dışlama, surfaced/cooldown kalıcılığı ve deterministik seçim.
- [ ] **Detay/kişi/sezon akışları:** Faz 6'yı gerçek TMDB verisi, offline cache, yayın tarihi/timezone ve sezon-bölüm ilerlemesiyle tamamla.

### P1 — Tasarım ve yayın kalitesi

- [ ] **Görsel karşılaştırma:** HTML referansları ile Android ekranlarını aynı viewport ve fixture verisiyle karşılaştır; 360dp, 390×844, ≥840dp, yatay ve fontScale 1.3 kapsansın.
- [ ] **Erişilebilirlik:** TalkBack, semantics, 48dp hedef, kontrast, sistem inset ve geri tuşu fiziksel cihazda test edilsin.
- [ ] **APK güncelleme zinciri:** applicationId sabitliği, artan versionCode, aynı kanal için sabit imza sertifikası ve mevcut uygulamanın üzerine veri kaybetmeden kurulum.
- [ ] **TMDB proxy yayını:** Gerçek proxy adresi ve secret yapılandırılmadan genel dağıtım kabulü verilmesin. APK içine gömülü TMDB anahtarı güvenli kabul edilmesin.
- [ ] **Release güvenliği:** Secret/log redaction, ProGuard/R8 yapılandırması, yasal belgeler, lisanslar, gizlilik/KVKK ve veri dışa aktarma/silme süreçleri.

### P2 — İleri modüller

- [ ] Faz 7–11: Profil/Wrapped, Zevk Haritası, İlişki Keşfi, Seriler/Evrenler/Takvim ve İşlem Merkezi.
- [ ] Faz 12: Yerel XLSX dışa aktarma, opsiyonel Supabase Auth/profil yedeği, RLS ve iki hesaplı izolasyon testleri.
- [ ] GitHub senkronizasyonu ve otomatik/arka plan senkronizasyonu, manuel yedekleme güvenilirliği ve ayrı ürün onayı olmadan kapsam içine alınmasın.

---

## 4. Yayın öncesi zorunlu kabul kapıları

Bir sürüm “final” olarak işaretlenmeden önce bu bölümdeki tüm uygulanabilir kapılar kapanmalı.

| ID | Kabul kapısı | Kanıt | Durum |
|---|---|---|---|
| G-01 | HTML kaynak envanteri ve Android dosya eşlemesi güncel | FILE_MAP + roadmap | [ ] |
| G-02 | Tüm ana kullanıcı akışları native Compose ile çalışıyor | Ekran/akış test matrisi | [ ] |
| G-03 | Room/JSON veri koruması ve migration | Migration + backup test raporu | [ ] |
| G-04 | TMDB erişimi dağıtımda proxy üzerinden | Gerçek ağ testi + secret denetimi | [ ] |
| G-05 | Arama, kütüphane ve öneriler gerçek veriyle uçtan uca çalışıyor | Entegrasyon + cihaz testi | [ ] |
| G-06 | Öneri algoritması HTML fixture'larıyla karşılaştırıldı | Parity raporu, Top-N ve skor farkı | [ ] |
| G-07 | Profil, Zevk Haritası ve ilişki modülleri tamamlandı | Feature testleri + fixture parity | [ ] |
| G-08 | Detay, kişi, sezon/bölüm, evren ve takvim akışları tamamlandı | UI + domain + remote testleri | [ ] |
| G-09 | İşlem Merkezi görevleri kalıcı ve güvenli | Retry/cancel/restart testleri | [ ] |
| G-10 | Yedekleme/geri yükleme ve XLSX doğrulandı | Round-trip + dosya açılabilirlik testi | [ ] |
| G-11 | Görsel parity ve erişilebilirlik denetimi geçti | Screenshot seti + TalkBack cihaz raporu | [ ] |
| G-12 | APK mevcut kurulum üzerine veri kaybetmeden güncelleniyor | İmza/versionCode + cihaz testi | [ ] |
| G-13 | Release güvenlik, gizlilik, lisans ve yasal kontrolleri geçti | Release checklist | [ ] |
| G-14 | Temiz kurulum ve yükseltme sonrası smoke test geçti | Cihaz matrisi + CI bağlantısı | [ ] |
| G-15 | Dokümantasyon ve repo dosya ağacı gerçek kaynakla tutarlı | Son tree audit | [ ] |

---

## 5. Her faz için zorunlu tamamlanma kaydı

Bir faz kapatılırken aşağıdaki şablon ana yol haritasına veya bu dosyanın oturum kayıtlarına doldurulmalı:

| Alan | Kaydedilecek bilgi |
|---|---|
| Faz / iş kimliği | Örn. Faz 4 / Discover pagination |
| Kod tabanı | Repo, branch, başlangıç ve bitiş commit SHA |
| Değişen dosyalar | Eklenen/değişen/silinen dosyaların tam yolları |
| Davranış | Önceki durum, uygulanan davranış ve HTML referansı |
| Veri güvenliği | Room/JSON etkisi, migration ve rollback gereksinimi |
| Test komutları | Gerçekte çalıştırılan tam komutlar |
| Sonuç | Passed / failed / skipped ayrı sayılarla |
| Canlı servis | Mock ve gerçek servis sonuçları ayrı |
| Cihaz | Model/API seviyesi, kurulum türü ve test sonucu |
| Görsel | Referans ve cihaz screenshot bağlantıları |
| Açık risk | Bilinen farklar, ertelenen işler, dış bağımlılıklar |
| Karar | TAMAMLANDI / KOD TAMAM-CİHAZ BEKLİYOR / DEVAM / ENGELLİ |
| Kabul | Kabul eden kişi/ajan ve tarih |

### Test raporu biçimi

- Unit/Robolectric: `passed / failed / skipped`
- Instrumentation/UI: `passed / failed / skipped`
- Live API: `passed / failed / not run`
- Physical device: `passed / failed / not run`
- Screenshot/accessibility: `passed / failed / not run`

Bir test koşulmadıysa sebebi yazılır; “test yok” veya “cihaz yok” tamamlanma gerekçesi değildir.

---

## 6. Karar ve risk kaydı

| Tarih | Karar / risk | Etki | Takip |
|---|---|---|---|
| 2026-12-29 | Bu takip dosyası, Cinethos `Android_final` dalındaki hedef uygulama ağacı ile Cinethos `ANDROID_NATIVE` dalındaki ana parity yol haritasını birlikte izlemek için tutulur. | Tek ilerleme görünümü sağlar; kaynak belgelerin yerini almaz. | Bu dosyayı her oturumda güncelle. |
| 2026-12-29 | Faz 1–3 otomatik test/kod kanıtı ile fiziksel cihaz ve görsel kabulü birbirinden ayrıldı. | Erken “tamamlandı” beyanını önler. | Faz 13 kapıları. |
| 2026-12-29 | TMDB proxy yayını, eski APK göç testi ve cihaz üstüne güncelleme zinciri ayrı release engelleri olarak tutuldu. | Gerçek dağıtım güvenliği. | G-03, G-04, G-12. |

Yeni kararlar buraya eklenir; çözülen riskler silinmez, çözüm kanıtı ve tarihiyle kapatılır.

---

## 7. Sonraki çalışma oturumu

**Önerilen başlangıç:**

1. Cinethos deposunda `ANDROID_NATIVE` uzak HEAD'ini doğrula; çalışma dalı ve PR durumunu ana yol haritasındaki kurallara göre kontrol et.
2. Faz 4 ve Faz 5 için güncel kaynak kodunu, testleri ve ana yol haritasındaki son worklog kayıtlarını karşılaştır.
3. En küçük, bağımsız ve test edilebilir eksik iş paketini seç; aynı oturumda kod, test ve belge kanıtını üret.
4. Gerçek cihaz gerektiren işleri otomatik test sonuçlarından ayrı tut ve kullanıcıdan gereken APK/cihaz doğrulamasını iste.
5. Faz durumunu yalnızca kanıt oluştuğunda güncelle.

**Çalışma kuralı:** Yalnızca `ANDROID_NATIVE` dalında değişiklik yap; `master` dalına müdahale etme. PR #71'in durumu ve uzak HEAD, her yeni oturumda yeniden doğrulanmalıdır.

---

## 8. Hedef uygulama dosya ağacı

Bu bölüm, `uygulama ağacı.txt` dosyasının ilk alındığı Project-Laboratory `archive_v2` dalındaki içeriğini takip dosyasına gömer. Dosyanın güncel kopyası Cinethos `Android_final` dalında tutulur; böylece ilerleme panosu hedef mimariyi ayrıca açmadan gösterebilir.

**Cinethos kopyası:** [uygulama ağacı.txt](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/uygulama%20a%C4%9Fac%C4%B1.txt)  
**İlk kaynak blob SHA (Project-Laboratory):** `f7c8da7c87801a328fa4956713a5a70e19268af7`  
**Önemli:** Aşağıdaki ağaç hedeflenen organizasyondur; mevcut Android deposunun fiilî dosya ağacı veya uygulanmış işlerin kanıtı değildir. Her dosyanın gerçek durumu kaynak `SiriusBrahim/Cinethos` deposu ve ilgili commit üzerinden doğrulanmalıdır.

```text
Cinethos/
│
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   │
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   │
│       │   ├── java/app/cinethos/mobile/
│       │   │   │
│       │   │   ├── MainActivity.kt                      // Sadece setContent + tema girişi
│       │   │   ├── CinethosApp.kt                       // Application (Coil, DI, log)
│       │   │   │
│       │   │   ├── core/
│       │   │   │   │
│       │   │   │   ├── navigation/
│       │   │   │   │   ├── Routes.kt                    // Tip güvenli rotalar (sealed class)
│       │   │   │   │   ├── AppNavHost.kt                // NavHost + BackStack
│       │   │   │   │   ├── NavigationActions.kt         // Ortak navigasyon aksiyonları
│       │   │   │   │   └── NavigationExtensions.kt      // NavBackStackEntry uzantıları
│       │   │   │   │
│       │   │   │   ├── designsystem/
│       │   │   │   │   ├── theme/
│       │   │   │   │   │   ├── CinethosTheme.kt         // Ana tema + Light/Dark/OLED
│       │   │   │   │   │   ├── Color.kt                 // Tek renk doğruluk kaynağı
│       │   │   │   │   │   ├── Typography.kt            // Min 11sp kuralı
│       │   │   │   │   │   ├── Shapes.kt                // Köşe yuvarlatma standartları
│       │   │   │   │   │   ├── Dimensions.kt            // 48dp touch, padding, alpha
│       │   │   │   │   │   └── ThemePreferences.kt      // Tema tercihi (DataStore)
│       │   │   │   │   │
│       │   │   │   │   └── components/
│       │   │   │   │       ├── AppBars.kt               // TopBar, BottomBar, PageTopBar
│       │   │   │   │       ├── SidebarDrawer.kt         // Yan menü + profil kartı
│       │   │   │   │       ├── MediaCards.kt            // PosterCard, CastCard
│       │   │   │   │       ├── MediaPoster.kt           // Poster görsel + placeholder
│       │   │   │   │       ├── RatingComponents.kt      // RatingBadge, MatchBadge
│       │   │   │   │       ├── CinethosControls.kt      // Button, Chip, Card
│       │   │   │   │       ├── StatePanels.kt           // Loading, Empty, Error
│       │   │   │   │       ├── LoadingComponents.kt     // Skeleton, shimmer
│       │   │   │   │       └── DialogComponents.kt      // Ortak diyaloglar
│       │   │   │   │
│       │   │   ├── domain/
│       │   │   │   │
│       │   │   │   ├── model/
│       │   │   │   │   ├── Media.kt                     // Ortak medya özellikleri
│       │   │   │   │   ├── Movie.kt                     // Filme özgü alanlar
│       │   │   │   │   ├── TvSeries.kt                  // Diziye özgü alanlar
│       │   │   │   │   ├── Season.kt                    // Sezon modeli
│       │   │   │   │   ├── Episode.kt                   // Bölüm modeli
│       │   │   │   │   ├── Person.kt                    // Oyuncu/yönetmen
│       │   │   │   │   ├── Genre.kt                     // Tür
│       │   │   │   │   ├── UserProfile.kt               // Kullanıcı profili
│       │   │   │   │   ├── WatchState.kt                // İzleme durumu enum
│       │   │   │   │   ├── WatchHistory.kt              // İzleme geçmişi
│       │   │   │   │   └── LibraryEntry.kt              // Kütüphane kaydı
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZLER (sözleşmeler)
│       │   │   │   │   ├── MediaRepository.kt
│       │   │   │   │   ├── LibraryRepository.kt
│       │   │   │   │   ├── ProfileRepository.kt
│       │   │   │   │   ├── PreferencesRepository.kt
│       │   │   │   │   └── BackupRepository.kt
│       │   │   │   │
│       │   │   │   └── usecase/                         // SADECE gerekli olanlar
│       │   │   │       ├── media/
│       │   │   │       │   ├── GetMediaDetailsUseCase.kt
│       │   │   │       │   ├── SearchMediaUseCase.kt
│       │   │   │       │   └── GetSimilarMediaUseCase.kt
│       │   │   │       │
│       │   │   │       ├── library/
│       │   │   │       │   ├── UpdateWatchStateUseCase.kt
│       │   │   │       │   ├── GetLibraryUseCase.kt
│       │   │   │       │   └── CalculateStatisticsUseCase.kt
│       │   │   │       │
│       │   │   │       └── taste/
│       │   │   │           ├── CalculateTasteProfileUseCase.kt
│       │   │   │           └── GetRecommendationsUseCase.kt
│       │   │   │
│       │   │   ├── data/
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZ UYGULAMALARI
│       │   │   │   │   ├── MediaRepositoryImpl.kt
│       │   │   │   │   ├── LibraryRepositoryImpl.kt
│       │   │   │   │   ├── ProfileRepositoryImpl.kt
│       │   │   │   │   ├── PreferencesRepositoryImpl.kt
│       │   │   │   │   └── BackupRepositoryImpl.kt
│       │   │   │   │
│       │   │   │   ├── local/
│       │   │   │   │   ├── database/
│       │   │   │   │   │   ├── CinethosDatabase.kt      // Room veritabanı
│       │   │   │   │   │   ├── dao/
│       │   │   │   │   │   │   ├── MediaDao.kt
│       │   │   │   │   │   │   ├── LibraryDao.kt
│       │   │   │   │   │   │   ├── PersonDao.kt
│       │   │   │   │   │   │   └── ProfileDao.kt
│       │   │   │   │   │   ├── entity/
│       │   │   │   │   │   │   ├── MediaEntity.kt
│       │   │   │   │   │   │   ├── LibraryEntity.kt
│       │   │   │   │   │   │   ├── PersonEntity.kt
│       │   │   │   │   │   │   └── ProfileEntity.kt
│       │   │   │   │   │   ├── converter/               // TypeConverter'lar
│       │   │   │   │   │   ├── migration/               // Room migration'ları
│       │   │   │   │   │   └── DatabaseModule.kt        // DI modülü
│       │   │   │   │   │
│       │   │   │   │   └── preferences/
│       │   │   │   │       ├── DataStoreManager.kt
│       │   │   │   │       ├── UserPreferences.kt
│       │   │   │   │       └── ThemePreferencesDataSource.kt
│       │   │   │   │
│       │   │   │   ├── remote/
│       │   │   │   │   └── tmdb/
│       │   │   │   │       ├── TmdbApi.kt
│       │   │   │   │       ├── TmdbService.kt
│       │   │   │   │       ├── dto/
│       │   │   │   │       │   ├── MovieDto.kt
│       │   │   │   │       │   ├── TvDto.kt
│       │   │   │   │       │   ├── PersonDto.kt
│       │   │   │   │       │   └── CreditsDto.kt
│       │   │   │   │       ├── mapper/                  // DTO → Domain
│       │   │   │   │       └── TmdbModule.kt            // DI modülü
│       │   │   │   │
│       │   │   │   └── mapper/                          // Genel mapper'lar
│       │   │   │       ├── MediaMapper.kt
│       │   │   │       ├── LibraryMapper.kt
│       │   │   │       └── ProfileMapper.kt
│       │   │   │
│       │   │   ├── feature/
│       │   │   │   │
│       │   │   │   ├── home/
│       │   │   │   │   ├── HomeScreen.kt
│       │   │   │   │   ├── HomeViewModel.kt
│       │   │   │   │   ├── HomeUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── explore/
│       │   │   │   │   ├── ExploreScreen.kt
│       │   │   │   │   ├── ExploreViewModel.kt
│       │   │   │   │   ├── ExploreUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── taste/
│       │   │   │   │   ├── TasteScreen.kt
│       │   │   │   │   ├── TasteViewModel.kt
│       │   │   │   │   ├── TasteUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── library/
│       │   │   │   │   ├── LibraryScreen.kt
│       │   │   │   │   ├── LibraryViewModel.kt
│       │   │   │   │   ├── LibraryUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── search/
│       │   │   │   │   ├── SearchScreen.kt
│       │   │   │   │   ├── SearchViewModel.kt
│       │   │   │   │   ├── SearchUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── detail/
│       │   │   │   │   ├── DetailScreen.kt
│       │   │   │   │   ├── DetailViewModel.kt
│       │   │   │   │   ├── DetailUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── series/
│       │   │   │   │   ├── SeriesDetailScreen.kt
│       │   │   │   │   ├── SeasonScreen.kt
│       │   │   │   │   ├── EpisodeScreen.kt
│       │   │   │   │   └── SeriesUiState.kt
│       │   │   │   │
│       │   │   │   ├── universes/
│       │   │   │   │   ├── UniversesScreen.kt
│       │   │   │   │   ├── UniverseDetailScreen.kt
│       │   │   │   │   └── UniverseViewModel.kt
│       │   │   │   │
│       │   │   │   ├── profile/
│       │   │   │   │   ├── ProfileScreen.kt
│       │   │   │   │   ├── ProfileViewModel.kt
│       │   │   │   │   ├── ProfileUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── settings/
│       │   │   │   │   ├── SettingsScreen.kt
│       │   │   │   │   ├── SettingsViewModel.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── operations/
│       │   │   │   │   ├── OperationsCenterScreen.kt
│       │   │   │   │   ├── OperationsViewModel.kt
│       │   │   │   │   ├── OperationsUiState.kt
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   └── about/
│       │   │   │       ├── AboutScreen.kt
│       │   │   │       ├── AboutViewModel.kt
│       │   │   │       ├── OpenSourceLicensesScreen.kt
│       │   │   │       ├── LegalDocumentsScreen.kt
│       │   │   │       └── FeedbackScreen.kt
│       │   │   │
│       │   │   ├── service/
│       │   │   │   │
│       │   │   │   ├── backup/
│       │   │   │   │   ├── BackupManager.kt
│       │   │   │   │   ├── ExportManager.kt
│       │   │   │   │   ├── ImportManager.kt
│       │   │   │   │   └── BackupValidator.kt
│       │   │   │   │
│       │   │   │   ├── cache/
│       │   │   │   │   ├── CacheManager.kt
│       │   │   │   │   └── ImageCacheManager.kt
│       │   │   │   │
│       │   │   │   ├── worker/
│       │   │   │   │   ├── BackupWorker.kt
│       │   │   │   │   ├── SyncWorker.kt
│       │   │   │   │   └── CacheCleanupWorker.kt
│       │   │   │   │
│       │   │   │   └── task/
│       │   │   │       ├── TaskManager.kt
│       │   │   │       ├── TaskState.kt
│       │   │   │       └── TaskType.kt
│       │   │   │
│       │   │   ├── di/
│       │   │   │   ├── AppModule.kt
│       │   │   │   ├── RepositoryModule.kt
│       │   │   │   ├── NetworkModule.kt
│       │   │   │   ├── DatabaseModule.kt
│       │   │   │   └── UseCaseModule.kt
│       │   │   │
│       │   │   └── common/
│       │   │       ├── result/
│       │   │       │   ├── AppResult.kt                   // Success/Error/Loading
│       │   │       │   └── AppError.kt                    // Hata kategorileri
│       │   │       ├── formatting/
│       │   │       │   ├── DateFormatter.kt
│       │   │       │   └── NumberFormatter.kt
│       │   │       └── extensions/
│       │   │
│       │   ├── res/
│       │   │   ├── drawable/
│       │   │   │   ├── cinethos_mark.png                  // TEK marka kaynağı
│       │   │   │   ├── ic_home.xml
│       │   │   │   ├── ic_explore.xml
│       │   │   │   ├── ic_search.xml
│       │   │   │   ├── ic_library.xml
│       │   │   │   └── ic_profile.xml
│       │   │   ├── mipmap/
│       │   │   ├── values/
│       │   │   │   ├── strings.xml
│       │   │   │   ├── colors.xml                         // Sadece sistem penceresi için
│       │   │   │   ├── themes.xml                         // Koyu parent (flaş önleme)
│       │   │   │   └── dimens.xml
│       │   │   ├── values-tr/
│       │   │   │   └── strings.xml
│       │   │   └── raw/
│       │   │
│       │   ├── test/                                      // Unit testler
│       │   │   └── java/app/cinethos/mobile/
│       │   │       ├── domain/
│       │   │       ├── data/
│       │   │       ├── feature/
│       │   │       └── testutil/
│       │   │
│       │   ├── androidTest/                               // Enstrümantasyon testleri
│       │   │   └── java/app/cinethos/mobile/
│       │   │       ├── database/
│       │   │       ├── navigation/
│       │   │       ├── backup/
│       │   │       └── ui/
│       │   │
│       │   └── debug/                                     // Mock veriler (sadece debug)
│       │       ├── java/app/cinethos/mobile/
│       │       │   └── mock/
│       │       │       └── MockCatalog.kt                 // TEK örnek katalog
│       │       └── res/
│       │
│       ├── docs/
│       │   ├── architecture/
│       │   │   ├── ARCHITECTURE.md
│       │   │   ├── DATA_FLOW.md
│       │   │   ├── NAVIGATION.md
│       │   │   ├── DATABASE_SCHEMA.md
│       │   │   └── ERROR_HANDLING.md
│       │   │
│       │   ├── development/
│       │   │   ├── BUILD_GUIDE.md
│       │   │   ├── TESTING_GUIDE.md
│       │   │   └── RELEASE_GUIDE.md
│       │   │
│       │   ├── security/
│       │   │   └── SECURITY_POLICY.md
│       │   │
│       │   └── roadmap/
│       │       └── ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md
│       │
│       ├── gradle/
│       ├── build.gradle.kts
│       ├── settings.gradle.kts
│       ├── gradle.properties
│       ├── gradle/libs.versions.toml
│       ├── .gitignore
│       └── README.md
```

### 8.1 Dosya ağacıyla ilerleme takibi

- Hedef ağaçta olup Android deposunda bulunmayan dosya/klasör: **henüz uygulanmadı** veya **tasarımda opsiyonel** olarak sınıflandırılır; doğrudan eksik hata sayılmaz.
- Android deposunda bulunup hedef ağaçta yer almayan dosya/klasör: **mevcut ama hedefte tanımlı değil** olarak işaretlenir; silinmesi veya taşınması otomatik önerilmez.
- Aynı sorumluluğu üstlenen farklı konumlardaki dosyalar: **olası mimari çakışma** olarak incelenir.
- Hedef ağaçta tanımlı bir dosya mevcutsa bile, içeriği ve test kanıtı incelenmeden tamamlandı kabul edilmez.
- Her tree audit kaydında kaynak branch, commit SHA, denetim tarihi ve eklenen/değişen/silinen/taşınan dosya listesi bulunur.

### 8.2 Hedef ağaç denetim matrisi

| Alan | Hedef sorumluluk | Denetimde aranacak kanıt |
|---|---|---|
| Uygulama girişi | `MainActivity.kt`, `CinethosApp.kt` | Activity yalnızca Compose girişini yapar; Application başlangıç/DI sorumluluğu nettir |
| Core navigation | Rotalar, NavHost, aksiyonlar | Tip güvenli rotalar, tek navigasyon sahibi, geri yığın testi |
| Design system | Tema, tokenlar, ortak bileşenler | Tek renk/tipografi/ölçü kaynağı, erişilebilirlik ve screenshot kanıtı |
| Domain | Model, repository sözleşmeleri, use case | Android/Compose bağımlılığı olmayan iş kuralları ve birim testleri |
| Data | Repository implementasyonları, Room, DataStore, TMDB, mapper | Local-first davranış, migration, DTO/domain ayrımı, hata ve cache politikası |
| Feature | Ekran, ViewModel, UiState, feature bileşenleri | Ekran başına durum sahipliği, loading/empty/error, UI testleri |
| Service | Backup, cache, worker, task | Kalıcılık, retry/cancel, idempotency, veri güvenliği |
| DI | App, repository, network, database, use case modülleri | Tekrarsız binding, scope/lifecycle doğruluğu |
| Common | Result/error, formatting, extensions | Genel amaçlı sınıfların gerçekten ortak olması; feature kodunun buraya yığılmaması |
| Resources | Marka, ikon, strings, tema kaynakları | Tek marka kaynağı, TR/EN kapsamı, sistem pencere teması |
| Tests | Unit ve instrumentation testleri | Domain/data/feature, DB, navigation, backup ve UI senaryoları |
| Docs | Architecture, development, security, roadmap | Dokümanların gerçek kod ve komutlarla tutarlı olması |

### 8.3 Dosya ağacı denetim kaydı

| Tarih | Kaynak branch / commit | Eklenen | Değişen | Silinen/taşınan | Sonuç |
|---|---|---|---|---|---|
| 2026-12-29 | Hedef taslak / `f7c8da7c87801a328fa4956713a5a70e19268af7` | Henüz fiilî karşılaştırma yapılmadı | — | — | Hedef ağaç takip dosyasına gömüldü; kaynak Android ağacıyla fark analizi bekliyor |

