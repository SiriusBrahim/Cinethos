package app.cinethos.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ============================================================================
// 1. TEMA & MODELLER
// ============================================================================

@Immutable
data class CinethosLibraryPalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val neonCore: Color = Color(0xFFC4B0FF),
    val textPrimary: Color = Color(0xFFF4F3F8),
    val textSecondary: Color = Color(0xFF9298A8),
    val borderSubtle: Color = Color(0xFF232B3E),
    val statusPlanned: Color = Color(0xFFB8A0FF),
    val statusWatching: Color = Color(0xFFC4B0FF),
    val statusWatched: Color = Color(0xFF8C94AA)
)

val LocalLibraryPalette = staticCompositionLocalOf { CinethosLibraryPalette() }

enum class LibraryWatchStatus {
    PLANNED, WATCHING, WATCHED
}

enum class LibraryStatusFilter {
    ALL, PLANNED, WATCHING, WATCHED;

    fun matches(status: LibraryWatchStatus) = when (this) {
        ALL -> true
        PLANNED -> status == LibraryWatchStatus.PLANNED
        WATCHING -> status == LibraryWatchStatus.WATCHING
        WATCHED -> status == LibraryWatchStatus.WATCHED
    }
}

internal fun LibraryWatchStatus.labelRes(): Int = when (this) {
    LibraryWatchStatus.PLANNED -> R.string.status_planned
    LibraryWatchStatus.WATCHING -> R.string.status_watching
    LibraryWatchStatus.WATCHED -> R.string.status_watched
}

internal fun LibraryWatchStatus.descriptionRes(): Int = when (this) {
    LibraryWatchStatus.PLANNED -> R.string.status_planned_description
    LibraryWatchStatus.WATCHING -> R.string.status_watching_description
    LibraryWatchStatus.WATCHED -> R.string.status_watched_description
}

internal fun LibraryStatusFilter.labelRes(): Int = when (this) {
    LibraryStatusFilter.ALL -> R.string.status_all
    LibraryStatusFilter.PLANNED -> R.string.status_planned
    LibraryStatusFilter.WATCHING -> R.string.status_watching
    LibraryStatusFilter.WATCHED -> R.string.status_watched
}

@Composable
internal fun LibraryWatchStatus.localizedLabel(): String = stringResource(labelRes())

@Composable
internal fun LibraryWatchStatus.localizedDescription(): String = stringResource(descriptionRes())

@Composable
internal fun LibraryStatusFilter.localizedLabel(): String = stringResource(labelRes())

enum class LibraryMediaFormat(val label: String, val badgeLabel: String) {
    ALL("Tümü", ""), MOVIE("Filmler", "Film"), TV("Diziler", "Dizi")
}

enum class LibrarySortOrder(val label: String) {
    RECENT("Son Eklenen"), MATCH_DESC("Uyum (Yüksek)"), YEAR_DESC("En Yeni"), TITLE_ASC("A–Z")
}

@Immutable
data class LibraryMediaItem(
    val id: String,
    val title: String,
    val year: String,
    val primaryGenre: String,
    val format: LibraryMediaFormat = LibraryMediaFormat.MOVIE,
    val status: LibraryWatchStatus = LibraryWatchStatus.PLANNED,
    val matchPercent: Int? = null,
    val posterTop: Color,
    val posterBottom: Color,
    val posterUrl: String? = null,
    val note: String? = null,
    val addedOrder: Int = 0
)

@Immutable
data class LibraryUiState(
    val items: List<LibraryMediaItem> = emptyList(),
    val selectedStatus: LibraryStatusFilter = LibraryStatusFilter.ALL,
    val selectedFormat: LibraryMediaFormat = LibraryMediaFormat.ALL,
    val selectedGenre: String? = null,
    val sortBy: LibrarySortOrder = LibrarySortOrder.RECENT,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class LibraryActions(
    val onSelectStatus: (LibraryStatusFilter) -> Unit = {},
    val onSelectFormat: (LibraryMediaFormat) -> Unit = {},
    val onSelectGenre: (String?) -> Unit = {},
    val onSelectSort: (LibrarySortOrder) -> Unit = {},
    val onChangeItemStatus: (String, LibraryWatchStatus) -> Unit = { _, _ -> },
    val onRemoveItem: (String) -> Unit = {},
    val onMediaClick: (String) -> Unit = {},
    val onOpenTasteExplore: () -> Unit = {},
    val onRetry: () -> Unit = {}
)

// ============================================================================
// 2. ÖRNEK VERİ & VIEWMODEL
// ============================================================================

private object SampleLibraryData {
    val initialItems = listOf(
        LibraryMediaItem("lib_1", "Dune: Part Two", "2024", "Bilim Kurgu", LibraryMediaFormat.MOVIE, LibraryWatchStatus.PLANNED, 96, Color(0xFFD97706), Color(0xFF451A03), note = "Akşam sinema seansı için öncelikli", addedOrder = 6),
        LibraryMediaItem("lib_2", "Severance", "2022", "Gerilim", LibraryMediaFormat.TV, LibraryWatchStatus.WATCHING, 73, Color(0xFF0F766E), Color(0xFF090D16), note = "1. sezon devam ediyor", addedOrder = 5),
        LibraryMediaItem("lib_3", "Arrival", "2016", "Bilim Kurgu", LibraryMediaFormat.MOVIE, LibraryWatchStatus.WATCHED, 93, Color(0xFF1E293B), Color(0xFF0F172A), note = "Atmosfer ve dil kurgusu favorilerimde", addedOrder = 4),
        LibraryMediaItem("lib_4", "Dark", "2017", "Gizem", LibraryMediaFormat.TV, LibraryWatchStatus.WATCHED, 91, Color(0xFF4C1D95), Color(0xFF0F172A), note = "Tüm sezonlar izlendi", addedOrder = 3),
        LibraryMediaItem("lib_5", "Incendies", "2010", "Dram", LibraryMediaFormat.MOVIE, LibraryWatchStatus.PLANNED, 85, Color(0xFF9A3412), Color(0xFF1C1917), note = "Sakin bir akşamda izlenecek dram", addedOrder = 2),
        LibraryMediaItem("lib_6", "Blade Runner 2049", "2017", "Bilim Kurgu", LibraryMediaFormat.MOVIE, LibraryWatchStatus.WATCHING, 84, Color(0xFFEA580C), Color(0xFF0F766E), note = "İkinci yarı yarım kaldı", addedOrder = 1)
    )
}

private fun parseYearSafely(year: String) = year.take(4).toIntOrNull() ?: Int.MIN_VALUE

class CinethosLibraryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState(items = SampleLibraryData.initialItems))
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    fun selectStatus(status: LibraryStatusFilter) {
        _uiState.update { if (it.selectedStatus == status) it else it.copy(selectedStatus = status) }
    }
    fun selectFormat(format: LibraryMediaFormat) {
        _uiState.update { if (it.selectedFormat == format) it else it.copy(selectedFormat = format, selectedGenre = null) }
    }
    fun selectGenre(genre: String?) {
        _uiState.update { it.copy(selectedGenre = if (it.selectedGenre == genre) null else genre) }
    }
    fun selectSort(sortOrder: LibrarySortOrder) {
        _uiState.update { if (it.sortBy == sortOrder) it else it.copy(sortBy = sortOrder) }
    }
    fun changeItemStatus(mediaId: String, newStatus: LibraryWatchStatus) {
        val title = _uiState.value.items.firstOrNull { it.id == mediaId }?.title
        _uiState.update { state -> state.copy(items = state.items.map { if (it.id == mediaId) it.copy(status = newStatus) else it }) }
        if (title != null) {
            val sharedStatus = when (newStatus) {
                LibraryWatchStatus.PLANNED -> DetailWatchState.WATCHLIST
                LibraryWatchStatus.WATCHING -> DetailWatchState.WATCHING
                LibraryWatchStatus.WATCHED -> DetailWatchState.WATCHED
            }
            CinethosSharedMediaStateBridge.onWatchStateChanged(title, sharedStatus)
        }
    }
    fun removeItem(mediaId: String) {
        _uiState.update { state -> state.copy(items = state.items.filterNot { it.id == mediaId }) }
    }
    fun setLoading(loading: Boolean) { _uiState.update { it.copy(isLoading = loading) } }
    fun setError(message: String?) { _uiState.update { it.copy(errorMessage = message, isLoading = false) } }
    fun retry() { _uiState.update { it.copy(isLoading = false, errorMessage = null) } }
}

// ============================================================================
// 3. ROUTE & SCREEN
// ============================================================================

@Composable
fun CinethosLibraryRoute(
    viewModel: CinethosLibraryViewModel = viewModel(),
    onMediaClick: (String) -> Unit = {},
    onOpenTasteExplore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sharedWatchStates by CinethosSharedMediaStateBridge.watchStates.collectAsStateWithLifecycle()
    val synchronizedState = remember(state, sharedWatchStates) {
        state.copy(items = state.items.map { item ->
            val sharedStatus = sharedWatchStates[item.title]
            val status = when (sharedStatus) {
                DetailWatchState.WATCHLIST -> LibraryWatchStatus.PLANNED
                DetailWatchState.WATCHING -> LibraryWatchStatus.WATCHING
                DetailWatchState.WATCHED -> LibraryWatchStatus.WATCHED
                else -> item.status
            }
            item.copy(status = status)
        })
    }
    val currentOnMediaClick by rememberUpdatedState(onMediaClick)
    val currentOnOpenTasteExplore by rememberUpdatedState(onOpenTasteExplore)
    val actions = remember(viewModel) {
        LibraryActions(
            onSelectStatus = viewModel::selectStatus,
            onSelectFormat = viewModel::selectFormat,
            onSelectGenre = viewModel::selectGenre,
            onSelectSort = viewModel::selectSort,
            onChangeItemStatus = viewModel::changeItemStatus,
            onRemoveItem = viewModel::removeItem,
            onMediaClick = { currentOnMediaClick(it) },
            onOpenTasteExplore = { currentOnOpenTasteExplore() },
            onRetry = viewModel::retry
        )
    }
    CinethosLibraryScreen(synchronizedState, actions, modifier)
}

@Composable
fun CinethosLibraryScreen(state: LibraryUiState, actions: LibraryActions = LibraryActions(), modifier: Modifier = Modifier) {
    val palette = LocalLibraryPalette.current
    var pendingRemoveItem by remember { mutableStateOf<LibraryMediaItem?>(null) }

    val formatScopeItems = remember(state.items, state.selectedFormat) {
        if (state.selectedFormat == LibraryMediaFormat.ALL) state.items else state.items.filter { it.format == state.selectedFormat }
    }
    val statusCounts = remember(formatScopeItems) {
        LibraryStatusFilter.entries.associateWith { f -> formatScopeItems.count { f.matches(it.status) } }
    }
    val availableGenres = remember(formatScopeItems) {
        formatScopeItems.map { it.primaryGenre }.filter { it.isNotBlank() }.distinct().sorted()
    }
    LaunchedEffect(availableGenres, state.selectedGenre) {
        if (state.selectedGenre != null && state.selectedGenre !in availableGenres) actions.onSelectGenre(null)
    }
    val statusFiltered = remember(formatScopeItems, state.selectedStatus) {
        formatScopeItems.filter { state.selectedStatus.matches(it.status) }
    }
    val visibleItems = remember(statusFiltered, state.selectedGenre, state.sortBy) {
        val filtered = state.selectedGenre?.let { g -> statusFiltered.filter { it.primaryGenre == g } } ?: statusFiltered
        when (state.sortBy) {
            LibrarySortOrder.RECENT -> filtered.sortedByDescending { it.addedOrder }
            LibrarySortOrder.MATCH_DESC -> filtered.sortedWith(compareByDescending<LibraryMediaItem> { it.matchPercent ?: -1 }.thenByDescending { it.addedOrder })
            LibrarySortOrder.YEAR_DESC -> filtered.sortedWith(compareByDescending<LibraryMediaItem> { parseYearSafely(it.year) }.thenByDescending { it.addedOrder })
            LibrarySortOrder.TITLE_ASC -> filtered.sortedWith(compareBy<LibraryMediaItem> { it.title.lowercase() }.thenByDescending { it.addedOrder })
        }
    }
    val watchedCount = remember(state.items) { state.items.count { it.status == LibraryWatchStatus.WATCHED } }
    val averageMatch = remember(state.items) {
        val scores = state.items.mapNotNull { it.matchPercent?.coerceIn(0, 100) }
        if (scores.isEmpty()) null else scores.average().toInt()
    }
    val hasAnyFilterActive = state.selectedStatus != LibraryStatusFilter.ALL || state.selectedFormat != LibraryMediaFormat.ALL || state.selectedGenre != null

    pendingRemoveItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoveItem = null },
            containerColor = palette.backgroundElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Kütüphaneden kaldırılsın mı?", style = CinethosTypography.TitleMedium) },
            text = { Text("Yapım izleme listelerinden çıkarılacak.", style = CinethosTypography.BodyMedium) },
            confirmButton = {
                TextButton(onClick = { val id = target.id; pendingRemoveItem = null; actions.onRemoveItem(id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Kaldır", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingRemoveItem = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("İptal", color = palette.textSecondary) } }
        )
    }

    CinethosResponsiveRoot(
        modifier = modifier.background(palette.background).testTag("screen-library"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { layout ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("library-list"),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "lib_header") {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kütüphanem", color = palette.textPrimary, style = CinethosTypography.Headline, letterSpacing = (-0.3).sp)
                Text("İzlenecek, izleniyor ve izlendi listelerini yönet.", color = palette.textSecondary, style = CinethosTypography.LabelMedium)
            }
        }
        item(key = "lib_summary_card") {
            LibrarySummaryCard(state.items.size, watchedCount, averageMatch, actions.onOpenTasteExplore, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "lib_watchlist_guide") { WatchlistInfoCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item(key = "lib_status_tabs") {
            LazyRow(contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LibraryStatusFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == state.selectedStatus
                    val count = statusCounts[filter] ?: 0
                    Row(
                        Modifier.heightIn(min = 48.dp).clip(CinethosShapes.Button)
                            .background(if (selected) palette.accent.copy(alpha = 0.18f) else palette.cardSurface.copy(alpha = 0.65f))
                            .border(1.dp, if (selected) palette.accent.copy(alpha = 0.75f) else palette.borderSubtle, CinethosShapes.Button)
                            .semantics { this.selected = selected }
                            .clickable(role = Role.Button) { actions.onSelectStatus(filter) }.padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(filter.localizedLabel(), color = if (selected) palette.neonCore else palette.textSecondary, style = CinethosTypography.Caption, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.clip(CinethosShapes.Small).background(if (selected) palette.accent.copy(alpha = 0.24f) else palette.surface.copy(alpha = 0.70f)).padding(horizontal = 6.dp, vertical = 1.5.dp)) {
                            Text(count.toString(), color = if (selected) palette.neonCore else palette.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item(key = "lib_count_filter_sort") {
            LibraryCountFilterAndSortRow(
                visibleItems.size, state.selectedFormat, state.selectedGenre, availableGenres, state.sortBy,
                actions.onSelectFormat, actions.onSelectGenre, actions.onSelectSort, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
            )
        }
        when {
            state.isLoading -> item(key = "lib_loading_state") {
                CinethosStatusPanel(CinethosStatusKind.LOADING, "Kütüphanen hazırlanıyor", "Listelerin ve izleme durumların yükleniyor.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
            state.errorMessage != null -> item(key = "lib_error_state") {
                CinethosStatusPanel(CinethosStatusKind.ERROR, "Kütüphane açılamadı", state.errorMessage, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), "Yeniden Dene", actions.onRetry)
            }
            visibleItems.isEmpty() -> item(key = "lib_empty_state") {
                val title = if (state.items.isEmpty()) "Kütüphanede henüz yapım yok." else if (hasAnyFilterActive) "Seçili filtrelerle eşleşen yapım yok." else "Bu listede henüz yapım yok."
                val subtitle = if (state.items.isEmpty() || !hasAnyFilterActive) "Zevkim ekranından yeni yapımlar ekleyebilirsin." else "Filtreleri değiştirebilir veya Zevkim ekranından yeni yapımlar ekleyebilirsin."
                CinethosStatusPanel(CinethosStatusKind.EMPTY, title, subtitle, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), if (hasAnyFilterActive) "Filtreleri Temizle" else null, if (hasAnyFilterActive) ({ actions.onSelectStatus(LibraryStatusFilter.ALL); actions.onSelectFormat(LibraryMediaFormat.ALL); actions.onSelectGenre(null) }) else null)
            }
            else -> if (layout.isAtLeastMedium) {
                items(visibleItems.chunked(2), key = { row -> row.joinToString("|") { it.id } }) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).testTag("library-wide-row"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        row.forEach { item ->
                            LibraryItemCard(
                                item,
                                onClick = { actions.onMediaClick(item.title) },
                                onChangeStatus = { actions.onChangeItemStatus(item.id, it) },
                                onRequestRemove = { pendingRemoveItem = item },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(visibleItems, key = { it.id }) { item ->
                    LibraryItemCard(item, onClick = { actions.onMediaClick(item.title) }, onChangeStatus = { actions.onChangeItemStatus(item.id, it) }, onRequestRemove = { pendingRemoveItem = item }, modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
                }
            }
        }
    }
    }
}

// ============================================================================
// 4. ALT BİLEŞENLER
// ============================================================================

@Composable
private fun WatchlistInfoCard(modifier: Modifier = Modifier) {
    val p = LocalLibraryPalette.current
    Column(
        modifier.fillMaxWidth().clip(CinethosShapes.LargeCard).background(p.cardSurface.copy(alpha = 0.72f))
            .border(1.dp, p.borderSubtle, CinethosShapes.LargeCard).padding(CinethosSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("İzleme Listeleri", color = p.textPrimary, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
        LibraryWatchStatus.entries.forEach { status ->
            val (color, icon) = statusMeta(status, p)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(CinethosShapes.Small).background(color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(11.dp))
                    Text(status.localizedLabel(), color = color, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                }
                Text(status.localizedDescription(), color = p.textSecondary, style = CinethosTypography.Caption, lineHeight = 14.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LibrarySummaryCard(totalCount: Int, watchedCount: Int, averageMatch: Int?, onOpenTasteExplore: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalLibraryPalette.current
    Column(
        modifier.fillMaxWidth().clip(CinethosShapes.Large)
            .background(Brush.verticalGradient(listOf(p.accent.copy(alpha = 0.12f), p.cardSurface, p.cardSurface)))
            .border(1.dp, p.borderSubtle, CinethosShapes.Large).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.VideoLibrary, null, tint = p.textSecondary, modifier = Modifier.size(13.dp))
                Text("Kütüphane Özeti", color = p.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            }
            if (averageMatch != null) Column(horizontalAlignment = Alignment.End) {
                Text("%$averageMatch", color = p.accent, style = CinethosTypography.CardTitle, fontWeight = FontWeight.ExtraBold)
                Text("Ortalama Uyum", color = p.textSecondary, style = CinethosTypography.Caption)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            SummaryMetric(totalCount.toString(), "Kayıtlı Yapım")
            SummaryMetric(watchedCount.toString(), "İzlendi")
        }
        HorizontalDivider(color = p.borderSubtle.copy(alpha = 0.65f))
        Row(
            Modifier.fillMaxWidth().sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.Small).clickable(role = Role.Button, onClick = onOpenTasteExplore).padding(vertical = 2.dp).testTag("library-summary-discover-action"),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ZEVKİM'DE KEŞFET", color = p.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = p.accent, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SummaryMetric(value: String, label: String) {
    val p = LocalLibraryPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = p.textPrimary, style = CinethosTypography.SectionTitle, fontWeight = FontWeight.ExtraBold)
        Text(label, color = p.textSecondary, style = CinethosTypography.Caption)
    }
}

@Composable
internal fun LibraryCountFilterAndSortRow(
    count: Int, selectedFormat: LibraryMediaFormat, selectedGenre: String?, availableGenres: List<String>,
    sortBy: LibrarySortOrder, onSelectFormat: (LibraryMediaFormat) -> Unit, onSelectGenre: (String?) -> Unit,
    onSelectSort: (LibrarySortOrder) -> Unit, modifier: Modifier = Modifier
) {
    val p = LocalLibraryPalette.current
    var formatExpanded by remember { mutableStateOf(false) }
    var genreExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    val hasFormat = selectedFormat != LibraryMediaFormat.ALL
    val hasGenre = selectedGenre != null
    val formatFilterTitle = stringResource(R.string.library_filter_format)
    val genreFilterTitle = stringResource(R.string.library_filter_genre)
    val sortFilterTitle = stringResource(R.string.library_filter_sort)

    val filterControls: @Composable RowScope.() -> Unit = {
        FilterDropdown("format", formatFilterTitle, selectedFormat.label, hasFormat, formatExpanded, { formatExpanded = it }, LibraryMediaFormat.entries.map { it.label }, p) { label ->
            onSelectFormat(LibraryMediaFormat.entries.first { it.label == label })
        }
        if (availableGenres.isNotEmpty()) {
            FilterDropdown("genre", genreFilterTitle, selectedGenre ?: "Tümü", hasGenre, genreExpanded, { genreExpanded = it }, listOf("Tümü") + availableGenres, p) { label ->
                onSelectGenre(if (label == "Tümü") null else label)
            }
        }
        FilterDropdown("sort", sortFilterTitle, sortBy.label, sortBy != LibrarySortOrder.RECENT, sortExpanded, { sortExpanded = it }, LibrarySortOrder.entries.map { it.label }, p) { label ->
            onSelectSort(LibrarySortOrder.entries.first { it.label == label })
        }
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val compactLayout = maxWidth < 520.dp
        val countLabel = @Composable {
            Text(
                "$count YAPIM",
                color = p.textPrimary,
                style = CinethosTypography.LabelMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier
                    .testTag("library-item-count")
                    .padding(bottom = if (compactLayout) 0.dp else 12.dp)
            )
        }

        if (compactLayout) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                countLabel()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("library-filter-controls"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                    content = filterControls
                )
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                countLabel()
                Row(
                    Modifier.testTag("library-filter-controls"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                    content = filterControls
                )
            }
        }
    }
}

@Composable
private fun FilterDropdown(
    tagKey: String, title: String, value: String, active: Boolean, expanded: Boolean, setExpanded: (Boolean) -> Unit,
    options: List<String>, p: CinethosLibraryPalette, onSelect: (String) -> Unit
) {
    val filterStateDescription = stringResource(if (expanded) R.string.a11y_collapse_section else R.string.a11y_expand_section, title)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = p.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp))
        Box {
            Row(
                Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("library-filter-$tagKey").clip(CinethosShapes.Small)
                    .background(if (active) p.accent.copy(alpha = 0.16f) else p.cardSurface)
                    .border(1.dp, if (active) p.accent.copy(alpha = 0.75f) else p.borderSubtle, CinethosShapes.Small)
                    .semantics { stateDescription = filterStateDescription }
                    .clickable(role = Role.Button) { setExpanded(true) }.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(value, color = if (active) p.neonCore else p.textPrimary, style = CinethosTypography.Caption, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = if (active) p.neonCore else p.textSecondary, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(expanded, { setExpanded(false) }, containerColor = p.backgroundElevated) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, color = if (option == value) p.accent else p.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = if (option == value) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { setExpanded(false); onSelect(option) }
                    )
                }
            }
        }
    }
}

private fun statusMeta(status: LibraryWatchStatus, p: CinethosLibraryPalette): Pair<Color, ImageVector> = when (status) {
    LibraryWatchStatus.PLANNED -> p.statusPlanned to Icons.Rounded.Schedule
    LibraryWatchStatus.WATCHING -> p.statusWatching to Icons.Rounded.PlayCircle
    LibraryWatchStatus.WATCHED -> p.statusWatched to Icons.Rounded.CheckCircleOutline
}

@Composable
private fun PosterFallbackArt(item: LibraryMediaItem, initialLetter: String) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(item.posterTop, item.posterBottom)))) {
        Box(
            Modifier.size(56.dp).align(Alignment.Center).clip(CinethosShapes.Pill)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)))
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(Icons.Rounded.MovieCreation, null, tint = Color.White.copy(alpha = 0.28f), modifier = Modifier.size(16.dp))
            Text(initialLetter, color = Color.White.copy(alpha = 0.42f), style = CinethosTypography.TitleLarge, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryItemCard(
    item: LibraryMediaItem, onClick: () -> Unit, onChangeStatus: (LibraryWatchStatus) -> Unit,
    onRequestRemove: () -> Unit, modifier: Modifier = Modifier
) {
    val p = LocalLibraryPalette.current
    val initialLetter = item.title.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val (statusColor, statusIcon) = statusMeta(item.status, p)
    val statusText = item.status.localizedLabel()
    var menuOpen by remember { mutableStateOf(false) }
    val metaLine = remember(item.year, item.format, item.primaryGenre) {
        buildList {
            if (item.year.isNotBlank()) add(item.year)
            if (item.format.badgeLabel.isNotBlank()) add(item.format.badgeLabel)
            if (item.primaryGenre.isNotBlank()) add(item.primaryGenre)
        }.joinToString(" · ")
    }
    val posterDescription = stringResource(R.string.a11y_poster, item.title)
    val libraryItemDescription = stringResource(R.string.a11y_library_item_description, item.title, metaLine, statusText)
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(CinethosShapes.Large).background(p.cardSurface)
                .border(1.dp, p.borderSubtle, CinethosShapes.Large)
                .semantics { contentDescription = libraryItemDescription }
                .combinedClickable(onClick = onClick, onLongClick = { menuOpen = true }).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(88.dp).height(124.dp).clip(CinethosShapes.SmallCard)) {
                CinethosAsyncImage(
                    model = item.posterUrl,
                    contentDescription = posterDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallbackTitle = item.title,
                    fallbackTop = item.posterTop,
                    fallbackBottom = item.posterBottom
                )
            }
            Column(Modifier.weight(1f).heightIn(min = 124.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        Text(item.title, color = p.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        item.matchPercent?.let {
                            Box(Modifier.clip(CinethosShapes.Small).background(p.surface.copy(alpha = 0.75f)).border(1.dp, p.borderSubtle, CinethosShapes.Small).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text("%${it.coerceIn(0, 100)}", color = p.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Text(metaLine, color = p.textSecondary, style = CinethosTypography.Caption)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val statusHint = stringResource(R.string.a11y_watch_state, statusText)
                    Row(
                        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.Small).background(statusColor.copy(alpha = 0.12f))
                            .border(1.dp, statusColor.copy(alpha = 0.35f), CinethosShapes.Small)
                            .testTag("library-item-status-${item.id}")
                            .semantics { contentDescription = statusHint; stateDescription = statusText }
                            .clickable(role = Role.Button) { menuOpen = true }.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(13.dp))
                        Text(statusText, color = statusColor, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = statusColor, modifier = Modifier.size(14.dp))
                    }
                    if (!item.note.isNullOrBlank()) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = p.textSecondary.copy(alpha = 0.75f), modifier = Modifier.size(12.dp))
                        Text(item.note, color = p.textSecondary, style = CinethosTypography.Caption)
                    }
                }
            }
        }
        DropdownMenu(menuOpen, { menuOpen = false }, containerColor = p.backgroundElevated) {
            LibraryWatchStatus.entries.forEach { target ->
                val targetLabel = target.localizedLabel()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.library_list_prefix, targetLabel), color = if (target == item.status) p.accent else p.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = if (target == item.status) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { menuOpen = false; onChangeStatus(target) }
                )
            }
            DropdownMenuItem(
                text = { Text("Kütüphaneden Kaldır", color = p.textSecondary, style = CinethosTypography.LabelMedium) },
                leadingIcon = { Icon(Icons.Rounded.BookmarkRemove, null, tint = p.textSecondary, modifier = Modifier.size(16.dp)) },
                onClick = { menuOpen = false; onRequestRemove() }
            )
        }
    }
}

// ============================================================================
// 5. PREVIEW
// ============================================================================

@Preview(name = "Library Default", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosLibraryDefaultPreview() {
    val palette = CinethosLibraryPalette()
    CompositionLocalProvider(LocalLibraryPalette provides palette) {
        MaterialTheme(colorScheme = darkColorScheme(
            primary = palette.accent, background = palette.background, surface = palette.backgroundElevated,
            onPrimary = palette.background, onBackground = palette.textPrimary, onSurface = palette.textPrimary
        )) {
            val vm = remember { CinethosLibraryViewModel() }
            CinethosLibraryRoute(viewModel = vm)
        }
    }
}
