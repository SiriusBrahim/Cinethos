# Android — TMDB Proxy Dağıtım Kılavuzu (P1-8)

Bu belge, `src/server/tmdb-proxy.ts` proxy'sini yayına alma adımlarını ve
istemci APK'sının bu proxy'ye nasıl bağlandığını anlatır.

Durum (2026-12-13): **proxy kodu hazır ve testli; dağıtım yapılmadı.**
Eksik olan iki şey bir HTTPS barındırma adresi ve geçerli bir `TMDB_API_KEY`.
Bu ikisi sağlanınca aşağıdaki adımlar tek seferde yeterlidir.

## 1. Sözleşme

- Uç: `GET /api/tmdb?path=<tmdb yolu>&<sorgu parametreleri>`
- Durum ucu: `GET /api/tmdb-status` (tire ile; `/api/tmdb/status` değil).
- İstemci anahtar göndermez. `api_key` sunucuda eklenir.
- Kimlik yalnız sunucu ortam değişkeni `TMDB_API_KEY` ile verilir.
- Yalnız `ALLOWED_TMDB_PATH` yolları ve `ALLOWED_TMDB_QUERY_KEYS`
  parametreleri geçer; diğerleri 400 döner. İstemciden `api_key` gelirse 400.
- Başarılı yanıt gövdesi aynen döner. Hata yanıtlarında durum kodu korunur;
  gövde güvenli alanlara indirgenir ve 429 için `Retry-After` başlığı korunur.
- Her yanıt `X-CineTrack-Source` başlığı taşır.

### Canlı ve demo ayrımı

| Başlık (`X-CineTrack-Source`) | Anlamı | Canlı katalog sayılır mı? |
| --- | --- | --- |
| `live` | TMDB'den gelen gerçek yanıt | Evet |
| `demo` | Anahtar yok, gömülü demo verisi | **Hayır** |
| `stale-cache` | TMDB'ye ulaşılamadı, sunucu bayat önbelleği döndü | **Hayır** |
| `error` | İstek reddedildi veya TMDB hata verdi | **Hayır** |

`/api/tmdb-status` yanıtı `{"configured": bool, "source": "live"|"demo"}` döner.
`configured=false` ise anahtar yoktur. **Dikkat:** durum ucundaki `source` yalnız
modu bildirir; geçersiz bir anahtar da `source=live` görünür. Anahtarın gerçekten
çalıştığını yalnız `/api/tmdb` isteğinin `X-CineTrack-Source: live` dönmesi
kanıtlar. Demo yanıtının gövdesi ayrıca `"_source": "demo"` alanı taşır; canlı
yanıtta bu alan **bulunmaz**.

Android istemcisi bu başlığı okur: `demo` yanıtı "TMDB bağlı değil" durumuna,
`stale-cache` yanıtı ise önbellek/ağ hatası durumuna çevrilir. Demo verisi
canlı veri olarak gösterilmez.

## 2. Sunucuyu çalıştırma

Doğrudan Node ile:

```bash
npm ci
npm run build
TMDB_API_KEY=YOUR_TMDB_API_KEY NODE_ENV=production PORT=3000 node server.ts
```

Docker ile (depoda `Dockerfile` var):

```bash
docker build -t cinethos-proxy .
docker run -d --name cinethos-proxy \
  -p 3000:3000 \
  -e TMDB_API_KEY=YOUR_TMDB_API_KEY \
  -e NODE_ENV=production \
  -v cinethos-data:/app/data \
  cinethos-proxy
```

`/app/data` kalıcı disk olmalıdır; sunucu bunu veri dizini olarak kullanır.
Platform ters proxy kullanıyorsa `CINETRACK_TRUST_PROXY=true` verin; hız sınırı
gerçek istemci IP'sini bu bayrakla görür.

## 3. HTTPS arkasına koyma

Android istemcisi `targetSdk 35` ile derlenir; platform cleartext HTTP'yi
reddeder ve uygulamada `usesCleartextTraffic` açık değildir. Bu yüzden proxy
HTTPS ile sunulmalıdır. Örnek Caddy:

```
katalog.example.com {
    reverse_proxy 127.0.0.1:3000
}
```

TLS bitince adres `https://katalog.example.com` olur. Bu adres istemciye
`TMDB_BASE_URL` olarak verilir.

## 4. Sözleşme duman testi (tek komut)

```bash
node scripts/check-tmdb-proxy.mjs https://katalog.example.com
```

Betik sırayla şunları doğrular ve her satırı `PASS`/`FAIL` yazar:

1. `/api/tmdb-status` → 200, `configured=true`, `source=live`.
2. `/discover/movie`, `/discover/tv`, `/search/multi&query=matrix`, `/movie/550`
   → 200, `X-CineTrack-Source: live`, boş olmayan beklenen JSON.
3. Negatif testler: geçersiz path → 400, istemci `api_key` → 400, bilinmeyen
   parametre → 400.
4. Yanıtlarda `api_key` alanı, `Authorization` başlığı veya TMDB `status_code: 7`
   (geçersiz anahtar) yok.

Çıkış kodları: `0` canlı bağlantı doğrulandı, `1` başarısız, `2` atlandı
(`TMDB_PROXY_BASE_URL` yok). **Yalnız 0 sonucu canlı bağlantı kanıtıdır.**
HTTP 200 tek başına yetmez; `source=live` zorunludur.

Elle:

```bash
curl -s https://katalog.example.com/api/tmdb-status
# beklenen: {"configured":true,"source":"live",...}

curl -si 'https://katalog.example.com/api/tmdb?path=/discover/movie&with_genres=28' | head -20
# beklenen: 200, X-CineTrack-Source: live, TMDB gövdesi
```

## 5. APK'yı proxy'ye bağlama

Round 20'den itibaren tek yapılandırma girişi `TMDB_PROXY_BASE_URL`'dir
(Gradle özelliği, yerel `gradle.properties` veya CI ortam değişkeni):

```bash
cd android
./gradlew :app:assembleDebug \
  -PTMDB_PROXY_BASE_URL=https://katalog.example.com
```

Bu adres BuildConfig'e yalnız `TMDB_BASE_URL` (değer) ve `TMDB_PROXY_MODE=true`
olarak yansır. Anahtar, kısa ömürlü token veya kullanıcıya özel sır bu alana
konmaz. Adres verilmezse `TMDB_PROXY_MODE=false` olur; uzak katalog kapalıdır ve
Keşfet ekranı "TMDB kataloğu henüz bağlı değil" durumunu gösterir. Eski
`TMDB_BASE_URL` + `TMDB_PROXY_MODE` derleme girişi kaldırıldı.

## 6. Canlı istemci testi (ayrı CI işi)

```bash
cd android
TMDB_PROXY_BASE_URL=https://katalog.example.com ./gradlew :app:testDebugUnitTest \
  -PtmdbLiveOnly=true -PtmdbLiveRequire=true
```

- Test proxy üzerinden koşar: durum ucu, popüler film/dizi, arama, detay,
  sayfalama ve poster URL'leri.
- İstemci `api_key` veya `Authorization` göndermez.
- `-PtmdbLiveRequire=true` atlamayı yasaklar: adres yoksa test **başarısız** olur.
- Genel test koşusu `-PtmdbLiveExclude=true` ile bu sınıfı dışlar; böylece
  "atlandı" satırı genel işte başarı gibi görünmez.
- CI: `.github/workflows/android.yml` içindeki "Live TMDB integration test
  (proxy)" adımı ve ayrı `.github/workflows/tmdb-live.yml` işi. Proxy adresi
  yoksa ikisi de açıkça `SKIPPED / NOT CONFIGURED` yazar.

Gerekli GitHub ayarları (değerleri commit'e veya rapora yazmayın):

- Repo **variable** ya da **secret**: `TMDB_PROXY_BASE_URL` = proxy kök adresi.
- Sunucu tarafında (GitHub değil, barındırma platformu) **`TMDB_API_KEY`.

## 7. Bu ortamda doğrulananlar (2026-12-13)

- Node proxy testleri: `node --test tests/tmdb-proxy-retry-after.test.mjs`.
- Sunucu üretim modunda ayağa kalktı; `/api/tmdb-status` anahtar durumunu
  doğru bildirdi.
- Anahtarsız `/api/tmdb` isteği demo modunda 200 ve `_source: "demo"` döndü;
  `node scripts/check-tmdb-proxy.mjs` bu sunucuyu **canlı saymadı** (exit 1).
- Sahte anahtarla (`configured=true`, `source=live`): `/api/tmdb` isteği TMDB'den
  **401** ve `status_code: 7` aldı, başlık `X-CineTrack-Source: error` oldu.
  Betik yine **canlı saymadı** (exit 1). Yani durum ucunun `source=live`
  demesi tek başına kanıt değildir.
- İzin listesi, istemci `api_key` reddi ve bilinmeyen parametre 400 döndü.
- Android: `TmdbProxyModeTest` demo/bayat kaynak eşlemesini çevrimdışı doğrular.

## 8. Doğrulanamayanlar (yayın engeli)

- Gerçek `TMDB_API_KEY` yok: `source=live` ve gerçek TMDB gövdesi görülmedi.
- Barındırma adresi yok: HTTPS üzerinden uçtan uca istek yapılmadı.
- `docker build`: bu ortamda Docker kurulu değil, imaj derlenmedi.
- Emülatörde ve fiziksel cihazda APK → proxy → TMDB zinciri **NOT RUN**.

Yayın kapısı: yukarıdaki dört madde tamamlanmadan P1-8 "TAMAMLANDI"
sayılmaz. Kod tarafı kapalıdır; kalan iş dağıtım ve gerçek anahtardır.

## 9. Round 18 bulguları (2026-12-29)

Dağıtılan API-only Vercel projesi:
`https://cinethos-tmdb-2i7q9ox0b-ai-whispers.vercel.app`

- **Engel (BLOCKED):** Vercel SSO / Deployment Protection açık. Bu adrese
yapılan her istek `302` ile `vercel.com/sso-api` ve ardından Vercel login
sayfasına (`200`, HTML) yönlenir. `node scripts/check-tmdb-proxy.mjs <adres>`
sonucu: 0 geçti, 8 başarısız, çıkış kodu 1. Android istemcisi de bu adrese
canlı veri erişemez. SSO kaldırılmadan veya korumasız bir adres verilmeden
canlı akış doğrulanamaz. Token gömme ve SSO aşma denenmedi.
- **İstemci düzeltmesi:** Proxy modunda `2xx` artık tek başına canlı sayılmaz;
`X-CineTrack-Source: live` zorunludur. Eksik/bilinmeyen başlık (ör. SSO HTML
sayfası) `CatalogError.UnexpectedSource` olur ve arayüzde hata/ret gösterilir.
- **Detay sözleşmesi:** Proxy `append_to_response` için yalnız `credits`,
`videos`, `keywords` kabul eder. İstemci detayı `append_to_response=credits`
ile ister; benzer ve önerilen listeleri `/movie/{id}/similar` ve
`/movie/{id}/recommendations` uçlarından ayrı okur. Böylece detay isteği 400
ile reddedilmez.
- **Detay ekranı:** TMDB detayı geldiğinde tür, süre/sezon, kadro, ekip,
arka plan görseli, benzer yapımlar ve önerilenler gösterilir; yükleme, hata ve
"Tekrar dene" durumları eklidir. Önbellekten gelen detay ayrıca işaretlenir.
- **SQLite testi:** `tests/sqlite-archive.test.mjs` fikstürü 30 günlük tombstone
saklama süresini aştığı için kırılıyordu; damga çalışma anına göre 1 saat öncesine
sabitlendi. Test artık geçer.

## 10. Round 19 — güvenli erişim ve Vercel mimari kararı (2026-12-29)

### Güvenlik temizliği

Geçici doğrudan anahtar gömme mekanizması kaldırıldı: `tmdbEmbedApiKey`,
`TMDB_DIRECT_API_KEY`, anahtarlı APK adımları ve anahtarlı Release yayını yok.
Artifact adı `Cinethos-Android-APK-Keyless`. Normal ve debug APK'lar anahtar
taşımaz; proxy adresi yoksa uygulama dürüst "TMDB bağlı değil" durumunu gösterir.

### Vercel engeli (hâlâ açık)

`https://cinethos-tmdb-2i7q9ox0b-ai-whispers.vercel.app/api/tmdb-status`
iskeleti HTTP **302** ile `vercel.com/sso-api` adresine yönlenir. Bu yanıt
gerçek TMDB yanıtı değildir. Bu turda SSO kaldırılmadı, token gömülmedi ve
koruma aşılmadı.

### Seçeneklerin değerlendirmesi

| Ölçüt | A. Korumasız genel API adresi | B. Sunucu taraflı mobil API geçidi | C. Vercel kimlik doğrulama / deployment erişim modeli |
| --- | --- | --- | --- |
| API anahtarı güvenliği | Anahtar yalnız sunucuda kalır; istemciye girmez. | Anahtar yalnız geçitte ve proxy'de kalır; en güçlü ayrım. | Anahtar sunucuda kalır. |
| Mobil erişilebilirlik | Yüksek: HTTPS genel uç, ek giriş yok. | Orta: istemciye geçit SDK'sı ve uygulama kanıtı gerekir. | Düşük: Vercel Authentication tarayıcı girişi ister; mobil API istemcisi uygun değildir. |
| Kullanıcı yetkilendirmesi | Yok; herkes okur. | İsteğe bağlı: kullanıcı hesabı, uygulama kanıtı (Play Integrity/App Check) veya imzalı kısa ömürlü token. | Vercel hesabına bağlı; uygulama kullanıcısına uygun değil. |
| Kötüye kullanım ve hız sınırı | Vercel Firewall IP başına sınır + fonksiyon içi ikincil sınır; küresel kota değildir. | Geçit seviyesinde küresel kota, cihaz/uygulama başına sınır ve kötüye kullanım engelleme. | Deployment Protection erişimi kısıtlar; API hız sınırı sağlamaz. |
| İşletme maliyeti | Düşük: mevcut Vercel planı. | Orta-yüksek: ek geçit hizmeti ve yapılandırma. | Düşük-orta; ancak mobil istemci için işlevsel değil. |
| Bakım kolaylığı | Kolay: tek proxy dağıtımı. | Zor: iki katman, anahtar/kanıt döngüsü. | Orta; Vercel ayarına ve hesap erişimine bağlı. |
| Vercel uyumluluğu | Evet: Production dağıtımı korumasız olmalı veya ayrı genel alan adı kullanılmalı. | Evet: Vercel proxy arkasına harici geçit konur. | Evet, ancak Vercel Authentication mobil istemci için uygun değil; Automation Bypass sırrı istemciye gömülemez. |

### Karar gerekçesi

Kısa vadede **A** önerilir: yalnız proxy'nin bulunduğu Production dağıtımı,
kontrollü bir alan adında herkese açık API ucu olur; anahtar yalnız Vercel
ortam değişkeninde kalır. Bu adres istemciye gömülü sır değildir, çünkü
kimlik doğrulaması istemciden değil sunucudan gelir. Kötüye kullanım artarsa
**B** (sunucu taraflı geçit + uygulama kanıtı) yükseltme yolu olarak kalır.
**C** mobil API için uygun değildir: Vercel Authentication kullanıcıyı
tarayıcıda oturum açmaya zorlar; Deployment Protection bypass sırrı APK'ya
gömülürse çıkarılabilir ve SSO'yu aşmak anlamına gelir.

### Kullanıcı müdahalesi gereken ayar

SSO'yu biz kapatmadık. Canlı doğrulama için kullanıcı şunlardan birini yapmalı:

1. Vercel proje ayarlarında **Deployment Protection** bölümünde Production
   dağıtımını korumasız bırakmalı (veya Standard Protection'da Production'ı
   hariç tutmalı) ve genel Production adresini vermeli; ya da
2. Android istemcisinin erişebileceği, sunucu tarafında doğrulanan korumasız
   bir API geçidi adresi vermeli.

Bu ayar değişmeden canlı TMDB doğrulaması **BLOCKED** kalır.

### Round 19 doğrulama sonuçları

- Android birim testleri (canlı sınıf hariç): **416 test, 0 hata, 0 atlanan — PASSED**.
  `TmdbProxyModeTest` 12, `TmdbDetailsRepositoryTest` 4,
  `TmdbCredentialBoundaryTest` 4, `TmdbResilienceTest` 7, `MediaImageUrlTest` 4.
- Node tam test paketi: **1090/1090 PASSED** (SQLite arşiv ve proxy testleri dahil).
- `lintDebug`, `assembleDebugAndroidTest` ve `legacy-fixture:assembleDebug`: **PASSED**.
- APK taraması (`default-debug`, `proxy-debug`, `release-unsigned`): BuildConfig'de
  yalnız `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE` var. DEX
  dosyalarında `TMDB_API_KEY`, `TMDB_READ_TOKEN`, `TMDB_DIRECT_API_KEY`,
  `tmdbEmbedApiKey`, `api_key=`, `Bearer` ve JWT deseni **yok**. Test sahte
  anahtarları da APK'da yok. (DEX'teki `Authorization` metni OkHttp
  kütüphanesinin `Proxy-Authorization` sabitidir; uygulama kodu bu başlığı
  üretmez.)
- `node scripts/check-tmdb-proxy.mjs <Vercel adresi>`: **0 geçti, 8 başarısız**
  (hepsi HTTP 302) — canlı bağlantı doğrulanmadı.
- Android canlı proxy testi (`-PtmdbLiveOnly=true -PtmdbLiveRequire=true`):
  **6 test, 6 FAILED, 0 skipped** — SSO yönlendirmesi nedeniyle.

### CI notu (PR #71)

`6e71117` commit'inin `push` çalıştırmaları (Cinethos CI, Native Android APK,
Android Emulator Tests) **başarılıdır**. Aynı commit'in `pull_request`
çalıştırmaları PR #71 birleştirme referansında (`6e71117` → `master`)
düşmektedir. Yerelde yeniden üretilen kök neden: `master` tarafındaki
`android/app/src/main/java/app/cinethos/mobile/explore/CinethosExploreViewModel.kt`
27–29. satırlarda Kotlin dizelerinde kaçışlı `\"` karakterleri var; bu dosya
`ANDROID_NATIVE` dalında yoktur. PR #71'e ve `master` dalına dokunulmadı; bu hata PR #71 kapsamı dışında ayrı düzeltme gerektirir.

## 11. Round 20 — güvenli mobil erişim hazırlığı (2026-12-29)

### Proxy yapılandırması (tek giriş noktası)

- **Tek giriş:** `TMDB_PROXY_BASE_URL`. Gradle özelliği (`-PTMDB_PROXY_BASE_URL=...`),
  yerel `gradle.properties` veya CI ortam değişkeni olarak verilir. Değer boşsa
  `TMDB_PROXY_MODE=false` olur; yapılandırılmamış mod dürüstçe kapalı kalır.
- **BuildConfig:** Yalnız sır olmayan `TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`,
  `TMDB_PROXY_MODE`. Proxy adresi kaynak kodda sabit değildir.
- **Çalışma zamanı yapılandırması:** Değerlendirildi, bu turda uygulanmadı.
  Kullanıcının girdiği URL, cihazda çalıntı trafik için kötü amaçlı bir proxy'ye
  yönlendirme riski taşır; üstelik kullanıcıya özel token APK'ya konmamalıdır.
  Adres değişikliği yeni derleme ile yapılır.
- **Doğrulama:** Boş, sorgu/fragman içeren veya geçersiz şemalı adres
  yapılandırılmış sayılmaz; istek atılmaz ve kontrollü `NotConfigured` durumu
  gösterilir (`TmdbConfig.isValidProxyBaseUrl`).

### İstemci denetimi ve düzeltmeler

| Konu | Durum |
| --- | --- |
| Proxy adresi tek nokta | `TMDB_PROXY_BASE_URL`; debug/release aynı alanları taşır. |
| Boş/geçersiz adres | `isConfigured=false`; istek yok, kontrollü hata. |
| SSO 302 | OkHttp yönlendirmeyi izlemez; 3xx `CatalogError.AccessProtected` olur. |
| SSO HTML 200 | `X-CineTrack-Source` yok/`live` değilse `UnexpectedSource`; JSON/canlı sayılmaz. |
| `X-CineTrack-Source` | Yalnız `live` canlı kabul edilir. |
| Demo / bayat / hata | `DemoData`, `StaleCache`, `Server` ayrı tipler; hiçbiri canlı değil. |
| Bozuk JSON | Tipli `CatalogError.Parse`; ham istisna UI'ya çıkmaz. |
| Zaman aşımı/ağ kopması | Tipli `Network`; kontrollü hata ve önbellek yedeği. |
| Yeniden deneme | Keşfet, Arama, Detay ve Sana Özel hata/çevrimdışı durumlarında var. |

### Mobil API mimarisi — A / B / C

| Ölçüt | A. Herkese açık proxy + güçlü sunucu hız sınırı | B. Sunucu tarafı doğrulamalı proxy | C. Uygulama backend'i + kullanıcı oturumu |
| --- | --- | --- | --- |
| Güvenlik | Anahtar sunucuda kalır; kötüye kullanım hız sınırına bağlıdır. | Uygulama kanıtı/kısa ömürlü bilet ile en güçlü istemci ayrımı. | Kullanıcı oturumu güçlü kimlik verir; backend ek saldırı yüzeyi. |
| Kullanıcı yetkilendirmesi | Yok; anonim okuma. | İsteğe bağlı hesap + uygulama kanıtı. | Zorunlu giriş; kullanıcı hesabı gerekir. |
| API anahtarı gizliliği | İstemcide yok; yalnız sunucu ortamında. | İstemcide yok; geçitte ve proxy'de. | İstemcide yok; backend'de. |
| Rate limiting | Vercel Firewall + fonksiyon içi IP sınırı; küresel kota sınırlıdır. | Geçit seviyesinde cihaz/uygulama/küresel sınır. | Backend ve oturum başına sınır. |
| Kötüye kullanım riski | Orta; IP değiştiren istemci sınırı aşabilir. | Düşük-orta; kanıt ve kota ile azalır. | Düşük; hesap kapatma ve audit ile yönetilir. |
| Maliyet | Düşük (mevcut Vercel planı). | Orta-yüksek (geçit/SDK). | Yüksek (backend + kimlik + veritabanı). |
| Uygulama karmaşıklığı | Düşük; yalnız HTTPS taban URL. | Orta; SDK/kanıt akışı ve bilet yönetimi. | Yüksek; giriş, oturum yenileme, backend istemcisi. |
| Bakım | Kolay; tek proxy. | Orta; iki katman ve anahtar döngüsü. | Zor; kullanıcı ve oturum verisi bakımı. |

**Not:** APK'ya sabit bir uygulama tokenı gömmek gerçek kimlik doğrulama
sağlamaz. Token APK'dan çıkarılabilir ve tüm cihazlar aynı sırrı paylaşır;
bu yalnız gizlenmiş bir paylaşılan sır sunar. Gerçek doğrulama sunucu tarafında
imzalı kısa ömürlü bilet veya uygulama/cihaz kanıtı ister.

**Öneri:** Kısa vadede **A** (yalnız proxy'nin bulunduğu, herkese açık HTTPS
Production ucu + sıkı hız sınırı ve yanıt boyutu sınırı). Kötüye kullanım veya
hesap özellikleri gelirse **B** yükseltme yolu; **C** yalnız kullanıcı hesabı,
tercih senkronizasyonu gibi gerçek sunucu hesabı gerekince seçilmelidir. C
seçilse bile TMDB anahtarı istemciye girmez.

### Vercel'de kullanıcı tarafından yapılacak işler (biz yapmadık)

Hedef proje: Round 18/19'da API-only dağıtılan mevcut Vercel projesi
(`cinethos-tmdb-2i7q9ox0b-ai-whispers.vercel.app` kısa adresiyle raporlanan
proje). Yeni proje oluşturulmadı, ayar değiştirilmedi, dağıtım yapılmadı.

1. **Doğru projeyi seçin.** Production ortamının bu depodaki `api/[...path].ts`
   fonksiyonunu ve `/api/tmdb`, `/api/tmdb-status` uçlarını içermesi gerekir.
2. **Ortam değişkeni:** Production (ve gerekirse Preview) ortamında yalnız
   sunucu tarafında `TMDB_API_KEY` tanımlayın. Değeri kimseye/rapora yazmayın;
   istemciye veya GitHub action'a girmesin. Preview ve Production ortam
   değişkenleri ayrıdır; Preview'a anahtar koymak Production'ı yapılandırmaz.
3. **Deployment Protection:** Production dağıtımı için Vercel Authentication /
   SSO'yu kapatın veya Standard Protection'da Production'ı kapsam dışı bırakın
   (ya da yalnız `/api/*` için korumasız bir yol/alan adı tanımlayın). Neden:
   mobil API istemcisi tarayıcı oturumu açamaz; 302 + SSO HTML canlı veri değildir.
   Automation Bypass tokenını APK'ya gömmeyin — bu SSO'yu aşmak ve sırrı dağıtmak
   olur. Preview korumaları mobil istemciyi etkilemez; istemci Production
   adresini kullanır. Koruma açıksa `/api/tmdb-status` 302 döner ve tüm canlı
   doğrulama BLOCKED kalır.
4. **Hız sınırı ve maliyet:** Vercel Firewall / WAF kuralıyla IP başına istek
   sınırı koyun; fonksiyon içi `CINETRACK_TMDB_RATE_LIMIT` ikincil sınırdır.
   Yanıt önbelleği ve 10 MiB sınırı kötüye kullanımı azaltır; yine de küresel
   kota değildir. Trafik artarsa B mimarisine geçişi değerlendirin.
5. **Dağıtım:** Production'a dağıtın ve genel HTTPS adresini alın (Vercel domaini
   veya bağlı alan adı). Adresi gizli tutmayın; istemciye gömülen sır değildir.
6. **Doğrulama:** Adres elde sonra `node scripts/check-tmdb-proxy.mjs https://<adres>`
   çıkış 0 ve tüm uçlarda `source=live` vermeli. Ardından APK'yı
   `-PTMDB_PROXY_BASE_URL=https://<adres>` ile derleyin veya GitHub repo
   variable/secret `TMDB_PROXY_BASE_URL` olarak ekleyin ve canlı işi koşturun.
   Başarısızlıkta 302/HTML yanıtını canlı saymayın.

### Round 20 doğrulama sonuçları (2026-12-29)

- Android birim testleri (canlı sınıf hariç): **433 test, 0 hata, 0 atlanan — PASSED**.
  Yeni: `TmdbProxyModeTest` 19, `TmdbResilienceTest` 9, `TmdbDetailsRepositoryTest` 4,
  `TmdbCredentialBoundaryTest` 6, `TmdbScreenDataFlowTest` 6.
- Node tam test paketi: **1090/1090 PASSED**.
- `lintDebug`, `assembleDebugAndroidTest`, `legacy-fixture:assembleDebug`: **PASSED**.
- APK taraması (`default-debug`, `proxy-debug`, `release-unsigned`): BuildConfig
  yalnız proxy URL/bayrak/resim tabanı taşır; DEX'te `TMDB_API_KEY`,
  `TMDB_READ_TOKEN`, `TMDB_DIRECT_API_KEY`, `tmdbEmbedApiKey`, `api_key=`,
  `Bearer`, JWT deseni ve test sahte anahtarı **yok**.
- `node scripts/check-tmdb-proxy.mjs <Vercel adresi>`: **0 geçti, 8 başarısız**
  (hepsi HTTP 302).
- Android canlı proxy testi: **6 test, 6 FAILED, 0 skipped** (SSO 302 nedeniyle).
- Emülatör: yerel ortamda KVM, sistem imajı ve cihaz yok — **NOT RUN**;
  GitHub Actions emülatör işi commit sonrası CI'da koşar.
- Gerçek TMDB verisi Android ekranlarında **doğrulanmadı**; ekran akışı yalnız
  MockWebServer ile simüle edildi. Kod hazırlığı, canlı entegrasyonun tamamlandığı
  anlamına gelmez.

## 12. Round 21 — güvenlik ve üretim hazırlığı (2026-12-29)

Ayrıntılı değerlendirme: `docs/ANDROID_NATIVE_PROXY_SECURITY_REVIEW.md`.
Bu bölüm yalnız özet ve kanıt sınırını verir.

### 12.1 Kodda uygulanan güvenlik önlemleri

- **HTTPS zorunluluğu:** `TmdbConfig.isValidProxyBaseUrl` üretimde yalnız HTTPS
  kabul eder. HTTP, FTP, dosya şemaları, query/fragment ve URL kullanıcı bilgisi
  reddedilir. HTTP yalnız açık `allowInsecureLoopbackForTests=true` test bayrağı
  ve yalnız loopback host (`localhost`, `127.0.0.1`, `::1`) için kabul edilir;
  `fromBuildConfig()` bu bayrağı hiçbir zaman açmaz. Manifest'te
  `usesCleartextTraffic` açık değildir; `targetSdk 35` cleartext HTTP'yi
  platformda da engeller.
- **Endpoint allowlist:** `ALLOWED_TMDB_PATH` yalnız uygulamanın kullandığı
  uçları kabul eder; medya tipi eşleşmesi sabittir. Path regex'i tamamen
  çapalıdır; `../`, çift kodlama, ters slash, mutlak URL, `//host` ve encoded
  slash 400 döner.
- **Query doğrulaması:** Her endpoint için ayrı parametre allowlist'i vardır
  (`getAllowedQueryKeys`). `api_key`, `Authorization`, `Host`, bilinmeyen ve
  yinelenen parametreler 400 döner. `api_key` sunucuda en son eklenir.
- **İstek sınırları:** Path 256, tam istek adresi 2048, parametre değeri 512
  karakter; upstream yanıtı 10 MiB; upstream zaman aşımı 10 sn; eşzamanlı
  upstream isteği varsayılan 16; aynı cache anahtarı için tek-uçuş paylaşımı.
- **Güvenli hata yanıtları:** Upstream hata gövdesi ham geçmez; yalnız
  `status_code`, `status_message`, `success`, `code` alanları alınır. Anahtar,
  `Bearer`/JWT token, `api_key=` ve `http(s)` URL'leri redakte edilir. Ağ
  hatası/zaman aşımı/aşırı boyut 502 ile güvenli `code` döner; ham hata mesajı
  loga ve istemciye yazılmaz. Bayat önbellek nedeni de güvenli sınıf kodudur.
- **Rate limiting:** IP başına kayan pencere (`CINETRACK_TMDB_RATE_LIMIT`,
  varsayılan 60/dk); 429 + `Retry-After`; endpoint maliyeti (search 2, detay 2,
  similar/recommendations 2, combined_credits 3, diğer 1). Bellek tabanlı sayaç
  sıcak örnek başına çalışır; birden fazla örnek arasında ortak kota değildir.
  Redis/Upstash eklenmedi.
- **Android istemcisi:** Round 20 davranışları korunur: tek yapılandırma girişi,
  geçersiz adreste istek yok, SSO 302 izlenmez, SSO HTML `UnexpectedSource`,
  yalnız `X-CineTrack-Source: live` canlı, `DemoData`/`StaleCache`/`Server`/
  `Parse`/`Network` ayrı; `api_key`/`Authorization` gönderilmez.

### 12.2 Testlerle doğrulananlar (çevrimdışı / simüle)

| Test | Sayı | Sonuç | Tür |
| --- | --- | --- | --- |
| `tests/tmdb-proxy-security.test.mjs` | 10 | PASSED | Sahte `fetchImpl`/Mock |
| `tests/tmdb-proxy-retry-after.test.mjs` | 5 | PASSED | Sahte `fetchImpl`/Mock |
| Tam Node paketi | 1100 | PASSED (1100/1100) | Çevrimdışı |
| Android birim testleri (canlı sınıf hariç) | 438 | PASSED (0 hata, 0 atlanan) | MockWebServer/Robolectric/JVM |
| `TmdbProxyModeTest` | 21 | PASSED | MockWebServer |
| `TmdbCredentialBoundaryTest` | 9 | PASSED | JVM |
| `TmdbResilienceTest` | 9 | PASSED | MockWebServer/Robolectric |
| `TmdbDetailsRepositoryTest` | 4 | PASSED | MockWebServer/Robolectric |
| `TmdbScreenDataFlowTest` | 6 | PASSED | MockWebServer/Robolectric |
| `npm run lint` (eslint + tsc) | — | PASSED | Statik |
| `lintDebug`, `assembleDebug`, `assembleDebugAndroidTest`, `legacy-fixture:assembleDebug` | — | PASSED | Derleme |
| APK/DEX gizli bilgi taraması (`default-debug`, `proxy-debug`, `release-unsigned`) | 3 APK | PASSED | Statik |

Gizli bilgi taraması: APK'ların BuildConfig'inde yalnız `TMDB_BASE_URL`,
`TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE` var. DEX dosyalarında `TMDB_API_KEY`,
`TMDB_READ_TOKEN`, `TMDB_DIRECT_API_KEY`, `tmdbEmbedApiKey`, `api_key=`,
`Bearer`, JWT deseni, test sahte anahtarları ve `server-secret-test-key-123`
yok. `proxy-debug` DEX'inde yalnız test amaçlı `https://proxy.example.invalid`
vardır; sır değildir. Kaynak taramasında yalnız CI workflow'daki secret
referansları ve tarama desenleri eşleşti.

### 12.3 Vercel'de kullanıcı tarafından yapılması gerekenler

Vercel paneline erişilmedi; hiçbir Vercel ayarı değiştirilmedi, dağıtım ve yeni
proje yapılmadı, Deployment Protection/SSO kaldırılmadı ve token gömülmedi.
Kullanıcı Production ortamında `TMDB_API_KEY` tanımlamalı, mobil API
istemcisinin erişebileceği bir HTTPS API adresi (korunan yol/alan adı veya
herkese açık proxy ucu) sağlamalı, Vercel Firewall/WAF ile IP sınırı koymalı ve
`node scripts/check-tmdb-proxy.mjs https://<adres>` çıkış 0 / `source=live`
kanıtını vermelidir. Deployment Protection'ı kaldırmak varsayılan çözüm olarak
sunulmaz; Automation Bypass tokenı APK'ya gömülmez.

### 12.4 Henüz uygulanmayanlar ve doğrulanamayanlar

- A/B/C mimari karşılaştırması ve öneri: güvenlik değerlendirme belgesinde.
  Kısa vadede A (herkese açık HTTPS proxy + sıkı sınırlar); B yükseltme yolu;
  C yalnız gerçek sunucu hesabı gerekince. APK'ya sabit token, User-Agent veya
  özel başlık gerçek kimlik doğrulama sayılmaz. Cinethos'ta gerçek sunucu
  oturum sistemi yoktur; bu turda kurulmadı.
- Vercel Firewall/WAF etkinliği, Production `source=live`, Deployment
  Protection durumu ve uçtan uca APK → proxy → TMDB zinciri **BLOCKED**/
  doğrulanamadı.
- Yerel emülatör bu ortamda yok (KVM ve sistem imajı yok): emülatör testi
  **NOT RUN**; CI emülatör işi commit sonrası koşar.
- Gerçek TMDB verisi Android ekranlarında **doğrulanmadı — BLOCKED**.

## 13. Round 22 — Son güvenlik kontrolleri ve üretim hazırlığı

### 13.1 Güvenilir istemci IP'si (IMPLEMENTED, TESTED)

- IP kaynağı yalnız güvenilir platform başlıklarıdır: `x-vercel-forwarded-for`,
  `x-real-ip`.
- İstemcinin gönderdiği `X-Forwarded-For` başlığı doğrudan güvenilir kabul
  edilmez. Sahte veya zincirli `X-Forwarded-For` değerleri kota kovasını
  değiştirmez.
- Geçersiz/boş IP değerleri yok sayılır; güvenilir IP bulunamazsa soket/uzak
  adres veya `unknown` fallback kullanılır.
- IP değeri loglara yalnız güvenli sınıflandırma ile yazılır; kişisel veri
  saklanmaz.
- Vercel platform başlığı davranışının canlı ortamda doğrulanması **NOT VERIFIED**
  (panel erişimi yok).

### 13.2 Retry-After düzeltmesi (IMPLEMENTED, TESTED)

- Boş aktif kayıt durumunda `active[0]` yerine `now` kullanılır; `NaN`,
  `Infinity`, `0` veya negatif değer üretilmez.
- İstek maliyeti kota limitinden büyükse istek güvenli şekilde reddedilir ve
  `Retry-After` her zaman pozitif tam sayıdır.
- Pencere dolmak üzereyken en az 1 saniye döner; pencere tamamen dolunca eski
  kayıtlar düşer.
- Hem Express middleware hem Vercel handler aynı güvenli hesaplamayı kullanır.

### 13.3 HTTP header davranışı (IMPLEMENTED, TESTED)

- Query parametresi olarak gelen `api_key`, `Authorization`, `Host` reddedilir.
- HTTP header olarak gelen `Authorization`, `X-CineTrack-Token`,
  `X-Forwarded-Host`, `Host`, `Cookie` ve diğer istemci başlıkları upstream
  TMDB isteğine taşınmaz (`init.headers` tanımsız kalır).
- İstemci başlıkları ile query yasakları birbirinden ayrı davranış olarak
  belgelenmiştir.

### 13.4 Endpoint ve query allowlist regresyonu (IMPLEMENTED, TESTED)

- Round 21 allowlist korunmuştur: film/dizi keşfetme, çoklu arama, detay,
  credits, similar/recommendations, watch/providers, keywords, external_ids,
  sezon, tür, trending, popüler/top/en yüksek/yakında/yayında, koleksiyon,
  oyuncu detay/filmografisi ve görsel URL'leri.
- Path traversal, mutlak URL, encoded slash, yinelenen parametre, endpoint dışı
  parametre ve aşırı uzun istek reddedilir.
- Her endpoint için izinli parametreler `getAllowedQueryKeys` ile belirlenir;
  maliyet değerleri `getTmdbRequestCost` ile ağırlıklandırılır.

### 13.5 Rate limit ve kaynak sınırları (IMPLEMENTED, TESTED)

- Maksimum URL uzunluğu: 2048 karakter.
- Maksimum path uzunluğu: 256 karakter.
- Maksimum query değeri: 512 karakter.
- Arama sorgusu maksimumu: 120 karakter.
- Maksimum upstream yanıt boyutu: 10 MB (görsel: 8 MB).
- Upstream timeout: 10 saniye.
- Maksimum eşzamanlı upstream isteği: 16 (görsel: 8).
- IP bazlı rate limit ve endpoint maliyeti; 429 yanıtlarında `Retry-After`.
- Upstream 429 yanıtı güvenli şekilde iletilir.
- In-memory limiter birden fazla Vercel instance'ı arasında ortak kota
  sağlamaz: **BLOCKED / sınırlı**. Redis/Upstash eklenmedi; onay gerekir.

### 13.6 Android istemcisi (IMPLEMENTED, TESTED)

- Üretim proxy adresi yalnız HTTPS olabilir.
- HTTP yalnız izole test yapılandırmalarında (loopback MockWebServer) kabul
  edilir; `fromBuildConfig()` bu bayrağı açmaz.
- Release APK DEX'inde `allowInsecureLoopbackForTests` bulunmaz.
- OkHttp otomatik redirect takip etmez; 3xx/SSO HTML canlı sayılmaz.
- Yalnız `X-CineTrack-Source: live` canlı kabul edilir.
- Demo, stale-cache, server, parse ve access-protected hataları ayrıdır.
- Arama retry davranışı korunmuştur.
- Proxy adresi tek `TMDB_PROXY_BASE_URL` ayarından alınır.

### 13.7 APK ve gizli bilgi taraması (TESTED)

- Varyantlar: `default-debug`, `proxy-debug`, `release-unsigned`.
- BuildConfig ve DEX taramasında `TMDB_API_KEY`, `TMDB_READ_TOKEN`,
  `TMDB_DIRECT_API_KEY`, `tmdbEmbedApiKey`, `api_key=`, `Bearer`, JWT deseni
  ve Vercel token bulunmadı.
- `proxy-debug` DEX'inde yalnız test amaçlı `https://proxy.example` vardır;
  sır değildir.
- Release APK'da HTTP test istisnası bulunmaz.

### 13.8 Test ve CI sonuçları (TESTED)

- Node birim testleri: 1108 PASSED (0 failed, 0 skipped).
- Round 22 güvenlik testleri: 8 PASSED.
- Android birim testleri: 438 PASSED (0 failed, 0 skipped, canlı test hariç).
- Android lint: PASSED.
- Debug APK, proxy debug APK, release unsigned APK, instrumentation APK:
  PASSED.
- GitHub Actions (push): Cinethos CI, Maintenance Analysis, Native APK,
  Emulator Tests, TMDB Live Proxy Check PASSED.
- Canlı TMDB doğrulaması: SKIPPED / NOT CONFIGURED (TMDB_PROXY_BASE_URL yok).

### 13.9 Vercel kullanıcı kontrol listesi (USER ACTION REQUIRED)

1. Production ortamında `TMDB_API_KEY` tanımlayın (Sensitive).
2. Mobil istemcinin erişebileceği HTTPS API adresi sağlayın (korunan yol veya
   herkese açık proxy).
3. Vercel Firewall/WAF ile IP başına sınır koyun.
4. `node scripts/check-tmdb-proxy.mjs https://<adres>` komutunun çıkış 0 ve
   `source=live` döndüğünü doğrulayın.
5. Deployment Protection/SSO ayarlarını değiştirmeyin; Automation Bypass
   tokenını APK'ya gömmeyin.

### 13.10 Round 23 mimari önerisi (PROPOSED)

- A (anonim HTTPS proxy + sıkı sınırlar): kısa vadede önerilir.
- B (sunucu tarafı doğrulamalı kısa ömürlü erişim): yükseltme yolu.
- C (kullanıcı hesabı ve oturum): yalnız gerçek sunucu hesabı gerektiğinde.
- APK'ya sabit token, User-Agent veya özel başlık gerçek kimlik doğrulama
  sayılmaz.
- Cinethos'ta gerçek sunucu oturum sistemi yoktur; bu turda kurulmadı.


---

## 14. Round 22.1 — IP sınırı, Retry-After ve proxy güvenlik düzeltmeleri (TESTED)

### 14.1 IP güven sınırı
- Vercel serverless yolu platform başlıklarını (`x-vercel-forwarded-for`, `x-real-ip`)
  yalnız Vercel çalışma ortamı veya `trustPlatformHeaders: true` ile okur.
- Genel Express/standalone yolu varsayılan olarak soket adresini kullanır.
- `trustProxy` seçeneği gerçekten uygulanır: açıkken Express `req.ip` kullanılır,
  kapalıyken `X-Forwarded-For` yok sayılır.
- İstemcinin sahte `X-Forwarded-For` göndermesi rate limit kovasını değiştiremez.
- Çoklu IP içeren başlıkta soldaki ilk geçerli IP seçilir (deterministik).
- IPv4-mapped IPv6 (`::ffff:...`) düz IPv4'e normalize edilir.
- Geçersiz/boş değerler güvenilir IP sayılmaz; soket adresi veya `unknown` fallback.

### 14.2 Retry-After
- Boş `active` dizisi, limit sınırı, yüksek maliyet, sıfır/negatif zaman farkı,
  geçersiz zaman değerleri için hesaplama en az 1 saniye döner.
- `NaN`, `Infinity`, `undefined`, negatif veya sıfır değer üretilmez.
- Ana ve standalone Vercel handler aynı güvenli hesaplamayı kullanır.

### 14.3 Header ve query politikası
- İstemci `Authorization`, `X-CineTrack-Token`, `X-Forwarded-Host` ve Cookie
  başlıkları upstream TMDB isteğine taşınmaz.
- `api_key`, `token`, `access_token`, `authorization`, `secret` ve bilinmeyen
  query parametreleri 400 ile reddedilir.
- Upstream isteğinde yalnız sunucu `api_key` eklenir.

### 14.4 Çoklu instance sınırlaması (KNOWN LIMITATION)
- In-memory limiter Vercel'de instance başına çalışır; global kota sağlamaz.
- Güvenlik garantisi tek instance içindir; deployment-wide koruma için Vercel
  Firewall/WAF gerekir.
- Redis/Upstash eklenmedi.

### 14.5 PR #71 derleme hatası kökeni
- Hata `CinethosExploreViewModel.kt` (satırlar 27-29) base commit
  `8d692fbbed4c683ef57719f263bcf90d633fb8a6` (master) üzerinde bulunur.
- ANDROID_NATIVE dalı bu dosyayı içermemektedir; master kaynaklıdır.
- ANDROID_NATIVE üzerinde değişiklik yapılmadı.

## 15. Round 22.3 — Proxy handler uyumu ve redirect sıkılaştırması (2026-12-29)

- `f6b590d`: iki Vercel handler ortak `SlidingWindowRateLimiter` kullanır;
  `/api/tmdb-status` ve bilinmeyen yollar kota tüketmez; `_vercel_share` kök
  handler'da da yok sayılır; upstream fetch'lerde `redirect: 'manual'`.
- `0fe43b1`: Android `TmdbCatalogRepository` `CancellationException`'ı yeniden
  fırlatır; yinelenen `coil-compose` bağımlılığı kaldırıldı.
- Yerel sonuçlar: Node 1128/1128, Taste 440/440, proxy+görsel odak 49/49, Android 439
  test / 0 hata / 0 atlama, Android lint ve debug APK PASSED; standalone
  `npm ci` + audit + handler import PASSED.
- Canlı TMDB hâlâ **BLOCKED**: Vercel SSO 302 + `TMDB_PROXY_BASE_URL` yok.
  Bu durum değişmedi; canlı doğrulama tamamlandı sayılmaz.
- Güncel sözleşme/güvenlik/denetim: `docs/TMDB_PROXY.md`, `docs/SECURITY.md`,
  `docs/TECHNICAL_AUDIT.md`, `docs/BLOCKED_EXTERNAL_TASKS.md`.
