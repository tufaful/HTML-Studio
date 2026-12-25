package com.example.ui.editor

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ViewportPreset
import com.example.data.security.PreviewWebViewClient
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject
import java.io.File

/**
 * Minimal restricted JS bridge exposing ONLY console forwarding.
 * No file, network, database, or Android system APIs are exposed to user scripts.
 */
private class PreviewConsoleBridge(
    private val onMessage: (String, String, String, Int) -> Unit
) {
    @JavascriptInterface
    fun post(level: String, message: String, source: String, line: Int) {
        onMessage(level, message, source, line)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PreviewWebView(
    entryFile: String,
    reloadToken: Long,
    viewportPreset: ViewportPreset,
    customWidthDp: Int,
    customHeightDp: Int,
    allowExternalCdn: Boolean,
    projectRootProvider: () -> File?,
    unsavedOverridesProvider: () -> Map<String, String>,
    onConsoleMessage: (String, String, String, Int) -> Unit,
    onExternalCdnNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    replEvalRequests: SharedFlow<String>? = null
) {
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val lastLoadedKey = remember { mutableStateOf<Pair<Long, String>?>(null) }
    val recentShimErrors = remember { mutableListOf<Pair<String, Long>>() }
    val currentEntryFile = rememberUpdatedState(entryFile)
    val currentReloadToken = rememberUpdatedState(reloadToken)
    val currentAllowCdn = rememberUpdatedState(allowExternalCdn)
    val currentRoot = rememberUpdatedState(projectRootProvider)
    val currentOverrides = rememberUpdatedState(unsavedOverridesProvider)
    val currentOnConsole = rememberUpdatedState(onConsoleMessage)
    val currentOnCdnNotice = rememberUpdatedState(onExternalCdnNotice)

    LaunchedEffect(reloadToken, entryFile) {
        val wv = webViewRef.value ?: return@LaunchedEffect
        val key = reloadToken to entryFile
        if (lastLoadedKey.value == key) return@LaunchedEffect
        lastLoadedKey.value = key
        recentShimErrors.clear()
        wv.clearCache(false)
        wv.loadUrl(PreviewWebViewClient.previewUrlFor(entryFile))
    }

    LaunchedEffect(replEvalRequests) {
        val flow = replEvalRequests ?: return@LaunchedEffect
        flow.collect { code ->
            val wv = webViewRef.value
            if (wv == null) {
                currentOnConsole.value("warn", "Reload preview first to run JS commands.", "repl", 0)
                return@collect
            }
            val quotedCode = JSONObject.quote(code)
            val script = """
                (function() {
                  function __hsFormat(val) {
                    if (val === undefined) return "undefined";
                    if (val === null) return "null";
                    if (typeof val === "function") return "[Function: " + (val.name || "anonymous") + "]";
                    if (val instanceof Error) return val.name + ": " + val.message;
                    if (typeof val === "object") {
                      try {
                        var seen = new WeakSet();
                        return JSON.stringify(val, function(k, v) {
                          if (typeof v === "object" && v !== null) {
                            if (seen.has(v)) return "[Circular]";
                            seen.add(v);
                          }
                          if (typeof v === "bigint") return v.toString() + "n";
                          if (v instanceof HTMLElement) return "<" + v.tagName.toLowerCase() + (v.id ? "#" + v.id : "") + ">";
                          return v;
                        }, 2);
                      } catch (e) {
                        return String(val);
                      }
                    }
                    return String(val);
                  }
                  try {
                    var __res = (0, eval)($quotedCode);
                    if (__res && typeof __res.then === "function") {
                      __res.then(function(v) {
                        if (window.HtmlStudioConsoleBridge) window.HtmlStudioConsoleBridge.post("result", __hsFormat(v), "repl", 0);
                      }).catch(function(err) {
                        if (window.HtmlStudioConsoleBridge) window.HtmlStudioConsoleBridge.post("error", __hsFormat(err), "repl", 0);
                      });
                    } else {
                      if (window.HtmlStudioConsoleBridge) window.HtmlStudioConsoleBridge.post("result", __hsFormat(__res), "repl", 0);
                    }
                  } catch (err) {
                    if (window.HtmlStudioConsoleBridge) window.HtmlStudioConsoleBridge.post("error", __hsFormat(err), "repl", 0);
                  }
                })();
            """.trimIndent()
            wv.evaluateJavascript(script, null)
        }
    }

    val isConstrained = viewportPreset != ViewportPreset.FULL
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    val frameModifier = when (viewportPreset) {
        ViewportPreset.FULL -> Modifier.fillMaxSize()
        ViewportPreset.MOBILE -> Modifier
            .width(390.dp)
            .height(844.dp)
            .padding(8.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, ComposeColor(0xFFCBD5E1), RoundedCornerShape(22.dp))
        ViewportPreset.TABLET -> Modifier
            .width(768.dp)
            .height(1024.dp)
            .padding(8.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, ComposeColor(0xFFCBD5E1), RoundedCornerShape(18.dp))
        ViewportPreset.DESKTOP -> Modifier
            .width(1280.dp)
            .height(800.dp)
            .padding(8.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, ComposeColor(0xFFCBD5E1), RoundedCornerShape(14.dp))
        ViewportPreset.CUSTOM -> Modifier
            .width(customWidthDp.dp)
            .height(customHeightDp.dp)
            .padding(8.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, ComposeColor(0xFFCBD5E1), RoundedCornerShape(16.dp))
    }

    Box(
        contentAlignment = if (isConstrained) Alignment.TopStart else Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(ComposeColor(0xFFF1F5F9))
            .let { m ->
                if (isConstrained) {
                    m.horizontalScroll(hScroll).verticalScroll(vScroll)
                } else m
            }
    ) {
        AndroidView(
            modifier = frameModifier,
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.WHITE)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                    // Zero unrestricted file:// access
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    @Suppress("DEPRECATION")
                    settings.allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    settings.allowUniversalAccessFromFileURLs = false

                    addJavascriptInterface(
                        PreviewConsoleBridge { level, msg, src, line ->
                            post {
                                if (level == "error") {
                                    val now = SystemClock.uptimeMillis()
                                    recentShimErrors.removeAll { now - it.second > 300L }
                                    recentShimErrors.add(msg.trim() to now)
                                }
                                currentOnConsole.value(level, msg, src, line)
                            }
                        },
                        "HtmlStudioConsoleBridge"
                    )

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(cm: ConsoleMessage): Boolean {
                            val lvl = when (cm.messageLevel()) {
                                ConsoleMessage.MessageLevel.ERROR -> "error"
                                ConsoleMessage.MessageLevel.WARNING -> "warn"
                                ConsoleMessage.MessageLevel.TIP,
                                ConsoleMessage.MessageLevel.DEBUG -> "info"
                                else -> "log"
                            }
                            post {
                                if (lvl == "error") {
                                    val now = SystemClock.uptimeMillis()
                                    recentShimErrors.removeAll { now - it.second > 300L }
                                    val normalizedRaw = cm.message().trim().removePrefix("Uncaught ").trim()
                                    val isDuplicate = recentShimErrors.any { (shimMsg, _) ->
                                        val normalizedShim = shimMsg.removePrefix("Uncaught ").trim()
                                        normalizedShim.isNotEmpty() && (
                                            normalizedRaw.equals(normalizedShim, ignoreCase = true) ||
                                                normalizedRaw.endsWith(normalizedShim, ignoreCase = true) ||
                                                (normalizedShim.length >= 6 && normalizedRaw.contains(normalizedShim, ignoreCase = true))
                                            )
                                    }
                                    if (!isDuplicate) {
                                        currentOnConsole.value(lvl, cm.message(), cm.sourceId().orEmpty(), cm.lineNumber())
                                    }
                                }
                            }
                            return true
                        }
                    }

                    webViewClient = PreviewWebViewClient(
                        projectRootProvider = { currentRoot.value() },
                        allowExternalCdnProvider = { currentAllowCdn.value },
                        unsavedOverridesProvider = { currentOverrides.value() },
                        onExternalBlocked = { url ->
                            post {
                                currentOnConsole.value("warn", "Blocked external resource (Offline Mode): $url", "network", 0)
                            }
                        },
                        onExternalCdnNotice = { host ->
                            post { currentOnCdnNotice.value(host) }
                        },
                        onPageLoaded = {}
                    )

                    val initialEntry = currentEntryFile.value
                    lastLoadedKey.value = currentReloadToken.value to initialEntry
                    loadUrl(PreviewWebViewClient.previewUrlFor(initialEntry))
                    webViewRef.value = this
                }
            },
            update = { wv ->
                webViewRef.value = wv
                wv.visibility = if (isVisible) View.VISIBLE else View.GONE
                wv.importantForAccessibility = if (isVisible) {
                    View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                } else {
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                }
                wv.isFocusable = isVisible
                wv.isFocusableInTouchMode = isVisible
                if (!isVisible) wv.clearFocus()
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef.value?.destroy()
            webViewRef.value = null
        }
    }
}
