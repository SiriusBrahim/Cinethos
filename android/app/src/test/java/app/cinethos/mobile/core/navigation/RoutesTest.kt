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

    @Test
    fun mapsStableRouteIdentifiersToTheirDestinations() {
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromRoute("home"))
        assertEquals(PrimaryDestination.EXPLORE, PrimaryDestination.fromRoute("explore"))
        assertEquals(PrimaryDestination.TASTE, PrimaryDestination.fromRoute("taste"))
        assertEquals(PrimaryDestination.LIBRARY, PrimaryDestination.fromRoute("library"))
        assertEquals(PrimaryDestination.PROFILE, PrimaryDestination.fromRoute("profile"))
    }

    @Test
    fun stableRouteIdentifiersAreIndependentFromBottomBarIndexes() {
        PrimaryDestination.values().forEach { destination ->
            assertEquals(destination, PrimaryDestination.fromRoute(destination.route))
            assertEquals(destination, PrimaryDestination.fromIndex(destination.index))
        }
    }

    @Test
    fun fallsBackToHomeForUnknownOrMissingRouteIdentifiers() {
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromRoute("unknown"))
        assertEquals(PrimaryDestination.HOME, PrimaryDestination.fromRoute(null))
    }

    @Test
    fun buildsMediaDetailRoutesWithEncodedTitle() {
        assertEquals(
            "media_detail/Blade%20Runner%202049",
            MediaNavigationRoutes.detail("Blade Runner 2049")
        )
    }

    @Test
    fun buildsSearchResultRoutesWithEncodedArguments() {
        assertEquals(
            "search_result/Christopher%20Nolan/Ki%C5%9Filer",
            SearchNavigationRoutes.searchResult("Christopher Nolan", "Kişiler")
        )
    }
}

