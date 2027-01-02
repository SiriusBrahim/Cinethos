# Cinethos Android_final — Yol Haritası

> **Güncel uygulama durumu — 29.12.2026:** `Android_final` dalında Navigation Compose ile ana hedefler, Home koleksiyonları, Explore rafları, yardımcı sayfalar ve seri evreni detay rotası NavHost back stack'e bağlandı. Son HEAD: `044c2193a4980e21462615fc881287ef3c2c6a12`. [CI run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772): JVM Unit Tests ve Compose UI Tests on emulator `success`; Native Home APK `skipped` (manuel tetiklemeli). Bu durum navigasyon entegrasyonunu doğrular; fiziksel cihaz kabulü veya tüm uygulama özelliklerinin tamamlandığını göstermez. Ayrıntılı dosya ve ilerleme kaydı: [CINETHOS_ANDROID_PROGRESS_TRACKER.md](../CINETHOS_ANDROID_PROGRESS_TRACKER.md).


**Durum:** Uygulama sürüyor — Aşama 0/1/3/6 kısmi ilerleme  
**Dal:** `Android_final`  
**Depo:** `SiriusBrahim/Cinethos`  
**Başlangıç noktası:** `master`

Bu belge Android_final geliştirmesinin ana yol haritasıdır. Bu dal, mevcut geliştirme dallarını koruyarak bağımsız ve kontrollü bir native Android uygulaması geliştirmek için kullanılmaktadır.

> **Güncel kaynak durumu — 29 Aralık 2026:** `Android_final` artık yalnızca planlama belgelerinden oluşmuyor. Dalda Kotlin + Jetpack Compose uygulama kaynakları ve debug APK CI hattı mevcut. Doğrulanan HEAD: `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`. Son CI: [run 52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366) — başarılı debug APK derlemesi ve artifact yüklemesi. Bu kanıt unit/UI testlerinin veya gerçek cihaz kabulünün tamamlandığı anlamına gelmez. Güncel uygulama envanteri ve açık mimari boşluklar için [İlerleme Takip Dosyası](../CINETHOS_ANDROID_PROGRESS_TRACKER.md) ve [Dosya Bazlı Uygulama Ağacı](../ANDROID_FINAL_APPLICATION_FILE_TREE.md) esas alınır.

> **Önemli:** Aşağıdaki Aşama 0 notlarının bir bölümü tarihsel planlama kayıtlarıdır. Güncel kod ve kabul durumu, bu belgenin güncel kaynak durumu bölümü ve takip dosyasındaki son doğrulama ile birlikte okunmalıdır.

## Temel yaklaşım

- Mevcut dallar ve açık PR'lar korunur; hiçbir PR kullanıcı onayı olmadan birleştirilmez.
- Diğer dallardaki dosyalar otomatik olarak kopyalanmaz. Her referans dosyası incelenir ve yeniden kullanım kararı verilir.
- Eski hatalar ve teknik borçlar yeni projeye taşınmaz.
- Her aşama için önce kapsam ve kabul kriterleri belirlenir; kullanıcı onayı olmadan sonraki aşamaya geçilmez.
- Veri bütünlüğü, çevrimdışı çalışma, yedekleme ve geriye dönük uyumluluk tasarımın temel gereksinimleridir.
- Her anlamlı aşama test edilir ve ayrı, açıklayıcı commit'lerle kaydedilir.
- Gerçek Android cihaz doğrulaması yayın öncesi zorunludur.

## Aşamalar

### Aşama 0 — Mevcut projeyi inceleme ve mimariyi kesinleştirme

**Durum: DEVAM EDİYOR — salt okunur denetim**

- [x] Güncel dal listesi, HEAD commit'leri ve master karşılaştırması çıkarıldı.
- [x] Açık/önemli PR'ların yönü, kapsamı, durumu ve kritik doğrulama eksikleri incelendi.
- [x] master, ANDROID_NATIVE, android-v2, Stage 3 entegrasyon, remediation ve UI/UX dallarının dosya envanteri karşılaştırıldı.
- [x] Native Android temelinin mevcut yeri ve hibrit/native mimari ayrımı belgelendi.
- [x] Kullanıcı kararıyla mimari kesinleştirildi: yalnız Kotlin + Jetpack Compose; HTML/React UI, WebView, Capacitor ve hibrit runtime yok.
- [x] Ana Sayfa, profil, navigasyon, Room, backup ve gerekiyorsa eski uygulamadan tek seferlik veri aktarımıyla ilgili temel ürün/mimari uyuşmazlıkları kaydedildi.
- [x] Dosyalar doğrudan kullanılabilir, mantığı korunarak uyarlanmalı veya taşınmamalı/yeniden kurulmalı olarak sınıflandırıldı.
- [x] TypeScript → Kotlin alan eşlemesi ve tek profil veri sözleşmesi taslağı tamamlandı; kod aşamasında mapper/fixture parity testleri uygulanacak.
- [x] Supabase Auth/profile/library, RLS, CAS, cursor, outbox ve conflict sözleşmesi taslak olarak belgelendi; final SQL/staging doğrulaması açık.
- [x] Eski çok profilli JSON yedeklerinin özel dönüşüm/taşıma akışı kapsam dışı bırakıldı (kullanıcı kararı). Tek profil invariant'ı yeni veri modelinde korunacak; çok profilli yedek dönüşümü için ek çalışma yapılmayacak.
- [x] Gradle/JDK/SDK, applicationId, signing, CI/APK ve yükseltme stratejisi için dosya bazlı teknik plan tamamlandı; eski production imza/upgrade kanıtı açık.
- [x] Test stratejisi ve legacy data güvenlik kapıları yazılı hale getirildi; fiziksel cihaz testleri A0 zorunlu çıkış kriteri değil, güvenli kabul aşamasında ayrıca planlanacak.
- [ ] Mimari karar kaydı ve ayrıntılı teknik taslak kullanıcı tarafından onaylanacak.

**Şu ana kadarki doğrulanmış ara bulgular (12 Aralık 2026):**
- Android_final, master'dan 10 commit ileride; bu fark yalnız iki planlama dokümanıdır. Native Android kodu henüz bu dala alınmamıştır.
- master Android modülü Capacitor/WebView tabanlıdır. ANDROID_NATIVE, Kotlin/Compose + Room tabanlı en kapsamlı native referanstır ve master'dan 283 commit ileridedir.
- PR #71 (ANDROID_NATIVE → master) açık ve merge edilmemiştir; N-01/N-02 tamamlanmış olarak tanımlanmış, N-03 sürmektedir. Son kontrolde iki native APK CI işi hâlâ çalışıyordu; emulator fixture işleri başarılı, fiziksel cihaz testi yapılmamıştır.
- PR #75 (feature/android-v2-stage3-integration → android-v2) açık ve merge edilmemiştir. Room persistence/idempotency için yararlı; ancak React + Capacitor bridge kullanır ve çoklu profil desteği tek yerel profil kararımızla çelişir.
- PR #74 native dalına merge edilmiştir; yalnızca kullanılmayan üç eski Android şablon dosyasını kaldırır.
- PR #68 açık ve merge edilebilir durumda değildir; React/CSS UI referansıdır, native kod değildir.
- PR #65 remediation çalışması 29 Kasım'da master'a merge edilmiştir; web veri bütünlüğü/bulut/yedekleme kararları için referans sağlar, ancak canlı Supabase ve fiziksel cihaz doğrulaması tamamlanmış değildir.
- Kullanıcının onaylı kararları: tamamen native Kotlin + Jetpack Compose (HTML/React UI, WebView, Capacitor ve hibrit runtime kullanılmaz); tek yerel profil; Supabase Free ile profil+kütüphane bulutu; local-first Room; yalnız tamamlanmış ekranları gösterme; cam kapsül alt bar ve gizlenebilir sidebar. Bu kararlar referans dallardaki eski davranışlardan üstündür.

**Çıkış kriteri:** Dal/PR/dosya referans envanteri, veri alan eşlemesi, tek profil + Supabase mimari kararları, migration/backup politikası, Gradle/CI teknik taslağı, test stratejisi ve risk kaydı yazılı hale gelmiş ve kullanıcı tarafından onaylanmış olmalı.

### Aşama 1 — Android_final temelini oluşturma

Planlanan hedef yerel Android uygulamasıdır. Mimari onayında aksi kararlaştırılmadıkça hedef teknoloji seti:

- Kotlin
- Jetpack Compose
- Material 3
- Navigation Compose
- Room
- DataStore
- WorkManager

İşler:
- Modüler ve sürdürülebilir proje yapısı.
- Uygulama başlangıç akışı ve yaşam döngüsü.
- Tema, gezinme ve temel tasarım sistemi.
- Hata raporlama ve loglama altyapısı.
- Birim ve UI testlerinin temel kurulumu.
- CI ve APK üretim hattı.

**Çıkış kriteri:** Temiz kurulumla derlenen, testleri çalışan ve temel gezinmesi doğrulanmış Android iskeleti.

### Aşama 2 — Veri mimarisi ve yerel kalıcılık

- Film ve dizi veri modelleri.
- Tek yerel/offline profil oluşturma ve aktif profil yönetimi (cihazda en fazla bir profil).
- Supabase'i Cinethos'un bulut altyapısı olarak yapılandırma; geliştirme aşamasında Supabase Free planını kullanma.
- Supabase Auth ile online hesap oluşturma/giriş ve tek yerel profilin online hesaba bağlanması.
- Profil bilgilerinin Supabase üzerinde saklanması.
- Kütüphane verilerinin (film/dizi kayıtları, izleme durumları, kişisel puanlar, bölüm ilerlemesi ve özel kullanıcı durumları) Room ile Supabase arasında senkronizasyonu.
- Room üzerinden kesintisiz offline kullanım; çevrimdışı değişiklikleri kuyruklayıp bağlantı geri geldiğinde senkronize etme.
- Artımlı senkronizasyon, tekrar çalıştırılabilir işlemler, tombstone/silme ve eşzamanlı değişiklik çatışma kuralları.
- Supabase RLS, kullanıcı verisi izolasyonu, kota izleme ve hata/limit durumunda local-first fallback.
- Online bağlantı kesildiğinde veya hesaptan çıkıldığında yerel veriyi koruma.
- İzleme listeleri ve izleme durumları.
- Kişisel puanlar ve kullanıcı tercihleri.
- Favori oyuncular, gizleme ve ilgilenmiyorum sinyalleri.
- Room repository/DAO ve transaction kuralları.
- JSON yedekleme ve geri yükleme.
- Eski yedek biçimleriyle uyumluluk stratejisi.
- Çevrimdışı kullanım ve veri kurtarma senaryoları.

**Çıkış kriteri:** Profil ve kullanıcı verilerinin yeniden başlatma, profil değiştirme, yedek alma/geri yükleme ve hata senaryolarında bütünlüğünü koruduğunu gösteren testler.

### Aşama 3 — Ekran bazlı dikey dilimler

Bu aşama tek seferde bütün ekranları geliştirmez. Her ekran ayrı bir kapsam, dosya grubu, test paketi ve kullanıcı onayıyla tamamlanır.

**İlk dikey dilim: yalnızca Ana Sayfa**
- İlk çalışan arayüzde yalnızca Ana Sayfa gösterilir; henüz tamamlanmamış ekranlar ve boş sekmeler bulunmaz.
- Ana Sayfa'nın UI, ViewModel, UI state, domain/use case ve gerekli repository katmanları tamamlanır.
- Ana Sayfa'nın ihtiyaç duyduğu Room veri modeli/DAO/migration ve yerel kalıcılık tamamlanır.
- Ana Sayfa'nın ihtiyaç duyduğu Supabase profil ve kütüphane bulut akışları, offline kuyruk ve yeniden bağlanma senaryoları tamamlanır.
- Ana Sayfa'nın boş/yükleme/hata/offline durumları ve kullanıcı işlemleri test edilir.
- Yalnızca Ana Sayfa'nın çalışması için gerekli ortak kabuk ve bileşenler hazırlanır.

**Sonraki dikey dilimler (her biri ayrı ayrı planlanır ve tamamlanır):**
- Keşfet ve katalog.
- İçerik Detayı ve kütüphaneye ekleme.
- Kütüphanem ve izleme durumu/kişisel puan işlemleri.
- Arama ve filtreleme.
- Öneri V3 ve Zevkim.
- Diğer modüller (İlişki Keşfi, Seriler ve Evrenler, İşlem Merkezi, Profil/Ayarlar/Yedekleme).

Bir sonraki ekranın geliştirilmesi, önceki dilimin kabul ölçütleri ve testleri tamamlandıktan ve kullanıcı onayı alındıktan sonra başlar.

**Çıkış kriteri:** İlk dikey dilim olarak Ana Sayfa'nın kendi bağımlılıklarıyla uçtan uca, kalıcı ve offline çalışması; tamamlanmamış ekranlara bağımlı olmaması.

### Aşama 4 — TMDB entegrasyonu

- TMDB API istemcisi ve veri eşleme katmanı.
- Film ve dizi katalogları.
- Arama, detay ve sayfalama.
- Poster/görsel yükleme ve önbellekleme.
- Ağ hatası, hız sınırı ve eksik veri yönetimi.
- Çevrimdışı katalog davranışı.

**Çıkış kriteri:** API verilerinin yerel kullanıcı verisiyle karışmadan güvenilir biçimde sunulması ve ağ kesintilerinin uygulamayı bozmadığının test edilmesi.

### Aşama 5 — V3 kişiselleştirilmiş öneri algoritması

- İzleme ve kullanıcı etkileşimlerinden ilgi profili oluşturma.
- Olumlu ve olumsuz sinyallerin tutarlı işlenmesi.
- Zamanla değişen sinyal ağırlıkları.
- Oyuncu etkisi: izlenen yapımlarda tekrar eden oyuncuların daha güçlü sinyal üretmesi.
- Birlikte görülen oyuncuların başka yapımlardaki ortak etkisi.
- Yönetmen/yaratıcı etkisinin azaltılmış ağırlığı.
- Yapım şirketi puan bileşeninin kaldırılması ve ağırlığının diğer bileşenlere dağıtılması.
- Platform uygunluğu bileşeninin kullanılmaması.
- Aday havuzu, puanlama, çeşitlilik ve tekrarları önleme.
- Açıklanabilir skor ve algoritma testleri.

**Çıkış kriteri:** Sabit test veri kümelerinde beklenen sıralamayı üreten, negatif sinyalleri ve çakışan kullanıcı durumlarını doğru ele alan algoritma.

### Aşama 6 — Tasarım, kalite ve yayın hazırlığı

- Premium sinematik arayüzün uygulanması.
- Farklı ekran boyutları ve erişilebilirlik.
- Animasyon ve performans iyileştirmeleri.
- Bellek, pil, ağ ve veritabanı performans testleri.
- Veri kaybı, bozuk yedek ve yarıda kesilen işlem testleri.
- Gerçek Android cihazlarda kurulum, yükseltme ve yeniden başlatma testleri.
- Release imzası, APK/AAB üretimi ve son CI doğrulaması.

**Çıkış kriteri:** Kritik kullanıcı akışları gerçek cihazda doğrulanmış, test ve CI sonuçları başarılı, yayın paketi üretilebilir olmalı.

## Referans kaynakları

Aşağıdaki dallar ve çalışmalar inceleme için aday referanslardır; hiçbirinden otomatik veya toplu dosya aktarımı yapılmayacaktır.

| Kaynak | İncelenecek alan |
|---|---|
| `master` | Web ürün davranışı, TypeScript iş kuralları ve mevcut Capacitor Android kabuğu |
| `ANDROID_NATIVE` | Birincil Kotlin/Compose + Room native referansı; PR #71 açık |
| `android-v2` | React + Capacitor bridge + Room hibrit entegrasyon referansı |
| `feature/android-v2-stage3-integration` | Stage 3 Room upsert/delete/idempotency ve profil persistence; PR #75 açık |
| `cleanup/android-stale-template-files` | PR #74 ile ANDROID_NATIVE'e merge edilen üç dosyalık şablon temizliği |
| `uiux/premium-cinematic-layout-stage1` | React/CSS tasarım referansı; PR #68 açık ve mergeable değil |
| `remediation/full-project-remediation` | PR #65 ile master'a merge edilmiş web veri bütünlüğü, bulut ve yedekleme çalışmaları |
| `Android_final` | Aktif Kotlin/Compose uygulama kaynakları, Android yapılandırması, CI ve teknik belgeler; tek güncel uygulama/ilerleme kaynağı |
| `dependabot/*`, `freebuff/*` | Ürün mimarisi kaynağı olmayan bağımlılık/tarihsel dallar; yalnız benzersiz güncel içerik bulunursa ayrıca ele alınır |

Önemli açık çalışmalar:
- [PR #71 — Native Android migration](https://github.com/SiriusBrahim/Cinethos/pull/71)
- [PR #75 — Stage 3 persistence integration](https://github.com/SiriusBrahim/Cinethos/pull/75)

Bu PR'lar açık kalır ve kullanıcı açıkça onaylamadıkça merge edilmez.

## Çalışma ve onay protokolü

1. Her aşama öncesinde ajan yalnızca ilgili kapsamı ve mevcut durumu inceler.
2. Kod değişikliğinden önce yapılacak işler, etkilenecek dosyalar ve riskler raporlanır.
3. Kullanıcı onayı olmadan kodlama başlatılmaz.
4. Değişiklikler küçük ve denetlenebilir gruplar halinde yapılır.
5. İlgili testler, lint, build ve uygun CI kontrolleri çalıştırılır.
6. Sonuçlar; geçen/başarısız testler, bilinen riskler ve commit bilgisiyle raporlanır.
7. Kullanıcı onayı olmadan PR merge edilmez veya korunan dallar değiştirilmez.

## Şu anki durum

> Bu bölüm, aşağıdaki 12 Aralık tarihli notlardan ve ilk planlama varsayımlarından daha günceldir. Kaynak kodu artık mevcuttur; eski notlar tarihsel kayıt olarak korunmuştur.


- [x] `Android_final` dalı oluşturuldu.
- [x] Bu yol haritası GitHub'a eklendi.
- [x] Aşama 0 referans envanteri ve dokümantasyon tamamlandı; yalnızca kullanıcı mimari incelemesi/onayı veya düzeltme talebi bekleniyor. Staging, PoC, build ve gerçek ortam kanıtları A1/A2/yayın öncesi kapılarına ayrıldı.
- [x] Dosya düzeyinde uygulama haritası ayrı belge olarak oluşturuldu.
- [x] Supabase'in bulut altyapısı olarak profil + kütüphane senkronizasyonunda kullanılacağı ve geliştirme döneminde Free planla başlanacağı kararlaştırıldı.
- [x] Tek profil + Supabase veri/kimlik mimarisi, şema/RLS ve senkronizasyon çatışma kuralları teknik taslak olarak belgelendi; kullanıcı onayı ve staging doğrulaması açık.
- [ ] Mimari kararlar ve teknik taslak kullanıcı tarafından onaylanacak.
- [ ] Kodlama için ayrıca onay alınacak.

**Güncel çalışma durumu (29 Aralık 2026):** Android_final dalında native Compose arayüzü ve debug APK CI hattı vardır. Room, TMDB, Supabase, WorkManager ve test altyapısı henüz mevcut kaynak ağacında doğrulanmamıştır. Aşama 0/1/3/6 kısmen ilerlemektedir; Aşama 2/4/5 planlıdır.


### Aşama 0 devam notu — 12 Aralık 2026

- [x] Native Gradle/Android yapılandırmasının seçilmiş dosyaları salt okunur incelendi: Gradle wrapper, applicationId, SDK seviyeleri, Java/Kotlin hedefi, Compose, Room, DataStore, WorkManager ve manifest.
- [x] Room v2 entity/DAO davranışı tek profil gereksinimi açısından incelendi.
- [x] Native yedek uygulamasının çok profilli kayıtları kabul ettiği doğrulandı.
- [x] Supabase Kotlin istemcisi ve native Auth/profile/library/sync katmanının mevcut native Gradle dosyalarında bulunmadığı kaydedildi.
- [x] Bulgular [uygulama blueprint'ine](ANDROID_FINAL_APPLICATION_BLUEPRINT.md) ve [Aşama 0 teknik ekine](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md) işlendi.
- [x] TypeScript → Kotlin alan eşlemesi tamamlandı; fixture testleri kod/test aşamasında kaynak referanslardan üretilecek.
- [x] Tek profil DB invariant'ı tasarlandı; native Room/domain kodunda uygulanması A1/A2 kodlama işidir. Çok profilli yedek dönüşümü kapsam dışı.
- [x] Supabase hedef şema/RLS/CAS/pull cursor/outbox sözleşmesi taslak olarak belgelendi; CAS final SQL ve staging pgTAP doğrulaması açık.
- [x] Native Gradle/CI/applicationId/signing/upgrade dosya planı ve legacy data güvenlik kapıları belgelendi; release imza kanıtı ayrı açık madde.

**Tarihsel not — 12 Aralık 2026:** O inceleme turunda kod, Gradle dosyası, PR veya başka dal değiştirilmemişti; build/test ve fiziksel cihaz doğrulaması yapılmamıştı. Bu ifade 29 Aralık güncel kaynak durumunu anlatmaz.


### Aşama 0 devam notu — veri sözleşmesi incelemesi (12 Aralık 2026)

- [x] Web kanonik profil, tercih, kütüphane, favori oyuncu ve belge tipleri incelendi.
- [x] Native Room entity/codec alanlarıyla karşılaştırmalı eşleme hazırlandı.
- [x] Dizi bölüm ilerlemesinin sezon haritası, sırasız bölüm işaretleri ve zaman damgaları içerdiği belgelendi.
- [x] Puan temizleme, alan bazlı zaman damgaları ve tombstone semantiği kaydedildi.
- [x] v1–v4 yedek uyumluluğu incelendi. **Önceki çok profilli v4 profil seçimi önerisi**, kullanıcının sonraki kapsam kararıyla geçersiz kılındı; çok profilli özel dönüşüm akışı kapsam dışıdır.
- [x] TypeScript gerçek fixture'larından üretilecek Android parity test matrisi tanımlandı.
- [x] Bulgular blueprint'e ve [Aşama 0 teknik ekine](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md) işlendi.
- [x] TypeScript fixture'larının Android test kaynaklarına aktarılacağı belirlendi; gerçek dosya üretimi kod/test aşamasında.
- [x] Tek profil DB invariant'ı tasarlandı; native Room/domain uygulaması A1/A2 kodlama işidir. Legacy çok profilli v4 import dönüşümü kapsam dışı.
- [x] Supabase şeması, RLS, senkronizasyon ve tek profil hesap bağlama sözleşmesi taslak olarak belgelendi; staging testi ve kullanıcı onayı açık.
- [x] Native Gradle/CI/imza/upgrade planı belgelendi; release imza sertifikası ve gerçek upgrade kanıtı açık kaldı.

**Önemli:** `providers` tercih alanı veri uyumluluğu için saklanabilir; platform uygunluğu öneri puanına katılmayacaktır. Aşama 0 devam etmektedir; uygulama kodu veya test kodu değiştirilmedi.


### Aşama 0 devam notu — Supabase mevcut sistem denetimi (12 Aralık 2026)

- [x] Mevcut `supabase/schema.sql` ve web Auth/REST/sync/merge/record mapping kaynakları incelendi.
- [x] RLS sahiplik modeli, service-role anahtarının istemciden dışlanması ve tombstone yaklaşımı doğrulandı.
- [x] Global primary key ile kullanıcı kapsamlı kayıt kimliği arasındaki çakışma riski belgelendi.
- [x] Blind upsert nedeniyle revision yarış riski belgelendi.
- [x] Cihaz saati temelli tombstone sıralamasının riskleri belgelendi.
- [x] Tam tablo pull, sayfalama ve checkpoint eksikleri kaydedildi.
- [x] İlk hesap bağlama sözleşmesi tek profile indirildi. Önceki çok profilli hesap seçimi/önizlemesi önerisi geçersizdir; desteklenmeyen çok profilli durum güvenli biçimde reddedilir.
- [x] Android Keystore oturum koruması ve hesap silme güvenlik kontrolleri kaydedildi.
- [x] Bulgular [Blueprint](ANDROID_FINAL_APPLICATION_BLUEPRINT.md) ve [Aşama 0 teknik ekine](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md) işlendi.
- [x] Supabase native hedef şeması, composite key, revision CAS ve pagination/cursor için taslak SQL/migration planı hazırlandı.
- [x] RLS, cross-account same-ID ve concurrent revision yarış test matrisi tanımlandı; staging'de çalıştırılması açık.
- [x] Keystore tabanlı Auth session storage ve tek profil hesap bağlama taslağı belgelendi; SessionManager PoC açık.
- [x] Supabase Free plan genel kotaları ve offline-first hata politikası belgelendi; gerçek proje kullanım ölçümleri ve hacim tahmini hâlâ doğrulanacak.

**Tarihsel not — 12 Aralık 2026:** Bu inceleme sırasında mevcut web Supabase SQL'i değiştirilmemiş, canlı Supabase'e bağlanılmamış ve Android kodu/migration/test kodu yazılmamıştı. Bu, o tarihteki çalışma kapsamını anlatır.


### Aşama 0 devam notu — native Supabase hedef tasarımı (12 Aralık 2026)

- [x] Çok profilli bulut/yedek içe aktarma ve profil dönüşümü kapsam dışı olarak netleştirildi.
- [x] [Native Supabase veri/senkronizasyon taslağı](ANDROID_FINAL_SUPABASE_DATA_SYNC_DESIGN.md) oluşturuldu.
- [x] Composite user-scoped key, CAS revision yazma, tombstone, cursor/high-water pull, Room checkpoint ve outbox sözleşmesi belgelendi.
- [x] RLS, cross-account same-ID, concurrent write, pagination interruption ve logout test matrisi eklendi.
- [x] Supabase Kotlin v4 alpha/minSdk 26 koşulu mevcut minSdk 23 ile karşılaştırıldı; sürüm sabitleme ertelendi.
- [x] Mevcut web şemasından composite PK'ye güvenli upgrade/rollback migration planı hazırlandı.
- [x] CAS RPC güvenlik gereksinimleri ve pgTAP test matrisi tanımlandı; final SQL ve staging çalıştırması açık.
- [x] Room outbox entity/state machine ve checkpoint modeli için native veri katmanı tasarımı hazırlandı.
- [x] Keystore session storage ve supabase-kt/Ktor sürüm aday matrisi belgelendi; gerçek PoC açık.
- [x] CI, signing ve applicationId upgrade incelemesi belgelendi; production imza sertifikası kanıtı açık.

**Tarihsel not — 12 Aralık 2026:** Bu turda yalnızca dokümantasyon güncellenmişti; Supabase projesi ve Android kodu değiştirilmemişti.


### Aşama 0 devam notu

Ayrıntılı bulgular ve açık kabul maddeleri: [ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md](ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md).


### Aşama 0 devam notu — referans dosya ve release/upgrade denetimi (12 Aralık 2026)

- [x] ANDROID_NATIVE dalındaki android/app/build.gradle ve .github/workflows/android.yml salt okunur incelendi; dosyalar Android_final dalına kopyalanmadı.
- [x] Native referans applicationId=app.cinethos.mobile, minSdk=23, targetSdk=35, Java/Kotlin JVM 21 ve versionCode=GITHUB_RUN_NUMBER (yerel varsayılan 1) bulguları kaydedildi.
- [x] Native CI workflow'unun push dalları main, master, ANDROID_NATIVE; Android_final tetikleyici listesinde değil. Workflow contents: write izniyle yalnız güvenilir native branch push'larında test prerelease APK yayımlıyor.
- [x] GitHub Releases API'de bulunan 65 kaydın tamamı prerelease android-test-* ve master hedefli; bu envanterde production/stable release bulunmadı. Bu nedenle production imza sertifikası veya uygulama yükseltme uyumluluğu kanıtlanmış değil.
- [x] CI workflow'unda kalıcı test debug keystore secret'ları opsiyonel; secret yoksa ephemeral debug key kullanılıyor. Test APK imzası production signing anahtarı olarak kabul edilemez.
- [ ] Eski release imza sertifikası SHA-256 ve versionCode geçmişi güvenilir biçimde elde edilirse ayrıca doğrulanacak; yoksa upgrade yerine temiz kurulum/ayrı applicationId kararı kullanıcı onayına sunulacak.
- [ ] Android_final native kod tabanına dönüştürülürken CI dosyası kopyalanmayacak; Kotlin/Compose hedefi için en az yetkili, doğru branch filtreli workflow yeniden tasarlanacak.

Referans yolları: ANDROID_NATIVE:android/app/build.gradle; ANDROID_NATIVE:.github/workflows/android.yml; https://github.com/SiriusBrahim/Cinethos/blob/ANDROID_NATIVE/android/app/build.gradle; https://github.com/SiriusBrahim/Cinethos/blob/ANDROID_NATIVE/.github/workflows/android.yml; https://github.com/SiriusBrahim/Cinethos/releases.

Güvenlik sınırı: Bu incelemede cihazdan uygulama kaldırma, veriyi temizleme, yeniden kurulum veya kullanıcı verisi yazan upgrade deneyi yapılmadı. Gerçek cihaz testleri A0 kapanışı için zorunlu varsayılmayacak; güvenli ve kullanıcı onaylı kabul aşamasında ayrıca planlanacak.

### A0 kapanışa hazırlık — kapsam ayrımı

A0'ın amacı mevcut dalları salt okunur incelemek, mimariyi belgelemek ve kullanıcı onayına sunmaktır. Bu nedenle gerçek kod/CI/build, Supabase staging SQL, Auth adapter PoC ve cihaz doğrulamaları A0'ı yapay biçimde uzatan işler olarak tutulmayacak; ilgili uygulama aşamalarının ön koşullu kabul kapılarıdır.

A0 için kalan çıkış koşulu: kullanıcının güncel mimari karar kaydını ve teknik taslakları son kez inceleyip açık karar/onay vermesi veya düzeltme istemesi. A0 onayı, sonraki kodlama/refactor adımları için ayrıca kapsam ve etkilenecek dosyalar sunma kuralını kaldırmaz.

Sonraki aşamalara ertelenen doğrulamalar:
- A1: native Kotlin/Compose proje iskeleti kurulduktan sonra clean build, lint ve temel CI.
- A2: Supabase staging migration/CAS/pgTAP, SessionManager + Keystore PoC, API 23–25 uyumluluğu ve gerçek proje kota ölçümü.
- Yayın öncesi: gerçek kullanıcı hacmi/egress tahmini ve gerekiyorsa mevcut production imza sertifikası/versionCode geçmişinin doğrulanması.
- Cihazda uninstall, clear data, reinstall veya veri yazan upgrade deneyi A0 kapsamında yapılmaz.

## 2026-12-31 — Responsive UI kalite ilerlemesi

Son doğrulanan kaynak HEAD: [`98ed0c5b3bd21ec5d08125508f1411656c54805d`](https://github.com/SiriusBrahim/Cinethos/commit/98ed0c5b3bd21ec5d08125508f1411656c54805d).

- Sidebar menü alanının dikey kaydırılması, marka/profil alanının sabit tutulması ve dar ekran drawer genişliği CI ile doğrulandı. Son drawer doğrulaması: [run 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021), JVM + Compose UI başarılı.
- Library count/filter düzeni 520dp altında iki satırlı ve yatay kaydırılabilir yapıya geçirildi. [run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379), JVM + Compose UI başarılı; Native Home APK manuel workflow olduğu için atlandı.
- Bu doğrulamalar responsive sağlamlaştırmanın belirli bileşenlerini kapsar; tüm ekranlarda font scale, landscape, erişilebilirlik veya fiziksel cihaz kabulü tamamlanmış değildir.

**Güncel UI kalite sırası:** (1) 48×48dp dokunma hedefleri ve tipografi, (2) daraltılmış alt navigasyon keşfedilebilirliği, (3) tasarım sistemi/bileşen tutarlılığı, (4) reduced-motion uyumlu animasyonlar, (5) Light/Dark/OLED tema doğrulaması. Her paket ayrı kapsam, test matrisi ve başarılı CI sonrasında belge güncellemesiyle ilerletilir.


## 2026-12-31 — Touch target and typography verification

Validated HEAD: [`e8321d4b58497d04556647a1196ac604a7c70bea`](https://github.com/SiriusBrahim/Cinethos/commit/e8321d4b58497d04556647a1196ac604a7c70bea). CI [#396 / run 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) passed both JVM unit tests and Compose UI emulator tests; Native Home APK was skipped as a manual workflow.

The current UI-quality package adds 48dp minimum interactive bounds to audited Sidebar, Home, and Library controls, and raises the specified small-text declarations (Home 7sp→10sp; Detail/Profile 9sp→11sp). The Home genre test scrolls the outer LazyColumn to the target section before asserting the lazily composed chip's 48dp dimensions. Assertions were retained.

Local Gradle execution was unavailable in the working environment; source/diff/static checks were performed before push. This package does not complete the global responsive/accessibility acceptance: physical-device, TalkBack, large-font/landscape, collapsed-navigation discoverability, reduced-motion, and theme-matrix checks remain open. The next planned UI-quality package is collapsed bottom-navigation discoverability.


## 2026-12-31 — Collapsed bottom navigation discoverability verification

Validated source HEAD: [`92e60d9afd2ae9822fd89b346ad848a9eb2770b2`](https://github.com/SiriusBrahim/Cinethos/commit/92e60d9afd2ae9822fd89b346ad848a9eb2770b2). CI [#397 / run 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped as a manual workflow.

The compact bottom bar now shows the selected icon with an expand chevron in a 76dp pill bounded by available width, exposes an expand action with collapsed/expanded state descriptions, keeps the selected tab across collapse and expand, and follows the system reduced-motion preference. Four JVM metric tests and four Compose UI tests cover semantics, 48dp touch targets, selection retention and 280dp layout without overflow. Existing navigation tests were not weakened.

Pre-push local checks were available this time: `testDebugUnitTest` (23 tests, 0 failures), `compileDebugAndroidTestKotlin`, `lintDebug` and `git diff --check` all passed. Local emulator Compose UI execution was not possible (no KVM/emulator); the CI emulator job provides that evidence. Target inventory remains 162 entries with statuses H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%** progress.

This does not close the full UI acceptance matrix: physical-device hit testing, TalkBack, large-font/landscape coverage, reduced-motion behavior outside the bottom bar, and Light/Dark/OLED visual comparison remain open. Next planned UI-quality package: design system and component consistency.


## 2026-12-31 — Design system and component consistency verification

Validated source HEAD: `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`. [CI #398 / run 52873048340](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340) passed JVM unit tests and Compose UI emulator tests; Native Home APK was skipped because it is manually dispatched.

| Area | Change | Evidence | Status |
|---|---|---|---|
| Theme tokens | Expanded bottom navigation tab tints and capsule highlights use `LocalCinethosPalette` tokens across Light/Dark/OLED and all accent palettes | `BottomBarThemeColorTest` (2 JVM) in CI #398 | Passed |
| About light theme | `CinethosAboutTheme` selects light/dark Material scheme from the global palette and maps `surfaceVariant`/`outline` | Source review + CI compile | Passed |
| Typography floor | All 48 `10.sp` declarations across 12 files raised to the 11sp documented minimum; tight line heights adjusted | Source scan (0 remaining) + CI | Passed |
| Touch targets | Remaining compact actions in Explore, Taste, Settings, Operations, Home, About and Detail enforce at least 48×48dp | `TastePillTouchTargetTest` + CI emulator | Passed |
| Dialogs | Detail, Library, Taste, About, Settings and Operations dialogs share elevated surface, title/content colors and 18sp SemiBold titles | Source review + CI compile | Passed |
| Reduced motion | Primary auxiliary/universe transitions and Settings nested transitions use 0ms durations when reduced motion is enabled | `NavigationTransitionTest` (2 JVM) + CI | Passed |

Local pre-push checks succeeded: `testDebugUnitTest` (27 tests, 0 failures), `compileDebugAndroidTestKotlin`, `lintDebug`, `git diff --check`. Local emulator Compose UI execution was not possible without KVM; CI emulator job supplies evidence. Target inventory remains 162 entries with statuses H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%** progress.

This does not close the full UI acceptance matrix: shared typography scale adoption, remaining card radius outliers, theme-independent badge/placeholder colors, legacy preview palettes, reduced-motion for Home/Detail/Taste continuous animations, hardcoded Turkish accessibility strings, physical-device hit testing, TalkBack, large-font/landscape visuals, and Light/Dark/OLED comparison remain open. Next planned UI-quality package: theme visual validation and shared typography scale.


## 2026-12-31 — Comprehensive UI design system, motion and accessibility verification

Validated source HEAD: [`ce4d5c8610fab92fd7de36f0260a1acd3b353610`](https://github.com/SiriusBrahim/Cinethos/commit/ce4d5c8610fab92fd7de36f0260a1acd3b353610). [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) passed both JVM unit tests and Compose UI emulator tests; Native Home APK was skipped as a manual workflow.

This package closes the design-system debt recorded in the previous addendum: shared `CinethosTypography`, `CinethosShapes` and 4dp `CinethosSpacing` tokens are now in `CinethosTheme.kt`; Light/Dark/OLED palettes include `onAccent` and semantic match-category colors; OLED background remains true black. Legacy `CinethosColors` and `DetailColors` were removed, previews were moved to `CinethosTheme`, and fallback/category/Settings/Profile colors now derive from the active palette. Card radius outliers 13/14/15/17/18/22/30dp were replaced by shared shapes, while compact 4–10dp badges/glyphs and deliberate artwork/poster/preview swatch colors remain justified exceptions.

Reduced-motion handling now covers Home/Detail continuous and state animations, Operations transitions/export visibility, AppNavHost bottom-bar visibility and Taste feedback timing; existing BottomBar, navigation and About handling is preserved. User-visible accessibility labels moved to English default and Turkish `values-tr` resources with parameter formats. New JVM tests (`CinethosDesignSystemTest`, 5) and Compose UI tests (`DesignSystemUiTest`, 4) verify palette tiers, typography floor/order, shape/spacing scale, reduced-motion duration, TR/EN string parity, resource-backed labels, 48dp targets, narrow/large-font rendering and reduced-motion bottom bar behavior.

Local pre-push: `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` succeeded; 32 JVM tests passed; lint passed; `git diff --check` clean. Local emulator UI execution was not possible without KVM; CI supplied emulator evidence. Inventory remains 130 recursive tree records (84 blobs + 46 folders), target 162 entries, statuses H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%** progress. Physical-device/TalkBack/all-screen large-font/landscape/Light-Dark-OLED visual checks and target theme file splits remain open.


## 2027-01-01 — Post-audit integrated UI remediation verification

- **Starting / ending HEAD:** `284ba6a89e97ad8fadfda44c3b405c9e71c07191` → `fa953da707a510fde665f3ed50b98a157ea22f33` (`Android_final`).
- **CI:** [Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) — JVM unit tests = `success` (36 tests, 0 failures); Compose UI emulator tests = `success` (28 instrumentation tests); Native Home APK = `skipped` (manual workflow).
- Added shared responsive breakpoints/centering (`CinethosLayout.kt`), semantic typography/shape/spacing role aliases and Material typography bridge in `CinethosTheme.kt`, multi-column/adaptive layouts across Home, Collections, Library, Profile, Taste, Explore, Search, SeriesDetail, Detail, Settings, About, Operations and Auxiliary screens, 48dp/semantics updates, reduced-motion coverage for Home/Detail ambient effects, and localized `a11y_*` strings with format parity.
- Theme validation now includes a JVM contrast matrix for Light/Dark/OLED × 4 accent palettes at 4.5:1 for core text/accent/status colors; OLED true black is preserved. No screenshot comparison or physical-device/TalkBack check was done (no local KVM/emulator).
- Responsive Compose matrix covered: Home collections 320/360/393/412 × 1.0/1.3/1.5/2.0 + 600×800@1.5, 840×400@2.0, 840×800@1.0; Library 320/360/393/412 × 1.0/2.0 + 600×800@1.5 wide + 320×720@2.0 empty; Home/Detail 320×720@2.0, 360×720@1.0, 412×720@1.5, 840×400@2.0; Taste/Explore/Profile/SeriesDetail/Search/Settings/Operations 320×720@2.0, 393×720@1.0, 840×400@2.0; About 320×720@2.0, 412×720@1.3, 840×400@2.0.
- Local pre-push: `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` succeeded; 36 JVM tests; lint successful; `git diff --check` clean.
- Inventory: 134 recursive tree records (88 blobs + 46 folders); target inventory 162 entries unchanged, statuses H=117, M=39, G=2, K=0, T=4, E=0, X=0 and **9.10%** progress.
- Remaining: physical-device/TalkBack, screenshot-based Light/Dark/OLED visual comparison, full dialog/BottomSheet/keyboard matrix, standalone ReleaseNotes/Feedback/License subscreen matrix, divider subtle-contrast visual review and OEM checks.


Bu bölüm, nihai responsive/erişilebilirlik/görsel kabul paketinin yol haritası durumunu günceller.

## 2027-01-02 — Nihai responsive, erişilebilirlik ve görsel kabul paketi CI doğrulaması

- **Başlangıç / bitiş kod HEAD:** `dae058851f9fe05af148014a64431bf8271ea1b2` → `8ca5aacc3efa0316de60662a340aabdc5f4cb7ba` (`Android_final`). Ana paket kodu `67740a83` commit'iyle, CI/test/ölçüm ve görsel düzeltmeleri ise `f464b4f8`, `32100306`, `cd38a864`, `0faea50f`, `58d30593`, `43f6e0d5`, `3afdeeae`, `50d535e8` ve `8ca5aacc` commit'leriyle geldi. Bu belge güncellemesi kod değişikliği olmadan ayrı bir commit'tedir.
- **CI:** [Run 53222719520](https://github.com/SiriusBrahim/Cinethos/actions/runs/53222719520) (#410) — `Run JVM unit tests` = `success` (38 JVM testi, 8 dosya, 0 hata); `Run Compose UI tests on emulator` = `success` (34 enstrümantasyon testi, 10 test sınıfı + 1 ölçüm yardımcısı, 11 dosya, 0 hata); `Build native Home APK` = `skipped` (yalnız manuel `workflow_dispatch`; test başarısı sayılmaz).
- **CI artifact kanıtı:** `cinethos-theme-screenshots` (artifact 18435426108, 39 PNG: 13 ekran × Light/Dark/OLED) ve `cinethos-instrumentation-reports` (artifact 18434513198) aynı CI çalışmasında üretildi.
- **Gerçek ağaç ve envanter:** 140 recursive kayıt = 93 blob + 47 klasör; `android/app/src/main` 42 Kotlin, `src/test` 8 Kotlin, `src/androidTest` 11 Kotlin dosyası (10 test sınıfı + `LayoutAcceptance.kt`). Yeni dosyalar: `.github/scripts/run-android-instrumentation.sh`, `LayoutAcceptance.kt`, `LocalizationUiTest.kt`, `ScreenAcceptanceUiTest.kt`, `ThemeScreenshotTest.kt`; bunlar test/CI yardımcılarıdır, hedef envanter paydasına eklenmez. Hedef 162 girdi, durum dağılımı H=117, M=39, G=2, K=0, T=4, E=0, X=0 ve eşit ağırlıklı ilerleme **%9.10** olarak korunur (hedef dosya durumları bu pakette değişmedi).
- **Responsive matris (risk tabanlı, gerçek ölçüm):** Telefon genişlikleri 320/360/393/412dp, tablet 600/840dp; font ölçekleri 1.0/1.3/1.5/2.0; yatay 840×400dp dahil. `ResponsiveUiMatrixTest` (6 test) koleksiyon ekranlarını telefon genişliği × font ölçeği çaprazında; Library, Home/Detail, Taste/Explore/Profile/Series/Search/Settings/Operations ve About ekranlarını risk tabanlı seçilmiş konfigürasyonlarda (ör. 320×720/2.0, 393×720/1.0, 600×800/1.5, 840×400/2.0) ölçer. `ScreenAcceptanceUiTest` (4 test) yardımcı ekranlar + About alt ekranlarını (ReleaseNotes/Feedback/License/Terms/Privacy), Library kaldırma diyaloğu, Detail puanlama ve Taste eşleşme diyaloğunu ve Search/Feedback alanlarının 320×720dp + 2.0 fontta kullanılabilirliğini kapsar. Ölçüm yalnız kök görünürlüğüne bakmaz: `LayoutAcceptance.assertLayoutAcceptance` tüm bu ekranlarda tıklanabilir düğümlerin gerçek 48×48dp sınırlarını, yatay taşmayı (kaydırılabilir eksen hariç) ve metin kırpmasını gerçek satır uzanımları (`getLineRight/getLineLeft`, paragraf yüksekliği, `didExceedMaxLines`) ile denetler. BottomSheet, gerçek IME animasyonu ve tüm ekranların tüm genişlik × font çaprazı bu otomatik matrisin dışında olup açık kalan kabul maddeleridir.
- **48×48dp kapsamı:** Material `Button`/`TextButton` varsayılan 40dp yüksekliği, diyalog/aksiyon kullanımlarının tamamında (19 kullanım; OperationsCenter, SettingsFlow, CinethosScreenStates, Library, Detail, TasteComponents, AboutFlow, AboutSubscreens) `heightIn(min = 48.dp)` ile 48dp'ye çıkarıldı. Profil ayarları `IconButton`'ı da 40dp'den 48dp'ye çıkarıldı. Mevcut kompakt kontroller ve yeni eklenen kapsam ölçümü, test edilen ekran matrislerindeki tüm tıklanabilir düğümleri denetler; bu, her ekranın her durumunun fiziksel cihazda ayrı ayrı denetlendiği anlamına gelmez.
- **Erişilebilirlik ve yerelleştirme:** `DetailWatchState`, `LibraryWatchStatus`, `LibraryStatusFilter`, `SeriesEntryStatus`, `TasteMatchTier` başlığı, Search sıralama etiketleri, Library filtre başlıkları, Operations dışa aktarma etiketi ve Taste sıralama etiketi `labelRes()`/`titleRes()` + `@Composable localizedLabel()` üzerinden TR/EN kaynaklarına bağlandı. `values/strings.xml` ve `values-tr/strings.xml` dosyalarına 29 yeni anahtar eklendi (her iki dosyada 75 anahtar); JVM parite testi ve dinamik durum eşleme testleri (`dynamicAccessibilityLabelsMapToDistinctLocalizedResources`) ile `LocalizationUiTest.watchStateLabelsAndCombinedDescriptionFollowSelectedLanguage` bunu doğrular. Ortak alıntı sözcük `library_filter_format` "TR farklı olmalı" kontrolünden bilinçli olarak hariç tutulur. Dokunulan Kotlin dosyalarında kullanıcıya görünen erişilebilirlik/durum metinleri için sabit metin bırakılmadı; `rememberReducedMotion()` hareket azaltma davranışı testlerle korunur.
- **Spacing token kullanımı ve istisnalar:** `CinethosSpacing` token'ları 15 ana ekran dosyasında uygulandı; statik `primaryScreensUseCentralSpacingTokens` testi ana ekranlarda merkezi token kullanımını denetler. Tüm dp değerlerini 4'ün katına zorlamak yerine poster/backdrop gradyanları, dekoratif glyph/overlay boyutları, Canvas geometri oranları ve bileşene özel kompakt ölçüler bilinçli istisna olarak bırakıldı.
- **Görsel kanıt ve inceleme:** `ThemeScreenshotTest` 393×852dp, density 1, fontScale 1, reduced motion açık ve varsayılan İngilizce ile 13 ekranı (home, library, library_filtered, library_empty, taste, explore, profile, detail, series_detail, search, settings, operations, about) Light/Dark/OLED temalarında gerçek Compose render olarak üretir. 39 PNG indirildi; Home/Dark/OLED, Detail/Dark/OLED, Library, Taste, Series, About, Explore, Profile, Search, Settings ve Operations ekranları incelendi (görsel inceleme, aynı ekran içerikli önceki CI artifact 18434191358 üzerinden yapıldı; son çalıştırmada değişen tek ekran kodu Profile ayarları düğümüdür). İncelemede bulunan Home ve SeriesDetail hero kontrast sorunları, Taste tek kart genişliği ve Home hero'daki siyah radyal leke düzeltildi; son Home Light/Dark/OLED ve Library Light görüntüleri temiz doğrulandı. Bu görüntüler emülatör Compose test çıktısıdır; fiziksel cihaz görsel kabulü değildir.
- **Yerel ön kontroller:** `assembleDebug`, `testDebugUnitTest` (38 test, 0 hata), `compileDebugAndroidTestKotlin`, `lintDebug` ve `git diff --check` başarılı; yerel emülatör/KVM olmadığı için enstrümantasyon yalnız CI emülatöründe koştu.
- **Doğrulanmayan / açık kalanlar:** Fiziksel Android cihazda gerçek TalkBack oturumu, gerçek IME animasyonu, OEM klavye/geri tuşu davranışı ve cihaz üzerinde Light/Dark/OLED görsel kabulü yapılmadı. Otomatik emülatör testleri ve ekran görüntüleri bunların yerine geçmez. Hedef mimari dosya bölünmesi ve hedef envanterdeki diğer açık dosyalar bu paketin kapsamı dışındadır.
