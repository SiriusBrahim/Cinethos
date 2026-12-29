package app.cinethos.mobile.data.cloud

import android.content.Context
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
            base = mapOf(record.id to record),
            conflicts = listOf(conflict),
            pendingIds = setOf("PROFILE-A:item:movie:12"),
            lastSyncAt = "2026-06-01T00:00:00Z",
            lastError = "network",
            lastRetryable = true
        )
        store.write("user-a", state)

        val restored = store.read("user-a")
        assertEquals(setOf("PROFILE-A"), restored.linkedProfileIds)
        assertEquals(record.id, restored.base.getValue(record.id).id)
        assertEquals("Arrival", restored.base.getValue(record.id).payload?.optString("title"))
        assertEquals(1, restored.conflicts.size)
        assertEquals("both-modified", restored.conflicts.single().reason)
        assertEquals(setOf("PROFILE-A:item:movie:12"), restored.pendingIds)
        assertEquals("2026-06-01T00:00:00Z", restored.lastSyncAt)
        assertEquals("network", restored.lastError)
        assertTrue(restored.lastRetryable)

        val raw = context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE)
            .getString("user_user-a", "").orEmpty()
        assertFalse(raw.contains("accessToken"))
        assertFalse(raw.contains("refreshToken"))
        assertFalse(raw.contains("password"))
    }

    @Test fun accountsAreIsolatedAndCorruptStateFailsClosedToEmptyBase() {
        store.write("user-a", CloudSyncState(linkedProfileIds = setOf("PROFILE-A"), pendingIds = setOf("x")))
        val other = store.read("user-b")
        assertTrue(other.linkedProfileIds.isEmpty())
        assertTrue(other.base.isEmpty())
        assertTrue(other.pendingIds.isEmpty())

        context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE)
            .edit().putString("user_user-a", "{broken").commit()
        val corrupt = store.read("user-a")
        assertTrue(corrupt.linkedProfileIds.isEmpty())
        assertTrue(corrupt.base.isEmpty())
    }
}
