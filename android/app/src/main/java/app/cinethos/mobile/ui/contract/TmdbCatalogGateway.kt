package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.core.coroutines.runSuspendCatching
import app.cinethos.mobile.core.network.CatalogError
import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.catalog.DiscoverGems
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSummary
import app.cinethos.mobile.domain.recommendation.CandidateEnricher
import app.cinethos.mobile.domain.recommendation.CandidateSignals
import app.cinethos.mobile.domain.recommendation.RecommendationExclusions
import app.cinethos.mobile.domain.recommendation.RecommendationSelector
import app.cinethos.mobile.domain.recommendation.TasteProfileBuilder
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.store.SurfacedStore
import app.cinethos.mobile.ui.model.toLibraryPayload
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/**
 * N-05 data source behind the UX catalog contract.
 *
 * Screens only ever see [CatalogLoadState]/[SearchLoadState]; HTTP, paging and
 * the offline cache stay in [TmdbCatalogRepository].
 *
 * The optional [localRepository]/[dao] are what make the write path real:
 *  - [addToLibrary] persists the remote preview into the active profile,
 *  - [forYou] scores a live candidate pool against the profile's taste signals,
 *  - [related] replays TMDB's own similar list for the detail screen.
 * Without them the gateway stays read-only and says so honestly.
 */
class TmdbCatalogGateway(
    private val repository: TmdbCatalogRepository,
    private val localRepository: CinethosLocalRepository? = null,
    private val dao: CinethosDao? = null,
    private val surfacedStore: SurfacedStore? = null
) : CatalogGateway {
    override val isConfigured: Boolean = repository.isConfigured

    // Candidate metadata is stable for the lifetime of the app process. Cache
    // each type pool so scroll pagination scores the same pool without making
    // another 16–24 TMDB requests for every page.
    private val poolMutex = Mutex()
    private val poolCache = mutableMapOf<String, List<CandidateSignals>>()

    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        genreId: Int?
    ): CatalogLoadState = loadDiscover(type, filter, page = 1, genreId = genreId)

    override suspend fun discoverPage(
        type: CatalogMediaType,
        filter: CatalogFilter,
        page: Int,
        genreId: Int?
    ): CatalogLoadState = loadDiscover(type, filter, page, genreId)

    private suspend fun loadDiscover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        page: Int,
        genreId: Int?
    ): CatalogLoadState {
        if (!repository.isConfigured) return CatalogLoadState.NotConfigured()
        // P1-7: "Gizli Cevherler" sıralama dışında kendi keşif ölçütlerini taşır.
        val result = when (filter.id) {
            "trending" -> repository.trending(page = page, mediaType = type.value)
            DiscoverGems.FILTER_ID -> repository.discoverGems(
                type.value,
                page = page,
                genreId = genreId,
                extra = filterParams(type.value, filter)
            )
            else -> repository.discover(
                type.value,
                page = page,
                sortBy = sortFor(type, filter),
                extra = genreParams(genreId) + filterParams(type.value, filter)
            )
        }
        return when (result) {
            is CatalogResult.Failure -> stateFor(result)
            is CatalogResult.Success -> pageState(result.data, result.fromCache)
        }
    }

    override suspend fun discoverAll(filter: CatalogFilter, genreId: Int?): CatalogLoadState =
        loadDiscoverAll(filter, page = 1, genreId = genreId)

    override suspend fun discoverAllPage(
        filter: CatalogFilter,
        page: Int,
        genreId: Int?
    ): CatalogLoadState = loadDiscoverAll(filter, page, genreId)

    private suspend fun loadDiscoverAll(
        filter: CatalogFilter,
        page: Int,
        genreId: Int?
    ): CatalogLoadState {
        if (!repository.isConfigured) return CatalogLoadState.NotConfigured()
        if (filter.id == "trending") {
            return when (val result = repository.trending(page)) {
                is CatalogResult.Failure -> stateFor(result)
                is CatalogResult.Success -> pageState(result.data, result.fromCache)
            }
        }
        if (filter.id == DiscoverGems.FILTER_ID) {
            // HTML `mergeDiscoverResults('gems')`: iki tür birleşir ve
            // vote_average azalan sırada gösterilir.
            val movieResult = repository.discoverGems(
                CatalogMediaType.MOVIE.value,
                page = page,
                genreId = genreId,
                extra = filterParams(CatalogMediaType.MOVIE.value, filter)
            )
            val tvResult = repository.discoverGems(
                CatalogMediaType.TV.value,
                page = page,
                genreId = genreId,
                extra = filterParams(CatalogMediaType.TV.value, filter)
            )
            val moviePage = (movieResult as? CatalogResult.Success)?.data
            val tvPage = (tvResult as? CatalogResult.Success)?.data
            if (moviePage == null && tvPage == null) {
                return stateFor(movieResult as CatalogResult.Failure)
            }
            val combined = (moviePage?.items.orEmpty() + tvPage?.items.orEmpty())
                .distinctBy { "${it.mediaType}:${it.id}" }
                .sortedByDescending { it.voteAverage ?: 0.0 }
                .map { it.toMediaUi() }
            if (combined.isEmpty()) return CatalogLoadState.Empty()
            val hasMore = (moviePage?.let { it.page < it.totalPages } == true) ||
                (tvPage?.let { it.page < it.totalPages } == true)
            return CatalogLoadState.Content(
                items = combined,
                page = page,
                hasMore = hasMore,
                fromCache = (movieResult as? CatalogResult.Success)?.fromCache == true ||
                    (tvResult as? CatalogResult.Success)?.fromCache == true
            )
        }
        if (filter.id == "popular" && genreId == null && filter.year == null && filter.minVote == null) {
            return when (val result = repository.trending(page)) {
                is CatalogResult.Failure -> stateFor(result)
                is CatalogResult.Success -> pageState(result.data, result.fromCache)
            }
        }

        val movieResult = repository.discover(
            CatalogMediaType.MOVIE.value,
            page = page,
            sortBy = sortFor(CatalogMediaType.MOVIE, filter),
            extra = genreParams(genreId) + filterParams(CatalogMediaType.MOVIE.value, filter)
        )
        val tvResult = repository.discover(
            CatalogMediaType.TV.value,
            page = page,
            sortBy = sortFor(CatalogMediaType.TV, filter),
            extra = genreParams(genreId) + filterParams(CatalogMediaType.TV.value, filter)
        )
        val moviePage = (movieResult as? CatalogResult.Success)?.data
        val tvPage = (tvResult as? CatalogResult.Success)?.data
        if (moviePage == null && tvPage == null) {
            return stateFor(movieResult as CatalogResult.Failure)
        }
        val combined = (moviePage?.items.orEmpty() + tvPage?.items.orEmpty())
            .distinctBy { "${it.mediaType}:${it.id}" }
            .map { it.toMediaUi() }
        if (combined.isEmpty()) return CatalogLoadState.Empty()
        val hasMore = (moviePage?.let { it.page < it.totalPages } == true) ||
            (tvPage?.let { it.page < it.totalPages } == true)
        return CatalogLoadState.Content(
            items = combined,
            page = page,
            hasMore = hasMore,
            fromCache = (movieResult as? CatalogResult.Success)?.fromCache == true ||
                (tvResult as? CatalogResult.Success)?.fromCache == true
        )
    }

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
        searchAt(query, type, page = 1)

    override suspend fun searchPage(query: String, type: CatalogMediaType?, page: Int): SearchLoadState =
        searchAt(query, type, page)

    private suspend fun searchAt(query: String, type: CatalogMediaType?, page: Int): SearchLoadState {
        if (!repository.isConfigured) return SearchLoadState.NotConfigured
        if (query.isBlank()) return SearchLoadState.Idle
        return when (val result = repository.search(query, page)) {
            is CatalogResult.Failure -> when (val error = result.error) {
                is CatalogError.Network,
                CatalogError.StaleCache -> SearchLoadState.Offline
                is CatalogError.NotConfigured -> SearchLoadState.NotConfigured
                else -> SearchLoadState.Error(error.userMessage)
            }
            is CatalogResult.Success -> {
                val items = result.data.items
                    .filter { type == null || it.mediaType == type.value }
                    .map { it.toMediaUi() }
                // Önbellekten gelen arama sonuçları gösterilir ama çevrimdışı
                // işaretiyle; canlı sayılmaz.
                SearchLoadState.Content(
                    items = items,
                    page = result.data.page,
                    hasMore = result.data.page < result.data.totalPages,
                    fromCache = result.fromCache
                )
            }
        }
    }

    override suspend fun season(tvId: Long, seasonNumber: Int): SeasonLoadState {
        if (!repository.isConfigured) return SeasonLoadState.NotConfigured
        return when (val result = repository.season(tvId, seasonNumber)) {
            is CatalogResult.Failure -> when (val error = result.error) {
                is CatalogError.Network,
                CatalogError.StaleCache -> SeasonLoadState.Offline
                is CatalogError.NotConfigured -> SeasonLoadState.NotConfigured
                else -> SeasonLoadState.Error(error.userMessage)
            }
            is CatalogResult.Success -> SeasonLoadState.Content(result.data, result.fromCache)
        }
    }

    override suspend fun details(mediaType: String, id: Long): DetailsLoadState {
        if (!repository.isConfigured) return DetailsLoadState.NotConfigured
        return when (val result = repository.details(mediaType, id)) {
            is CatalogResult.Failure -> when (val error = result.error) {
                is CatalogError.Network,
                CatalogError.StaleCache -> DetailsLoadState.Offline
                is CatalogError.NotConfigured -> DetailsLoadState.NotConfigured
                else -> DetailsLoadState.Error(error.userMessage)
            }
            is CatalogResult.Success -> DetailsLoadState.Content(result.data, result.fromCache)
        }
    }

    override suspend fun addToLibrary(
        item: MediaUi,
        profileId: String,
        status: String
    ): Result<MediaUi> {
        val local = localRepository
            ?: return Result.failure(
                UnsupportedOperationException("Yerel kütüphane bu katalogla bağlı değil.")
            )
        if (profileId.isBlank()) {
            return Result.failure(IllegalStateException("Önce bir profil seç."))
        }
        if (item.mediaType != "movie" && item.mediaType != "tv") {
            return Result.failure(IllegalArgumentException("Desteklenmeyen içerik türü."))
        }
        return runSuspendCatching {
            val enriched = withTmdbEpisodeCount(item) { mediaType, id ->
                (repository.details(mediaType, id) as? CatalogResult.Success)?.data
            }
            val saved = local.saveItem(
                profileId = profileId,
                mediaType = enriched.mediaType,
                mediaId = enriched.mediaId,
                title = enriched.title,
                status = status,
                payloadJson = enriched.toLibraryPayload()
            )
            enriched.copy(
                key = "${saved.mediaType}:${saved.mediaId}",
                mediaId = saved.mediaId,
                mediaType = saved.mediaType,
                watchStatus = saved.status,
                profileId = profileId
            )
        }
    }

    override suspend fun forYou(
        profileId: String?,
        type: CatalogMediaType?,
        seen: Set<String>,
        limit: Int
    ): RecommendationLoadState {
        if (!repository.isConfigured) return RecommendationLoadState.NotConfigured
        val profile = profileId?.takeIf { it.isNotBlank() }
            ?: return RecommendationLoadState.Unavailable
        val dao = dao ?: return RecommendationLoadState.Unavailable

        val saved = runSuspendCatching { dao.getSavedItems(profile) }.getOrDefault(emptyList())
        val profileEntity = runSuspendCatching { dao.getProfile(profile) }.getOrNull()
        val preferences = TasteProfileBuilder.preferencesFromJson(profileEntity?.preferencesJson)
        val tombstones = runSuspendCatching { dao.getTombstones(profile) }.getOrDefault(emptyList())
            .map { it.mediaKey }

        val pool = candidatePool(type)
        if (pool.isEmpty()) {
            return RecommendationLoadState.Error("Aday havuzu alınamadı. Bağlantını kontrol edip yeniden dene.")
        }

        // Merge persisted surfaced (cooldown) keys with the in-memory seen set.
        // A14: the cooldown is profile-scoped; another profile's history must
        // not hide titles from this profile's feed.
        val cooldownMs = 48L * 60 * 60 * 1000
        val persistedSeen = surfacedStore?.activeCooldownKeys(
            profile, System.currentTimeMillis(), cooldownMs
        ) ?: emptySet()
        val mergedSeen = seen + persistedSeen

        // Nothing that already exists in any list, is hidden, disliked or
        // deleted may be suggested again (A10 tombstone chain).
        val excluded = RecommendationExclusions.keys(
            saved = saved.map { "${it.mediaType}:${it.mediaId}" },
            hidden = preferences.hidden,
            disliked = preferences.disliked,
            tombstones = tombstones
        )

        val taste = TasteProfileBuilder.build(saved, preferences)
        val picks = RecommendationSelector.select(
            candidates = pool,
            taste = taste,
            excludedKeys = excluded,
            mediaType = type?.value,
            seen = mergedSeen,
            limit = limit,
            currentYear = Calendar.getInstance(TimeZone.getTimeZone("UTC")).get(Calendar.YEAR)
        )

        if (picks.isEmpty()) {
            return RecommendationLoadState.Empty(
                if (seen.isEmpty()) {
                    "Zevk profilin oluştu ama yeni öneri kalmadı. Birkaç yapım ekleyip yeniden dene."
                } else {
                    "Yeni öneri kalmadı. Yenilemek için listeyi sıfırla."
                }
            )
        }

        // Record surfaced keys for cooldown persistence.
        surfacedStore?.recordSurfaced(
            profile,
            picks.map { it.candidate.mediaKey },
            System.currentTimeMillis()
        )

        return RecommendationLoadState.Content(
            items = picks.map {
                RecommendationItem(
                    media = it.candidate.toMediaUi(),
                    score = it.score,
                    reasons = it.reasons,
                    explanation = it.explanation
                )
            },
            exhausted = picks.size < limit
        )
    }

    override suspend fun related(item: MediaUi, limit: Int): List<MediaUi> {
        val id = item.mediaId.toLongOrNull() ?: return emptyList()
        if (!repository.isConfigured) return emptyList()
        val result = repository.details(item.mediaType, id)
        val details = (result as? CatalogResult.Success)?.data ?: return emptyList()
        return details.similar
            .filter { it.id != id }
            .distinctBy { it.mediaType + ":" + it.id }
            .take(limit)
            .map { it.toMediaUi() }
    }

    /**
     * Live candidate pool. Fetch failures are skipped page by page so a single
     * bad page cannot blank the whole recommendation row.
     */
    private suspend fun candidatePool(type: CatalogMediaType?): List<CandidateSignals> =
        poolMutex.withLock {
            val cacheKey = type?.value ?: "all"
            poolCache[cacheKey]?.let { return@withLock it }

            // A12: film ve dizi için ayrı 500 benzersiz aday hedefi.
            // Tür bazında dolan havuz diğer türü durdurmaz.
            val types = when (type) {
                CatalogMediaType.MOVIE -> listOf(CatalogMediaType.MOVIE)
                CatalogMediaType.TV -> listOf(CatalogMediaType.TV)
                null -> CatalogMediaType.entries
            }
            val collected = CandidatePoolCollector.collect(
                types = types,
                fetchTrending = { page ->
                    (repository.trending(page) as? CatalogResult.Success)?.data
                },
                fetchDiscover = { mediaType, page, sort ->
                    (repository.discover(mediaType, page = page, sortBy = sort) as? CatalogResult.Success)?.data
                }
            )
            val enriched = enrichCandidates(collected)
            // P1.2: boş havuz geçici bir ağ hatasının sonucu olabilir. Boş
            // sonucu süreç ömrü boyunca önbelleğe almak "Sana Özel" akışını
            // uygulama yeniden başlatılana kadar kalıcı hatada bırakır; bu
            // yüzden yalnız dolu havuz saklanır.
            if (enriched.isNotEmpty()) poolCache[cacheKey] = enriched
            enriched
        }

    /**
     * Enrich a list of [MediaSummary] candidates with TMDB details (cast,
     * director, collection, runtime). Fetches details in parallel and falls
     * back to summary-only signals on failure.
     */
    private suspend fun enrichCandidates(summaries: List<MediaSummary>): List<CandidateSignals> =
        coroutineScope {
            // Enrichment is the expensive part (one TMDB detail request per
            // candidate). Spend the budget on the most popular candidates and
            // keep the rest as summary-only signals; concurrency is capped so a
            // cold start cannot burst through the rate limit.
            val ordered = summaries.sortedByDescending { it.popularity ?: 0.0 }
            val budgeted = ordered.take(ENRICH_LIMIT)
            val permits = Semaphore(ENRICH_PARALLELISM)
            val enriched = budgeted.map { summary ->
                async {
                    permits.withPermit {
                        val details = runSuspendCatching {
                            (repository.details(summary.mediaType, summary.id) as? CatalogResult.Success)?.data
                        }.getOrNull()
                        if (details != null) {
                            CandidateEnricher.fromSummaryAndDetails(summary, details)
                        } else {
                            summary.toSignals()
                        }
                    }
                }
            }.awaitAll()
            enriched + ordered.drop(ENRICH_LIMIT).map { it.toSignals() }
        }

    /** P2-8: tür süzgeci artık istemcide değil, TMDB sorgusunda (`with_genres`). */
    private fun genreParams(genreId: Int?): Map<String, String> =
        genreId?.let { mapOf("with_genres" to it.toString()) } ?: emptyMap()

    /** Yıl ve puan süzgeçleri proxy izin listesindeki sorgu parametrelerine çevrilir. */
    private fun filterParams(mediaType: String, filter: CatalogFilter): Map<String, String> {
        val params = linkedMapOf<String, String>()
        filter.year?.let { year ->
            val prefix = if (mediaType == "tv") "first_air_date" else "primary_release_date"
            params["$prefix.gte"] = String.format(java.util.Locale.US, "%d-01-01", year)
            params["$prefix.lte"] = String.format(java.util.Locale.US, "%d-12-31", year)
        }
        filter.minVote?.let { min ->
            if (min > 0) params["vote_average.gte"] = min.coerceAtMost(10.0)
                .let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
        }
        return params
    }

    private fun pageState(page: CatalogPage, fromCache: Boolean): CatalogLoadState {
        val items = page.items.map { it.toMediaUi() }
        if (fromCache) {
            // Çevrimdışıyken önbellekteki katalog gösterilir; boşsa dürüst
            // çevrimdışı durumu kalır.
            if (items.isEmpty()) return CatalogLoadState.Offline
            return CatalogLoadState.Content(
                items = items,
                page = page.page,
                hasMore = page.page < page.totalPages,
                fromCache = true
            )
        }
        if (items.isEmpty()) return CatalogLoadState.Empty()
        return CatalogLoadState.Content(items = items, page = page.page, hasMore = page.page < page.totalPages)
    }

    private fun stateFor(result: CatalogResult.Failure): CatalogLoadState =
        when (val error = result.error) {
            is CatalogError.Network,
            CatalogError.StaleCache -> CatalogLoadState.Offline
            is CatalogError.NotConfigured -> CatalogLoadState.NotConfigured()
            // DemoData, AccessProtected, Unauthorized, Parse ve Server ayrı
            // mesajlarla hata durumuna gider; hiçbiri canlı katalog sayılmaz.
            else -> CatalogLoadState.Error(error.userMessage)
        }

    private fun sortFor(type: CatalogMediaType, filter: CatalogFilter): String {
        val movie = type == CatalogMediaType.MOVIE
        return when (filter.id) {
            "top_rated" -> "vote_average.desc"
            "now_playing", "airing_today" ->
                if (movie) "primary_release_date.desc" else "first_air_date.desc"
            "upcoming" -> if (movie) "primary_release_date.asc" else "first_air_date.asc"
            else -> "popularity.desc"
        }
    }

    /** Remote rows are previews until the write path saves them. */
    private fun MediaSummary.toMediaUi(): MediaUi = MediaUi(
        key = "$mediaType:$id",
        profileId = "",
        mediaType = mediaType,
        mediaId = id.toString(),
        title = title,
        originalTitle = null,
        year = year?.toString(),
        overview = overview,
        tagline = null,
        posterPath = posterUrl,
        backdropPath = null,
        voteAverage = voteAverage,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        genreIds = genreIds
    )

    private fun MediaSummary.toSignals(): CandidateSignals = CandidateSignals(
        id = id,
        mediaType = mediaType,
        title = title,
        overview = overview,
        genreIds = genreIds,
        voteAverage = voteAverage,
        voteCount = voteCount,
        popularity = popularity,
        releaseDate = releaseDate,
        posterUrl = posterUrl
    )

    private fun CandidateSignals.toMediaUi(): MediaUi = MediaUi(
        key = mediaKey,
        profileId = "",
        mediaType = mediaType,
        mediaId = id.toString(),
        title = title,
        originalTitle = null,
        year = releaseDate?.take(4),
        overview = overview,
        tagline = null,
        posterPath = posterUrl,
        backdropPath = null,
        voteAverage = voteAverage,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null,
        genreIds = genreIds
    )

    private companion object {
        /** A12: havuz hedefi tür başına 500; film + dizi = 1000 aday. */
        const val ENRICH_LIMIT = 500
        const val ENRICH_PARALLELISM = 4
    }
}

/**
 * Kaydetme yolu: TMDB liste yanıtlarında `number_of_episodes` yoktur; yalnız
 * detay yanıtı taşır. Dizi kaydı için değer bir kez okunur ve kayda yazılır.
 * Böylece "+1 bölüm" son bölümde `completed` olur. Arama başarısız olursa kayıt
 * engellenmez; öğe değişmeden döner.
 */
internal suspend fun withTmdbEpisodeCount(
    item: MediaUi,
    loadDetails: suspend (String, Long) -> MediaDetails?
): MediaUi {
    if (item.mediaType != "tv" || item.numberOfEpisodes != null) return item
    val id = item.mediaId.toLongOrNull() ?: return item
    val details = runSuspendCatching { loadDetails(item.mediaType, id) }.getOrNull() ?: return item
    val episodes = details.numberOfEpisodes?.takeIf { it > 0 } ?: return item
    return item.copy(numberOfEpisodes = episodes)
}
