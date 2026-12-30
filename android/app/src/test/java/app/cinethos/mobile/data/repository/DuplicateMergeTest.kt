package app.cinethos.mobile.data.repository

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.domain.library.DuplicateDetector
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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

/**
 * Faz 1/F — çift kayıt önizlemesi ve kullanıcı onaylı birleştirme.
 *
 * Önizleme hiçbir zaman yazmaz; birleştirme yalnızca açık çağrıyla ve tek Room
 * transaction'ında yapılır. Başarısızlıkta iki kayıt da korunur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DuplicateMergeTest {
    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
        )
        runBlocking {
            database.cinethosDao().insertProfiles(listOf(
                ProfileEntity("PROFILE-A", "A", "2026-01-01T00:00:00.000Z", "{}", false, 3),
                ProfileEntity("PROFILE-B", "B", "2026-02-01T00:00:00.000Z", "{}", false, 3)
            ))
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun detectsSameTitleSavedUnderDifferentIdsButNeverMergesSilently() = runBlocking {
        seed(item("PROFILE-A", "movie", "603", "The Matrix", "watching", null,
            """{"addedAt":"2026-01-01T00:00:00.000Z","release_date":"1999-03-31"}"""))
        seed(item("PROFILE-A", "movie", "999", "the  matrix", "completed", 9.0,
            """{"addedAt":"2026-02-01T00:00:00.000Z","release_date":"1999-03-31"}"""))

        val before = database.cinethosDao().getSavedItemsForProfile("PROFILE-A")
        val candidates = repository.duplicateCandidates("PROFILE-A")
        assertEquals(1, candidates.size)
        assertEquals("movie", candidates.single().mediaType)
        assertEquals(setOf("603", "999"), setOf(
            candidates.single().primary.mediaId, candidates.single().secondary.mediaId
        ))
        assertEquals("Önizleme veritabanını değiştirmemeli.",
            before, database.cinethosDao().getSavedItemsForProfile("PROFILE-A"))
        assertEquals(0, database.cinethosDao().getTombstones("PROFILE-A").size)
    }

    @Test
    fun differentSeriesPartsAndMediaTypesAreNotDuplicates() = runBlocking {
        seed(item("PROFILE-A", "movie", "1", "Dune", "completed", null, "{}"))
        seed(item("PROFILE-A", "movie", "2", "Dune 2", "watchlist", null, "{}"))
        seed(item("PROFILE-A", "movie", "3", "X: Düğün", "completed", null, "{}"))
        seed(item("PROFILE-A", "movie", "4", "X: Buluşma", "completed", null, "{}"))
        seed(item("PROFILE-A", "movie", "5", "Aynı", "completed", null, "{}"))
        seed(item("PROFILE-A", "tv", "5", "Aynı", "completed", null, "{}"))
        assertTrue(repository.duplicateCandidates("PROFILE-A").isEmpty())

        seed(item("PROFILE-B", "movie", "6", "Benzer", "completed", null, "{}"))
        seed(item("PROFILE-B", "movie", "7", "Benzer", "completed", null, "{}"))
        assertEquals("Farklı profil çift sayılmaz.",
            emptyList<Any>(), repository.duplicateCandidates("PROFILE-A"))
    }

    @Test
    fun onlyExactIdentityPairsAreComparedWithinAProfile() = runBlocking {
        seed(item("PROFILE-A", "movie", "603", "The Matrix", "watching", null, "{}"))
        // Aynı kimlik tek satır olduğu için çift üretilmez.
        assertEquals(emptyList<Any>(), repository.duplicateCandidates("PROFILE-A"))
        // Benzer ama farklı başlık eşiğin altında kalır.
        seed(item("PROFILE-A", "movie", "604", "Matrix Reloaded", "watchlist", null, "{}"))
        assertTrue(repository.duplicateCandidates("PROFILE-A").isEmpty())
    }

    @Test
    fun userApprovedMergePreservesDataAndTombstonesTheDroppedKey() = runBlocking {
        seed(item("PROFILE-A", "movie", "603", "The Matrix", "watching", null,
            """{"addedAt":"2026-01-10T00:00:00.000Z","season_progress":{"1":3},
                 "note":"ilk not","keepOnly":"koru"}"""))
        seed(item("PROFILE-A", "movie", "999", "The Matrix", "completed", 9.0,
            """{"addedAt":"2026-01-01T00:00:00.000Z","season_progress":{"1":5,"2":2},
                 "note":"ikinci not","dropOnly":"koru","unknownField":{"deep":true}}"""))
        seed(item("PROFILE-A", "tv", "603", "The Matrix", "watchlist", null, "{}"))
        seed(item("PROFILE-B", "movie", "603", "The Matrix", "watchlist", null, "{}"))
        database.cinethosDao().upsertTombstones(listOf(
            app.cinethos.mobile.data.local.entity.TombstoneEntity(
                "PROFILE-A", "movie:603", "2026-01-01T00:00:00.000Z"
            )
        ))

        val merged = repository.mergeDuplicate("PROFILE-A", "movie", "603", "movie", "999")
        assertNotNull(merged)
        val dao = database.cinethosDao()
        assertNull("Düşen kayıt silinmeli.", dao.getSavedItem("PROFILE-A", "movie", "999"))
        assertNotNull("Aynı ID'li dizi korunmalı.", dao.getSavedItem("PROFILE-A", "tv", "603"))
        assertNotNull("Diğer profil korunmalı.", dao.getSavedItem("PROFILE-B", "movie", "603"))

        val stored = dao.getSavedItem("PROFILE-A", "movie", "603")!!
        assertEquals("completed", stored.status)
        assertEquals(9.0, stored.personalRating!!, 0.0001)
        val payload = JSONObject(stored.payloadJson)
        assertEquals("completed", payload.getString("status"))
        assertEquals(9.0, payload.getDouble("personal_rating"), 0.0001)
        assertEquals(5, payload.getJSONObject("season_progress").getInt("1"))
        assertEquals(2, payload.getJSONObject("season_progress").getInt("2"))
        assertEquals("2026-01-01T00:00:00.000Z", payload.getString("addedAt"))
        assertEquals("ilk not | ikinci not", payload.getString("note"))
        assertEquals("koru", payload.getString("keepOnly"))
        assertEquals("koru", payload.getString("dropOnly"))
        assertTrue(payload.getJSONObject("unknownField").getBoolean("deep"))

        val tombstones = dao.getTombstones("PROFILE-A")
        assertEquals(listOf("movie:999"), tombstones.map { it.mediaKey })
        assertNull("Canlı kaydın tombstone'u kalmamalı.",
            tombstones.firstOrNull { it.mediaKey == "movie:603" })
    }

    @Test
    fun repeatedMergeIsIdempotentAndWritesNothing() = runBlocking {
        seed(item("PROFILE-A", "movie", "1", "Aynı", "watching", null, "{}"))
        seed(item("PROFILE-A", "movie", "2", "Aynı", "completed", 8.0, "{}"))

        assertNotNull(repository.mergeDuplicate("PROFILE-A", "movie", "1", "movie", "2"))
        val afterFirst = database.cinethosDao().getSavedItemsForProfile("PROFILE-A")
            .associateBy { it.mediaType + ":" + it.mediaId }
        val tombstonesAfterFirst = database.cinethosDao().getTombstones("PROFILE-A")

        assertNull("İkinci istek yazmamalı.", repository.mergeDuplicate("PROFILE-A", "movie", "1", "movie", "2"))
        assertEquals(afterFirst, database.cinethosDao().getSavedItemsForProfile("PROFILE-A")
            .associateBy { it.mediaType + ":" + it.mediaId })
        assertEquals(tombstonesAfterFirst, database.cinethosDao().getTombstones("PROFILE-A"))
        assertEquals(1, afterFirst.size)
    }

    @Test
    fun databaseFailureDuringMergeRollsBackBothRecords() = runBlocking {
        seed(item("PROFILE-A", "movie", "1", "Aynı", "watching", null, "{}"))
        seed(item("PROFILE-A", "movie", "2", "Aynı", "completed", 8.0, "{}"))
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER abort_merge BEFORE INSERT ON tombstones " +
                "BEGIN SELECT RAISE(ABORT, 'injected merge failure'); END"
        )

        val failure = runCatching {
            repository.mergeDuplicate("PROFILE-A", "movie", "1", "movie", "2")
        }
        assertTrue("Birleştirme hata vermeli.", failure.isFailure)

        val dao = database.cinethosDao()
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "1"))
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "2"))
        assertEquals(0, dao.getTombstones("PROFILE-A").size)
        assertEquals(2, dao.countSavedItems("PROFILE-A"))
    }

    @Test
    fun mergeRejectsCrossTypeOrCrossProfileRequests() = runBlocking {
        seed(item("PROFILE-A", "movie", "1", "Aynı", "watching", null, "{}"))
        seed(item("PROFILE-A", "tv", "2", "Aynı", "completed", 8.0, "{}"))
        seed(item("PROFILE-B", "movie", "3", "Aynı", "completed", 8.0, "{}"))
        assertNull(repository.mergeDuplicate("PROFILE-A", "movie", "1", "tv", "2"))
        assertNull(repository.mergeDuplicate("PROFILE-A", "movie", "1", "movie", "3"))
        assertNull(repository.mergeDuplicate("PROFILE-A", "movie", "1", "movie", "1"))
        assertEquals(3, database.cinethosDao().countAllSavedItems())
    }

    private suspend fun seed(item: SavedItemEntity) {
        database.cinethosDao().insertSavedItems(listOf(item))
    }

    private fun item(
        profileId: String,
        type: String,
        id: String,
        title: String,
        status: String,
        rating: Double?,
        payloadJson: String
    ) = SavedItemEntity(
        profileId = profileId,
        mediaType = type,
        mediaId = id,
        title = title,
        status = status,
        personalRating = rating,
        updatedAt = "2026-11-30T00:00:00.000Z",
        payloadJson = payloadJson
    )
}
