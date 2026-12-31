package app.cinethos.mobile.data.repository

import app.cinethos.mobile.core.network.CatalogError
import app.cinethos.mobile.core.network.CatalogException
import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.core.network.TmdbDetailsDto
import app.cinethos.mobile.core.network.TmdbMapper
import app.cinethos.mobile.core.network.TmdbPageDto
import app.cinethos.mobile.core.network.TmdbSeasonDetailsDto
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.domain.catalog.DiscoverGems
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSeasonDetails
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * N-05 — remote catalog data source with offline fallback.
 *
 * - Every successful response is cached (public catalog data only).
 * - A network failure replays the cached response and marks it as cache/stale,
 *   so the UI never presents old data as live.
 * - Missing configuration is an explicit state, not an exception path.
 * - Rate limits surface with the server's retry hint.
 */
class TmdbCatalogRepository(
    private val config: TmdbConfig,
    private val api: TmdbApi,
    private val dao: CinethosDao,
    private val mapper: TmdbMapper = TmdbMapper(config),
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    val isConfigured: Boolean get() = config.isConfigured

    suspend fun search(query: String, page: Int = 1, language: String = "tr-TR"): CatalogResult<CatalogPage> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return CatalogResult.Success(
                CatalogPage(items = emptyList(), page = 1, totalPages = 1, totalResults = 0)
            )
        }
        val key = "search:${trimmed.lowercase()}:$language:$page"
        return request(key, mediaType = null, mediaId = null) {
            val dto = api.searchMulti(trimmed, page, language)
            json.encodeToString(TmdbPageDto.serializer(), dto) to mapper.page(dto)
        }
    }

    suspend fun discover(
        mediaType: String,
        page: Int = 1,
        language: String = "tr-TR",
        sortBy: String = "popularity.desc",
        extra: Map<String, String> = emptyMap()
    ): CatalogResult<CatalogPage> {
        val key = buildString {
            append("discover:").append(mediaType).append(':').append(sortBy)
            extra.entries.sortedBy { it.key }.forEach { (name, value) -> append(':').append(name).append('=').append(value) }
            append(':').append(language).append(':').append(page)
        }
        return request(key, mediaType = mediaType, mediaId = null) {
            val dto = api.discover(mediaType, page, language, sortBy, extra)
            json.encodeToString(TmdbPageDto.serializer(), dto) to mapper.page(dto, mediaType)
        }
    }

    /** HTML `gems` keşif sorgusu; ölçütler [DiscoverGems.paramsFor] içinde. */
    suspend fun discoverGems(
        mediaType: String,
        page: Int = 1,
        language: String = "tr-TR",
        cutoffDate: String = DiscoverGems.cutoffDate(),
        genreId: Int? = null,
        extra: Map<String, String> = emptyMap()
    ): CatalogResult<CatalogPage> = discover(
        mediaType = mediaType,
        page = page,
        language = language,
        sortBy = DiscoverGems.SORT_BY,
        extra = DiscoverGems.paramsFor(mediaType, cutoffDate, page, genreId) + extra
    )

    /** Trend listesi; [mediaType] null ise TMDB `trending/all/week` döner. */
    suspend fun trending(
        page: Int = 1,
        language: String = "tr-TR",
        mediaType: String? = null
    ): CatalogResult<CatalogPage> {
        val type = mediaType?.takeIf { it == "movie" || it == "tv" }
        val path = if (type == null) "trending/all/week" else "trending/$type/week"
        val key = "trending:${type ?: "all"}:$language:$page"
        return request(key, mediaType = type, mediaId = null) {
            val dto = api.get(path, mapOf("page" to page.toString(), "language" to language))
            val parsed = json.decodeFromString(TmdbPageDto.serializer(), dto)
            dto to mapper.page(parsed, type)
        }
    }

    suspend fun details(mediaType: String, id: Long, language: String = "tr-TR"): CatalogResult<MediaDetails> {
        val key = "detail:$mediaType:$id:$language"
        return requestDetail(key, mediaType = mediaType, mediaId = id.toString()) {
            val dto = api.details(mediaType, id, language)
            json.encodeToString(TmdbDetailsDto.serializer(), dto) to mapper.details(dto, mediaType)
        }
    }

    /** Dizi sezon detayı ve bölüm listesi; çevrimdışıyken önbellekten okunur. */
    suspend fun season(
        tvId: Long,
        seasonNumber: Int,
        language: String = "tr-TR"
    ): CatalogResult<MediaSeasonDetails> {
        val key = "season:$tvId:$seasonNumber:$language"
        return withContext(Dispatchers.IO) {
            if (!config.isConfigured) return@withContext CatalogResult.Failure(CatalogError.NotConfigured)
            try {
                val dto = api.season(tvId, seasonNumber, language)
                val raw = json.encodeToString(TmdbSeasonDetailsDto.serializer(), dto)
                remember(key, raw, mediaType = "tv", mediaId = tvId.toString())
                CatalogResult.Success(mapper.season(dto, tvId))
            } catch (error: CancellationException) {
                throw error
            } catch (error: CatalogException) {
                fallbackSeason(key, tvId, error.error)
            } catch (error: IOException) {
                fallbackSeason(key, tvId, CatalogError.Network(offline = true))
            } catch (error: Exception) {
                CatalogResult.Failure(CatalogError.Parse)
            }
        }
    }

    private suspend fun request(
        cacheKey: String,
        mediaType: String?,
        mediaId: String?,
        fetch: suspend () -> Pair<String, CatalogPage>
    ): CatalogResult<CatalogPage> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext CatalogResult.Failure(CatalogError.NotConfigured)
        try {
            val (raw, page) = fetch()
            remember(cacheKey, raw, mediaType, mediaId)
            CatalogResult.Success(page)
        } catch (error: CancellationException) {
            // Coroutine cancellation is not a data error; let it stop the caller.
            throw error
        } catch (error: CatalogException) {
            fallbackPage(cacheKey, mediaType, error)
        } catch (error: IOException) {
            fallbackPage(cacheKey, mediaType, CatalogException(CatalogError.Network(offline = true), error))
        } catch (error: Exception) {
            CatalogResult.Failure(CatalogError.Parse)
        }
    }

    private suspend fun requestDetail(
        cacheKey: String,
        mediaType: String,
        mediaId: String,
        fetch: suspend () -> Pair<String, MediaDetails>
    ): CatalogResult<MediaDetails> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext CatalogResult.Failure(CatalogError.NotConfigured)
        try {
            val (raw, details) = fetch()
            remember(cacheKey, raw, mediaType, mediaId)
            CatalogResult.Success(details)
        } catch (error: CancellationException) {
            throw error
        } catch (error: CatalogException) {
            when (val reason = error.error) {
                is CatalogError.Network,
                is CatalogError.Server,
                CatalogError.Timeout,
                CatalogError.StaleCache -> cachedDetail(cacheKey, reason)
                else -> CatalogResult.Failure(reason)
            }
        } catch (error: Exception) {
            CatalogResult.Failure(CatalogError.Parse)
        }
    }

    private suspend fun fallbackPage(
        cacheKey: String,
        mediaType: String?,
        error: CatalogException
    ): CatalogResult<CatalogPage> {
        val reason = error.error
        if (
            reason !is CatalogError.Network &&
            reason !is CatalogError.Server &&
            reason != CatalogError.Timeout &&
            reason != CatalogError.StaleCache
        ) {
            return CatalogResult.Failure(reason)
        }
        val cached = readCached(cacheKey)
            ?: return CatalogResult.Failure(error.error)
        return try {
            val dto = json.decodeFromString(TmdbPageDto.serializer(), cached.payloadJson)
            // `/discover/{type}` responses carry no `media_type`; without the
            // fallback every cached row is dropped and the offline catalog would
            // render as an empty page even though the data is on the device.
            CatalogResult.Success(
                mapper.page(dto, mediaType),
                fromCache = true,
                staleReason = error.error
            )
        } catch (_: Exception) {
            CatalogResult.Failure(error.error)
        }
    }

    private suspend fun cachedDetail(cacheKey: String, reason: CatalogError): CatalogResult<MediaDetails> {
        val cached = readCached(cacheKey)
            ?: return CatalogResult.Failure(reason)
        return try {
            val dto = json.decodeFromString(TmdbDetailsDto.serializer(), cached.payloadJson)
            val mediaType = cacheKey.split(':').getOrNull(1) ?: "movie"
            CatalogResult.Success(mapper.details(dto, mediaType), fromCache = true, staleReason = reason)
        } catch (_: Exception) {
            CatalogResult.Failure(reason)
        }
    }

    private suspend fun fallbackSeason(
        cacheKey: String,
        tvId: Long,
        reason: CatalogError
    ): CatalogResult<MediaSeasonDetails> {
        val recoverable = reason is CatalogError.Network ||
            reason is CatalogError.Server ||
            reason == CatalogError.Timeout ||
            reason == CatalogError.StaleCache
        if (!recoverable) return CatalogResult.Failure(reason)
        val cached = readCached(cacheKey) ?: return CatalogResult.Failure(reason)
        return try {
            val dto = json.decodeFromString(TmdbSeasonDetailsDto.serializer(), cached.payloadJson)
            CatalogResult.Success(mapper.season(dto, tvId), fromCache = true, staleReason = reason)
        } catch (_: Exception) {
            CatalogResult.Failure(reason)
        }
    }

    private suspend fun readCached(cacheKey: String): CatalogCacheEntity? =
        try {
            dao.getCached(cacheKey)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    private suspend fun remember(cacheKey: String, raw: String, mediaType: String?, mediaId: String?) {
        try {
            val now = clock()
            dao.putCached(
                CatalogCacheEntity(
                    cacheKey = cacheKey,
                    payloadJson = raw,
                    fetchedAt = now,
                    mediaType = mediaType,
                    mediaId = mediaId
                )
            )
            dao.pruneCached(now - CACHE_TTL_MS)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Cache write is best-effort; it must not fail a live response.
        }
    }

    companion object {
        /** Cache is a convenience for offline use, not an archive. */
        const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1_000
    }
}
