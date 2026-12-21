package app.cinethos.mobile.domain.usecase

import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.domain.recommendation.CandidateSignals
import app.cinethos.mobile.domain.recommendation.RecommendationScoring
import app.cinethos.mobile.domain.recommendation.TasteProfileBuilder
import java.util.Calendar
import java.util.TimeZone

data class ScoredCandidate(
    val candidate: CandidateSignals,
    val score: Double,
    val reasons: List<String>
)

/**
 * Local, offline recommendation pass for one profile.
 *
 * Hidden/disliked semantics (canonical): a media key that the profile hid,
 * disliked, tombstoned, or saved with status `disliked` is never recommended,
 * and it never contributes to that profile's taste profile. Items are read with
 * an explicit `profileId` filter, so one profile's library cannot influence
 * another's suggestions.
 */
class LocalRecommendationUseCase(
    private val dao: CinethosDao,
    private val clock: () -> Long = System::currentTimeMillis
) {
    suspend fun recommend(
        profileId: String,
        candidates: List<CandidateSignals>,
        limit: Int = 20
    ): List<ScoredCandidate> {
        if (candidates.isEmpty()) return emptyList()
        val profile = dao.getProfile(profileId) ?: return emptyList()
        val items = dao.getSavedItems(profileId)
        val tombstones = dao.getTombstones(profileId).map { it.mediaKey }.toSet()
        val preferences = TasteProfileBuilder.preferencesFromJson(profile.preferencesJson)

        // Anything already in the library (any status) is not a new suggestion;
        // hidden/disliked/tombstoned keys are excluded as well.
        val excluded = buildSet {
            addAll(preferences.hidden)
            addAll(preferences.disliked)
            addAll(tombstones)
            items.forEach { add("${it.mediaType}:${it.mediaId}") }
        }

        val taste = TasteProfileBuilder.build(items, preferences, clock())
        val currentYear = Calendar.getInstance(TimeZone.getTimeZone("UTC")).get(Calendar.YEAR)

        return candidates.asSequence()
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
            .filter { it.mediaKey !in excluded }
            .map { candidate ->
                val breakdown = RecommendationScoring.score(candidate, taste, currentYear)
                ScoredCandidate(
                    candidate = candidate,
                    score = breakdown.total,
                    reasons = breakdown.highlights().take(2).map { it.first }
                )
            }
            .sortedWith(compareByDescending<ScoredCandidate> { it.score }.thenBy { it.candidate.title })
            .take(limit)
            .toList()
    }
}
