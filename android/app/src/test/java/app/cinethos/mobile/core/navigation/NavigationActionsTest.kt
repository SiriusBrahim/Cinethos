package app.cinethos.mobile.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp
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
        val selectedSearchDestination: androidx.compose.runtime.MutableState<app.cinethos.mobile.feature.search.SearchDestination?>,
        val isBottomBarVisible: androidx.compose.runtime.MutableState<Boolean>
    )

    private fun fixture(): Fixture {
        val selectedDestination = mutableStateOf(PrimaryDestination.HOME)
        val isSearchOpen = mutableStateOf(false)
        val selectedSearchDestination = mutableStateOf<app.cinethos.mobile.feature.search.SearchDestination?>(null)
        val isBottomBarVisible = mutableStateOf(false)
        return Fixture(
            NavigationActions(
                selectedDestination, isSearchOpen,
                selectedSearchDestination, isBottomBarVisible
            ),
            selectedDestination, isSearchOpen,
            selectedSearchDestination, isBottomBarVisible
        )
    }

    @Test
    fun selectingPrimaryDestinationClearsTransientDestinationsAndRestoresBottomBar() {
        val f = fixture()
        f.isSearchOpen.value = true
        f.selectedSearchDestination.value = null
        f.isBottomBarVisible.value = false

        f.actions.selectPrimaryDestination(PrimaryDestination.LIBRARY)

        assertEquals(PrimaryDestination.LIBRARY, f.selectedDestination.value)
        assertFalse(f.isSearchOpen.value)
        assertNull(f.selectedSearchDestination.value)
        assertTrue(f.isBottomBarVisible.value)
    }

    @Test
    fun searchCanBeOpenedAndClosedWithoutChangingPrimaryDestination() {
        val f = fixture()
        f.actions.openSearch()

        assertTrue(f.isSearchOpen.value)
        assertEquals(PrimaryDestination.HOME, f.selectedDestination.value)

        f.actions.closeSearch()
        assertFalse(f.isSearchOpen.value)
    }


    @Test
    fun drawerWidthNeverExceedsAvailableCompactScreenWidth() {
        listOf(1, 160, 180, 200, 223, 224, 320, 412, 599).forEach { screenWidth ->
            val drawerWidth = calculateDrawerWidth(screenWidth)
            assertTrue(
                "Drawer width $drawerWidth exceeded screen width $screenWidth dp",
                drawerWidth <= screenWidth.dp
            )
        }
    }

    @Test
    fun drawerWidthUsesTabletBreakpointsWithoutExceedingScreenWidth() {
        assertEquals(360.dp, calculateDrawerWidth(600))
        assertEquals(360.dp, calculateDrawerWidth(839))
        assertEquals(420.dp, calculateDrawerWidth(840))
        assertEquals(420.dp, calculateDrawerWidth(1080))
    }

    @Test
    fun drawerWidthIsZeroForUnavailableConfigurationWidth() {
        assertEquals(0.dp, calculateDrawerWidth(0))
    }
}
