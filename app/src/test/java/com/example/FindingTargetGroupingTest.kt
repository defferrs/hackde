package com.example

import com.example.data.model.AuthorizedTarget
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import com.example.ui.screens.findingTargetGroupKey
import com.example.ui.screens.findingsForSameTarget
import com.example.ui.screens.groupFindingsByTarget
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FindingTargetGroupingTest {

    @Test
    fun groupsFindingsSeparatelyByTargetIdEvenWithSimilarNames() {
        val targets = listOf(
            AuthorizedTarget(id = "t1", name = "Portal", urlOrScope = "https://a.example.com"),
            AuthorizedTarget(id = "t2", name = "Portal", urlOrScope = "https://b.example.com")
        )
        val findings = listOf(
            SecurityFinding(
                id = "f1", targetId = "t1", targetName = "Portal",
                severity = SeverityLevel.HIGH.name, title = "Missing HSTS",
                createdAt = Timestamp(200, 0)
            ),
            SecurityFinding(
                id = "f2", targetId = "t1", targetName = "Portal",
                severity = SeverityLevel.LOW.name, title = "Server banner",
                createdAt = Timestamp(150, 0)
            ),
            SecurityFinding(
                id = "f3", targetId = "t2", targetName = "Portal",
                severity = SeverityLevel.CRITICAL.name, title = "Disabled TLS verification",
                createdAt = Timestamp(100, 0)
            )
        )

        val groups = groupFindingsByTarget(findings, targets, "Other")
        assertEquals(2, groups.size)

        val t1Group = groups.first { it.targetId == "t1" }
        assertEquals(2, t1Group.totalCount)
        assertEquals("https://a.example.com", t1Group.scopeLabel)
        assertEquals(SeverityLevel.HIGH, t1Group.highestSeverity)
        assertEquals(1, t1Group.severityCounts[SeverityLevel.HIGH])
        assertEquals(1, t1Group.severityCounts[SeverityLevel.LOW])

        val t2Group = groups.first { it.targetId == "t2" }
        assertEquals(1, t2Group.totalCount)
        assertEquals("https://b.example.com", t2Group.scopeLabel)
        assertEquals(SeverityLevel.CRITICAL, t2Group.highestSeverity)
    }

    @Test
    fun fallsBackToTargetNameAndUnassignedBucketWhenTargetIdIsMissing() {
        val findings = listOf(
            SecurityFinding(id = "f1", targetId = "", targetName = "Staging API", severity = SeverityLevel.MEDIUM.name),
            SecurityFinding(id = "f2", targetId = "", targetName = "staging api ", severity = SeverityLevel.INFO.name),
            SecurityFinding(id = "f3", targetId = "", targetName = "", severity = SeverityLevel.LOW.name)
        )

        val groups = groupFindingsByTarget(findings, emptyList(), "Target Lainnya")
        assertEquals(2, groups.size)
        assertTrue(groups.any { it.displayName == "Staging API" && it.totalCount == 2 })
        assertTrue(groups.any { it.displayName == "Target Lainnya" && it.totalCount == 1 })
    }

    @Test
    fun findingsForSameTargetNeverIncludesOtherTargets() {
        val f1 = SecurityFinding(id = "f1", targetId = "t1", targetName = "Site A")
        val f2 = SecurityFinding(id = "f2", targetId = "t1", targetName = "Site A")
        val f3 = SecurityFinding(id = "f3", targetId = "t2", targetName = "Site B")

        val scoped = findingsForSameTarget(f1, listOf(f1, f2, f3))
        assertEquals(listOf("f1", "f2"), scoped.map { it.id })
        assertEquals("id:t1", findingTargetGroupKey(f1))
    }
}
