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
    fun buildsHomeCollectionRoutesForAllCollectionPages() {
        app.cinethos.mobile.HomeCollectionPage.values().forEach { page ->
            assertEquals("home_collection/${page.name}", HomeCollectionNavigationRoutes.collection(page))
            assertEquals(page, HomeCollectionNavigationRoutes.fromRouteValue(page.name))
        }
    }

    @Test
    fun rejectsUnknownHomeCollectionRouteArguments() {
        assertEquals(null, HomeCollectionNavigationRoutes.fromRouteValue("unknown"))
        assertEquals(null, HomeCollectionNavigationRoutes.fromRouteValue(null))
    }

    @Test
    fun buildsExploreShelfRoutesWithEncodedShelfIds() {
        assertEquals(
            "explore_shelf/science%20fiction%2Fhidden",
            ExploreShelfNavigationRoutes.shelf("science fiction/hidden")
        )
    }

    @Test
    fun buildsAuxiliaryRoutesForEveryPageAndRejectsUnknownArguments() {
        app.cinethos.mobile.AuxiliaryPage.values().forEach { page ->
            assertEquals("auxiliary/${page.name}", AuxiliaryNavigationRoutes.page(page))
            assertEquals(page, AuxiliaryNavigationRoutes.fromRouteValue(page.name))
        }
        assertEquals(null, AuxiliaryNavigationRoutes.fromRouteValue("unknown"))
        assertEquals(null, AuxiliaryNavigationRoutes.fromRouteValue(null))
    }

    @Test
    fun buildsSeriesUniverseDetailRoutesWithEncodedTitles() {
        assertEquals(
            "series_universe/Marvel%20Cinematic%20Universe",
            AuxiliaryNavigationRoutes.universe("Marvel Cinematic Universe")
        )
        assertEquals(
            "series_universe/Ki%C5%9Filer%2F%C3%96zel",
            AuxiliaryNavigationRoutes.universe("Kişiler/Özel")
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

