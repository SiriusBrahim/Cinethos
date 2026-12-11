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
   - **Proxy modu:** derlemede `TMDB_BASE_URL=<proxy adresi>` ve
     `TMDB_PROXY_MODE=true`. İstemci anahtarı bilmez; anahtar proxy'de durur.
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

- Derleme: `TMDB_BASE_URL=https://<sunucu-kökü>` ve `TMDB_PROXY_MODE=true`.
  Taban URL sunucunun köküdür; istemci `/api/tmdb` ekler.
- `TmdbApi.get` proxy modunda `path` parametresiyle çağırır; `api_key` ve
  `Authorization` **göndermez**. Anahtar boşken boş `api_key=` de gönderilmez.
- Proxy modunda `isConfigured` yalnız taban URL'e bakar.

### Dağıtım adımı

1. Sunucuyu yayına al: `npm ci && npm run build`, sonra `TMDB_API_KEY=<anahtar> NODE_ENV=production node server.ts`.
2. Sunucuyu HTTPS arkasına koy (ters proxy). Android istemcisi düz HTTP kabul etmez.
3. APK'yı proxy adresiyle derle:
   `./gradlew :app:assembleDebug -PTMDB_BASE_URL=https://<alan-adı> -PTMDB_PROXY_MODE=true`.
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
