package app.cinethos.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class TasteMatchCategoryTest {

    @Test
    fun mapsEveryMatchBandAtItsBoundary() {
        assertEquals(TasteMatchCategory.OUT_OF_TASTE_EXPERIMENT, TasteMatchCategory.fromPercent(0))
        assertEquals(TasteMatchCategory.OUT_OF_TASTE_EXPERIMENT, TasteMatchCategory.fromPercent(34))
        assertEquals(TasteMatchCategory.CAUTIOUS_EXPLORATION, TasteMatchCategory.fromPercent(35))
        assertEquals(TasteMatchCategory.CAUTIOUS_EXPLORATION, TasteMatchCategory.fromPercent(54))
        assertEquals(TasteMatchCategory.BALANCED_OVERLAP, TasteMatchCategory.fromPercent(55))
        assertEquals(TasteMatchCategory.BALANCED_OVERLAP, TasteMatchCategory.fromPercent(74))
        assertEquals(TasteMatchCategory.STRONG_MATCH, TasteMatchCategory.fromPercent(75))
        assertEquals(TasteMatchCategory.STRONG_MATCH, TasteMatchCategory.fromPercent(89))
        assertEquals(TasteMatchCategory.SIGNATURE_MATCH, TasteMatchCategory.fromPercent(90))
        assertEquals(TasteMatchCategory.SIGNATURE_MATCH, TasteMatchCategory.fromPercent(100))
    }

    @Test
    fun clampsValuesOutsideThePercentRange() {
        assertEquals(
            TasteMatchCategory.OUT_OF_TASTE_EXPERIMENT,
            TasteMatchCategory.fromPercent(-1)
        )
        assertEquals(
            TasteMatchCategory.SIGNATURE_MATCH,
            TasteMatchCategory.fromPercent(101)
        )
    }
}
