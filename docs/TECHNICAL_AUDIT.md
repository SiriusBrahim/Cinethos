# Cinethos — Kapsamlı Teknik Denetim (Round 22.3)

Tarih: 2026-12-29
Dal: `ANDROID_NATIVE` (yalnız bu dalda çalışıldı)
Tur başı uzak uç: `b4bda80656a90bb19b241007753d80912defbc17`
`master` ucu (değişmedi): `8d692fbbed4c683ef57719f263bcf90d633fb8a6`
PR #71: açık, draft; birleştirilmedi, değiştirilmedi.

Bu turdaki kod commit'leri:

- `f6b590d` — `security(proxy): align handlers and block upstream redirects`
- `0fe43b1` — `fix(android): propagate coroutine cancellation in TMDB repository`
- `5fad699` — `docs(audit): add comprehensive audit, proxy and Android readiness docs`
- `f916122` — uzak daldan gelen 3 SVG/MIME sertleştirme commit'inin merge'ü
  (`13196fd`, `8b13840`, `50efba1`); `tmdb-proxy.ts` iki kopyada da güncellendi.
- `bd01500`, `d1076bb`, `e283391` — uzak daldan gelen Android iptal düzeltmeleri
  (`TmdbApi.decode/details`, `TmdbCatalogRepository`, test); çakışma bizim daha
  geniş düzeltmemizle tek testte birleştirildi (`41d11fe` merge).

Son commit SHA'sı raporun sonundadır.

## 1. Yöntem ve kanıt sınırı

İncelenen alanlar: `src/server/` proxy güvenliği, `api/[...path].ts`,
`tmdb-proxy-service/`, Android `core/network` + repository + gateway,
`.github/workflows/`, mevcut denetim ve yol haritası belgeleri.

Çalıştırılan yerel kontroller (JDK 21.0.13.1, Android SDK 35, Gradle wrapper):

| Kontrol | Sonuç | Not |
| --- | --- | --- |
| `npm test` | **1128 / 1128 PASSED** | 0 failed, 0 skipped; data-guard OK |
| `npm run test:taste` | **440 / 440 PASSED** | 0 failed, 0 skipped |
| Proxy + görsel odak testleri (6 dosya) | **49 / 49 PASSED** | Yeni `round22.3-parity` + uzak SVG testi dahil |
| `npm run lint` | **PASSED** | eslint `--max-warnings 0` + iki `tsc` |
| `npm ci --prefix tmdb-proxy-service` | **PASSED** | 14 paket; 0 güvenlik açığı |
| `npm audit --omit=dev --audit-level=high` | **PASSED** | Kök ve standalone: 0 bulgu |
| Android `:app:testDebugUnitTest` (canlı hariç) | **439 test / 0 hata / 0 atlama** | 69 XML dosyası |
| Android `:app:lintDebug` | **PASSED** | Yeni hata yok |
| Android `:app:assembleDebug` | **PASSED** | `app-debug.apk` ~14 MB |

Kanıtlanamayanlar: CI iş logları bu hesapta 403 döner; Vercel paneli/ayarları
yoktur; `TMDB_PROXY_BASE_URL` tanımlı değildir; cihaz/emülatör bu ortamda
çalıştırılmadı. Bu işler aşağıda ayrıca işaretlidir.

## 2. Durum özeti

| Alan | Durum | Kanıt |
| --- | --- | --- |
| Kök ve standalone proxy kaynakları | **DONE** | `security.ts` ve `tmdb-proxy.ts` bayt-bayt aynı; parity testi |
| İki Vercel handler'ın hız sınırı davranışı | **DONE** | Ortak `SlidingWindowRateLimiter`; status kotayı tüketmiyor |
| `_vercel_share` önizleme parametresi | **DONE** | Kök handler artık yok sayıyor; test |
| Upstream redirect güvenliği | **DONE** | `redirect: 'manual'`; 302 testi |
| Görsel proxy SVG/aktif içerik reddi | **DONE** | Uzak dal commit'leri + `image-proxy-hardening.test.mjs`; raster MIME allowlist |
| Android iptal (cancellation) davranışı | **DONE** | `CancellationException` yeniden fırlatılıyor; test |
| APK'da TMDB sırrı olmaması | **DONE (önceki turlar + CI)** | BuildConfig/DEX taraması workflow'da; bu tur APK yeniden tarandı sayılmaz |
| Canlı TMDB / Android uçtan uca | **BLOCKED** | Vercel SSO 302 + `TMDB_BASE_URL` yok; canlı test SKIPPED |
| Küresel (deployment-wide) rate limit | **PLANNED / BLOCKED** | Yalnız bellek içi sayaç; Redis/Upstash yok |
| Faz 5 öneri motoru | **PARTIAL** | `LovedSimilarity`, `CandidateEnricher`, 500 aday havuzu kodu var; gerçek veriyle HTML parity çalıştırılmadı |
| PR #71 merge-ref derlemesi | **BLOCKED** | `master` kaynaklı Kotlin sözdizimi hatası; bu dalda düzeltilemez |
| Emülatör / cihaz testleri | **NOT RUN (yerelde)** | CI push işi commit sonrası koşar |
| İstenen denetim dokümanları | **DONE** | Bu dosya + 7 ilgili dosya |

## 3. P0 – P3 bulguları

Her bulgu için alanlar: sorun, çözüm, dosyalar, bağımlılık, test, büyüklük,
dış sistem, durum.

### P0-1 — PR #71 merge-ref Android derlemesi başarısız (BLOCKED)

- **Mevcut durum:** `27909c6` ve `b4bda80` için PR işleri açık ara kırmızı:
  `Native Android APK` → `Assemble native debug APK`; `Android Emulator Tests` →
  `Build fixture, native and instrumentation APKs` / `Build app and instrumentation APKs`.
  Aynı SHA'nın `Cinethos CI` ve `Maintenance` PR işleri yeşil.
- **Tespit:** PR #71 merge-ref (`25f0858` / güncel merge) `master`'ın
  `android/app/src/main/java/app/cinethos/mobile/explore/CinethosExploreViewModel.kt`
  dosyasını ekler. 27. satırda Kotlin dizesi içinde `\\"` (çift ters bölü + tırnak)
  vardır; `\\` kaçışından sonra gelen `"` dizeyi kapatır ve satırın geri kalanı
  kod olarak ayrıştırılır. Dosya `ANDROID_NATIVE` ağacında yoktur; yalnız
  `master` katkısıyla merge ağacına girer. Bu yüzden dalın kendi push derlemesi
  yeşilken PR derlemesi düşer.
- **Çözüm:** `master` sahibi hatayı kendi dalında düzeltmeli (ya da PR #71
  kapsamı ayrıca ele alınmalı). Bu görevin sınırları `master` ve PR #71'e
  müdahaleyi yasaklar.
- **Dosyalar:** `master`: `android/app/src/main/java/app/cinethos/mobile/explore/CinethosExploreViewModel.kt:27`.
- **Bağımlılık:** `master` dalı sahibi / PR #71 politikası.
- **Test:** Merge ağacında `:app:assembleDebug`; push derlemesi + PR derlemesi.
- **Büyüklük:** S (tek satır), fakat yetki dışı.
- **Dış sistem:** GitHub `master` dalı / PR #71.
- **Durum:** **BLOCKED** (kaynak statik incelemeyle kanıtlandı; merge-ref
  derlemesi bu turda yeniden koşulmadı).

### P1-1 — Canlı TMDB ve Android uçtan uca akış doğrulanmadı (BLOCKED)

- **Mevcut durum:** Proxy kodu ve istemci çevrimdışı testli; Vercel dağıtımı
  SSO/Deployment Protection arkasında (302) ve `TMDB_PROXY_BASE_URL` yok.
  Üretilen APK'da `TMDB_PROXY_MODE=false`; uzak katalog kapalı.
- **Sorun:** "Canlı veri çalışıyor" kanıtı yok; `tmdb-live.yml` ve Android canlı
  adımı `SKIPPED / NOT CONFIGURED` yazar.
- **Çözüm:** Kullanıcı Vercel'de `TMDB_API_KEY` + mobilin erişebileceği HTTPS
  adresi sağlar; `node scripts/check-tmdb-proxy.mjs https://<adres>` çıkış 0 ve
  `X-CineTrack-Source: live` verir; `TMDB_PROXY_BASE_URL` eklenir; canlı Android
  testi ve APK yeniden koşulur.
- **Dosyalar:** `.github/workflows/android.yml`, `tmdb-live.yml`,
  `android/.../core/network/TmdbLiveIntegrationTest.kt`, `TmdbConfig.kt`.
- **Bağımlılık:** Vercel paneli, DNS/alan adı, `TMDB_PROXY_BASE_URL` GitHub ayarı.
- **Test:** `scripts/check-tmdb-proxy.mjs`; `-PtmdbLiveOnly=true -PtmdbLiveRequire=true`;
  cihazda APK → proxy → TMDB.
- **Büyüklük:** S (kod hazır) + dış ayar.
- **Dış sistem:** Vercel, TMDB anahtarı, GitHub variable/secret.
- **Durum:** **BLOCKED** (ayrıntı: `docs/BLOCKED_EXTERNAL_TASKS.md`).

### P1-2 — Hız sınırı yalnız sıcak instance belleğinde (PARTIAL — port hazır, Redis BLOCKED)

- **Mevcut durum:** `SlidingWindowRateLimiter`, instance başına çalışır; soğuk
  başlangıçta sıfırlanır; Vercel'in birden çok instance'ı ortak kota paylaşmaz.
  IP rotasyonu da sınırı aşabilir. Vercel Firewall/WAF etkinliği doğrulanmadı.
- **Sorun:** Kötüye kullanımda TMDB kotası instance sayısı kadar çoğalabilir.
- **Çözüm:** `RateLimitStore` portu + bellek adaptörü + gelecekte Redis/Upstash
  atomik adaptörü; ortak sözleşme testleri; yapılandırılmış hata durumu.
  Ayrıntılı tasarım §6.A.
- **Dosyalar:** `src/server/security.ts`, `api/[...path].ts`,
  `tmdb-proxy-service/api/[...path].ts`, yeni depo adaptörü, testler.
- **Bağımlılık:** Harici Redis/Upstash hesabı (bu turda kurulmadı).
- **Test:** Aynı sözleşme paketinin bellek ve sahte-uzak adaptörle koşulması;
  eşzamanlı istek yarışı; depo hatası davranışı.
- **Büyüklük:** M/L.
- **Dış sistem:** Evet (Redis/Upstash veya Vercel WAF).
- **Durum:** **PARTIAL** — Round 22.4'te `RateLimitStore` portu, `InMemoryRateLimitStore` adaptörü ve fail-closed 503 sözleşmesi eklendi; deployment-geneli Redis/Upstash adaptörü kullanıcı onayı ve hesap olmadığı için **BLOCKED**.

### P2-1 — Kök ve standalone handler davranış farkı (DONE)

- **Sorun:** Standalone handler `/api/tmdb-status` ve bilinmeyen yolları da
  kotadan düşüyordu; iki handler ayrı inline limiter kopyası taşıyordu. Kök
  handler `_vercel_share` parametresini 400 ile reddediyordu.
- **Çözüm:** İki handler ortak `SlidingWindowRateLimiter` kullanır; yalnız
  `/api/tmdb` ve `/api/tmdb-image` kotayı tüketir; `_vercel_share` yok sayılır.
- **Dosyalar:** `api/[...path].ts`, `tmdb-proxy-service/api/[...path].ts`,
  `src/server/tmdb-proxy.ts` (+ standalone kopyası).
- **Test:** `tests/tmdb-proxy-round22.3-parity.test.mjs` (5 test).
- **Büyüklük:** S. **Dış sistem:** Hayır. **Durum:** **DONE** (`f6b590d`).

### P2-2 — Upstream redirect'i başka origin'e gidebiliyordu (DONE)

- **Sorun:** `fetch` varsayılanı redirect'leri izler; API/görsel proxy'si
  upstream 3xx yanıtında başka hosta istek atabilirdi.
- **Çözüm:** TMDB ve görsel fetch'lerinde `redirect: 'manual'`; 3xx yanıtı
  güvenli hata olarak döner, `Location` istemciye taşınmaz.
- **Dosyalar:** `src/server/tmdb-proxy.ts`, `tmdb-proxy-service/src/server/tmdb-proxy.ts`.
- **Test:** `R22.3: upstream redirects are not followed`.
- **Büyüklük:** S. **Dış sistem:** Hayır. **Durum:** **DONE** (`f6b590d`).

### P2-3 — Android repository iptali hata sanıyordu (DONE)

- **Sorun:** `TmdbCatalogRepository` içindeki `catch (Exception)` ve
  `runCatching`, `CancellationException`'ı `CatalogResult.Failure(Parse)` veya
  boş önbellek sonucuna çeviriyordu. ViewModel kapanırken istek "hata" gibi
  görünebiliyordu.
- **Çözüm:** Sayfa/detay istekleri, önbellek okuma/yazmada iptal yeniden
  fırlatılır; `TmdbApi.decode`/`details` yan yolları da iptali korur (uzak dal
  commit'leriyle birleştirildi). Test:
  `cancellationIsRethrownInsteadOfBecomingAParseFailure`.
- **Dosyalar:** `android/.../data/repository/TmdbCatalogRepository.kt`,
  `TmdbResilienceTest.kt`.
- **Test:** Android birim testi; 439 test yeşil.
- **Büyüklük:** S. **Dış sistem:** Hayır. **Durum:** **DONE** (`0fe43b1`).

### P2-4 — OkHttp çağrısı cooperative iptal ediliyor (DONE)

- **Önceki sorun:** `TmdbApi.get` `withContext(IO)` içinde bloklayan `execute()`
  kullanıyordu; coroutine iptal edilse de çağrı zaman aşımına (30 sn) kadar
  sürebiliyordu.
- **Çözüm:** `enqueue` + `suspendCancellableCoroutine`; iptalde `call.cancel()`;
  OkHttp'nin `IOException` içine sardığı `CancellationException` `cause` ve
  `suppressed` üzerinden tanınır ve normal ağ/parse hatasına dönüşmez.
- **Dosyalar:** `android/.../core/network/TmdbApi.kt`, testler.
- **Test:** `TmdbResilienceTest.cancellingCoroutineCancelsTheUnderlyingOkHttpCall`
  (OkHttp `Call.cancel()` doğrulaması), `cancellationIsRethrownInsteadOfBecomingAParseFailure`,
  `TmdbDetailsConcurrencyTest`.
- **Büyüklük:** M. **Dış sistem:** Hayır. **Durum:** **DONE** (Round 22.4).

### P2-5 — İstemci yanıt gövdesi sınırı (DONE)

- **Önceki sorun:** Proxy 10 MiB sınırı uyguluyordu, ancak Android `body?.string()`
  tüm gövdeyi belleğe alıyordu; yanlış/ele geçirilmiş bir uç büyük gövde
  döndürürse bellek riski oluşuyordu.
- **Çözüm:** `readBoundedBody` akışlı okuma, 8 KiB tampon ve 4 MiB üst sınır;
  aşımda `CatalogError.ResponseTooLarge`; `response.use` gövde ve bağlantıyı
  her yolda kapatır; aşırı gövde cache'e yazılmaz.
- **Dosyalar:** `TmdbApi.kt`, `CatalogError.kt`, testler.
- **Test:** `oversizedResponseIsRejectedWithTypedErrorAndCacheIsNotPoisoned`,
  `invalidJsonAndEmptyLiveBodyAreParseFailures`; normal yanıt regresyonları.
- **Büyüklük:** S/M. **Dış sistem:** Hayır. **Durum:** **DONE** (Round 22.4).

### P2-6 — Gateway'de suspend `runCatching` iptali yutmuyor (DONE)

- **Önceki sorun:** `TmdbCatalogGateway` ve bazı UI suspend yollarındaki
  `runCatching`, `CancellationException`'ı `Failure` sonucuna çevirebiliyordu.
- **Çözüm:** `core/coroutines/SuspendCatching.kt` içinde `runSuspendCatching`;
  `CancellationException` yeniden fırlatılır, diğer hatalar `Result` olur.
  Gateway, `CinethosApp`, `BackupScreen` ve `withTmdbEpisodeCount` yolları
  dönüştürüldü. `DiscoverViewModel` iptalde busy/loading durumlarını temizler.
- **Dosyalar:** `ui/contract/TmdbCatalogGateway.kt`, `ui/viewmodel/DiscoverViewModel.kt`,
  `ui/CinethosApp.kt`, `ui/screens/BackupScreen.kt`, `core/coroutines/SuspendCatching.kt`.
- **Test:** `TmdbGatewayCancellationTest`, `SeriesEpisodeCountSaveTest`,
  `DiscoverViewModelOrchestrationTest`.
- **Büyüklük:** S. **Dış sistem:** Hayır. **Durum:** **DONE** (Round 22.4).

### P2-7 — Öneri motoru gerçek veri parity'si (PARTIAL)

- **Mevcut:** `RecommendationEngineV3`, `LovedSimilarity`,
  `CandidateEnricher`, `CandidatePoolCollector` (film/dizi ayrı 500 aday
  hedefi), `RecommendationSelector`, `SurfacedStore` cooldown ve 15 ağırlık
  belgesi mevcut. `RecommendationExplainer` var. Birim testleri: engine,
  selector, exclusions, collector, tombstone zinciri, P-010 parity testi.
- **Kalan:** Gerçek TMDB zenginleştirmesiyle 500/500 hedefin ölçülmesi, HTML
  skorlama ile altın veri kümesi karşılaştırması, gerçek kullanıcı verisiyle
  kalibrasyon ve cihazda öneri ekranı doğrulaması.
- **Dosyalar:** `android/.../domain/recommendation/*`,
  `ui/contract/TmdbCatalogGateway.kt`, `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md`.
- **Test:** Altın fixture + skor toleransı + sıralama korelasyonu; canlı
  zenginleştirme (BLOCKED).
- **Round 22.4:** `isLoved` düşük puanlı tamamlanmış yapıyı artık sevilen
  saymaz; `RecommendationMetrics` (Precision/Recall/NDCG@K, coverage, tür
  çeşitliliği, film/dizi dengesi, unique) ve 4 profilli sentetik
  `GoldenRecommendationQualityTest` eklendi. Ağırlıklar/sıralama değişmedi.
  Ayrıntı: `docs/RECOMMENDATION_ENGINE.md`.
- **Büyüklük:** M/L. **Dış sistem:** Canlı TMDB (kısmen). **Durum:** **PARTIAL**
  (sentetik ölçüm **DONE**; gerçek veri/canlı parity **BLOCKED**).

### P2-8 — Proxy kaynağı iki kopya (DONE — ayna + `--check`)

- **Mevcut:** `src/server/security.ts` ve `tmdb-proxy.ts` kanonik kaynaktır;
  standalone kopyaları `scripts/sync-tmdb-proxy.mjs` ile bayt-bayt aynalanır.
  `--check` modu ve `R22.4` drift testi farkı yakalar. Standalone paket tek
  fiziksel kaynağa indirilmedi (dağıtım paketi bağımsız kalıyor).
- **Dosyalar:** `scripts/sync-tmdb-proxy.mjs`, iki paket. **Büyüklük:** S.
  **Durum:** **DONE** (senkronizasyon otomatik; tek paket refaktörü **PLANNED**).

### P3 bulguları

| No | Bulgu | Durum |
| --- | --- | --- |
| P3-1 | `maintenance.yml` yalnız PR (master hedefli) ve zamanlamada koşar; `ANDROID_NATIVE` push'unda koşmaz | PLANNED |
| P3-2 | Vercel handler env sıfır/negatif değerini 60'a çevirir; Express middleware loopback'te 0 ile kapatılabilir (küçük yapılandırma farkı) | Dokümante; PLANNED |
| P3-3 | Android debug varlıklarına Room şemaları eklenir; release APK'da yok | Kabul (belgeli) |
| P3-4 | Canlı TMDB testi varsayılan genel testte dışlanır; adres yoksa SKIPPED yazar (dürüst) | Kabul |
| P3-5 | Bu turda APK DEX sırrı taraması yerelde tekrarlanmadı; CI adımı mevcut | NOT RUN (CI'da koşar) |
| P3-6 | Root `docs/SECURITY-AUDIT.md` eski `master` tarihli; bu turda yeni `docs/SECURITY.md` eklendi | DONE (yeni belge) |

## 4. Tamamlanan değişiklikler

### `f6b590d` — Proxy handler uyumu ve redirect sıkılaştırması

- `api/[...path].ts`: inline limiter kaldırıldı; `SlidingWindowRateLimiter`
  kullanıldı; `Retry-After` her zaman pozitif tam sayı; status kotayı tüketmez.
- `tmdb-proxy-service/api/[...path].ts`: aynı limiter; `/api/tmdb-status` ve
  404 yolları kotayı tüketmez; `handleTmdb`/`handleTmdbImage` ayrımı korunur.
- `src/server/tmdb-proxy.ts` + standalone kopyası: `_vercel_share` atlanır;
  TMDB ve görsel fetch'lerinde `redirect: 'manual'`.
- `tests/tmdb-proxy-round22.3-parity.test.mjs`: 5 yeni test (dosya eşitliği,
  paket/kilit tutarlılığı, `_vercel_share`, manual redirect, kota parity).
- `.github/workflows/ci.yml`: standalone kurulum adımına kendi `npm audit`
  kontrolü ve handler import doğrulaması eklendi.

### `0fe43b1` — Android iptal davranışı

- `TmdbCatalogRepository`: `CancellationException` sayfa/detay/önbellek
  yollarında yeniden fırlatılır; önbellek yazımı best-effort kalır.
- `TmdbResilienceTest`: iptal gerileme testi (discover + details).
- `android/app/build.gradle`: yinelenen `coil-compose` bağımlılığı kaldırıldı.

### Dokümantasyon (bu commit)

- `docs/TECHNICAL_AUDIT.md`, `docs/ARCHITECTURE.md`, `docs/TMDB_PROXY.md`,
  `docs/SECURITY.md`, `docs/TEST_STRATEGY.md`, `docs/ANDROID_INTEGRATION.md`,
  `docs/ROADMAP.md`, `docs/BLOCKED_EXTERNAL_TASKS.md`.
- Mevcut proxy güvenlik incelemesi/dağıtım kılavuzuna kısa Round 22.3 notu.

## 5. CI ve test sonuçları

Yerel (bu tur, JDK 21 + SDK 35):

| Komut | Sonuç |
| --- | --- |
| `npm test` | 1128/1128 PASSED, 0 failed, 0 skipped |
| `npm run test:taste` | 440/440 PASSED |
| `node --test` (5 proxy + görsel dosyası) | 49/49 PASSED |
| `npm run lint` | PASSED |
| `npm ci --prefix tmdb-proxy-service` + audit | PASSED (0 açık) |
| `:app:testDebugUnitTest -PtmdbLiveExclude=true` | 439 test, 0 hata, 0 atlama |
| `:app:lintDebug` | PASSED |
| `:app:assembleDebug` | PASSED (14 MB APK) |

GitHub Actions (tur başı uç `b4bda80`, yeni commit'lerin işleri push sonrası):

| Run | İş | Olay | Sonuç |
| --- | --- | --- | --- |
| 52622238809 | Cinethos CI | push | push sonrası kontrol edilecek |
| 52622244765 | Cinethos CI | pull_request | PR merge-ref |
| 52622244927 | Native Android APK | pull_request | **FAILED** — `Assemble native debug APK` (P0-1) |
| 52622244768 | Android Emulator Tests | pull_request | **FAILED** — APK derleme adımı (P0-1) |
| 52622244806 | Maintenance Analysis | pull_request | PR merge-ref |

Önceki uç `27909c6`: `Cinethos CI` push ve PR **SUCCESS**, `Maintenance` PR
**SUCCESS**; Android APK + Emulator PR **FAILED** (aynı `master` kaynaklı hata).

## 6. Büyük işler için teknik spesifikasyonlar

### A. Proxy güvenliğinin üretim seviyesine hazırlanması

**Amaç:** Deployment-genelinde kota ve instance'lar arası tutarlı sınır.

**Tasarım:**

1. `src/server/rate-limit-contract.ts` (veya `security.ts` içinde ayrı export):
   ```ts
   export interface RateLimitRequest {
     key: string;        // normalize edilmiş istemci IP'si
     cost: number;       // endpoint maliyeti
     now: number;
     maxRequests: number;
     windowMs: number;
   }
   export interface RateLimitDecision {
     allowed: boolean;
     remaining: number;
     retryAfterSeconds: number;
   }
   export interface RateLimitStore {
     consume(request: RateLimitRequest): Promise<RateLimitDecision>;
   }
   ```
2. `InMemoryRateLimitStore`: mevcut `SlidingWindowRateLimiter`'ı sarar; tek
   instance davranışı aynen korunur (LRU 2000, kayan pencere, pozitif
   `Retry-After`).
3. Gelecekte `RedisRateLimitStore`: atomik Lua betiği (ZSET veya sabit kova),
   anahtar `cinethos:tmdb:rl:<ip-hash>`; IP ham hali Redis'e yazılmaz (HMAC/
   SHA-256 kısa özet). Zaman aşımı 500 ms; hata durumunda politika açıkça
   seçilir (öneri: **fail-closed 503 + Retry-After: 5**, güvenlik sınırı
   sessizce kalkmasın).
4. Middleware ve iki Vercel handler async hale gelir; `store` seçimi
   `CINETRACK_RATE_LIMIT_STORE=memory|redis` ile yapılır. Varsayılan `memory`
   kalır; Redis bağlantı bilgisi yalnız ortam değişkeninden okunur, koda/
   rapora yazılmaz.
5. Sözleşme testleri (`tests/rate-limit-contract.test.mjs`): her adaptör için
   aynı paket — limit sınırı, maliyet > limit, pencere dolması, Retry-After
   tam sayı, LRU/anahtar sınırı, eşzamanlı 20 istek, depo hatası, IPv4-mapped
   IPv6 normalizasyonu.

**Etkilenen dosyalar:** `src/server/security.ts`, `api/[...path].ts`,
`tmdb-proxy-service/api/[...path].ts`, standalone kopyaları, yeni store dosyası,
`tests/`. **Güvenlik riski:** Yanlış anahtar (IP ham) saklama, fail-open
seçimi, Redis kimlik bilgisi sızıntısı. **Büyüklük:** L. **Dış sistem:** Redis/
Upstash hesabı + gizli bağlantı bilgisi (kullanıcı onayı). **Durum:** PLANNED.

### B. Android canlı veri entegrasyonunun tamamlanması

- Sözleşme: `GET /api/tmdb?path=...`, yalnız `X-CineTrack-Source: live`;
  `GET /api/tmdb-status` yalnız mod bilgisi (tek başına kanıt değil).
- Yapılacak: (1) Vercel Production'da `TMDB_API_KEY`; (2) mobilin erişebileceği
  HTTPS adres; (3) `scripts/check-tmdb-proxy.mjs` çıkış 0; (4)
  `TMDB_PROXY_BASE_URL` GitHub ayarı; (5) Android canlı testi; (6) proxy'li APK
  ile cihaz/emülatör akışı (keşfet, arama, detay, oyuncu, öneri, poster).
- Mevcut testler: `TmdbProxyModeTest`, `TmdbResilienceTest`,
  `TmdbDetailsRepositoryTest`, `TmdbCredentialBoundaryTest`,
  `TmdbScreenDataFlowTest`, `TmdbPagingMappingTest`, `MediaImageUrlTest`,
  `GemsMergedDiscoverTest`, `DiscoverGenreServerFilterTest`.
- **Dosyalar:** `android/.../core/network/*`, `data/repository/TmdbCatalogRepository.kt`,
  `.github/workflows/android.yml`, `tmdb-live.yml`.
- **Büyüklük:** S (kod) + dış ayar. **Durum:** PARTIAL / BLOCKED.

### C. Uygulama performansı

- Ölçüm yapılmadan iddia edilmez. Planlanan ölçümler: Compose büyük listede
  (500 aday) bellek/CPU, poster yüklemede Coil bellek/disk cache isabeti,
  aynı sayfanın tekrar istenmesi, `TmdbCatalogGateway` zenginleştirmede
  `ENRICH_LIMIT`/`ENRICH_PARALLELISM` değerlerinin gerçek ağda ölçümü,
  `LazyColumn` anahtar sabitliği.
- **Dosyalar:** `ui/contract/TmdbCatalogGateway.kt`, ekranlar, `TmdbApi.kt`.
- **Test:** MockWebServer ile istek sayımı; Macrobenchmark veya Robolectric
  bellek ölçümü; cihaz profili (NOT RUN). **Büyüklük:** M/L. **Durum:** PLANNED.

### D. Öneri algoritması

- Mevcut girişler: `TasteProfileV3`, `CandidateSignals` (türler, anahtar
  kelimeler, dil, süre, koleksiyon, sağlayıcılar, oyuncu/ekip, `lovedItems`),
  `RecommendationWeights` (15 ağırlık; tablo
  `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md`), cooldown `SurfacedStore`.
- Açık: altın veri kümesi ile HTML↔Android skor/sıra korelasyonu; gerçek
  kullanıcı verisi bağlandığında kalibrasyon; 500/500 aday hedefinin canlı
  ölçümü; açıklama metinlerinin tüm bileşenler için testi.
- **Test:** Fixture tabanlı deterministik skor testleri, exclusion/cooldown
  testleri, açıklama testleri; canlı zenginleştirme BLOCKED.
- **Büyüklük:** M/L. **Dış sistem:** Canlı TMDB (parity ölçümü için). **Durum:** PARTIAL.

### E. Uygulama gözlemlenebilirliği

- Sunucu: `/api/diagnostics/runtime` mevcut; proxy hata logu yalnız güvenli
  `reason` sınıfı yazar (`upstream_timeout`, `upstream_payload_too_large` ...).
- Öneri: Yapılandırılmış, PII'siz olay sözleşmesi — `timestamp`, `requestId`
  (rastgele UUID), `endpointClass` (allowlist'ten sınıf; ham path yok),
  `status`, `source`, `reasonCode`, `durationMs`, `rateLimited` (bool). IP,
  IP özeti, sorgu değerleri, API anahtarı, token ve tam URL loglanmaz.
- Android: `CatalogError` sınıfları zaten güvenli; hata raporlama adaptörü
  yalnız sınıf kodu + HTTP durumu taşır; çerez/Authorization/URL yok.
- **Test:** Log redaksiyon testi (sahte anahtar/token URL'de asla çıkmaz),
  hata sınıflandırma tablosu testi, `requestId` korelasyonu.
- **Dosyalar:** `src/server/tmdb-proxy.ts`, yeni `src/server/observability.ts`
  (öneri), `CatalogError.kt`, testler. **Büyüklük:** M. **Dış sistem:** İsteğe
  bağlı izleme servisi (yok). **Durum:** PLANNED (doküman/sözleşme hazır).

## 7. Kalan teknik borçlar

1. P0-1 `master`/PR #71 merge-ref Kotlin hatası (yetki dışı).
2. P1-1 canlı TMDB / Vercel erişimi (dış sistem).
3. P1-2 küresel rate limit adaptörü (tasarım hazır, uygulama bekliyor).
4. P2-4 OkHttp cooperative cancellation; P2-5 istemci gövde sınırı; P2-6
   gateway `runCatching` iptal kaçışları.
5. P3-1 maintenance push kapsamı; P3-2 Vercel/Express env sıfır farkı.
6. Proxy kaynağının tek kaynağa indirgenmesi (P2-8).
7. Cihaz/emülatör: gerçek süreç ölümü, TalkBack, ekran görüntüsü, APK upgrade
   zinciri bu turda **NOT RUN**.

## 8. Sonraki geliştirme aşaması — sıralı plan

1. Bu push'un CI sonuçlarını doğrula: `Cinethos CI` push, `Native Android APK`
   push, `Android Emulator Tests` push, `TMDB Live Proxy Check` (adres yoksa
   SKIPPED/NOT CONFIGURED).
2. Kullanıcı dış adımları tamamlar (Vercel `TMDB_API_KEY`, erişilebilir HTTPS
   adres, `TMDB_PROXY_BASE_URL`, WAF). `check-tmdb-proxy.mjs` çıkış 0.
3. Canlı Android testi + proxy'li APK + cihaz/emülatör akışı (P1-1 kapanışı).
4. P2-4/P2-5/P2-6 kapatma (küçük, çevrimdışı testli); P3 temizliği.
5. Rate limit `RateLimitStore` portu ve sözleşme testleri; Redis/Upstash
   yalnız kullanıcı onayı ve hesap sağlandıktan sonra bağlanır.
6. Öneri parity altın veri kümesi ve performans ölçümleri.
7. `master`/PR #71 Kotlin hatası ayrı sahiplikte düzeltilir; PR #71 tekrar
   doğrulanır.

## 9. Varsayım – gerçek ayrımı

| İfade | Tür | Kanıt |
| --- | --- | --- |
| Kök/standalone proxy dosyaları aynı | Gerçek | `diff` + parity testi |
| Hız sınırı status kotasını tüketmez | Gerçek | `R22.3` testi |
| Upstream redirect izlenmez | Gerçek | Sahte fetch + test |
| Android iptali artık yutulmaz | Gerçek | `TmdbResilienceTest` |
| API anahtarı APK'da yok | Gerçek (önceki tur + CI adımı) | Workflow DEX taraması; bu turda yerel tarama yok |
| Canlı TMDB verisi Android'de gösteriliyor | **Doğrulanmadı** | Vercel SSO + adres yok; **BLOCKED** |
| Emülatörde WebView göçü çalışıyor | **Doğrulanmadı (bu tur)** | Yerel emülatör yok; CI push işi bekleniyor |

## 10. Round 22.4 — Üretim hazırlığı turu

### Kapanan bulgular

| Bulgu | Durum | Kanıt |
| --- | --- | --- |
| P2-4 cooperative cancellation | DONE | `TmdbResilienceTest`, `TmdbGatewayCancellationTest` |
| P2-5 istemci gövde sınırı (4 MiB) | DONE | `oversizedResponseIsRejectedWithTypedErrorAndCacheIsNotPoisoned` |
| P2-6 suspend `runCatching` iptal kaçışı | DONE | `runSuspendCatching`; `SeriesEpisodeCountSaveTest` |
| Hata sınıflandırması (timeout/4xx/5xx/boyut/SSO/demo/stale/iptal) | DONE | `CatalogError.code`; `CatalogDiagnosticsTest` (15 kategori) |
| PII'siz tanılama olayları | DONE | `CatalogDiagnosticEvent` allowlist; `CatalogDiagnosticsTest` |
| ViewModel iptal/busy/retry ve geçici durum geri yükleme | DONE | `DiscoverViewModelOrchestrationTest`, `ScreenViewModelStateTest` |
| Detay benzer/öneri paralel okuma | DONE | `TmdbDetailsConcurrencyTest` (maksimum eşzamanlı 2) |
| `RateLimitStore` portu + bellek adaptörü + fail-closed | DONE | `security.ts`; `R22.4` sözleşme testleri |
| Proxy ayna senkronizasyonu | DONE | `scripts/sync-tmdb-proxy.mjs --check` |
| `isLoved` düşük puan hatası | DONE | `GoldenRecommendationQualityTest` |
| Ölçülebilir öneri metrikleri + sentetik altın fixture | DONE | `RecommendationMetrics`, `GoldenRecommendationQualityTest` |
| Test teardown sırası (`BackupStartupTest` DB close) | DONE | RuleChain: Compose dispose → DB close |

### Yerel doğrulama (Round 22.4)

- Android: **460 test / 0 hata / 0 atlama** (`:app:testDebugUnitTest
  -PtmdbLiveExclude=true`, BUILD SUCCESSFUL); `:app:lintDebug` ve
  `:app:assembleDebug` sonuçları final raporda.
- Node: tam paket sonucu final raporda; yeni `R22.4` dosyası 7 test.
- APK/DEX sır taraması: final raporda (yerel/CI).
- Canlı TMDB / gerçek cihaz / emülatör: **BLOCKED / NOT RUN**.

### Açık kalanlar

- P0-1: `master`/PR #71 `CinethosExploreViewModel.kt:27` kaçış hatası (kapsam dışı).
- P1-1: Canlı TMDB + gerçek cihaz doğrulaması (Vercel SSO/adres yok).
- P1-2: Deployment-geneli Redis/Upstash adaptörü (port hazır; hesap/onay yok).
- P2 performans: 500+ aday, Coil/cache, LazyColumn, recomposition ölçümleri
  yapılmadı; hızlanma iddiası yok.
- P3: `maintenance.yml` push kapsamı, env sıfır normalizasyonu, release/Play
  yapılandırması, gerçek kullanıcı öneri kalibrasyonu.

Ayrıntılı kontrol listesi: `docs/PRODUCTION_READINESS.md`.
Öneri motoru: `docs/RECOMMENDATION_ENGINE.md`.
