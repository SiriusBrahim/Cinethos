# Cinethos Android — A1 Arayüz Kapsam Denetimi

**Dal:** `Android_final`  
**Denetim tarihi:** 21 Aralık 2026  
**Platform:** Native Android · Kotlin · Jetpack Compose  
**Kapsam:** Görsel ekran tasarımları ve temel ekranlar arası gezinme. Gerçek API, veritabanı, senkronizasyon ve kalıcı kullanıcı verisi bu denetimin dışındadır.

## Sonuç

`ANDROID_FINAL_VISUAL_DESIGN_REFERENCE.md` içindeki 17 sayfalık görsel referans, aşağıdaki ekran ve yüzeylerle karşılanmıştır. Bu, tasarım prototipi kapsamının tamamlandığı anlamına gelir; gerçek servis entegrasyonu veya tüm etkileşimlerin kalıcı çalıştığı anlamına gelmez.

## Ekran envanteri

| Referans | Ekran / yüzey | Uygulama karşılığı | Durum |
|---:|---|---|---|
| 1 | Uygulama ikonu ve marka | Launcher varlıkları, uygulama içi marka işareti | Mevcut |
| 2 | Sol sidebar | `CinethosSidebarContent` | Mevcut; menü bağlantıları tamamlandı |
| 3 | Ana Sayfa | `HomeScreen.kt` | Mevcut |
| 4 | Keşfet | `explore/CinethosExploreScreen.kt` | Mevcut |
| 5 | Ara | `SearchPrototype` | Genişletildi: tür filtreleri, örnek sonuç ızgarası, boş sonuç ve detay yönlendirmesi |
| 6 | Kütüphane | `LibraryScreen.kt` | Mevcut |
| 7 | Profilim | `ProfileScreen.kt` | Mevcut |
| 8 | İçerik detay | `DetailScreen.kt` | Mevcut; puanlama ve listeye ekleme eylemleri eklendi |
| 9 | Zevkim | `taste/TasteScreen.kt` | Mevcut |
| 10 | Seriler ve Evrenler | `AuxiliaryScreens.kt / SeriesOverview, SeriesDetail` | Eklendi |
| 11 | İzleme istatistikleri | `AuxiliaryScreens.kt / StatisticsPage` | Eklendi |
| 12 | İşlem merkezi | `AuxiliaryScreens.kt / OperationsPage` | Eklendi |
| 13 | Yedekleme ve veri senkronizasyonu | `AuxiliaryScreens.kt / BackupPage` | Eklendi |
| 14 | Ayarlar | `AuxiliaryScreens.kt / SettingsPage` | Eklendi |
| 15 | Hakkında | `AuxiliaryScreens.kt / AboutPage` | Eklendi |

## Gezinme kapsamı

- Beş ana alt navigasyon hedefi korunur: Ana Sayfa, Keşfet, Zevkim, Kütüphane ve Profil.
- Arama, üst çubuktan açılır; arama türleri Tümü, Filmler, Diziler, Kişiler ve Listeler olarak ayrılır.
- İçerik detayındaki oyuncu/kadro etkileşimleri, bağımsız İlişki Keşfi ekranı kaldırıldığı için şimdilik yeni bir ekrana yönlendirmez.
- Sidebar'da Seriler ve Evrenler, İzleme İstatistikleri, İşlem Merkezi, Yedekleme, Ayarlar ve Hakkında bağlantıları ilgili ekranı açar. İlişki Keşfi menüden ve uygulama rotalarından kaldırılmıştır.
- Ana alt navigasyon, ana ekran niteliğindeki yardımcı sayfalarda görünür; İşlem Merkezi, Yedekleme, Ayarlar ve Hakkında gibi ikincil sayfalarda gizlenir.
- Android geri davranışı açık detay/yardımcı ekranı kapatır.

## Tasarım prototipi sınırları

Aşağıdaki davranışlar bilerek gerçek servis gibi sunulmaz:

- Arama sonuçları, filmografi, evren içerikleri ve istatistikler örnek veridir.
- İçerik ve oyuncu puanları ekran içi yerel prototip durumudur; kalıcı kayda yazılmaz.
- Listeye ekleme seçimi görsel prototip durumudur.
- İşlem Merkezi'ndeki ilerleme göstergesi gerçek bir arka plan işi değildir.
- Yedekleme/senkronizasyon ekranındaki düğmeler servis bağlı olmadığını açıkça belirtir.
- Ayarlar ekranındaki anahtarlar kalıcı tercih saklamaz.
- Poster ve portre görsellerinde kullanılan gradyanlar, gerçek katalog görsellerinin yerini alan geçici tasarım yüzeyleridir.

## Tasarım kapsamı dışında kalan son kalite işleri

Bunlar yeni ekran eksikliği değil; A1 kabul/sağlamlaştırma kontrolüdür:

1. Her ekranın gerçek cihaz görüntüsünü 412dp referans ölçüsü ve dar ekranla karşılaştırmak.
2. Klavye açıkken arama ve metin alanlarının kullanılabilirliğini test etmek.
3. Uzun Türkçe başlıklar, küçük ekran, büyük yazı ölçeği ve erişilebilirlik etiketlerini denetlemek.
4. Yükleniyor, hata, boş veri ve görsel yüklenemedi durumlarını her veri odaklı ekranda tamamlamak.
5. Sabit üst/alt çubuk, sistem inset'leri ve kaydırma sonu boşluklarını cihazda doğrulamak.
6. Poster/backdrop/portre geçici yüzeylerini onaylı yüksek kaliteli görsel varlıklarla değiştirmek.
7. Android derlemesi ve gerçek cihaz gezinme testini tamamlamak.

## Kapsam kararı

A1 görsel ekran envanterinde, 17 sayfalık referansa göre ayrı tasarım karşılığı olmayan bir ana ekran kalmamıştır. Bundan sonraki çalışma yeni ekran eklemekten çok, görsel karşılaştırma, durum tasarımları, etkileşim sağlamlaştırma ve cihaz doğrulamasına odaklanmalıdır. Gerçek TMDB, Room/Supabase veri akışı, öneri algoritması ve yedekleme servisi bu görsel aşamaya dahil değildir.


## Ortak ekran durumları ve görsel hata yönetimi

Tüm veri odaklı ekranlarda kullanılmak üzere ortak `CinethosStatusPanel` ve `CinethosAsyncImage` bileşenleri eklendi.

- **Yükleniyor:** Markaya uygun yükleme göstergesi ve bağlama özel açıklama.
- **Boş:** İlgili ekrana göre anlamlı boş durum metni; filtre kaynaklı boşluklarda filtre temizleme eylemi.
- **Hata:** Açıklama ve yeniden deneme eylemi.
- **Görsel yüklenemedi:** Poster/backdrop yükleme sırasında geçici gösterge; hata veya URL yoksa baş harf, sinematik gradyan ve görsel hata etiketi.

Durum desteği eklenen ekranlar: Ana Sayfa, Arama, Keşfet, Zevkim, Kütüphane, Profil, İçerik Detayı ve yardımcı sayfa rotaları. Seri yardımcı detayları da bu rota durum sözleşmesini paylaşır. Kütüphane, Profil, Zevkim ve İçerik Detayı ViewModel durumları yükleniyor/hata/yeniden deneme alanlarını içerir.

Poster ve backdrop gösterimleri Ana Sayfa, Keşfet, Zevkim, Kütüphane ve İçerik Detayı ekranlarında ortak görsel bileşenine geçirildi. Bu sayede URL boş, ağ beklemede veya görsel hatalı olduğunda boş siyah alan yerine kontrollü tasarım gösterilir.

**Not:** A1 hâlâ örnek verilerle çalıştığından yükleniyor/hata durumları entegrasyon için hazır UI durumlarıdır; gerçek ağ isteği başlatmaz. Yeniden deneme davranışı mevcut prototip durumunu temizler. Gerçek retry, veri kaynağı bağlandığında ilgili repository çağrısına bağlanacaktır.


---

## Güncel kaynak denetimi — 29 Aralık 2026

**Kontrol edilen HEAD:** `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`  
**Kapsam:** Son arayüz commit'leri sonrası kaynak ağacı ve CI kanıtı; bu bölüm fiziksel cihaz testi değildir.

### Doğrulanan son değişiklikler

- İçerik detayında UYUM/TMDB/IMDb/CİNETHOS metrikleri kompakt düzene alındı; uyum puanına dokunulduğunda açıklama gösteriliyor.
- Uyum yüzdesi renk eşikleri 90+ yeşil, 75–89 turkuaz, 55–74 sarı, 35–54 turuncu, 0–34 kırmızı olarak tanımlandı.
- Detay ekranında geri düğmesi kaydırmadan bağımsız overlay olarak yerleştirildi; kenar sürükleme ile geri davranışı eklendi.
- Son MainActivity değişikliğinde Android navigation bar immersive olarak gizleniyor; kullanıcı kaydırmasıyla geçici görünür olabiliyor. Status bar görünür bırakıldı.
- Son değişikliklerin CI doğrulaması: [run 52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366) başarılı; `Assemble debug APK` ve `Upload debug APK` adımları geçti, `cinethos-home-debug-apk` artifact'i mevcut.

### Devam eden sınırlar

- Bu CI yalnızca debug APK derler; unit test, Compose UI test veya instrumentation test çalıştırmaz.
- Navigation bar'ın farklı OEM/Android sürümlerindeki davranışı ve detay ekranının son kaydırma alanı gerçek cihazda ayrıca doğrulanmalıdır.
- Örnek katalog/veri kullanan ekranlar gerçek TMDB veya kalıcı Room verisi sunmaz.
- Bu denetim, önceki 21 Aralık ekran envanterinin yerine geçmez; son commit'lerdeki değişiklikleri ekler. Eski envanterdeki her etkileşim bu turda yeniden cihaz üzerinde test edilmiş sayılmaz.


## 2026-12-29 navigasyon bağlantısı güncellemesi

UI envanterinde listelenen ana ve yardımcı ekranlar Navigation Compose NavHost rotalarına bağlandı. Explore rafları, ana sayfa koleksiyonları, auxiliary sayfalar ve seri evreni detay akışı back stack üzerinden yönetiliyor. Sidebar Ayarlar rotası ve geri dönüşü için emulator instrumentation testi eklendi.

- HEAD: `044c2193a4980e21462615fc881287ef3c2c6a12`
- [CI run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772): JVM Unit Tests ve Compose UI Tests on emulator `success`.
- Native Home APK `skipped` (manuel workflow); fiziksel cihaz doğrulaması yapılmadı.
- Bu doğrulama ekranların veri katmanı, tüm görsel parity kriterleri veya cihazlar arası davranışının tamamlandığı anlamına gelmez.


## 2026-12-31 responsive layout verification delta

The following component-level defects have now been corrected and verified on `Android_final`:

1. **Sidebar:** menu items scroll independently; brand and profile areas remain visible. Test selector uses a stable semantics tag. [CI run 52761398881](https://github.com/SiriusBrahim/Cinethos/actions/runs/52761398881) passed the JVM and Compose UI jobs.
2. **Drawer width:** compact widths are bounded by available screen width; tablet breakpoints remain 600dp/840dp. [CI run 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021) passed JVM and Compose UI jobs.
3. **Library filters:** under 520dp, count moves to a separate row and filter controls become horizontally scrollable; minimum 48dp control height is retained. The 320dp long-label scenario passed in [CI run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379).

The current validated source HEAD is `98ed0c5b3bd21ec5d08125508f1411656c54805d`. For run 52777940379, JVM unit tests and emulator Compose UI tests were successful; Native Home APK was skipped because it is a manual workflow. This is not a physical-device run.

**Not yet accepted:** all-screen responsive coverage at multiple widths/orientations/font scales, systematic 48×48dp target audit, TalkBack traversal, reduced-motion behavior, Light/Dark/OLED visual comparison, and OEM-specific system-bar behavior. Historical audit findings unrelated to the three fixes remain open until separately tested.


## 2026-12-31 — Touch target and typography verification delta

Validated HEAD: `e8321d4b58497d04556647a1196ac604a7c70bea`. [CI run 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped because it is manually dispatched.

The current component-level package adds minimum 48dp interactive bounds to Sidebar navigation rows, Home section/hero/genre actions, and Library taste/status/filter controls. Small text declarations changed from Home 7sp to 10sp and Detail/Profile 9sp to 11sp. The Home genre test scrolls the outer lazy list to the target section before resolving the chip and retains 48dp width/height assertions.

This does not close the full UI acceptance matrix. Physical-device hit testing, TalkBack, all-screen large-font/landscape layouts, collapsed-navigation discoverability, reduced-motion behavior, and Light/Dark/OLED visual comparison remain open. Local Gradle execution was unavailable; pre-push source/diff/static checks were performed.


## 2026-12-31 — Collapsed bottom navigation discoverability delta

Validated source HEAD: `92e60d9afd2ae9822fd89b346ad848a9eb2770b2`. [CI run 52859983745 / #397](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped because it is manually dispatched.

The compact bottom bar no longer shows only an unexplained selected icon. It shows the selected icon with an expand chevron in a 76dp pill that is bounded by available width, while the outer box remains 56dp tall and keeps at least a 48×48dp touch target. Compact semantics now use `Role.Button`, an expand `onClickLabel`, a combined selected+expand content description and a collapsed state description; decorative child icons are hidden from accessibility. The expanded tab row exposes an expanded state description while preserving existing tab role/selection semantics. Selection remains owned by `AppNavHost` and is covered by tests for collapse, expand and tab switching. Bottom bar transitions, pill index, tab bounce and icon tint/scale follow the system reduced-motion preference. System back behavior was left unchanged: collapse is chrome state, not a navigation layer.

Tests added: `BottomBarMetricsTest` (4 JVM tests) and `BottomBarCompactTest` (4 Compose UI tests). Local pre-push checks succeeded (`testDebugUnitTest` 23 tests, `compileDebugAndroidTestKotlin`, `lintDebug`, `git diff --check`); local emulator execution was not possible without KVM. This closes the component-level collapsed-navigation discoverability gap only. Physical-device hit testing, TalkBack traversal, all-screen large-font/landscape layouts, reduced-motion behavior outside the bottom bar, and Light/Dark/OLED visual comparison remain open.
