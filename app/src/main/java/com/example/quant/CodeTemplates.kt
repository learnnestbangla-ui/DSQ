package com.example.quant

data class StarterCodeFile(
    val folder: String,
    val name: String,
    val language: String,
    val content: String
)

object CodeTemplates {
    val SUPPORTED_LANGUAGES = listOf(
        "Python", "MQL5", "JavaScript", "TypeScript",
        "HTML", "CSS", "JSON", "SQL", "Markdown", "Bash", "YAML"
    )

    fun defaultFiles(): List<StarterCodeFile> = listOf(
        StarterCodeFile(
            folder = "root",
            name = "main.py",
            language = "Python",
            content = """
# DMQS Research AI — Strategy Runner (Colab Ready)
import pandas as pd
import numpy as np

def analyze_market(df: pd.DataFrame) -> dict:
    df['ema20'] = df['close'].ewm(span=20).mean()
    df['ema50'] = df['close'].ewm(span=50).mean()
    delta = df['close'].diff()
    gain = delta.clip(lower=0).rolling(14).mean()
    loss = (-delta.clip(upper=0)).rolling(14).mean()
    rs = gain / loss.replace(0, np.nan)
    df['rsi'] = 100 - (100 / (1 + rs))

    last = df.iloc[-1]
    if last['ema20'] > last['ema50'] and 48 <= last['rsi'] <= 70:
        return {'signal': 'BUY', 'reason': 'EMA bullish + RSI confirmation'}
    if last['ema20'] < last['ema50'] and 30 <= last['rsi'] <= 52:
        return {'signal': 'SELL', 'reason': 'EMA bearish + RSI confirmation'}
    return {'signal': 'NO_TRADE', 'reason': 'Insufficient confluence'}
            """.trimIndent()
        ),
        StarterCodeFile(
            folder = "strategies",
            name = "backtest.py",
            language = "Python",
            content = """
# DMQS Backtest Engine (No Look-Ahead Bias)
def run_backtest(df, sl_pips=25, tp_pips=50, spread_pips=1.2, risk_pct=0.01):
    equity = 10000.0
    trades = []
    # Signals strictly evaluated on i-1 bar close; fills occur at bar i open
    for i in range(50, len(df)):
        # Attach validated OHLC CSV data in Google Colab
        pass
    return {'final_equity': equity, 'trades': len(trades)}
            """.trimIndent()
        ),
        StarterCodeFile(
            folder = "mt5",
            name = "DMQS_Demo_EA.mq5",
            language = "MQL5",
            content = """
//+------------------------------------------------------------------+
//| DMQS_Demo_EA.mq5 — Demo Execution Preparation Only               |
//| REAL TRADING: HARD DISABLED | HOST REQUIRED (Windows MT5)        |
//+------------------------------------------------------------------+
#property strict
input double InpRiskPerTradePct = 1.0;
input double InpStopLossPips    = 30.0;
input double InpTakeProfitPips  = 60.0;
input bool   InpEmergencyLock   = true;

int OnInit() {
   if(AccountInfoInteger(ACCOUNT_TRADE_MODE) != ACCOUNT_TRADE_MODE_DEMO) {
      Print("BLOCKED: DMQS allows DEMO accounts ONLY.");
      return(INIT_FAILED);
   }
   Print("DMQS Demo EA prepared. Awaiting verified signal bridge.");
   return(INIT_SUCCEEDED);
}

void OnTick() {
   if(InpEmergencyLock) return; // Emergency stop active
   // Validate SL, TP, daily loss limit, and max open positions before order send
}
            """.trimIndent()
        ),
        StarterCodeFile(
            folder = "backend",
            name = "schema.sql",
            language = "SQL",
            content = """
-- Cloudflare D1 Schema Reference for DMQS Research AI
CREATE TABLE IF NOT EXISTS strategies (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    name TEXT NOT NULL,
    pair TEXT NOT NULL,
    timeframe TEXT NOT NULL,
    tested INTEGER DEFAULT 0,
    updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS signals (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    pair TEXT NOT NULL,
    action TEXT CHECK(action IN ('BUY','SELL','NO_TRADE')),
    confidence INTEGER CHECK(confidence BETWEEN 0 AND 100),
    created_at INTEGER NOT NULL
);
            """.trimIndent()
        ),
        StarterCodeFile(
            folder = "notebooks",
            name = "colab_guide.md",
            language = "Markdown",
            content = """
# DMQS Google Colab Research Workflow
1. Upload Exness historical OHLC CSV (EURUSD, GBPUSD, XAUUSD).
2. Validate timestamps, OHLC integrity, and spread assumptions.
3. Run Walk-Forward + Out-of-Sample validation before Demo prep.
4. Keep MT5 REAL TRADING permanently disabled on mobile-only setups.
            """.trimIndent()
        ),
        StarterCodeFile(
            folder = "data",
            name = "config.yaml",
            language = "YAML",
            content = """
platform: DMQS Research AI
mode: RESEARCH_ONLY
real_trading: false
demo_execution: PREPARED_HOST_REQUIRED
instruments:
  - EUR/USD
  - GBP/USD
  - XAU/USD
timeframes: [M1, M5, M15, H1]
risk_defaults:
  risk_per_trade_pct: 1.0
  daily_loss_limit_pct: 3.0
  max_open_positions: 3
            """.trimIndent()
        )
    )

    val snippets: List<Pair<String, String>> = listOf(
        "Python · EMA + RSI Signal" to "ema20 = close.ewm(span=20).mean()\nema50 = close.ewm(span=50).mean()\n# Cross up + RSI confirmation",
        "MQL5 · Demo Account Guard" to "if(AccountInfoInteger(ACCOUNT_TRADE_MODE) != ACCOUNT_TRADE_MODE_DEMO) return(INIT_FAILED);",
        "SQL · Signal Audit Query" to "SELECT pair, action, confidence, created_at FROM signals ORDER BY created_at DESC LIMIT 20;",
        "Bash · Run Python Tests" to "python3 -m pytest tests/test_backtest.py -v",
        "JSON · AI Decision Schema" to "{\n  \"signal\": \"NO_TRADE\",\n  \"confidence\": 58,\n  \"riskReward\": \"1:2.0\"\n}"
    )
}
