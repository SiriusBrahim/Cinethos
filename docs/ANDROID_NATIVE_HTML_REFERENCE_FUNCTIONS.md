# Cinethos HTML → Android Native — HTML Referans Fonksiyon Haritası

**Belge türü:** Faz 0 referans kanıt haritası  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Hazırlanma tarihi:** 2026-12-05  
**Kapsam:** Parity testlerinde beklenen davranışı üreten HTML kaynak kodunun dosya/fonksiyon/test eşlemesi. Bu belge Android uygulaması hakkında bir tamamlanma beyanı içermez.

> Kural: Bir davranış "HTML referansı" sayılmak için buradaki gerçek fonksiyonla veya mevcut testle kanıtlanmalıdır. Doküman metni, commit mesajı veya dosya adı tek başına kanıt değildir.

## 1. Kanıt düzeyi sözlüğü

| Düzey | Anlamı |
|---|---|
| DOĞRULANDI | Fonksiyon bu oturumda çalıştırıldı ve çıktısı fixture olarak kaydedildi |
| KISMEN DOĞRULANDI | Fonksiyonun bir parçası çalıştırıldı; tam akış (UI/canlı veri) doğrulanmadı |
| KAYNAKTAN OKUNDU | Davranış yalnızca kaynak kod okunarak tespit edildi, çalıştırılmadı |
| DOĞRULANAMADI | Erişim/ortam yok |

## 2. Referans fonksiyon haritası

### 2.1 Kütüphane durumu ve liste işlemleri

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/modules/library/client-service.ts`, `src/modules/library/operations.ts`, `src/core/item-effective-state.ts`, `src/core/keys.ts` |
| Fonksiyonlar | `ClientLibraryService.saveItem`, `.setItemStatus`, `.rateItem`, `.markCompleted`, `.addToWatchlist`, `.removeItem`, `.advanceEpisode`, `.mergeDuplicates`; `resolveEffectiveItemState`, `filterRecommendableItems`, `collectEffectiveStateConflicts` |
| Mevcut testler | `tests/phase3-ui-write-paths.test.mjs`, `tests/phase7-ui-service-pipeline.test.mjs`, `tests/library-events-e2e.test.mjs`, `tests/phase3-effective-state.test.mjs` |
| Fixture | P-001, P-002, P-003 |
| Kanıt | DOĞRULANDI (P-001/P-003 gerçek `ClientLibraryService` ve etkin durum fonksiyonlarıyla üretildi) |

### 2.2 Hidden / disliked tercihleri

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/item-effective-state.ts`, `src/core/media/document-normalize.ts` (`normalizePreferences`), `src/modules/library/client-service.ts` (`dislikeItem`, `hideItem`) |
| Davranış | Öncelik `disliked > hidden > saved > available`. Tercih kütüphane kaydını silmez; kaydetme/durum değiştirme/puanlama tercihi otomatik temizlemez. Tercih yalnızca açık kullanıcı aksiyonuyla kalkar. |
| Mevcut testler | `tests/phase3-effective-state.test.mjs`, `tests/phase3-ui-write-paths.test.mjs` |
| Fixture | P-001, P-003 |
| Kanıt | DOĞRULANDI (P-003: dört işlem sonrası `preferences` nesnesi bit-bit aynı kaldı) |

### 2.3 Tombstone ve silme davranışı

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/modules/library/client-service.ts` (`removeItem` → `applyTombstone`), `src/core/user-data-merge.ts` (`reconcileUserDataDocumentsLossless`), `src/core/media/document-normalize.ts` (`normalizeDeletedKeys`), `src/core/item-dates.ts` (`resolveItemLastKnownTimestampMs`) |
| Davranış | Silme, kaydı kaldırır + tombstone (`mediaKey → deletedAt`) yazar. Birleştirmede tombstone daha yeniyse kayıt geri gelmez; kayıt tombstone'dan daha yeni bir etkileşim taşıyorsa kayıt kazanır ve tombstone silinir. Tombstone'lar 30 günden eskiyse normalizasyonda düşer. |
| Mevcut testler | `tests/phase1-merge-lossless.test.mjs`, `tests/phase3-season-progress.test.mjs`, `tests/f7-3-cloud-sync-retry.test.mjs` (bu dosyada 1 test bu oturumda başarısız — bkz. §3) |
| Fixture | P-004, P-008 |
| Kanıt | DOĞRULANDI (P-004 iki senaryoyu da gerçek merge fonksiyonuyla üretti) |

### 2.4 Yinelenen kayıt (duplicate) çözümlemesi

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/duplicate-detector.ts`, `src/core/encoding.ts` |
| Fonksiyonlar | `normalizeWorkTitle`, `extractSeriesPartInfo`, `areDistinctSeriesParts`, `computeNormalizedTitleSimilarity`, `detectDuplicateSavedItems`, `mergeDuplicateSavedPair` |
| Davranış | Başlık normalizasyonu (Türkçe küçük harf, edition eki temizliği, baştaki artikel), seri parçası ayrımı ("X 2" ↔ "X II" aynı film; "X: Düğün" ↔ "X: Buluşma" farklı film), çift aday üretimi ve kullanıcı onaylı birleştirme. |
| Mevcut testler | `tests/spec-v6-improvements.test.mjs` |
| Fixture | P-005 |
| Kanıt | DOĞRULANDI (5 başlık çifti + 8 kayıt üzerinde gerçek aday üretimi) |
| Not | Referans çıktıda "Blade Runner" / "Blade Runner 2049" çifti aday olarak işaretlendi (başlık benzerliği %83, özellik vektörü %100). Bu gerçek HTML davranışıdır; Android bu eşiği birebir uygulamalı veya farkı belgelemelidir. |

### 2.5 Çoklu profil davranışı

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/user-data-merge.ts`, `src/core/profile-id.ts`, `src/app/ProfileContext.ts` |
| Davranış | Profil kimliği kanonikleştirilir (`PROFILE-…`), profiller arası kayıt/tercih/favori/tombstone izolasyonu korunur; aktif profil `preferActiveProfileFrom` seçeneğine göre deterministik çözülür. |
| Mevcut testler | `tests/phase1-test-isolation.test.mjs`, `tests/phase1-store-submodules.test.mjs`, `tests/user-data-payload.test.mjs` (bu dosyada 1 test bu oturumda başarısız — bkz. §3) |
| Fixture | P-006, P-007 |
| Kanıt | DOĞRULANDI (iki profilli iki belge gerçek merge ile birleştirildi; her profil kendi kayıt/tercih/favori kümesini korudu) |

### 2.6 JSON yedekleme formatları v1–v4

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/media/backup-parse.ts` (`parseBackupText`), `src/core/media/document-types.ts`, `src/core/media/document-normalize.ts` (`normalizeProfile`, `normalizeSavedItem`, `normalizePreferences`, `normalizeDeletedKeys`), `src/app/profile-backup.ts` (`buildLocalBackupDocument`) |
| Davranış | v1 düz `items` listesi, v2 tercihli düz liste, v3/v4 `profiles` listesi; v4'te `profiles` zorunlu. Metin sürüm, gelecek sürüm (v5+), bozuk JSON ve geçersiz içerik türü açık hatayla reddedilir — sessiz düşürme yok. `schemaVersion` ve `revision` korunur. |
| Mevcut testler | `tests/phase1-backup-roundtrip.test.mjs`, `tests/phase1-data-integrity-integration.test.mjs`, `tests/external-json.test.mjs`, `tests/f7-backup-formats.test.mjs` |
| Fixture | P-008 |
| Kanıt | DOĞRULANDI (4 sürüm + 5 hata senaryosu gerçek parser ile üretildi; hata mesajları birebir kayıtlı) |

### 2.7 Film/dizi sezon–bölüm ilerlemesi

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/season-progress.ts`, `src/core/tv-progress.ts` |
| Fonksiyonlar | `seasonWatchedMarksFromProgress`, `seasonProgressFromMarks`, `effectiveSeasonMarks`, `contiguousWatchedCount`, `setEpisodeWatched`, `setSeasonWatchedCount`, `mergeSeasonProgressLossless` |
| Davranış | Sırasız izleme korunur (`[1,2,4]` → sayaç 3); bilinçli geri alma (10 → 8) yeni `progress_updated_at` damgasıyla kazanır; damga yoksa işaretler birleştirilir (legacy politikası). |
| Mevcut testler | `tests/phase3-season-progress.test.mjs`, `tests/phase3-architecture.test.mjs` |
| Fixture | P-009 |
| Kanıt | DOĞRULANDI (bölüm ekleme/çıkarma, sayaç ayarlama, geri alma ve iki merge senaryosu) |

### 2.8 Favori kişi/oyuncu kayıtları

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/media/document-normalize.ts` (`normalizeFavoriteActors`, `normalizeFavoriteActor`), `src/core/user-data-merge.ts` (favori birleşimi), `src/core/person-insights.ts` |
| Davranış | Geçersiz kayıtlar (id yok/sıfır) düşer, aynı `id` tekilleşir, ilk dolu `name`/`profile_path`/`character` korunur; profiller arası favoriler karışmaz. |
| Mevcut testler | Doğrudan birim testi tespit edilmedi (yalnızca yedek/payload testleri içinde dolaylı kapsam) |
| Fixture | P-007, P-006 |
| Kanıt | DOĞRULANDI (normalize + merge), ancak HTML test kapsamı zayıf — Android tarafı bu davranışı kendi testiyle kilitlemelidir |

### 2.9 Öneri puanlama ve sıralama algoritması

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/cinetrack-core.ts`, `src/core/loved-similarity.ts`, `src/core/scoring.ts`, `src/core/genre-matching.ts`, `src/core/mood-affinity.ts`, `src/core/semantic-ranking.ts`, `src/modules/recommendations/*` (`RecommendationEngine.ts`, `pipeline.ts`, `CandidatePoolManager.ts`, `RankingManager.ts`, `ExplanationManager.ts`) |
| Fonksiyonlar | `RECOMMENDATION_WEIGHTS_V3`, `bayesianRating`, `actorFrequency`, `pairMatchScore`, `castHarmonyScore`, `calculateGenreSim`, `calculateStorySim`, `calculateCastSim`, `calculateAtmosphereSim`, `calculateEraSim`, `computeLovedSimilarityScore`, `buildTasteProfileV3`, `scoreCandidatesV3`, `scoreRecommendationPool`, `selectRecommendationBatch`, `selectBalancedRecommendations` |
| Mevcut testler | `tests/loved-similarity.test.mjs`, `tests/spec-v2-remaining.test.mjs`, `tests/persistent-store.test.mjs`, `tests/phases-all.test.mjs` |
| Fixture | P-010, **P-014** |
| Kanıt | DOĞRULANDI — 15 ağırlık ve tüm saf bileşen skorları (P-010) gerçek fonksiyonlarla üretildi. P-014, sabit çevrimdışı aday havuzuyla `scoreRecommendationPool` + `selectRecommendationBatch` çalıştırarak 12 adayın skorunu, `all`/`movie`/`tv` seçimlerini, eşit puanlı üç adayı ve kayıtlı/gizlenen/ilgilenilmeyen/son-önerilen dışlamasını kaydetti. Canlı TMDB gerekmedi. |
| Not | Gerçek HTML davranışı: `targetTotal` dengeli seçimde sert üst sınır değildir — `targetTotal=5` ile 9 içerik dönebilir (`targetTotalRespected: false` P-014'te kayıtlı). Android aynı davranışı kopyalamalı veya farkı bilinçli belgelemelidir. |

### 2.10 Profil ve zevk metrikleri

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/taste/feature-extractor.ts`, `src/core/taste/profile-aggregator.ts`, `src/core/taste/taxonomy.ts`, `src/core/taste/confidence-calculator.ts`, `src/core/taste/evidence-ledger.ts`, `src/components/Stats.tsx` |
| Fonksiyonlar | `extractContentTasteItem`, `buildMetadataHash`, `computeSingleMediaProfile`, `computeUnifiedProfile`, `TAXONOMY_V01`, `buildTasteDnaProfile`, `calculateItemWatchMinutes`, `Stats` bileşeni (`renderToStaticMarkup`) |
| Mevcut testler | `tests/taste/profile-aggregator.test.mjs`, `tests/taste/feature-extractor.test.mjs`, `tests/taste/taxonomy.test.mjs`, `tests/taste/taste-store-integration.test.mjs` |
| Fixture | P-011, **P-013** |
| Kanıt | DOĞRULANDI — P-011 artık metrik sözlüğünün **tamamını (35/35)** taşır (`metricCount` ile dizi uzunluğu eşit). P-013, `Stats` bileşeni sunucu tarafında render edilerek dört istatistik kartını ve Sinematik Zevk İmzası alanlarını kaydeder; hesaplama yeniden yazılmadı. `Stats.tsx` hâlâ hesabı UI `useMemo` içinde tutar; Faz 7'de saf domain'e ayrıştırılması sürüyor. |
| Not | P-013 "bu yıl" sayacı için `new Date()` kullandığından render saati `2026-12-05T09:00:00.000Z` olarak sabitlenir. Fixture üretimi deterministiktir; ileride yıl dönerse fixture yeniden üretilmelidir. |

### 2.11 İlişki grafiği düğümleri ve bağlantıları

| Öğe | Değer |
|---|---|
| HTML dosyaları | `src/core/relationship-explorer.ts`, `src/core/relationship-semantics.ts`, `src/core/relationship-types.ts`, `src/core/relationship-wordlists.ts`, `src/components/RelationshipCanvas.ts` |
| Fonksiyonlar | `precomputeRelationshipContent`, `strongestRelationship`, `buildRelationshipGraph`, `pairRelationships`, `computeRelationshipProfileSignature` |
| Girdi sözleşmesi | `mode`, `profileId`, `candidates`, `savedItems`, `preferences`, `mediaFilter`, `sourceKey` (relationships modunda **zorunlu**; yoksa graf boş döner), `favoriteActorIds`, `genreNames` |
| Mevcut testler | `tests/relationship-explorer.test.mjs`, `tests/feat-03-encoding-relationships.test.mjs`, `tests/architecture-boundaries.test.mjs` |
| Fixture | P-012 |
| Kanıt | DOĞRULANDI — 3 düğüm, 2 kenar (`universe` 96, `semantic` 42). Encoding portu (`src/services/core-adapters.ts`) kayıtlı olmadan graf hesaplanmaz; bu bağımlılık fixture üreticisinde açıkça import edilir |

### 2.12 Kapsam dışı bırakılanlar (bu oturumda fixture üretilmedi)

| Alan | Neden |
|---|---|
| Zevk haritası ring yaşam döngüsü | Encoding portu + UI durumu gerekir; P-011 metrik düzeyini kapsar, ring atama/arşivleme fixture'ı yok |
| `taste-map` "Sinema Kimliğim" sekmesi | Sunucu tarafında kanonik profil belgesi yoksa "Profil bulunamadı" hatası verir; Poster Duvarı ve metrik fixture'ı (P-011/P-013) bu sekmenin yerine geçmez |
| XLSX/CSV dışa aktarma | ExcelJS çıktısı ikili dosya; parity için ayrı sözleşme gerekir (Faz 12) |

## 3. Bu oturumda çalıştırılan HTML testleri

| Komut | Sonuç |
|---|---|
| `npm test` (`node scripts/run-tests.mjs unit`, 112 dosya) | **FAIL** — 1085 test, 1083 pass, **2 fail**, 0 skipped, 0 todo; Oturum 3'te aynı iki hata yeniden üretildi, `[data-guard] OK` |
| Saat dondurulmuş koşu (`FIXED_NOW=2026-11-30`) | **PASS** — iki dosyanın 18 testi de geçti |
| Saat dondurulmuş koşu (`FIXED_NOW=2026-12-01T18:00`) | **PASS** — user-data-payload 2/2 |

Başarısız testler (gizlenmedi, düzeltilmedi — HTML master referanstır ve bu oturumda değiştirilmez):

1. `tests/f7-3-cloud-sync-retry.test.mjs:490` — "tur sürerken silinen kayıt uygulanan sonuçla geri gelmez"  
   `AssertionError: 1 !== 0`.
2. `tests/user-data-payload.test.mjs:18` — "aktif profil canlı veriden, diğer profiller kendi verisinden yazılır"  
   `TypeError: Cannot read properties of undefined (reading 'movie:88')`.

**Kök neden (Oturum 3, doğrulandı):** İki test de sabit Kasım 2026 tombstone damgaları kullanır (`2026-11-02`, `2026-11-03`). `normalizeDeletedKeys` (`src/core/media/document-normalize.ts`) `TOMBSTONE_RETENTION_DAYS = 30` (`src/core/media/types.ts`) uyarınca 30 günden eski damgaları düşürür. Duvar saati 2026-12-02/03'ü geçtiğinde damgalar normalizasyonda silinir; test 1'de `active.deleted_keys` `undefined` olur, test 2'de silinen kayıt merge'de geri gelir. Saat 2026-11-30'a dondurulduğunda iki test de geçer: hata kod regresyonu değil, **zamana bağlı test kırılganlığıdır**. `tests/f7-3-cloud-sync-retry.test.mjs` master ile birebir aynıdır; `user-data-payload` master'da sabit `2026-11-01` damgası taşır (o da bugün 30 günü aşmıştır), ANDROID_NATIVE'de `625e590` yalnız `movie:77` damgasını `new Date()` yapmış, `movie:88` damgasını düzeltmemiştir. Bu nedenle hata iki dalda da "önceden var olan" niteliktedir; `625e590` kısmi bir düzeltmedir.
