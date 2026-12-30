package app.cinethos.mobile.ui.model

/**
 * Kütüphane eşleştirme indeksi — web sürümünün `saved-index.ts` +
 * `item-effective-state.ts` kurallarının native karşılığı.
 *
 * Neden gerekli: TMDB arama sonucu yalnızca `mediaType + mediaId` taşır, yerel
 * kayıt ise yedekten farklı bir kimlik biçimiyle (ör. sayısal olmayan id veya
 * farklı tür yazımı) gelebilir. Tek bir anahtar karşılaştırması yüzünden
 * kütüphanede "izlendi" olan bir yapım aramada "kütüphanede yok" görünüyordu.
 *
 * Çözüm sırası web ile aynıdır:
 *  1. `tür:id` birebir,
 *  2. yalnızca `id` (tür bilgisi güvenilmezse),
 *  3. normalize edilmiş başlık + tür.
 *
 * `visible` durumu (gizlenen/ilgilenilmeyen) kütüphane kaydından ayrıdır:
 * "ilgilenmiyorum" kaydı silmez, yalnızca öneri/keşif uygunluğunu değiştirir.
 */
data class LibraryEntry(
    val key: String,
    val mediaType: String,
    val mediaId: String,
    val title: String,
    val status: String,
    val specialStatus: String?
) {
    val inLibrary: Boolean get() = true
    val effectiveStatus: String get() = specialStatus ?: status
    val isExcludedFromRecommendations: Boolean
        get() = specialStatus == WatchStatus.HIDDEN || specialStatus == WatchStatus.DISLIKED
}

class LibraryIndex private constructor(
    private val byKey: Map<String, LibraryEntry>,
    private val byId: Map<String, LibraryEntry>,
    private val byTitle: Map<String, LibraryEntry>
) {
    val size: Int get() = byKey.size

    val entries: Collection<LibraryEntry> get() = byKey.values

    /** Anahtar kümesi; öneri motorunun dışlama listesi için. */
    val keys: Set<String> get() = byKey.keys

    val excludedKeys: Set<String>
        get() = byKey.values.filter { it.isExcludedFromRecommendations }.map { it.key }.toSet()

    fun resolve(mediaType: String, mediaId: String, title: String): LibraryEntry? {
        val rawType = mediaType.trim().lowercase()
        val type = canonicalType(mediaType)
        val id = canonicalId(mediaId)
        if (id.isNotEmpty()) {
            byKey[keyOf(type, id)]?.let { return it }
        }
        // Tür bilinmiyorsa (web `findSaved` ile aynı) yalnızca id'ye bakılır;
        // tür verilmişse film ve dizi birbirinin yerine geçmez.
        if (id.isNotEmpty() && rawType.isEmpty()) {
            byId[id]?.let { return it }
        }
        val normalized = normalizeTitle(title)
        if (normalized.isNotEmpty()) {
            // Web `findSaved` üçüncü yedeği türle sınırlar: aynı başlıklı bir
            // film ve dizi birbirinin yerine geçmez.
            byTitle[keyOf(type, normalized)]?.let { return it }
        }
        return null
    }

    companion object {
        val EMPTY = LibraryIndex(emptyMap(), emptyMap(), emptyMap())

        fun build(items: Collection<MediaUi>): LibraryIndex {
            val byKey = linkedMapOf<String, LibraryEntry>()
            val byId = linkedMapOf<String, LibraryEntry>()
            val byTitle = linkedMapOf<String, LibraryEntry>()
            for (item in items) {
                val type = canonicalType(item.mediaType)
                val id = canonicalId(item.mediaId)
                val entry = LibraryEntry(
                    key = keyOf(type, id),
                    mediaType = type,
                    mediaId = id,
                    title = item.title,
                    status = item.watchStatus,
                    specialStatus = item.specialStatus
                )
                if (id.isEmpty()) continue
                if (!byKey.containsKey(entry.key)) byKey[entry.key] = entry
                if (!byId.containsKey(id)) byId[id] = entry
                val normalizedTitle = normalizeTitle(item.title)
                if (normalizedTitle.isNotEmpty()) {
                    val titleKey = keyOf(type, normalizedTitle)
                    if (!byTitle.containsKey(titleKey)) byTitle[titleKey] = entry
                }
            }
            return LibraryIndex(byKey, byId, byTitle)
        }

        fun canonicalType(value: String?): String = when (value?.trim()?.lowercase()) {
            "tv", "series", "show", "dizi" -> "tv"
            else -> "movie"
        }

        /**
         * `"157336"`, `" movie-157336 "`, `"tmdb:157336"` gibi biçimleri aynı
         * kimliğe indirger. Rakam yoksa ham değer kullanılır.
         */
        fun canonicalId(value: String?): String {
            val raw = value?.trim().orEmpty()
            if (raw.isEmpty()) return ""
            val digits = raw.takeLastWhile { it.isDigit() }
            return if (digits.isNotEmpty() && digits.length >= 1 && raw.any { it.isDigit() }) {
                digits.trimStart('0').ifEmpty { "0" }
            } else {
                raw.lowercase()
            }
        }

        fun normalizeTitle(value: String?): String = value
            ?.trim()
            ?.lowercase()
            ?.replace(Regex("\\s+"), " ")
            ?.trim('.', ':', '!', '?', ' ', '-', '–', '—')
            .orEmpty()

        fun keyOf(type: String, id: String): String = "$type:$id"
    }
}

fun buildLibraryIndex(items: Collection<MediaUi>): LibraryIndex = LibraryIndex.build(items)

/**
 * Uzak (TMDB) satırı yerel kütüphane durumuyla etiketler. Kayıt varsa durum ve
 * özel durum yerelden gelir; `key` yerel anahtarla eşitlenir ki aynı yapım iki
 * kez eklenmesin.
 */
fun MediaUi.withLibraryState(index: LibraryIndex): MediaUi {
    val entry = index.resolve(mediaType, mediaId, title) ?: return this
    return copy(
        key = entry.key,
        mediaId = entry.mediaId,
        mediaType = entry.mediaType,
        watchStatus = entry.status,
        specialStatus = entry.specialStatus
    )
}

fun List<MediaUi>.annotateWithLibrary(index: LibraryIndex): List<MediaUi> =
    map { it.withLibraryState(index) }
