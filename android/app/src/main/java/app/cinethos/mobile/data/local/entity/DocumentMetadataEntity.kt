package app.cinethos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Document-level metadata; kept separate from profile data. */
@Entity(tableName = "document_metadata")
data class DocumentMetadataEntity(
    @PrimaryKey val key: String,
    val value: String
)
