package app.cinethos.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.domain.library.ItemTimestamps
import app.cinethos.mobile.domain.series.advanceTvEpisode
import app.cinethos.mobile.ui.model.toMediaUi
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.Flow

@Dao
interface CinethosDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt, profileId")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE profileId = :profileId LIMIT 1")
    suspend fun getProfile(profileId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfile(profile: ProfileEntity)

    /** Atomically enforces the one-profile first-run rule. */
    @Transaction
    suspend fun insertProfileIfNoneExists(profile: ProfileEntity): Boolean {
        if (countProfiles() != 0) return false
        insertProfile(profile)
        return true
    }

    /** Re-reads the latest row and updates only explicitly named payload fields. */
    @Transaction
    suspend fun mergeSavedItemFields(incoming: SavedItemEntity, fields: List<String>): SavedItemEntity? {
        val current = getSavedItem(incoming.profileId, incoming.mediaType, incoming.mediaId) ?: return null
        val currentJson = runCatching { JSONObject(current.payloadJson) }.getOrDefault(JSONObject())
        val incomingJson = runCatching { JSONObject(incoming.payloadJson) }.getOrDefault(JSONObject())
        fields.forEach { field ->
            if (incomingJson.has(field)) currentJson.put(field, incomingJson.get(field))
            else currentJson.remove(field)
        }
        val updated = current.copy(
            status = if ("status" in fields) incoming.status else current.status,
            personalRating = if ("personal_rating" in fields) incoming.personalRating else current.personalRating,
            updatedAt = if ("updatedAt" in fields) incoming.updatedAt else current.updatedAt,
            payloadJson = currentJson.toString()
        )
        upsertSavedItems(listOf(updated))
        return updated
    }

    /** Atomic read/merge/write for save/add, preserving unknown fields and ratings. */
    @Transaction
    suspend fun mergeAndUpsertSavedItem(incoming: SavedItemEntity, tombstoneMediaKey: String): SavedItemEntity {
        val current = getSavedItem(incoming.profileId, incoming.mediaType, incoming.mediaId)
        val currentJson = current?.let { runCatching { JSONObject(it.payloadJson) }.getOrNull() }
        val preservedAddedAt = currentJson?.optString("added_at")?.takeIf { it.isNotBlank() }
        val mergedJson = currentJson?.let { JSONObject(it.toString()) } ?: JSONObject()
        val incomingJson = runCatching { JSONObject(incoming.payloadJson) }.getOrDefault(JSONObject())
        val keys = incomingJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            mergedJson.put(key, incomingJson.get(key))
        }
        val incomingRating = incoming.personalRating ?: incomingJson.opt("personal_rating")
            .let { if (it is Number) it.toDouble() else null }
            ?.takeIf { it.isFinite() && it in 0.0..10.0 }
        val rating = current?.personalRating ?: incomingRating
        if (rating != null) mergedJson.put("personal_rating", rating)
        else mergedJson.remove("personal_rating")
        // The first add timestamp never changes on a later save. An incoming
        // payload must not overwrite it; only a brand-new row fills it in.
        if (preservedAddedAt != null) {
            mergedJson.put("added_at", preservedAddedAt)
        } else if (mergedJson.optString("added_at").isBlank()) {
            mergedJson.put("added_at", incoming.updatedAt ?: current?.updatedAt.orEmpty())
        }
        val merged = incoming.copy(
            title = incoming.title.ifBlank { current?.title ?: "Başlıksız içerik" },
            personalRating = rating,
            payloadJson = mergedJson.toString()
        )
        upsertSavedItems(listOf(merged))
        deleteTombstone(merged.profileId, tombstoneMediaKey)
        return merged
    }

    /** Reads and increments the latest episode state within one transaction. */
    @Transaction
    suspend fun advanceEpisodeAtomically(
        profileId: String,
        mediaType: String,
        mediaId: String,
        nowIso: String
    ): SavedItemEntity? {
        val current = getSavedItem(profileId, mediaType, mediaId) ?: return null
        val advance = advanceTvEpisode(current.toMediaUi()) ?: return null
        val nextStatus = if (advance.reachedEnd) "completed" else "watching"
        if (!advance.added && nextStatus == current.status) return current
        val payload = runCatching { JSONObject(current.payloadJson) }.getOrDefault(JSONObject())
        payload.put("season_progress", JSONObject().also { seasons ->
            advance.seasonProgress.forEach { (season, count) -> seasons.put(season.toString(), count) }
        })
        payload.put("episodes_watched", advance.episodesWatched)
        payload.put("current_season", advance.season)
        payload.put("status", nextStatus)
        payload.put("watchedAt", nowIso)
        payload.put("updatedAt", nowIso)
        advance.watchedEpisodes?.let { marks ->
            payload.put("watched_episodes", JSONObject().also { seasons ->
                marks.forEach { (season, episodes) -> seasons.put(season.toString(), JSONArray(episodes)) }
            })
        }
        if (advance.reachedEnd && payload.optString("completedAt").isBlank()) payload.put("completedAt", nowIso)
        val updated = current.copy(status = nextStatus, updatedAt = nowIso, payloadJson = payload.toString())
        upsertSavedItems(listOf(updated))
        return updated
    }

    /** Atomic preference read/modify/write; hidden and disliked remain independent sets. */
    @Transaction
    suspend fun updateSpecialPreference(profileId: String, mediaKey: String, status: String?): ProfileEntity? {
        val profile = getProfile(profileId) ?: return null
        val prefs = runCatching { JSONObject(profile.preferencesJson) }.getOrDefault(JSONObject())
        val disliked = prefs.optJSONArray("disliked").toStringSet()
        val hidden = prefs.optJSONArray("hidden").toStringSet()
        when (status) {
            "disliked" -> disliked.add(mediaKey)
            "hidden" -> hidden.add(mediaKey)
            null -> { disliked.remove(mediaKey); hidden.remove(mediaKey) }
        }
        prefs.put("disliked", JSONArray(disliked.sorted()))
        prefs.put("hidden", JSONArray(hidden.sorted()))
        val updated = profile.copy(preferencesJson = prefs.toString())
        upsertProfile(updated)
        return updated
    }


    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfiles(profiles: List<ProfileEntity>)

    @Upsert
    suspend fun upsertProfiles(profiles: List<ProfileEntity>)

    @Query("SELECT * FROM profiles ORDER BY createdAt, profileId")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Upsert
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId ORDER BY title COLLATE NOCASE")
    fun observeSavedItems(profileId: String): Flow<List<SavedItemEntity>>

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId ORDER BY title COLLATE NOCASE, mediaType, mediaId")
    suspend fun getSavedItemsForProfile(profileId: String): List<SavedItemEntity>

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId AND mediaType = :mediaType AND mediaId = :mediaId LIMIT 1")
    suspend fun getSavedItem(profileId: String, mediaType: String, mediaId: String): SavedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedItems(items: List<SavedItemEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavedItems(items: List<SavedItemEntity>)

    @Query("DELETE FROM saved_items WHERE profileId = :profileId AND mediaType = :mediaType AND mediaId = :mediaId")
    suspend fun deleteSavedItem(profileId: String, mediaType: String, mediaId: String): Int

    /**
     * HTML `removeItem` sözleşmesi: kaydı siler ve yalnızca gerçekten silinen
     * kayıt için tombstone yazar. İki adım tek Room transaction'ında çalışır;
     * kayıt yoksa tombstone yazılmaz.
     */
    @Transaction
    suspend fun deleteSavedItemWithTombstone(
        profileId: String,
        mediaType: String,
        mediaId: String,
        tombstone: TombstoneEntity
    ): Int {
        val deleted = deleteSavedItem(profileId, mediaType, mediaId)
        if (deleted > 0) upsertTombstones(listOf(tombstone))
        return deleted
    }

    /**
     * HTML `save`/`addItem` sözleşmesi: kaydı yazar ve aynı profil+medya anahtarı
     * için varsa eski tombstone'u çözer (bilinçli yeniden ekleme). Tek Room
     * transaction'ı; tombstone yoksa DELETE 0 satır etkiler ve başka anahtarlara
     * dokunmaz.
     */
    @Transaction
    suspend fun upsertSavedItemAndClearTombstone(
        item: SavedItemEntity,
        tombstoneMediaKey: String
    ) {
        upsertSavedItems(listOf(item))
        deleteTombstone(item.profileId, tombstoneMediaKey)
    }

    @Query("DELETE FROM tombstones WHERE profileId = :profileId AND mediaKey = :mediaKey")
    suspend fun deleteTombstone(profileId: String, mediaKey: String): Int

    /**
     * HTML `mergeDuplicates` sözleşmesi: kullanıcı onaylı çift kayıt
     * birleştirmesi tek transaction'da yapılır. Düşen kayıt silinir ve anahtarı
     * tombstone'lanır; kalan kaydın canlı kaydı varsa tombstone'u düşürülür.
     * Düşen kayıt yoksa hiçbir yazma yapılmaz.
     */
    @Transaction
    suspend fun mergeDuplicateItems(
        merged: SavedItemEntity,
        dropMediaType: String,
        dropMediaId: String,
        dropTombstone: TombstoneEntity
    ): Boolean {
        if (getSavedItem(merged.profileId, dropMediaType, dropMediaId) == null) return false
        deleteTombstone(merged.profileId, merged.mediaType + ":" + merged.mediaId)
        deleteSavedItem(merged.profileId, dropMediaType, dropMediaId)
        upsertSavedItems(listOf(merged))
        upsertTombstones(listOf(dropTombstone))
        return true
    }

    @Transaction
    suspend fun updateSavedItemAndProfile(item: SavedItemEntity, profile: ProfileEntity) {
        upsertSavedItems(listOf(item))
        upsertProfile(profile)
    }

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE")
    fun observeFavoriteActors(profileId: String): Flow<List<FavoriteActorEntity>>

    @Query("SELECT * FROM favorite_actors")
    suspend fun getAllFavoriteActors(): List<FavoriteActorEntity>

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE, actorId")
    suspend fun getFavoriteActorsForProfile(profileId: String): List<FavoriteActorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Query("SELECT * FROM tombstones WHERE profileId = :profileId")
    suspend fun getTombstones(profileId: String): List<TombstoneEntity>

    /** P2-9: kütüphane görünümü tombstone'ları canlı satırlarla karşılaştırır. */
    @Query("SELECT * FROM tombstones WHERE profileId = :profileId")
    fun observeTombstones(profileId: String): Flow<List<TombstoneEntity>>

    @Query("SELECT * FROM tombstones ORDER BY profileId, mediaKey")
    suspend fun getAllTombstones(): List<TombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstones(tombstones: List<TombstoneEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTombstones(tombstones: List<TombstoneEntity>)

    @Query("SELECT * FROM cinema_kunye ORDER BY title COLLATE NOCASE")
    fun observeCinemaKunye(): Flow<List<CinemaKunyeEntity>>

    @Query("SELECT * FROM cinema_kunye ORDER BY contentId")
    suspend fun getAllCinemaKunye(): List<CinemaKunyeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCinemaKunye(entries: List<CinemaKunyeEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCinemaKunye(entries: List<CinemaKunyeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMetadata(values: List<DocumentMetadataEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMetadata(values: List<DocumentMetadataEntity>)

    @Query("SELECT value FROM document_metadata WHERE `key` = :key LIMIT 1")
    suspend fun getMetadata(key: String): String?

    /** Aktif profil gibi tek satırlık metadata değişikliklerini UI'ya akıtır. */
    @Query("SELECT value FROM document_metadata WHERE `key` = :key LIMIT 1")
    fun observeMetadata(key: String): Flow<String?>

    @Query("SELECT * FROM document_metadata ORDER BY `key`")
    suspend fun getAllMetadata(): List<DocumentMetadataEntity>

    @Query("DELETE FROM document_metadata")
    suspend fun deleteAllMetadata()

    @Query("DELETE FROM saved_items WHERE profileId = :profileId")
    suspend fun deleteSavedItemsForProfile(profileId: String)

    @Query("DELETE FROM favorite_actors WHERE profileId = :profileId")
    suspend fun deleteFavoriteActorsForProfile(profileId: String)

    @Query("DELETE FROM tombstones WHERE profileId = :profileId")
    suspend fun deleteTombstonesForProfile(profileId: String)

    @Query("DELETE FROM cinema_kunye")
    suspend fun deleteAllCinemaKunye()

    @Query("DELETE FROM tombstones")
    suspend fun deleteAllTombstones()

    @Query("DELETE FROM favorite_actors")
    suspend fun deleteAllFavoriteActors()

    @Query("DELETE FROM saved_items")
    suspend fun deleteAllSavedItems()

    @Query("DELETE FROM profiles")
    suspend fun deleteAllProfiles()

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun countProfiles(): Int

    @Query("SELECT COUNT(*) FROM saved_items WHERE profileId = :profileId")
    suspend fun countSavedItems(profileId: String): Int

    // ------------------------------------------------------- N-05 catalog cache

    @Query("SELECT * FROM catalog_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getCached(cacheKey: String): CatalogCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCached(entry: CatalogCacheEntity)

    @Query("DELETE FROM catalog_cache WHERE fetchedAt < :cutoff")
    suspend fun pruneCached(cutoff: Long)

    @Query("SELECT * FROM saved_items")
    suspend fun getAllSavedItems(): List<SavedItemEntity>

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId")
    suspend fun getSavedItems(profileId: String): List<SavedItemEntity>

    @Query("SELECT COUNT(*) FROM saved_items")
    suspend fun countAllSavedItems(): Int

    /**
     * Applies a validated backup atomically. REPLACE_ALL clears only after the
     * JSON has been fully parsed and validated by the codec. MERGE upserts by
     * the Room primary keys and never deletes rows absent from the backup.
     */
    @Transaction
    suspend fun applyBackupAtomically(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>,
        replaceAll: Boolean
    ) {
        if (replaceAll) {
            restoreSnapshotAtomically(profiles, items, actors, tombstones, cinemaKunye, metadata)
        } else {
            mergeBackupContents(profiles, items, actors, tombstones, cinemaKunye, metadata)
        }
    }

    /**
     * Replaces every backup-owned table with a complete snapshot in one
     * transaction. Unlike user backup import, this internal rollback path may
     * contain several profiles, and the public backup import path also accepts
     * multi-profile documents while preserving profile boundaries.
     */
    @Transaction
    suspend fun restoreSnapshotAtomically(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>
    ) {
        deleteAllTombstones()
        deleteAllFavoriteActors()
        deleteAllSavedItems()
        deleteAllCinemaKunye()
        deleteAllMetadata()
        deleteAllProfiles()
        if (profiles.isNotEmpty()) insertProfiles(profiles)
        if (items.isNotEmpty()) insertSavedItems(items)
        if (actors.isNotEmpty()) insertFavoriteActors(actors)
        if (tombstones.isNotEmpty()) insertTombstones(tombstones)
        if (cinemaKunye.isNotEmpty()) insertCinemaKunye(cinemaKunye)
        if (metadata.isNotEmpty()) insertMetadata(metadata)
    }

    /**
     * Lossless import of legacy WebView data. Old snapshots can contain
     * several profiles; all of them and their rows are kept as-is (MERGE).
     * User backup imports use the profile-scoped replace/merge operations below
     * and preserve unrelated local profiles.
     */
    @Transaction
    suspend fun applyLegacyMigrationAtomically(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>
    ) {
        require(profiles.isNotEmpty()) { "Legacy migration must contain at least one profile." }
        mergeBackupContents(
            profiles = profiles,
            items = items,
            actors = actors,
            tombstones = tombstones,
            cinemaKunye = cinemaKunye,
            metadata = metadata,
            mergeActiveProfileIntoCurrent = false
        )
    }

    suspend fun mergeBackupContents(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>,
        mergeActiveProfileIntoCurrent: Boolean = true
    ) {
            // MERGE: yedeğin aktif profilindeki içerik, cihazda o anda aktif
            // olan profile eklenir. Yedekteki diğer profiller kendi kimlikleriyle
            // korunur. Böylece farklı cihazlarda üretilmiş profil UUID'leri,
            // kullanıcının mevcut ekranda gördüğü profili boş bırakmaz.
            val incomingActiveId = metadata.firstOrNull { it.key == "activeProfileId" }?.value
            val currentActiveId = getMetadata("activeProfileId")
            val mergeTargetId = currentActiveId
                ?.takeIf {
                    mergeActiveProfileIntoCurrent &&
                        it != incomingActiveId &&
                        getProfile(it) != null
                }
            val normalizedProfiles = if (mergeTargetId == null) profiles else profiles.mapNotNull { profile ->
                if (profile.profileId == incomingActiveId) getProfile(mergeTargetId) else profile
            }
            val normalizedItems = if (mergeTargetId == null) items else items.map { item ->
                if (item.profileId == incomingActiveId) item.copy(profileId = mergeTargetId) else item
            }
            val normalizedActors = if (mergeTargetId == null) actors else actors.map { actor ->
                if (actor.profileId == incomingActiveId) actor.copy(profileId = mergeTargetId) else actor
            }
            val normalizedTombstones = if (mergeTargetId == null) tombstones else tombstones.map { tombstone ->
                if (tombstone.profileId == incomingActiveId) tombstone.copy(profileId = mergeTargetId) else tombstone
            }
            val normalizedMetadata = if (mergeTargetId == null) metadata else metadata.map { entry ->
                if (entry.key == "activeProfileId") entry.copy(value = mergeTargetId) else entry
            }

            upsertProfiles(normalizedProfiles)
            if (normalizedItems.isNotEmpty()) {
                // HTML `reconcileUserDataDocumentsLossless` çapraz kaynak kuralı:
                // eski bir yedeğin canlı kaydı, daha yeni yerel tombstone'u canlandıramaz;
                // canlı kayıt tombstone'dan yeniyse tombstone çözülür.
                val existingTombstones = getAllTombstones().associateBy { it.profileId to it.mediaKey }
                val accepted = normalizedItems.filter { incoming ->
                    val key = incoming.mediaType + ":" + incoming.mediaId
                    val tombstone = existingTombstones[incoming.profileId to key] ?: return@filter true
                    val itemMs = ItemTimestamps.effectiveMs(incoming)
                    val deletedMs = IsoTime.parseIso(tombstone.deletedAt)
                    // P1-6 / A2: zaman damgası okunamıyorsa "eski" kanıtlanamaz.
                    // Satır bu yüzden düşürülmez; belirsiz durumda canlı satır korunur.
                    itemMs == null || deletedMs == null || itemMs > deletedMs
                }
                if (accepted.isNotEmpty()) upsertSavedItems(accepted)
                accepted.forEach { item ->
                    val key = item.mediaType + ":" + item.mediaId
                    val tombstone = existingTombstones[item.profileId to key] ?: return@forEach
                    val itemMs = ItemTimestamps.effectiveMs(item)
                    val deletedMs = IsoTime.parseIso(tombstone.deletedAt)
                    // Yalnız kanıtlanmış biçimde daha yeni canlı kayıt tombstone'u
                    // çözer. Belirsizlikte tombstone kalır, böylece silinmiş kayıt
                    // sessizce geri dirilmez; canlı satır da yok edilmez.
                    if (itemMs != null && deletedMs != null && itemMs > deletedMs) {
                        deleteTombstone(item.profileId, key)
                    }
                }
            }
            if (normalizedActors.isNotEmpty()) upsertFavoriteActors(normalizedActors)
            if (normalizedTombstones.isNotEmpty()) {
                // Aynı profil+anahtar için en yeni `deletedAt` korunur. Yerelde daha
                // yeni bir canlı kayıt varsa gelen tombstone yazılmaz (veri kaybı yok).
                val existing = getAllTombstones().associateBy { it.profileId to it.mediaKey }
                val liveItems = getAllSavedItems().associateBy {
                    Triple(it.profileId, it.mediaType, it.mediaId)
                }
                // Yerelde canlı kaydı olan anahtar için gelen tombstone yazılmaz.
                // Daha yeni tombstone veri kaybı riski taşıdığı için otomatik
                // uygulanmaz; çakışma import önizlemesinde/sonucunda raporlanır.
                val accepted = normalizedTombstones.filterNot { incoming ->
                    tripleOf(incoming.profileId, incoming.mediaKey)
                        ?.let { liveItems[it] } != null
                }
                if (accepted.isNotEmpty()) {
                    upsertTombstones(accepted.map { incoming ->
                        val prior = existing[incoming.profileId to incoming.mediaKey]
                        if (prior != null && isOlderIso(incoming.deletedAt, prior.deletedAt)) prior
                        else incoming
                    })
                }
            }
            if (cinemaKunye.isNotEmpty()) upsertCinemaKunye(cinemaKunye)
            if (normalizedMetadata.isNotEmpty()) putMetadata(normalizedMetadata)
    }

    /**
     * Eski (v1–v3) tek profilli yedek + REPLACE_ALL: HTML yalnız yedeğin
     * temsil ettiği profili değiştirir, diğer profilleri korur. Bu yüzden
     * yalnız yedekteki profil kimliklerinin kayıtları/tombstone'ları/favorileri
     * temizlenir; diğer profillere ve global CinemaKunye kayıtlarına
     * dokunulmaz. Tek Room transaction'ı içinde çalışır.
     */
    @Transaction
    suspend fun applyLegacyBackupAtomically(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>
    ) {
        require(profiles.isNotEmpty()) { "Cinethos backup must contain at least one profile." }
        for (profile in profiles) {
            deleteSavedItemsForProfile(profile.profileId)
            deleteFavoriteActorsForProfile(profile.profileId)
            deleteTombstonesForProfile(profile.profileId)
            upsertProfile(profile)
        }
        if (items.isNotEmpty()) insertSavedItems(items)
        if (actors.isNotEmpty()) insertFavoriteActors(actors)
        if (tombstones.isNotEmpty()) insertTombstones(tombstones)
        if (cinemaKunye.isNotEmpty()) upsertCinemaKunye(cinemaKunye)
        if (metadata.isNotEmpty()) putMetadata(metadata)
    }

}

private fun JSONArray?.toStringSet(): MutableSet<String> {
    val values = linkedSetOf<String>()
    if (this != null) for (index in 0 until length()) {
        optString(index).takeIf { it.isNotBlank() }?.let(values::add)
    }
    return values
}

/** `mediaKey` ("movie:42") → Room birincil anahtar üçlüsü. */
private fun tripleOf(profileId: String, mediaKey: String): Triple<String, String, String>? {
    val separator = mediaKey.indexOf(':')
    if (separator <= 0) return null
    return Triple(profileId, mediaKey.substring(0, separator), mediaKey.substring(separator + 1))
}

/** Gelen ISO damga, eldeki damgadan kesin olarak eskiyse true. */
private fun isOlderIso(candidate: String, reference: String): Boolean {
    val candidateMs = IsoTime.parseIso(candidate) ?: return false
    val referenceMs = IsoTime.parseIso(reference) ?: return false
    return candidateMs < referenceMs
}
