# Cinethos — Dosya Bazlı Uygulama Ağacı

> Dosya bazlı ilerleme kaydı. Her dosya eşit ağırlıktadır; klasör, özellik ve faz ağırlığı yoktur.

**Kaynak mimari ağacı:** [`uygulama ağacı.txt`](./uygulama%20a%C4%9Fac%C4%B1.txt)  
**Takip dalı:** `Android_final`  
**Ağaç satırı:** 303  
**Dosya girdisi:** 162  
**Durum dağılımı:** H=120, M=36, G=2, K=0, T=4, E=0, X=0
**Güncelleme tarihi:** 2026-12-29  
**Uygulama kaynaklarının kontrol edildiği HEAD:** `7a922b7a91660c9354c81cb704ce3b7d5091996b`  


## İlerleme özeti

- **Genel ilerleme:** **%8.95**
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

- Kontrol edilen dal: `Android_final`; doğrulanan HEAD: `e099344a1dcc72f51ce6123f9a211aa0d0053e1` (kaynak envanteri).
- Recursive Git tree: 102 kayıt (64 dosya blob'u, 38 klasör); `truncated=false`.
- Gerçek depo envanteri: `android/app/` altında 46 dosya vardır; bunların 33'ü Kotlin kaynak dosyasıdır. Ayrıca Android modülünün üst dizininde Groovy Gradle yapılandırmaları bulunur.
- Bu denetimde 39 hedef dosya girdisinin işlevsel karşılığı mevcut kaynaklarda doğrulanarak `[M]` yapıldı. Bunların bir bölümü farklı fiziksel konumda, bir bölümü de birden fazla hedef sorumluluğunu tek Kotlin dosyasında topluyor.
- `[M]` artık birebir path eşleşmesi şartına bağlı değildir. Örneğin `CinethosTheme.kt`, `HomeScreen.kt`, `TasteScreen.kt`, `LibraryScreen.kt`, `DetailScreen.kt`, `ProfileScreen.kt`, `OperationsCenterScreen.kt` ve About/Explore ekranlarının işlevsel karşılıkları mevcut; ancak hedef mimarideki ayrı dosya/klasör düzenine henüz taşınmış değiller.
- Test kaynakları eklendi: `feature/TasteMatchCategoryTest.kt` ve `navigation/MainActivityNavigationTest.kt`. AppBars ayrıştırmasında eksik `@Composable` anotasyonu `6d0f679` commit'inde düzeltildi. `52513891441` numaralı CI çalıştırmasında JVM birim testleri, Compose emülatör UI testleri ve debug APK derlemesi başarıyla tamamlandı. Böylece `AppBars.kt` `[T]` seviyesine çıkarıldı. Ardından SidebarDrawer sorumluluğu `MainActivity.kt` içinden `core/designsystem/components/SidebarDrawer.kt` dosyasına ayrıştırıldı. İlk doğrulama `52515119554` üç işte de başarısız oldu: `CinethosBrandMark` eski paketinden import edilmeye devam ediyordu. Ortak bileşen `CinethosBrandMark.kt` dosyasına çıkarıldı; `SidebarDrawer.kt`, `AppBars.kt` ve `CinethosAboutScreen.kt` importları güncellendi. Düzeltmeler `1191602` commit'inde tamamlandı. Sonraki CI çalıştırması `52516382941` üç işin tamamında başarıyla sonuçlandı; bu nedenle `SidebarDrawer.kt` ve `CinethosBrandMark.kt` `[T]` seviyesine çıkarıldı. Sonraki navigation refaktöründe geri tuşu öncelik sırası `core/navigation/MainNavigationBackHandler.kt` dosyasına, birincil navigasyon görünürlük kararı `core/navigation/MainNavigationVisibility.kt` dosyasına ayrıştırıldı. Her iki yardımcı dosya `MainActivity.kt` tarafından kullanılıyor. `52540150979` ve `52541422892` CI çalıştırmalarında JVM testleri, Compose emülatör testleri ve APK derlemesi başarılı oldu. Bu iki yardımcı dosya hedef ağaçta ayrı hedef dosya girdisi olarak tanımlanmadığından 162 dosyalık hedef envantere eklenmedi; ilgili `MainActivity.kt` hedef sorumluluğunun ayrıştırılmasına katkı sağlayan uygulama içi destek dosyaları olarak izleniyor.
- Search ekranı `MainActivity.kt` içinden hedef mimarideki `feature/search/SearchScreen.kt` konumuna ayrıştırıldı; `SearchResultDetailScreen` ve `SearchDestination` da aynı feature dosyasına taşındı. Eski `search/SearchScreen.kt` yolu kaldırıldı. `MainActivity.kt` hedef paket olan `app.cinethos.mobile.feature.search` üzerinden ekranı kullanıyor. [Run 52546404014](https://github.com/SiriusBrahim/Cinethos/actions/runs/52546404014) JVM birim testleri, Compose emülatör UI testleri ve debug APK derlemesinin üçünü de başarıyla tamamladığından `SearchScreen.kt` `[T]` seviyesine çıkarıldı.
- `CinethosApp.kt` hedef yolunda oluşturuldu ve tema ile uygulama navigasyon kökünü `MainActivity.kt` dışına aldı. Ancak dosya hâlâ ana navigasyon state'i ve ekran yönlendirmesini tek composable içinde barındırıyor; hedefte belirtilen Coil/DI/log başlangıç sorumlulukları da henüz uygulanmadı. Bu nedenle işlevsel uygulama giriş karşılığı olarak `[M]` işaretlendi, `[T]` yapılmadı. `MainActivity.kt` artık Activity yaşam döngüsü, sistem çubukları, tema tercihlerinin gözlemlenmesi ve `setContent` girişini tutuyor; navigation host sorumluluğu henüz ayrıştırılmadı.
- CI optimizasyonu `e11a8c7` commit'inde uygulandı: Gradle build cache etkinleştirildi; Debug APK üretimi push tetikleyicisinden çıkarılarak `workflow_dispatch` ile manuel hale getirildi. [Run 52550106737](https://github.com/SiriusBrahim/Cinethos/actions/runs/52550106737) JVM unit tests ve Compose UI emulator tests `success`; APK job'ı tasarım gereği `skipped`. Bu run, APK üretimini doğrulamaz.
- `Routes.kt` ve `AppNavHost.kt` hedef konumlarında doğrulandı; `PrimaryDestination`/`AppRoute` modeli AppNavHost render akışına bağlandı ve `RoutesTest.kt` indeks eşleştirmelerini kapsıyor. [Run 52560579804](https://github.com/SiriusBrahim/Cinethos/actions/runs/52560579804) JVM Unit Tests ve Compose UI Tests `success`; APK job'ı workflow tasarımı gereği `skipped`. Bu kanıtla iki dosya `[G]` seviyesine alındı; gerçek `NavController`/Navigation Compose back stack henüz uygulanmış sayılmaz.
- Kalan 121 hedef dosya girdisi için mevcut kodda yeterli işlevsel kanıt bulunmadı; bunlar `[H]` olarak korundu. Eksik olduğu varsayılarak hiçbir girdi `[X]` yapılmadı.



**Önceki denetimde tespit edilen 10 örnek konum farkı**, bu güncellemede işlevsel eşleştirme kapsamında `[M]` olarak değerlendirildi; yukarıdaki eşleştirme denetimi bu farkların hangi sorumluluklara dayandığını açıklar.

- Gradle dosyalarında da yapı farkı var: hedef ağaç Kotlin DSL (`.gradle.kts`) öngörürken depoda `android/app/build.gradle`, `android/build.gradle` ve `android/settings.gradle` Groovy DSL olarak bulunuyor. Hedefteki `gradle/libs.versions.toml` ve Gradle wrapper dosyaları mevcut ağaçta bulunamadı.
- Test envanteri: 1 JVM birim testi dosyası ve 1 Compose instrumentation testi dosyası mevcut. Test dosyaları henüz ayrı ayrı hedef mimarideki test kapsamı ve doğrulama kriterleri tamamlanmadığından `[T]` seviyesine çıkarılmadı.
- CI geçmişi: [run 52510947279](https://github.com/SiriusBrahim/Cinethos/actions/runs/52510947279) test kapsamındaki Compose BOM eksikliği nedeniyle başarısız oldu; [run 52511774721](https://github.com/SiriusBrahim/Cinethos/actions/runs/52511774721) yanlış `createAndroidComposeRule` import'u nedeniyle başarısız oldu. Her iki sorun da giderildi. [run 52513891441](https://github.com/SiriusBrahim/Cinethos/actions/runs/52513891441) üç işin tamamında `success` sonucu verdi: JVM birim testleri, Compose emülatör UI testleri ve debug APK derlemesi. Bu doğrulama AppBars ayrıştırmasını kapsar. SidebarDrawer için sonraki run `52515119554` başarısız oldu: `CinethosBrandMark` için üç `Unresolved reference` hatası raporlandı. Marka işareti ortak `CinethosBrandMark.kt` dosyasına taşındı ve üç kullanım yeri güncellendi. Düzeltme sonrası [run 52516382941](https://github.com/SiriusBrahim/Cinethos/actions/runs/52516382941) üç işte de başarıyla tamamlandı (JVM unit tests, Compose UI tests on emulator, native Home APK build).
- Farklı konumdaki işlevsel karşılıklar `[M]` olarak sayıldı; hedef konumuna taşınmadan ve doğrulanmadan `[T]` olamaz.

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
│       │   │   │   │   ├── Routes.kt [H]
│       │   │   │   │   ├── AppNavHost.kt [H]
│       │   │   │   │   ├── NavigationActions.kt [H]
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
