package app.cinethos.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityAndMotionUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(resId: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId, *args)

    @Composable
    private fun MinimalHost(fontScale: Float = 1f, content: @Composable () -> Unit) {
        val palette = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.DARK),
            systemIsDark = true
        )
        CinethosTheme(palette = palette) {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = fontScale)) {
                Box(Modifier.size(320.dp, 640.dp)) {
                    content()
                }
            }
        }
    }

    @Test
    fun posterCardExposesClickableLabelAnd48DpStatusTarget() {
        val statusLabel = string(R.string.a11y_change_status)
        val item = StandardPosterCardUiModel(
            title = "Uzun Bir Türkçe Yapım Başlığı ve Alt Başlık",
            meta = "2024 • Bilim Kurgu",
            tmdbRating = "8.7",
            posterUrl = null,
            posterTop = Color(0xFFD97706),
            posterBottom = Color(0xFF451A03),
            tasteMatchPercent = 93,
            isSampleMatchPercent = true,
            status = DetailWatchState.NONE
        )
        composeRule.setContent {
            MinimalHost(fontScale = 2f) {
                CinethosPosterCard(item = item, onClick = {}, onStatusChange = {})
            }
        }

        composeRule
            .onNode(hasContentDescription(statusLabel) and hasClickAction())
            .assertExists()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule
            .onNodeWithText(item.title)
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun collectionFilterChipExposesSelectedStateAndMinimumTarget() {
        composeRule.setContent {
            MinimalHost(fontScale = 1.3f) {
                CinethosHomeCollectionScreen(
                    page = HomeCollectionPage.PERSONALIZED,
                    onBack = {},
                    onMediaClick = {}
                )
            }
        }

        composeRule
            .onNodeWithText("Tümü")
            .assertIsDisplayed()
            .assertIsSelected()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun homeBackdropStopsInfiniteMotionWhenReducedMotionIsEnabled() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                CompositionLocalProvider(LocalReducedMotionOverride provides true) {
                    Box(Modifier.size(200.dp)) {
                        HomeAmbientWaveDotBackdrop(
                            accentColor = Color(0xFFB8A0FF),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("home-motion-static").assertExists()
    }

    @Test
    fun homeBackdropKeepsInfiniteMotionWhenReducedMotionIsDisabled() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                CompositionLocalProvider(LocalReducedMotionOverride provides false) {
                    Box(Modifier.size(200.dp)) {
                        HomeAmbientWaveDotBackdrop(
                            accentColor = Color(0xFFB8A0FF),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("home-motion-animated").assertExists()
    }

    @Test
    fun detailAmbientAndApertureStopMotionWhenReducedMotionIsEnabled() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                CompositionLocalProvider(LocalReducedMotionOverride provides true) {
                    Box(Modifier.size(200.dp)) {
                        DetailAmbientWaveDotBackdrop(
                            accentColor = Color(0xFFB8A0FF),
                            modifier = Modifier.fillMaxSize()
                        )
                        ApertureLensIcon(
                            tint = Color(0xFFB8A0FF),
                            matchPercent = 88,
                            modifier = Modifier.size(120.dp)
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("detail-ambient-static").assertExists()
        composeRule.onNodeWithTag("detail-aperture-static").assertExists()
    }

    @Test
    fun detailAmbientAndApertureKeepMotionWhenReducedMotionIsDisabled() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                CompositionLocalProvider(LocalReducedMotionOverride provides false) {
                    Box(Modifier.size(200.dp)) {
                        DetailAmbientWaveDotBackdrop(
                            accentColor = Color(0xFFB8A0FF),
                            modifier = Modifier.fillMaxSize()
                        )
                        ApertureLensIcon(
                            tint = Color(0xFFB8A0FF),
                            matchPercent = 88,
                            modifier = Modifier.size(120.dp)
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("detail-ambient-animated").assertExists()
        composeRule.onNodeWithTag("detail-aperture-animated").assertExists()
    }
}
