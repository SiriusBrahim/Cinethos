package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.catalog.DiscoverGems
import app.cinethos.mobile.domain.model.CatalogPage
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P2-8: tür süzgeci istemcide değil, TMDB sorgusunda.
 *
 * İstek `with_genres` taşır; tür değişince yeni bir ilk sayfa istenir; gems ile
 * tür birlikte çalışır ve 20 satırlık sayfa doldurulur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiscoverGenreServerFilterTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var repository: TmdbCatalogRepository
    private lateinit var gateway: TmdbCatalogGateway

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        database = androidx.room.Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        repository = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config),
            dao = database.cinethosDao()
        )
        gateway = TmdbCatalogGateway(repository)
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun discoverSendsTheGenreToTheServer() = runBlocking {
        server.enqueue(live(pageBody(20)))

        val state = gateway.discover(
            CatalogMediaType.MOVIE,
            CatalogFilter("top_rated", "En yüksek puan"),
            genreId = 28
        )

        assertTrue(state is CatalogLoadState.Content)
        val url = server.takeRequest().requestUrl!!
        assertEquals("/api/tmdb", url.encodedPath)
        assertEquals("/discover/movie", url.queryParameter("path"))
        assertEquals("28", url.queryParameter("with_genres"))
    }

    @Test
    fun changingTheGenreRequestsANewFirstPage() = runBlocking {
        server.enqueue(live(pageBody(20)))
        server.enqueue(live(pageBody(20)))

        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"), genreId = 28)
        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("top_rated", "En yüksek puan"), genreId = 28)
        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"), genreId = 12)
        assertEquals("Her tür/sıralama için ayrı istek gerekir.", 3, server.requestCount)
        assertEquals("28", server.takeRequest().requestUrl!!.queryParameter("with_genres"))
        assertEquals("28", server.takeRequest().requestUrl!!.queryParameter("with_genres"))
        val second = server.takeRequest().requestUrl!!
        assertEquals("12", second.queryParameter("with_genres"))
        assertEquals("1", second.queryParameter("page"))
    }

    @Test
    fun gemsAndGenreWorkTogether() = runBlocking {
        server.enqueue(live(pageBody(20)))

        val state = gateway.discover(
            CatalogMediaType.MOVIE,
            CatalogFilter(DiscoverGems.FILTER_ID, DiscoverGems.LABEL),
            genreId = 18
        )

        assertTrue(state is CatalogLoadState.Content)
        val url = server.takeRequest().requestUrl!!
        assertEquals("/api/tmdb", url.encodedPath)
        assertEquals("/discover/movie", url.queryParameter("path"))
        assertEquals("18", url.queryParameter("with_genres"))
        assertEquals("3000", url.queryParameter("vote_count.lte"))
        assertEquals(DiscoverGems.SORT_BY, url.queryParameter("sort_by"))
    }

    @Test
    fun aGenrePageFillsTheTwentyRowTarget() = runBlocking {
        server.enqueue(live(pageBody(20)))

        val state = gateway.discover(
            CatalogMediaType.TV,
            CatalogFilter("top_rated", "En yüksek puan"),
            genreId = 18
        ) as CatalogLoadState.Content

        assertEquals("Tür süzgeçli sayfa 20 sonuca ulaşmalı.", 20, state.items.size)
        assertEquals("18", server.takeRequest().requestUrl!!.queryParameter("with_genres"))
    }

    @Test
    fun discoverWithoutAGenreSendsNoWithGenresParameter() = runBlocking {
        server.enqueue(live(pageBody(20)))

        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("top_rated", "En yüksek puan"))

        assertEquals(null, server.takeRequest().requestUrl!!.queryParameter("with_genres"))
    }

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)

    private fun pageBody(count: Int): String {
        val rows = (1..count).joinToString(",") { index ->
            """
            {"id":$index,"title":"Film $index","release_date":"2020-01-01","poster_path":null,
             "vote_average":8.0,"vote_count":1000,"popularity":10.0,"genre_ids":[28]}
            """.trimIndent()
        }
        return """{"page":1,"total_pages":5,"total_results":100,"results":[$rows]}"""
    }
}
