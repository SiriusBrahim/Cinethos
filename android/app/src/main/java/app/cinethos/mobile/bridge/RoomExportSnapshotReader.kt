package app.cinethos.mobile.bridge

import androidx.room.withTransaction
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity

internal data class RoomExportSnapshot(
    val profiles: List<ProfileEntity>,
    val items: List<SavedItemEntity>,
    val favoriteActors: List<FavoriteActorEntity>,
    val tombstones: List<TombstoneEntity>,
    val cinemaKunye: List<CinemaKunyeEntity>,
    val metadata: List<DocumentMetadataEntity>,
    val activeProfileId: String
)

/**
 * The test hook runs inside the read transaction after the first table reads.
 * Production calls use the default no-op hook; tests can hold the snapshot open
 * while a competing Room writer attempts a multi-table update.
 */
internal suspend fun readRoomExportSnapshot(
    database: CinethosDatabase,
    dao: CinethosDao,
    afterProfileRead: suspend () -> Unit = {}
): RoomExportSnapshot = database.withTransaction {
    val profiles = dao.getAllProfiles()
    val metadata = dao.getAllMetadata()
    afterProfileRead()
    RoomExportSnapshot(
        profiles = profiles,
        items = dao.getAllSavedItems(),
        favoriteActors = dao.getAllFavoriteActors(),
        tombstones = dao.getAllTombstones(),
        cinemaKunye = dao.getAllCinemaKunye(),
        metadata = metadata,
        activeProfileId = metadata.firstOrNull { it.key == "activeProfileId" }?.value
            ?.takeIf { id -> profiles.any { it.profileId == id } }
            ?: profiles.firstOrNull()?.profileId.orEmpty()
    )
}
