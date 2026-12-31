package app.cinethos.mobile.core.network

import app.cinethos.mobile.domain.model.CastMember
import app.cinethos.mobile.domain.model.CrewMember
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSeason
import app.cinethos.mobile.domain.model.MediaSeasonDetails
import app.cinethos.mobile.domain.model.MediaSummary
import app.cinethos.mobile.domain.model.SeasonEpisode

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
        // Directors stay in the crew list so the UI never loses them when the
        // crew is capped; other crew follow.
        val crew = dto.credits?.crew.orEmpty()
            .sortedBy { if (it.job.equals("Director", ignoreCase = true)) 0 else 1 }
            .distinctBy { "${it.id}:${it.job}" }
            .take(20)
            .map { CrewMember(id = it.id, name = it.name, job = it.job) }
        val countries = dto.productionCountries
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { dto.originCountry.map { it.trim() }.filter { it.isNotEmpty() } }
        val languages = dto.spokenLanguages
            .map { it.name.trim().ifEmpty { it.englishName.orEmpty().trim() }.ifEmpty { it.isoCode.trim() } }
            .filter { it.isNotEmpty() }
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
            crew = crew,
            similar = dto.similar?.results.orEmpty()
                .mapNotNull { summary(it, mediaType) },
            recommended = dto.recommendations?.results.orEmpty()
                .mapNotNull { summary(it, mediaType) },
            originalTitle = (dto.originalTitle ?: dto.originalName)?.trim()?.ifEmpty { null },
            tagline = dto.tagline?.trim()?.ifEmpty { null },
            status = dto.status?.trim()?.ifEmpty { null },
            countries = countries,
            languages = languages,
            productionCompanies = dto.productionCompanies
                .map { it.name.trim() }
                .filter { it.isNotEmpty() },
            createdBy = dto.createdBy.map { it.name.trim() }.filter { it.isNotEmpty() },
            firstAirDate = date?.trim()?.ifEmpty { null },
            lastAirDate = dto.lastAirDate?.trim()?.ifEmpty { null },
            seasons = dto.seasons
                .filter { it.seasonNumber >= 0 }
                .map {
                    MediaSeason(
                        seasonNumber = it.seasonNumber,
                        name = it.name.trim().ifEmpty { "${it.seasonNumber}. Sezon" },
                        episodeCount = it.episodeCount?.takeIf { count -> count > 0 },
                        airDate = it.airDate?.trim()?.ifEmpty { null },
                        posterUrl = config.posterUrl(it.posterPath, size = "w342"),
                        overview = it.overview.orEmpty()
                    )
                }
        )
    }

    fun season(dto: TmdbSeasonDetailsDto, tvId: Long): MediaSeasonDetails = MediaSeasonDetails(
        id = if (dto.id > 0) dto.id else tvId,
        name = dto.name.trim().ifEmpty { "${dto.seasonNumber}. Sezon" },
        seasonNumber = dto.seasonNumber,
        overview = dto.overview.orEmpty(),
        airDate = dto.airDate?.trim()?.ifEmpty { null },
        posterUrl = config.posterUrl(dto.posterPath, size = "w342"),
        episodes = dto.episodes
            .filter { it.episodeNumber > 0 }
            .sortedBy { it.episodeNumber }
            .map {
                SeasonEpisode(
                    id = it.id,
                    episodeNumber = it.episodeNumber,
                    name = it.name.trim().ifEmpty { "Bölüm ${it.episodeNumber}" },
                    overview = it.overview.orEmpty(),
                    airDate = it.airDate?.trim()?.ifEmpty { null },
                    stillUrl = config.posterUrl(it.stillPath, size = "w300"),
                    runtimeMinutes = it.runtime?.takeIf { minutes -> minutes > 0 },
                    voteAverage = it.voteAverage?.takeIf { score -> score > 0 }
                )
            }
    )
}
