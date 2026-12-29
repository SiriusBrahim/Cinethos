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
    val recommended: List<MediaSummary> = emptyList()
)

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
