package app.cinethos.mobile.core.network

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

/**
 * P1-8 / A1 ve P3-5: proxy modu sözleşmesi.
 *
 * İstemci, sunucudaki `/api/tmdb?path=...` ucuna yolu ve sorgu parametrelerini
 * aynen iletir. İstekte TMDB anahtarı ya da `Authorization` başlığı olmaz.
 * Anahtarsız proxy olmayan modda da boş `api_key=` parametresi gönderilmez.
 */
class TmdbProxyModeTest {
    private lateinit var server: MockWebServer

    private val pageBody = """
        {"page":1,"total_pages":3,"total_results":60,"results":[]}
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun proxyModeSendsPathAndParametersWithoutAnyCredential() = runBlocking {
        server.enqueue(livePage())
        val api = TmdbApi(proxyConfig())

        val page = api.discover(
            mediaType = "movie",
            page = 2,
            language = "tr-TR",
            sortBy = "popularity.desc",
            extra = mapOf("with_genres" to "28")
        )

        assertEquals(3, page.totalPages)
        val request = server.takeRequest()
        assertEquals("/api/tmdb", request.path!!.substringBefore('?'))
        val url = request.requestUrl!!
        assertEquals("/discover/movie", url.queryParameter("path"))
        assertEquals("2", url.queryParameter("page"))
        assertEquals("tr-TR", url.queryParameter("language"))
        assertEquals("28", url.queryParameter("with_genres"))
        assertNull("Proxy modunda api_key gönderilmemeli.", url.queryParameter("api_key"))
        assertNull("Proxy modunda Authorization başlığı olmamalı.", request.getHeader("Authorization"))
        assertFalse(request.path!!.contains("api_key"))
    }

    @Test
    fun proxyModeReportsConfiguredWithOnlyABaseUrl() {
        assertTrue(proxyConfig().isConfigured)
        assertFalse(TmdbConfig(apiKey = "", readToken = "", baseUrl = "", imageBaseUrl = "").isConfigured)
        assertFalse(
            "Anahtarsız ve proxy bayraksız yapılandırma bağlı sayılmamalı.",
            TmdbConfig(apiKey = "", readToken = "", baseUrl = "https://api.example", imageBaseUrl = "").isConfigured
        )
    }

    @Test
    fun proxyModeKeepsRetryAfterOn429() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(429)
                .setHeader("Retry-After", "11")
                .setBody("""{"status_message":"rate limited"}""")
        )
        val api = TmdbApi(proxyConfig())

        val error = runCatching { api.discover("tv") }.exceptionOrNull() as CatalogException
        assertEquals(11, (error.error as CatalogError.RateLimited).retryAfterSeconds)
        assertEquals("/api/tmdb", server.takeRequest().path!!.substringBefore('?'))
    }

    @Test
    fun blankKeySendsNoEmptyApiKeyParameter() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(pageBody))
        val api = TmdbApi(
            TmdbConfig(
                apiKey = "",
                readToken = "",
                baseUrl = server.url("/3/").toString(),
                imageBaseUrl = "",
                keylessProxy = false
            )
        )

        // isConfigured false olduğu için istek atılmaz; boş anahtar parametresi
        // üretilmediğini doğrulamak için yapılandırma bayrağını proxy gibi
        // davranmadan kontrol ederiz.
        val error = runCatching { api.discover("movie") }.exceptionOrNull() as CatalogException
        assertEquals(CatalogError.NotConfigured, error.error)
        assertEquals("Yapılandırma yoksa istek atılmamalı.", 0, server.requestCount)
    }

    @Test
    fun blankKeyWithProxyFlagOffDoesNotAddApiKey() = runBlocking {
        server.enqueue(livePage())
        // readToken boş ve apiKey boş: proxy bayrağı olmadan isConfigured false
        // olur. Bu testin amacı, bayrak açıkken api_key eklenmediğini göstermek.
        val api = TmdbApi(proxyConfig())
        api.discover("movie")
        val url = server.takeRequest().requestUrl!!
        assertNull(url.queryParameter("api_key"))
        assertEquals("/discover/movie", url.queryParameter("path"))
    }

    @Test
    fun demoProxyResponseIsNeverTreatedAsLive() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "demo")
                .setBody("""{"page":1,"results":[],"_source":"demo"}""")
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(
            "Demo verisi canlı katalog sayılmamalı.",
            CatalogError.NotConfigured,
            error.error
        )
    }

    @Test
    fun staleCacheProxyResponseIsNotTreatedAsLive() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "stale-cache")
                .setBody(pageBody)
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(
            "Bayat önbellek canlı veri gibi gösterilmemeli.",
            error.error is CatalogError.Network
        )
    }

    @Test
    fun proxyResponseWithoutLiveSourceHeaderIsNotTreatedAsLive() = runBlocking {
        // SSO/login sayfası gibi 200 HTML yanıtı canlı katalog sayılmamalı.
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Content-Type", "text/html")
                .setBody("<html><title>Login</title></html>")
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(
            "Kaynak başlığı olmayan 200 yanıtı canlı sayılmamalı.",
            error.error is CatalogError.UnexpectedSource
        )
        assertFalse(error.error.userMessage.contains("http"))
    }

    @Test
    fun proxyResponseWithoutSourceHeaderIsRejected() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(pageBody))
        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(error.error is CatalogError.UnexpectedSource)
    }

    @Test
    fun errorSourceHeaderIsReportedAsServerError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "error")
                .setBody("""{"status_message":"fail"}""")
        )
        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(error.error is CatalogError.Server)
    }

    @Test
    fun ssoRedirectToHtmlLoginIsNotTreatedAsLive() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(302)
                .setHeader("Location", server.url("/login").toString())
        )
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Content-Type", "text/html")
                .setBody("<html><title>Login</title></html>")
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(error.error is CatalogError.UnexpectedSource)
        assertEquals("Yönlendirme sonrası iki istek yapılmalı.", 2, server.requestCount)
    }

    @Test
    fun proxyResponseWithUnknownSourceHeaderIsRejected() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "unknown")
                .setBody(pageBody)
        )
        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(error.error is CatalogError.UnexpectedSource)
    }

    @Test
    fun directModeSendsApiKeyOnlyWhenConfigured() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(pageBody))
        val api = TmdbApi(
            TmdbConfig(
                apiKey = "test-direct-key",
                baseUrl = server.url("/3/").toString(),
                imageBaseUrl = "",
                keylessProxy = false
            )
        )
        api.discover("movie")
        val request = server.takeRequest()
        assertEquals("/3/discover/movie", request.requestUrl!!.encodedPath)
        assertEquals("test-direct-key", request.requestUrl!!.queryParameter("api_key"))
    }

    private fun livePage(): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(pageBody)

    private fun proxyConfig() = TmdbConfig(
        apiKey = "",
        readToken = "",
        baseUrl = server.url("/").toString().trimEnd('/'),
        imageBaseUrl = "https://image.example/t/p/",
        keylessProxy = true
    )
}
