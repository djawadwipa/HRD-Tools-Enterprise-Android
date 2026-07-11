package id.djawa.hrdtools.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.LocalUserEntity
import id.djawa.hrdtools.data.ParticipantEntity
import id.djawa.hrdtools.data.UserRole

@Composable
fun ParticipantsScreen(vm: HrdViewModel) {
    val context = LocalContext.current
    val rows by vm.participants.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ParticipantEntity?>(null) }
    var accessFor by remember { mutableStateOf<ParticipantEntity?>(null) }
    var showParticipant by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    val canEdit = user?.parsedRole != UserRole.CANDIDATE

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("File tidak dapat dibuka")
        }.onSuccess { vm.importParticipants(it) { msg -> message = msg } }
            .onFailure { message = it.message ?: "Impor gagal" }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(pending ?: byteArrayOf()) }
        }.onSuccess { message = "CSV kandidat disimpan." }
            .onFailure { message = it.message ?: "Ekspor gagal" }
    }

    Scaffold(
        floatingActionButton = {
            if (canEdit) FloatingActionButton(onClick = { editing = null; showParticipant = true }) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "Tambah kandidat")
            }
        }
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 90.dp)) {
            item { ScreenHeader("Kandidat", "Kelola profil, kode akses, dan batch asesmen.") }
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) }, enabled = canEdit) {
                        Icon(Icons.Rounded.UploadFile, null); Text("Impor CSV")
                    }
                    OutlinedButton(onClick = {
                        vm.exportParticipants(
                            onReady = { pending = it; exportLauncher.launch("Sinergi-HRD-Candidates.csv") },
                            onError = { message = it }
                        )
                    }) {
                        Icon(Icons.Rounded.Download, null); Text("Ekspor")
                    }
                }
            }
            if (message.isNotBlank()) item { Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary) }
            if (rows.isEmpty()) item { Text("Belum ada kandidat. Tekan tombol + atau impor CSV.", Modifier.padding(20.dp)) }
            items(rows, key = { it.id }) { person ->
                val candidateUser = users.firstOrNull { it.participantId == person.id && it.parsedRole == UserRole.CANDIDATE }
                ListItem(
                    headlineContent = { Text(person.name) },
                    supportingContent = {
                        Column {
                            Text("${person.code} • ${person.position.ifBlank { "Posisi belum diisi" }} • ${person.batch}")
                            Text(
                                candidateUser?.let { "Akses: ${it.username.uppercase()} • ${if (it.active) "Aktif" else "Nonaktif"}" } ?: "Kode akses belum dibuat",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (candidateUser?.active == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    leadingContent = { Icon(Icons.Rounded.AccountCircle, null) },
                    trailingContent = {
                        if (canEdit) Row {
                            IconButton(onClick = { accessFor = person }) { Icon(Icons.Rounded.VpnKey, contentDescription = "Kode akses") }
                            IconButton(onClick = { editing = person; showParticipant = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit") }
                            IconButton(onClick = { vm.deleteParticipant(person) }) { Icon(Icons.Rounded.Delete, contentDescription = "Hapus") }
                        }
                    }
                )
                if (candidateUser != null && canEdit) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { vm.toggleUser(candidateUser) { message = it } }) {
                            Icon(if (candidateUser.active) Icons.Rounded.Block else Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (candidateUser.active) "Nonaktifkan Akses" else "Aktifkan Akses")
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }

    if (showParticipant) {
        ParticipantDialog(editing, onDismiss = { showParticipant = false }) { name, pos, batch ->
            vm.saveParticipant(editing, name, pos, batch)
            showParticipant = false
        }
    }

    accessFor?.let { participant ->
        val candidateUser = users.firstOrNull { it.participantId == participant.id && it.parsedRole == UserRole.CANDIDATE }
        CandidateAccessDialog(
            participant = participant,
            existing = candidateUser,
            onDismiss = { accessFor = null },
            onSave = { code, pin ->
                vm.createCandidateAccess(
                    participant.id,
                    code,
                    pin,
                    onSuccess = { created ->
                        message = "Kode akses ${created.username.uppercase()} untuk ${participant.name} berhasil disimpan."
                        accessFor = null
                    },
                    onError = { message = it }
                )
            }
        )
    }
}

@Composable
private fun ParticipantDialog(existing: ParticipantEntity?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var pos by remember(existing) { mutableStateOf(existing?.position.orEmpty()) }
    var batch by remember(existing) { mutableStateOf(existing?.batch.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Kandidat" else "Edit Kandidat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama lengkap") })
                OutlinedTextField(pos, { pos = it }, label = { Text("Posisi") })
                OutlinedTextField(batch, { batch = it }, label = { Text("Batch") })
            }
        },
        confirmButton = { Button(onClick = { onSave(name, pos, batch) }, enabled = name.isNotBlank()) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CandidateAccessDialog(
    participant: ParticipantEntity,
    existing: LocalUserEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var code by remember(participant, existing) { mutableStateOf(existing?.username ?: participant.code.lowercase()) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Buat Kode Akses" else "Reset Kode Akses") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kandidat: ${participant.name}")
                Text("Kode ini digunakan melalui tombol Mulai Asesmen.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(code, { code = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch in "._-" }.take(30) }, label = { Text("Kode akses") }, singleLine = true)
                OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN 6–12 angka") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(confirm, { confirm = it.filter(Char::isDigit).take(12) }, label = { Text("Konfirmasi PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (pin != confirm) error = "Konfirmasi PIN tidak sama." else onSave(code, pin)
            }, enabled = code.length >= 4 && pin.length >= 6) { Text(if (existing == null) "Buat Akses" else "Simpan & Reset PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
