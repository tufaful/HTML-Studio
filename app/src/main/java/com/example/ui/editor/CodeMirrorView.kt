package com.example.ui.editor

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.prefs.StudioSettings
import com.example.data.repo.EmmetExpander
import com.example.data.security.EditorWebViewClient
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.EditorCommand
import com.example.ui.viewmodel.EditorEngineType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

private class EditorJsBridge(
    private val onReady: () -> Unit,
    private val onError: (String) -> Unit,
    private val onChanged: (String) -> Unit,
    private val onCursor: (Int, Int, Int) -> Unit,
    private val onShortcut: (String, Boolean, Boolean, Boolean) -> Unit
) {
    @JavascriptInterface
    fun onEditorReady(status: String) {
        onReady()
    }

    @JavascriptInterface
    fun onEditorError(error: String) {
        onError(error)
    }

    @JavascriptInterface
    fun onContentSynced(status: String) {
        // Handshake acknowledged
    }

    @JavascriptInterface
    fun onContentChanged(content: String) {
        onChanged(content)
    }

    @JavascriptInterface
    fun onCursorChanged(json: String) {
        runCatching {
            val obj = JSONObject(json)
            onCursor(obj.optInt("line", 1), obj.optInt("col", 1), obj.optInt("selections", 1))
        }
    }

    @JavascriptInterface
    fun onShortcutKey(json: String) {
        runCatching {
            val obj = JSONObject(json)
            val key = obj.optString("key", "")
            if (key.isNotEmpty()) {
                onShortcut(
                    key,
                    obj.optBoolean("ctrl", false),
                    obj.optBoolean("alt", false),
                    obj.optBoolean("shift", false)
                )
            }
        }
    }
}

private fun jsQuote(text: String): String {
    return JSONObject.quote(text)
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
}

private data class NativeSnapshot(
    val text: String,
    val selection: TextRange
)

private const val MAX_NATIVE_UNDO = 50
private const val MAX_SYNTAX_HIGHLIGHT_CHARS = 80_000

private fun MutableList<NativeSnapshot>.pushSnapshot(snapshot: NativeSnapshot) {
    add(snapshot)
    if (size > MAX_NATIVE_UNDO) removeAt(0)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodeMirrorView(
    content: String,
    language: String,
    loadVersion: Long,
    isDark: Boolean,
    accentHex: String,
    settings: StudioSettings,
    commands: SharedFlow<EditorCommand>,
    onContentChanged: (String) -> Unit,
    onCursorChanged: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    fileKey: String = language,
    pendingGoToLine: Int? = null,
    onGoToLineConsumed: () -> Unit = {},
    onEmmetNotFound: () -> Unit = {},
    onEngineChanged: (EditorEngineType) -> Unit = {},
    onFindStatsChanged: (Int, Int) -> Unit = { _, _ -> },
    onColorDetected: (String?) -> Unit = {},
    onColorTokenDetected: ((ColorFormats.DetectedColorToken?, Int, Int) -> Unit)? = null,
    onContentFlushed: (Long, String) -> Unit = { _, _ -> },
    ctrlArmed: Boolean = false,
    altArmed: Boolean = false,
    onStickyShortcut: (String, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> }
) {
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    var isReady by remember { mutableStateOf(false) }
    var cmFailed by remember { mutableStateOf(false) }
    var useNativeFallback by remember { mutableStateOf(false) }
    var nativeScrollToLine by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var nativeScrollSeq by remember { mutableStateOf(0L) }

    val currentContent = rememberUpdatedState(content)
    val currentLanguage = rememberUpdatedState(language)
    val currentPendingGoToLine = rememberUpdatedState(pendingGoToLine)
    val currentOnGoToLineConsumed = rememberUpdatedState(onGoToLineConsumed)
    val currentOnChanged = rememberUpdatedState(onContentChanged)
    val currentOnCursor = rememberUpdatedState(onCursorChanged)
    val currentOnEmmetNotFound = rememberUpdatedState(onEmmetNotFound)
    val currentOnEngineChanged = rememberUpdatedState(onEngineChanged)
    val currentOnFindStatsChanged = rememberUpdatedState(onFindStatsChanged)
    val currentOnColorDetected = rememberUpdatedState(onColorDetected)
    val currentOnColorTokenDetected = rememberUpdatedState(onColorTokenDetected)
    val currentOnContentFlushed = rememberUpdatedState(onContentFlushed)
    val currentOnStickyShortcut = rememberUpdatedState(onStickyShortcut)

    LaunchedEffect(isReady, useNativeFallback) {
        currentOnEngineChanged.value(
            if (isReady && !useNativeFallback) EditorEngineType.CM6 else EditorEngineType.LITE
        )
    }

    // Keep native fallback editor state in sync; isolate undo/redo stacks strictly per fileKey
    var nativeValue by remember(loadVersion) {
        val targetLine = pendingGoToLine
        if (targetLine != null && targetLine > 1) {
            val lines = content.lines()
            val idx = (targetLine - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
            val offset = lines.take(idx).sumOf { it.length + 1 }.coerceIn(0, content.length)
            mutableStateOf(TextFieldValue(content, TextRange(offset)))
        } else {
            mutableStateOf(TextFieldValue(content))
        }
    }
    val nativeUndoStack = remember(fileKey) { mutableListOf<NativeSnapshot>() }
    val nativeRedoStack = remember(fileKey) { mutableListOf<NativeSnapshot>() }

    // If CodeMirror hasn't reported ready within 1.5s, show the crisp white native Compose editor seamlessly
    LaunchedEffect(Unit) {
        delay(1500)
        if (!isReady) {
            useNativeFallback = true
        }
    }

    fun pushConfig(view: WebView) {
        val cfg = JSONObject().apply {
            put("dark", false)
            put("fontSize", settings.editorFontSize)
            put("accent", accentHex)
            put("tabSize", settings.tabSize)
            put("useTabs", settings.useTabs)
            put("wordWrap", settings.wordWrap)
            put("showLineNumbers", settings.showLineNumbers)
        }.toString()
        view.evaluateJavascript(
            "window.HtmlStudioCM && window.HtmlStudioCM.applyConfig(${jsQuote(cfg)});",
            null
        )
    }

    fun pushDocument(view: WebView, text: String, lang: String, initialLine: Int? = null) {
        val lineArg = initialLine?.takeIf { it > 0 }?.toString() ?: "null"
        view.evaluateJavascript(
            "window.HtmlStudioCM && window.HtmlStudioCM.setDocument(${jsQuote(text)}, ${jsQuote(lang)}, $lineArg);",
            null
        )
    }

    fun verifyAndActivateCm(view: WebView) {
        view.evaluateJavascript("Boolean(window.HtmlStudioCM && typeof window.HtmlStudioCM.setDocument === 'function')") { result ->
            if (result == "true") {
                isReady = true
                useNativeFallback = false
                pushConfig(view)
                val targetLine = currentPendingGoToLine.value
                pushDocument(view, currentContent.value, currentLanguage.value, targetLine)
                if (targetLine != null) {
                    currentOnGoToLineConsumed.value()
                }
            } else {
                cmFailed = true
                useNativeFallback = true
            }
        }
    }

    LaunchedEffect(isReady, isDark, accentHex, settings.editorFontSize, settings.tabSize, settings.useTabs, settings.wordWrap, settings.showLineNumbers) {
        val wv = webViewRef.value ?: return@LaunchedEffect
        if (isReady && !useNativeFallback) pushConfig(wv)
    }

    LaunchedEffect(isReady, useNativeFallback, ctrlArmed, altArmed) {
        val wv = webViewRef.value ?: return@LaunchedEffect
        if (isReady && !useNativeFallback) {
            wv.evaluateJavascript(
                "window.HtmlStudioCM && window.HtmlStudioCM.setStickyModifiers($ctrlArmed, $altArmed);",
                null
            )
        }
    }

    LaunchedEffect(isReady, loadVersion) {
        if (isReady && !useNativeFallback) {
            val wv = webViewRef.value ?: return@LaunchedEffect
            val targetLine = currentPendingGoToLine.value
            pushDocument(wv, currentContent.value, currentLanguage.value, targetLine)
            if (targetLine != null) {
                currentOnGoToLineConsumed.value()
            }
        } else if (pendingGoToLine != null) {
            val targetLine = pendingGoToLine
            nativeScrollSeq++
            nativeScrollToLine = targetLine to nativeScrollSeq
            currentOnCursor.value(targetLine, 1, 1)
            currentOnGoToLineConsumed.value()
        }
    }

    LaunchedEffect(commands, isReady, useNativeFallback) {
        commands.collect { cmd ->
            if (useNativeFallback || !isReady) {
                when (cmd) {
                    is EditorCommand.LoadDocument -> {
                        val line = cmd.goToLine
                        if (line != null && line > 1) {
                            val lines = cmd.content.lines()
                            val targetIdx = (line - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
                            val offset = lines.take(targetIdx).sumOf { it.length + 1 }.coerceIn(0, cmd.content.length)
                            nativeValue = TextFieldValue(cmd.content, TextRange(offset))
                            nativeScrollSeq++
                            nativeScrollToLine = (targetIdx + 1) to nativeScrollSeq
                            currentOnCursor.value(targetIdx + 1, 1, 1)
                        } else {
                            nativeValue = TextFieldValue(cmd.content)
                        }
                    }
                    is EditorCommand.FlushContent -> {
                        currentOnContentFlushed.value(cmd.requestId, nativeValue.text)
                    }
                    is EditorCommand.ReplaceRange -> {
                        nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                        nativeRedoStack.clear()
                        val len = nativeValue.text.length
                        val start = cmd.from.coerceIn(0, len)
                        val end = cmd.to.coerceIn(start, len)
                        val updated = nativeValue.text.replaceRange(start, end, cmd.text)
                        val nextCursor = (start + cmd.text.length).coerceIn(0, updated.length)
                        nativeValue = TextFieldValue(updated, TextRange(nextCursor))
                        currentOnChanged.value(updated)
                    }
                    is EditorCommand.InsertText -> {
                        nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                        nativeRedoStack.clear()
                        val sel = nativeValue.selection
                        val start = sel.start.coerceIn(0, nativeValue.text.length)
                        val end = sel.end.coerceIn(start, nativeValue.text.length)
                        val updated = nativeValue.text.replaceRange(start, end, cmd.text)
                        val nextCursor = (start + (cmd.cursorOffset ?: cmd.text.length)).coerceIn(0, updated.length)
                        nativeValue = TextFieldValue(updated, TextRange(nextCursor))
                        currentOnChanged.value(updated)
                    }
                    EditorCommand.Undo -> {
                        if (nativeUndoStack.isNotEmpty()) {
                            nativeRedoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                            val prev = nativeUndoStack.removeAt(nativeUndoStack.lastIndex)
                            val clamped = TextRange(
                                prev.selection.start.coerceIn(0, prev.text.length),
                                prev.selection.end.coerceIn(0, prev.text.length)
                            )
                            nativeValue = TextFieldValue(prev.text, clamped)
                            currentOnChanged.value(prev.text)
                        }
                    }
                    EditorCommand.Redo -> {
                        if (nativeRedoStack.isNotEmpty()) {
                            nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                            val next = nativeRedoStack.removeAt(nativeRedoStack.lastIndex)
                            val clamped = TextRange(
                                next.selection.start.coerceIn(0, next.text.length),
                                next.selection.end.coerceIn(0, next.text.length)
                            )
                            nativeValue = TextFieldValue(next.text, clamped)
                            currentOnChanged.value(next.text)
                        }
                    }
                    EditorCommand.SelectAll -> {
                        nativeValue = nativeValue.copy(selection = TextRange(0, nativeValue.text.length))
                    }
                    EditorCommand.ToggleComment -> {
                        val updated = toggleLineComment(nativeValue, currentLanguage.value)
                        if (updated.text != nativeValue.text) {
                            nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                            nativeRedoStack.clear()
                            nativeValue = updated
                            currentOnChanged.value(updated.text)
                        }
                    }
                    is EditorCommand.MoveCursor -> {
                        val target = (nativeValue.selection.end + cmd.delta).coerceIn(0, nativeValue.text.length)
                        nativeValue = nativeValue.copy(selection = TextRange(target))
                        val before = nativeValue.text.substring(0, target)
                        currentOnCursor.value(before.count { it == '\n' } + 1, (before.length - before.lastIndexOf('\n')).coerceAtLeast(1), 1)
                    }
                    is EditorCommand.FindQuery -> {
                        val q = cmd.query
                        if (q.isNotEmpty()) {
                            val result = applyNativeFind(nativeValue, q, cmd.replaceText, cmd.caseSensitive, cmd.action)
                            if (result.text != nativeValue.text) {
                                nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                                nativeRedoStack.clear()
                                currentOnChanged.value(result.text)
                            }
                            nativeValue = result
                            val (cur, total) = computeNativeMatchStats(result, q, cmd.caseSensitive)
                            currentOnFindStatsChanged.value(cur, total)
                            val before = result.text.substring(0, result.selection.start.coerceIn(0, result.text.length))
                            currentOnCursor.value(before.count { it == '\n' } + 1, (before.length - before.lastIndexOf('\n')).coerceAtLeast(1), 1)
                        } else {
                            currentOnFindStatsChanged.value(0, 0)
                        }
                    }
                    is EditorCommand.RefreshFindStats -> {
                        val (cur, total) = computeNativeMatchStats(nativeValue, cmd.query, cmd.caseSensitive)
                        currentOnFindStatsChanged.value(cur, total)
                    }
                    EditorCommand.RequestColorAtCursor -> {
                        val text = nativeValue.text
                        val cursor = nativeValue.selection.end.coerceIn(0, text.length)
                        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0 || cursor == 0) 0 else it + 1 }
                        val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
                        val lineText = text.substring(lineStart, lineEnd)
                        val token = ColorFormats.detectColorTokenInLine(lineText, cursor - lineStart)
                        val tokenHandler = currentOnColorTokenDetected.value
                        if (tokenHandler != null) {
                            if (token != null) {
                                tokenHandler(token, lineStart + token.startCol, lineStart + token.endColExclusive)
                            } else {
                                tokenHandler(null, -1, -1)
                            }
                        } else {
                            currentOnColorDetected.value(token?.let { ColorFormats.toHex(it.color) })
                        }
                    }
                    EditorCommand.ExpandEmmet -> {
                        val cursor = nativeValue.selection.end.coerceIn(0, nativeValue.text.length)
                        val token = EmmetExpander.extractTokenBeforeCursor(nativeValue.text, cursor)
                        val indent = if (settings.useTabs) "\t" else " ".repeat(settings.tabSize.coerceIn(2, 8))
                        val expansion = EmmetExpander.expand(token, currentLanguage.value, indent)
                        if (expansion != null) {
                            nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                            nativeRedoStack.clear()
                            val start = (cursor - expansion.replaceLength).coerceIn(0, cursor)
                            val updated = nativeValue.text.replaceRange(start, cursor, expansion.expandedText)
                            val nextCursor = (start + expansion.cursorOffset).coerceIn(0, updated.length)
                            nativeValue = TextFieldValue(updated, TextRange(nextCursor))
                            currentOnChanged.value(updated)
                            val before = updated.substring(0, nextCursor)
                            currentOnCursor.value(before.count { it == '\n' } + 1, (before.length - before.lastIndexOf('\n')).coerceAtLeast(1), 1)
                        } else {
                            currentOnEmmetNotFound.value()
                        }
                    }
                    is EditorCommand.GoToLine -> {
                        val lines = nativeValue.text.lines()
                        val targetIdx = (cmd.line - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
                        val offset = lines.take(targetIdx).sumOf { it.length + 1 }.coerceIn(0, nativeValue.text.length)
                        nativeValue = nativeValue.copy(selection = TextRange(offset))
                        nativeScrollSeq++
                        nativeScrollToLine = (targetIdx + 1) to nativeScrollSeq
                        currentOnCursor.value(targetIdx + 1, 1, 1)
                    }
                    else -> Unit
                }
            } else {
                val wv = webViewRef.value ?: return@collect
                when (cmd) {
                    is EditorCommand.LoadDocument -> pushDocument(wv, cmd.content, cmd.language, cmd.goToLine)
                    is EditorCommand.FlushContent -> {
                        wv.evaluateJavascript("window.HtmlStudioCM ? window.HtmlStudioCM.getDocument() : null") { raw ->
                            val doc = runCatching {
                                if (raw == null || raw == "null") currentContent.value
                                else JSONTokener(raw).nextValue() as? String ?: currentContent.value
                            }.getOrDefault(currentContent.value)
                            currentOnContentFlushed.value(cmd.requestId, doc)
                        }
                    }
                    is EditorCommand.ReplaceRange -> {
                        wv.evaluateJavascript(
                            "window.HtmlStudioCM && window.HtmlStudioCM.replaceRange(${cmd.from}, ${cmd.to}, ${jsQuote(cmd.text)});",
                            null
                        )
                    }
                    is EditorCommand.InsertText -> {
                        val offsetArg = cmd.cursorOffset?.toString() ?: "null"
                        wv.evaluateJavascript(
                            "window.HtmlStudioCM && window.HtmlStudioCM.insertText(${jsQuote(cmd.text)}, $offsetArg);",
                            null
                        )
                    }
                    EditorCommand.Undo -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.undo();", null)
                    EditorCommand.Redo -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.redo();", null)
                    EditorCommand.SelectAll -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.selectAll();", null)
                    EditorCommand.ToggleComment -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.toggleComment();", null)
                    EditorCommand.AddCursorBelow -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.addCursorBelow();", null)
                    EditorCommand.OpenFind -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.openFind();", null)
                    EditorCommand.ExpandEmmet -> {
                        wv.evaluateJavascript("window.HtmlStudioCM ? window.HtmlStudioCM.getBeforeCursor() : ''") { raw ->
                            val lineBefore = runCatching {
                                val parsed = JSONTokener(raw ?: "\"\"").nextValue()
                                parsed as? String ?: ""
                            }.getOrDefault("")
                            val token = EmmetExpander.extractTokenBeforeCursor(lineBefore, lineBefore.length)
                            val indent = if (settings.useTabs) "\t" else " ".repeat(settings.tabSize.coerceIn(2, 8))
                            val expansion = EmmetExpander.expand(token, currentLanguage.value, indent)
                            if (expansion != null) {
                                wv.evaluateJavascript(
                                    "window.HtmlStudioCM && window.HtmlStudioCM.replaceBeforeCursor(${expansion.replaceLength}, ${jsQuote(expansion.expandedText)}, ${expansion.cursorOffset});",
                                    null
                                )
                            } else {
                                currentOnEmmetNotFound.value()
                            }
                        }
                    }
                    is EditorCommand.FindQuery -> wv.evaluateJavascript(
                        "window.HtmlStudioCM ? window.HtmlStudioCM.findQuery(${jsQuote(cmd.query)}, ${cmd.caseSensitive}, ${jsQuote(cmd.replaceText)}, ${jsQuote(cmd.action)}) : ''"
                    ) { raw ->
                        val stats = parseMatchStatsJson(raw)
                        currentOnFindStatsChanged.value(stats.first, stats.second)
                    }
                    is EditorCommand.RefreshFindStats -> wv.evaluateJavascript(
                        "window.HtmlStudioCM ? window.HtmlStudioCM.getMatchStats(${jsQuote(cmd.query)}, ${cmd.caseSensitive}) : ''"
                    ) { raw ->
                        val stats = parseMatchStatsJson(raw)
                        currentOnFindStatsChanged.value(stats.first, stats.second)
                    }
                    EditorCommand.RequestColorAtCursor -> wv.evaluateJavascript(
                        "window.HtmlStudioCM ? window.HtmlStudioCM.getColorTokenAtCursor() : ''"
                    ) { raw ->
                        val parsed = runCatching {
                            val unquoted = JSONTokener(raw ?: "\"\"").nextValue() as? String ?: ""
                            if (unquoted.isBlank()) null
                            else {
                                val obj = JSONObject(unquoted)
                                val line = obj.optString("line", "")
                                val col = obj.optInt("col", 0)
                                val lineFrom = obj.optInt("lineFrom", 0)
                                val tok = ColorFormats.detectColorTokenInLine(line, col)
                                if (tok != null) Triple(tok, lineFrom + tok.startCol, lineFrom + tok.endColExclusive) else null
                            }
                        }.getOrNull()
                        val tokenHandler = currentOnColorTokenDetected.value
                        if (tokenHandler != null) {
                            if (parsed != null) tokenHandler(parsed.first, parsed.second, parsed.third)
                            else tokenHandler(null, -1, -1)
                        } else {
                            currentOnColorDetected.value(parsed?.first?.let { ColorFormats.toHex(it.color) })
                        }
                    }
                    is EditorCommand.MoveCursor -> wv.evaluateJavascript(
                        "window.HtmlStudioCM && window.HtmlStudioCM.moveCursor(${cmd.delta});",
                        null
                    )
                    is EditorCommand.GoToLine -> wv.evaluateJavascript("window.HtmlStudioCM && window.HtmlStudioCM.goToLine(${cmd.line});", null)
                    is EditorCommand.SetDiagnostics -> {
                        val arr = JSONArray()
                        cmd.items.forEach { d ->
                            arr.put(JSONObject().apply {
                                put("line", d.line)
                                put("column", d.column)
                                put("severity", d.severity.name.lowercase())
                                put("message", d.message)
                            })
                        }
                        wv.evaluateJavascript(
                            "window.HtmlStudioCM && window.HtmlStudioCM.setDiagnostics(${jsQuote(arr.toString())});",
                            null
                        )
                    }
                }
            }
        }
    }

    Box(modifier = modifier.background(Color.White)) {
        if (!cmFailed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.WHITE)
                        overScrollMode = WebView.OVER_SCROLL_NEVER
                        isFocusable = true
                        isFocusableInTouchMode = true

                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = false
                        this.settings.allowFileAccess = false
                        this.settings.allowContentAccess = false
                        @Suppress("DEPRECATION")
                        this.settings.allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        this.settings.allowUniversalAccessFromFileURLs = false

                        addJavascriptInterface(
                            EditorJsBridge(
                                onReady = {
                                    post {
                                        verifyAndActivateCm(this)
                                    }
                                },
                                onError = { _ ->
                                    post {
                                        cmFailed = true
                                        useNativeFallback = true
                                    }
                                },
                                onChanged = { text -> post { currentOnChanged.value(text) } },
                                onCursor = { line, col, sel -> post { currentOnCursor.value(line, col, sel) } },
                                onShortcut = { key, ctrl, alt, shift ->
                                    post { currentOnStickyShortcut.value(key, ctrl, alt, shift) }
                                }
                            ),
                            "HtmlStudioEditorBridge"
                        )

                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(cm: ConsoleMessage): Boolean {
                                if (!isReady &&
                                    cm.messageLevel() == ConsoleMessage.MessageLevel.ERROR &&
                                    !cm.message().contains("font", ignoreCase = true)
                                ) {
                                    post {
                                        if (!isReady) {
                                            cmFailed = true
                                            useNativeFallback = true
                                        }
                                    }
                                }
                                return true
                            }
                        }

                        webViewClient = EditorWebViewClient(
                            context = ctx,
                            onReady = {
                                post {
                                    if (!isReady) {
                                        verifyAndActivateCm(this)
                                    }
                                }
                            },
                            onError = { _ ->
                                post {
                                    cmFailed = true
                                    useNativeFallback = true
                                }
                            }
                        )

                        val html = runCatching {
                            ctx.assets.open("editor/index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
                        }.getOrDefault("<!DOCTYPE html><html><body style='background:#fff'></body></html>")

                        loadDataWithBaseURL(
                            "https://${EditorWebViewClient.EDITOR_HOST}/",
                            html,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef.value = this
                    }
                },
                update = { wv ->
                    webViewRef.value = wv
                }
            )
        }

        // Always render crisp white native Compose syntax-highlighted editor while WebView initializes or if unavailable
        if (useNativeFallback || !isReady) {
            NativeLightCodeEditor(
                value = nativeValue,
                language = language,
                fontSizeSp = settings.editorFontSize,
                wordWrap = settings.wordWrap,
                showLineNumbers = settings.showLineNumbers,
                scrollToLineRequest = nativeScrollToLine,
                onValueChange = { next ->
                    if ((ctrlArmed || altArmed) && next.text.length == nativeValue.text.length + 1) {
                        val insertIdx = (next.selection.start - 1).coerceIn(0, next.text.lastIndex)
                        val ch = next.text[insertIdx]
                        val key = if (ch == '\n') "Enter" else ch.toString()
                        currentOnStickyShortcut.value(key, ctrlArmed, altArmed, ch.isUpperCase())
                        return@NativeLightCodeEditor
                    }
                    if (next.text != nativeValue.text) {
                        nativeUndoStack.pushSnapshot(NativeSnapshot(nativeValue.text, nativeValue.selection))
                        nativeRedoStack.clear()
                        currentOnChanged.value(next.text)
                    }
                    nativeValue = next
                    val before = next.text.substring(0, next.selection.start.coerceIn(0, next.text.length))
                    val line = before.count { it == '\n' } + 1
                    val col = before.length - before.lastIndexOf('\n')
                    currentOnCursor.value(line, col.coerceAtLeast(1), 1)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef.value?.destroy()
            webViewRef.value = null
        }
    }
}

@Composable
private fun NativeLightCodeEditor(
    value: TextFieldValue,
    language: String,
    fontSizeSp: Int,
    wordWrap: Boolean,
    showLineNumbers: Boolean,
    scrollToLineRequest: Pair<Int, Long>?,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val lineCount = remember(value.text) { (value.text.count { it == '\n' } + 1).coerceAtLeast(1) }
    val lineHeightSp = (fontSizeSp * 1.55f).sp
    val syntaxTransformation = remember(language) { SimpleLightSyntaxTransformation(language) }

    LaunchedEffect(scrollToLineRequest) {
        val (line, _) = scrollToLineRequest ?: return@LaunchedEffect
        val lineHeightPx = with(density) { lineHeightSp.toPx() }
        val targetPx = ((line - 1).coerceAtLeast(0) * lineHeightPx).toInt()
        vScroll.animateScrollTo(targetPx.coerceIn(0, vScroll.maxValue))
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(vScroll)
            .padding(top = 8.dp, bottom = 120.dp)
    ) {
        if (showLineNumbers) {
            val gutterText = remember(lineCount) { (1..lineCount).joinToString("\n") }
            Text(
                text = gutterText,
                style = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = (fontSizeSp - 1).coerceAtLeast(10).sp,
                    lineHeight = lineHeightSp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.End
                ),
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .background(Color(0xFFF8FAFC))
                    .padding(end = 8.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontFamily = JetBrainsMono,
                fontSize = fontSizeSp.sp,
                lineHeight = lineHeightSp,
                color = Color(0xFF0F172A)
            ),
            cursorBrush = SolidColor(Color(0xFF0A84FF)),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false
            ),
            visualTransformation = syntaxTransformation,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .let { m -> if (!wordWrap) m.horizontalScroll(hScroll) else m }
                .padding(horizontal = 10.dp)
        )
    }
}

private fun toggleLineComment(value: TextFieldValue, language: String): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(start, text.length)
    val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0 || start == 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
    val slice = text.substring(lineStart, lineEnd)
    val lang = language.lowercase()
    val updatedSlice = when (lang) {
        "html", "htm", "svg", "xml", "md", "markdown" -> {
            val trimmed = slice.trim()
            if (trimmed.startsWith("<!--") && trimmed.endsWith("-->")) {
                slice.replaceFirst("<!--", "").let {
                    val idx = it.lastIndexOf("-->")
                    if (idx >= 0) it.removeRange(idx, idx + 3) else it
                }.trim()
            } else {
                "<!-- $slice -->"
            }
        }
        "css" -> {
            val trimmed = slice.trim()
            if (trimmed.startsWith("/*") && trimmed.endsWith("*/")) {
                slice.replaceFirst("/*", "").let {
                    val idx = it.lastIndexOf("*/")
                    if (idx >= 0) it.removeRange(idx, idx + 2) else it
                }.trim()
            } else {
                "/* $slice */"
            }
        }
        else -> {
            val lines = slice.split('\n')
            val allCommented = lines.filter { it.isNotBlank() }.all { it.trimStart().startsWith("//") }
            lines.joinToString("\n") { line ->
                if (allCommented) {
                    val idx = line.indexOf("//")
                    if (idx >= 0) line.removeRange(idx, (idx + if (line.getOrNull(idx + 2) == ' ') 3 else 2).coerceAtMost(line.length))
                    else line
                } else {
                    if (line.isBlank()) line else "// $line"
                }
            }
        }
    }
    val newText = text.replaceRange(lineStart, lineEnd, updatedSlice)
    return TextFieldValue(newText, TextRange(lineStart, (lineStart + updatedSlice.length).coerceAtMost(newText.length)))
}

private fun applyNativeFind(
    value: TextFieldValue,
    query: String,
    replaceText: String,
    caseSensitive: Boolean,
    action: String
): TextFieldValue {
    val text = value.text
    val ignoreCase = !caseSensitive
    return when (action) {
        "replaceAll" -> {
            val updated = if (ignoreCase) {
                Regex(Regex.escape(query), RegexOption.IGNORE_CASE).replace(text, Regex.escapeReplacement(replaceText))
            } else {
                text.replace(query, replaceText)
            }
            TextFieldValue(updated, TextRange(0))
        }
        "replace" -> {
            val selStart = value.selection.min.coerceIn(0, text.length)
            val selEnd = value.selection.max.coerceIn(selStart, text.length)
            val selected = text.substring(selStart, selEnd)
            val replaced = if (selected.equals(query, ignoreCase = ignoreCase)) {
                val nt = text.replaceRange(selStart, selEnd, replaceText)
                TextFieldValue(nt, TextRange(selStart + replaceText.length))
            } else value
            val nextIdx = replaced.text.indexOf(query, replaced.selection.end.coerceAtMost(replaced.text.length), ignoreCase = ignoreCase)
                .takeIf { it >= 0 }
                ?: replaced.text.indexOf(query, 0, ignoreCase = ignoreCase)
            if (nextIdx >= 0) replaced.copy(selection = TextRange(nextIdx, nextIdx + query.length)) else replaced
        }
        "prev" -> {
            val before = (value.selection.min - 1).coerceAtLeast(0)
            val idx = text.lastIndexOf(query, before, ignoreCase = ignoreCase)
                .takeIf { it >= 0 }
                ?: text.lastIndexOf(query, text.length, ignoreCase = ignoreCase)
            if (idx >= 0) value.copy(selection = TextRange(idx, idx + query.length)) else value
        }
        else -> { // "next"
            val from = value.selection.max.coerceAtMost(text.length)
            val idx = text.indexOf(query, from, ignoreCase = ignoreCase)
                .takeIf { it >= 0 }
                ?: text.indexOf(query, 0, ignoreCase = ignoreCase)
            if (idx >= 0) value.copy(selection = TextRange(idx, idx + query.length)) else value
        }
    }
}

private fun parseMatchStatsJson(raw: String?): Pair<Int, Int> {
    if (raw.isNullOrBlank()) return 0 to 0
    return runCatching {
        val unquoted = JSONTokener(raw).nextValue() as? String ?: return 0 to 0
        val obj = JSONObject(unquoted)
        obj.optInt("current", 0) to obj.optInt("total", 0)
    }.getOrDefault(0 to 0)
}

private fun computeNativeMatchStats(
    value: TextFieldValue,
    query: String,
    caseSensitive: Boolean
): Pair<Int, Int> {
    if (query.isEmpty()) return 0 to 0
    val text = value.text
    val ignoreCase = !caseSensitive
    var total = 0
    var current = 0
    var idx = 0
    val selMin = value.selection.min.coerceIn(0, text.length)
    val selMax = value.selection.max.coerceIn(selMin, text.length)
    while (true) {
        val found = text.indexOf(query, idx, ignoreCase = ignoreCase)
        if (found < 0) break
        total++
        if (found == selMin && selMax == found + query.length) {
            current = total
        }
        idx = found + query.length.coerceAtLeast(1)
    }
    if (current == 0 && total > 0) {
        val after = text.indexOf(query, selMin, ignoreCase = ignoreCase)
        if (after >= 0) {
            var pos = 0
            var c = 0
            while (true) {
                val f = text.indexOf(query, pos, ignoreCase = ignoreCase)
                if (f < 0) break
                c++
                if (f == after) {
                    current = c
                    break
                }
                pos = f + query.length.coerceAtLeast(1)
            }
        }
    }
    return current to total
}

private class SimpleLightSyntaxTransformation(private val language: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.length > MAX_SYNTAX_HIGHLIGHT_CHARS) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val builder = AnnotatedString.Builder(raw)
        val tagColor = SpanStyle(color = Color(0xFF0284C7))
        val attrColor = SpanStyle(color = Color(0xFFB45309))
        val propColor = SpanStyle(color = Color(0xFF0E7490))
        val numberColor = SpanStyle(color = Color(0xFFC2410C))
        val hexColor = SpanStyle(color = Color(0xFFBE185D))
        val stringColor = SpanStyle(color = Color(0xFF15803D))
        val keywordColor = SpanStyle(color = Color(0xFF7C3AED))
        val commentColor = SpanStyle(color = Color(0xFF64748B))

        when (language.lowercase()) {
            "html", "htm", "svg", "xml" -> {
                Regex(""""[^"\n]*"|'[^'\n]*'""").findAll(raw).forEach {
                    builder.addStyle(stringColor, it.range.first, it.range.last + 1)
                }
                Regex("""</?[a-zA-Z!][a-zA-Z0-9-]*|>""").findAll(raw).forEach {
                    builder.addStyle(tagColor, it.range.first, it.range.last + 1)
                }
                Regex("""\b[a-zA-Z-:]+(?=\s*=)""").findAll(raw).forEach {
                    builder.addStyle(attrColor, it.range.first, it.range.last + 1)
                }
                Regex("""<!--[\s\S]*?-->""").findAll(raw).forEach {
                    builder.addStyle(commentColor, it.range.first, it.range.last + 1)
                }
            }
            "css" -> {
                Regex("""^[^{}\n]+(?=\s*\{)""", setOf(RegexOption.MULTILINE)).findAll(raw).forEach {
                    builder.addStyle(tagColor, it.range.first, it.range.last + 1)
                }
                Regex("""(?:^|[;{]\s*)([a-zA-Z-]+)(?=\s*:)""", setOf(RegexOption.MULTILINE)).findAll(raw).forEach { m ->
                    val grp = m.groups[1] ?: return@forEach
                    builder.addStyle(propColor, grp.range.first, grp.range.last + 1)
                }
                Regex("""#[0-9a-fA-F]{3,8}\b""").findAll(raw).forEach {
                    builder.addStyle(hexColor, it.range.first, it.range.last + 1)
                }
                Regex("""\b\d+(\.\d+)?(px|rem|em|%|vh|vw|s|ms|deg|fr)?\b""").findAll(raw).forEach {
                    builder.addStyle(numberColor, it.range.first, it.range.last + 1)
                }
                Regex(""""[^"\n]*"|'[^'\n]*'""").findAll(raw).forEach {
                    builder.addStyle(stringColor, it.range.first, it.range.last + 1)
                }
                Regex("""/\*[\s\S]*?\*/""").findAll(raw).forEach {
                    builder.addStyle(commentColor, it.range.first, it.range.last + 1)
                }
            }
            "json" -> {
                Regex(""""[^"\n]*"\s*(?=:)""").findAll(raw).forEach {
                    builder.addStyle(propColor, it.range.first, it.range.last + 1)
                }
                Regex(""":\s*("[^"\n]*")""").findAll(raw).forEach { m ->
                    val grp = m.groups[1] ?: return@forEach
                    builder.addStyle(stringColor, grp.range.first, grp.range.last + 1)
                }
                Regex("""\b-?\d+(\.\d+)?([eE][+-]?\d+)?\b""").findAll(raw).forEach {
                    builder.addStyle(numberColor, it.range.first, it.range.last + 1)
                }
                Regex("""\b(true|false|null)\b""").findAll(raw).forEach {
                    builder.addStyle(keywordColor, it.range.first, it.range.last + 1)
                }
            }
            else -> {
                Regex("""\b(function|const|let|var|return|if|else|for|while|do|switch|case|break|continue|try|catch|finally|throw|new|class|extends|import|export|from|default|true|false|null|undefined|async|await|this)\b""").findAll(raw).forEach {
                    builder.addStyle(keywordColor, it.range.first, it.range.last + 1)
                }
                Regex("""\b\d+(\.\d+)?\b""").findAll(raw).forEach {
                    builder.addStyle(numberColor, it.range.first, it.range.last + 1)
                }
                Regex(""""[^"\n]*"|'[^'\n]*'|`[^`]*`""").findAll(raw).forEach {
                    builder.addStyle(stringColor, it.range.first, it.range.last + 1)
                }
                Regex("""//[^\n]*|/\*[\s\S]*?\*/""").findAll(raw).forEach {
                    builder.addStyle(commentColor, it.range.first, it.range.last + 1)
                }
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
