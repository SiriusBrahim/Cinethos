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


## 2026-12-31 — Design consistency audit and verification delta

Validated source HEAD: `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`. [CI run 52873048340 / #398](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped because it is manually dispatched.

### Findings addressed

- **Color system (P0):** expanded bottom bar tabs used fixed `#EDE7FF`/`#7D8597` instead of palette tokens. In Light mode the selected icon had very low contrast and accent changes did not apply. Tabs now use `palette.accent`/`palette.textSecondary`; capsule and pill highlights follow dark/light divider/accent tokens. Verified by `BottomBarThemeColorTest`.
- **Color system / theme roles (P1):** `CinethosAboutTheme` always built a dark Material scheme. It now selects light or dark scheme from the active palette and maps surface variant/outline roles.
- **Typography (P0/P1):** 48 `10.sp` declarations in 12 files violated the documented 11sp minimum. All were raised to 11sp and tight line heights adjusted.
- **Components / dialogs (P1):** seven AlertDialogs used mixed surfaces, title sizes and button weights. They now share elevated background, title/content colors and 18sp SemiBold titles; Touch/About/Settings/Operations lists also align their option rows.
- **Touch targets (P1):** remaining sub-48dp custom controls on Explore, Taste, Settings, Operations, Home, About and Detail screens now reserve at least 48×48dp. Visual-only badges use an outer 48dp hit area to keep their visual size.
- **Motion (P1/P2):** primary auxiliary/universe route transitions and Settings inner page transitions now use 0ms durations under reduced motion; bottom bar support remains unchanged.

### Verification

- New tests: 2 JVM in `BottomBarThemeColorTest`, 2 JVM in `NavigationTransitionTest`, 1 Compose UI in `TastePillTouchTargetTest`. Existing assertions were not weakened.
- Local pre-push: `testDebugUnitTest` (27 tests, 0 failures), `compileDebugAndroidTestKotlin`, `lintDebug` and `git diff --check` passed; local emulator execution was not possible without KVM.
- Target inventory remains 162 entries, statuses H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%** progress; current tree has 128 records (82 blobs + 46 folders), 41 main Kotlin, 6 unit-test Kotlin, 4 androidTest Kotlin files.

### Remaining audit findings (not closed by this package)

- **P1/P2 typography hierarchy:** screen titles still vary 19/20/22/26/30sp and section headers vary between 12sp uppercase and 18sp bold with no shared typography scale tokens; 4sp spacing scale is not centralized.
- **P2 radius:** standard card radius is 16dp, but 13/14/15/17/18dp card outliers remain in About, Settings, Operations, SeriesDetail, AuxiliaryScreens and StatePanels.
- **P2 color:** Detail match category badge colors are fixed hex values while Taste match tiers map to palette tokens; artwork fallback gradients and legacy `CinethosColors`/`DetailColors` preview objects remain dark-only.
- **P2 motion:** Home crossfade/hero, Detail continuous animations and Taste feedback animations still ignore reduced motion.
- **P2 accessibility strings:** several content descriptions in `AppBars.kt`, `TasteComponents.kt` and aux/About components are hardcoded Turkish rather than string resources.
- **Not yet verified:** physical-device rendering, TalkBack traversal, large-font/landscape matrix, and Light/Dark/OLED visual comparison. Local emulator unavailable (no KVM); CI supplies automated evidence only.


## 2026-12-31 — Shared tokens, reduced motion and accessibility delta

Validated source HEAD: `ce4d5c8610fab92fd7de36f0260a1acd3b353610`. [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped (manual workflow).

### Findings addressed

- **Typography:** Added central `CinethosTypography` scale (Display 32 Bold → Caption 11 Medium; min 11sp); converted screen/section/card/dialog headings and 11/12sp text to shared styles; no explicit `fontSize < 11sp` remains.
- **Shapes and spacing:** Added `CinethosShapes` and 4dp `CinethosSpacing`; replaced card radius outliers 13/14/15/17/18dp with 16dp `Large`, small surfaces with `Medium`/`Small`, and pill chips with `Pill`; compact 4–10dp badges/glyphs remain justified visual exceptions.
- **Theme tokens:** Added `onAccent` and five match-category colors for Light/Dark/OLED; OLED background is `Color.Black`; feature palettes bridged to central match colors. Removed legacy `CinethosColors` and `DetailColors`; previews and fallbacks use `CinethosTheme`/palette-derived colors. Settings switch/selected/avatar and Profile avatar/favorite colors use palette tokens. Fixed artwork poster gradients, scrims, rating gold and theme-preview swatches are intentionally retained for visual/media contrast and preview meaning.
- **Reduced motion:** Home/Detail ambient and aperture infinite animations do not start under reduced motion; Crossfade/color/spring/AnimatedContent durations become 0/static; Operations section/export transitions are static or immediate; AppNavHost bottom-bar visibility has no enter/exit animation; Taste feedback stays static and longer. BottomBar, navigation and About reduced-motion behavior remains intact.
- **Accessibility:** Hardcoded Turkish visibility labels moved to `values/strings.xml` (English) and `values-tr/strings.xml` (Turkish) with formats. Taste tier/filter chips expose selected semantics and 48dp touch target; `CinethosBrandMark` uses `app_name`. Decorative icons remain `contentDescription = null`.
- **Dialogs:** Remaining dialog titles in Library/Detail/About were moved to `CinethosTypography.TitleMedium`; containers already used palette elevated surfaces.

### Verification and remaining audit findings

Local `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug` succeeded with 32 JVM tests and no failures; static scans found zero legacy palette refs, zero target radius outliers, zero explicit fontSize below 11sp and zero Turkish hardcoded contentDescription literals; `git diff --check` clean. Local emulator UI execution was not possible (no KVM); CI emulator job passed.

**Remaining audit findings:** physical-device screenshots/TalkBack traversal, all-screen large-font and landscape overflow checks, Light/Dark/OLED visual comparison and theme file split (`Typography.kt`/`Shapes.kt`/`Dimensions.kt`/`Color.kt`) are still open. Compact radius/glyph exceptions and fixed artwork/poster/preview swatch colors need visual sign-off. Preview-only feature palette defaults and local compact font sizes remain outside the central tokens.


## 2027-01-01 — Post-audit integrated UI remediation delta

Validated source HEAD: `fa953da707a510fde665f3ed50b98a157ea22f33`; starting `284ba6a89e97ad8fadfda44c3b405c9e71c07191`. [CI Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) passed JVM unit tests (36, 0 failures) and Compose UI emulator tests (28 tests in 7 files); Native Home APK was skipped as a manual workflow.

| Audit finding | Closure status | Evidence |
|---|---|---|
| Responsive layouts only in Library filters | Closed for covered screens: shared `CinethosLayout.kt` + responsive roots/adaptive columns across Home, Collections, Library, Profile, Taste, Explore, Search, SeriesDetail, Detail, Settings, About, Operations, Auxiliary | `ResponsiveUiMatrixTest` (6) + `CinethosLayoutTest` (2) + CI emulator |
| Typography scattered direct `fontSize` | Closed: semantic typography roles/aliases + `CinethosMaterialTypography`; direct screen `fontSize =` count 0 | `CinethosDesignSystemTest` 7 JVM + source scan |
| Radius/spacing outliers | Closed in audited screens: semantic radius aliases and 4dp spacing roles; remaining numeric shapes only compact badges/preview glyphs | `CinethosDesignSystemTest` + source scan |
| 48×48dp targets | Expanded source updates and tests; new PosterCard/collection chip assertions, existing topbar/taste/library tests preserved | `AccessibilityAndMotionUiTest` + existing Compose UI tests + CI emulator |
| TalkBack/semantics | Automated semantics expanded (roles, selected, stateDescription, localized descriptions, decorative null); physical TalkBack not done | Compose semantics tests; unverified on device |
| Reduced Motion | Home ambient + Detail ambient/aperture infinite animations honor existing `rememberReducedMotion()`; existing handling retained; tested via isolated override tags | `AccessibilityAndMotionUiTest` (6) + CI emulator |
| Accessibility string resources | 10 new EN/TR `a11y_*` keys with format parity and composite nav description resource | `CinethosDesignSystemTest` parity test |
| Light/Dark/OLED | Automated contrast matrix across 3 modes × 4 accents ≥4.5:1 for core text/accent/status colors; light violet accent adjusted; OLED true black preserved | JVM contrast test; visual screenshot comparison not done |
| Responsive test matrix | Covered exact combinations listed in file tree addendum: phone widths 320–412 × font scales 1.0–2.0 for collections, Library phone/tablet/wide/empty, Home/Detail/Taste/Explore/Profile/Series/Search/Settings/Operations/About at 320×720@2.0 and 840×400@2.0 etc. | Compose UI emulator CI |
| Remaining / unverified | Physical-device rendering, TalkBack traversal, screenshot-based theme comparison, dialog/BottomSheet/keyboard matrix, standalone ReleaseNotes/Feedback/License matrix, divider contrast visual review, OEM behavior | Not done; do not treat automated tests as device visual acceptance |

Notes: `expanded` semantics property was unavailable in the project Compose version, so expandable states use localized `stateDescription`; decorative icons remain null. Automated contrast matrix does not cover screenshots or subtle divider lines at 3:1. Source tree: 134 recursive records (88 blobs + 46 folders); target 162 entries unchanged, **9.10%** progress; local `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug` and `git diff --check` passed; local emulator unavailable (no KVM).


Bu bölüm, UI denetiminde son responsive matris, tema ekran görüntüleri ve görsel düzeltmelerin son durumunu günceller.

## 2027-01-02 — Nihai responsive, erişilebilirlik ve görsel kabul paketi CI doğrulaması

- **Başlangıç / bitiş kod HEAD:** `dae058851f9fe05af148014a64431bf8271ea1b2` → `8ca5aacc3efa0316de60662a340aabdc5f4cb7ba` (`Android_final`). Ana paket kodu `67740a83` commit'iyle, CI/test/ölçüm ve görsel düzeltmeleri ise `f464b4f8`, `32100306`, `cd38a864`, `0faea50f`, `58d30593`, `43f6e0d5`, `3afdeeae`, `50d535e8` ve `8ca5aacc` commit'leriyle geldi. Bu belge güncellemesi kod değişikliği olmadan ayrı bir commit'tedir.
- **CI:** [Run 53222719520](https://github.com/SiriusBrahim/Cinethos/actions/runs/53222719520) (#410) — `Run JVM unit tests` = `success` (38 JVM testi, 8 dosya, 0 hata); `Run Compose UI tests on emulator` = `success` (34 enstrümantasyon testi, 10 test sınıfı + 1 ölçüm yardımcısı, 11 dosya, 0 hata); `Build native Home APK` = `skipped` (yalnız manuel `workflow_dispatch`; test başarısı sayılmaz).
- **CI artifact kanıtı:** `cinethos-theme-screenshots` (artifact 18435426108, 39 PNG: 13 ekran × Light/Dark/OLED) ve `cinethos-instrumentation-reports` (artifact 18434513198) aynı CI çalışmasında üretildi.
- **Gerçek ağaç ve envanter:** 140 recursive kayıt = 93 blob + 47 klasör; `android/app/src/main` 42 Kotlin, `src/test` 8 Kotlin, `src/androidTest` 11 Kotlin dosyası (10 test sınıfı + `LayoutAcceptance.kt`). Yeni dosyalar: `.github/scripts/run-android-instrumentation.sh`, `LayoutAcceptance.kt`, `LocalizationUiTest.kt`, `ScreenAcceptanceUiTest.kt`, `ThemeScreenshotTest.kt`; bunlar test/CI yardımcılarıdır, hedef envanter paydasına eklenmez. Hedef 162 girdi, durum dağılımı H=117, M=39, G=2, K=0, T=4, E=0, X=0 ve eşit ağırlıklı ilerleme **%9.10** olarak korunur (hedef dosya durumları bu pakette değişmedi).
- **Responsive matris (risk tabanlı, gerçek ölçüm):** Telefon genişlikleri 320/360/393/412dp, tablet 600/840dp; font ölçekleri 1.0/1.3/1.5/2.0; yatay 840×400dp dahil. `ResponsiveUiMatrixTest` (6 test) koleksiyon ekranlarını telefon genişliği × font ölçeği çaprazında; Library, Home/Detail, Taste/Explore/Profile/Series/Search/Settings/Operations ve About ekranlarını risk tabanlı seçilmiş konfigürasyonlarda (ör. 320×720/2.0, 393×720/1.0, 600×800/1.5, 840×400/2.0) ölçer. `ScreenAcceptanceUiTest` (4 test) yardımcı ekranlar + About alt ekranlarını (ReleaseNotes/Feedback/License/Terms/Privacy), Library kaldırma diyaloğu, Detail puanlama ve Taste eşleşme diyaloğunu ve Search/Feedback alanlarının 320×720dp + 2.0 fontta kullanılabilirliğini kapsar. Ölçüm yalnız kök görünürlüğüne bakmaz: `LayoutAcceptance.assertLayoutAcceptance` tüm bu ekranlarda tıklanabilir düğümlerin gerçek 48×48dp sınırlarını, yatay taşmayı (kaydırılabilir eksen hariç) ve metin kırpmasını gerçek satır uzanımları (`getLineRight/getLineLeft`, paragraf yüksekliği, `didExceedMaxLines`) ile denetler. BottomSheet, gerçek IME animasyonu ve tüm ekranların tüm genişlik × font çaprazı bu otomatik matrisin dışında olup açık kalan kabul maddeleridir.
- **48×48dp kapsamı:** Material `Button`/`TextButton` varsayılan 40dp yüksekliği, diyalog/aksiyon kullanımlarının tamamında (19 kullanım; OperationsCenter, SettingsFlow, CinethosScreenStates, Library, Detail, TasteComponents, AboutFlow, AboutSubscreens) `heightIn(min = 48.dp)` ile 48dp'ye çıkarıldı. Profil ayarları `IconButton`'ı da 40dp'den 48dp'ye çıkarıldı. Mevcut kompakt kontroller ve yeni eklenen kapsam ölçümü, test edilen ekran matrislerindeki tüm tıklanabilir düğümleri denetler; bu, her ekranın her durumunun fiziksel cihazda ayrı ayrı denetlendiği anlamına gelmez.
- **Erişilebilirlik ve yerelleştirme:** `DetailWatchState`, `LibraryWatchStatus`, `LibraryStatusFilter`, `SeriesEntryStatus`, `TasteMatchTier` başlığı, Search sıralama etiketleri, Library filtre başlıkları, Operations dışa aktarma etiketi ve Taste sıralama etiketi `labelRes()`/`titleRes()` + `@Composable localizedLabel()` üzerinden TR/EN kaynaklarına bağlandı. `values/strings.xml` ve `values-tr/strings.xml` dosyalarına 29 yeni anahtar eklendi (her iki dosyada 75 anahtar); JVM parite testi ve dinamik durum eşleme testleri (`dynamicAccessibilityLabelsMapToDistinctLocalizedResources`) ile `LocalizationUiTest.watchStateLabelsAndCombinedDescriptionFollowSelectedLanguage` bunu doğrular. Ortak alıntı sözcük `library_filter_format` "TR farklı olmalı" kontrolünden bilinçli olarak hariç tutulur. Dokunulan Kotlin dosyalarında kullanıcıya görünen erişilebilirlik/durum metinleri için sabit metin bırakılmadı; `rememberReducedMotion()` hareket azaltma davranışı testlerle korunur.
- **Spacing token kullanımı ve istisnalar:** `CinethosSpacing` token'ları 15 ana ekran dosyasında uygulandı; statik `primaryScreensUseCentralSpacingTokens` testi ana ekranlarda merkezi token kullanımını denetler. Tüm dp değerlerini 4'ün katına zorlamak yerine poster/backdrop gradyanları, dekoratif glyph/overlay boyutları, Canvas geometri oranları ve bileşene özel kompakt ölçüler bilinçli istisna olarak bırakıldı.
- **Görsel kanıt ve inceleme:** `ThemeScreenshotTest` 393×852dp, density 1, fontScale 1, reduced motion açık ve varsayılan İngilizce ile 13 ekranı (home, library, library_filtered, library_empty, taste, explore, profile, detail, series_detail, search, settings, operations, about) Light/Dark/OLED temalarında gerçek Compose render olarak üretir. 39 PNG indirildi; Home/Dark/OLED, Detail/Dark/OLED, Library, Taste, Series, About, Explore, Profile, Search, Settings ve Operations ekranları incelendi (görsel inceleme, aynı ekran içerikli önceki CI artifact 18434191358 üzerinden yapıldı; son çalıştırmada değişen tek ekran kodu Profile ayarları düğümüdür). İncelemede bulunan Home ve SeriesDetail hero kontrast sorunları, Taste tek kart genişliği ve Home hero'daki siyah radyal leke düzeltildi; son Home Light/Dark/OLED ve Library Light görüntüleri temiz doğrulandı. Bu görüntüler emülatör Compose test çıktısıdır; fiziksel cihaz görsel kabulü değildir.
- **Yerel ön kontroller:** `assembleDebug`, `testDebugUnitTest` (38 test, 0 hata), `compileDebugAndroidTestKotlin`, `lintDebug` ve `git diff --check` başarılı; yerel emülatör/KVM olmadığı için enstrümantasyon yalnız CI emülatöründe koştu.
- **Doğrulanmayan / açık kalanlar:** Fiziksel Android cihazda gerçek TalkBack oturumu, gerçek IME animasyonu, OEM klavye/geri tuşu davranışı ve cihaz üzerinde Light/Dark/OLED görsel kabulü yapılmadı. Otomatik emülatör testleri ve ekran görüntüleri bunların yerine geçmez. Hedef mimari dosya bölünmesi ve hedef envanterdeki diğer açık dosyalar bu paketin kapsamı dışındadır.
