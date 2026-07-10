package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.LocalUserEntity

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
                        Text("Buat administrator lokal pertama. PIN disimpan sebagai hash dan tidak pernah disimpan sebagai teks biasa.")
                        OutlinedTextField(name, { name = it }, label = { Text("Nama administrator") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(
                            pin,
                            { pin = it.filter(Char::isDigit).take(12) },
                            label = { Text("PIN 6–12 angka") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true
                        )
                        OutlinedTextField(
                            confirm,
                            { confirm = it.filter(Char::isDigit).take(12) },
                            label = { Text("Konfirmasi PIN") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true
                        )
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
    users: List<LocalUserEntity>,
    biometricEnabled: Boolean,
    biometricUserId: Long,
    onBiometric: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    var selected by remember(users) { mutableStateOf(users.firstOrNull { it.active }?.username.orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            item { BrandHeader(); Spacer(Modifier.height(22.dp)) }
            item {
                Card(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Login Sinergi HRD", style = MaterialTheme.typography.headlineSmall)
                        if (users.none { it.active }) {
                            Text("Tidak ada akun aktif. Hubungi administrator.", color = MaterialTheme.colorScheme.error)
                        }
                        users.filter { it.active }.forEach { user ->
                            FilterChip(
                                selected = selected == user.username,
                                onClick = { selected = user.username },
                                label = { Text("${user.displayName} • ${user.role}") }
                            )
                        }
                        OutlinedTextField(
                            pin,
                            { pin = it.filter(Char::isDigit).take(12) },
                            label = { Text("PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true
                        )
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { vm.login(selected, pin) { error = it } },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = selected.isNotBlank() && pin.isNotBlank()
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
                                Text("Masuk dengan Fingerprint / Face Unlock")
                            }
                        }
                    }
                }
            }
        }
    }
}
