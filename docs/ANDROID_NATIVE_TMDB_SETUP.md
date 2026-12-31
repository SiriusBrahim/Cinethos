# Android — TMDB Yapılandırması (N-05 / P1)

Uzak katalog (arama, keşif, detay, sezon/bölüm) TMDB v3 API'sini **sunucu tarafı
proxy** üzerinden kullanır. İstemci TMDB API anahtarı veya token taşımaz;
`api_key`, `Authorization` veya başka bir kimlik alanı göndermez. Kimlik yalnız
proxy sunucusundaki `TMDB_API_KEY` ortam değişkeninde tutulur.

Ayrıntılar: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md` ve
`docs/ANDROID_NATIVE_PROXY_DEPLOY.md`.

## 1. Build yapılandırması

Tek giriş noktası `TMDB_PROXY_BASE_URL` değeridir (Gradle özelliği, yerel
`gradle.properties` veya CI ortam değişkeni, HTTPS zorunlu):

```bash
cd android
./gradlew :app:assembleDebug -PTMDB_PROXY_BASE_URL=https://<proxy-kökü>
```

Bu değer `BuildConfig` alanlarına yalnız sır olmayan biçimde yansır:
`TMDB_BASE_URL`, `TMDB_IMAGE_BASE_URL`, `TMDB_PROXY_MODE`. Kaynak koda,
`BuildConfig`'e veya APK'ya API anahtarı/secret yazılmaz.

Değer boş veya geçersizse uygulama çökmez; Keşfet, Arama ve Detay ekranları
dürüst "TMDB yapılandırılmadı" durumunu gösterir. Yerel kütüphane, yedekleme ve
tek profil kullanımı çalışmaya devam eder.

## 2. Proxy sözleşmesi

- `GET /api/tmdb?path=<tmdb yolu>&<sorgu parametreleri>`
- `GET /api/tmdb-status` → yalnız mod bilgisi (`configured`, `source`)
- Yanıt başlığı `X-CineTrack-Source`: yalnız `live` canlı sayılır. `demo`,
  `stale-cache` ve `error` canlı katalog değildir.
- İzin verilen sorgu parametreleri proxy allowlist'indedir: `language`, `page`,
  `query`, `include_adult`, `with_genres`, `sort_by`, `vote_average.gte`,
  `vote_count.gte/lte`, `primary_release_date.gte/lte`,
  `first_air_date.gte/lte`, `with_people`, `with_cast`,
  `with_watch_providers`, `watch_region`, `append_to_response` (`credits`,
  `videos`, `keywords`, `similar`, `recommendations`).
- Zorunlu HTTPS: düz HTTP yalnız loopback testleri için açık bayrakla kabul edilir.

## 3. P1 katalog kapsamı

- Film ve dizi keşfi: popüler, trend, en yüksek puan, vizyon/yakında,
  yayında/bugün yayında, gizli cevherler; tür, yıl ve en düşük puan süzgeçleri.
- Arama: film + dizi birleşik arama, tür süzgeci, 350 ms debounce, sayfalama
  ("Daha fazla sonuç yükle"), boş/hata/çevrimdışı durumları.
- Detay: orijinal ad, tür, süre/sezon/bölüm sayısı, ülke, dil, yapım şirketleri,
  yönetmen, yaratıcı ekip, oyuncular, ekip, benzer ve önerilen yapımlar.
- Dizi sezonları: sezon listesi ve seçilen sezonun bölüm listesi
  (`/tv/{id}/season/{n}`).
- Çevrimdışı: başarılı katalog yanıtları 7 gün TTL ile Room `catalog_cache`
  tablosunda tutulur; ağ/5xx/zaman aşımı durumunda önbellekten gösterilir ve
  "önbellekten" / "çevrimdışı" işareti ile yenileme sunulur. Kullanıcı verileri
  (`saved_items`, profiller, puan, not, gizleme) bu tablodan ayrıdır.
- Görseller: Coil bellek önbelleği (yığının 1/4'ü, 8–64 MB) ve disk önbelleği
  (64 MB) ile sınırlıdır; aynı görsel tekrar indirilmez, hata uygulamayı düşürmez.

TMDB'nin sağlamadığı alanlar (ör. IMDb puanı) doldurulmaz. IMDb verisi lisanslı
veya izinli ayrı bir erişim gerektirir.

## 4. Room şeması

P1 için şema değişikliği yoktur; veritabanı sürümü 2 kalır. Katalog önbelleği
`catalog_cache` tablosunu kullanır, kullanıcı verisi tablolarına dokunulmaz.

## 5. Testler

```bash
cd android
./gradlew :app:testDebugUnitTest --no-daemon -PtmdbLiveExclude=true
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

Çevrimdışı testler MockWebServer + Robolectric ile proxy sözleşmesini, hata ve
zaman aşımı sınıflandırmasını, sayfalamayı, sezon/bölüm akışını, önbellek
geri dönüşünü ve kullanıcı verisinin korunmasını doğrular. Bu testler canlı TMDB
kanıtı değildir.

## 6. Canlı TMDB doğrulaması

Canlı doğrulama yalnız HTTPS proxy adresi ve sunucuda geçerli `TMDB_API_KEY`
varsa yapılır:

```bash
node scripts/check-tmdb-proxy.mjs https://<adres>
cd android
TMDB_PROXY_BASE_URL=https://<adres> ./gradlew :app:testDebugUnitTest \
  -PtmdbLiveOnly=true -PtmdbLiveRequire=true --no-daemon
```

Adres yoksa bu adımlar atlanır veya açıkça başarısız olur; atlanan test başarı
sayılmaz. Vercel Deployment Protection/SSO açıkken `/api/*` 302 döndürür ve canlı
doğrulama yapılamaz.
