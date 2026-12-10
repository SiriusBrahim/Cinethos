package app.cinethos.mobile.ui.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.model.MediaUi

/**
 * NavHost-independent Discover session. The state is owned by CinethosApp,
 * not by the destination composition, so opening a detail route cannot discard
 * loaded pages, selected filters, or pagination progress.
 */
class DiscoverSessionState {
    val mediaTypeState = mutableStateOf<CatalogMediaType?>(CatalogMediaType.MOVIE)
    val selectedFilterIdState = mutableStateOf("for_you")
    val catalogState: MutableState<CatalogLoadState> = mutableStateOf(CatalogLoadState.Idle)
    val reloadTokenState = mutableIntStateOf(0)

    /** Pages loaded so far for the active filter, kept across detail routes. */
    val catalogItemsState = mutableStateOf<List<MediaUi>>(emptyList())
    val catalogPageState = mutableIntStateOf(1)
    val catalogHasMoreState = mutableStateOf(false)
    val catalogLoadingMoreState = mutableStateOf(false)
    val catalogPageTokenState = mutableIntStateOf(0)
    val selectedGenreIdState = mutableStateOf<Int?>(null)
    val hideListedItemsState = mutableStateOf(false)
    val lastCatalogPageRequestKeyState = mutableStateOf<String?>(null)

    val forYouStateState: MutableState<RecommendationLoadState> =
        mutableStateOf(RecommendationLoadState.Idle)
    val seenKeysState = mutableStateOf<Set<String>>(emptySet())
    val accumulatedRecommendationsState =
        mutableStateOf<List<RecommendationItem>>(emptyList())
    val loadingMoreState = mutableStateOf(false)
    val forYouTokenState = mutableIntStateOf(0)

    val scopeKeyState = mutableStateOf<String?>(null)
    val lastCatalogRequestKeyState = mutableStateOf<String?>(null)
    val lastForYouRequestKeyState = mutableStateOf<String?>(null)

    /**
     * P1-3 / A14: yeni oturum kurulurken [app.cinethos.mobile.ui.viewmodel.DiscoverViewModel]
     * içindeki kurtarılmış seçimler uygulanır. Yalnız ilk oluşturmada çağrılır;
     * mevcut oturumu ezmez.
     */
    fun restoreSelection(
        mediaType: CatalogMediaType?,
        filterId: String,
        genreId: Int?
    ) {
        mediaTypeState.value = mediaType
        selectedFilterIdState.value = filterId
        selectedGenreIdState.value = genreId
    }
}
