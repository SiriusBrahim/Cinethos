# Cinethos — Öneri Motoru (ANDROID_NATIVE)

Bu belge Android öneri motorunun mevcut durumunu, Round 22.4'te eklenen
ölçüm altyapısını ve bilinen sınırları ayırır. Gerçek kullanıcı verisiyle
kalibrasyon yapılmadı; buradaki metrikler **sentetik altın fixture** üzerinde
çalışır ve üretim kalitesi iddiası taşımaz.

## 1. Bileşenler ve veri akışı

```
SavedItemEntity + preferencesJson + tombstones
  → TasteProfileBuilder.build()            (zevk profili V3)
  → CandidatePoolCollector / Enricher      (film + dizi aday havuzu, TMDB)
  → RecommendationScoring.score()          (tür, anahtar kelime, oyuncu,
                                            yönetmen, film/dizi, puan,
                                            popülerlik, yıl, sevilen benzerlik)
  → RecommendationSelector.select()        (dışlamalar, çeşitlilik, sıralama)
  → SurfacedStore cooldown                 (tekrar öneriyi engeller)
  → RecommendationExplainer                (kullanıcıya gerekçe)
```

İlgili kaynaklar: `android/app/src/main/java/app/cinethos/mobile/domain/recommendation/`
(`TasteProfileBuilder`, `RecommendationScoring`, `RecommendationSelector`,
`LovedSimilarity`, `CandidateSignals`, `RecommendationExclusions`,
`SurfacedStore`, `RecommendationEngineV3`, `CandidatePoolCollector`,
`CandidateEnricher`, `RecommendationExplainer`) ve
`ui/contract/TmdbCatalogGateway.kt`.

## 2. Profil sinyalleri

`TasteProfileBuilder` kuralları (önceki turlardan miras; ağırlıklar bu turda
değiştirilmedi):

| Kayıt durumu | Katkı | Ağırlık | Yarı ömür |
| --- | --- | --- | --- |
| `disliked` / `isDisliked` | −0.8 | 1.0 | 730 gün |
| Puanlı (≥1) tamamlandı | normalize puan | 2.5 | 730 gün |
| Puanlı izleniyor | normalize puan | 1.6 | 730 gün |
| Puanlı izleme listesi | normalize puan | 0.35 | 730 gün |
| Puansız tamamlandı | 0.4 | 2.5 | 365 gün |
| Puansız izleniyor | 0.2 | 1.6 | 365 gün |
| Puansız izleme listesi | 0.2 | 0.35 | 365 gün |

- Gizlenen (`hidden`) ve beğenilmeyen (`disliked`) anahtarlar tüm toplama
  işlemlerinden önce çıkarılır.
- Puan `1..10` normalize edilir; puansız durumlar daha zayıf ve daha hızlı
  sönümlenen sinyal üretir; izleme listesi tamamlanmış içerikten daha az etki
  eder.
- Türler, özet anahtar kelimeleri, oyuncular (tür bağlamıyla), yönetmen/yaratıcı
  ve film/dizi tercihi ayrı ayrı biriktirilir. Tek bir sinyalin toplamı diğerini
  ezmesin diye her eksen ayrı normalize edilir; profil alanları `[-1, 1]`
  aralığına kırpılır.
- `mediaPreferenceMovie` / `mediaPreferenceTv` film ve dizi ağırlıklarından
  türetilir; profil boşsa 0.5/0.5 eşit başlar (cold-start).

### Round 22.4 düzeltmesi — `isLoved`

Önceki kural `status == "completed"` olan her kaydı "sevilen" sayıyordu; düşük
puanlı tamamlanmış bir yapım `LovedSimilarity`, franchise kimliği ve sevilen
özet token havuzunu kirletiyordu. Yeni kural:

```kotlin
status == "completed" && (rating == null || rating >= 8.0)
```

Bu değişiklik öneri ağırlık/ sıralama formülüne dokunmaz; yalnız hatalı
"sevilen" sınıflandırmasını düzeltir.

## 3. Çeşitlilik, dışlama ve tekrar engelleme

- **Dışlama:** Kayıtlı, gizlenen, beğenilmeyen ve tombstone anahtarları
  `RecommendationExclusions` ile adaylardan çıkarılır.
- **Tekrar:** `RecommendationSelector` aynı `mediaKey`'i listede bir kez tutar;
  `SurfacedStore` önceki oturumlarda gösterilenleri cooldown penceresi boyunca
  geri plana iter.
- **Çeşitlilik:** Seçici tür çeşitliliği ve film/dizi dengesini cezalandırma
  yerine kontrollü katkı olarak kullanır; 15 ağırlık belgesi ve
  `ParityP010Test` ile HTML motoruyla uyum korunur.
- **Keşif dengesi:** Puan/popülerlik/yıl sinyalleri tür ve kişi tercihleriyle
  yarışır; ağırlıklar bu turda bilinçli olarak değiştirilmedi (baseline).
- **Cold-start:** Kayıt yoksa profil nötrdür (0.5/0.5 film/dizi); adaylar
  popülerlik/puan/yıl ile sıralanır, dışlama ve tekrar kuralları yine çalışır.
- **Az veri:** Tek kayıt gibi zayıf profillerde sinyaller normalize edilir;
  profil eksikliği "öneri yok" yerine nötr başlangıçla sonuçlanır.

## 4. Ölçüm altyapısı (Round 22.4)

`RecommendationMetrics` saf, deterministik fonksiyonlardır:

| Metrik | Tanım |
| --- | --- |
| `Precision@K` | İlk K içindeki ilgili aday oranı |
| `Recall@K` | İlgili adayların ilk K'da bulunan oranı |
| `NDCG@K` | İkili ilgiyle indirimli kazanç / ideal DCG |
| `coverage` | İlk K'daki tekil adayların katalog oranı |
| `genreDiversity` | Aday tür kimlikleri üzerinde Gini-Simpson indeksi |
| `mediaBalance` | `1 - |film payı - dizi payı|` (1 = eşit, 0 = tek tür) |
| `uniqueRatio` | İlk K'daki tekil anahtar oranı |
| `normalizedGenreEntropy` | Keşifsel Shannon entropisi (0..1) |

`aggregate`, profil ortalamalarını alır; coverage için ortalama ve maksimumun
büyüğünü seçer. Hiçbir metrik gerçek kullanıcı davranışından türetilmemiştir.

### Sentetik altın fixture

`GoldenRecommendationQualityTest` 12 adaylık (`movie` + `tv`) bir katalog ve
4 profil kullanır:

1. **sci-fi:** yüksek puanlı bilim kurgu/dram kaydı; ilgili kimlikler
   `{1,2,4,5,6,11,12}`.
2. **actor-director:** aynı oyuncu kadrosu `{6193, 1023}` ve yönetmen `525`
   etkisini ölçer; ilgili kimlikler `{1,4,5,6,7,11}`.
3. **cold-start:** kayıt yok; nötr sıralama ve tekil sonuç.
4. **exclusions:** gizlenen `movie:10` listede olmamalı; beğenilmeyen kayıt tüm
   listeyi boşaltmamalı.

Testler şunları kanıtlar (sentetik veri):
- Aynı profil + aynı `nowMs` ile sıra ve skorlar bit-bit aynı; skorlar azalmaz.
- Aynı içerik iki kez önerilmez.
- sci-fi NDCG@K ≥ 0.85 ve tür çeşitliliği > 0.35.
- actor-director Precision@K ≥ 0.50, NDCG@K ≥ 0.50; ilk 2'de ilgili aday.
- cold-start NDCG@K ≥ 0.75, `uniqueRatio == 1.0`.
- Profiller birleşiminde katalog kapsaması ≥ 0.50; hem film hem dizi var.
- Eşleşen oyuncu/yönetmen aynı temel adaya göre ilgili eksen ve toplam skoru
  artırır.
- Düşük puanlı tamamlanmış yapım sevilenlerde ve sevilen token havuzunda yok.

Bu eşikler regresyon tabanıdır; kullanıcı onayı olmadan yükseltilmemeli veya
gevşetilmemelidir. Değişiklikte önce `GoldenRecommendationQualityTest` ve
`ParityP010Test` birlikte koşulur.

## 5. Bilinen sınırlar ve sonraki adım

- **Gerçek kullanıcı kalibrasyonu yok:** metrikler sentetiktir; gerçek
  kullanıcı tercihleriyle NDCG/Precision iddiası yapılmaz.
- **Canlı TMDB zenginleştirmesi:** 500 film + 500 dizi aday hedefinin gerçek
  yanıtlarla ölçümü Vercel SSO/adres yokluğu nedeniyle **BLOCKED**.
- **HTML parity:** sentetik fixture ile sınırlı; gerçek TMDB yanıtlarıyla
  skor/sıra korelasyonu **PLANNED**.
- Ağırlık/keşif dengesi ayarı bilinçli olarak yapılmadı; baseline ölçümleri
  (bu belge ve testler) olmadan değişiklik yapılmamalıdır.
