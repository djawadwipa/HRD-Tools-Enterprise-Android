package id.djawa.hrdtools.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HrdDao {
    @Query("SELECT * FROM participants ORDER BY createdAt DESC")
    fun observeParticipants(): Flow<List<ParticipantEntity>>

    @Query("SELECT * FROM assessment_results ORDER BY completedAt DESC")
    fun observeResults(): Flow<List<AssessmentResultEntity>>

    @Query("SELECT * FROM local_users ORDER BY createdAt")
    fun observeUsers(): Flow<List<LocalUserEntity>>

    @Query("SELECT * FROM assessment_packages ORDER BY active DESC, createdAt DESC")
    fun observePackages(): Flow<List<AssessmentPackageEntity>>

    @Query("SELECT * FROM package_assignments ORDER BY assignedAt DESC")
    fun observeAssignments(): Flow<List<PackageAssignmentEntity>>

    @Query("SELECT * FROM assessment_integrity ORDER BY startedAt DESC LIMIT 1000")
    fun observeIntegrityRecords(): Flow<List<AssessmentIntegrityEntity>>

    @Query("SELECT * FROM proctoring_events ORDER BY occurredAt DESC LIMIT 2000")
    fun observeProctoringEvents(): Flow<List<ProctoringEventEntity>>

    @Query("SELECT * FROM role_templates ORDER BY active DESC, name")
    fun observeRoleTemplates(): Flow<List<RoleTemplateEntity>>

    @Query("SELECT * FROM kpi_definitions ORDER BY roleTemplateId, id")
    fun observeKpiDefinitions(): Flow<List<KpiDefinitionEntity>>

    @Query("SELECT * FROM operational_fit_results ORDER BY createdAt DESC")
    fun observeOperationalFitResults(): Flow<List<OperationalFitResultEntity>>

    @Query("SELECT * FROM compensation_scenarios ORDER BY createdAt DESC")
    fun observeCompensationScenarios(): Flow<List<CompensationScenarioEntity>>

    @Query("SELECT * FROM employee_performance ORDER BY recordedAt DESC")
    fun observeEmployeePerformance(): Flow<List<EmployeePerformanceEntity>>

    @Query("SELECT * FROM model_calibrations ORDER BY calculatedAt DESC")
    fun observeModelCalibrations(): Flow<List<ModelCalibrationEntity>>

    @Query("SELECT * FROM package_assignments WHERE participantId = :participantId")
    suspend fun getAssignmentsForParticipant(participantId: Long): List<PackageAssignmentEntity>

    @Query("SELECT * FROM assessment_results WHERE participantId = :participantId ORDER BY completedAt DESC")
    suspend fun getResultsForParticipant(participantId: Long): List<AssessmentResultEntity>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 1000")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM participants ORDER BY id")
    suspend fun getParticipants(): List<ParticipantEntity>

    @Query("SELECT * FROM participants WHERE id = :id LIMIT 1")
    suspend fun getParticipant(id: Long): ParticipantEntity?

    @Query("SELECT * FROM assessment_results ORDER BY id")
    suspend fun getResults(): List<AssessmentResultEntity>

    @Query("SELECT * FROM assessment_packages ORDER BY id")
    suspend fun getPackages(): List<AssessmentPackageEntity>

    @Query("SELECT * FROM package_assignments ORDER BY id")
    suspend fun getAssignments(): List<PackageAssignmentEntity>

    @Query("SELECT * FROM assessment_integrity ORDER BY startedAt")
    suspend fun getIntegrityRecords(): List<AssessmentIntegrityEntity>

    @Query("SELECT * FROM proctoring_events ORDER BY occurredAt")
    suspend fun getProctoringEvents(): List<ProctoringEventEntity>

    @Query("SELECT * FROM question_timings ORDER BY sessionId, questionIndex")
    suspend fun getQuestionTimings(): List<QuestionTimingEntity>

    @Query("SELECT * FROM role_templates ORDER BY id")
    suspend fun getRoleTemplates(): List<RoleTemplateEntity>

    @Query("SELECT * FROM kpi_definitions ORDER BY id")
    suspend fun getKpiDefinitions(): List<KpiDefinitionEntity>

    @Query("SELECT * FROM compensation_scenarios ORDER BY id")
    suspend fun getCompensationScenarios(): List<CompensationScenarioEntity>

    @Query("SELECT * FROM employee_performance ORDER BY id")
    suspend fun getEmployeePerformance(): List<EmployeePerformanceEntity>

    @Query("SELECT * FROM operational_fit_results ORDER BY id")
    suspend fun getOperationalFitResults(): List<OperationalFitResultEntity>

    @Query("SELECT * FROM model_calibrations ORDER BY id")
    suspend fun getModelCalibrations(): List<ModelCalibrationEntity>

    @Query("SELECT * FROM custom_assessment_definitions ORDER BY assessmentId")
    suspend fun getCustomDefinitions(): List<AssessmentDefinitionEntity>

    @Query("SELECT * FROM custom_assessment_versions ORDER BY assessmentId, importedAt")
    suspend fun getCustomVersions(): List<AssessmentVersionEntity>

    @Query("SELECT * FROM custom_assessment_sessions ORDER BY startedAt")
    suspend fun getCustomSessions(): List<CustomAssessmentSessionEntity>

    @Query("SELECT * FROM custom_assessment_responses ORDER BY sessionId, questionId")
    suspend fun getCustomResponses(): List<CustomAssessmentResponseEntity>

    @Query("SELECT * FROM custom_assessment_results ORDER BY completedAt")
    suspend fun getCustomResults(): List<CustomAssessmentResultEntity>

    @Query("SELECT COUNT(*) FROM assessment_packages")
    suspend fun packageCount(): Int

    @Query("SELECT COUNT(*) FROM assessment_packages WHERE companyId = :companyId")
    suspend fun packageCountForCompany(companyId: Long): Int

    @Query("SELECT COUNT(*) FROM role_templates")
    suspend fun roleTemplateCount(): Int

    @Query("SELECT * FROM local_users WHERE username = :username LIMIT 1")
    suspend fun findUser(username: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun getUser(id: Long): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE participantId = :participantId AND role = 'CANDIDATE' LIMIT 1")
    suspend fun findCandidateUser(participantId: Long): LocalUserEntity?

    @Query("DELETE FROM local_users WHERE participantId = :participantId AND role = 'CANDIDATE'")
    suspend fun deleteCandidateUsersForParticipant(participantId: Long)

    @Query("DELETE FROM local_users WHERE role = 'CANDIDATE'")
    suspend fun deleteAllCandidateUsers()

    @Query("SELECT * FROM assessment_packages WHERE id = :id LIMIT 1")
    suspend fun getPackage(id: Long): AssessmentPackageEntity?

    @Query("SELECT * FROM participants WHERE code = :code LIMIT 1")
    suspend fun findParticipantByCode(code: String): ParticipantEntity?

    @Query("SELECT * FROM assessment_integrity WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getIntegrity(sessionId: String): AssessmentIntegrityEntity?

    @Query("SELECT * FROM question_timings WHERE sessionId = :sessionId AND questionIndex = :questionIndex LIMIT 1")
    suspend fun getQuestionTiming(sessionId: String, questionIndex: Int): QuestionTimingEntity?

    @Query("SELECT * FROM role_templates WHERE id = :id LIMIT 1")
    suspend fun getRoleTemplate(id: Long): RoleTemplateEntity?

    @Query("SELECT * FROM kpi_definitions WHERE roleTemplateId = :roleTemplateId ORDER BY id")
    suspend fun getKpisForRole(roleTemplateId: Long): List<KpiDefinitionEntity>

    @Query("SELECT * FROM operational_fit_results WHERE participantId = :participantId AND roleTemplateId = :roleTemplateId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestOperationalFit(participantId: Long, roleTemplateId: Long): OperationalFitResultEntity?

    @Query("SELECT * FROM employee_performance WHERE roleTemplateId = :roleTemplateId ORDER BY recordedAt")
    suspend fun getPerformanceForRole(roleTemplateId: Long): List<EmployeePerformanceEntity>

    @Query("SELECT * FROM operational_fit_results WHERE roleTemplateId = :roleTemplateId ORDER BY createdAt")
    suspend fun getOperationalFitForRole(roleTemplateId: Long): List<OperationalFitResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomSession(item: CustomAssessmentSessionEntity)

    @Query("SELECT * FROM custom_assessment_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getCustomSession(sessionId: String): CustomAssessmentSessionEntity?

    @Query("SELECT COUNT(*) FROM custom_assessment_responses WHERE sessionId = :sessionId AND status = 'ANSWERED'")
    suspend fun countAnsweredCustomResponses(sessionId: String): Int

    @Query("SELECT * FROM custom_assessment_responses WHERE sessionId = :sessionId ORDER BY answeredAt")
    suspend fun getCustomResponsesForSession(sessionId: String): List<CustomAssessmentResponseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomResponse(item: CustomAssessmentResponseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomResult(item: CustomAssessmentResultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomDefinition(item: AssessmentDefinitionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomVersion(item: AssessmentVersionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomSections(items: List<AssessmentSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomDimensions(items: List<AssessmentDimensionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomQuestions(items: List<AssessmentQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomOptions(items: List<AssessmentOptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomScoringRule(item: ScoringRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomProfiles(items: List<ResultProfileEntity>)

    @Query("DELETE FROM custom_assessment_sections WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomSections(assessmentId: String)

    @Query("DELETE FROM custom_assessment_dimensions WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomDimensions(assessmentId: String)

    @Query("DELETE FROM custom_assessment_questions WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomQuestions(assessmentId: String)

    @Query("DELETE FROM custom_assessment_options WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomOptions(assessmentId: String)

    @Query("DELETE FROM custom_scoring_rules WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomScoringRules(assessmentId: String)

    @Query("DELETE FROM custom_result_profiles WHERE assessmentId = :assessmentId")
    suspend fun deleteCustomProfiles(assessmentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParticipant(participant: ParticipantEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: AssessmentResultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(participants: List<ParticipantEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(results: List<AssessmentResultEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: LocalUserEntity): Long

    @Update
    suspend fun updateUser(user: LocalUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(item: AssessmentPackageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(item: PackageAssignmentEntity): Long

    @Update
    suspend fun updateAssignment(item: PackageAssignmentEntity)

    @Insert
    suspend fun insertAudit(log: AuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntegrity(item: AssessmentIntegrityEntity)

    @Insert
    suspend fun insertProctoringEvent(item: ProctoringEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestionTiming(item: QuestionTimingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoleTemplate(item: RoleTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKpiDefinition(item: KpiDefinitionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOperationalFit(item: OperationalFitResultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompensationScenario(item: CompensationScenarioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployeePerformance(item: EmployeePerformanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModelCalibration(item: ModelCalibrationEntity): Long

    @Delete suspend fun deleteParticipant(participant: ParticipantEntity)
    @Delete suspend fun deleteResult(result: AssessmentResultEntity)
    @Delete suspend fun deletePackage(item: AssessmentPackageEntity)
    @Delete suspend fun deleteRoleTemplate(item: RoleTemplateEntity)
    @Delete suspend fun deleteKpiDefinition(item: KpiDefinitionEntity)

    @Query("DELETE FROM local_users WHERE id = :id")
    suspend fun deleteUser(id: Long)

    @Query("DELETE FROM assessment_results WHERE isDemo = 1")
    suspend fun deleteDemoResults()

    @Query("DELETE FROM participants WHERE isDemo = 1")
    suspend fun deleteDemoParticipants()

    @Query("DELETE FROM assessment_results")
    suspend fun deleteAllResults()

    @Query("DELETE FROM participants")
    suspend fun deleteAllParticipants()

    @Query("DELETE FROM package_assignments")
    suspend fun deleteAssignments()

    @Query("DELETE FROM assessment_packages")
    suspend fun deletePackages()

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAuditLogs()

    @Query("DELETE FROM assessment_integrity")
    suspend fun deleteIntegrityRecords()

    @Query("DELETE FROM proctoring_events")
    suspend fun deleteProctoringEvents()

    @Query("DELETE FROM question_timings")
    suspend fun deleteQuestionTimings()

    @Query("DELETE FROM operational_fit_results")
    suspend fun deleteOperationalFitResults()

    @Query("DELETE FROM compensation_scenarios")
    suspend fun deleteCompensationScenarios()

    @Query("DELETE FROM employee_performance")
    suspend fun deleteEmployeePerformance()

    @Query("DELETE FROM model_calibrations")
    suspend fun deleteModelCalibrations()

    @Query("DELETE FROM custom_assessment_results")
    suspend fun deleteCustomAssessmentResults()

    @Query("DELETE FROM custom_assessment_responses")
    suspend fun deleteCustomAssessmentResponses()

    @Query("DELETE FROM custom_assessment_sessions")
    suspend fun deleteCustomAssessmentSessions()

    @Query("DELETE FROM custom_assessment_results WHERE sessionId = :sessionId")
    suspend fun deleteCustomResultBySession(sessionId: String)

    @Query("DELETE FROM custom_assessment_results WHERE participantId = :participantId")
    suspend fun deleteCustomResultsForParticipant(participantId: Long)

    @Query("DELETE FROM custom_assessment_responses WHERE participantId = :participantId")
    suspend fun deleteCustomResponsesForParticipant(participantId: Long)

    @Query("DELETE FROM custom_assessment_sessions WHERE participantId = :participantId")
    suspend fun deleteCustomSessionsForParticipant(participantId: Long)

    @Query("DELETE FROM kpi_definitions")
    suspend fun deleteKpiDefinitions()

    @Query("DELETE FROM role_templates")
    suspend fun deleteRoleTemplates()
}
