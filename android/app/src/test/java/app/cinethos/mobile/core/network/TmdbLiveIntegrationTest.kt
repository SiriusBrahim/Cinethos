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

        val tv = success(repository.details("tv", 1399))
        assertEquals(1399L, tv.data.id)
        assertTrue(tv.data.title.isNotBlank())
        assertTrue(tv.data.seasonCount!! > 0)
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

    @Test
    fun invalidCredentialIsRejectedWithoutLeakingIt() = runBlocking {
        // Bu test proxy'yi değil, istemcinin hata eşlemesini doğrular. Sahte
        // anahtarla doğrudan TMDB'ye gider; 401 beklenir.
        val invalid = TmdbConfig(
            apiKey = "00000000000000000000000000000000",
            readToken = "",
            baseUrl = "https://api.themoviedb.org/3/",
            imageBaseUrl = "https://image.tmdb.org/t/p/"
        )
        val broken = TmdbCatalogRepository(
            config = invalid,
            api = TmdbApi(invalid),
            dao = database.cinethosDao()
        )

        val result = broken.discover("movie") as CatalogResult.Failure
        assertTrue("Invalid key must map to Unauthorized.", result.error is CatalogError.Unauthorized)
        assertFalse(result.error.userMessage.contains(invalid.apiKey))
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
        apiKey = "",
        readToken = "",
        baseUrl = baseUrl,
        imageBaseUrl = "https://image.tmdb.org/t/p/",
        keylessProxy = true
    )
}
