package app.cinethos.mobile.bridge

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
        val samePayload = listOf(Stage3RecordEntity("tasteMap", "PROFILE-A", "tasteMap", """{"v":1}""", 2L))

        dao.applyStage3Write("req-repeat", "write:tasteMap:PROFILE-A", "first", "tasteMap", "PROFILE-A", first)
        val replay = dao.applyStage3Write("req-repeat", "write:tasteMap:PROFILE-A", "second", "tasteMap", "PROFILE-A", samePayload)

        assertEquals("first", replay)
        assertEquals("""{"v":1}""", dao.getStage3Records("tasteMap", "PROFILE-A").single().payloadJson)
    }

    @Test
    fun sameRequestIdWithDifferentPayloadIsRejectedSafely() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        val first = listOf(Stage3RecordEntity("tasteMap", "PROFILE-A", "tasteMap", """{"v":1}""", 1L))
        val different = listOf(Stage3RecordEntity("tasteMap", "PROFILE-A", "tasteMap", """{"v":2}""", 2L))

        dao.applyStage3Write("req-diff", "write:tasteMap:PROFILE-A", "first", "tasteMap", "PROFILE-A", first)
        val replay = runCatching {
            dao.applyStage3Write("req-diff", "write:tasteMap:PROFILE-A", "second", "tasteMap", "PROFILE-A", different)
        }

        assertTrue("Farklı payload aynı requestId ile reddedilmeli.", replay.isFailure)
        assertEquals("IDEMPOTENCY_CONFLICT", replay.exceptionOrNull()?.message)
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
    fun candidatePoolMovieAndTvRecordsCoexist() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-pool-movie", "write:candidatePoolUserData:PROFILE-A", "{}",
            "candidatePoolUserData", "PROFILE-A",
            listOf(Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "movie", "{\"items\":[1]}", 1L))
        )
        dao.applyStage3Write(
            "req-pool-tv", "write:candidatePoolUserData:PROFILE-A", "{}",
            "candidatePoolUserData", "PROFILE-A",
            listOf(Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "tv", "{\"items\":[2]}", 1L))
        )

        val records = dao.getStage3Records("candidatePoolUserData", "PROFILE-A").associate { it.recordKey to it.payloadJson }
        assertEquals("{\"items\":[1]}", records["movie"])
        assertEquals("{\"items\":[2]}", records["tv"])
    }

    @Test
    fun updatingTvPoolLeavesMoviePoolUntouched() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-pool-write", "write:candidatePoolUserData:PROFILE-A", "{}",
            "candidatePoolUserData", "PROFILE-A",
            listOf(
                Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "movie", "{\"v\":1}", 1L),
                Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "tv", "{\"v\":1}", 1L)
            )
        )
        dao.applyStage3Write(
            "req-pool-update", "write:candidatePoolUserData:PROFILE-A", "{}",
            "candidatePoolUserData", "PROFILE-A",
            listOf(Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "tv", "{\"v\":2}", 2L))
        )

        val records = dao.getStage3Records("candidatePoolUserData", "PROFILE-A").associate { it.recordKey to it.payloadJson }
        assertEquals("{\"v\":1}", records["movie"])
        assertEquals("{\"v\":2}", records["tv"])
    }

    @Test
    fun surfacedEntriesAndKeysCoexist() = runBlocking {
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-surfaced-entries", "write:surfacedHistory:global", "{}",
            "surfacedHistory", "global",
            listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_entries", "{\"ids\":[1]}", 1L))
        )
        dao.applyStage3Write(
            "req-surfaced-keys", "write:surfacedHistory:global", "{}",
            "surfacedHistory", "global",
            listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_keys", "[\"movie:1\"]", 1L))
        )

        val records = dao.getStage3Records("surfacedHistory", "global").associate { it.recordKey to it.payloadJson }
        assertEquals("{\"ids\":[1]}", records["surfaced_entries"])
        assertEquals("[\"movie:1\"]", records["surfaced_keys"])
    }

    @Test
    fun deletingSurfacedEntriesKeepsSurfacedKeys() = runBlocking {
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-surfaced-both", "write:surfacedHistory:global", "{}",
            "surfacedHistory", "global",
            listOf(
                Stage3RecordEntity("surfacedHistory", "global", "surfaced_entries", "{\"ids\":[1]}", 1L),
                Stage3RecordEntity("surfacedHistory", "global", "surfaced_keys", "[\"movie:1\"]", 1L)
            )
        )

        dao.applyStage3Delete(
            "req-surfaced-delete", "delete:surfacedHistory:global:surfaced_entries", "{}",
            "surfacedHistory", "global", "surfaced_entries"
        )

        val records = dao.getStage3Records("surfacedHistory", "global")
        assertEquals(1, records.size)
        assertEquals("surfaced_keys", records.single().recordKey)
        assertEquals("[\"movie:1\"]", records.single().payloadJson)
    }

    @Test
    fun concurrentWritesToSameGroupAndScopeDoNotLoseRecords() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        coroutineScope {
            (1..12).map { index ->
                async(Dispatchers.Default) {
                    dao.applyStage3Write(
                        "req-concurrent-$index", "write:candidatePoolUserData:PROFILE-A", "{}",
                        "candidatePoolUserData", "PROFILE-A",
                        listOf(
                            Stage3RecordEntity(
                                "candidatePoolUserData", "PROFILE-A", "key-$index",
                                "{\"index\":$index}", index.toLong()
                            )
                        )
                    )
                }
            }.awaitAll()
        }

        val records = dao.getStage3Records("candidatePoolUserData", "PROFILE-A")
        assertEquals(12, records.size)
        assertEquals((1..12).map { "key-$it" }.toSet(), records.map { it.recordKey }.toSet())
    }

    @Test
    fun replayedRequestIdDoesNotChangeStoredRecords() = runBlocking {
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-replay-entries", "write:surfacedHistory:global", "first",
            "surfacedHistory", "global",
            listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_entries", "{\"v\":1}", 1L))
        )
        dao.applyStage3Write(
            "req-replay-keys", "write:surfacedHistory:global", "{}",
            "surfacedHistory", "global",
            listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_keys", "[\"movie:1\"]", 1L))
        )

        val replay = dao.applyStage3Write(
            "req-replay-entries", "write:surfacedHistory:global", "second",
            "surfacedHistory", "global",
            listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_entries", "{\"v\":1}", 9L))
        )

        assertEquals("first", replay)
        val records = dao.getStage3Records("surfacedHistory", "global").associate { it.recordKey to it.payloadJson }
        assertEquals("{\"v\":1}", records["surfaced_entries"])
        assertEquals("[\"movie:1\"]", records["surfaced_keys"])
    }

    @Test
    fun failedTransactionPreservesExistingRecords() = runBlocking {
        seedProfiles()
        val dao = database.cinethosDao()
        dao.applyStage3Write(
            "req-rollback-initial", "write:candidatePoolUserData:PROFILE-A", "{}",
            "candidatePoolUserData", "PROFILE-A",
            listOf(
                Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "movie", "{\"v\":1}", 1L),
                Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "tv", "{\"v\":1}", 1L)
            )
        )

        val result = runCatching {
            dao.applyStage3Write(
                "req-rollback-fail", "write:candidatePoolUserData:PROFILE-A", "{}",
                "candidatePoolUserData", "PROFILE-A",
                listOf(Stage3RecordEntity("candidatePoolUserData", "PROFILE-A", "movie", "{\"v\":9}", 9L)),
                activateProfileId = "PROFILE-MISSING"
            )
        }

        assertTrue(result.isFailure)
        val records = dao.getStage3Records("candidatePoolUserData", "PROFILE-A").associate { it.recordKey to it.payloadJson }
        assertEquals("{\"v\":1}", records["movie"])
        assertEquals("{\"v\":1}", records["tv"])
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
