package id.djawa.hrdtools.domain

enum class AssessmentType(val label: String, val minutes: String) {
    MBTI("MBTI 16 Personalities", "5–10 menit"),
    DISC("DiSC Personality Test", "5–8 menit"),
    IQ("Tes IQ & Penalaran", "15 menit"),
    TYPING("Typing Test", "30 detik–5 menit")
}

data class ScaleQuestion(val id: Int, val text: String, val axis: String, val towardFirst: Boolean = true, val reversed: Boolean = false)
data class IqQuestion(val id: Int, val text: String, val options: List<String>, val correctIndex: Int, val category: String)
data class MbtiResult(val type: String, val percentages: Map<String, Int>)
data class DiscResult(val primary: String, val percentages: Map<String, Int>)
data class TypingResult(val grossWpm: Double, val netWpm: Double, val cpm: Double, val accuracy: Double, val errors: Int, val correctChars: Int)
