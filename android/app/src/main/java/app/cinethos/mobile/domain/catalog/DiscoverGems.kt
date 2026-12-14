package app.cinethos.mobile.domain.catalog

import java.time.LocalDate
import java.time.ZoneOffset

/**
 * HTML "Gizli Cevherler" (`gems`) keşif sorgusunun native karşılığı.
 *
 * Kaynak: `src/app/catalog-loader.ts` (`cat === 'gems'` dalı) —
 * `vote_average.gte=7`, `vote_count.gte=200`, `vote_count.lte=3000`,
 * `sort_by=popularity.asc`, son 15 yıl (`primary_release_date.gte` /
 * `first_air_date.gte`). Film ve dizi sonuçları birleştirilir ve
 * `vote_average` azalan sırada gösterilir (`mergeDiscoverResults`).
 *
 * Sapma: HTML'de ayrı bir `trending` kategorisi var; Android "Tümü" akışı
 * bunun yerine `/trending/all/week` kullanır ve ayrı bir `trending` filtresi
 * sunmaz. Bu dilimde yalnız `gems` eklenir.
 */
object DiscoverGems {
    const val FILTER_ID = "gems"
    const val LABEL = "Gizli Cevherler"

    const val MIN_VOTE_AVERAGE = 7.0
    const val MIN_VOTE_COUNT = 200
    const val MAX_VOTE_COUNT = 3000
    const val WINDOW_YEARS = 15
    const val SORT_BY = "popularity.asc"

    /** HTML `dateYearsAgo(15)`; bugünden 15 yıl önceki ISO tarih. */
    fun cutoffDate(today: LocalDate = LocalDate.now(ZoneOffset.UTC)): String =
        today.minusYears(WINDOW_YEARS.toLong()).toString()

    /**
     * TMDB `discover/{movie|tv}` sorgu parametreleri. Tür filtresi çağıran
     * tarafta eklenir; burada yalnız gems ölçütleri vardır.
     */
    fun paramsFor(
        mediaType: String,
        cutoffDate: String,
        page: Int = 1,
        genreId: Int? = null
    ): Map<String, String> {
        require(mediaType == "movie" || mediaType == "tv") { "Unsupported media type: $mediaType" }
        val dateKey = if (mediaType == "movie") "primary_release_date.gte" else "first_air_date.gte"
        return linkedMapOf<String, String>(
            "sort_by" to SORT_BY,
            "vote_average.gte" to MIN_VOTE_AVERAGE.toString(),
            "vote_count.gte" to MIN_VOTE_COUNT.toString(),
            "vote_count.lte" to MAX_VOTE_COUNT.toString(),
            dateKey to cutoffDate,
            "page" to page.toString()
        ).apply {
            // P2-8: HTML gems dalı `with_genres` parametresini de gönderir
            // (catalog-loader.ts:517/531).
            genreId?.let { put("with_genres", it.toString()) }
        }
    }
}
