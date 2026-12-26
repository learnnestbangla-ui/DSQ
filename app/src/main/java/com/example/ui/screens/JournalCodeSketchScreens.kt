package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CodeFile
import com.example.data.ResearchNote
import com.example.export.ExportService
import com.example.quant.CodeTemplates
import com.example.quant.MarketSnapshot
import com.example.ui.components.ClayCard
import com.example.ui.components.DataSourceBanner
import com.example.ui.components.DmqsGradientButton
import com.example.ui.components.DmqsSegmentedTabs
import com.example.ui.components.DmqsTopBar
import com.example.ui.theme.DmqsBlue
import com.example.ui.theme.DmqsGreen
import com.example.ui.theme.DmqsPurple
import com.example.ui.theme.DmqsRed
import com.example.ui.theme.DmqsTheme
import com.example.ui.theme.DmqsYellow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * SCREEN 13 — New Note / Research Journal + Notes History with Long-Press Options (Screen 16).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JournalNoteScreen(
    notes: List<ResearchNote>,
    activeNote: ResearchNote?,
    onSaveNote: (ResearchNote, Boolean) -> Unit,
    onDuplicateNote: (ResearchNote) -> Unit,
    onRenameNote: (ResearchNote, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onExportNoteRequest: (ResearchNote) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingId by remember(activeNote) { mutableStateOf(activeNote?.id ?: "") }
    var title by remember(activeNote) { mutableStateOf(activeNote?.title ?: "Market Analysis Notes") }
    var body by remember(activeNote) { mutableStateOf(activeNote?.content ?: "") }
    var pairTag by remember(activeNote) { mutableStateOf(activeNote?.pairTag ?: "EUR/USD") }
    var bold by remember(activeNote) { mutableStateOf(activeNote?.boldEnabled ?: false) }
    var italic by remember(activeNote) { mutableStateOf(activeNote?.italicEnabled ?: false) }
    var underline by remember(activeNote) { mutableStateOf(activeNote?.underlineEnabled ?: false) }
    var align by remember(activeNote) { mutableStateOf(activeNote?.alignment ?: "LEFT") }
    var attachedUri by remember(activeNote) { mutableStateOf(activeNote?.attachedImageUri) }

    var optionsNote by remember { mutableStateOf<ResearchNote?>(null) }
    var renameNote by remember { mutableStateOf<ResearchNote?>(null) }
    var deleteCandidate by remember { mutableStateOf<ResearchNote?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) attachedUri = uri.toString()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = if (selectedTab == 0) "New Note" else "Research Journal",
            onBack = onBack,
            trailing = {
                DmqsGradientButton(
                    text = "Save",
                    height = 40.dp,
                    onClick = {
                        val isNew = editingId.isBlank()
                        onSaveNote(
                            ResearchNote(
                                id = editingId,
                                title = title.ifBlank { "Research Note" },
                                content = body,
                                pairTag = pairTag,
                                attachedImageUri = attachedUri,
                                boldEnabled = bold,
                                italicEnabled = italic,
                                underlineEnabled = underline,
                                alignment = align
                            ),
                            isNew
                        )
                    },
                    testTag = "note_save_button"
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DmqsSegmentedTabs(
                tabs = listOf("Editor", "History (${notes.size})"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                )

                // Formatting Toolbar Strip matching Screen 13
                ClayCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { bold = !bold }) {
                            Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = if (bold) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { italic = !italic }) {
                            Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = if (italic) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { underline = !underline }) {
                            Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", tint = if (underline) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { body = if (body.isBlank()) "• " else "$body\n• " }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Bullet List", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { align = "LEFT" }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = "Align Left", tint = if (align == "LEFT") DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { align = "CENTER" }) {
                            Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Align Center", tint = if (align == "CENTER") DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { align = "RIGHT" }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, contentDescription = "Align Right", tint = if (align == "RIGHT") DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Rounded.Image, contentDescription = "Insert Chart Image", tint = DmqsPurple)
                        }
                    }
                }

                // Pair Tag Chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EUR/USD", "GBP/USD", "XAU/USD").forEach { p ->
                        val active = pairTag == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) DmqsTheme.colors.purpleTint else MaterialTheme.colorScheme.surface)
                                .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(10.dp))
                                .clickable { pairTag = p }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(p, style = MaterialTheme.typography.labelSmall, color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = { Text("EUR/USD shows strong structure above support…") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None,
                        textAlign = when (align) {
                            "CENTER" -> TextAlign.Center
                            "RIGHT" -> TextAlign.End
                            else -> TextAlign.Start
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("note_body_input")
                )

                if (!attachedUri.isNullOrBlank()) {
                    AsyncImage(
                        model = attachedUri,
                        contentDescription = "Attached Research Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(Modifier.height(8.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    if (notes.isEmpty()) {
                        item {
                            ClayCard {
                                Text("No saved notes yet.", style = MaterialTheme.typography.titleMedium)
                                Text("Switch to Editor to log your first market observation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(notes, key = { it.id.ifBlank { it.title } }) { n ->
                            ClayCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            editingId = n.id
                                            title = n.title
                                            body = n.content
                                            pairTag = n.pairTag
                                            bold = n.boldEnabled
                                            italic = n.italicEnabled
                                            underline = n.underlineEnabled
                                            align = n.alignment
                                            attachedUri = n.attachedImageUri
                                            selectedTab = 0
                                        },
                                        onLongClick = { optionsNote = n }
                                    )
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.titleMedium)
                                        Text(n.content.ifBlank { "(Empty note)" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    TextButton(onClick = { optionsNote = n }) {
                                        Text("Options", color = DmqsPurple)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Screen 16 — Long Press Note Options Bottom Sheet
    optionsNote?.let { n ->
        NoteOptionsBottomSheet(
            title = n.title,
            onOpen = {
                editingId = n.id
                title = n.title
                body = n.content
                pairTag = n.pairTag
                selectedTab = 0
                optionsNote = null
            },
            onShare = {
                optionsNote = null
                onExportNoteRequest(n)
            },
            onRename = {
                renameNote = n
                optionsNote = null
            },
            onDuplicate = {
                onDuplicateNote(n)
                optionsNote = null
            },
            onDelete = {
                deleteCandidate = n
                optionsNote = null
            },
            onDismiss = { optionsNote = null }
        )
    }

    renameNote?.let { n ->
        var newName by remember(n) { mutableStateOf(n.title) }
        AlertDialog(
            onDismissRequest = { renameNote = null },
            title = { Text("Rename Note") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    onRenameNote(n, newName)
                    renameNote = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameNote = null }) { Text("Cancel") } }
        )
    }

    deleteCandidate?.let { n ->
        DmqsConfirmDialog(
            title = "Delete Research Note",
            message = "Permanently delete '${n.title}' from your journal?",
            confirmLabel = "Delete",
            isDestructive = true,
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                onDeleteNote(n.id)
                deleteCandidate = null
            }
        )
    }
}

/**
 * SCREEN 14 — Code Workspace (Files, Snippets, Terminal — honest read-only runtime note).
 */
@Composable
fun CodeWorkspaceScreen(
    files: List<CodeFile>,
    onSaveFile: (CodeFile, Boolean) -> Unit,
    onDeleteFile: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeFile by remember(files.size) { mutableStateOf(files.firstOrNull()) }
    var codeText by remember(activeFile?.id) { mutableStateOf(activeFile?.content.orEmpty()) }
    var search by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Code Workspace",
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(onClick = { showNewFileDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New File", tint = DmqsPurple)
                    }
                    IconButton(onClick = {
                        activeFile?.let {
                            ExportService.exportTextDocument(context, it.name, codeText, "text/plain")
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export Code File", tint = DmqsPurple)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DmqsSegmentedTabs(
                tabs = listOf("Files", "Snippets", "Terminal"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            when (selectedTab) {
                0 -> {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search project files…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    // File Explorer horizontal chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        files.filter { search.isBlank() || it.name.contains(search, true) || it.folder.contains(search, true) }
                            .forEach { file ->
                                val active = file.id == activeFile?.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) DmqsTheme.colors.purpleTint else MaterialTheme.colorScheme.surface)
                                        .border(1.dp, if (active) DmqsPurple else DmqsTheme.colors.cardBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            activeFile = file
                                            codeText = file.content
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, tint = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${file.folder}/${file.name}", style = MaterialTheme.typography.labelSmall, color = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                    }

                    // Line-numbered Code Editor
                    ClayCard(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        containerColor = if (DmqsTheme.colors.isDark) Color(0xFF151320) else Color(0xFFFBFBFF),
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${activeFile?.name ?: "No file"} · ${activeFile?.language ?: "Python"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DmqsPurple,
                                modifier = Modifier.weight(1f)
                            )
                            if (activeFile != null) {
                                IconButton(onClick = {
                                    onSaveFile(activeFile!!.copy(content = codeText), false)
                                }) {
                                    Icon(Icons.Rounded.Save, contentDescription = "Save File", tint = DmqsGreen)
                                }
                                IconButton(onClick = { onDeleteFile(activeFile!!.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete File", tint = DmqsRed)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = codeText,
                            onValueChange = { codeText = it },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        )
                    }
                    DataSourceBanner(text = "Supports Python, MQL5, JS/TS, HTML/CSS, JSON, SQL, MD, Bash, YAML. Export to Colab or MetaEditor to execute.")
                }

                1 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CodeTemplates.snippets) { (title, snippet) ->
                            ClayCard {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = DmqsPurple)
                                Spacer(Modifier.height(6.dp))
                                Text(snippet, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                                Spacer(Modifier.height(6.dp))
                                TextButton(onClick = {
                                    codeText = if (codeText.isBlank()) snippet else "$codeText\n\n$snippet"
                                    selectedTab = 0
                                }) {
                                    Text("Insert into Editor", color = DmqsPurple)
                                }
                            }
                        }
                    }
                }

                else -> {
                    ClayCard(
                        containerColor = Color(0xFF161522),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        Text(
                            "$ dmqs status\n" +
                                "RESEARCH MODE: ENABLED\n" +
                                "REAL TRADING: DISABLED\n" +
                                "DEMO EXECUTION: PREPARED (WINDOWS MT5 HOST REQUIRED)\n\n" +
                                "$ dmqs runtime\n" +
                                "No remote Python execution sandbox is attached to this mobile app.\n" +
                                "Export scripts to Google Colab for pandas/scikit-learn execution,\n" +
                                "or export DMQS_Demo_EA.mq5 to MetaTrader 5 MetaEditor on Windows.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = Color(0xFFC9C4F6),
                                lineHeight = 19.sp
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showNewFileDialog) {
        var newName by remember { mutableStateOf("new_strategy.py") }
        var newFolder by remember { mutableStateOf("strategies") }
        var newLang by remember { mutableStateOf("Python") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create Code File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newFolder, onValueChange = { newFolder = it }, label = { Text("Folder") }, singleLine = true)
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("File Name") }, singleLine = true)
                    OutlinedTextField(value = newLang, onValueChange = { newLang = it }, label = { Text("Language (${CodeTemplates.SUPPORTED_LANGUAGES.take(4).joinToString()})") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val created = CodeFile(folder = newFolder.ifBlank { "root" }, name = newName.ifBlank { "script.py" }, language = newLang.ifBlank { "Python" }, content = "# New DMQS research file\n")
                    onSaveFile(created, true)
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }
}

private enum class DrawTool { PEN, LINE, RECT, CIRCLE, ARROW, TEXT, ERASER }

private data class SketchElement(
    val tool: DrawTool,
    val color: Color,
    val points: List<Offset>,
    val label: String = ""
)

/**
 * SCREEN 15 — Full-screen Drawing & Sketch canvas over the live/reference candlestick backdrop.
 */
@Composable
fun DrawingSketchScreen(
    snapshot: MarketSnapshot,
    onSaveSketch: (String, String, String, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var tool by remember { mutableStateOf(DrawTool.PEN) }
    var activeColor by remember { mutableStateOf(DmqsPurple) }
    val elements = remember { mutableStateListOf<SketchElement>() }
    val redoStack = remember { mutableStateListOf<SketchElement>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var showTextDialog by remember { mutableStateOf(false) }
    var pendingTextPos by remember { mutableStateOf(Offset.Zero) }
    var textLabelInput by remember { mutableStateOf("Buy Here") }

    val palette = listOf(DmqsPurple, DmqsGreen, DmqsRed, DmqsBlue, DmqsYellow, Color(0xFF24232B))

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DmqsTopBar(
            title = "Drawing & Sketch",
            onBack = onBack,
            trailing = {
                DmqsGradientButton(
                    text = "Save",
                    height = 40.dp,
                    onClick = {
                        onSaveSketch(
                            "${snapshot.pair} ${snapshot.timeframe} Plan",
                            snapshot.pair,
                            snapshot.timeframe,
                            elements.size
                        )
                    },
                    testTag = "sketch_save_button"
                )
            }
        )

        // Floating Clay Toolbar matching Screen 15
        ClayCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolBtn(Icons.Rounded.Brush, "Pen", tool == DrawTool.PEN) { tool = DrawTool.PEN }
                ToolBtn(Icons.Rounded.HorizontalRule, "Line", tool == DrawTool.LINE) { tool = DrawTool.LINE }
                ToolBtn(Icons.Rounded.CropSquare, "Rect", tool == DrawTool.RECT) { tool = DrawTool.RECT }
                ToolBtn(Icons.Rounded.Circle, "Circle", tool == DrawTool.CIRCLE) { tool = DrawTool.CIRCLE }
                ToolBtn(Icons.Rounded.NorthEast, "Arrow", tool == DrawTool.ARROW) { tool = DrawTool.ARROW }
                ToolBtn(Icons.Rounded.TextFields, "Text", tool == DrawTool.TEXT) { tool = DrawTool.TEXT }
                ToolBtn(Icons.Rounded.CleaningServices, "Erase", tool == DrawTool.ERASER) { tool = DrawTool.ERASER }
                IconButton(onClick = {
                    if (elements.isNotEmpty()) redoStack.add(elements.removeAt(elements.lastIndex))
                }) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo") }
                IconButton(onClick = {
                    if (redoStack.isNotEmpty()) elements.add(redoStack.removeAt(redoStack.lastIndex))
                }) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                palette.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (activeColor == c) 3.dp else 1.dp, if (activeColor == c) Color.White else Color.Gray.copy(alpha = 0.3f), CircleShape)
                            .clickable { activeColor = c }
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    elements.clear()
                    redoStack.clear()
                }) { Text("Clear", color = DmqsRed) }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Interactive Canvas over Candlestick Backdrop
        ClayCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                val viewCandles = snapshot.candles.takeLast(36)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tool, activeColor) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activePoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = if (tool == DrawTool.PEN || tool == DrawTool.ERASER) {
                                        activePoints + change.position
                                    } else {
                                        listOf(activePoints.first(), change.position)
                                    }
                                },
                                onDragEnd = {
                                    if (activePoints.size >= 2) {
                                        val col = if (tool == DrawTool.ERASER) Color.White else activeColor
                                        elements.add(SketchElement(tool, col, activePoints))
                                        redoStack.clear()
                                    }
                                    activePoints = emptyList()
                                }
                            )
                        }
                        .pointerInput(tool) {
                            detectTapGestures { offset ->
                                if (tool == DrawTool.TEXT) {
                                    pendingTextPos = offset
                                    showTextDialog = true
                                }
                            }
                        }
                ) {
                    // Subtle faint candlestick chart backdrop
                    val minP = viewCandles.minOf { it.low }
                    val maxP = viewCandles.maxOf { it.high }
                    val range = (maxP - minP).takeIf { it > 1e-9 } ?: 1.0
                    val slot = size.width / viewCandles.size.coerceAtLeast(1)
                    fun yFor(p: Double): Float = size.height - ((p - minP) / range).toFloat() * (size.height * 0.8f) - size.height * 0.1f

                    viewCandles.forEachIndexed { i, c ->
                        val cx = i * slot + slot / 2f
                        val col = (if (c.close >= c.open) DmqsGreen else DmqsRed).copy(alpha = 0.55f)
                        drawLine(col, Offset(cx, yFor(c.high)), Offset(cx, yFor(c.low)), strokeWidth = 2f)
                        val t = yFor(maxOf(c.open, c.close))
                        val b = yFor(minOf(c.open, c.close))
                        drawRect(col, Offset(cx - slot * 0.28f, t), Size(slot * 0.56f, (b - t).coerceAtLeast(2f)))
                    }

                    // Saved sketch elements
                    (elements + if (activePoints.size >= 2) listOf(SketchElement(tool, activeColor, activePoints)) else emptyList()).forEach { el ->
                        drawSketchElement(el)
                    }
                }

                // Render text labels cleanly on top
                elements.filter { it.tool == DrawTool.TEXT }.forEach { el ->
                    val pt = el.points.firstOrNull() ?: return@forEach
                    Box(
                        modifier = Modifier
                            .padding(start = (pt.x / 3f).dp.coerceAtLeast(8.dp), top = (pt.y / 3f).dp.coerceAtLeast(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(el.color)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(el.label, color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Annotation Label") },
            text = { OutlinedTextField(value = textLabelInput, onValueChange = { textLabelInput = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (textLabelInput.isNotBlank()) {
                        elements.add(SketchElement(DrawTool.TEXT, activeColor, listOf(pendingTextPos), textLabelInput.trim()))
                    }
                    showTextDialog = false
                }) { Text("Place") }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToolBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) DmqsTheme.colors.purpleTint else Color.Transparent)
    ) {
        Icon(icon, contentDescription = desc, tint = if (active) DmqsPurple else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSketchElement(el: SketchElement) {
    if (el.points.isEmpty()) return
    when (el.tool) {
        DrawTool.PEN, DrawTool.ERASER -> {
            val path = Path()
            el.points.forEachIndexed { idx, p ->
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(
                path,
                el.color,
                style = Stroke(width = if (el.tool == DrawTool.ERASER) 18f else 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        DrawTool.LINE -> {
            drawLine(el.color, el.points.first(), el.points.last(), strokeWidth = 6f, cap = StrokeCap.Round)
        }
        DrawTool.RECT -> {
            val a = el.points.first()
            val b = el.points.last()
            drawRect(el.color, Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y)), style = Stroke(5f))
        }
        DrawTool.CIRCLE -> {
            val a = el.points.first()
            val b = el.points.last()
            val r = (b - a).getDistance()
            drawCircle(el.color, radius = r, center = a, style = Stroke(5f))
        }
        DrawTool.ARROW -> {
            val a = el.points.first()
            val b = el.points.last()
            drawLine(el.color, a, b, strokeWidth = 6f, cap = StrokeCap.Round)
            val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
            val headLen = 28.0
            val p1 = Offset((b.x - headLen * cos(angle - 0.5)).toFloat(), (b.y - headLen * sin(angle - 0.5)).toFloat())
            val p2 = Offset((b.x - headLen * cos(angle + 0.5)).toFloat(), (b.y - headLen * sin(angle + 0.5)).toFloat())
            drawLine(el.color, b, p1, strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(el.color, b, p2, strokeWidth = 6f, cap = StrokeCap.Round)
        }
        DrawTool.TEXT -> Unit
    }
}
