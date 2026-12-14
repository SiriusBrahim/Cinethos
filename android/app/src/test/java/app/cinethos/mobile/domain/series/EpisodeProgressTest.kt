package app.cinethos.mobile.domain.series

import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 4 daraltılmış "+1 bölüm" kuralı. Saf JVM; HTML
 * `advanceTvEpisodeProgress` davranışının bu dilimdeki kısmını doğrular.
 */
class EpisodeProgressTest {

    private fun tv(
        currentSeason: Int? = null,
        seasonProgress: Map<Int, Int> = emptyMap(),
        numberOfEpisodes: Int? = null,
        watchedEpisodes: Map<Int, List<Int>> = emptyMap()
    ) = MediaUi(
        key = "tv:1399",
        profileId = "PROFILE-A",
        mediaType = "tv",
        mediaId = "1399",
        title = "Game of Thrones",
        originalTitle = null,
        year = "2011",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = WatchStatus.WATCHING,
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        numberOfEpisodes = numberOfEpisodes,
        seasonProgress = seasonProgress,
        watchedEpisodes = watchedEpisodes,
        currentSeason = currentSeason
    )

    @Test
    fun firstTapStartsSeasonOne() {
        val advance = advanceTvEpisode(tv())!!
        assertEquals(1, advance.season)
        assertEquals(mapOf(1 to 1), advance.seasonProgress)
        assertEquals(1, advance.episodesWatched)
        assertTrue(advance.added)
        assertFalse(advance.reachedEnd)
        assertNull(advance.watchedEpisodes)
    }

    @Test
    fun tapAddsOneToTheActiveSeason() {
        val advance = advanceTvEpisode(tv(seasonProgress = mapOf(1 to 2)))!!
        assertEquals(1, advance.season)
        assertEquals(mapOf(1 to 3), advance.seasonProgress)
        assertEquals(3, advance.episodesWatched)
        assertTrue(advance.added)
    }

    @Test
    fun currentSeasonSelectsTheSeasonToAdvance() {
        val advance = advanceTvEpisode(
            tv(currentSeason = 2, seasonProgress = mapOf(1 to 8, 2 to 1))
        )!!
        assertEquals(2, advance.season)
        assertEquals(mapOf(1 to 8, 2 to 2), advance.seasonProgress)
        assertEquals(10, advance.episodesWatched)
    }

    @Test
    fun highestSeasonIsUsedWhenCurrentSeasonIsMissing() {
        val advance = advanceTvEpisode(tv(seasonProgress = mapOf(1 to 3, 3 to 4)))!!
        assertEquals(3, advance.season)
        assertEquals(8, advance.episodesWatched)
    }

    @Test
    fun lastKnownEpisodeMarksTheEnd() {
        val advance = advanceTvEpisode(
            tv(seasonProgress = mapOf(1 to 9), numberOfEpisodes = 10)
        )!!
        assertEquals(10, advance.episodesWatched)
        assertTrue(advance.added)
        assertTrue(advance.reachedEnd)
    }

    @Test
    fun tapAtTheCapAddsNothing() {
        val advance = advanceTvEpisode(
            tv(currentSeason = 1, seasonProgress = mapOf(1 to 10), numberOfEpisodes = 10)
        )!!
        assertFalse(advance.added)
        assertTrue(advance.reachedEnd)
        assertEquals(10, advance.episodesWatched)
        assertEquals(mapOf(1 to 10), advance.seasonProgress)
    }

    @Test
    fun watchedEpisodeMarksGainTheNewNumberAndAreNotInvented() {
        val withMarks = advanceTvEpisode(
            tv(seasonProgress = mapOf(1 to 2), watchedEpisodes = mapOf(1 to listOf(1, 2)))
        )!!
        assertEquals(mapOf(1 to listOf(1, 2, 3)), withMarks.watchedEpisodes)

        val withoutMarks = advanceTvEpisode(tv(seasonProgress = mapOf(1 to 2)))!!
        assertNull(withoutMarks.watchedEpisodes)
    }

    @Test
    fun movieIsNotAdvanced() {
        val movie = tv().copy(mediaType = "movie", key = "movie:603", mediaId = "603")
        assertNull(advanceTvEpisode(movie))
    }

    @Test
    fun inputItemIsNotMutated() {
        val original = tv(seasonProgress = mapOf(1 to 4))
        val before = original.seasonProgress
        advanceTvEpisode(original)
        assertEquals(before, original.seasonProgress)
        assertEquals(4, original.seasonProgress.getValue(1))
    }
}
