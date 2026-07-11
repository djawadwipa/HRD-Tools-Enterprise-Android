package id.djawa.hrdtools.data

import android.content.Context
import androidx.room.withTransaction
import id.djawa.hrdtools.domain.AssessmentAssetLoader
import id.djawa.hrdtools.domain.AssessmentType
import org.json.JSONObject

object CustomAssessmentBootstrapper {
    suspend fun sync(context: Context, db: HrdDatabase) {
        val dao = db.dao()
        AssessmentType.entries.forEach { type ->
            val definition = AssessmentAssetLoader.loadDefinition(context, type)
            val profiles = AssessmentAssetLoader.loadProfiles(context, type)
            val root = "assessments/${type.assetFolder}"
            val manifestText = context.assets.open("$root/manifest.json").bufferedReader().use { it.readText() }
            val manifest = JSONObject(manifestText)
            val scoringJson = context.assets.open("$root/scoring.json").bufferedReader().use { it.readText() }
            val checksum = manifest.optString("checksumSha256")
            val schemaVersion = manifest.opt("schemaVersion")?.toString() ?: "1"

            db.withTransaction {
                dao.upsertCustomDefinition(
                    AssessmentDefinitionEntity(
                        assessmentId = definition.assessmentId,
                        name = definition.name,
                        active = true,
                        strategy = definition.strategy.name,
                        currentInstrumentVersion = definition.instrumentVersion,
                        currentScoringVersion = definition.scoringVersion,
                        questionCount = definition.questionCount,
                        durationSeconds = definition.durationSeconds,
                        assetFolder = type.assetFolder,
                        checksum = checksum
                    )
                )
                dao.upsertCustomVersion(
                    AssessmentVersionEntity(
                        assessmentId = definition.assessmentId,
                        instrumentVersion = definition.instrumentVersion,
                        scoringVersion = definition.scoringVersion,
                        schemaVersion = schemaVersion,
                        checksum = checksum,
                        status = "ACTIVE_PILOT"
                    )
                )

                dao.deleteCustomSections(definition.assessmentId)
                dao.deleteCustomDimensions(definition.assessmentId)
                dao.deleteCustomQuestions(definition.assessmentId)
                dao.deleteCustomOptions(definition.assessmentId)
                dao.deleteCustomScoringRules(definition.assessmentId)
                dao.deleteCustomProfiles(definition.assessmentId)

                val sections = definition.questions
                    .map { it.subtestId.ifBlank { "MAIN" } }
                    .distinct()
                    .mapIndexed { index, sectionId ->
                        val meta = manifest.optJSONArray("subtests")?.let { array ->
                            (0 until array.length()).map { array.getJSONObject(it) }.firstOrNull { it.optString("id") == sectionId }
                        }
                        AssessmentSectionEntity(
                            assessmentId = definition.assessmentId,
                            sectionId = sectionId,
                            name = meta?.optString("name")?.takeIf { it.isNotBlank() } ?: if (sectionId == "MAIN") "Instrumen Utama" else sectionId,
                            orderIndex = index,
                            durationSeconds = meta?.optInt("durationSeconds") ?: definition.durationSeconds
                        )
                    }
                if (sections.isNotEmpty()) dao.upsertCustomSections(sections)

                val dimensions = definition.questions
                    .filter { it.dimensionId.isNotBlank() }
                    .groupBy { it.dimensionId }
                    .map { (dimensionId, questions) ->
                        AssessmentDimensionEntity(
                            assessmentId = definition.assessmentId,
                            dimensionId = dimensionId,
                            name = questions.first().dimensionName.ifBlank { dimensionId }
                        )
                    }
                if (dimensions.isNotEmpty()) dao.upsertCustomDimensions(dimensions)

                dao.upsertCustomQuestions(definition.questions.map { question ->
                    AssessmentQuestionEntity(
                        assessmentId = definition.assessmentId,
                        questionId = question.id,
                        orderIndex = question.order,
                        sectionId = question.subtestId.ifBlank { "MAIN" },
                        text = question.text,
                        questionType = question.type,
                        dimensionId = question.dimensionId,
                        targetPole = question.targetPole,
                        scoreDirection = question.scoreDirection,
                        weight = question.weight,
                        required = question.required,
                        correctOption = question.correctOption,
                        rationale = question.rationale,
                        stimulus1 = question.stimulus1,
                        stimulus2 = question.stimulus2,
                        blockId = question.blockId,
                        practice = question.practice,
                        active = question.active
                    )
                })
                val options = definition.questions.flatMap { question ->
                    question.options.mapIndexed { index, option ->
                        AssessmentOptionEntity(
                            assessmentId = definition.assessmentId,
                            questionId = question.id,
                            optionCode = option.code,
                            label = option.label,
                            numericValue = option.value,
                            orderIndex = index
                        )
                    }
                }
                if (options.isNotEmpty()) dao.upsertCustomOptions(options)
                dao.upsertCustomScoringRule(
                    ScoringRuleEntity(
                        assessmentId = definition.assessmentId,
                        ruleId = "PRIMARY",
                        strategy = definition.strategy.name,
                        configurationJson = scoringJson,
                        scoringVersion = definition.scoringVersion
                    )
                )
                if (profiles.isNotEmpty()) {
                    dao.upsertCustomProfiles(profiles.map { profile ->
                        val narrative = JSONObject()
                            .put("essence", profile.essence)
                            .put("communicationStyle", profile.communicationStyle)
                            .put("strengths", profile.strengths)
                            .put("risks", profile.risks)
                            .put("supportingEnvironment", profile.supportingEnvironment)
                            .put("interviewNote", profile.interviewNote)
                            .put("developmentRecommendation", profile.developmentRecommendation)
                            .put("disclaimer", profile.disclaimer)
                            .toString()
                        ResultProfileEntity(
                            assessmentId = definition.assessmentId,
                            profileCode = profile.code,
                            name = profile.name,
                            narrativeJson = narrative,
                            instrumentVersion = definition.instrumentVersion
                        )
                    })
                }
            }
        }
    }
}
