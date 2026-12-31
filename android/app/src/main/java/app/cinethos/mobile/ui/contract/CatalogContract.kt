package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi

/**
 * Screen-state contract between the Android UX layer and the N-04/N-05 data
 * workstream (Agent A).
 *
 * The UI never performs HTTP or file parsing. Agent A supplies a gateway that
 * returns explicit, honest states. Until a gateway is connected, the
 * production app injects [UnconfiguredCatalogGateway] and shows the intentional
 * "TMDB yapılandırılmadı" state instead of sample catalog data.
 */
enum class CatalogMediaType(val value: String, val label: String) {
    MOVIE("movie", "Film"),
    TV("tv", "Dizi")
}

data class CatalogFilter(
    val id: String,
    val label: String,
    /** Yayın yılı süzgeci; null tüm yıllar. */
    val year: Int? = null,
    /** En düşük TMDB puanı; null sınırsız. */
    val minVote: Double? = null
)

val DefaultCatalogFilters = listOf(
    CatalogFilter("popular", "Popüler"),
    CatalogFilter("top_rated", "En yüksek puan"),
    CatalogFilter("now_playing", "Vizyonda"),
    CatalogFilter("upcoming", "Yakında")
)

sealed interface CatalogLoadState {
    /** No request has been made yet. */
    data object Idle : CatalogLoadState

    /** A valid TMDB configuration is missing; this is an intentional empty state. */
    data class NotConfigured(
        val title: String = "TMDB kataloğu henüz bağlı değil",
        val message: String = "Uzak katalog erişimi yapılandırıldığında film ve diziler burada listelenir. Yerel kayıtların Kütüphane'de kullanılabilir."
    ) : CatalogLoadState

    data object Loading : CatalogLoadState
    data object Offline : CatalogLoadState
    data class Content(
        val items: List<MediaUi>,
        val page: Int = 1,
        val hasMore: Boolean = false,
        /** Ağ yokken önbellekten gelen veri; canlı katalog sayılmaz. */
        val fromCache: Boolean = false
    ) : CatalogLoadState
    data class Empty(val message: String = "Bu filtreyle eşleşen yapım bulunamadı.") : CatalogLoadState
    data class Error(val message: String) : CatalogLoadState
}

/**
 * Appends a later catalogue page to the rows already on screen. The first copy
 * of a key wins, so a repeated TMDB row cannot appear twice.
 */
fun appendCatalogPage(existing: List<MediaUi>, next: List<MediaUi>): List<MediaUi> =
    (existing + next).distinctBy { it.key }

/** Tür filtresi: `null` tüm kayıtları döndürür; kimlik `genre_ids` içinde aranır. */
fun filterCatalogByGenre(items: List<MediaUi>, genreId: Int?): List<MediaUi> =
    if (genreId == null) items else items.filter { genreId in it.genreIds }

/** Yıl ve en düşük puan süzgeci; sunucu sonucu için yedek istemci kontrolü. */
fun filterCatalogByYearAndVote(
    items: List<MediaUi>,
    year: Int?,
    minVote: Double?
): List<MediaUi> = items.filter { item ->
    val yearOk = year == null || item.year?.toIntOrNull() == year
    val voteOk = minVote == null || minVote <= 0.0 || (item.voteAverage ?: 0.0) >= minVote
    yearOk && voteOk
}

/**
 * HTML `HIDE_LISTED_CATEGORIES` karşılığı olan Android filtre kimlikleri.
 * Kutucuk yalnız bu listelerde görünür ve yalnız bu listelerde uygulanır;
 * kullanıcı kutucuğu göremediği bir listede süzgeç sessizce çalışmaz.
 */
val HideListedCatalogFilterIds = setOf("popular", "top_rated", "gems")

fun isHideListedAvailable(filterId: String): Boolean = filterId in HideListedCatalogFilterIds

/** HTML'in gizleme sonrası doldurduğu hedef sayfa boyutu. */
const val DISCOVER_PAGE_TARGET = 20

/**
 * Gizleme sonrası sayfa 20'nin altına düştüyse sonraki sayfa istenir, böylece
 * kullanıcı eksik bir ızgarayla kalmaz.
 */
fun shouldRequestMoreDiscoverPage(
    visibleCount: Int,
    hasMore: Boolean,
    loadingMore: Boolean,
    hideListedItems: Boolean,
    filterId: String,
    target: Int = DISCOVER_PAGE_TARGET
): Boolean = hideListedItems &&
    isHideListedAvailable(filterId) &&
    hasMore &&
    !loadingMore &&
    visibleCount < target

/**
 * "Listemdekileri Gizle" süzgeci (HTML `filterHiddenUserRegisteredItems`):
 * `hideListedItems` seçiliyse ve yapım yerel kütüphanede/kayıtlı listede
 * (tamamlandı, izlenecek, izliyorum, ilgilenmiyorum, gizli) varsa çıkarılır.
 * Varsayılan kapalıdır; kapalıyken liste değişmez.
 */
fun filterListedDiscoverItems(
    items: List<MediaUi>,
    libraryIndex: LibraryIndex,
    hideListedItems: Boolean
): List<MediaUi> =
    if (!hideListedItems) items else items.filter { item ->
        libraryIndex.resolve(item.mediaType, item.mediaId, item.title) == null
    }

sealed interface SearchLoadState {
    data object Idle : SearchLoadState
    data object NotConfigured : SearchLoadState
    data object Loading : SearchLoadState
    data object Offline : SearchLoadState
    data class Content(
        val items: List<MediaUi>,
        val page: Int = 1,
        val hasMore: Boolean = false,
        val fromCache: Boolean = false
    ) : SearchLoadState
    data class Error(val message: String) : SearchLoadState
}

/** Dizi sezon/bölüm ekranı durumu. */
sealed interface SeasonLoadState {
    data object Idle : SeasonLoadState
    data object NotConfigured : SeasonLoadState
    data object Loading : SeasonLoadState
    data object Offline : SeasonLoadState
    data class Content(
        val season: app.cinethos.mobile.domain.model.MediaSeasonDetails,
        val fromCache: Boolean = false
    ) : SeasonLoadState
    data class Error(val message: String) : SeasonLoadState
}

/** Detay ekranının TMDB detay zenginleştirme durumu. */
sealed interface DetailsLoadState {
    data object Idle : DetailsLoadState
    data object Loading : DetailsLoadState
    data object NotConfigured : DetailsLoadState
    data object Offline : DetailsLoadState
    data class Content(
        val details: app.cinethos.mobile.domain.model.MediaDetails,
        val fromCache: Boolean = false
    ) : DetailsLoadState
    data class Error(val message: String) : DetailsLoadState
}

/** Uzak özeti (benzer/önerilen satırları) ekran modeline çevirir. */
fun app.cinethos.mobile.domain.model.MediaSummary.toPreviewMediaUi(): MediaUi = MediaUi(
    key = "$mediaType:$id",
    profileId = "",
    mediaType = mediaType,
    mediaId = id.toString(),
    title = title,
    originalTitle = null,
    year = year?.toString(),
    overview = overview,
    tagline = null,
    posterPath = posterUrl,
    backdropPath = null,
    voteAverage = voteAverage,
    genres = emptyList(),
    cast = emptyList(),
    runtimeMinutes = null,
    seasonCount = null,
    watchStatus = "",
    personalRating = null,
    specialStatus = null,
    updatedAt = null,
    releaseStatus = null,
    genreIds = genreIds
)

/** Kişiselleştirilmiş öneri satırı: yapım, uyum yüzdesi ve gerekçe. */
data class RecommendationItem(
    val media: MediaUi,
    val score: Double,
    val reasons: List<String>,
    val explanation: String = reasons.joinToString(" · ")
) {
    val matchPercent: Int get() = (score * 100).toInt().coerceIn(0, 100)
    val reasonText: String get() = explanation
}

/**
 * "Sana Özel" yükleme durumu.
 *
 * `Unavailable`, bağlı bir öneri kaynağı olmadığını dürüstçe söyler; uydurma
 * sonuç üretilmez. `Content.exhausted` havuzun tükendiğini bildirir, böylece
 * "yenile" sonsuz boş çağrı yapmaz.
 */
sealed interface RecommendationLoadState {
    data object Idle : RecommendationLoadState
    data object NotConfigured : RecommendationLoadState
    data object Unavailable : RecommendationLoadState
    data object Loading : RecommendationLoadState
    data class Content(
        val items: List<RecommendationItem>,
        val exhausted: Boolean = false
    ) : RecommendationLoadState
    data class Empty(val message: String = "Bu filtreyle öneri üretilemedi.") : RecommendationLoadState
    data class Error(val message: String) : RecommendationLoadState
}

/**
 * Implemented by Agent A's TMDB source. Methods must be suspend-safe,
 * cancellation-aware and must never throw for expected network/configuration
 * failures: return the matching state instead.
 */
interface CatalogGateway {
    val isConfigured: Boolean

    /**
     * `genreId` sunucuya `with_genres` olarak gider (P2-8). `null` tüm türler.
     * Böylece dar sorgularda (gems, gizleme açık) TMDB 20 satırı doldurur ve
     * istemci tür yüzünden boş sayfa istemez.
     */
    suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        genreId: Int? = null
    ): CatalogLoadState

    /** Combined movie + TV catalogue for the explicit "Tümü" filter. */
    suspend fun discoverAll(filter: CatalogFilter, genreId: Int? = null): CatalogLoadState =
        discover(CatalogMediaType.MOVIE, filter, genreId)

    /**
     * A later catalogue page. A gateway that cannot page returns
     * [CatalogLoadState.Empty] so the UI stops asking instead of showing page
     * one twice.
     */
    suspend fun discoverPage(
        type: CatalogMediaType,
        filter: CatalogFilter,
        page: Int,
        genreId: Int? = null
    ): CatalogLoadState = if (page <= 1) discover(type, filter, genreId) else CatalogLoadState.Empty()

    /** Later page of the combined movie + TV catalogue. */
    suspend fun discoverAllPage(
        filter: CatalogFilter,
        page: Int,
        genreId: Int? = null
    ): CatalogLoadState = if (page <= 1) discoverAll(filter, genreId) else CatalogLoadState.Empty()

    suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState

    /** Uzak aramanın sonraki sayfası; desteklemeyen kaynak boş döner. */
    suspend fun searchPage(query: String, type: CatalogMediaType?, page: Int): SearchLoadState =
        if (page <= 1) search(query, type) else SearchLoadState.Idle

    /** Dizi sezon ve bölüm detayı; bağlı kaynak yoksa dürüst durum döner. */
    suspend fun season(tvId: Long, seasonNumber: Int): SeasonLoadState =
        SeasonLoadState.NotConfigured

    /**
     * Detay ekranı için TMDB detayları (kadro, ekip, türler, benzer ve
     * önerilenler). Varsayılan uygulama bağlı kaynak yok diyerek dürüst kalır.
     */
    suspend fun details(mediaType: String, id: Long): DetailsLoadState =
        DetailsLoadState.NotConfigured

    /**
     * Optional write path for a remote result. N-05 returns the persisted
     * representation once the record exists in the active profile. Until then
     * the UI surfaces the failure honestly and keeps the item as preview-only.
     */
    suspend fun addToLibrary(
        item: MediaUi,
        profileId: String,
        status: String
    ): Result<MediaUi> = Result.failure(
        UnsupportedOperationException("Uzak katalogdan kaydetme henüz bağlı değil.")
    )

    /**
     * Kişiselleştirilmiş öneriler. `seen`, önceki turlarda gösterilen
     * anahtarlardır; tekrar getirilmezler.
     */
    suspend fun forYou(
        profileId: String?,
        type: CatalogMediaType?,
        seen: Set<String> = emptySet(),
        limit: Int = 20
    ): RecommendationLoadState = RecommendationLoadState.Unavailable

    /** Detay ekranındaki "Benzer yapımlar" satırı. */
    suspend fun related(item: MediaUi, limit: Int = 10): List<MediaUi> = emptyList()
}

object UnconfiguredCatalogGateway : CatalogGateway {
    override val isConfigured: Boolean = false
    override suspend fun discover(
        type: CatalogMediaType,
        filter: CatalogFilter,
        genreId: Int?
    ): CatalogLoadState = CatalogLoadState.NotConfigured()

    override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
        SearchLoadState.NotConfigured
}

/**
 * N-04 backup contract. The UI owns file pickers, preview, confirmation and
 * progress presentation; Agent A owns URI validation, decode/encode and the
 * transactional restore.
 */
enum class BackupRestoreMode(val label: String) {
    MERGE("Birleştir"),
    REPLACE_ALL("Tümünü değiştir")
}

/**
 * MERGE önizlemesinde gösterilen çakışma: yerel canlı kayıt ile yedekteki
 * daha yeni tombstone. Yerel kayıt korunur; silme işareti uygulanmaz.
 */
data class BackupConflictInfo(
    val profileName: String?,
    val mediaKey: String,
    val localUpdatedAt: String?,
    val tombstoneDeletedAt: String
)

data class BackupPreview(
    val schemaVersion: Int,
    val profileCount: Int,
    val itemCount: Int,
    val favoriteActorCount: Int,
    val tombstoneCount: Int,
    val activeProfileName: String?,
    val exportedAt: String?,
    val conflicts: List<BackupConflictInfo> = emptyList()
)

data class BackupOutcome(
    val message: String,
    val profileCount: Int = 0,
    val itemCount: Int = 0,
    val conflictCount: Int = 0
)

interface BackupGateway {
    val isAvailable: Boolean
    suspend fun inspect(uri: String, mode: BackupRestoreMode): BackupPreview
    suspend fun export(uri: String): BackupOutcome
    suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome
}

class BackupUnavailableException(message: String) : Exception(message)
