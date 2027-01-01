package app.cinethos.mobile.ui.viewmodel

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.appendCatalogPage
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.state.DiscoverSessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * P1-3 / A14 — Keşfet ekranı kapsam/filtre/tür seçimi, sayfa ilerlemesi ve
 * yükleme/boş/hata durumları.
 *
 * Süreç ölümünden sonra seçimler, yüklenen sayfa sayısı ve son bilinen
 * yükleme durumu [SavedStateHandle]'dan geri gelir. Sayfa içeriği ve öneri
 * birikimi ağdan yeniden yüklenir (geçici durumlar kalıcı sayılmaz; kalıcı
 * sayılsaydı eski hata/yükleme ekranı gösterilirdi).
 *
 * Oturum nesnesi ([app.cinethos.mobile.ui.state.DiscoverSessionState]) hâlâ
 * NavHost üstünde tutulur; detay rotasından dönüşte yüklenen sayfaları korur.
 * Burada taşınan durumlar süreç ölümüne dayanıklılık içindir. İstek
 * tekilleştirme anahtarları ve birikim listeleri bilerek yalnız oturum
 * ömründedir: süreç ölümünden sonra ağdan yeniden üretilirler.
 *
 * P1-3 / A14 kapanışı: katalog ve öneri çağrılarını (repository
 * orkestrasyonu) artık bu sınıf yürütür. Ekran yalnız niyeti bildirir ve
 * sonucu gösterir; hangi isteğin ne zaman atılacağını ViewModel belirler.
 */
class DiscoverViewModel(
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    // --- Oturum ömründeki istek tekilleştirme anahtarları -------------------
    // SavedStateHandle'da tutulmaz: süreç ölümünden sonra ilk istek yeniden
    // atılmalıdır, aksi hâlde ekran boş kalır.
    private var scopeKey: String? = null
    private var lastCatalogRequestKey: String? = null
    private var lastCatalogPageRequestKey: String? = null
    private var lastForYouRequestKey: String? = null
    private var selectionRestored = false

    // P1.2: geçici ağ hataları sınırlı sayıda ve artan bekleme ile yeniden
    // denenir. Sonsuz döngü yoktur; iptal her denemede hemen dışarı çıkar.
    internal var maxCatalogAttempts: Int = 3
    internal var retryBackoffMs: Long = 200L
    internal var retryDelay: suspend (Long) -> Unit = { delay(it) }

    /** Testler için sayaç: ağ geçidine giden gerçek katalog çağrısı sayısı. */
    internal var catalogRequestCount = 0
        private set

    /** Testler için sayaç: ağ geçidine giden gerçek öneri çağrısı sayısı. */
    internal var forYouRequestCount = 0
        private set

    val catalogLoadStateState: MutableState<CatalogLoadState> =
        mutableStateOf(restoredCatalogLoadState())

    val recommendationLoadStateState: MutableState<RecommendationLoadState> =
        mutableStateOf(restoredRecommendationLoadState())

    fun restoredMediaType(): CatalogMediaType? =
        when (savedState.get<String>(KEY_SCOPE)) {
            SCOPE_ALL -> null
            SCOPE_TV -> CatalogMediaType.TV
            SCOPE_MOVIE -> CatalogMediaType.MOVIE
            else -> DEFAULT_MEDIA_TYPE
        }

    fun restoredFilterId(): String = savedState.get<String>(KEY_FILTER) ?: DEFAULT_FILTER_ID

    fun restoredGenreId(): Int? = savedState.get<Int>(KEY_GENRE)

    fun restoredYear(): Int = savedState.get<Int>(KEY_YEAR) ?: 0

    fun restoredMinVote(): Double? = savedState.get<Double>(KEY_MIN_VOTE)

    /** P1-3 devamı: süreç ölümünde son yüklenen sayfa ve sayfalama durumu. */
    fun restoredCatalogPage(): Int = savedState.get<Int>(KEY_PAGE) ?: 1

    fun restoredCatalogHasMore(): Boolean = savedState.get<Boolean>(KEY_HAS_MORE) ?: false

    fun restoredHideListedItems(): Boolean = savedState.get<Boolean>(KEY_HIDE_LISTED) ?: false

    fun restoredCatalogLoadState(): CatalogLoadState =
        catalogLoadStateFromTag(savedState.get<String>(KEY_CATALOG_STATE))

    fun restoredRecommendationLoadState(): RecommendationLoadState =
        recommendationLoadStateFromTag(savedState.get<String>(KEY_RECO_STATE))

    /** Ekran her seçim değişiminde çağırır; değer süreç ölümüne dayanır. */
    fun persist(mediaType: CatalogMediaType?, filterId: String, genreId: Int?) {
        savedState[KEY_SCOPE] = mediaType?.value ?: SCOPE_ALL
        savedState[KEY_FILTER] = filterId
        savedState[KEY_GENRE] = genreId
    }

    fun persistFilters(year: Int, minVote: Double?) {
        savedState[KEY_YEAR] = year
        savedState[KEY_MIN_VOTE] = minVote
    }

    /** Sayfa ilerlemesi ve gizleme tercihi ayrı anahtarlarda tutulur. */
    fun persistProgress(page: Int, hasMore: Boolean, hideListedItems: Boolean) {
        savedState[KEY_PAGE] = page.coerceAtLeast(1)
        savedState[KEY_HAS_MORE] = hasMore
        savedState[KEY_HIDE_LISTED] = hideListedItems
    }

    /** Yükleme/boş/hata durumunun son bilinen etiketini saklar. */
    fun persistCatalogLoadState(state: CatalogLoadState) {
        savedState[KEY_CATALOG_STATE] = state.catalogTag()
        catalogLoadStateState.value = state
    }

    fun persistRecommendationLoadState(state: RecommendationLoadState) {
        savedState[KEY_RECO_STATE] = state.recommendationTag()
        recommendationLoadStateState.value = state
    }

    /**
     * Kurtarılmış seçimleri yeni oturum nesnesine uygular. Her ViewModel
     * örneğinde bir kez çalışır; kullanıcı seçimini ezmez.
     */
    fun restoreSelectionInto(session: DiscoverSessionState) {
        if (selectionRestored) return
        selectionRestored = true
        session.restoreSelection(
            mediaType = restoredMediaType(),
            filterId = restoredFilterId(),
            genreId = restoredGenreId()
        )
        session.selectedYearState.intValue = restoredYear()
        session.selectedMinVoteState.value = restoredMinVote()
    }

    /**
     * Profil veya tür kapsamı değiştiğinde oturumun geçici durumunu temizler.
     * İlk çağrıda süreç ölümünden kurtarılan sayfa/gizleme durumu uygulanır.
     * Dönen değer: kapsam gerçekten değişti mi?
     */
    fun applyScope(
        session: DiscoverSessionState,
        profileId: String?,
        mediaType: CatalogMediaType?,
        hideListedItems: Boolean
    ): Boolean {
        val nextKey = "${profileId.orEmpty()}:${mediaType?.value ?: SCOPE_ALL}"
        if (scopeKey == null) {
            // Süreç ölümünden sonraki ilk kurulum: sayfa ilerlemesi ve gizleme
            // tercihi SavedStateHandle'dan geri gelir, sıfırlanmaz.
            scopeKey = nextKey
            session.catalogPageState.intValue = restoredCatalogPage()
            session.catalogHasMoreState.value = restoredCatalogHasMore()
            session.hideListedItemsState.value = restoredHideListedItems() || hideListedItems
            return false
        }
        if (scopeKey == nextKey) return false
        scopeKey = nextKey
        session.seenKeysState.value = emptySet()
        session.accumulatedRecommendationsState.value = emptyList()
        session.loadingMoreState.value = false
        session.catalogItemsState.value = emptyList()
        session.catalogPageState.intValue = 1
        session.catalogHasMoreState.value = false
        session.catalogLoadingMoreState.value = false
        session.catalogPageTokenState.intValue = 0
        session.selectedGenreIdState.value = null
        session.selectedYearState.intValue = 0
        session.selectedMinVoteState.value = null
        session.hideListedItemsState.value = hideListedItems
        lastCatalogRequestKey = null
        lastCatalogPageRequestKey = null
        lastForYouRequestKey = null
        resetScopeState()
        return true
    }

    /**
     * İlk katalog sayfasını yükler. Aynı anahtarla ikinci çağrı ağ geçidine
     * gitmez (istek tekilleştirme), böylece yeniden kompozisyon çift istek
     * üretmez.
     */
    suspend fun loadCatalog(
        session: DiscoverSessionState,
        gateway: CatalogGateway,
        filters: List<CatalogFilter>,
        mediaType: CatalogMediaType?,
        filterId: String,
        genreId: Int?,
        reloadToken: Int,
        year: Int? = null,
        minVote: Double? = null
    ) {
        if (filterId == DEFAULT_FILTER_ID) return
        val requestKey =
            "${mediaType?.value ?: SCOPE_ALL}:$filterId:${genreId ?: "-"}:${year ?: "-"}:${minVote ?: "-"}:$reloadToken"
        if (lastCatalogRequestKey == requestKey) return
        if (!gateway.isConfigured) {
            // Configuration can become available after app startup. Do not
            // memoize this state: the next resume/recomposition must retry.
            setCatalogState(session, CatalogLoadState.NotConfigured())
            lastCatalogRequestKey = null
            return
        }
        val baseFilter = filters.firstOrNull { it.id == filterId } ?: filters.firstOrNull()
            ?: return
        val filter = baseFilter.copy(year = year, minVote = minVote)
        setCatalogState(session, CatalogLoadState.Loading)
        var attempt = 0
        var resolved: CatalogLoadState? = null
        while (resolved == null) {
            attempt++
            catalogRequestCount++
            val result = try {
                if (mediaType == null) {
                    gateway.discoverAll(filter, genreId)
                } else {
                    gateway.discover(mediaType, filter, genreId)
                }
            } catch (cancelled: CancellationException) {
                // İptal hata değildir; yarım kalan istek anahtarı sonraki girişi engellemez.
                lastCatalogRequestKey = null
                lastCatalogPageRequestKey = null
                session.catalogLoadingMoreState.value = false
                setCatalogState(session, CatalogLoadState.Idle)
                throw cancelled
            } catch (_: Exception) {
                CatalogLoadState.Error("Katalog yüklenemedi. Lütfen yeniden deneyin.")
            }
            if (result.isTransientCatalogFailure() && attempt < maxCatalogAttempts) {
                retryDelay(retryBackoffMs * attempt)
            } else {
                resolved = result
            }
        }
        val loaded = resolved
        if (loaded is CatalogLoadState.Content) {
            session.catalogItemsState.value = loaded.items
            session.catalogPageState.intValue = loaded.page
            session.catalogHasMoreState.value = loaded.hasMore
        } else {
            session.catalogItemsState.value = emptyList()
            session.catalogPageState.intValue = 1
            session.catalogHasMoreState.value = false
        }
        session.catalogLoadingMoreState.value = false
        lastCatalogPageRequestKey = null
        setCatalogState(session, loaded)
        // Başarısız istek "tamamlandı" sayılmaz: aynı anahtarla ekrana geri
        // dönüldüğünde veya uygulama öne geldiğinde istek yeniden çalışır.
        lastCatalogRequestKey = if (loaded.isTransientCatalogFailure()) null else requestKey
    }

    /**
     * Sonraki katalog sayfasını yükler. Aynı sayfa anahtarı ikinci kez
     * istenmez; hata veya boş sayfa sayfalamayı durdurur ama yüklenmiş
     * satırları korur.
     */
    suspend fun loadNextCatalogPage(
        session: DiscoverSessionState,
        gateway: CatalogGateway,
        filters: List<CatalogFilter>,
        mediaType: CatalogMediaType?,
        filterId: String,
        genreId: Int?,
        pageToken: Int,
        year: Int? = null,
        minVote: Double? = null
    ) {
        if (filterId == DEFAULT_FILTER_ID || pageToken == 0) return
        if (!session.catalogHasMoreState.value || session.catalogLoadingMoreState.value) return
        val pageRequestKey =
            "${mediaType?.value ?: SCOPE_ALL}:$filterId:${genreId ?: "-"}:${year ?: "-"}:${minVote ?: "-"}:$pageToken"
        if (lastCatalogPageRequestKey == pageRequestKey) return
        lastCatalogPageRequestKey = pageRequestKey
        val baseFilter = filters.firstOrNull { it.id == filterId } ?: filters.firstOrNull()
            ?: return
        val filter = baseFilter.copy(year = year, minVote = minVote)
        session.catalogLoadingMoreState.value = true
        catalogRequestCount++
        val nextPage = session.catalogPageState.intValue + 1
        val next = try {
            if (mediaType == null) {
                gateway.discoverAllPage(filter, nextPage, genreId)
            } else {
                gateway.discoverPage(mediaType, filter, nextPage, genreId)
            }
        } catch (cancelled: CancellationException) {
            session.catalogLoadingMoreState.value = false
            lastCatalogPageRequestKey = null
            throw cancelled
        } catch (_: Exception) {
            session.catalogLoadingMoreState.value = false
            lastCatalogPageRequestKey = null
            session.catalogHasMoreState.value = false
            persistCatalogLoadState(CatalogLoadState.Error("Sonraki sayfa yüklenemedi. Lütfen yeniden deneyin."))
            return
        }
        if (next is CatalogLoadState.Content) {
            session.catalogItemsState.value =
                appendCatalogPage(session.catalogItemsState.value, next.items)
            session.catalogPageState.intValue = next.page
            session.catalogHasMoreState.value = next.hasMore
        } else {
            session.catalogHasMoreState.value = false
        }
        session.catalogLoadingMoreState.value = false
    }

    /**
     * "Sana Özel" akışını yükler. Gösterilen anahtarlar oturumda birikir;
     * aynı yapım ikinci kez listeye eklenmez. Anahtar ve birikim listesi
     * süreç ölümünde kaybolur, sonraki açılışta ağdan yeniden üretilir.
     */
    suspend fun loadForYou(
        session: DiscoverSessionState,
        gateway: CatalogGateway,
        profileId: String?,
        mediaType: CatalogMediaType?,
        forYouToken: Int,
        limit: Int
    ) {
        val requestKey = "${profileId.orEmpty()}:${mediaType?.value ?: SCOPE_ALL}:$forYouToken"
        if (lastForYouRequestKey == requestKey) return
        if (!gateway.isConfigured) {
            // Configuration can become available after app startup. Do not
            // memoize NotConfigured as a completed recommendation request.
            setRecommendationState(session, RecommendationLoadState.NotConfigured)
            lastForYouRequestKey = null
            return
        }
        val accumulated = session.accumulatedRecommendationsState.value
        if (accumulated.isEmpty()) {
            setRecommendationState(session, RecommendationLoadState.Loading)
        } else {
            session.loadingMoreState.value = true
        }
        val seen = session.seenKeysState.value
        var attempt = 0
        var resolved: RecommendationLoadState? = null
        while (resolved == null) {
            attempt++
            forYouRequestCount++
            var result = try {
                gateway.forYou(profileId, mediaType, seen, limit)
            } catch (cancelled: CancellationException) {
                session.loadingMoreState.value = false
                lastForYouRequestKey = null
                if (accumulated.isEmpty()) setRecommendationState(session, RecommendationLoadState.Idle)
                throw cancelled
            } catch (_: Exception) {
                RecommendationLoadState.Error("Öneriler yüklenemedi. Lütfen yeniden deneyin.")
            }
            if (result is RecommendationLoadState.Error) {
                if (attempt < maxCatalogAttempts) {
                    retryDelay(retryBackoffMs * attempt)
                    result = RecommendationLoadState.Loading
                } else {
                    resolved = result
                }
            } else {
                resolved = result
            }
        }
        val next = resolved
        when (next) {
            is RecommendationLoadState.Content -> {
                val additions = next.items.filter { candidate ->
                    candidate.media.key !in seen
                }
                val merged = accumulated + additions
                session.accumulatedRecommendationsState.value = merged
                session.seenKeysState.value = seen + additions.map { it.media.key }
                setRecommendationState(
                    session,
                    RecommendationLoadState.Content(
                        items = merged,
                        exhausted = next.exhausted || additions.isEmpty()
                    )
                )
            }
            is RecommendationLoadState.Empty -> {
                if (accumulated.isNotEmpty()) {
                    setRecommendationState(
                        session,
                        RecommendationLoadState.Content(items = accumulated, exhausted = true)
                    )
                } else {
                    setRecommendationState(session, next)
                }
            }
            else -> setRecommendationState(session, next)
        }
        session.loadingMoreState.value = false
        lastForYouRequestKey = if (next is RecommendationLoadState.Error) null else requestKey
    }

    /** "Listeyi sıfırla": birikim ve tekilleştirme anahtarları temizlenir. */
    fun resetForYou(session: DiscoverSessionState) {
        session.seenKeysState.value = emptySet()
        session.accumulatedRecommendationsState.value = emptyList()
        session.loadingMoreState.value = false
        setRecommendationState(session, RecommendationLoadState.Idle)
        lastForYouRequestKey = null
    }

    private fun CatalogLoadState.isTransientCatalogFailure(): Boolean =
        this is CatalogLoadState.Error || this is CatalogLoadState.Offline

    private fun setCatalogState(session: DiscoverSessionState, next: CatalogLoadState) {
        persistCatalogLoadState(next)
        session.catalogState.value = next
    }

    private fun setRecommendationState(
        session: DiscoverSessionState,
        next: RecommendationLoadState
    ) {
        persistRecommendationLoadState(next)
        session.forYouStateState.value = next
    }

    /**
     * Tür/süzgeç/profil değiştiğinde eski sayfa ve yükleme durumu sıfırlanır;
     * yeni kapsam için temiz bir başlangıç sağlanır.
     */
    fun resetScopeState() {
        savedState[KEY_PAGE] = 1
        savedState[KEY_HAS_MORE] = false
        savedState[KEY_CATALOG_STATE] = CatalogLoadState.Idle.catalogTag()
        savedState[KEY_RECO_STATE] = RecommendationLoadState.Idle.recommendationTag()
        catalogLoadStateState.value = CatalogLoadState.Idle
        recommendationLoadStateState.value = RecommendationLoadState.Idle
    }

    companion object {
        const val SCOPE_ALL = "all"
        const val SCOPE_MOVIE = "movie"
        const val SCOPE_TV = "tv"
        const val DEFAULT_FILTER_ID = "for_you"
        private val DEFAULT_MEDIA_TYPE = CatalogMediaType.MOVIE

        private const val KEY_SCOPE = "discover.scope"
        private const val KEY_FILTER = "discover.filter"
        private const val KEY_GENRE = "discover.genre"
        private const val KEY_YEAR = "discover.year"
        private const val KEY_MIN_VOTE = "discover.minVote"
        private const val KEY_PAGE = "discover.page"
        private const val KEY_HAS_MORE = "discover.hasMore"
        private const val KEY_HIDE_LISTED = "discover.hideListed"
        private const val KEY_CATALOG_STATE = "discover.catalogState"
        private const val KEY_RECO_STATE = "discover.recoState"

        /** Testler ve ekranlar için sabit filtre kimliği doğrulaması. */
        fun isKnownFilter(filter: app.cinethos.mobile.ui.contract.CatalogFilter): Boolean =
            filter.id.isNotBlank()

        private fun CatalogLoadState.catalogTag(): String = when (this) {
            CatalogLoadState.Idle -> "Idle"
            is CatalogLoadState.NotConfigured -> "NotConfigured"
            CatalogLoadState.Loading -> "Loading"
            CatalogLoadState.Offline -> "Offline"
            is CatalogLoadState.Content -> "Content"
            is CatalogLoadState.Empty -> "Empty"
            is CatalogLoadState.Error -> "Error"
        }

        // Yalnız süreç ölümünden sonra anlamlı kalan durumlar geri gelir.
        // Loading/Content/Empty/Error ağ çağrısına bağlıdır; boş spinner veya
        // boş hata mesajı göstermemek için Idle olarak başlar.
        private fun catalogLoadStateFromTag(tag: String?): CatalogLoadState = when (tag) {
            "NotConfigured" -> CatalogLoadState.NotConfigured()
            "Offline" -> CatalogLoadState.Offline
            else -> CatalogLoadState.Idle
        }

        private fun RecommendationLoadState.recommendationTag(): String = when (this) {
            RecommendationLoadState.Idle -> "Idle"
            RecommendationLoadState.NotConfigured -> "NotConfigured"
            RecommendationLoadState.Unavailable -> "Unavailable"
            RecommendationLoadState.Loading -> "Loading"
            is RecommendationLoadState.Content -> "Content"
            is RecommendationLoadState.Empty -> "Empty"
            is RecommendationLoadState.Error -> "Error"
        }

        private fun recommendationLoadStateFromTag(tag: String?): RecommendationLoadState =
            when (tag) {
                "NotConfigured" -> RecommendationLoadState.NotConfigured
                "Unavailable" -> RecommendationLoadState.Unavailable
                else -> RecommendationLoadState.Idle
            }
    }
}
