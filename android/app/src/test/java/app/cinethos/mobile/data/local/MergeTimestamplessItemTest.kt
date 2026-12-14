package app.cinethos.mobile.data.local

import androidx.room.Room
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P1-6 / A2 — MERGE içe aktarma, zaman damgası okunamayan canlı satırı sessizce
 * düşürmemeli. Böyle bir satır korunur; tombstone yalnız kanıtlanmış biçimde
 * daha yeni bir canlı kayıt için çözülür.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MergeTimestamplessItemTest {
    private lateinit var database: CinethosDatabase
    private lateinit var dao: CinethosDao

    private val profile = ProfileEntity(
        "PROFILE-MERGE",
        "Merge",
        "2026-12-01T00:00:00Z",
        "{}",
        false,
        3
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.cinethosDao()
        runBlocking { dao.insertProfile(profile) }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun timestamplessItem() = SavedItemEntity(
        profileId = profile.profileId,
        mediaType = "movie",
        mediaId = "42",
        title = "Zaman Damgasız",
        status = "watchlist",
        personalRating = null,
        updatedAt = null,
        payloadJson = "{}"
    )

    @Test
    fun mergeKeepsTimestamplessLiveRowEvenWhenATombstoneExists() = runBlocking {
        dao.upsertTombstones(
            listOf(TombstoneEntity(profile.profileId, "movie:42", "2026-12-02T00:00:00Z"))
        )

        dao.applyBackupAtomically(
            profiles = listOf(profile),
            items = listOf(timestamplessItem()),
            actors = emptyList(),
            tombstones = emptyList(),
            cinemaKunye = emptyList(),
            metadata = emptyList(),
            replaceAll = false
        )

        val kept = dao.getSavedItem(profile.profileId, "movie", "42")
        assertNotNull("Zaman damgasız canlı satır düşürülmemeli.", kept)
        assertEquals("Zaman Damgasız", kept?.title)
        assertEquals(
            "Belirsizlikte tombstone korunur; kayıt geri dirilmez.",
            1,
            dao.getTombstones(profile.profileId).size
        )
    }

    @Test
    fun mergeClearsTheTombstoneWhenTheLiveRowIsProvablyNewer() = runBlocking {
        dao.upsertTombstones(
            listOf(TombstoneEntity(profile.profileId, "movie:43", "2026-12-02T00:00:00Z"))
        )

        dao.applyBackupAtomically(
            profiles = listOf(profile),
            items = listOf(
                timestamplessItem().copy(
                    mediaId = "43",
                    title = "Daha Yeni",
                    updatedAt = "2026-12-05T00:00:00Z"
                )
            ),
            actors = emptyList(),
            tombstones = emptyList(),
            cinemaKunye = emptyList(),
            metadata = emptyList(),
            replaceAll = false
        )

        assertNotNull(dao.getSavedItem(profile.profileId, "movie", "43"))
        assertEquals(
            "Kanıtlanmış daha yeni canlı kayıt tombstone'u çözmeli.",
            0,
            dao.getTombstones(profile.profileId).size
        )
    }
}
