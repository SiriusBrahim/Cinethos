package app.cinethos.mobile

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
// 1. TEMA & MODELLER
// ============================================================================

@Immutable
data class CinethosTastePalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val neonCore: Color = Color(0xFFC4B0FF),
    val textPrimary: Color = Color(0xFFF4F3F8),
    val textSecondary: Color = Color(0xFF9298A8),
    val borderSubtle: Color = Color(0xFF232B3E),
    val groupFormatTitle: Color = Color(0xFFB8A0FF),
    val groupMoodTitle: Color = Color(0xFF9EA6BD),
    val groupGenreTitle: Color = Color(0xFFC4B0FF),
    val matchStrong: Color = Color(0xFFD2C4FF),
    val matchBalanced: Color = Color(0xFF9FA8C2),
    val matchCautious: Color = Color(0xFF7B8399),
    val matchExperiment: Color = Color(0xFF646C82)
)

val LocalTastePalette = staticCompositionLocalOf { CinethosTastePalette() }

enum class TasteMatchTier(
    val shortTitle: String,
    val title: String,
    val rangeLabel: String,
    val description: String
) {
    SIGNATURE("İMZA", "Tam Zevk İmzası", "%90+", "%90 ve üzeri uyum gösteren yapımlar."),
    STRONG("GÜÇLÜ", "Güçlü Uyum", "%75–89", "%75 - %89 arası güçlü uyum gösteren yapımlar."),
    BALANCED("DENGELİ", "Dengeli Kesişim", "%55–74", "%55 - %74 arası dengeli kesişim sunan yapımlar."),
    CAUTIOUS("TEMKİNLİ", "Temkinli Keşif", "%35–54", "%35 - %54 arası farklı bir açı sunan seçimler."),
    EXPERIMENT("DENEY", "Zevk Dışı Deney", "< %35", "%35 altı konfor alanı dışı deneysel seçkiler.");

    fun matches(percent: Int): Boolean {
        val clamped = percent.coerceIn(0, 100)
        return when (this) {
            SIGNATURE -> clamped >= 90
            STRONG -> clamped in 75..89
            BALANCED -> clamped in 55..74
            CAUTIOUS -> clamped in 35..54
            EXPERIMENT -> clamped < 35
        }
    }

    companion object {
        fun fromPercent(percent: Int): TasteMatchTier? {
            return entries.firstOrNull { it.matches(percent) }
        }
    }
}

enum class TasteMediaFormat(val label: String, val badgeLabel: String) {
    ALL("Tümü", ""),
    MOVIE("Filmler", "Film"),
    TV("Diziler", "Dizi")
}

enum class TasteSortOrder(val label: String) {
    MATCH_DESC("Uyum (Yüksek)"),
    MATCH_ASC("Uyum (Düşük)"),
    YEAR_DESC("En Yeni"),
    YEAR_ASC("En Eski"),
    TITLE_ASC("A–Z")
}

fun TasteMatchTier.accentColor(palette: CinethosTastePalette): Color = when (this) {
    TasteMatchTier.SIGNATURE -> palette.accent
    TasteMatchTier.STRONG -> palette.matchStrong
    TasteMatchTier.BALANCED -> palette.matchBalanced
    TasteMatchTier.CAUTIOUS -> palette.matchCautious
    TasteMatchTier.EXPERIMENT -> palette.matchExperiment
}

@Immutable
data class TasteSampleTitle(
    val id: String,
    val title: String,
    val year: String,
    val primaryGenre: String,
    val format: TasteMediaFormat = TasteMediaFormat.MOVIE,
    val matchPercent: Int,
    val posterTop: Color,
    val posterBottom: Color,
    val posterUrl: String? = null,
    val reason: String? = null,
    val matchFactors: List<String> = emptyList()
)

@Immutable
data class TasteUiState(
    val personaTitle: String = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
    val signatureScore: Int = 83,
    val signatureTraits: List<String> = emptyList(),
    val sampleTitles: List<TasteSampleTitle> = emptyList(),
    val savedMediaIds: Set<String> = emptySet(),
    val lastAddedFeedback: String? = null,
    val selectedTier: TasteMatchTier = TasteMatchTier.SIGNATURE,
    val selectedFormat: TasteMediaFormat = TasteMediaFormat.ALL,
    val selectedGenre: String? = null,
    val sortBy: TasteSortOrder = TasteSortOrder.MATCH_DESC,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false
)

@Immutable
data class TasteActions(
    val onSelectTier: (TasteMatchTier) -> Unit = {},
    val onSelectFormat: (TasteMediaFormat) -> Unit = {},
    val onSelectGenre: (String?) -> Unit = {},
    val onSelectSort: (TasteSortOrder) -> Unit = {},
    val onToggleWatchlist: (String) -> Unit = {},
    val onClearFeedback: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onMediaClick: (String) -> Unit = {},
    val onOpenProfile: () -> Unit = {}
)

// ============================================================================
// 2. ÖRNEK VERİ & VIEWMODEL
// ============================================================================

private object SampleTasteData {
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

private fun parseYearSafely(year: String): Int {
    return year.take(4).toIntOrNull() ?: Int.MIN_VALUE
}

class CinethosTasteViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        TasteUiState(
            personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
            signatureScore = 83,
            signatureTraits = SampleTasteData.defaultTraits,
            sampleTitles = SampleTasteData.sampleTitles,
            selectedTier = TasteMatchTier.SIGNATURE,
            selectedFormat = TasteMediaFormat.ALL,
            selectedGenre = null,
            sortBy = TasteSortOrder.MATCH_DESC,
            hasMore = true,
            isLoadingMore = false
        )
    )
    val uiState: StateFlow<TasteUiState> = _uiState.asStateFlow()

    private val asyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun selectTier(tier: TasteMatchTier) {
        _uiState.update { state ->
            if (state.selectedTier == tier) state
            else state.copy(selectedTier = tier, selectedGenre = null)
        }
    }

    fun selectFormat(format: TasteMediaFormat) {
        _uiState.update { state ->
            if (state.selectedFormat == format) state
            else state.copy(selectedFormat = format, selectedGenre = null)
        }
    }

    fun selectGenre(genre: String?) {
        _uiState.update { state ->
            val nextGenre = if (state.selectedGenre == genre) null else genre
            state.copy(selectedGenre = nextGenre)
        }
    }

    fun selectSort(sortOrder: TasteSortOrder) {
        _uiState.update { state ->
            if (state.sortBy == sortOrder) state else state.copy(sortBy = sortOrder)
        }
    }

    fun toggleWatchlist(mediaId: String) {
        var addedNow = false
        _uiState.update { state ->
            val alreadySaved = mediaId in state.savedMediaIds
            val updated = if (alreadySaved) state.savedMediaIds - mediaId else state.savedMediaIds + mediaId
            addedNow = !alreadySaved
            state.copy(
                savedMediaIds = updated,
                lastAddedFeedback = if (addedNow) "İzleme listene eklendi" else null
            )
        }
        if (addedNow) {
            asyncScope.launch {
                delay(1800L)
                _uiState.update { state ->
                    if (state.lastAddedFeedback == "İzleme listene eklendi") {
                        state.copy(lastAddedFeedback = null)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(lastAddedFeedback = null) }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoadingMore || !current.hasMore) return

        _uiState.update { it.copy(isLoadingMore = true) }
        asyncScope.launch {
            delay(350L)
            _uiState.update { state ->
                val existingIds = state.sampleTitles.mapTo(hashSetOf()) { it.id }
                val additions = SampleTasteData.extraPageTitles.filterNot { it.id in existingIds }
                state.copy(
                    sampleTitles = state.sampleTitles + additions,
                    hasMore = false,
                    isLoadingMore = false
                )
            }
        }
    }
}

// ============================================================================
// 3. ROUTE & SCREEN
// ============================================================================

@Composable
fun CinethosTasteRoute(
    viewModel: CinethosTasteViewModel = viewModel(),
    onMediaClick: (String) -> Unit = {},
    onToggleWatchlist: ((String) -> Unit)? = null,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnMediaClick by rememberUpdatedState(onMediaClick)
    val currentExternalToggle by rememberUpdatedState(onToggleWatchlist)
    val currentOnOpenProfile by rememberUpdatedState(onOpenProfile)

    val actions = remember(viewModel) {
        TasteActions(
            onSelectTier = viewModel::selectTier,
            onSelectFormat = viewModel::selectFormat,
            onSelectGenre = viewModel::selectGenre,
            onSelectSort = viewModel::selectSort,
            onToggleWatchlist = { id ->
                viewModel.toggleWatchlist(id)
                currentExternalToggle?.invoke(id)
            },
            onClearFeedback = viewModel::clearFeedback,
            onLoadMore = viewModel::loadMore,
            onMediaClick = { id ->
                val title = (SampleTasteData.sampleTitles + SampleTasteData.extraPageTitles)
                    .firstOrNull { it.id == id }
                    ?.title ?: id
                currentOnMediaClick(title)
            },
            onOpenProfile = { currentOnOpenProfile() }
        )
    }

    CinethosTasteScreen(
        state = state,
        actions = actions,
        modifier = modifier
    )
}

@Composable
fun CinethosTasteScreen(
    state: TasteUiState,
    actions: TasteActions = TasteActions(),
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val activeTierColor = state.selectedTier.accentColor(palette)
    var inspectedItem by remember { mutableStateOf<TasteSampleTitle?>(null) }

    LaunchedEffect(state.lastAddedFeedback) {
        if (state.lastAddedFeedback != null) {
            delay(1800L)
            actions.onClearFeedback()
        }
    }

    val tierTitles = remember(state.sampleTitles, state.selectedTier) {
        state.sampleTitles.filter { state.selectedTier.matches(it.matchPercent) }
    }

    val formatFilteredTitles = remember(tierTitles, state.selectedFormat) {
        if (state.selectedFormat == TasteMediaFormat.ALL) tierTitles
        else tierTitles.filter { it.format == state.selectedFormat }
    }

    val availableGenres = remember(formatFilteredTitles) {
        formatFilteredTitles.map { it.primaryGenre }.distinct().sorted()
    }

    val visibleTitles = remember(formatFilteredTitles, state.selectedGenre, state.sortBy) {
        val genreFiltered = state.selectedGenre?.let { selected ->
            formatFilteredTitles.filter { it.primaryGenre == selected }
        } ?: formatFilteredTitles

        when (state.sortBy) {
            TasteSortOrder.MATCH_DESC -> genreFiltered.sortedByDescending { it.matchPercent }
            TasteSortOrder.MATCH_ASC -> genreFiltered.sortedBy { it.matchPercent }
            TasteSortOrder.YEAR_DESC -> genreFiltered.sortedByDescending { parseYearSafely(it.year) }
            TasteSortOrder.YEAR_ASC -> genreFiltered.sortedBy { parseYearSafely(it.year) }
            TasteSortOrder.TITLE_ASC -> genreFiltered.sortedBy { it.title.lowercase() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "taste_page_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Zevkim",
                        color = palette.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Sinema zevkine göre keşfet.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            item(key = "taste_signature_card") {
                TasteSignatureCard(
                    personaTitle = state.personaTitle,
                    signatureScore = state.signatureScore,
                    traits = state.signatureTraits,
                    onOpenProfile = actions.onOpenProfile,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "taste_tier_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TasteMatchTier.entries, key = { it.name }) { tier ->
                        val selected = tier == state.selectedTier
                        val tierColor = tier.accentColor(palette)
                        val chipBg = if (selected) tierColor.copy(alpha = 0.18f) else palette.cardSurface.copy(alpha = 0.55f)
                        val chipBorder = if (selected) tierColor.copy(alpha = 0.75f) else palette.borderSubtle.copy(alpha = 0.45f)
                        val titleColor = if (selected) tierColor else palette.textSecondary.copy(alpha = 0.70f)
                        val rangeColor = if (selected) tierColor.copy(alpha = 0.90f) else palette.textSecondary.copy(alpha = 0.55f)

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                                .semantics {
                                    contentDescription = "${tier.title}, ${tier.rangeLabel}"
                                }
                                .clickable { actions.onSelectTier(tier) }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tier.shortTitle,
                                color = titleColor,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            Text(
                                text = tier.rangeLabel,
                                color = rangeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item(key = "taste_tier_summary") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = state.selectedTier.title,
                        color = activeTierColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = state.selectedTier.description,
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            item(key = "taste_format_filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TasteMediaFormat.entries, key = { it.name }) { format ->
                        FormatFilterPill(
                            label = format.label,
                            selected = state.selectedFormat == format,
                            accentColor = palette.accent,
                            onClick = { actions.onSelectFormat(format) }
                        )
                    }
                }
            }

            if (availableGenres.isNotEmpty()) {
                item(key = "taste_genre_filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "genre_all") {
                            FilterPill(
                                label = "Tüm Türler",
                                selected = state.selectedGenre == null,
                                activeColor = activeTierColor,
                                onClick = { actions.onSelectGenre(null) }
                            )
                        }
                        items(availableGenres, key = { it }) { genre ->
                            FilterPill(
                                label = genre,
                                selected = state.selectedGenre == genre,
                                activeColor = activeTierColor,
                                onClick = { actions.onSelectGenre(genre) }
                            )
                        }
                    }
                }
            }

            item(key = "taste_count_and_sort") {
                TasteCountAndSortRow(
                    count = visibleTitles.size,
                    sortBy = state.sortBy,
                    onSelectSort = actions.onSelectSort,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (visibleTitles.isEmpty()) {
                item(key = "taste_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExploreOff,
                            contentDescription = null,
                            tint = activeTierColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Bu kategoride henüz keşfedilecek yapım yok.",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Farklı bir uyum seviyesini deneyebilir veya tür filtrelerini değiştirebilirsin.",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                items(items = visibleTitles, key = { it.id }) { titleItem ->
                    val isSaved = titleItem.id in state.savedMediaIds
                    RecommendationCard(
                        item = titleItem,
                        isSaved = isSaved,
                        onClick = { actions.onMediaClick(titleItem.id) },
                        onMatchBadgeClick = { inspectedItem = titleItem },
                        onToggleWatchlist = { actions.onToggleWatchlist(titleItem.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (state.hasMore || state.isLoadingMore) {
                item(key = "taste_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.cardSurface.copy(alpha = 0.75f))
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                                    .clickable(onClick = actions.onLoadMore)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Daha Fazla Göster",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!state.lastAddedFeedback.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.backgroundElevated)
                    .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.lastAddedFeedback,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    inspectedItem?.let { item ->
        MatchBreakdownDialog(
            item = item,
            onDismiss = { inspectedItem = null }
        )
    }
}

// ============================================================================
// 4. ALT BİLEŞENLER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasteSignatureCard(
    personaTitle: String,
    signatureScore: Int,
    traits: List<String>,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val clampedScore = signatureScore.coerceIn(0, 100)
    val progressFraction = clampedScore / 100f
    val visibleTraits = traits.filter { it.isNotBlank() }.take(3)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.14f),
                        palette.cardSurface,
                        palette.cardSurface
                    )
                )
            )
            .border(1.dp, palette.accent.copy(alpha = 0.34f), RoundedCornerShape(15.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "ZEVK İMZAN",
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "%$clampedScore",
                    color = palette.neonCore,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Profil Uyumu",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.borderSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                    )
                }
            }
        }

        Text(
            text = personaTitle,
            color = palette.textPrimary,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Bold,
            minLines = 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (visibleTraits.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visibleTraits.forEach { trait ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surface.copy(alpha = 0.85f))
                            .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = trait,
                            color = palette.textPrimary.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.65f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .semantics {
                    contentDescription = "Profili düzenle"
                }
                .clickable(onClick = onOpenProfile)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "PROFİLİ DÜZENLE",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FormatFilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val bgColor = if (selected) accentColor.copy(alpha = 0.22f) else palette.cardSurface.copy(alpha = 0.70f)
    val borderColor = if (selected) accentColor else palette.borderSubtle.copy(alpha = 0.75f)
    val textColor = if (selected) palette.neonCore else palette.textSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) activeColor.copy(alpha = 0.20f) else palette.cardSurface.copy(alpha = 0.75f))
            .border(
                1.dp,
                if (selected) activeColor else palette.borderSubtle.copy(alpha = 0.75f),
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) activeColor else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun TasteCountAndSortRow(
    count: Int,
    sortBy: TasteSortOrder,
    onSelectSort: (TasteSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$count YAPIM",
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )

        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = sortBy.label,
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = palette.backgroundElevated
            ) {
                TasteSortOrder.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                color = if (option == sortBy) palette.accent else palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (option == sortBy) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectSort(option)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecommendationCard(
    item: TasteSampleTitle,
    isSaved: Boolean,
    onClick: () -> Unit,
    onMatchBadgeClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val initialLetter = item.title.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val tier = remember(item.matchPercent) {
        TasteMatchTier.fromPercent(item.matchPercent)
    }
    val matchColor = tier?.accentColor(palette) ?: palette.accent
    val clampedMatch = item.matchPercent.coerceIn(0, 100)
    var quickMenuOpen by remember { mutableStateOf(false) }

    val metaLine = remember(item.year, item.format, item.primaryGenre) {
        val parts = buildList {
            if (item.year.isNotBlank()) add(item.year)
            if (item.format.badgeLabel.isNotBlank()) add(item.format.badgeLabel)
            if (item.primaryGenre.isNotBlank()) add(item.primaryGenre)
        }
        parts.joinToString(" · ")
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardSurface)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                .semantics {
                    contentDescription = buildString {
                        append("${item.title}, $metaLine, uyum %$clampedMatch")
                        if (isSaved) append(", izleme listesinde")
                        item.reason?.let { append(", $it") }
                    }
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { quickMenuOpen = true }
                )
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(124.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(item.posterTop, item.posterBottom)))
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = initialLetter,
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!item.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = "${item.title} posteri",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(124.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.title,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(matchColor.copy(alpha = 0.14f))
                                .border(1.dp, matchColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                                .semantics {
                                    contentDescription = "Uyum yüzdesi %$clampedMatch, detayını gör"
                                }
                                .clickable(onClick = onMatchBadgeClick)
                                .padding(horizontal = 6.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = "%$clampedMatch",
                                color = matchColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = metaLine,
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!item.reason.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(13.dp)
                            )
                            Text(
                                text = item.reason,
                                color = palette.accent,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }

                    val bookmarkBg = if (isSaved) palette.accent.copy(alpha = 0.22f) else palette.surface.copy(alpha = 0.85f)
                    val bookmarkBorder = if (isSaved) palette.accent else palette.borderSubtle
                    val bookmarkIcon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bookmarkBg)
                            .border(1.dp, bookmarkBorder, RoundedCornerShape(8.dp))
                            .semantics {
                                contentDescription = if (isSaved) {
                                    "${item.title} izleme listesinde, çıkarmak için dokun"
                                } else {
                                    "${item.title} yapımını izleme listesine ekle"
                                }
                            }
                            .clickable(onClick = onToggleWatchlist),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = bookmarkIcon,
                            contentDescription = null,
                            tint = if (isSaved) palette.neonCore else palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = quickMenuOpen,
            onDismissRequest = { quickMenuOpen = false },
            containerColor = palette.backgroundElevated
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isSaved) "İzleme Listesinden Çıkar" else "İzleme Listesine Ekle",
                        color = if (isSaved) palette.accent else palette.textPrimary,
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    quickMenuOpen = false
                    onToggleWatchlist()
                }
            )
        }
    }
}

@Composable
private fun MatchBreakdownDialog(
    item: TasteSampleTitle,
    onDismiss: () -> Unit
) {
    val palette = LocalTastePalette.current
    val clampedMatch = item.matchPercent.coerceIn(0, 100)
    val tier = remember(clampedMatch) { TasteMatchTier.fromPercent(clampedMatch) }
    val tierColor = tier?.accentColor(palette) ?: palette.accent
    val factors = remember(item) {
        if (item.matchFactors.isNotEmpty()) {
            item.matchFactors
        } else {
            listOfNotNull(item.reason)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.backgroundElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "%$clampedMatch – ${tier?.title ?: "Uyum Analizi"}",
                    color = tierColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                factors.forEach { factor ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = tierColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = factor,
                            color = palette.textPrimary.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Anladım",
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ============================================================================
// 5. PREVIEW KÜMESİ
// ============================================================================

@Composable
private fun TastePreviewWrapper(content: @Composable () -> Unit) {
    val palette = CinethosTastePalette()
    CompositionLocalProvider(LocalTastePalette provides palette) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.accent,
                background = palette.background,
                surface = palette.backgroundElevated,
                onPrimary = palette.background,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary
            ),
            content = content
        )
    }
}

@Preview(name = "Taste Default", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteDefaultPreview() {
    TastePreviewWrapper {
        val vm = remember { CinethosTasteViewModel() }
        CinethosTasteRoute(viewModel = vm)
    }
}

@Preview(name = "Taste Experiment", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteExperimentPreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
                signatureScore = 83,
                signatureTraits = SampleTasteData.defaultTraits,
                sampleTitles = SampleTasteData.sampleTitles,
                selectedTier = TasteMatchTier.EXPERIMENT
            )
        )
    }
}

@Preview(name = "Taste Empty Tier", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteEmptyTierPreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
                signatureScore = 83,
                signatureTraits = SampleTasteData.defaultTraits,
                sampleTitles = SampleTasteData.sampleTitles.filter { it.matchPercent >= 55 },
                selectedTier = TasteMatchTier.EXPERIMENT
            )
        )
    }
}

@Preview(name = "Taste Empty Profile", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteEmptyProfilePreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Esnek Sinema Kâşifi",
                signatureScore = 54,
                signatureTraits = emptyList(),
                sampleTitles = emptyList(),
                selectedTier = TasteMatchTier.SIGNATURE
            )
        )
    }
}
