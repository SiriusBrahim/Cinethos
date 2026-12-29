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
)

class CloudRequestException(
    message: String,
    val httpStatus: Int,
    val errorCode: String,
    val retryable: Boolean
) : Exception(message)

class CloudConfigurationException(message: String) : Exception(message)
