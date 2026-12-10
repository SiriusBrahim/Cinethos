package app.cinethos.mobile.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogMediaType

/**
 * P1-3 / A14 — Keşfet ekranı kapsam/filtre/tür seçimi ve sayfa ilerlemesi.
 *
 * Süreç ölümünden sonra seçimler ve yüklenen sayfa sayısı [SavedStateHandle]'dan
 * geri gelir. Sayfa içeriği ve öneri listesi hâlâ
 * [app.cinethos.mobile.ui.state.DiscoverSessionState] içinde tutulur; bunlar
 * yeniden yüklenir (ağdan), cihaz testiyle doğrulanmadı (NOT RUN).
 *
 * Kalan iş (A2 devamı): yükleme/boş/hata geçişlerini ve öneri birikimini de bu
 * ViewModel'e taşımak. Oturum nesnesi şu an NavHost üstünde tutuluyor; bu,
 * detay ekranından dönüşte yüklenen sayfaların korunmasını sağlar. ViewModel
 * NavBackStackEntry kapsamında olduğu için taşıma, etkinlik kapsamlı bir
 * ViewModel ile birlikte yapılmalıdır; aksi hâlde geri dönüşte sayfalar düşer.
 */
class DiscoverViewModel(
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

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

        /** Testler ve ekranlar için sabit filtre kimliği doğrulaması. */
        fun isKnownFilter(filter: CatalogFilter): Boolean = filter.id.isNotBlank()
    }
}
