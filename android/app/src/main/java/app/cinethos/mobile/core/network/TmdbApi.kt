package app.cinethos.mobile.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Minimal TMDB v3 client: one GET helper plus the four reads the native catalog
 * needs. The client is proxy-only: it never accepts, stores or sends a TMDB
 * API key or token. No credential or full URL is ever logged.
 */
class TmdbApi(
    private val config: TmdbConfig,
    private val client: OkHttpClient = defaultClient(),
    private val json: Json = defaultJson()
) {
    @Volatile
    private var blockedUntilMs: Long = 0
    @Volatile
    private var lastRetryAfterSeconds: Int? = null

    private val baseUrl = config.baseUrl.trim().trimEnd('/')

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
        val similar = try {
            page("$mediaType/$id/similar", listQuery)
        } catch (error: CancellationException) {
            throw error
        } catch (_: CatalogException) {
            null
        }
        val recommendations = try {
            page("$mediaType/$id/recommendations", listQuery)
        } catch (error: CancellationException) {
            throw error
        } catch (_: CatalogException) {
            null
        }
        return base.copy(similar = similar, recommendations = recommendations)
    }

    private suspend fun page(path: String, query: Map<String, String>): TmdbPageDto =
        decode(TmdbPageDto.serializer(), get(path, query))

    /** Raw JSON body; throws [CatalogException] with a typed, safe error. */
    suspend fun get(path: String, query: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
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

            val response = try {
                client.newCall(request).execute()
            } catch (error: UnknownHostException) {
                throw CatalogException(CatalogError.Network(offline = true), error)
            } catch (error: SocketTimeoutException) {
                throw CatalogException(CatalogError.Network(offline = false), error)
            } catch (error: IOException) {
                throw CatalogException(CatalogError.Network(offline = false), error)
            }

            response.use { result ->
                val body = result.body?.string().orEmpty()
                if (result.isSuccessful) {
                    // P1-8 / A1: sunucu verinin kaynağını `X-CineTrack-Source`
                    // başlığıyla bildirir. Demo verisi ve bayat önbellek canlı
                    // katalog sayılmaz; istemci bunları canlı veri gibi göstermez.
                    val source = result.header(SOURCE_HEADER)?.trim()?.lowercase()
                    when (source) {
                        SOURCE_LIVE -> Unit
                        SOURCE_DEMO -> throw CatalogException(CatalogError.DemoData)
                        SOURCE_STALE -> throw CatalogException(CatalogError.StaleCache)
                        SOURCE_ERROR -> throw CatalogException(CatalogError.Server(result.code))
                        // 2xx tek başına canlı kanıt değildir. SSO/login HTML
                        // sayfası veya bilinmeyen kaynak canlı sayılmaz.
                        else -> throw CatalogException(CatalogError.UnexpectedSource(source))
                    }
                    return@withContext body
                }
                when (result.code) {
                    // Proxy yönlendirmesi (ör. Vercel SSO) API yanıtı değildir.
                    in 300..399 -> throw CatalogException(CatalogError.AccessProtected)
                    401, 403 -> throw CatalogException(CatalogError.Unauthorized)
                    404 -> throw CatalogException(CatalogError.NotFound)
                    429 -> {
                        val retryAfter = result.header("Retry-After")?.toIntOrNull()
                        lastRetryAfterSeconds = retryAfter
                        blockedUntilMs = System.currentTimeMillis() +
                            (retryAfter ?: DEFAULT_COOLDOWN_SECONDS).toLong() * 1_000
                        throw CatalogException(CatalogError.RateLimited(retryAfter))
                    }
                    else -> throw CatalogException(CatalogError.Server(result.code))
                }
            }
        }

    companion object {
        private const val DEFAULT_COOLDOWN_SECONDS = 10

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
