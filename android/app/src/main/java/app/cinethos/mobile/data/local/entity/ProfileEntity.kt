package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One local profile. JSON columns preserve fields that the native UI has not
 * mapped yet; frequently queried identity/name fields remain relational.
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val profileId: String,
    val name: String,
    val createdAt: String,
    val preferencesJson: String,
    val isDemo: Boolean,
    val sourceSchemaVersion: Int
)
