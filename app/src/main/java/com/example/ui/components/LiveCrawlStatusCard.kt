package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.LiveCrawlState

@Composable
fun LiveCrawlStatusCard(
    state: LiveCrawlState,
    isId: Boolean,
    onCancel: () -> Unit,
    onOpenFindings: () -> Unit,
    onDismiss: () -> Unit
) {
    val (label, fg, bg) = when {
        state.running -> Triple(if (isId) "CRAWLING" else "CRAWLING", ElectricBlue, SeverityLowBg)
        state.statusText == "FAILED" -> Triple(if (isId) "GAGAL" else "FAILED", SeverityCritical, SeverityCriticalBg)
        state.statusText == "CANCELLED" -> Triple(if (isId) "DIBATALKAN" else "CANCELLED", SeverityMedium, SeverityMediumBg)
        else -> Triple(if (isId) "SELESAI" else "COMPLETED", VerifiedEmerald, EmeraldContainer)
    }

    GlassCard(accentBorder = fg.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Radar, null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.targetName.ifBlank { state.targetUrl },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.stage,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusPill(label, fg, bg)
            if (!state.running) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("crawl_dismiss_btn")
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = if (isId) "Tutup ringkasan" else "Dismiss summary",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (state.running) {
            Spacer(Modifier.height(8.dp))
            val fraction = (state.testedCount.toFloat() / state.maxUrls.coerceAtLeast(1)).coerceIn(0f, 1f)
            if (state.testedCount == 0) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ElectricBlue)
            } else {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = ElectricBlue
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (isId) "URL: ${state.testedCount}/${state.discoveredCount.coerceAtLeast(state.testedCount)} (maks ${state.maxUrls})"
                else "URLs: ${state.testedCount}/${state.discoveredCount.coerceAtLeast(state.testedCount)} (max ${state.maxUrls})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (isId) "Temuan: ${state.findingsCount} • Error: ${state.errorCount}"
                else "Findings: ${state.findingsCount} • Errors: ${state.errorCount}",
                style = MaterialTheme.typography.labelSmall,
                color = if (state.findingsCount > 0) SeverityMedium else VerifiedEmerald
            )
        }

        if (state.blockedReason.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(state.blockedReason, style = MaterialTheme.typography.labelSmall, color = SeverityCritical)
        }

        if (state.urls.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.urls.takeLast(6).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[D${item.depth}] ${item.path}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        val badgeText = when {
                            item.error.isNotBlank() -> "ERR"
                            item.findingsCount > 0 -> "${item.statusCode ?: "-"} • ${item.findingsCount}f"
                            else -> "${item.statusCode ?: "-"}"
                        }
                        val badgeColor = when {
                            item.error.isNotBlank() -> SeverityCritical
                            item.findingsCount > 0 -> SeverityMedium
                            else -> VerifiedEmerald
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = badgeColor
                        )
                    }
                }
                if (state.urls.size > 6) {
                    Text(
                        if (isId) "...dan ${state.urls.size - 6} URL lainnya."
                        else "...and ${state.urls.size - 6} more URL(s).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.running) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("crawl_cancel_btn")
                ) {
                    Icon(Icons.Rounded.Stop, null, tint = SeverityCritical, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Hentikan Crawl" else "Stop Crawl", color = SeverityCritical)
                }
            } else {
                Button(
                    onClick = onOpenFindings,
                    enabled = state.targetId != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("crawl_open_findings_btn")
                ) {
                    Icon(Icons.Rounded.BugReport, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Lihat Temuan Target" else "View Target Findings")
                }
            }
        }
    }
}
