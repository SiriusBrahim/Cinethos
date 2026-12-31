package app.cinethos.mobile.domain.model

import app.cinethos.mobile.core.network.CatalogError

data class MediaSummary(
    val id: Long,
    val mediaType: String,
    val title: String,
    val year: Int?,
    val overview: String,
    val posterUrl: String?,
    val voteAverage: Double?,
    val voteCount: Int?,
    val popularity: Double?,
    val genreIds: List<Int>,
    val releaseDate: String?
)

data class CastMember(
    val id: Long,
    val name: String,
    val character: String?
)

data class CrewMember(
    val id: Long,
    val name: String,
    val job: String?
)

/** Dizi sezon özeti (TMDB detay yanıtındaki `seasons` listesi). */
data class MediaSeason(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int?,
    val airDate: String?,
    val posterUrl: String?,
    val overview: String
)

/** Tek bölüm (TMDB `tv/{id}/season/{n}` yanıtı). */
data class SeasonEpisode(
    val id: Long,
    val episodeNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val stillUrl: String?,
    val runtimeMinutes: Int?,
    val voteAverage: Double?
)

/** Sezon detayı ve bölüm listesi. */
data class MediaSeasonDetails(
    val id: Long,
    val name: String,
    val seasonNumber: Int,
    val overview: String,
    val airDate: String?,
    val posterUrl: String?,
    val episodes: List<SeasonEpisode>
)

data class MediaDetails(
    val id: Long,
    val mediaType: String,
    val title: String,
    val year: Int?,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val voteAverage: Double?,
    val voteCount: Int?,
    val popularity: Double?,
    val genres: List<String>,
    val runtimeMinutes: Int?,
    val seasonCount: Int?,
    /** `number_of_episodes`; yalnız dizi detay yanıtında bulunur, yoksa null. */
    val numberOfEpisodes: Int? = null,
    val collectionId: Long?,
    val cast: List<CastMember>,
    val crew: List<CrewMember> = emptyList(),
    val similar: List<MediaSummary>,
    /** TMDB `recommendations` listesi; `similar` listesinden ayrıdır. */
    val recommended: List<MediaSummary> = emptyList(),
    /** TMDB'nin sağladığı ek künye alanları; yoksa null/boş kalır. */
    val originalTitle: String? = null,
    val tagline: String? = null,
    val status: String? = null,
    val countries: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val productionCompanies: List<String> = emptyList(),
    val createdBy: List<String> = emptyList(),
    val firstAirDate: String? = null,
    val lastAirDate: String? = null,
    val seasons: List<MediaSeason> = emptyList()
) {
    /** Yönetmen(ler); TMDB `crew` içinde `job == "Director"` olanlar. */
    val directors: List<CrewMember>
        get() = crew.filter { it.job.equals("Director", ignoreCase = true) }
}

data class CatalogPage(
    val items: List<MediaSummary>,
    val page: Int,
    val totalPages: Int,
    val totalResults: Int,
    val fromCache: Boolean = false,
    val staleReason: CatalogError? = null
)

/** UI-facing recommendation row; `reasons` explains the strongest contributions. */
data class Recommendation(
    val media: MediaSummary,
    val score: Double,
    val reasons: List<String>
)
