package app.cinethos.mobile.domain.recommendation

/**
 * A10 — öneri dışlama kümesinin tek kaynağı.
 *
 * Kütüphanedeki kayıtlar, gizlenen ve ilgilenilmeyen anahtarlar ile tombstone
 * anahtarları birlikte normalize edilir. Tombstone'lar buraya girmeyi
 * bırakırsa silinen içerik öneri olarak geri gelir; bu yüzden zincir tek
 * fonksiyonda tutulur ve test edilir.
 */
object RecommendationExclusions {
    fun keys(
        saved: Iterable<String>,
        hidden: Iterable<String>,
        disliked: Iterable<String>,
        tombstones: Iterable<String>
    ): Set<String> = buildSet {
        listOf(saved, hidden, disliked, tombstones).forEach { source ->
            source.forEach { raw ->
                raw.trim().lowercase().takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }
}
