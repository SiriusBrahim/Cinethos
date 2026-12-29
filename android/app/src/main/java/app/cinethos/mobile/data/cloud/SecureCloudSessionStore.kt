package app.cinethos.mobile.data.cloud

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

/** Session storage boundary. Only the Android implementation persists tokens. */
interface CloudSessionStore {
    fun read(): CloudSession?
    fun write(session: CloudSession)
    fun clear()
}

/**
 * Access and refresh tokens are stored only in Android Keystore-backed
 * encrypted preferences. They are intentionally excluded from Room backups
 * and user-export documents.
 */
class SecureCloudSessionStore(context: Context) : CloudSessionStore {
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
    override fun read(): CloudSession? {
        val raw = preferences.getString(KEY_SESSION, null) ?: return null
        return CloudSessionCodec.decode(raw)
    }

    @Synchronized
    override fun write(session: CloudSession) {
        val raw = CloudSessionCodec.encode(session)
        check(preferences.edit().putString(KEY_SESSION, raw).commit()) {
            "Cloud session could not be persisted."
        }
    }

    @Synchronized
    override fun clear() {
        check(preferences.edit().remove(KEY_SESSION).commit()) {
            "Cloud session could not be cleared."
        }
    }

    private companion object {
        const val KEY_SESSION = "session_v1"
    }
}

/** JSON codec for encrypted session payloads; never logs token values. */
object CloudSessionCodec {
    fun encode(session: CloudSession): String {
        require(session.userId.isNotBlank() && session.accessToken.isNotBlank() && session.refreshToken.isNotBlank()) {
            "Oturum bilgisi eksik."
        }
        return JSONObject()
            .put("userId", session.userId)
            .put("email", session.email ?: JSONObject.NULL)
            .put("accessToken", session.accessToken)
            .put("refreshToken", session.refreshToken)
            .put("expiresAtEpochMs", session.expiresAtEpochMs)
            .toString()
    }

    fun decode(raw: String): CloudSession? = runCatching {
        val json = JSONObject(raw)
        val session = CloudSession(
            userId = json.getString("userId"),
            email = json.optString("email").takeIf { it.isNotBlank() },
            accessToken = json.getString("accessToken"),
            refreshToken = json.getString("refreshToken"),
            expiresAtEpochMs = json.getLong("expiresAtEpochMs")
        )
        if (session.userId.isBlank() || session.accessToken.isBlank() || session.refreshToken.isBlank()) null
        else session
    }.getOrNull()
}
