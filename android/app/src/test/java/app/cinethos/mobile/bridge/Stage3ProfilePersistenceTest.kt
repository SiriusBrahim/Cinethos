package app.cinethos.mobile.bridge

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import kotlinx.coroutines.runBlocking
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
 * başlangıç kayıtları tek transaction'da yazılır.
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

    private fun profile(id: String, name: String) =
        ProfileEntity(id, name, "2026-01-01T00:00:00.000Z", "{}", false, 3)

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
        val payload = Stage3ProfileRecords.encodeProfiles(listOf(profile("PROFILE-A", "A")))
        val records = listOf(
            Stage3RecordEntity("preferences", "PROFILE-A", "preferences", "{}", 1L),
            Stage3RecordEntity("favoriteActors", "PROFILE-A", "favoriteActors", "[]", 1L),
            Stage3RecordEntity("tombstones", "PROFILE-A", "tombstones", "{}", 1L),
            Stage3RecordEntity("savedItems", "PROFILE-A", "savedItems", "[]", 1L),
            Stage3RecordEntity("profiles", "global", "profiles", payload, 1L),
            Stage3RecordEntity("activeProfile", "global", "activeProfile", "\"PROFILE-A\"", 1L)
        )

        dao.createProfilesWithRecords(
            "req-create",
            "{}",
            Stage3ProfileRecords.parseProfiles(payload),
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
    }

    @Test
    fun failedProfileCreationLeavesNoRowsOrRecords() = runBlocking {
        val dao = database.cinethosDao()
        val payload = Stage3ProfileRecords.encodeProfiles(listOf(profile("PROFILE-A", "A")))
        val records = listOf(Stage3RecordEntity("profiles", "global", "profiles", payload, 1L))

        val result = runCatching {
            dao.createProfilesWithRecords(
                "req-fail",
                "{}",
                Stage3ProfileRecords.parseProfiles(payload),
                "PROFILE-MISSING",
                records
            )
        }

        assertTrue("Aktif profil yoksa oluşturma başarısız olmalı.", result.isFailure)
        assertEquals(0, dao.countProfiles())
        assertTrue(dao.getStage3Records("profiles", "global").isEmpty())
        assertNull(dao.getMetadata("activeProfileId"))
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
    fun profileSnapshotMapperRoundTripsAndRejectsInvalidIds() {
        val payload = Stage3ProfileRecords.encodeProfiles(listOf(profile("profile-a", "Profil A")))
        val parsed = Stage3ProfileRecords.parseProfiles(payload)
        assertEquals("profile-a", parsed.single().profileId)
        assertEquals("Profil A", parsed.single().name)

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
