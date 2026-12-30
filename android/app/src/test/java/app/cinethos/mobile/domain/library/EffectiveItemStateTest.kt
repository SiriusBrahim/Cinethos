package app.cinethos.mobile.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 2/A — HTML `item-effective-state.ts` öncelik tablosunun birebir testi.
 *
 * Web kuralı: disliked > hidden > saved > available; `inLibrary` ayrı bayrak;
 * gizleme ve ilgilenmeme birbirini silmez.
 */
class EffectiveItemStateTest {

    private fun state(inLibrary: Boolean, hidden: Boolean = false, disliked: Boolean = false) =
        EffectiveItemStateResolver.resolve(inLibrary, ItemPreferences(hidden, disliked))

    @Test
    fun priorityTableMatchesTheWebContract() {
        // Sekiz kombinasyonun tamamı: kayıt var/yok × gizli × ilgilenmiyorum.
        assertEquals(EffectiveItemState.AVAILABLE, state(false).state)
        assertEquals(EffectiveItemState.SAVED, state(true).state)
        assertEquals(EffectiveItemState.HIDDEN, state(false, hidden = true).state)
        assertEquals(EffectiveItemState.HIDDEN, state(true, hidden = true).state)
        assertEquals(EffectiveItemState.DISLIKED, state(false, disliked = true).state)
        assertEquals(EffectiveItemState.DISLIKED, state(true, disliked = true).state)
        // İkisi birlikte: ilgilenmeme kazanır, gizleme bayrağı korunur.
        val both = state(true, hidden = true, disliked = true)
        assertEquals(EffectiveItemState.DISLIKED, both.state)
        assertTrue(both.hidden)
        assertTrue(both.disliked)
    }

    @Test
    fun inLibraryIsIndependentFromPreferences() {
        val dislikedButSaved = state(true, disliked = true)
        assertTrue("İlgilenmiyorum kaydı silmez", dislikedButSaved.inLibrary)
        assertEquals(EffectiveItemState.DISLIKED, dislikedButSaved.state)

        val hiddenOnly = state(false, hidden = true)
        assertFalse(hiddenOnly.inLibrary)
        assertEquals(EffectiveItemState.HIDDEN, hiddenOnly.state)
    }

    @Test
    fun onlyHiddenAndDislikedAreExcludedFromRecommendations() {
        assertTrue(EffectiveItemState.DISLIKED.isExcludedFromRecommendations)
        assertTrue(EffectiveItemState.HIDDEN.isExcludedFromRecommendations)
        assertFalse(EffectiveItemState.SAVED.isExcludedFromRecommendations)
        assertFalse(EffectiveItemState.AVAILABLE.isExcludedFromRecommendations)
    }

    @Test
    fun preferencesKeepBothFlagsAndExposeWebPriorityLabel() {
        val both = ItemPreferences(hidden = true, disliked = true)
        assertEquals("disliked", both.effectivePreference)

        val hidden = ItemPreferences(hidden = true)
        assertEquals("hidden", hidden.effectivePreference)

        assertEquals(null, ItemPreferences.NONE.effectivePreference)
    }

    @Test
    fun preferenceKeysAreResolvedPerCanonicalMediaKey() {
        val prefs = ItemPreferences.fromKeys(
            key = "tv:1399",
            hiddenKeys = setOf("tv:1399"),
            dislikedKeys = setOf("movie:1399")
        )
        assertTrue(prefs.hidden)
        assertFalse("Aynı sayısal id farklı türde karışmamalı", prefs.disliked)
    }
}
