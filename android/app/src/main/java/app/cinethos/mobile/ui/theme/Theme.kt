package app.cinethos.mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class ThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "Sistem"),
    DARK("dark", "Koyu"),
    LIGHT("light", "Açık");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

/**
 * Cinethos "Derin Sinema" paleti.
 *
 * Web ürün kimliğiyle aynı dili taşır: antrasit zemin, yumuşak altın ana vurgu,
 * deniz camı turkuaz ikincil vurgu ve serif başlıklar. Renkler yalnızca burada
 * tanımlanır; ekranlar ham renk kullanmaz.
 */
private val CinethosDarkColors = darkColorScheme(
    primary = Color(0xFFD3B579),
    onPrimary = Color(0xFF1B1408),
    primaryContainer = Color(0xFF3A2E18),
    onPrimaryContainer = Color(0xFFF4DFB8),
    secondary = Color(0xFF63B8AB),
    onSecondary = Color(0xFF051310),
    secondaryContainer = Color(0xFF163B36),
    onSecondaryContainer = Color(0xFFC4EFE8),
    tertiary = Color(0xFFA58FD0),
    onTertiary = Color(0xFF140F1F),
    tertiaryContainer = Color(0xFF322A45),
    onTertiaryContainer = Color(0xFFE3DAF4),
    background = Color(0xFF0A0B0E),
    onBackground = Color(0xFFEEF0F2),
    surface = Color(0xFF13151A),
    onSurface = Color(0xFFEEF0F2),
    surfaceVariant = Color(0xFF1C1F26),
    onSurfaceVariant = Color(0xFF9AA0A9),
    surfaceContainerLowest = Color(0xFF07080A),
    surfaceContainerLow = Color(0xFF101217),
    surfaceContainer = Color(0xFF15181E),
    surfaceContainerHigh = Color(0xFF1B1E25),
    surfaceContainerHighest = Color(0xFF22262E),
    surfaceTint = Color(0xFFD3B579),
    inverseSurface = Color(0xFFEEF0F2),
    inverseOnSurface = Color(0xFF1B1E25),
    outline = Color(0xFF3C414B),
    outlineVariant = Color(0xFF262A32),
    error = Color(0xFFE0645E),
    onError = Color(0xFF220504),
    errorContainer = Color(0xFF4A1B18),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xCC050607)
)

private val CinethosLightColors = lightColorScheme(
    primary = Color(0xFF74531A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4E3BE),
    onPrimaryContainer = Color(0xFF261A04),
    secondary = Color(0xFF236F64),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC7EDE6),
    onSecondaryContainer = Color(0xFF06201C),
    tertiary = Color(0xFF5B477F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8DEF6),
    onTertiaryContainer = Color(0xFF1B1230),
    background = Color(0xFFF7F4EE),
    onBackground = Color(0xFF14161B),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF14161B),
    surfaceVariant = Color(0xFFEDE7DC),
    onSurfaceVariant = Color(0xFF535963),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF8F1),
    surfaceContainer = Color(0xFFF1ECE2),
    surfaceContainerHigh = Color(0xFFE9E3D7),
    surfaceContainerHighest = Color(0xFFE1DACC),
    surfaceTint = Color(0xFF74531A),
    inverseSurface = Color(0xFF22262E),
    inverseOnSurface = Color(0xFFF4F1EA),
    outline = Color(0xFF8A8478),
    outlineVariant = Color(0xFFD6CFC1),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0x99080705)
)

private val Display = FontFamily.Serif
private val Body = FontFamily.SansSerif
private val Numeric = FontFamily.Monospace

val CinethosTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    displaySmall = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Body,
        fontSize = 16.sp,
        lineHeight = 25.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Body,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Body,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Numeric,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Numeric,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    )
)

// Radius scale mirrors src/styles/tokens.css (4 / 6 / 10 / 14 / 20 px).
val CinethosShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
)

/** Ortak boşluk ölçeği; ekranlar HTML tasarım tokenlarıyla aynı adımları kullanır. */
object Space {
    val xxs = 2.dp // native-only micro spacing
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp
    val huge = 56.dp
}

/** Dokunma hedefleri en az 48dp olmalıdır (erişilebilirlik). */
object Touch {
    val minimum = 48.dp
}

object Poster {
    const val ASPECT = 2f / 3f
}

@Composable
fun CinethosTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(
        LocalCinethosPalette provides if (dark) CinethosDarkPalette else CinethosLightPalette
    ) {
        MaterialTheme(
            colorScheme = if (dark) CinethosDarkColors else CinethosLightColors,
            typography = CinethosTypography,
            shapes = CinethosShapes,
            content = content
        )
    }
}
