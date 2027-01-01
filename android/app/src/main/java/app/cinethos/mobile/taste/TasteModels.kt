package app.cinethos.mobile.taste

import app.cinethos.mobile.R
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
    val rangeLabel: String,
    val description: String
) {
    SIGNATURE("İMZA", "%90+", "%90 ve üzeri uyum gösteren yapımlar."),
    STRONG("GÜÇLÜ", "%75–89", "%75 - %89 arası güçlü uyum gösteren yapımlar."),
    BALANCED("DENGELİ", "%55–74", "%55 - %74 arası dengeli kesişim sunan yapımlar."),
    CAUTIOUS("TEMKİNLİ", "%35–54", "%35 - %54 arası farklı bir açı sunan seçimler."),
    EXPERIMENT("DENEY", "< %35", "%35 altı konfor alanı dışı deneysel seçkiler.");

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

internal fun TasteMatchTier.titleRes(): Int = when (this) {
    TasteMatchTier.SIGNATURE -> R.string.taste_tier_signature_title
    TasteMatchTier.STRONG -> R.string.taste_tier_strong_title
    TasteMatchTier.BALANCED -> R.string.taste_tier_balanced_title
    TasteMatchTier.CAUTIOUS -> R.string.taste_tier_cautious_title
    TasteMatchTier.EXPERIMENT -> R.string.taste_tier_experiment_title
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
    val isLoadingMore: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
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
    val onOpenProfile: () -> Unit = {},
    val onRetry: () -> Unit = {}
)
