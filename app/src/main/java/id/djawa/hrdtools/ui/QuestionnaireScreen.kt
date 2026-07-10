@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.*

@Composable
fun QuestionnaireScreen(
    vm: HrdViewModel,
    type: AssessmentType,
    participantId: Long,
    onBack: () -> Unit
) {
    val size = when (type) {
        AssessmentType.MBTI -> QuestionBank.mbti.size
        AssessmentType.DISC -> QuestionBank.disc.size
        AssessmentType.IQ -> QuestionBank.iq.size
        AssessmentType.TYPING -> 0
    }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var answers by rememberSaveable(type.name) { mutableStateOf(List(size) { -1 }) }
    var resultTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var resultDetails by rememberSaveable { mutableStateOf("") }
    var resultBars by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var confirmExit by remember { mutableStateOf(false) }

    BackHandler(enabled = resultTitle == null) { confirmExit = true }

    if (resultTitle != null) {
        ResultScreen(type.label, resultTitle!!, resultDetails, resultBars, onBack)
        return
    }

    val answered = answers.count { it >= 0 }
    val complete = answered == size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(type.label) },
                navigationIcon = {
                    IconButton(onClick = { confirmExit = true }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(20.dp)
        ) {
            LinearProgressIndicator(
                progress = { (index + 1) / size.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Pertanyaan ${index + 1} dari $size • $answered terjawab",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(22.dp))
            Card(Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(Modifier.padding(20.dp)) {
                    item {
                        val text = when (type) {
                            AssessmentType.MBTI -> QuestionBank.mbti[index].text
                            AssessmentType.DISC -> QuestionBank.disc[index].text
                            AssessmentType.IQ -> QuestionBank.iq[index].text
                            AssessmentType.TYPING -> ""
                        }
                        Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(24.dp))

                        if (type == AssessmentType.IQ) {
                            QuestionBank.iq[index].options.forEachIndexed { opt, label ->
                                FilterChip(
                                    selected = answers[index] == opt,
                                    onClick = {
                                        answers = answers.toMutableList().also { it[index] = opt }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                        } else {
                            val max = if (type == AssessmentType.MBTI) 7 else 5
                            (1..max).forEach { value ->
                                val label = if (type == AssessmentType.MBTI) {
                                    when (value) {
                                        1 -> "1 • Sangat tidak sesuai"
                                        4 -> "4 • Netral"
                                        7 -> "7 • Sangat sesuai"
                                        else -> value.toString()
                                    }
                                } else {
                                    when (value) {
                                        1 -> "1 • Sangat tidak sesuai"
                                        3 -> "3 • Netral"
                                        5 -> "5 • Sangat sesuai"
                                        else -> value.toString()
                                    }
                                }
                                FilterChip(
                                    selected = answers[index] == value,
                                    onClick = {
                                        answers = answers.toMutableList().also { it[index] = value }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { index = (index - 1).coerceAtLeast(0) },
                    enabled = index > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Sebelumnya") }

                Button(
                    onClick = {
                        if (index < size - 1) {
                            index++
                        } else if (complete) {
                            when (type) {
                                AssessmentType.MBTI -> {
                                    val result = Scoring.mbti(QuestionBank.mbti, answers)
                                    resultTitle = result.type
                                    resultDetails = mbtiNarrative(result.type) +
                                        " Hasil ini adalah preferensi, bukan label kemampuan."
                                    resultBars = result.percentages
                                    vm.saveResult(
                                        participantId,
                                        "MBTI",
                                        result.percentages.values.average(),
                                        result.type,
                                        resultDetails
                                    )
                                }
                                AssessmentType.DISC -> {
                                    val result = Scoring.disc(QuestionBank.disc, answers)
                                    resultTitle = result.primary
                                    resultDetails = discNarrative(result.primary) +
                                        " Gunakan hasil bersama observasi perilaku aktual."
                                    resultBars = result.percentages
                                    vm.saveResult(
                                        participantId,
                                        "DISC",
                                        result.percentages.values.average(),
                                        result.primary,
                                        resultDetails
                                    )
                                }
                                AssessmentType.IQ -> {
                                    val result = Scoring.iq(QuestionBank.iq, answers)
                                    resultTitle = "Skor Penalaran ${result.first}"
                                    resultDetails = "Estimasi nonklinis. Skor tidak setara dengan pemeriksaan psikolog resmi."
                                    resultBars = result.second
                                    val categoryText = result.second.entries.joinToString { "${it.key} ${it.value}%" }
                                    vm.saveResult(
                                        participantId,
                                        "IQ",
                                        result.first.toDouble(),
                                        resultTitle!!,
                                        "$resultDetails • $categoryText"
                                    )
                                }
                                AssessmentType.TYPING -> Unit
                            }
                        }
                    },
                    enabled = answers[index] >= 0 && (index < size - 1 || complete),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (index < size - 1) "Berikutnya" else "Selesaikan")
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Keluar dari tes?") },
            text = { Text("Jawaban sesi ini belum disimpan sebagai hasil.") },
            confirmButton = { TextButton(onClick = onBack) { Text("Keluar") } },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) { Text("Lanjutkan tes") }
            }
        )
    }
}

@Composable
private fun ResultScreen(
    label: String,
    title: String,
    details: String,
    bars: Map<String, Int>,
    onBack: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text("Hasil $label", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Text(
                title,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            Text(details)
            Spacer(Modifier.height(24.dp))
            ScoreBars(bars)
            Spacer(Modifier.height(28.dp))
            Card {
                Text(
                    "Disclaimer: hasil bersifat indikatif, bukan diagnosis psikologis, dan tidak boleh menjadi satu-satunya dasar keputusan kerja.",
                    Modifier.padding(16.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Simpan & Kembali")
            }
        }
    }
}
