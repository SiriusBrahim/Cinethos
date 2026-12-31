package app.cinethos.mobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.UnavailableBackupGateway
import app.cinethos.mobile.ui.model.LibraryFilter
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.screens.BackupScreen
import app.cinethos.mobile.ui.screens.DetailScreen
import app.cinethos.mobile.ui.screens.DiscoverScreen
import app.cinethos.mobile.ui.screens.LibraryScreen
import app.cinethos.mobile.ui.screens.ProfileScreen
import app.cinethos.mobile.ui.screens.SettingsScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ScreenUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val matrix = FakeLocalStore.item(id = "603", title = "The Matrix").toMediaUi()
    private val dune = FakeLocalStore.item(id = "438631", title = "Dune", status = "watching")
        .toMediaUi()

    private fun setScreen(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent { CinethosTheme(ThemeMode.DARK) { content() } }
    }

    @Test
    fun discoverRendersCatalogContentWhenGatewayIsConfigured() {
        val gateway = FakeCatalogGateway.content(matrix, dune)
        setScreen {
            DiscoverScreen(
                catalog = gateway,
                onOpenItem = {},
                onOpenLibrary = {},
                onOpenBackup = {}
            )
        }

        compose.onNodeWithTag("discover_catalog").assertIsDisplayed()
        compose.onNodeWithText("2 yapım").assertIsDisplayed()
        compose.onNodeWithText("TMDB").assertIsDisplayed()
    }

    @Test
    fun discoverShowsHonestErrorWithRetry() {
        val gateway = FakeCatalogGateway(CatalogLoadState.Error("TMDB yanıt vermedi."))
        setScreen {
            DiscoverScreen(
                catalog = gateway,
                onOpenItem = {},
                onOpenLibrary = {},
                onOpenBackup = {}
            )
        }

        // P1.2: hata kalıcı olmadan önce sınırlı yeniden deneme yapılır.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("TMDB yanıt vermedi.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("TMDB yanıt vermedi.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Tekrar dene").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("TMDB yanıt vermedi.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("TMDB yanıt vermedi.").assertIsDisplayed()
    }

    @Test
    fun discoverOfflineStateKeepsLocalLibraryReachable() {
        setScreen {
            DiscoverScreen(
                catalog = FakeCatalogGateway(CatalogLoadState.Offline),
                onOpenItem = {},
                onOpenLibrary = {},
                onOpenBackup = {}
            )
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Şu an çevrimdışısın").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("discover_offline").assertIsDisplayed()
        compose.onNodeWithText("Şu an çevrimdışısın").assertIsDisplayed()
        compose.onNodeWithText("Tekrar dene").assertIsDisplayed()
    }

    @Test
    fun searchSeparatesLocalHitsFromRemoteConfiguration() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CinethosApp(store = FakeLocalStore(listOf(FakeLocalStore.item())))
            }
        }

        compose.onNodeWithTag("search_action").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("search_field").performTextInput("Matrix")
        compose.waitForIdle()

        compose.onNodeWithText("The Matrix").assertIsDisplayed()
        compose.onNodeWithTag("search_remote_not_configured").assertIsDisplayed()
    }

    @Test
    fun detailExposesStatusRatingAndBack() {
        var backPressed = false
        var watchStatus: String? = null
        var rating by mutableStateOf<Double?>(null)

        setScreen {
            DetailScreen(
                item = matrix,
                isSaved = true,
                onBack = { backPressed = true },
                onStatus = { watchStatus = it },
                onSpecialStatus = {},
                onRating = { rating = it },
                onAddToLibrary = {}
            )
        }

        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("İzleme durumu"))
        compose.onNode(hasText("İzleyeceğim") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals("watchlist", watchStatus)

        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("3"))
        compose.onNodeWithText("3").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(3.0, rating!!, 0.001)

        compose.onNodeWithTag("detail_screen").performScrollToIndex(0)
        compose.onNodeWithContentDescription("Geri").performClick()
        assertTrue(backPressed)
    }

    @Test
    fun unsavedRemoteDetailOffersLibraryAddInsteadOfFakeStatus() {
        var added = false
        setScreen {
            DetailScreen(
                item = dune,
                isSaved = false,
                onBack = {},
                onStatus = {},
                onSpecialStatus = {},
                onRating = {},
                onAddToLibrary = { added = true }
            )
        }

        compose.onNodeWithText("Bu yapım henüz kütüphanende değil").assertIsDisplayed()
        compose.onNodeWithText("Kütüphaneye ekle").performClick()
        assertTrue(added)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w720dp-h900dp-xhdpi")
    fun libraryFiltersStatusAndFallsBackToEmptyStatePerFilter() {
        val completed = FakeLocalStore
            .item(id = "1", title = "İzlenen Film", status = "completed")
            .toMediaUi()
        val planned = FakeLocalStore
            .item(id = "2", title = "Sıradaki Film", status = "watchlist")
            .toMediaUi()

        setScreen {
            LibraryScreen(
                items = listOf(completed, planned),
                onOpenItem = {},
                onOpenBackup = {},
                onOpenDiscover = {}
            )
        }

        compose.onNodeWithTag("library_grid").assertIsDisplayed()
        // Kart üzerindeki durum etiketi de aynı metni taşır; filtre çipini hedefle.
        compose.onAllNodesWithText(LibraryFilter.COMPLETED.label)[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1 kayıt").assertIsDisplayed()

        compose.onAllNodesWithText(LibraryFilter.HIDDEN.label)[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("library_filtered_empty").assertIsDisplayed()
    }

    @Test
    fun emptyLibraryExplainsBackupInsteadOfShowingBrokenGrid() {
        setScreen {
            LibraryScreen(
                items = emptyList(),
                onOpenItem = {},
                onOpenBackup = {},
                onOpenDiscover = {},
                catalogConfigured = false
            )
        }

        compose.onNodeWithTag("library_empty").assertIsDisplayed()
        compose.onNodeWithText("Kütüphanen henüz boş").assertIsDisplayed()
        compose.onNodeWithTag("library_grid").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w720dp-h900dp-xhdpi")
    fun profileScreenDoesNotExposeProfileSwitchOrCreationControls() {
        setScreen {
            ProfileScreen(
                profiles = listOf(FakeLocalStore.testProfile),
                activeProfileId = FakeLocalStore.testProfile.profileId,
                themeMode = ThemeMode.DARK,
                onThemeMode = {},
                catalogConfigured = false,
                itemCount = 1,
                onOpenSettings = {},
                onOpenBackup = {}
            )
        }

        compose.onNodeWithText("＋ Yeni profil oluştur").assertDoesNotExist()
        compose.onNodeWithTag("create_profile_dialog").assertDoesNotExist()
        compose.onNodeWithText("Profil").assertIsDisplayed()
    }
    @Test
    fun settingsStatesCatalogIsNotConfiguredAndThemeIsSelectable() {
        var theme: ThemeMode? = null
        setScreen {
            SettingsScreen(
                themeMode = ThemeMode.DARK,
                onThemeMode = { theme = it },
                profileCount = 1,
                itemCount = 3,
                catalogConfigured = false,
                onOpenBackup = {}
            )
        }

        compose.onNodeWithTag("settings_catalog_status").assertIsDisplayed()
        compose.onAllNodesWithText("TMDB yapılandırılmadı")[0].assertIsDisplayed()
        compose.onAllNodesWithText(ThemeMode.LIGHT.label)[0].performClick()
        assertEquals(ThemeMode.LIGHT, theme)
    }

    @Test
    fun unavailableBackupGatewayDisablesFileActionsButKeepsData() {
        setScreen { BackupScreen(gateway = UnavailableBackupGateway()) }

        compose.onNodeWithTag("backup_screen").assertIsDisplayed()
        compose.onNodeWithText("Yedekleme altyapısı etkin değil").assertIsDisplayed()
        compose.onNodeWithTag("backup_export_button").assertIsNotEnabled()
        compose.onNodeWithTag("backup_import_button").assertIsNotEnabled()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w900dp-h800dp-xhdpi")
    fun wideScreensUseNavigationRailInsteadOfBottomBar() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CinethosApp(
                    store = FakeLocalStore(listOf(FakeLocalStore.item())),
                    catalog = FakeCatalogGateway.content(matrix)
                )
            }
        }

        compose.onNodeWithTag("navigation_rail").assertIsDisplayed()
        compose.onNodeWithTag("bottom_navigation").assertDoesNotExist()
        compose.onNodeWithTag("nav_discover").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("discover_catalog").assertIsDisplayed()
    }
}
