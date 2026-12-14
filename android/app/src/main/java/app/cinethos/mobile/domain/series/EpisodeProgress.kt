package app.cinethos.mobile.domain.series

import app.cinethos.mobile.ui.model.MediaUi

/**
 * Faz 4 — daraltılmış "+1 bölüm" kuralı.
 *
 * Kapsam bilinçli olarak dardır:
 * - Yalnızca aktif sezonun sayacı bir artar. **Sezon devri yoktur**, çünkü
 *   Android kayıtlarında `season_episode_counts` hiç üretilmiyor (yalnız web
 *   yedeğinden gelen kayıtlarda ve orada da pratikte boş).
 * - `number_of_episodes` biliniyorsa toplam o sayıyla sınırlanır ve son bölümde
 *   `reachedEnd` döner; bilinmiyorsa sayaç büyümeye devam eder.
 * - `watched_episodes` işaretleri varsa yeni bölüm numarası o sezona eklenir;
 *   yoksa yeni alan üretilmez. Sırasız (boşluklu) işaretlerde "ilk izlenmemiş
 *   bölüm" kuralı Faz 6 sezon izleyicisine bırakıldı.
 *
 * HTML karşılığı `src/core/tv-progress.ts` `advanceTvEpisodeProgress`; bu
 * dilimde yalnız sayaç, kapak ve tamamlanma davranışı alınır.
 */
data class EpisodeAdvance(
    /** İlerletilen sezon. */
    val season: Int,
    /** Yeni sezon ilerlemesi (sezon → izlenen bölüm). */
    val seasonProgress: Map<Int, Int>,
    /** Toplam izlenen bölüm sayısı. */
    val episodesWatched: Int,
    /** İşaretler girdide varsa güncel hâli; yoksa null (alan yaratılmaz). */
    val watchedEpisodes: Map<Int, List<Int>>?,
    /** Bu çağrıda bir bölüm eklendi mi? Kapakta false döner. */
    val added: Boolean,
    /** Bilinen toplam bölüm sayısına ulaşıldı mı? */
    val reachedEnd: Boolean
)

/**
 * Bir TV kaydını bir bölüm ilerletir. Film için `null` döner.
 *
 * Saf fonksiyondur: girdi [MediaUi] değiştirilmez.
 */
fun advanceTvEpisode(item: MediaUi): EpisodeAdvance? {
    if (item.mediaType != "tv") return null

    val season = item.currentSeason?.takeIf { it > 0 }
        ?: item.seasonProgress.keys.maxOrNull()
        ?: 1
    val currentCount = (item.seasonProgress[season] ?: 0).coerceAtLeast(0)
    val watchedTotal = item.seasonProgress.values.sumOf { it.coerceAtLeast(0) }
    val knownTotal = item.numberOfEpisodes?.takeIf { it > 0 }

    val nextTotal = if (knownTotal == null) watchedTotal + 1 else minOf(knownTotal, watchedTotal + 1)
    val added = nextTotal > watchedTotal
    val nextSeasonCount = if (added) currentCount + 1 else currentCount

    val nextProgress = if (added) {
        (item.seasonProgress + (season to nextSeasonCount)).toSortedMap()
    } else {
        item.seasonProgress
    }

    val nextMarks = if (added && item.watchedEpisodes.containsKey(season)) {
        val existing = item.watchedEpisodes.getValue(season)
        val marks = if (existing.contains(nextSeasonCount)) existing else existing + nextSeasonCount
        (item.watchedEpisodes + (season to marks)).toSortedMap()
    } else {
        null
    }

    return EpisodeAdvance(
        season = season,
        seasonProgress = nextProgress,
        episodesWatched = nextTotal,
        watchedEpisodes = nextMarks,
        added = added,
        reachedEnd = knownTotal != null && nextTotal >= knownTotal
    )
}
