package app.cinethos.mobile.domain.recommendation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationSelectorTest {

    private val taste = TasteProfileV3(
        genres = mapOf(18 to 0.9, 878 to 0.6),
        mediaPreferenceMovie = 0.7,
        mediaPreferenceTv = 0.3,
        positiveGenreIds = listOf(18, 878)
    )

    private fun candidate(
        id: Long,
        type: String = "movie",
        genres: List<Int> = listOf(18),
        popularity: Double = 50.0
    ) = CandidateSignals(
        id = id,
        mediaType = type,
        title = "Yapım $id",
        overview = "uzay yolculuk dram",
        genreIds = genres,
        voteAverage = 8.0,
        voteCount = 2000,
        popularity = popularity,
        releaseDate = "2024-05-01"
    )

    @Test
    fun returnsTheRequestedTwentyOfAFullPool() {
        val pool = (1L..40L).map { candidate(it) }
        val result = RecommendationSelector.select(pool, taste, emptySet(), limit = 20)
        assertEquals(20, result.size)
        assertEquals("Yüksek skor önce gelir", true, result.first().score >= result.last().score)
    }

    @Test
    fun movieFilterNeverReturnsASeries() {
        val pool = (1L..20L).map { candidate(it) } + (100L..120L).map { candidate(it, type = "tv") }
        val movies = RecommendationSelector.select(pool, taste, emptySet(), mediaType = "movie")
        assertEquals(20, movies.size)
        assertTrue(movies.all { it.candidate.mediaType == "movie" })
    }

    @Test
    fun scarceSeriesDoNotReduceTheMovieQuota() {
        val pool = (1L..30L).map { candidate(it) } + listOf(candidate(999, type = "tv"))
        val movies = RecommendationSelector.select(pool, taste, emptySet(), mediaType = "movie", limit = 20)
        assertEquals(20, movies.size)
        assertEquals(0, movies.count { it.candidate.mediaType == "tv" })
    }

    @Test
    fun libraryHiddenAndDislikedKeysAreExcluded() {
        val pool = (1L..10L).map { candidate(it) }
        val result = RecommendationSelector.select(
            pool, taste,
            excludedKeys = setOf("movie:1", "movie:2", "movie:3")
        )
        assertTrue(result.none { it.candidate.id in 1L..3L })
        assertEquals(7, result.size)
    }

    @Test
    fun seenKeysAreNotShownTwiceOnRefresh() {
        val pool = (1L..10L).map { candidate(it) }
        val first = RecommendationSelector.select(pool, taste, emptySet(), limit = 5)
        val seen = first.map { it.candidate.mediaKey }.toSet()
        val second = RecommendationSelector.select(pool, taste, emptySet(), seen = seen, limit = 5)
        assertTrue(second.none { it.candidate.mediaKey in seen })
        assertEquals(5, second.size)
    }

    @Test
    fun firstPageBalancesReleaseYearsWhenOlderAlternativesExist() {
        val pool = (1L..10L).map { id ->
            candidate(id, popularity = 100.0).copy(releaseDate = "2026-01-01")
        } + (11L..20L).map { id ->
            candidate(id, popularity = 90.0).copy(releaseDate = "2024-01-01")
        } + (21L..30L).map { id ->
            candidate(id, popularity = 80.0).copy(releaseDate = "2018-01-01")
        }

        val result = RecommendationSelector.select(pool, taste, emptySet(), limit = 12)
        val counts = result.groupingBy { it.candidate.releaseDate!!.take(4) }.eachCount()

        assertEquals(12, result.size)
        assertTrue("Tek bir yıl 5 öneriyi aşmamalı", counts.values.all { it <= 5 })
        assertTrue("Daha eski yıllar da temsil edilmeli", counts.keys.size >= 2)
    }

    @Test
    fun duplicatesInThePoolAreScoredOnce() {
        val pool = listOf(candidate(1), candidate(1), candidate(2))
        val result = RecommendationSelector.select(pool, taste, emptySet())
        assertEquals(2, result.size)
    }
}
