package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaSummary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidatePoolCollectorTest {

    private fun summary(type: String, id: Long) = MediaSummary(
        id = id,
        mediaType = type,
        title = "$type $id",
        year = 2020,
        overview = "",
        posterUrl = null,
        voteAverage = 7.0,
        voteCount = 100,
        popularity = 10.0,
        genreIds = listOf(18),
        releaseDate = "2020-01-01"
    )

    private fun page(type: String, startId: Long, size: Int = 20) = CatalogPage(
        items = (0 until size).map { summary(type, startId + it) },
        page = 1,
        totalPages = 100,
        totalResults = 2000
    )

    @Test
    fun fillsFiveHundredUniqueCandidatesPerType() = runBlocking {
        var trendingCalls = 0
        val result = CandidatePoolCollector.collect(
            types = listOf(CatalogMediaType.MOVIE, CatalogMediaType.TV),
            fetchTrending = { pageNumber ->
                trendingCalls++
                val start = (pageNumber - 1) * 20L + 1_000
                CatalogPage(
                    items = page("movie", start).items + page("tv", start).items,
                    page = pageNumber,
                    totalPages = 100,
                    totalResults = 2000
                )
            },
            fetchDiscover = { mediaType, pageNumber, _ ->
                page(mediaType, startId = pageNumber * 1_000L + if (mediaType == "movie") 0 else 500_000)
            }
        )

        val movies = result.filter { it.mediaType == "movie" }
        val tv = result.filter { it.mediaType == "tv" }
        assertEquals(CandidatePoolCollector.TARGET_PER_TYPE, movies.size)
        assertEquals(CandidatePoolCollector.TARGET_PER_TYPE, tv.size)
        assertEquals(1_000, result.size)
        assertEquals("Film anahtarları benzersiz olmalı", movies.size, movies.map { it.id }.toSet().size)
        assertEquals("Dizi anahtarları benzersiz olmalı", tv.size, tv.map { it.id }.toSet().size)
        assertTrue("Trending kullanılmalı", trendingCalls > 0)
    }

    @Test
    fun stopsAtTargetAndDoesNotFetchBeyondIt() = runBlocking {
        var movieDiscoverPages = 0
        val result = CandidatePoolCollector.collect(
            types = listOf(CatalogMediaType.MOVIE),
            fetchTrending = { null },
            fetchDiscover = { mediaType, pageNumber, _ ->
                movieDiscoverPages++
                page(mediaType, startId = pageNumber * 1_000L)
            }
        )
        assertEquals(CandidatePoolCollector.TARGET_PER_TYPE, result.size)
        assertTrue(
            "Hedefe ulaşınca sayfalama durmalı",
            movieDiscoverPages <= CandidatePoolCollector.MAX_DISCOVER_PAGES
        )
    }

    @Test
    fun emptyPageEndsPagingWithoutDuplicates() = runBlocking {
        val result = CandidatePoolCollector.collect(
            types = listOf(CatalogMediaType.MOVIE),
            fetchTrending = { null },
            fetchDiscover = { mediaType, pageNumber, _ ->
                if (pageNumber <= 2) page(mediaType, startId = 1) else null
            }
        )
        assertEquals(20, result.size)
    }
}
