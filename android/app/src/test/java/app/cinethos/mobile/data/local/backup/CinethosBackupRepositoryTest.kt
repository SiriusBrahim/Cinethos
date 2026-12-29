package app.cinethos.mobile.data.local.backup

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CinethosBackupRepositoryTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosBackupRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosBackupRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun v4MultiProfileImportExportImportPreservesPayloadsAndMetadata() = runBlocking {
        val original = v4Fixture()
        val first = repository.importJson(original, ImportMode.REPLACE_ALL)
        assertEquals(2, first.profileCount)
        assertEquals(2, first.itemCount)
        assertEquals(1, first.favoriteActorCount)
        assertEquals(1, first.tombstoneCount)
        assertEquals(1, first.cinemaKunyeCount)
        assertEquals("PROFILE-B", first.activeProfileId)

        val exported = repository.exportJson("2026-12-01T00:00:00Z")
        val root = JSONObject(exported)
        assertEquals(4, root.getInt("version"))
        assertEquals("PROFILE-B", root.getString("activeProfileId"))
        assertEquals(2, root.getJSONArray("profiles").length())
        assertEquals("PROFILE-A", root.getJSONArray("profiles").getJSONObject(0).getString("id"))
        val exportedItems = root.getJSONArray("profiles").getJSONObject(0).getJSONArray("items")
        val movie = (0 until exportedItems.length())
            .map { exportedItems.getJSONObject(it) }
            .first { it.getString("media_type") == "movie" }
        assertEquals("preserve-me", movie.getString("futureField"))
        assertEquals(2, movie.getJSONObject("season_progress").getInt("1"))
        assertEquals("director-cut", movie.getJSONObject("customMetadata").getString("edition"))
        assertEquals("movie:41", root.getJSONArray("profiles").getJSONObject(0)
            .getJSONObject("deleted_keys").keys().next())
        assertEquals("https://image.tmdb.org/t/p/w500/actor.jpg",
            root.getJSONArray("profiles").getJSONObject(0)
                .getJSONArray("favoriteActors").getJSONObject(0).getString("profile_path"))
        assertEquals("extended-note", root.getJSONObject("cinemaKunye")
            .getJSONObject("entries").getJSONObject("winter-sleep-2014").getString("customNote"))

        val secondDatabase = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val secondRepository = CinethosBackupRepository(secondDatabase)
            val restored = secondRepository.importJson(exported, ImportMode.REPLACE_ALL)
            assertEquals(first.profileCount, restored.profileCount)
            assertEquals(first.itemCount, restored.itemCount)
            assertEquals(first.favoriteActorCount, restored.favoriteActorCount)
            assertEquals(first.tombstoneCount, restored.tombstoneCount)
            assertEquals(first.cinemaKunyeCount, restored.cinemaKunyeCount)
            val reExport = JSONObject(secondRepository.exportJson("2026-12-01T00:00:00Z"))
            assertEquals(root.getJSONArray("profiles").length(), reExport.getJSONArray("profiles").length())
            assertEquals("Profiles must survive export/import/export without payload changes.",
                canonicalJson(root.getJSONArray("profiles")),
                canonicalJson(reExport.getJSONArray("profiles")))
            assertEquals("CinemaKunye must survive export/import/export without payload changes.",
                canonicalJson(root.getJSONObject("cinemaKunye")),
                canonicalJson(reExport.getJSONObject("cinemaKunye")))
            val reExportItems = reExport.getJSONArray("profiles").getJSONObject(0).getJSONArray("items")
            val reExportMovie = (0 until reExportItems.length())
                .map { reExportItems.getJSONObject(it) }
                .first { it.getString("media_type") == "movie" }
            assertEquals(movie.getString("futureField"), reExportMovie.getString("futureField"))
        } finally {
            secondDatabase.close()
        }
    }

    @Test
    fun backupImportWritesStage3ProfileSnapshotsAtomicallyAndPreservesOtherStage3Data() = runBlocking {
        val dao = database.cinethosDao()
        dao.upsertStage3Records(listOf(Stage3RecordEntity("surfacedHistory", "global", "surfaced_entries", "[]", 1L)))
        repository.importJson(v4Fixture(), ImportMode.REPLACE_ALL)
        val profiles = dao.getStage3Records("profiles", "global").single()
        val active = dao.getStage3Records("activeProfile", "global").single()
        assertEquals("\"PROFILE-B\"", active.payloadJson)
        val profileArray = JSONArray(profiles.payloadJson)
        assertEquals(2, profileArray.length())
        assertEquals("PROFILE-A", profileArray.getJSONObject(0).getString("id"))
        assertEquals(2, JSONArray(dao.getStage3Records("savedItems", "PROFILE-A").single().payloadJson).length())
        assertEquals(1, JSONArray(dao.getStage3Records("favoriteActors", "PROFILE-A").single().payloadJson).length())
        assertTrue(dao.getStage3Records("tombstones", "PROFILE-A").single().payloadJson.contains("movie:41"))
        assertTrue(dao.getStage3Records("surfacedHistory", "global").isNotEmpty())
    }

    /**
     * Aynı yedeğin ikinci kez içe aktarılması duplicate üretmez; Stage 3
     * aynaları ve aktif profil de tutarlı kalır.
     */
    @Test
    fun repeatedReplaceAllImportIsIdempotentAndKeepsStage3MirrorConsistent() = runBlocking {
        val dao = database.cinethosDao()
        repository.importJson(v4Fixture(), ImportMode.REPLACE_ALL)
        val firstProfiles = dao.getAllProfiles().map { it.profileId }
        val firstItems = dao.countAllSavedItems()
        val firstActors = dao.getAllFavoriteActors().size

        repository.importJson(v4Fixture(), ImportMode.REPLACE_ALL)

        assertEquals(firstProfiles, dao.getAllProfiles().map { it.profileId })
        assertEquals(firstItems, dao.countAllSavedItems())
        assertEquals(firstActors, dao.getAllFavoriteActors().size)
        assertEquals(2, JSONArray(dao.getStage3Records("profiles", "global").single().payloadJson).length())
        assertEquals("\"PROFILE-B\"", dao.getStage3Records("activeProfile", "global").single().payloadJson)
        assertEquals(2, JSONArray(dao.getStage3Records("savedItems", "PROFILE-A").single().payloadJson).length())
    }

    @Test
    fun replaceAllBackupPersistsExplicitEmptyStage3GroupsForLegacyRecoverySafety() = runBlocking {
        repository.importJson(v4Fixture(), ImportMode.REPLACE_ALL)
        val dao = database.cinethosDao()

        // PROFILE-B is intentionally empty in the backup. The native importer
        // must persist explicit empty rows, not omit them; otherwise stale
        // WebView data could be mistaken for a missing migration group.
        val savedItems = dao.getStage3Records("savedItems", "PROFILE-B").single()
        val preferences = dao.getStage3Records("preferences", "PROFILE-B").single()
        val favoriteActors = dao.getStage3Records("favoriteActors", "PROFILE-B").single()
        val tombstones = dao.getStage3Records("tombstones", "PROFILE-B").single()

        assertEquals(0, JSONArray(savedItems.payloadJson).length())
        val prefs = JSONObject(preferences.payloadJson)
        assertEquals(0, prefs.optJSONArray("disliked")?.length() ?: 0)
        assertEquals(0, prefs.optJSONArray("providers")?.length() ?: 0)
        assertEquals("", prefs.optString("mood", ""))
        assertFalse(prefs.optBoolean("reminders", false))
        assertEquals(0, prefs.optJSONArray("notified")?.length() ?: 0)
        assertEquals(0, JSONArray(favoriteActors.payloadJson).length())
        assertEquals(0, JSONObject(tombstones.payloadJson).length())
    }

    @Test
    fun legacyReplaceAllBackupAlsoPersistsExplicitEmptyStage3Groups() = runBlocking {
        val legacy = """
            {
              "version": 3,
              "profileId": "PROFILE-LEGACY-EMPTY",
              "profileName": "Legacy Empty",
              "items": [],
              "preferences": {"disliked": [], "providers": [], "mood": ""},
              "favoriteActors": [],
              "isDemo": false
            }
        """.trimIndent()

        repository.importJson(legacy, ImportMode.REPLACE_ALL)
        val dao = database.cinethosDao()
        assertEquals(0, JSONArray(dao.getStage3Records("savedItems", "PROFILE-LEGACY-EMPTY").single().payloadJson).length())
        assertEquals(0, JSONObject(dao.getStage3Records("preferences", "PROFILE-LEGACY-EMPTY").single().payloadJson).optJSONArray("disliked")?.length() ?: 0)
        assertEquals(0, JSONArray(dao.getStage3Records("favoriteActors", "PROFILE-LEGACY-EMPTY").single().payloadJson).length())
        assertEquals(0, JSONObject(dao.getStage3Records("tombstones", "PROFILE-LEGACY-EMPTY").single().payloadJson).length())
    }

    @Test
    fun legacyVersionsOneToThreeAreAcceptedAsSingleProfileBackups() {
        for (version in 1..3) {
            val json = """
                {
                  "version": $version,
                  "profileId": "PROFILE-LEGACY",
                  "profileName": "Legacy",
                  "items": [
                    {"id": 7, "media_type": "movie", "title": "Legacy Film",
                     "status": "completed", "personal_rating": 8}
                  ],
                  "preferences": {"disliked": ["movie:8"], "providers": ["8"]},
                  "favoriteActors": [{"id": 12, "name": "Legacy Actor"}],
                  "isDemo": false
                }
            """.trimIndent()
            val decoded = CinethosBackupCodec.decode(json)
            assertEquals(version, decoded.backupVersion)
            assertEquals(1, decoded.profiles.size)
            assertEquals("PROFILE-LEGACY", decoded.profiles.single().profile.profileId)
            assertEquals(1, decoded.profiles.single().items.size)
        }
    }

    @Test
    fun mergeRetainsProfilesNotPresentInIncomingBackup() = runBlocking {
        database.cinethosDao().insertProfile(
            ProfileEntity("PROFILE-KEEP", "Keep", "", "{}", false, 3)
        )
        repository.importJson(v4Fixture(), ImportMode.MERGE)
        val ids = database.cinethosDao().getAllProfiles().map { it.profileId }.toSet()
        assertTrue(ids.contains("PROFILE-KEEP"))
        assertTrue(ids.contains("PROFILE-A"))
        assertTrue(ids.contains("PROFILE-B"))
    }

    @Test
    fun replaceAllRemovesExistingProfilesOnlyAfterBackupHasValidated() = runBlocking {
        database.cinethosDao().insertProfile(
            ProfileEntity("PROFILE-KEEP", "Keep", "", "{}", false, 3)
        )
        val bad = """{"version":4,"profiles":[{"id":"PROFILE-A","items":[{"id":0,"media_type":"movie"}]}]}"""
        assertTrue(runCatching {
            repository.importJson(bad, ImportMode.REPLACE_ALL)
        }.isFailure)
        assertEquals(1, database.cinethosDao().countProfiles())

        repository.importJson(v4Fixture(), ImportMode.REPLACE_ALL)
        val ids = database.cinethosDao().getAllProfiles().map { it.profileId }.toSet()
        assertFalse(ids.contains("PROFILE-KEEP"))
        assertEquals(setOf("PROFILE-A", "PROFILE-B"), ids)
    }

    @Test
    fun rejectsFutureVersionMalformedV4AndDuplicateProfileIds() {
        assertTrue(runCatching {
            CinethosBackupCodec.decode("""{"version":5,"profiles":[]}""")
        }.isFailure)
        assertTrue(runCatching {
            CinethosBackupCodec.decode("""{"version":4,"items":[]}""")
        }.isFailure)
        assertTrue(runCatching {
            CinethosBackupCodec.decode(
                """{"version":4,"profiles":[{"id":"PROFILE-A"},{"id":"profile-a"}]}"""
            )
        }.isFailure)
        assertTrue(runCatching {
            CinethosBackupCodec.decode("{not-json")
        }.isFailure)
    }

    @Test
    fun profileIdNormalizationMatchesWebTransliterationRules() {
        val decoded = CinethosBackupCodec.decode(
            """{"version":4,"profiles":[{"id":"profile-Þorđe","items":[]}]}"""
        )
        assertEquals("PROFILE-THORDE", decoded.profiles.single().profile.profileId)
    }

    @Test
    fun mediaTypeIsPartOfThePrimaryKeyAndCustomIdsRemainStrings() {
        val decoded = CinethosBackupCodec.decode(
            """{"version":4,"activeProfileId":"PROFILE-A","profiles":[
              {"id":"PROFILE-A","items":[
                {"id":42,"media_type":"movie","title":"Film","status":"completed"},
                {"id":42,"media_type":"tv","name":"Series","status":"watching"},
                {"id":"custom-local_1","media_type":"movie","title":"Local","status":"watchlist"}
              ]}] }"""
        )
        val items = decoded.profiles.single().items
        assertEquals(3, items.size)
        assertEquals(setOf("movie:42", "tv:42", "movie:custom-local_1"),
            items.map { it.mediaType + ":" + it.mediaId }.toSet())
    }


    private fun canonicalJson(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> {
            val keys = mutableListOf<String>()
            val iterator = value.keys()
            while (iterator.hasNext()) keys += iterator.next()
            keys.sorted().joinToString(prefix = "{", postfix = "}") { key ->
                JSONObject.quote(key) + ":" + canonicalJson(value.get(key))
            }
        }
        is JSONArray -> (0 until value.length()).joinToString(prefix = "[", postfix = "]") {
            canonicalJson(value.get(it))
        }
        is String -> JSONObject.quote(value)
        else -> value.toString()
    }

    private fun v4Fixture(): String = """
        {
          "version": 4,
          "schemaVersion": 3,
          "engineVersion": "v3.2.0",
          "activeProfileId": "PROFILE-B",
          "revision": 17,
          "updatedAt": "2026-11-30T22:00:00Z",
          "profiles": [
            {
              "id": "PROFILE-A",
              "name": "Main",
              "createdAt": "2024-01-01T00:00:00Z",
              "preferences": {"disliked": ["movie:9"], "hidden": ["tv:8"],
                "providers": ["8"], "mood": "dark", "reminders": true,
                "notified": ["tv:8:2026-12-01"]},
              "items": [
                {"id": 42, "media_type": "movie", "title": "Winter Sleep",
                 "status": "completed", "personal_rating": 9,
                 "season_progress": {"1": 2}, "futureField": "preserve-me",
                 "customMetadata": {"edition": "director-cut"}},
                {"id": 42, "media_type": "tv", "name": "Winter Series",
                 "status": "watching", "futureField": "tv-preserve"}
              ],
              "favoriteActors": [{"id": 7, "name": "Actor One",
                "profile_path": "https://image.tmdb.org/t/p/w500/actor.jpg",
                "character": "Lead"}],
              "deleted_keys": {"movie:41": "2026-11-30T10:00:00Z"},
              "isDemo": false
            },
            {
              "id": "PROFILE-B",
              "name": "Second",
              "createdAt": "2025-01-01T00:00:00Z",
              "preferences": {"disliked": [], "providers": [], "mood": ""},
              "items": [],
              "favoriteActors": [],
              "isDemo": true
            }
          ],
          "cinemaKunye": {
            "schemaVersion": 1,
            "updatedAt": "2026-11-30T20:00:00Z",
            "entries": {
              "winter-sleep-2014": {
                "contentId": "winter-sleep-2014", "title": "Winter Sleep",
                "year": 2014, "mediaType": "movie", "tmdbId": 100,
                "genreIds": [18], "genres": [{"id": 18, "name": "Drama"}],
                "actors": [{"id": 7, "name": "Actor One"}],
                "updatedAt": "2026-11-30T20:00:00Z",
                "customNote": "extended-note"
              }
            }
          },
          "exportedAt": "2026-11-30T22:00:00Z"
        }
    """.trimIndent()
}
