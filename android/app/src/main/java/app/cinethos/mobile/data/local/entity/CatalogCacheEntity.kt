package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Offline cache for remote catalog responses (search pages and item details).
 *
 * Catalog data is public TMDB content, not profile data: it is stored once and
 * shared. Anything profile-specific (status, rating, hidden/disliked) stays in
 * `saved_items` / `profiles.preferencesJson`.
 */
@Entity(
    tableName = "catalog_cache",
    indices = [Index(value = ["fetchedAt"])]
)
data class CatalogCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val fetchedAt: Long,
    val mediaType: String?,
    val mediaId: String?
)
