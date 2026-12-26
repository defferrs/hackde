package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.Assessment
import com.example.data.model.ReportFormat
import com.example.data.model.SecurityReportRecord
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun ReportsScreen(
    assessments: List<Assessment>,
    reports: List<SecurityReportRecord>,
    onExportReport: (Assessment, ReportFormat) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedId by remember(assessments) { mutableStateOf(assessments.firstOrNull()?.id) }
    val selected = assessments.firstOrNull { it.id == selectedId }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.repTitle, subtitle = strings.repSubtitle)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.4f)) {
                    Text(strings.repSelectAssessment, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (assessments.isEmpty()) {
                        Text(strings.dashNoActivity, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(assessments, key = { it.id }) { a ->
                                FilterChip(
                                    selected = a.id == selectedId,
                                    onClick = { selectedId = a.id },
                                    label = { Text("${a.targetName} (${a.findingsCount})") }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { selected?.let { onExportReport(it, ReportFormat.PDF) } },
                                enabled = selected != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = AbyssNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = { selected?.let { onExportReport(it, ReportFormat.HTML) } },
                                enabled = selected != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_html_btn")
                            ) {
                                Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("HTML")
                            }
                            OutlinedButton(
                                onClick = { selected?.let { onExportReport(it, ReportFormat.JSON) } },
                                enabled = selected != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_btn")
                            ) {
                                Icon(Icons.Rounded.Code, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("JSON")
                            }
                        }
                    }
                }
            }

            item {
                Text(strings.repSavedList, style = MaterialTheme.typography.titleLarge)
            }

            if (reports.isEmpty()) {
                item {
                    EmptyStateCard(icon = Icons.Rounded.Description, message = strings.repEmpty)
                }
            } else {
                items(reports, key = { it.id }) { rep ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rep.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(
                                rep.format,
                                if (rep.format == "PDF") ElectricBlue else VioletGlow,
                                if (rep.format == "PDF") SeverityLowBg else VioletContainer
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(rep.executiveSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Confirmed: ${rep.confirmedCount} • Potential: ${rep.potentialCount} • Critical: ${rep.criticalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedEmerald
                            )
                            Text(formatTimestamp(rep.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
