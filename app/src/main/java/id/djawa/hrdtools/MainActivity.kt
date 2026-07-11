package id.djawa.hrdtools

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import id.djawa.hrdtools.ui.AdminSetupScreen
import id.djawa.hrdtools.ui.HrdApp
import id.djawa.hrdtools.ui.LoginScreen
import id.djawa.hrdtools.ui.OnboardingScreen
import id.djawa.hrdtools.ui.theme.HrdTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private lateinit var app: HrdApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        app = application as HrdApplication
        lifecycleScope.launch {
            if (app.container.settings.shouldAutoLock()) app.container.settings.logout()
        }

        setContent {
            val dark = app.container.settings.darkMode.collectAsStateWithLifecycle(initialValue = false).value
            val onboarded = app.container.settings.onboardingCompleted.collectAsStateWithLifecycle(initialValue = false).value
            val initialized = app.container.settings.enterpriseInitialized.collectAsStateWithLifecycle(initialValue = false).value
            val userSession = app.container.settings.sessionUserId.collectAsStateWithLifecycle(initialValue = 0L).value
            val biometricEnabled = app.container.settings.biometricEnabled.collectAsStateWithLifecycle(initialValue = false).value
            val biometricUser = app.container.settings.biometricUserId.collectAsStateWithLifecycle(initialValue = 0L).value
            val activeExam = app.container.settings.activeAssessmentSessionId.collectAsStateWithLifecycle(initialValue = "").value
            val secureScreen = app.container.settings.examSecureScreen.collectAsStateWithLifecycle(initialValue = true).value
            val kioskMode = app.container.settings.examKioskMode.collectAsStateWithLifecycle(initialValue = false).value
            val activeType = app.container.settings.activeAssessmentType.collectAsStateWithLifecycle(initialValue = "").value
            val activeParticipant = app.container.settings.activeAssessmentParticipantId.collectAsStateWithLifecycle(initialValue = 0L).value
            val activeAssessmentUserId = app.container.settings.activeAssessmentUserId.collectAsStateWithLifecycle(initialValue = 0L).value

            androidx.compose.runtime.LaunchedEffect(activeExam, secureScreen) {
                if (activeExam.isNotBlank() && secureScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            androidx.compose.runtime.LaunchedEffect(activeExam, kioskMode) {
                val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val locked = activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
                if (activeExam.isNotBlank() && kioskMode && !locked) {
                    runCatching { startLockTask() }
                } else if ((activeExam.isBlank() || !kioskMode) && locked) {
                    runCatching { stopLockTask() }
                } else {
                    Unit
                }
            }

            val vm: HrdViewModel = viewModel(
                factory = HrdViewModel.Factory(app.container.repository, app.container.settings)
            )
            HrdTheme(darkTheme = dark) {
                when {
                    !onboarded -> OnboardingScreen {
                        app.container.settings.setOnboardingCompleted(true)
                    }
                    !initialized -> AdminSetupScreen(vm)
                    userSession == 0L -> LoginScreen(
                        vm = vm,
                        biometricEnabled = biometricEnabled,
                        biometricUserId = biometricUser,
                        onBiometric = { onSuccess, onError -> showBiometric(onSuccess, onError) }
                    )
                    else -> HrdApp(
                        vm = vm,
                        settings = app.container.settings,
                        dark = dark,
                        activeAssessmentType = activeType,
                        activeParticipantId = activeParticipant,
                        activeAssessmentUserId = activeAssessmentUserId,
                        onBiometricRequest = { onSuccess, onError -> showBiometric(onSuccess, onError) }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::app.isInitialized) lifecycleScope.launch {
            if (app.container.settings.shouldAutoLock()) app.container.settings.logout()
        }
    }

    override fun onStop() {
        super.onStop()
        if (::app.isInitialized) lifecycleScope.launch {
            app.container.settings.markBackground()
        }
    }

    private fun showBiometric(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK
        when (BiometricManager.from(this).canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> Unit
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                onError("Fingerprint atau pengenalan wajah belum didaftarkan pada perangkat.")
                return
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                onError("Perangkat tidak memiliki sensor biometrik yang didukung.")
                return
            }
            else -> {
                onError("Biometrik sedang tidak tersedia. Gunakan PIN.")
                return
            }
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    onError("Biometrik tidak dikenali. Coba lagi atau gunakan PIN.")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Sinergi HRD Enterprise")
            .setSubtitle("Gunakan fingerprint atau pengenalan wajah")
            .setAllowedAuthenticators(authenticators)
            .setNegativeButtonText("Gunakan PIN")
            .build()
        prompt.authenticate(info)
    }
}
