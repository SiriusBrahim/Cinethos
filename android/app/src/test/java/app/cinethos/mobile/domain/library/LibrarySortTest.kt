package app.cinethos.mobile.domain.library

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Faz 4 kütüphane sıralama sözleşmesi testleri. Saf JVM; UI ve JSON gerekmez.
 */
class LibrarySortTest {

    private data class Row(
        val title: String,
        val mediaId: String,
        val mediaType: String = "movie",
        val addedAtMs: Long? = null,
        val activityAtMs: Long? = null,
        val voteAverage: Double? = null
    )

    private fun key(row: Row) = LibrarySortKey(
        title = row.title,
        mediaType = row.mediaType,
        mediaId = row.mediaId,
        addedAtMs = row.addedAtMs,
        activityAtMs = row.activityAtMs,
        voteAverage = row.voteAverage
    )

    private fun sort(rows: List<Row>, sort: LibrarySort) =
        LibrarySorter.sort(rows, sort) { key(it) }.map { it.mediaId }

    @Test
    fun defaultSortIsMostRecentActivity() {
        assertEquals(LibrarySort.RECENT, LibrarySort.DEFAULT)
    }

    @Test
    fun recentSortPutsNewestActivityFirstAndMissingValuesLast() {
        val rows = listOf(
            Row("Eski", "1", activityAtMs = 1_000),
            Row("Zaman yok", "2"),
            Row("Yeni", "3", activityAtMs = 9_000)
        )
        assertEquals(listOf("3", "1", "2"), sort(rows, LibrarySort.RECENT))
    }

    @Test
    fun addedSortUsesFirstAddedTimeAndIgnoresMissingValues() {
        val rows = listOf(
            Row("Ilk", "1", addedAtMs = 2_000),
            Row("Bilinmiyor", "2", activityAtMs = 9_000),
            Row("Son", "3", addedAtMs = 8_000)
        )
        assertEquals(listOf("3", "1", "2"), sort(rows, LibrarySort.ADDED))
    }

    @Test
    fun titleSortUsesTurkishCollation() {
        val rows = listOf(
            Row("Derviş", "1"),
            Row("Çınar", "2"),
            Row("Cem", "3"),
            Row("İnci", "4"),
            Row("Işık", "5")
        )
        assertEquals(listOf("3", "2", "1", "5", "4"), sort(rows, LibrarySort.TITLE))
    }

    @Test
    fun ratingSortIsDescendingWithMissingValuesLast() {
        val rows = listOf(
            Row("Puansız", "1"),
            Row("Düşük", "2", voteAverage = 5.5),
            Row("Yüksek", "3", voteAverage = 8.4)
        )
        assertEquals(listOf("3", "2", "1"), sort(rows, LibrarySort.RATING))
    }

    @Test
    fun equalPrimaryValuesFallBackToTitleThenIdentity() {
        val rows = listOf(
            Row("Aynı", "9", mediaType = "tv", activityAtMs = 5_000),
            Row("Aynı", "2", mediaType = "movie", activityAtMs = 5_000),
            Row("Aynı", "1", mediaType = "movie", activityAtMs = 5_000)
        )
        assertEquals(listOf("1", "2", "9"), sort(rows, LibrarySort.RECENT))
    }

    @Test
    fun inputOrderIsNotChanged() {
        val rows = listOf(
            Row("B", "1", activityAtMs = 1_000),
            Row("A", "2", activityAtMs = 9_000)
        )
        val sorted = LibrarySorter.sort(rows, LibrarySort.TITLE) { key(it) }
        assertEquals(listOf("B", "A"), rows.map { it.title })
        assertEquals(listOf("A", "B"), sorted.map { it.title })
    }
}
