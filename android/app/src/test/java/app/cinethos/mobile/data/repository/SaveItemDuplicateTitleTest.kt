package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P1-2 / A13 — başlıkla otomatik birleştirme kaldırıldı.
 *
 * Aynı normalize başlıklı iki farklı yapım (ör. yeniden çekim) iki ayrı satır
 * olarak durur; hiçbiri ezilmez. Kullanıcı çift kayıt panelinden onay verirse
 * birleştirme yapılır. Aynı kimlik ikinci kez kaydedilirse gerçek güncelleme olur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaveItemDuplicateTitleTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("save-duplicate-test", 0)
        )
        runBlocking {
            database.cinethosDao().insertProfile(
                ProfileEntity("PROFILE-A", "A", "2026-01-01T00:00:00.000Z", "{}", false, 3)
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun sameTitleWithDifferentIdCreatesASecondRowWithoutOverwritingTheFirst() = runBlocking {
        val first = repository.saveItem(
            profileId = "PROFILE-A",
            mediaType = "movie",
            mediaId = "603",
            title = "The Matrix",
            status = "watching",
            payloadJson = """{"addedAt":"2026-01-01T00:00:00.000Z"}"""
        )
        repository.setRating(first, 9.0)

        val second = repository.saveItem(
            profileId = "PROFILE-A",
            mediaType = "movie",
            mediaId = "9001",
            title = "the  matrix",
            status = "completed",
            payloadJson = """{"addedAt":"2026-02-01T00:00:00.000Z"}"""
        )

        assertNotEquals("Yeni kayıt yeni kimlik taşımalı.", first.mediaId, second.mediaId)
        assertEquals(2, database.cinethosDao().countSavedItems("PROFILE-A"))

        val storedFirst = database.cinethosDao().getSavedItem("PROFILE-A", "movie", "603")
        assertNotNull("İlk kayıt korunmalı.", storedFirst)
        assertEquals("watching", storedFirst?.status)
        assertEquals("İlk kaydın puanı ezilmemeli.", 9.0, storedFirst?.personalRating!!, 0.0001)
        assertEquals("The Matrix", storedFirst?.title)

        val candidates = repository.duplicateCandidates("PROFILE-A")
        assertTrue(
            "Olası kopya kullanıcıya onay için gösterilmeli.",
            candidates.any { it.primary.mediaId == "603" || it.secondary.mediaId == "603" }
        )
    }

    @Test
    fun sameIdSavedTwiceIsARealUpdateOfOneRow() = runBlocking {
        repository.saveItem(
            profileId = "PROFILE-A",
            mediaType = "movie",
            mediaId = "603",
            title = "The Matrix",
            status = "watchlist",
            payloadJson = """{"addedAt":"2026-01-01T00:00:00.000Z"}"""
        )
        repository.saveItem(
            profileId = "PROFILE-A",
            mediaType = "movie",
            mediaId = "603",
            title = "The Matrix",
            status = "completed",
            payloadJson = """{"rating_note":"ikinci"}"""
        )

        assertEquals(1, database.cinethosDao().countSavedItems("PROFILE-A"))
        val stored = database.cinethosDao().getSavedItem("PROFILE-A", "movie", "603")
        assertEquals("completed", stored?.status)
        assertTrue("Payload birleşmeli.", stored!!.payloadJson.contains("rating_note"))
        assertTrue("İlk eklenme tarihi korunmalı.", stored.payloadJson.contains("2026-01-01T00:00:00.000Z"))
    }
}
