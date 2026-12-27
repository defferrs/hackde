package com.example.lab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.data.LabEvaluationResult
import com.example.lab.data.LabEvaluationStatus
import com.example.lab.data.LabExerciseMode
import com.example.lab.data.LabInvestigationSubmission
import com.example.lab.data.LabScenarioCatalog
import com.example.lab.data.LabTutorMode
import com.example.localization.LocalAppStrings
import com.example.ui.components.CodeBlock
import com.example.ui.components.ExpandableSectionCard
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun LabPracticeSection(
    activeScenarioId: String,
    activeChallengeId: String?,
    exerciseMode: LabExerciseMode,
    hintsRevealed: Int,
    showSolution: Boolean,
    lastEvaluation: LabEvaluationResult?,
    isEnglish: Boolean,
    onSelectScenario: (String) -> Unit,
    onModeChange: (LabExerciseMode) -> Unit,
    onRevealHint: () -> Unit,
    onToggleSolution: (Boolean) -> Unit,
    onReset: () -> Unit,
    onSubmit: (LabInvestigationSubmission) -> Unit,
    onOpenLesson: (String) -> Unit,
    onAskTutor: (LabTutorMode, String, LabInvestigationSubmission) -> Unit,
    onOpenSandbox: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == activeScenarioId }
        ?: LabScenarioCatalog.scenarios.first()

    var vulnExists by remember(scenario.id) { mutableStateOf(true) }
    var vulnType by remember(scenario.id) { mutableStateOf("") }
    var component by remember(scenario.id) { mutableStateOf("") }
    var whyInsecure by remember(scenario.id) { mutableStateOf("") }
    var evidence by remember(scenario.id) { mutableStateOf("") }
    var remediation by remember(scenario.id) { mutableStateOf("") }

    fun currentSubmission() = LabInvestigationSubmission(
        scenarioId = scenario.id,
        mode = exerciseMode,
        vulnerabilityExists = vulnExists,
        vulnerabilityType = vulnType,
        affectedComponent = component,
        whyInsecure = whyInsecure,
        supportingEvidence = evidence,
        proposedRemediation = remediation
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scenario selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabScenarioCatalog.scenarios.forEach { scn ->
                    FilterChip(
                        selected = scn.id == scenario.id,
                        onClick = { onSelectScenario(scn.id) },
                        label = { Text(scn.title.pick(isEnglish).take(22), maxLines = 1) },
                        modifier = Modifier.testTag("lab_scenario_chip_${scn.id}")
                    )
                }
            }
        }

        // Mode toggle + Reset
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = exerciseMode == LabExerciseMode.GUIDED,
                    onClick = { onModeChange(LabExerciseMode.GUIDED) },
                    label = { Text(strings.labModeGuided) },
                    modifier = Modifier.testTag("lab_mode_guided")
                )
                FilterChip(
                    selected = exerciseMode == LabExerciseMode.INDEPENDENT,
                    onClick = { onModeChange(LabExerciseMode.INDEPENDENT) },
                    label = { Text(strings.labModeIndependent) },
                    modifier = Modifier.testTag("lab_mode_independent")
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        vulnExists = true
                        vulnType = ""
                        component = ""
                        whyInsecure = ""
                        evidence = ""
                        remediation = ""
                        onReset()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("lab_reset_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.labResetScenario)
                }
            }
        }

        // Scenario brief
        item {
            GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (activeChallengeId != null) {
                            if (isEnglish) "CHALLENGE" else "TANTANGAN"
                        } else strings.labSimulatedBadge,
                        fg = SeverityMedium,
                        bg = SeverityMediumBg
                    )
                    StatusPill(
                        text = if (isEnglish) scenario.difficulty.labelEn else scenario.difficulty.labelId,
                        fg = VioletGlow,
                        bg = VioletContainer
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(scenario.title.pick(isEnglish), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    scenario.simulatedEnvironmentLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                    modifier = Modifier
                        .clickable { onOpenSandbox(scenario.id) }
                        .testTag("lab_scenario_url_link")
                )
                Spacer(Modifier.height(6.dp))
                Text(scenario.scenarioDescription.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${if (isEnglish) "Objective" else "Tujuan"}: ${scenario.investigationObjectives.pick(isEnglish)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (exerciseMode == LabExerciseMode.GUIDED) {
                    Spacer(Modifier.height(10.dp))
                    CodeBlock(
                        code = scenario.guidedWalkthrough.pick(isEnglish),
                        label = if (isEnglish) "GUIDED WALKTHROUGH" else "PANDUAN LANGKAH",
                        accent = VerifiedEmerald
                    )
                }
            }
        }

        // Interactive offline Mini-Browser & Simulated Terminal for lab:// targets
        item {
            LabSandboxPanel(
                activeScenarioId = scenario.id,
                isEnglish = isEnglish,
                onSelectScenario = onSelectScenario
            )
        }

        // Observed behavior & snippet (untrusted simulated evidence)
        item {
            ExpandableSectionCard(
                title = if (isEnglish) "Simulated Behavior & Evidence" else "Perilaku & Bukti Simulasi",
                initiallyExpanded = false
            ) {
                CodeBlock(code = scenario.simulatedBehavior, label = "BEHAVIOR / TRACE")
                Spacer(Modifier.height(8.dp))
                CodeBlock(code = scenario.simulatedEvidence, label = "OBSERVATION SUMMARY", accent = CyberViolet)
                if (scenario.sourceCodeSnippet.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    CodeBlock(code = scenario.sourceCodeSnippet, label = "SOURCE CODE SNIPPET", accent = SeverityMedium)
                }
            }
        }

        // Progressive hints 1..4
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Lightbulb, null, tint = SeverityMedium, modifier = Modifier.size(18.dp))
                        Text(
                            "${if (isEnglish) "Progressive Hints" else "Petunjuk Bertahap"} ($hintsRevealed/${scenario.hints.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = onRevealHint,
                        enabled = hintsRevealed < scenario.hints.size,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("lab_reveal_hint_btn")
                    ) {
                        Text(strings.labRevealHint)
                    }
                }
                scenario.hints.take(hintsRevealed).forEach { hint ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${hint.title.pick(isEnglish)}: ${hint.content.pick(isEnglish)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 6-field Manual Vulnerability Detection form
        item {
            GlassCard(accentBorder = CyberViolet.copy(alpha = 0.45f)) {
                Text(
                    if (isEnglish) "Manual Vulnerability Investigation" else "Investigasi Kerentanan Mandiri",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isEnglish) "Does a vulnerability exist?" else "Apakah terdapat kerentanan?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = vulnExists,
                        onCheckedChange = { vulnExists = it },
                        modifier = Modifier.testTag("lab_vuln_exists_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = vulnType,
                    onValueChange = { vulnType = it },
                    label = { Text(if (isEnglish) "1. Vulnerability type (e.g., SQL Injection, None)" else "1. Jenis kerentanan (mis. SQL Injection, Aman)") },
                    modifier = Modifier.fillMaxWidth().testTag("lab_input_type")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = component,
                    onValueChange = { component = it },
                    label = { Text(if (isEnglish) "2. Affected component / endpoint" else "2. Komponen / endpoint terdampak") },
                    modifier = Modifier.fillMaxWidth().testTag("lab_input_component")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = whyInsecure,
                    onValueChange = { whyInsecure = it },
                    label = { Text(if (isEnglish) "3. Why is it insecure (or safe)?" else "3. Mengapa tidak aman (atau aman)?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("lab_input_reason")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text(if (isEnglish) "4. Supporting technical evidence observed" else "4. Bukti teknis pendukung yang terlihat") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("lab_input_evidence")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = remediation,
                    onValueChange = { remediation = it },
                    label = { Text(if (isEnglish) "5. Proposed remediation / verification" else "5. Usulan perbaikan / verifikasi") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("lab_input_remediation")
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSubmit(currentSubmission()) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("lab_submit_investigation_btn")
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.labSubmitInvestigation)
                    }
                    OutlinedButton(
                        onClick = {
                            onAskTutor(
                                LabTutorMode.ANSWER_REVIEW,
                                if (isEnglish) "Review my reasoning without solving unrelated topics." else "Tinjau alasan saya dan beri saran perbaikan.",
                                currentSubmission()
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("lab_ask_review_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI")
                    }
                }
            }
        }

        // Evaluation breakdown
        if (lastEvaluation != null) {
            item {
                val (fg, bg) = when (lastEvaluation.status) {
                    LabEvaluationStatus.CORRECT -> VerifiedEmerald to EmeraldContainer
                    LabEvaluationStatus.PARTIAL -> SeverityMedium to SeverityMediumBg
                    LabEvaluationStatus.INCORRECT -> SeverityCritical to SeverityCriticalBg
                }
                GlassCard(accentBorder = fg.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isEnglish) "Evaluation Result" else "Hasil Evaluasi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill("${lastEvaluation.status.name} • ${lastEvaluation.totalScore}/100", fg, bg)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(lastEvaluation.summary.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    lastEvaluation.criteria.forEach { c ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    if (isEnglish) c.labelEn else c.labelId,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    "${c.score}/${c.maxScore} (${c.verdict})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (c.verdict == "CORRECT_ID") VerifiedEmerald else SeverityMedium
                                )
                            }
                            Text(c.detail.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    if (!lastEvaluation.recommendedLessonId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenLesson(lastEvaluation.recommendedLessonId) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEnglish) "Review Related Lesson" else "Ulangi Materi Terkait")
                        }
                    }
                }
            }
        }

        // Solution & verification toggle
        item {
            OutlinedButton(
                onClick = { onToggleSolution(!showSolution) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lab_toggle_solution_btn")
            ) {
                Icon(
                    if (showSolution) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showSolution) strings.labHideSolution else strings.labShowSolution)
            }
        }

        if (showSolution) {
            item {
                GlassCard(accentBorder = VerifiedEmerald.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = VerifiedEmerald)
                        Text(
                            "${scenario.expectedVulnType} (${scenario.cweId})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${if (isEnglish) "Root cause" else "Akar masalah"}: ${scenario.rootCause.pick(isEnglish)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("${if (isEnglish) "Why insecure" else "Mengapa tidak aman"}: ${scenario.whyInsecure.pick(isEnglish)}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    if (scenario.sourceCodeSnippet.isNotBlank()) {
                        CodeBlock(
                            code = scenario.sourceCodeSnippet,
                            label = if (isEnglish) "BEFORE (VULNERABLE / REFERENCE)" else "SEBELUM (RENTAN / ACUAN)",
                            accent = SeverityCritical
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (scenario.fixedCodeSnippet.isNotBlank()) {
                        CodeBlock(
                            code = scenario.fixedCodeSnippet,
                            label = if (isEnglish) "AFTER (SECURE FIX)" else "SESUDAH (PERBAIKAN AMAN)",
                            accent = VerifiedEmerald
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text("${if (isEnglish) "Safe Verification" else "Verifikasi Aman"}: ${scenario.safeVerificationInLab.pick(isEnglish)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("${if (isEnglish) "Verify Remediation" else "Verifikasi Perbaikan"}: ${scenario.howToVerifyRemediation.pick(isEnglish)}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Spacer(Modifier.height(4.dp))
                    Text("${if (isEnglish) "References" else "Referensi"}: ${scenario.references.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
            }
        }
    }
}
