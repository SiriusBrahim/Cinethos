package app.cinethos.mobile

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import app.cinethos.mobile.explore.CinethosExplorePalette
import app.cinethos.mobile.explore.LocalExplorePalette
import app.cinethos.mobile.taste.CinethosTastePalette
import app.cinethos.mobile.taste.LocalTastePalette
import app.cinethos.mobile.about.CinethosAboutPalette
import app.cinethos.mobile.about.LocalAboutPalette
import app.cinethos.mobile.CinethosLibraryPalette
import app.cinethos.mobile.LocalLibraryPalette
import app.cinethos.mobile.CinethosProfilePalette
import app.cinethos.mobile.LocalProfilePalette

private val Context.cinethosThemeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cinethos_theme_preferences"
)

enum class CinethosAppearanceMode(val label: String, val subtitle: String) {
    SYSTEM("Sistem", "Cihaz ayarını izle"),
    LIGHT("Açık", "Aydınlık görünüm"),
    DARK("Koyu", "Cinethos gece görünümü"),
    OLED("OLED", "Saf siyah arka plan")
}

enum class CinethosAccentPalette(val label: String) {
    MIDNIGHT_VIOLET("Midnight Violet"),
    AURORA_TEAL("Aurora Teal"),
    FESTIVAL_GOLD("Festival Gold"),
    EMBER_ROSE("Ember Rose")
}

@Immutable
data class CinethosThemeSettings(
    val appearanceMode: CinethosAppearanceMode = CinethosAppearanceMode.SYSTEM,
    val accentPalette: CinethosAccentPalette = CinethosAccentPalette.MIDNIGHT_VIOLET
)

@Immutable
data class CinethosPalette(
    val isDark: Boolean,
    val isOled: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val cardSurface: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val accent: Color,
    val accentMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val success: Color,
    val warning: Color,
    val error: Color
)

private val AppearanceModeKey = stringPreferencesKey("appearance_mode")
private val AccentPaletteKey = stringPreferencesKey("accent_palette")

internal object CinethosThemePreferences {
    fun observe(context: Context): Flow<CinethosThemeSettings> =
        context.cinethosThemeDataStore.data.map { preferences ->
            CinethosThemeSettings(
                appearanceMode = preferences[AppearanceModeKey]
                    ?.let { value -> runCatching { CinethosAppearanceMode.valueOf(value) }.getOrNull() }
                    ?: CinethosAppearanceMode.SYSTEM,
                accentPalette = preferences[AccentPaletteKey]
                    ?.let { value -> runCatching { CinethosAccentPalette.valueOf(value) }.getOrNull() }
                    ?: CinethosAccentPalette.MIDNIGHT_VIOLET
            )
        }

    suspend fun setAppearanceMode(context: Context, mode: CinethosAppearanceMode) {
        context.cinethosThemeDataStore.edit { it[AppearanceModeKey] = mode.name }
    }

    suspend fun setAccentPalette(context: Context, palette: CinethosAccentPalette) {
        context.cinethosThemeDataStore.edit { it[AccentPaletteKey] = palette.name }
    }
}

fun resolveCinethosPalette(
    settings: CinethosThemeSettings,
    systemIsDark: Boolean
): CinethosPalette {
    val isDark = when (settings.appearanceMode) {
        CinethosAppearanceMode.SYSTEM -> systemIsDark
        CinethosAppearanceMode.LIGHT -> false
        CinethosAppearanceMode.DARK, CinethosAppearanceMode.OLED -> true
    }
    val isOled = settings.appearanceMode == CinethosAppearanceMode.OLED
    val accentPair = when (settings.accentPalette) {
        CinethosAccentPalette.MIDNIGHT_VIOLET ->
            Color(0xFFB8A0FF) to Color(0xFF9D7BFF)
        CinethosAccentPalette.AURORA_TEAL ->
            Color(0xFF5EEAD4) to Color(0xFF14B8A6)
        CinethosAccentPalette.FESTIVAL_GOLD ->
            Color(0xFFFBBF24) to Color(0xFFD97706)
        CinethosAccentPalette.EMBER_ROSE ->
            Color(0xFFFDA4AF) to Color(0xFFE11D48)
    }
    return if (isDark) {
        CinethosPalette(
            isDark = true,
            isOled = isOled,
            background = if (isOled) Color.Black else Color(0xFF0A0C12),
            backgroundElevated = if (isOled) Color(0xFF080A0F) else Color(0xFF121722),
            cardSurface = if (isOled) Color(0xFF0D1017) else Color(0xFF141824),
            surface = if (isOled) Color(0xFF151924) else Color(0xFF1C2332),
            surfaceRaised = if (isOled) Color(0xFF1B202C) else Color(0xFF252D3D),
            accent = accentPair.first,
            accentMuted = accentPair.second,
            textPrimary = Color(0xFFF4F3F8),
            textSecondary = Color(0xFF9298A8),
            divider = if (isOled) Color(0xFF1F2533) else Color(0xFF232B3E),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFF59E0B),
            error = Color(0xFFF87171)
        )
    } else {
        CinethosPalette(
            isDark = false,
            isOled = false,
            background = Color(0xFFF4F5F9),
            backgroundElevated = Color.White,
            cardSurface = Color.White,
            surface = Color(0xFFEAECEF),
            surfaceRaised = Color(0xFFE1E5EC),
            accent = when (settings.accentPalette) {
                CinethosAccentPalette.MIDNIGHT_VIOLET -> Color(0xFF6B4EFF)
                CinethosAccentPalette.AURORA_TEAL -> Color(0xFF0F766E)
                CinethosAccentPalette.FESTIVAL_GOLD -> Color(0xFF92400E)
                CinethosAccentPalette.EMBER_ROSE -> Color(0xFFBE123C)
            },
            accentMuted = when (settings.accentPalette) {
                CinethosAccentPalette.MIDNIGHT_VIOLET -> Color(0xFF5638E8)
                CinethosAccentPalette.AURORA_TEAL -> Color(0xFF0D9488)
                CinethosAccentPalette.FESTIVAL_GOLD -> Color(0xFFB45309)
                CinethosAccentPalette.EMBER_ROSE -> Color(0xFFE11D48)
            },
            textPrimary = Color(0xFF121622),
            textSecondary = Color(0xFF5C6375),
            divider = Color(0xFFD8DCE6),
            success = Color(0xFF15803D),
            warning = Color(0xFFB45309),
            error = Color(0xFFB91C1C)
        )
    }
}

val LocalCinethosPalette = staticCompositionLocalOf {
    resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
}

@Composable
fun CinethosTheme(
    palette: CinethosPalette,
    content: @Composable () -> Unit
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.accentMuted,
            background = palette.background,
            surface = palette.surface,
            error = palette.error,
            onPrimary = palette.background,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.divider
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.accentMuted,
            background = palette.background,
            surface = palette.surface,
            error = palette.error,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.divider
        )
    }
    // Bridge legacy feature palettes to the single global theme. This keeps
    // every feature surface reactive when appearance or accent settings change.
    val explorePalette = CinethosExplorePalette(
        background = palette.background,
        backgroundElevated = palette.backgroundElevated,
        cardSurface = palette.cardSurface,
        surface = palette.surface,
        accent = palette.accent,
        neonCore = palette.accent,
        textPrimary = palette.textPrimary,
        textSecondary = palette.textSecondary,
        borderSubtle = palette.divider,
        groupFormatTitle = palette.accent,
        groupMoodTitle = palette.accentMuted,
        groupGenreTitle = palette.accent,
        matchStrong = palette.success,
        matchBalanced = palette.warning,
        matchCautious = palette.accentMuted,
        matchExperiment = palette.error
    )
    val tastePalette = CinethosTastePalette(
        background = palette.background,
        backgroundElevated = palette.backgroundElevated,
        cardSurface = palette.cardSurface,
        surface = palette.surface,
        accent = palette.accent,
        neonCore = palette.accent,
        textPrimary = palette.textPrimary,
        textSecondary = palette.textSecondary,
        borderSubtle = palette.divider,
        groupFormatTitle = palette.accent,
        groupMoodTitle = palette.accentMuted,
        groupGenreTitle = palette.accent,
        matchStrong = palette.success,
        matchBalanced = palette.warning,
        matchCautious = palette.accentMuted,
        matchExperiment = palette.error
    )
    val aboutPalette = CinethosAboutPalette(
        background = palette.background,
        backgroundElevated = palette.backgroundElevated,
        cardSurface = palette.cardSurface,
        surface = palette.surface,
        accent = palette.accent,
        neonCore = palette.accent,
        warningOrange = palette.warning,
        textPrimary = palette.textPrimary,
        textSecondary = palette.textSecondary,
        borderSubtle = palette.divider
    )
    val libraryPalette = CinethosLibraryPalette(
        background = palette.background,
        backgroundElevated = palette.backgroundElevated,
        cardSurface = palette.cardSurface,
        surface = palette.surface,
        accent = palette.accent,
        neonCore = palette.accent,
        textPrimary = palette.textPrimary,
        textSecondary = palette.textSecondary,
        borderSubtle = palette.divider,
        statusPlanned = palette.accent,
        statusWatching = palette.accentMuted,
        statusWatched = palette.success
    )
    val profilePalette = CinethosProfilePalette(
        background = palette.background,
        backgroundElevated = palette.backgroundElevated,
        cardSurface = palette.cardSurface,
        surface = palette.surface,
        accent = palette.accent,
        neonCore = palette.accent,
        textPrimary = palette.textPrimary,
        textSecondary = palette.textSecondary,
        borderSubtle = palette.divider
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCinethosPalette provides palette,
        LocalExplorePalette provides explorePalette,
        LocalTastePalette provides tastePalette,
        LocalAboutPalette provides aboutPalette,
        LocalLibraryPalette provides libraryPalette,
        LocalProfilePalette provides profilePalette
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
