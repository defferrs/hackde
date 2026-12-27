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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AuthorizedTarget
import com.example.data.model.TargetType
import com.example.engine.CrawlMode
import com.example.engine.SecurityModuleCatalog
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveCrawlStatusCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.SeverityLowBg
import com.example.ui.theme.SeverityMedium
import com.example.ui.theme.SeverityMediumBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.LiveCrawlState

@Composable
fun TargetsScreen(
    targets: List<AuthorizedTarget>,
    liveCrawl: LiveCrawlState = LiveCrawlState(),
    onSaveTarget: (AuthorizedTarget, () -> Unit) -> Unit,
    onDeleteTarget: (AuthorizedTarget) -> Unit,
    onStartCrawl: (AuthorizedTarget, CrawlMode) -> Unit = { _, _ -> },
    onCancelCrawl: () -> Unit = {},
    onOpenTargetFindings: (String) -> Unit = {},
    onDismissCrawlSummary: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isId = strings.languageCode == "id"
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCrawlMode by remember { mutableStateOf(CrawlMode.DEEP_ACTIVE) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricBlue,
                contentColor = AbyssNavy,
                modifier = Modifier.testTag("add_target_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.targetAddBtn)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScreenHeader(title = strings.targetsTitle, subtitle = strings.targetsSubtitle)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (liveCrawl.running || liveCrawl.statusText.isNotBlank()) {
                    item(key = "live_crawl_card") {
                        LiveCrawlStatusCard(
                            state = liveCrawl,
                            isId = isId,
                            onCancel = onCancelCrawl,
                            onOpenFindings = {
                                liveCrawl.targetId?.let { onOpenTargetFindings(it) }
                            },
                            onDismiss = onDismissCrawlSummary
                        )
                    }
                }
                if (targets.isNotEmpty()) {
                    item(key = "crawl_mode_selector") {
                        GlassCard {
                            Text(
                                if (isId) "Mode Crawling & Pengujian" else "Crawl & Testing Mode",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedCrawlMode == CrawlMode.FAST_PASSIVE,
                                    onClick = { selectedCrawlMode = CrawlMode.FAST_PASSIVE },
                                    label = {
                                        Text(if (isId) "Cepat (Pasif)" else "Fast (Passive)")
                                    },
                                    modifier = Modifier.testTag("crawl_mode_fast_chip")
                                )
                                FilterChip(
                                    selected = selectedCrawlMode == CrawlMode.DEEP_ACTIVE,
                                    onClick = { selectedCrawlMode = CrawlMode.DEEP_ACTIVE },
                                    label = {
                                        Text(if (isId) "Mendalam (Aktif Aman)" else "Deep (Active Safe)")
                                    },
                                    modifier = Modifier.testTag("crawl_mode_deep_chip")
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (selectedCrawlMode == CrawlMode.DEEP_ACTIVE) {
                                    if (isId) "Menjalankan header, cookie, HTML pasif + CORS origin acak, OPTIONS, kanari aman, higienitas API, & metadata publik (robots/security.txt/sitemap/crossdomain). Tetap non-destruktif."
                                    else "Runs passive header/cookie/HTML checks plus CORS origin probe, OPTIONS, inert canary, API hygiene, and public metadata checks (robots/security.txt/sitemap/crossdomain). Strictly non-destructive."
                                } else {
                                    if (isId) "Pemeriksaan cepat baca-saja (header keamanan, cookie, banner/CORS, form CSRF, mixed content, & error verbose)."
                                    else "Fast read-only check (security headers, cookies, banners/CORS, CSRF forms, mixed content, & verbose errors)."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
                if (targets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Language,
                            message = strings.targetEmpty,
                            action = {
                                Button(onClick = { showAddDialog = true }) {
                                    Text(strings.targetAddBtn)
                                }
                            }
                        )
                    }
                } else {
                    items(targets, key = { it.id }) { target ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(target.name, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        target.urlOrScope,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricBlue
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteTarget(target) },
                                    modifier = Modifier.testTag("delete_target_${target.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = strings.targetDelete,
                                        tint = TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(target.targetType, ElectricBlue, SeverityLowBg)
                                if (target.authorizationConfirmed) {
                                    StatusPill("AUTHORIZED", VerifiedEmerald, EmeraldContainer)
                                }
                                if (target.allowPrivateAddresses) {
                                    StatusPill("PRIVATE LAB", SeverityMedium, SeverityMediumBg)
                                }
                            }
                            if (target.boundaries.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${strings.targetBoundaries}: ${target.boundaries}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            if (target.excludedPaths.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${strings.targetExcluded}: ${target.excludedPaths}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            val isCrawlable = target.authorizationConfirmed && target.targetType in setOf(
                                TargetType.WEBSITE.name,
                                TargetType.WEB_APP.name,
                                TargetType.API.name
                            )
                            if (isCrawlable) {
                                Spacer(Modifier.height(10.dp))
                                val isThisTargetCrawling = liveCrawl.running && liveCrawl.targetId == target.id
                                OutlinedButton(
                                    onClick = { onStartCrawl(target, selectedCrawlMode) },
                                    enabled = !liveCrawl.running,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("start_crawl_${target.id}")
                                ) {
                                    Icon(Icons.Rounded.Radar, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when {
                                            isThisTargetCrawling -> if (isId) "Sedang Crawling..." else "Crawling..."
                                            selectedCrawlMode == CrawlMode.DEEP_ACTIVE ->
                                                if (isId) "Mulai Crawl Mendalam (maks 20 URL)" else "Start Deep Crawl (max 20 URLs)"
                                            else ->
                                                if (isId) "Mulai Crawl Cepat (maks 20 URL)" else "Start Fast Crawl (max 20 URLs)"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var urlOrScope by remember { mutableStateOf("https://") }
        var type by remember { mutableStateOf(TargetType.WEBSITE) }
        var boundaries by remember { mutableStateOf("") }
        var excluded by remember { mutableStateOf("") }
        var authConfirmed by remember { mutableStateOf(false) }
        var allowPrivate by remember { mutableStateOf(false) }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.targetAddBtn) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.targetName) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_name_input")
                    )
                    Text(strings.targetType, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TargetType.entries) { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.name) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = urlOrScope,
                        onValueChange = { urlOrScope = it },
                        label = { Text(strings.targetUrlOrScope) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_url_input")
                    )
                    OutlinedTextField(
                        value = boundaries,
                        onValueChange = { boundaries = it },
                        label = { Text(strings.targetBoundaries) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = excluded,
                        onValueChange = { excluded = it },
                        label = { Text(strings.targetExcluded) },
                        placeholder = { Text("/admin, /logout") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = allowPrivate,
                            onCheckedChange = { allowPrivate = it }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.targetAllowPrivate, style = MaterialTheme.typography.bodySmall)
                    }
                    if (allowPrivate) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Warning, null, tint = SeverityMedium, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.targetPrivateWarning, style = MaterialTheme.typography.bodySmall, color = SeverityMedium)
                        }
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(
                            checked = authConfirmed,
                            onCheckedChange = {
                                authConfirmed = it
                                if (it) validationError = null
                            },
                            modifier = Modifier.testTag("target_auth_checkbox")
                        )
                        Text(
                            strings.targetAuthCheckbox,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (validationError != null) {
                        Text(
                            validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            !authConfirmed -> validationError = strings.targetAuthRequiredError
                            name.isBlank() || urlOrScope.isBlank() -> validationError = "Name and URL/Scope are required."
                            else -> {
                                onSaveTarget(
                                    AuthorizedTarget(
                                        name = name.trim(),
                                        targetType = type.name,
                                        urlOrScope = urlOrScope.trim(),
                                        boundaries = boundaries.trim(),
                                        excludedPaths = excluded.trim(),
                                        permittedMethods = SecurityModuleCatalog.defaultAutonomousModules(),
                                        authorizationConfirmed = true,
                                        allowPrivateAddresses = allowPrivate
                                    )
                                ) { showAddDialog = false }
                            }
                        }
                    },
                    modifier = Modifier.testTag("target_save_btn")
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.targetSave)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(strings.commonCancel)
                }
            }
        )
    }
}
