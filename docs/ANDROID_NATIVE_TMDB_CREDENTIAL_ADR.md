# ADR — TMDB kimlik bilgisi istemciden çıkarıldı (P1-1 / A9)

- Tarih: 2026-12-10
- Durum: Kabul edildi
- Kapsam: `ANDROID_NATIVE`, `android/app/build.gradle`, `core/network/TmdbConfig.kt`

## Bağlam

Android APK'sı `TMDB_API_KEY` ve `TMDB_READ_TOKEN` değerlerini `BuildConfig`
sabit alanlarına yazıyordu. APK herkese açık indirilebildiği için bu değerler
istemciye dağıtılıyordu; R8/ProGuard gibi gizleme yöntemleri güvenlik sayılmaz.
Ayrıca CI, anahtar secret'ı yoksa derlemeyi erken düşürüyordu; bu da anahtarsız
bir yapının test edilmesini imkânsız kılıyordu.

## Karar

1. `BuildConfig` yalnız **sır olmayan** değerleri taşır:
   `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE`.
2. `TMDB_API_KEY` ve `TMDB_READ_TOKEN` APK'ya hiçbir biçimde yazılmaz.
3. Uygulama iki modda çalışır:
   - **Proxy modu:** derlemede tek giriş `TMDB_PROXY_BASE_URL=<proxy kökü>`
     (Round 20; Gradle özelliği veya ortam değişkeni). BuildConfig'e
     `TMDB_BASE_URL` ve `TMDB_PROXY_MODE=true` olarak yansır. İstemci anahtarı
     bilmez; anahtar proxy'de durur.
   - **Yapılandırılmamış mod:** varsayılan TMDB adresi + anahtar yok → uygulama
     "TMDB kataloğu henüz bağlı değil" durumunu gösterir, çökmez. Yerel
     kütüphane, yedek ve öneri motorunun yerel kısmı çalışmaya devam eder.
4. Canlı TMDB testi anahtarı yalnız **test JVM'ine** ortam değişkeninden alır
   (`systemProperty`). Anahtar yoksa test atlanır (SKIPPED), anahtar varsa koşar.

## Sonuçlar

- Anahtarsız `assembleDebug`, `lintDebug` ve `testDebugUnitTest` yeşildir.
- Proxy bu depoda yok; proxy modu bir dağıtım seçeneği olarak açık bırakıldı.
- Kabul edilen risk: proxy kurulmadan yayınlanan APK'da uzak katalog kapalıdır.
  Bu, anahtarı istemciye dağıtmaktan daha düşük bir risktir; kullanıcıya yalan
  bir "çalışıyor" durumu göstermez.
- Cihazda uçtan uca canlı katalog doğrulaması bu turda yapılmadı (NOT RUN:
  proxy yok, emülatör yok). CI'da anahtar varsa canlı test koşar.

## Uygulama kanıtı

- `android/app/build.gradle` — `buildConfigField` satırları (yalnız URL + bayrak).
- `android/app/src/main/java/app/cinethos/mobile/core/network/TmdbConfig.kt` —
  `isConfigured`, `fromBuildConfig()`.
- `.github/workflows/android.yml` — anahtar zorunluluğu ve BuildConfig anahtar
  kontrolü kaldırıldı; APK'da kimlik bilgisi **olmadığını** doğrulayan adım eklendi.
- `android/app/src/test/java/app/cinethos/mobile/core/network/TmdbCredentialBoundaryTest.kt`.

## Ek — 2026-12-10: proxy sunucu tarafı ve istemci sözleşmesi (P1-8 / A1)

Proxy bu depoda **zaten var**; bu turda istemci ona bağlandı ve 429 başlığı düzeltildi.

### Sunucu

- Uç: `GET /api/tmdb?path=<tmdb yolu>&<sorgu parametreleri>` — `src/server/tmdb-proxy.ts`
  (`handleTmdb`), bağlama `src/server/app.ts` (`app.get('/api/tmdb', tmdbRateLimiter, tmdbProxy.handleTmdb)`).
- Kimlik: yalnız sunucu ortam değişkeni **`TMDB_API_KEY`**. İstemciden gelen istekte
  anahtar aranmaz; `api_key` sunucuda eklenir.
- İzin listesi: yalnız `ALLOWED_TMDB_PATH` yolları ve `ALLOWED_TMDB_QUERY_KEYS`
  parametreleri iletilir; diğerleri 400 döner. İstemciden `api_key` gönderilirse 400.
- Durum kodu ve gövde aynen döner. **429 için `Retry-After` başlığı korunur**
  (bu turda eklendi).
- Ek koruma: IP başına hız sınırı (`CINETRACK_TMDB_RATE_LIMIT`), 10 MiB yanıt sınırı,
  180 sn bellek içi önbellek, ağ hatasında bayat önbellek.

### İstemci

- Derleme (Round 20): tek giriş `TMDB_PROXY_BASE_URL=https://<sunucu-kökü>`.
  Taban URL sunucunun köküdür; istemci `/api/tmdb` ekler.
- `TmdbApi.get` proxy modunda `path` parametresiyle çağırır; `api_key` ve
  `Authorization` **göndermez**. Anahtar boşken boş `api_key=` de gönderilmez.
- Proxy modunda `isConfigured` yalnız taban URL'e bakar.

### Dağıtım adımı

1. Sunucuyu yayına al: `npm ci && npm run build`, sonra `TMDB_API_KEY=<anahtar> NODE_ENV=production node server.ts`.
2. Sunucuyu HTTPS arkasına koy (ters proxy). Android istemcisi düz HTTP kabul etmez.
3. APK'yı proxy adresiyle derle (Round 20 tek giriş):
   `./gradlew :app:assembleDebug -PTMDB_PROXY_BASE_URL=https://<alan-adı>`.
4. Doğrula: `curl 'https://<alan-adı>/api/tmdb?path=/discover/movie&with_genres=28'` 200 döner ve gövdede `_source` alanı bulunur.

### Durum

- Sunucu kodu ve istemci sözleşmesi: **hazır ve testli** (MockWebServer 5 test, Node proxy testi 3).
- **Dağıtım yapılmadı.** Bu depoda barındırılan bir örnek yok; `TMDB_BASE_URL`
  verilmeden derlenen APK'da uzak katalog kapalıdır. Bu, yayın için **engeldir**
  (P1-8 hâlâ YARIM: kod tamam, dağıtım yok). Gerçek ağ üzerinden proxy denemesi
  yapılmadı (NOT RUN).

## Ek — 2026-12-10: A3 sunucu doğrulaması (P1-8 dağıtım)

- `npm ci` başarılı (737 paket).
- `npm run build` (Vite) başarılı (2.23 sn).
- Sunucu başlatma: `TMDB_API_KEY=dummy-key NODE_ENV=production PORT=3099 node server.ts` → "Cinethos is running at http://127.0.0.1:3099 (production)".
- Uç nokta denemesi: `GET /api/tmdb?path=/discover/movie&with_genres=28` → HTTP 401, gövde `{"status_code":7,"status_message":"Invalid API key..."}`. Bu, proxy'nin TMDB'ye ulaştığını ve kimliği sunucudan eklediğini gösterir; sahte anahtar nedeniyle TMDB reddetti.
- Gerçek 200 ve `_source` alanı doğrulanmadı: geçerli `TMDB_API_KEY` yok. Dağıtım yapılmadı (barındırma/alan adı yok). P1-8 dağıtım maddesi YARIM kalır; yayın engeli olarak işaretli.
- Node proxy testi: `node --test tests/tmdb-proxy-retry-after.test.mjs` → 3/3 geçti.

## Ek — 2026-12-11: dağıtım kılavuzu ve üretim modu duman testi (P1-8)

- `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` eklendi: Docker/Node çalıştırma, TLS ters
  proxy, `-PTMDB_BASE_URL` ile APK derleme ve `curl` duman testleri.
- Üretim modu yeniden koşuldu (`NODE_ENV=production PORT=3099`, anahtarsız):
  `GET /api/tmdb/status` yolunun doğru adı `/api/tmdb-status` ve yanıtı
  `{"configured":false,"source":"demo"}`. `GET /api/tmdb?path=/discover/movie&with_genres=28`
  → **200**, gövdede `_source: "demo"` ve `X-CineTrack-Source: demo`.
- Sahte anahtarla (`TMDB_API_KEY=dummy-key`, `PORT=3100`): `/api/tmdb-status` →
  `{"configured":true,"source":"live","cacheEntries":0}`; `/api/tmdb` → **401**
  (`status_code: 7`, "Invalid API key"). Yani istek gerçekten TMDB'ye gitti ve
  anahtar sunucuda eklendi.
- İzin listesi: `path=/account` → 400, istemci `api_key=x` → 400, bilinmeyen
  parametre (`foo`) → 400.
- `node --test tests/tmdb-proxy-retry-after.test.mjs` → 3/3.
- Kalan engel: barındırma adresi + gerçek anahtar. Docker bu ortamda kurulu
  değil, imaj derlenmedi. Cihazda APK → proxy zinciri NOT RUN.

## Ek — 2026-12-13: canlı test proxy'ye taşındı, demo verisi canlı sayılmıyor

Bu turda üç gerçek sorun bulundu ve düzeltildi.

### Bulgular

1. `TmdbLiveIntegrationTest` doğrudan `https://api.themoviedb.org/3/` adresine
   gidiyordu ve anahtarı test JVM'ine alıyordu. Proxy sözleşmesi hiç sınanmıyordu;
   yani "canlı test yeşil" sonucu proxy hakkında kanıt değildi.
2. Anahtar yoksa sınıf `assumeTrue` ile sessizce atlanıyordu. Genel test işi
   yeşil kalıyordu; atlanan test başarı gibi görünüyordu.
3. Proxy anahtarsız çalışırken `/api/tmdb` **200** ve demo verisi dönüyordu.
   İstemci `X-CineTrack-Source` başlığını okumadığı için demo filmler canlı
   katalog gibi görünebiliyordu. Aynı sorun `stale-cache` (bayat önbellek)
   yanıtı için de vardı.

### Düzeltmeler

- `TmdbApi.get`: `X-CineTrack-Source` başlığını okur. `demo` → `NotConfigured`,
  `stale-cache` → `Network`, `error` → `Server`. Demo ve bayat veri canlı
  sayılmaz; repository kendi önbelleğine düşer veya açık hata gösterir.
- `TmdbLiveIntegrationTest`: proxy modunda ve `/api/tmdb?path=...` sözleşmesiyle
  koşar. Durum ucu `configured=true` ve `source=live` olmalıdır. Poster, arama,
  detay ve sayfalama proxy üzerinden doğrulanır. İstemci anahtar göndermez.
- `-PtmdbLiveRequire=true`: proxy adresi yoksa test atlanmaz, başarısız olur.
  `-PtmdbLiveOnly=true` / `-PtmdbLiveExclude=true`: canlı sınıf ayrı işte koşar,
  genel işte görünmez.
- `.github/workflows/android.yml`: canlı adım proxy durum ucunu önce `curl` ile
  doğrular; adres yoksa `SKIPPED / NOT CONFIGURED` yazar. Genel test işi canlı
  sınıfı dışlar.
- `.github/workflows/tmdb-live.yml`: ayrı canlı iş; `scripts/check-tmdb-proxy.mjs`
  ile sözleşmeyi ve negatif testleri denetler. Adres yoksa açıkça atlandı der.
- `scripts/check-tmdb-proxy.mjs`: 4 canlı uç + durum ucu + 3 negatif test +
  kimlik sızıntısı taraması. Exit 0 canlı, 1 başarısız, 2 atlandı.

### Durum ayrımı (2026-12-13)

| Aşama | Durum | Kanıt |
| --- | --- | --- |
| Proxy kodu hazır | TAMAMLANDI | `tests/tmdb-proxy-retry-after.test.mjs`, `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` |
| Proxy dağıtımı tamamlandı | YAPILMADI | Barındırma adresi ve alan adı yok |
| Gerçek TMDB bağlantısı doğrulandı | YAPILMADI | `TMDB_API_KEY` yok; `source=live` görülmedi |
| Android istemcisi proxy'ye bağlandı | KOD HAZIR | `TmdbProxyModeTest` (çevrimdışı), `TmdbApi` sözleşmesi |
| Emülatörde canlı veri gösterildi | NOT RUN | Canlı proxy adresi yok |
| Fiziksel cihazda canlı veri gösterildi | NOT RUN | Canlı proxy adresi yok |

### Kanıt sınırı

Demo modunda alınan HTTP 200, sahte anahtarla alınan 401 veya atlanan canlı test
canlı bağlantı kanıtı değildir. Bu turda canlı bağlantı **doğrulanmadı**.


## Ek — 2026-12-14: geçici doğrudan debug APK istisnası (Round 19'da kaldırıldı)

Round 18'de geçici cihaz testi için doğrudan TMDB bağlantısı açık opt-in
olarak eklenmişti: `-PtmdbEmbedApiKey=true`, `TMDB_DIRECT_API_KEY` ve
anahtarlı debug APK adımları. Anahtar APK'dan çıkarılabildiği için bu istisna
Round 19'da **tamamen kaldırıldı**.

- `android/app/build.gradle`: `tmdbEmbedApiKey`, `TMDB_DIRECT_API_KEY` ve
  ilgili derleme korumaları yoktur.
- `TmdbConfig`: artık `apiKey` veya `readToken` alanı taşımaz; istemci yalnız
  proxy modunda (`TMDB_PROXY_MODE=true`) çalışır. `TmdbApi` hiçbir koşulda
  `api_key` parametresi veya `Authorization` başlığı üretmez.
- `.github/workflows/android.yml`: anahtarlı APK üreten/doğrulayan adımlar ve
  anahtarlı Release yayını yoktur; artifact adı `Cinethos-Android-APK-Keyless`.
- Testler: doğrudan anahtar BuildConfig okuma testi ve doğrudan canlı TMDB
  çağrısı kaldırıldı. MockWebServer testlerindeki sahte anahtarlar yalnız test
  sabitidir; APK'ya, kaynağa veya loga girmez.

Böylece normal ve debug APK'lar gerçek TMDB anahtarı taşımaz. Canlı veri yalnız
sunucu tarafında anahtarı tutan proxy üzerinden okunur.

## Ek — Vercel bağımsız proxy girişi

`api/[...path].ts`, mevcut proxy hizmetini Vercel Node Function olarak sunar:
`/api/tmdb-status`, `/api/tmdb` ve `/api/tmdb-image`. Vercel runtime
Environment Variables alanında `TMDB_API_KEY` tanımlanmalıdır. GitHub Actions
secret'ı Vercel'e otomatik aktarılmaz. Android istemcisi henüz proxy'ye
bağlanmamıştır; Vercel dağıtımı ve canlı smoke test beklemededir.

## Ek — 2026-12-29: Round 21 güvenlik sıkılaştırması

- **HTTPS zorunluluğu:** `TmdbConfig.isValidProxyBaseUrl` üretimde yalnız
  `https` kabul eder; `http`, diğer şemalar, boş adres, query/fragment ve URL
  kullanıcı bilgisi reddedilir. Test istisnası yalnız açık
  `allowInsecureLoopbackForTests=true` ile ve yalnız loopback host için geçerlidir;
  `fromBuildConfig()` bu bayrağı asla açmaz. BuildConfig alanları değişmedi:
  yalnız `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE`.
- **Sunucu endpoint/parametre allowlist'i:** `ALLOWED_TMDB_PATH` medya tipi
  eşleşmeleri sabit olacak şekilde daraltıldı; her endpoint için ayrı query
  parametresi allowlist'i uygulanır. Path traversal, çift kodlama, encoded slash,
  mutlak URL, `api_key`, `Authorization`, `Host`, yinelenen ve bilinmeyen
  parametreler 400 döner. Anahtar yalnız sunucuda en son eklenir.
- **Güvenli hata yanıtları:** Upstream hata gövdesi ham geçmez; yalnız güvenli
  alanlar ve redakte edilmiş kısa mesaj döner. Ağ hatası/timeout/aşırı boyut 502
  ile güvenli kod döner; ham hata mesajı loga/istemciye yazılmaz. 429
  `Retry-After` korunur.
- **Sınırlar:** Path 256, URL 2048, değer 512 karakter; yanıt 10 MiB; timeout
  10 sn; eşzamanlı upstream 16; IP rate limit 60/dk (örnek başına, ortak kota
  değil); endpoint maliyeti search/detay/similar 2, combined_credits 3.
- **Testler:** Yeni `tests/tmdb-proxy-security.test.mjs` 10 test geçti; tam Node
  paketi 1100/1100; Android birim testleri (canlı sınıf hariç) 438/438 geçti.
  Gizli bilgi taraması: APK/DEX/kaynakta gerçek anahtar veya token yok.
- **Durum:** Canlı TMDB doğrulaması Vercel erişimi/Deployment Protection nedeniyle
  **BLOCKED**; bu tur kod hazırlığıdır, canlı entegrasyon değildir.

## Ek — 2026-12-29: Round 22 son güvenlik kontrolleri

- **Güvenilir IP:** Vercel platform başlıkları (`x-vercel-forwarded-for`,
  `x-real-ip`) kullanılır; istemcinin `X-Forwarded-For` değeri doğrudan
  güvenilmez. Sahte başlık ile kota aşma engellenir; geçersiz/boş değerler
  güvenli fallback kullanır.
- **Retry-After:** Boş aktif kayıt ve yüksek maliyet durumları güvenli şekilde
  ele alınır; sonuç her zaman pozitif tam sayıdır. Vercel handler ve Express
  middleware aynı hesaplamayı kullanır.
- **Header ayrımı:** Query yasakları (`api_key`, `Authorization`, `Host`)
  reddedilir; istemci HTTP başlıkları upstream'e taşınmaz.
- **Release APK:** `allowInsecureLoopbackForTests` release DEX'inde bulunmaz;
  HTTP test istisnası production build'e sızmadı.
- **Gizli bilgi taraması:** `default-debug`, `proxy-debug`,
  `release-unsigned` APK'larında gerçek anahtar/token bulunmadı.
- **Durum:** Canlı TMDB doğrulaması **BLOCKED** (Vercel erişimi yok).

## Ek — 2026-12-29: Round 22.1 IP, Retry-After ve proxy sınırları

- Vercel ve genel Express/standalone IP güven sınırı ayrıştırıldı.
- `trustProxy` gerçek anlamda uygulanır; kapalıyken client IP soket adresidir.
- Retry-After her durumda en az 1 saniye pozitif tam sayıdır.
- In-memory limiter instance bazlıdır; deployment-wide garanti vermez.
- PR #71 Kotlin derleme hatası master base commit `8d692fb...` kaynaklıdır.
