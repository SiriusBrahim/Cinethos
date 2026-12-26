package app.cinethos.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
    SERIES("Seriler ve Evrenler"), STATS("İzleme İstatistikleri"),
    OPERATIONS("İşlem Merkezi"), BACKUP("Yedekleme"), SETTINGS("Ayarlar"), ABOUT("Hakkında");

    companion object {
        fun fromSidebarLabel(label: String): AuxiliaryPage? = when (label.lowercase()) {
            "seriler ve evrenler" -> SERIES
            "izleme istatistikleri" -> STATS
            "işlem merkezi" -> OPERATIONS
            "yedekleme" -> BACKUP
            "ayarlar" -> SETTINGS
            "hakkında" -> ABOUT
            else -> null
        }
    }
}

@Composable
internal fun CinethosAuxiliaryRoute(
    page: AuxiliaryPage,
    onBack: () -> Unit,
    onMediaClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    isEmpty: Boolean = false,
    onRetry: () -> Unit = {}
) {
    if (isLoading) {
        CinethosStatusPanel(CinethosStatusKind.LOADING, "${page.title} hazırlanıyor", "Bu bölümün içeriği yükleniyor.", modifier.fillMaxSize().padding(20.dp))
        return
    }
    if (errorMessage != null) {
        CinethosStatusPanel(CinethosStatusKind.ERROR, "${page.title} açılamadı", errorMessage, modifier.fillMaxSize().padding(20.dp), "Yeniden Dene", onRetry)
        return
    }
    if (isEmpty) {
        CinethosStatusPanel(CinethosStatusKind.EMPTY, "Henüz içerik yok", "Bu bölümde gösterilecek içerik henüz bulunmuyor.", modifier.fillMaxSize().padding(20.dp))
        return
    }
    var seriesDetail by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = seriesDetail != null) {
        seriesDetail = null
    }
    when {
        seriesDetail != null -> SeriesDetail(seriesDetail!!, { seriesDetail = null }, onMediaClick, modifier)
        else -> when (page) {
            AuxiliaryPage.SERIES -> SeriesOverview(onBack, { seriesDetail = it }, modifier)
            AuxiliaryPage.STATS -> StatisticsPage(onBack, modifier)
            AuxiliaryPage.OPERATIONS -> OperationsPage(onBack, modifier)
            AuxiliaryPage.BACKUP -> BackupPage(onBack, modifier)
            AuxiliaryPage.SETTINGS -> SettingsPage(onBack, modifier)
            AuxiliaryPage.ABOUT -> AboutPage(onBack, modifier)
        }
    }
}

@Composable
private fun AuxScaffold(title: String, subtitle: String, onBack: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().background(CinethosColors.Background)) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clip(CircleShape).clickable(onClick = onBack).padding(horizontal = 10.dp), color = CinethosColors.TextPrimary, fontSize = 34.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = CinethosColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = CinethosColors.TextSecondary, fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = CinethosColors.Divider)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable
private fun AuxSection(title: String) {
    Text(title, color = CinethosColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun AuxCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(CinethosColors.CardSurface).border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(17.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}

@Composable
private fun AuxChip(text: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Box(Modifier.clip(RoundedCornerShape(40.dp)).background(if (selected) CinethosColors.Accent.copy(alpha = .16f) else CinethosColors.Surface)
        .border(1.dp, if (selected) CinethosColors.Accent.copy(alpha = .5f) else CinethosColors.CardBorder, RoundedCornerShape(40.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, color = if (selected) CinethosColors.Accent else CinethosColors.TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun AuxMetric(title: String, value: String, sub: String, modifier: Modifier = Modifier) {
    AuxCard(modifier) {
        Text(value, color = CinethosColors.TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(title, color = CinethosColors.TextSecondary, fontSize = 12.sp)
        Text(sub, color = CinethosColors.Accent, fontSize = 10.sp)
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
                .background(Brush.verticalGradient(listOf(CinethosColors.Accent.copy(alpha = .16f), CinethosColors.CardSurface)))
                .border(1.dp, CinethosColors.Accent.copy(alpha = .32f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("KOLEKSİYON YOLCULUĞUN", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
            Text("${universes.size} evren keşfediyorsun", color = CinethosColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("${completedCount} evren tamamlandı · Bağlantılı yapımları sırayla takip et.", color = CinethosColors.TextSecondary, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AuxSection("Evrenlerin")
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} koleksiyon", color = CinethosColors.TextSecondary, fontSize = 11.sp)
        }

        if (filtered.isEmpty()) {
            AuxCard {
                Text("Bu filtreyle eşleşen evren bulunamadı.", color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Farklı bir format veya durum seçebilirsin.", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            }
        } else {
            filtered.forEach { universe ->
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CinethosColors.CardSurface)
                        .border(1.dp, universe.topColor.copy(alpha = .42f), RoundedCornerShape(16.dp))
                        .clickable { open(universe.title) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(CinethosColors.CardSurface, universe.bottomColor.copy(alpha = .94f), universe.topColor.copy(alpha = .78f))))
                    ) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .34f)))))
                        Column(
                            Modifier.align(Alignment.CenterStart).fillMaxWidth(.84f).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("CINETHOS COLLECTION", color = Color(0xFFD2C4FF), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                            Text(universe.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text("${universe.watchedCount} / ${universe.totalCount} yapım · ${universe.tagline}", color = Color.White.copy(alpha = .78f), fontSize = 10.sp, maxLines = 2)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        LinearProgressIndicator(
                            progress = { universe.progress },
                            modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                            color = if (universe.completed) Color(0xFFC4B0FF) else CinethosColors.Accent,
                            trackColor = CinethosColors.Surface
                        )
                        Text("${(universe.progress * 100).toInt()}%", color = CinethosColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("İzleme sırasını görüntüle", color = CinethosColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("→", color = CinethosColors.Accent, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesDetail(title: String, back: () -> Unit, openMedia: (String) -> Unit, modifier: Modifier) {
    val entries = remember(title) {
        when (title) {
            "Dune Evreni" -> listOf(
                SeriesPreviewEntry("Dune", "Film", "2021", true),
                SeriesPreviewEntry("Dune: Part Two", "Film", "2024", true),
                SeriesPreviewEntry("Dune: Prophecy", "Dizi", "2024", false),
                SeriesPreviewEntry("Dune: Messiah", "Film", "2026", false)
            )
            "Yüzüklerin Efendisi" -> listOf(
                SeriesPreviewEntry("Yüzük Kardeşliği", "Film", "2001", true),
                SeriesPreviewEntry("İki Kule", "Film", "2002", true),
                SeriesPreviewEntry("Kralın Dönüşü", "Film", "2003", true),
                SeriesPreviewEntry("Güç Yüzükleri", "Dizi", "2022", false)
            )
            "Star Wars" -> listOf(
                SeriesPreviewEntry("Rogue One", "Film", "2016", true),
                SeriesPreviewEntry("Andor", "Dizi", "2022", true),
                SeriesPreviewEntry("A New Hope", "Film", "1977", true),
                SeriesPreviewEntry("The Mandalorian", "Dizi", "2019", false),
                SeriesPreviewEntry("Ahsoka", "Dizi", "2023", false)
            )
            else -> listOf(
                SeriesPreviewEntry("Batman Begins", "Film", "2005", true),
                SeriesPreviewEntry("The Dark Knight", "Film", "2008", true),
                SeriesPreviewEntry("The Dark Knight Rises", "Film", "2012", true)
            )
        }
    }
    val watchedCount = entries.count { it.watched }

    AuxScaffold(title, "Önerilen izleme sırası · ${watchedCount}/${entries.size} tamamlandı", back, modifier) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(CinethosColors.CardSurface)
                .border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(15.dp)).padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("EVREN REHBERİ", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
            Text("Hikâyeyi yayın ve kronoloji sırasıyla deneyimle.", color = CinethosColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Bu koleksiyondaki yapımları önerilen sırayla takip edebilirsin.", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            LinearProgressIndicator(
                progress = { if (entries.isEmpty()) 0f else watchedCount.toFloat() / entries.size },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = CinethosColors.Accent,
                trackColor = CinethosColors.Surface
            )
        }

        entries.forEachIndexed { index, entry ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CinethosColors.CardSurface)
                    .border(1.dp, CinethosColors.CardBorder, RoundedCornerShape(14.dp))
                    .clickable { openMedia(entry.title) }
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(CinethosColors.Accent.copy(alpha = .16f))
                        .border(1.dp, CinethosColors.Accent.copy(alpha = .42f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${index + 1}", color = CinethosColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(entry.title, color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text("${entry.format} · ${entry.year}", color = CinethosColors.TextSecondary, fontSize = 11.sp)
                }
                Text(
                    if (entry.watched) "İzlendi" else "İzlenecek",
                    color = if (entry.watched) CinethosColors.Accent else CinethosColors.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StatisticsPage(back: () -> Unit, modifier: Modifier) {
    var period by remember { mutableStateOf("Bu yıl") }
    AuxScaffold("İzleme İstatistikleri", "Kişisel sinema alışkanlıkların", back, modifier) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Son 30 gün", "Bu yıl", "Tümü").forEach { AuxChip(it, period == it) { period = it } } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuxMetric("Tamamlanan", "42", "Yapım", Modifier.weight(1f))
            AuxMetric("İzleme süresi", "148,5", "Saat", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuxMetric("Ortalama puan", "8,1", "10 üzerinden", Modifier.weight(1f))
            AuxMetric("En uzun seri", "6", "Gün", Modifier.weight(1f))
        }
        AuxCard {
            Text("Aylık izleme", color = CinethosColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Ay bazında tamamladığın yapım sayısı", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            val bars = listOf(3, 5, 2, 7, 4, 8, 6)
            Row(Modifier.fillMaxWidth().height(142.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                bars.forEachIndexed { i, value ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(Modifier.width(22.dp).height((value * 13 + 10).dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(if (i == 5) CinethosColors.Accent else CinethosColors.Accent.copy(alpha = .35f)))
                        Spacer(Modifier.height(5.dp))
                        Text(listOf("O", "Ş", "M", "N", "M", "H", "T")[i], color = CinethosColors.TextSecondary, fontSize = 10.sp)
                    }
                }
            }
            Text("Grafik örnek verilerle gösterilmektedir.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
        }
        AuxCard {
            AuxSection("En çok izlediğin türler")
            listOf("Bilim Kurgu" to .82f, "Gerilim" to .58f, "Dram" to .43f, "Gizem" to .31f).forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.first, color = CinethosColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(90.dp))
                    LinearProgressIndicator(progress = { item.second }, modifier = Modifier.weight(1f).height(6.dp), color = CinethosColors.Accent, trackColor = CinethosColors.Surface)
                    Text((item.second * 100).toInt().toString() + "%", color = CinethosColors.TextPrimary, fontSize = 11.sp)
                }
            }
        }
        AuxCard { AuxSection("Öne çıkan yönetmenler"); listOf("Denis Villeneuve", "Christopher Nolan", "Bong Joon-ho").forEachIndexed { i, n -> Text((i + 1).toString() + ".  " + n, color = CinethosColors.TextPrimary, fontSize = 13.sp) } }
    }
}

@Composable
private fun OperationsPage(back: () -> Unit, modifier: Modifier) {
    AuxScaffold("İşlem Merkezi", "Arka plan işlemlerinin durumu", back, modifier) {
        AuxCard {
            Text("DEVAM EDEN İŞLEM", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Kütüphane dışa aktarımı", color = CinethosColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Örnek işlem · 128 / 200 kayıt hazırlanıyor", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            LinearProgressIndicator(progress = { .64f }, Modifier.fillMaxWidth(), color = CinethosColors.Accent, trackColor = CinethosColors.Surface)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AuxChip("Duraklat"); Spacer(Modifier.width(8.dp)); AuxChip("İptal") }
        }
        AuxSection("Son işlemler")
        listOf("Yedek dosyası oluşturuldu" to "Tamamlandı · Bugün", "Katalog önbelleği yenilendi" to "Tamamlandı · Dün", "Önceki içe aktarma" to "İptal edildi · 18 Ara").forEach {
            AuxCard { Text(it.first, color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Text(it.second, color = CinethosColors.TextSecondary, fontSize = 11.sp) }
        }
        Text("İşlem durumları örnektir; arka planda gerçek bir görev çalıştırılmaz.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun BackupPage(back: () -> Unit, modifier: Modifier) {
    var auto by remember { mutableStateOf(true) }
    var wifi by remember { mutableStateOf(true) }
    var frequency by remember { mutableStateOf("Haftalık") }
    var info by remember { mutableStateOf<String?>(null) }
    AuxScaffold("Yedekleme", "Verilerini koru ve arşivini taşı", back, modifier) {
        AuxCard {
            Text("Yerel arşiv", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            Text("Son yedekleme bulunamadı", color = CinethosColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Yedekleme servisi henüz bağlı değil.", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            Button(onClick = { info = "Senkronizasyon servisi sonraki aşamada bağlanacak." }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CinethosColors.Accent, contentColor = CinethosColors.Background)) { Text("Şimdi senkronize et") }
        }
        AuxSection("Otomatik yedekleme")
        AuxCard {
            ToggleRow("Otomatik bulut yedekleme", "Yedekleme servisi bağlandığında kullanılır.", auto) { auto = it }
            HorizontalDivider(color = CinethosColors.Divider)
            ToggleRow("Yalnızca Wi-Fi", "Mobil veri kullanımını önler.", wifi) { wifi = it }
            Text("Yedekleme sıklığı", color = CinethosColors.TextPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Günlük", "Haftalık", "Aylık").forEach { AuxChip(it, frequency == it) { frequency = it } } }
        }
        AuxSection("Arşiv ve aktarım")
        listOf("JSON olarak dışa aktar", "CSV olarak dışa aktar", "Yedekten geri yükle", "Letterboxd verisi içe aktar").forEach {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).clickable { info = it + " işlemi sonraki aşamada etkinleştirilecek." }.padding(14.dp)) {
                Text(it, color = CinethosColors.TextPrimary, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Text("›", color = CinethosColors.Accent, fontSize = 22.sp)
            }
        }
        Text("Geri yükleme ve içe aktarma etkinleştirildiğinde önizleme ve onay sunulacaktır.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
    }
    info?.let { AlertDialog(onDismissRequest = { info = null }, title = { Text("Bilgi") }, text = { Text(it) }, confirmButton = { TextButton(onClick = { info = null }) { Text("Tamam") } }) }
}

@Composable
private fun ToggleRow(title: String, description: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = CinethosColors.TextSecondary, fontSize = 10.sp)
        }
        Switch(checked, change, colors = SwitchDefaults.colors(checkedThumbColor = CinethosColors.Background, checkedTrackColor = CinethosColors.Accent))
    }
}

@Composable
private fun SettingsPage(back: () -> Unit, modifier: Modifier) {
    var dark by remember { mutableStateOf(true) }
    var reminders by remember { mutableStateOf(true) }
    var recs by remember { mutableStateOf(true) }
    var summary by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("Türkçe") }
    AuxScaffold("Ayarlar", "Cinethos deneyimini düzenle", back, modifier) {
        AuxSection("Görünüm ve deneyim")
        AuxCard {
            ToggleRow("Koyu tema", "Sinematik koyu görünüm", dark) { dark = it }
            HorizontalDivider(color = CinethosColors.Divider)
            Text("Uygulama dili", color = CinethosColors.TextPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Türkçe", "English").forEach { AuxChip(it, language == it) { language = it } } }
            Text("Poster kalitesi", color = CinethosColors.TextPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AuxChip("Standart", true); AuxChip("Yüksek") }
        }
        AuxSection("Bildirimler")
        AuxCard {
            ToggleRow("İzleme hatırlatıcıları", "Planladığın yapımlar için", reminders) { reminders = it }
            HorizontalDivider(color = CinethosColors.Divider)
            ToggleRow("Öneri güncellemeleri", "Yeni kişisel seçkiler", recs) { recs = it }
            HorizontalDivider(color = CinethosColors.Divider)
            ToggleRow("Haftalık zevk özeti", "İzleme alışkanlıklarının özeti", summary) { summary = it }
        }
        AuxSection("Veri ve gizlilik")
        listOf("Veri arşivini dışa aktar", "Önbelleği temizle", "Gizlilik politikası", "Kullanım koşulları").forEach {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).padding(14.dp)) { Text(it, color = CinethosColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("›", color = CinethosColors.TextSecondary) }
        }
        Text("Tercihler prototipte kalıcı kaydedilmez.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun AboutPage(back: () -> Unit, modifier: Modifier) {
    AuxScaffold("Hakkında", "Cinethos uygulaması", back, modifier) {
        AuxCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 15.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(CinethosColors.Accent, Color(0xFF49327F)))), contentAlignment = Alignment.Center) {
                    Text("C", color = Color.White, fontSize = 43.sp, fontWeight = FontWeight.Bold)
                }
                Text("Cinethos", color = CinethosColors.TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Kişisel sinema evrenin", color = CinethosColors.TextSecondary, fontSize = 12.sp)
                AuxChip("Tasarım sürümü · 0.1")
            }
        }
        AuxSection("Uygulama bilgileri")
        listOf("Sürüm" to "0.1.0 · Tasarım prototipi", "Platform" to "Android · Kotlin · Jetpack Compose", "Katalog" to "Örnek içerik verileri").forEach {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(it.first, color = CinethosColors.TextSecondary, fontSize = 12.sp); Text(it.second, color = CinethosColors.TextPrimary, fontSize = 12.sp) }
        }
        AuxSection("Bilgi ve destek")
        listOf("Açık kaynak lisansları", "Gizlilik politikası", "Kullanım koşulları", "Geri bildirim gönder").forEach {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).padding(14.dp)) { Text(it, color = CinethosColors.TextPrimary, modifier = Modifier.weight(1f), fontSize = 13.sp); Text("›", color = CinethosColors.TextSecondary) }
        }
        Text("Sürüm, lisans ve veri kaynağı bilgileri yayın öncesinde gerçek uygulama metadata'sıyla eşleştirilmelidir.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
    }
}
