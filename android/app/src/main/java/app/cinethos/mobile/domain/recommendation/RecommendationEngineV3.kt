package app.cinethos.mobile.domain.recommendation

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Port of the canonical personalised scoring from `src/core/cinetrack-core.ts`
 * (`scoreCandidatesV3` + `RECOMMENDATION_WEIGHTS_V3`).
 *
 * The fifteen weighted parts and the formulas are ported one-to-one.
 * `lovedSim` is now computed via [LovedSimilarity] against the user's loved
 * items (genre, story, cast, atmosphere, era). Falls back to 0.5 when no
 * loved items exist.
 * Weights are unchanged, so the ordering is comparable with the web scores.
 */
object RecommendationWeights {
    const val GENRE = 0.16
    const val MEDIA_TYPE = 0.03
    const val KEYWORDS = 0.12
    const val STORY = 0.11
    const val LOVED_SIM = 0.09
    const val ACTOR = 0.12
    const val GENRE_ACTOR = 0.08
    const val CAST_HARMONY = 0.04
    const val DIRECTOR = 0.04
    const val QUALITY = 0.08
    const val EXPLORATION = 0.04
    const val POPULARITY = 0.03
    const val CONTEXT = 0.03
    const val FRANCHISE = 0.01
    const val SOURCE_SIGNAL = 0.02
}

data class CastSignal(val id: Long, val order: Int? = null)

data class CandidateSignals(
    val id: Long,
    val mediaType: String,
    val title: String = "",
    val overview: String = "",
    val keywords: List<String> = emptyList(),
    val genreIds: List<Int> = emptyList(),
    val cast: List<CastSignal> = emptyList(),
    val directorId: Long? = null,
    val voteAverage: Double? = null,
    val voteCount: Int? = null,
    val popularity: Double? = null,
    val releaseDate: String? = null,
    val originalLanguage: String? = null,
    val runtimeMinutes: Int? = null,
    val collectionId: Long? = null,
    val collectionName: String? = null,
    val providers: List<String> = emptyList(),
    val poolSources: Int = 1,
    /** Kartın posterini çizebilmek için taşınan TMDB yolu/URL'i. */
    val posterUrl: String? = null
) {
    val mediaKey: String get() = "$mediaType:$id"
}

data class ActorTaste(
    val personal: Double,
    val genreScores: Map<Int, Double> = emptyMap()
)

data class TasteProfileV3(
    val genres: Map<Int, Double> = emptyMap(),
    val keywords: Map<String, Double> = emptyMap(),
    val mediaPreferenceMovie: Double = 0.5,
    val mediaPreferenceTv: Double = 0.5,
    val actors: Map<Long, ActorTaste> = emptyMap(),
    val directors: Map<Long, Double> = emptyMap(),
    val positiveGenreIds: List<Int> = emptyList(),
    val lovedOverviewTokens: Set<String> = emptySet(),
    val lovedFranchiseIds: Set<Long> = emptySet(),
    val lovedItems: List<LovedSimilarity.LovedItemFeatures> = emptyList(),
    val coOccurredPairs: Set<String> = emptySet(),
    val mood: String = ""
)

data class ScoreBreakdown(
    val genre: Double,
    val mediaType: Double,
    val keywords: Double,
    val story: Double,
    val lovedSim: Double,
    val actor: Double,
    val genreActor: Double,
    val castHarmony: Double,
    val director: Double,
    val quality: Double,
    val exploration: Double,
    val popularity: Double,
    val context: Double,
    val franchise: Double,
    val sourceSignal: Double
) {
    val total: Double
        get() = genre * RecommendationWeights.GENRE +
            mediaType * RecommendationWeights.MEDIA_TYPE +
            keywords * RecommendationWeights.KEYWORDS +
            story * RecommendationWeights.STORY +
            lovedSim * RecommendationWeights.LOVED_SIM +
            actor * RecommendationWeights.ACTOR +
            genreActor * RecommendationWeights.GENRE_ACTOR +
            castHarmony * RecommendationWeights.CAST_HARMONY +
            director * RecommendationWeights.DIRECTOR +
            quality * RecommendationWeights.QUALITY +
            exploration * RecommendationWeights.EXPLORATION +
            popularity * RecommendationWeights.POPULARITY +
            context * RecommendationWeights.CONTEXT +
            franchise * RecommendationWeights.FRANCHISE +
            sourceSignal * RecommendationWeights.SOURCE_SIGNAL

    /** Strongest contributions, for the explanation line in the UI. */
    fun highlights(): List<Pair<String, Double>> = listOf(
        "Tür uyumu" to genre * RecommendationWeights.GENRE,
        "Anahtar kelime" to keywords * RecommendationWeights.KEYWORDS,
        "Oyuncu tercihi" to actor * RecommendationWeights.ACTOR,
        "Hikâye benzerliği" to story * RecommendationWeights.STORY,
        "Kalite" to quality * RecommendationWeights.QUALITY,
        "Yönetmen" to director * RecommendationWeights.DIRECTOR
    ).sortedByDescending { it.second }
}

object RecommendationScoring {
    fun bayesianRating(
        voteAverage: Double?,
        voteCount: Int?,
        prior: Double = 6.5,
        minVotes: Int = 300
    ): Double {
        val average = voteAverage ?: return 5.5
        val count = voteCount ?: return 5.5
        if (average <= 0.0) return 5.5
        if (count <= 0) return 5.5
        val credibility = min(1.0, count.toDouble() / minVotes)
        return credibility * average + (1 - credibility) * prior
    }

    fun billingWeight(order: Int?): Double {
        val index = order ?: return 0.3
        if (index < 0) return 0.3
        return when {
            index <= 2 -> 1.0
            index <= 5 -> 0.7
            index <= 9 -> 0.45
            else -> 0.3
        }
    }

    fun castHarmonyScore(pairScoresSum: Double): Double {
        val sum = max(0.0, pairScoresSum)
        return clamp01(0.5 + 0.5 * (1 - exp(-sum)))
    }

    /** Canonical `pairMatchScore`: sqrt(a*b), clamped to 0 for negatives. */
    fun pairMatchScore(aScore: Double, bScore: Double): Double {
        val a = max(0.0, aScore)
        val b = max(0.0, bScore)
        return sqrt(a * b)
    }

    fun clamp01(value: Double): Double = max(0.0, min(1.0, value))

    private val STOP_WORDS = setOf(
        "bir", "ve", "ile", "için", "olan", "olarak", "gibi", "kadar", "sonra", "önce", "daha",
        "çok", "en", "bu", "şu", "o", "de", "da", "ki", "ama", "fakat", "ancak", "veya", "ise",
        "her", "tüm", "biri", "the", "and", "with", "from", "this", "that", "for", "about",
        "after", "before", "into", "over", "their", "when", "which", "while", "where"
    )

    /** Same token extraction as `extractOverviewTokens` (letters/numbers, >=3 chars). */
    fun extractOverviewTokens(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
    }

    fun score(candidate: CandidateSignals, profile: TasteProfileV3, currentYear: Int = 2026): ScoreBreakdown {
        val genreIds = candidate.genreIds
        val cast = candidate.cast.take(8)
        val tokens = extractOverviewTokens(candidate.overview)

        val knownGenreScores = genreIds.mapNotNull { profile.genres[it] }
        val genreScore = if (knownGenreScores.isNotEmpty()) {
            clamp01(knownGenreScores.sumOf { (it + 1) / 2 } / knownGenreScores.size)
        } else {
            0.5
        }

        val mediaPart = when (candidate.mediaType) {
            "movie" -> profile.mediaPreferenceMovie
            "tv" -> profile.mediaPreferenceTv
            else -> 0.5
        }
        val mediaScore = clamp01(mediaPart)

        var keywordScore = 0.5
        if (tokens.isNotEmpty()) {
            val tokenScores = tokens.mapNotNull { profile.keywords[it] }
            if (tokenScores.isNotEmpty()) {
                keywordScore = clamp01(tokenScores.sumOf { (it + 1) / 2 } / tokenScores.size)
            }
        }

        var storyScore = 0.5
        if (tokens.isNotEmpty() && profile.lovedOverviewTokens.isNotEmpty()) {
            val matches = tokens.count { it in profile.lovedOverviewTokens }
            val ratio = matches.toDouble() / max(1, min(tokens.size, 12))
            storyScore = clamp01(0.3 + 0.7 * min(1.0, ratio * 2))
        }

        // LovedSim: compute multi-dimensional similarity against loved items.
        val lovedSimResult = LovedSimilarity.compute(candidate, profile.lovedItems)
        val lovedSimScore = lovedSimResult.score

        var actorScore = 0.5
        var genreActorScore = 0.5
        var unknownCount = 0
        if (cast.isNotEmpty()) {
            var aNum = 0.0
            var aDen = 0.0
            var gaNum = 0.0
            var gaDen = 0.0
            for ((index, person) in cast.withIndex()) {
                val weight = billingWeight(person.order ?: index)
                val known = profile.actors[person.id]
                if (known == null) unknownCount += 1
                val personal = known?.let { clamp01((it.personal + 1) / 2) } ?: 0.5
                aNum += personal * weight
                aDen += weight

                var genreBlend = personal
                if (known != null) {
                    val matchingGenre = genreIds.firstOrNull { known.genreScores.containsKey(it) }
                    if (matchingGenre != null) {
                        val genreScoreForActor = clamp01((known.genreScores.getValue(matchingGenre) + 1) / 2)
                        genreBlend = 0.6 * genreScoreForActor + 0.4 * personal
                    }
                }
                gaNum += genreBlend * weight
                gaDen += weight
            }
            if (aDen > 0) actorScore = clamp01(aNum / aDen)
            if (gaDen > 0) genreActorScore = clamp01(gaNum / gaDen)
        }

        var castHarmony = 0.5
        if (cast.size >= 2) {
            var pairSum = 0.0
            for (i in cast.indices) {
                val a = cast[i]
                val aTaste = profile.actors[a.id]?.personal ?: 0.0
                if (aTaste <= 0) continue
                for (j in i + 1 until cast.size) {
                    val b = cast[j]
                    val bTaste = profile.actors[b.id]?.personal ?: 0.0
                    if (bTaste <= 0) continue
                    var synergy = sqrt(aTaste * bTaste)
                    val minId = min(a.id, b.id)
                    val maxId = max(a.id, b.id)
                    if ("$minId:$maxId" in profile.coOccurredPairs) synergy *= 1.25
                    pairSum += synergy
                }
            }
            castHarmony = castHarmonyScore(pairSum)
        }

        val directorScore = candidate.directorId?.let { profile.directors[it] }
            ?.let { clamp01((it + 1) / 2) } ?: 0.5

        val qualityScore = clamp01(bayesianRating(candidate.voteAverage, candidate.voteCount) / 10)

        val isUnknownCast = cast.isNotEmpty() && unknownCount == cast.size
        val topGenreSet = profile.positiveGenreIds.take(4).toSet()
        val genreOverlap = if (genreIds.isEmpty()) {
            0.0
        } else {
            genreIds.count { it in topGenreSet }.toDouble() / genreIds.size
        }
        val explorationScore = if (isUnknownCast) {
            clamp01(0.7 + 0.3 * (1 - genreOverlap))
        } else {
            clamp01(0.5 + 0.5 * (1 - genreOverlap))
        }

        val popularityScore = clamp01(log10((candidate.popularity ?: 0.0) + 1) / 3.5)

        var contextScore = 0.5
        if (profile.mood.isNotBlank()) contextScore = 0.75
        val year = candidate.releaseDate?.take(4)?.toIntOrNull()
        if (year != null && year >= currentYear - 2) contextScore = clamp01(contextScore + 0.2)

        val franchiseScore =
            if (candidate.collectionId != null && candidate.collectionId in profile.lovedFranchiseIds) 1.0 else 0.5

        val sourceSignalScore = clamp01(min(1.0, candidate.poolSources / 2.0))

        return ScoreBreakdown(
            genre = genreScore,
            mediaType = mediaScore,
            keywords = keywordScore,
            story = storyScore,
            lovedSim = lovedSimScore,
            actor = actorScore,
            genreActor = genreActorScore,
            castHarmony = castHarmony,
            director = directorScore,
            quality = qualityScore,
            exploration = explorationScore,
            popularity = popularityScore,
            context = contextScore,
            franchise = franchiseScore,
            sourceSignal = sourceSignalScore
        )
    }

    /** Canonical `signalDecay`: 2^(-days/halfLife), clamped for future dates. */
    fun signalDecay(timestampMs: Long?, halfLifeDays: Int, nowMs: Long): Double {
        if (timestampMs == null) return 1.0
        if (timestampMs > nowMs) return 1.0
        val days = max(0.0, (nowMs - timestampMs) / 86_400_000.0)
        return Math.pow(2.0, -days / halfLifeDays)
    }

    /** Canonical `normalizeUserRating`. */
    fun normalizeUserRating(rating: Double): Double = when {
        rating < 1 -> -1.0
        rating > 10 -> 1.0
        rating < 5 -> (rating - 5) / 4
        else -> (rating - 5) / 5
    }

    fun actorFrequency(appearances: Int): Double {
        if (appearances <= 0) return 0.0
        return min(1.0, ln(1.0 + appearances) / ln(7.0))
    }
}
