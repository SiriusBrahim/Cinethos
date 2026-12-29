package app.cinethos.mobile.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {

    @Test
    fun mapsBottomBarIndexesToTheirTypedDestinations() {
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromIndex(0))
        assertEquals(PrimaryDestination.EXPLORE, PrimaryDestination.fromIndex(1))
        assertEquals(PrimaryDestination.TASTE, PrimaryDestination.fromIndex(2))
        assertEquals(PrimaryDestination.LIBRARY, PrimaryDestination.fromIndex(3))
        assertEquals(PrimaryDestination.PROFILE, PrimaryDestination.fromIndex(4))
    }

    @Test
    fun fallsBackToHomeForUnknownBottomBarIndexes() {
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromIndex(-1))
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromIndex(5))
    }
}
