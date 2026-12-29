# Cinethos — Test Stratejisi

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

İlke: Testi gevşetmek, atlamak veya `continue-on-error` ile gizlemek yoktur.
Başarısız sonuç başarı olarak raporlanmaz. Canlı bağlantı gerektiren testler
ayrı işaretlenir ve adres yoksa dürüstçe `SKIPPED / NOT CONFIGURED` yazılır.

## 1. Katmanlar ve komutlar

### Node / web / sunucu (kök)

| Komut | Kapsam | Bu tur sonucu |
| --- | --- | --- |
| `npm run lint` | ESLint (`--max-warnings 0`) + iki `tsc --noEmit` | PASSED |
| `npm test` | Birim + entegrasyon (proxy, veri, arşiv, sunucu, Faz 1–7) | 1128/1128 PASSED |
| `npm run test:taste` | Zevk motoru (Faz 5) | 440/440 PASSED |
| `node --test tests/tmdb-proxy-*.test.mjs tests/image-proxy-hardening.test.mjs` | Proxy + görsel odak testleri (6 dosya) | 49/49 PASSED |
| `npm run build` | Vite production build | Bu turda çalıştırılmadı (CI) |
| `npm run test:e2e` | Playwright E2E | Bu turda çalıştırılmadı (CI) |
| `npm run check:privacy` | Kişisel veri/sır sızıntı kapısı | Bu turda çalıştırılmadı (CI) |
| `npm audit --omit=dev --audit-level=high` | Üretim bağımlılıkları | 0 bulgu |
| `npm ci --prefix tmdb-proxy-service` + audit | Standalone temiz kurulum | PASSED, 14 paket, 0 bulgu |
| standalone handler import | `node --experimental-strip-types ... import('./api/[...path].ts')` | PASSED |

Test verisi izolasyonu: `npm test` ve `npm run test:taste` `data/` dizininin
özetini önce/sonra karşılaştırır (`[data-guard] OK`); testler gerçek kullanıcı
verisini değiştirmez.

### Android (yerel Gradle / Robolectric + JVM + MockWebServer)

| Komut | Kapsam | Bu tur sonucu |
| --- | --- | --- |
| `./gradlew :app:testDebugUnitTest --no-daemon -PtmdbLiveExclude=true` | 69 XML, 73 test dosyası | 439 test, 0 hata, 0 atlama |
| `./gradlew :app:lintDebug` | Android lint | PASSED |
| `./gradlew :app:assembleDebug` | Debug APK | PASSED (~14 MB) |

Ortam: JDK 21.0.13.1, Android SDK 35, Gradle wrapper 8.11.1. Canlı TMDB sınıfı
`TmdbLiveIntegrationTest` genel koşuda `-PtmdbLiveExclude=true` ile dışlanır;
böylece "atlandı" satırı yeşil iş gibi görünmez. Canlı koşu ayrı iştedir.

### Android kapsam haritası (öne çıkanlar)

- Ağ sözleşmesi: `TmdbProxyModeTest` (HTTP/HTTPS kuralı, kimlik göndermeme,
  redirect/SSO, kaynak başlığı, 429/Retry-After, timeout ayrı sınıf),
  `TmdbResilienceTest` (ağ kesintisi, cache/stale, demo, 401, kullanıcı
  mesajlarında sır/URL yok, iptal, 4 MiB gövde reddi, 4xx/5xx, timeout),
  `CatalogDiagnosticsTest` (PII'siz olaylar, hata kodları),
  `TmdbCredentialBoundaryTest`, `TmdbPagingMappingTest`.
- Detay: `TmdbDetailsRepositoryTest` (detay+credits+similar+recommendations,
  cache fallback, gateway hata durumları), `TmdbDetailsConcurrencyTest`
  (similar+recommendations paralel uçuşta).
- İptal/gateway: `TmdbGatewayCancellationTest`, `SeriesEpisodeCountSaveTest`,
  `DiscoverViewModelOrchestrationTest`, `ScreenViewModelStateTest`.
- Öneri: `GoldenRecommendationQualityTest` (sentetik altın fixture + metrikler).
- Ekran veri akışı: `TmdbScreenDataFlowTest`, `GemsMergedDiscoverTest`,
  `DiscoverGenreServerFilterTest`, `MediaImageUrlTest`.
- Kütüphane/veri: Room, migration 1→2, backup, tombstone, birleştirme,
  profil izolasyonu, süreç ölümü / SavedStateHandle testleri (439 içinde).
- Öneri: `RecommendationEngineTest`, `RecommendationSelectorTest`,
  `RecommendationExclusionsTest`, `CandidatePoolCollectorTest`,
  `LocalRecommendationUseCaseTest`, `ParityP010Test`,
  `TombstoneRecommendationChainTest`.

### Proxy odak testleri

- `tmdb-proxy-security.test.mjs` (10): allowlist, traversal/encoding, query/header
  yasakları, boyut, hata sınıfları/redaksiyon, 429, timeout/ağ, eşzamanlılık,
  hız sınırı/maliyet.
- `tmdb-proxy-retry-after.test.mjs` (5): yol/query iletimi, 429 başlığı,
  reddetme, `append_to_response`, `...path` catch-all.
- `tmdb-proxy-round22-security.test.mjs` (8): platform IP başlığı, spoofing,
  Retry-After sınırları, başlık taşımama, Express limiter.
- `tmdb-proxy-round22.2-trust-proxy.test.mjs` (14): `trustProxy` false/true,
  CIDR, hop, predicate, tek/iki parametreli callback, exception güvenliği,
  geçersiz sayısal yapılandırma, efektif limit başlıkları.
- `tmdb-proxy-round22.3-parity.test.mjs` (5): kök/standalone kaynak
  eşitliği, paket/kilit `proxy-addr` tutarlılığı, `_vercel_share`, manual
  redirect, status kotasının tüketilmemesi (iki handler).
- `tmdb-proxy-round22.4-rate-limit-store.test.mjs` (7, yeni): sözleşme,
  fail-closed payload, ayna drift, maliyet parity, redirect/secret leak.
- `image-proxy-hardening.test.mjs`: görsel proxy boyut/MIME/eşzamanlılık ve
  **SVG aktif içerik reddi** (raster-only allowlist) regresyonları.

## 2. CI iş akışları

| Workflow | Tetik | İçerik |
| --- | --- | --- |
| `ci.yml` | push (`main`, `master`, `ANDROID_NATIVE`), PR | lint/typecheck, birim, taste, build, production smoke (`--omit=dev`), privacy gate, data guard, `npm audit`, standalone `npm ci` + audit + handler import, Playwright E2E |
| `android.yml` | push/PR `android/**`, `docs/**`, workflow; dispatch | assemble, diagnostics artifact, `lintDebug`, Room şema `2.json`, APK kimlik + BuildConfig/DEX sır taraması, Robolectric testleri (yalnız Maven artifact indirme hatasında kontrollü yeniden deneme), koşullu canlı proxy testi, APK artifact + `ANDROID_NATIVE` prerelease |
| `android-emulator.yml` | push `ANDROID_NATIVE` `android/**`; PR `android/**`; dispatch | gerçek WebView instrumentation, legacy upgrade fixture; KVM emülatör |
| `tmdb-live.yml` | push `ANDROID_NATIVE` ilgili proxy yolları; dispatch | `scripts/check-tmdb-proxy.mjs`; adres yoksa çıkış 2 → SKIPPED/NOT CONFIGURED |
| `maintenance.yml` | PR (master hedefli), gece zamanlaması, dispatch | salt okunur bakım analizi |

Başarısızlık kanıtı: `android.yml` assemble logunu ve raporları
`assemble-diagnostics-*` artifact'ına, test hatalarını
`android-test-diagnostics-*` artifact'ına yükler. GitHub Actions iş logları bu
hesapta 403 olduğundan kök neden için adım adı, süre, aynı ağaçta yerel koşu ve
artifact/check çıktısı kullanılır.

## 3. CI'da başarısız / çalıştırılamayanlar (tur başı uç `b4bda80`)

| Run | İş | Sonuç | Neden |
| --- | --- | --- | --- |
| 52622244927 | Native Android APK (PR) | FAILED | `Assemble native debug APK` — PR merge-ref `master` Kotlin hatası (P0-1) |
| 52622244768 | Emulator Tests (PR) | FAILED | APK derleme adımı — aynı P0-1 |
| 52622244765 | Cinethos CI (PR) | PR merge-ref | Node tarafı yeşil beklenir; P0-1 Android'e özgü |
| 52622238809 | Cinethos CI (push) | push | Aşağıdaki yeni commit push'unda doğrulanacak |
| 52618067957 | Cinethos CI (push, `27909c6`) | SUCCESS | — |

Yeni commit'lerin push işleri (CI, Native APK, Emulator, TMDB Live) push
sonrası GitHub API'den kontrol edilir; sonuçlar raporun sonunda verilir.
`Native Android APK` push işi bu commit'te `android/**` ve `docs/**`
değiştiği için tetiklenir.

## 4. Bilinçli olarak çalıştırılmayan / engellenen testler

- **Canlı TMDB** (`tmdb-live.yml`, Android canlı adımı, `TmdbLiveIntegrationTest`):
  `TMDB_PROXY_BASE_URL` yok ve Vercel SSO erişimi engelliyor → **BLOCKED /
  SKIPPED / NOT CONFIGURED**. Çevrimdışı testler canlı kanıt sayılmaz.
- **Gerçek emülatör/cihaz (yerel):** KVM/cihaz yok → **NOT RUN**; CI push işi
  sonucu beklenir.
- **Playwright E2E / production build / production smoke:** Bu turda yerelde
  koşulmadı; `ci.yml` push işinde koşar.
- **APK DEX sır taraması:** Yerelde koşuldu (Round 22.4): debug APK 14 MB,
  `BuildConfig` kimlik alanı içermiyor, `classes*.dex` içinde JWT deseni veya
  `TMDB_*` sır alanı yok; `android.yml` push işi aynı taramayı yineler.

## 5. Yeni regresyon ekleme kuralları

1. Her güvenlik/hata düzeltmesi en az bir negatif test içerir (saldırı/bozuk
   girdi/iptal/yanlış yapılandırma).
2. Sahte sır değerleri yalnız test içinde kullanılır; yanıt/log/URL'de
   görünmediği doğrulanır.
3. Canlı testler ayrı dosya/adımda kalır; adres yoksa test atlama yerine iş
   açıkça `SKIPPED / NOT CONFIGURED` yazar; adres varsa atlama başarısızdır.
4. Yalnız dış artifact indirme (Maven 429) gibi geçici altyapı hatalarında
   kontrollü yeniden deneme yapılır; assertion hataları asla tekrar edilmez.
5. Root/standalone proxy dosyaları değişince parity testi güncel kalmalıdır.
6. Test verisi `data/` dizinini değiştirmemelidir; data-guard kırmızıysa test
   düzeltilir, guard kapatılmaz.
7. Sentetik öneri eşikleri (`GoldenRecommendationQualityTest`) gerçek kullanıcı
   kanıtı değildir; değişiklikte önce baseline metrikleri ölçülür.

## 6. Round 22.4 test güncellemeleri

### Android (yerel, `-PtmdbLiveExclude=true`)

- Tam birim test: **460 test / 0 hata / 0 atlama** (BUILD SUCCESSFUL).
- Yeni dosyalar:
  - `CatalogDiagnosticsTest` (4): yalnız izinli alanlar, sır/URL gövdesi
    taşımama, 15 hata kategorisinin ayrı kodu, endpoint sınıflandırıcı.
  - `TmdbDetailsConcurrencyTest` (1): `similar` + `recommendations` aynı anda
    uçuşta (maksimum eşzamanlı 2; sıralı uygulama başarısız olur).
  - `TmdbGatewayCancellationTest` (1): gateway `addToLibrary` iptali yutar değil.
  - `GoldenRecommendationQualityTest` (5): 12 aday / 4 profil; determinizm,
    NDCG/Precision/Recall/coverage/çeşitlilik/film-dizi dengesi, tekrar yok,
    `isLoved` düşük puan, oyuncu/yönetmen etkisi.
- Genişletilen dosyalar:
  - `TmdbResilienceTest`: büyük gövde reddi + cache poison yok; geçersiz/boş
    JSON; timeout'un offline'dan ayrılması; 4xx/5xx ayrımı; OkHttp
    `Call.cancel()` doğrulaması.
  - `TmdbDetailsRepositoryTest`: yol tabanlı dispatcher ile paralel güvenli.
  - `DiscoverViewModelOrchestrationTest`: iptalde loading/busy temizliği ve
    retry; süreç sonrası geçici durumların `Idle` başlaması.
  - `ScreenViewModelStateTest`: geçici `Error`/`Content` → `Idle`; kalıcı
    `NotConfigured`/`Unavailable` korunur.
  - `TmdbProxyModeTest`: timeout artık `CatalogError.Timeout`.
  - `TmdbScreenDataFlowTest`: detay istekleri yol tabanlı dispatcher.
  - `BackupStartupTest`: Compose dispose → DB close sırası (RuleChain).
  - `SeriesEpisodeCountSaveTest`: `withTmdbEpisodeCount` iptali yutar değil.

### Node / proxy

- Yeni `tests/tmdb-proxy-round22.4-rate-limit-store.test.mjs` (7):
  `RateLimitStore` sözleşmesi, anahtar izolasyonu/maliyet, geçersiz alan
  temizleme, fail-closed güvenli payload, ayna drift kontrolü, status/404
  ücretsiz + maliyet parity, redirect/secret leak.
- Node tam paket: **1135 test / 70 suite / 0 hata / 0 atlama**; `npm run lint`
  PASSED; `npm run check:privacy` temiz; kök + standalone `npm audit` 0 bulgu;
  `node scripts/sync-tmdb-proxy.mjs --check` temiz.

### Çalıştırılmayan / engellenen

- Canlı TMDB ve Android E2E: **BLOCKED / SKIPPED / NOT CONFIGURED**.
- Gerçek emülatör/cihaz: **NOT RUN** (yerel); CI push işi beklenir.
- 500+ aday ve UI performans benchmark'ları: **NOT RUN**; hızlanma iddiası yok.
