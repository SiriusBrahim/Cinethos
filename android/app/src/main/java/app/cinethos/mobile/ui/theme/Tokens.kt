package app.cinethos.mobile.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Faz 3 — HTML token envanterinin Compose karşılığı.
 *
 * `src/styles/tokens.css` içindeki anlam renkleri, hareket ve kabuk ölçüleri
 * Material renk şemasına sığmadığı için ayrı bir palet olarak taşınır. Değerler
 * yalnızca burada tanımlanır; ekranlar ham renk kullanmaz.
 *
 * Eşleme tablosu: `docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`.
 */
data class CinethosPalette(
    val gold: Color,
    val goldHover: Color,
    val goldSoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerBorder: Color,
    val success: Color,
    val successSoft: Color,
    val purple: Color,
    val purpleSoft: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val scrim: Color,
    /** Poster/detail rozetlerinin koyu cam zemini. */
    val mediaOverlay: Color
)

/** `--gold / --accent / --danger / --success / --purple` ve yumuşak tonları. */
val CinethosDarkPalette = CinethosPalette(
    gold = Color(0xFFD3B579),
    goldHover = Color(0xFFE2C68F),
    goldSoft = Color(0x1FD3B579),
    accent = Color(0xFF63B8AB),
    accentSoft = Color(0x1F63B8AB),
    accentBorder = Color(0x5263B8AB),
    danger = Color(0xFFE0645E),
    dangerSoft = Color(0x1FE0645E),
    dangerBorder = Color(0x57E0645E),
    success = Color(0xFF6FBF8A),
    successSoft = Color(0x1F6FBF8A),
    purple = Color(0xFFA58FD0),
    purpleSoft = Color(0x1FA58FD0),
    borderSubtle = Color(0x12FFFFFF),
    borderStrong = Color(0x24FFFFFF),
    scrim = Color(0xC70A0B0E),
    mediaOverlay = Color(0xA6000000)
)

/** Açık tema: aynı anlam renklerinin kontrast için koyulaştırılmış karşılıkları. */
val CinethosLightPalette = CinethosPalette(
    gold = Color(0xFF8A6520),
    goldHover = Color(0xFF74531A),
    goldSoft = Color(0x1F8A6520),
    accent = Color(0xFF236F64),
    accentSoft = Color(0x1F236F64),
    accentBorder = Color(0x52236F64),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0x1FB3261E),
    dangerBorder = Color(0x57B3261E),
    success = Color(0xFF2F7A4B),
    successSoft = Color(0x1F2F7A4B),
    purple = Color(0xFF5B477F),
    purpleSoft = Color(0x1F5B477F),
    borderSubtle = Color(0x14000000),
    borderStrong = Color(0x29000000),
    scrim = Color(0x99080705),
    mediaOverlay = Color(0x8F000000)
)

val LocalCinethosPalette = staticCompositionLocalOf { CinethosDarkPalette }

/** `--dur-fast` / `--dur-med` token karşılıkları (milisaniye). */
object Motion {
    const val fast = 120
    const val medium = 220
}

/** Kabuk ölçüleri — `--header-h-mobile`, `--control-h`, `--poster-*`. */
object ShellSizes {
    val header = 56.dp
    val footer = 56.dp
    val control = 38.dp
    val rail = 232.dp
    val moreRowMin = 56.dp
    val posterXl = 260.dp
    val posterLg = 178.dp
    val posterMd = 148.dp
    val posterSm = 116.dp
    val posterXs = 84.dp
}
