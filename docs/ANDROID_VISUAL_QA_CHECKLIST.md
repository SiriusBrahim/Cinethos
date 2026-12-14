# Android Native — Görsel QA Kontrol Listesi

Bu liste `ANDROID_NATIVE` dalındaki Compose UX katmanının cihaz/emülatör üzerinde
görsel kabulü içindir. Otomatik testler (`:app:testDebugUnitTest`) mantığı,
durumları ve navigasyonu doğrular; **görsel** doğrulama (boşluk, taşma, klavye,
inset, kontrast) bu listeyle insan gözüyle yapılır.

> **Bu ortamda durum:** Emülatör/KVM/cihaz yok. Ekran görüntüleri alınamadı ve
> aşağıdaki maddeler işaretlenmedi. Aşağıdaki adımlar cihazı olan bir ortamda
> 20–30 dakikada tamamlanır.

## 0. Hazırlık

```bash
# APK
cd android && ./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

İki cihaz profili kullanın:

- **Küçük:** 360×640dp (ör. Pixel 4a ayarında en küçük genişlik) — yazı tipi
  ölçeği %100 ve %130.
- **Geniş:** ≥840dp (tablet veya katlanmış, ör. 900×1280dp).

Ekran görüntüsü adlandırması:

```bash
adb exec-out screencap -p > artifacts/android-qa/<ekran>_<durum>_<profil>.png
adb shell settings put system font_scale 1.3   # büyük yazı testi
adb shell cmd uimode night yes                 # koyu tema
adb shell cmd uimode night no                  # açık tema
```

## 1. Kabuk ve navigasyon

| # | Kontrol | Küçük | Geniş | Açık tema | Koyu tema |
| --- | --- | --- | --- | --- | --- |
| 1.1 | Üst bar durum çubuğunun altına girmiyor (status bar inset) | ☐ | ☐ | ☐ | ☐ |
| 1.2 | Alt navigasyon sistem çubuğunun üstünde kalıyor (gesture + 3 tuş) | ☐ | ☐ | ☐ | ☐ |
| 1.3 | <840dp'de alt bar, ≥840dp'de solda rail görünüyor; ikisi aynı anda yok | ☐ | ☐ | ☐ | ☐ |
| 1.4 | Sekmeler arası geçişte her sekmenin kaydırma konumu korunuyor | ☐ | ☐ | ☐ | ☐ |
| 1.5 | Sistem Back: detay → geldiği ekran; sekme kökünde uygulamadan çıkış | ☐ | ☐ | ☐ | ☐ |
| 1.6 | Nav öğeleri ve arama ikonu ≥48dp, basınca ripple var | ☐ | ☐ | ☐ | ☐ |
| 1.7 | Detayda alt/üst navigasyon yok, geri butonu hero üzerinde okunur | ☐ | ☐ | ☐ | ☐ |

## 2. Durum matrisi (her ekran için)

| # | Ekran / durum | Beklenen görünüm | ☐ |
| --- | --- | --- | --- |
| 2.1 | Keşfet — `NotConfigured` | "TMDB kataloğu henüz bağlı değil" paneli; hata gibi görünmüyor, Kütüphane/Yedekleme yolları var | ☐ |
| 2.2 | Keşfet — `Loading` | İskelet posterler; düzen zıplaması yok | ☐ |
| 2.3 | Keşfet — `Offline` | "Şu an çevrimdışısın" + Tekrar dene + yerel kütüphane | ☐ |
| 2.4 | Keşfet — `Empty` | Filtre mesajı + filtre değiştirme yolu | ☐ |
| 2.5 | Keşfet — `Error` | Mesaj + Tekrar dene; ham exception metni yok | ☐ |
| 2.6 | Keşfet — `Content` | Posterler 2:3, kırpılmamış; uzun başlıklar 2 satırda kesiliyor | ☐ |
| 2.7 | Arama — boş sorgu | Yerel sonuçlar/ipucu; ağ isteği yok | ☐ |
| 2.8 | Arama — yerel + uzak yok | `search_remote_not_configured` kartı dürüst | ☐ |
| 2.9 | Kütüphane — boş | `library_empty` + Keşfet yönlendirmesi | ☐ |
| 2.10 | Kütüphane — filtre boş | `library_filtered_empty` + "Tümünü göster" | ☐ |
| 2.11 | Kütüphane — dolu | 6 filtre chip'i kaydırılabiliyor, seçim okunur | ☐ |
| 2.12 | Detay — kayıtlı | Durum seçicileri + puan chip'leri + "Temizle" | ☐ |
| 2.13 | Detay — kayıtlı değil | "Kütüphaneye ekle" paneli; sahte durum/puan yok | ☐ |
| 2.14 | Detay — bulunamadı | "Yapım bulunamadı" + Geri dön | ☐ |
| 2.15 | Profil — profil yok | Varsayılan profil otomatik oluşuyor, boş liste yanıp sönmüyor | ☐ |
| 2.16 | Profil — isim hatalı | Boş/kısa isimde buton devre dışı veya alan uyarısı | ☐ |
| 2.17 | Ayarlar — katalog durumu | TMDB durumu gerçeği yansıtıyor | ☐ |
| 2.18 | Yedekleme — gateway yok | "Etkin değil" + iki buton da devre dışı | ☐ |
| 2.19 | Yedekleme — önizleme | Sayımlar hizalı, onay/iptal net | ☐ |

## 3. Klavye ve odak

| # | Kontrol | ☐ |
| --- | --- | --- |
| 3.1 | Aramada klavye açılınca sonuç listesi klavyenin altında kalmıyor (imePadding) | ☐ |
| 3.2 | Profil oluşturma dialogunda klavye alanı kapatmıyor; butonlar erişilebilir | ☐ |
| 3.3 | Klavye açıkken Back önce klavyeyi kapatıyor | ☐ |
| 3.4 | Yatay modda (rotate) alanlar taşmıyor, state korunuyor | ☐ |

## 4. Tipografi ve erişilebilirlik

| # | Kontrol | ☐ |
| --- | --- | --- |
| 4.1 | `font_scale 1.3` ile hiçbir başlık/buton metni kırpılmıyor | ☐ |
| 4.2 | Uzun film adları (ör. "Dr. Strangelove or: How I Learned...") 3+ satıra taşmıyor | ☐ |
| 4.3 | TalkBack: poster tek düğüm olarak "başlık, yıl, puan, durum" okuyor | ☐ |
| 4.4 | TalkBack: ikon butonlar "Ara", "Geri", "Tekrar dene" olarak okunuyor | ☐ |
| 4.5 | Kontrast: koyu temada ikincil metin okunur; pirinci vurgu sadece büyük metin | ☐ |
| 4.6 | Açık temada tüm ekranlar (özellikle detay hero ve alt bar) eşlenik | ☐ |
| 4.7 | Renk körlüğü: durum etiketleri renk dışında metin/simgeyle ayrışıyor | ☐ |
| 4.8 | Dokunma hedefi taraması (Developer options → "Show taps") 48dp | ☐ |

## 5. Dayanıklılık

| # | Kontrol | ☐ |
| --- | --- | --- |
| 5.1 | Uçak modunda Keşfet → `Offline`, Kütüphane çalışmaya devam ediyor | ☐ |
| 5.2 | Süreç öldürülüp geri dönüldüğünde aktif profil korunuyor | ☐ |
| 5.3 | Çok hızlı sekme değişiminde çökme/boş ekran yok | ☐ |
| 5.4 | Detay → geri → aynı öğe tekrar açılıyor, puanlar kalıcı | ☐ |

## 6. Sonuç kaydı

Kabul için: 1. bölümün tamamı, 2. bölümün en az küçük ekranda tamamı, 3–5
bölümlerinden en az birer madde işaretli olmalı. Bulunan görsel kusurlar bu
dosyaya `## Bulgular` başlığı altında (ekran, boyut, tema, ekran görüntüsü yolu)
olarak eklenir.

### Bulgular

_Henüz cihaz/emülatör doğrulaması yapılmadı._
