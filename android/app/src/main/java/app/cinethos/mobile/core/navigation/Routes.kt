package app.cinethos.mobile.core.navigation

import app.cinethos.mobile.AuxiliaryPage
import app.cinethos.mobile.HomeCollectionPage
import app.cinethos.mobile.explore.ExploreCuratedShelf
import app.cinethos.mobile.feature.search.SearchDestination

/**
 * The five persistent destinations exposed by the primary bottom navigation.
 *
 * The explicit index preserves the ordering currently used by BottomBar.
 */
internal enum class PrimaryDestination(val index: Int) {
    HOME(0),
    EXPLORE(1),
    TASTE(2),
    LIBRARY(3),
    PROFILE(4);

    companion object {
        fun fromIndex(index: Int): PrimaryDestination =
            values().firstOrNull { it.index == index } ?: HOME
    }
}

/**
 * Type-safe description of the screens currently selected by AppNavHost.
 *
 * This is a route model only. It does not introduce a NavController or a
 * navigation back stack; those require a separate migration that preserves
 * the existing overlay priority and back-button behavior.
 */
internal sealed class AppRoute {
    data class Primary(val destination: PrimaryDestination) : AppRoute()

    data object Search : AppRoute()

    data class MediaDetail(val title: String) : AppRoute()

    data class SearchResult(val destination: SearchDestination) : AppRoute()

    data class Auxiliary(val page: AuxiliaryPage) : AppRoute()

    data class ExploreShelf(val shelf: ExploreCuratedShelf) : AppRoute()

    data class HomeCollection(val page: HomeCollectionPage) : AppRoute()
}
