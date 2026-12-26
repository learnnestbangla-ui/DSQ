package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BacktestRecord
import com.example.data.Strategy
import com.example.quant.BacktestOutput
import com.example.quant.MarketDataEngine
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * SCREEN 04 — Backtesting Center matching the DMQS reference design.
 */
@Composable
fun BacktestingCenterScreen(
    strategies: List<Strategy>,
    backtests: List<BacktestRecord>,
    latestOutput: BacktestOutput?,
    isRunning: Boolean,
    onRunBacktest: (Strategy, String, String, String) -> Unit,
    onOpenStrategyLab: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val tabs = listOf("Strategy", "Results", "Comparison")
    var selectedTab by remember { mutableIntStateOf(0) }
    val periods = listOf("Last 1 Month", "Last 3 Months", "Last 6 Months", "Last 1 Year")

    var selectedStrategyIdx by remember(strategies.size) { mutableIntStateOf(0) }
    var selectedPair by remember { mutableStateOf("EUR/USD") }
    var selectedTf by remember { mutableStateOf("M15") }
    var selectedPeriod by remember { mutableStateOf("Last 6 Months") }

    var showStratMenu by remember { mutableStateOf(false) }
    var showPeriodMenu by remember { mutableStateOf(false) }

    val activeStrategy = strategies.getOrNull(selectedStrategyIdx)
        ?: Strategy(
            name = "Trend Following",
            subtitle = "EMA + RSI Strategy",
            stopLossPips = 25.0,
            takeProfitPips = 50.0,
            pair = selectedPair,
            timeframe = selectedTf
        )

    val displayRecord = latestOutput?.record ?: backtests.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Backtesting Center",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onOpenStrategyLab) {
                    Icon(Icons.Rounded.Workspaces, contentDescription = "Strategy Lab", tint = DmqsPurple)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DmqsSegmentedTabs(tabs = tabs, selectedIndex = selectedTab, onSelect = { selectedTab = it })
            }

            item {
                DataSourceBanner(
                    text = "Backtests simulate spread, slippage, and round-trip fee on historical-style data (no look-ahead bias)."
                )
            }

            if (selectedTab == 0) {
                // Strategy Dropdown
                item {
                    Box {
                        ClayCard(
                            onClick = { showStratMenu = true },
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("backtest_strategy_selector")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeStrategy.name} (${activeStrategy.subtitle.ifBlank { "Custom" }})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = DmqsPurple)
                            }
                        }
                        DropdownMenu(expanded = showStratMenu, onDismissRequest = { showStratMenu = false }) {
                            strategies.forEachIndexed { idx, strat ->
                                DropdownMenuItem(
                                    text = { Text("${strat.name} · ${strat.subtitle}") },
                                    onClick = {
                                        selectedStrategyIdx = idx
                                        selectedPair = strat.pair
                                        selectedTf = strat.timeframe
                                        showStratMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Period Dropdown
                item {
                    Box {
                        ClayCard(
                            onClick = { showPeriodMenu = true },
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Period: ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(selectedPeriod, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DmqsPurple, modifier = Modifier.size(20.dp))
                            }
                        }
                        DropdownMenu(expanded = showPeriodMenu, onDismissRequest = { showPeriodMenu = false }) {
                            periods.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p) },
                                    onClick = {
                                        selectedPeriod = p
                                        showPeriodMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Pair + Timeframe Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MarketDataEngine.SUPPORTED_PAIRS.forEach { p ->
                            val active = p == selectedPair
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) DmqsTheme.colors.purpleTint else MaterialTheme.colorScheme.surface)
                                    .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { selectedPair = p },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(p, style = MaterialTheme.typography.labelMedium, color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MarketDataEngine.SUPPORTED_TIMEFRAMES.forEach { tf ->
                            val active = tf == selectedTf
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) DmqsTheme.colors.infoContainer else MaterialTheme.colorScheme.surface)
                                    .border(1.dp, if (active) DmqsPurple.copy(alpha = 0.4f) else DmqsTheme.colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { selectedTf = tf },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(tf, style = MaterialTheme.typography.labelMedium, color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Run Backtest CTA
                item {
                    if (isRunning) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DmqsPurple)
                        }
                    } else {
                        DmqsGradientButton(
                            text = "Run Backtest",
                            trailingIcon = Icons.Rounded.PlayArrow,
                            onClick = { onRunBacktest(activeStrategy, selectedPair, selectedTf, selectedPeriod) },
                            testTag = "run_backtest_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Performance Summary Card (shown on Strategy + Results tabs)
            if (selectedTab == 0 || selectedTab == 1) {
                item {
                    if (displayRecord == null) {
                        ClayCard {
                            Text("No backtest results yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap Run Backtest to simulate trades with spread, slippage, and SL/TP rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        PerformanceSummaryCard(displayRecord, latestOutput)
                    }
                }
            }

            // Results Trade List
            if (selectedTab == 1 && latestOutput != null) {
                item {
                    Text(
                        "Recent Simulated Trades (${latestOutput.trades.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(latestOutput.trades.takeLast(12).reversed()) { tr ->
                    val win = tr.pnlPct > 0
                    ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (win) DmqsTheme.colors.positiveContainer else DmqsTheme.colors.negativeContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(tr.direction, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (win) DmqsGreen else DmqsRed)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.exitReason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Held ${tr.barsHeld} bars", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${if (win) "+" else ""}${"%.2f".format(tr.pnlPct)}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (win) DmqsGreen else DmqsRed
                            )
                        }
                    }
                }
            }

            // Comparison Tab
            if (selectedTab == 2) {
                if (backtests.isEmpty()) {
                    item {
                        ClayCard {
                            Text(
                                "Run 2 or more backtests to compare strategy performance side by side.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(backtests) { bt ->
                        val retColor = if (bt.totalReturnPct >= 0) DmqsGreen else DmqsRed
                        val sign = if (bt.totalReturnPct >= 0) "+" else ""
                        ClayCard(cornerRadius = 16.dp) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(bt.strategyName, style = MaterialTheme.typography.titleMedium)
                                    Text("${bt.pair} · ${bt.timeframe} · ${bt.periodLabel} · ${bt.totalTrades} trades", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "$sign${"%.2f".format(bt.totalReturnPct)}%",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = retColor
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("WR ${"%.1f".format(bt.winRatePct)}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("PF ${"%.2f".format(bt.profitFactor)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("DD ${"%.2f".format(bt.maxDrawdownPct)}%", style = MaterialTheme.typography.labelSmall, color = DmqsRed)
                                Text("Sharpe ${"%.2f".format(bt.sharpeRatio)}", style = MaterialTheme.typography.labelSmall, color = DmqsPurple)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun PerformanceSummaryCard(record: BacktestRecord, output: BacktestOutput?) {
    ClayCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = DmqsGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Performance Summary", style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val pos = record.totalReturnPct >= 0
            KpiBlock(
                label = "Total Return",
                value = "${if (pos) "+" else ""}${"%.2f".format(record.totalReturnPct)}%",
                color = if (pos) DmqsGreen else DmqsRed,
                modifier = Modifier.weight(1f)
            )
            KpiBlock(
                label = "Win Rate",
                value = "${"%.1f".format(record.winRatePct)}%",
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiBlock(
                label = "Profit Factor",
                value = "%.2f".format(record.profitFactor),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            KpiBlock(
                label = "Max Drawdown",
                value = "${"%.2f".format(record.maxDrawdownPct)}%",
                color = DmqsRed,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))
        EquityCurveCanvas(
            points = record.equityPoints.ifEmpty { listOf(10000.0, 10000.0) },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )

        if (output != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "In-Sample: ${"%.2f".format(output.inSampleReturnPct)}%  ·  Out-of-Sample: ${"%.2f".format(output.outOfSampleReturnPct)}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = DmqsPurple
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = output.limitationsNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun KpiBlock(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = color
        )
    }
}

@Composable
fun EquityCurveCanvas(points: List<Double>, modifier: Modifier = Modifier) {
    val gridColor = DmqsTheme.colors.cardBorder
    val lineColor = if ((points.lastOrNull() ?: 0.0) >= (points.firstOrNull() ?: 0.0)) DmqsGreen else DmqsRed

    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 1e-6 } ?: 1.0
        val stepX = size.width / (points.size - 1)

        repeat(4) { i ->
            val y = size.height * (i / 3f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        val line = Path()
        val fill = Path()
        points.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - ((v - minVal) / range).toFloat() * (size.height * 0.85f) - size.height * 0.07f
            if (idx == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
            if (idx % (points.size / 6).coerceAtLeast(1) == 0 || idx == points.lastIndex) {
                drawCircle(lineColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
        )
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
