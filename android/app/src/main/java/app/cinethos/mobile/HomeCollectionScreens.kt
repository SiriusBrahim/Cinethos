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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    CollectionMedia("Anatomy of a Fall", "2023 • Dram / Gizem", "7.9", 88, Color(0xFFEF4444), Color(0xFF450A0A), "Arşive eklendi • Bugün"),
    CollectionMedia("Killers of the Flower Moon", "2023 • Suç / Dram", "7.7", 84, Color(0xFF92400E), Color(0xFF451A03), "Arşive eklendi • Dün"),
    CollectionMedia("The Holdovers", "2023 • Komedi / Dram", "7.9", 82, Color(0xFF10B981), Color(0xFF064E3B), "Arşive eklendi • 2 gün önce"),
    CollectionMedia("American Fiction", "2023 • Komedi", "7.6", 79, Color(0xFF3B82F6), Color(0xFF1E3A8A), "Arşive eklendi • 3 gün önce"),
    CollectionMedia("Poor Things", "2023 • Fantastik", "7.8", 78, Color(0xFF8B5CF6), Color(0xFF1E1B4B), "Arşive eklendi • 4 gün önce"),
    CollectionMedia("Past Lives", "2023 • Romantik Dram", "7.8", 77, Color(0xFF0F766E), Color(0xFF042F2E), "Arşive eklendi • 5 gün önce")
)

@Composable
internal fun CinethosHomeCollectionScreen(
    page: HomeCollectionPage,
    onBack: () -> Unit,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().background(CinethosColors.Background)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = CinethosColors.TextPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(page.title, color = CinethosColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(page.subtitle, color = CinethosColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(CinethosColors.Surface).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(
                    when (page) {
                        HomeCollectionPage.PERSONALIZED -> "8 SEÇİM"
                        HomeCollectionPage.CONTINUE -> "5 YAPIM"
                        HomeCollectionPage.UNIVERSES -> "4 EVREN"
                        HomeCollectionPage.RECENT -> "6 YENİ"
                    },
                    color = CinethosColors.Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        when (page) {
            HomeCollectionPage.PERSONALIZED -> PersonalizedCollection(onMediaClick)
            HomeCollectionPage.CONTINUE -> ContinueCollection(onMediaClick)
            HomeCollectionPage.UNIVERSES -> UniverseCollection(onMediaClick)
            HomeCollectionPage.RECENT -> RecentCollection(onMediaClick)
        }
    }
}

@Composable
private fun PersonalizedCollection(onMediaClick: (String) -> Unit) {
    var selected by remember { mutableStateOf("Tümü") }
    val filters = listOf("Tümü", "Bilim Kurgu", "Dram", "Gerilim", "Gizem")
    val filtered = if (selected == "Tümü") collectionRecommendations else collectionRecommendations.filter { it.meta.contains(selected, true) }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
        item {
            CollectionIntro("ZEVK HARİTANIN İZİNDE", "Seçkiler, izleme geçmişindeki türler ve sevdiğin anlatı biçimleri dikkate alınarak hazırlandı.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { label -> CollectionChip(label, selected == label) { selected = label } }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (filtered.isEmpty()) {
            item { CollectionEmpty("Bu türde henüz öneri yok", "Başka bir tür seçerek kişisel seçkini keşfedebilirsin.") }
        } else {
            items(filtered) { item -> CollectionMediaRow(item, "％${item.match}", item.note, { onMediaClick(item.title) }) }
        }
    }
}

@Composable
private fun ContinueCollection(onMediaClick: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { CollectionIntro("KALDIĞIN YERDEN DEVAM ET", "İzlemeye başladığın yapımlar ve bölüm ilerlemelerin burada.") }
        items(continueEntries) { item ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CinethosColors.CardSurface)
                    .border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(16.dp))
                    .clickable { onMediaClick(item.title) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollectionArtwork(item.title, item.top, item.bottom, Modifier.width(104.dp).height(126.dp))
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.detail.uppercase(), color = CinethosColors.Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(item.title, color = CinethosColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Spacer(Modifier.height(5.dp))
                    Text(item.episode, color = CinethosColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(CinethosColors.Surface)) {
                            Box(Modifier.fillMaxWidth(item.progress / 100f).height(5.dp).clip(CircleShape).background(CinethosColors.Accent))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("%${item.progress}", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = CinethosColors.Accent, modifier = Modifier.size(15.dp))
                        Text("Devam et", color = CinethosColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UniverseCollection(onMediaClick: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { CollectionIntro("HİKÂYELER ARASINDA BAĞ KUR", "Film serilerini, ortak evrenleri ve tematik seçkileri tek yerde takip et.") }
        items(universeEntries) { item ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CinethosColors.CardSurface).border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(18.dp))) {
                Box(Modifier.fillMaxWidth().height(116.dp).background(Brush.horizontalGradient(listOf(item.top, item.bottom)))) {
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(.05f), Color.Black.copy(.58f)))))
                    Column(Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                        Text(item.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, color = Color.White.copy(.78f), fontSize = 10.sp)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(.25f)).padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text("%${item.progress} TAMAMLANDI", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.padding(14.dp)) {
                    Text(item.description, color = CinethosColors.TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        item.titles.forEach { title ->
                            Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(8.dp)).background(CinethosColors.Surface).clickable { onMediaClick(title) }.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                                Text(title, color = CinethosColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(CinethosColors.Surface)) {
                        Box(Modifier.fillMaxWidth(item.progress / 100f).height(4.dp).clip(CircleShape).background(CinethosColors.Accent))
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
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
        item {
            CollectionIntro("ARŞİVE YENİ KATILANLAR", "Yeni eklenen filmleri ve dizileri ilk keşfedenlerden ol.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollectionChip("Son eklenenler", !sortByRating) { sortByRating = false }
                CollectionChip("Puanı yüksek", sortByRating) { sortByRating = true }
            }
            Spacer(Modifier.height(14.dp))
        }
        items(sortedEntries.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { item ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(CinethosColors.CardSurface)
                        .border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(14.dp)).clickable { onMediaClick(item.title) }.padding(9.dp)) {
                        CollectionArtwork(item.title, item.top, item.bottom, Modifier.fillMaxWidth().height(174.dp))
                        Spacer(Modifier.height(9.dp))
                        Text(item.title, color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(item.meta, color = CinethosColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = CinethosColors.Accent, modifier = Modifier.size(13.dp))
                            Text(" ${item.rating}", color = CinethosColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(item.note, color = CinethosColors.TextSecondary, fontSize = 9.sp, maxLines = 1)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CollectionIntro(eyebrow: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 16.dp)) {
        Text(eyebrow, color = CinethosColors.Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(7.dp))
        Text(description, color = CinethosColors.TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun CollectionMediaRow(item: CollectionMedia, badge: String, note: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(15.dp)).background(CinethosColors.CardSurface)
        .border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CollectionArtwork(item.title, item.top, item.bottom, Modifier.width(94.dp).height(126.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.meta, color = CinethosColors.TextSecondary, fontSize = 10.sp)
            Spacer(Modifier.height(5.dp))
            Text(item.title, color = CinethosColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            Text(note, color = CinethosColors.TextSecondary, fontSize = 10.sp, maxLines = 2)
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(CinethosColors.Accent.copy(.13f)).padding(horizontal = 7.dp, vertical = 4.dp)) {
                    Text(badge, color = CinethosColors.Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(7.dp))
                Text("★ ${item.rating}", color = CinethosColors.TextSecondary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun CollectionArtwork(title: String, top: Color, bottom: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(11.dp)).background(Brush.verticalGradient(listOf(top, bottom)))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.62f)))))
        Text(title.uppercase(), Modifier.align(Alignment.BottomStart).padding(8.dp), color = Color.White.copy(.9f), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CollectionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(22.dp)).background(if (selected) CinethosColors.Accent.copy(.16f) else CinethosColors.Surface)
        .border(1.dp, if (selected) CinethosColors.Accent.copy(.55f) else CinethosColors.CardBorder, RoundedCornerShape(22.dp))
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = if (selected) CinethosColors.Accent else CinethosColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CollectionEmpty(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("✦", color = CinethosColors.Accent, fontSize = 28.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = CinethosColors.TextSecondary, fontSize = 11.sp)
    }
}
