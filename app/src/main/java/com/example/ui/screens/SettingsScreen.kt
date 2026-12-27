package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.ai.AiConnectionState
import com.example.ai.AiDiagnosticsSnapshot
import com.example.ai.GeminiAiEngine
import com.example.data.firebase.probeAppCheckToken
import com.example.data.firebase.readAppCheckDiagnostics
import com.example.data.model.UserSettings
import com.example.engine.CveFeedConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.CveFeedSettingsCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMillis
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityInfo
import com.example.ui.theme.SeverityInfoBg
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald

@Composable
fun SettingsScreen(
    settings: UserSettings,
    diagnostics: AiDiagnosticsSnapshot,
    cveFeedConfig: CveFeedConfig = CveFeedConfig(),
    cveTestBusy: Boolean = false,
    scrollToCveSection: Boolean = false,
    onConsumeScrollToCve: () -> Unit = {},
    userEmail: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onModelChange: (String) -> Unit,
    onAllowSourceAiChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onRateLimitChange: (Long) -> Unit,
    onTestAiConnection: () -> Unit,
    onSaveAndTestCveFeed: (Boolean, Boolean, String) -> Unit = { _, _, _ -> },
    onClearNvdApiKey: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var appCheckDiag by remember { mutableStateOf(readAppCheckDiagnostics(context)) }
    var probingAppCheck by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToCveSection) {
        if (scrollToCveSection) {
            listState.animateScrollToItem(4)
            onConsumeScrollToCve()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.setTitle, subtitle = userEmail.ifBlank { "Google Account" })

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Language Toggle
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.setLanguage, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // AI Model Selection
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = CyberViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.setAiConfig, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(strings.setModelSelect, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GeminiAiEngine.SUPPORTED_MODELS) { modelName ->
                            FilterChip(
                                selected = settings.selectedModel == modelName,
                                onClick = { onModelChange(modelName) },
                                label = { Text(modelName, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("select_model_$modelName")
                            )
                        }
                    }
                }
            }

            // AI Connection Diagnostics (REAL status only — never fake!)
            item {
                val (statusLabel, fg, bg) = when (diagnostics.connectionState) {
                    AiConnectionState.UNTESTED -> Triple(strings.setConnUntested, SeverityInfo, SeverityInfoBg)
                    AiConnectionState.TESTING -> Triple("TESTING...", ElectricBlue, SeverityLowBg)
                    AiConnectionState.CONNECTED -> Triple(strings.setConnConnected, VerifiedEmerald, EmeraldContainer)
                    AiConnectionState.ERROR -> Triple(strings.setConnError, SeverityCritical, SeverityCriticalBg)
                }
                GlassCard(accentBorder = fg.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NetworkCheck, null, tint = fg, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.setDiagnostics, style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(statusLabel, fg, bg)
                    }
                    Spacer(Modifier.height(10.dp))
                    DiagnosticRow(strings.setModelSelect, diagnostics.selectedModel)
                    DiagnosticRow(strings.setLastSuccess, formatMillis(diagnostics.lastSuccessTimestampMs))
                    DiagnosticRow(strings.setRequestsCount, diagnostics.successCount.toString())
                    DiagnosticRow(strings.setFailuresCount, diagnostics.failureCount.toString())
                    DiagnosticRow(strings.setFallbackCount, diagnostics.fallbackCount.toString())
                    DiagnosticRow(strings.setLatency, diagnostics.lastLatencyMs?.let { "${it} ms" } ?: "—")
                    if (!diagnostics.lastErrorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Error: ${diagnostics.lastErrorMessage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SeverityCritical
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onTestAiConnection,
                        enabled = diagnostics.connectionState != AiConnectionState.TESTING,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = AbyssNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_ai_connection_btn")
                    ) {
                        if (diagnostics.connectionState == AiConnectionState.TESTING) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = AbyssNavy, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(strings.setTestConnection)
                    }
                }
            }

            // Firebase App Check Diagnostics (shows debug token ONLY in DEBUG builds)
            item {
                val (acFg, acBg) = when (appCheckDiag.lastProbeStatus) {
                    "VALID" -> VerifiedEmerald to EmeraldContainer
                    "INVALID" -> SeverityCritical to SeverityCriticalBg
                    "PROBING" -> ElectricBlue to SeverityLowBg
                    else -> SeverityInfo to SeverityInfoBg
                }
                GlassCard(accentBorder = acFg.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = acFg, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isId) "Diagnostik App Check" else "App Check Diagnostics",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        StatusPill(appCheckDiag.lastProbeStatus, acFg, acBg)
                    }
                    Spacer(Modifier.height(10.dp))
                    DiagnosticRow(if (isId) "Mode Build" else "Build Mode", appCheckDiag.buildMode)
                    DiagnosticRow("Provider", appCheckDiag.providerName)
                    DiagnosticRow(if (isId) "Sumber Token" else "Token Source", appCheckDiag.tokenSource)
                    if (!appCheckDiag.lastProbeMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            appCheckDiag.lastProbeMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = acFg
                        )
                    }
                    val token = appCheckDiag.debugToken
                    if (!token.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (isId) "Debug Token Perangkat (khusus build DEBUG):" else "Device Debug Token (DEBUG build only):",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = token,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = ElectricBlue
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", token))
                                onShowMessage(
                                    if (isId) "Token debug App Check disalin."
                                    else "App Check debug token copied."
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_appcheck_debug_token_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isId) "Salin Token Debug" else "Copy Debug Token")
                        }
                    } else if (appCheckDiag.buildMode == "DEBUG") {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isId) "Token debug belum dibuat. Ketuk Uji Token App Check di bawah untuk memicu pembuatan token perangkat."
                            else "Debug token not generated yet. Tap Probe App Check Token below to initialize it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    if (appCheckDiag.buildMode == "DEBUG") {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isId) "Catatan: APK debug dari GitHub yang dipasang langsung di HP tidak membawa token AI Studio; daftarkan token debug di atas pada Firebase Console → App Check bila error token tidak valid."
                            else "Note: Sideloaded GitHub debug APKs do not carry AI Studio's launch token; register the debug token above in Firebase Console → App Check if invalid token errors occur.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            probingAppCheck = true
                            appCheckDiag = appCheckDiag.copy(lastProbeStatus = "PROBING")
                            probeAppCheckToken(context) { updated ->
                                appCheckDiag = updated
                                probingAppCheck = false
                            }
                        },
                        enabled = !probingAppCheck,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("probe_appcheck_token_btn")
                    ) {
                        if (probingAppCheck) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (isId) "Uji Token App Check" else "Probe App Check Token")
                    }
                }
            }

            // Manual Live CVE Feed Configuration & Tutorial (Local-only storage)
            item {
                CveFeedSettingsCard(
                    config = cveFeedConfig,
                    testing = cveTestBusy,
                    isId = isId,
                    expandTutorialInitially = scrollToCveSection || !cveFeedConfig.isConnected,
                    onSaveAndTest = onSaveAndTestCveFeed,
                    onClearApiKey = onClearNvdApiKey,
                    onShowMessage = onShowMessage
                )
            }

            // Security & Privacy Controls
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, null, tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.setPrivacySection, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.setAllowSourceAi, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = settings.allowSourceAiUpload, onCheckedChange = onAllowSourceAiChange)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.setNotifications, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = settings.notificationsEnabled, onCheckedChange = onNotificationsChange)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${strings.setRateLimit}: ${settings.rateLimitDelayMs} ms",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Slider(
                        value = settings.rateLimitDelayMs.toFloat(),
                        onValueChange = { onRateLimitChange(it.toLong()) },
                        valueRange = 100f..2000f
                    )
                }
            }

            // Account Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sign_out_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.setSignOut, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_all_data_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, tint = SeverityCritical, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.setDeleteAllData, style = MaterialTheme.typography.bodySmall, color = SeverityCritical)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.setDeleteConfirmTitle) },
            text = { Text(strings.setDeleteConfirmMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityCritical)
                ) {
                    Text(strings.commonConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.commonCancel)
                }
            }
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
