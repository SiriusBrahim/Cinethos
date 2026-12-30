package app.cinethos.mobile.domain.recommendation

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Synthetic golden dataset and regression metrics for the recommendation engine.
 *
 * The dataset is hand-authored; it is not real user data. Metrics prove
 * determinism, exclusion, diversity and ranking monotonicity on known profiles.
 */
class GoldenRecommendationQualityTest {

    private data class ProfileFixture(
        val name: String,
        val saved: List<SavedItemEntity>,
        val preferences: TasteProfileBuilder.PreferencesSignals,
        val relevantIds: Set<Long>,
        val limit: Int
    )

    private val candidates: List<CandidateSignals> = listOf(
        candidate(1, "movie", "Uzay Bir", listOf(878, 18), listOf(6193, 1023), 525, 8.4, 8_000, 88.0, "2014-11-05", "uzay bilim kurgu yolculuk insanlik"),
        candidate(2, "movie", "Uzay İki", listOf(878, 12), listOf(999), 777, 8.1, 6_000, 60.0, "2016-03-10", "uzay bilim kurgu kasif"),
        candidate(3, "movie", "Komedi Bir", listOf(35), emptyList(), null, 7.9, 5_000, 75.0, "2020-01-01", "komedi aile tatil"),
        candidate(4, "movie", "Uzay Üç", listOf(878, 53), listOf(6193), 525, 7.6, 900, 45.0, "2017-06-01", "uzay bilim kurgu gerilim"),
        candidate(5, "tv", "Uzay Dizi", listOf(10765, 18), listOf(1023), 888, 8.6, 4_000, 70.0, "2022-02-17", "uzay bilim kurgu dram gizem"),
        candidate(6, "movie", "Eski Uzay", listOf(878, 18), listOf(6193), 525, 8.5, 20_000, 55.0, "1999-03-30", "uzay bilim kurgu gercek"),
        candidate(7, "movie", "Dram Bir", listOf(18), listOf(1023), 999, 8.0, 3_000, 50.0, "2018-04-01", "dram aile hikaye"),
        candidate(8, "movie", "Dram İki", listOf(18, 80), emptyList(), 777, 7.8, 2_500, 40.0, "2021-09-01", "dram suc gizem"),
        candidate(9, "tv", "Komedi Dizi", listOf(35, 18), emptyList(), null, 7.5, 1_200, 65.0, "2019-05-01", "komedi aile dram"),
        candidate(10, "movie", "Korku Bir", listOf(27), emptyList(), 666, 6.8, 800, 30.0, "2023-10-01", "korku gizem"),
        candidate(11, "movie", "Uzay Dört", listOf(878), listOf(6193, 1023), 525, 8.3, 7_000, 82.0, "2025-01-01", "uzay bilim kurgu"),
        candidate(12, "tv", "Uzay Belgesel", listOf(99, 878), emptyList(), null, 8.0, 500, 20.0, "2015-05-01", "uzay belgesel bilim")
    )

    private val sciFiProfile = ProfileFixture(
        name = "sci-fi",
        saved = listOf(
            saved(
                id = "900", type = "movie", status = "completed", rating = 9.0,
                genres = listOf(878, 18), cast = listOf(6193, 1023), director = 525,
                overview = "uzay bilim kurgu yolculuk insanlik", date = "2010-07-15"
            )
        ),
        preferences = TasteProfileBuilder.PreferencesSignals(),
        relevantIds = setOf(1, 2, 4, 5, 6, 11, 12),
        limit = 4
    )

    private val actorDirectorProfile = ProfileFixture(
        name = "actor-director",
        saved = listOf(
            saved(
                id = "901", type = "movie", status = "completed", rating = 10.0,
                genres = listOf(18), cast = listOf(6193, 1023), director = 525,
                overview = "dram aile hikaye", date = "2012-01-01"
            )
        ),
        preferences = TasteProfileBuilder.PreferencesSignals(),
        relevantIds = setOf(1, 4, 5, 6, 7, 11),
        limit = 4
    )

    private val coldStartProfile = ProfileFixture(
        name = "cold-start",
        saved = emptyList(),
        preferences = TasteProfileBuilder.PreferencesSignals(),
        relevantIds = setOf(1, 5, 6, 11),
        limit = 4
    )

    private val excludedProfile = ProfileFixture(
        name = "exclusions",
        saved = listOf(
            saved(
                id = "902", type = "movie", status = "disliked", rating = null,
                genres = listOf(27), cast = emptyList(), director = 666,
                overview = "korku gizem", date = "2020-01-01"
            )
        ),
        preferences = TasteProfileBuilder.PreferencesSignals(
            hidden = setOf("movie:10"),
            disliked = setOf("movie:902")
        ),
        relevantIds = setOf(1, 2, 5, 6, 7, 8, 9, 11, 12, 3, 4),
        limit = 20
    )

    private val profiles = listOf(sciFiProfile, actorDirectorProfile, coldStartProfile, excludedProfile)

    @Test
    fun sameProfileProducesIdenticalOrderAndScoresEveryRun() {
        val taste = buildTaste(sciFiProfile)
        val first = RecommendationSelector.select(
            candidates = candidates, taste = taste, excludedKeys = emptySet(),
            limit = sciFiProfile.limit, currentYear = 2026
        )
        val second = RecommendationSelector.select(
            candidates = candidates, taste = taste, excludedKeys = emptySet(),
            limit = sciFiProfile.limit, currentYear = 2026
        )
        assertEquals(first.map { it.candidate.mediaKey }, second.map { it.candidate.mediaKey })
        assertEquals(first.map { it.score }, second.map { it.score })
        assertTrue(first.zipWithNext().all { (a, b) -> a.score >= b.score })
    }

    @Test
    fun goldenProfilesMeetSyntheticRankingAndDiversityBaselines() {
        val allKeys = candidates.map { it.mediaKey }.toSet()
        val unionRecommended = mutableSetOf<String>()
        val perProfile = profiles.map { profile ->
            val taste = buildTaste(profile)
            val excluded = RecommendationExclusions.keys(
                saved = profile.saved.map { "${it.mediaType}:${it.mediaId}" },
                hidden = profile.preferences.hidden,
                disliked = profile.preferences.disliked,
                tombstones = emptyList()
            )
            val picks = RecommendationSelector.select(
                candidates = candidates,
                taste = taste,
                excludedKeys = excluded,
                limit = profile.limit,
                currentYear = 2026
            )
            assertEquals("Aynı içerik iki kez önerilmemeli", picks.size, picks.map { it.candidate.mediaKey }.toSet().size)
            unionRecommended += picks.map { it.candidate.mediaKey }

            val relevantKeys = candidates
                .filter { it.id in profile.relevantIds }
                .map { it.mediaKey }
                .toSet()
            val metrics = RecommendationMetrics.evaluate(
                ranked = picks.map { it.candidate },
                relevantKeys = relevantKeys,
                catalogKeys = allKeys,
                k = profile.limit
            )
            when (profile.name) {
                "sci-fi" -> {
                    assertTrue("Bilim kurgu profili NDCG >= 0.85 olmalı: ${metrics.ndcgAtK}", metrics.ndcgAtK >= 0.85)
                    assertTrue("Tür çeşitliliği sıfırdan büyük olmalı", metrics.genreDiversity > 0.35)
                }
                "actor-director" -> {
                    assertTrue("Oyuncu/yönetmen profili Precision >= 0.50 olmalı: ${metrics.precisionAtK}", metrics.precisionAtK >= 0.50)
                    assertTrue("Aktör/yönetmen profili NDCG >= 0.50 olmalı: ${metrics.ndcgAtK}", metrics.ndcgAtK >= 0.50)
                    val topKeys = RecommendationSelector.select(
                        candidates = candidates,
                        taste = buildTaste(profile),
                        excludedKeys = emptySet(),
                        limit = 2,
                        currentYear = 2026
                    ).map { it.candidate.mediaKey }.toSet()
                    assertTrue("Aktör/yönetmen profili ilk 2'de en az bir ilgili aday olmalı: $topKeys", topKeys.any { it in relevantKeys })
                }
                "cold-start" -> {
                    assertTrue("Cold-start hassas olmamalı ama kaliteyi kaçırmamalı: ${metrics.ndcgAtK}", metrics.ndcgAtK >= 0.75)
                    assertTrue("Cold-start sonuçları tekil olmalı", metrics.uniqueRatio == 1.0)
                }
                "exclusions" -> {
                    val keys = picks.map { it.candidate.mediaKey }.toSet()
                    assertFalse("Gizlenen içerik önerilmemeli", "movie:10" in keys)
                    assertTrue("Beğenilmeyen tür cezalandırılmalı ama tüm liste boşalmamalı", picks.isNotEmpty())
                }
            }
            metrics
        }
        val catalogCoverage = unionRecommended.count { it in allKeys }.toDouble() / allKeys.size
        assertTrue("Profil birleşimi katalog kapsaması >= 0.50 olmalı: $catalogCoverage", catalogCoverage >= 0.50)
        assertTrue("Birleşim hem film hem dizi içermeli", unionRecommended.any { it.startsWith("movie:") } && unionRecommended.any { it.startsWith("tv:") })
        val aggregate = RecommendationMetrics.aggregate(perProfile)
        assertEquals(4, aggregate.k)
        assertEquals(
            perProfile.map { it.coverage }.average(),
            aggregate.coverage,
            1e-9
        )
        assertTrue("Ortalama NDCG sıfırdan büyük olmalı", aggregate.ndcgAtK > 0.0)
    }

    @Test
    fun actorAndDirectorSignalsBoostAMatchedCandidateOverAnIdenticalBaseline() {
        val taste = buildTaste(actorDirectorProfile)
        val base = candidate(
            50, "movie", "Kontrol", listOf(18), emptyList(), null,
            8.0, 5_000, 60.0, "2020-01-01", "dram aile hikaye"
        )
        val matched = base.copy(
            id = 51,
            cast = listOf(CastSignal(6193, 0), CastSignal(1023, 1)),
            directorId = 525
        )
        val baseScore = RecommendationScoring.score(base, taste, 2026)
        val matchedScore = RecommendationScoring.score(matched, taste, 2026)
        assertTrue("Bilinen oyuncu kadrosu actor skorunu artırmalı", matchedScore.actor > baseScore.actor)
        assertTrue("Bilinen yönetmen director skorunu artırmalı", matchedScore.director > baseScore.director)
        assertTrue("Eşleşen aday toplam skorda önde olmalı", matchedScore.total > baseScore.total)
    }

    @Test
    fun completedLowRatingIsNotTreatedAsLoved() {
        val lowRated = saved(
            id = "903", type = "movie", status = "completed", rating = 4.0,
            genres = listOf(27), cast = emptyList(), director = null,
            overview = "korku gizem", date = "2020-01-01"
        )
        val liked = saved(
            id = "904", type = "movie", status = "completed", rating = 9.0,
            genres = listOf(878), cast = emptyList(), director = null,
            overview = "uzay bilim kurgu", date = "2020-01-01"
        )
        val taste = TasteProfileBuilder.build(
            listOf(lowRated, liked),
            TasteProfileBuilder.PreferencesSignals(),
            nowMs = 1_800_000_000_000
        )
        assertTrue("Düşük puanlı tamamlanmış yapım sevilenlerde olmamalı", taste.lovedItems.none { it.key == "movie:903" })
        assertTrue("Yüksek puanlı tamamlanmış yapım sevilenlerde olmalı", taste.lovedItems.any { it.key == "movie:904" })
        assertFalse("Düşük puanlı yapımın özeti sevilen token havuzunda olmamalı", "korku" in taste.lovedOverviewTokens)
    }

    @Test
    fun metricsReflectPerfectRankingAndBalancedMedia() {
        val perfect = RecommendationMetrics.evaluate(
            ranked = listOf(candidates[0], candidates[4]),
            relevantKeys = setOf("movie:1", "tv:5"),
            catalogKeys = setOf("movie:1", "tv:5", "movie:2"),
            k = 2
        )
        assertEquals(1.0, perfect.precisionAtK, 1e-9)
        assertEquals(1.0, perfect.recallAtK, 1e-9)
        assertEquals(1.0, perfect.ndcgAtK, 1e-9)
        assertEquals(2.0 / 3.0, perfect.coverage, 1e-9)
        assertEquals(1.0, perfect.mediaBalance, 1e-9)
        assertEquals(1.0, perfect.uniqueRatio, 1e-9)
    }

    private fun buildTaste(profile: ProfileFixture): TasteProfileV3 =
        TasteProfileBuilder.build(
            items = profile.saved,
            preferences = profile.preferences,
            nowMs = 1_800_000_000_000
        )

    private fun candidate(
        id: Long,
        type: String,
        title: String,
        genres: List<Int>,
        cast: List<Long>,
        director: Long?,
        rating: Double,
        votes: Int,
        popularity: Double,
        date: String,
        overview: String
    ) = CandidateSignals(
        id = id,
        mediaType = type,
        title = title,
        overview = overview,
        genreIds = genres,
        cast = cast.mapIndexed { index, personId -> CastSignal(personId, index) },
        directorId = director,
        voteAverage = rating,
        voteCount = votes,
        popularity = popularity,
        releaseDate = date
    )

    private fun saved(
        id: String,
        type: String,
        status: String,
        rating: Double?,
        genres: List<Int>,
        cast: List<Long>,
        director: Long?,
        overview: String,
        date: String
    ): SavedItemEntity {
        val castJson = cast.joinToString(",", "[", "]") { personId ->
            """{"id":$personId,"order":${cast.indexOf(personId)}}"""
        }
        val crewJson = if (director != null) """[{"id":$director,"job":"Director"}]""" else "[]"
        val payload = """{"id":$id,"media_type":"$type","title":"Kayıt $id","status":"$status","personal_rating":${rating ?: "null"},"genre_ids":${genres.joinToString(",", "[", "]")},"cast":$castJson,"crew":$crewJson,"overview":"$overview","release_date":"$date","updated_at":"2026-01-01T00:00:00Z"}"""
        return SavedItemEntity(
            profileId = "PROFILE-GOLDEN",
            mediaType = type,
            mediaId = id,
            title = "Kayıt $id",
            status = status,
            personalRating = rating,
            updatedAt = "2026-01-01T00:00:00Z",
            payloadJson = payload
        )
    }
}
