package app.cinethos.mobile.data.backup

import androidx.room.Room
import app.cinethos.mobile.bridge.readRoomExportSnapshot
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import androidx.room.withTransaction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class JsonBackupServiceTest {
    private lateinit var database: CinethosDatabase
    private lateinit var dao: CinethosDao
    private lateinit var gateway: FakeGateway
    private lateinit var service: JsonBackupService

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.cinethosDao()
        gateway = FakeGateway()
        service = JsonBackupService(database, dao, gateway)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun exportWritesV4DocumentAndInspectReportsCounts() = runBlocking {
        seed(v4Document(profileId = "PROFILE-A", items = listOf(1L to "One", 2L to "Two")))

        val exported = service.exportTo("content://test/backup.json").getOrThrow()
        assertEquals(1, exported.profileCount)
        assertEquals(2, exported.itemCount)
        val bytes = gateway.written
        assertNotNull("Export must write through the SAF gateway.", bytes)
        val document = bytes!!.toString(Charsets.UTF_8)
        assertEquals(4, JSONObject(document).getInt("version"))

        gateway.content = document
        val preview = service.inspect(
            "content://test/backup.json",
            "backup.json",
            ImportMode.REPLACE_ALL
        ).getOrThrow()
        assertEquals(4, preview.version)
        assertEquals("PROFILE-A", preview.activeProfileId)
        assertEquals(1, preview.profileCount)
        assertEquals(2, preview.itemCount)
        assertEquals(2, preview.currentItemCount)
        assertEquals(0, preview.added)
        assertEquals(2, preview.unchanged)
        assertEquals(0, preview.updated)
        assertEquals(0, preview.removed)
        assertEquals(0, preview.cinemaKunyeCount)
        assertEquals(0, preview.currentCinemaKunyeCount)
    }

    @Test
    fun nativeExportSnapshotReaderPreservesTrulyEmptyRoomState() = runBlocking {
        val snapshot = readRoomExportSnapshot(database, dao)
        assertTrue(snapshot.profiles.isEmpty())
        assertTrue(snapshot.items.isEmpty())
        assertTrue(snapshot.favoriteActors.isEmpty())
        assertTrue(snapshot.tombstones.isEmpty())
        assertTrue(snapshot.cinemaKunye.isEmpty())
        assertTrue(snapshot.metadata.isEmpty())
        assertEquals("", snapshot.activeProfileId)
    }

    @Test
    fun exportDocumentSnapshotDoesNotMixRowsAcrossConcurrentRoomWrites() = runBlocking {
        seed(fullV4Document())

        val readReachedBarrier = CompletableDeferred<Unit>()
        val releaseRead = CompletableDeferred<Unit>()
        // CinethosNativePlugin.exportDocument() calls this exact production snapshot reader.
        // Hold its Room read transaction while a competing multi-table writer waits.
        val snapshotTask = async(Dispatchers.IO) {
            readRoomExportSnapshot(database, dao) {
                readReachedBarrier.complete(Unit)
                releaseRead.await()
            }
        }
        readReachedBarrier.await()

        val writerStarted = CompletableDeferred<Unit>()
        val writerTask = launch(Dispatchers.IO) {
            writerStarted.complete(Unit)
            database.withTransaction {
                val profile = dao.getProfile("PROFILE-A")!!
                dao.upsertProfile(profile.copy(name = "Main-v2"))

                val item = dao.getSavedItem("PROFILE-A", "movie", "42")!!
                dao.upsertSavedItems(listOf(item.copy(title = "Arrival-v2", payloadJson = item.payloadJson.replace("Arrival", "Arrival-v2"))))

                val actor = dao.getFavoriteActorsForProfile("PROFILE-A").first()
                dao.upsertFavoriteActors(listOf(actor.copy(name = "Actor One-v2")))

                val tombstone = dao.getTombstones("PROFILE-A").first()
                dao.upsertTombstones(listOf(tombstone.copy(deletedAt = "2026-12-10T00:00:00.000Z")))

                val cinema = dao.getAllCinemaKunye().first()
                dao.upsertCinemaKunye(listOf(cinema.copy(title = "Arrival-v2")))

                dao.putMetadata(listOf(DocumentMetadataEntity("activeProfileId", "PROFILE-B")))
            }
        }
        writerStarted.await()
        delay(50)
        assertFalse("A competing Room writer must wait while the export read transaction is open.", writerTask.isCompleted)

        releaseRead.complete(Unit)
        val snapshot = snapshotTask.await()
        writerTask.join()

        assertEquals("Main", snapshot.profiles.first { it.profileId == "PROFILE-A" }.name)
        assertEquals(1, snapshot.items.count { it.profileId == "PROFILE-A" })
        assertEquals("Arrival", snapshot.items.first { it.profileId == "PROFILE-A" }.title)
        assertEquals("Actor One", snapshot.favoriteActors.first { it.profileId == "PROFILE-A" }.name)
        assertEquals("2026-12-01T00:00:00.000Z", snapshot.tombstones.first { it.profileId == "PROFILE-A" }.deletedAt)
        assertEquals("Arrival", snapshot.cinemaKunye.first().title)
        // The active profile metadata and every entity collection must belong to the same DB view.
        assertEquals("PROFILE-A", snapshot.activeProfileId)
        assertEquals("PROFILE-A", snapshot.metadata.first { it.key == "activeProfileId" }.value)

        val afterWriter = readRoomExportSnapshot(database, dao)
        assertEquals("Main-v2", afterWriter.profiles.first { it.profileId == "PROFILE-A" }.name)
        assertEquals("Arrival-v2", afterWriter.items.first { it.profileId == "PROFILE-A" }.title)
        assertEquals("Actor One-v2", afterWriter.favoriteActors.first { it.profileId == "PROFILE-A" }.name)
        assertEquals("2026-12-10T00:00:00.000Z", afterWriter.tombstones.first { it.profileId == "PROFILE-A" }.deletedAt)
        assertEquals("Arrival-v2", afterWriter.cinemaKunye.first().title)
        assertEquals("PROFILE-B", afterWriter.activeProfileId)
        assertEquals("PROFILE-B", afterWriter.metadata.first { it.key == "activeProfileId" }.value)
    }

    @Test
    fun emptyRoomFileExportIsRejectedWithoutWritingAnImportableBackup() = runBlocking {
        val result = service.exportTo("content://test/empty-room.json")

        val failure = result.exceptionOrNull() as BackupFailure
        assertEquals(BackupFailureCode.INVALID_DOCUMENT, failure.code)
        assertEquals("Dışa aktarılacak profil yok.", failure.message)
        assertNull("An empty Room database must not produce a normal v4 backup file.", gateway.written)
    }

    @Test
    fun exportIncludesAllBackupOwnedDataClassesFromTheSameRoomSnapshot() = runBlocking {
        seed(fullV4Document())

        val exported = service.exportTo("content://test/full-snapshot.json").getOrThrow()
        assertEquals(2, exported.profileCount)
        assertEquals(1, exported.itemCount)

        val root = JSONObject(gateway.written!!.toString(Charsets.UTF_8))
        assertEquals("PROFILE-A", root.getString("activeProfileId"))
        val profiles = root.getJSONArray("profiles")
        val main = (0 until profiles.length())
            .map { profiles.getJSONObject(it) }
            .first { it.getString("id") == "PROFILE-A" }
        assertEquals("Main", main.getString("name"))
        assertTrue(main.getJSONObject("preferences").getJSONArray("disliked").length() == 1)
        assertEquals(1, main.getJSONArray("items").length())
        assertEquals("completed", main.getJSONArray("items").getJSONObject(0).getString("status"))
        assertEquals(1, main.getJSONArray("favoriteActors").length())
        assertEquals("2026-12-01T00:00:00.000Z", main.getJSONObject("deleted_keys").getString("tv:99"))
        assertEquals(1, root.getJSONObject("cinemaKunye").getJSONObject("entries").length())
    }

    @Test
    fun previewSeparatesMergeFromReplaceAllDeletions() = runBlocking {
        seed(v4Document(profileId = "PROFILE-A", items = listOf(1L to "One", 2L to "Two")))
        gateway.content = v4Document(profileId = "PROFILE-A", items = listOf(1L to "One", 3L to "Three"))

        val merge = service.inspect("content://test/a.json", "a.json", ImportMode.MERGE).getOrThrow()
        assertEquals(1, merge.added)
        assertEquals(0, merge.removed)
        assertEquals(2, merge.currentItemCount)

        val replace = service.inspect("content://test/a.json", "a.json", ImportMode.REPLACE_ALL).getOrThrow()
        assertEquals(1, replace.added)
        assertEquals(1, replace.removed)
    }

    @Test
    fun importWithoutConfirmationIsRejectedAndChangesNothing() = runBlocking {
        seed(v4Document(profileId = "PROFILE-A", items = listOf(1L to "One")))
        gateway.content = v4Document(profileId = "PROFILE-X", items = listOf(9L to "Nine"))

        val result = service.import("content://test/b.json", ImportMode.REPLACE_ALL, confirmed = false)
        val failure = result.exceptionOrNull() as BackupFailure
        assertEquals(BackupFailureCode.CONFIRMATION_REQUIRED, failure.code)
        assertEquals(listOf("PROFILE-A"), dao.getAllProfiles().map { it.profileId })
        assertEquals(1, dao.countAllSavedItems())
    }

    @Test
    fun malformedAndEmptyDocumentsAreRejectedWithoutTouchingData() = runBlocking {
        seed(v4Document(profileId = "PROFILE-A", items = listOf(1L to "One")))

        gateway.content = ""
        val empty = service.inspect("content://test/empty.json", "empty.json", ImportMode.MERGE)
        assertEquals(BackupFailureCode.EMPTY_FILE, (empty.exceptionOrNull() as BackupFailure).code)

        gateway.content = "{\"version\":4,\"profiles\":\"nope\"}"
        val broken = service.inspect("content://test/broken.json", "broken.json", ImportMode.MERGE)
        assertEquals(BackupFailureCode.INVALID_DOCUMENT, (broken.exceptionOrNull() as BackupFailure).code)

        val unsupported = v4Document(profileId = "PROFILE-B", items = listOf(2L to "Two"))
            .replace("\"version\": 4", "\"version\": 99")
        gateway.content = unsupported
        val future = service.import("content://test/future.json", ImportMode.MERGE, confirmed = true)
        assertEquals(BackupFailureCode.INVALID_DOCUMENT, (future.exceptionOrNull() as BackupFailure).code)

        assertEquals(listOf("PROFILE-A"), dao.getAllProfiles().map { it.profileId })
        assertEquals(1, dao.countAllSavedItems())
    }

    @Test
    fun fullV4ReplaceAllVerifiesEveryBackupOwnedTableAndIsIdempotent() = runBlocking {
        seed(v4Document(profileId = "PROFILE-OLD", items = listOf(1L to "Old")))
        gateway.content = """
            {
              "version": 4,
              "schemaVersion": 3,
              "activeProfileId": "PROFILE-A",
              "exportedAt": "2026-12-09T00:00:00.000Z",
              "profiles": [
                {
                  "id": "PROFILE-A",
                  "name": "Main",
                  "createdAt": "2026-01-01T00:00:00.000Z",
                  "preferences": {"disliked": ["movie:5"], "theme": "dark-navy"},
                  "items": [
                    {"id": 42, "media_type": "movie", "title": "Arrival", "status": "completed"}
                  ],
                  "favoriteActors": [{"id": 22, "name": "Actor One"}],
                  "deleted_keys": {"tv:99": "2026-12-01T00:00:00.000Z"},
                  "isDemo": false
                },
                {
                  "id": "PROFILE-B",
                  "name": "Second",
                  "createdAt": "2026-01-02T00:00:00.000Z",
                  "preferences": {},
                  "items": [],
                  "favoriteActors": [],
                  "isDemo": false
                }
              ],
              "cinemaKunye": {
                "schemaVersion": 1,
                "updatedAt": "2026-12-09T00:00:00.000Z",
                "entries": {
                  "arrival-2016": {
                    "contentId": "arrival-2016",
                    "title": "Arrival",
                    "year": 2016,
                    "mediaType": "movie",
                    "tmdbId": 329865,
                    "genreIds": [18, 878],
                    "genres": [{"id": 18, "name": "Dram"}, {"id": 878, "name": "Bilim Kurgu"}],
                    "actors": [],
                    "updatedAt": "2026-12-09T00:00:00.000Z"
                  }
                }
              }
            }
        """.trimIndent()

        val first = service.import("content://test/legacy-v4.json", ImportMode.REPLACE_ALL, confirmed = true).getOrThrow()
        assertEquals(2, first.profileCount)
        assertEquals(1, first.itemCount)
        assertEquals(1, first.favoriteActorCount)
        assertEquals(1, first.tombstoneCount)
        assertEquals(1, first.cinemaKunyeCount)
        assertEquals("PROFILE-A", first.activeProfileId)
        assertEquals(setOf("PROFILE-A", "PROFILE-B"), dao.getAllProfiles().map { it.profileId }.toSet())
        assertEquals(1, dao.countAllSavedItems())
        assertEquals(1, dao.getFavoriteActorsForProfile("PROFILE-A").size)
        assertEquals(1, dao.getAllTombstones().size)
        assertEquals(1, dao.getAllCinemaKunye().size)
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
        assertTrue(dao.getProfile("PROFILE-A")!!.preferencesJson.contains("dark-navy"))

        val second = service.import("content://test/legacy-v4.json", ImportMode.REPLACE_ALL, confirmed = true).getOrThrow()
        assertEquals(first, second)
        assertEquals(2, dao.getAllProfiles().size)
        assertEquals(1, dao.countAllSavedItems())
        assertEquals(1, dao.getFavoriteActorsForProfile("PROFILE-A").size)
        assertEquals(1, dao.getAllTombstones().size)
        assertEquals(1, dao.getAllCinemaKunye().size)
    }

    @Test
    fun failedApplyRestoresPreviousSnapshot() = runBlocking {
        seed(fullV4Document())
        val beforeProfiles = dao.getAllProfiles().sortedBy { it.profileId }
        val beforeItems = dao.getAllSavedItems().sortedWith(compareBy({ it.profileId }, { it.mediaType }, { it.mediaId }))
        val beforeActors = dao.getAllFavoriteActors().sortedWith(compareBy({ it.profileId }, { it.actorId }))
        val beforeTombstones = dao.getAllTombstones().sortedWith(compareBy({ it.profileId }, { it.mediaKey }))
        val beforeCinema = dao.getAllCinemaKunye().sortedBy { it.contentId }
        val beforeMetadata = dao.getAllMetadata().sortedBy { it.key }
        // Deterministic mid-apply failure: the incoming row aborts the insert, so the
        // Room transaction rolls back and the service must restore the snapshot itself.
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER abort_corrupt BEFORE INSERT ON saved_items " +
                "WHEN NEW.title = 'CORRUPT' BEGIN SELECT RAISE(ABORT, 'injected failure'); END"
        )
        gateway.content = v4Document(profileId = "PROFILE-X", items = listOf(7L to "CORRUPT"))

        val result = service.import("content://test/corrupt.json", ImportMode.REPLACE_ALL, confirmed = true)
        val failure = result.exceptionOrNull() as BackupFailure
        assertEquals(BackupFailureCode.ROLLED_BACK, failure.code)

        assertEquals(beforeProfiles, dao.getAllProfiles().sortedBy { it.profileId })
        assertEquals(beforeItems, dao.getAllSavedItems().sortedWith(compareBy({ it.profileId }, { it.mediaType }, { it.mediaId })))
        assertEquals(beforeActors, dao.getAllFavoriteActors().sortedWith(compareBy({ it.profileId }, { it.actorId })))
        assertEquals(beforeTombstones, dao.getAllTombstones().sortedWith(compareBy({ it.profileId }, { it.mediaKey })))
        assertEquals(beforeCinema, dao.getAllCinemaKunye().sortedBy { it.contentId })
        assertEquals(beforeMetadata, dao.getAllMetadata().sortedBy { it.key })
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun failedApplyRestoresAnInitiallyEmptyRoomDatabase() = runBlocking {
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER abort_empty_restore BEFORE INSERT ON saved_items " +
                "WHEN NEW.title = 'CORRUPT' BEGIN SELECT RAISE(ABORT, 'injected failure'); END"
        )
        gateway.content = v4Document(profileId = "PROFILE-X", items = listOf(7L to "CORRUPT"))

        val result = service.import("content://test/corrupt-empty.json", ImportMode.REPLACE_ALL, confirmed = true)
        val failure = result.exceptionOrNull() as BackupFailure
        assertEquals(BackupFailureCode.ROLLED_BACK, failure.code)
        assertTrue("Empty Room state must be restored exactly.", dao.getAllProfiles().isEmpty())
        assertEquals(0, dao.countAllSavedItems())
        assertTrue(dao.getAllTombstones().isEmpty())
        assertTrue(dao.getAllCinemaKunye().isEmpty())
        assertTrue(dao.getAllMetadata().isEmpty())
    }

    private suspend fun seed(document: String) {
        CinethosBackupRepository(database).importJson(document, ImportMode.REPLACE_ALL)
    }

    private fun fullV4Document(): String = """
        {
          "version": 4,
          "schemaVersion": 3,
          "activeProfileId": "PROFILE-A",
          "exportedAt": "2026-12-09T00:00:00.000Z",
          "profiles": [
            {
              "id": "PROFILE-A",
              "name": "Main",
              "createdAt": "2026-01-01T00:00:00.000Z",
              "preferences": {"disliked": ["movie:5"], "theme": "dark-navy"},
              "items": [{"id": 42, "media_type": "movie", "title": "Arrival", "status": "completed"}],
              "favoriteActors": [{"id": 22, "name": "Actor One"}],
              "deleted_keys": {"tv:99": "2026-12-01T00:00:00.000Z"},
              "isDemo": false
            },
            {
              "id": "PROFILE-B",
              "name": "Second",
              "createdAt": "2026-01-02T00:00:00.000Z",
              "preferences": {},
              "items": [],
              "favoriteActors": [],
              "isDemo": false
            }
          ],
          "cinemaKunye": {
            "schemaVersion": 1,
            "updatedAt": "2026-12-09T00:00:00.000Z",
            "entries": {
              "arrival-2016": {
                "contentId": "arrival-2016",
                "title": "Arrival",
                "year": 2016,
                "mediaType": "movie",
                "tmdbId": 329865,
                "genreIds": [18, 878],
                "genres": [{"id": 18, "name": "Dram"}, {"id": 878, "name": "Bilim Kurgu"}],
                "actors": [],
                "updatedAt": "2026-12-09T00:00:00.000Z"
              }
            }
          }
        }
    """.trimIndent()

    private fun v4Document(profileId: String, items: List<Pair<Long, String>>): String {
        val itemJson = items.joinToString(",") { (id, title) ->
            """{"id": $id, "media_type": "movie", "title": "$title", "status": "watchlist"}"""
        }
        return """
            {
              "version": 4,
              "activeProfileId": "$profileId",
              "profiles": [
                {
                  "id": "$profileId",
                  "name": "Test",
                  "createdAt": "2026-01-01T00:00:00Z",
                  "preferences": {},
                  "items": [$itemJson],
                  "favoriteActors": [],
                  "isDemo": false
                }
              ],
              "exportedAt": "2026-12-01T00:00:00Z"
            }
        """.trimIndent()
    }

    private class FakeGateway : BackupFileGateway {
        var content: String = ""
        var written: ByteArray? = null

        override suspend fun readBytes(uri: String, maxBytes: Long): ByteArray {
            val bytes = content.toByteArray(Charsets.UTF_8)
            if (bytes.size > maxBytes) {
                throw BackupFailure(BackupFailureCode.TOO_LARGE, "Dosya çok büyük.")
            }
            return bytes
        }

        override suspend fun writeBytes(uri: String, bytes: ByteArray) {
            written = bytes
        }
    }
}
