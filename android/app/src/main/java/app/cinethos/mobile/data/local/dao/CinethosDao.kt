package app.cinethos.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId ORDER BY title COLLATE NOCASE")
    fun observeSavedItems(profileId: String): Flow<List<SavedItemEntity>>

    @Query("SELECT * FROM saved_items WHERE profileId = :profileId AND mediaType = :mediaType AND mediaId = :mediaId LIMIT 1")
    suspend fun getSavedItem(profileId: String, mediaType: String, mediaId: String): SavedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedItems(items: List<SavedItemEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavedItems(items: List<SavedItemEntity>)

    @Query("DELETE FROM saved_items WHERE profileId = :profileId AND mediaType = :mediaType AND mediaId = :mediaId")
    suspend fun deleteSavedItem(profileId: String, mediaType: String, mediaId: String): Int

    @Query("SELECT * FROM favorite_actors WHERE profileId = :profileId ORDER BY name COLLATE NOCASE")
    fun observeFavoriteActors(profileId: String): Flow<List<FavoriteActorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFavoriteActors(actors: List<FavoriteActorEntity>)

    @Query("SELECT * FROM tombstones WHERE profileId = :profileId")
    suspend fun getTombstones(profileId: String): List<TombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstones(tombstones: List<TombstoneEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTombstones(tombstones: List<TombstoneEntity>)

    @Query("SELECT * FROM cinema_kunye ORDER BY title COLLATE NOCASE")
    fun observeCinemaKunye(): Flow<List<CinemaKunyeEntity>>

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

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun countProfiles(): Int

    @Query("SELECT COUNT(*) FROM saved_items WHERE profileId = :profileId")
    suspend fun countSavedItems(profileId: String): Int

    /**
     * Inserts a complete, already-validated backup into an empty destination.
     *
     * ABORT conflict policies deliberately reject collisions instead of silently
     * overwriting existing user data. Room rolls the entire transaction back if
     * any profile, child row, CinemaKunye entry, or metadata row fails.
     * Merge/overwrite policies must be implemented as separate explicit flows.
     */
    @Transaction
    suspend fun insertBackupDocumentAtomically(
        profiles: List<ProfileEntity>,
        items: List<SavedItemEntity>,
        actors: List<FavoriteActorEntity>,
        tombstones: List<TombstoneEntity>,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>
    ) {
        require(profiles.isNotEmpty()) { "Backup must contain at least one profile." }
        insertProfiles(profiles)
        if (items.isNotEmpty()) insertSavedItems(items)
        if (actors.isNotEmpty()) insertFavoriteActors(actors)
        if (tombstones.isNotEmpty()) insertTombstones(tombstones)
        if (cinemaKunye.isNotEmpty()) insertCinemaKunye(cinemaKunye)
        if (metadata.isNotEmpty()) insertMetadata(metadata)
    }
}
