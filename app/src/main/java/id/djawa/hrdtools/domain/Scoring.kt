package id.djawa.hrdtools.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object Scoring {
    private fun clamp(value: Double): Double = value.coerceIn(0.0, 100.0)
    private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun score(
        definition: AssessmentDefinition,
        answers: Map<String, String>,
        profiles: List<AssessmentProfile> = emptyList()
    ): CustomAssessmentResult = when (definition.strategy) {
        ScoringStrategy.BIPOLAR_PREFERENCE -> wp16(definition, answers, profiles)
        ScoringStrategy.MULTI_STYLE_POMP -> wbs4(definition, answers, profiles)
        ScoringStrategy.KEYED_CORRECTNESS -> reasoning(definition, answers, profiles)
        ScoringStrategy.TIMED_SPEED_ACCURACY -> error("Gunakan speedAccuracy() untuk Modul 4.")
    }

    fun wp16(
        definition: AssessmentDefinition,
        answers: Map<String, String>,
        profiles: List<AssessmentProfile> = emptyList()
    ): CustomAssessmentResult {
        val required = definition.questions.filter { it.required && !it.practice }
        val parsed = required.associateWith { question ->
            answers[question.id]?.let { selected ->
                selected.toIntOrNull() ?: question.options.firstOrNull { it.code == selected }?.value
            }
        }
        val answered = parsed.values.count { it in 1..5 }
        if (answered != required.size) {
            return CustomAssessmentResult(
                definition.assessmentId, 0.0, "Hasil belum diterbitkan", "Tidak selesai",
                "INCOMPLETE", "INCOMPLETE", emptyMap(),
                "${required.size - answered} butir belum dijawab. Hasil final tidak diterbitkan. ${definition.disclaimer}"
            )
        }

        val frequency = parsed.values.filterNotNull().groupingBy { it }.eachCount()
        val straightLine = (frequency.values.maxOrNull() ?: 0).toDouble() / required.size
        val quality = if (straightLine > 0.80) "REVIEW_REQUIRED" else "OK"
        val scored = parsed.mapValues { (q, value) ->
            val v = value ?: 3
            if (q.scoreDirection.equals("REVERSE", true)) 6 - v else v
        }

        fun mean(dimension: String, pole: String): Double {
            val values = required.filter { it.dimensionId == dimension && it.targetPole == pole }
                .mapNotNull { scored[it] }
            return if (values.isEmpty()) 0.0 else values.average()
        }
        fun contextual(dimension: String): Double {
            val values = required.filter { it.dimensionId == dimension }.mapNotNull { scored[it] }
            return clamp(25.0 * ((if (values.isEmpty()) 1.0 else values.average()) - 1.0))
        }

        val spec = listOf(
            Triple("KR", "K", "R"), Triple("PV", "P", "V"),
            Triple("AH", "A", "H"), Triple("TF", "T", "F")
        )
        val dimensions = linkedMapOf<String, Double>()
        val letters = mutableListOf<String>()
        spec.forEach { (dimension, first, second) ->
            val index = clamp(50.0 + 12.5 * (mean(dimension, first) - mean(dimension, second)))
            dimensions[dimension] = round2(index)
            // Workbook rule: 47–53 is interpreted as a balanced band, but the
            // profile code still preserves the slight directional tendency.
            // Only an exact 50 tie is coded X.
            letters += when {
                index > 50.0 -> first
                index < 50.0 -> second
                else -> "X"
            }
        }
        dimensions["KS"] = round2(contextual("KS"))
        dimensions["AT"] = round2(contextual("AT"))
        val profileCode = letters.joinToString("-")
        val profile = profiles.firstOrNull { it.code == profileCode }
        val profileName = profile?.name ?: if (profileCode.contains("X")) "Profil seimbang/hibrida" else profileCode
        val category = if (spec.all { (d, _, _) -> dimensions.getValue(d) in 47.0..53.0 }) "Cenderung seimbang" else "Preferensi terpetakan"
        val score = dimensions.values.average()
        val details = buildString {
            append(profile?.essence?.takeIf { it.isNotBlank() } ?: "Profil preferensi kerja $profileCode.")
            if (!profile?.communicationStyle.isNullOrBlank()) append(" Gaya komunikasi: ${profile!!.communicationStyle}")
            if (!profile?.strengths.isNullOrBlank()) append(" Kekuatan: ${profile!!.strengths}")
            if (!profile?.risks.isNullOrBlank()) append(" Area verifikasi: ${profile!!.risks}")
            if (!profile?.developmentRecommendation.isNullOrBlank()) append(" Pengembangan: ${profile!!.developmentRecommendation}")
            append(" Quality flag: $quality. ${definition.disclaimer}")
        }
        return CustomAssessmentResult(
            definition.assessmentId, score, "$profileCode • $profileName", category,
            "COMPLETED", quality, dimensions, details, profileCode, profileName
        )
    }

    fun wbs4(
        definition: AssessmentDefinition,
        answers: Map<String, String>,
        profiles: List<AssessmentProfile> = emptyList()
    ): CustomAssessmentResult {
        val required = definition.questions.filter { it.required && !it.practice }
        val parsed = required.associateWith { question ->
            answers[question.id]?.let { selected ->
                selected.toIntOrNull() ?: question.options.firstOrNull { it.code == selected }?.value
            }
        }
        val answered = parsed.values.count { it in 1..5 }
        if (answered != required.size) {
            return CustomAssessmentResult(
                definition.assessmentId, 0.0, "Hasil belum diterbitkan", "Tidak selesai",
                "INCOMPLETE", "INCOMPLETE", emptyMap(),
                "${required.size - answered} butir belum dijawab. Hasil final tidak diterbitkan. ${definition.disclaimer}"
            )
        }
        val frequency = parsed.values.filterNotNull().groupingBy { it }.eachCount()
        val straightLine = (frequency.values.maxOrNull() ?: 0).toDouble() / required.size
        val quality = if (straightLine >= 0.85) "REVIEW_REQUIRED" else "OK"
        val styles = listOf("H", "R", "S", "K")
        val scores = linkedMapOf<String, Double>()
        styles.forEach { style ->
            val items = required.filter { it.targetPole == style }
            val raw = items.sumOf { q ->
                val original = parsed[q] ?: 3
                val value = if (q.scoreDirection.equals("REVERSE", true)) 6 - original else original
                value * q.weight
            }
            scores[style] = round2(clamp(((raw - 16.0) / 64.0) * 100.0))
        }
        val ordered = scores.entries.sortedByDescending { it.value }
        val maxScore = ordered.first().value
        val top = ordered.filter { abs(it.value - maxScore) < 0.0001 }.map { it.key }
        val minScore = ordered.last().value
        val dominance: String
        val profileCode: String
        when {
            maxScore == minScore -> {
                dominance = "FLAT_PROFILE"; profileCode = "FLAT_PROFILE"
            }
            top.size >= 3 -> {
                dominance = "MULTI_PRIMARY_TIE"; profileCode = "MULTI_PRIMARY_TIE"
            }
            top.size == 2 -> {
                dominance = "TIED_PRIMARY"; profileCode = "TIED_PRIMARY"
            }
            else -> {
                val secondScore = ordered.drop(1).first().value
                val seconds = ordered.drop(1).filter { abs(it.value - secondScore) < 0.0001 }.map { it.key }
                if (seconds.size >= 2) {
                    dominance = "TIED_SECONDARY"
                    profileCode = "${top.first()}-${seconds.joinToString("/")}"
                } else {
                    val gap = maxScore - secondScore
                    dominance = if (gap <= 5.0) "CLOSE_BLEND" else "CLEAR_DOMINANCE"
                    profileCode = "${top.first()}-${seconds.first()}"
                }
            }
        }
        val profile = profiles.firstOrNull {
            it.code == profileCode || it.code == dominance || it.name.equals(profileCode, true)
        }
        val profileName = profile?.name ?: when (profileCode) {
            "FLAT_PROFILE" -> "Profil Merata"
            "TIED_PRIMARY" -> "Peringkat Pertama Setara"
            "MULTI_PRIMARY_TIE" -> "Tie Multipel"
            else -> profileCode
        }
        val details = buildString {
            append(profile?.essence?.takeIf { it.isNotBlank() } ?: "Profil perilaku kerja $profileName.")
            if (!profile?.strengths.isNullOrBlank()) append(" Kekuatan: ${profile!!.strengths}")
            if (!profile?.risks.isNullOrBlank()) append(" Area pengembangan: ${profile!!.risks}")
            if (!profile?.interviewNote.isNullOrBlank()) append(" Verifikasi wawancara: ${profile!!.interviewNote}")
            append(" Status dominansi: $dominance. Quality flag: $quality. ${definition.disclaimer}")
        }
        return CustomAssessmentResult(
            definition.assessmentId, scores.values.average(), "$profileCode • $profileName",
            dominance, "COMPLETED", quality, scores, details, profileCode, profileName
        )
    }

    fun reasoning(
        definition: AssessmentDefinition,
        answers: Map<String, String>,
        profiles: List<AssessmentProfile> = emptyList()
    ): CustomAssessmentResult {
        val active = definition.questions.filter { !it.practice }
        val answered = active.count { !answers[it.id].isNullOrBlank() }
        val completion = answered.toDouble() / active.size
        val status = when {
            completion >= 0.90 -> "COMPLETE"
            completion >= 0.75 -> "PARTIAL"
            else -> "INCOMPLETE"
        }
        val byDimension = active.groupBy { it.dimensionId }.mapValues { (_, items) ->
            items.count { q -> answers[q.id] == q.correctOption }.toDouble()
        }.toSortedMap()
        val total = active.count { q -> answers[q.id] == q.correctOption }
        val baseCategory = when (total) {
            in 32..40 -> "Kuat"
            in 24..31 -> "Memadai"
            in 16..23 -> "Berkembang"
            else -> "Perlu Verifikasi Lebih Lanjut"
        }
        val category = when (status) {
            "PARTIAL" -> "$baseCategory (Sementara)"
            "INCOMPLETE" -> "Tidak diterbitkan"
            else -> baseCategory
        }
        val profile = profiles.firstOrNull { it.code == baseCategory || it.name == baseCategory }
        val scorePercent = total.toDouble() / active.size * 100.0
        val topScore = byDimension.values.maxOrNull() ?: 0.0
        val topDimensions = byDimension.filterValues { it == topScore }.keys.joinToString(", ")
        val details = buildString {
            append(profile?.essence?.takeIf { it.isNotBlank() } ?: "Skor benar $total dari ${active.size}.")
            append(" Status penyelesaian: $status; dijawab $answered/${active.size}. ")
            append("Dimensi tertinggi: ${topDimensions.ifBlank { "belum tersedia" }}. ")
            append(definition.disclaimer)
        }
        return CustomAssessmentResult(
            definition.assessmentId, round2(scorePercent), "$total/${active.size} • $category",
            category, status, if (status == "COMPLETE") "OK" else status,
            byDimension, details, baseCategory, baseCategory
        )
    }

    fun speedAccuracy(input: SpeedAccuracyInput): CustomAssessmentResult {
        val answered = input.correct + input.wrong
        val presented = answered + input.omitted
        val total = presented + input.notReached
        val completionSpeed = if (input.effectiveMinutes > 0) presented / input.effectiveMinutes else 0.0
        val correctSpeed = if (input.effectiveMinutes > 0) input.correct / input.effectiveMinutes else 0.0
        val accuracy = if (answered > 0) input.correct.toDouble() / answered * 100.0 else 0.0
        val errorRatio = if (answered > 0) input.wrong.toDouble() / answered * 100.0 else 0.0
        val omission = if (presented > 0) input.omitted.toDouble() / presented * 100.0 else 0.0
        val notReached = if (total > 0) input.notReached.toDouble() / total * 100.0 else 0.0
        val speedNorm = clamp(correctSpeed / 6.0 * 100.0)
        val consistency = if (input.focusBlocks.size == 4 && input.focusBlocks.all { it.minutes > 0.0 }) {
            val throughput = input.focusBlocks.map { it.correct / it.minutes }
            val accuracies = input.focusBlocks.map {
                if (it.correct + it.wrong > 0) it.correct.toDouble() / (it.correct + it.wrong) * 100.0 else 0.0
            }
            val mean = throughput.average()
            val cv = if (mean > 0) sqrt(throughput.sumOf { (it - mean).pow(2) } / throughput.size) / mean else 1.0
            val rangeAccuracy = (accuracies.maxOrNull() ?: 0.0) - (accuracies.minOrNull() ?: 0.0)
            val decline = if (throughput.first() > 0) max(0.0, (throughput.first() - throughput.last()) / throughput.first() * 100.0) else 100.0
            0.50 * clamp(100.0 - 200.0 * cv) +
                0.30 * clamp(100.0 - 2.0 * rangeAccuracy) +
                0.20 * clamp(100.0 - 2.0 * decline)
        } else 0.0
        val pilotIndex = 0.35 * speedNorm + 0.45 * accuracy + 0.20 * consistency
        val valid = input.valid && input.focusBlocks.size == 4
        val profile = when {
            !valid -> "Hasil Ditahan"
            speedNorm >= 85.0 && accuracy >= 95.0 -> "Cepat - Teliti"
            speedNorm >= 85.0 && accuracy < 90.0 -> "Cepat - Berisiko"
            speedNorm < 65.0 && accuracy >= 95.0 -> "Deliberatif - Akurat"
            speedNorm >= 65.0 && accuracy >= 90.0 && consistency >= 70.0 -> "Seimbang - Stabil"
            else -> "Lambat - Tidak Stabil"
        }
        val category = when {
            !valid -> "Tidak diterbitkan"
            pilotIndex >= 85 -> "Sangat Tinggi"
            pilotIndex >= 75 -> "Tinggi"
            pilotIndex >= 60 -> "Sedang"
            pilotIndex >= 40 -> "Perlu Verifikasi"
            else -> "Rendah"
        }
        val dimensions = linkedMapOf(
            "Kecepatan Benar" to round2(correctSpeed),
            "Akurasi" to round2(accuracy),
            "Konsistensi" to round2(consistency),
            "Indeks Pilot" to round2(pilotIndex),
            "Omission" to round2(omission),
            "Not Reached" to round2(notReached)
        )
        val details = buildString {
            append("Benar ${input.correct}; salah ${input.wrong}; omission ${input.omitted}; not reached ${input.notReached}. ")
            append("Kecepatan penyelesaian ${round2(completionSpeed)}/menit; kecepatan benar ${round2(correctSpeed)}/menit; ")
            append("akurasi ${round2(accuracy)}%; rasio kesalahan ${round2(errorRatio)}%; konsistensi ${round2(consistency)}. ")
            if (!valid) append("Hasil ditahan: ${input.invalidReason.ifBlank { "sesi tidak valid" }}. ")
            append("Indeks pilot bukan norma psikometrik final dan wajib dibaca bersama kondisi administrasi serta bukti kerja lain.")
        }
        return CustomAssessmentResult(
            "SHRD-M4-SAW", if (valid) round2(pilotIndex) else 0.0,
            "$profile • $category", category,
            if (valid) "COMPLETE" else "INVALID_RETEST_REQUIRED",
            if (valid) "OK" else "REVIEW_REQUIRED", dimensions, details,
            profile.uppercase().replace(" - ", "_").replace(" ", "_"), profile
        )
    }

    // Legacy helpers retained for old report data and the inactive legacy typing screen.
    fun typing(reference: String, typed: String, seconds: Int): TypingResult {
        val durationMinutes = max(1, seconds).toDouble() / 60.0
        var correct = 0
        for (i in 0 until minOf(reference.length, typed.length)) if (reference[i] == typed[i]) correct++
        val errors = (typed.length - correct).coerceAtLeast(0)
        val gross = typed.length / 5.0 / durationMinutes
        val net = (gross - errors / durationMinutes).coerceAtLeast(0.0)
        val accuracy = if (typed.isEmpty()) 0.0 else correct.toDouble() / typed.length * 100.0
        return TypingResult(gross, net, typed.length / durationMinutes, accuracy.coerceIn(0.0, 100.0), errors, correct)
    }
}
