package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.model.LibraryFilter
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.filterLibrary
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.buildLibraryIndex
import app.cinethos.mobile.ui.model.withLibraryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regresyon: kütüphanede "İzledim" olan bir yapım TMDB aramasında
 * "kütüphanede yok" görünüyordu. Eşleştirme artık web sürümündeki üç adımlı
 * çözümlemeyi kullanır.
 */
class LibraryStateTest {

    private fun local(
        type: String = "movie",
        id: String = "157336",
        title: String = "Interstellar",
        status: String = WatchStatus.COMPLETED,
        special: String? = null
    ) = MediaUi(
        key = "$type:$id",
        profileId = "PROFILE-A",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = "Interstellar",
        year = "2014",
        overview = "Uzayda geçen bir yolculuk.",
        tagline = null,
        posterPath = "/poster.jpg",
        backdropPath = null,
        voteAverage = 8.4,
        genres = listOf("Bilim Kurgu", "Drama"),
        cast = emptyList(),
        runtimeMinutes = 169,
        seasonCount = null,
        watchStatus = status,
        personalRating = 9.0,
        specialStatus = special,
        updatedAt = "2026-10-01T10:00:00.000Z",
        releaseStatus = null
    )

    private fun remote(
        type: String = "movie",
        id: String = "157336",
        title: String = "Interstellar"
    ) = MediaUi(
        key = "$type:$id",
        profileId = "",
        mediaType = type,
        mediaId = id,
        title = title,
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

    @Test
    fun interstellarSearchResolvesToTheSavedRecord() {
        val index = buildLibraryIndex(listOf(local()))
        val resolved = index.resolve("movie", "157336", "Interstellar")
        assertNotNull("Aynı TMDB id eşleşmeli", resolved)
        assertEquals(WatchStatus.COMPLETED, resolved!!.status)

        val annotated = remote().withLibraryState(index)
        assertEquals(WatchStatus.COMPLETED, annotated.watchStatus)
        assertEquals("Kütüphanede durumu TMDB satırına taşınmalı", "movie:157336", annotated.key)
    }

    @Test
    fun legacyRecordWithDifferentIdMatchesByNormalizedTitle() {
        // Yedekten gelen kayıt sayısal olmayan bir kimlik taşıyabiliyor.
        val index = buildLibraryIndex(
            listOf(local(id = "interstellar-2014", title = "  interstellar  "))
        )
        val resolved = index.resolve("movie", "157336", "Interstellar")
        assertNotNull("Başlık yedeği devreye girmeli", resolved)
        assertEquals(WatchStatus.COMPLETED, resolved!!.status)
    }

    @Test
    fun movieRecordNeverMatchesATvResultWithSameId() {
        val index = buildLibraryIndex(listOf(local(type = "tv", id = "1399", title = "Game of Thrones")))
        assertNull(index.resolve("movie", "1399", "Game of Thrones"))
        assertNotNull(index.resolve("tv", "1399", "Game of Thrones"))
    }

    @Test
    fun decoratedIdsAreCanonicalised() {
        val index = buildLibraryIndex(listOf(local(id = "movie-157336")))
        assertNotNull(index.resolve("movie", "157336", "Interstellar"))
    }

    @Test
    fun specialStatusWinsOverLibraryStatus() {
        val index = buildLibraryIndex(listOf(local(special = WatchStatus.HIDDEN)))
        val resolved = index.resolve("movie", "157336", "Interstellar")!!
        assertEquals(WatchStatus.HIDDEN, resolved.effectiveStatus)
        assertEquals(setOf("movie:157336"), index.excludedKeys)
    }

    @Test
    fun watchedAndSpecialPreferenceAppearInBothIndependentLists() {
        val completedAndDisliked = local(status = WatchStatus.COMPLETED, special = WatchStatus.DISLIKED)
        val watchlistAndHidden = local(
            id = "42",
            title = "Arrival",
            status = WatchStatus.WATCHLIST,
            special = WatchStatus.HIDDEN
        )
        val items = listOf(completedAndDisliked, watchlistAndHidden)

        assertEquals(
            listOf("157336"),
            filterLibrary(items, LibraryFilter.COMPLETED).map { it.mediaId }
        )
        assertEquals(
            listOf("157336"),
            filterLibrary(items, LibraryFilter.DISLIKED).map { it.mediaId }
        )
        assertEquals(
            listOf("42"),
            filterLibrary(items, LibraryFilter.WATCHLIST).map { it.mediaId }
        )
        assertEquals(
            listOf("42"),
            filterLibrary(items, LibraryFilter.HIDDEN).map { it.mediaId }
        )
    }

    @Test
    fun unknownItemStaysUnchanged() {
        val index = buildLibraryIndex(listOf(local()))
        val annotated = remote(id = "603", title = "The Matrix").withLibraryState(index)
        assertEquals("", annotated.watchStatus)
        assertNull(annotated.specialStatus)
    }
}
