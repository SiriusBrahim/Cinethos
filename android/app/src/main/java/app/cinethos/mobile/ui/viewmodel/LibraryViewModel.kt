package app.cinethos.mobile.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.ui.model.LibraryFilter

/**
 * P1-3 / A14 — Kütüphane ekranı filtre durumu.
 *
 * Seçili durum, tür ve sıralama süreç ölümünden sonra [SavedStateHandle]'dan
 * geri gelir. Yükleme/boş/hata durumları hâlâ ekranın kendi veri akışında;
 * bu sınıf yalnız kullanıcı seçimlerini sahiplenir.
 */
class LibraryViewModel(
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    var filter by mutableStateOf(restoreFilter())
        private set
    var mediaType by mutableStateOf(savedState.get<String>(KEY_MEDIA_TYPE))
        private set
    var sort by mutableStateOf(restoreSort())
        private set

    fun selectFilter(value: LibraryFilter) {
        filter = value
        savedState[KEY_FILTER] = value.name
    }

    fun selectMediaType(value: String?) {
        mediaType = value
        savedState[KEY_MEDIA_TYPE] = value
    }

    fun selectSort(value: LibrarySort) {
        sort = value
        savedState[KEY_SORT] = value.name
    }

    fun resetFilters() {
        selectFilter(LibraryFilter.ALL)
        selectMediaType(null)
    }

    private fun restoreFilter(): LibraryFilter {
        val name = savedState.get<String>(KEY_FILTER) ?: return LibraryFilter.ALL
        return LibraryFilter.entries.firstOrNull { it.name == name } ?: LibraryFilter.ALL
    }

    private fun restoreSort(): LibrarySort {
        val name = savedState.get<String>(KEY_SORT) ?: return LibrarySort.DEFAULT
        return LibrarySort.entries.firstOrNull { it.name == name } ?: LibrarySort.DEFAULT
    }

    private companion object {
        const val KEY_FILTER = "library.filter"
        const val KEY_MEDIA_TYPE = "library.mediaType"
        const val KEY_SORT = "library.sort"
    }
}
