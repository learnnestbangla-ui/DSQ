package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BacktestRecord
import com.example.data.RiskConfig
import com.example.data.Strategy
import com.example.data.TradingSignal
import com.example.ui.components.ClayCard
import com.example.ui.components.DmqsLogoMark
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsDeepPurple
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.DmqsYellow
import com.example.ui.theme.OutfitFontFamily
import com.example.viewmodel.DmqsScreen
import java.util.Calendar

/**
 * SCREEN 02 — Home Dashboard reproducing the exact composition of the DMQS reference.
 */
@Composable
fun HomeDashboardScreen(
    displayName: String,
    strategies: List<Strategy>,
    backtests: List<BacktestRecord>,
    signals: List<TradingSignal>,
    riskConfig: RiskConfig?,
    onNavigate: (DmqsScreen) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning,"
        in 12..17 -> "Good afternoon,"
        else -> "Good evening,"
    }
    val shortName = displayName.substringBefore(" ").ifBlank { "Trader" }
    val demoLocked = riskConfig?.emergencyLocked ?: true

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigate(DmqsScreen.STRATEGY_LAB) },
                    modifier = Modifier.testTag("home_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Quick Navigation Menu",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Signal Alerts",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onNavigate(DmqsScreen.SETTINGS) }
                        .testTag("home_profile_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.dmqs_trader_avatar_1798273941199),
                        contentDescription = "Trader Profile Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(2.dp, DmqsPurple.copy(alpha = 0.3f), CircleShape)
                    )
                }
            }
        }

        // Personalized Greeting
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "$greeting\n$shortName!",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 27.sp,
                        lineHeight = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Let's explore the market together…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Vibrant Purple Gradient Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = DmqsPurple.copy(alpha = 0.40f),
                        spotColor = DmqsDeepPurple.copy(alpha = 0.40f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF7B48F6), Color(0xFF5D3CE4), Color(0xFF438CEB))
                        )
                    )
                    .clickable { onNavigate(DmqsScreen.AI_AGENT) }
                    .testTag("home_hero_card")
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DMQS Research AI",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 19.sp
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Smarter Analysis. Better Decisions.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Launch AI Agent  →",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    DmqsLogoMark(size = 70.dp, onDark = true)
                }
            }
        }

        // 3-Column Status Cards (Research READY / Demo LOCKED / Strategies N)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusClayTile(
                    icon = Icons.Rounded.VerifiedUser,
                    iconTint = DmqsGreen,
                    iconBg = DmqsTheme.colors.positiveContainer,
                    title = "Research",
                    value = "READY",
                    valueColor = DmqsGreen,
                    onClick = { onNavigate(DmqsScreen.MARKET_ANALYSIS) },
                    modifier = Modifier.weight(1f),
                    testTag = "status_research_ready"
                )
                StatusClayTile(
                    icon = Icons.Rounded.Lock,
                    iconTint = DmqsRed,
                    iconBg = DmqsTheme.colors.negativeContainer,
                    title = "Demo Exec",
                    value = if (demoLocked) "LOCKED" else "HOST REQ",
                    valueColor = DmqsRed,
                    onClick = { onNavigate(DmqsScreen.RISK_MANAGEMENT) },
                    modifier = Modifier.weight(1f),
                    testTag = "status_demo_locked"
                )
                StatusClayTile(
                    icon = Icons.Rounded.Science,
                    iconTint = DmqsPurple,
                    iconBg = DmqsTheme.colors.purpleTint,
                    title = "Strategies",
                    value = strategies.size.toString(),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { onNavigate(DmqsScreen.STRATEGY_LAB) },
                    modifier = Modifier.weight(1f),
                    testTag = "status_strategies_count"
                )
            }
        }

        // Compact Backtest / Signal Count Row
        item {
            ClayCard(contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricPill("Backtests", backtests.size.toString(), DmqsPurple)
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(DmqsTheme.colors.cardBorder)
                    )
                    MetricPill("Signals", signals.size.toString(), DmqsBlue)
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(DmqsTheme.colors.cardBorder)
                    )
                    MetricPill("Live Trading", "OFF", DmqsRed)
                }
            }
        }

        // Quick Access 4-Tile Row matching Screen 02
        item {
            Text(
                text = "Quick Access",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickAccessTile(
                    icon = Icons.Rounded.ShowChart,
                    label = "Analysis",
                    tint = DmqsBlue,
                    bg = DmqsTheme.colors.infoContainer,
                    onClick = { onNavigate(DmqsScreen.MARKET_ANALYSIS) },
                    modifier = Modifier.weight(1f),
                    testTag = "qa_analysis"
                )
                QuickAccessTile(
                    icon = Icons.Rounded.AutoGraph,
                    label = "Backtest",
                    tint = DmqsPurple,
                    bg = DmqsTheme.colors.purpleTint,
                    onClick = { onNavigate(DmqsScreen.BACKTESTING) },
                    modifier = Modifier.weight(1f),
                    testTag = "qa_backtest"
                )
                QuickAccessTile(
                    icon = Icons.Rounded.Assessment,
                    label = "Reports",
                    tint = Color(0xFFD99A00),
                    bg = DmqsTheme.colors.warningContainer,
                    onClick = { onNavigate(DmqsScreen.PERFORMANCE_REPORT) },
                    modifier = Modifier.weight(1f),
                    testTag = "qa_reports"
                )
                QuickAccessTile(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    tint = DmqsDeepPurple,
                    bg = DmqsTheme.colors.purpleTint,
                    onClick = { onNavigate(DmqsScreen.SETTINGS) },
                    modifier = Modifier.weight(1f),
                    testTag = "qa_settings"
                )
            }
        }

        // Additional Modules Grid (all 18 screens directly reachable!)
        item {
            Text(
                text = "Research Workspace",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            val modules = listOf(
                Triple("AI Agent", Icons.Rounded.Psychology, DmqsScreen.AI_AGENT),
                Triple("Signals", Icons.Rounded.Notifications, DmqsScreen.SIGNALS),
                Triple("Charts", Icons.Rounded.CandlestickChart, DmqsScreen.CHART_VIEW),
                Triple("Risk Mgmt", Icons.Rounded.Shield, DmqsScreen.RISK_MANAGEMENT),
                Triple("Journal", Icons.Rounded.EditNote, DmqsScreen.JOURNAL_NOTE),
                Triple("Code Lab", Icons.Rounded.Code, DmqsScreen.CODE_WORKSPACE),
                Triple("Sketch", Icons.Rounded.Brush, DmqsScreen.DRAWING_SKETCH),
                Triple("Analytics", Icons.Rounded.Assessment, DmqsScreen.DETAILED_ANALYTICS)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (title, icon, target) ->
                            ClayCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("module_${target.name.lowercase()}"),
                                onClick = { onNavigate(target) },
                                contentPadding = PaddingValues(12.dp),
                                cornerRadius = 16.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DmqsTheme.colors.purpleTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = DmqsPurple,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            Text(
                text = "Recent Research Activity",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            ClayCard {
                if (signals.isEmpty() && backtests.isEmpty()) {
                    Text(
                        text = "No saved runs yet. Run a backtest or launch the AI Research Agent to populate activity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    signals.take(2).forEach { sig ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (sig.action) {
                                            "BUY" -> DmqsGreen
                                            "SELL" -> DmqsRed
                                            else -> DmqsYellow
                                        }
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${sig.action} ${sig.pair} (${sig.timeframe}) · ${sig.confidence}% conf.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    backtests.take(2).forEach { bt ->
                        val sign = if (bt.totalReturnPct >= 0) "+" else ""
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(DmqsPurple)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Backtest: ${bt.strategyName} ($sign${"%.2f".format(bt.totalReturnPct)}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun StatusClayTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    ClayCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = tint.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(18.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetricPill(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
