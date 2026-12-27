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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AuthorizedTarget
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
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityHigh
import com.example.ui.theme.SeverityHighBg
import com.example.ui.theme.SeverityInfo
import com.example.ui.theme.SeverityInfoBg
import com.example.ui.theme.SeverityLow
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VioletGlow

@Composable
fun VulnerabilitiesScreen(
    findings: List<SecurityFinding>,
    targets: List<AuthorizedTarget> = emptyList(),
    selectedTargetKey: String? = null,
    onSelectTargetKey: (String?) -> Unit = {},
    onDeleteTargetFolder: (TargetFindingGroup) -> Unit = {},
    onOpenFinding: (SecurityFinding) -> Unit
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    val unassignedLabel = if (isId) "Target Lainnya / Umum" else "Other / Unassigned Target"
    var folderToDelete by remember { mutableStateOf<TargetFindingGroup?>(null) }

    val targetGroups = remember(findings, targets, unassignedLabel) {
        groupFindingsByTarget(findings, targets, unassignedLabel)
    }
    val activeGroup = remember(targetGroups, selectedTargetKey) {
        selectedTargetKey?.let { key -> targetGroups.firstOrNull { it.groupKey == key } }
    }

    var selectedSeverity by remember(activeGroup?.groupKey) { mutableStateOf<SeverityLevel?>(null) }
    var selectedClass by remember(activeGroup?.groupKey) { mutableStateOf<FindingClassification?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (activeGroup == null) {
            ScreenHeader(
                title = strings.findingsTitle,
                subtitle = if (targetGroups.isEmpty()) {
                    strings.findingsSubtitle
                } else {
                    if (isId) "${targetGroups.size} target • ${findings.size} total temuan"
                    else "${targetGroups.size} targets • ${findings.size} total findings"
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (targetGroups.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.BugReport,
                            message = strings.findingsEmpty
                        )
                    }
                } else {
                    items(targetGroups, key = { it.groupKey }) { group ->
                        val accentColor = severityAccentColor(group.highestSeverity)
                        GlassCard(
                            onClick = { onSelectTargetKey(group.groupKey) },
                            accentBorder = accentColor.copy(alpha = 0.4f),
                            modifier = Modifier.testTag("finding_target_folder_${group.groupKey}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = group.displayName,
                                    tint = accentColor,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (group.scopeLabel.isNotBlank() && group.scopeLabel != group.displayName) {
                                        Text(
                                            text = group.scopeLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = if (isId) "${group.totalCount} temuan" else "${group.totalCount} findings",
                                    fg = ElectricBlue,
                                    bg = SeverityLowBg
                                )
                                IconButton(
                                    onClick = { folderToDelete = group },
                                    modifier = Modifier.testTag("delete_folder_${group.groupKey}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = if (isId) "Hapus folder target" else "Delete target folder",
                                        tint = SeverityCritical,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = if (isId) "Buka folder target" else "Open target folder",
                                    tint = TextMuted
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(SeverityLevel.entries) { sev ->
                                    val count = group.severityCounts[sev] ?: 0
                                    if (count > 0) {
                                        val (fg, bg) = severityColors(sev)
                                        StatusPill(
                                            text = "${sev.name}: $count",
                                            fg = fg,
                                            bg = bg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filtered = remember(activeGroup.findings, selectedSeverity, selectedClass) {
                activeGroup.findings.filter { f ->
                    (selectedSeverity == null || f.severityEnum() == selectedSeverity) &&
                        (selectedClass == null || f.classificationEnum() == selectedClass)
                }
            }

            ScreenHeader(
                title = activeGroup.displayName,
                subtitle = if (isId) {
                    "${activeGroup.totalCount} temuan pada target ini"
                } else {
                    "${activeGroup.totalCount} findings for this target"
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { onSelectTargetKey(null) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("findings_back_to_targets_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "Semua Target" else "All Targets")
                }
                OutlinedButton(
                    onClick = { folderToDelete = activeGroup },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("findings_delete_active_folder_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = SeverityCritical,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isId) "Hapus Folder" else "Delete Folder",
                        color = SeverityCritical,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            if (activeGroup.scopeLabel.isNotBlank() && activeGroup.scopeLabel != activeGroup.displayName) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Rounded.Language,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        activeGroup.scopeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Severity Filters
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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
                    val count = activeGroup.severityCounts[sev] ?: 0
                    FilterChip(
                        selected = selectedSeverity == sev,
                        onClick = { selectedSeverity = if (selectedSeverity == sev) null else sev },
                        label = { Text(if (count > 0) "${sev.name} ($count)" else sev.name) }
                    )
                }
            }

            // Classification Filters
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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
                        GlassCard(accentBorder = BorderNavy) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (isId) "Tidak ada temuan yang cocok dengan filter pada target ini."
                                    else "No findings match the active filters for this target.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                                Spacer(Modifier.height(6.dp))
                                TextButton(
                                    onClick = {
                                        selectedSeverity = null
                                        selectedClass = null
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (isId) "Reset Filter" else "Reset Filters")
                                }
                            }
                        }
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
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${if (isId) "Target" else "Target"}: ${activeGroup.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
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

    val pendingDelete = folderToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = {
                Text(if (isId) "Hapus Folder Target?" else "Delete Target Folder?")
            },
            text = {
                Text(
                    if (isId) {
                        "Semua ${pendingDelete.totalCount} temuan di folder \"${pendingDelete.displayName}\" beserta data targetnya dari daftar Target akan dihapus secara permanen."
                    } else {
                        "All ${pendingDelete.totalCount} finding(s) in \"${pendingDelete.displayName}\" and its target entry from the Targets list will be permanently deleted."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetGroup = pendingDelete
                        folderToDelete = null
                        onDeleteTargetFolder(targetGroup)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical),
                    modifier = Modifier.testTag("confirm_delete_folder_btn")
                ) {
                    Text(if (isId) "Hapus" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text(strings.commonCancel)
                }
            }
        )
    }
}

private fun severityAccentColor(severity: SeverityLevel) = when (severity) {
    SeverityLevel.CRITICAL -> SeverityCritical
    SeverityLevel.HIGH -> SeverityHigh
    SeverityLevel.MEDIUM -> SeverityMedium
    SeverityLevel.LOW -> SeverityLow
    SeverityLevel.INFO -> SeverityInfo
}

private fun severityColors(severity: SeverityLevel) = when (severity) {
    SeverityLevel.CRITICAL -> SeverityCritical to SeverityCriticalBg
    SeverityLevel.HIGH -> SeverityHigh to SeverityHighBg
    SeverityLevel.MEDIUM -> SeverityMedium to SeverityMediumBg
    SeverityLevel.LOW -> SeverityLow to EmeraldContainer
    SeverityLevel.INFO -> SeverityInfo to SeverityInfoBg
}
