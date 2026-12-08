package app.cinethos.mobile.domain.library

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A4 — HTML `dashboard.ts` etkinlik alanları: completedAt, watchedAt, ratedAt,
 * addedAt, firstAddedAt, updatedAt. Eksik alan için değer uydurulmaz.
 *
 * Robolectric runner gerekir: payload `org.json` ile okunur, düz JVM testinde
 * android.jar stub'ları gerçek JSON ayrıştırması yapmaz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ItemTimestampsTest {

    private fun item(payload: String, updatedAt: String? = null) = SavedItemEntity(
        profileId = "PROFILE-A",
        mediaType = "movie",
        mediaId = "42",
        title = "Örnek",
        status = "completed",
        personalRating = null,
        updatedAt = updatedAt,
        payloadJson = payload
    )

    private fun ms(iso: String): Long = java.time.Instant.parse(iso).toEpochMilli()

    @Test
    fun ratingTimestampIsReadFromRatedAt() {
        val entity = item("""{"ratedAt":"2026-05-01T10:00:00Z"}""")
        assertEquals(ms("2026-05-01T10:00:00Z"), ItemTimestamps.effectiveMs(entity))
    }

    @Test
    fun firstAddedAtIsUsedWhenOtherActivityIsMissing() {
        val entity = item("""{"firstAddedAt":"2024-01-02T00:00:00Z"}""")
        assertEquals(ms("2024-01-02T00:00:00Z"), ItemTimestamps.effectiveMs(entity))
    }

    @Test
    fun latestActivityWinsAcrossHtmlFields() {
        val entity = item(
            """{"addedAt":"2024-01-01T00:00:00Z",""" +
                """"watchedAt":"2026-02-01T00:00:00Z",""" +
                """"updatedAt":"2026-03-01T00:00:00Z"}""",
            updatedAt = "2026-03-01T00:00:00Z"
        )
        assertEquals(ms("2026-03-01T00:00:00Z"), ItemTimestamps.effectiveMs(entity))
    }

    @Test
    fun noteOnlyUpdateDoesNotOutrankRealWatchActivity() {
        // Yalnız not düzenlemesi updatedAt'i ilerletse bile watchedAt daha yeniyse
        // son etkinlik yanlış biçimde "şimdi" görünmemeli.
        val entity = item(
            """{"watchedAt":"2026-02-01T00:00:00Z","updatedAt":"2026-02-01T00:00:00Z"}""",
            updatedAt = "2026-02-01T00:00:00Z"
        )
        assertEquals(ms("2026-02-01T00:00:00Z"), ItemTimestamps.effectiveMs(entity))
    }

    @Test
    fun malformedPayloadFallsBackToRowTimestamp() {
        val entity = item("not-json", updatedAt = "2026-04-04T00:00:00Z")
        assertEquals(ms("2026-04-04T00:00:00Z"), ItemTimestamps.effectiveMs(entity))
    }

    @Test
    fun missingTimestampsReturnNullInsteadOfAFakeValue() {
        assertNull(ItemTimestamps.effectiveMs(item("""{"id":42}""")))
        assertNull(ItemTimestamps.addedMs(item("""{"id":42}""")))
    }

    @Test
    fun addedTimeReadsAddedAtAndPrefersTheEarliestValue() {
        val entity = item(
            """{"addedAt":"2025-06-01T00:00:00Z","firstAddedAt":"2024-01-01T00:00:00Z"}"""
        )
        assertEquals(ms("2024-01-01T00:00:00Z"), ItemTimestamps.addedMs(entity))
    }

    @Test
    fun addedTimeIgnoresLaterInteractions() {
        // Eklenme tarihi sıralaması, bir izleme/puan güncellemesini "yeni eklendi" saymaz.
        val entity = item(
            """{"addedAt":"2024-01-01T00:00:00Z","watchedAt":"2026-02-01T00:00:00Z"}""",
            updatedAt = "2026-03-01T00:00:00Z"
        )
        assertEquals(ms("2024-01-01T00:00:00Z"), ItemTimestamps.addedMs(entity))
    }
}
