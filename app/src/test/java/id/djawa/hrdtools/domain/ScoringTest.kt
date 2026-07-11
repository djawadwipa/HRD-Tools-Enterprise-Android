package id.djawa.hrdtools.domain

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ScoringTest {
    private fun text(path: String): String = checkNotNull(javaClass.classLoader?.getResource(path))
        .readText(Charsets.UTF_8)

    private fun definition(folder: String): AssessmentDefinition {
        val manifest = JSONObject(text("assessments/$folder/manifest.json"))
        val questionArray = JSONArray(text("assessments/$folder/questions.json"))
        val questions = (0 until questionArray.length()).map { index ->
            val q = questionArray.getJSONObject(index)
            val optionArray = q.optJSONArray("options") ?: JSONArray()
            val options = (0 until optionArray.length()).map { optionIndex ->
                val o = optionArray.getJSONObject(optionIndex)
                AssessmentOption(o.optString("code"), o.optString("label"), o.optInt("value"))
            }
            AssessmentQuestion(
                id = q.getString("id"),
                order = q.optInt("order", index + 1),
                text = q.optString("text"),
                type = q.optString("type"),
                options = options,
                dimensionId = q.optString("dimensionId"),
                dimensionName = q.optString("dimensionName"),
                targetPole = q.optString("targetPole"),
                scoreDirection = q.optString("scoreDirection", "NORMAL"),
                weight = q.optDouble("weight", 1.0),
                required = q.optBoolean("required", true),
                correctOption = q.optString("correctOption").takeIf { it.isNotBlank() },
                rationale = q.optString("rationale"),
                subtestId = q.optString("subtestId"),
                blockId = q.optString("blockId"),
                stimulus1 = q.optString("stimulus1"),
                stimulus2 = q.optString("stimulus2"),
                practice = q.optBoolean("practice", false),
                active = q.optBoolean("active", true),
                feedback = q.optString("feedback")
            )
        }
        return AssessmentDefinition(
            assessmentId = manifest.getString("assessmentId"),
            name = manifest.getString("name"),
            instrumentVersion = manifest.getString("instrumentVersion"),
            scoringVersion = manifest.getString("scoringVersion"),
            schemaVersion = manifest.opt("schemaVersion")?.toString() ?: "1",
            definitionChecksum = manifest.optString("checksumSha256"),
            strategy = ScoringStrategy.valueOf(manifest.getString("strategy")),
            questionCount = manifest.getInt("questionCount"),
            durationSeconds = manifest.optInt("durationSeconds"),
            estimatedDuration = manifest.optString("estimatedDuration"),
            instructions = manifest.optString("instructions"),
            disclaimer = manifest.optString("disclaimer"),
            strictCountdown = manifest.optBoolean("strictCountdown"),
            randomizeQuestions = manifest.optBoolean("randomizeQuestions"),
            randomizeOptions = manifest.optBoolean("randomizeOptions"),
            questions = questions
        )
    }

    private fun answers(json: JSONObject): Map<String, String> = json.keys().asSequence()
        .associateWith { json.opt(it).toString() }

    @Test fun allWp16GoldenCasesMatch() {
        val definition = definition("m1_wp16")
        val cases = JSONArray(text("assessments/m1_wp16/test_cases.json"))
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expected = case.getJSONObject("expected")
            val result = Scoring.wp16(definition, answers(case.getJSONObject("answers")))
            assertEquals(case.getString("caseId"), expected.getString("qualityStatus"), result.qualityStatus)
            if (result.status != "INCOMPLETE") {
                assertEquals(case.getString("caseId"), expected.getString("profileCode"), result.profileCode)
            } else {
                assertEquals("INCOMPLETE", result.status)
            }
        }
    }

    @Test fun allWbs4GoldenCasesMatch() {
        val definition = definition("m2_wbs4")
        val cases = JSONArray(text("assessments/m2_wbs4/test_cases.json"))
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expected = case.getJSONObject("expected")
            val result = Scoring.wbs4(definition, answers(case.getJSONObject("answers")))
            assertEquals(case.getString("caseId"), expected.getString("qualityStatus"), result.qualityStatus)
            if (result.status != "INCOMPLETE") {
                assertEquals(case.getString("caseId"), expected.getString("profileCode"), result.profileCode)
                assertEquals(case.getString("caseId"), expected.getString("dominanceStatus"), result.category)
                listOf("H", "R", "S", "K").forEach { key ->
                    assertEquals(case.getString("caseId") + ":" + key, expected.getDouble(key), result.dimensionScores.getValue(key), 0.011)
                }
            }
        }
    }

    @Test fun allReasoningGoldenCasesMatch() {
        val definition = definition("m3_reasoning")
        val cases = JSONArray(text("assessments/m3_reasoning/test_cases.json"))
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expected = case.getJSONObject("expected")
            val result = Scoring.reasoning(definition, answers(case.getJSONObject("answers")))
            assertEquals(case.getString("caseId"), expected.getString("status"), result.status)
            assertEquals(case.getString("caseId"), expected.getString("category"), result.category)
            val expectedPercent = expected.getInt("total") / 40.0 * 100.0
            assertEquals(case.getString("caseId"), expectedPercent, result.score, 0.011)
            listOf("POLA", "LOGIKA", "INFORMASI", "MASALAH", "KONSISTENSI").forEach { key ->
                assertEquals(case.getString("caseId") + ":" + key, expected.getDouble(key), result.dimensionScores.getValue(key), 0.011)
            }
        }
    }

    @Test fun allSpeedAccuracyGoldenCasesMatch() {
        val cases = JSONArray(text("assessments/m4_speed_accuracy/test_cases.json"))
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val blocks = (1..4).map { block ->
                SpeedBlockInput(
                    correct = case.getInt("B${block}_R"),
                    wrong = case.getInt("B${block}_W"),
                    minutes = case.getDouble("B${block}_T")
                )
            }
            val valid = case.getString("expected_validity").equals("VALID", true)
            val result = Scoring.speedAccuracy(
                SpeedAccuracyInput(
                    correct = case.getInt("R_total"),
                    wrong = case.getInt("W_total"),
                    omitted = case.getInt("O_total"),
                    notReached = case.getInt("U_total"),
                    effectiveMinutes = case.getDouble("effective_minutes"),
                    focusBlocks = blocks,
                    valid = valid,
                    invalidReason = if (valid) "" else "golden test invalid session"
                )
            )
            val tolerance = case.optDouble("tolerance", 0.02)
            assertEquals(case.getString("case_id"), case.getDouble("expected_accuracy"), result.dimensionScores.getValue("Akurasi"), tolerance)
            assertEquals(case.getString("case_id"), case.getDouble("expected_correct_speed"), result.dimensionScores.getValue("Kecepatan Benar"), tolerance)
            if (!case.isNull("expected_consistency")) {
                assertEquals(case.getString("case_id"), case.getDouble("expected_consistency"), result.dimensionScores.getValue("Konsistensi"), tolerance)
            }
            assertTrue(case.getString("case_id"), result.summary.startsWith(case.getString("expected_profile"), ignoreCase = true))
        }
    }

    @Test fun legacyTypingStillRendersOldResults() {
        val result = Scoring.typing("hello world", "hello world", 60)
        assertEquals(100.0, result.accuracy, 0.01)
        assertEquals(0, result.errors)
    }
}
