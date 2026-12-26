package com.example.data

import android.content.Context
import com.example.quant.CodeTemplates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Local-only Room repository. Requires zero authentication or account creation.
 */
class DmqsRepository(private val dao: DmqsDao) {

    constructor(context: Context) : this(
        DmqsDatabase.getInstance(context).dao()
    )

    // ---- Observations ----

    fun observeProfile(): Flow<UserProfile?> = dao.observeProfile()

    fun observeStrategies(): Flow<List<Strategy>> = dao.observeStrategies()

    fun observeSignals(): Flow<List<TradingSignal>> = dao.observeSignals()

    fun observeBacktests(): Flow<List<BacktestRecord>> = dao.observeBacktests()

    fun observeNotes(): Flow<List<ResearchNote>> = dao.observeNotes()

    fun observeRiskConfig(): Flow<RiskConfig?> = dao.observeRiskConfig()

    fun observeSketches(): Flow<List<ChartSketch>> = dao.observeSketches()

    fun observeCodeFiles(): Flow<List<CodeFile>> = dao.observeCodeFiles()

    // ---- Initial Seed (Idempotent) ----

    suspend fun ensureDefaultsInitialized(displayName: String = "Trader"): Result<Unit> = runDb {
        val now = System.currentTimeMillis()
        if (dao.getProfile() == null) {
            dao.upsertProfile(
                UserProfile(
                    id = "default",
                    displayName = displayName.trim().ifEmpty { "Trader" }.take(60),
                    themeMode = "LIGHT",
                    signalAlertsEnabled = true,
                    researchSummaryEnabled = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        if (dao.getRiskConfig() == null) {
            dao.upsertRiskConfig(
                RiskConfig(
                    id = "current",
                    positionSizePct = 1.0,
                    riskPerTradePct = 1.0,
                    stopLossPips = 30.0,
                    takeProfitPips = 60.0,
                    dailyLossLimitPct = 3.0,
                    maxOpenPositions = 3L,
                    maxDrawdownPct = 10.0,
                    maxConsecutiveLosses = 4L,
                    emergencyLocked = true,
                    updatedAt = now
                )
            )
        }

        if (dao.countStrategies() == 0) {
            seedInitialStrategies(now)
        }

        if (dao.countCodeFiles() == 0) {
            seedInitialCodeFiles(now)
        }
    }

    private suspend fun seedInitialStrategies(now: Long) {
        val defaults = listOf(
            Strategy(
                id = "seed_strat_0",
                name = "Trend Following",
                subtitle = "EMA + RSI Strategy",
                category = "POPULAR",
                indicators = listOf("EMA 20", "EMA 50", "RSI 14"),
                entryCondition = "EMA 20 crosses above EMA 50 with RSI between 48 and 70",
                exitCondition = "Opposite EMA cross or SL/TP hit",
                stopLossPips = 25.0,
                takeProfitPips = 50.0,
                timeframe = "M15",
                pair = "EUR/USD",
                tested = false,
                createdAt = now,
                updatedAt = now + 3
            ),
            Strategy(
                id = "seed_strat_1",
                name = "Breakout Strategy",
                subtitle = "Support & Resistance",
                category = "POPULAR",
                indicators = listOf("S&R Pivots", "ATR 14", "ADX 14"),
                entryCondition = "Close breaks 20-bar range with ATR expansion",
                exitCondition = "Fixed 1:2 RR or close back inside structure",
                stopLossPips = 30.0,
                takeProfitPips = 60.0,
                timeframe = "H1",
                pair = "GBP/USD",
                tested = false,
                createdAt = now,
                updatedAt = now + 2
            ),
            Strategy(
                id = "seed_strat_2",
                name = "Mean Reversion",
                subtitle = "Bollinger Bands",
                category = "POPULAR",
                indicators = listOf("Bollinger 20", "RSI 14"),
                entryCondition = "Price closes outside band with RSI < 32 or > 68",
                exitCondition = "Mean touch at middle band or SL/TP",
                stopLossPips = 20.0,
                takeProfitPips = 35.0,
                timeframe = "M15",
                pair = "EUR/USD",
                tested = false,
                createdAt = now,
                updatedAt = now + 1
            ),
            Strategy(
                id = "seed_strat_3",
                name = "AI Adaptive Strategy",
                subtitle = "Regime Filter + Momentum",
                category = "AI_IDEAS",
                indicators = listOf("EMA 20", "MACD 12-26-9", "RSI 14", "ATR 14"),
                entryCondition = "Trend regime + MACD histogram shift + AI confluence",
                exitCondition = "Volatility-adjusted trailing SL or 1:2 RR",
                stopLossPips = 35.0,
                takeProfitPips = 70.0,
                timeframe = "M15",
                pair = "XAU/USD",
                tested = false,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.upsertStrategies(defaults)
    }

    private suspend fun seedInitialCodeFiles(now: Long) {
        val defaults = CodeTemplates.defaultFiles().mapIndexed { idx, file ->
            CodeFile(
                id = "seed_file_$idx",
                folder = file.folder,
                name = file.name,
                language = file.language,
                content = file.content.take(30000),
                updatedAt = now
            )
        }
        dao.upsertCodeFiles(defaults)
    }

    // ---- Profile & Settings ----

    suspend fun updateProfile(
        displayName: String? = null,
        themeMode: String? = null,
        signalAlertsEnabled: Boolean? = null,
        researchSummaryEnabled: Boolean? = null
    ): Result<Unit> = runDb {
        val current = dao.getProfile() ?: UserProfile(id = "default")
        val updated = current.copy(
            displayName = displayName?.trim()?.ifEmpty { "Trader" }?.take(60) ?: current.displayName,
            themeMode = themeMode?.takeIf { it in listOf("SYSTEM", "LIGHT", "DARK") } ?: current.themeMode,
            signalAlertsEnabled = signalAlertsEnabled ?: current.signalAlertsEnabled,
            researchSummaryEnabled = researchSummaryEnabled ?: current.researchSummaryEnabled,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
    }

    // ---- Strategies ----

    suspend fun saveStrategy(strategy: Strategy, isNew: Boolean): Result<String> = runDb {
        val now = System.currentTimeMillis()
        val id = if (isNew || strategy.id.isBlank()) UUID.randomUUID().toString() else strategy.id
        val existingCreatedAt = if (isNew || strategy.id.isBlank()) now else {
            dao.getStrategyById(id)?.createdAt ?: strategy.createdAt.takeIf { it > 0L } ?: now
        }
        val sanitized = strategy.copy(
            id = id,
            name = strategy.name.trim().ifEmpty { "Untitled Strategy" }.take(80),
            subtitle = strategy.subtitle.trim().take(120),
            category = strategy.category.takeIf { it in listOf("POPULAR", "CUSTOM", "AI_IDEAS") } ?: "CUSTOM",
            indicators = strategy.indicators.take(10),
            entryCondition = strategy.entryCondition.take(500),
            exitCondition = strategy.exitCondition.take(500),
            stopLossPips = strategy.stopLossPips.coerceIn(1.0, 2000.0),
            takeProfitPips = strategy.takeProfitPips.coerceIn(1.0, 5000.0),
            timeframe = strategy.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15",
            pair = strategy.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD",
            createdAt = existingCreatedAt,
            updatedAt = now
        )
        dao.upsertStrategy(sanitized)
        id
    }

    suspend fun markStrategyTested(strategyId: String, returnPct: Double, winRatePct: Double): Result<Unit> = runDb {
        if (strategyId.isBlank()) return@runDb
        dao.markStrategyTested(
            id = strategyId,
            returnPct = returnPct.coerceIn(-100.0, 10000.0),
            winRatePct = winRatePct.coerceIn(0.0, 100.0),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteStrategy(strategyId: String): Result<Unit> = runDb {
        require(strategyId.isNotBlank())
        dao.deleteStrategyById(strategyId)
    }

    // ---- Signals ----

    suspend fun addSignal(signal: TradingSignal): Result<String> = runDb {
        val id = UUID.randomUUID().toString()
        val sanitized = signal.copy(
            id = id,
            pair = signal.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD",
            timeframe = signal.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15",
            action = signal.action.takeIf { it in listOf("BUY", "SELL", "NO_TRADE") } ?: "NO_TRADE",
            marketCondition = signal.marketCondition.take(80),
            confidence = signal.confidence.coerceIn(0L, 100L),
            entryPrice = signal.entryPrice.coerceAtLeast(0.0),
            stopLoss = signal.stopLoss.coerceAtLeast(0.0),
            takeProfit = signal.takeProfit.coerceAtLeast(0.0),
            riskReward = signal.riskReward.take(20),
            reasoning = signal.reasoning.take(2000),
            supportingEvidence = signal.supportingEvidence.take(12),
            reasonsAgainst = signal.reasonsAgainst.take(12),
            dataSource = signal.dataSource.takeIf { it in listOf("SIMULATED_SAMPLE", "AI_ANALYSIS", "IMPORTED_CSV") } ?: "AI_ANALYSIS",
            createdAt = System.currentTimeMillis()
        )
        dao.upsertSignal(sanitized)
        id
    }

    suspend fun archiveSignal(signalId: String, archived: Boolean): Result<Unit> = runDb {
        require(signalId.isNotBlank())
        dao.setSignalArchived(signalId, archived)
    }

    suspend fun deleteSignal(signalId: String): Result<Unit> = runDb {
        require(signalId.isNotBlank())
        dao.deleteSignalById(signalId)
    }

    // ---- Backtests ----

    suspend fun addBacktest(record: BacktestRecord): Result<String> = runDb {
        val id = UUID.randomUUID().toString()
        val sanitized = record.copy(
            id = id,
            strategyId = record.strategyId.ifBlank { "custom" }.take(128),
            strategyName = record.strategyName.ifBlank { "Strategy" }.take(80),
            pair = record.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD",
            timeframe = record.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15",
            periodLabel = record.periodLabel.ifBlank { "Last 6 Months" }.take(60),
            dataSource = record.dataSource.ifBlank { "Simulated Historical Sample" }.take(80),
            winRatePct = record.winRatePct.coerceIn(0.0, 100.0),
            profitFactor = record.profitFactor.coerceAtLeast(0.0),
            totalTrades = record.totalTrades.coerceAtLeast(0L),
            winningTrades = record.winningTrades.coerceAtLeast(0L),
            losingTrades = record.losingTrades.coerceAtLeast(0L),
            maxConsecutiveLosses = record.maxConsecutiveLosses.coerceAtLeast(0L),
            spreadPips = record.spreadPips.coerceIn(0.0, 100.0),
            slippagePips = record.slippagePips.coerceIn(0.0, 100.0),
            equityPoints = record.equityPoints.take(120),
            createdAt = System.currentTimeMillis()
        )
        dao.upsertBacktest(sanitized)
        id
    }

    suspend fun clearAllBacktests(): Result<Unit> = runDb {
        dao.deleteAllBacktests()
    }

    // ---- Notes / Research Journal ----

    suspend fun saveNote(note: ResearchNote, isNew: Boolean): Result<String> = runDb {
        val now = System.currentTimeMillis()
        val id = if (isNew || note.id.isBlank()) UUID.randomUUID().toString() else note.id
        val existingCreatedAt = if (isNew || note.id.isBlank()) now else {
            dao.getNoteById(id)?.createdAt ?: note.createdAt.takeIf { it > 0L } ?: now
        }
        val sanitized = note.copy(
            id = id,
            title = note.title.trim().ifEmpty { "Research Note" }.take(120),
            content = note.content.take(15000),
            pairTag = note.pairTag.take(20),
            attachedImageUri = note.attachedImageUri?.take(500),
            alignment = note.alignment.takeIf { it in listOf("LEFT", "CENTER", "RIGHT") } ?: "LEFT",
            createdAt = existingCreatedAt,
            updatedAt = now
        )
        dao.upsertNote(sanitized)
        id
    }

    suspend fun deleteNote(noteId: String): Result<Unit> = runDb {
        require(noteId.isNotBlank())
        dao.deleteNoteById(noteId)
    }

    // ---- Risk Config ----

    suspend fun saveRiskConfig(config: RiskConfig): Result<Unit> = runDb {
        dao.upsertRiskConfig(
            config.copy(
                id = "current",
                positionSizePct = config.positionSizePct.coerceIn(0.1, 10.0),
                riskPerTradePct = config.riskPerTradePct.coerceIn(0.1, 10.0),
                stopLossPips = config.stopLossPips.coerceIn(1.0, 1000.0),
                takeProfitPips = config.takeProfitPips.coerceIn(1.0, 3000.0),
                dailyLossLimitPct = config.dailyLossLimitPct.coerceIn(0.5, 20.0),
                maxOpenPositions = config.maxOpenPositions.coerceIn(1L, 20L),
                maxDrawdownPct = config.maxDrawdownPct.coerceIn(1.0, 50.0),
                maxConsecutiveLosses = config.maxConsecutiveLosses.coerceIn(1L, 20L),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // ---- Sketches & Code Files ----

    suspend fun saveSketchMetadata(title: String, pair: String, timeframe: String, count: Int): Result<String> = runDb {
        val id = UUID.randomUUID().toString()
        dao.upsertSketch(
            ChartSketch(
                id = id,
                title = title.trim().ifEmpty { "Chart Sketch" }.take(100),
                pair = pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD",
                timeframe = timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15",
                annotationCount = count.coerceIn(0, 2000).toLong(),
                createdAt = System.currentTimeMillis()
            )
        )
        id
    }

    suspend fun saveCodeFile(file: CodeFile, isNew: Boolean): Result<String> = runDb {
        val id = if (isNew || file.id.isBlank()) UUID.randomUUID().toString() else file.id
        dao.upsertCodeFile(
            file.copy(
                id = id,
                folder = file.folder.trim().take(80),
                name = file.name.trim().ifEmpty { "script.py" }.take(80),
                language = file.language.trim().ifEmpty { "Python" }.take(30),
                content = file.content.take(30000),
                updatedAt = System.currentTimeMillis()
            )
        )
        id
    }

    suspend fun deleteCodeFile(fileId: String): Result<Unit> = runDb {
        require(fileId.isNotBlank())
        dao.deleteCodeFileById(fileId)
    }

    private inline fun <T> runDb(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
