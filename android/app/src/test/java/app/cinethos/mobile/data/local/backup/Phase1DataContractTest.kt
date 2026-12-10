package app.cinethos.mobile.data.local.backup

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.backup.InMemoryBackupFileGateway
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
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

/**
 * Faz 1 — ortak veri sözleşmeleri.
 *
 * Web `document-normalize.ts` / `keys.ts` / `document-types.ts` ile Android
 * codec+Room yolunu aynı gerçek fixture (P-008) ve gerçek veritabanı üzerinde
 * karşılaştırır. Bu dosya yalnızca okuma/doğrulama yapar; üretim davranışını
 * değiştiren her fark ayrıca düzeltilip burada kanıtlanır.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase1DataContractTest {
    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosBackupRepository
    private lateinit var local: CinethosLocalRepository
    private lateinit var files: InMemoryBackupFileGateway
    private lateinit var service: JsonBackupService

    private val fixture: JSONObject by lazy {
        val stream = javaClass.getResourceAsStream("/parity/p-008.json")
            ?: error("P-008 fixture bulunamadı.")
        JSONObject(stream.bufferedReader().use { it.readText() })
    }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosBackupRepository(database)
        local = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
        )
        files = InMemoryBackupFileGateway("")
        service = JsonBackupService(database, database.cinethosDao(), files)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // ---------------------------------------------------------------- A. kimlik

    @Test
    fun movieAndTvWithTheSameNumericIdStaySeparateRows() = runBlocking {
        repository.importJson(
            """{"version":4,"activeProfileId":"PROFILE-A","profiles":[{"id":"PROFILE-A","items":[
                {"id":42,"media_type":"movie","title":"Film","status":"completed","personal_rating":8},
                {"id":42,"media_type":"tv","title":"Dizi","status":"watching"}
            ]}]}""",
            ImportMode.REPLACE_ALL
        )
        val dao = database.cinethosDao()
        assertEquals(2, dao.countSavedItems("PROFILE-A"))
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "42"))
        assertNotNull(dao.getSavedItem("PROFILE-A", "tv", "42"))

        local.removeItem("PROFILE-A", "movie", "42")
        assertNotNull("Film kaydı silinince aynı ID'li dizi korunmalı.",
            dao.getSavedItem("PROFILE-A", "tv", "42"))
        assertNull(dao.getSavedItem("PROFILE-A", "movie", "42"))
        assertEquals(listOf("movie:42"), dao.getTombstones("PROFILE-A").map { it.mediaKey })
    }

    @Test
    fun customIdsAndLegacyHyphenKeysAreCanonicalized() {
        val decoded = CinethosBackupCodec.decode(
            """{"version":4,"activeProfileId":"PROFILE-A","profiles":[{
                "id":"PROFILE-A",
                "preferences":{"disliked":["movie-603","tv:680","music:1"],
                    "hidden":["tv-42"],"providers":[8]},
                "items":[{"id":"custom-local_1","media_type":"movie","title":"Yerel","status":"watchlist"}],
                "deleted_keys":{"movie-900":"2026-11-20T10:00:00.000Z","bogus:1":"2026-11-20T10:00:00.000Z"}
            }]}"""
        )
        val bundle = decoded.profiles.single()
        assertEquals("movie:custom-local_1", bundle.items.single().mediaType + ":" + bundle.items.single().mediaId)
        assertEquals(mapOf("movie:900" to "2026-11-20T10:00:00.000Z"),
            bundle.tombstones.associate { it.mediaKey to it.deletedAt })
        val preferences = JSONObject(bundle.profile.preferencesJson)
        assertEquals(listOf("movie:603", "tv:680"), preferences.getJSONArray("disliked").toStringList())
        assertEquals(listOf("tv:42"), preferences.getJSONArray("hidden").toStringList())
        assertEquals("Bilinmeyen tercih alanı korunmalı.", 8, preferences.getJSONArray("providers").getInt(0))
    }

    @Test
    fun invalidAndDuplicateIdsAreRejected() {
        val invalid = listOf(
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[{"id":0,"media_type":"movie"}]}]}""",
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[{"id":"custom-","media_type":"movie"}]}]}""",
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[{"id":"abc","media_type":"movie"}]}]}""",
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[
                {"id":5,"media_type":"movie"},{"id":5,"media_type":"movie"}]}]}"""
        )
        for (json in invalid) {
            assertTrue("Geçersiz belge kabul edilmemeli: $json",
                runCatching { CinethosBackupCodec.decode(json) }.isFailure)
        }
    }

    @Test
    fun saveItemKeepsDifferentIdsWithTheSameTitleAsSeparateRows() = runBlocking {
        database.cinethosDao().insertProfile(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3)
        )
        val saved = local.saveItem(
            "PROFILE-A", "movie", "603", "The Matrix", "watchlist", """{"id":603,"media_type":"movie"}"""
        )
        assertEquals("movie:603", saved.mediaType + ":" + saved.mediaId)

        val tv = local.saveItem(
            "PROFILE-A", "tv", "603", "The Matrix", "watchlist", """{"id":603,"media_type":"tv"}"""
        )
        assertEquals("tv:603", tv.mediaType + ":" + tv.mediaId)

        // P1-2 / A13: aynı başlık farklı kimlikle gelirse sessiz birleştirme YOK.
        // Yeni satır yazılır, eski satır korunur ve çift kayıt paneli kullanıcıya sorar.
        val sameTitle = local.saveItem(
            "PROFILE-A", "movie", "999", "  the  MATRIX ", "completed", "{}"
        )
        assertEquals("movie:999", sameTitle.mediaType + ":" + sameTitle.mediaId)
        assertEquals(
            "watchlist",
            database.cinethosDao().getSavedItem("PROFILE-A", "movie", "603")?.status
        )

        // Benzer ama farklı başlık da ayrı satırdır.
        local.saveItem("PROFILE-A", "movie", "604", "The Matrix Reloaded", "watchlist", "{}")
        assertEquals(4, local.getSavedItems("PROFILE-A").size)
        assertEquals(
            "Aynı başlıklı iki kayıt onay için aday olmalı.",
            true,
            local.duplicateCandidates("PROFILE-A").isNotEmpty()
        )
    }

    @Test
    fun sameMediaKeyIsIsolatedPerProfile() = runBlocking {
        database.cinethosDao().insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "", "{}", false, 3)
        ))
        local.saveItem("PROFILE-A", "movie", "603", "A Filmi", "completed", "{}")
        local.saveItem("PROFILE-B", "movie", "603", "B Filmi", "watchlist", "{}")
        assertEquals("A Filmi", local.getSavedItems("PROFILE-A").single().title)
        assertEquals("B Filmi", local.getSavedItems("PROFILE-B").single().title)
    }

    // --------------------------------------------------------- B. kayıpsızlık

    @Test
    fun allUserFieldsAndUnknownFieldsSurviveRoomExportRoundTrip() = runBlocking {
        val document = """
            {"version":4,"schemaVersion":3,"activeProfileId":"PROFILE-A","profiles":[{
              "id":"PROFILE-A","name":"A","createdAt":"2026-01-01T00:00:00.000Z",
              "preferences":{"disliked":["movie:9"],"hidden":["tv:8"],"providers":["8"],
                "mood":"dark","reminders":true,"notified":["tv:8:2026-12-01"],
                "experimentalPreference":{"keep":true}},
              "items":[{
                "id":42,"media_type":"movie","title":"Kayıpsız","status":"completed",
                "personal_rating":9,"ratedAt":"2026-01-02T00:00:00.000Z",
                "completedAt":"2026-01-03T00:00:00.000Z",
                "status_changed_at":"2026-01-04T00:00:00.000Z",
                "addedAt":"2026-01-01T00:00:00.000Z","updatedAt":"2026-01-05T00:00:00.000Z",
                "custom":true,"note":"kullanıcı notu","userTags":["a","b"],
                "watchProviders":{"flatrate":[8]},"futureField":{"x":1}
              }],
              "favoriteActors":[{"id":7,"name":"Aktör","unknownActorField":"koru"}],
              "deleted_keys":{"movie:41":"2026-11-30T10:00:00.000Z"}
            }]}
        """.trimIndent()
        repository.importJson(document, ImportMode.REPLACE_ALL)
        val exported = JSONObject(repository.exportJson("2026-12-05T00:00:00.000Z"))
        val profile = exported.getJSONArray("profiles").getJSONObject(0)
        val item = profile.getJSONArray("items").getJSONObject(0)

        assertEquals("completed", item.getString("status"))
        assertEquals(9, item.getInt("personal_rating"))
        assertEquals("2026-01-02T00:00:00.000Z", item.getString("ratedAt"))
        assertEquals("2026-01-03T00:00:00.000Z", item.getString("completedAt"))
        assertEquals("2026-01-04T00:00:00.000Z", item.getString("status_changed_at"))
        assertEquals("2026-01-05T00:00:00.000Z", item.getString("updatedAt"))
        assertEquals("kullanıcı notu", item.getString("note"))
        assertEquals("b", item.getJSONArray("userTags").getString(1))
        assertEquals(8, item.getJSONObject("watchProviders").getJSONArray("flatrate").getInt(0))
        assertEquals(1, item.getJSONObject("futureField").getInt("x"))
        assertTrue(item.getBoolean("custom"))

        val preferences = profile.getJSONObject("preferences")
        assertEquals("dark", preferences.getString("mood"))
        assertTrue(preferences.getBoolean("reminders"))
        assertTrue(preferences.getJSONObject("experimentalPreference").getBoolean("keep"))
        assertEquals("movie:9", preferences.getJSONArray("disliked").getString(0))
        assertEquals("tv:8", preferences.getJSONArray("hidden").getString(0))

        val actor = profile.getJSONArray("favoriteActors").getJSONObject(0)
        assertEquals("koru", actor.getString("unknownActorField"))
    }

    @Test
    fun deletedTombstoneAndPreferenceStayIndependent() = runBlocking {
        database.cinethosDao().insertProfile(
            ProfileEntity("PROFILE-A", "A", "", """{"disliked":["movie:9"],"hidden":["tv:8"]}""", false, 3)
        )
        local.saveItem("PROFILE-A", "movie", "42", "Kayıt", "watchlist", "{}")
        local.removeItem("PROFILE-A", "movie", "42")
        val dao = database.cinethosDao()
        assertEquals(listOf("movie:42"), dao.getTombstones("PROFILE-A").map { it.mediaKey })
        val prefs = JSONObject(dao.getProfile("PROFILE-A")!!.preferencesJson)
        assertEquals("movie:9", prefs.getJSONArray("disliked").getString(0))
        assertEquals("tv:8", prefs.getJSONArray("hidden").getString(0))
    }

    // ------------------------------------------------------- C. JSON v1–v4

    @Test
    fun p008EveryVersionProducesTheWebEffectiveLibraryState() {
        val expected = fixture.getJSONObject("expected")
        val payloads = fixture.getJSONObject("input").getJSONObject("payloads")
        for (version in listOf("v1", "v2", "v3", "v4")) {
            val decoded = CinethosBackupCodec.decode(payloads.getJSONObject(version).toString())
            val web = expected.getJSONObject(version)

            assertEquals("$version sürümü", web.getInt("version"), decoded.backupVersion)
            assertEquals("$version schemaVersion", web.getInt("schemaVersion"), decoded.schemaVersion)
            assertEquals("$version aktif profil", web.getString("activeProfileId"), decoded.activeProfileId)

            val webProfiles = web.getJSONArray("profiles")
            assertEquals("$version profil sayısı", webProfiles.length(), decoded.profiles.size)
            for (index in 0 until webProfiles.length()) {
                val webProfile = webProfiles.getJSONObject(index)
                val bundle = decoded.profiles[index]
                assertEquals("$version profil kimliği", webProfile.getString("id"), bundle.profile.profileId)
                assertEquals("$version kayıt anahtarları",
                    webProfile.getJSONArray("itemKeys").toStringList(),
                    bundle.items.map { it.mediaType + ":" + it.mediaId }.sorted())
                val preferences = JSONObject(bundle.profile.preferencesJson)
                assertEquals("$version hidden",
                    webProfile.getJSONArray("hidden").toStringList(),
                    preferences.optJSONArray("hidden").toStringList().sorted())
                assertEquals("$version disliked",
                    webProfile.getJSONArray("disliked").toStringList(),
                    preferences.optJSONArray("disliked").toStringList().sorted())
                assertEquals("$version favori oyuncular",
                    webProfile.getJSONArray("favoriteActors").toLongList(),
                    bundle.favoriteActors.map { it.actorId }.sorted())
                val webDeleted = webProfile.getJSONObject("deletedKeys")
                val deletedKeys = mutableListOf<String>()
                val iterator = webDeleted.keys()
                while (iterator.hasNext()) deletedKeys += iterator.next()
                assertEquals("$version tombstone anahtarları",
                    deletedKeys.sorted(), bundle.tombstones.map { it.mediaKey }.sorted())
                for (key in deletedKeys) {
                    assertEquals("$version tombstone damgası $key",
                        webDeleted.getString(key), bundle.tombstones.first { it.mediaKey == key }.deletedAt)
                }
            }

            val active = decoded.profiles.first { it.profile.profileId == decoded.activeProfileId }
            assertEquals("$version aktif kütüphane",
                web.getJSONArray("activeItems").toStringList(),
                active.items.map { it.mediaType + ":" + it.mediaId }.sorted())

            val webRevision = if (web.isNull("revision")) 1 else web.getInt("revision")
            assertEquals("$version revision",
                webRevision.toString(), decoded.metadata.first { it.key == "revision" }.value)
            assertEquals("$version profil şema sürümü",
                decoded.schemaVersion, decoded.profiles.first().profile.sourceSchemaVersion)
        }
    }

    @Test
    fun p008EveryErrorPayloadIsRejectedBeforeAnyWrite() = runBlocking {
        val errors = fixture.getJSONObject("input").getJSONArray("errorPayloads")
        for (index in 0 until errors.length()) {
            val name = errors.getJSONObject(index).getString("name")
            val text = errors.getJSONObject(index).getString("text")
            assertTrue("$name reddedilmeli",
                runCatching { CinethosBackupCodec.decode(text) }.isFailure)
            assertTrue("$name veritabanına yazmamalı",
                runCatching { repository.importJson(text, ImportMode.REPLACE_ALL) }.isFailure)
            assertEquals("$name sonrası profil kalmamalı", 0, database.cinethosDao().countProfiles())
        }
    }

    @Test
    fun emptyListsAndBoundaryValuesRoundTrip() = runBlocking {
        repository.importJson(
            """{"version":4,"profiles":[{"id":"PROFILE-A","preferences":{"disliked":[],"hidden":[]},
                "items":[],"favoriteActors":[],"deleted_keys":{}}]}""",
            ImportMode.REPLACE_ALL
        )
        val root = JSONObject(repository.exportJson("2026-12-05T00:00:00.000Z"))
        val profile = root.getJSONArray("profiles").getJSONObject(0)
        assertEquals(0, profile.getJSONArray("items").length())
        assertEquals(0, profile.getJSONArray("favoriteActors").length())
        assertFalse("Boş tombstone nesnesi yazılmamalı.", profile.has("deleted_keys"))
    }

    // -------------------------------------------------- D. aktif profil + Flow

    @Test
    fun activeProfileSwitchRedirectsEveryFlowQuery() = runBlocking {
        database.cinethosDao().insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "2026-01-01T00:00:00.000Z", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "2026-02-01T00:00:00.000Z", "{}", false, 3)
        ))
        local.saveItem("PROFILE-A", "movie", "1", "A Filmi", "completed", "{}")
        local.saveItem("PROFILE-B", "tv", "2", "B Dizisi", "watching", "{}")

        assertEquals(listOf("A Filmi"), local.observeItems("PROFILE-A").first().map { it.title })
        assertEquals(listOf("B Dizisi"), local.observeItems("PROFILE-B").first().map { it.title })

        local.selectProfile("PROFILE-A")
        assertEquals("PROFILE-A", local.activeProfileId())
        assertEquals("PROFILE-A", database.cinethosDao().getMetadata("activeProfileId"))

        local.selectProfile("PROFILE-B")
        assertEquals("PROFILE-B", local.activeProfileId())
        assertEquals(listOf("B Dizisi"), local.observeItems("PROFILE-B").first().map { it.title })
        assertEquals(1, local.getSavedItems("PROFILE-A").size)
    }

    @Test
    fun activeProfileIsRestoredByEnsureDefaultProfileOnColdStart() = runBlocking {
        database.cinethosDao().insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "2026-01-01T00:00:00.000Z", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "2026-02-01T00:00:00.000Z", "{}", false, 3)
        ))
        local.selectProfile("PROFILE-B")
        val restored = local.ensureDefaultProfile()
        assertEquals("PROFILE-B", restored.profileId)
    }

    @Test
    fun userDataOfOtherProfilesNeverLeaksAfterMerge() = runBlocking {
        database.cinethosDao().insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "", "{}", false, 3)
        ))
        local.saveItem("PROFILE-A", "movie", "1", "A Filmi", "completed", "{}")
        local.saveItem("PROFILE-B", "movie", "2", "B Filmi", "watchlist", "{}")
        repository.importJson(
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[
                {"id":3,"media_type":"movie","title":"Yeni","status":"watchlist"}]}]}""",
            ImportMode.MERGE
        )
        assertEquals(setOf("A Filmi", "Yeni"),
            local.getSavedItems("PROFILE-A").map { it.title }.toSet())
        assertEquals(listOf("B Filmi"), local.getSavedItems("PROFILE-B").map { it.title })
    }

    @Test
    fun mergeResolvesLiveRecordAndTombstoneConflictsByEffectiveTimestamp() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfile(ProfileEntity("PROFILE-A", "A", "", "{}", false, 3))
        dao.upsertTombstones(listOf(
            app.cinethos.mobile.data.local.entity.TombstoneEntity(
                "PROFILE-A", "movie:10", "2026-03-01T00:00:00.000Z"
            ),
            app.cinethos.mobile.data.local.entity.TombstoneEntity(
                "PROFILE-A", "movie:30", "2026-01-01T00:00:00.000Z"
            )
        ))
        dao.insertSavedItems(listOf(
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-A", "movie", "20", "Yerel Canlı", "completed", 9.0,
                "2026-03-05T00:00:00.000Z",
                """{"id":20,"media_type":"movie","title":"Yerel Canlı","status":"completed","updatedAt":"2026-03-05T00:00:00.000Z"}"""
            )
        ))

        repository.importJson(
            """{"version":4,"profiles":[{"id":"PROFILE-A",
                "items":[
                  {"id":10,"media_type":"movie","title":"Eski Yedek","status":"watchlist",
                   "updatedAt":"2026-02-01T00:00:00.000Z"},
                  {"id":30,"media_type":"movie","title":"Yeni Yedek","status":"watchlist",
                   "updatedAt":"2026-02-01T00:00:00.000Z"}
                ],
                "deleted_keys":{"movie:20":"2026-03-01T00:00:00.000Z"}}]}""",
            ImportMode.MERGE
        )

        assertNull("Daha yeni tombstone eski yedekle canlandırılmamalı.",
            dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertNotNull("Tombstone'dan yeni canlı kayıt korunmalı.",
            dao.getSavedItem("PROFILE-A", "movie", "20"))
        assertNotNull("Tombstone'dan yeni yedek kaydı tombstone'u çözmeli.",
            dao.getSavedItem("PROFILE-A", "movie", "30"))
        assertEquals(setOf("movie:10"), dao.getTombstones("PROFILE-A").map { it.mediaKey }.toSet())
    }

    // ------------------------------- 1. canlı kayıt ↔ daha yeni tombstone

    @Test
    fun mergeReportsNewerTombstoneConflictWithoutDeletingOrApplying() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "", "{}", false, 3)
        ))
        val liveA = app.cinethos.mobile.data.local.entity.SavedItemEntity(
            "PROFILE-A", "movie", "20", "Canlı A", "completed", 9.0,
            "2026-03-05T00:00:00.000Z",
            """{"id":20,"media_type":"movie","title":"Canlı A","status":"completed","updatedAt":"2026-03-05T00:00:00.000Z"}"""
        )
        val liveB = app.cinethos.mobile.data.local.entity.SavedItemEntity(
            "PROFILE-B", "movie", "20", "Canlı B", "watchlist", null,
            "2026-03-05T00:00:00.000Z",
            """{"id":20,"media_type":"movie","title":"Canlı B","status":"watchlist","updatedAt":"2026-03-05T00:00:00.000Z"}"""
        )
        dao.insertSavedItems(listOf(liveA, liveB))
        files.content = """{"version":4,"profiles":[{"id":"PROFILE-A","items":[],
            "deleted_keys":{"movie:20":"2026-06-01T00:00:00.000Z"}}]}"""

        val preview = service.inspect("content://b.json", "b.json", ImportMode.MERGE).getOrThrow()
        assertEquals(1, preview.conflicts.size)
        assertEquals("movie:20", preview.conflicts.single().mediaKey)
        assertEquals("PROFILE-A", preview.conflicts.single().profileId)
        assertEquals("2026-06-01T00:00:00.000Z", preview.conflicts.single().tombstoneDeletedAt)

        val summary = service.import("content://b.json", ImportMode.MERGE, confirmed = true).getOrThrow()
        assertEquals(1, summary.conflicts.size)
        assertNotNull("Yerel canlı kayıt silinmemeli.", dao.getSavedItem("PROFILE-A", "movie", "20"))
        assertEquals("Çakışan tombstone yazılmamalı.", 0, dao.getTombstones("PROFILE-A").size)
        assertNotNull("Diğer profil etkilenmemeli.", dao.getSavedItem("PROFILE-B", "movie", "20"))
        assertEquals(0, dao.getTombstones("PROFILE-B").size)
    }

    @Test
    fun mergeAppliesOlderTombstoneWhenLocalRecordIsNewerAndShowsNoConflict() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfile(ProfileEntity("PROFILE-A", "A", "", "{}", false, 3))
        dao.insertSavedItems(listOf(
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-A", "movie", "20", "Canlı", "completed", null,
                "2026-03-05T00:00:00.000Z",
                """{"id":20,"media_type":"movie","title":"Canlı","updatedAt":"2026-03-05T00:00:00.000Z"}"""
            )
        ))
        files.content = """{"version":4,"profiles":[{"id":"PROFILE-A","items":[],
            "deleted_keys":{"movie:20":"2026-03-01T00:00:00.000Z"}}]}"""

        val preview = service.inspect("content://b.json", "b.json", ImportMode.MERGE).getOrThrow()
        assertEquals(0, preview.conflicts.size)
        val summary = service.import("content://b.json", ImportMode.MERGE, confirmed = true).getOrThrow()
        assertEquals(0, summary.conflicts.size)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "20"))
        assertEquals(0, dao.getTombstones("PROFILE-A").size)
    }

    @Test
    fun replaceAllPreviewDoesNotReportMergeConflicts() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfile(ProfileEntity("PROFILE-A", "A", "", "{}", false, 3))
        dao.insertSavedItems(listOf(
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-A", "movie", "20", "Canlı", "completed", null,
                "2026-03-05T00:00:00.000Z", "{}"
            )
        ))
        files.content = """{"version":4,"profiles":[{"id":"PROFILE-A","items":[],
            "deleted_keys":{"movie:20":"2026-06-01T00:00:00.000Z"}}]}"""
        val preview = service.inspect("content://b.json", "b.json", ImportMode.REPLACE_ALL).getOrThrow()
        assertEquals(0, preview.conflicts.size)
    }

    // ------------------------- 2. eski tek profilli yedek + REPLACE_ALL

    @Test
    fun legacySingleProfileReplaceAllOnlyReplacesTheBackupsProfile() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "", """{"disliked":["movie:1"]}""", false, 3),
            ProfileEntity("PROFILE-B", "B", "", """{"hidden":["tv:2"]}""", false, 3)
        ))
        dao.insertSavedItems(listOf(
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-A", "movie", "1", "Eski A", "watchlist", null, "2026-01-01T00:00:00.000Z", "{}"
            ),
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-B", "tv", "3", "Korunacak B", "completed", 8.0,
                "2026-01-02T00:00:00.000Z", "{}"
            )
        ))
        dao.insertFavoriteActors(listOf(
            app.cinethos.mobile.data.local.entity.FavoriteActorEntity("PROFILE-B", 5, "B Oyuncu", "{}")
        ))
        dao.insertTombstones(listOf(
            app.cinethos.mobile.data.local.entity.TombstoneEntity("PROFILE-B", "movie:9", "2026-01-03T00:00:00.000Z"),
            app.cinethos.mobile.data.local.entity.TombstoneEntity("PROFILE-A", "movie:1", "2026-01-03T00:00:00.000Z")
        ))

        val legacy = """{"version":3,"profileId":"PROFILE-A","profileName":"A Yeni",
            "items":[{"id":5,"media_type":"movie","title":"Yeni A","status":"completed","personal_rating":7}],
            "preferences":{"disliked":["movie:77"]},
            "favoriteActors":[{"id":9,"name":"Yeni Oyuncu","unknownActorField":"koru"}],
            "deleted_keys":{"movie:88":"2026-02-01T00:00:00.000Z"}}""".trimIndent()
        repository.importJson(legacy, ImportMode.REPLACE_ALL)

        assertEquals("A yedekten güncellenmeli.", listOf("movie:5"),
            dao.getSavedItemsForProfile("PROFILE-A").map { it.mediaType + ":" + it.mediaId })
        assertEquals("A profil adı", "A Yeni", dao.getProfile("PROFILE-A")!!.name)
        assertEquals("A tombstone'ları yedekten", listOf("movie:88"),
            dao.getTombstones("PROFILE-A").map { it.mediaKey })
        assertEquals("A favorileri yedekten", listOf(9L),
            dao.getFavoriteActorsForProfile("PROFILE-A").map { it.actorId })

        assertEquals("B kayıtları korunmalı", listOf("tv:3"),
            dao.getSavedItemsForProfile("PROFILE-B").map { it.mediaType + ":" + it.mediaId })
        assertEquals("B favorileri korunmalı", listOf("B Oyuncu"),
            dao.getFavoriteActorsForProfile("PROFILE-B").map { it.name })
        assertEquals("B tombstone'ları korunmalı", listOf("movie:9"),
            dao.getTombstones("PROFILE-B").map { it.mediaKey })
        assertTrue("B tercihleri korunmalı",
            JSONObject(dao.getProfile("PROFILE-B")!!.preferencesJson)
                .getJSONArray("hidden").toStringList().contains("tv:2"))
        assertEquals("Aktif profil yedekten", "PROFILE-A", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun v4FullDocumentReplaceAllStillDropsProfilesAbsentFromTheBackup() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfiles(listOf(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3),
            ProfileEntity("PROFILE-B", "B", "", "{}", false, 3)
        ))
        dao.insertSavedItems(listOf(
            app.cinethos.mobile.data.local.entity.SavedItemEntity(
                "PROFILE-B", "movie", "1", "B", "watchlist", null, null, "{}"
            )
        ))
        repository.importJson(
            """{"version":4,"profiles":[{"id":"PROFILE-A","items":[]}]}""",
            ImportMode.REPLACE_ALL
        )
        assertEquals(listOf("PROFILE-A"), dao.getAllProfiles().map { it.profileId })
        assertEquals(0, dao.countAllSavedItems())
    }

    // ------------------------------------------- E. idempotency / silme zinciri

    @Test
    fun deleteThenReAddThenExportImportChainKeepsOneRecordAndNoStaleTombstone() = runBlocking {
        database.cinethosDao().insertProfile(
            ProfileEntity("PROFILE-A", "A", "", "{}", false, 3)
        )
        local.saveItem("PROFILE-A", "movie", "603", "The Matrix", "completed", """{"customField":"keep"}""")
        local.removeItem("PROFILE-A", "movie", "603")
        val afterDelete = JSONObject(repository.exportJson("2026-12-05T00:00:00.000Z"))
        assertEquals("movie:603", afterDelete.getJSONArray("profiles").getJSONObject(0)
            .getJSONObject("deleted_keys").keys().next())

        local.saveItem("PROFILE-A", "movie", "603", "The Matrix", "watching", "{}")
        val afterReAdd = repository.exportJson("2026-12-05T00:00:00.000Z")
        assertFalse("Yeniden eklenen kaydın tombstone'u kalmamalı.",
            afterReAdd.contains("\"deleted_keys\""))

        repository.importJson(afterReAdd, ImportMode.MERGE)
        repository.importJson(afterReAdd, ImportMode.MERGE)
        assertEquals(1, local.getSavedItems("PROFILE-A").size)
        assertEquals(0, database.cinethosDao().getTombstones("PROFILE-A").size)
    }

    // ------------------------------------------------------ G. favori oyuncular

    @Test
    fun favoriteActorsSurviveMergeReplaceAllAndProfileIsolation() = runBlocking {
        val document = """
            {"version":4,"profiles":[
              {"id":"PROFILE-A","items":[],"favoriteActors":[
                {"id":7,"name":"Aktör A","profile_path":"https://image.tmdb.org/a.jpg","unknown":"koru"}]},
              {"id":"PROFILE-B","items":[],"favoriteActors":[
                {"id":7,"name":"Aktör B"},{"id":8,"name":"Aktör C"}]}
            ]}
        """.trimIndent()
        repository.importJson(document, ImportMode.REPLACE_ALL)
        val dao = database.cinethosDao()
        assertEquals(listOf("Aktör A"), dao.getFavoriteActorsForProfile("PROFILE-A").map { it.name })
        assertEquals(2, dao.getFavoriteActorsForProfile("PROFILE-B").size)

        // Aynı oyuncu kimliği farklı profilde ayrı tutulur; aynı profilde tekildir.
        val exported = JSONObject(repository.exportJson("2026-12-05T00:00:00.000Z"))
        val profileA = exported.getJSONArray("profiles").getJSONObject(0)
        assertEquals("Aktör A", profileA.getJSONArray("favoriteActors").getJSONObject(0).getString("name"))
        assertEquals("koru", profileA.getJSONArray("favoriteActors").getJSONObject(0).getString("unknown"))
        val profileB = exported.getJSONArray("profiles").getJSONObject(1)
        assertEquals(2, profileB.getJSONArray("favoriteActors").length())

        repository.importJson(exported.toString(), ImportMode.MERGE)
        assertEquals(1, dao.getFavoriteActorsForProfile("PROFILE-A").size)
        assertEquals(2, dao.getFavoriteActorsForProfile("PROFILE-B").size)
    }

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { optString(it) }

    private fun JSONArray.toLongList(): List<Long> =
        (0 until length()).map { optLong(it) }
}
