package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.MediaPosterGrid
import app.cinethos.mobile.ui.components.PosterCard
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.contract.appendCatalogPage
import app.cinethos.mobile.ui.contract.filterCatalogByGenre
import app.cinethos.mobile.ui.contract.filterListedDiscoverItems
import app.cinethos.mobile.ui.contract.isHideListedAvailable
import app.cinethos.mobile.ui.contract.shouldRequestMoreDiscoverPage
import app.cinethos.mobile.ui.store.DiscoverPreferencesStore
import app.cinethos.mobile.ui.store.InMemoryDiscoverPreferences
import app.cinethos.mobile.domain.catalog.DiscoverGems
import app.cinethos.mobile.domain.catalog.TmdbGenres
import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.withLibraryState
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.state.DiscoverSessionState
import app.cinethos.mobile.ui.viewmodel.DiscoverViewModel

private val GEMS_FILTER = CatalogFilter(DiscoverGems.FILTER_ID, DiscoverGems.LABEL)

private fun filtersFor(type: CatalogMediaType?): List<CatalogFilter> = when (type) {
    null -> listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan"),
        GEMS_FILTER
    )
    CatalogMediaType.MOVIE -> listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("now_playing", "Vizyonda"),
        CatalogFilter("upcoming", "Yakında"),
        GEMS_FILTER
    )
    CatalogMediaType.TV -> listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("airing_today", "Bugün yayında"),
        CatalogFilter("on_the_air", "Yayında"),
        GEMS_FILTER
    )
}

private const val FOR_YOU = "for_you"
private const val FOR_YOU_LIMIT = 20

/**
 * Keşfet ekranı: en üstte kişiselleştirilmiş "Sana Özel" akışı, altında genel
 * TMDB listeleri. Web sürümündeki sıralama korunur; kişisel akış tür filtresine
 * uyar (Film seçiliyken dizi gösterilmez) ve yenilemede gösterilenleri atlar.
 */
@Composable
fun DiscoverScreen(
    catalog: CatalogGateway,
    onOpenItem: (MediaUi) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg,
    profileId: String? = null,
    libraryIndex: LibraryIndex = LibraryIndex.EMPTY,
    onActions: (MediaUi) -> Unit = {},
    sessionState: DiscoverSessionState? = null,
    gridState: LazyGridState? = null,
    preferences: DiscoverPreferencesStore? = null,
    stateModel: DiscoverViewModel? = null
) {
    // P1-3 / A14: süreç ölümünden sonra seçimler SavedStateHandle'dan gelir.
    // Yalnız yeni oturum kurulurken uygulanır; mevcut oturum korunur.
    val session = sessionState ?: remember(stateModel) {
        DiscoverSessionState().also { fresh ->
            if (stateModel != null) {
                fresh.restoreSelection(
                    mediaType = stateModel.restoredMediaType(),
                    filterId = stateModel.restoredFilterId(),
                    genreId = stateModel.restoredGenreId()
                )
            }
        }
    }
    val preferenceStore = preferences ?: remember { InMemoryDiscoverPreferences() }
    val persistentGridState = gridState ?: rememberLazyGridState()
    var mediaType by session.mediaTypeState
    val filters = filtersFor(mediaType)
    var selectedFilterId by session.selectedFilterIdState
    // P1-3 / A14: yükleme/boş/hata durumu ViewModel'de tutulur; oturum
    // nesnesi yalnız yedek olarak kalır (geriye uyumluluk).
    var state by (stateModel?.catalogLoadStateState ?: session.catalogState)
    var reloadToken by session.reloadTokenState
    var catalogItems by session.catalogItemsState
    var catalogPage by session.catalogPageState
    var catalogHasMore by session.catalogHasMoreState
    var catalogLoadingMore by session.catalogLoadingMoreState
    var catalogPageToken by session.catalogPageTokenState
    var selectedGenreId by session.selectedGenreIdState
    var hideListedItems by session.hideListedItemsState

    var forYouState by (stateModel?.recommendationLoadStateState ?: session.forYouStateState)
    var seenKeys by session.seenKeysState
    var accumulatedRecommendations by session.accumulatedRecommendationsState
    var loadingMore by session.loadingMoreState
    var forYouToken by session.forYouTokenState

    // P1-3 / A14: dışarıdan verilen oturumda da kurtarılmış seçimler uygulanır.
    // Kapsam anahtarı boşsa oturum henüz kurulmamıştır.
    LaunchedEffect(stateModel) {
        val model = stateModel ?: return@LaunchedEffect
        if (session.scopeKeyState.value == null) {
            mediaType = model.restoredMediaType()
            selectedFilterId = model.restoredFilterId()
            selectedGenreId = model.restoredGenreId()
            // P1-3 devamı: süreç ölümünde yüklenen sayfa ve sayfalama durumu.
            catalogPage = model.restoredCatalogPage()
            catalogHasMore = model.restoredCatalogHasMore()
            hideListedItems = model.restoredHideListedItems()
        }
    }

    // This key changes only when the active profile or media-type scope changes.
    // Returning from a detail route therefore preserves the loaded recommendation
    // pages, while switching profile/type starts a clean recommendation session.
    LaunchedEffect(profileId, mediaType) {
        val scopeKey = "${profileId.orEmpty()}:${mediaType?.value ?: "all"}"
        if (session.scopeKeyState.value != scopeKey) {
            session.scopeKeyState.value = scopeKey
            seenKeys = emptySet()
            accumulatedRecommendations = emptyList()
            forYouState = RecommendationLoadState.Idle
            loadingMore = false
            session.lastForYouRequestKeyState.value = null
            catalogItems = emptyList()
            catalogPage = 1
            catalogHasMore = false
            catalogLoadingMore = false
            catalogPageToken = 0
            selectedGenreId = null
            // Tercih profilde saklanır (HTML `ui-prefs`); tür/profil değişimi
            // kullanıcı seçimini sıfırlamaz.
            hideListedItems = preferenceStore.isHideListedItems(profileId.orEmpty())
            session.lastCatalogPageRequestKeyState.value = null
            stateModel?.resetScopeState()
        }
        if (selectedFilterId != FOR_YOU && filters.none { it.id == selectedFilterId }) {
            selectedFilterId = filters.first().id
        }
    }

    LaunchedEffect(stateModel, mediaType, selectedFilterId, selectedGenreId) {
        stateModel?.persist(mediaType, selectedFilterId, selectedGenreId)
    }

    LaunchedEffect(stateModel, catalogPage, catalogHasMore, hideListedItems) {
        stateModel?.persistProgress(catalogPage, catalogHasMore, hideListedItems)
    }

    LaunchedEffect(stateModel, state) {
        stateModel?.persistCatalogLoadState(state)
    }
    LaunchedEffect(stateModel, forYouState) {
        stateModel?.persistRecommendationLoadState(forYouState)
    }

    LaunchedEffect(mediaType, selectedFilterId, selectedGenreId, reloadToken, catalog) {
        if (selectedFilterId == FOR_YOU) return@LaunchedEffect
        // P2-8: tür de isteğin parçası. Tür değişince ilk sayfa yeniden istenir.
        val requestKey = "${mediaType?.value ?: "all"}:$selectedFilterId:${selectedGenreId ?: "-"}:$reloadToken"
        if (session.lastCatalogRequestKeyState.value == requestKey) return@LaunchedEffect
        if (!catalog.isConfigured) {
            state = CatalogLoadState.NotConfigured()
            session.lastCatalogRequestKeyState.value = requestKey
            return@LaunchedEffect
        }
        val filter = filters.firstOrNull { it.id == selectedFilterId } ?: filters.first()
        val selectedMediaType = mediaType
        state = CatalogLoadState.Loading
        val loaded = if (selectedMediaType == null) {
            catalog.discoverAll(filter, selectedGenreId)
        } else {
            catalog.discover(selectedMediaType, filter, selectedGenreId)
        }
        if (loaded is CatalogLoadState.Content) {
            catalogItems = loaded.items
            catalogPage = loaded.page
            catalogHasMore = loaded.hasMore
        } else {
            catalogItems = emptyList()
            catalogPage = 1
            catalogHasMore = false
        }
        catalogLoadingMore = false
        session.lastCatalogPageRequestKeyState.value = null
        state = loaded
        session.lastCatalogRequestKeyState.value = requestKey
    }

    // Loads the next catalogue page when the grid nears its end. A failed or
    // empty page stops paging and keeps the rows that already loaded.
    LaunchedEffect(mediaType, selectedFilterId, selectedGenreId, catalogPageToken, catalog) {
        if (selectedFilterId == FOR_YOU || catalogPageToken == 0) return@LaunchedEffect
        if (!catalogHasMore || catalogLoadingMore) return@LaunchedEffect
        val pageRequestKey =
            "${mediaType?.value ?: "all"}:$selectedFilterId:${selectedGenreId ?: "-"}:$catalogPageToken"
        if (session.lastCatalogPageRequestKeyState.value == pageRequestKey) return@LaunchedEffect
        session.lastCatalogPageRequestKeyState.value = pageRequestKey
        val filter = filters.firstOrNull { it.id == selectedFilterId } ?: filters.first()
        val selectedMediaType = mediaType
        catalogLoadingMore = true
        val next = if (selectedMediaType == null) {
            catalog.discoverAllPage(filter, catalogPage + 1, selectedGenreId)
        } else {
            catalog.discoverPage(selectedMediaType, filter, catalogPage + 1, selectedGenreId)
        }
        if (next is CatalogLoadState.Content) {
            catalogItems = appendCatalogPage(catalogItems, next.items)
            catalogPage = next.page
            catalogHasMore = next.hasMore
        } else {
            catalogHasMore = false
        }
        catalogLoadingMore = false
    }

    LaunchedEffect(profileId, mediaType, forYouToken, catalog) {
        val requestKey = "${profileId.orEmpty()}:${mediaType?.value ?: "all"}:$forYouToken"
        if (session.lastForYouRequestKeyState.value == requestKey) return@LaunchedEffect
        if (!catalog.isConfigured) {
            forYouState = RecommendationLoadState.NotConfigured
            session.lastForYouRequestKeyState.value = requestKey
            // Kişisel akış yokken kullanıcıyı boş sekmede bırakma.
            if (selectedFilterId == FOR_YOU) selectedFilterId = filters.first().id
            return@LaunchedEffect
        }
        if (accumulatedRecommendations.isEmpty()) {
            forYouState = RecommendationLoadState.Loading
        } else {
            loadingMore = true
        }
        val next = catalog.forYou(profileId, mediaType, seenKeys, FOR_YOU_LIMIT)
        when (next) {
            is RecommendationLoadState.Content -> {
                val additions = next.items.filter { candidate ->
                    candidate.media.key !in seenKeys
                }
                accumulatedRecommendations = accumulatedRecommendations + additions
                seenKeys = seenKeys + additions.map { it.media.key }
                forYouState = RecommendationLoadState.Content(
                    items = accumulatedRecommendations,
                    exhausted = next.exhausted || additions.isEmpty()
                )
            }
            is RecommendationLoadState.Empty -> {
                if (accumulatedRecommendations.isNotEmpty()) {
                    forYouState = RecommendationLoadState.Content(
                        items = accumulatedRecommendations,
                        exhausted = true
                    )
                } else {
                    forYouState = next
                }
            }
            else -> forYouState = next
        }
        loadingMore = false
        session.lastForYouRequestKeyState.value = requestKey
        // Kişisel akış hiç üretilemiyorsa kullanıcıyı boş bir sekmede bırakma:
        // genel katalog listesine geç.
        if ((next is RecommendationLoadState.Unavailable ||
                next is RecommendationLoadState.NotConfigured) &&
            selectedFilterId == FOR_YOU
        ) {
            selectedFilterId = filters.first().id
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .testTag("discover_screen")
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
            Text("Keşfet", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Zevk profiline göre seçilmiş öneriler ve güncel katalog.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterPill(
                    label = "Tümü",
                    selected = mediaType == null,
                    onClick = { mediaType = null },
                    modifier = Modifier.testTag("discover_type_all")
                )
                CatalogMediaType.entries.forEach { type ->
                    FilterPill(
                        label = type.label,
                        selected = mediaType == type,
                        onClick = { mediaType = type },
                        modifier = Modifier.testTag("discover_type_${type.value}")
                    )
                }
            }
            Spacer(Modifier.height(Space.sm))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                contentPadding = PaddingValues(vertical = Space.xs)
            ) {
                item(key = FOR_YOU) {
                    FilterPill(
                        label = "Sana Özel",
                        selected = selectedFilterId == FOR_YOU,
                        onClick = { selectedFilterId = FOR_YOU },
                        modifier = Modifier.testTag("discover_for_you_tab")
                    )
                }
                items(filters, key = { it.id }) { filter ->
                    FilterPill(
                        label = filter.label,
                        selected = selectedFilterId == filter.id,
                        onClick = { selectedFilterId = filter.id }
                    )
                }
            }
        }

        if (selectedFilterId == FOR_YOU) {
            ForYouContent(
                state = forYouState,
                mediaType = mediaType,
                libraryIndex = libraryIndex,
                onOpenItem = onOpenItem,
                onActions = onActions,
                onRefresh = { forYouToken += 1 },
                onReset = {
                    seenKeys = emptySet()
                    accumulatedRecommendations = emptyList()
                    loadingMore = false
                    forYouToken += 1
                },
                loadingMore = loadingMore,
                onOpenLibrary = onOpenLibrary,
                onOpenBackup = onOpenBackup,
                gridState = persistentGridState
            )
        } else {
            val panelScroll = rememberScrollState()
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = horizontalPadding)
                    .then(
                        if (state is CatalogLoadState.Content) {
                            Modifier
                        } else {
                            Modifier.verticalScroll(panelScroll)
                        }
                    )
            ) {
                when (val current = state) {
                    CatalogLoadState.Idle, CatalogLoadState.Loading -> Column(
                        Modifier
                            .fillMaxSize()
                            .testTag("discover_loading"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(Space.md))
                        Text(
                            "Katalog hazırlanıyor…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    is CatalogLoadState.NotConfigured -> StatePanel(
                        title = current.title,
                        message = current.message,
                        symbol = "◎",
                        steps = listOf(
                            "TMDB erişimi için sunucu tarafı bir proxy adresi yapılandırılmalı.",
                            "API anahtarı APK içine gömülmez; istekler proxy üzerinden gider.",
                            "Yapılandırma yokken uygulama çökmez; yerel kütüphane çalışmaya devam eder."
                        ),
                        primaryLabel = "Yerel kütüphaneye git",
                        onPrimary = onOpenLibrary,
                        secondaryLabel = "Yedekten içe aktar",
                        onSecondary = onOpenBackup,
                        modifier = Modifier.testTag("discover_not_configured")
                    )

                    CatalogLoadState.Offline -> StatePanel(
                        title = "Şu an çevrimdışısın",
                        message = "Yerel kütüphanen ve izleme durumların çalışmaya devam eder. Bağlantı geri geldiğinde kataloğu yeniden deneyebilirsin.",
                        symbol = "⌁",
                        primaryLabel = "Tekrar dene",
                        onPrimary = {
                            catalogPageToken = 0
                            reloadToken += 1
                        },
                        modifier = Modifier.testTag("discover_offline")
                    )

                    is CatalogLoadState.Error -> Column {
                        ErrorPanel(
                            current.message,
                            onRetry = {
                                catalogPageToken = 0
                                reloadToken += 1
                            }
                        )
                    }

                    is CatalogLoadState.Empty -> StatePanel(
                        title = "Sonuç bulunamadı",
                        message = current.message,
                        symbol = "…",
                        primaryLabel = "Filtreyi değiştir",
                        onPrimary = { selectedFilterId = filters.first().id }
                    )

                    is CatalogLoadState.Content -> {
                        val baseItems = if (catalogItems.isNotEmpty()) catalogItems else current.items
                        val genreOptions = baseItems
                            .flatMap { item ->
                                item.genreIds.mapNotNull { id ->
                                    TmdbGenres.label(id, item.mediaType)?.let { id to it }
                                }
                            }
                            .distinctBy { it.first }
                            .sortedBy { it.second }
                        val hideListedActive =
                            hideListedItems && isHideListedAvailable(selectedFilterId)
                        val listedFiltered =
                            filterListedDiscoverItems(baseItems, libraryIndex, hideListedActive)
                        // P2-8: tür süzgeci artık TMDB sorgusunda (`with_genres`).
                        // İstemci süzgeci yalnız eski önbellek sayfaları için
                        // yedek olarak kalır; sunucu sonucu zaten süzülmüştür.
                        val visibleItems = filterCatalogByGenre(listedFiltered, selectedGenreId)
                        // Gizleme ızgarayı 20'nin altına düşürürse sonraki sayfa
                        // istenir; HTML de listeyi aynı hedefe tamamlar.
                        LaunchedEffect(
                            mediaType,
                            selectedFilterId,
                            visibleItems.size,
                            catalogHasMore,
                            catalogLoadingMore,
                            hideListedItems
                        ) {
                            if (shouldRequestMoreDiscoverPage(
                                    visibleItems.size,
                                    catalogHasMore,
                                    catalogLoadingMore,
                                    hideListedActive,
                                    selectedFilterId
                                )
                            ) {
                                catalogPageToken += 1
                            }
                        }
                        Column {
                            if (genreOptions.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    contentPadding = PaddingValues(vertical = Space.xs)
                                ) {
                                    item(key = "all_genres") {
                                        FilterPill(
                                            label = "Tüm türler",
                                            selected = selectedGenreId == null,
                                            onClick = { selectedGenreId = null },
                                            modifier = Modifier.testTag("discover_genre_all")
                                        )
                                    }
                                    items(genreOptions, key = { it.first }) { (id, label) ->
                                        FilterPill(
                                            label = label,
                                            selected = selectedGenreId == id,
                                            onClick = {
                                                selectedGenreId = if (selectedGenreId == id) null else id
                                            },
                                            modifier = Modifier.testTag("discover_genre_$id")
                                        )
                                    }
                                }
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Space.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isHideListedAvailable(selectedFilterId)) {
                                    FilterPill(
                                        label = "Listemdekileri Gizle",
                                        selected = hideListedItems,
                                        onClick = {
                                            val next = !hideListedItems
                                            hideListedItems = next
                                            preferenceStore.setHideListedItems(
                                                profileId.orEmpty(),
                                                next
                                            )
                                        },
                                        modifier = Modifier.testTag("discover_hide_listed")
                                    )
                                    Spacer(Modifier.width(Space.sm))
                                }
                                Text(
                                    "${visibleItems.size} yapım",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "TMDB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            MediaPosterGrid(
                                items = visibleItems.map { it.withLibraryState(libraryIndex) },
                                onOpen = onOpenItem,
                                contentPadding = PaddingValues(bottom = Space.xxl),
                                modifier = Modifier.testTag("discover_catalog"),
                                onActions = onActions,
                                onEndReached = if (catalogHasMore && !catalogLoadingMore) {
                                    { catalogPageToken += 1 }
                                } else {
                                    null
                                },
                                loadingMore = catalogLoadingMore,
                                gridState = persistentGridState
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForYouContent(
    state: RecommendationLoadState,
    mediaType: CatalogMediaType?,
    libraryIndex: LibraryIndex,
    onOpenItem: (MediaUi) -> Unit,
    onActions: (MediaUi) -> Unit,
    onRefresh: () -> Unit,
    onReset: () -> Unit,
    loadingMore: Boolean = false,
    onOpenLibrary: () -> Unit,
    onOpenBackup: () -> Unit,
    gridState: LazyGridState
) {
    when (state) {
        RecommendationLoadState.Idle, RecommendationLoadState.Loading -> Column(
            Modifier
                .fillMaxSize()
                .testTag("discover_for_you_loading"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Space.md))
            Text(
                "Zevk profilin hesaplanıyor…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        RecommendationLoadState.NotConfigured -> Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            StatePanel(
            title = "Sana Özel için TMDB bağlantısı gerekir",
            message = "Öneriler kütüphanendeki tür ve oyuncu sinyalleriyle uzak katalog adaylarını eşleştirir. TMDB yapılandırıldığında bu akış otomatik açılır.",
            symbol = "✦",
            primaryLabel = "Yerel kütüphaneye git",
            onPrimary = onOpenLibrary,
            secondaryLabel = "Yedekten içe aktar",
            onSecondary = onOpenBackup,
                modifier = Modifier.padding(Space.lg).testTag("for_you_not_configured")
            )
        }

        RecommendationLoadState.Unavailable -> Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            StatePanel(
            title = "Öneri kaynağı bağlı değil",
            message = "Bu derlemede kişiselleştirilmiş öneri üretilemiyor. Kütüphanen ve listelerin etkilenmedi.",
            symbol = "✧",
            primaryLabel = "Yerel kütüphaneye git",
            onPrimary = onOpenLibrary,
                modifier = Modifier.padding(Space.lg).testTag("for_you_unavailable")
            )
        }

        is RecommendationLoadState.Error -> Column(Modifier.padding(Space.lg)) {
            ErrorPanel(state.message, onRetry = onRefresh)
        }

        is RecommendationLoadState.Empty -> Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            StatePanel(
            title = "Yeni öneri kalmadı",
            message = state.message,
            symbol = "☾",
            primaryLabel = "Listeyi sıfırla",
            onPrimary = onReset,
            secondaryLabel = "Kütüphaneye git",
            onSecondary = onOpenLibrary,
                modifier = Modifier.padding(Space.lg).testTag("for_you_empty")
            )
        }

        is RecommendationLoadState.Content -> {
            val items = state.items
                .filter { mediaType == null || mediaType.value == it.media.mediaType }
                .map { it.copy(media = it.media.withLibraryState(libraryIndex)) }
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.lg, vertical = Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${items.size} öneri · ${mediaType?.label ?: "Film + Dizi"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Kütüphanendekiler, gizlenenler ve ilgilenmediklerin çıkarıldı.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onRefresh,
                        enabled = !loadingMore && !state.exhausted,
                        modifier = Modifier.testTag("for_you_refresh")
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.height(18.dp)
                        )
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        Text(if (state.exhausted) "Öneriler tükendi" else "Yenile")
                    }
                }
                MediaPosterGrid(
                    items = items.map { it.media },
                    onOpen = onOpenItem,
                    contentPadding = PaddingValues(
                        start = Space.lg,
                        end = Space.lg,
                        bottom = Space.xxl
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discover_for_you_grid"),
                    onActions = onActions,
                    matchScores = items.associate { it.media.key to it.matchPercent },
                    reasons = items.associate { it.media.key to it.reasonText },
                    onEndReached = if (!state.exhausted && !loadingMore) onRefresh else null,
                    loadingMore = loadingMore,
                    gridState = gridState
                )
            }
        }
    }
}
