package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.ProjectEntity
import com.example.data.model.ConsoleEntry
import com.example.data.model.ConsoleLevel
import com.example.data.model.DiagnosticItem
import com.example.data.model.EditorTab
import com.example.data.model.FileNode
import com.example.data.model.ViewportPreset
import com.example.data.prefs.StudioSettings
import com.example.data.repo.CodeFormatter
import com.example.data.repo.ProjectRepository
import com.example.data.repo.ProjectValidator
import com.example.data.security.PathSecurity
import com.example.ui.editor.ColorFormatMode
import com.example.ui.editor.ColorFormats
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

sealed interface EditorCommand {
    data class LoadDocument(
        val content: String,
        val language: String,
        val version: Long,
        val goToLine: Int? = null
    ) : EditorCommand
    data class InsertText(val text: String, val cursorOffset: Int? = null) : EditorCommand
    data class ReplaceRange(val from: Int, val to: Int, val text: String) : EditorCommand
    data class FlushContent(val requestId: Long) : EditorCommand
    data object Undo : EditorCommand
    data object Redo : EditorCommand
    data object SelectAll : EditorCommand
    data object ToggleComment : EditorCommand
    data object AddCursorBelow : EditorCommand
    data object OpenFind : EditorCommand
    data object ExpandEmmet : EditorCommand
    data object RequestColorAtCursor : EditorCommand
    data class RefreshFindStats(val query: String, val caseSensitive: Boolean) : EditorCommand
    data class FindQuery(
        val query: String,
        val replaceText: String = "",
        val caseSensitive: Boolean = false,
        val action: String = "next"
    ) : EditorCommand
    data class MoveCursor(val delta: Int) : EditorCommand
    data class GoToLine(val line: Int) : EditorCommand
    data class SetDiagnostics(val items: List<DiagnosticItem>) : EditorCommand
}

enum class EditorEngineType(val badge: String) {
    CM6("CM6"),
    LITE("Lite")
}

enum class IdePaneTab(val label: String) {
    CODE("Code"),
    PREVIEW("Preview"),
    CONSOLE("Console"),
    CHECKS("Checks")
}

data class PendingColorTarget(
    val formatMode: ColorFormatMode,
    val initialHex: String,
    val docFrom: Int = -1,
    val docTo: Int = -1
) {
    val canReplaceInPlace: Boolean get() = docFrom >= 0 && docTo > docFrom
}

data class IdeUiState(
    val project: ProjectEntity? = null,
    val files: List<FileNode> = emptyList(),
    val tabs: List<EditorTab> = emptyList(),
    val activeTabPath: String? = null,
    val activePane: IdePaneTab = IdePaneTab.CODE,
    val activeEngine: EditorEngineType = EditorEngineType.LITE,
    val findQuery: String = "",
    val replaceText: String = "",
    val caseSensitive: Boolean = false,
    val findMatchCurrent: Int = 0,
    val findMatchTotal: Int = 0,
    val pendingGoToLine: Int? = null,
    val pendingColorTarget: PendingColorTarget? = null,
    val viewportPreset: ViewportPreset = ViewportPreset.FULL,
    val customWidthDp: Int = 412,
    val customHeightDp: Int = 915,
    val isFullscreenPreview: Boolean = false,
    val consoleLogs: List<ConsoleEntry> = emptyList(),
    val diagnostics: List<DiagnosticItem> = emptyList(),
    val previewReloadToken: Long = 0L,
    val hasRecoveryDrafts: Boolean = false,
    val recoveryCount: Int = 0,
    val externalCdnHosts: Set<String> = emptySet(),
    val pendingAssetConflict: ProjectRepository.AssetConflictInfo? = null,
    val toastMessage: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = true,
    val loadVersion: Long = 0L,
    val replInput: String = "",
    val replHistory: List<String> = emptyList(),
    val replHistoryIndex: Int = -1
) {
    val activeTab: EditorTab?
        get() = tabs.firstOrNull { it.relativePath == activeTabPath }
    val hasUnsavedChanges: Boolean
        get() = tabs.any { it.isDirty }
    val errorCount: Int
        get() = diagnostics.count { it.severity.name == "ERROR" } +
            consoleLogs.count { it.level == ConsoleLevel.ERROR }
    val externalCdnNotice: String?
        get() = if (externalCdnHosts.isEmpty()) null else externalCdnHosts.take(4).joinToString(", ")
    val activePreviewEntry: String
        get() {
            val activeHtml = activeTab?.relativePath?.takeIf {
                it.endsWith(".html", ignoreCase = true) || it.endsWith(".htm", ignoreCase = true)
            }
            return activeHtml ?: project?.entryFile ?: "index.html"
        }
}

class IdeViewModel(
    private val projectId: String,
    private val repository: ProjectRepository,
    initialFilePath: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdeUiState())
    val uiState: StateFlow<IdeUiState> = _uiState.asStateFlow()

    private val _commands = MutableSharedFlow<EditorCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<EditorCommand> = _commands.asSharedFlow()

    private val _replEvalRequests = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val replEvalRequests: SharedFlow<String> = _replEvalRequests.asSharedFlow()

    private val logIdGen = AtomicLong(1L)
    private val flushIdGen = AtomicLong(1L)
    private val pendingFlushes = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val autoSaveJobs: MutableMap<String, Job> = mutableMapOf()
    private var previewJob: Job? = null
    private var diagnosticsJob: Job? = null
    private var currentSettings: StudioSettings = StudioSettings()
    private var recoveryDraftCache: Map<String, String> = emptyMap()

    init {
        loadProject(initialFilePath)
    }

    fun updateSettings(settings: StudioSettings) {
        currentSettings = settings
    }

    fun projectRootFile(): File? {
        return runCatching { repository.projectDir(projectId) }.getOrNull()
    }

    fun unsavedOverrides(): Map<String, String> {
        return _uiState.value.tabs.filter { it.isDirty }.associate { it.relativePath to it.content }
    }

    fun loadProject(initialFilePath: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val project = repository.getProject(projectId)
            if (project == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Project not found.") }
                return@launch
            }
            val tree = repository.listProjectTree(projectId)
            val drafts = repository.getRecoveryDrafts(projectId)
            recoveryDraftCache = drafts
            _uiState.update {
                it.copy(
                    project = project,
                    files = tree,
                    hasRecoveryDrafts = drafts.isNotEmpty(),
                    recoveryCount = drafts.size,
                    isLoading = false
                )
            }
            val editableNodes = tree.filter { it.isEditableText }
            val target = initialFilePath?.takeIf { p -> editableNodes.any { it.relativePath == p } }
                ?: project.entryFile.takeIf { p -> editableNodes.any { it.relativePath == p } }
                ?: editableNodes.firstOrNull()?.relativePath
            if (target != null) {
                val nodesToOpen = if (editableNodes.size > 1) {
                    val targetNode = editableNodes.first { it.relativePath == target }
                    val others = editableNodes
                        .filter { it.relativePath != target }
                        .sortedWith(
                            compareBy<com.example.data.model.FileNode>(
                                { extPriority(it.extension) },
                                { it.depth },
                                { it.relativePath.lowercase() }
                            )
                        )
                        .take(5)
                    listOf(targetNode) + others
                } else {
                    listOfNotNull(editableNodes.firstOrNull { it.relativePath == target })
                }

                val initialTabs = nodesToOpen.map { node ->
                    val content = runCatching { repository.readFileText(projectId, node.relativePath) }.getOrDefault("")
                    EditorTab(
                        relativePath = node.relativePath,
                        name = node.name,
                        language = node.language,
                        content = content,
                        isDirty = false
                    )
                }
                val activeTab = initialTabs.first { it.relativePath == target }
                val nextVer = _uiState.value.loadVersion + 1
                _uiState.update {
                    it.copy(
                        tabs = initialTabs,
                        activeTabPath = target,
                        activePane = IdePaneTab.CODE,
                        loadVersion = nextVer
                    )
                }
                _commands.tryEmit(EditorCommand.LoadDocument(activeTab.content, activeTab.language, nextVer))
                repository.recordRecentFile(project, target)
                pushFileDiagnosticsToEditor(target)
            }
            runDiagnostics()
        }
    }

    private fun extPriority(ext: String): Int = when (ext.lowercase()) {
        "html", "htm" -> 0
        "css", "scss" -> 1
        "js", "mjs", "cjs", "jsx" -> 2
        "json" -> 3
        "md", "markdown" -> 4
        else -> 5
    }

    fun restoreRecoveryDrafts() {
        viewModelScope.launch {
            val drafts = recoveryDraftCache
            drafts.forEach { (path, content) ->
                val node = _uiState.value.files.firstOrNull { it.relativePath == path }
                if (node != null) {
                    val existing = _uiState.value.tabs.firstOrNull { it.relativePath == path }
                    if (existing != null) {
                        _uiState.update { state ->
                            state.copy(tabs = state.tabs.map {
                                if (it.relativePath == path) it.copy(content = content, isDirty = true) else it
                            })
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                tabs = state.tabs + EditorTab(
                                    relativePath = path,
                                    name = node.name,
                                    language = node.language,
                                    content = content,
                                    isDirty = true
                                )
                            )
                        }
                    }
                    if (_uiState.value.activeTabPath == path) {
                        val nextVer = _uiState.value.loadVersion + 1
                        _uiState.update { it.copy(loadVersion = nextVer) }
                        _commands.tryEmit(EditorCommand.LoadDocument(content, node.language, nextVer))
                    }
                }
            }
            _uiState.update {
                it.copy(hasRecoveryDrafts = false, recoveryCount = 0, toastMessage = "Recovered unsaved drafts.")
            }
            incrementPreviewReloadToken()
        }
    }

    fun dismissRecoveryDrafts() {
        viewModelScope.launch {
            recoveryDraftCache.keys.forEach { path ->
                repository.clearRecoveryDraft(projectId, path)
            }
            recoveryDraftCache = emptyMap()
            _uiState.update { it.copy(hasRecoveryDrafts = false, recoveryCount = 0) }
        }
    }

    fun openFile(relativePath: String, goToLine: Int? = null) {
        viewModelScope.launch {
            val initialState = _uiState.value
            if (initialState.activeTabPath == relativePath) {
                val wasOnCode = initialState.activePane == IdePaneTab.CODE
                _uiState.update {
                    it.copy(
                        activePane = IdePaneTab.CODE,
                        pendingGoToLine = if (!wasOnCode) goToLine else null
                    )
                }
                if (wasOnCode && goToLine != null) {
                    _commands.tryEmit(EditorCommand.GoToLine(goToLine))
                }
                return@launch
            }
            if (initialState.activeTabPath != null) {
                flushActiveEditorContent()
            }
            val state = _uiState.value
            val existing = state.tabs.firstOrNull { it.relativePath == relativePath }
            if (existing != null) {
                val nextVer = state.loadVersion + 1
                _uiState.update {
                    it.copy(
                        activeTabPath = relativePath,
                        activePane = IdePaneTab.CODE,
                        loadVersion = nextVer,
                        pendingGoToLine = goToLine
                    )
                }
                _commands.tryEmit(EditorCommand.LoadDocument(existing.content, existing.language, nextVer, goToLine))
                return@launch
            }
            val node = state.files.firstOrNull { it.relativePath == relativePath } ?: return@launch
            if (!node.isEditableText) return@launch
            val content = runCatching { repository.readFileText(projectId, relativePath) }.getOrDefault("")
            val tab = EditorTab(
                relativePath = relativePath,
                name = node.name,
                language = node.language,
                content = content,
                isDirty = false
            )
            val nextVer = _uiState.value.loadVersion + 1
            _uiState.update {
                it.copy(
                    tabs = it.tabs + tab,
                    activeTabPath = relativePath,
                    activePane = IdePaneTab.CODE,
                    loadVersion = nextVer,
                    pendingGoToLine = goToLine
                )
            }
            _commands.tryEmit(EditorCommand.LoadDocument(content, node.language, nextVer, goToLine))
            state.project?.let { repository.recordRecentFile(it, relativePath) }
            pushFileDiagnosticsToEditor(relativePath)
        }
    }

    fun consumePendingGoToLine() {
        _uiState.update { if (it.pendingGoToLine == null) it else it.copy(pendingGoToLine = null) }
    }

    fun closeTab(relativePath: String) {
        val norm = relativePath.trimStart('/')
        var activeChanged = false
        _uiState.update { state ->
            val remaining = state.tabs.filterNot {
                it.relativePath == norm || it.relativePath.startsWith("$norm/")
            }
            val activeRemoved = state.activeTabPath == null ||
                remaining.none { it.relativePath == state.activeTabPath }
            val nextActive = if (activeRemoved) remaining.lastOrNull()?.relativePath else state.activeTabPath
            activeChanged = nextActive != state.activeTabPath && nextActive != null
            state.copy(tabs = remaining, activeTabPath = nextActive)
        }
        if (activeChanged) {
            _uiState.value.activeTab?.let { active ->
                val nextVer = _uiState.value.loadVersion + 1
                _uiState.update { it.copy(loadVersion = nextVer) }
                _commands.tryEmit(EditorCommand.LoadDocument(active.content, active.language, nextVer))
            }
        }
    }

    fun moveTab(relativePath: String, delta: Int) {
        _uiState.update { state ->
            val idx = state.tabs.indexOfFirst { it.relativePath == relativePath }
            if (idx < 0) return@update state
            val targetIdx = (idx + delta).coerceIn(0, state.tabs.lastIndex)
            if (targetIdx == idx) return@update state
            val mutable = state.tabs.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(targetIdx, item)
            state.copy(tabs = mutable)
        }
    }

    fun onEngineChanged(engine: EditorEngineType) {
        _uiState.update { if (it.activeEngine == engine) it else it.copy(activeEngine = engine) }
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
    }

    fun updateReplaceText(text: String) {
        _uiState.update { it.copy(replaceText = text) }
    }

    fun toggleCaseSensitive() {
        _uiState.update { it.copy(caseSensitive = !it.caseSensitive) }
    }

    fun onFindStatsChanged(current: Int, total: Int) {
        _uiState.update {
            if (it.findMatchCurrent == current && it.findMatchTotal == total) it
            else it.copy(findMatchCurrent = current, findMatchTotal = total)
        }
    }

    fun onColorTokenDetected(
        token: ColorFormats.DetectedColorToken?,
        docFrom: Int,
        docTo: Int,
        fallbackHex: String
    ) {
        val target = if (token != null) {
            PendingColorTarget(
                formatMode = token.formatMode,
                initialHex = ColorFormats.toHex(token.color),
                docFrom = docFrom,
                docTo = docTo
            )
        } else {
            PendingColorTarget(
                formatMode = ColorFormatMode.HEX,
                initialHex = fallbackHex
            )
        }
        _uiState.update { it.copy(pendingColorTarget = target) }
    }

    fun applyPickedColor(formatted: String) {
        val target = _uiState.value.pendingColorTarget
        _uiState.update { it.copy(pendingColorTarget = null) }
        if (target != null && target.canReplaceInPlace) {
            _commands.tryEmit(EditorCommand.ReplaceRange(target.docFrom, target.docTo, formatted))
        } else {
            _commands.tryEmit(EditorCommand.InsertText(formatted, formatted.length))
        }
    }

    fun dismissColorPicker() {
        _uiState.update { it.copy(pendingColorTarget = null) }
    }

    fun onContentFlushed(requestId: Long, content: String) {
        pendingFlushes.remove(requestId)?.complete(content)
    }

    private suspend fun flushActiveEditorContent(): String? {
        val active = _uiState.value.activeTab ?: return null
        if (_uiState.value.activeEngine != EditorEngineType.CM6) return active.content
        val reqId = flushIdGen.getAndIncrement()
        val deferred = CompletableDeferred<String>()
        pendingFlushes[reqId] = deferred
        val emitted = _commands.tryEmit(EditorCommand.FlushContent(reqId))
        if (!emitted) {
            pendingFlushes.remove(reqId)
            return active.content
        }
        val flushed = withTimeoutOrNull(250L) { deferred.await() }
        pendingFlushes.remove(reqId)
        if (flushed != null && flushed != active.content) {
            _uiState.update { state ->
                state.copy(
                    tabs = state.tabs.map { tab ->
                        if (tab.relativePath == active.relativePath) tab.copy(content = flushed, isDirty = true)
                        else tab
                    }
                )
            }
        }
        return flushed ?: active.content
    }

    fun onEditorContentChanged(newContent: String) {
        val activePath = _uiState.value.activeTabPath ?: return
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.relativePath == activePath) {
                        if (tab.content == newContent) tab
                        else tab.copy(content = newContent, isDirty = true)
                    } else tab
                }
            )
        }

        // Per-tab crash-recovery draft snapshot + optional debounced auto-save
        autoSaveJobs[activePath]?.cancel()
        autoSaveJobs[activePath] = viewModelScope.launch {
            delay(500)
            repository.saveRecoveryDraft(projectId, activePath, newContent)
            if (currentSettings.autoSave) {
                saveTabInternal(activePath, newContent, autoFormat = false, silent = true)
            }
            autoSaveJobs.remove(activePath)
        }

        // Debounced live preview refresh
        if (currentSettings.livePreviewAutoRefresh) {
            previewJob?.cancel()
            previewJob = viewModelScope.launch {
                delay(currentSettings.previewDebounceMs.toLong())
                triggerPreviewRefresh()
            }
        }

        // Debounced validator diagnostics
        diagnosticsJob?.cancel()
        diagnosticsJob = viewModelScope.launch {
            delay(750)
            runDiagnostics()
        }
    }

    fun onCursorChanged(line: Int, col: Int, selections: Int) {
        val activePath = _uiState.value.activeTabPath ?: return
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.relativePath == activePath) it.copy(cursorLine = line, cursorCol = col, selectionCount = selections)
                    else it
                }
            )
        }
    }

    fun saveActiveFile() {
        val tab = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            val latest = flushActiveEditorContent() ?: tab.content
            saveTabInternal(tab.relativePath, latest, autoFormat = currentSettings.autoFormatOnSave, silent = false)
            incrementPreviewReloadToken()
        }
    }

    fun saveAllFiles() {
        viewModelScope.launch {
            saveAllInternal()
            _uiState.update { it.copy(toastMessage = "All files saved.") }
            incrementPreviewReloadToken()
        }
    }

    fun saveAllFilesAndWait(onDone: () -> Unit) {
        viewModelScope.launch {
            saveAllInternal()
            onDone()
        }
    }

    private suspend fun saveAllInternal() {
        flushActiveEditorContent()
        autoSaveJobs.values.forEach { it.cancel() }
        autoSaveJobs.clear()
        _uiState.value.tabs.filter { it.isDirty }.forEach { tab ->
            saveTabInternal(tab.relativePath, tab.content, autoFormat = currentSettings.autoFormatOnSave, silent = true)
        }
    }

    private suspend fun saveTabInternal(
        path: String,
        content: String,
        autoFormat: Boolean,
        silent: Boolean
    ) {
        val tab = _uiState.value.tabs.firstOrNull { it.relativePath == path } ?: return
        val toSave = if (autoFormat) {
            CodeFormatter.format(content, tab.language, currentSettings.tabSize, currentSettings.useTabs)
        } else content
        runCatching {
            repository.writeFileText(projectId, path, toSave)
        }.onSuccess {
            val formattedChanged = toSave != content
            var shouldReloadEditor = false
            _uiState.update { state ->
                val updatedTabs = state.tabs.map { current ->
                    if (current.relativePath != path) current
                    else if (current.content == content) {
                        if (formattedChanged && state.activeTabPath == path) shouldReloadEditor = true
                        current.copy(content = toSave, isDirty = false)
                    } else {
                        // User typed newer content while save was in flight; preserve newer text & dirty flag
                        current.copy(isDirty = true)
                    }
                }
                val nextVer = if (shouldReloadEditor) state.loadVersion + 1 else state.loadVersion
                state.copy(
                    tabs = updatedTabs,
                    loadVersion = nextVer,
                    toastMessage = if (silent) state.toastMessage else "Saved ${tab.name}"
                )
            }
            if (shouldReloadEditor) {
                _commands.tryEmit(EditorCommand.LoadDocument(toSave, tab.language, _uiState.value.loadVersion))
            }
            if (_uiState.value.tabs.firstOrNull { it.relativePath == path }?.isDirty == false) {
                repository.clearRecoveryDraft(projectId, path)
            }
        }.onFailure {
            _uiState.update { s -> s.copy(errorMessage = it.message ?: "Save failed.") }
        }
    }

    fun formatActiveFile() {
        val tab = _uiState.value.activeTab ?: return
        val formatted = CodeFormatter.format(
            tab.content,
            tab.language,
            currentSettings.tabSize,
            currentSettings.useTabs
        )
        val nextVer = _uiState.value.loadVersion + 1
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.relativePath == tab.relativePath) it.copy(content = formatted, isDirty = true) else it
                },
                loadVersion = nextVer,
                toastMessage = "Formatted ${tab.name}"
            )
        }
        _commands.tryEmit(EditorCommand.LoadDocument(formatted, tab.language, nextVer))
        incrementPreviewReloadToken()
    }

    fun setActivePane(pane: IdePaneTab) {
        _uiState.update { it.copy(activePane = pane) }
        if (pane == IdePaneTab.PREVIEW) {
            triggerPreviewRefresh()
        } else if (pane == IdePaneTab.CHECKS) {
            runDiagnostics()
        }
    }

    fun toggleFullscreenPreview() {
        _uiState.update { it.copy(isFullscreenPreview = !it.isFullscreenPreview) }
    }

    fun setViewportPreset(preset: ViewportPreset) {
        _uiState.update { it.copy(viewportPreset = preset) }
    }

    fun setCustomViewport(widthDp: Int, heightDp: Int) {
        _uiState.update {
            it.copy(
                viewportPreset = ViewportPreset.CUSTOM,
                customWidthDp = widthDp.coerceIn(240, 2000),
                customHeightDp = heightDp.coerceIn(320, 2400)
            )
        }
    }

    fun triggerPreviewRefresh() {
        val state = _uiState.value
        if (state.activeEngine == EditorEngineType.CM6 && state.activeTab != null) {
            viewModelScope.launch {
                flushActiveEditorContent()
                incrementPreviewReloadToken()
            }
        } else {
            incrementPreviewReloadToken()
        }
    }

    private fun incrementPreviewReloadToken() {
        _uiState.update {
            it.copy(previewReloadToken = it.previewReloadToken + 1L, externalCdnHosts = emptySet())
        }
    }

    fun sendEditorCommand(command: EditorCommand) {
        _commands.tryEmit(command)
    }

    fun jumpToDiagnostic(item: DiagnosticItem) {
        val state = _uiState.value
        if (state.activeTabPath != item.filePath) {
            openFile(item.filePath, goToLine = item.line)
        } else if (state.activePane != IdePaneTab.CODE) {
            _uiState.update { it.copy(activePane = IdePaneTab.CODE, pendingGoToLine = item.line) }
        } else {
            _commands.tryEmit(EditorCommand.GoToLine(item.line))
        }
    }

    // --- Console & Interactive REPL ---
    fun onConsoleMessage(levelStr: String, message: String, source: String, line: Int) {
        if (levelStr.equals("clear", ignoreCase = true)) {
            clearConsole()
            return
        }
        val level = when (levelStr.lowercase()) {
            "error" -> ConsoleLevel.ERROR
            "warn" -> ConsoleLevel.WARN
            "info" -> ConsoleLevel.INFO
            "command" -> ConsoleLevel.COMMAND
            "result" -> ConsoleLevel.RESULT
            else -> ConsoleLevel.LOG
        }
        val entry = ConsoleEntry(
            id = logIdGen.getAndIncrement(),
            level = level,
            message = message,
            source = source,
            line = line
        )
        _uiState.update { state ->
            state.copy(consoleLogs = (state.consoleLogs + entry).takeLast(250))
        }
    }

    fun updateReplInput(text: String) {
        _uiState.update { it.copy(replInput = text, replHistoryIndex = -1) }
    }

    fun submitReplCommand(rawOverride: String? = null) {
        val code = (rawOverride ?: _uiState.value.replInput).trim()
        if (code.isEmpty()) return
        onConsoleMessage("command", code, "repl", 0)
        _uiState.update { state ->
            val updatedHistory = if (state.replHistory.lastOrNull() == code) {
                state.replHistory
            } else {
                (state.replHistory + code).takeLast(100)
            }
            state.copy(replInput = "", replHistory = updatedHistory, replHistoryIndex = -1)
        }
        _replEvalRequests.tryEmit(code)
    }

    fun navigateReplHistory(direction: Int) {
        val state = _uiState.value
        val history = state.replHistory
        if (history.isEmpty()) return
        val nextIndex = when {
            direction < 0 -> { // Older (↑)
                if (state.replHistoryIndex == -1) history.lastIndex
                else (state.replHistoryIndex - 1).coerceAtLeast(0)
            }
            else -> { // Newer (↓)
                if (state.replHistoryIndex == -1) -1
                else if (state.replHistoryIndex >= history.lastIndex) -1
                else state.replHistoryIndex + 1
            }
        }
        val nextInput = if (nextIndex == -1) "" else history[nextIndex]
        _uiState.update { it.copy(replInput = nextInput, replHistoryIndex = nextIndex) }
    }

    fun onExternalCdnNotice(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (clean in state.externalCdnHosts) state
            else state.copy(externalCdnHosts = state.externalCdnHosts + clean)
        }
    }

    fun clearConsole() {
        _uiState.update { it.copy(consoleLogs = emptyList()) }
    }

    // --- Validator ---
    fun runDiagnostics() {
        viewModelScope.launch {
            val allOnDisk = repository.readAllTextFiles(projectId).toMutableMap()
            _uiState.value.tabs.filter { it.isDirty }.forEach { tab ->
                allOnDisk[tab.relativePath] = tab.content
            }
            val existingPaths = _uiState.value.files.filter { !it.isDirectory }.map { it.relativePath }.toSet()
            val results = ProjectValidator.validateProject(allOnDisk, existingPaths)
            _uiState.update { it.copy(diagnostics = results) }
            _uiState.value.activeTabPath?.let { pushFileDiagnosticsToEditor(it) }
        }
    }

    private fun pushFileDiagnosticsToEditor(path: String) {
        val forFile = _uiState.value.diagnostics.filter { it.filePath == path }
        _commands.tryEmit(EditorCommand.SetDiagnostics(forFile))
    }

    // --- File Explorer CRUD ---
    fun createNewFile(relativePath: String) {
        viewModelScope.launch {
            runCatching {
                val safe = PathSecurity.normalizeRelativePath(relativePath)
                val starter = when (safe.substringAfterLast('.', "").lowercase()) {
                    "html", "htm" -> "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\" />\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n  <title>Page</title>\n</head>\n<body>\n  \n</body>\n</html>\n"
                    "css" -> "/* Styles */\n"
                    "js" -> "// Script\n"
                    "json" -> "{\n  \n}\n"
                    "md" -> "# Notes\n"
                    else -> ""
                }
                repository.createFile(projectId, safe, starter)
                safe
            }.onSuccess { safe ->
                refreshTree()
                openFile(safe)
                _uiState.update { it.copy(toastMessage = "Created $safe") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Invalid file name.") }
            }
        }
    }

    fun createNewFolder(relativePath: String) {
        viewModelScope.launch {
            runCatching {
                val safe = PathSecurity.normalizeRelativePath(relativePath)
                repository.createFolder(projectId, safe)
                safe
            }.onSuccess { safe ->
                refreshTree()
                _uiState.update { it.copy(toastMessage = "Created folder $safe") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Invalid folder name.") }
            }
        }
    }

    fun saveActiveTabAsCopy(destRelativePath: String) {
        val active = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            runCatching {
                val safeDest = PathSecurity.normalizeRelativePath(destRelativePath)
                repository.writeFileText(projectId, safeDest, active.content)
                safeDest
            }.onSuccess { safeDest ->
                refreshTree()
                openFile(safeDest)
                runDiagnostics()
                _uiState.update { it.copy(toastMessage = "Saved copy as $safeDest") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Save As failed.") }
            }
        }
    }

    fun renameOrMoveEntry(oldPath: String, newPath: String) {
        viewModelScope.launch {
            runCatching {
                val safeOld = PathSecurity.normalizeRelativePath(oldPath)
                val safeNew = PathSecurity.normalizeRelativePath(newPath)
                repository.renameEntry(projectId, safeOld, safeNew)
                safeOld to safeNew
            }.onSuccess { (safeOld, safeNew) ->
                val refreshedProject = repository.getProject(projectId)
                _uiState.update { state ->
                    val newTabs = state.tabs.map { tab ->
                        val remapped = when {
                            tab.relativePath == safeOld -> safeNew
                            tab.relativePath.startsWith("$safeOld/") -> "$safeNew/${tab.relativePath.removePrefix("$safeOld/")}"
                            else -> tab.relativePath
                        }
                        if (remapped != tab.relativePath) {
                            tab.copy(relativePath = remapped, name = remapped.substringAfterLast('/'))
                        } else tab
                    }
                    val newActive = state.activeTabPath?.let { cur ->
                        when {
                            cur == safeOld -> safeNew
                            cur.startsWith("$safeOld/") -> "$safeNew/${cur.removePrefix("$safeOld/")}"
                            else -> cur
                        }
                    }
                    state.copy(
                        project = refreshedProject ?: state.project,
                        tabs = newTabs,
                        activeTabPath = newActive,
                        toastMessage = "Updated to $safeNew"
                    )
                }
                refreshTree()
                runDiagnostics()
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Move/rename failed.") }
            }
        }
    }

    fun copyEntry(sourcePath: String, destPath: String) {
        viewModelScope.launch {
            runCatching {
                val safeDest = PathSecurity.normalizeRelativePath(destPath)
                repository.copyEntry(projectId, sourcePath, safeDest)
                safeDest
            }.onSuccess { safeDest ->
                refreshTree()
                _uiState.update { it.copy(toastMessage = "Copied to $safeDest") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Copy failed.") }
            }
        }
    }

    fun deleteEntry(relativePath: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteEntry(projectId, relativePath)
            }.onSuccess {
                autoSaveJobs.remove(relativePath)?.cancel()
                val refreshedProject = repository.getProject(projectId)
                closeTab(relativePath)
                _uiState.update { it.copy(project = refreshedProject ?: it.project) }
                refreshTree()
                runDiagnostics()
                _uiState.update { it.copy(toastMessage = "Deleted $relativePath") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Delete failed.") }
            }
        }
    }

    fun deleteEntries(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                paths.sortedByDescending { it.length }.forEach { path ->
                    repository.deleteEntry(projectId, path)
                }
            }.onSuccess {
                paths.forEach { p ->
                    autoSaveJobs.remove(p)?.cancel()
                    closeTab(p)
                }
                val refreshedProject = repository.getProject(projectId)
                _uiState.update { it.copy(project = refreshedProject ?: it.project) }
                refreshTree()
                runDiagnostics()
                _uiState.update { it.copy(toastMessage = "Deleted ${paths.size} item(s)") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Batch delete failed.") }
            }
        }
    }

    fun importAsset(targetFolder: String, uri: Uri) {
        viewModelScope.launch {
            val conflict = runCatching { repository.checkAssetConflict(projectId, targetFolder, uri) }.getOrNull()
            if (conflict != null) {
                _uiState.update { it.copy(pendingAssetConflict = conflict) }
                return@launch
            }
            importAssetDirect(targetFolder, uri, null)
        }
    }

    fun resolveAssetConflictReplace() {
        val conflict = _uiState.value.pendingAssetConflict ?: return
        _uiState.update { it.copy(pendingAssetConflict = null) }
        importAssetDirect(conflict.targetFolder, conflict.uri, null)
    }

    fun resolveAssetConflictKeepBoth() {
        val conflict = _uiState.value.pendingAssetConflict ?: return
        _uiState.update { it.copy(pendingAssetConflict = null) }
        importAssetDirect(conflict.targetFolder, conflict.uri, conflict.suggestedName)
    }

    fun dismissAssetConflict() {
        _uiState.update { it.copy(pendingAssetConflict = null) }
    }

    private fun importAssetDirect(targetFolder: String, uri: Uri, nameOverride: String?) {
        viewModelScope.launch {
            runCatching {
                repository.importAssetFromUri(projectId, targetFolder, uri, nameOverride)
            }.onSuccess { rel ->
                refreshTree()
                runDiagnostics()
                _uiState.update { it.copy(toastMessage = "Imported asset $rel") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Asset import failed.") }
            }
        }
    }

    fun exportActiveFileToUri(uri: Uri) {
        val tab = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            runCatching {
                repository.exportTextToUri(uri, tab.content)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = "Exported ${tab.name}") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Export failed.") }
            }
        }
    }

    fun exportProjectZipToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                saveAllPendingSync()
                repository.exportZipToUri(projectId, uri)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = "Project exported as ZIP.") }
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "ZIP export failed.") }
            }
        }
    }

    fun shareActiveFile(context: Context, onIntentReady: (Intent) -> Unit) {
        val tab = _uiState.value.activeTab ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            val latest = flushActiveEditorContent() ?: tab.content
            runCatching {
                withContext(Dispatchers.IO) {
                    val shareDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                    val safeName = PathSecurity.sanitizeFileName(tab.name.substringBeforeLast('.'))
                    val ext = tab.name.substringAfterLast('.', "txt")
                    val out = File(shareDir, "$safeName.$ext")
                    out.writeText(latest, Charsets.UTF_8)
                    val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", out)
                    val mime = when (ext.lowercase()) {
                        "html", "htm" -> "text/html"
                        "css" -> "text/css"
                        "js" -> "text/javascript"
                        "json" -> "application/json"
                        else -> "text/plain"
                    }
                    Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
            }.onSuccess { intent ->
                onIntentReady(Intent.createChooser(intent, "Share ${tab.name}"))
            }.onFailure {
                _uiState.update { s -> s.copy(errorMessage = it.message ?: "Could not share file.") }
            }
        }
    }

    suspend fun exportZipForShare(): File? {
        saveAllPendingSync()
        val proj = _uiState.value.project ?: return null
        return runCatching { repository.exportProjectZipToCache(proj) }
            .onFailure { _uiState.update { s -> s.copy(errorMessage = it.message) } }
            .getOrNull()
    }

    private suspend fun saveAllPendingSync() {
        flushActiveEditorContent()
        _uiState.value.tabs.filter { it.isDirty }.forEach { tab ->
            repository.writeFileText(projectId, tab.relativePath, tab.content)
        }
        _uiState.update { s -> s.copy(tabs = s.tabs.map { it.copy(isDirty = false) }) }
    }

    private suspend fun refreshTree() {
        val tree = repository.listProjectTree(projectId)
        _uiState.update { it.copy(files = tree) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(toastMessage = null, errorMessage = null) }
    }

    class Factory(
        private val projectId: String,
        private val repository: ProjectRepository,
        private val initialFilePath: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IdeViewModel(projectId, repository, initialFilePath) as T
        }
    }
}
