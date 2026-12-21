# Cinethos HTML → Android Native — Çalışma Günlüğü (Work Log)

**Belge türü:** Kronolojik oturum kaydı  
**Bağlı belgeler:** `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` (plan), `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` (referans başlangıç durumu)  
**Hedef dal:** `ANDROID_NATIVE`  
**Kural:** Bu dosya yalnızca ekleme yapılarak büyür. Önceki oturum kayıtları silinmez, sessizce değiştirilmez. Hatalı bir kayıt varsa yeni bir düzeltme notu eklenir. Yapılmayan iş tamamlandı, çalıştırılmayan test geçti olarak yazılmaz.

> Bu dosya 2026-12-05 tarihinde, proje çalışma kurallarının zorunlu kıldığı üçüncü dosya olarak ilk kez oluşturulmuştur. Bu tarihten önceki commit'lerde ayrı bir Work Log dosyası bulunmuyordu; geçmiş oturumlar geriye dönük olarak uydurulmamış, yalnızca Git geçmişinden doğrulanabilen bilgiler aşağıdaki ilk kayda referans olarak yazılmıştır.

---

## Oturum 1 — 2026-12-05 — Durum tespiti ve Work Log dosyasının başlatılması

**1. Oturum numarası:** 1

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 0 — Referans sabitleme ve parity baseline (yalnızca durum doğrulama; yeni uygulama işi yapılmadı)

**4. Aktif branch ve HEAD SHA**
- Çalışma dalı: `freebuff/27370b3859775bf8f8625920` (uzak `ANDROID_NATIVE` dalının `6b85eaa` commit'inden türetilmiş çalışma dalı)
- Başlangıç HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`
- Bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (bu oturumda kod commit'i oluşturulmadı)
- Uzak `ANDROID_NATIVE` HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` — `git fetch` ile doğrulandı, yerel HEAD ile aynı; ileri/geri fark yok.
- Çalışma ağacı başlangıçta temizdi (`git status --short` boş).

**5. Çalışmanın amacı**
- Zorunlu üç dosyayı okumak, eksik olan Work Log dosyasını oluşturmak.
- Git durumunu (dal, HEAD SHA, uzak HEAD, temizlik) doğrulamak.
- Faz 0 kabul kapısının gerçek durumunu tespit etmek ve bu oturum için görev verilmediğini kayda geçirmek.

**6. Yapılan işlemler**
- `git branch --show-current`, `git rev-parse HEAD`, `git log --oneline`, `git status --short` çalıştırıldı.
- `git fetch` (uzak `ANDROID_NATIVE`) yapıldı; `FETCH_HEAD`, yerel HEAD ve merge-base karşılaştırıldı.
- Uzak dalda ve yerelde `docs/*worklog*` arandı: **bulunamadı**; dosya bu oturumda oluşturuldu.
- Roadmap (1509 satır), baseline (98 satır) ve parity test matrix (77 satır) okundu.
- Android test ağacı listelendi (A6 maddesinin güncel durumunu doğrulamak için).
- Faz 0 kontrol listesindeki `src/server/persistence/**` maddesi ile FILE_MAP'teki mevcut server-only sınıflandırması karşılaştırıldı.

**7. İncelenen veya değiştirilen dosyalar**
- İncelendi: `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`
- İncelendi: `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md`
- İncelendi: `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md`
- İncelendi: `docs/ANDROID_NATIVE_HTML_FILE_MAP.md` (grep ile server-only satırları: 47, 48, 67)
- Oluşturuldu: `docs/ANDROID_NATIVE_HTML_WORKLOG.md` (bu dosya)
- Güncellendi: `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` — Faz 0'da tek satır: `src/server/persistence/**` sınıflandırma maddesi `[ ]` → `[x]` (kanıt: FILE_MAP §47–48 ve §67 bu sınıflandırmayı zaten içeriyor; roadmap §1323 aynı kararı tekrarlıyor). Başka hiçbir görev, durum veya aşama değiştirilmedi.
- Değiştirilmedi: `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` (yeni referans kanıtı üretilmedi).

**8. HTML – Android karşılaştırma sonuçları**
- Bu oturumda yeni davranışsal karşılaştırma yapılmadı; hiçbir HTML veya Android uygulaması çalıştırılmadı.
- Baseline §3 bulguları (B0-01 … B0-09) ve §4 modül durumları bu oturumda değişmedi; geçerliliğini koruyor.
- Doğrulanan tek yeni statik tespit: A6 kapsamındaki eski Capacitor test kalıntıları hâlâ mevcut —
  `android/app/src/test/java/com/getcapacitor/myapp/ExampleUnitTest.java` ve
  `android/app/src/androidTest/java/com/getcapacitor/myapp/ExampleInstrumentedTest.java`.
  Kanıt düzeyi: DOĞRULANDI (dosya varlığı, HEAD `6b85eaa`). Davranış etkisi bu oturumda test edilmedi.

**9. Çalıştırılan testler ve gerçek sonuçları**
- **Hiçbir test çalıştırılmadı.**
- Çalıştırılmayanlar: `cd android && ./gradlew :app:testDebugUnitTest`, `./gradlew :app:assembleDebug`, `./gradlew :app:connectedDebugAndroidTest`, HTML `npm test` ve Playwright E2E.
- Neden: Bu oturumda uygulama kodu değişmedi ve bu çalışma ortamında Android SDK/Gradle bağımlılıkları kurulu değil; test yürütümü talep edilmedi.
- Bu oturum için "testler geçti" beyanı yoktur.

**10. Yeni bulunan sorunlar**
- **W-01 (giderildi):** Zorunlu üçüncü dosya `docs/ANDROID_NATIVE_HTML_WORKLOG.md` repoda yoktu (yerelde ve uzak `ANDROID_NATIVE` üzerinde doğrulandı). Bu dosya oluşturuldu. Mevcut roadmap/baseline içeriği yeniden yazılmadı.
- **W-02 (giderildi):** Roadmap Faz 0'da `src/server/persistence/**` ve `src/server/persistent-store/**` maddesi işaretsizdi; oysa aynı sınıflandırma FILE_MAP §47–48/§67 ve roadmap §1323'te zaten kayıtlı. Üç dosya arasındaki bu tek tutarsızlık, yalnızca o kontrol kutusu işaretlenerek giderildi.
- **W-03 (açık, bilgi):** `6b85eaa` commit'i ("docs(android): close phase 0 server-only classification") **boş commit**'tir; hiçbir dosya değiştirmiyor (`git log --stat` ile doğrulandı). Bu nedenle söz konusu kapanışın kanıtı commit diff'i değil, FILE_MAP ve roadmap §1323 metinleridir. Kanıt düzeyi: DOĞRULANDI (commit diff'i boş), ancak "bu commit ile kapatıldı" iddiası commit içeriğiyle desteklenmiyor.
- **A6 (mevcut roadmap maddesi, hâlâ açık):** Eski `com.getcapacitor.myapp` test dosyaları HEAD'de duruyor; yeni bir bulgu değil, A6 kapsamında ele alınacak.
- Yeni ve roadmap'te karşılığı olmayan başka bir bulgu tespit edilmedi; A1–A15 dışında mükerrer görev açılmadı.

**11. Alınan kararlar**
- Bu oturumda uygulama kodu, Room/DAO, Gradle veya CI değiştirilmedi; kapsam yalnızca dokümantasyon durumu ve Work Log başlatma olarak tutuldu.
- Baseline dosyasına dokunulmadı: yeni referans SHA veya yeni doğrulanmış başlangıç bilgisi üretilmedi.
- Roadmap'te yalnızca kanıtı zaten mevcut olan tek kontrol kutusu güncellendi; hiçbir görev durumu TAMAMLANDI'ya çekilmedi.
- Faz 1'e geçiş kapısı kapalı tutuldu.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı (kullanıcı commit/push yetkisi vermedi). Bu oturumun değişiklikleri çalışma ağacında bekliyor:
  - `docs/ANDROID_NATIVE_HTML_WORKLOG.md` (yeni dosya)
  - `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` (1 satır işaretleme)

**13. Tamamlanmayan işler**
- Faz 0'ın açık kalan maddeleri (baseline §6 ile aynı):
  - Aynı fixture veri seti için web çıktılarının (library state, profile metrics, recommendation scores, taste metrics, relationship edges) kaydedilmesi.
  - JSON v1–v4, sezon/bölüm, favori kişi, tombstone, hidden/disliked ve çoklu profil fixture'larının oluşturulması.
  - Her modül için ekran görüntüsü ve davranış checklist'i.
  - HTML ve Android test komutlarının çalıştırılıp sonuçlarının kaydedilmesi.
- Roadmap Faz 1–13 uygulama işleri: hiçbiri bu oturumda başlatılmadı.

**14. Aşama kabul kararı**
- **BEKLİYOR.** Faz 0'ın statik envanter kısmı tamam, ancak referans fixture üretimi ve test yürütümü yapılmadığı için kapı açılmadı. Faz 1'e geçilmedi.

**15. Bir sonraki oturumun somut başlangıç görevi**
- Oturum görevi bu oturumda verilmedi (talimat şablonundaki görev alanı boştu). Varsayılan öneri: Faz 0'ın kalan ilk iki maddesi —
  (a) `src/app/profile-backup.ts`, `src/core/backup-file.ts` ve ilgili codec'lerin gerçek çıktısıyla JSON v1–v4 fixture'larının üretilmesi,
  (b) bu fixture'ların `android/app/src/test/resources/parity/` altına anonim olarak eklenmesi ve Android codec round-trip testinin çalıştırılması.
  Kullanıcı farklı bir görev verirse, o görevin hangi faza ait olduğu belirlenip kapsam dar tutulacaktır.

---

## Oturum 2 — 2026-12-05 — Faz 0 tamamlama: HTML test altyapısı, referans fonksiyonlar ve gerçek fixture üretimi

**1. Oturum numarası:** 2

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 0 — Referans doğrulama ve parity baseline tamamlama

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920` (uzak `ANDROID_NATIVE` türevi)
- Başlangıç HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`
- Uzak `ANDROID_NATIVE` HEAD: aynı (`git fetch` ile doğrulandı)
- Bitiş HEAD: kod commit'i oluşturulmadı; değişiklikler çalışma ağacında

**5. Çalışmanın amacı**
Faz 0'ın açık maddelerini kanıta dayalı kapatmak: HTML test altyapısını doğrulamak, referans fonksiyonları haritalamak, beklenen değerleri HTML kodunu **çalıştırarak** üretmek, yedi modül için davranış kontrol listesi hazırlamak ve A2 farkını referans fixture ile belgelemek. Android uygulama kodu değiştirilmedi, Faz 1'e geçilmedi.

**6. Yapılan işlemler**
- `npm ci` ile bağımlılıklar kuruldu (lockfile korundu); `node_modules` checkpoint dışıdır.
- HTML test komutu doğrulandı: `npm test` → `node scripts/run-tests.mjs unit`, 112 dosya, glob tabanlı keşif, `--test-concurrency=1`, `data/` sha256 guard.
- Tüm birim testleri çalıştırıldı: **1085 test, 1083 pass, 2 fail, 0 skipped** (~240 sn).
- 11 davranış alanı için HTML dosya/fonksiyon/test eşlemesi çıkarıldı.
- `scripts/generate-parity-fixtures.ts` yazıldı; 12 fixture gerçek HTML fonksiyonlarıyla üretildi (12/12).
- Üretim sırasında 5 hata bulundu ve düzeltildi (aşağıda §10).
- Yedi modül için davranış kontrol listesi yazıldı (ekran görüntüsü üretilmedi).
- Roadmap Faz 0 maddeleri gerçek duruma göre işaretlendi; baseline'a §8 eklendi.

**7. İncelenen veya değiştirilen dosyalar**

İncelenen HTML kaynakları (başlıca):
- `src/core/item-effective-state.ts`, `src/core/keys.ts`, `src/core/user-data-merge.ts`, `src/core/duplicate-detector.ts`, `src/core/season-progress.ts`, `src/core/backup-file.ts`
- `src/core/media/backup-parse.ts`, `document-normalize.ts`, `document-types.ts`
- `src/modules/library/client-service.ts`, `src/modules/library/*`, `src/app/module-registry.ts`, `src/app/module-ids.ts`
- `src/core/taste/profile-aggregator.ts`, `feature-extractor.ts`, `taxonomy.ts`, `types.ts`
- `src/core/relationship-explorer.ts`, `src/core/loved-similarity.ts`, `src/core/cinetrack-core.ts`, `src/core/scoring.ts`
- `src/components/Stats.tsx` (profil istatistiklerinin UI içinde hesaplandığı doğrulandı)
- `tests/**` (112 dosya listesi, ilgili test dosyaları tek tek)

Oluşturulan dosyalar:
- `scripts/generate-parity-fixtures.ts`
- `android/app/src/test/resources/parity/p-001.json` … `p-012.json`, `p000-fixture-manifest.json`
- `docs/ANDROID_NATIVE_HTML_REFERENCE_FUNCTIONS.md`
- `docs/ANDROID_NATIVE_PARITY_FIXTURES.md`
- `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md`

Güncellenen dosyalar:
- `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` (Faz 0 maddeleri + Faz 0 kanıt bloğu)
- `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` (§8 yeni kanıtlar; eski SHA'lar değiştirilmedi)
- `docs/ANDROID_NATIVE_HTML_WORKLOG.md` (bu kayıt)

Değiştirilmeyenler: Android uygulama kaynak kodu, Room/DAO, Gradle, CI, HTML `master` içeriği.

**8. HTML – Android karşılaştırma sonuçları**
- **A2 DOĞRULANDI:** HTML `ClientLibraryService` üzerinde save → set-status → rate → remove zincirinde `hidden`/`disliked` değişmedi (P-003). Android `saveItem`/`setWatchStatus` tercihleri temizliyor (baseline B0-02, kod okuması). Fark korunuyor; düzeltme Faz 1.
- **Etkin durum:** HTML önceliği `disliked > hidden > saved > available`; P-001 ile 6 anahtar için gerçek çıktı kaydedildi.
- **Tombstone:** HTML merge'de tombstone daha yeniyse kayıt dönmüyor; kayıt daha yeniyse dönüyor (P-004). Ancak HTML'in kendi testi `f7-3-cloud-sync-retry` bu davranışı **başaramıyor** (B0-10) — çelişki raporlandı.
- **Duplicate:** HTML "Blade Runner" ile "Blade Runner 2049"u aday olarak işaretliyor (P-005) — Android aynı eşiği uygulamalı veya farkı belgelemeli.
- **İlişki grafiği:** relationships modu `sourceKey` olmadan boş dönüyor (B0-13); Android hedefi bu sözleşmeyi bilmeli.
- **Profil istatistikleri:** HTML'de saf fonksiyon yok (B0-12) → parity fixture'ı üretilemedi.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `npm ci` | Başarılı (exit 0) |
| `npm test` | **FAIL (exit 1): 1085 test / 1083 pass / 2 fail / 0 skipped / 0 todo**, ~240 sn; `data/` guard OK |
| `node_modules/.bin/tsx scripts/generate-parity-fixtures.ts` | Başarılı: 12/12 fixture |
| Playwright E2E (`npm run test:e2e`) | **Çalıştırılmadı** (tarayıcı/sunucu başlatılmadı) |
| Android `./gradlew :app:testDebugUnitTest` | **Çalıştırılmadı** (Android SDK/Gradle kurulu değil; kod değişmedi) |

Başarısız testler:
1. `tests/f7-3-cloud-sync-retry.test.mjs:490` — "tur sürerken silinen kayıt uygulanan sonuçla geri gelmez" → `AssertionError: 1 !== 0`.
2. `tests/user-data-payload.test.mjs:18` — `TypeError: Cannot read properties of undefined (reading 'movie:88')`.

Her iki hata HTML master'da mevcut; bu oturumda **düzeltilmedi** (referans dal değiştirilmiyor).

**10. Yeni bulunan sorunlar (üretim sırasında bulunan ve düzeltilen üretici hataları dahil)**
- **Üretici hatası 1:** `resolveEffectiveItemState` girdisi `{ savedItems }` bekliyor; ilk denemede `{ items }` verildiği için tüm durumlar `available` çıktı. Düzeltildi, P-001 yeniden üretildi.
- **Üretici hatası 2:** P-004'te "yeniden ekleme kazanır" senaryosu, tombstone zaman damgası `Date.now()` sonrasında kaldığı için yanlış sonuç verdi. Sabit tarihler (`2026-11-20` tombstone, `2026-11-25` kayıt) kullanıldı.
- **Üretici hatası 3:** P-002'de `makeMediaKey({ mediaKey: 'tv:550' })` `id` alanı olmadığı için `tv:` üretiyordu; girdi `{ id, mediaKey }` ve açık `(type, id)` biçimlerine ayrıldı.
- **Üretici hatası 4:** P-011'de metrik alanları yanlış okundu (`value`/`confidence` yerine gerçek alanlar `metricId`/`affinity`/`evidence.*`). Düzeltildi.
- **Üretici hatası 5:** P-012'de `sourceKey` verilmediği için graf boş dönüyordu; ayrıca encoding portu kaydı (`src/services/core-adapters.ts`) eksikti. İkisi de düzeltildi.
- **B0-10:** HTML tombstone/merge testi başarısız (yukarıda).
- **B0-11:** HTML payload testi başarısız (yukarıda).
- **B0-12:** Profil istatistikleri `Stats.tsx` UI `useMemo` içinde; saf domain fonksiyonu yok.
- **B0-13:** İlişki grafiği `sourceKey` ve encoding portuna bağımlı; sözleşme Android'de açıkça kurulmalı.
- Yeni A1–A15 mükerrer görev açılmadı; B0-10/B0-11 baseline'a yeni bulgu olarak eklendi.

**11. Alınan kararlar**
- Beklenen değerler yalnızca gerçek HTML fonksiyonları çalıştırılarak üretildi; elle yazılmadı.
- Üretilemeyen alanlar (top-N sıralama, profil istatistikleri, ring yaşam döngüsü, ekran görüntüleri) **açıkça eksik** olarak belgelendi, tahmini değer yazılmadı.
- Android kaynak koduna dokunulmadı; A2 düzeltmesi Faz 1'e bırakıldı.
- HTML master'da test düzeltmesi yapılmadı (kapsam dışı ve referans dal).
- Fixture'lar `android/app/src/test/resources/parity/` altında tutuldu (uygulama kodu değil, test kaynağı).
- Faz 0 kabul edilmedi; Faz 1'e geçilmedi.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı (kullanıcı commit/push yetkisi vermedi).
- Çalışma ağacındaki değişiklikler: 3 yeni doküman, 1 yeni üretici script, 13 yeni fixture dosyası, roadmap + baseline güncellemesi, bu worklog kaydı.

**13. Tamamlanmayan işler**
- Ekran görüntüleri (7 modül) — tarayıcı/çalışan uygulama kullanılmadı.
- Profil istatistikleri fixture'ı (B0-12 nedeniyle).
- Tam top-N öneri sıralaması fixture'ı (canlı TMDB aday havuzu gerekir).
- Zevk haritası ring yaşam döngüsü fixture'ı.
- `docs/ANDROID_NATIVE_HTML_PARITY.md` tarihsel raporunun etiket düzeltmesi.
- Android tarafında fixture'ları okuyan JVM testleri (Faz 1 kapsamı).

**14. Aşama kabul kararı**
- **BEKLİYOR.** Faz 0'ın statik envanteri, test altyapısı doğrulaması, 12 fixture, referans fonksiyon haritası ve modül davranış checklist'i tamam. Ancak ekran görüntüleri, profil istatistikleri ve top-N sıralama kanıtı eksik olduğundan kabul kriterlerinin tamamı karşılanmadı. **Faz 1 kapısı kapalı.**

**15. Bir sonraki oturumun somut başlangıç görevi**
- Faz 0'ı kapatmak için: (a) HTML uygulamasını yerel olarak çalıştırıp yedi modülün ekran görüntülerini almak (aynı viewport/density/tema) ve `ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md`'ye bağlamak, (b) `src/components/Stats.tsx` içindeki profil istatistiği hesabını saf fonksiyona çıkarmadan yeniden üretilebilir bir fixture tanımlamak veya bu maddeyi Faz 7'ye bağımlı olarak kapatmak, (c) top-N öneri sıralaması için kaydedilmiş (offline) bir aday havuzu fixture'ı üretmek.
- Kullanıcı Faz 1'i açıkça onaylarsa ilk uygulama işi A2: `CinethosLocalRepository.setWatchStatus`/`saveItem` içindeki `hidden`/`disliked` temizliğinin kaldırılması ve P-003 fixture'ıyla differential test.

---

## Oturum 3 — 2026-12-05 — Faz 0: eksik referansların tamamlanması ve kabul öncesi doğrulama

**1. Oturum numarası:** 3

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 0 — eksik referansların tamamlanması ve kabul öncesi doğrulama (Android kodu değiştirilmedi, Faz 1 başlatılmadı)

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920` (uzak `ANDROID_NATIVE` türevi)
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`
- Uzak `ANDROID_NATIVE`: `cloud_git fetch` ile doğrulandı; aynı commit. Çalışma ağacında Oturum 2/3 değişiklikleri (commit edilmedi).
- HTML referans dalı `master` = `051a746068169f27ffad69e705b6c6e2ab81c59e` (GitHub API ile doğrulandı, 2026-11-29).

**5. Çalışmanın amacı**
- İki başarısız HTML testinin kök nedenini bulmak ve master ile karşılaştırmak.
- Yedi modülün ekran görüntülerini gerçekten çalışan HTML uygulamasından üretmek.
- Profil metrikleri ve top-N öneri sıralaması için gerçek referans üretmek.
- P-001…P-014 bütünlüğünü/determinizmini doğrulamak ve Faz 0 kabul değerlendirmesi yapmak.

**6. Yapılan işlemler**
- Git durumu, branch, HEAD ve uzak HEAD doğrulandı; `cloud_git fetch` sonrası fark yok.
- `tests/user-data-payload.test.mjs` ve `tests/f7-3-cloud-sync-retry.test.mjs` tek tek çalıştırıldı; hata satırları ve stack trace kaydedildi.
- `TOMBSTONE_RETENTION_DAYS` (30) ve `normalizeDeletedKeys` incelendi; küçük bir tsx probu ile `2026-11-02` damgasının bugün `{}` döndüğü, `nowMs=2026-11-04` verildiğinde korunduğu doğrulandı.
- Saat dondurma preload'u (`/tmp/frozen-clock.cjs`) ile iki test dosyası `2026-11-30` ve `2026-12-01T18:00` anlarında çalıştırıldı; hepsi geçti.
- Master'daki test/payload dosyaları GitHub API ile okundu; `git diff 051a7460..HEAD` yalnızca 1 satır fark gösterdi (`625e590`, `movie:77` → `new Date()`).
- HTML dev sunucusu `npm run dev` ile çalıştırıldı (port 3002; önde 0.0.0.0:3000 loopback proxy). Playwright Chromium 159 headless shell kuruldu (`playwright install chromium`); sistem kütüphanesi eksikliği nedeniyle `install-deps` çalışmadı, ancak headless shell bu ortamda çalıştı.
- Demo katalogda (`TMDB_API_KEY` yok) yedi modül gezildi; kütüphaneye 11 içerik gerçek UI aksiyonlarıyla eklendi (5 izlendi, 2 izleniyor, 3 izlenecek, 1 ek izlendi).
- 23 ekran görüntüsü `docs/parity-reference/` altına kaydedildi (masaüstü 1280×900 → PNG 1016 px, mobil 390×844; boş/dolu/filtre/sekme/hata).
- `Stats` bileşeni `renderToStaticMarkup` ile SSR edilerek P-013 üretildi; render sırasında `Date` `2026-12-05T09:00:00.000Z`'ye sabitlendi.
- `scoreRecommendationPool` + `selectRecommendationBatch` sabit 12 adayla çalıştırılarak P-014 üretildi.
- Üreticide P-011'in `filter(...).slice(0,12)` kısıtı kaldırıldı; tüm metrik sözlüğü serileştirildi (35/35).
- Üretici arka arkaya iki kez çalıştırıldı; 15 JSON'un md5 değerleri karşılaştırıldı (fark 0). Manifest-dosya eşleşmesi ve JSON geçerliliği kontrol edildi.

**7. İncelenen veya değiştirilen dosyalar**
- İncelendi: `src/core/media/document-normalize.ts`, `src/core/media/types.ts`, `src/core/media/document-types.ts`, `src/app/user-data-payload.ts`, `src/app/server-sync.ts`, `src/app/persistence/remote-document-merge.ts`, `src/components/Stats.tsx`, `src/utils/helpers.ts`, `src/core/exporters.ts`, `src/modules/recommendations/pipeline.ts`, `src/core/cinetrack-core.ts`, `src/services/api-client.ts`, `src/server/config.ts`, `src/server/security.ts`, `src/app/module-registry.ts`, `src/app/module-ids.ts`.
- Oluşturuldu: `docs/parity-reference/` (23 PNG), `android/app/src/test/resources/parity/p-013.json`, `p-014.json`.
- Güncellendi: `scripts/generate-parity-fixtures.ts` (P-013/P-014 + P-011 tam sözlük).
- Güncellendi (doküman): roadmap Faz 0, baseline §9, bu Work Log, `ANDROID_NATIVE_PARITY_FIXTURES.md`, `ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` (§9 katalog), `ANDROID_NATIVE_HTML_REFERENCE_FUNCTIONS.md` (§2.9/§2.10/§2.12/§3), `ANDROID_NATIVE_HTML_PARITY.md` (etiket düzeltme notu).
- Değiştirilmedi: Android uygulama kaynak kodu, Room/DAO, Gradle, CI, HTML `src/` kodu, başarısız testler.

**8. HTML – Android karşılaştırma sonuçları**
- **B0-14 (yeni, doğrulandı):** İki test hatası tombstone 30 günlük saklama penceresi + sabit Kasım 2026 damgalarından kaynaklanıyor. Saat dondurulduğunda geçiyorlar. Kod regresyonu değil; master'da da mevcut.
- **B0-15 (yeni, doğrulandı):** `targetTotal` dengeli seçimde sert üst sınır değil — 5 istendi, 9 döndü (P-014).
- **B0-16 (düzeltildi):** P-011 eski hali 35 metriğin yalnız 1'ini yazıyordu; üretici düzeltildi, 35/35.
- **B0-17 (yeni, doğrulandı):** "Sinema Kimliğim" sekmesi kanonik sunucu profili ister; demo profilde "Profil bulunamadı". Poster Duvarı ve metrik fixture'ı çalışıyor.
- **Ekran görüntüleri:** 7 modülün ana ekranı + boş durum + 4 etkileşim/hata görüntüsü + 3 mobil görüntü üretildi. Görüntüler incelendi; ana sayfa metrikleri (2 izleniyor / 3 izlenecek / 6 izlendi), zevk haritası ring sayaçları (0/6/29) ve ilişki grafiği (3 düğüm, 3 bağ) beklenen verilerle tutarlı.
- **A2:** P-003 referansı değişmedi; Android kodu değiştirilmedi, düzeltme Faz 1'de.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `node --test tests/user-data-payload.test.mjs` | 2 test / 1 pass / **1 fail** (`TypeError ... 'movie:88'`) |
| `node --test --test-name-pattern="tur sürerken silinen" tests/f7-3-cloud-sync-retry.test.mjs` | **1 fail** (`1 !== 0`) |
| Aynı iki dosya, `FIXED_NOW=2026-11-30` | 18 test / **18 pass** |
| `user-data-payload`, `FIXED_NOW=2026-12-01T18:00` | 2/2 pass |
| `npm test` (112 dosya) | **FAIL — aynı 2 test**; `[data-guard] OK: data/ değişmedi` (toplam sayılar Oturum 2 ile aynı: 1085/1083/2) |
| `node_modules/.bin/tsx scripts/generate-parity-fixtures.ts` | **14/14 üretildi**, hata 0 |
| İkinci üretim + md5 | **fark 0 (deterministik)** |
| Playwright ekran görüntüleri | 23 PNG üretildi ve görsel olarak kontrol edildi |
| `npx tsc --noEmit` | **Bu oturumda çalıştırılmadı** (src değişmedi; `scripts/` tsconfig kapsamı dışında) |
| Android Gradle testleri | **Çalıştırılmadı** (Android SDK/Gradle bu ortamda yok; kod değişmedi) |

**10. Yeni bulunan sorunlar**
- **B0-14:** Zamana bağlı tombstone test kırılganlığı (iki testin kök nedeni). HTML master'da da var; testler düzeltilmedi.
- **B0-15:** `targetTotal` sert üst sınır değil (P-014: 5 → 9).
- **B0-16:** P-011 eksik metrik kapsamı (1/35) — üretici düzeltildi.
- **B0-17:** "Sinema Kimliğim" sunucu profili olmadan hata veriyor (demo profil); hata ekran görüntüsü kaydedildi.
- **Ortam notu (bulgu değil):** Playwright `install-deps` sudo engeli nedeniyle çalışmadı; headless shell yine de çalıştı. Preview tüneli 0.0.0.0 bağlanmayı gerektirdiği için uygulama 127.0.0.1:3002'de, 0.0.0.0:3000 loopback proxy arkasında çalıştırıldı; böylece `CINETRACK_TOKEN` zorunluluğu doğmadı. Bu yalnızca yerel referans üretimi içindir, ürüne ait bir değişiklik değildir.
- Yeni A1–A15 mükerrer görev açılmadı.

**11. Alınan kararlar**
- Başarısız testler **değiştirilmedi ve devre dışı bırakılmadı**; referans dal korunuyor. Kök neden baseline bulgusu olarak kaydedildi.
- Ekran görüntüleri gerçek çalışan uygulamadan alındı; üretilmeyen görüntüler (açık tema, ≥840dp, fontScale 1.3) açıkça eksik yazıldı.
- Profil metrikleri için hesaplama yeniden yazılmadı; gerçek `Stats` bileşeni render edildi. Render saati sabitlendi ve bu bağımlılık belgelendi.
- Top-N için canlı TMDB yerine sabit çevrimdışı aday havuzu kullanıldı; skor bileşenleri değil nihai sıralama/seçim kaydedildi.
- P-011 yalnızca eksik kapsamı tamamlamak için genişletildi; diğer fixture'lar gereksiz yere değiştirilmedi.
- Android kaynak koduna ve HTML `src/` koduna dokunulmadı.
- Faz 0 **KABUL** edildi; Faz 1 kullanıcı onayı olmadan başlatılmadı.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı (yetki verilmedi). Değişiklikler çalışma ağacında:
  - `docs/parity-reference/` (23 yeni PNG)
  - `android/app/src/test/resources/parity/p-013.json`, `p-014.json`, güncellenmiş `p-011.json` ve manifest
  - `scripts/generate-parity-fixtures.ts` (yeni dosya; Oturum 2'de oluşturulmuştu, Oturum 3'te genişletildi)
  - 7 doküman güncellemesi (roadmap, baseline, worklog, fixture kataloğu, checklist, referans haritası, parity raporu notu)

**13. Tamamlanmayan işler**
- Zevk haritası ring yaşam döngüsü fixture'ı (Faz 8).
- Açık tema, ≥840dp geniş ekran ve fontScale 1.3 ekran görüntüleri (Faz 3/4).
- Android tarafında fixture tüketim testleri (Faz 1).
- `targetTotal` davranışının Android'de birebir eşlenmesi (Faz 5).
- XLSX/CSV çıktı parity'si (Faz 12).
- `npm test` içindeki iki zamana bağlı testin HTML tarafında düzeltilmesi (kapsam dışı; referans dal).

**14. Aşama kabul kararı**
- **KABUL (Faz 0).** Zorunlu referanslar (kütüphane/veri, JSON v1–v4, profil metrikleri, top-N, ilişki grafiği), yedi modül ekran görüntüsü + davranış checklist'i, test altyapısı ve iki hatanın kök nedeni tamamlandı. Fixture'lar deterministik ve geçerli. **Faz 1 kapısı açıldı, ancak bu oturumda Faz 1 başlatılmadı; Android kodu değiştirilmedi.**

**15. Bir sonraki oturumun somut başlangıç görevi**
- Kullanıcı Faz 1 onayı verirse ilk iş A2 düzeltmesidir: `CinethosLocalRepository.saveItem`/`setWatchStatus` içindeki `hidden`/`disliked` temizliğinin kaldırılması ve P-003 fixture'ıyla differential test; ardından Room/veri sözleşmesi testleri.
- Onay verilmezse Faz 0 kapsamındaki açık referanslar (ring lifecycle fixture'ı, açık tema/840dp görüntüleri) tamamlanabilir. Android uygulama koduna onay olmadan dokunulmaz.

---

## Oturum 4 — 2026-12-05 — Faz 0 dokümantasyon düzeltmesi (salt doküman)

**1. Oturum numarası:** 4

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 0 — dokümantasyon düzeltmesi (uygulama işi yok; Faz 1 başlatılmadı)

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (bu oturumda commit oluşturulmadı)
- Uzak `ANDROID_NATIVE`: aynı commit; uzak `master`: `051a746068169f27ffad69e705b6c6e2ab81c59e` (değişmedi)

**5. Çalışmanın amacı**
Salt okunur doğrulama raporunda tespit edilen iki dokümantasyon sorununu düzeltmek: (a) roadmap'te parity fixture çıktısının "henüz üretilmedi" diyen eski ifadesi, (b) PNG yakalama standardının tüm görüntülere genellenmesi.

**6. Yapılan işlemler**
- Üç temel doküman (roadmap, baseline, worklog) ve checklist §9 yeniden okundu.
- Roadmap Faz 0 "Çıktılar" listesindeki fixture satırı 14 fixture + manifest üretildiğini belirtecek şekilde düzeltildi.
- Roadmap'in ekran görüntüsü maddesi ve checklist §9 yakalama standardı gerçek dosya ölçülerine göre düzeltildi (20 tam sayfa 1016 px; üç viewport yakalaması).
- Baseline §9.2'nin altına, önceki kaydı silmeyen ek bir düzeltme notu eklendi.
- Düzeltme öncesi/sonrası fixture ve PNG md5'leri karşılaştırıldı.

**7. İncelenen veya değiştirilen dosyalar**
- Değiştirildi: `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` (2 satır), `docs/ANDROID_NATIVE_MODULE_BEHAVIOR_CHECKLIST.md` (2 paragraf), `docs/ANDROID_NATIVE_HTML_PARITY_BASELINE.md` (1 ek düzeltme notu).
- Eklendi: bu Oturum 4 kaydı (`docs/ANDROID_NATIVE_HTML_WORKLOG.md` sonuna).
- Değiştirilmedi: 14 fixture JSON'u, `p000-fixture-manifest.json`, 23 PNG, `scripts/generate-parity-fixtures.ts`, Android uygulama kaynak kodu, HTML `src/`/`tests/`, önceki oturum kayıtları.

**8. HTML – Android karşılaştırma sonuçları**
- Bu oturumda yeni davranışsal karşılaştırma yapılmadı. Baseline §3–§9 bulguları ve Faz 0 KABUL kararı aynen geçerlidir.
- Düzeltilen tek içerik: görüntü yakalama ölçüleri ve fixture üretim durumu. Beklenen değerler, fixture içerikleri ve Android davranış farkları (B0-02/A2) etkilenmedi.

**9. Çalıştırılan testler ve gerçek sonuçları**
- **Hiçbir test çalıştırılmadı** (kod değişmedi; HTML/Android testi kapsam dışı).
- Yalnızca bütünlük kontrolü yapıldı: 38 dosyanın (15 JSON + 23 PNG) md5 değerleri düzeltme öncesi ve sonrası **birebir aynı**.
- Android Gradle testleri bu ortamda çalıştırılamadı (SDK/Gradle yok); "geçti" beyanı yoktur.

**10. Yeni bulunan sorunlar**
- D-01 (giderildi): Roadmap "Çıktılar" listesinde fixture'ların üretilmediğini söyleyen satır 14 fixture ile çelişiyordu.
- D-02 (giderildi): "Tüm görüntüler 1280×900/tam sayfa/1016 px" genellemesi üç dosya için yanlıştı (`03-library-empty-1280.png` 1024×768, `04-taste-empty-1280.png` 1024×768, `04-taste-identity-error-1280.png` 1280×900).
- Yeni davranış veya parity bulgusu yok; A1–A15 kapsamında yeni görev açılmadı.

**11. Alınan kararlar**
- Üç görüntü yeniden üretilmedi (talimat gereği); yalnızca doküman ifadeleri gerçek ölçülere göre düzeltildi.
- Önceki oturum kayıtları silinmedi; baseline'daki düzeltme ek not olarak, worklog'da yeni oturum kaydı olarak tutuldu.
- Fixture JSON'ları, manifest, PNG'ler ve üretici script değiştirilmedi.
- Android uygulama koduna ve HTML master'a dokunulmadı; Faz 1 başlatılmadı.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı (yetki verilmedi). Değişiklikler çalışma ağacında: roadmap, checklist, baseline (ek not) ve bu worklog kaydı.

**13. Tamamlanmayan işler**
- Faz 0 kapsamındaki açık referanslar değişmedi: ring lifecycle fixture'ı (Faz 8), açık tema/≥840dp/fontScale 1.3 görüntüleri (Faz 3/4), Android fixture tüketim testleri (Faz 1), `targetTotal` eşlemesi (Faz 5), XLSX parity (Faz 12).

**14. Aşama kabul kararı**
- **KABUL (dokümantasyon düzeltmesi).** İki dokümantasyon sorunu giderildi ve fixture/PNG bütünlüğü korundu. Bu kayıt yalnız Faz 0 dokümantasyonu kapsamındadır; **Faz 1 için yetki verilmemiştir ve başlatılmamıştır.**

**15. Bir sonraki oturumun somut başlangıç görevi**
- Faz 1 için açık kullanıcı onayı bekleniyor. Onay verilirse ilk iş A2 düzeltmesi ve P-003 differential testidir; onay verilmezse Faz 0 açık referansları (ring lifecycle, tema/geniş ekran görüntüleri) tamamlanabilir.

---

## Oturum 5 — 2026-12-05 — Faz 1 / A2 davranış eşitlemesi

**1. Oturum numarası:** 5

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — A2 (izleme durumu ile hidden/disliked tercihlerinin bağımsızlığı)

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit oluşturulmadı)
- Uzak `master`: `051a746068169f27ffad69e705b6c6e2ab81c59e` (değişmedi)
- Çalışma ağacı: Faz 0'dan kalan 3 modified + 43 untracked yol korundu; hiçbir reset/checkout/clean yapılmadı.

**5. Çalışmanın amacı**
HTML `ClientLibraryService.saveItem` ve `setItemStatus` hidden/disliked tercihlerine dokunmazken Android `CinethosLocalRepository` aynı işlemlerde bu tercihleri temizliyordu. A2 farkını dar kapsamla kapatmak ve P-003 fixture'ını gerçek bir Android testinde tüketmek.

**6. Yapılan işlemler**
- HTML `src/modules/library/client-service.ts` (`saveItem`, `rateItem`, `setItemStatus`, `removeItem`) ve `item-effective-state.ts` referansları; Android `CinethosLocalRepository`, `CinethosDao`, `LocalStore` ve mevcut testler incelendi.
- A2'nin çağrı yolları belirlendi: `saveItem` (arama/keşif → `TmdbCatalogGateway`, `CinethosApp`), `setWatchStatus` (`CinethosApp` durum değişimi), `setRating`, `setSpecialStatus`, `removeItem`.
- `setWatchStatus` içindeki hidden/disliked temizleme bloğu kaldırıldı; güncelleme tek `dao.upsertSavedItems` yazımına indirildi (profil yazımı kalmadı).
- `saveItem` içindeki `updateSpecialKey(..., null)` çağrısı kaldırıldı; hatalı "kaydetmek tercihleri temizler" KDoc maddesi düzeltildi.
- `removeItem` davranışına dokunulmadı (A2 kapsamı dışı, A10).
- Yeni `ParityP003Test.kt` yazıldı: fixture `parity/p-003.json` dosyasını sınıf yolundan okur, beklenen tercihleri Android çıktısıyla karşılaştırır.
- Test altyapısı kuruldu: Temurin JDK 21.0.13, Android cmdline-tools + platform 35 + build-tools 35.0.0, `android/local.properties` (gitignored).
- Testler çalıştırıldı; diferansiyel koşu için kod geçici olarak eski davranışa çevrildi, sonra birebir md5 ile geri yüklendi.

**7. İncelenen veya değiştirilen dosyalar**
- Değiştirildi: `android/app/src/main/java/app/cinethos/mobile/data/repository/CinethosLocalRepository.kt` (5 ekleme / 11 silme).
- Eklendi: `android/app/src/test/java/app/cinethos/mobile/data/repository/ParityP003Test.kt`.
- Eklendi (gitignored, yerel): `android/local.properties`.
- Doküman: roadmap A2 işleri + kanıt, baseline §10, bu kayıt.
- Değiştirilmedi: fixture JSON'ları, manifest, PNG'ler, HTML `src/`, Room şeması/entity/DAO, diğer modüller.

**8. HTML – Android karşılaştırma sonuçları**
- HTML `saveItem` → `commitWithTimestamps`: yalnız kayıt/durum/puan yazar; `preferences` dokunulmaz.
- HTML `setItemStatus` → mevcut puanı korur, tercih yazmaz. HTML `removeItem` yalnız tombstone yazar.
- Android artık `saveItem` ve `setWatchStatus` sırasında `preferences.hidden`/`disliked` alanlarına yazmıyor; P-003 beklenen JSON'u ile birebir eşleşti (`movie:680` hidden, `tv:1399` disliked, diğer tercihler boş/`false`).
- Kalan fark: Android `removeItem` hâlâ `updateSpecialKey(..., null)` çağırıyor → B0-18 (A10).

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...ParityP003Test"` | **BUILD SUCCESSFUL — 2 test / 0 failure / 0 error** |
| Diferansiyel: eski A2 davranışıyla aynı test | **BUILD FAILED — 1 failure** (`expected:<hidden> but was:<null>`, `ParityP003Test.kt:59`) |
| Düzeltme geri yüklendikten sonra aynı test | **BUILD SUCCESSFUL — 2/2** |
| `./gradlew :app:testDebugUnitTest` (tüm unit paketi) | **BUILD SUCCESSFUL — 118 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **Çalıştırılmadı** (emülatör/cihaz yok) |
| `npm test` (HTML) | **Çalıştırılmadı** (HTML kodu değişmedi) |

8 skipped test: canlı TMDB/ağ gerektiren veya ortam koşulu bekleyen mevcut testler; bu oturumda değiştirilmedi.

**10. Yeni bulunan sorunlar**
- B0-18 (yeni): `removeItem` silme sonrası hidden/disliked temizliyor; HTML yalnız tombstone yazıyor. A2 sınırı gereği değiştirilmedi; A10 kapsamında ele alınmalı.
- B0-04 kısmen kapandı: `saveItem` artık tek DAO yazımı; silme yolu hâlâ iki adımlı.
- A2 testinde öneri havuzu dışlaması doğrulanmadı (Faz 5 kapsamı).

**11. Alınan kararlar**
- A2 yalnız `saveItem` + `setWatchStatus` (+ puanlama dokunulmuyor) ile sınırlandırıldı; `removeItem` değiştirilmedi.
- `setWatchStatus` tek DAO yazımına indirildiği için ayrı transaction gerekmiyor; Room tek yazımı atomiktir. Room kanonik yerel veritabanı olarak korunuyor; şema/DAO değişmedi.
- Test, beklenen değerleri fixture'dan okur; elle yazılmış beklenen değer yok.
- Diferansiyel kanıt için kod geçici olarak eski davranışa çevrildi ve md5 doğrulamasıyla birebir geri yüklendi.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı (yetki verilmedi). HEAD değişmedi: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacında: 1 modified Android kaynak dosyası, 1 yeni test dosyası, 3 doküman güncellemesi + bu kayıt.

**13. Tamamlanmayan işler**
- `removeItem` tercih temizliği (B0-18 → A10) ve tombstone yazımı parity'si.
- Öneri havuzu dışlamasının (hidden/disliked) Android'de test edilmesi (Faz 5).
- Instrumented testler ve gerçek cihaz doğrulaması.
- Faz 1'in diğer maddeleri (bileşik kimlik, JSON v1–v4 round-trip, duplicate merge, aktif profil akışları).

**14. Aşama kabul kararı**
- **KABUL (A2).** A2 davranışı HTML referansıyla eşitlendi; P-003 fixture'ı gerçek testte tüketildi ve karşılaştırıldı; diferansiyel koşu testin regresyonu yakaladığını gösterdi; tam Android unit paketi 118/0 ile geçti. Faz 2 başlatılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- Faz 1 içinde A10/B0-18: `removeItem` için tombstone yazımı + tercih korunumu ve tek Room transaction; P-003'ün silme ayağının test edilmesi. Ardından Faz 1 veri sözleşmesi maddeleri (bileşik kimlik, JSON v1–v4 round-trip).

---

## Oturum 6 — 2026-12-05 — Faz 1 / A10 silme + tombstone atomikliği

**1. Oturum numarası:** 6

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — A10 (silme işlemini tombstone ile atomik kaydet), B0-18 kapanışı

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit oluşturulmadı)
- Uzak `master`: `051a746068169f27ffad69e705b6c6e2ab81c59e` (değişmedi)
- Faz 0 ve A2 değişiklikleri korundu; reset/checkout/clean yapılmadı.

**5. Çalışmanın amacı**
Seçilen tek görev: `removeItem` kaydı silerken tombstone yazmıyor ve hidden/disliked temizliyordu; HTML `removeItem` yalnız kaydı siler, tombstone yazar, tercihlere dokunmaz. Silme + tombstone tek Room transaction'ına alınacak, P-003'ün silme ayağı test edilecek.

**6. Yapılan işlemler**
- HTML `ClientLibraryService.removeItem` (tombstone `applyTombstone(itemKey, now)`, `applySavedItems`, tercih yazımı yok) ve Android `removeItem`, `TombstoneEntity`, tombstone DAO metotları, `TmdbCatalogGateway` dışlama akışı incelendi.
- `CinethosDao.deleteSavedItemWithTombstone(...)`: `@Transaction` gövdesi; yalnız gerçekten silinen kayıt için tombstone yazar.
- `CinethosLocalRepository.removeItem`: yeni DAO metodunu kullanır, `updateSpecialKey(..., null)` çağrısı kaldırıldı, KDoc HTML sözleşmesine göre düzeltildi; `TombstoneEntity` import edildi.
- `ParityP003Test`'e `removeWritesTombstoneAndKeepsPreferences` eklendi: fixture `expected.tombstones` anahtarları, tercihlerin korunumu, tekrar silmede ikinci tombstone oluşmaması doğrulanır.
- İlk derleme hatası (`org.json.JSONObject.keys()` dönüş tipi) düzeltildi; testler yeniden çalıştırıldı.
- Diferansiyel: eski `removeItem` gövdesi geçici uygulandı, test kırmızıya düştü, dosya md5 ile birebir geri yüklendi.

**7. İncelenen veya değiştirilen dosyalar**
- Değiştirildi: `android/app/src/main/java/app/cinethos/mobile/data/local/dao/CinethosDao.kt`, `android/app/src/main/java/app/cinethos/mobile/data/repository/CinethosLocalRepository.kt`.
- Değiştirildi: `android/app/src/test/java/app/cinethos/mobile/data/repository/ParityP003Test.kt` (3. test eklendi).
- Doküman: roadmap A10 + Faz 1 maddesi, baseline §11, bu kayıt.
- Değiştirilmedi: fixture JSON'ları, manifest, PNG'ler, HTML `src/`, Room entity/şema sürümü, diğer Faz 1 görevleri.

**8. HTML – Android karşılaştırma sonuçları**
- HTML `removeItem`: `applyTombstone(key, now)` + `applySavedItems(next)`; `preferences` dokunulmaz.
- Android `removeItem`: tek Room transaction'ında `saved_items` silme + `tombstones` yazımı; profil tercihi yazımı yok. P-003 `expected.tombstones = {"movie:680": ...}` anahtarı ve `preferencesAfterOperations` eşleşti.
- Zaman damgası: Android `nowIso()` kullanır; fixture'daki sabit `2026-12-05T09:00:00.000Z` değeriyle birebir karşılaştırılmaz, anahtar ve dolu `deletedAt` doğrulanır.
- Kalan fark: `saveItem` yeniden eklemede tombstone'u çözmüyor (B0-19).

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...ParityP003Test"` | **BUILD SUCCESSFUL — 3 test / 0 failure / 0 error** |
| Diferansiyel: eski `removeItem` ile aynı test | **BUILD FAILED — 1 failure** (`expected:<[movie:680]> but was:<[]>`) |
| Düzeltme geri yüklendikten sonra | **BUILD SUCCESSFUL — 3/3** |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 119 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **Çalıştırılmadı** (emülatör/cihaz yok) |
| `npm test` (HTML) | **Çalıştırılmadı** (HTML kodu değişmedi) |

**10. Yeni bulunan sorunlar**
- B0-19 (yeni, açık): `saveItem` mevcut tombstone'u çözmüyor; HTML'de bilinçli yeniden ekleme `deleted_keys` girdisini kaldırır. Sonraki A10 adımı.
- A10'un diğer maddeleri açık: hata enjeksiyonlu rollback, JSON/MERGE/REPLACE_ALL round-trip, aynı ID film/dizi ayrımı, öneri havuzu dışlaması.
- İlk test derlemesi `JSONObject.keys()` tipi nedeniyle başarısız oldu; düzeltildi (test sayısı bu nedenle önce 2 göründü).

**11. Alınan kararlar**
- Silme + tombstone tek `@Transaction` DAO metodunda; repository yalnız bunu çağırır. Room kanonik veritabanı olarak korunur; şema sürümü değişmedi.
- Tercih temizliği tamamen kaldırıldı; tercih değişikliği yalnız açık `setSpecialStatus` aksiyonunda.
- Tombstone `deletedAt` için mevcut `nowIso()` kullanıldı; fixture zaman damgası sabit olduğundan test anahtar + dolu damga doğrular.
- Kapsam tek görevde tutuldu; yeniden ekleme/tombstone çözme (B0-19) sonraki oturuma bırakıldı.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacında: 2 modified Android kaynak dosyası, 1 modified test dosyası, 3 doküman güncellemesi + bu kayıt.

**13. Tamamlanmayan işler**
- B0-19: yeniden eklemede tombstone çözme (deterministik kural + test).
- A10 rollback/hata enjeksiyonu, JSON + MERGE/REPLACE_ALL round-trip, film/dizi aynı ID ve profil izolasyonu, öneri dışlama testi.
- Faz 1'in diğer maddeleri: bileşik kimlik, ID normalize/başlık fallback, JSON v1–v4 round-trip, aktif profil akışları, duplicate merge önizlemesi, favori oyuncu kapsamı.
- Instrumented testler / gerçek cihaz doğrulaması.

**14. Aşama kabul kararı**
- **KABUL (A10 removeItem ayağı / B0-18).** Silme + tombstone tek transaction'da, tercihler korunuyor; P-003 silme testi fixture ile eşleşiyor; diferansiyel eski davranışta kırılıyor; tam paket 119/0. A10'un tamamı ve Faz 1 kapanmadı; Faz 2 başlatılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- B0-19: `saveItem` bilinçli yeniden eklemede tombstone'u çözsün (HTML `deleted_keys` semantiği); ardından A10 round-trip/rollback testleri. Faz 1'in diğer maddeleri bundan sonra.

---

## Oturum 7 — 2026-12-05 — Faz 1 / A10 rollback ve hata enjeksiyonu testi

**1. Oturum numarası:** 7

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — A10 rollback/atomiklik testi (üretim kodu değişmedi)

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit yok)
- Yedekler yerinde: `~/cinethos-backups` (700) içinde 35 MB bundle ve 25 MB arşiv (600)
- Faz 0/A2/A10 değişiklikleri korundu; reset/checkout/clean/stash kullanılmadı.

**5. Çalışmanın amacı**
A10'un eksik kalan rollback kanıtını gerçek Room veritabanı üzerinde üretmek: tombstone yazımı başarısız olduğunda silmenin geri alındığını, tercihlerin ve diğer verilerin bozulmadığını göstermek.

**6. Yapılan işlemler**
- `CinethosDao.kt`, `CinethosLocalRepository.kt`, `CinethosDatabase` (v2, 7 entity), `TombstoneEntity`, `ParityP003Test` ve Gradle test yapılandırması (Robolectric 4.14.1, Room 2.6.1) incelendi.
- Hata enjeksiyonu için gerçek SQLite trigger seçildi: `BEFORE INSERT ON tombstones ... RAISE(ABORT)`; yalnız test profilinin `movie:680` anahtarını hedefler.
- Yeni `RemoveItemRollbackTest.kt` yazıldı: kayıt + `tv:680` (aynı ID farklı tür) + başka profil kaydı + hidden/disliked tercihleri seed edilir; trigger sonrası `removeItem` çağrılır.
- Başarı durumu da aynı testte doğrulanır: trigger kaldırıldıktan sonra `removeItem` başarılı olur, kayıt silinir, tek tombstone yazılır.
- Diferansiyel: `deleteSavedItemWithTombstone` üzerindeki `@Transaction` geçici kaldırıldı, test kırmızıya düştü, DAO md5 ile geri yüklendi.
- Tam Android unit paketi çalıştırıldı.

**7. İncelenen veya değiştirilen dosyalar**
- Eklendi: `android/app/src/test/java/app/cinethos/mobile/data/repository/RemoveItemRollbackTest.kt` (tek test).
- Doküman: roadmap A10 işi + ara kanıt, baseline §12, bu kayıt.
- Değiştirilmedi: üretim kodu (`CinethosDao.kt`, `CinethosLocalRepository.kt` içerikleri aynı kaldı), fixture'lar, PNG'ler, HTML `src/`.

**8. HTML – Android karşılaştırma sonuçları**
- HTML `removeItem` tek mantıksal işlemdir: kayıt listesini günceller ve tombstone yazar; yarıda hata olursa kayıt korunur (atomik yazım beklentisi).
- Android bunu Room `@Transaction` ile sağlıyor; hata enjeksiyonunda kayıt korunuyor, tombstone oluşmuyor. Davranış eşleşiyor.
- Yeni parity farkı bulunmadı.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...RemoveItemRollbackTest"` | **BUILD SUCCESSFUL — 1/1** |
| Diferansiyel: `@Transaction` kaldırılmış | **BUILD FAILED — 1 failure** (`Transaction geri alınmadı: saved item silinmiş`, satır 99) |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 120 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **Çalıştırılmadı** (emülatör/cihaz yok) |
| `npm test` (HTML) | **Çalıştırılmadı** (HTML kodu değişmedi) |

**10. Yeni bulunan sorunlar**
- Yeni parity bulgusu yok. A10'un kalan açıkları değişmedi: B0-19 (yeniden eklemede tombstone çözme), JSON/MERGE/REPLACE_ALL round-trip, öneri havuzu dışlaması.
- Not: ilk diferansiyel rapor okumasında XML'deki `find('failure')` truthiness hatası nedeniyle test "pass" göründü; ham rapordan doğru mesaj (`failures=1`, assertion mesajı) okunarak düzeltildi.

**11. Alınan kararlar**
- Hata enjeksiyonu üretim koduna hook eklemeden, gerçek SQLite trigger ile yapıldı.
- Trigger test sonunda `DROP TRIGGER` ile kaldırıldı; in-memory DB test başına yeni olduğu için diğer testlere sızmıyor.
- Rollback testi ayrı sınıfta tutuldu; A2/A10 mevcut testleri değiştirilmedi.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacında: 1 yeni test dosyası + 3 doküman güncellemesi (önceki değişiklikler korunarak).

**13. Tamamlanmayan işler**
- B0-19 yeniden ekleme/tombstone çözme.
- A10 JSON + MERGE/REPLACE_ALL round-trip ve öneri dışlama testi.
- Faz 1'in diğer maddeleri (bileşik kimlik, JSON v1–v4 round-trip, aktif profil, duplicate merge, favori oyuncular).
- Instrumented/emülatör testleri.

**14. Aşama kabul kararı**
- **KABUL (A10 rollback/atomiklik).** Gerçek Room transaction'ı ile tombstone hatasında silme geri alınıyor, tercihler ve diğer veriler korunuyor; diferansiyel test bunu kanıtlıyor; tam paket 120/0. Faz 2 başlatılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- B0-19: `saveItem` bilinçli yeniden eklemede tombstone'u deterministik çözsün (HTML `deleted_keys` semantiği) + test; ardından A10 round-trip testleri.

---

## Oturum 8 — 2026-12-05 — Faz 1 / B0-19 yeniden eklemede tombstone çözme

**1. Oturum numarası:** 8

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — A10 kapsamı / B0-19

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit yok)
- Phase 0/A2/A10 (Oturum 6-7) değişiklikleri korundu; yedeklere ve snapshot ref'lerine dokunulmadı.

**5. Çalışmanın amacı**
HTML'de bilinçli yeniden eklemenin `deleted_keys` girdisini kaldırması davranışını Android `saveItem`'a taşımak; yalnız ilgili tombstone'un çözülmesini ve diğer kayıtların korunmasını gerçek Room testiyle kanıtlamak.

**6. Yapılan işlemler**
- HTML tarafı okundu: `src/modules/library/service.ts:137` (`withoutTombstone`), `src/hooks/useLibraryController.ts:93-102` (`deletedKeys[itemKey]` silme), `src/modules/library/client-service.ts` `saveItem`/`removeItem`.
- Android tarafı okundu: `CinethosDao` tombstone metotları, `TombstoneEntity` (PK `profileId`+`mediaKey`), `CinethosLocalRepository.saveItem`/`removeItem`.
- `CinethosDao.upsertSavedItemAndClearTombstone` (`@Transaction`) ve `deleteTombstone` eklendi.
- `CinethosLocalRepository.saveItem` bu metodu kullanacak şekilde güncellendi (anahtar: gelen `mediaType:mediaId`).
- `SaveItemTombstoneResolutionTest` eklendi (3 test).
- Diferansiyel: eski `upsertSavedItems` çağrısına dönüldü, 2 test kırıldı, repository md5 ile geri yüklendi.

**7. İncelenen veya değiştirilen dosyalar**
- Değişti: `android/.../data/local/dao/CinethosDao.kt`, `android/.../data/repository/CinethosLocalRepository.kt`.
- Eklendi: `android/app/src/test/java/app/cinethos/mobile/data/repository/SaveItemTombstoneResolutionTest.kt`.
- Doküman: roadmap (A10 maddeleri + ara kanıt), baseline §13 ve B0-19 satırı, bu kayıt.
- Dokunulmadı: fixture'lar, PNG'ler, HTML `src/` (yalnız okundu), yedekler, snapshot ref'leri.

**8. HTML – Android karşılaştırma sonuçları**
- HTML: kaydetme sırasında `deleted_keys[mediaKey]` kaldırılır; anahtar `tür:id`, kapsam profil. Tombstone zaman damgası kuralı yok, girdi tamamen silinir.
- Android (önce): `saveItem` tombstone'a hiç dokunmuyordu → silinen içerik yeniden eklendiğinde eski tombstone kalıyor, sonraki merge/senkron onu "silinmiş" sayabiliyordu.
- Android (sonra): `saveItem` transaction'ında yalnız aynı profil+anahtar tombstone'u silinir; diğer anahtarlar, aynı ID'li dizi ve diğer profiller korunur. Davranış eşleşiyor.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...SaveItemTombstoneResolutionTest"` | **BUILD SUCCESSFUL — 3/3** |
| Diferansiyel: eski `upsertSavedItems` davranışı | **BUILD FAILED — 2 failure** (`Yalnız ilgili tombstone çözülmeli`, `Yeniden ekleme sonrası tombstone kalmamalı`) |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 123 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **Çalıştırılmadı** (emülatör/cihaz yok) |
| `npm test` (HTML) | **Çalıştırılmadı** (HTML kodu değişmedi) |

Sınıf bazında: `SaveItemTombstoneResolutionTest` 3/3, `ParityP003Test` 3/3, `RemoveItemRollbackTest` 1/1, `CinethosLocalRepositoryTest` 4/4, `CatalogLibraryChainTest` 6/6.

**10. Yeni bulunan sorunlar**
- Yeni parity bulgusu yok. A10'un kalan açıkları: JSON export/import + MERGE/REPLACE_ALL zinciri, öneri havuzunda tombstone dışlaması doğrulaması.
- Not: `saveItem` başlık eşleşmesiyle farklı `mediaId`'ye bağlanabildiği için tombstone anahtarı gelen içerik anahtarı seçildi; HTML `handleSave` de `itemKey`'i gelen içerikten üretir.

**11. Alınan kararlar**
- Tombstone çözme, kayıt yazımıyla aynı `@Transaction` içinde (kısmi durum oluşmasın).
- Yeni mimari katman eklenmedi; DAO'ya tek transaction metodu eklendi.
- `deleteTombstone` tombstone yoksa 0 satır etkiler — gereksiz yazım yok, mevcut kayıtlar korunur.
- A2/A10 testleri ve üretim davranışları değiştirilmedi.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacı: 2 üretim dosyası güncellemesi + 1 yeni test + 3 doküman.

**13. Tamamlanmayan işler**
- A10 JSON + MERGE/REPLACE_ALL round-trip ve öneri dışlama testi.
- Faz 1'in diğer maddeleri (bileşik kimlik, JSON v1-v4 round-trip, aktif profil, duplicate merge, favori oyuncular).
- Instrumented/emülatör testleri.

**14. Aşama kabul kararı**
- **KABUL (B0-19).** Yeniden ekleme tombstone'u yalnız ilgili anahtar için çözüyor; diferansiyel test eski davranışta kırılıyor; tam paket 123/0. A10'un tamamı hâlâ kapalı değil (round-trip ve öneri dışlama açık); Faz 2 başlatılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- A10: JSON export/import + MERGE/REPLACE_ALL yolunda tombstone koruma testi (P-008 fixture'ı ile) ve öneri havuzunda tombstone dışlamasının uçtan uca doğrulanması.

---

## Oturum 9 — 2026-12-05 — A10 JSON export/import + MERGE/REPLACE_ALL tombstone koruma

**1. Oturum numarası:** 9

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — A10 (silme/tombstone zinciri), JSON yedek round-trip ve birleştirme yolu

**4. Aktif branch ve HEAD SHA**
- Çalışma dalı: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit oluşturulmadı)
- Branch değiştirilmedi; commit/push/merge/rebase yapılmadı; reset/clean/checkout/stash kullanılmadı.

**5. Çalışmanın amacı**
- HTML `deleted_keys` (tombstone) semantiğinin JSON export/import, MERGE ve REPLACE_ALL yollarında korunduğunu gerçek Room DB üzerinde kanıtlamak.
- P-008 fixture'ını (v1–v4 parse/normalizasyon) referans almak; profil izolasyonu, `mediaType:mediaId` ayrımı, tombstone kaybı/çoğalması ve hata anında atomikliği test etmek.

**6. Yapılan işlemler**
- Roadmap, baseline ve worklog okundu; HTML referansı `src/core/media/document-normalize.ts` (`normalizeProfile`, `normalizeDeletedKeys`), `src/core/user-data-merge.ts` (`reconcileUserDataDocumentsLossless`) ve `src/hooks/useProfileBackupCoordinator.ts` (`handleExportBackup`, `applyBackupDocument`) üzerinden karşılaştırıldı.
- Android tarafı okundu: `CinethosBackupCodec`, `CinethosBackupRepository`, `JsonBackupService`, `CinethosDao.applyBackupAtomically`.
- `JsonBackupTombstoneParityTest` (7 test) yazıldı; ilk koşuda 2 failure alındı (aşağıdaki iki fark).
- İki fark üretim kodunda en küçük değişiklikle düzeltildi; testler yeşile döndü.
- Diferansiyel: iki düzeltme geçici geri alınıp aynı sınıf tekrar koşuldu (2 failure), dosyalar md5 ile birebir geri yüklendi.
- İlgili 9 test sınıfı ve tam unit paketi çalıştırıldı.

**7. İncelenen veya değiştirilen dosyalar**
- Değişti: `android/app/src/main/java/app/cinethos/mobile/data/local/backup/CinethosBackupCodec.kt` (canlı kaydı olan tombstone'u decode sırasında atla).
- Değişti: `android/app/src/main/java/app/cinethos/mobile/data/local/dao/CinethosDao.kt` (MERGE'de en yeni `deletedAt` kazanır; `isOlderIso` yardımcısı, `IsoTime` importu).
- Eklendi: `android/app/src/test/java/app/cinethos/mobile/data/local/backup/JsonBackupTombstoneParityTest.kt`.
- Doküman: roadmap A10 maddeleri + ara kanıt, baseline §14 + B0-20/B0-21 satırları, bu kayıt.
- Dokunulmadı: `CinethosLocalRepository.kt`, P-003/B0-19/A10 rollback testleri, fixture'lar, PNG'ler, HTML `src/`, yedekler, snapshot ref'leri; şema/migration değişmedi.

**8. HTML – Android karşılaştırma sonuçları**
- Export: HTML profil bazlı `deleted_keys` yazar, boşsa alanı atlar. Android `deleted_keys` → `TombstoneEntity` ve tersi; boşsa alan yazılmıyor. **Eşleşiyor.**
- Round-trip: HTML export→import→export profil gövdesini korur. Android aynı (`canonicalJson` karşılaştırması).
- MERGE: HTML tombstone kümelerini birleştirir, aynı anahtarda en yeni damgayı tutar, yedekte olmayanı silmez. Android (önce) `REPLACE` ile gelen daha eski damgayı yazıyordu → **fark**; (sonra) en yeni damga korunuyor.
- Normalizasyon: HTML canlı kaydı olan `deleted_keys` girdisini düşürür. Android (önce) ikisini birden yazıyordu → **fark**; (sonra) tombstone atlanıyor.
- REPLACE_ALL (tam belge): HTML yedekteki profilleri/tombstone'ları bırakır, yerel olanları kaldırır. Android aynı.
- 30 günlük tombstone penceresi: HTML eski damgaları düşürür (B0-14). Android bilinçli olarak kopyalamıyor (yedeği sessizce silmemek için); fark baseline §14.4'te kayıtlı.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...JsonBackupTombstoneParityTest"` | **BUILD SUCCESSFUL — 7/7** |
| Aynı sınıf, iki düzeltme geri alınmış (diferansiyel) | **BUILD FAILED — 2 failure** (`MERGE'de aynı anahtar için en yeni deletedAt korunmalı`, `Canlı kaydın tombstone'u düşürülmeli`) |
| Diferansiyelden sonra md5 doğrulaması | **OK / OK** (iki dosya birebir aynı) |
| `./gradlew :app:testDebugUnitTest --tests "...ParityP003Test" --tests "...RemoveItemRollbackTest" --tests "...SaveItemTombstoneResolutionTest" --tests "...CinethosLocalRepositoryTest" --tests "...CatalogLibraryChainTest" --tests "...CinethosBackupRepositoryTest" --tests "...RealWebBackupImportTest" --tests "...JsonBackupServiceTest" --tests "...BackupStartupTest"` | **BUILD SUCCESSFUL** |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 130 test / 0 failure / 0 error / 8 skipped** |
| `connectedDebugAndroidTest` | **Çalıştırılmadı** (emülatör/cihaz yok) |
| `npm test` (HTML) | **Çalıştırılmadı** (HTML kodu değişmedi) |

Sınıf bazında: `JsonBackupTombstoneParityTest` 7/7, `CinethosBackupRepositoryTest` 7/7, `RealWebBackupImportTest` 11/11, `JsonBackupServiceTest` 5/5, `ParityP003Test` 3/3, `RemoveItemRollbackTest` 1/1, `SaveItemTombstoneResolutionTest` 3/3, `CinethosLocalRepositoryTest` 4/4, `CatalogLibraryChainTest` 6/6, `BackupStartupTest` 2/2. 8 skipped yalnız `TmdbLiveIntegrationTest` (canlı TMDB anahtarı yok).

**10. Yeni bulunan sorunlar**
- **B0-20:** MERGE'de gelen daha eski `deletedAt`, yerel daha yeni tombstone'u eziyordu. Düzeltildi ve kapatıldı.
- **B0-21:** Import, aynı profilde canlı kaydı olan `deleted_keys` girdisini de yazıyordu. Düzeltildi ve kapatıldı.
- Açık (kaynaktan okundu, test edilmedi): çapraz kaynak çakışmasında (yerel canlı kayıt ↔ yedek tombstone) HTML'in kayıt zaman damgası kuralı uygulanmıyor.
- Açık (kaynaktan okundu, test edilmedi): eski tek profil yedeği + REPLACE_ALL'da HTML diğer profilleri korur, Android tümünü siler (tombstone kapsamı dışı).

**11. Alınan kararlar**
- İki fark, HTML referansına birebir uyan en küçük değişiklikle giderildi; yeni repository/mimari katman eklenmedi, şema değişmedi.
- 30 günlük tombstone budaması kopyalanmadı (veri kaybı riski); fark açıkça belgelendi.
- Atomiklik, üretim koduna test hook'u eklenmeden gerçek SQLite trigger (`BEFORE INSERT ON tombstones ... RAISE(ABORT)`) ile doğrulandı.
- REPLACE_ALL'da yedekte olmayan profillerin kaldırılması HTML `overwrite` (tam belge) davranışıyla aynı olduğu için korundu.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacı: 2 üretim dosyası (codec + DAO), 1 yeni test, 3 doküman.

**13. Tamamlanmayan işler**
- Öneri havuzunda tombstone dışlamasının (`TmdbCatalogGateway.forYou`) uçtan uca doğrulanması.
- Çapraz kaynak tombstone/kayıt çakışmasının zaman damgasıyla çözülmesi.
- Tek fixture'lı silme → export → MERGE → REPLACE_ALL → öneri dışlama zinciri.
- Instrumented/emülatör testleri.

**14. Aşama kabul kararı**
- **KABUL (A10 JSON/MERGE/REPLACE_ALL tombstone koruması).** Export/import round-trip, MERGE, REPLACE_ALL, P-008, profil ve film/dizi izolasyonu, tombstone kaybı/çoğalması ve hata atomikliği gerçek Room DB'de kanıtlandı; diferansiyel 2 failure verdi; tam paket 130/0. A10'un tamamı hâlâ kapalı değil (öneri dışlama ve çapraz kaynak çakışması açık); Faz 2 başlatılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- A10: `TmdbCatalogGateway.forYou` öneri havuzunda tombstone dışlamasının uçtan uca doğrulanması ve tek fixture üzerinde silme→export→MERGE→REPLACE_ALL→öneri dışlama zincirinin kanıtlanması.

---

## Oturum 10 — 2026-12-05 — Faz 1 bütünleşik tamamlama

**1. Oturum numarası:** 10

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — Ortak veri sözleşmeleri ve local-first temel (tek oturumda bütünleşik)

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit oluşturulmadı)
- Branch değiştirilmedi; commit/push/merge/rebase yapılmadı; reset/clean/checkout/stash kullanılmadı.
- A2/A10/B0-19/B0-20/B0-21 çalışmaları korundu; önceki testler ve fixture'lar yeniden kullanıldı.

**5. Çalışmanın amacı**
Faz 1'in sekiz maddesini tek bütünleşik çalışma olarak tamamlamak: bileşik kimlik, ID normalizasyonu/başlık fallback, kayıpsız kullanıcı verisi, JSON v1–v4 etkin durum eşitliği, aktif profil/Flow tutarlılığı, MERGE/REPLACE_ALL/idempotency, duplicate merge önizlemesi + kullanıcı akışı ve favori oyuncular.

**6. Yapılan işlemler**
- Faz 1 maddelerini "tamamlandı / test eksik / kısmi / hiç yok / fark var" olarak sınıflandırdı; A2/A10/B0-19/B0-21 ve JSON round-trip'in büyük kısmı zaten kanıtlıydı.
- Eksikler için üç sözleşme farkı bulundu ve düzeltildi:
  1. `schemaVersion` yoksa sabit 3 yerine belge sürümü kullanılır (HTML `raw.schemaVersion || raw.version`).
  2. Eski tire ayracı (`movie-603`) tombstone ve `disliked`/`hidden` tercihlerinde kanonikleştirilir; geçersiz anahtarlar düşürülür, bilinmeyen tercih alanları korunur.
  3. Export, Room kolonlarını payload'a yansıtır (`encodeSavedItem`); import önizlemesi ham string yerine kanonik JSON karşılaştırır.
- Çapraz kaynak canlı kayıt ↔ tombstone çakışmasının veri kaybı riski taşımayan yarısı MERGE'ye eklendi (etkin damga karşılaştırması).
- Duplicate merge altyapısı ve kullanıcı akışı eklendi: `MediaKeys`, `DuplicateDetector`, DAO transaction'ı, repository/LocalStore API'si, `LibraryScreen` paneli, onay diyaloğu ve `CinethosApp` bağlantısı.
- Yeni `Phase1DataContractTest` (16 test) ve `DuplicateMergeTest` (7 test) yazıldı.
- Diferansiyel: codec düzeltmeleri geçici geri alındı, 2 test kırıldı, dosya md5 ile birebir geri yüklendi.
- Tam Android paketi ve HTML `npm test` salt okunur referans üzerinde çalıştırıldı.

**7. İncelenen veya değiştirilen dosyalar**
- Yeni: `android/.../domain/library/MediaKeys.kt`, `android/.../domain/library/DuplicateDetector.kt`, `android/app/src/test/java/.../Phase1DataContractTest.kt`, `android/app/src/test/java/.../DuplicateMergeTest.kt`.
- Değişti: `CinethosBackupCodec.kt` (schemaVersion, kanonik anahtar/tercih, `encodeSavedItem`), `CinethosDao.kt` (çapraz kaynak MERGE kuralı, `mergeDuplicateItems`), `CinethosLocalRepository.kt` (`duplicateCandidates`, `mergeDuplicate`), `JsonBackupService.kt` (kanonik önizleme karşılaştırması), `LocalStore.kt`, `LibraryScreen.kt`, `CinethosApp.kt`, test `FakeLocalStore.kt`.
- Doküman: roadmap Faz 1 maddeleri + kanıt bloğu, baseline §14.4 düzeltmesi + §15, bu kayıt.
- Dokunulmadı: HTML `src/`, fixture JSON'ları, PNG'ler, Room entity/şema sürümü, migration'lar, yedekler, snapshot ref'leri.

**8. HTML – Android karşılaştırma sonuçları**
- P-008 v1–v4: aktif profil, kayıt anahtarları, hidden/disliked, favori oyuncular, tombstone'lar, schemaVersion ve revision web çıktısıyla birebir.
- v1/v2 `profile-a` → `PROFILE-A` normalizasyonu, aynı sayısal ID'li film/dizi ayrımı, `custom-` kimlikleri eşleşiyor.
- `saveItem` başlık fallback'i web `findSavedItem` gibi yalnız aynı türde birebir normalize başlıkla birleştiriyor; benzer başlık birleştirilmiyor.
- Duplicate merge: web başlık normalizasyonu, seri parçası ayrımı ve eşikleri port edildi; sinyal vektörü genre/cast ile sınırlı (dense encoding yok).
- Açık fark: web'in yeni tombstone ile yerel kaydı silme dalı uygulanmadı (veri kaybı riski); 30 günlük budama ve eski tek profil + REPLACE_ALL farkı değişmedi.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests "...Phase1DataContractTest" --tests "...DuplicateMergeTest"` | **PASSED — 16/16 ve 7/7** |
| A2/A10/B0-19/B0-21 + JSON/Room sınıfları toplu koşum | **PASSED** |
| Diferansiyel: codec düzeltmeleri geri alınmış | **FAILED — 2 failure** (`customIdsAndLegacyHyphenKeysAreCanonicalized`, `p008EveryVersionProducesTheWebEffectiveLibraryState`) |
| Diferansiyel sonrası md5 doğrulaması | **OK** (`1e050de6c2b7975ab50c900b01e25852`) |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **PASSED — 153 test / 0 failure / 0 error / 8 skipped** |
| `npm test` (HTML, salt okunur) | **1085 test / 1083 pass / 2 fail / 0 skipped**; `[data-guard] OK`; iki hata B0-10/B0-11 zaman bağımlı, baseline ile aynı |
| `connectedDebugAndroidTest` | **NOT RUN** — emülatör/cihaz yok |

8 skipped yalnız `TmdbLiveIntegrationTest` (canlı TMDB anahtarı yok).

**10. Yeni bulunan sorunlar**
- Schema sürümü varsayılanı v1/v2'de yanlıştı (düzeltildi).
- Eski tire anahtarları tombstone ve tercihlerde etkin duruma yansımıyordu (düzeltildi).
- Payload'ı eksik yerel kayıt export→import'ta okunamıyordu; import önizlemesi kendi export'unu "değişmiş" sayıyordu (düzeltildi).
- Çapraz kaynak tombstone/kayıt çakışmasının canlandırma yönü düzeltildi; silme yönü açık.
- Duplicate merge'de dense encoding yerine genre/cast sinyali kullanılıyor (sınır çiftlerde fark olabilir).

**11. Alınan kararlar**
- Veri kaybı riski taşıyan HTML dalı (yeni tombstone'un yerel kaydı silmesi) varsayımla uygulanmadı; güvenli yarı uygulandı ve fark belgelendi.
- 30 günlük tombstone budaması bilinçli olarak kopyalanmadı.
- Duplicate birleştirme yalnız açık kullanıcı onayıyla ve tek Room transaction'ında; önizleme/iptal/yoksay yazmıyor.
- Yeni mimari katman veya şema değişikliği yapılmadı; mevcut payload saklama modeli kullanıldı.
- Testleri yeşil göstermek için gevşetme yapılmadı; iki hatalı test beklentisi düzeltildi, üretim kodu kanıtla değiştirildi.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Çalışma ağacı: staged 0; modified 6 (önceki oturumlardan 3 üretim + 3 doküman) + bu oturumun 8 üretim/test dosyası; untracked yeni testler ve Faz 0 dokümanları korunuyor.

**13. Tamamlanmayan işler**
- HTML'in yeni tombstone ile yerel kaydı silme dalı (ürün kararı).
- 30 günlük tombstone budaması ve eski tek profil + REPLACE_ALL farkı (bilinçli/açık).
- Duplicate merge'de tam dense encoding kosinüsü.
- Instrumented/emülatör testleri ve gerçek cihaz doğrulaması.

**14. Aşama kabul kararı**
- **KABUL (Faz 1).** Sekiz maddenin tamamı kod + gerçek Room testiyle kanıtlandı; P-008 v1–v4 web etkin durumuyla eşleşiyor; profil izolasyonu, kayıpsızlık, atomiklik ve kullanıcı onayı akışı testli. Diferansiyel eski davranışta kırıldı; tam paket 153/0. Bilinçli/açık farklar §15.5'te. Faz 2 başlatılmadı; commit/push yapılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- Kullanıcı onayıyla commit/push; ardından Faz 2 — Kütüphane, arama ve kart etkileşimi. Açık farklar için ürün kararı: (a) yeni tombstone'un yerel canlı kaydı silmesi, (b) 30 günlük budama, (c) eski tek profil + REPLACE_ALL profil koruması.

---

## Oturum 11 — 2026-12-05 — Faz 1 son kabul ve doğrulama

**1. Oturum numarası:** 11

**2. Tarih:** 2026-12-05

**3. Çalışılan aşama:** Faz 1 — üç açık konunun kapatılması ve bütünleşik son kabul

**4. Aktif branch ve HEAD SHA**
- Branch: `freebuff/27370b3859775bf8f8625920`
- Başlangıç ve bitiş HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504` (commit oluşturulmadı)
- Branch değiştirilmedi; commit/push/merge/rebase/reset/clean/checkout/stash yapılmadı.
- Başlangıç durumu: staged 0; modified 12 (8 kod/test + 3 doküman + önceki parity dokümanı); untracked yeni testler, `domain/library/`, Faz 0 dosyaları.
- Başlangıç yedek SHA-256: `9d00ae19…5963a86`, `cb2148fe…354887ab`.

**5. Çalışmanın amacı**
Faz 1'den Faz 2'ye geçmeden üç açık konuyu çözmek: (1) canlı kayıt ↔ daha yeni tombstone çakışmasının veri kaybı olmadan ve görünür biçimde ele alınması, (2) eski tek profilli yedek + REPLACE_ALL'da diğer profillerin korunması, (3) duplicate merge arayüzünün doğrulanması; ardından tüm Faz 1 regresyonu.

**6. Yapılan işlemler**
- **Çakışma politikası:** MERGE'de yerel canlı kaydı olan anahtar için gelen tombstone hiç yazılmıyor (daha yeni olsa bile). `JsonBackupService.LiveTombstoneConflict` ile önizleme ve import sonucu çakışmayı listeliyor; gateway `BackupPreview.conflicts` / `BackupOutcome.conflictCount` ile UI'ya taşıyor; `BackupScreen` çakışma sayısını ve ilk 5 kaydı gösteriyor. Daha yeni canlı kayıtta çakışma üretilmiyor ve tombstone uygulanmıyor. REPLACE_ALL ayrı tutuldu.
- **Eski tek profilli yedek:** `DecodedBackup.fullDocument` eklendi. REPLACE_ALL + `!fullDocument` için `CinethosDao.applyLegacyBackupAtomically` yalnız yedekteki profilin kayıt/favori/tombstone satırlarını değiştiriyor; diğer profiller ve tercihleri korunuyor. v4 tam belge eski tam-replace yolunda kaldı.
- **Duplicate UI:** panele test tag'leri eklendi; onay diyaloğuna `duplicate_merge_confirm` / `duplicate_merge_cancel`; `FakeLocalStore.itemsSnapshot()` test yardımcısı. Yeni `DuplicateMergeUiTest` (Robolectric + Compose) 4 test.
- **Testler:** `Phase1DataContractTest` 16→21, `RealWebBackupImportTest` 11→12; eski test beklentileri yeni sözleşmeye göre güncellendi (gevşetme değil, davranış değişikliğinin doğru beklentisi).
- **Diferansiyel:** DAO tombstone filtresi + çakışma raporlaması + legacy scoped replace eski davranışa döndürüldü; 4 failure alındı; dosyalar md5 ile birebir geri yüklendi.
- Tam Android paketi ve HTML `npm test` salt okunur çalıştırıldı; `adb`, emülatör ve system image olmadığı için cihaz testi yapılmadı.

**7. İncelenen veya değiştirilen dosyalar**
- Yeni: `domain/library/ItemTimestamps.kt`, `android/app/src/test/java/.../DuplicateMergeUiTest.kt`.
- Değişti: `CinethosDao.kt` (canlı kayıt varken tombstone yazmama, `applyLegacyBackupAtomically`, profil bazlı silmeler), `JsonBackupService.kt` (çakışma listesi, önizleme/import), `CinethosBackupCodec.kt` (`fullDocument`), `CinethosBackupRepository.kt` (legacy scoped REPLACE_ALL), `CatalogContract.kt` (`BackupConflictInfo`, `inspect(uri, mode)`), `AndroidBackupGateway.kt`, `BackupScreen.kt`, `LibraryScreen.kt` (test tag'leri), `CinethosApp.kt` (diyalog tag'leri), `FakeLocalStore.kt`, `Phase1DataContractTest.kt`, `RealWebBackupImportTest.kt`.
- Doküman: roadmap Oturum 11 kanıt bloğu, baseline §16, bu kayıt.
- Dokunulmadı: HTML `src/`, fixture JSON'ları, parity PNG'leri, Room entity/şema/migration, yedekler, snapshot ref'leri.

**8. HTML – Android karşılaştırma sonuçları**
- Canlı kayıt + daha yeni tombstone: HTML kaydı düşürür; Android veri kaybı riski nedeniyle kaydı korur ve çakışmayı gösterir. Bilinçli, belgelenmiş fark.
- Eski tek profilli yedek + REPLACE_ALL: HTML gibi yalnız temsil edilen profil değişiyor; v4 tam belge davranışı HTML `overwrite` ile aynı.
- Duplicate merge: önizleme/onay/iptal/yoksay akışı web paneliyle aynı sözleşmede; sinyal vektörü hâlâ genre/cast ile sınırlı.

**9. Çalıştırılan testler ve gerçek sonuçları**

| Komut | Sonuç |
|---|---|
| Hedefli: `Phase1DataContractTest`, `DuplicateMergeUiTest`, `RealWebBackupImportTest`, `CinethosBackupRepositoryTest`, `DuplicateMergeTest`, `JsonBackupServiceTest`, `ScreenUiTest` | **BUILD SUCCESSFUL** |
| `./gradlew :app:testDebugUnitTest` (tam paket) | **BUILD SUCCESSFUL — 163 test / 0 failure / 0 error / 8 skipped** |
| Diferansiyel (eski davranış) | **BUILD FAILED — 4 failure** (`replaceAllAdopts…`, `previewSurfaces…`, `mergeReportsNewer…`, `legacySingleProfile…`) |
| Diferansiyel sonrası md5 | **OK** — `CinethosDao.kt 6fc8ad4088711a48cb5cc2bfa32eb521`, `JsonBackupService.kt 441b74865374040cec461da162331377`, `CinethosBackupRepository.kt 2ecf86c09404e14158b1eb7c5d7cf545` |
| `npm test` (HTML) | **1085 test / 1083 pass / 2 fail / 0 skipped**; `[data-guard] OK`; iki hata B0-10/B0-11 zaman bağımlı, baseline ile aynı |
| `connectedDebugAndroidTest` | **NOT RUN** — adb/emülatör/system image yok |

Sınıf bazında: `Phase1DataContractTest` 21, `DuplicateMergeTest` 7, `DuplicateMergeUiTest` 4, `RealWebBackupImportTest` 12, `CinethosBackupRepositoryTest` 7, `JsonBackupServiceTest` 5, `BackupStartupTest` 2, `ParityP003Test` 3, `JsonBackupTombstoneParityTest` 7, `RemoveItemRollbackTest` 1, `SaveItemTombstoneResolutionTest` 3, `CinethosLocalRepositoryTest` 4, `CatalogLibraryChainTest` 6, `ScreenUiTest` 12. 8 skipped yalnız `TmdbLiveIntegrationTest`.

**10. Yeni bulunan sorunlar**
- Eski kod daha yeni tombstone'u canlı kayıtla birlikte yazıyordu; artık yazılmıyor ve çakışma raporlanıyor.
- Eski kod legacy REPLACE_ALL'da diğer profilleri siliyordu; artık yalnız yedekteki profil değişiyor.
- Cihaz/emülatör olmadığı için duplicate panelinin görsel doğrulaması yapılamadı.

**11. Alınan kararlar**
- Veri kaybı riski taşıyan HTML dalı otomatik uygulanmaz; çakışma açıkça gösterilir.
- Çakışma raporu yalnız MERGE için üretilir; REPLACE_ALL semantiği karıştırılmaz.
- Legacy scoped replace yalnız `!fullDocument` durumunda çalışır; gerçek v4 belge tam replace kalır.
- UI doğrulaması Robolectric Compose ile yapıldı; cihaz testi olmadığı açıkça raporlandı.
- Test beklentileri yeni sözleşmeye göre güncellendi; hiçbir assertion gevşetilmedi, test atlanmadı.

**12. Commit SHA ve değişiklik listesi**
- Commit oluşturulmadı. HEAD: `6b85eaa9c9f2e76051f0630422affcf92a775504`.
- Değişen dosyalar yukarıda; staged 0, modified 16 (önceki oturum değişiklikleri dahil), untracked yeni testler + `domain/library/` + Faz 0 dosyaları.

**13. Tamamlanmayan işler**
- Fiziksel cihaz/emülatör testi ve ekran görüntüsü (ortam yok).
- Yeni tombstone ile yerel kaydı silme davranışı (ürün kararı).
- 30 günlük tombstone budaması, tam dense encoding sinyali.

**14. Aşama kabul kararı**
- **KABUL ÖNERİSİ (Faz 1).** Sekiz madde kod + otomatik testle tamam; üç açık konu kapandı; tam paket 163/0; diferansiyel 4 failure; HTML baseline değişmedi. Tek eksik, ortam yokluğu nedeniyle cihaz/emülatör görsel doğrulamasıdır. Faz 2 başlatılmadı; commit/push yapılmadı.

**15. Bir sonraki oturumun somut başlangıç görevi**
- Kullanıcı onayıyla commit/push ve Faz 2 — Kütüphane, arama ve kart etkileşimi. Cihaz varsa duplicate merge panelinin görsel doğrulaması ve ekran görüntüleri.


## Oturum 12 — 2026-12-06 — Faz 1 commit/push ve GitHub Actions doğrulaması

**1. Oturum amacı**
- Kabul edilen Faz 0–Faz 1 yerel çalışmalarını `ANDROID_NATIVE` dalına güvenli biçimde aktarmak ve gerçek GitHub CI sonuçlarını kontrol etmek.

**2. Commit ve push**
- `37249a92c839f4298b11bd4217963343e3af6480` — `test(android): add parity reference fixtures and generator`.
- `81434166d9a04638cf7fac0ed96ad03a538eb807` — `feat(android): complete phase 1 data contracts and duplicate merge`.
- `9330805537281588bb26e806362e5699ade6e861` — `docs(android): record phase 1 acceptance evidence`.
- Normal fast-forward push: `6b85eaa..9330805` → `ANDROID_NATIVE`. GitHub Branch API ve compare endpoint remote HEAD'i `9330805537281588bb26e806362e5699ade6e861` olarak doğruladı; 3 commit ahead, 0 behind.
- `master` HEAD `051a746068169f27ffad69e705b6c6e2ab81c59e` olarak kaldı; merge/PR merge yapılmadı.

**3. GitHub Actions**
- Push run `47582593282` — Cinethos Native Android APK: SUCCESS; 13 iş adımı dahil APK, Room schema, Robolectric unit testleri ve canlı TMDB testi başarılı.
- PR run `47582596526` — Cinethos Native Android APK: SUCCESS.
- PR run `47582596517` — Cinethos CI: Unit Tests adımı FAILED; Playwright E2E SUCCESS. Node testleri 1085 / 1083 pass / 2 fail. Hatalar `tests/f7-3-cloud-sync-retry.test.mjs:490` ve `tests/user-data-payload.test.mjs:18`.
- PR run `47582596493` — Maintenance Analysis, aynı `npm test` 1085 / 1083 / 2 sonucu nedeniyle FAILED.
- Lint/typecheck, dependency security audit ve privacy/secret leak gate başarılı. Başarısız Node testleri atlanmadı veya gizlenmedi.

**4. Bağımsız kaynak kontrolü**
- GitHub compare `6b85eaa...` → `9330805...`: 3 commit, 69 dosya (53 added, 16 modified), 0 removed.
- DAO, backup codec/repository/service, duplicate detector, Compose ekranları, UI ve Room testleri, parity fixture'ları ve üç zorunlu doküman remote `ANDROID_NATIVE` üzerinde bulundu.
- `PR #71` açık, draft ve merge edilmemiştir. Base `master`, head `ANDROID_NATIVE`; kullanıcı onayı olmadan merge edilmeyecektir.

**5. Kalan doğrulama sınırları**
- Fiziksel cihaz/emülatör testi yapılmadı; duplicate merge Compose akışı Robolectric üzerinde doğrulandı.
- İki Node testi mevcut HTML baseline hatası olarak izleniyor; bu aktarımda HTML `src/` veya `tests/` dosyaları değiştirilmedi.
- Faz 2 başlatılmadı.


### Oturum 12 ek düzeltme kaydı
- Kaynak UI metnindeki çelişkili ifade düzeltildi: çakışmada yerel kayıt korunur ve yedekteki silme işareti uygulanmaz. Commit: `04efe56e057588131c47b279f3f387a8b3328606`.
- Roadmap, baseline ve bu Worklog'a GitHub aktarımı/CI kanıtı eklendi. Commit'ler: `ace2dafb7507c3328583841a163ceb8e09b069d0`, `0146561561a50682b0882997d97aa28895dbe437`, `9dcc19fa0f632f34ce8d3ec83cdf969aa2f99d2a`.
- Son kaynak metni düzeltmesinin Android workflow koşusu `47583948845` push sonrası başlatıldı; son kontrol anında hâlâ `in_progress` idi. Bu koşunun sonucu tamamlanmadan başarılı olarak raporlanmayacaktır.


## Oturum 13 — HTML testlerinde 30 günlük tombstone fixture düzeltmesi (2026-12-06)

- GitHub Actions logları incelendi; `tests/f7-3-cloud-sync-retry.test.mjs:551` ve `tests/user-data-payload.test.mjs:36` hatalarının aynı kök nedeni doğrulandı: sabit `2026-11-02/03` tombstone tarihleri, 30 günlük `normalizeDeletedKeys` saklama penceresi nedeniyle CI tarihinde budanıyordu.
- Üretim davranışı değiştirilmedi; 30 günlük tombstone politikası korunuyor.
- Her iki test fixture'ında silme zamanı çalışma anından 60 saniye önce üretilerek zamana bağlılık kaldırıldı.
- Commitler: `f67a448836a686323e8ef0e89ad600b48d9f41b2` (`tests/f7-3-cloud-sync-retry.test.mjs`), `39e06f3c6d0e38b6ca0a2393b77b259e805e024e` (`tests/user-data-payload.test.mjs`).
- CI yeniden doğrulaması: **BEKLENİYOR**; son commit için GitHub Actions sonuçları ayrıca kontrol edilecek.
- Bu değişiklikler yalnızca `ANDROID_NATIVE` dalındadır; `master` değiştirilmedi.


## Oturum 14 — 2026-12-06 — Faz 2: kütüphane, arama ve kart etkileşimi

**1. Oturum amacı**
- Faz 2 kapsamını (liste durumları, arama birleştirme, kart verisi, özel içerik, gerçek senaryolar, optimistic rollback) HTML sözleşmesiyle karşılaştırıp native Compose/Room içinde tamamlamak.

**2. Başlangıç ve dal durumu**
- Beklenen ve doğrulanan `ANDROID_NATIVE` remote HEAD: `dda66e4086f9db4611fe1101eeab7a4198e5311e`.
- Yerel çalışma kopyası `9330805…` idi; `dda66e4…` bu commit'in torunu olduğu ve yerelde tek bir ileri commit bulunmadığı için yalnızca `git merge --ff-only` ile ilerletildi. Reset/clean/rebase/stash/checkout/force-push yapılmadı.
- Push öncesi `ANDROID_NATIVE` bir commit daha ilerledi (`801d28f`, kullanılmayan Capacitor şablon dosyalarının silinmesi). Değişen dosyalar Faz 2 dosyalarıyla çakışmadığı için `git merge --no-ff` ile birleştirildi; rebase/reset/force-push yapılmadı. Bu silme bir boş `ExampleUnitTest` içerdiğinden tam paket sayısı 199'a düştü.
- `master` dalına dokunulmadı; PR #71 açık ve draft kaldı.

**3. Kaynak incelemesi**
- HTML: `src/core/item-effective-state.ts`, `saved-index.ts`, `modules/list/ListSection.tsx`, `modules/library/client-service.ts`, `operations.ts`, `hooks/useItemActions.ts`, `useLibraryController.ts`, `components/MediaCard.tsx`, `MediaGrid.tsx`, `QuickSaveModal.tsx`, `AddCustomModal.tsx`, `app/displayed-items.ts`, `list-counts.ts`.
- Android: `ui/screens/LibraryScreen.kt`, `SearchScreen.kt`, `ui/components/LibraryActions.kt`, `Components.kt`, `ui/model/LibraryState.kt`, `MediaUi.kt`, `LibraryPayload.kt`, `ui/store/LocalStore.kt`, `ui/CinethosApp.kt`, `data/repository/CinethosLocalRepository.kt`, `TmdbCatalogRepository.kt`.
- Yol haritasındaki `ui/components/PosterCard.kt` ve `MediaGrid.kt` dosyaları gerçek ağaçta yok; kart ve grid `ui/components/Components.kt` içinde. `ui/model/LibraryPayload.kt` ve repository adları yol haritasıyla aynı.

**4. Yapılan uygulama değişiklikleri**
- `domain/library/EffectiveItemState.kt` (yeni): tek etkin durum çözümleyicisi. Öncelik `disliked > hidden > saved > available`; `inLibrary` ayrı bayrak; gizleme ve ilgilenmeme bağımsız bayraklar; öneri/keşif dışlaması yalnız bu iki durumda.
- `data/repository/CinethosLocalRepository.kt`: `getSpecialPreferences` eklendi; `setSpecialStatus` artık yalnızca kendi listesini değiştirir (web `handleToggleDislike` / `handleToggleHide` ile aynı). `null` iki listeyi de temizler. Önceden ilgilenmeme gizlemeyi siliyordu — bu Faz 2/A ihlaliydi.
- `ui/model/MediaUi.kt`: kart için gerçek alanlar (`airDate`, `numberOfEpisodes`, `episodesWatched`, `seasonProgress`, `currentSeason`, `isCustom`), türetilmiş `personalRatingText`, `genreText`, `runtimeText`, `progressLabel`, `progressPercent`. Veri yoksa `null`/boş; uydurma değer yok. `LibraryFilter.UPCOMING` (yayın tarihi bugünden ileri) ve `libraryListCounts` eklendi (HTML `computeListCounts`).
- `ui/model/SearchMerge.kt` (yeni): arama sonuçlarını yerel + uzak olarak birleştirir, kanonik `tür:kimlik` ile kütüphane kopyasını gizler, film/dizi kimliğini ayrı tutar, kendi içindeki yinelenen satırları tekilleştirir. Arama gizlenen/ilgilenilmeyen içeriği silmez (web yalnızca keşfet/öneri akışında dışlar).
- `ui/screens/SearchScreen.kt`: birleştirme `SearchMerger`'a taşındı; hata panelindeki "tekrar dene" artık `retryToken` ile aynı sorguyu yeniden çalıştırıyor (önceden anahtarlar değişmediği için hiçbir şey olmuyordu).
- `ui/components/Components.kt` (`PosterCard`): kişisel puan (★ n/10), ilk iki tür, yıl + runtime, dizi sezon/bölüm ilerlemesi ve yüzde çubuğu eklendi; alan yoksa hiçbir etiket çizilmez.
- `ui/model/CustomItem.kt` (yeni): HTML `AddCustomModal` doğrulaması (başlık zorunlu/120, yıl 1888–2100, puan 0–10, poster HTTPS). `toMediaUi` kimliği (`custom-…`) üretir; düzenlemede kimlik, kişisel puan ve tercihler korunur.
- `ui/components/CustomItemDialog.kt` (yeni): native Compose form + dialog; hata durumunda yazma yok, iptal hiçbir veri değiştirmez. `LibraryActionsSheet`'e özel içerik için "Düzenle" eklendi; `LibraryScreen` başlığına "＋ Özel içerik" girişi kondu.
- `ui/model/LibraryPayload.kt`: özel içerikte `custom: true` ve `poster_url`; `season_progress` yalnızca dolu ise yazılır (mevcut yedek biçimi değişmez).
- `ui/state/OptimisticLibraryEdits.kt` (yeni): iyimser katman. Eylem anında UI'da görünür; yazma başarısız olursa katman kalkar (geri alma). Anahtar başına `Mutex` ile yazmalar sıralanır; token karşılaştırması eski bir isteğin yeni durumu ezmesini engeller. `CinethosApp` durum/tercih/kaldırma/özel içerik akışlarını bu katmandan geçirir; iki adımlı gizleme yazımı ikinci adımda hata alırsa oluşturduğu satırı geri alır.

**5. HTML'de bulunmayan özellik**
- Çoklu seçim / toplu işlem HTML kaynaklarında **yok**: `selectedKeys`, `selectionMode`, `bulk`, `selectedItems` için `src/` taraması yalnızca ilgisiz eşleşmeler (toplum/toplu silme metni) verdi; `MediaGrid`/`MediaCard`/`ListSection` seçim durumu taşımıyor. Bu nedenle Android'e yeni bir çoklu seçim akışı **eklenmedi** (uydurma özellik olurdu).

**6. Testler**
- Yeni: `EffectiveItemStateTest` 5, `SearchMergeTest` 7, `OptimisticLibraryEditsTest` 6, `CustomItemDraftTest` 6, `LibraryParityUiTest` 5 (Robolectric + Compose), `RealWorldScenarioTest` 5, `CinethosLocalRepositoryTest` +3.
- Tam Android paketi: **199 test / 0 failure / 0 error / 8 skipped** (`TmdbLiveIntegrationTest` yalnız anahtar yokken atlanır; sayı, şablon `ExampleUnitTest` silindikten sonraki birleşik ağaçtadır).
- Cihaz/emülatör: **NOT RUN** — ortamda `adb`, emülatör ve system image yok; Compose doğrulaması Robolectric düzeyindedir.

**7. Bilinçli açık farklar**
- Web, kütüphanede olmayan bir içeriği "ilgilenmiyorum" işaretlediğinde yalnızca `preferences.disliked` ve ayrı `cinetrack_disliked_cache` yazar. Android tercihi gösterebilmek için satırı korur; bu satır izleme listelerinde görünmez, yalnızca "İlgilenmiyorum" listesinde çıkar. Veri kaybı yok, ancak depolama biçimi farklıdır.
- `UPCOMING` listesi Android'de `release_date` / `first_air_date` üzerinden hesaplanır; web `resolveAirDate` bazı dizilerde `next_air_date` kullanır. Bu alan Android payload'ında yoksa liste eksik kalabilir; uydurma tarih üretilmedi.
- Kartta HTML'in seri rozeti, yayın geri sayımı, zevk halkası ve stale/demo kaynak etiketi yok; bunlar Faz 3/4 kapsamındadır.


---

## Oturum 15 — Faz 2 bağımsız denetim düzeltmeleri
- Başlangıç HEAD: `944caf7e49c3edfd8aaf90033007b2cb8d61899d`.
- Denetim bulguları: optimistic katman anahtarı profil kapsamlı değildi; `catch(Throwable)` coroutine iptalini yutabiliyor ve mutex bekleme sırasında iptal katmanı bırakabiliyordu.
- Düzeltme: `libraryEditKey(profileId, mediaKey)` eklendi; tüm `CinethosApp` optimistic işlemleri profil anahtarı kullanıyor. `CancellationException` geçici katmanı temizleyip yeniden fırlatılıyor.
- Regresyon testleri: aynı medya için iki profil izolasyonu, çalışan işlem iptali ve mutex beklerken iptal.
- Test/CI: commit sonrası GitHub Actions ile doğrulanacak. Fiziksel cihaz testi yapılmadı. `master` ve PR #71 değiştirilmedi.


## Oturum 16 — 2026-12-06 — Fiziksel cihaz bulgularına göre Faz 2 düzeltmeleri ve UX parite planı

**Başlangıç HEAD:** cb6f2bc818015492fe69f225dadf109fa121ad8d  
**Bu oturumdaki kod commit'leri:**
- 439b1bfd4897868891f3f6db75d99960f3abeaca — kütüphane özel tercihleri ve arama kaynak eşleştirmesi; portre kilidi; regresyon testleri.
- 9cb9adae18965532ccd5c28f61574bf991f47554 — Sana Özel sayfalı öneri biriktirme, scroll sonu yükleme, 8 sayfalık aday havuzu.
- 7ec1dca1c296b99c3b892fd2992785a78c7da6bb — Tümü film+dizi keşif filtresi ve birleşik TMDB kataloğu.
- d3a8cf2cabff0d90571a7618d1f4d94a9cd64481 — aday havuzu bellekte önbellekleme, popüler + yüksek puan kaynakları, yıl çeşitliliği ve testleri.
- 701708e4e9cb9e2f2fb9bb86f01936b36bb5e4d6 — grid sonu tetikleyicisinin kararlılığı ve havuz tükendiğinde aynı önerileri tekrar sunmama.

**Kullanıcı fiziksel testinden gelen kapsam:** kütüphane özel durum geçişi; Türkçe/İngilizce arama; tek yerel profil/online aktarım isteği; portre ekran; Keşfet yıl dağılımı, 20 kayıt sınırı, scroll yükleme, Tümü filtresi.

**Uygulananlar:**
- Normal izleme durumu seçimi, hidden/disliked işaretlerini ilgili medya anahtarı için atomik olarak temizler. Room kayıt ve profil tercihi aynı transaction'da yazılır.
- Profil Flow değişiminde özel durum haritası yeniden yüklenir; buton sonrası eski özel rozetin kalması engellenir.
- Arama yerel/orijinal başlığı eşleştirir; yerel ve TMDB bölümleri ayrı kaynak sonuçları olarak korunur, TMDB satırı gerçek kütüphane durumuyla işaretlenir.
- Sana Özel aday havuzu derinleştirildi, tek oturumda önbelleklenir, sonuçlar 20'lik sayfalar halinde biriktirilir ve grid sonuna yaklaşınca yeni sayfa istenir. Yıl çeşitliliği yumuşak 5/yıl kuralıyla artırılır.
- Keşfet'e Tümü seçeneği eklendi; genel popüler akış trending, yüksek puan akışı film+dizi birleştirilmiş sonuç döndürür.
- Activity portre yönelimine kilitlendi.

**Görsel/UX değerlendirmesi:** HTML ve Android farklı UI implementasyonlarıdır. HTML'in Playfair Display/Plus Jakarta Sans/JetBrains Mono font ailesi, Hero, Stats paneli, kart eylem şeridi ve detay/keşif hiyerarşisi Android Compose'a henüz sistematik aktarılmadı. Roadmap'e ekran ekran görsel parite işi eklendi; bu oturumda UI parite uygulaması tamamlanmış sayılmıyor.

**Test/CI:**
- Güncellenen testler: CinethosLocalRepositoryTest, SearchMergeTest, RecommendationSelectorTest.
- Android push workflow run 47643253399 bu kayıt hazırlanırken in_progress; APK derleme ve Robolectric test sonucu henüz doğrulanmadı.
- Bu oturumda gerçek cihaz/emülatör testi yapılmadı. Kullanıcının mevcut fiziksel test bulguları kaynak olarak kaydedildi; yeni APK fiziksel test için ayrıca sunulacak.

**Açık kalanlar:**
- Tek yerel profil için eski çok profilli yedeklerin seçili profille mi yoksa birleştirilerek mi içe alınacağı kararı bekleniyor; mevcut çok profilli veri silinmedi.
- Supabase hesap oluşturma/giriş ve yerel↔çevrim içi aktarım henüz yok; ayrı kimlik doğrulama/senkronizasyon fazı.
- HTML görsel paritesinin gerçek cihaz ekran görüntüleriyle tamamlanması.
- Faz 2 kabul kararı bekliyor; CI ve fiziksel regresyon testleri olmadan kapatılmayacak.


### Oturum 16 — CI sonuç güncellemesi
- Son kod HEAD: 3012bc0e173df9afe919fa36bac9257e79f1f7e6.
- Push Android run 47644107950 **SUCCESS**: APK üretimi, Room schema, APK kimlik/TMDB kontrolü, Robolectric testleri ve canlı TMDB entegrasyonu başarılı; canlı TMDB 8/8.
- HTML CI/production smoke + Playwright run 47644112895 **SUCCESS**.
- Maintenance Analysis run 47644112919 **SUCCESS**.
- PR #71 Android run 47644112925 ilk denemesi Maven Central 429 nedeniyle dış bağımlılık indirme aşamasında başarısız oldu; yalnızca başarısız job yeniden çalıştırıldı, sonuç bekleniyor.
- Test APK artifact URL: https://github.com/SiriusBrahim/Cinethos/actions/runs/47644107950/artifacts/15985557062.
- ANDROID_NATIVE güncel HEAD 3012bc0; master HEAD 051a746068169f27ffad69e705b6c6e2ab81c59e olarak kaldı. PR #71 açık, draft ve merge edilmedi.
- Fiziksel cihazda yeni APK ile kullanıcı regresyonu henüz yapılmadı; Faz 2 kabulü bekliyor.


### Oturum 16 — görsel parite token başlangıcı
- Commit c087ff5db41ae10a5eb1521046598c21cdd30756 ile Compose radius değerleri HTML tokenlarıyla 4/6/10/14/20 dp olarak eşitlendi; spacing ölçeğine 40 ve 56 dp eklendi.
- Android renk paleti HTML ile zaten aynıydı. Tipografi font dosyaları henüz Android'e eklenmedi; Playfair Display / Plus Jakarta Sans / JetBrains Mono eşleştirmesi açık.
- Push Android run 47644744789 ve PR Android run 47644749242 doğrulama bekliyor.


### Oturum 16 — özel durum semantiği son düzeltmesi
- İlk yorumda normal liste seçiminin hidden/disliked tercihlerini temizlemesi önerilmişti. HTML kaynak modeli ve kullanıcının "izledim + ilgilenmiyorum" ayrımını koruma beklentisiyle bunun yanlış olduğu doğrulandı; davranış geri alındı.
- Nihai uygulama: setWatchStatus yalnız watchStatus alanını günceller. MediaUi.filterLibrary normal izleme listelerini watchStatus ile, Gizlenen/İlgilenmiyorum listelerini specialStatus ile filtreler. Aynı içerik iki liste grubunda da görünebilir.
- Testler: watch status değişirken iki özel tercihin korunması; aynı kaydın İzledim+İlgilenmiyorum ve İzleyeceğim+Gizlenen listelerinde eşzamanlı görünmesi; P-003 parity testi tekrar durum değiştirme adımını kapsar.
- Commit 3a885135e7d36a4d454a7502d7e952caf40847ad; CI sonucu bekleniyor. Önceki 3012bc0 APK'sı bu son semantik düzeltmeyi içermediğinden yeni test için kullanılmamalı.


---

## Oturum 3 — 2026-12-06 — Faz 2 regresyonları, Discover geri dönüşü ve APK dağıtımı

**1. Oturum numarası:** 3

**2. Tarih:** 2026-12-06

**3. Çalışılan aşama:** Faz 2 — kullanıcı cihaz testlerinden gelen düzeltmeler; CI/APK teslim süreci

**4. Branch ve commit zinciri**
- Başlangıç uzak ANDROID_NATIVE HEAD: 527e215599ad790793cfd6e4359ab17ea0504eb2.
- Bu oturumdaki uygulama/CI commit'leri:
  - 1d54a1a — CI test imzalama desteği ve artan versionCode.
  - bbc40e4, 935e690 — APK-only artifact, test sonrası yayınlama ve signing secret doğrulaması.
  - 46e5faf — bağımsız watch/special state semantiğine uygun test beklentisi.
  - acd0fa5, 00ccad1, b74935a, 3ba59ed — Discover oturum verisi ve grid scroll state'inin NavHost üstüne taşınması.
  - f635f6f, c2b062b, 06e7595, e21542a — APK test sonrası yükleme, doğrudan prerelease APK asset'i ve güvenilir PR/dispatch yayın koşulları.
  - 9dcbb8f — kalıcı test imzası kurulum dokümanı.
- Oturum sonu kod HEAD: e21542ae59acfd6d3695166ee741c7682d6dc17d. Sonraki doküman commit'i ayrıca branch HEAD'i ilerletebilir.

**5. Amaç**
- Son Android CI testindeki başarısız testin gerçek nedenini düzeltmek.
- Kullanıcının Keşfet'te detaydan geri döndüğünde aynı yüklenmiş sayfalara ve kart konumuna dönmesini sağlamak.
- APK'yı proje arşivinden ayırmak, doğrudan indirmeyi kolaylaştırmak ve ileride kurulu uygulamanın üstüne güncelleme kurabilmek.

**6. Yapılanlar**
- DiscoverSessionState eklendi. Medya türü, seçili filtre, katalog sonucu, öneri sayfaları, görülen anahtarlar, yükleme bayrağı ve istek sayaçları artık CinethosApp içinde NavHost dışında sahipleniliyor.
- LazyGridState CinethosApp seviyesine taşındı; MediaPosterGrid dışarıdan grid state alabiliyor.
- Tamamlanmış katalog/öneri istekleri için request key saklanıyor; detail ekranından dönüşte tamamlanmış ilk sayfa gereksiz yere tekrar yüklenmiyor. Profil veya medya türü değişince kişisel öneri oturumu temizleniyor.
- Önceki run 47645302260 logu okundu: APK derlemesi başarılıydı; test paketi 205 test / 1 failure / 8 skipped. Tek hata MediaUiTest.libraryFiltersSeparateSpecialStatesAndTypes testinin, özel tercihli satırların normal watchlist'ten çıkarılmasını beklemesiydi. Bu beklenti kullanıcı tarafından belirlenen bağımsız watchStatus/specialStatus semantiğiyle çelişiyordu.
- Test, Gizle/İlgilenmiyorum işaretli ancak watchStatus=watchlist olan kayıtların Watchlist ve ilgili özel listelerde birlikte görünmesini bekleyecek şekilde düzeltildi.
- Android workflow APK artifact'ini yalnızca app-debug.apk içerecek şekilde sadeleştirildi ve testlerden sonraya taşındı.
- Güvenilir native branch build'lerinde GitHub prerelease'e doğrudan .apk asset'i ekleniyor; Actions artifact 14 gün saklanıyor.
- CI versionCode değeri GitHub workflow run number üzerinden artıyor.
- Gradle, Actions Secrets'tan enjekte edilen kalıcı test keystore'u kullanabilecek şekilde düzenlendi. Keystore repoya yazılmıyor.
- docs/ANDROID_TEST_APK_SIGNING.md oluşturuldu; gerekli secret adları ve ilk kurulum adımları belgelendi.

**7. Kullanıcı eylemi / sınır**
- Kalıcı imza için kullanıcı GitHub repository Settings → Secrets and variables → Actions altında dört secret oluşturmalı: CINETHOS_DEBUG_KEYSTORE_BASE64, CINETHOS_DEBUG_STORE_PASSWORD, CINETHOS_DEBUG_KEY_ALIAS, CINETHOS_DEBUG_KEY_PASSWORD.
- Bu secret'lar eklenmeden CI geçici runner debug imzasına döner; üzerine kurulum garantisi verilemez.
- İlk kalıcı imzalı APK'nın sertifikası eski CI APK'larından farklı olacağından, yerel veriler yedeklendikten sonra bir defalık eski uygulamayı kaldırma gerekebilir. Sonraki kalıcı imzalı sürümlerde kaldırma gerekmemelidir.

**8. Test ve CI**
- Bu oturumda yerel Android SDK/Gradle testi çalıştırılmadı; kod doğrulaması GitHub Actions üzerinden sürüyor.
- Push workflow run: 47649774305 — son kontrol anında devam ediyor.
- PR workflow run: 47649779257 — son kontrol anında devam ediyor.
- Önceki run 47645302260: assembleDebug, Room schema, APK kimlik ve TMDB BuildConfig adımları başarılı; Robolectric 205 testte 1 başarısız / 8 atlanan. Bu başarısız test beklentisi güncellendi, ancak düzeltmenin CI sonucu henüz alınmadı.
- Canlı TMDB ve PR test sonuçları bekleniyor. Bu oturum için "CI geçti" beyanı yoktur.

**9. Kalan işler**
- Güncel push ve PR workflow sonuçlarını doğrula; derleme veya test hatası varsa logdan düzelt.
- Dört kalıcı imza secret'ı kullanıcı tarafından oluşturulduktan sonra yeni build al; APK sertifikasını ve versionCode değerini doğrula.
- Kullanıcı yeni APK'yı fiziksel cihazda kurup Keşfet'te 100. karta ilerleme → detay açma → geri dönme senaryosunu doğrulamalı.
- HTML kaynak referansına göre tam görsel Compose paritesi hâlâ açık; fontlar, Discover hero, Library stats, kart detayları ve ekran görüntüsü karşılaştırması tamamlanmış değil.
- Supabase online auth/profile ve yerel/online veri aktarımı ayrı kapsam olarak açık.
- PR #71 açık/taslak tutulur; master'a merge yapılmaz.

**10. Aşama kabul kararı**
- **BEKLİYOR.** CI ve fiziksel cihaz regresyonu henüz sonuçlanmadı.


### Oturum 3 ek notu — CI testi ve signing secret doğrulaması
- Push run 47649774305: APK assemble, Room schema ve APK identity/TMDB kontrolü başarılı; test adımında 205 test / 4 failure / 8 skipped. Dört hata LocalRecommendationUseCaseTest içindeki Robolectric MavenArtifactFetcher / HttpURLConnection IOException kaynaklı dış artifact indirme hatalarıydı. Önceki MediaUiTest watchlist assertion hatası bu çalışmada görünmedi.
- Loglarda dört CINETHOS_DEBUG_* secret değerinin boş olduğu açıkça görüldü; bu nedenle run geçici runner debug anahtarı kullandı. Kalıcı imza henüz aktif değil.
- Commit efb22e8 ile yalnız MavenArtifactFetcher imzası içeren test raporlarında üç denemeye kadar retry eklendi. Assertion hataları retry edilmeden doğrudan başarısız sayılır.
- Yeni push run 47650205434 ve PR run 47650209444 başlatıldı; sonuçlar bekleniyor.

## Oturum 17 — 2026-12-06 — Faz 3: tasarım token haritası, modül registry ve "Daha Fazla" hub'ı

**1. Başlangıç durumu**
- Uzak `ANDROID_NATIVE` bu oturum başında `9084f8a` idi; yerel `944caf7` onun atasıydı. `git merge --ff-only` ile ilerletildi, çakışma/force/rebase yok.

**2. Faz hedefi**
- Faz 3: CSS token envanterinin Compose karşılığı, 5 hedefli kabuk + "Daha Fazla" hub'ı, ortak bileşen ve durum yüzeylerinin doğrulanması.

**3. Yapılan işler**
- `ui/theme/Tokens.kt`: `CinethosPalette` (gold/accent/danger/success/purple + yumuşak ve kenar tonları, scrim, medya overlay), açık/koyu palet, `LocalCinethosPalette`, `Motion` (120/220ms), `ShellSizes` (header 56dp, control 38dp, rail 232dp, poster 84–260dp). `CinethosTheme` paleti composition local olarak yayınlıyor.
- `ui/navigation/ModuleRegistry.kt`: HTML `src/app/module-registry.ts` kimlikleriyle birebir eşleşen 11 kayıt (`home`, `discover`, `list`, `taste-map`, `relationships`, `series`, `season-calendar`, `operations`, `profile`, `backup`, `settings`), `ModuleStatus.AVAILABLE/PLANNED`, `moreHub` türetimi ve test edilebilir `AppLayout` (840dp raf eşiği).
- `ui/navigation/AppDestination.kt`: beşinci hedef `MORE` ("Daha Fazla") + `Routes.MORE`.
- `ui/screens/MoreScreen.kt`: gruplu hub; yalnız route + ekranı olan modüller tıklanabilir, planlı modüller "Yakında" etiketiyle pasif satır. Boş placeholder ekran açılmıyor.
- `ui/CinethosApp.kt`: `more` route'u, `MoreScreen` bağlantısı, sabit breakpoint yerine `AppLayout.useNavigationRail`.
- `docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`: CSS değişkeni → Compose sembolü tabloları (renk, tipografi, boşluk/yarıçap/gölge/hareket, kabuk ölçüleri), bileşen sahipliği ve doğrulama notları.
- Durum yüzeyleri tarandı: `StatePanel`/`ErrorPanel`/`NoticeCard` Home, Discover, Library, Search, Detail, Backup ekranlarında kullanılıyor; ayrı ham hata kutuları yok.

**4. HTML kaynakları**
- `src/styles/tokens.css`, `src/index.css`, `src/utils/theme.ts`, `src/shared/brand.ts`, `src/design-system/cards/*`, `src/app/navigation.ts`, `src/app/module-registry.ts`, `src/components/Header.tsx`, `src/components/ui-states.tsx`.

**5. Testler**
- Yeni `ui/DesignSystemTest`: 8 test — palet/ölçek token değerleri, tema palet yayını (koyu/açık), registry kapsamı ve route zorunluluğu, 5 hedef + dock/hub ayrımı, 840dp raf eşiği, hub'da yalnız hazır modülün tıklanabilir olması (planlı satırda `OnClick` semantiği yok), 48dp dokunma hedefi, fontScale 1.3.
- Odaklı çalıştırma: `DesignSystemTest` 8/8 başarılı (ilk denemede testin kendi `setContent` çift çağrısı düzeltildi; üretim kodu değişmedi).
- Tam Android paketi: **213 test / 0 failure / 0 error / 8 skipped** (`:app:testDebugUnitTest --rerun`); atlanan 8 test yalnız `TmdbLiveIntegrationTest` (yerelde TMDB anahtarı yok).

**6. Cihaz / görsel doğrulama**
- Ekran görüntüsü karşılaştırması ve TalkBack taraması **NOT RUN**: emülatör/cihaz yok.
- Küçük/geniş ekran davranışı yalnız birim düzeyinde (840dp eşiği) doğrulandı; gerçek layout ölçümü yapılmadı.

**7. Açık işler**
- Faz 3 kabulü için ekran görüntüsü seti ve TalkBack taraması cihazda tamamlanmalı.
- `HeroCard`, `MetricCard`, `ProgressCard`, `RelationshipCard` bileşenleri kendi ekran fazlarıyla gelecek.
- Zevkim/İlişki Keşfi/Seriler/Sezon Takvimi/İşlem Merkezi ekranları Faz 8–11 kapsamında; hub'da "Yakında" olarak duruyor.

**8. CI sonuçları (commit 57e6b15)**
- `Cinethos Native Android APK` (PR run 48144501998): **success** — assemble, Room şeması, APK kimliği, Robolectric paketi ve canlı TMDB testi dahil.
- `Cinethos Native Android APK` (push run 48144487727): ilk denemede yalnız canlı TMDB `pagingReturnsTheNextPage` düştü (TMDB sayfa 1–2 çakışması, canlı veri kayması); yeniden koşuda adım 12'de 150 test `MavenArtifactFetcher` / `IOException` ile düştü — runner Robolectric `android-all` artifact'ını indiremedi (üç retry da başarısız). Kod regresyonu değil; aynı commit'in PR koşusu ve yerel tam paket (213/0/8) geçti.
- `Lint, Test, Build & Production Smoke Test` ve `Salt okunur bakım analizi`: **failure**, tek neden `npm audit --omit=dev --audit-level=high` → `exceljs → archiver/unzipper/glob` danışmanlıkları (2 high, 5 moderate). Bu oturumda `package.json` değişmedi; lint, tip kontrolü, 1085 birim + 440 taste testi, production build ve Playwright E2E başarılı.
- Playwright E2E ve Vercel Preview Comments: **success**.
- Not: audit kapısı ve Robolectric indirme sorunu bu fazın koduyla ilgili değil; ayrı bir CI/bağımlılık işi olarak ele alınmalı.

**9. Commit'ler**
- `a299aad` feat(android): add phase 3 design tokens, module registry and more hub
- `d1b3d3d` test(android): cover phase 3 tokens, registry and shell behaviour
- `57e6b15` docs(android): record phase 3 token map and shell evidence

## Oturum 18 — 2026-12-08 — Denetim geri bildirimi: A3/A4/A6 kapanışı, CI sağlamlaştırma

**1. Başlangıç durumu**
- Yerel = uzak `ANDROID_NATIVE` = `a8b098f`; çalışma ağacı temiz. `master` dokunulmadı (`051a746`).

**2. P0 — önceki bulguların durumu**

*A3 (aktif profil tek doğruluk kaynağı) — ÇÖZÜLDÜ, commit `cbdafa2`.*
- Önce: `selectProfile` hem Room `document_metadata` hem SharedPreferences'a yazıyor, okuma yalnız SharedPreferences'tan yapılıyordu.
- Şimdi: kanonik kaynak Room `document_metadata.activeProfileId`. `activeProfileId()` artık `suspend`; kanonik kayıt yoksa eski SharedPreferences değerini tek seferlik ve idempotent biçimde metadata'ya taşır. `selectProfile` yalnız metadata yazar; eski kopya güncellenmez.
- Yedek geri yükleme: MERGE kullanıcının kendi profilini korumak için import öncesi seçim yakalanıp `synchroniseActiveProfile`'a veriliyor (`AndroidBackupGateway`).
- `LocalStore.activeProfileId()` suspend oldu; `CinethosApp` seçimi `LaunchedEffect` içinde yüklüyor.
- Testler: `activeProfileIsCanonicalInRoomAndLegacyPreferenceIsMigratedOnce`, `RealWebBackupImportTest.mergeKeepsTheUsersOwnActiveProfileInSync`, `BackupStartupTest`.

*A4 (etkinlik zaman damgaları) — DOMAIN KISMI ÇÖZÜLDÜ, commit `93f428b`; sıralama UI'ı Faz 4'e ertelendi.*
- `ItemTimestamps.effectiveMs` zaten vardı; `ratedAt` ve `firstAddedAt` eksikti, eklendi. Alan yoksa satır `updatedAt`, o da yoksa `null` döner.
- Yeni `ItemTimestampsTest` (Robolectric runner; `org.json` stub'ını önlemek için) 6 test: ratedAt, firstAddedAt, en yeni etkinlik, not güncellemesi senaryosu, bozuk payload, eksik alan.
- Kütüphane sıralama seçenekleri ve “son etkinlik” UI başlığı Faz 4 kapsamına yazıldı (roadmap A4 maddeleri).

*A6 (instrumented test kalıntısı) — KALINTILAR ÇÖZÜLDÜ, commit `801d28f` + `cbdafa2`; emülatör job'u Faz 13'e ertelendi.*
- `ExampleInstrumentedTest.java` ve `ExampleUnitTest.java` uzak commit `801d28f` ile kaldırılmıştı; doğrulandı.
- `res/xml/file_paths.xml` için manifest ve kaynakta `FileProvider`/`file_paths` referansı yok; dosya kaldırıldı (yedekleme SAF `content://` URI'ları kullanır).
- Gerçek cihaz/emülatör instrumented işi bu ortamda kurulamıyor; Faz 13 release kabulüne bağlandı.

**3. P1 — TalkBack ve ekran görüntüsü kararı**
- Karar: bu iki kabul **Faz 3'ten Faz 13'e devredildi**. Gerekçe: ikisi de cihaz/emülatör ve görsel karşılaştırma altyapısı gerektiriyor; Faz 13'te “küçük ekran, tablet, yatay, fontScale 1.3, açık/koyu tema” ve “TalkBack ve dokunma hedefleri” maddeleri zaten release bloklayıcı olarak tanımlı.
- Faz 3'te kalan kanıt: 360dp alt gezinme / 840dp raf eşiği, fontScale 1.3, koyu-açık palet, 48dp dokunma hedefi, geri tuşu davranışı testleri.
- Roadmap Faz 3 kabul metni bu kararla güncellendi; cihazda yapılmayan test “yapıldı” sayılmadı.

**4. P2 — Robolectric artifact indirmesi**
- `app/build.gradle`: `android-all-instrumented:15-robolectric-12650502-i7` `robolectricSdk35` configuration'ı ile sabitlendi. Başta SDK 34 jar'ı da sabitlenmişti; CI'da Maven Central bu jar için HTTP 429 (Too Many Requests) döndürdüğü ve SDK 34 kullanan tek test (`LocalRecommendationUseCaseTest`, Room in-memory) sürüme bağlı olmadığı için `@Config(sdk = [35])` yapıldı ve ikinci jar kaldırıldı.
- `prepareRobolectricSdk` Copy görevi jar'ı `build/robolectric-sdk/` dizinine kopyalıyor; test görevleri `robolectric.offline=true` ve `robolectric.dependency.dir` ile çalışıyor. Test JVM'i artık framework jar'ını ağdan çekmiyor; yalnız Gradle bağımlılık çözümü Maven Central'a bakıyor.
- Yerel doğrulama: tek jar ile tam paket 220 test / 0 hata / 8 atlandı, indirme olmadan ~1 dk 20 sn.

**5. P3 — npm audit kapısı**
- `package.json` overrides: `glob ^14.0.9`, `unzipper ^0.12.5` (exceljs 4.4.0 korunuyor, major yükseltme yok). `package-lock.json` yeniden üretildi.
- `npm audit --omit=dev --audit-level=high` → **found 0 vulnerabilities**. `npm run build` ve `npm test` (1085 test, 0 fail) yerelde geçti.

**6. Test sonuçları (yerel)**
- Android: `:app:testDebugUnitTest --rerun` → **220 test / 0 failure / 0 error / 8 skipped** (atlananlar yalnız `TmdbLiveIntegrationTest`, anahtar yok).
- Node: `npm test` 1085 pass / 0 fail; `npm run build` başarılı; `npm audit` temiz.
- Cihaz/emülatör: **NOT RUN** (P1 kararı).

**7. Commit'ler**
- `cbdafa2` fix(android): make room the single source for the active profile (+ `file_paths.xml` kaldırma)
- `93f428b` fix(android): read every html activity timestamp
- `23106ee` build(android): pin robolectric framework jars for offline tests
- `582608d` chore(deps): pin glob and unzipper past published advisories

**8. CI**
- Bu commit'ler için CI sonucu push sonrası ayrıca izlenecek; önceki turda görülen iki kırmızı (Robolectric indirme, npm audit) bu oturumda kökten ele alındı.

**9. İlk CI turu (80ebae8) ve paging düzeltmesi**
- `Lint, Test, Build & Production Smoke Test` **success**, `Salt okunur bakım analizi` **success**, `Playwright E2E` **success** → npm audit kırmızısı kapandı.
- Android işi `Live TMDB integration test` adımında düştü; Robolectric adımı bu kez **indirme olmadan** geçti (P2 tuttu). Tek hata: `TmdbLiveIntegrationTest.pagingReturnsTheNextPage` — canlı discover sıralaması iki istek arasında kaydığı için "page 1 ∩ page 2 boş" iddiası kırılgan.
- Düzeltme: iddia "sayfa 2 boş değil ve kesişim sayfa boyutunun yarısından az" olarak değiştirildi; sunucu `page` parametresini yok sayarsa kesişim %100 olur ve test yine yakalar.
- İkinci turda (ae1b73f) paging testi geçti ancak `prepareRobolectricSdk` Maven Central'dan `android-all-instrumented:14-...` için HTTP 429 aldı. Bu yüzden SDK 34 jar'ı kaldırıldı (`LocalRecommendationUseCaseTest` → `@Config(sdk = [35])`), tek jar kaldı.
- Workflow adımı da sağlamlaştırıldı: Gradle çıktısı log'a alınıp `MavenArtifactFetcher|android-all-instrumented|status code 429|Could not download|Could not resolve all files` durumunda 3 denemeye kadar 20 sn arayla yeniden deneniyor; assertion hataları yeniden denenmiyor.
- Üçüncü tur (`947703a`): **tüm kontroller yeşil** — Build native Kotlin / Compose debug APK (push + PR), Lint/Test/Build & Production Smoke Test, Playwright E2E, Salt okunur bakım analizi, Vercel. Live TMDB adımı da geçti.
- CI doğrulaması yalnız CI üzerinde yapıldı; cihaz/emülatör testi bu ortamda yok.

## Oturum 19 — 2026-12-08 — Faz 3 kapanışı

- Denetim kararı: **Faz 3 KABUL EDİLEBİLİR**. A3/A4 domain/A6 kalıntıları, Robolectric ve npm audit bulguları doğrulandı; CI `947703a` üzerinde tüm işler yeşil.
- Faz 4 için ilk iş olarak roadmap'e eklendi: kütüphane sıralama sözleşmesi ve `SavedItemEntity` şema kararı. `SavedItemEntity` bugün yalnız `updatedAt` kolonu tutuyor; `addedAt`/`completedAt`/`ratedAt` `payloadJson` içinde. Şema artışı gerekirse Room migration + `MigrationTestHelper` veri korunumu testi zorunlu.
- Commit disiplini notu: bundan sonra doküman/otomatik üretim commit'leri için de değişikliği özetleyen elle yazılmış, tek konulu mesajlar kullanılacak.

## Oturum 20 — 2026-12-08 — Faz 4 ilk iş: kütüphane sıralama sözleşmesi

**Karar**
- Sıralama sözleşmesi domain katmanında: `domain/library/LibrarySort.kt`. Dört seçenek: `RECENT` (varsayılan, son etkinlik), `ADDED` (eklenme), `TITLE` (TR collation), `RATING` (TMDB ortalaması). Eksik değer sonda; eşitlikte başlık → tür → kimlik; `UPCOMING` seçimi yok sayar.
- `SavedItemEntity` **değişmedi**, DB v2 kaldı, migration yazılmadı. Gerekçe: kütüphane satırları zaten `toMediaUi` içinde tek geçişte ayrıştırılıyor; zaman damgaları aynı geçişte okunuyor. İndeksli kolon v2→v3 migration + JSON'dan geri doldurma + `MigrationTestHelper` testi isterdi; mevcut boyutta kazanç yok. Tetik: > 5.000 kayıt, p95 sıralama > 16 ms veya SQL/paging içinde sıralama ihtiyacı.

**Kod**
- `ItemTimestamps.addedMs`: `addedAt` / `added_at` / `firstAddedAt` alanlarının en eskisi; `updatedAt` karışmaz.
- `MediaUi`: `addedAtMs` ve `activityAtMs` alanları `toMediaUi` içinde doldurulur.
- `ui/model/LibrarySorting.kt`: `MediaUi` → `LibrarySortKey`, `sortLibrary`.
- `filterLibrary`: varsayılan sıra artık `LibrarySort.DEFAULT` (davranış aynı, kaynak tek).
- `LibraryScreen`: "Sırala" pill satırı (`library_sort_row`, seçenek test etiketleri), yaklaşanlar için bilgi notu.

**Testler (yerel)**
- `LibrarySortTest` 7 test, `ItemTimestampsTest` +2 test; odaklı koşu (`domain.library.*`, `MediaUiTest`, `LibraryStateTest`) **BUILD SUCCESSFUL**.
- Cihaz/emülatör: NOT RUN (Faz 13).

### Kapanış — Faz 4 ilk iş denetimi

- Denetim kararı: **KABUL EDİLEBİLİR**. Sözleşme HTML referansıyla uyumlu, şema ertelemesi gerekçeli, test kapsamı iddialarla örtüşüyor, CI `bfb9371` yeşil.
- Açık kalan tek madde: sıralama pill'lerinin görsel kontrolü. Emülatör/cihaz olmadığı için NOT VIEWED; Faz 13 cihaz turuna bağlı.

## Oturum 21 — 2026-12-08 — Faz 4 dilim 1: Ana Sayfa panosu

- Yeni `domain/profile/HomeDashboard.kt`: sayaçlar, ortalama puan, tahmini izleme süresi, etkinliğe göre "Devam edenler" ve `addedAt` sırasına göre "Son eklenenler" rafları. HTML `dashboard.ts` kuralları.
- `HomeScreen`: iki sayaç satırı (Toplam/Film/Dizi ve İzliyorum/Sırada/İzledim), `home_summary` özeti (ortalama puan, süre, puanlı kayıt), raflar pano verisinden besleniyor.
- `HomeDashboardTest` 7 test eklendi; hedefli koşu BUILD SUCCESSFUL.
- Şema değişmedi, DB v2.
- Kapsam dışı bırakılanlar (açık maddeler): +1 bölüm yazma yolu, aktivite zaman çizelgesi, Sana Özel rafı (Faz 5 verisi), mood/genre/provider filtreleri, pagination/skeleton, keşifte tekrar önermeme.

### CI notu — 2026-12-08

- `ba7fea3` ilk turda Android işi kırmızıydı. Neden kod değil: `prepareRobolectricSdk` görevi `android-all-instrumented-15-robolectric-12650502-i7.jar` dosyasını Maven Central'dan indirirken **HTTP 429 (Too Many Requests)** aldı. Yerelde 236 test geçti, derleme ve şema adımları CI'da da geçti.
- Yapılan: iş yeniden çalıştırıldı ve **6/6 kontrol yeşil** oldu (aynı `ba7fea3`).
- Kalıcı önlem: Robolectric test adımındaki retry 3 denemeden 5 denemeye çıkarıldı, bekleme 20/40/80/120 sn olarak arttırıldı. 429 uzun sürdüğünde ilk 20 sn'lik tek deneme yetmiyordu.

## Oturum 22 — 2026-12-09 — Faz 4 dilim 2: daraltılmış +1 bölüm

**Önce veri denetimi**
- `TmdbDetailsDto` ve `toLibraryPayload` ne `number_of_episodes` ne `season_episode_counts` yazıyor; `MediaUi` yalnız `number_of_episodes` okuyor.
- Repo genelinde dolu `season_episode_counts` yok: tüm fixture'larda `{}`. Yalnız `scripts/generate-parity-fixtures.ts` içindeki bellekte kalan bir test nesnesi dolu.
- `number_of_episodes` yalnız web yedeğinden gelen bazı kayıtlarda var (`p-013`: 62; gerçek web fixture: 20 ve 73).
- Sonuç: sezon devri bu dilimden çıkarıldı. Sayaç +1, bilinen toplamda kapak ve `completed` kaldı.

**Kod**
- `domain/series/EpisodeProgress.kt`: `advanceTvEpisode` aktif sezonu seçer (current → en yüksek sezon → 1), sayacı +1 artırır, `number_of_episodes` ile kapaklar, `reachedEnd` döner. Film `null`.
- `MediaUi`: `watchedEpisodes` alanı (`watched_episodes`) eklendi; bozuk girdi atlanır.
- `CinethosLocalRepository.advanceEpisode`: payload'a `season_progress`, `episodes_watched`, `current_season`, `status`, `watchedAt`, `updatedAt`, gerekirse `completedAt` yazar. `watched_episodes` varsa yeni bölüm numarası eklenir; yoksa alan yaratılmaz. Diğer payload alanları korunur. Kapakta ve zaten `completed` ise satır değişmez.
- `LocalStore.advanceEpisode` eklendi; `FakeLocalStore` satırı değiştirmeden döndürür.
- `LibraryActions`: kayıtlı dizide "+1 bölüm" satırı (`action_advance_episode`). `CinethosApp.advanceEpisode` yazar ve snackbar ile bildirir; iyimser katman yok.

**Testler**
- `EpisodeProgressTest` 9 (JVM), `EpisodeProgressRepositoryTest` 7 (Room/Robolectric + backup export), `EpisodeAdvanceUiTest` 3 (Compose).
- Odaklı koşu BUILD SUCCESSFUL; tam paket **256 test / 0 hata / 8 atlandı** (41 XML).
- İlk koşuda iki hata: eksik `toMediaUi` importu ve testte aynı başlık yüzünden `saveItem` tekrarının 1397 kaydını 1399'a katması. İkisi de düzeltildi; testler gevşetilmedi.

**Bilinçli sınırlar**
- Sezon devri yok; sırasız işaretlerde "ilk izlenmemiş bölüm" seçilmez; Android kayıtlarında toplam bölüm bilinmediği için `completed` yalnız toplamı olan kayıtlarda oluşur.
- Şema değişmedi (DB v2); cihazda NOT VIEWED (Faz 13).

## Oturum 23 — 2026-12-09 — Faz 4 dilim 3: kaydetme yolunda bölüm toplamı

- Sorun: `number_of_episodes` yalnız TMDB detay yanıtında var; Android kaydı bu alanı yazmadığı için listeye eklenen dizi son bölümde `completed` olamıyordu.
- `TmdbDetailsDto`, `MediaDetails` ve `TmdbMapper.details` alanı taşır; 0/negatif değer `null` sayılır.
- `TmdbCatalogGateway.addToLibrary`: dizi için değer yoksa detay bir kez okunur (`withTmdbEpisodeCount`). Hata kaydı engellemez; film ve bilinen toplamda istek yok.
- `toLibraryPayload` değeri yalnız biliniyorsa yazar; `toMediaUi` geri okur. Böylece kayıt +1 bölümde kapağı ve `completed` durumunu kullanır.
- Testler: `SeriesEpisodeCountSaveTest` 6 (payload turu, bilinmeyen toplam, detay araması, atlama kuralları, ağ hatası, Room'da tamamlanma). Tam paket **262 test / 0 hata / 8 atlandı** (42 XML).
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (Faz 13).
- Kapsam dışı: `season_episode_counts`, sezon devri ve sırasız işaret kuralı (Faz 6).

## Oturum 24 — 2026-12-09 — Faz 4 dilim 4: Ana Sayfa "Son aktiviteler"

- HTML `dashboard.ts` `recentActivity` kuralı eklendi: tüm kayıtlar etkinliğe göre azalan, `limit` ile sınırlı. Android `HomeDashboard.recentActivity` `LibrarySort.RECENT` kullanır.
- `HomeScreen`: `home_recent_activity` etiketli "Son aktiviteler" bölümü; satırda başlık, yıl/tür/puan, durum ve `dd.MM.yyyy` tarih. Tarih yoksa gösterilmez.
- `activityDateLabel(activityAtMs, zoneId)`: test edilebilir, saat dilimi parametreli; 0/negatif değer `null`.
- Bilinçli sapma: HTML `d MMM yyyy` biçimi; Android `dd.MM.yyyy`. Aynı gün, yerel ayar verisinden bağımsız.
- Testler: `HomeDashboardTest` +3 (10 toplam), yeni `HomeActivityUiTest` 1 (Compose). Tam paket **266 test / 0 hata / 8 atlandı** (43 XML).
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (Faz 13).

## Oturum 25 — 2026-12-09 — Faz 4 dilim 5: keşfet kataloğunda sayfalama

- HTML `discover/state.ts` `catalogPage`, `catalogTotalPages` ve `loadingMore` karşılığı eklendi; Android katalog listesi önce tek sayfada kalıyordu.
- `CatalogGateway` iki yeni metot kazandı: `discoverPage(type, filter, page)` ve `discoverAllPage(filter, page)`. Varsayılan gövde sayfa 1'i mevcut metoda devreder; sonraki sayfada `Empty` döner, böylece sayfalamayan ağ geçidi sonsuz istek üretmez.
- `TmdbCatalogGateway`: metotlar gerçek TMDB sayfasını okur. "Tümü" filtresinde film ve dizi sayfası aynı numarayla birleşir; `hasMore` iki listenin `totalPages` değerinden gelir.
- `DiscoverScreen`: ilk sayfa satırları saklanır; ızgara sona yaklaşınca sonraki sayfa istenir ve `appendCatalogPage` ile eklenir. Aynı `key` iki kez görünmez. Sayfa hatası veya boşluğu satırları silmez, sayfalamayı durdurur. Alt yükleme göstergesi `MediaPosterGrid.loadingMore` ile gösterilir.
- Kapsam değişimi (profil/tür) ve filtre değişimi birikimi sıfırlar; detay ekranından dönüş birikimi korur (durum `DiscoverSessionState` içinde).
- Testler: yeni `CatalogPagingTest` 4 (ekleme sırası/tekrar, boş sayfa, sayfa 1 devri, sayfalamayan ağ geçidinde durma). Tam paket **270 test / 0 hata / 8 atlandı** (44 XML).
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (emülatör yok, Faz 13).

## Oturum 26 — 2026-12-09 — Faz 4 dilim 6: keşfet tür filtresi ve sıfırlama

- HTML `matchesSelectedGenre` gibi istemci tarafı: ek TMDB isteği yok, yüklenen kayıtların `genre_ids` alanı kullanılır.
- `domain/catalog/TmdbGenres.kt`: film ve dizi tür kimlikleri için Türkçe adlar. Bilinmeyen kimlik listelenmez.
- `filterCatalogByGenre(items, genreId)`: `null` tüm kayıtları döndürür.
- `DiscoverScreen`: katalog listesinin üstünde "Tüm türler" ve yüklenen kayıtlarda görülen türler için pill'ler (`discover_genre_*`). Seçim tekrar dokunuşla veya "Tüm türler" ile sıfırlanır; tür/profil kapsamı değişince temizlenir. Sayaç görünen kayıt sayısını gösterir.
- Testler: yeni `GenreFilterTest` 4 (null tür, eşleşme, bilinmeyen tür, film/dizi etiketleri). Tam paket **274 test / 0 hata / 8 atlandı** (45 XML).
- Bilinçli sınırlar: tür listesi yüklü kayıtlardan türetilir; mood Faz 5 zevk motoruna, sağlayıcı filtresi TMDB watch-provider verisine bağlı.
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (Faz 13).

## Oturum 27 — 2026-12-09 — Denetim düzeltmesi: "Listemdekileri Gizle" ve CI kanıtı

- Denetim P2-5: kutucuk yalnız `popular`/`top_rated` listelerinde görünüyor ama süzgeç öteki listelerde de uygulanıyordu. `HideListedCatalogFilterIds` (`isHideListedAvailable`) tek kaynak oldu; süzgeç de yalnız bu listelerde çalışır.
- Denetim P2-6: tercih artık `DiscoverPreferencesStore` ile profil bazında `SharedPreferences` (`cinethos-ui-settings`) üstünde saklanır. Profil/tür değişimi tercihi sıfırlamaz; testler `InMemoryDiscoverPreferences` kullanır.
- Denetim P2-7: gizleme ızgarayı 20'nin altına düşürdüğünde `shouldRequestMoreDiscoverPage` sonraki sayfayı ister; HTML'in sayfa tamamlama davranışıyla aynı.
- Denetim P1-7 açık: HTML "Gizli Cevherler" (gems) listesi Android'de yok; yeni TMDB keşif sorgusu gerektirir. Yol haritası maddesi bu yüzden `[ ]` YARIM.
- Denetim P0-2: assemble adımı üç denemede de düşüyordu, iş logu 403 dönüyordu. Adıma tam Gradle çıktısı (`--stacktrace`), runner ortamı (disk/bellek/Java) ve başarısızlıkta `assemble-diagnostics` artifact'ı eklendi. İlk çalıştırmada kök neden kanıtlandı: `repo.maven.apache.org` **HTTP 429 Too Many Requests** (205 istek); build daha yapılandırma aşamasında, Kotlin Gradle eklentisi çözülürken düşüyordu. Kod hatası değil.
- Düzeltme: `settings.gradle` iki blokta da önce Google'ın Maven Central aynasını (`https://maven-central.storage-download.googleapis.com/maven2/`) deniyor; ayna eseri bulamazsa Gradle `mavenCentral`/`gradlePluginPortal`'a düşer. Aynanın KGP 2.0.21 ve compose-compiler 2.0.21 POM'ları `200` döndüğü doğrulandı. Üç denemeli retry korunuyor.
- Ayna sonrası CI assemble geçti; hata sonraki adıma kaydı: "Verify APK identity and TMDB configuration". Neden: **lint adımı** `generateDebugBuildConfig`'i anahtarsız yeniden çalıştırıyor ve `BuildConfig.java` alanını boş yazıyordu; APK sağlamdı, doğrulama yanlış dosyaya bakıyordu. Lint adımına da `TMDB_API_KEY` verildi; doğrulama adımı artık BuildConfig adaylarını listeler ve eksik dosya ile boş anahtarı ayrı mesajla bildirir.
- Doğrulama: `assembleDebug` ve `--refresh-dependencies` yerel olarak yeşil. CI'da `3c0ef62` için `android.yml` pull_request ve push çalıştırmaları **yeşil**: assemble, lint, Room şeması, BuildConfig doğrulaması, Robolectric testleri, canlı TMDB testi, APK yükleme ve ön sürüm yayını. `ci.yml` de yeşil. Böylece denetim P0-2 kapandı.
- Testler: yeni `DiscoverHideListedTest` 5. Tam paket **283 test / 0 hata / 8 atlandı** (47 XML); `assembleDebug` ve `lintDebug` yeşil.
- Şema değişmedi (DB v2). Cihazda NOT VIEWED (emülatör yok, Faz 13).

## Oturum 28 — 2026-12-10 — P1 kapanış turu (Ajan 1 istemi, Aşama A)

Başlangıç uç: `eeef9ea`. Yerel doğrulama anahtarsız yapıldı (`TMDB_API_KEY` tanımsız).

- **P1-1 / A9 — TMDB kimlik bilgisi APK'dan çıkarıldı.** `build.gradle` artık `TMDB_API_KEY` / `TMDB_READ_TOKEN` alanlarını yazmıyor. Yerine `TMDB_BASE_URL` (özellik/ortam ile değiştirilebilir) ve `TMDB_PROXY_MODE` bayrağı var. `TmdbConfig` anahtarsız proxy modunu destekler; anahtar ve proxy yoksa `isConfigured=false` ve ekran "TMDB bağlı değil" der. Karar ve kabul edilen risk: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`. Workflow: assemble adımındaki "anahtar yoksa erken düş" ve BuildConfig'te anahtar arayan adım kaldırıldı; yerine APK'da kimlik bilgisi **olmadığını** doğrulayan adım geldi. Canlı TMDB testi anahtarı yalnız test JVM'ine alır; yoksa SKIPPED. Kanıt: `TmdbCredentialBoundaryTest` 4 test; anahtarsız `assembleDebug` + `lintDebug` + `testDebugUnitTest` yeşil.
- **P1-6 / A2 — MERGE zaman damgasız canlı satırı düşürmüyor.** `CinethosDao.applyBackupAtomically`: `itemMs`/`deletedMs` okunamıyorsa satır "eski" sayılmaz; korunur. Tombstone yalnız kanıtlanmış biçimde daha yeni canlı kayıt için çözülür, böylece silinmiş kayıt da sessizce geri dirilmez. Kanıt: `MergeTimestamplessItemTest` 2 test.
- **P1-5 — Tek Room fabrikası + migration testi.** `CinethosDatabase.build(context, name, allowMainThreadQueries)` eklendi; `CinethosApplication`, restart testi ve repository bu yolu kullanıyor; ölü `CinethosLocalRepository.create()` kaldırıldı. Yeni `Migration1To2Test` `MigrationTestHelper` ile `app/schemas` 1.json/2.json üzerinden 1→2 migration'da profil + kayıt korunumunu ve `catalog_cache` sütunlarını doğrular. Şemalar Robolectric'in gördüğü **debug** varlıklarına eklendi; release APK'ya girmez.
- **P1-2 / A13 — Başlıkla sessiz birleştirme kaldırıldı.** `saveItem` yalnız `tür:id` eşleşmesinde günceller. Aynı normalize başlık farklı kimlikle gelirse yeni satır yazılır; iki kayıt da korunur ve mevcut "Olası Çift Kayıt" paneli kullanıcıya onay sorar. Kanıt: `SaveItemDuplicateTitleTest` 2 test; eski sözleşmeyi doğrulayan iki test yeni sözleşmeye çevrildi (iddialar zayıflatılmadı).
- **P1-4 / A15 — Auto Backup kapalı.** `android:allowBackup="false"`; kural dosyası yok. Kullanıcı verisi yalnız uygulamanın JSON yedek akışıyla taşınır. Kanıt: `BackupPolicyManifestTest` 2 statik test. Cihazda backup/restore NOT RUN.
- **P1-7 — "Gizli Cevherler" listesi eklendi.** `domain/catalog/DiscoverGems.kt` HTML `catalog-loader.ts` gems dalını birebir taşır (`vote_average.gte=7`, `vote_count.gte=200`, `vote_count.lte=3000`, `popularity.asc`, 15 yıl). `TmdbApi.discover` ek parametre alır ve `vote_count.gte` varsayılanını ezebilir; `TmdbCatalogRepository.discoverGems` önbellek anahtarına parametreleri katar. "Tümü" kapsamında film + dizi birleşir, `vote_average` azalan sıralanır. `HideListedCatalogFilterIds` artık `gems` içerir. Kanıt: `GemsDiscoverTest` 7 test (MockWebServer ile gerçek istek parametreleri, gerçek SharedPreferences kalıcılığı). Sapma: HTML'deki ayrı `trending` kategorisi Android'de yok.
- **P1-3 / A14 — ViewModel + SavedStateHandle (kısmi).** `LibraryViewModel` (filtre, tür, sıralama) ve `DiscoverViewModel` (kapsam, filtre, tür) eklendi; `CinethosApp` bunları nav girdisi kapsamında kurar, ekranlar `SavedStateHandle`'dan geri yükler. Kanıt: `ScreenViewModelStateTest` 4 test. **YARIM:** veri yükleme durumları (loading/empty/error/success) hâlâ ekranın `DiscoverSessionState` akışında; süreç ölümü cihaz testi NOT RUN.
- Yerel sonuç: `assembleDebug` SUCCESS, `lintDebug` 0 hata, tam birim paketi **305 test / 0 hata / 0 error / 8 atlandı (54 XML)**. Atlanan 8 test `TmdbLiveIntegrationTest`. Anahtarsız yapıldı (`TMDB_API_KEY` tanımsız).
- CI (`2fe8fce`): `android.yml` push run **#377 / 48446679760** yeşil, `android.yml` pull_request run **#378 / 48446687566** yeşil (assemble anahtar secret'ı olmadan, lint, Room şeması, BuildConfig kimlik bilgisi kontrolü, Robolectric, canlı TMDB adımı, APK yükleme). `ci.yml` run **#746 / 48446687537** yeşil.
- Şema değişmedi (DB v2). Cihazda NOT VIEWED. Faz 5 (öneri motoru verisi) bu turda başlamadı.

## Oturum 29 — 2026-12-10 — 4. tur: P1 kapanışı ve Aşama B borçları

Başlangıç ucu: `b7fa358`. Yerel doğrulama anahtarsız yapıldı (`TMDB_API_KEY` tanımsız).

- **P1-8 / A1 — proxy istemcisi gerçekten bağlandı.** `TmdbApi.get` artık proxy modunda `<TMDB_BASE_URL>/api/tmdb?path=/discover/movie&...` çağırır; yol ve sorgu parametreleri aynen gider. Sunucudaki mevcut uç `src/server/tmdb-proxy.ts` bu sözleşmeyi zaten uyguluyordu (anahtar `TMDB_API_KEY` ortam değişkeninden, `api_key` sunucuda eklenir, izin listesi ve hız sınırı var). Eksik olan 429 `Retry-After` başlığı iletimi eklendi (`src/server/tmdb-proxy.ts`).
- **P3-5 — boş `api_key=` bitti.** Anahtar boşsa parametre hiç eklenmez; proxy modunda `api_key` ve `Authorization` gönderilmez.
- **P3-6 — kimlik kontrolü APK'ya taşındı.** `.github/workflows/android.yml` dex dosyalarında yapılandırılmış anahtarı, okuma tokenını ve JWT desenini arar; BuildConfig kontrolü de kalır.
- **P3-1 / P3-2 — tanılama ve tetikleyici.** Başarısızlıkta `assemble-diagnostics-*` ve `android-test-diagnostics-*` artifact'ları yüklenir; push tetikleyicisi `docs/**` yolunu da kapsar.
- **P2-8 — tür süzgeci sunucuda.** `CatalogGateway` metotları `genreId` alır; `with_genres` TMDB sorgusuna gider. Gems dalı da türü taşır. Tür değişince ilk sayfa yeniden istenir. İstemci süzgeci yalnız eski önbellek sayfaları için yedek olarak kaldı.
- **P2-9 — canlı satır + tombstone.** Kural (b) seçildi: satır veritabanında kalır, kütüphane görünümü yalnız kanıtlı biçimde daha yeni tombstone'u olan satırı gizler (`domain/library/TombstoneVisibility.kt`). Zaman damgası okunamazsa satır korunur.
- **P3-7 — YARIM.** Şema JSON'ları hâlâ `debug` varlıklarına ekleniyor; `MigrationTestHelper` Robolectric'te birleşik debug varlıklarını okur. `test`/`androidTest` source set'i bu okuma yolunu beslemiyor. Yorum koda uyuyor; release APK'ya girmiyor. Kalıcı çözüm için şema okuma yolunun dosya sisteminden beslenmesi gerekir.
- **P3-8 — test fabrikası.** `CatalogLibraryChainTest` artık `CinethosDatabase.build(context, name)` kullanır.
- **P3-9 — lint.** `DataExtractionRules` uyarısı manifestte gerekçeli `tools:ignore` ile kapandı; `allowBackup="false"` kararı ve `BackupPolicyManifestTest` sözleşmesi korundu.
- **P3-10 — gems "Tümü".** Birleşim, tekrar eleme ve puan azalan sıra gateway testiyle doğrulandı.
- **P1-3 / A14 — YARIM.** Sayfa ilerlemesi ve gizleme tercihi artık `SavedStateHandle`'a yazılır ve geri yüklenir. Yükleme/boş/hata geçişleri hâlâ `DiscoverSessionState` içinde. Oturum nesnesi NavHost üstünde tutulduğu için detay ekranından dönüşte sayfalar korunuyor; ViewModel'e taşıma etkinlik kapsamlı bir ViewModel ile yapılmalı.
- **Faz 5 başlamadı.** Aşama A tam kapanmadı (P1-3 ve P3-7 YARIM).

### Testler

- Yeni: `TmdbProxyModeTest` 5, `TombstoneVisibilityTest` 5, `DiscoverGenreServerFilterTest` 5, `GemsMergedDiscoverTest` 1, `ScreenViewModelStateTest` +2.
- Yerel paket: **323 test / 0 hata / 8 atlandı** (58 XML). 8 atlama `TmdbLiveIntegrationTest` (anahtar yok).
- `assembleDebug` yeşil; `lintDebug` 0 hata, 18 uyarı, 1 bilgi.
- Node proxy testi: `node --test tests/tmdb-proxy-retry-after.test.mjs` → 3/3 geçti.
- Cihaz/emülatör yok: süreç ölümü, backup/restore, TalkBack, gerçek proxy, gerçek 429 → **NOT RUN**.

### CI

- `72c58d9` için `android.yml` push **#414** (run `48546318765`): yeşil.
- Aynı uç için PR **#415** (run `48546331467`): yeşil. PR #71 açık ve taslak kaldı.
- Bu iki run yeni APK dex kimlik taramasını, 323 testi ve lint adımını geçti.

## Oturum — 2026-12-10 (5. tur: Aşama A kapanışı + Faz 5 başlangıcı)

**Branch:** freebuff/27370b3859775bf8f8625920 → push ANDROID_NATIVE. **HEAD (önce):** 22cc435.

**A1 / P1-3:** `DiscoverViewModel` içine `catalogLoadStateState` ve `recommendationLoadStateState` (MutableState) eklendi; `SavedStateHandle` anahtarları `discover.catalogState`, `discover.recoState`. Ekran bu durumları ViewModel'den okur (yedek: oturum nesnesi). `resetScopeState()` tür/süzgeç değişiminde sayfa + yükleme durumunu sıfırlar. Testler: `ScreenViewModelStateTest` +4 (geçişler, geri yükleme x2, kapsam sıfırlama). Toplam 327 test / 0 hata / 8 atlandı.

**A2 / P3-7:** `test.assets.srcDirs` denemesi Robolectric'in uygulama varlıklarını okumadığı için Migration1To2Test düştü; geri alındı. Madde YARIM: şema JSON'ları debug varlıklarında kalır (release APK'ya girmez). Sebep ve deneme belgelendi.

**A3 / P1-8:** `npm ci` (737 paket) + `npm run build` (Vite) başarılı. Sunucu `TMDB_API_KEY=dummy-key NODE_ENV=production` ile başladı. `/api/tmdb?path=/discover/movie&with_genres=28` → 401 (TMDB sahte anahtarı reddetti; proxy uç noktası çalışıyor, kimlik sunucudan ekleniyor). Gerçek 200 doğrulanmadı (geçerli anahtar yok). Dağıtım yapılmadı (yayın engeli). Node proxy testi 3/3 geçti.

**Faz 5:** Adım 1 — `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md` içine 15 skor ağırlığı tablosu (kaynak dosya:satır, normalizasyon, Android durumu; lovedSim yer tutucu). Adım 2 — `CandidateSignals` DTO'ya keywords, originalLanguage, runtimeMinutes, collectionName, providers alanları eklendi. Adımlar 3–8 (CandidateEnricher, lovedSim bağlantısı, POOL_PAGES kaldırma, cooldown kalıcılığı, explainer, parity raporu) açık.

**Yerel doğrulama:** assembleDebug yeşil, lint 0 hata / 18 uyarı / 1 bilgi, test 327 / 0 hata / 8 atlandı (58 XML). Cihaz, süreç ölümü, backup/restore, TalkBack, gerçek ağ 429, gerçek proxy: NOT RUN.

## Oturum — 2026-12-10 (6. tur: Faz 5 kod değişiklikleri)

**Branch:** ANDROID_NATIVE. **HEAD (önce):** f3b4305.

**Faz 5 adım 3 (kısmi):** `LovedSimilarity.kt` eklendi — brute-force lovedSim portu (genre, story, cast, atmosphere, era). `TasteProfileV3.lovedItems` + `TasteProfileBuilder` loved item toplama. `RecommendationEngineV3.score()` artık `LovedSimilarity.compute()` kullanıyor (0.5 placeholder kaldırıldı). `CandidateEnricher.kt` eklendi (MediaDetails'ten cast/collection/runtime zenginleştirme). `RecommendationExplainer.kt` eklendi (ScoreBreakdown → açıklama). `TmdbCatalogGateway`: POOL_PAGES=8 sınırı kaldırıldı, CandidatePoolManager tarzı tür bazlı sayfalama (hedef 40 aday). Yerel doğrulama: assembleDebug + lintDebug + testDebugUnitTest yeşil.

**Kalan:** CandidateEnricher TMDB detay çağrısıyla entegrasyon, cooldown kalıcılığı, parity raporu (tolerans/top-N/rank).

## Oturum — 2026-12-10 (7. tur: Parity testi + formül düzeltmeleri)

**Branch:** ANDROID_NATIVE. **HEAD (önce):** 7ebf775.

**ParityP010Test (6 test):** P-010 fixture ile HTML ↔ Android saf skor bileşenleri karşılaştırıldı (bayesianRating, actorFrequency, pairMatchScore, castHarmonyScore, genreSim, storySim, castSim, eraSim). Tolerans: 0.001. Tüm testler geçti.

**Bulunan ve düzeltilen formül farkları (LovedSimilarity.kt):**
- `calculateStorySim`: Dice katsayısı → HTML formülü (0.25 + 0.75 * min(1, shared/max(1,min(len,loved,8))))
- `calculateCastSim`: Dice katsayısı → HTML formülü (shared>=2→0.95, shared==1→0.80, else→0.15)
- `calculateAtmosphereSim`: taban 0.5 +0.3/+0.3 → HTML formülü (collection match→1.0, director match→0.95, no director→0.35, fallback→0.5)
- `calculateEraSim`: 1 - diff/20 → HTML formülü (max(0, 1 - diff/25))
- `pairMatchScore`: port edilmemiş → HTML formülü (sqrt(max(0,a)*max(0,b)))

**Yerel doğrulama:** assembleDebug yeşil, lint 0 hata / 18 uyarı / 1 bilgi, test 333 / 0 hata / 8 atlandı (59 XML).

## Oturum — 2026-12-11 (8. tur: P1-3 kapanışı + P1-8 dağıtım hazırlığı)

**Branch:** ANDROID_NATIVE. **HEAD (önce):** c43c6c1.

**P1-3 / A14 — orkestrasyon ViewModel'e taşındı.**
- `DiscoverViewModel` artık katalog ve öneri çağrılarını yürütür: `loadCatalog`, `loadNextCatalogPage`, `loadForYou`, `applyScope`, `resetForYou`, `restoreSelectionInto`.
- İstek tekilleştirme anahtarları (`scope`, ilk sayfa, sayfa anahtarı, "Sana Özel" anahtarı) ViewModel'de oturum ömründe tutulur; `SavedStateHandle`'a yazılmaz. Süreç ölümünden sonra ilk istek yeniden atılır.
- `DiscoverSessionState` yalnız geçici veri tutar: yüklenen sayfalar, gösterilen anahtarlar, birikim listesi. Kullanılmayan dört anahtar alanı kaldırıldı.
- `DiscoverScreen` artık repository çağrısı yapmaz; yalnız `model.loadX(...)` çağırır ve sonucu gösterir. Model verilmezse ekran kendi `DiscoverViewModel` örneğini kurar (önizleme/test), böylece mantık tek yerde kalır.
- İlk kapsam kurulumunda `SavedStateHandle`'dan gelen sayfa ilerlemesi korunur (önceki kodda kapsam sıfırlaması bu değeri eziyordu).

**P1-8 — dağıtım kılavuzu + üretim modu duman testi.**
- `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` eklendi: Docker/Node çalıştırma, TLS ters proxy, `-PTMDB_BASE_URL` ile derleme, `curl` duman testleri, doğrulanan/doğrulanamayan listesi.
- `npm ci` yeşil, `npm run build` yeşil.
- Anahtarsız üretim modu: `/api/tmdb-status` → `configured:false, source:demo`; `/api/tmdb?path=/discover/movie&with_genres=28` → 200, `_source:"demo"`, `X-CineTrack-Source: demo`.
- Sahte anahtarla: `/api/tmdb-status` → `configured:true, source:live`; `/api/tmdb` → 401 `status_code:7` (TMDB sahte anahtarı reddetti). İstek TMDB'ye gitti, anahtar sunucuda eklendi.
- İzin listesi: `path=/account` → 400, istemci `api_key=x` → 400, bilinmeyen parametre → 400.
- `node --test tests/tmdb-proxy-retry-after.test.mjs` → 3/3.

**Yerel doğrulama:** assembleDebug yeşil, lint 0 hata / 18 uyarı / 1 bilgi, test 338 / 0 hata / 8 atlandı (60 XML). Yeni: `DiscoverViewModelOrchestrationTest` 5, `ScreenViewModelStateTest` 10.

**Doğrulanmayan:** süreç ölümü cihazda (NOT RUN), Docker imajı (Docker kurulu değil), gerçek TMDB 200 (gerçek anahtar yok), HTTPS üzerinden uçtan uca istek (barındırma yok), cihazda APK → proxy zinciri (NOT RUN).

## Oturum — 2026-12-11 (9. tur: Ajan 2 bağımsız denetim bulgularının kapatılması)

**Branch:** ANDROID_NATIVE. **Başlangıç HEAD:** 2f218ee.

Bu turda Ajan 2 raporundaki kodla kapatılabilir maddeler uygulandı; cihaz ve gerçek TMDB gerektirenler açıkça NOT RUN bırakıldı.

**P2 — Çeşitlendirme HTML parity'si (rapor §4.1).**
- `RecommendationSelector.diversify` HTML `multiDimensionalDiversify` ile birebir üç geçişe çevrildi: 1. geçiş tür 5 / dönem 8 / popülerlik kademesi 10, 2. geçiş yalnız tür kotasını +2 gevşetir, 3. geçiş kalanları alır.
- `determineTier` artık gerçekten kullanılıyor; HTML'de olmayan yıl kotası kaldırıldı.
- `determineEra` / `determineTier` sınıflandırması teste açıldı.
- Test: `RecommendationSelectorTest` 7 → 10 (HTML `core.test.mjs` senaryosunun portu, gevşeme ve sınıflandırma testleri).

**P1 — P-010 test güvenilirliği (rapor §4.3).**
- Eski test benzerlikleri kendi içinde yeniden hesaplıyordu ve atmosferi hiç assert etmiyordu.
- Yeni test `LovedSimilarity.compute()` üretim fonksiyonunu gerçek `CandidateSignals` + `LovedItemFeatures` ile çağırır; fixture'daki `score`, `similarity`, `genreSim`, `storySim`, `castSim`, `atmosphereSim`, `eraSim` alanlarını karşılaştırır.
- Ayrıca farklı adayın daha düşük lovedSim ürettiği doğrulanır.
- Test: `ParityP010Test` 7/7.

**P1 — Surfaced profil izolasyonu (rapor §5, A14 yeni risk).**
- `SurfacedStore` API'si profil kapsamlı oldu: `activeCooldownKeys(profileId, ...)`, `recordSurfaced(profileId, ...)`, `clear(profileId)`, `clearAll()`.
- SharedPreferences anahtarı `surfaced:<profileId>:<mediaKey>` oldu; bir profilin 48 saatlik geçmişi diğerini etkilemez.
- `TmdbCatalogGateway.forYou` profil kimliğini geçirir.
- Test: `SurfacedStoreProfileIsolationTest` 4/4.

**P1 — A12 aday havuzu (rapor §5).**
- `CandidatePoolCollector`: film ve dizi için ayrı 500 benzersiz aday hedefi, tür bazında sayım, 25 trending + 25 discover sayfa sınırı.
- `TmdbCatalogGateway.candidatePool` artık bu toplayıcıyı kullanır; 40 adayda erken durma kaldırıldı.
- Enrichment bütçesi: en popüler 500 aday, 4 eşzamanlı istek; kalan adaylar özet sinyalle skorlanır.
- Test: `CandidatePoolCollectorTest` 3/3 (1000 benzersiz aday, hedefte durma, boş sayfa).

**P0 — A10 tombstone → öneri dışlama zinciri (rapor §5).**
- Dışlama kümesi tek kaynağa alındı: `RecommendationExclusions.keys(saved, hidden, disliked, tombstones)`. `forYou` bunu kullanır.
- Yeni test sil → tombstone → export → MERGE ve REPLACE_ALL import → selector akışını Room üzerinde uçtan uca doğrular; silinen, gizli, ilgilenilmeyen ve kütüphanedeki anahtarlar öneriye dönmez.
- Test: `TombstoneRecommendationChainTest` 2/2, `RecommendationExclusionsTest` 2/2.

**P0 — A1 eski WebView verisi göçü (rapor §5 ve §8).**
- `LegacyWebStorageSnapshot`: eski `localStorage` anahtarlarını (profiller, aktif profil, watchlist, preferences, favori oyuncular, deleted_keys) v3 yedek JSON'una çevirir.
- `LegacyWebStorageReader`: aynı `https://localhost` origin'inde sonda sayfası + JavaScript köprüsüyle veriyi okur (10 sn zaman aşımı).
- `LegacyMigrationCoordinator`: yalnız native veritabanı boşken, yalnız MERGE ile içe aktarır; ham dökümü `files/legacy/legacy-web-storage.json` dosyasına yazar; sonucu metadata'ya işler; başarısızlıkta yeniden dener.
- `docs/ANDROID_NATIVE_LEGACY_MIGRATION.md` eklendi (JSON ile aktarım alternatifi dahil).
- Test: `LegacyWebStorageSnapshotTest` 4/4, `LegacyMigrationCoordinatorTest` 3/3.
- Cihazda gerçek yükseltme ve WebView origin okuması **NOT RUN**.

**P2 — Workflow tetikleyicileri (rapor §9).**
- `ci.yml` push tetikleyicisine `ANDROID_NATIVE` eklendi.
- `android.yml` pull_request yol listesine `docs/**` eklendi.

**Dokümantasyon (D-01, D-02, D-03).**
- D-01: roadmap'teki "Faz 5 başlamadı" satırı gerçek duruma çevrildi; Faz 5 hâlâ TAMAMLANMAMIŞ (P-014 ve 15 bileşenli golden test açık).
- D-02: parity matrisindeki P-013/P-014 çakışması kaldırıldı; Series/universe → P-015, Operations → P-016.
- D-03: baseline'a SHA uzlaşma tablosu eklendi (kabul baseline / parity referansı / HTML master).

**Yerel doğrulama:** `assembleDebug` yeşil, `lintDebug` yeşil, **360 test / 0 hata / 8 atlandı** (66 XML). Önceki tur: 338 test.

**Doğrulanmayan (NOT RUN):** üretim TMDB ile 500+500 havuz ve rate-limit ölçümü, cihazda eski APK → yeni APK yükseltmesi, WebView origin okuması, süreç ölümü, TalkBack.

## Oturum — 2026-12-11 (10. tur: gizli anahtar kapısı düzeltmesi + denetim patch'i)

**P0 — Genel CI / B-32 gizli anahtar kapısı (yanlış pozitif).**
- `docs/ANDROID_NATIVE_PROXY_DEPLOY.md` 28. ve 37. satırlarda `TMDB_API_KEY` değişkenine açılı parantezli yer tutucu yazılmıştı; `assigned_secret` deseni bunu gizli anahtar sayıyordu.
- Yer tutucular `TMDB_API_KEY=YOUR_TMDB_API_KEY` biçimine çevrildi; tarayıcı `YOUR_` önekini örnek sayıp atlıyor.
- Yerel doğrulama: `node scripts/check-personal-data-leak.mjs` → "taraması temiz (896 izlenen dosya)", çıkış kodu 0.

**Denetim paketi.**
- Tüm çalışma ağacı farkı tek dosyaya aktarıldı: `android-native-audit.patch` (`git diff --binary HEAD`, izlenmeyen dosyalar `git add -N` ile dahil, 26 dosya).
- Durum listesi: `android-native-audit-status.txt`.
- Patch ters uygulama kontrolü (`git apply --check --reverse`) geçti; dosya çalışma ağacının birebir aynısı.
- Bu turda kaynak kodu değişmedi; yalnız bu belge ve proxy kılavuzu değişti.

**Kalan NOT RUN (değişmedi):** cihazda A1 yükseltme testi, üretim TMDB ile 500+500 havuz ölçümü, HTTPS proxy yayını.

## Oturum — 2026-12-11 (11. tur: A1 göç güvenliği + CI retryAfter)

**P0 — A1 WebView göç güvenliği.**
- `LegacyWebViewDataLocator`: gerçek Android WebView profil yapısı tespit edilir (`app_webview/Default/Local Storage`, `Default/IndexedDB`, `Default/databases`, eski `app_webview/IndexedDB`, alternatif `app_webview_*` dizinleri). Tek varsayılan yapıya güvenilmez.
- `LegacyWebStorageReadResult` (sealed interface): `SuccessWithData`, `SuccessEmpty`, `ReadFailed`, `Timeout`, `Cancelled` ayrımı.
- `LegacyWebStorageReader.read()`: 10 sn zaman aşımı, coroutine iptalinde temizlik, çift temizleme engeli (AtomicBoolean), JS köprüsü sonucu main thread'e aktarılır, WebView destroy main thread'de. `parseDump` hata/boş ayrımı yapar.
- `LegacyMigrationCoordinator`: durum makinesi `NOT_STARTED/IN_PROGRESS/DONE/SKIPPED_NO_LEGACY_DATA/FAILED_RETRYABLE`; ham döküm atomik yazılır (tmp + flush/sync + taşıma) ve yazı doğrulanmadan import başlamaz; Room import hatasında DONE yazılmaz; native veri varsa dokunulmaz; her zaman MERGE; eski WebView deposu silinmez.
- Testler: `LegacyMigrationCoordinatorTest` 10 test, `LegacyWebStorageSnapshotTest` 9 test (locator senaryoları dahil).

**P0 — TypeScript retryAfter.**
- `src/server/tmdb-proxy.ts`: `inFlightRequests` Promise tipi açık `TmdbProxyFetchResult` arayüzüne taşındı; `retryAfter: string | null` tüm dönüş yolunda. 429 `Retry-After` başlığı korunur.
- `npx tsc --noEmit` ve `npx tsc -p tsconfig.tests.json --noEmit`: 0 hata. `node --test tests/tmdb-proxy-retry-after.test.mjs`: 3/3.

**Yerel doğrulama:** `assembleDebug` yeşil, `lintDebug` yeşil (18 uyarı, 0 hata), **368 test / 0 hata / 8 atlandı** (66 XML). Node unit 1088/0/0, Taste 440/0/0. Gizlilik taraması temiz (909 dosya).

**NOT RUN (değişmedi):** cihazda A1 eski APK → yeni APK yükseltme, gerçek WebView origin okuması, üretim TMDB 500+500 havuz ölçümü, HTTPS proxy yayını.

## Oturum — 2026-12-11 (12. tur: A1 native veri koruması ve WebView yaşam döngüsü)

**P0 — hasNativeData tüm native kullanıcı verisini korur.**
- `LegacyMigrationCoordinator.hasNativeData()`: profillerin kendisi, profil tercihleri (`preferencesJson`), kayıtlı öğeler, tombstone'lar, favori oyuncular, CinemaKunye kayıtları ve yedek kapsamındaki belge üst verisi kontrol edilir. Katalog cache sayılmaz. `CinethosDao.getAllFavoriteActors()` eklendi.
- Native veritabanında herhangi bir kullanıcı verisi varsa otomatik legacy import yapılmaz; mevcut veriler eski WebView yedeğiyle ezilmez.

**P1 — WebView iptal/kurulum yarışı.**
- `LegacyWebStorageReader`: setup başta `finished` kontrolü yapar; WebView oluşturulduktan sonra iptal/timeout güvenli yönetilir; `stopLoading()` ve `destroy()` yalnızca ana iş parçacığında çalışır; temizlik tek seferdir; JS callback, timeout ve iptal continuation'ı ikinci kez tamamlamaz. Oluşturma/yükleme hatası `ReadFailed` döner. WebView oluşturma `webViewFactory` arkasına alındı.

**P1 — Kurtarma dosyası atomik yazma.**
- `LegacyMigrationCoordinator.atomicWrite()`: geçici dosyaya yazar, flush/sync uygular, byte sayısını ve içeriği doğrular, desteklenen ortamda atomik move kullanır, başarısızlıkta eski hedef dosyayı koruyan fallback uygular. Kısmi yazımda import başlamaz.

**Yerel doğrulama:** `assembleDebug` yeşil; `lintDebug` yeşil (18 uyarı, 0 hata); `testDebugUnitTest --rerun` yeşil; `npx tsc --noEmit` 0 hata; `npx tsc -p tsconfig.tests.json --noEmit` 0 hata; `npm run test` 1088/0/0; `npm run test:taste` 440/0/0; `node --test tests/tmdb-proxy-retry-after.test.mjs` 3/3; gizlilik taraması temiz (910 dosya).

**NOT RUN (değişmedi):** cihazda A1 eski APK → yeni APK yükseltme, gerçek WebView origin okuması, üretim TMDB 500+500 havuz ölçümü, HTTPS proxy yayını.

## Oturum — 2026-12-11 (13. tur: A1 göç testleri ve kurtarma dosyası güvenliği)

**P0 — Native veri koruması testleri.**
- `LegacyMigrationCoordinatorTest`: yalnız profil, yalnız profil tercihleri, yalnız favori oyuncu, yalnız CinemaKunye, yalnız yedek kapsamı metadata, yalnız katalog cache, native profil/tercih değişmezliği ve tamamen boş veritabanı senaryoları eklendi. Her testte DAO kayıtları ve içerikleri de doğrulanır.

**P1 — WebView iptal yarışı.**
- `LegacyWebStorageReader`: iptal bayrağı Runnable gönderilmeden önce görünür; setup başta `finished`, `continuation.isActive` ve iptal kontrol edilir; iptalde WebView oluşturulmaz; oluşturma sırasında iptalde güvenli temizlik; `stopLoading()`/`destroy()` yalnızca ana iş parçacığında ve tek sefer; timeout/JS callback yarışı continuation'ı ikinci kez tamamlamaz.
- `LegacyWebStorageReaderTest`: iptal öncesi fabrika çağrısı sıfır; parseDump boş/hata ayrımı.

**P0 — atomicWrite kurtarma zinciri.**
- `.previous` başlangıçta koşulsuz silinmez; geçerli hedef güvenle oluşturulana kadar korunur; kesinti senaryosu ele alınır; desteklenen ortamda atomik move, değilse eski dosyayı koruyan fallback; başarısızlıkta eski kurtarma dosyası kaybolmaz; `.tmp`/`.previous` artıkları `normalizeRecoveryLeftovers()` ile tanımlı biçimde ele alınır; yeni dosya içerik doğrulaması tamamlanmadan başarılı sayılmaz.
- `LegacyMigrationCoordinatorTest`: ilk yazım, güvenli güncelleme, başarısızlıkta eski dosyanın korunması, `.previous` süreç ölümü simülasyonu, geçerli `.previous` silinmemesi, bozuk/geçici dosyada import yapılmaması, başarılı kurtarma+import devamı.

**Yerel doğrulama:** `assembleDebug` yeşil; `lintDebug` yeşil (18 uyarı, 0 hata); `testDebugUnitTest` yeşil; `npx tsc --noEmit` 0 hata; `npx tsc -p tsconfig.tests.json --noEmit` 0 hata; `npm run test` 1088/0/0; `npm run test:taste` 440/0/0; `node --test tests/tmdb-proxy-retry-after.test.mjs` 3/3; gizlilik taraması temiz (910 dosya).

**NOT RUN (değişmedi):** cihazda A1 eski APK → yeni APK yükseltme, gerçek WebView origin okuması, üretim TMDB 500+500 havuz ölçümü, HTTPS proxy yayını.

## Oturum — 2026-12-11 (14. tur: A1 göç güvenliği son düzeltmeleri)

**P0 — atomicWrite kurtarma stratejisi güçlendirildi.**
- `LegacyMigrationCoordinator.atomicWrite()`: süreç geneli dosya yolu kilidi ile eşzamanlı yazma çakışması engellendi.
- Geçerli eski hedef, yeni hedef güvenli biçimde kurulana kadar `.previous` konumunda korunur; geçersiz hedef `.previous` üzerine yazılmaz.
- Mümkün olduğunda `ATOMIC_MOVE` + `REPLACE_EXISTING` kullanılır; desteklenmiyorsa `renameTo` fallback uygulanır.
- `.previous` yalnızca yeni hedef başarıyla kurulup içerik doğrulandıktan sonra temizlenir.
- Geçersiz/eksik `.tmp` geçerli veri kabul edilmez ve silinir.
- `normalizeRecoveryLeftovers()`: hedef yoksa geçerli `.previous` geri yüklenir; hedef geçersizse geçerli `.previous` ile değiştirilir; hedef geçerliyken geçersiz `.previous` temizlenir; geçerli `.previous` korunur.
- Başarısızlıkta eski geçerli veri kaybolmaz; Room import başlamaz.

**P1 — WebView iptal ve yarış durumları.**
- `LegacyWebStorageReader`: iptal öncesi fabrika çağrılmaz; oluşturma sonrası iptalde `stopLoading()` ve `destroy()` çalışır; iptal sırasında gelen JS callback continuation'ı ikinci kez tamamlamaz; timeout ve callback çakışmasında tek sonuç döner; `destroy()` tek sefer ve yalnızca ana iş parçacığında çalışır; oluşturma/yükleme hatasında ve başarılı okumada kaynaklar temizlenir.

**Testler.**
- `LegacyMigrationCoordinatorTest`: Round 14 için 12 atomik kurtarma testi eklendi (ilk yazma, güvenli güncelleme, başarısızlıkta koruma, süreç ölümü simülasyonu, yeniden başlatma, geçerli previous korunması, bozuk tmp, bozuk hedef kurtarma, geçerli hedef seçimi, başarılı temizlik, art arda yazma, eşzamanlı yazma).
- `LegacyWebStorageReaderTest`: iptal öncesi fabrika çağrısı sıfır, oluşturma sonrası iptal temizliği, tek destroy, tek sonuç, ana iş parçacığı destroy, oluşturma hatası, başarılı okuma temizliği ve parseDump testleri eklendi.

**Yerel doğrulama:** `assembleDebug` yeşil; `lintDebug` yeşil (18 uyarı, 0 hata); `testDebugUnitTest` yeşil; `npx tsc --noEmit` 0 hata; `npx tsc -p tsconfig.tests.json --noEmit` 0 hata; `npm run test` 1088/0/0; `npm run test:taste` 440/0/0; `node --test tests/tmdb-proxy-retry-after.test.mjs` 3/3; gizlilik taraması temiz.

**NOT RUN (değişmedi):** cihazda A1 eski APK → yeni APK yükseltme, gerçek WebView origin okuması, üretim TMDB 500+500 havuz ölçümü, HTTPS proxy yayını.
