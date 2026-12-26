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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Strategy
import com.example.quant.MarketDataEngine
import com.example.ui.components.ClayCard
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsDeepPurple
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.OutfitFontFamily

/**
 * SCREEN 07 — Strategy Laboratory matching the DMQS reference design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyLabScreen(
    strategies: List<Strategy>,
    onSaveStrategy: (Strategy, Boolean) -> Unit,
    onDuplicateStrategy: (Strategy) -> Unit,
    onDeleteStrategy: (String) -> Unit,
    onRunBacktest: (Strategy) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val tabs = listOf("Popular", "Custom", "AI Ideas")
    val cats = listOf("POPULAR", "CUSTOM", "AI_IDEAS")
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingStrategy by remember { mutableStateOf<Strategy?>(null) }
    var isNewEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Strategy?>(null) }

    val filtered = remember(strategies, selectedTab) {
        strategies.filter { it.category == cats[selectedTab] }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    isNewEditor = true
                    editingStrategy = Strategy(
                        name = "",
                        subtitle = "Custom Rule Set",
                        category = "CUSTOM",
                        indicators = listOf("EMA 20", "RSI 14"),
                        pair = "EUR/USD",
                        timeframe = "M15",
                        stopLossPips = 25.0,
                        takeProfitPips = 50.0,
                        tested = false
                    )
                },
                containerColor = DmqsPurple,
                contentColor = Color.White,
                modifier = Modifier.testTag("strategy_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Strategy")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DmqsTopBar(
                title = "Strategy Laboratory",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = {
                        isNewEditor = true
                        editingStrategy = Strategy(category = "CUSTOM", tested = false)
                    }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "New Strategy", tint = DmqsPurple)
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DmqsSegmentedTabs(tabs = tabs, selectedIndex = selectedTab, onSelect = { selectedTab = it })
                }

                if (filtered.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No strategies in ${tabs[selectedTab]} yet.", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text("Tap + to build a custom rule-based strategy and backtest it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(filtered, key = { it.id.ifBlank { it.name } }) { strat ->
                        ClayCard(
                            onClick = {
                                isNewEditor = false
                                editingStrategy = strat
                            },
                            cornerRadius = 18.dp,
                            modifier = Modifier.testTag("strategy_card_${strat.name.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DmqsTheme.colors.infoContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (strat.category == "AI_IDEAS") Icons.Rounded.Science else Icons.Rounded.AutoGraph,
                                        contentDescription = null,
                                        tint = DmqsPurple,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strat.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        strat.subtitle.ifBlank { strat.indicators.joinToString(" + ") },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val badgeText = if (strat.tested && strat.lastReturnPct != null) {
                                        val s = if (strat.lastReturnPct >= 0) "+" else ""
                                        "Tested: $s${"%.2f".format(strat.lastReturnPct)}% · WR ${"%.0f".format(strat.lastWinRatePct ?: 0.0)}%"
                                    } else {
                                        "Untested · ${strat.pair} ${strat.timeframe}"
                                    }
                                    val badgeColor = when {
                                        !strat.tested -> MaterialTheme.colorScheme.onSurfaceVariant
                                        (strat.lastReturnPct ?: 0.0) >= 0 -> DmqsGreen
                                        else -> DmqsRed
                                    }
                                    Text(badgeText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = badgeColor)
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(DmqsPurple, DmqsDeepPurple)))
                                        .clickable { onRunBacktest(strat) }
                                        .testTag("strategy_play_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Backtest ${strat.name}", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    editingStrategy?.let { current ->
        var name by remember(current) { mutableStateOf(current.name) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var entry by remember(current) { mutableStateOf(current.entryCondition) }
        var exit by remember(current) { mutableStateOf(current.exitCondition) }
        var sl by remember(current) { mutableStateOf(current.stopLossPips.toInt().toString()) }
        var tp by remember(current) { mutableStateOf(current.takeProfitPips.toInt().toString()) }
        var pair by remember(current) { mutableStateOf(current.pair) }
        var tf by remember(current) { mutableStateOf(current.timeframe) }

        ModalBottomSheet(
            onDismissRequest = { editingStrategy = null },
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
                    if (isNewEditor) "Create Strategy" else "Configure Strategy",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = OutfitFontFamily)
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Strategy Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Indicators / Summary") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = entry, onValueChange = { entry = it }, label = { Text("Entry Conditions") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                OutlinedTextField(value = exit, onValueChange = { exit = it }, label = { Text("Exit Conditions") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = sl, onValueChange = { sl = it.filter(Char::isDigit) }, label = { Text("SL (Pips)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = tp, onValueChange = { tp = it.filter(Char::isDigit) }, label = { Text("TP (Pips)") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketDataEngine.SUPPORTED_PAIRS.forEach { p ->
                        TextButton(onClick = { pair = p }) {
                            Text(p, color = if (pair == p) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketDataEngine.SUPPORTED_TIMEFRAMES.forEach { t ->
                        TextButton(onClick = { tf = t }) {
                            Text(t, color = if (tf == t) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                DmqsGradientButton(
                    text = if (isNewEditor) "Save Strategy" else "Update Strategy",
                    onClick = {
                        onSaveStrategy(
                            current.copy(
                                name = name.ifBlank { "Custom Strategy" },
                                subtitle = subtitle,
                                entryCondition = entry,
                                exitCondition = exit,
                                stopLossPips = sl.toDoubleOrNull() ?: 25.0,
                                takeProfitPips = tp.toDoubleOrNull() ?: 50.0,
                                pair = pair,
                                timeframe = tf
                            ),
                            isNewEditor
                        )
                        editingStrategy = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isNewEditor && current.id.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            onDuplicateStrategy(current)
                            editingStrategy = null
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Duplicate")
                        }
                        TextButton(onClick = {
                            deleteCandidate = current
                            editingStrategy = null
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = DmqsRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = DmqsRed)
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { strat ->
        DmqsConfirmDialog(
            title = "Delete Strategy",
            message = "Permanently remove '${strat.name}' from Strategy Laboratory?",
            confirmLabel = "Delete",
            isDestructive = true,
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                onDeleteStrategy(strat.id)
                deleteCandidate = null
            }
        )
    }
}
