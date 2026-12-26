package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsDeepPurple
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.OutfitFontFamily

/**
 * Signature DMQS Claymorphism Card with soft elevation, crisp hairline border, and rounded surface.
 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = DmqsTheme.colors.cardBorder,
    elevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val shadowColor = if (DmqsTheme.colors.isDark) Color.Black.copy(alpha = 0.45f)
    else DmqsPurple.copy(alpha = 0.08f)

    Surface(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Vibrant Purple Gradient Pill CTA matching the reference screens ("Get Started ->", "Run Backtest ->", "Save").
 */
@Composable
fun DmqsGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: ImageVector? = null,
    leadingIcon: ImageVector? = null,
    testTag: String = "dmqs_primary_button",
    height: Dp = 52.dp
) {
    val shape = RoundedCornerShape(height / 2)
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(DmqsPurple, DmqsDeepPurple))
    } else {
        Brush.horizontalGradient(
            listOf(
                DmqsPurple.copy(alpha = 0.45f),
                DmqsDeepPurple.copy(alpha = 0.45f)
            )
        )
    }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .height(height)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = DmqsPurple.copy(alpha = 0.35f),
                spotColor = DmqsDeepPurple.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(gradient)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Standard top header bar matching screens 3..15 in the reference image.
 */
@Composable
fun DmqsTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Navigate Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
fun DmqsCloseIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("top_bar_close_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Segmented Pill Tabs matching Market Analysis, Backtesting Center, Signals, Strategy Lab, Reports, Analytics, Code Workspace.
 */
@Composable
fun DmqsSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val containerShape = RoundedCornerShape(16.dp)
    val rowModifier = if (scrollable) {
        Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(DmqsTheme.colors.subtleSurface)
            .border(1.dp, DmqsTheme.colors.cardBorder, containerShape)
            .horizontalScroll(rememberScrollState())
            .padding(4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(DmqsTheme.colors.subtleSurface)
            .border(1.dp, DmqsTheme.colors.cardBorder, containerShape)
            .padding(4.dp)
    }

    Row(
        modifier = modifier.then(rowModifier),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val itemShape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .then(if (scrollable) Modifier else Modifier.weight(1f))
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(itemShape)
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(DmqsPurple, DmqsDeepPurple))
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onSelect(index) }
                    .testTag("tab_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Custom DMQS Research AI logo mark (4 rounded ascending bars + sweeping upward arrow).
 */
@Composable
fun DmqsLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    onDark: Boolean = false
) {
    val barColor1 = if (onDark) Color.White.copy(alpha = 0.85f) else DmqsPurple
    val barColor2 = if (onDark) Color.White else DmqsDeepPurple
    val arrowColor = if (onDark) Color(0xFF75F0BA) else DmqsGreen

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.13f
        val gap = w * 0.08f
        val startX = w * 0.11f
        val heights = listOf(0.28f, 0.42f, 0.56f, 0.72f)

        heights.forEachIndexed { idx, frac ->
            val bh = h * frac
            val x = startX + idx * (barWidth + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        if (idx == 3) arrowColor else barColor1,
                        barColor2
                    )
                ),
                topLeft = Offset(x, h * 0.90f - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }

        val arrowPath = Path().apply {
            moveTo(w * 0.12f, h * 0.50f)
            quadraticTo(w * 0.46f, h * 0.42f, w * 0.84f, h * 0.12f)
        }
        drawPath(
            path = arrowPath,
            brush = Brush.linearGradient(listOf(if (onDark) Color.White else DmqsBlue, arrowColor)),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Arrow head
        val head = Path().apply {
            moveTo(w * 0.67f, h * 0.11f)
            lineTo(w * 0.86f, h * 0.10f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(
            path = head,
            color = arrowColor,
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Honest transparent badge disclosing simulated research data or demo preparation state.
 */
@Composable
fun DataSourceBanner(
    text: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val bg = if (isWarning) DmqsTheme.colors.warningContainer else DmqsTheme.colors.infoContainer
    val fg = if (isWarning) {
        if (DmqsTheme.colors.isDark) DmqsTheme.colors.warning else Color(0xFF8C6600)
    } else DmqsTheme.colors.info

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Rounded purple pill progress bar (used in AI Confidence indicator).
 */
@Composable
fun DmqsConfidenceBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = DmqsPurple
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "confidence_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(10.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(listOf(color, DmqsDeepPurple))
                )
        )
    }
}

@Composable
fun DmqsSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = DmqsTheme.colors.subtleSurface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String = "dmqs_secondary_button"
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
