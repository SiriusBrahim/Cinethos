package app.cinethos.mobile.data.cloud

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CloudSyncState(
    val linkedProfileIds: Set<String> = emptySet(),
    /** True once the user (or first sign-in) made an explicit profile choice. */
    val profileSelectionInitialized: Boolean = false,
    val base: Map<String, CloudRecord> = emptyMap(),
    val conflicts: List<CloudSyncConflict> = emptyList(),
    val pendingIds: Set<String> = emptySet(),
    val lastSyncAt: String? = null,
    val lastError: String? = null,
    val lastRetryable: Boolean = false,
    /** Stored JSON was unreadable or invalid; sync must fail closed. */
    val corrupt: Boolean = false
)

/**
 * Per-account sync state: linked local profiles, last successful cloud base,
 * pending outbox IDs and unresolved conflicts. It never stores tokens or
 * passwords. State is keyed by the authenticated user id so two accounts on
 * the same device cannot share a base snapshot or linked-profile mapping.
 *
 * Corrupt or unknown-version state is reported with [CloudSyncState.corrupt]
 * instead of silently becoming an empty base (which could cause an overwrite).
 */
class CloudSyncStateStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun read(userId: String): CloudSyncState {
        val raw = preferences.getString(key(userId), null) ?: return CloudSyncState()
        return try {
            parse(raw)
        } catch (_: Exception) {
            CloudSyncState(corrupt = true, lastError = CORRUPT_MESSAGE, lastRetryable = false)
        }
    }

    @Synchronized
    fun write(userId: String, state: CloudSyncState) {
        require(!state.corrupt) { "Bozuk senkronizasyon durumu yazılamaz." }
        val json = JSONObject()
            .put("version", CURRENT_VERSION)
            .put("profileSelectionInitialized", state.profileSelectionInitialized)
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

    private fun parse(raw: String): CloudSyncState {
        val json = JSONObject(raw)
        val version = if (json.has("version") && !json.isNull("version")) json.getInt("version") else -1
        if (version != 1 && version != CURRENT_VERSION) throw IllegalArgumentException("UNSUPPORTED_STATE_VERSION")
        val linked = json.requireArray("linkedProfiles").requireStringSet(PROFILE_ID)
        val initialized = when (version) {
            1 -> linked.isNotEmpty()
            else -> json.getBoolean("profileSelectionInitialized")
        }
        val pending = json.requireArray("pendingIds").requireStringSet(RECORD_ID)
        val baseJson = json.requireObject("base")
        val base = linkedMapOf<String, CloudRecord>()
        val keys = baseJson.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            if (!id.matches(RECORD_ID)) throw IllegalArgumentException("INVALID_BASE_KEY")
            val recordJson = baseJson.optJSONObject(id) ?: throw IllegalArgumentException("INVALID_BASE_RECORD")
            val record = CloudRecord.fromJson(recordJson) ?: throw IllegalArgumentException("INVALID_BASE_RECORD")
            if (record.id != id) throw IllegalArgumentException("INVALID_BASE_RECORD")
            base[id] = record
        }
        val conflicts = mutableListOf<CloudSyncConflict>()
        val conflictArray = json.requireArray("conflicts")
        for (index in 0 until conflictArray.length()) {
            val entry = conflictArray.optJSONObject(index) ?: throw IllegalArgumentException("INVALID_CONFLICT")
            conflicts += CloudSyncConflict.fromJson(entry) ?: throw IllegalArgumentException("INVALID_CONFLICT")
        }
        return CloudSyncState(
            linkedProfileIds = linked,
            profileSelectionInitialized = initialized,
            base = base,
            conflicts = conflicts,
            pendingIds = pending,
            lastSyncAt = json.optionalString("lastSyncAt"),
            lastError = json.optionalString("lastError"),
            lastRetryable = json.optBoolean("lastRetryable", false)
        )
    }

    private fun key(userId: String): String = "user_" + userId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun JSONObject.requireArray(name: String): JSONArray =
        optJSONArray(name) ?: throw IllegalArgumentException("INVALID_STATE_FIELD")

    private fun JSONObject.requireObject(name: String): JSONObject =
        optJSONObject(name) ?: throw IllegalArgumentException("INVALID_STATE_FIELD")

    private fun JSONObject.optionalString(name: String): String? {
        if (!has(name) || isNull(name)) return null
        val value = get(name)
        if (value !is String) throw IllegalArgumentException("INVALID_STATE_FIELD")
        return value.takeIf { it.isNotBlank() }
    }

    private fun JSONArray.requireStringSet(pattern: Regex): Set<String> {
        val result = linkedSetOf<String>()
        for (index in 0 until length()) {
            val value = opt(index)
            if (value !is String || value.isBlank() || !value.matches(pattern)) {
                throw IllegalArgumentException("INVALID_STATE_FIELD")
            }
            result += value
        }
        return result
    }

    companion object {
        const val CORRUPT_MESSAGE =
            "Senkronizasyon durumu okunamadı. Güvenlik için eşitleme durduruldu; veri kaybını önlemek adına hesaptan çıkıp yeniden giriş yap."
        private const val PREFERENCES_NAME = "cinethos_cloud_sync_state"
        private const val CURRENT_VERSION = 2
        private val PROFILE_ID = Regex("[A-Za-z0-9_-]{1,100}")
        private val RECORD_ID = Regex("[A-Za-z0-9_.:-]{1,400}")
    }
}
