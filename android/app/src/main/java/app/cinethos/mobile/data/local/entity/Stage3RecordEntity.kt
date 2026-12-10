package app.cinethos.mobile.data.local.entity
import androidx.room.Entity
import androidx.room.Index
@Entity(tableName = "stage3_records", primaryKeys = ["groupName", "scopeId", "recordKey"], indices = [Index(value = ["groupName", "scopeId"])])
data class Stage3RecordEntity(val groupName: String, val scopeId: String, val recordKey: String, val payloadJson: String, val updatedAt: Long)
