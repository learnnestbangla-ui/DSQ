package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.DmqsRepository
import com.example.data.ResearchNote
import com.example.export.ExportService
import com.example.security.configureAppCheck
import com.example.ui.screens.AiResearchAgentScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BacktestingCenterScreen
import com.example.ui.screens.ChartViewScreen
import com.example.ui.screens.CodeWorkspaceScreen
import com.example.ui.screens.DetailedAnalyticsScreen
import com.example.ui.screens.DrawingSketchScreen
import com.example.ui.screens.ExportOptionsBottomSheet
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JournalNoteScreen
import com.example.ui.screens.MarketAnalysisScreen
import com.example.ui.screens.PerformanceReportScreen
import com.example.ui.screens.RiskManagementScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StrategyLabScreen
import com.example.ui.screens.TradingSignalsScreen
import com.example.ui.theme.DMQSResearchTheme
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.DataUiState
import com.example.viewmodel.DmqsScreen
import com.example.viewmodel.DmqsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge display.
        enableEdgeToEdge()

        setContent {
            DMQSResearchAppRoot()
        }
    }
}

@Composable
private fun DMQSResearchAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var themeOverride by remember { mutableStateOf(ThemeMode.LIGHT) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { /* Interactive button ready on AuthScreen */ }
        )
    }

    DMQSResearchTheme(themeMode = themeOverride) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                showSplash -> {
                    SplashScreen(onGetStarted = { showSplash = false })
                }
                currentUser == null -> {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
                else -> {
                    val user = currentUser!!
                    val uid = user.uid
                    key(uid) {
                        val repo = remember(context) { DmqsRepository(context) }
                        val vm: DmqsViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    DmqsViewModel(
                                        userId = uid,
                                        userDisplayName = user.displayName ?: "Trader",
                                        repository = repo
                                    )
                                }
                            }
                        )
                        AuthenticatedDmqsShell(
                            vm = vm,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName ?: "Trader",
                            onThemeChanged = { themeOverride = it },
                            onSignOut = {
                                signOut(credentialManager, scope) {
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedDmqsShell(
    vm: DmqsViewModel,
    userEmail: String,
    userDisplayName: String,
    onThemeChanged: (ThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val strategiesState by vm.strategiesState.collectAsStateWithLifecycle()
    val signalsState by vm.signalsState.collectAsStateWithLifecycle()
    val backtestsState by vm.backtestsState.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()
    val riskState by vm.riskConfigState.collectAsStateWithLifecycle()
    val codeState by vm.codeFilesState.collectAsStateWithLifecycle()

    val snapshot by vm.marketSnapshot.collectAsStateWithLifecycle()
    val insights by vm.marketInsights.collectAsStateWithLifecycle()
    val latestBacktest by vm.latestBacktest.collectAsStateWithLifecycle()
    val isBacktesting by vm.isBacktesting.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val editingNote by vm.editingNote.collectAsStateWithLifecycle()
    val localTheme by vm.localThemeMode.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
    val strategies = (strategiesState as? DataUiState.Success)?.data.orEmpty()
    val signals = (signalsState as? DataUiState.Success)?.data.orEmpty()
    val backtests = (backtestsState as? DataUiState.Success)?.data.orEmpty()
    val notes = (notesState as? DataUiState.Success)?.data.orEmpty()
    val riskConfig = (riskState as? DataUiState.Success)?.data
    val codeFiles = (codeState as? DataUiState.Success)?.data.orEmpty()

    val activeThemeMode = localTheme ?: when (profile?.themeMode) {
        "DARK" -> ThemeMode.DARK
        "SYSTEM" -> ThemeMode.SYSTEM
        else -> ThemeMode.LIGHT
    }

    LaunchedEffect(activeThemeMode) {
        onThemeChanged(activeThemeMode)
    }

    LaunchedEffect(toast) {
        val msg = toast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val backstack = remember { mutableStateListOf(DmqsScreen.HOME) }
    val currentScreen = backstack.lastOrNull() ?: DmqsScreen.HOME

    var showReportExportSheet by remember { mutableStateOf(false) }
    var noteExportTarget by remember { mutableStateOf<ResearchNote?>(null) }

    fun navigateTo(screen: DmqsScreen) {
        if (backstack.lastOrNull() != screen) {
            backstack.add(screen)
        }
    }

    fun navigateTab(screen: DmqsScreen) {
        backstack.clear()
        backstack.add(screen)
    }

    fun popBack() {
        if (backstack.size > 1) {
            backstack.removeAt(backstack.lastIndex)
        } else {
            backstack[0] = DmqsScreen.HOME
        }
    }

    val showBottomBar = currentScreen in listOf(
        DmqsScreen.HOME,
        DmqsScreen.MARKET_ANALYSIS,
        DmqsScreen.PERFORMANCE_REPORT,
        DmqsScreen.SETTINGS
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val items = listOf(
                        Triple(DmqsScreen.HOME, "Home", Icons.Rounded.Home),
                        Triple(DmqsScreen.MARKET_ANALYSIS, "Research", Icons.Rounded.Psychology),
                        Triple(DmqsScreen.PERFORMANCE_REPORT, "Reports", Icons.Rounded.Assessment),
                        Triple(DmqsScreen.SETTINGS, "Settings", Icons.Rounded.Settings)
                    )
                    items.forEach { (screen, label, icon) ->
                        val selected = currentScreen == screen
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTab(screen) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DmqsPurple,
                                selectedTextColor = DmqsPurple,
                                indicatorColor = DmqsTheme.colors.purpleTint
                            ),
                            modifier = Modifier.testTag("nav_${label.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 8.dp)
        ) {
            when (currentScreen) {
                DmqsScreen.HOME -> HomeDashboardScreen(
                    displayName = profile?.displayName ?: userDisplayName,
                    strategies = strategies,
                    backtests = backtests,
                    signals = signals,
                    riskConfig = riskConfig,
                    onNavigate = { navigateTo(it) },
                    onOpenNotifications = { navigateTo(DmqsScreen.SIGNALS) }
                )

                DmqsScreen.MARKET_ANALYSIS -> MarketAnalysisScreen(
                    snapshot = snapshot,
                    insights = insights,
                    onSelectPair = vm::selectPair,
                    onSelectTimeframe = vm::selectTimeframe,
                    onImportCsv = vm::importCsv,
                    onOpenChartView = { navigateTo(DmqsScreen.CHART_VIEW) },
                    onBack = ::popBack
                )

                DmqsScreen.BACKTESTING -> BacktestingCenterScreen(
                    strategies = strategies,
                    backtests = backtests,
                    latestOutput = latestBacktest,
                    isRunning = isBacktesting,
                    onRunBacktest = vm::runBacktest,
                    onOpenStrategyLab = { navigateTo(DmqsScreen.STRATEGY_LAB) },
                    onBack = ::popBack
                )

                DmqsScreen.AI_AGENT -> AiResearchAgentScreen(
                    pair = snapshot.pair,
                    timeframe = snapshot.timeframe,
                    dataSource = snapshot.dataSource,
                    aiState = aiState,
                    onSelectPair = vm::selectPair,
                    onSelectTimeframe = vm::selectTimeframe,
                    onAnalyze = vm::runAiResearch,
                    onBack = ::popBack
                )

                DmqsScreen.SIGNALS -> TradingSignalsScreen(
                    signals = signals,
                    onArchiveSignal = vm::archiveSignal,
                    onDeleteSignal = vm::deleteSignal,
                    onOpenAiAgent = { navigateTo(DmqsScreen.AI_AGENT) },
                    onBack = ::popBack
                )

                DmqsScreen.STRATEGY_LAB -> StrategyLabScreen(
                    strategies = strategies,
                    onSaveStrategy = vm::saveStrategy,
                    onDuplicateStrategy = vm::duplicateStrategy,
                    onDeleteStrategy = vm::deleteStrategy,
                    onRunBacktest = { strat ->
                        vm.runBacktest(strat, strat.pair, strat.timeframe, "Last 6 Months")
                        navigateTo(DmqsScreen.BACKTESTING)
                    },
                    onBack = ::popBack
                )

                DmqsScreen.RISK_MANAGEMENT -> RiskManagementScreen(
                    riskConfig = riskConfig,
                    onSaveRiskConfig = vm::saveRiskConfig,
                    onBack = ::popBack
                )

                DmqsScreen.PERFORMANCE_REPORT -> PerformanceReportScreen(
                    backtests = backtests,
                    latestOutput = latestBacktest,
                    onExportClick = { showReportExportSheet = true },
                    onOpenAnalytics = { navigateTo(DmqsScreen.DETAILED_ANALYTICS) },
                    onOpenBacktest = { navigateTo(DmqsScreen.BACKTESTING) },
                    onBack = ::popBack
                )

                DmqsScreen.DETAILED_ANALYTICS -> DetailedAnalyticsScreen(
                    backtests = backtests,
                    latestOutput = latestBacktest,
                    notes = notes,
                    onBack = ::popBack
                )

                DmqsScreen.CHART_VIEW -> ChartViewScreen(
                    snapshot = snapshot,
                    onSelectTimeframe = vm::selectTimeframe,
                    onSelectPair = vm::selectPair,
                    onOpenSketch = { navigateTo(DmqsScreen.DRAWING_SKETCH) },
                    onBack = ::popBack
                )

                DmqsScreen.SETTINGS -> SettingsScreen(
                    displayName = profile?.displayName ?: userDisplayName,
                    email = userEmail,
                    profile = profile,
                    currentThemeMode = activeThemeMode,
                    onChangeTheme = vm::setThemeMode,
                    onUpdateNotifications = vm::updateNotifications,
                    onExportBackup = {
                        val json = buildString {
                            appendLine("{")
                            appendLine("  \"app\": \"DMQS Research AI\",")
                            appendLine("  \"strategiesCount\": ${strategies.size},")
                            appendLine("  \"signalsCount\": ${signals.size},")
                            appendLine("  \"backtestsCount\": ${backtests.size},")
                            appendLine("  \"notesCount\": ${notes.size}")
                            appendLine("}")
                        }
                        ExportService.exportTextDocument(context, "dmqs_backup.json", json, "application/json")
                        vm.showToast("Backup exported.")
                    },
                    onClearBacktests = vm::clearAllBacktests,
                    onResetSettings = vm::resetSettingsToDefaults,
                    onSignOut = onSignOut,
                    onBack = ::popBack
                )

                DmqsScreen.JOURNAL_NOTE -> JournalNoteScreen(
                    notes = notes,
                    activeNote = editingNote,
                    onSaveNote = vm::saveNote,
                    onDuplicateNote = vm::duplicateNote,
                    onRenameNote = vm::renameNote,
                    onDeleteNote = vm::deleteNote,
                    onExportNoteRequest = { noteExportTarget = it },
                    onBack = ::popBack
                )

                DmqsScreen.CODE_WORKSPACE -> CodeWorkspaceScreen(
                    files = codeFiles,
                    onSaveFile = vm::saveCodeFile,
                    onDeleteFile = vm::deleteCodeFile,
                    onBack = ::popBack
                )

                DmqsScreen.DRAWING_SKETCH -> DrawingSketchScreen(
                    snapshot = snapshot,
                    onSaveSketch = vm::saveSketch,
                    onBack = ::popBack
                )
            }
        }
    }

    // Screen 17 — Export Options Sheet for Performance Reports
    if (showReportExportSheet) {
        ExportOptionsBottomSheet(
            title = "Export Report",
            includeCsv = true,
            onExportPdf = {
                val lines = if (backtests.isEmpty()) listOf("No completed backtests yet.")
                else backtests.take(15).map { b ->
                    "${b.strategyName} (${b.pair} ${b.timeframe}): Ret ${"%.2f".format(b.totalReturnPct)}%, WR ${"%.1f".format(b.winRatePct)}%, PF ${"%.2f".format(b.profitFactor)}, DD ${"%.2f".format(b.maxDrawdownPct)}%"
                }
                ExportService.exportPdfDocument(context, "dmqs_report.pdf", "DMQS Performance Report", lines)
                showReportExportSheet = false
            },
            onExportCsvOrTxt = {
                ExportService.exportBacktestCsv(context, backtests)
                showReportExportSheet = false
            },
            onExportMarkdown = {
                val md = buildString {
                    appendLine("# DMQS Performance Report")
                    backtests.forEach { b ->
                        appendLine("- **${b.strategyName}** (${b.pair} ${b.timeframe}): ${"%.2f".format(b.totalReturnPct)}% | WR ${"%.1f".format(b.winRatePct)}% | PF ${"%.2f".format(b.profitFactor)}")
                    }
                }
                ExportService.exportTextDocument(context, "dmqs_report.md", md, "text/markdown")
                showReportExportSheet = false
            },
            onDismiss = { showReportExportSheet = false }
        )
    }

    // Screen 17 — Export Options Sheet for Research Notes
    noteExportTarget?.let { n ->
        ExportOptionsBottomSheet(
            title = "Export Note",
            includeCsv = false,
            onExportPdf = {
                ExportService.exportNote(context, n, "PDF")
                noteExportTarget = null
            },
            onExportCsvOrTxt = {
                ExportService.exportNote(context, n, "TXT")
                noteExportTarget = null
            },
            onExportMarkdown = {
                ExportService.exportNote(context, n, "MD")
                noteExportTarget = null
            },
            onDismiss = { noteExportTarget = null }
        )
    }
}
