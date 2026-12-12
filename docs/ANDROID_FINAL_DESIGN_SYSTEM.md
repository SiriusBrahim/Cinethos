# Cinethos Android — Tasarım Sistemi v0.1

**Dal:** `Android_final`  
**Aşama:** A1 / Tasarım Sistemi — İlk temel  
**Durum:** İlk taslak; görsel uygulamaya geçmeden önce kullanıcı incelemesi  
**Platform:** Tamamen native Android, Kotlin + Jetpack Compose + Material 3  
**Kapsam:** Görsel dil, tasarım token'ları ve tekrar kullanılabilir temel bileşen kuralları. Bu belge API, veri katmanı, navigasyon hedeflerinin kesinleştirilmesi veya gerçek ekran içeriği tanımlamaz.

## 1. Tasarım yönü

Cinethos'un görsel dili **Premium Cinematic** olarak belirlenmiştir. Arayüz; sinema atmosferini taşıyan koyu yüzeyler, kontrollü mor vurgu, güçlü görsel hiyerarşi ve sade gezinme ile kurulacaktır.

Ana Sayfa öne çıkan yapım alanı için kullanıcı tercihi:

**C — Karma sinematik kompozisyon**
- Geniş backdrop görseli sahnenin atmosferini ve renk bütünlüğünü sağlar.
- Yapım posteri ayrı ve net bir odak olarak görünür.
- Başlık, kısa açıklama ve içerik bilgileri görselin okunabilir bölümünde gruplanır.
- Birincil aksiyon belirgin; ikincil aksiyon daha düşük görsel ağırlıkta olur.
- Metin okunurluğu için backdrop üzerinde kenarlardan merkeze doğru kontrollü koyu gradient kullanılır.
- Poster, başlık ve aksiyonlar tek bir görselin içine gömülmez; Compose bileşenleri olarak erişilebilir ve uyarlanabilir kalır.

Bu tercih yalnızca Ana Sayfa hero alanının kompozisyonunu belirler; diğer kartların tamamının poster + backdrop biçiminde olmasını gerektirmez.

## 2. Renk token'ları

| Token | Hex | Kullanım |
|---|---|---|
| `background` | `#090B10` | Ana uygulama zemini |
| `backgroundElevated` | `#111620` | İkincil bölüm ve geniş yüzey |
| `surface` | `#191F2B` | Kart ve bileşen yüzeyi |
| `surfaceRaised` | `#202735` | Açılır yüzey, seçili olmayan yükseltilmiş kart |
| `accent` | `#B8A0FF` | Birincil vurgu, seçili ikon ve önemli aksiyon |
| `accentMuted` | `#8C7BCE` | İkincil vurgu ve dekoratif detay |
| `textPrimary` | `#F4F3F8` | Ana metin |
| `textSecondary` | `#9298A8` | Açıklama ve ikincil metin |
| `divider` | `#282E3A` | Ayırıcı ve ince sınır |
| `scrim` | `#99060910` | Modal/drawer arka plan karartması |

Kurallar:
- Vurgu rengi geniş alanları doldurmak için değil, odak ve etkileşim belirtmek için kullanılır.
- Uzun metinlerde `textPrimary`; metadata ve yardımcı etiketlerde `textSecondary` kullanılır.
- Saf siyah ve saf beyaz varsayılan yüzey/metin rengi değildir.
- Renkler doğrudan ekranlara dağınık biçimde yazılmaz; Compose theme içindeki semantik token'lardan alınır.
- Görsel üstü metinlerde kontrast, gradient/scrim ile sağlanır; yalnızca metin gölgesine güvenilmez.

## 3. Tipografi

İlk aşamada özel font dosyası eklenmeyecek. Önce Compose/Android varsayılan font ailesiyle tutarlı bir tipografi ölçeği kurulacak. Manrope veya Inter seçimi, gerçek cihaz önizlemesi ve lisans/varlık maliyeti değerlendirildikten sonra ayrı karardır.

| Stil | Boyut | Ağırlık | Kullanım |
|---|---:|---|---|
| Display | 32sp | Bold | Hero başlığı gibi seyrek büyük başlık |
| Headline | 26sp | Bold | Ekran/ana bölüm başlığı |
| Title Large | 22sp | SemiBold | Kart ve panel başlığı |
| Title Medium | 18sp | SemiBold | Alt bölüm ve diyalog başlığı |
| Body Large | 16sp | Normal | Ana açıklama |
| Body Medium | 14sp | Normal | Kart açıklaması ve içerik metni |
| Label Large | 14sp | SemiBold | Birincil buton ve sekme etiketi |
| Label Medium | 12sp | Medium | Tür, yıl, süre gibi metadata |
| Caption | 11sp | Medium | İkincil ve seyrek yardımcı bilgi |

Kurallar:
- Başlıklar mümkün olduğunca kısa tutulur; uzun içerik adları satır kırabilir.
- Metadata, ana başlıkla yarışacak parlaklıkta veya boyutta olmaz.
- Harf aralığı yalnızca kısa marka/etiket metinlerinde ölçülü biçimde artırılır.
- Minimum okunabilir metin hedefi 11sp; kritik bilgi yalnızca bu boyutta verilmez.

## 4. Boşluk ve ölçü sistemi

Temel ölçü birimi **4dp**. Standart aralıklar: 4, 8, 12, 16, 20, 24, 32, 40 ve 48dp.

- Ekran yatay güvenli kenar boşluğu: 20dp (dar ekranlarda 16dp'ye düşebilir).
- Bölüm başlıkları ile içerik arası: 12–16dp.
- Ayrı bölümler arası: 28–32dp.
- Kart iç dolgusu: 12–16dp.
- İkon ve metin arası: 8dp.
- Dokunma hedefi: tercihen en az 48dp.
- Sistem çubukları ve kesikler için WindowInsets dikkate alınır; sabit ekran yüksekliği varsayılmaz.

## 5. Köşe, çizgi ve katman

| Token | Değer | Kullanım |
|---|---:|---|
| `radiusSmall` | 8dp | Küçük etiket ve kompakt kontrol |
| `radiusMedium` | 12dp | Küçük kart ve alan |
| `radiusLarge` | 16dp | Standart kart |
| `radiusXLarge` | 20dp | Büyük içerik yüzeyi |
| `radiusHero` | 24dp | Hero ve geniş görsel alan |
| `radiusPill` | Tam yuvarlak | Chip ve kapsül navigasyon |

- Sınırlar ince ve düşük kontrastlıdır; her karta belirgin çerçeve çizilmez.
- Derinlik çoğunlukla ton farkıyla kurulur; gölge sınırlı ve tutarlı kullanılır.
- Büyük yüzeyler gereksiz iç içe kartlara bölünmez.

## 6. Temel bileşen kuralları

İlk tasarım sistemi aşağıdaki bileşenleri ortaklaştırmayı hedefler:

1. **ScreenScaffold:** Sistem inset'lerini, ekran zeminini ve ortak içerik ölçülerini yönetir.
2. **TopBar:** Marka/ekran başlığı ve menü/eylem alanı; ekran bazında gereksiz yüksekliğe çıkarılmaz.
3. **BottomNavigationCapsule:** Beş hedefli alt gezinme için kapsül yüzey. Seçili hedef accent ile belirtilir; ikonlar önceliklidir. Nihai hedef adları ve sıralaması ayrı ürün kararıdır.
4. **MinimalDrawer:** İkincil modüllere erişim sağlayan, gerektiğinde açılan ve kolay kapanan yardımcı panel. Ana gezinmenin yerine geçmez.
5. **SectionHeader:** Bölüm başlığı ve varsa sağ tarafta kısa eylem.
6. **PosterCard:** Poster oranını koruyan içerik kartı; görsel yüklenemediğinde düzeni bozulmayan placeholder.
7. **MetadataRow:** Tür, yıl, süre ve puan gibi kısa bilgileri tutarlı aralıklarla gösterir.
8. **PrimaryButton / SecondaryButton:** Tek bir görsel öncelik sistemi; ikon kullanımı metni gölgelememeli.
9. **FilterChip:** Seçili/seçili değil/devre dışı durumları açıkça ayrıştırılmış kompakt filtre.
10. **EmptyState:** Boş içerik alanlarında sade ikon, kısa açıklama ve gerekiyorsa tek yönlendirici aksiyon.

Bileşenler Material 3 davranış ve erişilebilirlik temellerini koruyacak; görünüm Cinethos token'larıyla özelleştirilecektir.

## 7. Etkileşim durumları ve erişilebilirlik

Her etkileşimli bileşen için en az şu durumlar tanımlanır:
- Normal
- Pressed
- Selected
- Disabled
- Loading (yalnızca işlem gerektiren bileşenlerde)
- Focused (klavye/erişilebilirlik odağı)

Kurallar:
- Seçim yalnızca renkle anlatılmaz; ikon biçimi, işaret veya metin de destekler.
- Dokunma hedefleri en az 48dp olacak şekilde tasarlanır.
- İkon butonlarının contentDescription değeri bulunur.
- Metin ve ikon kontrastı koyu zeminde okunabilir olmalıdır.
- Animasyonlar kısa ve işlevsel; dekoratif sürekli hareket kullanılmaz.
- Sistem font ölçeklendirmesi ve dar ekranlar düzeni bozmayacak şekilde ele alınır.

## 8. Görsel içerik ve placeholder yaklaşımı

- Tasarım prototipinde gerçek API çağrısı yapılmaz.
- Örnek içerik/görsel kullanılırsa bunun tasarım amaçlı olduğu açıkça ayrılır.
- Görsel oranı korunur; yükleme/boş hata durumları için sabit ölçülü placeholder bulunur.
- Backdrop görseli ile poster ayrı görsel varlıklar ve ayrı Compose katmanlarıdır.
- Görselin üzerinde kritik metin veya butonun kontrastı her durumda korunur.

## 9. İlk aşama teslim sınırı

Bu belgeyle tanımlanan ilk temel, **tasarım token'ları ve bileşen sözleşmeleridir**. Henüz:
- Ana Sayfa'nın gerçek rafları veya içerik hiyerarşisi,
- diğer sekmelerin ekran tasarımları,
- kesin alt navigasyon hedef adları/sırası,
- gerçek görsel/API bağlantıları,
- Room, Supabase veya öneri algoritması,
- özel font dosyası ve animasyon kütüphanesi

uygulanmış değildir.

## 10. Sonraki adım ve kabul kapısı

İlk tasarım sistemi incelemesinde özellikle renk paleti, tipografi yaklaşımı, boşluk/yarıçap ölçeği ve temel bileşen dili onaylanmalıdır. Bu temel kabul edildikten sonra Compose theme/token dosyalarına uygulanır; ardından Ana Sayfa'nın görsel taslağına geçilir. Kullanıcı onayı olmadan diğer ekranlara veya veri/iş mantığına kapsam genişletilmez.
