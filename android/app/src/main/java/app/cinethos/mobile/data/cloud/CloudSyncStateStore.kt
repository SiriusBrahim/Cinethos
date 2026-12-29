package app.cinethos.mobile.data.cloud

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CloudSyncState(
    val linkedProfileIds: Set<String> = emptySet(),
    val base: Map<String, CloudRecord> = emptyMap(),
    val conflicts: List<CloudSyncConflict> = emptyList(),
    val pendingIds: Set<String> = emptySet(),
    val lastSyncAt: String? = null,
    val lastError: String? = null,
    val lastRetryable: Boolean = false
)

/**
 * Per-account sync state: linked local profiles, last successful cloud base,
 * pending outbox IDs and unresolved conflicts. It never stores tokens or
 * passwords. State is keyed by the authenticated user id so two accounts on
 * the same device cannot share a base snapshot or linked-profile mapping.
 */
class CloudSyncStateStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun read(userId: String): CloudSyncState {
        val raw = preferences.getString(key(userId), null) ?: return CloudSyncState()
        return runCatching {
            val json = JSONObject(raw)
            val linked = json.optJSONArray("linkedProfiles").toStringSet(PROFILE_ID)
            val pending = json.optJSONArray("pendingIds").toStringSet(RECORD_ID)
            val base = linkedMapOf<String, CloudRecord>()
            json.optJSONObject("base")?.let { objectValue ->
                val keys = objectValue.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val record = objectValue.optJSONObject(id)?.let { CloudRecord.fromJson(it) }
                    if (record != null) base[id] = record
                }
            }
            val conflicts = mutableListOf<CloudSyncConflict>()
            json.optJSONArray("conflicts")?.let { array ->
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let { entry ->
                        CloudSyncConflict.fromJson(entry)?.let { conflicts += it }
                    }
                }
            }
            CloudSyncState(
                linkedProfileIds = linked,
                base = base,
                conflicts = conflicts,
                pendingIds = pending,
                lastSyncAt = json.optString("lastSyncAt").takeIf { it.isNotBlank() },
                lastError = json.optString("lastError").takeIf { it.isNotBlank() },
                lastRetryable = json.optBoolean("lastRetryable", false)
            )
        }.getOrElse { CloudSyncState() }
    }

    @Synchronized
    fun write(userId: String, state: CloudSyncState) {
        val json = JSONObject()
            .put("version", 1)
            .put("linkedProfiles", JSONArray(state.linkedProfileIds.sorted()))
            .put("pendingIds", JSONArray(state.pendingIds.sorted()))
            .put("lastSyncAt", state.lastSyncAt ?: JSONObject.NULL)
            .put("lastError", state.lastError ?: JSONObject.NULL)
            .put("lastRetryable", state.lastRetryable)
        val base = JSONObject()
        state.base.toSortedMap().forEach { (id, record) -> base.put(id, record.toJson()) }
        json.put("base", base)
        val conflicts = JSONArray()
        state.conflicts.forEach { conflicts.put(it.toJson()) }
        json.put("conflicts", conflicts)
        check(preferences.edit().putString(key(userId), json.toString()).commit()) {
            "Bulut senkronizasyon durumu kaydedilemedi."
        }
    }

    private fun key(userId: String): String = "user_" + userId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun JSONArray?.toStringSet(pattern: Regex): Set<String> {
        if (this == null) return emptySet()
        val result = linkedSetOf<String>()
        for (index in 0 until length()) {
            val value = optString(index)
            if (value.isNotBlank() && value.matches(pattern)) result += value
        }
        return result
    }

    private companion object {
        const val PREFERENCES_NAME = "cinethos_cloud_sync_state"
        val PROFILE_ID = Regex("[A-Za-z0-9_-]{1,100}")
        val RECORD_ID = Regex("[A-Za-z0-9_.:-]{1,400}")
    }
}
