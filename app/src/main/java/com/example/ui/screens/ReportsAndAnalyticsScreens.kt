package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BacktestRecord
import com.example.data.ResearchNote
import com.example.quant.BacktestOutput
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsDeepPurple
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.DmqsYellow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs

/**
 * SCREEN 09 — Performance Report matching the DMQS reference design.
 */
@Composable
fun PerformanceReportScreen(
    backtests: List<BacktestRecord>,
    latestOutput: BacktestOutput?,
    onExportClick: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBacktest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val primary = latestOutput?.record ?: backtests.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Performance Report",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onExportClick, modifier = Modifier.testTag("report_export_button")) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = "Export Report", tint = DmqsPurple)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DmqsSegmentedTabs(
                    tabs = listOf("Summary", "Charts", "Details"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            if (primary == null) {
                item {
                    ClayCard {
                        Text("No Backtest Reports Yet", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "DMQS never fabricates financial results. Run a backtest to generate a real simulated report.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        DmqsGradientButton(text = "Open Backtesting Center", onClick = onOpenBacktest, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                item {
                    DataSourceBanner(text = "Report Source: ${primary.dataSource} · ${primary.strategyName} (${primary.pair} ${primary.timeframe}).")
                }

                // Hero Trophy Return Card
                item {
                    val pos = primary.totalReturnPct >= 0
                    val col = if (pos) DmqsGreen else DmqsRed
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (pos) DmqsTheme.colors.positiveContainer else DmqsTheme.colors.negativeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = col, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    "${if (pos) "+" else ""}${"%.2f".format(primary.totalReturnPct)}%",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 30.sp
                                    ),
                                    color = col
                                )
                                Text("Total Return (${primary.periodLabel})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ReportMiniStat("Win Rate", "${"%.1f".format(primary.winRatePct)}%", MaterialTheme.colorScheme.onSurface)
                            ReportMiniStat("Profit Factor", "%.2f".format(primary.profitFactor), MaterialTheme.colorScheme.onSurface)
                            ReportMiniStat("Max Drawdown", "${"%.2f".format(primary.maxDrawdownPct)}%", DmqsRed)
                        }
                    }
                }

                // Monthly Returns Bar Chart matching Screen 09 purple bars
                if (selectedTab == 0 || selectedTab == 1) {
                    item {
                        val monthly = latestOutput?.monthlyReturnsPct ?: run {
                            val pts = primary.equityPoints
                            val labels = listOf("P1", "P2", "P3", "P4", "P5", "P6")
                            if (pts.size >= 7) {
                                labels.mapIndexed { i, m ->
                                    val a = (i * (pts.size - 1)) / labels.size
                                    val b = ((i + 1) * (pts.size - 1)) / labels.size
                                    val pct = if (pts[a] > 0.0) ((pts[b] - pts[a]) / pts[a]) * 100.0 else 0.0
                                    m to pct
                                }
                            } else {
                                labels.map { it to 0.0 }
                            }
                        }
                        ClayCard {
                            Text("Monthly Performance", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily))
                            Spacer(Modifier.height(12.dp))
                            MonthlyPurpleBarChart(
                                data = monthly,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                        }
                    }
                }

                if (selectedTab == 1) {
                    item {
                        ClayCard {
                            Text("Equity Curve", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily))
                            Spacer(Modifier.height(10.dp))
                            EquityCurveCanvas(
                                points = primary.equityPoints.ifEmpty { listOf(10000.0, 10000.0) },
                                modifier = Modifier.fillMaxWidth().height(130.dp)
                            )
                        }
                    }
                }

                if (selectedTab == 2) {
                    items(backtests) { bt ->
                        ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(bt.strategyName, style = MaterialTheme.typography.titleMedium)
                                    Text("${bt.pair} · ${bt.timeframe} · ${bt.totalTrades} trades", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${if (bt.totalReturnPct >= 0) "+" else ""}${"%.2f".format(bt.totalReturnPct)}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (bt.totalReturnPct >= 0) DmqsGreen else DmqsRed
                                )
                            }
                        }
                    }
                }

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DmqsGradientButton(
                            text = "Detailed Analytics",
                            leadingIcon = Icons.Rounded.Assessment,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

/**
 * SCREEN 10 — Detailed Analytics matching the DMQS reference design.
 */
@Composable
fun DetailedAnalyticsScreen(
    backtests: List<BacktestRecord>,
    latestOutput: BacktestOutput?,
    notes: List<ResearchNote>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val primary = latestOutput?.record ?: backtests.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(title = "Detailed Analytics", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DmqsSegmentedTabs(
                    tabs = listOf("Metrics", "Trades", "Journal"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            if (selectedTab == 0) {
                item {
                    if (primary == null) {
                        ClayCard {
                            Text("Run a backtest to compute Sharpe, Sortino, Expectancy, and win/loss distribution.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        ClayCard {
                            AnalyticsRow("Sharpe Ratio", "%.2f".format(primary.sharpeRatio), MaterialTheme.colorScheme.onSurface)
                            AnalyticsRow("Sortino Ratio", "%.2f".format(primary.sortinoRatio), DmqsPurple)
                            AnalyticsRow("Expectancy", "${if (primary.expectancyPct >= 0) "+" else ""}${"%.2f".format(primary.expectancyPct)}%", if (primary.expectancyPct >= 0) DmqsGreen else DmqsRed)
                            AnalyticsRow("Average Win", "+${"%.2f".format(primary.avgWinPct)}%", DmqsGreen)
                            AnalyticsRow("Average Loss", "${"%.2f".format(primary.avgLossPct)}%", DmqsRed)
                            AnalyticsRow("Total Trades", "${primary.totalTrades}", MaterialTheme.colorScheme.onSurface)
                            AnalyticsRow("Winning Trades", "${primary.winningTrades}", DmqsGreen)
                            AnalyticsRow("Losing Trades", "${primary.losingTrades}", DmqsRed)
                            AnalyticsRow("Max Consecutive Losses", "${primary.maxConsecutiveLosses}", DmqsRed)
                        }
                        Spacer(Modifier.height(12.dp))
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val winFrac = (primary.winRatePct / 100.0).toFloat().coerceIn(0f, 1f)
                                WinLossDonut(winFrac = winFrac, modifier = Modifier.size(116.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LegendDot("Win", "${"%.1f".format(primary.winRatePct)}%", DmqsGreen)
                                    LegendDot("Loss", "${"%.1f".format(100.0 - primary.winRatePct)}%", DmqsRed)
                                    LegendDot("Cost", "${primary.spreadPips}p + ${primary.slippagePips}p", DmqsYellow)
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                val trades = latestOutput?.trades.orEmpty()
                if (trades.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No trade-by-trade log yet. Execute a fresh backtest in Backtesting Center.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(trades.reversed()) { t ->
                        val win = t.pnlPct > 0
                        ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("#${t.index} ${t.direction}", style = MaterialTheme.typography.labelLarge, color = if (t.direction == "BUY") DmqsGreen else DmqsRed, modifier = Modifier.weight(1f))
                                Text(t.exitReason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text("${if (win) "+" else ""}${"%.2f".format(t.pnlPct)}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = if (win) DmqsGreen else DmqsRed)
                            }
                        }
                    }
                }
            } else {
                if (notes.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No journal entries saved yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(notes) { n ->
                        ClayCard(cornerRadius = 14.dp) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(n.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun ReportMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun AnalyticsRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
private fun LegendDot(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text("$label  ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun MonthlyPurpleBarChart(data: List<Pair<String, Double>>, modifier: Modifier = Modifier) {
    val maxMag = data.maxOfOrNull { abs(it.second) }?.takeIf { it > 0.01 } ?: 1.0
    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val count = data.size.coerceAtLeast(1)
            val slot = size.width / count
            val barW = slot * 0.52f
            data.forEachIndexed { idx, (_, value) ->
                val frac = (abs(value) / maxMag).toFloat().coerceIn(0.08f, 1f)
                val bh = size.height * frac * 0.90f
                val x = idx * slot + (slot - barW) / 2f
                val y = size.height - bh
                drawRoundRect(
                    brush = if (value >= 0) Brush.verticalGradient(listOf(DmqsPurple, DmqsDeepPurple))
                    else Brush.verticalGradient(listOf(DmqsRed, DmqsRed.copy(alpha = 0.7f))),
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 3f, barW / 3f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            data.forEach { (label, _) ->
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WinLossDonut(winFrac: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 20.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = DmqsRed,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = DmqsGreen,
            startAngle = -90f,
            sweepAngle = 360f * winFrac,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Butt)
        )
    }
}
