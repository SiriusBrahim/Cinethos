package app.cinethos.mobile.data.cloud

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSyncPlannerTest {
    private fun record(
        id: String = "P1:item:movie:10",
        profileId: String = "P1",
        kind: String = "item",
        key: String = "movie:10",
        revision: Int = 1,
        updatedAt: String = "2026-01-01T00:00:00Z",
        deletedAt: String? = null,
        payload: JSONObject? = JSONObject().put("title", "Arrival")
    ) = CloudRecord(id, profileId, kind, key, revision, updatedAt, deletedAt, "device-a", payload)

    @Test fun remoteOnlyRecordIsPulled() {
        val remote = record()
        val plan = CloudSyncPlanner.plan(emptyList(), listOf(remote))
        assertEquals(listOf(remote.id), plan.pull.map { it.id })
        assertTrue(plan.push.isEmpty())
        assertTrue(plan.conflicts.isEmpty())
    }

    @Test fun localOnlyRecordIsPushed() {
        val local = record()
        val plan = CloudSyncPlanner.plan(listOf(local), emptyList())
        assertEquals(listOf(local.id), plan.push.map { it.id })
        assertTrue(plan.pull.isEmpty())
    }

    @Test fun unchangedBaseProducesNoWork() {
        val local = record()
        val remote = local.copy(deviceId = "device-b")
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(local.id to local))
        assertEquals(0, plan.pull.size)
        assertEquals(0, plan.push.size)
        assertEquals(1, plan.unchanged)
    }

    @Test fun localChangeIsPushedWhenRemoteUnchanged() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z", payload = JSONObject().put("title", "Local"))
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(base), mapOf(base.id to base))
        assertEquals(listOf(base.id), plan.push.map { it.id })
        assertTrue(plan.pull.isEmpty())
    }

    @Test fun remoteChangeIsPulledWhenLocalUnchanged() {
        val base = record()
        val remote = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z", payload = JSONObject().put("title", "Remote"))
        val plan = CloudSyncPlanner.plan(listOf(base), listOf(remote), mapOf(base.id to base))
        assertEquals(listOf(base.id), plan.pull.map { it.id })
        assertTrue(plan.push.isEmpty())
    }

    @Test fun bothModifiedWithDifferentPayloadIsConflictNotOverwrite() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z", payload = JSONObject().put("title", "Local"))
        val remote = base.copy(revision = 2, updatedAt = "2026-02-02T00:00:00Z", payload = JSONObject().put("title", "Remote"))
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(1, plan.conflicts.size)
        assertEquals("both-modified", plan.conflicts.single().reason)
        assertTrue(plan.pull.isEmpty())
        assertTrue(plan.push.isEmpty())
    }

    @Test fun bothModifiedWithEquivalentPayloadDoesNotConflict() {
        val base = record(payload = JSONObject().put("title", "A").put("status", "watchlist"))
        val local = base.copy(
            revision = 2,
            updatedAt = "2026-02-01T00:00:00Z",
            payload = JSONObject().put("status", "watchlist").put("title", "A")
        )
        val remote = base.copy(revision = 3, updatedAt = "2026-02-02T00:00:00Z")
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertTrue(plan.conflicts.isEmpty())
        assertEquals(1, plan.unchanged)
    }

    @Test fun newerRemoteTombstoneIsPulled() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z")
        val remote = base.copy(revision = 2, updatedAt = "2026-03-01T00:00:00Z", deletedAt = "2026-03-01T00:00:00Z", payload = null)
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(listOf(remote.id), plan.pull.map { it.id })
        assertTrue(plan.conflicts.isEmpty())
    }

    @Test fun remoteTombstoneOlderThanLocalEditIsConflict() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-04-01T00:00:00Z")
        val remote = base.copy(revision = 2, updatedAt = "2026-03-01T00:00:00Z", deletedAt = "2026-03-01T00:00:00Z", payload = null)
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(1, plan.conflicts.size)
        assertEquals("deleted-remotely-but-edited-locally", plan.conflicts.single().reason)
        assertEquals(local, plan.conflicts.single().local)
        assertEquals(remote, plan.conflicts.single().remote)
    }

    @Test fun newerLocalTombstoneIsPushed() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-03-01T00:00:00Z", deletedAt = "2026-03-01T00:00:00Z", payload = null)
        val remote = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z")
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(listOf(local.id), plan.push.map { it.id })
    }

    @Test fun localTombstoneOlderThanRemoteEditIsConflict() {
        val base = record()
        val local = base.copy(revision = 2, updatedAt = "2026-02-01T00:00:00Z", deletedAt = "2026-02-01T00:00:00Z", payload = null)
        val remote = base.copy(revision = 2, updatedAt = "2026-03-01T00:00:00Z")
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(1, plan.conflicts.size)
        assertEquals("both-modified", plan.conflicts.single().reason)
    }

    @Test fun bothDeletedIsUnchanged() {
        val base = record(deletedAt = "2026-02-01T00:00:00Z", payload = null)
        val local = base.copy(revision = 2)
        val remote = base.copy(revision = 2, deviceId = "device-b")
        val plan = CloudSyncPlanner.plan(listOf(local), listOf(remote), mapOf(base.id to base))
        assertEquals(0, plan.pull.size)
        assertEquals(0, plan.push.size)
        assertEquals(1, plan.unchanged)
    }

    @Test fun resolveConflictKeepLocalBumpsRevisionAndPullUsesRemote() {
        val local = record(revision = 2, payload = JSONObject().put("title", "Local"))
        val remote = record(revision = 3, payload = JSONObject().put("title", "Remote"))
        val conflict = CloudSyncConflict(local.id, "both-modified", local, remote)
        val (push, pull) = CloudSyncPlanner.resolveConflict(conflict, keepLocal = true)
        assertEquals(4, push!!.revision)
        assertEquals("Local", push.payload?.optString("title"))
        assertNull(pull)
        val (push2, pull2) = CloudSyncPlanner.resolveConflict(conflict, keepLocal = false)
        assertNull(push2)
        assertEquals(remote, pull2)
    }

    @Test fun stableStringifyIgnoresKeyOrder() {
        val a = JSONObject().put("b", 2).put("a", JSONObject().put("y", true).put("x", "z"))
        val b = JSONObject().put("a", JSONObject().put("x", "z").put("y", true)).put("b", 2)
        assertEquals(CloudSyncPlanner.stableStringify(a), CloudSyncPlanner.stableStringify(b))
    }
}
