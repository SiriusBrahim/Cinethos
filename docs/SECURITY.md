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
  tipleri sabittir (`Network`, `RateLimited`, `Unauthorized`, `Parse`, ...).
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
  sayı `Retry-After`. İki Vercel handler ortak `SlidingWindowRateLimiter`
  kullanır; status/404 kotayı tüketmez. Geçersiz sayısal yapılandırma güvenli
  varsayılana düşer.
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
| Global kota bypass (çok instance) | **Açık sınır** | Instance başına sayaç; WAF/Redis gerekir (BLOCKED/PLANNED) |
| Büyük gövde / bellek tüketimi | Sınırlı (proxy) | 10 MiB / 8 MiB akış kontrolleri; Android istemci gövde sınırı **PLANNED** (P2-5) |
| Hatalı JSON / beklenmeyen yapı | Sınırlı | `runCatching`/tipli `CatalogError.Parse`; mapper null/boş güvenli |
| Loglarda sır | Kapalı | Redaksiyon + güvenli sınıf logu; testlerde sahte sır doğrulaması |
| Bağımlılık açığı | İzleme | `npm audit --omit=dev --audit-level=high`; istisnalar `docs/SECURITY-AUDIT.md` |

## 4. Doğrulama durumu

- Çevrimdışı proxy güvenlik testleri: 49/49 PASSED (allowlist, traversal,
  header, boyut, timeout, concurrency, 429, trust proxy callback'leri,
  IP spoofing, redirect, parity, kota parity, görsel SVG reddi).
- Android: 439 birim testi / 0 hata; `TmdbProxyModeTest`,
  `TmdbCredentialBoundaryTest`, `TmdbResilienceTest` dahil; lint PASSED.
- Node tam paket: 1128/1128; `npm audit` kök ve standalone: 0 bulgu.
- APK/DEX sır taraması: CI adımı mevcut; bu turda yerelde yeniden koşulmadı
  (`NOT RUN`; önceki turlarda temiz).
- Canlı Vercel/WAF/IP başlığı davranışı: **BLOCKED / doğrulanmadı**.

## 5. Kabul edilen riskler / açık işler

1. **Küresel rate limit yok** → Vercel Firewall (B-4) veya Redis adaptörü
   (B-6); tasarım `TECHNICAL_AUDIT` §6.A.
2. **Canlı ortam doğrulanmadı** → Vercel SSO/Protection + adres yok (B-1/B-2).
3. **Android OkHttp cooperative cancellation yok** (P2-4) → `enqueue` +
   `suspendCancellableCoroutine` planlandı; mevcut 30 sn call timeout sınırı var.
4. **Android yanıt gövdesi sınırı yok** (P2-5) → proxy 10 MiB sınırına güveniliyor;
   istemci tarafında da sınır eklenecek.
5. **`master`/PR #71 Kotlin hatası** (P0-1) → bu dalın güvenlik açığı değil;
   merge-ref derlemesini engelliyor; ayrı sahiplikte.
6. **Proxy kaynağı iki kopya** → parity testi korur; tek kaynağa indirme planlı.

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
