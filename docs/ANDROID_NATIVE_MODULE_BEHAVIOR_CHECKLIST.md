# Cinethos — Yedi Modül Karşılaştırma ve Davranış Kontrol Listesi (Faz 0)

**Belge türü:** Ekran/davranış referans kontrol listesi  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Hazırlanma tarihi:** 2026-12-05  
**Kapsam:** Yedi birincil HTML modülünün Android karşılaştırmasında kontrol edilecek ekranları, etkileşimleri, veri giriş/çıkışlarını, boş/hata durumlarını ve ekran görüntüsü gereksinimlerini tanımlar.

> **Kanıt sınırı (Oturum 3 güncellemesi):** HTML uygulaması yerel geliştirme sunucusunda çalıştırıldı; yedi modülün ekran görüntüleri `docs/parity-reference/` altında kaydedildi (§9). Görüntüler headless Chromium (Playwright) ile alındı; masaüstü viewport 1280×900 (20 görüntü tam sayfa, çıktı 1016 px genişlik; üç görüntü viewport yakalaması — §9) ve mobil 390×844 (çıktı 382 px genişlik). Açık tema, 840dp geniş ekran ve fontScale 1.3 görüntüleri **üretilmedi**. Kaynak kod okumasına dayalı maddeler hâlâ KAYNAKTAN OKUNDU'dur.
>
> Demo katalog modunda çalışıldı (TMDB anahtarı yok). Kütüphaneye 11 içerik gerçek UI aksiyonlarıyla eklendi (5 izlendi, 2 izleniyor, 3 izlenecek, 1 izlendi daha). Aynı ekran görüntüsü setinde "boş" varyantlar da vardır (kütüphane sıfırken alındı).

## 0. Ortak referanslar

| Öğe | Kaynak |
|---|---|
| Modül kayıt defteri (tek doğruluk kaynağı) | `src/app/module-registry.ts` — 7 modül: `home`, `discover`, `list`, `taste-map`, `relationships`, `series`, `operations` |
| Modül kimlikleri | `src/app/module-ids.ts` |
| Kabuk / navigasyon | `src/App.tsx`, `src/presentation/layouts/MobileLayout.tsx`, `src/app/navigation.ts`, `src/app/useHashNavigation.ts` |
| Ortak durum bileşenleri | `src/components/ui-states.tsx` (loading / empty / offline / error / not-configured / retry) |
| Ortak kartlar | `src/components/MediaCard.tsx`, `MediaGrid.tsx`, `src/design-system/cards/*` |
| Ortak geri bildirim | `src/components/Toast.tsx`, `ErrorBoundary.tsx`, `OfflineIndicator.tsx`, `ConflictBanner.tsx` |

**Her modül için zorunlu Android kontrol sınıfları:** route + ekran, gerçek Room/remote veri, loading/empty/offline/error durumu, geri tuşu davranışı, TalkBack etiketi, 48dp dokunma hedefi, 360dp ve ≥840dp düzen, fontScale 1.3.

---

## 1. Ana Sayfa (`home`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/home/HomeSection.tsx` (297 satır), `src/modules/home/dashboard.ts` |
| Temel ekranlar | Karşılama başlığı + aktif profil; "Kütüphane özeti" metrik ızgarası (Toplam / Film / Dizi / İzleniyor / İzleyeceğim / İzlenen); devam eden diziler; son eklenenler; son etkinlik zaman çizelgesi; Sana Özel rafı; genel keşif rafları |
| Kullanıcı etkileşimleri | Metrik karta dokunma (ilgili listeye geçiş), afişe dokunma (detay), "devam et" ile tek dokunuşta +1 bölüm, raf "tümünü gör", profil değiştirme |
| Veri girişleri | Aktif profil kimliği, kütüphane kayıtları, izleme durumları, puanlar, etkinlik zaman damgaları, dizi sezon/bölüm ilerlemesi |
| Veri çıktıları | Sayaç değerleri, kişisel ortalama puan, tahmini izleme süresi, raf sıraları, son etkinlik sırası (`completedAt → watchedAt → ratedAt → addedAt → firstAddedAt → updatedAt`) |
| Boş durumlar | Kütüphane tamamen boş; yalnızca izleyeceğim dolu; devam eden dizi yok; son etkinlik yok |
| Hata durumları | Katalog/afiş yüklenemedi, TMDB anahtarı yok (not-configured), çevrimdışı, kısmi veri |
| Ekran görüntüsü gereksinimi | 360dp ve 840dp; açık/koyu tema; boş ve dolu kütüphane; fontScale 1.3 |
| Android karşılaştırma noktaları | Sayaç formülleri birebir; raf sıralaması domain'de; kütüphanedeki içerik keşifte tekrar önerilmiyor; +1 bölüm sonrası sayaç ve kalıcılık; profil değişince tüm veriler yenileniyor |
| Kanıt | EKRAN GÖRÜNTÜSÜ + KAYNAKTAN OKUNDU — `01-home-empty-1280.png`, `01-home-populated-1280.png`, `01-home-populated-390.png`; metrik etiketleri doğrulandı. Dashboard hesabı için ayrı fixture üretilmedi (Faz 4) |

## 2. Keşfet (`discover`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/discover/DiscoverSection.tsx` (62 satır), `src/modules/discover/state.ts`, `src/app/catalog-loader.ts`, `src/app/displayed-items.ts` |
| Temel ekranlar | Genel katalog ızgarası; "Sana Özel" kişiselleştirilmiş raf; filtre çubuğu (tür, ruh hali, platform, yıl, sıralama); sayfalama; arama/komut paleti girişi |
| Kullanıcı etkileşimleri | Filtre seçimi/temizleme, sayfa yükleme, afişe dokunma, hızlı kaydetme (durum seçimli), gizle/ilgilenmiyorum, oyuncu bazlı öneri akışına geçiş |
| Veri girişleri | Aday havuzu, aktif profil ve tercihleri (`hidden`, `disliked`, `providers`, `mood`), kütüphane kayıtları, cooldown/surfaced geçmişi |
| Veri çıktıları | Filtrelenmiş aday listesi, kişiselleştirilmiş skor ve sıralama, her öneri için açıklama/gerekçe |
| Boş durumlar | Filtreye uyan sonuç yok; aday havuzu tükendi; profil sinyali yok (nötr öneri) |
| Hata durumları | Katalog isteği başarısız, rate limit (429), çevrimdışı, anahtar yok |
| Ekran görüntüsü gereksinimi | Filtre paneli açık/kapalı; yükleniyor iskeleti; boş sonuç; hata + yeniden dene |
| Android karşılaştırma noktaları | Kütüphanede/ gizli/ ilgilenilmeyen/ tombstone içerik önerilmiyor; aynı fixture'da skor bileşenleri ve sıralama; sayfalama iki sayfayla sınırlı değil; filtre temizleme tüm eksenleri sıfırlıyor |
| Kanıt | EKRAN GÖRÜNTÜSÜ + FIXTURE — `02-discover-empty-1280.png`, `02-discover-populated-1280.png`, `02-discover-film-filter-1280.png`; bileşen skorları P-010, çevrimdışı aday havuzuyla tam sıralama P-014. Canlı TMDB sayfalaması hâlâ kapsam dışı |

## 3. Kütüphanem (`list`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/list/ListSection.tsx` (43 satır), `src/modules/library/client-service.ts`, `service.ts`, `operations.ts`, `ports.ts` |
| Temel ekranlar | Durum sekmeleri (İzlenen / İzleniyor / İzleyeceğim / Gizlenenler / İlgilenmiyorum), tür filtresi, sıralama, çoklu seçim, özel içerik ekleme, çift kayıt birleştirme paneli |
| Kullanıcı etkileşimleri | Durum değiştirme, puan verme/temizleme, kaldırma, gizleme, ilgilenmiyorum, sezon/bölüm ilerletme, toplu işlem, özel içerik düzenleme/silme, duplicate birleştirme onayı |
| Veri girişleri | Kayıt (`mediaKey` = `mediaType:id`), durum, puan, `hidden`, `disliked`, tombstone, sezon/bölüm işaretleri, özel alanlar |
| Veri çıktıları | Etkin durum (`disliked > hidden > saved > available`), liste sayaçları, tombstone kaydı, kalıcı Room/IDB sonucu |
| Boş durumlar | Sekme boş; hiç kayıt yok; yalnızca gizli/ilgilenilmeyen var |
| Hata durumları | Kalıcılık hatası (optimistic update geri alınmalı), çift kayıt çakışması, geçersiz puan |
| Ekran görüntüsü gereksinimi | Beş sekme; kartta durum/puan/ilerleme; çoklu seçim modu; duplicate paneli |
| Android karşılaştırma noktaları | **A2:** kaydetme/durum/puanlama `hidden`/`disliked`'ı temizlememeli; kaldırma tombstone yazmalı; atomiklik; film/dizi aynı ID çakışmaması; yeniden başlatma sonrası kalıcılık |
| Kanıt | DOĞRULANDI (P-001, P-002, P-003, P-004, P-009 gerçek HTML fonksiyonlarıyla üretildi) |

## 4. Zevkim (`taste-map`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/taste-map/TasteMapSection.tsx` (115 satır), `src/components/TasteMapView.tsx`, `src/core/ring-lifecycle.ts`, `src/core/taste/evidence-ledger.ts`, `src/core/taste/taste-index-builder.ts`, `src/core/derived-profile-cache.ts` |
| Temel ekranlar | Halkalı zevk haritası (ring0/1/2), poster duvarı, kategori ve metrik detayları, kanıt paneli, karşılaştırma, gelişim/zaman analizi, manuel tercih düzenleyici, görünüm modu seçici |
| Kullanıcı etkileşimleri | Halka seçimi, filtre (film/dizi, tür, puan, uyum, durum), metrik detayına giriş, kanıt listesi, tercih ağırlığı düzenleme/sıfırlama, arşiv/yenile/geri al |
| Veri girişleri | Zevk olayları (`rating_changed`, `status_changed`, `content_hidden`, `content_disliked`, `manual_preference_changed`), içerik özellik indeksi, ring yaşam döngüsü durumu |
| Veri çıktıları | Metrik affinity (-100…+100), uzun/dönemsel değer, güven, kanıt kütlesi ve en etkili içerik kimlikleri, ring atamaları |
| Boş durumlar | Hiç olay yok; yalnızca gizli/ilgilenilmeyen var; ring boş |
| Hata durumları | Encoding portu yok, türetilmiş cache geçersiz, kısmi metadata |
| Ekran görüntüsü gereksinimi | Üç ring görünümü, kanıt paneli açık, boş profil, filtre uygulanmış |
| Android karşılaştırma noktaları | Aynı olay kümesi → aynı metrik değerleri; kanıt zinciri izlenebilir; ring yaşam döngüsü kalıcı; gizli içerik sinyal üretmiyor |
| Kanıt | EKRAN GÖRÜNTÜSÜ + FIXTURE — `04-taste-empty-1280.png`, `04-taste-populated-1280.png` (Poster Duvarı), `04-taste-populated-390.png`, `04-taste-identity-error-1280.png`; P-011 ile 35/35 metrik. "Sinema Kimliğim" sekmesi bu ortamda "Profil bulunamadı" hatası verdi (kanonik sunucu profili yok) — hata durumu görüntülendi. Ring yaşam döngüsü fixture'ı yok |

## 5. İlişki Keşfi (`relationships`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/relationships/RelationshipsSection.tsx` (68 satır), `src/components/RelationshipExplorer.tsx`, `RelationshipCanvas.ts`, `RelationshipListView.tsx`, `RelationshipDetailsPanel.tsx`, `src/core/relationship-explorer.ts`, `relationship-semantics.ts`, `relationship-types.ts`, `relationship-cache` (`src/services/relationship-cache.ts`) |
| Temel ekranlar | Graf görünümü (odak içerik + komşular), erişilebilir liste görünümü, ilişki detay paneli (tür, skor, güven, kanıt), filtre (ilişki türü, medya türü) |
| Kullanıcı etkileşimleri | Odak içerik seçimi, düğüm seçimi, pan/zoom, liste/g raf geçişi, detay paneli açma, filtre uygulama |
| Veri girişleri | Aday havuzu, kütüphane kayıtları, tercihler, `sourceKey`, favori oyuncular, tür adları |
| Veri çıktıları | Düğümler (id, tür: profile/source/saved/candidate), kenarlar (tür: `universe`, `semantic`, `personal`…, skor, güven, kanıt) |
| Boş durumlar | Odak içerik seçilmemiş → **boş graf** (gerçek davranış); komşu yok; metadata eksik |
| Hata durumları | Encoding portu kayıtlı değil (graf hesaplanmaz), cache sürüm uyuşmazlığı, veri kaynağı hatası |
| Ekran görüntüsü gereksinimi | Graf + liste görünümü, detay paneli, seçili düğüm, boş durum |
| Android karşılaştırma noktaları | Aynı fixture'da node/edge kimlikleri, kenar türü, skor ve kanıt eşitliği; grafik erişilebilir liste alternatifi; pan/zoom performansı |
| Kanıt | DOĞRULANDI (P-012: 3 düğüm, 2 kenar — `universe` 96, `semantic` 42) |

## 6. Seriler ve Evrenler (`series`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/series/SeriesSection.tsx` (141 satır), `src/components/UniversesHub.tsx`, `UniversesView.tsx`, `SeriesRecommendationsSection.tsx`, `src/app/series-universe.ts`, `src/core/series-types.ts`, `series-tv-seeds.ts`, `src/services/series-service.ts`, `series-wikidata-validator.ts`, `tvdb-service.ts` |
| Temel ekranlar | Evren istatistikleri ("Evren / Sahip olunan parça / Eksik parça / Kapsam"), evren kartları, evren detayı, izleme sırası, eksik parçalar, seri önerileri, TVDB katalog/stok ekranı |
| Kullanıcı etkileşimleri | Evren açma, izleme sırası seçimi (release / kronolojik / özel), eksik parçayı listeye ekleme, seri önerisini kaydetme, TVDB eşleştirme onayı |
| Veri girişleri | Seri/evren seed verisi, kullanıcının sahip olduğu parçalar, kaynak doğrulama (TMDB/TVDB/Wikidata), insan onayı |
| Veri çıktıları | Evren listesi, sahip olunan/eksik parça sayısı, kapsam yüzdesi, sıralı izleme listesi, güven puanı |
| Boş durumlar | Kullanıcı evreni yok; evren tamamlanmış (eksik 0); kaynak belirsiz |
| Hata durumları | Kaynak uyuşmazlığı, TVDB kimlik bilgisi yok, doğrulanmamış eşleşme |
| Ekran görüntüsü gereksinimi | Evren özeti, evren detayı + sıralı liste, eksik parça durumu, boş kullanıcı evreni |
| Android karşılaştırma noktaları | Aynı evrende aynı parça kümesi ve sıra; belirsiz eşleşme kesin bilgi gibi sunulmuyor; kapsam yüzdesi formülü |
| Kanıt | EKRAN GÖRÜNTÜSÜ + KAYNAKTAN OKUNDU — `06-series-empty-1280.png`, `06-series-populated-1280.png` (3 evren, 43% kapsam); fixture **üretilmedi** (Faz 10) |

## 7. İşlem Merkezi (`operations`)

| Alan | Referans |
|---|---|
| HTML dosyaları | `src/modules/operations/OperationsSection.tsx` (503 satır), `task-actions.ts`, `src/modules/background/*`, `src/modules/content/*`, `src/components/StockHealthPanel.tsx`, `src/services/operations-api.ts`, `stock-health-service.ts` |
| Temel ekranlar | Görev durum sayaçları ("Bekleyen / Çalışan / Yeniden deneme / Başarısız / Tamamlanan"), görev listesi ve detayı, hata açıklaması, stok sağlığı paneli |
| Kullanıcı etkileşimleri | Görevi yeniden dene, iptal et, detay aç, stok yenileme tetikle |
| Veri girişleri | Görev kuyruğu kayıtları, idempotency anahtarı, deneme sayısı, hata sınıfı, ağ/pil koşulu |
| Veri çıktıları | Görev durumu ve geçmişi, sayaçlar, stok sayıları (eksik poster/metadata, stale veri) |
| Boş durumlar | Kuyruk boş; tüm görevler tamamlanmış; stok sağlıklı |
| Hata durumları | Yeniden deneme üst sınırı, kalıcı hata, iptal edilen görev, process death sonrası kuyruk |
| Ekran görüntüsü gereksinimi | Sayaçlar, çalışan görev, başarısız görev + retry, boş kuyruk |
| Android karşılaştırma noktaları | Durum geçişleri (pending → processing → completed/failed/retry_wait) aynı; retry/cancel idempotent; uygulama yeniden açıldığında görev durumu korunuyor |
| Kanıt | EKRAN GÖRÜNTÜSÜ + KAYNAKTAN OKUNDU — `07-operations-empty-1280.png`, `07-operations-populated-1280.png`; kuyruk boş, sayaç etiketleri doğrulandı (`Bekleyen/Çalışan/Yeniden Deneme/Başarısız/Tamamlanan/İptal`). Görev fixture'ı **üretilmedi** (Faz 11, WorkManager) |

---

## 8. Modül parity özeti (Faz 0 sonu)

| Modül | Android route | Fixture kanıtı | Durum |
|---|---|---|---|
| Ana Sayfa | `home` | Yok (dashboard domain ayrıştırması gerekli) | KAYNAKTAN OKUNDU |
| Keşfet | `discover` | Kısmi (P-010 bileşen skorları) | KISMEN |
| Kütüphanem | `library` | P-001…P-004, P-009 | DOĞRULANDI |
| Zevkim | Yeni route | P-011 (metrikler) | KISMEN |
| İlişki Keşfi | Yeni route | P-012 | DOĞRULANDI |
| Seriler ve Evrenler | Yeni route | Yok | KAYNAKTAN OKUNDU |
| İşlem Merkezi | Yeni route | Yok | KAYNAKTAN OKUNDU |

Dört modülün (Zevkim, İlişki Keşfi, Seriler ve Evrenler, İşlem Merkezi) Android'de birincil route'u baseline'da **EKSİK** olarak kayıtlıdır; bu oturumda Android kodu değiştirilmediği için durum değişmemiştir.

## 9. Ekran görüntüsü kataloğu (Oturum 3 — `docs/parity-reference/`)

Tüm görüntüler yerel HTML dev sunucusunda (demo katalog modu) headless Chromium ile alındı. Yirmi görüntü 1280×900 viewport'ta tam sayfa (`fullPage`) yakalandı; PNG genişliği 1016 px'tir (ölçekli çıktı). Mobil görüntüler 390×844 viewport'tan 382 px genişlikte üretildi. **Üç görüntü tam sayfa değil, viewport yakalamasıdır:** `03-library-empty-1280.png` 1024×768, `04-taste-empty-1280.png` 1024×768, `04-taste-identity-error-1280.png` 1280×900. Bu üç dosya yeniden üretilmemiştir; ölçüler gerçek dosyalardan doğrulanmıştır.

| Modül | Ana ekran | Boş durum | Etkileşim / hata | Mobil | Karşılaştırmada kontrol edilecek temel alanlar |
|---|---|---|---|---|---|
| 1. Ana Sayfa | `01-home-populated-1280.png` | `01-home-empty-1280.png` | — | `01-home-populated-390.png` | Karşılama başlığı, 4 sayaç (İzleniyor/İzleyeceğim/İzlendi/Ortalama Puan), devam eden diziler + bölüm ilerlemesi, son aktivite sırası, zevk izleri, Sana Özel rafı |
| 2. Keşfet | `02-discover-populated-1280.png` | `02-discover-empty-1280.png` | `02-discover-film-filter-1280.png` (Film filtresi) | — | Hero döngüsü, kategori pill'leri, film/dizi segmenti, poster kartı aksiyonları (izlendi/izleniyor/izlenecek/ilgilenmiyorum), uyum skoru ve halka etiketi |
| 3. Kütüphanem | `03-library-populated-1280.png` | `03-library-empty-1280.png` | `03-library-completed-tab-1280.png` (İzlendi sekmesi) | `03-library-populated-390.png` | Stats kartları, durum sekmeleri ve sayaçları, tür filtresi, yıl künyesi, liste yoğunluğu |
| 4. Zevkim | `04-taste-populated-1280.png` (Poster Duvarı) | `04-taste-empty-1280.png` | `04-taste-identity-error-1280.png` (Sinema Kimliği hatası), `04-taste-poster-wall-1280.png` | `04-taste-populated-390.png` | Ring sayaçları (0 yeni / 6 son öneri / 29 yedek), en güçlü tür, ring sekmeleri, filtre satırı, boş ring mesajı |
| 5. İlişki Keşfi | `05-relationships-populated-1280.png` | `05-relationships-empty-1280.png` | `05-relationships-source-selected-1280.png`, `05-relationships-list-1280.png` | — | Kaynak seçimi, "3 düğüm ve 3 bağlantı" özeti, graf renk/lejant, düğüm detay paneli, liste görünümü |
| 6. Seriler ve Evrenler | `06-series-populated-1280.png` | `06-series-empty-1280.png` | — | — | Evren/Sahip olunan/Eksik/Kapsam sayaçları (3/3/4/%43), evren kartları, eksik parça listesi |
| 7. İşlem Merkezi | `07-operations-populated-1280.png` | `07-operations-empty-1280.png` | — | — | Altı durum sayacı, görev listesi/boş durum, stok sağlığı paneli, yenile aksiyonu |

**Üretilmeyen görüntüler (açıkça eksik):** açık tema, ≥840dp geniş ekran, fontScale 1.3, gerçek TMDB (canlı) modu, oturum açmış bulut senaryosu. Bu dört modülün (Zevkim, İlişki Keşfi, Seriler, İşlem Merkezi) Android route'u hâlâ yoktur; görüntüler yalnız HTML referansı içindir.
