package com.example.lab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabSection
import com.example.lab.engine.LabSandboxTab
import com.example.lab.viewmodel.SecurityLabViewModel
import com.example.localization.LocalAppStrings
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun SecurityLabScreen(
    vm: SecurityLabViewModel,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isEnglish = strings.languageCode == "en"

    val activeSection by vm.activeSection.collectAsStateWithLifecycle()
    val sandboxTab by vm.sandboxTab.collectAsStateWithLifecycle()
    val selectedLevel by vm.selectedLevel.collectAsStateWithLifecycle()
    val activeLessonId by vm.activeLessonId.collectAsStateWithLifecycle()
    val activeScenarioId by vm.activeScenarioId.collectAsStateWithLifecycle()
    val activeChallengeId by vm.activeChallengeId.collectAsStateWithLifecycle()
    val exerciseMode by vm.exerciseMode.collectAsStateWithLifecycle()
    val hintsRevealed by vm.hintsRevealed.collectAsStateWithLifecycle()
    val showSolution by vm.showSolution.collectAsStateWithLifecycle()
    val lastEvaluation by vm.lastEvaluation.collectAsStateWithLifecycle()
    val tutorMode by vm.tutorMode.collectAsStateWithLifecycle()
    val tutorOutput by vm.tutorOutput.collectAsStateWithLifecycle()
    val tutorBusy by vm.tutorBusy.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val attempts by vm.attempts.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val checkResult by vm.lastKnowledgeCheckResult.collectAsStateWithLifecycle()

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        onShowMessage(msg)
        vm.clearBanner()
    }

    val sections = listOf(
        Triple(LabSection.DASHBOARD, strings.labTabDashboard, Icons.Rounded.Dashboard),
        Triple(LabSection.SANDBOX, strings.labTabSandbox, Icons.Rounded.Public),
        Triple(LabSection.LEARNING_CENTER, strings.labTabLearn, Icons.Rounded.MenuBook),
        Triple(LabSection.PRACTICE_LAB, strings.labTabPractice, Icons.Rounded.Terminal),
        Triple(LabSection.AI_TUTOR, strings.labTabTutor, Icons.Rounded.AutoAwesome),
        Triple(LabSection.CHALLENGE_CENTER, strings.labTabChallenges, Icons.Rounded.EmojiEvents),
        Triple(LabSection.LEARNING_PROGRESS, strings.labTabProgress, Icons.Rounded.Timeline)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = strings.navSecurityLab,
            subtitle = strings.labSubtitle,
            trailing = {
                StatusPill(
                    text = strings.labSimulatedBadge,
                    fg = SeverityMedium,
                    bg = SeverityMediumBg
                )
            }
        )

        // Persistent isolation notice
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VioletContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(1.dp, CyberViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .testTag("lab_isolation_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = VioletGlow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.labIsolationBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 6-section horizontal tab bar with 48.dp touch targets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEach { (sec, label, icon) ->
                LabTabChip(
                    label = label,
                    icon = icon,
                    selected = activeSection == sec,
                    onClick = { vm.openSection(sec) },
                    modifier = Modifier.testTag("lab_tab_${sec.name.lowercase()}")
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSection) {
                LabSection.DASHBOARD -> LabDashboardSection(
                    progress = progress,
                    attempts = attempts,
                    recommendedLesson = vm.recommendedNextLesson(),
                    isEnglish = isEnglish,
                    onOpenLesson = { vm.openLesson(it) },
                    onStartScenario = { id -> vm.startScenario(id) },
                    onOpenSection = { vm.openSection(it) },
                    onOpenSandbox = { scnId, tab -> vm.openSandbox(scnId, tab) }
                )

                LabSection.SANDBOX -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LabSandboxPanel(
                            activeScenarioId = activeScenarioId,
                            isEnglish = isEnglish,
                            onSelectScenario = { id -> vm.openSandbox(id, sandboxTab) },
                            controlledTab = sandboxTab,
                            onTabChange = { vm.setSandboxTab(it) }
                        )
                    }
                }

                LabSection.LEARNING_CENTER -> LabLearningCenterSection(
                    selectedLevel = selectedLevel,
                    activeLesson = activeLessonId?.let { LabCurriculumCatalog.lessonById(it) },
                    completedIds = progress.lessonsCompleted.toSet(),
                    lastCheckResult = checkResult,
                    isEnglish = isEnglish,
                    onSelectLevel = { vm.selectLevel(it) },
                    onOpenLesson = { vm.openLesson(it) },
                    onBackToList = { vm.closeLessonDetail() },
                    onCheckKnowledge = { lesson, idx -> vm.completeLessonKnowledgeCheck(lesson, idx) },
                    onLaunchScenario = { scnId -> vm.startScenario(scnId) },
                    onAskTutor = { lessonTitle ->
                        vm.askAiTutor(
                            mode = com.example.lab.data.LabTutorMode.EXPLANATION,
                            question = if (isEnglish) "Explain simply: $lessonTitle" else "Jelaskan secara sederhana: $lessonTitle"
                        )
                        vm.openSection(LabSection.AI_TUTOR)
                    }
                )

                LabSection.PRACTICE_LAB -> LabPracticeSection(
                    activeScenarioId = activeScenarioId,
                    activeChallengeId = activeChallengeId,
                    exerciseMode = exerciseMode,
                    hintsRevealed = hintsRevealed,
                    showSolution = showSolution,
                    lastEvaluation = lastEvaluation,
                    isEnglish = isEnglish,
                    onSelectScenario = { id -> vm.startScenario(id, exerciseMode, null) },
                    onModeChange = { vm.setExerciseMode(it) },
                    onRevealHint = { vm.revealNextHint() },
                    onToggleSolution = { vm.toggleSolutionVisibility(it) },
                    onReset = { vm.resetScenario() },
                    onSubmit = { sub -> vm.submitInvestigation(sub) },
                    onOpenLesson = { lessonId -> vm.openLesson(lessonId) },
                    onOpenSandbox = { id -> vm.openSandbox(id, LabSandboxTab.BROWSER) },
                    onAskTutor = { mode, question, sub ->
                        vm.askAiTutor(mode, question, sub)
                        vm.openSection(LabSection.AI_TUTOR)
                    }
                )

                LabSection.AI_TUTOR -> LabAiTutorSection(
                    activeScenarioId = activeScenarioId,
                    tutorMode = tutorMode,
                    tutorOutput = tutorOutput,
                    tutorBusy = tutorBusy,
                    hintsRevealed = hintsRevealed,
                    isEnglish = isEnglish,
                    onSelectMode = { vm.selectTutorMode(it) },
                    onAskTutor = { mode, q -> vm.askAiTutor(mode, q) },
                    onRevealHint = { vm.revealNextHint() }
                )

                LabSection.CHALLENGE_CENTER -> LabChallengesSection(
                    attemptedIds = progress.challengesAttempted.toSet(),
                    completedIds = progress.challengesCompleted.toSet(),
                    isEnglish = isEnglish,
                    onStartChallenge = { scenarioId, challengeId ->
                        vm.startScenario(scenarioId, com.example.lab.data.LabExerciseMode.INDEPENDENT, challengeId)
                    },
                    onOpenLesson = { vm.openLesson(it) }
                )

                LabSection.LEARNING_PROGRESS -> LabProgressSection(
                    progress = progress,
                    attempts = attempts,
                    achievements = achievements,
                    isEnglish = isEnglish,
                    onOpenLesson = { vm.openLesson(it) },
                    onOpenScenario = { vm.startScenario(it) }
                )
            }
        }
    }
}

@Composable
private fun LabTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) ElectricBlue.copy(alpha = 0.16f) else MidnightSlate
    val border = if (selected) ElectricBlue.copy(alpha = 0.7f) else BorderNavy
    val fg = if (selected) ElectricBlue else TextMuted

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
