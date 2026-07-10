package id.djawa.hrdtools.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object Scoring {
    fun mbti(questions: List<ScaleQuestion>, answers: List<Int>): MbtiResult {
        require(questions.size == answers.size)
        val scores = mutableMapOf("EI" to 0, "SN" to 0, "TF" to 0, "JP" to 0)
        val maxScores = mutableMapOf("EI" to 0, "SN" to 0, "TF" to 0, "JP" to 0)
        questions.forEachIndexed { i, q ->
            val centered = answers[i].coerceIn(1,7) - 4
            var direction = if (q.towardFirst) 1 else -1
            if (q.reversed) direction *= -1
            scores[q.axis] = scores.getValue(q.axis) + centered * direction
            maxScores[q.axis] = maxScores.getValue(q.axis) + 3
        }
        val letters = buildString {
            append(if (scores.getValue("EI") >= 0) 'E' else 'I')
            append(if (scores.getValue("SN") >= 0) 'S' else 'N')
            append(if (scores.getValue("TF") >= 0) 'T' else 'F')
            append(if (scores.getValue("JP") >= 0) 'J' else 'P')
        }
        val pct = scores.mapValues { (axis, score) ->
            (50 + abs(score).toDouble() / maxScores.getValue(axis) * 50).roundToInt().coerceIn(50,100)
        }
        return MbtiResult(letters, pct)
    }

    fun disc(questions: List<ScaleQuestion>, answers: List<Int>): DiscResult {
        require(questions.size == answers.size)
        val sums = mutableMapOf("D" to 0, "I" to 0, "S" to 0, "C" to 0)
        val counts = mutableMapOf("D" to 0, "I" to 0, "S" to 0, "C" to 0)
        questions.forEachIndexed { i,q -> sums[q.axis] = sums.getValue(q.axis) + answers[i].coerceIn(1,5); counts[q.axis] = counts.getValue(q.axis)+1 }
        val pct = sums.mapValues { (axis, score) -> ((score-counts.getValue(axis)).toDouble()/(counts.getValue(axis)*4)*100).roundToInt().coerceIn(0,100) }
        val ordered = pct.entries.sortedByDescending { it.value }
        val primary = if (ordered.size > 1 && ordered[0].value - ordered[1].value <= 8) ordered[0].key + ordered[1].key else ordered[0].key
        return DiscResult(primary,pct)
    }

    fun iq(questions: List<IqQuestion>, answers: List<Int>): Pair<Int, Map<String,Int>> {
        require(questions.size == answers.size)
        val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
        val overall = (correct.toDouble()/questions.size*100).roundToInt()
        val byCat = questions.groupBy { it.category }.mapValues { (_, qs) ->
            val ids = qs.map { it.id }.toSet(); val c = questions.indices.count { questions[it].id in ids && answers[it] == questions[it].correctIndex }
            (c.toDouble()/qs.size*100).roundToInt()
        }
        return overall to byCat
    }

    fun typing(reference: String, typed: String, seconds: Int): TypingResult {
        val durationMinutes = max(1,seconds).toDouble()/60.0
        var correct = 0
        for (i in 0 until minOf(reference.length, typed.length)) if (reference[i] == typed[i]) correct++
        // Only characters actually typed are evaluated. Unfinished reference text is not an error.
        val errors = (typed.length - correct).coerceAtLeast(0)
        val gross = typed.length/5.0/durationMinutes
        val net = (gross - errors/durationMinutes).coerceAtLeast(0.0)
        val accuracy = if (typed.isEmpty()) 0.0 else correct.toDouble()/typed.length*100.0
        return TypingResult(gross,net,typed.length/durationMinutes,accuracy.coerceIn(0.0,100.0),errors,correct)
    }
}

fun mbtiNarrative(type: String): String {
    val map = mapOf(
        "ISTJ" to "Terstruktur, bertanggung jawab, dan konsisten menjaga standar.", "ISFJ" to "Suportif, teliti, dan menjaga kebutuhan praktis tim.",
        "INFJ" to "Reflektif, berorientasi makna, dan peka terhadap perkembangan orang.", "INTJ" to "Strategis, mandiri, dan fokus pada sistem jangka panjang.",
        "ISTP" to "Pragmatis, tenang, dan efektif memecahkan masalah teknis.", "ISFP" to "Fleksibel, hangat, dan menghargai kebebasan bekerja.",
        "INFP" to "Berprinsip, kreatif, dan mencari keselarasan antara nilai dan pekerjaan.", "INTP" to "Analitis, konseptual, dan senang menguji logika suatu sistem.",
        "ESTP" to "Cepat bertindak, adaptif, dan nyaman menghadapi situasi dinamis.", "ESFP" to "Energik, ramah, dan responsif terhadap kebutuhan saat ini.",
        "ENFP" to "Antusias, imajinatif, dan cepat melihat kemungkinan pengembangan.", "ENTP" to "Eksploratif, argumentatif secara konstruktif, dan menyukai inovasi.",
        "ESTJ" to "Tegas, terorganisasi, dan berorientasi pada hasil yang terukur.", "ESFJ" to "Kooperatif, komunikatif, dan menjaga keterlibatan kelompok.",
        "ENFJ" to "Persuasif, empatik, dan mampu menggerakkan kolaborasi.", "ENTJ" to "Strategis, tegas, dan nyaman mengarahkan sumber daya menuju target."
    )
    return map[type] ?: "Profil preferensi kerja yang perlu dipahami bersama konteks dan pengalaman peserta."
}

fun discNarrative(profile: String): String = when(profile.firstOrNull()) {
    'D' -> "Berorientasi hasil, langsung, cepat mengambil keputusan, dan menyukai tantangan."
    'I' -> "Persuasif, ekspresif, optimistis, dan kuat membangun relasi."
    'S' -> "Stabil, sabar, suportif, dan menjaga konsistensi tim."
    'C' -> "Analitis, teliti, berhati-hati, dan fokus pada kualitas serta standar."
    else -> "Profil perilaku kerja perlu divalidasi melalui observasi dan wawancara."
}
