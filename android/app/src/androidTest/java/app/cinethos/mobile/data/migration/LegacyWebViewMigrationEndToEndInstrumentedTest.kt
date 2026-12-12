package app.cinethos.mobile.data.migration

import android.webkit.WebStorage
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.entity.ProfileEntity
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Round 16 — gerçek Android WebView + gerçek Room (bellek içi) uçtan uca
 * göç testi. Okuma, dönüşüm ve içe aktarma aynı akışta çalışır.
 */
@RunWith(AndroidJUnit4::class)
class LegacyWebViewMigrationEndToEndInstrumentedTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var support: LegacyWebViewTestSupport
    private lateinit var filesDir: File
    private var database: CinethosDatabase? = null

    private val legacyData = mapOf(
        "cinetrack.profiles.v1" to
            """[{"id":"profile-alpha","name":"Alpha"},{"id":"profile-beta","name":"Beta"}]""",
        "cinetrack.activeProfile.v1" to "profile-beta",
        "cinetrack.profile.profile-alpha.watchlist.v1" to
            """[{"id":603,"media_type":"movie","title":"The Matrix","status":"watchlist","personal_rating":8.5,"updatedAt":"2025-01-01T00:00:00.000Z"},{"id":1399,"media_type":"tv","title":"Game of Thrones","status":"completed"}]""",
        "cinetrack.profile.profile-alpha.preferences.v1" to
            """{"disliked":["tv:1399"],"hidden":["movie:680"],"providers":[8],"mood":"merak"}""",
        "cinetrack_fav_actors_profile-alpha" to
            """[{"id":6193,"name":"Fixture Actor One","profile_path":null}]""",
        "cinetrack.profile.profile-beta.watchlist.v1" to "[]",
        "cinetrack_deleted_keys_profile-beta" to
            """{"movie:999":"2025-01-02T00:00:00.000Z"}"""
    )

    @Before
    fun setUp() {
        support = LegacyWebViewTestSupport(instrumentation, context)
        WebStorage.getInstance().deleteAllData()
        support.clearAllStorage()
        filesDir = File(context.cacheDir, "legacy-e2e-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        database?.close()
        WebStorage.getInstance().deleteAllData()
        filesDir.deleteRecursively()
    }

    private fun newDatabase(): CinethosDatabase =
        Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
            .also { database = it }

    private fun coordinator(db: CinethosDatabase): LegacyMigrationCoordinator =
        LegacyMigrationCoordinator(
            dao = db.cinethosDao(),
            backupRepository = CinethosBackupRepository(db),
            filesDir = filesDir,
            readLocalStorage = { LegacyWebStorageReader(context).read() }
        )

    @Test
    fun realWebViewDataMigratesIntoRoomAndSecondRunDoesNotImportAgain() = runBlocking {
        support.seed(legacyData)
        val db = newDatabase()
        val dao = db.cinethosDao()

        val first = withTimeout(60_000) { coordinator(db).run() }
        assertEquals(LegacyMigrationCoordinator.Outcome.IMPORTED, first.outcome)

        val profiles = dao.getAllProfiles()
        assertEquals(listOf("PROFILE-ALPHA", "PROFILE-BETA"), profiles.map { it.profileId })
        assertEquals(listOf("Alpha", "Beta"), profiles.map { it.name })
        assertEquals("PROFILE-BETA", dao.getMetadata("activeProfileId"))

        val alphaItems = dao.getSavedItemsForProfile("PROFILE-ALPHA")
        assertEquals(2, alphaItems.size)
        assertEquals(setOf("movie:603", "tv:1399"), alphaItems.map { it.mediaType + ":" + it.mediaId }.toSet())
        assertEquals("The Matrix", alphaItems.first { it.mediaId == "603" }.title)
        assertEquals(8.5, alphaItems.first { it.mediaId == "603" }.personalRating ?: 0.0, 0.0)

        val alphaPreferences = dao.getProfile("PROFILE-ALPHA")?.preferencesJson.orEmpty()
        assertTrue(alphaPreferences.contains("movie:680"))
        assertTrue(alphaPreferences.contains("tv:1399"))

        val actors = dao.getFavoriteActorsForProfile("PROFILE-ALPHA")
        assertEquals(1, actors.size)
        assertEquals(6193L, actors.first().actorId)
        assertEquals("Fixture Actor One", actors.first().name)

        val tombstones = dao.getTombstones("PROFILE-BETA")
        assertEquals(1, tombstones.size)
        assertEquals("movie:999", tombstones.first().mediaKey)

        assertEquals("done", dao.getMetadata("legacyWebMigration.v1"))
        val recovery = File(filesDir, "legacy/legacy-web-storage.json")
        assertTrue("Ham döküm kurtarma dosyası yazılmalı", recovery.isFile)
        assertTrue(recovery.readText(Charsets.UTF_8).contains("cinetrack.profiles.v1"))

        // İkinci çalıştırma veriyi yeniden içe aktarmaz.
        val second = withTimeout(60_000) { coordinator(db).run() }
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_DONE, second.outcome)
        assertEquals(2, dao.countAllSavedItems())
        assertEquals(2, dao.countProfiles())
    }

    @Test
    fun emptyRealWebViewStorageIsSkippedWithoutImport() = runBlocking {
        val db = newDatabase()
        val result = withTimeout(60_000) { coordinator(db).run() }
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_NO_LEGACY_DATA, result.outcome)
        assertEquals(0, db.cinethosDao().countProfiles())
        assertEquals("skipped_no_legacy_data", db.cinethosDao().getMetadata("legacyWebMigration.v1"))
    }

    @Test
    fun malformedStoredJsonIsNotImported() = runBlocking {
        support.seed(
            mapOf(
                "cinetrack.profiles.v1" to "{broken",
                "cinetrack.profile.profile-alpha.watchlist.v1" to "not-json",
                "cinetrack.profile.profile-alpha.preferences.v1" to "not-json"
            )
        )
        val db = newDatabase()
        val result = withTimeout(60_000) { coordinator(db).run() }
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_NO_LEGACY_DATA, result.outcome)
        assertEquals(0, db.cinethosDao().countProfiles())
    }

    @Test
    fun existingNativeDataIsPreservedAndMigrationIsSkipped() = runBlocking {
        support.seed(legacyData)
        val db = newDatabase()
        val dao = db.cinethosDao()
        dao.upsertProfiles(
            listOf(
                ProfileEntity(
                    profileId = "NATIVE-PROFILE",
                    name = "Native",
                    createdAt = "2025-02-01T00:00:00.000Z",
                    preferencesJson = "{}",
                    isDemo = false,
                    sourceSchemaVersion = 3
                )
            )
        )

        val result = withTimeout(60_000) { coordinator(db).run() }
        assertEquals(LegacyMigrationCoordinator.Outcome.SKIPPED_EXISTING_DATA, result.outcome)
        assertEquals(listOf("NATIVE-PROFILE"), dao.getAllProfiles().map { it.profileId })
        assertEquals(0, dao.countAllSavedItems())
        // Göç "done" yazmaz; veri sonradan silinirse yeniden denenebilir kalır.
        assertNotNull(dao.getProfile("NATIVE-PROFILE"))
        assertFalse(dao.getMetadata("legacyWebMigration.v1") == "done")
    }
}
