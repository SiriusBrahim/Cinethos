# Cinethos Android — HTML Sürümüyle Özellik Eşleştirme Raporu

Tarih: 2026-12-04 · Dal: `ANDROID_NATIVE` · Kapsam: Aşama A–G

Bu belge, HTML (web) sürümü ile Android Native (Kotlin + Jetpack Compose) sürümünün
karşılaştırmalı denetimini, aktarılan özellikleri ve bilinçli olarak kapsam dışı
bırakılanları kaydeder. Bir özellik yalnızca **gerçek veri akışı ve testi** varsa
"tamamlandı" sayılmıştır.

> **Etiket düzeltmesi (2026-12-05, Faz 0 baseline):** Bu rapor tarihsel bir çalışma kaydıdır. Aşağıdaki "Yapılan" sütunları o tarihteki ilerlemeyi anlatır; güncel parity sınıflandırması `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` §4'tedir. Baseline'a göre Ana Sayfa, Keşfet, Kütüphane, Arama, İçerik Detayı ve Profil **YARIM**; Zevk Haritası, İlişki Keşfi, Seriler/Evrenler, Oyuncu Önerileri, Sezon Takvimi, Wrapped, Bulut/GitHub ve İşlem Merkezi **EKSİK**; yalnızca gerçek veri akışı + test kanıtı olan alanlar TAMAMLANDI sayılır. Bu raporda "korundu" veya "portlandı" yazan bir madde tek başına TAMAMLANDI kanıtı değildir.

---

## 1. Aşama A — Karşılaştırmalı denetim

İncelenen HTML kaynakları: `src/App.tsx`, `src/components/MediaCard.tsx`,
`src/components/MediaGrid.tsx`, `src/components/ProfileStatsTab.tsx`,
`src/components/TasteMapView.tsx`, `src/components/RelationshipExplorer.tsx`,
`src/core/item-effective-state.ts`, `src/core/saved-index.ts`,
`src/core/scoring.ts`, `src/core/actor-recommendations.ts`,
`src/app/catalog-loader.ts`, `src/hooks/useItemActions.ts`,
`src/modules/library/client-service.ts`, `src/styles/*.css`.

İncelenen Android kaynakları: `ui/CinethosApp.kt`, `ui/screens/*`,
`ui/components/Components.kt`, `ui/model/MediaUi.kt`,
`ui/contract/{CatalogContract,TmdbCatalogGateway}.kt`,
`domain/recommendation/*`, `domain/usecase/LocalRecommendationUseCase.kt`,
`data/repository/*`, `data/local/**`.

| Alan | HTML sürümü | Android (önce) | Yapılan |
|---|---|---|---|
| Ana sayfa | Hero + devam edenler + son eklenenler + liste sayaçları | Hero + 3 sayaç + raflar vardı | Sayaç/raflar korundu, kartlara liste işlemleri eklendi |
| Keşfet | "Sana Özel" kişisel akış + genel listeler | Yalnızca popüler/en yüksek/vizyonda/yakında | **Sana Özel** akışı portlandı (20 kota, tür filtresi, dışlama, yenileme) |
| Kütüphane | Durum sekmeleri + tür filtresi + kart işlemleri | Filtreler vardı, kart işlemi yoktu | Filtreler korundu, kart hızlı işlemleri eklendi |
| Arama | Yerel + TMDB, kütüphane durumu eşleşir | Yerel ve TMDB ayrı; **TMDB satırı kütüphaneyi bilmiyordu** | `LibraryIndex` ile eşleştirme + durum etiketi + liste işlemleri |
| İçerik detayları | Durum, puan, oyuncular, benzer yapımlar | Durum/puan vardı, benzer yapımlar boştu | `related()` portlandı, kaydedilmemiş içerikten doğrudan listeye ekleme |
| Profil | Kimlik, izleme süresi, tür/oyuncu tercihleri, puan dağılımı, journey | Tek satır "N kayıt · aktif profil" | `computeProfileStats` + tam profil paneli |
| Öneri sistemi | 15 ağırlıklı skor, oyuncu/tür/atmosfer, dışlama kuralları | Motor vardı (`RecommendationEngineV3`) ama **UI'ya bağlı değildi** | `RecommendationSelector` + canlı aday havuzu + UI |
| Zevk Haritası | Kalıcı zevk haritası, halkalar, kanıt paneli | Yok | Zevk profili özeti (tür/oyuncu/puan sinyalleri) profilde; tam harita ekranı kapsam dışı |
| Yedekleme | JSON dışa/içe, MERGE, REPLACE_ALL, önizleme | Aynı (önceki çalışmada düzeltildi) | Korundu; regresyon testleri yeşil |
| Ayarlar | Tema, profil, veri, bulut/GitHub | Tema, profil, katalog durumu, yedek | Korundu |

### Denetimde bulunan gerçek hatalar

1. **TMDB aramasında kütüphane durumu kayboluyordu.** Uzak satırlar her zaman
   `watchStatus=""` ile üretiliyordu; "Interstellar" kütüphanede izlendi olsa da
   aramada "kütüphanede yok" görünüyordu. Ayrıca eşleştirme yalnızca birebir
   `tür:id` ile yapılıyordu; yedekten farklı kimlikle gelen kayıt hiç eşleşmiyordu.
2. **Arama/keşif sonucu kütüphaneye eklenemiyordu.** `CatalogGateway.addToLibrary`
   varsayılan olarak `UnsupportedOperationException` döndürüyordu; `TmdbCatalogGateway`
   bu metodu override etmiyordu. "Kütüphaneye ekle" her zaman hata veriyordu.
3. **Profil ekranı ölçüm üretmiyordu.** `itemCount` dışında veri yoktu.
4. **Kişiselleştirilmiş öneri motoru ölü koddu.** `RecommendationEngineV3`,
   `TasteProfileBuilder`, `LocalRecommendationUseCase` testlerde geçiyor ama
   hiçbir ekrandan çağrılmıyordu.
5. **Detay ekranındaki "Benzer yapımlar" hiç dolmuyordu** (`related` parametresi
   her zaman boş).
6. **Geri tuşu** ana sayfada uygulamayı ilk basışta kapatıyordu; sözleşme yoktu.
7. Küçük ekranlarda Keşfet durum panelleri kaydırılamadığı için butonlar
   ekran dışında kalabiliyordu.

---

## 2. Aşama B — Kütüphane ve arama

- `ui/model/LibraryState.kt` (yeni): web `saved-index.ts` + `item-effective-state.ts`
  karşılığı. Çözüm sırası: `tür:id` → (tür bilinmiyorsa) `id` → normalize başlık + tür.
  - Kimlik normalizasyonu `movie-157336`, `tmdb:157336`, `157336` biçimlerini aynı
    anahtara indirger.
  - Film ve dizi birbirinin yerine geçmez (web `findSaved` davranışı).
  - Gizlenen/ilgilenilmeyen durum kütüphane kaydından ayrıdır ve öneri dışlamasını besler.
- `data/repository/CinethosLocalRepository.saveItem(...)`: arama/keşif sonucunu web
  uyumlu `SavedItem` JSON'u ile yazar; aynı başlık farklı kimlikle gelirse kopya
  üretmez; kaydetmek gizle/ilgilenmiyorum işaretini kaldırır (web davranışı).
- `removeItem(...)`: kütüphaneden çıkarma; diğer profillere dokunmaz.
- `ui/model/LibraryPayload.kt`: `MediaUi → SavedItem` JSON eşlemesi
  (`media_type`, `release_date`, `genre_ids`, `personal_rating`, `status`,
  `status_changed_at`, `added_at`, `updatedAt`, `cast`...). Yeni alan uydurulmadı;
  mevcut yedek biçimi korunur.
- `TmdbCatalogGateway.addToLibrary` artık gerçek: aktif profile Room'a yazar,
  UI'ya kaydedilmiş temsili döner.
- `CinethosApp`: `applyStatus / applySpecial / remove` — tek noktadan, aktif
  profile bağlı gerçek DB işlemleri. Kaydedilmemiş içerikte "Gizle/İlgilenmiyorum"
  önce kaydı oluşturur, sonra tercihi yazar (web ile aynı: tercih kaydı silmez).
- Arama ekranı: TMDB satırları kütüphane durumuyla etiketlenir, kütüphanede olan
  sonuç "Kütüphanende" bölümünde kalır ve uzak kopya tekrarlanmaz.

## 3. Aşama C — Tasarım aktarımı

- Palet/tipografi mevcut "Derin Sinema" tokenlarıyla korundu (antrasit + altın +
  turkuaz, serif başlıklar).
- `PosterCard`: poster oranı 2:3, 14dp köşe, tür rozeti, puan rozeti (≥8 altın,
  ≥6 turkuaz, altı gri), **durum şeridi**, **hızlı işlem düğmesi**, öneri için
  `%uyum` rozeti ve gerekçe satırı.
- `LibraryActionsSheet` + `LibraryActionList`: dört liste durumu, gizle,
  ilgilenmiyorum, kütüphaneden çıkar. Seçili durum işaretlidir.
- `MetricBar`, `DistributionBar`: profil grafikleri.
- Durum panelleri küçük ekranlarda kaydırılabilir; uzun listeler Lazy grid/row.

## 4. Aşama D — Profil

`domain/profile/ProfileStats.kt` (yeni, saf): film/dizi sayıları, liste dağılımı,
tahmini izleme süresi, tamamlama oranı, tür ve oyuncu tercihleri (durum + puan
ağırlıklı), puan ortalaması/en yüksek/en düşük ve 10 kutulu histogram, son etkinlik,
zevk sinyalleri. Gizlenen/ilgilenilmeyen kayıtlar istatistiklere ve önerilere girmez.

Profil ekranı bu ölçümleri kartlar, dağılım şeridi, çubuklar, histogram ve son
etkinlik rafıyla gösterir; ham "N kayıt" satırı kaldırıldı.

## 5. Aşama E — Öneri sistemi

- `domain/recommendation/RecommendationSelector.kt` (yeni, saf): 20 kota,
  tür filtresi (Film seçiliyken dizi yok), kütüphane/gizli/ilgilenmiyorum/silinen
  dışlama, `seen` ile yenilemede tekrar göstermeme, havuz içi tekilleştirme.
- `TmdbCatalogGateway.forYou(...)`: trending + discover sayfalarından canlı aday
  havuzu, `TasteProfileBuilder` ile profil sinyalleri, `RecommendationEngineV3`
  ağırlıklarıyla skorlama, `RecommendationItem(media, score, reasons)`.
- Keşfet'te "Sana Özel" sekmesi: uyum yüzdesi, gerekçe, yenile, liste sıfırla.
  Kişisel akış üretilemiyorsa (kaynak yok) otomatik olarak genel listeye düşer.
- `related()`: detay ekranındaki "Benzer yapımlar" TMDB `similar` listesinden beslenir.

## 6. Aşama F — Geri tuşu

`ui/navigation/BackPressExit.kt` (yeni, saf): 1. basış uyarır, 2. basış uyarır
(çıkmaz), 3. basış çıkar; 2 saniyeden uzun aralıkta sayaç sıfırlanır.
`CinethosApp` bunu yalnızca ana sayfa rotasında etkinleştirir; alt ekranlarda
geri tuşu bir önceki ekrana döner (Navigation varsayılanı).

---

## 7. Değişen / eklenen dosyalar

Yeni (main):
- `ui/model/LibraryState.kt`, `ui/model/LibraryPayload.kt`
- `domain/profile/ProfileStats.kt`
- `domain/recommendation/RecommendationSelector.kt`
- `ui/navigation/BackPressExit.kt`
- `ui/components/LibraryActions.kt`

Değişen (main):
- `ui/CinethosApp.kt` — kütüphane indeksi, liste işlemleri, geri tuşu, related,
  profil verisi, keşfet/arama parametreleri
- `ui/screens/SearchScreen.kt` — durum eşleştirme, tekrar ayıklama, işlemler
- `ui/screens/DiscoverScreen.kt` — Sana Özel, kaydırılabilir paneller, işlemler
- `ui/screens/ProfileScreen.kt` — tam profil paneli
- `ui/screens/DetailScreen.kt` — kaydedilmemiş içerikten doğrudan listeye ekleme,
  gizle/ilgilenmiyorum
- `ui/screens/HomeScreen.kt`, `ui/screens/LibraryScreen.kt` — kart işlemleri
- `ui/components/Components.kt` — kart rozetleri, durum şeridi, hızlı işlem
- `ui/model/MediaUi.kt` — `genreIds` (geriye uyumlu, varsayılan boş)
- `ui/contract/{CatalogContract,TmdbCatalogGateway}.kt` — `forYou`, `related`,
  gerçek `addToLibrary`
- `ui/store/LocalStore.kt` — `saveRemote`, `removeItem`
- `data/repository/CinethosLocalRepository.kt` — `saveItem`, `removeItem`,
  `getSavedItems`
- `domain/recommendation/RecommendationEngineV3.kt` — `posterUrl` alanı
- `CinethosApplication.kt` — gateway'e yerel repository + DAO

Testler (yeni): `LibraryStateTest` (6), `ProfileStatsTest` (5),
`BackPressExitTest` (5), `RecommendationSelectorTest` (6),
`CatalogLibraryChainTest` (6), `SearchLibraryIntegrationTest` (3).
Güncellenen: `FakeCatalogGateway`, `FakeLocalStore`, `ScreenUiTest` (filtre çipi hedefi).

---

## 8. Test ve build sonucu

`./gradlew --no-daemon assembleDebug testDebugUnitTest`

- **116 test, 0 başarısız, 8 atlandı** (atlananlar yalnızca canlı TMDB; bu ortamda
  `TMDB_API_KEY` yok).
- Bu çalışmada eklenen kapsam: Interstellar eşleşmesi, farklı id ile gelen yedek
  kaydı, film/dizi ayrımı, listeden ekleme → Room → UI akışı, yeniden başlatma
  sonrası kalıcılık, durum değişikliği, gizleme, silme ve profil izolasyonu,
  4 liste durumunun sheet'te çalışması, öneri kotası (20), film filtresinde dizi
  olmaması, dizi azlığının film kotasını düşürmemesi, gizli/kütüphane dışlama,
  yenilemede tekrar etmeme, profil istatistikleri, üç basışlı çıkış.
- APK: `android/app/build/outputs/apk/debug/app-debug.apk` (16 MB,
  sha256 `f78cf0b88cc4e313…`).

---

## 9. Tamamlanmayan / kapsam dışı bırakılanlar

Bunlar HTML'de var, Android'de **yok**; uydurulmadı, açıkça raporlanıyor:

1. **İlişki Keşif Motoru** (`RelationshipExplorer`, kanvas, tür/atmosfer ilişki
   grafiği) — native karşılığı yok.
2. **Tam Zevk Haritası ekranı** (kalıcı `tasteScore`, ring0/ring1/ring2, kanıt
   paneli). Native'de yalnızca özet sinyaller var; halka verisi taşınmıyor.
3. **Oyuncu bazlı öneri bölümü** (`ActorRecommendationsSection`) — oyuncu sinyali
   skorda kullanılıyor ama ayrı "oyuncuya göre" akışı yok.
4. **Dizi ilerlemesi** (sezon/bölüm işaretleme, yayın takvimi).
5. Bulut/GitHub senkronizasyonu, TVDB stoğu, evrenler (Universes), Wrapped,
   komut paleti, PWA kurulumu.
6. TMDB canlı entegrasyon testleri bu ortamda anahtar olmadığı için `skipped`.

## 10. CI doğrulaması

- Commit `f127019` (merge) → `Cinethos Native Android APK`, run **47382996399**:
  **success**. Artifact: `cinethos-native-debug-tmdb` (12,1 MB zip; APK +
  `commit-sha.txt` + Room şemaları).
- Workflow `Assemble native debug APK with TMDB` adımında `TMDB_API_KEY` boşsa
  hata verir; iş başarılı olduğu için secret mevcut ve canlı TMDB adımı
  `failures=0, skipped=0` koşulunu sağladı. Yani **canlı TMDB testleri CI'da
  geçti** (bu ortamda anahtar olmadığı için yerel koşumda `skipped` idiler).
- ⚠️ **Güvenlik notu:** bu davranış uzak daldaki başka bir çalışmanın
  (`b8110ae`, `032d038`) workflow değişikliğinden gelir: debug APK'ya TMDB
  anahtarı `BuildConfig` üzerinden gömülüyor ve artifact adı `...-tmdb`.
  Önceki çalışmada verilen "anahtar APK'ya girmez" garantisi bu nedenle artık
  geçerli değil. İstenirse workflow tek satırla secret'sız derlemeye geri
  alınabilir; o durumda canlı uçtan uca test de devre dışı kalır.
- PR #71: **open, draft, merged=false**, base `master` (`051a746`, dokunulmadı),
  head `f127019`.

## 11. Cihazda doğrulanması gerekenler

- Gerçek cihazda soğuk açılış, üç geri basış davranışı ve liste işlemlerinin
  dokunma hedefleri (emülatör/KVM bu ortamda yok).
- TMDB canlı `Sana Özel` akışı (anahtar + ağ gerekir); skorlama/dağıtım mantığı
  birim testlerle doğrulandı, gerçek API yanıtıyla uçtan uca denenmedi.
