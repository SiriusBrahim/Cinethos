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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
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
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class CinethosProfilePalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val accentMuted: Color = Color(0xFF9D7BFF),
    val onAccent: Color = Color(0xFF0A0C12),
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
data class ProfileFavoriteMedia(val title: String, val subtitle: String, val matchPercent: Int)
@Immutable
data class ProfileReview(val title: String, val rating: Int, val excerpt: String, val dateLabel: String)
@Immutable
data class ProfileActivity(val title: String, val description: String, val dateLabel: String)

@Immutable
data class ProfileUiState(
    val displayName: String = "Sinema Tutkunu",
    val username: String = "@cinema.tutkunu",
    val bio: String = "Atmosferi güçlü hikâyeler, zihin açan bilim kurgu ve unutulmaz karakterler.",
    val joinedLabel: String = "Aralık 2026’dan beri Cinethos’ta",
    val favoriteMedia: List<ProfileFavoriteMedia> = emptyList(),
    val recentReviews: List<ProfileReview> = emptyList(),
    val activityHighlights: List<ProfileActivity> = emptyList(),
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
    val favorites = listOf(
        ProfileFavoriteMedia("Interstellar", "2014 · Film", 98),
        ProfileFavoriteMedia("Arrival", "2016 · Film", 96),
        ProfileFavoriteMedia("Dark", "2017 · Dizi", 94)
    )
    val reviews = listOf(
        ProfileReview("Dune: Part Two", 9, "Görsel anlatımı ve ses tasarımıyla uzun süre etkisinden çıkamadığım bir deneyim.", "2 gün önce"),
        ProfileReview("Arrival", 10, "Bilim kurguyu duygusal ve düşünsel açıdan kusursuz bir dengede buluşturuyor.", "1 hafta önce")
    )
    val activities = listOf(
        ProfileActivity("Yeni bir kilometre taşı", "40 yapımı tamamladın. Sinema arşivin büyümeye devam ediyor.", "Bu hafta"),
        ProfileActivity("Zevk profilin güncellendi", "Bilim Kurgu ve Gizem türleri öne çıkıyor.", "Son güncelleme")
    )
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
        favoriteMedia = favorites,
        recentReviews = reviews,
        activityHighlights = activities,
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
            favoriteMedia = SampleProfileData.favorites,
            recentReviews = SampleProfileData.reviews,
            activityHighlights = SampleProfileData.activities,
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
    onMediaClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    profileDisplayName: String = "Sinema Tutkunu",
    profileUsername: String = "@cinema.tutkunu",
    profileBio: String = "Atmosferi güçlü hikâyeler, zihin açan bilim kurgu ve unutulmaz karakterler.",
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CinethosProfileScreen(
        state = state.copy(displayName = profileDisplayName, username = profileUsername, bio = profileBio),
        onRetry = viewModel::retry,
        onMediaClick = onMediaClick,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
fun CinethosProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit = {},
    onMediaClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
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

    CinethosResponsiveRoot(
        modifier = modifier.background(palette.background).testTag("screen-profile"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { layout ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            state.isLoading -> item(key = "profile_loading") {
                CinethosStatusPanel(CinethosStatusKind.LOADING, "Profilin hazırlanıyor", "Zevk profilin ve izleme istatistiklerin yükleniyor.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
            state.errorMessage != null -> item(key = "profile_error") {
                CinethosStatusPanel(CinethosStatusKind.ERROR, "Profil açılamadı", state.errorMessage, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), "Yeniden Dene", onRetry)
            }
            state.tasteTraits.isEmpty() && state.genreStats.isEmpty() && state.monthlyStats.isEmpty() &&
                state.favoriteMedia.isEmpty() && state.recentReviews.isEmpty() && state.activityHighlights.isEmpty() &&
                state.completedCount == 0 && state.totalWatchHours <= 0f -> item(key = "profile_empty") {
                CinethosStatusPanel(CinethosStatusKind.EMPTY, "Profilin henüz oluşmadı", "İzlediğin yapımları ve puanlarını ekledikçe sinema zevkin burada görünmeye başlayacak.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
            else -> {
        item(key = "profile_header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Profil", color = palette.textPrimary, style = CinethosTypography.Headline, letterSpacing = (-0.3).sp
                )
                Text(
                    "Zevk profilin ve izleme istatistiklerin.",
                    color = palette.textSecondary, style = CinethosTypography.LabelMedium
                )
            }
        }
        item(key = "profile_identity_card") {
            ProfileIdentityCard(state, onOpenSettings, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        if (state.favoriteMedia.isNotEmpty()) {
            item(key = "profile_favorites") {
                ProfileFavoritesSection(
                    state.favoriteMedia,
                    onMediaClick,
                    Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
                )
            }
        }
        if (state.recentReviews.isNotEmpty()) {
            item(key = "profile_reviews") {
                ProfileReviewsSection(state.recentReviews, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
        }
        if (state.activityHighlights.isNotEmpty()) {
            item(key = "profile_activity") {
                ProfileActivitySection(state.activityHighlights, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
        }
        item(key = "profile_taste_card") {
            TasteProfileCard(
                state.personaTitle, state.personaSummary, state.signatureScore,
                state.tasteTraits, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
            )
        }
        item(key = "profile_stats_summary_card") {
            StatsSummaryCard(
                state.totalWatchHours, state.completedCount, state.movieCount,
                state.tvCount, state.plannedCount, state.watchingCount,
                Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
            )
        }
        if (state.genreStats.isNotEmpty()) {
            item(key = "profile_genres_header") {
                Text(
                    "TÜRE GÖRE DAĞILIM", color = palette.textPrimary, style = CinethosTypography.LabelMedium,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
                )
            }
            items(state.genreStats.chunked(if (layout.isAtLeastMedium) 2 else 1), key = { row -> row.joinToString("|") { it.genre } }) { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { stat ->
                        val safeCount = stat.count.coerceAtLeast(0)
                        val fraction = if (maxGenreCount > 0 && safeCount > 0)
                            (safeCount.toFloat() / maxGenreCount.toFloat()).coerceIn(0f, 1f)
                        else 0f
                        GenreBarRow(
                            stat.copy(count = safeCount), fraction,
                            Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (visibleMonthlyStats.isNotEmpty()) {
            item(key = "profile_monthly_card") {
                MonthlyWatchCard(
                    activeYear, visibleMonthlyStats, maxMonthlyHours,
                    Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
                )
            }
        }
            }
        }
    }
    }
}

@Composable
private fun ProfileIdentityCard(
    state: ProfileUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProfilePalette.current
    val openSettingsLabel = stringResource(R.string.a11y_open_profile_settings)
    Column(
        modifier = modifier.fillMaxWidth().clip(CinethosShapes.Large)
            .background(Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.16f), palette.cardSurface, palette.cardSurface)))
            .border(1.dp, palette.borderSubtle, CinethosShapes.Large).padding(CinethosSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(
                Modifier.size(66.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentMuted)))
                    .border(2.dp, palette.neonCore.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.displayName.trim().firstOrNull()?.uppercase() ?: "C",
                    color = palette.onAccent,
                    style = CinethosTypography.Headline
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(state.displayName, color = palette.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold)
                Text(state.username, color = palette.accent, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Medium)
                Text(state.joinedLabel, color = palette.textSecondary, style = CinethosTypography.Caption)
            }
            androidx.compose.material3.IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = openSettingsLabel, tint = palette.textSecondary)
            }
        }
        Text(state.bio, color = palette.textSecondary, style = CinethosTypography.Secondary)
        HorizontalDivider(color = palette.borderSubtle)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ProfileIdentityMetric(state.completedCount.coerceAtLeast(0).toString(), "Tamamlanan", Modifier.weight(1f))
            ProfileIdentityMetric(state.favoriteMedia.size.toString(), "Favori", Modifier.weight(1f))
            ProfileIdentityMetric(state.recentReviews.size.toString(), "Yorum", Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileIdentityMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = palette.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.ExtraBold)
        Text(label, color = palette.textSecondary, style = CinethosTypography.Caption)
    }
}

@Composable
private fun ProfileSectionHeading(title: String, subtitle: String? = null) {
    val palette = LocalProfilePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = palette.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.55.sp)
        if (subtitle != null) Text(subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
    }
}

@Composable
private fun ProfileFavoritesSection(
    favorites: List<ProfileFavoriteMedia>,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProfilePalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        ProfileSectionHeading("FAVORİ YAPIMLAR", "Sık sık dönüp izlemek isteyeceğin seçkiler")
        favorites.forEach { media ->
            Row(
                Modifier.fillMaxWidth().clip(CinethosShapes.SmallCard).background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.SmallCard)
                    .clickable(role = Role.Button) { onMediaClick(media.title) }.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(Modifier.size(width = 48.dp, height = 62.dp).clip(CinethosShapes.Small)
                    .background(Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.65f), palette.surface))),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(media.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(media.subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
                }
                Text("%${media.matchPercent.coerceIn(0, 100)}", color = palette.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileReviewsSection(reviews: List<ProfileReview>, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        ProfileSectionHeading("SON DEĞERLENDİRMELER", "Paylaştığın son sinema notları")
        reviews.forEach { review ->
            Column(
                Modifier.fillMaxWidth().clip(CinethosShapes.Medium).background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Medium).padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(review.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text("${review.rating.coerceIn(0, 10)}/10", color = palette.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                    }
                }
                Text(review.excerpt, color = palette.textSecondary, style = CinethosTypography.Caption, lineHeight = 16.sp)
                Text(review.dateLabel, color = palette.textSecondary.copy(alpha = 0.75f), style = CinethosTypography.Caption)
            }
        }
    }
}

@Composable
private fun ProfileActivitySection(activities: List<ProfileActivity>, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        ProfileSectionHeading("AKTİVİTE & ÖNE ÇIKANLAR", "Profilindeki son gelişmeler")
        activities.forEach { activity ->
            Row(
                Modifier.fillMaxWidth().clip(CinethosShapes.Medium).background(palette.backgroundElevated)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Medium).padding(13.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top
            ) {
                Box(Modifier.size(32.dp).clip(CinethosShapes.SmallCard).background(palette.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(activity.title, color = palette.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold)
                    Text(activity.description, color = palette.textSecondary, style = CinethosTypography.Caption, lineHeight = 16.sp)
                    Text(activity.dateLabel, color = palette.accent, style = CinethosTypography.Caption)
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
            .clip(CinethosShapes.Large)
            .background(
                Brush.verticalGradient(
                    listOf(palette.accent.copy(alpha = 0.14f), palette.cardSurface, palette.cardSurface)
                )
            )
            .border(1.dp, palette.accent.copy(alpha = 0.34f), CinethosShapes.Large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(
                    "ZEVKİM", color = palette.accent, style = CinethosTypography.Caption,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp
                )
            }
            Text(
                "%$score Profil Uyumu", color = palette.neonCore,
                style = CinethosTypography.LabelMedium, fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            personaTitle, color = palette.textPrimary, style = CinethosTypography.CardTitle,
            fontWeight = FontWeight.Bold
        )
        Text(
            personaSummary, color = palette.textSecondary,
            style = CinethosTypography.Caption, lineHeight = 15.sp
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
                                trait.label, color = palette.textPrimary, style = CinethosTypography.Caption,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "%${trait.scorePercent.coerceIn(0, 100)}", color = palette.accent,
                                style = CinethosTypography.Caption, fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            Modifier.fillMaxWidth().height(5.dp)
                                .clip(CinethosShapes.Pill)
                                .background(palette.borderSubtle)
                        ) {
                            Box(
                                Modifier.fillMaxWidth(fraction).fillMaxHeight()
                                    .clip(CinethosShapes.Pill).background(palette.accent)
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
        modifier = modifier.fillMaxWidth().clip(CinethosShapes.Large)
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "İZLEME İSTATİSTİKLERİ", color = palette.textSecondary,
            style = CinethosTypography.Caption, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MiniStatCell("Film", movieCount.coerceAtLeast(0).toString(), Icons.Rounded.MovieCreation, Modifier.weight(1f))
            MiniStatCell("Dizi", tvCount.coerceAtLeast(0).toString(), Icons.Rounded.VideoLibrary, Modifier.weight(1f))
            MiniStatCell("İzlenecek", plannedCount.coerceAtLeast(0).toString(), null, Modifier.weight(1f))
            MiniStatCell("İzleniyor", watchingCount.coerceAtLeast(0).toString(), null, Modifier.weight(1f))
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
                value, color = palette.textPrimary, style = CinethosTypography.SectionTitle,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            label, color = palette.textSecondary, style = CinethosTypography.Caption,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun MiniStatCell(label: String, value: String, icon: ImageVector?, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = palette.textPrimary, style = CinethosTypography.LabelLarge, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = palette.textSecondary, modifier = Modifier.size(11.dp))
            }
            Text(label, color = palette.textSecondary, style = CinethosTypography.Caption)
        }
    }
}

@Composable
private fun GenreBarRow(stat: GenreStatItem, fraction: Float, modifier: Modifier = Modifier) {
    val palette = LocalProfilePalette.current
    val safeFraction = fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier.fillMaxWidth().clip(CinethosShapes.Medium)
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, CinethosShapes.Medium)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stat.genre, color = palette.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold)
            Text("${stat.count.coerceAtLeast(0)} yapım", color = palette.textSecondary, style = CinethosTypography.Caption)
        }
        Box(
            Modifier.fillMaxWidth().height(6.dp)
                .clip(CinethosShapes.Pill).background(palette.borderSubtle)
        ) {
            if (safeFraction > 0f) {
                Box(
                    Modifier.fillMaxWidth(safeFraction).fillMaxHeight()
                        .clip(CinethosShapes.Pill).background(palette.accent)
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
        modifier = modifier.fillMaxWidth().clip(CinethosShapes.Large)
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "$year AYLIK İZLEME SÜRESİ", color = palette.textSecondary,
            style = CinethosTypography.Caption, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp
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
                    style = CinethosTypography.Caption,
                    fontWeight = if (peak) FontWeight.Bold else FontWeight.SemiBold
                )
                Box(
                    Modifier.weight(1f).height(6.dp)
                        .clip(CinethosShapes.Pill).background(palette.borderSubtle)
                ) {
                    if (fraction > 0f) {
                        Box(
                            Modifier.fillMaxWidth(fraction).fillMaxHeight()
                                .clip(CinethosShapes.Pill)
                                .background(if (peak) palette.neonCore else palette.accent)
                        )
                    }
                }
                Text(
                    formatHoursTr(hours),
                    color = if (peak) palette.neonCore else palette.textPrimary,
                    style = CinethosTypography.Caption,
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
