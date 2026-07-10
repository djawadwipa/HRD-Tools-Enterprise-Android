@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.R
import id.djawa.hrdtools.data.AssessmentIntegrityEntity
import id.djawa.hrdtools.domain.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

@Composable
fun QuestionnaireScreen(
    vm: HrdViewModel,
    type: AssessmentType,
    participantId: Long,
    onBack: () -> Unit
) {
    require(type != AssessmentType.TYPING)
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val maxViolations by vm.settings.examMaxViolations.collectAsState(initial = 3)
    val strictMode by vm.settings.examStrictMode.collectAsState(initial = true)

    val durationSeconds = when (type) {
        AssessmentType.MBTI -> 10 * 60
        AssessmentType.DISC -> 8 * 60
        AssessmentType.IQ -> 15 * 60
        AssessmentType.TYPING -> 60
    }

    fun remainingSecondsFor(active: AssessmentIntegrityEntity): Int {
        val elapsedNow = SystemClock.elapsedRealtime()
        val remainingMs = IntegrityPolicy.remainingMillis(
            wallDeadlineAt = active.deadlineAt,
            elapsedStartedAt = active.startedElapsedMs,
            elapsedDeadlineAt = active.deadlineElapsedMs,
            wallNow = System.currentTimeMillis(),
            elapsedNow = elapsedNow
        )
        return ceil(remainingMs / 1000.0).toInt()
    }

    var session by remember { mutableStateOf<AssessmentIntegrityEntity?>(null) }
    var deadlineAt by rememberSaveable { mutableLongStateOf(0L) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(durationSeconds) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var resultTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var resultDetails by rememberSaveable { mutableStateOf("") }
    var resultBars by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var lockedDialog by remember { mutableStateOf(false) }
    var violationMessage by remember { mutableStateOf("") }
    var finishing by remember { mutableStateOf(false) }
    var backgrounded by remember { mutableStateOf(false) }

    LaunchedEffect(type, participantId) {
        val prepared = vm.prepareAssessmentSession(participantId, type.name, durationSeconds)
        session = prepared
        deadlineAt = prepared.deadlineAt
        remainingSeconds = remainingSecondsFor(prepared)
        index = prepared.currentQuestion.coerceAtLeast(0)
    }

    val seed = session?.randomSeed ?: 0L
    val mbtiQuestions = remember(seed) {
        if (seed == 0L) QuestionBank.mbti else QuestionBank.mbti.shuffled(Random(seed))
    }
    val discQuestions = remember(seed) {
        if (seed == 0L) QuestionBank.disc else QuestionBank.disc.shuffled(Random(seed xor 0x51A7L))
    }
    val iqQuestions = remember(seed) {
        val random = Random(seed xor 0x1A2B3C4DL)
        val questions = if (seed == 0L) QuestionBank.iq else QuestionBank.iq.shuffled(random)
        questions.map { question ->
            val indexed = question.options.mapIndexed { optionIndex, label -> optionIndex to label }.shuffled(random)
            val newCorrect = indexed.indexOfFirst { it.first == question.correctIndex }
            question.copy(options = indexed.map { it.second }, correctIndex = newCorrect)
        }
    }
    val size = when (type) {
        AssessmentType.MBTI -> mbtiQuestions.size
        AssessmentType.DISC -> discQuestions.size
        AssessmentType.IQ -> iqQuestions.size
        AssessmentType.TYPING -> 0
    }
    var answers by rememberSaveable(type.name, size) { mutableStateOf(List(size) { -1 }) }
    if (index >= size && size > 0) index = size - 1

    suspend fun submitAssessment(reason: String) {
        val active = session ?: return
        if (finishing || resultTitle != null) return
        finishing = true
        vm.recordQuestionClosed(active.sessionId, index)
        val integrity = vm.completeAssessmentSession(active.sessionId, reason)
        val integrityText = buildString {
            append("Status integritas: ${integrity?.integrityStatus ?: "TIDAK TERSEDIA"}. ")
            append("Pindah aplikasi: ${integrity?.backgroundCount ?: 0}; ")
            append("pelanggaran tercatat: ${integrity?.violationCount ?: 0}; ")
            append("alasan selesai: $reason.")
        }
        when (type) {
            AssessmentType.MBTI -> {
                val completedAnswers = answers.map { if (it < 1) 4 else it }
                val result = Scoring.mbti(mbtiQuestions, completedAnswers)
                resultTitle = result.type
                resultDetails = mbtiNarrative(result.type) +
                    " Hasil merupakan preferensi, bukan label kemampuan. $integrityText"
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
                val completedAnswers = answers.map { if (it < 1) 3 else it }
                val result = Scoring.disc(discQuestions, completedAnswers)
                resultTitle = result.primary
                resultDetails = discNarrative(result.primary) +
                    " Gunakan hasil bersama observasi perilaku aktual. $integrityText"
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
                val result = Scoring.iq(iqQuestions, answers)
                resultTitle = "Skor Penalaran ${result.first}"
                val unanswered = answers.count { it < 0 }
                resultDetails = "Estimasi nonklinis; bukan pemeriksaan psikolog resmi. " +
                    "Tidak dijawab: $unanswered. $integrityText"
                resultBars = result.second
                val categoryText = result.second.entries.joinToString { "${it.key} ${it.value}%" }
                vm.saveResult(
                    participantId,
                    "IQ",
                    result.first.toDouble(),
                    resultTitle.orEmpty(),
                    "$resultDetails • $categoryText"
                )
            }
            AssessmentType.TYPING -> Unit
        }
        finishing = false
    }

    LaunchedEffect(deadlineAt, session?.sessionId, resultTitle) {
        if (deadlineAt <= 0L || session == null || resultTitle != null) return@LaunchedEffect
        while (resultTitle == null) {
            remainingSeconds = remainingSecondsFor(session ?: break)
            if (remainingSeconds <= 0) {
                submitAssessment("TIMEOUT")
                break
            }
            delay(250)
        }
    }

    LaunchedEffect(session?.sessionId, index) {
        session?.let { vm.recordQuestionOpened(it.sessionId, index) }
    }

    DisposableEffect(session?.sessionId, index) {
        onDispose {
            val id = session?.sessionId
            if (!id.isNullOrBlank()) scope.launch { vm.recordQuestionClosed(id, index) }
        }
    }

    DisposableEffect(lifecycleOwner, session?.sessionId, index, resultTitle) {
        val observer = LifecycleEventObserver { _, event ->
            val id = session?.sessionId ?: return@LifecycleEventObserver
            if (resultTitle != null) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgrounded = true
                    scope.launch {
                        vm.recordQuestionClosed(id, index)
                        vm.recordBackgroundStart(id, index)
                    }
                }
                Lifecycle.Event.ON_START -> if (backgrounded) {
                    backgrounded = false
                    scope.launch {
                        val updated = vm.recordBackgroundReturn(id, index)
                        if (updated != null) {
                            session = updated
                            deadlineAt = updated.deadlineAt
                            violationMessage = "Perpindahan aplikasi tercatat (${updated.violationCount}/$maxViolations). Timer tetap berjalan."
                            if (strictMode && updated.violationCount >= maxViolations) {
                                submitAssessment("VIOLATION_LIMIT")
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = resultTitle == null) {
        lockedDialog = true
        session?.let { current ->
            scope.launch { vm.recordBlockedAction(current.sessionId, index, "BACK_BLOCKED") }
        }
    }

    if (session == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (resultTitle != null) {
        ResultScreen(type.label, resultTitle.orEmpty(), resultDetails, resultBars, onBack)
        return
    }

    val answered = answers.count { it >= 0 }
    val complete = answered == size
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(type.label) },
                navigationIcon = {
                    IconButton(onClick = {
                        lockedDialog = true
                        scope.launch { vm.recordBlockedAction(session!!.sessionId, index, "BACK_BLOCKED") }
                    }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Sesi terkunci")
                    }
                },
                actions = {
                    AssistChip(
                        onClick = {},
                        label = { Text("%02d:%02d".format(minutes, seconds)) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) }
                    )
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (index + 1) / max(1, size).toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Pertanyaan ${index + 1} dari $size • $answered terjawab",
                style = MaterialTheme.typography.labelMedium
            )
            if (violationMessage.isNotBlank()) {
                Text(
                    violationMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = MaterialTheme.shapes.large
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    item {
                        val text = when (type) {
                            AssessmentType.MBTI -> mbtiQuestions[index].text
                            AssessmentType.DISC -> discQuestions[index].text
                            AssessmentType.IQ -> iqQuestions[index].text
                            AssessmentType.TYPING -> ""
                        }
                        Text(
                            text,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(24.dp))

                        if (type == AssessmentType.IQ) {
                            iqQuestions[index].options.forEachIndexed { optionIndex, label ->
                                FilterChip(
                                    selected = answers[index] == optionIndex,
                                    onClick = {
                                        answers = answers.toMutableList().also { it[index] = optionIndex }
                                        scope.launch { vm.recordQuestionAnswered(session!!.sessionId, index) }
                                    },
                                    label = { Text(label) },
                                    leadingIcon = if (answers[index] == optionIndex) {
                                        { Icon(Icons.Rounded.Check, contentDescription = "Jawaban dipilih") }
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                )
                            }
                        } else {
                            val scaleLabels = if (type == AssessmentType.MBTI) {
                                stringArrayResource(R.array.mbti_scale_labels)
                            } else {
                                stringArrayResource(R.array.disc_scale_labels)
                            }
                            scaleLabels.forEachIndexed { optionIndex, label ->
                                val value = optionIndex + 1
                                val selected = answers[index] == value
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        answers = answers.toMutableList().also { it[index] = value }
                                        scope.launch { vm.recordQuestionAnswered(session!!.sessionId, index) }
                                    },
                                    label = { Text(label) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = "Jawaban dipilih") }
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            vm.recordQuestionClosed(session!!.sessionId, index)
                            index = (index - 1).coerceAtLeast(0)
                        }
                    },
                    enabled = index > 0 && !finishing,
                    modifier = Modifier.weight(1f)
                ) { Text("Sebelumnya") }

                Button(
                    onClick = {
                        scope.launch {
                            vm.recordQuestionClosed(session!!.sessionId, index)
                            if (index < size - 1) index++ else if (complete) submitAssessment("SUBMITTED")
                        }
                    },
                    enabled = answers[index] >= 0 && !finishing && (index < size - 1 || complete),
                    modifier = Modifier.weight(1f)
                ) {
                    if (finishing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (index < size - 1) "Berikutnya" else "Selesaikan")
                }
            }
        }
    }

    if (lockedDialog) {
        AlertDialog(
            onDismissRequest = { lockedDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Sesi ujian terkunci") },
            text = {
                Text(
                    "Tes harus diselesaikan. Tombol kembali dinonaktifkan, timer tetap berjalan, dan perpindahan aplikasi dicatat dalam laporan integritas."
                )
            },
            confirmButton = {
                Button(onClick = { lockedDialog = false }) { Text("Lanjutkan Tes") }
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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Hasil $label",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(text = details)

            Spacer(modifier = Modifier.height(24.dp))

            ScoreBars(values = bars)

            Spacer(modifier = Modifier.height(28.dp))

            Card {
                Text(
                    text = "Disclaimer: hasil bersifat indikatif, bukan diagnosis psikologis, dan tidak boleh menjadi satu-satunya dasar keputusan kerja.",
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Simpan & Kembali")
            }
        }
    }
}
