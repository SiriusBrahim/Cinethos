package app.cinethos.mobile.domain.usecase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.domain.recommendation.CandidateSignals
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Profile isolation and hidden/disliked semantics of the local recommendation pass. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LocalRecommendationUseCaseTest {
    private lateinit var database: CinethosDatabase
    private lateinit var useCase: LocalRecommendationUseCase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        useCase = LocalRecommendationUseCase(database.cinethosDao(), clock = { FIXED_NOW })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `hidden disliked and already saved items are never recommended`() = runBlocking {
        seed()
        val result = useCase.recommend("PROFILE-AAA", candidates())
        val keys = result.map { it.candidate.mediaKey }.toSet()

        assertEquals(setOf("movie:2", "tv:3", "movie:4"), keys)
    }

    @Test
    fun `hidden keys of one profile do not leak into another profile`() = runBlocking {
        seed()
        val second = useCase.recommend("PROFILE-BBB", candidates())
        val keys = second.map { it.candidate.mediaKey }.toSet()

        assertTrue("PROFILE-BBB'nin gizlediği movie:2 önerilmemeli", "movie:2" !in keys)
        assertTrue("PROFILE-AAA'nın gizlediği movie:9 PROFILE-BBB için serbest olmalı", "movie:9" in keys)
        assertTrue("PROFILE-AAA'nın beğenmediği tv:12 PROFILE-BBB için serbest olmalı", "tv:12" in keys)
        assertFalse("PROFILE-BBB'nin kendi kaydı önerilmemeli", "tv:5" in keys)
    }

    @Test
    fun `scores are sorted descending and reasons are not empty`() = runBlocking {
        seed()
        val result = useCase.recommend("PROFILE-AAA", candidates())
        assertEquals(result.sortedByDescending { it.score }, result)
        assertTrue(result.all { it.reasons.isNotEmpty() })
        assertTrue(result.first().score > 0.0)
    }

    @Test
    fun `unknown profile yields no recommendations`() = runBlocking {
        seed()
        assertTrue(useCase.recommend("PROFILE-MISSING", candidates()).isEmpty())
    }

    private suspend fun seed() {
        val dao = database.cinethosDao()
        dao.insertProfiles(
            listOf(
                ProfileEntity(
                    profileId = "PROFILE-AAA",
                    name = "A",
                    createdAt = "2026-01-01T00:00:00Z",
                    preferencesJson = """{"hidden":["movie:9"],"disliked":["tv:12"],"mood":"sakin"}""",
                    isDemo = false,
                    sourceSchemaVersion = 3
                ),
                ProfileEntity(
                    profileId = "PROFILE-BBB",
                    name = "B",
                    createdAt = "2026-01-02T00:00:00Z",
                    preferencesJson = """{"hidden":["movie:2"],"disliked":[],"mood":""}""",
                    isDemo = false,
                    sourceSchemaVersion = 3
                )
            )
        )
        dao.insertSavedItems(
            listOf(
                item("PROFILE-AAA", "movie", "1", listOf(18), rating = 9.0),
                item("PROFILE-BBB", "tv", "5", listOf(18), rating = 9.5)
            )
        )
    }

    private fun item(profileId: String, type: String, id: String, genres: List<Int>, rating: Double) =
        SavedItemEntity(
            profileId = profileId,
            mediaType = type,
            mediaId = id,
            title = "Kayıt $id",
            status = "completed",
            personalRating = rating,
            updatedAt = "2026-01-01T00:00:00Z",
            payloadJson = """{"id":$id,"media_type":"$type","title":"Kayıt $id","status":"completed","personal_rating":$rating,"genre_ids":${genres.joinToString(",", "[", "]")},"updated_at":"2026-01-01T00:00:00Z"}"""
        )

    private fun candidates(): List<CandidateSignals> = listOf(
        CandidateSignals(id = 9, mediaType = "movie", title = "Gizli", genreIds = listOf(18), voteAverage = 8.0, voteCount = 5000),
        CandidateSignals(id = 12, mediaType = "tv", title = "Beğenilmeyen", genreIds = listOf(18), voteAverage = 8.0, voteCount = 5000),
        CandidateSignals(id = 1, mediaType = "movie", title = "Kayıtlı", genreIds = listOf(18), voteAverage = 8.0, voteCount = 5000),
        CandidateSignals(id = 2, mediaType = "movie", title = "B Gizli", genreIds = listOf(18), voteAverage = 8.0, voteCount = 5000),
        CandidateSignals(id = 3, mediaType = "tv", title = "Serbest Dizi", genreIds = listOf(18), voteAverage = 7.5, voteCount = 4000),
        CandidateSignals(id = 4, mediaType = "movie", title = "Serbest Film", genreIds = listOf(18), voteAverage = 7.8, voteCount = 3000)
    )

    private companion object {
        const val FIXED_NOW = 1_800_000_000_000L
    }
}
