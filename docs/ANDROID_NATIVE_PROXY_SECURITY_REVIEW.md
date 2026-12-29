# Android — TMDB Proxy Güvenlik Değerlendirmesi (Round 21)

Tarih: 2026-12-29
Kapsam: `ANDROID_NATIVE` dalı; `src/server/tmdb-proxy.ts`,
`api/[...path].ts`, `tmdb-proxy-service/`, `android/app/src/main/.../TmdbConfig.kt`.

Bu belge güvenlik durumunu beş ayrı katmanda ayırır:

1. Kodda uygulanmış önlemler.
2. Testlerle doğrulanmış önlemler (çevrimdışı / simüle).
3. Vercel panelinde kullanıcı tarafından yapılması gereken işler.
4. Henüz uygulanmamış mimari öneriler.
5. Vercel erişimi olmadığı için doğrulanamayan özellikler.

Bu belge canlı TMDB entegrasyonunun tamamlandığını iddia etmez.

## 1. Kodda uygulanmış güvenlik önlemleri

### 1.1 Android istemcisi — HTTPS zorunluluğu

- Tek yapılandırma girişi `TMDB_PROXY_BASE_URL`; değer BuildConfig'e yalnız
  `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE` olarak yansır.
- `TmdbConfig.isValidProxyBaseUrl` üretimde yalnız `https` kabul eder.
  `http`, `ftp`, `file` ve diğer şemalar reddedilir; boş adres, eksik host,
  query, fragment ve URL kullanıcı bilgisi (`user:pass@`) reddedilir.
- `TmdbConfig.fromBuildConfig()` test bayrağını hiçbir zaman açmaz. Tek istisna
  `allowInsecureLoopbackForTests=true` olan açık test yapılandırmasıdır; bu
  bayrakla bile HTTP yalnız loopback host (`localhost`, `127.0.0.1`, `::1`)
  için kabul edilir. Release/üretim yapılandırmasına taşınmaz.
- AndroidManifest'te `usesCleartextTraffic` açık değildir ve
  `network_security_config` dosyası yoktur; `targetSdk 35` varsayılanı cleartext
  HTTP'yi platformda da engeller. HTTPS zorunluluğu OkHttp ve platform
  yapılandırmasıyla çelişmez.
- Geçersiz/boş yapılandırmada `TmdbApi.get` istek atmadan
  `CatalogError.NotConfigured` üretir.
- OkHttp yönlendirmeyi izlemez (`followRedirects(false)`,
  `followSslRedirects(false)`). 3xx yanıtı `AccessProtected` olur; SSO HTML
  sayfası `UnexpectedSource` olur ve canlı sayılmaz.
- Yalnız `X-CineTrack-Source: live` canlı kabul edilir. `demo`, `stale-cache`,
  `error` ve bilinmeyen kaynak canlı değildir.
- İstemci hiçbir koşulda `api_key` query parametresi veya `Authorization`
  başlığı göndermez; anahtar/token alanı taşımaz ve loglamaz.
- Ağ kopması, DNS hatası, zaman aşımı, bozuk JSON ve sunucu hataları ayrı tipli
  `CatalogError` değerlerine dönüşür. Hata mesajları URL veya kimlik içermez.

### 1.2 Sunucu proxy'si — endpoint ve parametre doğrulaması

- `ALLOWED_TMDB_PATH`: yalnız uygulamanın kullandığı uçlar. Medya tipi sabittir:
  `/movie/on_the_air` veya `/tv/now_playing` gibi geçersiz birleşimler yoktur.
  İzinli başlıca uçlar: `trending/{all|movie|tv}/{day|week}`,
  `genre/{movie|tv}/list`, `search/multi`, `discover/{movie|tv}`,
  `collection/{id}`, `person/{id}`, `person/{id}/combined_credits`,
  `tv/{id}/season/{n}`, `movie/{popular|top_rated|upcoming|now_playing}`,
  `tv/{popular|top_rated|on_the_air}`, `{movie|tv}/{id}` ve
  `{movie|tv}/{id}/{recommendations|similar|watch/providers|keywords|external_ids|credits}`.
- Path regex'i tamamen çapalıdır. `../`, çift kodlanmış `%252F`, ters slash,
  mutlak URL (`https://...`), protokol-göreli URL (`//host/...`), encoded slash
  ve bilinmeyen yollar 400 döner.
- Hedef host sabittir: `https://api.themoviedb.org/3${endpoint}`. İstemci URL'si
  asla doğrudan fetch edilmez; istemci başlıkları upstream'e kopyalanmaz.
- Parametreler endpoint bazlı doğrulanır (`getAllowedQueryKeys`): örneğin
  `append_to_response` yalnız detay ucunda, `query` yalnız `search/multi`'de,
  `page` yalnız liste/arama/keşif uçlarında kabul edilir.
- `api_key`, `Authorization`, `Host` ve bilinmeyen parametreler 400 ile
  reddedilir. Yinelenen parametreler (Express'in dizi üretmesi) 400 döner.
- `api_key` sunucuda, query parametreleri eklendikten sonra en son eklenir;
  istemci sunucu anahtarını ezemez.
- Path uzunluğu 256, tam istek adresi 2048, tek parametre değeri 512 karakter
  ile sınırlıdır; aşan istekler upstream'e gitmeden 400 döner.
- `sort_by` allowlist'i tarih sıralamalarını (`primary_release_date`,
  `first_air_date`) içerir; bilinmeyen alanlar reddedilir.

### 1.3 Sunucu proxy'si — yanıt ve hata sızıntısı

- Başarılı upstream yanıtı 10 MiB (testlerde yapılandırılabilir) sınırıyla
  okunur; `Content-Length` sınırı aşarsa gövde okunmadan iptal edilir.
- Upstream hata gövdeleri ham geçmez. `sanitizeUpstreamErrorBody` yalnız
  `status_code`, `status_message`, `success`, `code` alanlarını sınırlı uzunlukta
  alır; API anahtarı, `Bearer` token, JWT, `api_key=` ifadeleri ve `http(s)` URL'leri
  redakte edilir. JSON olmayan gövdeler için durum bazlı genel mesaj döner.
- 400, 401/403, 404, 429, 500, 502/503 durumları ayrı ele alınır. 429'da upstream
  `Retry-After` başlığı (yalnız 1–6 haneli saniye değeri) korunur.
- Ağ hatası, zaman aşımı ve aşırı büyük yanıt 502 ile güvenli `code` değerine
  (`upstream_timeout`, `upstream_unreachable`, `upstream_payload_too_large`)
  döner. Ham hata mesajı ne istemciye ne loga yazılır.
- Bayat önbellek yanıtındaki `X-CineTrack-Stale-Reason` başlığı da ham hata
  mesajı yerine güvenli sınıf kodu taşır.
- `/api/tmdb-status` ve `/api/tmdb` yanıtları `TMDB_API_KEY`, token veya dahili
  URL içermez.

### 1.4 Hız sınırı, eşzamanlılık ve maliyet

- IP başına kayan pencere sınırı vardır: Vercel/bekçi fonksiyon varsayılanı
  `CINETRACK_TMDB_RATE_LIMIT=60` istek / `CINETRACK_TMDB_RATE_WINDOW_MS=60000` ms;
  Express sunucusu varsayılanı loopback'te kapalı, loopback dışı hostta 60/dk.
- 429 yanıtında `Retry-After`, `X-RateLimit-Limit` ve
  `X-RateLimit-Remaining` başlıkları bulunur.
- Endpoint maliyeti: `search/*` 2, `{movie|tv}/{id}` 2,
  `{similar|recommendations}` 2, `person/{id}/combined_credits` 3, diğerleri 1.
  Maliyetli uçlar kotadan daha fazla tüketir.
- Eşzamanlı upstream istek sınırı varsayılan 16'dır; aşılırsa 429 +
  `Retry-After: 1` döner.
- Aynı cache anahtarı için tek-uçuş (in-flight) paylaşımı vardır.
- Upstream zaman aşımı 10 saniyedir (`AbortSignal.timeout`).
- Görsel proxy'sinde ayrıca MIME allowlist, 8 MiB gövde sınırı, 8 eşzamanlı
  indirme sınırı ve yalnız `image.tmdb.org` / `img.tmdb.org` hedefi vardır.

### 1.5 Sınırlar — bellek tabanlı sayaç

Bellek tabanlı sayaç (Vercel fonksiyonu ve Express süreci) sıcak örnek başına
çalışır. Birden fazla sunucu örneği arasında ortak kota **değildir**; soğuk
başlangıçta sıfırlanır. IP değiştiren istemci de sınırı aşabilir. Vercel
Firewall/WAF kuralı deployment genelinde IP sınırı için önerilir; ancak bu turda
Vercel paneline erişilmediği için etkinliği doğrulanamadı. Bu turda Redis,
Upstash veya başka harici bir servis eklenmedi.

## 2. Testlerle doğrulanmış önlemler (çevrimdışı)

Bu testler MockWebServer veya sahte `fetchImpl` ile koşar; gerçek TMDB veya
Vercel bağlantısı değildir.

### Proxy (`tests/tmdb-proxy-security.test.mjs`, 10 test)

- İzinli endpointler 200; hedef host sabit `https://api.themoviedb.org/3/...`.
- İzin verilmeyen endpoint, `../`, çift kodlama, ters slash, mutlak URL ve
  encoded slash 400; upstream'e istek gitmez.
- `api_key`, `Authorization`, `Host`, bilinmeyen parametre 400; istemci
  başlıkları upstream'e taşınmaz.
- Yinelenen parametre, endpoint dışı parametre, aşırı uzun query/URL 400.
- Aşırı büyük upstream yanıtı (Content-Length ve akış) 502; sızıntı yok.
- 400/401/403/404/500/502/503 için güvenli gövde; anahtar, token, URL, `api_key`,
  `Bearer` ve bilinmeyen alanlar yok.
- Upstream 429'da `Retry-After: 17` ve güvenli gövde korunur.
- Upstream timeout ve ağ hatası güvenli 502 + güvenli `code` döner.
- Eşzamanlı istek sınırı 429 + `Retry-After: 1` döner.
- Hız sınırı 429 + `Retry-After`; endpoint maliyeti kota tüketimini artırır.

### Mevcut proxy testleri

- `tests/tmdb-proxy-retry-after.test.mjs`: 5 test (yol/query iletimi, 429
  başlığı, allowlist reddi, `append_to_response`, Vercel `...path` yakalama).
- `tests/phases-all.test.mjs`, `tests/audit-spec-fixes.test.mjs`,
  `tests/spec-v6-improvements.test.mjs`: mevcut allowlist ve hız sınırı
  regresyonları korunur.

### Android (`android/app/src/test/.../core/network`)

- HTTPS geçerli, HTTP üretim yapılandırmasında geçersiz; HTTP yalnız açık test
  bayrağı + loopback ile kabul.
- Geçersiz/HTTP proxy adresinde istek gönderilmez.
- SSO 302 yönlendirmesi izlenmez; 1 istekten sonra `AccessProtected`.
- `demo` ve `stale-cache` canlı sayılmaz; 200 HTML / kaynak başlıksız yanıt
  `UnexpectedSource`.
- Bozuk JSON `Parse`; timeout/DNS/ağ kopması ayrı `Network` tipleri.
- İstemci `api_key` ve `Authorization` göndermez.

## 3. Vercel panelinde kullanıcının yapması gereken işler

Bu turda Vercel panelinde hiçbir değişiklik yapılmadı; dağıtım yapılmadı; yeni
proje oluşturulmadı; Deployment Protection/SSO kaldırılmadı veya değiştirilmedi.

1. Production dağıtımında `TMDB_API_KEY` ortam değişkenini yalnız sunucu
   tarafında tanımlayın. Değeri kimseye/rapora yazmayın.
2. Android API istemcisinin erişebileceği bir HTTPS API adresi sağlayın.
   Deployment Protection açıkken `/api/*` 302 + SSO HTML döner. Bu turda
   kaldırma kullanıcıya varsayılan çözüm olarak dayatılmaz; herkese açık
   korumasız bir API alan adı/geçidi de seçenek olarak sunulur.
   Automation Bypass tokenını APK'ya gömmeyin; SSO'yu aşmayın.
3. Vercel Firewall/WAF ile deployment genelinde IP başına istek sınırı
   tanımlayın. Fonksiyon içi sayaç ikincil sınırdır; küresel kota değildir.
4. `node scripts/check-tmdb-proxy.mjs https://<adres>` çıkış 0 ve tüm uçlarda
   `source=live` verene kadar canlı entegrasyon tamamlanmış sayılmaz.
5. Adres doğrulandıktan sonra APK'yı `-PTMDB_PROXY_BASE_URL=https://<adres>` ile
   derleyin ve canlı testi çalıştırın.

## 4. Henüz uygulanmamış mimari öneriler

### A / B / C karşılaştırması

| Ölçüt | A. Herkese açık proxy + sıkı hız sınırı | B. Sunucu tarafı doğrulama + kısa ömürlü bilet | C. Kullanıcı hesabı + oturum backend'i |
| --- | --- | --- | --- |
| Güvenlik seviyesi | Orta: anahtar sunucuda kalır; kötüye kullanım kotaya bağlı. | Yüksek: istemci/cihaz kanıtı ve kısa ömürlü imzalı bilet. | Yüksek: kimlik doğrulanmış oturum; backend ek saldırı yüzeyi. |
| Kötüye kullanım riski | Orta; IP rotasyonu sınırı aşabilir. | Düşük-orta; kanıt + kota ile azalır. | Düşük; hesap kapatma/audit ile yönetilir. |
| Uygulama karmaşıklığı | Düşük; tek HTTPS taban adres. | Orta; kanıt SDK'sı, bilet doğrulama/yenileme. | Yüksek; giriş, oturum, backend istemcisi. |
| Sunucu maliyeti | Düşük (mevcut proxy). | Orta-yüksek (geçit/SDK altyapısı). | Yüksek (backend + kimlik + veri deposu). |
| Bakım maliyeti | Kolay; tek proxy. | Orta; iki katman ve anahtar/kanıt döngüsü. | Zor; kullanıcı ve oturum verisi. |
| Ölçeklenebilirlik | İyi; kenar önbelleği ve WAF ile ölçeklenir. | İyi; geçit seviyesinde merkezi kota. | Orta; backend/DB ölçekleme gerekir. |
| Kullanıcı deneyimi | En iyi; giriş gerekmez. | İyi; ilk açılışta sessiz kanıt akışı gerekir. | Giriş zorunlu; ek sürtünme. |

APK'ya sabit uygulama tokenı, `User-Agent` veya özel HTTP başlığı gerçek kimlik
doğrulama sayılmaz: token APK'dan çıkarılabilir. Gerçek doğrulama sunucu
tarafında imzalı kısa ömürlü bilet veya cihaz/uygulama kanıtı gerektirir.

Cinethos'un mevcut kullanıcı sistemi gerçek sunucu kimlik doğrulaması sağlamaz:
veriler yerel cihaz deposunda ve isteğe bağlı dosya/GitHub senkronizasyonunda
tutulur; merkezi bir oturum backend'i yoktur. Bu turda kullanıcı oturumu altyapısı
kurulmadı.

**Öneri:** Kısa vadede **A** (yalnız proxy'nin bulunduğu herkese açık HTTPS API
adresi + WAF ve sunucu sınırları). Kötüye kullanım artarsa **B** yükseltme yolu.
**C** yalnız kullanıcı hesabı, profil/tercih senkronizasyonu gibi gerçek sunucu
hesabı gerekince seçilmelidir. C seçilse bile TMDB anahtarı istemciye girmez.

## 5. Vercel erişimi olmadığı için doğrulanamayan özellikler

- Vercel Firewall/WAF kuralının gerçekten etkin olup olmadığı.
- Production dağıtımının `/api/tmdb` uçlarında `source=live` dönmesi.
- Deployment Protection / SSO ayarının mobil erişime açık olup olmadığı.
- APK → HTTPS proxy → TMDB zincirinin gerçek cihaz/emülatörde çalışması.
- `node scripts/check-tmdb-proxy.mjs <Vercel adresi>` sonucu: Round 20'de 0
  geçti / 8 başarısız (HTTP 302) idi; bu turda Vercel ayarı değiştirilmedi.

Gerçek TMDB verisi Android'de gösterilmesi bu turun kriteri değildir ve
doğrulanmamıştır: **BLOCKED**.

## Round 22 ek notları

- Güvenilir istemci IP'si platform başlıklarından alınır; spoofed
  `X-Forwarded-For` yok sayılır.
- Retry-After hesaplaması boş aktif kayıt ve yüksek maliyet durumlarında
  güvenli hale getirildi.
- Query yasakları reddedilir; istemci HTTP başlıkları upstream'e taşınmaz.
- Release APK'da HTTP test istisnası bulunmaz; APK gizli bilgi taraması temiz.

## Round 22.1 ek notları

- IP spoofing, Retry-After NaN ve header/query politikası testlerle doğrulandı.
- Vercel platform başlıkları yalnız platform/Vercel handler yolunda güvenilir.
- Genel Express varsayılanı soket adresidir.
- Çoklu instance sınırlaması dokümante edildi.

## Round 22.3 ek notları (2026-12-29)

- İki Vercel handler ortak `SlidingWindowRateLimiter` kullanır; status ve 404
  yolları TMDB kotasını tüketmez.
- Root handler `_vercel_share` önizleme parametresini de yok sayar.
- Upstream TMDB/görsel fetch'leri `redirect: 'manual'` kullanır; 3xx başka
  origin'e gitmez ve `Location` istemciye taşınmaz.
- Kök/standalone `security.ts` ve `tmdb-proxy.ts` eşitliği parity testiyle
  korunur; standalone `package.json`/kilidi `proxy-addr` için doğrulanır.
- Ayrıntılı güncel özet: `docs/TMDB_PROXY.md`, `docs/SECURITY.md`,
  `docs/TECHNICAL_AUDIT.md`.
