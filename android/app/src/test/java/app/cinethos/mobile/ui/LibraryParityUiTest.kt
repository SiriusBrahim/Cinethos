package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.components.CustomItemForm
import app.cinethos.mobile.ui.components.PosterCard
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.CustomItemDraft
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.screens.SearchScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Faz 2/C–E — kart verisi, özel içerik diyaloğu ve arama tekrar deneme.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class LibraryParityUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun media() = MediaUi(
        key = "tv:1399",
        profileId = "PROFILE-A",
        mediaType = "tv",
        mediaId = "1399",
        title = "Game of Thrones",
        originalTitle = "Game of Thrones",
        year = "2011",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 9.2,
        genres = listOf("Dram", "Fantastik", "Macera"),
        cast = emptyList(),
        runtimeMinutes = 57,
        seasonCount = 8,
        watchStatus = WatchStatus.WATCHING,
        personalRating = 9.0,
        specialStatus = null,
        updatedAt = "2026-12-01T10:00:00.000Z",
        releaseStatus = null,
        airDate = "2011-04-17",
        numberOfEpisodes = 73,
        episodesWatched = 20,
        seasonProgress = mapOf(1 to 10, 2 to 10),
        currentSeason = 3
    )

    @Test
    fun posterCardShowsOnlyRealCardData() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                PosterCard(item = media(), onClick = {}, width = 180.dp)
            }
        }

        // Kart semantiği birleştirildiği için alt düğümler birleştirilmemiş ağaçta aranır.
        compose.onNodeWithTag("poster_meta_tv:1399", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("poster_genres_tv:1399", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Dram, Fantastik", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithText("57 dk", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithTag("poster_personal_rating_tv:1399", useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithText("★ 9/10", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("poster_progress_tv:1399", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("S3 · 20/73 bölüm · %27", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun posterCardOmitsMissingDataInsteadOfInventingIt() {
        val bare = media().copy(
            genres = emptyList(),
            runtimeMinutes = null,
            personalRating = null,
            numberOfEpisodes = null,
            episodesWatched = null,
            currentSeason = null
        )
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                PosterCard(item = bare, onClick = {})
            }
        }

        compose.onNodeWithTag("poster_meta_tv:1399", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodes(hasText("★", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().let {
                assertEquals("Kişisel puan yoksa gösterilmemeli", 0, it.size)
            }
    }

    @Test
    fun customDialogBlocksInvalidPosterAndSavesAValidDraft() {
        var saved: CustomItemDraft? = null
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CustomItemForm(onCancel = {}, onSave = { saved = it })
            }
        }

        compose.onNodeWithTag("custom_title_field").performTextInput("Kendi Filmi")
        compose.onNodeWithTag("custom_poster_field").performTextInput("http://example.com/p.jpg")
        compose.onNodeWithTag("custom_item_save").performClick()

        assertNull("Geçersiz poster kaydedilmemeli", saved)
        compose.onNodeWithText("Poster adresi HTTPS olmalıdır.").assertIsDisplayed()

        compose.onNodeWithTag("custom_poster_field").performTextClearance()
        compose.onNodeWithTag("custom_poster_field").performTextInput("https://example.com/p.jpg")
        compose.onNodeWithTag("custom_type_tv").performClick()
        compose.onNodeWithTag("custom_status_completed").performClick()
        compose.onNodeWithTag("custom_item_save").performClick()

        assertEquals("Kendi Filmi", saved?.title)
        assertEquals("tv", saved?.mediaType)
        assertEquals(WatchStatus.COMPLETED, saved?.status)
        assertEquals("https://example.com/p.jpg", saved?.posterUrl)
    }

    @Test
    fun customDialogCancelWritesNothing() {
        var saved: CustomItemDraft? = null
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CustomItemForm(initial = CustomItemDraft(title = "Taslak"), onCancel = {}, onSave = { saved = it })
            }
        }
        compose.onNodeWithTag("custom_item_cancel").performClick()
        assertNull(saved)
    }

    @Test
    fun searchErrorOffersRetryAndRecovers() {
        val gateway = FlakySearchGateway()
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                SearchScreen(
                    items = emptyList(),
                    catalog = gateway,
                    onOpenLocal = {},
                    onOpenRemote = {},
                    onOpenBackup = {}
                )
            }
        }

        compose.onNodeWithTag("search_field").performTextInput("Interstellar")
        compose.waitUntil(5_000) { gateway.searchCalls == 1 }
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("TMDB yanıt vermedi.")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Tekrar dene").performClick()
        compose.waitUntil(5_000) { gateway.searchCalls == 2 }
        assertEquals("Aynı sorgu yeniden çalıştırılmalı", 2, gateway.searchCalls)
    }
}

/** İlk aramada hata, ikinci aramada içerik döndüren ağ geçidi. */
private class FlakySearchGateway : CatalogGateway {
    var searchCalls = 0

    override val isConfigured: Boolean = true

    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        genreId: Int?
    ): CatalogLoadState = CatalogLoadState.Empty()

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState {
        searchCalls++
        return if (searchCalls == 1) {
            SearchLoadState.Error("TMDB yanıt vermedi.")
        } else {
            SearchLoadState.Content(
                listOf(
                    MediaUi(
                        key = "movie:157336",
                        profileId = "",
                        mediaType = "movie",
                        mediaId = "157336",
                        title = "Interstellar",
                        originalTitle = null,
                        year = "2014",
                        overview = "",
                        tagline = null,
                        posterPath = null,
                        backdropPath = null,
                        voteAverage = 8.4,
                        genres = emptyList(),
                        cast = emptyList(),
                        runtimeMinutes = null,
                        seasonCount = null,
                        watchStatus = "",
                        personalRating = null,
                        specialStatus = null,
                        updatedAt = null,
                        releaseStatus = null
                    )
                )
            )
        }
    }
}
