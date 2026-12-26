package com.example.quant

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class Candle(
    val timestampEpochSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class MarketSnapshot(
    val pair: String,
    val timeframe: String,
    val candles: List<Candle>,
    val currentPrice: Double,
    val change: Double,
    val changePct: Double,
    val dataSource: String,
    val decimals: Int,
    val pipSize: Double,
    val validationReport: DataValidationReport
)

data class DataValidationReport(
    val totalCandles: Int,
    val duplicateTimestamps: Int,
    val invalidOhlcRows: Int,
    val nonPositivePrices: Int,
    val gapCount: Int
) {
    val clean: Boolean get() = duplicateTimestamps == 0 && invalidOhlcRows == 0 && nonPositivePrices == 0
}

object MarketDataEngine {
    val SUPPORTED_PAIRS = listOf("EUR/USD", "GBP/USD", "XAU/USD")
    val SUPPORTED_TIMEFRAMES = listOf("M1", "M5", "M15", "H1")

    private val customCandles = ConcurrentHashMap<String, List<Candle>>()

    fun decimalsFor(pair: String): Int = if (pair == "XAU/USD") 2 else 4
    fun pipSizeFor(pair: String): Double = if (pair == "XAU/USD") 0.10 else 0.0001
    fun spreadPipsFor(pair: String): Double = when (pair) {
        "EUR/USD" -> 1.0
        "GBP/USD" -> 1.4
        "XAU/USD" -> 2.5
        else -> 1.2
    }

    fun formatPrice(pair: String, price: Double): String {
        val decimals = decimalsFor(pair)
        val safe = if (price.isFinite()) price else 0.0
        return String.format(Locale.US, "%.${decimals}f", safe)
    }

    fun importCsvCandles(pair: String, timeframe: String, csvText: String): Result<DataValidationReport> {
        return try {
            val lines = csvText.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
            val parsed = mutableListOf<Candle>()
            for ((idx, line) in lines.withIndex()) {
                val cols = line.split(',', ';', '\t').map { it.trim() }
                if (idx == 0 && cols.firstOrNull()?.toLongOrNull() == null && cols.getOrNull(1)?.toDoubleOrNull() == null) {
                    continue // header row
                }
                if (cols.size < 5) continue
                val ts = cols[0].toLongOrNull() ?: (1735000000L + idx * tfSeconds(timeframe))
                val o = cols[1].toDoubleOrNull()?.takeIf { it.isFinite() } ?: continue
                val h = cols[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: continue
                val l = cols[3].toDoubleOrNull()?.takeIf { it.isFinite() } ?: continue
                val c = cols[4].toDoubleOrNull()?.takeIf { it.isFinite() } ?: continue
                val v = cols.getOrNull(5)?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 100.0
                parsed.add(Candle(ts, o, h, l, c, v))
            }
            if (parsed.size < 10) {
                return Result.failure(IllegalArgumentException("CSV must contain at least 10 valid OHLC rows."))
            }
            val report = validateCandles(parsed, tfSeconds(timeframe))
            val sanitized = parsed
                .filter {
                    it.open > 0 && it.high > 0 && it.low > 0 && it.close > 0 &&
                        it.high >= max(it.open, it.close) &&
                        it.low <= min(it.open, it.close) &&
                        it.high >= it.low
                }
                .distinctBy { it.timestampEpochSec }
                .sortedBy { it.timestampEpochSec }
            if (sanitized.size < 10) {
                return Result.failure(
                    IllegalArgumentException(
                        "Only ${sanitized.size} clean OHLC rows remained after validation (need at least 10)."
                    )
                )
            }
            customCandles["$pair|$timeframe"] = sanitized
            Result.success(report.copy(totalCandles = sanitized.size))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearImportedCsv(pair: String? = null, timeframe: String? = null) {
        if (pair == null || timeframe == null) customCandles.clear()
        else customCandles.remove("$pair|$timeframe")
    }

    fun getMarketSnapshot(pair: String, timeframe: String, count: Int = 180): MarketSnapshot {
        val key = "$pair|$timeframe"
        val imported = customCandles[key]
        val candles = imported ?: generateSimulatedHistoricalSeries(pair, timeframe, count)
        val source = if (imported != null) "Imported CSV Dataset" else "Simulated Historical Sample"
        val last = candles.last()
        val refIndex = (candles.size - 16).coerceAtLeast(0)
        val prev = candles[refIndex]
        val change = last.close - prev.close
        val changePct = if (prev.close != 0.0) (change / prev.close) * 100.0 else 0.0
        val report = validateCandles(candles, tfSeconds(timeframe))

        return MarketSnapshot(
            pair = pair,
            timeframe = timeframe,
            candles = candles,
            currentPrice = last.close,
            change = change,
            changePct = changePct,
            dataSource = source,
            decimals = decimalsFor(pair),
            pipSize = pipSizeFor(pair),
            validationReport = report
        )
    }

    fun validateCandles(candles: List<Candle>, expectedStepSec: Long): DataValidationReport {
        val seen = HashSet<Long>()
        var dupes = 0
        var badOhlc = 0
        var nonPos = 0
        var gaps = 0

        val sorted = candles.sortedBy { it.timestampEpochSec }
        var prevTs: Long? = null
        for (c in sorted) {
            if (!seen.add(c.timestampEpochSec)) dupes++
            if (c.open <= 0 || c.high <= 0 || c.low <= 0 || c.close <= 0) nonPos++
            if (c.high < max(c.open, c.close) || c.low > min(c.open, c.close) || c.high < c.low) badOhlc++
            if (prevTs != null && (c.timestampEpochSec - prevTs) > expectedStepSec * 2) {
                gaps++
            }
            prevTs = c.timestampEpochSec
        }
        return DataValidationReport(
            totalCandles = candles.size,
            duplicateTimestamps = dupes,
            invalidOhlcRows = badOhlc,
            nonPositivePrices = nonPos,
            gapCount = gaps
        )
    }

    private fun tfSeconds(tf: String): Long = when (tf) {
        "M1" -> 60L
        "M5" -> 300L
        "M15" -> 900L
        "H1" -> 3600L
        else -> 900L
    }

    /**
     * Deterministic historical-style candle generator for offline preview/backtest exploration.
     * Always disclosed in UI as "Simulated Historical Sample" — never represented as live broker quotes.
     */
    private fun generateSimulatedHistoricalSeries(pair: String, tf: String, count: Int): List<Candle> {
        val seed = (pair + "_" + tf).hashCode().toLong()
        val rng = Random(seed)
        val basePrice = when (pair) {
            "EUR/USD" -> 1.0315
            "GBP/USD" -> 1.2540
            "XAU/USD" -> 2612.00
            else -> 1.0315
        }
        val volatility = when (pair) {
            "EUR/USD" -> when (tf) {
                "M1" -> 0.00018
                "M5" -> 0.00035
                "M15" -> 0.00062
                else -> 0.00110
            }
            "GBP/USD" -> when (tf) {
                "M1" -> 0.00024
                "M5" -> 0.00048
                "M15" -> 0.00080
                else -> 0.00145
            }
            "XAU/USD" -> when (tf) {
                "M1" -> 0.85
                "M5" -> 1.60
                "M15" -> 2.90
                else -> 5.40
            }
            else -> 0.0006
        }
        val drift = when (pair) {
            "EUR/USD" -> volatility * 0.09
            "GBP/USD" -> -volatility * 0.05
            "XAU/USD" -> volatility * 0.04
            else -> 0.0
        }
        val step = tfSeconds(tf)
        val startEpoch = 1735000000L
        var price = basePrice
        val out = ArrayList<Candle>(count)

        for (i in 0 until count) {
            val cycle = sin(i / 14.0) * volatility * 0.35 + sin(i / 43.0) * volatility * 0.25
            val noise = (rng.nextDouble() - 0.49) * volatility * 1.6
            val open = price
            val close = (open + drift + cycle + noise).coerceAtLeast(basePrice * 0.85)
            val body = abs(close - open)
            val wickUp = rng.nextDouble() * volatility * 0.75 + body * 0.15
            val wickDown = rng.nextDouble() * volatility * 0.75 + body * 0.15
            val high = max(open, close) + wickUp
            val low = (min(open, close) - wickDown).coerceAtLeast(basePrice * 0.80)
            val vol = (900 + rng.nextInt(2400)).toDouble()
            out.add(Candle(startEpoch + i * step, open, high, low, close, vol))
            price = close
        }
        return out
    }
}
