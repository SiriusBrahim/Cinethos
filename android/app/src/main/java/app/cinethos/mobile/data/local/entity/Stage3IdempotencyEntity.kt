package app.cinethos.mobile.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "stage3_idempotency")
data class Stage3IdempotencyEntity(@PrimaryKey val requestId: String, val operation: String, val responseJson: String, val createdAt: Long)
