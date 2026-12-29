# Cinethos — Dosya Bazlı Uygulama Ağacı

> Dosya bazlı ilerleme kaydı. Her dosya eşit ağırlıktadır; klasör, özellik ve faz ağırlığı yoktur.

**Kaynak mimari ağacı:** [`uygulama ağacı.txt`](./uygulama%20a%C4%9Fac%C4%B1.txt)  
**Takip dalı:** `Android_final`  
**Ağaç satırı:** 303  
**Dosya girdisi:** 161  
**Durum dağılımı:** H=156, M=5, G=0, K=0, T=0, E=0, X=0  
**Güncelleme tarihi:** 2026-12-29  
**Doğrulanan Android_final HEAD:** `5e93c042eb1c24806f04924efcabcf0a75c9f9e3`

## İlerleme özeti

- **Genel ilerleme:** **%0.78**
- **Hesaplama:** `(dosya durum puanları toplamı / 161)`
- **Bir dosyanın ağırlığı:** `100 / 161 = %0,6211`
- **Bir durum basamağının genel katkısı:** `25 / 161 = %0,1553`

Her dosyanın katkısı eşittir. Dosyanın büyüklüğü, önemi veya satır sayısı hesaba katılmaz. Yüzde iki ondalık basamakla gösterilir; hesaplama yuvarlanmamış değerlerle yapılır. Bu denetimde hedef ağaçtaki `app/` yolları gerçek depodaki `android/app/` köküyle eşleştirildi; yalnızca tam göreli yolu birebir bulunan dosyalar `[M]` yapıldı. Dosya adı benzerliği tek başına eşleşme kabul edilmedi.

## Durum kodları

| Kod | Durum | Dosya puanı |
|---|---|---:|
| `[H]` | Hedef / henüz doğrulanmadı | %0 |
| `[M]` | Dosya mevcut | %25 |
| `[G]` | Geliştiriliyor | %50 |
| `[K]` | Kod tamam, test bekliyor | %75 |
| `[T]` | Tamamlandı | %100 |
| `[E]` | Engelli | Önceki puan korunur |
| `[X]` | Kaldırıldı / yeri değişti | Paydadan çıkarılır; yeni yol ayrı dosya olarak sayılır |

**Özel durum kuralları**
- `[E]`: Dosyanın en son ulaştığı puan korunur; engel çözülene kadar puan artmaz. İlk kez engelli olarak kaydedilirse %0'dan başlar. Engel ve bağımlılık kısa not olarak dosya satırının dışında, değişiklik kaydında belirtilir.
- `[X]`: Eski yol ağaçta geçmiş kaydı olarak tutulur ancak paydada sayılmaz. Taşınan dosyanın yeni yolu ayrı satırda izlenir ve normal dosya puanı alır. Silinmiş ve yerine geçmeyen dosya kapsamdan çıkarılır.
- `[H]`–`[T]` durumları arasındaki her geçiş 25 puanlık eşit adımdır.

## Son gerçek kontrol

- Recursive Git tree: 84 kayıt (61 dosya blob'u, 23 klasör); `truncated=false`.
- Hedef ağaçtaki 161 durumlu dosya girdisinden 5 tanesinin gerçek yolu doğrulandı: `AndroidManifest.xml`, `MainActivity.kt`, İngilizce `strings.xml`, `colors.xml`, Türkçe `strings.xml`.
- Bu 5 dosya yalnızca `[M]` olarak işaretlendi. Derleme başarısı dosya bazında tamamlanma veya test kabulü anlamına gelmediği için `[K]`/`[T]` verilmedi.
- Başarılı CI: [Android Home APK — run 52416765242](https://github.com/SiriusBrahim/Cinethos/actions/runs/52416765242). `Build native Home APK` işi ve `Assemble debug APK` adımı başarılı. Bu workflow unit/instrumentation test çalıştırmıyor.
- Hedef ağaçtaki diğer dosyalar gerçek depoda farklı ad/konumda veya henüz bulunamadı; ek kanıt olmadan `[X]` taşındı olarak işaretlenmedi.

## Uygulama ağacı

```text
Cinethos/
│
├── app/
│   ├── build.gradle.kts [H]
│   ├── proguard-rules.pro [H]
│   │
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml [M]
│       │   │
│       │   ├── java/app/cinethos/mobile/
│       │   │   │
│       │   │   ├── MainActivity.kt [M]
│       │   │   ├── CinethosApp.kt [H]
│       │   │   │
│       │   │   ├── core/
│       │   │   │   │
│       │   │   │   ├── navigation/
│       │   │   │   │   ├── Routes.kt [H]
│       │   │   │   │   ├── AppNavHost.kt [H]
│       │   │   │   │   ├── NavigationActions.kt [H]
│       │   │   │   │   └── NavigationExtensions.kt [H]
│       │   │   │   │
│       │   │   │   ├── designsystem/
│       │   │   │   │   ├── theme/
│       │   │   │   │   │   ├── CinethosTheme.kt [H]
│       │   │   │   │   │   ├── Color.kt [H]
│       │   │   │   │   │   ├── Typography.kt [H]
│       │   │   │   │   │   ├── Shapes.kt [H]
│       │   │   │   │   │   ├── Dimensions.kt [H]
│       │   │   │   │   │   └── ThemePreferences.kt [H]
│       │   │   │   │   │
│       │   │   │   │   └── components/
│       │   │   │   │       ├── AppBars.kt [H]
│       │   │   │   │       ├── SidebarDrawer.kt [H]
│       │   │   │   │       ├── MediaCards.kt [H]
│       │   │   │   │       ├── MediaPoster.kt [H]
│       │   │   │   │       ├── RatingComponents.kt [H]
│       │   │   │   │       ├── CinethosControls.kt [H]
│       │   │   │   │       ├── StatePanels.kt [H]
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
│       │   │   │   │   ├── HomeScreen.kt [H]
│       │   │   │   │   ├── HomeViewModel.kt [H]
│       │   │   │   │   ├── HomeUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── explore/
│       │   │   │   │   ├── ExploreScreen.kt [H]
│       │   │   │   │   ├── ExploreViewModel.kt [H]
│       │   │   │   │   ├── ExploreUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── taste/
│       │   │   │   │   ├── TasteScreen.kt [H]
│       │   │   │   │   ├── TasteViewModel.kt [H]
│       │   │   │   │   ├── TasteUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── library/
│       │   │   │   │   ├── LibraryScreen.kt [H]
│       │   │   │   │   ├── LibraryViewModel.kt [H]
│       │   │   │   │   ├── LibraryUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── search/
│       │   │   │   │   ├── SearchScreen.kt [H]
│       │   │   │   │   ├── SearchViewModel.kt [H]
│       │   │   │   │   ├── SearchUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── detail/
│       │   │   │   │   ├── DetailScreen.kt [H]
│       │   │   │   │   ├── DetailViewModel.kt [H]
│       │   │   │   │   ├── DetailUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── series/
│       │   │   │   │   ├── SeriesDetailScreen.kt [H]
│       │   │   │   │   ├── SeasonScreen.kt [H]
│       │   │   │   │   ├── EpisodeScreen.kt [H]
│       │   │   │   │   └── SeriesUiState.kt [H]
│       │   │   │   │
│       │   │   │   ├── universes/
│       │   │   │   │   ├── UniversesScreen.kt [H]
│       │   │   │   │   ├── UniverseDetailScreen.kt [H]
│       │   │   │   │   └── UniverseViewModel.kt [H]
│       │   │   │   │
│       │   │   │   ├── profile/
│       │   │   │   │   ├── ProfileScreen.kt [H]
│       │   │   │   │   ├── ProfileViewModel.kt [H]
│       │   │   │   │   ├── ProfileUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── settings/
│       │   │   │   │   ├── SettingsScreen.kt [H]
│       │   │   │   │   ├── SettingsViewModel.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── operations/
│       │   │   │   │   ├── OperationsCenterScreen.kt [H]
│       │   │   │   │   ├── OperationsViewModel.kt [H]
│       │   │   │   │   ├── OperationsUiState.kt [H]
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   └── about/
│       │   │   │       ├── AboutScreen.kt [H]
│       │   │   │       ├── AboutViewModel.kt [H]
│       │   │   │       ├── OpenSourceLicensesScreen.kt [H]
│       │   │   │       ├── LegalDocumentsScreen.kt [H]
│       │   │   │       └── FeedbackScreen.kt [H]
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
│       │   │   │   ├── cinethos_mark.png [H]
│       │   │   │   ├── ic_home.xml [H]
│       │   │   │   ├── ic_explore.xml [H]
│       │   │   │   ├── ic_search.xml [H]
│       │   │   │   ├── ic_library.xml [H]
│       │   │   │   └── ic_profile.xml [H]
│       │   │   ├── mipmap/
│       │   │   ├── values/
│       │   │   │   ├── strings.xml [M]
│       │   │   │   ├── colors.xml [M]
│       │   │   │   ├── themes.xml [H]
│       │   │   │   └── dimens.xml [H]
│       │   │   ├── values-tr/
│       │   │   │   └── strings.xml [M]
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
│       ├── build.gradle.kts [H]
│       ├── settings.gradle.kts [H]
│       ├── gradle.properties
│       ├── gradle/libs.versions.toml [H]
│       ├── .gitignore
│       └── README.md [H]
```

## Güncelleme kuralları

1. Yalnızca dosya satırlarının durumu güncellenir; klasörlere durum veya puan verilmez.
2. `[M]` için dosyanın tam yolu `Android_final` dalında doğrulanmalıdır.
3. `[G]`, `[K]` ve `[T]` için dosya içeriği incelenir; `[K]` ve `[T]` test/CI veya uygun doğrulama kanıtı gerektirir.
4. `[E]` durumunda önceki ilerleme puanı korunur; engel çözülünce kaldığı basamaktan devam edilir.
5. `[X]` eski yol için kullanılır. Yeni yol varsa ayrı dosya girdisi olarak eklenir ve commit belirtilir.
6. Her güncellemede dosya sayısı, durum dağılımı, genel yüzde, takip dalının HEAD commit'i ve doğrulama tarihi yeniden hesaplanır.
7. Bu belge yalnızca dosya bazlı uygulama ağacıdır; aşama/roadmap ilerlemesi ayrı tracker'da tutulur.
