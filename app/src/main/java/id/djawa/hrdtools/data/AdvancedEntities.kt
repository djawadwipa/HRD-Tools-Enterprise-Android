package id.djawa.hrdtools.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Integrity record for one assessment attempt. It deliberately records events,
 * not accusations. HR must still review the evidence before making a decision.
 */
@Entity(
    tableName = "assessment_integrity",
    indices = [Index("participantId"), Index("assessmentType"), Index("startedAt")]
)
data class AssessmentIntegrityEntity(
    @PrimaryKey val sessionId: String,
    val participantId: Long,
    val assessmentType: String,
    val startedAt: Long,
    val deadlineAt: Long,
    val startedElapsedMs: Long,
    val deadlineElapsedMs: Long,
    val completedAt: Long = 0,
    val backgroundCount: Int = 0,
    val totalBackgroundDurationMs: Long = 0,
    val violationCount: Int = 0,
    val integrityStatus: String = "ACTIVE",
    val autoSubmitReason: String = "",
    val strictMode: Boolean = true,
    val randomSeed: Long,
    val currentQuestion: Int = 0,
    val lastBackgroundAt: Long = 0
)

@Entity(
    tableName = "proctoring_events",
    foreignKeys = [
        ForeignKey(
            entity = AssessmentIntegrityEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("occurredAt"), Index("eventType")]
)
data class ProctoringEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val participantId: Long,
    val assessmentType: String,
    val eventType: String,
    val questionIndex: Int = -1,
    val occurredAt: Long = System.currentTimeMillis(),
    val durationMs: Long = 0,
    val details: String = ""
)

@Entity(
    tableName = "question_timings",
    foreignKeys = [
        ForeignKey(
            entity = AssessmentIntegrityEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sessionId"),
        Index(value = ["sessionId", "questionIndex"], unique = true)
    ]
)
data class QuestionTimingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val participantId: Long,
    val assessmentType: String,
    val questionIndex: Int,
    val openedAt: Long,
    val lastOpenedAt: Long,
    val firstAnsweredAt: Long = 0,
    val lastAnsweredAt: Long = 0,
    val totalDurationMs: Long = 0,
    val answerChanges: Int = 0,
    val backgroundCount: Int = 0,
    val answered: Boolean = false
)

@Entity(tableName = "role_templates")
data class RoleTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val preferredBehavior: String = "",
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "kpi_definitions",
    foreignKeys = [
        ForeignKey(
            entity = RoleTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["roleTemplateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roleTemplateId"), Index(value = ["roleTemplateId", "metricKey"], unique = true)]
)
data class KpiDefinitionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roleTemplateId: Long,
    val name: String,
    val metricKey: String,
    val weight: Int,
    val target: Double = 0.0,
    val direction: String = "HIGHER_BETTER",
    val description: String = ""
)

@Entity(
    tableName = "operational_fit_results",
    foreignKeys = [
        ForeignKey(
            entity = ParticipantEntity::class,
            parentColumns = ["id"],
            childColumns = ["participantId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoleTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["roleTemplateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("participantId"), Index("roleTemplateId"), Index("createdAt")]
)
data class OperationalFitResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val participantId: Long,
    val roleTemplateId: Long,
    val score: Int,
    val status: String,
    val rationale: String,
    val metricBreakdown: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "compensation_scenarios",
    foreignKeys = [
        ForeignKey(
            entity = RoleTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["roleTemplateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roleTemplateId")]
)
data class CompensationScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roleTemplateId: Long,
    val name: String,
    val fixedPercent: Int,
    val individualVariablePercent: Int,
    val teamVariablePercent: Int,
    val qualityGatePercent: Int,
    val safetyGatePercent: Int,
    val profitSharePercent: Int,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun totalPercent(): Int = fixedPercent + individualVariablePercent + teamVariablePercent +
        qualityGatePercent + safetyGatePercent + profitSharePercent
}

@Entity(
    tableName = "employee_performance",
    foreignKeys = [
        ForeignKey(
            entity = ParticipantEntity::class,
            parentColumns = ["id"],
            childColumns = ["participantId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoleTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["roleTemplateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("participantId"), Index("roleTemplateId"), Index("recordedAt")]
)
data class EmployeePerformanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val participantId: Long,
    val roleTemplateId: Long,
    val periodLabel: String,
    val kpiScore: Int,
    val qualityScore: Int,
    val safetyScore: Int,
    val notes: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "model_calibrations",
    foreignKeys = [
        ForeignKey(
            entity = RoleTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["roleTemplateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roleTemplateId")]
)
data class ModelCalibrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roleTemplateId: Long,
    val sampleSize: Int,
    val correlationSummary: String,
    val recommendation: String,
    val calculatedAt: Long = System.currentTimeMillis()
)
