package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.AssessmentType
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CandidateDashboardScreen(vm: HrdViewModel, onOpenAssessments: () -> Unit, onOpenResults: () -> Unit) {
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val participants by vm.participants.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val packages by vm.packages.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val participant = participants.firstOrNull()
    val completed = assignments.count { it.status == "COMPLETED" }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BrandHeader(compact = true) } }
        item {
            Text("Halo, ${user?.displayName ?: participant?.name ?: "Kandidat"}", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Kode peserta: ${participant?.code ?: "-"}", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Ditugaskan", assignments.size.toString(), Modifier.weight(1f))
                MetricCard("Selesai", completed.toString(), Modifier.weight(1f))
                MetricCard("Hasil", results.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Asesmen Saya", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Hanya paket yang ditugaskan HRD kepada akun ini yang dapat dibuka.")
                    Button(onClick = onOpenAssessments, modifier = Modifier.fillMaxWidth(), enabled = assignments.isNotEmpty()) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (assignments.isEmpty()) "Belum Ada Tugas" else "Buka Tugas Asesmen")
                    }
                    OutlinedButton(onClick = onOpenResults, modifier = Modifier.fillMaxWidth(), enabled = results.isNotEmpty()) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Lihat Hasil Saya")
                    }
                }
            }
        }
        item { Text("Paket aktif", Modifier.padding(20.dp, 22.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (packages.isEmpty()) {
            item { Text("Belum ada paket yang ditugaskan. Hubungi HRD perusahaan.", Modifier.padding(horizontal = 20.dp)) }
        } else {
            items(packages.take(5), key = { it.id }) { pack ->
                val assignment = assignments.firstOrNull { it.packageId == pack.id }
                ListItem(
                    headlineContent = { Text(pack.name) },
                    supportingContent = {
                        val due = assignment?.dueAt?.takeIf { it > 0L }?.let { SimpleDateFormat("dd MMM yyyy", Locale("id")).format(Date(it)) } ?: "Tidak dibatasi"
                        Text("${assignment?.status ?: "ASSIGNED"} • Tenggat: $due")
                    },
                    leadingContent = { Icon(Icons.Rounded.Inventory2, contentDescription = null) }
                )
                HorizontalDivider()
            }
        }
        if (results.isNotEmpty()) {
            item { Text("Hasil terbaru", Modifier.padding(20.dp, 22.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(results.take(3), key = { it.id }) { result ->
                ListItem(
                    headlineContent = { Text(AssessmentType.displayLabel(result.type, result.isLegacy)) },
                    supportingContent = { Text(result.summary) },
                    trailingContent = { Text(result.score.toInt().toString(), fontWeight = FontWeight.Bold) }
                )
            }
        }
    }
}

@Composable
fun CandidateProfileScreen(vm: HrdViewModel) {
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val participants by vm.participants.collectAsStateWithLifecycle()
    val participant = participants.firstOrNull()
    var showPin by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader("Profil Saya", "Identitas kandidat dan keamanan akun.") }
        item {
            Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(participant?.name ?: user?.displayName ?: "Kandidat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    ProfileLine("Kode peserta", participant?.code ?: "-")
                    ProfileLine("Posisi", participant?.position?.ifBlank { "Belum diisi" } ?: "-")
                    ProfileLine("Departemen", participant?.department?.ifBlank { "Belum diisi" } ?: "-")
                    ProfileLine("Batch", participant?.batch?.ifBlank { "Belum diisi" } ?: "-")
                    ProfileLine("Kode akses", user?.username?.uppercase() ?: "-")
                    ProfileLine("Role", "Kandidat / HRD Talent")
                }
            }
        }
        item {
            Spacer(Modifier.height(14.dp))
            Button(onClick = { showPin = true }, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Icon(Icons.Rounded.LockReset, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ubah PIN")
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { vm.logout() }, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Icon(Icons.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Keluar")
            }
        }
        if (message.isNotBlank()) item { Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary) }
        item {
            Card(Modifier.padding(16.dp)) {
                Text("Hasil asesmen bersifat indikatif, bukan diagnosis psikologis dan bukan satu-satunya dasar keputusan ketenagakerjaan.", Modifier.padding(16.dp))
            }
        }
    }

    if (showPin) {
        ChangePinDialog(
            onDismiss = { showPin = false },
            onSave = { oldPin, newPin ->
                vm.changePin(
                    oldPin,
                    newPin,
                    onSuccess = { showPin = false; message = "PIN berhasil diperbarui." },
                    onError = { message = it }
                )
            }
        )
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChangePinDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(oldPin, { oldPin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN lama") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN baru") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(confirm, { confirm = it.filter(Char::isDigit).take(12) }, label = { Text("Konfirmasi PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (newPin != confirm) error = "Konfirmasi PIN tidak sama." else onSave(oldPin, newPin)
            }, enabled = oldPin.length >= 6 && newPin.length >= 6) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
