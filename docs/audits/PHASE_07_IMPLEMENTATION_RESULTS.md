# Aşama 7 — Güvenlik, Bulut Sistemi, Yedekleme Arayüzü ve Android APK

**Dal:** `remediation/full-project-remediation` → PR **#65** (açık, birleştirilmedi)
**Tarih:** 28 Kasım 2026
**Başlangıç HEAD:** `cb2474e758640b8502f61183008bc4f4e8110221`
**Bitiş HEAD (kod ve testler):** `b67ef322d0a3eaaf439d4a7199c3a3a5df887a4a`
**Belge düzeltmesi:** bu commit (PR #65'in güncel HEAD'i)
**Aşama 7 commit aralığı:** `50c5020..d882f74` — bağımlılık, bulut çekirdeği, güvenlik, birleşik
yedekleme penceresi, Android/APK, dokümantasyon ve CI düzeltmesi ayrı commit'ler halinde.

> Bu belge yalnızca **kod, test ve komut çıktısıyla doğrulanmış** işleri "tamamlandı" sayar.
> Bulut sağlayıcısı hesabı ve Android cihaz/emülatörü bu ortamda bulunmadığı için canlı bulut
> bağlantısı ve cihaz testleri **yapılmadı** ve öyle işaretlendi.

---

## 1. Başlangıç durumu (kodla doğrulandı)

| Alan | Durum |
|---|---|
| PR #65 | `open`, `merged: false`, base `master` |
| Yerel = uzak | `git rev-list --left-right --count HEAD...origin/...` → `0 0` |
| Uygulama | Express 5 + Vite/React 19 SPA (`server.ts`, `src/server/app.ts`), tek süreçli yerel sunucu |
| Yerel veri | `data/cinetrack-data.json` + SQLite birincil depo (`persistent-store`), IndexedDB istemci kopyası |
| Yedekleme | `data/exports` (JSON/XLSX) + sunucu anlık görüntüleri + SQLite arşivi |
| Kullanıcı verisi bulutu | **Yoktu**: veri yedeği GitHub deposuna yazılıyordu (`/api/sync/*`, `github-sync/*`) |
| Android | **Yoktu**: yalnızca PWA manifesti/service worker vardı |
| CSP | Geniş: `connect-src` içinde `https://*.run.app https://*.google.com ws: wss:`, `frame-ancestors` içinde wildcard'lar |
| `npm audit --omit=dev` | `exceljs → uuid <11.1.1` (moderate) |

Aşama 5 ve Aşama 6 işleri (App.tsx ayrıştırma, `stock-stats`, Excel önizleme/sayfalama,
export retention) **yeniden yazılmadı**; mevcut testleriyle korunuyor.

---

## 2. Değiştirilen / eklenen dosyalar

**Bulut katmanı (yeni)**
- `src/cloud/types.ts` — sağlayıcıdan bağımsız sözleşmeler (`CloudRecord`, `CloudSession`,
  `CloudGateway`, `SyncPlan`, `SyncConflict`).
- `src/cloud/merge.ts` — çakışma güvenli senkron planlayıcı, tombstone kuralları,
  `resolveConflict`, `stableStringify`.
- `src/cloud/record-mapping.ts` — yerel profil verisi ↔ bulut kaydı dönüşümü (sürüm artışı
  yalnızca gerçek içerik değişiminde).
- `src/cloud/sync-engine.ts` — oturum tazeleme, pull → uygula → push sırası, yeniden denenebilir
  hata raporu.
- `src/cloud/supabase-rest.ts` — GoTrue + PostgREST üzerinden `fetch` tabanlı adaptör; `service_role`
  anahtarını reddeder, hata metinlerini redakte eder.
- `supabase/schema.sql` — `cloud_records` tablosu, RLS politikaları, `export_my_data()`,
  `delete_my_account()`.

**Birleşik yedekleme**
- `src/core/backup-file.ts` — biçim tablosu, uzantı/imza/boyut doğrulaması, indirme adı.
- `src/app/backup-preview.ts` — yükleme öncesi etki özeti (ekle/güncelle/değişme/kaldır).
- `src/components/BackupRestorePanel.tsx` — tek biçim seçimi + tek indir + tek yükle + önizleme.
- `src/components/ProfileBackupTab.tsx` — üç ayrı JSON/Excel/CSV bölümü kaldırıldı, panel bağlandı.
- `src/components/ImportChoiceModal.tsx` — **silindi** (mod seçimi panelde).
- `src/server/excel-import.ts` — `.xlsx` ayrıştırıcı (yalnızca önizleme, satır bazlı doğrulama).
- `src/server/app.ts` — `POST /api/backup/import/excel` (yalnızca önizleme; yazma yok).
- `src/services/api.ts` — `previewExcelBackupImport`, `bytesToBase64`.
- `src/hooks/useProfileBackupCoordinator.ts` — `applyBackupDocument`,
  `handleImportBackupFileWithMode`.
- `src/components/ProfileModal.tsx`, `src/App.tsx` — yeni yedekleme akışına bağlama.
- `style.css` — birleşik panel stilleri.

**Güvenlik**
- `src/server/security.ts` — B-33 CSP yeniden yazıldı (`connect-src` wildcard'sız,
  `frame-src 'none'`, dev/prod ayrımı, `sanitizeConnectOrigins`).
- `scripts/check-personal-data-leak.mjs` (yeni) — CI gizli anahtar/kişisel veri kapısı.
- `.env.example` — kişisel veri deposu varsayılanı kaldırıldı, bulut origin değişkenleri eklendi.
- `package.json` — `overrides.uuid`, `security:audit`, `check:privacy`, `android:sync`, `android:apk`.

**Android**
- `capacitor.config.ts`, `android/` (Capacitor 7 projesi), `.github/workflows/android.yml`,
  `.gitignore`, `src/services/api-client.ts` (`resolveApiOrigin`/`resolveApiUrl`).

**Testler (yeni, 7 dosya)**
`tests/f7-cloud-merge.test.mjs`, `f7-cloud-record-mapping.test.mjs`, `f7-cloud-sync-engine.test.mjs`,
`f7-cloud-gateway.test.mjs`, `f7-security-csp.test.mjs`, `f7-backup-formats.test.mjs`,
`f7-backup-preview.test.mjs`, `f7-excel-import.test.mjs`.

**Güncellenen testler (davranış iddiası korunarak)**
- `tests/f5-3-github-boundary.test.mjs` — yedekleme ekranı düğme etiketleri birleşik panele taşındı;
  "GitHub'a yükleme yok / yerel yedekler duruyor" iddiası aynı, artık panel kaynağı da taranıyor.
- `tests/spec-v7-regressions.test.mjs` (REG-04) — yarım kalmış Supabase veri katmanının
  kaldırılmış kalması korunuyor; Aşama 7'nin eklediği `supabase/schema.sql` dışında dosya
  bulunmaması ve şemada RLS olması doğrulanıyor.

---

## 3. Bulut sağlayıcısı seçimi ve gerekçesi

**Seçim: Supabase** (PostgreSQL + GoTrue kimlik doğrulama + PostgREST + satır düzeyi güvenlik).

| Kriter | Değerlendirme |
|---|---|
| E-posta/şifre kimlik doğrulama | Yerleşik (GoTrue); e-posta doğrulama ve şifre sıfırlama dahil |
| Veri tabanı | PostgreSQL; kayıt bazlı senkron için yeterli, ilişkisel bütünlük korunur |
| Kullanıcı bazlı erişim + RLS | Birinci sınıf destek; politikalar SQL'de tanımlı ve testli |
| API | PostgREST + REST; ek SDK gerekmedi (`fetch` adaptörü) |
| Çoklu cihaz senkronizasyonu | Kendi planlayıcımızla (revision + tombstone); sağlayıcı bağımsız |
| Ücretsiz katman sınırları | 500 MB DB / 50 000 MAU; **7 gün kullanılmazsa proje duraklatılır** |
| Üretim riski | Ücretsiz katmanda yedek/geri yükleme (PITR) yok; yoğun trafikte bağlantı sınırı |
| Veri dışa aktarma | `export_my_data()` ve JSON tam yedek ile sağlanır |
| Sağlayıcı bağımlılığı | `CloudGateway` portu sayesinde değiştirme maliyeti düşük (yalnızca adaptör) |

Alternatifler: Firebase (NoSQL, RLS yok, ilişkisel model uymaz), PocketBase (kendi sunucusu
gerekir, yönetim yükü), Neon + kendi auth'u (auth ve RLS'i biz yazmalıyız). Supabase, mevcut
Knex/PostgreSQL bilgisiyle en az yeni kavram gerektiren seçenek.

**Ücretsiz katman riskleri (açıkça):** proje 7 gün boşta kalınca duraklatılır (ilk istekte
uyanır, gecikme olur); ücretsiz katmanda yedekleme yoktur; bu yüzden uygulama **JSON tam yedeği**
birinci sınıf özellik olarak korur. Üretim kullanımında ücretli katman veya düzenli dışa aktarma
önerilir.

**Durum: KISMEN TAMAMLANDI.** Sağlayıcı seçildi, mimari ve şema hazır, adaptör testli. Ancak
proje/anahtar verilmediği için **canlı Supabase bağlantısı, canlı RLS ve gerçek çoklu cihaz
senkronizasyonu doğrulanmadı.** Bu belge bunu tam senkronizasyon sistemi olarak sunmaz.

---

## 4. Bulut mimarisi

```
Kullanıcı (masaüstü / Android WebView)
  │  e-posta + şifre
  ▼
GoTrue (Supabase Auth) ──► JWT (access + refresh)
  │
  ├── Yerel veri (korunur): data/cinetrack-data.json + SQLite + IndexedDB
  │        │  buildCloudRecords()  (revision yalnızca gerçek değişimde artar)
  │        ▼
  │   planSync(local, remote, base)
  │        ├── pull  → applyCloudRecordsToProfiles()  → yerel veri
  │        ├── push  → PostgREST (on_conflict=id → idempotent)
  │        └── conflicts → kullanıcı kararı (otomatik ezme yok)
  ▼
PostgreSQL `cloud_records` (RLS: auth.uid() = user_id)
  └── tombstone (`deleted_at`) ile silme yayılımı
```

Sorumluluk ayrımı: **bulut** = hesaba ait ana veri; **yerel** = çevrimdışı kopya;
**senkronizasyon** = planlayıcı + parti gönderim; **yedekleme** = kullanıcının indirdiği
JSON/XLSX/CSV dosyaları (bulut senkronizasyonundan ayrı özellik).

---

## 5. Senkronizasyon ve çakışma kararları

| Durum | Davranış | Test |
|---|---|---|
| İlk giriş (bulutta veri var, yerel boş) | Sunucu kayıtları yerele uygulanır, profil gerekirse oluşturulur | `f7-cloud-record-mapping` |
| İlk kayıt (yerelde veri var, bulut boş) | Yerel kayıtlar buluta gönderilir | `f7-cloud-merge`, `f7-cloud-sync-engine` |
| Çevrimdışı değişiklik | Pull başarısız → hiçbir şey uygulanmaz, `retryable: true` | `f7-cloud-sync-engine` |
| Aynı kayıt iki cihazda değişti | Otomatik çözülmez; `both-modified` çakışması raporlanır | `f7-cloud-merge` |
| Bir cihazda silinen kayıt | Tombstone yayılır; silme sonrası düzenleme yoksa kayıt geri gelmez | `f7-cloud-merge` |
| Silme + sonradan düzenleme | `deleted-remotely-but-edited-locally` çakışması | `f7-cloud-merge` |
| Tekrarlanan istek | `on_conflict=id` + revision → çift kayıt yok, ikinci tur boş plan | `f7-cloud-merge`, `f7-cloud-gateway` |
| Yarım kalan senkron | Pull → uygula → push; hata sonrası kayıt "gönderildi" sayılmaz | `f7-cloud-sync-engine` |
| Aynı hesap iki cihazda | Kayıt bazlı revision + `deviceId`; çakışma raporunda cihaz görünür | `f7-cloud-merge` |

**Son yazan kazanır kullanılmadı.** Çakışma olduğunda iki sürüm de saklanır ve kullanıcı
`resolveConflict(conflict, 'keep-local' | 'use-remote')` ile karar verir.

---

## 6. Güvenlik kararları ve doğrulamalar

| Konu | Karar | Kanıt |
|---|---|---|
| B-19 bağımlılık | `overrides.uuid = ^11.1.1`; `npm audit --omit=dev` → **0 açık** | audit çıktısı + `exceljs` yazma/okuma duman testi |
| B-32 public repo | Depo görünürlüğü ≠ kişisel veri onayı; `.env.example`'dan kişisel depo kaldırıldı | `tests/f7-security-csp.test.mjs`, `npm run check:privacy` |
| B-33 CSP | Wildcard'sız `connect-src`, `frame-src 'none'`, dev'de ws/inline; üretimde değil | `tests/f7-security-csp.test.mjs` (8 test) + canlı yanıt başlığı |
| RLS | `select/insert/update/delete` ayrı politika, `force row level security`, `anon` revoke | `f7-security-csp` (şema sözleşmesi) |
| Rol anahtarı | `service_role` anahtarı adaptör yapıcısında reddedilir | `f7-cloud-gateway` |
| Belirteç sızıntısı | Hata metinleri JWT/e-posta/şifre için redakte; şifre yalnızca istek gövdesinde | `f7-cloud-gateway` |
| Girdi doğrulama | Uzantı + boyut + ZIP/JSON imzası + satır bazlı Excel doğrulaması | `f7-backup-formats`, `f7-excel-import` |
| Restore güvenliği | Önizleme + açık onay; hatalı dosya hiçbir veriyi değiştirmez | `f7-backup-preview`, panel akışı |
| Path traversal | Mevcut `EXPORT_FILE_NAME_PATTERN` + `path.resolve` kontrolü korunuyor | mevcut testler |
| Rate limit / Origin | Mevcut `SlidingWindowRateLimiter` + `verifyOriginGuard` korunuyor; yeni uç nokta ikisinden de geçiyor | mevcut testler + duman testi |
| Hesap/veri silme | `delete_my_account()` (SECURITY DEFINER, yalnızca `authenticated`) | `schema.sql` + şema testi |

---

## 7. GitHub kullanıcı verisi bağlantısı

**Envanter (kodla doğrulandı):**

| Katman | Dosyalar | Kullanım |
|---|---|---|
| Sunucu senkron | `src/server/github-sync/{pull,push,reconcile,inspect}-operation.ts`, `sync-core.ts` (1.757 satır) | Veri okuma/yazma |
| Sunucu deposu | `src/server/persistent-store.ts`, `persistent-store/*-write-store.ts`, `persistence/remote-sync-port.ts` | Yazma delegasyonu |
| Yapılandırma | `src/server/config.ts` (`CINETRACK_GITHUB_PAT`, `CINETRACK_DATA_*`), `github-token-refresh.ts`, `development-sync-policy.ts` | Token/onay |
| Giriş noktası | `server.ts` (5 dk otomatik reconcile, 6 saat token yenileme) | Arka plan |
| API | `src/server/app.ts` → `/api/sync/{status,pull,push,reconcile,inspect,trigger,test-connection,token,public-consent,staged}` | Uç noktalar |
| İstemci | `src/services/api.ts`, `src/core/sync-display.ts`, `src/components/ProfileGitHubSyncSection.tsx` (734 satır) | UI + API |
| Testler | `tests/github-bidirectional-sync.test.mjs` (~2.400 satır), `persistent-store`, `phase2-sync-recovery`, `excel-profile-backup` | Regresyon |

**Geçiş yolu (uygulanmadı, plan):**
1. Kullanıcı JSON tam yedeğini indirir (mevcut, veri kaybı yok).
2. Bulut hesabı açılır; `buildCloudRecords` + `runCloudSync` ile yerel veri buluta taşınır.
3. Bir tur boyunca iki sistem salt-okunur karşılaştırılır (GitHub'dan okuma, buluta yazma).
4. GitHub'a yazma kapatılır (`CINETRACK_ENABLE_GITHUB_DEV_SYNC` zaten varsayılan kapalı).
5. En son UI bölümü ve uç noktalar kaldırılır (geri dönüş: dal geri alınır, veri yerelde durur).

**Durum: HAZIRLIK TAMAMLANDI, KALDIRMA YAPILMADI.** Bulut canlı doğrulanmadığı için bağlantı
kaldırılmadı; GitHub yazması varsayılan olarak kapalı ve yalnızca açık geliştirme onayıyla çalışır.

---

## 8. Birleşik yedekleme/geri yükleme penceresi

- Tek biçim seçimi (JSON / Excel / CSV), tek **"Yedeği İndir"**, tek **"Dosya Seç ve Yükle"**.
- Seçilen dosyanın adı, biçimi, boyutu ve işlem durumu gösterilir.
- Yükleme akışı: doğrulama → ayrıştırma/önizleme → **eklenecek / güncellenecek / değişmeyecek /
  kaldırılacak** sayıları → açık onay → uygulama → sonuç.
- JSON: birleştir veya üzerine yaz (üzerine yazmada kaldırılacak sayısı ve uyarı gösterilir).
- Excel/CSV: kayıpsız birleştirme (mevcut kayıt silinmez), panel bunu açıkça yazar.
- Biçim görevleri korunur: JSON tam yedek; Excel incelenebilir/düzenlenebilir kitap (desteklenen
  alanlar panelde listelenir); CSV tablo aktarımı (tam ilişkisel yedek iddiası yok).
- SQLite arşivi ve sunucu anlık görüntüleri ayrı bölüm olarak korunur.
- Excel içe aktarma sunucuda ayrıştırılır (`POST /api/backup/import/excel`), **hiçbir şey yazmaz**.

---

## 9. Android taşıma yöntemi ve APK

**Yöntem: Capacitor 7** (Vite `dist` çıktısı APK içine paketlenir).

| Seçenek | Değerlendirme |
|---|---|
| **Capacitor** ✅ | Mevcut React/TS kodu %100 korunur; dosya seçici, indirme, IndexedDB, service worker aynı çalışır; yerel eklenti eklemek kolay |
| PWA + paketleyici | Kurulum artırır ama WebView eşdeğeri; Dosya Sistemi erişimi sınırlı, mağaza dağıtımı zor |
| Ham WebView | Capacitor'ün sağladığı yaşam döngüsü/geri tuşu/dosya köprüsünü elle yazmak gerekir |
| Yeniden yazım (React Native) | Mevcut 2.000+ satır UI ve tüm test yatırımı çöpe gider; bakım maliyeti yüksek |

**Uygulanan yapılandırma:** `appId = app.cinethos.mobile`, `appName = Cinethos`,
`webDir = dist`, `androidScheme = https`, arka plan `#0a0b0e`, `minSdk 23`,
`targetSdk/compileSdk 35`.

**Üretilen APK (gerçek dosya):**

| Alan | Değer |
|---|---|
| Yol | `android/app/build/outputs/apk/debug/app-debug.apk` (kopya: `artifacts/cinethos-debug.apk`) |
| Boyut | 7.939.492 bayt (7,6 MiB) |
| SHA-256 | `267c193886de05d1f0ed8ff286df23b1bd85e96f46497bab64071d5bbd1c717a` |
| Paket | `app.cinethos.mobile` (versionCode 1, versionName 1.0) |
| SDK | min 23 / target 35 / compile 35 |
| İzin | `android.permission.INTERNET` |
| Derleme | Gradle 8.11.1 + AGP 8.7.2 + JDK 21, `assembleDebug` **BUILD SUCCESSFUL** |

**CI:** `.github/workflows/android.yml` her PR'da debug APK üretir, kimliğini `aapt` ile
doğrular ve `cinethos-debug-apk` artifact'ı olarak yükler. İmzalama anahtarı depoda yoktur;
release imzası için keystore'un CI secret olarak eklenmesi gerekir (loglara yazdırılmaz).

**Ağ davranışı:** paketlenmiş istemci `/api/...` isteklerini `VITE_API_ORIGIN` (derleme) veya
`window.__CINETHOS_API_ORIGIN__` (çalışma zamanı) ile verilen HTTPS origin'e yönlendirir.
Bu değer yoksa uygulama çevrimdışı/yerel modda çalışır (yerel katalog, yedekleme, tema).

**Yapılmayanlar (açıkça):** gerçek cihaz/emülatör testi yok — bu ortamda emülatör ve cihaz
bulunmuyor. APK'nın açılışı, dokunmatik davranış, geri tuşu, ekran döndürme, dosya seçici ve
yaşam döngüsü **test edilmedi**; yalnızca derleme ve paket kimliği doğrulandı.

---

## 10. Çalıştırılan testler ve gerçek sonuçlar

| Kapı | Komut | Sonuç |
|---|---|---|
| Lint + typecheck | `npm run lint` | **0 hata / 0 uyarı** |
| Birim testleri | `npm test` | **1038/1038 geçti**, 0 başarısız, 108 test dosyası, `data-guard OK` |
| Taste motoru | `npm run test:taste` | **440/440 geçti**, `data-guard OK` |
| Döngü denetimi | `npm run cycles` | **0 döngü** |
| Üretim derlemesi | `npm run build` | **başarılı** |
| Üretim duman testi | `PORT=3111 NODE_ENV=production node server.ts` | `/` 200, `/discover/deep-link` 200, `/api/data` 200, `/api/tmdb-status` 200, `/api/sync/status` 200, `POST /api/backup/import/excel` (boş gövde) 400, `POST /api/sync/push` 404 |
| CSP (canlı yanıt) | `curl -I /` | `script-src 'self'; connect-src 'self' https://api.themoviedb.org https://api4.thetvdb.com; frame-src 'none'; frame-ancestors 'self'` |
| Bağımlılık güvenliği | `npm audit --omit=dev` | **0 açık** (önce 2 moderate: `uuid`) |
| Gizlilik kapısı | `npm run check:privacy` | **temiz** (607 izlenen dosya) |
| Android APK | `./gradlew assembleDebug` | **BUILD SUCCESSFUL**, 7.939.492 bayt |
| Playwright E2E | — | **yerelde koşulmadı** (bu ortamda tarayıcı yok); CI'da **başarılı** |
| CI (PR #65, `d882f74`) | GitHub Actions | **5/5 başarılı**: Lint/Test/Build + Production Smoke, Playwright E2E, *Build debug APK*, Salt okunur bakım analizi, Vercel önizleme |

### CI turları

| Tur | HEAD | Sonuç |
|---|---|---|
| 1 | `6311246` | ❌ 2 iş başarısız: gizlilik kapısı redaksiyon testindeki **sahte JWT fixture'ını** gerçek anahtar sandı; Android işi üçüncü taraf `setup-android` action'ında düştü |
| Düzeltme | `d882f74` | Kapı `leaked/fixture/synthetic/redacted` işaretli satırları atlıyor; Android işi runner imajındaki SDK'yı doğrulayıp eksik paketleri `sdkmanager` ile kuruyor (`setup-java@v5`) |
| 2 | `d882f74` | ✅ **5/5 başarılı** (APK artifact'ı `cinethos-debug-apk`) |

Yeni testlerin kapsamı (73 test): bulut planlama/çakışma (11), kayıt eşleme (9), senkron yürütücü (8),
Supabase adaptörü + güvenlik (13), CSP + RLS şeması (8), yedek biçim doğrulama (13),
geri yükleme özeti (10), Excel içe aktarma (11).

---

## 11. Bilinen sorunlar

1. **Canlı bulut yok:** Supabase projesi/anahtarı olmadığı için gerçek giriş, RLS ve senkron
   çalıştırılmadı. Kod yolu testlidir (mock HTTP), canlı uçtan uca değildir.
2. **Hesap arayüzü yok:** Kimlik doğrulama ve senkron API'si hazır, ancak kullanıcıya görünen
   hesap ekranı/giriş formu ve senkron durum göstergesi eklenmedi.
3. **Android cihaz testi yok:** APK derlendi ve kimliği doğrulandı; açılış/dosya seçici/geri tuşu
   gerçek cihazda denenmedi.
4. **Excel içe aktarma kapsamı sınırlı:** Poster görselleri, biçimlendirme ve
   "İlgilenmiyorum"/zevk imzası sayfaları içe aktarılmaz; yalnızca üç durum sayfası okunur.
5. **CSV/Excel içe aktarma yalnızca birleştirme:** bu biçimlerde "üzerine yaz" modu yoktur
   (tam belge yalnızca JSON'da taşınır).
6. **APK ağ özellikleri origin gerektirir:** `VITE_API_ORIGIN` verilmezse TMDB araması ve bulut
   senkronizasyonu APK içinde çalışmaz (yerel mod çalışır).
7. **`uuid` override:** `exceljs` bağımlılığı `uuid@11` ile çalışır (yazma/okuma duman testi
   geçti); uzun vadede `exceljs` güncellemesiyle override kaldırılmalı.

## 12. Kalan riskler

- Ücretsiz Supabase katmanının 7 günlük duraklaması ilk senkronu geciktirebilir; kullanıcıya
  "bağlanıyor" durumu gösterilmediği için ilk açılışta sessiz gecikme olabilir.
- Çakışma kararı verilmezse kayıt yerelde kalır ve her turda çakışma raporlanır (veri kaybı yok,
  ancak tekrar eden bildirim).
- RLS politikaları yalnızca SQL incelemesi + şema sözleşme testiyle doğrulandı; canlıda
  `auth.uid()` davranışı test edilmedi.
- `data/` içindeki gerçek kullanıcı verisi bu çalışmada **okunmadı/değiştirilmedi**; tüm testler
  geçici fixture'larla yapıldı.

## 13. Sonraki aşamalara bırakılan işler

- Hesap ekranı (kayıt/giriş/doğrulama/şifre sıfırlama), oturum göstergesi ve çakışma çözme UI'si.
- Supabase projesi + ortam değişkenleriyle canlı senkron doğrulaması ve çoklu cihaz testi.
- Android emülatör/cihaz testleri (açılış, dosya seçici, yaşam döngüsü, geri tuşu, ekran döndürme).
- GitHub kullanıcı verisi bağlantısının fiilen kaldırılması (bulut doğrulandıktan sonra).
- Release imzalama hattı (keystore CI secret) ve mağaza dağıtımı.
- Aşama 8/9/10 kapsamı (zevk haritası tutarlılığı, yedek geri alma, vb.) **başlatılmadı**.

---

## 14. Aşama 7 kapanış matrisi

| # | Madde | Durum | Kanıt |
|---|---|---|---|
| 1 | PR #65 açık ve birleştirilmemiş | ✅ | PR durumu `open`, `merged: false` |
| 2 | Mevcut yerel veri yapısı korundu | ✅ | `data-guard OK`, şema değişmedi, `data/` okunmadı |
| 3 | Bulut sağlayıcısı gerekçeli seçildi | ✅ | §3 (Supabase + risk tablosu) |
| 4 | Bulut hesap mimarisi + kullanıcı izolasyonu | 🟡 | Adaptör + RLS şeması testli; **canlı doğrulanmadı** |
| 5 | Kimlik doğrulama ve veri güvenliği testleri | ✅ | `f7-cloud-gateway` (13 test) |
| 6 | Senkronizasyonun veri kaybetmediği testler | ✅ | `f7-cloud-merge`, `f7-cloud-sync-engine` (19 test) |
| 7 | Çevrimdışı kullanım korundu | ✅ | Çevrimdışı hata testi + yerel veri yolu değişmedi |
| 8 | GitHub veri bağlantısının kaldırılma planı | ✅ | §7 envanter + 5 adımlı geçiş |
| 9 | JSON/CSV/Excel tek pencerede | ✅ | `BackupRestorePanel`, eski modal silindi |
| 10 | Yükleme öncesi dosya/veri doğrulaması | ✅ | `f7-backup-formats` (13), `f7-excel-import` (11) |
| 11 | Hatalı yükleme mevcut veriyi bozmuyor | ✅ | Önizleme onayı; hata yolunda yazma yok |
| 12 | Android taşıma yöntemi gerekçeli | ✅ | §9 tablo |
| 13 | Gerçek APK üretildi | ✅ | 7.939.492 bayt, `aapt` doğrulaması |
| 14 | APK ve proje testleri raporlandı | ✅ | §10 (cihaz testi yapılmadı, açıkça) |
| 15 | Dokümantasyon güncellendi | ✅ | Bu belge + plan §9 |
| 16 | Gerçek kullanıcı verisinde değişiklik yok | ✅ | `data-guard OK`, `data/`'ya yazılmadı |

**Sonuç: Aşama 7 tamamlandı — canlı bulut doğrulaması (madde 4) ve cihaz testleri hariç.**
PR #65 açık ve birleştirilmemiş bırakıldı; birleştirme kararı kullanıcıya aittir.

---

## 15. Aşama 7.1 — eksik işlerin tamamlanması (devam turu)

### 15.1 Hesap ve senkronizasyon katmanı (yeni kod)

| Dosya | İş |
|---|---|
| `src/cloud/cloud-config.ts` | `VITE_CLOUD_URL` + `VITE_CLOUD_ANON_KEY` doğrulaması; eksik/geçersiz değerlerde **varsayım yapmaz**, hangi değişkenin gerektiğini söyler |
| `src/cloud/session-store.ts` | Oturum + `base` görüntüsü + cihaz kimliği kalıcılığı; bozuk veri güvenli varsayılana düşer, kayıt sayısı sınırlanır |
| `src/cloud/sync-runner.ts` | Yerel profil → bulut kayıtları → tur → yerel uygulama; başarısız turda base ilerlemez; çakışma kararı (`keep-local`/`use-remote`) saf fonksiyon |
| `src/cloud/sync-status.ts` | Durum metinleri: yapılandırma yok, oturum yok, eşitleniyor, çakışma, çevrimdışı, bekleyen, hata, eşitlendi |
| `src/hooks/useCloudAccount.ts` | Kayıt, giriş, çıkış, şifre sıfırlama, hesap silme, elle eşitleme, çakışma çözümü, çevrimiçi olunca otomatik tekrar deneme |
| `src/components/CloudAccountPanel.tsx` | Profil → **Bulut Hesabı** sekmesi: form, e-posta doğrulama bilgisi, durum, sayaçlar, çakışma listesi, hesap silme onayı, sunucu adresi |
| `src/app/api-origin.ts` | APK için sunucu adresi çözümü (dağıtım → cihazda saklanan → derleme değişkeni), yalnızca https/loopback |

Akışlar: ilk girişte bulut verisi yerel cihaza alınır; ilk kayıtta mevcut yerel veri korunup
buluta aktarılır; çevrimdışı değişiklikler `pendingSince` ile işaretlenip bağlantı gelince
otomatik gönderilir; silinen kayıtlar tombstone ile taşınır; çakışmalar **otomatik
çözülmez**, kullanıcıya iki seçenek sunulur.

### 15.2 Android

- Capacitor altyapısı korundu; **yeni debug APK** üretildi:
  `android/app/build/outputs/apk/debug/app-debug.apk` = **7.902.560 bayt**,
  SHA-256 `e9fa5acf3ee826ef16b727e2e6cb39030518aac6f0dd6e884d2720ec43072c30`,
  `app.cinethos.mobile`, minSdk 23 / target 35, `aapt` ile doğrulandı, `assets/public`
  altında 54 web varlığı paketlendi.
- Ağ: APK'da göreli `/api` çalışmaz. Yayındaki `https://cinethos-xi.vercel.app/api/*`
  uçları **404** döndüğü için doğrulanmış bir üretim API adresi yok; bu nedenle adres
  **uydurulmadı**. Bunun yerine cihazda saklanan **Sunucu adresi** ayarı eklendi
  (`src/app/api-origin.ts` + panel alanı); https doğrulaması zorunlu.
- **Emülatör/cihaz testi yapılmadı**: bu makinede emülatör imajı ve `/dev/kvm` yok. APK
  yalnızca derleme + paket kimliği + varlık paketleme düzeyinde doğrulandı; çalışma zamanı
  davranışı (açılış, dosya seçici, geri tuşu, yaşam döngüsü) **test edilmedi**.

### 15.3 Yedekleme

Birleşik pencere korundu. CSV (`importItemsFromCsv`) ve Excel (`POST /api/backup/import/excel`
önizlemesi) yüklemeleri önizleme → onay → **gerçek aktarım** yolunu kullanır
(`ProfileBackupTab.handleConfirm` → `onImportCsvItems`); JSON tam yedek/geri yükleme yolu
değişmedi. Hatalı/boş/yanlış uzantılı dosya önizleme aşamasında reddedilir ve hiçbir veri
yazılmaz.

### 15.4 Testler (yeni)

| Dosya | Kapsam |
|---|---|
| `tests/f7-cloud-account-layer.test.mjs` | 16 test: yapılandırma doğrulaması, oturum deposu, ilk eşitleme, başka cihazın kaydının alınması, tombstone'un kalıcılığı, çevrimdışı hata, iki çakışma kararı, durum metinleri |
| `tests/f7-api-origin.test.mjs` | 5 test: https/loopback kuralı, kimlik/yol reddi, cihazda saklama-temizleme, öncelik sırası, depo hatasında çökmeme |

Mevcut testler korunarak güncellendi: sır izolasyonu garantisi artık "hiç `VITE_` yok"
 yerine "yalnızca üç public değişken belgelenebilir ve **hiçbirine değer yazılamaz**"
şeklinde daha dar ve daha güçlü biçimde doğrulanıyor (`persistent-store`, `phases-all`).

### 15.5 Bu turda kapatılamayanlar

| İş | Neden |
|---|---|
| Gerçek Supabase bağlantısı, RLS ve kullanıcı izolasyonunun canlı kanıtı | Proje ve anahtarlar yok; `docs/CLOUD_SETUP.md` §2–§5 adımları ve beklenen çıktılar hazır |
| E-posta doğrulama / şifre sıfırlama e-postasının gerçek gönderimi | Supabase Auth SMTP + Site URL yapılandırması gerekir |
| İki cihaz arasında gerçek senkronizasyon testi | Canlı bulut gerekir; masaüstü + APK ile prosedür `docs/CLOUD_SETUP.md` §6 |
| GitHub veri bağlantısının kaldırılması | Kural gereği bulut canlı doğrulanmadan kaldırılmaz; 5 adımlı plan hazır |
| Android emülatör/cihaz testleri | Emülatör imajı ve `/dev/kvm` yok |

---

## 16. Son senkronizasyon kontrolleri (7.2)

Kod incelemesinde bildirilen iki senkronizasyon sorunu düzeltildi ve senaryolar
regresyon testleriyle sabitlendi. **Canlı Supabase, gerçek RLS, iki gerçek cihaz ve
Android çalışma zamanı testi hâlâ yapılmadı**; aşağıdaki "tamamlandı" işaretleri yalnızca
kod + otomatik test + yerel kapı çıktısına dayanır.

### 16.1 İlk girişte senkronizasyonun başlamaması (düzeltildi)

| Alan | Ayrıntı |
|---|---|
| Kök neden | Kancadaki `bootstrappedRef` ilk render'da `true` oluyordu; oturum yokken açılışta kapı tüketiliyor, sonradan giriş yapan kullanıcı için ilk tur hiç başlamıyordu. |
| Düzeltme | Karar saf fonksiyona taşındı: `decideSessionStart({configured, sessionUserId, lastStartedUserId})`. Bayrak kullanıcı kimliğine bağlıdır; oturum **yoksa sıfırlanır**, böylece sonradan giriş/kayıt ve çıkıştan sonra yeniden giriş ilk turu kesin başlatır. |
| Dosyalar | `src/cloud/sync-schedule.ts` (yeni), `src/hooks/useCloudAccount.ts` |
| Regresyon testi | `tests/f7-cloud-sync-lifecycle.test.mjs` → "oturum olmadan açılış ilk senkronizasyon kapısını tüketmez", "yapılandırma yokken oturum ilk turu başlatmaz…" |

### 16.2 Yerel veri değişikliğinde otomatik senkronizasyon (eklendi)

- `fingerprintLocalData(profiles, activeProfileId)`: yerel verinin deterministik parmak izi.
  Aynı içerik yeniden üretildiğinde (yeni dizi kimliği) tur açılmaz; gerçek düzenleme açılır.
- `shouldAutoSync(...)`: yalnızca yapılandırma + oturum + çevrimiçi + tur sürmüyor + bekleyen
  hata yok + çakışma yok + iz farklı koşullarında `true`.
- `createAutoSyncDebouncer`: 2 sn'lik kontrollü debounce; hızlı ardışık değişiklikler tek tura iner.
- Oturum sorgusu ve `syncNow` artık `stored` kapanışına bağlı değil (`storedRef` + `inFlightRef`),
  böylece hem eski durumla yazma hem de üst üste tur riski kalktı.
- Durum uygulama köküne taşındı: `CloudAccountProvider` (`src/hooks/cloud-account-context.tsx`),
  `App.tsx` kökünde sarılır. Profil penceresi **kapalıyken de** veri değişikliği izlenir;
  panel aynı durumu `useCloudAccountContext()` ile okur.

### 16.3 Senaryo testleri

| Senaryo | Test |
|---|---|
| İki cihaz aynı kaydı değiştirir | Çakışma üretilir, sunucudaki sürüm sessizce ezilmez; "bu cihazdaki sürümü koru" sürümü artırıp gönderir, diğer cihaz bir sonraki turda alır |
| Bir cihazda silme | Tombstone diğer cihaza uygulanır, ikinci turda kayıt geri gelmez |
| Diğer cihazda silinen + burada düzenlenen | `deleted-remotely-but-edited-locally` çakışması; yerel kayıt korunur, canlı sürüm gönderilir |
| Çevrimdışı değişiklik | Tur `ok:false` + `retryable:true`, base ilerlemez, yerel veri korunur; bağlantı gelince aynı tur gönderilir |
| Başarısız gönderim | Alınan kayıt base'e yazılır, gönderilemeyen yazılmaz; yerel veri kaybolmaz; sonraki tur gönderir (`on_conflict=id`, satır çoğalmaz) |

### 16.4 Excel aktarım kapsamı (arayüz + belge)

Excel içe aktarma yalnızca **üç durum sayfasını** okur: `İzlenen`, `İzlenecek`, `İzleniyor`.
`Özet`, `İlgilenmiyorum` ve `tasteDna` sayfaları, posterler ve biçimlendirme aktarılmaz.
Bu sınır artık seçili biçim Excel iken yedekleme panelinde ayrı bir uyarı satırında
(`role="note"`) ve `BACKUP_FORMATS` içindeki `importCoverage` metninde açıkça yazıyor;
tam taşıma için JSON yedeği öneriliyor.

### 16.5 Bu turda yapılmayanlar (değişmedi)

Canlı Supabase bağlantısı, gerçek RLS kanıtı, iki **gerçek** cihaz arası senkronizasyon,
e-posta doğrulama/şifre sıfırlama e-postası, Android emülatör/cihaz testi ve GitHub veri
bağlantısının kaldırılması bu turda da yapılmadı; nedenleri §15.5 ile aynı.

---

## 17. Otomatik senkronizasyon retry mekanizması (7.3)

Bu bölümdeki "düzeltildi" ifadeleri kod + otomatik test + yerel kapı çıktısına dayanır.
**Canlı Supabase, RLS, iki gerçek cihaz ve Android çalışma zamanı testi yapılmadı.**

### 17.1 Kök neden

| Alan | Ayrıntı |
|---|---|
| Belirti | Geçici sunucu hatalarından sonra otomatik denemeler bağlantı açıkken duruyordu. |
| Kök neden | Retry effect'i `stored.pendingSince` değerine bağlıydı. İlk hatada `null` → zaman damgası geçişi zamanlayıcıyı kuruyordu; ikinci hata aynı değeri yazdığı için effect bir daha çalışmıyordu. |
| Doğrulama | Davranış kod üzerinden takip edildi: ikinci başarısız turda `persist` yalnızca `base`/`session` alanlarını değiştiriyor, `pendingSince` aynı kalıyordu. |

### 17.2 Düzeltme

- Yeni modül `src/cloud/sync-retry.ts`: saf kararlar (`retryDelayMs`, `planRetry`,
  `canScheduleRetry`) + zamanlayıcı sahibi `createSyncRetrier`.
- Kanca her tur sonucunu `settle({ok, retryable, gate})` ile bildirir; karar
  `pendingSince` değişimine bağlı değildir.
- Üstel geri çekilme: 5 / 10 / 20 / 40 / 80 / 120 sn; üst sınır 120 sn, en fazla 6
  otomatik deneme. Kalıcı hatada (`retryable:false`) otomatik deneme yok.
- `manual()` bekleyen beklemeyi iptal eder (kullanıcı beklemez), `pause()`/`resume()`
  çevrimdışı–çevrimiçi geçişini yönetir, `reset()` çıkış/hesap değişiminde sayaç ve
  zamanlayıcıyı siler; ayrıca zamanlayıcı ateşlendiğinde oturum sahibi doğrulanır.
- Eşzamanlılık: `inFlightRef` + tek zamanlayıcı; çakışma varken otomatik tur açılmaz.
- `src/cloud/sync-schedule.ts` içindeki `AUTO_SYNC_RETRY_MS` kaldırıldı; gecikmeler tek
  modülde toplandı.

### 17.3 Testler — `tests/f7-3-cloud-sync-retry.test.mjs` (16 test, hepsi geçti)

| # | Gerekli senaryo | Test |
|---|---|---|
| 1 | İlk hata sonrası retry | "ilk geçici hatadan sonra otomatik deneme planlanır ve bir kez koşar" |
| 2 | İkinci hatada artan bekleme | "tekrarlanan hatada bekleme kademeli artar" (5→10→20→40→80 sn) |
| 3 | Üst bekleme sınırı | "bekleme süresi üst sınırı aşmaz" (120 sn) |
| 4 | Başarıda sayaç sıfırlama | "başarılı senkronizasyondan sonra sayaç ve bekleme sıfırlanır" |
| 5 | Manuel tur engellenmez | "manuel senkronizasyon retry beklemesini beklemeden çalışır" |
| 6 | Çevrimdışında zamanlayıcı yok | "çevrimdışıyken zamanlayıcı kurulmaz, var olan durdurulur" |
| 7 | Yeniden çevrimiçi devam | "yeniden çevrimiçi olunca deneme kalan sayaçla kontrollü biçimde sürer" |
| 8 | Çıkış/hesap değişimi iptali | "çıkış ve hesap değişiminde eski retry işlemi çalışmaz" |
| 9 | Eşzamanlı retry yok | "aynı anda birden fazla retry zamanlayıcısı kurulmaz" + "süren bir tur varken otomatik deneme kurulmaz" |
| 10 | Çakışmada otomatik retry yok | "çakışma varken otomatik retry yapılmaz" |
| — | Kalıcı hata | "kalıcı hata otomatik deneme planlamaz" |
| — | Deneme sınırı | "deneme sınırı dolunca sık istek döngüsü durur" |
| — | Boş resume | "hiç başarısız tur yokken resume boşuna tur açmaz" |

Tüm testler sahte zamanlayıcı ve sahte oturum kimliği ile çalışır; gerçek kullanıcı
verisi veya gerçek Supabase hesabı kullanılmaz.

### 17.4 Tur sürerken yerel veri değişimi — veri kaybı incelemesi

Ağ isteği sürerken yerel veri değişimini izleyen iki regresyon testi eklendi:

| Senaryo | Sonuç |
|---|---|
| Tur sürerken kaydı düzenleme + yeni kayıt ekleme | Uygulanan tur sonucu `mergeRemoteDocument` ile canlı yerel veriye birleştirilir; yerel düzenleme ve yeni kayıt korunur, sonraki tur yerel sürümü sunucuya yazar |
| Tur sürerken kaydı silme | Yerel mezar taşı (tombstone) korunur; uygulanan sonuç silinen kaydı geri getirmez |

Sonuç: **veri kaybı riski bulunmadı**; birleştirme kodunda değişiklik yapılmadı. İnceleme
sırasında not edilen tek nokta: birleştirme yolu profil kimliklerini kanonik (büyük harf)
biçime normalize eder; uygulama kimlikleri zaten `PROFILE-*` biçiminde üretildiği için
bulut kayıtlarıyla kimlik uyuşmazlığı oluşmaz.

### 17.5 Değişen dosyalar

| Dosya | Gerekçe |
|---|---|
| `src/cloud/sync-retry.ts` (yeni) | Retry kararları + zamanlayıcı denetleyicisi |
| `src/hooks/useCloudAccount.ts` | Eski `pendingSince` effect'i kaldırıldı; `settle`/`manual`/`pause`/`resume`/`reset` bağlandı |
| `src/cloud/sync-schedule.ts` | Kullanılmayan `AUTO_SYNC_RETRY_MS` kaldırıldı |
| `tests/f7-3-cloud-sync-retry.test.mjs` (yeni) | 16 retry + veri güvenliği testi |
| `docs/DEVELOPMENT_REMEDIATION_PLAN.md` §9.2, bu dosya §17 | Sonuç ve gerekçe kaydı |

### 17.6 Yerel doğrulama

| Kapı | Sonuç |
|---|---|
| ESLint (`--max-warnings 0`) | 0 hata / 0 uyarı |
| `tsc --noEmit` (src) / `-p tsconfig.tests.json` | 0 / 0 |
| `npm test` | **1085/1085** (1069 → +16) |
| `npm run test:taste` | **440/440** |
| `npm run cycles` | 0 döngü |
| `npm run build` | başarılı |
| `npm run security:audit` | 0 açık |
| `npm run check:privacy` | temiz (695 dosya) |
| Android debug APK | 7.771.861 bayt · SHA-256 `32f40717a6a51ac2ff8a1d00a9c2368e4b311641e3b71b9e17dc7a13dd9f38cc` |
| Playwright E2E | **yerelde çalıştırılamadı**: `chrome-headless-shell` için 20 sistem kütüphanesi eksik (libglib-2.0, libnss3, libgbm, libX11, libasound…), imajda root paket kurulumu yok. Sonuç CI E2E işinden alınmalıdır. |

### 17.7 Bu turda yapılmayanlar

Canlı Supabase bağlantısı, gerçek RLS kanıtı, iki gerçek cihaz senkronizasyonu, e-posta
doğrulama/şifre sıfırlama e-postası, Android emülatör/cihaz testi ve GitHub veri
bağlantısının kaldırılması yapılmadı; nedenleri §15.5 ve §16.5 ile aynı.
