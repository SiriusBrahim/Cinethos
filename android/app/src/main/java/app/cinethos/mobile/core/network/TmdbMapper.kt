package app.cinethos.mobile.core.network

import app.cinethos.mobile.domain.model.CastMember
import app.cinethos.mobile.domain.model.CrewMember
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSummary

/** Maps TMDB DTOs to the stable domain contract consumed by the UI. */
class TmdbMapper(private val config: TmdbConfig) {

    fun page(dto: TmdbPageDto, fallbackMediaType: String? = null): CatalogPage = CatalogPage(
        items = dto.results.mapNotNull { summary(it, fallbackMediaType) },
        page = dto.page,
        totalPages = dto.totalPages.coerceAtLeast(1),
        totalResults = dto.totalResults
    )

    fun summary(dto: TmdbMediaDto, fallbackMediaType: String? = null): MediaSummary? {
        val mediaType = dto.mediaType ?: fallbackMediaType ?: return null
        if (mediaType != "movie" && mediaType != "tv") return null
        if (dto.id <= 0) return null
        val date = dto.releaseDate ?: dto.firstAirDate
        return MediaSummary(
            id = dto.id,
            mediaType = mediaType,
            title = (dto.title ?: dto.name).orEmpty().ifBlank { "Başlık yok" },
            year = date?.take(4)?.toIntOrNull(),
            overview = dto.overview.orEmpty(),
            posterUrl = config.posterUrl(dto.posterPath),
            voteAverage = dto.voteAverage,
            voteCount = dto.voteCount,
            popularity = dto.popularity,
            genreIds = dto.genreIds,
            releaseDate = date
        )
    }

    fun details(dto: TmdbDetailsDto, mediaType: String): MediaDetails {
        val date = dto.releaseDate ?: dto.firstAirDate
        return MediaDetails(
            id = dto.id,
            mediaType = mediaType,
            title = (dto.title ?: dto.name).orEmpty().ifBlank { "Başlık yok" },
            year = date?.take(4)?.toIntOrNull(),
            overview = dto.overview.orEmpty(),
            posterUrl = config.posterUrl(dto.posterPath),
            backdropUrl = config.posterUrl(dto.backdropPath, size = "w780"),
            voteAverage = dto.voteAverage,
            voteCount = dto.voteCount,
            popularity = dto.popularity,
            genres = dto.genres.map { it.name }.filter { it.isNotBlank() },
            runtimeMinutes = dto.runtime,
            seasonCount = dto.numberOfSeasons,
            numberOfEpisodes = dto.numberOfEpisodes?.takeIf { it > 0 },
            collectionId = dto.belongsToCollection?.id,
            cast = dto.credits?.cast.orEmpty().take(10).map {
                CastMember(id = it.id, name = it.name, character = it.character)
            },
            crew = dto.credits?.crew.orEmpty().take(15).map {
                CrewMember(id = it.id, name = it.name, job = it.job)
            },
            similar = dto.similar?.results.orEmpty()
                .mapNotNull { summary(it, mediaType) },
            recommended = dto.recommendations?.results.orEmpty()
                .mapNotNull { summary(it, mediaType) }
        )
    }
}
