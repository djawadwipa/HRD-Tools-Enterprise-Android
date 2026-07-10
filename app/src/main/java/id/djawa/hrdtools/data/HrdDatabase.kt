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
        AuditLogEntity::class
    ],
    version = 2,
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

        fun get(context: Context): HrdDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HrdDatabase::class.java,
                "hrd_tools.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
