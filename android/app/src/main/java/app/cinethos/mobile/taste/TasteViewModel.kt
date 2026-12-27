package app.cinethos.mobile.taste

import app.cinethos.mobile.CinethosSharedMediaStateBridge
import app.cinethos.mobile.DetailWatchState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


class CinethosTasteViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        TasteUiState(
            personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
            signatureScore = 83,
            signatureTraits = SampleTasteData.defaultTraits,
            sampleTitles = SampleTasteData.sampleTitles,
            selectedTier = TasteMatchTier.SIGNATURE,
            selectedFormat = TasteMediaFormat.ALL,
            selectedGenre = null,
            sortBy = TasteSortOrder.MATCH_DESC,
            hasMore = true,
            isLoadingMore = false
        )
    )
    val uiState: StateFlow<TasteUiState> = _uiState.asStateFlow()

    private val asyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun selectTier(tier: TasteMatchTier) {
        _uiState.update { state ->
            if (state.selectedTier == tier) state
            else state.copy(selectedTier = tier, selectedGenre = null)
        }
    }

    fun selectFormat(format: TasteMediaFormat) {
        _uiState.update { state ->
            if (state.selectedFormat == format) state
            else state.copy(selectedFormat = format, selectedGenre = null)
        }
    }

    fun selectGenre(genre: String?) {
        _uiState.update { state ->
            val nextGenre = if (state.selectedGenre == genre) null else genre
            state.copy(selectedGenre = nextGenre)
        }
    }

    fun selectSort(sortOrder: TasteSortOrder) {
        _uiState.update { state ->
            if (state.sortBy == sortOrder) state else state.copy(sortBy = sortOrder)
        }
    }

    fun toggleWatchlist(mediaId: String) {
        var addedNow = false
        _uiState.update { state ->
            val alreadySaved = mediaId in state.savedMediaIds
            val updated = if (alreadySaved) state.savedMediaIds - mediaId else state.savedMediaIds + mediaId
            addedNow = !alreadySaved
            state.copy(
                savedMediaIds = updated,
                lastAddedFeedback = if (addedNow) "İzleme listene eklendi" else null
            )
        }
        val title = (SampleTasteData.sampleTitles + SampleTasteData.extraPageTitles)
            .firstOrNull { it.id == mediaId }?.title
        if (title != null) {
            CinethosSharedMediaStateBridge.onWatchStateChanged(
                title,
                if (addedNow) DetailWatchState.WATCHLIST else DetailWatchState.NONE
            )
        }
        if (addedNow) {
            asyncScope.launch {
                delay(1800L)
                _uiState.update { state ->
                    if (state.lastAddedFeedback == "İzleme listene eklendi") {
                        state.copy(lastAddedFeedback = null)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(lastAddedFeedback = null) }
    }

    fun retry() { _uiState.update { it.copy(isLoading = false, errorMessage = null) } }

    fun setLoading(loading: Boolean) { _uiState.update { it.copy(isLoading = loading) } }

    fun setError(message: String?) { _uiState.update { it.copy(errorMessage = message, isLoading = false) } }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoadingMore || !current.hasMore) return

        _uiState.update { it.copy(isLoadingMore = true) }
        asyncScope.launch {
            delay(350L)
            _uiState.update { state ->
                val existingIds = state.sampleTitles.mapTo(hashSetOf()) { it.id }
                val additions = SampleTasteData.extraPageTitles.filterNot { it.id in existingIds }
                state.copy(
                    sampleTitles = state.sampleTitles + additions,
                    hasMore = false,
                    isLoadingMore = false
                )
            }
        }
    }
}
