package app.cinethos.mobile.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/**
 * Centralizes the priority order for dismissing the currently visible destination.
 * The caller owns navigation state; this component only dispatches the appropriate
 * back action.
 */
@Composable
fun MainNavigationBackHandler(
    isDrawerOpen: Boolean,
    onCloseDrawer: () -> Unit,
    hasSelectedMedia: Boolean,
    onCloseMedia: () -> Unit,
    hasSelectedSearchDestination: Boolean,
    onCloseSearchDestination: () -> Unit,
    hasSelectedExploreShelf: Boolean,
    onCloseExploreShelf: () -> Unit,
    hasSelectedHomeCollection: Boolean,
    onCloseHomeCollection: () -> Unit,
    hasSelectedUniverseDetail: Boolean,
    onCloseUniverseDetail: () -> Unit,
    hasSelectedAuxiliaryPage: Boolean,
    onCloseAuxiliaryPage: () -> Unit,
    isSearchOpen: Boolean,
    onCloseSearch: () -> Unit
) {
    BackHandler(
        enabled = isDrawerOpen ||
            hasSelectedMedia ||
            hasSelectedSearchDestination ||
            hasSelectedExploreShelf ||
            hasSelectedHomeCollection ||
            hasSelectedUniverseDetail ||
            hasSelectedAuxiliaryPage ||
            isSearchOpen
    ) {
        when {
            isDrawerOpen -> onCloseDrawer()
            hasSelectedMedia -> onCloseMedia()
            hasSelectedSearchDestination -> onCloseSearchDestination()
            hasSelectedExploreShelf -> onCloseExploreShelf()
            hasSelectedHomeCollection -> onCloseHomeCollection()
            hasSelectedUniverseDetail -> onCloseUniverseDetail()
            hasSelectedAuxiliaryPage -> onCloseAuxiliaryPage()
            isSearchOpen -> onCloseSearch()
        }
    }
}
