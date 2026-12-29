package app.cinethos.mobile.bridge

import app.cinethos.mobile.data.local.entity.ProfileEntity
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Stage 3 `profiles` JSON aynası ile gerçek Room `profiles` tablosu arasındaki
 * eşleme.
 *
 * Tek doğruluk kaynağı gerçek `profiles` tablosudur. JSON aynası yalnızca
 * uyumluluk için tutulur; bir profil yalnızca JSON'a yazılarak oluşturulmuş
 * sayılmaz.
 */
internal object Stage3ProfileRecords {
    const val MAX_PROFILES = 20

    private const val DEFAULT_PREFERENCES =
        """{"disliked":[],"hidden":[],"providers":[],"mood":"","reminders":false,"notified":[]}"""
    private val PROFILE_ID = Regex("[A-Za-z0-9_-]{1,100}")

    /**
     * Stage 3 `profiles` payload'ını Room satırlarına çevirir; şema dışı veri
     * reddedilir. `allowEmpty` yalnızca hedef satır listesi boş olan grup
     * onarımı isteklerinde kullanılır; `profiles` aynası yazımı boş listeyi
     * kabul etmez.
     */
    fun parseProfiles(raw: String, allowEmpty: Boolean = false): List<ProfileEntity> {
        val array = try {
            JSONArray(raw)
        } catch (error: JSONException) {
            throw IllegalArgumentException("Profil listesi geçerli JSON değil.", error)
        }
        val minCount = if (allowEmpty) 0 else 1
        require(array.length() in minCount..MAX_PROFILES) { "PROFILE_SNAPSHOT_INVALID" }
        val seen = mutableSetOf<String>()
        val profiles = mutableListOf<ProfileEntity>()
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: throw IllegalArgumentException("PROFILE_SNAPSHOT_INVALID")
            val profileId = row.opt("id") as? String
            if (profileId == null || !PROFILE_ID.matches(profileId)) {
                throw IllegalArgumentException("PROFILE_SNAPSHOT_INVALID")
            }
            require(seen.add(profileId)) { "PROFILE_SNAPSHOT_INVALID" }
            val preferences = row.opt("preferences")
            require(preferences == null || preferences is JSONObject) { "PROFILE_SNAPSHOT_INVALID" }
            val sourceSchemaVersion = row.optInt("sourceSchemaVersion", 3).let { if (it in 1..3) it else 3 }
            profiles += ProfileEntity(
                profileId = profileId,
                name = row.optString("name", "").trim().ifBlank { "Profilim" }.take(40),
                createdAt = row.optString("createdAt", "").take(40),
                preferencesJson = (preferences as? JSONObject)?.toString()
                    ?: JSONObject(DEFAULT_PREFERENCES).toString(),
                isDemo = row.optBoolean("isDemo", false),
                sourceSchemaVersion = sourceSchemaVersion
            )
        }
        return profiles
    }

    /** Gerçek Room satırlarını Stage 3 `profiles` JSON aynasına çevirir. */
    fun encodeProfiles(profiles: List<ProfileEntity>): String {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject()
                    .put("id", profile.profileId)
                    .put("name", profile.name)
                    .put("createdAt", profile.createdAt)
                    .put("preferences", parseObject(profile.preferencesJson))
                    .put("isDemo", profile.isDemo)
                    .put("sourceSchemaVersion", profile.sourceSchemaVersion)
            )
        }
        return array.toString()
    }

    /** `activeProfile` kaydının payload'ı JSON string'tir (`"profile-a"`). */
    fun parseActiveProfileId(raw: String): String {
        val value = try {
            JSONArray("[$raw]").opt(0)
        } catch (error: JSONException) {
            throw IllegalArgumentException("ACTIVE_PROFILE_INVALID", error)
        }
        val profileId = value as? String
        if (profileId == null || !PROFILE_ID.matches(profileId)) {
            throw IllegalArgumentException("ACTIVE_PROFILE_INVALID")
        }
        return profileId
    }

    private fun parseObject(raw: String): JSONObject = try {
        JSONObject(raw)
    } catch (_: JSONException) {
        JSONObject()
    }
}
