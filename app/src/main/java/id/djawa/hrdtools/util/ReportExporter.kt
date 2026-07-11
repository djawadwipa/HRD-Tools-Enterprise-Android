package id.djawa.hrdtools.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import id.djawa.hrdtools.R
import id.djawa.hrdtools.data.AssessmentResultEntity
import id.djawa.hrdtools.data.ParticipantEntity
import id.djawa.hrdtools.domain.AssessmentType
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {
    fun pdf(
        context: Context,
        participant: ParticipantEntity,
        result: AssessmentResultEntity,
        companyName: String = "Sinergi HRD Enterprise",
        assessorName: String = ""
    ): ByteArray {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 59, 90)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(123, 157, 115)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(33, 33, 33)
            textSize = 12f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(117, 117, 117)
            textSize = 9f
        }

        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo_horizontal_light)
        canvas.drawBitmap(logo, null, RectF(36f, 28f, 300f, 98f), null)

        canvas.drawText("LAPORAN ASESMEN ENTERPRISE", 36f, 135f, titlePaint)
        canvas.drawLine(
            36f,
            150f,
            559f,
            150f,
            Paint().apply {
                color = Color.rgb(212, 175, 55)
                strokeWidth = 3f
            }
        )

        var y = 180f
        canvas.drawText(companyName.ifBlank { "Sinergi HRD Enterprise" }, 36f, y, bodyPaint)
        y += 18f
        if (assessorName.isNotBlank()) {
            canvas.drawText("Assessor: $assessorName", 36f, y, bodyPaint)
            y += 24f
        } else {
            y += 8f
        }
        canvas.drawText("Peserta", 36f, y, headingPaint)
        y += 28f
        canvas.drawText("Nama: ${participant.name}", 36f, y, bodyPaint)
        y += 20f
        canvas.drawText("Kode: ${participant.code}", 36f, y, bodyPaint)
        y += 20f
        canvas.drawText("Posisi: ${participant.position}", 36f, y, bodyPaint)
        y += 20f
        canvas.drawText("Batch: ${participant.batch}", 36f, y, bodyPaint)
        y += 38f

        canvas.drawText("Hasil ${AssessmentType.displayLabel(result.type, result.isLegacy)}", 36f, y, headingPaint)
        y += 30f
        val resultPaint = Paint(headingPaint).apply { textSize = 28f }
        canvas.drawText(result.summary, 36f, y, resultPaint)
        y += 34f
        canvas.drawText("Skor sistem: ${"%.1f".format(result.score)}", 36f, y, bodyPaint)
        y += 28f

        y = drawWrapped(canvas, result.details, 36f, y, 520f, bodyPaint, 18f)
        y += 25f
        canvas.drawText("Catatan penggunaan", 36f, y, headingPaint)
        y += 25f
        drawWrapped(
            canvas,
            "Hasil asesmen bersifat indikatif dan bukan diagnosis psikologis. " +
                "Gunakan bersama wawancara, pengalaman, referensi, dan bukti kompetensi lain. " +
                "Jangan menjadikan hasil ini sebagai satu-satunya dasar keputusan ketenagakerjaan.",
            36f,
            y,
            520f,
            bodyPaint,
            18f
        )

        canvas.drawText(
            "Sinergi HRD Enterprise • Developed by ${context.getString(R.string.developer_name)} • ${context.getString(R.string.developer_email)}",
            36f,
            810f,
            smallPaint
        )
        canvas.drawText(
            SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id")).format(Date()),
            455f,
            810f,
            smallPaint
        )

        document.finishPage(page)
        val output = ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        var y = startY
        var current = ""
        text.split(" ").forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                canvas.drawText(current, x, y, paint)
                y += lineHeight
                current = word
            } else {
                current = candidate
            }
        }
        if (current.isNotEmpty()) {
            canvas.drawText(current, x, y, paint)
            y += lineHeight
        }
        return y
    }

    fun csv(participant: ParticipantEntity, result: AssessmentResultEntity): ByteArray {
        val header = listOf(
            "participant_code",
            "participant_name",
            "position",
            "batch",
            "assessment_type",
            "score",
            "summary",
            "details",
            "instrument_version",
            "scoring_version",
            "schema_version",
            "definition_checksum",
            "session_id",
            "legacy",
            "completed_at"
        )
        val values = listOf(
            participant.code,
            participant.name,
            participant.position,
            participant.batch,
            result.type,
            result.score,
            result.summary,
            result.details,
            result.instrumentVersion,
            result.scoringVersion,
            result.schemaVersion,
            result.definitionChecksum,
            result.sessionId,
            result.isLegacy,
            result.completedAt
        )
        return buildString {
            appendLine(header.joinToString(","))
            appendLine(values.joinToString(",") { csvCell(it.toString()) })
        }.toByteArray(Charsets.UTF_8)
    }

    private fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    fun json(
        participant: ParticipantEntity,
        result: AssessmentResultEntity,
        companyName: String = "Sinergi HRD Enterprise",
        assessorName: String = ""
    ): ByteArray {
        val root = JSONObject()
            .put("app", "Sinergi HRD Enterprise")
            .put("developer", "Djawa Dwipa")
            .put("developerEmail", "fanyagung@gmail.com")
            .put("companyName", companyName)
            .put("assessorName", assessorName)
            .put(
                "participant",
                JSONObject()
                    .put("code", participant.code)
                    .put("name", participant.name)
                    .put("position", participant.position)
                    .put("batch", participant.batch)
            )
            .put(
                "result",
                JSONObject()
                    .put("type", result.type)
                    .put("score", result.score)
                    .put("summary", result.summary)
                    .put("details", result.details)
                    .put("instrumentVersion", result.instrumentVersion)
                    .put("scoringVersion", result.scoringVersion)
                    .put("schemaVersion", result.schemaVersion)
                    .put("definitionChecksum", result.definitionChecksum)
                    .put("sessionId", result.sessionId)
                    .put("legacy", result.isLegacy)
                    .put("completedAt", result.completedAt)
            )
        return root.toString(2).toByteArray(Charsets.UTF_8)
    }

    fun write(context: Context, uri: Uri, bytes: ByteArray) {
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
    }

    fun sharePdf(
        context: Context,
        participant: ParticipantEntity,
        result: AssessmentResultEntity,
        companyName: String = "Sinergi HRD Enterprise",
        assessorName: String = ""
    ) {
        val directory = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(directory, "Sinergi-HRD-${participant.code}-${result.type}.pdf")
        file.writeBytes(pdf(context, participant, result, companyName, assessorName))
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan laporan"))
    }

    fun print(
        context: Context,
        participant: ParticipantEntity,
        result: AssessmentResultEntity,
        companyName: String = "Sinergi HRD Enterprise",
        assessorName: String = ""
    ) {
        val bytes = pdf(context, participant, result, companyName, assessorName)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("Sinergi-HRD-${participant.code}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal,
                callback: WriteResultCallback
            ) {
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { it.write(bytes) }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.message)
                }
            }
        }
        printManager.print("Sinergi HRD - ${participant.name}", adapter, null)
    }
}
