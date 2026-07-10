@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.UserRole
import kotlinx.coroutines.launch

@Composable
fun SecurityCenterScreen(
    vm: HrdViewModel,
    onBack: () -> Unit,
    onBiometricRequest: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val biometric by vm.settings.biometricEnabled.collectAsStateWithLifecycle(initialValue = false)
    val autoLock by vm.settings.autoLockMinutes.collectAsStateWithLifecycle(initialValue = 5)
    val company by vm.settings.companyName.collectAsStateWithLifecycle(initialValue = "Sinergi HRD Enterprise")
    val assessor by vm.settings.assessorName.collectAsStateWithLifecycle(initialValue = "")
    val strictMode by vm.settings.examStrictMode.collectAsStateWithLifecycle(initialValue = true)
    val maxViolations by vm.settings.examMaxViolations.collectAsStateWithLifecycle(initialValue = 3)
    val penaltySeconds by vm.settings.examPenaltySeconds.collectAsStateWithLifecycle(initialValue = 30)
    val secureScreen by vm.settings.examSecureScreen.collectAsStateWithLifecycle(initialValue = true)
    val kioskMode by vm.settings.examKioskMode.collectAsStateWithLifecycle(initialValue = false)
    val isAdmin = user?.role == UserRole.ADMIN.name

    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var companyEdit by remember(company) { mutableStateOf(company) }
    var assessorEdit by remember(assessor) { mutableStateOf(assessor) }
    var localStrict by remember(strictMode) { mutableStateOf(strictMode) }
    var localMax by remember(maxViolations) { mutableIntStateOf(maxViolations) }
    var localPenalty by remember(penaltySeconds) { mutableIntStateOf(penaltySeconds) }
    var localSecure by remember(secureScreen) { mutableStateOf(secureScreen) }
    var localKiosk by remember(kioskMode) { mutableStateOf(kioskMode) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Security Center") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BrandHeader(compact = true) }
            item { Text("Akun: ${user?.displayName ?: "-"} • ${user?.role ?: "-"}") }

            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Ubah PIN", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(oldPin, { oldPin = it.filter(Char::isDigit) }, label = { Text("PIN lama") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN baru") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(confirm, { confirm = it.filter(Char::isDigit).take(12) }, label = { Text("Konfirmasi PIN") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (newPin != confirm) message = "Konfirmasi PIN tidak sama."
                                else vm.changePin(
                                    oldPin,
                                    newPin,
                                    onSuccess = { oldPin = ""; newPin = ""; confirm = ""; message = "PIN diperbarui." },
                                    onError = { message = it }
                                )
                            },
                            enabled = oldPin.isNotBlank() && newPin.length >= 6
                        ) { Text("Simpan PIN") }
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Row { Icon(Icons.Rounded.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Fingerprint / Face Unlock") }
                                Text("Autentikasi memakai BiometricPrompt Android dan modalitas yang didukung perangkat.", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = biometric,
                                onCheckedChange = { enabled ->
                                    if (!enabled) {
                                        scope.launch { vm.settings.setBiometric(0L, false); message = "Login biometrik dinonaktifkan." }
                                    } else {
                                        onBiometricRequest(
                                            onSuccess = {
                                                scope.launch {
                                                    vm.settings.setBiometric(user?.id ?: 0L, true)
                                                    message = "Login biometrik berhasil diaktifkan."
                                                }
                                            },
                                            onError = { message = it }
                                        )
                                    }
                                }
                            )
                        }
                        Text("Auto-lock: $autoLock menit")
                        Slider(
                            value = autoLock.toFloat(),
                            onValueChange = { value -> scope.launch { vm.settings.setAutoLockMinutes(value.toInt()) } },
                            valueRange = 1f..30f,
                            steps = 28
                        )
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Kebijakan Ujian & Anti-Kecurangan", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("Mode ketat")
                                Text("Back diblokir, timer persisten, dan pelanggaran dapat mengakhiri tes.", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(localStrict, { localStrict = it }, enabled = isAdmin)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Proteksi screenshot/rekam layar")
                            Switch(localSecure, { localSecure = it }, enabled = isAdmin)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("Kiosk / Screen Pinning")
                                Text("Mengunci aplikasi selama tes. Pada perangkat perusahaan terkelola dapat menjadi Lock Task Mode penuh.", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(localKiosk, { localKiosk = it }, enabled = isAdmin)
                        }
                        Text("Batas pelanggaran: $localMax")
                        Slider(value = localMax.toFloat(), onValueChange = { localMax = it.toInt() }, valueRange = 1f..10f, steps = 8, enabled = isAdmin)
                        Text("Pengurangan waktu setiap pindah aplikasi: $localPenalty detik")
                        Slider(value = localPenalty.toFloat(), onValueChange = { localPenalty = it.toInt() }, valueRange = 0f..120f, steps = 11, enabled = isAdmin)
                        Button(
                            onClick = {
                                scope.launch {
                                    vm.settings.setExamPolicy(localStrict, localMax, localPenalty, localSecure, localKiosk)
                                    message = "Kebijakan ujian disimpan."
                                }
                            },
                            enabled = isAdmin
                        ) { Text("Simpan Kebijakan Ujian") }
                        if (!isAdmin) Text("Hanya Admin yang dapat mengubah kebijakan ujian.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Branding Organisasi", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(companyEdit, { companyEdit = it }, label = { Text("Nama perusahaan") }, modifier = Modifier.fillMaxWidth(), enabled = isAdmin)
                        OutlinedTextField(assessorEdit, { assessorEdit = it }, label = { Text("Nama assessor") }, modifier = Modifier.fillMaxWidth(), enabled = isAdmin)
                        Button(
                            onClick = {
                                scope.launch {
                                    vm.settings.setCompanyName(companyEdit)
                                    vm.settings.setAssessorName(assessorEdit)
                                    message = "Branding disimpan."
                                }
                            },
                            enabled = isAdmin
                        ) { Text("Simpan Branding") }
                        Text("Logo Sinergi HRD tertanam pada app icon, splash, login, dashboard, halaman enterprise, dan laporan PDF.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (message.isNotBlank()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        }
    }
}
