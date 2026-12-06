package app.cinethos.mobile.ui.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState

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
}
