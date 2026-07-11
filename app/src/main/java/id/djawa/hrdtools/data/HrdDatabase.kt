package id.djawa.hrdtools.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ParticipantEntity::class,
        AssessmentResultEntity::class,
        LocalUserEntity::class,
        AssessmentPackageEntity::class,
        PackageAssignmentEntity::class,
        AuditLogEntity::class,
        AssessmentIntegrityEntity::class,
        ProctoringEventEntity::class,
        QuestionTimingEntity::class,
        RoleTemplateEntity::class,
        KpiDefinitionEntity::class,
        OperationalFitResultEntity::class,
        CompensationScenarioEntity::class,
        EmployeePerformanceEntity::class,
        ModelCalibrationEntity::class,
        AssessmentDefinitionEntity::class,
        AssessmentVersionEntity::class,
        AssessmentSectionEntity::class,
        AssessmentDimensionEntity::class,
        AssessmentQuestionEntity::class,
        AssessmentOptionEntity::class,
        ScoringRuleEntity::class,
        ResultProfileEntity::class,
        CustomAssessmentSessionEntity::class,
        CustomAssessmentResponseEntity::class,
        CustomAssessmentResultEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class HrdDatabase : RoomDatabase() {
    abstract fun dao(): HrdDao

    companion object {
        @Volatile private var instance: HrdDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS local_users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        displayName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        role TEXT NOT NULL,
                        pinHash TEXT NOT NULL,
                        pinSalt TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        failedAttempts INTEGER NOT NULL,
                        lockedUntil INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        lastLoginAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_local_users_username ON local_users(username)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS assessment_packages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        modules TEXT NOT NULL,
                        timeLimitMinutes INTEGER NOT NULL,
                        minimumScore INTEGER NOT NULL,
                        instructions TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        createdBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS package_assignments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        packageId INTEGER NOT NULL,
                        participantId INTEGER NOT NULL,
                        assignedBy TEXT NOT NULL,
                        status TEXT NOT NULL,
                        dueAt INTEGER NOT NULL,
                        assignedAt INTEGER NOT NULL,
                        completedAt INTEGER NOT NULL,
                        FOREIGN KEY(packageId) REFERENCES assessment_packages(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(participantId) REFERENCES participants(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_package_assignments_packageId ON package_assignments(packageId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_package_assignments_participantId ON package_assignments(participantId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_package_assignments_packageId_participantId ON package_assignments(packageId, participantId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS audit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        actor TEXT NOT NULL,
                        role TEXT NOT NULL,
                        action TEXT NOT NULL,
                        entityType TEXT NOT NULL,
                        entityId TEXT NOT NULL,
                        details TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_timestamp ON audit_logs(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_action ON audit_logs(action)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_actor ON audit_logs(actor)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS assessment_integrity (
                        sessionId TEXT NOT NULL PRIMARY KEY,
                        participantId INTEGER NOT NULL,
                        assessmentType TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        deadlineAt INTEGER NOT NULL,
                        startedElapsedMs INTEGER NOT NULL,
                        deadlineElapsedMs INTEGER NOT NULL,
                        completedAt INTEGER NOT NULL,
                        backgroundCount INTEGER NOT NULL,
                        totalBackgroundDurationMs INTEGER NOT NULL,
                        violationCount INTEGER NOT NULL,
                        integrityStatus TEXT NOT NULL,
                        autoSubmitReason TEXT NOT NULL,
                        strictMode INTEGER NOT NULL,
                        randomSeed INTEGER NOT NULL,
                        currentQuestion INTEGER NOT NULL,
                        lastBackgroundAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assessment_integrity_participantId ON assessment_integrity(participantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assessment_integrity_assessmentType ON assessment_integrity(assessmentType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assessment_integrity_startedAt ON assessment_integrity(startedAt)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS proctoring_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId TEXT NOT NULL,
                        participantId INTEGER NOT NULL,
                        assessmentType TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        questionIndex INTEGER NOT NULL,
                        occurredAt INTEGER NOT NULL,
                        durationMs INTEGER NOT NULL,
                        details TEXT NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES assessment_integrity(sessionId) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_proctoring_events_sessionId ON proctoring_events(sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_proctoring_events_occurredAt ON proctoring_events(occurredAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_proctoring_events_eventType ON proctoring_events(eventType)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS question_timings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId TEXT NOT NULL,
                        participantId INTEGER NOT NULL,
                        assessmentType TEXT NOT NULL,
                        questionIndex INTEGER NOT NULL,
                        openedAt INTEGER NOT NULL,
                        lastOpenedAt INTEGER NOT NULL,
                        firstAnsweredAt INTEGER NOT NULL,
                        lastAnsweredAt INTEGER NOT NULL,
                        totalDurationMs INTEGER NOT NULL,
                        answerChanges INTEGER NOT NULL,
                        backgroundCount INTEGER NOT NULL,
                        answered INTEGER NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES assessment_integrity(sessionId) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_question_timings_sessionId ON question_timings(sessionId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_question_timings_sessionId_questionIndex ON question_timings(sessionId, questionIndex)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS role_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        preferredBehavior TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS kpi_definitions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        roleTemplateId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        metricKey TEXT NOT NULL,
                        weight INTEGER NOT NULL,
                        target REAL NOT NULL,
                        direction TEXT NOT NULL,
                        description TEXT NOT NULL,
                        FOREIGN KEY(roleTemplateId) REFERENCES role_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_kpi_definitions_roleTemplateId ON kpi_definitions(roleTemplateId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_kpi_definitions_roleTemplateId_metricKey ON kpi_definitions(roleTemplateId, metricKey)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS operational_fit_results (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        participantId INTEGER NOT NULL,
                        roleTemplateId INTEGER NOT NULL,
                        score INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        rationale TEXT NOT NULL,
                        metricBreakdown TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(participantId) REFERENCES participants(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(roleTemplateId) REFERENCES role_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_operational_fit_results_participantId ON operational_fit_results(participantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_operational_fit_results_roleTemplateId ON operational_fit_results(roleTemplateId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_operational_fit_results_createdAt ON operational_fit_results(createdAt)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS compensation_scenarios (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        roleTemplateId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        fixedPercent INTEGER NOT NULL,
                        individualVariablePercent INTEGER NOT NULL,
                        teamVariablePercent INTEGER NOT NULL,
                        qualityGatePercent INTEGER NOT NULL,
                        safetyGatePercent INTEGER NOT NULL,
                        profitSharePercent INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(roleTemplateId) REFERENCES role_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_compensation_scenarios_roleTemplateId ON compensation_scenarios(roleTemplateId)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS employee_performance (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        participantId INTEGER NOT NULL,
                        roleTemplateId INTEGER NOT NULL,
                        periodLabel TEXT NOT NULL,
                        kpiScore INTEGER NOT NULL,
                        qualityScore INTEGER NOT NULL,
                        safetyScore INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        recordedAt INTEGER NOT NULL,
                        FOREIGN KEY(participantId) REFERENCES participants(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(roleTemplateId) REFERENCES role_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_employee_performance_participantId ON employee_performance(participantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_employee_performance_roleTemplateId ON employee_performance(roleTemplateId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_employee_performance_recordedAt ON employee_performance(recordedAt)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS model_calibrations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        roleTemplateId INTEGER NOT NULL,
                        sampleSize INTEGER NOT NULL,
                        correlationSummary TEXT NOT NULL,
                        recommendation TEXT NOT NULL,
                        calculatedAt INTEGER NOT NULL,
                        FOREIGN KEY(roleTemplateId) REFERENCES role_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_model_calibrations_roleTemplateId ON model_calibrations(roleTemplateId)")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN instrumentVersion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN scoringVersion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN schemaVersion TEXT NOT NULL DEFAULT '1'")
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN definitionChecksum TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN sessionId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assessment_results ADD COLUMN isLegacy INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE assessment_results SET isLegacy = 1 WHERE type IN ('MBTI','DISC','IQ','TYPING')")
                db.execSQL("UPDATE assessment_packages SET modules = REPLACE(modules, 'MBTI', 'WP16')")
                db.execSQL("UPDATE assessment_packages SET modules = REPLACE(modules, 'DISC', 'WBS4')")
                db.execSQL("UPDATE assessment_packages SET modules = REPLACE(modules, 'IQ', 'REASONING')")
                db.execSQL("UPDATE assessment_packages SET modules = REPLACE(modules, 'TYPING', 'SPEED_ACCURACY')")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_definitions (
                        assessmentId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        strategy TEXT NOT NULL,
                        currentInstrumentVersion TEXT NOT NULL,
                        currentScoringVersion TEXT NOT NULL,
                        questionCount INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        assetFolder TEXT NOT NULL,
                        checksum TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_versions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        instrumentVersion TEXT NOT NULL,
                        scoringVersion TEXT NOT NULL,
                        schemaVersion TEXT NOT NULL,
                        checksum TEXT NOT NULL,
                        status TEXT NOT NULL,
                        importedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_versions_assessmentId_instrumentVersion_scoringVersion ON custom_assessment_versions(assessmentId, instrumentVersion, scoringVersion)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_sections (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        sectionId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_sections_assessmentId_sectionId ON custom_assessment_sections(assessmentId, sectionId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_dimensions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        dimensionId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_dimensions_assessmentId_dimensionId ON custom_assessment_dimensions(assessmentId, dimensionId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_questions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        sectionId TEXT NOT NULL,
                        text TEXT NOT NULL,
                        questionType TEXT NOT NULL,
                        dimensionId TEXT NOT NULL,
                        targetPole TEXT NOT NULL,
                        scoreDirection TEXT NOT NULL,
                        weight REAL NOT NULL,
                        required INTEGER NOT NULL,
                        correctOption TEXT,
                        rationale TEXT NOT NULL,
                        stimulus1 TEXT NOT NULL,
                        stimulus2 TEXT NOT NULL,
                        blockId TEXT NOT NULL,
                        practice INTEGER NOT NULL,
                        active INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_questions_assessmentId_questionId ON custom_assessment_questions(assessmentId, questionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_questions_assessmentId ON custom_assessment_questions(assessmentId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_options (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        optionCode TEXT NOT NULL,
                        label TEXT NOT NULL,
                        numericValue INTEGER NOT NULL,
                        orderIndex INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_options_assessmentId_questionId_optionCode ON custom_assessment_options(assessmentId, questionId, optionCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_options_questionId ON custom_assessment_options(questionId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_scoring_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        ruleId TEXT NOT NULL,
                        strategy TEXT NOT NULL,
                        configurationJson TEXT NOT NULL,
                        scoringVersion TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_scoring_rules_assessmentId_ruleId ON custom_scoring_rules(assessmentId, ruleId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_result_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assessmentId TEXT NOT NULL,
                        profileCode TEXT NOT NULL,
                        name TEXT NOT NULL,
                        narrativeJson TEXT NOT NULL,
                        instrumentVersion TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_result_profiles_assessmentId_profileCode ON custom_result_profiles(assessmentId, profileCode)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_sessions (
                        sessionId TEXT NOT NULL PRIMARY KEY,
                        participantId INTEGER NOT NULL,
                        assessmentId TEXT NOT NULL,
                        instrumentVersion TEXT NOT NULL,
                        scoringVersion TEXT NOT NULL,
                        status TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        completedAt INTEGER NOT NULL,
                        completionRate REAL NOT NULL,
                        qualityStatus TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_sessions_participantId ON custom_assessment_sessions(participantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_sessions_assessmentId ON custom_assessment_sessions(assessmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_sessions_startedAt ON custom_assessment_sessions(startedAt)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_responses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId TEXT NOT NULL,
                        participantId INTEGER NOT NULL,
                        assessmentId TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        selectedOption TEXT NOT NULL,
                        numericValue REAL,
                        answeredAt INTEGER NOT NULL,
                        responseTimeMs INTEGER NOT NULL,
                        status TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_assessment_responses_sessionId_questionId ON custom_assessment_responses(sessionId, questionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_responses_participantId ON custom_assessment_responses(participantId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS custom_assessment_results (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId TEXT NOT NULL,
                        participantId INTEGER NOT NULL,
                        assessmentId TEXT NOT NULL,
                        instrumentVersion TEXT NOT NULL,
                        scoringVersion TEXT NOT NULL,
                        score REAL NOT NULL,
                        category TEXT NOT NULL,
                        profileCode TEXT NOT NULL,
                        status TEXT NOT NULL,
                        qualityStatus TEXT NOT NULL,
                        dimensionScoresJson TEXT NOT NULL,
                        details TEXT NOT NULL,
                        completedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_results_participantId ON custom_assessment_results(participantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_results_assessmentId ON custom_assessment_results(assessmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_assessment_results_completedAt ON custom_assessment_results(completedAt)")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_users ADD COLUMN companyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE local_users ADD COLUMN participantId INTEGER")
                db.execSQL("ALTER TABLE local_users ADD COLUMN email TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_users ADD COLUMN accountType TEXT NOT NULL DEFAULT 'STAFF'")
                db.execSQL("ALTER TABLE local_users ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_local_users_companyId ON local_users(companyId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_local_users_participantId ON local_users(participantId)")

                db.execSQL("ALTER TABLE participants ADD COLUMN companyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_participants_companyId ON participants(companyId)")

                db.execSQL("ALTER TABLE assessment_packages ADD COLUMN companyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assessment_packages_companyId ON assessment_packages(companyId)")

                // Akun legacy internal tidak otomatis dijadikan kandidat karena belum terhubung ke participantId.
                db.execSQL("UPDATE local_users SET role = 'COMPANY_HRD', accountType = 'STAFF' WHERE role IN ('ASSESSOR', 'VIEWER')")
                db.execSQL("UPDATE local_users SET accountType = 'ADMIN' WHERE role = 'ADMIN'")
                db.execSQL("UPDATE local_users SET status = CASE WHEN active = 1 THEN 'ACTIVE' ELSE 'INACTIVE' END")
            }
        }

        fun get(context: Context): HrdDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HrdDatabase::class.java,
                "hrd_tools.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { instance = it }
        }
    }
}
