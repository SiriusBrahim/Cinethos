package app.cinethos.mobile.core.designsystem.components

import androidx.compose.ui.graphics.Color
import app.cinethos.mobile.CinethosAccentPalette
import app.cinethos.mobile.CinethosAppearanceMode
import app.cinethos.mobile.CinethosThemeSettings
import app.cinethos.mobile.resolveCinethosPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BottomBarThemeColorTest {

    @Test
    fun tabTintsFollowThemeTokensAcrossModesAndAccents() {
        CinethosAppearanceMode.entries.forEach { mode ->
            CinethosAccentPalette.entries.forEach { accent ->
                val palette = resolveCinethosPalette(
                    CinethosThemeSettings(appearanceMode = mode, accentPalette = accent),
                    systemIsDark = true
                )

                assertEquals(palette.accent, bottomBarIconTint(isSelected = true, palette = palette))
                assertEquals(palette.textSecondary, bottomBarIconTint(isSelected = false, palette = palette))
                assertNotEquals(
                    bottomBarIconTint(isSelected = true, palette = palette),
                    bottomBarIconTint(isSelected = false, palette = palette)
                )
            }
        }
    }

    @Test
    fun lightThemeDoesNotUseLegacyHardcodedTabTints() {
        val lightPalette = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.LIGHT),
            systemIsDark = true
        )

        assertNotEquals(Color(0xFFEDE7FF), bottomBarIconTint(isSelected = true, palette = lightPalette))
        assertNotEquals(Color(0xFF7D8597), bottomBarIconTint(isSelected = false, palette = lightPalette))
        assertEquals(lightPalette.accent, bottomBarIconTint(isSelected = true, palette = lightPalette))
    }
}
