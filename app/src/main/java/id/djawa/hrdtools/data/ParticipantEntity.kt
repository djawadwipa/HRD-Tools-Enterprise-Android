package id.djawa.hrdtools.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "participants", indices = [Index("companyId")])
data class ParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val position: String,
    val department: String = "",
    val batch: String = "",
    val email: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "1") val companyId: Long = 1L
)
