package id.djawa.hrdtools

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.djawa.hrdtools.ui.*
import id.djawa.hrdtools.ui.theme.HrdTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private lateinit var app: HrdApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        app = application as HrdApplication
        lifecycleScope.launch { if (app.container.settings.shouldAutoLock()) app.container.settings.logout() }
        setContent {
            val dark = app.container.settings.darkMode.collectAsStateWithLifecycle(initialValue = false).value
            val onboarded = app.container.settings.onboardingCompleted.collectAsStateWithLifecycle(initialValue = false).value
            val initialized = app.container.settings.enterpriseInitialized.collectAsStateWithLifecycle(initialValue = false).value
            val session = app.container.settings.sessionUserId.collectAsStateWithLifecycle(initialValue = 0L).value
            val biometricEnabled = app.container.settings.biometricEnabled.collectAsStateWithLifecycle(initialValue = false).value
            val biometricUser = app.container.settings.biometricUserId.collectAsStateWithLifecycle(initialValue = 0L).value
            val vm: HrdViewModel = viewModel(factory = HrdViewModel.Factory(app.container.repository, app.container.settings))
            val users = vm.users.collectAsStateWithLifecycle().value
            HrdTheme(darkTheme = dark) {
                when {
                    !onboarded -> OnboardingScreen { app.container.settings.setOnboardingCompleted(true) }
                    !initialized -> AdminSetupScreen(vm)
                    session == 0L -> LoginScreen(vm, users, biometricEnabled, biometricUser) { showBiometric { vm.biometricLogin(biometricUser) } }
                    else -> HrdApp(vm, app.container.settings, dark)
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
        lifecycleScope.launch { app.container.settings.markBackground() }
    }

    private fun showBiometric(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onSuccess() }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("HRD Tools Enterprise")
            .setSubtitle("Verifikasi identitas untuk membuka sesi")
            .setNegativeButtonText("Gunakan PIN")
            .build()
        prompt.authenticate(info)
    }
}
