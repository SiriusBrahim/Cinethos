package app.cinethos.mobile.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity

/**
 * Initial native schema. Version bumps must ship explicit, tested migrations;
 * destructive fallback is intentionally not configured.
 */
@Database(
    entities = [
        ProfileEntity::class,
        SavedItemEntity::class,
        FavoriteActorEntity::class,
        TombstoneEntity::class,
        CinemaKunyeEntity::class,
        DocumentMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CinethosDatabase : RoomDatabase() {
    abstract fun cinethosDao(): CinethosDao

    companion object {
        const val DATABASE_NAME = "cinethos-local.db"
    }
}
