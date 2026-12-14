package app.cinethos.mobile.domain.recommendation

/**
 * Generates a human-readable explanation for a recommendation based on its
 * [ScoreBreakdown]. Highlights the strongest contributing factors.
 */
object RecommendationExplainer {

    /**
     * Returns a short explanation string for a scored candidate.
     */
    fun explain(breakdown: ScoreBreakdown, candidate: CandidateSignals): String {
        val highlights = breakdown.highlights()
            .filter { it.second > 0.01 }
            .take(3)
        if (highlights.isEmpty()) return "Genel öneri"
        return highlights.joinToString(" · ") { (label, _) -> label }
    }

    /**
     * Returns a detailed breakdown for debugging/display.
     */
    fun detailedBreakdown(breakdown: ScoreBreakdown): Map<String, Double> = mapOf(
        "Tür uyumu" to breakdown.genre * RecommendationWeights.GENRE,
        "Medya türü" to breakdown.mediaType * RecommendationWeights.MEDIA_TYPE,
        "Anahtar kelime" to breakdown.keywords * RecommendationWeights.KEYWORDS,
        "Hikâye" to breakdown.story * RecommendationWeights.STORY,
        "Sevilen benzerliği" to breakdown.lovedSim * RecommendationWeights.LOVED_SIM,
        "Oyuncu tercihi" to breakdown.actor * RecommendationWeights.ACTOR,
        "Tür+Oyuncu" to breakdown.genreActor * RecommendationWeights.GENRE_ACTOR,
        "Oyuncu uyumu" to breakdown.castHarmony * RecommendationWeights.CAST_HARMONY,
        "Yönetmen" to breakdown.director * RecommendationWeights.DIRECTOR,
        "Kalite" to breakdown.quality * RecommendationWeights.QUALITY,
        "Keşif" to breakdown.exploration * RecommendationWeights.EXPLORATION,
        "Popülerlik" to breakdown.popularity * RecommendationWeights.POPULARITY,
        "Bağlam" to breakdown.context * RecommendationWeights.CONTEXT,
        "Franchise" to breakdown.franchise * RecommendationWeights.FRANCHISE,
        "Kaynak" to breakdown.sourceSignal * RecommendationWeights.SOURCE_SIGNAL
    )
}
