package com.example.quant

import com.example.data.RiskConfig
import kotlin.math.abs

data class RiskEvaluationResult(
    val allowed: Boolean,
    val effectiveAction: String, // BUY | SELL | NO_TRADE
    val rejectionReasons: List<String>,
    val computedRiskReward: Double,
    val suggestedUnits: Double
)

/**
 * Deterministic risk validation engine guarding research signals against unsafe rules.
 * Real-money execution is permanently disabled regardless of RiskConfig state.
 */
object RiskEngine {

    fun calculateRiskReward(
        action: String,
        entryPrice: Double,
        stopLoss: Double,
        takeProfit: Double
    ): Double {
        if (!entryPrice.isFinite() || !stopLoss.isFinite() || !takeProfit.isFinite()) return 0.0
        val risk = abs(entryPrice - stopLoss)
        val reward = abs(takeProfit - entryPrice)
        if (risk <= 1e-9 || reward <= 1e-9) return 0.0
        return when (action.uppercase()) {
            "BUY" -> if (stopLoss < entryPrice && takeProfit > entryPrice) reward / risk else 0.0
            "SELL" -> if (stopLoss > entryPrice && takeProfit < entryPrice) reward / risk else 0.0
            else -> 0.0
        }
    }

    fun calculatePositionSizeUnits(
        accountBalance: Double,
        riskPct: Double,
        stopLossPips: Double,
        pipValuePerUnit: Double
    ): Double {
        if (accountBalance <= 0.0 || riskPct <= 0.0 || stopLossPips <= 0.0 || pipValuePerUnit <= 0.0) {
            return 0.0
        }
        val riskAmount = accountBalance * (riskPct.coerceIn(0.05, 10.0) / 100.0)
        return riskAmount / (stopLossPips * pipValuePerUnit)
    }

    fun evaluateSignal(
        action: String,
        entryPrice: Double,
        stopLoss: Double,
        takeProfit: Double,
        config: RiskConfig,
        currentDailyLossPct: Double = 0.0,
        openPositions: Int = 0,
        currentDrawdownPct: Double = 0.0,
        consecutiveLosses: Int = 0,
        accountBalance: Double = 10_000.0,
        pipSize: Double = 0.0001,
        minRiskReward: Double = 1.0
    ): RiskEvaluationResult {
        val normalized = action.uppercase().let { if (it in listOf("BUY", "SELL")) it else "NO_TRADE" }
        val reasons = mutableListOf<String>()

        if (normalized == "NO_TRADE") {
            return RiskEvaluationResult(
                allowed = true,
                effectiveAction = "NO_TRADE",
                rejectionReasons = emptyList(),
                computedRiskReward = 0.0,
                suggestedUnits = 0.0
            )
        }

        if (config.emergencyLocked) {
            reasons.add("Emergency execution lock is active (demo/research hold).")
        }
        if (currentDailyLossPct >= config.dailyLossLimitPct) {
            reasons.add("Daily loss limit reached (${currentDailyLossPct}% >= ${config.dailyLossLimitPct}%).")
        }
        if (openPositions >= config.maxOpenPositions.toInt()) {
            reasons.add("Max open positions reached ($openPositions >= ${config.maxOpenPositions}).")
        }
        if (abs(currentDrawdownPct) >= config.maxDrawdownPct) {
            reasons.add("Max drawdown limit reached (${abs(currentDrawdownPct)}% >= ${config.maxDrawdownPct}%).")
        }
        if (consecutiveLosses >= config.maxConsecutiveLosses.toInt()) {
            reasons.add("Max consecutive losses reached ($consecutiveLosses >= ${config.maxConsecutiveLosses}).")
        }

        val rr = calculateRiskReward(normalized, entryPrice, stopLoss, takeProfit)
        if (!entryPrice.isFinite() || !stopLoss.isFinite() || !takeProfit.isFinite() || entryPrice <= 0.0) {
            reasons.add("Invalid or non-finite entry/SL/TP prices.")
        } else if (rr <= 0.0) {
            reasons.add("Invalid SL/TP geometry for $normalized signal.")
        } else if (rr < minRiskReward) {
            reasons.add("Risk/Reward below minimum threshold (${"%.2f".format(java.util.Locale.US, rr)} < $minRiskReward).")
        }

        val slPips = if (pipSize > 0.0) abs(entryPrice - stopLoss) / pipSize else 0.0
        val units = if (slPips > 0.0) {
            calculatePositionSizeUnits(accountBalance, config.riskPerTradePct, slPips, pipSize)
        } else 0.0

        val allowed = reasons.isEmpty()
        return RiskEvaluationResult(
            allowed = allowed,
            effectiveAction = if (allowed) normalized else "NO_TRADE",
            rejectionReasons = reasons,
            computedRiskReward = rr,
            suggestedUnits = units
        )
    }
}
