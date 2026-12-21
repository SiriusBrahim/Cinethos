package app.cinethos.mobile.data.migration

import org.json.JSONArray
import org.json.JSONObject

/**
 * A1 — eski WebView/Capacitor `localStorage` içeriğini mevcut yedek
 * sözleşmesine (v3) çevirir.
 *
 * HTML anahtarları (`src/features/profile/profile-storage.ts`):
 *  - `cinetrack.profiles.v1`
 *  - `cinetrack.activeProfile.v1`
 *  - `cinetrack.profile.<id>.watchlist.v1`
 *  - `cinetrack.profile.<id>.preferences.v1`
 *  - `cinetrack_fav_actors_<id>`, `cinetrack_deleted_keys_<id>`
 *
 * Saf fonksiyondur; WebView veya cihaz gerektirmez. Çıktı mevcut
 * `CinethosBackupRepository` MERGE yoluyla içe aktarılır.
 */
object LegacyWebStorageSnapshot {
    const val PROFILES_KEY = "cinetrack.profiles.v1"
    const val ACTIVE_PROFILE_KEY = "cinetrack.activeProfile.v1"
    const val PROFILE_NAME_KEY = "cinetrack.profile.v1"
    const val BACKUP_VERSION = 3
    const val DEFAULT_PROFILE_ID = "profile-default"

    private val PROFILE_ID = Regex("^profile-[A-Za-z0-9_-]{1,60}$")

    /** Eski depodan okunan ham içeriği hata ayıklama için JSON'a yazar. */
    fun dump(localStorage: Map<String, String>): String = JSONObject(localStorage as Map<*, *>).toString()

    /**
     * Eski depo boşsa veya kullanılabilir veri yoksa `null` döner. `null`
     * "göç edilecek bir şey yok" anlamındadır; boş yedek yazılmaz.
     */
    fun toBackupJson(localStorage: Map<String, String>): String? {
        val profiles = declaredProfiles(localStorage).ifEmpty { legacySingleProfile(localStorage) }
            .filter { hasContent(it) }
        if (profiles.isEmpty()) return null
        val active = localStorage[ACTIVE_PROFILE_KEY]?.trim()
            ?.takeIf { candidate -> profiles.any { it.optString("id") == candidate } }
            ?: profiles.first().optString("id")
        return JSONObject()
            .put("version", BACKUP_VERSION)
            .put("activeProfileId", active)
            .put("profiles", JSONArray(profiles))
            .toString()
    }

    private fun declaredProfiles(localStorage: Map<String, String>): List<JSONObject> {
        val raw = localStorage[PROFILES_KEY] ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<JSONObject>()
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            val id = entry.optString("id").trim()
            if (!PROFILE_ID.matches(id)) continue
            val name = entry.optString("name").trim().ifBlank { "Profilim" }
            result.add(profileObject(id, name, localStorage))
        }
        return result
    }

    /** Eski tek profilli sürüm: ad `cinetrack.profile.v1` anahtarındadır. */
    private fun legacySingleProfile(localStorage: Map<String, String>): List<JSONObject> {
        val id = DEFAULT_PROFILE_ID
        val name = localStorage[PROFILE_NAME_KEY]?.trim()?.takeIf { it.isNotEmpty() } ?: "Profilim"
        val profile = profileObject(id, name, localStorage)
        return if (hasContent(profile)) listOf(profile) else emptyList()
    }

    private fun profileObject(id: String, name: String, localStorage: Map<String, String>): JSONObject {
        val profile = JSONObject()
            .put("id", id)
            .put("name", name.take(40))
            .put(
                "preferences",
                optJson(localStorage["cinetrack.profile.$id.preferences.v1"], JSONObject())
            )
            .put(
                "items",
                optJson(localStorage["cinetrack.profile.$id.watchlist.v1"], JSONArray())
            )
            .put(
                "favoriteActors",
                optJson(localStorage["cinetrack_fav_actors_$id"], JSONArray())
            )
        val deleted = optJson(localStorage["cinetrack_deleted_keys_$id"], JSONObject())
        if (deleted.length() > 0) profile.put("deleted_keys", deleted)
        return profile
    }

    private fun hasContent(profile: JSONObject): Boolean =
        profile.optJSONArray("items")?.length()?.let { it > 0 } == true ||
            profile.optJSONArray("favoriteActors")?.length()?.let { it > 0 } == true ||
            profile.optJSONObject("deleted_keys")?.length()?.let { it > 0 } == true ||
            profile.optJSONObject("preferences")?.length()?.let { it > 0 } == true

    private fun optJson(raw: String?, fallback: JSONObject): JSONObject =
        raw?.let { runCatching { JSONObject(it) }.getOrNull() } ?: fallback

    private fun optJson(raw: String?, fallback: JSONArray): JSONArray =
        raw?.let { runCatching { JSONArray(it) }.getOrNull() } ?: fallback
}
