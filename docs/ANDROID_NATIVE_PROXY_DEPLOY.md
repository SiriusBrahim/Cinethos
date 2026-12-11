# Android — TMDB Proxy Dağıtım Kılavuzu (P1-8)

Bu belge, `src/server/tmdb-proxy.ts` proxy'sini yayına alma adımlarını ve
istemci APK'sının bu proxy'ye nasıl bağlandığını anlatır.

Durum: **istemci ve sunucu kodu hazır ve testli; yayına alma yapılmadı.**
Eksik olan iki şey bir barındırma adresi ve geçerli bir `TMDB_API_KEY`.
Bu ikisi sağlanınca aşağıdaki adımlar tek seferde yeterlidir.

## 1. Sözleşme

- Uç: `GET /api/tmdb?path=<tmdb yolu>&<sorgu parametreleri>`
- İstemci anahtar göndermez. `api_key` sunucuda eklenir.
- Kimlik yalnız sunucu ortam değişkeni `TMDB_API_KEY` ile verilir.
- Yalnız `ALLOWED_TMDB_PATH` yolları ve `ALLOWED_TMDB_QUERY_KEYS`
  parametreleri geçer; diğerleri 400 döner.
- Durum kodu ve gövde aynen döner; 429 için `Retry-After` başlığı korunur.
- Anahtar yoksa uç "demo" modunda yanıt verir (`_source: "demo"`).
  Bu mod canlı katalog yerine geçmez.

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

## 3. HTTPS arkasına koyma

Android istemcisi düz HTTP kabul etmez. Proxy'yi bir ters proxy
(Caddy, nginx, platformun kendi TLS sonlandırıcısı) arkasına koyun.
Örnek Caddy:

```
katalog.example.com {
    reverse_proxy 127.0.0.1:3000
}
```

TLS bitince adres `https://katalog.example.com` olur. Bu adres istemciye
`TMDB_BASE_URL` olarak verilir.

## 4. Duman testi

```bash
# 1. Yapılandırma
curl -s https://katalog.example.com/api/tmdb/status
# beklenen: {"configured":true,"source":"live",...}

# 2. Canlı katalog
curl -s 'https://katalog.example.com/api/tmdb?path=/discover/movie&with_genres=28' | head -c 200
# beklenen: HTTP 200, TMDB gövdesi

# 3. İzin listesi
curl -s -o /dev/null -w '%{http_code}\n' 'https://katalog.example.com/api/tmdb?path=/account'
# beklenen: 400

# 4. İstemci anahtarı reddi
curl -s -o /dev/null -w '%{http_code}\n' 'https://katalog.example.com/api/tmdb?path=/discover/movie&api_key=x'
# beklenen: 400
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

## 6. Bu ortamda doğrulananlar

- `npm ci` + `npm run build` başarılı.
- Üretim modunda sunucu ayağa kalktı (`NODE_ENV=production`, `PORT=3099`).
- `/api/tmdb/status` yanıtı anahtar durumunu doğru bildirdi.
- Anahtarsız `/api/tmdb` isteği demo modunda 200 ve `_source: "demo"` döndü.
- Sahte anahtarla `/api/tmdb` isteği TMDB'ye ulaştı; TMDB 401 döndü. Bu,
  kimliğin istemciden değil sunucudan eklendiğini gösterir.
- İzin listesi ve istemci `api_key` reddi 400 döndü.
- `node --test tests/tmdb-proxy-retry-after.test.mjs` 3/3 geçti
  (429 ve `Retry-After` geçişi).

## 7. Doğrulanamayanlar (yayın engeli)

- Gerçek `TMDB_API_KEY` yok: canlı 200 ve gerçek gövde görülmedi.
- Barındırma adresi yok: HTTPS üzerinden uçtan uca istek yapılmadı.
- `docker build`: bu ortamda Docker kurulu değil, imaj derlenmedi.
- Cihazda APK → proxy → TMDB zinciri **NOT RUN** (emülatör yok).

Yayın kapısı: yukarıdaki dört madde tamamlanmadan P1-8 "TAMAMLANDI"
sayılmaz. Kod tarafı kapalıdır; kalan iş dağıtım ve gerçek anahtardır.
