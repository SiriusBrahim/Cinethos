package app.cinethos.mobile.ui

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.ui.model.CustomItemDraft
import app.cinethos.mobile.ui.model.CustomItemField
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.toLibraryPayload
import app.cinethos.mobile.ui.model.toMediaUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Faz 2/E — özel içerik doğrulaması ve yedek uyumlu payload.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomItemDraftTest {

    @Test
    fun blankTitleIsRejected() {
        val errors = CustomItemDraft(title = "   ").validate()
        assertEquals(CustomItemField.TITLE, errors.single().field)
    }

    @Test
    fun posterMustBeHttps() {
        val http = CustomItemDraft(title = "Film", posterUrl = "http://example.com/p.jpg").validate()
        assertEquals(CustomItemField.POSTER, http.single().field)

        val notAUrl = CustomItemDraft(title = "Film", posterUrl = "example.com/p.jpg").validate()
        assertEquals(CustomItemField.POSTER, notAUrl.single().field)

        assertTrue(CustomItemDraft(title = "Film", posterUrl = "https://example.com/p.jpg").isValid())
    }

    @Test
    fun yearAndRatingRangesMatchTheWebModal() {
        assertEquals(
            CustomItemField.YEAR,
            CustomItemDraft(title = "Film", year = "1800").validate().single().field
        )
        assertEquals(
            CustomItemField.YEAR,
            CustomItemDraft(title = "Film", year = "2101").validate().single().field
        )
        assertEquals(
            CustomItemField.RATING,
            CustomItemDraft(title = "Film", rating = "11").validate().single().field
        )
        assertTrue(CustomItemDraft(title = "Film", year = "2026", rating = "8,5").isValid())
    }

    @Test
    fun newDraftGeneratesAStableCustomIdentity() {
        val ui = CustomItemDraft(title = "Kendi Filmi").toMediaUi(
            profileId = "PROFILE-A",
            idFactory = { "custom-1" }
        )
        assertEquals("custom-1", ui.mediaId)
        assertEquals("movie:custom-1", ui.key)
        assertTrue(ui.isCustom)
        assertEquals(WatchStatus.WATCHLIST, ui.watchStatus)
    }

    @Test
    fun editingKeepsIdentityPersonalRatingAndPreferences() {
        val existing = CustomItemDraft(title = "Eski", year = "1999").toMediaUi(
            profileId = "PROFILE-A",
            idFactory = { "custom-7" }
        ).copy(personalRating = 9.0, specialStatus = WatchStatus.HIDDEN)

        val edited = CustomItemDraft(
            title = "Yeni Başlık",
            year = "2020",
            status = WatchStatus.COMPLETED,
            mediaId = existing.mediaId
        ).toMediaUi(profileId = "PROFILE-A", existing = existing)

        assertEquals("custom-7", edited.mediaId)
        assertEquals("Yeni Başlık", edited.title)
        assertEquals(WatchStatus.COMPLETED, edited.watchStatus)
        assertEquals(9.0, edited.personalRating!!, 0.001)
        assertEquals(WatchStatus.HIDDEN, edited.specialStatus)
    }

    @Test
    fun payloadRoundTripsTheCustomContract() {
        val ui = CustomItemDraft(
            title = "Kendi Filmi",
            year = "2026",
            rating = "8.5",
            posterUrl = "https://example.com/p.jpg",
            status = WatchStatus.WATCHING
        ).toMediaUi(profileId = "PROFILE-A", idFactory = { "custom-9" })

        val entity = SavedItemEntity(
            profileId = "PROFILE-A",
            mediaType = ui.mediaType,
            mediaId = ui.mediaId,
            title = ui.title,
            status = ui.watchStatus,
            personalRating = null,
            updatedAt = null,
            payloadJson = ui.toLibraryPayload()
        )
        val back = entity.toMediaUi()

        assertTrue("custom bayrağı yedeğe yazılmalı", back.isCustom)
        assertEquals("Kendi Filmi", back.title)
        assertEquals("2026", back.year)
        assertEquals(8.5, back.voteAverage!!, 0.001)
        assertEquals("https://example.com/p.jpg", back.posterUrl)
        assertEquals(WatchStatus.WATCHING, back.watchStatus)
        assertFalse(back.personalRatingText != null)
    }
}
