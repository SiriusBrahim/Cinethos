package app.cinethos.mobile.data.migration

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LegacyMigrationCoordinatorTest {

    private lateinit var database: CinethosDatabase
    private lateinit var dao: app.cinethos.mobile.data.local.dao.CinethosDao
    private lateinit var filesDir: File

    private val storage = mapOf(
        "cinetrack.profiles.v1" to """[{"id":"profile-a","name":"Ana Profil"}]""",
        "cinetrack.activeProfile.v1" to "profile-a",
        "cinetrack.profile.profile-a.watchlist.v1" to
            """[{"id":27205,"media_type":"movie","title":"Inception","status":"completed"}]""",
        "cinetrack.profile.profile-a.preferences.v1" to
            """{"hidden":["movie:680"],"disliked":[],"providers":[],"mood":"","reminders":false,"notified":[]}"""
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.cinethosDao()
        filesDir = java.nio.file.Files.createTempDirectory("legacy-migration").toFile()
    }

    @After
    fun tearDown() {
        database.close()
        filesDir.deleteRecursively()
    }

    private fun coordinator(read: suspend () -> LegacyWebStorageReadResult) = LegacyMigrationCoordinator(
        dao = dao,
        backupRepository = CinethosBackupRepository(database),
        filesDir = filesDir,
        readLocalStorage = read
    )

    @Test
    fun importsIntoAnEmptyDatabaseOnlyOnce() = runBlocking {
        val first = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, first.outcome)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-A").size)
        assertEquals("Inception", dao.getSavedItemsForProfile("PROFILE-A").single().title)
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
        assertTrue(File(filesDir, "legacy/legacy-web-storage.json").isFile)

        val second = coordinator { error("ikinci kez okunmamalı") }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_DONE, second.outcome)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-A").size)
    }

    @Test
    fun doesNotOverwriteExistingNativeData() = runBlocking {
        dao.insertProfile(
            app.cinethos.mobile.data.local.entity.ProfileEntity(
                profileId = "PROFILE-NATIVE",
                name = "Native",
                createdAt = "2026-12-01T09:00:00.000Z",
                preferencesJson = "{}",
                isDemo = false,
                sourceSchemaVersion = 3
            )
        )
        dao.upsertSavedItems(
            listOf(
                SavedItemEntity(
                    profileId = "PROFILE-NATIVE",
                    mediaType = "movie",
                    mediaId = "603",
                    title = "Matrix",
                    status = "completed",
                    personalRating = 9.0,
                    updatedAt = "2026-12-01T09:00:00.000Z",
                    payloadJson = "{}"
                )
            )
        )

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-NATIVE").size)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
    }

    @Test
    fun failedReadIsNotMarkedDoneAndCanRetry() = runBlocking {
        val failed = coordinator { LegacyWebStorageReadResult.ReadFailed(IllegalStateException("WebView yok")) }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.FAILED_RETRYABLE, failed.outcome)

        val retry = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, retry.outcome)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-A").size)
    }

    @Test
    fun emptyReadIsSkippedNoLegacyData() = runBlocking {
        val result = coordinator { LegacyWebStorageReadResult.SuccessEmpty }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_NO_LEGACY_DATA, result.outcome)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
        assertEquals("skipped_no_legacy_data", dao.getMetadata("legacyWebMigration.v1"))
    }

    @Test
    fun timeoutIsRetryable() = runBlocking {
        val result = coordinator { LegacyWebStorageReadResult.Timeout }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.FAILED_RETRYABLE, result.outcome)
        assertEquals("failed_retryable", dao.getMetadata("legacyWebMigration.v1"))
    }

    @Test
    fun cancellationIsRetryable() = runBlocking {
        val result = coordinator { LegacyWebStorageReadResult.Cancelled }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.FAILED_RETRYABLE, result.outcome)
    }

    @Test
    fun recoveryFileWriteFailureBlocksImport() = runBlocking {
        // filesDir'i salt okunur bir dosya yaparak yazmayı engelle.
        val badDir = File(filesDir, "not-a-dir")
        badDir.writeText("x")
        val coord = LegacyMigrationCoordinator(
            dao = dao,
            backupRepository = CinethosBackupRepository(database),
            filesDir = badDir,
            readLocalStorage = { LegacyWebStorageReadResult.SuccessWithData(storage) }
        )
        val result = coord.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.FAILED_RETRYABLE, result.outcome)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
    }

}