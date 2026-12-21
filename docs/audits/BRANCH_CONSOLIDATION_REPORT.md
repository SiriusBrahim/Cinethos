# Dal Konsolidasyonu ve Faydalı Kod Kurtarma Raporu

- **Tarih:** 29 Kasım 2026
- **Hedef dal:** `remediation/full-project-remediation`
- **İnceleme tabanı (merge-base):** `c58ec49` (`master`)
- **Raporun yazıldığı HEAD:** `fa51e0d` (`docs(android): plan native Kotlin Compose migration`)
- **Kapsam:** 73 dal adı — 38 dal envanteri (§3) + envanter dışında kalan 35 dalın ikinci taraması (§10-F); 1 hedef dal
- **Sonuç:** **Aktarılan kod dosyası: 0.** Hiçbir dal toplu birleştirilmedi, hiçbir dosya eski sürümle değiştirilmedi.

---

## 1. Yönetici özeti

Bu turda amaç, eski dallardaki gerçekten eksik olan faydalı kodu güncel mimariye taşımaktı; kod miktarını artırmak değil. 38 dalın tamamı envanterlendi, öncelikli 10 dalın dosya içerikleri hedef dalla karşılaştırıldı.

Sonuç üç grupta toplanıyor:

1. **İçerik zaten hedefte var** — 11 dalın hedefe göre ileri commit'i yok (`ahead = 0`); diğer birçok dalın kod ve testleri hedefte daha yeni sürümleriyle mevcut.

30 Kasım 2026'daki ikinci tarama, ilk envanterin dışında kalan 35 dalı da aynı dört ölçütle dosya bazında inceledi (§10-F). Hiçbirinde hedef sürümden yeni dosya yoktu; 26 dal doğrudan silinebilir çıktı, 9 dal benzersiz içerik taşıdığı için karara ayrıldı ve kullanıcı onayıyla o 9 dal da silindi (uzak dal 41 → 6).
2. **Eski mimari** — `freebuff/faz0-*`, `feat/app-decomposition-*`, `feat/workspace-ia-*` gibi dallar kaldırılmış `kernel` / `content-intelligence` / modüler kabuk mimarisine dayanıyor; hedefte bunların yerini `src/app/*` olay veriyolu, modül kayıt defteri ve `src/server/content-intelligence-*` almış durumda.
3. **Regresyon riski** — `uiux/premium-cinematic-layout-stage1`, kullanıcı sözleşmelerini (bulut hesabı, yedekleme modu, ilişki haritası erişimi) koruyan hedef kodu kaldırıyor; bu nedenle olduğu gibi veya parça parça alınmadı.

**Kritik durum tespiti:** GitHub üzerinde PR #65, bu çalışma sırasında **merge edilmiş ve kapatılmış** görünüyor (`state=closed`, `merged=true`, `merged_at=2026-11-29T11:30:00Z`, `merge_commit_sha=051a746`). Bu, görev tanımındaki "PR #65 açık ve birleştirilmemiş kalacak" varsayımıyla çelişiyor. PR'a hiçbir müdahale yapılmadı (merge/close/reopen yok), `master`'a commit atılmadı ve yeni PR açılmadı. Ayrıntı ve kanıt §10'da.

---

## 2. Yöntem

- Her dal için `merge-base`, `ahead/behind`, değişen dosya sayısı, son commit tarihi/mesajı çıkarıldı (`/tmp/inv.sh`).
- Öncelikli dallar yerel klonda yoktu; `git fetch origin '<dal>:refs/heads/<dal>'` ile tek tek alındı.
- Karşılaştırma `git diff HEAD <dal> -- <dosya>`, `git show <dal>:<dosya>` ve `git grep` ile yapıldı.
- Bir dosyanın hedefte karşılığı varsa **içerik ve tarih** karşılaştırıldı; eski sürüm yalnızca hedefte daha yeni davranış yoksa aday sayıldı.
- Üçüncü taraf bağımlılık gerektiren modüller için `package.json` ve hedefteki import zinciri kontrol edildi.
- Hiçbir dal `cherry-pick` edilmedi; hiçbir kritik dosya (`App.tsx`, `ProfileModal.tsx`, `server/app.ts`, `persistent-store.ts`, `user-data-merge.ts`) eski sürümle değiştirilmedi.
- `data/`, profil dosyaları ve yedekler okunmadı/değiştirilmedi.

### Sınıflandırma

| Kod | Anlam |
|---|---|
| 1 | Tamamen eski / gereksiz (kaldırılmış mimari veya ilk iskelet) |
| 2 | İçeriği hedefte zaten var veya hedefteki sürüm daha yeni |
| 3 | Yalnızca tarihsel dokümantasyon |
| 4 | Test/CI katkısı (testler hedefte mevcut) |
| 5 | Güncel ve aktarılmaya değer kod (bu turda **bulunmadı**) |
| 6 | İncelenmesi gereken belirsiz içerik (tasarım kararı bekliyor) |

---

## 3. Dal envanteri

`ahead/behind` değerleri hedef dalın rapor anındaki HEAD'ine (`fa51e0d`) göredir. "Dosya" sayısı merge-base'ten bu yana değişen dosya sayısıdır.

**Durum sütunu 30 Kasım 2026 sonundaki gerçek uzak hâli yansıtır.** Envanter dışında kalan
35 dal §10-F'de listelenmiştir. 73 dal adından bugün yalnızca `uiux/premium-cinematic-layout-stage1`
uzakta duruyor; kalan 72 ad uzakta bulunmuyor (A/B/C/D/F silmeleri veya hiç gönderilmemiş).
Uzakta toplam 6 dal var: `master`, hedef dal, E grubu ve üç açık PR head'i.

| Dal | HEAD | Son commit | İleri / Geri | Dosya | Sınıf | Durum |
|---|---|---|---|---|---|---|
| `agent-1/phase5-phase6-verification` | `1271759` | 2026-11-19 | 11 / 230 | 5 | 2 | Silindi (C) |
| `agent-2/phase-5-r1-eventbus-boundaries` | `3f256a7` | 2026-11-17 | 1 / 240 | 1 | 3 | Silindi (B) |
| `agent-2/phase-5-r2-a1-codlama` | `7b1bb86` | 2026-11-17 | 2 / 240 | 6 | 2 | Silindi (C) |
| `agent-2/phase-5-r2-a1-inventory-report` | `e68999d` | 2026-11-17 | 1 / 240 | 1 | 3 | Silindi (B) |
| `agent-2/phase-5-r2-a1-tasarim` | `3cfc009` | 2026-11-17 | 1 / 240 | 1 | 3 | Silindi (B) |
| `agent-2/phase-5-r2-a1-uygulama-kosullari` | `a0959e5` | 2026-11-17 | 2 / 240 | 1 | 3 | Silindi (B) |
| `agent-2/phase-5-r2-a2-codlama` | `49142ca` | 2026-11-17 | 0 / 238 | 0 | 2 | Uzakta yok (A) |
| `agent-2/phase-5-r2-a3-codlama` | `12f3970` | 2026-11-17 | 11 / 238 | 9 | 2 | Silindi (C) |
| `agent-2/phase-5-r2-a3-codlama-master` | `5f87a42` | 2026-11-18 | 0 / 229 | 0 | 2 | Silindi (A) |
| `agent/identity-panels-runtime-master-v2` | `2fe2e33` | 2026-11-19 | 7 / 205 | 5 | 2 | Silindi (C) |
| `agent/phase5-6-regression-tests-master` | `be4126c` | 2026-11-19 | 12 / 206 | 9 | 4 | Silindi (C) |
| `faz-8-cleanup-verification` | `6f52cdc` | 2026-11-19 | 1 / 203 | 2 | 2 | Silindi (C) |
| `faz-8-verification` | `5f87a42` | 2026-11-18 | 0 / 229 | 0 | 2 | Silindi (A) |
| `feat/app-decomposition-unified-intelligence` | `8b30a97` | 2026-11-20 | 4 / 201 | 22 | 1 | Silindi (D) |
| `feat/phase2-integration-completion` | `2029801` | 2026-11-20 | 0 / 188 | 0 | 2 | Silindi (A) |
| `feat/phase3-data-integrity` | `347fd33` | 2026-11-20 | 0 / 187 | 0 | 2 | Silindi (A) |
| `feat/profile-id-p2-hex-migration` | `61e69e4` | 2026-11-19 | 66 / 203 | 53 | 2 | Silindi (C) |
| `feat/workspace-ia-operations-center` | `76bfdaa` | 2026-11-19 | 3 / 202 | 41 | 1 | Silindi (D) |
| `freebuff-base` | `9ee5b81` | 2026-11-13 | 1 / 0 | 697 | 1 | Uzakta yok (hiç gönderilmemiş) |
| `freebuff/160814ffaf83feebb8b48c0d` | `f87bd9d` | 2026-11-21 | 0 / 129 | 0 | 2 | Uzakta yok (A) |
| `freebuff/c79c3326b29b16aba0eeab76` | `11824de` | 2026-11-20 | 0 / 132 | 0 | 2 | Uzakta yok (A) |
| `freebuff/f1f9d5d59a6879c86bdf0f76` | `2c38f8e` | 2026-11-19 | 0 / 202 | 0 | 2 | Uzakta yok (A) |
| `freebuff/f47140c875feaef990568862` | `ef031af` | 2026-11-15 | 0 / 300 | 0 | 2 | Uzakta yok (A) |
| `freebuff/faz0-f47140` | `1f42947` | 2026-11-16 | 7 / 292 | 177 | 1 | Silindi (D) |
| `pr-37-head` | `6dd512e` | 2026-11-17 | 1 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr-38-head` | `3806855` | 2026-11-17 | 8 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr-39-head` | `d8ed1af` | 2026-11-17 | 2 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr38-head` | `b988595` | 2026-11-17 | 9 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr38-new` | `b988595` | 2026-11-17 | 9 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr38-v24` | `711aff5` | 2026-11-17 | 10 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr39-head` | `d8ed1af` | 2026-11-17 | 2 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr39-new` | `d8ed1af` | 2026-11-17 | 2 / 238 | 1 | 3 | Uzakta yok (B) |
| `pr39-v12` | `46bc5d8` | 2026-11-17 | 3 / 238 | 1 | 3 | Uzakta yok (B) |
| `uiux/premium-cinematic-layout` | `9be5011` | 2026-11-21 | 0 / 126 | 0 | 2 | Silindi (A) |
| `uiux/premium-cinematic-layout-stage1` | `f2b47de` | 2026-11-21 | 15 / 111 | 6 | 6 | **Saklandı (E)** — PR #68 head'i |
| `vibe/audit-plan-round4-b66b9a` | `82561fa` | 2026-11-15 | 2 / 301 | 1 | 3 | Silindi (B) |
| `vibe/expert-review-report-b66b9a` | `13d9341` | 2026-11-13 | 2 / 308 | 2 | 3 | Silindi (B) |
| `vibe/modular-shell-m1-b66b9a` | `09a5307` | 2026-11-16 | 0 / 283 | 0 | 2 | Silindi (A) |

---

## 4. Öncelikli dal analizleri

### 4.1 `uiux/premium-cinematic-layout-stage1` — aktarılmadı (sınıf 6)

15 commit ileri, 6 dosya değişiyor: `src/App.tsx`, `src/components/ProfileModal.tsx`, yeni `AppSidebar.tsx`, `MobileDock.tsx`, `MobileTopBar.tsx`, `design-system.css`.

Dalın hedefe göre **kaldırdığı** davranışlar:

- `ProfileModal.tsx` içinden `CloudAccountPanel` importu ve "Bulut" sekmesi tamamen çıkarılmış. Dalda `git grep CloudAccount` **hiç sonuç vermiyor**; hedefte ise bulut hesabı paneli ve `useCloudAccount` akışı var.
- Yedekleme içe aktarma imzası `onImportBackupFileWithMode` → `onImportBackupFile` olarak sadeleştirilmiş; **birleştirme/üzerine yazma modu** ve `DerivedCacheResetControl` kaldırılmış.
- `App.tsx` 883 satır değişiyor; dal farklı bir kabuk/menü düzenine dayanıyor. Hedefteki `MobileBottomNav`, `MobileTopBar`, modül kayıt defteri ve işlem merkezi akışıyla bire bir uyuşmuyor.
- Yeni "İçerik İsteği" formu eklenmiş, ancak gönderim/bağlantı işlevi yok; kullanıcının "işlevsiz görsel kontroller eklenmemeli" kuralına aykırı.

Bu nedenle dal olduğu gibi birleştirilmedi. Tasarım dili (sinematik başlık, kart yoğunluğu, renk paleti) ileride ayrı bir UI çalışmasında, bulut/yedekleme sözleşmeleri korunarak değerlendirilebilir; bu turda kod alınmadı.

### 4.2 `feat/workspace-ia-operations-center` — aktarılmadı (sınıf 1)

3 commit ileri, 41 dosya. Eski modüler kabuk mimarisine (`AppSidebar`, `MobileTabBar`, `MobileDashboard`, ayrı çalışma alanı yönlendirmesi) dayanıyor. Hedefte aynı işlevler `src/app/module-registry.ts`, `src/app/navigation.ts`, `src/components/MobileBottomNav.tsx`, `src/modules/home/*` ve `src/modules/operations/*` ile karşılanıyor. Dalda hedefte eksik olan bağımsız bir özellik bulunmadı; 202 commit geride olduğu için birleştirme büyük çakışma ve regresyon üretirdi.

### 4.3 `feat/profile-id-p2-hex-migration` — aktarılmadı (sınıf 2)

66 commit ileri görünse de kritik dosyalar hedefte daha yeni:

- `src/core/profile-id.ts`: dal ile hedef **birebir aynı** (p2-hex kanonik biçim).
- `src/core/user-data-merge.ts`: hedef sürüm dalınkinden daha büyük ve yeni; alan bazlı zaman damgası, mezar taşı ve kayıpsız birleştirme davranışı hedefte korunuyor.
- `tests/profile-id-normalization.test.mjs`: hedefte mevcut.
- Dalın `p1-b64url` küçük harf yaması hedefteki `p2-hex-<hex>` kodlamasıyla zaten karşılanıyor; `src/server/taste-profile-scope.ts` hedefte p2-hex kullanıyor.

### 4.4 Test/regresyon dalları — aktarılmadı (sınıf 2/4)

`agent/phase5-6-regression-tests-master`, `agent-1/phase5-phase6-verification`, `agent/identity-panels-runtime-master-v2`, `agent-2/phase-5-r2-a1-codlama`, `agent-2/phase-5-r2-a3-codlama` incelendi.

- Hedefteki test envanteri bu dallardaki zorunlu senaryoları kapsıyor: `tests/taste/*` (440 test), `tests/f7-cloud-*`, `tests/f7-3-cloud-sync-retry.test.mjs`, `tests/data-integrity-e2e.test.mjs`, `tests/backup-*`, `tests/profile-id-normalization.test.mjs`, `tests/taste-lock.test.mjs`.
- Dallarda hedefte olmayan yalnızca iki test dosyası var:
  - `tests/respan-telemetry.test.mjs` → `src/server/respan-telemetry.ts` için; `@respan/respan` bağımlılığı hedefte **yok** ve modül hiçbir yerden import edilmiyor.
  - `tests/taste/recommendation-adapter.test.mjs` → `src/core/taste/recommendation-adapter.ts` için; hedefte bu modül yok, yerine `src/modules/recommendations/*` ve `src/core/taste/*` kullanılıyor.
- Bu iki testi almak, ölü kodu ve kullanılmayan üçüncü taraf bağımlılığı geri getirirdi. Alınmadı.

### 4.5 Eski mimari dalları — aktarılmadı (sınıf 1)

- `freebuff/faz0-f47140`: 7 ileri / 292 geri, 177 dosya. `src/core/kernel/*`, `content-intelligence/*`, eski `store-*.ts` ve `poster-hydration-service.ts` gibi kaldırılmış modülleri içeriyor. Hedefte olay veriyolu `src/app/app-event-bus.ts`, modül kaydı `src/app/module-registry.ts` ve sunucu tarafı `src/server/content-intelligence-*` ile değiştirilmiş.
- `feat/app-decomposition-unified-intelligence`: 4 ileri / 201 geri, 22 dosya; aynı eski ayrıştırma hattı.
- `freebuff-base`: ilk iskelet (697 dosya); özellik dalı değil ve uzakta bulunmuyor (bkz. §10-D).

### 4.6 İçeriği birebir hedefte olan dallar — aktarılmadı (sınıf 2)

`ahead = 0` olan 11 dal: `agent-2/phase-5-r2-a2-codlama`, `agent-2/phase-5-r2-a3-codlama-master`, `faz-8-verification`, `feat/phase2-integration-completion`, `feat/phase3-data-integrity`, `freebuff/160814ffaf83feebb8b48c0d`, `freebuff/c79c3326b29b16aba0eeab76`, `freebuff/f1f9d5d59a6879c86bdf0f76`, `freebuff/f47140c875feaef990568862`, `uiux/premium-cinematic-layout`, `vibe/modular-shell-m1-b66b9a`.

Bu dalların commit'leri hedefin atası; aktarılacak yeni içerik yok.

---

## 5. Aktarılan dosyalar

**Bu turda aktarılan kod dosyası yoktur.** Aşağıdaki tablo, karar verilen başlıca dosyaları ve gerekçelerini gösterir.

| Kaynak dal | Dosya | Karar | Gerekçe |
|---|---|---|---|
| `uiux/...-stage1` | `src/components/ProfileModal.tsx` | Alınmadı | Bulut sekmesi, `CloudAccountPanel`, yedekleme modu ve `DerivedCacheResetControl` kaldırılıyor |
| `uiux/...-stage1` | `src/App.tsx` | Alınmadı | 883 satır fark; hedef kabuk ve modül akışıyla uyuşmuyor |
| `uiux/...-stage1` | `AppSidebar.tsx`, `MobileDock.tsx`, `MobileTopBar.tsx` | Alınmadı | Hedefte `MobileBottomNav`/`MobileTopBar` ve modül kayıt defteri var; yineleme |
| `uiux/...-stage1` | `design-system.css` | Alınmadı | Yeni kabuğa bağlı token'lar; tek başına alınamaz |
| `feat/profile-id-p2-hex-migration` | `src/core/profile-id.ts` | Alınmadı | Hedefle birebir aynı |
| `feat/profile-id-p2-hex-migration` | `src/core/user-data-merge.ts` | Alınmadı | Hedef sürüm daha yeni ve kapsamlı |
| `faz-8-cleanup-verification` | `src/server/taste-profile-scope.ts` | Alınmadı | Eski p1-b64url lowercase yaması; hedef p2-hex kullanıyor |
| `agent-2/phase-5-r2-a3-codlama` | `src/server/taste-service-adapter.ts` + test | Alınmadı | Hedefte daha yeni karşılığı ve testleri var |
| `agent-2/phase-5-r2-a1-codlama` | `tests/taste-lock.test.mjs` | Alınmadı | Hedefte mevcut |
| `agent/identity-panels-...` | `src/server/respan-telemetry.ts` + test | Alınmadı | `@respan/respan` bağımlılığı yok, modül kullanılmıyor |
| `agent/phase5-6-...` | `src/core/taste/recommendation-adapter.ts` + test | Alınmadı | Hedef öneri hattı farklı; ölü kod olur |
| `freebuff/faz0-f47140` | `poster-hydration-service.ts` | Alınmadı | `73f08bd` ile kullanılmayan/yinelenen modül olarak kaldırılmış |
| `freebuff/faz0-f47140` | `store-*.ts`, `kernel/*`, `content-intelligence/*` | Alınmadı | Yerini `src/app/*` ve `src/server/content-intelligence-*` aldı |
| `feat/workspace-ia-...` | `AppSidebar`/`MobileTabBar`/`MobileDashboard` | Alınmadı | Hedef kabuk tarafından karşılanıyor |
| Tüm `pr-*` / `vibe/*` | `CODE_REVIEW_REPORT.md`, `DEEP_DIVE_REVIEW.md`, plan dokümanları | Alınmadı | Tarihsel; hedefteki birleşik denetim ve plan dokümanlarıyla yinelenir |

### Kaldırma kararı korunan modül

`stock-poster-hydration-service.ts` bu turda da geri getirilmedi. Modül daha önce `115e854` ile "import edilmeyen ölü kod" olarak kaldırılmıştı; kullanıcı kararı ve hedef mimari ile tutarlı.

---

## 6. Hedefte zaten korunan ve doğrulanan yetenekler

| Alan | Hedefteki durum | Kanıt |
|---|---|---|
| Bulut hesabı | `CloudAccountPanel` + `useCloudAccount`; profil penceresinde "Bulut" sekmesi | `src/components/ProfileModal.tsx`, `src/hooks/useCloudAccount.ts` |
| Senkronizasyon | İlk giriş/kayıt turu, tombstone, çakışmada kullanıcı kararı, çevrimdışı kuyruk, otomatik retry | `src/cloud/sync-runner.ts`, `sync-retry.ts`, `session-store.ts`; 16 retry testi |
| Yedekleme/geri yükleme | JSON v4 (tüm profiller + tombstone), CSV/Excel önizleme, birleştir/üzerine yaz | `BackupRestorePanel.tsx`, `ProfileBackupTab.tsx` |
| Profil yönetimi | Çoklu profil, izolasyon, kanonik p2-hex kimlik | `src/core/profile-id.ts`, `tests/profile-id-normalization.test.mjs` |
| İlişki Haritası | `RelationshipExplorer` + "ANALİZ" menüsünde `relationships` + `App.tsx` sekmesi | `src/components/RelationshipExplorer.tsx`, `src/app/navigation.ts`, `src/App.tsx` |
| İşlem Merkezi / Ana Sayfa | Modül kayıt defteri, görev kuyruğu, kişisel pano | `src/modules/operations/*`, `src/modules/home/*` |
| Öneri motoru | `src/modules/recommendations/*` + `src/core/taste/*` | 440 taste testi |

### İlişki Haritası özel notu

- `src/app/navigation.ts`: `{ id: 'analysis', label: 'ANALİZ', modules: ['taste-map', 'relationships'] }`.
- `src/App.tsx`: `tab === 'relationships'` dalı `RelationshipExplorer`'ı `mode="relationships"` ile render ediyor.
- `src/components/DetailModal.tsx`: benzer ilişki keşfi ve seri/evren bağlantıları korunuyor.
- `uiux/...-stage1` dalı da ilişki sekmesini koruyor; ancak bulut/yedekleme regresyonu nedeniyle dal bütün olarak alınmadı. İlişki Haritası erişimi hedefte değişmedi.

---

## 7. Veri güvenliği

- `data/` dizini okunmadı, değiştirilmedi; `npm test` ve `npm run test:taste` sonunda `data-guard OK: data/ değişmedi` doğrulaması geçti.
- Profil dosyaları, yedekler ve gerçek kullanıcı verileri kopyalanmadı.
- Testler yalnızca geçici dizinlerde çalıştı; test silme/skip/gevşetme yapılmadı.
- Supabase/RLS veya canlı bulut verisine dokunulmadı (proje ve anahtarlar bu ortamda yok).

---

## 8. Doğrulama sonuçları

Rapor HEAD'i `fa51e0d` üzerinde çalıştırıldı. `fa51e0d`, `3df13be`'nin üzerine yalnızca bir doküman commit'i (`docs/ANDROID_NATIVE_MIGRATION_PLAN.md`) ekliyor; kod değişikliği yok.

| Kapı | Komut | Sonuç |
|---|---|---|
| ESLint + TypeScript | `npm run lint` | ✅ 0 hata / 0 uyarı |
| Birim/entegrasyon testleri | `npm test` | ✅ **1085/1085**, 70 suite, 0 fail, 0 skip |
| Taste testleri | `npm run test:taste` | ✅ **440/440**, 134 suite |
| Bağımlılık döngüsü | `npm run cycles` | ✅ 0 döngü |
| Production build | `npm run build` | ✅ 8,17 sn; PWA 37 girdi |
| Gizlilik taraması | `npm run check:privacy` | ✅ 697 izlenen dosya temiz |
| Bağımlılık denetimi | `npm audit --omit=dev` | ✅ 0 açık |
| Veri koruması | test/taste sırasında `data-guard` | ✅ `data/` değişmedi |
| Android debug APK | `npm run android:apk` | ✅ 7.771.861 bayt; SHA-256 `32f40717a6a51ac2ff8a1d00a9c2368e4b311641e3b71b9e17dc7a13dd9f38cc` |
| Playwright E2E | `npm run test:e2e` | ⚠️ **çalıştırılamadı** (exit 1): `chrome-headless-shell: error while loading shared libraries: libglib-2.0.so.0`; imajda root paket kurulumu yok. CI'da çalışıyor. |
| Android cihaz/emülatör | — | ⚠️ Yapılmadı: emülatör imajı ve `/dev/kvm` yok |
| Canlı Supabase/RLS/iki cihaz | — | ⚠️ Yapılmadı: proje/anahtarlar yok |

E2E'nin yerelde çalışmaması kod hatası değil, çalışma ortamındaki sistem kütüphanesi eksikliğidir; bu nedenle "geçti" olarak sayılmadı.

---

## 9. PR #65 ve GitHub durumu

API sorgusu (`GITHUB_GET_A_PULL_REQUEST`, 29 Kasım 2026):

| Alan | Değer |
|---|---|
| `state` | `closed` |
| `merged` | `true` |
| `merged_at` | `2026-11-29T11:30:00Z` |
| `merge_commit_sha` | `051a746068169f27ffad69e705b6c6e2ab81c59e` |
| PR head | `fa51e0dc0ee2fa980ea43bea2aaa2b2ffee88f51` |
| Head dal | `remediation/full-project-remediation` |
| Değişen dosya / commit | 362 / 127 |
| Ekleme / silme | +49.618 / −15.820 |

Görev tanımı PR'ın açık ve birleştirilmemiş kalmasını istiyordu; GitHub gerçeği bunun tersini gösteriyor. Bu turda:

- PR **kapatılmadı/açılmadı**, merge edilmedi, yorum eklenmedi.
- `master`'a commit atılmadı (`master` = `051a746`).
- Yeni dal veya yeni PR oluşturulmadı.
- Hedef dal, GitHub'daki head'in bir doküman commit'i gerisinde olduğu için yalnızca **fast-forward** ile hizalandı (`3df13be` → `fa51e0d`); geçmiş yeniden yazılmadı.

PR'ın yeniden açılması veya yeni bir PR açılması gerekiyorsa bu, kullanıcı onayına bağlı ayrı bir işlemdir; bu raporda yapılmadı.

---

## 10. Dal silme durumu

A, B, C, D ve F grupları kullanıcı onayıyla silindi; E grubu korunuyor. Kullanıcı onayı olmadan hiçbir dal silinmedi ve silme öncesi her dalın uç SHA'sı bu rapora işlendi.

### A. Silindi (2026-11-30) — içeriği tamamen hedefte (ahead = 0)

Aday 11 dal: `agent-2/phase-5-r2-a2-codlama`, `agent-2/phase-5-r2-a3-codlama-master`, `faz-8-verification`, `feat/phase2-integration-completion`, `feat/phase3-data-integrity`, `freebuff/160814ffaf83feebb8b48c0d`, `freebuff/c79c3326b29b16aba0eeab76`, `freebuff/f1f9d5d59a6879c86bdf0f76`, `freebuff/f47140c875feaef990568862`, `uiux/premium-cinematic-layout`, `vibe/modular-shell-m1-b66b9a`.

- Silme öncesi uzak doğrulamada 5 dal (`agent-2/phase-5-r2-a2-codlama` ve dört `freebuff/*` dalı) zaten mevcut değildi.
- Kalan 6 dal GitHub ref API'siyle silindi: `agent-2/phase-5-r2-a3-codlama-master`, `faz-8-verification`, `feat/phase2-integration-completion`, `feat/phase3-data-integrity`, `uiux/premium-cinematic-layout`, `vibe/modular-shell-m1-b66b9a`.
- Her biri silinmeden önce `origin/remediation/full-project-remediation..origin/<dal>` sayısı 0 olarak doğrulandı; hiçbir açık PR bu dalları head olarak kullanmıyordu.
- Uzak dal sayısı 63 → 57; yerel takip referansları ve yerel dallar da temizlendi.
- `git ls-remote` sonrası altısı için de `refs/heads/...` kaydı yok.

### B. Silindi (2026-11-30) — yalnızca doküman içeren dallar

Aday 15 daldan 9'u (`pr-37-head`, `pr-38-head`, `pr-39-head`, `pr38-head`, `pr38-new`, `pr38-v24`, `pr39-head`, `pr39-new`, `pr39-v12`) uzakta zaten yoktu. Kalan altı dal silindi; silme öncesi uç SHA'ları:

| Dal | Uç SHA |
| --- | --- |
| `agent-2/phase-5-r1-eventbus-boundaries` | `3f256a7f77c6e7e6d27ff4a11dfa225445ba3a67` |
| `agent-2/phase-5-r2-a1-inventory-report` | `1588472418f42c90c118b9e1e0889c42d22bec3e` |
| `agent-2/phase-5-r2-a1-tasarim` | `3cfc009e837b4f3e1e26b7bf4aebf58b6d530e0d` |
| `agent-2/phase-5-r2-a1-uygulama-kosullari` | `a0959e592281e6072fb8b1c9aa7394e48a70d1d6` |
| `vibe/audit-plan-round4-b66b9a` | `82561fa31bbdf798fc986e9c0a871777739f8649` |
| `vibe/expert-review-report-b66b9a` | `13d9341bde53f5e88ceaa57e5f46abb11768c2f6` |

Silme ölçütleri (A grubunun "ahead = 0" ölçütü burada işlemez, çünkü her dal 1–2 commit ileridedir):

1. merge-base'ten beri değişen dosyaların tamamı `.md` olmalı (altı dalda da öyle; kod dosyası yok).
2. İçerik hedefte karşılanmış olmalı: ya aynı dosya hedefte daha yeni, ya da dosya hedefte yoksa konusu hedef belge/uygulama/testte kapsanmış.
3. Hiçbir açık PR dalı head olarak kullanmamalı (kontrol edildi: açık PR'lar 67, 68, 70, 71).
4. Silmeden önce uç SHA'ları rapora yazılmalı (yukarıdaki tablo).

Dal bazında sonuç:

| Dal | Bulgu |
| --- | --- |
| `agent-2/phase-5-r1-eventbus-boundaries` | `docs/mia/faz5-r1-eventbus-sinirlari.md` hedefte var ve 3 satır daha yeni (canlı kilit notu). |
| `agent-2/phase-5-r2-a1-tasarim` | Aynı dosya hedefte 122 satır daha uzun: §3.2 uygulanan kilit mekaniği, §6 uygulama kaydı, §7 kabul kriteri→test eşlemesi. |
| `vibe/audit-plan-round4-b66b9a` | `AUDIT_PLAN.md` hedefte "6. Tur"; dal "5. Tur" ve hedefe göre geride. |
| `agent-2/phase-5-r2-a1-inventory-report` | `master@2ffe4bf` anındaki taste-store dosya-durum envanteri; hedefin `PHASE_05_ARCHITECTURE_INVENTORY.md` ve `faz5-r2-a1-tasarim.md` §6'sı konuyu güncel hâliyle kapsıyor. |
| `agent-2/phase-5-r2-a1-uygulama-kosullari` | Kodlama öncesi koşullar/checklist; iş yapılmış: hedefte `src/server/sync-file-lease.ts`, `tests/taste/taste-lock.test.mjs`, tasarim §6.5 ve §7. |
| `vibe/expert-review-report-b66b9a` | Bulgular kapanmış: zod GHSA → hedefte `zod ^4.6.6` ve `npm audit` 0; `.env.example` düzeltilmiş; LAN modu kimlik doğrulaması `src/server/security.ts` + `AuthTokenModal`; TMDB proxy görsel önbelleği 300 girişle sınırlı; `SlidingWindowRateLimiter` `MAX_TRACKED_CLIENTS=2000` LRU; lint 0 uyarı. |

Sonuç: uzak dal sayısı 57 → 51; kod ve davranış kaybı yok.

### C. Silindi (2026-11-30) — hedefte daha yeni ya da konusu ortadan kalkmış dallar

Yedi dalın tamamı hedefle dosya bazında karşılaştırıldı. Nesnel ölçüt: hedefle ortak 449–507 dosyanın **hiçbirinde** dal sürümü hedef sürümden daha yeni değil (`dal-daha-yeni = 0`); ayrıca ortak kritik dosyaların bazıları birebir aynı.

| Dal | Durum | Kanıt |
| --- | --- | --- |
| `feat/profile-id-p2-hex-migration` | İçerik hedefte | `src/core/profile-id.ts` birebir aynı (`63c090b`); 449 ortak dosyada dal daha yeni = 0; dalda olup hedefte olmayanlar hedefte bilinçli kaldırılmış eski modüller (`AppSidebar`, `MobileDock`, `poster-hydration-service`, `respan-telemetry`, `sync-manifest` vb.). |
| `agent-2/phase-5-r2-a1-codlama` | Hedef daha yeni | `tests/taste/taste-lock.test.mjs` birebir aynı; `taste-profile-scope.ts` hedefte 1347 / dalda 1213 satır, `taste-store.ts` 661 / 413; hedef dosyaları 19–21 Kasım, dal 17 Kasım. |
| `agent-2/phase-5-r2-a3-codlama` | Hedef daha yeni | `taste-a3-rebuild-hydration.test.mjs` birebir aynı; `faz5-r2-a3-bagimsiz-denetim.md` ve `faz5-r2-a4-a5-uygulama.md` yalnızca hedefte; `app.ts` hedefte belirgin biçimde yeni; 506 ortak dosyada dal daha yeni = 0. |
| `agent/identity-panels-runtime-master-v2` | Hedef daha yeni | Boş overview koruması (`snapshots = []`, `drifts = []`) hedefte birebir var; `TasteComparePanel` hedefte; `/api/diagnostics/runtime` `personalReadGuard` ile korumalı. |
| `agent/phase5-6-regression-tests-master` | Hedef daha yeni | Hedefte `processDeferredEvent` telafi işleyicisi ve retry/geç telafi testleri var (`R2-A4 retry: ...`, `R2-A4 yarış: ...`); `background/service.ts` ve `contracts/background.ts` hedefte daha yeni. |
| `agent-1/phase5-phase6-verification` | Hedef daha yeni | 11 commit ağırlıklı doküman + test ince ayarı; test dosyaları hedefte daha yeni; doküman konuları `PHASE_04`–`PHASE_07` ve `faz5-r2-a3-bagimsiz-denetim.md` içinde kapsanıyor. |
| `faz-8-cleanup-verification` | Konu ortadan kalkmış | Tek commit `p1-b64url` `encodeProfileIdSafe` küçük-harf normalizasyonu; hedef bu şemayı kullanmıyor (`p2-hex-${hex}`), dolayısıyla düzeltilecek durum yok. |

Silme öncesi uç SHA'ları:

| Dal | Uç SHA |
| --- | --- |
| `agent-1/phase5-phase6-verification` | `1271759c5c2c70aca6945ad81fee43ade1583058` |
| `agent-2/phase-5-r2-a1-codlama` | `7b1bb86e17b959407021892108e5d1754ada3732` |
| `agent-2/phase-5-r2-a3-codlama` | `12f39708904e7d5314e048fa4c410e4461ea90ad` |
| `agent/identity-panels-runtime-master-v2` | `2fe2e337e4650bd7c252d798de1b54e303297cff` |
| `agent/phase5-6-regression-tests-master` | `be4126cc16625e534bea74612f10757f3774a28d` |
| `faz-8-cleanup-verification` | `6f52cdc7e16c81ea87b2227fcd1a216e6808a667` |
| `feat/profile-id-p2-hex-migration` | `61e69e47f3ab3f2a24d555bf22efe30a2b1b9348` |

Kullanıcı onayı sonrası yedi dal da GitHub ref API'siyle silindi. Silme öncesi açık PR
head'leri kontrol edildi (67, 68, 70, 71); hiçbiri bu dalları kullanmıyordu. `git ls-remote`
ile doğrulandı: yedi ref de yok. Uzak dal sayısı 51 → 44. Kod ve davranış kaybı yok.

### D. Silindi (2026-11-30) — eski mimari ve karşılığı hedefte olan dallar

Aday dört addan `freebuff-base` uzakta hiç bulunmuyordu (`git ls-remote --heads origin`
kaydı yok; E grubundaki not bu nedenle düzeltildi). Kalan üç dal silindi.

| Dal | Uç SHA | Durum |
| --- | --- | --- |
| `freebuff/faz0-f47140` | `1f429478e18048f5069406771f159e0c52b5be53` | Kaldırılmış `kernel` mimarisi |
| `feat/app-decomposition-unified-intelligence` | `8b30a97075734219145398e3e08bb6959dd14013` | Dosyaların hedefte daha yenisi var |
| `feat/workspace-ia-operations-center` | `76bfdaae41a14ed9ab13907d9aba4a0f0354c41e` | Aynı işlevler hedefte karşılanıyor |

Dal bazında kanıt:

- **`freebuff/faz0-f47140`** (7 ileri / 296 geri, 177 dosya): hedefte bulunmayan `src/core/kernel/*`
  (event-bus, module-registry, profile-context, repository-contracts, types) ve
  `src/core/content-intelligence/*` modülleri ile bunlara bağlı `tests/mia-*.test.mjs` dosyalarını
  ekliyor. Hedef bu katmanları `src/app/app-event-bus.ts`, `src/app/module-registry.ts` ve
  `src/server/content-intelligence-*` ile değiştirmiş; dalın testleri hedefte olmayan modülleri
  import ettiği için alınamaz.
  Dalın hedefe göre "daha yeni" görünen 23 dosyası incelendi: tamamı tek bir marka yeniden
  adlandırma commit'inin (`5eb0c6e`) 2–12 satırlık değişiklikleri ve hepsi `cinetrack-core.ts`
  → `cinethos-core.ts` import yolu ile `cinetrack-*` IndexedDB veritabanı adlarının
  `cinethos-*` yapılmasından ibaret. Hedefte dosya adı `cinetrack-core.ts` olarak duruyor ve
  bu yeniden adlandırma alınırsa (a) import'lar kırılır, (b) mevcut kullanıcıların yerel
  IndexedDB verisi sahipsiz kalır. Kurtarılacak davranış yok.
- **`feat/app-decomposition-unified-intelligence`** (4 ileri / 205 geri, 22 dosya): dalın
  eklediği dokuz dosyanın tamamı hedefte var ve daha yeni (`src/app/profile-storage.ts`,
  `src/app/useToasts.ts`, `src/modules/recommendations/pipeline.ts`, `.../taste-signal.ts`,
  `src/services/content-intelligence-api.ts`, `src/services/taste-signal-service.ts` ve dört test).
  Dalın "daha yeni" dosyası yok (`dal-daha-yeni = 0`); kaldırdığı `src/core/taste/recommendation-adapter.ts`
  ise hedefte bilinçli olarak kaldırılmış bir modül.
- **`feat/workspace-ia-operations-center`** (3 ileri / 206 geri, 41 dosya): §4.2'de ayrıntılı
  incelendi. Dalın eklediği 11 dosyanın tamamı hedefte mevcut (`HomeSection`, `SeriesSection`,
  `OperationsSection`, `operations-api`, `workspace.css`, `e2e/workspace.spec.ts`,
  `tests/background-task-api.test.mjs` vb.) ve dal sürümü hedefte daha yeni değil
  (`dal-daha-yeni = 0`). Kaldırdığı dosyalar (`AppSidebar`, `MobileTabBar`, `MobileDashboard`,
  `FloatingGlassDock`, `AppModals`, `AppFooter`) hedefin modül kayıt defteri + `MobileBottomNav`
  kabuğuyla değiştirilmiş eski kabuk parçaları.

Silme öncesi açık PR head'leri kontrol edildi (67, 68, 70, 71); hiçbiri bu dalları kullanmıyordu.
`git ls-remote` doğrulaması sonrası üç ref de yok; uzak dal sayısı 44 → 41.

### E. Saklanmalı

- `uiux/premium-cinematic-layout-stage1`: tasarım kararı verilmedi; bulut/yedekleme regresyonu düzeltilirse ileride ayrı bir UI turunda değerlendirilebilir.
- `freebuff-base`: uzakta bulunmuyor (silinmiş ya da hiç gönderilmemiş); korunacak bir ref yok.

### F. Envanter dışındaki 35 dalın incelenmesi (2026-11-30)

A–D silmelerinden sonra uzakta 41 dal kaldı: `master`, hedef dal, üç açık PR head'i
(`ANDROID_NATIVE` ve iki `dependabot/*`), E grubundaki `uiux/premium-cinematic-layout-stage1`
ve bu envanterin dışında kalan **35 dal**. Bu 35 dal aynı dört ölçütle dosya bazında tarandı.

Yöntem (her dal için):

1. `merge-base`'ten beri değişen dosyalar ve bunların `.md` olup olmadığı.
2. Dalın eklediği dosya hedefte aynı yolda var mı (`A:`) yok mu (`+:`).
3. Ortak dosyalarda dalın son commit zamanı hedefinkinden yeni mi (`dal-daha-yeni`).
4. Açık PR head'i mi (açık PR'lar: 67, 68, 70, 71 — hiçbiri bu 35 dalı kullanmıyor).

**Sonuç: 35 dalın hiçbirinde `dal-daha-yeni > 0` değil.** Yani hiçbir ortak dosyanın dal sürümü
hedef sürümden yeni değil. 26 dal doğrudan silinebilir çıktı, 9 dal benzersiz içerik taşıdığı için
karara ayrıldı; kullanıcı onayıyla 35 dalın tamamı silindi (§10-F.3).

#### F.1 Silinebilir (26 dal)

A. Hedefe göre ileri commit'i yok (`ahead = 0`), içerik tamamen hedef geçmişinde:
`agent-1/phase5-only-master`, `agent-1/phase5-phase6-acceptance-fixes`,
`agent-2/phase5-a3-isolated-merge`, `agent/phase6-master`, `agent/phase7-master-integration`,
`chore/remediation-plan-and-repo-cleanup`, `feat/modular-experience-unification`.

B. Eklediği her dosya hedefte aynı yolda daha yeni sürümüyle var (`+:` yok):
`agent-1/phase-3-test-ci`, `agent-1/phase-4-test-ci`, `agent-1/phase-4-tests-master`,
`agent-1/test-ci` (`tests/architecture-boundaries.test.mjs`), `agent-1/phase-5-r2-a3-audit`
(`docs/mia/faz5-r2-a3-bagimsiz-denetim.md`), `agent-2/phase-3`, `agent-2/phase-4-background-manager`,
`agent-2/cinethos-brand-migration`, `agent/mia-docs-master`, `agent/mia-docs-master-v2`,
`feat/phase2-real-integration`, `vibe/faz1a-contracts-b66b9a`,
`vibe/mia-faz1-faz2-uygulama-b66b9a`, `vibe/test-ci-dogrulama-b66b9a`
(`tests/mia-maintainer-regressions.test.mjs` hedefte var).

C. İçeriği kimlik/teşhis panelleriyle karşılanmış, hedefte daha yeni:
`agent-1/pr44-ci-verification` ve `agent-2/sinema-kimligi-panels-runtime-diagnostics` (aynı iki
commit: `TasteProfileDashboard` +89 satır, `src/server/app.ts` +26 satır korumalı runtime teşhisi),
`agent/identity-panels-runtime-master` (aynı iş + `tests/phase7-ui-service-pipeline.test.mjs`).
Hedefte karşılaştırma panelleri, boş-overview koruması ve `personalReadGuard` ile korunan
`/api/diagnostics/runtime` mevcut (§10-C).

D. Kaldırılmış mimariye ait modüller (`dal-daha-yeni = 0`): `vibe/faz1-recovery-b66b9a`
(`store-catalog`, `store-profile`, `store-types`, `sync-manifest`, `sync-compare`,
`github-catalog-sync`, `respan-telemetry`, `poster-hydration-service` — hepsi hedefte bilinçli
olarak kaldırılmış).

E. Hedefin sözleşmelerini geriye çeviren dal: `feat/backup-memory-to-cinetrack-repo-9745406981000002326`
(`.env.example`'a `CINETRACK_DATA_OWNER=6yildiz9-maker`, `CINETRACK_DATA_REPO=cinetrack`,
`CINETRACK_DATA_BRANCH=master`, `CINETRACK_ALLOW_PUBLIC_PERSONAL_SYNC=true` yazıyor; README markasını
`CineTrack`'e döndürüyor ve bulut/Supabase değişkenlerini siliyor). Hedefin bulut hesabı yedeği ve
`Cinethos` markasıyla doğrudan çelişir; aktarılması zararlıdır.

#### F.2 Karar için ayrılanlar (9 dal)

| Dal | İleri / Geri | Neden ayrıldı |
| --- | --- | --- |
| `agent-1/maintenance-bot-test-ci`, `agent-2/maintenance-bot` | 4 / 249; 3 / 249 | Hedefte olmayan bir bakım aracı zinciri: `scripts/maintenance/architecture-guard.mjs` (126), `check-architecture.mjs` (124), `risk-classifier.mjs` (118), `report-diff.mjs` (151), `architecture-rules.lock.json`, `architecture-baseline.json`, `risk-policy.json` ve `tests/maintenance/*` (4 dosya). Hedefte `architecture-boundaries.mjs` + `analyze.mjs` + `architecture-rules.json` var ve `.github/workflows/maintenance.yml` yalnızca `analyze.mjs`'i çağırıyor; `check-architecture` ve `architecture-guard` bunun önceki sürümü. `risk-classifier` + `report-diff` ise hedefte karşılığı olmayan tek kopya; hiçbir workflow'a bağlı değil. Alınıp alınmayacağı bir ürün kararı. |
| `vibe/faz1b-binding-b66b9a` | 3 / 286 | Hedefte olmayan port/adaptör katmanı: `src/app/profile-context.ts` (149), `src/server/taste-rebuild-port.ts` (105), `src/services/offline-event-publisher.ts` (188), `recommendation-service-adapter.ts` (76), `relationship-service-adapter.ts` (94) + 3 test. Üç sorun: (a) adaptörler `computeRecommendations` için bilinçli olarak **boş sonuç** döndürüyor ("Faz 6'da gerçek motor bağlanacak"), yani bugün işlevsiz; (b) hedefte aynı katmanlar `src/core/ports/*`, `src/app/ProfileContext.ts` (büyük P) ve `src/app/app-event-bus.ts` ile karşılanıyor; (c) `src/app/profile-context.ts` (küçük p) hedefteki `ProfileContext.ts` ile büyük/küçük harf duyarsız dosya sistemlerinde çakışır. |
| `vibe/r2-a3-technical-plan-bd6aa2`, `vibe/r2-a3-technical-plan-v2-bd6aa2`, `vibe/r2-a3-uygulama-hazirligi-c92f93` | 1 / 244; 10 / 244; 3 / 244 | Yalnızca doküman (`docs/mia/faz5/R2-A3-TEKNİK-ANALİZ-VE-PLAN.md` 1480 satır; `R2-A3-UYGULAMA-HAZIRLIGI.md` 830 satır). Hedefte bu yolda dosya yok; içerik kaldırılmış modüler mimarinin WP-1…WP-6 iş paketlerine (ProfileContext wiring, route katmanı) dayanıyor ve hedefteki `docs/mia/faz5-r2-a3-bagimsiz-denetim.md` + uygulanmış `p2-hex` şeması tarafından aşılmış. Tarihsel plan arşivi olarak saklanıp saklanmayacağı kullanıcı kararı. |
| `agent-1/phase-5-r2-a1-audit`, `agent-1/phase-5-r2-a1-kosullar-audit`, `agent-1/phase-5-r2-a1-on-inceleme` | 2 / 246; 2 / 246; 2 / 246 | Yalnızca doküman: 91, 138 ve 201 satırlık bağımsız denetim/değerlendirme raporları. Hedefte bu adlarla yok; bulguların bir kısmı hedefte çözülmüş (P2 `p2-hex` şeması R-3'ü kapatıyor, A1 tasarımı `docs/mia/faz5-r2-a1-tasarim.md`'de), ancak metinler tarihsel denetim kaydı niteliğinde. |

Bu 9 dal için aynı dört ölçüt uygulandı; hiçbiri hedef sürümden yeni dosya içermiyor. Ayrımın
tek nedeni, hedefte birebir karşılığı olmayan benzersiz içerik taşımaları.

#### F.3 Silindi (2026-11-30) — 35 dalın tamamı

Kullanıcı, 26 silinebilir dalı ve karar için ayrılan 9 dalı birlikte silmeyi onayladı.
Karar için ayrılan dallardaki benzersiz içerik güncel mimariye taşınabilir değil:
bakım araçları hedefin `architecture-boundaries.mjs` + `analyze.mjs` hattının eski sürümü ve
hiçbir workflow'a bağlı değil; MIA port/adaptör katmanı boş sonuç döndüren, kaldırılmış
`src/contracts/*` bağlayıcıları; R2-A3 planları ve R2-A1 denetimleri aşılmış tarihsel metinler.

Silme öncesi uç SHA'ları:

| Dal | Uç SHA | Grup |
| --- | --- | --- |
| `agent-1/maintenance-bot-test-ci` | `31d3d4e1c82204882ed25dc5c0aa3e806d2ac6c8` | Karar |
| `agent-1/phase-3-test-ci` | `34ec5883810675df27b75ade3b350e312311225f` | Silinebilir |
| `agent-1/phase-4-test-ci` | `b5b9efb26f1f2f1aa2a901a0cf7d3e8d256e9130` | Silinebilir |
| `agent-1/phase-4-tests-master` | `88c7577e90ca3e9853f56fd74a10fe5ba0a187d1` | Silinebilir |
| `agent-1/phase-5-r2-a1-audit` | `6918ae9e16391aebd0766d6307d941553451da82` | Karar |
| `agent-1/phase-5-r2-a1-kosullar-audit` | `15e7f2f3464fa7eddbfc602bf9efc670c985d39c` | Karar |
| `agent-1/phase-5-r2-a1-on-inceleme` | `854a3619f2d2846316575c52602a5a24d5acab75` | Karar |
| `agent-1/phase-5-r2-a3-audit` | `258e186fde975dacd05048e3dbe7db188b1723d4` | Silinebilir |
| `agent-1/phase5-only-master` | `33ac82096e574debffaf0f04f23f42ae8bf4e52f` | Silinebilir |
| `agent-1/phase5-phase6-acceptance-fixes` | `4e65f65f730dbcbd2972db2e90e79d59207e51a0` | Silinebilir |
| `agent-1/pr44-ci-verification` | `6cd3c771dbdf73069f8ce989f3425faf96b2aa36` | Silinebilir |
| `agent-1/test-ci` | `3ebc7a30e5af118af7e45ba3b71ac0823e748cf0` | Silinebilir |
| `agent-2/cinethos-brand-migration` | `8ff7b24b1225d86acf06a28f49b5b572548d5b5e` | Silinebilir |
| `agent-2/maintenance-bot` | `1238652e42207ac079839ca8c8800851535b3eb8` | Karar |
| `agent-2/phase-3` | `797f6953c5e91606fea9b0e6723cf9a4ddd1a4ae` | Silinebilir |
| `agent-2/phase-4-background-manager` | `2c2da55aaf5efb175749c9f26d489f42f213f33f` | Silinebilir |
| `agent-2/phase5-a3-isolated-merge` | `33f26141cafd1e305e2ab768e279f41320335128` | Silinebilir |
| `agent-2/sinema-kimligi-panels-runtime-diagnostics` | `6cd3c771dbdf73069f8ce989f3425faf96b2aa36` | Silinebilir |
| `agent/identity-panels-runtime-master` | `99f0c6708d6ccfa692e902fa9d5f1e21c5d7f415` | Silinebilir |
| `agent/mia-docs-master` | `b8585e920323849ea669440a9f8cc0228619f1c4` | Silinebilir |
| `agent/mia-docs-master-v2` | `507ecd50311baa16ad8a2a4e0aa87f413398baaa` | Silinebilir |
| `agent/phase6-master` | `c1f068f9b7a5630a62ed1b9cd99d6f8a1037177a` | Silinebilir |
| `agent/phase7-master-integration` | `2c6d1cd3e055f4ac7fda6c0f63a191e63a685693` | Silinebilir |
| `chore/remediation-plan-and-repo-cleanup` | `f68916006a7c30bb34f5bbc17f65add7ec073b2c` | Silinebilir |
| `feat/backup-memory-to-cinetrack-repo-9745406981000002326` | `23bc1c6923e2989b2f7d93fe7a2ca1059cbc4b6f` | Silinebilir |
| `feat/modular-experience-unification` | `2c38f8e322fcc7714e0f5506264ab99867e06931` | Silinebilir |
| `feat/phase2-real-integration` | `ec8f67547db0bbc310d7d373727ebc33a59dddcb` | Silinebilir |
| `vibe/faz1-recovery-b66b9a` | `0fd4d7a42f32b2fcc39a586906d0088fde7cecdd` | Silinebilir |
| `vibe/faz1a-contracts-b66b9a` | `f9c32e4d671f7436885d38a86b487fccf5b7c9f5` | Silinebilir |
| `vibe/faz1b-binding-b66b9a` | `714b5e0b8d714c8340ebf85d76755cd13d60f7a7` | Karar |
| `vibe/mia-faz1-faz2-uygulama-b66b9a` | `a3366edc3eb2250400d6666276d8e9effe5b934c` | Silinebilir |
| `vibe/r2-a3-technical-plan-bd6aa2` | `6dd512eb32da74b6fd9ace1ff7ed245d1f33cc18` | Karar |
| `vibe/r2-a3-technical-plan-v2-bd6aa2` | `711aff53cccd8ae29fd9c82606276e241bd49b33` | Karar |
| `vibe/r2-a3-uygulama-hazirligi-c92f93` | `46bc5d8ee4bac99b796f4cffe30a631a2f0be024` | Karar |
| `vibe/test-ci-dogrulama-b66b9a` | `ddbeb68f8899de33202617005f5205ada8ea34dd` | Silinebilir |

---

## 11. Açık işler

1. **PR durumu:** PR #65 merge edilmiş görünüyor; görev varsayımıyla çelişki giderilmeli (yeniden açma veya yeni PR kararı kullanıcıya ait).
2. **UI tasarım kararı:** `uiux/premium-cinematic-layout-stage1`'in sinematik dili, bulut/yedekleme sözleşmeleri korunarak ayrı bir turda ele alınabilir.
3. **Canlı bulut:** Supabase/RLS ve iki cihaz senkron testi hâlâ yapılmadı.
4. **E2E:** Yerelde sistem kütüphaneleri eksik; CI sonucu takip edilmeli.
5. **Android:** Emülatör/cihaz testi yapılmadı; yalnızca APK derlendi.
6. **CI:** Bu rapor commit'i sonrası yeni CI turu çalışacak; sonuç ayrıca doğrulanmalı.
7. **Envanter dışı 35 dal:** §10-F'de incelenen 35 dalın tamamı (26 silinebilir + 9 karar) kullanıcı onayıyla silindi; uç SHA'ları §10-F.3'te. Uzakta kalan 6 dal: `master`, hedef dal, `uiux/premium-cinematic-layout-stage1` ve üç açık PR head'i.

---

## 12. Sonuç

- 38 dal envanteri ve envanter dışındaki 35 dal (toplam 73 dal adı) incelendi; **0 kod dosyası aktarıldı**.
- Envanter dışındaki 35 dalın hiçbirinde hedef sürümden yeni dosya yoktu; 26'sı doğrudan silinebilir, 9'u benzersiz içerik taşıdığı için karara ayrıldı ve onay sonrası hepsi silindi. Uzak dal sayısı 63 → 6.
- Bunun nedeni eksik inceleme değil, adayların ya hedefte daha yeni olması ya kaldırılmış mimariye dayanması ya da kullanıcı sözleşmelerini bozması.
- Hedef dalın mevcut bulut senkronu, yedekleme, profil izolasyonu ve İlişki Haritası davranışları korundu.
- Kalite kapıları (lint, 1085 test, 440 taste, cycle, build, gizlilik, audit, APK) geçti; E2E ve canlı bulut/cihaz testleri ortam sınırı nedeniyle yapılamadı.
- `data/`, profiller ve yedekler değişmedi.
