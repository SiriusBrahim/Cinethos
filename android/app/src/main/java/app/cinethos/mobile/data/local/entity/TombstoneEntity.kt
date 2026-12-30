package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Retains deleted_keys entries so a future sync cannot silently resurrect data. */
@Entity(
    tableName = "tombstones",
    primaryKeys = ["profileId", "mediaKey"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.NO_ACTION,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId", "deletedAt"])]
)
data class TombstoneEntity(
    val profileId: String,
    val mediaKey: String,
    val deletedAt: String
)
