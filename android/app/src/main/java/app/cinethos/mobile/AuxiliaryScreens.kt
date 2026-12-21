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
    SERIES("Seriler ve Evrenler"), ACTORS("Oyuncular"), STATS("İzleme İstatistikleri"),
    OPERATIONS("İşlem Merkezi"), BACKUP("Yedekleme"), SETTINGS("Ayarlar"), ABOUT("Hakkında");

    companion object {
        fun fromSidebarLabel(label: String): AuxiliaryPage? = when (label.lowercase()) {
            "seriler ve evrenler" -> SERIES
            "oyuncular", "ilişki keşfi" -> ACTORS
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
    var actorDetail by remember { mutableStateOf(false) }
    BackHandler(enabled = seriesDetail != null || actorDetail) {
        if (seriesDetail != null) seriesDetail = null else actorDetail = false
    }
    when {
        seriesDetail != null -> SeriesDetail(seriesDetail!!, { seriesDetail = null }, onMediaClick, modifier)
        actorDetail -> ActorDetail({ actorDetail = false }, onMediaClick, modifier)
        else -> when (page) {
            AuxiliaryPage.SERIES -> SeriesOverview(onBack, { seriesDetail = it }, modifier)
            AuxiliaryPage.ACTORS -> ActorsOverview(onBack, { actorDetail = true }, modifier)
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
            Box(Modifier.size(30.dp).clip(CircleShape).background(CinethosColors.Surface), contentAlignment = Alignment.Center) {
                Text("C", color = CinethosColors.Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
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

@Composable
private fun SeriesOverview(back: () -> Unit, open: (String) -> Unit, modifier: Modifier) {
    var filter by remember { mutableStateOf("Tümü") }
    val items = listOf(Triple("Dune Evreni", "4 / 6 yapım", .67f), Triple("Yüzüklerin Efendisi", "3 / 6 yapım", .5f), Triple("Star Wars", "5 / 11 yapım", .45f), Triple("The Dark Knight", "3 / 3 yapım", 1f))
    AuxScaffold("Seriler ve Evrenler", "Bağlantılı hikâyeler ve izleme sıraları", back, modifier) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tümü", "Filmler", "Diziler", "Tamamlanan").forEach { AuxChip(it, filter == it) { filter = it } }
        }
        AuxCard {
            Text("KOLEKSİYON YOLCULUĞUN", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("4 evren keşfediyorsun", color = CinethosColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Bağlantılı yapımları doğru sırayla takip et.", color = CinethosColors.TextSecondary, fontSize = 12.sp)
        }
        AuxSection("Evrenlerin")
        items.filter { filter != "Tamamlanan" || it.third == 1f }.forEach { item ->
            AuxCard {
                Box(Modifier.fillMaxWidth().height(108.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF57457D), Color(0xFF171D2A)))), contentAlignment = Alignment.CenterStart) {
                    Column(Modifier.padding(14.dp)) {
                        Text("CINETHOS COLLECTION", color = Color(0xFFD2C4FF), fontSize = 9.sp)
                        Text(item.first, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(item.second, color = Color.White.copy(alpha = .75f), fontSize = 11.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(progress = { item.third }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape), color = CinethosColors.Accent, trackColor = CinethosColors.Surface)
                    Spacer(Modifier.width(10.dp))
                    Text((item.third * 100).toInt().toString() + "%", color = CinethosColors.Accent, fontSize = 12.sp)
                }
                Text("İzleme sırasını görüntüle  →", color = CinethosColors.Accent, fontSize = 12.sp, modifier = Modifier.clickable { open(item.first) })
            }
        }
    }
}

@Composable
private fun SeriesDetail(title: String, back: () -> Unit, openMedia: (String) -> Unit, modifier: Modifier) {
    AuxScaffold(title, "Önerilen izleme sırası", back, modifier) {
        AuxCard {
            Text("EVREN REHBERİ", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Hikâyeyi yayın sırasıyla deneyimle.", color = CinethosColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Bu sıra örnek rehberdir; izleme durumunla güncellenir.", color = CinethosColors.TextSecondary, fontSize = 11.sp)
        }
        listOf("Dune", "Dune: Part Two", "Dune: Prophecy").forEachIndexed { index, name ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(CinethosColors.CardSurface).clickable { openMedia(name) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                AuxChip((index + 1).toString(), true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (index == 2) "Dizi · 2024" else "Film · " + (2021 + index), color = CinethosColors.TextSecondary, fontSize = 11.sp)
                }
                Text("›", color = CinethosColors.Accent, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun ActorsOverview(back: () -> Unit, open: () -> Unit, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    val names = listOf("Timothée Chalamet", "Florence Pugh", "Rebecca Ferguson", "Cillian Murphy", "Zendaya")
    AuxScaffold("İlişki Keşfi", "Ortak filmografiler ve oyuncu ağın", back, modifier) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Oyuncu ara…") }, singleLine = true, shape = RoundedCornerShape(13.dp))
        AuxCard {
            Text("SİNEMA BAĞLANTILARI", color = CinethosColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Birlikte izlediğin oyuncuları ve kesişen filmografileri keşfet.", color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Örnek profil verileriyle hazırlanmıştır.", color = CinethosColors.TextSecondary, fontSize = 11.sp)
        }
        AuxCard {
            AuxSection("Kesişen filmografiler")
            Text("Florence Pugh  ↔  Timothée Chalamet", color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("2 ortak yapım · Dune evreni ve Little Women", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            HorizontalDivider(color = CinethosColors.Divider)
            Text("Cillian Murphy  ↔  Christopher Nolan", color = CinethosColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("3 ortak yapım · Yönetmen-oyuncu ilişkisi", color = CinethosColors.TextSecondary, fontSize = 11.sp)
        }
        names.filter { it.contains(query, true) }.forEachIndexed { index, name ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(CinethosColors.CardSurface).clickable(onClick = open).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF705C98), Color(0xFF242B3A)))), contentAlignment = Alignment.Center) {
                    Text(name.split(" ").map { it.take(1) }.take(2).joinToString(""), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text((5 - index).toString() + " yapım · Oyuncu", color = CinethosColors.TextSecondary, fontSize = 11.sp)
                }
                Text("›", color = CinethosColors.Accent, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun ActorDetail(back: () -> Unit, openMedia: (String) -> Unit, modifier: Modifier) {
    var showRating by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Filmler") }
    AuxScaffold("Oyuncu Profili", "Oyuncu detayları ve filmografi", back, modifier) {
        Box(Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF68528E), Color(0xFF1B2332)))), contentAlignment = Alignment.BottomStart) {
            Column(Modifier.padding(16.dp)) {
                Text("OYUNCU · YÖNETMEN", color = Color(0xFFD2C4FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Florence Pugh", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("3 Ocak 1996 · Oxford, İngiltere", color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            AuxMetric("Cinethos puanın", "8.7", "Kişisel değerlendirme", Modifier.weight(1f))
            AuxMetric("İzlediğin yapım", "8", "Filmografisinden", Modifier.weight(1f))
        }
        Button(onClick = { showRating = true }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CinethosColors.Accent, contentColor = CinethosColors.Background)) { Text("Oyuncuyu puanla") }
        AuxSection("Hakkında")
        Text("Florence Pugh, güçlü dramatik performansları ve farklı türlerdeki rolleriyle tanınan İngiliz oyuncudur. Bu biyografi tasarım aşamasında örnek içeriktir.", color = CinethosColors.TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Filmler", "Diziler").forEach { AuxChip(it, tab == it) { tab = it } } }
        (if (tab == "Filmler") listOf("Midsommar", "Little Women", "Oppenheimer", "Dune: Part Two") else listOf("The Little Drummer Girl")).forEach {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).clickable { openMedia(it) }.padding(13.dp)) {
                Text(it, color = CinethosColors.TextPrimary, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Text("Detayı aç  ›", color = CinethosColors.Accent, fontSize = 11.sp)
            }
        }
    }
    if (showRating) ActorRatingSheet { showRating = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActorRatingSheet(onDismiss: () -> Unit) {
    var rating by remember { mutableFloatStateOf(8f) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = CinethosColors.BackgroundElevated, contentColor = CinethosColors.TextPrimary) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Text("Florence Pugh'u puanla", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Performanslarını ve sende bıraktığı etkiyi değerlendir.", color = CinethosColors.TextSecondary, fontSize = 12.sp)
            Text(rating.toInt().toString() + " / 10", color = CinethosColors.Accent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Slider(rating, { rating = it }, valueRange = 1f..10f, steps = 8)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("Etkileyici", "Çok yönlü", "Favorim").forEach { AuxChip(it) } }
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), placeholder = { Text("Kişisel notun (isteğe bağlı)") }, minLines = 2)
            Button(onClick = onDismiss, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CinethosColors.Accent, contentColor = CinethosColors.Background)) { Text("Puanı kaydet") }
            Text("Bu puan örnek arayüz durumudur; kalıcı olarak kaydedilmez.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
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
