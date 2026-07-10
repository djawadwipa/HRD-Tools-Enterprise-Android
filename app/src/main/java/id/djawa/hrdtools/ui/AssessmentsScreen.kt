package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.UserRole
import id.djawa.hrdtools.domain.AssessmentType

@Composable
fun AssessmentsScreen(
    vm: HrdViewModel,
    onOpen: (AssessmentType, Long) -> Unit,
    onPackage: (Long, Long) -> Unit
) {
    val people by vm.participants.collectAsStateWithLifecycle()
    val packages by vm.packages.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val strictMode by vm.settings.examStrictMode.collectAsStateWithLifecycle(initialValue = true)
    var selected by rememberSaveable { mutableLongStateOf(0L) }

    LaunchedEffect(people) {
        if (selected == 0L && people.isNotEmpty()) selected = people.first().id
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item { ScreenHeader("Asesmen", "Pilih peserta, tes individual, atau paket Sinergi Enterprise.") }
        item {
            Card(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.secondary)
                    Column {
                        Text(if (strictMode) "Mode Ujian Ketat Aktif" else "Mode Ujian Standar", style = MaterialTheme.typography.titleMedium)
                        Text("Timer mulai saat tes dibuka. Back, pindah aplikasi, dan paste dicatat sesuai kebijakan Admin.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        when {
            user?.role == UserRole.VIEWER.name -> item {
                Card(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Mode Viewer hanya dapat membaca laporan dan perbandingan.", Modifier.padding(18.dp))
                }
            }
            people.isEmpty() -> item {
                Card(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Tambahkan peserta terlebih dahulu melalui menu Peserta.", Modifier.padding(18.dp))
                }
            }
            else -> {
                item {
                    Text("Peserta", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(people, key = { it.id }) { person ->
                            FilterChip(
                                selected = selected == person.id,
                                onClick = { selected = person.id },
                                label = { Text(person.name.ifBlank { person.code.ifBlank { "Peserta" } }) }
                            )
                        }
                    }
                }
                item { Text("Paket Enterprise", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium) }
                if (packages.none { it.active }) {
                    item {
                        Card(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                            Text("Belum ada paket aktif. Admin dapat membuatnya melalui Enterprise Center.", Modifier.padding(16.dp))
                        }
                    }
                } else {
                    items(packages.filter { it.active }, key = { it.id }) { pack ->
                        Card(onClick = { onPackage(pack.id, selected) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(pack.name, style = MaterialTheme.typography.titleMedium)
                                Text(pack.description)
                                Text("${pack.moduleList().joinToString(" • ")} • ${pack.timeLimitMinutes} menit", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item { Text("Tes Individual", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium) }
                items(AssessmentType.entries) { type -> AssessmentCard(type, onClick = { onOpen(type, selected) }) }
            }
        }
    }
}

@Composable
private fun AssessmentCard(type: AssessmentType, onClick: () -> Unit) {
    val icon: ImageVector = when (type) {
        AssessmentType.MBTI -> Icons.Rounded.Psychology
        AssessmentType.DISC -> Icons.Rounded.Groups
        AssessmentType.IQ -> Icons.Rounded.Extension
        AssessmentType.TYPING -> Icons.Rounded.Keyboard
    }
    Card(onClick = onClick, Modifier.padding(horizontal = 16.dp, vertical = 7.dp).fillMaxWidth()) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(icon, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(type.label, style = MaterialTheme.typography.titleMedium)
                Text(type.minutes, style = MaterialTheme.typography.bodySmall)
                Text(
                    when (type) {
                        AssessmentType.MBTI -> "32 pernyataan orisinal • timer 10 menit"
                        AssessmentType.DISC -> "24 indikator perilaku • timer 8 menit"
                        AssessmentType.IQ -> "20 soal penalaran • timer 15 menit"
                        AssessmentType.TYPING -> "WPM, CPM, akurasi • timer 60 detik"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Icon(Icons.Rounded.ChevronRight, null)
        }
    }
}
