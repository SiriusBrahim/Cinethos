package app.cinethos.mobile.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

/**
 * Minimal TMDB v3 client: one GET helper plus the four reads the native catalog
 * needs. The client is proxy-only: it never accepts, stores or sends a TMDB
 * API key or token. No credential or full URL is ever logged.
 *
 * A1: requests use OkHttp `enqueue` inside [suspendCancellableCoroutine];
 * cancelling the coroutine calls [Call.cancel] and never surfaces as a normal
 * catalog or parse failure.
 * A2: response bodies are streamed with a hard byte limit; the body is closed
 * even when the limit is exceeded.
 */
class TmdbApi(
    private val config: TmdbConfig,
    private val client: OkHttpClient = defaultClient(),
    private val json: Json = defaultJson(),
    private val diagnostics: CatalogDiagnosticsSink = NoOpCatalogDiagnosticsSink,
    private val maxResponseBytes: Int = MAX_RESPONSE_BYTES,
    private val requestIdFactory: () -> String = { UUID.randomUUID().toString() }
) {
    @Volatile
    private var blockedUntilMs: Long = 0
    @Volatile
    private var lastRetryAfterSeconds: Int? = null

    private val baseUrl = config.baseUrl.trim().trimEnd('/')
    private val bodyLimit: Int = if (maxResponseBytes > 0) maxResponseBytes else MAX_RESPONSE_BYTES

    private fun <T> decode(deserializer: DeserializationStrategy<T>, raw: String): T =
        try {
            json.decodeFromString(deserializer, raw)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Bozuk JSON veya beklenmeyen gövde tipli ve güvenli hataya döner.
            throw CatalogException(CatalogError.Parse, error)
        }

    suspend fun searchMulti(query: String, page: Int = 1, language: String = "tr-TR"): TmdbPageDto =
        decode(
            TmdbPageDto.serializer(),
            get(
                "search/multi",
                mapOf(
                    "query" to query,
                    "page" to page.toString(),
                    "language" to language,
                    "include_adult" to "false"
                )
            )
        )

    /**
     * `discover/{movie|tv}`. [extra] ek ölçütleri (ör. gems) taşır ve aynı
     * anahtarı ezmesine izin verilir; böylece çağıran `vote_count.gte`
     * varsayılanını değiştirebilir.
     */
    suspend fun discover(
        mediaType: String,
        page: Int = 1,
        language: String = "tr-TR",
        sortBy: String = "popularity.desc",
        extra: Map<String, String> = emptyMap()
    ): TmdbPageDto {
        require(mediaType == "movie" || mediaType == "tv") { "Unsupported media type: $mediaType" }
        val params = linkedMapOf(
            "page" to page.toString(),
            "language" to language,
            "sort_by" to sortBy,
            "include_adult" to "false",
            "vote_count.gte" to "50"
        )
        params.putAll(extra)
        return decode(
            TmdbPageDto.serializer(),
            get("discover/$mediaType", params)
        )
    }

    suspend fun details(mediaType: String, id: Long, language: String = "tr-TR"): TmdbDetailsDto {
        require(mediaType == "movie" || mediaType == "tv") { "Unsupported media type: $mediaType" }
        // Proxy sözleşmesi `append_to_response` için yalnız `credits`, `videos`,
        // `keywords` kabul eder. Benzer ve önerilen listeler ayrı izinli
        // uçlardan okunur; böylece istek 400 ile reddedilmez.
        val base = decode(
            TmdbDetailsDto.serializer(),
            get(
                "$mediaType/$id",
                mapOf(
                    "language" to language,
                    "append_to_response" to "credits"
                )
            )
        )
        val listQuery = mapOf("language" to language, "page" to "1")
        // Detay ekranı üç bağımsız okuma yapar. Benzer ve önerilen listeler
        // taban yanıttan sonra paralel istenir; böylece gecikme üç ardışık
        // turdan iki tura düşer. İptal her iki çağrıya da yayılır.
        return coroutineScope {
            val similar = async {
                try {
                    page("$mediaType/$id/similar", listQuery)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: CatalogException) {
                    null
                }
            }
            val recommendations = async {
                try {
                    page("$mediaType/$id/recommendations", listQuery)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: CatalogException) {
                    null
                }
            }
            base.copy(similar = similar.await(), recommendations = recommendations.await())
        }
    }

    /**
     * Dizi sezon detayı ve bölüm listesi. Proxy izin listesi bu uçta yalnız
     * `language` parametresine izin verir.
     */
    suspend fun season(
        tvId: Long,
        seasonNumber: Int,
        language: String = "tr-TR"
    ): TmdbSeasonDetailsDto {
        require(tvId > 0) { "Invalid TV id: $tvId" }
        require(seasonNumber >= 0) { "Invalid season number: $seasonNumber" }
        return decode(
            TmdbSeasonDetailsDto.serializer(),
            get("tv/$tvId/season/$seasonNumber", mapOf("language" to language))
        )
    }

    private suspend fun page(path: String, query: Map<String, String>): TmdbPageDto =
        decode(TmdbPageDto.serializer(), get(path, query))

    /** Raw JSON body; throws [CatalogException] with a typed, safe error. */
    suspend fun get(path: String, query: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
            val startedNs = System.nanoTime()
            val requestId = requestIdFactory()
            var status: Int? = null
            var source: String? = null
            var errorCode: String? = null
            try {
                if (!config.isConfigured) throw CatalogException(CatalogError.NotConfigured)
                val now = System.currentTimeMillis()
                if (now < blockedUntilMs) {
                    throw CatalogException(CatalogError.RateLimited(lastRetryAfterSeconds))
                }

                // P1-8 / A1: istek sunucuya `path` parametresiyle iletilir;
                // kimlik sunucuda eklenir. İstemci `api_key`, `Authorization` veya
                // başka bir kimlik alanı göndermez.
                val url = "$baseUrl/${PROXY_PATH}".toHttpUrlOrNull()
                    ?.newBuilder()
                    ?.addQueryParameter("path", "/" + path.trimStart('/'))
                    ?.apply { query.forEach { (key, value) -> addQueryParameter(key, value) } }
                    ?.build()
                    ?: throw CatalogException(CatalogError.Parse)

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                val payload = try {
                    executeGet(request)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: UnknownHostException) {
                    throw CatalogException(CatalogError.Network(offline = true), error)
                } catch (error: ConnectException) {
                    throw CatalogException(CatalogError.Network(offline = true), error)
                } catch (error: SocketTimeoutException) {
                    throw CatalogException(CatalogError.Timeout, error)
                } catch (error: InterruptedIOException) {
                    throw CatalogException(CatalogError.Timeout, error)
                } catch (error: IOException) {
                    throw CatalogException(CatalogError.Network(offline = false), error)
                }

                status = payload.code
                source = payload.source
                if (payload.code in 200..299) {
                    // P1-8 / A1: sunucu verinin kaynağını `X-CineTrack-Source`
                    // başlığıyla bildirir. Demo verisi ve bayat önbellek canlı
                    // katalog sayılmaz; istemci bunları canlı veri gibi göstermez.
                    when (source) {
                        SOURCE_LIVE -> Unit
                        SOURCE_DEMO -> throw CatalogException(CatalogError.DemoData)
                        SOURCE_STALE -> throw CatalogException(CatalogError.StaleCache)
                        SOURCE_ERROR -> throw CatalogException(CatalogError.Server(payload.code))
                        // 2xx tek başına canlı kanıt değildir. SSO/login HTML
                        // sayfası veya bilinmeyen kaynak canlı sayılmaz.
                        else -> throw CatalogException(CatalogError.UnexpectedSource(source))
                    }
                    return@withContext payload.body
                }
                when (payload.code) {
                    // Proxy yönlendirmesi (ör. Vercel SSO) API yanıtı değildir.
                    in 300..399 -> throw CatalogException(CatalogError.AccessProtected)
                    401, 403 -> throw CatalogException(CatalogError.Unauthorized)
                    404 -> throw CatalogException(CatalogError.NotFound)
                    429 -> {
                        val retryAfter = payload.retryAfterSeconds
                        lastRetryAfterSeconds = retryAfter
                        blockedUntilMs = System.currentTimeMillis() +
                            (retryAfter ?: DEFAULT_COOLDOWN_SECONDS).toLong() * 1_000
                        throw CatalogException(CatalogError.RateLimited(retryAfter))
                    }
                    in 400..499 -> throw CatalogException(CatalogError.Client(payload.code))
                    else -> throw CatalogException(CatalogError.Server(payload.code))
                }
            } catch (error: CatalogException) {
                errorCode = error.error.code
                throw error
            } catch (error: CancellationException) {
                errorCode = "cancelled"
                throw error
            } finally {
                diagnostics.record(
                    CatalogDiagnosticEvent(
                        requestId = requestId,
                        endpointClass = classifyCatalogEndpoint(path),
                        status = status,
                        source = source,
                        errorCode = errorCode,
                        durationMs = (System.nanoTime() - startedNs) / 1_000_000,
                        rateLimited = errorCode == "rate_limited"
                    )
                )
            }
            @Suppress("UNREACHABLE_CODE")
            throw CatalogException(CatalogError.Parse)
        }

    /**
     * Streams a response body into memory only up to [bodyLimit]. The enclosing
     * `response.use` closes the body and connection even on overflow.
     */
    private fun readBoundedBody(response: Response): String {
        val body = response.body ?: return ""
        val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        body.byteStream().use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > bodyLimit) {
                    throw CatalogException(CatalogError.ResponseTooLarge)
                }
                output.write(buffer, 0, read)
            }
            return output.toByteArray().toString(charset)
        }
    }

    private data class HttpPayload(
        val code: Int,
        val source: String?,
        val body: String,
        val retryAfterSeconds: Int?
    )

    /**
     * Runs the OkHttp call and reads the bounded body inside the async callback.
     * Cancelling the coroutine calls [Call.cancel], which also interrupts a
     * slow body read; the response is closed by `use` on every path.
     */
    private suspend fun executeGet(request: Request): HttpPayload = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        continuation.invokeOnCancellation {
            runCatching { call.cancel() }
        }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!continuation.isActive) return
                // OkHttp async wraps interceptor failures in IOException and
                // stores the original throwable in suppressed; keep coroutine
                // cancellation as cancellation, never as a network error.
                val cancellation = (e as? CancellationException)
                    ?: (e.cause as? CancellationException)
                    ?: e.suppressed?.filterIsInstance<CancellationException>()?.firstOrNull()
                if (cancellation != null) {
                    continuation.resumeWithException(cancellation)
                } else {
                    continuation.resumeWithException(e)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (!continuation.isActive) {
                    response.close()
                    return
                }
                try {
                    response.use { result ->
                        val body = readBoundedBody(result)
                        if (continuation.isActive) {
                            continuation.resume(
                                HttpPayload(
                                    code = result.code,
                                    source = result.header(SOURCE_HEADER)?.trim()?.lowercase(),
                                    body = body,
                                    retryAfterSeconds = result.header("Retry-After")?.toIntOrNull()
                                ),
                                null
                            )
                        }
                    }
                } catch (error: CatalogException) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                } catch (error: IOException) {
                    // call.cancel() during a slow body read lands here; the
                    // continuation is already cancelled, so ignore it.
                    if (continuation.isActive) continuation.resumeWithException(error)
                } catch (error: Throwable) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            }
        })
    }

    companion object {
        private const val DEFAULT_COOLDOWN_SECONDS = 10

        /** JSON yanıtları için üst sınır; proxy'nin 10 MiB sınırının altındadır. */
        const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024

        /** Sunucudaki proxy ucunun istemci sözleşmesi: `/api/tmdb?path=...`. */
        const val PROXY_PATH = "api/tmdb"

        /** Proxy yanıtının kaynağını bildiren başlık (`live`, `demo`, ...). */
        const val SOURCE_HEADER = "X-CineTrack-Source"
        private const val SOURCE_LIVE = "live"
        private const val SOURCE_DEMO = "demo"
        private const val SOURCE_STALE = "stale-cache"
        private const val SOURCE_ERROR = "error"

        /** Canlı proxy'nin durum ucu; istemci testleri ve CI bunu kullanır. */
        const val STATUS_PATH = "api/tmdb-status"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            // API yanıtı bekliyoruz; 3xx SSO/login sayfasına yönlendirmedir.
            // Yönlendirmeyi izlemek yerine 3xx'ü erişim koruması olarak bildir.
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        fun defaultJson(): Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }
    }
}
