package app.cinethos.mobile.domain.recommendation

/**
 * "Sana Özel" seçimi — ağdan bağımsız, saf katman.
 *
 * Kurallar web sürümüyle aynıdır:
 *  - tek bir hedef kota vardır (varsayılan 20),
 *  - tür filtresi verilmişse yalnızca o tür döner (Film seçiliyken dizi yok),
 *  - kütüphanedeki, gizlenen ve ilgilenilmeyen anahtarlar dışlanır,
 *  - önceki turda gösterilenler `seen` ile dışlanır, böylece "yenile" aynı
 *    sonuçları tekrar getirmez,
 *  - dizi adaylarının azlığı film kotasını düşürmez: kotalar tür bazında ayrı
 *    hesaplanır (film 20 + dizi 20 istenirse iki havuz birbirini tüketmez).
 */
data class RecommendedMedia(
    val candidate: CandidateSignals,
    val score: Double,
    val reasons: List<String>,
    val breakdown: ScoreBreakdown? = null
) {
    val matchPercent: Int get() = (score * 100).toInt().coerceIn(0, 100)
    val explanation: String get() = breakdown?.let { RecommendationExplainer.explain(it, candidate) } ?: reasons.joinToString(" · ")
}

object RecommendationSelector {

    private const val MAX_PER_YEAR = 5

    fun select(
        candidates: List<CandidateSignals>,
        taste: TasteProfileV3,
        excludedKeys: Set<String>,
        mediaType: String? = null,
        seen: Set<String> = emptySet(),
        limit: Int = 20,
        currentYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    ): List<RecommendedMedia> {
        if (limit <= 0 || candidates.isEmpty()) return emptyList()
        val excluded = excludedKeys.map { it.trim().lowercase() }.toSet()
        val seenKeys = seen.map { it.trim().lowercase() }.toSet()
        val visited = mutableSetOf<String>()

        val ranked = candidates.asSequence()
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
            .filter { mediaType == null || it.mediaType == mediaType }
            .filter { candidate ->
                val key = candidate.mediaKey.lowercase()
                val byId = "${candidate.mediaType}:${candidate.id}".lowercase()
                key !in excluded && byId !in excluded && key !in seenKeys && byId !in seenKeys
            }
            .filter { visited.add(it.mediaKey.lowercase()) }
            .map { candidate ->
                val breakdown = RecommendationScoring.score(candidate, taste, currentYear)
                RecommendedMedia(
                    candidate = candidate,
                    score = breakdown.total.coerceIn(0.0, 1.0),
                    reasons = breakdown.highlights().take(2).map { it.first },
                    breakdown = breakdown
                )
            }
            .sortedWith(
                compareByDescending<RecommendedMedia> { it.score }
                    .thenByDescending { it.candidate.popularity ?: 0.0 }
                    .thenBy { it.candidate.title.lowercase() }
            )
            .toList()

        // Keep the first recommendation page from collapsing into one release
        // year when the candidate pool contains equally relevant older titles.
        // This is a soft cap: if alternatives run out, remaining slots are filled.
        val selected = mutableListOf<RecommendedMedia>()
        val deferred = mutableListOf<RecommendedMedia>()
        val yearCounts = mutableMapOf<String, Int>()
        for (item in ranked) {
            val year = item.candidate.releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "unknown"
            if (year == "unknown" || (yearCounts[year] ?: 0) < MAX_PER_YEAR) {
                selected += item
                yearCounts[year] = (yearCounts[year] ?: 0) + 1
                if (selected.size == limit) return selected
            } else {
                deferred += item
            }
        }
        if (selected.size < limit) selected += deferred.take(limit - selected.size)
        return selected
    }
}
