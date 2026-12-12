package app.cinethos.mobile.domain.recommendation

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Port of `src/core/loved-similarity.ts` — brute-force path.
 *
 * Computes a multi-dimensional similarity between a candidate and the user's
 * loved items. Used by [RecommendationScoring.score] for the `lovedSim` part.
 */
object LovedSimilarity {

    data class LovedItemFeatures(
        val key: String,
        val id: Long,
        val mediaType: String,
        val title: String = "",
        val genreIds: List<Int> = emptyList(),
        val overviewTokens: Set<String> = emptySet(),
        val castIds: List<Long> = emptyList(),
        val directorIds: List<Long> = emptyList(),
        val collectionId: Long? = null,
        val year: Int? = null,
        val weight: Double = 1.0,
        val genreKeys: Set<String>? = null
    )

    data class LovedSimBreakdown(
        val matchedTitle: String,
        val matchedKey: String,
        val similarity: Double,
        val genreSim: Double,
        val storySim: Double,
        val castSim: Double,
        val atmosphereSim: Double,
        val eraSim: Double
    )

    data class LovedSimMatchResult(
        val score: Double,
        val breakdown: LovedSimBreakdown?
    )

    private val LOVED_SIM_WEIGHTS = object {
        val genre = 0.35
        val story = 0.25
        val cast = 0.15
        val atmosphere = 0.15
        val era = 0.10
    }

    private val CANONICAL_GENRE_FAMILIES: Map<Int, List<String>> = mapOf(
        878 to listOf("scifi"),
        14 to listOf("fantasy"),
        10765 to listOf("scifi", "fantasy"),
        28 to listOf("action"),
        12 to listOf("adventure"),
        10759 to listOf("action", "adventure"),
        10752 to listOf("war"),
        10768 to listOf("war")
    )

    fun canonicalGenreKeys(genreIds: List<Int>): Set<String> {
        val keys = mutableSetOf<String>()
        for (rawId in genreIds) {
            val families = CANONICAL_GENRE_FAMILIES[rawId]
            if (families != null) {
                for (family in families) keys.add("family:$family")
            } else {
                keys.add("id:$rawId")
            }
        }
        return keys
    }

    private fun clamp01(v: Double): Double = max(0.0, min(1.0, v))

    private fun calculateStorySim(tokens: List<String>, lovedTokens: Set<String>): Double {
        if (lovedTokens.isEmpty()) return 0.5
        if (tokens.isEmpty()) return 0.5
        val shared = tokens.count { it in lovedTokens }
        if (shared == 0) return 0.15
        val denominator = max(1, min(min(tokens.size, lovedTokens.size), 8))
        val ratio = shared.toDouble() / denominator
        return clamp01(0.25 + 0.75 * min(1.0, ratio))
    }

    private fun calculateCastSim(candCast: List<Long>, lovedCast: List<Long>): Double {
        if (candCast.isEmpty() || lovedCast.isEmpty()) return 0.5
        val lovedSet = lovedCast.toSet()
        val shared = candCast.count { it in lovedSet }
        if (shared >= 2) return 0.95
        if (shared == 1) return 0.80
        return 0.15
    }

    private fun calculateAtmosphereSim(
        candDirectors: List<Long>,
        lovedDirectors: List<Long>,
        candCollection: Long?,
        lovedCollection: Long?
    ): Double {
        if (candCollection != null && lovedCollection != null && candCollection == lovedCollection) {
            return 1.0
        }
        if (candDirectors.isNotEmpty() && lovedDirectors.isNotEmpty()) {
            val lovedSet = lovedDirectors.toSet()
            if (candDirectors.any { it in lovedSet }) return 0.95
            return 0.35
        }
        return 0.5
    }

    private fun calculateEraSim(candYear: Int?, lovedYear: Int?): Double {
        if (candYear == null || lovedYear == null) return 0.5
        val delta = kotlin.math.abs(candYear - lovedYear)
        return clamp01(max(0.0, 1.0 - delta / 25.0))
    }

    private data class PreparedCandidate(
        val genreKeys: Set<String>,
        val castIds: List<Long>,
        val directorIds: List<Long>,
        val tokenArr: List<String>,
        val tokenSet: Set<String>,
        val collectionId: Long?,
        val year: Int?
    )

    private data class PreparedLovedItem(
        val feature: LovedItemFeatures,
        val genreKeys: Set<String>,
        val castIds: List<Long>,
        val castSet: Set<Long>,
        val directorIds: List<Long>,
        val directorSet: Set<Long>,
        val tokenSet: Set<String>,
        val collectionId: Long?,
        val year: Int?,
        val weight: Double
    )

    private fun prepareCandidate(
        candidate: CandidateSignals,
        tokens: List<String>
    ): PreparedCandidate {
        val genreKeys = canonicalGenreKeys(candidate.genreIds)
        val castIds = candidate.cast.map { it.id }.take(10)
        val directorIds = candidate.directorId?.let { listOf(it) } ?: emptyList()
        val tokenArr = if (tokens.isNotEmpty()) tokens else
            candidate.overview.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotBlank() }
        return PreparedCandidate(
            genreKeys = genreKeys,
            castIds = castIds,
            directorIds = directorIds,
            tokenArr = tokenArr,
            tokenSet = tokenArr.toSet(),
            collectionId = candidate.collectionId,
            year = candidate.releaseDate?.take(4)?.toIntOrNull()
        )
    }

    private fun prepareLovedItem(feature: LovedItemFeatures): PreparedLovedItem {
        val genreKeys = feature.genreKeys ?: canonicalGenreKeys(feature.genreIds)
        val rawWeight = feature.weight
        val weight = if (rawWeight.isFinite() && rawWeight > 0) min(1.0, rawWeight) else 1.0
        return PreparedLovedItem(
            feature = feature,
            genreKeys = genreKeys,
            castIds = feature.castIds,
            castSet = feature.castIds.toSet(),
            directorIds = feature.directorIds,
            directorSet = feature.directorIds.toSet(),
            tokenSet = feature.overviewTokens,
            collectionId = feature.collectionId,
            year = feature.year,
            weight = weight
        )
    }

    private fun scorePreparedPair(
        cand: PreparedCandidate,
        loved: PreparedLovedItem
    ): Pair<Double, LovedSimBreakdown> {
        val genreSim = if (cand.genreKeys.isEmpty() || loved.genreKeys.isEmpty()) 0.5
        else {
            val shared = cand.genreKeys.count { it in loved.genreKeys }
            if (shared == 0) 0.05
            else clamp01((2.0 * shared) / (cand.genreKeys.size + loved.genreKeys.size))
        }
        val storySim = calculateStorySim(cand.tokenArr, loved.tokenSet)
        val castSim = calculateCastSim(cand.castIds, loved.castIds)
        val atmosphereSim = calculateAtmosphereSim(cand.directorIds, loved.directorIds, cand.collectionId, loved.collectionId)
        val eraSim = calculateEraSim(cand.year, loved.year)

        val similarity = clamp01(
            LOVED_SIM_WEIGHTS.genre * genreSim +
                LOVED_SIM_WEIGHTS.story * storySim +
                LOVED_SIM_WEIGHTS.cast * castSim +
                LOVED_SIM_WEIGHTS.atmosphere * atmosphereSim +
                LOVED_SIM_WEIGHTS.era * eraSim
        )
        val rounded = kotlin.math.round(similarity * 1000) / 1000.0

        val breakdown = LovedSimBreakdown(
            matchedTitle = loved.feature.title,
            matchedKey = loved.feature.key,
            similarity = rounded,
            genreSim = kotlin.math.round(genreSim * 1000) / 1000.0,
            storySim = kotlin.math.round(storySim * 1000) / 1000.0,
            castSim = kotlin.math.round(castSim * 1000) / 1000.0,
            atmosphereSim = kotlin.math.round(atmosphereSim * 1000) / 1000.0,
            eraSim = kotlin.math.round(eraSim * 1000) / 1000.0
        )
        return Pair(rounded, breakdown)
    }

    fun compute(
        candidate: CandidateSignals,
        lovedItems: List<LovedItemFeatures>,
        precomputedTokens: List<String> = emptyList()
    ): LovedSimMatchResult {
        if (lovedItems.isEmpty()) return LovedSimMatchResult(0.5, null)

        val cand = prepareCandidate(candidate, precomputedTokens)
        val tokens = if (precomputedTokens.isNotEmpty()) precomputedTokens else cand.tokenArr

        val scored = lovedItems.map { feature ->
            val prepared = prepareLovedItem(feature)
            val (similarity, breakdown) = scorePreparedPair(cand, prepared)
            Triple(similarity, prepared.weight, breakdown)
        }

        // finalize
        var bestEntry = scored.first()
        for (entry in scored) {
            val candContrib = entry.first * entry.second
            val bestContrib = bestEntry.first * bestEntry.second
            if (candContrib > bestContrib || (candContrib == bestContrib && entry.first > bestEntry.first)) {
                bestEntry = entry
            }
        }
        val bestMatch = bestEntry.third

        val top3 = scored.sortedByDescending { it.first }.take(3)
        val top3Weight = top3.sumOf { it.second }
        val top3Avg = if (top3Weight > 0)
            top3.sumOf { it.first * it.second } / top3Weight
        else
            top3.map { it.first }.average()

        val finalScore = if (lovedItems.size >= 2)
            clamp01(0.80 * bestMatch.similarity + 0.20 * top3Avg)
        else
            bestMatch.similarity

        return LovedSimMatchResult(clamp01(finalScore), bestMatch)
    }
}
