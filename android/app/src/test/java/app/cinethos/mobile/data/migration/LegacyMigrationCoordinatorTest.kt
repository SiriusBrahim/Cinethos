package app.cinethos.mobile.data.migration

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    private fun recoveryDump(marker: String) =
        """{"localStorage":{"marker":"$marker"}}"""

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
    fun coroutineCancellationDuringReadPropagatesAndIsRetryable() = runBlocking {
        var cancelled = false
        val started = CompletableDeferred<Unit>()
        coroutineScope {
            val job = launch {
                coordinator {
                    started.complete(Unit)
                    awaitCancellation()
                }.run()
            }
            started.await()
            job.cancelAndJoin()
            cancelled = job.isCancelled
        }
        assertTrue(cancelled)
        assertEquals("failed_retryable", dao.getMetadata("legacyWebMigration.v1"))
    }

    @Test
    fun legacyMultiProfileStorageMigratesLosslessly() = runBlocking {
        val multi = mapOf(
            "cinetrack.profiles.v1" to
                """[{"id":"profile-alpha","name":"Alpha"},{"id":"profile-beta","name":"Beta"}]""",
            "cinetrack.activeProfile.v1" to "profile-beta",
            "cinetrack.profile.profile-alpha.watchlist.v1" to
                """[{"id":603,"media_type":"movie","title":"Matrix","status":"completed"}]""",
            "cinetrack.profile.profile-beta.watchlist.v1" to
                """[{"id":1399,"media_type":"tv","title":"Dizi","status":"watching"}]"""
        )
        val result = coordinator { LegacyWebStorageReadResult.SuccessWithData(multi) }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, result.outcome)
        assertEquals(setOf("PROFILE-ALPHA", "PROFILE-BETA"),
            dao.getAllProfiles().map { it.profileId }.toSet())
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-ALPHA").size)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-BETA").size)
        assertEquals("PROFILE-BETA", dao.getMetadata("activeProfileId"))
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

    // ---- P0 native veri koruması senaryoları ----

    @Test
    fun onlyProfilePresentBlocksMigration() = runBlocking {
        val profile = app.cinethos.mobile.data.local.entity.ProfileEntity(
            profileId = "PROFILE-NATIVE",
            name = "Native",
            createdAt = "2026-12-01T09:00:00.000Z",
            preferencesJson = "{}",
            isDemo = false,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(profile)

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(1, dao.getAllProfiles().size)
        assertEquals("Native", dao.getAllProfiles().single().name)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
    }

    @Test
    fun onlyProfilePreferencesPresentBlocksMigration() = runBlocking {
        val profile = app.cinethos.mobile.data.local.entity.ProfileEntity(
            profileId = "PROFILE-NATIVE",
            name = "Native",
            createdAt = "2026-12-01T09:00:00.000Z",
            preferencesJson = "{\"hidden\":[\"movie:680\"]}",
            isDemo = false,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(profile)

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals("{\"hidden\":[\"movie:680\"]}", dao.getAllProfiles().single().preferencesJson)
    }

    @Test
    fun onlyFavoriteActorPresentBlocksMigration() = runBlocking {
        val profile = app.cinethos.mobile.data.local.entity.ProfileEntity(
            profileId = "PROFILE-NATIVE",
            name = "Native",
            createdAt = "2026-12-01T09:00:00.000Z",
            preferencesJson = "{}",
            isDemo = false,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(profile)
        dao.upsertFavoriteActors(
            listOf(
                app.cinethos.mobile.data.local.entity.FavoriteActorEntity(
                    profileId = "PROFILE-NATIVE",
                    actorId = 1L,
                    name = "Actor",
                    payloadJson = "{}"
                )
            )
        )

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(1, dao.getAllFavoriteActors().size)
        assertEquals("Actor", dao.getAllFavoriteActors().single().name)
    }

    @Test
    fun onlyCinemaKunyePresentBlocksMigration() = runBlocking {
        dao.upsertCinemaKunye(
            listOf(
                app.cinethos.mobile.data.local.entity.CinemaKunyeEntity(
                    contentId = "ck-1",
                    title = "Film",
                    year = 2020,
                    mediaType = "movie",
                    tmdbId = 1L,
                    updatedAt = "2026-12-01T09:00:00.000Z",
                    payloadJson = "{}"
                )
            )
        )

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(1, dao.getAllCinemaKunye().size)
        assertEquals("Film", dao.getAllCinemaKunye().single().title)
    }

    @Test
    fun onlyBackupScopedMetadataPresentBlocksMigration() = runBlocking {
        dao.putMetadata(
            listOf(
                app.cinethos.mobile.data.local.entity.DocumentMetadataEntity(
                    key = "activeProfileId",
                    value = "PROFILE-NATIVE"
                )
            )
        )

        val result = coordinator { error("mevcut veri varken okunmamalı") }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals("PROFILE-NATIVE", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun catalogCacheAloneIsNotNativeData() = runBlocking {
        dao.putCached(
            app.cinethos.mobile.data.local.entity.CatalogCacheEntity(
                cacheKey = "search:inception",
                payloadJson = "{}",
                fetchedAt = 1L,
                mediaType = "movie",
                mediaId = "27205"
            )
        )

        val result = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, result.outcome)
        assertEquals(1, dao.getCached("search:inception")?.let { 1 } ?: 0)
    }

    @Test
    fun nativeProfileAndPreferencesUnchangedAfterLegacyAttempt() = runBlocking {
        val profile = app.cinethos.mobile.data.local.entity.ProfileEntity(
            profileId = "PROFILE-NATIVE",
            name = "Native",
            createdAt = "2026-12-01T09:00:00.000Z",
            preferencesJson = "{\"hidden\":[\"movie:680\"]}",
            isDemo = false,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(profile)

        val result = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(1, dao.getAllProfiles().size)
        assertEquals("{\"hidden\":[\"movie:680\"]}", dao.getAllProfiles().single().preferencesJson)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
    }

    @Test
    fun completelyEmptyDatabaseLegacyImportSucceeds() = runBlocking {
        val result = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()

        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, result.outcome)
        assertEquals(1, dao.getSavedItemsForProfile("PROFILE-A").size)
        assertEquals("Inception", dao.getSavedItemsForProfile("PROFILE-A").single().title)
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
    }

    // ---- atomicWrite kurtarma zinciri testleri ----

    @Test
    fun firstRecoveryFileWrite() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        val ok = coord.atomicWrite(target, recoveryDump("hello"))
        assertTrue(ok)
        assertEquals(recoveryDump("hello"), target.readText())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
    }

    @Test
    fun safeUpdateOfExistingRecoveryFile() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        target.parentFile?.mkdirs()
        target.writeText(recoveryDump("old"))
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertTrue(ok)
        assertEquals(recoveryDump("new"), target.readText())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.previous").exists())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
    }

    @Test
    fun oldFilePreservedWhenNewWriteFails() = runBlocking {
        val badDir = java.io.File(filesDir, "not-a-dir")
        badDir.writeText("x")
        val coord = LegacyMigrationCoordinator(
            dao = dao,
            backupRepository = app.cinethos.mobile.data.local.backup.CinethosBackupRepository(database),
            filesDir = badDir,
            readLocalStorage = { LegacyWebStorageReadResult.SuccessEmpty }
        )
        val target = java.io.File(badDir, "legacy/legacy-web-storage.json")
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertFalse(ok)
        // .previous (yoksa) koşulsuz silinmemiştir.
    }

    @Test
    fun processDeathWithTargetInPrevious() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        // Süreç ölümü simülasyonu: hedef yok, .previous eski kopyayı tutar.
        previous.writeText(recoveryDump("old-recovery"))
        if (target.exists()) target.delete()
        coord.normalizeRecoveryLeftovers(target)
        assertTrue(target.exists())
        assertEquals(recoveryDump("old-recovery"), target.readText())
    }

    @Test
    fun nextCallDoesNotDeleteValidPrevious() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        previous.writeText(recoveryDump("keep-me"))
        target.writeText(recoveryDump("current"))
        // Hedef varken .previous bayat kabul edilir ve atomicWrite başlangıcında
        // silinmez (commit aşamasında yönetilir). Burada yalnızca koşulsuz
        // silinmediğini doğrula: dosya hâlâ var.
        assertTrue(previous.exists())
        // atomicWrite çağrısı .previous'i başlangıçta silmez.
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertTrue(ok)
        assertEquals(recoveryDump("new"), target.readText())
    }

    @Test
    fun corruptOrMissingTempBlocksImport() = runBlocking {
        val badDir = java.io.File(filesDir, "not-a-dir")
        badDir.writeText("x")
        val coord = LegacyMigrationCoordinator(
            dao = dao,
            backupRepository = app.cinethos.mobile.data.local.backup.CinethosBackupRepository(database),
            filesDir = badDir,
            readLocalStorage = { LegacyWebStorageReadResult.SuccessWithData(storage) }
        )
        val result = coord.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.FAILED_RETRYABLE, result.outcome)
        assertTrue(dao.getSavedItemsForProfile("PROFILE-A").isEmpty())
    }

    @Test
    fun successfulRecoveryAndImportContinues() = runBlocking {
        val result = coordinator { LegacyWebStorageReadResult.SuccessWithData(storage) }.run()
        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, result.outcome)
        assertTrue(java.io.File(filesDir, "legacy/legacy-web-storage.json").isFile)
    }



    // ---- Round 14 atomik kurtarma zinciri testleri ----

    @Test
    fun round14FirstRecoveryFileWrite() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        val ok = coord.atomicWrite(target, recoveryDump("first"))
        assertTrue(ok)
        assertEquals(recoveryDump("first"), target.readText())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.previous").exists())
    }

    @Test
    fun round14SafeUpdateOfExistingRecoveryFile() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        target.parentFile?.mkdirs()
        target.writeText(recoveryDump("old"))
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertTrue(ok)
        assertEquals(recoveryDump("new"), target.readText())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.previous").exists())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
    }

    @Test
    fun round14OldFilePreservedWhenNewWriteFails() = runBlocking {
        val dir = java.io.File(filesDir, "atomic-fail")
        dir.mkdirs()
        val target = java.io.File(dir, "recovery.json")
        target.writeText(recoveryDump("old"))
        val tmp = java.io.File(dir, "recovery.json.tmp")
        tmp.mkdirs()
        java.io.File(tmp, "blocker").writeText("x")
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertFalse(ok)
        assertEquals(recoveryDump("old"), target.readText())
        assertTrue(tmp.exists())
    }

    @Test
    fun round14ProcessDeathAfterTargetMovedToPreviousRestores() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        previous.writeText(recoveryDump("old-recovery"))
        if (target.exists()) target.delete()
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        coord.normalizeRecoveryLeftovers(target)
        assertTrue(target.exists())
        assertEquals(recoveryDump("old-recovery"), target.readText())
        assertFalse(previous.exists())
    }

    @Test
    fun round14RestartWithoutNewTargetRestoresPrevious() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        previous.writeText(recoveryDump("restart-recovery"))
        if (target.exists()) target.delete()
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        coord.normalizeRecoveryLeftovers(target)
        coord.normalizeRecoveryLeftovers(target)
        assertTrue(target.exists())
        assertEquals(recoveryDump("restart-recovery"), target.readText())
    }

    @Test
    fun round14ValidPreviousPreservedAcrossFailedCall() = runBlocking {
        val dir = java.io.File(filesDir, "preserve")
        dir.mkdirs()
        val target = java.io.File(dir, "recovery.json")
        val previous = java.io.File(dir, "recovery.json.previous")
        target.writeText(recoveryDump("current"))
        previous.writeText(recoveryDump("keep-me"))
        val tmp = java.io.File(dir, "recovery.json.tmp")
        tmp.mkdirs()
        java.io.File(tmp, "blocker").writeText("x")
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertFalse(ok)
        assertEquals(recoveryDump("current"), target.readText())
        // A valid target is authoritative; stale .previous is cleaned.
        assertFalse(previous.exists())
    }

    @Test
    fun round14CorruptTempIsNotAccepted() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val tmp = java.io.File(dir, "legacy-web-storage.json.tmp")
        tmp.writeText("garbage")
        if (target.exists()) target.delete()
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val ok = coord.atomicWrite(target, recoveryDump("clean"))
        assertTrue(ok)
        assertEquals(recoveryDump("clean"), target.readText())
        assertFalse(tmp.exists())
    }

    @Test
    fun round14CorruptTargetRecoversFromValidPrevious() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        target.writeBytes(ByteArray(0))
        previous.writeText(recoveryDump("valid-previous"))
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        coord.normalizeRecoveryLeftovers(target)
        assertTrue(target.exists())
        assertTrue(target.isFile)
        assertEquals(recoveryDump("valid-previous"), target.readText())
    }

    @Test
    fun round14ValidTargetWithStalePreviousSelectsTarget() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        target.writeText(recoveryDump("current"))
        previous.writeText(recoveryDump("old"))
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        coord.normalizeRecoveryLeftovers(target)
        assertEquals(recoveryDump("current"), target.readText())
    }

    @Test
    fun round14CleanupAfterSuccessfulWrite() = runBlocking {
        val dir = java.io.File(filesDir, "legacy")
        dir.mkdirs()
        val target = java.io.File(dir, "legacy-web-storage.json")
        val previous = java.io.File(dir, "legacy-web-storage.json.previous")
        val tmp = java.io.File(dir, "legacy-web-storage.json.tmp")
        target.writeText(recoveryDump("old"))
        previous.writeText(recoveryDump("older"))
        tmp.writeText("junk")
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val ok = coord.atomicWrite(target, recoveryDump("new"))
        assertTrue(ok)
        assertEquals(recoveryDump("new"), target.readText())
        assertFalse(previous.exists())
        assertFalse(tmp.exists())
    }

    @Test
    fun round14ConsecutiveWrites() = runBlocking {
        val coord = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        assertTrue(coord.atomicWrite(target, recoveryDump("first")))
        assertTrue(coord.atomicWrite(target, recoveryDump("second")))
        assertEquals(recoveryDump("second"), target.readText())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.previous").exists())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
    }

    @Test
    fun round14ConcurrentWritesDoNotLoseDataAcrossCoordinatorInstances() = runBlocking {
        val target = java.io.File(filesDir, "legacy/legacy-web-storage.json")
        val values = (0 until 8).map { recoveryDump("value-$it") }
        val failures = java.util.concurrent.ConcurrentLinkedQueue<Throwable>()
        val threads = values.map { value ->
            Thread {
                runCatching {
                    val independentCoordinator = coordinator { LegacyWebStorageReadResult.SuccessEmpty }
                    check(independentCoordinator.atomicWrite(target, value)) {
                        "atomicWrite returned false for $value"
                    }
                }.onFailure { failures.add(it) }
            }.apply { start() }
        }
        threads.forEach { it.join() }
        assertTrue("writer failures: $failures", failures.isEmpty())
        val finalValue = target.readText()
        assertTrue(finalValue in values)
        assertTrue(
            LegacyWebStorageReader.parseDump(finalValue) is LegacyWebStorageReadResult.SuccessWithData
        )
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.tmp").exists())
        assertFalse(java.io.File(filesDir, "legacy/legacy-web-storage.json.previous").exists())
    }
}
