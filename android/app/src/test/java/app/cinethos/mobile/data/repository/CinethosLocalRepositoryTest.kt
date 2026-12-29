package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import app.cinethos.mobile.ui.model.toLibraryPayload
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CinethosLocalRepositoryTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository
    private lateinit var context: android.content.Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("repository-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createsMultipleProfilesAndUsesRoomAsTheActiveProfileAuthority() = runBlocking {
        val first = repository.createProfile("Profilim", "create-first")
        val second = repository.createProfile("İkinci", "create-second")
        val replay = repository.createProfile("Ignored retry", "create-second")

        assertEquals(second.profileId, replay.profileId)
        assertEquals(first.profileId, repository.activeProfileId())
        assertEquals(first.profileId, database.cinethosDao().getMetadata("activeProfileId"))
        assertEquals(2, repository.getProfiles().size)

        repository.selectProfile(second.profileId)
        assertEquals(second.profileId, repository.activeProfileId())
        assertEquals(second.profileId, database.cinethosDao().getMetadata("activeProfileId"))
    }

    @Test
    fun stage3WritesAreAtomicIdempotentAndScopeIsolated() = runBlocking {
        val profileA = repository.createProfile("A", "stage3-profile-a")
        val profileB = repository.createProfile("B", "stage3-profile-b")
        val original = Stage3RecordEntity("discoveryHistory", profileA.profileId, "snapshot", "{\"algorithmVersion\":7,\"unknown\":true}", 1L)
        val response = database.cinethosDao().applyStage3Write("stage3-write-1", "write:discoveryHistory:${profileA.profileId}", "{\"count\":1}", "discoveryHistory", profileA.profileId, listOf(original))
        val replay = database.cinethosDao().applyStage3Write("stage3-write-1", "write:discoveryHistory:${profileA.profileId}", "{\"count\":99}", "discoveryHistory", profileA.profileId, listOf(original.copy(updatedAt = 9L)))

        assertEquals(response, replay)
        assertEquals(original.payloadJson, database.cinethosDao().getStage3Records("discoveryHistory", profileA.profileId).single().payloadJson)
        val conflict = runCatching {
            database.cinethosDao().applyStage3Write("stage3-write-1", "write:discoveryHistory:${profileA.profileId}", "{\"count\":99}", "discoveryHistory", profileA.profileId, listOf(original.copy(payloadJson = "{}")))
        }
        assertTrue(conflict.isFailure)
        assertEquals("IDEMPOTENCY_CONFLICT", conflict.exceptionOrNull()?.message)
        assertEquals(original.payloadJson, database.cinethosDao().getStage3Records("discoveryHistory", profileA.profileId).single().payloadJson)
        assertTrue(database.cinethosDao().getStage3Records("discoveryHistory", profileB.profileId).isEmpty())
        assertTrue(runCatching {
            database.cinethosDao().applyStage3Write("stage3-write-1", "write:skipLog:${profileA.profileId}", "{}", "skipLog", profileA.profileId, emptyList())
        }.isFailure)
    }

    @Test
    fun ensureDefaultProfilePrefersCommittedRoomMetadataOverStaleSharedPreferences() = runBlocking {
        val dao = database.cinethosDao()
        val stale = ProfileEntity("PROFILE-OLD", "Old", "2026-01-01T00:00:00Z", "{}", false, 3)
        val imported = ProfileEntity("PROFILE-DEFAULT", "Imported", "2026-02-01T00:00:00Z", "{}", false, 3)
        dao.insertProfiles(listOf(stale, imported))
        dao.putMetadata(listOf(DocumentMetadataEntity("activeProfileId", imported.profileId)))
        context.getSharedPreferences("repository-test", 0).edit()
            .putString("activeProfileId", stale.profileId).commit()

        val active = repository.ensureDefaultProfile()

        assertEquals(imported.profileId, active.profileId)
        assertEquals(imported.profileId, repository.activeProfileId())
        assertEquals(imported.profileId, dao.getMetadata("activeProfileId"))
    }

    @Test
    fun ensureDefaultProfileRepairsStaleSharedPreferencesWhenRoomIsEmpty() = runBlocking {
        context.getSharedPreferences("repository-test", 0).edit()
            .putString("activeProfileId", "PROFILE-REMOVED").commit()

        val profile = repository.ensureDefaultProfile()

        assertEquals(profile.profileId, repository.activeProfileId())
        assertEquals(profile.profileId, database.cinethosDao().getMetadata("activeProfileId"))
        assertEquals(1, database.cinethosDao().countProfiles())
    }

    @Test
    fun watchStatusAndRatingArePersistedInRoomAndPayload() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "movie", "42", "Örnek Film", "watchlist",
            null, null, """{"id":42,"media_type":"movie","title":"Örnek Film","status":"watchlist"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))

        repository.setWatchStatus(item, "completed")
        val completed = repository.getItem(profile.profileId, "movie", "42")!!
        assertEquals("completed", completed.status)
        assertEquals("completed", org.json.JSONObject(completed.payloadJson).getString("status"))

        repository.setRating(completed, 8.5)
        val rated = repository.getItem(profile.profileId, "movie", "42")!!
        assertEquals(8.5, rated.personalRating!!, 0.001)
        assertEquals(8.5, org.json.JSONObject(rated.payloadJson).getDouble("personal_rating"), 0.001)
    }

    @Test
    fun hiddenAndDislikedFlagsAreProfileScopedAndCanBeCleared() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "tv", "77", "Örnek Dizi", "watchlist",
            null, null, """{"id":77,"media_type":"tv","title":"Örnek Dizi","status":"watchlist"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))

        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN)
        assertEquals("hidden", repository.currentSpecialStatus(profile.profileId, "tv", "77"))

        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED)
        assertEquals("disliked", repository.currentSpecialStatus(profile.profileId, "tv", "77"))

        repository.setSpecialStatus(item, null)
        assertNull(repository.currentSpecialStatus(profile.profileId, "tv", "77"))
        assertNotNull(repository.getItem(profile.profileId, "tv", "77"))
    }

    @Test
    fun hiddenAndDislikedPreferencesAreIndependent() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "movie", "42", "Örnek Film", "watchlist",
            null, null, """{"id":42,"media_type":"movie","title":"Örnek Film"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))

        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN)
        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED)

        val prefs = repository.getSpecialPreferences(profile.profileId)["movie:42"]!!
        assertTrue("Gizleme ilgilenmeme tarafından silinmemeli", prefs.hidden)
        assertTrue(prefs.disliked)
        assertEquals(
            "Etkin etiket ilgilenmeme olmalı",
            CinethosLocalRepository.SPECIAL_DISLIKED,
            repository.currentSpecialStatus(profile.profileId, "movie", "42")
        )

        // İlgilenmeme geri alınınca gizleme hâlâ görünür.
        repository.setSpecialStatus(item, null)
        assertTrue(repository.getSpecialPreferences(profile.profileId).isEmpty())
    }

    @Test
    fun watchStatusChangePreservesIndependentSpecialPreferences() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "tv", "77", "Örnek Dizi", "watchlist",
            null, null, """{"id":77,"media_type":"tv","title":"Örnek Dizi"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))
        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED)
        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN)

        repository.setWatchStatus(item, "completed")

        val prefs = repository.getSpecialPreferences(profile.profileId)["tv:77"]
        assertNotNull("İzleme durumu özel tercihten bağımsız kalmalı", prefs)
        assertTrue(prefs!!.disliked)
        assertTrue(prefs.hidden)
        assertEquals("completed", repository.getItem(profile.profileId, "tv", "77")?.status)
    }

    @Test
    fun customItemSurvivesRepositoryReopen() = runBlocking {
        val profile = repository.createProfile("Test")
        val draft = app.cinethos.mobile.ui.model.CustomItemDraft(
            title = "Kendi Filmi",
            year = "2026",
            rating = "8.5",
            posterUrl = "https://example.com/p.jpg",
            status = "watching"
        )
        val ui = draft.toMediaUi(profileId = profile.profileId, idFactory = { "custom-1" })
        repository.saveItem(
            profileId = profile.profileId,
            mediaType = ui.mediaType,
            mediaId = ui.mediaId,
            title = ui.title,
            status = ui.watchStatus,
            payloadJson = ui.toLibraryPayload()
        )

        // "Uygulamayı kapatıp açma": aynı veritabanı üzerinde yeni repository.
        val reopened = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("repository-test", 0)
        )
        val stored = reopened.getItem(profile.profileId, "movie", "custom-1")!!
        val payload = org.json.JSONObject(stored.payloadJson)

        assertEquals("Kendi Filmi", stored.title)
        assertEquals("watching", stored.status)
        assertTrue(payload.optBoolean("custom"))
        assertEquals("https://example.com/p.jpg", payload.optString("poster_url"))
        assertEquals(8.5, payload.getDouble("vote_average"), 0.001)
    }

    @Test
    fun localSearchUsesTheSingleActiveProfile() = runBlocking {
        val profile = repository.createProfile("Profilim")
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(profile.profileId, "movie", "1", "Arrival", "completed", null, null, "{}")
        ))

        assertEquals(listOf("Arrival"), repository.searchLocal(profile.profileId, "arr").map { it.title })
        assertTrue(repository.searchLocal(profile.profileId, "Interstellar").isEmpty())
    }
}
