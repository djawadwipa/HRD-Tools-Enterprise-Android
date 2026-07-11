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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.djawa.hrdtools.HrdViewModel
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
    require(type != AssessmentType.SPEED_ACCURACY)
    val context = LocalContext.current
    val definition = remember(type) { AssessmentAssetLoader.loadDefinition(context, type) }
    val profiles = remember(type) { AssessmentAssetLoader.loadProfiles(context, type) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val maxViolations by vm.settings.examMaxViolations.collectAsState(initial = 3)
    val strictMode by vm.settings.examStrictMode.collectAsState(initial = true)
    val sessionDuration = if (definition.durationSeconds > 0) definition.durationSeconds else 24 * 60 * 60

    fun remainingSecondsFor(active: AssessmentIntegrityEntity): Int {
        val remainingMs = IntegrityPolicy.remainingMillis(
            wallDeadlineAt = active.deadlineAt,
            elapsedStartedAt = active.startedElapsedMs,
            elapsedDeadlineAt = active.deadlineElapsedMs,
            wallNow = System.currentTimeMillis(),
            elapsedNow = SystemClock.elapsedRealtime()
        )
        return ceil(remainingMs / 1000.0).toInt()
    }

    var session by remember { mutableStateOf<AssessmentIntegrityEntity?>(null) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(sessionDuration) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(0) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var answers by rememberSaveable(type.name) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var result by remember { mutableStateOf<CustomAssessmentResult?>(null) }
    var lockedDialog by remember { mutableStateOf(false) }
    var violationMessage by remember { mutableStateOf("") }
    var finishing by remember { mutableStateOf(false) }
    var backgrounded by remember { mutableStateOf(false) }
    var showInstructions by rememberSaveable(type.name) { mutableStateOf(true) }

    LaunchedEffect(type, participantId, showInstructions) {
        if (!showInstructions && session == null) {
            val prepared = vm.prepareAssessmentSession(participantId, type.name, sessionDuration)
            session = prepared
            remainingSeconds = remainingSecondsFor(prepared)
            val restoredAnswers = vm.getCustomResponsesForSession(prepared.sessionId)
                .filter { it.status == "ANSWERED" && it.selectedOption.isNotBlank() }
                .associate { it.questionId to it.selectedOption }
            if (restoredAnswers.isNotEmpty()) answers = restoredAnswers
            index = prepared.currentQuestion.coerceIn(0, max(0, definition.questions.size - 1))
        }
    }

    val seed = session?.randomSeed ?: 0L
    val questions = remember(seed, definition) {
        val random = Random(seed xor type.name.hashCode().toLong())
        val ordered = if (definition.randomizeQuestions) definition.questions.shuffled(random) else definition.questions
        ordered.map { q ->
            if (definition.randomizeOptions) q.copy(options = q.options.shuffled(random)) else q
        }
    }

    suspend fun submitAssessment(reason: String) {
        val active = session ?: return
        if (finishing || result != null) return
        finishing = true
        vm.recordQuestionClosed(active.sessionId, index)
        questions.forEach { question ->
            answers[question.id]?.let { selectedOption ->
                val numericValue = question.options.firstOrNull { it.code == selectedOption }?.value?.toDouble()
                vm.recordCustomResponse(active.sessionId, question.id, selectedOption, numericValue)
            }
        }
        val integrity = vm.completeAssessmentSession(active.sessionId, reason)
        val scored = Scoring.score(definition.copy(questions = questions), answers, profiles)
        val integrityText = "Status integritas ${integrity?.integrityStatus ?: "TIDAK TERSEDIA"}; " +
            "pindah aplikasi ${integrity?.backgroundCount ?: 0}; pelanggaran ${integrity?.violationCount ?: 0}; selesai karena $reason."
        val dimensionText = scored.dimensionScores.entries.joinToString("; ") { "${it.key}=${"%.2f".format(it.value)}" }
        val finalResult = scored.copy(
            details = scored.details + " Dimensi: $dimensionText. Versi instrumen ${definition.instrumentVersion}; versi skoring ${definition.scoringVersion}. $integrityText"
        )
        result = finalResult
        vm.saveResult(
            participantId = participantId,
            type = type.name,
            score = finalResult.score,
            summary = finalResult.summary,
            details = finalResult.details,
            instrumentVersion = definition.instrumentVersion,
            scoringVersion = definition.scoringVersion,
            schemaVersion = definition.schemaVersion,
            definitionChecksum = definition.definitionChecksum,
            sessionId = active.sessionId,
            category = finalResult.category,
            profileCode = finalResult.profileCode,
            resultStatus = finalResult.status,
            qualityStatus = finalResult.qualityStatus,
            dimensionScores = finalResult.dimensionScores
        )
        finishing = false
    }

    LaunchedEffect(session?.sessionId, result, definition.strictCountdown) {
        val active = session ?: return@LaunchedEffect
        while (result == null) {
            if (definition.strictCountdown) {
                remainingSeconds = remainingSecondsFor(active)
                if (remainingSeconds <= 0) {
                    submitAssessment("TIMEOUT")
                    break
                }
            } else {
                elapsedSeconds = ((System.currentTimeMillis() - active.startedAt) / 1000L).toInt().coerceAtLeast(0)
            }
            delay(250)
        }
    }

    LaunchedEffect(session?.sessionId, index, showInstructions) {
        if (!showInstructions) session?.let { vm.recordQuestionOpened(it.sessionId, index) }
    }

    DisposableEffect(lifecycleOwner, session?.sessionId, index, result) {
        val observer = LifecycleEventObserver { _, event ->
            val id = session?.sessionId ?: return@LifecycleEventObserver
            if (result != null) return@LifecycleEventObserver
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
                            violationMessage = "Perpindahan aplikasi tercatat (${updated.violationCount}/$maxViolations). Timer tetap berjalan."
                            if (definition.strictCountdown && strictMode && updated.violationCount >= maxViolations) {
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

    BackHandler(enabled = result == null) {
        lockedDialog = true
        session?.let { current -> scope.launch { vm.recordBlockedAction(current.sessionId, index, "BACK_BLOCKED") } }
    }

    if (showInstructions) {
        AssessmentInstructionScreen(
            definition = definition,
            onStart = { showInstructions = false }
        )
        return
    }

    if (session == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    if (result != null) {
        AssessmentResultScreen(definition, result!!, onBack)
        return
    }

    val question = questions[index]
    val answered = answers.size
    val complete = definition.questions.filter { it.required && !it.practice }.all { answers.containsKey(it.id) }
    val timerText = if (definition.strictCountdown) {
        "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)
    } else {
        "Durasi %02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(definition.name) },
                navigationIcon = {
                    IconButton(onClick = { lockedDialog = true }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Sesi terkunci")
                    }
                },
                actions = {
                    AssistChip(onClick = {}, label = { Text(timerText) }, leadingIcon = { Icon(Icons.Rounded.Timer, null) })
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (index + 1) / max(1, questions.size).toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text("Pertanyaan ${index + 1} dari ${questions.size} • $answered terjawab", style = MaterialTheme.typography.labelMedium)
            if (violationMessage.isNotBlank()) {
                Text(violationMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth().weight(1f), shape = MaterialTheme.shapes.large) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp)) {
                    item {
                        Text(question.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(24.dp))
                        question.options.forEach { option ->
                            val selected = answers[question.id] == option.code
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    answers = answers.toMutableMap().also { it[question.id] = option.code }
                                    scope.launch {
                                        vm.recordQuestionAnswered(session!!.sessionId, index)
                                        vm.recordCustomResponse(
                                            sessionId = session!!.sessionId,
                                            questionId = question.id,
                                            selectedOption = option.code,
                                            numericValue = option.value.toDouble()
                                        )
                                    }
                                },
                                label = { Text(option.label) },
                                leadingIcon = if (selected) {{ Icon(Icons.Rounded.Check, "Jawaban dipilih") }} else null,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            if (index < questions.lastIndex) index++ else if (complete || definition.strategy == ScoringStrategy.KEYED_CORRECTNESS) submitAssessment("SUBMITTED")
                        }
                    },
                    enabled = answers.containsKey(question.id) && !finishing,
                    modifier = Modifier.weight(1f)
                ) {
                    if (finishing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (index < questions.lastIndex) "Berikutnya" else "Selesaikan")
                }
            }
        }
    }

    if (lockedDialog) {
        AlertDialog(
            onDismissRequest = { lockedDialog = false },
            icon = { Icon(Icons.Rounded.Lock, null) },
            title = { Text("Sesi asesmen terkunci") },
            text = { Text("Asesmen harus diselesaikan. Tombol kembali dinonaktifkan, waktu tetap tercatat, dan perpindahan aplikasi masuk laporan integritas.") },
            confirmButton = { Button(onClick = { lockedDialog = false }) { Text("Lanjutkan") } }
        )
    }
}

@Composable
private fun AssessmentInstructionScreen(
    definition: AssessmentDefinition,
    onStart: () -> Unit
) {
    var blockedBack by remember { mutableStateOf(false) }
    BackHandler { blockedBack = true }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(definition.name) },
                navigationIcon = {
                    IconButton(onClick = { blockedBack = true }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Sesi terkunci")
                    }
                }
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Petunjuk Pengerjaan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(definition.instructions, style = MaterialTheme.typography.bodyLarge)
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("Informasi", fontWeight = FontWeight.Bold)
                    Text("${definition.questionCount} butir • ${definition.estimatedDuration}")
                    Text("Versi instrumen ${definition.instrumentVersion} • skoring ${definition.scoringVersion}")
                }
            }
            Text(definition.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Mulai Asesmen") }
        }
    }
    if (blockedBack) {
        AlertDialog(
            onDismissRequest = { blockedBack = false },
            icon = { Icon(Icons.Rounded.Lock, null) },
            title = { Text("Mulai atau kembali nanti") },
            text = { Text("Sesi belum dimulai. Tekan Mulai Asesmen untuk mengaktifkan pencatatan waktu, atau tutup layar melalui navigasi sistem setelah kembali ke halaman Asesmen.") },
            confirmButton = { Button(onClick = { blockedBack = false }) { Text("Mengerti") } }
        )
    }
}

@Composable
fun AssessmentResultScreen(
    definition: AssessmentDefinition,
    result: CustomAssessmentResult,
    onBack: () -> Unit
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Hasil ${definition.name}") }) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text(result.summary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${result.category} • ${result.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { MetricCard("Skor ringkasan", "%.2f".format(result.score), Modifier.fillMaxWidth()) }
            item {
                Card { Column(Modifier.padding(16.dp)) {
                    Text("Rincian Dimensi", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    result.dimensionScores.forEach { (name, value) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name); Text("%.2f".format(value), fontWeight = FontWeight.SemiBold)
                        }
                        if (value in 0.0..100.0) LinearProgressIndicator(progress = { (value / 100.0).toFloat() }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                } }
            }
            item { Card { Text(result.details, Modifier.padding(16.dp)) } }
            item { Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke Asesmen") } }
        }
    }
}
