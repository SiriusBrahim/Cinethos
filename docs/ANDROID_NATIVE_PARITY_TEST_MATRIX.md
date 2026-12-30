# Cinethos HTML ↔ Android Native Parity Test Matrix

**Baseline:** HTML `master@051a746068169f27ffad69e705b6c6e2ab81c59e`; Android `ANDROID_NATIVE@de74412db0745811cd88c81a75e6c85ffaf870fb` (P0-1 düzeltmesi sonrası).  
**Durum:** Test tasarımı ve çalıştırma kanıtı. Android birim testleri düzenli olarak koşulur (son yerel kanıt: **305 test / 0 hata / 0 error / 8 atlandı**, 2026-12-10, `eeef9ea` sonrası P1 turu); bu belge statik tasarım notunu korur ve çalıştırma sonuçları worklog'da tutulur.

### 1.0 P1 kapanış turu testleri (2026-12-10)

| Sınıf / test | Kapsam | Kanıt |
|---|---|---|
| `TmdbCredentialBoundaryTest` (4) | P1-1/A9: APK yapılandırması anahtarsız; proxy modu anahtarsız yapılandırılabilir | JVM |
| `MergeTimestamplessItemTest` (2) | P1-6/A2: MERGE zaman damgasız canlı satırı korur; kanıtlı yeni kayıt tombstone'u çözer | Room/Robolectric |
| `Migration1To2Test` | P1-5: 1→2 migration veri korunumu + `catalog_cache` | Room `MigrationTestHelper` |
| `BackupPolicyManifestTest` (2) | P1-4/A15: `allowBackup=false`, kural dosyası yok | JVM (statik manifest) |
| `SaveItemDuplicateTitleTest` (2) | P1-2/A13: aynı başlık farklı kimlik → iki satır + onay adayı; aynı kimlik → gerçek güncelleme | Room/Robolectric |
| `GemsDiscoverTest` (7) | P1-7: gems sorgu parametreleri, 15 yıl kesimi, gizleme kapsamı, SharedPreferences kalıcılığı | JVM + MockWebServer + Robolectric |
| `ScreenViewModelStateTest` (10) | P1-3/A14: kütüphane ve keşfet seçimlerinin SavedStateHandle ile geri gelmesi; yükleme/boş/hata geçişleri; kapsam sıfırlama | Robolectric |
| `DiscoverViewModelOrchestrationTest` (5) | P1-3/A14: istek tekilleştirme, sayfa anahtarı, öneri birikimi tekilliği, kapsam temizliği, SavedStateHandle ↔ ağ listesi ayrımı | Robolectric |

Güncellenen eski testler: `Phase1DataContractTest.saveItemKeepsDifferentIdsWithTheSameTitleAsSeparateRows`, `CatalogLibraryChainTest.savingTheSameTitleWithAnotherIdCreatesAnApprovalCandidate`. Bu iki test eski "başlıkla sessiz birleştirme" sözleşmesini doğruluyordu; P1-2 kapsamında yeni sözleşmeye çevrildi, iddialar zayıflatılmadı.

Cihaz/emülatör, backup-restore, süreç ölümü ve TalkBack: **NOT RUN**.

## 1. Test sınıfları ve kanıt seviyesi

| Sınıf | Çalıştırma ortamı | Kanıt |
|---|---|---|
| HTML unit/contract | Node test runner | HTML referans fonksiyon çıktısı |
| HTML browser/e2e | Playwright gerçek browser | Kullanıcı akışı ve ekran görüntüsü |
| Android JVM/domain | Gradle unit tests | Saf Kotlin fonksiyon sonucu |
| Android Room integration | Robolectric/Room test DB | Transaction, migration, persistence |
| Android Compose UI | Compose UI test | Etkileşim, route, state |
| Android instrumentation | Emulator/cihaz | Android framework ve gerçek DB lifecycle |
| HTML ↔ Android differential | Aynı fixture iki tarafta | Alan bazlı eşitlik/fark raporu |
| Release/device acceptance | İmzalı APK gerçek cihaz | Upgrade, backup, offline, accessibility |

### 1.1 Faz 3 kabuk ve tasarım sistemi testleri

| Sınıf | Kapsam | Kanıt |
|---|---|---|
| `ui/DesignSystemTest.paletteAndScaleMirrorHtmlTokens` | Renk/boşluk/ölçü token değerleri | JVM |
| `themePublishesMatchingPalette` | Koyu/açık paletin tema ile yayını | Compose UI |
| `registryCoversEveryHtmlModule` | HTML modül kimlikleri + route zorunluluğu | JVM |
| `navigationHasFiveTargetsIncludingMoreHub` | 5 hedef ve dock/hub ayrımı | JVM |
| `wideScreensSwitchToRailAt840Dp` | Responsive eşik | JVM |
| `moreHubOpensAvailableModulesOnly` | Hazır modül açılır, planlı modül tıklanamaz | Compose UI |
| `moreHubRowsRespectTouchTargets` | 48dp dokunma hedefi | Compose UI |
| `moreHubSurvivesLargeFontScale` | fontScale 1.3 | Compose UI |

Ekran görüntüsü karşılaştırması ve TalkBack cihaz taraması bu matriste **NOT RUN** olarak kalır.

### 1.2 Denetim düzeltmeleri testleri (2026-12-08)

| Sınıf / test | Kapsam | Kanıt |
|---|---|---|
| `CinethosLocalRepositoryTest.activeProfileIsCanonicalInRoomAndLegacyPreferenceIsMigratedOnce` | A3 tek kanonik kaynak + tek seferlik geçiş | Room/Robolectric |
| `RealWebBackupImportTest.mergeKeepsTheUsersOwnActiveProfileInSync` | A3 MERGE'de kullanıcı profili korunur | Room/Robolectric |
| `ItemTimestampsTest` (6 test) | A4 ratedAt/firstAddedAt/en yeni etkinlik/eksik alan | JVM + Robolectric |
| `DesignSystemTest` (8 test) | Faz 3 token/kabuk/erişilebilirlik temeli | Compose UI |

| `LibrarySortTest` (7 test) | Faz 4 sıralama sözleşmesi: RECENT/ADDED/TITLE/RATING, null sonda, TR collation, deterministik eşitlik | JVM |
| `ItemTimestampsTest.addedTime*` (2 test) | Faz 4: `addedAt` en eski değer, `updatedAt` eklenme sayılmaz | Robolectric |

| `HomeDashboardTest` (10 test) | Faz 4 pano: tür/durum sayaçları, ortalama puan, süre varsayılanları, raf sırası/limit, son aktivite sırası ve tarih etiketi | JVM |
| `HomeActivityUiTest` (1 test) | Faz 4: "Son aktiviteler" bölümü ve satır sırası | Compose UI |

| `EpisodeProgressTest` (9 test) | Faz 4 +1 bölüm: aktif sezon +1, sezon seçimi, kapak, tamamlanma, film reddi, girdi mutasyonsuzluğu | JVM |
| `EpisodeProgressRepositoryTest` (7 test) | Faz 4 +1 bölüm yazma: satır+payload, kapakta `completed`, yabancı alan koruma, `watched_episodes`, film reddi, backup export | Room/Robolectric |
| `EpisodeAdvanceUiTest` (3 test) | Faz 4: "+1 bölüm" satırı yalnız kayıtlı dizide; tıklama callback'i | Compose UI |
| `GenreFilterTest` (4 test) | Faz 4 keşfet tür filtresi: null tür, `genre_ids` eşleşmesi, bilinmeyen tür, film/dizi etiketleri | JVM |
| `CatalogPagingTest` (4 test) | Faz 4 keşfet sayfalama: sonraki sayfa birleşimi/tekrar engeli, boş sayfa, sayfa 1 devri, sayfalamayan ağ geçidinde durma | JVM |
| `ListedDiscoverFilterTest` (4 test) | Faz 4 "Listemdekileri Gizle": kapalıyken liste değişmez, kayıtlı yapım çıkar, boş kütüphane, tür eşleşmesi | JVM |
| `DiscoverHideListedTest` (5 test) | Faz 4 denetim düzeltmesi: kutucuk yalnız `popular`/`top_rated`, süzgeç gizli listelerde uygulanmaz, eksik ızgarada sonraki sayfa, dolu/gizlemesiz/sayfasız durumda istek yok | JVM |
| `SeriesEpisodeCountSaveTest` (6 test) | Faz 4 kaydetme: TMDB detayındaki `number_of_episodes` payload'a yazılır, geri okunur; film/bilinen toplamda istek yok; hata kaydı engellemez; Room'da son bölüm `completed` | Room/Robolectric |

A6 instrumented job ve Faz 3 görsel/TalkBack kabulü **Faz 13 NOT RUN** olarak izlenir.

## 2. Zorunlu parity fixture seti

Fixture'lar gerçek HTML kaynak fonksiyonlarının çalıştırılmasıyla üretilmeli; elle tahmin edilerek beklenen değer yazılmamalı. Kişisel veri kullanılmamalı.

| Fixture ID | İçerik | HTML referans çıktısı | Android doğrulaması |
|---|---|---|---|
| P-001 | Tek profil, movie + tv kayıtları, dört izleme durumu | normalize edilmiş document + effective library | Room import/read + effective state |
| P-002 | Aynı TMDB ID, movie ve tv ayrımı | media key ve lookup sonucu | Room composite key ve lookup |
| P-003 | hidden/disliked tercihi + listede olmayan kayıt | recommendation exclusion/effective state | Room preferences + selector exclusion |
| P-004 | Kayıt silme + tombstone + yeniden ekleme | deleted key ve merge sonucu | Room tombstone lifecycle |
| P-005 | Aynı başlık farklı ID, aynı tür / farklı tür | duplicate resolution | repository duplicate behavior |
| P-006 | Çoklu profil + aktif profil değişimi | outgoing profile snapshot + active id | Room profile isolation + active profile |
| P-007 | Favori oyuncular ve kişi metadata | backup payload | favorite actor Room + backup round-trip |
| P-008 | JSON backup v1, v2, v3, v4 | parser output / normalized v4 | codec import/export + no-loss |
| P-009 | Sezon/bölüm progress | season/episode aggregate | native model/Room; ilgili faza kadar NOT IMPLEMENTED |
| P-010 | Recommendation candidate pool + 15 score features | feature vector, component scores, final rank, top 20 | native score vector/rank comparator |
| P-011 | Taste metrics/evidence/confidence | metric snapshot + evidence ledger | native metric/evidence output |
| P-012 | Relationship graph | nodes, edges, semantic labels, confidence | native graph output |
| P-015 | Series/universe | owned/missing parts + watch order | native universe output |
| P-016 | Operations task lifecycle | task states and retry/cancel results | native WorkManager queue lifecycle |

**D-02 düzeltmesi (2026-12-11):** Bu tabloda P-013 ve P-014 daha önce Series/universe ve Operations için kullanılıyordu; oysa üretilen fixture'lar P-013 = profil metrikleri, P-014 = Top-N öneri sıralamasıdır. Kimlik çakışması kaldırıldı: seri/evren **P-015**, operasyon yaşam döngüsü **P-016** oldu. P-013/P-014 anlamları `docs/ANDROID_NATIVE_PARITY_FIXTURES.md` ile aynıdır.

## 3. Differential comparison tolerances

- Kimlik, durum, tercih, tombstone, profil ve JSON alanları: **tam eşitlik**; yalnızca belgelenmiş format normalizasyonu istisna.
- Sayısal profil/taste metrikleri: kaynak algoritmanın yuvarlama kuralına göre tam eşitlik; kayan nokta farkı varsa önceden tanımlı tolerans.
- Öneri sıralaması: önce aynı feature vector ve component score; ardından rank correlation ve top-20 overlap. Tolerans testten sonra sonuçlara bakılarak gevşetilmez.
- Graph: node/edge kimlikleri, edge türü, provenance ve confidence ayrı karşılaştırılır.
- UI: route, erişilebilir etiket, etkileşim sonucu ve loading/empty/error state; screenshot karşılaştırması aynı viewport, density, font scale ve tema ile yapılır.

## 4. Faz kapıları

| Faz | Karşılaştırma kapısı | Geçiş koşulu |
|---|---|---|
| 0 | Registry, route, FILE_MAP, fixture kaynakları, test komutları | HEAD sabit; her HTML modülünün native hedefi ve test sahibi belli; referans fixture'lar üretilmiş |
| 1 | P-001–P-008 | JSON/Room round-trip ve effective state kayıpsız; profil izolasyonu ve rollback geçer |
| 2 | P-001–P-006 + arama/kart UI senaryoları | Search→save→status→hide/dislike→remove→restart aynı sonuç |
| 3 | ekran görüntüleri + erişilebilirlik | ortak token, responsive, TalkBack, Back ve state restore kabul |
| 4 | dashboard/discover fixture'ları | sayaçlar, raflar, filtreler, aday dışlama ve loading/error parity |
| 5 | P-010 | tüm skor girdileri ve feature vector karşılaştırılır; placeholder yok; ranking raporu geçer |
| 6 | P-009 + detail/person | detay alanları, sezon/bölüm ve kişi bilgileri karşılaştırılır |
| 7–8 | P-011 | profil metrikleri, evidence ve taste ring lifecycle parity |
| 9 | P-012 | graph node/edge/provenance parity ve erişilebilir list view |
| 10 | P-009/P-015 | universe, watch order, calendar ve season progress parity |
| 11 | P-016 | task lifecycle, retry/cancel/idempotency parity |
| 12 / 12-S | backup/cloud/privacy fixtures | JSON/XLSX, explicit consent, local-first ve cloud restore kabul |
| 13 | tüm fixture seti + device matrix | tüm kritik testler geçer; bilinen farklar açıkça kabul edilmiş; release upgrade/backup/accessibility doğrulanmış |

## 5. Çalıştırılacak komutlar (henüz çalıştırılmadı)

HTML:
- `npm test` (repo package scripts doğrulandıktan sonra kesinleştirilecek)
- ilgili Playwright E2E komutları `package.json` ve workflow'dan alınacak.

Android:
- `cd android && ./gradlew :app:testDebugUnitTest --no-daemon --console=plain`
- `cd android && ./gradlew :app:assembleDebug --no-daemon --console=plain`
- `cd android && ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain` (emulator/device gerekir)

**Önemli:** Test komutları çalıştırılmadan test sonucu, test sayısı veya parity başarı oranı beyan edilmez. Live TMDB testleri credential gereksinimiyle ayrı raporlanır; secret gerektirmeyen testlerle karıştırılmaz.

## 6. 4. tur test eklemeleri — 2026-12-10

| Test | Kapsam | Sonuç |
| --- | --- | --- |
| `TmdbProxyModeTest` (5) | Proxy yolu ve parametreleri, `api_key`/`Authorization` yokluğu, 429 `Retry-After`, boş anahtar | Geçti |
| `DiscoverGenreServerFilterTest` (5) | `with_genres` istekte, tür değişimi, gems + tür, 20 satır dolumu | Geçti |
| `GemsMergedDiscoverTest` (1) | Film + dizi gems birleşimi, tekrar eleme, puan azalan sıra | Geçti |
| `TombstoneVisibilityTest` (5) | Daha yeni/eski/okunamayan tombstone, profil ve anahtar izolasyonu | Geçti |
| `ScreenViewModelStateTest` (+2) | Sayfa ilerlemesi ve gizleme tercihinin `SavedStateHandle` turu | Geçti |
| `tests/tmdb-proxy-retry-after.test.mjs` (3) | Sunucu proxy sözleşmesi ve 429 başlığı | Geçti (Node) |

Yerel toplam: **323 test / 0 hata / 8 atlandı** (58 XML). Cihaz, süreç ölümü, gerçek proxy ve gerçek 429: **NOT RUN**.

## 7. Faz 5 parity test sonuçları — 2026-12-10

### 7.1 ParityP010Test (6 test)

HTML `cinetrack-core.ts` referansı P-010 fixture (`android/app/src/test/resources/parity/p-010.json`) ile Android saf skor bileşenleri karşılaştırıldı. Tolerans: 0.001.

| Test | Kapsam | Sonuç |
|---|---|---|
| `weightsSumToOne` | 15 ağırlık toplamı = 1.0; her ağırlık HTML kaynak değeriyle eşit | Geçti |
| `bayesianRatingMatches` | Bayes puanı (rating=8, voteCount=1000, priorMean=6.9, priorWeight=500) → 8.0 | Geçti |
| `actorFrequencyMatches` | Aktör frekansı (orderFrequency=3) → 0.7124 | Geçti |
| `pairMatchScoreMatches` | Pair match (a=9, b=7) → 7.9373 | Geçti |
| `castHarmonyScoreMatches` | Kadro uyumu (pairScoresSum=1.2) → 0.8494 | Geçti |
| `lovedSimilarityIndividualSimsMatch` | Genre sim 0.6667, Story sim 0.625, Cast sim 0.8, Era sim 0.84 | Geçti |

### 7.2 Bulunan ve düzeltilen Android hataları

ParityP010Test yazılırken HTML ↔ Android formül farkları tespit edildi ve düzeltildi (`LovedSimilarity.kt`):

| Bileşen | Eski Android formülü | HTML formülü | Durum |
|---|---|---|---|
| `calculateStorySim` | Dice katsayısı `(2*shared)/(size+size)` | `0.25 + 0.75 * min(1, shared/max(1,min(len,loved,8)))` | Düzeltildi |
| `calculateCastSim` | Dice katsayısı | `shared>=2→0.95, shared==1→0.80, else→0.15` | Düzeltildi |
| `calculateAtmosphereSim` | Taban 0.5 +0.3/+0.3 | `collection match→1.0, director match→0.95, no director→0.35, fallback→0.5` | Düzeltildi |
| `calculateEraSim` | `1 - diff/20` | `max(0, 1 - diff/25)` | Düzeltildi |
| `pairMatchScore` | Port edilmemiş | `sqrt(max(0,a)*max(0,b))` | Port edildi |

### 7.3 Toplam test sayısı

- Yerel toplam: **368 test / 0 hata / 8 atlandı** (66 XML). P-010 artık gerçek `LovedSimilarity.compute()` çağırır (7/7); `RecommendationSelectorTest` 10, `CandidatePoolCollectorTest` 3, `SurfacedStoreProfileIsolationTest` 4, `TombstoneRecommendationChainTest` 2, `LegacyWebStorageSnapshotTest` 9, `LegacyMigrationCoordinatorTest` 10.
- Cihaz/emülatör, backup-restore, süreç ölümü: **NOT RUN**.
- P-014 Top-N sıralama parity testi: **yazılmadı** (fixture mevcut, CandidateSignals tam veri gerektirir). Android'in `selectBalancedRecommendations` portu olmadığı için bu test ayrı iş olarak açık kalır.

## Faz 5 — 15 skor ağırlığı (HTML kaynak) — 2026-12-10

Kaynak: `src/core/cinetrack-core.ts:164-180` (`RECOMMENDATION_WEIGHTS_V3`); Android karşılığı `android/app/src/main/java/app/cinethos/mobile/domain/recommendation/RecommendationEngineV3.kt` (`RecommendationWeights`). Toplam = 1.0.

| # | Bileşen | Ağırlık | HTML kaynak | Android durumu |
|---|---|---|---|---|
| 1 | genre | 0.16 | `src/core/cinetrack-core.ts:165` | Port edildi (`score()` genreScore) |
| 2 | mediaType | 0.03 | `src/core/cinetrack-core.ts:166` | Port edildi |
| 3 | keywords | 0.12 | `src/core/cinetrack-core.ts:167` | Port edildi (overview tokenları) |
| 4 | story | 0.11 | `src/core/cinetrack-core.ts:168` | Port edildi (lovedOverviewTokens) |
| 5 | lovedSim | 0.09 | `src/core/cinetrack-core.ts:169` | **BAĞLANDI**: `LovedSimilarity.compute()` brute-force (genre, story, cast, atmosphere, era) |
| 6 | actor | 0.12 | `src/core/cinetrack-core.ts:170` | Port edildi |
| 7 | genreActor | 0.08 | `src/core/cinetrack-core.ts:171` | Port edildi |
| 8 | castHarmony | 0.04 | `src/core/cinetrack-core.ts:172` | Port edildi |
| 9 | director | 0.04 | `src/core/cinetrack-core.ts:173` | Port edildi |
| 10 | quality | 0.08 | `src/core/cinetrack-core.ts:174` | Port edildi (bayesianRating) |
| 11 | exploration | 0.04 | `src/core/cinetrack-core.ts:175` | Port edildi |
| 12 | popularity | 0.03 | `src/core/cinetrack-core.ts:176` | Port edildi |
| 13 | context | 0.03 | `src/core/cinetrack-core.ts:177` | Port edildi |
| 14 | franchise | 0.01 | `src/core/cinetrack-core.ts:178` | Port edildi (lovedFranchiseIds) |
| 15 | sourceSignal | 0.02 | `src/core/cinetrack-core.ts:179` | Port edildi (poolSources) |

Normalizasyon: her bileşen `0..1`; `ScoreBreakdown.total` ağırlıklı toplam. `lovedSim` gerçek veriye bağlanmadan "geçti" sayılmaz. Aday DTO (`CandidateSignals`) cast/keywords/collection/runtime/original language/vote/providers alanları eklendi; `TmdbCatalogGateway` şu an `cast = emptyList()`, `genres = emptyList()` (zenginleştirme yok) → P2-1/P2-2 açık. `CandidateEnricher` + cache + `POOL_PAGES = 8` sınırının kaldırılması sonraki alt maddelerdir.

## 8. Round 12 — A1 native veri koruması ve WebView yaşam döngüsü

| Alan | Kanıt |
|---|---|
| `LegacyMigrationCoordinator.hasNativeData()` | Profil, profil tercihleri, favori oyuncu, CinemaKunye, kayıtlı öğe, tombstone ve yedek üst verisi; katalog cache hariç. |
| WebView yaşam döngüsü | Setup öncesi iptal, oluşturma sonrası iptal, timeout/JS çakışması, tek destroy, ana iş parçacığı destroy, oluşturma/yükleme hatası `ReadFailed`. |
| Atomik kurtarma dosyası | Başarılı yazım, mevcut dosyanın korunarak değiştirilmesi, yazma hatasında eski dosyanın bozulmaması, kısmi yazımda import başlamaması. |
| A1 cihaz yükseltmesi | **NOT RUN**. |

## Round 13

- `LegacyMigrationCoordinatorTest`: yalnız profil, yalnız profil tercihleri, yalnız favori oyuncu, yalnız CinemaKunye, yalnız yedek kapsamı metadata, yalnız katalog cache (native sayılmaz), native profil/tercih değişmezliği, tamamen boş veritabanı, atomik kurtarma zinciri senaryoları.
- `LegacyWebStorageReaderTest`: iptal öncesi fabrika çağrısı sıfır, parseDump boş/hata ayrımı.
- A1 cihaz yükseltmesi: **NOT RUN**.


## Round 14

- `LegacyMigrationCoordinatorTest`: atomik kurtarma için 12 yeni test (ilk yazma, güvenli güncelleme, başarısızlıkta koruma, süreç ölümü simülasyonu, yeniden başlatma, geçerli previous korunması, bozuk tmp, bozuk hedef kurtarma, geçerli hedef seçimi, başarılı temizlik, art arda yazma, eşzamanlı yazma).
- `LegacyWebStorageReaderTest`: iptal öncesi fabrika çağrısı sıfır, oluşturma sonrası iptal temizliği, tek destroy, tek sonuç, ana iş parçacığı destroy, oluşturma hatası, başarılı okuma temizliği, timeout/callback tek sonuç, parseDump.
- A1 cihaz yükseltme, gerçek WebView origin okuması ve süreç ölümü: **NOT RUN**.
