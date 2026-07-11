@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.AssessmentType

@Composable
fun PackageRunnerScreen(vm: HrdViewModel, packageId: Long, participantId: Long, onBack: () -> Unit, onOpen: (AssessmentType, Long) -> Unit) {
    val packages by vm.packages.collectAsStateWithLifecycle(); val participants by vm.participants.collectAsStateWithLifecycle(); val results by vm.results.collectAsStateWithLifecycle(); val assignments by vm.assignments.collectAsStateWithLifecycle()
    val pack = packages.firstOrNull { it.id == packageId }; val person = participants.firstOrNull { it.id == participantId }; val assignment = assignments.firstOrNull { it.packageId == packageId && it.participantId == participantId }
    Scaffold(topBar = { TopAppBar(title = { Text(pack?.name ?: "Paket Asesmen") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Peserta: ${person?.name ?: "-"}"); Text("Status: ${assignment?.status ?: "ASSIGNED"}"); Text(pack?.description.orEmpty()); if (!pack?.instructions.isNullOrBlank()) Text("Instruksi: ${pack?.instructions}"); Text("Batas waktu ${pack?.timeLimitMinutes ?: 0} menit • Nilai minimum ${pack?.minimumScore ?: 0}") }
            pack?.moduleList()?.forEach { module ->
                val type = runCatching { AssessmentType.fromStored(module) ?: error("Unsupported module: $module") }.getOrNull() ?: return@forEach
                val completed = results.any { it.participantId == participantId && it.type == module }
                item { Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(16.dp)) { Column(Modifier.weight(1f)) { Text(type.label); Text(if (completed) "Selesai" else "Belum dikerjakan", color = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }; Button(onClick = { onOpen(type, participantId) }) { Icon(Icons.Rounded.PlayArrow, null); Text(if (completed) "Ulangi" else "Mulai") } } } }
            }
        }
    }
}
