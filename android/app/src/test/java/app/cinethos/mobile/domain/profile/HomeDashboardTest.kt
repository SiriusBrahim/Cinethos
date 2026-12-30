package app.cinethos.mobile.domain.profile

import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 4 Ana Sayfa panosu testleri. Saf JVM; HTML `dashboard.ts` kuralları
 * doğrulanır.
 */
class HomeDashboardTest {

    private fun media(
        id: String,
        type: String = "movie",
        title: String = "Yapım $id",
        watch: String = WatchStatus.WATCHLIST,
        rating: Double? = null,
        runtime: Int? = null,
        episodes: Int? = null,
        addedAtMs: Long? = null,
        activityAtMs: Long? = null
    ) = MediaUi(
        key = "$type:$id",
        profileId = "PROFILE-A",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = null,
        year = null,
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = runtime,
        seasonCount = null,
        watchStatus = watch,
        personalRating = rating,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        episodesWatched = episodes,
        addedAtMs = addedAtMs,
        activityAtMs = activityAtMs
    )

    @Test
    fun countersSplitByTypeAndStatus() {
        val stats = buildHomeDashboard(
            listOf(
                media("1", watch = WatchStatus.WATCHLIST),
                media("2", watch = WatchStatus.COMPLETED),
                media("3", type = "tv", watch = WatchStatus.WATCHING)
            )
        ).stats
        assertEquals(3, stats.total)
        assertEquals(2, stats.movies)
        assertEquals(1, stats.shows)
        assertEquals(1, stats.watchlist)
        assertEquals(1, stats.completed)
        assertEquals(1, stats.watching)
    }

    @Test
    fun averageRatingIgnoresUnratedItemsAndRoundsToOneDecimal() {
        val stats = buildHomeDashboard(
            listOf(
                media("1", rating = 8.0),
                media("2", rating = 7.0),
                media("3", rating = 9.0),
                media("4")
            )
        ).stats
        assertEquals(3, stats.rated)
        assertEquals(8.0, stats.averageRating!!, 0.0001)
    }

    @Test
    fun noRatingsGivesNullAverage() {
        val stats = buildHomeDashboard(listOf(media("1"))).stats
        assertEquals(0, stats.rated)
        assertNull(stats.averageRating)
    }

    @Test
    fun estimatedMinutesUsesRuntimeFallbackAndEpisodeCount() {
        val stats = buildHomeDashboard(
            listOf(
                media("1", runtime = 120),
                media("2"),
                media("3", type = "tv", episodes = 4)
            )
        ).stats
        assertEquals(120 + MOVIE_MINUTES_FALLBACK + 4 * TV_MINUTES_PER_EPISODE_FALLBACK, stats.estimatedMinutes)
    }

    @Test
    fun continueWatchingSortsByActivityAndHonoursTheLimit() {
        val dashboard = buildHomeDashboard(
            listOf(
                media("1", watch = WatchStatus.WATCHING, activityAtMs = 1_000),
                media("2", watch = WatchStatus.WATCHING, activityAtMs = 9_000),
                media("3", watch = WatchStatus.WATCHING),
                media("4", watch = WatchStatus.WATCHLIST, activityAtMs = 5_000)
            ),
            limit = 2
        )
        assertEquals(listOf("2", "1"), dashboard.continueWatching.map { it.mediaId })
    }

    @Test
    fun recentlyAddedUsesAddedDateAndPutsMissingDatesLast() {
        val dashboard = buildHomeDashboard(
            listOf(
                media("1", addedAtMs = 2_000),
                media("2"),
                media("3", addedAtMs = 8_000)
            )
        )
        assertEquals(listOf("3", "1", "2"), dashboard.recentlyAdded.map { it.mediaId })
    }

    @Test
    fun recentActivitySortsEveryStatusByLatestActivityAndHonoursTheLimit() {
        val dashboard = buildHomeDashboard(
            listOf(
                media("1", watch = WatchStatus.COMPLETED, activityAtMs = 1_000),
                media("2", watch = WatchStatus.WATCHLIST, activityAtMs = 9_000),
                media("3", watch = WatchStatus.WATCHING),
                media("4", watch = WatchStatus.WATCHING, activityAtMs = 5_000)
            ),
            limit = 2
        )
        assertEquals(listOf("2", "4"), dashboard.recentActivity.map { it.mediaId })
    }

    @Test
    fun activityDateLabelUsesTheGivenZone() {
        val epoch = java.time.Instant.parse("2026-01-01T22:30:00Z").toEpochMilli()
        assertEquals("01.01.2026", activityDateLabel(epoch, java.time.ZoneId.of("UTC")))
        assertEquals("02.01.2026", activityDateLabel(epoch, java.time.ZoneId.of("Europe/Istanbul")))
    }

    @Test
    fun missingOrZeroActivityHasNoDateLabel() {
        assertNull(activityDateLabel(null))
        assertNull(activityDateLabel(0))
    }

    @Test
    fun emptyLibraryHasNoStats() {
        val dashboard = buildHomeDashboard(emptyList())
        assertFalse(dashboard.hasLibrary)
        assertEquals(0, dashboard.stats.total)
        assertTrue(dashboard.continueWatching.isEmpty())
        assertTrue(dashboard.recentActivity.isEmpty())
    }
}
