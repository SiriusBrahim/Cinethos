package app.cinethos.mobile.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.cinethos.mobile.core.network.CatalogError
import app.cinethos.mobile.core.network.CatalogResult
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.model.MediaDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DetailsUiState(
    val loading: Boolean = true,
    val details: MediaDetails? = null,
    val error: String? = null,
    val fromCache: Boolean = false
)

class DetailsViewModel(
    private val repository: TmdbCatalogRepository,
    private val mediaType: String,
    private val mediaId: Long,
    private val configured: Boolean
) : ViewModel() {

    private val _state = MutableStateFlow(DetailsUiState(loading = configured))
    val state: StateFlow<DetailsUiState> = _state.asStateFlow()

    init {
        if (!configured) {
            _state.value = DetailsUiState(
                loading = false,
                error = CatalogError.NotConfigured.userMessage
            )
        } else {
            load()
        }
    }

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val result = repository.details(mediaType, mediaId)) {
                is CatalogResult.Success -> _state.value = DetailsUiState(
                    loading = false,
                    details = result.data,
                    fromCache = result.fromCache,
                    error = result.staleReason?.userMessage
                )

                is CatalogResult.Failure -> _state.value = DetailsUiState(
                    loading = false,
                    error = result.error.userMessage
                )
            }
        }
    }

    class Factory(
        private val repository: TmdbCatalogRepository,
        private val mediaType: String,
        private val mediaId: Long,
        private val configured: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DetailsViewModel(repository, mediaType, mediaId, configured) as T
    }
}
