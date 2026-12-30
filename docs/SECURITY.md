# Cinethos — Güvenlik ve Gizlilik Özeti

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

Bu belge güncel güvenlik durumunu tek yerde özetler. Ayrıntılar:
`docs/ANDROID_NATIVE_PROXY_SECURITY_REVIEW.md`,
`docs/SECURITY-AUDIT.md` (bağımlılık istisnaları, `master` tarihli),
`docs/TMDB_PROXY.md`, `docs/TECHNICAL_AUDIT.md`.

## 1. Sır politikası

- TMDB API anahtarı/token **yalnız sunucuda** ortam değişkeni olarak tutulur.
- APK/BuildConfig yalnız `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`,
  `TMDB_PROXY_MODE` taşır; istemcide `api_key`/`Authorization` üretilmez.
- Anahtar/token kaynak koda, dokümanlara, commit mesajına, loga, APK'ya veya
  bu raporlara yazılmaz. Kullanıcı paneli dışında gizli değer istenmez.
- Vercel'de `TMDB_API_KEY` Sensitive/Encrypted olmalı; GitHub'da
  `TMDB_PROXY_BASE_URL` bir sır değildir (yalnız HTTPS taban adres).
- Bu turda gizli bilgi eklenmedi; `git diff` yalnız kod/test/doküman içerir.

## 2. Uygulanan kontroller

### Android istemcisi

- `TmdbConfig.isValidProxyBaseUrl`: yalnız HTTPS; kullanıcı bilgisi, sorgu,
  fragman reddedilir. HTTP yalnız açık test bayrağı + loopback (MockWebServer)
  ile kabul edilir; `fromBuildConfig()` bu bayrağı asla açmaz.
- OkHttp: `followRedirects(false)`, `followSslRedirects(false)`; 3xx →
  `CatalogError.AccessProtected`. 2xx yanıt yalnız
  `X-CineTrack-Source: live` ise canlıdır; `demo`, `stale-cache`, `error`,
  eksik/bilinmeyen kaynak canlı sayılmaz.
- Hata mesajları URL, sorgu, anahtar veya ham istisna içermez; `CatalogError`
  tipleri sabittir (`Network`, `Timeout`, `Client`, `Server`, `RateLimited`,
  `Unauthorized`, `AccessProtected`, `Parse`, `ResponseTooLarge`, ...); her
  türün kararlı, PII'siz bir `code` değeri vardır.
- Round 22.4: OkHttp async `enqueue` + `suspendCancellableCoroutine`; coroutine
  iptali `Call.cancel()` çağırır, `CancellationException` ağ/parse hatasına
  dönüşmez. Yanıt gövdesi akışlı okunur ve **4 MiB** üst sınırda
  `CatalogError.ResponseTooLarge` ile reddedilir; `response.use` kaynakları
  kapatır, aşırı gövde cache'e yazılmaz.
- `CatalogDiagnosticsSink` varsayılan olarak no-op; olayda yalnız `requestId`,
  `endpointClass`, `status`, `source`, `errorCode`, `durationMs`, `rateLimited`
  bulunur. URL, sorgu değeri, başlık, kullanıcı kimliği, e-posta ve token alanı
  yoktur; `classifyCatalogEndpoint` bilinmeyen yolları `other` yapar.
- Room/DataStore verileri cihazda; `allowBackup="false"`; `usesCleartextTraffic`
  açık değildir; `targetSdk 35` cleartext'i platformda da engeller.
- `TmdbCatalogRepository`: `CancellationException` yeniden fırlatılır
  (`0fe43b1`); böylece iptal edilen iş hata/yanlış durum üretmez.

### Proxy ve sunucu

- Endpoint allowlist (`ALLOWED_TMDB_PATH`) + endpoint bazlı query allowlist;
  path traversal, çift kodlama, mutlak URL, `//host`, yinelenen parametre,
  `api_key`/`Authorization`/`Host` 400.
- Hedef host sabit `https://api.themoviedb.org/3`; görsel proxy hostları
  `image.tmdb.org`/`img.tmdb.org`; upstream **redirect izlenmez**
  (`redirect: 'manual'`, `f6b590d`).
- İstemci HTTP başlıkları upstream'e kopyalanmaz.
- Boyut/zaman/eşzamanlılık sınırları: URL 2048, path 256, değer 512, yanıt
  10 MiB, görsel 8 MiB + raster MIME allowlist (SVG ve diğer aktif içerik
  reddedilir), timeout 10 sn, eşzamanlı 16/8.
- Hata gövdesi redaksiyonu: yalnız güvenli alanlar; anahtar, Bearer, JWT,
  `api_key=` ve URL'ler maskelenir; loga yalnız güvenli hata sınıfı yazılır.
- Hız sınırı: IP başına kayan pencere, endpoint maliyeti, 429 + pozitif tam
  sayı `Retry-After`. İki Vercel handler ortak `RateLimitStore` portu ve
  varsayılan `InMemoryRateLimitStore` adaptörünü kullanır; status/404 kotayı
  tüketmez. Geçersiz sayısal yapılandırma güvenli varsayılana düşer.
- Rate-limit deposu reddedilirse handler **fail-closed** 503 döner
  (`code: rate_limit_unavailable`, `Retry-After: 5`, `X-RateLimit-Remaining: 0`,
  `X-CineTrack-Source: error`); upstream'e istek atılmaz ve depo hatası
  istemciye sızmaz. Gelecekteki Redis/Upstash adaptörü aynı atomik sözleşmeyi
  (`consume`) uygular; bu turda harici hesap kurulmadı.
- İstemci IP güven sınırı: Vercel handler'lar yalnız `x-vercel-forwarded-for`
  (veya `x-real-ip`) okur; ham `X-Forwarded-For` yok sayılır. Genel Express
  yolu gerçek `trust proxy` semantiğiyle (boolean, hop, CIDR, predicate)
  çalışır; varsayılan soket adresidir; callback hatası `false`.
- `trust proxy` değeri `app.set('trust proxy', ...)` ile Express'e aynen aktarılır.
- Ana sunucu: origin guard, token auth (loopback dışı okuma/mutasyon), gövde
  boyutu sınırı (413/400 ayrımı), CSP (nonce'suz inline production'da yok),
  `x-powered-by` kapalı, güvenlik başlıkları.
- `allowBackup=false`; smoke/CI'da `npm audit --omit=dev --audit-level=high`
  (kök + standalone), privacy/secret gate (`npm run check:privacy`), APK/DEX
  kimlik taraması (BuildConfig + `classes*.dex`, sahte anahtar/JWT deseni).

## 3. SSRF / path / header / redirect özeti

| Risk | Durum | Kontrol |
| --- | --- | --- |
| SSRF (keyfi host) | Kapalı | Sabit hostlar; path allowlist; görsel URL host kontrolü |
| Upstream redirect ile host değişimi | Kapalı (`f6b590d`) | `redirect: 'manual'`; `Location` iletilmez |
| Path traversal / encoded slash | Kapalı | Çapalı regex + 400 + upstream'e istek yok |
| Header injection / taşıma | Kapalı | İstemci başlıkları kopyalanmaz; yalnız seçili yanıt başlıkları |
| IP spoofing ile kota aşma | Kapalı (tek instance) | Platform başlığı / `trust proxy` / soket fallback |
| Global kota bypass (çok instance) | **Açık sınır** | `RateLimitStore` portu + fail-closed 503 hazır; Redis/WAF adaptörü BLOCKED |
| Büyük gövde / bellek tüketimi | Kapalı (proxy + istemci) | Proxy 10/8 MiB; Android istemci 4 MiB akışlı sınır (`ResponseTooLarge`, Round 22.4) |
| İptal edilen ağ isteği | Kapalı | `Call.cancel()`, `CancellationException` yeniden fırlatma (Round 22.4) |
| Hatalı JSON / beklenmeyen yapı | Sınırlı | `runCatching`/tipli `CatalogError.Parse`; mapper null/boş güvenli |
| Loglarda sır | Kapalı | Redaksiyon + güvenli sınıf logu; `CatalogDiagnostics` allowlist; testlerde sahte sır doğrulaması |
| Bağımlılık açığı | İzleme | `npm audit --omit=dev --audit-level=high`; istisnalar `docs/SECURITY-AUDIT.md` |

## 4. Doğrulama durumu (Round 22.4)

- Çevrimdışı proxy güvenlik testleri: 56/56 PASSED (önceki 49 + yeni
  `R22.4` 7: allowlist, traversal, header, boyut, timeout, concurrency, 429,
  trust proxy callback'leri, IP spoofing, redirect, parity, kota parity,
  rate-limit deposu/fail-closed, görsel SVG reddi).
- Android: **460 birim testi / 0 hata / 0 atlama**; `TmdbProxyModeTest`,
  `TmdbCredentialBoundaryTest`, `TmdbResilienceTest`, `CatalogDiagnosticsTest`,
  `TmdbDetailsConcurrencyTest`, `TmdbGatewayCancellationTest`,
  `GoldenRecommendationQualityTest` dahil; `:app:lintDebug` ve
  `:app:assembleDebug` sonuçları final raporda.
- Node tam paket: **1135/1135** (70 suite, 0 hata, 0 atlama); `npm run lint`
  PASSED; `npm run check:privacy` temiz; `npm audit` kök ve standalone: 0 bulgu.
- APK/DEX sır taraması: yerelde koşuldu — `BuildConfig` yalnız base URL ve
  proxy bayrağı içeriyor, `classes*.dex` içinde JWT deseni veya `TMDB_*` sır
  alanı yok; `android.yml` aynı taramayı push'ta yineler.
- Canlı Vercel/WAF/IP başlığı davranışı: **BLOCKED / doğrulanmadı**.

## 5. Kabul edilen riskler / açık işler

1. **Küresel rate limit yok** → `RateLimitStore` portu, bellek adaptörü ve
   fail-closed sözleşme hazır; Vercel Firewall (B-4) veya Redis/Upstash
   adaptörü (B-6) harici onay/hesap bekliyor (**BLOCKED**).
2. **Canlı ortam doğrulanmadı** → Vercel SSO/Protection + adres yok (B-1/B-2).
3. **`master`/PR #71 Kotlin hatası** (P0-1) → bu dalın güvenlik açığı değil;
   merge-ref derlemesini engelliyor; ayrı sahiplikte.
4. **Proxy kaynağı iki kopya** → `sync-tmdb-proxy.mjs --check` ve test korur;
   tek fiziksel pakete indirme planlı (**PLANNED**).
5. **Release yapılandırması** → release `minifyEnabled=false`, ayrı release
   imzalama ve mağaza dağıtımı yok; Play öncesi ele alınmalı (**PARTIAL**).

Round 22.4'te kapanan istemci borçları: cooperative cancellation (P2-4),
4 MiB gövde sınırı (P2-5), suspend `runCatching` iptal kaçışı (P2-6) ve
PII'siz tanılama olayları. Kanıt: `docs/PRODUCTION_READINESS.md` ve
`docs/TEST_STRATEGY.md`.

## 6. Kullanıcıdan gereken dış güvenlik adımları

Ayrıntı `docs/BLOCKED_EXTERNAL_TASKS.md`:

- Vercel Production'da yalnız sunucu tarafı `TMDB_API_KEY` (Sensitive).
- Mobilin erişebileceği HTTPS uç; SSO'yu aşmak veya token gömmek yok.
- Vercel Firewall/WAF IP sınırı.
- `node scripts/check-tmdb-proxy.mjs https://<adres>` çıkış 0 + `source=live`.
- Redis/Upstash ancak onay ve hesap sağlanırsa.
- Release/Play imzalama anahtarları yalnız güvenli secret deposunda.

## 7. Güvenlik açığı bildirimi

Bir açık bulunursa: anahtar/token paylaşmayın; etkilenen uç ve yeniden üretim
adımlarını güvenli bir kanaldan iletin. Sır yanlışlıkla commit'lenirse önce
anahtarı döndürün (rotate), sonra geçmiş temizliği ayrı planlanır. Bu depoda
`main`/`master` ve `ANDROID_NATIVE` için force push/reset yapılmaz.
