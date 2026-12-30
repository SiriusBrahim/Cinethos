package app.cinethos.mobile.domain.recommendation

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.min

/**
 * Offline quality metrics for the recommendation selector.
 *
 * All metrics are deterministic functions of the ranked candidates and a
 * caller-supplied relevance set. They measure regression on a known fixture,
 * not real-user quality; no claim about production users is implied.
 */
data class RecommendationQualityMetrics(
    val k: Int,
    val precisionAtK: Double,
    val recallAtK: Double,
    val ndcgAtK: Double,
    val coverage: Double,
    val genreDiversity: Double,
    val mediaBalance: Double,
    val uniqueRatio: Double
)

object RecommendationMetrics {

    /**
     * Binary-relevance NDCG@K, Precision@K and Recall@K. Coverage is the share
     * of the supplied catalog that appears in the top K. Genre diversity uses
     * the Gini-Simpson index over candidate genre ids; media balance is
     * `1 - |movieShare - tvShare|` (1 = even split, 0 = one type only).
     */
    fun evaluate(
        ranked: List<CandidateSignals>,
        relevantKeys: Set<String>,
        catalogKeys: Set<String>,
        k: Int = 10
    ): RecommendationQualityMetrics {
        val safeK = k.coerceAtLeast(1)
        val top = ranked.take(safeK)
        val normalizedRelevant = relevantKeys.map { it.trim().lowercase() }.toSet()
        val normalizedCatalog = catalogKeys.map { it.trim().lowercase() }.toSet()

        var hits = 0
        var dcg = 0.0
        top.forEachIndexed { index, candidate ->
            val relevant = candidate.mediaKey.lowercase() in normalizedRelevant
            if (relevant) {
                hits += 1
                dcg += 1.0 / log2(index + 2.0)
            }
        }
        val idealHits = min(normalizedRelevant.size, safeK)
        var idcg = 0.0
        for (i in 0 until idealHits) idcg += 1.0 / log2(i + 2.0)

        val precision = hits.toDouble() / safeK
        val recall = if (normalizedRelevant.isEmpty()) 0.0 else hits.toDouble() / normalizedRelevant.size
        val ndcg = if (idcg > 0.0) dcg / idcg else 0.0

        val topKeys = top.map { it.mediaKey.lowercase() }
        val distinctKeys = topKeys.toSet()
        val coverage = if (normalizedCatalog.isEmpty()) 0.0 else distinctKeys.count { it in normalizedCatalog }.toDouble() / normalizedCatalog.size
        val uniqueRatio = if (top.isEmpty()) 0.0 else distinctKeys.size.toDouble() / top.size

        val genreCounts = mutableMapOf<Int, Int>()
        var genreTotal = 0
        top.forEach { candidate ->
            candidate.genreIds.distinct().forEach { genre ->
                genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
                genreTotal += 1
            }
        }
        val genreDiversity = if (genreTotal == 0) 0.0 else {
            val sumSquares = genreCounts.values.sumOf { count ->
                val share = count.toDouble() / genreTotal
                share * share
            }
            (1.0 - sumSquares).coerceIn(0.0, 1.0)
        }

        val mediaBalance = if (top.isEmpty()) 0.0 else {
            val movieShare = top.count { it.mediaType == "movie" }.toDouble() / top.size
            val tvShare = top.count { it.mediaType == "tv" }.toDouble() / top.size
            (1.0 - abs(movieShare - tvShare)).coerceIn(0.0, 1.0)
        }

        return RecommendationQualityMetrics(
            k = safeK,
            precisionAtK = precision,
            recallAtK = recall,
            ndcgAtK = ndcg,
            coverage = coverage,
            genreDiversity = genreDiversity,
            mediaBalance = mediaBalance,
            uniqueRatio = uniqueRatio
        )
    }

    /** Normalized Shannon entropy helper for exploratory diversity analysis. */
    fun normalizedGenreEntropy(ranked: List<CandidateSignals>): Double {
        val counts = mutableMapOf<Int, Int>()
        var total = 0
        ranked.forEach { candidate ->
            candidate.genreIds.distinct().forEach { genre ->
                counts[genre] = (counts[genre] ?: 0) + 1
                total += 1
            }
        }
        if (total == 0 || counts.size <= 1) return 0.0
        var entropy = 0.0
        for (count in counts.values) {
            val p = count.toDouble() / total
            if (p > 0.0) entropy -= p * ln(p)
        }
        val maxEntropy = ln(counts.size.toDouble())
        return if (maxEntropy > 0.0) (entropy / maxEntropy).coerceIn(0.0, 1.0) else 0.0
    }

    /**
     * Returns the arithmetic mean of per-profile metrics (and the minimum K).
     * `coverage` here is mean per-profile catalog coverage, not union coverage
     * across profiles; the latter requires the original recommendation key sets.
     */
    fun aggregate(results: List<RecommendationQualityMetrics>): RecommendationQualityMetrics {
        if (results.isEmpty()) {
            return RecommendationQualityMetrics(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }
        fun avg(selector: (RecommendationQualityMetrics) -> Double): Double =
            results.sumOf(selector) / results.size
        return RecommendationQualityMetrics(
            k = results.minOf { it.k },
            precisionAtK = avg { it.precisionAtK },
            recallAtK = avg { it.recallAtK },
            ndcgAtK = avg { it.ndcgAtK },
            coverage = avg { it.coverage },
            genreDiversity = avg { it.genreDiversity },
            mediaBalance = avg { it.mediaBalance },
            uniqueRatio = avg { it.uniqueRatio }
        )
    }
}
