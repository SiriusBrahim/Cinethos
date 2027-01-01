package app.cinethos.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.about.AboutTopBar
import app.cinethos.mobile.core.designsystem.components.PageTopBar
import app.cinethos.mobile.taste.CinethosTasteScreen
import app.cinethos.mobile.taste.TasteMatchTier
import app.cinethos.mobile.taste.TasteSampleTitle
import app.cinethos.mobile.taste.TasteUiState
import app.cinethos.mobile.taste.titleRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.fillMaxWidth
import app.cinethos.mobile.core.designsystem.components.BottomBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignSystemUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(resId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId)

    private fun string(resId: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId, *args)

    @Test
    fun pageTopBarBackButtonUsesStringResourceAnd48DpTarget() {
        val expectedBack = string(R.string.a11y_back)
        composeRule.setContent {
            CinethosTheme(palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)) {
                PageTopBar(title = "Başlık", onBackClick = {})
            }
        }

        composeRule
            .onNodeWithContentDescription(expectedBack)
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun aboutTopBarSurvivesNarrowScreenAndLargeFontScale() {
        val expectedBack = string(R.string.a11y_go_back)
        composeRule.setContent {
            CinethosTheme(palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                    Box(Modifier.width(320.dp)) {
                        AboutTopBar(title = "Hakkında ve sürüm notları başlığı", onBack = {})
                    }
                }
            }
        }

        composeRule
            .onNodeWithContentDescription(expectedBack)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule
            .onNodeWithText("Hakkında ve sürüm notları başlığı")
            .assertIsDisplayed()
    }

    @Test
    fun tasteTierChipsExposeSelectedStateAndMinimumTouchTarget() {
        val tier = TasteMatchTier.SIGNATURE
        val expectedDescription = string(
            R.string.a11y_tier_summary,
            string(tier.titleRes()),
            tier.rangeLabel
        )
        composeRule.setContent {
            CinethosTheme(palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)) {
                Box(Modifier.width(360.dp)) {
                    CinethosTasteScreen(
                        state = TasteUiState(
                            signatureTraits = listOf("Atmosferik"),
                            sampleTitles = listOf(
                                TasteSampleTitle(
                                    id = "sample-1",
                                    title = "Örnek Film",
                                    year = "2024",
                                    primaryGenre = "Dram",
                                    matchPercent = 94,
                                    posterTop = Color(0xFFD97706),
                                    posterBottom = Color(0xFF451A03)
                                )
                            ),
                            selectedTier = tier
                        )
                    )
                }
            }
        }

        composeRule
            .onNodeWithContentDescription(expectedDescription)
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun bottomBarWorksWithReducedMotionOverride() {
        var visible by mutableStateOf(false)
        composeRule.setContent {
            CinethosTheme(palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)) {
                CompositionLocalProvider(LocalReducedMotionOverride provides true) {
                    Box(Modifier.width(320.dp)) {
                        BottomBar(
                            selectedIndex = 0,
                            onDestinationSelected = {},
                            isVisible = visible,
                            onCompactClick = { visible = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("primary-navigation-compact").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("primary-navigation-expanded").assertIsDisplayed()
        composeRule.onNodeWithTag("primary-navigation-tab-0").assertIsDisplayed()
    }
}
