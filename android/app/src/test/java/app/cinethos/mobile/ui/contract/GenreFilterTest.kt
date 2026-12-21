package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.domain.catalog.TmdbGenres
import app.cinethos.mobile.ui.model.MediaUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Faz 4 — keşfet tür filtresi: istemci tarafı, ek istek yok. */
class GenreFilterTest {

    private fun item(id: String, genres: List<Int>, type: String = "movie") = MediaUi(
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
        genreIds = genres
    )

    @Test
    fun nullGenreKeepsEveryItem() {
        val items = listOf(item("1", listOf(28)), item("2", listOf(35)))

        assertEquals(items, filterCatalogByGenre(items, null))
    }

    @Test
    fun matchingGenreKeepsOnlyTaggedItems() {
        val items = listOf(item("1", listOf(28)), item("2", listOf(35)), item("3", listOf(28, 12)))

        assertEquals(listOf("movie:1", "movie:3"), filterCatalogByGenre(items, 28).map { it.key })
    }

    @Test
    fun unknownGenreReturnsNoItems() {
        val items = listOf(item("1", listOf(28)))

        assertEquals(emptyList<MediaUi>(), filterCatalogByGenre(items, 99999))
    }

    @Test
    fun labelsUseTheMediaType() {
        assertEquals("Aksiyon", TmdbGenres.label(28, "movie"))
        assertEquals("Aksiyon & Macera", TmdbGenres.label(10759, "tv"))
        assertNull(TmdbGenres.label(99999, "movie"))
    }
}
