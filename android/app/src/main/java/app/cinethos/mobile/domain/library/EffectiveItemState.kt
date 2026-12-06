package app.cinethos.mobile.domain.library

/**
 * HTML `src/core/item-effective-state.ts` sözleşmesinin native karşılığı.
 *
 * Tek kural: bir içeriğin etkin durumu tek yerden çözülür.
 *  - `disliked` > `hidden` > `saved` > `available`
 *  - `inLibrary` ayrı bir bayraktır; "ilgilenmiyorum" kaydı silmez.
 *  - Gizleme ve ilgilenmeme birbirini **silmez**; ikisi aynı anda işaretli
 *    olabilir (yedekten gelen veri). Yalnızca etkin durum önceliklidir.
 *
 * Saf Kotlin: Compose, Room ve Android bağımlılığı yoktur; bu yüzden aynı
 * tablo hem birim testinde hem UI'da kullanılır.
 */
enum class EffectiveItemState {
    DISLIKED,
    HIDDEN,
    SAVED,
    AVAILABLE;

    /** Öneri/keşif listelerinde gösterilmemesi gereken durumlar. */
    val isExcludedFromRecommendations: Boolean
        get() = this == DISLIKED || this == HIDDEN
}

/** Profil tercihleri: gizleme ve ilgilenmeme bağımsız bayraklardır. */
data class ItemPreferences(
    val hidden: Boolean = false,
    val disliked: Boolean = false
) {
    /**
     * Depolama/backup biçimindeki tek etiket. Öncelik web ile aynıdır:
     * ilgilenmeme gizlemeden üstündür.
     */
    val effectivePreference: String?
        get() = when {
            disliked -> PREFERENCE_DISLIKED
            hidden -> PREFERENCE_HIDDEN
            else -> null
        }

    companion object {
        const val PREFERENCE_HIDDEN = "hidden"
        const val PREFERENCE_DISLIKED = "disliked"

        val NONE = ItemPreferences()

        /** `preferences.hidden` / `preferences.disliked` anahtar kümelerinden üretir. */
        fun fromKeys(key: String, hiddenKeys: Set<String>, dislikedKeys: Set<String>): ItemPreferences =
            ItemPreferences(
                hidden = key in hiddenKeys,
                disliked = key in dislikedKeys
            )
    }
}

data class EffectiveItemStateResult(
    val state: EffectiveItemState,
    val inLibrary: Boolean,
    val disliked: Boolean,
    val hidden: Boolean
)

object EffectiveItemStateResolver {

    fun resolve(inLibrary: Boolean, preferences: ItemPreferences): EffectiveItemStateResult {
        val state = when {
            preferences.disliked -> EffectiveItemState.DISLIKED
            preferences.hidden -> EffectiveItemState.HIDDEN
            inLibrary -> EffectiveItemState.SAVED
            else -> EffectiveItemState.AVAILABLE
        }
        return EffectiveItemStateResult(
            state = state,
            inLibrary = inLibrary,
            disliked = preferences.disliked,
            hidden = preferences.hidden
        )
    }

}
