package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.MediaUi

/** Deterministic stand-in for Agent A's TMDB gateway in Compose tests. */
class FakeCatalogGateway(
    private val discoverState: CatalogLoadState,
    private val searchState: SearchLoadState = SearchLoadState.NotConfigured,
    override val isConfigured: Boolean = true,
    private val forYouState: RecommendationLoadState = RecommendationLoadState.Unavailable,
    private val relatedItems: List<MediaUi> = emptyList()
) : CatalogGateway {

    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        genreId: Int?
    ): CatalogLoadState = discoverState

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
        searchState

    override suspend fun forYou(
        profileId: String?,
        type: CatalogMediaType?,
        seen: Set<String>,
        limit: Int
    ): RecommendationLoadState = forYouState

    override suspend fun related(item: MediaUi, limit: Int): List<MediaUi> =
        relatedItems.take(limit)

    companion object {
        fun content(vararg items: MediaUi) = FakeCatalogGateway(
            discoverState = CatalogLoadState.Content(items.toList())
        )
    }
}
