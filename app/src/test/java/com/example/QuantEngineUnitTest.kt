package com.example

import com.example.data.RiskConfig
import com.example.data.Strategy
import com.example.quant.BacktestEngine
import com.example.quant.Candle
import com.example.quant.MarketDataEngine
import com.example.quant.RiskEngine
import com.example.quant.TechnicalIndicators
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuantEngineUnitTest {

    @After
    fun tearDown() {
        MarketDataEngine.clearImportedCsv()
    }

    @Test
    fun `sma matches manual average`() {
        val out = TechnicalIndicators.sma(listOf(1.0, 2.0, 3.0, 4.0, 5.0), 3)
        assertEquals(listOf(1.0, 1.5, 2.0, 3.0, 4.0), out)
    }

    @Test
    fun `ema responds smoothly to step increase`() {
        val out = TechnicalIndicators.ema(listOf(10.0, 10.0, 20.0, 20.0), 3)
        assertEquals(10.0, out[0], 1e-9)
        assertEquals(10.0, out[1], 1e-9)
        assertEquals(15.0, out[2], 1e-9) // k = 2/(3+1) = 0.5
        assertEquals(17.5, out[3], 1e-9)
    }

    @Test
    fun `rsi handles flat, uptrend, and downtrend accurately`() {
        val flat = List(30) { 1.0500 }
        assertEquals(50.0, TechnicalIndicators.rsi(flat, 14).last(), 1e-6)

        val up = List(30) { i -> 1.0500 + i * 0.001 }
        assertEquals(100.0, TechnicalIndicators.rsi(up, 14).last(), 1e-6)

        val down = List(30) { i -> 1.1000 - i * 0.001 }
        assertTrue(TechnicalIndicators.rsi(down, 14).last() < 1.0)
    }

    @Test
    fun `bollinger bands maintain ordering and macd lengths match`() {
        val snap = MarketDataEngine.getMarketSnapshot("EUR/USD", "M15", count = 120)
        val closes = snap.candles.map { it.close }
        val bb = TechnicalIndicators.bollingerBands(closes, 20, 2.0)
        assertEquals(closes.size, bb.upper.size)
        for (i in closes.indices) {
            assertTrue(bb.lower[i] <= bb.middle[i])
            assertTrue(bb.middle[i] <= bb.upper[i])
        }
        val macd = TechnicalIndicators.macd(closes)
        assertEquals(closes.size, macd.macd.size)
        assertEquals(closes.size, macd.signal.size)
        assertEquals(closes.size, macd.histogram.size)
        assertEquals(macd.macd.last() - macd.signal.last(), macd.histogram.last(), 1e-12)
    }

    @Test
    fun `adx stays within 0 to 100 and rises on sustained uptrend`() {
        val trend = List(60) { i ->
            val base = 1.0300 + i * 0.0005
            Candle(1735000000L + i * 900L, base, base + 0.0003, base - 0.0001, base + 0.0002, 1000.0)
        }
        val adx = TechnicalIndicators.adx(trend, 14)
        assertEquals(trend.size, adx.size)
        assertTrue(adx.all { it.isFinite() && it in 0.0..100.0 })
        assertTrue("Expected elevated ADX on steady uptrend, got ${adx.last()}", adx.last() > 25.0)
    }

    @Test
    fun `empty snapshot handled safely without crash`() {
        val empty = MarketDataEngine.getMarketSnapshot("EUR/USD", "M15", count = 10)
            .copy(candles = emptyList())
        val insights = TechnicalIndicators.analyzeSnapshot(empty)
        assertEquals("No Data", insights.trend)
        assertEquals(50.0, insights.rsiLast, 1e-9)
    }

    @Test
    fun `csv importer rejects NaN, inverted OHLC, and insufficient clean rows`() {
        val badCsv = """
            timestamp,open,high,low,close,volume
            1,NaN,1.1,1.0,1.05,100
            2,1.05,1.04,1.06,1.05,100
            3,1.05,1.06,1.04,1.05,100
        """.trimIndent()
        val res = MarketDataEngine.importCsvCandles("EUR/USD", "M15", badCsv)
        assertTrue(res.isFailure)
    }

    @Test
    fun `csv importer accepts valid rows and deduplicates timestamps`() {
        val sb = StringBuilder("timestamp,open,high,low,close,volume\n")
        for (i in 0 until 15) {
            val ts = 1735000000L + i * 900L
            sb.appendLine("$ts,1.0300,1.0320,1.0290,1.0310,1200")
        }
        // Add duplicate timestamp
        sb.appendLine("1735000000,1.0300,1.0320,1.0290,1.0310,1200")

        val res = MarketDataEngine.importCsvCandles("EUR/USD", "M15", sb.toString())
        assertTrue(res.isSuccess)
        val report = res.getOrThrow()
        assertEquals(15, report.totalCandles)
        assertEquals(1, report.duplicateTimestamps)
    }

    @Test
    fun `backtest engine guards short series and produces consistent metrics`() {
        val shortSnap = MarketDataEngine.getMarketSnapshot("EUR/USD", "M15", count = 20)
        val strat = Strategy(id = "s1", name = "Trend Following", stopLossPips = 25.0, takeProfitPips = 50.0)
        val shortOut = BacktestEngine.runBacktest(strat, shortSnap, "Last 1 Month")
        assertEquals(0, shortOut.trades.size)

        val snap = MarketDataEngine.getMarketSnapshot("EUR/USD", "M15", count = 240)
        val out = BacktestEngine.runBacktest(strat, snap, "Last 6 Months", riskPerTradePct = 1.0)
        assertEquals(out.trades.size.toLong(), out.record.totalTrades)
        assertEquals(out.record.winningTrades + out.record.losingTrades, out.record.totalTrades)
        assertTrue(out.record.totalReturnPct.isFinite())
        assertTrue(out.record.maxDrawdownPct <= 0.0)
        assertTrue(out.record.winRatePct in 0.0..100.0)
        assertTrue(out.record.equityPoints.size >= 2)
    }

    @Test
    fun `risk engine rejects emergency lock, daily limit, drawdown, and bad SL TP`() {
        val locked = RiskConfig(emergencyLocked = true)
        val resLocked = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, locked)
        assertFalse(resLocked.allowed)
        assertEquals("NO_TRADE", resLocked.effectiveAction)

        val unlocked = RiskConfig(emergencyLocked = false, dailyLossLimitPct = 3.0, maxOpenPositions = 3, maxDrawdownPct = 10.0, maxConsecutiveLosses = 4)
        val resDaily = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, unlocked, currentDailyLossPct = 3.5)
        assertFalse(resDaily.allowed)

        val resPos = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, unlocked, openPositions = 3)
        assertFalse(resPos.allowed)

        val resDd = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, unlocked, currentDrawdownPct = 12.0)
        assertFalse(resDd.allowed)

        val resConsec = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, unlocked, consecutiveLosses = 4)
        assertFalse(resConsec.allowed)

        val resInverted = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0520, 1.0480, unlocked)
        assertFalse(resInverted.allowed)

        val resOk = RiskEngine.evaluateSignal("BUY", 1.0500, 1.0470, 1.0560, unlocked)
        assertTrue(resOk.allowed)
        assertEquals("BUY", resOk.effectiveAction)
        assertEquals(2.0, resOk.computedRiskReward, 1e-6)
        assertTrue(resOk.suggestedUnits > 0.0)
    }

    @Test
    fun `formatPrice always uses decimal dot regardless of locale`() {
        assertEquals("1.0365", MarketDataEngine.formatPrice("EUR/USD", 1.0365))
        assertEquals("2612.50", MarketDataEngine.formatPrice("XAU/USD", 2612.5))
    }
}
