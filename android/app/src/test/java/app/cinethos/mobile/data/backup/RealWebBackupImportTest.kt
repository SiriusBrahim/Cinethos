package app.cinethos.mobile.data.backup

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.ui.contract.AndroidBackupGateway
import app.cinethos.mobile.ui.contract.BackupRestoreMode
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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

/**
 * Regression suite for the reported "import a JSON backup, the app dies" bug.
 *
 * The document under test reproduces `cinetrack-local-backup-2026-10-23.json`
 * byte-shape (v3 flat, `profile-default`/`ibrahim`, empty-string ratings).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RealWebBackupImportTest {
    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var dao: CinethosDao
    private lateinit var files: InMemoryBackupFileGateway
    private lateinit var service: JsonBackupService
    private lateinit var local: CinethosLocalRepository

    private val document: String by lazy { RealWebBackupFixture.v3Document() }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.cinethosDao()
        files = InMemoryBackupFileGateway(document)
        service = JsonBackupService(database, dao, files)
        local = CinethosLocalRepository(
            dao,
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun realWebBackupDecodesAsSingleProfileV3Document() {
        val decoded = CinethosBackupCodec.decode(document)

        assertEquals(3, decoded.backupVersion)
        assertEquals(3, decoded.schemaVersion)
        assertEquals("PROFILE-DEFAULT", decoded.activeProfileId)
        assertEquals(1, decoded.profiles.size)
        val bundle = decoded.profiles.single()
        assertEquals("PROFILE-DEFAULT", bundle.profile.profileId)
        assertEquals("ibrahim", bundle.profile.name)
        assertEquals(140, bundle.items.size)

        // `personal_rating: ""` means "not rated"; it must never become NaN/0 in Room.
        val unrated = bundle.items.first { it.mediaId == "1155324" }
        assertNull("Empty-string web rating must decode to null.", unrated.personalRating)
        assertEquals("watchlist", unrated.status)
        assertEquals("movie", unrated.mediaType)
        assertEquals("Fildişi Kral", unrated.title)

        // The raw payload is preserved so no web field is lost on re-export.
        val payload = JSONObject(unrated.payloadJson)
        assertEquals(130, payload.getInt("runtime"))
        assertEquals(80, payload.getJSONArray("genre_ids").getInt(0))
        assertTrue(payload.isNull("next_episode_to_air"))
        assertEquals("", payload.getString("personal_rating"))

        val rated = bundle.items.first { it.mediaId == "300000" }
        assertEquals(8.0, rated.personalRating!!, 0.0001)
    }

    @Test
    fun mergeImportKeepsNativeProfilesAndAddsTheBackupProfile() = runBlocking {
        seedNativeProfile()

        val summary = service.import("content://backup/real.json", ImportMode.MERGE, confirmed = true)
            .getOrThrow()

        assertEquals(140, summary.itemCount)
        assertEquals("PROFILE-DEFAULT", summary.activeProfileId)
        assertEquals(
            setOf("PROFILE-NATIVE", "PROFILE-DEFAULT"),
            dao.getAllProfiles().map { it.profileId }.toSet()
        )
        assertEquals(1, dao.countSavedItems("PROFILE-NATIVE"))
        assertEquals(140, dao.countSavedItems("PROFILE-DEFAULT"))
        assertEquals(141, dao.countAllSavedItems())
        // MERGE never deletes rows that the backup does not mention.
        assertNotNull(dao.getSavedItem("PROFILE-NATIVE", "movie", "555"))
    }

    @Test
    fun realSizedBackupImportsWithoutTruncation() {
        runBlocking {
            // The reported file is ~1 MB with ~500 records; mirror that scale.
            val large = RealWebBackupFixture.v3Document(itemCount = 520)
            assertTrue(
                "Fixture must stay under the 25 MiB contract but near the real size.",
                large.toByteArray(Charsets.UTF_8).size in 500_000..CinethosBackupCodec.MAX_BYTES
            )
            files.content = large

            val summary = service
                .import("content://backup/large.json", ImportMode.REPLACE_ALL, confirmed = true)
                .getOrThrow()

            assertEquals(520, summary.itemCount)
            assertEquals(520, dao.countAllSavedItems())
            assertEquals(0, dao.countSavedItems("PROFILE-NATIVE"))
        }
    }

    @Test
    fun importingTheSameBackupTwiceIsIdempotent() = runBlocking {
        seedNativeProfile()

        service.import("content://backup/real.json", ImportMode.MERGE, confirmed = true).getOrThrow()
        val second = service.import("content://backup/real.json", ImportMode.MERGE, confirmed = true)
            .getOrThrow()

        assertEquals(140, second.itemCount)
        assertEquals(141, dao.countAllSavedItems())
        val keys = dao.getAllSavedItems().map { it.profileId + "|" + it.mediaType + "|" + it.mediaId }
        assertEquals("No duplicate rows after re-import.", keys.size, keys.toSet().size)
        assertEquals(2, dao.countProfiles())
    }

    @Test
    fun replaceAllAdoptsBackupDataAndSynchronisesTheActiveProfile() = runBlocking {
        seedNativeProfile()
        val gateway = AndroidBackupGateway(context, database, files)
        local.selectProfile("PROFILE-NATIVE")

        gateway.restore("content://backup/real.json", BackupRestoreMode.REPLACE_ALL)

        // Eski tek profilli (v1–v3 düz) yedek yalnız temsil ettiği profili
        // değiştirir; diğer yerel profiller ve kayıtları korunur (HTML sözleşmesi).
        val profiles = dao.getAllProfiles().map { it.profileId }.toSet()
        assertEquals(setOf("PROFILE-NATIVE", "PROFILE-DEFAULT"), profiles)
        assertEquals(141, dao.countAllSavedItems())
        assertEquals(1, dao.countSavedItems("PROFILE-NATIVE"))
        assertEquals(140, dao.countSavedItems("PROFILE-DEFAULT"))
        assertEquals("PROFILE-DEFAULT", dao.getMetadata("activeProfileId"))
        assertEquals(
            "SharedPreferences must follow the imported active profile.",
            "PROFILE-DEFAULT",
            local.activeProfileId()
        )
    }

    @Test
    fun mergeKeepsTheUsersOwnActiveProfileInSync() = runBlocking {
        seedNativeProfile()
        local.selectProfile("PROFILE-NATIVE")
        val gateway = AndroidBackupGateway(context, database, files)

        gateway.restore("content://backup/real.json", BackupRestoreMode.MERGE)

        assertEquals("PROFILE-NATIVE", local.activeProfileId())
        assertEquals("PROFILE-NATIVE", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun importingTheRealBackupSurvivesAnApplicationRestart() = runBlocking {
        val fileDatabase = CinethosDatabase.build(context, RESTART_DB, allowMainThreadQueries = true)
        lateinit var restarted: CinethosDatabase
        try {
            val restartedFiles = InMemoryBackupFileGateway(document)
            val restartedService = JsonBackupService(
                fileDatabase,
                fileDatabase.cinethosDao(),
                restartedFiles
            )
            restartedService.import("content://backup/real.json", ImportMode.REPLACE_ALL, confirmed = true)
                .getOrThrow()
            fileDatabase.close()

            // Re-open exactly like `CinethosApplication` does on the next cold start.
            restarted = CinethosDatabase.build(context, RESTART_DB, allowMainThreadQueries = true)
            val restartedDao = restarted.cinethosDao()
            val restartedLocal = CinethosLocalRepository(
                restartedDao,
                context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            )
            val active = restartedLocal.ensureDefaultProfile()
            assertEquals("PROFILE-DEFAULT", active.profileId)

            val items = restartedDao.getSavedItemsForProfile(active.profileId)
            assertEquals(140, items.size)
            // Every imported row must map for the UI without throwing.
            val ui = items.map { it.toMediaUi(restartedLocal.getSpecialStatuses(active.profileId)["${it.mediaType}:${it.mediaId}"]) }
            assertEquals(140, ui.size)
            assertEquals(140, ui.map { it.key }.toSet().size)
            assertTrue(ui.any { it.title == "Fildişi Kral" })
            assertNull(ui.first { it.mediaId == "1155324" }.personalRating)
        } finally {
            context.deleteDatabase(RESTART_DB)
        }
    }

    @Test
    fun multiProfileWebBackupRestoresEveryProfileAndPreservesUnrelatedLocalData() = runBlocking {
        val localProfile = ProfileEntity(
            "PROFILE-NATIVE", "Yerel", "", "{}", false, 3
        )
        dao.insertProfile(localProfile)
        dao.insertSavedItems(
            listOf(
                SavedItemEntity(
                    profileId = "PROFILE-NATIVE",
                    mediaType = "movie",
                    mediaId = "99",
                    title = "Yerel kayıt",
                    status = "completed",
                    personalRating = null,
                    updatedAt = "2026-01-01T00:00:00.000Z",
                    payloadJson = """{"id":99,"media_type":"movie","title":"Yerel kayıt","status":"completed"}"""
                )
            )
        )
        files.content = RealWebBackupFixture.v4Document()

        val summary = service.import(
            "content://backup/v4.json",
            ImportMode.REPLACE_ALL,
            confirmed = true
        ).getOrThrow()

        assertEquals(2, summary.profileCount)
        assertEquals(2, summary.itemCount)
        assertEquals("PROFILE-B", summary.activeProfileId)
        assertEquals(
            setOf("PROFILE-NATIVE", "PROFILE-A", "PROFILE-B"),
            dao.getAllProfiles().map { it.profileId }.toSet()
        )
        assertEquals(1, dao.countSavedItems("PROFILE-NATIVE"))
        assertEquals(1, dao.countSavedItems("PROFILE-A"))
        assertEquals(1, dao.countSavedItems("PROFILE-B"))
        assertEquals("Yerel kayıt", dao.getSavedItem("PROFILE-NATIVE", "movie", "99")?.title)
        assertEquals("A Filmi", dao.getSavedItem("PROFILE-A", "movie", "11")?.title)
        assertEquals("B Dizisi", dao.getSavedItem("PROFILE-B", "tv", "22")?.title)
        assertEquals("PROFILE-B", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun brokenOrUnsupportedDocumentsNeverTouchExistingData() = runBlocking {
        seedNativeProfile()
        val before = dao.countAllSavedItems()

        val cases = mapOf(
            "{not-json" to BackupFailureCode.INVALID_DOCUMENT,
            """{"version":99,"items":[]}""" to BackupFailureCode.INVALID_DOCUMENT,
            """{"version":3,"profileId":"PROFILE-X","items":{}}""" to BackupFailureCode.INVALID_DOCUMENT,
            """{"version":3,"profileId":"PROFILE-X","items":[{"id":"","media_type":"movie"}]}"""
                to BackupFailureCode.INVALID_DOCUMENT,
            """{"version":3,"profileId":"PROFILE-X","items":[{"id":1,"media_type":"movie","status":"dropped"}]}"""
                to BackupFailureCode.INVALID_DOCUMENT,
            "" to BackupFailureCode.EMPTY_FILE
        )
        for ((json, code) in cases) {
            files.content = json
            val result = service.import("content://backup/bad.json", ImportMode.REPLACE_ALL, confirmed = true)
            val failure = result.exceptionOrNull()
            assertTrue("Expected a BackupFailure for: ${json.take(40)}", failure is BackupFailure)
            assertEquals("Wrong failure code for: ${json.take(40)}", code, (failure as BackupFailure).code)
        }

        files.content = document
        assertEquals(before, dao.countAllSavedItems())
        assertEquals(listOf("PROFILE-NATIVE"), dao.getAllProfiles().map { it.profileId })
    }

    @Test
    fun databaseFailureDuringImportRestoresThePreviousSnapshot() = runBlocking {
        seedNativeProfile()
        local.selectProfile("PROFILE-NATIVE")
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER abort_import BEFORE INSERT ON saved_items " +
                "WHEN NEW.title = 'Fildişi Kral' BEGIN SELECT RAISE(ABORT, 'injected failure'); END"
        )

        val result = service.import("content://backup/real.json", ImportMode.REPLACE_ALL, confirmed = true)

        val failure = result.exceptionOrNull() as BackupFailure
        assertEquals(BackupFailureCode.ROLLED_BACK, failure.code)
        assertEquals(listOf("PROFILE-NATIVE"), dao.getAllProfiles().map { it.profileId })
        assertEquals(1, dao.countAllSavedItems())
        assertEquals("PROFILE-NATIVE", local.activeProfileId())
        assertEquals("PROFILE-NATIVE", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun importWithoutConfirmationIsRejectedBeforeAnyWrite() = runBlocking {
        seedNativeProfile()

        val result = service.import("content://backup/real.json", ImportMode.REPLACE_ALL, confirmed = false)

        assertEquals(BackupFailureCode.CONFIRMATION_REQUIRED, (result.exceptionOrNull() as BackupFailure).code)
        assertEquals(1, dao.countAllSavedItems())
    }

    @Test
    fun previewSurfacesLiveTombstoneConflictBeforeMergeAndKeepsTheRecord() = runBlocking {
        seedNativeProfile()
        local.selectProfile("PROFILE-NATIVE")
        files.content = """{"version":4,"profiles":[{"id":"PROFILE-NATIVE","items":[],
            "deleted_keys":{"movie:555":"2026-12-01T00:00:00.000Z"}}]}"""
        val gateway = AndroidBackupGateway(context, database, files)

        val preview = gateway.inspect("content://backup/conflict.json", BackupRestoreMode.MERGE)
        assertEquals(1, preview.conflicts.size)
        assertEquals("movie:555", preview.conflicts.single().mediaKey)
        assertEquals("Yerel", preview.conflicts.single().profileName)
        assertEquals("2026-12-01T00:00:00.000Z", preview.conflicts.single().tombstoneDeletedAt)

        val outcome = gateway.restore("content://backup/conflict.json", BackupRestoreMode.MERGE)
        assertEquals(1, outcome.conflictCount)
        assertTrue("Çakışma sonuç mesajında görünmeli.", outcome.message.contains("çakışma"))
        assertNotNull("Yerel canlı kayıt korunmalı.", dao.getSavedItem("PROFILE-NATIVE", "movie", "555"))
        assertEquals(0, dao.getTombstones("PROFILE-NATIVE").size)
    }

    private suspend fun seedNativeProfile() {
        dao.insertProfile(
            ProfileEntity(
                profileId = "PROFILE-NATIVE",
                name = "Yerel",
                createdAt = "2026-01-01T00:00:00.000Z",
                preferencesJson = "{}",
                isDemo = false,
                sourceSchemaVersion = 3
            )
        )
        dao.insertSavedItems(
            listOf(
                SavedItemEntity(
                    profileId = "PROFILE-NATIVE",
                    mediaType = "movie",
                    mediaId = "555",
                    title = "Yerel Kayıt",
                    status = "watchlist",
                    personalRating = null,
                    updatedAt = "2026-01-01T00:00:00.000Z",
                    payloadJson = """{"id":555,"media_type":"movie","title":"Yerel Kayıt","status":"watchlist"}"""
                )
            )
        )
    }

    companion object {
        const val PREFERENCES = "cinethos-local-settings"
        const val RESTART_DB = "cinethos-restart-test.db"
    }
}

/** SAF stand-in so the whole N-04 path runs without a document provider. */
class InMemoryBackupFileGateway(var content: String) : BackupFileGateway {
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
