## 9. Round 16 — gerçek WebView ve yükseltme testleri

### 9.1 Uygulama kimliği ve origin ön incelemesi (kod kanıtı)

| Kontrol | Sonuç |
|---|---|
| Eski uygulama kimliği | `capacitor.config.ts` → `appId: 'app.cinethos.mobile'` |
| Native uygulama kimliği | `android/app/build.gradle` → `applicationId "app.cinethos.mobile"` |
| Eski WebView origin | `server.androidScheme: 'https'` → `https://localhost` |
| Okuma origin'i | `LegacyWebStorageReader.PROBE_URL = "https://localhost/__cinethos_legacy_probe"` |
| Aynı veri alanı | Aynı `applicationId` + aynı imza → aynı `app_webview` dizini |

Kimlik ve origin uyumludur. **Ancak** eski Capacitor APK'sı ne depoda ne de
GitHub sürümlerinde vardır (`v1.1.0` etiketi Android kaynağı içermez). Bu yüzden
gerçek eski APK ile yükseltme testi hâlâ **NOT RUN**'dır.

### 9.2 Gerçek WebView instrumentation testleri

`android/app/src/androidTest/java/app/cinethos/mobile/data/migration/`:

- `LegacyWebViewOriginInstrumentedTest` — gerçek WebView ile `https://localhost`
  origin'ine yazar, WebView'i yok edip yeniden açar, verinin kalıcı olduğunu
  doğrular; `LegacyWebStorageReader` aynı origin'i okur; boş depo
  `SuccessEmpty` döner; geçersiz köprü JSON'u `ReadFailed` olur; `destroy()`
  tam bir kez çağrılır.
- `LegacyWebViewMigrationEndToEndInstrumentedTest` — gerçek WebView okuması →
  `LegacyWebStorageSnapshot` → `LegacyMigrationCoordinator` → Room. Çoklu
  profil, izleme listesi, tercihler, favori oyuncu ve tombstone doğrulanır;
  ikinci çalıştırma `SKIPPED_DONE` döner; bozuk JSON içe aktarılmaz; mevcut
  native veri korunur.

Robolectric testleri kaldırılmadı ve zayıflatılmadı.

### 9.3 Kontrollü eski sürüm fixture'ı (gerçek yükseltme testi DEĞİL)

`android/legacy-fixture` modülü, aynı `applicationId` (`app.cinethos.mobile`),
aynı imza ve aynı `https://localhost` origin'ini kullanan minimal bir WebView
kabuğudur. CI akışı:

1. fixture APK'yı kurar ve gerçek WebView ile localStorage verisini yazar,
2. uygulamayı durdurur,
3. native APK'yı aynı paket adı ve imzayla üstüne kurar (paket güncellemesi),
4. native uygulamayı başlatır ve `LegacyUpgradeImportInstrumentedTest` ile
   Room verisini doğrular,
5. uygulamayı durdurup yeniden başlatır ve
   `LegacyUpgradeRestartInstrumentedTest` ile verinin kalıcı olduğunu ve
   yeniden içe aktarma olmadığını doğrular.

Bu akış gerçek paket yöneticisi güncellemesini ve gerçek WebView deposunu
kullanır. Yine de fixture, eski Capacitor uygulamasının kendisi değildir; bu
yüzden sonuç raporunda "gerçek uygulama yükseltmesi" olarak adlandırılmaz.

### 9.4 CI

`.github/workflows/android-emulator.yml` iki ayrı iş çalıştırır:

- `webview-instrumentation`: emülatörde yalnız gerçek WebView testleri,
- `legacy-upgrade-fixture`: fixture → seed → native güncelleme → iki açılış.

Birim/Robolectric testleri `android.yml` içinde ayrı raporlanmaya devam eder.
Testler ağa bağlı değildir; sonda sayfası `shouldInterceptRequest` ile yerel
olarak sağlanır.

### 9.5 Emülatör testinin bulduğu açılış yarışı

İlk gerçek yükseltme koşusunda Room'da üç profil oluştu:
`PROFILE-ALPHA`, `PROFILE-BETA` ve boş bir `PROFILE-...` varsayılan profili.
Neden: `Application.onCreate` göçü arka planda başlatırken Compose, profil
listesi boş görünce varsayılan "Profilim" profilini oluşturuyordu. Bu profil
göçün `hasNativeData()` kontrolünden önce oluşursa göç kalıcı olarak atlanır
ve eski veri hiç içe aktarılmaz.

Düzeltme: `LegacyMigrationGate` eklendi. Göç başlarken kapı kapanır;
`CinethosLocalRepository.ensureDefaultProfile()` kapıyı bekler. Göç bitince
(başarı, atlama veya hata) kapı açılır ve varsayılan profil yalnız veritabanı
hâlâ boşsa oluşturulur. Emülatör testi artık tam iki profil bekler.

### 9.6 Round 16 CI sonuçları (commit `d3360ac`)

| İş | Sonuç |
|---|---|
| Cinethos Android Emulator Tests — Real WebView instrumentation | **success** (run 48901452826) |
| Cinethos Android Emulator Tests — Legacy upgrade (fixture) | **success** (aynı run) |
| Cinethos Native Android APK (assemble, lint, Robolectric) | **success** (run 48901452843) |
| Cinethos CI (web lint/test/e2e) | **success** (run 48901452968) |

Gerçek eski Capacitor APK'sı ile yükseltme ve fiziksel cihaz kontrolleri
**NOT RUN**'dır. Kullanıcı fiziksel cihazda şunları doğrulamalıdır:

1. Eski Capacitor sürümünü kurup birkaç profil, liste, tercih ve favori
   oyuncu oluşturun.
2. Aynı imzayla imzalanmış native APK'yı üstüne kurun (veri silinmeden).
3. Uygulamayı açın; profil/liste/tercih/favori verilerinin göründüğünü
   doğrulayın.
4. Uygulamayı kapatıp yeniden açın; verinin kalıcı olduğunu ve çoğalmadığını
   doğrulayın.
5. TalkBack ile göç sonrası ekranları kontrol edin.
