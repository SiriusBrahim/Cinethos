# Android — TMDB Yapılandırması (N-05)

Uzak katalog (arama, keşif, detay) TMDB v3 API'sini kullanır. Anahtar **depoya yazılmaz**;
derleme zamanında Gradle property veya ortam değişkeninden okunur ve `BuildConfig` alanına girer.

## 1. Gerekli değerler

| Değişken | Zorunlu | Açıklama |
|---|---|---|
| `TMDB_API_KEY` | Biri yeterli | TMDB v3 API key (32 karakter). Yalnızca yerel/CI ortamında tutulur. |
| `TMDB_READ_TOKEN` | Biri yeterli | TMDB v4 Read Access Token (JWT). Verilirse `Authorization: Bearer` ile kullanılır ve tercih edilir. |

İkisi de boşsa uygulama **açıkça "TMDB yapılandırılmadı"** durumunu gösterir; çökmez, yerel
özellikler (yedekleme, profiller) çalışmaya devam eder.

## 2. Anahtarı nereye koymalı

`android/local.properties` (git tarafından yok sayılır):

```properties
sdk.dir=/yol/android-sdk
TMDB_API_KEY=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
# veya
TMDB_READ_TOKEN=eyJhbGciOi...
```

Alternatif olarak `~/.gradle/gradle.properties` ya da CI ortam değişkeni:

```bash
export TMDB_API_KEY=...
./gradlew assembleDebug
```

`android/local.properties` ve `gradle.properties` içine anahtar yazıp commit etmeyin; `BuildConfig`
alanları derlemeye gömülür, ancak kaynak depoda anahtar bulunmamalıdır.

## 3. Gizlilik notu

Bir Android APK'sına gömülen TMDB v3 anahtarı istemci tarafında okunabilir; TMDB v3 anahtarları
tasarım gereği istemci anahtarıdır ve gizli sunucu sırrı sayılmaz. Yine de:

- Gerçekten gizli bir kimlik gerekiyorsa uygulamayı kendi proxy servisinize bağlayın ve TMDB
  çağrılarını sunucuda yapın; bu deposun kapsamı dışındadır.
- `TMDB_READ_TOKEN` tercih edilir; iptal edilebilir ve v4 yetkilendirmesi kullanır.
- Anahtar loglanmaz; hata mesajları URL veya anahtar içermez.

## 4. Doğrulama

1. Anahtarı `android/local.properties` içine ekleyin.
2. `cd android && ./gradlew assembleDebug`
3. Uygulamada **Keşfet** sekmesi: Trend/Film/Dizi listeleri ve arama çalışır.
4. Anahtarı silip yeniden derleyin: Keşfet ekranı "TMDB yapılandırılmadı" gösterir, uygulama açılır.

Bu adımlar gerçek anahtarla **bu ortamda çalıştırılmadı** (anahtar yok). Canlı TMDB doğrulaması
"yapılmadı" olarak raporlanır; birim testleri MockWebServer ile çalışır.
