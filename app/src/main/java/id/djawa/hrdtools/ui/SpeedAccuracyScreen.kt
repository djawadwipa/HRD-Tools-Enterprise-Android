@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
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
import id.djawa.hrdtools.domain.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

private data class SubtestSpec(val id: String, val name: String, val seconds: Int)

@Composable
fun SpeedAccuracyScreen(vm: HrdViewModel, participantId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val definition = remember { AssessmentAssetLoader.loadDefinition(context, AssessmentType.SPEED_ACCURACY) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val maxViolations by vm.settings.examMaxViolations.collectAsState(initial = 3)
    val strictMode by vm.settings.examStrictMode.collectAsState(initial = true)
    val practice = remember(definition) { definition.questions.filter { it.practice } }
    val active = remember(definition) { definition.questions.filter { !it.practice } }
    val specs = remember {
        listOf(
            SubtestSpec("A", "Pencocokan Kode", 240),
            SubtestSpec("B", "Verifikasi Data", 300),
            SubtestSpec("C", "Deteksi Kesalahan", 300),
            SubtestSpec("D", "Fokus Berkelanjutan", 480)
        )
    }

    var sessionId by rememberSaveable { mutableStateOf("") }
    var phase by rememberSaveable { mutableStateOf("INSTRUCTIONS") }
    var practiceIndex by rememberSaveable { mutableIntStateOf(0) }
    var subtestIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusBlockIndex by rememberSaveable { mutableIntStateOf(0) }
    var itemIndex by rememberSaveable { mutableIntStateOf(0) }
    var activeStartedElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var deadlineElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(specs.first().seconds) }
    var answers by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }
    var presented by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CustomAssessmentResult?>(null) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var lockedDialog by remember { mutableStateOf(false) }
    var violationMessage by remember { mutableStateOf("") }
    var backgrounded by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

    fun allSubtestItems(index: Int): List<AssessmentQuestion> =
        active.filter { it.subtestId == specs[index].id }.sortedBy { it.order }

    fun currentItems(): List<AssessmentQuestion> {
        val spec = specs[subtestIndex]
        val all = allSubtestItems(subtestIndex)
        return if (spec.id == "D") all.filter { it.blockId == "D${focusBlockIndex + 1}" } else all
    }

    fun openFirstItem(items: List<AssessmentQuestion>) {
        val first = items.firstOrNull() ?: return
        presented = presented + first.id
        if (sessionId.isNotBlank()) {
            val globalIndex = active.indexOf(first).coerceAtLeast(0)
            scope.launch { vm.recordQuestionOpened(sessionId, globalIndex) }
        }
    }

    fun startFocusBlock(index: Int) {
        focusBlockIndex = index
        itemIndex = 0
        selected = null
        phase = "ACTIVE"
        remainingSeconds = 120
        deadlineElapsed = SystemClock.elapsedRealtime() + 120_000L
        openFirstItem(currentItems())
    }

    fun startSubtest(index: Int) {
        subtestIndex = index
        itemIndex = 0
        selected = null
        phase = "ACTIVE"
        val spec = specs[index]
        if (spec.id == "D") {
            startFocusBlock(0)
        } else {
            remainingSeconds = spec.seconds
            deadlineElapsed = SystemClock.elapsedRealtime() + spec.seconds * 1000L
            openFirstItem(currentItems())
        }
    }

    suspend fun startActiveAssessment() {
        if (sessionId.isBlank()) {
            val prepared = vm.prepareAssessmentSession(
                participantId,
                AssessmentType.SPEED_ACCURACY.name,
                definition.durationSeconds
            )
            sessionId = prepared.sessionId
        }
        activeStartedElapsed = SystemClock.elapsedRealtime()
        startSubtest(0)
    }

    suspend fun finishAll(reason: String, valid: Boolean = true) {
        if (finishing || phase == "RESULT") return
        finishing = true

        active.filter { it.id in presented && !answers.containsKey(it.id) }.forEach { question ->
            vm.recordCustomResponse(sessionId, question.id, "", null, "OMITTED")
        }
        active.filter { it.id !in presented }.forEach { question ->
            vm.recordCustomResponse(sessionId, question.id, "", null, "NOT_REACHED")
        }

        val answeredQuestions = active.filter { answers.containsKey(it.id) }
        val correct = answeredQuestions.count { answers[it.id] == it.correctOption }
        val wrong = answeredQuestions.size - correct
        val omitted = presented.count { !answers.containsKey(it) }
        val notReached = active.size - presented.size
        val blocks = (1..4).map { blockNo ->
            val blockQuestions = active.filter { it.subtestId == "D" && it.blockId == "D$blockNo" }
            val blockAnswered = blockQuestions.filter { answers.containsKey(it.id) }
            SpeedBlockInput(
                correct = blockAnswered.count { answers[it.id] == it.correctOption },
                wrong = blockAnswered.count { answers[it.id] != it.correctOption },
                minutes = 2.0
            )
        }
        val elapsedMinutes = if (activeStartedElapsed > 0L) {
            ((SystemClock.elapsedRealtime() - activeStartedElapsed).coerceAtLeast(1L) / 60_000.0)
        } else 22.0
        val requiredBlocksStarted = (1..4).all { blockNo ->
            active.any { it.subtestId == "D" && it.blockId == "D$blockNo" && it.id in presented }
        }
        val sessionValid = valid && requiredBlocksStarted
        val invalidReason = when {
            !valid -> reason
            !requiredBlocksStarted -> "Blok fokus wajib tidak seluruhnya dijalankan"
            else -> ""
        }
        val scored = Scoring.speedAccuracy(
            SpeedAccuracyInput(
                correct = correct,
                wrong = wrong,
                omitted = omitted,
                notReached = notReached,
                effectiveMinutes = elapsedMinutes,
                focusBlocks = blocks,
                valid = sessionValid,
                invalidReason = invalidReason
            )
        )
        val integrity = vm.completeAssessmentSession(sessionId, reason)
        val dimensionText = scored.dimensionScores.entries.joinToString("; ") {
            "${it.key}=${"%.2f".format(it.value)}"
        }
        val final = scored.copy(
            details = scored.details +
                " Dimensi: $dimensionText. Waktu efektif ${"%.2f".format(elapsedMinutes)} menit." +
                " Status integritas ${integrity?.integrityStatus ?: "TIDAK TERSEDIA"};" +
                " pelanggaran ${integrity?.violationCount ?: 0}. Versi instrumen ${definition.instrumentVersion}."
        )
        result = final
        vm.saveResult(
            participantId = participantId,
            type = AssessmentType.SPEED_ACCURACY.name,
            score = final.score,
            summary = final.summary,
            details = final.details,
            instrumentVersion = definition.instrumentVersion,
            scoringVersion = definition.scoringVersion,
            schemaVersion = definition.schemaVersion,
            definitionChecksum = definition.definitionChecksum,
            sessionId = sessionId,
            category = final.category,
            profileCode = final.profileCode,
            resultStatus = final.status,
            qualityStatus = final.qualityStatus,
            dimensionScores = final.dimensionScores
        )
        phase = "RESULT"
        finishing = false
    }

    fun advanceActive() {
        val currentSubtest = subtestIndex
        val currentItemIndex = itemIndex
        val items = currentItems()
        val current = items.getOrNull(currentItemIndex) ?: return
        val choice = selected ?: return
        answers = answers.toMutableMap().also { map -> map[current.id] = choice }
        selected = null
        val globalIndex = active.indexOf(current).coerceAtLeast(0)
        scope.launch {
            vm.recordQuestionAnswered(sessionId, globalIndex)
            val numericValue = current.options.firstOrNull { it.code == choice }?.value?.toDouble()
            vm.recordCustomResponse(sessionId, current.id, choice, numericValue)
            vm.recordQuestionClosed(sessionId, globalIndex)

            if (currentItemIndex < items.lastIndex) {
                itemIndex = currentItemIndex + 1
                val next = items[itemIndex]
                presented = presented + next.id
                vm.recordQuestionOpened(sessionId, active.indexOf(next).coerceAtLeast(0))
            } else if (specs[currentSubtest].id == "D") {
                // Blok fokus memiliki jendela tetap 2 menit. Jika selesai lebih cepat,
                // peserta menunggu sampai timer blok memindahkan ke blok berikutnya.
                itemIndex = items.size
            } else if (currentSubtest < specs.lastIndex) {
                startSubtest(currentSubtest + 1)
            } else {
                finishAll("SUBMITTED")
            }
        }
    }

    LaunchedEffect(phase, subtestIndex, focusBlockIndex, deadlineElapsed) {
        if (phase != "ACTIVE" || deadlineElapsed <= 0L) return@LaunchedEffect
        while (phase == "ACTIVE") {
            val ms = deadlineElapsed - SystemClock.elapsedRealtime()
            remainingSeconds = ceil(ms.coerceAtLeast(0L) / 1000.0).toInt()
            if (ms <= 0L) {
                if (specs[subtestIndex].id == "D") {
                    if (focusBlockIndex < 3) startFocusBlock(focusBlockIndex + 1)
                    else finishAll("TIMEOUT")
                } else if (subtestIndex < specs.lastIndex) {
                    startSubtest(subtestIndex + 1)
                } else {
                    finishAll("TIMEOUT")
                }
                break
            }
            delay(100)
        }
    }

    DisposableEffect(lifecycleOwner, sessionId, phase, itemIndex, subtestIndex, focusBlockIndex) {
        val observer = LifecycleEventObserver { _, event ->
            if (sessionId.isBlank() || phase == "RESULT") return@LifecycleEventObserver
            val currentQuestion = currentItems().getOrNull(itemIndex)
            val globalIndex = currentQuestion?.let { active.indexOf(it) }?.coerceAtLeast(0) ?: 0
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgrounded = true
                    scope.launch { vm.recordBackgroundStart(sessionId, globalIndex) }
                }
                Lifecycle.Event.ON_START -> if (backgrounded) {
                    backgrounded = false
                    scope.launch {
                        val updated = vm.recordBackgroundReturn(sessionId, globalIndex)
                        if (updated != null) {
                            violationMessage =
                                "Perpindahan aplikasi tercatat (${updated.violationCount}/$maxViolations). Waktu subtes tetap berjalan."
                            if (strictMode && updated.violationCount >= maxViolations) {
                                finishAll("VIOLATION_LIMIT", false)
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

    BackHandler(enabled = phase != "RESULT") {
        lockedDialog = true
        if (sessionId.isNotBlank()) {
            val current = currentItems().getOrNull(itemIndex)
            val globalIndex = current?.let { active.indexOf(it).coerceAtLeast(0) } ?: 0
            scope.launch { vm.recordBlockedAction(sessionId, globalIndex, "BACK_BLOCKED") }
        }
    }

    if (phase == "ACTIVE" && sessionId.isBlank()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    if (result != null) {
        AssessmentResultScreen(definition, result!!, onBack)
        return
    }

    if (phase == "INSTRUCTIONS") {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(definition.name) },
                    navigationIcon = {
                        IconButton(onClick = { lockedDialog = true }) { Icon(Icons.Rounded.Lock, null) }
                    }
                )
            }
        ) { pad ->
            Column(
                Modifier.fillMaxSize().padding(pad).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Petunjuk dan Latihan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(definition.instructions)
                specs.forEach { spec ->
                    val note = if (spec.id == "D") "4 blok × 2 menit" else "${spec.seconds / 60} menit"
                    Text("${spec.id}. ${spec.name} — $note")
                }
                Text(
                    "Terdapat ${practice.size} butir latihan dan ${active.size} butir aktif. " +
                        "Setelah tes aktif dimulai, Anda tidak dapat kembali ke subtes atau blok sebelumnya."
                )
                Text(
                    definition.disclaimer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Button(onClick = { phase = "PRACTICE" }, modifier = Modifier.fillMaxWidth()) {
                    Text("Mulai Latihan")
                }
            }
        }
    } else if (phase == "PRACTICE") {
        val q = practice[practiceIndex]
        Scaffold(topBar = { TopAppBar(title = { Text("Latihan ${practiceIndex + 1}/${practice.size}") }) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(20.dp)) {
                SpeedQuestionCard(q, selected, onSelect = { selected = it })
                if (feedback.isNotBlank()) {
                    Text(feedback, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (feedback.isBlank()) {
                            feedback = if (selected == q.correctOption) "Benar. ${q.feedback}" else "Belum tepat. ${q.feedback}"
                        } else {
                            feedback = ""
                            selected = null
                            if (practiceIndex < practice.lastIndex) practiceIndex++
                            else scope.launch { startActiveAssessment() }
                        }
                    },
                    enabled = selected != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (feedback.isBlank()) "Periksa Jawaban"
                        else if (practiceIndex < practice.lastIndex) "Latihan Berikutnya"
                        else "Mulai Tes Aktif"
                    )
                }
            }
        }
    } else {
        val spec = specs[subtestIndex]
        val items = currentItems()
        val q = items.getOrNull(itemIndex)
        val waitingForBlockTimer = spec.id == "D" && q == null
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (spec.id == "D") "${spec.id}. ${spec.name} — Blok ${focusBlockIndex + 1}/4"
                            else "${spec.id}. ${spec.name}"
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { lockedDialog = true }) { Icon(Icons.Rounded.Lock, null) }
                    },
                    actions = {
                        AssistChip(
                            onClick = {},
                            label = { Text("%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)) },
                            leadingIcon = { Icon(Icons.Rounded.Timer, null) }
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                )
            }
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(20.dp)) {
                val completedItems = itemIndex.coerceAtMost(items.size)
                LinearProgressIndicator(
                    progress = { if (items.isEmpty()) 0f else completedItems / items.size.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    if (waitingForBlockTimer) "Semua butir blok telah dijawab"
                    else "Butir ${itemIndex + 1} dari ${items.size}",
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                if (violationMessage.isNotBlank()) {
                    Text(
                        violationMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (q != null) {
                    SpeedQuestionCard(q, selected, onSelect = { selected = it })
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Blok selesai", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Tunggu sampai waktu blok berakhir. Timer tetap berjalan agar setiap blok memiliki durasi yang sama.")
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { advanceActive() },
                    enabled = selected != null && q != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Jawab & Lanjut")
                }
            }
        }
    }

    if (lockedDialog) {
        AlertDialog(
            onDismissRequest = { lockedDialog = false },
            icon = { Icon(Icons.Rounded.Lock, null) },
            title = { Text("Tes terkunci") },
            text = { Text("Tombol kembali dinonaktifkan. Waktu tetap berjalan dan perpindahan aplikasi dicatat.") },
            confirmButton = { Button(onClick = { lockedDialog = false }) { Text("Lanjutkan") } }
        )
    }
}

@Composable
private fun SpeedQuestionCard(question: AssessmentQuestion, selected: String?, onSelect: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (question.stimulus1.isNotBlank()) {
                Text(question.stimulus1, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            if (question.stimulus2.isNotBlank()) {
                Text(question.stimulus2, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Text(question.text, style = MaterialTheme.typography.titleLarge)
            question.options.forEach { option ->
                FilterChip(
                    selected = selected == option.code,
                    onClick = { onSelect(option.code) },
                    label = { Text(option.label) },
                    leadingIcon = if (selected == option.code) {
                        { Icon(Icons.Rounded.Check, null) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
