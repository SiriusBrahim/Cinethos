package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudRecordMapperTest {
    private val profile = ProfileEntity(
        "PROFILE-A", "Ana Profil", "2026-01-01T00:00:00Z",
        """{"disliked":[],"hidden":[],"providers":[],"mood":"","reminders":false,"notified":[]}""",
        false, 3
    )
    private val item = SavedItemEntity(
        "PROFILE-A", "movie", "10", "Arrival", "watchlist", null,
        "2026-01-02T00:00:00Z", """{"title":"Arrival","media_type":"movie","status":"watchlist"}"""
    )
    private val actor = FavoriteActorEntity("PROFILE-A", 7, "Amy Adams", """{"id":7,"name":"Amy Adams"}""")
    private val tombstone = TombstoneEntity("PROFILE-A", "movie:20", "2026-01-03T00:00:00Z")

    @Test fun buildsDeterministicRecordsForProfileItemActorAndTombstone() {
        val records = CloudRecordMapper.buildLocalRecords(
            profiles = listOf(profile),
            itemsByProfile = mapOf("PROFILE-A" to listOf(item)),
            actorsByProfile = mapOf("PROFILE-A" to listOf(actor)),
            tombstonesByProfile = mapOf("PROFILE-A" to listOf(tombstone)),
            base = emptyMap(),
            deviceId = "device-a",
            nowIso = "2026-06-01T00:00:00Z"
        )
        assertEquals(setOf("PROFILE-A:profile:preferences", "PROFILE-A:item:movie:10", "PROFILE-A:item:movie:20"), records.map { it.id }.toSet())
        val profileRecord = records.first { it.kind == "profile" }
        assertEquals("Ana Profil", profileRecord.payload?.optString("name"))
        assertEquals(7L, profileRecord.payload?.optJSONArray("favoriteActors")?.getJSONObject(0)?.optLong("id"))
        val itemRecord = records.first { it.key == "movie:10" }
        assertEquals("Arrival", itemRecord.payload?.optString("title"))
        assertEquals(1, itemRecord.revision)
        val tombstoneRecord = records.first { it.key == "movie:20" }
        assertEquals("2026-01-03T00:00:00Z", tombstoneRecord.deletedAt)
        assertNull(tombstoneRecord.payload)
    }

    @Test fun unchangedContentKeepsBaseRevisionAndChangedContentIncrements() {
        val first = CloudRecordMapper.buildLocalRecords(
            listOf(profile), mapOf("PROFILE-A" to listOf(item)), emptyMap(), emptyMap(),
            emptyMap(), "device-a", "2026-06-01T00:00:00Z"
        )
        val base = first.associateBy { it.id }
        val same = CloudRecordMapper.buildLocalRecords(
            listOf(profile), mapOf("PROFILE-A" to listOf(item)), emptyMap(), emptyMap(),
            base, "device-b", "2026-06-02T00:00:00Z"
        )
        same.forEach { record ->
            assertEquals(1, record.revision)
            assertEquals(base.getValue(record.id).updatedAt, record.updatedAt)
        }
        val changedItem = item.copy(
            status = "completed",
            updatedAt = "2026-06-03T00:00:00Z",
            payloadJson = """{"title":"Arrival","media_type":"movie","status":"completed"}"""
        )
        val changed = CloudRecordMapper.buildLocalRecords(
            listOf(profile), mapOf("PROFILE-A" to listOf(changedItem)), emptyMap(), emptyMap(),
            base, "device-b", "2026-06-03T00:00:00Z"
        ).first { it.key == "movie:10" }
        assertEquals(2, changed.revision)
        assertEquals("2026-06-03T00:00:00Z", changed.updatedAt)
        assertEquals("completed", changed.payload?.optString("status"))
    }

    @Test fun tombstoneOlderThanLiveItemDoesNotDeleteItem() {
        val oldTombstone = TombstoneEntity("PROFILE-A", "movie:10", "2026-01-01T00:00:00Z")
        val records = CloudRecordMapper.buildLocalRecords(
            listOf(profile), mapOf("PROFILE-A" to listOf(item)), emptyMap(),
            mapOf("PROFILE-A" to listOf(oldTombstone)), emptyMap(), "device-a", "2026-06-01T00:00:00Z"
        )
        val record = records.first { it.key == "movie:10" }
        assertNull(record.deletedAt)
        assertEquals("Arrival", record.payload?.optString("title"))
    }

    @Test fun newerTombstoneWinsOverLiveItem() {
        val newTombstone = TombstoneEntity("PROFILE-A", "movie:10", "2026-01-04T00:00:00Z")
        val records = CloudRecordMapper.buildLocalRecords(
            listOf(profile), mapOf("PROFILE-A" to listOf(item)), emptyMap(),
            mapOf("PROFILE-A" to listOf(newTombstone)), emptyMap(), "device-a", "2026-06-01T00:00:00Z"
        )
        val record = records.first { it.key == "movie:10" }
        assertEquals("2026-01-04T00:00:00Z", record.deletedAt)
        assertNull(record.payload)
    }

    @Test fun remoteItemRecordMapsToValidRoomFields() {
        val record = CloudRecord(
            "PROFILE-A:item:movie:10", "PROFILE-A", "item", "movie:10", 2,
            "2026-05-01T00:00:00Z", null, "device-b",
            JSONObject().put("title", "Remote Film").put("status", "completed").put("personal_rating", 9)
        )
        CloudRecordMapper.validate(record)
        val mapped = CloudRecordMapper.itemFromRecord(record)
        assertEquals("PROFILE-A", mapped.profileId)
        assertEquals("movie", mapped.mediaType)
        assertEquals("10", mapped.mediaId)
        assertEquals("Remote Film", mapped.title)
        assertEquals("completed", mapped.status)
        assertEquals(9.0, mapped.personalRating!!, 0.001)
        assertEquals("Remote Film", JSONObject(mapped.payloadJson).optString("title"))
    }

    @Test fun remoteItemWithUnknownStatusFallsBackToWatchlist() {
        val record = CloudRecord(
            "PROFILE-A:item:tv:4", "PROFILE-A", "item", "tv:4", 1,
            "2026-05-01T00:00:00Z", null, "device-b",
            JSONObject().put("title", "Dizi").put("status", "corrupt")
        )
        assertEquals("watchlist", CloudRecordMapper.itemFromRecord(record).status)
    }

    @Test fun remoteProfileRecordMapsPreferencesAndActors() {
        val record = CloudRecord(
            "PROFILE-A:profile:preferences", "PROFILE-A", "profile", "preferences", 2,
            "2026-05-01T00:00:00Z", null, "device-b",
            JSONObject()
                .put("name", "Bulut Profili")
                .put("createdAt", "2026-02-01T00:00:00Z")
                .put("preferences", JSONObject().put("mood", "sakin"))
                .put("favoriteActors", org.json.JSONArray().put(JSONObject().put("id", 3).put("name", "Actor")))
                .put("isDemo", false)
                .put("sourceSchemaVersion", 3)
        )
        CloudRecordMapper.validate(record)
        val mapped = CloudRecordMapper.profileFromRecord(record)
        assertEquals("Bulut Profili", mapped.name)
        assertEquals("sakin", JSONObject(mapped.preferencesJson).optString("mood"))
        val actors = CloudRecordMapper.actorsFromProfileRecord(record, emptyList())!!
        assertEquals(1, actors.size)
        assertEquals("Actor", actors.single().name)
    }

    @Test fun validateRejectsMismatchedIdAndInvalidKeys() {
        val base = CloudRecord("P1:item:movie:10", "P1", "item", "movie:10", 1, "t", null, "d", JSONObject())
        CloudRecordMapper.validate(base)
        val badId = base.copy(id = "P2:item:movie:10")
        assertTrue(runCatching { CloudRecordMapper.validate(badId) }.isFailure)
        val badKey = base.copy(key = "book:10", id = "P1:item:book:10")
        assertTrue(runCatching { CloudRecordMapper.validate(badKey) }.isFailure)
        val badProfile = base.copy(profileId = "bad id", id = "bad id:item:movie:10")
        assertTrue(runCatching { CloudRecordMapper.validate(badProfile) }.isFailure)
        assertFalse(runCatching { CloudRecordMapper.validate(base) }.isFailure)
    }

    @Test fun profileTombstoneIsRejected() {
        val record = CloudRecord(
            "P1:profile:preferences", "P1", "profile", "preferences", 2,
            "2026-05-01T00:00:00Z", "2026-05-01T00:00:00Z", "device-b", null
        )
        assertTrue(runCatching { CloudRecordMapper.profileFromRecord(record) }.isFailure)
    }
}
