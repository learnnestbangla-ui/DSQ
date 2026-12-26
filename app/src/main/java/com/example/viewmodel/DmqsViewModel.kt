package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiResearchDecision
import com.example.ai.AiResearchService
import com.example.data.BacktestRecord
import com.example.data.ChartSketch
import com.example.data.CodeFile
import com.example.data.DmqsRepository
import com.example.data.ResearchNote
import com.example.data.RiskConfig
import com.example.data.Strategy
import com.example.data.TradingSignal
import com.example.data.UserProfile
import com.example.quant.BacktestEngine
import com.example.quant.BacktestOutput
import com.example.quant.MarketDataEngine
import com.example.quant.MarketInsightsSummary
import com.example.quant.MarketSnapshot
import com.example.quant.TechnicalIndicators
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiAgentUiState {
    data object Idle : AiAgentUiState
    data class Running(val step: Int, val statusLabel: String) : AiAgentUiState
    data class Success(val decision: AiResearchDecision) : AiAgentUiState
    data class Error(val message: String) : AiAgentUiState
}

enum class DmqsScreen {
    HOME,
    MARKET_ANALYSIS,
    BACKTESTING,
    AI_AGENT,
    SIGNALS,
    STRATEGY_LAB,
    RISK_MANAGEMENT,
    PERFORMANCE_REPORT,
    DETAILED_ANALYTICS,
    CHART_VIEW,
    SETTINGS,
    JOURNAL_NOTE,
    CODE_WORKSPACE,
    DRAWING_SKETCH
}

class DmqsViewModel(
    private val userId: String,
    private val userDisplayName: String,
    private val repository: DmqsRepository,
    private val aiService: AiResearchService = AiResearchService()
) : ViewModel() {

    private fun <T> Flow<T>.asDataState(defaultValue: DataUiState<T> = DataUiState.Loading): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: "Unable to sync cloud data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultValue)

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeProfile(userId).asDataState()

    val strategiesState: StateFlow<DataUiState<List<Strategy>>> =
        repository.observeStrategies(userId).asDataState()

    val signalsState: StateFlow<DataUiState<List<TradingSignal>>> =
        repository.observeSignals(userId).asDataState()

    val backtestsState: StateFlow<DataUiState<List<BacktestRecord>>> =
        repository.observeBacktests(userId).asDataState()

    val notesState: StateFlow<DataUiState<List<ResearchNote>>> =
        repository.observeNotes(userId).asDataState()

    val riskConfigState: StateFlow<DataUiState<RiskConfig?>> =
        repository.observeRiskConfig(userId).asDataState()

    val sketchesState: StateFlow<DataUiState<List<ChartSketch>>> =
        repository.observeSketches(userId).asDataState()

    val codeFilesState: StateFlow<DataUiState<List<CodeFile>>> =
        repository.observeCodeFiles(userId).asDataState()

    // Market & Research local state
    private val _selectedPair = MutableStateFlow("EUR/USD")
    val selectedPair: StateFlow<String> = _selectedPair.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow("M15")
    val selectedTimeframe: StateFlow<String> = _selectedTimeframe.asStateFlow()

    private val _marketSnapshot = MutableStateFlow(MarketDataEngine.getMarketSnapshot("EUR/USD", "M15"))
    val marketSnapshot: StateFlow<MarketSnapshot> = _marketSnapshot.asStateFlow()

    private val _marketInsights = MutableStateFlow(TechnicalIndicators.analyzeSnapshot(_marketSnapshot.value))
    val marketInsights: StateFlow<MarketInsightsSummary> = _marketInsights.asStateFlow()

    private val _latestBacktest = MutableStateFlow<BacktestOutput?>(null)
    val latestBacktest: StateFlow<BacktestOutput?> = _latestBacktest.asStateFlow()

    private val _isBacktesting = MutableStateFlow(false)
    val isBacktesting: StateFlow<Boolean> = _isBacktesting.asStateFlow()

    private val _aiState = MutableStateFlow<AiAgentUiState>(AiAgentUiState.Idle)
    val aiState: StateFlow<AiAgentUiState> = _aiState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _editingNote = MutableStateFlow<ResearchNote?>(null)
    val editingNote: StateFlow<ResearchNote?> = _editingNote.asStateFlow()

    private val _localThemeMode = MutableStateFlow<ThemeMode?>(null)
    val localThemeMode: StateFlow<ThemeMode?> = _localThemeMode.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized(userDisplayName)
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectPair(pair: String) {
        if (pair !in MarketDataEngine.SUPPORTED_PAIRS) return
        _selectedPair.value = pair
        refreshMarket()
    }

    fun selectTimeframe(tf: String) {
        if (tf !in MarketDataEngine.SUPPORTED_TIMEFRAMES) return
        _selectedTimeframe.value = tf
        refreshMarket()
    }

    fun refreshMarket() {
        val snap = MarketDataEngine.getMarketSnapshot(_selectedPair.value, _selectedTimeframe.value)
        _marketSnapshot.value = snap
        _marketInsights.value = TechnicalIndicators.analyzeSnapshot(snap)
    }

    fun importCsv(csvText: String) {
        val pair = _selectedPair.value
        val tf = _selectedTimeframe.value
        MarketDataEngine.importCsvCandles(pair, tf, csvText)
            .onSuccess { report ->
                refreshMarket()
                showToast("Imported ${report.totalCandles} $pair $tf candles (${if (report.clean) "Clean" else "${report.invalidOhlcRows} invalid rows skipped"}). ")
            }
            .onFailure { err ->
                showToast("CSV import failed: ${err.localizedMessage ?: "Invalid format"}")
            }
    }

    fun runBacktest(strategy: Strategy, pair: String, timeframe: String, periodLabel: String) {
        viewModelScope.launch {
            _isBacktesting.value = true
            try {
                val riskCfg = (riskConfigState.value as? DataUiState.Success)?.data ?: RiskConfig()
                val snap = MarketDataEngine.getMarketSnapshot(
                    pair = pair,
                    timeframe = timeframe,
                    count = when {
                        periodLabel.contains("1 Year") -> 360
                        periodLabel.contains("6 Months") -> 240
                        periodLabel.contains("3 Months") -> 150
                        else -> 100
                    }
                )
                val output = BacktestEngine.runBacktest(
                    strategy = strategy,
                    snapshot = snap,
                    periodLabel = periodLabel,
                    riskPerTradePct = riskCfg.riskPerTradePct
                )
                _latestBacktest.value = output
                repository.addBacktest(output.record)
                    .onSuccess {
                        if (strategy.id.isNotBlank()) {
                            repository.markStrategyTested(
                                strategy.id,
                                output.record.totalReturnPct,
                                output.record.winRatePct
                            )
                        }
                        showToast("Backtest saved: ${output.record.totalTrades} trades (${output.record.dataSource}).")
                    }
                    .onFailure { err ->
                        showToast("Backtest ran locally, cloud save failed: ${err.localizedMessage}")
                    }
            } finally {
                _isBacktesting.value = false
            }
        }
    }

    fun runAiResearch() {
        val snap = _marketSnapshot.value
        val insights = _marketInsights.value
        val riskCfg = (riskConfigState.value as? DataUiState.Success)?.data ?: RiskConfig()
        viewModelScope.launch {
            _aiState.value = AiAgentUiState.Running(0, "Scanning Trends…")
            val result = aiService.analyzeMarket(
                snapshot = snap,
                insights = insights,
                riskPerTradePct = riskCfg.riskPerTradePct,
                slPips = riskCfg.stopLossPips,
                tpPips = riskCfg.takeProfitPips
            ) { stage ->
                val label = when (stage) {
                    0 -> "Scanning Trends…"
                    1 -> "Evaluating Strategies…"
                    else -> "Generating Signal…"
                }
                _aiState.value = AiAgentUiState.Running(stage, label)
            }
            result.onSuccess { decision ->
                _aiState.value = AiAgentUiState.Success(decision)
                repository.addSignal(
                    TradingSignal(
                        pair = decision.pair,
                        timeframe = decision.timeframe,
                        action = decision.signal,
                        marketCondition = decision.marketCondition,
                        confidence = decision.confidence.toLong(),
                        entryPrice = decision.entryPrice,
                        stopLoss = decision.stopLoss,
                        takeProfit = decision.takeProfit,
                        riskReward = decision.riskReward,
                        reasoning = decision.reasoning,
                        supportingEvidence = decision.supportingEvidence,
                        reasonsAgainst = decision.reasonsAgainst,
                        dataSource = "AI_ANALYSIS",
                        archived = false
                    )
                )
            }.onFailure { err ->
                _aiState.value = AiAgentUiState.Error(
                    err.localizedMessage ?: "AI analysis failed."
                )
            }
        }
    }

    fun saveStrategy(strategy: Strategy, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveStrategy(strategy, isNew)
                .onSuccess { showToast(if (isNew) "Strategy created." else "Strategy updated.") }
                .onFailure { showToast("Failed to save strategy: ${it.localizedMessage}") }
        }
    }

    fun duplicateStrategy(strategy: Strategy) {
        val copy = strategy.copy(
            id = "",
            name = "${strategy.name} Copy".take(80),
            category = "CUSTOM",
            tested = false,
            lastReturnPct = null,
            lastWinRatePct = null
        )
        saveStrategy(copy, isNew = true)
    }

    fun deleteStrategy(strategyId: String) {
        viewModelScope.launch {
            repository.deleteStrategy(strategyId)
                .onSuccess { showToast("Strategy deleted.") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun archiveSignal(signalId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveSignal(signalId, archived)
                .onSuccess { showToast(if (archived) "Moved to history." else "Restored to latest.") }
                .onFailure { showToast("Update failed: ${it.localizedMessage}") }
        }
    }

    fun deleteSignal(signalId: String) {
        viewModelScope.launch {
            repository.deleteSignal(signalId)
                .onSuccess { showToast("Signal deleted.") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun openNoteForEdit(note: ResearchNote?) {
        _editingNote.value = note
    }

    fun saveNote(note: ResearchNote, isNew: Boolean, onSaved: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveNote(note, isNew)
                .onSuccess { id ->
                    showToast("Research note saved.")
                    onSaved?.invoke(id)
                }
                .onFailure { showToast("Save failed: ${it.localizedMessage}") }
        }
    }

    fun duplicateNote(note: ResearchNote) {
        saveNote(
            note.copy(id = "", title = "${note.title} (Copy)".take(120)),
            isNew = true
        )
    }

    fun renameNote(note: ResearchNote, newTitle: String) {
        saveNote(note.copy(title = newTitle.trim().ifEmpty { note.title }), isNew = false)
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onSuccess { showToast("Note deleted.") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveRiskConfig(config: RiskConfig) {
        viewModelScope.launch {
            repository.saveRiskConfig(config)
                .onSuccess { showToast("Risk configuration saved.") }
                .onFailure { showToast("Risk save failed: ${it.localizedMessage}") }
        }
    }

    fun saveSketch(title: String, pair: String, tf: String, annotationCount: Int) {
        viewModelScope.launch {
            repository.saveSketchMetadata(title, pair, tf, annotationCount)
                .onSuccess { showToast("Chart sketch saved ($annotationCount elements).") }
                .onFailure { showToast("Save failed: ${it.localizedMessage}") }
        }
    }

    fun saveCodeFile(file: CodeFile, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveCodeFile(file, isNew)
                .onSuccess { showToast("Saved ${file.name}.") }
                .onFailure { showToast("Save failed: ${it.localizedMessage}") }
        }
    }

    fun deleteCodeFile(fileId: String) {
        viewModelScope.launch {
            repository.deleteCodeFile(fileId)
                .onSuccess { showToast("File deleted.") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _localThemeMode.value = mode
        viewModelScope.launch {
            repository.updateProfile(themeMode = mode.name)
                .onFailure { showToast("Failed to save appearance: ${it.localizedMessage}") }
        }
    }

    fun updateNotifications(signalAlerts: Boolean, summaryAlerts: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(
                signalAlertsEnabled = signalAlerts,
                researchSummaryEnabled = summaryAlerts
            ).onSuccess { showToast("Notification preferences updated.") }
                .onFailure { showToast("Failed to save preferences.") }
        }
    }

    fun clearAllBacktests() {
        val ids = (backtestsState.value as? DataUiState.Success)?.data?.map { it.id }.orEmpty()
        if (ids.isEmpty()) {
            showToast("No backtests to clear.")
            return
        }
        viewModelScope.launch {
            repository.clearAllBacktests(ids)
                .onSuccess {
                    _latestBacktest.value = null
                    showToast("Cleared ${ids.size} backtest records.")
                }
                .onFailure { showToast("Failed to clear history.") }
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            _localThemeMode.value = ThemeMode.LIGHT
            repository.updateProfile(
                themeMode = "LIGHT",
                signalAlertsEnabled = true,
                researchSummaryEnabled = true
            )
            repository.saveRiskConfig(
                RiskConfig(
                    positionSizePct = 1.0,
                    riskPerTradePct = 1.0,
                    stopLossPips = 30.0,
                    takeProfitPips = 60.0,
                    dailyLossLimitPct = 3.0,
                    maxOpenPositions = 3L,
                    maxDrawdownPct = 10.0,
                    maxConsecutiveLosses = 4L,
                    emergencyLocked = true
                )
            )
            showToast("Settings reset to conservative research defaults.")
        }
    }
}
