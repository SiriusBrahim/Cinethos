package app.cinethos.mobile.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** F: PII-free structured diagnostics and stable error-code classification. */
class CatalogDiagnosticsTest {
    private lateinit var server: MockWebServer
    private val events = mutableListOf<CatalogDiagnosticEvent>()
    private val sink = CatalogDiagnosticsSink { events += it }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun config() = TmdbConfig(
        baseUrl = server.url("/").toString().trimEnd('/'),
        imageBaseUrl = "https://image.example/t/p/",
        keylessProxy = true,
        allowInsecureLoopbackForTests = true
    )

    @Test
    fun successEventHasOnlyAllowlistedSafeFields() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "live")
                .setBody("""{"page":1,"results":[]}""")
        )
        val api = TmdbApi(
            config = config(),
            diagnostics = sink,
            requestIdFactory = { "req-1" }
        )

        api.discover("movie", page = 3, extra = mapOf("query" to "gizli-sorgu-degeri"))

        val event = events.single()
        assertEquals("req-1", event.requestId)
        assertEquals("discover", event.endpointClass)
        assertEquals(200, event.status)
        assertEquals("live", event.source)
        assertNull(event.errorCode)
        assertTrue(event.durationMs >= 0)
        assertFalse(event.rateLimited)
        val fields = event.toSafeFields()
        assertEquals(
            setOf("requestId", "endpointClass", "status", "source", "errorCode", "durationMs", "rateLimited"),
            fields.keys
        )
        val serialized = fields.toString()
        assertFalse("URL must not appear in diagnostics", serialized.contains("http"))
        assertFalse("Query value must not appear in diagnostics", serialized.contains("gizli-sorgu-degeri"))
        assertFalse("Path must not appear in diagnostics", serialized.contains("discover/movie"))
    }

    @Test
    fun failureEventCarriesStableErrorCodeWithoutUpstreamBody() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(503)
                .setHeader("X-CineTrack-Source", "error")
                .setBody("""{"status_message":"upstream secret-key-123 https://api.themoviedb.org"}""")
        )
        val api = TmdbApi(config = config(), diagnostics = sink, requestIdFactory = { "req-2" })

        var error: CatalogError? = null
        try {
            api.get("movie/550")
        } catch (exception: CatalogException) {
            error = exception.error
        }

        assertTrue(error is CatalogError.Server)
        val event = events.single()
        assertEquals("details", event.endpointClass)
        assertEquals(503, event.status)
        assertEquals("server_error", event.errorCode)
        val serialized = event.toSafeFields().toString()
        assertFalse(serialized.contains("secret-key-123"))
        assertFalse(serialized.contains("api.themoviedb.org"))
    }

    @Test
    fun everyErrorCategoryHasItsOwnCodeAndSafeMessage() {
        val errors = listOf(
            CatalogError.NotConfigured,
            CatalogError.Unauthorized,
            CatalogError.DemoData,
            CatalogError.StaleCache,
            CatalogError.AccessProtected,
            CatalogError.NotFound,
            CatalogError.RateLimited(5),
            CatalogError.Server(500),
            CatalogError.Client(400),
            CatalogError.Network(offline = true),
            CatalogError.Network(offline = false),
            CatalogError.Timeout,
            CatalogError.Parse,
            CatalogError.ResponseTooLarge,
            CatalogError.UnexpectedSource("html")
        )
        val codes = errors.map { it.code }
        assertEquals("Her hata kategorisi ayrı kod taşmalı", codes.size, codes.toSet().size)
        errors.forEach { error ->
            assertTrue("Kullanıcı mesajı boş olmamalı: ${error.code}", error.userMessage.isNotBlank())
            assertFalse("Mesaj URL içermemeli: ${error.code}", error.userMessage.contains("http"))
            assertFalse("Mesaj stack trace içermemeli: ${error.code}", error.userMessage.contains("Exception"))
        }
    }

    @Test
    fun endpointClassifierNeverLeaksPathsOrQueryValues() {
        assertEquals("discover", classifyCatalogEndpoint("/discover/movie?query=secret"))
        assertEquals("search", classifyCatalogEndpoint("search/multi"))
        assertEquals("trending", classifyCatalogEndpoint("/trending/all/week"))
        assertEquals("details", classifyCatalogEndpoint("/movie/550"))
        assertEquals("related", classifyCatalogEndpoint("/tv/1399/similar"))
        assertEquals("genres", classifyCatalogEndpoint("/genre/tv/list"))
        assertEquals("season", classifyCatalogEndpoint("/tv/1399/season/1"))
        assertEquals("other", classifyCatalogEndpoint("/account/123?api_key=secret"))
        assertNotNull(classifyCatalogEndpoint("/unknown/secret-value"))
    }
}
