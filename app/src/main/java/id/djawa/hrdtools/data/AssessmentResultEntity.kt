package id.djawa.hrdtools.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "assessment_results",
    foreignKeys = [ForeignKey(
        entity = ParticipantEntity::class,
        parentColumns = ["id"],
        childColumns = ["participantId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("participantId"), Index("type")]
)
data class AssessmentResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val participantId: Long,
    val type: String,
    val score: Double,
    val summary: String,
    val details: String,
    val completedAt: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false,
    @ColumnInfo(defaultValue = "''") val instrumentVersion: String = "",
    @ColumnInfo(defaultValue = "''") val scoringVersion: String = "",
    @ColumnInfo(defaultValue = "'1'") val schemaVersion: String = "1",
    @ColumnInfo(defaultValue = "''") val definitionChecksum: String = "",
    @ColumnInfo(defaultValue = "''") val sessionId: String = "",
    @ColumnInfo(defaultValue = "0") val isLegacy: Boolean = false
)
