package app.cinethos.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import app.cinethos.mobile.bridge.Stage3ProfileRecords
import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import app.cinethos.mobile.data.local.entity.Stage3IdempotencyEntity
import app.cinethos.mobile.domain.library.ItemTimestamps
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

@Dao
interface CinethosDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt, profileId")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE profileId = :profileId LIMIT 1")
    suspend fun getProfile(profileId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfile(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfiles(profiles: List<ProfileEntity>)

    @Upsert
    suspend fun upsertProfiles(profiles: List<ProfileEntity>)

    @Query("SELECT * FROM profiles ORDER BY createdAt, profileId")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Upsert
    suspend fun upsertProfile(profile: ProfileEntity)


    @Transaction
    suspend fun createProfileIdempotently(profile: ProfileEntity, requestId: String): String {
        val prior = getStage3Idempotency(requestId)
        if (prior != null) {
            check(prior.operation == "createProfile") { "IDEMPOTENCY_CONFLICT" }
            return prior.responseJson
        }
        insertProfile(profile)
        if (getMetadata("activeProfileId") == null) {
            putMetadata(listOf(DocumentMetadataEntity("activeProfileId", profile.profileId)))
        }
        insertStage3Idempotency(Stage3IdempotencyEntity(requestId, "createProfile", profile.profileId, System.currentTimeMillis()))
        return profile.profileId
    }

    @Transaction
    suspend fun selectActiveProfile(profileId: String) {
        require(getProfile(profileId) != null) { "PROFILE_NOT_FOUND" }
        putMetadata(listOf(DocumentMetadataEntity("activeProfileId", profileId)))
    }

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

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE, actorId")
    suspend fun getFavoriteActorsForProfile(profileId: String): List<FavoriteActorEntity>

    @Query("SELECT * FROM favorite_actors ORDER BY profileId, name COLLATE NOCASE, actorId")
    suspend fun getAllFavoriteActors(): List<FavoriteActorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Query("SELECT * FROM tombstones WHERE profileId = :profileId")
    suspend fun getTombstones(profileId: String): List<TombstoneEntity>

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
        replaceAll: Boolean,
        stage3Records: List<Stage3RecordEntity> = emptyList()
    ) {
        require(profiles.isNotEmpty() || replaceAll) { "Backup must contain a profile unless restoring an empty snapshot." }
        if (replaceAll) {
            val priorProfiles = getAllProfiles()
            deleteStage3RecordsForScope("profiles", "global")
            deleteStage3RecordsForScope("activeProfile", "global")
            priorProfiles.forEach { profile ->
                deleteStage3RecordsForScope("preferences", profile.profileId)
                deleteStage3RecordsForScope("favoriteActors", profile.profileId)
                deleteStage3RecordsForScope("tombstones", profile.profileId)
                deleteStage3RecordsForScope("savedItems", profile.profileId)
            }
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
            if (stage3Records.isNotEmpty()) upsertStage3Records(stage3Records)
        } else {
            upsertProfiles(profiles)
            if (items.isNotEmpty()) {
                // HTML `reconcileUserDataDocumentsLossless` çapraz kaynak kuralı:
                // eski bir yedeğin canlı kaydı, daha yeni yerel tombstone'u canlandıramaz;
                // canlı kayıt tombstone'dan yeniyse tombstone çözülür.
                val existingTombstones = getAllTombstones().associateBy { it.profileId to it.mediaKey }
                val accepted = items.filter { incoming ->
                    val key = incoming.mediaType + ":" + incoming.mediaId
                    val tombstone = existingTombstones[incoming.profileId to key] ?: return@filter true
                    val itemMs = ItemTimestamps.effectiveMs(incoming)
                    val deletedMs = IsoTime.parseIso(tombstone.deletedAt)
                    itemMs != null && deletedMs != null && itemMs > deletedMs
                }
                if (accepted.isNotEmpty()) upsertSavedItems(accepted)
                accepted.forEach { item ->
                    val key = item.mediaType + ":" + item.mediaId
                    if (existingTombstones.containsKey(item.profileId to key)) {
                        deleteTombstone(item.profileId, key)
                    }
                }
            }
            if (actors.isNotEmpty()) upsertFavoriteActors(actors)
            if (tombstones.isNotEmpty()) {
                // Aynı profil+anahtar için en yeni `deletedAt` korunur. Yerelde daha
                // yeni bir canlı kayıt varsa gelen tombstone yazılmaz (veri kaybı yok).
                val existing = getAllTombstones().associateBy { it.profileId to it.mediaKey }
                val liveItems = getAllSavedItems().associateBy {
                    Triple(it.profileId, it.mediaType, it.mediaId)
                }
                // Yerelde canlı kaydı olan anahtar için gelen tombstone yazılmaz.
                // Daha yeni tombstone veri kaybı riski taşıdığı için otomatik
                // uygulanmaz; çakışma import önizlemesinde/sonucunda raporlanır.
                val accepted = tombstones.filterNot { incoming ->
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
            if (metadata.isNotEmpty()) putMetadata(metadata)
            if (stage3Records.isNotEmpty()) upsertStage3Records(stage3Records)
        }
        val expectedIds = profiles.map { it.profileId }.toSet()
        val actualIds = getAllProfiles().map { it.profileId }.toSet()
        check(if (replaceAll) actualIds == expectedIds else actualIds.containsAll(expectedIds)) { "BACKUP_PROFILE_READBACK_MISMATCH" }
        val activeId = getMetadata("activeProfileId")
        if (expectedIds.isNotEmpty()) {
            check(!activeId.isNullOrBlank() && getProfile(activeId) != null) { "BACKUP_ACTIVE_PROFILE_READBACK_MISMATCH" }
        } else {
            check(activeId.isNullOrBlank()) { "BACKUP_ACTIVE_PROFILE_READBACK_MISMATCH" }
        }
        check(stage3Records.all { expected ->
            getStage3Records(expected.groupName, expected.scopeId).any {
                it.recordKey == expected.recordKey && it.payloadJson == expected.payloadJson
            }
        }) { "BACKUP_STAGE3_READBACK_MISMATCH" }
        val activeRecord = stage3Records.firstOrNull { it.groupName == "activeProfile" }
        if (activeRecord != null) check(activeRecord.payloadJson == JSONObject.quote(activeId.orEmpty())) { "BACKUP_ACTIVE_PROFILE_READBACK_MISMATCH" }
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
        metadata: List<DocumentMetadataEntity>,
        stage3Records: List<Stage3RecordEntity> = emptyList()
    ) {
        require(profiles.isNotEmpty()) { "Backup must contain at least one profile." }
        for (profile in profiles) {
            deleteSavedItemsForProfile(profile.profileId)
            deleteFavoriteActorsForProfile(profile.profileId)
            deleteTombstonesForProfile(profile.profileId)
            deleteStage3RecordsForScope("preferences", profile.profileId)
            deleteStage3RecordsForScope("favoriteActors", profile.profileId)
            deleteStage3RecordsForScope("tombstones", profile.profileId)
            deleteStage3RecordsForScope("savedItems", profile.profileId)
            upsertProfile(profile)
        }
        if (items.isNotEmpty()) insertSavedItems(items)
        if (actors.isNotEmpty()) insertFavoriteActors(actors)
        if (tombstones.isNotEmpty()) insertTombstones(tombstones)
        if (cinemaKunye.isNotEmpty()) upsertCinemaKunye(cinemaKunye)
        if (metadata.isNotEmpty()) putMetadata(metadata)
        if (stage3Records.isNotEmpty()) upsertStage3Records(stage3Records)
        check(profiles.all { getProfile(it.profileId) != null }) { "BACKUP_PROFILE_READBACK_MISMATCH" }
        val activeId = getMetadata("activeProfileId")
        check(!activeId.isNullOrBlank() && getProfile(activeId) != null) { "BACKUP_ACTIVE_PROFILE_READBACK_MISMATCH" }
        check(stage3Records.all { expected ->
            getStage3Records(expected.groupName, expected.scopeId).any {
                it.recordKey == expected.recordKey && it.payloadJson == expected.payloadJson
            }
        }) { "BACKUP_STAGE3_READBACK_MISMATCH" }
        val activeRecord = stage3Records.firstOrNull { it.groupName == "activeProfile" }
        if (activeRecord != null) check(activeRecord.payloadJson == JSONObject.quote(activeId.orEmpty())) { "BACKUP_ACTIVE_PROFILE_READBACK_MISMATCH" }
    }


    @Query("DELETE FROM stage3_records")
    suspend fun deleteAllStage3Records()

    @Query("DELETE FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId")
    suspend fun deleteStage3RecordsForScope(groupName: String, scopeId: String): Int

    @Query("SELECT * FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId ORDER BY recordKey")
    suspend fun getStage3Records(groupName: String, scopeId: String): List<Stage3RecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStage3Records(records: List<Stage3RecordEntity>)

    @Query("DELETE FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId AND recordKey = :recordKey")
    suspend fun deleteStage3Record(groupName: String, scopeId: String, recordKey: String): Int

    /**
     * Applies only the records selected by the cloud sync planner. The whole
     * pull batch is one Room transaction: a missing profile or constraint
     * failure rolls back every pulled record, so local data is never half-written.
     *
     * [deletedItems] and [clearedTombstones] are key carriers only; their
     * payload fields are intentionally ignored.
     */
    @Transaction
    suspend fun applyCloudPull(
        profiles: List<ProfileEntity>,
        favoriteActors: List<FavoriteActorEntity> = emptyList(),
        replaceActorProfiles: List<String> = emptyList(),
        items: List<SavedItemEntity>,
        tombstones: List<TombstoneEntity>,
        deletedItems: List<SavedItemEntity> = emptyList(),
        clearedTombstones: List<TombstoneEntity> = emptyList()
    ) {
        profiles.forEach { profile ->
            require(profile.profileId.matches(Regex("[A-Za-z0-9_-]{1,100}"))) { "INVALID_CLOUD_PROFILE" }
            upsertProfile(profile)
        }
        for (profileId in replaceActorProfiles) {
            require(getProfile(profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
            deleteFavoriteActorsForProfile(profileId)
        }
        favoriteActors.forEach { actor ->
            require(getProfile(actor.profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
        }
        if (favoriteActors.isNotEmpty()) upsertFavoriteActors(favoriteActors)
        deletedItems.forEach { item ->
            require(getProfile(item.profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
            deleteSavedItem(item.profileId, item.mediaType, item.mediaId)
        }
        tombstones.forEach { tombstone ->
            require(getProfile(tombstone.profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
        }
        if (tombstones.isNotEmpty()) upsertTombstones(tombstones)
        clearedTombstones.forEach { carrier ->
            require(getProfile(carrier.profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
            deleteTombstone(carrier.profileId, carrier.mediaKey)
        }
        items.forEach { item ->
            require(getProfile(item.profileId) != null) { "CLOUD_PROFILE_NOT_FOUND" }
            require(item.mediaType == "movie" || item.mediaType == "tv") { "INVALID_CLOUD_ITEM" }
        }
        if (items.isNotEmpty()) upsertSavedItems(items)
        if (getMetadata("activeProfileId") == null) {
            val first = getAllProfiles().firstOrNull()
            if (first != null) putMetadata(listOf(DocumentMetadataEntity("activeProfileId", first.profileId)))
        }
    }

    @Query("SELECT * FROM stage3_idempotency WHERE requestId = :requestId LIMIT 1")
    suspend fun getStage3Idempotency(requestId: String): Stage3IdempotencyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStage3Idempotency(entry: Stage3IdempotencyEntity)

    /**
     * Stage 3 grup yazımı gerçek upsert'tir: yalnızca gelen kayıtlar
     * yazılır, aynı grup/kapsamdaki diğer kayıtlar korunur. Böylece
     * `candidatePoolUserData` içindeki `movie` ve `tv` kayıtları ile
     * `surfacedHistory` içindeki `surfaced_entries` ve `surfaced_keys`
     * birbirini silmez. Tüm adımlar tek Room transaction'ında çalışır.
     */
    @Transaction
    suspend fun applyStage3Write(
        requestId: String,
        operation: String,
        responseJson: String,
        groupName: String,
        scopeId: String,
        records: List<Stage3RecordEntity>,
        profilesToUpsert: List<ProfileEntity> = emptyList(),
        activateProfileId: String? = null
    ): String {
        val storedOperation = fingerprintedOperation(
            operation,
            groupName,
            scopeId,
            activateProfileId.orEmpty(),
            records.joinToString("|") { "${it.groupName},${it.scopeId},${it.recordKey}=${it.payloadJson}" },
            profilesToUpsert.joinToString("|") {
                "${it.profileId},${it.name},${it.createdAt},${it.preferencesJson},${it.isDemo},${it.sourceSchemaVersion}"
            }
        )
        val prior = getStage3Idempotency(requestId)
        if (prior != null) {
            // Eski kayıtlar parmak izsiz işlem adı taşır; aynı işlem idempotent kalır.
            if (prior.operation == operation) return prior.responseJson
            check(prior.operation == storedOperation) { "IDEMPOTENCY_CONFLICT" }
            return prior.responseJson
        }
        // Gerçek profil satırları grup kayıtlarıyla aynı transaction'da yazılır:
        // JSON aynası tek başına profil oluşturmaz.
        if (profilesToUpsert.isNotEmpty()) upsertProfiles(profilesToUpsert)
        if (activateProfileId != null) {
            require(getProfile(activateProfileId) != null) { "PROFILE_NOT_FOUND" }
            putMetadata(listOf(DocumentMetadataEntity("activeProfileId", activateProfileId)))
        }
        if (records.isNotEmpty()) {
            // `profiles` aynası gerçek Room satırlarından yeniden kurulur; tek
            // profil güncellemesi diğer profilleri veya aynayı bozamaz.
            val recordsToWrite = if (groupName == "profiles" && profilesToUpsert.isNotEmpty()) {
                val mirrorJson = Stage3ProfileRecords.encodeProfiles(getAllProfiles())
                records.map { record ->
                    if (record.groupName == "profiles" && record.scopeId == "global" &&
                        record.recordKey == "profiles"
                    ) record.copy(payloadJson = mirrorJson) else record
                }
            } else records
            upsertStage3Records(recordsToWrite)
        }
        insertStage3Idempotency(Stage3IdempotencyEntity(requestId, storedOperation, responseJson, System.currentTimeMillis()))
        return responseJson
    }

    /**
     * Tek kaydı siler; aynı grup/kapsamdaki diğer kayıtlar korunur. Silme ve
     * idempotency kaydı tek transaction'da yazılır; hata halinde hiçbir şey
     * değişmez.
     */
    @Transaction
    suspend fun applyStage3Delete(
        requestId: String,
        operation: String,
        responseJson: String,
        groupName: String,
        scopeId: String,
        recordKey: String
    ): String {
        val storedOperation = fingerprintedOperation(operation, groupName, scopeId, recordKey)
        val prior = getStage3Idempotency(requestId)
        if (prior != null) {
            if (prior.operation == operation) return prior.responseJson
            check(prior.operation == storedOperation) { "IDEMPOTENCY_CONFLICT" }
            return prior.responseJson
        }
        deleteStage3Record(groupName, scopeId, recordKey)
        insertStage3Idempotency(Stage3IdempotencyEntity(requestId, storedOperation, responseJson, System.currentTimeMillis()))
        return responseJson
    }

    /**
     * Profil oluşturma/kayıt onarımı: yalnızca hedef eksik profil satırları
     * INSERT edilir; mevcut profillerin Room domain satırları hiçbir zaman
     * güncellenmez veya ezilmez. Hedef grup kayıtları, `profiles`/`activeProfile`
     * aynaları ve aktif profil tek Room transaction'ında yazılır. `profiles`
     * aynası, INSERT sonrası gerçek Room satırlarından yeniden kurulur; böylece
     * mevcut profillerin ad, createdAt, preferencesJson, isDemo gibi alanları
     * aynen korunur. Herhangi bir adım başarısızsa tüm yazım geri alınır.
     */
    @Transaction
    suspend fun registerProfilesWithRecords(
        requestId: String,
        targetProfiles: List<ProfileEntity>,
        activeProfileId: String,
        records: List<Stage3RecordEntity>
    ): String {
        require(targetProfiles.size <= 20) { "PROFILE_LIST_INVALID" }
        require(records.size <= 5000) { "INVALID_PERSISTENCE_REQUEST" }
        require(targetProfiles.isNotEmpty() || records.isNotEmpty()) { "PROFILE_TARGET_EMPTY" }
        val storedOperation = fingerprintedOperation(
            PROFILE_REGISTRATION_OPERATION,
            activeProfileId,
            targetProfiles.joinToString("|") {
                "${it.profileId},${it.name},${it.createdAt},${it.preferencesJson},${it.isDemo},${it.sourceSchemaVersion}"
            },
            records.joinToString("|") {
                "${it.groupName},${it.scopeId},${it.recordKey}=${it.payloadJson}"
            }
        )
        val prior = getStage3Idempotency(requestId)
        if (prior != null) {
            if (prior.operation == PROFILE_REGISTRATION_OPERATION) return prior.responseJson
            check(prior.operation == storedOperation) { "IDEMPOTENCY_CONFLICT" }
            return prior.responseJson
        }
        val targetIds = mutableSetOf<String>()
        for (profile in targetProfiles) {
            require(targetIds.add(profile.profileId)) { "PROFILE_LIST_INVALID" }
            // Var olan profil satırı asla upsert edilmez; ikinci satır/ezme yok.
            require(getProfile(profile.profileId) == null) { "PROFILE_ALREADY_EXISTS" }
        }
        val recordKeys = mutableSetOf<String>()
        for (profile in targetProfiles) insertProfile(profile)
        require(getProfile(activeProfileId) != null) { "PROFILE_NOT_FOUND" }
        for (record in records) {
            require(record.groupName != "profiles" && record.groupName != "activeProfile") {
                "INVALID_PERSISTENCE_REQUEST"
            }
            require(recordKeys.add("${record.groupName}\u0000${record.scopeId}\u0000${record.recordKey}")) {
                "INVALID_PERSISTENCE_REQUEST"
            }
            if (record.groupName != "global" && record.scopeId != "global") {
                require(getProfile(record.scopeId) != null) { "PROFILE_NOT_FOUND" }
            }
            // Dolu bir grup kaydı onarım sırasında ezilmez; yalnızca boş grup
            // kaydı anlamlı eski veriyle doldurulabilir.
            val existing = getStage3Records(record.groupName, record.scopeId)
                .firstOrNull { it.recordKey == record.recordKey }
            if (existing != null) {
                require(isEmptyStage3Payload(record.groupName, existing.payloadJson)) {
                    "STAGE3_RECORD_EXISTS"
                }
            }
        }
        putMetadata(listOf(DocumentMetadataEntity("activeProfileId", activeProfileId)))
        if (records.isNotEmpty()) upsertStage3Records(records)
        val actualProfiles = getAllProfiles()
        val profilesJson = Stage3ProfileRecords.encodeProfiles(actualProfiles)
        val mirrorNow = System.currentTimeMillis()
        val mirrors = listOf(
            Stage3RecordEntity("profiles", "global", "profiles", profilesJson, mirrorNow),
            Stage3RecordEntity(
                "activeProfile",
                "global",
                "activeProfile",
                JSONObject.quote(activeProfileId),
                mirrorNow
            )
        )
        upsertStage3Records(mirrors)
        val responseJson = JSONObject()
            .put("schemaVersion", 1)
            .put("profilesJson", profilesJson)
            .put("activeProfileId", activeProfileId)
            .put("recordCount", records.size + mirrors.size)
            .toString()
        insertStage3Idempotency(
            Stage3IdempotencyEntity(
                requestId,
                storedOperation,
                responseJson,
                System.currentTimeMillis()
            )
        )
        return responseJson
    }

}

/** Profil kayıt transaction'ının idempotency işlem adı. */
private const val PROFILE_REGISTRATION_OPERATION = "registerProfiles"

/** İşlem adı + istek içeriği parmak izi; farklı payload aynı requestId ile reddedilir. */
private fun fingerprintedOperation(operation: String, vararg parts: String): String =
    operation + "#" + stage3Fingerprint(operation, *parts)

private fun stage3Fingerprint(vararg parts: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    for (part in parts) {
        digest.update(part.toByteArray(Charsets.UTF_8))
        digest.update(0)
    }
    val hex = "0123456789abcdef"
    val bytes = digest.digest()
    val output = StringBuilder(bytes.size * 2)
    for (byte in bytes) {
        val value = byte.toInt() and 0xff
        output.append(hex[value ushr 4])
        output.append(hex[value and 0x0f])
    }
    return output.toString()
}

/** Onarımda yalnızca içi boş grup kaydının doldurulmasına izin verilir. */
private fun isEmptyStage3Payload(groupName: String, payloadJson: String): Boolean = try {
    when (groupName) {
        "savedItems", "favoriteActors" -> JSONArray(payloadJson).length() == 0
        "tombstones" -> JSONObject(payloadJson).length() == 0
        "preferences" -> {
            val payload = JSONObject(payloadJson)
            (payload.optJSONArray("disliked")?.length() ?: 0) == 0 &&
                (payload.optJSONArray("hidden")?.length() ?: 0) == 0 &&
                (payload.optJSONArray("providers")?.length() ?: 0) == 0 &&
                payload.optString("mood", "").isEmpty() &&
                !payload.optBoolean("reminders", false) &&
                (payload.optJSONArray("notified")?.length() ?: 0) == 0
        }
        else -> false
    }
} catch (_: Exception) {
    false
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
