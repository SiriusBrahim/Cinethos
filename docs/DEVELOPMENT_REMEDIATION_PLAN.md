# Cinethos — Teknik Borç Giderme ve Kalite İyileştirme Yol Haritası

> **Durum:** Uygulama planı / PR üzerinden kontrollü yürütme  
> **Plan tarihi:** 21 Kasım 2026  
> **Hedef dal:** `master`  
> **Başlangıç commit'i:** `c58ec49aef9e309f5a6e673321db387eaa8a3a75` (Aşama 0'ın doğruladığı `master` ucu)
> **Çalışma dalı / PR:** `remediation/full-project-remediation` — tek uzun ömürlü PR
> **Dayanak:** [Birleştirilmiş teknik denetim](../Cinethos_Master_Audit_Consolidated_2026-11-21.md) · [Aşama 0 denetimi](audits/PHASE_00_BASELINE_AUDIT.md)  
> **Kapsam:** Denetimdeki B-01…B-39 bulgularının tamamı ve uygulama sırasında doğrulanacak ek kalite kapıları.

Bu belge, bulguları tek seferde büyük bir değişiklik olarak uygulamak yerine **aşama aşama, incelenebilir ve geri alınabilir commit'lere** böler. Yürürlükteki çalışma modeli **tek uzun ömürlü dal + tek PR**'dır: `remediation/full-project-remediation` dalı ve *chore: complete project remediation and quality improvements* PR'ı Aşama 0–10'un tamamını taşır. Her aşama aynı PR'a ayrı commit (veya küçük commit grubu) olarak eklenir; PR açıklamasındaki ilerleme tablosu aşama tamamlandıkça güncellenir. Yeni PR açılmaz, `master`'a doğrudan commit gönderilmez ve kullanıcı açıkça onaylamadan merge yapılmaz. (Bu model, planın ilk sürümündeki "her aşama ayrı PR" kuralının yerini alır — bkz. N-01.)

## 1. Çalışma ve birleştirme kuralları

1. `master` doğrudan değiştirilmez. Tüm çalışma `remediation/full-project-remediation` dalında yürür ve `master` yalnızca kararlı başlangıç noktasıdır.
2. Tek PR kullanılır; her aşama ayrı commit olarak eklenir. Bir aşamanın commit'leri, o aşamanın kabul kriterleri ve testleri tamamlanmadan bir sonraki aşamaya geçilmez. Aşama sınırları commit mesajlarında ve PR ilerleme tablosunda görünür kalır.
3. PR açıklamasında ilgili bulgu ID'leri, değişen davranış, veri geçişi etkisi, test kanıtı, riskler ve geri alma yöntemi yazılır.
4. PR, testler ve kabul kriterleri tamamlanmadan merge edilmez. Veri bütünlüğü aşamasında özellikle canlı kullanıcı verisi üzerinde test yapılmaz.
5. Mevcut dosya/fonksiyon adları ve mimari önce koddan doğrulanır. Denetimde geçen veya örnek olarak önerilen adlar mevcut değilse yeni API/katman uydurulmaz; gerçek kod yapısına uyarlanır.
6. `package.json` içindeki gerçek script'ler esas alınır. Bu tabanda doğrulanan komutlar: `npm run lint`, `npm run build`, `npm test`, `npm run test:taste`, `npm run cycles`, `npm run test:e2e`. Script listesinde olmayan komutlar varmış gibi çalıştırılmaz.
7. Her PR sonunda bulgu durumu `Açık / Kısmen giderildi / Giderildi / Yeniden değerlendirme gerekli` olarak güncellenir. Bir bulgunun kapatılması yalnızca kod değişikliğiyle değil, regresyon testiyle kanıtlanır.
8. Veri modeli, yedek biçimi, senkronizasyon veya kimlik doğrulama değişikliklerinde geriye dönük uyumluluk ve migration planı zorunludur.
9. Bir PR yalnızca kendi kapsamındaki testleri değil, ilgili regresyon paketini de çalıştırır. Tam doğrulama aşamasında tüm kalite kapıları birlikte çalıştırılır.
10. PR birleştirme stratejisi (squash/merge commit) proje geçmişiyle uyumlu seçilir; force-push ile `master` geçmişi değiştirilmez.

### Dal ve commit düzeni (yürürlükteki model)

Tek dal: `remediation/full-project-remediation`. Aşamalar commit ön ekiyle ayrılır:

- `fix(phase-01): …` — veri güvenliği ve bütünlüğü
- `fix(phase-02): …` — senkronizasyon güvenilirliği
- `perf(phase-03): …` — öneri motoru
- `fix(phase-04): …` — UI/UX ve erişilebilirlik
- `refactor(phase-05): …` — mimari ve kod kalitesi
- `perf(phase-06): …` — istemci performansı
- `security(phase-07): …` — güvenlik ve gizlilik
- `feat(phase-08): …` — Zevk Haritası
- `fix(phase-09): …` — yedek/kurtarma deneyimi
- `test(phase-10): …` — sürüm doğrulaması

## 2. Aşama 0 — Başlangıç doğrulaması ve güvenli çalışma zemini

**Durum:** ✅ **Tamamlandı — 21 Kasım 2026** (taban: `c58ec49`).  
**Tür:** Salt okunur inceleme; uygulama kodu değiştirilmedi.  
**Amaç:** Eski denetim ile güncel `master` arasındaki farkı ve uygulama öncesi gerçek durumu sabitlemek.

**Çıktılar:** [PHASE_00_BASELINE_AUDIT.md](audits/PHASE_00_BASELINE_AUDIT.md) · [PHASE_00_FINDING_MATRIX.md](audits/PHASE_00_FINDING_MATRIX.md) · [PHASE_00_TEST_BASELINE.md](audits/PHASE_00_TEST_BASELINE.md) · [PHASE_00_ARCHITECTURE_MAP.md](audits/PHASE_00_ARCHITECTURE_MAP.md)

**Sonuç özeti:** Denetimden bu yana yalnızca doküman değişti. 39 bulgunun 32'si CONFIRMED, 4'ü PARTIALLY_FIXED, 2'si FIXED (B-26, B-34), 1'i NEEDS_INVESTIGATION (B-27). 5 yeni bulgu (N-01…N-05) kaydedildi. `npm test` 608/608 geçti; ancak test koşusunun gerçek `data/` dizinini değiştirdiği hash karşılaştırmasıyla kanıtlandı (B-14).

### Yapılacak işler

1. PR dalının açıldığı anda `master` HEAD SHA'sini kaydet.
2. Denetim raporunun incelediği commit (`11824de3…`) ile güncel HEAD arasındaki commit ve dosya farklarını çıkar.
3. B-01…B-39 bulgularının her birini güncel kaynakta yeniden konumlandır:
   - Dosya ve fonksiyon hâlâ mevcut mu?
   - Satır numarası değişmiş mi?
   - Sorun zaten kısmen/tamamen çözülmüş mü?
   - Denetimden sonra yeni regresyon oluşmuş mu?
4. `package.json`, `tsconfig`, Vite, ESLint, Playwright ve CI yapılandırmalarını incele; gerçek script ve kalite kapılarını listele.
5. Mevcut testlerin hangi dosyalara yazdığını ve gerçek `data/` dizinine dokunma riskini salt okunur yöntemle belirle. Bu aşamada `npm test` ancak güvenli ve izole ortamda çalıştırılabiliyorsa çalıştırılır.
6. Mevcut build çıktısı, ana chunk boyutu, test süreleri, bağımlılık döngüsü ve performans ölçümleri için başlangıç değerlerini kaydet.
7. Canlı GitHub/TMDB/TVDB bağlantısı gerektiren testlerle çevrimdışı testleri ayır.
8. Her bulgu için `başlangıç durumu + kanıt + hedef + test yöntemi + bağımlılık` kaydı oluştur.

### Kabul kriterleri

- Güncel HEAD SHA ve denetim commit'i arasındaki fark raporlanmış olmalı.
- 39 bulgunun her biri güncel kodda yeniden doğrulanmış veya neden artık geçerli olmadığı kanıtlanmış olmalı.
- Çalıştırılacak komutlar mevcut `package.json` ile eşleşmeli.
- Hiçbir kullanıcı verisi, yedek, ortam değişkeni veya uygulama kodu değiştirilmemeli.
- Aşama 1 için açık bir değişiklik listesi ve risk kaydı hazırlanmalı.

**Çıktılar:** Güncel durum matrisi, test/performans başlangıç ölçümleri, aşama 1 kapsamı.

## 3. Aşama 1 — Veri güvenliği, test izolasyonu ve kayıpsız veri modeli

> **Durum: TAMAMLANDI (21 Kasım 2026).** Tüm maddeler ve kabul kriterleri
> karşılandı; kanıt ve sonuçlar §17'de, ayrıntılar
> [PHASE_01_DATA_INTEGRITY.md](audits/PHASE_01_DATA_INTEGRITY.md) ve
> [PHASE_01_DATA_INTEGRITY_TESTS.md](audits/PHASE_01_DATA_INTEGRITY_TESTS.md)
> belgelerinde.

**Öncelik:** P1 / Kritik  
**Amaç:** Testlerin gerçek kullanıcı verisine dokunmasını önlemek; birleştirme, yedek ve geri yükleme akışlarında sessiz veri kaybını ortadan kaldırmak.

### 1.1 Testlerin gerçek veri dizininden ayrılması — B-14

- `createDataStorage` çağrılarını gerçek imzaya göre düzelt; testlerde geçici dizin (`tmpDir`) kullan.
- Taste store/event/profile testlerinin her birine açık ve benzersiz geçici veri dizini ver.
- Test ortamında varsayılan gerçek `data/` dizinine yazmayı reddeden koruma ekle.
- Test başlangıcında ve sonunda gerçek veri dizininin dosya listesi/hash'i karşılaştırılsın; beklenmeyen değişiklik test hatası olsun.
- Testler paralel çalıştığında aynı geçici dosya/dizini paylaşmasın.
- Başarısız testlerin bıraktığı geçici dosyalar kontrollü temizlensin; kullanıcı verisi temizleme kodu test cleanup'ına bağlanmasın.

**Kabul:** Testler izole dizin dışında yazamaz; gerçek `data/` hash'i değişmeden kalır; testler paralel koşumda kararlı çalışır.

### 1.2 Alan düzeyinde kayıpsız birleştirme — B-01, B-02

- `addedAt` alanının kayıt eklenme zamanı olduğu, kullanıcı eyleminin güncelliğini temsil etmediği açıkça kabul edilsin.
- Puan değiştirme/silme, izleme durumu değiştirme/geri alma ve izleme tarihi gibi kullanıcı eylemleri için tek ve tutarlı zaman çözümleme politikası belirle.
- `mergeTwoSavedItemsLossless` ve onu çağıran tüm birleştirme yolları aynı politikayı kullansın.
- Eylem zamanı yoksa eski kayıtlar için deterministik ve kayıp üretmeyen fallback kuralı tanımla; rastgele veya yalnızca `addedAt` temelli karar verme.
- Alan düzeyinde çatışma senaryoları test edilsin: yeni puan, puanı temizleme, completed → watchlist, watching → completed, tarih güncelleme, aynı anda iki cihaz değişikliği.
- Eşit zaman damgası ve eksik zaman damgası senaryoları ayrıca test edilsin.
- Kullanıcının açıkça yaptığı silme/temizleme eylemi boş değer olarak korunmalı; eski dolu değer tarafından geri diriltilmemeli.

**Kabul:** İki cihazlı senaryolarda son kullanıcı eylemi deterministik biçimde korunur; merge fonksiyonu için doğrudan testler bulunur; eski veri uyumluluğu kanıtlanır.

### 1.3 Kayıt/profil sınırlarında sessiz kırpmayı önleme — B-04

- Profil ve kayıt limitleri aşılırken sessiz veri atma yerine açık hata/uyarı ve güvenli işlem reddi kullan.
- Geçersiz profil kimliğinin tüm profil verisini sessizce düşürmesi engellensin.
- Sınırın bir altı, tam sınır ve bir üstü için test ekle.
- Okuma sırasında normalize edilen veri, sonraki yazımda sessiz veri kaybına yol açmasın.
- Kullanıcıya hangi kayıt/profilin neden kabul edilmediği bildirilsin.

**Kabul:** Limit aşımında hiçbir kayıt sessizce silinmez; import/sync işlemi ya tam uygulanır ya da güvenli biçimde reddedilir.

### 1.4 Yedek şemasının eksiksizliği — B-05, B-06, B-07

- Yedek formatının desteklenen sürümlerini ve kapsamını tek şema sözleşmesinde tanımla.
- Profil başına `deleted_keys`/tombstone, tüm profiller, aktif profil, revizyon ve gerekli metadata yedekte korunmalı.
- Tam belge yedeği içe aktarılırken yalnızca aktif/ilk profil değil, belgedeki tüm profiller ele alınmalı.
- Eski yedeklerde alan bulunmuyorsa mevcut veriyi sessizce boşaltma; eksik alanın anlamını açıkça belirle ve kullanıcıya uyarı göster.
- Desteklenmeyen ileri sürüm yedekleri için yanıltıcı genel hata yerine sürüm numarası ve desteklenen sürümlerle açıklayıcı hata göster.
- `merge` ve `overwrite` modlarını ayır. `overwrite` için açık onay ve geri dönüş snapshot'ı zorunlu olsun.
- İçe aktarma öncesi/sonrası profil, kayıt, favori oyuncu ve tombstone sayıları gösterilsin.

**Kabul:** Çok profilli yedek round-trip testi kayıpsız geçer; silinen kayıt geri dirilmez; eski/yeni sürüm davranışı testlerle belgelenir.

### 1.5 Restore revizyon koruması — B-08

- `POST /api/data/restore` mevcut revizyonu/ETag'i doğrulamalı.
- İstemci restore çağrısı güncel revizyonu göndermeli.
- Çakışmada 409 dönmeli; otomatik üzerine yazma yapılmamalı.
- UI, eski revizyon nedeniyle restore'un durduğunu ve yeniden yükleme/karşılaştırma gerektiğini göstermeli.

**Kabul:** Eşzamanlı yazım senaryosu güncel veriyi ezemez; 409 akışı uçtan uca test edilir.

### 1.6 Veri kaybı eşiği ve güvenli kayıt — B-09

- Ani kayıt düşüşü kontrolü yalnızca toplam sayı farkına bakmamalı.
- Silinen kayıtlar, tombstone'lar, eklenen kayıtlar ve profil kapsamı ayrı hesaplanmalı.
- Büyük toplu silme/overwrite için kullanıcı onayı ve snapshot zorunlu olsun.
- Kayıt düşüşü korumasını toplu ekleme ile aşan senaryo test edilsin.

**Kabul:** Büyük veri kaybı koruması tombstone ve eşzamanlı ekleme/silme senaryolarında doğru çalışır.

### 1.7 GitHub token dosyası yazımı — B-31

- PAT/token yenileme dosya yazımını atomik hale getir.
- Dosya izinleri işletim sisteminin desteklediği en kısıtlayıcı seviyede ayarlansın (POSIX'te 0600).
- Geçici dosya, fsync/rename ve hata halinde eski dosyayı koruma davranışı test edilsin.
- Token, log, hata mesajı veya PR çıktısına yazılmasın.

**Kabul:** Kesinti/yarım yazım token dosyasını bozmaz; dosya izinleri ve secret redaction test edilir.

## 4. Aşama 2 — Senkronizasyon güvenilirliği ve işlem tutarlılığı

**Öncelik:** P1/P2/P3  
**Durum:** ✅ Tamamlandı (2026-11-21) — ayrıntı: [`docs/audits/PHASE_02_SYNC_RELIABILITY.md`](audits/PHASE_02_SYNC_RELIABILITY.md)  
**Amaç:** Kuyruk, retry, restore ve senkronizasyon raporlarının gerçek durumu yansıtmasını sağlamak.

### Yapılacak işler

1. **Kuyruk durumu — B-10:** Senkronizasyonun `idle / queued / running / failed / completed` durumlarını ayır. `rejectIfBusy` yalnızca aktif işi değil bekleyen işi de hesaba katsın.
2. **İşlem serileştirme — B-38:** Dışarı açık serileştirilmemiş `saveData` kullanımını kaldır veya yalnızca kontrollü test/özel iç API arkasında tut. Üretim yazımları tek serileştirilmiş yoldan geçsin.
3. **Sayaç doğruluğu — B-39:** `recordsAdded`, `recordsUpdated`, `recordsSkipped` ve benzeri sayaçlar kayıt düzeyi ve alan düzeyi değişiklikleri doğru anlatsın. Sayaçların toplamı işlenen kayıt sayısıyla tutarlı olsun.
4. **Kesinti sonrası toparlanma:** Yarım kalan push/pull/reconcile adımlarında işlem günlüğü ve güvenli yeniden başlatma davranışını tanımla. Tekrar çalıştırma idempotent olmalı.
5. **Retry/backoff — B-30:** 429, 5xx ve geçici ağ hatalarında Retry-After başlığını dikkate alan sınırlı exponential backoff + jitter uygula. Kalıcı 4xx hataları tekrar tekrar deneme.
6. **İstek eşzamanlılığı:** Katalog isteklerinde eşzamanlılık sınırı, iptal ve yeniden deneme politikası tanımla; 429 üretimini azalt.
7. **Hata sınıflandırması:** Kimlik doğrulama, kota, ağ, çakışma, geçersiz veri ve sunucu hataları ayrı kullanıcı mesajı ve operasyon koduyla raporlansın.
8. **Gözlemlenebilirlik:** Token/kişisel veri sızdırmadan işlem kimliği, süre, adım ve sonuç kaydedilsin.

### Kabul kriterleri

- Kuyrukta iş varken ikinci işlem yanlışlıkla `idle` veya `busy değil` görünmez.
- Aynı senkronizasyon işlemi tekrar çalıştırıldığında veri çoğaltmaz/kaybettirmez.
- Retry sayısı ve toplam bekleme sınırlandırılmıştır; kullanıcı iptal edebilir.
- Raporlanan sayaçlar test fixture'larıyla doğrulanır.
- Restore ve senkronizasyon aynı revizyon/serileştirme kurallarına uyar.

### Uygulama sonucu

1. **B-10 ✅** — `SyncOperationQueue` (`idle/queued/running/failed`, depth, lastOutcome),
   `sync-attempt.json` deneme günlüğü, açılışta `syncing` → `pending` kurtarma,
   `sync-state.json` v2 (v1 geriye dönük). `/api/sync/status` kuyruk anlık görüntüsünü döner.
2. **B-38 ✅** — Tüm senkronizasyon yolları tek FIFO kuyruk + `data/locks/github-sync.lock`
   advisory kilidinden geçer; çakışma 409. `saveDataAsync` serileştirildi, senkron
   `saveData` eşzamanlı yazmada fail-closed.
3. **B-39 ✅** — Sayaçlar `sync-counters.ts` ile işlem öncesi/sonrası belgelerden türetilir;
   türetilmiş profil önbelleği sayılmaz, anahtar düzeyinde çift sayım yok.
4. **Kesinti/kurtarma ✅** — Deneme günlüğü + dosya durumu kurtarma; uzak PUT'lar `sha`
   önkoşuluyla idempotent kalır.
5. **B-30 ✅** — İstemci `http-retry.ts` (Retry-After/reset, sınırlı exponential backoff +
   jitter, yalnızca idempotent metotlar); sunucu `githubFetch` politikası korundu.
6. **İstek eşzamanlılığı ✅** — Kuyruk kapasitesi ve bekleme süresi sınırlı; aynı işlem
   `dedupeKey` ile birleştirilir.
7. **Hata sınıflandırması ✅** — `sync_queue_*`, `sync_lease_busy`, `sync_aborted` makine
   okunur kodlar; API 409/500 ayrımı; mevcut `SyncErrorCategory` korunur.
8. **Gözlemlenebilirlik ✅** — Sonuç/süre/işlem adı kuyruk anlık görüntüsünde; token ve
   kişisel veri loglanmaz (mevcut `redactSecrets` kullanılır).

## 5. Aşama 3 — Öneri motoru doğruluğu ve performansı

**Öncelik:** P1/P2/P3  
**Amaç:** Büyük arşivlerde ana iş parçacığını kilitlemeyen, film/dizi tercihini doğru ayıran ve açıklanabilir öneri üretmek.

### Yapılacak işler

1. **Karesel benzerlik maliyeti — B-03 ✅:** Sevilen içerik özelliklerini her aday için yeniden üretmek yerine önceden hesapla; tür/kişi/anahtar kelime ters indekslerini değerlendir. Aday başına tam geçmiş taramasını azalt.
2. **Üst-N ve sınırlandırma ✅:** Ön eleme, üst-N aday seçimi ve gerektiğinde Worker/dilimleme uygula. Sonuç kalitesini düşürmeden işlem miktarını sınırla. (Ölçüm: üretim boyutu ~80 ms; Worker gerekçesiz karmaşıklık olduğu için eklenmedi.)
3. **Film/dizi tercih ayrımı — B-11 ✅:** Film ve dizi zevk profillerinin hangi sinyalleri paylaşacağı, hangilerinin ayrı hesaplanacağı açıkça tanımlansın. Film ağırlıklı geçmişin dizi önerisini veya tersini bozmadığı test edilsin.
4. **Top-up filtreleri — B-12 ✅:** Ana seçim yolundaki uygunluk, tekrar gösterim, gizlenen/izlenen içerik ve ring filtreleri top-up/overflow yolunda da aynen uygulansın.
5. **Ölü sinyal — B-13 ✅:** `serverTaste` ya gerçekten skor katkısı yapmalı ya da açıklamalardan ve hesaplamadan kaldırılmalı. UI'da katkı gibi görünen ama ağırlığı olmayan sinyal kalmasın. (Seçenek A: açık ağırlıkla gerçek katkı.)
6. **Önbellek sınırı — B-22 ✅:** Recommendation cache için LRU/TTL veya revizyon bazlı sınırlama uygula. Eski revizyon girdileri temizlensin.
7. **Skor açıklaması ✅:** Performans optimizasyonu sonrası kullanıcıya gösterilen sinyal katkıları gerçek hesapla tutarlı olmalı.
8. **Kalite karşılaştırması ✅:** Eski ve yeni motor aynı veri setinde karşılaştırılsın; öneri sıralaması farkları açıklanabilir olsun.

### Performans test matrisi

- 1.000 / 5.000 / 10.000 aday.
- 500 / 2.000 / 5.000 / 10.000 sevilen/geçmiş kayıt.
- Film ağırlıklı, dizi ağırlıklı ve karma profil.
- Soğuk cache ve sıcak cache.
- Ana iş parçacığı bloklanması, bellek ve toplam süre.

### Kabul kriterleri

- 5.000×5.000 senaryosu denetimde ölçülen 13–29 saniyelik aralığın belirgin biçimde altına iner; hedef ve cihaz sınıfı aşama 0 ölçümlerinden sonra kesinleştirilir. → **3,5 s (16,5×)**
- Film-only kapsamı TV içeriklerini döndürmez; TV sonuçları film hedef sayısını azaltmaz. → ✅ test edildi
- Top-up yolu ana yol ile aynı eleme kurallarını uygular. → ✅ test edildi
- Cache büyüklüğü sınırlıdır ve skor açıklamaları gerçek skorla tutarlıdır. → ✅ test edildi

**Aşama 3 tamamlandı.** Ayrıntılı mimari, ölçüm, test ve sınırlar:
[`docs/audits/PHASE_03_RECOMMENDATION_ENGINE.md`](audits/PHASE_03_RECOMMENDATION_ENGINE.md).

## 6. Aşama 4 — UI/UX, responsive düzen ve erişilebilirlik

**Öncelik:** P2/P3  
**Amaç:** Masaüstü ve mobilde gezinme, içerik görünürlüğü ve erişilebilir etkileşimi düzeltmek.

### Yapılacak işler

1. **Sekme şeridi — B-24 ✅:** Tek satır header'da 7 modül sekmesi; 1440 px altında etiketler ikona çekilir (`aria-label` + `title` korunur), aktif sekme `aria-current` + altın alt çizgi. 1024/1280/1440/1920 px'te kesilme yok.
2. **Mobil sticky header — B-25 ✅:** Mobil üst alan 56 px tek satır (marka, arama, profil, ekle, "Diğer"); 5 öğeli sabit alt gezinme + "Daha fazla" sheet'i (Escape, odak dönüşü, scroll lock). Safe-area inset'leri kullanılır.
3. **İşlem Merkezi — B-26 ✅:** Tek politika kaynağı `modules/operations/task-actions.ts`; retry/iptal görev durumuna bağlı, 409/403/404 kalıcı hatada kapalı + gerekçe, teknik detay `<details>` içinde.
4. **Kart ve poster düzeni — B-27 ✅:** `aspect-ratio` poster, rozetler başlık hizasında, `auto-fill` grid, uzun başlık clamp, yatay kaydırılabilir filtre çubuğu, yükleme sırasında CLS yok.
5. **Modal erişilebilirliği — B-28 ✅:** Tek kanonik dialog hook'u; odak tuzağı, Escape, odak dönüşü, scroll lock, kabuk bölgelerinde `inert`, dialog yığını.
6. **Klavye handler performansı — B-29 ✅:** Ref'li tek dinleyici, `utils/overlay-guard.ts` ile overlay/metin girişi koruması, `/` kısayolu arama alanına odaklanır.
7. **Responsive kapsam ✅:** 360, 390, 768, 1024, 1280, 1440 ve 1920 px ölçüldü; yatay taşma yok, header 57/65 px, arama 142–538 px.
8. **Erişilebilirlik ✅:** axe WCAG 2.1 AA taraması 1440/768/360 px'te 0 kritik, 0 ciddi; kontrast, focus halkası, buton adları ve reduced-motion doğrulandı.

### Kabul kriterleri

- Yatay sayfa taşması yok; sekmelerin tamamına fare, dokunma ve klavye ile erişilir.
- Mobilde sticky alan ölçülebilir biçimde küçülür; temel içerik görünürlüğü artar.
- Geçersiz görev eylemleri devre dışıdır.
- Modal açma/kapatma ve odak yönetimi otomatik testlerle doğrulanır.
- axe veya eşdeğer erişilebilirlik taramasında kritik hata kalmaz; istisnalar belgelenir.

**Aşama 4 tamamlandı.** Ayrıntılı tasarım kararları, bulgu kanıtları, responsive matris,
axe sonuçları ve sınırlar:
[`docs/audits/PHASE_04_UI_UX.md`](audits/PHASE_04_UI_UX.md).

## 7. Aşama 5 — Mimari sadeleştirme ve kod kalitesi

**Öncelik:** P2/P3  
**Amaç:** Büyük dosya ve kopya mantıkları azaltmak; çekirdek katman sınırlarını ve tip güvenliğini güçlendirmek.

### Yapılacak işler

1. **Test kalitesi — B-15:** Kaynak dosyada metin/regex arayan testleri davranışsal testlere dönüştür. Testler iç uygulama metnini değil gözlemlenebilir davranışı doğrulasın.
2. **Büyük dosyalar ve tekrar — B-16:** `cinetrack-core`, `github-bidirectional-sync`, `persistent-store`, `App.tsx` ve diğer büyük modülleri sorumluluklarına göre küçük modüllere ayır. Önce gerçek bağımlılık grafiğini çıkar; toplu yeniden adlandırma yapma.
3. **Tek kaynak politikaları:** Merge, normalize, dedupe, secret redaction, deterministic serialization ve hash gibi ortak kuralların tek otoritesi olsun.
4. **Core purity — B-17:** Saf çekirdek katmanın IndexedDB, API client, encoding service ve crypto gibi I/O/ortam bağımlılıklarını port/adaptör sınırına taşı. İzin listesi küçültülmeli; yeni ihlal eklenmemeli.
5. **Tip güvenliği — B-16:** Özellikle API/GitHub/TVDB yanıtlarında `any` yerine doğrulanan alan tipleri ve runtime schema kullan. `noUnusedLocals` ve `noUnusedParameters` kademeli açılabilir.
6. **App kabuğu:** UI orkestrasyonu, profil kalıcılığı, senkronizasyon ve öneri kontrolü gerçek mevcut hook/modül yapısına göre ayrıştırılsın. Örnek isimler ancak gerçekten gerekli ve mevcut mimariye uyuyorsa kullanılsın.
7. **Bağımlılık temizliği — B-18:** `@respan/respan` kullanımını ve ürün gereksinimini doğrula. Kullanılmıyorsa kontrollü kaldır; telemetry gerekiyorsa gerçek ihtiyaca göre koru.
8. **Kod sınırları:** Döngü, istemci-sunucu sınırı, core purity ve modül import kuralları CI'da ölçülsün.

### Kabul kriterleri

- Refactor öncesi/sonrası test davranışı aynı veya açıklanmış ürün kararıyla değişmiş olmalı.
- Mimari sınır kontrollerinde yeni ihlal ve döngü yok.
- Kopya güvenlik/veri birleştirme fonksiyonları tek kaynağa indirilmiş.
- Tip hataları/gevşek sınırlar azaltılmış; public API sözleşmeleri belgelenmiş.
- Büyük refactor tek dev PR yerine mantıksal, geri alınabilir PR'lara bölünmüş.

### 7.1 Uygulama durumu — TAMAMLANDI (28 Kasım 2026)

Aşama 5 maddelerinin tamamı kod, test ve kapı sonuçlarıyla kapatıldı. Ayrıntılı iş kaydı:
[audits/PHASE_05_IMPLEMENTATION_RESULTS.md](audits/PHASE_05_IMPLEMENTATION_RESULTS.md) (§13 kapanışı, §14 son doğrulama),
mimari özet: [../PHASE_05_ARCHITECTURE.md](../PHASE_05_ARCHITECTURE.md).

| # | İş | Durum | Kanıt |
|---|---|---|---|
| 1 | Test kalitesi (B-15) | ✅ Tamamlandı | Kaynak metni eşleyen UI testleri gerçek render/ağaç davranışına çevrildi (`react-dom/server` + `tests/helpers/render-tree.mjs`); AST taraması yalnız yapısal kurallar için; `f5-2-ui-render`, `f5-3-*` davranış testleri |
| 2 | Büyük dosyalar (B-16) | ✅ Tamamlandı | `App.tsx` 2.391→**2.064**; `persistent-store.ts` 4.129→**2.804** (+ `persistent-store/*` okuma/yazma modülleri); `github-bidirectional-sync.ts` 5.118→**859** (+ `github-sync/` 5 işlem modülü, 5.487 satır); `cinetrack-core.ts` 6.445→**5.320** (+ `core/media/*`) |
| 3 | Tek kaynak politikaları | ✅ Tamamlandı | Katalog/profile/derived-profile/stock/cinema-künye yazımı tek modül; liste sayaçları `app/list-counts.ts`; stok sayaçları `app/stock-stats.ts`; belge birleştirme/uygulama `app/persistence/remote-document-merge.ts`; kanonik tip `core/media/types.ts` |
| 4 | Core purity (B-17) | ✅ Tamamlandı | 7→0 ihlal, `src/core/ports/` + adaptörler, allowlist boş |
| 5 | Tip güvenliği (B-16) | ✅ Tamamlandı (kapsam) | `external-json` + `github-response` doğrulayıcıları; `persistent-store.ts` içindeki 38 `any` kaldırıldı, kalan 2 dar geçiş gerekçeli; `noUnusedLocals` kapsam dışı borç (§13.7) |
| 6 | App kabuğu | ✅ Tamamlandı | Katalog/öneri yükleyici, kalıcılık planı, belge birleştirme/uygulama, liste/stok sayaçları, katalog başlıkları, seri evreni, yayın hatırlatıcıları React dışına alındı; kalan gövde React state/effect/event orkestrasyonu |
| 7 | Bağımlılık temizliği (B-18) | ✅ Tamamlandı | `@respan/respan` + konfigürasyon tamamen kaldırıldı |
| 8 | Kod sınırları CI'da | ✅ Tamamlandı | AST tarayıcı, 6 kural, döngü 0 |

Kapılar (28 Kasım 2026, bu ağaçta çalıştırıldı): `npm run lint` **0/0**, `npm test`
**958/958**, `npm run test:taste` **440/440**, `npm run cycles` **0**, `npm run build` ✅,
üretim duman testi ✅ (`/`, `/discover/deep-link`, `/api/data`, `/api/tmdb-status`,
`/api/sync/status` 200; `POST /api/sync/push` 404 = GitHub kapalıyken beklenen),
data guard `data/` değişmedi. E2E yerelde koşulmadı (tarayıcı yok); CI `Playwright E2E`
işiyle doğrulanır.

**Aşama 6 tamamlandı (26 Kasım 2026).** Sonuçlar, ölçümler ve kapanış matrisi:
[docs/audits/PHASE_06_IMPLEMENTATION_RESULTS.md](audits/PHASE_06_IMPLEMENTATION_RESULTS.md).
Aşama 5 ve Aşama 6 tamamlandı; Aşama 7 de tamamlandı (canlı bulut ve cihaz doğrulaması hariç).

## 8. Aşama 6 — İstemci performansı, depolama ve bellek

**Öncelik:** P2/P3/P4  
**Amaç:** Başlangıç yükünü, localStorage yazım maliyetini ve büyük dışa aktarmalarda bellek kullanımını azaltmak.

### Uygulama durumu (26 Kasım 2026)

| Madde | Durum | Ölçülen sonuç |
|---|---|---|
| **B-20** Bundle/lazy | ✅ Tamamlandı | İlk yükteki JS 1.360.643 B → 912.432 B (gzip 416.005 → 271.708); ana chunk 773,40 → 527,16 kB; `d3-graph` ön yüklemesi kalktı; 0 etkisiz dinamik import |
| **B-21** Local persistence | ✅ Tamamlandı | 50 hızlı güncelleme 10.000 kayıtta 3.180 ms → 135 ms; kota kırpması kaldırıldı; gizlenme/kapanma flush'ı |
| **B-23** Excel önizleme | ✅ Tamamlandı | Önizleme yanıtı 10.000 kayıtta 4,67 MB → 25,7 kB (sayfalı); geçersiz parametre 400; tam export eksiksiz |
| **B-37** Export retention | ✅ Tamamlandı | Yaş/adet/boyut politikası, en yeni dosya korunur, `data/backups` ve kullanıcı dosyaları kapsam dışı |
| **B-22** Öneri cache | ✅ Doğrulandı | Aşama 3 LRU/TTL/revizyon davranışı yerinde; regresyon yok, değişiklik yapılmadı |

### Yapılacak işler

1. **Bundle — B-20:** Etkisiz dinamik import'ları gerçek lazy boundary haline getir; vendor chunk stratejisini ölçerek düzenle. Sadece uyarıyı susturmak için yapay chunk üretme.
2. **Local persistence — B-21:** Her değişiklikte tam listenin senkron localStorage'a yazılmasını önle. Debounce/idle/IndexedDB geçişini veri kaybı riski olmadan tasarla.
3. **Veri kırpma:** Kota baskısında `overview` gibi kullanıcı verisini sessizce 120 karaktere kesme. Büyük veriyi ayrı depola veya işlemi açık hata ile durdur.
4. **Excel ve önizleme belleği — B-23:** Büyük çalışma kitaplarında streaming veya sayfalı üretim değerlendir; önizlemede tüm veri setini tek JSON yanıtı olarak döndürme.
5. **Cache/retention — B-22, B-37:** Öneri cache sınırı Aşama 3'te tamamlanır; `data/exports` için yaş/adet/boyut tabanlı retention ve kullanıcıya korunan dosyaları gösterme ekle.
6. **Ölçüm:** İlk açılış, etkileşim gecikmesi, local persistence süresi, bellek zirvesi ve dışa aktarma süresi ölçülsün.

### Kabul kriterleri

- Ana bundle ve başlangıç yükü aşama 0 ölçümüne göre iyileşmiş; hedef değer PR'da sayısal olarak yazılmış.
- Büyük arşiv güncellemeleri UI'ı bloke etmez.
- Hiçbir kullanıcı verisi kota nedeniyle sessizce kırpılmaz.
- Büyük Excel/JSON dışa aktarma bellek sınırları ve dosya retention davranışı test edilir.

## 9. Aşama 7 — Güvenlik, bulut sistemi, yedekleme arayüzü ve Android APK

**Öncelik:** P1/P2/P3  
**Amaç:** Uygulamayı GitHub üzerinden kullanıcı verisi yedekleyen bir araç olmaktan çıkarıp
hesaba bağlı bir bulut sistemine taşımak; güvenliği sertleştirmek; JSON/CSV/Excel işlemlerini
tek pencerede toplamak ve Android APK üretmek.

**Sonuç belgesi:** [`docs/audits/PHASE_07_IMPLEMENTATION_RESULTS.md`](audits/PHASE_07_IMPLEMENTATION_RESULTS.md)

### 9.1 Güvenlik ve bağımlılıklar

- [x] **B-19 Bağımlılık açıkları:** `npm audit --omit=dev` temiz (0 açık). Tek bulgu
      `exceljs → uuid <11.1.1` (moderate) idi; `overrides.uuid = ^11.1.1` ile kapatıldı ve
      `exceljs` yazma/okuma duman testiyle doğrulandı. `npm audit fix --force` kullanılmadı.
- [x] **B-32 Public repo / kişisel veri ayrımı:** Depo görünürlüğü ile kişisel veri paylaşımı
      ayrı onaylar olarak korunuyor (`CINETRACK_ALLOW_PUBLIC_PERSONAL_SYNC`); `.env.example`
      içindeki kişisel veri deposu varsayılanı kaldırıldı. CI'da yeni
      `npm run check:privacy` kapısı gizli anahtar, izlenen `data/`, gerçek `.env` ve kişisel
      e-posta sızıntısını denetliyor.
- [x] **B-33 CSP:** `script-src` yalnızca aynı origin (inline yalnızca dev), `connect-src`
      wildcard'sız (`*.google.com`, `*.run.app`, global `ws:` kaldırıldı), `frame-ancestors`
      varsayılan `'self'`, `frame-src 'none'`, `object-src 'none'`. Bulut/API origin'leri
      yalnızca `CINETRACK_CLOUD_ORIGIN`/`CINETRACK_API_ORIGIN`/`APP_URL` ile ve
      `sanitizeConnectOrigins` doğrulamasından geçerek ekleniyor.
- [x] **Secret handling:** Oturum belirteçleri istemci paketine gömülmez; `service_role`
      anahtarı yapıcıda reddedilir; hata metinleri JWT/e-posta/şifre için redakte edilir.
- [x] **Girdi doğrulama:** Yedek dosyası (uzantı + boyut + ZIP/JSON imzası), Excel içe aktarma
      (OOXML imzası, satır sınırı, satır bazlı doğrulama), restore öncesi etki özeti.
- [x] **Güvenlik başlıkları / rate limit:** Mevcut Origin guard, `CINETRACK_TOKEN`, TMDB
      rate limiter ve path traversal korumaları korunuyor (regresyon testleri mevcut).

### 9.2 Bulut sağlayıcısı ve mimari

- [x] Sağlayıcı değerlendirmesi ve seçim gerekçesi (Supabase) — gerekçe ve ücretsiz katman
      riskleri sonuç belgesinde.
- [x] Sağlayıcıdan bağımsız sözleşmeler: `src/cloud/types.ts`, `src/cloud/merge.ts`,
      `src/cloud/record-mapping.ts`, `src/cloud/sync-engine.ts`.
- [x] Supabase REST adaptörü: `src/cloud/supabase-rest.ts` (GoTrue + PostgREST, ek SDK yok).
- [x] Şema + RLS politikaları: `supabase/schema.sql` (select/insert/update/delete,
      `force row level security`, anon erişimi kapalı, `export_my_data()`, `delete_my_account()`).
- [ ] **Canlı bulut doğrulaması yapılmadı:** proje/anahtar sağlanmadığı için gerçek Supabase
      bağlantısı, RLS'in canlıda çalışması ve çoklu cihaz senkronizasyonu test edilmedi.

### 9.3 Hesap ve kimlik doğrulama

- [x] Kayıt, giriş, oturum yenileme, çıkış, şifre sıfırlama ve e-posta doğrulama akışları
      adaptörde uygulandı (izinlenen HTTP yolları ve hata sözleşmeleri testli).
- [ ] Kullanıcı arayüzü hesap ekranı ve canlı uçtan uca giriş akışı yapılmadı (bkz. 9.8).

### 9.4 Veri senkronizasyonu

- [x] İlk girişte bulut → yerel, ilk kayıtta yerel → bulut, çevrimdışı kuyruk, tekrarlanan
      isteklerde çift kayıt olmaması (`on_conflict=id`), tombstone ile silme yayılımı.
- [x] Çakışma stratejisi: son yazan kazanır **değil**; iki taraf da değiştiyse kayıt
      `SyncConflict` olarak raporlanır ve kullanıcı karar verir (`resolveConflict`).
- [x] Yarım kalan tur güvenliği: pull → uygula → push sırası; hata durumunda hiçbir kayıt
      "gönderildi" sayılmaz, bir sonraki tur tekrar dener.
- [ ] Gerçek iki cihaz arasında canlı senkronizasyon doğrulanmadı.

### 9.5 GitHub kullanıcı verisi bağlantısının kaldırılmasına hazırlık

- [x] Tüm kullanım noktaları envanterlendi (okuma/yazma/yedek/senkron/ayar/hata/UI/test).
- [x] Geçiş yolu tanımlandı: yerel tam yedek (JSON) → bulut hesabı; GitHub bağlantısı henüz
      kaldırılmadı, varsayılan olarak kapalı ve yalnızca açık geliştirme onayıyla çalışıyor.
- [ ] Bağlantının fiilen kaldırılması yapılmadı (bulut doğrulanmadan kaldırılmamalı).

### 9.6 Birleşik yedekleme/geri yükleme penceresi

- [x] JSON, Excel ve CSV tek "Yedekleme ve Geri Yükleme" bölümünde: tek biçim seçimi, tek
      "Yedeği İndir", tek "Dosya Seç ve Yükle", dosya adı/biçim/boyut ve işlem durumu.
- [x] Yükleme öncesi doğrulama + önizleme (eklenecek/güncellenecek/değişmeyecek/kaldırılacak),
      JSON'da birleştir/üzerine yaz seçimi ve açık onay.
- [x] Excel içe aktarma (`POST /api/backup/import/excel`) yalnızca önizleme üretir; hatalı
      dosya mevcut veriye dokunmaz.
- [x] Excel aktarım kapsamı sınırlıdır ve açıkça belirtilir: yalnızca `İzlenen`, `İzlenecek`,
      `İzleniyor` sayfaları okunur; `Özet`, `İlgilenmiyorum`, `tasteDna`, poster ve biçimlendirme
      aktarılmaz (panelde uyarı, `importCoverage` metni, §16.4).
- [x] Eski ayrı düğmeler ve `ImportChoiceModal` kaldırıldı; SQLite arşivi ve sunucu yedekleri
      ayrı bölüm olarak korunuyor.

### 9.7 Android uyumluluğu ve APK

- [x] Taşıma yöntemi: Capacitor 7 + Vite üretim çıktısı (`dist`) gerekçelendirildi.
- [x] `capacitor.config.ts`, `android/` projesi, uygulama kimliği `app.cinethos.mobile`,
      uygulama adı `Cinethos`, `minSdk 23`, `targetSdk/compileSdk 35`.
- [x] Gerçek hata ayıklama APK'sı üretildi (7.75 MB) ve `aapt dump badging` ile doğrulandı.
- [x] CI iş akışı: `.github/workflows/android.yml` debug APK üretip artifact olarak yükler.
- [x] `VITE_API_ORIGIN` / `CINETHOS_API_ORIGIN` ile paketlenmiş istemcinin API origin'i.
- [ ] Gerçek cihaz/emülatör testi yapılmadı (bu ortamda Android emülatörü yok).

### 9.8 Test ve kabul kriterleri

- [x] Yeni birim testleri: bulut çakışma/senkron, kayıt eşleme, Supabase adaptörü, CSP/RLS
      sözleşmesi, yedek biçim doğrulama, geri yükleme özeti, Excel içe aktarma.
- [x] Mevcut tüm kapılar korunuyor: lint/typecheck, `npm test`, `test:taste`, `cycles`, build,
      üretim duman testi, Playwright (CI).
- [ ] Gerçek bulut hesabı/cihaz/emülatör testleri: ortam ve kimlik bilgisi gerektirdiği için
      yapılmadı; sonuç belgesinde açıkça listelendi.

## 10. Aşama 8 — Zevk Haritası ve ilişki keşif motoru

**Öncelik:** P3/P4  
**Amaç:** Grafikte kanonik anahtar, durum ve ağırlıkların kullanıcı verisiyle tutarlı olmasını sağlamak.

### Yapılacak işler

1. **Kanonik eşleştirme — B-34:** Film/dizi anahtarlarını normalize eden tek bir resolver kullan. Ham tercih anahtarı, düğüm ID'si ve içerik ID'si doğrudan karşılaştırılmasın.
2. **Durum/renk tutarlılığı:** İzledim, izleyeceğim, izliyorum, ilgilenmiyorum ve gizle durumları aynı canonical key üzerinden çözülsün.
3. **İlişki ağırlıkları — B-35:** Semantik, atmosfer, tema, kişi ve evren bağlantılarının ağırlıkları açıklanabilir ve test edilebilir olsun. Ağırlıklar gelişigüzel kullanıcıya özelmiş gibi sunulmasın.
4. **Graf performansı:** Düğüm/kenar sınırları, indeksleme ve render maliyeti ölçülsün; büyük arşivlerde UI donmasın.
5. **Gerekçe:** Her bağlantı için kullanıcıya neden gösterildiği açıklanabilsin; kanıtı olmayan bağlantı üretilmesin.

### Kabul kriterleri

- Film/dizi aynı sayısal ID çakışması doğru ayrılır.
- Kullanıcı durumu, düğüm rengi ve açıklama aynı kanonik kayıtla eşleşir.
- İlişki ağırlıkları için sabit fixture ve regresyon testleri vardır.
- Büyük grafikte performans bütçesi aşılmaz.

## 11. Aşama 9 — Yedek/geri yükleme deneyimi ve operasyonel geri dönüş

**Öncelik:** P2/P3  
**Amaç:** Kullanıcının yedek, restore, toplu işlem ve dışa aktarma sonrası ne olduğunu görmesini ve güvenli biçimde geri almasını sağlamak.

### Yapılacak işler

1. **Geri alma — B-36:** Toplu restore/overwrite öncesi otomatik snapshot al; işlem sonrası tek adımlı geri alma veya açık restore noktası sun.
2. **Export retention — B-37:** Dışa aktarma dosyaları için retention kuralı; son başarılı yedekleri koruma; silinecek dosyaları önceden raporlama.
3. **Restore önizleme:** Eklenecek, değişecek, silinecek kayıt/profil sayıları ve tombstone farkları gösterilsin.
4. **Restore doğrulaması:** İşlemden sonra dosya sayıları, revizyon ve içerik hash'i kontrol edilsin.
5. **Kurtarma kılavuzu:** Kullanıcıya yerel snapshot, GitHub yedeği ve tam belge yedeği farkları açıklansın.
6. **Hata halinde geri dönüş:** Yarım restore veya bozuk dışa aktarma, önceki geçerli veriyi bozmasın.

### Kabul kriterleri

- Toplu restore öncesi snapshot olmadan işlem yapılamaz.
- Restore önizlemesi gerçek sonuçla tutarlıdır.
- Geri alma testi, çok profilli ve tombstone içeren veriyle geçer.
- Export retention yalnızca belirlenen politikanın dışındaki dosyaları siler.

## 12. Aşama 10 — Uçtan uca doğrulama ve sürüm hazırlığı

**Tür:** Son kalite kapısı; önceki aşamaların yerine geçmez.  
**Amaç:** Tüm düzeltmelerin birlikte çalıştığını ve üretime güvenli çıkabileceğini kanıtlamak.

### Yapılacak işler

1. Güncel `master` üzerinde tüm aşama PR'larının merge edildiğini ve plan bulgularının güncellendiğini doğrula.
2. Temiz checkout + `npm ci` ile doğrulamayı baştan çalıştır.
3. Gerçek `package.json` script'leriyle:
   - `npm run lint`
   - `npm test`
   - `npm run test:taste`
   - `npm run cycles`
   - `npm run build`
   - `npm run test:e2e`
4. E2E için eksik browser/system dependency varsa bunu test başarısı gibi raporlama; CI ortamında browser kurulumunu tamamla veya engeli açıkça kaydet.
5. GitHub/TMDB/TVDB entegrasyonlarını opt-in test hesabı ve izole test deposuyla çalıştır; gerçek kullanıcı verisi veya kişisel token loglama.
6. İki bağımsız profil/cihaz senaryosu: eşzamanlı değişiklik, silme, puan temizleme, durum geri alma, yedek/restore.
7. Veri boyutu testleri: 1k/5k/10k aday ve geçmiş; çok profil, büyük yedek, Excel dışa aktarma.
8. Responsive testleri ve erişilebilirlik taraması.
9. Bağımlılık ve secret taraması; public repo içerik kontrolü.
10. Release notu, bilinen sınırlamalar, migration ve geri dönüş adımlarını hazırla.

### Nihai kabul kriterleri

- P1 bulguların tamamı giderilmiş ve regresyon testleriyle kanıtlanmış olmalı.
- P2 bulguların tamamı giderilmiş veya gerekçeli, açık risk kabulüyle ertelenmiş olmalı.
- P3/P4 maddeleri kapatılmış veya sonraki sürüm backlog'una gerekçesiyle taşınmış olmalı.
- Lint, typecheck, unit/integration, taste, cycle, build ve CI E2E sonuçları raporlanmalı.
- Gerçek kullanıcı verisiyle test yapılmamalı; tüm testler izole fixture/test hesabı kullanmalı.
- Restore ve çok cihazlı senkronizasyon kayıpsızlık senaryoları kanıtlanmalı.
- Performans sonuçları aşama 0 başlangıç değerleriyle karşılaştırılmalı.
- Açık riskler, sürüm notunda ve planın durum tablosunda görünür olmalı.

## 13. Bulgu → aşama eşleştirme matrisi

| Bulgu | Öncelik | Ana aşama | İlgili iş |
|---|---:|---:|---|
| B-01 | P1 | 1 | Alan düzeyinde eylem zamanı ve kayıpsız merge |
| B-02 | P2 | 1 | Merge fonksiyonu doğrudan regresyon testleri |
| B-03 | P1 | 3 | ✅ Öneri benzerlik algoritması performansı |
| B-04 | P2 | 1 | Profil/kayıt limitlerinde sessiz kırpmayı önleme |
| B-05 | P1 | 1 | Yedekte tombstone ve silme bilgisini koruma |
| B-06 | P1 | 1 | Çok profilli tam belge yedeği |
| B-07 | P2 | 1 | Yedek sürümü doğrulama ve anlaşılır hata |
| B-08 | P2 | 1 | Restore If-Match/409 |
| B-09 | P2 | 1 | Tombstone duyarlı veri kaybı koruması |
| B-10 | P3 | 2 | ✅ Kuyruk durumunun doğru modellenmesi |
| B-11 | P2 | 3 | ✅ Film/dizi zevk kapsamlarının ayrıştırılması |
| B-12 | P2 | 3 | ✅ Top-up yolunda tüm aday filtreleri |
| B-13 | P3 | 3 | ✅ Ölü serverTaste sinyalini düzeltme |
| B-14 | P1 | 1 | Test izolasyonu ve gerçek data/ koruması |
| B-15 | P3 | 5 | Kaynak metni yerine davranışsal test |
| B-16 | P2 | 5 | Büyük dosya, any, kopya helper ve App ayrıştırma |
| B-17 | P2 | 5 | Core purity / port-adaptör sınırı |
| B-18 | P3 | 5 | Kullanılmayan bağımlılık kararının verilmesi |
| B-19 | P2 | 7 | Üretim bağımlılık açıkları |
| B-20 | P2 | 6 | Bundle/chunk/lazy loading — ✅ Aşama 6 |
| B-21 | P2 | 6 | localStorage performansı ve sessiz kırpma — ✅ Aşama 6 |
| B-22 | P3 | 3 | ✅ Öneri cache sınırı |
| B-23 | P4 | 6 | Excel/önizleme bellek yönetimi — ✅ Aşama 6 (sayfalı önizleme) |
| B-24 | P2 | 4 | ✅ Masaüstü sekme şeridi erişilebilirliği |
| B-25 | P2 | 4 | ✅ Mobil sticky header yüksekliği |
| B-26 | P3 | 4 | ✅ İşlem Merkezi görev eylemleri |
| B-27 | P3 | 4 | ✅ Poster/kart/filtre görsel düzeni |
| B-28 | P3 | 4 | ✅ Modal erişilebilirliği |
| B-29 | P3 | 4 | ✅ Klavye handler yeniden bağlama |
| B-30 | P2 | 2 | ✅ API 429/5xx retry/backoff |
| B-31 | P2 | 1 | Token dosyası atomik yazım ve izin |
| B-32 | P3 | 7 | Public repo onayı / kişisel veri paylaşımı |
| B-33 | P4 | 7 | CSP daraltma |
| B-34 | P3 | 8 | Zevk Haritası canonical key |
| B-35 | P4 | 8 | İlişki ağırlıkları kalibrasyonu |
| B-36 | P3 | 9 | Restore sonrası geri alma |
| B-37 | P3 | 6 ve 9 | Export retention ve bellek — ✅ Aşama 6 (retention); bellek kalemi Aşama 9'da |
| B-38 | P3 | 2 | ✅ Serileştirilmemiş saveData yolunu kapatma |
| B-39 | P4 | 2 | ✅ Senkron sayaçlarının doğruluğu |

## 14. PR başına zorunlu teslim şablonu

Her aşama PR'ında aşağıdaki başlıklar doldurulmalıdır:

- **Kapsam:** Hangi aşama ve bulgu ID'leri?
- **Güncel taban:** PR'ın açıldığı `master` commit SHA'si.
- **Kök neden:** Sorunun gerçek mekanizması ve kanıtı.
- **Değişiklik:** Hangi dosya/katman değişti, neden?
- **Veri etkisi:** Şema, migration, yedek, senkron veya kullanıcı verisine etkisi var mı?
- **Testler:** Eklenen/değişen testler ve gerçek komut çıktıları.
- **Kalite kapıları:** Lint, typecheck, build, test, cycle, E2E.
- **Geri alma:** Hata halinde güvenli rollback yöntemi.
- **Kalan risk:** Bilinen sınırlamalar ve takip işi.
- **Bulgu durumu:** Her B-ID için önce/sonra durumu.

## 15. Uygulama sırası ve merge politikası

Önerilen sıra:

`0 → 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10`

- **Aşama 0** yalnızca doğrulama yapar; uygulama değişikliği içermez.
- **Aşama 1** veri güvenliği ve test izolasyonu nedeniyle ilk kod değişikliği olmalıdır.
- **Aşama 2** senkronizasyon işlemlerini sağlamlaştırır.
- **Aşama 3** öneri motoru performansını ve doğruluğunu düzeltir.
- **Aşama 4** kullanıcıya görünen UI/UX sorunlarını giderir.
- **Aşama 5–9** mimari, performans, güvenlik, grafik ve kurtarma işlerini tamamlar.
- **Aşama 10** tüm değişikliklerin birlikte doğrulanmasıdır.

Yürürlükteki model **tek uzun ömürlü dal + tek PR**'dır: aşamalar `remediation/full-project-remediation` dalında ve PR #65 içinde ayrı commit grupları olarak ilerler; her aşama için yeni dal veya yeni PR açılmaz. Çakışma çözümünde dalı zorla `master` üzerine yazma; güncel `master` ile merge edip testleri tekrar çalıştır. Bir aşama, kendi kabul kriterleri ve tüm kalite kapıları yeşil olmadan tamamlanmış sayılmaz. P1 veri kaybı bulguları kapanmadan çok cihazlı senkronizasyon veya tam yedekleme güvenilir kabul edilmemelidir.

---

**İlk uygulanacak iş:** Aşama 1 — veri güvenliği, test izolasyonu ve kayıpsız veri modeli. Aşama 0 tamamlanmış ve doğrulanmıştır; Aşama 1 aynı dal ve aynı PR üzerinde commit olarak ilerler. Bu yol haritası bir uygulama taahhüdü değil; her aşama kendi kanıtı ve kabul kriteriyle tamamlandığında ilerleyen kontrollü bir iş planıdır.

## 16. Aşama 0 sonuçları ve güncel bulgu durumu

**Tarih:** 21 Kasım 2026 · **Taban:** `c58ec49` · **Ayrıntı:** [PHASE_00_BASELINE_AUDIT.md](audits/PHASE_00_BASELINE_AUDIT.md)

### 16.1 Durum değişiklikleri

| Bulgu | Önceki varsayım | Aşama 0 sonucu | Eşleşme değişikliği |
|---|---|---|---|
| B-01 | "`addedAt` önceliği" | PARTIALLY_FIXED — kod `ratedAt → completedAt → watchedAt → addedAt → updatedAt` sırasına geçmiş; kalan kusur **yalnızca `updatedAt`'in `addedAt` altında kalması** (puan silme / durum geri alma tek başına kaybediliyor) | Aşama 1 (değişmedi), kabul kriteri S1/S3 senaryolarıyla netleşti |
| B-02 | Doğrudan test yok | PARTIALLY_FIXED — `reconcileUserDataDocumentsLossless` üzerinden dolaylı kapsama var | Aşama 1 (değişmedi) |
| B-03 | Karesel benzerlik | **FIXED** — ters indeks + önceden hesaplanmış özellikler; 5.000×5.000 skorlaması 57,6 s → 3,5 s | Aşama 3'ten çıkarıldı; benchmark ve `phase3-loved-similarity-index` testleri kalır |
| B-11 | Tek/karışık profil | **FIXED** — `buildScopedTasteProfiles`: tür kapsamı ayrı, medya tercihi nötr, soğuk başlangıç işaretli | Aşama 3'ten çıkarıldı; `phase3-taste-scope` testleri kalır |
| B-12 | Top-up filtreleri | **FIXED** — tek `filterEligibleSelectionEntries`; overflow da aynı kuralları uygular | Aşama 3'ten çıkarıldı; `phase3-selection-filters` testleri kalır |
| B-13 | Ölü sinyal | **FIXED** — `serverTaste` kendi ağırlığıyla (`0.06`) skora katılır; açıklama gerçek katkıdan üretilir | Aşama 3'ten çıkarıldı; `phase3-server-taste-attribution` testleri kalır |
| B-22 | Sınırsız cache | **FIXED** — LRU + TTL + revizyon/katalog/kapsam anahtarı + nesil (geç yazma koruması) | Aşama 3'ten çıkarıldı; `phase3-recommendation-cache` testleri kalır |
| B-26 | Retry düğmesi etkin | **FIXED** (durum koşuluna bağlanmış) | Aşama 4'ten çıkarıldı; yalnızca regresyon testi kalır |
| B-27 | Görsel taşmalar | NEEDS_INVESTIGATION — bu aşamada görsel koşum yapılmadı | Aşama 4'te ölçümle yeniden açılacak |
| B-34 | Ham anahtar | **FIXED** (`relationshipNodeKey` → `makeMediaKey`, tercihler kanonik) | Aşama 8'den çıkarıldı; regresyon testi kalır |

### 16.2 Yeni bulguların aşama eşleşmesi

| ID | P | Başlık | Aşama |
|---|---|---|---|
| N-01 | P2 | Plan ↔ tek-PR talimatı çelişkisi | 0 (bu güncellemeyle çözüldü) |
| N-02 | P3 | `npm test` dosya listesi elle yazılmış | 1 (bu turda tamamlandı — Aşama 5 ataması kaldırıldı) |
| N-03 | P3 | Kurulumda install-script'ler engelli | 10 |
| N-04 | P3 | Test concurrency belirsiz (B-14 ile birleşik) | 1 |
| N-05 | P4 | Kökte denetim belgesi birikmesi | 0/5 |

### 16.3 Aşama 1 kapsamı (doğrulanmış)

Yalnızca aşağıdaki işler; her biri ayrı commit + regresyon testi:

1. **B-14 + N-04:** `tests/cinema-kunye-backup-sync.test.mjs:232,346,507` çağrılarını `createDataStorage({ dataDir: tmpDir })` yap; taste testlerinde eksik `dataDir` kalmadığını doğrula; `CINETRACK_DATA_DIR` test guard'ı; `data/` öncesi/sonrası hash kontrolü.
2. **B-01 + B-02:** Eylem zamanı politikası (puan temizleme ve durum geri alma `updatedAt` ile kazanabilsin) + `mergeTwoSavedItemsLossless` için S1–S6 doğrudan testleri.
3. **B-05 + B-06 + B-07:** Yedek şeması v4 (tombstone + tüm profiller + aktif profil + revizyon) veya tam belge içe aktarımını açık onayla sınırlama; v4/ileri sürüm için açıklayıcı hata.
4. **B-04:** Limit aşımında sessiz kırpma yerine ret/uyarı; geçersiz profil kimliğini karantinaya al.
5. **B-08:** `POST /api/data/restore` → `If-Match`/`expectedRevision` + 409; istemci revizyon gönderir.
6. **B-09:** `sudden_item_drop` hesabına tombstone ve profil kapsamı ekle.
7. **B-31:** Token dosyasını `.tmp` + `fsync` + `rename` + `0600` ile yaz.

**Aşama 1'e girmeyenler:** B-03 (Aşama 3), B-10/B-30/B-38/B-39 (Aşama 2), UI ve mimari işleri (Aşama 4–8). Kapsam kayması olmayacak.

### 16.4 Aşama 0'da kapatılan konular

- Tek PR modeli plana işlendi (N-01).
- `master`'a doğrudan commit gönderilmedi; tüm çalışma `remediation/full-project-remediation` dalında.
- Uygulama kodu, veri şeması ve kullanıcı verisi değiştirilmedi; test koşusunun `data/` üzerindeki etkisi ölçüldü ve yedek alındı.

## 17. Aşama 1 sonuçları

**Tarih:** 21 Kasım 2026 · **Dal:** `remediation/full-project-remediation` · **PR:** #65
**Taban:** Aşama 0 `master` @ `c58ec49`; PR #65'in güncel tabanı `master` @ `9be501` · **Ayrıntı:** [PHASE_01_DATA_INTEGRITY.md](audits/PHASE_01_DATA_INTEGRITY.md), [PHASE_01_DATA_INTEGRITY_TESTS.md](audits/PHASE_01_DATA_INTEGRITY_TESTS.md)

### 17.1 Kapanan bulgular

| Bulgu | Çözüm özeti | Commit |
|---|---|---|
| B-14, N-02, N-04 | Test veri guard'ı (`dataDir` zorunlu), glob tabanlı test keşfi, `--test-concurrency=1`, `data/` hash kapısı | `3b2df4e` |
| B-01, B-02 | Alan bazlı `status_changed_at`/`rating_changed_at` + kayıpsız merge, boş puan "görüş yok" | `3945592` |
| B-05, B-06, B-07 | Yedek v4 tam belge (tüm profiller, tombstone, revizyon); v5+ açık hata; sessiz düşürme yok | `be36d94` |
| B-08 | Restore `If-Match`/`expectedRevision`, 409/412/428, güvenlik snapshot'ı, atomik yazım | `5e54f7b` |
| B-09, B-04 | Tombstone/profil duyarlı kayıp koruması; limit aşımında sessiz kırpma yerine 409 | `30eb3cb` |
| B-31 | Token dosyası: tmp + fsync + rename, `0600`, symlink reddi, sıralı yazma | `f4cac57` |
| A–G | Uçtan uca entegrasyon testleri (çoklu cihaz, silme, yedek, restore çakışması) | `83ce55f` |
| B-14 | Sembolik bağlantıları bileşen bazında çözme, ilk kabul düzeltmesi | `78ee260` |
| B-09, B-04 | Profil kapsamlı kayıp/tombstone karşılaştırması | `29420de` |
| B-31 | Atomik token yazımında hata güvenliği (`beforeRename` kancası) | `fb4f1a5` |
| B-14 | İki fazlı TOCTOU kapısı, `ENOENT` dışındaki hatalarda fail-closed, dir kimliği denetimi | `e948072` |
| B-09 | `preferences.hidden` dâhil genel profil metaverisi koruması | `95db902` |
| B-31 | Gerçek `rename(2)` hata testleri (`EISDIR`/`ENOTEMPTY`, `ENOENT`) | `eb95605` |

### 17.2 Doğrulama

- `npm run lint`: 0 hata / 0 uyarı
- `npm run cycles`: döngü yok
- `npm test`: **720/720** (112 yeni test; kabul düzeltmeleri dâhil), 67 dosya, 0 başarısız
- `npm run test:taste`: **440/440**
- `npm run build`: başarılı
- `data/` hash'leri ve yedek sayısı Aşama 1 başından beri değişmedi
- `npx playwright test`: **15/15** (Chromium; sistem kütüphaneleri `/tmp` altına çıkarılarak)

### 17.3 Aşama 2'ye devredilenler

- B-08 kabul kriterinin UI kısmı: restore 409 durumunun kullanıcıya gösterimi (Aşama 4).
- Çok süreçli eşzamanlı yazma senaryosu (Aşama 2, B-38 ile birlikte).
- Aşama 1 kapsamı dışında kalan bulgular plana uygun şekilde sonraki aşamalarda.

### 17.4 Aşama 1 kabul düzeltmeleri

**B-14 — Symlink ve TOCTOU koruması.** `path.resolve()` tek başına yeterli
değildi. `canonicalizePath` artık yolu bileşen bileşen çözer (40 atlama sınırı,
döngüde açık hata), var olmayan kuyruğu en yakın var olan üst dizin üzerinden
doğrular, Windows'ta harf duyarsız karşılaştırır. Yalnızca `ENOENT` "yol yok"
sayılır; `EACCES`/`EIO`/`ENOTDIR`/`ELOOP` doğrulamayı durdurur. Her yazma iki
fazlı kapıdan geçer: `beginGuardedWrite` yolu doğrular ve dizin zincirinin
`dev`+`inode` kimliğini alır, `completeGuardedWrite` asenkron snapshot/kilit
beklemesinden hemen sonra yolu ve kimliği yeniden doğrular. Bu kapı
`persistDocument*`, `writeDiskSnapshot*`, izole yansılar, SQLite birincil yazımı
ve `taste-store` yazımlarının tamamında uygulanır. Node'da `openat`/`renameat`
olmadığı için son doğrulama ile `rename(2)` arasındaki mikrosaniyelik pencere
kapatılamaz; bu sınır belgelenmiştir. Kanıt: `phase1-test-isolation` 28 test
(18 yeni: asenkron boşlukta symlink değişimi, aynı yolda farklı inode,
`ENOTDIR`/`EACCES`, yazma sürerken değişim).

**B-09/B-04 — Profil kapsamlı kayıp.** `collectDocumentLossStats` artık
`profileId` bazlı `items`/`tombstones` haritaları ve zaman damgaları üretir;
aynı içerik başka profilde dursa da silme görünür. Tombstone'lar anahtar anahtar
karşılaştırılır; sayı sabitken farklı işaret kaybı ve profile taşıma yakalanır.
Boş profil silinmesi metaveri varsa `profile_metadata_drop` ile reddedilir;
metaveri kontrolü alan adlarını saymaz, tüm `preferences` (daha önce atlanan
`hidden` dâhil), `settings` ve `cinemaKunye` için boş olmayan değer arar. Varsayılan
`Profilim` adı metaveri sayılmaz, böylece boş profilin meşru silmesi engellenmez.
Meşru silme (tombstone'lu veya daha yeni etkileşimle yeniden eklenen kayıt) ve
tek kaydın bilinçli silinmesi engellenmez. Yeni kodlar `api.ts` ve
`primary-data-repository.ts` çakışma listelerine eklendi. Kanıt:
`phase1-data-loss-guard` 30 test (17 yeni; `hidden` dolu/boş ve providers dahil).

**B-31 — Atomik yazma hata güvenliği.** `writeFileAtomicSecure` yalnızca
test/denetim için `beforeRename` kancası aldı. Rename veya yazma hatasında eski
hedef korunur, geçici dosya temizlenir, hedef yokken yarım dosya kalmaz, hata
mesajı token içermez ve kuyruk kilitlenmez. Yalnızca kancanın fırlattığı yapay
hata değil, **gerçek `rename(2)` hataları** da test edilir: hedef dizinle işgal
edilirse `EISDIR`/`ENOTEMPTY`, geçici dosya kaybolursa `ENOENT`. Kanıt:
`phase1-atomic-token` 16 test (8 yeni, gerçek dosya sistemi dâhil).

**Kalan risk:** Çok süreçli atomik yazma/dağıtık kilit garanti edilmez; tombstone
yazmayan istemcide tek kayıplık profil boşalması meşru silmeden ayırt edilemez.
TOCTOU korumasında son doğrulama ile `rename(2)` arasındaki pencere Node'un
`openat`/`renameat` sunmaması nedeniyle kapatılamaz; kapatılan şey uzun asenkron
beklemelerdir.

### 17.5 Aşama 2 — uygulama ve doğrulama

Aşama 2, Aşama 1'in veri güvenliği temelini bozmadan tamamlandı. Ayrıntılı mimari
kararlar, test kanıtı ve sınırlar için [`docs/audits/PHASE_02_SYNC_RELIABILITY.md`](audits/PHASE_02_SYNC_RELIABILITY.md).

| Bulgu | Çözüm | Ana dosyalar |
|---|---|---|
| B-10 | FIFO kuyruk durum modeli, deneme günlüğü, çökme kurtarma, `sync-state` v2 | `core/sync-operation-queue.ts`, `server/sync-attempt-journal.ts`, `server/persistent-store.ts` |
| B-38 | Kuyruk + süreçler arası dosya kilidi, 409 çakışma, fail-closed senkron yazma | `server/sync-file-lease.ts`, `server/github-bidirectional-sync.ts`, `server/storage.ts`, `server/app.ts` |
| B-39 | Öncesi/sonrası belgelerden türetilen sayaçlar, `recordsSkipped` | `core/sync-counters.ts`, `core/sync-display.ts` |
| B-30 | İstemci retry/backoff + Retry-After, yalnızca idempotent metotlar | `services/http-retry.ts`, `services/api-client.ts` |

**Doğrulama:** lint 0/0, cycles 0, `npm test` **754/754** (72 dosya), `test:taste`
**440/440**, build başarılı, Playwright **15/15**, `data/` sha256 değişmedi.

**Şema/migration:** Kullanıcı veri şeması değişmedi. Yalnızca yardımcı
`data/sync-state.json` biçimine `syncStateVersion: 2` eklendi; v1 dosyaları okunur,
gelecek sürümler yok sayılır. Kilit (`data/locks/`) ve deneme günlüğü
(`data/sync-attempt.json`) yardımcı dosyalardır; silinmeleri veri kaybına yol açmaz.

**Bilinçli sınırlar:** kuyruk süreç içidir; çoklu instance için yalnızca advisory dosya
kilidi vardır. Bekleyen istekler çökme sonrası otomatik yeniden oluşturulmaz; istemci
yeniden dener. Canlı GitHub/TMDB/TVDB doğrulaması kimlik bilgisi yokluğunda koşulmadı.

### 17.6 Aşama 3 — uygulama ve doğrulama

Aşama 3, tek öneri hattını ve Aşama 1–2 kazanımlarını bozmadan tamamlandı.
Ayrıntılı mimari kararlar, ölçüm tablosu, test kanıtı ve sınırlar için
[`docs/audits/PHASE_03_RECOMMENDATION_ENGINE.md`](audits/PHASE_03_RECOMMENDATION_ENGINE.md).

| Bulgu | Çözüm | Ana dosyalar |
|---|---|---|
| B-03 | Önceden hesaplanmış sevilen yapım özellikleri + tür/oyuncu/yönetmen/koleksiyon/kelime ters indeksi + kanıtlı hızlı yol, birebir sonuç | `core/loved-similarity.ts`, `core/cinetrack-core.ts`, `scripts/bench-recommendations.mjs` |
| B-11 | `buildScopedTasteProfiles`: film/dizi kapsamı ayrı, nötr medya tercihi, işaretli soğuk başlangıç | `core/cinetrack-core.ts`, `app/catalog-loader.ts` |
| B-12 | Tek uygunluk fonksiyonu; ana seçim + overflow aynı filtreleri uygular | `modules/recommendations/pipeline.ts` |
| B-13 | `serverTaste` açık ağırlıkla gerçek katkı; açıklama gerçek katkıdan | `core/cinetrack-core.ts` |
| B-22 | LRU + TTL + revizyon/katalog/kapsam anahtarı + nesil koruması | `modules/recommendations/RecommendationService.ts` |

**Performans:** 1.000×500 skorlaması 1.115 ms → 158 ms (7,1×); 5.000×5.000
57.636 ms → 3.491 ms (16,5×); skor uyuşmazlığı 0, ilk-20 örtüşmesi 20/20.
Üretim boyutu (~1.000 aday, ~500 sevilen) ~80 ms olduğu için Worker eklenmedi.

**Doğrulama:** lint 0/0, cycles 0, `npm test` **793/793** (72 dosya; +39 yeni),
`test:taste` **440/440**, build başarılı, `data/` sha256 değişmedi (15 dosya).
Playwright E2E bu sandbox'ta Chromium/Skia font katmanı hatası nedeniyle koşulamadı;
aynı hata değişiklik öncesi commit'te de oluştu (ortam kaynaklı), CI'da koşulmalı.

**Şema/migration:** Kullanıcı veri şeması değişmedi. `LovedItemFeatures.genreKeys`
türetilmiş ve isteğe bağlı bir alandır; kalıcı veriye yazılmaz. Eski türetilmiş önbellek
ve Zevk Haritası dosyaları okunmaya devam eder.

**Aşama 1, Aşama 2 ve Aşama 3 tamamlandı; Aşama 4 başlatılmadı.**

### 17.7 Aşama 4 — uygulama ve doğrulama

Aşama 4, iş mantığı ve veri sözleşmesi değiştirilmeden tamamlandı: yalnızca sunum
katmanı (tasarım token'ları, kabuk, kart/filtre düzeni, dialog ve kısayol altyapısı,
İşlem Merkezi eylem politikası) yenilendi. Ayrıntılı tasarım envanteri, bulgu bazlı
kanıt ve responsive matris: [`docs/audits/PHASE_04_UI_UX.md`](audits/PHASE_04_UI_UX.md).

| Bulgu | Çözüm | Ana dosyalar |
|---|---|---|
| B-24 | Tek satır kabuk + 7 sekme; <1440 px ikon modu, `aria-current`, mobil 5 öğeli dock + sheet | `src/components/Header.tsx`, `src/app/navigation.ts`, `src/presentation/layouts/MobileLayout.tsx` |
| B-25 | 64/56 px header, kompakt ikincil eylemler, safe-area, içerik padding'i token'a bağlı | `style.css`, `src/styles/tokens.css` |
| B-26 | Görev durumu → eylem politikası tek kaynak; kalıcı hata gerekçesi; `allSettled` yükleme | `src/modules/operations/task-actions.ts`, `OperationsSection.tsx` |
| B-27 | Poster oranı, rozet yerleşimi, `auto-fill` grid, kaydırılabilir filtre, CLS önlemi | `style.css`, `src/styles/workspace.css` |
| B-28 | Tek dialog hook'u: odak tuzağı, Escape, odak dönüşü, scroll lock, `inert`, yığın | `src/hooks/useDialogAccessibility.ts` |
| B-29 | Ref'li tek klavye dinleyicisi + overlay/metin girişi guard'ı | `src/hooks/useKeyboardShortcuts.ts`, `src/utils/overlay-guard.ts` |

**Doğrulama:** lint 0 hata/0 uyarı, cycles 0, `npm test` **817/817** (803 → +14),
`test:taste` **440/440**, build başarılı, `data/` sha256 değişmedi (15 dosya).
Responsive matris 360–1920 px: yatay taşma yok, nav kesilmesi 0. axe WCAG 2.1 AA:
1440/768/360 px'te 0 kritik / 0 ciddi. Playwright tam suite yerelde **31/31 geçti**
(eksik sistem kütüphaneleri kullanıcı alanına indirilerek çalıştırıldı); koşu iki
gerçek kusur buldu — `.ws-stats`/`.ws-mini-grid` `aria-required-children` ve
"Yeniden dene"/"İptal" düğmelerinde `label-content-name-mismatch` — ikisi de
düzeltildi. Tek satırlık hata metni artık özet ile teknik ayrıntıda tekrarlanmıyor.

**Şema/migration:** Kullanıcı veri şeması değişmedi; yeni alan veya migration yok.
`data/` biçimi ve `schemaVersion` aynı kaldı.

**Aşama 1–4 tamamlandı; Aşama 5 başlatılmadı.** (Güncel durum: Aşama 5, 6 ve 7 tamamlandı; canlı bulut ve cihaz doğrulaması hariç.)

---

## 9.1 Aşama 7.1 — hesap/senkronizasyon arayüzü ve Android turu

Aşama 7'nin 8 grubunun bu turdaki durumu (ayrıntı:
`docs/audits/PHASE_07_IMPLEMENTATION_RESULTS.md` §15):

| # | Grup | Durum | Kanıt |
|---|---|---|---|
| 1 | Güvenlik ve bağımlılıklar | ✅ | audit 0, gizlilik kapısı, CSP testleri |
| 2 | Bulut sağlayıcısı ve mimari | ✅ | `src/cloud/*` + `tests/f7-cloud-*` |
| 3 | Hesap ve kimlik doğrulama | 🟡 Kod + test hazır; **canlı doğrulanmadı** | `CloudAccountPanel`, `useCloudAccount` |
| 4 | Veri senkronizasyonu | 🟡 Kod + test hazır; **iki cihaz testi yapılmadı** | `sync-runner`, `session-store`, 16 test |
| 5 | GitHub veri bağlantısının kaldırılması | 🟡 Envanter + 5 adımlı plan; kod kaldırılmadı (kural) | `docs/CLOUD_SETUP.md` §7 |
| 6 | Birleşik yedekleme/geri yükleme | ✅ | JSON/CSV/Excel tek panel, gerçek aktarım |
| 7 | Android uyumluluğu ve APK | 🟡 Yeni APK üretildi; cihaz/emülatör testi yok | 7.902.560 bayt, SHA-256 `e9fa5acf…` |
| 8 | Test ve kabul kriterleri | ✅ | `npm test` 1059/1059, taste 440/440, lint 0/0 |

Kurulum ve canlı doğrulama adımları `docs/CLOUD_SETUP.md` dosyasındadır; eksik olan tek şey
Supabase projesi ve anahtarlarıdır (bu ortamda yok, varsayılmadı).

---

## 9.2 Aşama 7.3 — otomatik senkronizasyon retry mekanizması

### Tespit edilen hata

`src/hooks/useCloudAccount.ts` içindeki yeniden deneme effect'i yalnızca
`stored.pendingSince` değerine bağlıydı. İlk hatada değer `null` → zaman damgası
geçişi yaptığı için bir zamanlayıcı kuruluyordu; ikinci deneme de başarısız
olduğunda `pendingSince` **aynı değerde** kaldığı için effect yeniden
çalışmıyor ve otomatik denemeler bağlantı çevrimiçi olmasına rağmen duruyordu.

### Çözüm

Zamanlama kararları React'ten bağımsız, test edilebilir bir modüle taşındı:
`src/cloud/sync-retry.ts`. Kanca artık her tur sonucunu açıkça bildirir
(`settle`); karar `pendingSince` değerinin değişip değişmemesine bağlı değildir.

| Süreç | Davranış |
|---|---|
| İlk geçici hata | 5 sn sonra otomatik deneme |
| Tekrarlanan hata | 5 → 10 → 20 → 40 → 80 → 120 sn (kontrollü üstel geri çekilme) |
| Üst sınır | `RETRY_MAX_DELAY_MS` = 120 sn; sabit tavan, sık istek döngüsü yok |
| Deneme sınırı | `RETRY_MAX_ATTEMPTS` = 6; sonrasında otomatik deneme durur, manuel deneme açık kalır |
| Başarılı tur | Sayaç ve bekleyen bekleme sıfırlanır |
| Manuel "Şimdi eşitle" | Bekleyen bekleme iptal edilir, tur hemen başlar; sayaç korunur |
| Kalıcı hata (`retryable:false`) | Hiç planlanmaz, sayaç sıfırlanır |
| Çevrimdışı | Zamanlayıcı durur; çevrimiçi olunca kalan sayaçla devam eder |
| Çıkış / hesap değişimi | Zamanlayıcı ve sayaç sıfırlanır; ayrıca zamanlayıcı ateşlendiğinde oturum sahibi değişmişse tur başlatılmaz |
| Eşzamanlı istek | `inFlightRef` + tek zamanlayıcı: aynı anda iki tur açılmaz |
| Çakışma | Otomatik deneme kurulmaz; karar kullanıcıya aittir |

API: `retryDelayMs`, `planRetry`, `canScheduleRetry` (saf fonksiyonlar) ve
`createSyncRetrier` (zamanlayıcı sahipliği). Kanca `settle` / `manual` / `pause` /
`resume` / `reset` çağırır; `sync-schedule.ts` içindeki eski `AUTO_SYNC_RETRY_MS`
kaldırıldı, gecikme sabitleri tek yerde (`sync-retry.ts`) toplandı.

### Tur sürerken yerel veri değişimi (kod incelemesi)

- Profil snapshot'ı tur başında alınır; gönderilen kayıtlar bu snapshot'tan üretilir.
- Ağ isteği sürerken yapılan yerel düzenleme gönderilmez, ama **kaybolmaz**: uygulanan
tur sonucu `mergeRemoteDocument` (alan bazlı zaman damgası + kayıpsız birleştirme) ile
canlı yerel veriyle birleştirilir. Yerel düzenleme daha yeniyse korunur ve sonraki turda
sunucuya yazılır; tur sürerken eklenen kayıt birleşimde kalır, silinen kayıt mezar taşı
(tombstone) sayesinde geri gelmez.
- Bu davranış iki regresyon testiyle sabitlendi; gerçek veri kaybı riski **bulunmadı**,
bu nedenle birleştirme kodunda değişiklik yapılmadı.
- Not: birleştirme yolu profil kimliklerini kanonik (büyük harf) biçime normalize eder;
uygulamadaki kimlikler zaten `PROFILE-*` biçiminde üretildiği için bulut kayıtlarıyla
çakışma yoktur.

### Doğrulama

- `tests/f7-3-cloud-sync-retry.test.mjs` (yeni, **16 test**): ilk hata planlaması,
  artan bekleme, üst sınır, deneme sınırı, başarıda sıfırlama, manuel tur, süren tur,
  çevrimdışı/çevrimiçi, çıkış/hesap değişimi, tek zamanlayıcı, çakışma, kalıcı hata ve
  iki "tur sürerken yerel değişiklik" senaryosu.
- ESLint 0 hata / 0 uyarı, `tsc --noEmit` (src + testler) 0, cycles 0.
- `npm test` **1085/1085** (1069 → +16), `npm run test:taste` **440/440**.
- Production build başarılı; `npm audit --omit=dev` 0 açık; gizlilik taraması temiz (695 dosya).
- Android debug APK yerelde üretildi: 7.771.861 bayt,
  SHA-256 `32f40717a6a51ac2ff8a1d00a9c2368e4b311641e3b71b9e17dc7a13dd9f38cc`.
- Playwright E2E bu sandbox'ta çalıştırılamadı: `chrome-headless-shell` için 20 sistem
  kütüphanesi (libglib-2.0, libnss3, libgbm, libX11…) eksik ve imajda root paket kurulumu
  yok. Sonuç CI'daki E2E işinden alınır; yerel sonuç olarak sunulmaz.

**Canlı Supabase, gerçek RLS, iki gerçek cihaz senkronizasyonu, e-posta doğrulama ve
Android çalışma zamanı testleri bu aşamada da yapılmadı**; GitHub veri bağlantısı
kural gereği kaldırılmadı.

---

## 9.3 Dal konsolidasyonu (29 Kasım 2026)

38 eski dal envanterlendi ve öncelikli dalların dosya içerikleri hedef dalla
karşılaştırıldı. **Aktarılan kod dosyası yoktur**: adayların tamamı ya hedefte daha
yeni, ya kaldırılmış `kernel`/modüler kabuk mimarisine dayanıyor, ya da bulut hesabı,
yedekleme modu ve İlişki Haritası gibi korunması gereken davranışları kaldırıyor.
Bu turda hiçbir dal toplu birleştirilmedi, kritik dosya eski sürümle değiştirilmedi ve
`data/` ile profillere dokunulmadı.

Ayrıntılı envanter, dal bazlı gerekçeler, silme önerileri ve doğrulama sonuçları:
[`docs/audits/BRANCH_CONSOLIDATION_REPORT.md`](audits/BRANCH_CONSOLIDATION_REPORT.md).

30 Kasım 2026'da kullanıcı onayıyla **A grubu** (içeriği tamamen hedefte olan, `ahead = 0`
dallar) ve **B grubu** (yalnızca doküman içeren, içeriği hedefte daha yeni veya hedefte
karşılanmış 6 dal) silindi. Aday 11 + 15 dalın 14'ü uzakta zaten yoktu; kalan 12 dal GitHub
ref API'siyle kaldırıldı ve uzak dal sayısı 63 → 51 oldu.

**C grubu** (7 kod dalı): hedefle ortak 449–507 dosyanın hiçbirinde dal sürümü hedef sürümden
daha yeni değil; `profile-id.ts` birebir aynı, kalan dalların düzeltmeleri hedefte mevcut. Onay
sonrası yedi dal da silindi (uzak dal 51 → 44).

**D grubu** (eski mimari): `freebuff-base` uzakta yoktu; `freebuff/faz0-f47140` kaldırılmış
`kernel`/`content-intelligence` katmanına ve hedefte olmayan modülleri import eden testlere
dayanıyor, "daha yeni" görünen 23 dosyası yalnızca `cinetrack-core.ts` → `cinethos-core.ts`
importu ile IndexedDB adlarını değiştiren marka commit'i (alınırsa import'lar kırılır ve yerel
kullanıcı verisi sahipsiz kalır). `feat/app-decomposition-unified-intelligence` ve
`feat/workspace-ia-operations-center` dallarının eklediği dosyaların tamamı hedefte daha yeni,
`dal-daha-yeni = 0`. Üç dal silindi; uzak dal sayısı 44 → 41.

Silinmeyen tek aday `uiux/premium-cinematic-layout-stage1` (açık PR #68'in head'i ve tasarım
kararı verilmedi); bulut/yedekleme sözleşmeleri korunarak ileride ayrı bir UI turunda
değerlendirilebilir.

Aynı gün ilk envanterin dışında kalan **35 dal** da dosya bazında tarandı (rapor §10-F).
Hiçbirinde dal sürümü hedef sürümden yeni değil; 26 dal silinebilir (7'si `ahead = 0`,
14'ünde eklenen her dosya hedefte daha yeni, 3'ü teşhis panelleriyle karşılanmış, 1'i kaldırılmış
mimariye ait, 1'i bulut yedeği sözleşmesini geriye çeviriyor). 9 dal benzersiz içerik taşıdığı
(risk-sınıflandırıcı bakım araçları, MIA port/adaptör katmanı, R2-A3 planları, R2-A1 denetimleri)
için önce karara ayrıldı; kullanıcı onayıyla bu 9 dal da silindi. Hiçbir dalın içeriği güncel
mimariye taşınabilir değildi. Uzak dal sayısı 63 → 6 (`master`, hedef dal, E grubu ve üç açık PR
head'i); silinen tüm uç SHA'lar rapor §10'da kayıtlıdır.

> Not: GitHub'da PR #65 bu tur sırasında `closed` / `merged=true` görünüyor; görev
tanımındaki "açık kalacak" varsayımıyla çelişki rapora kaydedildi. PR'a müdahale
edilmedi, `master`'a commit atılmadı ve yeni PR açılmadı.
