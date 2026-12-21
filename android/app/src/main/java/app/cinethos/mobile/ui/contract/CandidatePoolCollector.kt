package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.domain.model.CatalogPage
import app.cinethos.mobile.domain.model.MediaSummary

/**
 * A12 — aday havuzu toplayıcı.
 *
 * HTML `CandidatePoolManager` hedefi film ve dizi için **ayrı ayrı** 500
 * benzersiz adaydır. Havuz tür bazında sayılır; bir türün dolması diğerini
 * durdurmaz. Tekilleştirme anahtarı `mediaType:id`'dir.
 *
 * Ağ çağrıları dışarıdan lambda olarak verilir; böylece kota/sayfalama kuralı
 * ağdan bağımsız test edilebilir.
 */
internal object CandidatePoolCollector {
    const val TARGET_PER_TYPE = 500
    const val MAX_TRENDING_PAGES = 25
    const val MAX_DISCOVER_PAGES = 25
    val DISCOVER_SORTS = listOf("popularity.desc", "vote_average.desc")

    suspend fun collect(
        types: List<CatalogMediaType>,
        fetchTrending: suspend (Int) -> CatalogPage?,
        fetchDiscover: suspend (String, Int, String) -> CatalogPage?
    ): List<MediaSummary> {
        val wanted = types.map { it.value }.distinct()
        val buckets: Map<String, LinkedHashMap<Long, MediaSummary>> =
            wanted.associateWith { linkedMapOf() }
        fun add(page: CatalogPage) {
            page.items.forEach { summary ->
                buckets[summary.mediaType]?.putIfAbsent(summary.id, summary)
            }
        }
        fun full() = buckets.values.all { it.size >= TARGET_PER_TYPE }

        var trendingPage = 1
        while (trendingPage <= MAX_TRENDING_PAGES && !full()) {
            val page = fetchTrending(trendingPage) ?: break
            if (page.items.isEmpty()) break
            add(page)
            trendingPage++
        }

        for (type in wanted) {
            val bucket = buckets.getValue(type)
            for (sort in DISCOVER_SORTS) {
                var discoverPage = 1
                while (discoverPage <= MAX_DISCOVER_PAGES && bucket.size < TARGET_PER_TYPE) {
                    val page = fetchDiscover(type, discoverPage, sort) ?: break
                    if (page.items.isEmpty()) break
                    add(page)
                    discoverPage++
                }
            }
        }

        return buckets.values.flatMap { it.values }
    }
}
