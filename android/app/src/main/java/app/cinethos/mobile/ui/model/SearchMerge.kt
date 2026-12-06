package app.cinethos.mobile.ui.model

/**
 * Arama sonuçlarının yerel + uzak birleşimi (HTML `MediaGrid` arama yolu).
 *
 * Kurallar:
 *  - Yerel kayıtlar önce gelir; kütüphanedeki bir yapım "Kütüphanende" altında
 *    bir kez görünür.
 *  - Uzak (TMDB) satırı aynı `tür:kimlik` ile yerelde varsa **gösterilmez**;
 *    böylece aynı yapım iki kez listelenmez.
 *  - Kimlik her zaman türle birlikte ele alınır: `movie:603` ile `tv:603`
 *    birbirinin yerine geçmez.
 *  - Sonuçlar kendi içinde de tekilleştirilir (çoklu arama aynı kaydı iki kez
 *    döndürebilir).
 *  - Gizlenen/ilgilenilmeyen içerik aramada gizlenmez (web yalnızca keşfet ve
 *    öneri akışında dışlar); satır kendi durum etiketiyle gösterilir.
 */
data class SearchResults(
    val local: List<MediaUi>,
    val remote: List<MediaUi>
) {
    val total: Int get() = local.size + remote.size
    val isEmpty: Boolean get() = total == 0
}

object SearchMerger {

    fun merge(
        allItems: List<MediaUi>,
        query: String,
        mediaType: String?,
        libraryIndex: LibraryIndex,
        remote: List<MediaUi>
    ): SearchResults {
        val needle = query.trim()
        if (needle.isEmpty()) return SearchResults(emptyList(), emptyList())

        val local = allItems
            .asSequence()
            .filter { mediaType == null || it.mediaType == mediaType }
            .filter { it.matches(needle) }
            .map { it.withLibraryState(libraryIndex) }
            .distinctBy { canonicalKey(it) }
            .toList()

        val localKeys = local.map { canonicalKey(it) }.toSet()

        val remoteRows = remote
            .asSequence()
            .filter { mediaType == null || it.mediaType == mediaType }
            .map { it.withLibraryState(libraryIndex) }
            .distinctBy { canonicalKey(it) }
            .filter { canonicalKey(it) !in localKeys }
            .toList()

        return SearchResults(local = local, remote = remoteRows)
    }

    /**
     * Kanonik arama anahtarı: tür + rakam kimliği. `LibraryIndex` ile aynı
     * normalizasyon; `movie:157336` ≠ `tv:157336`.
     */
    fun canonicalKey(item: MediaUi): String =
        LibraryIndex.keyOf(LibraryIndex.canonicalType(item.mediaType), LibraryIndex.canonicalId(item.mediaId))

    private fun MediaUi.matches(needle: String): Boolean =
        title.contains(needle, ignoreCase = true) ||
            originalTitle?.contains(needle, ignoreCase = true) == true ||
            mediaId == needle
}
