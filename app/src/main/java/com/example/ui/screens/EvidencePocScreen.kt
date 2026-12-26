package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.localization.LocalAppStrings
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.CodeBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableSectionCard
import com.example.ui.components.GlassCard
import com.example.ui.components.OriginBadge
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletGlow

@Composable
fun EvidencePocScreen(
    finding: SecurityFinding?,
    allFindings: List<SecurityFinding>,
    aiBusy: Boolean,
    onSelectFinding: (String) -> Unit,
    onUpdateClassification: (SecurityFinding, FindingClassification) -> Unit,
    onAnalyzeWithAi: (SecurityFinding, Boolean) -> Unit,
    onOpenRemediation: () -> Unit,
    onLearnInLab: (cweId: String, category: String, title: String) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val active = finding ?: allFindings.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = strings.evidenceTitle,
            subtitle = active?.targetName ?: strings.findingsSubtitle
        )

        if (active == null) {
            Column(Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Rounded.FactCheck,
                    message = strings.evidenceSelectPrompt
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Finding switcher strip
            if (allFindings.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allFindings.take(15), key = { it.id }) { item ->
                            FilterChip(
                                selected = item.id == active.id,
                                onClick = { onSelectFinding(item.id) },
                                label = { Text(item.title.take(26)) }
                            )
                        }
                    }
                }
            }

            // Header Card (Title, Severity, Confidence, Origin, Classification)
            item {
                GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.45f)) {
                    Text(active.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeverityBadge(active.severityEnum())
                        ClassificationBadge(active.classificationEnum())
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OriginBadge(active.originEnum())
                        Text(
                            "${strings.confidenceLabel}: ${active.confidence}%" +
                                (active.cvssScore?.let { "  •  CVSS $it" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SeverityMediumBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SeverityMedium.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = SeverityMedium, modifier = Modifier.size(16.dp))
                            Text(strings.noEvidenceWarning, style = MaterialTheme.typography.bodySmall, color = SeverityMedium)
                        }
                    }
                }
            }

            // AI Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onAnalyzeWithAi(active, false) },
                        enabled = !aiBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberViolet,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("poc_analyze_ai_btn")
                    ) {
                        if (aiBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.analyzeWithAi, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { onAnalyzeWithAi(active, true) },
                        enabled = !aiBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("poc_verify_ai_btn")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.verifyEvidenceAi, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Status / Classification Updater
            item {
                GlassCard {
                    Text(strings.evidenceOriginLabel + " / Status", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FindingClassification.entries) { cls ->
                            FilterChip(
                                selected = active.classificationEnum() == cls,
                                onClick = { onUpdateClassification(active, cls) },
                                label = { Text(cls.name.replace("_", " ")) }
                            )
                        }
                    }
                }
            }

            // Required Evidence Sections (Beginner + Technical expandable)
            item {
                ExpandableSectionCard(
                    title = strings.secDescription,
                    icon = Icons.Rounded.Info
                ) {
                    Text(active.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("${strings.secAffected}:", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Text(active.affectedComponent, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    if (active.vulnerabilityCategory.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("${strings.findingCategoryLabel}:", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Text(active.vulnerabilityCategory, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    if (active.detectionMethod.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("${strings.findingMethodLabel}:", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Text(active.detectionMethod, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    active.createdAt?.toDate()?.let { date ->
                        Spacer(Modifier.height(8.dp))
                        Text("Timestamp:", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Text(date.toString(), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            item {
                ExpandableSectionCard(
                    title = strings.secEvidence,
                    icon = Icons.Rounded.Science,
                    accent = VerifiedEmerald
                ) {
                    CodeBlock(active.evidenceCollected, accent = VerifiedEmerald)
                }
            }

            item {
                ExpandableSectionCard(
                    title = strings.secSafeSteps,
                    icon = Icons.Rounded.FactCheck,
                    accent = ElectricBlue
                ) {
                    if (active.reproductionPrereqs.isNotBlank()) {
                        Text(strings.secPrereqs, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Text(active.reproductionPrereqs, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(8.dp))
                    }
                    CodeBlock(active.safeVerificationSteps, accent = ElectricBlue)
                    Spacer(Modifier.height(10.dp))
                    Text(strings.secExpected, style = MaterialTheme.typography.labelLarge, color = VerifiedEmerald)
                    Text(active.expectedBehavior.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Text(strings.secObserved, style = MaterialTheme.typography.labelLarge, color = SeverityMedium)
                    Text(active.observedBehavior.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                ExpandableSectionCard(
                    title = strings.secTechExplain,
                    icon = Icons.Rounded.Security,
                    accent = VioletGlow,
                    initiallyExpanded = false
                ) {
                    Text(active.technicalExplanation.ifBlank { active.description }, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Text(strings.secImpact, style = MaterialTheme.typography.labelLarge, color = SeverityMedium)
                    Text(active.potentialImpact.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    Text(strings.secRefs, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Text(
                        listOfNotNull(
                            active.cweId.takeIf { it.isNotBlank() },
                            active.owaspRef.takeIf { it.isNotBlank() },
                            active.cveRef.takeIf { it.isNotBlank() }
                        ).joinToString("  •  ").ifBlank { "No CVE mapped (verify via official NVD/OSV)." },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            item {
                ExpandableSectionCard(
                    title = strings.secRemediation,
                    icon = Icons.Rounded.Build,
                    accent = VerifiedEmerald
                ) {
                    Text(active.remediationAdvice.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenRemediation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = AbyssNavy
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Build, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.createRemediation)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onLearnInLab(active.cweId, active.vulnerabilityCategory, active.title) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("poc_learn_in_lab_btn")
                    ) {
                        Icon(Icons.Rounded.Science, null, tint = CyberViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.labLearnLink)
                    }
                }
            }
        }
    }
}
