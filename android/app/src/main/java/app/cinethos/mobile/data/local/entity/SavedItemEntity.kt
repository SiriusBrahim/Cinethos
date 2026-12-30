package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A profile-scoped movie/TV record.
 *
 * The original SavedItem payload is retained as JSON so that fields not yet
 * represented by the native UI survive import/export and future migrations.
 */
@Entity(
    tableName = "saved_items",
    primaryKeys = ["profileId", "mediaType", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.NO_ACTION,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profileId", "status"]),
        Index(value = ["profileId", "title"]),
        Index(value = ["mediaType", "mediaId"])
    ]
)
data class SavedItemEntity(
    val profileId: String,
    val mediaType: String,
    val mediaId: String,
    val title: String,
    val status: String,
    val personalRating: Double?,
    val updatedAt: String?,
    val payloadJson: String
)
