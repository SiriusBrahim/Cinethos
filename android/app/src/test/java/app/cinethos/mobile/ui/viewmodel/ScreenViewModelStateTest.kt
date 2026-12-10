package app.cinethos.mobile.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.model.LibraryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P1-3 / A14 — ViewModel ve SavedStateHandle geri yükleme.
 *
 * Yeni bir ViewModel aynı [SavedStateHandle] ile kurulduğunda süreç ölümünden
 * sonraki durumu temsil eder: seçimler geri gelmeli. Cihazda gerçek süreç
 * ölümü testi yapılmadı (NOT RUN).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenViewModelStateTest {

    @Test
    fun librarySelectionSurvivesARecreatedViewModel() {
        val handle = SavedStateHandle()
        val first = LibraryViewModel(handle)
        assertEquals(LibraryFilter.ALL, first.filter)
        assertEquals(LibrarySort.DEFAULT, first.sort)
        assertNull(first.mediaType)

        first.selectFilter(LibraryFilter.COMPLETED)
        first.selectMediaType("tv")
        first.selectSort(LibrarySort.RATING)

        val restored = LibraryViewModel(handle)
        assertEquals(LibraryFilter.COMPLETED, restored.filter)
        assertEquals("tv", restored.mediaType)
        assertEquals(LibrarySort.RATING, restored.sort)
    }

    @Test
    fun libraryResetClearsThePersistedFilter() {
        val handle = SavedStateHandle()
        val first = LibraryViewModel(handle)
        first.selectFilter(LibraryFilter.WATCHLIST)
        first.selectMediaType("movie")

        first.resetFilters()

        val restored = LibraryViewModel(handle)
        assertEquals(LibraryFilter.ALL, restored.filter)
        assertNull(restored.mediaType)
    }

    @Test
    fun discoverSelectionSurvivesARecreatedViewModel() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        assertEquals(CatalogMediaType.MOVIE, first.restoredMediaType())
        assertEquals("for_you", first.restoredFilterId())
        assertNull(first.restoredGenreId())

        first.persist(CatalogMediaType.TV, "gems", 18)

        val restored = DiscoverViewModel(handle)
        assertEquals(CatalogMediaType.TV, restored.restoredMediaType())
        assertEquals("gems", restored.restoredFilterId())
        assertEquals(18, restored.restoredGenreId())
    }

    @Test
    fun discoverAllScopeRoundTripsAsNull() {
        val handle = SavedStateHandle()
        DiscoverViewModel(handle).persist(null, "popular", null)

        val restored = DiscoverViewModel(handle)
        assertNull("Tümü kapsamı null olarak geri gelmeli.", restored.restoredMediaType())
        assertEquals("popular", restored.restoredFilterId())
        assertNull(restored.restoredGenreId())
    }
}
