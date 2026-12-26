package com.example.ai

import android.util.Log
import com.example.quant.MarketInsightsSummary
import com.example.quant.MarketSnapshot
import java.util.Locale
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiResearchService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiResearchDecision(
    val pair: String,
    val timeframe: String,
    val marketCondition: String,
    val direction: String,
    val signal: String, // BUY | SELL | NO_TRADE
    val confidence: Int,
    val entryPrice: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val riskReward: String,
    val reasoning: String,
    val supportingEvidence: List<String>,
    val reasonsAgainst: List<String>,
    val modelUsed: String
)

class AiResearchService {

    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "marketCondition" to Schema.string(description = "Trending Up, Trending Down, Ranging, High Volatility, or Breakout"),
            "direction" to Schema.string(description = "BULLISH, BEARISH, or NEUTRAL"),
            "signal" to Schema.enumeration(listOf("BUY", "SELL", "NO_TRADE"), description = "Conservative research signal; return NO_TRADE when confluence is weak"),
            "confidence" to Schema.integer(description = "Calibrated indicator-evidence confidence 0 to 95"),
            "entryPrice" to Schema.double(description = "Suggested research entry price"),
            "stopLoss" to Schema.double(description = "Suggested stop loss price"),
            "takeProfit" to Schema.double(description = "Suggested take profit price"),
            "riskReward" to Schema.string(description = "Risk-to-reward ratio like 1:2.0"),
            "reasoning" to Schema.string(description = "Concise 2-3 sentence explanation citing the supplied metrics"),
            "supportingEvidence" to Schema.array(Schema.string(), description = "2 to 4 concrete technical observations supporting the decision"),
            "reasonsAgainst" to Schema.array(Schema.string(), description = "2 to 3 risks or counter-arguments against taking a trade")
        )
    )

    private fun config(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = decisionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = config(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = config(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runWithFallback(
        prompt: String,
        onStage: (Int) -> Unit
    ): Pair<String, String> {
        onStage(0) // Scanning trends
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                val sb = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        onStage(1)
                        sb.append(delta)
                    }
                }
                sb.toString()
            }
            return text to "gemini-4-hydrogen"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            val sb = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    onStage(2)
                    sb.append(delta)
                }
            }
            sb.toString()
        }
        return fallbackText to "gemini-3.5-flash-lite"
    }

    suspend fun analyzeMarket(
        snapshot: MarketSnapshot,
        insights: MarketInsightsSummary,
        riskPerTradePct: Double,
        slPips: Double,
        tpPips: Double,
        onStage: (Int) -> Unit
    ): Result<AiResearchDecision> {
        val decimals = snapshot.decimals
        val prompt = """
            You are DMQS Research AI, a conservative quantitative Forex research analyst.
            Analyze the following indicators computed from a ${snapshot.dataSource} (${snapshot.candles.size} bars).
            DO NOT claim these are live broker quotes. You MUST be willing to return NO_TRADE when signals conflict or risk is unclear.

            Instrument: ${snapshot.pair}
            Timeframe: ${snapshot.timeframe}
            Current Reference Price: ${String.format(Locale.US, "%.${decimals}f", snapshot.currentPrice)}
            Period Change: ${String.format(Locale.US, "%.2f", snapshot.changePct)}%
            EMA20: ${String.format(Locale.US, "%.${decimals}f", insights.emaFastLast)}
            EMA50: ${String.format(Locale.US, "%.${decimals}f", insights.emaSlowLast)}
            RSI(14): ${String.format(Locale.US, "%.2f", insights.rsiLast)}
            ADX(14): ${String.format(Locale.US, "%.2f", insights.adxLast)}
            MACD Histogram: ${String.format(Locale.US, "%.${decimals + 1}f", insights.macdHistLast)}
            ATR(14): ${String.format(Locale.US, "%.${decimals}f", insights.atrLast)}
            Support: ${String.format(Locale.US, "%.${decimals}f", insights.support)}
            Resistance: ${String.format(Locale.US, "%.${decimals}f", insights.resistance)}
            Market Structure: ${insights.structureTag}
            Volatility: ${insights.volatilityLabel}
            Research Risk Setting: ${riskPerTradePct}% per trade, SL ${slPips} pips, TP ${tpPips} pips (1 pip = ${snapshot.pipSize}).

            Return a strictly grounded JSON evaluation matching the schema.
        """.trimIndent()

        return try {
            val (rawJson, modelUsed) = runWithFallback(prompt, onStage)
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI model returned an empty response."))
            }
            onStage(2)
            val obj = JSONObject(rawJson)
            val action = obj.optString("signal", "NO_TRADE").uppercase().let {
                if (it in listOf("BUY", "SELL", "NO_TRADE")) it else "NO_TRADE"
            }
            val evidenceArr = obj.optJSONArray("supportingEvidence") ?: JSONArray()
            val againstArr = obj.optJSONArray("reasonsAgainst") ?: JSONArray()

            val evidence = (0 until evidenceArr.length()).mapNotNull { evidenceArr.optString(it).takeIf(String::isNotBlank) }.take(6)
            val against = (0 until againstArr.length()).mapNotNull { againstArr.optString(it).takeIf(String::isNotBlank) }.take(6)

            val rawEntry = obj.optDouble("entryPrice", snapshot.currentPrice)
            val entry = if (rawEntry.isFinite() && rawEntry > 0.0) rawEntry else snapshot.currentPrice
            val fallbackSl = if (action == "SELL") entry + slPips * snapshot.pipSize else (entry - slPips * snapshot.pipSize).coerceAtLeast(snapshot.pipSize)
            val fallbackTp = if (action == "SELL") (entry - tpPips * snapshot.pipSize).coerceAtLeast(snapshot.pipSize) else entry + tpPips * snapshot.pipSize

            val rawSl = obj.optDouble("stopLoss", fallbackSl)
            val rawTp = obj.optDouble("takeProfit", fallbackTp)
            val validSl = rawSl.takeIf { it.isFinite() && it > 0.0 } ?: fallbackSl
            val validTp = rawTp.takeIf { it.isFinite() && it > 0.0 } ?: fallbackTp

            val slOk = (action == "BUY" && validSl < entry) || (action == "SELL" && validSl > entry) || action == "NO_TRADE"
            val tpOk = (action == "BUY" && validTp > entry) || (action == "SELL" && validTp < entry) || action == "NO_TRADE"
            val finalSl = if (slOk) validSl else fallbackSl
            val finalTp = if (tpOk) validTp else fallbackTp

            val computedRr = kotlin.math.abs(finalTp - entry) / kotlin.math.abs(entry - finalSl).coerceAtLeast(snapshot.pipSize * 0.1)

            val decision = AiResearchDecision(
                pair = snapshot.pair,
                timeframe = snapshot.timeframe,
                marketCondition = obj.optString("marketCondition", insights.condition),
                direction = obj.optString("direction", "NEUTRAL"),
                signal = action,
                confidence = obj.optInt("confidence", insights.scoreOutOf100).coerceIn(0, 95),
                entryPrice = entry,
                stopLoss = finalSl,
                takeProfit = finalTp,
                riskReward = obj.optString("riskReward", "1:${String.format(Locale.US, "%.1f", computedRr)}").ifBlank {
                    "1:${String.format(Locale.US, "%.1f", computedRr)}"
                },
                reasoning = obj.optString("reasoning", "Evaluation based on current indicator confluence."),
                supportingEvidence = evidence.ifEmpty { insights.bulletInsights },
                reasonsAgainst = against.ifEmpty { listOf("Simulated historical sample — validate on broker CSV before demo testing.") },
                modelUsed = modelUsed
            )
            Result.success(decision)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI analysis timed out", e)
            Result.failure(Exception("AI Research Agent timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI analysis failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI analysis failed. Check connectivity and App Check."))
        }
    }
}
