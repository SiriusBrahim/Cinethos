# Android UX ⇄ Veri Katmanı Durum Sözleşmesi

Bu doküman, `ANDROID_NATIVE` dalındaki Compose UX katmanı ile N-04/N-05 veri
katmanı (Agent A) arasındaki sözleşmeyi tanımlar. Amaç, UI'ın Room veya TMDB
detaylarını bilmeden çalışması; veri katmanının da hangi durumları üretmesi
gerektiğini tek yerden görmesidir.

Kod tarafındaki tek kaynak:
`android/app/src/main/java/app/cinethos/mobile/ui/contract/CatalogContract.kt`

## 1. Sınırlar

| Katman | Sahibi | Sorumluluk |
| --- | --- | --- |
| `ui/`, `ui/screens/`, `ui/components/` | Bu UX çalışması | Yerleşim, navigasyon, durum gösterimi, erişilebilirlik, tema |
| `ui/store/LocalStore` | Bu UX çalışması (adapter) | Profil, kayıt ve özel durum okuma/yazma |
| `ui/contract/CatalogGateway` | Agent A (N-04/N-05) | TMDB keşif/arama, uzaktan kaydı kütüphaneye ekleme |
| `ui/contract/BackupGateway` | Agent A (N-04) | Yedek doğrulama, encode/decode, işlemsel geri yükleme |
| `data/local/*` (Room) | Agent A | Şema, DAO, migration |
| `data/remote/*` (TMDB) | Agent A | HTTP, DTO → entity eşlemesi |

Kurallar:

- UI **hiçbir zaman** doğrudan Room DAO'su veya HTTP çağırmaz.
- UI **hiçbir zaman** sahte/örnek katalog verisi üretmez.
- Beklenen ağ/hata durumları **exception olarak değil**, `CatalogLoadState` /
  `SearchLoadState` olarak döner.
- `suspend` fonksiyonlar iptal edilebilir olmalı (`ensureActive`/`coroutineScope`
  uyumu), iptal `CancellationException` olarak yayılmalı.
- UI metinleri Türkçe ve kullanıcıya "ne oldu / ne yapabilirim" bilgisini veren
  tonda yazılır.

## 2. Katalog keşif sözleşmesi

```kotlin
interface CatalogGateway {
    val isConfigured: Boolean
    suspend fun discover(type: CatalogMediaType, filter: CatalogFilter): CatalogLoadState
    suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState
    suspend fun addToLibrary(
        item: MediaUi,
        profileId: String,
        status: String
    ): Result<MediaUi>
}
```

`CatalogMediaType`: `MOVIE("movie", "Film")`, `TV("tv", "Dizi")`.

`DefaultCatalogFilters` (UI'da "Popüler / En yüksek puan / Vizyonda / Yakında"
chip'leri olarak gösterilir):

| id | Etiket |
| --- | --- |
| `popular` | Popüler |
| `top_rated` | En yüksek puan |
| `now_playing` | Vizyonda |
| `upcoming` | Yakında |

`CatalogLoadState` durumları ve UI karşılıkları:

| Durum | Ne zaman | UI gösterimi | Test tag |
| --- | --- | --- | --- |
| `Idle` | Henüz istek yok | Yükleniyor iskeleti, hemen `Loading`'e geçer | `discover_loading` |
| `Loading` | İstek sürüyor | İskelet poster ızgarası + ilerleme | `discover_loading` |
| `NotConfigured` | TMDB anahtarı/ayarı yok | Bilinçli boş durum: başlık + Kütüphane ve Yedekleme yolları | `discover_not_configured` |
| `Offline` | Ağ yok / erişilemiyor | "Şu an çevrimdışısın" + Tekrar dene + yerel kütüphane kısayolu | `discover_offline` |
| `Empty` | Filtre sonuç vermedi | Varsayılan: "Bu filtreyle eşleşen yapım bulunamadı." | `discover_empty` |
| `Error(message)` | Sunucu/parse hatası | Mesaj + Tekrar dene | `discover_error` |
| `Content(items)` | En az bir sonuç | Poster ızgarası + "N yapım" özeti | `discover_catalog` |

`NotConfigured` **hata değildir**: kullanıcıya TMDB'nin bağlı olmadığını dürüstçe
söyleyen kasıtlı bir durumdur. Üretimde varsayılan gateway:
`UnconfiguredCatalogGateway` (her zaman `NotConfigured` döner).

`Content.items` sırası UI tarafından korunur; UI yalnızca puan/yıl gibi alanlara
göre kendi sıralamasını yapmaz.

## 3. Arama sözleşmesi

`SearchLoadState`: `Idle`, `NotConfigured`, `Loading`, `Offline`,
`Content(items)`, `Error(message)`.

UI aramayı ikiye ayırır ve ikisini karıştırmaz:

1. **Yerel sonuçlar** — `LocalStore.observeItems(profileId)` üzerinden, başlık
   eşleşmesi; ağdan bağımsız, her zaman gösterilir.
2. **Uzak sonuçlar** — `CatalogGateway.search(query, type)`. Boş sorgu için UI
   istek atmaz (`Idle`).

`NotConfigured` durumunda yerel sonuçlar korunur, uzak bölümde
`search_remote_not_configured` tag'li dürüst bilgi kartı çıkar. Arama
debounce'u UI sorumluluğundadır; gateway her çağrıyı bağımsız istek sayar.

## 4. Uzaktan kütüphaneye ekleme

- `addToLibrary(item, profileId, status)` başarılıysa **kalıcı** `MediaUi`
  döner (yerel `id`/anahtar dahil).
- Varsayılan implementasyon `Result.failure(UnsupportedOperationException(...))`
  döner; UI bu durumda kaydı "önizleme" olarak tutar, kütüphanede varmış gibi
  göstermez ve snackbar ile başarısızlığı bildirir.
- `WatchStatus.WATCHLIST` varsayılan başlangıç durumudur.
- Başarıdan sonra UI, `LocalStore.observeItems` akışının yeni kaydı yaymasını
  bekler; gateway ayrıca UI'ı bilgilendirmek zorunda değildir.

## 5. Yedekleme sözleşmesi

```kotlin
interface BackupGateway {
    val isAvailable: Boolean
    suspend fun inspect(uri: String): BackupPreview
    suspend fun export(uri: String): BackupOutcome
    suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome
}
```

- UI dosya seçici, önizleme, onay ve ilerleme sunumundan sorumludur.
- URI doğrulama, codec (encode/decode) ve işlemsel geri yükleme Agent A'nın.
- `BackupPreview`: `schemaVersion`, `profileCount`, `itemCount`,
  `favoriteActorCount`, `tombstoneCount`, `activeProfileName`, `exportedAt`.
  UI bu sayıları **olduğu gibi** gösterir; tahmin/hesap yapmaz.
- `BackupRestoreMode`: `MERGE("Birleştir")`, `REPLACE_ALL("Tümünü değiştir")`.
  `REPLACE_ALL` geri alınamaz olduğu için UI onay ister.
- `isAvailable = false` iken (bugünkü durum: `UnavailableBackupGateway`) her iki
  buton da devre dışıdır ve ekranda "Yedekleme altyapısı etkin değil" bilgisi
  görünür. Sahte başarı gösterilmez.
- Backend codec/repository bu çalışmada **değiştirilmedi**; UI yalnızca adapter
  üzerinden konuşur.

## 6. Yerel durum sözleşmesi (`LocalStore`)

| Metot | Amaç |
| --- | --- |
| `observeProfiles()` | Profil listesi (Flow) |
| `activeProfileId()` | Aktif profil kimliği |
| `ensureDefaultProfile()` | İlk açılışta varsayılan profil |
| `createProfile(name)` | Yeni profil (isim doğrulaması UI'da) |
| `selectProfile(id)` | Aktif profili değiştir |
| `observeItems(profileId)` | Profilin kayıtları (Flow) |
| `getSpecialStatuses(profileId)` | Gizle/ilgilenmiyorum haritası |
| `setWatchStatus / setRating / setSpecialStatus` | Kayıt güncellemeleri |

`MediaUi.key = "<mediaType>:<mediaId>"` — UI'daki tüm haritalama ve detay
yönlendirmesi bu anahtarı kullanır.

## 7. Navigasyon parametreleri

`Routes.detail(mediaType, mediaId)` her segmenti yüzde-kodlar (boşluk `%20`
olur, `+` **değil**). Detay ekranı parametreleri `URLDecoder.decode(..., "UTF-8")`
ile çözer. Agent A'nın ürettiği `mediaId` değerleri bu kurala uymalıdır.

## 8. Hazır olma kontrolü

Agent A entegrasyonu tamamlandığında:

1. `CinethosApp` çağrısına gerçek `CatalogGateway` ve `BackupGateway` örnekleri
   geçirilir (`MainActivity`/`CinethosApplication`).
2. `UnconfiguredCatalogGateway`, `isConfigured = false` olduğu için Keşfet'te
   dürüst boş durumu üretmeye devam eder; sahte veri yoktur.
3. `:app:testDebugUnitTest` içindeki `ContractTest`, `ScreenUiTest` ve
   `FakeCatalogGateway` sözleşmeyi doğrular; gateway davranışı değişirse bu
   testler güncellenir.
