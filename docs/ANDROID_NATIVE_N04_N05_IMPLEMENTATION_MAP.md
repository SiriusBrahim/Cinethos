# Android N-04 + N-05 — Uygulama Haritası ve UI/Veri Sözleşmesi

**Dal:** `ANDROID_NATIVE` (çalışma dalı `agent-a/n04-n05-integrated`, taban `2799be8`)
**Durum:** Kod, testler ve derleme tamamlandı; gerçek cihaz/SAF/gerçek TMDB doğrulaması yapılmadı.
**Entegrasyon notu:** N-03 ile gelen kanonik `CinethosBackupCodec` / `CinethosBackupRepository`
(org.json, v1–v4) yeniden yazılmadı; N-04 bu katmanın üzerine ince bir SAF servisi ekler.
**Kapsam:** N-04 yedekleme/geri yükleme, N-05 uzak katalog + yerel öneri.

## 1. Başlangıç durumu (kod öncesi envanter)

| Alan | Durum |
|---|---|
| Gradle Wrapper | 8.11.1 (değişmedi) |
| Android Gradle Plugin | 8.7.2 (değişmedi) |
| Kotlin / Compose | 2.0.21 / compose-bom 2024.12.01 (değişmedi) |
| JDK / compileSdk / targetSdk / minSdk | 21 / 35 / 35 / 23 |
| Room | 2.6.1, şema v1 → **v2** (yalnızca `catalog_cache` tablosu eklenir) |
| HTTP | OkHttp 4.12.0 (yeni) |
| JSON | kotlinx-serialization-json 1.7.3 (yeni) |
| Görsel | Coil Compose 2.7.0 (yeni) |
| Test | JUnit4 + Robolectric 4.14.1 + MockWebServer 4.12.0 + coroutines-test 1.9.0 |
| Mevcut ekranlar | Ana sayfa, Katalog (yer tutucu), Profil (yer tutucu) |

Kanonik web sözleşmeleri kod okunarak çıkarıldı: `src/core/media/backup-parse.ts`,
`src/app/profile-backup.ts`, `src/app/backup-preview.ts`, `src/core/profile-id.ts`,
`src/core/limits.ts`, `src/core/cinema-kunye.ts`, `src/core/cinetrack-core.ts`
(`getUserSignalV3`, `RECOMMENDATION_WEIGHTS_V3`, `scoreCandidatesV3`).

## 2. UI / veri sözleşmesi (UX çalışma hattıyla birleşti)

UI hiçbir zaman Room'a veya HTTP'ye dokunmaz. UX katmanı sözleşmeleri `ui/contract/` altında
tanımlar; N-04/N-05 bu sözleşmelerin **veri tarafını** sağlar:

### Yedekleme
```kotlin
// ui/contract/CatalogContract.kt — UX sözleşmesi
interface BackupGateway { inspect(uri); export(uri); restore(uri, mode) }
// N-04 uygulaması:
class AndroidBackupGateway(context, database) : BackupGateway   // → JsonBackupService
```
`AndroidBackupGateway.inspect` sürüm/profil/kayıt/favori/tombstone sayılarını ve aktif profil adını
döndürür; önizleme ile import aynı `JsonBackupService` üzerinden gittiği için MERGE/REPLACE_ALL
diff'i, yıkıcı onay kontrolü ve rollback aynı kod yolundadır. Ekran (`ui/screens/BackupScreen.kt`)
fare seçimini, onay diyaloğunu ve ilerleme durumlarını yönetir.

### Katalog
```kotlin
// ui/contract/CatalogContract.kt — UX sözleşmesi
interface CatalogGateway { isConfigured; discover(type, filter); search(query, type) }
// N-05 uygulaması:
class TmdbCatalogGateway(repository: TmdbCatalogRepository) : CatalogGateway
```
Beklenen hatalar (eksik yapılandırma, ağ yok, 429) exception değil `NotConfigured` / `Offline` /
`Error` durumu olarak döner. Ekranlar TMDB DTO'larını veya `MediaSummary` alanlarını değil
`ui/model/MediaUi.kt` modelini görür.

### Navigasyon
UX katmanı: `home`, `discover`, `search`, `library`, `backup`, `profile`, `settings`,
`detail/{...}` (`ui/navigation/AppDestination.kt`). Ana · Keşfet · Katalog · Yedek · Profil sekme
sırası ve yerleşim UX çalışma hattının sahipliğindedir (`docs/ANDROID_NATIVE_SCREEN_MAP.md`).

**Entegrasyon notu:** İlk N-04/N-05 dalı kendi `feature/backup` ve `feature/catalog` ekranlarını
içeriyordu; UX katmanı `ANDROID_NATIVE`'e geldiğinde tekrarlanan ekranlar kaldırıldı ve veri
katmanları UX sözleşmelerine bağlandı. `CinethosApp`, `MainActivity` ve ekran düzeni UX
sahipliğinde değişmeden kaldı.

## 3. Dosya haritası

| Katman | Dosya | Sorumluluk |
|---|---|---|
| Backup saf mantık | `data/local/backup/CinethosBackupCodec.kt` | v1–v4 okuma, fail-closed doğrulama, v4 yazma (N-03'ten, ortak) |
| | `data/local/backup/CinethosBackupRepository.kt` | `importJson(json, mode)`, `exportJson(nowIso)` |
| | `data/local/dao/CinethosDao.kt` | `applyBackupAtomically(...)` tek Room transaction'ı |
| Backup SAF katmanı | `data/backup/BackupFileGateway.kt` | ContentResolver okuma/yazma, 25 MB sınırı, `BackupFailure` |
| | `data/backup/JsonBackupService.kt` | export, önizleme/diff, onay zorunluluğu, snapshot + doğrulamalı apply, rollback |
| Katalog önbelleği | `data/local/entity/CatalogCacheEntity.kt`, `CinethosDatabase` v2 | `catalog_cache` tablosu, `MIGRATION_1_2` (yıkıcı değil) |
| Ağ | `core/network/TmdbConfig.kt`, `TmdbApi.kt`, `TmdbDtos.kt`, `TmdbMapper.kt`, `CatalogError.kt` | TMDB istemcisi, hata sınıflandırması |
| Katalog veri | `data/repository/TmdbCatalogRepository.kt` | arama/keşif/trend/detay, önbellek ve çevrimdışı geri dönüş |
| Öneri | `domain/recommendation/RecommendationEngineV3.kt` | 15 ağırlıklı puanlama bileşeni (kanonik port) |
| | `domain/recommendation/TasteProfileBuilder.kt` | kanonik sinyal kurallarıyla zevk profili |
| | `domain/usecase/LocalRecommendationUseCase.kt` | profil izolasyonu + hidden/disliked filtresi |
| UI | `ui/screens/*`, `ui/CinethosApp.kt` (UX) | ekranlar ve navigasyon |
| Sözleşme köprüleri | `ui/contract/AndroidBackupGateway.kt`, `ui/contract/TmdbCatalogGateway.kt` | N-04/N-05 → UX sözleşmeleri |
| DI | `CinethosApplication.kt` | tek Room örneği, gateway'ler, tema deposu |

## 4. N-04 kabul ölçütleri ve durum

| Ölçüt | Durum | Kanıt |
|---|---|---|
| SAF ile JSON import/export | Uygulandı | `AndroidBackupFileGateway`, `BackupScreen` launcher'ları |
| Tutarlı Room snapshot | Uygulandı | `JsonBackupService.snapshot()` tek `withTransaction` bloğu |
| v4 uyumlu tam yedek | Uygulandı | `CinethosBackupCodec.encode` (`LATEST_BACKUP_VERSION=4`) |
| Önizleme: geçerlilik/sürüm/profil/kayıt sayıları, MERGE vs REPLACE_ALL | Uygulandı | `JsonBackupService.inspect` → `FilePreview` (`added/updated/unchanged/removed`) |
| Açık yıkıcı onay | Uygulandı | REPLACE_ALL → `AlertDialog`; servis `confirmed=false` ise `CONFIRMATION_REQUIRED` |
| Transactional rollback | Uygulandı | Room transaction + hata hâlinde snapshot'ın `replaceAll` ile geri yazılıp doğrulanması |
| Bozuk/yarım/desteklenmeyen import güvenliği | Uygulandı | `CinethosBackupRepositoryTest`, `JsonBackupServiceTest` |
| İlerleme/başarı/hata durumları | Uygulandı | `BackupUiState` + `BackupFailureCode` |
| CSV/Excel | **Yapılmadı** | Tam ilişkisel yedek değiller; web'deki kapsam Kotlin'de yok. Uydurma kapsam sunulmadı. |

## 5. N-05 kabul ölçütleri ve durum

| Ölçüt | Durum | Kanıt |
|---|---|---|
| TMDB veri kaynağı, sayfalama, arama, film/dizi keşfi, detay | Uygulandı | `TmdbApi`, `TmdbCatalogRepository`, `CatalogScreen`, `MediaDetailsScreen` |
| Güvenli kimlik yapılandırması | Uygulandı | Gradle property/env → `BuildConfig`; depoya yazılmıyor |
| Açık eksik-yapılandırma durumu | Uygulandı | `CatalogError.NotConfigured` + ekran metni |
| Yerel kalıcılık ve çevrimdışı geri dönüş | Uygulandı | `catalog_cache` (Room v2), cache-first fallback |
| Poster önbelleği/placeholder/iptal | Uygulandı | Coil `AsyncImage` + `ColorPainter` placeholder, LazyColumn iptali |
| Öneri kuralları | Kısmi port | 15 ağırlığın tamamı; `lovedSim` nötr 0.5 (web feature indeksi taşınmadı) |
| Profil izolasyonu, hidden/disliked | Uygulandı | `LocalRecommendationUseCase`, `TasteProfileBuilder` |
| Oran sınırı ve ağ hataları | Uygulandı | 429 + `Retry-After`, soğuma; ağ hatasında önbellek |

## 6. Doğrulama

- `./gradlew assembleDebug testDebugUnitTest` — ayrıntı için migration planı §11'e bakın.
- Testler: JSON v1–v4 round-trip, bozuk/gelecek sürüm, rollback, profil izolasyonu, sayfalama
  eşlemesi, 429/401/ağ hatası, çevrimdışı önbellek, öneri ağırlıkları ve hidden/disliked.
  Dosyalar: `CinethosBackupRepositoryTest`, `JsonBackupServiceTest` (SAF gateway, önizleme diff,
  onaysız import, boş/bozuk/gelecek sürüm, enjekte edilmiş apply hatasında rollback),
  `TmdbPagingMappingTest`, `RecommendationEngineTest`, `LocalRecommendationUseCaseTest`.
- **Yapılmayanlar:** gerçek cihaz/emülatör, gerçek SAF belge sağlayıcısı, canlı TMDB anahtarı,
  gerçek kullanıcı yedeği. Bunlar "doğrulanmadı" olarak raporlanır.

## 7. Açık işler

1. `lovedSim` için web'in sevilen-içerik özellik indeksi taşınmalı (şu an nötr).
2. CSV/Excel kapsamı ancak kanonik kapsam Kotlin'e taşınırsa eklenebilir.
3. UX onayı: alt bar sırası, keşfet ekranı yerleşimi, detay ekranı eylemleri.
4. N-03 (yerel katalog yazma akışları) tamamlanınca detay ekranına durum/puan eylemleri eklenebilir.
