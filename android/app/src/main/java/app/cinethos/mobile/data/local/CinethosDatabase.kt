package app.cinethos.mobile.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.CatalogCacheEntity
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import app.cinethos.mobile.data.local.entity.Stage3IdempotencyEntity

/**
 * Native schema. Version bumps must ship explicit, tested migrations;
 * destructive fallback is intentionally not configured.
 *
 * v1 -> v2 only adds the public catalog cache table; no user data is rewritten.
 */
@Database(
    entities = [
        ProfileEntity::class,
        SavedItemEntity::class,
        FavoriteActorEntity::class,
        TombstoneEntity::class,
        CinemaKunyeEntity::class,
        DocumentMetadataEntity::class,
        CatalogCacheEntity::class,
        Stage3RecordEntity::class,
        Stage3IdempotencyEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class CinethosDatabase : RoomDatabase() {
    abstract fun cinethosDao(): CinethosDao

    companion object {
        const val DATABASE_NAME = "cinethos-local.db"
        const val SCHEMA_VERSION = 3

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `stage3_records` (`groupName` TEXT NOT NULL, `scopeId` TEXT NOT NULL, `recordKey` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`groupName`, `scopeId`, `recordKey`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stage3_records_groupName_scopeId` ON `stage3_records` (`groupName`, `scopeId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `stage3_idempotency` (`requestId` TEXT NOT NULL, `operation` TEXT NOT NULL, `responseJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`requestId`))")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `catalog_cache` (
                        `cacheKey` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        `mediaType` TEXT,
                        `mediaId` TEXT,
                        PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_catalog_cache_fetchedAt` ON `catalog_cache` (`fetchedAt`)"
                )
            }
        }
    }
}
