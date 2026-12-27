package com.example.ui.screens

import com.example.data.model.AuthorizedTarget
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel

data class TargetFindingGroup(
    val groupKey: String,
    val targetId: String,
    val displayName: String,
    val scopeLabel: String,
    val findings: List<SecurityFinding>,
    val severityCounts: Map<SeverityLevel, Int>,
    val highestSeverity: SeverityLevel,
    val latestEpochSeconds: Long
) {
    val totalCount: Int get() = findings.size
}

fun findingTargetGroupKey(finding: SecurityFinding): String = when {
    finding.targetId.isNotBlank() -> "id:${finding.targetId.trim()}"
    finding.targetName.isNotBlank() -> "name:${finding.targetName.trim().lowercase()}"
    else -> "unassigned"
}

fun groupFindingsByTarget(
    findings: List<SecurityFinding>,
    targets: List<AuthorizedTarget>,
    unassignedLabel: String
): List<TargetFindingGroup> {
    if (findings.isEmpty()) return emptyList()
    val targetsById = targets.associateBy { it.id }

    return findings
        .groupBy { findingTargetGroupKey(it) }
        .map { (key, groupItems) ->
            val sample = groupItems.first()
            val matchedTarget = sample.targetId.takeIf { it.isNotBlank() }?.let { targetsById[it] }
            val displayName = matchedTarget?.name?.takeIf { it.isNotBlank() }
                ?: sample.targetName.takeIf { it.isNotBlank() }
                ?: unassignedLabel
            val scopeLabel = matchedTarget?.urlOrScope?.takeIf { it.isNotBlank() }
                ?: sample.affectedComponent.takeIf { it.isNotBlank() && it.startsWith("http", ignoreCase = true) }
                ?: ""

            val counts = mutableMapOf<SeverityLevel, Int>()
            groupItems.forEach { f ->
                val sev = f.severityEnum()
                counts[sev] = (counts[sev] ?: 0) + 1
            }

            val highest = SeverityLevel.entries
                .firstOrNull { (counts[it] ?: 0) > 0 }
                ?: SeverityLevel.INFO

            val latest = groupItems.maxOfOrNull { it.createdAt?.seconds ?: 0L } ?: 0L
            val sortedItems = groupItems.sortedWith(
                compareBy<SecurityFinding> { it.severityEnum().ordinal }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )

            TargetFindingGroup(
                groupKey = key,
                targetId = sample.targetId,
                displayName = displayName,
                scopeLabel = scopeLabel,
                findings = sortedItems,
                severityCounts = counts,
                highestSeverity = highest,
                latestEpochSeconds = latest
            )
        }
        .sortedWith(
            compareByDescending<TargetFindingGroup> { it.latestEpochSeconds }
                .thenBy { it.highestSeverity.ordinal }
                .thenBy { it.displayName.lowercase() }
        )
}

fun findingsForSameTarget(
    activeFinding: SecurityFinding?,
    allFindings: List<SecurityFinding>
): List<SecurityFinding> {
    if (activeFinding == null) return emptyList()
    val key = findingTargetGroupKey(activeFinding)
    return allFindings.filter { findingTargetGroupKey(it) == key }
}
