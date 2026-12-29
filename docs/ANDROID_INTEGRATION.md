# Android — TMDB Proxy Entegrasyonu

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

İlgili belgeler: `docs/TMDB_PROXY.md`,
`docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`,
`docs/ANDROID_NATIVE_PROXY_DEPLOY.md`,
`docs/ANDROID_NATIVE_PROXY_SECURITY_REVIEW.md`,
`docs/ANDROID_NATIVE_DATA_MAPPING.md`, `docs/ANDROID_UI_STATE_CONTRACT.md`.

## 1. Yapılandırma

- **Tek giriş:** `TMDB_PROXY_BASE_URL` (Gradle property, `gradle.properties`
  veya ortam değişkeni). Değer boşsa `TMDB_PROXY_MODE=false`; uzak katalog
  kapalıdır ve UI dürüst "TMDB bağlı değil" durumunu gösterir.
- BuildConfig'e yalnız `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`,
  `TMDB_PROXY_MODE` yazılır. **TMDB anahtarı/token'ı APK'ya girmez.**
- `TmdbConfig.isValidProxyBaseUrl`:
  - boş, geçersiz URL, kullanıcı bilgisi (`user:pass@`), sorgu veya fragman → red;
  - üretimde yalnız `https`;
  - `http` yalnız `allowInsecureLoopbackForTests=true` (test) ve loopback host
    (`localhost`, `127.0.0.1`, `::1`); `fromBuildConfig()` bu bayrağı açmaz.
- Manifest: `allowBackup="false"`, `usesCleartextTraffic` açık değil; `targetSdk 35`.

## 2. İstek sözleşmesi (`TmdbApi`)

- `GET <base>/api/tmdb?path=<tmdb-yolu>&<parametreler>`.
- Kimlik başlığı/parametresi gönderilmez; `Accept: application/json`.
- OkHttp: `followRedirects(false)`, `followSslRedirects(false)`; 3xx erişim
  koruması (SSO/Deployment Protection) sayılır.
- Zaman aşımları: connect 15 sn, read 20 sn, call 30 sn.
- Endpoint eşlemeleri:
  - `search/multi` (`query, page, language, include_adult=false`)
  - `discover/{movie|tv}` (`page, language, sort_by, include_adult, vote_count.gte=50` + `extra`: tür, tarih, oy, sağlayıcı vb.)
  - `details`: `{mediaType}/{id}?language&append_to_response=credits`; ardından
    ayrı `{mediaType}/{id}/similar` ve `/{recommendations}` (hata olsa da detay
    yine döner).
  - `trending/all/week`, `discover` gems sorgusu (`DiscoverGems`).
- Poster/backdrop URL: `TmdbConfig.posterUrl` → `<imageBaseUrl>/<size>/<path>`.
  Boş path → `null`; UI placeholder/fallback kullanır.

## 3. Kaynak, cache ve hata davranışı

### Kaynak başlığı

| `X-CineTrack-Source` | `TmdbApi` sonucu | Canlı mı? |
| --- | --- | --- |
| `live` | Başarı, gövde döner | Evet |
| `demo` | `CatalogError.DemoData` | Hayır |
| `stale-cache` | `CatalogError.StaleCache` | Hayır |
| `error` | `CatalogError.Server(code)` | Hayır |
| eksik/bilinmeyen (ör. SSO HTML 200) | `CatalogError.UnexpectedSource` | Hayır |

### HTTP durum eşlemesi

| Durum | Hata |
| --- | --- |
| 3xx | `AccessProtected` |
| 401/403 | `Unauthorized` |
| 404 | `NotFound` |
| 429 | `RateLimited(retryAfter)`; istemci cooldown (`Retry-After` veya 10 sn) uygular, süre dolmadan ağa çıkmaz |
| 5xx / diğer | `Server(code)` |
| Ağ/DNS/timeout | `Network(offline)` |
| Bozuk JSON / beklenmeyen yapı | `Parse` |

Tüm `CatalogError.userMessage` değerleri kullanıcıya güvenli metin döner; URL,
sorgu veya kimlik içermez.

### Cache

- `TmdbCatalogRepository` başarılı yanıtı Room `CatalogCacheEntity`'ye yazar;
  TTL 7 gün, yazımda `pruneCached`.
- Ağ hatası / 5xx / `stale-cache` durumunda önbellek varsa
  `CatalogResult.Success(fromCache=true, staleReason=...)` döner; UI bunu
  "önbellekten/bayat" olarak işaretler. Demo, kimlik reddi, parse ve erişim
  koruması önbellekten **dönmez**.
- `remember` yazımı best-effort'tur; canlı yanıtı bozmaz.
- `request`/`requestDetail` ve önbellek okuma/yazmada `CancellationException`
  yeniden fırlatılır (`0fe43b1`).

### Ekran durumları

- `TmdbCatalogGateway`: `CatalogLoadState` ve `RecommendationLoadState`
  taşır; `TmdbScreenDataFlowTest`, `TmdbDetailsRepositoryTest`,
  `DiscoverGenreServerFilterTest`, `GemsMergedDiscoverTest` ekran akışlarının
  hata/boş/önbellek durumlarını çevrimdışı doğrular.
- ViewModel/süreç ölümü: `DiscoverViewModel`, `LibraryViewModel`,
  `SavedStateHandle`; testler ekran durumu ve geri yükleme için mevcut.
  Gerçek süreç ölümü cihazda **NOT RUN**.

## 4. Veri modeli eşlemesi

- `TmdbMapper`: `mediaType` yoksa fallback; `id <= 0` atlanır; bilinmeyen tür
  atlanır; başlık boşsa "Başlık yok"; yıl `YYYY` önekinden; oy/popülerlik
  varsa; poster `null` olabilir.
- Detay: tür adları, süre, sezon/bölüm, koleksiyon id, kadro ilk 10, ekip ilk
  15, benzer/önerilen listeleri `mapNotNull` ile güvenli.
- Öneri: `CandidateEnricher` detaydan oyuncu/ekip/koleksiyon/süre/anahtar
  kelimeleri alır; `CandidatePoolCollector` film ve dizi için ayrı 500 aday
  hedefler; `LovedSimilarity` gerçek sevilen içerik benzerliği hesaplar.
  Zenginleştirme `ENRICH_LIMIT` + semafor ile sınırlıdır ve bir detay hatası
  adayı summary-only olarak korur.

## 5. Test durumu

Yerel (Round 22.4): **460 test / 0 hata / 0 atlama**
(`:app:testDebugUnitTest -PtmdbLiveExclude=true`, BUILD SUCCESSFUL).
`:app:lintDebug` ve `:app:assembleDebug` sonuçları final raporda.
İlgili sınıflar: `TmdbProxyModeTest`, `TmdbResilienceTest`,
`TmdbDetailsRepositoryTest`, `TmdbDetailsConcurrencyTest`,
`TmdbCredentialBoundaryTest`, `CatalogDiagnosticsTest`,
`TmdbGatewayCancellationTest`, `SeriesEpisodeCountSaveTest`,
`DiscoverViewModelOrchestrationTest`, `ScreenViewModelStateTest`,
`GoldenRecommendationQualityTest`, `TmdbScreenDataFlowTest`,
`TmdbPagingMappingTest`, `MediaImageUrlTest`, `GemsMergedDiscoverTest`,
`DiscoverGenreServerFilterTest`, `TmdbLiveIntegrationTest` (yalnız ayrı canlı iş).

Gerçek cihaz/emülatör ve canlı TMDB bu turda doğrulanmadı:
**NOT RUN / BLOCKED**.

## 6. Canlı entegrasyon için kalan adımlar

1. Vercel Production'da `TMDB_API_KEY` (B-1).
2. Mobilin erişebileceği HTTPS adres / Deployment Protection kararı (B-2).
3. `node scripts/check-tmdb-proxy.mjs https://<adres>` → çıkış 0 + `source=live`.
4. GitHub `TMDB_PROXY_BASE_URL` (B-3) → `android.yml` canlı adımı PASSED.
5. Proxy'li APK ile cihazda/emülatörde: keşfet, arama, detay, oyuncu, öneri,
   poster, çevrimdışı önbellek, hata/retry akışları.
6. Canlı bağlantı kesilince önbellek gösterimi ve "bayat" işaretinin doğruluğu.

Ayrıntı: `docs/BLOCKED_EXTERNAL_TASKS.md`.

## 7. Bilinen istemci teknik borcu

- P2-4/P2-5/P2-6 Round 22.4'te kapandı: `enqueue` +
  `suspendCancellableCoroutine` + `Call.cancel()`, 4 MiB akışlı gövde sınırı
  (`ResponseTooLarge`), `runSuspendCatching` ile iptal yayılımı.
- Kalan P2: 500+ aday/UI performans ölçümleri yapılmadı; release yapılandırması
  (ayrı signing/minify/store) Play öncesi ele alınmalı.
- Kalan P3: gerçek kullanıcı öneri kalibrasyonu, TalkBack/büyük yazı/rotasyon
  cihaz doğrulaması.
- Canlı TMDB adresi olmadan `fromBuildConfig()` daima `TMDB_PROXY_MODE=false`
  üretir; bu bir hata değil, dürüst kapalı durumdur.

## 8. Round 22.4 istemci değişiklikleri

- **Ağ güvenilirliği:** `TmdbApi` async çağrı, iptal, 4 MiB akışlı okuma,
  timeout/4xx/5xx/boyut ayrımı, PII'siz tanılama, detayda paralel
  similar/recommendations (`TmdbDetailsConcurrencyTest`).
- **İptal sözleşmesi:** `TmdbCatalogGateway`, `CinethosApp`, `BackupScreen`
  `runSuspendCatching` kullanır; `DiscoverViewModel` iptalde busy/loading
  temizler, geçici `Loading/Content/Empty/Error` durumlarını süreç sonrası
  `Idle` başlatır; `NotConfigured/Offline/Unavailable` korunur.
- **Öneri:** `isLoved` yalnız tamamlanmış ve puansız/≥8.0 puanlı yapıları
  sevilen sayar; `RecommendationMetrics` + sentetik altın fixture eklendi
  (ağırlık değişikliği yok). Ayrıntı: `docs/RECOMMENDATION_ENGINE.md`.
- **Test altyapısı:** `BackupStartupTest` teardown sırası düzeltildi (Compose
  dispose → DB close); `TmdbScreenDataFlowTest` paralel detay isteklerini yol
  tabanlı dispatcher ile karşılar.
- **Gerçek cihaz belirteci:** Canlı TMDB ve cihaz/emülatör doğrulaması hâlâ
  **BLOCKED / NOT RUN**; API anahtarı istemcide yoktur.
