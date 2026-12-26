package com.example.lab.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.data.LabCategory
import com.example.lab.data.LabChallengeCatalog
import com.example.lab.data.LabLevel
import com.example.localization.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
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
fun LabChallengesSection(
    attemptedIds: Set<String>,
    completedIds: Set<String>,
    isEnglish: Boolean,
    onStartChallenge: (scenarioId: String, challengeId: String) -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf<LabCategory?>(null) }

    val filtered = LabChallengeCatalog.challenges.filter {
        selectedCategory == null || it.category == selectedCategory
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(if (isEnglish) "All" else "Semua") }
                )
                LabCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(if (isEnglish) cat.labelEn else cat.labelId) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { ch ->
            val completed = ch.id in completedIds
            val attempted = ch.id in attemptedIds
            GlassCard(
                accentBorder = when {
                    completed -> VerifiedEmerald.copy(alpha = 0.55f)
                    attempted -> SeverityMedium.copy(alpha = 0.45f)
                    else -> null
                },
                modifier = Modifier.testTag("lab_challenge_${ch.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (completed) VerifiedEmerald else CyberViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (isEnglish) ch.category.labelEn else ch.category.labelId,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    val diffColor = when (ch.difficulty) {
                        LabLevel.BEGINNER -> VerifiedEmerald to EmeraldContainer
                        LabLevel.INTERMEDIATE -> SeverityMedium to SeverityMediumBg
                        LabLevel.ADVANCED -> VioletGlow to VioletContainer
                    }
                    StatusPill(
                        text = if (isEnglish) ch.difficulty.labelEn else ch.difficulty.labelId,
                        fg = diffColor.first,
                        bg = diffColor.second
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(ch.title.pick(isEnglish), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(ch.learningObjective.pick(isEnglish), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("~${ch.timeEstimateMinutes} min", ElectricBlue, SeverityLowBg)
                    StatusPill(
                        "${if (isEnglish) "Pass" else "Lulus"}: ${ch.passingScore}/${ch.maxScore}",
                        SeverityMedium,
                        SeverityMediumBg
                    )
                    if (completed) {
                        StatusPill(if (isEnglish) "Solved" else "Selesai", VerifiedEmerald, EmeraldContainer)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${if (isEnglish) "Scoring" else "Kriteria"}: ${ch.scoringCriteria.pick(isEnglish)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartChallenge(ch.scenarioId, ch.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("lab_start_challenge_${ch.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.labOpenChallengeBtn)
                    }
                    OutlinedButton(
                        onClick = { onOpenLesson(ch.lessonId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.labTabLearn)
                    }
                }
            }
        }
    }
}
