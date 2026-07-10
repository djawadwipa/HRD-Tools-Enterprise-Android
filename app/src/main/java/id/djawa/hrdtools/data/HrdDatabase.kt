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
        ModelCalibrationEntity::class
    ],
    version = 3,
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

        fun get(context: Context): HrdDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HrdDatabase::class.java,
                "hrd_tools.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }
    }
}
