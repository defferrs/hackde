package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import com.example.localization.LocalAppStrings
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.OriginBadge
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VioletGlow

@Composable
fun VulnerabilitiesScreen(
    findings: List<SecurityFinding>,
    onOpenFinding: (SecurityFinding) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedSeverity by remember { mutableStateOf<SeverityLevel?>(null) }
    var selectedClass by remember { mutableStateOf<FindingClassification?>(null) }

    val filtered = remember(findings, selectedSeverity, selectedClass) {
        findings.filter { f ->
            (selectedSeverity == null || f.severityEnum() == selectedSeverity) &&
                (selectedClass == null || f.classificationEnum() == selectedClass)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.findingsTitle, subtitle = strings.findingsSubtitle)

        // Severity Filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedSeverity == null,
                    onClick = { selectedSeverity = null },
                    label = { Text(strings.filterAll) }
                )
            }
            items(SeverityLevel.entries) { sev ->
                FilterChip(
                    selected = selectedSeverity == sev,
                    onClick = { selectedSeverity = if (selectedSeverity == sev) null else sev },
                    label = { Text(sev.name) }
                )
            }
        }

        // Classification Filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedClass == null,
                    onClick = { selectedClass = null },
                    label = { Text(strings.filterAll) }
                )
            }
            items(FindingClassification.entries) { cls ->
                FilterChip(
                    selected = selectedClass == cls,
                    onClick = { selectedClass = if (selectedClass == cls) null else cls },
                    label = { Text(cls.name.replace("_", " ")) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.BugReport,
                        message = strings.findingsEmpty
                    )
                }
            } else {
                items(filtered, key = { it.id }) { finding ->
                    GlassCard(
                        onClick = { onOpenFinding(finding) },
                        modifier = Modifier.testTag("finding_card_${finding.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SeverityBadge(finding.severityEnum())
                                ClassificationBadge(finding.classificationEnum())
                            }
                            Text(
                                "${strings.confidenceLabel}: ${finding.confidence}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(finding.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            finding.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        if (finding.vulnerabilityCategory.isNotBlank() || finding.detectionMethod.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                listOfNotNull(
                                    finding.vulnerabilityCategory.takeIf { it.isNotBlank() },
                                    finding.detectionMethod.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OriginBadge(finding.originEnum())
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (finding.cweId.isNotBlank()) {
                                    Text(finding.cweId, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                if (finding.aiAnalyzed) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI analyzed",
                                        tint = VioletGlow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
