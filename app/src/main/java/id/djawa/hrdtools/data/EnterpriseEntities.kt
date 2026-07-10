package id.djawa.hrdtools.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class UserRole { ADMIN, ASSESSOR, VIEWER }

@Entity(
    tableName = "local_users",
    indices = [Index(value = ["username"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val username: String,
    val role: String,
    val pinHash: String,
    val pinSalt: String,
    val active: Boolean = true,
    val failedAttempts: Int = 0,
    val lockedUntil: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = 0
)

@Entity(tableName = "assessment_packages")
data class AssessmentPackageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val modules: String,
    val timeLimitMinutes: Int = 60,
    val minimumScore: Int = 0,
    val instructions: String = "",
    val active: Boolean = true,
    val createdBy: String = "System",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun moduleList(): List<String> = modules.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "package_assignments",
    foreignKeys = [
        ForeignKey(
            entity = AssessmentPackageEntity::class,
            parentColumns = ["id"],
            childColumns = ["packageId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ParticipantEntity::class,
            parentColumns = ["id"],
            childColumns = ["participantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("packageId"), Index("participantId"), Index(value = ["packageId", "participantId"], unique = true)]
)
data class PackageAssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageId: Long,
    val participantId: Long,
    val assignedBy: String,
    val status: String = "ASSIGNED",
    val dueAt: Long = 0,
    val assignedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("timestamp"), Index("action"), Index("actor")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actor: String,
    val role: String,
    val action: String,
    val entityType: String,
    val entityId: String = "",
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
