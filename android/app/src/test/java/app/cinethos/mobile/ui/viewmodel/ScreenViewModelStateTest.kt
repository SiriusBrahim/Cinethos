package app.cinethos.mobile.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationLoadState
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
    fun discoverPageProgressSurvivesARecreatedViewModel() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        assertEquals(1, first.restoredCatalogPage())
        assertEquals(false, first.restoredCatalogHasMore())
        assertEquals(false, first.restoredHideListedItems())

        first.persistProgress(page = 4, hasMore = true, hideListedItems = true)

        val restored = DiscoverViewModel(handle)
        assertEquals("Yüklenen sayfa sayısı geri gelmeli.", 4, restored.restoredCatalogPage())
        assertEquals(true, restored.restoredCatalogHasMore())
        assertEquals(true, restored.restoredHideListedItems())
    }

    @Test
    fun discoverPageProgressNeverRestoresBelowOne() {
        val handle = SavedStateHandle()
        DiscoverViewModel(handle).persistProgress(page = 0, hasMore = false, hideListedItems = false)
        assertEquals(1, DiscoverViewModel(handle).restoredCatalogPage())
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

    // P1-3 / A14 — yükleme/boş/hata geçişleri ve SavedStateHandle geri yükleme.

    @Test
    fun discoverCatalogLoadStateTransitionsThroughAllStates() {
        val vm = DiscoverViewModel(SavedStateHandle())
        val states = listOf(
            CatalogLoadState.Loading,
            CatalogLoadState.Content(listOf(), 2, true),
            CatalogLoadState.Empty("boş"),
            CatalogLoadState.Error("hata"),
            CatalogLoadState.NotConfigured(),
            CatalogLoadState.Offline,
            CatalogLoadState.Idle
        )
        states.forEach { candidate ->
            vm.persistCatalogLoadState(candidate)
            assertEquals(candidate::class, vm.catalogLoadStateState.value::class)
        }
    }

    @Test
    fun discoverTransientCatalogErrorRestartsIdleAfterRecreation() {
        val handle = SavedStateHandle()
        DiscoverViewModel(handle).persistCatalogLoadState(CatalogLoadState.Error("ağ hatası"))

        val restored = DiscoverViewModel(handle)
        assertEquals(
            "Ağ hatası mesajı kalıcı değildir; boş hata yerine Idle başlar",
            CatalogLoadState.Idle::class,
            restored.restoredCatalogLoadState()::class
        )
        assertEquals(CatalogLoadState.Idle::class, restored.catalogLoadStateState.value::class)
    }

    @Test
    fun discoverTransientRecommendationContentRestartsIdleAfterRecreation() {
        val handle = SavedStateHandle()
        DiscoverViewModel(handle).persistRecommendationLoadState(
            RecommendationLoadState.Content(emptyList(), true)
        )

        val restored = DiscoverViewModel(handle)
        assertEquals(
            "Ağ kaynaklı içerik süreç ölümünden sonra yeniden yüklenmeli",
            RecommendationLoadState.Idle::class,
            restored.restoredRecommendationLoadState()::class
        )
        assertEquals(
            RecommendationLoadState.Idle::class,
            restored.recommendationLoadStateState.value::class
        )
    }

    @Test
    fun discoverStableLoadStatesSurviveARecreatedViewModel() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        first.persistCatalogLoadState(CatalogLoadState.NotConfigured())
        first.persistRecommendationLoadState(RecommendationLoadState.Unavailable)

        val restored = DiscoverViewModel(handle)
        assertEquals(
            CatalogLoadState.NotConfigured::class,
            restored.restoredCatalogLoadState()::class
        )
        assertEquals(RecommendationLoadState.Unavailable, restored.restoredRecommendationLoadState())
    }

    @Test
    fun discoverScopeResetClearsPersistedPageAndLoadStates() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        first.persistProgress(page = 5, hasMore = true, hideListedItems = true)
        first.persistCatalogLoadState(CatalogLoadState.Content(emptyList(), 5, true))
        first.persistRecommendationLoadState(RecommendationLoadState.Loading)

        first.resetScopeState()

        val restored = DiscoverViewModel(handle)
        assertEquals(1, restored.restoredCatalogPage())
        assertEquals(false, restored.restoredCatalogHasMore())
        assertEquals(CatalogLoadState.Idle::class, restored.restoredCatalogLoadState()::class)
        assertEquals(RecommendationLoadState.Idle::class, restored.restoredRecommendationLoadState()::class)
    }
}
