package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.ui.model.toLibraryPayload
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    fun onlyOneProfileCanBeCreatedAndExistingProfileIsPreserved() = runBlocking {
        val first = repository.createProfile("Birinci")
        assertTrue(runCatching { repository.createProfile("İkinci") }.isFailure)
        repository.selectProfile(first.profileId)
        assertEquals(first.profileId, repository.activeProfileId())
        assertEquals(listOf(first.profileId), repository.getProfiles().map { it.profileId })
    }

    @Test
    fun concurrentProfileCreationCreatesAtMostOneProfile() = runBlocking {
        val results = coroutineScope {
            List(4) { index ->
                async(Dispatchers.IO) { runCatching { repository.createProfile("Profil $index") } }
            }.awaitAll()
        }
        assertEquals(1, results.count { it.isSuccess })
        assertEquals(1, repository.getProfiles().size)
    }

    @Test
    fun activeProfileIsCanonicalInRoomAndLegacyPreferenceIsMigratedOnce() = runBlocking {
        val prefs = context.getSharedPreferences("legacy-active-profile", 0)
        prefs.edit().putString("activeProfileId", "PROFILE-LEGACY").apply()
        val repository = CinethosLocalRepository(database.cinethosDao(), prefs)

        // Kanonik kayıt boşken eski SharedPreferences değeri bir kez taşınır.
        assertEquals("PROFILE-LEGACY", repository.activeProfileId())
        assertEquals("PROFILE-LEGACY", database.cinethosDao().getMetadata("activeProfileId"))

        val first = repository.createProfile("Birinci")
        assertTrue(runCatching { repository.createProfile("İkinci") }.isFailure)
        repository.selectProfile(first.profileId)
        assertEquals(first.profileId, repository.activeProfileId())
        assertEquals(first.profileId, database.cinethosDao().getMetadata("activeProfileId"))
        // Eski kopya artık yazılmaz: geri yükleme sonrası hangi deponun kazandığı belirsiz değil.
        assertEquals("PROFILE-LEGACY", prefs.getString("activeProfileId", null))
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
    fun savingAnExistingItemPreservesItsOriginalAddedAt() = runBlocking {
        val profile = repository.createProfile("Test")
        repository.saveItem(
            profile.profileId, "movie", "95", "Original Date", "watchlist",
            """{"id":95,"media_type":"movie","title":"Original Date","added_at":"2026-01-02T03:04:05Z"}"""
        )
        repository.saveItem(
            profile.profileId, "movie", "95", "Original Date", "completed",
            """{"id":95,"media_type":"movie","title":"Original Date","newField":"preserved","added_at":"2099-12-31T23:59:59Z"}"""
        )
        val stored = repository.getItem(profile.profileId, "movie", "95")!!
        val payload = org.json.JSONObject(stored.payloadJson)
        assertEquals("2026-01-02T03:04:05Z", payload.getString("added_at"))
        assertEquals("preserved", payload.getString("newField"))
        assertEquals("completed", stored.status)
    }

    @Test
    fun concurrentStatusAndRatingWritesPreserveBothIndependentFields() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "movie", "92", "Concurrent Film", "watchlist",
            null, null, """{"id":92,"media_type":"movie","title":"Concurrent Film","status":"watchlist"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))
        coroutineScope {
            listOf(
                async(Dispatchers.IO) { repository.setWatchStatus(item, "completed") },
                async(Dispatchers.IO) { repository.setRating(item, 8.7) }
            ).awaitAll()
        }
        val stored = repository.getItem(profile.profileId, "movie", "92")!!
        assertEquals("completed", stored.status)
        assertEquals(8.7, stored.personalRating!!, 0.001)
        val payload = org.json.JSONObject(stored.payloadJson)
        assertEquals("completed", payload.getString("status"))
        assertEquals(8.7, payload.getDouble("personal_rating"), 0.001)
    }

    @Test
    fun concurrentSpecialPreferenceWritesPreserveHiddenAndDisliked() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "movie", "93", "Concurrent Preferences", "watchlist",
            null, null, """{"id":93,"media_type":"movie","title":"Concurrent Preferences"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))
        coroutineScope {
            listOf(
                async(Dispatchers.IO) { repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN) },
                async(Dispatchers.IO) { repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED) }
            ).awaitAll()
        }
        val prefs = repository.getSpecialPreferences(profile.profileId)["movie:93"]!!
        assertTrue(prefs.hidden)
        assertTrue(prefs.disliked)
    }

    @Test
    fun concurrentSavesMergeUnknownPayloadFields() = runBlocking {
        val profile = repository.createProfile("Test")
        coroutineScope {
            listOf(
                async(Dispatchers.IO) {
                    repository.saveItem(profile.profileId, "movie", "94", "Concurrent Save", "watchlist",
                        """{"id":94,"media_type":"movie","title":"Concurrent Save","sourceA":"kept-A"}""")
                },
                async(Dispatchers.IO) {
                    repository.saveItem(profile.profileId, "movie", "94", "Concurrent Save", "watchlist",
                        """{"id":94,"media_type":"movie","title":"Concurrent Save","sourceB":"kept-B"}""")
                }
            ).awaitAll()
        }
        val payload = org.json.JSONObject(repository.getItem(profile.profileId, "movie", "94")!!.payloadJson)
        assertEquals("kept-A", payload.getString("sourceA"))
        assertEquals("kept-B", payload.getString("sourceB"))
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
    fun localSearchReturnsOnlyTheSingleProfileLibrary() = runBlocking {
        val profile = repository.createProfile("Profilim")
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(profile.profileId, "movie", "1", "Arrival", "completed", null, null, "{}"),
            SavedItemEntity(profile.profileId, "movie", "2", "Interstellar", "watchlist", null, null, "{}")
        ))
        assertEquals(listOf("Arrival"), repository.searchLocal(profile.profileId, "arr").map { it.title })
        assertTrue(repository.searchLocal(profile.profileId, "nonexistent").isEmpty())
    }
}
