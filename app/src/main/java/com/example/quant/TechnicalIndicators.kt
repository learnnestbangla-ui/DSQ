package com.example.quant

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class MacdSeries(
    val macd: List<Double>,
    val signal: List<Double>,
    val histogram: List<Double>
)

data class BollingerBands(
    val upper: List<Double>,
    val middle: List<Double>,
    val lower: List<Double>
)

data class MarketInsightsSummary(
    val trend: String,
    val momentum: String,
    val support: Double,
    val resistance: Double,
    val volatilityLabel: String,
    val structureTag: String,
    val rsiLast: Double,
    val emaFastLast: Double,
    val emaSlowLast: Double,
    val macdHistLast: Double,
    val atrLast: Double,
    val adxLast: Double = 0.0,
    val condition: String,
    val scoreOutOf100: Int,
    val bulletInsights: List<String>
)

object TechnicalIndicators {

    fun sma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val safePeriod = period.coerceAtLeast(1)
        val out = MutableList(values.size) { values.first() }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= safePeriod) sum -= values[i - safePeriod]
            val denom = (i + 1).coerceAtMost(safePeriod)
            out[i] = sum / denom
        }
        return out
    }

    fun ema(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val safePeriod = period.coerceAtLeast(1)
        val k = 2.0 / (safePeriod + 1.0)
        val out = ArrayList<Double>(values.size)
        var prev = values.first()
        out.add(prev)
        for (i in 1 until values.size) {
            val next = values[i] * k + prev * (1.0 - k)
            out.add(next)
            prev = next
        }
        return out
    }

    fun rsi(closes: List<Double>, period: Int = 14): List<Double> {
        if (closes.size < 2) return List(closes.size) { 50.0 }
        val safePeriod = period.coerceAtLeast(1)
        val out = MutableList(closes.size) { 50.0 }
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1 until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) -diff else 0.0
            if (i <= safePeriod) {
                avgGain += gain / safePeriod
                avgLoss += loss / safePeriod
            } else {
                avgGain = (avgGain * (safePeriod - 1) + gain) / safePeriod
                avgLoss = (avgLoss * (safePeriod - 1) + loss) / safePeriod
            }
            out[i] = when {
                avgGain == 0.0 && avgLoss == 0.0 -> 50.0
                avgLoss == 0.0 -> 100.0
                else -> {
                    val rs = avgGain / avgLoss
                    (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
                }
            }
        }
        return out
    }

    fun macd(closes: List<Double>, fast: Int = 12, slow: Int = 26, signalPeriod: Int = 9): MacdSeries {
        if (closes.isEmpty()) return MacdSeries(emptyList(), emptyList(), emptyList())
        val emaFast = ema(closes, fast)
        val emaSlow = ema(closes, slow)
        val macdLine = closes.indices.map { emaFast[it] - emaSlow[it] }
        val signalLine = ema(macdLine, signalPeriod)
        val hist = closes.indices.map { macdLine[it] - signalLine[it] }
        return MacdSeries(macdLine, signalLine, hist)
    }

    fun atr(candles: List<Candle>, period: Int = 14): List<Double> {
        if (candles.isEmpty()) return emptyList()
        val tr = ArrayList<Double>(candles.size)
        tr.add(candles.first().high - candles.first().low)
        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prevClose = candles[i - 1].close
            val trueRange = max(
                cur.high - cur.low,
                max(abs(cur.high - prevClose), abs(cur.low - prevClose))
            )
            tr.add(trueRange)
        }
        return ema(tr, period.coerceAtLeast(1))
    }

    /**
     * Wilder-smoothed Average Directional Index (ADX), measuring trend strength from 0..100.
     */
    fun adx(candles: List<Candle>, period: Int = 14): List<Double> {
        if (candles.size < 2) return List(candles.size) { 0.0 }
        val safePeriod = period.coerceAtLeast(1)
        val plusDm = DoubleArray(candles.size)
        val minusDm = DoubleArray(candles.size)
        val tr = DoubleArray(candles.size)
        tr[0] = (candles[0].high - candles[0].low).coerceAtLeast(0.0)

        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prev = candles[i - 1]
            val upMove = cur.high - prev.high
            val downMove = prev.low - cur.low
            plusDm[i] = if (upMove > downMove && upMove > 0.0) upMove else 0.0
            minusDm[i] = if (downMove > upMove && downMove > 0.0) downMove else 0.0
            tr[i] = max(
                cur.high - cur.low,
                max(abs(cur.high - prev.close), abs(cur.low - prev.close))
            ).coerceAtLeast(0.0)
        }

        val dx = MutableList(candles.size) { 0.0 }
        var smTr = 0.0
        var smPlus = 0.0
        var smMinus = 0.0

        for (i in 1 until candles.size) {
            if (i <= safePeriod) {
                smTr += tr[i]
                smPlus += plusDm[i]
                smMinus += minusDm[i]
            } else {
                smTr = smTr - (smTr / safePeriod) + tr[i]
                smPlus = smPlus - (smPlus / safePeriod) + plusDm[i]
                smMinus = smMinus - (smMinus / safePeriod) + minusDm[i]
            }
            if (smTr > 1e-12) {
                val pdi = 100.0 * (smPlus / smTr)
                val mdi = 100.0 * (smMinus / smTr)
                val sumDi = pdi + mdi
                dx[i] = if (sumDi > 1e-12) (100.0 * abs(pdi - mdi) / sumDi).coerceIn(0.0, 100.0) else 0.0
            }
        }

        val adxOut = MutableList(candles.size) { 0.0 }
        var prevAdx = 0.0
        for (i in 1 until candles.size) {
            prevAdx = if (i <= safePeriod) {
                dx.subList(1, i + 1).average()
            } else {
                ((prevAdx * (safePeriod - 1)) + dx[i]) / safePeriod
            }
            adxOut[i] = prevAdx.coerceIn(0.0, 100.0)
        }
        return adxOut
    }

    fun bollingerBands(closes: List<Double>, period: Int = 20, mult: Double = 2.0): BollingerBands {
        val mid = sma(closes, period)
        val upper = ArrayList<Double>(closes.size)
        val lower = ArrayList<Double>(closes.size)
        for (i in closes.indices) {
            val start = (i - period + 1).coerceAtLeast(0)
            val window = closes.subList(start, i + 1)
            val mean = mid[i]
            val variance = window.map { (it - mean) * (it - mean) }.average()
            val std = sqrt(variance)
            upper.add(mean + mult * std)
            lower.add(mean - mult * std)
        }
        return BollingerBands(upper, mid, lower)
    }

    fun supportResistance(candles: List<Candle>, lookback: Int = 30): Pair<Double, Double> {
        val window = candles.takeLast(lookback.coerceAtMost(candles.size))
        val support = window.minOf { it.low }
        val resistance = window.maxOf { it.high }
        return support to resistance
    }

    fun detectMarketStructure(candles: List<Candle>): String {
        if (candles.size < 20) return "Forming Structure"
        val firstHalf = candles.subList(candles.size - 20, candles.size - 10)
        val secondHalf = candles.takeLast(10)
        val hh = secondHalf.maxOf { it.high } > firstHalf.maxOf { it.high }
        val hl = secondHalf.minOf { it.low } > firstHalf.minOf { it.low }
        val lh = secondHalf.maxOf { it.high } < firstHalf.maxOf { it.high }
        val ll = secondHalf.minOf { it.low } < firstHalf.minOf { it.low }
        return when {
            hh && hl -> "Higher Highs / Higher Lows (BOS Bullish)"
            lh && ll -> "Lower Highs / Lower Lows (BOS Bearish)"
            hh && ll -> "Volatility Expansion (ChoCH Risk)"
            else -> "Ranging Consolidation"
        }
    }

    fun analyzeSnapshot(snapshot: MarketSnapshot): MarketInsightsSummary {
        if (snapshot.candles.isEmpty()) {
            return MarketInsightsSummary(
                trend = "No Data",
                momentum = "Neutral Momentum",
                support = 0.0,
                resistance = 0.0,
                volatilityLabel = "Unknown",
                structureTag = "Insufficient Data",
                rsiLast = 50.0,
                emaFastLast = 0.0,
                emaSlowLast = 0.0,
                macdHistLast = 0.0,
                atrLast = 0.0,
                adxLast = 0.0,
                condition = "Ranging",
                scoreOutOf100 = 50,
                bulletInsights = listOf("No candle data available for analysis.")
            )
        }
        val closes = snapshot.candles.map { it.close }
        val ema20 = ema(closes, 20)
        val ema50 = ema(closes, 50)
        val rsi14 = rsi(closes, 14)
        val macdSeries = macd(closes)
        val atr14 = atr(snapshot.candles, 14)
        val adx14 = adx(snapshot.candles, 14)
        val (support, resistance) = supportResistance(snapshot.candles, 32)
        val structure = detectMarketStructure(snapshot.candles)

        val lastPrice = closes.last()
        val eFast = ema20.last()
        val eSlow = ema50.last()
        val rLast = rsi14.last()
        val mHist = macdSeries.histogram.last()
        val aLast = atr14.last()
        val aMean = atr14.takeLast(40).average().coerceAtLeast(1e-9)
        val volRatio = aLast / aMean

        val trend = when {
            eFast > eSlow && lastPrice > eFast -> "Bullish Uptrend"
            eFast < eSlow && lastPrice < eFast -> "Bearish Downtrend"
            else -> "Sideways / Transition"
        }

        val momentum = when {
            rLast > 62 && mHist > 0 -> "Strong Bullish"
            rLast > 52 && mHist >= 0 -> "Moderate Bullish"
            rLast < 38 && mHist < 0 -> "Strong Bearish"
            rLast < 48 && mHist <= 0 -> "Moderate Bearish"
            else -> "Neutral Momentum"
        }

        val volLabel = when {
            volRatio > 1.25 -> "High Volatility"
            volRatio < 0.78 -> "Low Volatility"
            else -> "Normal Volatility"
        }

        val condition = when {
            volRatio > 1.35 -> "Breakout / High Vol"
            eFast > eSlow && rLast > 52 -> "Trending Up"
            eFast < eSlow && rLast < 48 -> "Trending Down"
            else -> "Ranging"
        }

        // Heuristic indicator alignment score (0..95), honestly labeled as indicator confluence
        var confluence = 50
        if (eFast > eSlow) confluence += 14 else confluence -= 14
        if (lastPrice > eFast) confluence += 8 else confluence -= 8
        if (rLast in 52.0..72.0) confluence += 10
        if (rLast in 28.0..48.0) confluence -= 10
        if (mHist > 0) confluence += 8 else confluence -= 8
        val score = (if (confluence >= 50) confluence else 100 - confluence).coerceIn(50, 94)

        val adxLast = adx14.lastOrNull() ?: 0.0
        val fmtSup = MarketDataEngine.formatPrice(snapshot.pair, support)
        val fmtRes = MarketDataEngine.formatPrice(snapshot.pair, resistance)
        val bullets = listOf(
            if (trend.startsWith("Bullish")) "Uptrend holds above support $fmtSup"
            else if (trend.startsWith("Bearish")) "Downtrend pressured below $fmtRes"
            else "Price consolidating between $fmtSup and $fmtRes",
            "$momentum momentum in ${snapshot.timeframe} (RSI ${String.format(Locale.US, "%.1f", rLast)}, ADX ${String.format(Locale.US, "%.1f", adxLast)})",
            "Key resistance: $fmtRes · Support: $fmtSup"
        )

        return MarketInsightsSummary(
            trend = trend,
            momentum = momentum,
            support = support,
            resistance = resistance,
            volatilityLabel = volLabel,
            structureTag = structure,
            rsiLast = rLast,
            emaFastLast = eFast,
            emaSlowLast = eSlow,
            macdHistLast = mHist,
            atrLast = aLast,
            adxLast = adxLast,
            condition = condition,
            scoreOutOf100 = score,
            bulletInsights = bullets
        )
    }
}
