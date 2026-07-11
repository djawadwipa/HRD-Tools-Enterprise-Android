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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.AssessmentResultEntity
import id.djawa.hrdtools.data.ParticipantEntity
import id.djawa.hrdtools.data.UserRole
import id.djawa.hrdtools.domain.AssessmentType
import id.djawa.hrdtools.util.ReportExporter

@Composable
fun ReportsScreen(vm: HrdViewModel) {
    val results by vm.results.collectAsStateWithLifecycle()
    val participants by vm.participants.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val companyName by vm.settings.companyName.collectAsStateWithLifecycle(initialValue = "Sinergi HRD Enterprise")
    val assessorName by vm.settings.assessorName.collectAsStateWithLifecycle(initialValue = "")
    val candidateMode = currentUser?.parsedRole == UserRole.CANDIDATE

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            ScreenHeader(
                if (candidateMode) "Hasil Saya" else "Laporan",
                if (candidateMode) "Ringkasan hasil yang diizinkan untuk akun kandidat." else "Ekspor PDF, CSV, JSON, cetak, dan bagikan hasil."
            )
        }
        if (results.isEmpty()) {
            item { Text("Belum ada hasil asesmen.", Modifier.padding(20.dp)) }
        }
        items(results, key = { it.id }) { result ->
            participants.firstOrNull { it.id == result.participantId }?.let { participant ->
                ReportRow(
                    participant = participant,
                    result = result,
                    companyName = companyName,
                    assessorName = assessorName,
                    canDelete = currentUser?.parsedRole != UserRole.CANDIDATE,
                    canExport = currentUser?.parsedRole != UserRole.CANDIDATE,
                    limited = candidateMode,
                    onDelete = { vm.deleteResult(result) }
                )
            }
        }
    }
}

@Composable
private fun ReportRow(
    participant: ParticipantEntity,
    result: AssessmentResultEntity,
    companyName: String,
    assessorName: String,
    canDelete: Boolean,
    canExport: Boolean,
    limited: Boolean,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }
    var pendingCsv by remember { mutableStateOf<ByteArray?>(null) }
    var pendingJson by remember { mutableStateOf<ByteArray?>(null) }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { target -> pendingPdf?.let { ReportExporter.write(context, target, it) } }
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { target -> pendingCsv?.let { ReportExporter.write(context, target, it) } }
    }
    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { target -> pendingJson?.let { ReportExporter.write(context, target, it) } }
    }

    Card(
        Modifier
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${AssessmentType.displayLabel(result.type, result.isLegacy)} • ${result.summary}",
                style = MaterialTheme.typography.titleMedium
            )
            Text("${participant.name} • ${participant.position}")
            if (limited) {
                Text("Skor: ${result.score.toInt()} • ${result.summary}", style = MaterialTheme.typography.bodyMedium)
                Text("Detail interpretasi lengkap tersedia melalui HRD perusahaan.", style = MaterialTheme.typography.bodySmall)
            } else {
                Text(result.details, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            if (canExport || canDelete) Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canExport) IconButton(
                    onClick = {
                        pendingPdf = ReportExporter.pdf(context, participant, result, companyName, assessorName)
                        pdfLauncher.launch("Sinergi-HRD-${participant.code}-${result.type}.pdf")
                    }
                ) { Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF") }

                IconButton(
                    onClick = {
                        pendingCsv = ReportExporter.csv(participant, result)
                        csvLauncher.launch("Sinergi-HRD-${participant.code}-${result.type}.csv")
                    }
                ) { Icon(Icons.Rounded.TableView, contentDescription = "Export CSV") }

                IconButton(
                    onClick = {
                        pendingJson = ReportExporter.json(participant, result, companyName, assessorName)
                        jsonLauncher.launch("Sinergi-HRD-${participant.code}-${result.type}.json")
                    }
                ) { Icon(Icons.Rounded.DataObject, contentDescription = "Export JSON") }

                IconButton(onClick = { ReportExporter.print(context, participant, result, companyName, assessorName) }) {
                    Icon(Icons.Rounded.Print, contentDescription = "Cetak")
                }
                IconButton(onClick = { ReportExporter.sharePdf(context, participant, result, companyName, assessorName) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan")
                }
                Spacer(Modifier.weight(1f))
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus")
                    }
                }
            }
        }
    }
}
