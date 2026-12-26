package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quant.MarketDataEngine
import com.example.quant.MarketSnapshot
import com.example.quant.TechnicalIndicators
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.DmqsYellow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * SCREEN 11 — Interactive Candlestick Chart View with EMA, RSI, MACD, S&R, Bollinger, Zoom, Pan & Crosshair.
 */
@Composable
fun ChartViewScreen(
    snapshot: MarketSnapshot,
    onSelectTimeframe: (String) -> Unit,
    onSelectPair: (String) -> Unit,
    onOpenSketch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showEma by remember { mutableStateOf(true) }
    var showSr by remember { mutableStateOf(true) }
    var showBb by remember { mutableStateOf(false) }

    var visibleCount by remember { mutableFloatStateOf(46f) }
    var panOffset by remember { mutableFloatStateOf(0f) }
    var crosshairIdx by remember { mutableIntStateOf(-1) }

    val candles = snapshot.candles
    val closes = remember(candles) { candles.map { it.close } }
    val ema20 = remember(closes) { TechnicalIndicators.ema(closes, 20) }
    val ema50 = remember(closes) { TechnicalIndicators.ema(closes, 50) }
    val rsi14 = remember(closes) { TechnicalIndicators.rsi(closes, 14) }
    val macd = remember(closes) { TechnicalIndicators.macd(closes) }
    val bb = remember(closes) { TechnicalIndicators.bollingerBands(closes) }
    val (sup, res) = remember(candles) { TechnicalIndicators.supportResistance(candles, 40) }

    val countInt = visibleCount.toInt().coerceIn(20, candles.size.coerceAtLeast(20))
    val maxStart = (candles.size - countInt).coerceAtLeast(0)
    val startIdx = (maxStart - panOffset.toInt()).coerceIn(0, maxStart)
    val endIdx = (startIdx + countInt).coerceAtMost(candles.size)
    val viewCandles = candles.subList(startIdx, endIdx)

    val gridCol = DmqsTheme.colors.cardBorder
    val inspected = if (crosshairIdx in viewCandles.indices) viewCandles[crosshairIdx] else viewCandles.last()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Chart View · ${snapshot.pair}",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onOpenSketch) {
                    Icon(Icons.Rounded.Brush, contentDescription = "Annotate Chart", tint = DmqsPurple)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pair & Timeframe Row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MarketDataEngine.SUPPORTED_PAIRS.forEach { p ->
                    val active = p == snapshot.pair
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) DmqsTheme.colors.purpleTint else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                crosshairIdx = -1
                                onSelectPair(p)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(p, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MarketDataEngine.SUPPORTED_TIMEFRAMES.forEach { tf ->
                    val active = tf == snapshot.timeframe
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) DmqsPurple else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                crosshairIdx = -1
                                onSelectTimeframe(tf)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tf, style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = if (active) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "C ${MarketDataEngine.formatPrice(snapshot.pair, inspected.close)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (inspected.close >= inspected.open) DmqsGreen else DmqsRed
                )
            }

            // Indicator toggles
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showEma,
                    onClick = { showEma = !showEma },
                    label = { Text("EMA 20/50", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DmqsTheme.colors.purpleTint)
                )
                FilterChip(
                    selected = showSr,
                    onClick = { showSr = !showSr },
                    label = { Text("S&R", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DmqsTheme.colors.infoContainer)
                )
                FilterChip(
                    selected = showBb,
                    onClick = { showBb = !showBb },
                    label = { Text("Bollinger", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DmqsTheme.colors.warningContainer)
                )
            }

            // Main Interactive Candlestick Canvas
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 48.dp)
                            .pointerInput(candles.size) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    visibleCount = (visibleCount / zoom).coerceIn(20f, candles.size.toFloat().coerceAtLeast(20f))
                                    panOffset = (panOffset + pan.x / 10f).coerceIn(0f, maxStart.toFloat())
                                }
                            }
                            .pointerInput(viewCandles.size) {
                                detectTapGestures { offset ->
                                    val idx = ((offset.x / size.width) * viewCandles.size).toInt().coerceIn(0, viewCandles.lastIndex)
                                    crosshairIdx = if (crosshairIdx == idx) -1 else idx
                                }
                            }
                    ) {
                        val minP = viewCandles.minOf { it.low }
                        val maxP = viewCandles.maxOf { it.high }
                        val pad = (maxP - minP) * 0.08
                        val lo = minP - pad
                        val hi = maxP + pad
                        val range = (hi - lo).takeIf { it > 1e-9 } ?: 1.0
                        fun yFor(price: Double): Float = size.height - ((price - lo) / range).toFloat() * size.height

                        // Grid lines
                        repeat(5) { i ->
                            val y = size.height * (i / 4f)
                            drawLine(gridCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }

                        // Support & Resistance dashed lines
                        if (showSr) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            drawLine(DmqsGreen.copy(alpha = 0.7f), Offset(0f, yFor(sup)), Offset(size.width, yFor(sup)), strokeWidth = 1.5f, pathEffect = dash)
                            drawLine(DmqsRed.copy(alpha = 0.7f), Offset(0f, yFor(res)), Offset(size.width, yFor(res)), strokeWidth = 1.5f, pathEffect = dash)
                        }

                        val slot = size.width / viewCandles.size.coerceAtLeast(1)
                        val bodyW = (slot * 0.62f).coerceAtLeast(2.5f)

                        // Candlesticks
                        viewCandles.forEachIndexed { i, c ->
                            val cx = i * slot + slot / 2f
                            val bull = c.close >= c.open
                            val color = if (bull) DmqsGreen else DmqsRed
                            drawLine(color, Offset(cx, yFor(c.high)), Offset(cx, yFor(c.low)), strokeWidth = 1.8f)
                            val top = yFor(maxOf(c.open, c.close))
                            val bot = yFor(minOf(c.open, c.close))
                            drawRect(
                                color = color,
                                topLeft = Offset(cx - bodyW / 2f, top),
                                size = Size(bodyW, (bot - top).coerceAtLeast(2f))
                            )
                        }

                        // EMA 20 / 50 overlays
                        if (showEma) {
                            drawLineSeries(ema20.subList(startIdx, endIdx), slot, ::yFor, DmqsPurple)
                            drawLineSeries(ema50.subList(startIdx, endIdx), slot, ::yFor, DmqsBlue)
                        }

                        // Bollinger Bands
                        if (showBb) {
                            drawLineSeries(bb.upper.subList(startIdx, endIdx), slot, ::yFor, DmqsYellow)
                            drawLineSeries(bb.lower.subList(startIdx, endIdx), slot, ::yFor, DmqsYellow)
                        }

                        // Crosshair
                        if (crosshairIdx in viewCandles.indices) {
                            val cx = crosshairIdx * slot + slot / 2f
                            val cy = yFor(viewCandles[crosshairIdx].close)
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            drawLine(DmqsPurple, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.4f, pathEffect = dash)
                            drawLine(DmqsPurple, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.4f, pathEffect = dash)
                        }
                    }

                    // Price axis on right
                    val minP = viewCandles.minOf { it.low }
                    val maxP = viewCandles.maxOf { it.high }
                    Column(
                        modifier = Modifier.align(Alignment.CenterEnd).width(46.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(1.0, 0.75, 0.5, 0.25, 0.0).forEach { f ->
                            val p = minP + (maxP - minP) * f
                            Text(
                                MarketDataEngine.formatPrice(snapshot.pair, p),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // RSI (14) Oscillator Panel
            ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(10.dp)) {
                Text("RSI (14)  ${"%.1f".format(rsi14.last())}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = DmqsPurple)
                Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                    val sub = rsi14.subList(startIdx, endIdx)
                    if (sub.size < 2) return@Canvas
                    val step = size.width / (sub.size - 1)
                    drawLine(DmqsRed.copy(alpha = 0.4f), Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), strokeWidth = 1f)
                    drawLine(DmqsGreen.copy(alpha = 0.4f), Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.7f), strokeWidth = 1f)
                    val path = Path()
                    sub.forEachIndexed { i, v ->
                        val x = i * step
                        val y = size.height - (v / 100.0).toFloat() * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, DmqsPurple, style = Stroke(width = 2.dp.toPx()))
                }
            }

            // MACD (12, 26, 9) Oscillator Panel
            ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(10.dp)) {
                Text("MACD (12,26,9)  Hist ${"%.5f".format(macd.histogram.last())}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = DmqsBlue)
                Canvas(Modifier.fillMaxWidth().height(46.dp)) {
                    val subH = macd.histogram.subList(startIdx, endIdx)
                    val maxH = subH.maxOfOrNull { kotlin.math.abs(it) }?.takeIf { it > 1e-8 } ?: 1.0
                    val midY = size.height / 2f
                    val slot = size.width / subH.size.coerceAtLeast(1)
                    subH.forEachIndexed { i, v ->
                        val h = (kotlin.math.abs(v) / maxH).toFloat() * (size.height * 0.45f)
                        drawRect(
                            color = if (v >= 0) DmqsGreen else DmqsRed,
                            topLeft = Offset(i * slot, if (v >= 0) midY - h else midY),
                            size = Size((slot * 0.65f).coerceAtLeast(2f), h.coerceAtLeast(1.5f))
                        )
                    }
                }
            }

            DataSourceBanner(text = "${snapshot.dataSource} · Pinch to zoom, drag to pan, tap for crosshair.")
            Spacer(Modifier.height(6.dp))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLineSeries(
    values: List<Double>,
    slot: Float,
    yFor: (Double) -> Float,
    color: Color
) {
    if (values.size < 2) return
    val p = Path()
    values.forEachIndexed { i, v ->
        val x = i * slot + slot / 2f
        val y = yFor(v)
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    drawPath(p, color = color, style = Stroke(width = 1.6.dp.toPx()))
}
