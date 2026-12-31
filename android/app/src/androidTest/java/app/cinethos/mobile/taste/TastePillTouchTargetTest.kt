package app.cinethos.mobile.taste

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.CinethosTheme
import app.cinethos.mobile.CinethosThemeSettings
import app.cinethos.mobile.resolveCinethosPalette
import org.junit.Rule
import org.junit.Test

class TastePillTouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tasteAndFormatFilterPillsMeetMinimumTouchTargetSize() {
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                Column {
                    FilterPill(
                        label = "Bilim Kurgu",
                        selected = false,
                        activeColor = Color(0xFFB8A0FF),
                        onClick = {}
                    )
                    FormatFilterPill(
                        label = "Filmler",
                        selected = false,
                        accentColor = Color(0xFFB8A0FF),
                        onClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Bilim Kurgu")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)

        composeRule.onNodeWithText("Filmler")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }
}
