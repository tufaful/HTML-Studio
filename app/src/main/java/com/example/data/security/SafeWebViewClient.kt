package com.example.data.security

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

/**
 * Serves the bundled CodeMirror 6 editor strictly from APK assets over a virtual HTTPS origin.
 * Keeps file:// access completely disabled.
 */
class EditorWebViewClient(
    private val context: Context,
    private val onReady: (() -> Unit)? = null,
    private val onError: ((String) -> Unit)? = null
) : WebViewClient() {

    companion object {
        const val EDITOR_HOST = "editor.htmlstudio.local"
        const val EDITOR_URL = "https://$EDITOR_HOST/index.html"
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val uri = request.url ?: return null
        if (!EDITOR_HOST.equals(uri.host, ignoreCase = true)) {
            return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        }
        val rawPath = uri.path?.trimStart('/').orEmpty().ifEmpty { "index.html" }
        val safePath = try {
            PathSecurity.normalizeRelativePath(rawPath)
        } catch (_: SecurityException) {
            return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        }
        return try {
            val stream = context.assets.open("editor/$safePath")
            val mime = PathSecurity.mimeTypeFor(safePath)
            val encoding = if (mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json") {
                "UTF-8"
            } else {
                null
            }
            val headers = mapOf(
                "Cache-Control" to "no-store",
                "Access-Control-Allow-Origin" to "https://$EDITOR_HOST"
            )
            WebResourceResponse(mime, encoding, 200, "OK", headers, stream)
        } catch (ex: Exception) {
            WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        return !EDITOR_HOST.equals(request.url?.host, ignoreCase = true)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: android.webkit.WebResourceError
    ) {
        super.onReceivedError(view, request, error)
        if (request.isForMainFrame) {
            onError?.invoke(error.description?.toString() ?: "WebView load error")
        }
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        onReady?.invoke()
    }
}

/**
 * Serves a user project's HTML, CSS, JS, images, and fonts securely over a virtual HTTPS origin.
 * Never grants unrestricted file:// access. Injects a minimal JS console & error listener into HTML responses.
 */
class PreviewWebViewClient(
    private val projectRootProvider: () -> File?,
    private val allowExternalCdnProvider: () -> Boolean,
    private val unsavedOverridesProvider: () -> Map<String, String>,
    private val onExternalBlocked: (String) -> Unit,
    private val onExternalCdnNotice: (String) -> Unit,
    private val onPageLoaded: () -> Unit
) : WebViewClient() {

    companion object {
        const val PREVIEW_HOST = "preview.htmlstudio.local"
        fun previewUrlFor(entryPath: String): String {
            val clean = entryPath.trimStart('/')
            return "https://$PREVIEW_HOST/$clean"
        }

        private val CONSOLE_SHIM = """
<script data-htmlstudio-shim="1">
(function(){
  if (window.__hsConsoleInstalled) return;
  window.__hsConsoleInstalled = true;
  function formatDomEl(el){
    var tag = el.tagName ? el.tagName.toLowerCase() : 'node';
    var id = el.id ? '#' + el.id : '';
    var cls = (el.className && typeof el.className === 'string')
      ? el.className.trim().split(/\s+/).filter(Boolean).slice(0, 3).map(function(c){ return '.' + c; }).join('')
      : '';
    return '<' + tag + id + cls + '>';
  }
  function formatVal(a){
    if (a === undefined) return 'undefined';
    if (a === null) return 'null';
    if (typeof a === 'bigint') return a.toString() + 'n';
    if (typeof a === 'function') return '[Function: ' + (a.name || 'anonymous') + ']';
    if (a instanceof Error) return a.name + ': ' + a.message;
    if (typeof HTMLElement !== 'undefined' && a instanceof HTMLElement) return formatDomEl(a);
    if (typeof a === 'object'){
      try {
        var seen = new WeakSet();
        return JSON.stringify(a, function(k, v){
          if (typeof v === 'bigint') return v.toString() + 'n';
          if (typeof HTMLElement !== 'undefined' && v instanceof HTMLElement) return formatDomEl(v);
          if (typeof v === 'function') return '[Function: ' + (v.name || 'anonymous') + ']';
          if (typeof v === 'object' && v !== null){
            if (seen.has(v)) return '[Circular]';
            seen.add(v);
          }
          return v;
        });
      } catch(_){ return String(a); }
    }
    return String(a);
  }
  function fmt(args){
    var out = [];
    for (var i = 0; i < args.length; i++){
      out.push(formatVal(args[i]));
    }
    return out.join(' ');
  }
  function send(level, msg, source, line){
    try {
      if (window.HtmlStudioConsoleBridge && window.HtmlStudioConsoleBridge.post) {
        window.HtmlStudioConsoleBridge.post(String(level), String(msg), String(source || ''), Number(line || 0));
      }
    } catch(_){}
  }
  ['log','info','warn','error','debug'].forEach(function(lvl){
    var orig = console[lvl] ? console[lvl].bind(console) : function(){};
    var mapped = (lvl === 'debug') ? 'info' : lvl;
    console[lvl] = function(){
      send(mapped, fmt(arguments), 'console', 0);
      try { orig.apply(console, arguments); } catch(_){}
    };
  });
  var origClear = console.clear ? console.clear.bind(console) : function(){};
  console.clear = function(){
    send('clear', '', 'console', 0);
    try { origClear(); } catch(_){}
  };
  window.addEventListener('error', function(e){
    if (e && e.target && e.target !== window && (e.target.src || e.target.href)) {
      send('error', 'Failed to load resource: ' + (e.target.src || e.target.href), 'resource', 0);
      return;
    }
    send('error', (e && e.message) ? e.message : 'Runtime error', (e && e.filename) ? e.filename : '', (e && e.lineno) ? e.lineno : 0);
  }, true);
  window.addEventListener('unhandledrejection', function(e){
    var reason = e && e.reason;
    var msg = reason instanceof Error ? (reason.name + ': ' + reason.message) : String(reason || 'Unhandled promise rejection');
    send('error', 'Unhandled Rejection: ' + msg, 'promise', 0);
  });
})();
</script>
""".trimIndent()
    }

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val uri: Uri = request.url ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host.orEmpty()

        // Allow data/blob URIs natively inside preview
        if (scheme == "data" || scheme == "blob") return null

        // Block file:// or content:// access inside user HTML
        if (scheme == "file" || scheme == "content") {
            return forbidden("Local file URIs are blocked for security.")
        }

        // External CDN requests
        if (!PREVIEW_HOST.equals(host, ignoreCase = true)) {
            return if (allowExternalCdnProvider()) {
                onExternalCdnNotice(host)
                null // Let WebView attempt network fetch
            } else {
                onExternalBlocked(uri.toString())
                WebResourceResponse(
                    "text/plain",
                    "UTF-8",
                    403,
                    "Offline Mode",
                    emptyMap(),
                    ByteArrayInputStream("External CDN blocked in offline-strict mode.".toByteArray())
                )
            }
        }

        val root = projectRootProvider() ?: return notFound("No active project")
        val rawPath = uri.path?.trimStart('/').orEmpty().ifEmpty { "index.html" }
        val normalizedInitial = try {
            PathSecurity.normalizeRelativePath(rawPath)
        } catch (_: SecurityException) {
            return forbidden("Invalid path")
        }

        val overrides = unsavedOverridesProvider()
        val dirIndexCandidate = "${normalizedInitial.trimEnd('/')}/index.html"
        val resolvedRelative = when {
            normalizedInitial in overrides -> normalizedInitial
            dirIndexCandidate in overrides -> dirIndexCandidate
            else -> {
                val direct = try {
                    PathSecurity.resolveSafeChild(root, normalizedInitial)
                } catch (_: SecurityException) {
                    return forbidden("Path traversal blocked")
                } catch (_: Exception) {
                    return notFound(normalizedInitial)
                }
                if (direct.exists() && direct.isFile) {
                    normalizedInitial
                } else {
                    val idxFile = runCatching { PathSecurity.resolveSafeChild(root, dirIndexCandidate) }.getOrNull()
                    if (idxFile != null && idxFile.exists() && idxFile.isFile) dirIndexCandidate else normalizedInitial
                }
            }
        }

        val mime = PathSecurity.mimeTypeFor(resolvedRelative)
        val overrideContent = overrides[resolvedRelative]

        val noStoreHeaders = mapOf("Cache-Control" to "no-store")
        if (overrideContent != null) {
            val payload = if (mime == "text/html") injectShim(overrideContent) else overrideContent
            return WebResourceResponse(
                mime,
                "UTF-8",
                200,
                "OK",
                noStoreHeaders,
                ByteArrayInputStream(payload.toByteArray(StandardCharsets.UTF_8))
            )
        }

        val file = try {
            PathSecurity.resolveSafeChild(root, resolvedRelative)
        } catch (_: SecurityException) {
            return forbidden("Path traversal blocked")
        } catch (_: Exception) {
            return notFound(resolvedRelative)
        }

        if (!file.exists() || !file.isFile) {
            return notFound(resolvedRelative)
        }

        return try {
            if (mime == "text/html") {
                val html = file.readText(StandardCharsets.UTF_8)
                val injected = injectShim(html)
                WebResourceResponse(
                    mime,
                    "UTF-8",
                    200,
                    "OK",
                    noStoreHeaders,
                    ByteArrayInputStream(injected.toByteArray(StandardCharsets.UTF_8))
                )
            } else {
                WebResourceResponse(
                    mime,
                    if (mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json") "UTF-8" else null,
                    200,
                    "OK",
                    noStoreHeaders,
                    FileInputStream(file)
                )
            }
        } catch (_: Exception) {
            notFound(resolvedRelative)
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return true
        val scheme = uri.scheme?.lowercase()
        // Never allow preview main frame to navigate off the virtual local origin,
        // keeping HtmlStudioConsoleBridge strictly isolated from external sites.
        if (PREVIEW_HOST.equals(uri.host, ignoreCase = true) && (scheme == "https" || scheme == "http")) {
            return false
        }
        if (request.isForMainFrame) {
            onExternalBlocked("Navigation blocked for security: $uri")
        }
        return true
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        onPageLoaded()
    }

    internal fun injectShim(html: String): String {
        val headEnd = findRealHeadOpenEnd(html)
        return if (headEnd != null) {
            html.substring(0, headEnd) + "\n" + CONSOLE_SHIM + "\n" + html.substring(headEnd)
        } else {
            CONSOLE_SHIM + "\n" + html
        }
    }

    private fun findRealHeadOpenEnd(html: String): Int? {
        var i = 0
        val n = html.length
        while (i < n) {
            if (html.startsWith("<!--", i)) {
                val end = html.indexOf("-->", i + 4)
                i = if (end >= 0) end + 3 else return null
                continue
            }
            if (html[i] == '<' && i + 5 < n && html.substring(i + 1, i + 5).equals("head", ignoreCase = true)) {
                val afterName = html[i + 5]
                if (afterName == '>' || afterName.isWhitespace() || afterName == '/') {
                    val gt = html.indexOf('>', i + 5)
                    return if (gt >= 0) gt + 1 else null
                }
            }
            i++
        }
        return null
    }

    private fun forbidden(msg: String) = WebResourceResponse(
        "text/plain",
        "UTF-8",
        403,
        "Forbidden",
        emptyMap(),
        ByteArrayInputStream(msg.toByteArray(StandardCharsets.UTF_8))
    )

    private fun notFound(path: String) = WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream("Not found: $path".toByteArray(StandardCharsets.UTF_8))
    )
}
