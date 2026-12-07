# Android Native — Ekran Haritası, Tasarım Token'ları ve Responsive Kararlar

`ANDROID_NATIVE` dalındaki Compose UX katmanının haritası. Kod:
`android/app/src/main/java/app/cinethos/mobile/ui/`.

## 1. Navigasyon iskeleti

```
CinethosApp (Scaffold + NavHost, startDestination = home)
├── home      Ana Sayfa      (üst seviye)
├── discover  Keşfet         (üst seviye)
├── library   Kütüphane      (üst seviye)
├── profile   Profil         (üst seviye)
├── search    Ara            (üst seviyeden arama ikonu)
├── settings  Ayarlar        (Profil > Ayarlar)
├── backup    Yedekleme      (Ana Sayfa / Keşfet / Kütüphane / Profil / Ayarlar)
└── detail/{mediaType}/{mediaId}   Tam ekran, üst bar yok
```

- Üst seviye sekmeler arasında geçiş `popUpTo(startDestination) { saveState }` +
  `launchSingleTop` + `restoreState` ile yapılır: sekme durumu korunur, geri
  yığını şişmez.
- Sistem Back: detay ve ikincil ekranlar `popBackStack()`; detay yığının ilk
  elemanıysa `home`'a döner (boş ekran oluşmaz).
- Detay rotası parametreleri yüzde-kodlanır (`Routes.encodeSegment`), `+`
  karakteri üretilmez; boşluk `%20` olur.
- Arama ve ikincil ekranlar üst barda "Geri" gösterir; detayda geri butonu hero
  görselinin üzerindedir (`contentDescription = "Geri"`).

### Uyarlanabilir kabuk

| Genişlik | Üst seviye navigasyon | Test tag |
| --- | --- | --- |
| < 840dp | `NavigationBar` (alt bar) | `bottom_navigation` |
| ≥ 840dp | `NavigationRail` (solda, marka başlığıyla) | `navigation_rail` |

Eşik: `WIDE_LAYOUT_BREAKPOINT_DP = 840` (`CinethosApp.kt`). Detay ve ikincil
ekranlarda navigasyon çubuğu gösterilmez (tam ekran odak).

## 2. Ekranlar ve durumlar

### Ana Sayfa — `home_screen`
Karşılama + aktif profil adı, TMDB durumuna göre dürüst yönlendirme kartı,
"Devam edenler" (watching), "Son eklenenler", "İzleme listem" rayları.
Boş kütüphanede "Sinema dünyanı kur" yönlendirmesi (Keşfet + Yedekleme).
Katalog yapılandırılmadıysa katalog vaadi verilmez.

### Keşfet — `discover_screen`
Film/Dizi segmenti, filtre chip'leri (`popular`, `top_rated`, `now_playing`,
`upcoming`), poster ızgarası. Durum tag'leri: `discover_loading`,
`discover_not_configured`, `discover_offline`, `discover_empty`,
`discover_error`, `discover_catalog`.

### Arama — `search_screen`
`search_field`; yerel sonuçlar her zaman, uzak sonuçlar gateway durumuna göre.
`search_remote_not_configured` uzak bölümün neden boş olduğunu açıklar.
Yerel ve uzak sonuç listeleri ayrı başlıklarla sunulur.

### Kütüphane — `library_screen`
`LibraryFilter`: Tümü / İzliyorum / İzleyeceğim / Tamamlandı / Gizlenen /
İlgilenmediklerim. Izgara `library_grid`; gerçekten boş kütüphane
`library_empty`, filtre yüzünden boş `library_filtered_empty` (filtreyi
temizleme eylemiyle).

### Detay — `detail_screen`
Hero görsel + afiş + başlık/yıl/puan, izleme durumu seçicileri (`İzleyeceğim`,
`İzliyorum`, `Tamamlandı`), "İlgilenmiyorum"/"Gizle", kişisel puan (1..10 chip,
"Temizle"), özet, kadro, benzer yapımlar. Kayıtlı değilse sahte durum yerine
"Kütüphaneye ekle" paneli. Kayıt bulunamazsa "Yapım bulunamadı" + geri dönüş.

### Profil — `profile_screen`
Profil listesi (`profile_row_<id>`), aktif profil işareti, "＋ Yeni profil
oluştur" (`create_profile_dialog`, `profile_name_field`, isim doğrulaması),
Ayarlar ve Yedekleme girişleri.

### Ayarlar — `settings_screen`
Tema seçimi (Sistem / Açık / Koyu), profil ve kayıt sayıları, katalog durumu
(`settings_catalog_status`), Yedekleme girişi.

### Yedekleme — `backup_screen`
`backup_export_button`, `backup_import_button`, `backup_preview`. Gateway
yoksa "Yedekleme altyapısı etkin değil" ve devre dışı butonlar.

## 3. Tasarım token'ları (`ui/theme/Theme.kt`)

### Renk
Koyu tema birincil (sinema salonu hissi), açık tema tam eşlenik:

| Rol | Koyu | Açık |
| --- | --- | --- |
| primary | `#D3B579` (pirinci altın) | `#74531A` |
| secondary | `#63B8AB` (soğuk turkuaz) | `#236F64` |
| tertiary | `#A58FD0` | `#5B477F` |
| background | `#0A0B0E` | `#F7F4EE` |
| surface | `#13151A` | açık yüzey |
| error | `#E0645E` | hata |

Yüzey katmanları `surfaceContainerLowest → Highest` ile derinlik verir; tonal
elevation yerine renk katmanı kullanılır (`tonalElevation = 0.dp`).

### Tipografi
- Başlık/afiş: `FontFamily.Serif` (Display)
- Gövde: `FontFamily.SansSerif` (Body)
- Sayısal/puan: `FontFamily.Monospace` (Numeric)

### Boşluk (`Space`)
`xxs 2`, `xs 4`, `sm 8`, `md 12`, `lg 16`, `xl 24`, `xxl 32`, `huge 48` (dp).
Ekranlarda sabit sayı yerine bu token'lar kullanılır.

### Dokunma ve poster
- `Touch.minimum = 48.dp` — tüm birincil eylemler, nav öğeleri, chip'ler en az
  48dp yüksekliğe sahiptir (`FilterPill` 40dp içerik + 48dp dokunma alanı).
- `Poster.ASPECT = 2f / 3f` — tüm afişler 2:3 oranında, `ContentScale.Crop`.

## 4. Responsive ve inset kararları

- Edge-to-edge: `Scaffold.contentWindowInsets = WindowInsets(0,0,0,0)`; inset'ler
  bilinçli olarak ekran/çubuk bazında uygulanır (üst bar `statusBarsPadding`,
  alt bar `navigationBarsPadding`, arama klavye inset'ine uyumlu).
- Klavye: `SearchScreen` ve profil oluşturma dialogu `imePadding`/scroll ile
  klavye açıldığında alanı kaybetmez; odaklanan alan görünür kalır.
- Küçük ekran (360×640dp): tek sütun, 2–3 sütun poster ızgarası, yatay kaydırılan
  raylar. `NavigationUiTest` ve `ScreenUiTest` bu boyutta çalışır.
- Geniş ekran (≥840dp): `NavigationRail`, poster ızgarası daha fazla sütun
  (`w900dp` testi ray'ın varlığını doğrular).
- Uzun içerik (detay): tek `LazyColumn`; başlık altı bölümler kaydırılabilir,
  geri butonu hero üzerinde sabit konumda.

## 5. Erişilebilirlik

- Dokunma hedefleri ≥48dp; ikon-only butonlarda `contentDescription` zorunlu
  ("Ara", "Geri", "Tekrar dene").
- Posterler tek bir birleşik düğüm olarak duyurulur: başlık, yıl, puan ve izleme
  durumu içerik açıklamasında.
- Durum panelleri simge + başlık + açıklama + tek birincil eylem düzenindedir;
  renk tek başına anlam taşımaz (metin ve simge eşlik eder).
- Kontrast: koyu temada gövde metni `onSurfaceVariant` (`#9AA0A9`) üzerinde
  `surface` (`#13151A`) — WCAG AA üstü; pirinci vurgu yalnızca büyük metin ve
  ikonlarda kullanılır.
- Hareket: geçişler varsayılan Compose animasyonlarıyla sınırlı; otomatik
  oynatma/parallax yok.

## 6. Doğrulama

- `:app:testDebugUnitTest` → 85 test (8 canlı TMDB testi kimlik bilgisi yokken atlanır),
  0 başarısız: navigasyon, ekran durumları, sözleşme, yedekleme/rollback, gerçek v3
  yedek içe aktarma ve yeniden açılış, TMDB sayfalama/çevrimdışı/429, öneri.
  Ayrıntı: `docs/ANDROID_NATIVE_IMPORT_CRASH_FIX.md`.
- `:app:assembleDebug` → `app-debug.apk`.
- Veri köprüleri: `ui/contract/AndroidBackupGateway` → `JsonBackupService`,
  `ui/contract/TmdbCatalogGateway` → `TmdbCatalogRepository`. Ekranlar hâlâ yalnızca
  sözleşmeleri görür; Room/HTTP erişimi UI'da yok.
- Görsel/emülatör doğrulaması bu ortamda yapılamadı; bkz.
  `docs/ANDROID_VISUAL_QA_CHECKLIST.md`.
