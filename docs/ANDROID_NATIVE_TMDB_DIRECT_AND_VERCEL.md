# Vercel bağımsız TMDB proxy'si

Tarih: 2026-12-14; güncelleme: 2026-12-29 (Round 19)
Dal: ANDROID_NATIVE

## Android — geçici doğrudan bağlantı kaldırıldı (Round 19)

Round 18'de eklenen geçici doğrudan API anahtarı gömme mekanizması Round 19'da
tamamen kaldırıldı. `tmdbEmbedApiKey`, `TMDB_DIRECT_API_KEY`,
`BuildConfigFields.tmdbDirectApiKey()` ve anahtarlı APK üretip yayımlayan
GitHub Actions adımları artık yoktur.

Normal ve debug APK'lar gerçek TMDB anahtarı içermez. Canlı veri yalnız sunucu
tarafında anahtarı tutan proxy üzerinden okunur; proxy adresi yoksa uygulama
"TMDB bağlı değil" durumunu gösterir. Geçici doğrudan anahtar testleri ve
doğrudan canlı TMDB çağrısı kaldırıldı.

## Vercel — bağımsız proxy

`api/[...path].ts` mevcut TMDB proxy hizmetini Vercel Node Function olarak sunar:

- `GET /api/tmdb-status`
- `GET /api/tmdb?path=/discover/movie&page=1`
- `GET /api/tmdb-image?path=<poster-path>&size=w500`

Vercel projesinin Environment Variables alanında `TMDB_API_KEY` değerini
Encrypted/Sensitive olarak tanımlayın. GitHub secret'ı otomatik olarak Vercel'e
aktarılmaz; anahtarı Vercel'e kullanıcı kendisi eklemelidir. İsteğe bağlı
rate-limit ayarları:

- `CINETRACK_TMDB_RATE_LIMIT=60`
- `CINETRACK_TMDB_RATE_WINDOW_MS=60000`

Dağıtım sonrası `/api/tmdb-status` için `configured=true`, gerçek TMDB
isteği için HTTP 200 ve `X-CineTrack-Source: live` beklenir. Ardından:

```bash
node scripts/check-tmdb-proxy.mjs https://<vercel-domain>
```

## Erişim durumu ve engel

Round 18'de dağıtılan adres
`https://cinethos-tmdb-2i7q9ox0b-ai-whispers.vercel.app` Vercel SSO /
Deployment Protection arkasındadır. İstekler HTTP 302 ile `vercel.com/sso-api`
adresine yönlenir; bu gerçek TMDB yanıtı değildir. Android uygulaması bu adrese
canlı veri için erişemez.

Seçeneklerin değerlendirmesi ve önerilen erişim mimarisi için
`docs/ANDROID_NATIVE_PROXY_DEPLOY.md` bölüm 10'a bakın. Kullanıcı Production
dağıtımını korumasız bırakmadan veya korumasız bir API geçidi adresi vermeden
canlı doğrulama **BLOCKED** kalır. SSO kaldırılmadı ve token gömülmedi.
