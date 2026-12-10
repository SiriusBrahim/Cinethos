package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.runBlocking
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
 * B0-19 — bilinçli yeniden eklemede tombstone çözme (HTML `deleted_keys` semantiği).
 *
 * HTML referansı: `LibraryService.addItem` → `profile.deleted_keys =
 * withoutTombstone(deleted_keys, mediaKey)`; UI `handleSave` → `deletedKeys[mediaKey]`
 * silinir. Anahtar `tür:id` ve profil bazlıdır; diğer anahtarlar/profiller korunur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaveItemTombstoneResolutionTest {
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
            context.getSharedPreferences("b0-19-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun save(profileId: String, type: String, id: String, title: String) =
        repository.saveItem(profileId, type, id, title, "completed", """{"id":$id,"title":"$title"}""")

    private suspend fun tombstoneKeys(profileId: String) =
        database.cinethosDao().getTombstones(profileId).map { it.mediaKey }.toSet()

    @Test
    fun resavingDeletedItemClearsOnlyItsOwnTombstone() = runBlocking {
        val profile = repository.createProfile("A10 Yeniden Ekleme")
        // Başka profile ait eski tombstone izolasyonunu sınamak için DAO fixture.
        val other = profile.copy(profileId = "PROFILE-OTHER", name = "Diğer Profil")
        database.cinethosDao().upsertProfile(other)

        // İlgisiz tombstone'lar: başka film, aynı sayısal ID'li dizi, başka profil.
        database.cinethosDao().upsertTombstones(listOf(
            TombstoneEntity(profile.profileId, "movie:99", "2026-12-01T10:00:00.000Z"),
            TombstoneEntity(profile.profileId, "tv:680", "2026-12-01T10:00:00.000Z"),
            TombstoneEntity(other.profileId, "movie:680", "2026-12-01T10:00:00.000Z")
        ))

        save(profile.profileId, "movie", "680", "A10 Film")
        assertTrue(repository.removeItem(profile.profileId, "movie", "680"))
        assertEquals(
            setOf("movie:99", "tv:680", "movie:680"),
            tombstoneKeys(profile.profileId)
        )

        // Yeniden ekleme: yalnız movie:680 tombstone'u çözülür.
        save(profile.profileId, "movie", "680", "A10 Film")

        assertNotNull(repository.getItem(profile.profileId, "movie", "680"))
        assertEquals(
            "Yalnız ilgili tombstone çözülmeli",
            setOf("movie:99", "tv:680"),
            tombstoneKeys(profile.profileId)
        )
        assertEquals(
            "Başka profilin tombstone'u korunmalı",
            setOf("movie:680"),
            tombstoneKeys(other.profileId)
        )
    }

    @Test
    fun repeatedRemoveAndResaveStaysConsistent() = runBlocking {
        val profile = repository.createProfile("Tekrar")
        save(profile.profileId, "movie", "680", "A10 Film")
        save(profile.profileId, "tv", "680", "A10 Dizi")

        repeat(3) {
            assertTrue(repository.removeItem(profile.profileId, "movie", "680"))
            assertEquals("Silme sonrası tek tombstone", setOf("movie:680"), tombstoneKeys(profile.profileId))
            save(profile.profileId, "movie", "680", "A10 Film")
            assertEquals("Yeniden ekleme sonrası tombstone kalmamalı", emptySet<String>(), tombstoneKeys(profile.profileId))
        }

        // Aynı ID'li dizi hiç etkilenmemeli.
        assertNotNull(repository.getItem(profile.profileId, "tv", "680"))
        assertNull(repository.getItem(profile.profileId, "movie", "999"))
        assertFalse(repository.removeItem(profile.profileId, "movie", "999"))
        assertEquals(emptySet<String>(), tombstoneKeys(profile.profileId))
    }

    @Test
    fun savingItemWithoutTombstoneTouchesNoTombstones() = runBlocking {
        val profile = repository.createProfile("Tombstone Yok")
        database.cinethosDao().upsertTombstones(listOf(
            TombstoneEntity(profile.profileId, "movie:99", "2026-12-01T10:00:00.000Z")
        ))

        save(profile.profileId, "movie", "680", "Yeni Film")

        assertNotNull(repository.getItem(profile.profileId, "movie", "680"))
        assertEquals(
            "Tombstone'u olmayan kayıt mevcut tombstone'lara dokunmamalı",
            setOf("movie:99"),
            tombstoneKeys(profile.profileId)
        )
    }
}
