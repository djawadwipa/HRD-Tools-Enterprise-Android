package id.djawa.hrdtools.data

import android.os.SystemClock
import androidx.room.withTransaction
import id.djawa.hrdtools.security.SecurityHasher
import id.djawa.hrdtools.domain.AssessmentType
import id.djawa.hrdtools.domain.IntegrityPolicy
import id.djawa.hrdtools.util.CsvParticipants
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.sqrt

class HrdRepository(private val db: HrdDatabase) {
    private val dao = db.dao()

    fun observeParticipants(): Flow<List<ParticipantEntity>> = dao.observeParticipants()
    fun observeResults(): Flow<List<AssessmentResultEntity>> = dao.observeResults()
    fun observeUsers(): Flow<List<LocalUserEntity>> = dao.observeUsers()
    fun observePackages(): Flow<List<AssessmentPackageEntity>> = dao.observePackages()
    fun observeAssignments(): Flow<List<PackageAssignmentEntity>> = dao.observeAssignments()
    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    fun observeIntegrityRecords(): Flow<List<AssessmentIntegrityEntity>> = dao.observeIntegrityRecords()
    fun observeProctoringEvents(): Flow<List<ProctoringEventEntity>> = dao.observeProctoringEvents()
    fun observeRoleTemplates(): Flow<List<RoleTemplateEntity>> = dao.observeRoleTemplates()
    fun observeKpiDefinitions(): Flow<List<KpiDefinitionEntity>> = dao.observeKpiDefinitions()
    fun observeOperationalFitResults(): Flow<List<OperationalFitResultEntity>> = dao.observeOperationalFitResults()
    fun observeCompensationScenarios(): Flow<List<CompensationScenarioEntity>> = dao.observeCompensationScenarios()
    fun observeEmployeePerformance(): Flow<List<EmployeePerformanceEntity>> = dao.observeEmployeePerformance()
    fun observeModelCalibrations(): Flow<List<ModelCalibrationEntity>> = dao.observeModelCalibrations()

    private suspend fun audit(actor: String, role: String, action: String, type: String, id: String = "", details: String = "") {
        dao.insertAudit(AuditLogEntity(actor = actor, role = role, action = action, entityType = type, entityId = id, details = details.take(1_000)))
    }

    private fun requireStaff(user: LocalUserEntity) {
        require(user.parsedRole != UserRole.CANDIDATE) { "Akun kandidat tidak memiliki kewenangan pengelolaan." }
    }

    private fun canAccessCompany(user: LocalUserEntity, companyId: Long): Boolean =
        user.parsedRole == UserRole.ADMIN || user.companyId == companyId

    private suspend fun requireParticipantAccess(user: LocalUserEntity, participantId: Long): ParticipantEntity {
        val participant = dao.getParticipant(participantId) ?: error("Peserta tidak ditemukan.")
        val permitted = when (user.parsedRole) {
            UserRole.ADMIN -> true
            UserRole.COMPANY_HRD -> participant.companyId == user.companyId
            UserRole.CANDIDATE -> user.participantId == participantId
        }
        require(permitted) { "Anda tidak memiliki akses ke data peserta ini." }
        return participant
    }

    suspend fun upsertParticipant(participant: ParticipantEntity, actorUser: LocalUserEntity): Long {
        requireStaff(actorUser)
        val existing = participant.id.takeIf { it > 0L }?.let { dao.getParticipant(it) }
        if (existing != null) require(canAccessCompany(actorUser, existing.companyId)) { "Peserta berada di perusahaan lain." }
        val scoped = participant.copy(
            companyId = if (actorUser.parsedRole == UserRole.ADMIN) participant.companyId.coerceAtLeast(1L) else actorUser.companyId
        )
        val id = dao.upsertParticipant(scoped)
        audit(actorUser.displayName, actorUser.role, if (participant.id == 0L) "CREATE" else "UPDATE", "PARTICIPANT", (if (participant.id == 0L) id else participant.id).toString(), participant.name)
        return id
    }

    suspend fun deleteParticipant(participant: ParticipantEntity, actorUser: LocalUserEntity) = db.withTransaction {
        requireStaff(actorUser)
        require(canAccessCompany(actorUser, participant.companyId)) { "Peserta berada di perusahaan lain." }
        dao.deleteCandidateUsersForParticipant(participant.id)
        dao.deleteCustomResultsForParticipant(participant.id)
        dao.deleteCustomResponsesForParticipant(participant.id)
        dao.deleteCustomSessionsForParticipant(participant.id)
        dao.deleteParticipant(participant)
        audit(actorUser.displayName, actorUser.role, "DELETE", "PARTICIPANT", participant.id.toString(), participant.name)
    }

    suspend fun insertResult(
        result: AssessmentResultEntity,
        actorUser: LocalUserEntity,
        category: String = "",
        profileCode: String = "",
        resultStatus: String = "COMPLETED",
        qualityStatus: String = "OK",
        dimensionScores: Map<String, Double> = emptyMap()
    ): Long = db.withTransaction {
        requireParticipantAccess(actorUser, result.participantId)
        val id = dao.insertResult(result)
        val assessmentType = AssessmentType.fromStored(result.type)
        if (assessmentType != null && !result.isLegacy) {
            val dimensionJson = JSONObject().apply {
                dimensionScores.forEach { (key, value) -> put(key, value) }
            }.toString()
            dao.insertCustomResult(
                CustomAssessmentResultEntity(
                    sessionId = result.sessionId.ifBlank { "result-$id" },
                    participantId = result.participantId,
                    assessmentId = assessmentType.assessmentId,
                    instrumentVersion = result.instrumentVersion.ifBlank { assessmentType.instrumentVersion },
                    scoringVersion = result.scoringVersion.ifBlank { assessmentType.scoringVersion },
                    score = result.score,
                    category = category.ifBlank { result.summary },
                    profileCode = profileCode,
                    status = resultStatus,
                    qualityStatus = qualityStatus,
                    dimensionScoresJson = dimensionJson,
                    details = result.details,
                    completedAt = result.completedAt
                )
            )
        }
        val completedTypes = dao.getResultsForParticipant(result.participantId).map { it.type }.toSet()
        dao.getAssignmentsForParticipant(result.participantId).forEach { assignment ->
            val item = dao.getPackage(assignment.packageId) ?: return@forEach
            if (item.moduleList().all(completedTypes::contains) && assignment.status != "COMPLETED") {
                dao.updateAssignment(assignment.copy(status = "COMPLETED", completedAt = System.currentTimeMillis()))
                audit(actorUser.displayName, actorUser.role, "COMPLETE", "PACKAGE", item.id.toString(), "${item.name} selesai")
            }
        }
        audit(actorUser.displayName, actorUser.role, "COMPLETE", "ASSESSMENT", id.toString(), "${result.type}: ${result.summary}")
        id
    }

    suspend fun deleteResult(result: AssessmentResultEntity, actorUser: LocalUserEntity) = db.withTransaction {
        requireStaff(actorUser)
        requireParticipantAccess(actorUser, result.participantId)
        if (result.sessionId.isNotBlank()) dao.deleteCustomResultBySession(result.sessionId)
        dao.deleteResult(result)
        audit(actorUser.displayName, actorUser.role, "DELETE", "ASSESSMENT", result.id.toString(), result.type)
    }

    suspend fun createInitialAdmin(displayName: String, username: String, pin: String): Long {
        require(SecurityHasher.validatePin(pin) == null) { SecurityHasher.validatePin(pin) ?: "PIN tidak valid." }
        require(username.matches(Regex("[A-Za-z0-9._-]{3,30}"))) { "Username harus 3–30 karakter dan hanya memakai huruf, angka, titik, garis bawah, atau tanda minus." }
        require(dao.findUser(username.lowercase()) == null) { "Username sudah digunakan." }
        val salt = SecurityHasher.newSalt()
        val id = dao.insertUser(
            LocalUserEntity(
                displayName = displayName.trim().take(100),
                username = username.lowercase(),
                role = UserRole.ADMIN.name,
                pinHash = SecurityHasher.hashPin(pin, salt),
                pinSalt = salt,
                companyId = 1L,
                accountType = "ADMIN"
            )
        )
        audit(displayName, UserRole.ADMIN.name, "INITIALIZE", "ENTERPRISE", id.toString(), "Administrator pertama dibuat")
        return id
    }

    suspend fun createUser(displayName: String, username: String, role: UserRole, pin: String, actorUser: LocalUserEntity): Long {
        require(actorUser.parsedRole == UserRole.ADMIN) { "Hanya Administrator yang dapat membuat akun staf." }
        require(role != UserRole.CANDIDATE) { "Akun kandidat dibuat dari data peserta melalui fitur Kode Akses." }
        require(SecurityHasher.validatePin(pin) == null) { SecurityHasher.validatePin(pin) ?: "PIN tidak valid." }
        require(username.matches(Regex("[A-Za-z0-9._-]{3,30}"))) { "Username tidak valid." }
        require(dao.findUser(username.lowercase()) == null) { "Username sudah digunakan." }
        val salt = SecurityHasher.newSalt()
        val id = dao.insertUser(
            LocalUserEntity(
                displayName = displayName.trim().take(100),
                username = username.lowercase(),
                role = role.name,
                pinHash = SecurityHasher.hashPin(pin, salt),
                pinSalt = salt,
                companyId = actorUser.companyId,
                accountType = if (role == UserRole.ADMIN) "ADMIN" else "STAFF"
            )
        )
        audit(actorUser.displayName, actorUser.role, "CREATE", "USER", id.toString(), "$displayName • ${role.name}")
        return id
    }

    suspend fun createCandidateAccess(
        participantId: Long,
        accessCode: String,
        pin: String,
        actorUser: LocalUserEntity
    ): LocalUserEntity = db.withTransaction {
        requireStaff(actorUser)
        val participant = requireParticipantAccess(actorUser, participantId)
        val normalized = accessCode.trim().lowercase()
        require(normalized.matches(Regex("[a-z0-9._-]{4,30}"))) { "Kode akses harus 4–30 karakter: huruf, angka, titik, garis bawah, atau tanda minus." }
        require(SecurityHasher.validatePin(pin) == null) { SecurityHasher.validatePin(pin) ?: "PIN tidak valid." }
        val byName = dao.findUser(normalized)
        val existing = dao.findCandidateUser(participantId)
        require(byName == null || byName.id == existing?.id) { "Kode akses sudah digunakan." }
        val salt = SecurityHasher.newSalt()
        val entity = LocalUserEntity(
            id = existing?.id ?: 0L,
            displayName = participant.name,
            username = normalized,
            role = UserRole.CANDIDATE.name,
            pinHash = SecurityHasher.hashPin(pin, salt),
            pinSalt = salt,
            active = true,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            companyId = participant.companyId,
            participantId = participant.id,
            email = participant.email,
            accountType = "CANDIDATE",
            status = "ACTIVE"
        )
        val id = if (existing == null) dao.insertUser(entity) else {
            dao.updateUser(entity)
            entity.id
        }
        audit(actorUser.displayName, actorUser.role, if (existing == null) "CREATE" else "RESET", "CANDIDATE_ACCESS", id.toString(), "participant=${participant.id};code=$normalized")
        dao.getUser(id) ?: entity.copy(id = id)
    }

    sealed interface LoginResult {
        data class Success(val user: LocalUserEntity) : LoginResult
        data class Error(val message: String) : LoginResult
    }

    suspend fun login(username: String, pin: String, candidatePortal: Boolean): LoginResult = db.withTransaction {
        val normalized = username.trim().lowercase()
        val user = dao.findUser(normalized) ?: return@withTransaction LoginResult.Error(if (candidatePortal) "Kode akses atau PIN salah." else "Username atau PIN salah.")
        val isCandidate = user.parsedRole == UserRole.CANDIDATE
        if (candidatePortal != isCandidate) {
            return@withTransaction LoginResult.Error(if (candidatePortal) "Kode akses kandidat tidak ditemukan." else "Gunakan menu Mulai Asesmen untuk akun kandidat.")
        }
        if (!user.active || user.status != "ACTIVE") return@withTransaction LoginResult.Error("Akun dinonaktifkan oleh administrator.")
        if (isCandidate && user.participantId == null) return@withTransaction LoginResult.Error("Akun kandidat belum terhubung dengan data peserta.")
        val now = System.currentTimeMillis()
        if (user.lockedUntil > now) {
            val seconds = ((user.lockedUntil - now) / 1000L).coerceAtLeast(1)
            return@withTransaction LoginResult.Error("Akun terkunci sementara. Coba lagi dalam $seconds detik.")
        }
        if (!SecurityHasher.verify(pin, user.pinSalt, user.pinHash)) {
            val attempts = user.failedAttempts + 1
            val lockUntil = if (attempts >= 5) now + 30_000L else 0L
            dao.updateUser(user.copy(failedAttempts = if (attempts >= 5) 0 else attempts, lockedUntil = lockUntil))
            audit(user.displayName, user.role, "LOGIN_FAILED", "SESSION", user.id.toString(), "Percobaan gagal")
            return@withTransaction LoginResult.Error(if (lockUntil > 0L) "Terlalu banyak percobaan. Akun dikunci selama 30 detik." else if (candidatePortal) "Kode akses atau PIN salah." else "Username atau PIN salah.")
        }
        val updated = user.copy(failedAttempts = 0, lockedUntil = 0L, lastLoginAt = now)
        dao.updateUser(updated)
        audit(updated.displayName, updated.role, "LOGIN", "SESSION", updated.id.toString(), if (candidatePortal) "Login kandidat berhasil" else "Login staf berhasil")
        LoginResult.Success(updated)
    }

    suspend fun getUser(id: Long): LocalUserEntity? = dao.getUser(id)

    suspend fun toggleUser(user: LocalUserEntity, actorUser: LocalUserEntity) {
        val permitted = actorUser.parsedRole == UserRole.ADMIN ||
            (actorUser.parsedRole == UserRole.COMPANY_HRD && user.parsedRole == UserRole.CANDIDATE && user.companyId == actorUser.companyId)
        require(permitted) { "Anda tidak memiliki kewenangan mengubah akun ini." }
        require(user.parsedRole != UserRole.ADMIN || !user.active) { "Administrator utama tidak boleh dinonaktifkan dari layar ini." }
        val active = !user.active
        dao.updateUser(user.copy(active = active, status = if (active) "ACTIVE" else "INACTIVE"))
        audit(actorUser.displayName, actorUser.role, "UPDATE", "USER", user.id.toString(), "active=$active")
    }

    suspend fun changePin(userId: Long, oldPin: String, newPin: String, actorUser: LocalUserEntity) {
        require(userId == actorUser.id) { "PIN hanya dapat diubah oleh pemilik akun." }
        val user = dao.getUser(userId) ?: error("Akun tidak ditemukan.")
        require(SecurityHasher.verify(oldPin, user.pinSalt, user.pinHash)) { "PIN lama salah." }
        require(SecurityHasher.validatePin(newPin) == null) { SecurityHasher.validatePin(newPin) ?: "PIN baru tidak valid." }
        val salt = SecurityHasher.newSalt()
        dao.updateUser(user.copy(pinSalt = salt, pinHash = SecurityHasher.hashPin(newPin, salt)))
        audit(actorUser.displayName, actorUser.role, "CHANGE_PIN", "USER", user.id.toString(), "PIN diperbarui")
    }

    suspend fun upsertPackage(item: AssessmentPackageEntity, actorUser: LocalUserEntity): Long {
        requireStaff(actorUser)
        require(item.name.isNotBlank()) { "Nama paket wajib diisi." }
        require(item.moduleList().isNotEmpty()) { "Pilih minimal satu modul." }
        if (item.id > 0L) require(canAccessCompany(actorUser, item.companyId)) { "Paket berada di perusahaan lain." }
        val scoped = item.copy(
            createdBy = if (item.id == 0L) actorUser.displayName else item.createdBy,
            companyId = if (actorUser.parsedRole == UserRole.ADMIN) item.companyId.coerceAtLeast(1L) else actorUser.companyId
        )
        val id = dao.upsertPackage(scoped)
        audit(actorUser.displayName, actorUser.role, if (item.id == 0L) "CREATE" else "UPDATE", "PACKAGE", (if (item.id == 0L) id else item.id).toString(), item.name)
        return id
    }

    suspend fun deletePackage(item: AssessmentPackageEntity, actorUser: LocalUserEntity) {
        requireStaff(actorUser)
        require(canAccessCompany(actorUser, item.companyId)) { "Paket berada di perusahaan lain." }
        dao.deletePackage(item)
        audit(actorUser.displayName, actorUser.role, "DELETE", "PACKAGE", item.id.toString(), item.name)
    }

    suspend fun assignPackage(packageId: Long, participantId: Long, dueAt: Long, actorUser: LocalUserEntity): Long {
        requireStaff(actorUser)
        val participant = requireParticipantAccess(actorUser, participantId)
        val pack = dao.getPackage(packageId) ?: error("Paket tidak ditemukan.")
        require(canAccessCompany(actorUser, pack.companyId) && pack.companyId == participant.companyId) { "Paket dan peserta harus berada dalam perusahaan yang sama." }
        val id = dao.insertAssignment(PackageAssignmentEntity(packageId = packageId, participantId = participantId, assignedBy = actorUser.displayName, dueAt = dueAt))
        audit(actorUser.displayName, actorUser.role, "ASSIGN", "PACKAGE", packageId.toString(), "participant=$participantId")
        return id
    }

    suspend fun importParticipantsCsv(text: String, actorUser: LocalUserEntity): CsvParticipants.ImportResult = db.withTransaction {
        requireStaff(actorUser)
        val parsed = CsvParticipants.parse(text)
        parsed.rows.forEach { incoming ->
            val existing = dao.findParticipantByCode(incoming.code)
            if (existing != null) require(canAccessCompany(actorUser, existing.companyId)) { "Kode peserta ${incoming.code} dimiliki perusahaan lain." }
            val scoped = incoming.copy(
                id = existing?.id ?: 0L,
                createdAt = existing?.createdAt ?: incoming.createdAt,
                companyId = if (actorUser.parsedRole == UserRole.ADMIN) existing?.companyId ?: actorUser.companyId else actorUser.companyId
            )
            dao.upsertParticipant(scoped)
        }
        audit(actorUser.displayName, actorUser.role, "IMPORT", "PARTICIPANT", details = "${parsed.rows.size} diterima, ${parsed.rejected} ditolak")
        parsed
    }

    suspend fun participantsCsv(actorUser: LocalUserEntity): ByteArray {
        requireStaff(actorUser)
        val participants = dao.getParticipants().filter { canAccessCompany(actorUser, it.companyId) }
        return CsvParticipants.export(participants)
    }

    suspend fun clearAll(actor: String, role: String) = db.withTransaction {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat menghapus seluruh data." }
        dao.deleteModelCalibrations()
        dao.deleteEmployeePerformance()
        dao.deleteCompensationScenarios()
        dao.deleteOperationalFitResults()
        dao.deleteKpiDefinitions()
        dao.deleteRoleTemplates()
        dao.deleteCustomAssessmentResults()
        dao.deleteCustomAssessmentResponses()
        dao.deleteCustomAssessmentSessions()
        dao.deleteQuestionTimings()
        dao.deleteProctoringEvents()
        dao.deleteIntegrityRecords()
        dao.deleteAssignments()
        dao.deletePackages()
        dao.deleteAllCandidateUsers()
        dao.deleteAllResults()
        dao.deleteAllParticipants()
        audit(actor, role, "PURGE", "DATABASE", details = "Data operasional, proctoring, peserta, hasil, paket, dan assignment dihapus")
    }

    private suspend fun deleteScopedDemoParticipants(actorUser: LocalUserEntity): Int {
        val demos = dao.getParticipants().filter { it.isDemo && canAccessCompany(actorUser, it.companyId) }
        demos.forEach { participant ->
            dao.deleteCandidateUsersForParticipant(participant.id)
            dao.deleteCustomResultsForParticipant(participant.id)
            dao.deleteCustomResponsesForParticipant(participant.id)
            dao.deleteCustomSessionsForParticipant(participant.id)
            dao.deleteParticipant(participant)
        }
        return demos.size
    }

    suspend fun clearDemo(actorUser: LocalUserEntity) = db.withTransaction {
        requireStaff(actorUser)
        val deleted = deleteScopedDemoParticipants(actorUser)
        audit(actorUser.displayName, actorUser.role, "DELETE", "DEMO_DATA", details = "$deleted peserta demo pada scope perusahaan dihapus")
    }

    suspend fun seedDemo(actorUser: LocalUserEntity) = db.withTransaction {
        requireStaff(actorUser)
        deleteScopedDemoParticipants(actorUser)
        val names = listOf("Alya Pratama", "Bima Saputra", "Citra Lestari", "Damar Wibowo", "Eka Maharani", "Farhan Akbar", "Gita Permata", "Hendra Wijaya", "Intan Sari", "Joko Santoso")
        val positions = listOf("Staff Administrasi", "HR Officer", "Warehouse Supervisor", "Customer Service")
        val ids = dao.insertParticipants(names.mapIndexed { index, name -> ParticipantEntity(code = "DEMO-${(index + 1).toString().padStart(3, '0')}-${actorUser.companyId}", name = name, position = positions[index % positions.size], department = if (index % 2 == 0) "Operations" else "People", batch = "Batch ${(index % 3) + 1}", email = "demo${index + 1}@example.com", isDemo = true, companyId = actorUser.companyId) })
        val preferenceCodes = listOf("K-P-A-T", "R-V-H-F", "K-V-A-F", "R-P-H-T", "K-P-H-T")
        val behaviorProfiles = listOf("H-R", "R-S", "S-K", "K-H", "H-K")
        ids.forEachIndexed { index, id ->
            val reasoning = (52 + index * 4).coerceAtMost(94).toDouble()
            val accuracy = (90 + index % 9).toDouble()
            val correctSpeed = 3.8 + index * 0.25
            dao.insertResults(listOf(
                AssessmentResultEntity(
                    participantId = id, type = "WP16", score = 50.0 + index,
                    summary = preferenceCodes[index % preferenceCodes.size],
                    details = "Dimensi: KR=${45 + index}; PV=${55 - index / 2.0}; AH=${48 + index}; TF=${52 - index / 3.0}; KS=${60 + index}; AT=${58 + index}. Data demo; validasi melalui wawancara.", isDemo = true
                ),
                AssessmentResultEntity(
                    participantId = id, type = "WBS4", score = 55.0 + index,
                    summary = behaviorProfiles[index % behaviorProfiles.size],
                    details = "Dimensi: H=${55 + index}; R=${62 - index}; S=${58 + index / 2.0}; K=${60 + index / 3.0}. Data demo; bukan ranking kepribadian.", isDemo = true
                ),
                AssessmentResultEntity(
                    participantId = id, type = "REASONING", score = reasoning,
                    summary = "Skor Penalaran ${reasoning.toInt()}",
                    details = "Dimensi: POLA=${4 + index % 5}; LOGIKA=${3 + index % 6}; INFORMASI=${4 + index % 4}; MASALAH=${3 + index % 5}; KONSISTENSI=${4 + index % 5}. Indikator nonklinis.", isDemo = true
                ),
                AssessmentResultEntity(
                    participantId = id, type = "SPEED_ACCURACY", score = (60 + index * 3).coerceAtMost(92).toDouble(),
                    summary = listOf("Seimbang - Stabil", "Cepat - Teliti", "Deliberatif - Akurat")[index % 3],
                    details = "Dimensi: Kecepatan Benar=${"%.2f".format(Locale.US, correctSpeed)}; Akurasi=${"%.2f".format(Locale.US, accuracy)}; Konsistensi=${75 + index}; Indeks Pilot=${60 + index * 3}. Data demo.", isDemo = true
                )
            ))
        }
        if (dao.packageCountForCompany(actorUser.companyId) == 0) {
            dao.upsertPackage(AssessmentPackageEntity(name = "Paket Pemetaan Lengkap", description = "Empat instrumen Sinergi HRD", modules = "WP16,WBS4,REASONING,SPEED_ACCURACY", timeLimitMinutes = 100, minimumScore = 0, createdBy = actorUser.displayName, companyId = actorUser.companyId))
            dao.upsertPackage(AssessmentPackageEntity(name = "Staff Administrasi", description = "Fokus perilaku, penalaran, kecepatan, dan akurasi kerja", modules = "WBS4,REASONING,SPEED_ACCURACY", timeLimitMinutes = 85, minimumScore = 0, createdBy = actorUser.displayName, companyId = actorUser.companyId))
        }
        audit(actorUser.displayName, actorUser.role, "CREATE", "DEMO_DATA", details = "10 peserta dan hasil asesmen dibuat pada companyId=${actorUser.companyId}")
    }

    suspend fun createBackupJson(actor: String, role: String): String {
        require(role == UserRole.ADMIN.name) { "Hanya Administrator yang dapat membuat backup seluruh data." }
        val participants = dao.getParticipants()
        val results = dao.getResults()
        val packages = dao.getPackages()
        val assignments = dao.getAssignments()
        val integrityRecords = dao.getIntegrityRecords()
        val proctoringEvents = dao.getProctoringEvents()
        val questionTimings = dao.getQuestionTimings()
        val roleTemplates = dao.getRoleTemplates()
        val kpis = dao.getKpiDefinitions()
        val compensation = dao.getCompensationScenarios()
        val performance = dao.getEmployeePerformance()
        val operationalFits = dao.getOperationalFitResults()
        val calibrations = dao.getModelCalibrations()
        val customDefinitions = dao.getCustomDefinitions()
        val customVersions = dao.getCustomVersions()
        val customSessions = dao.getCustomSessions()
        val customResponses = dao.getCustomResponses()
        val customResults = dao.getCustomResults()

        fun participantsJson() = JSONArray().apply {
            participants.forEach { item -> put(JSONObject()
                .put("id", item.id).put("code", item.code).put("name", item.name)
                .put("position", item.position).put("department", item.department)
                .put("batch", item.batch).put("email", item.email).put("notes", item.notes)
                .put("isDemo", item.isDemo).put("createdAt", item.createdAt).put("companyId", item.companyId)) }
        }
        fun resultsJson() = JSONArray().apply {
            results.forEach { item -> put(JSONObject()
                .put("participantId", item.participantId).put("type", item.type)
                .put("score", item.score).put("summary", item.summary).put("details", item.details)
                .put("completedAt", item.completedAt).put("isDemo", item.isDemo)
                .put("instrumentVersion", item.instrumentVersion).put("scoringVersion", item.scoringVersion)
                .put("schemaVersion", item.schemaVersion).put("definitionChecksum", item.definitionChecksum)
                .put("sessionId", item.sessionId).put("isLegacy", item.isLegacy)) }
        }
        fun packagesJson() = JSONArray().apply {
            packages.forEach { item -> put(JSONObject()
                .put("id", item.id).put("name", item.name).put("description", item.description)
                .put("modules", item.modules).put("timeLimitMinutes", item.timeLimitMinutes)
                .put("minimumScore", item.minimumScore).put("instructions", item.instructions)
                .put("active", item.active).put("createdBy", item.createdBy).put("createdAt", item.createdAt).put("companyId", item.companyId)) }
        }
        fun assignmentsJson() = JSONArray().apply {
            assignments.forEach { item -> put(JSONObject()
                .put("packageId", item.packageId).put("participantId", item.participantId)
                .put("assignedBy", item.assignedBy).put("status", item.status)
                .put("dueAt", item.dueAt).put("assignedAt", item.assignedAt).put("completedAt", item.completedAt)) }
        }
        fun integrityJson() = JSONArray().apply {
            integrityRecords.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentType", item.assessmentType).put("startedAt", item.startedAt)
                .put("deadlineAt", item.deadlineAt).put("startedElapsedMs", item.startedElapsedMs)
                .put("deadlineElapsedMs", item.deadlineElapsedMs).put("completedAt", item.completedAt)
                .put("backgroundCount", item.backgroundCount).put("totalBackgroundDurationMs", item.totalBackgroundDurationMs)
                .put("violationCount", item.violationCount).put("integrityStatus", item.integrityStatus)
                .put("autoSubmitReason", item.autoSubmitReason).put("strictMode", item.strictMode)
                .put("randomSeed", item.randomSeed).put("currentQuestion", item.currentQuestion)
                .put("lastBackgroundAt", item.lastBackgroundAt)) }
        }
        fun proctoringJson() = JSONArray().apply {
            proctoringEvents.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentType", item.assessmentType).put("eventType", item.eventType)
                .put("questionIndex", item.questionIndex).put("occurredAt", item.occurredAt)
                .put("durationMs", item.durationMs).put("details", item.details)) }
        }
        fun timingJson() = JSONArray().apply {
            questionTimings.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentType", item.assessmentType).put("questionIndex", item.questionIndex)
                .put("openedAt", item.openedAt).put("lastOpenedAt", item.lastOpenedAt)
                .put("firstAnsweredAt", item.firstAnsweredAt).put("lastAnsweredAt", item.lastAnsweredAt)
                .put("totalDurationMs", item.totalDurationMs).put("answerChanges", item.answerChanges)
                .put("backgroundCount", item.backgroundCount).put("answered", item.answered)) }
        }
        fun rolesJson() = JSONArray().apply {
            roleTemplates.forEach { item -> put(JSONObject()
                .put("id", item.id).put("name", item.name).put("description", item.description)
                .put("preferredBehavior", item.preferredBehavior).put("active", item.active)
                .put("createdAt", item.createdAt)) }
        }
        fun kpisJson() = JSONArray().apply {
            kpis.forEach { item -> put(JSONObject()
                .put("roleTemplateId", item.roleTemplateId).put("name", item.name)
                .put("metricKey", item.metricKey).put("weight", item.weight).put("target", item.target)
                .put("direction", item.direction).put("description", item.description)) }
        }
        fun fitJson() = JSONArray().apply {
            operationalFits.forEach { item -> put(JSONObject()
                .put("participantId", item.participantId).put("roleTemplateId", item.roleTemplateId)
                .put("score", item.score).put("status", item.status).put("rationale", item.rationale)
                .put("metricBreakdown", item.metricBreakdown).put("createdAt", item.createdAt)) }
        }
        fun compensationJson() = JSONArray().apply {
            compensation.forEach { item -> put(JSONObject()
                .put("roleTemplateId", item.roleTemplateId).put("name", item.name)
                .put("fixedPercent", item.fixedPercent).put("individualVariablePercent", item.individualVariablePercent)
                .put("teamVariablePercent", item.teamVariablePercent).put("qualityGatePercent", item.qualityGatePercent)
                .put("safetyGatePercent", item.safetyGatePercent).put("profitSharePercent", item.profitSharePercent)
                .put("notes", item.notes).put("createdAt", item.createdAt)) }
        }
        fun performanceJson() = JSONArray().apply {
            performance.forEach { item -> put(JSONObject()
                .put("participantId", item.participantId).put("roleTemplateId", item.roleTemplateId)
                .put("periodLabel", item.periodLabel).put("kpiScore", item.kpiScore)
                .put("qualityScore", item.qualityScore).put("safetyScore", item.safetyScore)
                .put("notes", item.notes).put("recordedAt", item.recordedAt)) }
        }
        fun calibrationJson() = JSONArray().apply {
            calibrations.forEach { item -> put(JSONObject()
                .put("roleTemplateId", item.roleTemplateId).put("sampleSize", item.sampleSize)
                .put("correlationSummary", item.correlationSummary).put("recommendation", item.recommendation)
                .put("calculatedAt", item.calculatedAt)) }
        }
        fun customDefinitionsJson() = JSONArray().apply {
            customDefinitions.forEach { item -> put(JSONObject()
                .put("assessmentId", item.assessmentId).put("name", item.name)
                .put("active", item.active).put("strategy", item.strategy)
                .put("instrumentVersion", item.currentInstrumentVersion)
                .put("scoringVersion", item.currentScoringVersion)
                .put("questionCount", item.questionCount).put("durationSeconds", item.durationSeconds)
                .put("assetFolder", item.assetFolder).put("checksum", item.checksum)
                .put("updatedAt", item.updatedAt)) }
        }
        fun customVersionsJson() = JSONArray().apply {
            customVersions.forEach { item -> put(JSONObject()
                .put("assessmentId", item.assessmentId).put("instrumentVersion", item.instrumentVersion)
                .put("scoringVersion", item.scoringVersion).put("schemaVersion", item.schemaVersion)
                .put("checksum", item.checksum).put("status", item.status).put("importedAt", item.importedAt)) }
        }
        fun customSessionsJson() = JSONArray().apply {
            customSessions.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentId", item.assessmentId).put("instrumentVersion", item.instrumentVersion)
                .put("scoringVersion", item.scoringVersion).put("status", item.status)
                .put("startedAt", item.startedAt).put("completedAt", item.completedAt)
                .put("completionRate", item.completionRate).put("qualityStatus", item.qualityStatus)) }
        }
        fun customResponsesJson() = JSONArray().apply {
            customResponses.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentId", item.assessmentId).put("questionId", item.questionId)
                .put("selectedOption", item.selectedOption)
                .put("numericValue", item.numericValue ?: JSONObject.NULL)
                .put("answeredAt", item.answeredAt).put("responseTimeMs", item.responseTimeMs)
                .put("status", item.status)) }
        }
        fun customResultsJson() = JSONArray().apply {
            customResults.forEach { item -> put(JSONObject()
                .put("sessionId", item.sessionId).put("participantId", item.participantId)
                .put("assessmentId", item.assessmentId).put("instrumentVersion", item.instrumentVersion)
                .put("scoringVersion", item.scoringVersion).put("score", item.score)
                .put("category", item.category).put("profileCode", item.profileCode)
                .put("status", item.status).put("qualityStatus", item.qualityStatus)
                .put("dimensionScoresJson", item.dimensionScoresJson).put("details", item.details)
                .put("completedAt", item.completedAt)) }
        }

        audit(actor, role, "EXPORT", "BACKUP", details =
            "${participants.size} peserta, ${results.size} hasil, ${integrityRecords.size} sesi integritas, ${roleTemplates.size} template posisi")
        return JSONObject()
            .put("schemaVersion", 5)
            .put("app", "Sinergi HRD Enterprise")
            .put("developer", "Djawa Dwipa")
            .put("exportedAt", System.currentTimeMillis())
            .put("participants", participantsJson())
            .put("results", resultsJson())
            .put("packages", packagesJson())
            .put("assignments", assignmentsJson())
            .put("integrityRecords", integrityJson())
            .put("proctoringEvents", proctoringJson())
            .put("questionTimings", timingJson())
            .put("roleTemplates", rolesJson())
            .put("kpiDefinitions", kpisJson())
            .put("operationalFitResults", fitJson())
            .put("compensationScenarios", compensationJson())
            .put("employeePerformance", performanceJson())
            .put("modelCalibrations", calibrationJson())
            .put("customAssessmentDefinitions", customDefinitionsJson())
            .put("customAssessmentVersions", customVersionsJson())
            .put("customAssessmentSessions", customSessionsJson())
            .put("customAssessmentResponses", customResponsesJson())
            .put("customAssessmentResults", customResultsJson())
            .put("securityNote", "Akun pengguna, hash PIN, konfigurasi biometrik, sesi login, dan audit log tidak diekspor.")
            .toString(2)
    }

    suspend fun restoreBackupJson(json: String, actor: String, role: String) = db.withTransaction {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat melakukan restore." }
        require(json.length <= 20_000_000) { "File backup melebihi batas 20 MB." }
        val root = JSONObject(json)
        val schema = root.optInt("schemaVersion", -1)
        require(schema in 1..5) { "Versi backup tidak didukung." }
        val participantJson = root.getJSONArray("participants")
        val resultJson = root.getJSONArray("results")
        val packageJson = root.optJSONArray("packages") ?: JSONArray()
        val assignmentJson = root.optJSONArray("assignments") ?: JSONArray()
        val integrityJson = root.optJSONArray("integrityRecords") ?: JSONArray()
        val proctoringJson = root.optJSONArray("proctoringEvents") ?: JSONArray()
        val timingJson = root.optJSONArray("questionTimings") ?: JSONArray()
        val roleJson = root.optJSONArray("roleTemplates") ?: JSONArray()
        val kpiJson = root.optJSONArray("kpiDefinitions") ?: JSONArray()
        val fitJson = root.optJSONArray("operationalFitResults") ?: JSONArray()
        val compensationJson = root.optJSONArray("compensationScenarios") ?: JSONArray()
        val performanceJson = root.optJSONArray("employeePerformance") ?: JSONArray()
        val calibrationJson = root.optJSONArray("modelCalibrations") ?: JSONArray()
        val customDefinitionsJson = root.optJSONArray("customAssessmentDefinitions") ?: JSONArray()
        val customVersionsJson = root.optJSONArray("customAssessmentVersions") ?: JSONArray()
        val customSessionsJson = root.optJSONArray("customAssessmentSessions") ?: JSONArray()
        val customResponsesJson = root.optJSONArray("customAssessmentResponses") ?: JSONArray()
        val customResultsJson = root.optJSONArray("customAssessmentResults") ?: JSONArray()

        require(participantJson.length() <= 10_000) { "Jumlah peserta terlalu besar." }
        require(resultJson.length() <= 100_000) { "Jumlah hasil terlalu besar." }
        require(integrityJson.length() <= 100_000) { "Jumlah sesi integritas terlalu besar." }
        require(proctoringJson.length() <= 1_000_000) { "Jumlah event proctoring terlalu besar." }
        require(timingJson.length() <= 1_000_000) { "Jumlah time-tracker terlalu besar." }
        require(customSessionsJson.length() <= 100_000) { "Jumlah sesi asesmen kustom terlalu besar." }
        require(customResponsesJson.length() <= 2_000_000) { "Jumlah jawaban asesmen terlalu besar." }
        require(customResultsJson.length() <= 100_000) { "Jumlah hasil asesmen kustom terlalu besar." }

        val oldParticipantIds = mutableListOf<Long>()
        val participants = buildList {
            for (index in 0 until participantJson.length()) {
                val item = participantJson.getJSONObject(index)
                oldParticipantIds.add(item.getLong("id"))
                add(ParticipantEntity(
                    code = item.getString("code").take(50), name = item.getString("name").take(150),
                    position = item.optString("position").take(150), department = item.optString("department").take(150),
                    batch = item.optString("batch").take(100), email = item.optString("email").take(200),
                    notes = item.optString("notes").take(2_000), isDemo = item.optBoolean("isDemo", false),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    companyId = item.optLong("companyId", 1L).coerceAtLeast(1L)
                ))
            }
        }

        dao.deleteModelCalibrations()
        dao.deleteEmployeePerformance()
        dao.deleteCompensationScenarios()
        dao.deleteOperationalFitResults()
        dao.deleteKpiDefinitions()
        dao.deleteRoleTemplates()
        dao.deleteCustomAssessmentResults()
        dao.deleteCustomAssessmentResponses()
        dao.deleteCustomAssessmentSessions()
        dao.deleteQuestionTimings()
        dao.deleteProctoringEvents()
        dao.deleteIntegrityRecords()
        dao.deleteAssignments()
        dao.deletePackages()
        dao.deleteAllCandidateUsers()
        dao.deleteAllResults()
        dao.deleteAllParticipants()

        val newParticipantIds = dao.insertParticipants(participants)
        val participantIdMap = oldParticipantIds.zip(newParticipantIds).toMap()

        for (index in 0 until customDefinitionsJson.length()) {
            val item = customDefinitionsJson.getJSONObject(index)
            val type = AssessmentType.entries.firstOrNull { it.assessmentId == item.optString("assessmentId") } ?: continue
            dao.upsertCustomDefinition(
                AssessmentDefinitionEntity(
                    assessmentId = type.assessmentId,
                    name = item.optString("name", type.label).take(200),
                    active = item.optBoolean("active", true),
                    strategy = item.optString("strategy", type.strategy.name).take(60),
                    currentInstrumentVersion = item.optString("instrumentVersion", type.instrumentVersion).take(50),
                    currentScoringVersion = item.optString("scoringVersion", type.scoringVersion).take(50),
                    questionCount = item.optInt("questionCount", type.questionCount),
                    durationSeconds = item.optInt("durationSeconds", 0).coerceAtLeast(0),
                    assetFolder = type.assetFolder,
                    checksum = item.optString("checksum").take(128),
                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        for (index in 0 until customVersionsJson.length()) {
            val item = customVersionsJson.getJSONObject(index)
            if (AssessmentType.entries.none { it.assessmentId == item.optString("assessmentId") }) continue
            dao.upsertCustomVersion(
                AssessmentVersionEntity(
                    assessmentId = item.getString("assessmentId").take(80),
                    instrumentVersion = item.optString("instrumentVersion").take(50),
                    scoringVersion = item.optString("scoringVersion").take(50),
                    schemaVersion = item.optString("schemaVersion", "1").take(30),
                    checksum = item.optString("checksum").take(128),
                    status = item.optString("status", "RESTORED").take(50),
                    importedAt = item.optLong("importedAt", System.currentTimeMillis())
                )
            )
        }

        val restoredResults = buildList {
            for (index in 0 until resultJson.length()) {
                val item = resultJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                add(AssessmentResultEntity(
                    participantId = participantId, type = item.getString("type").take(30),
                    score = item.getDouble("score").coerceIn(0.0, 1000.0),
                    summary = item.getString("summary").take(500), details = item.optString("details").take(5_000),
                    completedAt = item.optLong("completedAt", System.currentTimeMillis()),
                    isDemo = item.optBoolean("isDemo", false),
                    instrumentVersion = item.optString("instrumentVersion"),
                    scoringVersion = item.optString("scoringVersion"),
                    schemaVersion = item.optString("schemaVersion", "1"),
                    definitionChecksum = item.optString("definitionChecksum"),
                    sessionId = item.optString("sessionId"),
                    isLegacy = item.optBoolean("isLegacy", item.optString("type") in listOf("MBTI", "DISC", "IQ", "TYPING"))
                ))
            }
        }
        dao.insertResults(restoredResults)

        if (customSessionsJson.length() > 0) {
            for (index in 0 until customSessionsJson.length()) {
                val item = customSessionsJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                if (AssessmentType.entries.none { it.assessmentId == item.optString("assessmentId") }) continue
                dao.upsertCustomSession(
                    CustomAssessmentSessionEntity(
                        sessionId = item.getString("sessionId").take(100),
                        participantId = participantId,
                        assessmentId = item.getString("assessmentId").take(80),
                        instrumentVersion = item.optString("instrumentVersion").take(50),
                        scoringVersion = item.optString("scoringVersion").take(50),
                        status = item.optString("status", "COMPLETED").take(50),
                        startedAt = item.optLong("startedAt", System.currentTimeMillis()),
                        completedAt = item.optLong("completedAt", 0L),
                        completionRate = item.optDouble("completionRate", 0.0).coerceIn(0.0, 1.0),
                        qualityStatus = item.optString("qualityStatus", "RESTORED").take(50)
                    )
                )
            }
            for (index in 0 until customResponsesJson.length()) {
                val item = customResponsesJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                if (dao.getCustomSession(item.getString("sessionId")) == null) continue
                dao.upsertCustomResponse(
                    CustomAssessmentResponseEntity(
                        sessionId = item.getString("sessionId").take(100),
                        participantId = participantId,
                        assessmentId = item.getString("assessmentId").take(80),
                        questionId = item.getString("questionId").take(80),
                        selectedOption = item.optString("selectedOption").take(100),
                        numericValue = if (item.isNull("numericValue")) null else item.optDouble("numericValue"),
                        answeredAt = item.optLong("answeredAt", System.currentTimeMillis()),
                        responseTimeMs = item.optLong("responseTimeMs", 0L).coerceAtLeast(0L),
                        status = item.optString("status", "ANSWERED").take(40)
                    )
                )
            }
            for (index in 0 until customResultsJson.length()) {
                val item = customResultsJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                dao.insertCustomResult(
                    CustomAssessmentResultEntity(
                        sessionId = item.getString("sessionId").take(100),
                        participantId = participantId,
                        assessmentId = item.getString("assessmentId").take(80),
                        instrumentVersion = item.optString("instrumentVersion").take(50),
                        scoringVersion = item.optString("scoringVersion").take(50),
                        score = item.optDouble("score", 0.0),
                        category = item.optString("category").take(200),
                        profileCode = item.optString("profileCode").take(100),
                        status = item.optString("status", "COMPLETED").take(50),
                        qualityStatus = item.optString("qualityStatus", "RESTORED").take(50),
                        dimensionScoresJson = item.optString("dimensionScoresJson", "{}").take(20_000),
                        details = item.optString("details").take(20_000),
                        completedAt = item.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }
        } else {
            restoredResults.filter { !it.isLegacy }.forEach { item ->
                AssessmentType.fromStored(item.type)?.let { type ->
                    dao.insertCustomResult(
                        CustomAssessmentResultEntity(
                            sessionId = item.sessionId.ifBlank { "restored-${item.participantId}-${item.completedAt}" },
                            participantId = item.participantId,
                            assessmentId = type.assessmentId,
                            instrumentVersion = item.instrumentVersion.ifBlank { type.instrumentVersion },
                            scoringVersion = item.scoringVersion.ifBlank { type.scoringVersion },
                            score = item.score,
                            category = item.summary,
                            profileCode = "",
                            status = "RESTORED",
                            qualityStatus = "UNKNOWN",
                            dimensionScoresJson = "{}",
                            details = item.details,
                            completedAt = item.completedAt
                        )
                    )
                }
            }
        }

        val packageIdMap = mutableMapOf<Long, Long>()
        for (index in 0 until packageJson.length()) {
            val item = packageJson.getJSONObject(index)
            val oldId = item.getLong("id")
            val newId = dao.upsertPackage(AssessmentPackageEntity(
                name = item.getString("name").take(150), description = item.optString("description").take(1_000),
                modules = item.getString("modules").take(100), timeLimitMinutes = item.optInt("timeLimitMinutes", 60).coerceIn(5, 480),
                minimumScore = item.optInt("minimumScore", 0).coerceIn(0, 100), instructions = item.optString("instructions").take(2_000),
                active = item.optBoolean("active", true), createdBy = item.optString("createdBy", actor).take(100),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                companyId = item.optLong("companyId", 1L).coerceAtLeast(1L)
            ))
            packageIdMap[oldId] = newId
        }
        for (index in 0 until assignmentJson.length()) {
            val item = assignmentJson.getJSONObject(index)
            val packageId = packageIdMap[item.getLong("packageId")] ?: continue
            val participantId = participantIdMap[item.getLong("participantId")] ?: continue
            dao.insertAssignment(PackageAssignmentEntity(
                packageId = packageId, participantId = participantId, assignedBy = item.optString("assignedBy", actor).take(100),
                status = item.optString("status", "ASSIGNED").take(30), dueAt = item.optLong("dueAt", 0),
                assignedAt = item.optLong("assignedAt", System.currentTimeMillis()), completedAt = item.optLong("completedAt", 0)
            ))
        }

        val roleIdMap = mutableMapOf<Long, Long>()
        for (index in 0 until roleJson.length()) {
            val item = roleJson.getJSONObject(index)
            val oldId = item.getLong("id")
            val newId = dao.upsertRoleTemplate(RoleTemplateEntity(
                name = item.getString("name").take(150), description = item.optString("description").take(2_000),
                preferredBehavior = item.optString("preferredBehavior").take(500), active = item.optBoolean("active", true),
                createdAt = item.optLong("createdAt", System.currentTimeMillis())
            ))
            roleIdMap[oldId] = newId
        }
        for (index in 0 until kpiJson.length()) {
            val item = kpiJson.getJSONObject(index)
            val roleId = roleIdMap[item.getLong("roleTemplateId")] ?: continue
            dao.upsertKpiDefinition(KpiDefinitionEntity(
                roleTemplateId = roleId, name = item.getString("name").take(150),
                metricKey = item.getString("metricKey").take(80), weight = item.optInt("weight", 0).coerceIn(0, 100),
                target = item.optDouble("target", 0.0), direction = item.optString("direction", "HIGHER_BETTER").take(30),
                description = item.optString("description").take(1_000)
            ))
        }

        if (schema >= 3) {
            for (index in 0 until integrityJson.length()) {
                val item = integrityJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                dao.upsertIntegrity(AssessmentIntegrityEntity(
                    sessionId = item.getString("sessionId").take(100), participantId = participantId,
                    assessmentType = item.getString("assessmentType").take(30), startedAt = item.getLong("startedAt"),
                    deadlineAt = item.getLong("deadlineAt"), startedElapsedMs = item.optLong("startedElapsedMs", 0),
                    deadlineElapsedMs = item.optLong("deadlineElapsedMs", 0), completedAt = item.optLong("completedAt", 0),
                    backgroundCount = item.optInt("backgroundCount", 0), totalBackgroundDurationMs = item.optLong("totalBackgroundDurationMs", 0),
                    violationCount = item.optInt("violationCount", 0), integrityStatus = item.optString("integrityStatus", "COMPLETED").take(40),
                    autoSubmitReason = item.optString("autoSubmitReason").take(100), strictMode = item.optBoolean("strictMode", true),
                    randomSeed = item.optLong("randomSeed", 0), currentQuestion = item.optInt("currentQuestion", 0), lastBackgroundAt = 0
                ))
            }
            for (index in 0 until proctoringJson.length()) {
                val item = proctoringJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                val sessionId = item.getString("sessionId")
                if (dao.getIntegrity(sessionId) == null) continue
                dao.insertProctoringEvent(ProctoringEventEntity(
                    sessionId = sessionId, participantId = participantId, assessmentType = item.getString("assessmentType").take(30),
                    eventType = item.getString("eventType").take(60), questionIndex = item.optInt("questionIndex", -1),
                    occurredAt = item.optLong("occurredAt", System.currentTimeMillis()), durationMs = item.optLong("durationMs", 0),
                    details = item.optString("details").take(2_000)
                ))
            }
            for (index in 0 until timingJson.length()) {
                val item = timingJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                val sessionId = item.getString("sessionId")
                if (dao.getIntegrity(sessionId) == null) continue
                dao.upsertQuestionTiming(QuestionTimingEntity(
                    sessionId = sessionId, participantId = participantId, assessmentType = item.getString("assessmentType").take(30),
                    questionIndex = item.getInt("questionIndex"), openedAt = item.getLong("openedAt"),
                    lastOpenedAt = item.optLong("lastOpenedAt", item.getLong("openedAt")), firstAnsweredAt = item.optLong("firstAnsweredAt", 0),
                    lastAnsweredAt = item.optLong("lastAnsweredAt", 0), totalDurationMs = item.optLong("totalDurationMs", 0),
                    answerChanges = item.optInt("answerChanges", 0), backgroundCount = item.optInt("backgroundCount", 0),
                    answered = item.optBoolean("answered", false)
                ))
            }
            for (index in 0 until fitJson.length()) {
                val item = fitJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                val roleId = roleIdMap[item.getLong("roleTemplateId")] ?: continue
                dao.insertOperationalFit(OperationalFitResultEntity(
                    participantId = participantId, roleTemplateId = roleId, score = item.optInt("score", 0).coerceIn(0, 100),
                    status = item.optString("status").take(100), rationale = item.optString("rationale").take(5_000),
                    metricBreakdown = item.optString("metricBreakdown").take(10_000), createdAt = item.optLong("createdAt", System.currentTimeMillis())
                ))
            }
            for (index in 0 until compensationJson.length()) {
                val item = compensationJson.getJSONObject(index)
                val roleId = roleIdMap[item.getLong("roleTemplateId")] ?: continue
                dao.upsertCompensationScenario(CompensationScenarioEntity(
                    roleTemplateId = roleId, name = item.getString("name").take(150),
                    fixedPercent = item.optInt("fixedPercent", 0), individualVariablePercent = item.optInt("individualVariablePercent", 0),
                    teamVariablePercent = item.optInt("teamVariablePercent", 0), qualityGatePercent = item.optInt("qualityGatePercent", 0),
                    safetyGatePercent = item.optInt("safetyGatePercent", 0), profitSharePercent = item.optInt("profitSharePercent", 0),
                    notes = item.optString("notes").take(3_000), createdAt = item.optLong("createdAt", System.currentTimeMillis())
                ))
            }
            for (index in 0 until performanceJson.length()) {
                val item = performanceJson.getJSONObject(index)
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                val roleId = roleIdMap[item.getLong("roleTemplateId")] ?: continue
                dao.upsertEmployeePerformance(EmployeePerformanceEntity(
                    participantId = participantId, roleTemplateId = roleId, periodLabel = item.getString("periodLabel").take(100),
                    kpiScore = item.optInt("kpiScore", 0).coerceIn(0, 100), qualityScore = item.optInt("qualityScore", 0).coerceIn(0, 100),
                    safetyScore = item.optInt("safetyScore", 0).coerceIn(0, 100), notes = item.optString("notes").take(3_000),
                    recordedAt = item.optLong("recordedAt", System.currentTimeMillis())
                ))
            }
            for (index in 0 until calibrationJson.length()) {
                val item = calibrationJson.getJSONObject(index)
                val roleId = roleIdMap[item.getLong("roleTemplateId")] ?: continue
                dao.insertModelCalibration(ModelCalibrationEntity(
                    roleTemplateId = roleId, sampleSize = item.optInt("sampleSize", 0),
                    correlationSummary = item.optString("correlationSummary").take(5_000),
                    recommendation = item.optString("recommendation").take(5_000),
                    calculatedAt = item.optLong("calculatedAt", System.currentTimeMillis())
                ))
            }
        }

        audit(actor, role, "RESTORE", "BACKUP", details =
            "${participants.size} peserta, ${restoredResults.size} hasil, ${integrityJson.length()} sesi integritas, ${roleIdMap.size} template posisi")
    }


    suspend fun startAssessmentSession(
        participantId: Long,
        assessmentType: String,
        durationSeconds: Int,
        strictMode: Boolean,
        preferredSessionId: String = ""
    ): AssessmentIntegrityEntity = db.withTransaction {
        if (preferredSessionId.isNotBlank()) {
            val existing = dao.getIntegrity(preferredSessionId)
            if (existing != null && existing.completedAt == 0L) return@withTransaction existing
        }
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val session = AssessmentIntegrityEntity(
            sessionId = UUID.randomUUID().toString(),
            participantId = participantId,
            assessmentType = assessmentType,
            startedAt = now,
            deadlineAt = now + durationSeconds.coerceAtLeast(30) * 1_000L,
            startedElapsedMs = elapsed,
            deadlineElapsedMs = elapsed + durationSeconds.coerceAtLeast(30) * 1_000L,
            strictMode = strictMode,
            randomSeed = System.nanoTime()
        )
        dao.upsertIntegrity(session)
        AssessmentType.fromStored(assessmentType)?.let { type ->
            dao.upsertCustomSession(
                CustomAssessmentSessionEntity(
                    sessionId = session.sessionId,
                    participantId = participantId,
                    assessmentId = type.assessmentId,
                    instrumentVersion = type.instrumentVersion,
                    scoringVersion = type.scoringVersion,
                    status = "IN_PROGRESS",
                    startedAt = now
                )
            )
        }
        dao.insertProctoringEvent(
            ProctoringEventEntity(
                sessionId = session.sessionId,
                participantId = participantId,
                assessmentType = assessmentType,
                eventType = "SESSION_STARTED",
                details = "strictMode=$strictMode;durationSeconds=$durationSeconds"
            )
        )
        audit(actor = "Assessment Engine", role = "SYSTEM", action = "START", type = "ASSESSMENT_SESSION", id = session.sessionId, details = "$assessmentType participant=$participantId")
        session
    }

    suspend fun getIntegrity(sessionId: String): AssessmentIntegrityEntity? = dao.getIntegrity(sessionId)

    suspend fun getCustomResponsesForSession(sessionId: String): List<CustomAssessmentResponseEntity> =
        dao.getCustomResponsesForSession(sessionId)

    suspend fun recordQuestionOpened(sessionId: String, questionIndex: Int) = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val existing = dao.getQuestionTiming(sessionId, questionIndex)
        dao.upsertQuestionTiming(
            existing?.copy(lastOpenedAt = now) ?: QuestionTimingEntity(
                sessionId = sessionId,
                participantId = session.participantId,
                assessmentType = session.assessmentType,
                questionIndex = questionIndex,
                openedAt = now,
                lastOpenedAt = now
            )
        )
        dao.upsertIntegrity(session.copy(currentQuestion = questionIndex))
    }

    suspend fun recordQuestionClosed(sessionId: String, questionIndex: Int) = db.withTransaction {
        val item = dao.getQuestionTiming(sessionId, questionIndex) ?: return@withTransaction
        if (item.lastOpenedAt <= 0L) return@withTransaction
        val now = System.currentTimeMillis()
        val duration = (now - item.lastOpenedAt).coerceAtLeast(0L)
        dao.upsertQuestionTiming(item.copy(totalDurationMs = item.totalDurationMs + duration, lastOpenedAt = 0L))
    }

    suspend fun recordQuestionAnswered(sessionId: String, questionIndex: Int) = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val existing = dao.getQuestionTiming(sessionId, questionIndex)
        val base = existing ?: QuestionTimingEntity(
            sessionId = sessionId,
            participantId = session.participantId,
            assessmentType = session.assessmentType,
            questionIndex = questionIndex,
            openedAt = now,
            lastOpenedAt = now
        )
        dao.upsertQuestionTiming(
            base.copy(
                firstAnsweredAt = if (base.firstAnsweredAt == 0L) now else base.firstAnsweredAt,
                lastAnsweredAt = now,
                answerChanges = if (base.answered) base.answerChanges + 1 else base.answerChanges,
                answered = true
            )
        )
    }

    suspend fun recordCustomResponse(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        numericValue: Double?,
        status: String = "ANSWERED"
    ) = db.withTransaction {
        val integrity = dao.getIntegrity(sessionId) ?: return@withTransaction
        val type = AssessmentType.fromStored(integrity.assessmentType) ?: return@withTransaction
        val timing = dao.getQuestionTiming(sessionId, integrity.currentQuestion)
        dao.upsertCustomResponse(
            CustomAssessmentResponseEntity(
                sessionId = sessionId,
                participantId = integrity.participantId,
                assessmentId = type.assessmentId,
                questionId = questionId,
                selectedOption = selectedOption,
                numericValue = numericValue,
                answeredAt = System.currentTimeMillis(),
                responseTimeMs = timing?.totalDurationMs ?: 0L,
                status = status
            )
        )
    }

    suspend fun recordBackgroundStart(sessionId: String, questionIndex: Int) = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction
        if (session.completedAt > 0L || session.lastBackgroundAt > 0L) return@withTransaction
        val now = System.currentTimeMillis()
        dao.upsertIntegrity(session.copy(lastBackgroundAt = now, currentQuestion = questionIndex))
        val timing = dao.getQuestionTiming(sessionId, questionIndex)
        if (timing != null) dao.upsertQuestionTiming(timing.copy(backgroundCount = timing.backgroundCount + 1))
        dao.insertProctoringEvent(
            ProctoringEventEntity(
                sessionId = sessionId,
                participantId = session.participantId,
                assessmentType = session.assessmentType,
                eventType = "APP_BACKGROUND",
                questionIndex = questionIndex,
                occurredAt = now,
                details = "Aplikasi meninggalkan foreground"
            )
        )
    }

    suspend fun recordBackgroundReturn(
        sessionId: String,
        questionIndex: Int,
        penaltySeconds: Int,
        maxViolations: Int
    ): AssessmentIntegrityEntity? = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction null
        if (session.completedAt > 0L || session.lastBackgroundAt <= 0L) return@withTransaction session
        val now = System.currentTimeMillis()
        val duration = (now - session.lastBackgroundAt).coerceAtLeast(0L)
        val violations = session.violationCount + 1
        val penaltyMs = penaltySeconds.coerceAtLeast(0) * 1_000L
        val updated = session.copy(
            backgroundCount = session.backgroundCount + 1,
            totalBackgroundDurationMs = session.totalBackgroundDurationMs + duration,
            violationCount = violations,
            deadlineAt = (session.deadlineAt - penaltyMs).coerceAtLeast(now),
            deadlineElapsedMs = (session.deadlineElapsedMs - penaltyMs).coerceAtLeast(SystemClock.elapsedRealtime()),
            integrityStatus = if (violations >= maxViolations.coerceAtLeast(1)) "INVALID" else "REVIEW",
            currentQuestion = questionIndex,
            lastBackgroundAt = 0L
        )
        dao.upsertIntegrity(updated)
        dao.insertProctoringEvent(
            ProctoringEventEntity(
                sessionId = sessionId,
                participantId = session.participantId,
                assessmentType = session.assessmentType,
                eventType = "APP_RETURNED",
                questionIndex = questionIndex,
                occurredAt = now,
                durationMs = duration,
                details = "violation=$violations;penaltySeconds=$penaltySeconds"
            )
        )
        updated
    }

    suspend fun recordBlockedAction(
        sessionId: String,
        questionIndex: Int,
        action: String,
        countAsViolation: Boolean,
        maxViolations: Int
    ): AssessmentIntegrityEntity? = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction null
        if (session.completedAt > 0L) return@withTransaction session
        val violations = session.violationCount + if (countAsViolation) 1 else 0
        val updated = session.copy(
            violationCount = violations,
            integrityStatus = IntegrityPolicy.status(violations, maxViolations, completed = false)
        )
        dao.upsertIntegrity(updated)
        dao.insertProctoringEvent(
            ProctoringEventEntity(
                sessionId = sessionId,
                participantId = session.participantId,
                assessmentType = session.assessmentType,
                eventType = action,
                questionIndex = questionIndex,
                details = "Tindakan diblokir oleh mode ujian"
            )
        )
        updated
    }

    suspend fun completeAssessmentSession(
        sessionId: String,
        reason: String,
        maxViolations: Int
    ): AssessmentIntegrityEntity? = db.withTransaction {
        val session = dao.getIntegrity(sessionId) ?: return@withTransaction null
        if (session.completedAt > 0L) return@withTransaction session
        val status = IntegrityPolicy.status(session.violationCount, maxViolations, completed = true)
        val completed = session.copy(
            completedAt = System.currentTimeMillis(),
            integrityStatus = status,
            autoSubmitReason = reason,
            lastBackgroundAt = 0L
        )
        dao.upsertIntegrity(completed)
        dao.getCustomSession(sessionId)?.let { custom ->
            val questionCount = AssessmentType.fromStored(session.assessmentType)?.questionCount ?: 1
            val completionRate = dao.countAnsweredCustomResponses(sessionId).toDouble() / questionCount.coerceAtLeast(1)
            dao.upsertCustomSession(
                custom.copy(
                    status = if (status == "INVALID") "INVALID" else "COMPLETED",
                    completedAt = completed.completedAt,
                    completionRate = completionRate.coerceIn(0.0, 1.0),
                    qualityStatus = status
                )
            )
        }
        dao.insertProctoringEvent(
            ProctoringEventEntity(
                sessionId = sessionId,
                participantId = session.participantId,
                assessmentType = session.assessmentType,
                eventType = "SESSION_COMPLETED",
                questionIndex = session.currentQuestion,
                details = "reason=$reason;status=$status;violations=${session.violationCount}"
            )
        )
        audit("Assessment Engine", "SYSTEM", "COMPLETE", "ASSESSMENT_SESSION", sessionId, "status=$status;reason=$reason")
        completed
    }

    suspend fun ensureDefaultOperationalTemplates() = db.withTransaction {
        if (dao.roleTemplateCount() > 0) return@withTransaction
        data class Seed(val role: RoleTemplateEntity, val kpis: List<KpiDefinitionEntity>, val comp: CompensationScenarioEntity)
        val seeds = listOf(
            Triple(
                RoleTemplateEntity(name = "Sales & Business Development", description = "Peran target, relasi, negosiasi, dan disiplin pipeline.", preferredBehavior = "H/R"),
                listOf(
                    Triple("Orientasi hasil", "WBS4_H", 20), Triple("Komunikasi relasional", "WBS4_R", 15),
                    Triple("Penalaran", "REASONING", 25), Triple("Kecepatan administrasi", "SPEED", 10), Triple("Akurasi pelaporan", "ACCURACY", 30)
                ),
                intArrayOf(60, 25, 5, 5, 0, 5)
            ),
            Triple(
                RoleTemplateEntity(name = "Administrasi & Data Entry", description = "Peran yang menuntut ketelitian, konsistensi, dan produktivitas dokumen.", preferredBehavior = "K/S"),
                listOf(
                    Triple("Ketelitian prosedur", "WBS4_K", 15), Triple("Konsistensi kerja", "WBS4_S", 10),
                    Triple("Penalaran", "REASONING", 20), Triple("Kecepatan kerja", "SPEED", 25), Triple("Akurasi input", "ACCURACY", 30)
                ),
                intArrayOf(80, 5, 5, 7, 0, 3)
            ),
            Triple(
                RoleTemplateEntity(name = "Warehouse & Logistics", description = "Peran operasi yang menuntut akurasi, disiplin, keselamatan, dan throughput.", preferredBehavior = "K/S/H"),
                listOf(
                    Triple("Kepatuhan standar", "WBS4_K", 20), Triple("Stabilitas eksekusi", "WBS4_S", 15),
                    Triple("Dorongan hasil", "WBS4_H", 10), Triple("Penalaran", "REASONING", 35), Triple("Akurasi", "ACCURACY", 20)
                ),
                intArrayOf(75, 5, 10, 5, 5, 0)
            ),
            Triple(
                RoleTemplateEntity(name = "Customer Service", description = "Peran layanan yang menyeimbangkan empati, resolusi, dan ketepatan pencatatan.", preferredBehavior = "R/S/K"),
                listOf(
                    Triple("Komunikasi", "WBS4_R", 20), Triple("Kesabaran", "WBS4_S", 15),
                    Triple("Ketelitian", "WBS4_K", 15), Triple("Penalaran", "REASONING", 20), Triple("Akurasi dokumentasi", "ACCURACY", 30)
                ),
                intArrayOf(75, 5, 10, 7, 0, 3)
            ),
            Triple(
                RoleTemplateEntity(name = "Supervisor Operasional", description = "Peran kepemimpinan lini dengan fokus target, kualitas, disiplin, dan tindak lanjut.", preferredBehavior = "H/K/S"),
                listOf(
                    Triple("Ketegasan", "WBS4_H", 20), Triple("Pengendalian mutu", "WBS4_K", 20),
                    Triple("Stabilitas tim", "WBS4_S", 10), Triple("Penalaran", "REASONING", 40), Triple("Akurasi", "ACCURACY", 10)
                ),
                intArrayOf(70, 10, 10, 5, 5, 0)
            )
        )
        seeds.forEach { (role, metrics, comp) ->
            val roleId = dao.upsertRoleTemplate(role)
            metrics.forEach { (name, key, weight) ->
                dao.upsertKpiDefinition(KpiDefinitionEntity(roleTemplateId = roleId, name = name, metricKey = key, weight = weight, description = "Bobot dapat disesuaikan oleh Admin."))
            }
            dao.upsertCompensationScenario(
                CompensationScenarioEntity(
                    roleTemplateId = roleId,
                    name = "Skema Awal ${role.name}",
                    fixedPercent = comp[0], individualVariablePercent = comp[1], teamVariablePercent = comp[2],
                    qualityGatePercent = comp[3], safetyGatePercent = comp[4], profitSharePercent = comp[5],
                    notes = "Skenario desain organisasi. Validasi dengan kebijakan perusahaan, hukum ketenagakerjaan, margin, dan kendali nyata pemegang jabatan."
                )
            )
        }
        audit("System", "SYSTEM", "SEED", "OPERATIONAL_TEMPLATES", details = "5 template peran dibuat")
    }

    suspend fun upsertRoleTemplate(item: RoleTemplateEntity, actor: String, role: String): Long {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat mengubah template posisi." }
        require(item.name.isNotBlank()) { "Nama posisi wajib diisi." }
        val id = dao.upsertRoleTemplate(item.copy(name = item.name.trim().take(150), description = item.description.trim().take(1_500)))
        audit(actor, role, if (item.id == 0L) "CREATE" else "UPDATE", "ROLE_TEMPLATE", (if (item.id == 0L) id else item.id).toString(), item.name)
        return id
    }

    suspend fun upsertKpi(item: KpiDefinitionEntity, actor: String, role: String): Long {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat mengubah bobot KPI." }
        val id = dao.upsertKpiDefinition(item.copy(weight = item.weight.coerceIn(0, 100), name = item.name.trim().take(150)))
        audit(actor, role, "UPDATE", "KPI_DEFINITION", id.toString(), "${item.name}=${item.weight}%")
        return id
    }

    suspend fun calculateOperationalFit(participantId: Long, roleTemplateId: Long, actor: String, role: String): OperationalFitResultEntity {
        require(role != UserRole.CANDIDATE.name) { "Kandidat tidak dapat menghitung Operational Fit." }
        val participant = dao.getParticipant(participantId) ?: error("Peserta tidak ditemukan.")
        val roleTemplate = dao.getRoleTemplate(roleTemplateId) ?: error("Template posisi tidak ditemukan.")
        val kpis = dao.getKpisForRole(roleTemplateId)
        require(kpis.isNotEmpty()) { "Template posisi belum memiliki bobot metrik." }
        val latest = dao.getResultsForParticipant(participantId)
            .groupBy { it.type }
            .mapValues { it.value.maxByOrNull(AssessmentResultEntity::completedAt) }

        fun dimensions(type: String): Map<String, Double> {
            val details = latest[type]?.details.orEmpty()
            val section = details.substringAfter("Dimensi:", "").substringBefore(". Versi").substringBefore(". Data")
            return section.split(';').mapNotNull { token ->
                val parts = token.trim().split('=', limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim().replace(',', '.').toDoubleOrNull() else null
            }.filter { it.second != null }.associate { it.first to it.second!! }
        }

        val wp16 = dimensions("WP16")
        val wbs4 = dimensions("WBS4")
        val speed = dimensions("SPEED_ACCURACY")
        val reasoning = latest["REASONING"]?.score?.coerceIn(0.0, 100.0)
        val speedNormalized = speed["Kecepatan Benar"]?.let { (it / 6.0 * 100.0).coerceIn(0.0, 100.0) }

        fun metric(key: String): Double? = when {
            key == "REASONING" -> reasoning
            key == "SPEED" -> speedNormalized
            key == "ACCURACY" -> speed["Akurasi"]
            key == "CONSISTENCY" -> speed["Konsistensi"]
            key.startsWith("WBS4_") -> wbs4[key.removePrefix("WBS4_")]
            key.startsWith("WP16_") -> wp16[key.removePrefix("WP16_")]
            else -> null
        }
        var weighted = 0.0
        var usedWeight = 0
        val breakdown = mutableListOf<String>()
        kpis.forEach { kpi ->
            val score = metric(kpi.metricKey)
            if (score != null) {
                weighted += score * kpi.weight
                usedWeight += kpi.weight
                breakdown += "${kpi.name}=${score.roundToInt()} (bobot ${kpi.weight}%)"
            } else {
                breakdown += "${kpi.name}=belum tersedia"
            }
        }
        val finalScore = if (usedWeight == 0) 0 else (weighted / usedWeight).roundToInt().coerceIn(0, 100)
        val status = when {
            usedWeight < 60 -> "DATA BELUM LENGKAP"
            finalScore >= 80 -> "KESELARASAN KUAT"
            finalScore >= 65 -> "KESELARASAN CUKUP"
            else -> "PERLU VALIDASI LANJUTAN"
        }
        val rationale = buildString {
            append("Indikator untuk ${roleTemplate.name}. ")
            append("Profil preferensi: ${latest["WP16"]?.summary ?: "belum tersedia"}; profil perilaku: ${latest["WBS4"]?.summary ?: "belum tersedia"}. ")
            append("Dimensi preferensi dan perilaku digunakan sebagai konteks kerja, bukan auto-reject atau ranking universal. ")
            append("Validasi melalui wawancara, simulasi kerja, referensi, dan KPI aktual setelah onboarding.")
        }
        val result = OperationalFitResultEntity(
            participantId = participantId,
            roleTemplateId = roleTemplateId,
            score = finalScore,
            status = status,
            rationale = rationale,
            metricBreakdown = breakdown.joinToString("; ")
        )
        dao.insertOperationalFit(result)
        audit(actor, role, "CALCULATE", "OPERATIONAL_FIT", participantId.toString(), "${participant.name} -> ${roleTemplate.name}: $finalScore")
        return result
    }

    suspend fun saveCompensationScenario(item: CompensationScenarioEntity, actor: String, role: String): Long {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat menyimpan skenario kompensasi." }
        require(item.totalPercent() == 100) { "Total komponen kompensasi harus 100%." }
        val id = dao.upsertCompensationScenario(item)
        audit(actor, role, "UPSERT", "COMPENSATION_SCENARIO", id.toString(), "${item.name}; total=100%")
        return id
    }

    suspend fun saveEmployeePerformance(item: EmployeePerformanceEntity, actor: String, role: String): Long {
        require(role != UserRole.CANDIDATE.name) { "Kandidat tidak dapat memasukkan KPI aktual." }
        val id = dao.upsertEmployeePerformance(item.copy(kpiScore = item.kpiScore.coerceIn(0, 100), qualityScore = item.qualityScore.coerceIn(0, 100), safetyScore = item.safetyScore.coerceIn(0, 100)))
        audit(actor, role, "UPSERT", "EMPLOYEE_PERFORMANCE", id.toString(), "period=${item.periodLabel};kpi=${item.kpiScore}")
        return id
    }

    suspend fun calibrateRole(roleTemplateId: Long, actor: String, role: String): ModelCalibrationEntity {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat menjalankan kalibrasi." }
        val performance = dao.getPerformanceForRole(roleTemplateId)
        val fits = dao.getOperationalFitForRole(roleTemplateId).groupBy { it.participantId }.mapValues { it.value.maxByOrNull(OperationalFitResultEntity::createdAt) }
        val pairs = performance.mapNotNull { perf ->
            val fit = fits[perf.participantId] ?: return@mapNotNull null
            fit.score.toDouble() to ((perf.kpiScore + perf.qualityScore + perf.safetyScore) / 3.0)
        }
        val result = if (pairs.size < 5) {
            ModelCalibrationEntity(
                roleTemplateId = roleTemplateId,
                sampleSize = pairs.size,
                correlationSummary = "Belum dihitung",
                recommendation = "Minimal 5 pasangan data asesmen dan KPI aktual diperlukan. Jangan menyimpulkan korelasi dari sampel kecil."
            )
        } else {
            val xs = pairs.map { it.first }; val ys = pairs.map { it.second }
            val mx = xs.average(); val my = ys.average()
            val numerator = pairs.sumOf { (x, y) -> (x - mx) * (y - my) }
            val denom = sqrt(xs.sumOf { (it - mx) * (it - mx) } * ys.sumOf { (it - my) * (it - my) })
            val r = if (denom == 0.0) 0.0 else numerator / denom
            ModelCalibrationEntity(
                roleTemplateId = roleTemplateId,
                sampleSize = pairs.size,
                correlationSummary = "Korelasi internal r=${"%.2f".format(r)}",
                recommendation = when {
                    r >= 0.6 -> "Hubungan awal terlihat kuat. Tetap audit bias, konsistensi KPI, dan validasi lintas periode."
                    r >= 0.3 -> "Hubungan awal moderat. Tinjau ulang bobot dan tambah sampel."
                    else -> "Hubungan awal lemah. Jangan gunakan skor sebagai prediktor; revisi definisi KPI dan bobot."
                }
            )
        }
        dao.insertModelCalibration(result)
        audit(actor, role, "CALIBRATE", "OPERATIONAL_MODEL", roleTemplateId.toString(), "sample=${pairs.size};${result.correlationSummary}")
        return result
    }

}
