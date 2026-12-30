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
    fun threePassDiversificationBalancesGenreLikeHtml() {
        // HTML `core.test.mjs` multiDimensionalDiversify senaryosunun portu:
        // 20 dram, 15 aksiyon, 15 bilimkurgu; dönem ve kademe dağılımı aynı.
        val pool = (1..50).map { i ->
            val id = i.toLong()
            val genre = when {
                i <= 20 -> 18
                i <= 35 -> 28
                else -> 878
            }
            val date = when {
                i <= 10 -> "1994-01-01"
                i <= 25 -> "2015-01-01"
                else -> "2024-01-01"
            }
            candidate(id, genres = listOf(genre), popularity = if (i <= 15) 100.0 else 5.0)
                .copy(releaseDate = date, voteAverage = 8.0)
        }

        val result = RecommendationSelector.select(pool, taste, emptySet(), limit = 20)
        val genreCounts = result.groupingBy { it.candidate.genreIds.first() }.eachCount()

        assertEquals(20, result.size)
        assertTrue("Tek bir tür 20 sonucun tamamını ele geçirmemeli", (genreCounts[18] ?: 0) <= 8)
        assertTrue("Aksiyon dahil edilmeli", (genreCounts[28] ?: 0) >= 1)
        assertTrue("Bilimkurgu dahil edilmeli", (genreCounts[878] ?: 0) >= 1)
    }

    @Test
    fun eraQuotaRelaxesOnTheSecondPassWhenThePoolIsNarrow() {
        // HTML: 1. geçiş dönem kotası 8; 2. geçişte yalnız tür kotası kalır.
        val pool = (1L..20L).map { id ->
            candidate(id, genres = listOf(18, 28, 878)).copy(releaseDate = "2026-01-01", popularity = 100.0)
        }
        val result = RecommendationSelector.select(pool, taste, emptySet(), limit = 12)
        assertEquals(12, result.size)
    }

    @Test
    fun popularityTierMatchesHtmlClassification() {
        assertEquals("high", RecommendationSelector.determineTier(60.0, 7.5))
        assertEquals("medium", RecommendationSelector.determineTier(25.0, 7.0))
        assertEquals("indie", RecommendationSelector.determineTier(5.0, 8.2))
        assertEquals("low", RecommendationSelector.determineTier(5.0, 5.0))
    }

    @Test
    fun eraBucketsMatchHtmlClassification() {
        assertEquals("new", RecommendationSelector.determineEra("2024-05-01"))
        assertEquals("modern", RecommendationSelector.determineEra("2014-05-01"))
        assertEquals("retro", RecommendationSelector.determineEra("2004-05-01"))
        assertEquals("classic", RecommendationSelector.determineEra("1994-05-01"))
    }

    @Test
    fun duplicatesInThePoolAreScoredOnce() {
        val pool = listOf(candidate(1), candidate(1), candidate(2))
        val result = RecommendationSelector.select(pool, taste, emptySet())
        assertEquals(2, result.size)
    }
}
