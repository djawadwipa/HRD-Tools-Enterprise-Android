package id.djawa.hrdtools.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "custom_assessment_definitions")
data class AssessmentDefinitionEntity(
    @PrimaryKey val assessmentId: String,
    val name: String,
    val active: Boolean,
    val strategy: String,
    val currentInstrumentVersion: String,
    val currentScoringVersion: String,
    val questionCount: Int,
    val durationSeconds: Int,
    val assetFolder: String,
    val checksum: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_assessment_versions",
    indices = [Index(value = ["assessmentId", "instrumentVersion", "scoringVersion"], unique = true)]
)
data class AssessmentVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val instrumentVersion: String,
    val scoringVersion: String,
    val schemaVersion: String,
    val checksum: String,
    val status: String,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_assessment_sections",
    indices = [Index(value = ["assessmentId", "sectionId"], unique = true)]
)
data class AssessmentSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val sectionId: String,
    val name: String,
    val orderIndex: Int,
    val durationSeconds: Int = 0
)

@Entity(
    tableName = "custom_assessment_dimensions",
    indices = [Index(value = ["assessmentId", "dimensionId"], unique = true)]
)
data class AssessmentDimensionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val dimensionId: String,
    val name: String,
    val description: String = ""
)

@Entity(
    tableName = "custom_assessment_questions",
    indices = [Index(value = ["assessmentId", "questionId"], unique = true), Index("assessmentId")]
)
data class AssessmentQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val questionId: String,
    val orderIndex: Int,
    val sectionId: String,
    val text: String,
    val questionType: String,
    val dimensionId: String,
    val targetPole: String,
    val scoreDirection: String,
    val weight: Double,
    val required: Boolean,
    val correctOption: String?,
    val rationale: String,
    val stimulus1: String,
    val stimulus2: String,
    val blockId: String,
    val practice: Boolean,
    val active: Boolean
)

@Entity(
    tableName = "custom_assessment_options",
    indices = [Index(value = ["assessmentId", "questionId", "optionCode"], unique = true), Index("questionId")]
)
data class AssessmentOptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val questionId: String,
    val optionCode: String,
    val label: String,
    val numericValue: Int,
    val orderIndex: Int
)

@Entity(
    tableName = "custom_scoring_rules",
    indices = [Index(value = ["assessmentId", "ruleId"], unique = true)]
)
data class ScoringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val ruleId: String,
    val strategy: String,
    val configurationJson: String,
    val scoringVersion: String
)

@Entity(
    tableName = "custom_result_profiles",
    indices = [Index(value = ["assessmentId", "profileCode"], unique = true)]
)
data class ResultProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessmentId: String,
    val profileCode: String,
    val name: String,
    val narrativeJson: String,
    val instrumentVersion: String
)

@Entity(
    tableName = "custom_assessment_sessions",
    indices = [Index("participantId"), Index("assessmentId"), Index("startedAt")]
)
data class CustomAssessmentSessionEntity(
    @PrimaryKey val sessionId: String,
    val participantId: Long,
    val assessmentId: String,
    val instrumentVersion: String,
    val scoringVersion: String,
    val status: String,
    val startedAt: Long,
    val completedAt: Long = 0,
    val completionRate: Double = 0.0,
    val qualityStatus: String = "ACTIVE"
)

@Entity(
    tableName = "custom_assessment_responses",
    indices = [Index(value = ["sessionId", "questionId"], unique = true), Index("participantId")]
)
data class CustomAssessmentResponseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val participantId: Long,
    val assessmentId: String,
    val questionId: String,
    val selectedOption: String,
    val numericValue: Double?,
    val answeredAt: Long,
    val responseTimeMs: Long,
    val status: String
)

@Entity(
    tableName = "custom_assessment_results",
    indices = [Index("participantId"), Index("assessmentId"), Index("completedAt")]
)
data class CustomAssessmentResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val participantId: Long,
    val assessmentId: String,
    val instrumentVersion: String,
    val scoringVersion: String,
    val score: Double,
    val category: String,
    val profileCode: String,
    val status: String,
    val qualityStatus: String,
    val dimensionScoresJson: String,
    val details: String,
    val completedAt: Long = System.currentTimeMillis()
)
