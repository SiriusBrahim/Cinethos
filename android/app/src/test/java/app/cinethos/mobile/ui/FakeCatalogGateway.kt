package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.MediaUi

/** Deterministic stand-in for Agent A's TMDB gateway in Compose tests. */
class FakeCatalogGateway(
    private val discoverState: CatalogLoadState,
    private val searchState: SearchLoadState = SearchLoadState.NotConfigured,
    override val isConfigured: Boolean = true
) : CatalogGateway {

    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter
    ): CatalogLoadState = discoverState

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
        searchState

    companion object {
        fun content(vararg items: MediaUi) = FakeCatalogGateway(
            discoverState = CatalogLoadState.Content(items.toList())
        )
    }
}
