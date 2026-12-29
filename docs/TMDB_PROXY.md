# Cinethos — TMDB Proxy Sözleşmesi ve İşletimi

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

İlgili belgeler: `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` (dağıtım/geçmiş),
`docs/ANDROID_NATIVE_PROXY_SECURITY_REVIEW.md` (tehdit değerlendirmesi),
`docs/ANDROID_NATIVE_TMDB_DIRECT_AND_VERCEL.md`, `docs/SECURITY.md`.

## 1. Bileşenler

| Bileşen | Yol | Rol |
| --- | --- | --- |
| Proxy servisi | `src/server/tmdb-proxy.ts` | Endpoint/query doğrulama, upstream fetch, cache, hata sınıflandırma, görsel proxy |
| Güvenlik | `src/server/security.ts` | İstemci IP güven sınırı, `trust proxy`, kayan pencere limiter, origin/token middleware |
| Kök Vercel function | `api/[...path].ts` | Express tabanlı route: `/api/tmdb-status`, `/api/tmdb`, `/api/tmdb-image` |
| Standalone servis | `tmdb-proxy-service/` | API-only Vercel kökü; native Node handler (`api/[...path].ts`) + kendi `package.json`/kilidi |
| Express uygulaması | `src/server/app.ts` | Ana Cinethos sunucusu; `trust proxy` değeri Express'e aynen aktarılır |
| İstemci | `android/.../core/network/TmdbConfig.kt`, `TmdbApi.kt` | Anahtarsız proxy istemcisi |

`src/server/security.ts` ve `tmdb-proxy.ts` dosyaları standalone pakette aynı
içerikle kopyalanır; `tests/tmdb-proxy-round22.3-parity.test.mjs` bu eşitliği
ve `proxy-addr` bağımlılık/kilit tutarlılığını her test koşusunda doğrular.
Fark oluşursa test kırmızı olur.

## 2. Sözleşme

- `GET /api/tmdb-status` → `{configured, source, cacheEntries}`; `source` yalnız
  `live` (anahtar var) veya `demo` (anahtar yok) **modunu** bildirir. Anahtarın
  gerçekten çalıştığının kanıtı değildir.
- `GET /api/tmdb?path=<tmdb-yolu>&<izinli-parametreler>` → TMDB yanıt gövdesi.
- `GET /api/tmdb-image?path=<dosya>&size=<boyut>` veya `?url=<https://image.tmdb.org/...>`.
- Her yanıt `X-CineTrack-Source` taşır: `live` (gerçek TMDB), `demo` (gömülü
  örnek veri, `_source: "demo"`), `stale-cache` (TMDB'ye ulaşılamadı, önbellek),
  `error` (ret/hata). Yalnız `live` canlı sayılır.
- İstemci `api_key` veya `Authorization` göndermez; anahtar yalnız sunucuda,
  TMDB isteğine en son eklenir.
- `path` tamamen çapalı allowlist (`ALLOWED_TMDB_PATH`): trending, tür listesi,
  `search/multi`, `discover/{movie|tv}`, koleksiyon, kişi (+combined_credits),
  TV sezon, popüler/top/upcoming/now_playing/on_the_air, film/dizi detay ve
  `recommendations|similar|watch/providers|keywords|external_ids|credits`.
- Parametreler endpoint bazında `getAllowedQueryKeys` ile sınırlanır;
  `api_key`, `Authorization`, `Host`, yinelenen, bilinmeyen veya aşırı uzun
  değerler 400 döner.
- `_vercel_share` önizleme parametresi ve `...path` catch-all artığı yok sayılır;
  upstream'e gitmez.

## 3. Sınırlar

| Sınır | Değer |
| --- | --- |
| Path uzunluğu | 256 |
| Tam istek URL uzunluğu | 2048 |
| Query değeri | 512 (arama sorgusu 120) |
| Sayfa | 1–500 |
| Upstream yanıt gövdesi | 10 MiB (akış kontrollü) |
| Görsel gövdesi | 8 MiB; yalnız raster MIME allowlist (`image/jpeg`, `image/png`, `image/webp`, `image/gif`, `image/avif`; **SVG reddedilir**); hedef yalnız `image.tmdb.org`/`img.tmdb.org` |
| Upstream zaman aşımı | 10 sn |
| Eşzamanlı upstream | 16 (görsel: 8); aşımda 429 + `Retry-After: 1` |
| Cache | TMDB girişleri 500 (LRU), görsel 300, TTL endpoint tabanlı / 7 gün |
| In-flight paylaşımı | Aynı cache anahtarı tek upstream isteği |

Upstream fetch'leri `redirect: 'manual'` kullanır; 3xx başka origin'e gitmez ve
`Location` istemciye taşınmaz (Round 22.3).

## 4. İstemci IP güven sınırı

- Vercel handler yolu (`trustPlatformHeaders: true`, `trustProxy: false`):
  yalnız `x-vercel-forwarded-for` (yoksa `x-real-ip`) okunur; ilk geçerli IP
  seçilir. İstemcinin `X-Forwarded-For` başlığı yok sayılır.
- Genel Express/standalone yolu: `trust proxy` ayarı Express semantiğiyle
  uygulanır (`boolean | hop sayısı | CIDR/liste | (address, hopIndex) => boolean`);
  varsayılan soket adresidir. Callback istisnası güvenli biçimde `false` olur.
- IPv4-mapped IPv6 düz IPv4'e normalize edilir; geçersiz/boş IP yok sayılır,
  güvenilir IP yoksa soket adresi, o da yoksa `unknown`.
- Platform başlıkları yalnız Vercel çalışma ortamında (ör. `VERCEL=1`) veya açık
  `trustPlatformHeaders` ile güvenilir; `trustProxy: false` platform başlıklarını
  da kapatır.

## 5. Hız sınırı ve maliyet

- Kayan pencere, IP başına; varsayılan 60 istek / 60 sn. Endpoint maliyeti:
  `search/*` 2, `{movie|tv}/{id}` 2, `similar|recommendations` 2,
  `person/{id}/combined_credits` 3, diğer 1.
- 429 yanıtı pozitif tam sayı `Retry-After`, `X-RateLimit-Limit`,
  `X-RateLimit-Remaining` ve `code: rate_limit_exceeded` döner.
- Kök ve standalone Vercel handler aynı `RateLimitStore` sözleşmesini kullanır;
  varsayılan adaptör `InMemoryRateLimitStore` (içinde aynı kayan pencere);
  `/api/tmdb-status` ve bilinmeyen yollar upstream kotasını tüketmez.
- Round 22.4: `RateLimitStore.consume(RateLimitRequest): Promise<RateLimitDecision>`
  atomik sözleşmesi eklendi (`key`, `cost`, `now` → `allowed`, `remaining`,
  `retryAfterSeconds`). Gelecekte Redis/Upstash adaptörü aynı sözleşmeyi
  uygulayacak; harici hesap kurulmadı (**BLOCKED**).
- Depo reddederse handler'lar **fail-closed** davranır: HTTP 503,
  `code: rate_limit_unavailable`, `Retry-After: 5`, `X-RateLimit-Remaining: 0`,
  `X-CineTrack-Source: error`; upstream'e istek atılmaz. Kullanıcıya ham depo
  hatası/URL dönmez (`rateLimitUnavailablePayload`).
- **Bilinen sınır:** Varsayılan bellek adaptörü sıcak instance belleğindedir;
  deployment genelinde ortak kota değildir, soğuk başlangıçta sıfırlanır.
  Küresel koruma için Vercel Firewall/WAF (B-4) veya Redis tabanlı adaptör
  (B-6) gerekir. Sözleşme hazır olduğundan adaptör eklemek endpoint
  davranışını değiştirmez.
- **Küçük yapılandırma farkı (P3):** Express middleware'de loopback'te
  `CINETRACK_TMDB_RATE_LIMIT=0` limiter'ı kapatır; Vercel handler'lar 0/geçersiz
  değeri güvenli varsayılan 60'a çevirir (Vercel'de her zaman açık).

## 6. Cache ve hata davranışı

- Başarılı upstream yanıtı cache'lenir; hata yanıtı cache'lenmez.
- Upstream hata gövdesi ham geçmez; yalnız `status_code`, `status_message`,
  `success`, `code` sınırlı alınır; anahtar/Bearer/JWT/URL redakte edilir.
- Ağ hatası/zaman aşımı/aşırı gövde 502 + güvenli `code`
  (`upstream_timeout`, `upstream_unreachable`, `upstream_payload_too_large`).
- Upstream 429'da 1–6 haneli `Retry-After` korunur.
- Stale cache yalnız ağ/timeout/boyut hatalarında döner; `X-CineTrack-Source:
  stale-cache`, `X-CineTrack-Stale-Reason` güvenli sınıf, yaş saniye başına.
- Log yalnız güvenli hata sınıfı yazar (`console.error('TMDB request failed:',
  reason)`); ham hata/URL/anahtar yazılmaz.

## 7. Yerel doğrulama

```bash
npm ci
npm run lint
npm test                       # 1128/1128 (bu tur)
npm run test:taste             # 440/440
npm ci --prefix tmdb-proxy-service
npm audit --omit=dev --audit-level=high --prefix tmdb-proxy-service
cd tmdb-proxy-service && node --experimental-strip-types --input-type=module \
  -e "const h = await import('./api/[...path].ts'); if (typeof h.default !== 'function') process.exit(1)"
```

Proxy odak testleri: `tests/tmdb-proxy-*.test.mjs` +
`tests/image-proxy-hardening.test.mjs` (49 test). Canlı TMDB testi değildir.

## 7b. Kaynak tekliği ve ayna (Round 22.4)

- Kanonik kaynak: `src/server/security.ts` ve `src/server/tmdb-proxy.ts`.
- Standalone paket kopyası: `tmdb-proxy-service/src/server/`.
- `node scripts/sync-tmdb-proxy.mjs` kopyalar; `--check` farkta çıkış 1 verir.
- `tests/tmdb-proxy-round22.4-rate-limit-store.test.mjs` drift'i ve iki
  handler'ın maliyet/redirect/secret-leak davranışını doğrular.
- Standalone paket bağımsız deploy edilebildiği için fiziksel tek paket
  refaktörü yapılmadı (**PLANNED**); ayna + test koruması **DONE**.

## 8. Canlı doğrulama (BLOCKED)

```bash
node scripts/check-tmdb-proxy.mjs https://<adres>
# çıkış 0 = canlı kanıt; 2 = TMDB_PROXY_BASE_URL yok (SKIPPED/NOT CONFIGURED)
```

- Mevcut Vercel adresi SSO/Deployment Protection arkasında (302) ve
  `TMDB_PROXY_BASE_URL` tanımlı değil. Bu turda canlı istek yapılmadı/doğrulanmadı.
- Canlı kanıt koşulları: `TMDB_API_KEY` Production'da; mobil erişilebilir HTTPS
  adres; `check-tmdb-proxy.mjs` çıkış 0 ve `source=live`; ardından Android
  canlı testi (`-PtmdbLiveOnly=true -PtmdbLiveRequire=true`).
- Ayrıntı: `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` §10–14,
  `docs/BLOCKED_EXTERNAL_TASKS.md` B-1…B-4.
