package app.cinethos.mobile.ui

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.ui.model.LibraryFilter
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.filterLibrary
import app.cinethos.mobile.ui.model.searchLocal
import app.cinethos.mobile.ui.model.toMediaUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MediaUiTest {

    @Test
    fun mapsLegacyPayloadIntoPresentationModel() {
        val entity = SavedItemEntity(
            profileId = "PROFILE-1",
            mediaType = "movie",
            mediaId = "603",
            title = "The Matrix",
            status = "watchlist",
            personalRating = 8.5,
            updatedAt = "2026-11-29T10:00:00.000Z",
            payloadJson = """
                {
                  "title":"The Matrix",
                  "original_title":"The Matrix",
                  "release_date":"1999-03-31",
                  "overview":"Gerçeklik sorgulaması.",
                  "poster_path":"/matrix.jpg",
                  "backdrop_path":"https://example.com/backdrop.jpg",
                  "vote_average":8.2,
                  "runtime":136,
                  "genres":[{"id":28,"name":"Aksiyon"},{"id":878,"name":"Bilim Kurgu"}],
                  "credits":{"cast":[{"name":"Keanu Reeves","character":"Neo"}]}
                }
            """.trimIndent()
        )

        val media = entity.toMediaUi(specialStatus = "hidden")

        assertEquals("movie:603", media.key)
        assertEquals("The Matrix", media.title)
        assertEquals("1999", media.year)
        assertEquals("Film", media.typeLabel)
        assertEquals(8.2, media.voteAverage!!, 0.001)
        assertEquals(8.5, media.personalRating!!, 0.001)
        assertEquals("hidden", media.effectiveStatus)
        assertEquals(
            "https://image.tmdb.org/t/p/w342/matrix.jpg",
            media.posterUrl
        )
        assertEquals("https://example.com/backdrop.jpg", media.backdropUrl)
        assertEquals(listOf("Aksiyon", "Bilim Kurgu"), media.genres)
        assertEquals("Keanu Reeves", media.cast.single().name)
        assertEquals(136, media.runtimeMinutes)
    }

    @Test
    fun missingPosterAndYearDoNotProduceBrokenText() {
        val entity = SavedItemEntity(
            "p", "tv", "1399", "", "watching", null, null, "{}"
        )

        val media = entity.toMediaUi()

        assertEquals("Başlıksız içerik", media.title)
        assertNull(media.posterUrl)
        assertNull(media.year)
        assertEquals("Dizi", media.typeLabel)
        assertNull(media.scoreText)
    }

    @Test
    fun libraryFiltersSeparateSpecialStatesAndTypes() {
        val items = listOf(
            media("movie", "1", "İzlenen", watch = "completed"),
            media("movie", "2", "Sırada", watch = "watchlist"),
            media("tv", "3", "Devam eden", watch = "watching"),
            media("movie", "4", "Gizli", watch = "watchlist", special = "hidden"),
            media("tv", "5", "İlgilenmiyorum", watch = "watchlist", special = "disliked")
        )

        assertEquals(
            listOf("İzlenen"),
            filterLibrary(items, LibraryFilter.COMPLETED).map { it.title }
        )
        assertEquals(
            listOf("Gizli"),
            filterLibrary(items, LibraryFilter.HIDDEN).map { it.title }
        )
        assertEquals(
            listOf("İlgilenmiyorum"),
            filterLibrary(items, LibraryFilter.DISLIKED).map { it.title }
        )
        assertEquals(
            listOf("Devam eden"),
            filterLibrary(items, LibraryFilter.WATCHING, mediaType = "tv").map { it.title }
        )
        assertEquals(
            listOf("Gizli", "Sırada", "İzlenen").sorted(),
            filterLibrary(items, LibraryFilter.ALL, mediaType = "movie").map { it.title }.sorted()
        )
        // Watch status and special preference are independent: special rows
        // remain visible in their watch-status list as well as their own list.
        assertEquals(
            listOf("Gizli", "İlgilenmiyorum", "Sırada").sorted(),
            filterLibrary(items, LibraryFilter.WATCHLIST).map { it.title }.sorted()
        )
    }

    @Test
    fun localSearchMatchesTitleOriginalTitleAndId() {
        val items = listOf(
            media("movie", "603", "The Matrix").copy(originalTitle = "Matrix"),
            media("tv", "1399", "Game of Thrones")
        )

        assertEquals(listOf("The Matrix"), searchLocal(items, "matrix").map { it.title })
        assertEquals(listOf("The Matrix"), searchLocal(items, "603").map { it.title })
        assertEquals(listOf("Game of Thrones"), searchLocal(items, "thrones").map { it.title })
        assertTrue(searchLocal(items, "   ").isEmpty())
    }

    private fun media(
        type: String,
        id: String,
        title: String,
        watch: String = "watchlist",
        special: String? = null
    ) = MediaUi(
        key = "$type:$id",
        profileId = "p",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = null,
        year = "2020",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = watch,
        personalRating = null,
        specialStatus = special,
        updatedAt = "2026-11-29T10:00:00.000Z",
        releaseStatus = null
    )
}
