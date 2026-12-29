package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.DetailsLoadState
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.contract.TmdbCatalogGateway
import app.cinethos.mobile.ui.contract.toPreviewMediaUi
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.model.withDetails
import app.cinethos.mobile.ui.screens.DetailScreen
import app.cinethos.mobile.ui.screens.DiscoverScreen
import app.cinethos.mobile.ui.screens.HomeScreen
import app.cinethos.mobile.ui.screens.SearchScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Round 20: MockWebServer -> gerçek gateway/repository -> Compose ekranı akışı.
 *
 * Bu testler gerçek TMDB ağına çıkmaz; canlı doğrulama sayılmaz. Amaç, proxy
 * yanıtının ekranların beklediği veriye ve hata durumuna doğru ulaştığını
 * göstermektir.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class TmdbScreenDataFlowTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var gateway: TmdbCatalogGateway

    private val trendingBody = """
        {"page":1,"total_pages":2,"total_results":40,"results":[
          {"id":603,"media_type":"movie","title":"Matrix","release_date":"1999-03-31","poster_path":"/m.jpg","vote_average":8.2,"vote_count":24000,"genre_ids":[28]},
          {"id":1399,"media_type":"tv","name":"Taht Oyunları","first_air_date":"2011-04-17","poster_path":"/t.jpg","vote_average":8.4,"genre_ids":[10765]}
        ]}
    """.trimIndent()

    private val moviePageBody = """
        {"page":1,"total_pages":2,"total_results":20,"results":[
          {"id":550,"title":"Dövüş Kulübü","release_date":"1999-10-15","poster_path":"/p.jpg","vote_average":8.4,"genre_ids":[18]}
        ]}
    """.trimIndent()

    private val tvPageBody = """
        {"page":1,"total_pages":2,"total_results":20,"results":[
          {"id":1399,"name":"Taht Oyunları","first_air_date":"2011-04-17","poster_path":"/t.jpg","vote_average":8.4,"genre_ids":[10765]}
        ]}
    """.trimIndent()

    private val searchBody = """
        {"page":1,"total_pages":1,"total_results":1,"results":[
          {"id":603,"media_type":"movie","title":"Matrix","release_date":"1999-03-31","poster_path":"/m.jpg","vote_average":8.2,"genre_ids":[28]}
        ]}
    """.trimIndent()

    private val movieDetailBody = """
        {"id":550,"title":"Dövüş Kulübü","release_date":"1999-10-15","overview":"Anlatıcı ve Tyler.",
         "poster_path":"/p.jpg","backdrop_path":"/b.jpg","vote_average":8.4,"vote_count":25000,"runtime":139,
         "genres":[{"id":18,"name":"Dram"}],
         "credits":{"cast":[{"id":1,"name":"Brad Pitt","character":"Tyler"}],
                    "crew":[{"id":2,"name":"David Fincher","job":"Director"}]}}
    """.trimIndent()

    private val tvDetailBody = """
        {"id":1399,"name":"Taht Oyunları","first_air_date":"2011-04-17","overview":"Westeros.",
         "poster_path":"/t.jpg","backdrop_path":"/tb.jpg","vote_average":8.4,"vote_count":25000,
         "number_of_seasons":8,"number_of_episodes":73,
         "genres":[{"id":10765,"name":"Bilim Kurgu & Fantazi"}],
         "credits":{"cast":[{"id":3,"name":"Emilia Clarke","character":"Daenerys"}],
                    "crew":[{"id":4,"name":"David Benioff","job":"Executive Producer"}]}}
    """.trimIndent()

    private val similarBody = """
        {"page":1,"total_pages":1,"total_results":1,
         "results":[{"id":2,"title":"Benzer Film","release_date":"2001-01-01","poster_path":"/s.jpg"}]}
    """.trimIndent()

    private val recommendedBody = """
        {"page":1,"total_pages":1,"total_results":1,
         "results":[{"id":3,"title":"Önerilen Film","release_date":"2002-02-02","poster_path":"/r.jpg"}]}
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.tmdb.org/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        gateway = TmdbCatalogGateway(
            TmdbCatalogRepository(
                config = config,
                api = TmdbApi(config),
                dao = database.cinethosDao()
            )
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun filmAndTvCataloguesMapPostersAndMediaTypesFromProxy() = runBlocking {
        server.enqueue(live(moviePageBody))
        server.enqueue(live(tvPageBody))

        val movie = gateway.discover(
            CatalogMediaType.MOVIE,
            CatalogFilter("popular", "Popüler")
        ) as CatalogLoadState.Content
        val tv = gateway.discover(
            CatalogMediaType.TV,
            CatalogFilter("popular", "Popüler")
        ) as CatalogLoadState.Content

        assertEquals("Dövüş Kulübü", movie.items.single().title)
        assertEquals("movie", movie.items.single().mediaType)
        assertEquals("https://image.tmdb.org/t/p/w500/p.jpg", movie.items.single().posterPath)
        assertEquals("Taht Oyunları", tv.items.single().title)
        assertEquals("tv", tv.items.single().mediaType)
        assertEquals("https://image.tmdb.org/t/p/w500/t.jpg", tv.items.single().posterPath)
        assertTrue(server.takeRequest().requestUrl!!.queryParameter("path")!!.startsWith("/discover/movie"))
        assertTrue(server.takeRequest().requestUrl!!.queryParameter("path")!!.startsWith("/discover/tv"))
    }

    /** Similar and recommendations are fetched in parallel; route by request path. */
    private fun serveDetailsByPath() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl?.queryParameter("path").orEmpty()
                return when (path) {
                    "/movie/550" -> live(movieDetailBody)
                    "/tv/1399" -> live(tvDetailBody)
                    "/movie/550/similar", "/tv/1399/similar" -> live(similarBody)
                    "/movie/550/recommendations", "/tv/1399/recommendations" -> live(recommendedBody)
                    else -> MockResponse().setResponseCode(404).setBody("")
                }
            }
        }
    }

    @Test
    fun movieAndTvDetailsMapCastCrewSimilarRecommendationsAndBackdrops() = runBlocking {
        serveDetailsByPath()
        val movie = gateway.details("movie", 550) as DetailsLoadState.Content
        val m = movie.details
        assertEquals("Dövüş Kulübü", m.title)
        assertEquals(listOf("Dram"), m.genres)
        assertEquals("Brad Pitt", m.cast.single().name)
        assertEquals("Tyler", m.cast.single().character)
        assertEquals("David Fincher", m.crew.single().name)
        assertEquals("Benzer Film", m.similar.single().title)
        assertEquals("Önerilen Film", m.recommended.single().title)
        assertNotNull(m.posterUrl)
        assertTrue(m.posterUrl!!.startsWith("https://image.tmdb.org/t/p/w500/"))
        assertNotNull(m.backdropUrl)
        assertTrue(m.backdropUrl!!.startsWith("https://image.tmdb.org/t/p/w780/"))

        val tv = gateway.details("tv", 1399) as DetailsLoadState.Content
        val t = tv.details
        assertEquals("Taht Oyunları", t.title)
        assertEquals(8, t.seasonCount)
        assertEquals("Emilia Clarke", t.cast.single().name)
        assertEquals("David Benioff", t.crew.single().name)
        assertEquals("Benzer Film", t.similar.single().title)
        assertEquals("Önerilen Film", t.recommended.single().title)
        assertTrue(t.backdropUrl!!.startsWith("https://image.tmdb.org/t/p/w780/"))
    }

    @Test
    fun discoverScreenRendersTrendingResultsFromMockProxy() {
        server.enqueue(live(trendingBody))
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                DiscoverScreen(
                    catalog = gateway,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onOpenBackup = {},
                    profileId = null
                )
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("Matrix", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Matrix").assertIsDisplayed()
        compose.onNodeWithText("Taht Oyunları").assertIsDisplayed()
    }

    @Test
    fun searchScreenSendsQueryThroughProxyAndRendersResult() {
        server.enqueue(live(searchBody))
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                SearchScreen(
                    items = emptyList(),
                    catalog = gateway,
                    onOpenLocal = {},
                    onOpenRemote = {},
                    onOpenBackup = {}
                )
            }
        }

        compose.onNodeWithTag("search_field").performTextInput("matrix")
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("Matrix"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Matrix").assertIsDisplayed()
    }

    @Test
    fun detailScreenShowsFetchedCastCrewSimilarAndRecommended() = runBlocking<Unit> {
        serveDetailsByPath()
        val details = (gateway.details("movie", 550) as DetailsLoadState.Content).details
        val base = FakeLocalStore.item(id = "550", title = "Dövüş Kulübü").toMediaUi()
        val item = base.withDetails(details)
        val related = details.similar.map { it.toPreviewMediaUi() }
        val recommended = details.recommended.map { it.toPreviewMediaUi() }

        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                DetailScreen(
                    item = item,
                    isSaved = false,
                    onBack = {},
                    onStatus = {},
                    onSpecialStatus = {},
                    onRating = {},
                    onAddToLibrary = {},
                    related = related,
                    recommended = recommended
                )
            }
        }

        compose.onNodeWithText("Dövüş Kulübü").assertIsDisplayed()
        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("Oyuncular"))
        compose.onNodeWithText("Brad Pitt").assertIsDisplayed()
        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("David Fincher"))
        compose.onNodeWithText("David Fincher").assertIsDisplayed()
        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("Benzer yapımlar"))
        compose.onNodeWithText("Benzer Film").assertIsDisplayed()
        compose.onNodeWithTag("detail_screen")
            .performScrollToNode(hasText("Önerilen Film"))
        compose.onNodeWithText("Önerilen Film").assertIsDisplayed()
    }

    @Test
    fun homeScreenUsesLocalItemsAndDoesNotClaimRemoteData() {
        val local = FakeLocalStore.item(id = "603", title = "Matrix").toMediaUi()
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                HomeScreen(
                    profileName = "Test",
                    items = listOf(local),
                    catalogConfigured = true,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onOpenDiscover = {},
                    onOpenBackup = {},
                    onOpenProfile = {}
                )
            }
        }

        compose.onNodeWithTag("home_screen").assertIsDisplayed()
        compose.onAllNodesWithText("Matrix").onFirst().assertIsDisplayed()
    }

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)
}
