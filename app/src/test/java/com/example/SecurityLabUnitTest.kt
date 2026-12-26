package com.example

import com.example.lab.data.LabAchievementsCatalog
import com.example.lab.data.LabCategory
import com.example.lab.data.LabChallengeCatalog
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabEvaluationStatus
import com.example.lab.data.LabExerciseMode
import com.example.lab.data.LabInvestigationSubmission
import com.example.lab.data.LabLevel
import com.example.lab.data.LabProgress
import com.example.lab.data.LabScenarioCatalog
import com.example.lab.engine.LabEvaluationEngine
import com.example.lab.viewmodel.SecurityLabViewModel
import com.example.localization.EnglishStrings
import com.example.localization.IndonesianStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityLabUnitTest {

    @Test
    fun curriculumContainsAll26CompleteLessonsAcrossThreeLevels() {
        val beginner = LabCurriculumCatalog.lessonsByLevel(LabLevel.BEGINNER)
        val intermediate = LabCurriculumCatalog.lessonsByLevel(LabLevel.INTERMEDIATE)
        val advanced = LabCurriculumCatalog.lessonsByLevel(LabLevel.ADVANCED)

        assertEquals(8, beginner.size)
        assertEquals(9, intermediate.size)
        assertEquals(9, advanced.size)
        assertEquals(26, LabCurriculumCatalog.allLessons.size)

        LabCurriculumCatalog.allLessons.forEach { lesson ->
            assertTrue("Missing objectives on ${lesson.id}", lesson.learningObjectives.id.isNotBlank() && lesson.learningObjectives.en.isNotBlank())
            assertTrue("Missing simple explanation on ${lesson.id}", lesson.simpleExplanation.id.isNotBlank() && lesson.simpleExplanation.en.isNotBlank())
            assertTrue("Missing technical explanation on ${lesson.id}", lesson.technicalExplanation.id.isNotBlank() && lesson.technicalExplanation.en.isNotBlank())
            assertTrue("Missing visual example on ${lesson.id}", lesson.visualExample.isNotBlank())
            assertTrue("Missing safe demo on ${lesson.id}", lesson.safeDemonstration.id.isNotBlank())
            assertTrue("Missing common mistakes on ${lesson.id}", lesson.commonMistakes.id.isNotBlank())
            assertTrue("Missing detection on ${lesson.id}", lesson.defensiveDetection.id.isNotBlank())
            assertTrue("Missing remediation on ${lesson.id}", lesson.remediationGuidance.id.isNotBlank())
            assertTrue("Invalid quiz index on ${lesson.id}", lesson.knowledgeCheck.correctIndex in lesson.knowledgeCheck.optionsId.indices)
            assertEquals("Mismatched ID/EN quiz option count on ${lesson.id}", lesson.knowledgeCheck.optionsId.size, lesson.knowledgeCheck.optionsEn.size)
        }
    }

    @Test
    fun allScenariosAreStrictlyIsolatedTrainingEnvironments() {
        assertTrue(LabScenarioCatalog.scenarios.size >= 10)
        LabScenarioCatalog.scenarios.forEach { scn ->
            assertTrue(
                "Scenario ${scn.id} failed isolation check: ${scn.simulatedEnvironmentLabel}",
                LabEvaluationEngine.isIsolatedTrainingTarget(scn.simulatedEnvironmentLabel)
            )
            assertTrue("Scenario ${scn.id} must have 4 hints", scn.hints.size == 4)
            assertNotNull("Related lesson missing for ${scn.id}", LabCurriculumCatalog.lessonById(scn.relatedLessonId))
        }
        assertFalse(LabEvaluationEngine.isIsolatedTrainingTarget("https://example.com"))
        assertFalse(LabEvaluationEngine.isIsolatedTrainingTarget("http://192.168.1.1"))
        assertTrue(LabEvaluationEngine.isIsolatedTrainingTarget("TRAINING / SIMULATED — lab://campus.local"))
    }

    @Test
    fun evaluatorScoresAccurateInvestigationAsCorrect() {
        val sqli = LabScenarioCatalog.scenarios.first { it.id == "scn_sqli" }
        val result = LabEvaluationEngine.evaluate(
            sqli,
            LabInvestigationSubmission(
                scenarioId = sqli.id,
                mode = LabExerciseMode.INDEPENDENT,
                vulnerabilityExists = true,
                vulnerabilityType = "SQL Injection (CWE-89)",
                affectedComponent = "/api/v1/login UserRepository.findByEmail",
                whyInsecure = "Direct string concatenation builds a raw SQL query without prepared statements",
                supportingEvidence = "SELECT id, name FROM accounts WHERE email = ' + email and SQLSTATE[42000] syntax error",
                proposedRemediation = "Use parameterized prepared statements with ? placeholder binding"
            )
        )
        assertEquals(LabEvaluationStatus.CORRECT, result.status)
        assertTrue("Expected score >= 80, got ${result.totalScore}", result.totalScore >= 80)
        assertTrue(result.criteria.all { it.verdict == "CORRECT_ID" })
    }

    @Test
    fun evaluatorFlagsUnsupportedAssumptionsAsPartialOrIncorrect() {
        val xss = LabScenarioCatalog.scenarios.first { it.id == "scn_xss" }
        val partial = LabEvaluationEngine.evaluate(
            xss,
            LabInvestigationSubmission(
                scenarioId = xss.id,
                mode = LabExerciseMode.GUIDED,
                vulnerabilityExists = true,
                vulnerabilityType = "XSS",
                affectedComponent = "search page",
                whyInsecure = "",
                supportingEvidence = "",
                proposedRemediation = ""
            )
        )
        assertEquals(LabEvaluationStatus.PARTIAL, partial.status)
        assertTrue(partial.criteria.any { it.verdict == "UNSUPPORTED_ASSUMPTION" })
        assertNotNull(partial.recommendedLessonId)

        val wrong = LabEvaluationEngine.evaluate(
            xss,
            LabInvestigationSubmission(
                scenarioId = xss.id,
                mode = LabExerciseMode.INDEPENDENT,
                vulnerabilityExists = false,
                vulnerabilityType = "None",
                affectedComponent = "",
                whyInsecure = "",
                supportingEvidence = "",
                proposedRemediation = ""
            )
        )
        assertEquals(LabEvaluationStatus.INCORRECT, wrong.status)
    }

    @Test
    fun cleanControlScenarioRewardsAccurateNoVulnDecisionAndCatchesFalsePositive() {
        val clean = LabScenarioCatalog.scenarios.firstOrNull { !it.hasVulnerability }
        assertNotNull("Expected a clean control scenario", clean)
        clean!!

        val accurate = LabEvaluationEngine.evaluate(
            clean,
            LabInvestigationSubmission(
                scenarioId = clean.id,
                mode = LabExerciseMode.INDEPENDENT,
                vulnerabilityExists = false,
                vulnerabilityType = "None (secure control)",
                affectedComponent = clean.expectedComponent,
                whyInsecure = clean.insecureReasonKeywords.take(3).joinToString(" "),
                supportingEvidence = clean.evidenceKeywords.take(3).joinToString(" "),
                proposedRemediation = clean.remediationKeywords.take(2).joinToString(" ")
            )
        )
        assertEquals(LabEvaluationStatus.CORRECT, accurate.status)

        val falsePositive = LabEvaluationEngine.evaluate(
            clean,
            LabInvestigationSubmission(
                scenarioId = clean.id,
                mode = LabExerciseMode.INDEPENDENT,
                vulnerabilityExists = true,
                vulnerabilityType = "SQL Injection",
                affectedComponent = "endpoint",
                whyInsecure = "I assume it is vulnerable",
                supportingEvidence = "no evidence",
                proposedRemediation = "rewrite everything"
            )
        )
        assertEquals(LabEvaluationStatus.INCORRECT, falsePositive.status)
    }

    @Test
    fun challengesCoverAllCategoriesAndValidReferences() {
        val coveredCategories = LabChallengeCatalog.challenges.map { it.category }.toSet()
        assertEquals(LabCategory.entries.toSet(), coveredCategories)
        LabChallengeCatalog.challenges.forEach { ch ->
            assertTrue(LabScenarioCatalog.scenarios.any { it.id == ch.scenarioId })
            assertNotNull(LabCurriculumCatalog.lessonById(ch.lessonId))
        }
    }

    @Test
    fun findingToLessonRecommendationsMapAccurately() {
        assertEquals("les_int_sqli", LabCurriculumCatalog.recommendLessonForFinding("CWE-89", "Injection", "Raw query").id)
        assertEquals("les_int_xss", LabCurriculumCatalog.recommendLessonForFinding("CWE-79", "Web", "Reflected param").id)
        assertEquals("les_int_csrf", LabCurriculumCatalog.recommendLessonForFinding("CWE-352", "Web", "Missing token").id)
        assertEquals("les_int_idor", LabCurriculumCatalog.recommendLessonForFinding("CWE-639", "Access", "Object ID").id)
        assertEquals("les_beg_http", LabCurriculumCatalog.recommendLessonForFinding("CWE-319", "TLS", "Missing HSTS").id)
        assertEquals("les_adv_network", LabCurriculumCatalog.recommendLessonForFinding("CWE-284", "Network", "Open port").id)
    }

    @Test
    fun streakAndAchievementBadgeCalculationWorkCorrectly() {
        assertEquals(1L, SecurityLabViewModel.computeNextStreak("", "2026-12-25", 0L))
        assertEquals(2L, SecurityLabViewModel.computeNextStreak("2026-12-24", "2026-12-25", 1L))
        assertEquals(2L, SecurityLabViewModel.computeNextStreak("2026-12-25", "2026-12-25", 2L))
        assertEquals(1L, SecurityLabViewModel.computeNextStreak("2026-12-20", "2026-12-25", 5L))

        val beginnerIds = LabCurriculumCatalog.lessonsByLevel(LabLevel.BEGINNER).map { it.id }
        val progress = LabProgress(
            lessonsCompleted = beginnerIds,
            challengesCompleted = listOf("ch1", "ch2", "ch3"),
            correctCount = 3L,
            streakDays = 3L
        )
        val badges = SecurityLabViewModel.determineUnlockedBadges(progress, emptySet(), justSolvedIndependentLowHint = true)
        assertEquals(LabAchievementsCatalog.all.map { it.badgeKey }.toSet(), badges.toSet())
    }

    @Test
    fun bilingualLabStringsArePopulated() {
        listOf(IndonesianStrings, EnglishStrings).forEach { s ->
            assertTrue(s.navSecurityLab.isNotBlank())
            assertTrue(s.labSimulatedBadge.isNotBlank())
            assertTrue(s.labIsolationBanner.isNotBlank())
            assertTrue(s.labLearnLink.isNotBlank())
            assertTrue(s.labSubmitInvestigation.isNotBlank())
        }
    }
}
