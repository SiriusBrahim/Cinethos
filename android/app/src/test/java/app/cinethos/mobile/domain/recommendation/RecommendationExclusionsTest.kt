package app.cinethos.mobile.domain.recommendation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A10 — tombstone anahtarı öneri dışlama kümesine girmeli.
 * Kütüphane, gizli, ilgilenilmeyen ve silinmiş anahtarlar tek kümede birleşir.
 */
class RecommendationExclusionsTest {

    @Test
    fun tombstonesAreExcludedTogetherWithSavedHiddenAndDisliked() {
        val keys = RecommendationExclusions.keys(
            saved = listOf("movie:1", "TV:2"),
            hidden = listOf(" movie:3 "),
            disliked = listOf("movie:4"),
            tombstones = listOf("movie:5", "TV:6")
        )
        assertEquals(
            setOf("movie:1", "tv:2", "movie:3", "movie:4", "movie:5", "tv:6"),
            keys
        )
    }

    @Test
    fun blankKeysAreDropped() {
        val keys = RecommendationExclusions.keys(
            saved = listOf("", "   "),
            hidden = emptyList(),
            disliked = emptyList(),
            tombstones = emptyList()
        )
        assertTrue(keys.isEmpty())
        assertFalse(keys.contains(""))
    }
}
