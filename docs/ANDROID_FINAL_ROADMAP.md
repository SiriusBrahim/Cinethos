# Cinethos Android_final — Yol Haritası

**Durum:** Planlama  
**Dal:** `Android_final`  
**Depo:** `SiriusBrahim/Cinethos`  
**Başlangıç noktası:** `master`

Bu belge Android_final geliştirmesinin ana yol haritasıdır. Bu dal, mevcut geliştirme dallarını koruyarak bağımsız ve kontrollü bir yeniden inşa çalışması yürütmek için açılmıştır.

> **Önemli:** Bu yol haritasının GitHub'a eklenmesi kodlama veya mimari uygulama başlangıcı anlamına gelmez. Aşama 0 tamamlanıp mimari kararlar onaylanana kadar uygulama kodunda değişiklik yapılmayacaktır.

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

- Mevcut dalları, açık PR'ları ve önemli commit'leri inceleme.
- Referans alınabilecek dosya ve modüllerin envanterini çıkarma.
- Çalışan özellikleri, bilinen hataları ve teknik riskleri belgeleme.
- Dosyaları üç sınıfa ayırma:
  1. Doğrudan kullanılabilir.
  2. Mantığı korunarak iyileştirilip yeniden uygulanmalı.
  3. Yeni projeye taşınmamalı.
- Android uygulamasının hedef mimarisini ve başlangıç referans dalını kesinleştirme.
- Veri modeli, modül sınırları, test stratejisi ve aşama kabul kriterlerini yazılı hale getirme.

**Çıkış kriteri:** Referans envanteri, mimari karar kaydı ve ayrıntılı teknik taslak kullanıcı tarafından onaylanmış olmalı.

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
| `master` | Mevcut uygulama, iş kuralları ve genel proje yapısı |
| `ANDROID_NATIVE` | Yerel Android/Compose altyapısı |
| `android-v2` | Android entegrasyonu ve önceki geliştirme deneyimi |
| `feature/android-v2-stage3-integration` | Room, profil ve kalıcılık entegrasyonu |
| `uiux/premium-cinematic-layout-stage1` | Görsel tasarım ve kullanıcı deneyimi |
| `remediation/full-project-remediation` | Teknik borç, güvenlik ve veri bütünlüğü bulguları |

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

- [x] `Android_final` dalı oluşturuldu.
- [x] Bu yol haritası GitHub'a eklendi.
- [ ] Aşama 0 referans envanteri tamamlanacak.
- [x] Dosya düzeyinde uygulama haritası ayrı belge olarak oluşturuldu.
- [x] Supabase'in bulut altyapısı olarak profil + kütüphane senkronizasyonunda kullanılacağı ve geliştirme döneminde Free planla başlanacağı kararlaştırıldı.
- [ ] Tek profil + Supabase veri/kimlik mimarisi, şema/RLS ve senkronizasyon çatışma kuralları teknik olarak kesinleştirilecek.
- [ ] Mimari kararlar ve teknik taslak kullanıcı tarafından onaylanacak.
- [ ] Kodlama için ayrıca onay alınacak.

**Mevcut çalışma durumu: Yalnızca planlama. Henüz uygulama kodu değiştirilmedi.**
