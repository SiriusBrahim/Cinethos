# Cinethos Parity Fixture Kataloğu (Faz 0)

**Belge türü:** Üretilmiş referans fixture kataloğu  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Üretici:** `scripts/generate-parity-fixtures.ts`  
**Çıktı dizini:** `android/app/src/test/resources/parity/`  
**Üretim tarihi:** 2026-12-05

> **Temel kural:** Bu dosyalardaki `expected` değerleri elle yazılmadı. Her fixture, `input` alanındaki anonim veriyi gerçek HTML fonksiyonlarına vererek üretildi. Beklenen değerleri değiştirmek için fixture'ı yeniden üretmek gerekir; elle düzenleme yasaktır.

## 1. Nasıl üretilir

```bash
npm ci                                     # bağımlılıklar (lockfile korunur)
node_modules/.bin/tsx scripts/generate-parity-fixtures.ts
```

- Üretici her fixture için `status` kaydı yazar. Bir fixture üretilemezse dosya **yazılmaz** ve `p000-fixture-manifest.json` içinde `status: "error"` + hata mesajı yer alır.
- Bu oturumdaki sonuç: **14/14 fixture üretildi, hata yok.** (Oturum 3'te P-013 ve P-014 eklendi; P-011 tam metrik sözlüğüne genişletildi.)
- Determinizm: üretici arka arkaya iki kez çalıştırıldı, 15 JSON dosyasının md5 değerleri birebir aynı çıktı (fark 0).
- Zaman damgaları sabittir (`2026-01-01`, `2026-02-01`, `2026-03-01`, tombstone `2026-11-20`); `Date.now()` yalnızca tombstone'un 30 günlük saklama penceresi içinde kalması için kullanılmaz — sabit tarih seçilmiştir.
- Kişisel veri yoktur; tüm başlıklar `Fixture …` biçimindedir.

## 2. Fixture listesi

| ID | Dosya | Kapsam | Kaynak fonksiyon(lar) | Beklenen çıktı özeti |
|---|---|---|---|---|
| P-001 | `p-001.json` | Kütüphane kayıtları + hidden/disliked etkin durum | `normalizeSavedItem`, `resolveEffectiveItemState`, `filterRecommendableItems`, `collectEffectiveStateConflicts` | 6 anahtar için durum; öneri havuzu 2 kayıt; 2 çakışma (`movie:680`, `tv:1399` ikisi de kütüphanede + tercihli) |
| P-002 | `p-002.json` | Media key üretimi/ayrıştırma | `makeMediaKey`, `parseMediaKey`, `canonicalizeMediaKey`, `canonicalizeMediaKeyList` | Aynı ID 550 için `movie:550` ve `tv:550` ayrı; eski `movie-550` → `movie:550`; `bad` korunur ama parse `null` |
| P-003 | `p-003.json` | **A2 referansı** — kaydet/durum/puan/sil sonrası tercih korunumu | `ClientLibraryService.saveItem`, `.setItemStatus`, `.rateItem`, `.removeItem`, `resolveEffectiveItemState` | `preferences` dört işlem sonrası değişmedi; `movie:680` tombstone aldı; `movie:680` durumu `hidden`, `tv:1399` durumu `disliked` |
| P-004 | `p-004.json` | Tombstone yaşam döngüsü | `reconcileUserDataDocumentsLossless` | Tombstone daha yeni → kayıt dönmez, `deletedKeys` korunur; kayıt daha yeni → kayıt döner, tombstone silinir |
| P-005 | `p-005.json` | Duplicate tespiti | `normalizeWorkTitle`, `extractSeriesPartInfo`, `areDistinctSeriesParts`, `detectDuplicateSavedItems` | Seri parçaları ayrı; "Blade Runner"/"Blade Runner 2049" 1 aday (title .83, combined 90) |
| P-006 | `p-006.json` | Çoklu profil izolasyonu | `reconcileUserDataDocumentsLossless` | İki profil, iki kayıt, iki tercih kümesi, iki favori — karışma yok; aktif profil varsayılan ve `local` tercihinde `PROFILE-A` |
| P-007 | `p-007.json` | Favori oyuncu normalizasyonu | `normalizeFavoriteActors` | 5 ham kayıt → 2 geçerli; id 6193 tekilleşti, character korundu |
| P-008 | `p-008.json` | JSON v1–v4 + hata kapısı | `parseBackupText` | v1 `PROFILE-DEFAULT`/schemaVersion 1; v2 tercihli; v3 iki profil; v4 `containsFullDocument:true`; 5 hata senaryosu birebir mesajla |
| P-009 | `p-009.json` | Sezon/bölüm ilerlemesi | `setEpisodeWatched`, `setSeasonWatchedCount`, `mergeSeasonProgressLossless`, `contiguousWatchedCount` | `[1,2,4]` (sayaç 3, sırasız), 5'e ayarlama, 10→8 geri alma, yeni damga kazanır, legacy birleşim |
| P-010 | `p-010.json` | Öneri skoru bileşenleri | `RECOMMENDATION_WEIGHTS_V3` + 10 saf skor fonksiyonu | 15 ağırlık toplamı 1.0; bayesian 8; genreSim .6667; storySim .625; lovedSim .6818 (breakdown dahil) |
| P-011 | `p-011.json` | Zevk metrikleri | `extractContentTasteItem`, `computeSingleMediaProfile` | **35/35 metrik** tam sözlük olarak kayıtlı (`metricCount` = dizi uzunluğu = 35); `genre.scifi` affinity 38, kanıt `posMass 1.6625` |
| P-012 | `p-012.json` | İlişki grafiği | `precomputeRelationshipContent`, `buildRelationshipGraph` | 3 düğüm, 2 kenar: `universe` 96, `semantic` 42 |
| P-013 | `p-013.json` | **Profil metrikleri** (gerçek `Stats` bileşeni) | `Stats` (`renderToStaticMarkup`), `buildTasteDnaProfile`, `calculateItemWatchMinutes` | 12 sabit kayıt: 4 istatistik kartı (`3g 5sa`, `12`, `Dram (8)`, `2026 Seçkisi 9 yapım`), Sinematik Zevk İmzası (2010'ler, Hibrit İzleyici %58/%42, Dengeli Değerlendirici 7.7/10, baskın türler) |
| P-014 | `p-014.json` | **Top-N öneri sıralaması** (çevrimdışı aday havuzu) | `scoreRecommendationPool`, `selectRecommendationBatch`, `buildTasteProfileV3`, `selectBalancedRecommendations` | 12 adayın skoru; `all`/`movie`/`tv` seçimleri; eşit puanlı 3 aday (57); kayıtlı/gizlenen/ilgilenilmeyen/son-önerilen dışlandı; `targetTotal=5` → 9 seçim (sert üst sınır değil) |

Manifest: `p000-fixture-manifest.json` — her fixture'ın durumu, dosyası ve kaynak fonksiyonları.

## 3. Android tarafında tüketim sözleşmesi

1. Fixture'lar `android/app/src/test/resources/parity/` altından JVM testleriyle okunur (instrumented test gerekmez).
2. Karşılaştırma kuralları `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md` §3'te tanımlıdır:
   - kimlik/durum/tercih/tombstone/profil/JSON alanları: **tam eşitlik**
   - sayısal skorlar: kaynak algoritmanın yuvarlama kuralı + önceden tanımlı tolerans
3. `expected` içindeki alan adları HTML modeline aittir. Android testi kendi modeline eşlerken **alan adı eşlemesini test içinde açıkça** yazmalı; fixture dosyası değiştirilmez.
4. P-003, A2 düzeltmesinin kabul testidir: Android'de `setWatchStatus`/`saveItem`/puanlama sonrası `hidden`/`disliked` korunmalıdır. Bu davranış Faz 1'e kadar **düzeltilmeyecek**, yalnızca referans olarak kullanılacaktır.
5. P-004'teki tombstone damgası sabittir; Android testi `now` enjeksiyonu kullanmalıdır, aksi halde 30 günlük saklama kuralı testi zamana bağlı kırar. Aynı risk P-008/P-013 için de geçerlidir: tarih içeren fixture'lar sabit `now` ile tüketilmelidir.
6. P-011'de `metrics` dizisi **tüm** metrik sözlüğünü taşır (kanıt kütlesi 0 olanlar dahil). Android testi `metricCount` ile dizi uzunluğunu eşit doğrulamalıdır.
7. P-014'te `targetTotal` sert üst sınır değildir; `targetTotalRespected: false` beklenen gerçek davranıştır. Android aynı sonucu üretmeli veya bilinçli farkı belgelemelidir.

## 4. Bilinen sınırlar (dürüst kapsam)

| Sınır | Etki | Telafi |
|---|---|---|
| P-014 canlı havuz değil | Sabit 12 aday, gerçek TMDB sayfalama/cooldown davranışını kapsamaz | Faz 5'te sayfalı aday havuzuyla genişletilmiş golden test |
| Profil istatistikleri UI içinde | P-013 gerçek render çıktısını kaydeder; hesap hâlâ `Stats.tsx` `useMemo` içinde, saf domain fonksiyonu yok | Faz 7'de ayrıştırma; P-013 o zamana kadar referans |
| P-013 render saati sabit | "Bu yıl" sayacı `new Date()` kullanır; fixture 2026 için üretildi | Yıl değişince yeniden üret |
| Zevk haritası ring fixture'ı yok | Ring yaşam döngüsü kanıtlanmadı | Faz 8 |
| Ekran görüntüleri yalnızca masaüstü + 3 mobil | 840dp geniş ekran ve açık tema görüntüsü yok | Faz 3/4'te tamamlanacak |
| XLSX içerik parity'si yok | Excel sütun/sayfa eşitliği kanıtlanmadı | Faz 12 |
| HTML `npm test` 2 test kırmızı | Referans tamamen yeşil değil (B0-10/B0-11) | Faz 1'de tombstone için P-004 tek doğruluk kaynağı; HTML master değiştirilmedi |
