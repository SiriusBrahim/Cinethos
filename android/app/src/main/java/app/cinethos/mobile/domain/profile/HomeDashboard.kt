package app.cinethos.mobile.domain.profile

import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.domain.library.LibrarySortKey
import app.cinethos.mobile.domain.library.LibrarySorter
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Ana Sayfa panosu (Faz 4). HTML `src/modules/home/dashboard.ts`
 * `buildHomeDashboard` fonksiyonunun native karşılığıdır.
 *
 * Kurallar HTML ile aynıdır:
 * - Sayaçlar ham kayıt listesinden gelir; gizlenen/ilgilenilmeyen kayıtlar da
 *   sayılır (HTML `savedItems` filtresiz okunur). Uydurma kayıt eklenmez.
 * - Ortalama puan yalnız 0'dan büyük kişisel puanlardan hesaplanır ve tek
 *   ondalığa yuvarlanır. Puan yoksa `null`.
 * - Tahmini izleme süresi: film → `runtime`, yoksa 110 dk; dizi → izlenen
 *   bölüm × 45 dk. HTML `episode_run_time` alanını okur; Android payload'ı bu
 *   alanı `MediaUi`'ye taşımıyor, bu yüzden dizi için 45 dk sabiti kullanılır.
 * - "Devam edenler", "Son eklenenler" ve "Son aktiviteler" A4 zaman
 *   damgalarıyla sıralanır (`LibrarySort.RECENT` / `LibrarySort.ADDED`); eksik
 *   tarih sonda kalır. HTML `recentActivity` gibi tüm durumlar dahildir.
 */
const val MOVIE_MINUTES_FALLBACK = 110
const val TV_MINUTES_PER_EPISODE_FALLBACK = 45

data class HomeStats(
    val total: Int,
    val movies: Int,
    val shows: Int,
    val watching: Int,
    val watchlist: Int,
    val completed: Int,
    val rated: Int,
    val averageRating: Double?,
    val estimatedMinutes: Int
)

data class HomeDashboard(
    val stats: HomeStats,
    val continueWatching: List<MediaUi>,
    val recentlyAdded: List<MediaUi>,
    val recentActivity: List<MediaUi> = emptyList()
) {
    val hasLibrary: Boolean get() = stats.total > 0
}

/** Varsayılan raf boyu; HTML `DEFAULT_LIMIT` ile aynı. */
const val HOME_RAIL_LIMIT = 8

fun buildHomeDashboard(items: List<MediaUi>, limit: Int = HOME_RAIL_LIMIT): HomeDashboard {
    val bounded = limit.coerceIn(1, 24)
    val watching = items.filter { it.watchStatus == WatchStatus.WATCHING }
    val ratings = items.mapNotNull { it.personalRating?.takeIf { rating -> rating > 0 } }
    val averageRating = if (ratings.isEmpty()) {
        null
    } else {
        (ratings.average() * 10).roundToInt() / 10.0
    }
    val estimatedMinutes = items.sumOf { item ->
        if (item.mediaType == "movie") {
            item.runtimeMinutes?.takeIf { it > 0 } ?: MOVIE_MINUTES_FALLBACK
        } else {
            (item.episodesWatched ?: 0).coerceAtLeast(0) * TV_MINUTES_PER_EPISODE_FALLBACK
        }
    }
    return HomeDashboard(
        stats = HomeStats(
            total = items.size,
            movies = items.count { it.mediaType == "movie" },
            shows = items.count { it.mediaType == "tv" },
            watching = watching.size,
            watchlist = items.count { it.watchStatus == WatchStatus.WATCHLIST },
            completed = items.count { it.watchStatus == WatchStatus.COMPLETED },
            rated = ratings.size,
            averageRating = averageRating,
            estimatedMinutes = estimatedMinutes
        ),
        continueWatching = sortedFor(watching, LibrarySort.RECENT).take(bounded),
        recentlyAdded = sortedFor(items, LibrarySort.ADDED).take(bounded),
        // HTML `recentActivity`: tüm kayıtlar, en yeni etkinlik önce.
        recentActivity = sortedFor(items, LibrarySort.RECENT).take(bounded)
    )
}

/**
 * Son aktivite satırının tarihi (`gg.AA.yyyy`). Değer yoksa `null` döner;
 * uydurma tarih üretilmez. Saat dilimi test için verilebilir.
 */
fun activityDateLabel(
    activityAtMs: Long?,
    zoneId: ZoneId = ZoneId.systemDefault()
): String? {
    val millis = activityAtMs?.takeIf { it > 0 } ?: return null
    return DateTimeFormatter.ofPattern("dd.MM.yyyy")
        .withZone(zoneId)
        .format(Instant.ofEpochMilli(millis))
}

private fun sortedFor(items: List<MediaUi>, sort: LibrarySort): List<MediaUi> =
    LibrarySorter.sort(items, sort) {
        LibrarySortKey(
            title = it.title,
            mediaType = it.mediaType,
            mediaId = it.mediaId,
            addedAtMs = it.addedAtMs,
            activityAtMs = it.activityAtMs,
            voteAverage = it.voteAverage
        )
    }
