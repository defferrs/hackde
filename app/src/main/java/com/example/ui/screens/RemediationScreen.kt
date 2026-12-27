package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.RemediationMode
import com.example.data.model.RemediationRecord
import com.example.data.model.RemediationStatus
import com.example.engine.CveFeedClient
import com.example.engine.CveFeedConfig
import com.example.engine.CveLookupResult
import com.example.engine.StaticAnalysisMatch
import com.example.localization.LocalAppStrings
import com.example.ui.components.CodeBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpandableSectionCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@Composable
fun RemediationScreen(
    staticMatches: List<StaticAnalysisMatch>,
    remediations: List<RemediationRecord>,
    aiBusy: Boolean,
    defaultConsent: Boolean,
    cveFeedConfig: CveFeedConfig = CveFeedConfig(),
    cveLookupBusy: Boolean = false,
    cveLookupResult: CveLookupResult? = null,
    onRunLocalStatic: (String, String) -> Unit,
    onRunCveLookup: (String, String) -> Unit = { _, _ -> },
    onOpenCveSettings: () -> Unit = {},
    onGenerateAiRemediation: (String, String, String, RemediationMode, Boolean) -> Unit,
    onUpdateStatus: (RemediationRecord, RemediationStatus) -> Unit,
    onLearnInLab: (cweId: String, category: String, title: String) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var filePath by remember { mutableStateOf("AppConfig.kt") }
    var language by remember { mutableStateOf("Kotlin") }
    var codeInput by remember { mutableStateOf("") }
    var consent by remember(defaultConsent) { mutableStateOf(defaultConsent) }
    var remMode by remember { mutableStateOf(RemediationMode.AUTO_AI) }

    val languages = listOf("Kotlin", "Java", "JavaScript", "TypeScript", "Python", "PHP", "Go", "C#", "C/C++", "XML/Gradle")

    // Zero-permission Storage Access Framework picker
    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    codeInput = reader.readText().take(20000)
                }
                filePath = uri.lastPathSegment?.substringAfterLast("/") ?: "imported_file"
            } catch (_: Exception) {
                // Ignored cleanly
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.remTitle, subtitle = strings.remSubtitle)

        TabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(strings.remTabAnalyzer) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text("${strings.remTabPatches} (${remediations.size})") }
            )
        }

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.remLanguageLabel, style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { openFileLauncher.launch(arrayOf("text/*", "application/json", "application/xml")) },
                                modifier = Modifier.testTag("import_code_file_btn")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.remImportFile)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(languages) { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { language = lang },
                                    label = { Text(lang) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = filePath,
                            onValueChange = { filePath = it },
                            label = { Text(strings.remFilePathLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            placeholder = { Text(strings.remPasteCodeHint, style = MaterialTheme.typography.bodySmall) },
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("source_code_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = remMode == RemediationMode.AUTO_AI,
                                onClick = { remMode = RemediationMode.AUTO_AI },
                                label = { Text("Mode A: Patch") }
                            )
                            FilterChip(
                                selected = remMode == RemediationMode.MANUAL,
                                onClick = { remMode = RemediationMode.MANUAL },
                                label = { Text("Mode B: Manual") }
                            )
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Checkbox(
                                checked = consent,
                                onCheckedChange = { consent = it },
                                modifier = Modifier.testTag("source_ai_consent_checkbox")
                            )
                            Text(
                                strings.remConsentLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRunLocalStatic(codeInput, filePath) },
                                enabled = codeInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = AbyssNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("run_static_analysis_btn")
                            ) {
                                Icon(Icons.Rounded.Code, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.remRunStaticBtn, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    onGenerateAiRemediation(codeInput, filePath, language, remMode, consent)
                                    tabIndex = 1
                                },
                                enabled = codeInput.isNotBlank() && !aiBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberViolet,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_ai_patch_btn")
                            ) {
                                if (aiBusy) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.remAskAiPatchBtn, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onRunCveLookup(codeInput, filePath) },
                                enabled = codeInput.isNotBlank() && !cveLookupBusy && cveFeedConfig.hasAnyEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("run_cve_lookup_btn")
                            ) {
                                if (cveLookupBusy) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isId) "Cek Feed CVE" else "Check CVE Feed",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenCveSettings,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rem_open_cve_settings_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (cveFeedConfig.isConnected) {
                                        if (isId) "Feed Aktif" else "Feed On"
                                    } else {
                                        if (isId) "Atur CVE" else "Setup CVE"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (!cveFeedConfig.hasAnyEnabled) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (isId) "Tip: Ketuk Atur CVE untuk menghubungkan OSV.dev gratis atau NVD NIST sebelum memeriksa manifest (build.gradle, package.json, requirements.txt)."
                                else "Tip: Tap Setup CVE to connect free OSV.dev or NVD NIST before checking manifests (build.gradle, package.json, requirements.txt).",
                                style = MaterialTheme.typography.labelSmall,
                                color = SeverityMedium
                            )
                        }
                    }
                }

                // Live CVE Lookup Results
                if (cveLookupResult != null) {
                    item {
                        GlassCard(
                            accentBorder = if (cveLookupResult.matches.isNotEmpty()) {
                                SeverityMedium.copy(alpha = 0.5f)
                            } else {
                                VerifiedEmerald.copy(alpha = 0.45f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isId) "Hasil Feed CVE Resmi" else "Official CVE Feed Results",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                StatusPill(
                                    text = "${cveLookupResult.matches.size} advisori",
                                    fg = if (cveLookupResult.matches.isNotEmpty()) SeverityMedium else VerifiedEmerald,
                                    bg = if (cveLookupResult.matches.isNotEmpty()) SeverityMediumBg else EmeraldContainer
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (isId) "Terdeteksi ${cveLookupResult.parsedCount} dependensi terpin • Diperiksa ${cveLookupResult.queriedCount} dependensi."
                                else "Detected ${cveLookupResult.parsedCount} pinned dependencies • Checked ${cveLookupResult.queriedCount}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            cveLookupResult.warnings.forEach { warn ->
                                Spacer(Modifier.height(4.dp))
                                Text(warn, style = MaterialTheme.typography.labelSmall, color = SeverityMedium)
                            }
                        }
                    }
                    items(cveLookupResult.matches) { adv ->
                        GlassCard(accentBorder = ElectricBlue.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    adv.cveAlias.ifBlank { adv.advisoryId },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ElectricBlue
                                )
                                StatusPill(adv.severity, SeverityMedium, SeverityMediumBg)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${adv.source} • ${adv.advisoryId} • ${adv.packageLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            if (adv.summary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(adv.summary, style = MaterialTheme.typography.bodySmall)
                            }
                            if (CveFeedClient.isSafeHttpsReference(adv.referenceUrl)) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adv.referenceUrl)))
                                        } catch (_: Exception) {
                                            // No browser available
                                        }
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isId) "Lihat Advisori Resmi" else "View Official Advisory",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }

                // Static Analysis Results
                items(staticMatches) { match ->
                    GlassCard(accentBorder = SeverityMedium.copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SeverityBadge(match.severity)
                            Text(
                                "Line ${match.lineNumber} • ${match.cweId} • ${match.confidence}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(match.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        CodeBlock(match.matchedSnippet, accent = SeverityMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(match.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(match.remediation, style = MaterialTheme.typography.bodySmall, color = VerifiedEmerald)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onLearnInLab(match.cweId, "SOURCE_CODE_SECURITY", match.title) },
                            modifier = Modifier.height(48.dp).testTag("rem_learn_in_lab_btn")
                        ) {
                            Icon(Icons.Rounded.Science, null, tint = CyberViolet, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.labLearnLink)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (remediations.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Build,
                            message = strings.remEmpty
                        )
                    }
                } else {
                    items(remediations, key = { it.id }) { rec ->
                        ExpandableSectionCard(
                            title = rec.title,
                            subtitle = "${rec.filePath} • ${rec.language} • ${rec.mode}",
                            accent = VioletGlow,
                            icon = Icons.Rounded.Build
                        ) {
                            val (fg, bg) = when (rec.statusEnum()) {
                                RemediationStatus.VERIFIED, RemediationStatus.APPLIED -> VerifiedEmerald to EmeraldContainer
                                RemediationStatus.APPROVED -> ElectricBlue to SeverityLowBg
                                RemediationStatus.ROLLED_BACK -> SeverityMedium to SeverityMediumBg
                                RemediationStatus.PROPOSED -> VioletGlow to VioletContainer
                            }
                            StatusPill(rec.status, fg, bg)
                            Spacer(Modifier.height(8.dp))
                            Text(rec.explanation, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            CodeBlock(rec.originalCode.take(1500), label = strings.remOriginalCode, accent = SeverityCritical)
                            if (rec.proposedCode.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                CodeBlock(rec.proposedCode.take(1500), label = strings.remProposedCode, accent = VerifiedEmerald)
                            }
                            if (rec.sideEffects.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text("${strings.remSideEffects}: ${rec.sideEffects}", style = MaterialTheme.typography.bodySmall, color = SeverityMedium)
                            }
                            if (rec.verificationProcedure.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("${strings.remVerifySteps}: ${rec.verificationProcedure}", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    OutlinedButton(onClick = { onUpdateStatus(rec, RemediationStatus.APPROVED) }) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.remApproveBtn)
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = { onUpdateStatus(rec, RemediationStatus.APPLIED) }) {
                                        Text(strings.remApplyBtn)
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = { onUpdateStatus(rec, RemediationStatus.ROLLED_BACK) }) {
                                        Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.remRollbackBtn)
                                    }
                                }
                                item {
                                    Button(onClick = { onUpdateStatus(rec, RemediationStatus.VERIFIED) }) {
                                        Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.remMarkVerifiedBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
