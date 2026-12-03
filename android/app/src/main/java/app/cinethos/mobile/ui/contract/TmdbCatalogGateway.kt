package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaSummary
import app.cinethos.mobile.ui.model.MediaUi

/**
 * N-05 data source behind the UX catalog contract.
 *
 * Screens only ever see [CatalogLoadState]/[SearchLoadState]; HTTP, paging and
 * the offline cache stay in [TmdbCatalogRepository]. Expected failures (missing
 * credentials, no network, rate limits) become states, never thrown exceptions.
 */
class TmdbCatalogGateway(
    private val repository: TmdbCatalogRepository
) : CatalogGateway {
    override val isConfigured: Boolean = repository.isConfigured

    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter
    ): CatalogLoadState {
        if (!repository.isConfigured) return CatalogLoadState.NotConfigured()
        return when (val result = repository.discover(type.value, sortBy = sortFor(type, filter))) {
            is CatalogResult.Failure -> stateFor(result)
            is CatalogResult.Success -> pageState(result.data, result.fromCache)
        }
    }

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState {
        if (!repository.isConfigured) return SearchLoadState.NotConfigured
        if (query.isBlank()) return SearchLoadState.Idle
        return when (val result = repository.search(query)) {
            is CatalogResult.Failure -> when (val error = result.error) {
                is app.cinethos.mobile.core.network.CatalogError.Network -> SearchLoadState.Offline
                is app.cinethos.mobile.core.network.CatalogError.NotConfigured -> SearchLoadState.NotConfigured
                else -> SearchLoadState.Error(error.userMessage)
            }
            is CatalogResult.Success -> {
                val items = result.data.items
                    .filter { type == null || it.mediaType == type.value }
                    .map { it.toMediaUi() }
                if (result.fromCache) SearchLoadState.Offline else SearchLoadState.Content(items)
            }
        }
    }

    private fun pageState(page: CatalogPage, fromCache: Boolean): CatalogLoadState {
        val items = page.items.map { it.toMediaUi() }
        if (fromCache) return CatalogLoadState.Offline
        if (items.isEmpty()) return CatalogLoadState.Empty()
        return CatalogLoadState.Content(items = items, page = page.page, hasMore = page.page < page.totalPages)
    }

    private fun stateFor(result: CatalogResult.Failure): CatalogLoadState =
        when (val error = result.error) {
            is app.cinethos.mobile.core.network.CatalogError.Network -> CatalogLoadState.Offline
            is app.cinethos.mobile.core.network.CatalogError.NotConfigured -> CatalogLoadState.NotConfigured()
            else -> CatalogLoadState.Error(error.userMessage)
        }

    private fun sortFor(type: CatalogMediaType, filter: CatalogFilter): String {
        val movie = type == CatalogMediaType.MOVIE
        return when (filter.id) {
            "top_rated" -> "vote_average.desc"
            "now_playing", "airing_today" ->
                if (movie) "primary_release_date.desc" else "first_air_date.desc"
            "upcoming" -> if (movie) "primary_release_date.asc" else "first_air_date.asc"
            else -> "popularity.desc"
        }
    }

    /** Remote rows are previews only: nothing here claims to be saved locally. */
    private fun MediaSummary.toMediaUi(): MediaUi = MediaUi(
        key = "$mediaType:$id",
        profileId = "",
        mediaType = mediaType,
        mediaId = id.toString(),
        title = title,
        originalTitle = null,
        year = year?.toString(),
        overview = overview,
        tagline = null,
        posterPath = posterUrl,
        backdropPath = null,
        voteAverage = voteAverage,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null
    )
}
