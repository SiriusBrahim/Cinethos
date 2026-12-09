package app.cinethos.mobile.data.repository

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.domain.library.DuplicateDetector
import app.cinethos.mobile.domain.library.ItemPreferences
import app.cinethos.mobile.domain.library.MediaKeys
import app.cinethos.mobile.domain.series.advanceTvEpisode
import app.cinethos.mobile.ui.model.toMediaUi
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

    /**
     * A3 — aktif profil için tek kanonik kaynak Room `document_metadata` satırıdır.
     *
     * Eski sürümlerde değer ayrıca SharedPreferences'a yazılıyordu. O kopya artık
     * yazılmaz; yalnızca ilk açılışta kanonik kayıt yoksa tek seferlik ve
     * idempotent biçimde taşınır. Böylece yedek geri yükleme ya da yeniden
     * başlatma sırasında iki depodan hangisinin kazandığı belirsiz kalmaz.
     */
    suspend fun activeProfileId(): String? {
        dao.getMetadata(KEY_ACTIVE_PROFILE)?.takeIf { it.isNotBlank() }?.let { return it }
        val legacy = preferences.getString(KEY_ACTIVE_PROFILE, null)
            ?.takeIf { it.isNotBlank() }
            ?: return null
        dao.putMetadata(listOf(DocumentMetadataEntity(KEY_ACTIVE_PROFILE, legacy)))
        return legacy
    }

    suspend fun selectProfile(profileId: String) {
        require(dao.getProfile(profileId) != null) { "Profil bulunamadı." }
        dao.putMetadata(listOf(DocumentMetadataEntity(KEY_ACTIVE_PROFILE, profileId)))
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
        // Watch status and recommendation preferences are independent dimensions.
        // A completed title can also be disliked/hidden and must remain in both
        // corresponding library filters, matching the HTML data contract.
        dao.upsertSavedItems(listOf(updated))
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

    /**
     * Faz 4 daraltılmış "+1 bölüm" yazma yolu.
     *
     * Kural domain'de (`advanceTvEpisode`): aktif sezon sayacı +1, bilinen
     * toplam bölümde kapak ve `completed`. Sezon devri yoktur. Yazma yalnız
     * ilerleme alanlarına dokunur; puan, eklenme tarihi ve bilinmeyen payload
     * alanları korunur. Değişiklik yoksa satır olduğu gibi döner.
     */
    suspend fun advanceEpisode(item: SavedItemEntity, nowIso: String = nowIso()): SavedItemEntity? {
        require(item.mediaType == "tv") { "Yalnızca dizilerde bölüm ilerletilebilir." }
        val advance = advanceTvEpisode(item.toMediaUi()) ?: return null
        val nextStatus = if (advance.reachedEnd) "completed" else "watching"
        if (!advance.added && nextStatus == item.status) return item

        val payload = runCatching { JSONObject(item.payloadJson) }.getOrDefault(JSONObject())
        payload.put(
            "season_progress",
            JSONObject().also { seasons ->
                advance.seasonProgress.forEach { (season, count) -> seasons.put(season.toString(), count) }
            }
        )
        payload.put("episodes_watched", advance.episodesWatched)
        payload.put("current_season", advance.season)
        payload.put("status", nextStatus)
        payload.put("watchedAt", nowIso)
        payload.put("updatedAt", nowIso)
        advance.watchedEpisodes?.let { marks ->
            payload.put(
                "watched_episodes",
                JSONObject().also { seasons ->
                    marks.forEach { (season, episodes) ->
                        seasons.put(season.toString(), JSONArray(episodes))
                    }
                }
            )
        }
        if (advance.reachedEnd && payload.optString("completedAt").isBlank()) {
            payload.put("completedAt", nowIso)
        }

        val updated = item.copy(
            status = nextStatus,
            updatedAt = nowIso,
            payloadJson = payload.toString()
        )
        dao.upsertSavedItems(listOf(updated))
        return updated
    }

    suspend fun currentSpecialStatus(profileId: String, mediaType: String, mediaId: String): String? =
        getSpecialPreferences(profileId)[mediaKey(mediaType, mediaId)]?.effectivePreference

    /**
     * Profildeki gizleme/ilgilenmeme tercihleri. İki liste **bağımsızdır**:
     * bir anahtar yedekten her ikisinde de gelebilir ve hiçbiri diğerini
     * sessizce silmez.
     */
    suspend fun getSpecialPreferences(profileId: String): Map<String, ItemPreferences> {
        val profile = dao.getProfile(profileId) ?: return emptyMap()
        val prefs = JSONObject(profile.preferencesJson)
        val hidden = prefs.optJSONArray("hidden").toStringSet()
        val disliked = prefs.optJSONArray("disliked").toStringSet()
        return (hidden + disliked).associateWith { key ->
            ItemPreferences(hidden = key in hidden, disliked = key in disliked)
        }
    }

    /** Etkin tercih etiketi (ilgilenmeme gizlemeden üstündür). */
    suspend fun getSpecialStatuses(profileId: String): Map<String, String> =
        getSpecialPreferences(profileId).mapNotNull { (key, preferences) ->
            preferences.effectivePreference?.let { key to it }
        }.toMap()

    suspend fun searchLocal(profileId: String, query: String): List<SavedItemEntity> {
        val q = query.trim()
        if (q.isEmpty()) return dao.getSavedItemsForProfile(profileId)
        return dao.getSavedItemsForProfile(profileId).filter {
            it.title.contains(q, ignoreCase = true) || it.mediaId.contains(q, ignoreCase = true)
        }
    }

    /**
     * Arama/keşiften gelen bir yapımı profile yazar.
     *
     * - Aynı `tür:id` varsa güncellenir (kopya üretilmez).
     * - Aynı başlık + tür farklı bir kimlikle duruyorsa mevcut kayıt korunur:
     *   böylece yedekten farklı id ile gelmiş kayıtlar ikinci kez eklenmez.
     * - Web ile aynı davranış: kaydetmek hidden/disliked tercihlerine dokunmaz
     *   (P-003). Tercih değişikliği yalnızca `setSpecialStatus` ile yapılır.
     */
    suspend fun saveItem(
        profileId: String,
        mediaType: String,
        mediaId: String,
        title: String,
        status: String,
        payloadJson: String
    ): SavedItemEntity {
        require(mediaType == "movie" || mediaType == "tv") { "Desteklenmeyen içerik türü." }
        require(status in WATCH_STATUSES) { "Desteklenmeyen izleme durumu." }
        require(dao.getProfile(profileId) != null) { "Profil bulunamadı." }

        val existing = dao.getSavedItem(profileId, mediaType, mediaId)
            ?: dao.getSavedItemsForProfile(profileId).firstOrNull {
                it.mediaType == mediaType && normalizeTitle(it.title) == normalizeTitle(title) &&
                    normalizeTitle(title).isNotEmpty()
            }

        val incoming = runCatching { JSONObject(payloadJson) }.getOrDefault(JSONObject())
        val merged = runCatching { JSONObject(existing?.payloadJson ?: "{}") }.getOrDefault(JSONObject())
        val keys = incoming.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            merged.put(key, incoming.get(key))
        }
        val now = nowIso()
        merged.put("status", status)
        merged.put("status_changed_at", now)
        merged.put("updatedAt", now)
        if (merged.optString("added_at").isBlank()) merged.put("added_at", now)
        if (existing?.personalRating != null) {
            merged.put("personal_rating", existing.personalRating)
        }

        val saved = SavedItemEntity(
            profileId = profileId,
            mediaType = mediaType,
            mediaId = existing?.mediaId ?: mediaId,
            title = title.ifBlank { existing?.title ?: "Başlıksız içerik" },
            status = status,
            personalRating = existing?.personalRating,
            updatedAt = now,
            payloadJson = merged.toString()
        )
        // B0-19: HTML `save`/`addItem` bilinçli yeniden eklemede `deleted_keys`
        // girdisini kaldırır; aynı profil+anahtar tombstone'u çözülür, diğerleri korunur.
        dao.upsertSavedItemAndClearTombstone(saved, mediaKey(mediaType, mediaId))
        return saved
    }

    /**
     * Kütüphaneden çıkarır. HTML `ClientLibraryService.removeItem` gibi yalnızca
     * kaydı ve tombstone'u yazar; hidden/disliked tercihlerine dokunmaz.
     * Silme + tombstone tek Room transaction'ındadır (A10/B0-18).
     */
    suspend fun removeItem(profileId: String, mediaType: String, mediaId: String): Boolean =
        dao.deleteSavedItemWithTombstone(
            profileId,
            mediaType,
            mediaId,
            TombstoneEntity(profileId, mediaKey(mediaType, mediaId), nowIso())
        ) > 0

    suspend fun getSavedItems(profileId: String): List<SavedItemEntity> =
        dao.getSavedItemsForProfile(profileId)

    /**
     * Kullanıcıya gösterilecek olası çift kayıtlar. Yalnızca okuma yapar;
     * birleştirme kullanıcı onayı olmadan asla çağrılmaz.
     */
    suspend fun duplicateCandidates(profileId: String): List<DuplicateCandidate> =
        DuplicateDetector.detect(dao.getSavedItemsForProfile(profileId))

    /**
     * Kullanıcının onayladığı çift kayıt birleştirmesi. Kayıpsız birleşik kayıt
     * yazılır, düşen anahtar tombstone'lanır; aynı istek ikinci kez geldiğinde
     * düşen kayıt artık olmadığı için hiçbir değişiklik yapılmaz (idempotent).
     */
    suspend fun mergeDuplicate(
        profileId: String,
        keepMediaType: String,
        keepMediaId: String,
        dropMediaType: String,
        dropMediaId: String
    ): SavedItemEntity? {
        if (keepMediaType != dropMediaType || keepMediaId == dropMediaId) return null
        val keepKey = MediaKeys.of(keepMediaType, keepMediaId) ?: return null
        val dropKey = MediaKeys.of(dropMediaType, dropMediaId) ?: return null
        val keep = dao.getSavedItem(profileId, keepMediaType, keepMediaId) ?: return null
        val drop = dao.getSavedItem(profileId, dropMediaType, dropMediaId) ?: return null
        val now = nowIso()
        val merged = DuplicateDetector.merge(keep, drop, now)
        val written = dao.mergeDuplicateItems(
            merged = merged,
            dropMediaType = dropMediaType,
            dropMediaId = dropMediaId,
            dropTombstone = TombstoneEntity(profileId, dropKey, now)
        )
        if (!written) return null
        // keepKey yalnızca doğrulama içindir; birleşik kaydın anahtarı değişmez.
        check(merged.mediaType + ":" + merged.mediaId == keepKey)
        return merged
    }

    private fun normalizeTitle(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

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
        // Web (`handleToggleDislike` / `handleToggleHide`) yalnızca kendi
        // listesini değiştirir. Bir tercih diğerini silmez; `null` ise
        // kullanıcının "kaldır" eylemidir ve iki listeyi de temizler.
        when (status) {
            SPECIAL_DISLIKED -> disliked.add(key)
            SPECIAL_HIDDEN -> hidden.add(key)
            null -> {
                disliked.remove(key)
                hidden.remove(key)
            }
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
