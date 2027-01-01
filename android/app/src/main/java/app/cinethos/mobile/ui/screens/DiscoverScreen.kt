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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.MediaPosterGrid
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.PosterCard
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.contract.filterCatalogByGenre
import app.cinethos.mobile.ui.contract.filterCatalogByYearAndVote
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

private val TRENDING_FILTER = CatalogFilter("trending", "Trend")

private fun filtersFor(type: CatalogMediaType?): List<CatalogFilter> = when (type) {
    null -> listOf(
        CatalogFilter("popular", "Popüler"),
        TRENDING_FILTER,
        CatalogFilter("top_rated", "En yüksek puan"),
        GEMS_FILTER
    )
    CatalogMediaType.MOVIE -> listOf(
        CatalogFilter("popular", "Popüler"),
        TRENDING_FILTER,
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("now_playing", "Vizyonda"),
        CatalogFilter("upcoming", "Yakında"),
        GEMS_FILTER
    )
    CatalogMediaType.TV -> listOf(
        CatalogFilter("popular", "Popüler"),
        TRENDING_FILTER,
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("airing_today", "Bugün yayında"),
        CatalogFilter("on_the_air", "Yayında"),
        GEMS_FILTER
    )
}

private fun recentYears(): List<Int> {
    val current = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        .get(java.util.Calendar.YEAR)
    return (current downTo current - 7).toList()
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
    // A14: orkestrasyon ViewModel'de. Ekran bir model vermezse kendi
    // örneğini kurar (önizleme ve testler); böylece mantık iki yerde durmaz.
    val model = stateModel ?: remember { DiscoverViewModel() }
    val session = sessionState ?: remember(model) { DiscoverSessionState() }
    val preferenceStore = preferences ?: remember { InMemoryDiscoverPreferences() }
    val persistentGridState = gridState ?: rememberLazyGridState()
    var mediaType by session.mediaTypeState
    val filters = filtersFor(mediaType)
    var selectedFilterId by session.selectedFilterIdState
    // P1-3 / A14: yükleme/boş/hata durumu ViewModel'de tutulur; oturum
    // nesnesi yalnız yedek olarak kalır (geriye uyumluluk).
    var state by model.catalogLoadStateState
    var reloadToken by session.reloadTokenState
    var catalogItems by session.catalogItemsState
    var catalogPage by session.catalogPageState
    var catalogHasMore by session.catalogHasMoreState
    var catalogLoadingMore by session.catalogLoadingMoreState
    var catalogPageToken by session.catalogPageTokenState
    var selectedGenreId by session.selectedGenreIdState
    var selectedYear by session.selectedYearState
    var selectedMinVote by session.selectedMinVoteState
    var hideListedItems by session.hideListedItemsState

    var forYouState by model.recommendationLoadStateState
    var loadingMore by session.loadingMoreState
    var forYouToken by session.forYouTokenState

    // P1.2: hata/çevrimdışı durumda uygulama öne geldiğinde kullanıcı bir şey
    // yapmadan geçici istek yeniden denenir. İlk açılış çift istek üretmez.
    var resumedOnce by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!resumedOnce) {
            resumedOnce = true
        } else {
            if (
                state is CatalogLoadState.Error ||
                state is CatalogLoadState.Offline ||
                (state is CatalogLoadState.NotConfigured && catalog.isConfigured)
            ) {
                catalogPageToken = 0
                reloadToken += 1
            }
            if (
                forYouState is RecommendationLoadState.Error ||
                (forYouState is RecommendationLoadState.NotConfigured && catalog.isConfigured)
            ) {
                forYouToken += 1
            }
        }
    }

    // P1-3 / A14: kurtarılmış seçimler yeni oturuma bir kez uygulanır.
    LaunchedEffect(model, session) {
        model.restoreSelectionInto(session)
    }

    // This key changes only when the active profile or media-type scope changes.
    // Returning from a detail route therefore preserves the loaded recommendation
    // pages, while switching profile/type starts a clean recommendation session.
    LaunchedEffect(model, session, profileId, mediaType) {
        // Tercih profilde saklanır (HTML `ui-prefs`); tür/profil değişimi
        // kullanıcı seçimini sıfırlamaz.
        model.applyScope(
            session = session,
            profileId = profileId,
            mediaType = mediaType,
            hideListedItems = preferenceStore.isHideListedItems(profileId.orEmpty())
        )
        if (selectedFilterId != FOR_YOU && filters.none { it.id == selectedFilterId }) {
            selectedFilterId = filters.first().id
        }
    }

    LaunchedEffect(stateModel, mediaType, selectedFilterId, selectedGenreId) {
        stateModel?.persist(mediaType, selectedFilterId, selectedGenreId)
    }

    LaunchedEffect(stateModel, selectedYear, selectedMinVote) {
        stateModel?.persistFilters(selectedYear, selectedMinVote)
    }

    LaunchedEffect(stateModel, catalogPage, catalogHasMore, hideListedItems) {
        stateModel?.persistProgress(catalogPage, catalogHasMore, hideListedItems)
    }

    // P1-3 / A14: çağrı ve tekilleştirme kararı ViewModel'de. Ekran yalnız
    // hangi kapsamın istendiğini bildirir.
    LaunchedEffect(
        model,
        session,
        mediaType,
        selectedFilterId,
        selectedGenreId,
        selectedYear,
        selectedMinVote,
        reloadToken,
        catalog
    ) {
        model.loadCatalog(
            session = session,
            gateway = catalog,
            filters = filters,
            mediaType = mediaType,
            filterId = selectedFilterId,
            genreId = selectedGenreId,
            reloadToken = reloadToken,
            year = selectedYear.takeIf { it > 0 },
            minVote = selectedMinVote
        )
    }

    // Loads the next catalogue page when the grid nears its end. A failed or
    // empty page stops paging and keeps the rows that already loaded.
    LaunchedEffect(
        model,
        session,
        mediaType,
        selectedFilterId,
        selectedGenreId,
        selectedYear,
        selectedMinVote,
        catalogPageToken,
        catalog
    ) {
        model.loadNextCatalogPage(
            session = session,
            gateway = catalog,
            filters = filters,
            mediaType = mediaType,
            filterId = selectedFilterId,
            genreId = selectedGenreId,
            pageToken = catalogPageToken,
            year = selectedYear.takeIf { it > 0 },
            minVote = selectedMinVote
        )
    }

    LaunchedEffect(model, session, profileId, mediaType, forYouToken, catalog) {
        model.loadForYou(
            session = session,
            gateway = catalog,
            profileId = profileId,
            mediaType = mediaType,
            forYouToken = forYouToken,
            limit = FOR_YOU_LIMIT
        )
        // Kişisel akış hiç üretilemiyorsa kullanıcıyı boş bir sekmede bırakma:
        // genel katalog listesine geç.
        val current = forYouState
        if ((current is RecommendationLoadState.Unavailable ||
                current is RecommendationLoadState.NotConfigured) &&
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
                    model.resetForYou(session)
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
                        val genreFiltered = filterCatalogByGenre(listedFiltered, selectedGenreId)
                        val visibleItems = filterCatalogByYearAndVote(
                            genreFiltered,
                            selectedYear.takeIf { it > 0 },
                            selectedMinVote
                        )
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
                            if (current.fromCache) {
                                NoticeCard(
                                    title = "Çevrimdışı: önbellekten gösteriliyor",
                                    message = "Bağlantı yok. Daha önce yüklenen katalog gösteriliyor; bağlantı gelince yenileyebilirsin.",
                                    actionLabel = "Yenile",
                                    onAction = {
                                        catalogPageToken = 0
                                        reloadToken += 1
                                    },
                                    modifier = Modifier
                                        .padding(bottom = Space.sm)
                                        .testTag("discover_cached_notice")
                                )
                            }
                            if (selectedFilterId != "trending") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    contentPadding = PaddingValues(vertical = Space.xs)
                                ) {
                                    item(key = "all_years") {
                                        FilterPill(
                                            label = "Tüm yıllar",
                                            selected = selectedYear == 0,
                                            onClick = { selectedYear = 0 },
                                            modifier = Modifier.testTag("discover_year_all")
                                        )
                                    }
                                    items(recentYears(), key = { "year-$it" }) { year ->
                                        FilterPill(
                                            label = year.toString(),
                                            selected = selectedYear == year,
                                            onClick = {
                                                selectedYear = if (selectedYear == year) 0 else year
                                            },
                                            modifier = Modifier.testTag("discover_year_$year")
                                        )
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    contentPadding = PaddingValues(vertical = Space.xs)
                                ) {
                                    item(key = "vote_all") {
                                        FilterPill(
                                            label = "Tüm puanlar",
                                            selected = selectedMinVote == null,
                                            onClick = { selectedMinVote = null },
                                            modifier = Modifier.testTag("discover_vote_all")
                                        )
                                    }
                                    items(listOf(6.0, 7.0, 8.0, 9.0), key = { "vote-$it" }) { vote ->
                                        FilterPill(
                                            label = "${vote.toInt()}+",
                                            selected = selectedMinVote == vote,
                                            onClick = {
                                                selectedMinVote = if (selectedMinVote == vote) null else vote
                                            },
                                            modifier = Modifier.testTag("discover_vote_${vote.toInt()}")
                                        )
                                    }
                                }
                            }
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
