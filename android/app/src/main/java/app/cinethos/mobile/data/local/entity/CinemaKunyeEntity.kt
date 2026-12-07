package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/** The current web document stores CinemaKunye independently of profiles. */
@Entity(
    tableName = "cinema_kunye",
    indices = [Index(value = ["tmdbId", "mediaType"])]
)
data class CinemaKunyeEntity(
    @androidx.room.PrimaryKey val contentId: String,
    val title: String,
    val year: Int?,
    val mediaType: String,
    val tmdbId: Long?,
    val updatedAt: String,
    val payloadJson: String
)
