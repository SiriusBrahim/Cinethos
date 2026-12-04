package app.cinethos.mobile.data.repository

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

/**
 * Local-first application repository. UI code only talks to this class;
 * Room remains the source of truth for profiles and saved media.
 */
class CinethosLocalRepository(
    private val dao: CinethosDao,
    private val preferences: android.content.SharedPreferences
) {
    fun observeProfiles(): Flow<List<ProfileEntity>> = dao.observeProfiles()

    fun observeItems(profileId: String): Flow<List<SavedItemEntity>> =
        dao.observeSavedItems(profileId)

    suspend fun getProfiles(): List<ProfileEntity> = dao.getAllProfiles()

    fun activeProfileId(): String? = preferences.getString(KEY_ACTIVE_PROFILE, null)

    suspend fun selectProfile(profileId: String) {
        require(dao.getProfile(profileId) != null) { "Profil bulunamadı." }
        dao.putMetadata(listOf(DocumentMetadataEntity("activeProfileId", profileId)))
        preferences.edit().putString(KEY_ACTIVE_PROFILE, profileId).apply()
    }

    suspend fun createProfile(name: String): ProfileEntity {
        val cleanName = name.trim().take(40)
        require(cleanName.isNotBlank()) { "Profil adı boş olamaz." }
        require(dao.countProfiles() < 20) { "En fazla 20 profil oluşturulabilir." }
        val profile = ProfileEntity(
            profileId = "PROFILE-" + UUID.randomUUID().toString().replace("-", "").take(16).uppercase(Locale.ROOT),
            name = cleanName,
            createdAt = nowIso(),
            preferencesJson = EMPTY_PREFERENCES,
            isDemo = false,
            sourceSchemaVersion = 3
        )
        dao.insertProfile(profile)
        if (activeProfileId() == null) selectProfile(profile.profileId)
        return profile
    }

    suspend fun ensureDefaultProfile(): ProfileEntity {
        val profiles = dao.getAllProfiles()
        val active = activeProfileId()
        profiles.firstOrNull { it.profileId == active }?.let {
            selectProfile(it.profileId)
            return it
        }
        if (profiles.isNotEmpty()) {
            selectProfile(profiles.first().profileId)
            return profiles.first()
        }
        return createProfile("Profilim")
    }

    suspend fun getItem(profileId: String, mediaType: String, mediaId: String): SavedItemEntity? =
        dao.getSavedItem(profileId, mediaType, mediaId)

    suspend fun setWatchStatus(item: SavedItemEntity, status: String) {
        require(status in WATCH_STATUSES) { "Desteklenmeyen izleme durumu." }
        val payload = JSONObject(item.payloadJson)
            .put("status", status)
            .put("status_changed_at", nowIso())
            .put("updatedAt", nowIso())
        val updated = item.copy(
            status = status,
            updatedAt = payload.optString("updatedAt"),
            payloadJson = payload.toString()
        )
        val profile = dao.getProfile(item.profileId) ?: error("Profil bulunamadı.")
        val prefs = JSONObject(profile.preferencesJson)
        val key = mediaKey(item.mediaType, item.mediaId)
        val disliked = prefs.optJSONArray("disliked").toStringSet().apply { remove(key) }
        val hidden = prefs.optJSONArray("hidden").toStringSet().apply { remove(key) }
        prefs.put("disliked", JSONArray(disliked.sorted()))
        prefs.put("hidden", JSONArray(hidden.sorted()))
        dao.updateSavedItemAndProfile(updated, profile.copy(preferencesJson = prefs.toString()))
    }

    suspend fun setSpecialStatus(item: SavedItemEntity, status: String?) {
        require(status == null || status == SPECIAL_DISLIKED || status == SPECIAL_HIDDEN) {
            "Desteklenmeyen özel durum."
        }
        updateSpecialKey(item.profileId, item.mediaType, item.mediaId, status)
    }

    suspend fun setRating(item: SavedItemEntity, rating: Double?) {
        require(rating == null || rating in 0.0..10.0) { "Puan 0-10 arasında olmalıdır." }
        val payload = JSONObject(item.payloadJson)
            .put("personal_rating", rating ?: JSONObject.NULL)
            .put("rating_changed_at", nowIso())
            .put("updatedAt", nowIso())
        dao.upsertSavedItems(listOf(item.copy(
            personalRating = rating,
            updatedAt = payload.optString("updatedAt"),
            payloadJson = payload.toString()
        )))
    }

    suspend fun currentSpecialStatus(profileId: String, mediaType: String, mediaId: String): String? {
        val profile = dao.getProfile(profileId) ?: return null
        val key = mediaKey(mediaType, mediaId)
        val prefs = JSONObject(profile.preferencesJson)
        return when {
            prefs.optJSONArray("disliked").containsValue(key) -> SPECIAL_DISLIKED
            prefs.optJSONArray("hidden").containsValue(key) -> SPECIAL_HIDDEN
            else -> null
        }
    }

    suspend fun getSpecialStatuses(profileId: String): Map<String, String> {
        val profile = dao.getProfile(profileId) ?: return emptyMap()
        val prefs = JSONObject(profile.preferencesJson)
        val result = linkedMapOf<String, String>()
        prefs.optJSONArray("hidden").toStringSet().forEach { result[it] = SPECIAL_HIDDEN }
        prefs.optJSONArray("disliked").toStringSet().forEach { result[it] = SPECIAL_DISLIKED }
        return result
    }

    suspend fun searchLocal(profileId: String, query: String): List<SavedItemEntity> {
        val q = query.trim()
        if (q.isEmpty()) return dao.getSavedItemsForProfile(profileId)
        return dao.getSavedItemsForProfile(profileId).filter {
            it.title.contains(q, ignoreCase = true) || it.mediaId.contains(q, ignoreCase = true)
        }
    }

    private suspend fun updateSpecialKey(
        profileId: String,
        mediaType: String,
        mediaId: String,
        status: String?
    ) {
        val profile = dao.getProfile(profileId) ?: error("Profil bulunamadı.")
        val key = mediaKey(mediaType, mediaId)
        val prefs = JSONObject(profile.preferencesJson)
        val disliked = prefs.optJSONArray("disliked").toStringSet()
        val hidden = prefs.optJSONArray("hidden").toStringSet()
        disliked.remove(key)
        hidden.remove(key)
        when (status) {
            SPECIAL_DISLIKED -> disliked.add(key)
            SPECIAL_HIDDEN -> hidden.add(key)
        }
        prefs.put("disliked", JSONArray(disliked.sorted()))
        prefs.put("hidden", JSONArray(hidden.sorted()))
        dao.upsertProfile(profile.copy(preferencesJson = prefs.toString()))
    }

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    private fun mediaKey(type: String, id: String) = "$type:$id"

    private fun JSONArray?.toStringSet(): MutableSet<String> {
        val result = linkedSetOf<String>()
        if (this != null) for (i in 0 until length()) {
            optString(i).takeIf { it.isNotBlank() }?.let(result::add)
        }
        return result
    }

    private fun JSONArray?.containsValue(value: String): Boolean {
        if (this == null) return false
        for (i in 0 until length()) if (optString(i) == value) return true
        return false
    }

    companion object {
        const val SPECIAL_DISLIKED = "disliked"
        const val SPECIAL_HIDDEN = "hidden"
        val WATCH_STATUSES = setOf("watchlist", "watching", "completed")
        /** Shared preference file shared with the backup gateway and the UI theme. */
        const val PREFERENCES_NAME = "cinethos-local-settings"
        private const val KEY_ACTIVE_PROFILE = "activeProfileId"
        private const val EMPTY_PREFERENCES = """{"disliked":[],"hidden":[],"providers":[],"mood":"","reminders":false,"notified":[]}"""

        fun create(context: Context): CinethosLocalRepository {
            val database = Room.databaseBuilder(
                context.applicationContext,
                CinethosDatabase::class.java,
                CinethosDatabase.DATABASE_NAME
            )
                // Opening an existing v1 database without the migration used to
                // throw on start-up; the canonical builder ships the same migrations.
                .addMigrations(CinethosDatabase.MIGRATION_1_2)
                .build()
            return CinethosLocalRepository(
                database.cinethosDao(),
                context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            )
        }
    }
}
