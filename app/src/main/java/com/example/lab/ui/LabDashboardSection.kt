package com.example.lab.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.data.LabAttempt
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabLesson
import com.example.lab.data.LabLevel
import com.example.lab.data.LabProgress
import com.example.lab.data.LabScenarioCatalog
import com.example.lab.data.LabSection
import com.example.lab.engine.LabSandboxTab
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun LabDashboardSection(
    progress: LabProgress,
    attempts: List<LabAttempt>,
    recommendedLesson: LabLesson,
    isEnglish: Boolean,
    onOpenLesson: (String) -> Unit,
    onStartScenario: (String) -> Unit,
    onOpenSection: (LabSection) -> Unit,
    onOpenSandbox: (String?, LabSandboxTab) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    val totalLessons = LabCurriculumCatalog.allLessons.size
    val levelEnum = runCatching { LabLevel.valueOf(progress.currentLevel) }.getOrDefault(LabLevel.BEGINNER)
    val levelLabel = if (isEnglish) levelEnum.labelEn else levelEnum.labelId
    val pathFraction = (progress.lessonsCompleted.size.toFloat() / totalLessons.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Welcome card
        item {
            GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.4f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Science, null, tint = ElectricBlue, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.labWelcomeTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(strings.labWelcomeDesc, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "${strings.labLevelLabel}: $levelLabel",
                        fg = VioletGlow,
                        bg = VioletContainer
                    )
                    Text(
                        text = "${progress.lessonsCompleted.size} / $totalLessons ${strings.labTabLearn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { pathFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = ElectricBlue,
                    trackColor = BorderNavy
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onOpenSandbox("scn_sqli", LabSandboxTab.BROWSER) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lab_dash_open_browser_btn")
                    ) {
                        Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Mini-Browser" else "Mini-Browser", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onOpenSandbox("scn_sqli", LabSandboxTab.TERMINAL) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lab_dash_open_terminal_btn")
                    ) {
                        Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Terminal", maxLines = 1)
                    }
                }
            }
        }

        // Key metrics
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = strings.labLessonsDone,
                    value = progress.lessonsCompleted.size.toString(),
                    icon = Icons.Rounded.MenuBook,
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = strings.labChallengesDone,
                    value = progress.challengesCompleted.size.toString(),
                    icon = Icons.Rounded.EmojiEvents,
                    accent = CyberViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = strings.labStreakDays,
                    value = progress.streakDays.toString(),
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = SeverityMedium,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = if (isEnglish) "Accurate Checks" else "Evaluasi Tepat",
                    value = progress.correctCount.toString(),
                    icon = Icons.Rounded.CheckCircle,
                    accent = VerifiedEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Recommended next lesson
        item {
            GlassCard(
                accentBorder = VerifiedEmerald.copy(alpha = 0.45f),
                onClick = { onOpenLesson(recommendedLesson.id) },
                modifier = Modifier.testTag("lab_recommended_lesson_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.labRecommendedNext, style = MaterialTheme.typography.labelLarge, color = VerifiedEmerald)
                    StatusPill(
                        text = if (isEnglish) recommendedLesson.level.labelEn else recommendedLesson.level.labelId,
                        fg = ElectricBlue,
                        bg = SeverityLowBg
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(recommendedLesson.title.pick(isEnglish), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(recommendedLesson.simpleExplanation.pick(isEnglish).take(140) + "...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOpenLesson(recommendedLesson.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = AbyssNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEnglish) "Open Lesson" else "Buka Materi")
                    }
                    OutlinedButton(
                        onClick = { onOpenSection(LabSection.AI_TUTOR) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.labTabTutor)
                    }
                }
            }
        }

        // Available practice environments
        item {
            Text(strings.labAvailableEnvs, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        items(LabScenarioCatalog.scenarios.take(4), key = { it.id }) { scn ->
            GlassCard(
                onClick = { onStartScenario(scn.id) },
                modifier = Modifier.testTag("lab_env_${scn.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Terminal, null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(scn.title.pick(isEnglish), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    StatusPill(
                        text = if (isEnglish) scn.difficulty.labelEn else scn.difficulty.labelId,
                        fg = SeverityMedium,
                        bg = SeverityMediumBg
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(scn.simulatedEnvironmentLabel, style = MaterialTheme.typography.labelSmall, color = VioletGlow)
                Spacer(Modifier.height(4.dp))
                Text(scn.scenarioDescription.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 2)
            }
        }

        // Recent learning activity
        item {
            Text(strings.labRecentActivity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (attempts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Science,
                    message = strings.labNoActivityYet,
                    action = {
                        Button(onClick = { onOpenSection(LabSection.PRACTICE_LAB) }) {
                            Text(strings.labOpenPracticeBtn)
                        }
                    }
                )
            }
        } else {
            items(attempts.take(4), key = { it.id.ifBlank { it.scenarioId + it.score } }) { att ->
                val scnTitle = LabScenarioCatalog.scenarios.firstOrNull { it.id == att.scenarioId }?.title?.pick(isEnglish)
                    ?: att.scenarioId
                GlassCard(onClick = { onStartScenario(att.scenarioId) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(scnTitle, style = MaterialTheme.typography.titleSmall)
                            Text("TRAINING / SIMULATED • ${att.mode}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        val (fg, bg) = when (att.evaluationStatus) {
                            "CORRECT" -> VerifiedEmerald to EmeraldContainer
                            "PARTIAL" -> SeverityMedium to SeverityMediumBg
                            else -> VioletGlow to VioletContainer
                        }
                        StatusPill("${att.evaluationStatus} (${att.score})", fg, bg)
                    }
                }
            }
        }
    }
}
