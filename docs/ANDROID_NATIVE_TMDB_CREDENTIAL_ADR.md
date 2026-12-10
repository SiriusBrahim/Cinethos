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
