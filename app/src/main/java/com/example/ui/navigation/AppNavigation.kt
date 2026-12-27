package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiAiEngine
import com.example.data.firebase.SecurityRepository
import com.example.data.model.AppPreferences
import com.example.engine.SecurityTestingEngine
import com.example.lab.data.LabRepository
import com.example.lab.ui.SecurityLabScreen
import com.example.lab.viewmodel.SecurityLabViewModel
import com.example.localization.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EvidencePocScreen
import com.example.ui.screens.NetworkDiscoveryScreen
import com.example.ui.screens.NewAssessmentScreen
import com.example.ui.screens.RemediationScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.VulnerabilitiesScreen
import com.example.ui.screens.findingTargetGroupKey
import com.example.ui.screens.findingsForSameTarget
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.EthicalSecurityViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppScreenRoute(val icon: ImageVector) {
    DASHBOARD(Icons.Rounded.Dashboard),
    NEW_ASSESSMENT(Icons.Rounded.Radar),
    NETWORK_DISCOVERY(Icons.Rounded.Lan),
    TARGETS(Icons.Rounded.Language),
    VULNERABILITIES(Icons.Rounded.BugReport),
    EVIDENCE_POC(Icons.Rounded.FactCheck),
    AI_ASSISTANT(Icons.Rounded.AutoAwesome),
    REMEDIATION(Icons.Rounded.Build),
    REPORTS(Icons.Rounded.Description),
    HISTORY(Icons.Rounded.History),
    SETTINGS(Icons.Rounded.Settings),
    SECURITY_LAB(Icons.Rounded.Science),
    MORE_HUB(Icons.Rounded.Menu)
}

@Composable
fun MainAppShell(
    currentUserId: String,
    preferences: AppPreferences,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current

    val sharedAiEngine = remember { GeminiAiEngine() }

    val vm: EthicalSecurityViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                EthicalSecurityViewModel(
                    appContext = app,
                    repository = SecurityRepository(app),
                    preferences = preferences,
                    testingEngine = SecurityTestingEngine(),
                    aiEngine = sharedAiEngine,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val settings by vm.settings.collectAsStateWithLifecycle()

    val labVm: SecurityLabViewModel = viewModel(
        key = "lab_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                SecurityLabViewModel(
                    repository = LabRepository(app),
                    aiEngine = sharedAiEngine,
                    currentUserId = currentUserId,
                    selectedModelProvider = { vm.settings.value.selectedModel },
                    languageCodeProvider = { vm.settings.value.language.code }
                )
            }
        }
    )
    val targets by vm.targets.collectAsStateWithLifecycle()
    val assessments by vm.assessments.collectAsStateWithLifecycle()
    val findings by vm.findings.collectAsStateWithLifecycle()
    val remediations by vm.remediations.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val diagnostics by vm.aiDiagnostics.collectAsStateWithLifecycle()
    val liveScan by vm.liveScan.collectAsStateWithLifecycle()
    val networkInterfaces by vm.networkInterfaces.collectAsStateWithLifecycle()
    val liveDiscovery by vm.liveDiscovery.collectAsStateWithLifecycle()
    val liveCrawl by vm.liveCrawl.collectAsStateWithLifecycle()
    val selectedFindingId by vm.selectedFindingId.collectAsStateWithLifecycle()
    val aiStreaming by vm.aiStreamingText.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val staticMatches by vm.staticMatches.collectAsStateWithLifecycle()
    val cveFeedConfig by vm.cveFeedConfig.collectAsStateWithLifecycle()
    val cveTestBusy by vm.cveTestBusy.collectAsStateWithLifecycle()
    val cveLookupBusy by vm.cveLookupBusy.collectAsStateWithLifecycle()
    val cveLookupResult by vm.cveLookupResult.collectAsStateWithLifecycle()
    val plannedDraft by vm.plannedAssessmentDraft.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf(AppScreenRoute.DASHBOARD) }
    var selectedFindingsTargetKey by remember { mutableStateOf<String?>(null) }
    var scrollToCveSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    if (currentRoute != AppScreenRoute.DASHBOARD) {
        BackHandler {
            currentRoute = when {
                currentRoute == AppScreenRoute.EVIDENCE_POC -> AppScreenRoute.VULNERABILITIES
                currentRoute == AppScreenRoute.VULNERABILITIES && selectedFindingsTargetKey != null -> {
                    selectedFindingsTargetKey = null
                    AppScreenRoute.VULNERABILITIES
                }
                else -> AppScreenRoute.DASHBOARD
            }
        }
    }

    val primaryTabs = listOf(
        AppScreenRoute.DASHBOARD to strings.navDashboard,
        AppScreenRoute.NEW_ASSESSMENT to strings.navAssess,
        AppScreenRoute.VULNERABILITIES to strings.navFindings,
        AppScreenRoute.AI_ASSISTANT to strings.navAi,
        AppScreenRoute.MORE_HUB to strings.navMore
    )

    val secondaryRoutes = listOf(
        Triple(AppScreenRoute.SECURITY_LAB, strings.navSecurityLab, strings.labSubtitle),
        Triple(AppScreenRoute.NETWORK_DISCOVERY, strings.navNetworkDiscovery, strings.netSubtitle),
        Triple(AppScreenRoute.TARGETS, strings.navTargets, strings.targetsSubtitle),
        Triple(AppScreenRoute.EVIDENCE_POC, strings.navEvidence, strings.evidenceSelectPrompt),
        Triple(AppScreenRoute.REMEDIATION, strings.navRemediation, strings.remSubtitle),
        Triple(AppScreenRoute.REPORTS, strings.navReports, strings.repSubtitle),
        Triple(AppScreenRoute.HISTORY, strings.navHistory, strings.histSubtitle),
        Triple(AppScreenRoute.SETTINGS, strings.navSettings, strings.setDiagnostics)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AbyssNavy, androidx.compose.ui.graphics.Color(0xFF0A1022), AbyssNavy)
                )
            )
    ) {
        val isWide = maxWidth >= 700.dp

        val screenContent: @Composable () -> Unit = {
            when (currentRoute) {
                AppScreenRoute.DASHBOARD -> DashboardScreen(
                    assessments = assessments,
                    findings = findings,
                    liveScan = liveScan,
                    onStartAssessment = { currentRoute = AppScreenRoute.NEW_ASSESSMENT },
                    onAddTarget = { currentRoute = AppScreenRoute.TARGETS },
                    onOpenFindings = { currentRoute = AppScreenRoute.VULNERABILITIES },
                    onOpenHistory = { currentRoute = AppScreenRoute.HISTORY },
                    onOpenSecurityLab = { currentRoute = AppScreenRoute.SECURITY_LAB }
                )

                AppScreenRoute.NEW_ASSESSMENT -> NewAssessmentScreen(
                    targets = targets,
                    liveScan = liveScan,
                    plannedDraft = plannedDraft,
                    aiBusy = aiBusy,
                    cveFeedConfig = cveFeedConfig,
                    onAddTargetClick = { currentRoute = AppScreenRoute.TARGETS },
                    onDraftPlanAi = { concern, target -> vm.draftAssessmentPlanWithAi(concern, target) },
                    onStartAssessment = { target, mode, modules, concern ->
                        vm.startAssessment(target, mode, modules, concern)
                    },
                    onCancelAssessment = { vm.cancelActiveAssessment() },
                    onOpenFindings = { currentRoute = AppScreenRoute.VULNERABILITIES },
                    onOpenNetworkDiscovery = { currentRoute = AppScreenRoute.NETWORK_DISCOVERY },
                    onOpenCodeAnalysis = { currentRoute = AppScreenRoute.REMEDIATION },
                    onOpenCveSettings = {
                        scrollToCveSettings = true
                        currentRoute = AppScreenRoute.SETTINGS
                    }
                )

                AppScreenRoute.NETWORK_DISCOVERY -> NetworkDiscoveryScreen(
                    interfaces = networkInterfaces,
                    liveDiscovery = liveDiscovery,
                    onRefreshInterfaces = { vm.refreshLocalInterfaces() },
                    onStartDiscovery = { scope, full -> vm.startNetworkDiscovery(scope, full) },
                    onCancelDiscovery = { vm.cancelNetworkDiscovery() },
                    onOpenFindings = { currentRoute = AppScreenRoute.VULNERABILITIES }
                )

                AppScreenRoute.TARGETS -> TargetsScreen(
                    targets = targets,
                    liveCrawl = liveCrawl,
                    onSaveTarget = { t, done -> vm.saveTarget(t, done) },
                    onDeleteTarget = { vm.deleteTarget(it) },
                    onStartCrawl = { target, mode -> vm.startTargetCrawl(target, mode) },
                    onCancelCrawl = { vm.cancelActiveCrawl() },
                    onOpenTargetFindings = { targetId ->
                        selectedFindingsTargetKey = "id:$targetId"
                        currentRoute = AppScreenRoute.VULNERABILITIES
                    },
                    onDismissCrawlSummary = { vm.dismissCrawlSummary() }
                )

                AppScreenRoute.VULNERABILITIES -> VulnerabilitiesScreen(
                    findings = findings,
                    targets = targets,
                    selectedTargetKey = selectedFindingsTargetKey,
                    onSelectTargetKey = { selectedFindingsTargetKey = it },
                    onDeleteTargetFolder = { group ->
                        vm.deleteTargetFolder(
                            targetId = group.targetId.takeIf { it.isNotBlank() },
                            targetName = group.displayName,
                            findingIds = group.findings.map { it.id },
                            onDeleted = {
                                if (selectedFindingsTargetKey == group.groupKey) {
                                    selectedFindingsTargetKey = null
                                }
                            }
                        )
                    },
                    onOpenFinding = { f ->
                        selectedFindingsTargetKey = findingTargetGroupKey(f)
                        vm.selectFinding(f.id)
                        currentRoute = AppScreenRoute.EVIDENCE_POC
                    }
                )

                AppScreenRoute.EVIDENCE_POC -> {
                    val activeFinding = findings.firstOrNull { it.id == selectedFindingId }
                    val scopedFindings = remember(activeFinding, findings) {
                        if (activeFinding != null) findingsForSameTarget(activeFinding, findings)
                        else findings
                    }
                    EvidencePocScreen(
                        finding = activeFinding,
                        allFindings = scopedFindings,
                        aiBusy = aiBusy,
                        onSelectFinding = { vm.selectFinding(it) },
                        onUpdateClassification = { f, cls -> vm.updateFindingClassification(f, cls) },
                        onAnalyzeWithAi = { f, verify -> vm.analyzeFindingWithAi(f, verify) },
                        onOpenRemediation = { currentRoute = AppScreenRoute.REMEDIATION },
                        onLearnInLab = { cwe, cat, title ->
                            labVm.openLessonForFinding(cwe, cat, title)
                            currentRoute = AppScreenRoute.SECURITY_LAB
                        }
                    )
                }

                AppScreenRoute.AI_ASSISTANT -> AiAssistantScreen(
                    messages = aiMessages,
                    assessments = assessments,
                    streamingText = aiStreaming,
                    aiBusy = aiBusy,
                    selectedModel = settings.selectedModel,
                    onSendMessage = { txt, ctx -> vm.sendAiChatMessage(txt, ctx) },
                    onOpenDiagnostics = { currentRoute = AppScreenRoute.SETTINGS }
                )

                AppScreenRoute.REMEDIATION -> RemediationScreen(
                    staticMatches = staticMatches,
                    remediations = remediations,
                    aiBusy = aiBusy,
                    defaultConsent = settings.allowSourceAiUpload,
                    cveFeedConfig = cveFeedConfig,
                    cveLookupBusy = cveLookupBusy,
                    cveLookupResult = cveLookupResult,
                    onRunLocalStatic = { code, path -> vm.runLocalStaticAnalysis(code, path) },
                    onRunCveLookup = { code, path -> vm.runCveLookupForCode(code, path) },
                    onOpenCveSettings = {
                        scrollToCveSettings = true
                        currentRoute = AppScreenRoute.SETTINGS
                    },
                    onGenerateAiRemediation = { code, path, lang, mode, consent ->
                        vm.generateAiRemediation(code, path, lang, mode, consentGiven = consent)
                    },
                    onUpdateStatus = { rec, st -> vm.updateRemediationStatus(rec, st) },
                    onLearnInLab = { cwe, cat, title ->
                        labVm.openLessonForFinding(cwe, cat, title)
                        currentRoute = AppScreenRoute.SECURITY_LAB
                    }
                )

                AppScreenRoute.REPORTS -> ReportsScreen(
                    assessments = assessments,
                    reports = reports,
                    onExportReport = { a, fmt -> vm.exportAndShareReport(context, a, fmt) }
                )

                AppScreenRoute.HISTORY -> ScanHistoryScreen(
                    assessments = assessments,
                    auditLogs = auditLogs
                )

                AppScreenRoute.SETTINGS -> SettingsScreen(
                    settings = settings,
                    diagnostics = diagnostics,
                    cveFeedConfig = cveFeedConfig,
                    cveTestBusy = cveTestBusy,
                    scrollToCveSection = scrollToCveSettings,
                    onConsumeScrollToCve = { scrollToCveSettings = false },
                    userEmail = Firebase.auth.currentUser?.email.orEmpty(),
                    onLanguageChange = { vm.setLanguage(it) },
                    onModelChange = { vm.setSelectedModel(it) },
                    onAllowSourceAiChange = { vm.setAllowSourceAi(it) },
                    onNotificationsChange = { vm.setNotificationsEnabled(it) },
                    onRateLimitChange = { vm.setRateLimitDelay(it) },
                    onTestAiConnection = { vm.testAiConnection() },
                    onSaveAndTestCveFeed = { osv, nvd, key -> vm.saveAndTestCveFeed(osv, nvd, key) },
                    onClearNvdApiKey = { vm.clearNvdApiKey() },
                    onSignOut = onSignOut,
                    onDeleteAllData = { vm.deleteAllData() },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )

                AppScreenRoute.SECURITY_LAB -> SecurityLabScreen(
                    vm = labVm,
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )

                AppScreenRoute.MORE_HUB -> MoreMenuScreen(
                    items = secondaryRoutes,
                    onNavigate = { currentRoute = it }
                )
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MidnightSlate,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(12.dp))
                    (primaryTabs.take(4) + secondaryRoutes.map { it.first to it.second }).forEach { (route, label) ->
                        NavigationRailItem(
                            selected = currentRoute == route,
                            onClick = { currentRoute = route },
                            icon = { Icon(route.icon, contentDescription = label) },
                            label = { Text(label.take(10), maxLines = 1) }
                        )
                    }
                }
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier
                        .weight(1f)
                        .statusBarsPadding()
                ) { inner ->
                    Box(Modifier.fillMaxSize().padding(inner)) {
                        screenContent()
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                bottomBar = {
                    NavigationBar(
                        containerColor = MidnightSlate,
                        tonalElevation = 4.dp
                    ) {
                        primaryTabs.forEach { (route, label) ->
                            val isSelected = currentRoute == route ||
                                (route == AppScreenRoute.MORE_HUB && currentRoute in secondaryRoutes.map { it.first })
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { currentRoute = route },
                                icon = { Icon(route.icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${route.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { inner ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(inner)
                ) {
                    screenContent()
                }
            }
        }
    }
}

@Composable
private fun MoreMenuScreen(
    items: List<Triple<AppScreenRoute, String, String>>,
    onNavigate: (AppScreenRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = strings.navMore, subtitle = strings.appName)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { (route, title, subtitle) ->
                GlassCard(
                    onClick = { onNavigate(route) },
                    modifier = Modifier.testTag("more_${route.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = route.icon,
                            contentDescription = title,
                            tint = ElectricBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
