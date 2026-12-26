package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TradingSignal
import com.example.quant.MarketDataEngine
import com.example.ui.components.ClayCard
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * SCREEN 06 — Trading Signals matching the DMQS reference design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradingSignalsScreen(
    signals: List<TradingSignal>,
    onArchiveSignal: (String, Boolean) -> Unit,
    onDeleteSignal: (String) -> Unit,
    onOpenAiAgent: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSignal by remember { mutableStateOf<TradingSignal?>(null) }
    var deleteCandidate by remember { mutableStateOf<TradingSignal?>(null) }

    val filtered = remember(signals, selectedTab) {
        if (selectedTab == 0) signals.filter { !it.archived }
        else signals.filter { it.archived }
    }

    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(title = "Trading Signals", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DmqsSegmentedTabs(
                    tabs = listOf("Latest", "History"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            if (filtered.isEmpty()) {
                item {
                    ClayCard {
                        Text(
                            text = if (selectedTab == 0) "No active signals saved yet." else "No archived signals yet.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Run the AI Research Agent to generate and save BUY, SELL, or NO TRADE analyses backed by computed indicators.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        DmqsGradientButton(
                            text = "Launch AI Research Agent",
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenAiAgent,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id.ifBlank { "${it.pair}_${it.createdAt}" } }) { sig ->
                    val (accent, container, icon) = when (sig.action) {
                        "BUY" -> Triple(DmqsGreen, DmqsTheme.colors.positiveContainer, Icons.Rounded.ArrowUpward)
                        "SELL" -> Triple(DmqsRed, DmqsTheme.colors.negativeContainer, Icons.Rounded.ArrowDownward)
                        else -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, DmqsTheme.colors.subtleSurface, Icons.Rounded.HorizontalRule)
                    }
                    val ts = if (sig.createdAt > 0L) dateFormat.format(java.util.Date(sig.createdAt)) else "Pending"

                    ClayCard(cornerRadius = 18.dp, modifier = Modifier.testTag("signal_card_${sig.action.lowercase()}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(container),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = sig.action, tint = accent, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sig.action.replace("_", " "),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = accent
                                )
                                Text(
                                    text = "${sig.pair} · ${sig.timeframe}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Confidence: ${sig.confidence}%  ·  $ts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(container)
                                .clickable { selectedSignal = sig }
                                .testTag("signal_view_details_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "View Details",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
                                    color = accent
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    selectedSignal?.let { sig ->
        ModalBottomSheet(
            onDismissRequest = { selectedSignal = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${sig.action.replace("_", " ")} · ${sig.pair} (${sig.timeframe})",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = OutfitFontFamily),
                    color = when (sig.action) {
                        "BUY" -> DmqsGreen
                        "SELL" -> DmqsRed
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    "Condition: ${sig.marketCondition} · Confidence: ${sig.confidence}% · Source: ${sig.dataSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DmqsTheme.colors.subtleSurface)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PriceDetail("Entry", MarketDataEngine.formatPrice(sig.pair, sig.entryPrice))
                    PriceDetail("Stop Loss", MarketDataEngine.formatPrice(sig.pair, sig.stopLoss))
                    PriceDetail("Take Profit", MarketDataEngine.formatPrice(sig.pair, sig.takeProfit))
                    PriceDetail("R:R", sig.riskReward)
                }

                Text("Reasoning", style = MaterialTheme.typography.titleMedium)
                Text(sig.reasoning, style = MaterialTheme.typography.bodySmall)

                if (sig.supportingEvidence.isNotEmpty()) {
                    Text("Supporting Evidence", style = MaterialTheme.typography.labelLarge, color = DmqsGreen)
                    sig.supportingEvidence.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
                if (sig.reasonsAgainst.isNotEmpty()) {
                    Text("Reasons Against", style = MaterialTheme.typography.labelLarge, color = DmqsRed)
                    sig.reasonsAgainst.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        onArchiveSignal(sig.id, !sig.archived)
                        selectedSignal = null
                    }) {
                        Text(if (sig.archived) "Restore" else "Move to History", color = DmqsPurple)
                    }
                    TextButton(onClick = {
                        deleteCandidate = sig
                        selectedSignal = null
                    }) {
                        Text("Delete", color = DmqsRed)
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        DmqsConfirmDialog(
            title = "Delete Signal",
            message = "Remove the ${target.action} ${target.pair} signal from your research log?",
            confirmLabel = "Delete",
            isDestructive = true,
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                onDeleteSignal(target.id)
                deleteCandidate = null
            }
        )
    }
}

@Composable
private fun PriceDetail(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
