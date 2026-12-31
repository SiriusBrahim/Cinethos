package app.cinethos.mobile.core.network

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * CANLI TMDB doğrulaması — yalnız **proxy** üzerinden.
 *
 * Bu sınıf gerçek ağa çıkar. İstemci gibi davranır: kimlik göndermez,
 * `/api/tmdb?path=...` sözleşmesini kullanır. Anahtar sunucuda kalır.
 *
 * Çalışma koşulu:
 *  - `TMDB_PROXY_BASE_URL` (veya `-Dtmdb.proxyBaseUrl`) verilmiş olmalı.
 *  - Varsayılan davranış: adres yoksa test atlanır (SKIPPED).
 *  - `-PtmdbLiveRequire=true` (veya `-Dtmdb.liveRequire=true`): adres yoksa
 *    test atlanmaz, **başarısız** olur. CI canlı işi bu bayrağı kullanır;
 *    böylece atlama sessiz bir başarı gibi raporlanmaz.
 *
 * Bu sınıf MockWebServer testleriyle karıştırılmamalıdır: çevrimdışı proxy
 * sözleşmesi `TmdbProxyModeTest` içinde ve her zaman koşar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbLiveIntegrationTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: TmdbCatalogRepository

    @Before
    fun setUp() {
        if (LiveProxy.requireConfigured) {
            assertTrue(
                "TMDB_PROXY_BASE_URL verilmedi. Canlı proxy testi zorunlu modda atlanamaz.",
                LiveProxy.isConfigured
            )
        } else {
            assumeTrue(
                "TMDB_PROXY_BASE_URL verilmedi: canlı proxy testi atlandı.",
                LiveProxy.isConfigured
            )
        }
        val config = LiveProxy.config()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config),
            dao = database.cinethosDao()
        )
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun proxyReportsConfiguredLiveSource() {
        val response = okhttpCall(LiveProxy.statusUrl)
        assertEquals(200, response.first)
        val json = Json.parseToJsonElement(response.second) as JsonObject
        assertEquals(
            "Proxy canlı TMDB anahtarıyla yapılandırılmış olmalı.",
            "true",
            json["configured"]?.jsonPrimitive?.content
        )
        assertEquals(
            "Proxy kaynağı 'live' olmalı; demo veya hata kabul edilmez.",
            "live",
            json["source"]?.jsonPrimitive?.content
        )
    }

    @Test
    fun popularMoviesLoadThroughProxy() = runBlocking {
        val page = success(repository.discover("movie", sortBy = "popularity.desc"))
        assertFalse("Canlı yanıt önbellekten gelmemeli.", page.fromCache)
        assertTrue("Popüler filmler sonuç döndürmeli.", page.data.items.size >= 5)
        assertTrue(page.data.items.all { it.title.isNotBlank() })
        assertTrue(page.data.totalPages > 1)
        assertNotNull(page.data.items.first().posterUrl)
        assertTrue(page.data.items.first().posterUrl!!.startsWith("https://image.tmdb.org/t/p/"))
    }

    @Test
    fun popularTvLoadsThroughProxy() = runBlocking {
        val page = success(repository.discover("tv", sortBy = "popularity.desc"))
        assertTrue(page.data.items.size >= 5)
        assertTrue(page.data.items.all { it.mediaType == "tv" })
        assertTrue(page.data.items.all { it.title.isNotBlank() })
    }

    @Test
    fun movieAndTvSearchWorkThroughProxy() = runBlocking {
        val movieSearch = success(repository.search("matrix"))
        assertTrue(movieSearch.data.items.any { it.mediaType == "movie" })

        val tvSearch = success(repository.search("game of thrones"))
        assertTrue(tvSearch.data.items.any { it.mediaType == "tv" })

        // P1-8: demo verisi canlı sayılmaz. Arama yanıtı demo işaretli gelseydi
        // repository bunu NotConfigured hatasına çevirir ve `success` düşerdi.
        assertTrue("Arama sonuçları boş olmamalı.", movieSearch.data.items.isNotEmpty())
    }

    @Test
    fun detailsLoadThroughProxy() = runBlocking {
        val movie = success(repository.details("movie", 550))
        assertEquals(550L, movie.data.id)
        assertTrue(movie.data.title.isNotBlank())
        assertTrue(movie.data.genres.isNotEmpty())
        assertTrue(movie.data.cast.isNotEmpty())
        assertTrue(movie.data.runtimeMinutes!! > 0)
        assertTrue("Yönetmen bilgisi gelmeli.", movie.data.directors.isNotEmpty())
        assertFalse("Orijinal ad gelmeli.", movie.data.originalTitle.isNullOrBlank())
        assertTrue("Yapım şirketi gelmeli.", movie.data.productionCompanies.isNotEmpty())
        assertNotNull("Arka plan görseli gelmeli.", movie.data.backdropUrl)
        assertTrue(movie.data.backdropUrl!!.startsWith("https://image.tmdb.org/t/p/"))

        val tv = success(repository.details("tv", 1399))
        assertEquals(1399L, tv.data.id)
        assertTrue(tv.data.title.isNotBlank())
        assertTrue(tv.data.seasonCount!! > 0)
        assertTrue("Dizi yaratıcıları gelmeli.", tv.data.createdBy.isNotEmpty())
        assertTrue("Dizi sezon listesi gelmeli.", tv.data.seasons.isNotEmpty())
    }

    @Test
    fun tvSeasonsAndEpisodesLoadThroughProxy() = runBlocking {
        val tv = success(repository.details("tv", 1399))
        val firstSeason = tv.data.seasons.first { it.seasonNumber == 1 }
        assertEquals(1, firstSeason.seasonNumber)

        val season = success(repository.season(1399, 1))
        assertFalse("Canlı sezon yanıtı önbellekten gelmemeli.", season.fromCache)
        assertEquals(1, season.data.seasonNumber)
        assertTrue("Sezon bölüm listesi boş olmamalı.", season.data.episodes.isNotEmpty())
        assertEquals(1, season.data.episodes.first().episodeNumber)
        assertTrue(season.data.episodes.all { it.name.isNotBlank() })
        assertTrue(
            "En az bir bölüm görseli TMDB görsel tabanından gelmeli.",
            season.data.episodes.any { it.stillUrl?.startsWith("https://image.tmdb.org/t/p/") == true }
        )
    }

    @Test
    fun filtersAndImagesLoadThroughProxy() = runBlocking {
        val movies = success(
            repository.discover(
                "movie",
                sortBy = "popularity.desc",
                extra = mapOf(
                    "with_genres" to "878",
                    "primary_release_date.gte" to "2010-01-01",
                    "primary_release_date.lte" to "2010-12-31",
                    "vote_average.gte" to "8"
                )
            )
        )
        assertFalse(movies.fromCache)
        assertTrue("Filtreli film listesi boş olmamalı.", movies.data.items.isNotEmpty())
        assertTrue(movies.data.items.all { it.releaseDate?.startsWith("2010-") == true })
        assertTrue(movies.data.items.all { (it.voteAverage ?: 0.0) >= 8.0 })
        val withPoster = movies.data.items.firstOrNull { it.posterUrl != null }
        assertNotNull("Poster URL'si olan bir film gelmeli.", withPoster)
        assertTrue(withPoster!!.posterUrl!!.startsWith("https://image.tmdb.org/t/p/"))

        val shows = success(
            repository.discover(
                "tv",
                sortBy = "popularity.desc",
                extra = mapOf(
                    "with_genres" to "18",
                    "first_air_date.gte" to "2011-01-01",
                    "first_air_date.lte" to "2011-12-31",
                    "vote_average.gte" to "8"
                )
            )
        )
        assertTrue("Filtreli dizi listesi boş olmamalı.", shows.data.items.isNotEmpty())
        assertTrue(shows.data.items.all { it.releaseDate?.startsWith("2011-") == true })
    }

    @Test
    fun pagingAdvancesThroughProxy() = runBlocking {
        val first = success(repository.discover("movie", page = 1))
        val second = success(repository.discover("movie", page = 2))
        assertEquals(2, second.data.page)
        val firstIds = first.data.items.map { it.id }.toSet()
        val secondIds = second.data.items.map { it.id }.toSet()
        assertTrue("Page 2 must not be empty.", secondIds.isNotEmpty())
        // Canlı TMDB sıralaması iki istek arasında birkaç sıra kayabiliyor; bu yüzden
        // kesişimin tamamen boş olması beklenmez. Sunucu page parametresini yok sayarsa
        // iki sayfa birebir aynı olur ve kesişim %100'e çıkar.
        val overlap = firstIds.intersect(secondIds)
        assertTrue(
            "Page 2 must advance past page 1 (overlap ${overlap.size}/${secondIds.size}).",
            overlap.size < secondIds.size / 2,
        )
    }

    private fun okhttpCall(url: String): Pair<Int, String> =
        OkHttpClient().newCall(Request.Builder().url(url).get().build()).execute().use { response ->
            response.code to response.body?.string().orEmpty()
        }

    private fun <T> success(result: CatalogResult<T>): CatalogResult.Success<T> {
        if (result is CatalogResult.Failure) {
            throw AssertionError("TMDB live call failed: ${result.error.userMessage}")
        }
        return result as CatalogResult.Success<T>
    }
}

/**
 * Canlı proxy yapılandırması. Değer yalnız test JVM'inden okunur; APK'ya ve
 * BuildConfig'e hiçbir anahtar yazılmaz.
 */
object LiveProxy {
    private val baseUrl: String =
        (System.getProperty("tmdb.proxyBaseUrl") ?: System.getenv("TMDB_PROXY_BASE_URL") ?: "")
            .trim()
            .trimEnd('/')

    val requireConfigured: Boolean =
        (System.getProperty("tmdb.liveRequire") ?: "false").trim().equals("true", ignoreCase = true)

    val isConfigured: Boolean get() = baseUrl.isNotEmpty()

    val statusUrl: String get() = "$baseUrl/${TmdbApi.STATUS_PATH}"

    fun config(): TmdbConfig = TmdbConfig(
        baseUrl = baseUrl,
        imageBaseUrl = "https://image.tmdb.org/t/p/",
        keylessProxy = true
    )
}
