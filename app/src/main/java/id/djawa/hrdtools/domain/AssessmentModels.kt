package id.djawa.hrdtools.domain

enum class ScoringStrategy {
    BIPOLAR_PREFERENCE,
    MULTI_STYLE_POMP,
    KEYED_CORRECTNESS,
    TIMED_SPEED_ACCURACY
}

enum class AssessmentType(
    val assessmentId: String,
    val label: String,
    val minutes: String,
    val assetFolder: String,
    val strategy: ScoringStrategy,
    val instrumentVersion: String,
    val scoringVersion: String,
    val questionCount: Int
) {
    WP16("SHRD-M1-WP16", "16 Tipe Preferensi Kerja", "10–15 menit", "m1_wp16", ScoringStrategy.BIPOLAR_PREFERENCE, "1.1.0", "1.1.0", 64),
    WBS4("SHRD-M2-WBS4", "4 Gaya Perilaku Kerja", "12–18 menit", "m2_wbs4", ScoringStrategy.MULTI_STYLE_POMP, "1.1.0", "1.1.0", 64),
    REASONING("SHRD-M3-RC40", "Tes Penalaran Kognitif Nonklinis", "45 menit", "m3_reasoning", ScoringStrategy.KEYED_CORRECTNESS, "1.1-pilot", "1.1-pilot", 40),
    SPEED_ACCURACY("SHRD-M4-SAW", "Tes Kecepatan dan Akurasi Kerja", "22 menit aktif", "m4_speed_accuracy", ScoringStrategy.TIMED_SPEED_ACCURACY, "3.0-PILOT", "3.0-PILOT", 159);

    companion object {
        fun fromStored(value: String): AssessmentType? = entries.firstOrNull {
            it.name == value || it.assessmentId == value
        }

        fun displayLabel(value: String, legacy: Boolean = false): String = fromStored(value)?.label ?: when (value.uppercase()) {
            "MBTI" -> "Legacy v2.1 — 16 Personalities"
            "DISC" -> "Legacy v2.1 — DiSC"
            "IQ" -> "Legacy v2.1 — Tes Penalaran Lama"
            "TYPING" -> "Legacy v2.1 — Typing Test"
            else -> if (legacy) "Legacy v2.1 — $value" else value
        }
    }
}

data class AssessmentOption(
    val code: String,
    val label: String,
    val value: Int
)

data class AssessmentQuestion(
    val id: String,
    val order: Int,
    val text: String,
    val type: String,
    val options: List<AssessmentOption>,
    val dimensionId: String = "",
    val dimensionName: String = "",
    val targetPole: String = "",
    val scoreDirection: String = "NORMAL",
    val weight: Double = 1.0,
    val required: Boolean = true,
    val correctOption: String? = null,
    val rationale: String = "",
    val subtestId: String = "",
    val blockId: String = "",
    val stimulus1: String = "",
    val stimulus2: String = "",
    val practice: Boolean = false,
    val active: Boolean = true,
    val feedback: String = ""
)

data class AssessmentDefinition(
    val assessmentId: String,
    val name: String,
    val instrumentVersion: String,
    val scoringVersion: String,
    val schemaVersion: String = "1",
    val definitionChecksum: String = "",
    val strategy: ScoringStrategy,
    val questionCount: Int,
    val durationSeconds: Int,
    val estimatedDuration: String,
    val instructions: String,
    val disclaimer: String,
    val strictCountdown: Boolean,
    val randomizeQuestions: Boolean,
    val randomizeOptions: Boolean,
    val questions: List<AssessmentQuestion>
)

data class AssessmentProfile(
    val code: String,
    val name: String,
    val essence: String = "",
    val communicationStyle: String = "",
    val strengths: String = "",
    val risks: String = "",
    val supportingEnvironment: String = "",
    val interviewNote: String = "",
    val developmentRecommendation: String = "",
    val disclaimer: String = ""
)

data class CustomAssessmentResult(
    val assessmentId: String,
    val score: Double,
    val summary: String,
    val category: String,
    val status: String,
    val qualityStatus: String,
    val dimensionScores: Map<String, Double>,
    val details: String,
    val profileCode: String = "",
    val profileName: String = ""
)

data class SpeedBlockInput(
    val correct: Int,
    val wrong: Int,
    val minutes: Double
)

data class SpeedAccuracyInput(
    val correct: Int,
    val wrong: Int,
    val omitted: Int,
    val notReached: Int,
    val effectiveMinutes: Double,
    val focusBlocks: List<SpeedBlockInput>,
    val valid: Boolean = true,
    val invalidReason: String = ""
)

// Legacy models remain for backward-compatible report rendering and old stored results.
data class ScaleQuestion(val id: Int, val text: String, val axis: String, val towardFirst: Boolean = true, val reversed: Boolean = false)
data class IqQuestion(val id: Int, val text: String, val options: List<String>, val correctIndex: Int, val category: String)
data class MbtiResult(val type: String, val percentages: Map<String, Int>)
data class DiscResult(val primary: String, val percentages: Map<String, Int>)
data class TypingResult(val grossWpm: Double, val netWpm: Double, val cpm: Double, val accuracy: Double, val errors: Int, val correctChars: Int)
