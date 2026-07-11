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
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val strictMode by vm.settings.examStrictMode.collectAsStateWithLifecycle(initialValue = true)
    val candidateMode = user?.parsedRole == UserRole.CANDIDATE
    var selected by rememberSaveable { mutableLongStateOf(0L) }

    LaunchedEffect(people, candidateMode) {
        if (people.isNotEmpty() && (selected == 0L || candidateMode)) selected = people.first().id
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                if (candidateMode) "Asesmen Saya" else "Asesmen",
                if (candidateMode) "Kerjakan hanya paket yang ditugaskan HRD kepada akun Anda." else "Pilih peserta, instrumen individual, atau paket Sinergi Enterprise."
            )
        }
        item {
            Card(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.secondary)
                    Column {
                        Text(if (strictMode) "Mode Ujian Ketat Aktif" else "Mode Ujian Standar", style = MaterialTheme.typography.titleMedium)
                        Text("Timer dan proctoring mengikuti kebijakan masing-masing instrumen.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (people.isEmpty()) {
            item {
                Card(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text(if (candidateMode) "Akun belum terhubung ke data kandidat. Hubungi HRD." else "Tambahkan peserta terlebih dahulu melalui menu Kandidat.", Modifier.padding(18.dp))
                }
            }
            return@LazyColumn
        }

        if (!candidateMode) {
            item {
                Text("Kandidat", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium)
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(people, key = { it.id }) { person ->
                        FilterChip(
                            selected = selected == person.id,
                            onClick = { selected = person.id },
                            label = { Text(person.name.ifBlank { person.code.ifBlank { "Kandidat" } }) }
                        )
                    }
                }
            }
        } else {
            item {
                val person = people.first()
                ListItem(
                    headlineContent = { Text(person.name) },
                    supportingContent = { Text("${person.code} • ${person.position.ifBlank { "Posisi belum diisi" }}") },
                    leadingContent = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) }
                )
            }
        }

        item { Text(if (candidateMode) "Paket Ditugaskan" else "Paket Enterprise", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium) }
        val visiblePackages = packages.filter { it.active }
        if (visiblePackages.isEmpty()) {
            item {
                Card(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                    Text(if (candidateMode) "Belum ada paket yang ditugaskan. Hubungi HRD perusahaan." else "Belum ada paket aktif. Buat paket melalui Enterprise Center.", Modifier.padding(16.dp))
                }
            }
        } else {
            items(visiblePackages, key = { it.id }) { pack ->
                val assignment = assignments.firstOrNull { it.packageId == pack.id && it.participantId == selected }
                Card(onClick = { onPackage(pack.id, selected) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(pack.name, style = MaterialTheme.typography.titleMedium)
                        Text(pack.description)
                        Text(
                            "${pack.moduleList().mapNotNull { AssessmentType.fromStored(it)?.label }.joinToString(" • ")} • ${pack.timeLimitMinutes} menit",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (candidateMode) {
                            Text("Status: ${assignment?.status ?: "ASSIGNED"}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (!candidateMode) {
            item { Text("Tes Individual", Modifier.padding(20.dp, 18.dp, 20.dp, 8.dp), style = MaterialTheme.typography.titleMedium) }
            items(AssessmentType.entries) { type -> AssessmentCard(type, onClick = { onOpen(type, selected) }) }
        } else {
            item {
                Card(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Modul individual tidak ditampilkan kepada kandidat. Semua akses tes berasal dari paket yang telah ditugaskan HRD.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AssessmentCard(type: AssessmentType, onClick: () -> Unit) {
    val icon: ImageVector = when (type) {
        AssessmentType.WP16 -> Icons.Rounded.Psychology
        AssessmentType.WBS4 -> Icons.Rounded.Groups
        AssessmentType.REASONING -> Icons.Rounded.Extension
        AssessmentType.SPEED_ACCURACY -> Icons.Rounded.Speed
    }
    Card(onClick = onClick, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                val detail = when (type) {
                    AssessmentType.WP16 -> "64 pernyataan • 4 dimensi bipolar + 2 indeks"
                    AssessmentType.WBS4 -> "64 pernyataan • gaya H, R, S, dan K"
                    AssessmentType.REASONING -> "40 soal • 5 dimensi penalaran"
                    AssessmentType.SPEED_ACCURACY -> "159 butir aktif + 10 latihan"
                }
                Text(type.label, style = MaterialTheme.typography.titleMedium)
                Text(type.minutes, style = MaterialTheme.typography.bodySmall)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Rounded.ChevronRight, null)
        }
    }
}
