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

    @Query("SELECT * FROM package_assignments WHERE participantId = :participantId")
    suspend fun getAssignmentsForParticipant(participantId: Long): List<PackageAssignmentEntity>

    @Query("SELECT * FROM assessment_results WHERE participantId = :participantId")
    suspend fun getResultsForParticipant(participantId: Long): List<AssessmentResultEntity>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 1000")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM participants ORDER BY id")
    suspend fun getParticipants(): List<ParticipantEntity>

    @Query("SELECT * FROM assessment_results ORDER BY id")
    suspend fun getResults(): List<AssessmentResultEntity>

    @Query("SELECT * FROM assessment_packages ORDER BY id")
    suspend fun getPackages(): List<AssessmentPackageEntity>

    @Query("SELECT * FROM package_assignments ORDER BY id")
    suspend fun getAssignments(): List<PackageAssignmentEntity>

    @Query("SELECT COUNT(*) FROM assessment_packages")
    suspend fun packageCount(): Int

    @Query("SELECT * FROM local_users WHERE username = :username LIMIT 1")
    suspend fun findUser(username: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun getUser(id: Long): LocalUserEntity?

    @Query("SELECT * FROM assessment_packages WHERE id = :id LIMIT 1")
    suspend fun getPackage(id: Long): AssessmentPackageEntity?

    @Query("SELECT * FROM participants WHERE code = :code LIMIT 1")
    suspend fun findParticipantByCode(code: String): ParticipantEntity?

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

    @Delete suspend fun deleteParticipant(participant: ParticipantEntity)
    @Delete suspend fun deleteResult(result: AssessmentResultEntity)
    @Delete suspend fun deletePackage(item: AssessmentPackageEntity)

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
}
