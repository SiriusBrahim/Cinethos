package app.cinethos.mobile.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * P1-8 / A1 ve P3-5: proxy modu sözleşmesi.
 *
 * İstemci, sunucudaki `/api/tmdb?path=...` ucuna yolu ve sorgu parametrelerini
 * aynen iletir. İstekte TMDB anahtarı ya da `Authorization` başlığı olmaz.
 * Proxy bayrağı olmayan yapılandırma bağlı sayılmaz ve istek atmaz.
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
        assertFalse(TmdbConfig(baseUrl = "", imageBaseUrl = "").isConfigured)
        assertFalse(
            "Anahtarsız ve proxy bayraksız yapılandırma bağlı sayılmamalı.",
            TmdbConfig(baseUrl = "https://api.example", imageBaseUrl = "").isConfigured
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
    fun unconfiguredDirectBaseUrlSendsNoRequest() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(pageBody))
        val api = TmdbApi(
            TmdbConfig(
                baseUrl = server.url("/3/").toString(),
                imageBaseUrl = "",
                keylessProxy = false
            )
        )

        // Proxy bayrağı olmayan yapılandırma bağlı sayılmaz; istek atılmaz ve
        // boş bir api_key parametresi de üretilmez.
        val error = runCatching { api.discover("movie") }.exceptionOrNull() as CatalogException
        assertEquals(CatalogError.NotConfigured, error.error)
        assertEquals("Yapılandırma yoksa istek atılmamalı.", 0, server.requestCount)
    }

    @Test
    fun proxyModeNeverAddsApiKeyOrCredentialHeader() = runBlocking {
        server.enqueue(livePage())
        val api = TmdbApi(proxyConfig())
        api.discover("movie")
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertNull(url.queryParameter("api_key"))
        assertNull(request.getHeader("Authorization"))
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
            "Demo verisi canlı katalog sayılmamalı ve ayrı hata olmalı.",
            CatalogError.DemoData,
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
        assertEquals(
            "Bayat önbellek canlı veri gibi gösterilmemeli ve ayrı hata olmalı.",
            CatalogError.StaleCache,
            error.error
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
        assertEquals(CatalogError.AccessProtected, error.error)
        assertEquals(
            "302 yönlendirmesi izlenmemeli; SSO sayfasına ikinci istek atılmamalı.",
            1,
            server.requestCount
        )
    }

    @Test
    fun vercelSsoRedirectIsDetectedAsAccessProtection() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(302)
                .setHeader("Location", "https://vercel.com/sso-api?nonce=test")
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.AccessProtected, error.error)
        assertEquals(1, server.requestCount)
        assertFalse(error.error.userMessage.contains("vercel.com"))
    }

    @Test
    fun authErrors401And403AreUnauthorized() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("nope"))
        server.enqueue(MockResponse().setResponseCode(403).setBody("nope"))
        val api = TmdbApi(proxyConfig())

        val first = runCatching { api.discover("movie") }.exceptionOrNull() as CatalogException
        val second = runCatching { api.discover("movie") }.exceptionOrNull() as CatalogException
        assertEquals(CatalogError.Unauthorized, first.error)
        assertEquals(CatalogError.Unauthorized, second.error)
    }

    @Test
    fun serverError500IsReportedAsServerError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("boom"))

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.Server(500), error.error)
    }

    @Test
    fun malformedJsonWithLiveSourceIsParseError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "live")
                .setBody("{this is not json")
        )

        val error = runCatching { TmdbApi(proxyConfig()).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.Parse, error.error)
    }

    @Test
    fun timeoutIsReportedAsControlledTimeoutFailure() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val client = OkHttpClient.Builder()
            .connectTimeout(250, TimeUnit.MILLISECONDS)
            .readTimeout(250, TimeUnit.MILLISECONDS)
            .callTimeout(1, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .followRedirects(false)
            .build()

        val error = runCatching { TmdbApi(proxyConfig(), client).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals("Timeout must be its own category, not generic network", CatalogError.Timeout, error.error)
    }

    @Test
    fun connectionDropIsReportedAsControlledNetworkFailure() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .callTimeout(2, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .followRedirects(false)
            .build()

        val error = runCatching { TmdbApi(proxyConfig(), client).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertTrue(error.error is CatalogError.Network)
    }

    @Test
    fun httpProxyUrlIsRejectedInProductionConfigurationAndSendsNoRequest() = runBlocking {
        server.enqueue(livePage())
        val insecure = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true
        )
        val error = runCatching { TmdbApi(insecure).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.NotConfigured, error.error)
        assertEquals("HTTP üretim yapılandırmasında istek atmamalı.", 0, server.requestCount)
    }

    @Test
    fun unknownHostIsReportedAsOfflineNetworkFailure() = runBlocking {
        val client = OkHttpClient.Builder()
            .dns(object : okhttp3.Dns {
                override fun lookup(hostname: String): List<java.net.InetAddress> {
                    throw java.net.UnknownHostException(hostname)
                }
            })
            .followRedirects(false)
            .build()
        val config = TmdbConfig(
            baseUrl = "https://proxy.example",
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true
        )
        val error = runCatching { TmdbApi(config, client).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.Network(offline = true), error.error)
    }

    @Test
    fun invalidProxyUrlIsNotConfiguredAndSendsNoRequest() = runBlocking {
        server.enqueue(livePage())
        val broken = TmdbConfig(
            baseUrl = "not a url",
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true
        )
        val error = runCatching { TmdbApi(broken).discover("movie") }
            .exceptionOrNull() as CatalogException
        assertEquals(CatalogError.NotConfigured, error.error)
        assertEquals(0, server.requestCount)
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

    private fun livePage(): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(pageBody)

    private fun proxyConfig() = TmdbConfig(
        baseUrl = server.url("/").toString().trimEnd('/'),
        imageBaseUrl = "https://image.example/t/p/",
        keylessProxy = true,
        allowInsecureLoopbackForTests = true
    )
}
