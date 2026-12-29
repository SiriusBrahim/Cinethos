package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.MutableState
import app.cinethos.mobile.AuxiliaryPage
import app.cinethos.mobile.HomeCollectionPage
import app.cinethos.mobile.explore.ExploreCuratedShelf
import app.cinethos.mobile.feature.search.SearchDestination

/** Coordinates navigation-related state changes initiated by UI events. */
internal class NavigationActions(
    private val selectedDestination: MutableState<PrimaryDestination>,
    private val isSearchOpen: MutableState<Boolean>,
    private val selectedHomeCollection: MutableState<HomeCollectionPage?>,
    private val selectedExploreShelf: MutableState<ExploreCuratedShelf?>,
    private val selectedSearchDestination: MutableState<SearchDestination?>,
    private val selectedAuxPage: MutableState<AuxiliaryPage?>,
    private val pageTransitionDirection: MutableState<Int>,
    private val isBottomBarVisible: MutableState<Boolean>
) {
    fun selectPrimaryDestination(destination: PrimaryDestination) {
        selectedDestination.value = destination
        selectedSearchDestination.value = null
        selectedAuxPage.value = null
        selectedHomeCollection.value = null
        selectedExploreShelf.value = null
        isSearchOpen.value = false
        isBottomBarVisible.value = true
    }

    fun openSearch() { isSearchOpen.value = true }
    fun closeSearch() { isSearchOpen.value = false }
    fun openSearchResult(destination: SearchDestination) { selectedSearchDestination.value = destination }
    fun closeSearchDestination() { selectedSearchDestination.value = null }
    fun openAuxiliaryPage(page: AuxiliaryPage) { pageTransitionDirection.value = 1; selectedAuxPage.value = page }
    fun closeAuxiliaryPage() { pageTransitionDirection.value = -1; selectedAuxPage.value = null }
    fun openExploreShelf(shelf: ExploreCuratedShelf) { selectedExploreShelf.value = shelf }
    fun closeExploreShelf() { selectedExploreShelf.value = null }
    fun openHomeCollection(page: HomeCollectionPage) { selectedHomeCollection.value = page }
    fun closeHomeCollection() { selectedHomeCollection.value = null }
}