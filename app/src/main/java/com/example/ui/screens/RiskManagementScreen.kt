package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RiskConfig
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsCloseIconButton
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.DmqsYellow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * SCREEN 08 — Risk Management matching the DMQS reference design.
 */
@Composable
fun RiskManagementScreen(
    riskConfig: RiskConfig?,
    onSaveRiskConfig: (RiskConfig) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val initial = riskConfig ?: RiskConfig()
    var positionSize by remember(initial) { mutableDoubleStateOf(initial.positionSizePct) }
    var riskPerTrade by remember(initial) { mutableDoubleStateOf(initial.riskPerTradePct) }
    var stopLoss by remember(initial) { mutableDoubleStateOf(initial.stopLossPips) }
    var takeProfit by remember(initial) { mutableDoubleStateOf(initial.takeProfitPips) }
    var dailyLossLimit by remember(initial) { mutableDoubleStateOf(initial.dailyLossLimitPct) }
    var maxOpenPos by remember(initial) { mutableLongStateOf(initial.maxOpenPositions) }
    var maxDrawdown by remember(initial) { mutableDoubleStateOf(initial.maxDrawdownPct) }
    var maxConsec by remember(initial) { mutableLongStateOf(initial.maxConsecutiveLosses) }
    var emergencyLocked by remember(initial) { mutableStateOf(initial.emergencyLocked) }

    val statusTriple = when {
        emergencyLocked -> Triple("LOCKED (SAFE)", DmqsGreen, DmqsTheme.colors.positiveContainer)
        riskPerTrade > 2.5 || dailyLossLimit > 6.0 -> Triple("HIGH RISK", DmqsRed, DmqsTheme.colors.negativeContainer)
        riskPerTrade > 1.5 || dailyLossLimit > 4.0 -> Triple("CAUTION", Color(0xFFB58900), DmqsTheme.colors.warningContainer)
        else -> Triple("SAFE RESEARCH", DmqsGreen, DmqsTheme.colors.positiveContainer)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Risk Management",
            onBack = onBack,
            trailing = { DmqsCloseIconButton(onClick = onBack) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DataSourceBanner(
                    text = "Defaults (1% risk, 3% daily limit, 3 positions) are research testing baselines — not guaranteed safe limits.",
                    isWarning = true
                )
            }

            // Risk Settings Card
            item {
                ClayCard {
                    Text(
                        "Risk Settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))

                    RiskSliderRow("Position Size", "${"%.1f".format(positionSize)}% of Capital", positionSize.toFloat(), 0.5f..5.0f) { positionSize = it.toDouble() }
                    RiskSliderRow("Risk per Trade", "${"%.1f".format(riskPerTrade)}%", riskPerTrade.toFloat(), 0.2f..5.0f) { riskPerTrade = it.toDouble() }
                    RiskSliderRow("Stop Loss", "${stopLoss.toInt()} Pips", stopLoss.toFloat(), 5f..150f) { stopLoss = it.toDouble() }
                    RiskSliderRow("Take Profit", "${takeProfit.toInt()} Pips", takeProfit.toFloat(), 10f..300f) { takeProfit = it.toDouble() }
                    RiskSliderRow("Daily Loss Limit", "${"%.1f".format(dailyLossLimit)}%", dailyLossLimit.toFloat(), 1.0f..10.0f) { dailyLossLimit = it.toDouble() }
                    RiskSliderRow("Max Open Positions", "$maxOpenPos", maxOpenPos.toFloat(), 1f..10f) { maxOpenPos = it.toLong() }
                    RiskSliderRow("Max Drawdown Limit", "${"%.0f".format(maxDrawdown)}%", maxDrawdown.toFloat(), 3f..30f) { maxDrawdown = it.toDouble() }
                    RiskSliderRow("Max Consecutive Losses", "$maxConsec", maxConsec.toFloat(), 1f..12f) { maxConsec = it.toLong() }
                }
            }

            // Emergency Execution Lock Toggle
            item {
                ClayCard(
                    containerColor = if (emergencyLocked) DmqsTheme.colors.negativeContainer else MaterialTheme.colorScheme.surface,
                    borderColor = if (emergencyLocked) DmqsRed.copy(alpha = 0.3f) else DmqsTheme.colors.cardBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (emergencyLocked) DmqsRed else DmqsPurple
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Emergency Execution Lock", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Real trading is hard-disabled. Demo MT5 bridge requires a Windows host.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = emergencyLocked,
                            onCheckedChange = { emergencyLocked = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = DmqsRed),
                            modifier = Modifier.testTag("emergency_lock_switch")
                        )
                    }
                }
            }

            // Risk Status Indicator Banner matching Screen 08 green SAFE card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(statusTriple.third)
                        .border(1.5.dp, statusTriple.second.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (statusTriple.first.contains("HIGH")) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusTriple.second,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Risk Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            statusTriple.first,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                            color = statusTriple.second
                        )
                    }
                }
            }

            item {
                DmqsGradientButton(
                    text = "Save Risk Rules",
                    onClick = {
                        onSaveRiskConfig(
                            RiskConfig(
                                positionSizePct = positionSize,
                                riskPerTradePct = riskPerTrade,
                                stopLossPips = stopLoss,
                                takeProfitPips = takeProfit,
                                dailyLossLimitPct = dailyLossLimit,
                                maxOpenPositions = maxOpenPos,
                                maxDrawdownPct = maxDrawdown,
                                maxConsecutiveLosses = maxConsec,
                                emergencyLocked = emergencyLocked
                            )
                        )
                    },
                    testTag = "save_risk_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun RiskSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = DmqsPurple
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = DmqsPurple,
                activeTrackColor = DmqsPurple,
                inactiveTrackColor = DmqsTheme.colors.purpleTint
            )
        )
    }
}
