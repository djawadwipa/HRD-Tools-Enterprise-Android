package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.HrdViewModel

enum class LoginPortal { CHOICE, CANDIDATE, STAFF }

@Composable
fun AdminSetupScreen(vm: HrdViewModel) {
    var name by remember { mutableStateOf("Djawa Dwipa") }
    var username by remember { mutableStateOf("admin") }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            item { BrandHeader(); Spacer(Modifier.height(24.dp)) }
            item {
                Card(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Aktivasi Sinergi HRD", style = MaterialTheme.typography.headlineSmall)
                        Text("Buat Administrator pertama. Administrator selanjutnya masuk melalui portal HRD dan role dibaca otomatis oleh sistem.")
                        OutlinedTextField(name, { name = it }, label = { Text("Nama administrator") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        PinField(pin, { pin = it }, "PIN 6–12 angka")
                        PinField(confirm, { confirm = it }, "Konfirmasi PIN")
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = {
                                if (pin != confirm) error = "Konfirmasi PIN tidak sama."
                                else vm.setupAdmin(name, username, pin, onSuccess = { error = "" }, onError = { error = it })
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = name.isNotBlank() && username.isNotBlank() && pin.length >= 6
                        ) { Text("Aktifkan Sinergi HRD Enterprise") }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    vm: HrdViewModel,
    biometricEnabled: Boolean,
    biometricUserId: Long,
    onBiometric: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    var portal by rememberSaveable { mutableStateOf(LoginPortal.CHOICE) }
    var username by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }

    fun reset(target: LoginPortal) {
        portal = target
        username = ""
        pin = ""
        error = ""
    }

    Surface(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            item { BrandHeader(); Spacer(Modifier.height(22.dp)) }
            item {
                Card(Modifier.widthIn(max = 500.dp).fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (portal) {
                            LoginPortal.CHOICE -> {
                                Text("Pilih akses", style = MaterialTheme.typography.headlineSmall)
                                Text("Kewenangan tidak dipilih manual. Sistem membaca role dari akun setelah verifikasi berhasil.")
                                Button(onClick = { reset(LoginPortal.CANDIDATE) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.AssignmentInd, contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Mulai Asesmen")
                                        Text("Kandidat menggunakan kode akses dan PIN", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                }
                                OutlinedButton(onClick = { reset(LoginPortal.STAFF) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.BusinessCenter, contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Masuk sebagai HRD")
                                        Text("Untuk Perusahaan/HRD dan Administrator", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                }
                                Text(
                                    "Administrator tidak memiliki tombol login terpisah untuk mengurangi risiko penyalahgunaan role.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            LoginPortal.CANDIDATE -> {
                                PortalHeader("Mulai Asesmen", "Masukkan kode akses yang diberikan HRD.") { reset(LoginPortal.CHOICE) }
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it.trim().take(30) },
                                    label = { Text("Kode akses kandidat") },
                                    leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                PinField(pin, { pin = it }, "PIN asesmen")
                                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                                Button(
                                    onClick = { vm.loginCandidate(username, pin) { error = it } },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = username.length >= 4 && pin.length >= 6
                                ) { Text("Verifikasi dan Lanjutkan") }
                                Text("Kandidat hanya dapat melihat profil, tugas asesmen, dan hasil miliknya sendiri.", style = MaterialTheme.typography.bodySmall)
                            }
                            LoginPortal.STAFF -> {
                                PortalHeader("Login HRD", "Role HRD atau Administrator dibaca otomatis dari akun.") { reset(LoginPortal.CHOICE) }
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it.trim().take(30) },
                                    label = { Text("Username") },
                                    leadingIcon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                PinField(pin, { pin = it }, "PIN")
                                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                                Button(
                                    onClick = { vm.loginStaff(username, pin) { error = it } },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = username.isNotBlank() && pin.length >= 6
                                ) { Text("Masuk") }

                                if (biometricEnabled && biometricUserId > 0L) {
                                    OutlinedButton(
                                        onClick = {
                                            error = ""
                                            onBiometric(
                                                { vm.biometricLogin(biometricUserId) },
                                                { error = it }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Fingerprint / Face Unlock")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali") }
        Column {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(12)) },
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true
    )
}
