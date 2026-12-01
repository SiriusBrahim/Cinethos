package app.cinethos.mobile.data.local

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CinethosDatabaseTest {
    private lateinit var database: CinethosDatabase

    @Before
    fun createDatabase() {
        val context = RuntimeEnvironment.getApplication<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun profileAndMovieAndTvWithSameIdRemainDistinct() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfile(
            ProfileEntity(
                profileId = "PROFILE-TEST",
                name = "Test",
                createdAt = "2026-11-29T00:00:00Z",
                preferencesJson = "{}",
                isDemo = false,
                sourceSchemaVersion = 3
            )
        )

        dao.upsertSavedItems(
            listOf(
                SavedItemEntity("PROFILE-TEST", "movie", "42", "Movie 42", "completed", 8.0, null, """{"id":42}"""),
                SavedItemEntity("PROFILE-TEST", "tv", "42", "Series 42", "watching", null, null, """{"id":42}""")
            )
        )

        assertEquals(1, dao.countProfiles())
        assertEquals(2, dao.countSavedItems("PROFILE-TEST"))
        assertEquals("Movie 42", dao.getSavedItem("PROFILE-TEST", "movie", "42")?.title)
        assertEquals("Series 42", dao.getSavedItem("PROFILE-TEST", "tv", "42")?.title)
    }
    @Test
    fun multiProfileBackupInsertRollsBackAllRowsWhenChildReferenceIsInvalid() = runBlocking {
        val dao = database.cinethosDao()
        val profiles = listOf(
            ProfileEntity("PROFILE-A", "A", "2026-11-29T00:00:00Z", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "2026-11-29T00:00:00Z", "{}", false, 3)
        )
        val invalidItem = SavedItemEntity(
            "PROFILE-MISSING", "movie", "42", "Orphan", "watchlist", null, null, "{}"
        )

        val result = runCatching {
            dao.applyBackupAtomically(
                profiles = profiles,
                items = listOf(invalidItem),
                actors = emptyList(),
                tombstones = emptyList(),
                cinemaKunye = emptyList(),
                metadata = emptyList(),
                replaceAll = true
            )
        }

        assertTrue("Expected the invalid foreign-key reference to fail.", result.isFailure)
        assertEquals("No profile may remain after a failed import transaction.", 0, dao.countProfiles())
    }

}
