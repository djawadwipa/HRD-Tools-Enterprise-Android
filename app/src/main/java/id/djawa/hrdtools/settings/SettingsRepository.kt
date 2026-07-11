package id.djawa.hrdtools.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("hrd_settings")

class SettingsRepository(private val context: Context) {
    private val DARK = booleanPreferencesKey("dark_mode")
    private val ONBOARDING = booleanPreferencesKey("onboarding_completed")
    private val ENTERPRISE_INITIALIZED = booleanPreferencesKey("enterprise_initialized")
    private val SESSION_USER = longPreferencesKey("session_user")
    private val BIOMETRIC_USER = longPreferencesKey("biometric_user")
    private val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    private val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
    private val LAST_BACKGROUND = longPreferencesKey("last_background")
    private val LANGUAGE = stringPreferencesKey("language")
    private val COMPANY_NAME = stringPreferencesKey("company_name")
    private val ASSESSOR_NAME = stringPreferencesKey("assessor_name")

    private val EXAM_STRICT_MODE = booleanPreferencesKey("exam_strict_mode")
    private val EXAM_MAX_VIOLATIONS = intPreferencesKey("exam_max_violations")
    private val EXAM_PENALTY_SECONDS = intPreferencesKey("exam_penalty_seconds")
    private val EXAM_SECURE_SCREEN = booleanPreferencesKey("exam_secure_screen")
    private val EXAM_KIOSK_MODE = booleanPreferencesKey("exam_kiosk_mode")
    private val ACTIVE_EXAM_SESSION = stringPreferencesKey("active_exam_session")
    private val ACTIVE_EXAM_TYPE = stringPreferencesKey("active_exam_type")
    private val ACTIVE_EXAM_PARTICIPANT = longPreferencesKey("active_exam_participant")
    private val ACTIVE_EXAM_USER = longPreferencesKey("active_exam_user")
    private val ACTIVE_EXAM_STARTED_AT = longPreferencesKey("active_exam_started_at")
    private val ACTIVE_EXAM_DEADLINE_AT = longPreferencesKey("active_exam_deadline_at")

    val darkMode = context.dataStore.data.map { it[DARK] ?: false }
    val onboardingCompleted = context.dataStore.data.map { it[ONBOARDING] ?: false }
    val enterpriseInitialized = context.dataStore.data.map { it[ENTERPRISE_INITIALIZED] ?: false }
    val sessionUserId = context.dataStore.data.map { it[SESSION_USER] ?: 0L }
    val biometricUserId = context.dataStore.data.map { it[BIOMETRIC_USER] ?: 0L }
    val biometricEnabled = context.dataStore.data.map { it[BIOMETRIC_ENABLED] ?: false }
    val autoLockMinutes = context.dataStore.data.map { it[AUTO_LOCK_MINUTES] ?: 5 }
    val language = context.dataStore.data.map { it[LANGUAGE] ?: "id" }
    val companyName = context.dataStore.data.map { it[COMPANY_NAME] ?: "Sinergi HRD Enterprise" }
    val assessorName = context.dataStore.data.map { it[ASSESSOR_NAME] ?: "" }

    val examStrictMode = context.dataStore.data.map { it[EXAM_STRICT_MODE] ?: true }
    val examMaxViolations = context.dataStore.data.map { it[EXAM_MAX_VIOLATIONS] ?: 3 }
    val examPenaltySeconds = context.dataStore.data.map { it[EXAM_PENALTY_SECONDS] ?: 30 }
    val examSecureScreen = context.dataStore.data.map { it[EXAM_SECURE_SCREEN] ?: true }
    val examKioskMode = context.dataStore.data.map { it[EXAM_KIOSK_MODE] ?: false }
    val activeAssessmentSessionId = context.dataStore.data.map { it[ACTIVE_EXAM_SESSION] ?: "" }
    val activeAssessmentType = context.dataStore.data.map { it[ACTIVE_EXAM_TYPE] ?: "" }
    val activeAssessmentParticipantId = context.dataStore.data.map { it[ACTIVE_EXAM_PARTICIPANT] ?: 0L }
    val activeAssessmentUserId = context.dataStore.data.map { it[ACTIVE_EXAM_USER] ?: 0L }
    val activeAssessmentStartedAt = context.dataStore.data.map { it[ACTIVE_EXAM_STARTED_AT] ?: 0L }
    val activeAssessmentDeadlineAt = context.dataStore.data.map { it[ACTIVE_EXAM_DEADLINE_AT] ?: 0L }

    suspend fun setDarkMode(value: Boolean) = context.dataStore.edit { it[DARK] = value }
    suspend fun setOnboardingCompleted(value: Boolean) = context.dataStore.edit { it[ONBOARDING] = value }
    suspend fun setEnterpriseInitialized(value: Boolean) = context.dataStore.edit { it[ENTERPRISE_INITIALIZED] = value }
    suspend fun setSessionUser(id: Long) = context.dataStore.edit { it[SESSION_USER] = id }
    suspend fun logout() = context.dataStore.edit {
        it[SESSION_USER] = 0L
        it.remove(ACTIVE_EXAM_SESSION)
        it.remove(ACTIVE_EXAM_TYPE)
        it.remove(ACTIVE_EXAM_PARTICIPANT)
        it.remove(ACTIVE_EXAM_USER)
        it.remove(ACTIVE_EXAM_STARTED_AT)
        it.remove(ACTIVE_EXAM_DEADLINE_AT)
    }

    suspend fun setBiometric(userId: Long, enabled: Boolean) = context.dataStore.edit {
        it[BIOMETRIC_ENABLED] = enabled
        it[BIOMETRIC_USER] = if (enabled) userId else 0L
    }

    suspend fun setAutoLockMinutes(value: Int) = context.dataStore.edit {
        it[AUTO_LOCK_MINUTES] = value.coerceIn(1, 60)
    }

    suspend fun markBackground() = context.dataStore.edit {
        it[LAST_BACKGROUND] = System.currentTimeMillis()
    }

    suspend fun shouldAutoLock(): Boolean {
        val prefs = context.dataStore.data.first()
        if (!prefs[ACTIVE_EXAM_SESSION].isNullOrBlank()) return false
        val last = prefs[LAST_BACKGROUND] ?: 0L
        val minutes = prefs[AUTO_LOCK_MINUTES] ?: 5
        return last > 0L && System.currentTimeMillis() - last >= minutes * 60_000L
    }

    suspend fun setLanguage(value: String) = context.dataStore.edit {
        it[LANGUAGE] = if (value == "en") "en" else "id"
    }

    suspend fun setCompanyName(value: String) = context.dataStore.edit {
        it[COMPANY_NAME] = value.trim().take(120)
    }

    suspend fun setAssessorName(value: String) = context.dataStore.edit {
        it[ASSESSOR_NAME] = value.trim().take(120)
    }

    suspend fun setExamPolicy(
        strictMode: Boolean,
        maxViolations: Int,
        penaltySeconds: Int,
        secureScreen: Boolean,
        kioskMode: Boolean
    ) = context.dataStore.edit {
        it[EXAM_STRICT_MODE] = strictMode
        it[EXAM_MAX_VIOLATIONS] = maxViolations.coerceIn(1, 10)
        it[EXAM_PENALTY_SECONDS] = penaltySeconds.coerceIn(0, 300)
        it[EXAM_SECURE_SCREEN] = secureScreen
        it[EXAM_KIOSK_MODE] = kioskMode
    }

    suspend fun setActiveAssessment(
        sessionId: String,
        assessmentType: String,
        participantId: Long,
        userId: Long,
        startedAt: Long,
        deadlineAt: Long
    ) = context.dataStore.edit {
        it[ACTIVE_EXAM_SESSION] = sessionId
        it[ACTIVE_EXAM_TYPE] = assessmentType
        it[ACTIVE_EXAM_PARTICIPANT] = participantId
        it[ACTIVE_EXAM_USER] = userId
        it[ACTIVE_EXAM_STARTED_AT] = startedAt
        it[ACTIVE_EXAM_DEADLINE_AT] = deadlineAt
    }

    suspend fun updateActiveAssessmentDeadline(deadlineAt: Long) = context.dataStore.edit {
        if (!it[ACTIVE_EXAM_SESSION].isNullOrBlank()) it[ACTIVE_EXAM_DEADLINE_AT] = deadlineAt
    }

    suspend fun clearActiveAssessment() = context.dataStore.edit {
        it.remove(ACTIVE_EXAM_SESSION)
        it.remove(ACTIVE_EXAM_TYPE)
        it.remove(ACTIVE_EXAM_PARTICIPANT)
        it.remove(ACTIVE_EXAM_USER)
        it.remove(ACTIVE_EXAM_STARTED_AT)
        it.remove(ACTIVE_EXAM_DEADLINE_AT)
    }

    suspend fun activeAssessmentSnapshot(): ActiveAssessmentSnapshot? {
        val prefs = context.dataStore.data.first()
        val sessionId = prefs[ACTIVE_EXAM_SESSION].orEmpty()
        if (sessionId.isBlank()) return null
        return ActiveAssessmentSnapshot(
            sessionId = sessionId,
            assessmentType = prefs[ACTIVE_EXAM_TYPE].orEmpty(),
            participantId = prefs[ACTIVE_EXAM_PARTICIPANT] ?: 0L,
            userId = prefs[ACTIVE_EXAM_USER] ?: 0L,
            startedAt = prefs[ACTIVE_EXAM_STARTED_AT] ?: 0L,
            deadlineAt = prefs[ACTIVE_EXAM_DEADLINE_AT] ?: 0L
        )
    }
}

data class ActiveAssessmentSnapshot(
    val sessionId: String,
    val assessmentType: String,
    val participantId: Long,
    val userId: Long,
    val startedAt: Long,
    val deadlineAt: Long
)
