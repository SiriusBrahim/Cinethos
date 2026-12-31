package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cinethos.mobile.about.rememberReducedMotion
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.cinethos.mobile.feature.search.SearchDestination
import app.cinethos.mobile.HomeCollectionPage
import app.cinethos.mobile.AuxiliaryPage
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

internal data class NavigationTransitionDurations(
    val slideMillis: Int,
    val fadeInMillis: Int,
    val fadeOutMillis: Int
)

internal fun navigationTransitionDurations(reducedMotion: Boolean): NavigationTransitionDurations =
    if (reducedMotion) {
        NavigationTransitionDurations(slideMillis = 0, fadeInMillis = 0, fadeOutMillis = 0)
    } else {
        NavigationTransitionDurations(slideMillis = 300, fadeInMillis = 220, fadeOutMillis = 180)
    }

/**
 * Navigation Compose host for primary and transient destinations.
 * All destinations share one back stack so nested flows return to their
 * actual parent instead of relying on parallel Compose state.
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
    exploreShelfContent: @Composable (String) -> Unit,
    auxiliaryContent: @Composable (AuxiliaryPage) -> Unit,
    universeDetailContent: @Composable (String) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val transitionDurations = navigationTransitionDurations(reducedMotion)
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
        composable(
            route = AuxiliaryNavigationRoutes.PAGE_PATTERN,
            arguments = listOf(
                navArgument(AuxiliaryNavigationRoutes.PAGE_ARGUMENT) { type = NavType.StringType }
            )
,
            enterTransition = {
                slideInHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> width }
                ) + fadeIn(tween(transitionDurations.fadeInMillis))
            },
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> -width }
                ) + fadeOut(tween(transitionDurations.fadeOutMillis))
            },
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -width }
                ) + fadeIn(tween(transitionDurations.fadeInMillis))
            },
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> width }
                ) + fadeOut(tween(transitionDurations.fadeOutMillis))
            }
        ) { entry ->
            val page = AuxiliaryNavigationRoutes.fromRouteValue(
                entry.arguments?.getString(AuxiliaryNavigationRoutes.PAGE_ARGUMENT)
            )
            if (page != null) auxiliaryContent(page)
        }
        composable(
            route = AuxiliaryNavigationRoutes.UNIVERSE_DETAIL_PATTERN,
            arguments = listOf(
                navArgument(AuxiliaryNavigationRoutes.TITLE_ARGUMENT) { type = NavType.StringType }
            )
,
            enterTransition = {
                slideInHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> width }
                ) + fadeIn(tween(transitionDurations.fadeInMillis))
            },
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> -width }
                ) + fadeOut(tween(transitionDurations.fadeOutMillis))
            },
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -width }
                ) + fadeIn(tween(transitionDurations.fadeInMillis))
            },
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(transitionDurations.slideMillis, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> width }
                ) + fadeOut(tween(transitionDurations.fadeOutMillis))
            }
        ) { entry ->
            universeDetailContent(
                entry.arguments?.getString(AuxiliaryNavigationRoutes.TITLE_ARGUMENT).orEmpty()
            )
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
