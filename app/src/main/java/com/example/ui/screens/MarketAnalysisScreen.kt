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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.quant.MarketDataEngine
import com.example.quant.MarketInsightsSummary
import com.example.quant.MarketSnapshot
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsConfidenceBar
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsDeepPurple
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * SCREEN 03 — Market Analysis matching the DMQS reference design.
 */
@Composable
fun MarketAnalysisScreen(
    snapshot: MarketSnapshot,
    insights: MarketInsightsSummary,
    onSelectPair: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onImportCsv: (String) -> Unit,
    onOpenChartView: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val tabs = listOf("Overview", "EUR/USD", "GBP/USD", "XAU/USD")
    var selectedTab by remember(snapshot.pair) {
        mutableIntStateOf(tabs.indexOf(snapshot.pair).coerceAtLeast(1))
    }
    var showCsvDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Market Analysis",
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(
                        onClick = { showCsvDialog = true },
                        modifier = Modifier.testTag("market_import_csv_button")
                    ) {
                        Icon(
                            Icons.Rounded.UploadFile,
                            contentDescription = "Import Historical CSV",
                            tint = DmqsPurple
                        )
                    }
                    IconButton(
                        onClick = onOpenChartView,
                        modifier = Modifier.testTag("market_open_chart_button")
                    ) {
                        Icon(
                            Icons.Rounded.CandlestickChart,
                            contentDescription = "Open Full Chart",
                            tint = DmqsPurple
                        )
                    }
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
                    tabs = tabs,
                    selectedIndex = selectedTab,
                    onSelect = { idx ->
                        selectedTab = idx
                        if (idx > 0) onSelectPair(tabs[idx])
                    }
                )
            }

            item {
                DataSourceBanner(
                    text = "${snapshot.dataSource} · ${snapshot.validationReport.totalCandles} candles validated (${if (snapshot.validationReport.clean) "0 integrity issues" else "cleaned"})."
                )
            }

            // Primary Price Card with Mini Sparkline Area Chart
            item {
                val positive = snapshot.change >= 0
                val deltaColor = if (positive) DmqsGreen else DmqsRed
                val sign = if (positive) "+" else ""

                ClayCard(onClick = onOpenChartView, modifier = Modifier.testTag("market_price_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(DmqsTheme.colors.infoContainer)
                                .border(1.5.dp, DmqsBlue.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (snapshot.pair) {
                                    "EUR/USD" -> "EU"
                                    "GBP/USD" -> "UK"
                                    else -> "AU"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DmqsBlue
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = snapshot.pair,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = MarketDataEngine.formatPrice(snapshot.pair, snapshot.currentPrice),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$sign${MarketDataEngine.formatPrice(snapshot.pair, snapshot.change)} ($sign${"%.2f".format(snapshot.changePct)}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = deltaColor
                            )
                        }
                        MiniSparkline(
                            values = snapshot.candles.takeLast(36).map { it.close },
                            lineColor = deltaColor,
                            modifier = Modifier
                                .width(110.dp)
                                .height(58.dp)
                        )
                    }
                }
            }

            // Timeframe Selector Pills (M1, M5, M15, H1)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MarketDataEngine.SUPPORTED_TIMEFRAMES.forEach { tf ->
                        val active = tf == snapshot.timeframe
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(DmqsPurple, DmqsDeepPurple))
                                    else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
                                )
                                .border(
                                    1.dp,
                                    if (active) Color.Transparent else DmqsTheme.colors.cardBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectTimeframe(tf) }
                                .testTag("tf_chip_$tf"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Market Insights Card
            item {
                ClayCard {
                    Text(
                        text = "Market Insights",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    insights.bulletInsights.forEach { line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = DmqsGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Breakdown Grid (Trend, Momentum, Structure, Volatility)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InsightChipCard("Trend", insights.trend, DmqsPurple, Modifier.weight(1f))
                    InsightChipCard("Momentum", insights.momentum, DmqsBlue, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InsightChipCard("Volatility", insights.volatilityLabel, DmqsGreen, Modifier.weight(1f))
                    InsightChipCard("RSI (14)", "%.1f".format(insights.rsiLast), DmqsDeepPurple, Modifier.weight(1f))
                }
            }

            // AI Confidence Card matching Screen 03 lavender card
            item {
                ClayCard(
                    containerColor = DmqsTheme.colors.purpleTint,
                    borderColor = DmqsPurple.copy(alpha = 0.22f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DmqsPurple.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = DmqsPurple
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Indicator Confluence Score",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${insights.scoreOutOf100}%",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DmqsDeepPurple
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DmqsConfidenceBar(progress = insights.scoreOutOf100 / 100f)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Structure: ${insights.structureTag} · Heuristic confluence, not a guaranteed probability.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showCsvDialog) {
        var csvInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Import OHLC CSV (${snapshot.pair} ${snapshot.timeframe})") },
            text = {
                Column {
                    Text(
                        "Paste historical rows as: timestamp,open,high,low,close,volume",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = csvInput,
                        onValueChange = { csvInput = it },
                        placeholder = { Text("1735000000,1.0350,1.0362,1.0345,1.0358,1200") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportCsv(csvInput)
                    showCsvDialog = false
                }) { Text("Validate & Import") }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InsightChipCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ClayCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
            color = accent
        )
    }
}

@Composable
private fun MiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    Canvas(modifier = modifier) {
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 1e-9 } ?: 1.0
        val stepX = size.width / (values.size - 1)

        val line = Path()
        val area = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minVal) / range).toFloat() * (size.height * 0.85f) - size.height * 0.07f
            if (i == 0) {
                line.moveTo(x, y)
                area.moveTo(x, size.height)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()

        drawPath(
            path = area,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
