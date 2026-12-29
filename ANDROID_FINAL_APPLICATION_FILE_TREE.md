# Cinethos — Dosya Bazlı Uygulama Ağacı

> Bu belge, `uygulama ağacı.txt` içindeki ağaç yapısını korur ve **her dosyanın durumunu doğrudan ağaç üzerinde** gösterir. Görev listesi veya faz takip belgesi değildir.

**Kaynak mimari ağacı:** [`uygulama ağacı.txt`](./uygulama%20a%C4%9Fac%C4%B1.txt)  
**Takip dalı:** `Android_final`  
**Kaynak dosyanın satır sayısı:** 303  
**Ağaçta tanımlı dosya girdisi:** 161  
**Güncelleme tarihi:** 2026-12-29

## Durum gösterimi

- `〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕`: Dosya mimari ağaçta tanımlı; aynı tam yolun `Android_final` dalında mevcut olduğu henüz doğrulanmadı.
- `〔DURUM: DOSYA MEVCUT〕`: Tam yol Git ağacında bulundu; kodun tamamlığı hakkında hüküm vermez.
- `〔DURUM: GELİŞTİRİLİYOR〕`: Dosya mevcut; sorumluluğunun bir kısmı uygulanmış.
- `〔DURUM: KOD TAMAM — TEST BEKLİYOR〕`: Dosya içeriği gözden geçirildi; ilgili test/kanıt henüz yok.
- `〔DURUM: TAMAMLANDI〕`: Dosya sorumluluğu ve ilgili doğrulama kanıtı kabul edildi.
- `〔DURUM: ENGELLİ〕`: Dosyanın ilerlemesi açıkça kaydedilmiş bir bağımlılık/engel nedeniyle durmuş.
- `〔DURUM: KALDIRILDI / YERİ DEĞİŞTİ〕`: Eski yol korunur; yeni yol ve commit not edilir.

**İlerleme yalnızca dosya girdileri üzerinden takip edilir.** Klasörler, paketler ve fazlar puanlanmaz. Bir dosyanın varlığı tek başına tamamlanma sayılmaz. Durumlar, `Android_final` dalındaki gerçek tam dosya yolu ve içerik incelenerek değiştirilir.

## Uygulama ağacı ve dosya durumları

Aşağıdaki ağaç, kaynak dosyadaki 303 satırın tamamından oluşturulmuştur. Dosya girdileri ayrı ayrı işaretlenmiştir. İlk durumlar, mimari ağaçtaki hedef yolların gerçek Git yollarıyla eşleşmesi doğrulanmadığı için bilinçli olarak doğrulanmamış durumdadır.

```text
Cinethos/
│
├── app/
│   ├── build.gradle.kts 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│   ├── proguard-rules.pro 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│   │
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │
│       │   ├── java/app/cinethos/mobile/
│       │   │   │
│       │   │   ├── MainActivity.kt                      // Sadece setContent + tema girişi 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── CinethosApp.kt                       // Application (Coil, DI, log) 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   ├── core/
│       │   │   │   │
│       │   │   │   ├── navigation/
│       │   │   │   │   ├── Routes.kt                    // Tip güvenli rotalar (sealed class) 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── AppNavHost.kt                // NavHost + BackStack 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── NavigationActions.kt         // Ortak navigasyon aksiyonları 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── NavigationExtensions.kt      // NavBackStackEntry uzantıları 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── designsystem/
│       │   │   │   │   ├── theme/
│       │   │   │   │   │   ├── CinethosTheme.kt         // Ana tema + Light/Dark/OLED 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── Color.kt                 // Tek renk doğruluk kaynağı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── Typography.kt            // Min 11sp kuralı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── Shapes.kt                // Köşe yuvarlatma standartları 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── Dimensions.kt            // 48dp touch, padding, alpha 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   └── ThemePreferences.kt      // Tema tercihi (DataStore) 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │
│       │   │   │   │   └── components/
│       │   │   │   │       ├── AppBars.kt               // TopBar, BottomBar, PageTopBar 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── SidebarDrawer.kt         // Yan menü + profil kartı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── MediaCards.kt            // PosterCard, CastCard 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── MediaPoster.kt           // Poster görsel + placeholder 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── RatingComponents.kt      // RatingBadge, MatchBadge 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── CinethosControls.kt      // Button, Chip, Card 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── StatePanels.kt           // Loading, Empty, Error 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── LoadingComponents.kt     // Skeleton, shimmer 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       └── DialogComponents.kt      // Ortak diyaloglar 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   ├── domain/
│       │   │   │   │
│       │   │   │   ├── model/
│       │   │   │   │   ├── Media.kt                     // Ortak medya özellikleri 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── Movie.kt                     // Filme özgü alanlar 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── TvSeries.kt                  // Diziye özgü alanlar 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── Season.kt                    // Sezon modeli 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── Episode.kt                   // Bölüm modeli 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── Person.kt                    // Oyuncu/yönetmen 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── Genre.kt                     // Tür 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── UserProfile.kt               // Kullanıcı profili 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── WatchState.kt                // İzleme durumu enum 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── WatchHistory.kt              // İzleme geçmişi 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── LibraryEntry.kt              // Kütüphane kaydı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZLER (sözleşmeler)
│       │   │   │   │   ├── MediaRepository.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── LibraryRepository.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ProfileRepository.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── PreferencesRepository.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── BackupRepository.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   └── usecase/                         // SADECE gerekli olanlar
│       │   │   │       ├── media/
│       │   │   │       │   ├── GetMediaDetailsUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │   ├── SearchMediaUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │   └── GetSimilarMediaUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │
│       │   │   │       ├── library/
│       │   │   │       │   ├── UpdateWatchStateUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │   ├── GetLibraryUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │   └── CalculateStatisticsUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       │
│       │   │   │       └── taste/
│       │   │   │           ├── CalculateTasteProfileUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │           └── GetRecommendationsUseCase.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   ├── data/
│       │   │   │   │
│       │   │   │   ├── repository/                      // ARAYÜZ UYGULAMALARI
│       │   │   │   │   ├── MediaRepositoryImpl.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── LibraryRepositoryImpl.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ProfileRepositoryImpl.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── PreferencesRepositoryImpl.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── BackupRepositoryImpl.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── local/
│       │   │   │   │   ├── database/
│       │   │   │   │   │   ├── CinethosDatabase.kt      // Room veritabanı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── dao/
│       │   │   │   │   │   │   ├── MediaDao.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   ├── LibraryDao.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   ├── PersonDao.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   └── ProfileDao.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── entity/
│       │   │   │   │   │   │   ├── MediaEntity.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   ├── LibraryEntity.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   ├── PersonEntity.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   │   └── ProfileEntity.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │   ├── converter/               // TypeConverter'lar
│       │   │   │   │   │   ├── migration/               // Room migration'ları
│       │   │   │   │   │   └── DatabaseModule.kt        // DI modülü 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   │
│       │   │   │   │   └── preferences/
│       │   │   │   │       ├── DataStoreManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── UserPreferences.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       └── ThemePreferencesDataSource.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── remote/
│       │   │   │   │   └── tmdb/
│       │   │   │   │       ├── TmdbApi.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── TmdbService.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── dto/
│       │   │   │   │       │   ├── MovieDto.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       │   ├── TvDto.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       │   ├── PersonDto.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       │   └── CreditsDto.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │       ├── mapper/                  // DTO → Domain
│       │   │   │   │       └── TmdbModule.kt            // DI modülü 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   └── mapper/                          // Genel mapper'lar
│       │   │   │       ├── MediaMapper.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       ├── LibraryMapper.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       └── ProfileMapper.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   ├── feature/
│       │   │   │   │
│       │   │   │   ├── home/
│       │   │   │   │   ├── HomeScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── HomeViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── HomeUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── explore/
│       │   │   │   │   ├── ExploreScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ExploreViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ExploreUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── taste/
│       │   │   │   │   ├── TasteScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── TasteViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── TasteUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── library/
│       │   │   │   │   ├── LibraryScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── LibraryViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── LibraryUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── search/
│       │   │   │   │   ├── SearchScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── SearchViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── SearchUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── detail/
│       │   │   │   │   ├── DetailScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── DetailViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── DetailUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── series/
│       │   │   │   │   ├── SeriesDetailScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── SeasonScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── EpisodeScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── SeriesUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── universes/
│       │   │   │   │   ├── UniversesScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── UniverseDetailScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── UniverseViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── profile/
│       │   │   │   │   ├── ProfileScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ProfileViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ProfileUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── settings/
│       │   │   │   │   ├── SettingsScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── SettingsViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   ├── operations/
│       │   │   │   │   ├── OperationsCenterScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── OperationsViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── OperationsUiState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── components/
│       │   │   │   │
│       │   │   │   └── about/
│       │   │   │       ├── AboutScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       ├── AboutViewModel.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       ├── OpenSourceLicensesScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       ├── LegalDocumentsScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       └── FeedbackScreen.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   ├── service/
│       │   │   │   │
│       │   │   │   ├── backup/
│       │   │   │   │   ├── BackupManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ExportManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── ImportManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── BackupValidator.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── cache/
│       │   │   │   │   ├── CacheManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── ImageCacheManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   ├── worker/
│       │   │   │   │   ├── BackupWorker.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   ├── SyncWorker.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │   └── CacheCleanupWorker.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   │
│       │   │   │   └── task/
│       │   │   │       ├── TaskManager.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       ├── TaskState.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │       └── TaskType.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   ├── di/
│       │   │   │   ├── AppModule.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── RepositoryModule.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── NetworkModule.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── DatabaseModule.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   └── UseCaseModule.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │
│       │   │   └── common/
│       │   │       ├── result/
│       │   │       │   ├── AppResult.kt                   // Success/Error/Loading 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │       │   └── AppError.kt                    // Hata kategorileri 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │       ├── formatting/
│       │   │       │   ├── DateFormatter.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │       │   └── NumberFormatter.kt 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │       └── extensions/
│       │   │
│       │   ├── res/
│       │   │   ├── drawable/
│       │   │   │   ├── cinethos_mark.png                  // TEK marka kaynağı 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── ic_home.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── ic_explore.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── ic_search.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── ic_library.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   └── ic_profile.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── mipmap/
│       │   │   ├── values/
│       │   │   │   ├── strings.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── colors.xml                         // Sadece sistem penceresi için 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   ├── themes.xml                         // Koyu parent (flaş önleme) 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   │   └── dimens.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── values-tr/
│       │   │   │   └── strings.xml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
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
│       │       │       └── MockCatalog.kt                 // TEK örnek katalog 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │       └── res/
│       │
│       ├── docs/
│       │   ├── architecture/
│       │   │   ├── ARCHITECTURE.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── DATA_FLOW.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── NAVIGATION.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── DATABASE_SCHEMA.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   └── ERROR_HANDLING.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │
│       │   ├── development/
│       │   │   ├── BUILD_GUIDE.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   ├── TESTING_GUIDE.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │   └── RELEASE_GUIDE.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │
│       │   ├── security/
│       │   │   └── SECURITY_POLICY.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │   │
│       │   └── roadmap/
│       │       └── ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       │
│       ├── gradle/
│       ├── build.gradle.kts 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       ├── settings.gradle.kts 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       ├── gradle.properties
│       ├── gradle/libs.versions.toml 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
│       ├── .gitignore
│       └── README.md 〔DURUM: HEDEF — REPO YOLU DOĞRULANMADI〕
```

## Dosya bazlı ilerleme kuralı

1. Her dosyanın durumu kendi satırında güncellenir; toplu feature/faz durumu kullanılmaz.
2. `DOSYA MEVCUT` için tam yol `Android_final` Git ağacında doğrulanmalıdır.
3. `KOD TAMAM — TEST BEKLİYOR` ve `TAMAMLANDI` durumları için dosya içeriği ve ilgili kanıt incelenmelidir.
4. Taşınan dosyada eski yol `KALDIRILDI / YERİ DEĞİŞTİ` olarak bırakılır; yeni yol ayrı satırda izlenir.
5. Her güncellemede dalın HEAD commit'i ve doğrulama tarihi belgeye işlenir.
6. Bu belge yalnızca dosya bazlı uygulama ağacıdır. Aşama/roadmap ilerlemesi ayrı tracker'da tutulur.
