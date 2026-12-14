package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.domain.recommendation.CandidateSignals
import app.cinethos.mobile.domain.recommendation.RecommendationExclusions
import app.cinethos.mobile.domain.recommendation.RecommendationSelector
import app.cinethos.mobile.domain.recommendation.TasteProfileV3
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A10 — uçtan uca zincir: sil → tombstone → export → import (MERGE ve
 * REPLACE_ALL) → öneri dışlama.
 *
 * Silinen içerik, yedeğe girip geri yüklendikten sonra bile "Sana Özel"
 * listesine dönmemelidir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TombstoneRecommendationChainTest {

    private lateinit var database: CinethosDatabase
    private lateinit var dao: app.cinethos.mobile.data.local.dao.CinethosDao
    private lateinit var backup: CinethosBackupRepository

    private val profileId = "PROFILE-A"

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.cinethosDao()
        backup = CinethosBackupRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun deletedItemStaysOutOfRecommendationsAfterExportAndMergeImport() = runBlocking {
        val exported = seedDeleteAndExport()
        withFreshDatabase { target ->
            CinethosBackupRepository(target).importJson(exported, ImportMode.MERGE)
            val targetDao = target.cinethosDao()
            assertEquals(
                mapOf("movie:603" to "2026-12-01T10:00:00.000Z"),
                targetDao.getTombstones(profileId).associate { it.mediaKey to it.deletedAt }
            )
            assertRecommendationsExcludeDeleted(targetDao)
        }
    }

    @Test
    fun deletedItemStaysOutOfRecommendationsAfterReplaceAllImport() = runBlocking {
        val exported = seedDeleteAndExport()
        withFreshDatabase { target ->
            CinethosBackupRepository(target).importJson(exported, ImportMode.REPLACE_ALL)
            assertEquals(
                setOf("movie:603"),
                target.cinethosDao().getTombstones(profileId).map { it.mediaKey }.toSet()
            )
            assertRecommendationsExcludeDeleted(target.cinethosDao())
        }
    }

    private suspend fun seedDeleteAndExport(): String {
        dao.insertProfile(
            ProfileEntity(
                profileId = profileId,
                name = "Ana Profil",
                createdAt = "2026-12-01T09:00:00.000Z",
                preferencesJson = """{"hidden":["movie:999"],"disliked":["movie:998"],"providers":[],"mood":"","reminders":false,"notified":[]}""",
                isDemo = false,
                sourceSchemaVersion = 3
            )
        )
        dao.upsertSavedItems(
            listOf(
                item("movie", "603", "Silinecek"),
                item("movie", "1", "Kalan Bir"),
                item("movie", "2", "Kalan İki")
            )
        )
        assertTrue(
            dao.deleteSavedItemWithTombstone(
                profileId,
                "movie",
                "603",
                TombstoneEntity(profileId, "movie:603", "2026-12-01T10:00:00.000Z")
            ) > 0
        )
        dao.putMetadata(
            listOf(app.cinethos.mobile.data.local.entity.DocumentMetadataEntity("activeProfileId", profileId))
        )
        val exported = backup.exportJson("2026-12-02T09:00:00.000Z")
        val root = JSONObject(exported)
        assertEquals(4, root.getInt("version"))
        assertEquals(
            setOf("movie:1", "movie:2"),
            profileA(root).getJSONArray("items").let { array ->
                (0 until array.length()).map { index ->
                    val entry = array.getJSONObject(index)
                    entry.getString("media_type") + ":" + entry.get("id")
                }.toSet()
            }
        )
        return exported
    }

    private suspend fun assertRecommendationsExcludeDeleted(
        targetDao: app.cinethos.mobile.data.local.dao.CinethosDao
    ) {
        val saved = targetDao.getSavedItemsForProfile(profileId)
        val profile = targetDao.getProfile(profileId)!!
        val preferences = JSONObject(profile.preferencesJson)
        val excluded = RecommendationExclusions.keys(
            saved = saved.map { "${it.mediaType}:${it.mediaId}" },
            hidden = preferences.optJSONArray("hidden").toStringList(),
            disliked = preferences.optJSONArray("disliked").toStringList(),
            tombstones = targetDao.getTombstones(profileId).map { it.mediaKey }
        )

        assertTrue("Tombstone dışlama kümesine girmeli", "movie:603" in excluded)
        assertTrue("Hidden dışlama kümesine girmeli", "movie:999" in excluded)
        assertTrue("Disliked dışlama kümesine girmeli", "movie:998" in excluded)

        val candidates = listOf("603", "1", "2", "999", "998", "7").map { id ->
            CandidateSignals(
                id = id.toLong(),
                mediaType = "movie",
                title = "Aday $id",
                overview = "dram gerilim",
                genreIds = listOf(18),
                voteAverage = 8.0,
                voteCount = 1000,
                popularity = 80.0,
                releaseDate = "2024-01-01"
            )
        }
        val picks = RecommendationSelector.select(
            candidates = candidates,
            taste = TasteProfileV3(genres = mapOf(18 to 1.0), mediaPreferenceMovie = 1.0, positiveGenreIds = listOf(18)),
            excludedKeys = excluded,
            limit = 20
        )
        val keys = picks.map { it.candidate.mediaKey }.toSet()
        assertFalse("Silinen içerik öneriye dönmemeli", "movie:603" in keys)
        assertFalse("Gizli içerik öneriye dönmemeli", "movie:999" in keys)
        assertFalse("İlgilenilmeyen içerik öneriye dönmemeli", "movie:998" in keys)
        // Kütüphanedeki kayıtlar da dışlanır; yalnız kütüphane dışı aday kalır.
        assertTrue("Kütüphane kaydı dışlama kümesine girmeli", "movie:1" in excluded)
        assertEquals(setOf("movie:7"), keys)
    }

    private suspend fun withFreshDatabase(block: suspend (CinethosDatabase) -> Unit) {
        val fresh = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            block(fresh)
        } finally {
            fresh.close()
        }
    }

    private fun item(type: String, id: String, title: String) = SavedItemEntity(
        profileId = profileId,
        mediaType = type,
        mediaId = id,
        title = title,
        status = "watchlist",
        personalRating = null,
        updatedAt = "2026-12-01T09:00:00.000Z",
        payloadJson = """{"id":$id,"media_type":"$type","title":"$title","status":"watchlist","addedAt":"2026-12-01T09:00:00.000Z","updatedAt":"2026-12-01T09:00:00.000Z"}"""
    )

    private fun profileA(root: JSONObject): JSONObject {
        val profiles = root.getJSONArray("profiles")
        for (index in 0 until profiles.length()) {
            val profile = profiles.getJSONObject(index)
            if (profile.getString("id") == profileId) return profile
        }
        error("Profil bulunamadı")
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { value -> value.isNotBlank() } }
    }
}
