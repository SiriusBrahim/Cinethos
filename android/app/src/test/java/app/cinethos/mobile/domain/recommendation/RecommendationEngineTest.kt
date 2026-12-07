package app.cinethos.mobile.domain.recommendation

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies the ported weights, formulas and hidden/disliked semantics. */
class RecommendationEngineTest {

    @Test
    fun `weights match the canonical V3 table and sum to one`() {
        val sum = RecommendationWeights.GENRE + RecommendationWeights.MEDIA_TYPE +
            RecommendationWeights.KEYWORDS + RecommendationWeights.STORY +
            RecommendationWeights.LOVED_SIM + RecommendationWeights.ACTOR +
            RecommendationWeights.GENRE_ACTOR + RecommendationWeights.CAST_HARMONY +
            RecommendationWeights.DIRECTOR + RecommendationWeights.QUALITY +
            RecommendationWeights.EXPLORATION + RecommendationWeights.POPULARITY +
            RecommendationWeights.CONTEXT + RecommendationWeights.FRANCHISE +
            RecommendationWeights.SOURCE_SIGNAL
        assertEquals(1.0, sum, 1e-9)
        assertEquals(0.16, RecommendationWeights.GENRE, 1e-9)
        assertEquals(0.12, RecommendationWeights.ACTOR, 1e-9)
    }

    @Test
    fun `bayesian rating shrinks low vote counts toward the prior`() {
        assertEquals(5.5, RecommendationScoring.bayesianRating(null, null), 1e-9)
        assertEquals(8.0, RecommendationScoring.bayesianRating(8.0, 10_000), 1e-6)
        val low = RecommendationScoring.bayesianRating(9.0, 30)
        assertTrue("Az oylu içerik önsel 6.5'e yakın kalmalı", low in 6.5..7.0)
    }

    @Test
    fun `billing weight follows the canonical cast order`() {
        assertEquals(1.0, RecommendationScoring.billingWeight(0), 1e-9)
        assertEquals(0.7, RecommendationScoring.billingWeight(4), 1e-9)
        assertEquals(0.45, RecommendationScoring.billingWeight(7), 1e-9)
        assertEquals(0.3, RecommendationScoring.billingWeight(20), 1e-9)
        assertEquals(0.3, RecommendationScoring.billingWeight(null), 1e-9)
    }

    @Test
    fun `cast harmony grows with positive pairs`() {
        assertEquals(0.5, RecommendationScoring.castHarmonyScore(0.0), 1e-9)
        assertTrue(RecommendationScoring.castHarmonyScore(2.0) > RecommendationScoring.castHarmonyScore(0.5))
    }

    @Test
    fun `genre affinity dominates an unknown genre`() {
        val profile = TasteProfileV3(
            genres = mapOf(18 to 0.9, 53 to 0.5),
            positiveGenreIds = listOf(18, 53)
        )
        val loved = RecommendationScoring.score(
            CandidateSignals(id = 1, mediaType = "movie", title = "A", genreIds = listOf(18), voteAverage = 8.0, voteCount = 5000),
            profile
        )
        val unknown = RecommendationScoring.score(
            CandidateSignals(id = 2, mediaType = "movie", title = "B", genreIds = listOf(99), voteAverage = 8.0, voteCount = 5000),
            profile
        )
        assertTrue(loved.total > unknown.total)
        assertTrue(loved.genre > unknown.genre)
    }

    @Test
    fun `quality and popularity parts stay inside zero one`() {
        val profile = TasteProfileV3()
        val breakdown = RecommendationScoring.score(
            CandidateSignals(
                id = 3, mediaType = "tv", voteAverage = 10.0, voteCount = 100_000,
                popularity = 5000.0, releaseDate = "2026-01-01", poolSources = 3
            ),
            profile,
            2026
        )
        listOf(
            breakdown.genre, breakdown.mediaType, breakdown.keywords, breakdown.story,
            breakdown.actor, breakdown.quality, breakdown.exploration, breakdown.popularity,
            breakdown.context, breakdown.sourceSignal
        ).forEach { value -> assertTrue("$value 0..1 dışında", value in 0.0..1.0) }
    }

    @Test
    fun `taste profile ignores hidden items and learns from completed ones`() {
        val items = listOf(
            savedItem("movie", "1", "completed", rating = 9.0, genres = listOf(18)),
            savedItem("movie", "2", "hidden", rating = 10.0, genres = listOf(27)),
            savedItem("movie", "3", "disliked", rating = null, genres = listOf(35))
        )
        val profile = TasteProfileBuilder.build(items, TasteProfileBuilder.PreferencesSignals(), nowMs = 1_800_000_000_000)

        assertTrue("Sevilen tür pozitif olmalı", (profile.genres[18] ?: 0.0) > 0)
        assertTrue("Gizlenen içerik türü profile girmemeli", profile.genres[27] == null)
        assertTrue("Beğenilmeyen tür negatif olmalı", (profile.genres[35] ?: 0.0) < 0)
    }

    @Test
    fun `explicitly hidden and disliked keys are removed before aggregation`() {
        val items = listOf(savedItem("movie", "1", "completed", rating = 9.0, genres = listOf(18)))
        val prefs = TasteProfileBuilder.PreferencesSignals(
            hidden = setOf("movie:1"),
            disliked = emptySet()
        )
        val profile = TasteProfileBuilder.build(items, prefs, nowMs = 1_800_000_000_000)
        assertTrue(profile.genres.isEmpty())
    }

    @Test
    fun `overview token extraction drops stop words and short tokens`() {
        val tokens = RecommendationScoring.extractOverviewTokens("Bir adam ve çok güzel bir hikâye, the end")
        assertTrue("adam" in tokens)
        assertTrue("güzel" in tokens)
        assertTrue(tokens.none { it == "bir" || it == "ve" || it == "the" })
    }

    private fun savedItem(
        type: String,
        id: String,
        status: String,
        rating: Double?,
        genres: List<Int>
    ) = SavedItemEntity(
        profileId = "PROFILE-AAA",
        mediaType = type,
        mediaId = id,
        title = "Kayıt $id",
        status = status,
        personalRating = rating,
        updatedAt = "2026-01-01T00:00:00Z",
        payloadJson = """{"id":$id,"media_type":"$type","title":"Kayıt $id","status":"$status","personal_rating":${rating ?: "null"},"genre_ids":${genres.joinToString(",", "[", "]")},"updated_at":"2026-01-01T00:00:00Z"}"""
    )
}
