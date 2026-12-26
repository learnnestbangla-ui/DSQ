package com.example.data

import android.content.Context
import com.example.R
import com.example.quant.CodeTemplates
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DmqsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud research data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.unwrapFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operation, path)
        }
        throw error
    }

    // ---- Observations ----

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeStrategies(uid: String): Flow<List<Strategy>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/strategies"
        emitAll(
            userDoc(uid).collection("strategies").snapshots()
                .map { snap ->
                    snap.toObjects(Strategy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSignals(uid: String): Flow<List<TradingSignal>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/signals"
        emitAll(
            userDoc(uid).collection("signals").snapshots()
                .map { snap ->
                    snap.toObjects(TradingSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBacktests(uid: String): Flow<List<BacktestRecord>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/backtests"
        emitAll(
            userDoc(uid).collection("backtests").snapshots()
                .map { snap ->
                    snap.toObjects(BacktestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotes(uid: String): Flow<List<ResearchNote>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/notes"
        emitAll(
            userDoc(uid).collection("notes").snapshots()
                .map { snap ->
                    snap.toObjects(ResearchNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeRiskConfig(uid: String): Flow<RiskConfig?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/riskConfig/current"
        emitAll(
            userDoc(uid).collection("riskConfig").document("current").snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(RiskConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeSketches(uid: String): Flow<List<ChartSketch>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/sketches"
        emitAll(
            userDoc(uid).collection("sketches").snapshots()
                .map { snap ->
                    snap.toObjects(ChartSketch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCodeFiles(uid: String): Flow<List<CodeFile>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/codeFiles"
        emitAll(
            userDoc(uid).collection("codeFiles").snapshots()
                .map { snap ->
                    snap.toObjects(CodeFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { "${it.folder}/${it.name}" }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // ---- Initial Seed (Idempotent) ----

    suspend fun ensureDefaultsInitialized(displayName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val profileSnap = userDoc(uid).get().await()
            if (!profileSnap.exists()) {
                val safeName = displayName.trim().ifEmpty { "Trader" }.take(60)
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "themeMode" to "LIGHT",
                        "signalAlertsEnabled" to true,
                        "researchSummaryEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val riskRef = userDoc(uid).collection("riskConfig").document("current")
            if (!riskRef.get().await().exists()) {
                riskRef.set(
                    mapOf(
                        "userId" to uid,
                        "positionSizePct" to 1.0,
                        "riskPerTradePct" to 1.0,
                        "stopLossPips" to 30.0,
                        "takeProfitPips" to 60.0,
                        "dailyLossLimitPct" to 3.0,
                        "maxOpenPositions" to 3,
                        "maxDrawdownPct" to 10.0,
                        "maxConsecutiveLosses" to 4,
                        "emergencyLocked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val stratSnap = userDoc(uid).collection("strategies").limit(1).get().await()
            if (stratSnap.isEmpty) {
                seedInitialStrategies(uid)
            }

            val codeSnap = userDoc(uid).collection("codeFiles").limit(1).get().await()
            if (codeSnap.isEmpty) {
                seedInitialCodeFiles(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialStrategies(uid: String) {
        val defaults = listOf(
            mapOf(
                "userId" to uid,
                "name" to "Trend Following",
                "subtitle" to "EMA + RSI Strategy",
                "category" to "POPULAR",
                "indicators" to listOf("EMA 20", "EMA 50", "RSI 14"),
                "entryCondition" to "EMA 20 crosses above EMA 50 with RSI between 48 and 70",
                "exitCondition" to "Opposite EMA cross or SL/TP hit",
                "stopLossPips" to 25.0,
                "takeProfitPips" to 50.0,
                "timeframe" to "M15",
                "pair" to "EUR/USD",
                "tested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "name" to "Breakout Strategy",
                "subtitle" to "Support & Resistance",
                "category" to "POPULAR",
                "indicators" to listOf("S&R Pivots", "ATR 14", "ADX 14"),
                "entryCondition" to "Close breaks 20-bar range with ATR expansion",
                "exitCondition" to "Fixed 1:2 RR or close back inside structure",
                "stopLossPips" to 30.0,
                "takeProfitPips" to 60.0,
                "timeframe" to "H1",
                "pair" to "GBP/USD",
                "tested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "name" to "Mean Reversion",
                "subtitle" to "Bollinger Bands",
                "category" to "POPULAR",
                "indicators" to listOf("Bollinger 20", "RSI 14"),
                "entryCondition" to "Price closes outside band with RSI < 32 or > 68",
                "exitCondition" to "Mean touch at middle band or SL/TP",
                "stopLossPips" to 20.0,
                "takeProfitPips" to 35.0,
                "timeframe" to "M15",
                "pair" to "EUR/USD",
                "tested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "name" to "AI Adaptive Strategy",
                "subtitle" to "Regime Filter + Momentum",
                "category" to "AI_IDEAS",
                "indicators" to listOf("EMA 20", "MACD 12-26-9", "RSI 14", "ATR 14"),
                "entryCondition" to "Trend regime + MACD histogram shift + AI confluence",
                "exitCondition" to "Volatility-adjusted trailing SL or 1:2 RR",
                "stopLossPips" to 35.0,
                "takeProfitPips" to 70.0,
                "timeframe" to "M15",
                "pair" to "XAU/USD",
                "tested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        defaults.forEachIndexed { idx, payload ->
            userDoc(uid).collection("strategies").document("seed_strat_$idx").set(payload).await()
        }
    }

    private suspend fun seedInitialCodeFiles(uid: String) {
        CodeTemplates.defaultFiles().forEachIndexed { idx, file ->
            userDoc(uid).collection("codeFiles").document("seed_file_$idx").set(
                mapOf(
                    "userId" to uid,
                    "folder" to file.folder,
                    "name" to file.name,
                    "language" to file.language,
                    "content" to file.content.take(30000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // ---- Profile & Settings ----

    suspend fun updateProfile(
        displayName: String? = null,
        themeMode: String? = null,
        signalAlertsEnabled: Boolean? = null,
        researchSummaryEnabled: Boolean? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.let { updates["displayName"] = it.trim().ifEmpty { "Trader" }.take(60) }
            themeMode?.let { if (it in listOf("SYSTEM", "LIGHT", "DARK")) updates["themeMode"] = it }
            signalAlertsEnabled?.let { updates["signalAlertsEnabled"] = it }
            researchSummaryEnabled?.let { updates["researchSummaryEnabled"] = it }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Strategies ----

    suspend fun saveStrategy(strategy: Strategy, isNew: Boolean): Result<String> {
        var path = "users/strategies"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("strategies")
            val docRef = if (isNew || strategy.id.isBlank()) col.document() else col.document(strategy.id)
            path = docRef.path
            val base = mutableMapOf<String, Any?>(
                "name" to strategy.name.trim().ifEmpty { "Untitled Strategy" }.take(80),
                "subtitle" to strategy.subtitle.trim().take(120),
                "category" to strategy.category.takeIf { it in listOf("POPULAR", "CUSTOM", "AI_IDEAS") }.orEmpty().ifEmpty { "CUSTOM" },
                "indicators" to strategy.indicators.take(10),
                "entryCondition" to strategy.entryCondition.take(500),
                "exitCondition" to strategy.exitCondition.take(500),
                "stopLossPips" to strategy.stopLossPips.coerceIn(1.0, 2000.0),
                "takeProfitPips" to strategy.takeProfitPips.coerceIn(1.0, 5000.0),
                "timeframe" to (strategy.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15"),
                "pair" to (strategy.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD"),
                "tested" to strategy.tested,
                "lastReturnPct" to strategy.lastReturnPct,
                "lastWinRatePct" to strategy.lastWinRatePct,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew || strategy.id.isBlank()) {
                base["userId"] = uid
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base.filterValues { it != null }).await()
            } else {
                docRef.update(base.filterValues { it != null }).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markStrategyTested(strategyId: String, returnPct: Double, winRatePct: Double): Result<Unit> {
        var path = "users/strategies/$strategyId"
        return try {
            val uid = requireUserId()
            if (strategyId.isBlank()) return Result.success(Unit)
            val docRef = userDoc(uid).collection("strategies").document(strategyId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "tested" to true,
                    "lastReturnPct" to returnPct.coerceIn(-100.0, 10000.0),
                    "lastWinRatePct" to winRatePct.coerceIn(0.0, 100.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStrategy(strategyId: String): Result<Unit> =
        deleteDoc("strategies", strategyId)

    // ---- Signals ----

    suspend fun addSignal(signal: TradingSignal): Result<String> {
        var path = "users/signals"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("signals").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "pair" to (signal.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD"),
                "timeframe" to (signal.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15"),
                "action" to (signal.action.takeIf { it in listOf("BUY", "SELL", "NO_TRADE") } ?: "NO_TRADE"),
                "marketCondition" to signal.marketCondition.take(80),
                "confidence" to signal.confidence.coerceIn(0L, 100L),
                "entryPrice" to signal.entryPrice.coerceAtLeast(0.0),
                "stopLoss" to signal.stopLoss.coerceAtLeast(0.0),
                "takeProfit" to signal.takeProfit.coerceAtLeast(0.0),
                "riskReward" to signal.riskReward.take(20),
                "reasoning" to signal.reasoning.take(2000),
                "supportingEvidence" to signal.supportingEvidence.take(12),
                "reasonsAgainst" to signal.reasonsAgainst.take(12),
                "dataSource" to (signal.dataSource.takeIf { it in listOf("SIMULATED_SAMPLE", "AI_ANALYSIS", "IMPORTED_CSV") } ?: "AI_ANALYSIS"),
                "archived" to signal.archived,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveSignal(signalId: String, archived: Boolean): Result<Unit> {
        var path = "users/signals/$signalId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("signals").document(signalId)
            path = docRef.path
            docRef.update("archived", archived).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSignal(signalId: String): Result<Unit> = deleteDoc("signals", signalId)

    // ---- Backtests ----

    suspend fun addBacktest(record: BacktestRecord): Result<String> {
        var path = "users/backtests"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("backtests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "strategyId" to record.strategyId.ifBlank { "custom" }.take(128),
                "strategyName" to record.strategyName.ifBlank { "Strategy" }.take(80),
                "pair" to (record.pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD"),
                "timeframe" to (record.timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15"),
                "periodLabel" to record.periodLabel.ifBlank { "Last 6 Months" }.take(60),
                "dataSource" to record.dataSource.ifBlank { "Simulated Historical Sample" }.take(80),
                "totalReturnPct" to record.totalReturnPct,
                "winRatePct" to record.winRatePct.coerceIn(0.0, 100.0),
                "profitFactor" to record.profitFactor.coerceAtLeast(0.0),
                "maxDrawdownPct" to record.maxDrawdownPct,
                "sharpeRatio" to record.sharpeRatio,
                "sortinoRatio" to record.sortinoRatio,
                "expectancyPct" to record.expectancyPct,
                "avgWinPct" to record.avgWinPct,
                "avgLossPct" to record.avgLossPct,
                "totalTrades" to record.totalTrades.coerceAtLeast(0L),
                "winningTrades" to record.winningTrades.coerceAtLeast(0L),
                "losingTrades" to record.losingTrades.coerceAtLeast(0L),
                "maxConsecutiveLosses" to record.maxConsecutiveLosses.coerceAtLeast(0L),
                "spreadPips" to record.spreadPips.coerceIn(0.0, 100.0),
                "slippagePips" to record.slippagePips.coerceIn(0.0, 100.0),
                "equityPoints" to record.equityPoints.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllBacktests(ids: List<String>): Result<Unit> = deleteBatch("backtests", ids)

    // ---- Notes / Research Journal ----

    suspend fun saveNote(note: ResearchNote, isNew: Boolean): Result<String> {
        var path = "users/notes"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("notes")
            val docRef = if (isNew || note.id.isBlank()) col.document() else col.document(note.id)
            path = docRef.path
            val data = mutableMapOf<String, Any?>(
                "title" to note.title.trim().ifEmpty { "Research Note" }.take(120),
                "content" to note.content.take(15000),
                "pairTag" to note.pairTag.take(20),
                "attachedImageUri" to note.attachedImageUri?.take(500),
                "boldEnabled" to note.boldEnabled,
                "italicEnabled" to note.italicEnabled,
                "underlineEnabled" to note.underlineEnabled,
                "alignment" to (note.alignment.takeIf { it in listOf("LEFT", "CENTER", "RIGHT") } ?: "LEFT"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew || note.id.isBlank()) {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data.filterValues { it != null }).await()
            } else {
                docRef.update(data.filterValues { it != null }).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> = deleteDoc("notes", noteId)

    // ---- Risk Config ----

    suspend fun saveRiskConfig(config: RiskConfig): Result<Unit> {
        var path = "users/riskConfig/current"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("riskConfig").document("current")
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "positionSizePct" to config.positionSizePct.coerceIn(0.1, 10.0),
                "riskPerTradePct" to config.riskPerTradePct.coerceIn(0.1, 10.0),
                "stopLossPips" to config.stopLossPips.coerceIn(1.0, 1000.0),
                "takeProfitPips" to config.takeProfitPips.coerceIn(1.0, 3000.0),
                "dailyLossLimitPct" to config.dailyLossLimitPct.coerceIn(0.5, 20.0),
                "maxOpenPositions" to config.maxOpenPositions.coerceIn(1L, 20L),
                "maxDrawdownPct" to config.maxDrawdownPct.coerceIn(1.0, 50.0),
                "maxConsecutiveLosses" to config.maxConsecutiveLosses.coerceIn(1L, 20L),
                "emergencyLocked" to config.emergencyLocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Sketches & Code Files ----

    suspend fun saveSketchMetadata(title: String, pair: String, timeframe: String, count: Int): Result<String> {
        var path = "users/sketches"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("sketches").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifEmpty { "Chart Sketch" }.take(100),
                    "pair" to (pair.takeIf { it in listOf("EUR/USD", "GBP/USD", "XAU/USD") } ?: "EUR/USD"),
                    "timeframe" to (timeframe.takeIf { it in listOf("M1", "M5", "M15", "H1") } ?: "M15"),
                    "annotationCount" to count.coerceIn(0, 2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCodeFile(file: CodeFile, isNew: Boolean): Result<String> {
        var path = "users/codeFiles"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("codeFiles")
            val docRef = if (isNew || file.id.isBlank()) col.document() else col.document(file.id)
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "folder" to file.folder.trim().take(80),
                "name" to file.name.trim().ifEmpty { "script.py" }.take(80),
                "language" to file.language.trim().ifEmpty { "Python" }.take(30),
                "content" to file.content.take(30000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCodeFile(fileId: String): Result<Unit> = deleteDoc("codeFiles", fileId)

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        var path = "users/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = userDoc(uid).collection(collection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteBatch(collection: String, ids: List<String>): Result<Unit> {
        var path = "users/$collection"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection(collection)
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
