package app.cinethos.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.about.CinethosAboutTheme
import app.cinethos.mobile.about.FeedbackScreen
import app.cinethos.mobile.about.OpenSourceLicensesScreen
import app.cinethos.mobile.about.PrivacyDraftDocScreen
import app.cinethos.mobile.about.ReleaseNotesScreen
import app.cinethos.mobile.about.TermsOfUseScreen
import app.cinethos.mobile.about.defaultReleaseNotes
import app.cinethos.mobile.about.previewFallbackLicenses
import app.cinethos.mobile.feature.search.SearchScreen
import app.cinethos.mobile.taste.CinethosTasteScreen
import app.cinethos.mobile.taste.TasteSampleTitle
import app.cinethos.mobile.taste.TasteUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenAcceptanceUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun TestHost(
        widthDp: Int,
        heightDp: Int,
        fontScale: Float,
        content: @Composable () -> Unit
    ) {
        val palette = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.DARK),
            systemIsDark = true
        )
        CinethosTheme(palette = palette) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 1f, fontScale = fontScale),
                LocalReducedMotionOverride provides true
            ) {
                Box(Modifier.width(widthDp.dp).height(heightDp.dp)) {
                    content()
                }
            }
        }
    }

    private fun string(resId: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId, *args)

    private fun sampleLibraryState(selectedStatus: LibraryStatusFilter = LibraryStatusFilter.ALL) = LibraryUiState(
        selectedStatus = selectedStatus,
        items = listOf(
            LibraryMediaItem(
                id = "test-1",
                title = "Bilim Kurgu ve Fantastik Macera: Çok Uzun Bir Türkçe Yapım Başlığı",
                year = "2024",
                primaryGenre = "Bilim Kurgu",
                format = LibraryMediaFormat.MOVIE,
                status = LibraryWatchStatus.WATCHING,
                matchPercent = 94,
                posterTop = Color(0xFFD97706),
                posterBottom = Color(0xFF451A03),
                note = "Uzun açıklama metni küçük ekranlarda taşmadan görünmeli.",
                addedOrder = 2
            )
        )
    )

    @Test
    fun auxiliaryScreensAboutSubscreensAndCollectionsPassAcceptanceMatrix() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(2f)
        var destination by mutableIntStateOf(0)
        composeRule.setContent {
            TestHost(width, height, scale) {
                when (destination) {
                    0 -> CinethosAuxiliaryRoute(page = AuxiliaryPage.SERIES, onBack = {})
                    1 -> CinethosAuxiliaryRoute(page = AuxiliaryPage.STATS, onBack = {})
                    2 -> CinethosAboutTheme {
                        ReleaseNotesScreen(entries = defaultReleaseNotes("0.1.0"), onBack = {})
                    }
                    3 -> CinethosAboutTheme {
                        FeedbackScreen(onBack = {}, onPreviewSubmit = {})
                    }
                    4 -> CinethosAboutTheme {
                        OpenSourceLicensesScreen(entries = previewFallbackLicenses(), onBack = {})
                    }
                    5 -> CinethosAboutTheme { TermsOfUseScreen(onBack = {}) }
                    6 -> CinethosAboutTheme { PrivacyDraftDocScreen(onBack = {}) }
                    else -> CinethosHomeCollectionScreen(
                        page = HomeCollectionPage.PERSONALIZED,
                        onBack = {},
                        onMediaClick = {}
                    )
                }
            }
        }

        val tags = listOf(
            "screen-auxiliary",
            "screen-auxiliary",
            "screen-release-notes",
            "screen-feedback",
            "screen-licenses",
            "screen-about-document",
            "screen-about-document",
            "screen-collection"
        )
        val configurations = listOf(
            Triple(320, 720, 2.0f),
            Triple(393, 720, 1.0f),
            Triple(600, 800, 1.5f),
            Triple(840, 400, 2.0f)
        )
        for (index in tags.indices) {
            for ((w, h, s) in configurations) {
                composeRule.runOnIdle {
                    destination = index
                    width = w
                    height = h
                    scale = s
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(tags[index]).assertIsDisplayed()
                composeRule.assertLayoutAcceptance(tags[index])
            }
        }
    }

    @Test
    fun libraryRemoveDialogIsUsableAtLargeFontAndLandscape() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(2f)
        var removedId by mutableStateOf<String?>(null)
        composeRule.setContent {
            TestHost(width, height, scale) {
                CinethosLibraryScreen(
                    state = sampleLibraryState(),
                    actions = LibraryActions(onRemoveItem = { removedId = it })
                )
            }
        }

        listOf(Triple(320, 720, 2.0f), Triple(840, 400, 2.0f)).forEach { (w, h, s) ->
            composeRule.runOnIdle {
                width = w
                height = h
                scale = s
            }
            composeRule.waitForIdle()
            composeRule.assertLayoutAcceptance("screen-library")

            composeRule.onNodeWithTag("library-list")
                .performScrollToNode(hasTestTag("library-item-status-test-1"))
            composeRule.onNodeWithTag("library-item-status-test-1")
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Kütüphaneden Kaldır").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Kütüphaneden kaldırılsın mı?").assertIsDisplayed()
            val titleBounds = composeRule.onNodeWithText("Kütüphaneden kaldırılsın mı?").getUnclippedBoundsInRoot()
            assertTrue("Dialog title must stay inside the screen width", titleBounds.left.value >= 0f && titleBounds.right.value <= w.toFloat())

            listOf("Kaldır", "İptal").forEach { label ->
                composeRule.onNodeWithText(label)
                    .assertIsDisplayed()
                    .assertHasClickAction()
                    .assertHeightIsAtLeast(48.dp)
                    .assertWidthIsAtLeast(48.dp)
            }
            composeRule.onNodeWithText("İptal").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Kütüphaneden kaldırılsın mı?").assertDoesNotExist()
        }
        assertTrue("Remove action must not fire when the dialog is dismissed", removedId == null)
    }

    @Test
    fun detailRatingAndTasteMatchDialogsRemainUsableOnCompactLargeFont() {
        var destination by mutableIntStateOf(0)
        val sampleTitle = TasteSampleTitle(
            id = "sample-1",
            title = "Uzun Bir Türkçe Film Başlığı: Bilim Kurgu ve Fantastik Macera",
            year = "2024",
            primaryGenre = "Bilim Kurgu ve Fantastik Macera",
            matchPercent = 94,
            posterTop = Color(0xFFD97706),
            posterBottom = Color(0xFF451A03)
        )
        composeRule.setContent {
            TestHost(320, 720, 2f) {
                if (destination == 0) {
                    CinethosDetailScreen()
                } else {
                    CinethosTasteScreen(
                        state = TasteUiState(
                            signatureTraits = listOf("Atmosferik", "Katmanlı kurgu"),
                            sampleTitles = listOf(sampleTitle)
                        )
                    )
                }
            }
        }

        composeRule.onNodeWithText("☆  Puanla").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Yapımı puanla").assertIsDisplayed()
        composeRule.onNodeWithText("Puanı kaydet").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Vazgeç")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Yapımı puanla").assertDoesNotExist()

        composeRule.runOnIdle { destination = 1 }
        composeRule.waitForIdle()
        val matchDescription = string(R.string.a11y_match_percent_details, 94)
        composeRule.onNodeWithTag("taste-list").performScrollToNode(hasContentDescription(matchDescription))
        composeRule.onNodeWithContentDescription(matchDescription).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Anladım")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Anladım").assertDoesNotExist()
    }

    @Test
    fun searchAndFeedbackFieldsWorkWithLargeFontAndExposePrimaryActions() {
        var destination by mutableIntStateOf(0)
        composeRule.setContent {
            TestHost(320, 720, 2f) {
                if (destination == 0) {
                    SearchScreen(onBack = {}, onResultClick = { _, _ -> })
                } else {
                    CinethosAboutTheme {
                        FeedbackScreen(onBack = {}, onPreviewSubmit = {})
                    }
                }
            }
        }

        composeRule.assertLayoutAcceptance("screen-search")
        composeRule.onNode(hasSetTextAction()).performClick().performTextInput("Bilim Kurgu")
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(string(R.string.a11y_clear_search))
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Film, dizi, oyuncu veya liste ara").assertIsDisplayed()

        composeRule.runOnIdle { destination = 1 }
        composeRule.waitForIdle()
        composeRule.assertLayoutAcceptance("screen-feedback")
        composeRule.onNode(hasSetTextAction()).performClick().performTextInput("Uzun geri bildirim metni")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Önizlemeyi göster")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
    }
}
