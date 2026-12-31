package app.cinethos.mobile.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbMediaDto(
    val id: Long = 0,
    val title: String? = null,
    val name: String? = null,
    @SerialName("media_type") val mediaType: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val popularity: Double? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList()
)

@Serializable
data class TmdbPageDto(
    val page: Int = 1,
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0,
    val results: List<TmdbMediaDto> = emptyList()
)

@Serializable
data class TmdbGenreDto(val id: Int = 0, val name: String = "")

@Serializable
data class TmdbCastDto(
    val id: Long = 0,
    val name: String = "",
    val character: String? = null,
    val order: Int? = null
)

@Serializable
data class TmdbCrewDto(
    val id: Long = 0,
    val name: String = "",
    val job: String? = null
)

@Serializable
data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@Serializable
data class TmdbCollectionDto(val id: Long? = null, val name: String? = null)

@Serializable
data class TmdbCompanyDto(
    val id: Long = 0,
    val name: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("origin_country") val originCountry: String? = null
)

@Serializable
data class TmdbCountryDto(
    @SerialName("iso_3166_1") val isoCode: String = "",
    val name: String = ""
)

@Serializable
data class TmdbLanguageDto(
    @SerialName("iso_639_1") val isoCode: String = "",
    @SerialName("english_name") val englishName: String? = null,
    val name: String = ""
)

@Serializable
data class TmdbCreatorDto(
    val id: Long = 0,
    val name: String = ""
)

@Serializable
data class TmdbSeasonDto(
    val id: Long = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("episode_count") val episodeCount: Int? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null
)

@Serializable
data class TmdbDetailsDto(
    val id: Long = 0,
    val title: String? = null,
    val name: String? = null,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    val overview: String? = null,
    val tagline: String? = null,
    val status: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val popularity: Double? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    val runtime: Int? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerialName("belongs_to_collection") val belongsToCollection: TmdbCollectionDto? = null,
    @SerialName("production_companies") val productionCompanies: List<TmdbCompanyDto> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<TmdbCountryDto> = emptyList(),
    @SerialName("spoken_languages") val spokenLanguages: List<TmdbLanguageDto> = emptyList(),
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    @SerialName("created_by") val createdBy: List<TmdbCreatorDto> = emptyList(),
    val seasons: List<TmdbSeasonDto> = emptyList(),
    val credits: TmdbCreditsDto? = null,
    val similar: TmdbPageDto? = null,
    val recommendations: TmdbPageDto? = null
)

@Serializable
data class TmdbEpisodeDto(
    val id: Long = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("still_path") val stillPath: String? = null,
    val runtime: Int? = null,
    @SerialName("vote_average") val voteAverage: Double? = null
)

@Serializable
data class TmdbSeasonDetailsDto(
    val id: Long = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val episodes: List<TmdbEpisodeDto> = emptyList()
)
