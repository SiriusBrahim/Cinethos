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
- Durum kodu ve gövde aynen döner; 429 için `Retry-After` başlığı korunur.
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

```bash
cd android
./gradlew :app:assembleDebug \
  -PTMDB_BASE_URL=https://katalog.example.com \
  -PTMDB_PROXY_MODE=true
```

Anahtar APK'ya girmez. `TMDB_BASE_URL` verilmezse uzak katalog kapalıdır ve
Keşfet ekranı "TMDB kataloğu henüz bağlı değil" durumunu gösterir.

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
