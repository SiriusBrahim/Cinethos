package app.cinethos.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class SeriesOrderMode(val label: String) {
    RELEASE("Yayın Sırası"), CHRONOLOGICAL("Kronolojik Sıra")
}
internal enum class SeriesEntryFormat(val label: String) { MOVIE("Film"), TV("Dizi") }
internal enum class SeriesEntryStatus { WATCHED, WATCHING, PLANNED }

internal fun SeriesEntryStatus.labelRes(): Int = when (this) {
    SeriesEntryStatus.WATCHED -> R.string.status_watched
    SeriesEntryStatus.WATCHING -> R.string.status_watching
    SeriesEntryStatus.PLANNED -> R.string.status_planned
}

@Composable
internal fun SeriesEntryStatus.localizedLabel(): String = stringResource(labelRes())

internal data class SeriesDetailEntryUi(
    val id: String, val title: String, val year: String,
    val releaseOrder: Int, val chronologicalOrder: Int,
    val format: SeriesEntryFormat, val status: SeriesEntryStatus
)
internal data class SeriesDetailUi(
    val title: String, val tagline: String, val bannerTop: Color,
    val bannerBottom: Color, val entries: List<SeriesDetailEntryUi>
) {
    val totalCount get() = entries.size
    val watchedCount get() = entries.count { it.status == SeriesEntryStatus.WATCHED }
}

internal fun seriesDetailUi(title: String): SeriesDetailUi {
    val entries = when (title) {
        "Dune Evreni" -> listOf(
            SeriesDetailEntryUi("dune_1", "Dune", "2021", 1, 2, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("dune_2", "Dune: Part Two", "2024", 2, 3, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("dune_3", "Dune: Prophecy", "2024", 3, 1, SeriesEntryFormat.TV, SeriesEntryStatus.WATCHING),
            SeriesDetailEntryUi("dune_4", "Dune: Messiah (Planlanan)", "2026", 4, 4, SeriesEntryFormat.MOVIE, SeriesEntryStatus.PLANNED)
        )
        "Yüzüklerin Efendisi" -> listOf(
            SeriesDetailEntryUi("lotr_1", "Yüzük Kardeşliği", "2001", 1, 1, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("lotr_2", "İki Kule", "2002", 2, 2, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("lotr_3", "Kralın Dönüşü", "2003", 3, 3, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("lotr_4", "Güç Yüzükleri", "2022", 4, 4, SeriesEntryFormat.TV, SeriesEntryStatus.PLANNED)
        )
        "Star Wars" -> listOf(
            SeriesDetailEntryUi("sw_1", "Rogue One", "2016", 1, 2, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("sw_2", "Andor", "2022", 2, 1, SeriesEntryFormat.TV, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("sw_3", "A New Hope", "1977", 3, 3, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("sw_4", "The Mandalorian", "2019", 4, 4, SeriesEntryFormat.TV, SeriesEntryStatus.PLANNED),
            SeriesDetailEntryUi("sw_5", "Ahsoka", "2023", 5, 5, SeriesEntryFormat.TV, SeriesEntryStatus.PLANNED)
        )
        else -> listOf(
            SeriesDetailEntryUi("bat_1", "Batman Begins", "2005", 1, 1, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("bat_2", "The Dark Knight", "2008", 2, 2, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED),
            SeriesDetailEntryUi("bat_3", "The Dark Knight Rises", "2012", 3, 3, SeriesEntryFormat.MOVIE, SeriesEntryStatus.WATCHED)
        )
    }
    return SeriesDetailUi(
        title, when (title) {
            "Dune Evreni" -> "Arrakis'in politik dengeleri ve kehanet hattı."
            "Yüzüklerin Efendisi" -> "Orta Dünya'nın yolculuğu ve güç mücadelesi."
            "Star Wars" -> "Galaktik Cumhuriyet'ten Yeni Çağ'a uzanan hikâye."
            else -> "Gotham'ın karanlık koruyucusunun hikâyesi."
        },
        when (title) {
            "Dune Evreni" -> Color(0xFF8F5D2C)
            "Yüzüklerin Efendisi" -> Color(0xFF6B4B24)
            "Star Wars" -> Color(0xFF28436B)
            else -> Color(0xFF7A341C)
        },
        when (title) {
            "Dune Evreni" -> Color(0xFF1F1610)
            "Yüzüklerin Efendisi" -> Color(0xFF17131A)
            "Star Wars" -> Color(0xFF0E131D)
            else -> Color(0xFF13131A)
        }, entries
    )
}

@Composable
internal fun CinethosSeriesDetailScreen(
    state: SeriesDetailUi, onBack: () -> Unit,
    onEntryClick: (String) -> Unit, modifier: Modifier = Modifier
) {
    var orderMode by remember(state.title) { mutableStateOf(SeriesOrderMode.RELEASE) }
    var formatFilter by remember(state.title) { mutableStateOf<String>("Tümü") }
    val filteredEntries = remember(state.entries, formatFilter) {
        when (formatFilter) {
            "Film" -> state.entries.filter { it.format == SeriesEntryFormat.MOVIE }
            "Dizi" -> state.entries.filter { it.format == SeriesEntryFormat.TV }
            else -> state.entries
        }
    }
    val ordered = remember(filteredEntries, orderMode) {
        when (orderMode) {
            SeriesOrderMode.RELEASE -> filteredEntries.sortedBy { it.releaseOrder }
            SeriesOrderMode.CHRONOLOGICAL -> filteredEntries.sortedBy { it.chronologicalOrder }
        }
    }
    val visibleWatchedCount = ordered.count { it.status == SeriesEntryStatus.WATCHED }
    val p = LocalCinethosPalette.current
    CinethosResponsiveRoot(
        modifier = modifier.background(p.background).testTag("screen-series-detail"),
        maxContentWidth = CinethosLayout.DetailMaxWidth
    ) { _ ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "detail_top") {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(48.dp).clip(CinethosShapes.SmallCard).background(p.cardSurface)
                            .border(1.dp, p.divider, CinethosShapes.SmallCard).clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.a11y_back), tint = p.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(state.title, color = p.textPrimary, style = CinethosTypography.TitleLarge)
                        Text("Önerilen izleme sırası · ${visibleWatchedCount}/${ordered.size} tamamlandı", color = p.textSecondary, style = CinethosTypography.Caption)
                    }
                }
                HorizontalDivider(color = p.divider.copy(alpha = .7f))
            }
        }
        item(key = "detail_hero") {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).heightIn(min = 172.dp).clip(CinethosShapes.LargeCard)
                    .background(Brush.verticalGradient(listOf(state.bannerTop.copy(alpha = .75f), state.bannerBottom)))
                    .border(1.dp, p.divider, CinethosShapes.LargeCard)
            ) {
                Text(state.title.take(1).uppercase(), color = Color.White.copy(alpha = .14f), style = CinethosTypography.RankNumber, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .5f to p.background.copy(alpha = .25f), 1f to p.background.copy(alpha = .9f))))
                Text(state.tagline, color = p.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp))
            }
        }
        item(key = "detail_order") {
            Row(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeriesOrderMode.entries.forEach { mode ->
                    val selected = mode == orderMode
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(CinethosShapes.Pill)
                            .background(if (selected) p.accent.copy(alpha = .16f) else p.surface)
                            .border(1.dp, if (selected) p.accent.copy(alpha = .65f) else p.divider, CinethosShapes.Pill)
                            .semantics { this.selected = selected }
                            .clickable(role = Role.Button) { orderMode = mode }.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mode.label, color = if (selected) p.accent else p.textSecondary, style = CinethosTypography.LabelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        item(key = "detail_format_filter") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = CinethosSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tümü", "Film", "Dizi").forEach { format ->
                    val selected = formatFilter == format
                    Box(
                        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.Pill)
                            .background(if (selected) p.accent.copy(alpha = .16f) else p.surface)
                            .border(1.dp, if (selected) p.accent.copy(alpha = .65f) else p.divider, CinethosShapes.Pill)
                            .semantics { this.selected = selected }
                            .clickable(role = Role.Button) { formatFilter = format }
                            .padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(format, color = if (selected) p.accent else p.textSecondary, style = CinethosTypography.LabelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        item(key = "detail_list_title") {
            Text("İZLEME SIRASI · ${ordered.size} YAPIM", color = p.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.ExtraBold, letterSpacing = .5.sp, modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        itemsIndexed(ordered, key = { _, entry -> entry.id }) { index, entry ->
            SeriesDetailEntryCard(index + 1, entry, state.bannerTop, state.bannerBottom, { onEntryClick(entry.title) }, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
    }
    }
}

@Composable
private fun SeriesDetailEntryCard(
    step: Int, entry: SeriesDetailEntryUi, top: Color, bottom: Color,
    onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val p = LocalCinethosPalette.current
    val statusIcon = when (entry.status) {
        SeriesEntryStatus.WATCHED -> Icons.Rounded.CheckCircle
        SeriesEntryStatus.WATCHING -> Icons.Rounded.PlayCircle
        SeriesEntryStatus.PLANNED -> Icons.Rounded.Schedule
    }
    val formatIcon = when (entry.format) {
        SeriesEntryFormat.MOVIE -> Icons.Rounded.MovieCreation
        SeriesEntryFormat.TV -> Icons.Rounded.AutoAwesome
    }
    val statusLabel = entry.status.localizedLabel()
    Box(modifier.fillMaxWidth().heightIn(min = 94.dp).clip(CinethosShapes.LargeCard).background(p.cardSurface).border(1.dp, p.divider, CinethosShapes.LargeCard).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to p.cardSurface, .45f to bottom.copy(alpha = .88f), 1f to top.copy(alpha = .72f))))
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to p.cardSurface.copy(alpha = .98f), .44f to p.cardSurface.copy(alpha = .84f), .74f to bottom.copy(alpha = .34f), .92f to top.copy(alpha = .14f), 1f to p.cardSurface.copy(alpha = .56f))))
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(p.surface).border(1.dp, p.divider, CircleShape), contentAlignment = Alignment.Center) {
                Text(step.toString(), color = p.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(entry.title, color = p.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(formatIcon, null, tint = p.textSecondary, modifier = Modifier.size(12.dp))
                        Text("${entry.format.label} · ${entry.year}", color = p.textSecondary, style = CinethosTypography.Caption)
                    }
                    Row(Modifier.clip(CinethosShapes.Pill).background(p.surface).padding(horizontal = 7.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(statusIcon, null, tint = p.textSecondary, modifier = Modifier.size(11.dp))
                        Text(statusLabel, color = p.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
