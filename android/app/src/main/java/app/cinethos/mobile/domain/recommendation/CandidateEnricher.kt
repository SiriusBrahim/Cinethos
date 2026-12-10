package app.cinethos.mobile.domain.recommendation

import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSummary

/**
 * Enriches a [CandidateSignals] with data from [MediaDetails].
 *
 * TMDB discover/trending responses only carry summary fields (no cast,
 * keywords, collection, runtime). This enricher fills those gaps so the
 * scoring engine (actor, genreActor, castHarmony, director, franchise,
 * lovedSim) has real data instead of empty lists.
 */
object CandidateEnricher {

    /**
     * Enrich a [CandidateSignals] built from a [MediaSummary] using the
     * corresponding [MediaDetails]. Fields not present in details keep their
     * existing (possibly empty) values.
     */
    fun enrich(signals: CandidateSignals, details: MediaDetails): CandidateSignals {
        val cast = details.cast.map { CastSignal(id = it.id, order = null) }
        val directorId = signals.directorId  // keep if already set
        val collectionId = details.collectionId ?: signals.collectionId
        val runtimeMinutes = details.runtimeMinutes ?: signals.runtimeMinutes
        val originalLanguage = signals.originalLanguage  // not in MediaDetails
        return signals.copy(
            cast = if (cast.isNotEmpty()) cast else signals.cast,
            directorId = directorId,
            collectionId = collectionId,
            runtimeMinutes = runtimeMinutes,
            originalLanguage = originalLanguage
        )
    }

    /**
     * Build a fully enriched [CandidateSignals] from a [MediaSummary] and
     * its [MediaDetails].
     */
    fun fromSummaryAndDetails(summary: MediaSummary, details: MediaDetails): CandidateSignals {
        val cast = details.cast.map { CastSignal(id = it.id, order = null) }
        val directorId = details.cast.firstOrNull()?.id  // placeholder; real director from credits
        return CandidateSignals(
            id = summary.id,
            mediaType = summary.mediaType,
            title = summary.title,
            overview = summary.overview,
            genreIds = summary.genreIds,
            cast = cast,
            directorId = null,  // would need crew data; MediaDetails doesn't carry it
            voteAverage = summary.voteAverage,
            voteCount = summary.voteCount,
            popularity = summary.popularity,
            releaseDate = summary.releaseDate,
            collectionId = details.collectionId,
            runtimeMinutes = details.runtimeMinutes,
            posterUrl = summary.posterUrl
        )
    }
}
