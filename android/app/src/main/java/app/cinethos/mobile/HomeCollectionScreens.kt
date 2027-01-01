package app.cinethos.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import app.cinethos.mobile.core.designsystem.resolveCinethosLayoutInfo

internal enum class HomeCollectionPage(val title: String, val subtitle: String) {
    PERSONALIZED("Sana Özel", "Zevk haritana göre seçilen yapımlar"),
    CONTINUE("İzlemeye Devam Et", "Yarım bıraktığın hikâyelere kaldığın yerden dön"),
    UNIVERSES("Sinema Evrenleri", "Birbirine bağlanan hikâyeleri keşfet"),
    RECENT("Yeni Eklenenler", "Cinethos arşivine yeni katılan yapımlar")
}

private data class CollectionMedia(
    val title: String,
    val meta: String,
    val rating: String,
    val match: Int,
    val top: Color,
    val bottom: Color,
    val note: String = ""
)

private val collectionRecommendations = listOf(
    CollectionMedia("Interstellar", "2014 • Bilim Kurgu", "8.7", 96, Color(0xFFCBD5E1), Color(0xFF1E293B), "Zevk imzana çok yakın"),
    CollectionMedia("Oppenheimer", "2023 • Biyografi / Dram", "8.6", 92, Color(0xFFF59E0B), Color(0xFF451A03), "Güçlü anlatı ve karakter"),
    CollectionMedia("Blade Runner 2049", "2017 • Bilim Kurgu", "8.0", 88, Color(0xFFEA580C), Color(0xFF0F766E), "Atmosferik bilim kurgu"),
    CollectionMedia("Arrival", "2016 • Bilim Kurgu", "7.9", 84, Color(0xFF8B5CF6), Color(0xFF1E1B4B), "Tematik derinlik"),
    CollectionMedia("Parasite", "2019 • Gerilim", "8.5", 79, Color(0xFF10B981), Color(0xFF064E3B), "Toplumsal gerilim"),
    CollectionMedia("Incendies", "2010 • Dram", "8.3", 76, Color(0xFFEF4444), Color(0xFF450A0A), "Yoğun dramatik yapı"),
    CollectionMedia("Prisoners", "2013 • Gizem", "8.1", 73, Color(0xFF64748B), Color(0xFF0F172A), "Yüksek gerilim"),
    CollectionMedia("The Prestige", "2006 • Gizem", "8.5", 71, Color(0xFF60A5FA), Color(0xFF172554), "Katmanlı kurgu")
)

private data class ContinueEntry(
    val title: String, val detail: String, val progress: Int, val top: Color, val bottom: Color, val episode: String
)

private val continueEntries = listOf(
    ContinueEntry("Severance", "2022 • Dizi", 44, Color(0xFF34D399), Color(0xFF064E3B), "2. Sezon • 4. Bölüm"),
    ContinueEntry("The Batman", "2022 • Film", 62, Color(0xFFF97316), Color(0xFF431407), "1 sa 32 dk kaldı"),
    ContinueEntry("Dark", "2017 • Dizi", 63, Color(0xFF6366F1), Color(0xFF1E1B4B), "2. Sezon • 5. Bölüm"),
    ContinueEntry("Dune: Part One", "2021 • Film", 38, Color(0xFFD97706), Color(0xFF451A03), "1 sa 37 dk kaldı"),
    ContinueEntry("Andor", "2022 • Dizi", 58, Color(0xFF38BDF8), Color(0xFF0C4A6E), "1. Sezon • 7. Bölüm")
)

private data class UniverseEntry(
    val title: String, val subtitle: String, val progress: Int, val description: String,
    val top: Color, val bottom: Color, val titles: List<String>
)

private val universeEntries = listOf(
    UniverseEntry("Dune Evreni", "2 yapım • Bilim Kurgu", 50, "Arrakis'in kaderini ve Atreides hanedanının yolculuğunu takip et.", Color(0xFFD97706), Color(0xFF451A03), listOf("Dune", "Dune: Part Two")),
    UniverseEntry("Nolan Seçkisi", "8 yapım • Yönetmen koleksiyonu", 38, "Zaman, hafıza ve gerçeklik üzerine katmanlı hikâyeler.", Color(0xFF3B82F6), Color(0xFF172554), listOf("Interstellar", "Oppenheimer", "The Prestige")),
    UniverseEntry("Blade Runner", "2 yapım • Bilim Kurgu", 50, "İnsanlık, hafıza ve yapay yaşam üzerine neon-noir evren.", Color(0xFFEA580C), Color(0xFF0F766E), listOf("Blade Runner", "2049")),
    UniverseEntry("A24 Yapımları", "15 yapım • Stüdyo seçkisi", 27, "Alışılmışın dışında anlatılar ve özgün sinema dili.", Color(0xFF10B981), Color(0xFF064E3B), listOf("Hereditary", "The Green Knight", "The Whale"))
)

private val recentEntries = listOf(
    CollectionMedia("Anatomy of a Fall", "2023 • Dram / Gizem", "7.9", 88, Color(0xFFEF4444), Color(0xFF450A0A), "Örnek arşiv kaydı"),
    CollectionMedia("Killers of the Flower Moon", "2023 • Suç / Dram", "7.7", 84, Color(0xFF92400E), Color(0xFF451A03), "Örnek arşiv kaydı"),
    CollectionMedia("The Holdovers", "2023 • Komedi / Dram", "7.9", 82, Color(0xFF10B981), Color(0xFF064E3B), "Örnek arşiv kaydı"),
    CollectionMedia("American Fiction", "2023 • Komedi", "7.6", 79, Color(0xFF3B82F6), Color(0xFF1E3A8A), "Örnek arşiv kaydı"),
    CollectionMedia("Poor Things", "2023 • Fantastik", "7.8", 78, Color(0xFF8B5CF6), Color(0xFF1E1B4B), "Örnek arşiv kaydı"),
    CollectionMedia("Past Lives", "2023 • Romantik Dram", "7.8", 77, Color(0xFF0F766E), Color(0xFF042F2E), "Örnek arşiv kaydı")
)

@Composable
internal fun CinethosHomeCollectionScreen(
    page: HomeCollectionPage,
    onBack: () -> Unit,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CinethosResponsiveRoot(
        modifier = modifier.fillMaxSize().background(LocalCinethosPalette.current.background).testTag("screen-collection"),
        maxContentWidth = CinethosLayout.DetailMaxWidth
    ) { _ ->
        Column(Modifier.fillMaxSize()) {
            when (page) {
                HomeCollectionPage.PERSONALIZED -> PersonalizedCollection(onMediaClick)
                HomeCollectionPage.CONTINUE -> ContinueCollection(onMediaClick)
                HomeCollectionPage.UNIVERSES -> UniverseCollection(onMediaClick)
                HomeCollectionPage.RECENT -> RecentCollection(onMediaClick)
            }
        }
    }
}

@Composable
private fun PersonalizedCollection(onMediaClick: (String) -> Unit) {
    var selected by remember { mutableStateOf("Tümü") }
    val filters = listOf("Tümü", "Bilim Kurgu", "Dram", "Gerilim", "Gizem")
    val filtered = if (selected == "Tümü") collectionRecommendations else collectionRecommendations.filter { it.meta.contains(selected, true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
        item {
            CollectionIntro("ZEVK HARİTANIN İZİNDE", "Seçkiler, izleme geçmişindeki türler ve sevdiğin anlatı biçimleri dikkate alınarak hazırlandı.")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { label -> CollectionChip(label, selected == label) { selected = label } }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (filtered.isEmpty()) {
            item { CollectionEmpty("Bu türde henüz öneri yok", "Başka bir tür seçerek kişisel seçkini keşfedebilirsin.") }
        } else {
            items(filtered) { item -> CollectionMediaRow(item, "%${item.match}", item.note, { onMediaClick(item.title) }) }
        }
    }
}

@Composable
private fun ContinueCollection(onMediaClick: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { CollectionIntro("KALDIĞIN YERDEN DEVAM ET", "İzlemeye başladığın yapımlar ve bölüm ilerlemelerin burada.") }
        items(continueEntries) { item ->
            Row(
                Modifier.fillMaxWidth().clip(CinethosShapes.LargeCard).background(LocalCinethosPalette.current.cardSurface)
                    .border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.LargeCard)
                    .clickable(role = Role.Button) { onMediaClick(item.title) }.padding(CinethosSpacing.CardPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollectionArtwork(item.title, item.top, item.bottom, Modifier.width(104.dp).height(126.dp))
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.detail.uppercase(), color = LocalCinethosPalette.current.accent, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(item.title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(item.episode, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(LocalCinethosPalette.current.surface)) {
                            Box(Modifier.fillMaxWidth(item.progress / 100f).height(5.dp).clip(CircleShape).background(LocalCinethosPalette.current.accent))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("%${item.progress}", color = LocalCinethosPalette.current.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = LocalCinethosPalette.current.accent, modifier = Modifier.size(15.dp))
                        Text("Devam et", color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UniverseCollection(onMediaClick: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { CollectionIntro("HİKÂYELER ARASINDA BAĞ KUR", "Film serilerini, ortak evrenleri ve tematik seçkileri tek yerde takip et.") }
        items(universeEntries) { item ->
            Column(Modifier.fillMaxWidth().clip(CinethosShapes.LargeCard).background(LocalCinethosPalette.current.cardSurface).border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.LargeCard)) {
                Box(Modifier.fillMaxWidth().heightIn(min = 116.dp).background(Brush.horizontalGradient(listOf(item.top, item.bottom)))) {
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(.05f), Color.Black.copy(.58f)))))
                    Column(Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                        Text(item.title, color = Color.White, style = CinethosTypography.TitleLarge)
                        Text(item.subtitle, color = Color.White.copy(.78f), style = CinethosTypography.LabelMedium)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CinethosShapes.XLarge).background(Color.Black.copy(.25f)).padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text("%${item.progress} TAMAMLANDI", color = Color.White, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.padding(14.dp)) {
                    Text(item.description, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium, lineHeight = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        item.titles.forEach { title ->
                            Box(Modifier.weight(1f).sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.SmallCard).background(LocalCinethosPalette.current.surface).clickable(role = Role.Button) { onMediaClick(title) }.padding(horizontal = 7.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                                Text(title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(LocalCinethosPalette.current.surface)) {
                        Box(Modifier.fillMaxWidth(item.progress / 100f).height(4.dp).clip(CircleShape).background(LocalCinethosPalette.current.accent))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentCollection(onMediaClick: (String) -> Unit) {
    var sortByRating by remember { mutableStateOf(false) }
    val sortedEntries = if (sortByRating) recentEntries.sortedByDescending { it.rating.toFloatOrNull() ?: 0f } else recentEntries
    val config = LocalConfiguration.current
    val layoutInfo = resolveCinethosLayoutInfo(config.screenWidthDp.dp, config.screenHeightDp.dp, LocalDensity.current.fontScale)
    val columnCount = when (layoutInfo.windowClass) { app.cinethos.mobile.core.designsystem.CinethosWindowClass.Expanded -> 4; app.cinethos.mobile.core.designsystem.CinethosWindowClass.Medium -> 3; else -> 2 }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
        item {
            CollectionIntro("ARŞİVE YENİ KATILANLAR", "Yeni eklenen filmleri ve dizileri ilk keşfedenlerden ol.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollectionChip("Son eklenenler", !sortByRating) { sortByRating = false }
                CollectionChip("Puanı yüksek", sortByRating) { sortByRating = true }
            }
            Spacer(Modifier.height(14.dp))
        }
        items(sortedEntries.chunked(columnCount)) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { item ->
                    Column(Modifier.weight(1f).clip(CinethosShapes.LargeCard).background(LocalCinethosPalette.current.cardSurface)
                        .border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.LargeCard).clickable(role = Role.Button) { onMediaClick(item.title) }.padding(9.dp)) {
                        CollectionArtwork(item.title, item.top, item.bottom, Modifier.fillMaxWidth().heightIn(min = 174.dp))
                        Spacer(Modifier.height(9.dp))
                        Text(item.title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(item.meta, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Secondary)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = LocalCinethosPalette.current.accent, modifier = Modifier.size(13.dp))
                            Text(" ${item.rating}", color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Text(item.note, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
                    }
                }
                repeat(columnCount - pair.size) { Spacer(Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CollectionIntro(eyebrow: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 16.dp)) {
        Text(eyebrow, color = LocalCinethosPalette.current.accent, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(7.dp))
        Text(description, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium, lineHeight = 18.sp)
    }
}

@Composable
private fun CollectionMediaRow(item: CollectionMedia, badge: String, note: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(CinethosShapes.LargeCard).background(LocalCinethosPalette.current.cardSurface)
        .border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.LargeCard).clickable(role = Role.Button, onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CollectionArtwork(item.title, item.top, item.bottom, Modifier.width(94.dp).height(126.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.meta, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
            Spacer(Modifier.height(5.dp))
            Text(item.title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(note, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CinethosShapes.Small).background(LocalCinethosPalette.current.accent.copy(.13f)).padding(horizontal = 7.dp, vertical = 4.dp)) {
                    Text(badge, color = LocalCinethosPalette.current.accent, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(7.dp))
                Text("★ ${item.rating}", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
            }
        }
    }
}

@Composable
private fun CollectionArtwork(title: String, top: Color, bottom: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(CinethosShapes.SmallCard).background(Brush.verticalGradient(listOf(top, bottom)))) {
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.62f)))))
        Text(title.uppercase(), Modifier.align(Alignment.BottomStart).padding(8.dp), color = Color.White.copy(.9f), style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CollectionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(CinethosShapes.Pill).background(if (selected) LocalCinethosPalette.current.accent.copy(.16f) else LocalCinethosPalette.current.surface)
        .border(1.dp, if (selected) LocalCinethosPalette.current.accent.copy(.55f) else LocalCinethosPalette.current.divider, CinethosShapes.Pill)
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { this.selected = selected }
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = if (selected) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CollectionEmpty(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("✦", color = LocalCinethosPalette.current.accent, style = CinethosTypography.RatingValue)
        Spacer(Modifier.height(10.dp))
        Text(title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
        Text(body, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
    }
}
