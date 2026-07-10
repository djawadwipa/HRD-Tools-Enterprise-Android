package id.djawa.hrdtools.data

import androidx.room.withTransaction
import id.djawa.hrdtools.security.SecurityHasher
import id.djawa.hrdtools.util.CsvParticipants
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class HrdRepository(private val db: HrdDatabase) {
    private val dao = db.dao()

    fun observeParticipants(): Flow<List<ParticipantEntity>> = dao.observeParticipants()
    fun observeResults(): Flow<List<AssessmentResultEntity>> = dao.observeResults()
    fun observeUsers(): Flow<List<LocalUserEntity>> = dao.observeUsers()
    fun observePackages(): Flow<List<AssessmentPackageEntity>> = dao.observePackages()
    fun observeAssignments(): Flow<List<PackageAssignmentEntity>> = dao.observeAssignments()
    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    private suspend fun audit(actor: String, role: String, action: String, type: String, id: String = "", details: String = "") {
        dao.insertAudit(AuditLogEntity(actor = actor, role = role, action = action, entityType = type, entityId = id, details = details.take(1_000)))
    }

    suspend fun upsertParticipant(participant: ParticipantEntity, actor: String, role: String): Long {
        val id = dao.upsertParticipant(participant)
        audit(actor, role, if (participant.id == 0L) "CREATE" else "UPDATE", "PARTICIPANT", (if (participant.id == 0L) id else participant.id).toString(), participant.name)
        return id
    }

    suspend fun deleteParticipant(participant: ParticipantEntity, actor: String, role: String) {
        dao.deleteParticipant(participant)
        audit(actor, role, "DELETE", "PARTICIPANT", participant.id.toString(), participant.name)
    }

    suspend fun insertResult(result: AssessmentResultEntity, actor: String, role: String): Long = db.withTransaction {
        val id = dao.insertResult(result)
        val completedTypes = dao.getResultsForParticipant(result.participantId).map { it.type }.toSet()
        dao.getAssignmentsForParticipant(result.participantId).forEach { assignment ->
            val item = dao.getPackage(assignment.packageId) ?: return@forEach
            if (item.moduleList().all(completedTypes::contains) && assignment.status != "COMPLETED") {
                dao.updateAssignment(assignment.copy(status = "COMPLETED", completedAt = System.currentTimeMillis()))
                audit(actor, role, "COMPLETE", "PACKAGE", item.id.toString(), "${item.name} selesai")
            }
        }
        audit(actor, role, "COMPLETE", "ASSESSMENT", id.toString(), "${result.type}: ${result.summary}")
        id
    }

    suspend fun deleteResult(result: AssessmentResultEntity, actor: String, role: String) {
        dao.deleteResult(result)
        audit(actor, role, "DELETE", "ASSESSMENT", result.id.toString(), result.type)
    }

    suspend fun createInitialAdmin(displayName: String, username: String, pin: String): Long {
        require(SecurityHasher.validatePin(pin) == null) { SecurityHasher.validatePin(pin) ?: "PIN tidak valid." }
        require(username.matches(Regex("[A-Za-z0-9._-]{3,30}"))) { "Username harus 3–30 karakter dan hanya memakai huruf, angka, titik, garis bawah, atau tanda minus." }
        require(dao.findUser(username.lowercase()) == null) { "Username sudah digunakan." }
        val salt = SecurityHasher.newSalt()
        val id = dao.insertUser(LocalUserEntity(displayName = displayName.trim().take(100), username = username.lowercase(), role = UserRole.ADMIN.name, pinHash = SecurityHasher.hashPin(pin, salt), pinSalt = salt))
        audit(displayName, UserRole.ADMIN.name, "INITIALIZE", "ENTERPRISE", id.toString(), "Administrator pertama dibuat")
        return id
    }

    suspend fun createUser(displayName: String, username: String, role: UserRole, pin: String, actor: String, actorRole: String): Long {
        require(actorRole == UserRole.ADMIN.name) { "Hanya Admin yang dapat membuat pengguna." }
        require(SecurityHasher.validatePin(pin) == null) { SecurityHasher.validatePin(pin) ?: "PIN tidak valid." }
        require(username.matches(Regex("[A-Za-z0-9._-]{3,30}"))) { "Username tidak valid." }
        require(dao.findUser(username.lowercase()) == null) { "Username sudah digunakan." }
        val salt = SecurityHasher.newSalt()
        val id = dao.insertUser(LocalUserEntity(displayName = displayName.trim().take(100), username = username.lowercase(), role = role.name, pinHash = SecurityHasher.hashPin(pin, salt), pinSalt = salt))
        audit(actor, actorRole, "CREATE", "USER", id.toString(), "$displayName • ${role.name}")
        return id
    }

    sealed interface LoginResult {
        data class Success(val user: LocalUserEntity) : LoginResult
        data class Error(val message: String) : LoginResult
    }

    suspend fun login(username: String, pin: String): LoginResult = db.withTransaction {
        val user = dao.findUser(username.lowercase()) ?: return@withTransaction LoginResult.Error("Username atau PIN salah.")
        if (!user.active) return@withTransaction LoginResult.Error("Akun dinonaktifkan oleh administrator.")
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
            return@withTransaction LoginResult.Error(if (lockUntil > 0L) "Terlalu banyak percobaan. Akun dikunci selama 30 detik." else "Username atau PIN salah.")
        }
        val updated = user.copy(failedAttempts = 0, lockedUntil = 0L, lastLoginAt = now)
        dao.updateUser(updated)
        audit(updated.displayName, updated.role, "LOGIN", "SESSION", updated.id.toString(), "Login berhasil")
        LoginResult.Success(updated)
    }

    suspend fun getUser(id: Long): LocalUserEntity? = dao.getUser(id)

    suspend fun toggleUser(user: LocalUserEntity, actor: String, actorRole: String) {
        require(actorRole == UserRole.ADMIN.name) { "Hanya Admin yang dapat mengubah akun." }
        require(user.role != UserRole.ADMIN.name || user.active.not()) { "Administrator utama tidak boleh dinonaktifkan dari layar ini." }
        dao.updateUser(user.copy(active = !user.active))
        audit(actor, actorRole, "UPDATE", "USER", user.id.toString(), "active=${!user.active}")
    }

    suspend fun changePin(userId: Long, oldPin: String, newPin: String, actor: String, role: String) {
        val user = dao.getUser(userId) ?: error("Akun tidak ditemukan.")
        require(SecurityHasher.verify(oldPin, user.pinSalt, user.pinHash)) { "PIN lama salah." }
        require(SecurityHasher.validatePin(newPin) == null) { SecurityHasher.validatePin(newPin) ?: "PIN baru tidak valid." }
        val salt = SecurityHasher.newSalt()
        dao.updateUser(user.copy(pinSalt = salt, pinHash = SecurityHasher.hashPin(newPin, salt)))
        audit(actor, role, "CHANGE_PIN", "USER", user.id.toString(), "PIN diperbarui")
    }

    suspend fun upsertPackage(item: AssessmentPackageEntity, actor: String, role: String): Long {
        require(role != UserRole.VIEWER.name) { "Viewer tidak dapat mengubah paket asesmen." }
        require(item.name.isNotBlank()) { "Nama paket wajib diisi." }
        require(item.moduleList().isNotEmpty()) { "Pilih minimal satu modul." }
        val id = dao.upsertPackage(item.copy(createdBy = if (item.id == 0L) actor else item.createdBy))
        audit(actor, role, if (item.id == 0L) "CREATE" else "UPDATE", "PACKAGE", (if (item.id == 0L) id else item.id).toString(), item.name)
        return id
    }

    suspend fun deletePackage(item: AssessmentPackageEntity, actor: String, role: String) {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat menghapus paket." }
        dao.deletePackage(item)
        audit(actor, role, "DELETE", "PACKAGE", item.id.toString(), item.name)
    }

    suspend fun assignPackage(packageId: Long, participantId: Long, dueAt: Long, actor: String, role: String): Long {
        require(role != UserRole.VIEWER.name) { "Viewer tidak dapat menugaskan asesmen." }
        val id = dao.insertAssignment(PackageAssignmentEntity(packageId = packageId, participantId = participantId, assignedBy = actor, dueAt = dueAt))
        audit(actor, role, "ASSIGN", "PACKAGE", packageId.toString(), "participant=$participantId")
        return id
    }

    suspend fun importParticipantsCsv(text: String, actor: String, role: String): CsvParticipants.ImportResult = db.withTransaction {
        require(role != UserRole.VIEWER.name) { "Viewer tidak dapat mengimpor peserta." }
        val parsed = CsvParticipants.parse(text)
        parsed.rows.forEach { incoming ->
            val existing = dao.findParticipantByCode(incoming.code)
            dao.upsertParticipant(if (existing == null) incoming else incoming.copy(id = existing.id, createdAt = existing.createdAt))
        }
        audit(actor, role, "IMPORT", "PARTICIPANT", details = "${parsed.rows.size} diterima, ${parsed.rejected} ditolak")
        parsed
    }

    suspend fun participantsCsv(): ByteArray = CsvParticipants.export(dao.getParticipants())

    suspend fun clearAll(actor: String, role: String) = db.withTransaction {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat menghapus seluruh data." }
        dao.deleteAssignments()
        dao.deletePackages()
        dao.deleteAllResults()
        dao.deleteAllParticipants()
        audit(actor, role, "PURGE", "DATABASE", details = "Peserta, hasil, paket, dan assignment dihapus")
    }

    suspend fun clearDemo(actor: String, role: String) = db.withTransaction {
        require(role != UserRole.VIEWER.name) { "Viewer tidak dapat mengubah data demo." }
        dao.deleteDemoResults()
        dao.deleteDemoParticipants()
        audit(actor, role, "DELETE", "DEMO_DATA", details = "Data demo dihapus")
    }

    suspend fun seedDemo(actor: String, role: String) = db.withTransaction {
        require(role != UserRole.VIEWER.name) { "Viewer tidak dapat membuat data demo." }
        dao.deleteDemoResults()
        dao.deleteDemoParticipants()
        val names = listOf("Alya Pratama", "Bima Saputra", "Citra Lestari", "Damar Wibowo", "Eka Maharani", "Farhan Akbar", "Gita Permata", "Hendra Wijaya", "Intan Sari", "Joko Santoso")
        val positions = listOf("Staff Administrasi", "HR Officer", "Warehouse Supervisor", "Customer Service")
        val ids = dao.insertParticipants(names.mapIndexed { index, name -> ParticipantEntity(code = "DEMO-${(index + 1).toString().padStart(3, '0')}", name = name, position = positions[index % positions.size], department = if (index % 2 == 0) "Operations" else "People", batch = "Batch ${(index % 3) + 1}", email = "demo${index + 1}@example.com", isDemo = true) })
        val mbti = listOf("INFJ", "ENTP", "ISTJ", "ESFP", "ENFJ", "INTP", "ISFJ", "ESTP", "INFP", "ENTJ")
        ids.forEachIndexed { index, id ->
            dao.insertResults(listOf(
                AssessmentResultEntity(participantId = id, type = "MBTI", score = 55.0 + index * 3, summary = mbti[index], details = "Profil ${mbti[index]} • Validasi melalui wawancara.", isDemo = true),
                AssessmentResultEntity(participantId = id, type = "DISC", score = 58.0 + index * 2, summary = listOf("D", "I", "S", "C", "DI", "SC")[index % 6], details = "Gaya perilaku utama untuk konteks kerja.", isDemo = true),
                AssessmentResultEntity(participantId = id, type = "IQ", score = (52 + index * 4).coerceAtMost(94).toDouble(), summary = "Skor Penalaran ${(52 + index * 4).coerceAtMost(94)}", details = "Estimasi nonklinis.", isDemo = true),
                AssessmentResultEntity(participantId = id, type = "TYPING", score = (28 + index * 4).toDouble(), summary = "${28 + index * 4} WPM", details = "Akurasi ${90 + index % 9}%.", isDemo = true)
            ))
        }
        if (dao.packageCount() == 0) {
            dao.upsertPackage(AssessmentPackageEntity(name = "Recruitment Dasar", description = "Paket screening awal", modules = "MBTI,DISC,IQ,TYPING", timeLimitMinutes = 60, minimumScore = 55, createdBy = actor))
            dao.upsertPackage(AssessmentPackageEntity(name = "Staff Administrasi", description = "Fokus penalaran dan typing", modules = "DISC,IQ,TYPING", timeLimitMinutes = 45, minimumScore = 60, createdBy = actor))
        }
        audit(actor, role, "CREATE", "DEMO_DATA", details = "10 peserta dan hasil asesmen dibuat")
    }

    suspend fun createBackupJson(actor: String, role: String): String {
        val participants = dao.getParticipants()
        val results = dao.getResults()
        val packages = dao.getPackages()
        val assignments = dao.getAssignments()

        val participantArray = JSONArray()
        participants.forEach { participant ->
            participantArray.put(
                JSONObject()
                    .put("id", participant.id)
                    .put("code", participant.code)
                    .put("name", participant.name)
                    .put("position", participant.position)
                    .put("department", participant.department)
                    .put("batch", participant.batch)
                    .put("email", participant.email)
                    .put("notes", participant.notes)
                    .put("isDemo", participant.isDemo)
                    .put("createdAt", participant.createdAt)
            )
        }

        val resultArray = JSONArray()
        results.forEach { result ->
            resultArray.put(
                JSONObject()
                    .put("participantId", result.participantId)
                    .put("type", result.type)
                    .put("score", result.score)
                    .put("summary", result.summary)
                    .put("details", result.details)
                    .put("completedAt", result.completedAt)
                    .put("isDemo", result.isDemo)
            )
        }

        val packageArray = JSONArray()
        packages.forEach { item ->
            packageArray.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("description", item.description)
                    .put("modules", item.modules)
                    .put("timeLimitMinutes", item.timeLimitMinutes)
                    .put("minimumScore", item.minimumScore)
                    .put("instructions", item.instructions)
                    .put("active", item.active)
                    .put("createdBy", item.createdBy)
                    .put("createdAt", item.createdAt)
            )
        }

        val assignmentArray = JSONArray()
        assignments.forEach { item ->
            assignmentArray.put(
                JSONObject()
                    .put("packageId", item.packageId)
                    .put("participantId", item.participantId)
                    .put("assignedBy", item.assignedBy)
                    .put("status", item.status)
                    .put("dueAt", item.dueAt)
                    .put("assignedAt", item.assignedAt)
                    .put("completedAt", item.completedAt)
            )
        }

        audit(
            actor,
            role,
            "EXPORT",
            "BACKUP",
            details = "${participants.size} peserta, ${results.size} hasil, ${packages.size} paket"
        )
        return JSONObject()
            .put("schemaVersion", 2)
            .put("app", "HRD Tools Enterprise")
            .put("developer", "Djawa Dwipa")
            .put("exportedAt", System.currentTimeMillis())
            .put("participants", participantArray)
            .put("results", resultArray)
            .put("packages", packageArray)
            .put("assignments", assignmentArray)
            .put("securityNote", "Akun pengguna, hash PIN, konfigurasi biometrik, dan audit log tidak diekspor.")
            .toString(2)
    }

    suspend fun restoreBackupJson(json: String, actor: String, role: String) = db.withTransaction {
        require(role == UserRole.ADMIN.name) { "Hanya Admin yang dapat melakukan restore." }
        require(json.length <= 5_000_000) { "File backup melebihi batas 5 MB." }
        val root = JSONObject(json)
        val schema = root.optInt("schemaVersion", -1)
        require(schema in 1..2) { "Versi backup tidak didukung." }
        val participantJson = root.getJSONArray("participants")
        val resultJson = root.getJSONArray("results")
        val packageJson = root.optJSONArray("packages") ?: JSONArray()
        val assignmentJson = root.optJSONArray("assignments") ?: JSONArray()
        require(participantJson.length() <= 10_000) { "Jumlah peserta terlalu besar." }
        require(resultJson.length() <= 100_000) { "Jumlah hasil terlalu besar." }
        require(packageJson.length() <= 1_000) { "Jumlah paket terlalu besar." }
        require(assignmentJson.length() <= 100_000) { "Jumlah assignment terlalu besar." }

        val oldParticipantIds = mutableListOf<Long>()
        val participants = buildList {
            for (index in 0 until participantJson.length()) {
                val item = participantJson.getJSONObject(index)
                oldParticipantIds.add(item.getLong("id"))
                add(
                    ParticipantEntity(
                        code = item.getString("code").take(50),
                        name = item.getString("name").take(150),
                        position = item.optString("position").take(150),
                        department = item.optString("department").take(150),
                        batch = item.optString("batch").take(100),
                        email = item.optString("email").take(200),
                        notes = item.optString("notes").take(2_000),
                        isDemo = item.optBoolean("isDemo", false),
                        createdAt = item.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        dao.deleteAssignments()
        if (schema >= 2) dao.deletePackages()
        dao.deleteAllResults()
        dao.deleteAllParticipants()

        val newParticipantIds = dao.insertParticipants(participants)
        val participantIdMap = oldParticipantIds.zip(newParticipantIds).toMap()

        val results = buildList {
            for (index in 0 until resultJson.length()) {
                val item = resultJson.getJSONObject(index)
                val newParticipantId = participantIdMap[item.getLong("participantId")] ?: continue
                add(
                    AssessmentResultEntity(
                        participantId = newParticipantId,
                        type = item.getString("type").take(30),
                        score = item.getDouble("score").coerceIn(0.0, 1000.0),
                        summary = item.getString("summary").take(500),
                        details = item.optString("details").take(5_000),
                        completedAt = item.optLong("completedAt", System.currentTimeMillis()),
                        isDemo = item.optBoolean("isDemo", false)
                    )
                )
            }
        }
        dao.insertResults(results)

        val packageIdMap = mutableMapOf<Long, Long>()
        if (schema >= 2) {
            for (index in 0 until packageJson.length()) {
                val item = packageJson.getJSONObject(index)
                val oldId = item.getLong("id")
                val newId = dao.upsertPackage(
                    AssessmentPackageEntity(
                        name = item.getString("name").take(150),
                        description = item.optString("description").take(1_000),
                        modules = item.getString("modules").take(100),
                        timeLimitMinutes = item.optInt("timeLimitMinutes", 60).coerceIn(5, 480),
                        minimumScore = item.optInt("minimumScore", 0).coerceIn(0, 100),
                        instructions = item.optString("instructions").take(2_000),
                        active = item.optBoolean("active", true),
                        createdBy = item.optString("createdBy", actor).take(100),
                        createdAt = item.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                packageIdMap[oldId] = newId
            }

            for (index in 0 until assignmentJson.length()) {
                val item = assignmentJson.getJSONObject(index)
                val packageId = packageIdMap[item.getLong("packageId")] ?: continue
                val participantId = participantIdMap[item.getLong("participantId")] ?: continue
                dao.insertAssignment(
                    PackageAssignmentEntity(
                        packageId = packageId,
                        participantId = participantId,
                        assignedBy = item.optString("assignedBy", actor).take(100),
                        status = item.optString("status", "ASSIGNED").take(30),
                        dueAt = item.optLong("dueAt", 0),
                        assignedAt = item.optLong("assignedAt", System.currentTimeMillis()),
                        completedAt = item.optLong("completedAt", 0)
                    )
                )
            }
        }

        audit(
            actor,
            role,
            "RESTORE",
            "BACKUP",
            details = "${participants.size} peserta, ${results.size} hasil, ${packageIdMap.size} paket"
        )
    }

}
