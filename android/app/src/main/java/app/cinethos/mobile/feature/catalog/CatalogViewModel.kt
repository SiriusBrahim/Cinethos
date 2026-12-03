package app.cinethos.mobile.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.cinethos.mobile.core.network.CatalogError
import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CatalogTab(val label: String) {
    TRENDING("Trend"),
    MOVIES("Film"),
    SERIES("Dizi"),
    SEARCH("Arama")
}

data class CatalogUiState(
    val configured: Boolean,
    val tab: CatalogTab = CatalogTab.TRENDING,
    val query: String = "",
    val items: List<MediaSummary> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val empty: Boolean = false
) {
    val canLoadMore: Boolean get() = page < totalPages && items.isNotEmpty() && !loading && !loadingMore
}

class CatalogViewModel(
    private val repository: TmdbCatalogRepository,
    private val configured: Boolean,
    private val initialTab: CatalogTab = CatalogTab.TRENDING
) : ViewModel() {

    private val _state = MutableStateFlow(
        CatalogUiState(configured = configured, tab = initialTab, empty = !configured)
    )
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    init {
        if (configured) load(reset = true)
    }

    fun onQueryChange(value: String) {
        _state.value = _state.value.copy(query = value)
    }

    fun selectTab(tab: CatalogTab) {
        if (_state.value.tab == tab && _state.value.items.isNotEmpty()) return
        _state.value = _state.value.copy(tab = tab, items = emptyList(), page = 0, error = null)
        if (tab != CatalogTab.SEARCH || _state.value.query.isNotBlank()) load(reset = true)
    }

    fun submitSearch() {
        if (_state.value.query.isBlank()) return
        _state.value = _state.value.copy(tab = CatalogTab.SEARCH, items = emptyList(), page = 0)
        load(reset = true)
    }

    fun retry() {
        load(reset = true)
    }

    fun loadMore() {
        val current = _state.value
        if (!current.canLoadMore) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        val current = _state.value
        if (!current.configured) return
        if (reset) {
            _state.value = current.copy(loading = true, error = null, empty = false)
        } else {
            _state.value = current.copy(loadingMore = true, error = null)
        }
        val nextPage = if (reset) 1 else current.page + 1
        viewModelScope.launch {
            val result = when (current.tab) {
                CatalogTab.SEARCH -> repository.search(current.query, nextPage)
                CatalogTab.TRENDING -> repository.trending(nextPage)
                CatalogTab.MOVIES -> repository.discover("movie", nextPage)
                CatalogTab.SERIES -> repository.discover("tv", nextPage)
            }
            apply(result, reset)
        }
    }

    private fun apply(result: CatalogResult<CatalogPage>, reset: Boolean) {
        val current = _state.value
        when (result) {
            is CatalogResult.Success -> {
                val merged = if (reset) result.data.items else current.items + result.data.items
                _state.value = current.copy(
                    items = merged.distinctBy { "${it.mediaType}:${it.id}" },
                    page = result.data.page,
                    totalPages = result.data.totalPages,
                    loading = false,
                    loadingMore = false,
                    offline = result.fromCache,
                    error = result.staleReason?.let { cacheNote(it) },
                    empty = merged.isEmpty()
                )
            }

            is CatalogResult.Failure -> {
                _state.value = current.copy(
                    loading = false,
                    loadingMore = false,
                    error = result.error.userMessage,
                    offline = result.error is CatalogError.Network,
                    empty = current.items.isEmpty()
                )
            }
        }
    }

    private fun cacheNote(reason: CatalogError): String = when (reason) {
        is CatalogError.Network -> "Çevrimdışısınız; önbellekteki katalog gösteriliyor."
        is CatalogError.Server -> "TMDB'ye ulaşılamadı; önbellekteki katalog gösteriliyor."
        else -> reason.userMessage
    }

    class Factory(
        private val repository: TmdbCatalogRepository,
        private val configured: Boolean,
        private val initialTab: CatalogTab
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CatalogViewModel(repository, configured, initialTab) as T
    }
}
