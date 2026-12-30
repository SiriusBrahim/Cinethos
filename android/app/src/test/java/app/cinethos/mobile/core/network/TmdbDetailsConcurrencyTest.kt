package app.cinethos.mobile.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * D: detail screen used to make similar + recommendations sequentially after
 * the base response. The interceptor below only lets both requests pass once
 * both are in flight; a sequential implementation would time out with a
 * maximum concurrency of 1 and fail the assertion.
 */
class TmdbDetailsConcurrencyTest {
    private lateinit var server: MockWebServer

    private val detailBody = """{"id":550,"title":"Film","release_date":"1999-10-15"}"""
    private val pageBody = """{"page":1,"total_pages":1,"total_results":0,"results":[]}"""

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl?.queryParameter("path").orEmpty()
                val body = if (path == "/movie/550") detailBody else pageBody
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("X-CineTrack-Source", "live")
                    .setBody(body)
            }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun similarAndRecommendationsRequestsOverlapInFlight() = runBlocking {
        val active = AtomicInteger(0)
        val maxActive = AtomicInteger(0)
        val bothArrived = CountDownLatch(2)
        val parallelPaths = AtomicReference(setOf("/movie/550/similar", "/movie/550/recommendations"))
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val path = chain.request().url.queryParameter("path").orEmpty()
                if (path in parallelPaths.get()) {
                    val current = active.incrementAndGet()
                    maxActive.updateAndGet { previous -> maxOf(previous, current) }
                    bothArrived.countDown()
                    bothArrived.await(800, TimeUnit.MILLISECONDS)
                    active.decrementAndGet()
                }
                chain.proceed(chain.request())
            }
            .build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val api = TmdbApi(config, client = client)

        val details = api.details("movie", 550)

        assertEquals(550L, details.id)
        assertEquals(
            "Similar and recommendations must be in flight together (max=$maxActive)",
            2,
            maxActive.get()
        )
        assertTrue(
            "Both parallel responses must be consumed",
            details.similar?.results.orEmpty().isEmpty() && details.recommendations?.results.orEmpty().isEmpty()
        )
        assertEquals(3, server.requestCount)
    }
}
