package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.components.LibraryActionList
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Faz 4 daraltılmış dilim: "+1 bölüm" satırı yalnız kayıtlı dizide görünür. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class EpisodeAdvanceUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun item(type: String = "tv") = MediaUi(
        key = "$type:1399",
        profileId = "PROFILE-A",
        mediaType = type,
        mediaId = "1399",
        title = "Game of Thrones",
        originalTitle = null,
        year = "2011",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = WatchStatus.WATCHING,
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        seasonProgress = mapOf(1 to 2),
        currentSeason = 1
    )

    @Test
    fun savedShowOffersAdvanceEpisodeAndReportsTheTap() {
        var advanced = false
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryActionList(
                    item = item(),
                    isSaved = true,
                    onDismiss = {},
                    onStatus = {},
                    onSpecialStatus = {},
                    onAdvanceEpisode = { advanced = true }
                )
            }
        }

        compose.onNodeWithTag("action_advance_episode").assertIsDisplayed().performClick()
        assertTrue(advanced)
    }

    @Test
    fun movieDoesNotOfferAdvanceEpisode() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryActionList(
                    item = item(type = "movie"),
                    isSaved = true,
                    onDismiss = {},
                    onStatus = {},
                    onSpecialStatus = {},
                    onAdvanceEpisode = {}
                )
            }
        }
        compose.onNodeWithTag("action_advance_episode").assertDoesNotExist()
    }

    @Test
    fun unsavedShowDoesNotOfferAdvanceEpisode() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryActionList(
                    item = item(),
                    isSaved = false,
                    onDismiss = {},
                    onStatus = {},
                    onSpecialStatus = {},
                    onAdvanceEpisode = {}
                )
            }
        }
        compose.onNodeWithTag("action_advance_episode").assertDoesNotExist()
    }

    @Test
    fun missingCallbackHidesTheRow() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryActionList(
                    item = item(),
                    isSaved = true,
                    onDismiss = {},
                    onStatus = {},
                    onSpecialStatus = {}
                )
            }
        }
        compose.onNodeWithTag("action_advance_episode").assertDoesNotExist()
    }
}
