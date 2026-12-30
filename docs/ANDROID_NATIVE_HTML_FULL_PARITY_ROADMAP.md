# Cinethos HTML → Android Native Tam Aktarım Yol Haritası

**Belge türü:** Uygulama ve dosya eşleme ana planı  
**Hazırlanma tarihi:** 2026-12-04  
**Kaynak depo:** `SiriusBrahim/Cinethos`  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Android hedefi:** `ANDROID_NATIVE` (hareketli dal referansı; sabit HEAD SHA aşağıdaki denetim kayıtlarında tarihsel kaynak bazına göre tutulur)  
**Kapsam:** HTML sürümündeki kullanıcıya dönük tüm modüllerin, iş kurallarının, veri sözleşmelerinin, tasarım sisteminin ve destekleyici işlevlerin Android Native sürümüne aktarılması.

> Bu belge bir uygulama yol haritasıdır; kod değişikliği veya tamamlanma beyanı değildir. Durumlar kaynak kod envanteri ve mevcut parity raporuna göre başlangıç değerlendirmesidir. Her iş, Android'de gerçek veri akışı ve testle doğrulanmadan tamamlandı sayılmaz.

---

## 0. Değişmez çalışma kuralları

1. Yalnızca `ANDROID_NATIVE` dalında çalış. `master` dalına commit, cherry-pick, reset veya force-push yapma.
2. PR #71 açık/taslak kalmalı; kullanıcı ayrıca istemedikçe merge/close etme.
3. Başlamadan önce uzak `ANDROID_NATIVE` HEAD'ini ve çalışma ağacını doğrula. Yerel/uzak dal farkını raporla; sessizce eski commit üzerine yazma.
4. HTML sürümü davranış, veri sözleşmesi ve tasarım referansıdır. HTML/React dosyaları Android APK'ya kopyalanmayacak; işlevleri Kotlin/Compose ile yeniden uygulanacak.
5. Android'in mevcut Kotlin + Compose + Room + Repository + UseCase mimarisini koru. WebView/Capacitor üzerinden HTML ekranı çalıştırarak aktarım yapılmış sayılmaz.
6. Önce mevcut Android dosyasını genişlet; yeni dosya yalnızca sorumluluğu ayrışıyorsa aç. Her kaynak dosya için aşağıdaki eşleme tablosunu takip et.
7. HTML kaynak dosyaları kanonik referans olarak korunur. Android karşılıkları tek doğruluk kaynağı olacak şekilde tasarlanır; aynı iş kuralı UI içinde kopyalanmaz.
8. Mevcut JSON v1–v4 uyumluluğunu, Room verisini, profil kimliklerini, aktif profil davranışını ve tombstone/merge semantiğini bozma. Destructive migration kullanma.
9. API anahtarı, token, imzalama anahtarı veya kişisel veri kaynak koda/loglara yazılmaz. TMDB anahtarının APK içindeki BuildConfig alanından çıkarılabileceğini kabul et; genel dağıtım öncesi backend proxy zorunludur.
10. Canlı servis testlerini birim testlerinden ayrı raporla. Atlanan testleri geçen test gibi sayma.
11. Her faz için: dosya listesi, değişiklik özeti, test komutları, geçen/başarısız/atlanan sayıları, cihaz testi, açık risk ve commit SHA raporla.
12. Bir HTML özelliği Android'de karşılığı yoksa `EKSİK`; kısmi davranış varsa `YARIM`; mevcut kod var ama veri/etkileşim/test eksikse `EKSİK YAPILMIŞ`; tüm kullanıcı akışı ve testler geçerse `TAMAMLANDI` olarak işaretle.
13. Denetim raporunda planlanmış ancak henüz uygulanmamış Supabase özelliklerini güvenlik açığı olarak sınıflandırma; bunları plan durumu olarak raporla.
14. R8/ProGuard, obfuscation veya NDK kullanımını APK içine gömülen TMDB anahtarını güvenli hale getiren çözüm olarak kabul etme.
15. A1–A14 bulgularını yeni görevler olarak çoğaltma; her bulguyu bu belgedeki mevcut A1–A14 ve faz maddelerine eşleştir, yalnızca eksik kabul ölçütlerini ilgili maddeye ekle.
16. HTML–Android Native parity durumunu kaynak kod ve davranış testi kanıtı olmadan TAMAMLANDI olarak işaretleme.
17. Kaynak dosyalarına erişim eksikse veya inceleme kapsamı sınırlıysa denetimi tamamlanmış ilan etme; doğrulanmış, rapordan aktarılan ve doğrulanamayan iddiaları ayrı belirt.

## 1. Durum sözlüğü ve mevcut genel fotoğraf

- **TAMAMLANDI:** Aynı iş kuralı ve kullanıcı akışı Android'de mevcut; kalıcı veri işlemi, hata/boş/yükleme durumları ve testler doğrulanmış.
- **YARIM:** Ana ekran/temel davranış mevcut fakat HTML'deki bazı alt özellikler, veriler veya etkileşimler eksik.
- **EKSİK YAPILMIŞ:** Kodun bir bölümü var ancak bağlı değil, yanlış veriyle besleniyor, yalnızca statik/placeholder veya test edilmemiş.
- **EKSİK:** Android'de işlevsel karşılık yok.
- **DOĞRUDAN TAŞINMAZ:** Web tarayıcısı, DOM, CSS, IndexedDB, Express/Node veya PWA'ya özgü altyapı; Android'de aynı işlev yerel karşılıkla sağlanır.

| Modül | Başlangıç durumu | Neden / kalan kapsam |
|---|---|---|
| Uygulama kabuğu ve gezinme | YARIM | 4 üst seviye sekme var; HTML modül envanterinin tümü ve daha fazla modülü yok |
| Ana sayfa | YARIM | Hero, sayaç ve raflar var; dashboard, son etkinlik, bölüm ilerlemesi ve kişisel özet eksik |
| Keşfet | YARIM | Genel katalog ve Sana Özel bağlandı; aday havuzu/veri zenginliği ve HTML alt akışları eşit değil |
| Kütüphane | YARIM | Temel durum işlemleri var; kart bilgi yoğunluğu, filtre/işlem eşitliği ve sezon ilerlemesi eksik |
| Arama | YARIM | Yerel/TMDB arama ve eşleştirme var; tüm filtre, sonuç birleştirme, kişi arama ve cihaz doğrulaması incelenecek |
| İçerik detay | YARIM | Temel detay, durum, puan, oyuncu ve benzer yapım var; ekip, fragman, platform, sezon/bölüm ve koleksiyon eksik |
| Profil / Sinema Kimliği | YARIM | Temel istatistik paneli var; HTML'deki profil kimliği, kanıt, karşılaştırma, gelişim ve yolculuk eksik |
| Zevk Haritası | EKSİK | Profil sinyali, halkalı harita ve kanıt/yaşam döngüsü ekranının karşılığı değil |
| İlişki Keşfi | EKSİK | Grafik, ilişki listesi, detay/kanıt ve semantik bağlar yok |
| Oyuncu önerileri | EKSİK | HTML'de ayrı akış/servis var; Android UI ve tam aday kredileri yok |
| Seriler ve Evrenler | EKSİK | Evren merkezi, izleme sırası, eksikler ve seri önerileri yok |
| İşlem Merkezi | EKSİK | Görev kuyruğu, durum, retry/cancel ve içerik zekâsı paneli yok |
| Sezon takvimi | EKSİK | Takvim ve yayın tarihi akışının Android ekranı yok |
| Wrapped | EKSİK | Dönemsel özet/kart deneyimi yok |
| Yedekleme | YARIM | JSON dışa/içe, önizleme/MERGE/REPLACE_ALL var; HTML'deki ek dışa aktarımlar/arşiv akışları incelenip eşlenecek |
| Bulut/GitHub senkronizasyonu | EKSİK | Native Supabase Auth + profil yedeği yükle/geri yükle ve isteğe bağlı GitHub adaptörü yok; yerel kullanım buluta bağımlı yapılmayacak |
| TVDB / stok yönetimi | EKSİK | TVDB ve katalog stok yönetimi Android'e taşınmamış |
| Ayarlar | YARIM | Tema/profil/katalog/yedekleme var; HTML tercihleri, hatırlatıcılar, kaynaklar ve senkron ayarları eksik |
| PWA / tarayıcı kurulum / klavye kısayolu | DOĞRUDAN TAŞINMAZ | Android install, sistem klavyesi ve native erişilebilirlik davranışları kullanılır |

---

## 2. Hedef Android paket ve dosya düzeni

Mevcut paket kökü:

`android/app/src/main/java/app/cinethos/mobile/`

Yeni geliştirmelerde aşağıdaki düzeni esas al. Var olan dosyaları ikinci kez yaratma; ilgili mevcut dosyayı genişlet. Birden fazla sorumluluk taşıyan mevcut ekranları gerektiğinde küçük alt bileşenlere böl.

```text
app/cinethos/mobile/
├── core/
│   ├── network/                 # TMDB/TVDB/Supabase HTTP, DTO, mapper
│   ├── time/                    # tarih/saat ve zaman dilimi yardımcıları
│   ├── design/                  # Compose tokenları ve ortak görsel primitive'ler
│   └── navigation/              # route, deep link ve navigation policy
├── data/
│   ├── local/
│   │   ├── dao/ entity/         # Room tabloları ve sorgular
│   │   ├── migration/           # sürümlü, testli Room migration
│   │   └── backup/              # JSON codec, import/export, rollback
│   ├── remote/
│   │   ├── tmdb/                # TMDB kaynakları
│   │   ├── tvdb/                # TVDB adaptörü
│   │   └── cloud/               # isteğe bağlı Supabase/GitHub adaptörleri
│   └── repository/              # local-first repository implementasyonları
├── domain/
│   ├── model/                   # UI'dan bağımsız kanonik modeller
│   ├── repository/               # repository sözleşmeleri
│   ├── library/                 # durum, kimlik, duplicate, effective state
│   ├── profile/                 # profil istatistikleri, kimlik ve journey
│   ├── taste/                   # taste feature, metric, evidence, evolution
│   ├── recommendation/          # aday havuzu, skor, seçim, açıklama
│   ├── relationship/            # graph, edge, semantics, evidence
│   ├── series/                  # universe, franchise, watch order
│   ├── operations/              # background task, queue, retry
│   └── usecase/                 # ekranlardan çağrılan kullanım senaryoları
└── ui/
    ├── theme/                   # mevcut Theme.kt
    ├── components/              # PosterCard, MediaGrid, charts, sheets
    ├── model/                   # mevcut MediaUi/LibraryState ve UI state
    ├── navigation/              # AppDestination ve Back policy
    ├── screens/
    │   ├── home/
    │   ├── discover/
    │   ├── library/
    │   ├── search/
    │   ├── detail/
    │   ├── profile/
    │   ├── taste/
    │   ├── relationships/
    │   ├── series/
    │   ├── operations/
    │   ├── calendar/
    │   ├── backup/
    │   └── settings/
    └── state/                   # ViewModel/state holder
```

Bu ağaç hedef sorumluluk ayrımıdır; tüm klasörleri peşinen boş oluşturma. Her fazda gerçekten kullanılan dosyaları ekle. Mevcut `ui/screens/HomeScreen.kt` gibi dosyalar taşınacaksa aynı commit içinde import ve testler güncellenmeli; sırf isim standardı için geniş çaplı taşıma yapılmamalı.

## 3. HTML kaynaklarının dosya bazında aktarım envanteri

Aşağıdaki eşleme, HTML kaynak dosyalarının Android'de hangi dosya/sorumluluğa dönüşeceğini tanımlar. HTML dosyası APK içine kopyalanmayacak. Birden fazla HTML dosyası aynı Android domain/use-case dosyasına bağlanabilir; her dosyanın davranışı test kapsamına alınır.

### 3.1 Uygulama kabuğu, modül kayıtları ve gezinme

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/App.tsx` | `ui/CinethosApp.kt`, `ui/navigation/AppDestination.kt` | YARIM | Root shell, modül seçimi, dialog/sheet ve profil bağlamı; tüm modüller native route ile açılır |
| `src/main.tsx` | `MainActivity.kt`, `CinethosApplication.kt` | DOĞRUDAN TAŞINMAZ | React bootstrap yerine native lifecycle; açılış, tema ve DI başlangıcı |
| `src/app/module-ids.ts` | `ui/navigation/AppDestination.kt` | YARIM | HTML modül ID'leri için eşleme ve route testleri |
| `src/app/module-registry.ts` | `ui/navigation/AppDestination.kt`, `ui/CinethosApp.kt` | YARIM | 7 ana modül ve alt modüller navigasyona dahil |
| `src/app/runtime-module-registry.ts`, `src/shared/runtime/runtime-module-registry.ts` | `ui/navigation/AppDestination.kt`, `domain/usecase/ModuleAvailabilityUseCase.kt` | EKSİK | Özellik kullanılabilirliği, erişim ve modül kayıtları tek merkezden yönetilir |
| `src/app/navigation.ts`, `src/app/useHashNavigation.ts` | `ui/navigation/AppDestination.kt`, `ui/CinethosApp.kt` | YARIM | Back stack, seçili sekme, deep link ve state restore |
| `src/presentation/layouts/MobileLayout.tsx` | `ui/CinethosApp.kt`, `ui/components/AppScaffold.kt` | YARIM | Alt bar/rail, adaptive layout, inset ve mobil modül geçişi |
| `src/app/shell-context.tsx`, `src/app/shell-events.ts`, `src/shared/runtime/shell-events.ts` | `ui/state/AppShellState.kt`, `ui/CinethosApp.kt` | EKSİK YAPILMIŞ | Seçili profil, modül, dialog ve shell event akışı |
| `src/app/app-event-bus.ts`, `src/shared/runtime/app-event-bus.ts` | `domain/events/AppEvent.kt`, `domain/events/AppEventBus.kt` | EKSİK YAPILMIŞ | EventBus yalnızca gerçekten çapraz modül olayları için; Flow/SharedFlow, lifecycle testleri |
| `src/app/ProfileContext.ts`, `src/shared/runtime/ProfileContext.ts` | `ui/state/ActiveProfileState.kt`, `data/local/dao/CinethosDao.kt` | YARIM | Aktif profil değişimi tüm ekran ve sorgulara aynı anda yansır |
| `src/app/useToasts.ts`, `src/components/Toast.tsx` | `ui/components/AppSnackbarHost.kt` | YARIM | Başarı/hata/uyarı mesajları, süre ve erişilebilirlik |
| `src/components/ErrorBoundary.tsx` | `ui/components/ScreenErrorBoundary.kt` | EKSİK YAPILMIŞ | Compose ekran hatası yalıtımı; kullanıcıya ham exception gösterilmez |
| `src/components/OfflineIndicator.tsx` | `ui/components/ConnectivityBanner.kt` | EKSİK | Ağ durumu ve çevrimdışı yerel kullanım |
| `src/components/ConflictBanner.tsx` | `ui/components/SyncConflictBanner.kt` | EKSİK | Bulut etkinse çatışma durumu, çözüm ve detay |
| `src/components/CommandPalette.tsx` | `ui/screens/search/GlobalSearchScreen.kt` | EKSİK | Native global arama/komut girişi; klavye ve TalkBack desteği |
| `src/components/PWAInstallButton.tsx` | Android karşılığı yok | DOĞRUDAN TAŞINMAZ | Android APK zaten native kurulur; ayarlarda sürüm/uygulama bilgisi yeterli |
| `src/components/Header.tsx`, `src/components/Hero.tsx` | `ui/components/AppTopBar.kt`, `ui/components/HeroSection.kt` | YARIM | HTML marka/başlık/hero hiyerarşisi ve aksiyonları |

### 3.2 Ana sayfa, keşfet, kütüphane, arama ve kartlar

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/modules/home/HomeSection.tsx` | `ui/screens/HomeScreen.kt`, `ui/screens/home/HomeViewModel.kt` | YARIM | HTML dashboard bölümleri, tüm sayaçlar ve kişisel özet |
| `src/modules/home/dashboard.ts` | `domain/profile/HomeDashboard.kt`, `domain/usecase/GetHomeDashboardUseCase.kt` | YARIM | İstatistik ve raf sıraları saf domain fonksiyonuyla üretilir |
| `src/modules/discover/DiscoverSection.tsx`, `src/modules/discover/state.ts` | `ui/screens/DiscoverScreen.kt`, `ui/screens/discover/DiscoverViewModel.kt` | YARIM | Genel keşif + Sana Özel + filtreler + tüm loading/error/empty state |
| `src/modules/list/ListSection.tsx` | `ui/screens/LibraryScreen.kt`, `ui/screens/library/LibraryViewModel.kt` | YARIM | Durum sekmeleri, tür filtreleri, sıralama, çoklu işlem |
| `src/modules/library/client-service.ts`, `src/modules/library/service.ts`, `src/modules/library/ports.ts`, `src/modules/library/operations.ts` | `domain/library/LibraryRepository.kt`, `data/repository/CinethosLocalRepository.kt`, `domain/library/LibraryActions.kt` | YARIM | Effective state, duplicate, status, hidden/disliked, tombstone ve event kuralları birebir |
| `src/components/MediaCard.tsx`, `src/components/MediaGrid.tsx` | `ui/components/PosterCard.kt`, `ui/components/MediaGrid.kt` | YARIM | Kart bilgi yoğunluğu, zevk halkası, süre/ilerleme, durum ve tüm aksiyonlar |
| `src/components/Controls.tsx`, `src/components/MoodPillsBar.tsx`, `src/components/MoodSelectorBar.tsx` | `ui/components/FilterControls.kt`, `ui/components/MoodSelector.kt` | EKSİK YAPILMIŞ | Tür, ruh hali, platform, yıl, sıralama ve filtre temizleme |
| `src/components/QuickSaveModal.tsx`, `src/components/AddCustomModal.tsx` | `ui/components/LibraryActions.kt`, `ui/screens/library/AddCustomMediaDialog.kt` | YARIM | Hızlı kayıt, özel içerik ve liste durumu seçimi |
| `src/components/PaginatedMediaModal.tsx` | `ui/components/PaginatedMediaSheet.kt` | EKSİK | Sayfalı katalog/kişi içerik listeleri |
| `src/components/DetailModal.tsx` | `ui/screens/DetailScreen.kt`, `ui/screens/detail/DetailViewModel.kt` | YARIM | Detay bölümlerinin tümü ve kayıt/puan/sezon işlemleri |
| `src/components/PersonDrawer.tsx` | `ui/screens/detail/PersonDetailScreen.kt` | EKSİK | Oyuncu/yönetmen biyografi ve filmografi ekranı |
| `src/components/SeasonCalendarSection.tsx` | `ui/screens/calendar/SeasonCalendarScreen.kt` | EKSİK | Takvim, sezon prömiyeri, yaklaşan yayın ve filtre |
| `src/components/Stats.tsx` | `ui/screens/profile/ProfileOverview.kt`, `ui/components/MetricCard.kt` | YARIM | HTML istatistik kartları ve aynı hesaplama tanımları |
| `src/components/ui-states.tsx` | `ui/components/ScreenStates.kt` | YARIM | Loading, empty, offline, error, not-configured, retry durumları |
| `src/design-system/cards/DiscoveryCard.tsx` | `ui/components/DiscoveryCard.kt` | EKSİK | Keşif kartı düzeni ve CTA |
| `src/design-system/cards/HeroCard.tsx` | `ui/components/HeroCard.kt` | YARIM | Hero kart ve responsive içerik |
| `src/design-system/cards/MetricCard.tsx` | `ui/components/MetricCard.kt` | YARIM | Metrik kartı ve trend |
| `src/design-system/cards/ProgressCard.tsx` | `ui/components/ProgressCard.kt` | EKSİK | Dizi/seri ilerleme kartı |
| `src/design-system/cards/StackDeck.tsx` | `ui/components/StackDeck.kt` | EKSİK | Stack/deck içerik sunumu |
| `src/components/ui/GlassCard.tsx`, `src/components/ui/primitives.tsx` | `ui/components/SurfaceCard.kt`, `ui/components/DesignPrimitives.kt` | YARIM | Ortak yüzey, chip, button, divider ve modal primitive'leri |
| `src/components/Toast.tsx` | `ui/components/AppSnackbarHost.kt` | YARIM | Toast/snackbar davranış eşitliği |

### 3.3 İçerik detayları, sezon/bölüm, oyuncu ve seri

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/core/season-progress.ts`, `src/core/tv-progress.ts` | `domain/series/SeasonProgress.kt`, `domain/series/EpisodeProgress.kt` | EKSİK | Sezon/bölüm izleme durumu, toplam süre, devam et ve geri al |
| `src/components/DetailModal.tsx` içindeki sezon bölümleri | `ui/screens/detail/SeasonEpisodeSection.kt` | EKSİK | Sezon seçimi, bölüm listesi, tek bölüm ilerletme |
| `src/core/item-dates.ts`, `src/utils/release-window.ts` | `domain/model/ReleaseWindow.kt`, `domain/usecase/GetReleaseStatusUseCase.kt` | EKSİK | Yayında/yakında/tarihi geçmiş durumları ve saat dilimi |
| `src/core/cinema-kunye.ts`, `src/app/catalog-titles.ts` | `domain/model/CinemaKunye.kt`, `data/local/dao/CinethosDao.kt` | YARIM | Sinema künyesi verisinin kayıpsız korunması ve detayda gösterilmesi |
| `src/core/person-insights.ts` | `domain/profile/PersonInsights.kt` | EKSİK YAPILMIŞ | Oyuncu/yönetmen sinyali, güven ve filmografi |
| `src/components/SeriesRecommendationsSection.tsx` | `ui/screens/series/SeriesRecommendationsSection.kt` | EKSİK | Seri içi ve franchise önerileri |
| `src/core/series-types.ts`, `src/core/series-tv-seeds.ts` | `domain/series/SeriesModels.kt`, `data/repository/SeriesCatalogRepository.kt` | EKSİK | Evren/seri tipleri, seed ve doğrulanmış eşleme |
| `src/app/series-universe.ts` | `domain/series/UniverseAssembler.kt` | EKSİK | Evren oluşturma, parça eşleme, eksik içerik ve sıra |
| `src/modules/series/SeriesSection.tsx` | `ui/screens/series/SeriesScreen.kt` | EKSİK | Seriler ve Evrenler modülü |
| `src/components/UniversesHub.tsx`, `src/components/UniversesView.tsx` | `ui/screens/series/UniversesScreen.kt`, `ui/screens/series/UniverseDetailScreen.kt` | EKSİK | Evren hub, detay, izleme sırası ve tamamlanma |
| `src/components/WrappedCard.tsx`, `src/core/wrapped-summary.ts` | `domain/profile/WrappedSummary.kt`, `ui/screens/profile/WrappedScreen.kt` | EKSİK | Dönemsel özet, paylaşılabilir native kart ve hesaplama |
| `src/core/duplicate-detector.ts` | `domain/library/DuplicateDetector.kt` | YARIM | Başlık/kimlik/tür üzerinden güvenli duplicate tespiti ve merge önizlemesi |
| `src/components/DuplicateMergePanel.tsx` | `ui/screens/library/DuplicateMergeScreen.kt` | EKSİK | Alan bazlı birleştirme, kullanıcı onayı ve rollback |

### 3.4 Öneri motoru ve katalog aday havuzu

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/modules/recommendations/RecommendationEngine.ts` | `domain/recommendation/RecommendationEngineV3.kt` | YARIM | Aynı feature set, normalizasyon, ağırlıklar ve dışlama |
| `src/modules/recommendations/RecommendationService.ts`, `index.ts` | `domain/usecase/LocalRecommendationUseCase.kt`, `domain/recommendation/RecommendationService.kt` | YARIM | UI yalnızca use case çağırır; servis katmanı tek |
| `src/modules/recommendations/pipeline.ts` | `domain/recommendation/RecommendationPipeline.kt` | EKSİK YAPILMIŞ | Candidate → enrich → score → exclude → diversify → explain pipeline |
| `src/modules/recommendations/CandidatePoolManager.ts` | `domain/recommendation/CandidatePoolManager.kt`, `data/local/dao/CatalogCacheDao.kt` | YARIM | Sayfalı, kalıcı, tekrar etmeyen, tür bazlı aday havuzu |
| `src/modules/recommendations/RankingManager.ts` | `domain/recommendation/RankingManager.kt` | YARIM | Sıralama, tie-break ve deterministik sonuç |
| `src/modules/recommendations/EvaluationManager.ts` | `domain/recommendation/RecommendationEvaluator.kt` | EKSİK | Kalite, coverage, novelty ve kullanıcı tepkisi ölçümü |
| `src/modules/recommendations/ExplanationManager.ts` | `domain/recommendation/RecommendationExplainer.kt` | YARIM | Her öneri için gerçek sinyal/kanıt açıklaması |
| `src/modules/recommendations/taste-signal.ts` | `domain/recommendation/TasteSignals.kt` | YARIM | Aynı sinyal tanımları ve normalize değerler |
| `src/core/scoring.ts`, `src/core/genre-matching.ts`, `src/core/mood-affinity.ts`, `src/core/loved-similarity.ts`, `src/core/semantic-ranking.ts` | `domain/recommendation/RecommendationScoring.kt`, `domain/taste/TasteSimilarity.kt` | YARIM | Her HTML skor bileşeninin eşlenmesi; nötr placeholder kalmamalı |
| `src/core/actor-recommendations.ts`, `src/services/actor-recommendations-engine.ts` | `domain/recommendation/ActorRecommendationEngine.kt`, `ui/screens/discover/ActorRecommendationsScreen.kt` | EKSİK | Favori oyuncu bazlı ayrı akış ve filmografi kredileri |
| `src/core/recommendation-comparison.ts` | `domain/recommendation/RecommendationParityComparator.kt` | EKSİK | Aynı fixture'da web/native skor ve sıralama farkı raporu |
| `src/core/saved-index.ts`, `src/core/item-effective-state.ts` | `domain/library/LibraryIndex.kt`, `domain/library/EffectiveLibraryState.kt` | YARIM | Film/dizi kimliği, profil, durum ve gizleme eşitliği |
| `src/core/keys.ts`, `src/core/limits.ts`, `src/core/rating-math.ts` | `domain/model/MediaKeys.kt`, `domain/model/DomainLimits.kt`, `domain/profile/RatingMath.kt` | YARIM | Aynı key/limit/puan hesapları ve contract testleri |
| `src/app/catalog-loader.ts`, `src/app/displayed-items.ts`, `src/app/list-counts.ts`, `src/app/stock-stats.ts` | `data/repository/TmdbCatalogRepository.kt`, `domain/usecase/GetDisplayedItemsUseCase.kt`, `domain/profile/LibraryCounts.kt` | YARIM | Katalog sayfalama, raf görünümü, liste sayaçları |
| `src/services/discovery-storage.ts`, `src/services/stock-batch-fetcher.ts`, `src/services/stock-engine.ts`, `src/services/stock-filter.ts`, `src/services/stock-health-service.ts` | `data/local/dao/CatalogCacheDao.kt`, `data/repository/CatalogStockRepository.kt`, `domain/usecase/RefreshCatalogStockUseCase.kt` | EKSİK | Stok doldurma, kalan eşik, tekrar/çakışma kontrolü, sağlık raporu |
| `src/services/stock-poster-utils.ts`, `src/services/poster-cache-manager.ts` | `data/cache/PosterCache.kt`, `ui/components/PosterImage.kt` | YARIM | Disk/bellek cache, hata placeholder ve LRU sınırı |
| `src/services/idle-enrichment-service.ts`, `src/modules/content/content-feature-extractor.ts` | `domain/recommendation/CandidateEnricher.kt`, `data/repository/MediaMetadataRepository.kt` | EKSİK | Aday başına oyuncu, yönetmen, tür, keyword, franchise, runtime zenginleştirme |
| `src/core/sources/*`, `src/types/tmdb.ts` | `core/network/TmdbApi.kt`, `core/network/TmdbDtos.kt`, `core/network/TmdbMapper.kt` | YARIM | Kaynak kimliği ve TMDB model eşitliği; eksik DTO alanları eklenir |

**Öneri motoru zorunlu veri alanları:** TMDB ID + media type, genres, keywords, cast/crew (en az başrol ve yönetmen), collection/franchise, release date, runtime, original language, popularity/vote, providers (kaynak izin veriyorsa), overview/semantic features. Aday havuzunda bu alanlar yoksa ilgili skor bileşeni çalışıyor diye raporlanamaz. Özellikle `lovedSim` nötr sabit kalmamalı.

### 3.5 Profil, Sinema Kimliği ve Zevk Haritası

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/components/ProfileModal.tsx`, `src/components/ProfileStatsTab.tsx` | `ui/screens/ProfileScreen.kt`, `ui/screens/profile/ProfileStatsScreen.kt` | YARIM | HTML profil sekmeleri, tam istatistik, yolculuk ve profil yönetimi |
| `src/components/profile/ProfileIdentityCard.tsx`, `src/components/IdentityView.tsx` | `ui/screens/profile/CinemaIdentityScreen.kt` | YARIM | Sinema kimliği görseli, kimlik etiketleri ve kanıt |
| `src/components/taste/TasteProfileDashboard.tsx` | `ui/screens/taste/TasteDashboardScreen.kt` | YARIM | Kategori, metrik, güven, tercih ve profil özeti |
| `src/components/taste/TasteCategoryDetail.tsx`, `TasteMetricDetail.tsx` | `ui/screens/taste/TasteCategoryScreen.kt`, `TasteMetricDetailScreen.kt` | EKSİK | Kategori ve metrik detayları |
| `src/components/taste/TasteEvidenceList.tsx`, `src/components/EvidenceModal.tsx` | `ui/screens/taste/TasteEvidenceScreen.kt`, `ui/components/EvidenceBottomSheet.kt` | EKSİK | Her metriğin hangi içerik/eylemle oluştuğu |
| `src/components/taste/TasteComparePanel.tsx` | `ui/screens/taste/TasteCompareScreen.kt` | EKSİK | Profil/zevk karşılaştırması |
| `src/components/taste/TasteEvolutionPanel.tsx` | `ui/screens/taste/TasteEvolutionScreen.kt` | EKSİK | Zaman içindeki zevk değişimi |
| `src/components/taste/TastePreferenceEditor.tsx` | `ui/screens/taste/TastePreferenceEditor.kt` | EKSİK | Manuel tercih ağırlığı düzenleme ve sıfırlama |
| `src/components/taste/TasteProfileMinimal.tsx` | `ui/components/TasteSummaryCard.kt` | YARIM | Kompakt profil sinyali; dashboard ile aynı hesap |
| `src/core/taste/*.ts` | `domain/taste/*.kt` | YARIM | Feature extraction, normalization, taxonomy, metric, confidence, evidence, aggregation, explain, temporal analysis ve migration |
| `src/hooks/useTasteProfile.ts`, `src/services/taste-signal-service.ts` | `domain/usecase/BuildTasteProfileUseCase.kt`, `data/repository/TasteProfileRepository.kt` | YARIM | Tek profil üretim hattı, cache freshness ve invalidation |
| `src/core/ring-lifecycle.ts` | `domain/taste/TasteRingLifecycle.kt` | EKSİK | Ring0/1/2 yaşam döngüsü, arşiv ve yenileme |
| `src/components/TasteMapView.tsx`, `src/modules/taste-map/TasteMapSection.tsx` | `ui/screens/taste/TasteMapScreen.kt` | EKSİK | Halkalar, poster duvarı, filtre, sıralama, kimlik görünümü ve kalıcı durum |
| `src/core/derived-profile-cache.ts`, `src/core/taste/taste-index-builder.ts` | `data/local/dao/TasteProfileDao.kt`, `domain/taste/TasteIndexBuilder.kt` | EKSİK YAPILMIŞ | Türetilmiş cache ve geçerlilik; kaynak veriyle karıştırılmaz |
| `src/core/taste/evidence-ledger.ts`, `taste-event-projector.ts`, `taste-archaeology.ts` | `domain/taste/TasteEvidenceLedger.kt`, `TasteEventProjector.kt`, `TasteArchaeology.kt` | EKSİK | Olaydan kanıta ve tarihsel sinyale izlenebilir zincir |
| `src/core/taste/temporal-analyzer.ts`, `behavioral-patterns.ts` | `domain/taste/TemporalTasteAnalyzer.kt` | EKSİK | Zaman penceresi ve davranış paterni |
| `src/core/taste/tmdb-mappings.ts`, `feature-extractor.ts`, `feature-normalizer.ts` | `domain/taste/TmdbTasteMapper.kt`, `TasteFeatureExtractor.kt`, `TasteFeatureNormalizer.kt` | EKSİK YAPILMIŞ | Aynı feature sözlüğü ve normalize ölçek |
| `src/core/taste/preference-calculator.ts`, `profile-aggregator.ts`, `profile-explainer.ts`, `confidence-calculator.ts` | `domain/taste/TastePreferenceCalculator.kt`, `TasteProfileAggregator.kt`, `TasteProfileExplainer.kt`, `TasteConfidenceCalculator.kt` | EKSİK | Ağırlık, güven ve açıklama eşitliği |
| `src/core/taste/behavior-signals.ts`, `genre-metric.ts`, `taxonomy.ts`, `constants.ts`, `metric-labels.ts` | `domain/taste/TasteBehaviorSignals.kt`, `TasteGenreMetric.kt`, `TasteTaxonomy.kt`, `TasteConstants.kt`, `TasteMetricLabels.kt` | EKSİK YAPILMIŞ | Etiket/ID/taxonomy tek sözleşme |
| `src/workers/taste-profile-worker.ts` | `domain/usecase/BuildTasteProfileUseCase.kt` + `WorkManager` (gerekiyorsa) | DOĞRUDAN TAŞINMAZ | Web Worker yerine coroutine/Dispatchers.Default; büyük işler gerekiyorsa WorkManager |

### 3.6 İlişki Keşfi ve ilişki grafiği

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/components/RelationshipExplorer.tsx`, `src/modules/relationships/RelationshipsSection.tsx` | `ui/screens/relationships/RelationshipExplorerScreen.kt` | EKSİK | Grafik/list görünümü, filtreler, seçili düğüm |
| `src/components/RelationshipCanvas.ts` | `ui/screens/relationships/RelationshipGraphCanvas.kt` | EKSİK | Compose Canvas ile zoom/pan, düğüm seçimi ve erişilebilir liste alternatifi |
| `src/components/RelationshipListView.tsx` | `ui/screens/relationships/RelationshipListScreen.kt` | EKSİK | Grafik yerine erişilebilir bağlantı listesi |
| `src/components/RelationshipDetailsPanel.tsx` | `ui/screens/relationships/RelationshipDetailSheet.kt` | EKSİK | Edge türü, skor, güven ve kanıt |
| `src/design-system/cards/RelationshipCard.tsx` | `ui/components/RelationshipCard.kt` | EKSİK | İlişki kartı ve bağlantı türü |
| `src/core/relationship-explorer.ts`, `relationship-semantics.ts`, `relationship-types.ts`, `relationship-wordlists.ts` | `domain/relationship/RelationshipEngine.kt`, `RelationshipSemantics.kt`, `RelationshipModels.kt`, `RelationshipLexicon.kt` | EKSİK | Semantik/atmosfer/tema/karşıtlık ilişkisi |
| `src/core/relationship-ports.ts`, `relationship-server-links.ts` | `domain/relationship/RelationshipRepository.kt`, `data/repository/RelationshipRepositoryImpl.kt` | EKSİK | Kaynak portu ve isteğe bağlı uzak bağlantı |
| `src/services/relationship-cache.ts` | `data/local/dao/RelationshipCacheDao.kt` | EKSİK | Hesaplanmış graf cache, versioning ve invalidation |
| `src/core/mood-affinity.ts`, `src/core/person-insights.ts` | `domain/relationship/RelationshipFeatureProviders.kt` | EKSİK YAPILMIŞ | Mood ve kişi bağlantı sinyalleri graf motoruna bağlanır |

### 3.7 İşlem Merkezi, içerik zekâsı ve arka plan işleri

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/modules/operations/OperationsSection.tsx` | `ui/screens/operations/OperationsScreen.kt` | EKSİK | Kuyruk, görev detayları, hata, yeniden dene ve iptal |
| `src/modules/operations/task-actions.ts` | `domain/operations/TaskActions.kt` | EKSİK | İzinli retry/cancel ve durum geçişleri |
| `src/modules/background/service.ts`, `handlers.ts`, `taste-handlers.ts`, `errors.ts`, `event-payload.ts` | `domain/operations/BackgroundTaskService.kt`, `domain/operations/TaskHandlers.kt`, `data/local/dao/BackgroundTaskDao.kt` | EKSİK | Native coroutine/WorkManager; idempotency, retry ve hata sınıfları |
| `src/modules/content/content-intelligence-service.ts`, `content-feature-extractor.ts`, `content-metadata-processor.ts`, `content-semantic-analyzer.ts`, `metadata-detail.ts`, `ports.ts`, `service.ts`, `types.ts` | `domain/content/ContentIntelligenceService.kt`, `ContentFeatureExtractor.kt`, `ContentSemanticAnalyzer.kt`, `data/repository/ContentMetadataRepository.kt` | EKSİK | İçerik özellikleri, semantik etiketler ve metadata işleme |
| `src/server/background-task-repository.ts`, `content-processing-queue.ts`, `content-processing-coordinator.ts`, `content-event-subscriber.ts` | Yerel: `data/local/dao/BackgroundTaskDao.kt`; işçi: `domain/operations/BackgroundTaskWorker.kt` | DOĞRUDAN TAŞINMAZ | Node server kuyruğu yerine WorkManager; sunucuya özel concurrency yerel iş akışına kopyalanmaz |
| `src/services/operations-api.ts` | `data/repository/OperationsRepository.kt` | EKSİK | UI doğrudan HTTP/Room çağırmaz; yerel görev API'si |
| `src/services/encoding-service.ts`, `src/core/encoding.ts`, `src/workers/encoding.worker.ts` | `domain/content/EncodingService.kt` | EKSİK / karar gerekli | Encoding/embedding lisans, model boyutu ve cihaz performansı incelendikten sonra; Worker coroutine olur |

### 3.8 Yedekleme, veri bütünlüğü, bulut ve senkronizasyon

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/app/profile-backup.ts`, `src/core/backup-file.ts`, `src/core/media/backup-parse.ts`, `document-types.ts`, `document-normalize.ts` | `data/local/backup/CinethosBackupCodec.kt`, `CinethosBackupRepository.kt` | YARIM | v1–v4 tam alan eşleme, normalize, limit ve round-trip fixture testleri |
| `src/components/BackupRestorePanel.tsx`, `ArchiveRestorePreviewModal.tsx` | `ui/screens/BackupScreen.kt`, `ui/screens/backup/BackupPreviewScreen.kt` | YARIM | Preview, MERGE, REPLACE_ALL, snapshot, atomic commit, rollback |
| `src/app/backup-preview.ts` | `domain/usecase/PreviewBackupUseCase.kt` | YARIM | Import öncesi profil/kayıt/tombstone/çakışma sayımı |
| `src/core/user-data-merge.ts`, `src/cloud/merge.ts`, `src/server/hybrid-merge.ts` | `domain/library/DataMergePolicy.kt`, `data/local/backup/RoomMergeEngine.kt` | YARIM | Conflict policy, timestamp, tombstone, idempotent merge |
| `src/core/exporters.ts`, `src/services/stock-import-export.ts`, `src/server/excel-import.ts`, `excel-profile-backup.ts`, `excel-taste-dna-sheet.ts` | `data/local/backup/ExportService.kt`, `ui/screens/backup/ExportOptionsScreen.kt` | EKSİK | JSON yanında CSV/XLSX yalnızca HTML'deki gerçek export alanlarıyla; SAF ve paylaşım |
| `src/server/sqlite-archive.ts`, `archive-integrity.ts`, `restore-journal.ts` | `data/local/backup/DatabaseArchiveService.kt`, `BackupJournal.kt` | EKSİK | Güvenli arşiv, checksum, journal ve rollback; Room DB dosyasını kontrolsüz kopyalama yok |
| `src/app/profile-storage.ts`, `src/services/storage-idb.ts`, `core-idb-store.ts`, `idb-schema-version.ts` | `data/local/dao/*`, `data/local/migration/*`, `ui/store/LocalStore.kt` | YARIM | IndexedDB key semantics Room/DataStore'a; web storage doğrudan taşınmaz |
| `src/services/offline-queue.ts`, `src/hooks/useOfflineSync.ts` | `data/repository/OfflineMutationQueue.kt`, `domain/operations/OfflineSyncWorker.kt` | EKSİK | Yerel işlem önce; bulut etkinse idempotent outbox |
| `src/cloud/*.ts`, `src/hooks/useCloudAccount.ts`, `cloud-account-context.tsx` | `core/network/cloud/*`, `data/remote/cloud/*`, `ui/screens/settings/CloudAccountScreen.kt` | EKSİK | Web'in otomatik kayıt-bazlı sync mimarisi Android'e aynen taşınmaz; native ilk sürüm e-posta/şifre hesabı ve manuel profil JSON yedeği kullanır. Session güvenliği, RLS ve sync durumu zorunludur |
| `src/server/github-bidirectional-sync.ts`, `github-sync/*.ts`, `github-routes.ts`, `github-token-refresh.ts`, `github-request.ts`, `github-response.ts`, `github-commit-store.ts` | `data/remote/cloud/GitHubSyncDataSource.kt`, `domain/usecase/SyncWithGitHubUseCase.kt` | EKSİK | GitHub yedek deposu için inspect/pull/push/reconcile; PAT Android Keystore/secure storage, log yok |
| `src/app/server-sync.ts`, `src/hooks/useServerSyncCoordinator.ts`, `useProfileBackupCoordinator.ts` | `domain/usecase/SyncCoordinator.kt`, `ui/screens/settings/SyncSettingsScreen.kt` | EKSİK | Durum, sayaç, son sync, conflict, manuel/otomatik tetik |
| `src/services/auto-backup-service.ts` | `domain/operations/AutoBackupWorker.kt` | EKSİK | Kullanıcı tercihi, pil/ağ koşulu ve geri yükleme güvenliği |

### 3.9 TMDB/TVDB, servisler, yardımcılar ve stil

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/services/api.ts`, `api-client.ts`, `http-retry.ts`, `src/app/api-origin.ts` | `core/network/TmdbApi.kt`, `core/network/NetworkPolicy.kt`, `data/remote/tmdb/TmdbDataSource.kt` | YARIM | Timeout, retry/backoff, 429, offline, error mapping |
| `src/server/tmdb-proxy.ts`, `src/server/tvdb-proxy.ts` | `data/remote/tmdb/*`, `data/remote/tvdb/*` veya güvenli backend proxy | DOĞRUDAN TAŞINMAZ | Express route'ları Kotlin'e kopyalanmaz; public client endpoint ve gizli anahtar proxy ayrımı |
| `src/services/tvdb-service.ts`, `src/components/TvdbStockModal.tsx` | `data/remote/tvdb/TvdbApi.kt`, `ui/screens/series/TvdbCatalogScreen.kt` | EKSİK | TVDB lisans/kimlik bilgisi, eşleme ve katalog UI |
| `src/services/series-service.ts`, `series-tv-seeds.ts`, `series-wikidata-validator.ts` | `data/repository/SeriesCatalogRepository.kt`, `domain/series/SeriesValidator.kt` | EKSİK | Seri seed, kaynak doğrulama, insan onayı ve güncelleme |
| `src/services/client-depots.ts`, `client-primary-repository.ts`, `core-adapters.ts` | `data/repository/CinethosLocalRepository.kt`, `data/local/dao/CinethosDao.kt` | YARIM | Local-first tek repository, test double ve transaction |
| `src/services/content-intelligence-api.ts`, `taste-api.ts` | `data/repository/ContentIntelligenceRepository.kt`, `TasteProfileRepository.kt` | EKSİK | Uzak/yerel ayrımı ve error contract |
| `src/services/relationship-cache.ts` | `data/local/dao/RelationshipCacheDao.kt` | EKSİK | İlişki cache |
| `src/services/stock-health-service.ts`, `stock-filter.ts` | `domain/usecase/StockHealthUseCase.kt` | EKSİK | Stok sağlık/filtre |
| `src/services/series-tv-seeds.ts` | `data/repository/SeriesSeedData.kt` | EKSİK | Seed veri kaynağı ve versiyon |
| `src/services/encoding-service.ts` | `domain/content/EncodingService.kt` | KARAR GEREKLİ | Model lisansı/cihaz yükü sonrası karar |
| `src/app/controls-state.ts`, `src/app/ui-copy.ts`, `src/i18n/index.ts` | `ui/state/UiPreferences.kt`, `ui/resources/strings.xml` | YARIM | Metinler resource'a, filtre/ayar durumu DataStore'a |
| `src/utils/a11y.ts`, `tabListKeyboard.ts`, `overlay-guard.ts` | Compose semantics, focus, BackHandler ve modal policy | DOĞRUDAN TAŞINMAZ | TalkBack, focus traversal, escape/back ve modal önceliği |
| `src/utils/helpers.ts`, `theme.ts` | `domain/model/*`, `ui/theme/Theme.kt` | YARIM | Saf ortak hesaplar ve theme token eşlemesi |
| `src/styles/tokens.css`, `components.css`, `features.css`, `workspace.css`, `src/index.css` | `ui/theme/Theme.kt`, `ui/theme/Shape.kt`, `ui/theme/Type.kt`, Compose component'leri | YARIM | CSS tokenları renk/tipografi/boşluk/şekil/durum sözleşmesine çevrilir; CSS APK'ya taşınmaz |
| `src/shared/brand.ts` | `ui/theme/Brand.kt`, `res/values/strings.xml` | YARIM | Marka adı, ikon/renk ve metin tutarlılığı |
| `src/components/charts/ColumnChart.tsx`, `profile-chart-data.ts` | `ui/components/charts/ColumnChart.kt`, `domain/profile/ProfileChartData.kt` | YARIM | Grafik değerleri domain'de, çizim Compose Canvas/Charts |
| `src/components/StockHealthPanel.tsx` | `ui/screens/operations/StockHealthPanel.kt` | EKSİK | Katalog stok sağlığı |
| `src/components/CommandPalette.tsx` | `ui/screens/search/GlobalSearchScreen.kt` | EKSİK | Global arama |
| `src/components/ArchiveRestorePreviewModal.tsx` | `ui/screens/backup/BackupPreviewScreen.kt` | YARIM | Arşiv restore önizleme |

### 3.10 Profil, kişi, tema ve diğer ortak UI bileşenleri

| HTML kaynak dosyası | Android hedef dosya(lar) | Durum | Aktarım / kabul ölçütü |
|---|---|---|---|
| `src/components/ProfileBackupTab.tsx` | `ui/screens/backup/BackupScreen.kt` | YARIM | Profil bazlı backup/export |
| `src/components/ProfileGitHubSyncSection.tsx` | `ui/screens/settings/GitHubSyncScreen.kt` | EKSİK | GitHub bağlantı ve senkron |
| `src/components/CloudAccountPanel.tsx`, `AuthTokenModal.tsx` | `ui/screens/settings/CloudAccountScreen.kt`, `ui/screens/settings/TokenEntryScreen.kt` | EKSİK | Oturum, token, izin ve güvenli saklama |
| `src/components/CommandPalette.tsx` | `ui/screens/search/GlobalSearchScreen.kt` | EKSİK | Global komut/arama |
| `src/components/ArchiveRestorePreviewModal.tsx` | `ui/screens/backup/BackupPreviewScreen.kt` | YARIM | Arşiv önizleme |
| `src/components/IdentityView.tsx` | `ui/screens/profile/CinemaIdentityScreen.kt` | YARIM | Profil kimlik görünümü |
| `src/components/RelationshipCanvas.ts` | `ui/screens/relationships/RelationshipGraphCanvas.kt` | EKSİK | Native graph renderer |
| `src/components/SeasonCalendarSection.tsx` | `ui/screens/calendar/SeasonCalendarScreen.kt` | EKSİK | Yayın takvimi |
| `src/components/OfflineIndicator.tsx` | `ui/components/ConnectivityBanner.kt` | EKSİK | Bağlantı durumu |
| `src/components/PWAInstallButton.tsx` | Native karşılık yok | DOĞRUDAN TAŞINMAZ | PWA kurulumuna gerek yok |
| `src/components/Toast.tsx`, `ui-states.tsx` | `ui/components/AppSnackbarHost.kt`, `ScreenStates.kt` | YARIM | Durum ve mesaj standardı |
| `src/components/charts/*` | `ui/components/charts/*` | YARIM | Veri hesaplama ve çizim ayrımı |
| `src/components/profile/*`, `src/components/taste/*` | `ui/screens/profile/*`, `ui/screens/taste/*` | YARIM/EKSİK | Alt bileşenlerin her biri yukarıdaki profil/taste eşlemesine göre |

---

## 4. HTML kaynaklarının Android'e taşınmayacak bölümleri

Aşağıdaki kaynaklar işlev olarak incelenir, ancak kodu doğrudan Kotlin'e çevrilmez:

| HTML kaynak alanı | Karar | Android karşılığı |
|---|---|---|
| `src/server/**` Node/Express route ve runtime | Sunucuya özel kod taşınmaz | İhtiyaç varsa açık API sözleşmesi + native remote datasource veya mevcut güvenli backend |
| `src/cloud/**` TypeScript Supabase istemci kodu | Aynı kod taşınmaz | Kotlin HTTP adaptörü, güvenli oturum saklama, local-first sync |
| `src/services/storage-idb.ts`, `core-idb-store.ts` | IndexedDB kodu taşınmaz | Room/DataStore |
| `src/workers/*.ts` | Web Worker taşınmaz | Coroutine/Dispatchers.Default veya WorkManager |
| `src/styles/*.css` | CSS taşınmaz | Compose theme token ve bileşenleri |
| `src/utils/a11y.ts`, browser keyboard utilities | DOM event kodu taşınmaz | Compose semantics, focus, BackHandler |
| `src/services/api-origin.ts` ve Vite env | Vite env taşınmaz | BuildConfig yalnız public config; secret backend'de |
| PWA/service worker/browser install | Taşınmaz | Android lifecycle, cache ve native install |
| DOM Canvas kodu | Canvas algoritması/etkileşimi analiz edilir | Compose Canvas veya erişilebilir liste alternatifi |

Her `src/server/**` dosyası için önce "Android'de bu iş kullanıcıya hangi özelliği sağlıyor?" sorusu cevaplanmalı. Sunucuya özel veri deposu, HTTP route, Node stream, dosya sistemi veya token refresh kodu Android'de birebir çoğaltılmamalı. Aynı kullanıcı sonucu gerekiyorsa yerel repository, WorkManager veya güvenli servis adaptörü yazılmalı.

---

## 5. Tasarım sistemi aktarım sözleşmesi

HTML stil kaynakları:
- `src/styles/tokens.css`
- `src/styles/components.css`
- `src/styles/features.css`
- `src/styles/workspace.css`
- `src/index.css`
- `src/utils/theme.ts`
- `src/shared/brand.ts`
- `src/design-system/cards/*`

Android hedef:
- Mevcut `ui/theme/Theme.kt`
- `ui/theme/Color.kt` (yeni, gerekiyorsa)
- `ui/theme/Type.kt` (yeni)
- `ui/theme/Shape.kt` (yeni)
- `ui/theme/Spacing.kt` (yeni)
- `ui/components/DesignPrimitives.kt`
- `ui/components/PosterCard.kt`
- `ui/components/MetricCard.kt`
- `ui/components/ProgressCard.kt`
- `ui/components/RelationshipCard.kt`

Kurallar:
1. HTML CSS custom property'leri önce bir token envanterine çıkar: renk, yüzey, metin, vurgu, spacing, radius, shadow, border, typography, motion.
2. Her token için Compose karşılığı ve kullanım yeri kaydedilir. Renk yalnız renk ile durum ifade etmez; ikon/metin de olmalı.
3. Poster oranı 2:3; hero oranı, crop/focal point, gradient ve overlay ayrı tanımlanır.
4. Buton, chip, sheet, dialog, kart, poster, chart ve empty state ortak bileşen kullanır.
5. Küçük ekran (360dp), geniş ekran (≥840dp), yatay mod ve fontScale 1.3 test edilir.
6. HTML hover/focus davranışları Android dokunma, uzun basma ve TalkBack erişilebilirliğiyle eşlenir.
7. Görsel parity, aynı örnek veri ve ekran durumuyla ekran görüntüsü karşılaştırması yapılmadan tamamlandı sayılmaz.

---

## 6. Modül navigasyonu ve bilgi mimarisi

HTML ana modülleri `src/app/module-registry.ts` ve `src/modules/**` içinden doğrulanır. Android'de önerilen ana navigasyon:

1. Ana Sayfa
2. Keşfet
3. Kütüphane
4. Zevkim
5. Daha Fazla

"Daha Fazla" altından:
- İlişki Keşfi
- Seriler ve Evrenler
- Sezon Takvimi
- İşlem Merkezi
- Profil / Sinema Kimliği
- Yedekleme
- Ayarlar

Arama üst bar/komut alanından global açılır. Detay ve kişi ekranları modal değil, uygun olduğunda tam ekran route olur. Mobilde 5'ten fazla alt sekme sıkıştırılmaz. Tablet/landscape için NavigationRail veya adaptive navigation kullanılır.

Modül ID eşleme dosyası:
- Kaynak: `src/app/module-ids.ts`, `src/app/module-registry.ts`
- Hedef: `ui/navigation/AppDestination.kt`, `ui/navigation/ModuleRegistry.kt` (yeni)

Modülün görünür olması için üç şart gerekir: route, ekran, repository/use-case. Sadece boş placeholder ekranı eklemek modül aktarımı sayılmaz.

---

## 7. Fazlara ayrılmış uygulama sırası

### Faz 0 — Referans sabitleme ve parity baseline
**Öncelik:** Bloklayıcı.  
**Kod değişikliği:** Yok; dokümantasyon ve test fixture hazırlığı.

İşler:
- [x] HTML ve Android HEAD SHA'lerini 2026-12-05 baseline çalışmasında kaydet (baseline kaynak HEAD'leri: master `051a746068169f27ffad69e705b6c6e2ab81c59e`, ANDROID_NATIVE `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a`; sonraki doküman commit'leri kaynak baseline'ını değiştirmez).
- [x] HTML module registry'den yedi birincil modül/route kimliğini çıkar; Android dört top-level hedefiyle eşle (ayrıntı FILE_MAP).
- [x] HTML kaynak envanterinin recursive tree listesini çıkar; tam dosya bazlı eşleme FILE_MAP'te sürdürülür.
- [x] Önceki denetimde eşlemesiz kaldığı bildirilen istemci dosyalarını tek tek yeniden kontrol et ve mevcut FILE_MAP sınıflarından birine ata: src/app/persistence/local-write-scheduler.ts, src/app/persistence/persistence-plan.ts, src/app/persistence/remote-document-merge.ts, src/app/persistence/use-app-persistence.ts, src/app/profile/profile-coordinator.ts, src/core/ports/api-port.ts, src/core/ports/encoding-port.ts, src/core/ports/kv-store-port.ts, src/core/ports/series-catalog-port.ts. Dosya yolu/isim değişmişse gerçek HEAD'deki karşılığını kaydet.
- [x] src/server/persistence/** ve src/server/persistent-store/** gibi server-only dosyaları native Android'e taşınacak istemci modülü gibi sınıflandırma; Bölüm 9'daki kapsam dışı sınıflandırmasını koru. (Kanıt: `docs/ANDROID_NATIVE_HTML_FILE_MAP.md` §47–48 ve §67; roadmap §1323. Oturum 1'de işaretlendi.)
- [x] Android kaynak ağacındaki gerçek dosya varlığını doğrula; mevcut olmayan modül karşılıklarını FILE_MAP'te EKSİK olarak kaydet.
- [x] Aynı fixture veri seti için web çıktılarını kaydet: library state, profile metrics, recommendation scores, taste metrics, relationship edges. — **TAMAM (2026-12-05, Oturum 3):** library/effective state (P-001), bileşen skorları (P-010), taste metrics (P-011, 35/35), relationship edges (P-012), **profile metrics (P-013 — `Stats` bileşeni SSR ile render edildi, hesaplama yeniden yazılmadı)** ve **top-N öneri sıralaması (P-014 — sabit çevrimdışı 12 aday havuzu, canlı TMDB gerekmedi)** gerçek HTML fonksiyonlarıyla üretildi.
- [x] JSON v1–v4, sezon/bölüm, favori kişi, tombstone, hidden/disliked ve çoklu profil fixture'ları oluştur. (Kanıt: P-008 v1–v4 + 5 hata senaryosu; P-009 sezon/bölüm; P-007 favori kişi; P-004 tombstone; P-001/P-003 hidden-disliked; P-006 çoklu profil. Üretici: `scripts/generate-parity-fixtures.ts`, çıktı: `android/app/src/test/resources/parity/`.)
- [x] Her modül için ekran görüntüsü ve davranış checklist'i oluştur. — **TAMAM (2026-12-05, Oturum 3):** davranış kontrol listesi `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md`; yedi modül için 23 ekran görüntüsü `docs/parity-reference/` altında (masaüstü tam sayfa çıktı 1016 px genişlik; üç görüntü viewport yakalaması — ayrıntılı ölçüler checklist §9'da; mobil 390×844; boş, dolu, filtre/sekme ve hata durumları). Açık tema, ≥840dp ve fontScale 1.3 görüntüleri **üretilmedi** ve checklist §9'da açıkça belgelendi.
- [x] Parity raporundaki tamamlandı etiketlerini bu baseline'a göre düzelt. — **TAMAM (2026-12-05, Oturum 3):** `docs/ANDROID_NATIVE_HTML_PARITY.md` başına etiket düzeltme notu eklendi; tarihsel "Yapılan" sütunları korundu, güncel sınıflandırma baseline §4'e bağlandı. Rapordaki "korundu/portlandı" ifadeleri tek başına TAMAMLANDI sayılmıyor.

Çıktılar:
- `docs/ANDROID_NATIVE_HTML_PARITY.md` önceki rapor; bu baseline ile çelişen tarihsel iddialar yeni baseline'a göre yeniden doğrulanacaktır.
- `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` — 2026-12-05 kaynak HEAD, statik modül karşılaştırması ve kanıt sınırı.
- `docs/ANDROID_NATIVE_HTML_FILE_MAP.md` — dokuz istemci dosyası dahil kaynak eşleme envanteri.
- `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md` — parity fixture/test ve faz kapıları.
- `android/app/src/test/resources/parity/*` — HTML kaynaklı anonim fixture'lar; **14 fixture + manifest üretildi** (P-001…P-014, `p000-fixture-manifest.json`).

Kabul: Her HTML modülünün Android hedefi, veri kaynağı, ekranı ve test sahibi belli.

**Faz 0 — 2026-12-05 tamamlama oturumu kanıtı (Oturum 2):**
- Referans fonksiyon haritası: `docs/ANDROID_NATIVE_HTML_REFERENCE_FUNCTIONS.md` (11 alan, dosya+fonksiyon+test eşlemesi, kanıt düzeyi).
- Gerçek HTML fonksiyonlarıyla üretilen 12 fixture: `docs/ANDROID_NATIVE_PARITY_FIXTURES.md` + `android/app/src/test/resources/parity/p-001…p-012` + `p000-fixture-manifest.json`. Üretim komutu: `node_modules/.bin/tsx scripts/generate-parity-fixtures.ts` (12/12 başarılı). *Oturum 3'te P-013/P-014 eklendi → 14/14; güncel kanıt aşağıdadır.*
- HTML birim test koşusu: `npm test` → 1085 test, 1083 pass, **2 fail** (`tests/f7-3-cloud-sync-retry.test.mjs:490`, `tests/user-data-payload.test.mjs:18`), 0 skipped. `data/` guard OK.
- Modül davranış kontrol listesi: `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` (ekran görüntüsü yok).
- A2 (hidden/disliked korunumu) referans fixture'ı P-003 olarak üretildi; **Android kodu değiştirilmedi**, düzeltme Faz 1'e aktarıldı.
- **Faz 0 kabul kararı (Oturum 2 sonu): BEKLİYOR.** Statik envanter, fixture'lar ve test altyapısı kanıtı tamam; ekran görüntüleri ve profile-metrics/top-N fixture'ları eksik olduğu için kapı açılmadı. Faz 1'e geçilmedi.

**Faz 0 — 2026-12-05 Oturum 3 tamamlama kanıtı:**
- **İki başarısız HTML testinin kök nedeni:** 30 günlük tombstone saklama penceresi + sabit Kasım 2026 damgaları. Saat dondurulduğunda iki test de geçiyor; kod regresyonu değil, zamana bağlı test kırılganlığı (B0-14). Testler değiştirilmedi/devre dışı bırakılmadı.
- **Ekran görüntüleri:** `docs/parity-reference/` — 23 PNG, 7 modül, masaüstü+mobil, boş/dolu/etkileşim/hata durumları. Katalog: `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` §9.
- **Profil metrikleri:** P-013 (`Stats` SSR render; 4 kart + Zevk İmzası). **Top-N:** P-014 (12 aday, `all`/`movie`/`tv`, eşit puan, dışlamalar).
- **Fixture bütünlüğü:** 14/14 üretildi, 15 JSON geçerli, manifest eşleşiyor, iki koşuda md5 farkı 0. P-011 1/35'ten **35/35**'e genişletildi (B0-16).
- **Yeni bulgular:** B0-15 (`targetTotal` sert üst sınır değil: 5 → 9 seçim), B0-17 (`Sinema Kimliğim` sunucu profili ister, demo profilde "Profil bulunamadı").
- **Faz 0 kabul kararı: KABUL (2026-12-05, Oturum 3).** Zorunlu referanslar ve test kanıtı tamam. **Faz 1'e geçilmedi; Android uygulama kaynak kodu değiştirilmedi.**

### Faz 1 — Ortak veri sözleşmeleri ve local-first temel
**Öncelik:** Kritik.

Kaynak HTML:
- `src/core/media/types.ts`, `document-types.ts`, `document-normalize.ts`
- `src/core/keys.ts`, `saved-index.ts`, `item-effective-state.ts`
- `src/core/user-data-merge.ts`, `duplicate-detector.ts`
- `src/app/profile-storage.ts`, `profile-id.ts`
- `src/modules/library/operations.ts`, `client-service.ts`

Android hedef:
- Mevcut `data/local/entity/*`, `data/local/dao/CinethosDao.kt`, `data/repository/CinethosLocalRepository.kt`
- `domain/model/*`, `domain/library/LibraryIndex.kt`, `EffectiveLibraryState.kt`, `DuplicateDetector.kt`, `DataMergePolicy.kt`
- `data/local/migration/*`, `ui/model/LibraryPayload.kt`

İşler:
- [x] Profil/mediaType/mediaId bileşik kimliğini sabitle. — **Oturum 10:** `domain/library/MediaKeys.kt` tek kanonik anahtar kaynağı (`movie:603` ≠ `tv:603`); `Phase1DataContractTest.movieAndTvWithTheSameNumericIdStaySeparateRows`, `sameMediaKeyIsIsolatedPerProfile`.
- [x] ID normalize ve başlık fallback sırasını HTML ile aynı yap. — **Oturum 10:** eski tire ayracı (`movie-603`) tombstone ve tercihlerde kanonikleştirilir; geçersiz kimlik reddedilir; `saveItem` yalnız aynı türde **birebir normalize başlık** ile birleştirir, benzer başlık birleştirmez. `customIdsAndLegacyHyphenKeysAreCanonicalized`, `invalidAndDuplicateIdsAreRejected`, `saveItemMergesOnlyExactTitlesWithinTheSameMediaType`.
- [x] status, hidden, disliked, tombstone, rating, timestamp ve custom fields koru. — **Oturum 10:** payload JSON + Room kolonları birlikte korunur; export zorunlu alanları kolonlardan tamamlar, bilinmeyen alanlar aynen döner. `allUserFieldsAndUnknownFieldsSurviveRoomExportRoundTrip`, `deletedTombstoneAndPreferenceStayIndependent`.
- [x] Web v1–v4 JSON round-trip fixture testleri. — **Oturum 10:** P-008 v1–v4 decode → beklenen etkin kütüphane durumu (aktif profil, kayıt anahtarları, hidden/disliked, favori oyuncular, tombstone'lar, schemaVersion, revision) birebir. `p008EveryVersionProducesTheWebEffectiveLibraryState`, `p008EveryErrorPayloadIsRejectedBeforeAnyWrite`, `emptyListsAndBoundaryValuesRoundTrip`.
- [x] Aktif profil değişiminde tüm Flow sorguları yenilensin. — **Oturum 10:** profil bazlı Flow'lar yeni profile geçer, diğer profil verisi sızmaz, soğuk açılışta `ensureDefaultProfile` aktif profili geri yükler. `activeProfileSwitchRedirectsEveryFlowQuery`, `activeProfileIsRestoredByEnsureDefaultProfileOnColdStart`, `userDataOfOtherProfilesNeverLeaksAfterMerge`.
- [x] MERGE/REPLACE_ALL transaction/rollback ve tekrar import idempotency. — **Oturum 10:** A10/B0-19/B0-20/B0-21 korundu; silme→yeniden ekleme→export→import zinciri tek kayıt ve temiz tombstone üretir; çapraz kaynak canlı kayıt ↔ tombstone çakışması etkin damgayla çözülür (canlandırma engellenir, daha yeni canlı kayıt tombstone'u çözer). `deleteThenReAddThenExportImportChainKeepsOneRecordAndNoStaleTombstone`, `mergeResolvesLiveRecordAndTombstoneConflictsByEffectiveTimestamp`.
- [x] Duplicate merge için kullanıcı önizlemesi. — **Oturum 10:** `domain/library/DuplicateDetector.kt` (web başlık normalizasyonu, seri parçası ayrımı, benzerlik eşikleri, kayıpsız birleştirme), `CinethosDao.mergeDuplicateItems` tek transaction, `LibraryScreen` paneli + onay diyaloğu; önizleme ve iptal hiçbir veri yazmaz. `DuplicateMergeTest` 7 test.
- [x] Favori oyuncuların backup/restore ve profil kapsamı testleri. — **Oturum 10:** oyuncu payload'ı bilinmeyen alanlarıyla korunur; aynı `actorId` farklı profillerde ayrı, aynı profilde tekil. `favoriteActorsSurviveMergeReplaceAllAndProfileIsolation`.

Kabul: Aynı JSON fixture web ve Android'de aynı etkin kütüphane durumunu üretir; veri kaybı yok.

**Faz 1 — 2026-12-05 Oturum 10 tamamlama kanıtı:**
- P-008 v1–v4 için web'in ürettiği etkin kütüphane durumu Android decode çıktısıyla birebir eşleşiyor (15+7 yeni test).
- Düzeltilen üç sözleşme farkı: (1) `schemaVersion` yoksa belge sürümü kullanılır (v1→1, v2→2; sabit 3 değil), (2) `deleted_keys` ve `preferences.disliked/hidden` eski tire ayracını kanonikleştirir ve geçersizleri düşürür, (3) export, Room kolonlarını payload'a yansıtır ve önizleme karşılaştırması kanonik JSON üzerindedir.
- Diferansiyel: bu üç düzeltme geri alındığında `Phase1DataContractTest` 2 failure verdi; dosya md5 ile birebir geri yüklendi (`1e050de6c2b7975ab50c900b01e25852`).
- Testler: yeni `Phase1DataContractTest` 16/16, `DuplicateMergeTest` 7/7; tam paket **153 test / 0 failure / 0 error / 8 skipped** (8 skipped yalnız canlı TMDB anahtarı olmayan `TmdbLiveIntegrationTest`). HTML `npm test` 1085 test / 1083 pass / 2 fail (bilinen B0-10/B0-11 zaman bağımlı testler), data guard OK.
- Bilinçli açık fark: 30 günlük tombstone budaması kopyalanmadı; yedekteki daha yeni tombstone'un yerel canlı kaydı **silmesi** (HTML `updatedItems++` dalı) veri kaybı riski nedeniyle uygulanmadı — Android yerel kaydı korur ve tombstone'u yazmaz. Ürün kararı bekliyor (baseline §15.4).
- Instrumented (`connectedDebugAndroidTest`) çalıştırılmadı: emülatör/cihaz yok.

### Faz 2 — Kütüphane, arama ve kart etkileşimi
**Öncelik:** Kritik; kullanıcı APK testinden önce cihaz doğrulaması.

Kaynak HTML:
- `src/modules/list/ListSection.tsx`, `src/modules/library/**`
- `src/components/MediaCard.tsx`, `MediaGrid.tsx`, `QuickSaveModal.tsx`
- `src/hooks/useItemActions.ts`, `useLibraryController.ts`
- `src/core/item-effective-state.ts`, `saved-index.ts`

Android hedef:
- `ui/screens/LibraryScreen.kt`, `SearchScreen.kt`
- `ui/components/LibraryActions.kt`, `Components.kt`, `PosterCard.kt`, `MediaGrid.kt`
- `ui/model/LibraryState.kt`, `LibraryPayload.kt`
- `data/repository/CinethosLocalRepository.kt`, `TmdbCatalogRepository.kt`

İşler:
- [x] Dört liste ve hidden/disliked için aynı state geçişleri. — **Oturum 14:** `domain/library/EffectiveItemState.kt` (`disliked > hidden > saved > available`, `inLibrary` ayrı bayrak); gizleme ve ilgilenmeme artık birbirini silmiyor (`getSpecialPreferences`); `LibraryFilter.UPCOMING` ve `libraryListCounts` eklendi. `EffectiveItemStateTest`, `CinethosLocalRepositoryTest.hiddenAndDislikedPreferencesAreIndependent`.
- [x] Arama sonuçlarında yerel/uzak birleştirme ve duplicate gizleme. — **Oturum 14:** `ui/model/SearchMerge.kt`; kanonik `tür:kimlik`, kütüphane kopyası uzak listede gizlenir, film/dizi kimliği ayrı. Hata panelindeki tekrar dene artık aynı sorguyu yeniden çalıştırıyor. `SearchMergeTest` 7, `LibraryParityUiTest.searchErrorOffersRetryAndRecovers`.
- [x] Kartta seçili durum, hızlı aksiyon, kişisel puan, uyum, tür, yayın tarihi, runtime ve progress. — **Oturum 14:** `MediaUi` gerçek payload alanlarını taşıyor (`airDate`, `numberOfEpisodes`, `episodesWatched`, `currentSeason`); `PosterCard` kişisel puan, ilk iki tür, yıl/runtime ve dizi ilerleme çubuğunu yalnızca veri varsa çiziyor; uyum rozeti mevcut `matchPercent` ile korunuyor. `LibraryParityUiTest` 5.
- [x] Çoklu seçim ve toplu işlem HTML'de varsa native karşılığı. — **Oturum 14:** HTML kaynaklarında çoklu seçim/toplu işlem **yok** (`selectedKeys`/`selectionMode`/`bulk`/`selectedItems` taraması yalnız ilgisiz metin verdi). Karşılık eklenmedi; uydurma özellik üretilmedi (Worklog Oturum 14 §5).
- [x] Özel içerik ekleme, düzenleme ve kaldırma. — **Oturum 14:** `ui/model/CustomItem.kt` (HTML doğrulaması: başlık, yıl 1888–2100, puan 0–10, HTTPS poster), `CustomItemDialog.kt` + `CustomItemForm`, `LibraryActionsSheet.action_edit`, `LibraryPayload` `custom`/`poster_url`. `CustomItemDraftTest` 6, `CinethosLocalRepositoryTest.customItemSurvivesRepositoryReopen`.
- [x] Film ve TV aynı ID çakışma testi. — **Oturum 14:** `RealWorldScenarioTest.darkIsSavedAsTvAndSurvivesRestart`, `sameNumericIdKeepsMovieAndTvRowsSeparate`, `SearchMergeTest.sameNumericIdInMovieAndTvStaysSeparate`.
- [x] Interstellar kütüphane eşleşmesi, Dark ekleme ve uygulama yeniden başlatma testi. — **Oturum 14:** `RealWorldScenarioTest` (Interstellar eşleşmesi, Dark dizi kaydı, durum değişikliğinin yeniden açılışta korunması) + `CinethosLocalRepositoryTest.customItemSurvivesRepositoryReopen`.
- [x] Liste işlemi hata verirse UI optimistic update rollback. — **Oturum 14:** `ui/state/OptimisticLibraryEdits.kt`; anahtar başına `Mutex` sıralaması, token ile eski isteğin yeni durumu ezmesini engelleme, hata/başarı durumunda katmanın kaldırılması. `OptimisticLibraryEditsTest` 6.

Kabul: Arama → listeye ekle/değiştir/gizle/çıkar → yeniden aç akışı kalıcı ve tutarlı.

**Faz 2 — 2026-12-06 Oturum 14 kanıtı:** Tam Android paketi **199 test / 0 failure / 0 error / 8 skipped**; yeni 37 test. Cihaz/emülatör testi **NOT RUN** (adb/emülatör/system image yok) — Compose doğrulaması Robolectric düzeyindedir. Bilinçli açık farklar: kütüphanede olmayan içerik için Android'in tercih satırı koruması, `UPCOMING` tarihinin `next_air_date` yerine yayın tarihinden hesaplanması ve kartta Faz 3/4'e ait rozetlerin bulunmaması. Ayrıntı: `docs/ANDROID_NATIVE_HTML_WORKLOG.md` Oturum 14.

### Faz 3 — Tasarım sistemi ve uygulama kabuğu
**Öncelik:** Yüksek.

Kaynak HTML:
- `src/styles/*.css`, `src/index.css`, `src/utils/theme.ts`
- `src/shared/brand.ts`, `src/design-system/cards/*`
- `src/components/ui/*`, `Header.tsx`, `Hero.tsx`, `ui-states.tsx`

Android hedef:
- `ui/theme/Theme.kt` ve yeni Color/Type/Shape/Spacing token dosyaları
- `ui/components/DesignPrimitives.kt`, `PosterCard.kt`, `HeroCard.kt`, `MetricCard.kt`, `ProgressCard.kt`
- `ui/CinethosApp.kt`, `ui/navigation/AppDestination.kt`

İşler:
- [x] CSS token envanteri ve Compose token map. → `ui/theme/Tokens.kt`, `docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`.
- [x] Navigasyon 5 ana hedef + More hub. → `TopLevelDestination` (Ana Sayfa/Keşfet/Kütüphane/Profil/Daha Fazla), `ui/navigation/ModuleRegistry.kt`, `ui/screens/MoreScreen.kt`.
- [x] Tüm ekranlarda ortak poster, card, chip, button, dialog ve sheet. → `ui/components/Components.kt` + `LibraryActionsSheet` + `CustomItemDialog`; sahiplik tablosu tasarım haritasında.
- [x] Empty/loading/offline/error/not-configured durumları. → `StatePanel`/`ErrorPanel` Home, Discover, Library, Search, Detail, Backup ekranlarında doğrulandı.
- [ ] Küçük/geniş ekran, fontScale, açık/koyu tema screenshot karşılaştırması. → Yalnız 840dp raf eşiği, 360dp alt gezinme, fontScale 1.3 ve açık/koyu palet test edildi; ekran görüntüsü seti **Faz 13'e taşındı** (orada küçük ekran/tablet/yatay/fontScale/açık-koyu maddesi zaten release bloklayıcı).
- [ ] TalkBack, 48dp dokunma, sistem inset ve geri tuşu. → 48dp dokunma hedefi, tek-dokunuşla çıkış koruması ve inset padding test/kod ile doğrulandı; TalkBack cihaz taraması **Faz 13'e taşındı** (aynı maddede tanımlı).

Kabul: Ekran görüntüleri ve responsive checklist onaylanır; ekranlar aynı tasarım sistemini kullanır.

**Faz 3 — 2026-12-06 Oturum 17 kanıtı:** Token haritası (`docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`), `CinethosPalette` + `ShellSizes` + `Motion`, HTML modül kayıt defterinin `ModuleRegistry.kt` karşılığı, 5 hedefli kabuk ve `MoreScreen` hub'ı eklendi. Yeni `DesignSystemTest` 8 test; tam paket **213 test / 0 failure / 0 error / 8 skipped**. **Kabul revizyonu (2026-12-08):** Faz 3 kabulü kod + JVM/Robolectric kanıtıyla tamamlanmış sayılır; ekran görüntüsü karşılaştırması ve TalkBack taraması Faz 13 release kabulüne devredilmiştir (orada zaten zorunlu madde). Cihazda yapılmamış testler yapılmış sayılmaz. → **Denetim sonucu: KABUL EDİLEBİLİR**; CI `947703a` üzerinde tüm işler yeşil.

### Faz 4 — Ana sayfa ve keşfet
**Öncelik:** Yüksek.

Kaynak HTML:
- `src/modules/home/HomeSection.tsx`, `dashboard.ts`
- `src/modules/discover/DiscoverSection.tsx`, `state.ts`
- `src/app/displayed-items.ts`, `list-counts.ts`, `stock-stats.ts`

Android hedef:
- `ui/screens/HomeScreen.kt`, `ui/screens/DiscoverScreen.kt`
- `ui/screens/home/HomeViewModel.kt`, `ui/screens/discover/DiscoverViewModel.kt`
- `domain/profile/HomeDashboard.kt`, `domain/usecase/GetHomeDashboardUseCase.kt`

İşler:
- [x] **A4 devri (ilk iş): kütüphane sıralama sözleşmesi + `SavedItemEntity` şema kararı** — `domain/library/LibrarySort.kt` (2026-12-08).

  Sözleşme (`LibrarySort`, varsayılan `RECENT`):

  | Seçenek | Etiket | Birincil anahtar | HTML karşılığı |
  |---|---|---|---|
  | `RECENT` (varsayılan) | Son etkinlik | `activityAtMs` azalan | HTML'de yok; A4 zaman damgalarının en yenisi |
  | `ADDED` | Eklenme (yeni) | `addedAtMs` azalan | liste sekmesi `recent` (`addedAt`) |
  | `TITLE` | Başlık (A-Z) | başlık artan, TR collation | `title` (`localeCompare tr`) |
  | `RATING` | Puan | `voteAverage` azalan | `rating` (`vote_average`) |

  Kurallar:
  - Eksik zaman/puan değeri listenin sonuna düşer; uydurma değer yok.
  - Eşitlikte sıra deterministik: başlık → `mediaType` → `mediaId`.
  - `UPCOMING` listesi seçimi yok sayar; yayın tarihine göre artan kalır (HTML ile aynı) ve ekranda bu not gösterilir.
  - `addedAtMs` = payload `addedAt` / `added_at` / `firstAddedAt` alanlarının **en eskisi**; `updatedAt` buraya karışmaz (not güncellemesi kaydı "yeni eklendi" yapmaz).
  - `activityAtMs` = `ItemTimestamps.effectiveMs` (A4 alanlarının en yenisi, yoksa satır `updatedAt`).

  **Şema kararı: değişiklik YOK (DB v2 kalır).** Gerekçe: kütüphane listesi zaten her satır için `SavedItemEntity.toMediaUi` ile tek geçişte payload'ı ayrıştırıyor; zaman damgaları aynı geçişte okunuyor. İndeksli kolon eklemek v2→v3 migration, `payloadJson` içinden geri doldurma ve `MigrationTestHelper` testi gerektirir; mevcut kütüphane boyutlarında ölçülebilir kazanç yok, veri riski var. Migration yazılmadı çünkü şema değişmedi.
  **Yeniden değerlendirme tetiği:** kütüphane > 5.000 kayıt, sıralama p95 > 16 ms (referans cihaz) veya sıralamanın SQL içinde/paging ile yapılması gerekirse `addedAtMs`/`activityAtMs` INTEGER kolonları + `(profileId, activityAtMs)` indeksi eklenir; migration 2→3 ve `MigrationTestHelper` veri korunumu testi zorunlu olur.
  **UI:** `LibraryScreen` "Sırala" satırı (`library_sort_row`), seçim ekran durumunda tutulur; `filterLibrary` varsayılan sırası `LibrarySort.DEFAULT` üzerinden üretilir.
  **Testler:** `LibrarySortTest` (7 test: varsayılan, null sonda, TR collation, eşitlik kırıcıları, girdi mutasyonsuzluğu) ve `ItemTimestampsTest.addedTime*` (2 test).
  **Denetim sonucu: KABUL EDİLEBİLİR** (2026-12-08, CI `bfb9371` yeşil). Cihazda sıralama pill'leri NOT VIEWED; Faz 13 cihaz turunda kontrol edilir.
- [x] Selamlama, aktif profil, toplam/film/dizi/izlenen/izlenecek/izleniyor sayaçları — `domain/profile/HomeDashboard.kt` (2026-12-08).
- [x] Kişisel ortalama puan ve tahmini izleme süresi — aynı dosya, HTML `dashboard.ts` kuralları.
- [x] Devam eden dizi + bölüm ilerlemesi + tek dokunuş +1 bölüm. → Raf/etiket, **+1 bölüm yazma yolu** ve **kaydetme yolunda bölüm toplamı** hazır (2026-12-09); sezon devri ve sırasız işaret kuralı Faz 6'da. Ayrıntı: "Faz 4 dilim 2" ve "Faz 4 dilim 3".
- [x] Son eklenenler ve son aktiviteler zaman çizelgesi. → "Son eklenenler" rafı `addedAt` sırasıyla; "Son aktiviteler" listesi etkinliğe göre hazır (2026-12-09). Ayrıntı: "Faz 4 dilim 4".
- [ ] Sana Özel rafı ve genel keşif rafları. → Faz 5 öneri motoru verisine bağlı.
- [ ] Mood/genre/provider filtreleri ve filtre sıfırlama. → **Tür filtresi ve sıfırlama hazır** (2026-12-09, "Faz 4 dilim 6"); mood Faz 5 zevk motorunun tercih alanı, sağlayıcı (provider) filtresi TMDB watch-provider verisi gerektirir.
- [ ] Pagination, loading skeleton, offline, empty, retry. → Keşfet kataloğunda **saydalama** hazır (sonraki sayfa, alt yükleme göstergesi); iskelet yükleme, çevrimdışı/boş/tekrar dene durumları zaten `CatalogLoadState` ile karşılanıyor. Ayrıntı: "Faz 4 dilim 5".
- [x] Kütüphanedeki içeriklerin keşifte tekrar önerilmemesi. → "Listemdekileri Gizle" toggle'ı var (varsayılan kapalı, HTML `filterHiddenUserRegisteredItems`). Kutucuk yalnız `popular`/`top_rated`/`gems` listelerinde görünür ve yalnız orada uygulanır, tercih profilde saklanır, gizleme sonrası sayfa 20'ye tamamlanır. "Gizli Cevherler" (gems) listesi 2026-12-10'da eklendi (P1-7). Ayrıntı: "Faz 4 dilim 7".

**Faz 4 dilim 1 — Ana Sayfa panosu (2026-12-08):** `buildHomeDashboard(items, limit)` HTML `dashboard.ts` `buildHomeDashboard` karşılığıdır.
- Sayaçlar: toplam, film, dizi, izliyorum, sırada, izledim, puanlı kayıt sayısı.
- Ortalama puan: yalnız `personalRating > 0` kayıtlardan, tek ondalığa yuvarlanır; puan yoksa `null` gösterilmez.
- Tahmini izleme süresi: film → `runtime`, yoksa 110 dk; dizi → izlenen bölüm × 45 dk.
- "Devam edenler" rafı etkinliğe göre (`LibrarySort.RECENT`), "Son eklenenler" rafı eklenme tarihine göre (`LibrarySort.ADDED`) sıralanır ve 8 kayıtla sınırlanır (HTML `DEFAULT_LIMIT`).
- Bilinçli sapmalar, gerekçeleriyle: (1) HTML `episode_run_time` alanını okur; `MediaUi` bu alanı taşımadığı için dizi süresi 45 dk sabitiyle hesaplanır. (2) Sayaçlar HTML gibi ham listeyi sayar; gizlenen/ilgilenilmeyen kayıtlar da sayılır. (3) +1 bölüm ve zaman çizelgesi bu dilimde yok.
- Testler: `HomeDashboardTest` 7 test (tür/durum sayaçları, ortalama puan yuvarlama, süre varsayılanları, raf sırası ve limit, boş kütüphane). UI: iki sayaç satırı + `home_summary` özet satırı.
- Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 2 — +1 bölüm yazma yolu (2026-12-09):**
- Veri denetimi: Android bugün `number_of_episodes` ve `season_episode_counts` **yazmıyor** (`toLibraryPayload`, `TmdbDetailsDto`); `season_episode_counts` hiçbir fixture'da dolu değil. Bu yüzden dilim **sezon devri olmadan** daraltıldı.
- `domain/series/EpisodeProgress.kt`: `advanceTvEpisode` aktif sezonun sayacını +1 artırır; `number_of_episodes` biliniyorsa toplamı kapaklar ve `reachedEnd` döner. Film ve kapaktaki tekrar için değişiklik yok.
- `MediaUi`: `watched_episodes` işaretleri okunur. Yazmada yalnız o sezonun işaretleri güncellenir; alan yoksa **yaratılmaz**.
- `CinethosLocalRepository.advanceEpisode`: yalnız `season_progress`, `episodes_watched`, `current_season`, `status`, `watchedAt`, `updatedAt` ve gerekiyorsa `completedAt` alanlarına yazar. Puan, `addedAt` ve bilinmeyen payload alanları korunur. Şema değişmedi (DB v2).
- `LibraryActionList`: kayıtlı dizide "+1 bölüm" (`action_advance_episode`); `CinethosApp` yazmayı başlatır ve sonucu snackbar ile bildirir. İyimser katman yok: raf Room yayınıyla yenilenir.
- Bilinçli sınırlar: (1) sezon devri yok; (2) sırasız işaretlerde "ilk izlenmemiş bölüm" seçilmez, sayaç+1 yazılır; (3) Android kayıtlarında toplam bölüm bilinmediği için `completed` yalnız toplamı olan kayıtlarda oluşur. Üçü de Faz 6 sezon izleyicisine bağlı.
- Testler: `EpisodeProgressTest` 9 (JVM), `EpisodeProgressRepositoryTest` 7 (Room/Robolectric, backup export dahil), `EpisodeAdvanceUiTest` 3 (Compose). Tam paket **256 test / 0 hata / 8 atlandı**.
- Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 3 — kaydetme yolunda bölüm toplamı (2026-12-09):**
- Sorun: TMDB liste yanıtlarında (`search/multi`, `discover/tv`) `number_of_episodes` yoktur; yalnız detay yanıtı taşır. Android kayıtları bu alanı yazmadığı için +1 bölüm kapaksız çalışıyordu.
- `TmdbDetailsDto` + `MediaDetails` + `TmdbMapper.details`: `number_of_episodes` alanı eklendi; 0 ve negatif değer `null` sayılır.
- `TmdbCatalogGateway.addToLibrary`: dizi kaydında, değer yoksa detay yanıtı bir kez okunur (`withTmdbEpisodeCount`). Ağ hatası kaydı engellemez; öğe değişmeden yazılır. Film ve değeri zaten bilinen kayıt için ek istek yapılmaz.
- `toLibraryPayload`: `number_of_episodes` yalnız biliniyorsa yazılır; bilinmiyorsa alan eklenmez ve yedek biçimi değişmez. `SavedItemEntity.toMediaUi` alanı geri okur.
- Böylece Android'de eklenen dizi de son bölümde `completed` olur. Kapsam dışı: `season_episode_counts`, sezon devri ve sırasız işaret kuralı (Faz 6).
- Testler: `SeriesEpisodeCountSaveTest` 6 (payload yaz/oku, bilinmeyen toplam, detay araması, film/bilinen toplamı atlama, hata toleransı, Room'da son bölümde tamamlanma). Tam paket **262 test / 0 hata / 8 atlandı**.
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 4 — Ana Sayfa "Son aktiviteler" (2026-12-09):**
- HTML `dashboard.ts` `recentActivity`: tüm kayıtlar, en yeni etkileşim (A4 etkinlik zamanı) önce, `limit` ile sınırlı. Android `HomeDashboard.recentActivity` aynı kuralı `LibrarySort.RECENT` ile uygular; gizleme/ilgilenmeme kaydı silmez, listede kalır.
- Etkinlik zamanı `activityAtMs` (`ItemTimestamps.effectiveMs`): `completedAt → watchedAt → ratedAt → addedAt/firstAddedAt → updatedAt`. Not düzenlemesi tek başına en yeni etkinlik sayılmaz.
- `HomeScreen`: "Son aktiviteler" başlığı (`home_recent_activity` etiketi) ve satırlar; satırda başlık, yıl/tür/TMDB puanı, izleme durumu ve `dd.MM.yyyy` tarih. Tarih yoksa gösterilmez; uydurma değer yok.
- Bilinçli sapma: HTML tarihi `d MMM yyyy` ("9 Ara 2026") biçiminde gösterir; Android `dd.MM.yyyy` kullanır. Aynı günü gösterir, yerel ayar verisine bağlı kırılgan testten kaçınır.
- Testler: `HomeDashboardTest` +3 (etkinlik sırası/limit, saat dilimli tarih, boş tarih) → 10 test; `HomeActivityUiTest` 1 (Compose: bölüm ve satır sırası). Tam paket **266 test / 0 hata / 8 atlandı**.
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 5 — keşfet kataloğunda sayfalama (2026-12-09):**
- HTML `state.ts` `catalogPage`/`catalogTotalPages`/`loadingMore` karşılığı; Android katalog listesi tek sayfada kalıyordu.
- `CatalogGateway`: yeni `discoverPage(type, filter, page)` ve `discoverAllPage(filter, page)` metotları. Varsayılan gövde sayfa 1'i mevcut metoda devreder, sonraki sayfada `Empty` döner; böylece sayfalamayan ağ geçidi (test sahteleri, yapılandırılmamış katalog) sonsuz istek üretmez.
- `TmdbCatalogGateway`: iki metot gerçek TMDB sayfasını okur; "Tümü" filtresinde film ve dizi sayfaları aynı numarayla birleşir, `hasMore` iki listenin `totalPages` değerinden gelir.
- `DiscoverScreen`: ilk sayfa yüklendiğinde satırlar saklanır; ızgara sona yaklaşınca sonraki sayfa istenir ve `appendCatalogPage` ile eklenir (aynı `key` iki kez görünmez). Sayfa hatası/boşluğu satırları silmez, sayfalamayı durdurur. Alt yükleme göstergesi `MediaPosterGrid.loadingMore` ile gösterilir. Filtre, tür veya profil kapsamı değişince birikim sıfırlanır; detay ekranından dönüş birikimi korur.
- Testler: `CatalogPagingTest` 4 (ekleme sırası/tekrar, boş sayfa, sayfa 1 devri, sayfalamayan ağ geçidinde durma).
- Şema değişmedi. Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 6 — keşfet tür filtresi ve sıfırlama (2026-12-09):**
- HTML `matchesSelectedGenre` gibi istemci tarafında çalışır: ek TMDB isteği yok, yüklenen satırların `genre_ids` alanı kullanılır.
- `domain/catalog/TmdbGenres.kt`: film ve dizi tür kimliklerinin Türkçe adları. Bilinmeyen kimlik listelenmez.
- `filterCatalogByGenre(items, genreId)`: `null` tüm kayıtları döndürür; kimlik `genre_ids` içinde aranır.
- `DiscoverScreen`: katalog listesinin üstünde "Tüm türler" + yüklenen kayıtlarda görülen türler için pill'ler (`discover_genre_*`). Seçim tekrar dokunuşla veya "Tüm türler" ile sıfırlanır; tür/profil kapsamı değişince seçim temizlenir. Sayaç görünen kayıt sayısını gösterir.
- Testler: `GenreFilterTest` 4 (null tür, eşleşme, bilinmeyen tür, etiketler).
- Bilinçli sınırlar: tür listesi yüklü kayıtlardan türetilir (HTML `genresMap` tüm kataloğu bilir); mood ve sağlayıcı filtresi bu dilimde yok.
- Şema değişmedi. Cihazda NOT VIEWED (emülatör yok, Faz 13).

**Faz 4 dilim 7 — "Listemdekileri Gizle" (2026-12-09, denetim düzeltmesi):**
- HTML `HIDE_LISTED_CATEGORIES = ['trending','top-rated','gems']`: kutucuk yalnız bu listelerde görünür ve gizleme yalnız orada uygulanır. Android karşılığı `HideListedCatalogFilterIds = {"popular", "top_rated", "gems"}` (`isHideListedAvailable`).
- Önceki hata (P2-5): kutucuk gizliyken süzgeç `now_playing`, `upcoming`, `airing_today`, `on_the_air` listelerinde de çalışıyordu; kullanıcı kapatamıyordu. Artık uygulanmıyor.
- Tercih (P2-6): `DiscoverPreferencesStore` (SharedPreferences `cinethos-ui-settings`, profil bazlı anahtar). `CinethosApp` gerçek depoyu, testler `InMemoryDiscoverPreferences` kullanır. Profil veya tür değişimi tercihi sıfırlamaz.
- Sayfa tamamlama (P2-7): gizleme ızgarayı 20'nin altına düşürürse `shouldRequestMoreDiscoverPage` sonraki sayfayı ister; HTML de listeyi aynı hedefe tamamlar.
- Testler: `DiscoverHideListedTest` 5 (kutucuk kapsamı, süzgeç uygulanmaması, eksik ızgarada sonraki sayfa, dolu ızgarada istek yok, gizleme/kapalı/sayfa yokken istek yok).
- P1-7 kapanışı (2026-12-10): "Gizli Cevherler" listesi eklendi. `domain/catalog/DiscoverGems.kt` HTML `catalog-loader.ts` gems dalını taşır: `vote_average.gte=7`, `vote_count.gte=200`, `vote_count.lte=3000`, `sort_by=popularity.asc`, son 15 yıl (`primary_release_date.gte` / `first_air_date.gte`). "Tümü" kapsamında film + dizi birleşir ve `vote_average` azalan sıralanır.
- Sapma: HTML'de ayrı `trending` kategorisi var; Android "Tümü" akışı `/trending/all/week` kullanır ve ayrı `trending` filtresi sunmaz. Bu dilimde yalnız `gems` eklendi.
- Testler: `GemsDiscoverTest` 7 (film/dizi parametreleri, 15 yıl kesimi, gerçek HTTP isteğinde parametreler ve `vote_count.gte` ezme, gizleme kapsamı, gerçek SharedPreferences kalıcılığı, sayfalama).
- Şema değişmedi. Cihazda NOT VIEWED (emülatör yok, Faz 13).

Kabul: HTML dashboard'un her bölümü Android'de gerçek Room/remote data ile beslenir.

### Faz 5 — Öneri motoru veri ve algoritma parity
**Öncelik:** Kritik/Yüksek; ekran tasarımından önce domain eşitliği.

Kaynak HTML:
- `src/modules/recommendations/*.ts`
- `src/core/scoring.ts`, `genre-matching.ts`, `mood-affinity.ts`, `loved-similarity.ts`, `semantic-ranking.ts`
- `src/core/actor-recommendations.ts`, `src/services/actor-recommendations-engine.ts`
- `src/core/recommendation-comparison.ts`, `src/app/catalog-loader.ts`

Android hedef:
- Mevcut `domain/recommendation/RecommendationEngineV3.kt`, `RecommendationSelector.kt`, `TasteProfileBuilder.kt`
- Yeni `CandidatePoolManager.kt`, `CandidateEnricher.kt`, `RecommendationPipeline.kt`, `RecommendationExplainer.kt`, `ActorRecommendationEngine.kt`
- `data/repository/TmdbCatalogRepository.kt`, `TmdbCatalogGateway.kt`
- `ui/screens/DiscoverScreen.kt`, `ActorRecommendationsScreen.kt`

İşler:
- [ ] HTML 15 skor ağırlığını ve feature normalization formüllerini birebir dokümante et.
- [ ] Candidate DTO cast, crew/director, keywords, collection, runtime, original language, release, vote, providers alanlarını taşısın.
- [ ] Eksik aday metadata'sı için rate-limit uyumlu enrichment ve cache.
- [ ] `lovedSim` ve diğer nötr placeholder bileşenleri gerçek veriye bağla.
- [ ] Aday havuzunu sayfalı ve tür bazlı yönet; iki sayfa sabit limitini kaldır.
- [ ] 20 sonuç hedefi, film/dizi ayrı kota, library/hidden/disliked dışlama.
- [ ] Surfaced/cooldown geçmişini kalıcılaştır; refresh tekrarlarını önle.
- [ ] Çeşitlilik/dedup ve açıklanabilir gerekçe.
- [ ] Oyuncu bazlı ayrı öneri akışı.
- [ ] Aynı fixture ile HTML ve Android skor farkı için tolerans belirle; top-N overlap, rank correlation raporu.

Kabul: Her skor girdisi dolu veya açıkça "veri kaynağı yok" durumunda; skorlar deterministik ve parity raporu mevcut.

### Faz 6 — İçerik detay, kişi, fragman ve yayın bilgileri
**Öncelik:** Yüksek.

Kaynak HTML:
- `src/components/DetailModal.tsx`, `PersonDrawer.tsx`
- `src/core/item-dates.ts`, `src/core/cinema-kunye.ts`
- `src/core/season-progress.ts`, `tv-progress.ts`
- TMDB types/API kaynakları.

Android hedef:
- `ui/screens/DetailScreen.kt`, `ui/screens/detail/DetailViewModel.kt`
- `ui/screens/detail/SeasonEpisodeSection.kt`, `PersonDetailScreen.kt`
- `core/network/TmdbDtos.kt`, `TmdbMapper.kt`, `TmdbApi.kt`
- `domain/series/SeasonProgress.kt`, `EpisodeProgress.kt`

İşler:
- [ ] Yönetmen, ekip, oyuncu filmografi ve kişi detayı.
- [ ] Fragman/video ve güvenli harici açma.
- [ ] Türkiye yayın platformları/availability; bölge ve kaynak tarihi göster.
- [ ] Koleksiyon/franchise bağlantısı.
- [ ] Sezon/bölüm listesi, watched/next episode, sezon ilerleme.
- [ ] Runtime, yayın tarihi, durum ve timezone doğruluğu.
- [ ] Benzer yapımların gerçek içerikle yüklenmesi ve liste işlemleri.
- [ ] Tüm detail alanları offline cache ile açılabilsin.

Kabul: Film ve dizi detay sayfaları HTML'deki tüm desteklenen bilgi/aksiyonları karşılar.

### Faz 7 — Profil, Sinema Kimliği ve Wrapped
**Öncelik:** Yüksek.

Kaynak HTML:
- `ProfileModal.tsx`, `ProfileStatsTab.tsx`, `IdentityView.tsx`
- `components/profile/*`, `components/charts/*`
- `components/taste/TasteProfileDashboard.tsx` ve alt bileşenleri
- `core/wrapped-summary.ts`

Android hedef:
- `ui/screens/ProfileScreen.kt`
- `ui/screens/profile/*`, `ui/screens/taste/*`
- `domain/profile/ProfileStats.kt`, `ProfileChartData.kt`, `WrappedSummary.kt`
- `domain/taste/*`

İşler:
- [ ] HTML profil sekmeleri ve alt navigasyon.
- [ ] Film/dizi, bölüm, süre, liste, puan histogramı, tamamlama ve etkinlik grafikleri.
- [ ] Favori oyuncular, yönetmen ve tür tercihleri.
- [ ] Profil kimlik kartı ve açıklanabilir kimlik.
- [ ] Metrik listesi, kategori, güven, kanıt, karşılaştırma ve gelişim.
- [ ] Profil düzenleme ve çoklu profil izolasyonu.
- [ ] Wrapped dönemi, paylaşılabilir görsel ve export.
- [ ] İstatistiklerin aynı fixture ile web/native eşitliği.

Kabul: HTML profilinin tüm kullanıcıya dönük sekmeleri Android'de mevcuttur; metrikler gerçek ve izlenebilir.

### Faz 8 — Zevk Haritası
**Öncelik:** Yüksek; ayrı modül.

Kaynak HTML:
- `src/components/TasteMapView.tsx`
- `src/modules/taste-map/TasteMapSection.tsx`
- `src/core/ring-lifecycle.ts`
- `src/core/taste/evidence-ledger.ts`, `taste-index-builder.ts`, `derived-profile-cache.ts`

Android hedef:
- `domain/taste/TasteRingLifecycle.kt`, `TasteIndexBuilder.kt`, `TasteEvidenceLedger.kt`
- `data/local/dao/TasteMapDao.kt`
- `ui/screens/taste/TasteMapScreen.kt`, `TasteRingSection.kt`, `TasteEvidenceBottomSheet.kt`

İşler:
- [ ] Ring0/1/2 lifecycle, active/archive and refresh.
- [ ] Film/dizi, tür, puan, uyum ve durum filtreleri.
- [ ] Poster wall, identity view, ring summary.
- [ ] Kanıt paneli: hangi izleme/puan/eylem hangi metriği etkiledi.
- [ ] Ring item state kalıcı ve profil kapsamlı.
- [ ] Yenileme, arşivleme, geri alma ve tekrar üretme testleri.

Kabul: HTML ring yaşam döngüsü ve içerik seti aynı fixture'da Android ile eşleşir.

### Faz 9 — İlişki Keşfi
**Öncelik:** Yüksek; ayrı modül.

Kaynak HTML:
- `RelationshipExplorer.tsx`, `RelationshipCanvas.ts`, `RelationshipListView.tsx`, `RelationshipDetailsPanel.tsx`
- `core/relationship-explorer.ts`, `relationship-semantics.ts`, `relationship-types.ts`, `relationship-wordlists.ts`
- `core/relationship-ports.ts`, `relationship-server-links.ts`, `services/relationship-cache.ts`

Android hedef:
- `domain/relationship/RelationshipEngine.kt`, `RelationshipModels.kt`, `RelationshipSemantics.kt`
- `data/local/dao/RelationshipCacheDao.kt`
- `ui/screens/relationships/RelationshipExplorerScreen.kt`, `RelationshipGraphCanvas.kt`, `RelationshipListScreen.kt`, `RelationshipDetailSheet.kt`

İşler:
- [ ] Node/edge veri modeli ve graph üretim kuralları.
- [ ] Semantic, mood, genre, cast, director, franchise ve contrast edges.
- [ ] Skor, confidence, provenance/evidence.
- [ ] Canvas pan/zoom ve node selection.
- [ ] Grafik için erişilebilir list view alternatifi.
- [ ] Cache version, invalidation, incremental rebuild.
- [ ] HTML/native graph fixture eşitliği.

Kabul: Seçili içerikten ilişkiler, nedenleri ve kanıtları görülebilir; ekran performanslı ve erişilebilir.

### Faz 10 — Seriler, Evrenler ve yayın takvimi
**Öncelik:** Orta/Yüksek.

Kaynak HTML:
- `src/modules/series/SeriesSection.tsx`
- `src/components/UniversesHub.tsx`, `UniversesView.tsx`, `SeriesRecommendationsSection.tsx`
- `src/components/SeasonCalendarSection.tsx`
- `src/core/series-types.ts`, `series-tv-seeds.ts`, `season-progress.ts`
- `src/services/series-service.ts`, `series-wikidata-validator.ts`, `tvdb-service.ts`

Android hedef:
- `domain/series/*`, `data/repository/SeriesCatalogRepository.kt`
- `ui/screens/series/SeriesScreen.kt`, `UniversesScreen.kt`, `UniverseDetailScreen.kt`
- `ui/screens/calendar/SeasonCalendarScreen.kt`
- `data/remote/tvdb/TvdbApi.kt`

İşler:
- [ ] Evren/seri katalog kaynağı ve güven puanı.
- [ ] Kullanıcının izlediği, eksik ve sıradaki parçalar.
- [ ] İzleme sırası (release/chronological/custom) ve açıklama.
- [ ] Tamamlanma yüzdesi ve seri önerileri.
- [ ] TVDB/Wikidata/TMDB kaynak uyuşmazlığı ve insan doğrulama.
- [ ] Sezon prömiyerleri ve yayın takvimi.

Kabul: Kaynağı belirsiz franchise eşleşmesi otomatik kesin bilgi olarak sunulmaz.

### Faz 11 — İşlem Merkezi ve içerik zekâsı
**Öncelik:** Orta.

Kaynak HTML:
- `src/modules/operations/OperationsSection.tsx`, `task-actions.ts`
- `src/modules/background/*`
- `src/modules/content/*`
- `src/components/StockHealthPanel.tsx`
- `src/services/operations-api.ts`, `stock-health-service.ts`

Android hedef:
- `domain/operations/*`, `domain/content/*`
- `data/local/dao/BackgroundTaskDao.kt`
- `ui/screens/operations/OperationsScreen.kt`, `StockHealthPanel.kt`
- `WorkManager` worker sınıfları

İşler:
- [ ] İş kuyruğu, durum, başlangıç/sonuç, hata açıklaması.
- [ ] Retry/cancel, idempotency, exponential backoff.
- [ ] İçerik metadata ve semantic processing.
- [ ] Katalog stok sayıları, stale data, eksik poster/metadata.
- [ ] Uygulama kapanıp açıldığında görev durumu korunur.
- [ ] Ağ/pil koşullarına göre iş zamanlama.

Kabul: Kullanıcı arka plan işinin ne yaptığını ve sonucunu görür; başarısız görev güvenle yeniden denenebilir.

### Faz 12 — Yedekleme, bulut ve GitHub senkronizasyonu
**Öncelik:** Veri güvenliği kritik; bulut özellikleri opsiyonel.

Kaynak HTML:
- `src/components/BackupRestorePanel.tsx`, `ProfileBackupTab.tsx`, `ProfileGitHubSyncSection.tsx`
- `src/app/profile-backup.ts`, `backup-preview.ts`, `server-sync.ts`
- `src/cloud/*`, `src/server/github-*.ts`, `src/server/github-sync/*`
- `src/services/auto-backup-service.ts`, `offline-queue.ts`
- `src/server/sqlite-archive.ts`, `archive-integrity.ts`

Android hedef:
- Mevcut `data/local/backup/*`, `ui/screens/BackupScreen.kt`
- `data/remote/cloud/*`, `domain/usecase/SyncWithGitHubUseCase.kt`
- `ui/screens/settings/CloudAccountScreen.kt`, `GitHubSyncScreen.kt`
- `domain/operations/AutoBackupWorker.kt`

İşler:
- [ ] JSON v1–v4 ve SAF akışı tam test.
- [ ] CSV/XLSX/SQLite export kapsamı ve güvenlik kararı.
- [ ] GitHub inspect/pull/push/reconcile semantiği (Supabase ilk sürümünün önkoşulu değildir).
- [ ] Supabase opsiyonel hesap ve session.
- [ ] Outbox/queue ve offline retry.
- [ ] Conflict preview, tombstone, last-write policy ve rollback.
- [ ] Token secure storage; log/redaction; revoke/logout.
- [ ] Otomatik yedekleme için kullanıcı onayı ve koşul ayarları.

#### Faz 12-S — Supabase e-posta hesabı ve profil yedeği (ilk sürüm)

**Kapsam ve kararlar**
- Supabase hesabı ve uygulama profili **zorunlu değildir**. İlk açılışta kayıt/giriş ekranı gösterilmez; oturumsuz kullanıcı ana sayfa, keşfet, katalog, arama ve içerik detaylarını görüntüleyebilir.
- Kişisel veri oluşturan/değiştiren işlemler (izleme listesine ekleme, izleniyor/izlendi işaretleme, puan verme, gizleme/ilgilenmiyorum, favori kişi ve benzeri profil sinyalleri) için profil/hesap gerekir. Oturum yoksa kullanıcı işlem anında açıklayıcı bir kayıt/giriş akışına yönlendirilir; giriş/kayıt tamamlanınca başlatmak istediği işlem kaybolmadan devam ettirilir.
- Room tek yerel doğruluk kaynağıdır. Supabase hesabı açmayan kullanıcı katalog deneyimini sürdürebilir; Supabase yalnızca hesap ve isteğe bağlı bulut yedeği/veri senkronizasyonu katmanıdır.
- İlk sürümde buluta yükleme kullanıcı tarafından başlatılır ve kullanıcı onayına tabidir. Sürekli/arka plan otomatik senkronizasyon, outbox ve çok cihazlı anlık çatışma çözümü bu ilk kapsamın dışındadır.
- Profil kimliği yedeğin hangi yerel profile ait olduğunu belirleyen anahtardır; kimlik doğrulama veya gizli parola değildir. Bulut satırının sahipliği her zaman doğrulanmış auth.uid() ile belirlenir.
- Var olan supabase/schema.sql içindeki cloud_records, web sürümünün kayıt-bazlı senkronizasyon şemasıdır. Android'in JSON profil yedeği akışı için bu tabloyu doğrudan kullanma veya mevcut web akışını değiştirme. Native için ayrı, eklemeli bir profile_backups tablosu/migration tasarla; web tablosu ve politikaları bozulmamalıdır.
- Mevcut HTML CLOUD_SETUP.md otomatik/debounce tabanlı web sync anlatır; bu davranış native ilk sürüme otomatik olarak taşınmayacaktır.

**Adım 1 — Supabase veritabanı ve güvenlik**
- [ ] supabase/migrations/ altında native profil yedeği için SQL migration ekle (mevcut schema.sql dosyasını ezme). Önerilen kayıt: user_id uuid, profile_id text, backup_json jsonb, schema_version, updated_at, isteğe bağlı device_id; benzersiz anahtar (user_id, profile_id).
- [ ] user_id değerini istemciden güvenilir kabul etme; insert/update sırasında oturumun auth.uid() değeriyle eşleşmesini zorunlu kıl.
- [ ] RLS'i enable + force et; yalnızca authenticated rolüne kendi satırında SELECT/INSERT/UPDATE/DELETE izni ver. anon erişimini kapat. Politika ve constraint testleri ekle.
- [ ] JSON boyutu/şema sürümü, profil sahipliği, yedek yok durumu ve güncelleme zamanı için doğrulama/limitleri belirle.
- [ ] service_role / sb_secret_ anahtarını Android'e, BuildConfig'e, repoya veya loglara hiçbir koşulda koyma. Yalnızca Project URL ve publishable key istemci yapılandırması olabilir; RLS zorunludur.

**Adım 2 — E-posta/şifre kimlik doğrulama**
- [ ] Android için Supabase Auth adaptörünü seç ve Gradle/Kotlin sürümleriyle uyumluluğunu doğrula; Auth API'lerini repository arkasında tut.
- [ ] Kayıt, e-posta doğrulama, giriş, çıkış, oturum yenileme ve şifre sıfırlama akışlarını uygula.
- [ ] Supabase session/token verisini Android güvenli depolamasında sakla; parolayı kalıcı olarak saklama. Token'ları loglama; logout'ta oturumu temizle.
- [ ] Uygulama deep link/redirect dönüşünü ve Supabase Auth URL yapılandırmasını tanımla; e-posta doğrulaması ve şifre sıfırlama gerçek cihazda test edilir.
- [ ] Uygulama ilk açılışında ve salt-okunur gezinme akışlarında kayıt/giriş zorunluluğu bulunmadığını test et.
- [ ] Profil gerektiren her mutasyon aksiyonunda oturum kontrolü yap; oturum yoksa işlem bağlamını koruyarak kayıt/giriş ekranına yönlendir ve başarılı girişten sonra bekleyen işlemi güvenli biçimde devam ettir.
- [ ] Kayıt/giriş iptal edilirse kullanıcıyı geldiği ekrana döndür; salt-okunur gezinme ve katalog deneyimi kesintisiz sürsün.
- [ ] Oturum expired/offline/hatalı parola/e-posta doğrulanmamış durumları için anlaşılır UI ve test ekle.
- [ ] Supabase hesabı ile yerel Cinethos profili ilişkisini açıkça göster; hesap değişimi yanlış profile yedek yazmamalı.

**Adım 3 — İsteğe bağlı profil yedeği ve Excel dışa aktarma**
- [ ] Mevcut CinethosBackupCodec / BackupGateway doğrulama hattını yeniden kullan; buluta gönderilen makine-içi yedek için mevcut kanonik veri sözleşmesini koru.
- [ ] Buluta yedek yükleme zorunlu olmasın; yalnızca oturum açmış kullanıcı açıkça **Şimdi buluta yedekle** dediğinde ve gerekli bilgilendirmeyi gördüğünde çalışsın.
- [ ] Yedek yüklemede doğrulanmış auth.uid() ile aktif yerel profil kimliğini ilişkilendir; işlem sonunda son başarılı yedek zamanını ve profil bilgisini göster.
- [ ] Kullanıcıya sunulan profil yedeği indirme/dışa aktarma formatı **yalnızca Excel (.xlsx)** olsun. JSON yedeği kullanıcıya indirilebilir dosya seçeneği olarak sunulmasın.
- [ ] Daha önce oluşturulan Cinethos Excel yedek şablonunu/çalışma kitabını yeniden kullan; mevcut özet sayfası ve profil listeleri/sayfaları, içerik türü etiketleri ve poster yerleşimini koru. Şablonun güncel kod karşılığını ve kolon eşlemesini uygulama öncesi doğrula.
- [ ] Excel dışa aktarmada kişisel verilerin hangi alanlarının dosyaya yazıldığı kullanıcıya açıklansın; paylaşım öncesi hassas alanlar ve dosya metadata'sı gözden geçirilsin.
- [ ] Buluttan uygulama içine geri yükleme, Excel dosyası indirme ile karıştırılmasın: varsa bu işlem ayrı, açıkça adlandırılmış bir **Uygulama profiline geri yükle** akışı olsun; JSON yalnızca dahili taşıma/işleme formatı olabilir ve mevcut Preview + MERGE / REPLACE_ALL onayını kullanır.
- [ ] Uygulama profiline geri yüklemede REPLACE_ALL öncesi yerel emniyet snapshot'ı al; başarısız importta Room transaction/rollback ile yerel veriyi koru.
- [ ] Bulut yedeği bulunamadı, eski/yeni şema, bozuk payload, timeout, 401/403, kota/limit ve yarıda kesilen işlem senaryolarını ele al.
- [ ] İki ayrı test hesabıyla RLS izolasyonu; aynı hesapla ikinci cihazda geri yükleme; upload→download round-trip; Excel dosyasının açılabilirliği/kolon bütünlüğü ve çevrimdışı kullanım testleri.
- [ ] Ayarlar/Yedekleme ekranında hesap durumu, giriş/çıkış, isteğe bağlı buluta yükleme, Excel indir, son başarılı bulut yedeği ve hata durumu gösterilsin.

**Yapılandırma ve canlı kurulum**
- [ ] Supabase Project URL ve publishable key'i local.properties/Gradle property veya CI environment üzerinden al; kaynak dosyaya değer gömme. Bu iki değer public istemci yapılandırmasıdır, ancak admin secret değildir.
- [ ] Supabase Dashboard'da Email provider, Confirm email, Site URL ve Android redirect/deep-link ayarlarını yapılandır.
- [ ] SQL migration'ı Supabase SQL Editor/CLI ile kullanıcı tarafından uygulanabilir şekilde belgeleyip çalıştırma sonrası tablo/RLS doğrulaması yap.
- [ ] Gerçek proje üzerinde kayıt-doğrulama-giriş-şifre sıfırlama, iki hesap arası veri izolasyonu ve iki cihazlı yedekleme/geri yükleme testlerini raporla.

**İlk sürüm dışında (sonraki faz):** otomatik/WorkManager sync, sürekli iki yönlü senkronizasyon, kayıt-bazlı merge, conflict resolution UI, tombstone/outbox ve GitHub bulut yedeğini kaldırma. Bunlar ancak manuel yedekleme güvenilirliği doğrulandıktan ve ayrıca onaylandıktan sonra ele alınır.

Kabul: Supabase hesabı olmayan kullanıcı kayıt/giriş engeli görmeden katalogda gezinir ve detayları inceler. Kişisel bir işlem başlatınca kayıt/giriş istenir; iptal ederse gezinmeye devam eder. Bulut hesabı ve yükleme isteğe bağlıdır; kullanıcıya indirilen profil yedeği yalnızca XLSX'tir. Dahili uygulama geri yüklemesi varsa ayrı ve onaylı akıştır; bulut işlemi hiçbir koşulda yerel veriyi sessizce ezmez.

#### Faz 12-S ek gereksinimleri — Misafir gezinme, işlem anında kimlik ve veri kullanımı

**Misafir / oturumsuz deneyim**
- [ ] İlk açılışta zorunlu onboarding, e-posta, parola veya profil ID ekranı gösterme.
- [ ] Giriş yapmadan ana sayfa, keşfet, katalog, arama, filtreleme ve içerik detayları salt-okunur olarak kullanılabilsin.
- [ ] Profil gerektiren aksiyonları tek bir merkezi RequireProfile/RequireAuth politikasıyla koru; her ekranda farklı/atlanan kontrol yazma.
- [ ] Kayıt/giriş ekranı, hangi özelliğin neden profil istediğini açıklasın; kullanıcıya geri dönme/iptal seçeneği ver.
- [ ] Kullanıcı işlem niyeti (ör. puan vermek istediği içerik ve seçtiği puan) doğrulama sırasında korunmalı; başarılı kayıt/giriş sonrası tekrar aynı ekrana ve işleme dönmeli.
- [ ] Guest durumda kişisel liste/puan/gizleme işlemlerinin kalıcı olarak yazılmasına izin verme. Geçici taslak tutulacaksa açıkça geçici olduğu belirtilsin ve hesap oluşturma sonrası aktarım için ayrıca test edilsin.
- [ ] Deep link, uygulama yeniden başlatma ve oturum süresi dolması durumlarında yönlendirme döngüsü veya kayıp işlem oluşmadığını doğrula.

**Kullanıcı verisi, karşılaştırma ve gizlilik**
- [ ] İzlenen içerikler, puanlar, izleme listeleri, gizleme/ilgisizlik tercihleri ve favori kişiler ileride toplu istatistik, kullanıcılar arası benzerlik/karşılaştırma ve öneri kalitesi için kullanılabilecek veri alanları olarak modellenmeli.
- [ ] Bu amaçla veri toplama/kullanma, salt kayıt olmanın örtük sonucu sayılmamalı. Kullanıcıya anlaşılır gizlilik açıklaması ve ayrı, açık, geri alınabilir analiz/karşılaştırma izni sunulmalı; izin vermeyen kullanıcı temel kişisel özellikleri kullanabilmeli.
- [ ] Hesap kimliği, e-posta ve doğrudan tanımlayıcılar analitik karşılaştırma veri setine dahil edilmemeli. Analiz mümkün olduğunca pseudonymous/aggregated verilerle yapılmalı; yeniden kimliklendirme riskleri değerlendirilmelidir.
- [ ] Amaç, veri kategorileri, saklama süresi, silme/izin geri çekme süreci ve kullanıcı verisi dışa aktarma/silme hakları belgelenmeli; KVKK ve uygulanabilir veri koruma yükümlülükleri için yayın öncesi inceleme yapılmalı.
- [ ] İzin durumu, sürüm/tarih ve amaç kapsamı kaydedilmeli; izin geri çekildiğinde gelecekteki analitik kullanımı durdurulmalı ve ilgili veri yaşam döngüsü uygulanmalı.
- [ ] Karşılaştırma özellikleri yeterli örneklem oluşmadan kullanıcıya kesin/yanıltıcı sıralama veya hassas çıkarım sunmamalı.

**Excel yedek kabul testleri**
- [ ] Excel çıktısı daha önceki çalışma kitabıyla kolon/sayfa uyumunu korur ve Excel/LibreOffice'te açılır.
- [ ] Film/dizi ayrımı, listeler, puanlar, tarih alanları ve varsa poster görselleri doğru aktarılır.
- [ ] Büyük kütüphane, boş profil, Türkçe karakterler, eksik poster ve bozuk/eksik metadata senaryoları test edilir.
- [ ] XLSX üretimi bulut hesabı gerektirmeyen yerel dışa aktarma olarak da çalışır; kullanıcı kendi verisini dışa aktarmak için Supabase'e giriş yapmak zorunda kalmaz.





### APK güncelleme ve kurulum uyumluluğu (release bloklayıcı)

**Amaç:** Yeni APK, cihazda kurulu aynı uygulamanın üzerine kaldırma/veri kaybı olmadan güncellenebilmeli. Her build yalnızca üretildiği için değil, önceki sürümün üzerine başarıyla kurulduğu için de kabul edilir.

İncelenecek / değiştirilecek dosyalar:
- `android/app/build.gradle.kts` (veya projedeki gerçek Gradle yapılandırma dosyası): `applicationId`, `versionCode`, `versionName`, build type ve signing config.
- `android/app/src/main/AndroidManifest.xml`: paket/manifest kimliği ve uygulama bileşeni uyumluluğu.
- `.github/workflows/android.yml` ve APK üreten diğer workflow'lar: aynı varyantın, aynı imza stratejisinin ve doğru sürüm değerlerinin üretilmesi.
- Gerekirse imza yapılandırması ve CI secret tanımları: keystore dosyası/şifresi/alias yalnızca GitHub Secrets üzerinden; hiçbir secret repo, log veya APK içine eklenmez.

İşler:
- [ ] Mevcut cihaz APK'sının ve yeni CI APK'sının `applicationId`, `versionCode`, `versionName`, build variant ve imza sertifikası SHA-256 parmak izini kaydet.
- [ ] `applicationId` değerini uygulamanın kalıcı paket kimliği olarak sabitle; normal güncellemelerde değiştirme.
- [ ] Sürümleme politikası belirle: her dağıtılacak APK'da `versionCode` kesin olarak önceki dağıtılan değerden büyük; `versionName` okunabilir ve tutarlı olsun. Paralel workflow'ların aynı kodu üretip çakışmasını önle.
- [ ] Debug/test APK dağıtımı boyunca aynı debug keystore kullanılsın; CI'da rastgele/yeniden üretilen debug anahtarıyla imza atılmasın. Debug ve release imzalarının farklı olabileceğini belgeleyip aynı kanaldaki APK'ları tutarlı imzala.
- [ ] Release için kalıcı upload/release keystore oluşturma ve güvenli saklama sürecini tanımla; mevcut kullanıcıların imzası farklıysa geçişin uygulama kaldırma gerektirebileceğini önceden belirt. Keystore kaybolursa güncelleme zincirinin bozulacağı riskini belgele.
- [ ] CI artifact'ına sürüm bilgileri ve imza sertifikası parmak izini ekle; secret değerlerini veya keystore içeriğini loglama.
- [ ] Cihaz kabul testi: önceki APK kurulu ve içinde örnek kütüphane/profil verisi varken yeni APK'yı doğrudan yükle; uygulamanın açıldığını, `versionCode` yükseldiğini ve Room/JSON kullanıcı verisinin korunduğunu doğrula.
- [ ] Negatif test: aynı/düşük `versionCode`, farklı `applicationId` ve farklı imza senaryolarını ayırt et; hata nedenini raporla. Üretim sürümünü yanlış imzayla güncellemeyi deneme.
- [ ] APK dosyasını indirme/kurma talimatına sürüm numarası, build variant ve imza kanalı bilgisini ekle.

**Kabul ölçütü:** Aynı dağıtım kanalından gelen ardışık iki APK, aynı `applicationId` ve imza sertifikasıyla, artan `versionCode` kullanarak Android cihazda mevcut uygulamanın üzerine yüklenir; uygulama verisi ve oturum/profil durumu korunur. Sadece temiz kurulum testi yeterli değildir.

### Bağımsız Ajan 1 denetimi — çapraz doğrulanmış ek bulgular

Bu alt bölüm, 4 Aralık 2026 tarihli “Cinethos — HTML → Android Native Bağımsız Denetim ve Nihai Yol Haritası” PDF raporundaki bulguların mevcut `ANDROID_NATIVE` kaynak kodu ve HTML referans commit'i (`051a746068169f27ffad69e705b6c6e2ab81c59e`) ile yeniden karşılaştırılması sonucunda eklendi. PDF'nin incelediği Android HEAD'i (`496dc20`) ile bu belgenin kaynak aldığı Android HEAD'i aynı değildir. Bu nedenle rapordaki her iddia güncel gerçek kabul edilmemiştir.

#### A1. P0 — Eski WebView/Capacitor verisinin Room'a güvenli göçü

**Çapraz kanıt:**
- HTML tarafında profil ve kullanıcı listesi depoları IndexedDB tabanlıdır: `src/services/storage-idb.ts`; aynı dosyada `ct_profile` ve `ct_user_lists` depoları tanımlıdır. Bazı depolar için localStorage geri dönüşleri de vardır.
- Android tarafında kullanıcı kayıtlarının kalıcı kaynağı Room `saved_items` / `profiles` tablolarıdır; `SavedItemEntity.payloadJson` eski/yeni alanları ham JSON olarak korur.
- Mevcut APK kimliği aynı kalsa dahi WebView IndexedDB/localStorage verisinin Room'a kendiliğinden taşındığına dair bir göç akışı bu incelemede doğrulanmadı.

**İşler:**
- [x] Eski Capacitor/WebView sürümünde hangi anahtarların IndexedDB, localStorage ve diğer WebView depolarında tutulduğunu envanterle; profil, listeler, tercihler, favori oyuncular, zevk/öneri havuzları ve zaman damgalarını ayır. — **TAMAM (2026-12-11):** HTML anahtarları `src/features/profile/profile-storage.ts` içinden çıkarıldı: `cinetrack.profiles.v1`, `cinetrack.activeProfile.v1`, `cinetrack.profile.<id>.watchlist.v1`, `cinetrack.profile.<id>.preferences.v1`, `cinetrack_fav_actors_<id>`, `cinetrack_deleted_keys_<id>`.
- [ ] Güncelleme sonrası eski WebView depolarına erişimin aynı uygulama kimliği/imza koşullarında gerçekten mümkün olup olmadığını gerçek cihazda kanıtla. Erişim garanti değilse kullanıcıya eski sürümden JSON dışa aktarma adımı sun. — **KISMİ (Round 16):** Emülatörde gerçek WebView `https://localhost` okuması, WebView yeniden oluşturma, Room'a göç ve kontrollü fixture ile paket yükseltmesi geçti (run `48901452826`, `48901452968`). Gerçek eski Capacitor APK'sı depoda/sürümlerde yok; gerçek eski APK ve fiziksel cihaz yükseltmesi hâlâ **NOT RUN**. Yedek JSON içe aktarma yolu (SAF) `docs/ANDROID_NATIVE_LEGACY_MIGRATION.md` içinde anlatıldı.
- [x] Sürüm kontrollü, idempotent bir `LegacyWebViewDataMigration` akışı tasarla: önce oku ve doğrula, sonra Room'a tek transaction/partiler halinde yaz, sayım ve checksum karşılaştır, başarıyı metadata ile işaretle. — **TAMAM (2026-12-11):** `LegacyMigrationCoordinator` + `LegacyWebStorageSnapshot`; içe aktarma mevcut `CinethosBackupRepository.importJson(MERGE)` atomik yoluyla yapılır, sonuç `legacyWebMigration.v1` metadata anahtarına yazılır.
- [x] Göç tamamlanmadan eski depoyu silme; başarısızlıkta tekrar çalıştırılabilir olmalı. Çakışma/duplicate ve silinmiş kayıt (tombstone) semantiği korunmalı. — **TAMAM (2026-12-11):** Ham döküm `files/legacy/legacy-web-storage.json` dosyasına yazılır; başarısız göç `done` olarak işaretlenmez, sonraki açılışta yeniden denenir; `deleted_keys` tombstone olarak taşınır, MERGE kullanıldığı için mevcut kayıtlar ezilmez.
- [x] Eski uygulama verisi bulunmadığında temiz kurulum akışı etkilenmemeli; kullanıcıya göç sonucu (taşınan profil/kayıt sayısı, atlanan/çakışan kayıtlar) gösterilmeli. — **TAMAM (2026-12-11, kısmi):** Göç yalnız `app_webview` verisi varsa ve native veritabanı boşsa başlar; aksi halde atlanır ve sonuç metadata'ya yazılır. Kullanıcıya ayrı bir göç sonucu ekranı eklenmedi (YARIM).

**Kabul:** Önceden kurulu WebView sürümündeki anonim test profilleri, listeler, durumlar, puanlar ve tercihler yeni native sürüme yükseltildikten sonra Room'da eksiksiz görünür; ikinci açılışta aynı kayıtlar çoğalmaz; göç kesintiye uğratılıp yeniden başlatıldığında veri kaybı oluşmaz. Göçün teknik olarak mümkün olmadığı cihaz/kurulum senaryosu açıkça belgelenir ve güvenli dışa/içe aktarma alternatifi sunulur.

#### A2. P0 — İzleme durumu ile gizle/ilgilenmiyorum tercihlerinin bağımsızlığı

**Çapraz kanıt:**
- HTML `src/core/item-effective-state.ts`, `disliked` ve `hidden` tercihlerinin kütüphane kaydını silmediğini; etkin durum önceliğinin `disliked > hidden > saved > available` olduğunu açıkça tanımlar.
- Android `data/repository/CinethosLocalRepository.kt` içindeki `setWatchStatus`, yeni izleme durumu yazarken profil tercihlerindeki `disliked` ve `hidden` anahtarlarını da kaldırır. Bu, HTML'deki bağımsız tercih semantiğiyle uyumlu değildir.

**İşler:**
- [x] `setWatchStatus` yalnızca izleme durumunu değiştirsin; `hidden` ve `disliked` tercihlerine otomatik müdahale etmesin. — **TAMAM (2026-12-05, Oturum 5):** tercih temizleyen blok kaldırıldı; güncelleme tek `dao.upsertSavedItems` yazımıyla yapılıyor.
- [x] `saveItem` (arama/keşiften kütüphaneye ekleme) ve puan verme akışları da `hidden` / `disliked` tercihlerini kendiliğinden temizlemesin. Tercih yalnızca açık kullanıcı aksiyonuyla kaldırılabilsin. — **TAMAM (Oturum 5):** `saveItem` içindeki `updateSpecialKey(..., null)` çağrısı kaldırıldı; puanlama zaten tercihlere dokunmuyordu.
- [x] İstisna/tercih kaldırma işlemleri ayrı, açık kullanıcı aksiyonları olsun. — **TAMAM (Oturum 5):** tercih yazımı yalnız `setSpecialStatus` üzerinden yapılıyor.
- [ ] HTML ile ortak fixture üzerinden durum önceliği, kütüphane üyeliği ve öneri dışlama sonuçlarını karşılaştır. — **KISMİ (Oturum 5):** P-003 ile tercih/kütüphane üyeliği karşılaştırıldı; durum önceliği ve öneri dışlaması Faz 5 kapsamında.
- [ ] `hidden` ve `disliked` durumundaki içerikte `saveItem` + `setWatchStatus` çağrılarını ayrı ayrı test et; tercihlerin korunduğunu ve içerik öneri dışlamasının sürdüğünü doğrula. — **KISMİ (Oturum 5):** `ParityP003Test` iki durumu da ve durum değişimini kapsıyor; öneri havuzu dışlaması test edilmedi (Faz 5).

**A2 tamamlanma kanıtı (2026-12-05, Oturum 5):**
- Kod: `CinethosLocalRepository.saveItem` içindeki `updateSpecialKey(profileId, mediaType, saved.mediaId, null)` çağrısı ve `setWatchStatus` içindeki hidden/disliked temizleme bloğu kaldırıldı (5 ekleme / 11 silme). `removeItem` A2 kapsamı dışında olduğu için değiştirilmedi.
- Test: `android/app/src/test/java/app/cinethos/mobile/data/repository/ParityP003Test.kt` fixture'ı `parity/p-003.json` dosyasından okur; beklenen tercihleri Android çıktısıyla karşılaştırır. Sonuç **2/2 pass**.
- Diferansiyel: eski davranış geçici olarak geri konduğunda aynı test **1 failure** (`expected:<hidden> but was:<null>`); düzeltme geri yüklenince tekrar **2/2 pass**.
- Tam Android unit paketi: **118 test / 0 failure / 0 error / 8 skipped**.
- Kalan fark: `removeItem` hâlâ hidden/disliked temizliyor (B0-18, A10); P-003'ün silme/tombstone ayağı bu nedenle test edilmedi.

**Kabul:** İzleme durumu değiştirme, arama/keşiften kaydetme veya puan verme gizle/ilgilenmiyorum tercihini otomatik kaldırmaz; tercih yalnızca açık kullanıcı aksiyonuyla kaldırılır. Tercih kaldırılmadan içerik öneri havuzuna dönmez. Kayıt silinmez ve JSON yedek round-trip sonucu değişmez.

#### A3. P0 — Aktif profil için tek doğruluk kaynağı ve tutarlı geri yükleme

**Çapraz kanıt:**
- Android `data/repository/CinethosLocalRepository.kt` aktif profil kimliğini hem SharedPreferences (`KEY_ACTIVE_PROFILE`) hem Room `document_metadata.activeProfileId` alanına yazıyor.
- Bu çift yazımın yedek geri yükleme, uygulama yeniden başlatma ve profil silme/değiştirme senaryolarında hangi kaynağın üstün olduğu açık bir sözleşmeyle tanımlanmalı. PDF'nin “restore sonrası bir depodaki değerin diğerini ezmesi” uyarısı, iki ayrı depoya yazımın doğurduğu gerçek tutarlılık riskine işaret ediyor; geri yükleme sırasındaki somut ezilme davranışı ayrıca test edilmelidir.

**İşler:**
- [x] Aktif profil için tek kanonik kaynak seç (tercihen Room/DataStore); diğer kopyayı kaldır veya yalnızca geçiş uyumluluğu için kullan. → Kanonik kaynak Room `document_metadata.activeProfileId`; `selectProfile` yalnız buraya yazar (commit `cbdafa2`).
- [x] Eski SharedPreferences değerinden yeni kaynağa tek seferlik, idempotent geçiş tanımla. → `activeProfileId()` kanonik kayıt yoksa eski değeri bir kez metadata'ya taşır (commit `cbdafa2`).
- [x] Import/restore, profil silme, aktif profil değiştirme ve process death sonrası seçim tutarlılığını test et. → `CinethosLocalRepositoryTest.activeProfileIsCanonicalInRoomAndLegacyPreferenceIsMigratedOnce`, `RealWebBackupImportTest` (MERGE kullanıcı profilini korur), `BackupStartupTest`; process death cihaz testi Faz 13'e bağlı.

**Kabul:** Aktif profil tek kaynaktan okunur; yedek geri yükleme ve yeniden başlatma sonrasında seçili profil deterministiktir, başka profilin verisi görünmez. → **KARŞILANDI (JVM/Robolectric).** Gerçek uygulama kapanma/açılma testi Faz 13 cihaz kabulünde doğrulanacak.

#### A4. P1 — Kütüphane sıralaması ve gerçek etkinlik zaman damgaları

**Çapraz kanıt:**
- HTML `src/modules/home/dashboard.ts` son etkinliği `completedAt → watchedAt → ratedAt → addedAt → firstAddedAt → updatedAt` önceliğiyle hesaplar.
- Android `CinethosDao.observeSavedItems` ve `getSavedItemsForProfile` sorguları `title COLLATE NOCASE` ile sıralıdır. Android `MediaUi` görünüm modelinde `updatedAt` var; HTML'in ayrı tamamlanma/izleme/puan/eklenme zaman damgaları görünüm modeline aktarılmıyor.
- Bu nedenle alfabetik DAO sıralaması “son eklenen/son etkinlik” olarak kullanılmamalı; ilgili ekranın sıralama sözleşmesi ayrıca uygulanmalı.

**İşler:**
- [x] HTML'deki etkinlik zaman damgası önceliğini Kotlin domain fonksiyonuna taşı. → `domain/library/ItemTimestamps.effectiveMs`; `status_changed_at`/`rating_changed_at` dahil tüm alanların en yenisi seçilir (commit `93f428b`).
- [x] `completedAt`, `watchedAt`, `ratedAt`, `addedAt`, `firstAddedAt` alanlarını payload'dan kayıpsız oku; eksik tarih için deterministik fallback uygula. → `ratedAt` ve `firstAddedAt` eklendi; alan yoksa satır `updatedAt`'i, o da yoksa `null` döner, uydurma değer üretilmez (commit `93f428b`).
- [ ] Kütüphane sıralamasını açık kullanıcı seçeneği yap (başlık, son eklenen, son etkinlik, yıl vb.); varsayılanı ürün kararına göre belirle. → **Faz 4'e ertelendi**: sıralama sözleşmesi kütüphane/home ekranlarının kullanıcıya dönük filtre setiyle birlikte ele alınacak.
- [ ] “Son eklenenler”/“Son etkinlik” başlıklarının gerçek sıralama ile tutarlı olduğunu UI testinde doğrula. → Faz 4'te sıralama seçeneğiyle birlikte.

**Kabul:** Sabit HTML fixture'ında web ve Android son etkinlik sırası aynıdır; not düzenleme `updatedAt` değeri eski bir izleme/puan etkileşimini yanlışlıkla en yeni etkinlik yapmaz. → **Domain kısmı KARŞILANDI** (`ItemTimestampsTest`, 6 test); liste sıralaması Faz 4'te.

#### A5. P1 — MediaUi/Room veri izdüşümünün öneri ve zevk motoruna hazır hale getirilmesi

**Çapraz kanıt:**
- Android `SavedItemEntity.payloadJson` ham JSON'u saklıyor; dolayısıyla PDF'deki “alanlar tamamen kayboluyor” ifadesi kalıcılık katmanı için doğru değil.
- Buna karşılık Android `ui/model/MediaUi.kt` şu anda `genreIds`, tür adları ve yalnızca oyuncu adı/karakter bilgisini UI modeline çıkarıyor. Oyuncu kimliği, ekip/yönetmen, anahtar kelimeler, koleksiyon/franchise, sezon-bölüm ilerlemesi ve ayrı etkinlik zaman damgaları bu modele aktarılmıyor.
- Bu, ham yedek verisinin korunması ile algoritmaların kullanabileceği yapılandırılmış domain verisinin mevcut olması arasındaki farktır.

**İşler:**
- [ ] UI modelini şişirmek yerine algoritmaların ihtiyaç duyduğu alanları UI'dan bağımsız `domain/model/MediaFeatures.kt` ve mapper katmanına çıkar.
- [ ] En azından genre IDs, keyword IDs/names, cast/crew person IDs ve görevleri, collection/franchise ID, episode/season progress ve etkinlik timestamp'lerini tipli hale getir.
- [ ] Alan yoksa uydurma değer üretme; null/empty ve güven seviyesi semantiğini koru.
- [ ] JSON v1–v4 round-trip ve eski payload fixture'larıyla mapper testleri ekle.

**Kabul:** HTML algoritmalarının kullandığı her sinyal Kotlin domain katmanında gerçek kaynaktan üretilebilir; eksik metadata placeholder skor üretmez; ham payload ve yedek uyumluluğu korunur.

#### A6. P1 — Android instrumented test kalıntısının düzeltilmesi

**Çapraz kanıt:**
- `android/app/src/androidTest/java/com/getcapacitor/myapp/ExampleInstrumentedTest.java` dosyası halen `com.getcapacitor.app` paket adını bekliyor.
- Android uygulamasının gerçek `applicationId` değeri `app.cinethos.mobile`. Bu nedenle test cihazda çalıştırıldığında paket adı assertion'ı başarısız olur.

**İşler:**
- [x] Testi `app.cinethos.mobile` kimliğine göre düzelt veya artık kullanılmıyorsa kaldır. → Hatalı `ExampleInstrumentedTest.java` kaldırıldı (commit `801d28f`); yerine bağlanmış bir roboto dışı test eklenmedi.
- [x] `src/test/java/com/getcapacitor/myapp/ExampleUnitTest.java` eski Capacitor paket kalıntısını kaldır veya neden tutulduğunu belgele. → Kaldırıldı (commit `801d28f`).
- [x] `res/xml/file_paths.xml` dosyasını Manifest'te bağlı bir `FileProvider` bulunmadığı için kullanım amacına göre doğrula; kullanılmıyorsa kaldır, gerekiyorsa gerçek provider bağlantısını ve kullanımını belgele. → Manifest ve kaynakta `FileProvider`/`file_paths` referansı yok; dosya kaldırıldı (commit `cbdafa2`). Yedekleme SAF `content://` URI'larıyla çalışır, provider gerekmiyor.
- [ ] En az bir gerçek emulator/device instrumented test job'u CI'a ekle; JVM/Robolectric testleriyle karıştırmadan raporla. → **Faz 13'e ertelendi**: emülatör'lü CI işi release kabulünün parçası; bu ortamda emülatör/system image yok.

**Kabul:** Instrumented test gerçek uygulama kimliğiyle cihaz/emulator üzerinde çalışır; eski Capacitor paket referansı kalmaz. Kullanılmayan `ExampleUnitTest.java` ve `file_paths.xml` kalıntıları kaldırılır veya açık teknik gerekçeyle belgelenir. → **Kalıntılar kaldırıldı; instrumented job Faz 13'te açılacak.**

#### A7. P1 — Yedek geri yüklemede emniyet snapshot'ı ve dosya doğrulaması

**Kaynak rapor önerisi; uygulama kabul testine eklenecek:** PDF, geri yükleme öncesi otomatik snapshot ve dosya imza/biçim doğrulamasının SAF MIME kontrolünden daha güçlü olmasını öneriyor. Mevcut plan JSON v1–v4 ve rollback'i kapsıyor; ancak restore öncesi snapshot'ın gerçek cihazda kanıtlanması ayrı kabul koşulu olmalı.

**İşler:**
- [ ] MERGE/REPLACE_ALL öncesi mevcut Room verisinin geri yüklenebilir snapshot'ını üret.
- [ ] JSON boyut/şema/sürüm/alan tipi ve dosya içeriğini doğrula; MIME/uzantıya tek başına güvenme.
- [ ] Import yarıda kesilirse snapshot'tan geri dönme akışını test et.

**Kabul:** Bozuk, yanlış uzantılı, desteklenmeyen sürümlü veya yarıda kesilen yedek mevcut kullanıcı verisini değiştirmez; restore öncesi snapshot'tan geri dönüş cihaz testinde doğrulanır.

#### A8. P2 — “Son eklenen” sıralama ve arşiv/duplicate/operasyon alt özellikleri

- [ ] PDF'nin işaretlediği “son eklenenler alfabetik görünüyor” bulgusu, DAO'nun alfabetik sorgusuyla tutarlı; ancak ilgili etiketi kullanan güncel ekran/çağrı yolu ayrıca izlenmeden kesin UI bug'ı sayılmayacak. A4'teki açık sıralama sözleşmesi kapsamında doğrula.
- [ ] Duplicate detection/merge, alan bazlı kayıpsız birleştirme ve kullanıcı onayıyla Android'e taşınmalı; mevcut HTML referansı `src/core/duplicate-detector.ts` ve `src/core/user-data-merge.ts`.
- [ ] HTML'deki background/offline queue, retry/backoff ve çevrimdışı durumları Android WorkManager/yerel kuyruk eşdeğeriyle ele alınmalı; yalnızca bağımlılık eklenmiş olması özellik tamamlandı anlamına gelmez.

#### Ajan 1 raporundan doğrudan kopyalanmayan / yeniden doğrulama gerektiren iddialar

- PDF'nin “Android'de HTTP istemcisi hiç yok” tespiti mevcut hedef dal için geçerli kabul edilmedi: Gradle yapılandırmasında OkHttp bağımlılığı ve TMDB yapılandırma alanları mevcut; ayrıca mevcut yol haritası katalog/TMDB işlerini ve Sana Özel akışını zaten kapsıyor. Ağ istemcisinin tüm uçtan uca işlevleri tamamladığı da buradan çıkarılamaz; endpoint, retry, cache, hata ve gerçek cihaz akışları ayrı test edilmelidir.
- PDF'nin “öneri/zevk/ilişki kodu sıfır” ve “TMDB/katalog hiç yok” genellemeleri mevcut yol haritasının daha yeni durumuyla çelişiyor. Bunlar sıfırdan var edilecek işler olarak değil, mevcut N-05/Sana Özel uygulamasının HTML algoritmalarıyla davranışsal parity denetimi olarak ele alınmalıdır.
- PDF'deki ölçüm sayıları (Kotlin satır sayısı, test sayısı, parite yüzdesi ve test tarihleri) raporun incelediği `496dc20` commit'ine aittir; güncel HEAD için yeniden ölçülmeden güncel durum göstergesi olarak kullanılmamalıdır.
- PDF'nin “roadmap dosyası depoda yok” bulgusu güncel çalışma için geçerli değildir; bu ana plan `ANDROID_NATIVE` dalında mevcuttur. Denetim, PDF'nin farklı çalışma alanı/commit bağlamında yapılmıştır.

**Öncelik sırası:** A1–A3 P0 veri/kurulum bütünlüğü; A4–A7 P1 ürün doğruluğu ve test güvenilirliği; A8 P2 kapsam genişletme. A1–A3 tamamlanmadan geniş kapsamlı algoritma portuna geçilmemelidir.

---

### Bağımsız Ajan 2 denetimi — çapraz doğrulanmış ek bulgular

Bu bölüm, Ajan 2'nin `ANDROID_NATIVE@2430885` üzerinde hazırladığı “HTML Parity Bağımsız Denetim ve Nihai Yol Haritası” raporunun güncel kaynak kodla yeniden kontrol edilen benzersiz bulgularını içerir. Bu ana belge daha sonraki bir commit'te Ajan 1 eklerini de içerdiğinden, Ajan 2'nin sayısal ölçümleri ve durum etiketleri güncel HEAD'e otomatik taşınmamıştır.

#### A9. P0 — TMDB kimlik bilgisini APK'dan çıkar

**Çapraz kanıt:**
- `android/app/build.gradle` `TMDB_API_KEY` ve `TMDB_READ_TOKEN` değerlerini `BuildConfig` sabit alanlarına yazıyor.
- `.github/workflows/android.yml` APK oluşturduktan sonra üretilen `BuildConfig.java` içinde `TMDB_API_KEY` değerinin boş olmadığını özellikle doğruluyor.
- Bu nedenle secret'ın GitHub Secrets'tan gelmesi, değerin APK'da gizli kaldığı anlamına gelmez. APK içindeki sabit değer tersine mühendislikle elde edilebilir.

**İşler:**
- [x] Üretim ve dağıtılan test APK'sı için TMDB erişimini backend proxy/BFF üzerinden yürütme seçeneğini tasarla; anahtar APK'ya konmamalı. → 2026-12-10: `BuildConfig` artık yalnız `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL` ve `TMDB_PROXY_MODE` taşır; anahtar/token alanları kaldırıldı. Karar: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`. Anahtarsız assemble + lint + test yeşil; `TmdbCredentialBoundaryTest` 4 test. Proxy uygulaması bu depoda yok; proxy modu dağıtım seçeneği olarak açık, riski ADR'de kabul edildi.
- [ ] TMDB kullanım politikası, kota, rate limit, abuse koruması ve proxy kimlik doğrulamasını belirle.
- [ ] Yerel geliştirici akışında kişisel anahtar kullanımını açıkça ayır; hiçbir anahtar log, crash raporu veya artifact metadata'sına yazılmasın.
- [ ] CI'daki BuildConfig anahtar varlığı kontrolünü kaldır; bunun yerine APK içinde anahtar bulunmadığını doğrulayan güvenlik kontrolü ekle.
- [x] .github/workflows/android.yml içinde secret yokluğunda akışın erken adımda hata verip daha sonraki canlı test adımının SKIPPED dalına hiç ulaşmaması çelişkisini gider. Derleme ve secret gerektirmeyen testler secret yokken de çalışabilmeli; yalnızca gerçek canlı TMDB testi SKIPPED olarak raporlanmalı. → **TAMAM (2026-12-13):** derleme ve genel testler anahtar istemiyor; canlı sınıf `-PtmdbLiveExclude=true` ile genel işten çıkarıldı. Anahtar yerine proxy adresi (`TMDB_PROXY_BASE_URL`) kullanılıyor.
- [x] Proxy geçişi sonrasında CI, istemci secret'ı beklememeli; canlı entegrasyon testinin PASSED / FAILED / SKIPPED sonucu ve atlama nedeni GITHUB_STEP_SUMMARY içinde açıkça gösterilmeli. → **TAMAM (2026-12-13):** `.github/workflows/android.yml` canlı adımı ve ayrı `.github/workflows/tmdb-live.yml` işi proxy durum ucunu denetler; adres yoksa `SKIPPED / NOT CONFIGURED`, doğrulanırsa `PASSED (source=live)` yazar.
- [x] Canlı test proxy üzerinden koşsun; demo ve bayat veri canlı sayılmasın. → **TAMAM (kod):** `TmdbLiveIntegrationTest` proxy modunda `/api/tmdb?path=...` sözleşmesini kullanır; `TmdbApi` `X-CineTrack-Source` başlığında `demo`/`stale-cache` görürse canlı saymaz (`TmdbProxyModeTest` 2 yeni çevrimdışı test).

**P1-8 / A1 durum ayrımı (2026-12-13):**

| Aşama | Durum |
| --- | --- |
| Proxy kodu hazır ve testli | TAMAMLANDI |
| Proxy dağıtımı (HTTPS barındırma) | YAPILMADI — adres/alan adı yok |
| Gerçek TMDB bağlantısı doğrulandı (`source=live`) | YAPILMADI — `TMDB_API_KEY` yok |
| Android istemcisi proxy'ye bağlandı | KOD HAZIR — çevrimdışı sözleşme testleri yeşil |
| Emülatörde canlı veri | NOT RUN |
| Fiziksel cihazda canlı veri | NOT RUN |

**Eski APK yükseltme:** NOT RUN — eski Capacitor APK mevcut değil.

**Yayın engeli:** `TMDB_PROXY_BASE_URL` ve sunucu `TMDB_API_KEY` sağlanmadan canlı katalog yoktur. Demo 200, sahte anahtar 401 veya atlanan test canlı kanıt sayılmaz.

**Kabul:** Dağıtılan APK'dan TMDB secret çıkarılamaz; katalog/arama/öneri özellikleri proxy üzerinden çalışır; rate limit ve hata davranışları test edilir. CI, secret yokluğunda tüm işi yanıltıcı biçimde fail etmez veya çalıştırılmamış canlı testi geçmiş gibi göstermez. Bu geçiş yapılana kadar mevcut APK yalnızca sınırlı, güvenilir test dağıtımı olarak kabul edilir.

#### A10. P0 — Silme işlemini tombstone ile atomik kaydet

**Çapraz kanıt:**
- Android'de `TombstoneEntity`, DAO tombstone okuma/yazma metotları ve öneri akışında tombstone dışlama kontrolü mevcut.
- Ancak `CinethosLocalRepository.removeItem()` yalnızca `saved_items` kaydını siliyor ve özel durum anahtarını temizliyor; tombstone eklemiyor.
- `TmdbCatalogGateway.forYou()` tombstone listesini aday dışlama kümesine ekliyor. Bu nedenle silme sırasında tombstone yazılmaması, silinen içeriğin sonraki önerilerde tekrar görünmesine yol açabilir.
- HTML `user-data-merge.ts` `deleted_keys` tombstone semantiğini iki yönlü birleştirmede kullanıyor.

**İşler:**
- [x] `removeItem` işlemini Room transaction içinde kayıt silme + `TombstoneEntity(profileId, mediaKey, deletedAt)` yazma şeklinde uygula. — **TAMAM (2026-12-05, Oturum 6):** yeni `CinethosDao.deleteSavedItemWithTombstone` (`@Transaction`) eklendi; `removeItem` bunu çağırıyor, hidden/disliked temizliği kaldırıldı (B0-18 kapandı).
- [x] `saveItem` içindeki kayıt ekleme/güncelleme ve tombstone çözme tek Room transaction'ında yürüsün. — **TAMAM (2026-12-05, Oturum 8, B0-19):** `CinethosDao.upsertSavedItemAndClearTombstone` (`@Transaction`) kaydı yazar + aynı profil/`mediaKey` tombstone'unu siler; `removeItem` zaten tek transaction (Oturum 6). Özel tercih güncellemesi A2 ile kaldırıldığı için bu adım yok.
- [x] DAO çağrılarının ortasında hata enjekte edilen testlerde kayıt, tercih ve tombstone'un kısmen yazılıp kısmen silinmediğini doğrula (rollback/atomiklik). — **TAMAM (2026-12-05, Oturum 7):** gerçek Room + SQLite trigger (`RAISE(ABORT)`) ile tombstone INSERT'i kırıldı; `RemoveItemRollbackTest` silmenin geri alındığını doğruluyor. `@Transaction` geçici kaldırıldığında test kırmızıya düşüyor.
- [x] Kullanıcı aynı içeriği bilinçli olarak yeniden eklerse tombstone'un hangi işlemde kaldırılacağını belirle. — **TAMAM (2026-12-05, Oturum 8):** `saveItem` transaction'ı içinde, gelen `mediaType:mediaId` anahtarı ve yalnız o profil için `DELETE`; HTML `addItem` → `withoutTombstone(deleted_keys, mediaKey)` ve `handleSave` → `deletedKeys[mediaKey]` silme davranışıyla aynı. Zaman damgası kuralı yok — tombstone tamamen kaldırılır; diğer anahtarlar/profiller korunur.
- [x] JSON export/import, MERGE/REPLACE_ALL ve gelecekteki GitHub sync akışlarında tombstone'ları koru. — **TAMAM (2026-12-05, Oturum 9):** `deleted_keys` profil bazlı `tombstones` tablosuna yazılıp geri okunuyor; export→import→export zincirinde profil/anahtar/`deletedAt` birebir korunuyor. MERGE'de aynı anahtar için en yeni `deletedAt` kazanıyor (HTML `reconcileUserDataDocumentsLossless`); canlı kaydı olan tombstone import sırasında düşürülüyor (HTML `normalizeProfile`). `JsonBackupTombstoneParityTest` 7/7.
- [ ] Aynı içeriğin silinmesi, yeniden eklenmesi, iki cihazda eşzamanlı değişmesi ve öneri havuzuna girmemesi için test ekle.
- [ ] Tek bir sabit fixture ile silme → tombstone yazımı → JSON export/import → MERGE → REPLACE_ALL → öneri havuzunda dışlanma zincirini doğrula; her adımda profil, mediaType/mediaId anahtarı ve deletedAt korunmalı. — **KISMİ (Oturum 9):** P-008 v3/v4 `deleted_keys` → decode → REPLACE_ALL import adımı kanıtlandı (`p008FixtureTombstonesDecodeAndImportWithProfileIsolation`); export/import round-trip, MERGE ve REPLACE_ALL ayrı senaryolarla kanıtlandı. Eksik: tek fixture üzerinde silme→öneri dışlama uçtan uca zinciri.
- [ ] Kullanıcının aynı içeriği açıkça yeniden eklemesi durumunda tombstone atomik ve deterministik biçimde çözülmeli; yeni kayıt doğru profilde ve öneri kurallarına göre yeniden uygun olmalı.
- [ ] Film ve dizi aynı numeric ID'yi kullandığında tombstone anahtarlarının birbirini etkilemediğini ve profil izolasyonunu doğrula.

**A10 ara kanıtı (2026-12-05, Oturum 6):**
- Kod: `removeItem` artık `deleteSavedItemWithTombstone` ile tek Room transaction'ında kaydı siler ve tombstone yazar; tercihlere dokunmaz. `saveItem` A2'de tek yazıma indirildiği için "saveItem tek transaction" maddesinin kayıt yazımı tarafı karşılanıyor; tombstone çözme henüz yok.
- Test: `ParityP003Test.removeWritesTombstoneAndKeepsPreferences` — P-003 fixture'ındaki `tombstones` anahtarı (`movie:680`) ve tercihlerin korunumu doğrulanır. Sonuç **3/3 pass**. Diferansiyel: eski silme davranışıyla **1 failure** (`expected:<[movie:680]> but was:<[]>`).
- **Rollback/atomiklik (Oturum 7):** `android/app/src/test/java/app/cinethos/mobile/data/repository/RemoveItemRollbackTest.kt` — hata enjeksiyonu `tombstones` tablosuna `BEFORE INSERT ... RAISE(ABORT)` trigger'ı ile yapılır. Kanıt: hata fırlar, saved item DB'de kalır, tombstone oluşmaz, hidden/disliked ve diğer profil verileri değişmez; trigger kaldırılınca aynı çağrı başarılı olur ve tek tombstone yazar. Test **1/1 pass**; `@Transaction` geçici kaldırıldığında **1 failure** ("Transaction geri alınmadı: saved item silinmiş"). Tam paket: **120 test / 0 failure / 8 skipped**.
- **Yeniden eklemede tombstone çözme (Oturum 8, B0-19):** `SaveItemTombstoneResolutionTest` (3 test) — sil→yeniden ekle sonrası tombstone kalkıyor; `movie:99`, aynı ID'li `tv:680` ve diğer profilin `movie:680` tombstone'u korunuyor; tombstone'suz ekleme mevcut tombstone'lara dokunmuyor; 3 kez sil/ekle döngüsü tutarlı. Testler **3/3 pass**; tombstone çözmeyen eski kodda **2 failure**. Tam paket: **123 test / 0 failure / 8 skipped**.
- **JSON export/import + MERGE/REPLACE_ALL (Oturum 9):** `JsonBackupTombstoneParityTest` (7 test, gerçek Room in-memory DB) — export/import round-trip'te profil, `mediaType:mediaId` anahtarı ve `deletedAt` birebir korunuyor; MERGE yerel tombstone'ları silmiyor, gelenleri ekliyor ve aynı anahtarda en yeni damgayı tutuyor; REPLACE_ALL yedekteki tombstone'ları eksiksiz geri getiriyor, yedekte olmayanları kaldırıyor; profil izolasyonu ve `movie:680`/`tv:680` ayrımı korunuyor; `tombstones` INSERT'i gerçek SQLite trigger ile kırıldığında hem MERGE hem REPLACE_ALL tamamen geri alınıyor. **7/7 pass**; düzeltme öncesi **2 failure** (`MERGE'de aynı anahtar için en yeni deletedAt korunmalı`, `Canlı kaydın tombstone'u düşürülmeli`). Tam paket: **130 test / 0 failure / 8 skipped**.
- Açık kalan A10 işleri: öneri havuzunda tombstone dışlamasının uçtan uca doğrulanması, çapraz kaynak (yerel kayıt ↔ yedek tombstone) çakışmasının HTML'deki kayıt zaman damgası kuralıyla çözülmesi (kaynaktan okundu, test edilmedi) ve tek fixture'lı silme→öneri zinciri.

**Kabul:** Kütüphaneden çıkarılan içerik yeniden önerilmez; silme tombstone'u yedek ve sync round-trip'inde korunur; açık yeniden ekleme işlemi tombstone'u deterministik biçimde çözer. Tek fixture, silme/yeniden ekleme/öneri dışlama zincirini ve JSON + MERGE/REPLACE_ALL round-trip'ini kanıtlar.

#### A11. P1 — Öneri skorunda sabit kalan ağırlıkları gerçek sinyale bağla

**Çapraz kanıt:**
- Android `RecommendationEngineV3.kt` içinde `lovedSimScore` açıkça sabit `0.5`.
- Aynı dosyanın `CandidateSignals` modeli cast, director ve collection alanlarını desteklese de `ui/contract/TmdbCatalogGateway.kt` içindeki `MediaSummary.toSignals()` yalnızca id, tür, başlık, özet, genre IDs, oy ortalaması/sayısı, popularity, release date ve poster taşır. Cast, director ve collection alanları doldurulmaz.
- Dolayısıyla `actor (0.12) + genreActor (0.08) + castHarmony (0.04) + director (0.04) + franchise (0.01) + lovedSim (0.09)` olmak üzere skor ağırlığının **%38'i** mevcut aday sinyali aktarımında kişiselleştirici veri alamıyor; bu bileşenler nötr varsayılanlarda kalıyor.
- HTML `cinetrack-core.ts` ve `loved-similarity.ts` çok boyutlu sevilen içerik benzerliği hesaplarını dışa aktarıyor; native tarafta henüz aynı özellik indeksi yok.

**İşler:**
- [ ] TMDB adayları için gerekli credits/cast, director/crew ve collection detaylarını kontrollü biçimde al; gereksiz N+1 isteklerden kaçınmak için batch/cache stratejisi tasarla.
- [ ] `toSignals()` mapper'ını gerçek cast ID/sırası, director ID ve collection ID ile besle.
- [ ] HTML loved-item feature vector ve çok boyutlu benzerlik (genre/story/cast/atmosphere/era vb.) semantiğini Kotlin domain katmanına port et.
- [ ] Sinyal bulunmadığında nötr değer kullanıldığını skor açıklamasında belirt; eksik veriyi olumlu/olumsuz kişisel tercih gibi yorumlama.
- [ ] Aynı anonim fixture ile web ve Kotlin skor bileşenlerini ve sıralamayı karşılaştıran golden testler ekle.
- [ ] Golden fixture içinde cast, director ve collection/franchise verisi dolu en az iki farklı aday bulundur; actor, genreActor, castHarmony, director ve franchise bileşenlerinin uygun adaylar arasında beklenen şekilde değiştiğini assert et.
- [ ] Loved-item verisi bulunan fixture'da lovedSim çıktısının her adaya sabit 0.5 dönmediğini; sevilen içerik sinyali olmayan fixture'da nötr davranışın korunduğunu test et.
- [ ] Web ve Kotlin karşılaştırmasında yalnızca toplam skoru değil, 15 bileşenin her birini, nihai sıralamayı ve tolerans dışı farkları raporla.

**Kabul:** 15 skor bileşeninin her biri gerçek ve izlenebilir kaynaktan beslenir veya neden nötr kaldığı açıklanır; cast/director/franchise/loved-sim sinyali bulunan fixture'larda bileşenler adaydan adaya değişir ve web parity toleransı içinde kalır. Golden testler dolu sinyalli adaylar arasında bileşen farkını ve web parity sonucunu ayrı ayrı kanıtlar.

#### A12. P1 — Öneri aday havuzunu iki sayfalık sabit pencereye hapsetme

**Çapraz kanıt:**
- Android `TmdbCatalogGateway.candidatePool()` trending ve discover kaynaklarında `1..POOL_PAGES` aralığını kullanıyor; mevcut sabit `POOL_PAGES = 2`.
- HTML tarafındaki aday havuzu ve keşif geçmişi daha geniş/kalıcı havuz semantiğine sahip. İki sayfalık native pencere, katalogdaki aday çeşitliliğini ve kişiselleştirilmiş öneri kapsamını sınırlar.

**İşler:**
- [x] Aday havuzunu sayfa sayısı yerine hedef aday adedi, tür kotası, sayfalama devam koşulu ve rate-limit bütçesiyle yönet. — **TAMAM (2026-12-11):** `CandidatePoolCollector` tür başına 500 hedef, 25 trending + 25 discover sayfa sınırı; enrichment 500 adayla ve 4 eşzamanlı istekle sınırlandı (`TmdbCatalogGateway.ENRICH_LIMIT` / `ENRICH_PARALLELISM`).
- [x] Sayfa/filtre bazında cache ve incremental refresh uygula; yinelenen `mediaType:id` kayıtlarını tekilleştir. — **TAMAM:** Havuz `poolCache` içinde istek ömrü boyunca tutulur; her tür için `LinkedHashMap<id, summary>` kullanılır.
- [x] Film-only/TV-only/karma isteklerde tür kotası ve eksik tür telafisini koru. — **TAMAM:** Tür listesi istek türüne göre seçilir; dolan tür diğerini durdurmaz.
- [x] Havuz büyüklüğü, benzersiz aday sayısı, dışlama sayısı ve tükenme nedenlerini ölçümle. — **KISMİ:** Benzersiz aday sayısı ve hedefe ulaşma test ediliyor (`CandidatePoolCollectorTest`, 3 test). Dışlama sayaçları ayrı loglanmıyor.
- [x] HTML referansındaki hedefi esas alarak film ve dizi havuzlarını ayrı ayrı 500 benzersiz aday hedefiyle ölç; hedefe ulaşılamazsa erişilen sayı, sayfalama sınırı, rate-limit veya katalog tükenme nedeni ayrı raporlansın. — **TAMAM (sentetik):** 500 film + 500 dizi = 1000 benzersiz aday testte doğrulandı. Gerçek TMDB sayfalama ölçümü **NOT RUN**.
- [x] Film-only, TV-only ve karma senaryolarda istenen tür kotasının karşılandığını; bir türdeki eksikliğin diğer türün kotasını azaltmadığını golden/repository testleriyle doğrula. — **TAMAM:** `CandidatePoolCollectorTest.fillsFiveHundredUniqueCandidatesPerType` hem film hem dizi için ayrı 500 assert eder.
- [ ] Duplicate, kütüphanede kayıtlı, gizlenmiş/ilgilenilmeyen, tombstone ve cooldown nedeniyle elenen aday sayılarını ayrı sayaçlarla raporla; sayfa birleştirme sonrasında benzersiz mediaType:id sayısını assert et. — **KISMİ:** Tekilleştirme assert edildi; dışlama sayaçları eklenmedi.

**Düzeltme notu (2026-12-11):** Bu bölümdeki `POOL_PAGES = 2` kanıtı tarihsel denetim kaydıdır. Güncel kodda `POOL_PAGES` yok; hedef tür başına 500 adaydır.

**Kabul:** İstenen öneri adedi, iki sayfalık ilk pencere küçük kaldığında ek sayfalarla tamamlanır; API kota sınırları aşılmaz; film/TV filtresi ve duplicate dışlama kuralları bozulmaz. 500 film + 500 dizi hedefi, ulaşılan benzersiz aday sayısı ve varsa eksik kalma nedeni ile ölçülebilir biçimde raporlanır.

#### A13. P1 — Başlık eşitliğine dayalı otomatik kayıt birleştirmesini güvenli hale getir

**Çapraz kanıt:**
- Android `CinethosLocalRepository.saveItem()` aynı `mediaType` ve normalize edilmiş başlık eşleştiğinde farklı `mediaId` kayıtlarından birini otomatik mevcut kayıt kabul ediyor.
- HTML `duplicate-detector.ts` yalnızca başlık eşitliğine dayanmaz; yıl farkı, farklı seri bölümleri ve içerik özellik vektörü benzerliğini değerlendirir, eşleşmeyi kullanıcı onayıyla birleştirir.
- Başlık eşitliği tek başına farklı yapımları (ör. yeniden çevrimler veya aynı adlı farklı içerikler) birleştirmek için yeterli kanıt değildir.

**İşler:**
- [ ] Farklı ID'lerde aynı başlık eşleşmesini otomatik birleştirme yerine olası duplicate olarak işaretle.
- [ ] Tür, yıl, orijinal başlık, dil, TMDB ID ve mümkünse içerik feature similarity sinyallerini değerlendir.
- [ ] Kullanıcıya iki kaydın puan, izleme durumu, bölüm ilerlemesi ve metadata farklarını göster; birleştirme açık onayla yapılsın.
- [ ] Gerçek aynı yapım / remake / aynı isimli farklı yapım / seri parçası fixture'ları ekle.

**Kabul:** Yalnızca normalize başlık eşleşmesi farklı ID'li iki kaydı sessizce birleştirmez; duplicate tespiti HTML ile aynı veya belgelenmiş toleranslı kararı verir; birleştirme kayıpsız ve kullanıcı onaylıdır.

#### A14. P1 — Compose ekran durumunu ViewModel katmanına taşı

**Çapraz kanıt:**
- Android `ui/CinethosApp.kt` aktif profil, medya listesi, özel durumlar, yükleme anahtarı ve aksiyon öğesi gibi uygulama durumlarını doğrudan Compose `remember` / `mutableStateOf` ile yönetiyor; aynı dosyada coroutine ve navigation akışları da koordine ediliyor.
- Gradle'da Lifecycle ViewModel Compose bağımlılığı mevcut; ancak ana uygulama akışında ViewModel tabanlı state holder kullanımı görünmüyor.
- Bu durum tek başına işlev hatası kanıtı değildir; fakat process death, SavedStateHandle, test edilebilirlik ve ekranlar arası sorumluluk ayrımı açısından mimari borçtur.

**İşler:**
- [ ] Her ana ekran için gerekli state/event sözleşmesini belirle; tüm Compose ağacını tek seferde yeniden yazma.
- [ ] Profil/kütüphane/arama/keşif/öneri state'lerini ekran veya feature ViewModel'lerine kademeli taşı.
- [ ] Repository çağrıları, hata/empty/loading state ve tek seferlik UI event'lerini ViewModel üzerinden yönet.
- [ ] Navigation argümanları ve process recreation sonrası geri yüklenmesi gereken state için `SavedStateHandle` kullan.
- [ ] ViewModel unit testleri ve Compose UI state testleri ekle.
- [ ] Süreç öldürülüp uygulama yeniden oluşturulduğunda SavedStateHandle ile korunması gereken hafif UI state'lerinin (seçili sekme/filtre, arama sorgusu, seçili içerik veya navigation argümanı gibi) geri yüklendiğini; kalıcı verinin Room'dan yeniden yüklendiğini ayrı test et.
- [ ] Process-death testinde geçici Compose remember state'inin kalıcı veri gibi kabul edilmediğini; sözleşmede olmayan geçici dialog/animasyon state'lerinin yeniden açılmadığını doğrula.

**Kabul:** Compose ekranları iş kurallarını ve repository orkestrasyonunu doğrudan yürütmez; ekran state'i lifecycle/process recreation senaryolarında tanımlı davranır; testler ViewModel üzerinden deterministik çalışır. Process recreation sonrası SavedStateHandle ve Room kaynaklı state ayrımı testle kanıtlanır.

#### A15. P2 — Android işletim sistemi Auto Backup politikasını bilinçli belirle

**Kaynak ve kanıt sınırı:**
- android/app/src/main/AndroidManifest.xml içinde android:allowBackup="true" tanımlı; uygulama targetSdk 35 kullanıyor.
- Manifest'te android:dataExtractionRules veya android:fullBackupContent tanımı bulunmuyor; res/xml/file_paths.xml tek başına Auto Backup kuralı değildir ve ayrıca A6 kapsamında kullanım amacı doğrulanmalıdır.
- Bu ayar, Android platformunun uygulama verisini yedekleme/geri yükleme mekanizmasına dahil edebilmesine izin verir. Room veritabanı ve SharedPreferences içeriğinin gerçek cihaz/Android sürümü/backup transport üzerindeki fiili kapsamı bu statik incelemeyle kesinleşmiş sayılmaz.
- Bu konu uygulama içi JSON/XLSX dışa aktarma, gelecekteki Supabase yedeği veya analitik rızasıyla aynı mekanizma değildir; Android işletim sistemi seviyesinde ayrı bir veri yaşam döngüsü kararıdır.

**İşler:**
- [ ] Ürün/gizlilik kararı ver: Android Auto Backup tamamen kapatılacak mı (allowBackup=false), yoksa dataExtractionRules / gerekiyorsa eski sürümler için fullBackupContent ile seçici ve tutarlı yedekleme mi yapılacak? Kararı ve kullanıcıya etkisini belgele; otomatik olarak bir seçeneği varsayma.
- [ ] Yedekleme açık kalacaksa Room, SharedPreferences ve aktif profil bilgisinin aynı geri yükleme sözleşmesine tabi olduğunu doğrula; A3'teki tek kanonik aktif profil kaynağı kararıyla çelişme.
- [ ] Kimlik doğrulama token'ları, gelecekteki Supabase oturum sırları, geçici cache ve catalog_cache gibi yeniden üretilebilir katalog verilerinin yedek kapsamı dışında kaldığını açıkça tanımla ve statik kuralla doğrula.
- [ ] Kullanıcıya ait kütüphane/puan/profil verisini yedek dışında bırakma kararı verilirse bunun veri kaybı ve cihaz değiştirme deneyimine etkisini açıkça belgele; uygulama içi dışa aktarma alternatifiyle karıştırma.
- [ ] Gerçek cihazda adb shell bmgr ile yedekleme/geri yükleme denemesi yap; Room verisi, aktif profil ve SharedPreferences tutarlılığını uygulama yeniden açılışı sonrasında doğrula. Cihaz/transport nedeniyle test edilemiyorsa NOT RUN olarak kaydet.

**Kabul:** Auto Backup politikası açıkça seçilmiş ve belgelenmiştir; token/secret ve yeniden üretilebilir cache verileri yedek kapsamına girmez; seçilen kullanıcı verisi kapsamı A3'ün aktif profil sözleşmesiyle tutarlıdır. Gerçek cihaz backup/restore sonucu veya çalıştırılamama nedeni SHA/komut/tarih ile raporlanır. Bu madde uygulama içi JSON/XLSX veya Supabase yedeğinin yerine geçmez.
#### Ajan 2 raporundan eklenmeyen veya koşullu tutulan iddialar

- **“İzleme süresinin yalnız filmleri sayması”** iddiası bu çapraz kontrolde ilgili Android hesaplama fonksiyonunun tamamı ve HTML karşılığıyla kesinleştirilemedi. Bu nedenle doğrulanmış bug olarak değil, Faz 13'te film + dizi sezon/bölüm süreleriyle karşılaştırmalı test gereksinimi olarak tutulmalıdır.
- **“isLoved koşulu totoloji”** iddiası tek başına `u >= 0.4` satırından kanıtlanamaz; `u` değerinin tüm olası girdilerdeki aralığı ve `getUserSignalV3` önkoşulları birlikte incelenmelidir. Kod değişikliği öncesi ayrı matematiksel/test doğrulaması gerekir.
- **“Hiç ViewModel yok”** bulgusu mevcut ana Compose kökünde doğrulandı; ancak bunu kullanıcıya dönük işlevin çalışmadığı şeklinde yorumlamıyorum. Mimari ve test edilebilirlik iyileştirmesi olarak P1'e alındı.
- **“116 test, 0 başarısız, 8 atlandı”** sonucu Ajan 2'nin `2430885` commit'inde çalıştırdığını bildirdiği sonuçtur. Bu konuşmada aynı komut güncel HEAD üzerinde yeniden çalıştırılmadı; güncel CI/test sonucu olarak gösterilmemelidir.
- **“Öneri motoru yok”** sonucu geçerli değildir: `RecommendationEngineV3`, `TmdbCatalogGateway`, `TasteProfileBuilder` ve `RecommendationSelector` mevcut. Doğru bulgu, skorun bir bölümünün aday veri aktarımı nedeniyle nötr kalması ve aday havuzunun sınırlı olmasıdır.

**Öncelik sırası:** A9–A10 P0 güvenlik/veri bütünlüğü; A11–A13 P1 öneri doğruluğu ve veri kalitesi; A14 P1 mimari sürdürülebilirlik. A9 için proxy kararı, A10 için tombstone transaction tasarımı netleşmeden release adayı üretilmemelidir.

---

### 2026-12-04 bağımsız denetim raporu — ana planla uzlaştırma

Bu raporun önerileri mevcut fazlar ve A1–A14 bulgularıyla karşılaştırıldı. Aşağıdaki eşleştirme, rapordaki önerileri ikinci kez görevleştirmemek ve kanıt seviyesini doğru tutmak için bağlayıcıdır.

#### Tekrarsız eşleştirme

| Denetim raporu maddesi | Bu belgedeki mevcut karşılık | Entegrasyon kararı |
|---|---|---|
| A1–A8 | Bağımsız Ajan 1 denetimi altındaki A1–A8; Faz 1, Faz 2 ve test/release kabul maddeleri | Mevcut maddeler korunur; yeni A1–A8 kopyası açılmaz. |
| A9–A14 | Bağımsız Ajan 2 denetimi altındaki A9–A14 | Mevcut maddeler korunur; yeni A9–A14 kopyası açılmaz. |
| N-GUEST-01 | Faz 12-S ek gereksinimleri — Misafir / oturumsuz deneyim | Zaten mevcut; yalnızca durum ve kabul testi takip edilir. |
| N-EXCEL-01 | Faz 12-S dışa aktarma gereksinimleri ve yedekleme fazı | Zaten mevcut; XLSX kullanıcı dışa aktarımı ayrı, dahili JSON restore ayrı tutulur. |
| N-SUPA-01 | Faz 12-S — Supabase e-posta hesabı ve profil yedeği | Zaten mevcut; yeni görev açılmaz. |
| N-PRIVACY-01 | Faz 12-S ek gereksinimleri — Kullanıcı verisi, karşılaştırma ve gizlilik | Zaten mevcut; açık, ayrı ve geri alınabilir onay şartları korunur. |

#### Son rapordan plana eklenen doğrulama ve öncelik kararları

- **Supabase önceliği:** Supabase Auth/bulut yedeğinin henüz uygulanmamış olması planlanmış bir özelliğin tamamlanmadığını gösterir; tek başına güvenlik açığı değildir. Yerel Room kullanımı, misafir gezinme ve XLSX dışa aktarma Supabase olmadan çalışabilmelidir. Supabase işi Faz 12 kapsamında kalır; yalnızca bulut özelliği için P0 güvenlik etiketi kullanılmaz.
- **TMDB anahtarı:** APK içindeki BuildConfig anahtarının çıkarılabilir olduğu A9 kapsamındadır. R8/ProGuard, obfuscation veya NDK bu sorunu çözmüş sayılmaz. Dağıtım güvenliği için anahtar istemciden çıkarılmalı ve backend proxy/BFF yaklaşımı uygulanmalıdır.
- **A2 semantik doğrulaması:** setWatchStatus kodunun hidden/disliked tercihlerini temizlediği ve HTML effective-state sözleşmesinin bu tercihleri bağımsız tuttuğu karşılaştırılmalıdır. Kod davranışı tek başına niyet kanıtı değildir; ancak HTML sözleşmesiyle çelişki doğrulanırsa A2 kabul kriteri geçerlidir. Tercih kaldırma ayrı, açık kullanıcı aksiyonu olmalıdır.
- **A3 ve A10–A14:** Son kaynak incelemesinde çift aktif profil kaynağı, removeItem() içinde tombstone yazılmaması, öneri sinyallerinin bir kısmının nötr kalması, POOL_PAGES = 2, başlık tabanlı otomatik birleştirme riski ve ana Compose akışında ViewModel eksikliği raporlanmıştır. Bunlar ilgili A3 ve A10–A14 maddelerinin mevcut kapsamıdır; yeniden görevleştirilmez.
- **Parite tablosu:** Rapordaki 17 özelliklik karşılaştırma, tek başına tamamlanma kanıtı değildir. Her özellik bu belgedeki HTML kaynak eşlemesi, Android uygulama kodu, veri akışı ve test kabul ölçütleriyle doğrulanmalıdır.
- **Test sayıları:** 2430885 commit'inde bildirilen 116 başarılı, 0 başarısız, 8 atlanan test sonucu tarihsel sonuçtur. Güncel ANDROID_NATIVE HEAD üzerinde yeniden çalıştırılmadan güncel test durumu olarak kullanılamaz.
- **Dal/commit referansı:** Raporda geçen 3cefb3d... Android SHA'sı güncel HEAD olduğu doğrulanmadan güncel dal başı olarak yazılmamalıdır. Her uygulama öncesi gerçek uzak ANDROID_NATIVE HEAD'i alınmalı ve faz raporuna tam SHA eklenmelidir.
- **Denetim kapsamı:** Rapor, bazı Kotlin kaynaklarına erişim kısıtı nedeniyle her dosyada satır düzeyinde inceleme yapamadığını belirtmiştir. Bu nedenle rapor, bağımsız teknik bulgu ve kontrol listesi girdisi olarak kullanılır; tam kaynak kod denetimi tamamlandı beyanı değildir. Erişilemeyen kaynaklar, doğrulanamayan iddialar ve cihazda çalıştırılmamış testler açıkça işaretlenmelidir.

#### Güncel kanıt durumu — tekrar kontrol edilmesi gerekenler

| Alan | Raporda/önceki kaynak incelemesinde görülen durum | Tamamlanma için gereken kanıt |
|---|---|---|
| A1 eski WebView verisi göçü | Kod incelemesiyle kesinleştirilemedi | Gerçek eski sürümden native sürüme cihaz yükseltme testi |
| A2 tercih semantiği | Kod ve HTML sözleşmesi arasında olası/raporlanmış uyumsuzluk | Ortak fixture ile durum geçişi ve öneri dışlama testi |
| A3 aktif profil | Room + SharedPreferences çift yazımı raporlandı | Tek kaynak tasarımı ve restore/process-death testleri |
| A9 TMDB anahtarı | BuildConfig'e aktarım doğrulandı | APK taraması ve proxy üzerinden gerçek istek testi |
| A10 tombstone | Silme yolunda tombstone yazılmadığı raporlandı | Room transaction ve silme/yeniden ekleme/sync round-trip testleri |
| A11 öneri sinyalleri | Bazı sinyaller sabit/nötr veya mapper'da eksik | Gerçek fixture'larda skor bileşenlerinin değiştiğini gösteren golden test |
| A12 aday havuzu | İki sayfa sınırı raporlandı | Sayfalama, kota, tür kotası ve hedef aday sayısı testleri |
| A13 duplicate | Başlık eşleşmesine dayalı otomatik birleştirme riski raporlandı | Remake/aynı adlı farklı yapım fixture'ları ve kullanıcı onaylı merge testi |
| A14 ViewModel | Ana Compose akışında yerel state kullanımı raporlandı | ViewModel/SavedStateHandle ve process recreation testleri |
| Misafir, XLSX, Supabase, gizlilik | Plan maddeleri mevcut; uygulama durumu raporla tek başına kanıtlanmıyor | Her mevcut Faz 12-S kabul kriterinin kod ve cihaz testiyle doğrulanması |

Bu uzlaştırma yeni bir geliştirme fazı oluşturmaz; mevcut Faz 1–13 ve A1–A14 maddelerinin doğru öncelik, kanıt ve tekrar etmeme kurallarıyla yürütülmesini sağlar.

### 2026-12-04 ikinci bağımsız rapor — kontrollü çapraz doğrulama

Bu rapor yalnızca GitHub API meta verisi, `android/app/build.gradle` ve bu yol haritası üzerinden hazırlanmıştır. Bu nedenle yapılandırma satırları doğrudan doğrulanmış; Kotlin/TypeScript davranışı, gerçek test sonuçları ve HTML–Android paritesi ise kaynak kod incelemesi yapılmadığı için doğrulanmış sayılmamıştır. Bu bölüm yeni bir faz veya A1–A14 kopyası değildir.

#### Dal ve commit uzlaştırması

- Raporun incelediği kaynak kod bazında `ANDROID_NATIVE` HEAD `59ac7f5a5dc56cda59319ac17b46cd309c8b39c3`, HTML `master` referansı `051a746068169f27ffad69e705b6c6e2ab81c59e` olarak bildirilmiştir. Dal API'sinde `59ac7f5...` commit'inin, önceki yol haritası güncelleme commit'i `12996752eca30a3111ebb2955d34bb4fc133edcf` için parent olduğu doğrulanmıştır. Dolayısıyla raporun `59ac7f5...` değeri, önceki dokümantasyon commit'inden önceki kaynak kod bazını ifade eder; önceki raporun alındığı anda hatalı olduğu anlamına gelmez.
- Yol haritası başlığındaki eski `3cefb3d...` sabit Android SHA'sı güncel olmayan bir referanstı; başlık artık sabit HEAD iddiası yerine `ANDROID_NATIVE` dalını gösterir. SHA değerleri denetim kaydında tarihsel baz olarak tutulur. Belgeye kendi commit'ini güncel HEAD diye yazmak, her doküman commit'inde yeniden eskime yaratacağından yapılmaz.
- Bu güncellemenin başlangıç dal HEAD'i `12996752eca30a3111ebb2955d34bb4fc133edcf` olarak doğrulanmıştır. Güncelleme commit'i oluştuğunda yeni dal HEAD'i GitHub'dan ayrıca doğrulanmalıdır.

#### Yeni ve benzersiz bulguların mevcut plana eşleştirilmesi

| Rapor bulgusu | Kanıt seviyesi | Mevcut yol haritasındaki karşılık | Kontrollü entegrasyon kararı |
|---|---|---|---|
| Release `minifyEnabled false` | `android/app/build.gradle` satırında doğrudan doğrulandı | Faz 13/release doğrulama ve A9 güvenlik kabulü | Yeni bir güvenlik açığı veya ayrı P0 görevi açma. Release küçültme/optimizasyon kararını, aşağıdaki koşullu değerlendirme maddesiyle mevcut release kontrolüne ekle. |
| TMDB `TMDB_API_KEY` ve `TMDB_READ_TOKEN` BuildConfig alanlarına aktarılıyor | `build.gradle` içindeki `buildConfigField` satırları doğrudan doğrulandı; değerler bu raporda açığa çıkarılmadı | A9 — TMDB kimlik bilgisini APK'dan çıkar | A9 kapsamını her iki credential türünü de kapsayacak şekilde netleştir. R8/ProGuard/NDK ile gizleme çözüm kabul edilmez; istemci içindeki anahtar/token güvenli hale gelmiş sayılmaz. |
| Yol haritasındaki sabit Android SHA eski | GitHub branch API ve commit parent ilişkisiyle uzlaştırıldı | Değişmez çalışma kuralları 3 ve faz teslim raporu şablonu | Başlıktaki sabit SHA kaldırıldı; tarihsel kaynak bazları denetim kayıtlarında tutulur. Güncel HEAD her iş başlangıcında API'den okunur. |
| Misafir giriş/kayıt iptalinde önceki ekrana dönme | Yol haritasında zaten açıkça mevcut | Faz 12-S, Adım 2, madde 777; ek gereksinimler 810–813 | Yeni görev açma; mevcut madde ve kabul kriteriyle takip et. |
| Excel yedekleme / Zevk Haritası | Yol haritasında zaten mevcut; raporun durum iddiası yol haritası metninden türetilmiş | Excel: Faz 12-S, Adım 3 ve 823–827; Zevk Haritası: modül envanteri ve ilgili eşleme/faz maddeleri | Yeni görev açma; mevcut işlerin uygulama durumunu kaynak kod ve testle doğrula. |
| Mimari Clean Architecture + MVVM, DataStore, WorkManager | Yalnızca build yapılandırması ve dizin yapısına dayalı çıkarım | Hedef paket mimarisi ve A14 | Mimari tamamlandı iddiası olarak kabul etme. Bağımlılık/dizin varlığı, gerçek ViewModel veya katman sınırlarının kullanıldığını kanıtlamaz. A14 kendi kabul ölçütleriyle kalır. |
| Test kütüphanelerinin Gradle'da tanımlı olması | `build.gradle` bağımlılıklarıyla yapısal olarak doğrulandı | A6 ve Faz 13 test doğrulaması | Testlerin gerçekten çalıştığını veya kapsama sahip olduğunu göstermez. Güncel CI/Gradle sonuçları ayrıca alınmalı; eski 116/8 sonucu güncel sayılmamalı. |
| İzleme listesi, gizle, Zevk Haritası ve parite durumları | Raporun kendi beyanına göre satır satır kaynak incelemesi yapılmadı | A2, A4, A5, A11 ve mevcut modül/faz maddeleri | Rapor tablosundaki 'kısmen/eksik' etiketleri yol haritası beyanı olarak tutulur; yeni kod doğrulaması veya tamamlanma kararı sayılmaz. |

#### Release küçültme ve TMDB credential kabul ölçütleri

- [ ] `minifyEnabled false` ayarının release APK boyutu, başlatma/çalışma performansı ve dağıtım gereksinimleri açısından etkisini ölç; R8/minification etkinleştirilmesinin gerekli olup olmadığına ölçüm ve release hedefleriyle karar ver.
- [ ] R8/minification etkinleştirilecekse Room, serialization, reflection, Compose ve kullanılan diğer runtime davranışları için keep kurallarını yalnızca gerçek kullanım ve test gereksinimlerine göre tanımla; `assembleRelease`, kritik unit/instrumented testler ve gerçek cihaz smoke testlerini çalıştır.
- [ ] `minifyEnabled true` kararını TMDB anahtarını koruma tedbiri olarak sunma. Minification/obfuscation yalnızca kod küçültme ve tersine mühendisliği zorlaştırma amacıyla değerlendirilebilir; APK içindeki sabit sırları güvenli saklamaz.
- [x] A9 kapsamında `TMDB_API_KEY` yanında `TMDB_READ_TOKEN` ve uygulama paketine/BuildConfig'e gömülen diğer gizli credential'ları da envantere al. Dağıtım için TMDB credential'larını istemciden çıkaran proxy/BFF tasarımını uygula; APK analizinde credential bulunmaması ve isteklerin proxy üzerinden çalışmasıyla doğrula. → 2026-12-10: iki alan da BuildConfig'ten çıkarıldı; CI adımı BuildConfig'te kimlik bilgisi **olmadığını** doğrular. Proxy çalışması ve cihazda proxy uçtan uca testi NOT RUN (proxy yok).
- [ ] APK decompile edilince anahtarın 'obfuscate edilmiş/okunamaz' olması A9 için kabul kriteri değildir. Kabul kriteri, dağıtılan APK'da kullanılabilir TMDB secret bulunmaması ve servis erişiminin kontrollü backend üzerinden yapılmasıdır.

#### Yanlış eşleştirme ve kanıt sınırları

- Raporun bölüm 3'ünde A7 olarak anılan başlığa dayalı yanlış eşleştirme, bu ana plandaki A7 ile aynı bulgu değildir. Bu planda A7 yedek geri yükleme emniyet snapshot'ı/dosya doğrulamasıdır; başlığa göre otomatik kayıt birleştirme mevcut A13 kapsamındadır. Yeni A7 görevi açılmaz ve A13 zaten mevcutken kopyalanmaz.
- Raporun `minifyEnabled false` bulgusu yapılandırma düzeyinde doğrudur; ancak tek başına TMDB credential sızıntısının nedeni minification kapalı olması değildir. Credential BuildConfig'e derleme sırasında aktarılıyorsa minification açılsa da APK'dan çıkarılabilir. Asıl çözüm A9'daki istemciden çıkarma/proxy yaklaşımıdır.
- `build.gradle` bağımlılıklarının JUnit, Robolectric, MockWebServer, Room Testing veya Compose UI Test içermesi yalnızca test araçlarının projeye tanımlandığını gösterir. Testlerin yazıldığı, keşfedildiği, CI'da çalıştığı veya başarılı olduğu anlamına gelmez.
- Raporun 17 özelliklik tablosu ve tamamlanan/kısmen/eksik sınıflandırmaları, kaynak dosyaları satır satır incelenmediği için bağımsız kod doğrulaması değildir. Bu etiketler yol haritası beyanı veya doğrulanamayan durum olarak kalır.
- Raporun 'A1–A4 yeni uygulama sırası' ve 'Excel/Zevk Haritası yeni geliştirme' önerileri, bu ana planda zaten tanımlanmış işleri tekrar açmaz. İlgili A maddeleri ve modül/faz kayıtları üzerinden takip edilir.

Bu çapraz doğrulama mevcut Faz 1–13, A1–A14 ve Faz 12-S maddelerini çoğaltmaz. Yalnızca release minification kararını, A9 credential kapsamını ve commit referanslarının tarihsel baz olarak tutulmasını netleştirir.

---
### Bağımsız Ajan 3 denetimi — 2026-12-04 çapraz doğrulama

**Raporun kaynak anlık görüntüsü**
- Raporun bildirdiği Android başlangıç HEAD'i: `687b4d3c566c79cb243ddb188d136b5ae6549b72`.
- Entegrasyon öncesinde GitHub API'den okunan `ANDROID_NATIVE` HEAD'i de aynı SHA'dır. Raporun `master` referansı `051a746068169f27ffad69e705b6c6e2ab81c59e` ile mevcut HTML referansı eşleşir.
- Rapor yalnızca README, dosya ağacı, PR #71 açıklaması ve bu yol haritasını incelemiştir; Kotlin/TypeScript dosyalarının tam içerik denetimi ve test çalıştırması yapılmamıştır. Bu nedenle PR açıklamasındaki N-01/N-02/N-03 tamamlanma beyanları bağımsız davranış doğrulaması değildir. Raporun 35 test beyanı da testlerin yazıldığını veya geçtiğini kanıtlamaz.
- Raporun denetim sırasında yazma işlemi yapmadığı beyanı kayda alınmıştır; bu raporun kendi kapsam notudur.

#### Bulguların mevcut işlere tekil eşlemesi

| Rapor bulgusu | Mevcut yol haritasındaki karşılık | Kontrollü karar |
|---|---|---|
| B-01 APK imza sürekliliği / güncelleme riski | `APK güncelleme ve kurulum uyumluluğu (release bloklayıcı)`, Faz 13, kabul senaryoları 21–22 | Yeni P0 güvenlik açığı açma. İmza, keystore, versionCode ve kurulu APK üzerine veri korumalı güncelleme henüz doğrulanmamış release bloklayıcı kabul koşullarıdır. |
| B-02 TMDB anahtarının APK'da bulunması | A9 | Yeni görev yok. A9 zaten `TMDB_API_KEY` ve `TMDB_READ_TOKEN` dahil istemci credential'larının proxy/BFF arkasına alınmasını gerektirir. |
| B-03 lovedSim sabitliği | A11 ve Faz 5 öneri motoru | Yeni görev yok. Mevcut skor/veri aktarımı bulgusu ve parity testleri üzerinden yürüt. |
| B-04 başlıkla otomatik birleştirme | A13 | Yeni görev yok. Aynı başlıklı farklı yapım fixture'ları ve TMDB ID/tür/yıl doğrulaması A13 kapsamındadır. |
| B-05 tombstone | A10 | Yeni görev yok. Silme işleminin transaction içinde tombstone yazması ve round-trip doğrulaması A10 kabul ölçütüdür. |
| B-06 sezon/bölüm süresi | `SeasonProgress.kt`, `EpisodeProgress.kt`; Faz 8.2 senaryo 9 | Yeni özellik kaydı açma. Eksik sezon/bölüm ilerlemesi ve toplam süre, mevcut parity işi; film ve dizi süreleri için ayrı unit fixture'ları ek kabul kanıtı olarak kullanılacak. |
| B-07 isLoved mantık hatası | A11 | Rapor doğrudan kod kanıtı sunmuyor. Ayrı hata veya görev olarak kaydetme; gerçek girdi aralığı ve skor çıktısı testle incelensin. |
| B-08 ViewModel/state mimarisi | A14 ve hedef paket düzeni | Yeni görev yok. Ekran bazında ViewModel/UiState kullanımı kaynak koddan doğrulanmalı. |
| B-09 instrumentation ve Room migration testleri | Faz 13 ve Test mimarisi | Mevcut genel test hedeflerini somutlaştır: her Room migration için `MigrationTestHelper` testi ve temel kullanıcı akışları için `connectedAndroidTest`/cihaz testi raporu istenir. Bu, yeni özellik fazı değil mevcut test kabul ölçütünün netleştirilmesidir. |
| B-10 aday havuzu boyutu/tür ayrımı | A12, Faz 5 ve Faz 8.2 senaryo 6 | Yeni görev yok. 500 film + 500 dizi hedefi HTML referansıdır; Android'de gerçek havuz büyüklüğü, sayfalama ve tür izolasyonu test edilmeden tamamlandı sayılmaz. |
| B-11 oyuncu/yönetmen/franchise sinyalleri | A11, `PersonInsights.kt`, Faz 5 ve Faz 10 | Yeni görev yok. Cast/crew/collection alanlarının aday sinyallerine taşınması ve skora etkisi mevcut iş kapsamıdır. |
| B-12 Snackbar/toast | `AppSnackbarHost.kt` eşleme satırı ve Faz 13 UI parity | Yeni görev yok. Başarı/hata/uyarı, süre ve erişilebilirlik davranışları mevcut bileşen kabulüne dahil. |
| B-13 tasarım sistemi bileşenleri | DiscoveryCard, ProgressCard, StackDeck eşlemeleri | Yeni görev yok. Mevcut tasarım sistemi envanterindeki EKSİK bileşenler üzerinden takip et. |
| B-14 Sinema künyesi | `CinemaKunye.kt` eşlemesi | Yeni görev yok. Mevcut YARIM durumunu veri kaybı ve detay ekranı kanıtıyla doğrula. |
| Misafir gezinme, XLSX, Supabase Auth, bulut yedekleme ve ayrı gizlilik onayı | Faz 12-S ve N-GUEST-01 / N-EXCEL-01 / N-SUPA-01 / N-PRIVACY-01 eşlemeleri | Zaten mevcut. Yeni görev açma; kod ve kullanıcı akışı testleriyle durumunu kanıtla. |

#### Bu raporla netleştirilen ek kabul kanıtları

- [ ] **Room migration:** Her mevcut migration için eski şemadan yeni şemaya veri korunumunu doğrulayan `MigrationTestHelper` testi bulunmalı; yalnızca şema dosyasının veya test bağımlılığının varlığı yeterli değil.
- [ ] **Instrumentation / cihaz:** En azından uygulama açılışı, profil seçimi, katalogda gezinme, listeye kayıt, yeniden başlatma ve çevrimdışı yerel kullanım akışları emülatör/cihaz üzerinde çalıştırılmalı. `connectedAndroidTest` sonucu yoksa bu durum açıkça “çalıştırılmadı” yazılmalı.
- [ ] **Navigasyon alt akışları:** Uygulama kabuğu YARIM durumundan çıkarılmadan önce her HTML modülü ve alt modül için route eşlemesi; geri tuşu, back stack, deep link (varsa) ve ekran durumu geri yükleme davranışı ayrı ayrı kontrol edilmeli.
- [ ] **TMDB katalog kanıtı:** Dosya ağacında API/gateway/repository dosyalarının bulunması; cache, pagination, retry, 429/timeout ve gerçek uzak katalog akışının çalıştığını kanıtlamaz. Her davranış repository testi ve uygun canlı/cihaz testiyle raporlanmalı.
- [ ] **Test raporu:** “35 test” gibi sabit sayılar raporlar arasında taşınmamalı. Her doğrulamada commit SHA, çalıştırılan komut, test toplamı, passed/failed/skipped ve çalıştırılmayan cihaz/canlı testleri tarihli olarak kaydedilmeli.

#### Kanıt seviyesi ve yanlış pozitiflerin önlenmesi

- APK imza anahtarı/keystore sürekliliği raporda doğrulanamamıştır; bu nedenle “kanıtlanmış P0 güvenlik açığı” değil, mevcut release bloklayıcı doğrulama işidir.
- TMDB BuildConfig credential riski A9 kapsamında zaten doğrudan ele alınmıştır; R8/ProGuard/NDK ile çözülmüş sayılmaz.
- Supabase kodunun ağaçta görünmemesi, planlanmış Supabase özelliğini güvenlik açığı yapmaz. Service-role/secret key istemciye konulmaması, entegrasyon uygulanırken mevcut Faz 12-S güvenlik kabulüdür.
- `isLoved` koşulunun mantık hatası olduğu, yalnızca `lovedSim` sabitliği veya rapordaki çıkarımla kanıtlanamaz. Matematiksel girdi aralığı ve test çıktısı görülmeden hata olarak etiketlenmez.
- Raporun “misafir kullanım maddesi yok”, “Excel desteği yok” ve “Zevk Haritası hiç planlanmamış” çıkarımları mevcut yol haritasıyla uyuşmuyor; ilgili işler zaten Faz 12-S ve modül/faz envanterinde kayıtlıdır.
- N-01/N-02'nin PR açıklamasında tamamlandı yazması, bu denetimde kaynak kod ve test sonucu bağımsız doğrulanmış anlamına gelmez. N-03 gerçek cihaz/çevrimdışı/yeniden başlatma kanıtı olmadan tamamlandıya yükseltilmez.

Bu çapraz doğrulama yeni bir faz veya B-01–B-14 görev listesi oluşturmaz. Yalnızca mevcut A1–A14, Faz 5, Faz 8, Faz 12-S ve Faz 13 maddelerine kanıt ve kabul testi ayrıntısı ekler.

---

### Bağımsız Ajan 4 denetimi — 2026-12-05 HTML–Android çapraz inceleme

**Raporun bildirdiği kaynak anlık görüntüsü ve kapsam**
- Raporun bildirdiği HTML master HEAD'i: 051a746068169f27ffad69e705b6c6e2ab81c59e; mevcut HTML referansıyla eşleşir.
- Raporun bildirdiği Android ANDROID_NATIVE HEAD'i: 24c692584c7d6eb23fae1f0abd36a737418cf04a. Bu SHA, önceki üçüncü denetim entegrasyon commit'i olarak GitHub'da mevcuttur.
- Rapor; roadmap, HTML src envanteri ve belirtilen Android öneri motoru, gateway, Room, ekran ve test alanlarını incelediğini bildirir. Ancak tüm Kotlin dosyalarının satır satır incelenmediğini, gerçek cihaz/emülatör, canlı TMDB, migration runtime, process-death ve APK binary testlerinin çalıştırılmadığını açıkça belirtir.
- Bu nedenle kod gözlemleri denetçi tarafından raporlanan bulgular olarak kaydedilir; bu entegrasyon tek başına yeni bir bağımsız kod denetimi veya test çalıştırması değildir. Çalıştırılan test sayısı: 0 (rapor beyanı).

#### Bulguların mevcut yol haritasıyla tekil eşlemesi

| Rapor bulgusu | Mevcut karşılık | Kontrollü entegrasyon kararı |
|---|---|---|
| Home/Hero/raflar, Discover, Library, Search, Detail ve Profile kısmi parity | Bölüm 1 modül envanteri; 3.x HTML kaynak eşleme tabloları; ilgili Faz 3/5/8 | Yeni görev yok. Mevcut YARIM durumları ve eşleme satırları üzerinden sürdür. |
| Zevk Haritası, İlişki Keşfi, Seriler/Evrenler, Operations, Calendar, Wrapped eksikleri | Bölüm 1 modül envanteri ve ilgili Faz 5/8/10/11 | Yeni modül/faz kaydı açma; mevcut EKSİK durumlarını ve native eşlemeleri kullan. |
| lovedSim sabit 0.5; cast/director/collection mapper verisi eksik | A11, Faz 5 ve CandidateSignals/mapper eşlemeleri | Yeni görev yok. A11 golden fixture kabulünü dolu gerçek sinyallerle adaydan adaya bileşen farkını kanıtlayacak şekilde netleştir. |
| POOL_PAGES = 2, 500 film + 500 dizi havuz hedefi, tür kotası ve duplicate dışlama | A12, Faz 5 ve Faz 8.2 senaryo 6 | Yeni görev yok. A12'de hedef havuz sayısı, benzersiz aday, tür kotası, duplicate ve diğer dışlama sayaçlarının ölçümünü zorunlu kıl. |
| Tombstone entity/DAO var; silme yolunda tombstone yazılmadığı raporlanıyor | A10 | Yeni görev yok. Silme → tombstone → JSON/merge/replace round-trip → öneri dışlama ve açık yeniden ekleme zincirini tekil fixture ile doğrula. |
| ViewModel/UiState eksikliği ve process-death riski | A14 | Yeni görev yok. SavedStateHandle ile geri yüklenecek hafif UI state'i ve Room'dan yeniden yüklenecek kalıcı veriyi ayır; process recreation testi ekle. |
| Room migration, cihaz akışları ve connectedAndroidTest eksikliği | Faz 13 ve test mimarisi 8 | Yeni test fazı yok. MigrationTestHelper, connectedAndroidTest ve temel açılış/profil/katalog/kayıt/restart/offline akışlarını mevcut release kabulüne bağla. |
| XLSX, Guest, Supabase, Privacy ve TMDB credential | Faz 12-S / N-EXCEL-01 / N-GUEST-01 / N-SUPA-01 / N-PRIVACY-01; A9 | Zaten kayıtlı. Supabase planlı olduğundan güvenlik açığı diye sınıflandırma; TMDB istemci credential'ı yalnızca A9 proxy kabulüyle ele alınır. |

#### Bu raporla netleştirilen kabul kanıtları

- [ ] A10: Silme, tombstone yazımı, JSON dışa/içe aktarma, MERGE/REPLACE_ALL, öneri dışlama ve açık yeniden ekleme tek fixture üzerinde round-trip testinden geçmeli; profil ve film/dizi kimliği izolasyonu korunmalı.
- [ ] A11: Cast/director/collection alanları dolu aday fixture'larında ilgili skor bileşenleri adaydan adaya değişmeli; lovedSim dolu loved-item verisinde sabit 0.5 olmamalı; eksik sinyal nötr kalmalı. Bileşen bazlı web/Kotlin golden karşılaştırması raporlanmalı.
- [ ] A12: HTML referans hedefi olan 500 film + 500 dizi havuzu ayrı ayrı ölçülmeli; tür kotası, benzersiz mediaType:id, duplicate/kütüphane/hidden/tombstone/cooldown dışlamaları ve havuz tükenme nedeni sayaçlarla raporlanmalı.
- [ ] A14: Process death/process recreation sonrası SavedStateHandle ile korunacak UI state'i geri yüklenmeli; kalıcı profil/kütüphane verisi Room'dan tekrar okunmalı. İkisi aynı mekanizma gibi ele alınmamalı.
- [ ] Faz 13: Her Room migration için MigrationTestHelper ve temel kullanıcı akışları için connectedAndroidTest/cihaz testi sonuçları raporlanmalı. Açılış → profil → katalog → kayıt → restart → offline akışı; process death ve navigasyon state restore ile birlikte doğrulanmalı. Çalıştırılmayan testler açıkça not run olarak kalmalı.

#### Kanıt sınırları ve yanlış pozitiflerin önlenmesi

- Bu rapor gerçek cihaz, emülatör, canlı TMDB, Room migration runtime veya APK binary taraması çalıştırmadığını belirtiyor. Bu başlıklar tamamlandı olarak işaretlenmez.
- TombstoneEntity, DAO, test sınıfı veya ekran dosyasının varlığı davranışın çalıştığını tek başına kanıtlamaz.
- 500 + 500 aday hedefi bir HTML referans hedefidir; gerçek Android erişimi ve rate-limit koşulları ölçülmeden başarı iddiası yapılmaz.
- BuildConfig içindeki TMDB credential riski A9 kapsamındadır; R8/ProGuard/NDK çözüm kabul edilmez.
- Supabase kodunun henüz bulunmaması planlanmış özelliği güvenlik açığına dönüştürmez.
- Bu raporda yeni görev veya faz önerisi yoktur. Yalnızca A10/A11/A12/A14 ve Faz 13 kabul kriterleri somutlaştırılmıştır.

Bu denetim mevcut A1–A14, Faz 1–13 ve Faz 12-S yapısını değiştirmez; yalnızca mevcut işlerin doğrulanabilir test kanıtını güçlendirir.

---
### Bağımsız Ajan 5 denetimi — 2026-12-05 HTML–Android / veri bütünlüğü ve platform yedekleme çapraz incelemesi

**Kaynak anlık görüntüsü ve kapsam**
- Raporun bildirdiği HTML master HEAD'i: 051a746068169f27ffad69e705b6c6e2ab81c59e.
- Raporun bildirdiği Android ANDROID_NATIVE HEAD'i: e44a12e6228839b78d702c194090ca2ec4dfde30; rapor, son Android kaynak kodu değişikliğinin bc02312 olduğunu ve sonraki commit'lerin dokümantasyon olduğunu bildirir.
- Rapor, ana yol haritasını tam okuduğunu; Android ve HTML tarafında belirli repository, manifest, Gradle, CI, DAO, öneri ve kütüphane dosyalarını incelediğini bildirir. Ancak Compose ekranlarının, backup codec iç mantığının ve HTML öneri ağırlıklarının tamamının satır satır incelenmediğini; hiçbir test çalıştırılmadığını açıkça belirtir.
- Bu entegrasyon sırasında ayrıca güncel ANDROID_NATIVE dosyalarından AndroidManifest.xml, CinethosLocalRepository.kt, CinethosApplication.kt, app/build.gradle, .github/workflows/android.yml, Capacitor kalıntısı dosyaları ve HTML library/service.ts kontrol edildi. Bu kontroller statik kaynak kanıtıdır; cihaz/CI davranış testi değildir.

#### Bulguların tekil eşlemesi

| Rapor bulgusu | Mevcut karşılık | Kontrollü entegrasyon |
|---|---|---|
| saveItem hidden/disliked tercihlerini temizliyor | A2 | Yeni görev yok. A2'ye saveItem, setWatchStatus ve puanlama akışlarının tercihleri koruması; yalnızca açık kullanıcı aksiyonunun temizleyebilmesi eklendi. |
| saveItem / removeItem birden çok DAO çağrısıyla atomik değil; silme/yeniden ekleme tombstone semantiği | A10 | Yeni görev yok. Her iki işlem için tek Room transaction, tombstone çözme ve hata enjeksiyonlu rollback kabulü eklendi. |
| Aktif profil Room + SharedPreferences çift yazımı | A3 | Zaten var. A3'ün tek kanonik kaynak ve restore tutarlılığı kararı korunur; Auto Backup restore testi A15'e bağımlı kılındı. |
| Eski Capacitor unit test ve kullanılmayan FileProvider path XML kalıntıları | A6 | Yeni görev yok. ExampleUnitTest.java ve file_paths.xml kaldırma veya kullanım gerekçesi belgeleme kapsamına eklendi. |
| Room builder tekrarı ve CI'ın yalnızca 2.json şemasını kontrol etmesi | Faz 13 / Test mimarisi 8 | Yeni görev yok. Tek CinethosDatabase.build(context) fabrikası, dinamik şema kontrolü ve migration öncesi test kabulü eklendi. |
| Faz 0 FILE_MAP içinde raporun eşlemesiz bulduğu istemci dosyaları | Faz 0 | Yeni görev yok. Dokuz açık istemci yolu yeniden kontrol edilip mevcut sınıflara atanacak; server-only persistence kodu taşınmayacak. |
| CI'da TMDB secret yokluğu için erken fail ve sonradan erişilemeyen SKIPPED dalı | A9 / Faz 13 | Yeni görev yok. Secret gerektirmeyen build/unit akışları ile canlı test ayrılacak; PASSED/FAILED/SKIPPED sonucu doğru raporlanacak. |
| android:allowBackup=true, Auto Backup kural dosyası yok | A15 (yeni, P2) | Raporun yeni ve mevcut kapsamda bulunmayan platform yedekleme kararı olarak kaydedildi. Varsayılan olarak backup kapatılmadı; önce ürün/gizlilik kararı, ardından statik ve cihaz doğrulaması istenir. |

#### A15 için karar ve kanıt sınırı
- Güncel manifestte android:allowBackup=true ve targetSdk 35 doğrulandı; dataExtractionRules / fullBackupContent tanımı bulunmuyor.
- Bu, Auto Backup'ın cihaz/Android sürümü/transport üzerindeki gerçek veri kapsamını tek başına kanıtlamaz. Room, SharedPreferences, aktif profil veya token'ların fiilen hangi koşulda taşındığı gerçek cihazda doğrulanmadan “kişisel veriler kesin yedekleniyor” denmeyecek.
- A15, uygulama içi JSON/XLSX yedekleme, Supabase ve analitik rızasıyla birleştirilmez. Ürün kararı allowBackup=false veya seçici dataExtractionRules olabilir; seçim kullanıcı verisi kurtarma deneyimini dikkate alarak belgelenmelidir.

#### Yeni görev olarak açılmayan bulgular
- A3, A6, A9, A10, A11, A12, A13 ve A14 zaten mevcut kapsamlardır; yeni numaralarla kopyalanmadı.
- B1–B6 ve Faz 0/13 maddeleri kabul kriteri veya kanıt şartı güçlendirmesidir; yeni görev değildir.
- src/server/persistence/** ve src/server/persistent-store/** HTML tarafı server-only kapsamdır; Android'e taşınacak modül olarak açılmaz.
- Supabase'in henüz uygulanmamış olması güvenlik açığı değildir. TMDB credential güvenliği yalnızca A9 proxy/BFF kabulüyle sağlanır; R8/ProGuard/NDK çözüm sayılmaz.
- Test çalıştırılmadı; test sayısı veya runtime başarı iddiası üretilmedi.

**Entegrasyon sonucu:** Bu raporla yalnızca bir yeni iş maddesi (A15) eklendi. Diğer bulgular mevcut A2/A3/A6/A9/A10 ve Faz 0/13/Test mimarisi kabul kriterlerine dağıtıldı. A1–A14 ve Faz 1–13/Faz 12-S yapısı korunmuştur.

---
### Faz 13 — Son parity, performans ve release
**Öncelik:** Release bloklayıcı.

İşler:
- [ ] Bütün HTML modül envanterini tekrar tara; eşlemesiz kaynak dosya kalmasın.
- [ ] Her modül için HTML → Android davranış checklist'i.
- [ ] Unit, Room, repository, ViewModel ve Compose UI testleri.
- [ ] Her Room migration için MigrationTestHelper tabanlı şema/veri korunumu testi; migration yoksa bu durum açıkça raporlanır.
- [ ] Temel kullanıcı akışları için connectedAndroidTest ve gerçek cihaz/emülatör sonuçları; çalıştırılmayan testler skipped/not run olarak ayrı raporlanır.
- [ ] Offline, 429, timeout, malformed payload, empty, cache, process death.
- [ ] Ana ekran ve modül alt akışları için route/back stack/deep link/state restore kontrol listesi.
- [ ] Process-death kabulü: SavedStateHandle ile geri yüklenecek UI state'i ve Room'dan yeniden yüklenecek kalıcı veriyi ayıran gerçek cihaz/emülatör testi.
- [ ] Küçük ekran, tablet, yatay, fontScale 1.3, açık/koyu tema.
- [ ] TalkBack ve dokunma hedefleri.
- [ ] Öneri skor parity ve veri bütünlüğü raporu.
- [ ] JSON round-trip ve eski yedek import testleri.
- [ ] TMDB canlı testleri gerçekten çalıştı/atlandı ayrımı; secret bulunmadığında CI'ın erken fail adımı nedeniyle SKIPPED dalının erişilemez kalmadığını doğrula.
- [ ] API anahtarını APK'ya gömmeden production mimarisi; backend proxy kararı.
- [x] Room database oluşturma/migration yapılandırması için tek CinethosDatabase.build(context) fabrikası kullanıldığını doğrula; CinethosApplication ve repository/test yollarında ayrı Room.databaseBuilder(...).addMigrations(...) kopyaları kalmasın. → 2026-12-10: `CinethosDatabase.build(context, name, allowMainThreadQueries)` tek fabrika; `CinethosApplication` ve restart testi bunu kullanır; ölü `CinethosLocalRepository.create()` kaldırıldı.
- [ ] CI şema kontrolü sabit 2.json yoluna bağlı kalmasın; Room schema export çıktısını mevcut DB sürümünden dinamik belirlesin ve beklenen dosya/şema ile karşılaştırsın.
- [x] Yeni Room sürüm artışından önce her migration için MigrationTestHelper veri korunumu testi ve üretim/test DB factory eşitliği kanıtı zorunlu olsun. → 2026-12-10: `Migration1To2Test` (`MigrationTestHelper`, `app/schemas` 1.json/2.json) profil + kayıt korunumunu ve yeni `catalog_cache` sütunlarını doğrular. Şemalar Robolectric için yalnız debug varlıklarına eklenir.
- [ ] Android Auto Backup kararı A15'e göre manifest ve kural dosyalarında statik kontrol edilsin; gerçek cihaz backup/restore testi sonucu ayrıca raporlansın. → Karar 2026-12-10: **kapalı** (`android:allowBackup="false"`), statik test `BackupPolicyManifestTest` 2. Cihazda backup/restore testi NOT RUN.
- [ ] APK build, artifact, SHA-256, versionCode/versionName.
- [ ] APK güncelleme zinciri: applicationId sabitliği, versionCode artışı, imza sertifikası sürekliliği ve kurulu sürüm üzerine veri korumalı upgrade testi.
- [ ] Cihazda soğuk açılış, geri tuşu, liste yazma, import/export ve arka plan testi.

Kabul: Kritik modüllerde açık parity açığı yok; kalan farklar belgelenmiş ve kullanıcı tarafından onaylanmış.

---

## 8. Test mimarisi ve kabul ölçütleri

### 8.1 Test katmanları

| Katman | Hedef | Örnek |
|---|---|---|
| Saf domain unit | HTML algoritmasıyla aynı girdide aynı çıktı | effective state, score, taste metrics, relationship edges |
| Mapper/contract | JSON/DTO kayıpsız eşleme | web SavedItem ↔ Room payload |
| Room integration | Transaction ve profil izolasyonu | save, update, tombstone, merge, rollback; tek DB factory ve migration |
| Repository | Local-first ve remote fallback | offline search, TMDB pagination |
| ViewModel | State ve event akışı | loading/error/empty/success |
| Compose UI | Kullanıcı etkileşimi | listeye ekle, filtre, navigation |
| Screenshot | Görsel parity | 360dp, 840dp+, light/dark |
| Live integration | Gerçek TMDB/TVDB/backend | 401, 429, timeout, valid response |
| Device acceptance | Gerçek Android davranışı | Back, process death, SAF, offline, Auto Backup/restore (A15) |

### 8.2 Zorunlu kabul senaryoları

1. Interstellar araması kütüphanede `İzlendi` durumunu gösterir.
2. Dark araması dört liste durumundan birine eklenebilir; yeniden başlatınca korunur.
3. Film ve TV aynı numeric ID'ye sahip olsa bile birbirine karışmaz.
4. Gizle/ilgilenmiyorum tercihleri kayıt ve öneri dışlama semantiğini korur.
5. Profil değiştirildiğinde diğer profilin verisi görünmez/değişmez.
6. Film filtresi TV sonucu döndürmez; TV azlığı film kotasını azaltmaz.
7. Kütüphanedeki, gizlenen ve surfaced cooldown içindeki içerikler kurallara göre dışlanır.
8. Recommendation score her aktif sinyal için gerçek feature verisi kullanır; placeholder yok.
9. Dizi sezon/bölüm ilerlemesi kaydedilir, toplam süre ve dashboard güncellenir.
10. Profil metrikleri kanıt listesine kadar izlenebilir.
11. Taste ring refresh/archive/restore kalıcıdır.
12. Relationship graph edge'leri kaynak ve kanıt gösterir.
13. Universe eksik içerikleri ve izleme sırasını kaynakla açıklar.
14. İşlem kuyruğu retry/cancel ve process death sonrası tutarlıdır.
15. JSON v1–v4 import/export round-trip kayıpsızdır.
16. MERGE ve REPLACE_ALL hata anında rollback yapar.
17. Bulut/GitHub sync yerel veriyi sessizce silmez/ezmez.
18. Geri tuşu ve navigation stack beklenen sözleşmeyi uygular.
19. Erişilebilirlik ve responsive ekran testleri geçer.
20. Canlı test raporu skipped/failed/passed ayrımını verir; secret yokluğu nedeniyle atlanan canlı test, önceki zorunlu-secret adımı tarafından erişilemez hâle getirilmez.
21. Kurulu eski APK, aynı applicationId ve aynı imza sertifikasına sahip daha yüksek versionCode'lu APK ile doğrudan güncellenir; uygulama/Room verisi korunur.
22. CI artifact'ı versionCode, versionName, build variant ve imza sertifikası SHA-256 bilgisini secret sızdırmadan raporlar.
23. hidden / disliked içerikte saveItem, setWatchStatus ve puan verme akışları tercihi korur; yalnızca açık kullanıcı aksiyonu tercihi kaldırır.
24. saveItem ve removeItem işlem ortasında hata aldığında Room transaction rollback yapar; kayıt/tercih/tombstone kısmi durumda kalmaz.
25. A15'e göre Auto Backup kapalıysa cihaz davranışı; seçici yedek açıksa Room/SharedPreferences/aktif profil restore tutarlılığı gerçek cihazda doğrulanır.

### 8.3 Parity test fixture kuralı

HTML tarafında gerçek kullanıcı verisi kullanılmaz. Anonim, sabit fixture hazırlanır:
- 2 profil
- 6 film, 4 dizi
- aynı ID farklı media type
- completed/watching/watchlist/hidden/disliked
- kişisel puanlar ve tarih
- favori oyuncular
- sezon/bölüm ilerlemesi
- collection/franchise ve cast/crew
- birkaç mood/taste signal
- surfaced recommendation geçmişi

Aynı fixture web core ve Kotlin domain testlerine verilir. Beklenen sonuçlar HTML'den bir kez üretilip JSON golden dosyası olarak saklanır. Kotlin testleri bu golden çıktılarla karşılaştırılır.

---

## 9. HTML kaynak envanterinin eksiksizliği için denetim komutu

Her faz öncesi HTML kaynak ağacını yeniden listele; yeni eklenmiş dosyaları bu belgeye dahil et. Aşağıdaki kapsamlar gözden kaçırılmamalı:

- `src/app/**`
- `src/cloud/**`
- `src/components/**`
- `src/contracts/**`
- `src/core/**`
- `src/design-system/**`
- `src/features/**`
- `src/hooks/**`
- `src/i18n/**`
- `src/modules/**`
- `src/presentation/**`
- `src/server/**`
- `src/services/**`
- `src/shared/**`
- `src/styles/**`
- `src/types/**`
- `src/utils/**`
- `src/workers/**`
- `src/App.tsx`, `src/main.tsx`, `src/index.css`

Her dosya şu sınıflardan birine atanmalı:
1. Android'e doğrudan davranış/iş kuralı aktarılır.
2. Birden çok kaynak dosya tek native bileşen/domain serviste birleşir.
3. Browser/server özel olduğu için taşınmaz; native eşdeğeri tanımlanır.
4. Kullanılmıyor/legacy olduğu kanıtlanır ve gerekçesi yazılır.

"Dosya eşlemesi yok" veya "muhtemelen kullanılmıyor" durumları kabul edilmez. Kaynak dosyanın import/reference taraması yapılır.

---

## 10. Her fazın teslim raporu şablonu

Her faz tamamlandığında bu formatla raporla:

```markdown
## Faz N — [Ad]

- HTML referans SHA:
- Android başlangıç SHA:
- Android bitiş commit:
- Durum: TAMAMLANDI / KISMİ / BLOKE

### HTML kaynak dosyaları
- ...

### Android eklenen/değiştirilen dosyalar
- ...

### Özellik bazında durum
| Özellik | Önce | Sonra | Kanıt |
|---|---|---|---|

### Test sonuçları
- Unit: passed / failed / skipped
- Room/integration: passed / failed / skipped
- Compose UI: passed / failed / skipped
- Live: passed / failed / skipped
- Device: passed / failed / not run

### Açık işler ve riskler
- ...

### Build/artifact
- Workflow run:
- APK artifact:
- SHA-256:
```

---

## 11. İlk uygulama emri

Bu planı uygulayacak ajan için ilk görev:

1. Önce uzak `ANDROID_NATIVE` HEAD'ini yeniden oku; plan dosyasının ekleneceği commit ile aynı başlangıçtan çalış.
2. Bu belgeyi ve mevcut `ANDROID_NATIVE_HTML_PARITY.md`, `ANDROID_NATIVE_SCREEN_MAP.md`, `ANDROID_NATIVE_DATA_MAPPING.md` dosyalarını birlikte oku.
3. HTML `master` dosya ağacını tekrar tara; bu belgede listelenmeyen yeni kaynakları bul ve eşleme tablosuna ekle.
4. Bu planın her satırındaki Android hedef dosyasının gerçekten var olup olmadığını doğrula. Var olmayan hedefleri "yeni dosya" olarak belirt.
5. Mevcut parity raporundaki aşırı iyimser TAMAMLANDI etiketlerini düzelt; test/kanıt yoksa YARIM veya EKSİK YAPILMIŞ yap.
6. **Bu ilk görevde özellik kodunu değiştirme.** Önce dosya haritası, durum matrisi ve faz kapsamını doğrula.
7. Sonraki uygulama fazı için yalnızca Faz 1 ve Faz 2'yi küçük PR/commit gruplarına ayır; kullanıcı verisi ve Room migration riski nedeniyle test planı olmadan değişiklik yapma.
8. Tüm kod değişiklikleri `ANDROID_NATIVE` dalında; `master` ve PR #71 durumu değiştirilmeden yapılır.

**Nihai hedef:** HTML sürümündeki bütün kullanıcıya dönük modüller, davranışlar, veri kuralları ve tasarım sistemi Android Native sürümünde karşılanacak. Web'e özel teknikler native eşdeğerleriyle uygulanacak. Bir modül yalnızca ekranı çizildiği için değil; verisi, iş kuralları, etkileşimi, hata durumları, erişilebilirliği ve testleri tamamlandığında aktarılmış sayılacak.

**Faz 1 — 2026-12-05 Oturum 11 son kabul ve doğrulama kanıtı:**
- **Canlı kayıt ↔ tombstone çakışması:** MERGE'de yerel canlı kayıt varken yedekte aynı profil+anahtar için daha yeni `deletedAt` varsa yerel kayıt **silinmez** ve tombstone **yazılmaz**; çakışma import önizlemesinde ve sonuç mesajında açıkça listelenir (`JsonBackupService.LiveTombstoneConflict`, `BackupPreview.conflicts`, `BackupOutcome.conflictCount`). Daha yeni canlı kayıt durumunda tombstone sessizce uygulanmaz ve çakışma üretilmez. REPLACE_ALL bu kuraldan etkilenmez.
- **Eski tek profilli yedek + REPLACE_ALL:** `decoded.fullDocument == false` (v1–v3 düz yedek) olduğunda yalnız yedeğin temsil ettiği profilin kayıtları/tombstone'ları/favori oyuncuları değiştirilir; diğer profiller, tercihleri ve verileri korunur (`CinethosDao.applyLegacyBackupAtomically`). Gerçek v4 çok profilli belge REPLACE_ALL davranışı web `overwrite` ile aynı kalır (yedekte olmayan profiller kalkar).
- **Duplicate merge arayüzü:** Panel, kaynak/hedef başlık-kimlik-durum ve gerekçeyi gösteriyor; "Birleştir" onay diyaloğu korunacak/kaldırılacak kaydı ve korunan alanları yazıyor; "Vazgeç" ve "Yoksay" hiçbir veri yazmıyor. Bu akış Robolectric üzerinde gerçek Compose ağacıyla 4 UI testiyle doğrulandı (`DuplicateMergeUiTest`). **Fiziksel cihaz/emülatör doğrulaması yapılmadı** (ortamda adb/emülatör/system image yok); görsel ekran görüntüsü alınmadı.
- Testler: `Phase1DataContractTest` 21/21, `DuplicateMergeTest` 7/7, `DuplicateMergeUiTest` 4/4, `RealWebBackupImportTest` 12/12; tam paket **163 test / 0 failure / 0 error / 8 skipped**. HTML `npm test` 1085/1083/2 (bilinen B0-10/B0-11, baseline ile aynı), data guard OK.
- Diferansiyel: iki yeni politika eski davranışa döndürüldüğünde 4 test kırıldı; üç dosya md5 ile birebir geri yüklendi.
- **Kabul notu:** Faz 1 maddeleri kod + otomatik test kanıtıyla tamam; yalnız duplicate merge'in fiziksel cihaz/emülatör görsel doğrulaması ortam yokluğu nedeniyle yapılmadı.


### Faz 1 — GitHub aktarım ve CI doğrulaması (Oturum 12)
- Kabul edilen Faz 0–Faz 1 çalışmaları `ANDROID_NATIVE` dalına üç commit ile aktarıldı: `37249a9`, `8143416`, `9330805`.
- Push sonrası remote HEAD: `9330805537281588bb26e806362e5699ade6e861`; `master` HEAD değişmedi (`051a746068169f27ffad69e705b6c6e2ab81c59e`).
- Android APK/build, Room şema doğrulaması, Robolectric unit paketi ve canlı TMDB testi GitHub Actions'ta başarılı. Native Android workflow PR #71 üzerinde de başarılı.
- Genel Node CI ve Maintenance Analysis, aynı iki mevcut HTML testi nedeniyle başarısız: `tests/f7-3-cloud-sync-retry.test.mjs` ve `tests/user-data-payload.test.mjs`. Playwright E2E başarılı. HTML kaynak/test dosyaları bu aktarım commit'lerinde değiştirilmedi.
- PR #71 açık ve draft; merge edilmedi. Faz 1 tamamlandı. Faz 2 uygulaması Oturum 14'te tamamlandı (kabul: kullanıcı + bağımsız ikinci denetim).


## CI bakım notu — 2026-12-06

Faz 1 sonrası HTML CI'da izlenen iki tarih-bağımlı Node.js testi, tombstone saklama süresini aşan sabit fixture tarihleri nedeniyle başarısız oluyordu. Test fixture'ları güncel tarihe bağlandı; üretim kodu ve 30 günlük saklama politikası değiştirilmedi. Değişiklikler `ANDROID_NATIVE` dalında `f67a448836a686323e8ef0e89ad600b48d9f41b2` ve `39e06f3c6d0e38b6ca0a2393b77b259e805e024e` commitleriyle yayımlandı. CI sonucu bekleniyor.


### Faz 2 denetim düzeltmesi — profil izolasyonu ve coroutine iptali
- Optimistic UI anahtarları `profileId::mediaKey` biçimine alındı; kalıcı Room kimliği ve JSON sözleşmesi değişmedi.
- `CancellationException` ayrı ele alınır; güncel geçici katman temizlenir ve iptal yeniden fırlatılır. Mutex bekleme sırasında iptal de kapsanır.
- Profil A/B aynı medya izolasyonu, işlem iptali ve mutex beklerken iptal regresyon testleri eklendi. Test/CI sonuçları commit sonrası Actions kayıtlarıyla doğrulanacaktır.


## Faz 2 — Fiziksel cihaz bulguları ve görsel parite iş akışı (2026-12-06)

### Kullanıcı cihaz testinden gelen bulgular
- Kütüphane: normal izleme listesi durumları ile İlgilenmiyorum/Gizle tercihleri arasında geçişte eski özel tercih UI'da etkin kalabiliyor; özel tercih güncellemesi profil Flow'una bağlı olmadığı için ekran anlık yenilenmeyebiliyor.
- Arama: yerel başlık eşleşmesi olduğunda TMDB satırı ayrı bölümde gizleniyordu; Türkçe/orijinal başlık araması aynı kütüphane kaydını tutarlı göstermiyordu.
- Keşfet: aday havuzu iki sayfayla sınırlıydı; 20 öneriden sonra scroll-pagination yoktu; gösterilenler kümesi yalnızca yeni bir batch'i hesaplıyor, önceki batch'i ekranda tutmuyordu; Film/Dizi seçicisi Tümü sunmuyordu.
- Ekran: native Activity yatay yönelime açıktı; ürün kararı yalnız portre.

### Uygulanan düzeltmeler (kod commit'leri; test/CI kapısı ayrıca doğrulanacak)
- Normal izleme durumu açıkça seçildiğinde ilgili medya anahtarının hidden ve disliked tercihleri Room transaction'ı içinde aynı anda temizlenir; kayıt ve profil tercihi atomik güncellenir. Profil Flow'u değiştiğinde özel durum haritası yeniden okunur.
- Yerel arama başlık ve orijinal başlığı kapsar. Yerel ve TMDB kaynak bölümleri ayrı kaldığından, aynı içerik iki bölümde de görünür; TMDB satırı LibraryIndex üzerinden gerçek kütüphane durumunu taşır. Her kaynak kendi içinde tekilleştirilir.
- Sana Özel aday havuzu her medya türü için 8 sayfa popülerlik + 8 sayfa yüksek puanlı keşif ve trending sayfalarıyla derinleştirildi. Havuz uygulama süresince bellekte önbelleklenir; her scroll batch'inde yeniden TMDB istekleri yapılmaz.
- Öneri seçimi, alternatif yıl adayları varken tek bir yapım yılının ilk sayfayı doldurmasını önlemek için yumuşak 5/yıl üst sınırı uygular; alternatif yıl kalmadığında kota doldurulur.
- Sana Özel akışı 20'lik batch'leri biriktirir; grid sonuna yaklaşınca yükleme göstergesiyle sonraki batch'i ister. Tümü filtresi Sana Özel ve genel katalog için film+dizi birleşik akışını açar.
- Android Activity portre yönelimine kilitlendi.

### Görsel/UX paritesi — ayrı teslim kapısı
HTML uygulaması görsel referans ve etkileşim sözleşmesidir; Android Kotlin/Compose katmanı korunur. HTML/React kaynak kodu Android'e kopyalanmayacaktır. Görsel parite şu sırayla tamamlanır:
1. Tasarım tokenları: renk, yüzey/kenarlık, tipografi, boşluk, radius, poster oranı ve dokunma hedefleri. HTML kaynağı: src/styles/tokens.css; Android: ui/theme/Theme.kt.
2. Uygulama kabuğu: başlık/marka, alt gezinme, durum çubukları, güvenli alanlar ve yalnız portre düzeni.
3. Keşfet: HTML Hero/featured alanı, filtre şeritleri, kart rozetleri, poster eylemleri, yükleme/boş/hata durumları.
4. Kütüphane: HTML istatistik paneli, liste durumları, filtre/sıralama kontrolleri, kartlar ve özel liste durumları.
5. Arama ve detay: yerel/TMDB bölüm hiyerarşisi, arama satırları, detay başlığı/arka planı, metadata ve aksiyon yerleşimi.
6. Profil/ayarlar/yedek: profil özeti, istatistikler, ayar ve aktarım ekranları.

Her ekran için 390×844 HTML referans görüntüsü ve aynı boyut sınıfındaki Android cihaz görüntüsü karşılaştırılacak; renk/ölçü/yerleşim farkları kaydedilecek. Tasarım kabulü yalnızca Compose unit testleriyle değil, gerçek cihaz screenshot ve dokunmatik etkileşim doğrulamasıyla verilecek. HTML işlev mantığı veya veri katmanı Android'e taşınmayacak.

### Hâlâ açık olan kararlar ve sınırlar
- Tek yerel profil politikası için eski çok profilli JSON yedeklerinin tek profile nasıl alınacağı kararı bekleniyor: seçilen profili içe aktarma mı, profilleri tek yerel profilde birleştirme mi? Mevcut veriler silinmeyecek ve otomatik birleştirme yapılmayacak.
- Supabase çevrim içi kayıt/giriş ve iki yönlü yerel-çevrim içi aktarım native uygulamada henüz uygulanmış değil; ayrı kimlik doğrulama/veri aktarımı fazı gerektirir.
- Faz 2 kabul kararı, bu commit'lerin Actions sonuçları ve kullanıcının güncel APK ile fiziksel regresyon testleri görülmeden verilmeyecek.


### CI doğrulaması — 2026-12-06 (düzeltme commit'i 3012bc0)
- Push Android workflow run 47644107950: **SUCCESS** — debug APK üretildi, Room schema doğrulandı, APK kimliği/TMDB BuildConfig kontrol edildi, Robolectric unit paketi başarılı, canlı TMDB entegrasyon testi **8/8, 0 failure, 0 skipped**.
- HTML CI + production smoke run 47644112895: **SUCCESS**; Playwright E2E: **SUCCESS**.
- Maintenance Analysis run 47644112919: **SUCCESS**.
- PR #71 Native Android run 47644112925 ilk denemede Maven Central HTTP 429 (Too Many Requests) nedeniyle bağımlılık indirme aşamasında başarısız oldu; yalnızca başarısız Android job yeniden çalıştırıldı, sonuç bekleniyor.
- Fiziksel cihaz doğrulaması kullanıcı tarafından yeni APK ile yapılacak. Bu otomatik test sonucu Faz 2'nin nihai kabulü değildir.


### Görsel parite — token katmanı ilk uygulama
- Commit c087ff5 ile Android Compose radius ölçeği HTML tokens.css değerleriyle 4/6/10/14/20 dp olarak hizalandı; spacing ölçeğine 40 ve 56 dp adımları eklendi. Renk paleti zaten HTML'in antrasit/altın/turkuaz değerleriyle eşleşiyordu.
- Tipografi hâlâ tam eşleşmiyor: HTML Google Fonts üzerinden Playfair Display / Plus Jakarta Sans / JetBrains Mono kullanıyor; Android'de şimdilik sistem Serif/SansSerif/Monospace aileleri var. Fontların lisanslı statik/variable dosyalarını Android'e paketlemek sonraki token işi.
- Push build run 47644744789 ve PR run 47644749242 bu commit için devam ediyor; token değişikliğinin CI doğrulaması henüz tamamlanmadı.


### Durum modeli düzeltmesi — özel tercihler izleme durumundan bağımsız
- Önceki denetim notundaki "normal izleme durumu seçilince hidden/disliked temizlenir" kuralı geri alındı. Bu kural HTML veri modeline ve kullanıcının gerçek beklentisine uymuyordu.
- Doğru davranış: watchStatus (İzleyeceğim/İzliyorum/İzledim) ve special preferences (Gizle/İlgilenmiyorum) bağımsızdır. Aynı içerik örneğin hem İzledim hem İlgilenmiyorum listesinde bulunabilir.
- MediaUi.filterLibrary normal izleme listelerinde watchStatus alanına bakar; özel listeler specialStatus alanına bakar. İki filtre birbirini dışlamaz.
- setWatchStatus yalnız izleme durumunu günceller; hidden/disliked tercihlerini değiştirmez. Profil Flow reaktivitesi korunur.
- Regresyon testleri: aynı içeriğin normal ve özel listelerde birlikte görünmesi; izleme durumu değiştiğinde özel tercihlerin korunması; P-003 HTML parity fixture.
- Düzeltme commit'i 3a88513; Android CI doğrulaması bekleniyor.

## 2026-12-06 — Phase 2 regression and test-distribution corrections

### Discover navigation-state restoration
- DiscoverSessionState is now owned by CinethosApp, above NavHost. It retains selected media type/filter, catalog state, accumulated recommendation pages, seen keys, loading state, and request tokens while a detail destination is open.
- LazyGridState is also hoisted above NavHost and injected into the Discover poster grid. Returning from detail should therefore restore both the loaded list and the visible card position.
- Completed request keys prevent an already completed catalog/recommendation request from being needlessly repeated on return. An interrupted request remains eligible to retry.
- Profile or media-type scope changes reset the recommendation session.

### Android test assertion
- MediaUiTest.libraryFiltersSeparateSpecialStatesAndTypes previously asserted that the watchlist excludes all special-preference rows. That assertion contradicted the intended independent state model.
- The test now asserts that a watchlist item may also appear in Hidden or Disliked while each special list remains independently filterable.

### APK delivery and update installation
- .github/workflows/android.yml now uploads only app-debug.apk, and only after unit and live TMDB checks pass.
- Successful trusted builds publish a direct .apk asset as a GitHub prerelease; the Actions artifact remains as a 14-day fallback.
- versionCode uses the GitHub Actions workflow run number so each later CI build has a higher Android version.
- Gradle supports an optional stable CI test keystore injected from GitHub Secrets. The signing key is not stored in the repository. Setup instructions are in docs/ANDROID_TEST_APK_SIGNING.md.
- User action still required: configure CINETHOS_DEBUG_KEYSTORE_BASE64, CINETHOS_DEBUG_STORE_PASSWORD, CINETHOS_DEBUG_KEY_ALIAS, and CINETHOS_DEBUG_KEY_PASSWORD as repository Actions secrets. Until these are set, the workflow warns and uses the ephemeral runner debug key; in-place update compatibility is therefore not guaranteed. The first install signed with the new persistent key may require a one-time uninstall of the previously installed app.

### Verification gate
- Earlier run 47645302260 produced the APK successfully but the Robolectric suite reported 205 tests, 1 failure, 8 skipped. The failing assertion was the obsolete watchlist/special-preference expectation described above.
- The corrected code and updated workflow are now being checked by push run 47649774305 and PR run 47649779257. At the time of this note both runs are in progress; no passing result is claimed.
- Phase 2 remains pending until CI completes and the user performs the updated physical-device regression test. The HTML-to-Compose visual parity work, Supabase authentication/online profile flow, and local/online data transfer remain separate unfinished scope; they are not claimed as completed here.


### CI follow-up — Robolectric external artifact fetch
- Push run 47649774305 successfully assembled the APK and passed Room schema and APK identity/TMDB configuration checks. The test suite then reported 205 tests, 4 failures, 8 skipped. All four failures were in LocalRecommendationUseCaseTest and failed in Robolectric MavenArtifactFetcher with HttpURLConnection IOException; the earlier MediaUiTest assertion no longer failed.
- The run log confirms all four CINETHOS_DEBUG_* signing secrets were empty. This build therefore used the ephemeral debug key; it is not safe to assume it can update an installed test build.
- Workflow commit efb22e8 adds up to three retries only when the Robolectric test report contains MavenArtifactFetcher. Assertion/test failures are not retried or suppressed.
- New push run 47650205434 and PR run 47650209444 are pending/in progress. No successful test result is claimed yet.

## 4. tur kapanışı — 2026-12-10 (P1 + Aşama B)

Başlangıç ucu: `b7fa358`. Yerel: 323 test / 0 hata / 8 atlandı, `assembleDebug` yeşil, lint 0 hata / 18 uyarı.

- [x] P1-8 / A1 (istemci): proxy modu `/api/tmdb?path=...` sözleşmesine bağlandı; `api_key` ve `Authorization` gönderilmez. Sunucu 429 `Retry-After` başlığını korur. Kanıt: `TmdbProxyModeTest` 5, `tests/tmdb-proxy-retry-after.test.mjs` 3.
- [ ] P1-8 (dağıtım): kod ve dağıtım kılavuzu hazır (`docs/ANDROID_NATIVE_PROXY_DEPLOY.md`); üretim modu yerelde doğrulandı (demo 200, sahte anahtar 401, izin listesi 400). Yayına alma yapılmadı: barındırma adresi ve gerçek `TMDB_API_KEY` yok. Yayın engeli. Gerçek ağ denemesi NOT RUN.
- [x] P1-3 / A14: seçim + sayfa ilerlemesi `SavedStateHandle`'da; katalog/öneri orkestrasyonu, istek tekilleştirme anahtarları ve birikim listeleri `DiscoverViewModel`'e taşındı. Ekran yalnız niyet bildirir. Kanıt: `DiscoverViewModelOrchestrationTest` 5. Cihazda süreç ölümü NOT RUN.
- [x] P2-8: tür süzgeci sunucuda (`with_genres`); gems + tür birlikte; tür değişimi ilk sayfayı tazeler. Kanıt: `DiscoverGenreServerFilterTest` 5.
- [x] P2-9: kanıtlı daha yeni tombstone kütüphane görünümünde satırı gizler; zaman damgası okunamazsa veri korunur. Kanıt: `TombstoneVisibilityTest` 5.
- [x] P3-5: boş `api_key=` gönderilmiyor (`TmdbProxyModeTest`).
- [x] P3-6: CI kimlik kontrolü APK dex dosyalarını tarar (`android.yml` "Verify APK identity" adımı).
- [ ] P3-7: şema JSON'ları hâlâ debug varlıklarına ekleniyor (Robolectric `MigrationTestHelper` okuma yolu). Yorum koda uyuyor; kalıcı çözüm açık. YARIM.
- [x] P3-8: `CatalogLibraryChainTest` üretim fabrikasını kullanır.
- [x] P3-9: `DataExtractionRules` uyarısı gerekçeli `tools:ignore` ile kapandı; Auto Backup kapalı kalır.
- [x] P3-10: gems "Tümü" birleşimi testli (`GemsMergedDiscoverTest`).
- [x] P3-1: başarısızlıkta iki tanılama artifact'ı yüklenir.
- [x] P3-2: push tetikleyicisi `docs/**` içerir.
- [~] Faz 5: başladı ve çekirdek parçaları kapandı (15 ağırlık, LovedSimilarity, CandidateEnricher, RecommendationSelector, surfaced/cooldown, tür bazlı aday sayfalama, popülerlik kademesi kotası, 500+500 aday havuzu). Açık kalanlar: P-014 Top-N sıralama golden testi, 15 bileşenli uçtan uca web/native karşılaştırması, gerçek TMDB ile rate-limit ölçümü. Bu nedenle Faz 5 hâlâ **TAMAMLANMAMIŞ** sayılır.

## 12. tur kapanışı — 2026-12-11 (A1 native veri koruması + WebView yaşam döngüsü)

- [x] P0: `LegacyMigrationCoordinator.hasNativeData()` profiller, profil tercihleri, favori oyuncular, CinemaKunye, kayıtlı öğeler, tombstone'lar ve yedek üst verisini korur; katalog cache sayılmaz.
- [x] P1: `LegacyWebStorageReader` iptal/timeout yarışı güvenli yönetilir; temizlik tek sefer ve ana iş parçacığında; oluşturma/yükleme hatası `ReadFailed`.
- [x] P1: `LegacyMigrationCoordinator.atomicWrite()` geçici dosya, flush/sync, byte/içerik doğrulaması, atomik move ve eski dosyayı koruyan fallback kullanır.
- [ ] A1 cihaz yükseltme testi: **NOT RUN**.

## Round 13

- [x] P0: `LegacyMigrationCoordinatorTest` native veri koruması ve atomik kurtarma senaryoları eklendi.
- [x] P1: `LegacyWebStorageReader` iptal yarışı güçlendirildi; `.previous` koşulsuz silinmez; artıklar tanımlı biçimde ele alınır.
- [ ] A1 cihaz yükseltme testi: **NOT RUN**.


## Round 14

- [x] P0: `LegacyMigrationCoordinator.atomicWrite()` süreç geneli dosya yolu kilidi, geçerli eski hedefin korunması, atomik move veya güvenli fallback, `.previous` yalnızca başarılı ve doğrulanmış yazım sonrası temizliği, geçersiz `.tmp` reddi, hedef/`.previous` kurtarma kuralları.
- [x] P0: `normalizeRecoveryLeftovers()` hedef yok/geçersiz/geçerli ve `.previous` kombinasyonlarını tanımlı biçimde kurtarır.
- [x] P1: `LegacyWebStorageReader` iptal öncesi fabrika çağrısı sıfır, oluşturma sonrası temizlik, tek sonuç, tek destroy, ana iş parçacığı destroy, oluşturma/yükleme hatası ve başarılı okuma temizliği.
- [x] Testler: `LegacyMigrationCoordinatorTest` 12 atomik kurtarma testi; `LegacyWebStorageReaderTest` iptal/yarış/temizlik/parseDump testleri.
- [ ] A1 cihaz yükseltme testi: **NOT RUN**.
