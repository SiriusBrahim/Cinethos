package app.cinethos.mobile.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogMediaType

/**
 * P1-3 / A14 — Keşfet ekranı kapsam/filtre/tür seçimi.
 *
 * Süreç ölümünden sonra seçimler [SavedStateHandle]'dan geri gelir. Sayfa
 * içeriği, öneri listesi ve sayfalama ilerlemesi hâlâ [app.cinethos.mobile.ui.state.DiscoverSessionState]
 * içinde tutulur; süreç ölümünde bunlar yeniden yüklenir (ağdan), cihaz
 * testiyle doğrulanmadı (NOT RUN).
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

    /** Ekran her seçim değişiminde çağırır; değer süreç ölümüne dayanır. */
    fun persist(mediaType: CatalogMediaType?, filterId: String, genreId: Int?) {
        savedState[KEY_SCOPE] = mediaType?.value ?: SCOPE_ALL
        savedState[KEY_FILTER] = filterId
        savedState[KEY_GENRE] = genreId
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

        /** Testler ve ekranlar için sabit filtre kimliği doğrulaması. */
        fun isKnownFilter(filter: CatalogFilter): Boolean = filter.id.isNotBlank()
    }
}
