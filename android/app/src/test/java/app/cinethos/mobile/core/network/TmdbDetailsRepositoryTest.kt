package app.cinethos.mobile.core.network

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.contract.DetailsLoadState
import app.cinethos.mobile.ui.contract.TmdbCatalogGateway
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Proxy modunda detay akışı: detay + benzer + önerilenler.
 *
 * Proxy `append_to_response` için yalnız `credits` kabul eder; benzer ve
 * önerilen listeler ayrı izinli uçlardan okunur. İstemci kimlik göndermez.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbDetailsRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase

    private val detailBody = """
        {
          "id": 550,
          "title": "Dövüş Kulübü",
          "release_date": "1999-10-15",
          "overview": "Anlatıcı ve Tyler.",
          "poster_path": "/p.jpg",
          "backdrop_path": "/b.jpg",
          "vote_average": 8.4,
          "vote_count": 25000,
          "runtime": 139,
          "genres": [{"id": 18, "name": "Dram"}],
          "credits": {
            "cast": [{"id": 1, "name": "Brad Pitt", "character": "Tyler"}],
            "crew": [{"id": 2, "name": "David Fincher", "job": "Director"}]
          }
        }
    """.trimIndent()

    private val similarBody = """
        {"page":1,"total_pages":1,"total_results":1,
         "results":[{"id":2,"title":"Benzer Film","release_date":"2001-01-01","poster_path":"/s.jpg"}]}
    """.trimIndent()

    private val recommendedBody = """
        {"page":1,"total_pages":1,"total_results":1,
         "results":[{"id":3,"title":"Önerilen Film","release_date":"2002-02-02"}]}
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun detailsUseAllowedEndpointsAndMapCastCrewSimilarAndRecommended() = runBlocking {
        server.enqueue(live(detailBody))
        server.enqueue(live(similarBody))
        server.enqueue(live(recommendedBody))

        val repository = TmdbCatalogRepository(
            config = proxyConfig(),
            api = TmdbApi(proxyConfig()),
            dao = database.cinethosDao()
        )

        val result = repository.details("movie", 550) as CatalogResult.Success
        assertFalse(result.fromCache)
        val details = result.data
        assertEquals("Dövüş Kulübü", details.title)
        assertEquals(listOf("Dram"), details.genres)
        assertEquals(139, details.runtimeMinutes)
        assertEquals("Brad Pitt", details.cast.single().name)
        assertEquals("David Fincher", details.crew.single().name)
        assertEquals("Director", details.crew.single().job)
        assertEquals("Benzer Film", details.similar.single().title)
        assertEquals("Önerilen Film", details.recommended.single().title)
        assertEquals("https://image.example/t/p/w780/b.jpg", details.backdropUrl)

        val first = server.takeRequest()
        val firstUrl = first.requestUrl!!
        assertEquals("/api/tmdb", first.path!!.substringBefore('?'))
        assertEquals("/movie/550", firstUrl.queryParameter("path"))
        assertEquals("credits", firstUrl.queryParameter("append_to_response"))
        assertNull("İstemci api_key göndermemeli.", firstUrl.queryParameter("api_key"))
        assertNull(first.getHeader("Authorization"))

        val secondUrl = server.takeRequest().requestUrl!!
        assertEquals("/movie/550/similar", secondUrl.queryParameter("path"))
        val thirdUrl = server.takeRequest().requestUrl!!
        assertEquals("/movie/550/recommendations", thirdUrl.queryParameter("path"))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun demoDetailResponseIsNotTreatedAsLive() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "demo")
                .setBody(detailBody)
        )
        val repository = TmdbCatalogRepository(
            config = proxyConfig(),
            api = TmdbApi(proxyConfig()),
            dao = database.cinethosDao()
        )

        val failure = repository.details("movie", 550) as CatalogResult.Failure
        assertEquals(CatalogError.NotConfigured, failure.error)
    }

    @Test
    fun detailOutageReplaysCacheAndMarksItStale() = runBlocking {
        server.enqueue(live(detailBody))
        server.enqueue(live(similarBody))
        server.enqueue(live(recommendedBody))
        val repository = TmdbCatalogRepository(
            config = proxyConfig(),
            api = TmdbApi(proxyConfig()),
            dao = database.cinethosDao()
        )
        assertFalse((repository.details("movie", 550) as CatalogResult.Success).fromCache)

        server.enqueue(MockResponse().setResponseCode(503).setBody(""))
        val cached = repository.details("movie", 550) as CatalogResult.Success
        assertTrue(cached.fromCache)
        assertTrue(cached.staleReason is CatalogError.Server)
        assertEquals("Benzer Film", cached.data.similar.single().title)
        assertEquals("Önerilen Film", cached.data.recommended.single().title)
    }

    @Test
    fun gatewayMapsDetailSuccessAndHonestFailureStates() = runBlocking {
        server.enqueue(live(detailBody))
        server.enqueue(live(similarBody))
        server.enqueue(live(recommendedBody))
        val gateway = TmdbCatalogGateway(
            TmdbCatalogRepository(proxyConfig(), TmdbApi(proxyConfig()), database.cinethosDao())
        )

        val content = gateway.details("movie", 550) as DetailsLoadState.Content
        assertFalse(content.fromCache)
        assertEquals(550L, content.details.id)

        server.enqueue(MockResponse().setResponseCode(401).setBody("nope"))
        val error = gateway.details("movie", 550) as DetailsLoadState.Error
        assertTrue(error.message.isNotBlank())
        assertFalse(error.message.contains("http"))

        val unconfigured = TmdbCatalogGateway(
            TmdbCatalogRepository(
                TmdbConfig("", "", "", ""),
                TmdbApi(TmdbConfig("", "", "", "")),
                database.cinethosDao()
            )
        )
        assertEquals(DetailsLoadState.NotConfigured, unconfigured.details("movie", 550))
    }

    private fun proxyConfig() = TmdbConfig(
        apiKey = "",
        readToken = "",
        baseUrl = server.url("/").toString().trimEnd('/'),
        imageBaseUrl = "https://image.example/t/p/",
        keylessProxy = true
    )

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)
}
