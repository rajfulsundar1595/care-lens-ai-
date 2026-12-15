package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.SymptomRecord
import com.example.model.UserProfile
import com.example.model.WellnessLog
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {

    fun generateHealthReportPdf(
        context: Context,
        profile: UserProfile?,
        medications: List<Medication>,
        medicationLogs: List<MedicationLog>,
        symptoms: List<SymptomRecord>,
        wellnessLogs: List<WellnessLog>
    ): Result<Uri> = runCatching {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0284C7")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 15f) {
            val words = text.split(" ")
            val line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > contentWidth) {
                    ensureSpace(lineHeight)
                    canvas.drawText(line.toString(), margin, y, paint)
                    y += lineHeight
                    line.clear()
                    line.append(word)
                } else {
                    if (line.isNotEmpty()) line.append(" ")
                    line.append(word)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight)
                canvas.drawText(line.toString(), margin, y, paint)
                y += lineHeight
            }
        }

        // Header
        canvas.drawText("CareLens — Personal Health & Wellness Summary", margin, y, titlePaint)
        y += 18f
        canvas.drawText(
            "Generated ${DateUtils.todayKey()} | Patient: ${profile?.displayName ?: "CareLens Member"} (Age: ${profile?.age ?: "--"})",
            margin,
            y,
            subtitlePaint
        )
        y += 14f
        drawWrapped(
            "Notice: This summary clearly separates User-Entered Health Records from On-device Educational Observations. CareLens does not diagnose medical conditions.",
            mutedPaint,
            13f
        )
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 20f

        // Section 1: User-Entered Wellness Trends
        ensureSpace(60f)
        canvas.drawText("1. User-Entered Wellness & Activity Summary (Last 7 Days)", margin, y, sectionPaint)
        y += 18f
        val recentLogs = wellnessLogs.take(7)
        if (recentLogs.isEmpty()) {
            drawWrapped("No wellness logs recorded yet.", bodyPaint)
        } else {
            val avgSteps = recentLogs.map { it.steps }.average().toInt()
            val avgWater = recentLogs.map { it.waterMl }.average().toInt()
            val avgSleep = recentLogs.map { it.sleepHours }.average()
            val hasDemo = recentLogs.any { it.sampleData }
            drawWrapped(
                "Average Steps: $avgSteps/day | Avg Hydration: ${avgWater} ml/day | Avg Sleep: ${"%.1f".format(avgSleep)} hrs/night" +
                    if (hasDemo) " (Includes Sample Demo Data)" else "",
                bodyPaint
            )
            y += 4f
            recentLogs.forEach { log ->
                val tag = if (log.sampleData) "[Sample Demo]" else "[User Entered]"
                drawWrapped(
                    "${log.dateKey} $tag — Steps: ${log.steps}, Active: ${log.activeMinutes}m, Water: ${log.waterMl}ml, Sleep: ${log.sleepHours}h, Mood: ${log.mood}",
                    mutedPaint,
                    14f
                )
            }
        }
        y += 12f

        // Section 2: User-Entered Medications & Adherence
        ensureSpace(60f)
        canvas.drawText("2. User-Entered Medications & Adherence", margin, y, sectionPaint)
        y += 18f
        val takenCount = medicationLogs.count { it.status == "taken" }
        val totalLogs = medicationLogs.size
        val adherencePct = if (totalLogs > 0) (takenCount * 100 / totalLogs) else 0
        drawWrapped("Recorded Dose Adherence: $takenCount of $totalLogs logged doses taken ($adherencePct%).", bodyPaint)
        y += 4f
        if (medications.isEmpty()) {
            drawWrapped("No medications added.", bodyPaint)
        } else {
            medications.forEach { med ->
                val times = if (med.reminderTimes.isEmpty()) "No reminder times" else med.reminderTimes.joinToString(", ")
                drawWrapped(
                    "• ${med.name} (${med.strength.ifBlank { "strength unspecified" }}) — Schedule: ${med.scheduleLabel} | Times: $times | Source: ${med.source}",
                    bodyPaint
                )
            }
        }
        y += 12f

        // Section 3: Symptom History & AI Educational Observations
        ensureSpace(60f)
        canvas.drawText("3. Symptom History (User-Entered vs. On-device Observations)", margin, y, sectionPaint)
        y += 18f
        if (symptoms.isEmpty()) {
            drawWrapped("No symptom entries recorded.", bodyPaint)
        } else {
            symptoms.take(8).forEach { sym ->
                drawWrapped(
                    "[User Entered] ${DateUtils.formatTimestamp(sym.createdAt)} — \"${sym.description}\" (Duration: ${sym.duration}, Severity: ${sym.severity}/10, Input: ${sym.inputSource})",
                    bodyPaint
                )
                if (sym.aiSummary.isNotBlank()) {
                    drawWrapped(
                        "[On-device Non-Diagnostic Observation] ${sym.aiSummary} When to seek care: ${sym.whenToSeekCare}",
                        mutedPaint,
                        14f
                    )
                }
                y += 4f
            }
        }

        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, "CareLens_Health_Report_${DateUtils.todayKey()}.pdf")
        FileOutputStream(outFile).use { stream ->
            pdfDocument.writeTo(stream)
        }
        pdfDocument.close()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
}
