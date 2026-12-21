package app.cinethos.mobile.domain.profile

import app.cinethos.mobile.ui.model.CastUi
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileStatsTest {

    private fun item(
        id: String,
        type: String,
        title: String,
        status: String,
        rating: Double? = null,
        genres: List<String> = listOf("Drama"),
        cast: List<String> = emptyList(),
        runtime: Int? = null,
        special: String? = null,
        updatedAt: String = "2026-01-01T00:00:00.000Z"
    ) = MediaUi(
        key = "$type:$id",
        profileId = "PROFILE-A",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = null,
        year = "2020",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 7.0,
        genres = genres,
        cast = cast.map { CastUi(it, null) },
        runtimeMinutes = runtime,
        seasonCount = null,
        watchStatus = status,
        personalRating = rating,
        specialStatus = special,
        updatedAt = updatedAt,
        releaseStatus = null
    )

    @Test
    fun countsTypesAndListStates() {
        val stats = computeProfileStats(
            listOf(
                item("1", "movie", "A", WatchStatus.COMPLETED, runtime = 120),
                item("2", "movie", "B", WatchStatus.WATCHING, runtime = 100),
                item("3", "tv", "C", WatchStatus.WATCHLIST),
                item("4", "tv", "D", WatchStatus.COMPLETED),
                item("5", "movie", "E", WatchStatus.WATCHLIST, special = WatchStatus.HIDDEN)
            )
        )

        assertEquals(2, stats.movieCount)
        assertEquals(2, stats.tvCount)
        assertEquals(2, stats.completed)
        assertEquals(1, stats.watching)
        assertEquals(1, stats.watchlist)
        assertEquals(1, stats.hidden)
        assertEquals(0, stats.disliked)
        assertEquals(220, stats.estimatedMinutes)
        assertEquals("İzlenen / (izlenen + izlenecek) oranı", 66, stats.completionRate)
    }

    @Test
    fun genresAndActorsAreWeightedBySignalStrength() {
        val stats = computeProfileStats(
            listOf(
                item(
                    "1", "movie", "A", WatchStatus.COMPLETED, rating = 10.0,
                    genres = listOf("Bilim Kurgu"), cast = listOf("Matthew McConaughey")
                ),
                item(
                    "2", "movie", "B", WatchStatus.WATCHLIST,
                    genres = listOf("Komedi"), cast = listOf("Someone Else")
                )
            )
        )
        assertEquals("Bilim Kurgu", stats.topGenres.first().label)
        assertEquals("Matthew McConaughey", stats.topActors.first().label)
        assertTrue(stats.topGenres.first().ratio > stats.topGenres.last().ratio)
    }

    @Test
    fun hiddenItemsDoNotContributeToTasteOrRatings() {
        val stats = computeProfileStats(
            listOf(
                item("1", "movie", "A", WatchStatus.COMPLETED, rating = 9.0, genres = listOf("Drama")),
                item(
                    "2", "movie", "B", WatchStatus.COMPLETED, rating = 1.0,
                    genres = listOf("Korku"), special = WatchStatus.DISLIKED
                )
            )
        )
        assertEquals(1, stats.rating.ratedCount)
        assertEquals(9.0, stats.rating.average!!, 0.001)
        assertTrue(stats.topGenres.none { it.label == "Korku" })
    }

    @Test
    fun ratingHistogramUsesTenBuckets() {
        val stats = computeProfileStats(
            listOf(
                item("1", "movie", "A", WatchStatus.COMPLETED, rating = 8.0),
                item("2", "movie", "B", WatchStatus.COMPLETED, rating = 8.0),
                item("3", "movie", "C", WatchStatus.COMPLETED, rating = 3.0)
            )
        )
        assertEquals(10, stats.rating.histogram.size)
        assertEquals(2, stats.rating.histogram[7])
        assertEquals(1, stats.rating.histogram[2])
        assertEquals(0, stats.rating.histogram[9])
        assertNotNull(stats.rating.average)
    }

    @Test
    fun emptyProfileProducesHonestZeroes() {
        val stats = computeProfileStats(emptyList())
        assertEquals(0, stats.total)
        assertTrue(!stats.hasAnything)
        assertTrue(stats.topGenres.isEmpty())
        assertEquals("0 sa", formatWatchTime(stats.estimatedMinutes))
    }
}
