# Geçici doğrudan TMDB APK'sı ve bağımsız Vercel proxy

Tarih: 2026-12-14
Dal: ANDROID_NATIVE

## Android — geçici doğrudan bağlantı

Normal derlemeler anahtar içermez. Yalnızca `-PtmdbEmbedApiKey=true` ve
derleme ortamında `TMDB_API_KEY` birlikte verildiğinde debug APK'ya
`TMDB_DIRECT_API_KEY` yazılır. Proxy modu ile aynı anda etkinleştirilemez.

GitHub Actions önce anahtarsız APK'yı derler, lint ve birim testlerini
çalıştırır; daha sonra güvenilir PR dışı koşulda secret ile geçici debug APK
üretir ve DEX içinde anahtarın varlığını doğrular. Anahtar değeri loglanmaz.

**Güvenlik:** APK'daki anahtar çıkarılabilir ve kamuya açık kabul edilmelidir.
Bu yöntem yalnızca geçici test içindir; üretim sürümünde kullanılmamalıdır.
Kötüye kullanım görülürse TMDB panelinden anahtar yenilenmelidir.

## Vercel — bağımsız proxy

`api/[...path].ts` mevcut TMDB proxy hizmetini Vercel Node Function olarak sunar:

- `GET /api/tmdb-status`
- `GET /api/tmdb?path=/discover/movie&page=1`
- `GET /api/tmdb-image?path=<poster-path>&size=w500`

Vercel projesinin Environment Variables alanında `TMDB_API_KEY` değerini
Encrypted/Sensitive olarak tanımlayın. GitHub secret'ı otomatik olarak Vercel'e
aktarılmaz; anahtarı Vercel'e kullanıcı kendisi eklemelidir. İlk doğrulamayı
Preview ortamında yapın. İsteğe bağlı rate-limit ayarları:

- `CINETRACK_TMDB_RATE_LIMIT=60`
- `CINETRACK_TMDB_RATE_WINDOW_MS=60000`

Dağıtım sonrası `/api/tmdb-status` için `configured=true`, gerçek TMDB
isteği için HTTP 200 ve `X-CineTrack-Source: live` beklenir. Ardından:

```bash
node scripts/check-tmdb-proxy.mjs https://<vercel-domain>
```

Android uygulaması bu proxy'ye bağlanmadı; doğrudan modda kalır. Vercel
dağıtımı, Vercel runtime anahtar tanımlaması ve canlı smoke test ayrı
tamamlanması gereken adımlardır.
