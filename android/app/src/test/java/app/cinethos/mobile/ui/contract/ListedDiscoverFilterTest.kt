package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.buildLibraryIndex
import org.junit.Assert.assertEquals
import org.junit.Test

/** Faz 4 — keşfet "Listemdekileri Gizle": yerel kütüphanede kayıtlı yapımı katalogdan çıkar. */
class ListedDiscoverFilterTest {

    private fun catalogItem(id: String, type: String = "movie") = MediaUi(
        key = "$type:$id",
        profileId = "",
        mediaType = type,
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

    private fun libraryItem(id: String, type: String = "movie") = catalogItem(id, type).copy(
        watchStatus = "completed"
    )

    @Test
    fun disabledKeepsEveryItem() {
        val items = listOf(catalogItem("1"), catalogItem("2"))
        val index = buildLibraryIndex(listOf(libraryItem("1")))

        assertEquals(items, filterListedDiscoverItems(items, index, false))
    }

    @Test
    fun enabledRemovesRegisteredItems() {
        val items = listOf(catalogItem("1"), catalogItem("2"), catalogItem("3"))
        val index = buildLibraryIndex(listOf(libraryItem("1"), libraryItem("3")))

        assertEquals(listOf("movie:2"), filterListedDiscoverItems(items, index, true).map { it.key })
    }

    @Test
    fun enabledKeepsAllWhenLibraryEmpty() {
        val items = listOf(catalogItem("1"), catalogItem("2"))
        val index = LibraryIndex.EMPTY

        assertEquals(items, filterListedDiscoverItems(items, index, true))
    }

    @Test
    fun enabledMatchesByType() {
        val items = listOf(catalogItem("1", "movie"), catalogItem("1", "tv"))
        val index = buildLibraryIndex(listOf(libraryItem("1", "movie")))

        assertEquals(listOf("tv:1"), filterListedDiscoverItems(items, index, true).map { it.key })
    }
}
