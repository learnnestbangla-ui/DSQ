package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "default",
    val displayName: String = "Trader",
    val themeMode: String = "LIGHT",
    val signalAlertsEnabled: Boolean = true,
    val researchSummaryEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "strategies")
data class Strategy(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val category: String = "POPULAR",
    val indicators: List<String> = emptyList(),
    val entryCondition: String = "",
    val exitCondition: String = "",
    val stopLossPips: Double = 30.0,
    val takeProfitPips: Double = 60.0,
    val timeframe: String = "M15",
    val pair: String = "EUR/USD",
    val tested: Boolean = false,
    val lastReturnPct: Double? = null,
    val lastWinRatePct: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "signals")
data class TradingSignal(
    @PrimaryKey val id: String = "",
    val pair: String = "EUR/USD",
    val timeframe: String = "M15",
    val action: String = "NO_TRADE",
    val marketCondition: String = "Ranging",
    val confidence: Long = 0L,
    val entryPrice: Double = 0.0,
    val stopLoss: Double = 0.0,
    val takeProfit: Double = 0.0,
    val riskReward: String = "1:2.0",
    val reasoning: String = "",
    val supportingEvidence: List<String> = emptyList(),
    val reasonsAgainst: List<String> = emptyList(),
    val dataSource: String = "SIMULATED_SAMPLE",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backtests")
data class BacktestRecord(
    @PrimaryKey val id: String = "",
    val strategyId: String = "",
    val strategyName: String = "",
    val pair: String = "EUR/USD",
    val timeframe: String = "M15",
    val periodLabel: String = "Last 6 Months",
    val dataSource: String = "Simulated Historical Sample",
    val totalReturnPct: Double = 0.0,
    val winRatePct: Double = 0.0,
    val profitFactor: Double = 0.0,
    val maxDrawdownPct: Double = 0.0,
    val sharpeRatio: Double = 0.0,
    val sortinoRatio: Double = 0.0,
    val expectancyPct: Double = 0.0,
    val avgWinPct: Double = 0.0,
    val avgLossPct: Double = 0.0,
    val totalTrades: Long = 0L,
    val winningTrades: Long = 0L,
    val losingTrades: Long = 0L,
    val maxConsecutiveLosses: Long = 0L,
    val spreadPips: Double = 1.2,
    val slippagePips: Double = 0.4,
    val equityPoints: List<Double> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class ResearchNote(
    @PrimaryKey val id: String = "",
    val title: String = "",
    val content: String = "",
    val pairTag: String = "EUR/USD",
    val attachedImageUri: String? = null,
    val boldEnabled: Boolean = false,
    val italicEnabled: Boolean = false,
    val underlineEnabled: Boolean = false,
    val alignment: String = "LEFT",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "risk_config")
data class RiskConfig(
    @PrimaryKey val id: String = "current",
    val positionSizePct: Double = 1.0,
    val riskPerTradePct: Double = 1.0,
    val stopLossPips: Double = 30.0,
    val takeProfitPips: Double = 60.0,
    val dailyLossLimitPct: Double = 3.0,
    val maxOpenPositions: Long = 3L,
    val maxDrawdownPct: Double = 10.0,
    val maxConsecutiveLosses: Long = 4L,
    val emergencyLocked: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sketches")
data class ChartSketch(
    @PrimaryKey val id: String = "",
    val title: String = "",
    val pair: String = "EUR/USD",
    val timeframe: String = "M15",
    val annotationCount: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "code_files")
data class CodeFile(
    @PrimaryKey val id: String = "",
    val folder: String = "strategies",
    val name: String = "main.py",
    val language: String = "Python",
    val content: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
