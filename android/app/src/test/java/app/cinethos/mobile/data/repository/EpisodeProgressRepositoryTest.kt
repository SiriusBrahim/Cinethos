package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Faz 4 daraltılmış "+1 bölüm" yazma yolu. Gerçek Room veritabanı; satır ve
 * `payloadJson` birlikte doğrulanır.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EpisodeProgressRepositoryTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    private val now = "2026-12-09T00:00:00.000Z"

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("episode-progress-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun profileId(): String =
        repository.getProfiles().firstOrNull()?.profileId
            ?: repository.createProfile("Faz 4").also { repository.selectProfile(it.profileId) }.profileId

    private suspend fun saveTv(
        payload: String = """{"season_progress":{"1":2},"number_of_episodes":10,"personal_rating":8,"added_at":"2026-01-01T00:00:00.000Z","futureField":"keep-me"}""",
        status: String = "watching",
        mediaType: String = "tv",
        mediaId: String = "1399"
    ) {
        repository.saveItem(
            profileId = profileId(),
            mediaType = mediaType,
            mediaId = mediaId,
            title = "Test Dizisi $mediaId",
            status = status,
            payloadJson = payload
        )
    }

    private suspend fun row(mediaType: String = "tv", mediaId: String = "1399") =
        repository.getItem(profileId(), mediaType, mediaId)!!

    @Test
    fun tapWritesSeasonProgressToRowAndPayload() = runBlocking {
        saveTv()
        val updated = repository.advanceEpisode(row(), now)!!
        val payload = JSONObject(updated.payloadJson)

        assertEquals("watching", updated.status)
        assertEquals(3, payload.getJSONObject("season_progress").getInt("1"))
        assertEquals(3, payload.getInt("episodes_watched"))
        assertEquals(1, payload.getInt("current_season"))
        assertEquals(now, payload.getString("watchedAt"))
        assertEquals(now, payload.getString("updatedAt"))
        assertEquals(3, updated.toMediaUi().episodesWatched)
    }

    @Test
    fun lastKnownEpisodeCompletesTheShow() = runBlocking {
        saveTv(payload = """{"season_progress":{"1":9},"number_of_episodes":10}""")
        val updated = repository.advanceEpisode(row(), now)!!
        val payload = JSONObject(updated.payloadJson)

        assertEquals("completed", updated.status)
        assertEquals(10, payload.getInt("episodes_watched"))
        assertEquals(now, payload.getString("completedAt"))
    }

    @Test
    fun repeatedTapAfterCompletionChangesNothing() = runBlocking {
        saveTv(payload = """{"season_progress":{"1":9},"number_of_episodes":10}""")
        val completed = repository.advanceEpisode(row(), now)!!
        assertEquals("completed", completed.status)

        val again = repository.advanceEpisode(row(), now)!!
        assertEquals(completed, again)
        assertEquals(10, JSONObject(again.payloadJson).getInt("episodes_watched"))
    }

    @Test
    fun unrelatedPayloadKeysArePreserved() = runBlocking {
        saveTv()
        val payload = JSONObject(repository.advanceEpisode(row(), now)!!.payloadJson)

        assertEquals(8, payload.getInt("personal_rating"))
        assertEquals("2026-01-01T00:00:00.000Z", payload.getString("added_at"))
        assertEquals("keep-me", payload.getString("futureField"))
        assertEquals(10, payload.getInt("number_of_episodes"))
    }

    @Test
    fun concurrentEpisodeAdvanceAndRatingPreserveBothFields() = runBlocking {
        saveTv()
        val stale = row()
        coroutineScope {
            listOf(
                async(Dispatchers.IO) { repository.advanceEpisode(stale, now) },
                async(Dispatchers.IO) { repository.setRating(stale, 9.0) }
            ).awaitAll()
        }
        val stored = row()
        val payload = JSONObject(stored.payloadJson)
        assertEquals(3, payload.getJSONObject("season_progress").getInt("1"))
        assertEquals(9.0, stored.personalRating!!, 0.001)
        assertEquals(9.0, payload.getDouble("personal_rating"), 0.001)
        assertEquals("2026-01-01T00:00:00.000Z", payload.getString("added_at"))
        assertEquals("keep-me", payload.getString("futureField"))
        assertEquals(10, payload.getInt("number_of_episodes"))
    }

    @Test
    fun existingWatchedMarksGainTheNewEpisodeAndMissingMarksStayMissing() = runBlocking {
        saveTv(payload = """{"season_progress":{"1":2},"watched_episodes":{"1":[1,2]}}""")
        val withMarks = JSONObject(repository.advanceEpisode(row(), now)!!.payloadJson)
        val marks = withMarks.getJSONObject("watched_episodes").getJSONArray("1")
        assertEquals(listOf(1, 2, 3), (0 until marks.length()).map { marks.getInt(it) })

        saveTv(payload = """{"season_progress":{"2":4}}""", mediaId = "1397")
        val withoutMarks = JSONObject(repository.advanceEpisode(row(mediaId = "1397"), now)!!.payloadJson)
        assertFalse(withoutMarks.has("watched_episodes"))
    }

    @Test
    fun movieIsRejected() = runBlocking {
        saveTv(
            payload = """{"runtime":120}""",
            mediaType = "movie",
            mediaId = "603"
        )
        val movie = row(mediaType = "movie", mediaId = "603")
        val error = runCatching { repository.advanceEpisode(movie, now) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun backupExportKeepsTheAdvancedProgress() = runBlocking {
        saveTv()
        val activeProfile = profileId()
        val updated = repository.advanceEpisode(row(), now)!!
        assertEquals(activeProfile, updated.profileId)

        val exported = CinethosBackupRepository(database).exportJson(now)
        val items = JSONObject(exported)
            .getJSONArray("profiles").getJSONObject(0)
            .getJSONArray("items")
        val item = (0 until items.length())
            .map { items.getJSONObject(it) }
            .first { it.getString("media_type") == "tv" }
        assertNotNull(item)
        assertEquals(3, item.getJSONObject("season_progress").getInt("1"))
        assertEquals(3, item.getInt("episodes_watched"))
    }
}
