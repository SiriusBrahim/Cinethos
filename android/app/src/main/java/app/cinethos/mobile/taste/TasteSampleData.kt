package app.cinethos.mobile.taste

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


// ============================================================================
// 2. ÖRNEK VERİ & VIEWMODEL
// ============================================================================

internal object SampleTasteData {
    val defaultTraits = listOf(
        "Felsefi",
        "Atmosferik",
        "Zihin Açıcı"
    )

    val sampleTitles = listOf(
        // SIGNATURE (90+)
        TasteSampleTitle(
            id = "tmdb_693134",
            title = "Dune: Part Two",
            year = "2024",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 96,
            posterTop = Color(0xFFD97706),
            posterBottom = Color(0xFF451A03),
            reason = "En sevdiğin tür ve atmosfer tercihinle güçlü biçimde örtüşüyor.",
            matchFactors = listOf(
                "Bilim kurgu önceliğinle yüksek uyum.",
                "Atmosferik ve epik anlatım beklentine uyuyor."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_157336",
            title = "Interstellar",
            year = "2014",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 94,
            posterTop = Color(0xFF0F172A),
            posterBottom = Color(0xFF1E3A8A),
            reason = "Felsefi anlatım ve zihin açıcı bilim kurgu çizgisiyle uyumlu.",
            matchFactors = listOf(
                "Favori türün: Bilim Kurgu.",
                "Felsefi ve zihin açıcı kurgu eğiliminle örtüşüyor."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_70160",
            title = "Arrival",
            year = "2016",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 93,
            posterTop = Color(0xFF1E293B),
            posterBottom = Color(0xFF0F172A),
            reason = "Atmosferik yoğunluğu ve derin fikriyle zevk imzanla örtüşüyor.",
            matchFactors = listOf(
                "Bilim kurgu türünde yüksek eşleşme.",
                "Sakin ama yoğun atmosfer tercihinle uyumlu."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_70523",
            title = "Dark",
            year = "2017",
            primaryGenre = "Gizem",
            format = TasteMediaFormat.TV,
            matchPercent = 91,
            posterTop = Color(0xFF4C1D95),
            posterBottom = Color(0xFF0F172A),
            reason = "Katmanlı gizem ve güçlü atmosfer tercihinle birebir kesişiyor.",
            matchFactors = listOf(
                "Gizem ve zihin açıcı kurgu ağırlığınla uyumlu.",
                "Karanlık ve katmanlı atmosfer tercihinle örtüşüyor."
            )
        ),

        // STRONG (75-89)
        TasteSampleTitle(
            id = "tmdb_496243",
            title = "Parasite",
            year = "2019",
            primaryGenre = "Dram",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 88,
            posterTop = Color(0xFF15803D),
            posterBottom = Color(0xFF052E16),
            reason = "Çok katmanlı dram kurgusuyla öne çıkan güçlü bir uyum.",
            matchFactors = listOf(
                "Dram türünde yüksek örtüşme.",
                "Katmanlı senaryo yapısı öne çıkıyor."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_46738",
            title = "Incendies",
            year = "2010",
            primaryGenre = "Dram",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 85,
            posterTop = Color(0xFF9A3412),
            posterBottom = Color(0xFF1C1917),
            reason = "Derin karakter dramı ve sarsıcı anlatımıyla ana eksenine yakın.",
            matchFactors = listOf(
                "Dram türünde güçlü uyum puanı.",
                "Yoğun ve sarsıcı dramatik kurgu."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_335984",
            title = "Blade Runner 2049",
            year = "2017",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 84,
            posterTop = Color(0xFFEA580C),
            posterBottom = Color(0xFF0F766E),
            reason = "Görsel atmosferi ve felsefi alt metniyle zevk imzanı besliyor.",
            matchFactors = listOf(
                "Bilim Kurgu ve atmosferik ton örtüşmesi.",
                "Felsefi kimlik sorgulaması zevk profilinle uyumlu."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_152601",
            title = "Her",
            year = "2013",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 82,
            posterTop = Color(0xFFDB2777),
            posterBottom = Color(0xFF831843),
            reason = "Duygusal ve düşündürücü bilim kurgu yaklaşımıyla güçlü uyumda.",
            matchFactors = listOf(
                "Bilim kurgu ile duygusal derinliği birleştiriyor.",
                "Sakin ve düşündürücü anlatım ritmi."
            )
        ),

        // BALANCED (55-74)
        TasteSampleTitle(
            id = "tmdb_95396",
            title = "Severance",
            year = "2022",
            primaryGenre = "Gerilim",
            format = TasteMediaFormat.TV,
            matchPercent = 73,
            posterTop = Color(0xFF0F766E),
            posterBottom = Color(0xFF090D16),
            reason = "Zihin açıcı fikri ile gerilimli atmosferi dengeli biçimde birleştiriyor.",
            matchFactors = listOf(
                "Zihin açıcı konsept ile gerilim dengesi.",
                "Dizi formatında tutarlı atmosfer."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_130392",
            title = "Annihilation",
            year = "2018",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 71,
            posterTop = Color(0xFF15803D),
            posterBottom = Color(0xFF090D16),
            reason = "Bilim kurgu kökünü sürreal ve keşifçi bir tona taşıyor.",
            matchFactors = listOf(
                "Bilim kurgu türünde dengeli kesişim.",
                "Sürreal ve merak uyandıran görsel dünya."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_54344",
            title = "The Leftovers",
            year = "2014",
            primaryGenre = "Dram",
            format = TasteMediaFormat.TV,
            matchPercent = 69,
            posterTop = Color(0xFF7E22CE),
            posterBottom = Color(0xFF1E1B4B),
            reason = "Felsefi ve duygusal derinliğiyle dengeli bir dizi kesişimi.",
            matchFactors = listOf(
                "Dram ve gizem tonlarının dengeli buluşması.",
                "Felsefi alt metinlerle desteklenen hikâye."
            )
        ),

        // CAUTIOUS (35-54)
        TasteSampleTitle(
            id = "tmdb_438631",
            title = "Dune",
            year = "2021",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 48,
            posterTop = Color(0xFFD97706),
            posterBottom = Color(0xFF451A03),
            reason = "Sevdiğin evrende farklı bir tempo ve ritim sunan ara seçim.",
            matchFactors = listOf(
                "Bilim kurgu evreni ortak noktası.",
                "Ana zevk eksenine göre farklı tempo dağılımı."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_76341",
            title = "Mad Max: Fury Road",
            year = "2015",
            primaryGenre = "Aksiyon",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 42,
            posterTop = Color(0xFFDC2626),
            posterBottom = Color(0xFF450A0A),
            reason = "Yüksek tempolu aksiyonla alışkanlıklarına farklı bir açı getiriyor.",
            matchFactors = listOf(
                "Konfor alanına tempolu aksiyon alternatifi.",
                "Görsel anlatım gücü öne çıkıyor."
            )
        ),

        // EXPERIMENT (<35)
        TasteSampleTitle(
            id = "exp_9002",
            title = "The Lighthouse",
            year = "2019",
            primaryGenre = "Deneysel",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 28,
            posterTop = Color(0xFF1F2937),
            posterBottom = Color(0xFF090D16),
            reason = "Klasik anlatı kalıplarının dışına çıkan deneysel bir atmosfer.",
            matchFactors = listOf(
                "Klasik zevk kalıplarının dışında deneysel yaklaşım.",
                "Yoğun kapalı alan atmosferi."
            )
        ),
        TasteSampleTitle(
            id = "exp_9001",
            title = "Koyaanisqatsi",
            year = "1982",
            primaryGenre = "Deneysel",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 24,
            posterTop = Color(0xFF334155),
            posterBottom = Color(0xFF090D16),
            reason = "Diyalogsuz görsel-işitsel yapısıyla konfor alanının dışında bir deneyim.",
            matchFactors = listOf(
                "Diyalogsuz görsel ve müzikal kurgu.",
                "Yeni bir izleme deneyimi sunan seçki."
            )
        )
    )

    val extraPageTitles = listOf(
        TasteSampleTitle(
            id = "tmdb_62",
            title = "2001: A Space Odyssey",
            year = "1968",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 92,
            posterTop = Color(0xFF1E1B4B),
            posterBottom = Color(0xFF090D16),
            reason = "Felsefi bilim kurgu kökleriyle doğrudan örtüşen klasik.",
            matchFactors = listOf(
                "Bilim kurgu ve felsefi anlatım uyumu.",
                "Atmosferik sinema mirasıyla güçlü bağ."
            )
        ),
        TasteSampleTitle(
            id = "tmdb_27205",
            title = "Inception",
            year = "2010",
            primaryGenre = "Bilim Kurgu",
            format = TasteMediaFormat.MOVIE,
            matchPercent = 86,
            posterTop = Color(0xFF1E3A8A),
            posterBottom = Color(0xFF0F172A),
            reason = "Zihin açıcı kurgusu ve katmanlı yapısıyla güçlü uyum.",
            matchFactors = listOf(
                "Zihin açıcı kurgu eğilimiyle eşleşiyor.",
                "Bilim kurgu ve gerilim geçişleri."
            )
        )
    )
}

internal fun parseYearSafely(year: String): Int {
    return year.take(4).toIntOrNull() ?: Int.MIN_VALUE
}
