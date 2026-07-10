@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import kotlinx.coroutines.launch

@Composable
fun SecurityCenterScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val biometric by vm.settings.biometricEnabled.collectAsStateWithLifecycle(initialValue = false)
    val autoLock by vm.settings.autoLockMinutes.collectAsStateWithLifecycle(initialValue = 5)
    val company by vm.settings.companyName.collectAsStateWithLifecycle(initialValue = "HRD Tools Enterprise")
    val assessor by vm.settings.assessorName.collectAsStateWithLifecycle(initialValue = "")
    val isAdmin = user?.role == id.djawa.hrdtools.data.UserRole.ADMIN.name
    var oldPin by remember { mutableStateOf("") }; var newPin by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf("") }; var message by remember { mutableStateOf("") }; var companyEdit by remember(company) { mutableStateOf(company) }; var assessorEdit by remember(assessor) { mutableStateOf(assessor) }
    Scaffold(topBar = { TopAppBar(title = { Text("Security Center") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { BrandHeader(compact = true) }
            item { Text("Akun: ${user?.displayName ?: "-"} • ${user?.role ?: "-"}") }
            item { Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("Ubah PIN", style = MaterialTheme.typography.titleMedium); OutlinedTextField(oldPin, { oldPin = it.filter(Char::isDigit) }, label = { Text("PIN lama") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()); OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN baru") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()); OutlinedTextField(confirm, { confirm = it.filter(Char::isDigit).take(12) }, label = { Text("Konfirmasi PIN") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()); Button(onClick = { if (newPin != confirm) message = "Konfirmasi PIN tidak sama." else vm.changePin(oldPin, newPin, onSuccess = { oldPin = ""; newPin = ""; confirm = ""; message = "PIN diperbarui." }, onError = { message = it }) }, enabled = oldPin.isNotBlank() && newPin.length >= 6) { Text("Simpan PIN") } } } }
            item { Card { Column(Modifier.padding(16.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text("Login Biometrik"); Text("Gunakan biometrik perangkat untuk akun aktif", style = MaterialTheme.typography.bodySmall) }; Switch(biometric, { enabled -> scope.launch { vm.settings.setBiometric(user?.id ?: 0L, enabled) } }) }; Text("Auto-lock: $autoLock menit"); Slider(value = autoLock.toFloat(), onValueChangeFinished = {}, onValueChange = { value -> scope.launch { vm.settings.setAutoLockMinutes(value.toInt()) } }, valueRange = 1f..30f, steps = 28) } } }
            item { Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("Branding Organisasi", style = MaterialTheme.typography.titleMedium); OutlinedTextField(companyEdit, { companyEdit = it }, label = { Text("Nama perusahaan") }, modifier = Modifier.fillMaxWidth(), enabled = isAdmin); OutlinedTextField(assessorEdit, { assessorEdit = it }, label = { Text("Nama assessor") }, modifier = Modifier.fillMaxWidth(), enabled = isAdmin); Button(onClick = { scope.launch { vm.settings.setCompanyName(companyEdit); vm.settings.setAssessorName(assessorEdit); message = "Branding disimpan." } }, enabled = isAdmin) { Text("Simpan Branding") }; if (!isAdmin) Text("Hanya Admin yang dapat mengubah branding organisasi.", color = MaterialTheme.colorScheme.onSurfaceVariant); Text("Logo utama HRD Tools tetap tertanam pada app icon, splash, login, dashboard, dan laporan PDF.", style = MaterialTheme.typography.bodySmall) } } }
            if (message.isNotBlank()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        }
    }
}
