package id.djawa.hrdtools.domain

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

object AssessmentAssetLoader {
    private fun bytes(context: Context, path: String): ByteArray =
        context.assets.open(path).use { it.readBytes() }

    private fun text(context: Context, path: String): String =
        bytes(context, path).toString(Charsets.UTF_8)

    /**
     * Verifies the controlled assessment package before any content is loaded.
     * The checksum algorithm mirrors the build-time generator: concatenate the
     * raw bytes of every file listed in the manifest, sorted by file name, then
     * calculate SHA-256 over the resulting byte stream.
     */
    private fun verifyPackage(context: Context, base: String, manifest: JSONObject) {
        val expected = manifest.optString("checksumSha256")
        require(expected.matches(Regex("^[0-9a-fA-F]{64}$"))) {
            "Manifest asesmen tidak memiliki checksum SHA-256 yang valid: $base"
        }
        val filesArray = manifest.optJSONArray("files")
            ?: error("Manifest asesmen tidak memiliki daftar file: $base")
        val fileNames = buildList {
            for (i in 0 until filesArray.length()) {
                val name = filesArray.optString(i).trim()
                require(name.isNotBlank() && !name.contains("..") && !name.contains('/') && !name.contains('\\')) {
                    "Nama file paket asesmen tidak aman: $name"
                }
                add(name)
            }
        }.sorted()
        require(fileNames.isNotEmpty()) { "Paket asesmen kosong: $base" }
        require(fileNames.size == fileNames.distinct().size) { "Daftar file asesmen duplikat: $base" }

        val digest = MessageDigest.getInstance("SHA-256")
        fileNames.forEach { fileName -> digest.update(bytes(context, "$base/$fileName")) }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        require(actual.equals(expected, ignoreCase = true)) {
            "Checksum paket asesmen tidak cocok untuk ${manifest.optString("assessmentId", base)}"
        }
    }

    private fun dimensionIds(context: Context, base: String): Set<String> {
        val array = JSONArray(text(context, "$base/dimensions.json"))
        val keys = listOf("id", "DIMENSION_ID", "Code", "dimension_id", "STYLE_CODE")
        return buildSet {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                keys.forEach { key -> item.optString(key).takeIf { it.isNotBlank() }?.let(::add) }
            }
        }
    }

    private fun validateQuestions(
        manifest: JSONObject,
        questions: List<AssessmentQuestion>,
        validDimensionIds: Set<String>
    ) {
        require(questions.isNotEmpty()) { "Paket asesmen tidak memiliki pertanyaan" }
        require(questions.map { it.id }.distinct().size == questions.size) {
            "Kode pertanyaan duplikat pada ${manifest.optString("assessmentId")}"
        }
        questions.forEach { question ->
            require(question.id.isNotBlank()) { "Kode pertanyaan kosong" }
            require(question.options.map { it.code }.distinct().size == question.options.size) {
                "Kode opsi duplikat pada ${question.id}"
            }
            question.correctOption?.let { key ->
                require(question.options.any { it.code == key }) {
                    "Kunci jawaban $key tidak ditemukan pada ${question.id}"
                }
            }
            if (question.dimensionId.isNotBlank()) {
                require(question.dimensionId in validDimensionIds) {
                    "Dimensi ${question.dimensionId} tidak ditemukan untuk ${question.id}"
                }
            }
        }
        val scoredActiveCount = questions.count { it.active && !it.practice }
        val manifestCount = manifest.optInt("questionCount", -1)
        require(manifestCount >= 0 && scoredActiveCount == manifestCount) {
            "Jumlah butir aktif tidak cocok: manifest=$manifestCount, paket=$scoredActiveCount"
        }
    }

    fun loadDefinition(context: Context, type: AssessmentType): AssessmentDefinition {
        val base = "assessments/${type.assetFolder}"
        val manifest = JSONObject(text(context, "$base/manifest.json"))
        verifyPackage(context, base, manifest)
        val a = JSONObject(text(context, "$base/assessment.json"))
        require(a.getString("assessmentId") == manifest.getString("assessmentId")) {
            "Assessment ID berbeda antara manifest dan definition"
        }
        val q = JSONArray(text(context, "$base/questions.json"))
        val questions = buildList {
            for (i in 0 until q.length()) {
                val item = q.getJSONObject(i)
                val optionArray = item.optJSONArray("options") ?: JSONArray()
                val options = buildList {
                    for (j in 0 until optionArray.length()) {
                        val option = optionArray.getJSONObject(j)
                        add(
                            AssessmentOption(
                                code = option.optString("code"),
                                label = option.optString("label"),
                                value = option.optInt("value", j)
                            )
                        )
                    }
                }
                add(
                    AssessmentQuestion(
                        id = item.getString("id"),
                        order = item.optInt("order", i + 1),
                        text = item.optString("text"),
                        type = item.optString("type"),
                        options = options,
                        dimensionId = item.optString("dimensionId"),
                        dimensionName = item.optString("dimensionName"),
                        targetPole = item.optString("targetPole"),
                        scoreDirection = item.optString("scoreDirection", "NORMAL"),
                        weight = item.optDouble("weight", 1.0),
                        required = item.optBoolean("required", true),
                        correctOption = item.optString("correctOption").takeIf { it.isNotBlank() },
                        rationale = item.optString("rationale"),
                        subtestId = item.optString("subtestId"),
                        blockId = item.optString("blockId"),
                        stimulus1 = item.optString("stimulus1"),
                        stimulus2 = item.optString("stimulus2"),
                        practice = item.optBoolean("practice", false),
                        active = item.optBoolean("active", true),
                        feedback = item.optString("feedback")
                    )
                )
            }
        }
        validateQuestions(manifest, questions, dimensionIds(context, base))
        return AssessmentDefinition(
            assessmentId = a.getString("assessmentId"),
            name = a.getString("name"),
            instrumentVersion = a.getString("instrumentVersion"),
            scoringVersion = a.getString("scoringVersion"),
            schemaVersion = manifest.opt("schemaVersion")?.toString() ?: "1",
            definitionChecksum = manifest.optString("checksumSha256"),
            strategy = ScoringStrategy.valueOf(a.getString("strategy")),
            questionCount = a.getInt("questionCount"),
            durationSeconds = a.optInt("durationSeconds", 0),
            estimatedDuration = a.optString("estimatedDuration"),
            instructions = a.optString("instructions"),
            disclaimer = a.optString("disclaimer"),
            strictCountdown = a.optBoolean("strictCountdown", false),
            randomizeQuestions = a.optBoolean("randomizeQuestions", false),
            randomizeOptions = a.optBoolean("randomizeOptions", false),
            questions = questions.filter { it.active }
        )
    }

    fun loadProfiles(context: Context, type: AssessmentType): List<AssessmentProfile> {
        val path = "assessments/${type.assetFolder}/result_profiles.json"
        val array = JSONArray(text(context, path))
        return buildList {
            for (i in 0 until array.length()) {
                val p = array.getJSONObject(i)
                add(
                    AssessmentProfile(
                        code = p.optString("RESULT_CODE", p.optString("PROFILE_CODE", p.optString("profile_id", p.optString("Kategori")))),
                        name = p.optString("RESULT_NAME", p.optString("PROFILE_NAME", p.optString("nama_profil", p.optString("Kategori")))),
                        essence = p.optString("ESSENCE", p.optString("Narasi Otomatis", p.optString("kriteria_ringkas"))),
                        communicationStyle = p.optString("COMMUNICATION_STYLE"),
                        strengths = p.optString("STRENGTHS", p.optString("kekuatan")),
                        risks = p.optString("RISKS", p.optString("area_pengembangan")),
                        supportingEnvironment = p.optString("SUPPORTING_ENVIRONMENT"),
                        interviewNote = p.optString("INTERVIEW_NOTE", p.optString("catatan_pewawancara")),
                        developmentRecommendation = p.optString("DEVELOPMENT_RECOMMENDATION", p.optString("Tindak Lanjut", p.optString("verifikasi"))),
                        disclaimer = p.optString("DISCLAIMER")
                    )
                )
            }
        }
    }
}
