package app.cinethos.mobile.taste

import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosStatusKind
import app.cinethos.mobile.CinethosStatusPanel
import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.R
import app.cinethos.mobile.about.rememberReducedMotion
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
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


// ============================================================================
// 3. ROUTE & SCREEN
// ============================================================================

@Composable
fun CinethosTasteRoute(
    viewModel: CinethosTasteViewModel = viewModel(),
    onMediaClick: (String) -> Unit = {},
    onToggleWatchlist: ((String) -> Unit)? = null,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sharedWatchStates by CinethosSharedMediaStateBridge.watchStates.collectAsStateWithLifecycle()
    val synchronizedState = remember(state, sharedWatchStates) {
        val allTitles = SampleTasteData.sampleTitles + SampleTasteData.extraPageTitles
        val synchronizedSavedIds = allTitles.filter { item ->
            sharedWatchStates[item.title]?.let { it == DetailWatchState.WATCHLIST }
                ?: (item.id in state.savedMediaIds)
        }.map { it.id }.toSet()
        state.copy(savedMediaIds = synchronizedSavedIds)
    }
    val currentOnMediaClick by rememberUpdatedState(onMediaClick)
    val currentExternalToggle by rememberUpdatedState(onToggleWatchlist)
    val currentOnOpenProfile by rememberUpdatedState(onOpenProfile)

    val actions = remember(viewModel) {
        TasteActions(
            onSelectTier = viewModel::selectTier,
            onSelectFormat = viewModel::selectFormat,
            onSelectGenre = viewModel::selectGenre,
            onSelectSort = viewModel::selectSort,
            onToggleWatchlist = { id ->
                viewModel.toggleWatchlist(id)
                currentExternalToggle?.invoke(id)
            },
            onClearFeedback = viewModel::clearFeedback,
            onLoadMore = viewModel::loadMore,
            onMediaClick = { id ->
                val title = (SampleTasteData.sampleTitles + SampleTasteData.extraPageTitles)
                    .firstOrNull { it.id == id }
                    ?.title ?: id
                currentOnMediaClick(title)
            },
            onOpenProfile = { currentOnOpenProfile() },
            onRetry = viewModel::retry
        )
    }

    CinethosTasteScreen(
        state = synchronizedState,
        actions = actions,
        modifier = modifier
    )
}

@Composable
fun CinethosTasteScreen(
    state: TasteUiState,
    actions: TasteActions = TasteActions(),
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val reducedMotion = rememberReducedMotion()
    val activeTierColor = state.selectedTier.accentColor(palette)
    var inspectedItem by remember { mutableStateOf<TasteSampleTitle?>(null) }

    LaunchedEffect(state.lastAddedFeedback, reducedMotion) {
        if (state.lastAddedFeedback != null) {
            // Feedback is static; keep it visible longer when motion is reduced.
            delay(if (reducedMotion) 3200L else 1800L)
            actions.onClearFeedback()
        }
    }

    val tierTitles = remember(state.sampleTitles, state.selectedTier) {
        state.sampleTitles.filter { state.selectedTier.matches(it.matchPercent) }
    }

    val formatFilteredTitles = remember(tierTitles, state.selectedFormat) {
        if (state.selectedFormat == TasteMediaFormat.ALL) tierTitles
        else tierTitles.filter { it.format == state.selectedFormat }
    }

    val availableGenres = remember(formatFilteredTitles) {
        formatFilteredTitles.map { it.primaryGenre }.distinct().sorted()
    }

    val visibleTitles = remember(formatFilteredTitles, state.selectedGenre, state.sortBy) {
        val genreFiltered = state.selectedGenre?.let { selected ->
            formatFilteredTitles.filter { it.primaryGenre == selected }
        } ?: formatFilteredTitles

        when (state.sortBy) {
            TasteSortOrder.MATCH_DESC -> genreFiltered.sortedByDescending { it.matchPercent }
            TasteSortOrder.MATCH_ASC -> genreFiltered.sortedBy { it.matchPercent }
            TasteSortOrder.YEAR_DESC -> genreFiltered.sortedByDescending { parseYearSafely(it.year) }
            TasteSortOrder.YEAR_ASC -> genreFiltered.sortedBy { parseYearSafely(it.year) }
            TasteSortOrder.TITLE_ASC -> genreFiltered.sortedBy { it.title.lowercase() }
        }
    }

    CinethosResponsiveRoot(
        modifier = modifier.background(palette.background).testTag("screen-taste"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { layout ->
        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("taste-list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                state.isLoading -> item(key = "taste_loading") {
                    CinethosStatusPanel(CinethosStatusKind.LOADING, "Zevkin analiz ediliyor", "Sana uygun yapımlar ve eşleşme seviyeleri hazırlanıyor.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
                }
                state.errorMessage != null -> item(key = "taste_error") {
                    CinethosStatusPanel(CinethosStatusKind.ERROR, "Öneriler yüklenemedi", state.errorMessage, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), "Yeniden Dene", actions.onRetry)
                }
                state.sampleTitles.isEmpty() -> item(key = "taste_empty") {
                    CinethosStatusPanel(CinethosStatusKind.EMPTY, "Henüz kişisel önerin yok", "İzleme listene yapımlar ekledikçe Cinethos zevkine uygun öneriler oluşturmaya başlayacak.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
                }
                else -> {
            item(key = "taste_page_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CinethosSpacing.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Zevkim",
                        color = palette.textPrimary,
                        style = CinethosTypography.Headline,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Sinema zevkine göre keşfet.",
                        color = palette.textSecondary,
                        style = CinethosTypography.LabelMedium
                    )
                }
            }

            item(key = "taste_signature_card") {
                TasteSignatureCard(
                    personaTitle = state.personaTitle,
                    signatureScore = state.signatureScore,
                    traits = state.signatureTraits,
                    onOpenProfile = actions.onOpenProfile,
                    modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
                )
            }

            item(key = "taste_tier_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TasteMatchTier.entries, key = { it.name }) { tier ->
                        val selected = tier == state.selectedTier
                        val tierTitle = stringResource(tier.titleRes())
                        val tierDescription = stringResource(R.string.a11y_tier_summary, tierTitle, tier.rangeLabel)
                        val tierColor = tier.accentColor(palette)
                        val chipBg = if (selected) tierColor.copy(alpha = 0.18f) else palette.cardSurface.copy(alpha = 0.55f)
                        val chipBorder = if (selected) tierColor.copy(alpha = 0.75f) else palette.borderSubtle.copy(alpha = 0.45f)
                        val titleColor = if (selected) tierColor else palette.textSecondary.copy(alpha = 0.70f)
                        val rangeColor = if (selected) tierColor.copy(alpha = 0.90f) else palette.textSecondary.copy(alpha = 0.55f)

                        Column(
                            modifier = Modifier
                                .sizeIn(minWidth = CinethosSpacing.TouchTarget, minHeight = CinethosSpacing.TouchTarget)
                                .clip(CinethosShapes.Small)
                                .background(chipBg)
                                .border(1.dp, chipBorder, CinethosShapes.Small)
                                .semantics {
                                    contentDescription = tierDescription
                                    this.selected = selected
                                }
                                .clickable(role = Role.Button) { actions.onSelectTier(tier) }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tier.shortTitle,
                                color = titleColor,
                                style = CinethosTypography.Caption,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tier.rangeLabel,
                                color = rangeColor,
                                style = CinethosTypography.Caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "taste_tier_summary") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CinethosSpacing.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = stringResource(state.selectedTier.titleRes()),
                        color = activeTierColor,
                        style = CinethosTypography.Caption,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = state.selectedTier.description,
                        color = palette.textSecondary,
                        style = CinethosTypography.Caption,
                        lineHeight = 15.sp
                    )
                }
            }

            item(key = "taste_format_filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TasteMediaFormat.entries, key = { it.name }) { format ->
                        FormatFilterPill(
                            label = format.label,
                            selected = state.selectedFormat == format,
                            accentColor = palette.accent,
                            onClick = { actions.onSelectFormat(format) }
                        )
                    }
                }
            }

            if (availableGenres.isNotEmpty()) {
                item(key = "taste_genre_filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "genre_all") {
                            FilterPill(
                                label = "Tüm Türler",
                                selected = state.selectedGenre == null,
                                activeColor = palette.groupMoodTitle,
                                onClick = { actions.onSelectGenre(null) }
                            )
                        }
                        items(availableGenres, key = { it }) { genre ->
                            FilterPill(
                                label = genre,
                                selected = state.selectedGenre == genre,
                                activeColor = palette.groupMoodTitle,
                                onClick = { actions.onSelectGenre(genre) }
                            )
                        }
                    }
                }
            }

            item(key = "taste_count_and_sort") {
                TasteCountAndSortRow(
                    count = visibleTitles.size,
                    sortBy = state.sortBy,
                    onSelectSort = actions.onSelectSort,
                    modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
                )
            }

            if (visibleTitles.isEmpty()) {
                item(key = "taste_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                            .clip(CinethosShapes.Large)
                            .background(palette.cardSurface)
                            .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
                            .padding(CinethosSpacing.Xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExploreOff,
                            contentDescription = null,
                            tint = activeTierColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Bu kategoride henüz keşfedilecek yapım yok.",
                            color = palette.textPrimary,
                            style = CinethosTypography.BodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Farklı bir uyum seviyesini deneyebilir veya tür filtrelerini değiştirebilirsin.",
                            color = palette.textSecondary,
                            style = CinethosTypography.Caption,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                items(
                    items = visibleTitles.chunked(if (layout.isAtLeastMedium) 2 else 1),
                    key = { row -> row.joinToString("|") { it.id } }
                ) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).testTag("taste-recommendation-row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        row.forEach { titleItem ->
                            val isSaved = titleItem.id in state.savedMediaIds
                            Box(Modifier.weight(1f)) {
                                RecommendationCard(
                                    item = titleItem,
                                    isSaved = isSaved,
                                    onClick = { actions.onMediaClick(titleItem.title) },
                                    onMatchBadgeClick = { inspectedItem = titleItem },
                                    onToggleWatchlist = { actions.onToggleWatchlist(titleItem.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (row.size == 1 && layout.isAtLeastMedium) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (state.hasMore || state.isLoadingMore) {
                item(key = "taste_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(CinethosShapes.Button)
                                    .background(palette.cardSurface.copy(alpha = 0.75f))
                                    .border(1.dp, palette.borderSubtle, CinethosShapes.Button)
                                    .clickable(role = Role.Button, onClick = actions.onLoadMore)
                                    .padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Daha Fazla Göster",
                                    color = palette.textSecondary,
                                    style = CinethosTypography.LabelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
                }
            }
        }

        if (!state.lastAddedFeedback.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                    .clip(CinethosShapes.Pill)
                    .background(palette.backgroundElevated)
                    .border(1.dp, palette.accent.copy(alpha = 0.65f), CinethosShapes.Pill)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.lastAddedFeedback,
                        color = palette.textPrimary,
                        style = CinethosTypography.Caption,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        }
    }

    inspectedItem?.let { item ->
        MatchBreakdownDialog(
            item = item,
            onDismiss = { inspectedItem = null }
        )
    }
}

// ============================================================================
