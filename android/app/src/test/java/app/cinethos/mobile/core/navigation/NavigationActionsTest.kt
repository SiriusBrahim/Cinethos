package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.mutableStateOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationActionsTest {

    private data class Fixture(
        val actions: NavigationActions,
        val selectedDestination: androidx.compose.runtime.MutableState<PrimaryDestination>,
        val isSearchOpen: androidx.compose.runtime.MutableState<Boolean>,
        val selectedMediaTitle: androidx.compose.runtime.MutableState<String?>,
        val selectedHomeCollection: androidx.compose.runtime.MutableState<app.cinethos.mobile.HomeCollectionPage?>,
        val selectedExploreShelf: androidx.compose.runtime.MutableState<app.cinethos.mobile.explore.ExploreCuratedShelf?>,
        val selectedSearchDestination: androidx.compose.runtime.MutableState<app.cinethos.mobile.feature.search.SearchDestination?>,
        val selectedAuxPage: androidx.compose.runtime.MutableState<app.cinethos.mobile.AuxiliaryPage?>,
        val pageTransitionDirection: androidx.compose.runtime.MutableState<Int>,
        val isBottomBarVisible: androidx.compose.runtime.MutableState<Boolean>
    )

    private fun fixture(): Fixture {
        val selectedDestination = mutableStateOf(PrimaryDestination.HOME)
        val isSearchOpen = mutableStateOf(false)
        val selectedMediaTitle = mutableStateOf<String?>(null)
        val selectedHomeCollection = mutableStateOf<app.cinethos.mobile.HomeCollectionPage?>(null)
        val selectedExploreShelf = mutableStateOf<app.cinethos.mobile.explore.ExploreCuratedShelf?>(null)
        val selectedSearchDestination = mutableStateOf<app.cinethos.mobile.feature.search.SearchDestination?>(null)
        val selectedAuxPage = mutableStateOf<app.cinethos.mobile.AuxiliaryPage?>(null)
        val pageTransitionDirection = mutableStateOf(1)
        val isBottomBarVisible = mutableStateOf(false)
        return Fixture(
            NavigationActions(
                selectedDestination, isSearchOpen, selectedMediaTitle,
                selectedHomeCollection, selectedExploreShelf, selectedSearchDestination,
                selectedAuxPage, pageTransitionDirection, isBottomBarVisible
            ),
            selectedDestination, isSearchOpen, selectedMediaTitle,
            selectedHomeCollection, selectedExploreShelf, selectedSearchDestination,
            selectedAuxPage, pageTransitionDirection, isBottomBarVisible
        )
    }

    @Test
    fun selectingPrimaryDestinationClearsTransientDestinationsAndRestoresBottomBar() {
        val f = fixture()
        f.isSearchOpen.value = true
        f.selectedMediaTitle.value = "Arrival"
        f.selectedSearchDestination.value = null
        f.selectedAuxPage.value = app.cinethos.mobile.AuxiliaryPage.SETTINGS
        f.selectedHomeCollection.value = app.cinethos.mobile.HomeCollectionPage.PERSONALIZED
        f.isBottomBarVisible.value = false

        f.actions.selectPrimaryDestination(PrimaryDestination.LIBRARY)

        assertEquals(PrimaryDestination.LIBRARY, f.selectedDestination.value)
        assertFalse(f.isSearchOpen.value)
        assertNull(f.selectedMediaTitle.value)
        assertNull(f.selectedSearchDestination.value)
        assertNull(f.selectedAuxPage.value)
        assertNull(f.selectedHomeCollection.value)
        assertNull(f.selectedExploreShelf.value)
        assertTrue(f.isBottomBarVisible.value)
    }

    @Test
    fun openingMediaClosesSearchAndClosingMediaClearsSelection() {
        val f = fixture()
        f.actions.openSearch()
        f.actions.openMedia("Arrival")

        assertEquals("Arrival", f.selectedMediaTitle.value)
        assertFalse(f.isSearchOpen.value)

        f.actions.closeMedia()
        assertNull(f.selectedMediaTitle.value)
    }

    @Test
    fun auxiliaryPageTransitionsKeepTheirDirectionContract() {
        val f = fixture()
        f.actions.openAuxiliaryPage(app.cinethos.mobile.AuxiliaryPage.SETTINGS)
        assertEquals(1, f.pageTransitionDirection.value)
        assertEquals(app.cinethos.mobile.AuxiliaryPage.SETTINGS, f.selectedAuxPage.value)

        f.actions.closeAuxiliaryPage()
        assertEquals(-1, f.pageTransitionDirection.value)
        assertNull(f.selectedAuxPage.value)
    }
}
