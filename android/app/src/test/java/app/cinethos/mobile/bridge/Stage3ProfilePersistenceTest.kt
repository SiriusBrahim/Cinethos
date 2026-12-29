package app.cinethos.mobile.bridge

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Stage 3 `profiles` JSON kaydının gerçek Room `profiles` tablosuyla
 * ilişkisini doğrular: JSON tek başına profil oluşturmaz, oluşturma ve
 * başlangıç kayıtları tek transaction'da yazılır. Onarım yalnızca eksik
 * profil satırını INSERT eder; mevcut profillerin domain alanları ve dolu
 * grupları korunur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Stage3ProfilePersistenceTest {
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

    private fun profile(
        id: String,
        name: String,
        createdAt: String = "2026-01-01T00:00:00.000Z",
        preferencesJson: String = "{}",
        isDemo: Boolean = false,
        sourceSchemaVersion: Int = 3
    ) = ProfileEntity(id, name, createdAt, preferencesJson, isDemo, sourceSchemaVersion)

    private fun profileRecords(profileId: String, savedItemsJson: String = "[]") = listOf(
        Stage3RecordEntity("preferences", profileId, "preferences", "{}", 1L),
        Stage3RecordEntity("favoriteActors", profileId, "favoriteActors", "[]", 1L),
        Stage3RecordEntity("tombstones", profileId, "tombstones", "{}", 1L),
        Stage3RecordEntity("savedItems", profileId, "savedItems", savedItemsJson, 1L)
    )

    @Test
    fun profilesStage3WriteCreatesRealRoomProfileRows() = runBlocking {
        val dao = database.cinethosDao()
        val payload = Stage3ProfileRecords.encodeProfiles(
            listOf(profile("PROFILE-A", "A"), profile("PROFILE-B", "B"))
        )
        val records = listOf(Stage3RecordEntity("profiles", "global", "profiles", payload, 1L))

        dao.applyStage3Write(
            "req-profiles",
            "write:profiles:global",
            "{}",
            "profiles",
            "global",
            records,
            profilesToUpsert = Stage3ProfileRecords.parseProfiles(payload)
        )

        assertEquals(2, dao.countProfiles())
        assertEquals("A", dao.getProfile("PROFILE-A")?.name)
        assertEquals("B", dao.getProfile("PROFILE-B")?.name)
        assertEquals(1, dao.getStage3Records("profiles", "global").size)
    }

    @Test
    fun profileCreationWritesRowsRecordsAndActiveProfileInOneTransaction() = runBlocking {
        val dao = database.cinethosDao()
        val target = profile("PROFILE-A", "A")
        val records = profileRecords("PROFILE-A")

        val response = dao.registerProfilesWithRecords(
            "req-create",
            listOf(target),
            "PROFILE-A",
            records
        )

        assertEquals(1, dao.countProfiles())
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
        assertEquals("[]", dao.getStage3Records("savedItems", "PROFILE-A").single().payloadJson)
        assertEquals(4, dao.getStage3Records("preferences", "PROFILE-A").size +
            dao.getStage3Records("favoriteActors", "PROFILE-A").size +
            dao.getStage3Records("tombstones", "PROFILE-A").size +
            dao.getStage3Records("savedItems", "PROFILE-A").size)
        assertEquals(1, dao.getStage3Records("profiles", "global").size)
        assertEquals(1, dao.getStage3Records("activeProfile", "global").size)
        val parsed = org.json.JSONObject(response)
        assertEquals("PROFILE-A", parsed.getString("activeProfileId"))
        assertEquals(6, parsed.getInt("recordCount"))
    }

    @Test
    fun failedProfileCreationLeavesNoRowsOrRecords() = runBlocking {
        val dao = database.cinethosDao()
        val target = profile("PROFILE-A", "A")
        val records = profileRecords("PROFILE-A")

        val result = runCatching {
            dao.registerProfilesWithRecords(
                "req-fail",
                listOf(target),
                "PROFILE-MISSING",
                records
            )
        }

        assertTrue("Aktif profil yoksa oluşturma başarısız olmalı.", result.isFailure)
        assertEquals(0, dao.countProfiles())
        assertTrue(dao.getStage3Records("profiles", "global").isEmpty())
        assertTrue(dao.getStage3Records("activeProfile", "global").isEmpty())
        assertTrue(dao.getStage3Records("savedItems", "PROFILE-A").isEmpty())
        assertNull(dao.getMetadata("activeProfileId"))
    }

    @Test
    fun repairingMissingProfileRowPreservesOtherProfileDomainFieldsActiveProfileAndGroups() = runBlocking {
        val dao = database.cinethosDao()
        val existingB = profile(
            id = "PROFILE-B",
            name = "B Room",
            createdAt = "2024-02-02T00:00:00.000Z",
            preferencesJson = """{"disliked":["movie:1"],"mood":"room-mood"}""",
            isDemo = true,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(existingB)
        val existingBItems = Stage3RecordEntity(
            "savedItems",
            "PROFILE-B",
            "savedItems",
            """[{"id":7,"title":"Room B"}]""",
            1L
        )
        dao.upsertStage3Records(listOf(existingBItems))
        dao.putMetadata(listOf(app.cinethos.mobile.data.local.entity.DocumentMetadataEntity("activeProfileId", "PROFILE-B")))

        val targetA = profile(
            id = "PROFILE-A",
            name = "A",
            createdAt = "2025-01-01T00:00:00.000Z",
            preferencesJson = """{"mood":"a"}"""
        )
        val beforeB = dao.getProfile("PROFILE-B")
        dao.registerProfilesWithRecords(
            "req-repair",
            listOf(targetA),
            "PROFILE-B",
            profileRecords("PROFILE-A")
        )

        assertEquals("Yalnızca eksik A eklenmeli; B satırı aynen kalmalı.", beforeB, dao.getProfile("PROFILE-B"))
        assertEquals("A", dao.getProfile("PROFILE-A")?.name)
        assertEquals(2, dao.countProfiles())
        assertEquals("PROFILE-B", dao.getMetadata("activeProfileId"))
        assertEquals(existingBItems.payloadJson, dao.getStage3Records("savedItems", "PROFILE-B").single().payloadJson)
        assertEquals(1, dao.getStage3Records("savedItems", "PROFILE-B").size)

        val mirror = JSONArray(dao.getStage3Records("profiles", "global").single().payloadJson)
        assertEquals(2, mirror.length())
        val mirroredB = (0 until mirror.length())
            .map { mirror.getJSONObject(it) }
            .single { it.getString("id") == "PROFILE-B" }
        assertEquals("B Room", mirroredB.getString("name"))
        assertEquals("2024-02-02T00:00:00.000Z", mirroredB.getString("createdAt"))
        assertEquals("room-mood", mirroredB.getJSONObject("preferences").getString("mood"))
        assertTrue(mirroredB.getBoolean("isDemo"))
    }

    @Test
    fun existingRoomPreferencesNameAndCreatedAtWinOverStaleMirrorSnapshot() = runBlocking {
        val dao = database.cinethosDao()
        dao.insertProfile(
            profile(
                id = "PROFILE-B",
                name = "Güncel Ad",
                createdAt = "2023-03-03T00:00:00.000Z",
                preferencesJson = """{"mood":"güncel"}"""
            )
        )
        // Eski JSON aynası farklı alanlar içeriyor; onarım onu kaynak olarak
        // kullanmamalı ve Room satırını ezmemeli.
        val staleMirror = Stage3ProfileRecords.encodeProfiles(
            listOf(profile("PROFILE-B", "Eski Ayna", "2020-01-01T00:00:00.000Z", """{"mood":"eski"}"""))
        )
        dao.upsertStage3Records(
            listOf(Stage3RecordEntity("profiles", "global", "profiles", staleMirror, 1L))
        )

        dao.registerProfilesWithRecords(
            "req-stale-mirror",
            listOf(profile("PROFILE-A", "A")),
            "PROFILE-B",
            profileRecords("PROFILE-A")
        )

        val b = dao.getProfile("PROFILE-B")!!
        assertEquals("Güncel Ad", b.name)
        assertEquals("2023-03-03T00:00:00.000Z", b.createdAt)
        assertEquals("""{"mood":"güncel"}""", b.preferencesJson)
        val mirror = JSONArray(dao.getStage3Records("profiles", "global").single().payloadJson)
        val mirroredB = (0 until mirror.length())
            .map { mirror.getJSONObject(it) }
            .single { it.getString("id") == "PROFILE-B" }
        assertEquals("Güncel Ad", mirroredB.getString("name"))
        assertEquals("güncel", mirroredB.getJSONObject("preferences").getString("mood"))
    }

    @Test
    fun missingProfileExistingStage3GroupsArePreserved() = runBlocking {
        val dao = database.cinethosDao()
        val existingItems = Stage3RecordEntity(
            "savedItems",
            "PROFILE-A",
            "savedItems",
            """[{"id":11,"title":"Mevcut"}]""",
            1L
        )
        val existingPreferences = Stage3RecordEntity(
            "preferences",
            "PROFILE-A",
            "preferences",
            """{"mood":"mevcut"}""",
            1L
        )
        dao.upsertStage3Records(listOf(existingItems, existingPreferences))

        dao.registerProfilesWithRecords(
            "req-preserve-groups",
            listOf(profile("PROFILE-A", "A")),
            "PROFILE-A",
            listOf(
                Stage3RecordEntity("favoriteActors", "PROFILE-A", "favoriteActors", "[{\"id\":5}]", 2L),
                Stage3RecordEntity("tombstones", "PROFILE-A", "tombstones", "{}", 2L)
            )
        )

        assertEquals("PROFILE-A", dao.getProfile("PROFILE-A")?.profileId)
        assertEquals(existingItems.payloadJson, dao.getStage3Records("savedItems", "PROFILE-A").single().payloadJson)
        assertEquals(existingPreferences.payloadJson, dao.getStage3Records("preferences", "PROFILE-A").single().payloadJson)
        assertEquals("[{\"id\":5}]", dao.getStage3Records("favoriteActors", "PROFILE-A").single().payloadJson)
        assertEquals("{}", dao.getStage3Records("tombstones", "PROFILE-A").single().payloadJson)
    }

    @Test
    fun existingGroupRecordCannotBeOverwrittenAndTransactionRollsBack() = runBlocking {
        val dao = database.cinethosDao()
        val existingItems = Stage3RecordEntity(
            "savedItems",
            "PROFILE-A",
            "savedItems",
            """[{"id":11}]""",
            1L
        )
        dao.upsertStage3Records(listOf(existingItems))

        val result = runCatching {
            dao.registerProfilesWithRecords(
                "req-conflict-group",
                listOf(profile("PROFILE-A", "A")),
                "PROFILE-A",
                listOf(Stage3RecordEntity("savedItems", "PROFILE-A", "savedItems", "[]", 2L))
            )
        }

        assertTrue("Dolu grup kaydı ezilmemeli.", result.isFailure)
        assertNull("Kısmi profil satırı kalmamalı.", dao.getProfile("PROFILE-A"))
        assertNull(dao.getMetadata("activeProfileId"))
        assertTrue(dao.getStage3Records("profiles", "global").isEmpty())
        assertEquals(existingItems.payloadJson, dao.getStage3Records("savedItems", "PROFILE-A").single().payloadJson)
    }

    @Test
    fun existingProfileTargetIsNeverUpsertedOrDuplicated() = runBlocking {
        val dao = database.cinethosDao()
        val existingB = profile("PROFILE-B", "Korunan B", "2022-02-02T00:00:00.000Z", """{"mood":"b"}""")
        dao.insertProfile(existingB)

        val result = runCatching {
            dao.registerProfilesWithRecords(
                "req-existing",
                listOf(profile("PROFILE-A", "A"), profile("PROFILE-B", "Ezilen B")),
                "PROFILE-B",
                emptyList()
            )
        }

        assertTrue("Var olan satır hedef alınırsa işlem durmalı.", result.isFailure)
        assertNull("İlk hedef bile yazılmamalı.", dao.getProfile("PROFILE-A"))
        assertEquals(existingB, dao.getProfile("PROFILE-B"))
        assertEquals(1, dao.countProfiles())
        assertTrue(dao.getStage3Records("profiles", "global").isEmpty())
    }

    @Test
    fun idempotentReplayDoesNotDuplicateOrRewriteRows() = runBlocking {
        val dao = database.cinethosDao()
        val target = profile("PROFILE-A", "A")
        val first = dao.registerProfilesWithRecords("req-repeat", listOf(target), "PROFILE-A", profileRecords("PROFILE-A"))
        val second = dao.registerProfilesWithRecords("req-repeat", listOf(target), "PROFILE-A", profileRecords("PROFILE-A"))

        assertEquals(first, second)
        assertEquals(1, dao.countProfiles())
        assertEquals(1, dao.getStage3Records("savedItems", "PROFILE-A").size)
        val another = runCatching {
            dao.registerProfilesWithRecords("req-second-open", listOf(target), "PROFILE-A", profileRecords("PROFILE-A"))
        }
        assertTrue("İkinci açılış yeni istekte satırı yeniden yazmamalı.", another.isFailure)
        assertEquals(1, dao.countProfiles())
        assertEquals(1, dao.getStage3Records("profiles", "global").size)
    }

    @Test
    fun activatingMissingProfileFailsAndWritesNothing() = runBlocking {
        val dao = database.cinethosDao()
        val records = listOf(
            Stage3RecordEntity("activeProfile", "global", "activeProfile", "\"PROFILE-A\"", 1L)
        )

        val result = runCatching {
            dao.applyStage3Write(
                "req-active",
                "write:activeProfile:global",
                "{}",
                "activeProfile",
                "global",
                records,
                activateProfileId = "PROFILE-A"
            )
        }

        assertTrue("Profil satırı yoksa aktif profil yazımı başarısız olmalı.", result.isFailure)
        assertTrue(dao.getStage3Records("activeProfile", "global").isEmpty())
        assertNull(dao.getMetadata("activeProfileId"))
    }

    @Test
    fun sameRequestIdWithDifferentRegisterPayloadIsRejectedAndWritesNothing() = runBlocking {
        val dao = database.cinethosDao()
        val targetA = profile("PROFILE-A", "A")
        dao.registerProfilesWithRecords("req-register-diff", listOf(targetA), "PROFILE-A", profileRecords("PROFILE-A"))
        val mirrorBefore = dao.getStage3Records("profiles", "global").single().payloadJson

        val replay = runCatching {
            dao.registerProfilesWithRecords(
                "req-register-diff",
                listOf(profile("PROFILE-B", "B")),
                "PROFILE-B",
                profileRecords("PROFILE-B")
            )
        }

        assertTrue("Farklı kayıt payload aynı requestId ile reddedilmeli.", replay.isFailure)
        assertEquals("IDEMPOTENCY_CONFLICT", replay.exceptionOrNull()?.message)
        assertEquals(1, dao.countProfiles())
        assertNull(dao.getProfile("PROFILE-B"))
        assertTrue(dao.getStage3Records("savedItems", "PROFILE-B").isEmpty())
        assertEquals(mirrorBefore, dao.getStage3Records("profiles", "global").single().payloadJson)
    }

    @Test
    fun singleProfileSnapshotWriteUpdatesOnlyTargetAndRebuildsMirrorWithoutTouchingOtherProfile() = runBlocking {
        val dao = database.cinethosDao()
        val existingB = profile(
            id = "PROFILE-B",
            name = "Korunan B",
            createdAt = "2023-01-01T00:00:00.000Z",
            preferencesJson = """{"mood":"b"}""",
            isDemo = true,
            sourceSchemaVersion = 2
        )
        dao.insertProfile(existingB)
        val updatedA = profile(
            id = "PROFILE-A",
            name = "Yeni A",
            createdAt = "2025-05-05T00:00:00.000Z",
            preferencesJson = """{"mood":"yeni"}"""
        )
        dao.registerProfilesWithRecords("req-seed-a", listOf(updatedA), "PROFILE-A", profileRecords("PROFILE-A"))
        val beforeB = dao.getProfile("PROFILE-B")
        val nextA = updatedA.copy(name = "Güncel A", preferencesJson = """{"mood":"guncel"}""")
        val payload = Stage3ProfileRecords.encodeProfiles(listOf(nextA))

        dao.applyStage3Write(
            "req-update-a",
            "write:profiles:global",
            "{}",
            "profiles",
            "global",
            listOf(Stage3RecordEntity("profiles", "global", "profiles", payload, 2L)),
            profilesToUpsert = Stage3ProfileRecords.parseProfiles(payload)
        )

        assertEquals(beforeB, dao.getProfile("PROFILE-B"))
        assertEquals("Güncel A", dao.getProfile("PROFILE-A")?.name)
        assertEquals("""{"mood":"guncel"}""", dao.getProfile("PROFILE-A")?.preferencesJson)
        val mirror = JSONArray(dao.getStage3Records("profiles", "global").single().payloadJson)
        assertEquals(2, mirror.length())
        val mirroredB = (0 until mirror.length())
            .map { mirror.getJSONObject(it) }
            .single { it.getString("id") == "PROFILE-B" }
        assertEquals("Korunan B", mirroredB.getString("name"))
        assertEquals("b", mirroredB.getJSONObject("preferences").getString("mood"))
        assertTrue(mirroredB.getBoolean("isDemo"))
        assertEquals(2, mirroredB.getInt("sourceSchemaVersion"))
    }

    @Test
    fun profileSnapshotMapperRoundTripsAndRejectsInvalidIds() {
        val payload = Stage3ProfileRecords.encodeProfiles(listOf(profile("profile-a", "Profil A")))
        val parsed = Stage3ProfileRecords.parseProfiles(payload)
        assertEquals("profile-a", parsed.single().profileId)
        assertEquals("Profil A", parsed.single().name)
        assertEquals(0, Stage3ProfileRecords.parseProfiles("[]", allowEmpty = true).size)
        assertThrows(IllegalArgumentException::class.java) {
            Stage3ProfileRecords.parseProfiles("[]")
        }

        assertThrows(IllegalArgumentException::class.java) {
            Stage3ProfileRecords.parseProfiles("""[{"id":"../escape","name":"X"}]""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Stage3ProfileRecords.parseProfiles("""[{"id":"profile-a"},{"id":"profile-a"}]""")
        }
        assertEquals("profile-a", Stage3ProfileRecords.parseActiveProfileId("\"profile-a\""))
        assertThrows(IllegalArgumentException::class.java) {
            Stage3ProfileRecords.parseActiveProfileId("\"../escape\"")
        }
    }
}
