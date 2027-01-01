package app.cinethos.mobile

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.about.AboutMetadata
import app.cinethos.mobile.about.CinethosAboutScreen
import app.cinethos.mobile.explore.CinethosExploreScreen
import app.cinethos.mobile.explore.ExploreUiState
import app.cinethos.mobile.feature.search.SearchScreen
import app.cinethos.mobile.taste.CinethosTasteScreen
import app.cinethos.mobile.taste.TasteSampleTitle
import app.cinethos.mobile.taste.TasteUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Captures real Compose renders of the primary screens in Light, Dark and OLED modes
 * at the same size, density, font scale and sample data. Files are written to the app's
 * external media directory (falling back to internal files) so the CI script can pull
 * them from the emulator, then upload them as an artifact.
 */
@RunWith(AndroidJUnit4::class)
class ThemeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun libraryState(selectedStatus: LibraryStatusFilter = LibraryStatusFilter.ALL) = LibraryUiState(
        selectedStatus = selectedStatus,
        items = listOf(
            LibraryMediaItem(
                id = "shot-1",
                title = "Bilim Kurgu ve Fantastik Macera: Çok Uzun Bir Türkçe Yapım Başlığı",
                year = "2024",
                primaryGenre = "Bilim Kurgu",
                format = LibraryMediaFormat.MOVIE,
                status = LibraryWatchStatus.WATCHING,
                matchPercent = 94,
                posterTop = androidx.compose.ui.graphics.Color(0xFFD97706),
                posterBottom = androidx.compose.ui.graphics.Color(0xFF451A03),
                note = "Uzun açıklama metni küçük ekranlarda taşmadan görünmeli.",
                addedOrder = 2
            ),
            LibraryMediaItem(
                id = "shot-2",
                title = "Uzun Dizi Adı: İkinci Sezon ve Sonrası",
                year = "2022",
                primaryGenre = "Gerilim",
                format = LibraryMediaFormat.TV,
                status = LibraryWatchStatus.WATCHED,
                matchPercent = 81,
                posterTop = androidx.compose.ui.graphics.Color(0xFF0F766E),
                posterBottom = androidx.compose.ui.graphics.Color(0xFF090D16),
                addedOrder = 1
            )
        )
    )

    private fun sampleTitle() = TasteSampleTitle(
        id = "sample-1",
        title = "Uzun Bir Türkçe Film Başlığı: Bilim Kurgu ve Fantastik Macera",
        year = "2024",
        primaryGenre = "Bilim Kurgu ve Fantastik Macera",
        matchPercent = 94,
        posterTop = androidx.compose.ui.graphics.Color(0xFFD97706),
        posterBottom = androidx.compose.ui.graphics.Color(0xFF451A03)
    )

    private fun screens(): List<Pair<String, @Composable () -> Unit>> = listOf(
        "home" to { CinethosHomeScreen() },
        "library" to { CinethosLibraryScreen(state = libraryState()) },
        "library_filtered" to { CinethosLibraryScreen(state = libraryState(LibraryStatusFilter.WATCHING)) },
        "library_empty" to { CinethosLibraryScreen(state = LibraryUiState()) },
        "taste" to {
            CinethosTasteScreen(
                state = TasteUiState(
                    signatureTraits = listOf("Atmosferik", "Katmanlı kurgu"),
                    sampleTitles = listOf(sampleTitle())
                )
            )
        },
        "explore" to {
            CinethosExploreScreen(
                state = ExploreUiState(),
                moods = emptyList(),
                genres = emptyList()
            )
        },
        "profile" to { CinethosProfileScreen(state = ProfileUiState()) },
        "detail" to { CinethosDetailScreen() },
        "series_detail" to {
            CinethosSeriesDetailScreen(state = seriesDetailUi("Dune Evreni"), onBack = {}, onEntryClick = {})
        },
        "search" to { SearchScreen(onBack = {}, onResultClick = { _, _ -> }) },
        "settings" to {
            CinethosSettingsFlow(
                back = {},
                profileDisplayName = "Uzun Kullanıcı Adı Deneme Profili",
                profileHandle = "@uzun.kullanici.adi",
                profileBio = "Uzun biyografi metni.",
                onProfilePreviewUpdated = { _, _, _ -> },
                themeSettings = CinethosThemeSettings(),
                onAppearanceModeChange = {},
                onAccentPaletteChange = {}
            )
        },
        "operations" to { CinethosOperationsCenter() },
        "about" to {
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
    )

    @Test
    fun capturePrimaryScreensInLightDarkAndOledModes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val baseDir = context.getExternalMediaDirs().firstOrNull() ?: context.filesDir
        val outputDir = File(baseDir, "screenshots").apply { mkdirs() }
        outputDir.listFiles()?.forEach { it.delete() }

        val screenList = screens()
        val appearanceState = mutableStateOf(CinethosAppearanceMode.LIGHT)
        val screenIndexState = mutableIntStateOf(0)

        composeRule.setContent {
            val appearance = appearanceState.value
            val palette = resolveCinethosPalette(
                CinethosThemeSettings(appearanceMode = appearance),
                systemIsDark = appearance != CinethosAppearanceMode.LIGHT
            )
            CinethosTheme(palette = palette) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = 1f, fontScale = 1f),
                    LocalReducedMotionOverride provides true
                ) {
                    Box(
                        Modifier
                            .size(393.dp, 852.dp)
                            .background(palette.background)
                            .testTag("screenshot-root")
                    ) {
                        screenList[screenIndexState.value].second()
                    }
                }
            }
        }

        listOf(
            CinethosAppearanceMode.LIGHT,
            CinethosAppearanceMode.DARK,
            CinethosAppearanceMode.OLED
        ).forEach { mode ->
            for (index in screenList.indices) {
                composeRule.runOnIdle {
                    appearanceState.value = mode
                    screenIndexState.value = index
                }
                composeRule.waitForIdle()
                val bitmap = composeRule.onNodeWithTag("screenshot-root").captureToImage().asAndroidBitmap()
                val file = File(outputDir, "${screenList[index].first}_${mode.name.lowercase()}.png")
                file.outputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                bitmap.recycle()
            }
        }

        val expected = screenList.size * 3
        val captured = outputDir.listFiles { file -> file.extension == "png" }?.size ?: 0
        assertTrue("Expected $expected screenshots, captured $captured", captured == expected)
    }
}
