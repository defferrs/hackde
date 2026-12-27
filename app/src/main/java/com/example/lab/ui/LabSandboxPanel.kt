package com.example.lab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lab.engine.LabSandboxEngine
import com.example.lab.engine.LabSandboxTab
import com.example.lab.engine.LabTerminalEntry
import com.example.ui.components.CodeBlock
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald

private enum class BrowserResultTab { PREVIEW, HEADERS, LOG, TRACE }

@Composable
fun LabSandboxPanel(
    activeScenarioId: String,
    isEnglish: Boolean,
    onSelectScenario: (String) -> Unit,
    controlledTab: LabSandboxTab? = null,
    onTabChange: ((LabSandboxTab) -> Unit)? = null
) {
    val target = remember(activeScenarioId) { LabSandboxEngine.targetForScenario(activeScenarioId) }
    var internalTab by remember { mutableStateOf(LabSandboxTab.BROWSER) }
    val activeTab = controlledTab ?: internalTab
    val setActiveTab: (LabSandboxTab) -> Unit = { newTab ->
        internalTab = newTab
        onTabChange?.invoke(newTab)
    }
    var isPatched by remember(activeScenarioId) { mutableStateOf(false) }

    var addressText by remember(activeScenarioId) { mutableStateOf(target.url) }
    var addressError by remember(activeScenarioId) { mutableStateOf<String?>(null) }
    var inputPrimary by remember(activeScenarioId) { mutableStateOf(target.defaultInput) }
    var inputSecondary by remember(activeScenarioId) { mutableStateOf(target.defaultSecondary) }
    var response by remember(activeScenarioId, isPatched) {
        mutableStateOf(LabSandboxEngine.simulateRequest(activeScenarioId, target.defaultInput, target.defaultSecondary, isPatched))
    }
    var resultTab by remember { mutableStateOf(BrowserResultTab.PREVIEW) }

    var commandInput by remember { mutableStateOf("") }
    val terminalHistory = remember {
        mutableStateListOf(
            LabTerminalEntry(
                command = "welcome",
                output = if (isEnglish) {
                    "Hackde Offline Lab Sandbox ready. Zero real network calls.\nType 'help' or 'ls', or try 'open lab://campus-library.local'."
                } else {
                    "Sandbox Offline Hackde siap. Tanpa koneksi jaringan nyata.\nKetik 'help' atau 'ls', atau coba 'open lab://campus-library.local'."
                }
            )
        )
    }

    fun runCommand(raw: String) {
        val result = LabSandboxEngine.executeCommand(raw, activeScenarioId, isPatched, isEnglish)
        if (result.clearHistory) {
            terminalHistory.clear()
        } else if (result.entry != null) {
            terminalHistory.add(result.entry)
            if (terminalHistory.size > 40) terminalHistory.removeAt(0)
        }
        if (result.togglePatched) {
            isPatched = !isPatched
        }
        if (result.nextScenarioId != null) {
            onSelectScenario(result.nextScenarioId)
        }
    }

    GlassCard(accentBorder = if (isPatched) VerifiedEmerald.copy(alpha = 0.55f) else ElectricBlue.copy(alpha = 0.55f)) {
        // Header + offline badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isEnglish) "Interactive Lab Sandbox" else "Sandbox Lab Interaktif",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            StatusPill(
                text = "SIMULATED / OFFLINE",
                fg = SeverityMedium,
                bg = SeverityMediumBg
            )
        }

        Spacer(Modifier.height(10.dp))

        // Tab switcher + Vulnerable/Patched toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = activeTab == LabSandboxTab.BROWSER,
                onClick = { setActiveTab(LabSandboxTab.BROWSER) },
                leadingIcon = { Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (isEnglish) "Mini-Browser" else "Mini-Browser") },
                modifier = Modifier.testTag("lab_sandbox_tab_browser")
            )
            FilterChip(
                selected = activeTab == LabSandboxTab.TERMINAL,
                onClick = { setActiveTab(LabSandboxTab.TERMINAL) },
                leadingIcon = { Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (isEnglish) "Terminal" else "Terminal") },
                modifier = Modifier.testTag("lab_sandbox_tab_terminal")
            )
            FilterChip(
                selected = isPatched,
                onClick = { isPatched = !isPatched },
                leadingIcon = {
                    Icon(
                        if (isPatched) Icons.Rounded.Shield else Icons.Rounded.Warning,
                        null,
                        tint = if (isPatched) VerifiedEmerald else SeverityMedium,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        if (isPatched) {
                            if (isEnglish) "Mode: Patched" else "Mode: Diperbaiki"
                        } else {
                            if (isEnglish) "Mode: Vulnerable" else "Mode: Rentan"
                        }
                    )
                },
                modifier = Modifier.testTag("lab_sandbox_patch_toggle")
            )
        }

        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            LabSandboxTab.BROWSER -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 1-tap lab:// target switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LabSandboxEngine.targets.forEach { t ->
                            FilterChip(
                                selected = t.scenarioId == activeScenarioId,
                                onClick = {
                                    addressError = null
                                    addressText = t.url
                                    onSelectScenario(t.scenarioId)
                                },
                                label = {
                                    Text(
                                        t.url.removePrefix("lab://"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            )
                        }
                    }
                    // Address bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            OutlinedTextField(
                                value = addressText,
                                onValueChange = {
                                    addressText = it
                                    addressError = null
                                },
                                label = { Text(if (isEnglish) "Lab Address (lab://...)" else "Alamat Lab (lab://...)") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lab_browser_address_input")
                            )
                            Button(
                                onClick = {
                                    if (!LabSandboxEngine.isAllowedLabUrl(addressText)) {
                                        addressError = if (isEnglish) {
                                            "Only isolated lab:// URLs are allowed in this offline sandbox."
                                        } else {
                                            "Hanya alamat lab:// terisolasi yang diizinkan di sandbox offline ini."
                                        }
                                    } else {
                                        val resolved = LabSandboxEngine.resolveLabUrl(addressText)
                                        if (resolved == null) {
                                            addressError = if (isEnglish) {
                                                "Target not found. Try lab://campus-library.local or open Terminal → ls."
                                            } else {
                                                "Target tidak ditemukan. Coba lab://campus-library.local atau ketik ls di Terminal."
                                            }
                                        } else {
                                            addressError = null
                                            if (resolved.scenarioId != activeScenarioId) {
                                                onSelectScenario(resolved.scenarioId)
                                            } else {
                                                response = LabSandboxEngine.simulateRequest(
                                                    activeScenarioId, inputPrimary, inputSecondary, isPatched
                                                )
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = AbyssNavy),
                                modifier = Modifier.height(52.dp).testTag("lab_browser_go_btn")
                            ) {
                                Text(if (isEnglish) "Go" else "Buka")
                            }
                        }

                        if (!addressError.isNullOrBlank()) {
                            Text(
                                addressError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = SeverityCritical
                            )
                        }

                        // Quick test input chips
                        if (target.quickInputs.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                target.quickInputs.forEach { sample ->
                                    FilterChip(
                                        selected = inputPrimary == sample,
                                        onClick = {
                                            inputPrimary = sample
                                            response = LabSandboxEngine.simulateRequest(
                                                activeScenarioId, sample, inputSecondary, isPatched
                                            )
                                        },
                                        label = {
                                            Text(
                                                sample.ifBlank { "(empty)" },
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Synthetic request inputs
                        OutlinedTextField(
                            value = inputPrimary,
                            onValueChange = { inputPrimary = it },
                            label = { Text(if (isEnglish) target.inputLabelEn else target.inputLabelId) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().testTag("lab_browser_input_primary")
                        )
                        if (target.secondaryLabelId != null && target.secondaryLabelEn != null) {
                            OutlinedTextField(
                                value = inputSecondary,
                                onValueChange = { inputSecondary = it },
                                label = { Text(if (isEnglish) target.secondaryLabelEn else target.secondaryLabelId) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth().testTag("lab_browser_input_secondary")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val (stFg, stBg) = when {
                                response.statusCode >= 500 -> SeverityCritical to SeverityCriticalBg
                                response.statusCode >= 400 -> SeverityMedium to SeverityMediumBg
                                else -> VerifiedEmerald to EmeraldContainer
                            }
                            StatusPill("HTTP ${response.statusCode} ${response.statusText}", stFg, stBg)
                            Button(
                                onClick = {
                                    response = LabSandboxEngine.simulateRequest(
                                        activeScenarioId, inputPrimary, inputSecondary, isPatched
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberViolet),
                                modifier = Modifier.height(48.dp).testTag("lab_browser_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Send Request" else "Kirim")
                            }
                        }

                        // Result tabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                BrowserResultTab.PREVIEW to (if (isEnglish) "Preview" else "Pratinjau"),
                                BrowserResultTab.HEADERS to "Headers",
                                BrowserResultTab.LOG to (if (isEnglish) "Server Log" else "Log Server"),
                                BrowserResultTab.TRACE to (if (isEnglish) "SQL / Source" else "Trace Kode")
                            ).forEach { (rTab, label) ->
                                FilterChip(
                                    selected = resultTab == rTab,
                                    onClick = { resultTab = rTab },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        val activeCode = when (resultTab) {
                            BrowserResultTab.PREVIEW -> response.preview
                            BrowserResultTab.HEADERS -> response.headers
                            BrowserResultTab.LOG -> response.serverLog
                            BrowserResultTab.TRACE -> response.traceSnippet
                        }
                        CodeBlock(
                            code = activeCode.ifBlank { "(empty)" },
                            label = "${target.method} ${response.url}",
                            accent = if (isPatched) VerifiedEmerald else ElectricBlue
                        )
                        Text(
                            text = if (isEnglish) response.securityNoteEn else response.securityNoteId,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPatched) VerifiedEmerald else TextMuted
                        )
                    }
                }

                LabSandboxTab.TERMINAL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Scrollable dark monospace terminal viewport
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AbyssNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 260.dp)
                                .border(1.dp, BorderNavy, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                terminalHistory.forEach { entry ->
                                    Column {
                                        Text(
                                            text = "learner@hackde-lab:~$ ${entry.command}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = ElectricBlue
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = entry.output,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = if (entry.isError) SeverityCritical else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Quick command chips (48.dp touch targets via M3 FilterChip/OutlinedButton)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("help", "ls", "curl", "headers", "log", "source", "patch", "diff", "clear").forEach { qCmd ->
                                OutlinedButton(
                                    onClick = { runCommand(qCmd) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("lab_term_quick_$qCmd")
                                ) {
                                    Text(
                                        qCmd,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                        }

                        // Command input row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                label = { Text(if (isEnglish) "Command (e.g. open lab://...)" else "Perintah (mis. curl alice'demo)") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lab_terminal_input")
                            )
                            Button(
                                onClick = {
                                    val toRun = commandInput
                                    commandInput = ""
                                    runCommand(toRun)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = AbyssNavy),
                                modifier = Modifier.height(52.dp).testTag("lab_terminal_run_btn")
                            ) {
                                Text(if (isEnglish) "Run" else "Jalankan")
                            }
                        }
                    }
                }
        }
    }
}
