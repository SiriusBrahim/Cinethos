# Cinethos — Görsel Tasarım Referansı

Bu belge, Android_final dalında ekranlar geliştirilirken kullanılacak görsel tasarım karşılaştırma standardını tanımlar.

## Ana kaynak

Orijinal tasarım dosyası: **Uygulama tasarımı.pdf** (17 sayfa, kullanıcı tarafından sağlandı; bu PDF proje konuşmasındaki kaynak dosya olarak korunur).

> Bu Markdown dosyası, PDF'nin yerine geçen bir kopya değildir. Ekran eşleştirmelerini ve inceleme kurallarını kayıt altına alır.

## Sayfa eşleştirmeleri

| PDF sayfası | Ekran / bileşen | Karşılaştırma kapsamı |
|---:|---|---|
| 1 | Uygulama ikonu ve marka logosu | Launcher ikonu, uygulama içi logo, amblem-yazı oranı |
| 2 | Sol sidebar | Profil özeti, menü grupları, alt bağlantılar, panel genişliği |
| 3 | Ana Sayfa | Öne çıkan yapım, Sana Özel, izlemeye devam et, sabit alt navigasyon |
| 4 | Keşfet | İçerik filtreleri, kategori kartları, haftanın seçkisi |
| 5 | Ara | Arama alanı, filtreler, sonuç ızgarası |
| 6 | Kütüphane | Durum sekmeleri, tür filtreleri, içerik ızgarası |
| 7 | Profilim | Profil özeti, istatistik kartları, favoriler, günlük |
| 8 | İçerik detay | Backdrop, poster, metadata, kütüphane eylemleri, oyuncu kadrosu |
| 9 | Oyuncu detay | Kişi görseli, profil bilgisi, puanlama özeti, filmografi |
| 10 | Oyuncu puanlama bottom sheet | Puan, hızlı etiketler, kişisel not, kaydet eylemi |
| 11 | Zevkim | Tür dağılımı, ilgi haritası, kişiselleştirilmiş öneriler |
| 12 | Seriler ve Evrenler | Evren kartları, izleme ilerlemesi, tamamlanma durumu |
| 13 | İzleme istatistikleri | Özet metrikleri, grafikler, sıralı istatistikler |
| 14 | İşlem merkezi | Devam eden işlemler, ilerleme, tamamlanan işler |
| 15 | Yedekleme ve veri senkronizasyonu | Bulut senkronizasyonu, otomatik yedekleme, dışa/içe aktarma |
| 16 | Ayarlar | Hesap, görünüm, bildirimler, veri ve gizlilik |
| 17 | Hakkında | Marka, sürüm, veri kaynağı, lisanslar ve destek |

## Görsel karşılaştırma protokolü

Her ekran geliştirildiğinde:

1. İlgili PDF sayfası referans alınır.
2. Android emülatör/cihaz ekran görüntüsü aynı veya mümkün olduğunca yakın ekran oranında alınır.
3. Karşılaştırma; yerleşim, boyutlar, boşluklar, tipografi, renkler, köşe yarıçapları, ikonlar, kaydırma davranışı ve sistem çubukları başlıklarında yapılır.
4. Farklar önem derecesine göre sınıflandırılır:
   - **P0:** İşlevi veya kullanılabilirliği bozan fark.
   - **P1:** Belirgin görsel/yerleşim farkı.
   - **P2:** İnce görsel ayrıntı.
5. Düzeltme yalnızca o aşamadaki ekranın kapsamına uygulanır; henüz geliştirilmemiş ekranlar erken uygulanmaz.
6. Her karşılaştırma sonucu ve kabul edilen sapma bu belgeye veya ilgili ekranın uygulama notlarına eklenir.

## Ortak tasarım ilkeleri

- Native Android: Kotlin + Jetpack Compose + Material 3.
- Premium Cinematic görsel dil ve mevcut renk token'ları korunur.
- Üst bar ve alt navigasyon ortak uygulama kabuğunda sabit kalır.
- Alt navigasyonun beş ana hedefi: Ana Sayfa, Keşfet, Ara, Kütüphane, Profil.
- Sidebar, ana navigasyon hedeflerini tekrarlamaz; ikincil işlevler içindir.
- Tasarım referansı görsel hedeftir; işlevsel davranışlar blueprint ve ürün gereksinimleriyle birlikte değerlendirilir.
- Tasarım görsellerindeki örnek kişi, film, puan ve istatistikler yer tutucu içeriktir; gerçek veri olarak kabul edilmez.

## Güncelleme kaydı

- 2026-12-12: Kullanıcının 17 sayfalık ilk tasarım referansı incelendi ve ekran eşleştirmeleri kaydedildi.
