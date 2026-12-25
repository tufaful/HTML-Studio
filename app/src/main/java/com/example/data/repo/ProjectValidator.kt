package com.example.data.repo

import com.example.data.model.DiagnosticCategory
import com.example.data.model.DiagnosticItem
import com.example.data.model.DiagnosticSeverity

/**
 * Offline syntax, accessibility, and broken relative asset validator.
 * Uses comment/string/regex-aware scanning to prevent false positives and catches
 * common JS syntax mistakes alongside pure-Kotlin JSON validation.
 */
object ProjectValidator {

    private val VOID_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    private val RELATIVE_ATTR_REGEX = Regex(
        """\b(?:src|href)\s*=\s*["']([^"'#?]+)(?:[?#][^"']*)?["']""",
        RegexOption.IGNORE_CASE
    )

    private val REGEX_PREFIX_KEYWORDS = setOf(
        "return", "throw", "case", "typeof", "void", "delete", "in", "of", "new", "yield", "await", "instanceof", "else", "do"
    )

    fun validateProject(
        files: Map<String, String>,
        allExistingPaths: Set<String>
    ): List<DiagnosticItem> {
        val normalizedSet = allExistingPaths.map { it.replace('\\', '/').trimStart('/') }.toSet()
        val results = mutableListOf<DiagnosticItem>()
        files.forEach { (path, content) ->
            when (path.substringAfterLast('.', "").lowercase()) {
                "html", "htm" -> results.addAll(validateHtml(path, content, normalizedSet))
                "css", "scss" -> results.addAll(validateCss(path, content))
                "js", "mjs", "cjs", "jsx" -> results.addAll(validateJs(path, content))
                "json" -> results.addAll(validateJson(path, content))
            }
        }
        return results.sortedWith(compareBy({ it.severity.ordinal }, { it.filePath }, { it.line }))
    }

    fun validateHtml(
        filePath: String,
        content: String,
        existingPaths: Set<String>
    ): List<DiagnosticItem> {
        val items = mutableListOf<DiagnosticItem>()
        val sanitized = stripCommentsAndRawBlocks(content)
        val lowerSanitized = sanitized.lowercase()
        val lines = content.lines()
        val sanitizedLines = sanitized.lines()

        if (content.isNotBlank() && !content.lowercase().contains("<!doctype html")) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = 1,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Missing <!DOCTYPE html> declaration (recommended for standards mode)."
                )
            )
        }
        if (lowerSanitized.contains("<html") && !Regex("""<html[^>]*\blang\s*=""", RegexOption.IGNORE_CASE).containsMatchIn(sanitized)) {
            val lineIdx = sanitizedLines.indexOfFirst { it.lowercase().contains("<html") }.coerceAtLeast(0) + 1
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = lineIdx,
                    severity = DiagnosticSeverity.INFO,
                    category = DiagnosticCategory.ACCESSIBILITY,
                    message = "Add lang=\"en\" (or appropriate language) to <html> for screen readers."
                )
            )
        }
        if (lowerSanitized.contains("<head") && !lowerSanitized.contains("<title")) {
            val lineIdx = sanitizedLines.indexOfFirst { it.lowercase().contains("<head") }.coerceAtLeast(0) + 1
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = lineIdx,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.ACCESSIBILITY,
                    message = "Document is missing a <title> element inside <head>."
                )
            )
        }
        if (lowerSanitized.contains("<head") && !lowerSanitized.contains("name=\"viewport\"") && !lowerSanitized.contains("name='viewport'")) {
            val lineIdx = lines.indexOfFirst { it.lowercase().contains("<head") }.coerceAtLeast(0) + 1
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = lineIdx,
                    severity = DiagnosticSeverity.INFO,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Consider adding a responsive viewport <meta name=\"viewport\" ...> tag."
                )
            )
        }

        // Tag balance stack (outside comments, script, and style)
        val tagRegex = Regex("""<(/?)([a-zA-Z][a-zA-Z0-9-]*)\b([^>]*)>""")
        val stack = ArrayDeque<Pair<String, Int>>()
        for (match in tagRegex.findAll(sanitized)) {
            val isClosing = match.groupValues[1] == "/"
            val tagName = match.groupValues[2].lowercase()
            val attrs = match.groupValues[3]
            val lineNum = countLineNumber(content, match.range.first)

            if (tagName in VOID_TAGS || attrs.trimEnd().endsWith("/")) {
                continue
            }
            if (!isClosing) {
                stack.addLast(tagName to lineNum)
            } else {
                val idx = stack.indexOfLast { it.first == tagName }
                if (idx == -1) {
                    items.add(
                        DiagnosticItem(
                            filePath = filePath,
                            line = lineNum,
                            severity = DiagnosticSeverity.ERROR,
                            category = DiagnosticCategory.SYNTAX,
                            message = "Unexpected closing tag </$tagName>."
                        )
                    )
                } else {
                    while (stack.size > idx + 1) {
                        val unclosed = stack.removeLast()
                        items.add(
                            DiagnosticItem(
                                filePath = filePath,
                                line = unclosed.second,
                                severity = DiagnosticSeverity.WARNING,
                                category = DiagnosticCategory.SYNTAX,
                                message = "Unclosed <${unclosed.first}> before </$tagName>."
                            )
                        )
                    }
                    stack.removeLast()
                }
            }
        }
        while (stack.isNotEmpty()) {
            val unclosed = stack.removeLast()
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = unclosed.second,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Tag <${unclosed.first}> appears unclosed."
                )
            )
        }

        // Accessibility: <img> without alt (scanned on sanitized HTML to skip comments & JS strings)
        val imgRegex = Regex("""<img\b([^>]*)>""", RegexOption.IGNORE_CASE)
        for (match in imgRegex.findAll(sanitized)) {
            val attrs = match.groupValues[1]
            if (!Regex("""\balt\s*=""", RegexOption.IGNORE_CASE).containsMatchIn(attrs)) {
                items.add(
                    DiagnosticItem(
                        filePath = filePath,
                        line = countLineNumber(content, match.range.first),
                        severity = DiagnosticSeverity.WARNING,
                        category = DiagnosticCategory.ACCESSIBILITY,
                        message = "<img> element is missing an alt attribute."
                    )
                )
            }
        }

        // Accessibility: empty <button> without aria-label
        val emptyBtnRegex = Regex("""<button\b([^>]*)>\s*</button>""", RegexOption.IGNORE_CASE)
        for (match in emptyBtnRegex.findAll(sanitized)) {
            val attrs = match.groupValues[1]
            if (!attrs.contains("aria-label", ignoreCase = true)) {
                items.add(
                    DiagnosticItem(
                        filePath = filePath,
                        line = countLineNumber(content, match.range.first),
                        severity = DiagnosticSeverity.INFO,
                        category = DiagnosticCategory.ACCESSIBILITY,
                        message = "Empty <button> should have visible text or aria-label."
                    )
                )
            }
        }

        // Missing local asset & broken relative path detection (ignores comments, <script>, <style>)
        val baseDir = filePath.replace('\\', '/').substringBeforeLast('/', "")
        val normalizedExisting = existingPaths.map { it.replace('\\', '/').trimStart('/') }.toSet()
        for (match in RELATIVE_ATTR_REGEX.findAll(sanitized)) {
            val target = match.groupValues[1].trim()
            if (target.isEmpty() ||
                target.startsWith("http://", true) ||
                target.startsWith("https://", true) ||
                target.startsWith("data:", true) ||
                target.startsWith("mailto:", true) ||
                target.startsWith("tel:", true) ||
                target.startsWith("javascript:", true) ||
                target.startsWith("blob:", true) ||
                target.startsWith("//")
            ) {
                continue
            }
            val resolved = resolveRelative(baseDir, target)
            val resolvedAsDirIndex = if (resolved.isEmpty()) "index.html" else "${resolved.trimEnd('/')}/index.html"
            if (resolved !in normalizedExisting && resolvedAsDirIndex !in normalizedExisting) {
                items.add(
                    DiagnosticItem(
                        filePath = filePath,
                        line = countLineNumber(content, match.range.first),
                        severity = DiagnosticSeverity.ERROR,
                        category = DiagnosticCategory.ASSETS,
                        message = "Missing local asset or broken relative path: \"$target\""
                    )
                )
            }
        }

        return items
    }

    fun validateCss(filePath: String, content: String): List<DiagnosticItem> {
        val items = mutableListOf<DiagnosticItem>()
        var braces = 0
        var lastOpenLine = 1
        var inComment = false
        var quote: Char? = null
        var escaped = false
        var line = 1
        var i = 0
        while (i < content.length) {
            val c = content[i]
            val next = content.getOrNull(i + 1)
            if (c == '\n') line++

            if (inComment) {
                if (c == '*' && next == '/') {
                    inComment = false
                    i += 2
                    continue
                }
                i++
                continue
            }
            if (quote != null) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == quote) {
                    quote = null
                }
                i++
                continue
            }

            if (c == '/' && next == '*') {
                inComment = true
                i += 2
                continue
            } else if (c == '"' || c == '\'') {
                quote = c
            } else if (c == '{') {
                braces++
                lastOpenLine = line
            } else if (c == '}') {
                braces--
                if (braces < 0) {
                    items.add(
                        DiagnosticItem(
                            filePath = filePath,
                            line = line,
                            severity = DiagnosticSeverity.ERROR,
                            category = DiagnosticCategory.SYNTAX,
                            message = "Unmatched closing brace '}' in CSS."
                        )
                    )
                    braces = 0
                }
            }
            i++
        }
        if (quote != null) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = line,
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Unterminated string literal in CSS."
                )
            )
        }
        if (braces > 0) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = lastOpenLine,
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Missing $braces closing brace(s) '}' in CSS."
                )
            )
        }
        if (inComment) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = line,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Unclosed CSS comment '/*'."
                )
            )
        }
        return items
    }

    fun validateJs(filePath: String, content: String): List<DiagnosticItem> {
        val items = mutableListOf<DiagnosticItem>()
        val stack = ArrayDeque<Pair<Char, Int>>()
        var inSingle = false
        var inDouble = false
        var inTemplate = false
        var inLineComment = false
        var inBlockComment = false
        var inRegex = false
        var inRegexClass = false
        var escaped = false
        var prevSig = '\n'
        val wordBuf = StringBuilder()
        var lastWord = ""
        val codeOnly = StringBuilder(content.length)

        var line = 1
        var i = 0
        while (i < content.length) {
            val c = content[i]
            val next = content.getOrNull(i + 1)
            if (c == '\n') {
                line++
                inLineComment = false
                if (inRegex) {
                    inRegex = false
                    inRegexClass = false
                }
                if (wordBuf.isNotEmpty()) {
                    lastWord = wordBuf.toString()
                    wordBuf.clear()
                }
                if (prevSig != '\n') prevSig = '\n'
                codeOnly.append('\n')
                i++
                continue
            }
            if (inLineComment) {
                codeOnly.append(' ')
                i++
                continue
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false
                    codeOnly.append("  ")
                    i += 2
                    continue
                }
                codeOnly.append(' ')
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
                codeOnly.append(' ')
                i++
                continue
            }
            if (inSingle || inDouble || inTemplate) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if ((inSingle && c == '\'') || (inDouble && c == '"') || (inTemplate && c == '`')) {
                    inSingle = false
                    inDouble = false
                    inTemplate = false
                    prevSig = c
                }
                codeOnly.append(' ')
                i++
                continue
            }

            if (c == '/' && next == '/') {
                inLineComment = true
                codeOnly.append("  ")
                i += 2
                continue
            } else if (c == '/' && next == '*') {
                inBlockComment = true
                codeOnly.append("  ")
                i += 2
                continue
            } else if (c == '/' && canStartRegex(prevSig, lastWord)) {
                inRegex = true
                inRegexClass = false
                codeOnly.append('_')
                i++
                continue
            } else if (c == '\'') {
                inSingle = true
                lastWord = ""; wordBuf.clear()
                codeOnly.append('_')
            } else if (c == '"') {
                inDouble = true
                lastWord = ""; wordBuf.clear()
                codeOnly.append('_')
            } else if (c == '`') {
                inTemplate = true
                lastWord = ""; wordBuf.clear()
                codeOnly.append('_')
            } else {
                codeOnly.append(c)
                if (c in listOf('{', '(', '[')) {
                    stack.addLast(c to line)
                    lastWord = ""; wordBuf.clear()
                    prevSig = c
                } else if (c in listOf('}', ')', ']')) {
                    val expected = when (c) {
                        '}' -> '{'
                        ')' -> '('
                        else -> '['
                    }
                    if (stack.isEmpty() || stack.last().first != expected) {
                        items.add(
                            DiagnosticItem(
                                filePath = filePath,
                                line = line,
                                severity = DiagnosticSeverity.ERROR,
                                category = DiagnosticCategory.SYNTAX,
                                message = "Unexpected '$c' — mismatched delimiter in JavaScript."
                            )
                        )
                    } else {
                        stack.removeLast()
                    }
                    lastWord = ""; wordBuf.clear()
                    prevSig = c
                } else if (c.isLetterOrDigit() || c == '_' || c == '$') {
                    wordBuf.append(c)
                    prevSig = c
                } else if (c.isWhitespace()) {
                    if (wordBuf.isNotEmpty()) {
                        lastWord = wordBuf.toString()
                        wordBuf.clear()
                    }
                } else {
                    if (wordBuf.isNotEmpty()) {
                        lastWord = wordBuf.toString()
                        wordBuf.clear()
                    }
                    prevSig = c
                }
            }
            i++
        }

        if (inSingle || inDouble || inTemplate) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = line,
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Unterminated string literal in JavaScript."
                )
            )
        }
        if (inBlockComment) {
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = line,
                    severity = DiagnosticSeverity.WARNING,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Unclosed block comment '/*' in JavaScript."
                )
            )
        }
        if (stack.isNotEmpty()) {
            val open = stack.last()
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = open.second,
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Unclosed '${open.first}' starting at line ${open.second}."
                )
            )
        }

        // Lightweight JS syntax error heuristics on stripped code (no comments/strings/regexes)
        val stripped = codeOnly.toString()
        Regex("""\b(const|let|var)\s*=""").findAll(stripped).forEach { m ->
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = countLineNumber(stripped, m.range.first),
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Missing variable name after '${m.groupValues[1]}'."
                )
            )
        }
        Regex("""\b(const|let|var)\s+[A-Za-z_$][A-Za-z0-9_$]*\s*=\s*;""").findAll(stripped).forEach { m ->
            items.add(
                DiagnosticItem(
                    filePath = filePath,
                    line = countLineNumber(stripped, m.range.first),
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Missing initializer expression after '='."
                )
            )
        }
        return items
    }

    private fun canStartRegex(prevSig: Char, lastWord: String): Boolean {
        if (lastWord in REGEX_PREFIX_KEYWORDS) return true
        return prevSig in setOf('\n', '(', '[', '{', ',', ';', ':', '=', '!', '&', '|', '?', '+', '-', '*', '%', '^', '~', '<', '>')
    }

    fun validateJson(filePath: String, content: String): List<DiagnosticItem> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parser = SimpleJsonValidator(content)
        val error = parser.validate()
        return if (error == null) {
            emptyList()
        } else {
            listOf(
                DiagnosticItem(
                    filePath = filePath,
                    line = error.first,
                    severity = DiagnosticSeverity.ERROR,
                    category = DiagnosticCategory.SYNTAX,
                    message = "Invalid JSON: ${error.second}"
                )
            )
        }
    }

    private class SimpleJsonValidator(private val src: String) {
        private var pos = 0
        private var line = 1

        fun validate(): Pair<Int, String>? {
            skipWs()
            if (pos >= src.length) return null
            val err = parseValue()
            if (err != null) return err
            skipWs()
            return if (pos < src.length) line to "Unexpected trailing character '${src[pos]}'." else null
        }

        private fun skipWs() {
            while (pos < src.length) {
                when (src[pos]) {
                    ' ', '\t', '\r' -> pos++
                    '\n' -> { pos++; line++ }
                    else -> return
                }
            }
        }

        private fun parseValue(): Pair<Int, String>? {
            skipWs()
            if (pos >= src.length) return line to "Unexpected end of JSON input."
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true")
                'f' -> expectLiteral("false")
                'n' -> expectLiteral("null")
                '-', in '0'..'9' -> parseNumber()
                else -> line to "Unexpected character '${src[pos]}'."
            }
        }

        private fun parseObject(): Pair<Int, String>? {
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') { pos++; return null }
            while (true) {
                skipWs()
                if (pos >= src.length || src[pos] != '"') return line to "Expected quoted property name."
                val keyErr = parseString()
                if (keyErr != null) return keyErr
                skipWs()
                if (pos >= src.length || src[pos] != ':') return line to "Expected ':' after property name."
                pos++
                val valErr = parseValue()
                if (valErr != null) return valErr
                skipWs()
                if (pos >= src.length) return line to "Unclosed object '{'."
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return null }
                    else -> return line to "Expected ',' or '}' in object."
                }
            }
        }

        private fun parseArray(): Pair<Int, String>? {
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') { pos++; return null }
            while (true) {
                val valErr = parseValue()
                if (valErr != null) return valErr
                skipWs()
                if (pos >= src.length) return line to "Unclosed array '['."
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return null }
                    else -> return line to "Expected ',' or ']' in array."
                }
            }
        }

        private fun parseString(): Pair<Int, String>? {
            pos++ // '"'
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '\\') {
                    if (pos >= src.length) return line to "Incomplete escape sequence."
                    pos++
                } else if (c == '"') {
                    return null
                } else if (c == '\n') {
                    return line to "Unescaped newline inside string."
                }
            }
            return line to "Unterminated JSON string."
        }

        private fun parseNumber(): Pair<Int, String>? {
            val start = pos
            if (src[pos] == '-') pos++
            var digits = 0
            while (pos < src.length && src[pos] in '0'..'9') { pos++; digits++ }
            if (digits == 0) return line to "Invalid number."
            if (pos < src.length && src[pos] == '.') {
                pos++
                var frac = 0
                while (pos < src.length && src[pos] in '0'..'9') { pos++; frac++ }
                if (frac == 0) return line to "Invalid fractional number."
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                var exp = 0
                while (pos < src.length && src[pos] in '0'..'9') { pos++; exp++ }
                if (exp == 0) return line to "Invalid exponent in number."
            }
            return if (pos == start) line to "Invalid number." else null
        }

        private fun expectLiteral(word: String): Pair<Int, String>? {
            if (src.startsWith(word, pos)) {
                pos += word.length
                return null
            }
            return line to "Expected '$word'."
        }
    }

    private fun stripCommentsAndRawBlocks(content: String): String {
        val regex = Regex(
            """<!--[\s\S]*?-->|<script\b[^>]*>[\s\S]*?</script>|<style\b[^>]*>[\s\S]*?</style>""",
            RegexOption.IGNORE_CASE
        )
        return regex.replace(content) { match ->
            match.value.map { if (it == '\n') '\n' else ' ' }.joinToString("")
        }
    }

    private fun countLineNumber(text: String, offset: Int): Int {
        var line = 1
        val end = offset.coerceAtMost(text.length)
        for (i in 0 until end) {
            if (text[i] == '\n') line++
        }
        return line
    }

    private fun resolveRelative(baseDir: String, target: String): String {
        val raw = if (target.startsWith("/")) {
            target.trimStart('/')
        } else if (baseDir.isEmpty()) {
            target
        } else {
            "$baseDir/$target"
        }
        val stack = mutableListOf<String>()
        for (part in raw.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                else -> stack.add(part)
            }
        }
        return stack.joinToString("/")
    }
}
