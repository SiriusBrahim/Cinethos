package app.cinethos.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class AuxiliaryPage(val title: String) {
    SERIES("Seriler ve Evrenler"),
    STATS("İzleme İstatistikleri"),
    OPERATIONS("İşlem Merkezi"),
    SETTINGS("Ayarlar"),
    ABOUT("Hakkında");

    companion object {
        fun fromSidebarLabel(label: String): AuxiliaryPage? {
            // Menü etiketleri ile yönlendirme başlıkları farklı büyük/küçük
            // harf biçimlerinde gelebilir. Türkçe karakterleri koruyarak eşleştir.
            return when {
                label.trim().equals("Seriler ve evrenler", ignoreCase = true) -> SERIES
                label.trim().equals("İzleme istatistikleri", ignoreCase = true) -> STATS
                label.trim().equals("İşlem merkezi", ignoreCase = true) -> OPERATIONS
                label.trim().equals("Ayarlar", ignoreCase = true) -> SETTINGS
                label.trim().equals("Hakkında", ignoreCase = true) -> ABOUT
                else -> null
            }
        }
    }
}

@Immutable
internal data class AuxRouteState(
    val activePage: AuxiliaryPage,
    val selectedUniverseId: String? = null
) {
    val isInSeriesDetail: Boolean
        get() = activePage == AuxiliaryPage.SERIES && selectedUniverseId != null
}

@Composable
internal fun CinethosAuxiliaryRoute(
    page: AuxiliaryPage,
    onBack: () -> Unit,
    onMediaClick: (String) -> Unit = {},
    profileDisplayName: String = "Sinema Tutkunu",
    profileHandle: String = "@cinema.tutkunu",
    profileBio: String = "Atmosferi güçlü hikâyeler, zihin açan bilim kurgu ve unutulmaz karakterler.",
    onProfilePreviewUpdated: (String, String, String) -> Unit = { _, _, _ -> },
    themeSettings: CinethosThemeSettings = CinethosThemeSettings(),
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit = {},
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit = {},
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isEmpty: Boolean = false,
    onRetry: () -> Unit = {}
) {
    val activePalette = LocalCinethosPalette.current
    if (isLoading) {
        CinethosStatusPanel(
            CinethosStatusKind.LOADING,
            "${page.title} hazırlanıyor",
            "Bu bölümün içeriği yükleniyor.",
            modifier.fillMaxSize().background(activePalette.background).padding(20.dp)
        )
        return
    }

    if (errorMessage != null) {
        CinethosStatusPanel(
            CinethosStatusKind.ERROR,
            "${page.title} açılamadı",
            errorMessage,
            modifier.fillMaxSize().background(activePalette.background).padding(20.dp),
            "Yeniden Dene",
            onRetry
        )
        return
    }

    if (isEmpty) {
        CinethosStatusPanel(
            CinethosStatusKind.EMPTY,
            "Henüz içerik yok",
            "Bu bölümde gösterilecek içerik henüz bulunmuyor.",
            modifier.fillMaxSize().background(activePalette.background).padding(20.dp)
        )
        return
    }

    var routeState by remember(page) {
        mutableStateOf(AuxRouteState(activePage = page))
    }

    BackHandler(enabled = routeState.isInSeriesDetail) {
        routeState = routeState.copy(selectedUniverseId = null)
    }

    AnimatedContent(
        targetState = routeState,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith
                fadeOut(animationSpec = tween(180))
        },
        label = "CinethosAuxiliaryTransition",
        modifier = modifier.fillMaxSize().background(activePalette.background)
    ) { current ->
        when {
            current.isInSeriesDetail -> {
                val universeTitle = current.selectedUniverseId.orEmpty()
                val detailState = remember(universeTitle) {
                    seriesDetailUi(universeTitle)
                }
                CinethosSeriesDetailScreen(
                    state = detailState,
                    onBack = { routeState = routeState.copy(selectedUniverseId = null) },
                    onEntryClick = onMediaClick,
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> when (current.activePage) {
                AuxiliaryPage.SERIES -> SeriesOverview(
                    back = onBack,
                    open = { universeTitle ->
                        routeState = routeState.copy(selectedUniverseId = universeTitle)
                    },
                    modifier = Modifier
                )
                AuxiliaryPage.STATS -> StatisticsPage(back = onBack, modifier = Modifier)
                AuxiliaryPage.OPERATIONS -> CinethosOperationsCenter(onExitToApp = onBack)
                AuxiliaryPage.SETTINGS -> SettingsPage(
                    back = onBack,
                    profileDisplayName = profileDisplayName,
                    profileHandle = profileHandle,
                    profileBio = profileBio,
                    onProfilePreviewUpdated = onProfilePreviewUpdated,
                    themeSettings = themeSettings,
                    onAppearanceModeChange = onAppearanceModeChange,
                    onAccentPaletteChange = onAccentPaletteChange,
                    modifier = Modifier
                )
                AuxiliaryPage.ABOUT -> AboutPage(back = onBack, modifier = Modifier)
            }
        }
    }
}

@Composable
private fun AuxScaffold(title: String, subtitle: String, onBack: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(LocalCinethosPalette.current.background)) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = LocalCinethosPalette.current.textPrimary)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = LocalCinethosPalette.current.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = LocalCinethosPalette.current.divider)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable
private fun AuxSection(title: String) {
    Text(title, color = LocalCinethosPalette.current.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun AuxCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(LocalCinethosPalette.current.cardSurface).border(1.dp, LocalCinethosPalette.current.divider, RoundedCornerShape(17.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}

@Composable
private fun AuxChip(text: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Box(Modifier.clip(RoundedCornerShape(40.dp)).background(if (selected) LocalCinethosPalette.current.accent.copy(alpha = .16f) else LocalCinethosPalette.current.surface)
        .border(1.dp, if (selected) LocalCinethosPalette.current.accent.copy(alpha = .5f) else LocalCinethosPalette.current.divider, RoundedCornerShape(40.dp))
        .heightIn(min = 48.dp)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, color = if (selected) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun AuxMetric(title: String, value: String, sub: String, modifier: Modifier = Modifier) {
    AuxCard(modifier) {
        Text(value, color = LocalCinethosPalette.current.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(title, color = LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
        Text(sub, color = LocalCinethosPalette.current.accent, fontSize = 11.sp)
    }
}

private data class SeriesPreviewEntry(
    val title: String,
    val format: String,
    val year: String,
    val watched: Boolean
)

private data class SeriesPreviewUniverse(
    val title: String,
    val tagline: String,
    val topColor: Color,
    val bottomColor: Color,
    val entries: List<SeriesPreviewEntry>
) {
    val watchedCount: Int get() = entries.count { it.watched }
    val totalCount: Int get() = entries.size
    val progress: Float get() = if (totalCount == 0) 0f else watchedCount.toFloat() / totalCount
    val completed: Boolean get() = totalCount > 0 && watchedCount == totalCount
}

@Composable
private fun SeriesOverview(back: () -> Unit, open: (String) -> Unit, modifier: Modifier) {
    var filter by remember { mutableStateOf("Tümü") }
    val universes = remember {
        listOf(
            SeriesPreviewUniverse(
                "Dune Evreni", "Arrakis'in politik dengeleri ve kehanet hattı.",
                Color(0xFF8F5D2C), Color(0xFF1F1610),
                listOf(
                    SeriesPreviewEntry("Dune", "Film", "2021", true),
                    SeriesPreviewEntry("Dune: Part Two", "Film", "2024", true),
                    SeriesPreviewEntry("Dune: Prophecy", "Dizi", "2024", false),
                    SeriesPreviewEntry("Dune: Messiah", "Film", "2026", false)
                )
            ),
            SeriesPreviewUniverse(
                "Yüzüklerin Efendisi", "Orta Dünya'nın kronolojik ve yapım sırası.",
                Color(0xFF6B4B24), Color(0xFF17131A),
                listOf(
                    SeriesPreviewEntry("Yüzük Kardeşliği", "Film", "2001", true),
                    SeriesPreviewEntry("İki Kule", "Film", "2002", true),
                    SeriesPreviewEntry("Kralın Dönüşü", "Film", "2003", true),
                    SeriesPreviewEntry("Güç Yüzükleri", "Dizi", "2022", false)
                )
            ),
            SeriesPreviewUniverse(
                "Star Wars", "Galaktik Cumhuriyet'ten Yeni Çağ'a uzanan seçki.",
                Color(0xFF28436B), Color(0xFF0E131D),
                listOf(
                    SeriesPreviewEntry("Rogue One", "Film", "2016", true),
                    SeriesPreviewEntry("Andor", "Dizi", "2022", true),
                    SeriesPreviewEntry("A New Hope", "Film", "1977", true),
                    SeriesPreviewEntry("The Mandalorian", "Dizi", "2019", false),
                    SeriesPreviewEntry("Ahsoka", "Dizi", "2023", false)
                )
            ),
            SeriesPreviewUniverse(
                "The Dark Knight", "Gotham üçlemesinin tamamlanan izleme hattı.",
                Color(0xFF7A341C), Color(0xFF13131A),
                listOf(
                    SeriesPreviewEntry("Batman Begins", "Film", "2005", true),
                    SeriesPreviewEntry("The Dark Knight", "Film", "2008", true),
                    SeriesPreviewEntry("The Dark Knight Rises", "Film", "2012", true)
                )
            )
        )
    }
    val completedCount = universes.count { it.completed }
    val filtered = universes.filter { universe ->
        when (filter) {
            "Filmler" -> universe.entries.any { it.format == "Film" }
            "Diziler" -> universe.entries.any { it.format == "Dizi" }
            "Tamamlanan" -> universe.completed
            else -> true
        }
    }

    AuxScaffold("Seriler ve Evrenler", "Bağlantılı hikâyeler ve izleme sıraları", back, modifier) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tümü", "Filmler", "Diziler", "Tamamlanan").forEach {
                AuxChip(it, filter == it) { filter = it }
            }
        }

        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(LocalCinethosPalette.current.accent.copy(alpha = .16f), LocalCinethosPalette.current.cardSurface)))
                .border(1.dp, LocalCinethosPalette.current.accent.copy(alpha = .32f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("KOLEKSİYON YOLCULUĞUN", color = LocalCinethosPalette.current.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
            Text("${universes.size} evren keşfediyorsun", color = LocalCinethosPalette.current.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("${completedCount} evren tamamlandı · Bağlantılı yapımları sırayla takip et.", color = LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AuxSection("Evrenlerin")
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} koleksiyon", color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
        }

        if (filtered.isEmpty()) {
            AuxCard {
                Text("Bu filtreyle eşleşen evren bulunamadı.", color = LocalCinethosPalette.current.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Farklı bir format veya durum seçebilirsin.", color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
            }
        } else {
            filtered.forEach { universe ->
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LocalCinethosPalette.current.cardSurface)
                        .border(1.dp, universe.topColor.copy(alpha = .42f), RoundedCornerShape(16.dp))
                        .clickable { open(universe.title) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(LocalCinethosPalette.current.cardSurface, universe.bottomColor.copy(alpha = .94f), universe.topColor.copy(alpha = .78f))))
                    ) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .34f)))))
                        Column(
                            Modifier.align(Alignment.CenterStart).fillMaxWidth(.84f).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("CINETHOS COLLECTION", color = LocalCinethosPalette.current.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                            Text(universe.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text("${universe.watchedCount} / ${universe.totalCount} yapım · ${universe.tagline}", color = Color.White.copy(alpha = .78f), fontSize = 11.sp, maxLines = 2)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        LinearProgressIndicator(
                            progress = { universe.progress },
                            modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                            color = if (universe.completed) LocalCinethosPalette.current.success else LocalCinethosPalette.current.accent,
                            trackColor = LocalCinethosPalette.current.surface
                        )
                        Text("${(universe.progress * 100).toInt()}%", color = LocalCinethosPalette.current.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("İzleme sırasını görüntüle", color = LocalCinethosPalette.current.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("→", color = LocalCinethosPalette.current.accent, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

private data class StatisticsPeriodData(
    val completed: Int,
    val watchHours: String,
    val averageRating: String,
    val longestStreak: Int,
    val chartTitle: String,
    val chartDescription: String,
    val chartLabels: List<String>,
    val chartValues: List<Int>,
    val genres: List<Pair<String, Int>>,
    val directors: List<String>
)

private fun statisticsForPeriod(period: String): StatisticsPeriodData = when (period) {
    "Son 30 gün" -> StatisticsPeriodData(
        completed = 8,
        watchHours = "31,5",
        averageRating = "8,4",
        longestStreak = 4,
        chartTitle = "Haftalık izleme",
        chartDescription = "Son 30 gündeki tamamlanan yapımlar · Haftalara göre",
        chartLabels = listOf("1–7", "8–14", "15–21", "22–30"),
        chartValues = listOf(2, 1, 3, 2),
        genres = listOf("Bilim Kurgu" to 88, "Gerilim" to 63, "Gizem" to 50, "Dram" to 25),
        directors = listOf("Denis Villeneuve", "Alex Garland", "David Fincher")
    )
    "Tümü" -> StatisticsPeriodData(
        completed = 126,
        watchHours = "462",
        averageRating = "8,2",
        longestStreak = 12,
        chartTitle = "Yıllara göre izleme",
        chartDescription = "Tüm zamanlarda tamamladığın yapım sayısı",
        chartLabels = listOf("2021", "2022", "2023", "2024", "2025", "2026"),
        chartValues = listOf(8, 12, 17, 19, 28, 42),
        genres = listOf("Bilim Kurgu" to 82, "Gerilim" to 68, "Dram" to 54, "Gizem" to 47),
        directors = listOf("Christopher Nolan", "Denis Villeneuve", "Bong Joon-ho")
    )
    else -> StatisticsPeriodData(
        completed = 42,
        watchHours = "148,5",
        averageRating = "8,1",
        longestStreak = 6,
        chartTitle = "Aylık izleme",
        chartDescription = "2026 yılında tamamladığın yapım sayısı · Aylara göre",
        chartLabels = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"),
        chartValues = listOf(2, 3, 4, 2, 5, 3, 4, 2, 4, 5, 4, 4),
        genres = listOf("Bilim Kurgu" to 82, "Gerilim" to 58, "Dram" to 43, "Gizem" to 31),
        directors = listOf("Denis Villeneuve", "Christopher Nolan", "Bong Joon-ho")
    )
}

@Composable
private fun StatisticsPage(back: () -> Unit, modifier: Modifier) {
    var period by remember { mutableStateOf("Bu yıl") }
    val stats = remember(period) { statisticsForPeriod(period) }
    val maxBar = stats.chartValues.maxOrNull()?.coerceAtLeast(1) ?: 1

    AuxScaffold("İzleme İstatistikleri", "Kişisel sinema alışkanlıkların", back, modifier) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Son 30 gün", "Bu yıl", "Tümü").forEach {
                AuxChip(it, period == it) { period = it }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuxMetric("Tamamlanan", stats.completed.toString(), "Yapım", Modifier.weight(1f))
            AuxMetric("İzleme süresi", stats.watchHours, "Saat", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuxMetric("Ortalama puan", stats.averageRating, "10 üzerinden", Modifier.weight(1f))
            AuxMetric("En uzun seri", stats.longestStreak.toString(), "Gün", Modifier.weight(1f))
        }

        AuxCard {
            Text(stats.chartTitle, color = LocalCinethosPalette.current.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(stats.chartDescription, color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
            Row(
                Modifier.fillMaxWidth().height(158.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                stats.chartValues.forEachIndexed { index, value ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(value.toString(), color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth(if (stats.chartValues.size > 8) .72f else .56f)
                                .height((18 + (value.toFloat() / maxBar * 76)).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (value == maxBar) LocalCinethosPalette.current.accent
                                    else LocalCinethosPalette.current.accent.copy(alpha = .38f)
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stats.chartLabels[index],
                            color = LocalCinethosPalette.current.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                "Gösterilen değerler prototip için örnek verilerdir.",
                color = LocalCinethosPalette.current.textSecondary,
                fontSize = 11.sp
            )
        }

        AuxCard {
            AuxSection("En çok izlediğin türler")
            stats.genres.forEach { genre ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        genre.first,
                        color = LocalCinethosPalette.current.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.width(90.dp)
                    )
                    LinearProgressIndicator(
                        progress = { genre.second / 100f },
                        modifier = Modifier.weight(1f).height(6.dp),
                        color = LocalCinethosPalette.current.accent,
                        trackColor = LocalCinethosPalette.current.surface
                    )
                    Text(
                        "${genre.second}%",
                        color = LocalCinethosPalette.current.textPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }
        AuxCard {
            AuxSection("Öne çıkan yönetmenler")
            stats.directors.forEachIndexed { index, director ->
                Text(
                    "${index + 1}.  $director",
                    color = LocalCinethosPalette.current.textPrimary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, description: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = LocalCinethosPalette.current.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
        }
        Switch(checked, change, colors = SwitchDefaults.colors(checkedThumbColor = LocalCinethosPalette.current.background, checkedTrackColor = LocalCinethosPalette.current.accent))
    }
}

@Composable
private fun SettingsPage(
    back: () -> Unit,
    profileDisplayName: String,
    profileHandle: String,
    profileBio: String,
    onProfilePreviewUpdated: (String, String, String) -> Unit,
    themeSettings: CinethosThemeSettings,
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit,
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit,
    modifier: Modifier
) {
    CinethosSettingsFlow(
        back = back,
        profileDisplayName = profileDisplayName,
        profileHandle = profileHandle,
        profileBio = profileBio,
        onProfilePreviewUpdated = onProfilePreviewUpdated,
        themeSettings = themeSettings,
        onAppearanceModeChange = onAppearanceModeChange,
        onAccentPaletteChange = onAccentPaletteChange,
        modifier = modifier
    )
}

@Composable
private fun AboutPage(back: () -> Unit, modifier: Modifier) {
    app.cinethos.mobile.about.CinethosAboutTheme {
        app.cinethos.mobile.about.CinethosAboutFlow(onExitToApp = back)
    }
}
