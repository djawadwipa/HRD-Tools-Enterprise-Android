package id.djawa.hrdtools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.djawa.hrdtools.data.*
import id.djawa.hrdtools.settings.SettingsRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HrdViewModel(
    private val repository: HrdRepository,
    val settings: SettingsRepository
) : ViewModel() {
    private val rawParticipants = repository.observeParticipants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawResults = repository.observeResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val allUsers = repository.observeUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawPackages = repository.observePackages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawAssignments = repository.observeAssignments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawAuditLogs = repository.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawIntegrityRecords = repository.observeIntegrityRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawProctoringEvents = repository.observeProctoringEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawRoleTemplates = repository.observeRoleTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawKpiDefinitions = repository.observeKpiDefinitions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawOperationalFitResults = repository.observeOperationalFitResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawCompensationScenarios = repository.observeCompensationScenarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawEmployeePerformance = repository.observeEmployeePerformance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val rawModelCalibrations = repository.observeModelCalibrations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sessionUserId = settings.sessionUserId.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    val currentUser: StateFlow<LocalUserEntity?> = combine(allUsers, sessionUserId) { all, id ->
        all.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val users = combine(allUsers, currentUser) { all, user ->
        when (user?.parsedRole) {
            UserRole.ADMIN -> all
            UserRole.COMPANY_HRD -> all.filter { it.companyId == user.companyId }
            UserRole.CANDIDATE -> all.filter { it.id == user.id }
            null -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val participants = combine(rawParticipants, currentUser) { all, user ->
        when (user?.parsedRole) {
            UserRole.ADMIN -> all
            UserRole.COMPANY_HRD -> all.filter { it.companyId == user.companyId }
            UserRole.CANDIDATE -> all.filter { it.id == user.participantId }
            null -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val assignments = combine(rawAssignments, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val packages = combine(rawPackages, rawAssignments, currentUser) { all, allAssignments, user ->
        when (user?.parsedRole) {
            UserRole.ADMIN -> all
            UserRole.COMPANY_HRD -> all.filter { it.companyId == user.companyId }
            UserRole.CANDIDATE -> {
                val packageIds = allAssignments.filter { it.participantId == user.participantId }.mapTo(hashSetOf()) { it.packageId }
                all.filter { it.id in packageIds && it.companyId == user.companyId }
            }
            null -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val results = combine(rawResults, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val auditLogs = combine(rawAuditLogs, currentUser) { all, user ->
        if (user?.parsedRole == UserRole.ADMIN) all else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val integrityRecords = combine(rawIntegrityRecords, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val proctoringEvents = combine(rawProctoringEvents, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val roleTemplates = combine(rawRoleTemplates, currentUser) { all, user ->
        if (user?.parsedRole == UserRole.CANDIDATE) emptyList() else all
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val kpiDefinitions = combine(rawKpiDefinitions, currentUser) { all, user ->
        if (user?.parsedRole == UserRole.CANDIDATE) emptyList() else all
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val operationalFitResults = combine(rawOperationalFitResults, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val compensationScenarios = combine(rawCompensationScenarios, currentUser) { all, user ->
        if (user?.parsedRole == UserRole.ADMIN) all else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val employeePerformance = combine(rawEmployeePerformance, participants) { all, scopedParticipants ->
        val ids = scopedParticipants.mapTo(hashSetOf()) { it.id }
        all.filter { it.participantId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val modelCalibrations = combine(rawModelCalibrations, currentUser) { all, user ->
        if (user?.parsedRole == UserRole.ADMIN) all else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { repository.ensureDefaultOperationalTemplates() }
    }

    private fun userOrThrow(): LocalUserEntity = currentUser.value ?: error("Sesi login tidak ditemukan.")
    private fun actor() = currentUser.value?.displayName ?: "System"
    private fun role() = currentUser.value?.role ?: UserRole.CANDIDATE.name
    private fun hasParticipantAccess(participantId: Long): Boolean = participants.value.any { it.id == participantId }

    fun setupAdmin(name: String, username: String, pin: String, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.createInitialAdmin(name, username, pin) }
            .onSuccess { id ->
                settings.setEnterpriseInitialized(true)
                settings.setSessionUser(id)
                onSuccess()
            }
            .onFailure { onError(it.message ?: "Setup administrator gagal.") }
    }

    fun loginStaff(username: String, pin: String, onError: (String) -> Unit) = viewModelScope.launch {
        when (val result = repository.login(username, pin, candidatePortal = false)) {
            is HrdRepository.LoginResult.Success -> settings.setSessionUser(result.user.id)
            is HrdRepository.LoginResult.Error -> onError(result.message)
        }
    }

    fun loginCandidate(accessCode: String, pin: String, onError: (String) -> Unit) = viewModelScope.launch {
        when (val result = repository.login(accessCode, pin, candidatePortal = true)) {
            is HrdRepository.LoginResult.Success -> settings.setSessionUser(result.user.id)
            is HrdRepository.LoginResult.Error -> onError(result.message)
        }
    }

    fun biometricLogin(userId: Long) = viewModelScope.launch {
        val user = repository.getUser(userId)
        if (user?.active == true && user.parsedRole != UserRole.CANDIDATE) settings.setSessionUser(userId)
    }

    fun logout() = viewModelScope.launch { settings.logout() }

    fun createUser(name: String, username: String, role: UserRole, pin: String, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.createUser(name, username, role, pin, userOrThrow()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Pengguna gagal dibuat.") }
    }

    fun createCandidateAccess(participantId: Long, accessCode: String, pin: String, onSuccess: (LocalUserEntity) -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.createCandidateAccess(participantId, accessCode, pin, userOrThrow()) }
            .onSuccess(onSuccess)
            .onFailure { onError(it.message ?: "Kode akses kandidat gagal dibuat.") }
    }

    fun toggleUser(user: LocalUserEntity, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.toggleUser(user, userOrThrow()) }
            .onFailure { onError(it.message ?: "Akun gagal diperbarui.") }
    }

    fun changePin(oldPin: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.changePin(sessionUserId.value, oldPin, newPin, userOrThrow()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "PIN gagal diubah.") }
    }

    fun saveParticipant(existing: ParticipantEntity?, name: String, position: String, batch: String) {
        if (name.isBlank() || currentUser.value?.parsedRole == UserRole.CANDIDATE) return
        viewModelScope.launch {
            runCatching {
                val user = userOrThrow()
                val participant = existing ?: ParticipantEntity(
                    code = "P-${System.currentTimeMillis().toString().takeLast(6)}",
                    name = name.trim(),
                    position = position.trim(),
                    companyId = user.companyId
                )
                repository.upsertParticipant(
                    participant.copy(name = name.trim(), position = position.trim(), batch = batch.trim()),
                    user
                )
            }
        }
    }

    fun deleteParticipant(participant: ParticipantEntity) = viewModelScope.launch {
        runCatching { repository.deleteParticipant(participant, userOrThrow()) }
    }

    fun deleteResult(result: AssessmentResultEntity) = viewModelScope.launch {
        runCatching { repository.deleteResult(result, userOrThrow()) }
    }

    fun saveResult(
        participantId: Long,
        type: String,
        score: Double,
        summary: String,
        details: String,
        instrumentVersion: String = "",
        scoringVersion: String = "",
        schemaVersion: String = "1",
        definitionChecksum: String = "",
        sessionId: String = "",
        isLegacy: Boolean = false,
        category: String = "",
        profileCode: String = "",
        resultStatus: String = "COMPLETED",
        qualityStatus: String = "OK",
        dimensionScores: Map<String, Double> = emptyMap()
    ) = viewModelScope.launch {
        runCatching {
            require(hasParticipantAccess(participantId)) { "Akses peserta ditolak." }
            repository.insertResult(
                AssessmentResultEntity(
                    participantId = participantId,
                    type = type,
                    score = score,
                    summary = summary,
                    details = details,
                    instrumentVersion = instrumentVersion,
                    scoringVersion = scoringVersion,
                    schemaVersion = schemaVersion,
                    definitionChecksum = definitionChecksum,
                    sessionId = sessionId,
                    isLegacy = isLegacy
                ),
                userOrThrow(),
                category = category,
                profileCode = profileCode,
                resultStatus = resultStatus,
                qualityStatus = qualityStatus,
                dimensionScores = dimensionScores
            )
        }
    }

    suspend fun prepareAssessmentSession(
        participantId: Long,
        type: String,
        durationSeconds: Int
    ): AssessmentIntegrityEntity {
        require(hasParticipantAccess(participantId)) { "Anda tidak memiliki akses ke asesmen peserta ini." }
        val active = settings.activeAssessmentSnapshot()
        val strict = settings.examStrictMode.first()
        val current = userOrThrow()
        val preferred = if (
            active?.userId == current.id &&
            active.participantId == participantId &&
            active.assessmentType == type
        ) active.sessionId else ""
        val session = repository.startAssessmentSession(
            participantId = participantId,
            assessmentType = type,
            durationSeconds = durationSeconds,
            strictMode = strict,
            preferredSessionId = preferred
        )
        settings.setActiveAssessment(
            sessionId = session.sessionId,
            assessmentType = type,
            participantId = participantId,
            userId = current.id,
            startedAt = session.startedAt,
            deadlineAt = session.deadlineAt
        )
        return session
    }

    suspend fun getCustomResponsesForSession(sessionId: String) =
        repository.getCustomResponsesForSession(sessionId)

    suspend fun recordQuestionOpened(sessionId: String, questionIndex: Int) =
        repository.recordQuestionOpened(sessionId, questionIndex)

    suspend fun recordQuestionClosed(sessionId: String, questionIndex: Int) =
        repository.recordQuestionClosed(sessionId, questionIndex)

    suspend fun recordQuestionAnswered(sessionId: String, questionIndex: Int) =
        repository.recordQuestionAnswered(sessionId, questionIndex)

    suspend fun recordCustomResponse(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        numericValue: Double?,
        status: String = "ANSWERED"
    ) = repository.recordCustomResponse(sessionId, questionId, selectedOption, numericValue, status)

    suspend fun recordBackgroundStart(sessionId: String, questionIndex: Int) =
        repository.recordBackgroundStart(sessionId, questionIndex)

    suspend fun recordBackgroundReturn(sessionId: String, questionIndex: Int): AssessmentIntegrityEntity? {
        val updated = repository.recordBackgroundReturn(
            sessionId = sessionId,
            questionIndex = questionIndex,
            penaltySeconds = settings.examPenaltySeconds.first(),
            maxViolations = settings.examMaxViolations.first()
        )
        if (updated != null) settings.updateActiveAssessmentDeadline(updated.deadlineAt)
        return updated
    }

    suspend fun recordBlockedAction(
        sessionId: String,
        questionIndex: Int,
        action: String,
        countAsViolation: Boolean = false
    ): AssessmentIntegrityEntity? = repository.recordBlockedAction(
        sessionId,
        questionIndex,
        action,
        countAsViolation,
        settings.examMaxViolations.first()
    )

    suspend fun completeAssessmentSession(sessionId: String, reason: String): AssessmentIntegrityEntity? {
        val completed = repository.completeAssessmentSession(
            sessionId,
            reason,
            settings.examMaxViolations.first()
        )
        settings.clearActiveAssessment()
        return completed
    }

    fun savePackage(existing: AssessmentPackageEntity?, name: String, description: String, modules: Set<String>, timeLimit: Int, minimumScore: Int, instructions: String, active: Boolean, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        val user = runCatching { userOrThrow() }.getOrElse { onError(it.message ?: "Sesi tidak ditemukan."); return@launch }
        val item = (existing ?: AssessmentPackageEntity(name = name, modules = modules.joinToString(","), companyId = user.companyId)).copy(
            name = name.trim(),
            description = description.trim(),
            modules = modules.joinToString(","),
            timeLimitMinutes = timeLimit.coerceIn(5, 480),
            minimumScore = minimumScore.coerceIn(0, 100),
            instructions = instructions.trim(),
            active = active
        )
        runCatching { repository.upsertPackage(item, user) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Paket gagal disimpan.") }
    }

    fun deletePackage(item: AssessmentPackageEntity, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.deletePackage(item, userOrThrow()) }
            .onFailure { onError(it.message ?: "Paket gagal dihapus.") }
    }

    fun assignPackage(packageId: Long, participantId: Long, dueAt: Long, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.assignPackage(packageId, participantId, dueAt, userOrThrow()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Paket gagal ditugaskan.") }
    }

    fun importParticipants(bytes: ByteArray, onResult: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.importParticipantsCsv(bytes.toString(Charsets.UTF_8), userOrThrow()) }
            .onSuccess { onResult("${it.rows.size} peserta diimpor; ${it.rejected} baris ditolak.") }
            .onFailure { onResult(it.message ?: "Impor CSV gagal.") }
    }

    fun exportParticipants(onReady: (ByteArray) -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.participantsCsv(userOrThrow()) }
            .onSuccess(onReady)
            .onFailure { onError(it.message ?: "Ekspor peserta gagal.") }
    }

    fun calculateOperationalFit(participantId: Long, roleTemplateId: Long, onResult: (OperationalFitResultEntity) -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        if (!hasParticipantAccess(participantId) || currentUser.value?.parsedRole == UserRole.CANDIDATE) {
            onError("Akses ditolak.")
            return@launch
        }
        runCatching { repository.calculateOperationalFit(participantId, roleTemplateId, actor(), role()) }
            .onSuccess(onResult)
            .onFailure { onError(it.message ?: "Insight operasional gagal dihitung.") }
    }

    fun saveRoleTemplate(item: RoleTemplateEntity, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.upsertRoleTemplate(item, actor(), role()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Template posisi gagal disimpan.") }
    }

    fun saveKpi(item: KpiDefinitionEntity, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.upsertKpi(item, actor(), role()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Bobot KPI gagal disimpan.") }
    }

    fun saveCompensationScenario(item: CompensationScenarioEntity, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.saveCompensationScenario(item, actor(), role()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Skenario kompensasi gagal disimpan.") }
    }

    fun saveEmployeePerformance(item: EmployeePerformanceEntity, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        if (!hasParticipantAccess(item.participantId) || currentUser.value?.parsedRole == UserRole.CANDIDATE) {
            onError("Akses ditolak.")
            return@launch
        }
        runCatching { repository.saveEmployeePerformance(item, actor(), role()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "KPI aktual gagal disimpan.") }
    }

    fun calibrateRole(roleTemplateId: Long, onResult: (ModelCalibrationEntity) -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.calibrateRole(roleTemplateId, actor(), role()) }
            .onSuccess(onResult)
            .onFailure { onError(it.message ?: "Kalibrasi gagal.") }
    }

    fun seedDemo() = viewModelScope.launch { runCatching { repository.seedDemo(userOrThrow()) } }
    fun clearDemo() = viewModelScope.launch { runCatching { repository.clearDemo(userOrThrow()) } }
    fun clearAll(onError: (String) -> Unit = {}) = viewModelScope.launch {
        runCatching { repository.clearAll(actor(), role()) }
            .onFailure { onError(it.message ?: "Data gagal dihapus.") }
    }

    fun createBackup(onReady: (ByteArray) -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.createBackupJson(actor(), role()).toByteArray(Charsets.UTF_8) }
            .onSuccess(onReady)
            .onFailure { onError(it.message ?: "Backup gagal dibuat.") }
    }

    fun restoreBackup(bytes: ByteArray, onSuccess: () -> Unit, onError: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.restoreBackupJson(bytes.toString(Charsets.UTF_8), actor(), role()) }
            .onSuccess { onSuccess() }
            .onFailure { onError(it.message ?: "Backup tidak valid.") }
    }

    class Factory(
        private val repository: HrdRepository,
        private val settings: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HrdViewModel(repository, settings) as T
    }
}
