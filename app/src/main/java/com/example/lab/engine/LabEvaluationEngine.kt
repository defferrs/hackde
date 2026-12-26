package com.example.lab.engine

import com.example.lab.data.CriterionFeedback
import com.example.lab.data.LabEvaluationResult
import com.example.lab.data.LabEvaluationStatus
import com.example.lab.data.LabInvestigationSubmission
import com.example.lab.data.LabScenario
import com.example.lab.data.LocalizedText

/**
 * Pure Kotlin deterministic evaluator for Practice Lab manual vulnerability investigations.
 * Grades learners across 6 transparent criteria (total 100 pts) without any external
 * network calls or reliance on AI to declare whether a scenario vulnerability exists.
 */
object LabEvaluationEngine {

    private val EXTERNAL_SCHEME_REGEX = Regex("^\\s*(?:https?|ftp|ssh|telnet|file)://", RegexOption.IGNORE_CASE)

    /**
     * Isolation guard ensuring Security Lab environments only ever use
     * synthetic lab identifiers rather than arbitrary external URLs.
     */
    fun isIsolatedTrainingTarget(label: String): Boolean {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return false
        if (EXTERNAL_SCHEME_REGEX.containsMatchIn(trimmed)) return false
        return trimmed.contains("TRAINING / SIMULATED", ignoreCase = true) ||
            trimmed.contains("lab://", ignoreCase = true)
    }

    fun evaluate(
        scenario: LabScenario,
        submission: LabInvestigationSubmission
    ): LabEvaluationResult {
        val criteria = mutableListOf<CriterionFeedback>()

        // 1. Vulnerability exists (20 pts)
        val existsMatch = submission.vulnerabilityExists == scenario.hasVulnerability
        criteria += CriterionFeedback(
            labelId = "Keberadaan Kerentanan",
            labelEn = "Vulnerability Presence",
            score = if (existsMatch) 20 else 0,
            maxScore = 20,
            verdict = if (existsMatch) "CORRECT_ID" else "INCORRECT_CONCLUSION",
            detail = if (existsMatch) {
                if (scenario.hasVulnerability) {
                    LocalizedText(
                        "Tepat. Skenario ini memang mengandung kelemahan keamanan terisolasi.",
                        "Correct. This scenario contains an isolated security weakness."
                    )
                } else {
                    LocalizedText(
                        "Tepat! Skenario kontrol ini sudah diamankan dengan baik (tidak ada kerentanan yang dikonfirmasi).",
                        "Correct! This control scenario is properly hardened (no confirmed vulnerability)."
                    )
                }
            } else {
                if (scenario.hasVulnerability) {
                    LocalizedText(
                        "Kesimpulan keliru: ada bukti kelemahan keamanan pada kode/respons simulasi.",
                        "Incorrect conclusion: the simulated code/response contains evidence of a weakness."
                    )
                } else {
                    LocalizedText(
                        "False positive: skenario kontrol ini sudah aman; jangan menyimpulkan celah tanpa bukti teknis.",
                        "False positive: this control scenario is already secure; avoid flagging flaws without evidence."
                    )
                }
            }
        )

        // Special handling for clean control scenario (no vulnerability expected)
        if (!scenario.hasVulnerability) {
            return evaluateCleanControl(scenario, submission, existsMatch, criteria)
        }

        // 2. Vulnerability type (20 pts)
        val typeScore = scoreKeywords(
            answer = submission.vulnerabilityType,
            keywords = scenario.expectedVulnKeywords,
            maxScore = 20,
            minHitsForFull = 1
        )
        criteria += CriterionFeedback(
            labelId = "Jenis Kerentanan",
            labelEn = "Vulnerability Type",
            score = typeScore,
            maxScore = 20,
            verdict = when {
                typeScore >= 20 -> "CORRECT_ID"
                typeScore > 0 -> "PARTIAL_ID"
                submission.vulnerabilityType.isBlank() -> "UNSUPPORTED_ASSUMPTION"
                else -> "INCORRECT_CONCLUSION"
            },
            detail = if (typeScore >= 20) {
                LocalizedText(
                    "Identifikasi tepat mengarah ke ${scenario.expectedVulnType} (${scenario.cweId}).",
                    "Accurate identification matching ${scenario.expectedVulnType} (${scenario.cweId})."
                )
            } else {
                LocalizedText(
                    "Jawaban belum cocok dengan klasifikasi utama (${scenario.expectedVulnType} / ${scenario.cweId}).",
                    "Your classification did not clearly match ${scenario.expectedVulnType} (${scenario.cweId})."
                )
            }
        )

        // 3. Affected component (15 pts)
        val compScore = scoreKeywords(
            answer = submission.affectedComponent,
            keywords = scenario.expectedComponentKeywords,
            maxScore = 15,
            minHitsForFull = 2
        )
        criteria += CriterionFeedback(
            labelId = "Komponen Terdampak",
            labelEn = "Affected Component",
            score = compScore,
            maxScore = 15,
            verdict = verdictFor(compScore, 15, submission.affectedComponent),
            detail = if (compScore >= 12) {
                LocalizedText(
                    "Komponen terdampak sesuai: ${scenario.expectedComponent}.",
                    "Correctly identified affected component: ${scenario.expectedComponent}."
                )
            } else {
                LocalizedText(
                    "Sebutkan endpoint/fungsi spesifik seperti: ${scenario.expectedComponent}.",
                    "Point to the specific endpoint/function such as: ${scenario.expectedComponent}."
                )
            }
        )

        // 4. Why insecure reasoning (15 pts)
        val reasonScore = scoreKeywords(
            answer = submission.whyInsecure,
            keywords = scenario.insecureReasonKeywords,
            maxScore = 15,
            minHitsForFull = 2
        )
        criteria += CriterionFeedback(
            labelId = "Alasan Tidak Aman",
            labelEn = "Insecure Reasoning",
            score = reasonScore,
            maxScore = 15,
            verdict = verdictFor(reasonScore, 15, submission.whyInsecure),
            detail = if (reasonScore >= 12) {
                LocalizedText(
                    "Penjelasan akar masalah sudah jelas dan berbasis risiko teknis.",
                    "Clear root-cause explanation grounded in technical risk."
                )
            } else {
                LocalizedText(
                    "Perkuat alasan teknis mengapa pola tersebut melanggar prinsip keamanan.",
                    "Elaborate on why this design pattern violates defensive security principles."
                )
            }
        )

        // 5. Supporting evidence cited (15 pts)
        val evidenceScore = scoreKeywords(
            answer = submission.supportingEvidence,
            keywords = scenario.evidenceKeywords,
            maxScore = 15,
            minHitsForFull = 2
        )
        criteria += CriterionFeedback(
            labelId = "Bukti Pendukung",
            labelEn = "Supporting Evidence",
            score = evidenceScore,
            maxScore = 15,
            verdict = when {
                evidenceScore >= 12 -> "CORRECT_ID"
                evidenceScore > 0 -> "PARTIAL_ID"
                else -> "UNSUPPORTED_ASSUMPTION"
            },
            detail = if (evidenceScore >= 12) {
                LocalizedText(
                    "Bagus — Anda mengutip bukti konkret dari kode/respons simulasi.",
                    "Good — you cited concrete evidence from the simulated code or response."
                )
            } else {
                LocalizedText(
                    "Asumsi belum didukung bukti spesifik. Kutip baris kode, header, atau log yang terlihat di skenario.",
                    "Claim needs concrete evidence. Quote the relevant code line, header, or log entry shown."
                )
            }
        )

        // 6. Remediation guidance (15 pts)
        val remScore = scoreKeywords(
            answer = submission.proposedRemediation,
            keywords = scenario.remediationKeywords,
            maxScore = 15,
            minHitsForFull = 2
        )
        criteria += CriterionFeedback(
            labelId = "Rencana Perbaikan",
            labelEn = "Remediation Guidance",
            score = remScore,
            maxScore = 15,
            verdict = verdictFor(remScore, 15, submission.proposedRemediation),
            detail = if (remScore >= 12) {
                LocalizedText(
                    "Langkah perbaikan relevan dan mengurangi akar masalah.",
                    "Remediation directly addresses the underlying root cause."
                )
            } else {
                LocalizedText(
                    "Usulkan mitigasi defensif spesifik untuk mencegah kerentanan ini terulang.",
                    "Include specific defensive controls that eliminate the root cause."
                )
            }
        )

        val total = criteria.sumOf { it.score }
        val status = when {
            !existsMatch -> LabEvaluationStatus.INCORRECT
            total >= 80 -> LabEvaluationStatus.CORRECT
            total >= 40 -> LabEvaluationStatus.PARTIAL
            else -> LabEvaluationStatus.INCORRECT
        }

        val summary = when (status) {
            LabEvaluationStatus.CORRECT -> LocalizedText(
                "Evaluasi Tepat ($total/100)! Identifikasi, bukti, dan perbaikan Anda selaras dengan temuan simulasi.",
                "Accurate Evaluation ($total/100)! Your identification, evidence, and remediation align with the scenario."
            )
            LabEvaluationStatus.PARTIAL -> LocalizedText(
                "Sebagian Tepat ($total/100). Arah analisis sudah bagus — lengkapi bagian bukti atau perbaikan agar semakin kuat.",
                "Partially Correct ($total/100). Good direction — strengthen the evidence or remediation details."
            )
            LabEvaluationStatus.INCORRECT -> LocalizedText(
                "Perlu Ditinjau Ulang ($total/100). Pelajari kembali materi terkait atau buka petunjuk bertahap sebelum mencoba lagi.",
                "Needs Review ($total/100). Revisit the related lesson or reveal progressive hints before retrying."
            )
        }

        return LabEvaluationResult(
            status = status,
            totalScore = total,
            criteria = criteria,
            summary = summary,
            recommendedLessonId = if (status == LabEvaluationStatus.CORRECT) null else scenario.relatedLessonId
        )
    }

    private fun evaluateCleanControl(
        scenario: LabScenario,
        submission: LabInvestigationSubmission,
        existsMatch: Boolean,
        criteria: MutableList<CriterionFeedback>
    ): LabEvaluationResult {
        val typeScore = if (existsMatch) {
            val lowered = submission.vulnerabilityType.lowercase()
            if (lowered.isBlank() || listOf("none", "tidak", "aman", "safe", "secure", "clean", "no vuln", "n/a").any { it in lowered }) 20 else 10
        } else 0
        criteria += CriterionFeedback(
            labelId = "Klasifikasi Kontrol Aman",
            labelEn = "Hardened Control Classification",
            score = typeScore,
            maxScore = 20,
            verdict = if (typeScore >= 20) "CORRECT_ID" else if (typeScore > 0) "PARTIAL_ID" else "INCORRECT_CONCLUSION",
            detail = LocalizedText(
                "Pada sistem yang sudah aman, menandainya sebagai tanpa temuan menghindari laporan false positive.",
                "On hardened targets, marking no confirmed flaw avoids noisy false positives."
            )
        )

        val compScore = scoreKeywords(submission.affectedComponent, scenario.expectedComponentKeywords, 15, 1)
        criteria += CriterionFeedback(
            labelId = "Komponen yang Diperiksa",
            labelEn = "Reviewed Component",
            score = compScore,
            maxScore = 15,
            verdict = verdictFor(compScore, 15, submission.affectedComponent),
            detail = LocalizedText(
                "Komponen acuan: ${scenario.expectedComponent}.",
                "Reference component: ${scenario.expectedComponent}."
            )
        )

        val reasonScore = scoreKeywords(submission.whyInsecure, scenario.insecureReasonKeywords, 15, 2)
        criteria += CriterionFeedback(
            labelId = "Evaluasi Pertahanan",
            labelEn = "Defense Evaluation",
            score = reasonScore,
            maxScore = 15,
            verdict = verdictFor(reasonScore, 15, submission.whyInsecure),
            detail = LocalizedText(
                "Jelaskan kontrol keamanan yang membuat implementasi ini tahan uji (mis. parameterized query, owner check, header).",
                "Note the defensive controls keeping this implementation hardened (e.g., parameterized query, owner check, headers)."
            )
        )

        val evidenceScore = scoreKeywords(submission.supportingEvidence, scenario.evidenceKeywords, 15, 2)
        criteria += CriterionFeedback(
            labelId = "Bukti Kontrol Aktif",
            labelEn = "Active Control Evidence",
            score = evidenceScore,
            maxScore = 15,
            verdict = when {
                evidenceScore >= 12 -> "CORRECT_ID"
                evidenceScore > 0 -> "PARTIAL_ID"
                else -> "UNSUPPORTED_ASSUMPTION"
            },
            detail = LocalizedText(
                "Kutip baris kode atau header nyata yang membuktikan perlindungan sudah aktif.",
                "Cite specific code lines or response headers demonstrating defenses are active."
            )
        )

        val remScore = scoreKeywords(submission.proposedRemediation, scenario.remediationKeywords, 15, 1)
        criteria += CriterionFeedback(
            labelId = "Pemeliharaan & Verifikasi",
            labelEn = "Maintenance & Verification",
            score = remScore,
            maxScore = 15,
            verdict = verdictFor(remScore, 15, submission.proposedRemediation),
            detail = LocalizedText(
                "Disarankan mempertahankan regresi tes otomatis untuk menjaga konfigurasi tetap aman.",
                "Recommended to maintain automated regression tests so defenses stay enforced."
            )
        )

        val total = criteria.sumOf { it.score }
        val status = when {
            !existsMatch -> LabEvaluationStatus.INCORRECT
            total >= 75 -> LabEvaluationStatus.CORRECT
            total >= 40 -> LabEvaluationStatus.PARTIAL
            else -> LabEvaluationStatus.INCORRECT
        }
        return LabEvaluationResult(
            status = status,
            totalScore = total,
            criteria = criteria,
            summary = if (status == LabEvaluationStatus.CORRECT) {
                LocalizedText(
                    "Luar biasa ($total/100)! Anda mengenali sistem yang aman tanpa menghasilkan false positive.",
                    "Great work ($total/100)! You recognized a properly hardened control without a false positive."
                )
            } else {
                LocalizedText(
                    "Skor kontrol aman: $total/100. Latih kembali membedakan bukti nyata dari asumsi false positive.",
                    "Control scenario score: $total/100. Practice distinguishing verified evidence from false positives."
                )
            },
            recommendedLessonId = if (status == LabEvaluationStatus.CORRECT) null else scenario.relatedLessonId
        )
    }

    private fun scoreKeywords(
        answer: String,
        keywords: List<String>,
        maxScore: Int,
        minHitsForFull: Int
    ): Int {
        val norm = answer.lowercase().trim()
        if (norm.isEmpty()) return 0
        if (keywords.isEmpty()) return maxScore
        val hits = keywords.count { kw -> norm.contains(kw.lowercase()) }
        return when {
            hits >= minHitsForFull -> maxScore
            hits > 0 -> (maxScore * hits) / minHitsForFull.coerceAtLeast(1)
            norm.length >= 24 -> (maxScore / 4) // modest partial credit for thoughtful attempt
            else -> 0
        }
    }

    private fun verdictFor(score: Int, maxScore: Int, rawText: String): String = when {
        score >= (maxScore * 4) / 5 -> "CORRECT_ID"
        score > 0 -> "PARTIAL_ID"
        rawText.isBlank() -> "UNSUPPORTED_ASSUMPTION"
        else -> "INCORRECT_CONCLUSION"
    }
}
