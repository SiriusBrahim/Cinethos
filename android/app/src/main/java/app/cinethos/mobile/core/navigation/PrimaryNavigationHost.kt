package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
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
    content: @Composable (PrimaryDestination) -> Unit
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
    }
}
