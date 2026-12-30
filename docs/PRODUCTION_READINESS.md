# Cinethos — Production Readiness Kontrol Listesi (ANDROID_NATIVE)

Tarih: Round 22.4 (Aralık 2026). Bu belge **gerçek durumu** planlanan işten
ayırır. Durum etiketleri: `DONE`, `PARTIAL`, `PLANNED`, `BLOCKED`, `NOT RUN`.

> Gerçek cihaz / emülatör doğrulaması ve canlı TMDB uçtan uca akışı bu turda
> yapılmadı. Aşağıdaki tüm "DONE" maddeleri çevrimdışı kod, test veya belge
> kanıtına dayanır; canlı kullanıcı deneyimi kanıtı değildir.

## 1. Ağ ve veri güvenilirliği

| # | İş | Durum | Öncelik | Dosyalar | Test kanıtı | Dış bağımlılık | Boyut |
| --- | --- | --- | --- | --- | --- | --- | --- |
| A1 | OkHttp cooperative cancellation (`enqueue` + `suspendCancellableCoroutine` + `call.cancel()`) | DONE | P2 | `core/network/TmdbApi.kt` | `TmdbResilienceTest` (gecikmeli gövde iptali, OkHttp `Call.cancel` doğrulaması), `TmdbProxyModeTest` | Yok | M |
| A2 | İstemci yanıt gövdesi sınırı (4 MiB, akışlı okuma, kaynak kapatma) | DONE | P2 | `TmdbApi.kt`, `CatalogError.kt` | `oversizedResponseIsRejectedWithTypedErrorAndCacheIsNotPoisoned`, `invalidJsonAndEmptyLiveBodyAreParseFailures` | Yok | S/M |
| A3 | Gateway / ViewModel / UI iptal güvenliği; `CancellationException`'ı yutmama | DONE | P2 | `core/coroutines/SuspendCatching.kt`, `ui/contract/TmdbCatalogGateway.kt`, `ui/viewmodel/DiscoverViewModel.kt`, `ui/CinethosApp.kt`, `ui/screens/BackupScreen.kt` | `seriesEpisodeCountSaveTest`, `TmdbGatewayCancellationTest`, `DiscoverViewModelOrchestrationTest`, `TmdbResilienceTest` | Yok | M |
| A4 | Hata sınıflandırması: offline, timeout, 4xx, 5xx, SSO/erişim, parse, boyut, rate limit, demo, stale, iptal | DONE | P2 | `CatalogError.kt`, `TmdbApi.kt`, `TmdbCatalogRepository.kt` | `CatalogDiagnosticsTest` (15 kategori ayrı kod), `TmdbResilienceTest`, `TmdbProxyModeTest` | Yok | M |
| A4b | Kullanıcıya stack trace/URL/sır göstermeme; retry davranışı | DONE | P2 | `CatalogError.kt`, `DiscoverViewModel.kt` | `everyUserFacingMessageStaysCredentialFree`, `CatalogDiagnosticsTest` | Yok | S |
| A5 | Detay ekranı bağımsız okumalarını paralelleştirme | DONE | P2 | `TmdbApi.kt` (`details`) | `TmdbDetailsConcurrencyTest` (ikisi aynı anda uçuşta), `TmdbDetailsRepositoryTest` | Yok | S |

## 2. TMDB proxy ve güvenlik

| # | İş | Durum | Öncelik | Dosyalar | Test kanıtı | Dış bağımlılık | Boyut |
| --- | --- | --- | --- | --- | --- | --- | --- |
| B1 | Kök/standalone handler davranış parity'si | DONE | P2 | `api/[...path].ts`, `tmdb-proxy-service/api/[...path].ts` | `tmdb-proxy-round22.3-parity.test.mjs`, `tmdb-proxy-round22.4-rate-limit-store.test.mjs` | Yok | S |
| B2 | Upstream redirect, SSRF, header, path traversal, MIME, body/timeout/rate limit kontrolleri | DONE (çevrimdışı) | P1 | `src/server/tmdb-proxy.ts` (+ ayna), `src/server/security.ts` (+ ayna) | `tmdb-proxy-security`, `round22`, `round22.2`, `round22.3`, `round22.4`, `image-proxy-hardening` | Firewall kuralı yapılandırma düzeyinde doğrulandı; gerçek istek/SSO uçtan uca doğrulaması BLOCKED | M |
| B3 | Hata yanıtlarında hassas upstream bilgisi sızmaması; güvenli CORS/cache | DONE (çevrimdışı) | P1 | `src/server/tmdb-proxy.ts`, `security.ts` | `R22.4` secret-leak/redirect testi; önceki redaksiyon testleri | Yok | S |
| B4 | Rate limit başlıklarının efektif limit ile tutarlılığı | DONE | P2 | `api/[...path].ts`, standalone handler, `security.ts` | `tmdb-proxy-round22.2`, `R22.4` maliyet parity testi | Yok | S |
| B5 | `RateLimitStore` portu + `InMemoryRateLimitStore` + fail-closed sözleşme | DONE | P2 | `src/server/security.ts` (+ ayna), handler'lar | `R22.4` 4 sözleşme testi | Yok | S |
| B6 | Deployment-geneli Redis/Upstash atomik adaptörü | BLOCKED | P2 | Gelecek adaptör | Sözleşme testleri hazır; adaptör testi yok | Redis/Upstash hesabı + kullanıcı onayı | M/L |
| B7 | Proxy kaynağı tek kaynak + ayna senkronizasyonu | DONE | P3 | `scripts/sync-tmdb-proxy.mjs` | `node scripts/sync-tmdb-proxy.mjs --check`; `R22.4` drift testi | Yok (tek paket yapısı korunuyor) | S |
| B8 | Canlı proxy / TMDB doğrulaması | BLOCKED | P1 | — | `check-tmdb-proxy.mjs` çalıştırılmadı (adres yok) | Vercel SSO/Deployment Protection + `TMDB_API_KEY` + adres | S kod + dış ayar |

## 3. Öneri motoru

| # | İş | Durum | Öncelik | Dosyalar | Test kanıtı | Dış bağımlılık | Boyut |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C1 | `isLoved` düşük puanlı tamamlanmış yapıyı sevilen saymama | DONE | P2 | `TasteProfileBuilder.kt` | `completedLowRatingIsNotTreatedAsLoved` | Yok | S |
| C2 | Ölçülebilir kalite metrikleri (Precision/Recall/NDCG@K, coverage, tür çeşitliliği, film/dizi dengesi, unique) | DONE | P2 | `RecommendationMetrics.kt` | `metricsReflectPerfectRankingAndBalancedMedia` | Yok | M |
| C3 | Sentetik altın fixture + deterministik sıra/skor + dışlama/tekrar/çeşitlilik testleri | DONE | P2 | `GoldenRecommendationQualityTest.kt` | 4 profil / 12 aday; tüm eşikler geçti | Yok | M |
| C4 | Gerçek kullanıcı verisiyle kalibrasyon | PLANNED | P3 | — | Yok | Gerçek kullanım verisi | L |
| C5 | Canlı TMDB ile 500/500 aday zenginleştirme ve HTML parity | BLOCKED | P1 | — | Yok | Canlı TMDB (B1-B3) | M/L |

Ayrıntı: `docs/RECOMMENDATION_ENGINE.md`.

## 4. Performans ve ölçeklenebilirlik

| # | İş | Durum | Öncelik | Kanıt / not |
| --- | --- | --- | --- | --- |
| D1 | Detay ekranı 3. istek turunu kaldırma (taban + paralel similar/recommendations) | DONE | P2 | `TmdbDetailsConcurrencyTest`: maksimum eşzamanlı 2; gerçek gecikme ölçümü yapılmadı |
| D2 | Response body'nin sınırlı belleğe alınması | DONE | P2 | 4 MiB üst sınır; büyük gövde reddedilir |
| D3 | 500+ aday, Coil cache, LazyColumn key, recomposition, JSON parse, ana iş parçacığı ölçümleri | NOT RUN / PLANNED | P2/P3 | Bu turda benchmark/ölçüm yapılmadı; hızlanma iddiası yok |
| D4 | Gereksiz tekrar detay isteği / cache hit oranı ölçümü | NOT RUN / PLANNED | P3 | Mevcut cache davranışı testli; oran ölçülmedi |

## 5. Android state, UI ve erişilebilirlik

| # | İş | Durum | Öncelik | Dosyalar | Test kanıtı |
| --- | --- | --- | --- | --- | --- |
| E1 | İptal edilen katalog/next-page/For You isteğinde busy/loading temizliği ve retry | DONE | P2 | `DiscoverViewModel.kt` | `cancelledCatalogLoadResetsLoadingStateAndAllowsRetry`, `cancelledNextPageAndForYouCallsClearBusyFlagsAndRetry` |
| E2 | Süreç sonrası geçici `Loading`/`Content`/`Empty`/`Error` durumlarını `Idle` başlatma; kalıcı `NotConfigured`/`Offline`/`Unavailable` korunur | DONE | P2 | `DiscoverViewModel.kt` | `DiscoverViewModelOrchestrationTest`, `ScreenViewModelStateTest` |
| E3 | Compose UI / navigasyon / TalkBack / büyük yazı / ekran rotasyonu cihaz doğrulaması | PARTIAL / NOT RUN (cihaz) | P2/P3 | Mevcut ekranlar | Robolectric Compose testleri (`TmdbScreenDataFlowTest`, `BackupStartupTest`, `DesignSystemTest`) geçti; gerçek cihaz ve TalkBack doğrulanmadı |
| E4 | Görsel tasarımı değiştirmeden işlevsel düzeltme | DONE | P3 | Yukarıdaki ViewModel/gateway | Regresyon testleri |

## 6. Güvenlik, gizlilik ve gözlemlenebilirlik

| # | İş | Durum | Öncelik | Kanıt |
| --- | --- | --- | --- | --- |
| F1 | PII'siz yapılandırılmış tanılama olayları (requestId, endpointClass, status, source, errorCode, durationMs, rateLimited) | DONE (kod + test) | P2 | `CatalogDiagnostics.kt`, `CatalogDiagnosticsTest`; varsayılan sink `NoOpCatalogDiagnosticsSink`; dış servis yok |
| F2 | İstemci ağ güvenliği: HTTPS, redirect kapalı, cleartext kapalı, `allowBackup=false` | DONE (yapılandırma + test) | P1 | Manifest: `allowBackup=false`, `networkSecurityConfig`/`usesCleartextTraffic` yok; `targetSdk 35` cleartext varsayılanı kapalı; `TmdbProxyModeTest` |
| F3 | Release/debug ayrımı | PARTIAL | P2 | Debug CI imzası opsiyonel; release `minifyEnabled=false`, ayrı release signing yok (Play dışı); release APK cihaz testi yok |
| F4 | APK/DEX sır taraması | DONE (yerel) / CI | P1 | 14 MB debug APK; BuildConfig kimlik alanı yok; `classes*.dex` JWT deseni ve `TMDB_*` sır alanı yok; `android.yml` push'ta yineler |
| F5 | Harici hata raporlama servisi | PLANNED (kapsam dışı) | P3 | Sink arayüzü test edilebilir; kullanıcı isteği olmadan servis eklenmedi |

## 7. Test ve CI

| # | İş | Durum | Öncelik | Kanıt |
| --- | --- | --- | --- | --- |
| G1 | Android birim/repository/gateway/ViewModel/Compose testleri | DONE (yerel) | P1 | `:app:testDebugUnitTest -PtmdbLiveExclude=true`: **460 test / 0 hata / 0 atlama** |
| G2 | Node proxy güvenlik/parity/rate-limit testleri | DONE (yerel) | P1 | `npm test`: **1135 test / 70 suite / 0 hata / 0 atlama**; `npm run lint` PASSED |
| G3 | Android lint + debug APK | DONE (yerel) | P1 | `:app:lintDebug` + `:app:assembleDebug` BUILD SUCCESSFUL (2m 07s); 14 MB debug APK |
| G4 | Privacy/secret gate + dependency audit | DONE | P1 | `npm run check:privacy` temiz; kök + standalone `npm audit --omit=dev --audit-level=high` 0 bulgu; `sync-tmdb-proxy.mjs --check` temiz |
| G5 | GitHub Actions push/PR işleri | PENDING → doğrulanacak | P1 | Push sonrası run'lar raporlanır |
| G6 | Emülatör instrumentation | NOT RUN (yerel) / CI | P1 | CI push işi; yerel emülatör yok |
| G7 | Canlı TMDB testi | BLOCKED / SKIPPED/NOT CONFIGURED | P1 | `TMDB_PROXY_BASE_URL` yok; Vercel SSO |

## 8. Dokümantasyon

| # | Belge | Durum |
| --- | --- | --- |
| H1 | `TECHNICAL_AUDIT.md`, `ARCHITECTURE.md`, `TMDB_PROXY.md`, `SECURITY.md`, `TEST_STRATEGY.md`, `ANDROID_INTEGRATION.md`, `ROADMAP.md`, `BLOCKED_EXTERNAL_TASKS.md` Round 22.4 güncellemeleri | DONE |
| H2 | `RECOMMENDATION_ENGINE.md` | DONE |
| H3 | `PRODUCTION_READINESS.md` (bu belge) | DONE |

## 9. Dış hizmet gerektiren işler

1. **B-1:** Vercel Production'da `TMDB_API_KEY` (Sensitive) — BLOCKED.
2. **B-2:** Mobilin erişebileceği HTTPS proxy adresi / Deployment Protection
   kararı (SSO'yu aşmak veya token gömmek yasak) — BLOCKED.
3. **B-3:** GitHub `TMDB_PROXY_BASE_URL` değişkeni — BLOCKED.
4. **B-4:** Vercel Firewall/WAF IP sınırı — DONE (salt okunur aktif yapılandırma doğrulaması). Vercel aktif config v2, `2026-12-21T14:18:32Z`: `/api/` path koşulunda IP anahtarlı `fixed_window`, 60 istek / 60 saniye, `deny`; kural `Cinethos TMDB API per-IP rate limit` aktif ve valid. Bu, kuralın yapılandırıldığını kanıtlar; gerçek trafik üzerinde enforcement/SSO testi anlamına gelmez.
5. **B-5:** Gerçek cihaz/emülatörde canlı akış doğrulaması — NOT RUN/BLOCKED.
6. **B-6:** Redis/Upstash küresel rate-limit deposu — BLOCKED (port + bellek
   adaptörü + fail-closed sözleşme DONE; harici hesap kurulmadı).
7. **B-7:** Google Play imzalama / mağaza — BLOCKED.
8. **B-8:** Alan adı/DNS — BLOCKED (isteğe bağlı).
9. **B-9:** `master` Kotlin derleme hatası — düzeltme PR #82 açıldı; merge edilmedi. PR #71'e dokunulmadı.

Ayrıntı: `docs/BLOCKED_EXTERNAL_TASKS.md`.

## 10. Kalan teknik borç (öncelik sırasıyla)

- **P0-1 (PR AÇIK):** `master` `CinethosExploreViewModel.kt:27` hatalı kaçışlı
  string literal nedeniyle PR #71 merge-ref Android işlerini kırmızı tutuyordu.
  Tek satırlık düzeltme PR #82'de hazır; merge ve yeşil CI henüz doğrulanmadı.
- **P1-1 (BLOCKED):** Canlı TMDB/Android uçtan uca akış gerçek cihazda
  doğrulanmadı.
- **P2-1 (BLOCKED):** Deployment-geneli rate limit; `RateLimitStore` portu hazır,
  Redis/Upstash adaptörü kullanıcı onayı bekliyor.
- **P2-2 (PARTIAL):** Release yapılandırması (ayrı signing/minify/store dağıtımı)
  Play öncesi ele alınmalı.
- **P2-3 (PLANNED):** Proxy kaynağının tek fiziksel kaynağa indirilmesi; şu an
  ayna + `--check` ile korunuyor.
- **P2-4 (NOT RUN):** 500+ aday ve UI performans ölçümleri/benchmark'ları;
  ölçüm olmadan optimizasyon iddiası yok.
- **P3-1 (PLANNED):** `maintenance.yml` push kapsamı; Vercel/Express env sıfır
  davranışı için tek normalizasyon yardımcısı.
- **P3-2 (PLANNED):** Gerçek kullanıcı verisiyle öneri kalibrasyonu ve HTML
  parity korelasyonu.
- **P3-3 (NOT RUN):** TalkBack, büyük yazı, rotasyon ve gerçek cihaz UI
  doğrulaması.

## 11. Önerilen sonraki aşama

1. B-1/B-2/B-3'ü tamamlayıp `node scripts/check-tmdb-proxy.mjs https://<adres>`
   çıkış 0 + `source=live` kanıtını al; ardından gerçek cihazda canlı TMDB
   akışını doğrula (B-5).
2. `RateLimitStore` için onayla Redis/Upstash adaptörü ekle; aynı sözleşme
   paketini sahte uçla koştur; fail-closed davranışı koru.
3. 500+ aday ve UI için ölçülebilir benchmark tabanı oluştur; yalnız ölçümle
   doğrulanan optimizasyonları uygula.
4. Gerçek kullanıcı verisi (rıza/anonimleştirme ile) sağlanırsa öneri
   kalibrasyonu ve HTML parity çalışması yap.
5. PR #82'yi inceleyip master'a güvenli biçimde birleştir; ardından PR #71'in
   merge-ref Android işlerini yeniden çalıştır. PR #71'in kendisini değiştirme.

## 12. Varsayım – gerçek ayrımı

| İfade | Tür | Kanıt / sınır |
| --- | --- | --- |
| Android iptali OkHttp çağrısını iptal eder | Gerçek (test) | `TmdbResilienceTest`, `TmdbDetailsConcurrencyTest` |
| 4 MiB üstü yanıt reddedilir, cache kirlenmez | Gerçek (test) | `TmdbResilienceTest` |
| Gateway/ViewModel iptali yutmaz | Gerçek (test) | `TmdbGatewayCancellationTest`, `DiscoverViewModelOrchestrationTest` |
| Tanılama olayları PII/URL/secret içermez | Gerçek (test) | `CatalogDiagnosticsTest` |
| Rate limit deposu hatası fail-closed 503 döner | Gerçek (test/sözleşme) | `InMemoryRateLimitStore` + `R22.4` payload testi; gerçek Redis adaptörü yok |
| Öneri sırası/skoru deterministik ve eşikleri geçer | Gerçek (sentetik fixture) | `GoldenRecommendationQualityTest` |
| Öneri motoru gerçek kullanıcılarda kaliteli | **Doğrulanmadı** | Gerçek veri yok; `PLANNED` |
| Canlı TMDB Android'de çalışıyor | **Doğrulanmadı** | Vercel SSO + adres yok; `BLOCKED` |
| 500+ adayda performans hedefi karşılandı | **Ölçülmedi** | Benchmark yok; `NOT RUN` |
| Emülatör/cihazda UI akışı çalışıyor | **Doğrulanmadı** | Yerel emülatör yok; CI push işi beklenir |
