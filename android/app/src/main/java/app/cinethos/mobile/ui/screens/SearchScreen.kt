package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.PosterFallback
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.components.StatusPill
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.SearchMerger
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    items: List<MediaUi>,
    catalog: CatalogGateway,
    onOpenLocal: (MediaUi) -> Unit,
    onOpenRemote: (MediaUi) -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg,
    libraryIndex: LibraryIndex = LibraryIndex.EMPTY,
    onActions: (MediaUi) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf<CatalogMediaType?>(null) }
    var remoteState by remember { mutableStateOf<SearchLoadState>(SearchLoadState.Idle) }
    // "Tekrar dene" aynı sorguyu yeniden çalıştırır; sayaç olmadan
    // LaunchedEffect anahtarları değişmediği için istek tekrarlanmıyordu.
    var retryToken by remember { mutableStateOf(0) }
    var loadMoreToken by remember { mutableStateOf(0) }
    var remotePage by remember { mutableStateOf(1) }
    var remoteHasMore by remember { mutableStateOf(false) }
    var remoteFromCache by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    val selectedType = mediaType?.value
    val remoteItems = (remoteState as? SearchLoadState.Content)?.items.orEmpty()
    val results = remember(items, query, selectedType, libraryIndex, remoteItems) {
        SearchMerger.merge(
            allItems = items,
            query = query,
            mediaType = selectedType,
            libraryIndex = libraryIndex,
            remote = remoteItems
        )
    }
    val localResults = results.local

    LaunchedEffect(query, mediaType, catalog, retryToken) {
        val needle = query.trim()
        loadMoreToken = 0
        loadingMore = false
        loadMoreError = null
        if (needle.isEmpty()) {
            remoteState = SearchLoadState.Idle
            remotePage = 1
            remoteHasMore = false
            remoteFromCache = false
            return@LaunchedEffect
        }
        if (!catalog.isConfigured) {
            remoteState = SearchLoadState.NotConfigured
            return@LaunchedEffect
        }
        delay(350)
        remoteState = SearchLoadState.Loading
        val result = catalog.search(needle, mediaType)
        remoteState = result
        when (result) {
            is SearchLoadState.Content -> {
                remotePage = result.page
                remoteHasMore = result.hasMore
                remoteFromCache = result.fromCache
            }
            else -> {
                remotePage = 1
                remoteHasMore = false
                remoteFromCache = false
            }
        }
    }

    // Sonraki arama sayfası: mevcut sonuçlar korunur, yeni satırlar eklenir.
    LaunchedEffect(loadMoreToken, catalog) {
        if (loadMoreToken == 0) return@LaunchedEffect
        val needle = query.trim()
        val current = remoteState as? SearchLoadState.Content ?: return@LaunchedEffect
        if (needle.isEmpty() || loadingMore || !remoteHasMore) return@LaunchedEffect
        loadingMore = true
        loadMoreError = null
        val next = catalog.searchPage(needle, mediaType, remotePage + 1)
        when (next) {
            is SearchLoadState.Content -> {
                val merged = (current.items + next.items).distinctBy { it.key }
                remoteState = SearchLoadState.Content(
                    items = merged,
                    page = next.page,
                    hasMore = next.hasMore,
                    fromCache = next.fromCache
                )
                remotePage = next.page
                remoteHasMore = next.hasMore
                remoteFromCache = next.fromCache
            }
            is SearchLoadState.Offline -> {
                loadMoreError = "Bağlantı yok; sonraki sonuçlar yüklenemedi."
            }
            is SearchLoadState.Error -> {
                loadMoreError = next.message
            }
            else -> remoteHasMore = false
        }
        loadingMore = false
    }

    Column(
        modifier
            .fillMaxSize()
            .imePadding()
            .testTag("search_screen")
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.sm)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(80) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_field"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                placeholder = { Text("Film, dizi veya içerik kimliği ara") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Aramayı temizle")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
            )
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterPill("Tümü", mediaType == null, onClick = { mediaType = null })
                FilterPill(
                    "Film",
                    mediaType == CatalogMediaType.MOVIE,
                    onClick = { mediaType = CatalogMediaType.MOVIE }
                )
                FilterPill(
                    "Dizi",
                    mediaType == CatalogMediaType.TV,
                    onClick = { mediaType = CatalogMediaType.TV }
                )
            }
        }

        if (query.isBlank()) {
            StatePanel(
                title = "Ara ve bul",
                message = "Kütüphanendeki kayıtlar yerel olarak aranır. TMDB yapılandırıldığında uzak katalog sonuçları ayrı bir bölümde gösterilir.",
                symbol = "⌕",
                primaryLabel = "Yedekten içe aktar",
                onPrimary = onOpenBackup,
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .testTag("search_idle")
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    bottom = Space.xxl
                )
            ) {
                item {
                    SectionHeader(
                        title = "Kütüphanende",
                        subtitle = "${localResults.size} yerel eşleşme"
                    )
                }
                if (localResults.isEmpty()) {
                    item {
                        NoticeCard(
                            title = "Yerel eşleşme yok",
                            message = "Bu profilde \"$query\" ile eşleşen bir kayıt bulunamadı. Uzak katalog sonuçları aşağıda listelenir."
                        )
                    }
                } else {
                    items(localResults, key = { "local-${it.key}" }) { item ->
                        SearchResultRow(
                            item = item,
                            sourceLabel = "Yerel",
                            inLibrary = true,
                            onClick = { onOpenLocal(item) },
                            onActions = { onActions(item) }
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "TMDB'de",
                        subtitle = "Uzak katalog sonuçları",
                        actionLabel = if (remoteState is SearchLoadState.Content) {
                            "${(remoteState as SearchLoadState.Content).items.size} sonuç"
                        } else {
                            null
                        }
                    )
                }

                when (val current = remoteState) {
                    SearchLoadState.Idle, SearchLoadState.Loading -> item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = Space.lg)
                                .testTag("search_remote_loading"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(Space.sm))
                            Text(
                                "TMDB aranıyor…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SearchLoadState.NotConfigured -> item {
                        NoticeCard(
                            title = "TMDB yapılandırılmadı",
                            message = "Uzak arama için güvenli TMDB erişimi gerekir. Yerel sonuçlar yukarıda çalışmaya devam eder.",
                            modifier = Modifier.testTag("search_remote_not_configured")
                        )
                    }

                    SearchLoadState.Offline -> item {
                        NoticeCard(
                            title = "Çevrimdışı",
                            message = "Uzak arama için bağlantı yok. Yerel kütüphane araması kullanılabilir.",
                            actionLabel = "Tekrar dene",
                            onAction = {
                                retryToken++
                                remoteState = SearchLoadState.Loading
                            }
                        )
                    }

                    is SearchLoadState.Error -> item {
                        ErrorPanel(
                            current.message,
                            onRetry = {
                                retryToken++
                                remoteState = SearchLoadState.Loading
                            }
                        )
                    }

                    is SearchLoadState.Content -> {
                        if (remoteFromCache) {
                            item {
                                NoticeCard(
                                    title = "Çevrimdışı: önbellekten gösteriliyor",
                                    message = "Bağlantı yok. Daha önce yüklenen arama sonuçları gösteriliyor.",
                                    actionLabel = "Yenile",
                                    onAction = {
                                        retryToken++
                                        remoteState = SearchLoadState.Loading
                                    },
                                    modifier = Modifier.testTag("search_cached_notice")
                                )
                            }
                        }
                        // A library hit already appears in "Kütüphanende"; the
                        // merged remote list drops it instead of showing it twice.
                        val merged = results.remote
                        if (merged.isEmpty()) {
                            item {
                                NoticeCard(
                                    title = "Yeni uzak sonuç yok",
                                    message = "\"$query\" için kütüphanende olmayan bir sonuç kalmadı."
                                )
                            }
                        } else {
                            items(merged, key = { "remote-${it.key}" }) { item ->
                                SearchResultRow(
                                    item = item,
                                    sourceLabel = "TMDB",
                                    inLibrary = item.effectiveStatus.isNotBlank(),
                                    onClick = { onOpenRemote(item) },
                                    onActions = { onActions(item) }
                                )
                            }
                        }
                        loadMoreError?.let { message ->
                            item {
                                NoticeCard(
                                    title = "Daha fazla sonuç yüklenemedi",
                                    message = message,
                                    actionLabel = "Tekrar dene",
                                    onAction = {
                                        loadMoreError = null
                                        loadMoreToken += 1
                                    },
                                    modifier = Modifier.testTag("search_load_more_error")
                                )
                            }
                        }
                        if (remoteHasMore) {
                            item {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = Space.md),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (loadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        androidx.compose.material3.OutlinedButton(
                                            onClick = { loadMoreToken += 1 },
                                            modifier = Modifier.testTag("search_load_more")
                                        ) { Text("Daha fazla sonuç yükle") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: MediaUi,
    sourceLabel: String,
    inLibrary: Boolean,
    onClick: () -> Unit,
    onActions: () -> Unit
) {
    val description = buildString {
        append(item.title)
        append(", ${item.typeLabel}, $sourceLabel sonucu")
        if (inLibrary) append(", kütüphanede ${WatchStatus.label(item.effectiveStatus)}")
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .clickable(onClickLabel = "Detayları aç", onClick = onClick)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            Modifier.padding(Space.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(width = 56.dp, height = 84.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                PosterFallback(item.title)
                item.posterUrl?.let { url ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(url)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(item.typeLabel, item.displayYear, item.scoreText?.let { "TMDB $it" })
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Space.xs))
                if (inLibrary) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.xs)
                    ) {
                        StatusPill(item.effectiveStatus, compact = true)
                        Text(
                            "Kütüphanede",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("search_remote_status")
                        )
                    }
                } else {
                    Text(
                        "Listeye eklenebilir",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (sourceLabel == "Yerel") {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (sourceLabel == "Yerel") {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Text(
                        sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = onActions,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("search_result_actions")
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "${item.title} liste işlemleri"
                    )
                }
            }
        }
    }
}
