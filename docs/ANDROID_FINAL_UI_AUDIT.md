# Cinethos Android — A1 Arayüz Kapsam Denetimi

**Dal:** `Android_final`  
**Denetim tarihi:** 21 Aralık 2026  
**Platform:** Native Android · Kotlin · Jetpack Compose  
**Kapsam:** Görsel ekran tasarımları ve temel ekranlar arası gezinme. Gerçek API, veritabanı, senkronizasyon ve kalıcı kullanıcı verisi bu denetimin dışındadır.

## Sonuç

`ANDROID_FINAL_VISUAL_DESIGN_REFERENCE.md` içindeki 17 sayfalık görsel referans, aşağıdaki ekran ve yüzeylerle karşılanmıştır. Bu, tasarım prototipi kapsamının tamamlandığı anlamına gelir; gerçek servis entegrasyonu veya tüm etkileşimlerin kalıcı çalıştığı anlamına gelmez.

## Ekran envanteri

| Referans | Ekran / yüzey | Uygulama karşılığı | Durum |
|---:|---|---|---|
| 1 | Uygulama ikonu ve marka | Launcher varlıkları, uygulama içi marka işareti | Mevcut |
| 2 | Sol sidebar | `CinethosSidebarContent` | Mevcut; menü bağlantıları tamamlandı |
| 3 | Ana Sayfa | `HomeScreen.kt` | Mevcut |
| 4 | Keşfet | `explore/CinethosExploreScreen.kt` | Mevcut |
| 5 | Ara | `SearchPrototype` | Genişletildi: tür filtreleri, örnek sonuç ızgarası, boş sonuç ve detay yönlendirmesi |
| 6 | Kütüphane | `LibraryScreen.kt` | Mevcut |
| 7 | Profilim | `ProfileScreen.kt` | Mevcut |
| 8 | İçerik detay | `DetailScreen.kt` | Mevcut; puanlama ve listeye ekleme eylemleri eklendi |
| 9 | Oyuncu detay | `AuxiliaryScreens.kt / ActorDetail` | Eklendi |
| 10 | Oyuncu puanlama bottom sheet | `ActorRatingSheet` | Eklendi |
| 11 | Zevkim | `taste/TasteScreen.kt` | Mevcut |
| 12 | Seriler ve Evrenler | `AuxiliaryScreens.kt / SeriesOverview, SeriesDetail` | Eklendi |
| 13 | İzleme istatistikleri | `AuxiliaryScreens.kt / StatisticsPage` | Eklendi |
| 14 | İşlem merkezi | `AuxiliaryScreens.kt / OperationsPage` | Eklendi |
| 15 | Yedekleme ve veri senkronizasyonu | `AuxiliaryScreens.kt / BackupPage` | Eklendi |
| 16 | Ayarlar | `AuxiliaryScreens.kt / SettingsPage` | Eklendi |
| 17 | Hakkında | `AuxiliaryScreens.kt / AboutPage` | Eklendi |

## Gezinme kapsamı

- Beş ana alt navigasyon hedefi korunur: Ana Sayfa, Keşfet, Zevkim, Kütüphane ve Profil.
- Arama, üst çubuktan açılır; arama türleri Tümü, Filmler, Diziler, Kişiler ve Listeler olarak ayrılır.
- İçerik detayından İlişki Keşfi'ne, oyuncu detayına, ilişkili yapıma ve geri dönüşe geçiş bağlanır.
- Sidebar'daki İlişki Keşfi, Seriler ve Evrenler, İzleme İstatistikleri, İşlem Merkezi, Yedekleme, Ayarlar ve Hakkında bağlantıları ilgili ekranı açar.
- Ana alt navigasyon, ana ekran niteliğindeki yardımcı sayfalarda görünür; İşlem Merkezi, Yedekleme, Ayarlar ve Hakkında gibi ikincil sayfalarda gizlenir.
- Android geri davranışı açık detay/yardımcı ekranı kapatır.

## Tasarım prototipi sınırları

Aşağıdaki davranışlar bilerek gerçek servis gibi sunulmaz:

- Arama sonuçları, filmografi, evren içerikleri ve istatistikler örnek veridir.
- İçerik ve oyuncu puanları ekran içi yerel prototip durumudur; kalıcı kayda yazılmaz.
- Listeye ekleme seçimi görsel prototip durumudur.
- İşlem Merkezi'ndeki ilerleme göstergesi gerçek bir arka plan işi değildir.
- Yedekleme/senkronizasyon ekranındaki düğmeler servis bağlı olmadığını açıkça belirtir.
- Ayarlar ekranındaki anahtarlar kalıcı tercih saklamaz.
- Poster ve portre görsellerinde kullanılan gradyanlar, gerçek katalog görsellerinin yerini alan geçici tasarım yüzeyleridir.

## Tasarım kapsamı dışında kalan son kalite işleri

Bunlar yeni ekran eksikliği değil; A1 kabul/sağlamlaştırma kontrolüdür:

1. Her ekranın gerçek cihaz görüntüsünü 412dp referans ölçüsü ve dar ekranla karşılaştırmak.
2. Klavye açıkken arama ve metin alanlarının kullanılabilirliğini test etmek.
3. Uzun Türkçe başlıklar, küçük ekran, büyük yazı ölçeği ve erişilebilirlik etiketlerini denetlemek.
4. Yükleniyor, hata, boş veri ve görsel yüklenemedi durumlarını her veri odaklı ekranda tamamlamak.
5. Sabit üst/alt çubuk, sistem inset'leri ve kaydırma sonu boşluklarını cihazda doğrulamak.
6. Poster/backdrop/portre geçici yüzeylerini onaylı yüksek kaliteli görsel varlıklarla değiştirmek.
7. Android derlemesi ve gerçek cihaz gezinme testini tamamlamak.

## Kapsam kararı

A1 görsel ekran envanterinde, 17 sayfalık referansa göre ayrı tasarım karşılığı olmayan bir ana ekran kalmamıştır. Bundan sonraki çalışma yeni ekran eklemekten çok, görsel karşılaştırma, durum tasarımları, etkileşim sağlamlaştırma ve cihaz doğrulamasına odaklanmalıdır. Gerçek TMDB, Room/Supabase veri akışı, öneri algoritması ve yedekleme servisi bu görsel aşamaya dahil değildir.


## Ortak ekran durumları ve görsel hata yönetimi

Tüm veri odaklı ekranlarda kullanılmak üzere ortak `CinethosStatusPanel` ve `CinethosAsyncImage` bileşenleri eklendi.

- **Yükleniyor:** Markaya uygun yükleme göstergesi ve bağlama özel açıklama.
- **Boş:** İlgili ekrana göre anlamlı boş durum metni; filtre kaynaklı boşluklarda filtre temizleme eylemi.
- **Hata:** Açıklama ve yeniden deneme eylemi.
- **Görsel yüklenemedi:** Poster/backdrop yükleme sırasında geçici gösterge; hata veya URL yoksa baş harf, sinematik gradyan ve görsel hata etiketi.

Durum desteği eklenen ekranlar: Ana Sayfa, Arama, Keşfet, Zevkim, Kütüphane, Profil, İçerik Detayı ve yardımcı sayfa rotaları. Oyuncu/seri yardımcı detayları da bu rota durum sözleşmesini paylaşır. Kütüphane, Profil, Zevkim ve İçerik Detayı ViewModel durumları yükleniyor/hata/yeniden deneme alanlarını içerir.

Poster ve backdrop gösterimleri Ana Sayfa, Keşfet, Zevkim, Kütüphane ve İçerik Detayı ekranlarında ortak görsel bileşenine geçirildi. Bu sayede URL boş, ağ beklemede veya görsel hatalı olduğunda boş siyah alan yerine kontrollü tasarım gösterilir.

**Not:** A1 hâlâ örnek verilerle çalıştığından yükleniyor/hata durumları entegrasyon için hazır UI durumlarıdır; gerçek ağ isteği başlatmaz. Yeniden deneme davranışı mevcut prototip durumunu temizler. Gerçek retry, veri kaynağı bağlandığında ilgili repository çağrısına bağlanacaktır.
