# Cinethos — Android Görsel Tasarım ve Ekran Uygulama Referansı

**Durum:** Ana görsel referans  
**Hedef dal:** `Android_final`  
**Platform:** Native Android — Kotlin, Jetpack Compose, Material 3  
**Kaynak tasarım:** Kullanıcının sağladığı `Uygulama tasarımı.pdf` (17 sayfa)

Bu belge, PDF'deki ekranların tamamını uygulama geliştirme ve görsel kalite kontrol sürecine bağlar. PDF ana görsel kaynaktır; bu belge ekran sözleşmelerini, ortak tasarım kurallarını, uygulama sırasını ve karşılaştırma yöntemini tanımlar.

> **Kaynak dosya notu:** Orijinal PDF, konuşma dosyası olarak erişilebilir durumdadır. Bu Markdown belgesi PDF'nin yerine geçmez ve PDF sayfa görsellerini yeniden üretmez. Kaynak dosyanın kendisi Git deposuna ikili dosya olarak eklenmiş sayılmaz.

---

## 1. Tasarım kaynağı ve karar önceliği

### 1.1 Görsel kaynak

| PDF sayfası | Kaynak ekran |
|---:|---|
| 1 | Uygulama ikonu ve uygulama marka logosu |
| 2 | Sol sidebar |
| 3 | Ana Sayfa |
| 4 | Keşfet |
| 5 | Ara |
| 6 | Kütüphane |
| 7 | Profilim |
| 8 | İçerik detay |
| 9 | Oyuncu detay |
| 10 | Oyuncu detay puanlama bottom sheet |
| 11 | Zevkim |
| 12 | Seriler ve Evrenler |
| 13 | İzleme istatistikleri |
| 14 | İşlem merkezi |
| 15 | Yedekleme ve Veri Senkronizasyonu |
| 16 | Ayarlar |
| 17 | Hakkında |

### 1.2 Çelişki ve karar önceliği

PDF görsel hedefi tanımlar. Kullanıcının daha sonra açıkça verdiği ürün kararları, PDF'deki ayrıntılarla çelişiyorsa geçerlidir. Şu iki fark özellikle kayıt altındadır:

- **Alt navigasyon:** PDF sayfalarında ikonların altında sayfa adları görünür. Sonraki açık kullanıcı kararıyla Android uygulamasının alt navigasyonu etiketsiz, ikon odaklı ve minimal olacaktır. PDF burada yerleşim/estetik referansıdır; etiketler uygulanmayacaktır.
- **Sidebar:** PDF sayfa 2'de menü satırlarında ikonlar vardır. Sonraki açık kullanıcı kararıyla Cinethos sidebar menü satırlarında ikon kullanılmayacaktır. Sidebar yalnızca ikincil/yardımcı işlevleri barındıracaktır; ana beş navigasyon hedefini tekrarlamayacaktır. Menü sıralaması daha sonra kesinleştirilecektir.

Marka görselinde son açık karar: kullanıcının sağladığı orijinal amblem ve logo dosyaları kullanılmalı; yaklaşık yeniden çizim veya tek renkli path ile sadeleştirme yapılmamalıdır.

---

## 2. Marka kimliği ve uygulama kabuğu

### 2.1 Marka varlıkları — PDF sayfa 1

PDF'de iki farklı marka varlığı bulunur ve kullanım amaçları ayrıdır:

1. **Uygulama ikonu:** Kare/koyu zemin üzerinde tek başına mor sinema diyaframı/C amblemi. Launcher ikonu için kullanılır.
2. **Uygulama marka logosu:** Mor, hacimli/ışıklı C amblemi ve altında beyaz “Cinethos” yazısı. Açılış, marka sunumu ve uygun tanıtım yüzeyleri için kullanılır.

Uygulama içindeki sayfa üst çubuğunda PDF sayfa 3–7 ve 11–12'de görülen yatay kilit tercih edilir: solda amblem, yanında beyaz Cinethos yazısı. Bu yatay kilit, sayfa 1'deki dikey marka kompozisyonuyla karıştırılmamalıdır.

**Varlık kalite kuralları**
- Orijinal yüksek kaliteli kaynak görselden türetilen raster varlıklar kullanılmalıdır.
- Amblem elle yeniden çizilmemeli; detaylar, iç diyafram geometrisi, ışık/gölge ve mor ton geçişleri korunmalıdır.
- Tek renkli vektör path, orijinal logonun yerine geçemez.
- Launcher ikonu için yalnız amblem kullanılmalı; yazı eklenmemelidir.
- Android adaptive icon güvenli alanı ve farklı launcher maskeleri dikkate alınmalıdır.
- Kaynak çözünürlük korunmalı; küçültme yalnızca hedef yoğunluk/ölçü için yapılmalıdır.
- Şeffaflık, arka plan ve kırpma orijinal varlığın görünümüne göre belirlenmelidir. Otomatik yeniden çizim veya yapay keskinleştirme uygulanmamalıdır.

**Kaynak varlıkların durumu:** PDF'de görsel örnekler vardır; ancak bunlar ayrı, kayıpsız PNG/WebP kaynak dosyaları olarak henüz teslim edilmiş kabul edilmez. Orijinal yüksek kaliteli logo dosyası elde olduğunda gerçek raster varlıklar projeye eklenmeli ve mevcut yaklaşık çizimler kaldırılmalıdır.

### 2.2 Ortak sayfa üst çubuğu

PDF sayfa 3–7 ve 11–12'deki ana uygulama ekranlarında:
- Sol tarafta küçük menü düğmesi.
- Yanında yatay Cinethos amblemi + yazı kilidi.
- Sayfa ihtiyacına göre sağ tarafta arama, bildirim, filtre, daha fazla veya ayarlar eylemi.
- Üst çubuk koyu lacivert/siyaha yakın yüzey üzerinde; içerikten ince ayırıcıyla ayrılır.
- Sayfa kaydırılırken üst çubuk sabit kalır.
- Sayfa değişirken ortak uygulama kabuğu yeniden kullanılmalı; her ekranda farklı bir marka başlığı türetilmemelidir.

İşlem merkezi, yedekleme, ayarlar ve hakkında gibi ikincil/tercih ekranları PDF sayfa 14–17'de geri oku + başlık + sağda amblem yaklaşımını kullanır. Bunlar ana sayfa üst çubuğundan farklı bir alt sayfa başlığıdır.

### 2.3 Alt navigasyon

PDF sayfa 3–7 ve 11–12'de ekranın altına yakın, geniş, kapsül biçimli, yarı saydam/koyu bir navigasyon yüzeyi görünür:
- Beş hedef: Ana Sayfa, Keşfet, Ara, Kütüphane, Profil.
- Eşit dağıtılmış hedefler, belirgin ve kolay dokunulabilir ikonlar.
- Seçili hedef mor vurguyla ayrışır.
- Kapsülün köşeleri tam yuvarlatılmıştır; ince kenarlık ve hafif derinlik hissi vardır.
- İçerik kaydırılırken sabit kalır ve içerik, alt barın altında kaybolmayacak şekilde inset/padding alır.

**Uygulama kararı:** Daha sonraki kullanıcı talimatı doğrultusunda sayfa adları kaldırılır. Etiketsiz ikon navigasyonu uygulanır. Aktif hedefin ikonu diğerlerinden daha belirgin olabilir; boyut/konum animasyonu kısa, yumuşak ve dikkat dağıtmayan bir spring animasyonuyla yapılır. Animasyon erişilebilirlik hareket azaltma tercihine saygı göstermelidir.

### 2.4 Sidebar — PDF sayfa 2

PDF'deki panel soldan açılır, uygulama içeriğinin üzerinde görünür ve ekranın büyük bölümünü kaplar. Tasarım öğeleri:
- Üstte Cinethos marka kilidi.
- Profil özeti kartı: avatar, kullanıcı adı, kısa profil açıklaması, seviye ve izlenen içerik sayısı.
- Ana yardımcı menü grubu: Zevkim, İlişki Keşfi, Seriler ve Evrenler, İzleme İstatistikleri, İşlem Merkezi.
- Alt grup: Yedekleme, Ayarlar, Hakkında.
- Bölümler arasında ince ayırıcı.
- Alt kısımda uygulama sürüm bilgisi.

**Uygulama kararı:** Sidebar satırlarında ikon kullanılmayacaktır. Menü satırları metin tabanlı ve minimal olacaktır. Profil kartı ve bölüm ayrımları PDF'den görsel referans alabilir. Sidebar ana alt navigasyon hedeflerini (Ana Sayfa, Keşfet, Ara, Kütüphane, Profil) tekrar etmez. Menü sırası nihai değildir; kullanıcıyla daha sonra kararlaştırılacaktır.

---

## 3. Görsel dil ve ortak bileşenler

### 3.1 Renk yönü

PDF'nin genel görünümü koyu sinematik yüzeyler, lacivert/siyaha yakın arka planlar ve mor/lavanta vurgudur. Android tasarım sistemi token'ları:

| Token | Hex | Kullanım |
|---|---|---|
| Background | `#090B10` | Ana ekran arka planı |
| BackgroundElevated | `#111620` | Üst bar, drawer ve yükseltilmiş yüzeyler |
| Surface | `#191F2B` | Kartlar ve paneller |
| SurfaceRaised | `#202735` | İkincil/yükseltilmiş kartlar |
| Accent | `#B8A0FF` | Ana mor vurgu, seçili durumlar, birincil eylemler |
| AccentMuted | `#8C7BCE` | İkincil mor vurgu |
| TextPrimary | `#F4F3F8` | Ana metin |
| TextSecondary | `#9298A8` | İkincil metin |
| Divider | `#282E3A` | Ayırıcı ve ince kenarlık |

Renkler gerçek ekran görüntüsüyle karşılaştırılır; yalnızca hex değerine bakarak kontrast/ton eşleşmesi varsayılmaz. Görseldeki poster/backdrop renkleri içerik varlığıdır, uygulama token'ı değildir.

### 3.2 Tipografi

Önerilen tipografi hiyerarşisi:
- Display: 32sp, Bold
- Headline: 26sp, Bold
- Title Large: 22sp, SemiBold
- Title Medium: 18sp, SemiBold
- Body Large: 16sp
- Body Medium: 14sp
- Label Large: 14sp
- Label Medium: 12sp
- Caption: 11sp

Başlıklar açık ve güçlü; ikincil açıklamalar daha düşük kontrastlıdır. Türkçe karakterler, satır kırılması ve dar ekran davranışı gerçek cihazda test edilmelidir.

### 3.3 Boşluk, ölçü ve yüzey

- Temel spacing ölçeği 4dp: 4, 8, 12, 16, 20, 24, 32, 40, 48dp.
- Genel yatay ekran kenar boşluğu 20dp; dar ekranlarda 16dp.
- Kart iç boşluğu 12–16dp.
- Radius ölçeği: 8, 12, 16, 20, 24dp ve pill.
- Kartlar koyu yüzey, ince sınır ve kontrollü gölge kullanır.
- Yatay poster şeritleri ve içerik ızgaraları tutarlı poster oranı ve metin hiyerarşisi kullanır.
- Görsellerin kırpma davranışı poster/backdrop/avatar türüne göre ayrı belirlenir.

### 3.4 Ortak Compose bileşenleri

Uygulama ekranları mümkün olduğunca şu ortak bileşenlerden kurulmalıdır:
- `ScreenScaffold`: sistem inset'leri, sabit üst/alt kabuk ve kaydırılabilir içerik alanı.
- `TopBar`: menü/geri, marka kilidi veya sayfa başlığı ve sağ eylemler.
- `BottomNavigationCapsule`: beş ana hedef, seçili durum ve animasyon.
- `MinimalDrawer`: profil özeti ve ikincil işlev bağlantıları.
- `SectionHeader`: bölüm başlığı ve isteğe bağlı “Tümünü Gör”.
- `PosterCard`: poster, puan/rozet, başlık ve metadata.
- `MetadataRow`: yıl, tür, süre, puan gibi ikincil bilgiler.
- `PrimaryButton` / `SecondaryButton`.
- `FilterChip`.
- `EmptyState`: boş, yükleniyor ve hata durumları için.

---

## 4. Ekran sözleşmeleri — 17 sayfanın tamamı

### 4.1 Sayfa 1 — Uygulama ikonu ve marka logosu

**İkon:** Koyu kare zemin, ortalanmış mor diyafram/C amblemi. Yazı yok.  
**Marka logosu:** Mor detaylı C amblemi ve beyaz Cinethos yazısı dikey kompozisyonda.  
**Kabul ölçütü:** Uygulama simgesi marka logosuyla karıştırılmamalı; ikon küçük launcher boyutlarında tanınabilir kalmalı; uygulama içi marka görseli orijinal kaynakla aynı ayrıntı ve renk geçişlerini korumalı.

### 4.2 Sayfa 2 — Sol sidebar

Profil özeti, menü grupları ve alt bağlantılar. Panel soldan açılır. PDF görselinde satır ikonları bulunur ancak güncel uygulama kararı gereği ikonlar kullanılmaz.  
**Kabul ölçütü:** Menü, alt navigasyondaki beş ana hedefi tekrar etmez; metinler okunaklıdır; panel açıkken arka plan scrim ile ayrışır; kapatma/geri davranışı tutarlıdır.

### 4.3 Sayfa 3 — Ana Sayfa

- Üstte yatay Cinethos marka kilidi ve sol menü düğmesi.
- Geniş sinematik backdrop üzerinde öne çıkan yapım.
- Backdrop üzerinde okunabilirlik için koyu gradient/scrim.
- Öne çıkan içeriğin başlığı, yıl/tür/puan metadata'sı ve belirgin detay eylemi.
- “Sana Özel” yatay poster şeridi.
- “İzlemeye Devam Et” ilerleme kartları.
- Sabit alt navigasyon.

**Kabul ölçütü:** Hero alanı içerik odağını kaybetmez; posterler doğru oranda görünür; alt bar içerik üstüne taşsa da son satırlar erişilebilir kalır.

### 4.4 Sayfa 4 — Keşfet

- Sayfa başlığı “Keşfet”.
- Üst filtreleri: Tümü, Filmler, Diziler, Atmosfer ve tasarımda gösterilen diğer filtreler.
- Kategori kartları iki sütunlu görsel yüzeyler olarak düzenlenir.
- Haftanın Seçkisi yatay poster kartlarıyla gösterilir.
- Ortak üst/alt navigasyon korunur.

**Kabul ölçütü:** Filtrelerin seçili durumu belirgin; kategori görseli ve metni kontrastlı; yatay listeler dikey kaydırmayı engellemez.

### 4.5 Sayfa 5 — Ara

- Üstte arama alanı; arama simgesi, sorgu ve temizleme eylemi.
- İçerik türü filtreleri: Tümü, Filmler, Diziler, Kişiler, Listeler.
- Sonuç sayısı ve filtreleme/sıralama eylemi.
- Üç sütunlu poster ızgarası (ekran genişliğine göre uyarlanabilir).
- Sabit alt navigasyon.

**Kabul ölçütü:** Klavye açıldığında arama alanı ve sonuçlar kullanılabilir kalır; sonuç kartları taşma yapmaz; boş/yükleniyor/hata durumları tanımlıdır.

### 4.6 Sayfa 6 — Kütüphane

- Sayfa başlığı ve toplam yapım sayısı.
- Durum sekmeleri: İzleyeceklerim, İzliyorum, İzlediklerim, Listeler.
- Alt tür filtreleri: Tümü, Filmler, Diziler.
- Poster ızgarası.
- Üst sağda filtre ve daha fazla eylemleri.
- Sabit alt navigasyon.

**Kabul ölçütü:** Durum sekmesi ve tür filtresi birbirinden ayrı çalışır; boş kütüphane ve filtre sonucu yok durumları bulunur.

### 4.7 Sayfa 7 — Profilim

- Profil fotoğrafı, kullanıcı adı ve kısa kişisel sinema açıklaması.
- Üç özet metrik kartı: izlenen, süre, ortalama puan.
- Favori yapımlar yatay şeridi.
- Son incelemeler ve günlük kartları.
- Sağ üstte ayarlar eylemi ve sabit alt navigasyon.

**Kabul ölçütü:** Kişisel metrikler görsel olarak dengeli; uzun kullanıcı adı ve açıklama taşma yapmaz; günlük girdileri okunaklıdır.

### 4.8 Sayfa 8 — İçerik detay

- Büyük backdrop/hero görseli.
- Üstte geri, marka, paylaş ve kaydet eylemleri.
- Poster ve içerik başlığı/metadata alanı.
- Puan, tür etiketleri ve içerik bilgisi.
- Eylem satırı: İzledim, İzleme Listesi, Puanla, Listeye Ekle.
- Özet açıklaması.
- Oyuncu kadrosu yatay listesi ve “Tümünü Gör”.
- Benzer yapımlar yatay poster şeridi.
- Tasarım örneğinde alt navigasyon görünür; gerçek Compose davranışı blueprint ile birlikte belirlenir.

**Kabul ölçütü:** Hero ile detay bilgisi arasında net hiyerarşi; eylemler erişilebilir; içerik uzun olduğunda sayfa kaydırılır; görseller doğru kırpılır.

### 4.9 Sayfa 9 — Oyuncu detay

- Backdrop üzerinde kişi görseli ve üst eylemler.
- Portre kartı, kişi adı, doğum tarihi/konum gibi metadata ve rol etiketi.
- Oyuncu hayranlığı/puan özeti kartı.
- Puan ver eylemi.
- Hakkında metni.
- Filmler/Diziler sekmeleri ve filmografi posterleri.
- Alt navigasyon.

**Kabul ölçütü:** Portre ve backdrop aynı kişiye aittir; biyografi taşma yapmaz; filmografi sekmeleri seçili durumu doğru gösterir.

### 4.10 Sayfa 10 — Oyuncu puanlama bottom sheet

- Alt sayfada sürükleme tutamacı ve kapatma eylemi.
- Oyuncu avatarı, adı ve izlenen yapım sayısı.
- Büyük sayısal puan ve yıldız ölçeği.
- Hızlı etiketler.
- Kişisel not alanı.
- Kaydet eylemi.

**Kabul ölçütü:** Klavye açıldığında not alanı ve kaydet düğmesi erişilebilir; puan değeri ve yıldız gösterimi senkron; sheet kapatma/geri davranışı tutarlı.

### 4.11 Sayfa 11 — Zevkim

- Başlık ve “Kişisel Sinema Zevki Analizi” alt başlığı.
- Tür dağılımı kartı: etiket, yatay ilerleme çubuğu ve yüzde.
- İlgi Haritası kartı: düğüm/bağlantı görselleştirmesi ve konu etiketleri.
- Zevkine Göre Önerilenler yatay kartları; uyum yüzdesi ve poster.
- Sabit alt navigasyon.

**Kabul ölçütü:** Grafik etiketleri okunur; yüzde ve çubuk değerleri tutarlı; öneri uyum yüzdesi gerçek algoritma çıktısı olmadan örnek veri diye sunulmalıdır.

### 4.12 Sayfa 12 — Seriler ve Evrenler

- Başlık ve kısa açıklama.
- Her evren için geniş görsel kartı.
- Evren adı, tamamlanan/toplam yapım sayısı ve yüzde.
- İlerleme çubuğu.
- Kart üzerinde evrene ait küçük posterler ve tür etiketleri.
- Sabit alt navigasyon.

**Kabul ölçütü:** Kart görseli metinleri bastırmaz; ilerleme yüzdesi ve sayaç aynı kaynaktan türetilir; tamamlanma durumu görsel olarak ayrışır.

### 4.13 Sayfa 13 — İzleme istatistikleri

- Başlık ve dönem açıklaması.
- Dört metrik kartı: toplam yapım, izleme süresi, ortalama puan, en uzun seri.
- Aylık izleme grafiği.
- En çok izlenen yönetmenler listesi ve ilgili posterler.
- Devamında diğer istatistik bölümleri için dikey kaydırma.
- Sabit alt navigasyon.

**Kabul ölçütü:** Grafik erişilebilir metin özeti de sunar; değerler ve etiketler çakışmaz; dönem seçimi varsa tüm metrikler aynı döneme göre hesaplanır.

### 4.14 Sayfa 14 — İşlem merkezi

- İkincil sayfa üst çubuğu: geri oku, “İşlem Merkezi” başlığı ve sağda amblem.
- Devam eden senkronizasyon/aktarım işlemleri.
- İşlem kartında ikon alanı, işlem adı, ayrıntı, ilerleme çubuğu ve duraklatma eylemi.
- Tamamlanan işlemler listesi ve temizleme eylemi.
- Alt açıklama: işlemlerin arka planda devam etmesi.

**Kabul ölçütü:** İlerleme yalnız gerçek iş durumundan gösterilir; başarısız/iptal edildi/bekliyor/tamamlandı durumları ayırt edilir; duraklatma eylemi yalnız destekleniyorsa gösterilir.

### 4.15 Sayfa 15 — Yedekleme ve Veri Senkronizasyonu

- İkincil sayfa üst çubuğu.
- Bulut senkronizasyon durumu ve son yedekleme özeti.
- Şimdi Senkronize Et birincil eylemi.
- Otomatik bulut yedekleme anahtarı.
- Yalnızca Wi-Fi üzerinden seçeneği.
- Yedekleme sıklığı.
- Yerel arşiv/aktarım grubu: JSON/CSV dışa aktar, yedekten geri yükle, Letterboxd verisi içe aktar.
- Güvenlik/veri koruma açıklaması.

**Kabul ölçütü:** Senkronizasyon durumu çevrimdışı/oturum yok/hata/çakışma durumlarını doğru ifade eder; yıkıcı geri yükleme ve içe aktarma işlemleri onay ister; Free plan kotaları ve gerçek backend kabiliyetleri tasarım metninden bağımsız doğrulanır.

### 4.16 Sayfa 16 — Ayarlar

- İkincil sayfa üst çubuğu.
- Hesap grubu: profil bilgileri, güvenlik/şifre, bağlı hesaplar.
- Görünüm ve deneyim: koyu tema, poster kalitesi, dil seçimi.
- Bildirimler: bölüm hatırlatıcıları, öneri güncellemeleri, haftalık zevk özeti.
- Veri ve gizlilik: arşivi dışa aktar, önbelleği temizle, gizlilik politikası.
- Alt sürüm bilgisi.

**Kabul ölçütü:** Her ayar gerçek bir durumu yansıtır; toggle değişiklikleri kalıcıdır; hassas veya veri kaybettiren işlemler açıklama ve onay gerektirir.

### 4.17 Sayfa 17 — Hakkında

- İkincil sayfa üst çubuğu.
- Marka ikonu, Cinethos adı, sürüm/build etiketi ve kısa ürün açıklaması.
- Geliştirici/tasarım ekibi.
- Veri kaynağı ve katalog.
- Açık kaynak lisansları.
- Güncellemeleri denetle.
- Kullanım koşulları, gizlilik politikası ve geri bildirim.
- Telif/yıl satırı.

**Kabul ölçütü:** Sürüm/build gerçek uygulama metadata'sından gelir; veri kaynağı yalnız gerçekten kullanılan servisleri listeler; lisanslar gerçek bağımlılıklarla eşleşir.

---

## 5. Teknik uygulama ilkeleri

- Uygulama tamamen native Android olmalıdır: Kotlin + Jetpack Compose + Material 3.
- Hibrit, WebView, HTML, Capacitor veya React runtime kullanılmaz.
- Ortak üst bar ve alt navigasyon tek uygulama kabuğunda tutulur.
- Sayfa gövdesi dikey kaydırılır; üst/alt navigasyon sabit kalır.
- Kaydırılabilir içerik sistem barları ve sabit navigasyon için doğru window insets/padding alır.
- Ekran durumları loading, content, empty ve error olarak ele alınır.
- İçerik görselleri TMDB benzeri katalog servisinden geldiğinde poster/backdrop oranları ve placeholder/failure halleri tanımlanır.
- PDF'deki örnek film, oyuncu, kullanıcı, puan, tarih, sayı ve işlem kayıtları yalnızca tasarım yer tutucusudur; gerçek veri olarak kodlanmamalıdır.
- Tasarımda gösterilen özellikler, blueprint/roadmap ve mevcut backend kabiliyetleriyle doğrulanmadan çalışırmış gibi sunulmamalıdır.
- Tek yerel profil, local-first veri ve Supabase senkronizasyonu gibi mimari kararlar uygulama blueprint'ine tabidir; görsel referans bunları değiştirmez.

---

## 6. Geliştirme sırası ve kapsam kontrolü

Ekranlar dikey dilimler halinde uygulanır. Her aşamada yalnızca o aşamanın ekranı ve çalışması için gereken ortak bileşenler geliştirilir.

Önerilen ekran sırası:
1. Uygulama kabuğu ve marka varlıkları
2. Ana Sayfa
3. Keşfet
4. İçerik detay
5. Kütüphane
6. Ara
7. Profilim
8. Zevkim
9. Oyuncu detay ve puanlama
10. Seriler ve Evrenler
11. İzleme istatistikleri
12. İşlem merkezi
13. Yedekleme ve Veri Senkronizasyonu
14. Ayarlar
15. Hakkında
16. Sidebar'ın nihai menü sıralaması ve son görsel ince ayarı

Bu sıra roadmap ile birlikte güncellenebilir. Henüz sırası gelmeyen ekranların tam işlevleri erken uygulanmaz.

---

## 7. Görsel karşılaştırma ve kabul protokolü

Her ekran için aşağıdaki döngü uygulanır:

1. İlgili PDF sayfası açılır ve hedef ekran belirlenir.
2. Android cihaz/emülatör çözünürlüğü, yoğunluğu ve sistem gezinme biçimi kaydedilir.
3. Uygulama ekran görüntüsü alınır.
4. İki görüntü mümkün olduğunca aynı oran ve ölçekte yan yana karşılaştırılır.
5. Aşağıdaki kontrol listesi uygulanır:
   - Ana yerleşim ve hiyerarşi
   - Üst bar/alt bar konumu ve sabitliği
   - Kenar boşlukları ve bileşen aralıkları
   - Kart ölçüleri, radius, border ve gölge
   - Renkler ve kontrast
   - Tipografi, satır yüksekliği ve kırpılma
   - Poster, backdrop, avatar ve logo kalitesi/kırpımı
   - İkon boyutu, hizası ve seçili durum
   - Kaydırma, klavye, bottom sheet ve sistem inset davranışları
   - Loading, empty, error ve uzun içerik durumları
6. Farklar önem derecesiyle kaydedilir:
   - **P0:** İşlevi, erişilebilirliği veya kullanılabilirliği bozan fark.
   - **P1:** Belirgin yerleşim, ölçü veya görsel kimlik farkı.
   - **P2:** İnce görsel ayrıntı ve polish farkı.
7. P0 ve P1 farkları kapatılmadan ekran tamamlandı sayılmaz. P2 farkları bilinen sapma olarak kaydedilebilir.
8. Kullanıcı ekranı onayladığında ilgili aşama tamamlanır; sonraki ekrana geçilir.

### Ekran kabul kaydı şablonu

| Alan | Kayıt |
|---|---|
| Ekran / PDF sayfası | |
| Android build / commit | |
| Cihaz ve çözünürlük | |
| Karşılaştırma tarihi | |
| P0 farkları | |
| P1 farkları | |
| P2 farkları | |
| Düzeltilenler | |
| Bilinen/kabul edilen sapmalar | |
| Kullanıcı onayı | |

---

## 8. Güncelleme kaydı

- 2026-12-12: Kullanıcının 17 sayfalık `Uygulama tasarımı.pdf` dosyası incelendi; tüm 17 sayfanın ekran sözleşmeleri, marka varlıkları, ortak kabuk, teknik ilkeler ve görsel karşılaştırma protokolü bu belgeye işlendi.
- 2026-12-12: PDF'deki sidebar ikonları ve alt navigasyon etiketleri ile daha sonraki açık kullanıcı kararları arasındaki farklar ayrıca kaydedildi; daha sonraki kararlar uygulama davranışında önceliklidir.
