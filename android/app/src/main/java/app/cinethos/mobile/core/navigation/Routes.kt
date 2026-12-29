package app.cinethos.mobile.core.navigation

import app.cinethos.mobile.AuxiliaryPage
import app.cinethos.mobile.HomeCollectionPage
import app.cinethos.mobile.feature.search.SearchDestination
import java.net.URLEncoder

/**
 * The five persistent destinations exposed by the primary bottom navigation.
 *
 * [route] is a stable Navigation Compose destination identifier. It is
 * deliberately independent from the bottom-bar index and display label.
 */
internal enum class PrimaryDestination(
    val index: Int,
    val route: String
) {
    HOME(0, "home"),
    EXPLORE(1, "explore"),
    TASTE(2, "taste"),
    LIBRARY(3, "library"),
    PROFILE(4, "profile");

    companion object {
        fun fromIndex(index: Int): PrimaryDestination =
            values().firstOrNull { it.index == index } ?: HOME

        fun fromRoute(route: String?): PrimaryDestination =
            values().firstOrNull { it.route == route } ?: HOME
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


    data class HomeCollection(val page: HomeCollectionPage) : AppRoute()
}


internal object SearchNavigationRoutes {
    const val SEARCH = "search"
    const val SEARCH_RESULT_PATTERN = "search_result/{title}/{type}"
    const val TITLE_ARGUMENT = "title"
    const val TYPE_ARGUMENT = "type"

    fun searchResult(title: String, type: String): String =
        "search_result/${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}/${URLEncoder.encode(type, "UTF-8").replace("+", "%20")}"
}


internal object MediaNavigationRoutes {
    const val DETAIL_PATTERN = "media_detail/{title}"
    const val TITLE_ARGUMENT = "title"

    fun detail(title: String): String =
        "media_detail/${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}"
}

internal object ExploreShelfNavigationRoutes {
    const val SHELF_PATTERN = "explore_shelf/{shelfId}"
    const val SHELF_ID_ARGUMENT = "shelfId"

    fun shelf(shelfId: String): String =
        "explore_shelf/${URLEncoder.encode(shelfId, "UTF-8").replace("+", "%20")}"
}

internal object HomeCollectionNavigationRoutes {
    const val COLLECTION_PATTERN = "home_collection/{page}"
    const val PAGE_ARGUMENT = "page"

    fun collection(page: HomeCollectionPage): String =
        "home_collection/${page.name}"

    fun fromRouteValue(value: String?): HomeCollectionPage? =
        HomeCollectionPage.values().firstOrNull { it.name == value }
}

internal object AuxiliaryNavigationRoutes {
    const val PAGE_PATTERN = "auxiliary/{page}"
    const val PAGE_ARGUMENT = "page"
    const val UNIVERSE_DETAIL_PATTERN = "series_universe/{title}"
    const val TITLE_ARGUMENT = "title"

    fun page(page: AuxiliaryPage): String = "auxiliary/${page.name}"

    fun fromRouteValue(value: String?): AuxiliaryPage? =
        AuxiliaryPage.values().firstOrNull { it.name == value }

    fun universe(title: String): String =
        "series_universe/${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}"
}
