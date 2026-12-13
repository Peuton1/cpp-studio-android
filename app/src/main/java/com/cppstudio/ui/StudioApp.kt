package com.cppstudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cppstudio.editor.HighlightTransformation
import com.cppstudio.editor.SyntaxHighlighter
import com.cppstudio.ui.model.EditorTab
import com.cppstudio.ui.model.LineKind
import java.io.File
import kotlin.math.max

@Composable
fun StudioScreen(vm: StudioViewModel) {
    CppStudioTheme(vm.themeMode) {
        StudioContent(vm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioContent(vm: StudioViewModel) {
    var showNewFile by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var showNewProject by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    // In portrait the explorer is an overlay and must not hide the editor on start.
    var portraitExplorer by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFromUri(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-c++src")) { uri ->
        if (uri != null) vm.exportActiveToUri(uri)
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        vm.boot()
        // Only take focus when no file is open; after a rotation the editor keeps it.
        if (vm.activeTab == null) {
            try {
                focusRequester.requestFocus()
            } catch (e: IllegalStateException) {
                // Focus is best effort.
            }
        }
    }

    val shortcutHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type == KeyEventType.KeyDown) {
            when {
                event.isCtrlPressed && event.key == Key.S -> {
                    vm.saveActive(); true
                }

                event.isCtrlPressed && event.key == Key.N -> {
                    showNewFile = true; true
                }

                event.isCtrlPressed && event.key == Key.O -> {
                    importLauncher.launch(arrayOf("*/*")); true
                }

                event.isCtrlPressed && event.key == Key.F -> {
                    showSearch = true; true
                }

                event.isCtrlPressed && event.key == Key.Z -> {
                    vm.undo(); true
                }

                event.isCtrlPressed && event.key == Key.Y -> {
                    vm.redo(); true
                }

                event.key == Key.F9 -> {
                    vm.compile(); true
                }

                event.key == Key.F10 -> {
                    vm.runCurrent(); true
                }

                event.key == Key.F11 -> {
                    vm.compile(runAfter = true); true
                }

                else -> false
            }
        } else {
            false
        }
    }

    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val onNewFile = { showNewFile = true }
    val onNewFolder = { showNewFolder = true }
    val onNewProject = { showNewProject = true }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent(shortcutHandler),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                title = {
                    Column {
                        Text("C++ Studio", style = MaterialTheme.typography.titleMedium)
                        Text(
                            vm.activeTab?.name ?: "Keine Datei geöffnet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (landscape) vm.toggleExplorer() else portraitExplorer = !portraitExplorer }) {
                        Icon(Icons.Default.Menu, contentDescription = "Dateiexplorer")
                    }
                },
                actions = {
                    if (vm.busy || vm.running) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    IconButton(onClick = { showNewFile = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Neue Datei")
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Datei öffnen")
                    }
                    IconButton(onClick = { vm.saveActive() }, enabled = vm.activeTab != null) {
                        Icon(Icons.Default.Save, contentDescription = "Speichern")
                    }
                    IconButton(onClick = { vm.compile() }, enabled = !vm.busy) {
                        Icon(Icons.Default.Build, contentDescription = "Kompilieren")
                    }
                    IconButton(onClick = { vm.runCurrent() }, enabled = !vm.running) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Ausführen")
                    }
                    FilledTonalButton(
                        onClick = { vm.compile(runAfter = true) },
                        enabled = !vm.busy && vm.activeTab != null,
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Build & Run")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Weitere Aktionen")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Suchen und ersetzen") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                onClick = { showMenu = false; showSearch = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Rückgängig") },
                                leadingIcon = { Icon(Icons.Default.Undo, contentDescription = null) },
                                onClick = { showMenu = false; vm.undo() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (vm.consoleVisible) "Konsole ausblenden" else "Konsole anzeigen") },
                                onClick = { showMenu = false; vm.toggleConsole() }
                            )
                            DropdownMenuItem(
                                text = { Text("Compiler prüfen") },
                                leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) },
                                onClick = { showMenu = false; vm.verifyCompiler() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Neues Projekt") },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                onClick = { showMenu = false; showNewProject = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Datei exportieren") },
                                leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                                onClick = { showMenu = false; exportLauncher.launch(vm.activeTab?.name ?: "main.cpp") }
                            )
                            DropdownMenuItem(
                                text = { Text(if (vm.projectBuild) "Kompiliert: alle Projektdateien" else "Kompiliert: nur aktive Datei") },
                                onClick = { showMenu = false; vm.toggleProjectBuild() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Einstellungen") },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = { showMenu = false; showSettings = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Über C++ Studio") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = { showMenu = false; showAbout = true }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = { StatusBar(vm) }
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (landscape) {
                Row(Modifier.fillMaxSize()) {
                    if (vm.explorerVisible) {
                        ExplorerPane(
                            vm = vm,
                            modifier = Modifier.width(300.dp).fillMaxHeight(),
                            onNewFile = onNewFile,
                            onNewFolder = onNewFolder,
                            onNewProject = onNewProject,
                            onClose = { vm.toggleExplorer() },
                            onFileOpened = {}
                        )
                        VerticalDivider()
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        EditorArea(vm, Modifier.weight(1f), onNewFile)
                        if (vm.consoleVisible) {
                            HorizontalDivider()
                            ConsolePane(vm, Modifier.height(240.dp))
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    EditorArea(vm, Modifier.weight(1f), onNewFile)
                    if (vm.consoleVisible) {
                        HorizontalDivider()
                        ConsolePane(vm, Modifier.height(200.dp))
                    }
                }
                if (portraitExplorer) {
                    Row(Modifier.fillMaxSize()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(0.82f).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            ExplorerPane(
                                vm = vm,
                                modifier = Modifier.fillMaxSize(),
                                onNewFile = onNewFile,
                                onNewFolder = onNewFolder,
                                onNewProject = onNewProject,
                                onClose = { portraitExplorer = false },
                                onFileOpened = { portraitExplorer = false }
                            )
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.35f))
                                .clickable { portraitExplorer = false }
                        )
                    }
                }
            }
        }
    }

    if (showNewFile) {
        NameDialog(
            title = "Neue Datei",
            label = "Dateiname (z. B. main.cpp)",
            initial = "",
            onDismiss = { showNewFile = false },
            onConfirm = { name -> vm.newFile(name) }
        )
    }
    if (showNewFolder) {
        NameDialog(
            title = "Neuer Ordner",
            label = "Ordnername",
            initial = "",
            onDismiss = { showNewFolder = false },
            onConfirm = { name -> vm.newFolder(name) }
        )
    }
    if (showNewProject) {
        NameDialog(
            title = "Neues Projekt",
            label = "Projektname",
            initial = "",
            onDismiss = { showNewProject = false },
            onConfirm = { name -> vm.newProject(name) }
        )
    }
    if (showSearch) {
        SearchReplaceDialog(vm, onClose = { showSearch = false })
    }
    if (showSettings) {
        SettingsDialog(vm, onClose = { showSettings = false })
    }
    if (showAbout) {
        AboutDialog(onClose = { showAbout = false })
    }
    vm.dialogMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { vm.dismissMessage() },
            title = { Text("Hinweis") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { vm.dismissMessage() }) { Text("OK") }
            }
        )
    }
}

// ------------------------------------------------------------------ status bar

@Composable
private fun StatusBar(vm: StudioViewModel) {
    // Keeps the status line above the gesture navigation bar (edge-to-edge is on).
    Surface(
        modifier = Modifier.navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                vm.statusText,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val tab = vm.activeTab
            if (tab != null) {
                val text = tab.value.text
                val position = tab.value.selection.start.coerceIn(0, text.length)
                val line = vm.lineOf(text, position)
                val column = position - text.lastIndexOf('\n', position - 1)
                Text(
                    "Zeile $line, Spalte $column",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
            Text(
                "C++${vm.standard}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 4.dp)
            )
            IconButton(onClick = { vm.toggleConsole() }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = "Konsole",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ------------------------------------------------------------------ editor area

@Composable
private fun EditorArea(vm: StudioViewModel, modifier: Modifier, onNewFile: () -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (vm.installingToolchain) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Compiler wird vorbereitet (einmalig) ...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        TabStrip(vm)
        HorizontalDivider()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val tab = vm.activeTab
            if (tab == null) {
                EmptyEditor(onNewFile)
            } else {
                key(tab.id) {
                    CodeEditor(
                        tab = tab,
                        fontSize = vm.fontSize,
                        onValueChange = { value -> vm.onValueChange(tab, value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabStrip(vm: StudioViewModel) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically
    ) {
        vm.tabs.forEach { tab ->
            val selected = tab.id == vm.activeTabId
            Surface(
                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                tonalElevation = if (selected) 2.dp else 0.dp,
                modifier = Modifier
                    .height(38.dp)
                    .clickable { vm.selectTab(tab.id) }
            ) {
                Row(
                    modifier = Modifier
                        .padding(start = 12.dp, end = 2.dp)
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tab.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tab.isDirty) {
                        Text(
                            " ●",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(onClick = { vm.closeTab(tab.id) }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Tab schließen",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            VerticalDivider(modifier = Modifier.height(38.dp))
        }
    }
}

@Composable
private fun EmptyEditor(onNewFile: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Description,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text("Keine Datei geöffnet", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Erstelle eine Datei oder öffne sie im Dateiexplorer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(onClick = onNewFile) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Neue Datei")
        }
    }
}

/**
 * The code editor: one text field, a line-number gutter drawn with the same metrics,
 * syntax colours and shared vertical scrolling.
 */
@Composable
private fun CodeEditor(tab: EditorTab, fontSize: Int, onValueChange: (TextFieldValue) -> Unit) {
    val colors = LocalEditorColors.current
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val vertical = rememberScrollState()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    val textStyle = remember(fontSize, colors) {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.5f).sp,
            color = colors.plain
        )
    }
    val gutterStyle = remember(textStyle, colors) {
        textStyle.copy(
            color = colors.gutter,
            fontSize = (fontSize - 2).coerceAtLeast(8).sp,
            textAlign = TextAlign.End
        )
    }
    val lineStarts = remember(tab.value.text) { SyntaxHighlighter.lineStarts(tab.value.text) }
    val transformation = remember(colors) { HighlightTransformation(colors) }
    val digits = max(2, lineStarts.size.toString().length)
    val gutterWidth = (14 + digits * 9).dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportPx = with(density) { maxHeight.toPx() }
        val contentHeightPx = layout.value?.size?.height ?: 0
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(vertical)
        ) {
            Row(Modifier.fillMaxWidth()) {
                Canvas(
                    Modifier
                        .width(gutterWidth)
                        .height(with(density) { (contentHeightPx + 10).toDp() })
                ) {
                    val result = layout.value ?: return@Canvas
                    val topOffset = 4.dp.toPx()
                    val endPadding = 6.dp.toPx()
                    for (index in lineStarts.indices) {
                        val top = result.getLineTop(result.getLineForOffset(lineStarts[index]))
                        if (top < vertical.value - 60f || top > vertical.value + viewportPx + 60f) continue
                        val measured = measurer.measure(
                            AnnotatedString((index + 1).toString()),
                            style = gutterStyle
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(size.width - measured.size.width - endPadding, top + topOffset)
                        )
                    }
                }
                BasicTextField(
                    value = tab.value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp, top = 4.dp, end = 10.dp, bottom = 40.dp),
                    textStyle = textStyle,
                    visualTransformation = transformation,
                    cursorBrush = SolidColor(colors.cursor),
                    onTextLayout = { result -> layout.value = result },
                    decorationBox = { innerTextField ->
                        Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = 240.dp)) {
                            innerTextField()
                        }
                    }
                )
            }
        }
    }
}

// ------------------------------------------------------------------ explorer

private data class TreeRow(val file: File, val depth: Int, val isDir: Boolean)

private fun flattenTree(root: File, expanded: Set<String>, depth: Int = 0, out: MutableList<TreeRow> = ArrayList()): List<TreeRow> {
    val children = root.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    if (children != null) {
        for (child in children) {
            out.add(TreeRow(child, depth, child.isDirectory))
            if (child.isDirectory && expanded.contains(child.absolutePath)) {
                flattenTree(child, expanded, depth + 1, out)
            }
        }
    }
    return out
}

@Composable
private fun ExplorerPane(
    vm: StudioViewModel,
    modifier: Modifier,
    onNewFile: () -> Unit,
    onNewFolder: () -> Unit,
    onNewProject: () -> Unit,
    onClose: () -> Unit,
    onFileOpened: () -> Unit
) {
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var deleteTarget by remember { mutableStateOf<File?>(null) }
    val rows = remember(vm.treeVersion, expanded) { flattenTree(vm.workspace.root, expanded) }
    val activePath = vm.activeTab?.path

    LaunchedEffect(activePath) {
        if (activePath != null) {
            val rootPath = vm.workspace.root.absolutePath
            val ancestors = generateSequence(File(activePath).parentFile) { it.parentFile }
                .takeWhile { it.absolutePath.startsWith(rootPath) }
                .map { it.absolutePath }
                .toSet()
            expanded = expanded + ancestors
        }
    }

    Column(modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dateien", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onNewFile, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.NoteAdd, contentDescription = "Neue Datei", modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onNewFolder, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = "Neuer Ordner", modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onNewProject, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Neues Projekt", modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Explorer schließen", modifier = Modifier.size(19.dp))
            }
        }
        HorizontalDivider()
        LazyColumn(Modifier.fillMaxSize()) {
            if (rows.isEmpty()) {
                item {
                    Text(
                        "Noch keine Dateien vorhanden.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(rows, key = { it.file.absolutePath }) { row ->
                ExplorerRow(
                    row = row,
                    isActive = row.file.absolutePath == activePath,
                    isExpanded = expanded.contains(row.file.absolutePath),
                    onToggle = { dir ->
                        expanded = if (expanded.contains(dir.absolutePath)) {
                            expanded - dir.absolutePath
                        } else {
                            expanded + dir.absolutePath
                        }
                    },
                    onOpen = { file ->
                        vm.openFile(file)
                        onFileOpened()
                    },
                    onRename = { file -> renameTarget = file },
                    onDelete = { file -> deleteTarget = file },
                    onRefresh = { vm.refreshTree() }
                )
            }
        }
    }

    renameTarget?.let { target ->
        NameDialog(
            title = "Umbenennen",
            label = "Neuer Name",
            initial = target.name,
            confirmLabel = "Umbenennen",
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> vm.renameFile(target, newName) }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Löschen") },
            text = { Text("„${target.name}“ wirklich löschen?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteFile(target)
                    deleteTarget = null
                }) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun ExplorerRow(
    row: TreeRow,
    isActive: Boolean,
    isExpanded: Boolean,
    onToggle: (File) -> Unit,
    onOpen: (File) -> Unit,
    onRename: (File) -> Unit,
    onDelete: (File) -> Unit,
    onRefresh: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .clickable { if (row.isDir) onToggle(row.file) else onOpen(row.file) }
            .padding(start = (8 + row.depth * 14).dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (row.isDir) (if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder) else Icons.Default.Description,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        Text(
            row.file.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(26.dp)) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Aktionen",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (!row.isDir) {
                    DropdownMenuItem(
                        text = { Text("Öffnen") },
                        onClick = { menu = false; onOpen(row.file) }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Umbenennen") },
                    onClick = { menu = false; onRename(row.file) }
                )
                DropdownMenuItem(
                    text = { Text("Löschen") },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = { menu = false; onDelete(row.file) }
                )
                DropdownMenuItem(
                    text = { Text("Aktualisieren") },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                    onClick = { menu = false; onRefresh() }
                )
            }
        }
    }
}

// ------------------------------------------------------------------ console

@Composable
private fun ConsolePane(vm: StudioViewModel, modifier: Modifier) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(vm.console.lines.size, vm.console.partial) {
        if (vm.console.lines.isNotEmpty()) {
            listState.scrollToItem(vm.console.lines.lastIndex)
        }
    }

    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Terminal,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text("Konsole", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.clearConsole() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Konsole leeren", modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = { vm.stopProcess() },
                enabled = vm.running || vm.busy,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = "Abbrechen",
                    modifier = Modifier.size(17.dp),
                    tint = if (vm.running || vm.busy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { vm.toggleConsole() }, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Konsole ausblenden",
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        HorizontalDivider()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            items(vm.console.lines) { line ->
                Text(
                    line.text,
                    color = consoleColor(line.kind),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            if (vm.console.partial.isNotEmpty()) {
                item {
                    Text(
                        vm.console.partial,
                        color = consoleColor(LineKind.OUTPUT),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Eingabe für das Programm") },
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    vm.sendInput(input)
                    input = ""
                })
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    vm.sendInput(input)
                    input = ""
                },
                enabled = vm.running,
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Text("Senden")
            }
        }
    }
}

@Composable
private fun consoleColor(kind: LineKind): Color {
    val dark = LocalIsDark.current
    return when (kind) {
        LineKind.ERROR -> if (dark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)
        LineKind.SUCCESS -> if (dark) Color(0xFF9BE29B) else Color(0xFF1B7F3B)
        LineKind.INFO -> if (dark) Color(0xFF8FB0B0) else Color(0xFF00696B)
        LineKind.COMMAND -> if (dark) Color(0xFFC0C6C2) else Color(0xFF44484A)
        LineKind.INPUT -> if (dark) Color(0xFFFFCB6B) else Color(0xFF9A4A00)
        LineKind.OUTPUT -> if (dark) Color(0xFFE3E6E4) else Color(0xFF1B1F22)
    }
}

// ------------------------------------------------------------------ dialogs

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String = "Erstellen",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = {
                if (value.isNotBlank()) {
                    onConfirm(value.trim())
                    onDismiss()
                }
            }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

@Composable
private fun SearchReplaceDialog(vm: StudioViewModel, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Suchen und ersetzen") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Suchen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = { Text("Ersetzen durch") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { vm.findNext(query) }) { Text("Weiter") }
                    TextButton(onClick = { vm.replaceCurrent(query, replacement) }) { Text("Ersetzen") }
                    TextButton(onClick = { vm.replaceAll(query, replacement) }) { Text("Alle") }
                }
                Text(
                    "Groß- und Kleinschreibung wird beachtet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Schließen") }
        }
    )
}

@Composable
private fun SettingsDialog(vm: StudioViewModel, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Einstellungen") },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text("C++-Standard", style = MaterialTheme.typography.labelLarge)
                listOf("17", "20", "23").forEach { std ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.selectStandard(std) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = vm.standard == std, onClick = { vm.selectStandard(std) })
                        Text("C++$std", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Schriftgröße: ${vm.fontSize} pt", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = vm.fontSize.toFloat(),
                    onValueChange = { vm.updateFontSize(it.toInt()) },
                    valueRange = 10f..24f
                )
                Spacer(Modifier.height(6.dp))
                Text("Erscheinungsbild", style = MaterialTheme.typography.labelLarge)
                listOf("system" to "System", "light" to "Hell", "dark" to "Dunkel").forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.selectTheme(mode) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = vm.themeMode == mode, onClick = { vm.selectTheme(mode) })
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Alle Projektdateien kompilieren", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Mehrere .cpp-Dateien gemeinsam linken",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = vm.projectBuild, onCheckedChange = { vm.toggleProjectBuild() })
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (vm.toolchainReady) {
                        "Compiler: clang 18.1.8 · arm64 · vollständig offline"
                    } else {
                        "Compiler wird noch eingerichtet ..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!vm.toolchainReady) {
                    TextButton(onClick = { vm.installToolchain() }) { Text("Compiler einrichten") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Fertig") }
        }
    )
}

@Composable
private fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("C++ Studio 1.0.0") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Eine schlanke C++-IDE für Android. Kompilieren und Ausführen laufen " +
                        "vollständig auf dem Gerät, ohne Internet.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Text("Tastaturkürzel", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Strg+S Speichern · Strg+O Öffnen · Strg+N Neue Datei\n" +
                        "Strg+F Suchen · Strg+Z Rückgängig · Strg+Y Wiederholen\n" +
                        "F9 Kompilieren · F10 Ausführen · F11 Kompilieren und ausführen",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Toolchain: clang 18.1.8, lld und NDK-Sysroot (Apache-2.0 mit LLVM-Ausnahme, " +
                        "libc++ MIT). Lokale Kompilierung auf arm64.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Schließen") }
        }
    )
}
