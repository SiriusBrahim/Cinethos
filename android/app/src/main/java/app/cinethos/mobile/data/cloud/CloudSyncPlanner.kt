package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.core.time.IsoTime
import org.json.JSONArray
import org.json.JSONObject

/**
 * Conflict-safe sync planner. It never implements silent last-write-wins:
 * concurrent edits and delete/edit races become explicit conflicts.
 */
object CloudSyncPlanner {
    fun plan(
        local: List<CloudRecord>,
        remote: List<CloudRecord>,
        base: Map<String, CloudRecord> = emptyMap()
    ): CloudSyncPlan {
        val localById = local.filter { it.id.isNotBlank() }.associateBy { it.id }
        val remoteById = remote.filter { it.id.isNotBlank() }.associateBy { it.id }
        val pull = mutableListOf<CloudRecord>()
        val push = mutableListOf<CloudRecord>()
        val conflicts = mutableListOf<CloudSyncConflict>()
        var unchanged = 0

        val allIds = (localById.keys + remoteById.keys).sorted()
        for (id in allIds) {
            val localRecord = localById[id]
            val remoteRecord = remoteById[id]
            val baseRecord = base[id]

            if (remoteRecord == null) {
                if (localRecord != null) push += localRecord
                continue
            }

            if (isDeleted(remoteRecord)) {
                if (localRecord == null) {
                    unchanged += 1
                    continue
                }
                if (isDeleted(localRecord)) {
                    unchanged += 1
                    continue
                }
                if (deleteSupersedes(remoteRecord, localRecord)) {
                    pull += remoteRecord
                    continue
                }
                conflicts += CloudSyncConflict(
                    id = id,
                    reason = "deleted-remotely-but-edited-locally",
                    local = localRecord,
                    remote = remoteRecord
                )
                continue
            }

            if (localRecord == null) {
                pull += remoteRecord
                continue
            }

            if (isDeleted(localRecord)) {
                if (deleteSupersedes(localRecord, remoteRecord)) {
                    push += localRecord
                } else {
                    conflicts += CloudSyncConflict(id, "both-modified", localRecord, remoteRecord)
                }
                continue
            }

            val localChanged = changedSinceBase(localRecord, baseRecord)
            val remoteChanged = changedSinceBase(remoteRecord, baseRecord)
            if (!localChanged && !remoteChanged) {
                unchanged += 1
                continue
            }
            if (localChanged && !remoteChanged) {
                push += localRecord
                continue
            }
            if (!localChanged && remoteChanged) {
                pull += remoteRecord
                continue
            }
            if (recordsEquivalent(localRecord, remoteRecord)) {
                unchanged += 1
                continue
            }
            conflicts += CloudSyncConflict(id, "both-modified", localRecord, remoteRecord)
        }

        return CloudSyncPlan(
            pull = pull,
            push = push,
            conflicts = conflicts,
            localCount = localById.size,
            remoteCount = remoteById.size,
            unchanged = unchanged
        )
    }

    fun resolveConflict(conflict: CloudSyncConflict, keepLocal: Boolean): Pair<CloudRecord?, CloudRecord?> {
        if (!keepLocal) return null to conflict.remote
        val local = conflict.local ?: return null to conflict.remote
        val nextRevision = maxOf(local.revision, conflict.remote.revision) + 1
        return local.copy(
            revision = nextRevision,
            updatedAt = conflict.remote.updatedAt
        ) to null
    }

    fun changedSinceBase(record: CloudRecord?, base: CloudRecord?): Boolean {
        if (record == null) return false
        if (base == null) return true
        if (record.revision != base.revision) return true
        return record.updatedAt != base.updatedAt || (record.deletedAt ?: "") != (base.deletedAt ?: "")
    }

    fun recordsEquivalent(a: CloudRecord, b: CloudRecord): Boolean {
        if (a.kind != b.kind || a.profileId != b.profileId || a.key != b.key) return false
        if ((a.deletedAt ?: "") != (b.deletedAt ?: "")) return false
        val aPayload = a.payload
        val bPayload = b.payload
        if (aPayload == null || bPayload == null) return aPayload == null && bPayload == null
        return stableStringify(aPayload) == stableStringify(bPayload)
    }

    private fun isDeleted(record: CloudRecord?): Boolean = !record?.deletedAt.isNullOrBlank()

    private fun deleteSupersedes(record: CloudRecord, candidate: CloudRecord): Boolean {
        val deletedAt = record.deletedAt ?: return false
        val candidateAt = candidate.updatedAt
        val deletedMs = IsoTime.parseIso(deletedAt)
        val candidateMs = IsoTime.parseIso(candidateAt)
        return if (deletedMs != null && candidateMs != null) deletedMs >= candidateMs
        else deletedAt >= candidateAt
    }

    /** Key order independent JSON; deterministic and safe for equality checks. */
    fun stableStringify(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> {
            val keys = value.keys().asSequence().toList().sorted()
            keys.joinToString(prefix = "{", postfix = "}", separator = ",") { key ->
                JSONObject.quote(key) + ":" + stableStringify(value.opt(key))
            }
        }
        is JSONArray -> (0 until value.length()).joinToString(prefix = "[", postfix = "]", separator = ",") {
            stableStringify(value.opt(it))
        }
        is String -> JSONObject.quote(value)
        is Boolean, is Number -> value.toString()
        else -> JSONObject.quote(value.toString())
    }
}
