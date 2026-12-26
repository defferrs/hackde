package com.example.engine

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.Assessment
import com.example.data.model.FindingClassification
import com.example.data.model.ReportFormat
import com.example.data.model.SecurityFinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ExportedReportFile(
    val file: File,
    val contentUri: Uri,
    val mimeType: String,
    val format: ReportFormat
)

object ReportGenerator {
    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun exportReport(
        context: Context,
        assessment: Assessment,
        findings: List<SecurityFinding>,
        format: ReportFormat
    ): ExportedReportFile {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeName = assessment.targetName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
        val file = when (format) {
            ReportFormat.JSON -> File(reportsDir(context), "ethical_security_${safeName}_$stamp.json")
            ReportFormat.HTML -> File(reportsDir(context), "ethical_security_${safeName}_$stamp.html")
            ReportFormat.PDF -> File(reportsDir(context), "ethical_security_${safeName}_$stamp.pdf")
        }

        val mime = when (format) {
            ReportFormat.JSON -> "application/json"
            ReportFormat.HTML -> "text/html"
            ReportFormat.PDF -> "application/pdf"
        }

        when (format) {
            ReportFormat.JSON -> file.writeText(buildJson(assessment, findings))
            ReportFormat.HTML -> file.writeText(buildHtml(assessment, findings))
            ReportFormat.PDF -> writePdf(file, assessment, findings)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return ExportedReportFile(file, uri, mime, format)
    }

    fun buildExecutiveSummary(assessment: Assessment, findings: List<SecurityFinding>): String {
        val confirmed = findings.count { it.classification == FindingClassification.CONFIRMED.name }
        val potential = findings.count { it.classification == FindingClassification.POTENTIAL.name }
        val critical = findings.count { it.severity == "CRITICAL" }
        val fixed = findings.count { it.classification == FindingClassification.FIXED.name }
        return "Assessment for ${assessment.targetName} (${assessment.targetUrl}) completed ${assessment.completedChecks} checks " +
            "with ${findings.size} total findings: $confirmed Confirmed, $potential Potential, $critical Critical, $fixed Fixed. " +
            "Errors encountered: ${assessment.errorCount}."
    }

    private fun buildJson(assessment: Assessment, findings: List<SecurityFinding>): String {
        val root = JSONObject().apply {
            put("platform", "Hackde")
            put("generatedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
            put("assessment", JSONObject().apply {
                put("id", assessment.id)
                put("targetName", assessment.targetName)
                put("targetUrl", assessment.targetUrl)
                put("mode", assessment.mode)
                put("status", assessment.status)
                put("completedChecks", assessment.completedChecks)
                put("errorCount", assessment.errorCount)
                put("elapsedMs", assessment.elapsedMs)
                put("selectedModules", JSONArray(assessment.selectedModules))
                put("limitations", assessment.limitations)
                put("aiSummary", assessment.aiSummary)
            })
            put("executiveSummary", buildExecutiveSummary(assessment, findings))
            put("counts", JSONObject().apply {
                put("total", findings.size)
                put("confirmed", findings.count { it.classification == FindingClassification.CONFIRMED.name })
                put("potential", findings.count { it.classification == FindingClassification.POTENTIAL.name })
                put("needsReview", findings.count { it.classification == FindingClassification.NEEDS_REVIEW.name })
                put("fixed", findings.count { it.classification == FindingClassification.FIXED.name })
                put("critical", findings.count { it.severity == "CRITICAL" })
            })
            put("findings", JSONArray().apply {
                findings.forEach { f ->
                    put(JSONObject().apply {
                        put("title", f.title)
                        put("severity", f.severity)
                        put("confidence", f.confidence)
                        put("classification", f.classification)
                        put("evidenceOrigin", f.evidenceOrigin)
                        put("cweId", f.cweId)
                        put("owaspRef", f.owaspRef)
                        put("cveRef", f.cveRef)
                        put("moduleName", f.moduleName)
                        put("vulnerabilityCategory", f.vulnerabilityCategory)
                        put("detectionMethod", f.detectionMethod)
                        put(
                            "createdAt",
                            f.createdAt?.toDate()?.let { date ->
                                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("UTC")
                                }.format(date)
                            } ?: ""
                        )
                        put("affectedComponent", f.affectedComponent)
                        put("description", f.description)
                        put("evidenceCollected", f.evidenceCollected)
                        put("safeVerificationSteps", f.safeVerificationSteps)
                        put("expectedBehavior", f.expectedBehavior)
                        put("observedBehavior", f.observedBehavior)
                        put("potentialImpact", f.potentialImpact)
                        put("remediationAdvice", f.remediationAdvice)
                    })
                }
            })
        }
        return root.toString(2)
    }

    private fun buildHtml(assessment: Assessment, findings: List<SecurityFinding>): String {
        val sb = StringBuilder()
        sb.append(
            """
            <!DOCTYPE html><html lang="en"><head><meta charset="utf-8"/>
            <title>Hackde Report - ${escapeHtml(assessment.targetName)}</title>
            <style>
            body{font-family:system-ui,-apple-system,sans-serif;background:#070B14;color:#F1F5F9;margin:0;padding:32px;line-height:1.5;}
            .card{background:#0F1629;border:1px solid #243254;border-radius:14px;padding:20px;margin-bottom:18px;}
            h1,h2,h3{margin-top:0;color:#38BDF8;}
            .badge{display:inline-block;padding:3px 10px;border-radius:999px;font-size:12px;font-weight:700;margin-right:6px;}
            .sev-CRITICAL{background:#3B1219;color:#FCA5A5;} .sev-HIGH{background:#3B1F0F;color:#FDBA74;}
            .sev-MEDIUM{background:#3B2B0B;color:#FCD34D;} .sev-LOW,.sev-INFO{background:#0D2840;color:#7DD3FC;}
            pre{background:#070B14;border:1px solid #1B2746;border-radius:8px;padding:12px;overflow-x:auto;font-size:12px;white-space:pre-wrap;}
            .muted{color:#94A3B8;font-size:13px;}
            </style></head><body>
            """.trimIndent()
        )
        sb.append("<div class='card'><h1>Hackde — Assessment Report</h1>")
        sb.append("<p><strong>Target:</strong> ${escapeHtml(assessment.targetName)} (${escapeHtml(assessment.targetUrl)})<br/>")
        sb.append("<strong>Mode:</strong> ${escapeHtml(assessment.mode)} &nbsp;|&nbsp; <strong>Status:</strong> ${escapeHtml(assessment.status)}</p>")
        sb.append("<p>${escapeHtml(buildExecutiveSummary(assessment, findings))}</p>")
        if (assessment.limitations.isNotBlank()) {
            sb.append("<h3>Assessment Limitations</h3><pre>${escapeHtml(assessment.limitations)}</pre>")
        }
        sb.append("</div>")

        findings.forEachIndexed { i, f ->
            sb.append("<div class='card'>")
            sb.append("<div><span class='badge sev-${escapeHtml(f.severity)}'>${escapeHtml(f.severity)}</span>")
            sb.append("<span class='badge' style='background:#251A48;color:#DDD6FE;'>${escapeHtml(f.classification)}</span>")
            sb.append("<span class='muted'>Confidence: ${f.confidence}% | Origin: ${escapeHtml(f.evidenceOrigin)}</span></div>")
            sb.append("<h2>${i + 1}. ${escapeHtml(f.title)}</h2>")
            sb.append("<p><strong>Component:</strong> ${escapeHtml(f.affectedComponent)}</p>")
            if (f.vulnerabilityCategory.isNotBlank() || f.detectionMethod.isNotBlank()) {
                sb.append("<p class='muted'>Category: ${escapeHtml(f.vulnerabilityCategory)} | Method: ${escapeHtml(f.detectionMethod)}</p>")
            }
            if (f.cweId.isNotBlank() || f.owaspRef.isNotBlank()) {
                sb.append("<p class='muted'>References: ${escapeHtml(f.cweId)} ${escapeHtml(f.owaspRef)} ${escapeHtml(f.cveRef)}</p>")
            }
            sb.append("<p>${escapeHtml(f.description)}</p>")
            if (f.evidenceCollected.isNotBlank()) {
                sb.append("<h3>Evidence Collected</h3><pre>${escapeHtml(f.evidenceCollected)}</pre>")
            }
            if (f.safeVerificationSteps.isNotBlank()) {
                sb.append("<h3>Safe Verification Procedure</h3><pre>${escapeHtml(f.safeVerificationSteps)}</pre>")
            }
            if (f.remediationAdvice.isNotBlank()) {
                sb.append("<h3>Remediation</h3><p>${escapeHtml(f.remediationAdvice)}</p>")
            }
            sb.append("</div>")
        }
        sb.append("</body></html>")
        return sb.toString()
    }

    private fun writePdf(file: File, assessment: Assessment, findings: List<SecurityFinding>) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = 52f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            isAntiAlias = true
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 14f) {
            val maxChars = 78
            text.split("\n").forEach { rawLine ->
                var line = rawLine
                while (line.length > maxChars) {
                    val splitAt = line.lastIndexOf(' ', maxChars).takeIf { it > 20 } ?: maxChars
                    ensureSpace(lineHeight)
                    canvas.drawText(line.substring(0, splitAt), margin, y, paint)
                    y += lineHeight
                    line = line.substring(splitAt).trimStart()
                }
                ensureSpace(lineHeight)
                canvas.drawText(line, margin, y, paint)
                y += lineHeight
            }
        }

        canvas.drawText("Hackde — Assessment Report", margin, y, titlePaint)
        y += 24f
        drawWrapped("Target: ${assessment.targetName} (${assessment.targetUrl})", bodyPaint)
        drawWrapped("Mode: ${assessment.mode} | Status: ${assessment.status}", bodyPaint)
        y += 6f
        drawWrapped(buildExecutiveSummary(assessment, findings), bodyPaint)
        y += 10f
        if (assessment.limitations.isNotBlank()) {
            canvas.drawText("Limitations", margin, y, headingPaint)
            y += 15f
            drawWrapped(assessment.limitations, bodyPaint)
            y += 10f
        }

        findings.forEachIndexed { idx, f ->
            ensureSpace(80f)
            drawWrapped("${idx + 1}. [${f.severity} | ${f.classification} | ${f.confidence}%] ${f.title}", headingPaint, 15f)
            drawWrapped("Component: ${f.affectedComponent} | Origin: ${f.evidenceOrigin}", bodyPaint)
            if (f.vulnerabilityCategory.isNotBlank() || f.detectionMethod.isNotBlank()) {
                drawWrapped("Category: ${f.vulnerabilityCategory} | Method: ${f.detectionMethod}", bodyPaint)
            }
            if (f.cweId.isNotBlank() || f.owaspRef.isNotBlank()) {
                drawWrapped("Refs: ${f.cweId} ${f.owaspRef} ${f.cveRef}".trim(), bodyPaint)
            }
            drawWrapped(f.description.take(360), bodyPaint)
            if (f.remediationAdvice.isNotBlank()) {
                drawWrapped("Remediation: ${f.remediationAdvice.take(300)}", bodyPaint)
            }
            y += 10f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }
}
