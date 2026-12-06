package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.SearchMerger
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.buildLibraryIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 2/B — yerel + TMDB arama birleşimi.
 *
 * Yerel ve TMDB bölümleri ayrı kaynakları gösterir; TMDB sonucu yerel kayıtla
 * eşleştiğinde kütüphane durumu korunur. Film/dizi kimlikleri ayrıdır.
 */
class SearchMergeTest {

    private fun media(
        type: String = "movie",
        id: String = "157336",
        title: String = "Interstellar",
        status: String = "",
        special: String? = null,
        originalTitle: String? = null
    ) = MediaUi(
        key = "$type:$id",
        profileId = if (status.isBlank()) "" else "PROFILE-A",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = originalTitle,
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
        watchStatus = status,
        personalRating = null,
        specialStatus = special,
        updatedAt = null,
        releaseStatus = null
    )

    private fun index(vararg items: MediaUi): LibraryIndex = buildLibraryIndex(items.toList())

    @Test
    fun remoteMatchOfALibraryRecordRemainsVisibleAndIsMarkedFromLibrary() {
        val local = media(status = WatchStatus.COMPLETED)
        val remote = media()

        val results = SearchMerger.merge(
            allItems = listOf(local),
            query = "Interstellar",
            mediaType = null,
            libraryIndex = index(local),
            remote = listOf(remote)
        )

        assertEquals(1, results.local.size)
        assertEquals("TMDB bölümü de sonucu göstermeli", 1, results.remote.size)
        assertEquals(WatchStatus.COMPLETED, results.local.single().watchStatus)
        assertEquals(WatchStatus.COMPLETED, results.remote.single().watchStatus)
    }

    @Test
    fun englishOriginalTitleMatchesTurkishLibraryRecord() {
        val local = media(title = "Başlangıç", originalTitle = "Inception", status = WatchStatus.COMPLETED)
        val results = SearchMerger.merge(
            allItems = listOf(local),
            query = "Inception",
            mediaType = "movie",
            libraryIndex = index(local),
            remote = listOf(media(title = "Inception"))
        )
        assertEquals(1, results.local.size)
        assertEquals(1, results.remote.size)
        assertEquals(WatchStatus.COMPLETED, results.remote.single().watchStatus)
    }

    @Test
    fun sameNumericIdInMovieAndTvStaysSeparate() {
        val movie = media(type = "movie", id = "1399", title = "Same Id")
        val tv = media(type = "tv", id = "1399", title = "Same Id")
        val remoteMovie = media(type = "movie", id = "1399", title = "Same Id")
        val remoteTv = media(type = "tv", id = "1399", title = "Same Id")

        val results = SearchMerger.merge(
            allItems = listOf(movie),
            query = "Same Id",
            mediaType = null,
            libraryIndex = index(movie),
            remote = listOf(remoteMovie, remoteTv)
        )

        assertEquals(1, results.local.size)
        assertEquals(2, results.remote.size)
        assertEquals(WatchStatus.COMPLETED, results.remote.first { it.mediaType == "movie" }.watchStatus)
        assertEquals("tv", results.remote.first { it.mediaType == "tv" }.mediaType)
    }

    @Test
    fun duplicatedRemoteRowsAreCollapsed() {
        val first = media(id = "603", title = "The Matrix")
        val second = media(id = "603", title = "The Matrix")
        val results = SearchMerger.merge(
            allItems = emptyList(),
            query = "Matrix",
            mediaType = null,
            libraryIndex = LibraryIndex.EMPTY,
            remote = listOf(first, second)
        )
        assertEquals(1, results.remote.size)
    }

    @Test
    fun mediaTypeFilterAppliesToBothSides() {
        val localMovie = media(type = "movie", id = "1", title = "Dune")
        val localTv = media(type = "tv", id = "2", title = "Dune")
        val remoteTv = media(type = "tv", id = "3", title = "Dune: Part Two")

        val results = SearchMerger.merge(
            allItems = listOf(localMovie, localTv),
            query = "Dune",
            mediaType = "tv",
            libraryIndex = index(localMovie, localTv),
            remote = listOf(remoteTv)
        )

        assertEquals(listOf("tv:2"), results.local.map { it.key })
        assertEquals(listOf("tv:3"), results.remote.map { it.key })
    }

    @Test
    fun hiddenAndDislikedResultsAreNotSilentlyDroppedFromSearch() {
        // Web aramada gizlenen/ilgilenilmeyen içerik gizlenmez; yalnızca
        // keşfet ve öneri akışında dışlanır.
        val hidden = media(id = "603", title = "The Matrix", status = WatchStatus.WATCHLIST, special = WatchStatus.HIDDEN)
        val disliked = media(id = "604", title = "The Matrix Reloaded", status = WatchStatus.COMPLETED, special = WatchStatus.DISLIKED)

        val results = SearchMerger.merge(
            allItems = listOf(hidden, disliked),
            query = "Matrix",
            mediaType = null,
            libraryIndex = index(hidden, disliked),
            remote = emptyList()
        )

        assertEquals(2, results.local.size)
        assertEquals(WatchStatus.HIDDEN, results.local.first { it.mediaId == "603" }.effectiveStatus)
        assertEquals(WatchStatus.DISLIKED, results.local.first { it.mediaId == "604" }.effectiveStatus)
    }

    @Test
    fun blankQueryReturnsNothing() {
        val results = SearchMerger.merge(
            allItems = listOf(media(status = WatchStatus.COMPLETED)),
            query = "   ",
            mediaType = null,
            libraryIndex = LibraryIndex.EMPTY,
            remote = listOf(media())
        )
        assertTrue(results.isEmpty)
    }

    @Test
    fun canonicalKeysNormaliseDecoratedIds() {
        assertEquals(
            "movie:157336",
            SearchMerger.canonicalKey(media(id = "movie-157336"))
        )
        assertEquals(
            "tv:157336",
            SearchMerger.canonicalKey(media(type = "tv", id = "157336"))
        )
    }
}
