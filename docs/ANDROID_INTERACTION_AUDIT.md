# Android UI & Interaction Audit

- **Repository:** `SiriusBrahim/Cinethos`
- **Branch:** `Android_final`
- **Audited revision:** `d887f5c767279260c6c27c5c5db67f158b225a56`
- **Audit date:** 2026-12-22
- **Scope:** Native Android UI (Kotlin + Jetpack Compose), screen coverage, navigation wiring, visible controls, and prototype state behavior.

> This is a source-code review, not a completed emulator/device-driven UI automation run. A successful debug build confirms compilation, not that every interaction works at runtime. Findings below are based on the audited revision and should be rechecked as fixes land.

## Product scope and constraints

The current phase is **design and interactive prototyping only**. Do not introduce backend, Supabase, TMDB/API integration, production persistence, or real recommendation data as part of these fixes. Use sample data and local/in-memory state to make the UI flows demonstrable. Real data and TMDB integration are planned only after the complete UI design is finished.

The obsolete Relationship Discovery menu/screen was intentionally removed. Any reusable relationship logic belongs in the future recommendation system, not in the visible UI. Actor detail and actor-rating screens were also removed by product decision; their absence is not a design defect.

## Build status

The audited commit `d887f5c767279260c6c27c5c5db67f158b225a56` has a successful GitHub Actions debug build. The `Assemble debug APK` and `Upload debug APK` steps completed and produced the `cinethos-home-debug-apk` artifact.

Workflow: https://github.com/SiriusBrahim/Cinethos/actions/runs/50921233100

This does not replace runtime interaction, accessibility, responsive-layout, or real-device verification.

## Screen inventory

| Screen / surface | Audit result |
|---|---|
| App branding / launcher icon | Present |
| Sidebar | Present |
| Home | Present; several shelf/result actions are not wired |
| Explore | Present; several “see all” actions are not wired |
| Search | Present; people/list result routing is incomplete |
| Library | Present; state is not fully shared with other screens |
| Profile | Present but visually/content-wise incomplete versus the design reference |
| Media detail | Present; some actions remain local prototype state |
| Taste / Zevkim | Present |
| Series & Universes | Present; format filters are incomplete |
| Watch statistics | Present; period selection does not update the displayed sample metrics |
| Operations center | Present; pause/cancel controls do not manage actual operations |
| Backup | Present as a UI prototype; no backup service is expected in this design phase |
| Settings | Present; some rows/toggles are passive or incomplete |
| About | Present; several information rows are not linked |
| Actor detail / actor rating | Intentionally removed; not a missing-screen defect |

## Findings by priority

### P0 — Navigation and primary screen flows

#### Home
- “Sana Özel – Tümünü Gör”, “İzlemeye Devam Et – Tümünü Gör”, “Sinema Evrenleri – Tümünü Gör”, and “Yeni Eklenenler – Tümünü Gör” are connected to empty callbacks in the current wiring.
- “Bugün Ne İzlesem?” result does not receive the navigation callback needed to open its media detail.
- When the selected genre has no matches, the current fallback can show the full movie list. This makes the visible results contradict the selected filter.

**Expected design-phase behavior:** each shelf's “see all” action should open a corresponding sample-data listing/filtered view; lucky-draw result should open its detail; an empty filter result should show a proper empty state, not unrelated items.

#### Explore
- “Daha Fazlası / Tümünü Gör” shelf actions are wired to empty callbacks from the app-level route.
- Explore filters and card-level interactions exist, but users cannot navigate from every curated shelf to a complete shelf view.

**Expected design-phase behavior:** open a reusable listing view with the selected shelf/filter context and sample items.

#### Search
- Film and series results can navigate to media detail.
- Person results currently close search without opening a destination.
- List results are routed to media detail instead of a list-detail view.
- The “En uyumlu” sort choice does not implement a distinct match-based sort; other choices currently fall back to alphabetical behavior.

**Expected design-phase behavior:** add lightweight person/list result destinations or clearly designed placeholders, and make each sort option behave according to its label using sample data.

### P1 — State consistency and incomplete screen behavior

#### Library and shared media state
- Library status changes/removals are held in its own ViewModel state.
- Home/detail use a separate shared media-state bridge.
- Therefore, status changes made in Library may not be reflected consistently in Home and Detail.

**Expected design-phase behavior:** use one in-memory shared sample-state source across Home, Explore, Library, and Detail. This is UI prototype state only; do not add database/backend persistence now.

#### Media detail
- Watch status, rating, and favorites have local/prototype interactions.
- “Listeye Ekle” currently changes visible local state rather than demonstrating a complete shared list update.
- Actor favorite changes are not propagated into a shared sample state.
- Actor cards should respect the product decision to avoid opening removed actor-detail/rating screens.

#### Series & Universes
- Movie/series format filters update selection state but do not consistently filter the displayed items; the completed filter is the one with actual filtering behavior.

#### Watch statistics
- Period selection changes the selected period but the displayed sample metrics do not change with it.

#### Profile
The current screen primarily presents taste summary and watch statistics. The design reference calls for a fuller personal profile experience. Missing/underrepresented areas:
- Profile avatar and username.
- Personal cinema bio/description.
- Favorite media.
- Recent reviews.
- Activity/highlight cards.
- Access to profile settings.

Complete this screen using sample content and visual states only.

### P2 — Secondary controls and prototype affordances

#### Operations center
- Pause/cancel controls do not manage an actual in-memory operation lifecycle.

#### Backup
- Backup action currently opens an informational dialog rather than demonstrating a coherent preview/result flow.
- Backup settings are prototype-only. No real backup service should be added in this phase.

#### Settings
- Some settings are passive, including poster-quality and data/privacy-related rows.
- Controls should either change visible local sample preferences or be styled as clearly unavailable/future options.

#### About
- License, privacy, terms, and feedback rows are not all connected to destinations.
- Use in-app informational placeholder pages/dialogs where appropriate; do not introduce external service dependencies.

## Additional visual/runtime checks still required

These were not conclusively verified by source inspection alone:
- Detail-screen bottom navigation visibility versus the design reference.
- Search keyboard behavior and focus/clear interactions.
- Small screens, large font/display scaling, and long localized titles.
- Scroll interactions with the collapsing/compact bottom navigation.
- Touch target sizes, accessibility labels, and TalkBack traversal.
- Actual device/emulator execution of every menu, dialog, dropdown, and navigation path.

## Recommended remediation order

1. Complete the Profile screen design with sample data.
2. Wire Home “see all” actions and lucky-draw result navigation; correct empty-filter behavior.
3. Complete Explore shelf navigation to sample listing views.
4. Complete Search person/list routing and implement truthful sample sorting.
5. Unify in-memory media/watch/favorite state across Home, Explore, Library, and Detail.
6. Make Series & Universes filters and statistics period selection update displayed sample data.
7. Complete Operations, Backup, Settings, and About prototype interactions or clearly mark future-only options.
8. Run emulator/device UI verification, accessibility checks, and responsive-layout review; record results separately.

## Definition of done for this design phase

- Every visible actionable control either performs a coherent sample-data/local UI action or is clearly presented as unavailable/future functionality.
- Navigation never silently closes or routes to an unrelated screen.
- Filters and sort labels match the displayed results.
- Shared media state stays consistent across all relevant screens during the app session.
- Empty, loading, error, and image-fallback states are visually covered where applicable.
- The design reference's screen inventory is accounted for, with intentional product removals documented.
- No backend, TMDB, Supabase, or production persistence is introduced before the UI design phase is complete.


---

## Current source delta — 2026-12-29

**Current branch HEAD:** `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`  
**Latest validated build:** [GitHub Actions run 52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366) — success. The debug APK assemble and artifact upload steps passed; artifact `cinethos-home-debug-apk` is available.

### Changes since the 2026-12-22 baseline

- Detail screen score metrics were compacted and given a tap-to-explain interaction.
- Match-score color bands were normalized: 90+ green, 75–89 teal, 55–74 yellow, 35–54 orange, 0–34 red.
- Detail back navigation was moved to a scroll-independent overlay; edge-swipe back was added.
- The Android navigation bar is now hidden through immersive mode and can temporarily reappear on swipe; the status bar remains visible.

### Source-level architecture findings

- `MainActivity.kt` is still a large composition root (1,197 lines) containing app shell/navigation responsibilities; extraction into the target app/navigation structure remains open.
- `HomeScreen.kt` is 836 lines and `DetailScreen.kt` is 2,109 lines; both need responsibility-level decomposition rather than wholesale replacement.
- Explore repository still exposes `SampleExploreDataSource`; Taste uses sample data. These are prototype sources, not live catalog/recommendation integrations.
- Current Gradle dependencies do not establish Room, Navigation Compose, WorkManager, or a live TMDB/Supabase data layer.
- No `src/test` or `src/androidTest` source tree is present in the current recursive repository tree.

### Verification boundary

The latest workflow is a **debug build only**. It does not prove runtime navigation, immersive-bar behavior across devices, accessibility, unit/UI test coverage, or production readiness. All original findings above remain the 2026-12-22 baseline unless a later source-level change is explicitly listed here; no full device interaction sweep was performed for this delta.


## 2026-12-29 doğrulanmış navigasyon güncellemesi

Önceki denetimdeki “MainActivity navigation shell içinde / Navigation Compose yok” bulguları bu tarihteki Android_final HEAD için artık güncel değildir. Navigasyon sorumluluğu `core/navigation/` altına ayrıştırıldı; ana hedefler, Home koleksiyonları, Explore rafları, yardımcı sayfalar ve seri evreni detay rotası NavHost back stack'e taşındı. Geri tuşu önceliği `MainNavigationBackHandler.kt` içinde yönetiliyor.

İlgili doğrulama:
- HEAD: `044c2193a4980e21462615fc881287ef3c2c6a12`
- [CI run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772): JVM Unit Tests = `success`; Compose UI Tests on emulator = `success`.
- Yeni instrumentation testi sidebar üzerinden Ayarlar rotasına geçişi ve geri dönüşü doğruluyor.
- Native Home APK bu run'da `skipped`; workflow_dispatch ile ayrı çalıştırılmalıdır.
- Fiziksel cihaz, OEM geri hareketi, erişilebilirlik ve tüm ekranlar için uçtan uca etkileşim taraması yapılmadı.

Bu delta, önceki audit bulgularını silmez; yalnızca yukarıdaki navigation-shell tespitlerini güncel HEAD bakımından supersede eder.


## 2026-12-31 — Responsive interaction fixes verified

This addendum supersedes only the matching narrow-layout findings; the original 2026-12-22 audit remains a historical baseline for all other controls and flows.

- **Sidebar menu scrolling:** menu items occupy a vertically scrollable region while the brand header and profile card remain visible. A stable `sidebar-brand-title` test tag avoids ambiguous duplicate text matching. Verified by [CI run 52761398881](https://github.com/SiriusBrahim/Cinethos/actions/runs/52761398881) (JVM and Compose UI tests successful).
- **Drawer width:** `calculateDrawerWidth` now respects compact available width while preserving tablet breakpoints. Verified by [CI run 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021) (JVM and Compose UI tests successful).
- **Library count/filter row:** below 520dp the count is placed above a horizontally scrollable filter row; the 48dp minimum control height is retained. `LibraryResponsiveLayoutTest` exercises a 320dp width with a long selected genre. Verified by [CI run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379) (JVM and Compose UI tests successful).

The Library test initially exposed a matcher API issue and then an invalid second Activity `setContent` call. Those failures were corrected; the final test uses `createComposeRule()` to host isolated composable content. The failed runs remain historical evidence and are not represented as successful.

**Remaining checks:** full-screen responsive sweep (compact/standard/landscape/large font), touch-target audit, TalkBack, accessibility traversal, and physical-device/OEM verification remain open. These fixes do not establish that every visible control or every screen has passed interaction acceptance.


## 2026-12-31 — Touch target verification delta

The touch-target package was validated at HEAD `e8321d4b58497d04556647a1196ac604a7c70bea` by [CI run 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132): JVM unit tests and emulator Compose UI tests both passed; Native Home APK was skipped (manual workflow).

- Sidebar navigation rows, Home section/hero/genre actions, and Library taste/status/filter controls now declare minimum 48dp interactive bounds.
- The Home genre test scrolls the outer lazy list to the genre section before checking the chip, avoiding a query against an item that has not yet been composed. Its 48dp size assertions remain active.
- Home small text was raised from 7sp to 10sp; Detail/Profile declarations from 9sp to 11sp.
- This is component-level test evidence, not a full accessibility audit. Physical-device hit testing, TalkBack traversal, semantics labels, large font/display scaling, landscape layouts, and OEM behavior remain open.


## 2026-12-31 — Collapsed bottom navigation discoverability delta

Validated source HEAD: `92e60d9afd2ae9822fd89b346ad848a9eb2770b2`. [CI run 52859983745 / #397](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped (manual workflow).

Root cause: the collapsed `BottomBar` drew only the selected tab icon in a 56dp circle. It had no visual expand cue, exposed the selected label as if it were a regular selected `Role.Tab`, carried no collapsed/expanded state or expand action label, and duplicated the selected label on the child icon. Reduced motion and bounded compact width were also untested. The selected destination was already held in `AppNavHost` state, so it was preserved but not verified by tests.

Fixes:
- Compact surface is a 76dp pill (bounded by available width through `calculateCompactBottomBarWidth`) with the selected icon and an expand chevron; height remains 56dp and width stays at least 48dp on normal screens.
- Compact semantics: `Role.Button`, expand `onClickLabel`, `"<selected>, <expand>"` content description and collapsed `stateDescription`; decorative icons use `contentDescription = null`.
- Expanded row exposes `primary-navigation-expanded` and expanded `stateDescription`; tab semantics stay unchanged.
- Bottom bar visibility tween, pill position, tab bounce and tint/scale honor `rememberReducedMotion()`.
- Existing system back priority in `MainNavigationBackHandler` is unchanged; collapse is transient chrome state, not a back-stack layer.

Verification: 4 new JVM tests in `BottomBarMetricsTest` and 4 new Compose UI tests in `BottomBarCompactTest` cover collapsed affordance/semantics/touch target, expand and collapse selection retention, and 280dp layout without overflow. Local pre-push `testDebugUnitTest` (23 tests), `compileDebugAndroidTestKotlin`, `lintDebug` and `git diff --check` passed; local emulator tests were not possible without KVM and are covered by CI #397. Physical-device, TalkBack, large-font/landscape, reduced-motion outside the bottom bar, and theme validation remain open.


## 2026-12-31 — Design consistency interaction delta

Validated source HEAD: `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`. [CI run 52873048340 / #398](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped (manual workflow).

Root causes: interactive tab colors bypassed semantic palette tokens; many compact controls used padding-only hit areas; dialog surfaces/titles varied; About forced a dark Material scheme; primary route and Settings transitions used fixed durations regardless of system reduced-motion preference.

Fixes:
- Expanded bottom bar tabs use `palette.accent`/`palette.textSecondary` via `bottomBarIconTint`; capsule/pill highlights use dark/light palette tokens.
- Compact click targets in Explore, Taste, Settings, Operations, Home, About and Detail now reserve at least 48×48dp; decorative badges/bookmark icons keep their visual size inside a 48dp interactive wrapper.
- Dialog titles are 18sp SemiBold with shared elevated container and text colors across Detail, Library, Taste, About, Settings and Operations.
- `navigationTransitionDurations(reducedMotion)` returns 0ms slide/fade durations for auxiliary/universe routes; Settings nested page transitions use 0ms under reduced motion.
- About flow selects light/dark Material scheme from the active palette and provides surfaceVariant/outline roles.

Verification: `BottomBarThemeColorTest` (2 JVM), `NavigationTransitionTest` (2 JVM) and `TastePillTouchTargetTest` (1 Compose UI) were added. Local pre-push `testDebugUnitTest` (27 tests, 0 failures), `compileDebugAndroidTestKotlin`, `lintDebug` and `git diff --check` passed; local emulator execution was not possible without KVM and is covered by CI #398. Touch-target coverage for all remaining compact controls and physical-device, TalkBack, large-font/landscape, continuous-motion reduced-motion, and theme visual validation remain open.


## 2026-12-31 — UI tokens, reduced motion and accessibility interaction delta

Validated source HEAD: `ce4d5c8610fab92fd7de36f0260a1acd3b353610`. [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped (manual workflow).

Root causes: decorative and state animations bypassed the reduced-motion preference; legacy dark-only palette objects and fixed colors bypassed Light/Dark/OLED tokens; typography and card radii were local constants; user-facing accessibility labels were hardcoded Turkish.

Fixes:
- `CinethosTheme.kt` now exposes `CinethosTypography`, `CinethosShapes` and 4dp `CinethosSpacing`, plus palette `onAccent` and semantic match colors. Feature palettes bridge to the central values.
- Home/Detail continuous animations stop when motion is reduced; state transitions become 0ms/static. Operations transitions/export visibility, AppNavHost bottom-bar visibility and Taste feedback timing honor reduced motion. Functional selection/navigation feedback remains visible and interactive.
- `CinethosColors`/`DetailColors` removed; Detail match categories, image fallback, Settings controls/avatar and Profile avatar/favorite surfaces use palette tokens. Ops preview theme selects light/dark scheme from the global palette.
- Card/surface radii use shared tokens; 13/14/15/17/18/22/30dp outliers removed. Compact badges/glyphs and artwork/poster/preview swatches are documented exceptions.
- Accessibility labels moved to English/Turkish string resources with formats; all `MainActivityNavigationTest` selectors resolve `a11y_open_navigation_menu` from resources. Taste tier chips add 48dp bounds and selected semantics; filter pills expose selected state.

Verification: 5 new JVM tests (`CinethosDesignSystemTest`) and 4 new Compose UI tests (`DesignSystemUiTest`) cover theme tiers, typography floor/order, shape/spacing scale, reduced-motion timing, TR/EN parity, resource labels, 48dp targets, narrow 320dp + 2× font rendering and reduced-motion bottom bar. Local `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug` passed (32 JVM tests, 0 failures; lint clean); `git diff --check` clean. Local emulator execution was not possible without KVM; CI emulator job passed. Inventory remains 162 target entries and **9.10%** progress.

Remaining open: physical-device/TalkBack, all-screen large-font/landscape, Light/Dark/OLED visual checks, target theme file split, visual sign-off for compact/glyph radius and artwork/preview color exceptions, feature preview palette defaults and remaining local compact font sizes.


## 2027-01-01 — Post-audit integrated interaction and accessibility delta

Validated source HEAD: `fa953da707a510fde665f3ed50b98a157ea22f33` (starting `284ba6a89e97ad8fadfda44c3b405c9e71c07191`). [CI Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) passed `Run JVM unit tests` (36 tests, 0 failures) and `Run Compose UI tests on emulator` (28 tests in 7 files); `Build native Home APK` skipped (manual `workflow_dispatch`).

Root causes: responsive structures were screen-local; interaction targets and semantic state were inconsistent across cards/chips/list rows; accessibility labels/composite nav descriptions were partly hardcoded; ambient Home/Detail animations did not consistently honor the existing reduced-motion helper; expandable controls lacked a localized state cue.

Fixes:
- Shared `CinethosLayout.kt` responsive breakpoints, `CinethosResponsiveRoot`, content width limits and adaptive/multi-column layouts across Home, Collections, Library, Profile, Taste, Explore, Search, SeriesDetail, Detail, Settings, About, Operations and Auxiliary screens.
- 48dp minimum targets plus roles/selected/stateDescription/contentDescription updates; PosterCard and collection chip assertions added; existing Library/Taste/topbar/bottom-bar tests preserved. Expand states use localized `stateDescription`.
- Home ambient, Detail ambient and aperture infinite animations stop via existing `rememberReducedMotion()`; tests use `LocalReducedMotionOverride` and static/animated tags. Existing BottomBar, AppNavHost, Settings, Operations and Taste reduced-motion behavior remains.
- 10 new EN/TR `a11y_*` keys with key/format parity, including `a11y_nav_compact_state`.
- Test matrix: JVM `CinethosDesignSystemTest` 7, `CinethosLayoutTest` 2 plus existing 27 = 36; Compose `ResponsiveUiMatrixTest` 6, `AccessibilityAndMotionUiTest` 6 plus existing 16 = 28. Covered widths/scales as recorded in the file-tree 2027-01-01 section.

Local pre-push: `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` succeeded; 36 JVM tests; lint successful; `git diff --check` clean. Local emulator unavailable (no KVM); CI emulator supplied Compose evidence. Remaining open: physical-device hit testing/TalkBack traversal, screenshot-based Light/Dark/OLED visual comparison, dialog/BottomSheet/keyboard large-font matrix, standalone auxiliary/about subscreen matrix, divider visual contrast, OEM behavior. Automated emulator success is not physical-device visual or TalkBack acceptance.


Bu bölüm, etkileşim denetiminde 48dp hedef, diyalog/IME, klavye ve erişilebilirlik kabul testlerinin son durumunu günceller.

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
