package app.cinethos.mobile.domain.library

/**
 * Web `src/core/keys.ts` sözleşmesinin native karşılığı.
 *
 * - Kanonik anahtar her zaman `mediaType:mediaId` (`movie:603`, `tv:603`).
 * - Eski tire ayracı (`movie-603`) okunurken kanonik biçime çevrilir.
 * - Yalnızca web `DISLIKED_KEY_PATTERN` ile aynı kimlikler kabul edilir:
 *   pozitif, 12 haneye kadar sayısal TMDB kimliği veya `custom-...`.
 *
 * Aynı sayısal kimlik film ve dizi için ayrı anahtar üretir; bu yüzden
 * `movie:603` ile `tv:603` hiçbir zaman birbirine karışmaz.
 */
object MediaKeys {
    private val PARSED = Regex("^(movie|tv)[:-]([A-Za-z0-9_-]+)$")
    val SUPPORTED = Regex("^(movie|tv):([1-9][0-9]{0,11}|custom-[A-Za-z0-9_-]{1,80})$")

    /** Eski/yeni anahtarı kanonik `type:id` biçimine çevirir; geçersizse null. */
    fun canonicalize(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val match = PARSED.matchEntire(text) ?: return null
        val key = "${match.groupValues[1]}:${match.groupValues[2]}"
        return key.takeIf { SUPPORTED.matches(it) }
    }

    /** Bir medya türü ve kimliğinden kanonik anahtar; kimlik geçersizse null. */
    fun of(mediaType: String, mediaId: String): String? {
        val key = "$mediaType:${mediaId.trim()}"
        return key.takeIf { SUPPORTED.matches(it) }
    }

    fun isSupported(key: String?): Boolean = key != null && SUPPORTED.matches(key)
}
