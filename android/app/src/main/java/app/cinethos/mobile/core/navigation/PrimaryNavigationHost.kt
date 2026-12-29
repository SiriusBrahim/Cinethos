package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.cinethos.mobile.feature.search.SearchDestination
import app.cinethos.mobile.HomeCollectionPage
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

/**
 * Navigation Compose host for the persistent bottom-bar destinations.
 *
 * Transient destinations remain coordinated by AppNavHost until their
 * individual state and back-stack contracts are migrated.
 */
@Composable
internal fun PrimaryNavigationHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    content: @Composable (PrimaryDestination) -> Unit,
    searchContent: @Composable () -> Unit,
    searchResultContent: @Composable (SearchDestination) -> Unit,
    mediaContent: @Composable (String) -> Unit,
    homeCollectionContent: @Composable (HomeCollectionPage) -> Unit,
    exploreShelfContent: @Composable (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = PrimaryDestination.HOME.route,
        modifier = modifier
    ) {
        PrimaryDestination.values().forEach { destination ->
            composable(route = destination.route) {
                content(destination)
            }
        }
        composable(
            route = MediaNavigationRoutes.DETAIL_PATTERN,
            arguments = listOf(
                navArgument(MediaNavigationRoutes.TITLE_ARGUMENT) { type = NavType.StringType }
            )
        ) { entry ->
            val title = entry.arguments?.getString(MediaNavigationRoutes.TITLE_ARGUMENT).orEmpty()
            mediaContent(title)
        }
        composable(
            route = HomeCollectionNavigationRoutes.COLLECTION_PATTERN,
            arguments = listOf(
                navArgument(HomeCollectionNavigationRoutes.PAGE_ARGUMENT) { type = NavType.StringType }
            )
        ) { entry ->
            val page = HomeCollectionNavigationRoutes.fromRouteValue(
                entry.arguments?.getString(HomeCollectionNavigationRoutes.PAGE_ARGUMENT)
            )
            if (page != null) homeCollectionContent(page)
        }
        composable(
            route = ExploreShelfNavigationRoutes.SHELF_PATTERN,
            arguments = listOf(
                navArgument(ExploreShelfNavigationRoutes.SHELF_ID_ARGUMENT) { type = NavType.StringType }
            )
        ) { entry ->
            val shelfId = entry.arguments?.getString(ExploreShelfNavigationRoutes.SHELF_ID_ARGUMENT).orEmpty()
            exploreShelfContent(shelfId)
        }
        composable(route = SearchNavigationRoutes.SEARCH) {
            searchContent()
        }
        composable(
            route = SearchNavigationRoutes.SEARCH_RESULT_PATTERN,
            arguments = listOf(
                navArgument(SearchNavigationRoutes.TITLE_ARGUMENT) { type = NavType.StringType },
                navArgument(SearchNavigationRoutes.TYPE_ARGUMENT) { type = NavType.StringType }
            )
        ) { entry ->
            val title = entry.arguments?.getString(SearchNavigationRoutes.TITLE_ARGUMENT).orEmpty()
            val type = entry.arguments?.getString(SearchNavigationRoutes.TYPE_ARGUMENT).orEmpty()
            searchResultContent(SearchDestination(title, type))
        }
    }
}
