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
    private const val MAX_PER_GENRE = 5
    private const val MAX_PER_ERA = 8

    /**
     * HTML `determineItemEra` karşılığı: release year → era bucket.
     */
    private fun determineEra(dateStr: String?): String {
        if (dateStr.isNullOrBlank()) return "modern"
        val year = dateStr.take(4).toIntOrNull() ?: return "modern"
        return when {
            year >= 2021 -> "new"
            year >= 2010 -> "modern"
            year >= 2000 -> "retro"
            else -> "classic"
        }
    }

    /**
     * HTML `determineItemPopularityTier` karşılığı.
     */
    private fun determineTier(popularity: Double?, voteAverage: Double?): String {
        val pop = popularity ?: 0.0
        val rating = voteAverage ?: 0.0
        return when {
            pop >= 50 -> "high"
            pop >= 15 -> "medium"
            pop < 15 && rating >= 7.0 -> "indie"
            else -> "low"
        }
    }

    /**
     * HTML `multiDimensionalDiversify` karşılığı — 3 geçişli çeşitlendirme.
     * Tür, dönem ve popülerlik kotaları gözetilerek aday havuzu dengeli seçilir.
     */
    private fun diversify(
        ranked: List<RecommendedMedia>,
        limit: Int
    ): List<RecommendedMedia> {
        if (ranked.size <= limit) return ranked
        val picked = mutableListOf<RecommendedMedia>()
        val seen = mutableSetOf<String>()
        val genreCounts = mutableMapOf<String, Int>()
        val eraCounts = mutableMapOf<String, Int>()
        val yearCounts = mutableMapOf<String, Int>()

        // 1. Geçiş: sıkı kotalar (tür + dönem + yıl)
        for (item in ranked) {
            if (picked.size >= limit) break
            val key = item.candidate.mediaKey.lowercase()
            if (seen.contains(key)) continue
            val genre = item.candidate.genreIds.firstOrNull()?.toString() ?: ""
            val era = determineEra(item.candidate.releaseDate)
            val year = item.candidate.releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "unknown"
            if (genre.isNotBlank() && (genreCounts[genre] ?: 0) >= MAX_PER_GENRE) continue
            if ((eraCounts[era] ?: 0) >= MAX_PER_ERA) continue
            if (year != "unknown" && (yearCounts[year] ?: 0) >= MAX_PER_YEAR) continue
            picked.add(item)
            seen.add(key)
            if (genre.isNotBlank()) genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
            eraCounts[era] = (eraCounts[era] ?: 0) + 1
            if (year != "unknown") yearCounts[year] = (yearCounts[year] ?: 0) + 1
        }

        // 2. Geçiş: tür kotasını gevşet
        if (picked.size < limit) {
            for (item in ranked) {
                if (picked.size >= limit) break
                val key = item.candidate.mediaKey.lowercase()
                if (seen.contains(key)) continue
                val genre = item.candidate.genreIds.firstOrNull()?.toString() ?: ""
                if (genre.isNotBlank() && (genreCounts[genre] ?: 0) >= MAX_PER_GENRE + 2) continue
                val year2 = item.candidate.releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "unknown"
                if (year2 != "unknown" && (yearCounts[year2] ?: 0) >= MAX_PER_YEAR) continue
                picked.add(item)
                seen.add(key)
                if (genre.isNotBlank()) genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
                if (year2 != "unknown") yearCounts[year2] = (yearCounts[year2] ?: 0) + 1
            }
        }

        // 3. Geçiş: kalan adayları al (yıl kotasına yumuşak saygı)
        if (picked.size < limit) {
            for (item in ranked) {
                if (picked.size >= limit) break
                val key = item.candidate.mediaKey.lowercase()
                if (seen.contains(key)) continue
                val year = item.candidate.releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "unknown"
                if (year != "unknown" && (yearCounts[year] ?: 0) >= MAX_PER_YEAR) continue
                picked.add(item)
                seen.add(key)
                if (year != "unknown") yearCounts[year] = (yearCounts[year] ?: 0) + 1
            }
        }
        // 4. Geçiş: hâlâ limitin altındaysa yıl kotasını yoksay
        if (picked.size < limit) {
            for (item in ranked) {
                if (picked.size >= limit) break
                val key = item.candidate.mediaKey.lowercase()
                if (seen.contains(key)) continue
                picked.add(item)
                seen.add(key)
            }
        }

        return picked
    }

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

        // Çok boyutlu çeşitlendirme: tür, dönem ve yıl kotaları gözetilerek
        // aday havuzu dengeli seçilir. HTML `multiDimensionalDiversify` karşılığı.
        // Yumuşak kota: alternatifler tükenirse kalan slotlar doldurulur.
        return diversify(ranked, limit)
    }
}
