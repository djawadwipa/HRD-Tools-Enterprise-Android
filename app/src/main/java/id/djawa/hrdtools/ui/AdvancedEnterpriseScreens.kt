@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IntegrityDashboardScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val records by vm.integrityRecords.collectAsStateWithLifecycle()
    val events by vm.proctoringEvents.collectAsStateWithLifecycle()
    val participants by vm.participants.collectAsStateWithLifecycle()
    var selectedSession by remember { mutableStateOf<String?>(null) }
    val selectedEvents = events.filter { it.sessionId == selectedSession }.sortedBy { it.occurredAt }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Integritas & Proctoring") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Sistem mencatat kejadian teknis, bukan menuduh peserta. HR tetap wajib meninjau konteks sebelum mengambil keputusan.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard("Sesi", records.size.toString(), Modifier.weight(1f))
                    MetricCard("Valid", records.count { it.integrityStatus == "VALID" }.toString(), Modifier.weight(1f))
                    MetricCard("Review", records.count { it.integrityStatus == "REVIEW" }.toString(), Modifier.weight(1f))
                    MetricCard("Invalid", records.count { it.integrityStatus == "INVALID" }.toString(), Modifier.weight(1f))
                }
            }
            if (records.isEmpty()) item { Text("Belum ada sesi asesmen yang tercatat.") }
            items(records, key = { it.sessionId }) { record ->
                val participant = participants.firstOrNull { it.id == record.participantId }
                Card(
                    onClick = { selectedSession = if (selectedSession == record.sessionId) null else record.sessionId },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${record.assessmentType} • ${participant?.name ?: "Peserta"}", fontWeight = FontWeight.Bold)
                            IntegrityBadge(record.integrityStatus)
                        }
                        Text("Pindah aplikasi: ${record.backgroundCount} • Pelanggaran: ${record.violationCount}")
                        Text("Durasi di luar aplikasi: ${record.totalBackgroundDurationMs / 1_000} detik", style = MaterialTheme.typography.bodySmall)
                        Text(SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id")).format(Date(record.startedAt)), style = MaterialTheme.typography.bodySmall)
                        if (selectedSession == record.sessionId) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            if (selectedEvents.isEmpty()) Text("Tidak ada event tambahan.")
                            selectedEvents.forEach { event ->
                                Text("• ${event.eventType} — soal ${event.questionIndex + 1} — ${event.durationMs / 1_000} dtk", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntegrityBadge(status: String) {
    val color = when (status) {
        "VALID" -> MaterialTheme.colorScheme.tertiary
        "INVALID" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.secondary
    }
    Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
        Text(status, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun OperationalInsightScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val participants by vm.participants.collectAsStateWithLifecycle()
    val roles by vm.roleTemplates.collectAsStateWithLifecycle()
    val kpis by vm.kpiDefinitions.collectAsStateWithLifecycle()
    val results by vm.operationalFitResults.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    var participantId by remember { mutableLongStateOf(0L) }
    var roleId by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf("") }
    var calculated by remember { mutableStateOf<OperationalFitResultEntity?>(null) }
    var editWeights by remember { mutableStateOf(false) }

    LaunchedEffect(participants, roles) {
        if (participantId == 0L) participantId = participants.firstOrNull()?.id ?: 0L
        if (roleId == 0L) roleId = roles.firstOrNull()?.id ?: 0L
    }

    val currentKpis = kpis.filter { it.roleTemplateId == roleId }
    val latest = calculated ?: results.firstOrNull { it.participantId == participantId && it.roleTemplateId == roleId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Operational Fit Insight") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pemetaan asesmen ke konteks operasional", style = MaterialTheme.typography.titleLarge)
                        Text("Indikator ini bukan keputusan diterima/ditolak. Kepribadian dibatasi sebagai konteks perilaku dan harus divalidasi dengan bukti kerja.")
                        Text("Pilih peserta", fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            participants.forEach { person ->
                                FilterChip(selected = participantId == person.id, onClick = { participantId = person.id; calculated = null }, label = { Text(person.name) })
                            }
                        }
                        Text("Pilih template posisi", fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            roles.filter { it.active }.forEach { role ->
                                FilterChip(selected = roleId == role.id, onClick = { roleId = role.id; calculated = null }, label = { Text(role.name) })
                            }
                        }
                        Button(
                            onClick = {
                                vm.calculateOperationalFit(
                                    participantId,
                                    roleId,
                                    onResult = { calculated = it; message = "Insight dihitung dan disimpan." },
                                    onError = { message = it }
                                )
                            },
                            enabled = participantId > 0 && roleId > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Rounded.Analytics, null); Spacer(Modifier.width(8.dp)); Text("Hitung Indikator Keselarasan") }
                    }
                }
            }
            if (message.isNotBlank()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
            latest?.let { fit ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Indikator Keselarasan Peran", style = MaterialTheme.typography.titleMedium)
                            Text("${fit.score}/100", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                            Text(fit.status, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(progress = { fit.score / 100f }, modifier = Modifier.fillMaxWidth())
                            Text(fit.metricBreakdown)
                            Text(fit.rationale, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bobot KPI template", style = MaterialTheme.typography.titleMedium)
                    if (user?.parsedRole == UserRole.ADMIN) TextButton(onClick = { editWeights = !editWeights }) { Text(if (editWeights) "Selesai" else "Atur Bobot") }
                }
            }
            items(currentKpis, key = { it.id }) { kpi ->
                var localWeight by remember(kpi.id, kpi.weight) { mutableIntStateOf(kpi.weight) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(kpi.name, fontWeight = FontWeight.SemiBold)
                            Text("$localWeight%")
                        }
                        Text(kpi.metricKey, style = MaterialTheme.typography.bodySmall)
                        if (editWeights && user?.parsedRole == UserRole.ADMIN) {
                            Slider(value = localWeight.toFloat(), onValueChange = { localWeight = it.toInt() }, valueRange = 0f..100f)
                            Button(onClick = { vm.saveKpi(kpi.copy(weight = localWeight), { message = "Bobot ${kpi.name} disimpan." }, { message = it }) }) { Text("Simpan Bobot") }
                        }
                    }
                }
            }
            item {
                Text("Catatan: jumlah bobot efektif dihitung dari metrik yang tersedia. Kekurangan data selalu ditampilkan dan tidak disembunyikan.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun CompensationDesignerScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val roles by vm.roleTemplates.collectAsStateWithLifecycle()
    val scenarios by vm.compensationScenarios.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    var roleId by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(roles) { if (roleId == 0L) roleId = roles.firstOrNull()?.id ?: 0L }
    val base = scenarios.firstOrNull { it.roleTemplateId == roleId }
    var fixed by remember(roleId, base?.id) { mutableIntStateOf(base?.fixedPercent ?: 70) }
    var individual by remember(roleId, base?.id) { mutableIntStateOf(base?.individualVariablePercent ?: 10) }
    var team by remember(roleId, base?.id) { mutableIntStateOf(base?.teamVariablePercent ?: 10) }
    var quality by remember(roleId, base?.id) { mutableIntStateOf(base?.qualityGatePercent ?: 5) }
    var safety by remember(roleId, base?.id) { mutableIntStateOf(base?.safetyGatePercent ?: 5) }
    var profit by remember(roleId, base?.id) { mutableIntStateOf(base?.profitSharePercent ?: 0) }
    val total = fixed + individual + team + quality + safety + profit

    Scaffold(topBar = { TopAppBar(title = { Text("Desain Komisi & Profit-Sharing") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Kepribadian tidak boleh menentukan upah. Skenario ini memakai kendali atas hasil, kerja individu/tim, kualitas, keselamatan, margin, dan kepatuhan sebagai dasar desain.")
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roles.forEach { role -> FilterChip(selected = roleId == role.id, onClick = { roleId = role.id }, label = { Text(role.name) }) }
                }
            }
            item { PercentSlider("Gaji tetap", fixed) { fixed = it } }
            item { PercentSlider("Variabel individu", individual) { individual = it } }
            item { PercentSlider("Bonus tim", team) { team = it } }
            item { PercentSlider("Quality gate", quality) { quality = it } }
            item { PercentSlider("Safety gate", safety) { safety = it } }
            item { PercentSlider("Profit-sharing", profit) { profit = it } }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Total: $total%", style = MaterialTheme.typography.titleLarge, color = if (total == 100) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
                        Text("Pastikan transaksi batal, retur, diskon, kualitas, keselamatan, dan periode perhitungan dijelaskan transparan.")
                        Button(
                            onClick = {
                                vm.saveCompensationScenario(
                                    CompensationScenarioEntity(
                                        id = base?.id ?: 0,
                                        roleTemplateId = roleId,
                                        name = "Skenario ${roles.firstOrNull { it.id == roleId }?.name ?: "Posisi"}",
                                        fixedPercent = fixed,
                                        individualVariablePercent = individual,
                                        teamVariablePercent = team,
                                        qualityGatePercent = quality,
                                        safetyGatePercent = safety,
                                        profitSharePercent = profit,
                                        notes = "Rancangan awal; wajib ditinjau Finance, HR, Legal, dan pimpinan operasional."
                                    ),
                                    { message = "Skenario kompensasi disimpan." },
                                    { message = it }
                                )
                            },
                            enabled = total == 100 && roleId > 0 && user?.parsedRole == UserRole.ADMIN,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Simpan Skenario") }
                        if (user?.parsedRole != UserRole.ADMIN) Text("Hanya Admin yang dapat menyimpan skenario.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (message.isNotBlank()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun PercentSlider(label: String, value: Int, onValue: (Int) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Text("$value%") }
            Slider(value = value.toFloat(), onValueChange = { onValue(it.toInt()) }, valueRange = 0f..100f)
        }
    }
}

@Composable
fun PerformanceCalibrationScreen(vm: HrdViewModel, onBack: () -> Unit) {
    val participants by vm.participants.collectAsStateWithLifecycle()
    val roles by vm.roleTemplates.collectAsStateWithLifecycle()
    val performance by vm.employeePerformance.collectAsStateWithLifecycle()
    val calibrations by vm.modelCalibrations.collectAsStateWithLifecycle()
    var participantId by remember { mutableLongStateOf(0L) }
    var roleId by remember { mutableLongStateOf(0L) }
    var period by remember { mutableStateOf("Bulan 1") }
    var kpi by remember { mutableIntStateOf(70) }
    var quality by remember { mutableIntStateOf(70) }
    var safety by remember { mutableIntStateOf(100) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(participants, roles) {
        if (participantId == 0L) participantId = participants.firstOrNull()?.id ?: 0L
        if (roleId == 0L) roleId = roles.firstOrNull()?.id ?: 0L
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Kalibrasi KPI Aktual") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Masukkan kinerja aktual setelah onboarding. Sistem tidak mengklaim korelasi sebelum tersedia minimal lima pasangan data yang sebanding.") }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { participants.forEach { FilterChip(participantId == it.id, { participantId = it.id }, label = { Text(it.name) }) } } }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { roles.forEach { FilterChip(roleId == it.id, { roleId = it.id }, label = { Text(it.name) }) } } }
            item { OutlinedTextField(period, { period = it.take(50) }, label = { Text("Periode") }, modifier = Modifier.fillMaxWidth()) }
            item { ScoreSlider("Skor KPI", kpi) { kpi = it } }
            item { ScoreSlider("Skor Kualitas", quality) { quality = it } }
            item { ScoreSlider("Skor Keselamatan", safety) { safety = it } }
            item {
                Button(
                    onClick = {
                        vm.saveEmployeePerformance(
                            EmployeePerformanceEntity(participantId = participantId, roleTemplateId = roleId, periodLabel = period, kpiScore = kpi, qualityScore = quality, safetyScore = safety),
                            { message = "KPI aktual disimpan." },
                            { message = it }
                        )
                    },
                    enabled = participantId > 0 && roleId > 0 && period.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Simpan Kinerja Aktual") }
            }
            item {
                OutlinedButton(
                    onClick = { vm.calibrateRole(roleId, { message = "${it.correlationSummary}. ${it.recommendation}" }, { message = it }) },
                    enabled = roleId > 0,
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Rounded.Science, null); Spacer(Modifier.width(8.dp)); Text("Jalankan Kalibrasi Internal") }
            }
            if (message.isNotBlank()) item { Card { Text(message, Modifier.padding(16.dp)) } }
            item { Text("Data terbaru", style = MaterialTheme.typography.titleMedium) }
            items(performance.take(10), key = { it.id }) { item ->
                val person = participants.firstOrNull { it.id == item.participantId }
                val role = roles.firstOrNull { it.id == item.roleTemplateId }
                ListItem(
                    headlineContent = { Text("${person?.name ?: "Peserta"} • ${item.periodLabel}") },
                    supportingContent = { Text("${role?.name ?: "Posisi"} • KPI ${item.kpiScore} • Quality ${item.qualityScore} • Safety ${item.safetyScore}") }
                )
                HorizontalDivider()
            }
            calibrations.firstOrNull { it.roleTemplateId == roleId }?.let { calibration ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Kalibrasi terakhir", fontWeight = FontWeight.Bold)
                            Text("Sampel: ${calibration.sampleSize}")
                            Text(calibration.correlationSummary)
                            Text(calibration.recommendation)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreSlider(label: String, value: Int, onValue: (Int) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Text(value.toString()) }
            Slider(value = value.toFloat(), onValueChange = { onValue(it.toInt()) }, valueRange = 0f..100f)
        }
    }
}
