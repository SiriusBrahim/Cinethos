package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.ui.model.MediaUi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 4 — keşfet sayfalama sözleşmesi: sonraki sayfa mevcut satırlara eklenir,
 * tekrar eden anahtar iki kez görünmez ve sayfalayamayan ağ geçidi sonsuz
 * istek üretmez.
 */
class CatalogPagingTest {

    private fun item(id: String, type: String = "movie") = MediaUi(
        key = "$type:$id",
        profileId = "",
        mediaType = type,
        mediaId = id,
        title = "Yapım $id",
        originalTitle = null,
        year = "2026",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 7.0,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        genreIds = emptyList()
    )

    @Test
    fun appendKeepsOrderAndDropsRepeatedKeys() {
        val merged = appendCatalogPage(
            existing = listOf(item("1"), item("2")),
            next = listOf(item("2"), item("3"))
        )

        assertEquals(listOf("movie:1", "movie:2", "movie:3"), merged.map { it.key })
    }

    @Test
    fun appendOfAnEmptyPageKeepsTheRows() {
        val existing = listOf(item("1"), item("2"))

        assertEquals(existing, appendCatalogPage(existing, emptyList()))
    }

    @Test
    fun firstPageDelegatesToTheGateway() = runTest {
        val gateway = CountingGateway()

        assertTrue(gateway.discoverPage(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"), 1) is CatalogLoadState.Content)
        assertEquals(1, gateway.discoverCalls)
    }

    @Test
    fun laterPageOnANonPagingGatewayIsEmptySoTheListStops() = runTest {
        val gateway = CountingGateway()

        assertEquals(
            CatalogLoadState.Empty::class.java,
            gateway.discoverPage(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"), 2).javaClass
        )
        assertEquals(
            CatalogLoadState.Empty::class.java,
            gateway.discoverAllPage(CatalogFilter("popular", "Popüler"), 2).javaClass
        )
        assertEquals(0, gateway.discoverCalls)
    }

    private class CountingGateway : CatalogGateway {
        override val isConfigured: Boolean = true
        var discoverCalls = 0

        override suspend fun discover(
            type: CatalogMediaType,
            filter: CatalogFilter,
            genreId: Int?
        ): CatalogLoadState {
            discoverCalls += 1
            return CatalogLoadState.Content(items = emptyList(), page = 1, hasMore = true)
        }

        override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
            SearchLoadState.Idle
    }
}
