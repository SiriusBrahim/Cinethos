package app.cinethos.mobile.ui.viewmodel

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationLoadState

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
 * Burada taşınan durumlar süreç ölümüne dayanıklılık içindir. Kalan alanlar
 * (istek tekilleştirme anahtarları, birikim listeleri) gerekçeli olarak oturum
 * nesnesinde kalır: bunlar geçicidir ve süreç ölümünden sonra yeniden
 * kurulmalıdır.
 */
class DiscoverViewModel(
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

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

        private fun catalogLoadStateFromTag(tag: String?): CatalogLoadState = when (tag) {
            "NotConfigured" -> CatalogLoadState.NotConfigured()
            "Loading" -> CatalogLoadState.Loading
            "Offline" -> CatalogLoadState.Offline
            "Content" -> CatalogLoadState.Content(emptyList())
            "Empty" -> CatalogLoadState.Empty()
            "Error" -> CatalogLoadState.Error("")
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
                "Loading" -> RecommendationLoadState.Loading
                "Content" -> RecommendationLoadState.Content(emptyList())
                "Empty" -> RecommendationLoadState.Empty()
                "Error" -> RecommendationLoadState.Error("")
                else -> RecommendationLoadState.Idle
            }
    }
}
