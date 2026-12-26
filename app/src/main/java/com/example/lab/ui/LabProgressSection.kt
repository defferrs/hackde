package com.example.lab.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.data.LabAchievement
import com.example.lab.data.LabAchievementsCatalog
import com.example.lab.data.LabAttempt
import com.example.lab.data.LabCategory
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabProgress
import com.example.lab.data.LabScenarioCatalog
import com.example.localization.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun LabProgressSection(
    progress: LabProgress,
    attempts: List<LabAttempt>,
    achievements: List<LabAchievement>,
    isEnglish: Boolean,
    onOpenLesson: (String) -> Unit,
    onOpenScenario: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val totalLessons = LabCurriculumCatalog.allLessons.size
    val unlockedKeys = achievements.map { it.badgeKey }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = strings.labLessonsDone,
                    value = "${progress.lessonsCompleted.size}/$totalLessons",
                    icon = Icons.Rounded.MenuBook,
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = strings.labStreakDays,
                    value = progress.streakDays.toString(),
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = SeverityMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = if (isEnglish) "Correct / Partial" else "Tepat / Sebagian",
                    value = "${progress.correctCount} / ${progress.partialCount}",
                    icon = Icons.Rounded.CheckCircle,
                    accent = VerifiedEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = if (isEnglish) "Total Attempts" else "Total Latihan",
                    value = attempts.size.toString(),
                    icon = Icons.Rounded.Replay,
                    accent = CyberViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Topic proficiency
        item {
            GlassCard {
                Text(strings.labTopicProficiency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LabCategory.entries.forEach { cat ->
                    val score = (progress.categoryScores[cat.name] ?: 0L).coerceIn(0L, 100L)
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isEnglish) cat.labelEn else cat.labelId, style = MaterialTheme.typography.bodySmall)
                            Text("$score%", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { score / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = when {
                                score >= 75 -> VerifiedEmerald
                                score >= 40 -> SeverityMedium
                                else -> CyberViolet
                            },
                            trackColor = BorderNavy
                        )
                    }
                }
            }
        }

        // Repeated mistakes / recommendations
        if (progress.mistakeCategories.isNotEmpty()) {
            item {
                GlassCard(accentBorder = SeverityMedium.copy(alpha = 0.45f)) {
                    Text(strings.labReviewRecommended, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SeverityMedium)
                    Spacer(Modifier.height(6.dp))
                    progress.mistakeCategories.forEach { catKey ->
                        val cat = runCatching { LabCategory.valueOf(catKey) }.getOrNull()
                        val lesson = LabCurriculumCatalog.allLessons.firstOrNull { it.category == cat }
                        if (cat != null && lesson != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isEnglish) cat.labelEn else cat.labelId, style = MaterialTheme.typography.bodySmall)
                                StatusPill(
                                    text = if (isEnglish) "Review" else "Ulangi",
                                    fg = SeverityMedium,
                                    bg = SeverityMediumBg
                                )
                            }
                            Text(
                                text = lesson.title.pick(isEnglish),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                    }
                }
            }
        }

        // Calm milestone badges
        item {
            Text(strings.labAchievementsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(LabAchievementsCatalog.all, key = { it.badgeKey }) { spec ->
            val unlocked = spec.badgeKey in unlockedKeys
            GlassCard(
                accentBorder = if (unlocked) VerifiedEmerald.copy(alpha = 0.5f) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) VerifiedEmerald else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.title.pick(isEnglish), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(spec.description.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    StatusPill(
                        text = if (unlocked) {
                            if (isEnglish) "Unlocked" else "Tercapai"
                        } else {
                            if (isEnglish) "Locked" else "Terkunci"
                        },
                        fg = if (unlocked) VerifiedEmerald else VioletGlow,
                        bg = if (unlocked) EmeraldContainer else VioletContainer
                    )
                }
            }
        }

        // Attempt history
        if (attempts.isNotEmpty()) {
            item {
                Text(
                    if (isEnglish) "Recent Practice Submissions" else "Riwayat Pengumpulan Latihan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(attempts.take(10), key = { it.id.ifBlank { it.scenarioId + it.score } }) { att ->
                val title = LabScenarioCatalog.scenarios.firstOrNull { it.id == att.scenarioId }?.title?.pick(isEnglish)
                    ?: att.scenarioId
                GlassCard(onClick = { onOpenScenario(att.scenarioId) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "TRAINING / SIMULATED • ${att.mode} • ${if (isEnglish) "Hints" else "Petunjuk"}: ${att.hintsUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val (fg, bg) = when (att.evaluationStatus) {
                            "CORRECT" -> VerifiedEmerald to EmeraldContainer
                            "PARTIAL" -> SeverityMedium to SeverityMediumBg
                            else -> VioletGlow to VioletContainer
                        }
                        StatusPill("${att.evaluationStatus} ${att.score}", fg, bg)
                    }
                }
            }
        }
    }
}
