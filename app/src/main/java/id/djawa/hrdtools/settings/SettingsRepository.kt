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

    val darkMode = context.dataStore.data.map { it[DARK] ?: false }
    val onboardingCompleted = context.dataStore.data.map { it[ONBOARDING] ?: false }
    val enterpriseInitialized = context.dataStore.data.map { it[ENTERPRISE_INITIALIZED] ?: false }
    val sessionUserId = context.dataStore.data.map { it[SESSION_USER] ?: 0L }
    val biometricUserId = context.dataStore.data.map { it[BIOMETRIC_USER] ?: 0L }
    val biometricEnabled = context.dataStore.data.map { it[BIOMETRIC_ENABLED] ?: false }
    val autoLockMinutes = context.dataStore.data.map { it[AUTO_LOCK_MINUTES] ?: 5 }
    val language = context.dataStore.data.map { it[LANGUAGE] ?: "id" }
    val companyName = context.dataStore.data.map { it[COMPANY_NAME] ?: "HRD Tools Enterprise" }
    val assessorName = context.dataStore.data.map { it[ASSESSOR_NAME] ?: "" }

    suspend fun setDarkMode(value: Boolean) = context.dataStore.edit { it[DARK] = value }
    suspend fun setOnboardingCompleted(value: Boolean) = context.dataStore.edit { it[ONBOARDING] = value }
    suspend fun setEnterpriseInitialized(value: Boolean) = context.dataStore.edit { it[ENTERPRISE_INITIALIZED] = value }
    suspend fun setSessionUser(id: Long) = context.dataStore.edit { it[SESSION_USER] = id }
    suspend fun logout() = context.dataStore.edit { it[SESSION_USER] = 0L }
    suspend fun setBiometric(userId: Long, enabled: Boolean) = context.dataStore.edit {
        it[BIOMETRIC_ENABLED] = enabled
        it[BIOMETRIC_USER] = if (enabled) userId else 0L
    }
    suspend fun setAutoLockMinutes(value: Int) = context.dataStore.edit { it[AUTO_LOCK_MINUTES] = value.coerceIn(1, 60) }
    suspend fun markBackground() = context.dataStore.edit { it[LAST_BACKGROUND] = System.currentTimeMillis() }
    suspend fun shouldAutoLock(): Boolean {
        val prefs = context.dataStore.data.first()
        val last = prefs[LAST_BACKGROUND] ?: 0L
        val minutes = prefs[AUTO_LOCK_MINUTES] ?: 5
        return last > 0L && System.currentTimeMillis() - last >= minutes * 60_000L
    }
    suspend fun setLanguage(value: String) = context.dataStore.edit { it[LANGUAGE] = if (value == "en") "en" else "id" }
    suspend fun setCompanyName(value: String) = context.dataStore.edit { it[COMPANY_NAME] = value.trim().take(120) }
    suspend fun setAssessorName(value: String) = context.dataStore.edit { it[ASSESSOR_NAME] = value.trim().take(120) }
}
