# Cinethos — Dosya Bazlı Uygulama Ağacı

> Dosya bazlı ilerleme kaydı. Her dosya eşit ağırlıktadır; klasör, özellik ve faz ağırlığı yoktur.

**Kaynak mimari ağacı:** [`uygulama ağacı.txt`](./uygulama%20a%C4%9Fac%C4%B1.txt)  
**Takip dalı:** `Android_final`  
**Ağaç satırı:** 303  
**Dosya girdisi:** 162  
**Durum dağılımı:** H=117, M=39, G=2, K=0, T=4, E=0, X=0
**Güncelleme tarihi:** 2027-01-02

**Son CI ile doğrulanan HEAD:** `8ca5aacc3efa0316de60662a340aabdc5f4cb7ba`

**Son doğrulanmış gerçek ağaç:** 140 kayıt (93 blob + 47 klasör); ayrıntı ve hedef envanter için 2027-01-02 bölümüne bakın.


## İlerleme özeti

- **Genel ilerleme:** **%9.10**
- **Hesaplama:** `(dosya durum puanları toplamı / 162)`
- **Bir dosyanın ağırlığı:** `100 / 162 = %0,6173`
- **Bir durum basamağının genel katkısı:** `25 / 162 = %0,1543`

Her dosyanın katkısı eşittir. Dosyanın büyüklüğü, önemi veya satır sayısı hesaba katılmaz. Yüzde iki ondalık basamakla gösterilir; hesaplama yuvarlanmamış değerlerle yapılır. Dosya varlığı, birebir yol eşleşmesine ek olarak kaynak içeriğindeki işlevsel sorumluluk üzerinden de değerlendirilir. Yanlış konumdaki işlevsel karşılıklar `[M]` olarak işaretlenebilir; doğru hedef konumuna taşınmadan `[T]` olamaz.

## Durum kodları

| Kod | Durum | Dosya puanı |
|---|---|---:|
| `[H]` | Hedef / henüz doğrulanmadı | %0 |
| `[M]` | İşlevsel dosya karşılığı mevcut; hedef konumunda olması şart değil | %25 |
| `[G]` | Geliştiriliyor | %50 |
| `[K]` | Kod tamam; hedef konumuna taşınması ve/veya test doğrulaması bekliyor | %75 |
| `[T]` | Hedef konumunda, sorumluluğu ayrıştırılmış ve gerekli doğrulamaları tamamlanmış | %100 |
| `[E]` | Engelli | Önceki puan korunur |
| `[X]` | Kaldırıldı / yeri değişti | Paydadan çıkarılır; yeni yol ayrı dosya olarak sayılır |

**Özel durum kuralları**
- `[E]`: Dosyanın en son ulaştığı puan korunur; engel çözülene kadar puan artmaz. İlk kez engelli olarak kaydedilirse %0'dan başlar. Engel ve bağımlılık kısa not olarak dosya satırının dışında, değişiklik kaydında belirtilir.
- `[X]`: Eski yol ağaçta geçmiş kaydı olarak tutulur ancak paydada sayılmaz. Taşınan dosyanın yeni yolu ayrı satırda izlenir ve normal dosya puanı alır. Silinmiş ve yerine geçmeyen dosya kapsamdan çıkarılır.
- `[H]`–`[T]` durumları arasındaki her geçiş 25 puanlık eşit adımdır.

## Son gerçek kontrol

- Kontrol edilen dal: `Android_final`; doğrulanan HEAD: `044c2193a4980e21462615fc881287ef3c2c6a12`.
- Recursive Git tree: 119 kayıt (76 dosya blob'u, 43 klasör); `truncated=false`.
- `android/app/` altında 58 izlenen dosya; 41 main Kotlin dosyası ve 4 Kotlin test dosyası doğrulandı.
- Navigation Compose paketi: `Routes.kt`, `AppNavHost.kt`, `NavigationActions.kt`, `PrimaryNavigationHost.kt`, `MainNavigationBackHandler.kt`, `AuxiliaryScreens.kt` ve ilişkili route/JVM/Compose testleri mevcut. Ana sayfa koleksiyonları, Explore rafları, yardımcı sayfalar ve seri evreni detay akışı NavHost back stack'e bağlandı.
- Son doğrulama: [Run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772). JVM Unit Tests = `success`; Compose UI Tests on emulator = `success`; Native Home APK = `skipped` (manuel tetikleme). İki zorunlu CI işi başarılıdır.
- Dosya bazlı durumlar yeniden sayıldı: H=117, M=39, G=2, K=0, T=4, E=0, X=0. Eşit ağırlıklı ilerleme: `(M×0.25 + G×0.50 + K×0.75 + T) / 162` = **%9.10**.
- `uygulama ağacı.txt` hedef envanterindeki 162 dosya girdisi değişmedi; yardımcı dosyalar hedef paydaya eklenmedi.

## Kaynak dosya eşleştirme gösterimi

Ağaçta bir hedef satırın yanında `(uygulamadaki: ...)` yazıyorsa, parantez içindeki yol mevcut uygulama deposundaki gerçek kaynak dosyayı gösterir. Aynı uygulama dosyası birden fazla hedef satırda görünüyorsa, o dosya hedef mimarideki birden fazla sorumluluğu şu anda birlikte taşımaktadır; hedef dosyalar henüz fiziksel olarak ayrılmış değildir. Bu gösterim, dosyaların birebir kopyası veya ayrı ayrı mevcut olduğu anlamına gelmez. Yanlış konumdaki ve/veya birden fazla sorumluluğu birleştiren karşılıklar en fazla `[M]` düzeyindedir.

Eşleştirme yalnızca kaynak içeriğinde görülebilen sınıf, fonksiyon, model veya kaynak yapılandırması sorumluluğuna dayanır. Kanıtlanamayan eşleştirmeler `[H]` bırakılır. Bu nedenle önceki işaretlemede bulunan `UniverseDetailScreen.kt` girdisi, mevcut kaynaklarda bu hedefe karşılık gelen bir ekran doğrulanamadığı için `[H]` olarak düzeltildi.

## Uygulama ağacı

```text
Cinethos/
│
├── app/
│   ├── build.gradle.kts [M] (uygulamadaki: android/app/build.gradle)
│   ├── proguard-rules.pro [H]
│   │
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml [M] (uygulamadaki: AndroidManifest.xml)
│       │   │
│       │   ├── java/app/cinethos/mobile/
│       │   │   │
│       │   │   ├── MainActivity.kt [M] (uygulamadaki: MainActivity.kt)
│       │   │   ├── CinethosApp.kt [M] (uygulamadaki: CinethosApp.kt; tema wrapper'ı ve AppNavHost delegasyonu mevcut, Coil/DI/log başlangıcı eksik)
│       │   │   │
│       │   │   ├── core/
│       │   │   │   │
│       │   │   │   ├── navigation/
│       │   │   │   │   ├── Routes.kt [G] (Navigation Compose rota tanımları ve yardımcı rota üreticileri mevcut; route testleri CI'da başarılı)
│       │   │   │   │   ├── AppNavHost.kt [G] (ana, koleksiyon, Explore, yardımcı sayfa ve seri evreni akışları NavHost'a bağlandı; tam parity kabulü sürüyor)
│       │   │   │   │   ├── NavigationActions.kt [M] (uygulamadaki: core/navigation/NavigationActions.kt; primary navigation actions mevcut, geçici akışlar NavController back stack'e taşındı)
│       │   │   │   │   └── NavigationExtensions.kt [H]
│       │   │   │   │
│       │   │   │   ├── designsystem/
│       │   │   │   │   ├── theme/
│       │   │   │   │   │   ├── CinethosTheme.kt [M] (uygulamadaki: CinethosTheme.kt)
│       │   │   │   │   │   ├── Color.kt [H]
│       │   │   │   │   │   ├── Typography.kt [H]
│       │   │   │   │   │   ├── Shapes.kt [H]
│       │   │   │   │   │   ├── Dimensions.kt [H]
│       │   │   │   │   │   └── ThemePreferences.kt [M] (uygulamadaki: CinethosTheme.kt)
│       │   │   │   │   │
│       │   │   │   │   └── components/
│       │   │   │   │       ├── AppBars.kt [T] (ayrıştırıldı; CI doğrulaması başarılı)
│       │   │   │   │       ├── SidebarDrawer.kt [T] (MainActivity.kt'den ayrıştırıldı; CI doğrulaması başarılı)
│       │   │   │   │       ├── CinethosBrandMark.kt [T] (ortak marka işareti; CI doğrulaması başarılı)
│       │   │   │   │       ├── MediaCards.kt [H]
│       │   │   │   │       ├── MediaPoster.kt [H]
│       │   │   │   │       ├── RatingComponents.kt [H]
│       │   │   │   │       ├── CinethosControls.kt [H]
│       │   │   │   │       ├── StatePanels.kt [M] (uygulamadaki: CinethosScreenStates.kt)
│       │   │   │   │       ├── LoadingComponents.kt [H]
│       │   │   │   │       └── DialogComponents.kt [H]
│       │   │   │   │
│       │   │   ├── domain/
│       │   │   │   │
│       │   │   │   ├── model/
│       │   │   │   │   ├── Media.kt [H]
│       │   │   │   │   ├── Movie.kt [H]
│       │   │   │   │   ├── TvSeries.kt [H]
│       │   │   │   │   ├── Season.kt [H]
│       │   │   │   │   ├── Episode.kt [H]
│       │   │   │   │   ├── Person.kt [H]
│       │   │   │   │   ├── Genre.kt [H]
│       │   │   │   │   ├── UserProfile.kt [H]
│       │   │   │   │   ├── WatchState.kt [H]
│       │   │   │   │   ├── WatchHistory.kt [H]
│       │   │   │   │   └── LibraryEntry.kt [H]
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZLER (sözleşmeler)
│       │   │   │   │   ├── MediaRepository.kt [H]
│       │   │   │   │   ├── LibraryRepository.kt [H]
│       │   │   │   │   ├── ProfileRepository.kt [H]
│       │   │   │   │   ├── PreferencesRepository.kt [H]
│       │   │   │   │   └── BackupRepository.kt [H]
│       │   │   │   │
│       │   │   │   └── usecase/                         // SADECE gerekli olanlar
│       │   │   │       ├── media/
│       │   │   │       │   ├── GetMediaDetailsUseCase.kt [H]
│       │   │   │       │   ├── SearchMediaUseCase.kt [H]
│       │   │   │       │   └── GetSimilarMediaUseCase.kt [H]
│       │   │   │       │
│       │   │   │       ├── library/
│       │   │   │       │   ├── UpdateWatchStateUseCase.kt [H]
│       │   │   │       │   ├── GetLibraryUseCase.kt [H]
│       │   │   │       │   └── CalculateStatisticsUseCase.kt [H]
│       │   │   │       │
│       │   │   │       └── taste/
│       │   │   │           ├── CalculateTasteProfileUseCase.kt [H]
│       │   │   │           └── GetRecommendationsUseCase.kt [H]
│       │   │   │
│       │   │   ├── data/
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZ UYGULAMALARI
│       │   │   │   │   ├── MediaRepositoryImpl.kt [H]
│       │   │   │   │   ├── LibraryRepositoryImpl.kt [H]
│       │   │   │   │   ├── ProfileRepositoryImpl.kt [H]
│       │   │   │   │   ├── PreferencesRepositoryImpl.kt [H]
│       │   │   │   │   └── BackupRepositoryImpl.kt [H]
│       │   │   │   │
│       │   │   │   ├── local/
│       │   │   │   │   ├── database/
│       │   │   │   │   │   ├── CinethosDatabase.kt [H]
│       │   │   │   │   │   ├── dao/
│       │   │   │   │   │   │   ├── MediaDao.kt [H]
│       │   │   │   │   │   │   ├── LibraryDao.kt [H]
│       │   │   │   │   │   │   ├── PersonDao.kt [H]
│       │   │   │   │   │   │   └── ProfileDao.kt [H]
│       │   │   │   │   │   ├── entity/
│       │   │   │   │   │   │   ├── MediaEntity.kt [H]
│       │   │   │   │   │   │   ├── LibraryEntity.kt [H]
│       │   │   │   │   │   │   ├── PersonEntity.kt [H]
│       │   │   │   │   │   │   └── ProfileEntity.kt [H]
│       │   │   │   │   │   ├── converter/               // TypeConverter'lar
│       │   │   │   │   │   ├── migration/               // Room migration'ları
│       │   │   │   │   │   └── DatabaseModule.kt [H]
│       │   │   │   │   │
│       │   │   │   │   └── preferences/
│       │   │   │   │       ├── DataStoreManager.kt [H]
│       │   │   │   │       ├── UserPreferences.kt [H]
│       │   │   │   │       └── ThemePreferencesDataSource.kt [H]
│       │   │   │   │
│       │   │   │   ├── remote/
│       │   │   │   │   └── tmdb/
│       │   │   │   │       ├── TmdbApi.kt [H]
│       │   │   │   │       ├── TmdbService.kt [H]
│       │   │   │   │       ├── dto/
│       │   │   │   │       │   ├── MovieDto.kt [H]
│       │   │   │   │       │   ├── TvDto.kt [H]
│       │   │   │   │       │   ├── PersonDto.kt [H]
│       │   │   │   │       │   └── CreditsDto.kt [H]
│       │   │   │   │       ├── mapper/                  // DTO → Domain
│       │   │   │   │       └── TmdbModule.kt [H]
│       │   │   │   │
│       │   │   │   └── mapper/                          // Genel mapper'lar
│       │   │   │       ├── MediaMapper.kt [H]
│       │   │   │       ├── LibraryMapper.kt [H]
│       │   │   │       └── ProfileMapper.kt [H]
│       │   │   │
│       │   │   ├── feature/
│       │   │   │   │
│       │   │   │   ├── home/
│       │   │   │   │   ├── HomeScreen.kt [M] (uygulamadaki: HomeScreen.kt)
│       │   │   │   │   ├── HomeViewModel.kt [H]
│       │   │   │   │   ├── HomeUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── explore/
│       │   │   │   │   ├── ExploreScreen.kt [M] (uygulamadaki: CinethosExploreScreen.kt)
│       │   │   │   │   ├── ExploreViewModel.kt [M] (uygulamadaki: CinethosExploreViewModel.kt)
│       │   │   │   │   ├── ExploreUiState.kt [M] (uygulamadaki: ExploreModels.kt)
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── taste/
│       │   │   │   │   ├── TasteScreen.kt [M] (uygulamadaki: TasteScreen.kt)
│       │   │   │   │   ├── TasteViewModel.kt [M] (uygulamadaki: TasteViewModel.kt)
│       │   │   │   │   ├── TasteUiState.kt [M] (uygulamadaki: TasteModels.kt)
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── library/
│       │   │   │   │   ├── LibraryScreen.kt [M] (uygulamadaki: LibraryScreen.kt)
│       │   │   │   │   ├── LibraryViewModel.kt [M] (uygulamadaki: LibraryScreen.kt)
│       │   │   │   │   ├── LibraryUiState.kt [M] (uygulamadaki: LibraryScreen.kt)
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── search/
│       │   │   │   │   ├── SearchScreen.kt [T] (uygulamadaki: feature/search/SearchScreen.kt; MainActivity'den ayrıştırıldı, hedef paket ve CI doğrulaması tamamlandı)
│       │   │   │   │   ├── SearchViewModel.kt [H]
│       │   │   │   │   ├── SearchUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── detail/
│       │   │   │   │   ├── DetailScreen.kt [M] (uygulamadaki: DetailScreen.kt)
│       │   │   │   │   ├── DetailViewModel.kt [M] (uygulamadaki: DetailScreen.kt)
│       │   │   │   │   ├── DetailUiState.kt [M] (uygulamadaki: DetailScreen.kt)
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── series/
│       │   │   │   │   ├── SeriesDetailScreen.kt [M] (uygulamadaki: SeriesDetailScreen.kt)
│       │   │   │   │   ├── SeasonScreen.kt [H]
│       │   │   │   │   ├── EpisodeScreen.kt [H]
│       │   │   │   │   └── SeriesUiState.kt [M] (uygulamadaki: SeriesDetailScreen.kt + AuxiliaryScreens.kt)
│       │   │   │   │
│       │   │   │   ├── universes/
│       │   │   │   │   ├── UniversesScreen.kt [H]
│       │   │   │   │   ├── UniverseDetailScreen.kt [H]
│       │   │   │   │   └── UniverseViewModel.kt [H]
│       │   │   │   │
│       │   │   │   ├── profile/
│       │   │   │   │   ├── ProfileScreen.kt [M] (uygulamadaki: ProfileScreen.kt)
│       │   │   │   │   ├── ProfileViewModel.kt [M] (uygulamadaki: ProfileScreen.kt)
│       │   │   │   │   ├── ProfileUiState.kt [M] (uygulamadaki: ProfileScreen.kt)
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── settings/
│       │   │   │   │   ├── SettingsScreen.kt [M] (uygulamadaki: SettingsFlowScreen.kt)
│       │   │   │   │   ├── SettingsViewModel.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── operations/
│       │   │   │   │   ├── OperationsCenterScreen.kt [M] (uygulamadaki: OperationsCenterScreen.kt)
│       │   │   │   │   ├── OperationsViewModel.kt [H]
│       │   │   │   │   ├── OperationsUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   └── about/
│       │   │   │       ├── AboutScreen.kt [M] (uygulamadaki: CinethosAboutScreen.kt + CinethosAboutFlow.kt)
│       │   │   │       ├── AboutViewModel.kt [H]
│       │   │   │       ├── OpenSourceLicensesScreen.kt [M] (uygulamadaki: AboutSubscreens.kt)
│       │   │   │       ├── LegalDocumentsScreen.kt [M] (uygulamadaki: AboutSubscreens.kt)
│       │   │   │       └── FeedbackScreen.kt [M] (uygulamadaki: AboutSubscreens.kt)
│       │   │   │
│       │   │   ├── service/
│       │   │   │   │
│       │   │   │   ├── backup/
│       │   │   │   │   ├── BackupManager.kt [H]
│       │   │   │   │   ├── ExportManager.kt [H]
│       │   │   │   │   ├── ImportManager.kt [H]
│       │   │   │   │   └── BackupValidator.kt [H]
│       │   │   │   │
│       │   │   │   ├── cache/
│       │   │   │   │   ├── CacheManager.kt [H]
│       │   │   │   │   └── ImageCacheManager.kt [H]
│       │   │   │   │
│       │   │   │   ├── worker/
│       │   │   │   │   ├── BackupWorker.kt [H]
│       │   │   │   │   ├── SyncWorker.kt [H]
│       │   │   │   │   └── CacheCleanupWorker.kt [H]
│       │   │   │   │
│       │   │   │   └── task/
│       │   │   │       ├── TaskManager.kt [H]
│       │   │   │       ├── TaskState.kt [H]
│       │   │   │       └── TaskType.kt [H]
│       │   │   │
│       │   │   ├── di/
│       │   │   │   ├── AppModule.kt [H]
│       │   │   │   ├── RepositoryModule.kt [H]
│       │   │   │   ├── NetworkModule.kt [H]
│       │   │   │   ├── DatabaseModule.kt [H]
│       │   │   │   └── UseCaseModule.kt [H]
│       │   │   │
│       │   │   └── common/
│       │   │       ├── result/
│       │   │       │   ├── AppResult.kt [H]
│       │   │       │   └── AppError.kt [H]
│       │   │       ├── formatting/
│       │   │       │   ├── DateFormatter.kt [H]
│       │   │       │   └── NumberFormatter.kt [H]
│       │   │       └── extensions/
│       │   │
│       │   ├── res/
│       │   │   ├── drawable/
│       │   │   │   ├── cinethos_mark.png [M] (uygulamadaki: res/drawable-nodpi/cinethos_mark.png)
│       │   │   │   ├── ic_home.xml [H]
│       │   │   │   ├── ic_explore.xml [H]
│       │   │   │   ├── ic_search.xml [H]
│       │   │   │   ├── ic_library.xml [H]
│       │   │   │   └── ic_profile.xml [H]
│       │   │   ├── mipmap/
│       │   │   ├── values/
│       │   │   │   ├── strings.xml [M] (uygulamadaki: res/values/strings.xml)
│       │   │   │   ├── colors.xml [M] (uygulamadaki: res/values/colors.xml)
│       │   │   │   ├── themes.xml [M] (uygulamadaki: res/values/styles.xml)
│       │   │   │   └── dimens.xml [H]
│       │   │   ├── values-tr/
│       │   │   │   └── strings.xml [M] (uygulamadaki: res/values-tr/strings.xml)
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
│       │       │       └── MockCatalog.kt [H]
│       │       └── res/
│       │
│       ├── docs/
│       │   ├── architecture/
│       │   │   ├── ARCHITECTURE.md [H]
│       │   │   ├── DATA_FLOW.md [H]
│       │   │   ├── NAVIGATION.md [H]
│       │   │   ├── DATABASE_SCHEMA.md [H]
│       │   │   └── ERROR_HANDLING.md [H]
│       │   │
│       │   ├── development/
│       │   │   ├── BUILD_GUIDE.md [H]
│       │   │   ├── TESTING_GUIDE.md [H]
│       │   │   └── RELEASE_GUIDE.md [H]
│       │   │
│       │   ├── security/
│       │   │   └── SECURITY_POLICY.md [H]
│       │   │
│       │   └── roadmap/
│       │       └── ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md [H]
│       │
│       ├── gradle/
│       ├── build.gradle.kts [M] (uygulamadaki: android/build.gradle)
│       ├── settings.gradle.kts [M] (uygulamadaki: android/settings.gradle)
│       ├── gradle.properties
│       ├── gradle/libs.versions.toml [H]
│       ├── .gitignore
│       └── README.md [H]
```



## Eşleştirme denetimi — mevcut 44 dosya

44 dosyanın tamamı envantere alındı. İşlevsel karşılıklar hedef ağaçta `[M]` olarak işaretlendi; tek dosyada birden fazla sorumluluk bulunan durumlar ayrıştırma adayı olarak not edildi. Eşleştirmede birebir ad/path şartı aranmadı.

| Mevcut dosya grubu | Denetim sonucu |
|---|---|
| `MainActivity.kt` | Activity artık `setContent`, tema tercihlerinin gözlemlenmesi ve sistem çubukları yönetimini tutuyor. Tema + `MainNavigationRoot` `CinethosApp.kt` dosyasına çıkarıldı. Geri tuşu ve primary-navigation görünürlüğü yardımcıları ayrı dosyalarda. Hedefteki sade Activity sınırına yaklaşmış olsa da tema tercihi bağlama ve sistem UI sorumlulukları henüz daha fazla ayrıştırılabilir; `[M]` korunuyor. |
| `CinethosApp.kt` | Hedef konumda uygulama composable girişi ve tema sarmalayıcısı mevcut; fakat `MainNavigationRoot` state, drawer, route seçimi ve ekran kompozisyonunu hâlâ tek yerde topluyor. Coil/DI/log başlatma sorumlulukları da henüz yok. `[M]` düzeyinde. |
| `CinethosTheme.kt` | Tema, palet ve tema tercihleri aynı dosyada. |
| `HomeScreen.kt`, `HomeCollectionScreens.kt` | Ana ekran mevcut; koleksiyon bileşenleri ayrı dosyaya ayrıştırılmamış. |
| `feature/search/SearchScreen.kt` | SearchScreen, SearchResultDetailScreen ve SearchDestination hedef feature paketinde; MainActivity yalnızca çağırıyor. Run 52546404014 tüm CI işlerinde başarılı. |
| `DetailScreen.kt` | Ekran, ViewModel, UI state ve modeller tek dosyada. |
| `LibraryScreen.kt` | Ekran, ViewModel ve UI state tek dosyada. |
| `ProfileScreen.kt` | Ekran, ViewModel ve UI state tek dosyada. |
| `SeriesDetailScreen.kt`, `AuxiliaryScreens.kt` | Dizi detay/seri genel görünümü var; sezon ve bölüm için ayrı hedef ekranlar doğrulanmadı. |
| `SettingsFlowScreen.kt`, `AuxiliaryScreens.kt` | Ayarlar ekran akışı mevcut; hedefteki ayrı ViewModel doğrulanmadı. |
| `OperationsCenterScreen.kt` | Operasyon merkezi ekranı mevcut; ayrı ViewModel doğrulanmadı. |
| `CinethosScreenStates.kt` | Ortak durum paneli ve görsel fallback sorumlulukları mevcut. |
| `about/*.kt` | About ana akışı, lisanslar, belgeler, feedback ve yardımcı bileşenler mevcut; bazıları birden fazla dosyaya bölünmemiş. |
| `explore/*.kt` | Explore ekranı, ViewModel ve UI state mevcut; repository mevcut ancak hedef ağaçta ayrı dosyası yok. |
| `taste/*.kt` | Taste ekranı, ViewModel, UI state ve bileşenler mevcut; örnek veri ayrı tutuluyor. |
| `AndroidManifest.xml`, `strings.xml`, `colors.xml`, `styles.xml`, `cinethos_mark.png` | Hedefteki manifest, kaynak metinleri, renk, tema ve marka görseli karşılıkları mevcut; logo ve tema dosyalarının resource yolu/adı farklı. |
| `build.gradle`, launcher XML/PNG, locale config, preview dosyaları ve SVG | Mevcut ek/yapılandırma dosyaları; hedef ağaçta birebir dosya girdisi bulunmayanlar ayrı tutuldu. |

**Kapsam dışı bırakılan varsayımlar:** Dosya adı benzerliği tek başına eşleşme sayılmadı. Hedefteki Room, TMDB, domain, repository, use-case, worker, DI ve test dosyalarının mevcut olduğu varsayılmadı; kaynak ağacında bunlara dair kanıt bulunmayan girdiler `[H]` kaldı.

## Durum geçişi ve doğrulama kuralları

| Kod | Kesin kullanım ölçütü |
|---|---|
| `[H]` | Hedef dosyanın sorumluluğu mevcut kaynaklarda doğrulanamıyor. Dosya henüz yazılmamış olabilir veya yalnızca benzer isimli, yeterli işlev kanıtı olmayan bir kaynak bulunabilir. |
| `[M]` | Hedef sorumluluğun işlevsel karşılığı mevcut; ancak hedef fiziksel konum, dosya sınırı veya sorumluluk ayrımı henüz sağlanmamış. Yanlış konumdaki/birden fazla sorumluluğu birleştiren karşılıklar en fazla bu seviyeye çıkar. |
| `[G]` | Hedef dosya doğru konumda oluşturulmuş ve sorumluluğun taşınması/uygulanması aktif olarak sürüyor. Henüz tamamlanmış kabul edilmez. |
| `[K]` | Hedef dosyanın kodu ve sorumluluk ayrımı tamamlanmış; gerekli test, derleme veya entegrasyon doğrulaması henüz tamamlanmamış. |
| `[T]` | Hedef konum ve sorumluluk sınırı doğru; ilgili testler/uygun doğrulamalar ve gerekli CI işleri başarılı. |
| `[E]` | Dış bağımlılık veya çözülemeyen engel nedeniyle ilerleme durmuş. Önceki puan korunur. |
| `[X]` | Hedef mimariden çıkarılmış veya başka bir yola taşınmış eski hedef satırı. Paydadan çıkarılır; yeni hedef yol varsa ayrı satırda izlenir. |

**Terfi koşulları**
- `[H] → [M]`: Kaynak kodu incelenir ve işlevsel karşılık somut sınıf/fonksiyon/model/yapılandırma kanıtıyla doğrulanır.
- `[M] → [G]`: Hedef dosya/yol üzerinde gerçek ayrıştırma veya taşıma çalışması başlatılır. Sadece dosya oluşturmak yeterli değildir.
- `[G] → [K]`: Hedef sorumluluk taşınmış, eski konumdaki yinelenen sorumluluk temizlenmiş ve kod incelemesi tamamlanmış olmalıdır.
- `[K] → [T]`: İlgili birim/Compose/enstrümantasyon testleri ve derleme başarılı olmalı; değişiklik CI kapsamındaysa gerekli CI işleri de başarılı olmalıdır.
- Testin geçmesi tek başına mimari tamamlanma kanıtı değildir. Yanlış konum veya birleşik sorumluluk devam ediyorsa dosya `[T]` olamaz.

## Önceliklendirme ve kritik yol

1. Dosyalar rastgele veya yalnızca en kolay oldukları için seçilmez. Önce hedef ağaçtaki bağımlılıklar ve uygulamanın çalışabilirliğine etkileri değerlendirilir.
2. Başlangıç kritik yol sırası: **core/navigation ve design system → domain model/repository sözleşmeleri → data kaynakları ve repository uygulamaları → ViewModel/UI state → ekran ve feature entegrasyonu → test/dokümantasyon**. Bu sıra mutlak değildir; gerçek kod bağımlılıkları görüldüğünde güncellenir.
3. Bir dosyanın kritikliği, genel dosya ilerleme yüzdesine ek ağırlık vermez. Genel ilerleme eşit ağırlıklı kalır; kritik yol durumu ayrı nitel değerlendirilir.
4. ViewModel veya UI State yalnızca hedef ağaçta tanımlı sorumluluk ve mevcut kodun gerçek sınırları gerektiriyorsa ayrıştırılır. Her ekrana otomatik olarak yeni ViewModel eklenmez.
5. Domain modelleri, repository arayüzleri ve use-case'ler gerçek veri/iş kuralı ihtiyaçları doğrultusunda oluşturulur; boş/temsili dosya üretimi ilerleme sayılmaz.
6. Gradle feature modüllerine bölme, navigation/UI/domain sınırları ve bağımlılık yönleri tek modülde istikrarlı hale gelmeden başlatılmaz. Modülerleştirme ayrı mimari karar ve geçiş planı gerektirir.

## CI ve değişiklik kapısı

1. Her küçük refaktör önce dar kapsamlı derleme/testlerle doğrulanır; uygun olduğunda tüm CI matrisi (JVM unit tests, Compose UI tests, APK build) çalıştırılır.
2. CI devam ederken aynı alanda yeni refaktör başlatılmaz. CI başarısızsa önce hata teşhis edilir ve düzeltilir; kırmızı CI üzerine yeni iş eklenmez.
3. Bir dosya `[T]` yapılmadan önce ilgili CI çalışmasının run bağlantısı/numarası ve başarılı işleri kayıt altına alınır.
4. CI başarısı, yalnızca kapsadığı commit ve testler için kanıttır; kapsamadığı davranışlar için genel doğruluk iddiası oluşturmaz.
5. Yardımcı/ara dosyalar hedef ağaçta ayrı hedef girdisi olarak tanımlı değilse hedef dosya sayısına eklenmez. Bunlar ilgili hedef dosyanın eşleştirme/audit notunda kaydedilir; hedef envanter ve yüzde yapay biçimde büyütülmez.

## Güncelleme kuralları

1. Yalnızca dosya satırlarının durumu güncellenir; klasörlere durum veya puan verilmez.
2. `[M]` için hedef dosyanın işlevsel karşılığı `Android_final` dalında içerik üzerinden doğrulanmalıdır; fiziksel yol farklı olabilir.
3. `[G]`, `[K]` ve `[T]` geçişleri yukarıdaki ölçütlere göre kanıtlanır; durumlar yalnızca yüzdeyi artırmak amacıyla yükseltilmez.
4. `[E]` durumunda önceki ilerleme puanı korunur; engel çözülünce kaldığı basamaktan devam edilir.
5. `[X]` eski yol için kullanılır. Yeni hedef yol varsa ayrı dosya girdisi olarak eklenir ve commit belirtilir.
6. Her güncellemede dosya sayısı, durum dağılımı, genel yüzde, takip dalının HEAD commit'i ve doğrulama tarihi yeniden hesaplanır.
7. Bu belge yalnızca dosya bazlı uygulama ağacıdır; aşama/roadmap ilerlemesi ayrı tracker'da tutulur.


## 2026-12-31 doğrulanmış responsive UI güncellemeleri

Hedef dosya envanterindeki 162 kayıt ve durum dağılımı bu iş paketinde değişmedi; yapılan düzenlemeler mevcut uygulama dosyaları ile test kaynakları üzerindedir. Yardımcı test dosyaları hedef dosya paydasına eklenmez. Dosya bazlı puanlama, yeni bir hedef mimari dosyası taşınmadığı için aynı kalır: H=117, M=39, G=2, K=0, T=4, E=0, X=0; eşit ağırlıklı ilerleme %9.10.

- `AppNavHost.kt`: dar ekranlarda drawer genişliğinin kullanılabilir ekran genişliğini aşmaması sağlandı; 600dp ve 840dp tablet eşikleri korundu. Unit testler 0dp, kompakt ekran ve tablet eşiklerini kapsıyor.
- `SidebarDrawer.kt`: marka başlığı ve profil kartı sabit kalırken menü öğeleri ayrı kaydırılabilir alana alındı. `sidebar-brand-title` test etiketiyle selector belirsizliği giderildi.
- `LibraryScreen.kt`: 520dp altında sayım etiketi üst satıra, filtre kontrolleri yatay kaydırılabilir satıra alındı; 48dp minimum etkileşim yüksekliği korundu. `LibraryResponsiveLayoutTest` 320dp genişlik ve uzun tür etiketiyle test ediyor.
- Responsive drawer doğrulaması: [CI run 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021), commit `abb441ef5feec5ad61d52d9b46a5838c2ecba3ed` — JVM ve Compose UI testleri başarılı; Native APK manuel workflow olduğu için atlandı.
- Library filtre doğrulaması: [CI run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379), commit `98ed0c5b3bd21ec5d08125508f1411656c54805d` — JVM ve Compose UI testleri başarılı; Native APK atlandı.

Bu CI kanıtları hedeflenen drawer/Library düzenlemelerini doğrular; tüm ekranlarda küçük/büyük font, landscape, erişilebilirlik ve gerçek cihaz responsive kabulünün tamamlandığı anlamına gelmez.


## 2026-12-31 — Touch target and typography package CI verification

- **Validated source HEAD:** `e8321d4b58497d04556647a1196ac604a7c70bea`.
- **CI:** [Run #396 / 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) — JVM unit tests: `success`; Compose UI emulator tests: `success`; Native Home APK: `skipped` (manual `workflow_dispatch`).
- Touch-target work in the package adds minimum 48dp bounds to sidebar navigation, Home section/hero/genre actions, and Library taste/status/filter actions. Detail/Profile small text declarations were raised from 9sp to 11sp; Home 7sp text was raised to 10sp.
- The final Home genre assertion now scrolls the outer lazy list to the genre section before querying the lazily composed chip. The test retains explicit 48dp width/height assertions.
- Target architecture inventory remains 162 entries; this package does not physically split target files, so status counts and equal-weight progress remain H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%**. Test/helper files remain outside the target denominator.
- Local Gradle execution was unavailable in the working environment; pre-push source/diff/static checks were performed. CI provides the successful JVM and emulator test evidence. Physical-device, TalkBack, font-scale, and OEM validation remain open.


## 2026-12-31 — Collapsed bottom navigation discoverability CI verification

- **Validated source HEAD:** `92e60d9afd2ae9822fd89b346ad848a9eb2770b2`.
- **CI:** [Run #397 / 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) — JVM unit tests: `success`; Compose UI emulator tests: `success`; Native Home APK: `skipped` (manual `workflow_dispatch`).
- **Current branch tree check:** 124 recursive tree records = 79 blobs + 45 folders. `android/app/src/main` has 41 Kotlin files, `src/test` has 4 Kotlin files and `src/androidTest` has 3 Kotlin files. The two new test files (`BottomBarMetricsTest.kt`, `BottomBarCompactTest.kt`) are helper/test files and stay outside the target denominator.
- **Target inventory:** 162 entries unchanged; statuses unchanged H=117, M=39, G=2, K=0, T=4, E=0, X=0; equal-weight progress **9.10%**. This package changes component behavior and tests, not target file boundaries.
- `AppBars.kt` compact bottom bar: preferred width 76dp bounded by available width (`calculateCompactBottomBarWidth`), selected icon plus expand chevron, compact semantics (`Role.Button`, expand `onClickLabel`, `"<selected>, <expand>"` content description, collapsed state description), expanded state description (`primary-navigation-expanded`), and reduced-motion handling through `rememberReducedMotion()` (0ms tween, snapped pill index, no bounce, 0ms tint/scale).
- `strings.xml` / `values-tr/strings.xml`: `nav_expand`, `nav_state_collapsed`, `nav_state_expanded`.
- Tests: 4 new JVM tests in `BottomBarMetricsTest`; 4 new Compose UI tests in `BottomBarCompactTest` for collapsed affordance/touch target, expand selection retention, collapse/re-expand retention, and 280dp compact width layout. Existing navigation tests were not weakened.
- **Local pre-push checks:** `gradle testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon` → `BUILD SUCCESSFUL`; 23 JVM tests passed (0 failures), androidTest sources compiled; `gradle lintDebug --no-daemon` → `BUILD SUCCESSFUL` (pre-existing warnings only); `git diff --check` clean. Local emulator Compose UI execution was not possible (no KVM/emulator in this environment); CI emulator job supplies that evidence.
- **Remaining open:** physical-device hit testing, TalkBack traversal, full large-font/landscape matrix, theme visual comparison, and reduced-motion coverage outside the bottom bar remain open. System back behavior was intentionally left unchanged; bar collapse is chrome state, not a navigation layer.


## 2026-12-31 — Design consistency CI verification

- **Validated source HEAD:** `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`.
- **CI:** [Run #398 / 52873048340](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340) — JVM unit tests: `success`; Compose UI emulator tests: `success`; Native Home APK: `skipped` (manual `workflow_dispatch`).
- **Current branch tree check:** 128 recursive tree records = 82 blobs + 46 folders. `android/app/src/main` has 41 Kotlin files, `src/test` has 6 Kotlin files and `src/androidTest` has 4 Kotlin files. The three new test files (`BottomBarThemeColorTest.kt`, `NavigationTransitionTest.kt`, `TastePillTouchTargetTest.kt`) are helper/test files and stay outside the target denominator.
- **Target inventory:** 162 entries unchanged; statuses unchanged H=117, M=39, G=2, K=0, T=4, E=0, X=0; equal-weight progress **9.10%**. This package changes component styling, motion and tests, not target file boundaries.
- `AppBars.kt`: expanded bottom navigation tab tints now use `bottomBarIconTint` with `LocalCinethosPalette` tokens (`accent` selected, `textSecondary` unselected), and the capsule/pill border highlights follow light/dark tokens instead of fixed white/black values.
- `AboutComponents.kt`: `CinethosAboutTheme` now chooses `darkColorScheme` or `lightColorScheme` from the active global palette and maps `surfaceVariant`/`outline` roles.
- All 48 `10.sp` text declarations in 12 main source files were raised to the documented 11sp minimum; tight line heights were adjusted.
- Remaining compact controls now enforce at least 48dp touch targets: Explore clear/filter/section action/shelf button; Taste profile edit/filter pills/sort/match badge/bookmark/load more; Settings accent cards/picker options; Operations action chips/frequency chips; Home lucky actions; About feedback category; Detail back/status/rating metric.
- Alert dialogs in Detail, Library, Taste, About, Settings and Operations now share the elevated dialog surface, title/content colors and an 18sp SemiBold title style.
- Reduced-motion handling was added to primary auxiliary/universe route transitions (`navigationTransitionDurations`) and Settings nested page transitions; the bottom bar already honored it.
- Tests: 2 new JVM tests in `BottomBarThemeColorTest`, 2 new JVM tests in `NavigationTransitionTest`, 1 new Compose UI test in `TastePillTouchTargetTest`; existing tests were not weakened.
- **Local pre-push checks:** `gradle testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon` → `BUILD SUCCESSFUL`; 27 JVM tests passed (0 failures), androidTest sources compiled; `gradle lintDebug --no-daemon` → `BUILD SUCCESSFUL` (pre-existing warnings only); `git diff --check` clean. Local emulator Compose UI execution was not possible (no KVM/emulator in this environment); the CI emulator job supplies that evidence.
- **Remaining open:** full shared typography scale adoption beyond the 11sp minimum, remaining card radius outliers (13/14/15/17/18dp vs 16dp standard), theme-independent match badge colors and placeholder gradients, legacy dark-only preview palette objects, reduced-motion coverage for Home/Detail/Taste continuous animations, hardcoded Turkish accessibility strings vs string resources, and physical-device/TalkBack/large-font/landscape/Light-Dark-OLED visual validation.


## 2026-12-31 — Comprehensive UI improvement package CI verification

- Validated source HEAD: `ce4d5c8610fab92fd7de36f0260a1acd3b353610`; [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) passed JVM unit tests and Compose UI emulator tests. Native Home APK was skipped because it is manually dispatched.
- Current branch tree check: 130 recursive tree records = 84 blobs + 46 folders. `android/app/src/main` has 41 Kotlin files, `src/test` has 7 Kotlin files and `src/androidTest` has 5 Kotlin files. The two new test files (`CinethosDesignSystemTest.kt`, `DesignSystemUiTest.kt`) are test/helper files and stay outside the target denominator.
- Target inventory: 162 entries unchanged; statuses unchanged H=117, M=39, G=2, K=0, T=4, E=0, X=0; equal-weight progress **9.10%**. Shared tokens were added inside existing `CinethosTheme.kt`; target theme files (`Typography.kt`, `Shapes.kt`, `Dimensions.kt`, `Color.kt`) are still not physically split.
- Changes: shared `CinethosTypography`, `CinethosShapes` and `CinethosSpacing` tokens; palette `onAccent` and match colors for Light/Dark/OLED; reduced-motion handling for Home/Detail/Operations/AppNavHost and Taste feedback; legacy `CinethosColors`/`DetailColors` removed; category, fallback, Settings and Profile colors connected to palette tokens; card radius outliers 13/14/15/17/18/22/30dp removed; accessibility labels moved to Turkish/English string resources.
- New tests: 5 JVM tests in `CinethosDesignSystemTest` and 4 Compose UI tests in `DesignSystemUiTest`; `MainActivityNavigationTest` selectors now use `R.string.a11y_open_navigation_menu` without removing assertions.
- Local pre-push checks: `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` succeeded; 32 JVM tests passed with 0 failures; `git diff --check` clean. Local emulator Compose UI execution was not possible (no KVM/emulator); the CI emulator job supplied that evidence.
- Remaining open: physical-device, TalkBack, all-screen large-font, landscape and Light/Dark/OLED visual validation; target theme file split; compact radius/glyph exceptions and deliberate artwork/poster/preview swatch colors need visual review; feature preview palette defaults and remaining local compact font sizes.


## 2027-01-01 — Post-audit integrated UI remediation CI verification

- **Starting / ending HEAD:** `284ba6a89e97ad8fadfda44c3b405c9e71c07191` → `fa953da707a510fde665f3ed50b98a157ea22f33` (`Android_final`).
- **CI:** [Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) — `Run JVM unit tests` = `success` (36 JVM tests, 0 failures); `Run Compose UI tests on emulator` = `success` (28 instrumentation tests in 7 files, including 12 new tests); `Build native Home APK` = `skipped` (manual `workflow_dispatch`, expected, not counted as test success).
- **Current branch tree check:** 134 recursive tree records = 88 blobs + 46 folders. `android/app/src/main` has 42 Kotlin files, `src/test` has 8 Kotlin files and `src/androidTest` has 7 Kotlin files. Four files were added in this package: `core/designsystem/CinethosLayout.kt`, `test/.../CinethosLayoutTest.kt`, `androidTest/.../ResponsiveUiMatrixTest.kt`, `androidTest/.../AccessibilityAndMotionUiTest.kt`.
- **Target inventory:** 162 entries unchanged; statuses unchanged H=117, M=39, G=2, K=0, T=4, E=0, X=0; equal-weight progress **9.10%**. The package changed existing screens/theme/resources and helper/test files without splitting target architecture files.
- **Changed source files:** `CinethosTheme.kt`, `core/designsystem/CinethosLayout.kt` (new), `HomeScreen.kt`, `HomeCollectionScreens.kt`, `DetailScreen.kt`, `LibraryScreen.kt`, `ProfileScreen.kt`, `SeriesDetailScreen.kt`, `SettingsFlowScreen.kt`, `AuxiliaryScreens.kt`, `OperationsCenterScreen.kt`, `explore/CinethosExploreScreen.kt`, `feature/search/SearchScreen.kt`, `taste/TasteScreen.kt`, `taste/TasteComponents.kt`, `about/AboutComponents.kt`, `about/AboutSubscreens.kt`, `about/CinethosAboutScreen.kt`, `about/ReleaseNotesScreen.kt`, `core/designsystem/components/AppBars.kt`, `core/designsystem/components/SidebarDrawer.kt`, `values/strings.xml`, `values-tr/strings.xml`.
- **Changed/new test files:** `test/.../CinethosDesignSystemTest.kt` (5→7 tests), `test/.../CinethosLayoutTest.kt` (new, 2 tests), `androidTest/.../ResponsiveUiMatrixTest.kt` (new, 6 tests), `androidTest/.../AccessibilityAndMotionUiTest.kt` (new, 6 tests). Existing `LibraryResponsiveLayoutTest`, `TastePillTouchTargetTest`, `DesignSystemUiTest`, `BottomBarCompactTest`, `BottomBarMetricsTest` and navigation tests were preserved and not weakened.
- **New tokens:** typography semantic aliases and roles `ScreenTitle`, `SectionTitle`, `TitleMedium`, `CardTitle`, `Body`, `Secondary`, `Button`, `Overline`, brand `RankNumber` 64sp, `RatingValue` 28sp, `Monogram` 24sp and `CinethosMaterialTypography` bridge; shape aliases `LargeCard`, `Card`, `SmallCard`, `Dialog`, `Button`, `Chip`, `IconControl`, `Drawer`, `Sheet`; spacing `Xxs`, `ScreenHorizontal`, `CardPadding`, `SectionGap`, `LargeSectionGap` (all 4dp-based).
- **Accessibility/resources:** 10 new `a11y_*` keys with English/Turkish parity and format args (`a11y_favorite_add/remove`, `a11y_clear_search`, `a11y_watch_state`, `a11y_sort_order`, `a11y_copy_build_number`, `a11y_expand_section`, `a11y_collapse_section`, `a11y_not_selected`, `a11y_nav_compact_state`); all direct screen `fontSize =` declarations removed (only `CinethosTheme.kt` token definitions remain).
- **Reduced motion:** `rememberReducedMotion()` existing helper preserved and covered by tests with `LocalReducedMotionOverride`; Home ambient wave/dot backdrop and Detail ambient backdrop + aperture rotation/breathing stop under reduced motion; existing BottomBar/AppNavHost/Settings/Operations/Taste handling retained. Tests assert `home-motion-static`/`home-motion-animated`, `detail-ambient-static`/`detail-ambient-animated`, `detail-aperture-static`/`detail-aperture-animated` and prove the preference changes the composition branch.
- **Theme evidence:** JVM contrast test covers Light/Dark/OLED × all four accent palettes for textPrimary/textSecondary/accent on background/elevated/card/surface, onAccent, and error/success/warning on background/card surfaces at ≥4.5:1 (large text/graphics target). Light Midnight Violet accent was darkened `#6B4EFF`→`#5B3FE0` to clear 4.5:1 on the light surface. OLED true-black background is preserved. No screenshot/visual comparison and no physical-device/TalkBack validation were performed (no local KVM/emulator; CI ran automated Compose tests only). Divider subtle contrast was not asserted at 3:1 and remains a visual-review item.
- **Responsive matrix actually covered (Compose UI):** Home collections (4 pages) at 320/360/393/412dp × font scales 1.0/1.3/1.5/2.0, plus 600×800@1.5, 840×400@2.0 and 840×800@1.0 for Universes/Recent; Library at 320/360/393/412 × 1.0/2.0, 600×800@1.5 wide 2-column, 320×720@2.0 empty state; Home and Detail at 320×720@2.0, 360×720@1.0, 412×720@1.5, 840×400@2.0 landscape; Taste/Explore/Profile/SeriesDetail/Search/Settings/Operations at 320×720@2.0, 393×720@1.0, 840×400@2.0; About at 320×720@2.0, 412×720@1.3, 840×400@2.0. Dialog/BottomSheet-specific large-font/keyboard matrices and standalone ReleaseNotes/Feedback/License subscreens were not individually covered.
- **48dp/semantics tests:** new assertions cover `CinethosPosterCard` status target 48dp with localized contentDescription/click action, and collection filter chip 48dp + selected + click; existing PageTopBar/AboutTopBar/Taste tier/FilterPill/FormatFilterPill/Library filter 48dp tests remain. Expanded state uses localized `stateDescription` because the project Compose version has no resolved `expanded` semantics property.
- **Local pre-push checks:** `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` → `BUILD SUCCESSFUL`; 36 JVM tests, 0 failures; androidTest sources compiled; lint successful (pre-existing deprecation warnings only); `git diff --check` clean; `git diff` review completed. Local emulator Compose UI execution was not possible (no `/dev/kvm`/emulator); CI provided the emulator result.
- **Remaining/unverified:** physical-device rendering, TalkBack traversal, full large-font/landscape matrix for dialogs/BottomSheets/keyboard, standalone auxiliary/about subscreens, screenshot comparison of Light/Dark/OLED screens, OEM behavior, and divider/artwork visual sign-off.


Bu bölüm, dosya ağacına eklenen test/CI yardımcı dosyalarını ve 2027-01-02 CI doğrulamasını kayda geçirir; hedef envanterdeki 162 dosyanın durumları değişmediği için ağaçtaki [H]/[M]/[T] işaretleri aynen korunur.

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
