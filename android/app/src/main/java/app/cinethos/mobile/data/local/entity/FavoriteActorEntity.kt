package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "favorite_actors",
    primaryKeys = ["profileId", "actorId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.NO_ACTION,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId", "name"])]
)
data class FavoriteActorEntity(
    val profileId: String,
    val actorId: Long,
    val name: String,
    val payloadJson: String
)
