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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.domain.profile.activityDateLabel
import app.cinethos.mobile.domain.profile.buildHomeDashboard
import app.cinethos.mobile.domain.profile.formatWatchTime
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.PosterRail
import app.cinethos.mobile.ui.components.StatTile
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.components.StatusPill
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.Touch
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun HomeScreen(
    profileName: String,
    items: List<MediaUi>,
    catalogConfigured: Boolean,
    onOpenItem: (MediaUi) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = Space.lg,
    onActions: (MediaUi) -> Unit = {}
) {
    val visible = items.filter { it.specialStatus == null }
    // Pano HTML `buildHomeDashboard` kurallarıyla tek geçişte üretilir.
    val dashboard = remember(items) { buildHomeDashboard(items) }
    val stats = dashboard.stats
    val featured = dashboard.continueWatching.firstOrNull() ?: dashboard.recentlyAdded.firstOrNull()

    LazyColumn(
        modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                Text(
                    "CINETHOS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(Space.xs))
                Text(
                    "İyi akşamlar, $profileName",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    if (stats.total == 0) {
                        "Koleksiyonun, izleme listen ve bir sonraki seansın tek yerde."
                    } else {
                        "${stats.total} yapım · ${stats.movies} film · ${stats.shows} dizi"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (featured != null) {
            item {
                HomeHero(
                    item = featured,
                    onOpen = { onOpenItem(featured) },
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)
                )
            }
        } else {
            item {
                StatePanel(
                    title = "Sinema dünyanı kur",
                    message = "Cinethos yerel öncelikli çalışır: izlediklerin, puanların ve listelerin cihazında kalır. Başlamak için bir yedeği geri yükle veya uzak kataloğu keşfet.",
                    symbol = "✦",
                    steps = listOf(
                        "Mevcut Cinethos yedeğini içe aktar; profillerin ve kayıtların korunur.",
                        "Kütüphanende film ve dizileri durumlarına göre filtrele.",
                        "TMDB yapılandırıldığında yeni yapımları keşfet ve detaylarını incele."
                    ),
                    primaryLabel = "Yedekten içe aktar",
                    onPrimary = onOpenBackup,
                    secondaryLabel = if (catalogConfigured) "Kataloğu keşfet" else null,
                    onSecondary = onOpenDiscover,
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)
                )
            }
        }

        item {
            Column(
                Modifier.padding(horizontal = horizontalPadding, vertical = Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    StatTile("Toplam", stats.total.toString(), Modifier.weight(1f))
                    StatTile("Film", stats.movies.toString(), Modifier.weight(1f))
                    StatTile("Dizi", stats.shows.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    StatTile("İzliyorum", stats.watching.toString(), Modifier.weight(1f))
                    StatTile("Sırada", stats.watchlist.toString(), Modifier.weight(1f))
                    StatTile("İzledim", stats.completed.toString(), Modifier.weight(1f))
                }
                if (stats.total > 0) {
                    Text(
                        listOfNotNull(
                            stats.averageRating?.let { "Ortalama puan %.1f/10".format(it) },
                            "Tahmini izleme süresi ${formatWatchTime(stats.estimatedMinutes)}",
                            if (stats.rated > 0) "${stats.rated} puanlı kayıt" else null
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("home_summary")
                    )
                }
            }
        }

        if (dashboard.continueWatching.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Devam edenler",
                    subtitle = "Yarım kalan seansların",
                    actionLabel = "Tümü",
                    onAction = onOpenLibrary,
                    modifier = Modifier.padding(horizontal = horizontalPadding)
                )
            }
            item {
                PosterRail(
                    items = dashboard.continueWatching,
                    onOpen = onOpenItem,
                    horizontalPadding = horizontalPadding,
                    onActions = onActions
                )
            }
        }

        if (dashboard.recentlyAdded.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Son eklenenler",
                    subtitle = "Kütüphanene en son girenler",
                    actionLabel = "Kütüphane",
                    onAction = onOpenLibrary,
                    modifier = Modifier.padding(horizontal = horizontalPadding)
                )
            }
            item {
                PosterRail(
                    items = dashboard.recentlyAdded,
                    onOpen = onOpenItem,
                    horizontalPadding = horizontalPadding,
                    onActions = onActions
                )
            }
        }

        if (dashboard.recentActivity.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Son aktiviteler",
                    subtitle = "Kütüphanendeki son hareketler",
                    actionLabel = "Kütüphane",
                    onAction = onOpenLibrary,
                    modifier = Modifier.padding(horizontal = horizontalPadding)
                )
            }
            item {
                Column(
                    Modifier
                        .padding(horizontal = horizontalPadding)
                        .testTag("home_recent_activity"),
                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    dashboard.recentActivity.forEach { entry ->
                        RecentActivityRow(entry, onOpen = { onOpenItem(entry) })
                    }
                }
            }
        }

        if (visible.any { it.watchStatus == WatchStatus.WATCHLIST }) {
            item {
                SectionHeader(
                    title = "İzleme listem",
                    subtitle = "Sıradaki seansların",
                    actionLabel = "Tümü",
                    onAction = onOpenLibrary,
                    modifier = Modifier.padding(horizontal = horizontalPadding)
                )
            }
            item {
                PosterRail(
                    items = visible.filter { it.watchStatus == WatchStatus.WATCHLIST }.take(10),
                    onOpen = onOpenItem,
                    horizontalPadding = horizontalPadding,
                    onActions = onActions
                )
            }
        }

        item {
            Column(
                Modifier.padding(horizontal = horizontalPadding, vertical = Space.lg),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfile)
                ) {
                    Row(
                        Modifier.padding(Space.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Profil ve tercihler", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Profilini değiştir, temayı seç, bulut durumunu gör.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBackup)
                ) {
                    Row(
                        Modifier.padding(Space.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Veri ve yedekleme", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "JSON yedeği al veya mevcut yedeğini geri yükle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivityRow(
    item: MediaUi,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            Modifier.padding(Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(
                        item.displayYear,
                        item.typeLabel,
                        item.scoreText?.let { "TMDB $it" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(item.watchStatus, compact = true)
                activityDateLabel(item.activityAtMs)?.let { date ->
                    Text(
                        date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHero(
    item: MediaUi,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val image = item.backdropUrl ?: item.posterUrl
    Box(
        modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onOpen)
    ) {
        if (image != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(image)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.15f to Color.Transparent,
                        0.6f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black.copy(alpha = 0.9f)
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(Space.xl)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        "DEVAM EDEN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                StatusPill(item.watchStatus, compact = true)
            }
            Spacer(Modifier.height(Space.sm))
            Text(
                item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(item.typeLabel, item.displayYear, item.scoreText?.let { "TMDB $it" })
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(Modifier.height(Space.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.height(Touch.minimum),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.xs))
                    Text("Detayları aç")
                }
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.height(Touch.minimum),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Kütüphanede") }
            }
        }
    }
}
