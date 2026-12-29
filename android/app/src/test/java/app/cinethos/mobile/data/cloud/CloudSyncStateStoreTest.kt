package app.cinethos.mobile.data.cloud

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSyncStateStoreTest {
    private lateinit var context: Context
    private lateinit var store: CloudSyncStateStore

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE).edit().clear().commit()
        store = CloudSyncStateStore(context)
    }

    private fun prefs() = context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE)

    @Test fun stateIsPersistedPerUserWithoutTokens() {
        val record = CloudRecord(
            "PROFILE-A:item:movie:10", "PROFILE-A", "item", "movie:10", 2,
            "2026-01-01T00:00:00Z", null, "device-a", JSONObject().put("title", "Arrival")
        )
        val conflict = CloudSyncConflict(
            "PROFILE-A:item:movie:11", "both-modified", record.copy(id = "PROFILE-A:item:movie:11", key = "movie:11"), record
        )
        val state = CloudSyncState(
            linkedProfileIds = setOf("PROFILE-A"),
            profileSelectionInitialized = true,
            base = mapOf(record.id to record),
            conflicts = listOf(conflict),
            pendingIds = setOf("PROFILE-A:item:movie:12"),
            lastSyncAt = "2026-06-01T00:00:00Z",
            lastError = "network",
            lastRetryable = true
        )
        store.write("user-a", state)

        val restored = store.read("user-a")
        assertFalse(restored.corrupt)
        assertEquals(setOf("PROFILE-A"), restored.linkedProfileIds)
        assertTrue(restored.profileSelectionInitialized)
        assertEquals(record.id, restored.base.getValue(record.id).id)
        assertEquals("Arrival", restored.base.getValue(record.id).payload?.optString("title"))
        assertEquals(1, restored.conflicts.size)
        assertEquals(setOf("PROFILE-A:item:movie:12"), restored.pendingIds)

        val raw = prefs().getString("user_user-a", "").orEmpty()
        assertFalse(raw.contains("accessToken"))
        assertFalse(raw.contains("refreshToken"))
        assertFalse(raw.contains("password"))
    }

    @Test fun accountsAreIsolated() {
        store.write("user-a", CloudSyncState(linkedProfileIds = setOf("PROFILE-A"), profileSelectionInitialized = true, pendingIds = setOf("x")))
        val other = store.read("user-b")
        assertFalse(other.corrupt)
        assertTrue(other.linkedProfileIds.isEmpty())
        assertTrue(other.base.isEmpty())
        assertTrue(other.pendingIds.isEmpty())
    }

    @Test fun corruptJsonIsReportedAsCorruptInsteadOfEmptyBase() {
        prefs().edit().putString("user_user-a", "{broken").commit()
        val corrupt = store.read("user-a")
        assertTrue(corrupt.corrupt)
        assertTrue(corrupt.base.isEmpty())
        assertEquals(CloudSyncStateStore.CORRUPT_MESSAGE, corrupt.lastError)
        assertFalse(corrupt.lastRetryable)
        assertEquals(0, corrupt.conflicts.size)
    }

    @Test fun malformedBaseOrConflictsAreCorruptNotSilentlyDropped() {
        val valid = JSONObject()
            .put("version", 2)
            .put("profileSelectionInitialized", true)
            .put("linkedProfiles", JSONArray(listOf("PROFILE-A")))
            .put("pendingIds", JSONArray())
            .put("base", JSONObject().put("PROFILE-A:item:movie:10", JSONObject().put("id", "other")))
            .put("conflicts", JSONArray())
        prefs().edit().putString("user_user-a", valid.toString()).commit()
        assertTrue(store.read("user-a").corrupt)

        val badConflict = JSONObject()
            .put("version", 2)
            .put("profileSelectionInitialized", true)
            .put("linkedProfiles", JSONArray(listOf("PROFILE-A")))
            .put("pendingIds", JSONArray())
            .put("base", JSONObject())
            .put("conflicts", JSONArray(listOf(JSONObject().put("id", "x"))))
        prefs().edit().putString("user_user-b", badConflict.toString()).commit()
        assertTrue(store.read("user-b").corrupt)
    }

    @Test fun unsupportedVersionIsCorrupt() {
        val future = JSONObject()
            .put("version", 99)
            .put("linkedProfiles", JSONArray())
            .put("pendingIds", JSONArray())
            .put("base", JSONObject())
            .put("conflicts", JSONArray())
        prefs().edit().putString("user_user-a", future.toString()).commit()
        assertTrue(store.read("user-a").corrupt)
    }

    @Test fun version1StateMigratesWithoutLosingSelectionSemantics() {
        val record = CloudRecord(
            "PROFILE-A:item:movie:10", "PROFILE-A", "item", "movie:10", 2,
            "2026-01-01T00:00:00Z", null, "device-a", JSONObject().put("title", "Arrival")
        )
        val v1WithProfile = JSONObject()
            .put("version", 1)
            .put("linkedProfiles", JSONArray(listOf("PROFILE-A")))
            .put("pendingIds", JSONArray())
            .put("base", JSONObject().put(record.id, record.toJson()))
            .put("conflicts", JSONArray())
            .put("lastSyncAt", "2026-06-01T00:00:00Z")
        prefs().edit().putString("user_user-a", v1WithProfile.toString()).commit()
        val migrated = store.read("user-a")
        assertFalse(migrated.corrupt)
        assertEquals(setOf("PROFILE-A"), migrated.linkedProfileIds)
        assertTrue(migrated.profileSelectionInitialized)
        assertEquals(record.id, migrated.base.getValue(record.id).id)

        val v1Empty = JSONObject()
            .put("version", 1)
            .put("linkedProfiles", JSONArray())
            .put("pendingIds", JSONArray())
            .put("base", JSONObject())
            .put("conflicts", JSONArray())
        prefs().edit().putString("user_user-b", v1Empty.toString()).commit()
        val legacyEmpty = store.read("user-b")
        assertFalse(legacyEmpty.corrupt)
        assertFalse(legacyEmpty.profileSelectionInitialized)
    }
}
