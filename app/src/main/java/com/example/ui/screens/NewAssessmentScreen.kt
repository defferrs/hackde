package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AssessmentMode
import com.example.data.model.AuthorizedTarget
import com.example.data.model.ModuleSupportStatus
import com.example.engine.SecurityModuleCatalog
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow
import com.example.engine.CveFeedConfig
import com.example.ui.viewmodel.LiveScanState

@Composable
fun NewAssessmentScreen(
    targets: List<AuthorizedTarget>,
    liveScan: LiveScanState,
    plannedDraft: String?,
    aiBusy: Boolean,
    cveFeedConfig: CveFeedConfig = CveFeedConfig(),
    onAddTargetClick: () -> Unit,
    onDraftPlanAi: (String, AuthorizedTarget) -> Unit,
    onStartAssessment: (AuthorizedTarget, AssessmentMode, List<String>, String) -> Unit,
    onCancelAssessment: () -> Unit,
    onOpenFindings: () -> Unit,
    onOpenNetworkDiscovery: () -> Unit,
    onOpenCodeAnalysis: () -> Unit = {},
    onOpenCveSettings: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    var selectedTargetId by remember(targets) { mutableStateOf(targets.firstOrNull()?.id) }
    var mode by remember { mutableStateOf(AssessmentMode.AUTONOMOUS) }
    val selectedModules = remember {
        mutableStateListOf<String>().apply { addAll(SecurityModuleCatalog.defaultAutonomousModules()) }
    }
    var customConcern by remember { mutableStateOf("") }
    val selectedTarget = targets.firstOrNull { it.id == selectedTargetId }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.assessTitle, subtitle = strings.assessSubtitle)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Progress View
            if (liveScan.running || liveScan.statusText.isNotBlank()) {
                item {
                    GlassCard(
                        accentBorder = if (liveScan.running) ElectricBlue else VerifiedEmerald
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${strings.assessStage}: ${liveScan.stage}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (liveScan.running) ElectricBlue else VerifiedEmerald
                            )
                            Text(
                                "${liveScan.elapsedMs / 1000.0}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val total = (liveScan.completedChecks + liveScan.pendingChecks).coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = {
                                if (liveScan.running) liveScan.completedChecks.toFloat() / total.toFloat() else 1f
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (liveScan.running) ElectricBlue else VerifiedEmerald,
                            trackColor = BorderNavy
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "${strings.assessChecksDone}: ${liveScan.completedChecks} • ${strings.assessChecksPending}: ${liveScan.pendingChecks} • ${strings.assessFindingsFound}: ${liveScan.findingsCount} • ${strings.assessErrors}: ${liveScan.errorCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (liveScan.limitations.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${strings.assessLimitationsTitle}:\n${liveScan.limitations}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SeverityMedium
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        if (liveScan.running) {
                            OutlinedButton(
                                onClick = onCancelAssessment,
                                modifier = Modifier.testTag("cancel_assessment_btn")
                            ) {
                                Icon(Icons.Rounded.Cancel, null, tint = SeverityCritical, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.assessCancelBtn, color = SeverityCritical)
                            }
                        } else {
                            Button(
                                onClick = onOpenFindings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VerifiedEmerald,
                                    contentColor = AbyssNavy
                                )
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.navFindings)
                            }
                        }
                    }
                }
            }

            if (targets.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Radar,
                        message = strings.assessNoTargetHint,
                        action = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onAddTargetClick) {
                                    Text(strings.targetAddBtn)
                                }
                                OutlinedButton(onClick = onOpenNetworkDiscovery) {
                                    Text(strings.netOpenShortcut)
                                }
                            }
                        }
                    )
                }
                return@LazyColumn
            }

            // Step 1: Select target
            item {
                GlassCard {
                    Text(strings.assessStepTarget, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        targets.forEach { target ->
                            val isSelected = target.id == selectedTargetId
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedTargetId = target.id },
                                label = { Text("${target.name} • ${target.urlOrScope}") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_target_${target.id}")
                            )
                        }
                    }
                }
            }

            // Step 2: Select Mode
            item {
                GlassCard {
                    Text(strings.assessStepMode, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mode == AssessmentMode.AUTONOMOUS,
                            onClick = {
                                mode = AssessmentMode.AUTONOMOUS
                                selectedModules.clear()
                                selectedModules.addAll(SecurityModuleCatalog.defaultAutonomousModules())
                            },
                            label = { Text(if (isId) "Mode A: Otonom" else "Mode A: Autonomous") },
                            modifier = Modifier.testTag("mode_autonomous_chip")
                        )
                        FilterChip(
                            selected = mode == AssessmentMode.CUSTOM,
                            onClick = { mode = AssessmentMode.CUSTOM },
                            label = { Text(if (isId) "Mode B: Kustom" else "Mode B: Custom") },
                            modifier = Modifier.testTag("mode_custom_chip")
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (mode == AssessmentMode.AUTONOMOUS) strings.assessModeAutoDesc else strings.assessModeCustomDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (mode == AssessmentMode.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customConcern,
                            onValueChange = { customConcern = it },
                            label = { Text(strings.assessCustomConcernHint) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                selectedTarget?.let { onDraftPlanAi(customConcern, it) }
                            },
                            enabled = !aiBusy && customConcern.isNotBlank() && selectedTarget != null,
                            modifier = Modifier.testTag("ai_draft_plan_btn")
                        ) {
                            if (aiBusy) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = VioletGlow, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(strings.assessGeneratePlanAi)
                        }
                        if (!plannedDraft.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            GlassCard(accentBorder = CyberViolet.copy(alpha = 0.45f)) {
                                Text(plannedDraft, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Step 3: Modular Testing Catalog
            item {
                Text(strings.assessStepModules, style = MaterialTheme.typography.titleMedium)
            }
            items(SecurityModuleCatalog.modules, key = { it.id }) { mod ->
                val checked = mod.id in selectedModules
                val isDepAudit = mod.id == SecurityModuleCatalog.MOD_DEPENDENCIES
                val effectiveStatus = if (isDepAudit && cveFeedConfig.isConnected) {
                    ModuleSupportStatus.READY
                } else {
                    mod.status
                }
                val runnable = effectiveStatus == ModuleSupportStatus.READY
                val isSourceOnly = mod.id in setOf(
                    SecurityModuleCatalog.MOD_SOURCE_STATIC,
                    SecurityModuleCatalog.MOD_DEPENDENCIES
                )
                val selectable = effectiveStatus != ModuleSupportStatus.UNSUPPORTED && !isSourceOnly
                val toggleModule = {
                    if (checked) selectedModules.remove(mod.id)
                    else selectedModules.add(mod.id)
                    Unit
                }
                GlassCard(
                    accentBorder = if (checked) ElectricBlue.copy(alpha = 0.45f) else BorderNavy
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = selectable, onClick = toggleModule)
                            .testTag("module_row_${mod.id}"),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = selectable,
                            onCheckedChange = { isChecked ->
                                if (isChecked && mod.id !in selectedModules) selectedModules.add(mod.id)
                                else if (!isChecked) selectedModules.remove(mod.id)
                            },
                            modifier = Modifier.testTag("module_checkbox_${mod.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isId) mod.nameId else mod.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                val (lbl, fg, bg) = when (effectiveStatus) {
                                    ModuleSupportStatus.READY -> Triple(strings.statusReady, VerifiedEmerald, EmeraldContainer)
                                    ModuleSupportStatus.RUNNING -> Triple(strings.statusRunning, ElectricBlue, BorderNavy)
                                    ModuleSupportStatus.COMPLETED -> Triple(strings.statusCompleted, VerifiedEmerald, EmeraldContainer)
                                    ModuleSupportStatus.PARTIAL -> Triple(strings.statusPartial, SeverityMedium, SeverityMediumBg)
                                    ModuleSupportStatus.FAILED -> Triple(strings.statusFailed, SeverityCritical, SeverityMediumBg)
                                    ModuleSupportStatus.UNSUPPORTED -> Triple(strings.statusUnsupported, VioletGlow, VioletContainer)
                                }
                                StatusPill(lbl, fg, bg)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (isId) mod.descId else mod.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            val noteText = if (isDepAudit && cveFeedConfig.isConnected) {
                                val providers = cveFeedConfig.activeProviderLabel()
                                if (isId) "Terhubung ke feed CVE real-time ($providers). Tidak mengarang ID CVE."
                                else "Connected to live CVE feed ($providers). Never invents CVE identifiers."
                            } else {
                                if (isId) mod.limitationsId else mod.limitationsEn
                            }
                            Row(verticalAlignment = Alignment.Top) {
                                if (!runnable) {
                                    Icon(Icons.Rounded.Warning, null, tint = SeverityMedium, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    noteText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDepAudit && cveFeedConfig.isConnected) VerifiedEmerald
                                    else if (runnable) TextMuted else SeverityMedium
                                )
                            }
                            if (isSourceOnly) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onOpenCodeAnalysis,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_code_analysis_shortcut_${mod.id}")
                                ) {
                                    Text(
                                        if (isId) "Buka Analisis Kode & Remediasi"
                                        else "Open Code Analysis & Remediation",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            if (isDepAudit) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onOpenCveSettings,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_cve_settings_shortcut")
                                ) {
                                    Text(
                                        if (isId) {
                                            if (cveFeedConfig.isConnected) "Kelola Feed CVE & Tutorial"
                                            else "Atur Feed CVE & Tutorial"
                                        } else {
                                            if (cveFeedConfig.isConnected) "Manage CVE Feed & Tutorial"
                                            else "Connect CVE Feed & Tutorial"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            if (mod.id == SecurityModuleCatalog.MOD_NETWORK_DISCOVERY) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onOpenNetworkDiscovery,
                                    modifier = Modifier.testTag("open_network_discovery_shortcut")
                                ) {
                                    Text(strings.netOpenShortcut, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Step 4: Planned Checks Review & Start Button
            item {
                val plannedChecks = SecurityModuleCatalog.plannedChecksSummary(selectedModules.toList(), isEnglish = !isId)
                GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.35f)) {
                    Text(strings.assessPlannedChecksTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    plannedChecks.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }

            // Step 4: Start Button
            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        selectedTarget?.let {
                            onStartAssessment(it, mode, selectedModules.toList(), customConcern)
                        }
                    },
                    enabled = !liveScan.running && selectedTarget != null && selectedModules.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_assessment_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.assessStartBtn, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
