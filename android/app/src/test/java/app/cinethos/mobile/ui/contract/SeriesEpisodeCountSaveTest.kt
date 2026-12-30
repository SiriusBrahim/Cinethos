package app.cinethos.mobile.ui.contract

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.toLibraryPayload
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Kaydetme yolu: TMDB detay yanıtındaki `number_of_episodes` değeri kayda
 * yazılır ve \"+1 bölüm\" son bölümde diziyi tamamlar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SeriesEpisodeCountSaveTest {
    private val now = "2026-12-09T00:00:00.000Z"

    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("series-episode-count-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun payloadWritesAndReadsTheEpisodeTotal() {
        val payload = JSONObject(show(numberOfEpisodes = 10).toLibraryPayload())
        assertEquals(10, payload.getInt("number_of_episodes"))

        val entity = SavedItemEntity(
            profileId = "p",
            mediaType = "tv",
            mediaId = "1399",
            title = "Test Dizisi",
            status = "watching",
            personalRating = null,
            updatedAt = now,
            payloadJson = payload.toString()
        )
        assertEquals(10, entity.toMediaUi().numberOfEpisodes)
    }

    @Test
    fun unknownEpisodeTotalIsNotWritten() {
        val payload = JSONObject(show().toLibraryPayload())
        assertFalse(payload.has("number_of_episodes"))
    }

    @Test
    fun saveLookupFillsTheEpisodeTotalFromDetails() = runBlocking {
        var requestedType: String? = null
        var requestedId: Long? = null

        val enriched = withTmdbEpisodeCount(show()) { mediaType, id ->
            requestedType = mediaType
            requestedId = id
            details(episodes = 10)
        }

        assertEquals(10, enriched.numberOfEpisodes)
        assertEquals("tv", requestedType)
        assertEquals(1399L, requestedId)
    }

    @Test
    fun saveLookupSkipsMoviesAndKnownTotals() = runBlocking {
        var calls = 0
        val movie = show().copy(mediaType = "movie", key = "movie:1399", mediaId = "1399")
        val known = show(numberOfEpisodes = 8)

        assertEquals(movie, withTmdbEpisodeCount(movie) { _, _ -> calls++; details(10) })
        assertEquals(known, withTmdbEpisodeCount(known) { _, _ -> calls++; details(10) })
        assertEquals(0, calls)
    }

    @Test
    fun failedLookupKeepsTheShowSaveable() = runBlocking {
        val item = show()

        assertEquals(item, withTmdbEpisodeCount(item) { _, _ -> null })
        assertEquals(item, withTmdbEpisodeCount(item) { _, _ -> throw IllegalStateException("ağ yok") })
        assertNull(JSONObject(item.toLibraryPayload()).optInt("number_of_episodes")?.takeIf { it > 0 })
    }

    @Test
    fun cancellationPropagatesThroughEpisodeLookup() = runBlocking {
        var propagated = false
        try {
            withTmdbEpisodeCount(show()) { _, _ ->
                throw CancellationException("caller cancelled")
            }
        } catch (_: CancellationException) {
            propagated = true
        }
        assertTrue("withTmdbEpisodeCount must not swallow cancellation", propagated)
    }

    @Test
    fun androidSavedShowCompletesAtTheLastEpisode() = runBlocking {
        val profile = repository.createProfile("Faz 4")
        val enriched = withTmdbEpisodeCount(show()) { _, _ -> details(episodes = 10) }

        repository.saveItem(
            profileId = profile.profileId,
            mediaType = enriched.mediaType,
            mediaId = enriched.mediaId,
            title = enriched.title,
            status = "watching",
            payloadJson = enriched.toLibraryPayload()
        )
        val row = repository.getItem(profile.profileId, "tv", "1399")!!
        assertEquals(10, row.toMediaUi().numberOfEpisodes)

        val updated = repository.advanceEpisode(row, now)!!
        assertEquals("completed", updated.status)
        assertEquals(10, JSONObject(updated.payloadJson).getInt("episodes_watched"))
    }

    private fun show(
        numberOfEpisodes: Int? = null,
        seasonProgress: Map<Int, Int> = mapOf(1 to 9)
    ) = MediaUi(
        key = "tv:1399",
        profileId = "",
        mediaType = "tv",
        mediaId = "1399",
        title = "Test Dizisi",
        originalTitle = null,
        year = "2011",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 8.4,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = 55,
        seasonCount = 1,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        numberOfEpisodes = numberOfEpisodes,
        seasonProgress = seasonProgress,
        currentSeason = 1
    )

    private fun details(episodes: Int?) = MediaDetails(
        id = 1399,
        mediaType = "tv",
        title = "Test Dizisi",
        year = 2011,
        overview = "",
        posterUrl = null,
        backdropUrl = null,
        voteAverage = 8.4,
        voteCount = 1,
        popularity = 1.0,
        genres = emptyList(),
        runtimeMinutes = null,
        seasonCount = 1,
        numberOfEpisodes = episodes,
        collectionId = null,
        cast = emptyList(),
        similar = emptyList()
    )
}
