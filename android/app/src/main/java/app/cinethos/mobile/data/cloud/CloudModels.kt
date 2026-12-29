package app.cinethos.mobile.data.cloud

import org.json.JSONObject

data class CloudSession(
    val userId: String,
    val email: String?,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochMs: Long
)

data class CloudAuthResult(
    val session: CloudSession?,
    val emailVerificationRequired: Boolean
)

data class CloudRecord(
    val id: String,
    val profileId: String,
    val kind: String,
    val key: String,
    val revision: Int,
    val updatedAt: String,
    val deletedAt: String?,
    val deviceId: String,
    val payload: JSONObject?
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("profileId", profileId)
        .put("kind", kind)
        .put("key", key)
        .put("revision", revision)
        .put("updatedAt", updatedAt)
        .put("deletedAt", deletedAt ?: JSONObject.NULL)
        .put("deviceId", deviceId)
        .put("payload", payload ?: JSONObject.NULL)

    companion object {
        fun fromJson(json: JSONObject): CloudRecord? {
            val id = json.optString("id")
            val profileId = json.optString("profileId")
            val kind = json.optString("kind")
            val key = json.optString("key")
            if (id.isBlank() || profileId.isBlank() || key.isBlank() || kind !in setOf("profile", "item")) {
                return null
            }
            val deletedAt = json.opt("deletedAt")?.takeIf { it != JSONObject.NULL } as? String
            return CloudRecord(
                id = id,
                profileId = profileId,
                kind = kind,
                key = key,
                revision = json.optInt("revision", 1).coerceAtLeast(1),
                updatedAt = json.optString("updatedAt"),
                deletedAt = deletedAt?.takeIf { it.isNotBlank() },
                deviceId = json.optString("deviceId", "unknown"),
                payload = json.optJSONObject("payload")
            )
        }
    }
}

/** One optimistic write: [expectedRevision] is the server revision the client saw (0 for a new row). */
data class CloudPushRequest(
    val record: CloudRecord,
    val expectedRevision: Int
)

data class CloudPushResult(
    val acceptedIds: Set<String>,
    val conflicts: List<CloudSyncConflict>
)

data class CloudRemoteProfile(
    val profileId: String,
    val name: String,
    val updatedAt: String
)

interface CloudGateway {
    suspend fun signUp(email: String, password: String): CloudAuthResult
    suspend fun signIn(email: String, password: String): CloudSession
    suspend fun refresh(refreshToken: String): CloudSession
    suspend fun signOut(session: CloudSession)
    suspend fun requestPasswordReset(email: String)
    suspend fun resendVerification(email: String)
    suspend fun pullRecords(session: CloudSession): List<CloudRecord>
    suspend fun pushRecords(session: CloudSession, requests: List<CloudPushRequest>): CloudPushResult
    suspend fun deleteAccount(session: CloudSession)
}

class CloudRequestException(
    message: String,
    val httpStatus: Int,
    val errorCode: String,
    val retryable: Boolean
) : Exception(message)

class CloudConfigurationException(message: String) : Exception(message)

data class CloudSyncConflict(
    val id: String,
    val reason: String,
    val local: CloudRecord?,
    val remote: CloudRecord
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("reason", reason)
        .put("local", local?.toJson() ?: JSONObject.NULL)
        .put("remote", remote.toJson())

    companion object {
        fun fromJson(json: JSONObject): CloudSyncConflict? {
            val id = json.optString("id")
            val reason = json.optString("reason")
            val remote = json.optJSONObject("remote")?.let { CloudRecord.fromJson(it) } ?: return null
            if (id.isBlank() || reason.isBlank()) return null
            return CloudSyncConflict(
                id = id,
                reason = reason,
                local = json.optJSONObject("local")?.let { CloudRecord.fromJson(it) },
                remote = remote
            )
        }
    }
}

data class CloudSyncPlan(
    val pull: List<CloudRecord>,
    val push: List<CloudRecord>,
    val conflicts: List<CloudSyncConflict>,
    val localCount: Int,
    val remoteCount: Int,
    val unchanged: Int
)

data class CloudSyncReport(
    val ok: Boolean,
    val pulled: Int,
    val pushed: Int,
    val conflicts: List<CloudSyncConflict>,
    val retryable: Boolean,
    val error: String? = null,
    val skippedBusy: Boolean = false
)
