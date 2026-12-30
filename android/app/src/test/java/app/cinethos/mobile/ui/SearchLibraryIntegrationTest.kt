package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.components.LibraryActionList
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.buildLibraryIndex
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.screens.DiscoverScreen
import app.cinethos.mobile.ui.screens.SearchScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class SearchLibraryIntegrationTest {

    @get:Rule
    val compose = createComposeRule()

    private val saved = FakeLocalStore
        .item(id = "157336", title = "Interstellar", status = "completed")
        .toMediaUi()

    private fun remotePreview(base: MediaUi) = base.copy(
        profileId = "",
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        key = base.key
    )

    @Test
    fun tmdbResultForASavedTitleIsMarkedAsWatched() {
        val gateway = FakeCatalogGateway(
            discoverState = CatalogLoadState.Idle,
            searchState = SearchLoadState.Content(listOf(remotePreview(saved)))
        )
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                SearchScreen(
                    items = listOf(saved),
                    catalog = gateway,
                    onOpenLocal = {},
                    onOpenRemote = {},
                    onOpenBackup = {},
                    libraryIndex = buildLibraryIndex(listOf(saved))
                )
            }
        }

        compose.onNodeWithTag("search_field").performTextInput("Interstellar")
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasTextSafely("Kütüphanede")).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Kütüphanede").assertIsDisplayed()
        compose.onNodeWithText(WatchStatus.label(WatchStatus.COMPLETED)).assertIsDisplayed()
    }

    @Test
    fun actionsSheetOffersAllFourListStatesAndHide() {
        var status: String? = null
        var special: String? = null
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryActionList(
                    item = remotePreview(saved),
                    isSaved = false,
                    onDismiss = {},
                    onStatus = { status = it },
                    onSpecialStatus = { special = it }
                )
            }
        }

        compose.onNodeWithTag("action_watching").assertIsDisplayed().performClick()
        assertEquals(WatchStatus.WATCHING, status)

        compose.onNodeWithTag("action_hide").assertIsDisplayed().performClick()
        assertEquals(WatchStatus.HIDDEN, special)
    }

    @Test
    fun forYouTabRendersPersonalisedGridAndRespectsMovieFilter() {
        val recommendation = RecommendationItem(
            media = remotePreview(saved).copy(title = "Arrival", key = "movie:329865", mediaId = "329865"),
            score = 0.87,
            reasons = listOf("Tür uyumu", "Kalite")
        )
        val gateway = FakeCatalogGateway(
            discoverState = CatalogLoadState.Idle,
            searchState = SearchLoadState.NotConfigured,
            forYouState = RecommendationLoadState.Content(listOf(recommendation))
        )
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                DiscoverScreen(
                    catalog = gateway,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onOpenBackup = {},
                    profileId = FakeLocalStore.testProfile.profileId
                )
            }
        }

        compose.onNodeWithTag("discover_for_you_grid").assertIsDisplayed()
        compose.onNodeWithText("Arrival").assertIsDisplayed()
        compose.onNodeWithText("1 öneri · Film").assertIsDisplayed()
        compose.onNodeWithTag("for_you_refresh").assertIsDisplayed()
    }

    private fun hasTextSafely(value: String) =
        androidx.compose.ui.test.hasText(value, substring = true)
}
