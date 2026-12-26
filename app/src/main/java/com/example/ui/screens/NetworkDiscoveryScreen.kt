package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ModuleSupportStatus
import com.example.engine.LocalNetworkInterfaceInfo
import com.example.engine.NetworkDiscoveryEngine
import com.example.engine.NetworkScopeValidationResult
import com.example.engine.ScopeValidator
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityCritical
import com.example.ui.theme.SeverityCriticalBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.LiveNetworkDiscoveryState

@Composable
fun NetworkDiscoveryScreen(
    interfaces: List<LocalNetworkInterfaceInfo>,
    liveDiscovery: LiveNetworkDiscoveryState,
    onRefreshInterfaces: () -> Unit,
    onStartDiscovery: (scopeInput: String, useFullServices: Boolean) -> Unit,
    onCancelDiscovery: () -> Unit,
    onOpenFindings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    var scopeInput by remember {
        mutableStateOf(
            interfaces.firstOrNull { it.isPrivate }?.suggestedSubnet ?: "127.0.0.1"
        )
    }
    var useFullServices by remember { mutableStateOf(false) }
    var authorizedConfirmed by remember { mutableStateOf(false) }

    val validation = remember(scopeInput) {
        ScopeValidator.validateNetworkScope(scopeInput)
    }
    val portsList = if (useFullServices) NetworkDiscoveryEngine.SERVICE_PORTS else NetworkDiscoveryEngine.ESSENTIAL_PORTS

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = strings.netTitle,
            subtitle = strings.netSubtitle
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Local interfaces card
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Router, null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.netLocalInterfaces, style = MaterialTheme.typography.titleMedium)
                        }
                        IconButton(
                            onClick = onRefreshInterfaces,
                            modifier = Modifier.testTag("refresh_interfaces_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = strings.commonRefresh, tint = ElectricBlue)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (interfaces.isEmpty()) {
                        Text(strings.netNoInterfaces, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            interfaces.forEach { info ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${info.interfaceName} • ${info.ipv4Address}/${info.prefixLength}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            if (info.isPrivate) "RFC1918 • ${info.suggestedSubnet}" else "Public/Non-Private",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (info.isPrivate) VerifiedEmerald else SeverityMedium
                                        )
                                    }
                                    if (info.isPrivate) {
                                        OutlinedButton(
                                            onClick = { scopeInput = info.suggestedSubnet },
                                            modifier = Modifier.testTag("use_subnet_${info.interfaceName}")
                                        ) {
                                            Text(strings.netUseSubnet, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Scope & Port Profile Configuration
            item {
                GlassCard {
                    OutlinedTextField(
                        value = scopeInput,
                        onValueChange = { scopeInput = it },
                        label = { Text(strings.netScopeLabel) },
                        placeholder = { Text(strings.netScopePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("network_scope_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    when (validation) {
                        is NetworkScopeValidationResult.Valid -> {
                            StatusPill(
                                text = "✓ ${validation.subnetLabel}",
                                fg = VerifiedEmerald,
                                bg = EmeraldContainer
                            )
                        }

                        is NetworkScopeValidationResult.Blocked -> {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Warning, null, tint = SeverityCritical, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isId) validation.reasonId else validation.reasonEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SeverityCritical
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(strings.netPortProfile, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useFullServices,
                            onClick = { useFullServices = false },
                            label = { Text(strings.netProfileEssential) },
                            modifier = Modifier.testTag("net_profile_essential")
                        )
                        FilterChip(
                            selected = useFullServices,
                            onClick = { useFullServices = true },
                            label = { Text(strings.netProfileServices) },
                            modifier = Modifier.testTag("net_profile_services")
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${strings.netPlannedChecks}: TCP ${portsList.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = authorizedConfirmed,
                            onCheckedChange = { authorizedConfirmed = it },
                            modifier = Modifier.testTag("net_auth_checkbox")
                        )
                        Text(
                            strings.netAuthConfirm,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Shield, null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.netSafetyNote, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }

                    Spacer(Modifier.height(12.dp))
                    if (liveDiscovery.running) {
                        OutlinedButton(
                            onClick = onCancelDiscovery,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("stop_discovery_btn")
                        ) {
                            Icon(Icons.Rounded.Cancel, null, tint = SeverityCritical)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.netStopBtn, color = SeverityCritical)
                        }
                    } else {
                        Button(
                            onClick = { onStartDiscovery(scopeInput, useFullServices) },
                            enabled = authorizedConfirmed && validation is NetworkScopeValidationResult.Valid,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = AbyssNavy
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_discovery_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.netStartBtn)
                        }
                    }
                }
            }

            // Live Status & Progress Card
            if (liveDiscovery.running || liveDiscovery.executionState != ModuleSupportStatus.READY) {
                item {
                    val (statusLabel, fg, bg) = when (liveDiscovery.executionState) {
                        ModuleSupportStatus.RUNNING -> Triple(strings.statusRunning, ElectricBlue, BorderNavy)
                        ModuleSupportStatus.COMPLETED -> Triple(strings.statusCompleted, VerifiedEmerald, EmeraldContainer)
                        ModuleSupportStatus.PARTIAL -> Triple(strings.statusPartial, SeverityMedium, SeverityMediumBg)
                        ModuleSupportStatus.FAILED -> Triple(strings.statusFailed, SeverityCritical, SeverityCriticalBg)
                        ModuleSupportStatus.UNSUPPORTED -> Triple(strings.statusUnsupported, TextMuted, BorderNavy)
                        ModuleSupportStatus.READY -> Triple(strings.statusReady, VerifiedEmerald, EmeraldContainer)
                    }
                    GlassCard(accentBorder = fg.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(statusLabel, fg, bg)
                            Text("${liveDiscovery.elapsedMs / 1000.0}s", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        val progress = if (liveDiscovery.totalHosts > 0) {
                            liveDiscovery.scannedHosts.toFloat() / liveDiscovery.totalHosts.toFloat()
                        } else if (liveDiscovery.running) 0.1f else 1f
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = fg,
                            trackColor = BorderNavy
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${liveDiscovery.stage} • ${strings.assessFindingsFound}: ${liveDiscovery.findingsCount} • ${strings.assessErrors}: ${liveDiscovery.errorCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (liveDiscovery.limitations.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(liveDiscovery.limitations, style = MaterialTheme.typography.labelSmall, color = SeverityMedium)
                        }
                        if (!liveDiscovery.running && liveDiscovery.findingsCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = onOpenFindings) {
                                Text(strings.navFindings)
                            }
                        }
                    }
                }
            }

            // Discovered hosts list
            item {
                Text(strings.netDiscoveredHosts, style = MaterialTheme.typography.titleMedium)
            }
            if (liveDiscovery.discoveredHosts.isEmpty()) {
                item {
                    EmptyStateCard(icon = Icons.Rounded.Lan, message = strings.netNoHostsYet)
                }
            } else {
                items(liveDiscovery.discoveredHosts, key = { it.ipAddress }) { host ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(host.ipAddress, style = MaterialTheme.typography.titleMedium)
                                if (host.hostname.isNotBlank()) {
                                    Text(host.hostname, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                            StatusPill("${host.openServices.size} open", VerifiedEmerald, EmeraldContainer)
                        }
                        if (host.openServices.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                host.openServices.forEach { svc ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "TCP/${svc.port} • ${svc.serviceName} (${svc.latencyMs}ms)",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        SeverityBadge(svc.riskLevel)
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
