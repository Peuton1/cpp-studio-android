package com.cppstudio.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cppstudio.data.SettingsStore
import com.cppstudio.data.Workspace
import com.cppstudio.editor.EditSnapshot
import com.cppstudio.runner.ProgramRunner
import com.cppstudio.runner.RunCallbacks
import com.cppstudio.toolchain.CommandBuilder
import com.cppstudio.toolchain.CompileOptions
import com.cppstudio.toolchain.ToolchainInstaller
import com.cppstudio.ui.model.ConsoleModel
import com.cppstudio.ui.model.EditorTab
import com.cppstudio.ui.model.LineKind
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds all app state: open tabs, files, console, compiler and the running program.
 *
 * It is an AndroidViewModel, so rotation does not lose work.
 */
class StudioViewModel(app: Application) : AndroidViewModel(app) {

    private val context = app.applicationContext
    val workspace = Workspace(File(context.filesDir, "projects"))
    val toolchain = ToolchainInstaller(context)
    private val settings = SettingsStore(context)
    val console = ConsoleModel()

    var tabs by mutableStateOf<List<EditorTab>>(emptyList())
        private set

    var activeTabId by mutableStateOf<Long?>(null)
        private set

    var treeVersion by mutableStateOf(0)
        private set

    var statusText by mutableStateOf("Bereit")
    var dialogMessage by mutableStateOf<String?>(null)

    var busy by mutableStateOf(false)
        private set

    var running by mutableStateOf(false)
        private set

    var toolchainReady by mutableStateOf(false)
        private set

    var installingToolchain by mutableStateOf(false)
        private set

    var standard by mutableStateOf(settings.cppStandard)
        private set

    var fontSize by mutableStateOf(settings.fontSize)
        private set

    var themeMode by mutableStateOf(settings.themeMode)
        private set

    var projectBuild by mutableStateOf(settings.projectBuild)
        private set

    var consoleVisible by mutableStateOf(settings.consoleVisible)
        private set

    var explorerVisible by mutableStateOf(settings.explorerVisible)
        private set

    var lastBinary by mutableStateOf<File?>(null)
        private set

    var booted by mutableStateOf(false)
        private set

    val activeTab: EditorTab? get() = tabs.firstOrNull { it.id == activeTabId }

    private var nextId = 1L
    private var compileCancelled = false
    private var compileProcess: Process? = null
    private var selfTestProcess: Process? = null
    private var selfTestCancelled = false
    private var runSession: ProgramRunner? = null
    private var lastRunWorkDir: File? = null

    init {
        toolchainReady = toolchain.paths().isComplete()
    }

    // ---------------------------------------------------------------- start up

    fun boot() {
        if (booted) return
        booted = true
        viewModelScope.launch {
            val ready = withContext(Dispatchers.IO) {
                workspace.ensureDefaultProject()
                toolchain.paths().isComplete()
            }
            toolchainReady = ready
            if (!ready) {
                console.line("Compiler wird eingerichtet ...", LineKind.INFO)
                installToolchain()
            } else {
                reportCompilerReady()
            }
            restoreSession()
        }
    }

    fun installToolchain() {
        if (installingToolchain) return
        installingToolchain = true
        viewModelScope.launch {
            val ready = toolchain.ensureInstalled { message -> console.line(message, LineKind.INFO) }
            toolchainReady = ready
            installingToolchain = false
            statusText = if (ready) "Compiler bereit" else "Compiler unvollständig"
            if (ready) {
                reportCompilerReady()
            } else {
                console.line("Der Compiler konnte nicht eingerichtet werden.", LineKind.ERROR)
            }
        }
    }

    /**
     * Asks the bundled clang for its version. This proves that the multicall driver
     * starts and that its shared libraries are found before the first real build.
     */
    private suspend fun probeCompiler(): String? = withContext(Dispatchers.IO) {
        try {
            val paths = toolchain.paths()
            val builder = ProcessBuilder(listOf(paths.clang, "clang", "--version"))
            builder.redirectErrorStream(true)
            builder.environment()["LD_LIBRARY_PATH"] = paths.nativeLibDir
            builder.environment()["TMPDIR"] = context.cacheDir.absolutePath
            val process = builder.start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exit = process.waitFor()
            if (exit != 0) return@withContext null
            output.lineSequence().firstOrNull { it.contains("clang version") }
                ?: output.lineSequence().firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun reportCompilerReady() {
        val version = probeCompiler()
        if (version != null) {
            console.line("Compiler bereit: $version", LineKind.SUCCESS)
        } else {
            console.line(
                "Der Compiler antwortet nicht. Bitte „Compiler prüfen“ im Menü starten.",
                LineKind.ERROR
            )
            diagnoseCompiler()
        }
    }

    /**
     * Prints what the app actually sees when the compiler cannot start. The Android
     * loader reports a missing shared library, so the file list and the paths are the
     * facts needed to find the cause.
     */
    private suspend fun diagnoseCompiler() = withContext(Dispatchers.IO) {
        try {
            val paths = toolchain.paths()
            console.line("--- Diagnose ---", LineKind.INFO)
            console.line("App-Bibliotheksordner: ${paths.nativeLibDir}", LineKind.INFO)
            val files = File(paths.nativeLibDir).listFiles()?.sortedBy { it.name }
            if (files.isNullOrEmpty()) {
                console.line("  (leer oder nicht lesbar)", LineKind.ERROR)
            } else {
                files.forEach { file ->
                    console.line("  ${file.name}  ${file.length() / 1024} KiB", LineKind.INFO)
                }
            }
            console.line("Sysroot: ${paths.sysroot}", LineKind.INFO)
            console.line("Resource-Dir: ${paths.resourceDir}", LineKind.INFO)
            console.line("Suchpfad für Programme: ${paths.runtimeLibraryPath}", LineKind.INFO)
        } catch (e: Exception) {
            console.line("Diagnose fehlgeschlagen: ${e.message}", LineKind.ERROR)
        }
    }

    private suspend fun restoreSession() {
        val candidates = settings.lastOpenFiles
        val paths = if (candidates.isNotEmpty()) candidates else {
            listOf(File(workspace.root, "${Workspace.DEFAULT_PROJECT}/main.cpp").absolutePath)
        }
        val loaded = withContext(Dispatchers.IO) {
            val result = ArrayList<Pair<File, String>>()
            for (path in paths) {
                val file = File(path)
                if (file.isFile && workspace.isInsideRoot(file)) {
                    try {
                        result.add(file to workspace.read(file))
                    } catch (e: IOException) {
                        // Skip unreadable file, keep the rest.
                    }
                }
            }
            result
        }
        val opened = loaded.map { (file, text) -> EditorTab(nextId++, file, text) }
        tabs = opened
        activeTabId = opened.firstOrNull { it.file.absolutePath == settings.lastActiveFile }?.id
            ?: opened.firstOrNull()?.id
        treeVersion++
        persistSession()
    }

    // ---------------------------------------------------------------- tabs

    fun openFile(file: File) {
        val existing = tabs.firstOrNull { it.file.absolutePath == file.absolutePath }
        if (existing != null) {
            activeTabId = existing.id
            return
        }
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { workspace.read(file) }
                val tab = EditorTab(nextId++, file, text)
                tabs = tabs + tab
                activeTabId = tab.id
                persistSession()
                statusText = "Geöffnet: ${file.name}"
            } catch (e: Exception) {
                report("Datei konnte nicht geöffnet werden: ${e.message}")
            }
        }
    }

    fun selectTab(id: Long) {
        if (tabs.any { it.id == id }) {
            activeTabId = id
            persistSession()
        }
    }

    fun closeTab(id: Long) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        if (tab.isDirty) saveTab(tab)
        tabs = tabs.filterNot { it.id == id }
        if (activeTabId == id) activeTabId = tabs.firstOrNull()?.id
        persistSession()
    }

    fun closeAllTabs() {
        tabs.filter { it.isDirty }.forEach { saveTab(it) }
        tabs = emptyList()
        activeTabId = null
        persistSession()
    }

    fun onValueChange(tab: EditorTab, value: TextFieldValue) {
        val previous = tab.value
        if (value.text != previous.text) {
            tab.undo.record(EditSnapshot(previous.text, previous.selection.start))
        }
        tab.value = value
    }

    fun undo() {
        val tab = activeTab ?: return
        val previous = tab.undo.undo(tab.snapshot()) ?: return
        tab.value = TextFieldValue(previous.text, TextRange(previous.selection.coerceIn(0, previous.text.length)))
        statusText = "Rückgängig"
    }

    fun redo() {
        val tab = activeTab ?: return
        val next = tab.undo.redo(tab.snapshot()) ?: return
        tab.value = TextFieldValue(next.text, TextRange(next.selection.coerceIn(0, next.text.length)))
        statusText = "Wiederholt"
    }

    // ---------------------------------------------------------------- files

    fun saveActive() {
        val tab = activeTab ?: return
        saveTab(tab)
    }

    fun saveAll() {
        tabs.forEach { if (it.isDirty) saveTab(it) }
        statusText = "Alle Dateien gespeichert"
    }

    fun saveTab(tab: EditorTab): Boolean {
        return try {
            workspace.write(tab.file, tab.value.text)
            tab.savedText = tab.value.text
            treeVersion++
            persistSession()
            statusText = "Gespeichert: ${tab.name}"
            true
        } catch (e: Exception) {
            report("Speichern fehlgeschlagen: ${e.message}")
            false
        }
    }

    fun newFile(name: String) {
        val fileName = if (name.contains('.')) name.trim() else "${name.trim()}.cpp"
        val dir = activeDir()
        try {
            val file = workspace.createFile(dir, fileName)
            treeVersion++
            openFile(file)
        } catch (e: Exception) {
            report(e.message ?: "Datei konnte nicht erstellt werden")
        }
    }

    fun newFolder(name: String) {
        try {
            workspace.createFolder(activeDir(), name)
            treeVersion++
            statusText = "Ordner erstellt: $name"
        } catch (e: Exception) {
            report(e.message ?: "Ordner konnte nicht erstellt werden")
        }
    }

    fun newProject(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            report("Bitte einen Projektnamen eingeben.")
            return
        }
        try {
            val dir = File(workspace.root, cleanName)
            if (dir.exists()) throw IOException("Das Projekt existiert bereits: $cleanName")
            if (!dir.mkdirs()) throw IOException("Projektordner konnte nicht erstellt werden.")
            val main = File(dir, "main.cpp")
            main.writeText(Workspace.DEFAULT_MAIN)
            treeVersion++
            openFile(main)
            statusText = "Projekt erstellt: $cleanName"
        } catch (e: Exception) {
            report(e.message ?: "Projekt konnte nicht erstellt werden")
        }
    }

    fun renameFile(file: File, newName: String) {
        try {
            // Save and close every open tab below the renamed path, then reopen the files
            // under their new location. Works for single files and whole folders.
            val prefix = file.absolutePath + File.separator
            val affected = tabs.filter {
                it.file.absolutePath == file.absolutePath || it.file.absolutePath.startsWith(prefix)
            }
            affected.forEach { saveTab(it) }
            if (affected.isNotEmpty()) {
                val ids = affected.map { it.id }.toSet()
                tabs = tabs.filterNot { it.id in ids }
                if (activeTabId != null && ids.contains(activeTabId)) activeTabId = tabs.firstOrNull()?.id
            }

            val renamed = workspace.rename(file, newName)
            treeVersion++

            val reopened = affected.mapNotNull { tab ->
                val relative = tab.file.absolutePath.removePrefix(file.absolutePath)
                File(renamed.absolutePath + relative).takeIf { it.isFile }
            }
            when {
                reopened.isNotEmpty() -> reopened.forEach { openFile(it) }
                renamed.isFile -> openFile(renamed)
                else -> statusText = "Umbenannt: ${renamed.name}"
            }
        } catch (e: Exception) {
            report(e.message ?: "Umbenennen fehlgeschlagen")
        }
    }

    fun deleteFile(file: File) {
        val prefix = file.absolutePath + File.separator
        // Keep edits of open files that are inside the deleted subtree; delete discards them.
        tabs.filter {
            it.isDirty && (it.file.absolutePath == file.absolutePath || it.file.absolutePath.startsWith(prefix))
        }.forEach { saveTab(it) }
        tabs = tabs.filterNot { it.file.absolutePath == file.absolutePath || it.file.absolutePath.startsWith(prefix) }
        if (tabs.none { it.id == activeTabId }) activeTabId = tabs.firstOrNull()?.id
        val deleted = workspace.delete(file)
        treeVersion++
        persistSession()
        statusText = if (deleted) "Gelöscht: ${file.name}" else "Löschen fehlgeschlagen"
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val name = withContext(Dispatchers.IO) { queryDisplayName(uri) } ?: "import.cpp"
                val dir = activeDir()
                val target = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Datei konnte nicht gelesen werden.")
                    input.use { workspace.importStream(it, dir, name) }
                }
                treeVersion++
                openFile(target)
            } catch (e: Exception) {
                report("Import fehlgeschlagen: ${e.message}")
            }
        }
    }

    fun exportActiveToUri(uri: Uri) {
        val tab = activeTab ?: return
        try {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(tab.value.text.toByteArray(Charsets.UTF_8))
            } ?: throw IOException("Ziel konnte nicht geöffnet werden.")
            statusText = "Exportiert: ${tab.name}"
        } catch (e: Exception) {
            report("Export fehlgeschlagen: ${e.message}")
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment
    }

    fun activeDir(): File {
        return activeTab?.file?.parentFile
            ?: File(workspace.root, Workspace.DEFAULT_PROJECT).also { it.mkdirs() }
    }

    // ---------------------------------------------------------------- search

    fun findNext(query: String): Boolean {
        val tab = activeTab ?: return false
        if (query.isEmpty()) return false
        val text = tab.value.text
        var start = tab.value.selection.end
        if (start > text.length) start = 0
        var index = text.indexOf(query, start)
        if (index < 0) index = text.indexOf(query, 0)
        if (index < 0) {
            statusText = "„$query“ nicht gefunden"
            return false
        }
        tab.value = tab.value.copy(selection = TextRange(index, index + query.length))
        statusText = "Gefunden: Zeile ${lineOf(text, index)}"
        return true
    }

    fun replaceCurrent(query: String, replacement: String) {
        val tab = activeTab ?: return
        if (query.isEmpty()) return
        val text = tab.value.text
        val selection = tab.value.selection
        val start = selection.min
        val end = selection.max
        if (start != end && text.substring(start, end) == query) {
            tab.undo.record(tab.snapshot(), force = true)
            val updated = text.replaceRange(start, end, replacement)
            tab.value = TextFieldValue(updated, TextRange(start + replacement.length))
            statusText = "Ersetzt"
            findNext(query)
        } else {
            findNext(query)
        }
    }

    fun replaceAll(query: String, replacement: String) {
        val tab = activeTab ?: return
        if (query.isEmpty()) return
        val text = tab.value.text
        if (!text.contains(query)) {
            statusText = "„$query“ nicht gefunden"
            return
        }
        val count = countOccurrences(text, query)
        tab.undo.record(tab.snapshot(), force = true)
        tab.value = TextFieldValue(text.replace(query, replacement), TextRange.Zero)
        statusText = "$count Vorkommen ersetzt"
    }

    fun lineOf(text: String, offset: Int): Int {
        var line = 1
        for (i in 0 until minOf(offset, text.length)) if (text[i] == '\n') line++
        return line
    }

    private fun countOccurrences(text: String, needle: String): Int {
        var count = 0
        var index = text.indexOf(needle)
        while (index >= 0) {
            count++
            index = text.indexOf(needle, index + needle.length)
        }
        return count
    }

    // ---------------------------------------------------------------- compile

    fun compile(runAfter: Boolean = false) {
        if (busy) {
            statusText = "Es läuft bereits eine Kompilierung"
            return
        }
        val tab = activeTab
        if (tab == null) {
            statusText = "Keine Datei geöffnet"
            return
        }
        if (!toolchainReady) {
            console.line("Der Compiler ist noch nicht bereit.", LineKind.ERROR)
            installToolchain()
            return
        }
        if (!saveTab(tab)) return

        val projectDir = tab.file.parentFile ?: context.filesDir
        if (projectBuild) {
            // Save every open file of this folder, not only the active tab. Otherwise the
            // project build would compile the old content of another open file.
            tabs.filter { it.isDirty && it.file.parentFile?.absolutePath == projectDir.absolutePath }
                .forEach { saveTab(it) }
        }
        val sources = if (projectBuild) {
            workspace.sourceFiles(projectDir).map { it.absolutePath }
        } else {
            listOf(tab.file.absolutePath)
        }
        if (sources.isEmpty()) {
            console.line("Keine C++-Quelldatei zum Kompilieren gefunden.", LineKind.ERROR)
            statusText = "Keine Quelldatei"
            return
        }

        val output = File(context.filesDir, "build/${projectDir.name}/program")
        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()
        lastBinary = null

        val paths = toolchain.paths()
        val command = CommandBuilder.build(
            paths,
            CompileOptions(
                sources = sources,
                output = output.absolutePath,
                includeDirs = listOf(projectDir.absolutePath),
                standard = standard
            )
        )

        console.line("", LineKind.INFO)
        console.line("--- Kompilierung (C++$standard) ---", LineKind.INFO)
        if (sources.size > 1) console.line("${sources.size} Quelldateien", LineKind.INFO)
        console.line("$ ${CommandBuilder.pretty(command)}", LineKind.COMMAND)

        busy = true
        compileCancelled = false
        statusText = "Kompiliere ..."

        viewModelScope.launch {
            val exit = try {
                withContext(Dispatchers.IO) {
                    val builder = ProcessBuilder(command)
                    builder.directory(projectDir)
                    builder.redirectErrorStream(true)
                    val env = builder.environment()
                    env["LD_LIBRARY_PATH"] = paths.nativeLibDir
                    env["TMPDIR"] = context.cacheDir.absolutePath
                    env["HOME"] = context.filesDir.absolutePath
                    env["LANG"] = "C"
                    val process = builder.start()
                    compileProcess = process
                    InputStreamReader(process.inputStream, Charsets.UTF_8).use { reader ->
                        val buffer = CharArray(4096)
                        while (true) {
                            val read = try {
                                reader.read(buffer)
                            } catch (e: IOException) {
                                -1
                            }
                            if (read < 0) break
                            if (read > 0) console.append(String(buffer, 0, read), LineKind.OUTPUT)
                        }
                    }
                    process.waitFor()
                }
            } catch (e: Exception) {
                console.line("Compiler konnte nicht gestartet werden: ${e.message}", LineKind.ERROR)
                -1
            }
            compileProcess = null
            busy = false
            val cancelled = compileCancelled
            compileCancelled = false

            if (cancelled) {
                console.line("--- Kompilierung abgebrochen ---", LineKind.INFO)
                statusText = "Abgebrochen"
            } else if (exit == 0 && output.isFile) {
                output.setExecutable(true, false)
                lastBinary = output
                lastRunWorkDir = projectDir
                console.line("--- Kompilierung erfolgreich ---", LineKind.SUCCESS)
                statusText = "Kompilierung erfolgreich"
                if (runAfter) startProgram(output, projectDir)
            } else {
                console.line("--- Kompilierung fehlgeschlagen (Exit $exit) ---", LineKind.ERROR)
                statusText = "Kompilierung fehlgeschlagen"
            }
        }
    }

    fun runCurrent() {
        if (running) {
            statusText = "Ein Programm läuft bereits"
            return
        }
        val binary = lastBinary
        val tab = activeTab
        val tabDir = tab?.file?.parentFile?.absolutePath
        // Only start a program that was built from the folder of the active file.
        if (binary == null || !binary.isFile || tab == null || tab.isDirty ||
            tabDir == null || tabDir != lastRunWorkDir?.absolutePath
        ) {
            compile(runAfter = true)
            return
        }
        startProgram(binary, lastRunWorkDir ?: context.filesDir)
    }

    private fun startProgram(binary: File, workDir: File) {
        if (running) return
        binary.setExecutable(true, false)
        val paths = toolchain.paths()
        console.line("--- Programm gestartet ---", LineKind.INFO)
        val environment = mapOf(
            "LD_LIBRARY_PATH" to paths.runtimeLibraryPath,
            "HOME" to context.filesDir.absolutePath,
            "TMPDIR" to context.cacheDir.absolutePath,
            "LANG" to "C",
            "TERM" to "dumb"
        )
        val runner = ProgramRunner(binary, workDir, environment, object : RunCallbacks {
            override fun onStdout(text: String) = console.append(text, LineKind.OUTPUT)

            override fun onStderr(text: String) = console.append(text, LineKind.ERROR)

            override fun onExit(code: Int) {
                console.flushPartial()
                running = false
                runSession = null
                console.line("[Prozess beendet, Exit-Code $code]", if (code == 0) LineKind.SUCCESS else LineKind.INFO)
                statusText = "Programm beendet (Exit $code)"
            }
        })
        runSession = runner
        running = true
        statusText = "Programm läuft"
        if (!runner.start()) {
            running = false
            runSession = null
            statusText = "Start fehlgeschlagen"
        }
    }

    fun sendInput(text: String) {
        val session = runSession
        if (session == null) {
            statusText = "Kein Programm aktiv – Eingabe nicht gesendet"
            return
        }
        console.line("» $text", LineKind.INPUT)
        session.sendInput(text)
    }

    fun stopProcess() {
        val hadWork = running || busy
        if (busy) {
            compileCancelled = true
            if (selfTestProcess != null) selfTestCancelled = true
        }
        runSession?.stop()
        runSession = null
        compileProcess?.destroyForcibly()
        compileProcess = null
        selfTestProcess?.destroyForcibly()
        selfTestProcess = null
        running = false
        busy = false
        statusText = if (hadWork) "Abgebrochen" else "Bereit"
        if (hadWork) console.line("[abgebrochen]", LineKind.INFO)
    }

    fun clearConsole() {
        console.clear()
        statusText = "Konsole geleert"
    }

    /**
     * Compiles and runs a small program with the bundled toolchain and reports the real
     * result. This lets the user check the device setup with one tap.
     */
    fun verifyCompiler() {
        if (busy) {
            statusText = "Bitte warten, es läuft bereits eine Kompilierung"
            return
        }
        if (!toolchainReady) {
            console.line("Der Compiler ist noch nicht bereit.", LineKind.ERROR)
            installToolchain()
            return
        }
        viewModelScope.launch {
            busy = true
            statusText = "Prüfe Compiler ..."
            console.line("", LineKind.INFO)
            console.line("--- Compiler-Selbsttest ---", LineKind.INFO)
            val ok = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.filesDir, "selftest").apply { mkdirs() }
                    val source = File(dir, "main.cpp")
                    source.writeText(
                        "#include <iostream>\n" +
                            "int main() { std::cout << \"Hello World!\" << std::endl; return 0; }\n"
                    )
                    val binary = File(dir, "program")
                    if (binary.exists()) binary.delete()
                    val paths = toolchain.paths()
                    val command = CommandBuilder.build(
                        paths,
                        CompileOptions(
                            sources = listOf(source.absolutePath),
                            output = binary.absolutePath,
                            includeDirs = listOf(dir.absolutePath),
                            standard = standard
                        )
                    )
                    console.line("$ ${CommandBuilder.pretty(command)}", LineKind.COMMAND)
                    val compiler = ProcessBuilder(command)
                        .directory(dir)
                        .redirectErrorStream(true)
                        .also { it.environment()["LD_LIBRARY_PATH"] = paths.nativeLibDir }
                        .also { it.environment()["TMPDIR"] = context.cacheDir.absolutePath }
                        .start()
                    selfTestProcess = compiler
                    val compilerOutput = compiler.inputStream.bufferedReader().use { it.readText() }
                    val compileExit = compiler.waitFor()
                    selfTestProcess = null
                    console.append(compilerOutput, LineKind.OUTPUT)
                    if (compileExit != 0 || !binary.isFile) return@withContext false

                    binary.setExecutable(true, false)
                    val program = ProcessBuilder(listOf(binary.absolutePath))
                        .directory(dir)
                        .redirectErrorStream(true)
                        .also { it.environment()["LD_LIBRARY_PATH"] = paths.runtimeLibraryPath }
                        .start()
                    selfTestProcess = program
                    val watchdog = Thread {
                        try {
                            Thread.sleep(15_000)
                        } catch (e: InterruptedException) {
                            return@Thread
                        }
                        if (program.isAlive) program.destroyForcibly()
                    }
                    watchdog.isDaemon = true
                    watchdog.start()
                    val output = program.inputStream.bufferedReader().use { it.readText() }
                    val exit = program.waitFor()
                    selfTestProcess = null
                    console.append(output, LineKind.OUTPUT)
                    exit == 0 && output.contains("Hello World!")
                } catch (e: Exception) {
                    console.line("Selbsttest-Fehler: ${e.message}", LineKind.ERROR)
                    false
                }
            }
            busy = false
            selfTestProcess = null
            if (selfTestCancelled) {
                selfTestCancelled = false
                console.line("Selbsttest abgebrochen.", LineKind.INFO)
                statusText = "Abgebrochen"
                return@launch
            }
            if (ok) {
                console.line("Selbsttest bestanden: Kompilieren und Ausführen funktionieren.", LineKind.SUCCESS)
                statusText = "Selbsttest bestanden"
            } else {
                console.line("Selbsttest fehlgeschlagen. Bitte die Ausgabe oben prüfen.", LineKind.ERROR)
                statusText = "Selbsttest fehlgeschlagen"
                diagnoseCompiler()
            }
        }
    }

    // ---------------------------------------------------------------- settings

    fun selectStandard(value: String) {
        standard = value
        settings.cppStandard = value
        statusText = "C++$value ausgewählt"
    }

    fun updateFontSize(value: Int) {
        fontSize = value.coerceIn(9, 30)
        settings.fontSize = fontSize
    }

    fun selectTheme(value: String) {
        themeMode = value
        settings.themeMode = value
    }

    fun toggleProjectBuild() {
        projectBuild = !projectBuild
        settings.projectBuild = projectBuild
        statusText = if (projectBuild) "Kompiliert alle Quelldateien des Projekts" else "Kompiliert nur die aktive Datei"
    }

    fun toggleConsole() {
        consoleVisible = !consoleVisible
        settings.consoleVisible = consoleVisible
    }

    fun toggleExplorer() {
        explorerVisible = !explorerVisible
        settings.explorerVisible = explorerVisible
    }

    // ---------------------------------------------------------------- misc

    private fun persistSession() {
        settings.lastOpenFiles = tabs.map { it.path }
        settings.lastActiveFile = activeTab?.path
    }

    fun refreshTree() {
        treeVersion++
    }

    fun report(message: String) {
        dialogMessage = message
        statusText = message
        console.line(message, LineKind.ERROR)
    }

    fun dismissMessage() {
        dialogMessage = null
    }

    override fun onCleared() {
        super.onCleared()
        runSession?.stop()
        compileProcess?.destroyForcibly()
        selfTestProcess?.destroyForcibly()
    }
}
