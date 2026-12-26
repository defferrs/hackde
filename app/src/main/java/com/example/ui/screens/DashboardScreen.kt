package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Assessment
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.LiveScanState

@Composable
fun DashboardScreen(
    assessments: List<Assessment>,
    findings: List<SecurityFinding>,
    liveScan: LiveScanState,
    onStartAssessment: () -> Unit,
    onAddTarget: () -> Unit,
    onOpenFindings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSecurityLab: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val confirmedCount = findings.count { it.classification == FindingClassification.CONFIRMED.name }
    val potentialCount = findings.count { it.classification == FindingClassification.POTENTIAL.name }
    val criticalCount = findings.count { it.severity == "CRITICAL" }
    val fixedCount = findings.count { it.classification == FindingClassification.FIXED.name }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_security_hero)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, BorderNavy, RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_security_hero,
                    contentDescription = "Hackde Overview Banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.5f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AbyssNavy.copy(alpha = 0.94f),
                                    AbyssNavy.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                        .fillMaxWidth(0.75f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.ic_hackde_logo),
                            contentDescription = "Hackde logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, ElectricBlue.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            strings.appName,
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                    }
                    Text(
                        strings.dashWelcome,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        strings.dashSubhead,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartAssessment,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_new_assessment_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.dashStartNewScan, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onAddTarget,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_add_target_btn")
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.dashAddTarget, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Live Assessment Progress Card
        if (liveScan.running) {
            item {
                GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${strings.dashActiveScan}: ${liveScan.targetName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricBlue
                        )
                        StatusPill(liveScan.stage, ElectricBlue, SeverityLowBg)
                    }
                    Spacer(Modifier.height(10.dp))
                    val total = (liveScan.completedChecks + liveScan.pendingChecks).coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { liveScan.completedChecks.toFloat() / total.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ElectricBlue,
                        trackColor = BorderNavy
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${strings.assessChecksDone}: ${liveScan.completedChecks} / $total  •  ${strings.assessFindingsFound}: ${liveScan.findingsCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }

        // Real Metrics Grid (zero fabricated stats)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = strings.dashTotalAssessments,
                        value = assessments.size.toString(),
                        icon = Icons.Rounded.Radar,
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = strings.dashConfirmed,
                        value = confirmedCount.toString(),
                        icon = Icons.Rounded.BugReport,
                        accent = SeverityCritical,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = strings.dashPotential,
                        value = potentialCount.toString(),
                        icon = Icons.Rounded.Warning,
                        accent = SeverityMedium,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = strings.dashCritical,
                        value = criticalCount.toString(),
                        icon = Icons.Rounded.Dangerous,
                        accent = CyberViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                MetricCard(
                    label = strings.dashFixed,
                    value = fixedCount.toString(),
                    icon = Icons.Rounded.CheckCircle,
                    accent = VerifiedEmerald
                )
            }
        }

        // Security Lab isolated shortcut
        item {
            GlassCard(
                accentBorder = CyberViolet.copy(alpha = 0.45f),
                onClick = onOpenSecurityLab,
                modifier = Modifier.testTag("dashboard_security_lab_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = strings.navSecurityLab, tint = CyberViolet, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.navSecurityLab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.labSubtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    StatusPill(strings.labSimulatedBadge, CyberViolet, CyberViolet.copy(alpha = 0.14f))
                }
            }
        }

        // Integrity Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VerifiedEmerald.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        strings.dashIntegrityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Recent Activity
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.dashRecentActivity, style = MaterialTheme.typography.titleLarge)
                if (assessments.isNotEmpty()) {
                    TextButton(onClick = onOpenHistory) {
                        Text(strings.dashViewAll)
                    }
                }
            }
        }

        if (assessments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Shield,
                    message = strings.dashNoActivity,
                    action = {
                        Button(onClick = onAddTarget) {
                            Text(strings.dashAddTarget)
                        }
                    }
                )
            }
        } else {
            items(assessments.take(5), key = { it.id }) { a ->
                GlassCard(onClick = onOpenFindings) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.targetName, style = MaterialTheme.typography.titleMedium)
                            Text(a.targetUrl, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        val (fg, bg) = when (a.status) {
                            "COMPLETED" -> VerifiedEmerald to EmeraldContainer
                            "FAILED", "CANCELLED" -> SeverityCritical to SeverityCriticalBg
                            else -> ElectricBlue to SeverityLowBg
                        }
                        StatusPill(a.status, fg, bg)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${strings.assessFindingsFound}: ${a.findingsCount} • ${strings.assessChecksDone}: ${a.completedChecks}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Text(
                            formatTimestamp(a.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}
