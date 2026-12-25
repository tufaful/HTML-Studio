package com.example.data.repo

/**
 * Pure Kotlin offline stateful code formatter for HTML, CSS, JavaScript, and JSON.
 * Preserves raw content inside <script>, <style>, <pre>, <textarea>, comments, strings,
 * template literals, and JavaScript regex literals.
 */
object CodeFormatter {

    fun format(content: String, language: String, tabSize: Int = 2, useTabs: Boolean = false): String {
        val indentStr = if (useTabs) "\t" else " ".repeat(tabSize.coerceIn(2, 8))
        return when (language.lowercase()) {
            "html", "htm", "svg", "xml" -> formatHtml(content, indentStr)
            "css", "scss" -> formatBraceLanguage(content, indentStr, isCss = true)
            "js", "javascript", "mjs", "cjs", "jsx", "ts" -> formatBraceLanguage(content, indentStr, isCss = false)
            "json" -> formatJson(content, indentStr)
            else -> content
        }
    }

    private val VOID_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr", "!doctype"
    )

    private val RAW_TAGS = setOf("script", "style", "pre", "textarea")
    private val VERBATIM_INDENT_TAGS = setOf("pre", "textarea")

    private sealed class HtmlToken {
        data class Comment(val raw: String) : HtmlToken()
        data class Decl(val raw: String) : HtmlToken()
        data class RawElement(val tagName: String, val openTag: String, val inner: String, val closeTag: String) : HtmlToken()
        data class OpenTag(val tagName: String, val raw: String, val selfClosing: Boolean) : HtmlToken()
        data class CloseTag(val tagName: String, val raw: String) : HtmlToken()
        data class Text(val raw: String) : HtmlToken()
    }

    private fun formatHtml(raw: String, indentStr: String): String {
        val src = raw.replace("\r\n", "\n").replace("\r", "\n")
        if (src.isBlank()) return ""

        val tokens = tokenizeHtml(src)
        val out = StringBuilder()
        var depth = 0

        fun emitLine(padDepth: Int, line: String) {
            out.append(indentStr.repeat(padDepth.coerceAtLeast(0))).append(line).append('\n')
        }

        var idx = 0
        while (idx < tokens.size) {
            val tok = tokens[idx]
            when (tok) {
                is HtmlToken.Comment -> {
                    val trimmed = tok.raw.trim()
                    if (trimmed.contains('\n')) {
                        val commentLines = trimmed.lines()
                        commentLines.forEachIndexed { cIdx, cl ->
                            if (cIdx == 0) emitLine(depth, cl.trimEnd())
                            else emitLine(depth, cl.trim())
                        }
                    } else {
                        emitLine(depth, trimmed)
                    }
                    idx++
                }
                is HtmlToken.Decl -> {
                    emitLine(depth, tok.raw.trim())
                    idx++
                }
                is HtmlToken.RawElement -> {
                    val hasNewline = tok.inner.contains('\n')
                    val isVerbatim = tok.tagName in VERBATIM_INDENT_TAGS
                    if (!hasNewline || isVerbatim) {
                        // Preserve <pre>/<textarea> whitespace and single-line <script>/<style> verbatim
                        emitLine(depth, tok.openTag + tok.inner + tok.closeTag)
                    } else {
                        emitLine(depth, tok.openTag)
                        val bodyTrimmed = tok.inner.trim('\n')
                        if (bodyTrimmed.isNotEmpty()) {
                            out.append(bodyTrimmed).append('\n')
                        }
                        emitLine(depth, tok.closeTag)
                    }
                    idx++
                }
                is HtmlToken.OpenTag -> {
                    val next1 = tokens.getOrNull(idx + 1)
                    val next2 = tokens.getOrNull(idx + 2)
                    if (!tok.selfClosing && tok.tagName !in VOID_TAGS &&
                        next1 is HtmlToken.Text && !next1.raw.contains('\n') &&
                        next2 is HtmlToken.CloseTag && next2.tagName == tok.tagName
                    ) {
                        emitLine(depth, "${tok.raw.trim()}${next1.raw.trim()}${next2.raw.trim()}")
                        idx += 3
                    } else if (!tok.selfClosing && tok.tagName !in VOID_TAGS &&
                        next1 is HtmlToken.CloseTag && next1.tagName == tok.tagName
                    ) {
                        emitLine(depth, "${tok.raw.trim()}${next1.raw.trim()}")
                        idx += 2
                    } else {
                        emitLine(depth, tok.raw.trim())
                        if (!tok.selfClosing && tok.tagName !in VOID_TAGS) {
                            depth++
                        }
                        idx++
                    }
                }
                is HtmlToken.CloseTag -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    emitLine(depth, tok.raw.trim())
                    idx++
                }
                is HtmlToken.Text -> {
                    val trimmed = tok.raw.trim()
                    if (trimmed.isNotEmpty()) {
                        trimmed.lines().forEach { tLine ->
                            val clean = tLine.trim()
                            if (clean.isNotEmpty()) emitLine(depth, clean)
                        }
                    }
                    idx++
                }
            }
        }
        return out.toString().trimEnd() + "\n"
    }

    private fun tokenizeHtml(src: String): List<HtmlToken> {
        val tokens = mutableListOf<HtmlToken>()
        var i = 0
        val n = src.length

        while (i < n) {
            if (src[i] == '<') {
                // HTML comment
                if (src.startsWith("<!--", i)) {
                    val end = src.indexOf("-->", i + 4)
                    val sliceEnd = if (end >= 0) end + 3 else n
                    tokens.add(HtmlToken.Comment(src.substring(i, sliceEnd)))
                    i = sliceEnd
                    continue
                }
                // DOCTYPE / XML declaration / CDATA
                if (src.startsWith("<!", i) || src.startsWith("<?", i)) {
                    val end = findTagEnd(src, i + 2)
                    val sliceEnd = if (end >= 0) end + 1 else n
                    tokens.add(HtmlToken.Decl(src.substring(i, sliceEnd)))
                    i = sliceEnd
                    continue
                }
                // Closing tag
                if (i + 1 < n && src[i + 1] == '/') {
                    val end = findTagEnd(src, i + 2)
                    if (end >= 0) {
                        val rawTag = src.substring(i, end + 1)
                        val name = rawTag.substring(2, rawTag.length - 1).trim().takeWhile { it.isLetterOrDigit() || it == '-' || it == ':' }.lowercase()
                        if (name.isNotEmpty()) {
                            tokens.add(HtmlToken.CloseTag(name, rawTag))
                            i = end + 1
                            continue
                        }
                    }
                }
                // Opening or self-closing tag
                if (i + 1 < n && src[i + 1].isLetter()) {
                    val end = findTagEnd(src, i + 1)
                    if (end >= 0) {
                        val rawTag = src.substring(i, end + 1)
                        val name = rawTag.substring(1).takeWhile { it.isLetterOrDigit() || it == '-' || it == ':' }.lowercase()
                        val selfClosing = rawTag.trimEnd().endsWith("/>")
                        if (!selfClosing && name in RAW_TAGS) {
                            val closePattern = Regex("""</\s*${Regex.escape(name)}\s*>""", RegexOption.IGNORE_CASE)
                            val closeMatch = closePattern.find(src, end + 1)
                            if (closeMatch != null) {
                                val inner = src.substring(end + 1, closeMatch.range.first)
                                tokens.add(HtmlToken.RawElement(name, rawTag, inner, closeMatch.value))
                                i = closeMatch.range.last + 1
                                continue
                            }
                        }
                        tokens.add(HtmlToken.OpenTag(name, rawTag, selfClosing))
                        i = end + 1
                        continue
                    }
                }
            }
            val nextLt = src.indexOf('<', i + 1)
            val end = if (nextLt >= 0) nextLt else n
            tokens.add(HtmlToken.Text(src.substring(i, end)))
            i = end
        }
        return tokens
    }

    private fun findTagEnd(src: String, start: Int): Int {
        var i = start
        var quote: Char? = null
        while (i < src.length) {
            val c = src[i]
            if (quote != null) {
                if (c == quote) quote = null
            } else {
                if (c == '"' || c == '\'') quote = c
                else if (c == '>') return i
            }
            i++
        }
        return -1
    }

    private fun formatBraceLanguage(raw: String, indentStr: String, isCss: Boolean): String {
        val lines = raw.replace("\r\n", "\n").replace("\r", "\n").lines()
        val sb = StringBuilder()
        var depth = 0
        var inBlockComment = false
        var inSingle = false
        var inDouble = false
        var inTemplate = false

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                sb.append('\n')
                continue
            }

            val wasInsideLiteralOrComment = inBlockComment || inSingle || inDouble || inTemplate
            val leadingCloses = if (wasInsideLiteralOrComment) 0 else {
                trimmed.takeWhile { it == '}' || it == ']' || it == ')' }.length
            }
            if (leadingCloses > 0) {
                depth = (depth - leadingCloses).coerceAtLeast(0)
            }

            // Preserve multi-line template/string continuations without shifting their content
            if (inTemplate || inSingle || inDouble) {
                sb.append(rawLine).append('\n')
            } else {
                sb.append(indentStr.repeat(depth)).append(trimmed).append('\n')
            }

            var delta = 0
            var inLineComment = false
            var inRegex = false
            var inRegexClass = false
            var escaped = false
            var prevSig = '\n'
            val wordBuf = StringBuilder()
            var lastWord = ""
            var i = 0

            while (i < trimmed.length) {
                val c = trimmed[i]
                val next = trimmed.getOrNull(i + 1)

                if (inLineComment) break

                if (inBlockComment) {
                    if (c == '*' && next == '/') {
                        inBlockComment = false
                        i += 2
                        continue
                    }
                    i++
                    continue
                }

                if (inRegex) {
                    if (escaped) {
                        escaped = false
                    } else if (c == '\\') {
                        escaped = true
                    } else if (c == '[') {
                        inRegexClass = true
                    } else if (c == ']') {
                        inRegexClass = false
                    } else if (c == '/' && !inRegexClass) {
                        inRegex = false
                        prevSig = '/'
                    }
                    i++
                    continue
                }

                if (inSingle || inDouble || inTemplate) {
                    if (escaped) {
                        escaped = false
                    } else if (c == '\\') {
                        escaped = true
                    } else if (inSingle && c == '\'') {
                        inSingle = false
                        prevSig = '\''
                    } else if (inDouble && c == '"') {
                        inDouble = false
                        prevSig = '"'
                    } else if (inTemplate && c == '`') {
                        inTemplate = false
                        prevSig = '`'
                    }
                    i++
                    continue
                }

                // Normal code state
                if (c == '/' && next == '*') {
                    inBlockComment = true
                    i += 2
                    continue
                }
                if (!isCss && c == '/' && next == '/') {
                    inLineComment = true
                    break
                }
                if (!isCss && c == '/' && canStartRegex(prevSig, lastWord)) {
                    inRegex = true
                    inRegexClass = false
                    i++
                    continue
                }

                when {
                    c == '\'' -> { inSingle = true; lastWord = ""; wordBuf.clear() }
                    c == '"' -> { inDouble = true; lastWord = ""; wordBuf.clear() }
                    !isCss && c == '`' -> { inTemplate = true; lastWord = ""; wordBuf.clear() }
                    c == '{' -> { delta++; prevSig = '{'; lastWord = ""; wordBuf.clear() }
                    c == '}' -> { delta--; prevSig = '}'; lastWord = ""; wordBuf.clear() }
                    c.isLetterOrDigit() || c == '_' || c == '$' -> {
                        wordBuf.append(c)
                        prevSig = c
                    }
                    c.isWhitespace() -> {
                        if (wordBuf.isNotEmpty()) {
                            lastWord = wordBuf.toString()
                            wordBuf.clear()
                        }
                    }
                    else -> {
                        if (wordBuf.isNotEmpty()) {
                            lastWord = wordBuf.toString()
                            wordBuf.clear()
                        }
                        prevSig = c
                    }
                }
                i++
            }

            // Single/double quotes don't span lines in CSS/JS
            inSingle = false
            inDouble = false

            val effective = delta + leadingCloses
            if (effective > 0) depth += effective
            else if (effective < 0) depth = (depth + effective).coerceAtLeast(0)
        }
        return sb.toString().trimEnd() + "\n"
    }

    private fun canStartRegex(prevSig: Char, lastWord: String): Boolean {
        if (lastWord in REGEX_PREFIX_KEYWORDS) return true
        return prevSig in setOf('\n', '(', '[', '{', ',', ';', ':', '=', '!', '&', '|', '?', '+', '-', '*', '%', '^', '~', '<', '>')
    }

    private val REGEX_PREFIX_KEYWORDS = setOf(
        "return", "throw", "case", "typeof", "void", "delete", "in", "of", "new", "yield", "await", "instanceof", "else", "do"
    )

    private fun formatJson(raw: String, indentStr: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        // Refuse to mangle syntactically invalid JSON
        if (ProjectValidator.validateJson("input.json", text).isNotEmpty()) {
            return raw
        }
        val sb = StringBuilder()
        var depth = 0
        var inString = false
        var escaped = false
        var i = 0
        val n = text.length

        while (i < n) {
            val c = text[i]
            if (escaped) {
                sb.append(c)
                escaped = false
                i++
                continue
            }
            if (c == '\\' && inString) {
                sb.append(c)
                escaped = true
                i++
                continue
            }
            if (c == '"') {
                inString = !inString
                sb.append(c)
                i++
                continue
            }
            if (inString) {
                sb.append(c)
                i++
                continue
            }
            when (c) {
                '{', '[' -> {
                    val closing = if (c == '{') '}' else ']'
                    var j = i + 1
                    while (j < n && text[j].isWhitespace()) j++
                    if (j < n && text[j] == closing) {
                        sb.append(c).append(closing)
                        i = j + 1
                        continue
                    }
                    sb.append(c)
                    depth++
                    sb.append('\n').append(indentStr.repeat(depth))
                }
                '}', ']' -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    sb.append('\n').append(indentStr.repeat(depth)).append(c)
                }
                ',' -> sb.append(",\n").append(indentStr.repeat(depth))
                ':' -> sb.append(": ")
                ' ', '\t', '\n', '\r' -> Unit
                else -> sb.append(c)
            }
            i++
        }
        return sb.toString().trimEnd() + "\n"
    }
}
