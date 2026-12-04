package app.cinethos.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.flow.Flow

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

    @Transaction
    suspend fun updateSavedItemAndProfile(item: SavedItemEntity, profile: ProfileEntity) {
        upsertSavedItems(listOf(item))
        upsertProfile(profile)
    }

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE")
    fun observeFavoriteActors(profileId: String): Flow<List<FavoriteActorEntity>>

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE, actorId")
    suspend fun getFavoriteActorsForProfile(profileId: String): List<FavoriteActorEntity>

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
        require(profiles.isNotEmpty()) { "Backup must contain at least one profile." }
        if (replaceAll) {
            deleteAllTombstones()
            deleteAllFavoriteActors()
            deleteAllSavedItems()
            deleteAllCinemaKunye()
            deleteAllMetadata()
            deleteAllProfiles()
            insertProfiles(profiles)
            if (items.isNotEmpty()) insertSavedItems(items)
            if (actors.isNotEmpty()) insertFavoriteActors(actors)
            if (tombstones.isNotEmpty()) insertTombstones(tombstones)
            if (cinemaKunye.isNotEmpty()) insertCinemaKunye(cinemaKunye)
            if (metadata.isNotEmpty()) insertMetadata(metadata)
        } else {
            upsertProfiles(profiles)
            if (items.isNotEmpty()) upsertSavedItems(items)
            if (actors.isNotEmpty()) upsertFavoriteActors(actors)
            if (tombstones.isNotEmpty()) upsertTombstones(tombstones)
            if (cinemaKunye.isNotEmpty()) upsertCinemaKunye(cinemaKunye)
            if (metadata.isNotEmpty()) putMetadata(metadata)
        }
    }

}
