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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.about.AboutMetadata
import app.cinethos.mobile.about.CinethosAboutScreen
import app.cinethos.mobile.explore.CinethosExploreScreen
import app.cinethos.mobile.explore.ExploreUiState
import app.cinethos.mobile.feature.search.SearchScreen
import app.cinethos.mobile.taste.CinethosTasteScreen
import app.cinethos.mobile.taste.TasteSampleTitle
import app.cinethos.mobile.taste.TasteUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResponsiveUiMatrixTest {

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

    private fun sampleLibraryState() = LibraryUiState(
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
            ),
            LibraryMediaItem(
                id = "test-2",
                title = "Uzun Dizi Adı: İkinci Sezon ve Sonrası",
                year = "2022",
                primaryGenre = "Gerilim",
                format = LibraryMediaFormat.TV,
                status = LibraryWatchStatus.PLANNED,
                matchPercent = 81,
                posterTop = Color(0xFF0F766E),
                posterBottom = Color(0xFF090D16),
                addedOrder = 1
            )
        )
    )

    @Test
    fun collectionScreensCoverPhoneWidthsAndFontScales() {
        var width by mutableIntStateOf(320)
        var scale by mutableFloatStateOf(1f)
        var page by mutableStateOf(HomeCollectionPage.PERSONALIZED)
        composeRule.setContent {
            TestHost(width, 720, scale) {
                CinethosHomeCollectionScreen(page = page, onBack = {}, onMediaClick = {})
            }
        }

        val widths = listOf(320, 360, 393, 412)
        val scales = listOf(1.0f, 1.3f, 1.5f, 2.0f)
        for (w in widths) {
            for (s in scales) {
                composeRule.runOnIdle {
                    width = w
                    scale = s
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("screen-collection").assertIsDisplayed()
                composeRule.assertLayoutAcceptance("screen-collection")
            }
        }

        for (p in HomeCollectionPage.entries) {
            composeRule.runOnIdle {
                page = p
                width = 320
                scale = 2.0f
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen-collection").assertIsDisplayed()
            composeRule.assertLayoutAcceptance("screen-collection")
        }
    }

    @Test
    fun collectionScreensCoverTabletLandscapeAndLargeFont() {
        var width by mutableIntStateOf(600)
        var height by mutableIntStateOf(800)
        var scale by mutableFloatStateOf(2f)
        var page by mutableStateOf(HomeCollectionPage.UNIVERSES)
        composeRule.setContent {
            TestHost(width, height, scale) {
                CinethosHomeCollectionScreen(page = page, onBack = {}, onMediaClick = {})
            }
        }

        val configurations = listOf(
            Triple(600, 800, 1.5f),
            Triple(840, 400, 2.0f),
            Triple(840, 800, 1.0f)
        )
        val pages = listOf(HomeCollectionPage.UNIVERSES, HomeCollectionPage.RECENT)
        for ((w, h, s) in configurations) {
            for (p in pages) {
                composeRule.runOnIdle {
                    width = w
                    height = h
                    scale = s
                    page = p
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("screen-collection").assertIsDisplayed()
                composeRule.assertLayoutAcceptance("screen-collection")
            }
        }
    }

    @Test
    fun libraryScreenCoversPhoneTabletLargeFontAndEmptyState() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(1f)
        var state by mutableStateOf(sampleLibraryState())
        composeRule.setContent {
            TestHost(width, height, scale) {
                CinethosLibraryScreen(state = state)
            }
        }

        for (w in listOf(320, 360, 393, 412)) {
            for (s in listOf(1.0f, 2.0f)) {
                composeRule.runOnIdle {
                    width = w
                    height = 720
                    scale = s
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("screen-library").assertIsDisplayed()
                composeRule.assertLayoutAcceptance("screen-library")
            }
        }

        composeRule.runOnIdle {
            width = 600
            height = 800
            scale = 1.5f
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen-library").assertIsDisplayed()
        composeRule.assertLayoutAcceptance("screen-library")
        composeRule.onNodeWithTag("library-wide-row").assertIsDisplayed()

        composeRule.runOnIdle {
            state = LibraryUiState(items = emptyList())
            width = 320
            height = 720
            scale = 2.0f
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen-library").assertIsDisplayed()
        composeRule.assertLayoutAcceptance("screen-library")
    }

    @Test
    fun homeAndDetailScreensCoverPhoneAndLandscapeLargeFont() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(2f)
        var showDetail by mutableStateOf(false)
        composeRule.setContent {
            TestHost(width, height, scale) {
                if (showDetail) {
                    CinethosDetailScreen()
                } else {
                    CinethosHomeScreen()
                }
            }
        }

        val configurations = listOf(
            Triple(320, 720, 2.0f),
            Triple(360, 720, 1.0f),
            Triple(412, 720, 1.5f),
            Triple(840, 400, 2.0f)
        )
        for ((w, h, s) in configurations) {
            composeRule.runOnIdle {
                showDetail = false
                width = w
                height = h
                scale = s
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen-home").assertIsDisplayed()
            composeRule.assertLayoutAcceptance("screen-home")
        }

        for ((w, h, s) in configurations) {
            composeRule.runOnIdle {
                showDetail = true
                width = w
                height = h
                scale = s
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen-detail").assertIsDisplayed()
            composeRule.assertLayoutAcceptance("screen-detail")
        }
    }

    @Test
    fun tasteExploreProfileSeriesSearchSettingsAndOperationsRenderOnPhoneAndLandscape() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(2f)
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
            TestHost(width, height, scale) {
                when (destination) {
                    0 -> CinethosTasteScreen(
                        state = TasteUiState(
                            signatureTraits = listOf("Atmosferik", "Katmanlı kurgu"),
                            sampleTitles = listOf(sampleTitle)
                        )
                    )
                    1 -> CinethosExploreScreen(
                        state = ExploreUiState(),
                        moods = emptyList(),
                        genres = emptyList()
                    )
                    2 -> CinethosProfileScreen(state = ProfileUiState())
                    3 -> CinethosSeriesDetailScreen(
                        state = seriesDetailUi("Dune Evreni"),
                        onBack = {},
                        onEntryClick = {}
                    )
                    4 -> SearchScreen(onBack = {}, onResultClick = { _, _ -> })
                    5 -> CinethosSettingsFlow(
                        back = {},
                        profileDisplayName = "Uzun Kullanıcı Adı Deneme Profili",
                        profileHandle = "@uzun.kullanici.adi",
                        profileBio = "Uzun biyografi metni.",
                        onProfilePreviewUpdated = { _, _, _ -> },
                        themeSettings = CinethosThemeSettings(),
                        onAppearanceModeChange = {},
                        onAccentPaletteChange = {}
                    )
                    else -> CinethosOperationsCenter()
                }
            }
        }

        val tags = listOf(
            "screen-taste",
            "screen-explore",
            "screen-profile",
            "screen-series-detail",
            "screen-search",
            "screen-settings",
            "screen-operations"
        )
        val configurations = listOf(
            Triple(320, 720, 2.0f),
            Triple(393, 720, 1.0f),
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
    fun aboutScreenCoversNarrowLargeFontAndWideLayout() {
        var width by mutableIntStateOf(320)
        var height by mutableIntStateOf(720)
        var scale by mutableFloatStateOf(2f)
        composeRule.setContent {
            TestHost(width, height, scale) {
                CinethosAboutScreen(
                    metadata = AboutMetadata(),
                    licenseCount = 6,
                    onBack = {},
                    onCheckUpdates = {},
                    onOpenReleaseNotes = {},
                    onBuildCopied = {},
                    onLinkAction = { _, _, _ -> },
                    onNavigate = {}
                )
            }
        }

        val configurations = listOf(
            Triple(320, 720, 2.0f),
            Triple(412, 720, 1.3f),
            Triple(840, 400, 2.0f)
        )
        for ((w, h, s) in configurations) {
            composeRule.runOnIdle {
                width = w
                height = h
                scale = s
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen-about").assertIsDisplayed()
            composeRule.assertLayoutAcceptance("screen-about")
        }
    }
}
