package app.cinethos.mobile.domain.recommendation

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parity regresyonu — HTML `cinetrack-core.ts` / `loved-similarity.ts` P-010.
 *
 * `lovedSimilarity` testi artık üretim fonksiyonunu doğrudan çağırır:
 * `LovedSimilarity.compute()` gerçek `CandidateSignals` ve
 * `LovedItemFeatures` ile çalıştırılır, dönen `LovedSimBreakdown` alanları
 * HTML golden fixture değerleriyle karşılaştırılır. Testin adı ile
 * doğruladığı kapsam aynıdır; yeniden hesaplama yapılmaz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ParityP010Test {

    private val fixture: JSONObject by lazy {
        val stream = javaClass.classLoader!!.getResourceAsStream("parity/p-010.json")
            ?: error("P-010 fixture test kaynaklarında bulunamadı")
        JSONObject(stream.bufferedReader().use { it.readText() })
    }

    /** `scripts/generate-parity-fixtures.ts` P-010 ile aynı girdi. */
    private fun candidate(id: Long = 157336, collectionId: Long? = 1001): CandidateSignals =
        CandidateSignals(
            id = id,
            mediaType = "movie",
            title = "Fixture Interstellar",
            overview = "uzay zaman yerçekimi bilinc insanlık",
            genreIds = listOf(878, 12, 18),
            cast = listOf(CastSignal(6193, 0), CastSignal(1023, 1)),
            directorId = 525,
            voteAverage = 8.4,
            voteCount = 35000,
            popularity = 120.0,
            releaseDate = "2014-11-05",
            collectionId = collectionId
        )

    private val loved = listOf(
        LovedSimilarity.LovedItemFeatures(
            key = "movie:27205",
            id = 27205,
            mediaType = "movie",
            title = "Fixture Inception",
            genreIds = listOf(878, 28, 12),
            overviewTokens = setOf("ruya", "bilinc", "zaman", "katman", "ekip"),
            castIds = listOf(6193, 3894),
            directorIds = listOf(525),
            collectionId = 1001,
            year = 2010,
            weight = 9.0
        ),
        LovedSimilarity.LovedItemFeatures(
            key = "movie:603",
            id = 603,
            mediaType = "movie",
            title = "Fixture Matrix",
            genreIds = listOf(878, 28),
            overviewTokens = setOf("gerceklik", "simulasyon", "secim", "makine"),
            castIds = listOf(6384),
            directorIds = listOf(9339),
            year = 1999,
            weight = 8.0
        )
    )

    @Test
    fun weightsSumToOne() {
        val weights = fixture.getJSONObject("input").getJSONObject("weights")
        val expected = fixture.getJSONObject("expected").getJSONObject("weights")
        var sum = 0.0
        val keys = weights.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            sum += weights.getDouble(k)
            assertEquals(expected.getDouble(k), weights.getDouble(k), 0.0001)
        }
        assertEquals(1.0, sum, 0.0001)
    }

    @Test
    fun bayesianRatingMatches() {
        val b = fixture.getJSONObject("input").getJSONObject("bayesian")
        val expected = fixture.getJSONObject("expected").getDouble("bayesianRating")
        val actual = RecommendationScoring.bayesianRating(
            b.getDouble("rating"),
            b.getInt("voteCount"),
            b.getDouble("priorMean"),
            b.getInt("priorWeight")
        )
        assertEquals(expected, actual, 0.001)
    }

    @Test
    fun actorFrequencyMatches() {
        val a = fixture.getJSONObject("input").getJSONObject("actor")
        val expected = fixture.getJSONObject("expected").getDouble("actorFrequency")
        val actual = RecommendationScoring.actorFrequency(a.getInt("orderFrequency"))
        assertEquals(expected, actual, 0.001)
    }

    @Test
    fun pairMatchScoreMatches() {
        val p = fixture.getJSONObject("input").getJSONObject("pair")
        val expected = fixture.getJSONObject("expected").getDouble("pairMatchScore")
        val actual = RecommendationScoring.pairMatchScore(
            p.getDouble("a"), p.getDouble("b")
        )
        assertEquals(expected, actual, 0.001)
    }

    @Test
    fun castHarmonyScoreMatches() {
        val c = fixture.getJSONObject("input").getJSONObject("castHarmony")
        val expected = fixture.getJSONObject("expected").getDouble("castHarmonyScore")
        val actual = RecommendationScoring.castHarmonyScore(c.getDouble("pairScoresSum"))
        assertEquals(expected, actual, 0.001)
    }

    @Test
    fun lovedSimilarityCallsProductionComputeAndMatchesGoldenBreakdown() {
        val expected = fixture.getJSONObject("expected").getJSONObject("lovedSimilarity")
        val expectedBreakdown = expected.getJSONObject("breakdown")

        val result = LovedSimilarity.compute(candidate(), loved)

        assertEquals("Birden fazla sevilen yapımda harmanlanmış skor", expected.getDouble("score"), result.score, 0.001)
        val breakdown = result.breakdown
        assertNotNull("Eşleşme varsa breakdown zorunlu", breakdown)
        breakdown!!
        assertEquals(expectedBreakdown.getString("matchedTitle"), breakdown.matchedTitle)
        assertEquals(expectedBreakdown.getString("matchedKey"), breakdown.matchedKey)
        assertEquals(expectedBreakdown.getDouble("similarity"), breakdown.similarity, 0.001)
        assertEquals(expectedBreakdown.getDouble("genreSim"), breakdown.genreSim, 0.001)
        assertEquals(expectedBreakdown.getDouble("storySim"), breakdown.storySim, 0.001)
        assertEquals(expectedBreakdown.getDouble("castSim"), breakdown.castSim, 0.001)
        assertEquals(expectedBreakdown.getDouble("atmosphereSim"), breakdown.atmosphereSim, 0.001)
        assertEquals(expectedBreakdown.getDouble("eraSim"), breakdown.eraSim, 0.001)
    }

    @Test
    fun differentCandidatesProduceDifferentLovedSimilarity() {
        val matched = LovedSimilarity.compute(candidate(), loved)
        // Aynı türler değil, koleksiyon ve kadro yok: beş boyut da düşmeli.
        val unrelated = LovedSimilarity.compute(
            candidate(id = 99, collectionId = null).copy(
                genreIds = listOf(16, 35),
                cast = emptyList(),
                overview = "komedi aile tatil",
                releaseDate = "2022-01-01"
            ),
            loved
        )
        assertTrue(
            "Farklı aday daha düşük lovedSim üretmeli: ${matched.score} <= ${unrelated.score}",
            matched.score > unrelated.score
        )
    }
}
