package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.SecurityAgent
import com.example.data.model.AiChatMessage
import com.example.data.model.Assessment
import com.example.localization.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    assessments: List<Assessment>,
    streamingText: String?,
    aiBusy: Boolean,
    selectedModel: String,
    onSendMessage: (String, Assessment?) -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    var input by remember { mutableStateOf("") }
    var selectedAssessmentId by remember { mutableStateOf<String?>(null) }
    val activeContext = assessments.firstOrNull { it.id == selectedAssessmentId }

    val quickPrompts = if (isId) {
        listOf(
            "Mengapa header HSTS penting?",
            "Bagaimana cara memverifikasi temuan ini dengan aman?",
            "Bagaimana membedakan temuan terkonfirmasi dan false positive?",
            "Kode mana yang harus diperbaiki terlebih dahulu?"
        )
    } else {
        listOf(
            "Why is HSTS important?",
            "How can I safely verify this finding?",
            "How do we distinguish confirmed vs false positives?",
            "Which source code issue should I fix first?"
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_core)
    } else null

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = strings.aiTitle,
            subtitle = "$selectedModel • ${strings.aiSubtitle}",
            trailing = {
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.NetworkCheck, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.aiDiagnosticsBtn, style = MaterialTheme.typography.labelSmall)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // AI Core Banner & 5 Coordinated Agents
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, BorderNavy, RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_ai_core,
                        contentDescription = "AI Security Intelligence Core",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color.Transparent,
                                        AbyssNavy.copy(alpha = 0.92f)
                                    )
                                )
                            )
                            .padding(12.dp)
                    ) {
                        Text(strings.aiAgentsHeader, style = MaterialTheme.typography.labelLarge, color = VioletGlow)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SecurityAgent.entries) { agent ->
                                StatusPill(
                                    text = if (isId) agent.titleId else agent.titleEn,
                                    fg = VioletGlow,
                                    bg = VioletContainer.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            // Context Selector
            if (assessments.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.aiContextLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedAssessmentId == null,
                                    onClick = { selectedAssessmentId = null },
                                    label = { Text(strings.aiNoContext) }
                                )
                            }
                            items(assessments.take(8), key = { it.id }) { a ->
                                FilterChip(
                                    selected = selectedAssessmentId == a.id,
                                    onClick = { selectedAssessmentId = a.id },
                                    label = { Text(a.targetName.take(20)) }
                                )
                            }
                        }
                    }
                }
            }

            // Privacy Notice
            item {
                Text(strings.aiPrivacyNotice, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            // Quick prompts
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickPrompts) { qp ->
                        FilterChip(
                            selected = false,
                            onClick = { input = qp },
                            label = { Text(qp, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }
            }

            // Conversation messages
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "USER"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) ElectricBlue.copy(alpha = 0.16f) else MidnightSlate,
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .border(
                                1.dp,
                                if (isUser) ElectricBlue.copy(alpha = 0.4f) else BorderNavy,
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (!isUser) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = VioletGlow, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        msg.modelUsed.ifBlank { selectedModel },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VioletGlow
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Live streaming bubble
            if (aiBusy || streamingText != null) {
                item {
                    GlassCard(accentBorder = CyberViolet.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = VioletGlow, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.aiThinking, style = MaterialTheme.typography.labelSmall, color = VioletGlow)
                        }
                        if (!streamingText.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Composer Row
        Surface(
            color = MidnightSlate,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderNavy)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(strings.aiInputHint, style = MaterialTheme.typography.bodySmall) },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val msg = input.trim()
                        if (msg.isNotEmpty() && !aiBusy) {
                            onSendMessage(msg, activeContext)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !aiBusy,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = ElectricBlue,
                        contentColor = AbyssNavy,
                        disabledContainerColor = ElevatedSlate,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.aiSend)
                }
            }
        }
    }
}
