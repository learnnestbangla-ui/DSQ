package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.UserProfile
import com.example.ui.components.ClayCard
import com.example.ui.components.DmqsCloseIconButton
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSecondaryButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.ThemeMode

/**
 * SCREEN 12 — Settings matching the DMQS reference design.
 */
@Composable
fun SettingsScreen(
    displayName: String,
    profile: UserProfile?,
    currentThemeMode: ThemeMode,
    onChangeTheme: (ThemeMode) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onUpdateNotifications: (Boolean, Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onClearBacktests: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showResetDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(displayName) { mutableStateOf(displayName) }

    val signalAlerts = profile?.signalAlertsEnabled ?: true
    val summaryAlerts = profile?.researchSummaryEnabled ?: true

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Settings",
            onBack = onBack,
            trailing = { DmqsCloseIconButton(onClick = onBack) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Card
            item {
                ClayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.dmqs_trader_avatar_1798273941199),
                            contentDescription = "Trader Profile Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, DmqsPurple.copy(alpha = 0.3f), CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                displayName.ifBlank { "Trader" },
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Local Device Workspace · No Account Required",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Mode: Research Only · Demo Prepared",
                                style = MaterialTheme.typography.labelSmall,
                                color = DmqsPurple
                            )
                        }
                        IconButton(
                            onClick = {
                                nameDraft = displayName
                                showEditNameDialog = true
                            },
                            modifier = Modifier.testTag("settings_edit_name_button")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit Display Name",
                                tint = DmqsPurple
                            )
                        }
                    }
                }
            }

            // App Appearance (Light / Dark / System)
            item {
                ClayCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(Icons.Rounded.Brightness6, DmqsBlue, DmqsTheme.colors.infoContainer)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("App Appearance", style = MaterialTheme.typography.titleMedium)
                            Text("Light / Dark Mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val modes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
                    DmqsSegmentedTabs(
                        tabs = listOf("Light", "Dark", "System"),
                        selectedIndex = modes.indexOf(currentThemeMode).coerceAtLeast(0),
                        onSelect = { idx -> onChangeTheme(modes[idx]) }
                    )
                }
            }

            // Notifications
            item {
                ClayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.Notifications, DmqsPurple, DmqsTheme.colors.purpleTint)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Signal Alerts", style = MaterialTheme.typography.titleMedium)
                            Text("Notify on new AI signal logs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = signalAlerts,
                            onCheckedChange = { onUpdateNotifications(it, summaryAlerts) },
                            colors = SwitchDefaults.colors(checkedTrackColor = DmqsPurple)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.width(50.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Research Summary", style = MaterialTheme.typography.bodyMedium)
                            Text("Weekly backtest digest toggle", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = summaryAlerts,
                            onCheckedChange = { onUpdateNotifications(signalAlerts, it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = DmqsPurple)
                        )
                    }
                }
            }

            // Data Management & About
            item {
                ClayCard {
                    SettingsActionRow(
                        icon = Icons.Rounded.CloudUpload,
                        iconTint = DmqsBlue,
                        iconBg = DmqsTheme.colors.infoContainer,
                        title = "Backup & Export Data",
                        subtitle = "Export strategies & research log as JSON",
                        onClick = onExportBackup,
                        testTag = "settings_backup_row"
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Delete,
                        iconTint = DmqsRed,
                        iconBg = DmqsTheme.colors.negativeContainer,
                        title = "Clear Backtest History",
                        subtitle = "Remove saved simulation runs",
                        onClick = { showClearDialog = true },
                        testTag = "settings_clear_history_row"
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.RestartAlt,
                        iconTint = DmqsPurple,
                        iconBg = DmqsTheme.colors.purpleTint,
                        title = "Reset Settings",
                        subtitle = "Restore conservative research defaults",
                        onClick = { showResetDialog = true },
                        testTag = "settings_reset_row"
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Info,
                        iconTint = DmqsPurple,
                        iconBg = DmqsTheme.colors.purpleTint,
                        title = "About DMQS Research AI",
                        subtitle = "Version 1.0.0 · Security & MT5 Status",
                        onClick = { showAboutDialog = true },
                        testTag = "settings_about_row"
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showResetDialog) {
        DmqsConfirmDialog(
            title = "Confirm Action",
            message = "Are you sure you want to reset all settings to conservative research defaults?",
            confirmLabel = "Reset",
            isDestructive = false,
            onDismiss = { showResetDialog = false },
            onConfirm = {
                showResetDialog = false
                onResetSettings()
            }
        )
    }

    if (showClearDialog) {
        DmqsConfirmDialog(
            title = "Clear Backtest History",
            message = "This will permanently delete your stored backtest records from this device.",
            confirmLabel = "Clear All",
            isDestructive = true,
            onDismiss = { showClearDialog = false },
            onConfirm = {
                showClearDialog = false
                onClearBacktests()
            }
        )
    }

    if (showEditNameDialog) {
        Dialog(onDismissRequest = { showEditNameDialog = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Edit Display Name",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = OutfitFontFamily, fontSize = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Stored only on this device. No account is needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_name_input")
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DmqsSecondaryButton(
                            text = "Cancel",
                            onClick = { showEditNameDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        DmqsGradientButton(
                            text = "Save",
                            onClick = {
                                onUpdateDisplayName(nameDraft.ifBlank { "Trader" })
                                showEditNameDialog = false
                            },
                            testTag = "settings_save_name_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        DmqsConfirmDialog(
            title = "DMQS Research AI v1.0.0",
            message = "RESEARCH MODE: ENABLED\nREAL TRADING: DISABLED\nDEMO EXECUTION: PREPARED (Windows MT5 host required).\n\nAll data stays locally on this device with no account required. All charts display simulated historical samples unless you import your own OHLC CSV.",
            confirmLabel = "OK",
            showCancel = false,
            isDestructive = false,
            onDismiss = { showAboutDialog = false },
            onConfirm = { showAboutDialog = false }
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconTint, iconBg)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * SCREEN 16 — Long Press / Note Options Bottom Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteOptionsBottomSheet(
    title: String,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "Note Options",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
            OptionRow(Icons.Rounded.FolderOpen, "Open", MaterialTheme.colorScheme.onSurface, onOpen)
            OptionRow(Icons.Rounded.Share, "Share", MaterialTheme.colorScheme.onSurface, onShare)
            OptionRow(Icons.Rounded.DriveFileRenameOutline, "Rename", MaterialTheme.colorScheme.onSurface, onRename)
            OptionRow(Icons.Rounded.ContentCopy, "Duplicate", MaterialTheme.colorScheme.onSurface, onDuplicate)
            OptionRow(Icons.Rounded.Delete, "Delete", DmqsRed, onDelete)
        }
    }
}

/**
 * SCREEN 17 — Export Options Bottom Sheet (only genuinely supported formats).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportOptionsBottomSheet(
    title: String,
    includeCsv: Boolean,
    onExportPdf: () -> Unit,
    onExportCsvOrTxt: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            OptionRow(Icons.Rounded.PictureAsPdf, "Export as PDF", DmqsPurple, onExportPdf)
            OptionRow(
                if (includeCsv) Icons.Rounded.TableChart else Icons.Rounded.TextSnippet,
                if (includeCsv) "Export as CSV" else "Export as TXT",
                DmqsBlue,
                onExportCsvOrTxt
            )
            OptionRow(Icons.Rounded.Description, "Export as Markdown", MaterialTheme.colorScheme.onSurface, onExportMarkdown)
            Spacer(Modifier.height(14.dp))
            DmqsGradientButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OptionRow(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}

/**
 * SCREEN 18 — Claymorphism Confirmation Dialog matching reference design.
 */
@Composable
fun DmqsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    showCancel: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDestructive) DmqsTheme.colors.negativeContainer else DmqsTheme.colors.purpleTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDestructive) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (isDestructive) DmqsRed else DmqsPurple,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = OutfitFontFamily, fontSize = 21.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showCancel) {
                        DmqsSecondaryButton(
                            text = "Cancel",
                            onClick = onDismiss,
                            testTag = "dialog_cancel_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (isDestructive) {
                        DmqsSecondaryButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            containerColor = DmqsRed,
                            contentColor = Color.White,
                            testTag = "dialog_confirm_button",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        DmqsGradientButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            testTag = "dialog_confirm_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
