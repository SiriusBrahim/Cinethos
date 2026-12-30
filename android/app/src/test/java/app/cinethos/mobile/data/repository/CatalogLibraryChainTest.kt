package app.cinethos.mobile.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.toLibraryPayload
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
import org.robolectric.annotation.Config

/**
 * Kayıt zinciri: TMDB sonucu → içerik modeli → aktif profil → Room kaydı → UI.
 * Bu test, "arama sonucundan listeye ekle" akışının gerçekten veritabanına
 * yazdığını ve uygulama yeniden açıldığında korunduğunu doğrular.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class CatalogLibraryChainTest {

    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository
    private var databaseName = "chain-test.db"

    private val remote = MediaUi(
        key = "movie:157336",
        profileId = "",
        mediaType = "movie",
        mediaId = "157336",
        title = "Interstellar",
        originalTitle = "Interstellar",
        year = "2014",
        overview = "Uzayın derinliklerinde bir yolculuk.",
        tagline = "İnsanlık yeni bir yuva arıyor.",
        posterPath = "/interstellar.jpg",
        backdropPath = "/interstellar-bg.jpg",
        voteAverage = 8.4,
        genres = listOf("Bilim Kurgu", "Drama"),
        cast = emptyList(),
        runtimeMinutes = 169,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        genreIds = listOf(12, 18, 878)
    )

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = open(databaseName)
        val preferences = context.getSharedPreferences("chain-test-prefs", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        repository = CinethosLocalRepository(database.cinethosDao(), preferences)
        repository.createProfile("Test Profili")
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    // P3-8: üretimle aynı fabrika. Test kendi Room kurucusunu kurmaz; böylece
    // migration ve şema yolu tek yerde kalır.
    private fun open(name: String): CinethosDatabase = CinethosDatabase.build(context, name)

    @Test
    fun savingASearchResultWritesRoomAndUpdatesTheUiFlow() = runTest {
        val profile = repository.getProfiles().single()
        val saved = repository.saveItem(
            profileId = profile.profileId,
            mediaType = remote.mediaType,
            mediaId = remote.mediaId,
            title = remote.title,
            status = WatchStatus.COMPLETED,
            payloadJson = remote.toLibraryPayload()
        )

        assertEquals(WatchStatus.COMPLETED, saved.status)
        val observed = repository.observeItems(profile.profileId).first()
        assertEquals(1, observed.size)
        assertEquals("Interstellar", observed.single().title)

        val payload = JSONObject(observed.single().payloadJson)
        assertEquals("movie", payload.getString("media_type"))
        assertEquals(157336, payload.getInt("id"))
        assertEquals(WatchStatus.COMPLETED, payload.getString("status"))
        assertEquals(3, payload.getJSONArray("genre_ids").length())
        assertTrue(payload.has("added_at"))
    }

    @Test
    fun recordSurvivesProcessRestart() = runTest {
        val profile = repository.getProfiles().single()
        repository.saveItem(
            profileId = profile.profileId,
            mediaType = remote.mediaType,
            mediaId = remote.mediaId,
            title = remote.title,
            status = WatchStatus.WATCHING,
            payloadJson = remote.toLibraryPayload()
        )
        database.close()

        database = open(databaseName)
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("chain-test-prefs", Context.MODE_PRIVATE)
        )
        val restored = repository.observeItems(profile.profileId).first()
        assertEquals(1, restored.size)
        assertEquals(WatchStatus.WATCHING, restored.single().status)
        assertEquals("Interstellar", restored.single().title)
    }

    @Test
    fun listStatusChangeIsPersisted() = runTest {
        val profile = repository.getProfiles().single()
        val saved = repository.saveItem(
            profile.profileId, remote.mediaType, remote.mediaId, remote.title,
            WatchStatus.WATCHLIST, remote.toLibraryPayload()
        )
        repository.setWatchStatus(saved, WatchStatus.COMPLETED)

        val reloaded = repository.getItem(profile.profileId, "movie", "157336")!!
        assertEquals(WatchStatus.COMPLETED, reloaded.status)
        assertEquals(WatchStatus.COMPLETED, JSONObject(reloaded.payloadJson).getString("status"))
    }

    @Test
    fun savingTheSameTitleWithAnotherIdCreatesAnApprovalCandidate() = runTest {
        val profile = repository.getProfiles().single()
        repository.saveItem(
            profile.profileId, "movie", "interstellar-legacy", "Interstellar",
            WatchStatus.COMPLETED, remote.toLibraryPayload()
        )
        repository.saveItem(
            profile.profileId, "movie", "157336", "Interstellar",
            WatchStatus.WATCHING, remote.toLibraryPayload()
        )
        // P1-2 / A13: farklı kimlik + aynı başlık sessizce birleşmez. İki satır
        // korunur, kullanıcı çift kayıt panelinden onay verirse birleşir.
        val items = repository.getSavedItems(profile.profileId)
        assertEquals(2, items.size)
        assertEquals(
            WatchStatus.COMPLETED,
            items.single { it.mediaId == "interstellar-legacy" }.status
        )
        assertEquals(
            WatchStatus.WATCHING,
            items.single { it.mediaId == "157336" }.status
        )
        assertEquals(1, repository.duplicateCandidates(profile.profileId).size)
    }

    @Test
    fun hidingKeepsTheRecordAndIsExposedAsASpecialStatus() = runTest {
        val profile = repository.getProfiles().single()
        val saved = repository.saveItem(
            profile.profileId, remote.mediaType, remote.mediaId, remote.title,
            WatchStatus.WATCHLIST, remote.toLibraryPayload()
        )
        repository.setSpecialStatus(saved, CinethosLocalRepository.SPECIAL_HIDDEN)

        assertEquals(
            WatchStatus.HIDDEN,
            repository.getSpecialStatuses(profile.profileId)["movie:157336"]
        )
        assertNotNull(repository.getItem(profile.profileId, "movie", "157336"))

        repository.setSpecialStatus(saved, null)
        assertNull(repository.getSpecialStatuses(profile.profileId)["movie:157336"])
    }

    @Test
    fun removeDeletesTheRowWithoutTouchingLegacyOtherProfile() = runTest {
        val first = repository.getProfiles().single()
        val second = ProfileEntity("PROFILE-LEGACY", "Eski Profil", "", "{}", false, 3)
        database.cinethosDao().insertProfile(second)
        repository.saveItem(first.profileId, "movie", "157336", "Interstellar", WatchStatus.COMPLETED, remote.toLibraryPayload())
        repository.saveItem(second.profileId, "movie", "157336", "Interstellar", WatchStatus.WATCHLIST, remote.toLibraryPayload())

        assertTrue(repository.removeItem(first.profileId, "movie", "157336"))
        assertNull(repository.getItem(first.profileId, "movie", "157336"))
        assertNotNull(repository.getItem(second.profileId, "movie", "157336"))
        assertFalse(repository.removeItem("PROFILE-YOK", "movie", "157336"))
    }
}
