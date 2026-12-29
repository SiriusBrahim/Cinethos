package app.cinethos.mobile

import app.cinethos.mobile.core.navigation.AppNavHost
import androidx.compose.runtime.Composable

@Composable
internal fun CinethosApp(
    palette: CinethosPalette,
    themeSettings: CinethosThemeSettings,
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit,
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit
) {
    CinethosTheme(palette) {
        AppNavHost(
            themeSettings = themeSettings,
            onAppearanceModeChange = onAppearanceModeChange,
            onAccentPaletteChange = onAccentPaletteChange
        )
    }
}
