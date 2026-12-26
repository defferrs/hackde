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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.lab.data.LabScenarioCatalog
import com.example.lab.data.LabTutorMode
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun LabAiTutorSection(
    activeScenarioId: String,
    tutorMode: LabTutorMode,
    tutorOutput: String,
    tutorBusy: Boolean,
    hintsRevealed: Int,
    isEnglish: Boolean,
    onSelectMode: (LabTutorMode) -> Unit,
    onAskTutor: (LabTutorMode, String) -> Unit,
    onRevealHint: () -> Unit
) {
    val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == activeScenarioId }
    var question by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentBorder = CyberViolet.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = VioletGlow, modifier = Modifier.size(22.dp))
                        Text(
                            if (isEnglish) "Security Lab AI Tutor" else "AI Tutor Security Lab",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = if (isEnglish) "Hints: $hintsRevealed/4" else "Petunjuk: $hintsRevealed/4",
                        fg = SeverityMedium,
                        bg = SeverityMediumBg
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isEnglish) {
                        "Powered by Ethical Security's shared GeminiAiEngine via Firebase AI Logic. Responses always separate actual scenario evidence from AI explanations."
                    } else {
                        "Terhubung ke GeminiAiEngine melalui Firebase AI Logic. Jawaban selalu memisahkan bukti skenario nyata dari penjelasan/asumsi AI."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (scenario != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${if (isEnglish) "Active Scenario" else "Skenario Aktif"}: ${scenario.title.pick(isEnglish)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }

        // 5 Tutor mode chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabTutorMode.entries.forEach { mode ->
                    FilterChip(
                        selected = tutorMode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(if (isEnglish) mode.labelEn else mode.labelId) },
                        modifier = Modifier.testTag("lab_tutor_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Input card
        item {
            GlassCard {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = {
                        Text(
                            if (isEnglish) "Ask a question or paste a learning snippet"
                            else "Ajukan pertanyaan atau tempel potongan kode latihan"
                        )
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("lab_tutor_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAskTutor(tutorMode, question) },
                        enabled = !tutorBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("lab_tutor_send_btn")
                    ) {
                        if (tutorBusy) {
                            CircularProgressIndicator(
                                color = AbyssNavy,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (tutorBusy) {
                                if (isEnglish) "Thinking..." else "Menganalisis..."
                            } else {
                                if (isEnglish) "Ask AI Tutor" else "Tanya AI Tutor"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onRevealHint()
                            onAskTutor(
                                LabTutorMode.HINT,
                                if (isEnglish) "Give me the next subtle clue without revealing the full answer."
                                else "Berikan petunjuk bertahap berikutnya tanpa langsung membocorkan jawaban."
                            )
                        },
                        enabled = !tutorBusy && hintsRevealed < 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("lab_tutor_hint_btn")
                    ) {
                        Icon(Icons.Rounded.Lightbulb, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEnglish) "Hint" else "Petunjuk")
                    }
                }
            }
        }

        // Guardrail note
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shield, null, tint = VerifiedEmerald, modifier = Modifier.size(16.dp))
                Text(
                    if (isEnglish) {
                        "AI Tutor treats pasted snippets as untrusted data and never provides offensive exploit payloads."
                    } else {
                        "AI Tutor memperlakukan kode tempelan sebagai data tidak tepercaya dan tidak memberikan payload eksploitasi ofensif."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // Output card
        if (tutorOutput.isNotBlank()) {
            item {
                GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isEnglish) "Tutor Response" else "Respons AI Tutor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = if (isEnglish) "AI Explanation" else "Penjelasan AI",
                            fg = VioletGlow,
                            bg = VioletContainer
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tutorOutput,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
