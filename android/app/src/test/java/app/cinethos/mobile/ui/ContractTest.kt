package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.DefaultCatalogFilters
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.contract.UnconfiguredCatalogGateway
import app.cinethos.mobile.ui.navigation.Routes
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractTest {

    @Test
    fun unconfiguredCatalogNeverPretendsToHaveData() = runBlocking {
        val gateway = UnconfiguredCatalogGateway
        assertFalse(gateway.isConfigured)

        val discover = gateway.discover(CatalogMediaType.MOVIE, DefaultCatalogFilters.first())
        assertTrue(discover is CatalogLoadState.NotConfigured)
        assertEquals(
            SearchLoadState.NotConfigured,
            gateway.search("matrix", null)
        )
    }

    @Test
    fun unwiredRemoteSaveFailsExplicitly() = runBlocking {
        val result = UnconfiguredCatalogGateway.addToLibrary(
            item = app.cinethos.mobile.ui.model.MediaUi(
                key = "movie:1",
                profileId = "p",
                mediaType = "movie",
                mediaId = "1",
                title = "Test",
                originalTitle = null,
                year = null,
                overview = "",
                tagline = null,
                posterPath = null,
                backdropPath = null,
                voteAverage = null,
                genres = emptyList(),
                cast = emptyList(),
                runtimeMinutes = null,
                seasonCount = null,
                watchStatus = "",
                personalRating = null,
                specialStatus = null,
                updatedAt = null,
                releaseStatus = null
            ),
            profileId = "p",
            status = "watchlist"
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun detailRouteEncodesArgumentsAndTopLevelsAreExplicit() {
        assertEquals("detail/movie/603", Routes.detail("movie", "603"))
        assertEquals("detail/movie/a%20b", Routes.detail("movie", "a b"))
        assertTrue(Routes.isTopLevel("home"))
        assertTrue(Routes.isTopLevel("library"))
        assertFalse(Routes.isTopLevel("detail/movie/603"))
        assertFalse(Routes.isTopLevel("search"))
    }

    @Test
    fun themeModeFallsBackToSystemForUnknownStorage() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("nope"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("light"))
    }
}
