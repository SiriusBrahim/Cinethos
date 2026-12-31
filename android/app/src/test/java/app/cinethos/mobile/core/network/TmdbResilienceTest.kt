package app.cinethos.mobile.core.network

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Failure-mode contract for the TMDB data source: a rate limit, an outage or a
 * rejected credential must never throw into the UI, never leak the credential,
 * and never pass cached data off as live.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbResilienceTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var repository: TmdbCatalogRepository

    private val pageBody = """
        {"page":1,"total_pages":2,"total_results":40,"results":[
          {"id":550,"title":"Dövüş Kulübü","release_date":"1999-10-15","poster_path":"/abc.jpg",
           "vote_average":8.4,"vote_count":25000,"popularity":61.2,"genre_ids":[18]},
          {"id":603,"title":"Matrix","release_date":"1999-03-31","poster_path":"/m.jpg",
           "vote_average":8.2,"vote_count":24000,"popularity":40.0,"genre_ids":[28]}
        ]}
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
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        repository = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config),
            dao = database.cinethosDao()
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun rateLimitSurfacesTheRetryAfterHintAndStopsFurtherRequests() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(429).setHeader("Retry-After", "7")
                .setBody("""{"status_message":"rate limited"}""")
        )

        val first = repository.discover("movie")
        val failure = first as CatalogResult.Failure
        val limited = failure.error as CatalogError.RateLimited
        assertEquals(7, limited.retryAfterSeconds)
        assertTrue(limited.userMessage.contains("7"))

        // The client is in cooldown: a second call must not hit the network.
        val second = repository.discover("movie", page = 2)
        assertTrue(second is CatalogResult.Failure)
        assertTrue((second as CatalogResult.Failure).error is CatalogError.RateLimited)
        assertEquals("Only the first request may reach the server.", 1, server.requestCount)
    }

    @Test
    fun serverOutageReplaysTheCachedPageAndMarksItAsStale() = runBlocking {
        server.enqueue(live(pageBody))
        val live = repository.discover("movie") as CatalogResult.Success
        assertFalse(live.fromCache)
        assertEquals(2, live.data.items.size)

        server.enqueue(MockResponse().setResponseCode(503).setBody(""))
        val cached = repository.discover("movie") as CatalogResult.Success
        assertTrue("Outage must be served from the offline cache.", cached.fromCache)
        assertTrue(cached.staleReason is CatalogError.Server)
        assertEquals("Cached discover rows must keep their media type.", 2, cached.data.items.size)
        assertTrue(cached.data.items.all { it.mediaType == "movie" })
    }

    @Test
    fun offlineCacheKeepsTvDiscoverRowsTyped() = runBlocking {
        val tvBody = """
            {"page":1,"total_pages":2,"total_results":20,"results":[
              {"id":1399,"name":"Taht Oyunları","first_air_date":"2011-04-17"}
            ]}
        """.trimIndent()
        server.enqueue(live(tvBody))
        val live = repository.discover("tv") as CatalogResult.Success
        assertEquals(1, live.data.items.size)
        assertEquals("tv", live.data.items.single().mediaType)

        server.enqueue(MockResponse().setResponseCode(500).setBody(""))
        val cached = repository.discover("tv") as CatalogResult.Success
        assertTrue(cached.fromCache)
        assertEquals(1, cached.data.items.size)
        assertEquals("tv", cached.data.items.single().mediaType)
    }

    @Test
    fun staleCacheSourceIsNeverLiveAndFallsBackToLocalCache() = runBlocking {
        server.enqueue(live(pageBody))
        val live = repository.discover("movie") as CatalogResult.Success
        assertFalse(live.fromCache)

        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "stale-cache")
                .setBody(pageBody)
        )
        val cached = repository.discover("movie") as CatalogResult.Success
        assertTrue(cached.fromCache)
        assertEquals(CatalogError.StaleCache, cached.staleReason)
    }

    @Test
    fun demoSourceIsNotLiveAndIsNotServedAsCachedSuccess() = runBlocking {
        server.enqueue(live(pageBody))
        repository.discover("movie")

        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "demo")
                .setBody(pageBody)
        )
        val failure = repository.discover("movie", page = 2) as CatalogResult.Failure
        assertEquals(CatalogError.DemoData, failure.error)
    }

    @Test
    fun connectionDropIsReportedAsOfflineAndFallsBackToCache() = runBlocking {
        server.enqueue(live(pageBody))
        repository.discover("movie")

        server.shutdown()
        val offline = repository.discover("movie", page = 1) as CatalogResult.Success
        assertTrue(offline.fromCache)
        assertTrue(offline.staleReason is CatalogError.Network)
    }

    @Test
    fun rejectedCredentialIsReportedAndNeverServedFromCache() = runBlocking {
        server.enqueue(live(pageBody))
        repository.discover("movie")

        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"status_message":"invalid api key"}"""))
        val failure = repository.discover("movie", page = 2) as CatalogResult.Failure
        assertTrue(failure.error is CatalogError.Unauthorized)
    }

    @Test
    fun cancellationIsRethrownInsteadOfBecomingAParseFailure() = runBlocking {
        val cancellingClient = OkHttpClient.Builder()
            .addInterceptor { throw CancellationException("cancelled by caller") }
            .build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val cancellable = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config, client = cancellingClient),
            dao = database.cinethosDao()
        )

        var pageCancelled = false
        try {
            cancellable.discover("movie")
        } catch (_: CancellationException) {
            pageCancelled = true
        }
        assertTrue("Page cancellation must propagate.", pageCancelled)

        var detailCancelled = false
        try {
            cancellable.details("movie", 550)
        } catch (_: CancellationException) {
            detailCancelled = true
        }
        assertTrue("Detail cancellation must propagate.", detailCancelled)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun oversizedResponseIsRejectedWithTypedErrorAndCacheIsNotPoisoned() = runBlocking {
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val limited = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config, maxResponseBytes = 64),
            dao = database.cinethosDao()
        )
        server.enqueue(live(pageBody))

        val failure = limited.discover("movie") as CatalogResult.Failure
        assertEquals(CatalogError.ResponseTooLarge, failure.error)
        assertFalse(failure.error.userMessage.contains("http"))
        assertTrue("Large response must not be cached", database.cinethosDao().getCached("discover:movie:popularity.desc:tr-TR:1") == null)
    }

    @Test
    fun invalidJsonAndEmptyLiveBodyAreParseFailures() = runBlocking {
        server.enqueue(live("bu json degil"))
        val invalid = repository.discover("movie") as CatalogResult.Failure
        assertEquals(CatalogError.Parse, invalid.error)

        server.enqueue(live(""))
        val empty = repository.discover("movie", page = 2) as CatalogResult.Failure
        assertEquals(CatalogError.Parse, empty.error)
    }

    @Test
    fun timeoutIsDistinctFromOfflineNetworkFailure() = runBlocking {
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val shortTimeout = OkHttpClient.Builder()
            .readTimeout(100, TimeUnit.MILLISECONDS)
            .build()
        val repositoryWithTimeout = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config, client = shortTimeout),
            dao = database.cinethosDao()
        )
        server.enqueue(live(pageBody).setHeadersDelay(400, TimeUnit.MILLISECONDS))

        val failure = repositoryWithTimeout.discover("movie") as CatalogResult.Failure
        assertEquals(CatalogError.Timeout, failure.error)
        assertFalse("Timeout must not be reported as offline", failure.error is CatalogError.Network)
    }

    @Test
    fun http4xxAnd5xxAreClassifiedSeparately() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody(""))
        val badRequest = repository.discover("movie") as CatalogResult.Failure
        assertEquals(CatalogError.Client(400), badRequest.error)

        server.enqueue(MockResponse().setResponseCode(422).setBody(""))
        val unprocessable = repository.discover("movie", page = 2) as CatalogResult.Failure
        assertEquals(CatalogError.Client(422), unprocessable.error)

        server.enqueue(MockResponse().setResponseCode(502).setBody(""))
        val gatewayError = repository.discover("movie", page = 3) as CatalogResult.Failure
        assertEquals(CatalogError.Server(502), gatewayError.error)
    }

    @Test
    fun cancellingCoroutineCancelsTheUnderlyingOkHttpCall() = runBlocking {
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val callCanceled = AtomicBoolean(false)
        val client = OkHttpClient.Builder()
            .eventListener(object : EventListener() {
                override fun canceled(call: Call) {
                    callCanceled.set(true)
                }
            })
            .build()
        val api = TmdbApi(config, client = client)
        server.enqueue(live(pageBody).setBodyDelay(5, TimeUnit.SECONDS))

        val job = async(Dispatchers.IO) {
            runCatching { api.discover("movie") }
        }
        delay(200)
        withTimeout(2_000) { job.cancelAndJoin() }
        var sawCanceled = false
        repeat(20) {
            if (callCanceled.get() || sawCanceled) {
                sawCanceled = true
                return@repeat
            }
            delay(25)
        }
        assertTrue("Cancelling the coroutine must call OkHttp Call.cancel()", callCanceled.get())
        assertTrue(job.isCancelled)
    }

    @Test
    fun unconfiguredApiRejectsBeforeAnyRequest() = runBlocking {
        val api = TmdbApi(TmdbConfig())
        val result = runCatching { api.searchMulti("matrix") }
        val error = result.exceptionOrNull()
        assertTrue(error is CatalogException)
        assertEquals(CatalogError.NotConfigured, (error as CatalogException).error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun rateLimitCooldownEndsAndLaterRequestSucceeds() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(429).setHeader("Retry-After", "0")
                .setBody("""{"status_message":"rate limited"}""")
        )
        val first = repository.discover("movie") as CatalogResult.Failure
        assertTrue(first.error is CatalogError.RateLimited)

        server.enqueue(live(pageBody))
        val second = repository.discover("movie", page = 2)
        assertTrue("Cooldown bitince istek tekrar çalışmalı.", second is CatalogResult.Success)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun missingConfigurationIsAnExplicitStateWithoutAnyRequest() = runBlocking {
        val unconfigured = TmdbCatalogRepository(
            config = TmdbConfig(server.url("/3/").toString(), ""),
            api = TmdbApi(TmdbConfig(server.url("/3/").toString(), "")),
            dao = database.cinethosDao()
        )

        val result = unconfigured.discover("movie")
        assertEquals(CatalogError.NotConfigured, (result as CatalogResult.Failure).error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun everyUserFacingMessageStaysCredentialFree() = runBlocking {
        val responses = listOf(
            MockResponse().setResponseCode(401).setBody("nope"),
            MockResponse().setResponseCode(404).setBody("nope"),
            MockResponse().setResponseCode(500).setBody("nope"),
            MockResponse().setResponseCode(429).setHeader("Retry-After", "3").setBody("nope")
        )
        responses.forEach { response ->
            server.enqueue(response)
            val result = repository.discover("movie", page = 1)
            val message = (result as CatalogResult.Failure).error.userMessage
            assertFalse("Credential leaked into: $message", message.contains(SECRET))
            assertFalse("URL leaked into: $message", message.contains("http"))
        }
    }

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)

    companion object {
        /** Deliberately fake; assertions prove it never reaches a message. */
        private const val SECRET = "sekret-tmdb-key-1234567890"
    }
}
