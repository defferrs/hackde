package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.Assessment
import com.example.data.model.AuditLogEntry
import com.example.data.model.LogSeverity
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald

@Composable
fun ScanHistoryScreen(
    assessments: List<Assessment>,
    auditLogs: List<AuditLogEntry>
) {
    val strings = LocalAppStrings.current
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.histTitle, subtitle = strings.histSubtitle)

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("${strings.histTabScans} (${assessments.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("${strings.histTabAudit} (${auditLogs.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tab == 0) {
                if (assessments.isEmpty()) {
                    item { EmptyStateCard(Icons.Rounded.History, strings.histEmpty) }
                } else {
                    items(assessments, key = { it.id }) { a ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.targetName, style = MaterialTheme.typography.titleMedium)
                                    Text(a.targetUrl, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                }
                                val (fg, bg) = when (a.status) {
                                    "COMPLETED" -> VerifiedEmerald to EmeraldContainer
                                    "FAILED", "CANCELLED" -> SeverityCritical to SeverityCriticalBg
                                    else -> ElectricBlue to SeverityLowBg
                                }
                                StatusPill(a.status, fg, bg)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Mode: ${a.mode} • Checks: ${a.completedChecks} • Findings: ${a.findingsCount} • Errors: ${a.errorCount} • ${a.elapsedMs / 1000.0}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            if (a.limitations.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(a.limitations, style = MaterialTheme.typography.labelSmall, color = SeverityMedium)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(formatTimestamp(a.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            } else {
                if (auditLogs.isEmpty()) {
                    item { EmptyStateCard(Icons.Rounded.History, strings.histEmpty) }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge)
                                val (fg, bg) = when (log.severityEnum()) {
                                    LogSeverity.ALERT -> SeverityCritical to SeverityCriticalBg
                                    LogSeverity.WARNING -> SeverityMedium to SeverityMediumBg
                                    LogSeverity.INFO -> ElectricBlue to SeverityLowBg
                                }
                                StatusPill(log.severity, fg, bg)
                            }
                            if (log.target.isNotBlank()) {
                                Text(log.target, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            }
                            if (log.detail.isNotBlank()) {
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
