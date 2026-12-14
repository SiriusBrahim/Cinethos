package app.cinethos.mobile.domain.profile

import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import kotlin.math.roundToInt

/**
 * Profil ekranının ihtiyaç duyduğu tüm ölçümler.
 *
 * Web sürümündeki `ProfileStatsTab` + `buildTasteDnaProfile` çıktısının native
 * karşılığıdır; hesaplama motorunu yeniden yazmaz, mevcut kayıtlardan okur.
 * Saf fonksiyon olduğu için UI'dan bağımsız test edilir.
 */
data class CountedLabel(val label: String, val count: Int, val ratio: Double)

data class ListDistribution(
    val watchlist: Int,
    val watching: Int,
    val completed: Int,
    val hidden: Int,
    val disliked: Int
) {
    val total: Int get() = watchlist + watching + completed + hidden + disliked
}

data class RatingHabits(
    val ratedCount: Int,
    val average: Double?,
    val highest: Double?,
    val lowest: Double?,
    /** 1-10 arası puan dağılımı; profil ekranında çubuk olarak çizilir. */
    val histogram: List<Int>
)

data class TasteSignal(
    val label: String,
    val score: Double,
    val detail: String
)

data class ProfileStats(
    val movieCount: Int,
    val tvCount: Int,
    val watching: Int,
    val watchlist: Int,
    val completed: Int,
    val hidden: Int,
    val disliked: Int,
    val distribution: ListDistribution,
    val estimatedMinutes: Int,
    val topGenres: List<CountedLabel>,
    val topActors: List<CountedLabel>,
    val rating: RatingHabits,
    val activity: List<MediaUi>,
    val tasteSignals: List<TasteSignal>,
    val completionRate: Int
) {
    val total: Int get() = movieCount + tvCount
    val visibleTotal: Int get() = total - hidden - disliked
    val hasAnything: Boolean get() = total > 0
}

private val STATUS_WEIGHT = mapOf(
    WatchStatus.COMPLETED to 3.0,
    WatchStatus.WATCHING to 2.0,
    WatchStatus.WATCHLIST to 0.5
)

fun computeProfileStats(items: List<MediaUi>, topLimit: Int = 5): ProfileStats {
    val visible = items.filter { it.specialStatus == null }
    val movies = visible.filter { it.mediaType == "movie" }
    val shows = visible.filter { it.mediaType == "tv" }
    val hidden = items.count { it.specialStatus == WatchStatus.HIDDEN }
    val disliked = items.count { it.specialStatus == WatchStatus.DISLIKED }

    val watching = visible.count { it.watchStatus == WatchStatus.WATCHING }
    val watchlist = visible.count { it.watchStatus == WatchStatus.WATCHLIST }
    val completed = visible.count { it.watchStatus == WatchStatus.COMPLETED }

    val estimatedMinutes = movies
        .filter { it.watchStatus == WatchStatus.COMPLETED || it.watchStatus == WatchStatus.WATCHING }
        .sumOf { it.runtimeMinutes ?: 0 }

    val genreWeights = mutableMapOf<String, Double>()
    val actorWeights = mutableMapOf<String, Double>()
    for (item in visible) {
        val weight = item.signalWeight()
        for (genre in item.genres) {
            genreWeights[genre] = (genreWeights[genre] ?: 0.0) + weight
        }
        for (person in item.cast) {
            actorWeights[person.name] = (actorWeights[person.name] ?: 0.0) + weight
        }
    }
    val totalGenreWeight = genreWeights.values.sum().takeIf { it > 0 } ?: 1.0
    val totalActorWeight = actorWeights.values.sum().takeIf { it > 0 } ?: 1.0

    // Gizlenen/ilgilenilmeyen kayıtlar istatistiklere de girmez (web
    // `filterRecommendableItems` ile aynı kural).
    val rated = visible.mapNotNull { it.personalRating?.takeIf { rating -> rating >= 1.0 } }
    val histogram = IntArray(10)
    rated.forEach { rating ->
        val bucket = rating.roundToInt().coerceIn(1, 10) - 1
        histogram[bucket] += 1
    }

    val topGenres = genreWeights.entries
        .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
        .take(topLimit)
        .map { CountedLabel(it.key, it.value.roundToInt(), it.value / totalGenreWeight) }

    val topActors = actorWeights.entries
        .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
        .take(topLimit)
        .map { CountedLabel(it.key, it.value.roundToInt(), it.value / totalActorWeight) }

    val completedTargets = completed + watchlist
    val completionRate = if (completedTargets <= 0) 0 else (completed * 100) / completedTargets

    val movieShare = if (items.isEmpty()) 0.0 else movies.size.toDouble() / items.size
    val tasteSignals = buildList {
        if (topGenres.isNotEmpty()) {
            add(
                TasteSignal(
                    label = "Baskın tür",
                    score = topGenres.first().ratio,
                    detail = "${topGenres.first().label} ağırlıklı bir zevk profili"
                )
            )
        }
        if (rated.isNotEmpty()) {
            val average = rated.average()
            add(
                TasteSignal(
                    label = "Puanlama eğilimi",
                    score = (average / 10.0).coerceIn(0.0, 1.0),
                    detail = "Ortalama %.1f/10 · %d puan".format(average, rated.size)
                )
            )
        }
        if (topActors.isNotEmpty()) {
            add(
                TasteSignal(
                    label = "Oyuncu ilgisi",
                    score = (topActors.first().ratio * 1.5).coerceIn(0.0, 1.0),
                    detail = "${topActors.first().label} en sık izlenen oyuncu"
                )
            )
        }
        add(
            TasteSignal(
                label = "Tür dengesi",
                score = movieShare,
                detail = if (movieShare >= 0.5) {
                    "Ağırlıklı olarak film izliyorsun"
                } else {
                    "Ağırlıklı olarak dizi izliyorsun"
                }
            )
        )
    }

    return ProfileStats(
        movieCount = movies.size,
        tvCount = shows.size,
        watching = watching,
        watchlist = watchlist,
        completed = completed,
        hidden = hidden,
        disliked = disliked,
        distribution = ListDistribution(watchlist, watching, completed, hidden, disliked),
        estimatedMinutes = estimatedMinutes,
        topGenres = topGenres,
        topActors = topActors,
        rating = RatingHabits(
            ratedCount = rated.size,
            average = if (rated.isEmpty()) null else rated.average(),
            highest = rated.maxOrNull(),
            lowest = rated.minOrNull(),
            histogram = histogram.toList()
        ),
        activity = items
            .sortedByDescending { it.updatedAt.orEmpty() }
            .take(topLimit),
        tasteSignals = tasteSignals,
        completionRate = completionRate
    )
}

/** İzleme durumu + puan birleşimi; web `getUserSignalV3` ağırlıklarıyla aynı ruh. */
private fun MediaUi.signalWeight(): Double {
    if (specialStatus == WatchStatus.HIDDEN || specialStatus == WatchStatus.DISLIKED) return 0.0
    val base = STATUS_WEIGHT[watchStatus] ?: 0.5
    val rating = personalRating ?: return base
    return base * (0.4 + (rating.coerceIn(0.0, 10.0) / 10.0) * 0.6)
}

fun formatWatchTime(minutes: Int): String {
    if (minutes <= 0) return "0 sa"
    val days = minutes / (24 * 60)
    val hours = (minutes % (24 * 60)) / 60
    val mins = minutes % 60
    return when {
        days > 0 -> "${days}g ${hours}sa"
        hours > 0 -> "${hours} sa ${mins} dk"
        else -> "$mins dk"
    }
}
