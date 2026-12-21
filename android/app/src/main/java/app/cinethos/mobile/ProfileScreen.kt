package app.cinethos.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class CinethosProfilePalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val neonCore: Color = Color(0xFFC4B0FF),
    val textPrimary: Color = Color(0xFFF4F3F8),
    val textSecondary: Color = Color(0xFF9298A8),
    val borderSubtle: Color = Color(0xFF232B3E)
)

val LocalProfilePalette = staticCompositionLocalOf { CinethosProfilePalette() }

@Immutable
data class TasteTraitItem(val label: String, val scorePercent: Int)

@Immutable
data class GenreStatItem(val genre: String, val count: Int)

@Immutable
data class MonthlyWatchStat(
    val year: Int,
    val monthNumber: Int,
    val monthLabel: String,
    val hours: Float
)

@Immutable
data class ProfileUiState(
    val personaTitle: String = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
    val personaSummary: String = "Yoğun atmosfer, katmanlı gizem ve yüksek görsel kurgu öne çıkıyor.",
    val signatureScore: Int = 83,
    val tasteTraits: List<TasteTraitItem> = emptyList(),
    val totalWatchHours: Float = 148.5f,
    val completedCount: Int = 42,
    val plannedCount: Int = 14,
    val watchingCount: Int = 5,
    val movieCount: Int = 29,
    val tvCount: Int = 32,
    val statsYear: Int = 2026,
    val genreStats: List<GenreStatItem> = emptyList(),
    val monthlyStats: List<MonthlyWatchStat> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

private object SampleProfileData {
    val traits = listOf(
        TasteTraitItem("Atmosfer & Görsel Ton", 94),
        TasteTraitItem("Gizem & Gerilim Kurgu", 86),
        TasteTraitItem("Derin Karakter Dramı", 78)
    )
    val genres = listOf(
        GenreStatItem("Bilim Kurgu", 21),
        GenreStatItem("Gerilim", 14),
        GenreStatItem("Gizem", 11),
        GenreStatItem("Dram", 9)
    )
    val monthly = listOf(
        MonthlyWatchStat(2026, 9, "Eyl", 18.0f),
        MonthlyWatchStat(2026, 10, "Eki", 26.0f),
        MonthlyWatchStat(2026, 11, "Kas", 35.0f),
        MonthlyWatchStat(2026, 12, "Ara", 22.5f)
    )
    val previewState = ProfileUiState(
        tasteTraits = traits,
        genreStats = genres,
        monthlyStats = monthly
    )
}

private fun sanitizeHours(hours: Float): Float =
    if (!hours.isFinite() || hours <= 0f) 0f else hours

private fun formatHoursTr(hours: Float): String {
    val tenths = (sanitizeHours(hours) * 10f).roundToInt()
    val whole = tenths / 10
    val remainder = tenths % 10
    return if (remainder == 0) "$whole sa"
    else String.format(Locale("tr", "TR"), "%d,%d sa", whole, remainder)
}

class CinethosProfileViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        ProfileUiState(
            tasteTraits = SampleProfileData.traits,
            genreStats = SampleProfileData.genres,
            monthlyStats = SampleProfileData.monthly
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    fun retry() { _uiState.update { it.copy(isLoading = false, errorMessage = null) } }
    fun setLoading(loading: Boolean) { _uiState.update { it.copy(isLoading = loading) } }
    fun setError(message: String?) { _uiState.update { it.copy(errorMessage = message, isLoading = false) } }
}

@Composable
fun CinethosProfileRoute(
    viewModel: CinethosProfileViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CinethosProfileScreen(state = state, onRetry = viewModel::retry, modifier = modifier)
}

@Composable
fun CinethosProfileScreen(state: ProfileUiState, onRetry: () -> Unit = {}, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    val maxGenreCount = remember(state.genreStats) {
        state.genreStats.maxOfOrNull { it.count.coerceAtLeast(0) } ?: 0
    }
    val activeYear = state.statsYear
    val visibleMonthlyStats = remember(state.monthlyStats, activeYear) {
        state.monthlyStats
            .filter { it.year == activeYear && it.monthNumber in 1..12 }
            .sortedBy { it.monthNumber }
            .distinctBy { it.year to it.monthNumber }
    }
    val maxMonthlyHours = remember(visibleMonthlyStats) {
        visibleMonthlyStats.maxOfOrNull { sanitizeHours(it.hours) } ?: 0f
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            state.isLoading -> item(key = "profile_loading") {
                CinethosStatusPanel(CinethosStatusKind.LOADING, "Profilin hazırlanıyor", "Zevk profilin ve izleme istatistiklerin yükleniyor.", Modifier.padding(horizontal = 16.dp))
            }
            state.errorMessage != null -> item(key = "profile_error") {
                CinethosStatusPanel(CinethosStatusKind.ERROR, "Profil açılamadı", state.errorMessage, Modifier.padding(horizontal = 16.dp), "Yeniden Dene", onRetry)
            }
            state.tasteTraits.isEmpty() && state.genreStats.isEmpty() && state.monthlyStats.isEmpty() &&
                state.completedCount == 0 && state.totalWatchHours <= 0f -> item(key = "profile_empty") {
                CinethosStatusPanel(CinethosStatusKind.EMPTY, "Profilin henüz oluşmadı", "İzlediğin yapımları ve puanlarını ekledikçe sinema zevkin burada görünmeye başlayacak.", Modifier.padding(horizontal = 16.dp))
            }
            else -> {
        item(key = "profile_header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Profil", color = palette.textPrimary, fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp
                )
                Text(
                    "Zevk profilin ve izleme istatistiklerin.",
                    color = palette.textSecondary, fontSize = 12.sp
                )
            }
        }
        item(key = "profile_taste_card") {
            TasteProfileCard(
                state.personaTitle, state.personaSummary, state.signatureScore,
                state.tasteTraits, Modifier.padding(horizontal = 16.dp)
            )
        }
        item(key = "profile_stats_summary_card") {
            StatsSummaryCard(
                state.totalWatchHours, state.completedCount, state.movieCount,
                state.tvCount, state.plannedCount, state.watchingCount,
                Modifier.padding(horizontal = 16.dp)
            )
        }
        if (state.genreStats.isNotEmpty()) {
            item(key = "profile_genres_header") {
                Text(
                    "TÜRE GÖRE DAĞILIM", color = palette.textPrimary, fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(state.genreStats, key = { it.genre }) { stat ->
                val safeCount = stat.count.coerceAtLeast(0)
                val fraction = if (maxGenreCount > 0 && safeCount > 0)
                    (safeCount.toFloat() / maxGenreCount.toFloat()).coerceIn(0f, 1f)
                else 0f
                GenreBarRow(
                    stat.copy(count = safeCount), fraction,
                    Modifier.padding(horizontal = 16.dp)
                )
            }
        }
        if (visibleMonthlyStats.isNotEmpty()) {
            item(key = "profile_monthly_card") {
                MonthlyWatchCard(
                    activeYear, visibleMonthlyStats, maxMonthlyHours,
                    Modifier.padding(horizontal = 16.dp)
                )
            }
        }
            }
        }
    }
}

@Composable
private fun TasteProfileCard(
    personaTitle: String,
    personaSummary: String,
    signatureScore: Int,
    traits: List<TasteTraitItem>,
    modifier: Modifier = Modifier
) {
    val palette = LocalProfilePalette.current
    val score = signatureScore.coerceIn(0, 100)
    Column(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.verticalGradient(
                    listOf(palette.accent.copy(alpha = 0.14f), palette.cardSurface, palette.cardSurface)
                )
            )
            .border(1.dp, palette.accent.copy(alpha = 0.34f), RoundedCornerShape(15.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(
                    "ZEVKİM", color = palette.accent, fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp
                )
            }
            Text(
                "%$score Profil Uyumu", color = palette.neonCore,
                fontSize = 12.sp, fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            personaTitle, color = palette.textPrimary, fontSize = 15.sp,
            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Text(
            personaSummary, color = palette.textSecondary,
            fontSize = 11.sp, lineHeight = 15.sp
        )
        if (traits.isNotEmpty()) {
            HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.65f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                traits.forEach { trait ->
                    val fraction = trait.scorePercent.coerceIn(0, 100) / 100f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                trait.label, color = palette.textPrimary, fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "%${trait.scorePercent.coerceIn(0, 100)}", color = palette.accent,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            Modifier.fillMaxWidth().height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.borderSubtle)
                        ) {
                            Box(
                                Modifier.fillMaxWidth(fraction).fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp)).background(palette.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryCard(
    totalWatchHours: Float,
    completedCount: Int,
    movieCount: Int,
    tvCount: Int,
    plannedCount: Int,
    watchingCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalProfilePalette.current
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "İZLEME İSTATİSTİKLERİ", color = palette.textSecondary,
            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatMetricBlock(
                formatHoursTr(totalWatchHours), "Toplam İzleme Süresi",
                Icons.Rounded.Schedule, Modifier.weight(1f)
            )
            StatMetricBlock(
                completedCount.coerceAtLeast(0).toString(), "Tamamlanan",
                Icons.Rounded.VideoLibrary, Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.65f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniStatCell("Film", movieCount.coerceAtLeast(0).toString(), Icons.Rounded.MovieCreation)
            MiniStatCell("Dizi", tvCount.coerceAtLeast(0).toString(), Icons.Rounded.VideoLibrary)
            MiniStatCell("İzlenecek", plannedCount.coerceAtLeast(0).toString(), null)
            MiniStatCell("İzleniyor", watchingCount.coerceAtLeast(0).toString(), null)
        }
    }
}

@Composable
private fun StatMetricBlock(value: String, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = palette.accent, modifier = Modifier.size(14.dp))
            Text(
                value, color = palette.textPrimary, fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            label, color = palette.textSecondary, fontSize = 11.sp,
            lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniStatCell(label: String, value: String, icon: ImageVector?) {
    val palette = LocalProfilePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = palette.textSecondary, modifier = Modifier.size(11.dp))
            }
            Text(label, color = palette.textSecondary, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun GenreBarRow(stat: GenreStatItem, fraction: Float, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    val safeFraction = fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stat.genre, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${stat.count.coerceAtLeast(0)} yapım", color = palette.textSecondary, fontSize = 11.sp)
        }
        Box(
            Modifier.fillMaxWidth().height(6.dp)
                .clip(RoundedCornerShape(999.dp)).background(palette.borderSubtle)
        ) {
            if (safeFraction > 0f) {
                Box(
                    Modifier.fillMaxWidth(safeFraction).fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp)).background(palette.accent)
                )
            }
        }
    }
}

@Composable
private fun MonthlyWatchCard(
    year: Int,
    stats: List<MonthlyWatchStat>,
    maxHours: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalProfilePalette.current
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "$year AYLIK İZLEME SÜRESİ", color = palette.textSecondary,
            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
        )
        stats.forEach { month ->
            val hours = sanitizeHours(month.hours)
            val fraction = if (maxHours > 0f && hours > 0f) (hours / maxHours).coerceIn(0f, 1f) else 0f
            val peak = maxHours > 0f && hours >= maxHours
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    month.monthLabel,
                    color = if (peak) palette.textPrimary else palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (peak) FontWeight.Bold else FontWeight.SemiBold
                )
                Box(
                    Modifier.weight(1f).height(6.dp)
                        .clip(RoundedCornerShape(999.dp)).background(palette.borderSubtle)
                ) {
                    if (fraction > 0f) {
                        Box(
                            Modifier.fillMaxWidth(fraction).fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (peak) palette.neonCore else palette.accent)
                        )
                    }
                }
                Text(
                    formatHoursTr(hours),
                    color = if (peak) palette.neonCore else palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (peak) FontWeight.Bold else FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(name = "Profile Screen", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosProfilePreview() {
    val palette = CinethosProfilePalette()
    CompositionLocalProvider(LocalProfilePalette provides palette) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.accent,
                background = palette.background,
                surface = palette.backgroundElevated,
                onPrimary = palette.background,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary
            )
        ) {
            CinethosProfileScreen(state = SampleProfileData.previewState)
        }
    }
}
