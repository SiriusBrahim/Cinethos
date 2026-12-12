package app.cinethos.mobile.domain.library

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * P2-9: kütüphane görünümü kuralı.
 *
 * (a) kanıtlı biçimde daha yeni tombstone satırı gizler,
 * (b) daha eski tombstone satırı gizlemez,
 * (c) okunamayan zaman damgası veri kaybına yol açmaz.
 */
class TombstoneVisibilityTest {

    private fun item(updatedAt: String?, payload: String = "{}") = SavedItemEntity(
        profileId = "P1",
        mediaType = "movie",
        mediaId = "550",
        title = "Dövüş Kulübü",
        status = "watchlist",
        personalRating = null,
        updatedAt = updatedAt,
        payloadJson = payload
    )

    private fun tombstone(deletedAt: String) =
        TombstoneEntity(profileId = "P1", mediaKey = "movie:550", deletedAt = deletedAt)

    @Test
    fun newerTombstoneHidesTheLiveRow() {
        val visible = TombstoneVisibility.visibleItems(
            items = listOf(item("2026-01-01T00:00:00Z")),
            tombstones = listOf(tombstone("2026-02-01T00:00:00Z"))
        )
        assertEquals("Kanıtlı daha yeni tombstone satırı gizlemeli.", 0, visible.size)
    }

    @Test
    fun olderTombstoneKeepsTheLiveRow() {
        val row = item("2026-03-01T00:00:00Z")
        val visible = TombstoneVisibility.visibleItems(
            items = listOf(row),
            tombstones = listOf(tombstone("2026-02-01T00:00:00Z"))
        )
        assertEquals("Bilinçli yeniden ekleme korunmalı.", listOf(row), visible)
    }

    @Test
    fun unreadableTimestampNeverDropsTheRow() {
        val row = item("not-a-date")
        val visible = TombstoneVisibility.visibleItems(
            items = listOf(row),
            tombstones = listOf(tombstone("2026-02-01T00:00:00Z"))
        )
        assertEquals("Zaman damgası okunamıyorsa veri kaybı olmamalı.", listOf(row), visible)
    }

    @Test
    fun unreadableTombstoneTimestampNeverDropsTheRow() {
        val row = item("2026-01-01T00:00:00Z")
        val visible = TombstoneVisibility.visibleItems(
            items = listOf(row),
            tombstones = listOf(tombstone("bozuk-tarih"))
        )
        assertEquals("Okunamayan tombstone satırı gizlememeli.", listOf(row), visible)
    }

    @Test
    fun otherProfilesAndKeysAreUntouched() {
        val row = item("2026-01-01T00:00:00Z")
        val visible = TombstoneVisibility.visibleItems(
            items = listOf(row),
            tombstones = listOf(
                TombstoneEntity("P2", "movie:550", "2027-01-01T00:00:00Z"),
                TombstoneEntity("P1", "movie:551", "2027-01-01T00:00:00Z")
            )
        )
        assertEquals(listOf(row), visible)
    }
}
