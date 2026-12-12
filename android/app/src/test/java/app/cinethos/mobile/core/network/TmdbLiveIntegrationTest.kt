package app.cinethos.mobile.core.network

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import kotlinx.coroutines.runBlocking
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
 * LIVE TMDB verification. Skipped automatically when no credential is present,
 * so the default offline test run never depends on the network.
 *
 * Credentials reach this class through the Gradle test task system properties
 * (`-Dtmdb.apiKey` / `-Dtmdb.readToken`), which CI fills from the
 * `TMDB_API_KEY` GitHub Actions secret. They are never written to BuildConfig,
 * the APK, a log line or an assertion message.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbLiveIntegrationTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: TmdbCatalogRepository

    @Before
    fun setUp() {
        assumeTrue(
            "TMDB_API_KEY / TMDB_READ_TOKEN verilmedi: canlı test atlandı.",
            LiveCredentials.isConfigured
        )
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = TmdbCatalogRepository(
            config = LiveCredentials.config(),
            api = TmdbApi(LiveCredentials.config()),
            dao = database.cinethosDao()
        )
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun credentialsAuthenticateAndPopularMoviesLoad() = runBlocking {
        val page = success(repository.discover("movie", sortBy = "popularity.desc"))
        assertFalse("Live call must not be served from cache.", page.fromCache)
        assertTrue("Popular movies must return results.", page.data.items.size >= 5)
        assertTrue(page.data.items.all { it.title.isNotBlank() })
        assertTrue(page.data.totalPages > 1)
        assertNotNull(page.data.items.first().posterUrl)
        assertTrue(page.data.items.first().posterUrl!!.startsWith("https://image.tmdb.org/t/p/"))
    }

    @Test
    fun popularTvLoads() = runBlocking {
        val page = success(repository.discover("tv", sortBy = "popularity.desc"))
        assertTrue(page.data.items.size >= 5)
        assertTrue(page.data.items.all { it.mediaType == "tv" })
        assertTrue(page.data.items.all { it.title.isNotBlank() })
    }

    @Test
    fun topRatedContentLoads() = runBlocking {
        val movies = success(repository.discover("movie", sortBy = "vote_average.desc"))
        val tv = success(repository.discover("tv", sortBy = "vote_average.desc"))
        assertTrue(movies.data.items.isNotEmpty())
        assertTrue(tv.data.items.isNotEmpty())
        assertTrue(movies.data.items.first().voteAverage!! > 0.0)
    }

    @Test
    fun nowPlayingAndUpcomingMovieWindowsLoad() = runBlocking {
        val nowPlaying = success(repository.discover("movie", sortBy = "primary_release_date.desc"))
        val upcoming = success(repository.discover("movie", sortBy = "primary_release_date.asc"))
        assertTrue(nowPlaying.data.items.isNotEmpty())
        assertTrue(upcoming.data.items.isNotEmpty())
    }

    @Test
    fun movieAndTvSearchWork() = runBlocking {
        val movieSearch = success(repository.search("matrix"))
        assertTrue(movieSearch.data.items.any { it.mediaType == "movie" })

        val tvSearch = success(repository.search("game of thrones"))
        assertTrue(tvSearch.data.items.any { it.mediaType == "tv" })
    }

    @Test
    fun detailsLoadForMovieAndTv() = runBlocking {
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
    fun pagingReturnsTheNextPage() = runBlocking {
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

    private fun <T> success(result: CatalogResult<T>): CatalogResult.Success<T> {
        if (result is CatalogResult.Failure) {
            throw AssertionError("TMDB live call failed: ${result.error.userMessage}")
        }
        return result as CatalogResult.Success<T>
    }
}

/** Reads the credential from the test JVM only; never persisted anywhere. */
object LiveCredentials {
    private val apiKey: String =
        (System.getProperty("tmdb.apiKey") ?: System.getenv("TMDB_API_KEY") ?: "").trim()
    private val readToken: String =
        (System.getProperty("tmdb.readToken") ?: System.getenv("TMDB_READ_TOKEN") ?: "").trim()

    val isConfigured: Boolean get() = apiKey.isNotEmpty() || readToken.isNotEmpty()

    fun config(): TmdbConfig = TmdbConfig(
        apiKey = apiKey,
        readToken = readToken,
        baseUrl = "https://api.themoviedb.org/3/",
        imageBaseUrl = "https://image.tmdb.org/t/p/"
    )
}
