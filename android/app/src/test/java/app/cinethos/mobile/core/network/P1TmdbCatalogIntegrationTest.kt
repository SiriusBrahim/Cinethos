package app.cinethos.mobile.core.network

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.contract.SeasonLoadState
import app.cinethos.mobile.ui.contract.TmdbCatalogGateway
import app.cinethos.mobile.ui.contract.filterCatalogByYearAndVote
import app.cinethos.mobile.ui.model.MediaUi
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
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
 * P1 — TMDB katalog entegrasyonu sözleşme testleri.
 *
 * Bu testler gerçek TMDB ağına çıkmaz; MockWebServer + Room kullanır. Canlı
 * proxy doğrulaması ayrı bir testtir (`TmdbLiveIntegrationTest`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class P1TmdbCatalogIntegrationTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var repository: TmdbCatalogRepository
    private lateinit var gateway: TmdbCatalogGateway
    private var seasonStatus: Int = 200
    private var seasonSource: String = "live"
    private var detailsMode: String = "live"

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val mapper = TmdbMapper(
        TmdbConfig(baseUrl = "https://proxy.example", imageBaseUrl = "https://image.example/t/p/")
    )

    private val discoverBody = """
        {"page":1,"total_pages":3,"total_results":60,"results":[
          {"id":550,"title":"Dövüş Kulübü","release_date":"1999-10-15","poster_path":"/p.jpg",
           "vote_average":8.4,"genre_ids":[18]},
          {"id":603,"title":"Matrix","release_date":"1999-03-31","poster_path":"/m.jpg",
           "vote_average":8.2,"genre_ids":[28]}
        ]}
    """.trimIndent()

    private val searchPage2Body = """
        {"page":2,"total_pages":3,"total_results":60,"results":[
          {"id":604,"media_type":"movie","title":"Matrix Reloaded","release_date":"2003-05-15",
           "vote_average":7.0,"genre_ids":[28]}
        ]}
    """.trimIndent()

    private val seasonBody = """
        {"id":3624,"name":"1. Sezon","season_number":1,"overview":"Kuzey efsaneleri.",
         "air_date":"2011-04-17","poster_path":"/s1.jpg","episodes":[
           {"id":63056,"name":"Kış Geliyor","episode_number":1,"season_number":1,
            "air_date":"2011-04-17","still_path":"/e1.jpg","runtime":62,"vote_average":8.0,
            "overview":"Westeros'a yolculuk."},
           {"id":63057,"name":"Kraliyet Yolu","episode_number":2,"season_number":1,
            "air_date":"2011-04-24","runtime":56,"vote_average":8.2}
         ]}
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl?.queryParameter("path").orEmpty()
                return when {
                    path == "/discover/movie" -> live(discoverBody)
                    path == "/discover/tv" -> live(discoverBody)
                    path == "/search/multi" -> {
                        val page = request.requestUrl?.queryParameter("page") ?: "1"
                        if (page == "2") live(searchPage2Body) else live(
                            """{"page":1,"total_pages":3,"total_results":60,"results":[
                                {"id":603,"media_type":"movie","title":"Matrix","release_date":"1999-03-31","vote_average":8.2,"genre_ids":[28]}
                            ]}"""
                        )
                    }
                    path.startsWith("/tv/1399/season/") -> when {
                        seasonStatus != 200 -> MockResponse().setResponseCode(seasonStatus).setBody("")
                        else -> MockResponse().setResponseCode(200)
                            .setHeader("X-CineTrack-Source", seasonSource)
                            .setBody(seasonBody)
                    }
                    path == "/tv/1399" -> when (detailsMode) {
                        "401" -> MockResponse().setResponseCode(401).setBody("")
                        else -> live(
                            """{"id":1399,"name":"Taht Oyunları","first_air_date":"2011-04-17",
                                "number_of_seasons":1,"number_of_episodes":2,"seasons":[]}"""
                        )
                    }
                    path == "/tv/1399/similar" || path == "/tv/1399/recommendations" ->
                        live("""{"page":1,"total_pages":1,"total_results":0,"results":[]}""")
                    else -> MockResponse().setResponseCode(404).setBody("")
                }
            }
        }
        server.start()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        val config = proxyConfig()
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
    fun `movie details map original title, countries, languages, companies and directors`() {
        val dto = json.decodeFromString(
            TmdbDetailsDto.serializer(),
            """
            {
              "id": 550, "title": "Dövüş Kulübü", "original_title": "Fight Club",
              "tagline": "Kaos.", "status": "Released", "release_date": "1999-10-15",
              "runtime": 139, "vote_average": 8.4, "poster_path": "/p.jpg", "backdrop_path": "/b.jpg",
              "genres": [{"id": 18, "name": "Dram"}],
              "production_companies": [{"id": 1, "name": "Fox 2000 Pictures"}],
              "production_countries": [{"iso_3166_1": "US", "name": "Amerika Birleşik Devletleri"}],
              "spoken_languages": [{"iso_639_1": "en", "english_name": "English", "name": "İngilizce"}],
              "credits": {"cast": [{"id": 1, "name": "Brad Pitt", "character": "Tyler"}],
                "crew": [{"id": 2, "name": "Diğer", "job": "Editor"},
                         {"id": 3, "name": "David Fincher", "job": "Director"}]}
            }
            """.trimIndent()
        )
        val details = mapper.details(dto, "movie")
        assertEquals("Fight Club", details.originalTitle)
        assertEquals("Dövüş Kulübü", details.title)
        assertEquals(listOf("Amerika Birleşik Devletleri"), details.countries)
        assertEquals(listOf("İngilizce"), details.languages)
        assertEquals(listOf("Fox 2000 Pictures"), details.productionCompanies)
        assertEquals(listOf("David Fincher"), details.directors.map { it.name })
        assertEquals("Kaos.", details.tagline)
        assertEquals("Released", details.status)
        assertEquals(1999, details.year)
        assertEquals(139, details.runtimeMinutes)
        assertEquals("https://image.example/t/p/w500/p.jpg", details.posterUrl)
        assertEquals("https://image.example/t/p/w780/b.jpg", details.backdropUrl)
    }

    @Test
    fun `tv details map original name, creators, dates, seasons and last air date`() {
        val dto = json.decodeFromString(
            TmdbDetailsDto.serializer(),
            """
            {
              "id": 1399, "name": "Taht Oyunları", "original_name": "Game of Thrones",
              "first_air_date": "2011-04-17", "last_air_date": "2019-05-19",
              "number_of_seasons": 8, "number_of_episodes": 73, "status": "Ended",
              "created_by": [{"id": 9813, "name": "David Benioff"}, {"id": 228068, "name": "D. B. Weiss"}],
              "seasons": [
                {"id": 3624, "name": "1. Sezon", "season_number": 1, "episode_count": 10,
                 "air_date": "2011-04-17", "poster_path": "/s1.jpg"},
                {"id": 3625, "name": "2. Sezon", "season_number": 2, "episode_count": 10}
              ],
              "credits": {"cast": [], "crew": [{"id": 1, "name": "Yönetmen", "job": "Director"}]}
            }
            """.trimIndent()
        )
        val details = mapper.details(dto, "tv")
        assertEquals("Game of Thrones", details.originalTitle)
        assertEquals("Taht Oyunları", details.title)
        assertEquals(2011, details.year)
        assertEquals("2011-04-17", details.firstAirDate)
        assertEquals("2019-05-19", details.lastAirDate)
        assertEquals(8, details.seasonCount)
        assertEquals(73, details.numberOfEpisodes)
        assertEquals(listOf("David Benioff", "D. B. Weiss"), details.createdBy)
        assertEquals(2, details.seasons.size)
        assertEquals(10, details.seasons.first().episodeCount)
        assertEquals("https://image.example/t/p/w342/s1.jpg", details.seasons.first().posterUrl)
    }

    @Test
    fun `details and season JSON survive encode and decode round trip`() {
        val detailsDto = json.decodeFromString(
            TmdbDetailsDto.serializer(),
            """{"id": 550, "title": "Film", "original_title": "Original", "countries": [],
                "production_countries": [{"iso_3166_1": "TR", "name": "Türkiye"}],
                "seasons": [{"season_number": 1, "name": "Sezon", "episode_count": 2}]}"""
        )
        val encoded = json.encodeToString(TmdbDetailsDto.serializer(), detailsDto)
        val decoded = json.decodeFromString(TmdbDetailsDto.serializer(), encoded)
        assertEquals("Original", decoded.originalTitle)
        assertEquals("Türkiye", decoded.productionCountries.single().name)
        assertEquals(2, decoded.seasons.single().episodeCount)

        val seasonDto = json.decodeFromString(TmdbSeasonDetailsDto.serializer(), seasonBody)
        val seasonEncoded = json.encodeToString(TmdbSeasonDetailsDto.serializer(), seasonDto)
        val seasonDecoded = json.decodeFromString(TmdbSeasonDetailsDto.serializer(), seasonEncoded)
        assertEquals(2, seasonDecoded.episodes.size)
        assertEquals("Kış Geliyor", seasonDecoded.episodes.first().name)
    }

    @Test
    fun `discover sends year and rating filters to allowed proxy parameters and paginates`() = runBlocking {
        val filter = CatalogFilter("popular", "Popüler", year = 1999, minVote = 8.0)
        val first = gateway.discover(CatalogMediaType.MOVIE, filter, genreId = 28)
            as CatalogLoadState.Content
        assertFalse(first.fromCache)
        assertEquals(2, first.items.size)
        assertTrue(first.hasMore)
        assertEquals(1, first.page)

        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("/api/tmdb", request.path!!.substringBefore('?'))
        assertEquals("/discover/movie", url.queryParameter("path"))
        assertEquals("28", url.queryParameter("with_genres"))
        assertEquals("1999-01-01", url.queryParameter("primary_release_date.gte"))
        assertEquals("1999-12-31", url.queryParameter("primary_release_date.lte"))
        assertEquals("8", url.queryParameter("vote_average.gte"))
        assertEquals("tr-TR", url.queryParameter("language"))
        assertNull("İstemci api_key göndermemeli.", url.queryParameter("api_key"))
        assertNull(request.getHeader("Authorization"))

        val second = gateway.discoverPage(CatalogMediaType.MOVIE, filter, page = 2, genreId = 28)
            as CatalogLoadState.Content
        assertEquals(1, second.page)
        assertEquals("2", server.takeRequest().requestUrl!!.queryParameter("page"))
    }

    @Test
    fun `tv discover uses first air date range for the year filter`() = runBlocking {
        gateway.discover(CatalogMediaType.TV, CatalogFilter("top_rated", "En yüksek puan", year = 2020))
        val url = server.takeRequest().requestUrl!!
        assertEquals("/discover/tv", url.queryParameter("path"))
        assertEquals("2020-01-01", url.queryParameter("first_air_date.gte"))
        assertEquals("2020-12-31", url.queryParameter("first_air_date.lte"))
        assertEquals("vote_average.desc", url.queryParameter("sort_by"))
    }

    @Test
    fun `search page two and cached search results are returned offline`() = runBlocking {
        val first = gateway.search("matrix", null) as SearchLoadState.Content
        assertEquals(1, first.page)
        assertTrue(first.hasMore)
        assertFalse(first.fromCache)

        val second = gateway.searchPage("matrix", null, 2) as SearchLoadState.Content
        assertEquals(2, second.page)
        assertEquals("Matrix Reloaded", second.items.single().title)

        // Aynı sayfa ikinci kez istenirken proxy kesilir: önbellekten gelir.
        server.shutdown()
        val cached = gateway.searchPage("matrix", null, 2) as SearchLoadState.Content
        assertTrue(cached.fromCache)
        assertEquals("Matrix Reloaded", cached.items.single().title)
    }

    @Test
    fun `season endpoint uses allowed path and maps episodes`() = runBlocking {
        val content = gateway.season(1399, 1) as SeasonLoadState.Content
        assertFalse(content.fromCache)
        assertEquals(1, content.season.seasonNumber)
        assertEquals(2, content.season.episodes.size)
        assertEquals("Kış Geliyor", content.season.episodes.first().name)
        assertEquals("https://image.example/t/p/w300/e1.jpg", content.season.episodes.first().stillUrl)
        assertEquals(62, content.season.episodes.first().runtimeMinutes)

        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("/api/tmdb", request.path!!.substringBefore('?'))
        assertEquals("/tv/1399/season/1", url.queryParameter("path"))
        assertEquals("tr-TR", url.queryParameter("language"))
        assertNull(url.queryParameter("append_to_response"))
        assertNull(url.queryParameter("api_key"))
    }

    @Test
    fun `season outage replays cache and unauthorized is never cached`() = runBlocking {
        val live = gateway.season(1399, 1) as SeasonLoadState.Content
        assertFalse(live.fromCache)

        seasonStatus = 503
        val cached = gateway.season(1399, 1) as SeasonLoadState.Content
        assertTrue(cached.fromCache)
        assertEquals(2, cached.season.episodes.size)

        seasonStatus = 200
        val fresh = gateway.season(1399, 2) as SeasonLoadState.Content
        assertFalse(fresh.fromCache)

        seasonStatus = 401
        val unauthorized = gateway.season(1399, 3)
        assertTrue(unauthorized is SeasonLoadState.Error)
        assertFalse(
            "Yetkisiz yanıt önbelleğe yazılmamalı.",
            database.cinethosDao().getCached("season:1399:3:tr-TR") != null
        )
    }

    @Test
    fun `cached catalog stays visible offline and is marked as not live`() = runBlocking {
        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"))
        server.shutdown()
        val cached = gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"))
            as CatalogLoadState.Content
        assertTrue(cached.fromCache)
        assertEquals(2, cached.items.size)
    }

    @Test
    fun `expired cache entries are pruned after a fresh catalog write`() = runBlocking {
        val dao = database.cinethosDao()
        dao.putCached(
            CatalogCacheEntity(
                cacheKey = "search:old:tr-TR:1",
                payloadJson = "{}",
                fetchedAt = 1L,
                mediaType = null,
                mediaId = null
            )
        )
        repository.discover("movie")
        assertNull("7 günden eski önbellek temizlenmeli.", dao.getCached("search:old:tr-TR:1"))
        assertTrue(dao.getCached("discover:movie:popularity.desc:tr-TR:1") != null)
    }

    @Test
    fun `catalog refresh and outage never change local user data`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val local = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("p1-user-data", 0)
        )
        val profile = local.createProfile("Profilim")
        val payload = """{"id":1399,"media_type":"tv","title":"Taht Oyunları","status":"watching",
            "personal_rating":9.5,"season_progress":{"1":1},"hidden":false}"""
        local.saveItem(profile.profileId, "tv", "1399", "Taht Oyunları", "watching", payload)
        local.setRating(local.getItem(profile.profileId, "tv", "1399")!!, 9.0)
        val before = local.getItem(profile.profileId, "tv", "1399")!!

        gateway.discover(CatalogMediaType.MOVIE, CatalogFilter("popular", "Popüler"))
        val season = gateway.season(1399, 1)
        assertTrue(season is SeasonLoadState.Content)

        seasonStatus = 503
        repository.discover("movie")
        repository.season(1399, 1)
        val details = repository.details("tv", 1399)
        assertTrue(details is CatalogResult.Success)

        val after = local.getItem(profile.profileId, "tv", "1399")!!
        assertEquals(before.status, after.status)
        assertEquals(9.0, after.personalRating!!, 0.001)
        assertEquals(before.payloadJson, after.payloadJson)
        assertEquals(1, database.cinethosDao().countProfiles())
        assertEquals(1, database.cinethosDao().countSavedItems(profile.profileId))
    }

    @Test
    fun `client year and vote filter is a safe fallback for loaded pages`() {
        val items = listOf(
            MediaUi(
                key = "movie:1", profileId = "", mediaType = "movie", mediaId = "1",
                title = "A", originalTitle = null, year = "1999", overview = "",
                tagline = null, posterPath = null, backdropPath = null, voteAverage = 8.4,
                genres = emptyList(), cast = emptyList(), runtimeMinutes = null,
                seasonCount = null, watchStatus = "", personalRating = null,
                specialStatus = null, updatedAt = null, releaseStatus = null
            ),
            MediaUi(
                key = "movie:2", profileId = "", mediaType = "movie", mediaId = "2",
                title = "B", originalTitle = null, year = "2020", overview = "",
                tagline = null, posterPath = null, backdropPath = null, voteAverage = 6.0,
                genres = emptyList(), cast = emptyList(), runtimeMinutes = null,
                seasonCount = null, watchStatus = "", personalRating = null,
                specialStatus = null, updatedAt = null, releaseStatus = null
            )
        )
        assertEquals(listOf("A"), filterCatalogByYearAndVote(items, 1999, 8.0).map { it.title })
        assertEquals(listOf("A", "B"), filterCatalogByYearAndVote(items, null, null).map { it.title })
        assertEquals(listOf("B"), filterCatalogByYearAndVote(items, null, 5.0).map { it.title }.drop(1))
    }

    private fun proxyConfig() = TmdbConfig(
        baseUrl = server.url("/").toString().trimEnd('/'),
        imageBaseUrl = "https://image.example/t/p/",
        keylessProxy = true,
        allowInsecureLoopbackForTests = true
    )

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)
}
