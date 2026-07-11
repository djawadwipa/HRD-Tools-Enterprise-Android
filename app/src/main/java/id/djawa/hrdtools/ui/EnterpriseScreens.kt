@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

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
import id.djawa.hrdtools.data.*
import id.djawa.hrdtools.domain.AssessmentType
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun EnterpriseHubScreen(
    vm: HrdViewModel,
    onBack: () -> Unit,
    onCandidates: () -> Unit,
    onUsers: () -> Unit,
    onPackages: () -> Unit,
    onCompare: () -> Unit,
    onAudit: () -> Unit,
    onSecurity: () -> Unit,
    onIntegrity: () -> Unit,
    onOperational: () -> Unit,
    onCompensation: () -> Unit,
    onCalibration: () -> Unit
) {
    val user by vm.currentUser.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sinergi HRD Enterprise") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { BrandHeader(compact = true) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Sesi aktif", fontWeight = FontWeight.Bold)
                        Text("${user?.displayName ?: "-"} • ${user?.parsedRole?.label ?: "-"}")
                    }
                }
            }
            item { EnterpriseMenu("Kandidat & Akses", "Data kandidat, kode akses, PIN, impor, dan ekspor", Icons.Rounded.Groups, onCandidates) }
            if (user?.parsedRole == UserRole.ADMIN) {
                item { EnterpriseMenu("Manajemen Pengguna", "Akun HRD, administrator, peran, dan status akses", Icons.Rounded.AdminPanelSettings, onUsers) }
            }
            item { EnterpriseMenu("Paket Asesmen", "Susun modul, waktu, nilai minimum, dan instruksi", Icons.Rounded.Inventory2, onPackages) }
            item { EnterpriseMenu("Integritas & Proctoring", "Pindah aplikasi, pelanggaran, dan status sesi", Icons.Rounded.VerifiedUser, onIntegrity) }
            item { EnterpriseMenu("Operational Fit Insight", "Pemetaan profil, kemampuan, KPI, dan template posisi", Icons.Rounded.Analytics, onOperational) }
            if (user?.parsedRole == UserRole.ADMIN) {
                item { EnterpriseMenu("Komisi & Profit-Sharing", "Desain komponen tetap, variabel, quality, safety, dan laba", Icons.Rounded.Payments, onCompensation) }
                item { EnterpriseMenu("Kalibrasi KPI Aktual", "Bandingkan asesmen awal dengan performa setelah onboarding", Icons.Rounded.Science, onCalibration) }
            }
            item { EnterpriseMenu("Perbandingan Peserta", "Bandingkan hingga lima profil dan skor", Icons.Rounded.CompareArrows, onCompare) }
            if (user?.parsedRole == UserRole.ADMIN) {
                item { EnterpriseMenu("Audit Trail", "Jejak login, perubahan data, ekspor, dan restore", Icons.Rounded.History, onAudit) }
            }
            item { EnterpriseMenu("Security Center", "PIN, fingerprint/face unlock, auto-lock, dan kebijakan ujian", Icons.Rounded.Security, onSecurity) }
        }
    }
}

@Composable private fun EnterpriseMenu(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, style = MaterialTheme.typography.bodySmall) }; Icon(Icons.Rounded.ChevronRight, null) } }
}

@Composable
fun UserManagementScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val users by vm.users.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("Manajemen Pengguna") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }, actions = { IconButton(onClick = { show = true }) { Icon(Icons.Rounded.PersonAdd, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (message.isNotBlank()) item { Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary) }
            items(users, key = { it.id }) { user ->
                ListItem(headlineContent = { Text(user.displayName) }, supportingContent = { Text("@${user.username} • ${user.parsedRole.label} • ${if (user.active) "Aktif" else "Nonaktif"}") }, leadingContent = { Icon(Icons.Rounded.AccountCircle, null) }, trailingContent = { if (user.role != UserRole.ADMIN.name) Switch(checked = user.active, onCheckedChange = { vm.toggleUser(user) { message = it } }) })
                HorizontalDivider()
            }
        }
    }
    if (show) UserDialog(onDismiss = { show = false }) { name, username, role, pin -> vm.createUser(name, username, role, pin, onSuccess = { show = false; message = "Pengguna berhasil dibuat." }, onError = { message = it }) }
}

@Composable private fun UserDialog(onDismiss: () -> Unit, onSave: (String, String, UserRole, String) -> Unit) {
    var name by remember { mutableStateOf("") }; var username by remember { mutableStateOf("") }; var pin by remember { mutableStateOf("") }; var role by remember { mutableStateOf(UserRole.COMPANY_HRD) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Tambah Pengguna") }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true)
        OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true)
        OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("PIN 6–12 angka") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(UserRole.COMPANY_HRD, UserRole.ADMIN).forEach { item -> FilterChip(selected = role == item, onClick = { role = item }, label = { Text(item.label) }) } }
    } }, confirmButton = { Button(onClick = { onSave(name, username, role, pin) }, enabled = name.isNotBlank() && username.isNotBlank() && pin.length >= 6) { Text("Simpan") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } })
}

@Composable
fun PackagesScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val packages by vm.packages.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<AssessmentPackageEntity?>(null) }
    var show by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("Paket Asesmen") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }, actions = { IconButton(onClick = { editing = null; show = true }) { Icon(Icons.Rounded.Add, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (message.isNotBlank()) item { Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary) }
            if (packages.isEmpty()) item { Text("Belum ada paket asesmen.", Modifier.padding(20.dp)) }
            items(packages, key = { it.id }) { item ->
                Card(Modifier.padding(horizontal = 16.dp, vertical = 7.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row { Column(Modifier.weight(1f)) { Text(item.name, fontWeight = FontWeight.Bold); Text(item.description); Text("Modul: ${item.moduleList().mapNotNull { AssessmentType.fromStored(it)?.label }.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall); Text("${item.timeLimitMinutes} menit • Minimum ${item.minimumScore} • ${if (item.active) "Aktif" else "Nonaktif"}", style = MaterialTheme.typography.bodySmall) }; IconButton(onClick = { editing = item; show = true }) { Icon(Icons.Rounded.Edit, null) }; if (currentUser?.parsedRole != UserRole.CANDIDATE) IconButton(onClick = { vm.deletePackage(item) { message = it } }) { Icon(Icons.Rounded.Delete, null) } }
                    }
                }
            }
        }
    }
    if (show) PackageDialog(editing, onDismiss = { show = false }) { name, desc, modules, time, min, instructions, active -> vm.savePackage(editing, name, desc, modules, time, min, instructions, active, onSuccess = { show = false; message = "Paket disimpan." }, onError = { message = it }) }
}

@Composable private fun PackageDialog(existing: AssessmentPackageEntity?, onDismiss: () -> Unit, onSave: (String, String, Set<String>, Int, Int, String, Boolean) -> Unit) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }; var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }; var modules by remember(existing) { mutableStateOf(existing?.moduleList()?.mapNotNull { AssessmentType.fromStored(it)?.name }?.toSet() ?: setOf(AssessmentType.WP16.name)) }; var time by remember(existing) { mutableIntStateOf(existing?.timeLimitMinutes ?: 60) }; var min by remember(existing) { mutableIntStateOf(existing?.minimumScore ?: 0) }; var instructions by remember(existing) { mutableStateOf(existing?.instructions.orEmpty()) }; var active by remember(existing) { mutableStateOf(existing?.active ?: true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (existing == null) "Paket Baru" else "Edit Paket") }, text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { OutlinedTextField(name, { name = it }, label = { Text("Nama paket") }) }
        item { OutlinedTextField(desc, { desc = it }, label = { Text("Deskripsi") }) }
        item { Text("Modul", fontWeight = FontWeight.Bold); FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { AssessmentType.entries.forEach { type -> FilterChip(selected = modules.contains(type.name), onClick = { modules = if (modules.contains(type.name)) modules - type.name else modules + type.name }, label = { Text(type.label) }) } } }
        item { Text("Batas waktu: $time menit"); Slider(value = time.toFloat(), onValueChange = { time = it.toInt() }, valueRange = 5f..240f, steps = 46) }
        item { Text("Nilai minimum: $min"); Slider(value = min.toFloat(), onValueChange = { min = it.toInt() }, valueRange = 0f..100f, steps = 19) }
        item { OutlinedTextField(instructions, { instructions = it }, label = { Text("Instruksi") }, minLines = 2) }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Paket aktif"); Switch(active, { active = it }) } }
    } }, confirmButton = { Button(onClick = { onSave(name, desc, modules, time, min, instructions, active) }, enabled = name.isNotBlank() && modules.isNotEmpty()) { Text("Simpan") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } })
}

@Composable
fun ComparisonScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val participants by vm.participants.collectAsStateWithLifecycle(); val results by vm.results.collectAsStateWithLifecycle(); var selected by remember { mutableStateOf(setOf<Long>()) }
    Scaffold(topBar = { TopAppBar(title = { Text("Perbandingan Peserta") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Pilih maksimal lima peserta. Kepribadian tidak diranking; tabel hanya membantu validasi lintas bukti.") }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { participants.forEach { person -> FilterChip(selected = selected.contains(person.id), onClick = { selected = selected.toMutableSet().apply { if (contains(person.id)) remove(person.id) else if (size < 5) add(person.id) }.toSet() }, label = { Text(person.name) }) } } }
            items(participants.filter { selected.contains(it.id) }) { person ->
                val latest = results.filter { it.participantId == person.id }.groupBy { it.type }.mapValues { it.value.maxByOrNull(AssessmentResultEntity::completedAt) }
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(person.name, fontWeight = FontWeight.Bold); Text("${person.position} • ${person.batch}"); Spacer(Modifier.height(8.dp)); AssessmentType.entries.forEach { type -> val result = latest[type.name]; Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(type.label); Text(result?.summary ?: "Belum ada") } } } }
            }
        }
    }
}

@Composable
fun AuditScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val logs by vm.auditLogs.collectAsStateWithLifecycle(); var query by remember { mutableStateOf("") }
    Scaffold(topBar = { TopAppBar(title = { Text("Audit Trail") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { OutlinedTextField(query, { query = it }, label = { Text("Cari aktor atau aksi") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, modifier = Modifier.padding(16.dp).fillMaxWidth(), singleLine = true) }
            items(logs.filter { query.isBlank() || it.actor.contains(query, true) || it.action.contains(query, true) || it.entityType.contains(query, true) }, key = { it.id }) { log ->
                ListItem(headlineContent = { Text("${log.action} • ${log.entityType}") }, supportingContent = { Text("${log.actor} (${log.role})\n${log.details}\n${SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale("id")).format(Date(log.timestamp))}") }, leadingContent = { Icon(Icons.Rounded.History, null) }); HorizontalDivider()
            }
        }
    }
}
