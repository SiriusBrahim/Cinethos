# Cinethos HTML → Android Native — Karşılaştırmalı Başlangıç Baseline

**Baseline tarihi:** 2026-12-05  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Android hedefi:** `ANDROID_NATIVE` — `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a`  
**Roadmap:** `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`  
**Kapsam:** Faz 0 kaynak envanteri ve statik karşılaştırma. Bu belge runtime parity onayı değildir.

## 1. Kanıt sınırı

- İki dalın gerçek HEAD ref'i GitHub Git Ref API üzerinden doğrulandı.
- HTML ve Android kaynak ağaçları recursive Git tree üzerinden listelendi.
- Aşağıdaki kaynak dosyalar doğrudan okundu: HTML module registry/IDs, modül bileşenleri ve dokuz daha önce eşlemesiz bildirilen istemci dosyası; Android navigation, Application, Room database/DAO/repository, Gradle ve Manifest.
- HTML veya Android uygulaması bu çalışma sırasında çalıştırılmadı. Birim, entegrasyon, UI, emulator veya gerçek cihaz testi bu baseline kapsamında çalıştırılmadı.
- GitHub commit status'ta her iki baseline commit'i için yalnızca Vercel context'i success olarak döndü. Bu, Android testlerinin çalıştığına dair kanıt değildir.
- Önceki parity raporunda yazan test sayıları tarihsel iddiadır; bu baseline'da yeniden çalıştırılmış test sonucu olarak kullanılmaz.

## 2. Dal ve kaynak ağacı özeti

| Ölçüm | HTML master | Android Native |
|---|---:|---:|
| Commit | `051a746068169f27ffad69e705b6c6e2ab81c59e` | `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a` |
| Recursive tree entry | 812 | 939 |
| Birincil çalışma alanı modülü | 7 | 4 üst seviye hedef |
| HTML/Android parity runtime testi | Bu çalışmada çalıştırılmadı | Bu çalışmada çalıştırılmadı |

HTML modül registry'sindeki yedi modül:
1. `home` — Ana Sayfa
2. `discover` — Keşfet
3. `list` — Kütüphanem
4. `taste-map` — Zevkim
5. `relationships` — İlişki Keşfi
6. `series` — Seriler ve Evrenler
7. `operations` — İşlem Merkezi

Android `TopLevelDestination` enum'unda dört hedef var:
1. `home`
2. `discover`
3. `library`
4. `profile`

Bu sayım yalnızca birincil modül/route sayımıdır. Arama, ayarlar, yedekleme ve detay gibi ikincil rotalar ayrıca vardır. Modül adlarının farklı olması tek başına hata değildir; eksik işlev eşlemesi Faz 0 FILE_MAP ve sonraki faz testleriyle belirlenecek.

## 3. İlk statik parity bulguları

| ID | Alan | HTML referansı | Android HEAD kanıtı | İlk durum |
|---|---|---|---|---|
| B0-01 | Ana modül kapsamı | Registry 7 çalışma alanı modülü tanımlıyor | TopLevelDestination 4 hedef tanımlıyor; taste-map, relationships, series, operations native top-level route değil | EKSİK / route eşlemesi yapılmalı |
| B0-02 | Gizli/ilgilenilmeyen tercih semantiği | HTML `ClientLibraryService.saveItem()` ve sunucu `LibraryService.addItem()` kütüphane kaydını/tombstone'u güncelliyor; preferences.hidden/disliked üzerinde yazma yapmıyor | Android `saveItem()` ve `setWatchStatus()` hidden/disliked anahtarlarını kaldırıyor | HTML ile davranış farkı doğrulandı; Faz 1/A2 düzeltme + differential fixture zorunlu |
| B0-03 | Silme atomikliği | HTML tombstone/effective-state sözleşmesi | `removeItem()` delete sonrası `updateSpecialKey()` çağırıyor; bu iki adım repository seviyesinde tek transaction değil | Faz 1 / A10 |
| B0-04 | Kaydetme atomikliği | HTML save/merge semantiği | `saveItem()` upsert ve özel tercih güncellemesini ayrı DAO çağrılarıyla yapıyor | Faz 1 / A10 |
| B0-05 | Room DB factory | Native tek DB örneği hedefi | `CinethosApplication` içinde doğrudan Room.databaseBuilder çağrısı; `CinethosDatabase.build(context)` merkezi factory yok | Faz 13 kabul maddesi |
| B0-06 | TMDB credential | Güvenli istemci/sunucu sınırı | Gradle TMDB_API_KEY ve TMDB_READ_TOKEN değerlerini BuildConfig alanlarına yazıyor; release minifyEnabled false | A9; obfuscation güvenlik çözümü sayılmaz |
| B0-07 | Auto Backup | Android platform yedekleme kararı | Manifest allowBackup=true; dataExtractionRules/fullBackupContent tanımı görünmüyor | A15; fiili cihaz kapsamı bilinmiyor |
| B0-08 | Legacy Android test kalıntısı | Native test ağacı | Eski com.getcapacitor.myapp ExampleUnitTest.java ve ExampleInstrumentedTest.java bulunuyor | A6 |
| B0-09 | Native test kapsamı | HTML'de geniş test/e2e seti var | Android test ağacında Room/repository/domain/UI test dosyaları var; bu baseline bunları çalıştırmadı | Test matrisinde ayrı ayrı yürütülecek |

## 4. Modül parity başlangıç durumu

| HTML modül | Android karşılığı | Başlangıç sınıfı | Not |
|---|---|---|---|
| Ana Sayfa | HomeScreen | YARIM | Native ekran var; HTML dashboard bölümleri/metrics fixture ile karşılaştırılmalı |
| Keşfet | DiscoverScreen | YARIM | Native katalog ekranı var; Sana Özel, filtre, aday havuzu ve dışlama davranışı parity testi ister |
| Kütüphanem | LibraryScreen | YARIM | Temel listeler mevcut; tercih/tombstone/duplicate davranışı Faz 1–2 test kapısı |
| Zevkim | Profil ekranındaki bazı özetler | EKSİK | HTML TasteMapSection, TasteMapView, ring lifecycle ve evidence ekranı için native eşdeğer ekran/iş mantığı görünmüyor |
| İlişki Keşfi | Görünür native modül/route yok | EKSİK | HTML graph, list, semantic/evidence davranışı native kaynakta yok |
| Seriler ve Evrenler | Görünür native modül/route yok | EKSİK | HTML evren/seri modülü native kaynakta yok |
| İşlem Merkezi | Görünür native modül/route yok | EKSİK | HTML background task queue ve operations UI native kaynakta yok |
| Profil/Ayarlar | ProfileScreen / SettingsScreen | YARIM | HTML'de profil ve ayarlar birincil çalışma alanı modülü değil; native ikincil ekran olarak var |

## 5. Öncelikli parity engelleri

1. Faz 1 başlamadan önce JSON v1–v4 web backup fixture'ları gerçek HTML codec çıktısından alınmalı; uydurma örnek kullanılmamalı.
2. Hidden/disliked, tombstone, duplicate ve aktif profil semantiği için aynı girdiyle HTML referans sonucu ve Android sonucu yan yana doğrulanmalı.
3. HTML kütüphane kaydetme/durum değiştirme akışında hidden/disliked tercihler ayrı profil tercihleri olarak kalıyor; Android bu anahtarları otomatik temizliyor. Android repository içindeki “Web ile aynı davranış” yorumu bu kaynak incelemesiyle doğrulanmıyor ve A2 kapsamında düzeltilmeli.
4. Öneri motoru parity'si yalnızca sınıf/dosya varlığıyla kabul edilmemeli; aynı aday havuzu ve profil fixture'ında feature values, score components, rank ve top-N overlap karşılaştırılmalı.
5. HTML Taste Map, Relationship Explorer, Series/Universe ve Operations modülleri için native karşılıkların yokluğu açıkça tutulmalı; profil özetini tam Zevk Haritası eşdeğeri sayma.
6. Server-only persistence/sync kodu otomatik olarak Android istemciye taşınmamalı. Yerel Room veri sahipliği ve gelecekteki bulut adaptörü ayrıştırılmalı.

## 6. Faz 0 tamamlanma durumu

- [x] HTML ve Android HEAD SHA doğrulandı.
- [x] HTML module registry ve Android top-level destination statik olarak karşılaştırıldı.
- [x] Kaynak ağaçları envanterlendi.
- [x] Önceki raporda belirtilen dokuz istemci dosyası yeniden bulundu ve sınıflandırıldı (FILE_MAP).
- [x] Android hedef dosyalarının gerçek varlığı tarandı (FILE_MAP).
- [ ] HTML referans fixture'ları çalıştırılarak üretildi.
- [ ] Android aynı fixture'ları çalıştırdı.
- [ ] Ekran görüntüleri ve cihaz davranış checklist'i tamamlandı.
- [ ] HTML ve Android test komutları çalıştırıldı; sonuçlar kaydedildi.

**Sonuç:** Faz 0 henüz TAMAMLANDI değildir. Statik kaynak envanteri ve başlangıç sınıflandırması tamamlandı; davranışsal baseline/fixture üretimi ve test yürütümü açık kaldı. Faz 1'e geçiş kapısı kapalıdır.

**Güncelleme (2026-12-05, Oturum 2):** Bu bölümdeki son üç açık madde kısmen kapandı — HTML referans fixture'ları gerçek fonksiyonlarla üretildi ve HTML birim testleri çalıştırıldı. Android fixture yürütümü ve ekran görüntüleri hâlâ açık. Kanıt ve güncel kapı durumu için §8'e bakın.

## 7. İlgili belgeler

- `docs/ANDROID_NATIVE_HTML_FILE_MAP.md`
- `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md`
- `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`
- `docs/ANDROID_NATIVE_HTML_REFERENCE_FUNCTIONS.md`
- `docs/ANDROID_NATIVE_PARITY_FIXTURES.md`
- `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md`

## 8. 2026-12-05 tamamlama oturumu — doğrulanmış ek kanıtlar

Bu bölüm önceki baseline SHA'larını değiştirmez; yalnızca yeni doğrulanmış kanıtları ekler. Android `6b85eaa` üzerinde **hiçbir uygulama kaynak kodu değiştirilmedi**.

### 8.1 Test ortamı

| Öğe | Değer |
|---|---|
| Node / npm | v24.22.1 / 11.19.1 |
| Bağımlılık kurulumu | `npm ci` (lockfile korundu) → başarılı |
| Birim test komutu | `npm test` → `node scripts/run-tests.mjs unit` (112 test dosyası) |
| Sonuç | 1085 test / 1083 pass / **2 fail** / 0 skipped / 0 todo, ~240 sn |
| Veri guard | `[data-guard] OK` — `data/` değişmedi |
| Playwright E2E | **Çalıştırılmadı** (tarayıcı/sunucu bu oturumda başlatılmadı) |
| Android Gradle testleri | **Çalıştırılmadı** (Android SDK/Gradle bu ortamda kurulu değil; kod değişmedi) |

### 8.2 Yeni bulgular

| ID | Alan | Kanıt | Durum |
|---|---|---|---|
| B0-10 | HTML tombstone/merge yarışı | `tests/f7-3-cloud-sync-retry.test.mjs:490` başarısız: "tur sürerken silinen kayıt geri gelmez" → `1 !== 0` | DOĞRULANDI (test çalıştırıldı). HTML master değiştirilmedi; Faz 1'de tombstone için P-004 referans alınacak |
| B0-11 | HTML payload test sözleşmesi | `tests/user-data-payload.test.mjs:18` başarısız: `TypeError: Cannot read properties of undefined (reading 'movie:88')` | DOĞRULANDI (test çalıştırıldı). Test/payload varsayımı tutarsız |
| B0-12 | Profil istatistiklerinin domain'de olmaması | `src/components/Stats.tsx` hesaplamayı UI `useMemo` içinde yapıyor; saf fonksiyon yok | KAYNAKTAN OKUNDU. Parity fixture'ı üretilemedi; Faz 7'de ayrıştırılmalı |
| B0-13 | İlişki grafiği için zorunlu girdi | `buildRelationshipGraph` relationships modunda `sourceKey` olmadan boş graf döndürüyor; encoding portu (`src/services/core-adapters.ts`) kayıtlı değilse hesaplama hata veriyor | DOĞRULANDI (çalıştırılarak). Android hedefi bu bağımlılığı açıkça kurmalı |

### 8.3 Üretilen referans fixture'lar

12 fixture, gerçek HTML fonksiyonları çalıştırılarak üretildi (`scripts/generate-parity-fixtures.ts`, 12/12 başarılı):

| Fixture | Kapsam |
|---|---|
| P-001 | Kütüphane + hidden/disliked etkin durum |
| P-002 | Media key film/dizi ayrımı |
| P-003 | **A2 referansı** — tercih korunumu |
| P-004 | Tombstone yaşam döngüsü |
| P-005 | Duplicate tespiti |
| P-006 | Çoklu profil izolasyonu |
| P-007 | Favori oyuncu normalizasyonu |
| P-008 | JSON v1–v4 + hata kapısı |
| P-009 | Sezon/bölüm ilerlemesi |
| P-010 | Öneri skoru bileşenleri |
| P-011 | Zevk metrikleri |
| P-012 | İlişki grafiği |

Ayrıntı ve sınırlar: `docs/ANDROID_NATIVE_PARITY_FIXTURES.md`. Ham dosyalar: `android/app/src/test/resources/parity/`.

### 8.4 A2 doğrulaması (HTML referans davranışı)

P-003 fixture'ı, gerçek `ClientLibraryService` üzerinde `saveItem` → `setItemStatus` → `rateItem` → `removeItem` zinciri çalıştırılarak üretildi. Sonuç: `preferences.hidden = ['movie:680']` ve `preferences.disliked = ['tv:1399']` **dört işlem boyunca değişmedi**; `removeItem` yalnızca tombstone yazdı. Android'de `saveItem`/`setWatchStatus` tercihleri temizlediği için fark **DOĞRULANDI** ve Faz 1 kapsamına bırakıldı.

### 8.5 Faz 0 kapı durumu (güncel)

- Tamamlanan: SHA kaydı, 7 modül eşlemesi, FILE_MAP, 9 istemci dosyası sınıflandırması, test altyapısı doğrulaması, 12 fixture, referans fonksiyon haritası, modül davranış checklist'i.
- Eksik: ekran görüntüleri, profile-metrics fixture'ı, tam top-N öneri sıralaması, HTML parity raporunun (`ANDROID_NATIVE_HTML_PARITY.md`) etiket düzeltmesi.
- **Karar: BEKLİYOR — Faz 1 kapısı kapalı.**

## 9. 2026-12-05 Oturum 3 — eksik referansların tamamlanması

Bu bölüm §8'in üzerine eklenir; önceki SHA'lar, bulgular ve kararlar değiştirilmemiştir. Android uygulama kaynak kodunda **hiçbir değişiklik yapılmadı** (`6b85eaa` çalışma ağacı).

### 9.1 İki başarısız HTML testinin kök nedeni (B0-14)

| Test | Hata | Kök neden |
|---|---|---|
| `tests/f7-3-cloud-sync-retry.test.mjs:490` | `1 !== 0` — silinen kayıt merge sonucunda geri geliyor | Test, tombstone'u `2026-11-03` sabit damgasıyla kurar. `normalizeDeletedKeys` 30 günden eski damgaları düşürür (`TOMBSTONE_RETENTION_DAYS = 30`). 2026-12-03'ten sonra damga normalizasyonda silinir; `deleted_keys` boşalır ve kayıt geri gelir. |
| `tests/user-data-payload.test.mjs:18` | `TypeError: Cannot read properties of undefined (reading 'movie:88')` | Aynı neden: aktif profilin `deletedKeys` girdisi `2026-11-02` sabittir; 2026-12-02'den sonra `normalizeDeletedKeys` onu düşürür, `deleted_keys` alanı hiç yazılmaz. |

**Kanıt:** Saat `2026-11-30T12:00:00Z` dondurulduğunda iki dosyanın 18 testi de geçti; `2026-12-01T18:00Z`'de user-data-payload 2/2 geçti. Bugünkü duvar saatiyle (2026-12-05) iki test de başarısız. Bu bir kod regresyonu değil, **zamana bağlı test kırılganlığıdır**.

**Master karşılaştırması:** `git diff 051a7460..HEAD` yalnızca `user-data-payload.test.mjs` içinde 1 satır fark gösterir (`625e590`, 2026-12-01: `movie:77` damgası `new Date()` yapıldı). `f7-3-cloud-sync-retry.test.mjs`, `document-normalize.ts` ve `server-sync.ts` master ile birebir aynıdır. Master'daki sabit `2026-11-01` damgası da bugün 30 günü aştığı için hata master'da da mevcuttur; `625e590` yalnızca ikinci damgayı düzeltmiş, `movie:88` damgasını bırakmıştır. Testler kapsam dışı olduğu için **değiştirilmedi/devre dışı bırakılmadı**.

### 9.2 Ekran görüntüleri (7 modül)

HTML uygulaması `npm run dev` ile yerel olarak çalıştırıldı (demo katalog modu, TMDB anahtarı yok). Headless Chromium (Playwright) ile 23 PNG üretildi; `docs/parity-reference/`. Masaüstü viewport 1280×900 (PNG 1016 px genişlik), mobil 390×844. Kütüphaneye 11 içerik gerçek UI aksiyonlarıyla eklendi. Ayrıntılı katalog ve "üretilmeyen görüntüler": `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` §9. **Açık tema, ≥840dp ve fontScale 1.3 görüntüleri üretilmedi.**

**Düzeltme (2026-12-05, dokümantasyon oturumu):** §9.2'deki "Masaüstü viewport 1280×900 (PNG 1016 px genişlik)" genellemesi tüm sete uymuyor. Gerçek ölçüler: 20 görüntü 1016 px genişlikte tam sayfa; `03-library-empty-1280.png` ve `04-taste-empty-1280.png` 1024×768; `04-taste-identity-error-1280.png` 1280×900 (viewport yakalaması). Görüntü dosyaları değiştirilmedi; düzeltilmiş standart `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` §9'dadır.

### 9.3 Profil metrikleri referansı (P-013)

`Stats` bileşeni `renderToStaticMarkup` ile sunucu tarafında render edildi; hesaplama yeniden yazılmadı. Render saati `2026-12-05T09:00:00.000Z` donduruldu ("bu yıl" sayacı `new Date()` kullanır). 12 sabit kayıtla 4 istatistik kartı ve Sinematik Zevk İmzası alanları kaydedildi: `3g 5sa`, `12`, `Dram (8)`, `2026 Seçkisi 9 yapım`; DNA: 2010'ler, Hibrit İzleyici %58 Film/%42 Dizi, Dengeli Değerlendirici 7.7/10.

### 9.4 Top-N öneri referansı (P-014)

Sabit 12 adaylı çevrimdışı havuzla `scoreRecommendationPool` + `selectRecommendationBatch` çalıştırıldı. 12 skor, `all`/`movie`/`tv` seçimleri, eşit puanlı üç aday (57), kayıtlı/gizlenen/ilgilenilmeyen/son-önerilen dışlaması kaydedildi. Canlı TMDB gerekmedi. **Yeni bulgu (B0-15):** `targetTotal=5` ile 9 içerik döndü — `targetTotal` dengeli seçimde sert üst sınır değildir (`targetTotalRespected: false`).

### 9.5 P-001…P-014 bütünlüğü

- 15 JSON dosyası (14 fixture + manifest) geçerli; manifest ile dosyalar birebir eşleşiyor; hata durumu 0.
- Üretici iki kez çalıştırıldı: **md5 farkı 0 (deterministik)**.
- **Düzeltme (B0-16):** P-011 daha önce yalnızca kanıt kütlesi > 0 olan metrikleri yazıyordu (1/35). Üretici artık tüm sözlüğü serileştiriyor; `metricCount` ile dizi uzunluğu **35 = 35**.

### 9.6 Yeni doğrulanmış bulgular

| ID | Alan | Kanıt | Durum |
|---|---|---|---|
| B0-14 | Zamana bağlı tombstone testleri | Saat dondurulduğunda geçiyor; duvar saatiyle 2 fail | DOĞRULANDI (çalıştırıldı). Kod regresyonu değil; HTML master'da da var |
| B0-15 | `targetTotal` sert üst sınır değil | 12 aday, `targetTotal=5` → 9 seçim (P-014) | DOĞRULANDI (gerçek fonksiyon). Android aynı davranışı kopyalamalı/belgelemeli |
| B0-16 | P-011 metrik kapsamı eksikti | Eski fixture 1/35 metrik; üretici düzeltildi, 35/35 | DOĞRULANDI (yeniden üretim) |
| B0-17 | "Sinema Kimliğim" sekmesi sunucu profili ister | Demo profilde "Profil bulunamadı"; Poster Duvarı çalışıyor | DOĞRULANDI (tarayıcıda). Ekran görüntüsü kayıtlı; hata durumu |

### 9.6b Baseline SHA uzlaşması (D-03)

İki farklı SHA farklı amaçlarla tutulur; biri diğerinin yerine geçmez:

| SHA | Nerede | Amaç |
|---|---|---|
| `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a` | Ana yol haritası | Android **kabul baseline**'ı: A1–A15 bulgularının çıkarıldığı kaynak ağacı |
| `de74412db0745811cd88c81a75e6c85ffaf870fb` | Parity test matrisi | Fixture/karşılaştırma **referans** commit'i: test matrisinin üretildiği an |
| `051a746068169f27ffad69e705b6c6e2ab81c59e` | Fixture `htmlRef` | HTML `master` referansı: beklenen değerleri üreten kod |

Kural: kabul kararı verilirken Android tarafı için ana yol haritasındaki baseline, beklenen davranış için HTML `master` `051a7460` esas alınır. Parity matrisindeki SHA yalnız test eşlemesi içindir.

### 9.7 Faz 0 kapı durumu (Oturum 3 sonu)

| Kriter | Durum |
|---|---|
| HTML/Android SHA | ✓ (`master 051a7460`, çalışma tabanı `6b85eaa`; Android kodu değişmedi) |
| 7 modül karşılaştırma haritası | ✓ |
| HTML referans fonksiyonları | ✓ (12 alan) |
| Kütüphane/veri fixture'ları | ✓ P-001…P-009 |
| JSON v1–v4 | ✓ P-008 |
| Profil metrikleri | ✓ P-013 (gerçek render) |
| Top-N öneri | ✓ P-014 (çevrimdışı havuz) |
| Modül ekran görüntüleri + checklist | ✓ 23 görüntü, §9 kataloğu; açık tema/840dp eksik ama belgeli |
| Test altyapısı + 2 hatanın niteliği | ✓ kök neden kanıtlandı (B0-14) |
| Fixture determinizmi/geçerliliği | ✓ 14/14, md5 farkı 0 |

**Karar: Faz 0 KABUL (2026-12-05, Oturum 3).** Zorunlu referanslar ve test kanıtı tamam. Açık kalanlar bloklayıcı değildir: ring lifecycle fixture'ı (Faz 8), açık tema/840dp görüntüleri (Faz 3/4), Android fixture tüketim testleri (Faz 1), `targetTotal` davranışının Android'de eşlenmesi (Faz 5). **Faz 1'e geçiş için kullanıcı onayı gerekir; bu oturumda Android kodu değiştirilmedi.**

## 10. 2026-12-05 Oturum 5 — A2 davranış eşitlemesi (doğrulanmış)

Bu bölüm §9'un üzerine eklenir; önceki bölümler ve SHA'lar değiştirilmemiştir. Bu oturumda Android uygulama kodunda **yalnızca A2 kapsamı** değişti.

### 10.1 Kapanan ve yeni bulgular

| ID | Önceki durum | Oturum 5 kanıtı | Güncel durum |
|---|---|---|---|
| B0-02 | Android `saveItem`/`setWatchStatus` hidden/disliked anahtarlarını kaldırıyordu | Kod: iki temizleme yolu kaldırıldı; test: `ParityP003Test` 2/2 pass, eski kodla 1 failure (`expected:<hidden> but was:<null>`) | **KAPANDI (A2)** — HTML davranışıyla eşleşiyor |
| B0-04 | `saveItem` upsert + özel tercih güncellemesi ayrı DAO çağrılarıyla | `saveItem` artık tek `dao.upsertSavedItems` yazımı yapıyor; `removeItem` hâlâ delete + `updateSpecialKey` | **KISMİ** — saveItem tarafı kapandı, silme tarafı A10'da |
| B0-18 (yeni) | — | `removeItem()` silme sonrası `updateSpecialKey(..., null)` çağırıyor; HTML `removeItem` yalnız tombstone yazıyor (P-003 `effectiveStateAfter.hiddenContent.hidden = true`) | **AÇIK** — A10 kapsamında değerlendirilmeli; A2'de değiştirilmedi |

### 10.2 Test kanıtı

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...ParityP003Test"` | **2 test / 2 pass** |
| Aynı test, eski A2 davranışı geçici olarak geri konarak (diferansiyel) | **1 failure**: `expected:<hidden> but was:<null>` (ParityP003Test.kt:59) |
| Düzeltme geri yüklendikten sonra aynı test | **2/2 pass** |
| `./gradlew :app:testDebugUnitTest` (tam unit paketi) | **118 test / 0 failure / 0 error / 8 skipped** |

Ortam: Temurin JDK 21.0.13, Android SDK platform 35 + build-tools 35.0.0, Gradle wrapper 8.11.1, Robolectric 4.14.1 (`sdk = 35`). Instrumented (`connectedDebugAndroidTest`) testler çalıştırılmadı (emülatör/cihaz yok).

## 11. 2026-12-05 Oturum 6 — A10 silme/tombstone atomikliği (doğrulanmış)

Bu bölüm §10'un üzerine eklenir; önceki bölümler, SHA'lar ve A2 değişiklikleri korunmuştur.

### 11.1 Kapanan ve yeni bulgular

| ID | Önceki durum | Oturum 6 kanıtı | Güncel durum |
|---|---|---|---|
| B0-03 | `removeItem()` delete sonrası ayrı `updateSpecialKey()` çağırıyor, tombstone yazmıyordu | `deleteSavedItemWithTombstone` (`@Transaction`) kaydı siler + tombstone yazar; tercihlere dokunmaz | **KAPANDI** (silme + tombstone tek transaction) |
| B0-04 | `saveItem`/`removeItem` çok adımlı yazım | `saveItem` tek upsert (A2); `removeItem` tek transaction | **KAPANDI** (kayıt yazımı tarafında) |
| B0-18 | `removeItem` hidden/disliked temizliyordu | Temizlik çağrısı kaldırıldı; P-003 silme testi tercihleri doğruluyor | **KAPANDI** |
| B0-19 (yeni) | — | `saveItem` yeniden eklemede mevcut tombstone'u çözmüyordu (HTML `deleted_keys` temizliği) | **KAPANDI** (Oturum 8): `upsertSavedItemAndClearTombstone` tek transaction'da yazar + yalnız o profil/anahtar tombstone'unu siler; `SaveItemTombstoneResolutionTest` 3/3 |
| B0-20 (yeni) | — | MERGE'de aynı profil+anahtar için gelen daha eski `deletedAt`, yerel daha yeni tombstone'u eziyordu; HTML `reconcileUserDataDocumentsLossless` en yeni damgayı korur | **KAPANDI** (Oturum 9): `applyBackupAtomically` MERGE dalı mevcut tombstone'larla karşılaştırıp en yeni damgayı yazıyor; `JsonBackupTombstoneParityTest` 7/7 |
| B0-21 (yeni) | — | Import, aynı profilde canlı kaydı olan `deleted_keys` girdisini de yazıyordu; HTML `normalizeProfile` bu girdiyi düşürür | **KAPANDI** (Oturum 9): `CinethosBackupCodec.decode` canlı `mediaType:mediaId` anahtarlı tombstone'ları atlıyor; iki test bunu doğruluyor |

### 11.2 Test kanıtı

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...ParityP003Test"` | **3 test / 3 pass** |
| Aynı test, eski silme davranışı geçici geri konarak (diferansiyel) | **1 failure**: `expected:<[movie:680]> but was:<[]>` |
| Düzeltme md5 ile geri yüklendikten sonra | **3/3 pass** |
| `./gradlew :app:testDebugUnitTest` (tam unit paketi) | **119 test / 0 failure / 0 error / 8 skipped** |

Instrumented testler çalıştırılmadı (emülatör/cihaz yok).

## 12. 2026-12-05 Oturum 7 — A10 rollback / hata enjeksiyonu kanıtı

Bu bölüm §11'in üzerine eklenir; önceki bulgular, SHA'lar ve kod değişiklikleri korunmuştur. Bu oturumda yalnızca test eklendi; üretim kodu değişmedi.

### 12.1 Rollback kanıtı

**Test:** `RemoveItemRollbackTest.tombstoneWriteFailureRollsBackDeleteAndKeepsPreferences`
(`android/app/src/test/java/app/cinethos/mobile/data/repository/RemoveItemRollbackTest.kt`)

**Hata enjeksiyonu (gerçek Room/SQLite):**
```sql
CREATE TRIGGER fail_tombstone_insert
BEFORE INSERT ON tombstones
WHEN NEW.profileId = :profileId AND NEW.mediaKey = 'movie:680'
BEGIN SELECT RAISE(ABORT, 'injected tombstone failure'); END;
```
Bu trigger, `removeItem` içindeki `deleteSavedItem` başarılı olduktan sonra `upsertTombstones` çağrısını abort ettirir. Üretim koduna test hook'u eklenmedi; mevcut `@Transaction` DAO metodu olduğu gibi kullanıldı.

| Kontrol | Beklenen | Gözlenen |
|---|---|---|
| `removeItem()` | hata/exception | ✅ exception yakalandı |
| Saved item (`movie:680`) | DB'de kalmalı | ✅ mevcut |
| Tombstone | oluşmamalı | ✅ boş |
| Hidden (`movie:680`) | değişmemeli | ✅ `hidden` |
| Disliked (`tv:1399`) | değişmemeli | ✅ `disliked` |
| Tüm preferences JSON | değişmemeli | ✅ birebir aynı |
| Aynı profilde `tv:680` | etkilenmemeli | ✅ mevcut |
| Diğer profil `movie:680` | etkilenmemeli | ✅ mevcut |
| Trigger kaldırıldıktan sonra `removeItem` | başarılı + tek tombstone | ✅ kayıt silindi, `movie:680` tombstone yazıldı |

**Diferansiyel kanıt (transaction'ın gerçekten gerekli olduğu):** `CinethosDao.deleteSavedItemWithTombstone` üzerindeki `@Transaction` geçici kaldırıldığında aynı test **1 failure** verdi: `AssertionError: Transaction geri alınmadı: saved item silinmiş` (RemoveItemRollbackTest.kt:99). Dosya md5 ile birebir geri yüklendi.

### 12.2 Test sonuçları

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...RemoveItemRollbackTest"` | **BUILD SUCCESSFUL — 1 test / 0 failure** |
| Aynı test, `@Transaction` kaldırılmış (diferansiyel) | **BUILD FAILED — 1 failure** (`saved item silinmiş`) |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 120 test / 0 failure / 0 error / 8 skipped** |

Sınıf bazında: `RemoveItemRollbackTest` 1/1, `ParityP003Test` 3/3, `CinethosLocalRepositoryTest` 4/4, `CatalogLibraryChainTest` 6/6. Instrumented testler çalıştırılmadı (emülatör/cihaz yok).

## 13. 2026-12-05 Oturum 8 — B0-19 yeniden eklemede tombstone çözme (doğrulanmış)

### 13.1 HTML referansı

| Katman | Davranış |
|---|---|
| `src/modules/library/service.ts` `addItem` | `profile.deleted_keys = this.withoutTombstone(profile.deleted_keys, input.mediaKey)` — kayıt yazılırken o anahtarın tombstone'u kaldırılır |
| `src/hooks/useLibraryController.ts` `handleSave` | `deletedKeysRef.current[itemKey]` varsa `deletedKeys` kopyasından silinir (`itemKey = makeMediaKey(mediaType, id)`) |
| `src/modules/library/client-service.ts` `saveItem` | Tombstone yazmaz; temizlik çağıran katmanda yapılır. Anahtar `tür:id`, kapsam profildir |

### 13.2 Android uygulaması (üretim kodu)

- `CinethosDao.upsertSavedItemAndClearTombstone(item, tombstoneMediaKey)` — `@Transaction`; `upsertSavedItems` + `deleteTombstone(item.profileId, tombstoneMediaKey)`.
- `CinethosDao.deleteTombstone(profileId, mediaKey): Int` — `DELETE FROM tombstones WHERE profileId = ? AND mediaKey = ?`.
- `CinethosLocalRepository.saveItem` artık `dao.upsertSavedItems(listOf(saved))` yerine bu metodu çağırır; anahtar `mediaKey(mediaType, mediaId)` (gelen içerik anahtarı, HTML ile aynı).
- Şema/migration değişmedi; `removeItem` (A10) aynen korundu.

### 13.3 Test kanıtı

**Test:** `SaveItemTombstoneResolutionTest` — 3 test, gerçek Room in-memory DB.

| Test | Doğruladığı |
|---|---|
| `resavingDeletedItemClearsOnlyItsOwnTombstone` | Sil→yeniden ekle sonrası `movie:680` tombstone'u gider; `movie:99`, aynı ID'li `tv:680` ve diğer profilin `movie:680` tombstone'u kalır |
| `repeatedRemoveAndResaveStaysConsistent` | 3 döngü sil/ekle: her silmede tek tombstone, her eklemede tombstone yok; `tv:680` hiç etkilenmez; olmayan kaydı silmek tombstone üretmez |
| `savingItemWithoutTombstoneTouchesNoTombstones` | Tombstone'suz yeni kayıt mevcut `movie:99` tombstone'una dokunmaz |

**Diferansiyel:** repository çağrısı eski `dao.upsertSavedItems(listOf(saved))` satırına döndürüldüğünde 2 test kırıldı:
`Yalnız ilgili tombstone çözülmeli expected:<[movie:99, tv:680]> but was:<[movie:99, tv:680, movie:680]>` ve `Yeniden ekleme sonrası tombstone kalmamalı expected:<[]> but was:<[movie:680]>`. Dosya md5 ile birebir geri yüklendi.

**Sonuçlar:** yeni sınıf **3/3 pass**; tam paket **123 test / 0 failure / 0 error / 8 skipped**. Instrumented test çalıştırılmadı (emülatör/cihaz yok).

## 14. 2026-12-05 Oturum 9 — A10 JSON export/import + MERGE/REPLACE_ALL tombstone koruma (doğrulanmış)

### 14.1 HTML referansı

| Katman | Davranış |
|---|---|
| `useProfileBackupCoordinator.handleExportBackup` → `buildLocalBackupDocument` | Tombstone'lar profil bazlı `deleted_keys` nesnesi olarak yazılır; anahtar `tür:id`, değer `deletedAt`. Alan boşsa yazılmaz |
| `document-normalize.normalizeProfile` | Geçersiz/boş damgalı girdiler atılır; **aynı profilde canlı kaydı olan** `deleted_keys` girdisi düşürülür (kayıt ve tombstone aynı anda yaşamaz) |
| `normalizeDeletedKeys` | 30 günden eski damgalar düşürülür (`TOMBSTONE_RETENTION_DAYS = 30`, B0-14); damga ISO'ya normalize edilir |
| `user-data-merge.reconcileUserDataDocumentsLossless` (MERGE) | Tombstone kümeleri birleştirilir; aynı anahtar için **en yeni** `deletedAt` korunur. Yedekte olmayan profiller, kayıtlar ve tombstone'lar silinmez |
| `applyBackupDocument` `overwrite` (tam belge REPLACE_ALL) | `nextProfiles = backupProfiles`; tombstone'lar yalnız yedekten gelir; yerel tombstone'lar ve yedekte olmayan profiller kalkar |
| Eski tek profil yedeği + `overwrite` | Yalnız aktif profil değişir; diğer profiller korunur |

### 14.2 Android uygulaması

- `CinethosBackupCodec.decode`: `deleted_keys` → profil kapsamlı `TombstoneEntity`, `MAX_TOMBSTONES` sınırıyla. **Yeni:** aynı profilde canlı kaydı olan anahtarın tombstone'u atlanır (HTML `normalizeProfile`).
- `CinethosBackupCodec.encode`: `deleted_keys` yalnız doluysa yazılır; anahtar `mediaKey`, değer `deletedAt`.
- `CinethosDao.applyBackupAtomically`: REPLACE_ALL tombstone tablosunu temizleyip yedektekileri ekler; MERGE upsert eder. **Yeni:** MERGE'de aynı `(profileId, mediaKey)` için en yeni `deletedAt` korunur (`isOlderIso` + `IsoTime.parseIso`).
- `CinethosBackupRepository.exportJson`: tek okuma transaction'ında profil başına kayıt/favori oyuncu/tombstone toplar.
- Şema ve migration değişmedi; B0-19 ve A10 rollback kodu korundu; yeni repository/mimari katman eklenmedi.

### 14.3 Test kanıtı

`JsonBackupTombstoneParityTest` — 7 test, gerçek Room in-memory DB, Robolectric sdk 35.

| Test | Doğruladığı |
|---|---|
| `exportImportRoundTripPreservesTombstonesPerProfile` | İki profilli DB → export → temiz DB'ye import: tombstone'lar profil + `mediaType:mediaId` + `deletedAt` birebir; boş `deleted_keys` yazılmıyor; export→import→export profil gövdeleri değişmiyor |
| `p008FixtureTombstonesDecodeAndImportWithProfileIsolation` | P-008 v3/v4 `deleted_keys` (`movie:603`) decode ve REPLACE_ALL import; `PROFILE-B`'ye sızmıyor; aktif profil yedekten geliyor |
| `mergeKeepsLocalTombstonesAndAddsIncomingOnes` | MERGE yerel `movie:900`/`tv:680` tombstone'larını korur, yeni `movie:603`'ü ekler, aynı anahtarda en yeni damgayı tutar; `PROFILE-B`/`PROFILE-C` izolasyonu; tombstone çoğalmıyor |
| `replaceAllRestoresBackupTombstonesAndDropsLocalOnes` | REPLACE_ALL yedekteki tombstone'ları eksiksiz getirir, yerel `movie:900`/`tv:550`'yi ve yedekte olmayan profili kaldırır; aynı anahtarın iki profildeki farklı damgası korunur |
| `tombstoneForLiveItemIsDroppedLikeHtmlNormalization` | Canlı `movie:603` kaydı varken aynı anahtarlı tombstone düşürülür; `tv:603` kalır |
| `mergeFailureWhileWritingTombstoneRollsBackEveryBackupTable` | `tombstones` INSERT'i gerçek SQLite trigger ile ABORT → MERGE'ün yazdığı yeni profil/kayıt yok; yerel kayıt ve tombstone aynı |
| `replaceAllFailureWhileWritingTombstoneRestoresPreviousDatabase` | Aynı enjeksiyon REPLACE_ALL'da → silinen profiller, kayıtlar, tombstone'lar ve aktif profil geri geliyor; yedekteki kayıt kısmen kalmıyor |

Diferansiyel (düzeltmeler geri alınmış hâlde aynı testler):

- `MERGE'de aynı anahtar için en yeni deletedAt korunmalı expected:<{movie:900=2026-12-01T10:00:00.000Z, tv:680=2026-12-04T10:00:00.000Z, movie:603=2026-11-20T10:00:00.000Z}> but was:<{movie:603=2026-11-20T10:00:00.000Z, tv:680=2026-11-20T10:00:00.000Z, movie:900=2026-12-01T10:00:00.000Z}>`
- `Canlı kaydın tombstone'u düşürülmeli expected:<{tv:603=2026-11-22T10:00:00.000Z}> but was:<{movie:603=2026-11-20T10:00:00.000Z, tv:603=2026-11-22T10:00:00.000Z}>`

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...JsonBackupTombstoneParityTest"` | **BUILD SUCCESSFUL — 7/7** |
| Aynı sınıf, iki düzeltme geri alınmış (diferansiyel) | **BUILD FAILED — 2 failure** (yukarıdaki mesajlar) |
| `./gradlew :app:testDebugUnitTest` (9 ilgili sınıf: ParityP003, RemoveItemRollback, SaveItemTombstoneResolution, CinethosLocalRepository, CatalogLibraryChain, CinethosBackupRepository, RealWebBackupImport, JsonBackupService, BackupStartup) | **BUILD SUCCESSFUL** |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 130 test / 0 failure / 0 error / 8 skipped** |

Ortam: Temurin JDK 21, Android SDK platform 35, Gradle wrapper, Robolectric 4.14.1 (`sdk = 35`). Instrumented (`connectedDebugAndroidTest`) testler çalıştırılmadı (emülatör/cihaz yok).

### 14.4 Davranış farkları ve açık maddeler

- **30 günlük tombstone penceresi uygulanmıyor.** HTML `normalizeDeletedKeys`, içe aktarma sırasında 30 günden eski damgaları düşürür (B0-14). Android damgayı olduğu gibi korur; bir yedeğin tombstone'unu sessizce silmemek için bu davranış bilinçli olarak kopyalanmadı. Fark burada kayıtlıdır.
- **Çapraz kaynak çakışması (yerel canlı kayıt ↔ yedek tombstone veya tersi):** Oturum 10'da etkin damga kuralının **veri kaybı riski taşımayan yarısı** uygulandı ve test edildi (bkz. §15). Yedekteki daha yeni tombstone'un yerel canlı kaydı silmesi (HTML `updatedItems++`) hâlâ uygulanmıyor; ürün kararı bekliyor.
- **Eski tek profil yedeği + REPLACE_ALL:** HTML yalnız aktif profili değiştirir, diğer profilleri korur; Android `applyBackupAtomically` tüm profilleri siler. Kaynaktan okundu; bu oturumda test edilmedi ve değiştirilmedi (tombstone kapsamı dışında).

## 15. 2026-12-05 Oturum 10 — Faz 1 bütünleşik veri sözleşmesi (doğrulanmış)

### 15.1 Bulunan ve düzeltilen sözleşme farkları

| # | Fark | HTML referansı | Android (önce) | Düzeltme | Kanıt |
|---|---|---|---|---|---|
| 1 | `schemaVersion` varsayılanı | `normalizeDataDocument`: `raw.schemaVersion \|\| raw.version` | `schemaVersion` yoksa sabit `CURRENT_SCHEMA_VERSION = 3` | Belge sürümü kullanılır (v1→1, v2→2, v3→3, v4→4) | `p008EveryVersionProducesTheWebEffectiveLibraryState` (v1/v2 schemaVersion) |
| 2 | Eski anahtar biçimi | `parseMediaKey`/`canonicalizeMediaKeyList`: `movie-603` → `movie:603`; `normalizePreferences` geçersizleri düşürür, son 500'ü tutar | `deleted_keys` yalnız iki nokta kabul ediyordu; preferences ham saklanıyordu (etkin durum hyphensiz anahtarı görmüyordu) | `domain/library/MediaKeys.kt` ile tombstone + `disliked`/`hidden` kanonikleştirme; diğer tercih alanları aynen korunur | `customIdsAndLegacyHyphenKeysAreCanonicalized` |
| 3 | Export'un zorunlu alanları | Web `SavedItem` nesnesi normalize edilmiş alanlarla yazılır | Payload'da `media_type`/`status` yoksa export okunamayan kayıt üretiyordu; önizleme ham payload string'i karşılaştırıyordu | `encodeSavedItem` id/media_type/title/status/rating/updatedAt'i Room kolonlarından tamamlar; önizleme kanonik JSON ile karşılaştırır | `deleteThenReAddThenExportImportChainKeepsOneRecordAndNoStaleTombstone`; `JsonBackupServiceTest` 5/5 |

**Diferansiyel:** Üç düzeltme geri alındığında `Phase1DataContractTest` 2 failure verdi (`customIdsAndLegacyHyphenKeysAreCanonicalized`, `p008EveryVersionProducesTheWebEffectiveLibraryState`); `CinethosBackupCodec.kt` md5 `1e050de6c2b7975ab50c900b01e25852` ile birebir geri yüklendi.

### 15.2 Çapraz kaynak canlı kayıt ↔ tombstone çakışması (kısmi parity)

Web `reconcileUserDataDocumentsLossless` etkin damgayı (`status_changed_at`/`rating_changed_at`/`updatedAt`/`completedAt`/`watchedAt`/`addedAt`) tombstone `deletedAt` ile karşılaştırır. Android MERGE'de uygulanan güvenli yarı:

- Gelen canlı kayıt yerel tombstone'dan **eskiyse yazılmaz** → silinen içerik eski yedekle canlanmaz.
- Gelen canlı kayıt tombstone'dan **yeniyse** yazılır ve tombstone çözülür.
- Gelen tombstone, yereldeki canlı kayıttan **eskiyse yazılmaz** (yerel kayıt korunur).
- Kanıt: `mergeResolvesLiveRecordAndTombstoneConflictsByEffectiveTimestamp`.

Uygulanmayan yarı: gelen tombstone yerel canlı kayıttan **yeniyse** HTML kaydı düşürür; Android veri kaybı riski nedeniyle yerel kaydı silmez ve tombstone'u da yazmaz. Bu fark ürün kararı bekler.

### 15.3 Duplicate merge (Faz 1/F)

- `domain/library/DuplicateDetector.kt`: web `normalizeWorkTitle`, bigram benzerliği, `areDistinctSeriesParts`, `detectDuplicateSavedItems` eşikleri (0.94 / 0.82+0.65 / aynı yıl 0.72+0.84) ve `mergeDuplicateSavedPair` portu.
- Native sinyal vektörü: web'in dense encoding'i yerine `genre_ids` + `cast` adları kullanılır; metadata yoksa `encSim = 0` (web `hasInformativeEncoding` ile aynı kapı).
- `CinethosDao.mergeDuplicateItems` tek `@Transaction`: düşen kayıt silinir, anahtarı tombstone'lanır, kalan kaydın tombstone'u çözülür. Düşen kayıt yoksa hiç yazmaz.
- UI: `LibraryScreen` paneli kaynak/hedef başlık-kimlik-durum ve gerekçeyi gösterir; "Birleştir" onay diyaloğu açar (korunacak/kaldırılacak kayıt + korunan alanlar), "Vazgeç" ve "Yoksay" hiçbir veri yazmaz.
- Kanıt: `DuplicateMergeTest` 7/7 (önizleme yazmıyor, seri parçaları/farklı tür/farklı profil çift değil, puan-durum-sezon-tarih-custom alan korunuyor, tombstone'lar doğru, tekrar birleştirme idempotent, gerçek SQLite trigger hatasında iki kayıt da geri geliyor).

### 15.4 Faz 1 test özeti

| Koşum | Sonuç |
|---|---|
| `Phase1DataContractTest` | **16/16 PASSED** |
| `DuplicateMergeTest` | **7/7 PASSED** |
| A2/A10/B0-19/B0-21 sınıfları (`ParityP003Test`, `JsonBackupTombstoneParityTest`, `RemoveItemRollbackTest`, `SaveItemTombstoneResolutionTest`) | **PASSED** |
| JSON/Room sınıfları (`CinethosBackupRepositoryTest`, `RealWebBackupImportTest`, `JsonBackupServiceTest`, `BackupStartupTest`) | **PASSED** |
| Tam Android unit paketi | **153 test / 0 failure / 0 error / 8 skipped** |
| HTML `npm test` (salt okunur) | **1085 test / 1083 pass / 2 fail / 0 skipped** (B0-10/B0-11 zaman bağımlı; baseline ile aynı) |
| `connectedDebugAndroidTest` | **NOT RUN** — emülatör/cihaz yok |

### 15.5 Kalan açık maddeler

- HTML'in yeni tombstone ile yerel kaydı silme dalı (15.2) — ürün kararı.
- 30 günlük tombstone budaması (§14.4) bilinçli olarak uygulanmıyor.
- Eski tek profil yedeği + REPLACE_ALL'da diğer profillerin korunması (§14.4) açık.
- Duplicate merge'de web'in tam dense encoding kosinüsü yerine genre/cast sinyali kullanılıyor; skor nedeni kullanıcıya aynı biçimde gösterilir, ancak eşik sınırındaki çiftlerde sonuç farklı olabilir.

## 16. 2026-12-05 Oturum 11 — Faz 1 son kabul: üç açık konu (doğrulanmış)

### 16.1 Canlı kayıt ↔ daha yeni tombstone (MERGE)

| Durum | HTML | Android (önce) | Android (sonra) |
|---|---|---|---|
| Yerel canlı kayıt + yedekte **daha yeni** tombstone | Kayıt düşürülür, tombstone kalır (`updatedItems++`) | Yerel kayıt korunur ama tombstone da yazılır; çakışma görünmez | Yerel kayıt **korunur**, tombstone **yazılmaz**, çakışma önizleme/sonuçta listelenir |
| Yerel canlı kayıt + yedekte **daha eski** tombstone | Kayıt korunur, tombstone yok sayılır | Tombstone yazılmaz | Aynı; çakışma üretilmez |
| Yerel tombstone + yedekte daha yeni canlı kayıt | Kayıt canlanır, tombstone çözülür | Aynı (Önceki oturum) | Aynı |
| Yerel tombstone + yedekte daha eski canlı kayıt | Kayıt yazılmaz | Aynı | Aynı |

- Uygulama: `JsonBackupService.LiveTombstoneConflict`; `inspect` (yalnız MERGE) ve `import` sonucu aynı listeyi döndürür. Gateway bunu `BackupPreview.conflicts` / `BackupOutcome.conflictCount` olarak UI'ya taşır; `BackupScreen` çakışma sayısını ve ilk 5 kaydı (profil · anahtar · yerel damga · yedek silme damgası) gösterir.
- Karar: veri kaybı riski taşıyan HTML dalı otomatik uygulanmaz; kullanıcıya açıkça gösterilir. Profil + `mediaType:mediaId` izolasyonu korunur.
- Kanıt: `Phase1DataContractTest.mergeReportsNewerTombstoneConflictWithoutDeletingOrApplying`, `mergeAppliesOlderTombstoneWhenLocalRecordIsNewerAndShowsNoConflict`, `replaceAllPreviewDoesNotReportMergeConflicts`; `RealWebBackupImportTest.previewSurfacesLiveTombstoneConflictBeforeMergeAndKeepsTheRecord`.

### 16.2 Eski tek profilli yedek + REPLACE_ALL

- HTML `applyBackupDocument` (`overwrite`): düz/eski tek profilli belge yalnız ilgili profili değiştirir; diğer profiller korunur. Tam çok profilli belge `nextProfiles = backupProfiles` ile diğerlerini kaldırır.
- Android: `CinethosBackupCodec.DecodedBackup.fullDocument` eklendi (`profiles` dizisi var mı). `CinethosBackupRepository.importJson` REPLACE_ALL + `!fullDocument` için `CinethosDao.applyLegacyBackupAtomically` çağırır: yalnız yedekteki profil kimliklerinin `saved_items`, `favorite_actors`, `tombstones` satırları silinir, profil upsert edilir, yedek verisi eklenir; diğer profiller ve global CinemaKunye korunur. v4/tam belge eski `applyBackupAtomically(REPLACE_ALL)` yolunu kullanır.
- Aktif profil: yedekten gelen aktif profil Room metadata + SharedPreferences'a yazılır; diğer profiller silinmediği için kullanıcı verisi kaybolmaz.
- Kanıt: `legacySingleProfileReplaceAllOnlyReplacesTheBackupsProfile` (B profili kayıt/favori/tombstone/tercih korunuyor), `v4FullDocumentReplaceAllStillDropsProfilesAbsentFromTheBackup`, güncellenmiş `RealWebBackupImportTest.replaceAllAdoptsBackupDataAndSynchronisesTheActiveProfile`.

### 16.3 Duplicate merge kullanıcı akışı

- `LibraryScreen` paneli: olası çiftler, kaynak/hedef başlık + kimlik + durum, benzerlik gerekçesi; "Birleştir" ve "Yoksay".
- `CinethosApp` onay diyaloğu: korunacak/kaldırılacak kayıt ve korunan alanlar (puan, en yüksek durum, sezon ilerlemesi, tarihler, özel alanlar); "Vazgeç" yazmaz, "Yoksay" yalnız paneli gizler.
- UI doğrulaması: `DuplicateMergeUiTest` 4 test — panel içeriği, vazgeç/yoksay sonrası DB değişmemesi, onay sonrası tek kayıt, tür/profil izolasyonu. **Bu testler Robolectric + Compose'dur; fiziksel cihaz/emülatör değildir.** Ortamda `adb`, emülatör ve system image bulunmadığı için cihaz testi ve ekran görüntüsü **NOT RUN**.
- Hata rollback'i gerçek SQLite trigger ile `DuplicateMergeTest.databaseFailureDuringMergeRollsBackBothRecords` testinde kanıtlıdır (UI değil, veri katmanı).

### 16.4 Test ve doğrulama özeti

| Koşum | Sonuç |
|---|---|
| `Phase1DataContractTest` | **21/21 PASSED** |
| `DuplicateMergeTest` | **7/7 PASSED** |
| `DuplicateMergeUiTest` (Robolectric Compose) | **4/4 PASSED** |
| `RealWebBackupImportTest` | **12/12 PASSED** |
| Diğer A2/A10/B0/JSON/Room sınıfları | **PASSED** |
| Tam Android unit paketi | **163 test / 0 failure / 0 error / 8 skipped** |
| HTML `npm test` (salt okunur) | **1085 / 1083 pass / 2 fail / 0 skipped** — baseline ile aynı |
| `connectedDebugAndroidTest` | **NOT RUN** — adb/emülatör/system image yok |

Diferansiyel: DAO tombstone filtresi, çakışma raporlaması ve legacy scoped REPLACE_ALL eski davranışa döndürüldüğünde **4 failure** (`RealWebBackupImportTest.replaceAll…`, `previewSurfaces…`, `Phase1DataContractTest.mergeReports…`, `legacySingleProfile…`); dosyalar md5 ile birebir geri yüklendi (`CinethosDao.kt 6fc8ad40…`, `JsonBackupService.kt 441b7486…`, `CinethosBackupRepository.kt 2ecf86c0…`).

### 16.5 Kalan parity farkları

- Yeni tombstone'un yerel canlı kaydı silmesi bilinçli olarak uygulanmıyor; çakışma gösterilip veri korunuyor (16.1).
- 30 günlük tombstone budaması uygulanmıyor (§14.4).
- Duplicate merge'de tam dense encoding yerine genre/cast sinyali kullanılıyor (§15.5).
- Duplicate merge UI'ın fiziksel cihaz/emülatör görsel doğrulaması yapılmadı.


## 17. Faz 1 GitHub aktarımı ve CI kanıtı — 2026-12-06

- `ANDROID_NATIVE` remote HEAD: `9330805537281588bb26e806362e5699ade6e861` (önceki `6b85eaa` üzerine 3 commit, fast-forward).
- Aktarım commit'leri: `37249a92c839f4298b11bd4217963343e3af6480`, `81434166d9a04638cf7fac0ed96ad03a538eb807`, `9330805537281588bb26e806362e5699ade6e861`.
- GitHub Actions `Cinethos Native Android APK`: push ve PR #71 koşuları başarılı; APK üretimi, Room schema kontrolü, `:app:testDebugUnitTest` ve canlı TMDB testi başarılı.
- `Cinethos CI` ve `Maintenance Analysis`, aynı iki HTML/Node testi yüzünden başarısız: `tests/f7-3-cloud-sync-retry.test.mjs:490` ve `tests/user-data-payload.test.mjs:18`. CI loglarında Node paketi 1085 test / 1083 pass / 2 fail. Lint/typecheck, privacy/secret gate ve Playwright E2E başarılı.
- HTML uygulama ve test kaynakları bu Faz 1 aktarımında değiştirilmedi. Bu iki test mevcut HTML baseline hatası olarak izlenir; Android CI başarısına dahil edilmez.
- `master` HEAD `051a746068169f27ffad69e705b6c6e2ab81c59e` olarak kaldı. PR #71 açık/draft ve merge edilmedi.
- Duplicate merge fiziksel cihaz/emülatörde doğrulanmadı; yalnız Robolectric + Compose UI testleri çalıştı.


## 18. HTML CI tarih-bağımlı test hatalarının giderilmesi — 2026-12-06

Önceki §17'de izlenen iki Node.js testi, üretim kodundaki bir hata nedeniyle değil, 30 günlük tombstone saklama penceresinden daha eski sabit test tarihleri nedeniyle başarısız oluyordu. `tests/f7-3-cloud-sync-retry.test.mjs` ve `tests/user-data-payload.test.mjs` fixture tarihleri çalışma anına göre 60 saniye önce üretilecek şekilde değiştirildi. Üretim tombstone saklama davranışı değiştirilmedi. Düzeltme commitleri: `f67a448836a686323e8ef0e89ad600b48d9f41b2`, `39e06f3c6d0e38b6ca0a2393b77b259e805e024e`. GitHub Actions doğrulaması henüz bekleniyor.


## 19. Faz 2 — kütüphane, arama ve kart etkileşimi (2026-12-06)

Bu bölüm Faz 2 uygulamasının kanıtını ve kalan farkları kaydeder. Baseline'ın önceki SHA'ları ve Faz 1 kanıtı değişmedi.

### 19.1 Kaynak karşılaştırması

| Alan | HTML referansı | Android (Faz 2 sonrası) | Durum |
|---|---|---|---|
| Etkin durum önceliği | `core/item-effective-state.ts`: disliked > hidden > saved > available | `domain/library/EffectiveItemState.kt` aynı tablo | EŞİT (testli) |
| Gizle / ilgilenmeme bağımsızlığı | `handleToggleHide` ve `handleToggleDislike` yalnız kendi listesini değiştirir | `setSpecialStatus` yalnız kendi listesini değiştirir, `null` ikisini temizler | EŞİT |
| İzleme durumu ↔ tercihler | `setItemStatus` tercihlere dokunmaz | `setWatchStatus` tercihlere dokunmaz | EŞİT (testli) |
| Liste sayaçları | `app/list-counts.ts` | `libraryListCounts` | EŞİT |
| Yaklaşanlar | `resolveAirDate` (`next_air_date` dahil) | `release_date` / `first_air_date` | KISMİ — payload'da `next_air_date` yoksa eksik |
| Arama birleştirme | `MediaGrid` + `saved-index`: tür+id, sonra id, sonra normalize başlık+tür | `SearchMerger` + `LibraryIndex`: aynı sıra | EŞİT (kütüphane kopyası uzak listede gizlenir) |
| Arama dışlama | Gizlenen/ilgilenilmeyen yalnız keşfet/öneride dışlanır | Aynı; aramada satır durum etiketiyle görünür | EŞİT |
| Kart verisi | tür, yıl, kişisel puan, TMDB puanı, türler, runtime, dizi ilerlemesi, uyum | tür, yıl, kişisel puan, TMDB puanı, türler, runtime, dizi ilerlemesi, uyum | EŞİT; seri/geri sayım/halka rozetleri Faz 3/4 |
| Hızlı liste aksiyonları | kart üstünde izlenecek/izliyorum/izlendi/ilgilenmiyorum | tek hızlı aksiyon + tüm durumlar için bottom sheet | KISMİ — davranış aynı, kart üstü dört ayrı düğme yok |
| Çoklu seçim / toplu işlem | **yok** (kaynak taraması) | eklenmedi | N/A |
| Özel içerik | `AddCustomModal` (ekleme) | `CustomItemForm` + dialog (ekleme ve **düzenleme**), kaldırma mevcut akışta | EŞİT + düzenleme native ek |
| Hata rollback | `commitSavedItem` yalnız başarılı normalize sonrası yazar; UI tek hattan güncellenir | `OptimisticLibraryEdits`: anında katman, hata→geri alma, anahtar başına sıra | EŞİT (native optimistic katman) |

### 19.2 Doğrulanan testler

| Koşum | Sonuç |
|---|---|
| `EffectiveItemStateTest` | 5/5 PASSED |
| `SearchMergeTest` | 7/7 PASSED |
| `OptimisticLibraryEditsTest` | 6/6 PASSED |
| `CustomItemDraftTest` | 6/6 PASSED |
| `LibraryParityUiTest` (Robolectric + Compose) | 5/5 PASSED |
| `RealWorldScenarioTest` (Room) | 5/5 PASSED |
| `CinethosLocalRepositoryTest` (yeni 3 dahil) | PASSED |
| Tam Android unit paketi | **199 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **NOT RUN** — adb/emülatör/system image yok |

8 skipped yalnız `TmdbLiveIntegrationTest`'tir (yerelde TMDB anahtarı yok; CI'da anahtar varsa çalışır).

### 19.3 Kalan parity farkları ve riskler

1. Kütüphanede olmayan bir içeriği gizle/ilgilenmiyorum işaretlemek Android'de bir satır oluşturur (web yalnız tercih + ayrı `cinetrack_disliked_cache` yazar). Satır izleme listelerinde görünmez; veri kaybı yoktur, depolama biçimi farklıdır.
2. Çift yönlü tercih (aynı anahtar hem hidden hem disliked) veri katmanında korunur ve öncelik ilgilenmemedir; tek `specialStatus` alanı nedeniyle kart yalnız etkin etiketi gösterir.
3. Kart üzerinde HTML'in dört ayrı hızlı durum düğmesi yok; aynı işlemler bottom sheet'ten yapılır.
4. Seri rozeti, yayın geri sayımı, zevk halkası ve stale/demo etiketleri Faz 3/4 kapsamındadır.
5. Fiziksel cihaz/emülatör görsel doğrulaması yapılmadı; Compose testleri Robolectric üzerindedir.


## 20. Faz 2 denetim düzeltmesi
- Optimistic UI anahtarları profil kapsamlı `profileId::mediaKey` biçimine alındı.
- Coroutine iptali geçici katmanı temizler ve `CancellationException` yeniden fırlatılır; normal hata callback'i çağrılmaz.
- Profil izolasyonu ve iptal zamanlamaları için regresyon testleri eklendi. Test/CI kanıtı bu düzeltme commit'inin Actions sonuçlarıyla tamamlanacaktır.


## 21. Fiziksel test sonrası Faz 2 düzeltmeleri ve UX parite hedefi (2026-12-06)

### Kod değişiklikleri
- CinethosLocalRepository.setWatchStatus: kullanıcı normal bir izleme durumu seçtiğinde aynı medya anahtarının hidden ve disliked tercihlerini Room transaction'ında temizler; önceki "tercihler değişmez" davranışı bu açık kullanıcı eylemi için ürün kararıyla değiştirildi.
- CinethosApp: özel durumlar artık yalnız kayıt listesi değiştiğinde değil, profil Flow'u güncellendiğinde de yeniden okunur.
- SearchMerger: yerel ve TMDB sonuçları iki ayrı kaynak bölümünde gösterilir; aynı içerik iki kaynakta bulunabilir, TMDB satırı LibraryIndex üzerinden kütüphane durumunu taşır. Yerel arama originalTitle alanını da eşleştirir.
- DiscoverScreen / TmdbCatalogGateway: Tümü filtresi eklendi; Sana Özel 20'lik sayfalarla append edilir ve grid sonuna yaklaşınca yükleme başlatır. Aday havuzu 8 sayfa trending + her tür için 8 sayfa popülerlik ve 8 sayfa yüksek puan verisi toplar; havuz process belleğinde önbelleklenir.
- RecommendationSelector: alternatif yıllar mevcutsa ilk batch'te en fazla 5 yapım/yıl seçen yumuşak çeşitlilik sınırı eklendi.
- AndroidManifest.xml: Activity portre yönelimine kilitlendi.

### Regresyon testleri eklendi/güncellendi
- Normal izleme durumu seçiminin özel tercihleri temizlediği ve kaydı koruduğu Room testi.
- Türkçe yerel başlığın İngilizce orijinal başlıkla eşleşmesi; TMDB satırının ayrı kaynak bölümünde görünmesi ve kütüphane durumunu koruması testleri.
- Öneri seçiminin alternatif yıllar olduğunda tek yıla yığılmaması testi.
- GitHub Actions Android push run 47643253399 — bu baseline yazılırken devam ediyor; sonuç doğrulanmış değil.

### Görsel parite değerlendirmesi
HTML tasarım tokenları src/styles/tokens.css içinde Playfair Display / Plus Jakarta Sans / JetBrains Mono, antrasit-cam yüzeyler, altın/turkuaz vurgu, 4–56 px boşluk ölçeği ve 4–20 px radius ölçeğiyle tanımlı. Android tema renkleri bu palete yakındır; fakat tipografi şu anda genel Serif/SansSerif/Monospace, kart eylemleri tek bottom sheet, Discover Hero ve Library Stats hiyerarşileri eksik/farklıdır. Bu nedenle mevcut native arayüz görsel parite kabulü alamaz. Yeni UI/UX parite teslimi ekran ekran ve gerçek cihaz görüntü karşılaştırmasıyla yapılacaktır.

### Kabul durumu
Faz 2 BEKLİYOR. Kod commit'lerinin CI sonuçları ve fiziksel cihaz regresyonu doğrulanmadan kabul edilmeyecek. Supabase auth/sync ve tek yerel profile veri migrasyonu Faz 2 dışı ayrı iş akışlarıdır.


### 21.1. Son CI kanıtı
- Commit: 3012bc0e173df9afe919fa36bac9257e79f1f7e6.
- Push Android workflow: 47644107950 **SUCCESS**. APK build, Room schema, APK kimlik/TMDB yapılandırma doğrulaması ve Robolectric paketi başarılı; canlı TMDB testi 8/8 geçti.
- HTML CI + production smoke: 47644112895 **SUCCESS**; Playwright E2E **SUCCESS**.
- Maintenance Analysis: 47644112919 **SUCCESS**.
- PR #71 Android workflow 47644112925 ilk denemesi Maven Central HTTP 429 sebebiyle dış bağımlılık indirme hatası aldı; başarısız job yeniden çalıştırıldı, nihai retry sonucu bekleniyor.
- APK artifact: https://github.com/SiriusBrahim/Cinethos/actions/runs/47644107950/artifacts/15985557062 (14 gün saklama süresi).
- Faz 2, kullanıcının fiziksel cihaz regresyonu ve PR Android retry sonucu görülmeden kabul edilmeyecek.


### 21.2. Compose tasarım tokenlarının ilk hizalaması
- Commit c087ff5: Compose Shapes artık HTML radius ölçeği 4/6/10/14/20 dp ile hizalı; Space ölçeğine 40 ve 56 dp eklendi.
- Renk paleti HTML ile zaten aynı temel hex değerlerini kullanıyor. Tipografi henüz birebir değil; HTML Google Fonts, Android sistem font aileleri kullanıyor. Font asset'leri paketlenmeden tipografi paritesi kabul edilmeyecek.
- c087ff5 push Android run 47644744789 ve PR Android run 47644749242 devam ediyor; sonuç bekleniyor.


### 21.3. Özel tercih / izleme durumu semantiği düzeltmesi
- Önceki 21. bölümde kaydedilen "normal listeye geçerken özel tercihi temizleme" davranışı geri alındı; bu davranış HTML ile ve kullanıcı beklentisiyle uyumlu değildi.
- Nihai model: watchStatus ve specialStatus bağımsız. Aynı kayıt hem İzledim hem İlgilenmiyorum (veya İzleyeceğim + Gizlenen) listelerinde görünebilir. Normal izleme durumu değiştirilirken özel tercih korunur.
- MediaUi.filterLibrary normal liste filtrelerinde watchStatus, Gizlenen/İlgilenmiyorum filtrelerinde specialStatus kullanır. Her iki liste eşzamanlı üyeliği destekler.
- CinethosLocalRepositoryTest, LibraryStateTest ve ParityP003Test bu kurala göre güncellendi.
- Commit 3a885135e7d36a4d454a7502d7e952caf40847ad için CI bekleniyor.

### 21.4. 2026-12-06 — Discover state and test APK distribution follow-up
- Discover's recommendation pages, selected filter/type, request tokens, and grid scroll state were moved above NavHost into an app-owned session holder. The state now survives opening a detail route and returning. This is implementation evidence, not yet a physical-device acceptance result.
- The stale MediaUiTest watchlist assertion was updated to match the already-established independent watch-status/special-preference contract.
- CI now packages only the APK, uploads it after tests pass, and publishes a direct APK prerelease asset for trusted native-branch builds.
- A monotonic workflow-run-based versionCode is configured.
- Persistent test signing is supported but depends on four repository Actions secrets. Until the user configures them, the workflow uses an ephemeral debug signing key and update-over-install cannot be guaranteed. See docs/ANDROID_TEST_APK_SIGNING.md.
- Current validation: push run 47649774305 and PR run 47649779257 are in progress. The prior run 47645302260 had successful APK assembly/upload but 1 outdated test assertion failure among 205 tests (8 skipped). No new CI pass or physical-device result is asserted.


### CI follow-up — Robolectric external artifact fetch
- Push run 47649774305 successfully assembled the APK and passed Room schema and APK identity/TMDB configuration checks. The test suite then reported 205 tests, 4 failures, 8 skipped. All four failures were in LocalRecommendationUseCaseTest and failed in Robolectric MavenArtifactFetcher with HttpURLConnection IOException; the earlier MediaUiTest assertion no longer failed.
- The run log confirms all four CINETHOS_DEBUG_* signing secrets were empty. This build therefore used the ephemeral debug key; it is not safe to assume it can update an installed test build.
- Workflow commit efb22e8 adds up to three retries only when the Robolectric test report contains MavenArtifactFetcher. Assertion/test failures are not retried or suppressed.
- New push run 47650205434 and PR run 47650209444 are pending/in progress. No successful test result is claimed yet.
