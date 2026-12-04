# Android — JSON yedek içe aktarma çökmesi: kök neden, düzeltmeler ve doğrulama

Dal: `ANDROID_NATIVE` · Kapsam: N-04 (yedek) + N-05 (TMDB) · Tarih: 2026-12-04

## 1. İncelenen gerçek yedek dosyası

`cinetrack-local-backup-2026-10-23 (1).json` (~1.03 MB):

| Alan | Değer |
| --- | --- |
| `version` | `3` (tek profil, düz/eski biçim) |
| `schemaVersion` | `3` |
| `profileId` / `profileName` | `profile-default` / `ibrahim` |
| `items` | ~500 kayıt; `movie` + `tv`, web `SavedItem` şeması |
| `personal_rating` | Derecelendirilmemiş kayıtlarda `""` (boş string) |
| `genres` | Çoğu kayıtta boş dizi, birkaçında metin adları |
| `next_episode_to_air` | `null` |
| `season_progress` / `season_episode_counts` | `{}` |
| `profiles[]` | Dosyada yok (v3 düz biçim) → codec tek profilli sentetik profil üretir |

Codec bu dosyayı doğru çözer: `""` → `null` puan, `media_type`+`id` birincil anahtarı,
ham kayıt `payloadJson` olarak korunur (web alanları kaybolmaz).

## 2. Zincir denetimi

Sırayla incelenen ve test edilen yol:

`BackupScreen` → `AndroidBackupGateway` → `JsonBackupService` → `CinethosBackupRepository`
→ `CinethosBackupCodec` → `CinethosDao.applyBackupAtomically` → `CinethosApplication`
-> aktif profil (Room `document_metadata` + `SharedPreferences`).

Bulunan gerçek kusurlar:

1. **Aktif profil kimliği iki kaynak arasında ayrışıyordu (asıl kalıcı bozulma).**
   İçe aktarma `document_metadata.activeProfileId` değerini yedeğin aktif profiline
   yazıyor, fakat `SharedPreferences` (`cinethos-local-settings/activeProfileId`)
   güncellenmiyordu. `REPLACE_ALL` eski profili sildiği için, uygulama yeniden
   açıldığında okunan tercih **veritabanında olmayan bir profile** işaret ediyordu:
   kütüphane boş görünüyor, dışa aktarma yanlış aktif profili yazıyor ve her açılış
   bu tutarsızlığı onarmak zorunda kalıyordu. Kalıcı ve tekrarlayan davranışın nedeni budur.
2. **Çevrimdışı katalog önbelleği boş sayfa döndürüyordu.** `TmdbCatalogRepository`
   önbellekten geri dönerken `mapper.page(dto)` çağırıyor, `mediaType` ipucunu
   vermiyordu; `/discover/movie|tv` yanıtlarında `media_type` alanı olmadığı için
   **tüm önbellek satırları eleniyordu**. Ağ hatasında keşif ekranı boş kalıyordu.
3. **`INTERNET` izni manifestte yoktu.** Cihazda tüm TMDB çağrıları ve poster
   yüklemeleri başarısız olurdu (JVM testleri bunu yakalamaz).
4. **İkinci Room kurucusu migration taşımıyordu.** `CinethosLocalRepository.create()`
   `MIGRATION_1_2` eklemeden veritabanı açıyordu; v1 veritabanı olan bir cihazda
   açılışta `IllegalStateException` riski.
5. **İptal yutuluyordu.** `runCatching`, `CancellationException`'ı da yakalayıp
   `BackupFailure`'a çeviriyordu; ekrandan çıkıldığında iş yarıda kalırken kullanıcıya
   sahte bir hata gösterilebiliyordu.

## 3. Uygulanan düzeltmeler

| Dosya | Değişiklik |
| --- | --- |
| `ui/contract/AndroidBackupGateway.kt` | `BackupFileGateway` ve `SharedPreferences` enjekte edilebilir. Başarılı içe aktarmadan sonra aktif profil **hem** Room metadata'sına **hem** SharedPreferences'a yazılır. `REPLACE_ALL` yedeğin aktif profilini benimser; `MERGE` kullanıcının mevcut profilini korur. Hedef profil veritabanında yoksa yazılmaz. |
| `data/repository/CinethosLocalRepository.kt` | `PREFERENCES_NAME` sabiti (tek kaynak), `create()` artık `MIGRATION_1_2` ekliyor. |
| `CinethosApplication.kt` | Tercih dosyası adı sabitten okunur. |
| `data/repository/TmdbCatalogRepository.kt` | `fallbackPage` medya türünü korur; önbellekten dönen keşif sayfaları artık boş değil. |
| `data/backup/JsonBackupService.kt` | `CancellationException` yeniden fırlatılır (iptal yutulmaz, sahte `ROLLED_BACK` üretilmez). |
| `AndroidManifest.xml` | `<uses-permission android:name="android.permission.INTERNET" />`. |
| `android/app/build.gradle` | Test görevine `tmdb.apiKey` / `tmdb.readToken` sistem özellikleri (yalnız test JVM'i; `BuildConfig`'e gitmez). |
| `.github/workflows/android.yml` | APK artifact'ına `commit-sha.txt`; gizli anahtarın APK'ya girmediğini doğrulayan adım; ayrı ve yalnız o adımda secret alan **canlı TMDB** testi; Room şema kontrolü `2.json`. |

`fallbackToDestructiveMigration` **eklenmedi**; migration sistemi ve şema sürümü (v2) değişmedi.

## 4. Regresyon testleri

`RealWebBackupFixture` gerçek dosyanın birebir yapısını üretir (ilk 5 kayıt dosyadan
kopyalandı; kalanı aynı anahtar kümesi ve tiplerle, ~520 kayıt / >500 KB ölçeğinde).

`RealWebBackupImportTest` (11 test)

- Gerçek yedek çözümlemesi: sürüm 3, tek profil `PROFILE-DEFAULT`/`ibrahim`, 140 kayıt,
  `""` puan → `null`, ham alanlar korunur.
- Gerçek ölçekte (520 kayıt, ~>500 KB) içe aktarma.
- `MERGE`: yerel profil korunur, yedek profili eklenir, kayıtlar silinmez.
- Aynı yedeği **ikinci kez** içe aktarma: kopya satır yok, sayılar sabit.
- `REPLACE_ALL`: yalnız yedek verisi kalır, Room metadata'sı **ve** SharedPreferences
  `PROFILE-DEFAULT` olur.
- `MERGE` kullanıcının aktif profilini korur (iki taraf da tutarlı).
- Soğuk açılış: dosya tabanlı veritabanı kapatılıp yeniden açılır,
  `ensureDefaultProfile` + 140 kaydın tamamı `toMediaUi` ile eşlenir.
- Profil izolasyonu (`PROFILE-A` / `PROFILE-B` kayıtları karışmaz).
- Bozuk JSON, gelecek sürüm, `items` nesnesi, geçersiz kimlik, bilinmeyen durum,
  boş dosya: hiçbiri veriye dokunmaz, tipli `BackupFailure` döner.
- İçe aktarma sırasında SQLite trigger ile enjekte edilen hata → `ROLLED_BACK`,
  önceki satırlar, aktif profil ve metadata geri gelir.
- Onaysız içe aktarma reddedilir.

`BackupStartupTest` (2 test, Compose + Robolectric)

- İçe aktarma sonrası `CinethosApp` soğuk açılışta çizilir (`home_screen`, "İyi akşamlar, ibrahim").
- SharedPreferences silinmiş bir profile işaret ederken bile açılış çökmez; profil onarılır.

`TmdbResilienceTest` (7 test, MockWebServer)

- 429 + `Retry-After: 7` → `RateLimited(7)`, sonraki çağrı ağa çıkmaz (1 istek).
- 503 → önbellekten `Success(fromCache = true, staleReason = Server)`; kayıtlar korunur
  (eski hata: 0 kayıt), dizi keşfi de türünü korur.
- Bağlantı kopması → önbellekten çevrimdışı yanıt.
- 401 → `Unauthorized`, önbellekten servis edilmez.
- Yapılandırma yok → `NotConfigured`, hiç istek yok.
- Hata mesajlarının hiçbiri anahtar veya URL içermez.

`TmdbLiveIntegrationTest` (8 test, **canlı TMDB**)

Kimlik doğrulama, popüler film, popüler dizi, en yüksek puanlı (film+dizi), vizyon
tarihi sıralı "vizyonda" ve "yakında" pencereleri, film+dizi araması, film+dizi
detayları, sayfalama (sayfa 1 ≠ sayfa 2), geçersiz anahtar → `Unauthorized`.

## 5. Kanıt

```
cd android && ./gradlew --no-daemon assembleDebug testDebugUnitTest
BUILD SUCCESSFUL in 3m 3s
```

| Test sınıfı | Test | Atlanan | Başarısız |
| --- | --- | --- | --- |
| RealWebBackupImportTest | 11 | 0 | 0 |
| BackupStartupTest | 2 | 0 | 0 |
| TmdbResilienceTest | 7 | 0 | 0 |
| TmdbPagingMappingTest | 4 | 0 | 0 |
| TmdbLiveIntegrationTest | 8 | 8 | 0 |
| Diğer (yedek/DB/öneri/UX) | 53 | 0 | 0 |
| **Toplam** | **85** | **8** | **0** |

APK: `android/app/build/outputs/apk/debug/app-debug.apk` (16 MB), commit `b6b4ec7` + bu değişiklikler.

## 6. Canlı TMDB doğrulaması

- Anahtar yalnızca GitHub Actions secret'ı `TMDB_API_KEY` üzerinden gelir; Gradle onu
  **yalnız test JVM'ine** sistem özelliği olarak geçirir (`tmdb.apiKey`).
- APK derleme adımı secret'sız çalışır; ardından `BuildConfig.TMDB_API_KEY = ""`
  olduğu doğrulanır, böylece anahtar APK'ya gömülemez.
- Secret yoksa adım `::warning::` ile atlanır ve özet satırına `SKIPPED` yazar.
- Secret varsa testler çalışır; XML sonucu `skipped=0` değilse adım başarısız olur.

**Bu ortamda `TMDB_API_KEY` yok**; canlı testler `skipped` olarak raporlandı. Canlı
bağlantı sonucu **doğrulanmadı**; CI çalışması (Actions → Cinethos Native Android APK)
secret eklendikten sonra bu adımı gerçekleştirir.

## 7. Cihazda hâlâ doğrulanması gerekenler

1. Gerçek SAF sağlayıcısından (~1 MB) içe aktarma ve **art arda iki açılış**:
   `adb logcat -b crash -d` çıktısının boş olması.
2. Süreç ölümü iddiasının kök nedeni: JVM/Robolectric koşumu tüm içe aktarma
   yollarında istisna üretmedi. Cihazda çökme sürüyorsa `adb shell am start` +
   `adb logcat` ile tam yığın izi gerekir; bu ortamda emülatör/KVM yok.
3. Canlı TMDB: secret eklendikten sonra CI adımı; ayrıca cihazda `INTERNET` izniyle
   gerçek keşif/arama ve 429 davranışı.
4. Görsel/erişilebilirlik kontrolü: `docs/ANDROID_VISUAL_QA_CHECKLIST.md`.
