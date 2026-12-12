# Cinethos HTML → Android Tasarım Sistemi Token Haritası

Kaynak: `src/styles/tokens.css`, `src/styles/components.css`, `src/styles/features.css`,
`src/styles/workspace.css`, `src/index.css`, `src/utils/theme.ts`, `src/shared/brand.ts`,
`src/design-system/cards/*`.

Android hedefi: `android/app/src/main/java/app/cinethos/mobile/ui/theme/Theme.kt`,
`.../ui/theme/Tokens.kt`, `.../ui/components/Components.kt`.

Bu dosya Faz 3'ün "CSS token envanteri ve Compose token map" maddesinin kanıtıdır.
Renk yalnızca renkle anlam taşımaz; her durum ikon/metin ile de desteklenir.

## 1. Renk tokenları

| CSS değişkeni | Değer (HTML) | Compose sembolü | Kullanım |
|---|---|---|---|
| `--bg-app` / `--bg-canvas` | `#0a0b0e` | `darkColorScheme.background` | Uygulama zemini |
| `--bg-elevated` / `--bg-solid` | `#13151a` | `surface` | Kart gövdesi, modal |
| `--bg-surface` | `rgba(22,24,29,0.62)` | `surfaceContainer` | Cam panel |
| `--text-1` | `#eef0f2` | `onBackground` / `onSurface` | Başlık, sayı |
| `--text-2` | `#8b9099` | `onSurfaceVariant` | İkincil metin |
| `--text-3` | `#676c75` | `onSurfaceVariant` (%85 alfa) | Üçüncül metin |
| `--border-subtle` | `rgba(255,255,255,0.07)` | `CinethosPalette.borderSubtle` | İnce ayırıcı |
| `--border-strong` | `rgba(255,255,255,0.14)` | `CinethosPalette.borderStrong` | Vurgulu kenar |
| `--gold` | `#d3b579` | `primary` / `CinethosPalette.gold` | Ana vurgu |
| `--gold-hover` | `#e2c68f` | `CinethosPalette.goldHover` | Basılı/hover karşılığı |
| `--gold-soft` | `rgba(211,181,121,0.12)` | `CinethosPalette.goldSoft` | Rozet zemini |
| `--accent` | `#63b8ab` | `secondary` / `CinethosPalette.accent` | İkincil vurgu |
| `--accent-soft` | `rgba(99,184,171,0.12)` | `CinethosPalette.accentSoft` | Bilgi yüzeyi |
| `--accent-border` | `rgba(99,184,171,0.32)` | `CinethosPalette.accentBorder` | Bilgi kenarı |
| `--danger` | `#e0645e` | `error` / `CinethosPalette.danger` | Hata, ilgilenmeme |
| `--danger-soft` | `rgba(224,100,94,0.12)` | `errorContainer` / `dangerSoft` | Hata paneli |
| `--success` | `#6fbf8a` | `CinethosPalette.success` | İzledim, başarı |
| `--success-soft` | `rgba(111,191,138,0.12)` | `CinethosPalette.successSoft` | Başarı yüzeyi |
| `--purple` | `#a58fd0` | `tertiary` / `CinethosPalette.purple` | Ek kategori |
| `--purple-soft` | `rgba(165,143,208,0.12)` | `CinethosPalette.purpleSoft` | Ek kategori yüzeyi |
| `--bg-scrim` | `rgba(10,11,14,0.78)` | `CinethosPalette.scrim` | Modal arkası |

Açık tema (`CinethosLightPalette`) aynı anlam adlarını korur; tonlar kontrast için
koyulaştırılır. Palet `CinethosTheme` içinde `LocalCinethosPalette` olarak yayınlanır,
böylece ekranlar ham renk yazmaz.

## 2. Tipografi

| CSS | Compose |
|---|---|
| `--font-display` (Playfair Display) | `Typography.display*/headline*/titleLarge` → `FontFamily.Serif` |
| `--font-sans` (Plus Jakarta Sans) | `titleMedium` ve altı, `body*` → `FontFamily.SansSerif` |
| `--font-mono` (JetBrains Mono) | `labelMedium` / `labelSmall` → `FontFamily.Monospace` |
| `--text-2xs…3xl` (10.5–34px) | `displayLarge` 44sp'den `labelSmall` 11sp'ye ölçek |
| `--leading-tight/base` | Satır yükseklikleri stil başına tanımlı |

## 3. Boşluk, yarıçap, gölge, hareket

| CSS | Compose |
|---|---|
| `--space-1…8` (4–56px) | `Space.xs…Space.huge` |
| `--radius-xs…xl` (4/6/10/14/20px) | `CinethosShapes.extraSmall…extraLarge` |
| `--shadow-card/raise/float` | Material yüzey + `outlineVariant` kenar (gölge yerine katman) |
| `--dur-fast` 120ms / `--dur-med` 220ms | `Motion.fast` / `Motion.medium` |
| `--header-h-mobile` 56px, `--control-h` 38px | `ShellSizes.header`, `ShellSizes.control` |
| `--poster-xl…xs` (260…84px) | `ShellSizes.posterXl…posterXs` |
| `--touch-target` 44px | `Touch.minimum` 48dp (Android erişilebilirlik tabanı) |
| `--rail-width` 232px | `ShellSizes.rail` |

Poster oranı `Poster.ASPECT = 2f/3f` ile korunur.

## 4. Ortak bileşen sahipliği

| Bileşen | Android | Kullanan ekranlar |
|---|---|---|
| Poster kartı | `PosterCard`, `PosterRail`, `MediaPosterGrid` | Home, Discover, Library, Search, Detail (ilişkili) |
| Chip/filtre | `FilterPill`, `StatusPill` | Discover, Library, Search |
| Buton | `StatePanel` birincil/ikincil, `SecondaryButton`, `QuickActionButton` | tüm ekranlar |
| Dialog / sheet | `CustomItemDialog`, `LibraryActionsSheet`, birleştirme `AlertDialog` | Library, Detail, kart aksiyonları |
| Boş/hata/çevrimdışı/yapılandırılmamış | `StatePanel`, `ErrorPanel`, `NoticeCard` | Home, Discover, Library, Search, Detail, Backup |
| Üst bar / marka | `CinethosTopBar`, `BrandMark` | Kabuk |
| Ölçüm kutusu | `StatTile` | Home, Profile |
| Sekme gezinmesi | `TopLevelDestination` (5 hedef) + `NavigationBar`/`NavigationRail` | Kabuk |
| Modül listesi | `ModuleRegistry` + `MoreScreen` | Daha Fazla |

## 5. Doğrulama

- `ui/DesignSystemTest` (Robolectric + Compose): palet/ölçek token değerleri, tema
  yayını, modül kayıt defteri kapsamı, 5 hedef, 840dp raf eşiği, "Daha Fazla"
  hub'ında yalnız hazır modüllerin tıklanabilir olması, 48dp dokunma hedefi,
  fontScale 1.3.
- Durum panelleri ekran bazında grep ile doğrulandı: `HomeScreen`, `DiscoverScreen`,
  `LibraryScreen`, `SearchScreen`, `DetailScreen`, `BackupScreen`.

## 6. Açık kalanlar

- Ekran görüntüsü karşılaştırması (360dp/840dp/yatay/açık-koyu) **Faz 13'e devredildi**: cihaz/emülatör ve görsel karşılaştırma altyapısı gerektiriyor; Faz 13 release kabulünde zorunlu madde.
- TalkBack ile gerçek cihaz taraması **Faz 13'e devredildi**; bu fazda yalnız semantik ve dokunma hedefi testleri var.
- HTML'deki `HeroCard`, `MetricCard`, `ProgressCard`, `RelationshipCard` bileşenleri
  kendi ekranlarıyla (Faz 4/8/9) birlikte ele alınacak; şu an `PosterCard`,
  `StatTile` ve ilerleme çubuğu karşılıkları kullanılıyor.
