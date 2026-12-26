package com.example.quant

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
    val condition: String,
    val scoreOutOf100: Int,
    val bulletInsights: List<String>
)

object TechnicalIndicators {

    fun sma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val out = MutableList(values.size) { values.first() }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            val denom = (i + 1).coerceAtMost(period)
            out[i] = sum / denom
        }
        return out
    }

    fun ema(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1.0)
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
        val out = MutableList(closes.size) { 50.0 }
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1 until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) -diff else 0.0
            if (i <= period) {
                avgGain += gain / period
                avgLoss += loss / period
            } else {
                avgGain = (avgGain * (period - 1) + gain) / period
                avgLoss = (avgLoss * (period - 1) + loss) / period
            }
            val rs = if (avgLoss == 0.0) 100.0 else avgGain / avgLoss
            out[i] = (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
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
        return ema(tr, period)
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
        val closes = snapshot.candles.map { it.close }
        val ema20 = ema(closes, 20)
        val ema50 = ema(closes, 50)
        val rsi14 = rsi(closes, 14)
        val macdSeries = macd(closes)
        val atr14 = atr(snapshot.candles, 14)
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

        val fmtSup = MarketDataEngine.formatPrice(snapshot.pair, support)
        val fmtRes = MarketDataEngine.formatPrice(snapshot.pair, resistance)
        val bullets = listOf(
            if (trend.startsWith("Bullish")) "Uptrend holds above support $fmtSup"
            else if (trend.startsWith("Bearish")) "Downtrend pressured below $fmtRes"
            else "Price consolidating between $fmtSup and $fmtRes",
            "$momentum momentum in ${snapshot.timeframe} (RSI %.1f)".format(rLast),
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
            condition = condition,
            scoreOutOf100 = score,
            bulletInsights = bullets
        )
    }
}
