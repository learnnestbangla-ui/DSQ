package com.example.quant

import com.example.data.BacktestRecord
import com.example.data.Strategy
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class SimulatedTrade(
    val index: Int,
    val direction: String,
    val entryPrice: Double,
    val exitPrice: Double,
    val pnlPct: Double,
    val barsHeld: Int,
    val exitReason: String
)

data class BacktestOutput(
    val record: BacktestRecord,
    val trades: List<SimulatedTrade>,
    val monthlyReturnsPct: List<Pair<String, Double>>,
    val inSampleReturnPct: Double,
    val outOfSampleReturnPct: Double,
    val limitationsNote: String
)

object BacktestEngine {

    /**
     * Event-driven historical simulation with spread, slippage, SL/TP, and risk sizing.
     * Avoids look-ahead bias by evaluating signals strictly on bar close i-1 and entering at open i.
     */
    fun runBacktest(
        strategy: Strategy,
        snapshot: MarketSnapshot,
        periodLabel: String,
        riskPerTradePct: Double = 1.0,
        slippagePips: Double = 0.4,
        commissionPctPerRoundTrip: Double = 0.04
    ): BacktestOutput {
        val candles = snapshot.candles
        val closes = candles.map { it.close }
        val pip = snapshot.pipSize
        val spreadPips = MarketDataEngine.spreadPipsFor(snapshot.pair)
        val costPrice = (spreadPips + slippagePips) * pip

        val emaFast = TechnicalIndicators.ema(closes, 12)
        val emaSlow = TechnicalIndicators.ema(closes, 26)
        val rsi = TechnicalIndicators.rsi(closes, 14)
        val macd = TechnicalIndicators.macd(closes)
        val bb = TechnicalIndicators.bollingerBands(closes, 20, 2.0)

        val slDist = (strategy.stopLossPips.coerceAtLeast(5.0)) * pip
        val tpDist = (strategy.takeProfitPips.coerceAtLeast(5.0)) * pip
        val riskFraction = (riskPerTradePct / 100.0).coerceIn(0.002, 0.05)

        var equity = 10000.0
        var peak = equity
        var maxDdPct = 0.0
        val equityCurve = mutableListOf(equity)
        val trades = mutableListOf<SimulatedTrade>()
        val returns = mutableListOf<Double>()

        var inPosition = false
        var dir = 0 // 1 long, -1 short
        var entry = 0.0
        var entryBar = 0

        if (candles.size < 35) {
            return BacktestOutput(
                record = BacktestRecord(
                    strategyId = strategy.id.ifBlank { "local_strat" },
                    strategyName = strategy.name,
                    pair = snapshot.pair,
                    timeframe = snapshot.timeframe,
                    periodLabel = periodLabel,
                    dataSource = snapshot.dataSource,
                    spreadPips = spreadPips,
                    slippagePips = slippagePips,
                    equityPoints = listOf(10000.0, 10000.0)
                ),
                trades = emptyList(),
                monthlyReturnsPct = listOf("P1", "P2", "P3", "P4", "P5", "P6").map { it to 0.0 },
                inSampleReturnPct = 0.0,
                outOfSampleReturnPct = 0.0,
                limitationsNote = "Insufficient bars (${candles.size}); at least 35 candles are required to run a backtest."
            )
        }

        val startIdx = 30.coerceAtMost(candles.size - 1)
        val splitIdx = (candles.size * 0.65).toInt().coerceIn(startIdx, candles.lastIndex)
        var equityAtSplit = equity

        for (i in startIdx until candles.size) {
            val bar = candles[i]
            if (i == splitIdx) equityAtSplit = equity

            if (inPosition) {
                var exitPrice: Double? = null
                var reason = ""
                if (dir == 1) {
                    if (bar.low <= entry - slDist) {
                        exitPrice = entry - slDist
                        reason = "Stop Loss"
                    } else if (bar.high >= entry + tpDist) {
                        exitPrice = entry + tpDist
                        reason = "Take Profit"
                    }
                } else {
                    if (bar.high >= entry + slDist) {
                        exitPrice = entry + slDist
                        reason = "Stop Loss"
                    } else if (bar.low <= entry - tpDist) {
                        exitPrice = entry - tpDist
                        reason = "Take Profit"
                    }
                }

                if (exitPrice == null && i - entryBar >= 24) {
                    exitPrice = bar.close
                    reason = "Time Exit"
                }

                if (exitPrice != null) {
                    // Entry already absorbed 0.5 * costPrice adversely; exit absorbs the remaining 0.5 * costPrice.
                    val rawMove = (exitPrice - entry) * dir - (costPrice * 0.5)
                    val rMultiple = (rawMove / slDist).coerceIn(-1.5, 4.0)
                    val tradeRetPct = rMultiple * (riskFraction * 100.0) - commissionPctPerRoundTrip
                    equity *= (1.0 + tradeRetPct / 100.0)
                    if (equity > peak) peak = equity
                    val dd = ((equity - peak) / peak) * 100.0
                    if (dd < maxDdPct) maxDdPct = dd

                    returns.add(tradeRetPct)
                    trades.add(
                        SimulatedTrade(
                            index = trades.size + 1,
                            direction = if (dir == 1) "BUY" else "SELL",
                            entryPrice = entry,
                            exitPrice = exitPrice,
                            pnlPct = tradeRetPct,
                            barsHeld = i - entryBar,
                            exitReason = reason
                        )
                    )
                    equityCurve.add(equity)
                    inPosition = false
                }
            } else {
                // Strictly prior-bar (i-1) signals -> zero look-ahead bias
                val p = i - 1
                val p2 = (i - 2).coerceAtLeast(0)
                val signalDir = when {
                    strategy.name.contains("Mean Reversion", true) -> when {
                        closes[p] < bb.lower[p] && rsi[p] < 38 -> 1
                        closes[p] > bb.upper[p] && rsi[p] > 62 -> -1
                        else -> 0
                    }
                    strategy.name.contains("Breakout", true) -> {
                        val lookStart = (p - 12).coerceAtLeast(0)
                        val hi = candles.subList(lookStart, p).maxOfOrNull { it.high } ?: closes[p]
                        val lo = candles.subList(lookStart, p).minOfOrNull { it.low } ?: closes[p]
                        when {
                            closes[p] > hi -> 1
                            closes[p] < lo -> -1
                            else -> 0
                        }
                    }
                    strategy.name.contains("MACD", true) || strategy.name.contains("Adaptive", true) -> when {
                        macd.histogram[p] > 0 && macd.histogram[p2] <= 0 && rsi[p] > 48 -> 1
                        macd.histogram[p] < 0 && macd.histogram[p2] >= 0 && rsi[p] < 52 -> -1
                        else -> 0
                    }
                    else -> when {
                        emaFast[p] > emaSlow[p] && rsi[p] in 48.0..72.0 && closes[p] > emaFast[p] && emaFast[p2] <= emaSlow[p2] -> 1
                        emaFast[p] < emaSlow[p] && rsi[p] in 28.0..52.0 && closes[p] < emaFast[p] && emaFast[p2] >= emaSlow[p2] -> -1
                        else -> 0
                    }
                }

                if (signalDir != 0) {
                    inPosition = true
                    dir = signalDir
                    entry = bar.open + (if (signalDir == 1) costPrice * 0.5 else -costPrice * 0.5)
                    entryBar = i
                }
            }
        }

        val totalTrades = trades.size
        val wins = trades.filter { it.pnlPct > 0 }
        val losses = trades.filter { it.pnlPct <= 0 }
        val winRate = if (totalTrades > 0) (wins.size.toDouble() / totalTrades) * 100.0 else 0.0
        val grossWin = wins.sumOf { it.pnlPct }
        val grossLoss = abs(losses.sumOf { it.pnlPct })
        val profitFactor = if (grossLoss > 0.0) grossWin / grossLoss else if (grossWin > 0) 9.99 else 0.0
        val avgWin = if (wins.isNotEmpty()) wins.map { it.pnlPct }.average() else 0.0
        val avgLoss = if (losses.isNotEmpty()) losses.map { it.pnlPct }.average() else 0.0
        val expectancy = if (totalTrades > 0) returns.average() else 0.0

        val meanRet = if (returns.isNotEmpty()) returns.average() else 0.0
        val stdRet = if (returns.size > 1) {
            sqrt(returns.map { (it - meanRet) * (it - meanRet) }.average())
        } else 0.0
        val sharpe = if (stdRet > 0) (meanRet / stdRet) * sqrt(totalTrades.toDouble().coerceAtLeast(1.0)) else 0.0

        val downside = returns.filter { it < 0 }
        val downStd = if (downside.size > 1) {
            sqrt(downside.map { it * it }.average())
        } else 0.0
        val sortino = if (downStd > 0) (meanRet / downStd) * sqrt(totalTrades.toDouble().coerceAtLeast(1.0)) else 0.0

        var maxConsecLoss = 0
        var curConsec = 0
        for (t in trades) {
            if (t.pnlPct <= 0) {
                curConsec++
                maxConsecLoss = max(maxConsecLoss, curConsec)
            } else {
                curConsec = 0
            }
        }

        val totalReturnPct = ((equity - 10000.0) / 10000.0) * 100.0
        val inSamplePct = ((equityAtSplit - 10000.0) / 10000.0) * 100.0
        val oosPct = if (equityAtSplit > 0) ((equity - equityAtSplit) / equityAtSplit) * 100.0 else 0.0

        // Downsample equity curve safely under 60 points for smooth low-RAM Canvas rendering
        val sampledCurve = downsample(equityCurve, 60)

        // Bucket trades into 6 chronological period slices
        val labels = if (periodLabel.contains("6 Months")) listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        else listOf("P1", "P2", "P3", "P4", "P5", "P6")
        val monthly = labels.mapIndexed { idx, label ->
            if (trades.isEmpty()) label to 0.0
            else {
                val start = (idx * trades.size) / labels.size
                val end = ((idx + 1) * trades.size) / labels.size
                val slice = if (end > start) trades.subList(start, end) else emptyList()
                label to slice.sumOf { it.pnlPct }
            }
        }

        val record = BacktestRecord(
            strategyId = strategy.id.ifBlank { "local_strat" },
            strategyName = strategy.name,
            pair = snapshot.pair,
            timeframe = snapshot.timeframe,
            periodLabel = periodLabel,
            dataSource = snapshot.dataSource,
            totalReturnPct = totalReturnPct,
            winRatePct = winRate,
            profitFactor = profitFactor,
            maxDrawdownPct = maxDdPct,
            sharpeRatio = sharpe,
            sortinoRatio = sortino,
            expectancyPct = expectancy,
            avgWinPct = avgWin,
            avgLossPct = avgLoss,
            totalTrades = totalTrades.toLong(),
            winningTrades = wins.size.toLong(),
            losingTrades = losses.size.toLong(),
            maxConsecutiveLosses = maxConsecLoss.toLong(),
            spreadPips = spreadPips,
            slippagePips = slippagePips,
            equityPoints = sampledCurve
        )

        return BacktestOutput(
            record = record,
            trades = trades,
            monthlyReturnsPct = monthly,
            inSampleReturnPct = inSamplePct,
            outOfSampleReturnPct = oosPct,
            limitationsNote = "Simulated on ${candles.size} ${snapshot.timeframe} bars (${snapshot.dataSource}). Includes $spreadPips pip spread, $slippagePips pip slippage, and ${commissionPctPerRoundTrip}% round-trip fee. Past simulation does not guarantee live performance."
        )
    }

    private fun downsample(list: List<Double>, maxPoints: Int): List<Double> {
        if (list.size <= maxPoints) return list
        val step = (list.size - 1).toDouble() / (maxPoints - 1)
        return (0 until maxPoints).map { i ->
            list[(i * step).toInt().coerceIn(0, list.lastIndex)]
        }
    }
}
