@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.AssessmentIntegrityEntity
import id.djawa.hrdtools.domain.Scoring
import id.djawa.hrdtools.domain.IntegrityPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun TypingTestScreen(
    vm: HrdViewModel,
    participantId: Long,
    onBack: () -> Unit
) {
    val durationSeconds = 60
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
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val maxViolations by vm.settings.examMaxViolations.collectAsState(initial = 3)
    val strictMode by vm.settings.examStrictMode.collectAsState(initial = true)

    var session by remember { mutableStateOf<AssessmentIntegrityEntity?>(null) }
    var deadlineAt by rememberSaveable { mutableLongStateOf(0L) }
    var remaining by rememberSaveable { mutableIntStateOf(durationSeconds) }
    var typedText by rememberSaveable { mutableStateOf("") }
    var completed by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var resultSummary by rememberSaveable { mutableStateOf("") }
    var resultDetails by rememberSaveable { mutableStateOf("") }
    var lockedDialog by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf("") }
    var backgrounded by remember { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }

    LaunchedEffect(participantId) {
        val prepared = vm.prepareAssessmentSession(participantId, "TYPING", durationSeconds)
        session = prepared
        deadlineAt = prepared.deadlineAt
        remaining = remainingSecondsFor(prepared)
        vm.recordQuestionOpened(prepared.sessionId, 0)
    }

    val references = remember {
        listOf(
            "Ketelitian dan konsistensi merupakan dasar penting dalam pengelolaan data sumber daya manusia. Setiap informasi perlu dicatat dengan benar, diperiksa kembali, dan digunakan secara bertanggung jawab untuk mendukung keputusan organisasi.",
            "Operasional yang unggul lahir dari proses yang jelas, komunikasi yang disiplin, serta kemampuan tim untuk menyelesaikan masalah secara cepat tanpa mengabaikan kualitas dan keselamatan kerja.",
            "Pelayanan pelanggan membutuhkan kemampuan mendengar, memahami kebutuhan, memberikan solusi yang tepat, dan mencatat setiap tindak lanjut secara akurat agar pengalaman pelanggan tetap konsisten.",
            "Pemimpin lini memastikan target harian tercapai melalui pembagian tugas yang jelas, pemantauan indikator kinerja, pengendalian risiko, dan pemberian umpan balik yang objektif kepada anggota tim."
        )
    }
    val reference = remember(session?.randomSeed) {
        val seed = session?.randomSeed ?: 1L
        references[Random(seed).nextInt(references.size)]
    }

    suspend fun finish(reason: String) {
        val active = session ?: return
        if (completed || finishing) return
        finishing = true
        vm.recordQuestionClosed(active.sessionId, 0)
        val elapsed = (durationSeconds - remaining).coerceAtLeast(1)
        val score = Scoring.typing(reference, typedText, elapsed)
        val integrity = vm.completeAssessmentSession(active.sessionId, reason)
        resultSummary = "${score.netWpm.roundToInt()} WPM"
        resultDetails = buildString {
            append("Gross WPM ${score.grossWpm.roundToInt()}; CPM ${score.cpm.roundToInt()}; ")
            append("Akurasi ${score.accuracy.roundToInt()}%; kesalahan ${score.errors}. ")
            append("Status integritas ${integrity?.integrityStatus ?: "TIDAK TERSEDIA"}; ")
            append("pindah aplikasi ${integrity?.backgroundCount ?: 0}; pelanggaran ${integrity?.violationCount ?: 0}; alasan $reason.")
        }
        if (!saved) {
            vm.saveResult(
                participantId = participantId,
                type = "TYPING",
                score = score.netWpm,
                summary = resultSummary,
                details = resultDetails
            )
            saved = true
        }
        completed = true
        finishing = false
    }

    LaunchedEffect(deadlineAt, session?.sessionId, completed) {
        if (deadlineAt <= 0L || session == null || completed) return@LaunchedEffect
        while (!completed) {
            remaining = remainingSecondsFor(session ?: break)
            if (remaining <= 0) {
                finish("TIMEOUT")
                break
            }
            delay(200)
        }
    }

    DisposableEffect(lifecycleOwner, session?.sessionId, completed) {
        val observer = LifecycleEventObserver { _, event ->
            val id = session?.sessionId ?: return@LifecycleEventObserver
            if (completed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgrounded = true
                    scope.launch {
                        vm.recordQuestionClosed(id, 0)
                        vm.recordBackgroundStart(id, 0)
                    }
                }
                Lifecycle.Event.ON_START -> if (backgrounded) {
                    backgrounded = false
                    scope.launch {
                        val updated = vm.recordBackgroundReturn(id, 0)
                        if (updated != null) {
                            session = updated
                            deadlineAt = updated.deadlineAt
                            warning = "Perpindahan aplikasi tercatat (${updated.violationCount}/$maxViolations). Timer tetap berjalan."
                            if (strictMode && updated.violationCount >= maxViolations) finish("VIOLATION_LIMIT")
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = !completed) {
        lockedDialog = true
        session?.let { scope.launch { vm.recordBlockedAction(it.sessionId, 0, "BACK_BLOCKED") } }
    }

    if (session == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val elapsed = (durationSeconds - remaining).coerceAtLeast(1)
    val live = Scoring.typing(reference, typedText, elapsed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Typing Test") },
                navigationIcon = {
                    IconButton(onClick = {
                        lockedDialog = true
                        scope.launch { vm.recordBlockedAction(session!!.sessionId, 0, "BACK_BLOCKED") }
                    }) { Icon(Icons.Rounded.Lock, contentDescription = "Sesi terkunci") }
                },
                actions = {
                    AssistChip(
                        onClick = {},
                        label = { Text("00:%02d".format(remaining.coerceAtLeast(0))) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) }
                    )
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard("Net WPM", live.netWpm.roundToInt().toString(), Modifier.weight(1f))
                MetricCard("Akurasi", "${live.accuracy.roundToInt()}%", Modifier.weight(1f))
                MetricCard("Kesalahan", live.errors.toString(), Modifier.weight(1f))
            }

            if (warning.isNotBlank()) {
                Text(warning, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Teks referensi", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(reference, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (!completed) {
                OutlinedTextField(
                        value = typedText,
                        onValueChange = { proposed ->
                            val old = typedText
                            val new = proposed
                            val inserted = new.length - old.length
                            if (inserted > 1) {
                                warning = "Paste, autofill, atau input massal diblokir dan dicatat."
                                scope.launch {
                                    val updated = vm.recordBlockedAction(session!!.sessionId, 0, "PASTE_BLOCKED", countAsViolation = true)
                                    if (strictMode && updated != null && updated.violationCount >= maxViolations) finish("VIOLATION_LIMIT")
                                }
                            } else if (new.length <= reference.length) {
                                typedText = proposed
                                scope.launch { vm.recordQuestionAnswered(session!!.sessionId, 0) }
                                if (new.length == reference.length) scope.launch { finish("TEXT_COMPLETED") }
                            }
                        },
                        label = { Text("Ketik teks di sini — copy/paste dinonaktifkan") },
                        enabled = !completed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false
                        ),
                        minLines = 6
                    )
                Text(
                    "Sesi berjalan otomatis selama 60 detik. Back, paste, screenshot, dan perpindahan aplikasi dikendalikan oleh kebijakan proctoring.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hasil Typing Test", style = MaterialTheme.typography.headlineSmall)
                        Text(resultSummary, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(resultDetails)
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke Asesmen") }
                    }
                }
            }
        }
    }

    if (lockedDialog) {
        AlertDialog(
            onDismissRequest = { lockedDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Sesi ujian terkunci") },
            text = { Text("Typing Test harus diselesaikan. Timer tidak berhenti ketika aplikasi dipindahkan ke background.") },
            confirmButton = { Button(onClick = { lockedDialog = false }) { Text("Lanjutkan") } }
        )
    }
}
