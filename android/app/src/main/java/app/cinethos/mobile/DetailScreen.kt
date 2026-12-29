package app.cinethos.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal object DetailColors {
    val Background = Color(0xFF0A0C12)
    val BackgroundElevated = Color(0xFF121722)
    val CardSurface = Color(0xFF141824)
    val Surface = Color(0xFF1C2332)
    val Accent = Color(0xFFB8A0FF)
    val AccentSoft = Color(0xFF9D7BFF)
    val TextPrimary = Color(0xFFF4F3F8)
    val TextSecondary = Color(0xFF9298A8)
    val BorderSubtle = Color(0xFF232B3E)
}

object DetailScreenDimensions {
    val HeroHeight = 368.dp
}

object PosterCardSpecs {
    val Width = 132.dp
    val PosterHeight = 166.dp
    val OuterCorner = 14.dp
    val InnerCorner = 10.dp
    val ActionButtonSize = 32.dp
}

object CastCardSpecs {
    val Width = 118.dp
    val Height = 186.dp
    val PhotoHeight = 118.dp
    val OuterCorner = 14.dp
    val InnerCorner = 10.dp
}

enum class DetailWatchState {
    NONE, WATCHLIST, WATCHING, WATCHED;

    fun toDisplayLabel(): String = when (this) {
        NONE -> "İzleme Durumu Belirle"
        WATCHLIST -> "İzlenecekler"
        WATCHING -> "İzleniyor"
        WATCHED -> "İzlendi"
    }
}

/**
 * Beş eşleşme kategorisi:
 * Ana vurgu rengi mor tutulur; yardımcı renkler göz yormayan düşük doygunluklu tonlardadır.
 */
enum class TasteMatchCategory(
    val label: String,
    val badgeColor: Color
) {
    SIGNATURE_MATCH("Tam Zevk İmzası", DetailColors.Accent),
    STRONG_MATCH("Güçlü Uyum", Color(0xFF8FAFA5)),
    BALANCED_OVERLAP("Dengeli Kesişim", Color(0xFFB6A77C)),
    CAUTIOUS_EXPLORATION("Temkinli Keşif", Color(0xFF8EA6B8)),
    OUT_OF_TASTE_EXPERIMENT("Zevk Dışı Deney", Color(0xFFB48E96));

    companion object {
        fun fromPercent(percent: Int): TasteMatchCategory {
            val clamped = percent.coerceIn(0, 100)
            return when {
                clamped >= 90 -> SIGNATURE_MATCH
                clamped >= 75 -> STRONG_MATCH
                clamped >= 55 -> BALANCED_OVERLAP
                clamped >= 35 -> CAUTIOUS_EXPLORATION
                else -> OUT_OF_TASTE_EXPERIMENT
            }
        }
    }
}

private fun TasteMatchCategory.toPaletteColor(palette: CinethosPalette): Color = when (this) {
    TasteMatchCategory.SIGNATURE_MATCH -> palette.accent
    TasteMatchCategory.STRONG_MATCH -> palette.success
    TasteMatchCategory.BALANCED_OVERLAP -> palette.warning
    TasteMatchCategory.CAUTIOUS_EXPLORATION -> palette.accentMuted
    TasteMatchCategory.OUT_OF_TASTE_EXPERIMENT -> palette.error
}

data class StandardPosterCardUiModel(
    val title: String,
    val meta: String,
    val tmdbRating: String,
    val posterUrl: String? = null,
    val posterTop: Color,
    val posterBottom: Color,
    val tasteMatchPercent: Int? = null,
    val isSampleMatchPercent: Boolean = true,
    val relationReason: String? = null,
    val status: DetailWatchState = DetailWatchState.NONE,
    val contextLabel: String? = null
)

data class CastMemberUiModel(
    val name: String,
    val role: String,
    val photoUrl: String? = null,
    val accentTop: Color = DetailColors.Surface,
    val accentBottom: Color = DetailColors.CardSurface,
    val isFavorite: Boolean = false
)

data class TechnicalInfoUiModel(
    val country: String,
    val language: String,
    val productionCompany: String,
    val releaseDate: String
)

/**
 * Kullanıcı zevk profili modeli.
 * İleride ortak profil/tercih servisi ve Room katmanı ile beslenecektir.
 */
data class UserTasteProfileUiModel(
    val preferredGenres: Set<String> = emptySet(),
    val preferredThemes: Set<String> = emptySet(),
    val favoriteDirectors: Set<String> = emptySet(),
    val favoriteActors: Set<String> = emptySet(),
    val preferredTone: String = "Atmosferik ve derinlikli"
)

data class MediaDetailUiModel(
    val title: String,
    val formatLabel: String,
    val year: String,
    val primaryGenre: String,
    val durationOrSeasons: String,
    val tmdbRating: String,
    val imdbRating: String? = null,
    val userRating: Float? = null,
    val communityCinethosRating: String? = null,
    val tasteMatchPercent: Int,
    val isSampleMatchPercent: Boolean = true,
    val cinethosCommentOverride: String? = null,
    val genres: List<String>,
    val themes: List<String> = emptyList(),
    val directorOrCreator: String,
    val synopsis: String,
    val backdropUrl: String? = null,
    val posterTop: Color,
    val posterBottom: Color,
    val technicalInfo: TechnicalInfoUiModel,
    val cast: List<CastMemberUiModel> = emptyList(),
    val relatedItems: List<StandardPosterCardUiModel> = emptyList(),
    val initialState: DetailWatchState = DetailWatchState.NONE,
    val initialFavorite: Boolean = false
)

data class CinethosInsightContent(
    val summary: String,
    val reasons: List<String>
)

data class DetailUiState(
    val detail: MediaDetailUiModel,
    val tasteProfile: UserTasteProfileUiModel,
    val matchCategory: TasteMatchCategory,
    val insight: CinethosInsightContent,
    val watchState: DetailWatchState,
    val isFavorite: Boolean,
    val userRating: Float?,
    val cast: List<CastMemberUiModel>,
    val relatedItems: List<StandardPosterCardUiModel>,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Ortak medya durum sözleşmesi:
 * İleride uygulama genelindeki ekranlarla (Ana Sayfa, Arama, Koleksiyonlar)
 * paylaşılan merkezi durum/profil katmanına bağlanmak üzere tasarlandı.
 */
interface SharedMediaStateBridge {
    fun watchStateFor(title: String, fallback: DetailWatchState = DetailWatchState.NONE): DetailWatchState = fallback
    fun onWatchStateChanged(title: String, state: DetailWatchState) {}
    fun favoriteFor(title: String, fallback: Boolean = false): Boolean = fallback
    fun castFavoriteFor(memberName: String, fallback: Boolean = false): Boolean = fallback
    fun onFavoriteChanged(title: String, isFavorite: Boolean) {}
    fun onCastFavoriteChanged(memberName: String, isFavorite: Boolean) {}
    fun onUserRatingChanged(title: String, rating: Float?) {}
}

/** Ana Sayfa ve Detay ekranlarının ortak, oturum içi medya durumu kaynağı. */
object CinethosSharedMediaStateBridge : SharedMediaStateBridge {
    private val _watchStates = MutableStateFlow<Map<String, DetailWatchState>>(emptyMap())
    val watchStates: StateFlow<Map<String, DetailWatchState>> = _watchStates.asStateFlow()
    private val _favoriteStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _castFavoriteStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    override fun watchStateFor(title: String, fallback: DetailWatchState): DetailWatchState =
        _watchStates.value[title] ?: fallback

    override fun favoriteFor(title: String, fallback: Boolean): Boolean =
        _favoriteStates.value[title] ?: fallback

    override fun castFavoriteFor(memberName: String, fallback: Boolean): Boolean =
        _castFavoriteStates.value[memberName] ?: fallback

    override fun onWatchStateChanged(title: String, state: DetailWatchState) {
        _watchStates.update { current -> current + (title to state) }
    }

    override fun onFavoriteChanged(title: String, isFavorite: Boolean) {
        _favoriteStates.update { current -> current + (title to isFavorite) }
    }

    override fun onCastFavoriteChanged(memberName: String, isFavorite: Boolean) {
        _castFavoriteStates.update { current -> current + (memberName to isFavorite) }
    }
}

/**
 * Açıklanabilir Cinethos Yorumu ve eşleşme nedenleri üretici.
 */
object CinethosInsightGenerator {

    fun generateInsight(
        detail: MediaDetailUiModel,
        profile: UserTasteProfileUiModel,
        cast: List<CastMemberUiModel>
    ): CinethosInsightContent {
        val category = TasteMatchCategory.fromPercent(detail.tasteMatchPercent)

        val matchedGenres = detail.genres.filter { it in profile.preferredGenres }
        val matchedThemes = detail.themes.filter { it in profile.preferredThemes }
        val isDirectorMatch = detail.directorOrCreator in profile.favoriteDirectors
        val matchedCastNames = cast
            .filter { it.isFavorite || it.name in profile.favoriteActors }
            .map { it.name }

        val reasons = buildList {
            if (matchedGenres.isNotEmpty()) {
                add("${matchedGenres.take(2).joinToString(" ve ")} tercihinle örtüşüyor.")
            } else if (detail.primaryGenre.isNotBlank()) {
                add("${detail.primaryGenre} eksenindeki yapılarla tür bağı kuruyor.")
            }

            if (isDirectorMatch) {
                add("Favori yönetmenlerinden ${detail.directorOrCreator} imzasını taşıyor.")
            }

            if (matchedCastNames.isNotEmpty()) {
                add("Takip ettiğin ${matchedCastNames.take(2).joinToString(" ve ")} kadroda yer alıyor.")
            }

            if (matchedThemes.isNotEmpty()) {
                add("${matchedThemes.take(2).joinToString(" ve ")} temalarıyla zevk haritana bağlanıyor.")
            } else if (profile.preferredTone.isNotBlank()) {
                add("${profile.preferredTone} anlatım çizgisiyle uyumlu bir doku sunuyor.")
            }
        }

        val summary = detail.cinethosCommentOverride?.takeIf { it.isNotBlank() }
            ?: when (category) {
                TasteMatchCategory.SIGNATURE_MATCH ->
                    "Bu yapımın senin için güçlü bir tercih olmasının temel nedeni atmosferi, anlatım derinliği ve zevk profilinle kurduğu doğrudan bağ."

                TasteMatchCategory.STRONG_MATCH ->
                    "Ana zevk çizgini koruyan, ritmi ve tematik yapısıyla izleme geçmişine yakın duran güçlü bir seçenek."

                TasteMatchCategory.BALANCED_OVERLAP ->
                    "Aşina olduğun öğelerle farklı bir sinematografik yaklaşımı bir araya getiren dengeli bir kesişim noktası."

                TasteMatchCategory.CAUTIOUS_EXPLORATION ->
                    "Alıştığın tür ve tempo kalıplarının dışına çıkıp farklı bir bakış açısı aradığında değerlendirilebilecek bir yapım."

                TasteMatchCategory.OUT_OF_TASTE_EXPERIMENT ->
                    "Mevcut zevk profilinin belirgin dışında kalsa da farklı bir tarz denemek isteyenler için bilinçli bir sapma alanı."
            }

        return CinethosInsightContent(
            summary = summary,
            reasons = reasons.distinct().take(4)
        )
    }
}

private val sampleUserTasteProfile = UserTasteProfileUiModel(
    preferredGenres = setOf("Bilim Kurgu", "Dram", "Gizem"),
    preferredThemes = setOf("Güç", "Kimlik", "Gelecek"),
    favoriteDirectors = setOf("Denis Villeneuve", "Christopher Nolan"),
    favoriteActors = setOf("Timothée Chalamet"),
    preferredTone = "Atmosferik ve felsefi"
)

private val sampleDuneDetail = MediaDetailUiModel(
    title = "Dune: Part Two",
    formatLabel = "Film",
    year = "2024",
    primaryGenre = "Bilim Kurgu",
    durationOrSeasons = "2s 46dk",
    tmdbRating = "8.2",
    imdbRating = "8.5",
    userRating = null,
    communityCinethosRating = null,
    tasteMatchPercent = 96,
    isSampleMatchPercent = true,
    cinethosCommentOverride = null,
    genres = listOf("Bilim Kurgu", "Macera", "Dram", "Aksiyon"),
    themes = listOf("Güç", "Kimlik", "Kehanet", "İktidar", "Çöl & Ekoloji"),
    directorOrCreator = "Denis Villeneuve",
    synopsis = "Paul Atreides, ailesine yıkım getiren komployu kuranlara karşı intikam arayışındayken Chani ve Fremenler arasına katılır. Hayatının aşkı ile bildiği evrenin kaderi arasında kritik bir seçim yapmak zorundadır.",
    backdropUrl = null,
    posterTop = Color(0xFFD97706),
    posterBottom = Color(0xFF451A03),
    technicalInfo = TechnicalInfoUiModel(
        country = "ABD",
        language = "İngilizce",
        productionCompany = "Legendary Pictures",
        releaseDate = "1 Mart 2024"
    ),
    cast = listOf(
        CastMemberUiModel("Timothée Chalamet", "Paul Atreides", photoUrl = null, accentTop = Color(0xFFD97706), accentBottom = Color(0xFF451A03), isFavorite = true),
        CastMemberUiModel("Zendaya", "Chani", photoUrl = null, accentTop = Color(0xFF38BDF8), accentBottom = Color(0xFF0C4A6E)),
        CastMemberUiModel("Rebecca Ferguson", "Lady Jessica", photoUrl = null, accentTop = Color(0xFF8B5CF6), accentBottom = Color(0xFF1E1B4B)),
        CastMemberUiModel("Javier Bardem", "Stilgar", photoUrl = null, accentTop = Color(0xFF10B981), accentBottom = Color(0xFF064E3B)),
        CastMemberUiModel("Austin Butler", "Feyd-Rautha", photoUrl = null, accentTop = Color(0xFFEF4444), accentBottom = Color(0xFF450A0A))
    ),
    relatedItems = listOf(
        StandardPosterCardUiModel("Dune: Part One", "2021 • Bilim Kurgu", "7.8", posterTop = Color(0xFFD97706), posterBottom = Color(0xFF451A03), tasteMatchPercent = 96, relationReason = "Aynı evren"),
        StandardPosterCardUiModel("Blade Runner 2049", "2017 • Bilim Kurgu", "7.6", posterTop = Color(0xFFEA580C), posterBottom = Color(0xFF0F766E), tasteMatchPercent = 82, relationReason = "Aynı yönetmen"),
        StandardPosterCardUiModel("Arrival", "2016 • Bilim Kurgu", "7.6", posterTop = Color(0xFF8B5CF6), posterBottom = Color(0xFF1E1B4B), tasteMatchPercent = 66, relationReason = "Benzer atmosfer"),
        StandardPosterCardUiModel("Interstellar", "2014 • Bilim Kurgu", "8.4", posterTop = Color(0xFFCBD5E1), posterBottom = Color(0xFF1E293B), tasteMatchPercent = 44, relationReason = "Benzer temalar", status = DetailWatchState.WATCHED),
        StandardPosterCardUiModel("Mad Max: Fury Road", "2015 • Aksiyon", "7.6", posterTop = Color(0xFFEF4444), posterBottom = Color(0xFF450A0A), tasteMatchPercent = 24, relationReason = "Zevk profiline göre")
    ),
    initialState = DetailWatchState.WATCHLIST,
    initialFavorite = false
)

/**
 * Ana sayfa ve Bugün Ne İzlesem alanında kullanılan örnek katalog.
 * Her öneri kendi temel künyesiyle açılır; Dune detayının yalnızca başlığını
 * değiştiren yanıltıcı bir ortak ekran kullanılmaz.
 */
internal fun sampleDetailForTitle(title: String): MediaDetailUiModel {
    val base = when (title) {
        "Mad Max: Fury Road" -> sampleDuneDetail.copy(
            formatLabel = "Film", year = "2015", primaryGenre = "Aksiyon",
            durationOrSeasons = "2s", tmdbRating = "7.6", imdbRating = "8.1",
            tasteMatchPercent = 68, genres = listOf("Aksiyon", "Macera", "Bilim Kurgu"),
            themes = listOf("Hayatta kalma", "Özgürlük", "Kaos"),
            directorOrCreator = "George Miller",
            synopsis = "Çöküşün ardından kaynakların kıtlaştığı bir dünyada Max, Furiosa'nın özgürlük arayışına katılır. Çölün ortasında başlayan kaçış, hayatta kalma mücadelesine dönüşür.",
            posterTop = Color(0xFFFB7185), posterBottom = Color(0xFF4C0519),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Arrival" -> sampleDuneDetail.copy(
            year = "2016", primaryGenre = "Bilim Kurgu", durationOrSeasons = "1s 56dk",
            tmdbRating = "7.9", imdbRating = "7.9", tasteMatchPercent = 84,
            genres = listOf("Bilim Kurgu", "Dram", "Gizem"),
            themes = listOf("Dil", "Zaman", "İletişim"),
            directorOrCreator = "Denis Villeneuve",
            synopsis = "Dünyanın farklı noktalarına gizemli uzay araçları indiğinde dilbilimci Louise Banks, ziyaretçilerle iletişim kurmak ve gelişlerinin ardındaki amacı çözmek için görevlendirilir.",
            posterTop = Color(0xFF8B5CF6), posterBottom = Color(0xFF1E1B4B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Prisoners" -> sampleDuneDetail.copy(
            year = "2013", primaryGenre = "Gerilim", durationOrSeasons = "2s 33dk",
            tmdbRating = "8.1", imdbRating = "8.2", tasteMatchPercent = 73,
            genres = listOf("Gerilim", "Suç", "Dram"), themes = listOf("Adalet", "Vicdan", "Kayıp"),
            directorOrCreator = "Denis Villeneuve",
            synopsis = "İki küçük kızın kaybolmasının ardından bir baba, soruşturma sonuçsuz kaldıkça kendi adaletini aramaya başlar. Dedektif Loki ise gerçeğe ulaşmak için zamana karşı yarışır.",
            posterTop = Color(0xFF64748B), posterBottom = Color(0xFF0F172A),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Whiplash" -> sampleDuneDetail.copy(
            year = "2014", primaryGenre = "Dram", durationOrSeasons = "1s 47dk",
            tmdbRating = "8.5", imdbRating = "8.5", tasteMatchPercent = 71,
            genres = listOf("Dram", "Müzik"), themes = listOf("Tutku", "Mükemmeliyetçilik", "Baskı"),
            directorOrCreator = "Damien Chazelle",
            synopsis = "Genç davulcu Andrew, acımasız bir eğitmenin orkestrasına kabul edilir. Başarı tutkusu, ikili arasındaki güç mücadelesini giderek daha yıkıcı bir noktaya taşır.",
            posterTop = Color(0xFFFBBF24), posterBottom = Color(0xFF78350F),
            cast = emptyList(), relatedItems = emptyList()
        )
        "The Prestige" -> sampleDuneDetail.copy(
            year = "2006", primaryGenre = "Gizem", durationOrSeasons = "2s 10dk",
            tmdbRating = "8.2", imdbRating = "8.5", tasteMatchPercent = 65,
            genres = listOf("Gizem", "Dram", "Bilim Kurgu"), themes = listOf("Takıntı", "İllüzyon", "Rekabet"),
            directorOrCreator = "Christopher Nolan",
            synopsis = "Viktorya dönemi Londra'sında iki sihirbazın rekabeti, giderek tehlikeli bir takıntıya dönüşür. Her yeni gösteri, diğerinin sırrını çözmek için daha büyük bir bedel doğurur.",
            posterTop = Color(0xFF60A5FA), posterBottom = Color(0xFF172554),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Parasite" -> sampleDuneDetail.copy(
            year = "2019", primaryGenre = "Gerilim", durationOrSeasons = "2s 12dk",
            tmdbRating = "8.5", imdbRating = "8.5", tasteMatchPercent = 79,
            genres = listOf("Gerilim", "Dram", "Komedi"), themes = listOf("Sınıf", "Eşitsizlik", "Aile"),
            directorOrCreator = "Bong Joon-ho",
            synopsis = "İşsiz Kim ailesi, varlıklı Park ailesinin hayatına birer birer dahil olur. Kurulan düzen beklenmedik bir sırla sarsıldığında iki ailenin dünyası geri dönülmez biçimde çarpışır.",
            posterTop = Color(0xFF10B981), posterBottom = Color(0xFF064E3B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Oppenheimer" -> sampleDuneDetail.copy(
            year = "2023", primaryGenre = "Biyografi / Dram", durationOrSeasons = "3s",
            tmdbRating = "8.6", imdbRating = "8.3", tasteMatchPercent = 92,
            genres = listOf("Biyografi", "Dram", "Tarih"), themes = listOf("Bilim", "Sorumluluk", "Güç"),
            directorOrCreator = "Christopher Nolan",
            synopsis = "Fizikçi J. Robert Oppenheimer'ın Manhattan Projesi'ndeki rolü ve atom bombasının geliştirilmesinin bilim, siyaset ve kişisel vicdan üzerindeki sonuçları anlatılır.",
            posterTop = Color(0xFFF59E0B), posterBottom = Color(0xFF451A03),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Incendies" -> sampleDuneDetail.copy(
            year = "2010", primaryGenre = "Dram", durationOrSeasons = "2s 11dk",
            tmdbRating = "8.3", imdbRating = "8.3", tasteMatchPercent = 76,
            genres = listOf("Dram", "Gizem", "Savaş"), themes = listOf("Aile", "Bellek", "Kimlik"),
            directorOrCreator = "Denis Villeneuve",
            synopsis = "Annelerinin vasiyetini yerine getirmek isteyen ikizler, Orta Doğu'daki geçmişine uzanan bir yolculuğa çıkar. Ailelerinin tarihini araştırdıkça kuşaklar boyunca saklanan gerçeklerle yüzleşirler.",
            posterTop = Color(0xFFEF4444), posterBottom = Color(0xFF450A0A),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Anatomy of a Fall" -> sampleDuneDetail.copy(
            year = "2023", primaryGenre = "Gerilim", durationOrSeasons = "2s 31dk",
            tmdbRating = "7.9", imdbRating = "7.7", tasteMatchPercent = 88,
            genres = listOf("Gerilim", "Dram", "Suç"), themes = listOf("Gerçek", "Evlilik", "Adalet"),
            directorOrCreator = "Justine Triet",
            synopsis = "Bir adamın şüpheli ölümünün ardından eşi cinayetle suçlanır. Duruşma ilerledikçe çiftin ilişkisi, tanıklıklar ve gerçeğin farklı yorumları sorgulanır.",
            posterTop = Color(0xFFEF4444), posterBottom = Color(0xFF450A0A),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Interstellar" -> sampleDuneDetail.copy(
            year = "2014", primaryGenre = "Bilim Kurgu", durationOrSeasons = "2s 49dk",
            tmdbRating = "8.7", imdbRating = "8.7", tasteMatchPercent = 96,
            genres = listOf("Bilim Kurgu", "Dram", "Macera"), themes = listOf("Zaman", "Aile", "Keşif"),
            directorOrCreator = "Christopher Nolan",
            synopsis = "Dünya yaşanamaz hale gelirken bir grup astronot, insanlık için yeni bir yuva aramak üzere solucan deliğinden geçer. Cooper, keşif yolculuğunda ailesiyle kurduğu bağın sınırlarını sınar.",
            posterTop = Color(0xFFCBD5E1), posterBottom = Color(0xFF1E293B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Ex Machina" -> sampleDuneDetail.copy(
            year = "2014", primaryGenre = "Bilim Kurgu", durationOrSeasons = "1s 48dk",
            tmdbRating = "7.7", imdbRating = "7.7", tasteMatchPercent = 81,
            genres = listOf("Bilim Kurgu", "Dram", "Gizem"), themes = listOf("Yapay zekâ", "Bilinç", "Güven"),
            directorOrCreator = "Alex Garland",
            synopsis = "Genç bir programcı, izole bir araştırma merkezinde geliştirilen insansı yapay zekânın değerlendirilmesine katılır. Deney ilerledikçe kimin kimi test ettiği belirsizleşir.",
            posterTop = Color(0xFF34D399), posterBottom = Color(0xFF064E3B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Nightcrawler" -> sampleDuneDetail.copy(
            year = "2014", primaryGenre = "Gerilim", durationOrSeasons = "1s 57dk",
            tmdbRating = "7.8", imdbRating = "7.8", tasteMatchPercent = 70,
            genres = listOf("Gerilim", "Suç", "Dram"), themes = listOf("Hırs", "Medya", "Etik"),
            directorOrCreator = "Dan Gilroy",
            synopsis = "Los Angeles gecelerinde suç haberleri görüntüleyen Lou Bloom, televizyon dünyasında yükselmek için giderek daha tehlikeli ve etik dışı yöntemlere başvurur.",
            posterTop = Color(0xFF0EA5E9), posterBottom = Color(0xFF082F49),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Severance" -> sampleDuneDetail.copy(
            formatLabel = "Dizi", year = "2022", primaryGenre = "Gizem", durationOrSeasons = "2 Sezon",
            tmdbRating = "8.4", imdbRating = "8.7", tasteMatchPercent = 82,
            genres = listOf("Gizem", "Bilim Kurgu", "Dram"), themes = listOf("Hafıza", "Kimlik", "İş hayatı"),
            directorOrCreator = "Dan Erickson",
            synopsis = "Lumon Industries çalışanları, iş ve özel hayat anılarını birbirinden ayıran bir prosedürü kabul eder. Mark ve çalışma arkadaşları, şirketin ardındaki gerçeği araştırdıkça kendi kimliklerini sorgular.",
            posterTop = Color(0xFF34D399), posterBottom = Color(0xFF064E3B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Dark" -> sampleDuneDetail.copy(
            formatLabel = "Dizi", year = "2017", primaryGenre = "Gizem", durationOrSeasons = "3 Sezon",
            tmdbRating = "8.4", imdbRating = "8.7", tasteMatchPercent = 91,
            genres = listOf("Gizem", "Bilim Kurgu", "Dram"), themes = listOf("Zaman", "Kader", "Aile"),
            directorOrCreator = "Baran bo Odar & Jantje Friese",
            synopsis = "Küçük bir Alman kasabasında bir çocuğun kaybolması, dört ailenin kuşaklara yayılan sırlarını açığa çıkarır. Zaman döngüleri ve nedensellik, kasabanın geçmişini ve geleceğini birbirine bağlar.",
            posterTop = Color(0xFF6366F1), posterBottom = Color(0xFF1E1B4B),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Se7en" -> sampleDuneDetail.copy(
            year = "1995", primaryGenre = "Gerilim", durationOrSeasons = "2s 7dk",
            tmdbRating = "8.3", imdbRating = "8.6", tasteMatchPercent = 74,
            genres = listOf("Gerilim", "Suç", "Gizem"), themes = listOf("Adalet", "Kötülük", "Ahlak"),
            directorOrCreator = "David Fincher",
            synopsis = "Emekliliğine günler kalan deneyimli bir dedektif ile genç ortağı, yedi ölümcül günahı temel alan cinayetleri araştırırken şehrin karanlık yüzüyle karşılaşır.",
            posterTop = Color(0xFF475569), posterBottom = Color(0xFF0F172A),
            cast = emptyList(), relatedItems = emptyList()
        )
        "There Will Be Blood" -> sampleDuneDetail.copy(
            year = "2007", primaryGenre = "Dram", durationOrSeasons = "2s 38dk",
            tmdbRating = "8.1", imdbRating = "8.2", tasteMatchPercent = 69,
            genres = listOf("Dram"), themes = listOf("Hırs", "İnanç", "Güç"),
            directorOrCreator = "Paul Thomas Anderson",
            synopsis = "Hırslı bir petrol arayıcısının servet ve güç kazanma mücadelesi, genç bir vaizle girdiği çatışmayla kişisel bir hesaplaşmaya dönüşür.",
            posterTop = Color(0xFF92400E), posterBottom = Color(0xFF451A03),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Knives Out" -> sampleDuneDetail.copy(
            year = "2019", primaryGenre = "Gizem", durationOrSeasons = "2s 10dk",
            tmdbRating = "7.9", imdbRating = "7.9", tasteMatchPercent = 77,
            genres = listOf("Gizem", "Komedi", "Suç"), themes = listOf("Aile", "Sırlar", "Miras"),
            directorOrCreator = "Rian Johnson",
            synopsis = "Ünlü bir polisiye yazarının ölümü, birbirinden şüphelenen aile üyelerini dedektif Benoit Blanc'ın soruşturmasının merkezine taşır.",
            posterTop = Color(0xFF0EA5E9), posterBottom = Color(0xFF172554),
            cast = emptyList(), relatedItems = emptyList()
        )
        "Shutter Island" -> sampleDuneDetail.copy(
            year = "2010", primaryGenre = "Gizem", durationOrSeasons = "2s 18dk",
            tmdbRating = "8.2", imdbRating = "8.2", tasteMatchPercent = 80,
            genres = listOf("Gizem", "Gerilim", "Dram"), themes = listOf("Algı", "Bellek", "Gerçek"),
            directorOrCreator = "Martin Scorsese",
            synopsis = "Bir dedektif, izole bir adadaki hastaneden kaybolan bir hastayı araştırmak üzere görevlendirilir. Soruşturma derinleştikçe adanın ve kendi algısının güvenilirliği sorgulanır.",
            posterTop = Color(0xFF64748B), posterBottom = Color(0xFF1E293B),
            cast = emptyList(), relatedItems = emptyList()
        )
        else -> sampleDuneDetail.copy(
            title = title,
            primaryGenre = "",
            year = "",
            durationOrSeasons = "",
            tmdbRating = "",
            imdbRating = null,
            tasteMatchPercent = 0,
            isSampleMatchPercent = false,
            genres = emptyList(),
            themes = emptyList(),
            directorOrCreator = "",
            synopsis = "Bu yapımın bilgisi henüz yok.",
            cast = emptyList(),
            relatedItems = emptyList()
        )
    }
    val technicalInfo = when (title) {
        "Mad Max: Fury Road" -> TechnicalInfoUiModel("Avustralya / ABD", "İngilizce", "Kennedy Miller Mitchell", "15 Mayıs 2015")
        "Arrival" -> TechnicalInfoUiModel("ABD / Kanada", "İngilizce", "FilmNation Entertainment", "11 Kasım 2016")
        "Prisoners" -> TechnicalInfoUiModel("ABD", "İngilizce", "Alcon Entertainment", "20 Eylül 2013")
        "Whiplash" -> TechnicalInfoUiModel("ABD", "İngilizce", "Bold Films", "10 Ekim 2014")
        "The Prestige" -> TechnicalInfoUiModel("ABD / Birleşik Krallık", "İngilizce", "Syncopy", "20 Ekim 2006")
        "Parasite" -> TechnicalInfoUiModel("Güney Kore", "Korece", "Barunson E&A", "30 Mayıs 2019")
        "Oppenheimer" -> TechnicalInfoUiModel("ABD / Birleşik Krallık", "İngilizce", "Syncopy", "21 Temmuz 2023")
        "Incendies" -> TechnicalInfoUiModel("Kanada / Fransa", "Fransızca / Arapça", "TS Productions", "17 Eylül 2010")
        "Anatomy of a Fall" -> TechnicalInfoUiModel("Fransa", "Fransızca / İngilizce", "Les Films Pelleas", "23 Ağustos 2023")
        "Interstellar" -> TechnicalInfoUiModel("ABD / Birleşik Krallık", "İngilizce", "Syncopy", "7 Kasım 2014")
        "Ex Machina" -> TechnicalInfoUiModel("Birleşik Krallık", "İngilizce", "DNA Films", "21 Ocak 2015")
        "Nightcrawler" -> TechnicalInfoUiModel("ABD", "İngilizce", "Bold Films", "31 Ekim 2014")
        "Severance" -> TechnicalInfoUiModel("ABD", "İngilizce", "Endeavor Content", "18 Şubat 2022")
        "Dark" -> TechnicalInfoUiModel("Almanya", "Almanca", "Wiedemann & Berg Television", "1 Aralık 2017")
        "Se7en" -> TechnicalInfoUiModel("ABD", "İngilizce", "New Line Cinema", "22 Eylül 1995")
        "There Will Be Blood" -> TechnicalInfoUiModel("ABD", "İngilizce", "Ghoulardi Film Company", "26 Aralık 2007")
        "Knives Out" -> TechnicalInfoUiModel("ABD", "İngilizce", "MRC", "27 Kasım 2019")
        "Shutter Island" -> TechnicalInfoUiModel("ABD", "İngilizce", "Phoenix Pictures", "19 Şubat 2010")
        else -> TechnicalInfoUiModel("—", "—", "—", "—")
    }
    val relatedFallback = sampleDuneDetail.relatedItems
        .filterNot { it.title.equals(title, ignoreCase = true) }
        .take(4)
        .map { it.copy(relationReason = "Zevk profiline göre") }

    return base.copy(
        title = title,
        technicalInfo = technicalInfo,
        relatedItems = base.relatedItems.ifEmpty { relatedFallback },
        initialState = CinethosSharedMediaStateBridge.watchStateFor(
            title,
            when (title) {
                "Interstellar" -> DetailWatchState.WATCHED
                "Dune: Part Two" -> DetailWatchState.WATCHLIST
                else -> DetailWatchState.NONE
            }
        )
    )
}

class CinethosDetailViewModel(
    initialDetail: MediaDetailUiModel = sampleDuneDetail,
    initialProfile: UserTasteProfileUiModel = sampleUserTasteProfile,
    private val sharedBridge: SharedMediaStateBridge? = CinethosSharedMediaStateBridge
) {
    private val _uiState = MutableStateFlow(
        DetailUiState(
            detail = initialDetail,
            tasteProfile = initialProfile,
            matchCategory = TasteMatchCategory.fromPercent(initialDetail.tasteMatchPercent),
            insight = CinethosInsightGenerator.generateInsight(
                detail = initialDetail,
                profile = initialProfile,
                cast = initialDetail.cast
            ),
            watchState = sharedBridge?.watchStateFor(initialDetail.title, initialDetail.initialState) ?: initialDetail.initialState,
            isFavorite = sharedBridge?.favoriteFor(initialDetail.title, initialDetail.initialFavorite) ?: initialDetail.initialFavorite,
            userRating = initialDetail.userRating,
            cast = initialDetail.cast.map { member ->
                member.copy(isFavorite = sharedBridge?.castFavoriteFor(member.name, member.isFavorite) ?: member.isFavorite)
            },
            relatedItems = initialDetail.relatedItems.map { item -> item.copy(status = sharedBridge?.watchStateFor(item.title, item.status) ?: item.status) }
        )
    )
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()
    fun retry() { _uiState.update { it.copy(isLoading = false, errorMessage = null) } }
    fun setLoading(loading: Boolean) { _uiState.update { it.copy(isLoading = loading) } }
    fun setError(message: String?) { _uiState.update { it.copy(errorMessage = message, isLoading = false) } }

    fun setWatchState(target: DetailWatchState) {
        _uiState.update { state ->
            sharedBridge?.onWatchStateChanged(state.detail.title, target)
            state.copy(watchState = target)
        }
    }

    fun toggleFavorite() {
        _uiState.update { state ->
            val nextFav = !state.isFavorite
            sharedBridge?.onFavoriteChanged(state.detail.title, nextFav)
            state.copy(isFavorite = nextFav)
        }
    }

    fun setUserRating(rating: Float?) {
        _uiState.update { state ->
            sharedBridge?.onUserRatingChanged(state.detail.title, rating)
            state.copy(userRating = rating)
        }
    }

    fun updateTasteMatchPercent(newPercent: Int, isSample: Boolean = false) {
        _uiState.update { state ->
            val clamped = newPercent.coerceIn(0, 100)
            val updatedDetail = state.detail.copy(
                tasteMatchPercent = clamped,
                isSampleMatchPercent = isSample
            )
            state.copy(
                detail = updatedDetail,
                matchCategory = TasteMatchCategory.fromPercent(clamped),
                insight = CinethosInsightGenerator.generateInsight(
                    detail = updatedDetail,
                    profile = state.tasteProfile,
                    cast = state.cast
                )
            )
        }
    }

    fun toggleCastFavorite(memberName: String) {
        _uiState.update { state ->
            var toggledValue = false
            val updatedCast = state.cast.map { member ->
                if (member.name == memberName) {
                    toggledValue = !member.isFavorite
                    member.copy(isFavorite = toggledValue)
                } else {
                    member
                }
            }
            sharedBridge?.onCastFavoriteChanged(memberName, toggledValue)
            state.copy(
                cast = updatedCast,
                insight = CinethosInsightGenerator.generateInsight(
                    detail = state.detail,
                    profile = state.tasteProfile,
                    cast = updatedCast
                )
            )
        }
    }

    fun updateRelatedStatus(title: String, newStatus: DetailWatchState) {
        _uiState.update { state ->
            sharedBridge?.onWatchStateChanged(title, newStatus)
            state.copy(
                relatedItems = state.relatedItems.map { item ->
                    if (item.title == title) item.copy(status = newStatus) else item
                }
            )
        }
    }
}

@Composable
private fun WatchStateDropdownContent(
    currentState: DetailWatchState,
    onSelect: (DetailWatchState) -> Unit,
    onDismiss: () -> Unit
) {
    val cinethosPalette = LocalCinethosPalette.current
val hasWatchState = currentState != DetailWatchState.NONE
    val clearColor = if (hasWatchState) cinethosPalette.error else cinethosPalette.textSecondary.copy(alpha = 0.4f)

    DetailWatchState.entries.filter { it != DetailWatchState.NONE }.forEach { option ->
        val selected = currentState == option
        val optionIcon = when (option) {
            DetailWatchState.WATCHLIST -> Icons.Rounded.Bookmark
            DetailWatchState.WATCHING -> Icons.Rounded.PlayArrow
            DetailWatchState.WATCHED -> Icons.Rounded.Check
            DetailWatchState.NONE -> Icons.Rounded.Add
        }
        DropdownMenuItem(
            text = {
                Text(
                    text = option.toDisplayLabel(),
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = optionIcon,
                    contentDescription = null,
                    tint = cinethosPalette.accent,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = {
                onSelect(option)
                onDismiss()
            }
        )
    }

    DropdownMenuItem(
        text = { Text("Durumu Temizle", color = clearColor, fontSize = 14.sp) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = clearColor,
                modifier = Modifier.size(18.dp)
            )
        },
        enabled = hasWatchState,
        onClick = {
            if (hasWatchState) {
                onSelect(DetailWatchState.NONE)
                onDismiss()
            }
        }
    )
}

@Composable
private fun DetailAmbientWaveDotBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "detailAmbientWaveDot")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "detailWavePhase"
    )
    val glowShift by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "detailGlowShift"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.20f),
                    Color(0xFF1C2332).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * glowShift, h * 0.32f),
                radius = maxOf(w, h) * 0.75f
            )
        )
        val wavePath = Path().apply {
            moveTo(0f, h * 0.55f)
            val step = (w / 24f).coerceAtLeast(12f)
            var x = 0f
            while (x <= w + step) {
                val normX = (x / w.coerceAtLeast(1f)) * 2f * PI.toFloat()
                val y = h * 0.52f + sin(normX + wavePhase) * (h * 0.12f)
                lineTo(x, y)
                x += step
            }
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent)
            )
        )
        val spacing = 14f
        val dotRadius = 1.35f
        var py = spacing
        while (py < h - spacing * 0.5f) {
            var px = spacing
            while (px < w - spacing * 0.5f) {
                val waveFactor = (sin((px / w.coerceAtLeast(1f)) * 4f + wavePhase) + 1f) * 0.5f
                val alpha = (0.06f + waveFactor * 0.14f).coerceIn(0.05f, 0.22f)
                drawCircle(
                    color = accentColor.copy(alpha = alpha),
                    radius = dotRadius,
                    center = Offset(px, py)
                )
                px += spacing
            }
            py += spacing
        }
    }
}

@Composable
private fun ApertureLensIcon(
    tint: Color,
    matchPercent: Int,
    modifier: Modifier = Modifier
) {
    val targetOpenRatio = (matchPercent.coerceIn(0, 100) / 100f)
    val openRatio by animateFloatAsState(
        targetValue = targetOpenRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "apertureOpenRatio"
    )
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "apertureTint"
    )
    val apertureTransition = rememberInfiniteTransition(label = "apertureAmbientMotion")
    val bladeRotation by apertureTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "apertureBladeRotation"
    )
    val breathing by apertureTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "apertureBreathing"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.minDimension * 0.44f
        val minHoleRadius = size.minDimension * 0.11f
        val maxHoleRadius = size.minDimension * 0.23f
        val innerHoleRadius = minHoleRadius + (maxHoleRadius - minHoleRadius) * openRatio + size.minDimension * 0.018f * breathing
        val bladeCount = 6

        val bladeSpanDeg = 64f - (openRatio * 14f)
        val rotationOffsetDeg = openRatio * 18f + bladeRotation * 0.12f

        drawCircle(
            color = animatedTint,
            radius = outerRadius,
            center = center,
            style = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round)
        )

        drawCircle(
            color = animatedTint.copy(alpha = 0.18f + (0.14f * openRatio)),
            radius = innerHoleRadius,
            center = center
        )

        for (i in 0 until bladeCount) {
            val angleDeg = i * (360f / bladeCount) + rotationOffsetDeg
            val startRad = (angleDeg * PI / 180.0)
            val endRad = ((angleDeg + bladeSpanDeg) * PI / 180.0)

            val startPoint = Offset(
                x = center.x + (innerHoleRadius * cos(startRad)).toFloat(),
                y = center.y + (innerHoleRadius * sin(startRad)).toFloat()
            )
            val outerPoint = Offset(
                x = center.x + (outerRadius * 0.94f * cos(startRad)).toFloat(),
                y = center.y + (outerRadius * 0.94f * sin(startRad)).toFloat()
            )
            val endPoint = Offset(
                x = center.x + (innerHoleRadius * cos(endRad)).toFloat(),
                y = center.y + (innerHoleRadius * sin(endRad)).toFloat()
            )

            val bladePath = Path().apply {
                moveTo(startPoint.x, startPoint.y)
                lineTo(outerPoint.x, outerPoint.y)
                lineTo(endPoint.x, endPoint.y)
                close()
            }

            drawPath(
                path = bladePath,
                color = animatedTint.copy(alpha = 0.56f - (0.14f * openRatio))
            )
        }
    }
}

@Composable
private fun CinethosInsightCard(
    category: TasteMatchCategory,
    matchPercent: Int,
    insight: CinethosInsightContent,
    isSampleMatchPercent: Boolean,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
    var showMatchInfo by remember { mutableStateOf(false) }
    LaunchedEffect(showMatchInfo) {
        if (showMatchInfo) {
            delay(2400L)
            showMatchInfo = false
        }
    }
    val animatedColor by animateColorAsState(
        targetValue = category.toPaletteColor(cinethosPalette),
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "insightCategoryColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        DetailAmbientWaveDotBackdrop(
            accentColor = animatedColor,
            modifier = Modifier.matchParentSize()
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            animatedColor.copy(alpha = 0.12f),
                            cinethosPalette.cardSurface.copy(alpha = 0.78f)
                        )
                    )
                )
                .border(1.dp, animatedColor.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ApertureLensIcon(
                    tint = animatedColor,
                    matchPercent = matchPercent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "CİNETHOS YORUMU",
                    color = animatedColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }

            AnimatedContent(
                targetState = "%$matchPercent${if (isSampleMatchPercent) " ~" else ""} – ${category.label}",
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { -it / 3 })
                        .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 3 })
                },
                label = "insightMatchHeadline"
            ) { headline ->
                Text(
                    text = headline,
                    color = animatedColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showMatchInfo = true }
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                )
            }
        }

        if (showMatchInfo) {
            Text(
                text = if (isSampleMatchPercent) {
                    "Bu oran, örnek profil verileriyle gösterilen tahmini uyum değeridir. Gerçek veriler bağlandığında kişisel izleme ve tercih verilerine göre hesaplanacaktır."
                } else {
                    "Bu oran; tür, tema, yönetmen ve oyuncu tercihlerinin yapımla örtüşmesine göre hesaplanan tahmini uyumu gösterir."
                },
                color = cinethosPalette.textSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(cinethosPalette.surface.copy(alpha = 0.9f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = insight,
            transitionSpec = {
                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 5 })
                    .togetherWith(
                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { -it / 6 }
                    )
            },
            label = "cinethosInsightContent"
        ) { currentInsight ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = currentInsight.summary,
                    color = cinethosPalette.textPrimary.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )

                if (currentInsight.reasons.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        currentInsight.reasons.forEach { reason ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "✓",
                                    color = animatedColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 18.sp
                                )
                                Text(
                                    text = reason,
                                    color = cinethosPalette.textPrimary.copy(alpha = 0.86f),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CinematicBackdropCanvas(
    backdropUrl: String?,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor.copy(alpha = 0.72f), bottomColor.copy(alpha = 0.88f), cinethosPalette.background)
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topColor.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.65f, h * 0.28f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.65f, h * 0.28f)
        )

        val horizonPath = Path().apply {
            moveTo(0f, h * 0.56f)
            quadraticTo(w * 0.34f, h * 0.42f, w * 0.68f, h * 0.52f)
            quadraticTo(w * 0.88f, h * 0.58f, w, h * 0.47f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = horizonPath,
            brush = Brush.verticalGradient(
                colors = listOf(topColor.copy(alpha = 0.42f), cinethosPalette.background)
            )
        )

        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.42f),
                0.45f to Color.Transparent,
                0.78f to cinethosPalette.background.copy(alpha = 0.86f),
                1.0f to cinethosPalette.background
            )
        )
    }
}

@Composable
private fun RatingMetricPill(
    label: String,
    value: String,
    muted: Boolean = false,
    valueColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(cinethosPalette.cardSurface)
            .border(1.dp, cinethosPalette.divider, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = cinethosPalette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = if (muted) cinethosPalette.textSecondary else (valueColor ?: cinethosPalette.textPrimary),
            fontSize = if (muted) 12.sp else 15.sp,
            fontWeight = if (muted) FontWeight.SemiBold else FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionHierarchyRow(
    watchState: DetailWatchState,
    isFavorite: Boolean,
    onWatchStateSelect: (DetailWatchState) -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
var statusMenuExpanded by remember { mutableStateOf(false) }

    val hasWatchState = watchState != DetailWatchState.NONE
    val primaryBg = if (hasWatchState) cinethosPalette.accent else cinethosPalette.surface
    val primaryContent = if (hasWatchState) cinethosPalette.background else cinethosPalette.textPrimary
    val primaryBorder = if (hasWatchState) cinethosPalette.accent else cinethosPalette.divider

    val primaryIcon = when (watchState) {
        DetailWatchState.NONE -> Icons.Rounded.Add
        DetailWatchState.WATCHLIST -> Icons.Rounded.Bookmark
        DetailWatchState.WATCHING -> Icons.Rounded.PlayArrow
        DetailWatchState.WATCHED -> Icons.Rounded.Check
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primaryBg)
                    .border(1.dp, primaryBorder, RoundedCornerShape(12.dp))
                    .clickable { statusMenuExpanded = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    tint = primaryContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = watchState.toDisplayLabel(),
                    color = primaryContent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            DropdownMenu(
                expanded = statusMenuExpanded,
                onDismissRequest = { statusMenuExpanded = false },
                offset = DpOffset(x = 0.dp, y = 4.dp),
                shape = RoundedCornerShape(12.dp),
                containerColor = cinethosPalette.surface,
                border = BorderStroke(1.dp, cinethosPalette.divider)
            ) {
                WatchStateDropdownContent(
                    currentState = watchState,
                    onSelect = onWatchStateSelect,
                    onDismiss = { statusMenuExpanded = false }
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFavorite) cinethosPalette.accent.copy(alpha = 0.16f) else cinethosPalette.cardSurface)
                .border(
                    1.dp,
                    if (isFavorite) cinethosPalette.accent else cinethosPalette.divider,
                    RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onFavoriteClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
                tint = if (isFavorite) cinethosPalette.accent else cinethosPalette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CinethosPosterCard(
    item: StandardPosterCardUiModel,
    onClick: () -> Unit,
    onStatusChange: (DetailWatchState) -> Unit,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
var menuExpanded by remember { mutableStateOf(false) }

    val statusIcon = when (item.status) {
        DetailWatchState.NONE -> Icons.Rounded.Add
        DetailWatchState.WATCHLIST -> Icons.Rounded.Bookmark
        DetailWatchState.WATCHING -> Icons.Rounded.PlayArrow
        DetailWatchState.WATCHED -> Icons.Rounded.Check
    }

    Column(
        modifier = modifier
            .width(PosterCardSpecs.Width)
            .clip(RoundedCornerShape(PosterCardSpecs.OuterCorner))
            .background(cinethosPalette.cardSurface)
            .border(1.dp, cinethosPalette.divider, RoundedCornerShape(PosterCardSpecs.OuterCorner))
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PosterCardSpecs.PosterHeight)
                .clip(RoundedCornerShape(PosterCardSpecs.InnerCorner))
                .background(Brush.verticalGradient(colors = listOf(item.posterTop, item.posterBottom)))
        ) {
            CinethosAsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                fallbackTitle = item.title,
                fallbackTop = item.posterTop,
                fallbackBottom = item.posterBottom
            )
            item.tasteMatchPercent?.let { matchPercent ->
                val matchColor = TasteMatchCategory.fromPercent(matchPercent).toPaletteColor(cinethosPalette)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(matchColor.copy(alpha = 0.18f))
                        .border(1.dp, matchColor.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (item.isSampleMatchPercent) "%$matchPercent ~" else "%$matchPercent",
                        color = matchColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (item.tmdbRating.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${item.tmdbRating} ★",
                        color = Color(0xFFFCD34D),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            item.contextLabel?.let { label ->
                Box(Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.68f)).padding(horizontal = 6.dp, vertical = 3.dp)) {
                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(PosterCardSpecs.ActionButtonSize)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = "Durum Değiştir",
                        tint = if (item.status == DetailWatchState.NONE) Color.White else cinethosPalette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    offset = DpOffset(x = (-36).dp, y = (-8).dp),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = cinethosPalette.surface,
                    border = BorderStroke(1.dp, cinethosPalette.divider),
                    shadowElevation = 8.dp
                ) {
                    WatchStateDropdownContent(
                        currentState = item.status,
                        onSelect = onStatusChange,
                        onDismiss = { menuExpanded = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            color = cinethosPalette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.relationReason ?: item.meta,
            color = if (item.relationReason != null) cinethosPalette.accent else cinethosPalette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (item.relationReason != null) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun CastMemberCard(
    member: CastMemberUiModel,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
val initials = member.name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    val cardBorder = if (member.isFavorite) cinethosPalette.accent.copy(alpha = 0.75f) else cinethosPalette.divider

    Column(
        modifier = modifier
            .width(CastCardSpecs.Width)
            .height(CastCardSpecs.Height)
            .clip(RoundedCornerShape(CastCardSpecs.OuterCorner))
            .background(cinethosPalette.cardSurface)
            .border(1.dp, cardBorder, RoundedCornerShape(CastCardSpecs.OuterCorner))
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CastCardSpecs.PhotoHeight)
                .clip(RoundedCornerShape(CastCardSpecs.InnerCorner))
                .background(Brush.verticalGradient(listOf(member.accentTop, member.accentBottom))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = cinethosPalette.textPrimary.copy(alpha = 0.88f),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(
                        width = 1.dp,
                        color = if (member.isFavorite) cinethosPalette.accent else Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onFavoriteToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (member.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (member.isFavorite) "Favorilerden çıkar" else "Favoriye ekle",
                    tint = if (member.isFavorite) cinethosPalette.accent else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = member.name,
                color = cinethosPalette.textPrimary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = member.role,
                color = cinethosPalette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionEyebrowTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
Text(
        text = title.uppercase(),
        color = cinethosPalette.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = modifier
    )
}

@Composable
private fun TechnicalSpecRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = cinethosPalette.textSecondary,
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = cinethosPalette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinethosDetailScreen(
    viewModel: CinethosDetailViewModel = remember { CinethosDetailViewModel() },
    onBackClick: () -> Unit = {},
    onRelatedClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cinethosPalette = LocalCinethosPalette.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val detail = state.detail
    val category = state.matchCategory
    var showRatingSheet by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    var showMatchInfo by remember { mutableStateOf(false) }
    var selectedListName by remember { mutableStateOf<String?>(null) }
    var draftRating by remember(state.userRating) { mutableFloatStateOf(state.userRating ?: 8f) }

    LaunchedEffect(showMatchInfo) {
        if (showMatchInfo) {
            delay(2800L)
            showMatchInfo = false
        }
    }

    val cinethosScoreText = state.userRating?.let { "${it.toString().removeSuffix(".0")} ★" }
        ?: detail.communityCinethosRating?.takeIf { it.isNotBlank() }
        ?: "Puanlanmadı"

    val isCinethosMuted = state.userRating == null && detail.communityCinethosRating.isNullOrBlank()

    when {
        state.isLoading -> CinethosStatusPanel(
            CinethosStatusKind.LOADING, "Yapım detayları yükleniyor",
            "Hikâye, oyuncular ve sana özel eşleşme bilgileri hazırlanıyor.",
            modifier.fillMaxSize().padding(20.dp)
        )
        state.errorMessage != null -> CinethosStatusPanel(
            CinethosStatusKind.ERROR, "Yapım detayları açılamadı", state.errorMessage.orEmpty(),
            modifier.fillMaxSize().padding(20.dp), "Yeniden Dene", viewModel::retry
        )
        detail.title.isBlank() -> CinethosStatusPanel(
            CinethosStatusKind.EMPTY, "Yapım bulunamadı",
            "Bu içerik artık mevcut değil veya bağlantı geçersiz.",
            modifier.fillMaxSize().padding(20.dp), "Geri Dön", onBackClick
        )
        else -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(cinethosPalette.background)
                .pointerInput(onBackClick) {
                    var startX = 0f
                    var totalDrag = 0f
                    var backTriggered = false
                    val edgeWidth = 28.dp.toPx()
                    val backThreshold = 88.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            startX = it.x
                            totalDrag = 0f
                            backTriggered = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (startX <= edgeWidth && dragAmount > 0f && !backTriggered) {
                                totalDrag += dragAmount
                                change.consume()
                                if (totalDrag >= backThreshold) {
                                    backTriggered = true
                                    onBackClick()
                                }
                            }
                        },
                        onDragEnd = {
                            startX = 0f
                            totalDrag = 0f
                        },
                        onDragCancel = {
                            startX = 0f
                            totalDrag = 0f
                        }
                    )
                }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
        item(key = "1_backdrop_title") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DetailScreenDimensions.HeroHeight)
                    .background(Brush.verticalGradient(listOf(detail.posterTop, detail.posterBottom, cinethosPalette.background)))
            ) {
                if (!detail.backdropUrl.isNullOrBlank()) {
                    CinethosAsyncImage(
                        model = detail.backdropUrl,
                        contentDescription = "${detail.title} arka planı",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.48f), cinethosPalette.background)
                            )
                        )
                    )
                } else {
                    CinematicBackdropCanvas(
                        backdropUrl = null,
                        topColor = detail.posterTop,
                        bottomColor = detail.posterBottom
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(cinethosPalette.background.copy(alpha = 0.72f))
                            .border(1.dp, cinethosPalette.divider, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = detail.formatLabel.uppercase(),
                            color = cinethosPalette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = detail.title,
                        color = cinethosPalette.textPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(key = "2_year_duration_genre_ratings") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "${detail.year}  •  ${detail.durationOrSeasons}  •  ${detail.primaryGenre}",
                    color = cinethosPalette.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingMetricPill(
                        label = "TMDB",
                        value = "${detail.tmdbRating} ★",
                        modifier = Modifier.weight(1f)
                    )
                    detail.imdbRating?.takeIf { it.isNotBlank() }?.let { imdb ->
                        RatingMetricPill(
                            label = "IMDb",
                            value = "$imdb ★",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RatingMetricPill(
                        label = "CİNETHOS",
                        value = cinethosScoreText,
                        muted = isCinethosMuted,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                RatingMetricPill(
                    label = "SANA UYUMU · ${category.label}",
                    value = "%${detail.tasteMatchPercent}${if (detail.isSampleMatchPercent) " ~" else ""}",
                    valueColor = category.toPaletteColor(cinethosPalette),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMatchInfo = true }
                )
                if (showMatchInfo) {
                    Text(
                        text = if (detail.isSampleMatchPercent) {
                            "Bu oran örnek profil verileriyle gösterilen tahmini uyumdur. Gerçek kişisel veriler bağlandığında izleme geçmişin ve tercihlerin üzerinden hesaplanacaktır."
                        } else {
                            "Bu oran; tür, tema, yönetmen ve oyuncu tercihlerinin yapımla örtüşmesine göre hesaplanan tahmini uyumu gösterir."
                        },
                        color = cinethosPalette.textSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp)
                    )
                }
            }
        }

        item(key = "3_watch_favorite_actions") {
            Spacer(modifier = Modifier.height(14.dp))
            ActionHierarchyRow(
                watchState = state.watchState,
                isFavorite = state.isFavorite,
                onWatchStateSelect = { viewModel.setWatchState(it) },
                onFavoriteClick = { viewModel.toggleFavorite() }
            )
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(11.dp))
                        .background(cinethosPalette.cardSurface).border(1.dp, cinethosPalette.divider, RoundedCornerShape(11.dp))
                        .clickable { showRatingSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (state.userRating == null) "☆  Puanla" else "★  Puanın: " + state.userRating.toString(), color = cinethosPalette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(11.dp))
                            .background(cinethosPalette.cardSurface).border(1.dp, cinethosPalette.divider, RoundedCornerShape(11.dp))
                            .clickable { showListMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(selectedListName?.let { "✓  " + it } ?: "＋  Listeye Ekle", color = cinethosPalette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    DropdownMenu(expanded = showListMenu, onDismissRequest = { showListMenu = false }, containerColor = cinethosPalette.surface) {
                        listOf("Favorilerim", "Hafta Sonu", "Bilim Kurgu Seçkisi").forEach { listName ->
                            DropdownMenuItem(text = { Text(listName, color = cinethosPalette.textPrimary) }, onClick = { selectedListName = listName; showListMenu = false })
                        }
                    }
                }
            }
        }

        item(key = "4_genre_tags") {
            Spacer(modifier = Modifier.height(18.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(detail.genres, key = { it }) { genre ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(cinethosPalette.surface)
                            .border(1.dp, cinethosPalette.divider, RoundedCornerShape(20.dp))
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = genre,
                            color = cinethosPalette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item(key = "5_cinethos_insight") {
            Spacer(modifier = Modifier.height(22.dp))
            CinethosInsightCard(
                category = category,
                matchPercent = detail.tasteMatchPercent,
                insight = state.insight,
                isSampleMatchPercent = detail.isSampleMatchPercent
            )
        }

        item(key = "6_story_director") {
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SectionEyebrowTitle(title = "Hikâye")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = detail.synopsis,
                    color = cinethosPalette.textPrimary.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(16.dp))
                SectionEyebrowTitle(title = "Yönetmen")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = detail.directorOrCreator,
                    color = cinethosPalette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (state.cast.isNotEmpty()) {
            item(key = "7_cast") {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Oyuncular",
                    color = cinethosPalette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.cast, key = { it.name }) { member ->
                        CastMemberCard(
                            member = member,
                            onFavoriteToggle = { viewModel.toggleCastFavorite(member.name) }
                        )
                    }
                }
            }
        }

        if (detail.themes.isNotEmpty()) {
            item(key = "8_themes") {
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    SectionEyebrowTitle(title = "Tematik Bağlantılar")
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        detail.themes.forEach { theme ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cinethosPalette.cardSurface)
                                    .border(1.dp, cinethosPalette.accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = theme,
                                    color = cinethosPalette.textPrimary.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.relatedItems.isNotEmpty()) {
            item(key = "9_related") {
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = "Benzer & İlgili Yapımlar",
                    color = cinethosPalette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.relatedItems, key = { it.title }) { related ->
                        CinethosPosterCard(
                            item = related,
                            onClick = { onRelatedClick(related.title) },
                            onStatusChange = { newStatus ->
                                viewModel.updateRelatedStatus(related.title, newStatus)
                            }
                        )
                    }
                }
            }
        }

        item(key = "10_technical_info") {
            Spacer(modifier = Modifier.height(26.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cinethosPalette.cardSurface)
                    .border(1.dp, cinethosPalette.divider, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                SectionEyebrowTitle(title = "Teknik Bilgiler")
                Spacer(modifier = Modifier.height(6.dp))
                TechnicalSpecRow(label = "Ülke", value = detail.technicalInfo.country)
                TechnicalSpecRow(label = "Dil", value = detail.technicalInfo.language)
                TechnicalSpecRow(label = "Yapım Şirketi", value = detail.technicalInfo.productionCompany)
                TechnicalSpecRow(label = "Vizyon Tarihi", value = detail.technicalInfo.releaseDate)
            }
        }
            }
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 8.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(cinethosPalette.surface.copy(alpha = 0.92f))
                    .border(1.dp, cinethosPalette.divider, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri dön",
                    tint = cinethosPalette.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
    if (showRatingSheet) {
        AlertDialog(
            onDismissRequest = { showRatingSheet = false },
            containerColor = cinethosPalette.backgroundElevated,
            titleContentColor = cinethosPalette.textPrimary,
            textContentColor = cinethosPalette.textSecondary,
            title = { Text("Yapımı puanla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(draftRating.toInt().toString() + " / 10", color = cinethosPalette.accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Slider(value = draftRating, onValueChange = { draftRating = it }, valueRange = 1f..10f, steps = 8)
                    Text("Puanın kişisel değerlendirmendir.", color = cinethosPalette.textSecondary, fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.setUserRating(draftRating); showRatingSheet = false }, colors = ButtonDefaults.buttonColors(containerColor = cinethosPalette.accent, contentColor = cinethosPalette.background)) {
                    Text("Puanı kaydet")
                }
            },
            dismissButton = { TextButton(onClick = { showRatingSheet = false }) { Text("Vazgeç", color = cinethosPalette.textSecondary) } }
        )
    }
}


@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun CinethosDetailScreenPreview() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DetailColors.Accent,
            background = DetailColors.Background,
            surface = DetailColors.BackgroundElevated,
            onPrimary = DetailColors.Background,
            onBackground = DetailColors.TextPrimary,
            onSurface = DetailColors.TextPrimary
        )
    ) {
        CinethosDetailScreen()
    }
}