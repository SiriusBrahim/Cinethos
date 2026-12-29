package app.cinethos.mobile.data.cloud

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

/**
 * Access and refresh tokens are stored only in Android Keystore-backed
 * encrypted preferences. They are intentionally excluded from Room backups
 * and user-export documents.
 */
class SecureCloudSessionStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "cinethos_cloud_session",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    @Synchronized
    fun read(): CloudSession? {
        val raw = preferences.getString(KEY_SESSION, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            CloudSession(
                userId = json.getString("userId"),
                email = json.optString("email").takeIf { it.isNotBlank() },
                accessToken = json.getString("accessToken"),
                refreshToken = json.getString("refreshToken"),
                expiresAtEpochMs = json.getLong("expiresAtEpochMs")
            )
        }.getOrNull()
    }

    @Synchronized
    fun write(session: CloudSession) {
        require(session.userId.isNotBlank() && session.accessToken.isNotBlank() && session.refreshToken.isNotBlank())
        val json = JSONObject()
            .put("userId", session.userId)
            .put("email", session.email ?: JSONObject.NULL)
            .put("accessToken", session.accessToken)
            .put("refreshToken", session.refreshToken)
            .put("expiresAtEpochMs", session.expiresAtEpochMs)
        check(preferences.edit().putString(KEY_SESSION, json.toString()).commit()) {
            "Cloud session could not be persisted."
        }
    }

    @Synchronized
    fun clear() {
        check(preferences.edit().remove(KEY_SESSION).commit()) {
            "Cloud session could not be cleared."
        }
    }

    private companion object {
        const val KEY_SESSION = "session_v1"
    }
}
