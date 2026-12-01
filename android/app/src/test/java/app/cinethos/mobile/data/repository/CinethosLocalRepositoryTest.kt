package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CinethosLocalRepositoryTest {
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
            context.getSharedPreferences("repository-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createsAndSelectsIndependentProfiles() = runBlocking {
        val first = repository.createProfile("Birinci")
        val second = repository.createProfile("İkinci")

        repository.selectProfile(second.profileId)

        assertEquals(second.profileId, repository.activeProfileId())
        assertEquals(second.profileId, database.cinethosDao().getMetadata("activeProfileId"))
        assertEquals(listOf(first.profileId, second.profileId), repository.getProfiles().map { it.profileId })
    }

    @Test
    fun watchStatusAndRatingArePersistedInRoomAndPayload() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "movie", "42", "Örnek Film", "watchlist",
            null, null, """{"id":42,"media_type":"movie","title":"Örnek Film","status":"watchlist"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))

        repository.setWatchStatus(item, "completed")
        val completed = repository.getItem(profile.profileId, "movie", "42")!!
        assertEquals("completed", completed.status)
        assertEquals("completed", org.json.JSONObject(completed.payloadJson).getString("status"))

        repository.setRating(completed, 8.5)
        val rated = repository.getItem(profile.profileId, "movie", "42")!!
        assertEquals(8.5, rated.personalRating!!, 0.001)
        assertEquals(8.5, org.json.JSONObject(rated.payloadJson).getDouble("personal_rating"), 0.001)
    }

    @Test
    fun hiddenAndDislikedFlagsAreProfileScopedAndCanBeCleared() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "tv", "77", "Örnek Dizi", "watchlist",
            null, null, """{"id":77,"media_type":"tv","title":"Örnek Dizi","status":"watchlist"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))

        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN)
        assertEquals("hidden", repository.currentSpecialStatus(profile.profileId, "tv", "77"))

        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED)
        assertEquals("disliked", repository.currentSpecialStatus(profile.profileId, "tv", "77"))

        repository.setSpecialStatus(item, null)
        assertNull(repository.currentSpecialStatus(profile.profileId, "tv", "77"))
        assertNotNull(repository.getItem(profile.profileId, "tv", "77"))
    }

    @Test
    fun localSearchDoesNotMixProfiles() = runBlocking {
        val first = repository.createProfile("Birinci")
        val second = repository.createProfile("İkinci")
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(first.profileId, "movie", "1", "Arrival", "completed", null, null, "{}"),
            SavedItemEntity(second.profileId, "movie", "2", "Interstellar", "watchlist", null, null, "{}")
        ))

        assertEquals(listOf("Arrival"), repository.searchLocal(first.profileId, "arr").map { it.title })
        assertTrue(repository.searchLocal(first.profileId, "Interstellar").isEmpty())
    }
}
