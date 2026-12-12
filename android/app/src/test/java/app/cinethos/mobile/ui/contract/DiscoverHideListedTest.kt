package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.buildLibraryIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 4 — "Listemdekileri Gizle" davranış kuralları: kutucuk yalnız göründüğü
 * listelerde uygulanır ve gizleme sonrası sayfa 20'ye tamamlanır.
 */
class DiscoverHideListedTest {

    private fun media(id: String) = MediaUi(
        key = "movie:$id",
        profileId = "",
        mediaType = "movie",
        mediaId = id,
        title = "Yapım $id",
        originalTitle = null,
        year = "2026",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 7.0,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        genreIds = emptyList()
    )

    @Test
    fun hideListedIsAvailableOnlyForHtmlCategories() {
        assertTrue(isHideListedAvailable("popular"))
        assertTrue(isHideListedAvailable("top_rated"))
        assertFalse(isHideListedAvailable("now_playing"))
        assertFalse(isHideListedAvailable("upcoming"))
        assertFalse(isHideListedAvailable("airing_today"))
    }

    @Test
    fun filterIsNotAppliedWhereTheCheckboxIsHidden() {
        val items = listOf(media("1"), media("2"))
        val index = buildLibraryIndex(listOf(media("1").copy(watchStatus = "completed")))

        assertEquals(
            listOf("movie:1", "movie:2"),
            filterListedDiscoverItems(items, index, false).map { it.key }
        )
        assertEquals(
            listOf("movie:2"),
            filterListedDiscoverItems(items, index, true).map { it.key }
        )
    }

    @Test
    fun nextPageIsRequestedWhenHidingLeavesTheGridShort() {
        assertTrue(
            shouldRequestMoreDiscoverPage(
                visibleCount = 4,
                hasMore = true,
                loadingMore = false,
                hideListedItems = true,
                filterId = "popular"
            )
        )
    }

    @Test
    fun nextPageIsNotRequestedWhenTheGridIsFull() {
        assertFalse(
            shouldRequestMoreDiscoverPage(
                visibleCount = DISCOVER_PAGE_TARGET,
                hasMore = true,
                loadingMore = false,
                hideListedItems = true,
                filterId = "popular"
            )
        )
    }

    @Test
    fun nextPageIsNotRequestedWithoutHidingOrWithMorePages() {
        val shortGrid = 3
        assertFalse(
            shouldRequestMoreDiscoverPage(shortGrid, true, false, false, "popular")
        )
        assertFalse(
            shouldRequestMoreDiscoverPage(shortGrid, true, false, true, "upcoming")
        )
        assertFalse(
            shouldRequestMoreDiscoverPage(shortGrid, false, false, true, "popular")
        )
        assertFalse(
            shouldRequestMoreDiscoverPage(shortGrid, true, true, true, "popular")
        )
    }
}
