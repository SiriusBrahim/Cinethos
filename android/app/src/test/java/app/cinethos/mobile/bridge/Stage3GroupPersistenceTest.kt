package app.cinethos.mobile.bridge

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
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

/**
 * Stage 3 kapsamındaki tüm persistence gruplarının gerçek Room DAO üzerinden
 * yazılıp okunabildiğini doğrular. Kapsamlar (profil/global) ve idempotency
 * aynı testte kontrol edilir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Stage3GroupPersistenceTest {
    private lateinit var database: CinethosDatabase

    @Before
    fun createDatabase() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun profile(id: String) =
        ProfileEntity(id, id, "2026-01-01T00:00:00.000Z", "{}", false, 3)

    private suspend fun seedProfiles() {
        database.cinethosDao().insertProfiles(listOf(profile("PROFILE-A"), profile("PROFILE-B")))
    }

    @Test
    fun everyStage3GroupRoundTripsThroughRealRoomDao() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        val globalGroups = setOf(
            "profiles", "activeProfile", "cinemaKunye", "offlineQueue",
            "surfacedHistory", "appSettings", "stockUserData", "seriesIndexUserData"
        )
        val profileGroups = setOf(
            "savedItems", "preferences", "favoriteActors", "tombstones", "skipLog",
            "discoveryHistory", "tasteMap", "uiPreferences", "candidatePoolUserData"
        )

        globalGroups.forEach { group ->
            val payload = """{"group":"$group"}"""
            val records = listOf(Stage3RecordEntity(group, "global", group, payload, 1L))
            dao.applyStage3Write("req-global-$group", "write:$group:global", "{}", group, "global", records)
            val stored = dao.getStage3Records(group, "global").single()
            assertEquals(group, stored.recordKey)
            assertEquals(payload, stored.payloadJson)
        }

        profileGroups.forEach { group ->
            val payload = """{"group":"$group"}"""
            val records = listOf(Stage3RecordEntity(group, "PROFILE-A", group, payload, 1L))
            dao.applyStage3Write("req-profile-$group", "write:$group:PROFILE-A", "{}", group, "PROFILE-A", records)
            assertEquals(payload, dao.getStage3Records(group, "PROFILE-A").single().payloadJson)
            assertTrue("Profil B kapsamı boş kalmalı: $group", dao.getStage3Records(group, "PROFILE-B").isEmpty())
        }
    }

    @Test
    fun repeatedRequestIdIsIdempotentAndDoesNotOverwrite() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        val first = listOf(Stage3RecordEntity("tasteMap", "PROFILE-A", "tasteMap", """{"v":1}""", 1L))
        val second = listOf(Stage3RecordEntity("tasteMap", "PROFILE-A", "tasteMap", """{"v":2}""", 2L))

        dao.applyStage3Write("req-repeat", "write:tasteMap:PROFILE-A", "first", "tasteMap", "PROFILE-A", first)
        val replay = dao.applyStage3Write("req-repeat", "write:tasteMap:PROFILE-A", "second", "tasteMap", "PROFILE-A", second)

        assertEquals("first", replay)
        assertEquals("""{"v":1}""", dao.getStage3Records("tasteMap", "PROFILE-A").single().payloadJson)
    }

    @Test
    fun idempotencyConflictLeavesExistingDataIntact() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        val records = listOf(Stage3RecordEntity("skipLog", "PROFILE-A", "skipLog", """{"v":1}""", 1L))
        dao.applyStage3Write("req-conflict", "write:skipLog:PROFILE-A", "ok", "skipLog", "PROFILE-A", records)

        val result = runCatching {
            dao.applyStage3Write("req-conflict", "write:skinLog:PROFILE-A", "bad", "skipLog", "PROFILE-A", emptyList())
        }

        assertTrue(result.isFailure)
        assertEquals(1, dao.getStage3Records("skipLog", "PROFILE-A").size)
    }

    @Test
    fun profileScopedWriteRequiresExistingProfileRow() = runBlocking {
        val dao = database.cinethosDao()
        val records = listOf(Stage3RecordEntity("discoveryHistory", "PROFILE-MISSING", "discoveryHistory", "{}", 1L))

        val result = runCatching {
            dao.applyStage3Write(
                "req-missing", "write:discoveryHistory:PROFILE-MISSING", "{}",
                "discoveryHistory", "PROFILE-MISSING", records,
                activateProfileId = "PROFILE-MISSING"
            )
        }

        assertTrue(result.isFailure)
        assertTrue(dao.getStage3Records("discoveryHistory", "PROFILE-MISSING").isEmpty())
    }
}
