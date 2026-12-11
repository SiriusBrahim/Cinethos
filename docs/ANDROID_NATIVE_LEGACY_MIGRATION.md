# Cinethos — Eski WebView Verisinin Native Sürüme Göçü (A1)

**Dal:** `ANDROID_NATIVE`
**Durum:** Kod ve birim testleri hazır. Gerçek cihazda yükseltme testi **NOT RUN**.

## 1. Ne taşınır

Eski Capacitor uygulaması kullanıcı verisini `https://localhost` origin'inde `localStorage` içinde tutar
(`src/features/profile/profile-storage.ts`):

| localStorage anahtarı | Native karşılığı |
|---|---|
| `cinetrack.profiles.v1` | `profiles` |
| `cinetrack.activeProfile.v1` | aktif profil |
| `cinetrack.profile.<id>.watchlist.v1` | `saved_items` |
| `cinetrack.profile.<id>.preferences.v1` | profil `preferencesJson` (hidden/disliked dahil) |
| `cinetrack_fav_actors_<id>` | favori oyuncular |
| `cinetrack_deleted_keys_<id>` | `tombstones` |

## 2. Akış

1. Uygulama açılışında `app_webview` dizini ve içinde `IndexedDB`, `Local Storage` veya `databases`
   var mı diye bakılır (`LegacyWebViewDataLocator`). Yoksa göç hiç başlamaz.
2. `LegacyWebStorageReader` aynı origin'de (`https://localhost/__cinethos_legacy_probe`) bir sonda
   sayfası yükler ve `localStorage` içeriğini JavaScript köprüsüyle String olarak alır.
3. `LegacyWebStorageSnapshot` bu dökümü **v3 yedek JSON**'una çevirir.
4. Ham döküm `files/legacy/legacy-web-storage.json` dosyasına yazılır (kurtarma kopyası).
5. `CinethosBackupRepository.importJson(..., MERGE)` veriyi tek Room transaction'ında yazar.
6. Sonuç `document_metadata` içine yazılır: `legacyWebMigration.v1 = done | skipped_no_legacy_data | in_progress | failed_retryable`.

Durum makinesi (11. tur):
- `NOT_STARTED` (kayıt yok) → `IN_PROGRESS` → `DONE` (başarılı import)
- `SKIPPED_NO_LEGACY_DATA` yalnız başarılı ve gerçekten boş okumadan sonra
- `FAILED_RETRYABLE` kalıcı atlama değildir; sonraki açılışta yeniden denenir
- `IN_PROGRESS` kalan kayıt yeniden denenebilir (beklenmedik kapanma)
- Eski WebView deposu silinmez; ham döküm yazılmadan import başlamaz.

Okuma sonucu (11. tur): `SUCCESS_WITH_DATA / SUCCESS_EMPTY / READ_FAILED / TIMEOUT / CANCELLED`.
WebView veri dizini tespiti (11. tur): `app_webview/Default/{Local Storage,IndexedDB,databases}` ve eski `app_webview/{IndexedDB,Local Storage,databases}` ve alternatif `app_webview_*` profilleri.

## 3. Emniyet kuralları

- Göç yalnız **native veritabanı boşken** çalışır. Kullanıcı native sürümde kayıt yaptıysa göç atlanır;
  mevcut veri ezilmez.
- Her zaman `MERGE` kullanılır. `REPLACE_ALL` kullanıcı verisini silebileceği için göçte kullanılmaz.
- Eski WebView deposu **silinmez**. Ham döküm dosyası da silinmez.
- Başarısız göç `done` olarak işaretlenmez; sonraki açılışta yeniden denenir.
- Boş veya ilgisiz depo için yedek yazılmaz (`toBackupJson` → `null`).

## 4. Desteklenmeyen durum: JSON ile aktarım

Aşağıdaki durumlarda otomatik okuma veri getirmez:

- eski sürüm `http://localhost` veya başka bir origin kullandıysa,
- kullanıcı eski uygulamayı kaldırıp yeniden kurduysa (WebView verisi silinmişse),
- cihaz üreticisi WebView deposunu temizlediyse.

Bu durumda kullanıcı eski uygulamada **Yedek indir** ile JSON dosyasını alır ve native sürümde
**Daha Fazla → Yedekleme → İçe aktar (Birleştir)** ile yükler. Mevcut `JsonBackupService` v1–v4
yedekleri destekler; profil, kayıt, tercih, favori oyuncu ve tombstone korunur.

## 5. Doğrulama

| Kontrol | Sonuç |
|---|---|
| `LegacyWebStorageSnapshotTest` (9 test) | Birim testi |
| `LegacyMigrationCoordinatorTest` (10 test) | Birim testi (Robolectric + Room in-memory) |
| Gerçek eski APK → yeni APK yükseltmesi | **NOT RUN** (cihaz/emülatör yok) |
| `https://localhost` origin okuması | **NOT RUN** (WebView cihazda çalıştırılmadı) |
| Aynı imza ile güncelleme | **NOT RUN** |

Kod yolu ve birim testleri geçse bile cihaz doğrulaması yapılmadan A1 "tam kapandı" sayılmaz.

## 6. Round 12 ek emniyet kuralları

- `hasNativeData()` yalnız `saved_items` ve `tombstones` ile sınırlı değildir. Profil varlığı, profil tercihleri (`preferencesJson`), favori oyuncular, CinemaKunye kayıtları ve yedek kapsamındaki belge üst verisi de native kullanıcı verisi sayılır. Katalog cache sayılmaz.
- Profilin kendisi kullanıcı verisidir; izleme listesi boş olması veritabanının boş olduğu anlamına gelmez.
- WebView okuma sırasında iptal/timeout yarışı güvenli yönetilir; `stopLoading()` ve `destroy()` yalnızca ana iş parçacığında ve tek seferde çalışır. Oluşturma veya yükleme hatası `ReadFailed` döner.
- Kurtarma dosyası önce geçici dosyaya yazılır, flush/sync uygulanır, byte sayısı ve içerik doğrulanır, desteklenen ortamda atomik move kullanılır. Başarısızlıkta eski kurtarma dosyası korunur ve Room import başlamaz.

## 7. Round 13 kurtarma dosyası güvenliği

- `.previous` dosyası başlangıçta koşulsuz silinmez. Süreç ölümüyle yarıda kalmışsa tek geçerli kurtarma kopyası olabilir; geçerli hedef güvenle oluşturulana kadar korunur.
- Mevcut hedefi taşıma ve yeni hedefi yerleştirme arasındaki kesinti ele alınır: hedef yoksa ve `.previous` varsa `normalizeRecoveryLeftovers()` ile geri yüklenir; `.tmp` geçici artıktır ve güvenilmez kabul edilip silinir.
- Mümkün olduğunda atomik move (`ATOMIC_MOVE` + `REPLACE_EXISTING`) kullanılır; desteklenmiyorsa eski dosyayı koruyan `renameTo` fallback uygulanır.
- Başarısızlıkta eski kurtarma dosyası kaybolmaz; Room import başlamaz.
- Yeni kurtarma dosyası byte sayısı ve içerik doğrulanmadan başarılı sayılmaz.
- `LegacyMigrationCoordinatorTest` 28+ senaryo; `LegacyWebStorageReaderTest` iptal öncesi fabrika çağrısı sıfır ve parseDump ayrımı.

## 8. Round 14 kurtarma stratejisi

- `.tmp` geçici artıktır; geçersiz/yarım kabul edilmez ve silinir.
- Geçerli eski hedef, yeni hedef başarıyla kurulup içerik doğrulanana kadar `.previous` konumunda korunur.
- Platform atomik değiştirmeyi destekliyorsa `ATOMIC_MOVE` + `REPLACE_EXISTING` kullanılır; desteklemiyorsa eski dosyayı koruyan `renameTo` fallback uygulanır.
- Geçersiz hedef `.previous` üzerine yazılmaz; geçerli `.previous` korunur.
- Hedef yoksa ve `.previous` geçerliyse `.previous` geri yüklenir.
- Hedef geçersizse ve `.previous` geçerliyse hedef `.previous` ile değiştirilir.
- Hedef geçerliyken geçersiz `.previous` temizlenir; geçerli `.previous` korunur.
- Eşzamanlı yazma işlemleri süreç geneli dosya yolu kilidi ile serileştirilir.
- `.previous` yalnızca yeni hedef başarıyla kurulduktan ve içerik doğrulandıktan sonra temizlenir.
- Başarısızlıkta eski geçerli veri kaybolmaz; Room import başlamaz.
