package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.quant.MarketDataEngine
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsGradientButton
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
import com.example.viewmodel.AiAgentUiState

/**
 * SCREEN 05 — AI Research Agent powered by real Firebase AI Logic (Gemini).
 */
@Composable
fun AiResearchAgentScreen(
    pair: String,
    timeframe: String,
    dataSource: String,
    aiState: AiAgentUiState,
    onSelectPair: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onAnalyze: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val pulse = rememberInfiniteTransition(label = "brain_pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "AI Research Agent",
            onBack = onBack,
            trailing = {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(DmqsTheme.colors.warningContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFFB58900), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF8C6600))
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                DataSourceBanner(
                    text = "Evaluates computed indicators from $dataSource via Firebase AI Logic. May return NO_TRADE."
                )
            }

            // Glowing AI Brain Orb Illustration
            item {
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .scale(if (aiState is AiAgentUiState.Running) scale else 1f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    DmqsPurple.copy(alpha = 0.25f),
                                    DmqsBlue.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.dmqs_ai_brain_1798273941187),
                        contentDescription = "AI Neural Research Brain",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .border(2.dp, DmqsPurple.copy(alpha = 0.30f), CircleShape)
                    )
                }
            }

            // Instrument & Timeframe selectors
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MarketDataEngine.SUPPORTED_PAIRS.forEach { p ->
                        val active = p == pair
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) DmqsTheme.colors.purpleTint else MaterialTheme.colorScheme.surface)
                                .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelectPair(p) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p, style = MaterialTheme.typography.labelMedium, color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MarketDataEngine.SUPPORTED_TIMEFRAMES.forEach { tf ->
                        val active = tf == timeframe
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) DmqsTheme.colors.infoContainer else MaterialTheme.colorScheme.surface)
                                .border(1.dp, if (active) DmqsBlue else DmqsTheme.colors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelectTimeframe(tf) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tf, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) DmqsBlue else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Progress Steps matching Screen 05
            item {
                val activeStep = when (aiState) {
                    is AiAgentUiState.Running -> aiState.step
                    is AiAgentUiState.Success -> 3
                    else -> -1
                }
                ClayCard {
                    Text(
                        text = when (aiState) {
                            is AiAgentUiState.Running -> "Analyzing Market Conditions…"
                            is AiAgentUiState.Success -> "Analysis Complete ($pair · $timeframe)"
                            is AiAgentUiState.Error -> "Analysis Encountered an Error"
                            AiAgentUiState.Idle -> "Ready to Analyze $pair ($timeframe)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    val steps = listOf("Scanning Trends…", "Evaluating Strategies…", "Generating Signal…")
                    steps.forEachIndexed { idx, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                activeStep > idx -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DmqsGreen, modifier = Modifier.size(18.dp))
                                activeStep == idx -> CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DmqsPurple, strokeWidth = 2.dp)
                                else -> Box(Modifier.size(16.dp).clip(CircleShape).background(DmqsTheme.colors.cardBorder))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (activeStep >= idx) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // CTA Button
            item {
                DmqsGradientButton(
                    text = if (aiState is AiAgentUiState.Running) "Analyzing…" else "Run AI Research Agent",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    enabled = aiState !is AiAgentUiState.Running,
                    onClick = onAnalyze,
                    testTag = "run_ai_research_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Result or Real Error Surface (never mock fallback!)
            when (aiState) {
                is AiAgentUiState.Error -> item {
                    ClayCard(
                        containerColor = DmqsTheme.colors.negativeContainer,
                        borderColor = DmqsRed.copy(alpha = 0.35f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DmqsRed)
                            Spacer(Modifier.width(10.dp))
                            Text("AI Request Failed", style = MaterialTheme.typography.titleMedium, color = DmqsRed)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                is AiAgentUiState.Success -> item {
                    val d = aiState.decision
                    val sigColor = when (d.signal) {
                        "BUY" -> DmqsGreen
                        "SELL" -> DmqsRed
                        else -> DmqsYellow
                    }
                    val sigIcon = when (d.signal) {
                        "BUY" -> Icons.Rounded.NorthEast
                        "SELL" -> Icons.Rounded.SouthEast
                        else -> Icons.Rounded.HorizontalRule
                    }
                    ClayCard(
                        containerColor = DmqsTheme.colors.purpleTint,
                        borderColor = DmqsPurple.copy(alpha = 0.28f)
                    ) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Final Signal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(sigIcon, contentDescription = null, tint = sigColor, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = d.signal.replace("_", " "),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 30.sp
                                    ),
                                    color = sigColor
                                )
                            }
                            Text(
                                text = "Confidence: ${d.confidence}% · ${d.marketCondition}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Text("Entry ${MarketDataEngine.formatPrice(d.pair, d.entryPrice)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                                Text("SL ${MarketDataEngine.formatPrice(d.pair, d.stopLoss)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = DmqsRed)
                                Text("TP ${MarketDataEngine.formatPrice(d.pair, d.takeProfit)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = DmqsGreen)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    ClayCard {
                        Text("Reasoning", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily))
                        Spacer(Modifier.height(4.dp))
                        Text(d.reasoning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                        Spacer(Modifier.height(12.dp))
                        Text("Supporting Evidence", style = MaterialTheme.typography.labelLarge, color = DmqsGreen)
                        d.supportingEvidence.forEach { ev ->
                            Text("• $ev", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 3.dp))
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Reasons Against / Risks", style = MaterialTheme.typography.labelLarge, color = DmqsRed)
                        d.reasonsAgainst.forEach { ag ->
                            Text("• $ag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 3.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Model: ${d.modelUsed} · Saved to Trading Signals database.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }

                else -> Unit
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
