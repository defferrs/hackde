package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.engine.CveFeedClient
import com.example.engine.CveFeedConfig
import com.example.engine.CveFeedStatus
import com.example.ui.theme.AbyssNavy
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
fun CveFeedSettingsCard(
    config: CveFeedConfig,
    testing: Boolean,
    isId: Boolean,
    expandTutorialInitially: Boolean = !config.isConnected,
    onSaveAndTest: (osvEnabled: Boolean, nvdEnabled: Boolean, nvdApiKey: String) -> Unit,
    onClearApiKey: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var osvEnabled by remember { mutableStateOf(config.osvEnabled) }
    var nvdEnabled by remember { mutableStateOf(config.nvdEnabled) }
    var nvdApiKey by remember { mutableStateOf(config.nvdApiKey) }
    var keyVisible by remember { mutableStateOf(false) }

    LaunchedEffect(config.osvEnabled, config.nvdEnabled, config.nvdApiKey) {
        osvEnabled = config.osvEnabled
        nvdEnabled = config.nvdEnabled
        nvdApiKey = config.nvdApiKey
    }

    val effectiveStatus = if (testing) CveFeedStatus.TESTING else config.lastStatus
    val (statusLabel, fg, bg) = when (effectiveStatus) {
        CveFeedStatus.CONNECTED -> Triple(
            if (isId) "TERHUBUNG" else "CONNECTED",
            VerifiedEmerald,
            EmeraldContainer
        )
        CveFeedStatus.TESTING -> Triple(
            if (isId) "MENGUJI..." else "TESTING...",
            ElectricBlue,
            SeverityLowBg
        )
        CveFeedStatus.ERROR -> Triple(
            "ERROR",
            SeverityCritical,
            SeverityCriticalBg
        )
        CveFeedStatus.DISABLED -> Triple(
            if (isId) "NONAKTIF" else "DISABLED",
            SeverityMedium,
            SeverityMediumBg
        )
    }

    fun openOfficialUrl(url: String) {
        if (!CveFeedClient.isSafeHttpsReference(url)) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            onShowMessage(
                if (isId) "Tidak dapat membuka browser untuk tautan resmi."
                else "Unable to open browser for official link."
            )
        }
    }

    GlassCard(accentBorder = fg.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Public, null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isId) "Feed CVE Real-Time" else "Live CVE Feed",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            StatusPill(statusLabel, fg, bg)
        }

        Spacer(Modifier.height(6.dp))
        Text(
            if (isId) "Hubungkan modul Audit Dependensi ke database advisori resmi (OSV.dev & NVD NIST). Konfigurasi disimpan lokal di perangkat saja."
            else "Connect Dependency Audit to official advisory databases (OSV.dev & NVD NIST). Configuration stays strictly local on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )

        Spacer(Modifier.height(10.dp))
        CveDiagRow(
            label = if (isId) "Sumber Aktif" else "Active Feeds",
            value = config.activeProviderLabel().ifBlank { "—" }
        )
        CveDiagRow(
            label = if (isId) "Uji Terakhir" else "Last Checked",
            value = formatMillis(config.lastCheckedMs)
        )
        CveDiagRow(
            label = if (isId) "Latensi" else "Latency",
            value = config.lastLatencyMs?.let { "${it} ms" } ?: "—"
        )
        if (config.lastMessage.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                config.lastMessage,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("OSV.dev (API v1)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (isId) "Gratis, tanpa API key • Maven, npm, PyPI"
                    else "Free, no API key • Maven, npm, PyPI",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Switch(
                checked = osvEnabled,
                onCheckedChange = { osvEnabled = it },
                modifier = Modifier.testTag("cve_osv_switch")
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("NVD NIST (API 2.0)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (isId) "API key opsional • 5 req/30d (tanpa key) / 50 req/30d"
                    else "Optional API key • 5 req/30s (anon) / 50 req/30s",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Switch(
                checked = nvdEnabled,
                onCheckedChange = { nvdEnabled = it },
                modifier = Modifier.testTag("cve_nvd_switch")
            )
        }

        if (nvdEnabled || nvdApiKey.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = nvdApiKey,
                onValueChange = { nvdApiKey = it },
                label = {
                    Text(if (isId) "NVD API Key (Opsional)" else "NVD API Key (Optional)")
                },
                placeholder = {
                    Text(
                        if (isId) "Tempel kunci UUID dari NIST" else "Paste UUID key from NIST",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                singleLine = true,
                visualTransformation = if (keyVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { keyVisible = !keyVisible },
                        modifier = Modifier.testTag("cve_toggle_key_visibility_btn")
                    ) {
                        Icon(
                            imageVector = if (keyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (keyVisible) "Hide API key" else "Show API key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cve_nvd_key_input")
            )
            if (nvdApiKey.isNotBlank() || config.nvdApiKey.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        nvdApiKey = ""
                        onClearApiKey()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cve_clear_key_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isId) "Hapus Kunci Lokal" else "Clear Local Key",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onSaveAndTest(osvEnabled, nvdEnabled, nvdApiKey) },
            enabled = !testing,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = AbyssNavy
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cve_save_test_btn")
        ) {
            if (testing) {
                CircularProgressIndicator(Modifier.size(16.dp), color = AbyssNavy, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                if (isId) "Simpan & Uji Koneksi" else "Save & Test Connection"
            )
        }

        Spacer(Modifier.height(12.dp))
        ExpandableSectionCard(
            title = if (isId) "Tutorial Cara Menghubungkan" else "Connection Tutorial",
            subtitle = if (isId) "Langkah cepat OSV.dev & NVD NIST" else "Quick steps for OSV.dev & NVD NIST",
            initiallyExpanded = expandTutorialInitially,
            accent = ElectricBlue,
            icon = Icons.AutoMirrored.Rounded.MenuBook
        ) {
            val steps = if (isId) listOf(
                "1. Cara tercepat (OSV.dev gratis): Aktifkan sakelar OSV.dev di atas, lalu tekan Simpan & Uji Koneksi. Tidak perlu daftar akun atau API key.",
                "2. Tambah NVD NIST (opsional): Aktifkan sakelar NVD NIST. Tanpa API key tetap bisa digunakan (batas 5 permintaan per 30 detik).",
                "3. Dapatkan API key NVD gratis: Buka nvd.nist.gov/developers/request-an-api-key, isi email Anda, lalu konfirmasi tautan aktivasi di email untuk menerima kunci UUID.",
                "4. Tempel kunci NVD ke kolom di atas (opsional, meningkatkan batas ke 50 permintaan per 30 detik), lalu tekan Simpan & Uji Koneksi.",
                "5. Setelah status berubah TERHUBUNG, buka menu Analisis Kode & Remediasi, tempel atau impor file build.gradle(.kts), package.json, atau requirements.txt, lalu tekan Cek Feed CVE.",
                "Catatan keamanan: API key hanya disimpan lokal di perangkat ini, tidak pernah disinkronkan ke cloud, dan tidak ditulis ke log."
            ) else listOf(
                "1. Fastest setup (free OSV.dev): Toggle OSV.dev ON above and tap Save & Test Connection. No account or API key required.",
                "2. Add NVD NIST (optional): Toggle NVD NIST ON. Works anonymously with a 5 requests per 30s limit.",
                "3. Request a free NVD API key: Visit nvd.nist.gov/developers/request-an-api-key, enter your email, and activate the link sent to you to receive your UUID key.",
                "4. Paste your NVD key above (optional, raises limit to 50 requests per 30s), then tap Save & Test Connection.",
                "5. Once status shows CONNECTED, open Code Analysis & Remediation, paste or import build.gradle(.kts), package.json, or requirements.txt, and tap Check CVE Feed.",
                "Security note: Your API key is stored strictly locally on this device, never synced to cloud, and never written to logs."
            )
            steps.forEach { line ->
                Text(
                    line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openOfficialUrl(CveFeedClient.OSV_DOCS_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cve_open_osv_docs_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OSV.dev", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { openOfficialUrl(CveFeedClient.NVD_API_KEY_REQUEST_URL) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cve_open_nvd_key_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isId) "Minta Key NVD" else "Get NVD Key",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun CveDiagRow(label: String, value: String) {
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
