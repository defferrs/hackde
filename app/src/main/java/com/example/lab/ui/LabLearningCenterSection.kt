package com.example.lab.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabLesson
import com.example.lab.data.LabLevel
import com.example.localization.LocalAppStrings
import com.example.ui.components.CodeBlock
import com.example.ui.components.ExpandableSectionCard
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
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
fun LabLearningCenterSection(
    selectedLevel: LabLevel,
    activeLesson: LabLesson?,
    completedIds: Set<String>,
    lastCheckResult: Pair<String, Boolean>?,
    isEnglish: Boolean,
    onSelectLevel: (LabLevel) -> Unit,
    onOpenLesson: (String) -> Unit,
    onBackToList: () -> Unit,
    onCheckKnowledge: (LabLesson, Int) -> Unit,
    onLaunchScenario: (String) -> Unit,
    onAskTutor: (String) -> Unit
) {
    if (activeLesson != null) {
        BackHandler { onBackToList() }
        LabLessonDetailView(
            lesson = activeLesson,
            isCompleted = activeLesson.id in completedIds,
            lastCheckResult = lastCheckResult?.takeIf { it.first == activeLesson.id }?.second,
            isEnglish = isEnglish,
            onBack = onBackToList,
            onCheckKnowledge = { idx -> onCheckKnowledge(activeLesson, idx) },
            onLaunchScenario = onLaunchScenario,
            onAskTutor = { onAskTutor(activeLesson.title.pick(isEnglish)) }
        )
        return
    }

    val lessons = LabCurriculumCatalog.lessonsByLevel(selectedLevel)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabLevel.entries.forEach { lvl ->
                    val count = LabCurriculumCatalog.lessonsByLevel(lvl).size
                    val done = LabCurriculumCatalog.lessonsByLevel(lvl).count { it.id in completedIds }
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { onSelectLevel(lvl) },
                        label = {
                            Text("${if (isEnglish) lvl.labelEn else lvl.labelId} ($done/$count)")
                        },
                        modifier = Modifier.testTag("lab_level_${lvl.name.lowercase()}")
                    )
                }
            }
        }

        items(lessons, key = { it.id }) { lesson ->
            val done = lesson.id in completedIds
            GlassCard(
                accentBorder = if (done) VerifiedEmerald.copy(alpha = 0.5f) else null,
                onClick = { onOpenLesson(lesson.id) },
                modifier = Modifier.testTag("lab_lesson_${lesson.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) lesson.category.labelEn else lesson.category.labelId,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    if (done) {
                        StatusPill(
                            text = if (isEnglish) "Completed" else "Selesai",
                            fg = VerifiedEmerald,
                            bg = EmeraldContainer
                        )
                    } else {
                        StatusPill(
                            text = "${lesson.estimatedMinutes} min",
                            fg = SeverityMedium,
                            bg = SeverityMediumBg
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(lesson.title.pick(isEnglish), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(lesson.simpleExplanation.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 2)
                if (lesson.cweRefs.isNotEmpty() || lesson.owaspRef.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = (lesson.cweRefs + listOfNotNull(lesson.owaspRef.ifBlank { null })).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberViolet
                    )
                }
            }
        }
    }
}

@Composable
private fun LabLessonDetailView(
    lesson: LabLesson,
    isCompleted: Boolean,
    lastCheckResult: Boolean?,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onCheckKnowledge: (Int) -> Unit,
    onLaunchScenario: (String) -> Unit,
    onAskTutor: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedOption by remember(lesson.id) { mutableIntStateOf(-1) }
    val options = if (isEnglish) lesson.knowledgeCheck.optionsEn else lesson.knowledgeCheck.optionsId

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lab_lesson_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.title.pick(isEnglish), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${if (isEnglish) lesson.level.labelEn else lesson.level.labelId} • ${lesson.estimatedMinutes} min ${if (lesson.owaspRef.isNotBlank()) "• ${lesson.owaspRef}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
                if (isCompleted) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = VerifiedEmerald)
                }
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "1. Learning Objectives" else "1. Tujuan Pembelajaran",
                icon = Icons.Rounded.Lightbulb,
                initiallyExpanded = true
            ) {
                Text(lesson.learningObjectives.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "2. Simple Explanation" else "2. Penjelasan Sederhana",
                icon = Icons.Rounded.Lightbulb,
                accent = VerifiedEmerald,
                initiallyExpanded = true
            ) {
                Text(lesson.simpleExplanation.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "3. Technical Explanation" else "3. Penjelasan Teknis",
                icon = Icons.Rounded.Code,
                accent = CyberViolet,
                initiallyExpanded = false
            ) {
                Text(lesson.technicalExplanation.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "4. Visual / Code Example" else "4. Contoh Visual / Kode",
                icon = Icons.Rounded.Code,
                initiallyExpanded = true
            ) {
                CodeBlock(code = lesson.visualExample, label = "TRAINING / SIMULATED EXAMPLE")
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "5. Safe Demonstration" else "5. Demonstrasi Aman",
                icon = Icons.Rounded.Shield,
                accent = VerifiedEmerald,
                initiallyExpanded = false
            ) {
                Text(lesson.safeDemonstration.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "6. Common Mistakes" else "6. Kesalahan Umum",
                icon = Icons.Rounded.Warning,
                accent = SeverityMedium,
                initiallyExpanded = false
            ) {
                Text(lesson.commonMistakes.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "7. Defensive Detection" else "7. Cara Deteksi Defensif",
                icon = Icons.Rounded.Search,
                initiallyExpanded = false
            ) {
                Text(lesson.defensiveDetection.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            ExpandableSectionCard(
                title = if (isEnglish) "8. Remediation Guidance" else "8. Panduan Perbaikan",
                icon = Icons.Rounded.Build,
                accent = VerifiedEmerald,
                initiallyExpanded = false
            ) {
                Text(lesson.remediationGuidance.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
            }
        }

        // Knowledge check (9)
        item {
            GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Quiz, null, tint = ElectricBlue)
                    Text(
                        if (isEnglish) "9. Knowledge Check" else "9. Uji Pemahaman",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(lesson.knowledgeCheck.question.pick(isEnglish), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                options.forEachIndexed { idx, opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOption = idx }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedOption == idx, onClick = { selectedOption = idx })
                        Spacer(Modifier.width(6.dp))
                        Text(opt, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (selectedOption >= 0) onCheckKnowledge(selectedOption) },
                    enabled = selectedOption >= 0,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lab_check_answer_btn")
                ) {
                    Text(strings.labCompleteLessonBtn)
                }
                if (lastCheckResult != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill(
                        text = if (lastCheckResult) {
                            if (isEnglish) "Correct!" else "Tepat!"
                        } else {
                            if (isEnglish) "Try Again" else "Coba Lagi"
                        },
                        fg = if (lastCheckResult) VerifiedEmerald else SeverityCritical,
                        bg = if (lastCheckResult) EmeraldContainer else SeverityCriticalBg
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(lesson.knowledgeCheck.explanation.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        // Actions: Related Practice Lab + AI Tutor (10)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!lesson.relatedScenarioId.isNullOrBlank()) {
                    Button(
                        onClick = { onLaunchScenario(lesson.relatedScenarioId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lab_open_related_scenario_btn")
                    ) {
                        Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.labOpenPracticeBtn)
                    }
                }
                OutlinedButton(
                    onClick = onAskTutor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lab_lesson_ask_tutor_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.labAskTutorBtn)
                }
            }
        }
    }
}
