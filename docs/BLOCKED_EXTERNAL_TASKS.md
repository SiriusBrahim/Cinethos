# Harici Sistem Gerektiren Görevler (Hazırlık Dosyası)

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

Bu dosya yalnız GitHub deposu üzerinden tamamlanamayan, dış hesap/ayar/erişim
gerektiren işleri listeler. Bu turda bu işlerin hiçbiri yapılmadı; Vercel
paneline, Deployment Protection'a, Production Branch'e veya hesaplara
dokunulmadı. Hiçbir gizli değer burada veya depoda tutulmaz.

---

## B-1. Vercel Production'da `TMDB_API_KEY`

1. **Neden gerekli?** Proxy'nin TMDB'ye kimlik doğrulaması için tek kaynak.
2. **Problem:** Anahtar yoksa tüm `/api/tmdb` istekleri `demo` kaynağı döner;
   canlı katalog yoktur.
3. **Teknik gereksinimler:** Vercel Production ortam değişkeni, ad
   `TMDB_API_KEY`, değer Sensitive/Encrypted. Değer GitHub'a, APK'ya, loga
   yazılmaz. Kullanılan proje `/api/tmdb` + `/api/tmdb-status` uçlarını içeren
   API-only proje olmalıdır.
4. **Etkilenen modüller:** `src/server/tmdb-proxy.ts` (salt okunur tüketim),
   Vercel dağıtımı, `api/[...path].ts` / `tmdb-proxy-service/`.
5. **Uygulama adımları:** Vercel → ilgili proje → Settings → Environment
   Variables → Production için `TMDB_API_KEY` ekle → yeniden dağıt → doğrula.
6. **Güvenlik riskleri:** Anahtarın Preview/Development veya istemciye sızması;
   genel loglarda görünmesi. Anahtar yalnız sunucuda kalmalı; `api_key=` ham
   URL'ler loglanmaz.
7. **Tahmini büyüklük:** S (5–10 dk, dış panel).
8. **Kullanıcıdan gereken:** Vercel projesine erişim + geçerli TMDB API
   anahtarı (kullanıcı yalnız panele kendisi girer; ajan istemez).
9. **Tamamlanma testi:** `/api/tmdb-status` → `configured=true`; gerçek
   `/api/tmdb?path=/discover/movie` → HTTP 200 + `X-CineTrack-Source: live`;
   `node scripts/check-tmdb-proxy.mjs https://<adres>` çıkış 0.

**Durum:** BLOCKED.

---

## B-2. Mobilin erişebileceği HTTPS proxy adresi / Deployment Protection

1. **Neden gerekli?** Android istemcisi tarayıcı oturumu açamaz; SSO/Deployment
   Protection 302 + HTML döndürür ve canlı veri sayılmaz.
2. **Problem:** Mevcut Vercel adresi 302 → `vercel.com/sso-api`; Android
   `AccessProtected` alır. Canlı doğrulama bu yüzden BLOCKED.
3. **Teknik gereksinimler:** Production dağıtımı için istemcinin erişebildiği
   HTTPS uç; öneri: yalnız proxy'nin bulunduğu Production dağıtımı + Vercel
   Firewall IP sınırı. Automation Bypass tokenı APK'ya gömülmez; SSO aşılmaz.
   Alternatif: sunucu tarafında doğrulanan korumasız API geçidi.
4. **Etkilenen modüller:** Vercel proje ayarları; Android
   `TmdbConfig`/`TmdbApi`; `docs/ANDROID_NATIVE_PROXY_DEPLOY.md`.
5. **Uygulama adımları:** Production Protection'ı mobil API uygun hale getir
   (veya korumasız geçit adresi sağla) → HTTPS adresi doğrula → B-3 ve B-4.
6. **Güvenlik riskleri:** Protection'ı kaldırmak proxy'yi anonim kötüye
   kullanıma açar; bu yüzden WAF/IP sınırı ve yanıt sınırları şart. APK'ya
   sabit token koymak çıkarılabilir sır üretir; kabul edilmez.
7. **Tahmini büyüklük:** S/M (panel + politika kararı).
8. **Kullanıcıdan gereken:** Vercel panel erişimi ve mobil erişim politikası
   onayı (korunan yol/alan adı veya korumasız geçit adresi).
9. **Tamamlanma testi:** `curl -i https://<adres>/api/tmdb-status` → 200 JSON;
   `check-tmdb-proxy.mjs` çıkış 0; Android canlı testi `source=live`.

**Durum:** BLOCKED.

---

## B-3. GitHub `TMDB_PROXY_BASE_URL` ayarı

1. **Neden gerekli?** Android APK'sına derleme zamanında proxy taban adresini
   vermek ve canlı CI işlerini etkinleştirmek için.
2. **Problem:** Değişken yokken APK `TMDB_PROXY_MODE=false`; uzak katalog kapalı
   ve canlı adımlar dürüstçe `SKIPPED / NOT CONFIGURED` yazar.
3. **Teknik gereksinimler:** Repo variable veya secret `TMDB_PROXY_BASE_URL` =
   `https://<adres>`; değer gizli değildir, ama token değil yalnız taban adres
   olmalıdır (sorgu/fragman/kullanıcı bilgisi yok).
4. **Etkilenen modüller:** `.github/workflows/android.yml` (Assemble env +
   Live TMDB adımı), `.github/workflows/tmdb-live.yml`,
   `android/app/build.gradle`, `TmdbConfig.kt`.
5. **Uygulama adımları:** B-1 ve B-2 tamamlandıktan sonra GitHub → Settings →
   Secrets and variables → Actions → `TMDB_PROXY_BASE_URL` ekle → push veya
   `workflow_dispatch` çalıştır.
6. **Güvenlik riskleri:** Adrese token/kullanıcı bilgisi eklenmemeli; HTTPS
   zorunlu; değer APK BuildConfig'ine yalnız adres/bayrak olarak girer.
7. **Tahmini büyüklük:** S.
8. **Kullanıcıdan gereken:** B-2'den çıkan genel HTTPS adres.
9. **Tamamlanma testi:** `Native Android APK` push işinde "Live TMDB integration
   test (proxy)" adımı PASSED; özet satırı `PASSED (source=live)`;
   `tmdb-live.yml` işi PASSED.

**Durum:** BLOCKED (B-1/B-2'ye bağlı).

---

## B-4. Vercel Firewall / WAF IP sınırı

1. **Neden gerekli?** Fonksiyon içi sayaç yalnız sıcak instance başına çalışır;
   deployment genelinde kota sağlamaz.
2. **Problem:** Çoklu instance/soğuk başlangıç ve IP rotasyonu TMDB kotasını
   aşabilir.
3. **Teknik gereksinimler:** Vercel Firewall/WAF kuralı: IP başına `/api/tmdb*`
   istek sınırı (örn. dakikada 60–120), aşımda 429; yalnız API projesine
   uygulanır. Alternatif/ek: B-6 Redis adaptörü.
4. **Etkilenen modüller:** Vercel paneli; proxy yanıtları; gözlemlenebilirlik.
5. **Uygulama adımları:** Kuralı tanımla → sınırı doğrula → normal kullanımda
   yanlış pozitif olmadığını gözle.
6. **Güvenlik riskleri:** Aşırı dar sınır meşru kullanıcıyı engeller; IP
   başlığına güvenen yanlış kural bypass edilebilir (platform IP kullan).
7. **Tahmini büyüklük:** S/M.
8. **Kullanıcıdan gereken:** Vercel panel erişimi; plan limitleri.
9. **Tamamlanma testi:** Sınır üstü istekler 429 + `Retry-After`; normal
   `check-tmdb-proxy.mjs` geçer; yanıt süresi/uyarılar kontrol edilir.

**Durum:** BLOCKED.

---

## B-5. Gerçek cihaz / emülatör doğrulaması

1. **Neden gerekli?** Robolectric/MockWebServer gerçek WebView, süreç ölümü,
   TalkBack, APK güncelleme ve gerçek ağ zincirini kanıtlamaz.
2. **Problem:** Bu turda yerelde KVM/emülatör/cihaz yok; emülatör işi CI'da
   ayrıca koşar.
3. **Teknik gereksinimler:** Android SDK emülatör veya fiziksel cihaz (API 23
   ve 35), imzalama anahtarı (test APK'sı), proxy adresi (B-2).
4. **Etkilenen modüller:** `android/ci/run-webview-tests.sh`,
   `run-upgrade-tests.sh`, `android.yml`/`android-emulator.yml`, Android UI.
5. **Uygulama adımları:** CI push işlerini izle → proxy'li APK indir → cihazda
   keşfet/arama/detay/oyuncu/öneri/poster ve çevrimdışı önbellek akışlarını
   dene → süreç ölümü ve döndürme davranışını kontrol et.
6. **Güvenlik riskleri:** Test APK'sına gerçek kullanıcı verisi/anahtarı
   koymamak; loglarda token bulunmamalı.
7. **Tahmini büyüklük:** M (manuel doğrulama).
8. **Kullanıcıdan gereken:** Cihaz/emülatör erişimi veya CI emülatör işinin
   sonucunu onaylama.
9. **Tamamlanma testi:** Emülatör işi yeşil; cihazda canlı veri `source=live`
   ile görünür; hata/çevrimdışı durumları dürüst mesaj gösterir.

**Durum:** BLOCKED / NOT RUN (yerelde).

---

## B-6. Redis / Upstash (veya benzeri) küresel hız sınırı deposu

1. **Neden gerekli?** Instance'lar arası ortak kota (P1-2).
2. **Problem:** Bellek içi limiter Vercel ölçeklenmesinde ve soğuk başlangıçta
   tutarsızdır.
3. **Teknik gereksinimler:** Yönetilen Redis/Upstash; düşük gecikme; atomik
   sayaç (Lua/ZSET); gizli bağlantı dizesi yalnız ortam değişkeninde; 500 ms
   zaman aşımı; hata politikası (öneri: fail-closed 503).
4. **Etkilenen modüller:** `src/server/security.ts`, yeni
   `rate-limit-store` adaptörü, iki Vercel handler, testler.
5. **Uygulama adımları:** Önce §TECHNICAL_AUDIT §6.A portu ve bellek adaptörü
   kodlanır/test edilir → kullanıcı hesabı açar → Redis adaptörü + ortam
   değişkenleri → gölge modda ölçüm → etkinleştir.
6. **Güvenlik riskleri:** IP'nin ham saklanması (özet kullan), bağlantı
   bilgisi sızıntısı, fail-open, ek servis kesintisi.
7. **Tahmini büyüklük:** L (harici kurulum + kod).
8. **Kullanıcıdan gereken:** Servis hesabı, bölge seçimi, bağlantı bilgisini
   Secret olarak kaydetme onayı. Bu turda hesap açılmadı.
9. **Tamamlanma testi:** Ortak sözleşme testleri iki adaptörde yeşil; iki ayrı
   süreç/instance aynı IP için toplam limiti paylaşır; depo kesintisi testi;
   `Retry-After` pozitif tam sayı.

**Durum:** PLANNED / BLOCKED (harici servis).

---

## B-7. Google Play Console / yayın imzalama

1. **Neden gerekli?** Gerçek kullanıcı dağıtımı için imzalı release AAB,
   gizlilik formu, içerik derecelendirmesi.
2. **Problem:** Depoda yalnız debug/test APK akışı var; release imzalama ve
   mağaza ayarları yok.
3. **Teknik gereksinimler:** Release keystore (Play App Signing), güvenli
   secret saklama, release build varyantı, gizlilik politikası, Play Console
   uygulama kaydı.
4. **Etkilenen modüller:** `android/app/build.gradle`,
   `.github/workflows/android.yml` (yeni release işi), `docs/ANDROID_TEST_APK_SIGNING.md`.
5. **Uygulama adımları:** Release imzalama + R8 kuralları → AAB üretimi →
   imzalı ci'da saklama → Play Console iç izleme → kapalı test → üretim.
6. **Güvenlik riskleri:** Keystore/parola sızıntısı; yanlışlıkla anahtarlı APK
   yayınlama; `allowBackup=false` ve ağ güvenliği ayarlarının korunması.
7. **Tahmini büyüklük:** L.
8. **Kullanıcıdan gereken:** Play Console hesabı, keystore oluşturma/saklama
   kararı, mağaza bilgileri. Bu turda hesap açılmadı.
9. **Tamamlanma testi:** İmzalı AAB üretilir; Play iç test kanalına yüklenir;
   cihazda kurulum + proxy'li canlı akış doğrulanır; APK/AAB sır taraması temiz.

**Durum:** BLOCKED / PLANNED.

---

## B-8. Alan adı / DNS (isteğe bağlı)

1. **Neden gerekli?** Vercel'in otomatik alan adı yerine kalıcı, kontrollü
   HTTPS adres (mobil istemcinin yapılandırılacağı adres).
2. **Problem:** Vercel önizleme/üretim adresleri değişebilir veya korumalı
   olabilir; sabit adres operasyonu kolaylaştırır.
3. **Teknik gereksinimler:** Alan adı, DNS CNAME/A kaydı, Vercel domain
   doğrulaması, TLS (Vercel otomatik).
4. **Etkilenen modüller:** Vercel domain ayarı; `TMDB_PROXY_BASE_URL` (B-3);
   doküman örnekleri.
5. **Uygulama adımları:** Alan adı seç → DNS yönlendir → Vercel'e ekle → HTTPS
   doğrula → B-3'ü bu adresle ayarla.
6. **Güvenlik riskleri:** Yanlış DNS/alt alan ele geçirme; eski önizleme
   adreslerinin açık kalması.
7. **Tahmini büyüklük:** S.
8. **Kullanıcıdan gereken:** Alan adı sahipliği/DNS erişimi (yoksa Vercel
   adresi de kullanılabilir).
9. **Tamamlanma testi:** `https://<alan-adı>/api/tmdb-status` 200 + TLS geçerli;
   `check-tmdb-proxy.mjs` çıkış 0.

**Durum:** BLOCKED (isteğe bağlı).

---

## B-9. PR #71 / `master` Kotlin hatası (yetki dışı)

1. **Neden gerekli?** PR #71 merge-ref Android derlemesi kırmızı; PR
   birleştirilemez.
2. **Problem:** `master` kaynaklı
   `CinethosExploreViewModel.kt:27` içinde `\\"` kaçış hatası (P0-1).
3. **Teknik gereksinimler:** `master` sahibinin tek satırlık düzeltmesi veya PR
   stratejisi kararı.
4. **Etkilenen modüller:** `master` Android kaynağı; PR #71 check'leri.
5. **Uygulama adımları:** `master` üzerinde ayrı düzeltme → PR #71 merge-ref
   yeniden koş → Android APK + Emulator işlerini doğrula.
6. **Güvenlik riskleri:** Yok (derleme hatası); ancak yanlış dalda zorla
   düzeltme/merge geçmişini bozma riski nedeniyle bu turda dokunulmadı.
7. **Tahmini büyüklük:** S (yetki dışı).
8. **Kullanıcıdan gereken:** `master`/PR #71 üzerinde değişiklik yetkisi veya
   sahibiyle koordinasyon.
9. **Tamamlanma testi:** PR #71 merge-ref'te `Native Android APK` ve
   `Android Emulator Tests` yeşil.

**Durum:** BLOCKED (bu görevin sınırı gereği dokunulmadı).

---

## Round 22.4 durum notu

- **B-6 (Redis/Upstash):** `RateLimitStore` atomik `consume` portu,
  `InMemoryRateLimitStore` adaptörü ve fail-closed 503 sözleşmesi kodlandı ve
  test edildi. Harici hesap/onay olmadığı için gerçek redis adaptörü
  eklenmedi; madde hâlâ **BLOCKED**.
- **B-5 (gerçek cihaz/emülatör):** Bu turda da **NOT RUN**; yalnız Robolectric
  ve MockWebServer testleri koştu. Canlı TMDB doğrulaması **BLOCKED**.
- **B-1/B-2/B-3/B-4:** Değişiklik yok; Vercel Production Branch, SSO,
  Deployment Protection ve proje ayarlarına dokunulmadı.
- **B-9 (PR #71):** `master` kaynaklı Kotlin kaçış hatası bu dalda
  düzeltilmedi; ayrı sahiplikte.
- Ayrıntılı üretim kontrol listesi: `docs/PRODUCTION_READINESS.md` §9.
