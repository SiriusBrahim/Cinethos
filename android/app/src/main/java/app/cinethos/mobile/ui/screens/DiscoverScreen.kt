package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.MediaPosterGrid
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.theme.Space

private fun filtersFor(type: CatalogMediaType): List<CatalogFilter> = if (type == CatalogMediaType.MOVIE) {
    listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("now_playing", "Vizyonda"),
        CatalogFilter("upcoming", "Yakında")
    )
} else {
    listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan"),
        CatalogFilter("airing_today", "Bugün yayında"),
        CatalogFilter("on_the_air", "Yayında")
    )
}

@Composable
fun DiscoverScreen(
    catalog: CatalogGateway,
    onOpenItem: (MediaUi) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg
) {
    var mediaType by remember { mutableStateOf(CatalogMediaType.MOVIE) }
    var filters by remember(mediaType) { mutableStateOf(filtersFor(mediaType)) }
    var selectedFilter by remember { mutableStateOf(filtersFor(CatalogMediaType.MOVIE).first()) }
    var state by remember { mutableStateOf<CatalogLoadState>(CatalogLoadState.Idle) }
    var reloadToken by remember { mutableStateOf(0) }

    LaunchedEffect(mediaType) {
        filters = filtersFor(mediaType)
        if (filters.none { it.id == selectedFilter.id }) selectedFilter = filters.first()
    }

    LaunchedEffect(mediaType, selectedFilter, reloadToken, catalog) {
        if (!catalog.isConfigured) {
            state = CatalogLoadState.NotConfigured()
            return@LaunchedEffect
        }
        state = CatalogLoadState.Loading
        state = catalog.discover(mediaType, selectedFilter)
    }

    Column(
        modifier
            .fillMaxSize()
            .testTag("discover_screen")
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
            Text("Keşfet", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Türkiye'de ve dünyada konuşulan filmler, diziler ve yeni çıkışlar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                CatalogMediaType.entries.forEach { type ->
                    FilterPill(
                        label = type.label,
                        selected = mediaType == type,
                        onClick = { mediaType = type }
                    )
                }
            }
            Spacer(Modifier.height(Space.sm))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                contentPadding = PaddingValues(vertical = Space.xs)
            ) {
                items(filters, key = { it.id }) { filter ->
                    FilterPill(
                        label = filter.label,
                        selected = selectedFilter.id == filter.id,
                        onClick = { selectedFilter = filter }
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = horizontalPadding)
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
                        "TMDB erişimi için güvenli bir API anahtarı yapılandırılmalı.",
                        "Anahtar APK içine gömülmez; cihaz/derleme yapılandırmasından okunur.",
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
                    onPrimary = { reloadToken += 1 },
                    modifier = Modifier.testTag("discover_offline")
                )

                is CatalogLoadState.Error -> Column {
                    ErrorPanel(current.message, onRetry = { reloadToken += 1 })
                }

                is CatalogLoadState.Empty -> StatePanel(
                    title = "Sonuç bulunamadı",
                    message = current.message,
                    symbol = "…",
                    primaryLabel = "Filtreyi değiştir",
                    onPrimary = { selectedFilter = filters.first() }
                )

                is CatalogLoadState.Content -> {
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = Space.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${current.items.size} yapım",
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
                            items = current.items,
                            onOpen = onOpenItem,
                            contentPadding = PaddingValues(bottom = Space.xxl),
                            modifier = Modifier.testTag("discover_catalog")
                        )
                    }
                }
            }
        }
    }
}
