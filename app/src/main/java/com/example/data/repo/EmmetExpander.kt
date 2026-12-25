package com.example.data.repo

data class EmmetExpansion(
    val abbreviation: String,
    val replaceLength: Int,
    val expandedText: String,
    val cursorOffset: Int
)

data class EmmetExample(
    val category: String,
    val abbr: String,
    val description: String
)

/**
 * Offline HTML & CSS Emmet abbreviation expander.
 * Supports HTML elements, #id, .class, [attrs], {text}, >, +, ^ climb-up, (...) grouping,
 * *N (with $ numbering), self-closing tags, ! boilerplate, and CSS multi-value & !important shorthands.
 */
object EmmetExpander {

    private val SELF_CLOSING_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    private val HTML5_BOILERPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Document</title>
</head>
<body>
  
</body>
</html>"""

    val EXAMPLES: List<EmmetExample> = listOf(
        EmmetExample("HTML", "!", "HTML5 full boilerplate"),
        EmmetExample("HTML", "ul>li.item*3", "List with 3 items"),
        EmmetExample("HTML", "div#app.card>h2{Title}+p", "Nested card layout"),
        EmmetExample("HTML", "div>p>span^div", "Climb up with ^"),
        EmmetExample("HTML", "(header>h1)+(main>p*2)", "Grouped layout with (...)"),
        EmmetExample("HTML", "nav.bar>a.link[href=\"#\"]{Link \$}*3", "Navbar with numbered links"),
        EmmetExample("HTML", "img[src=\"assets/images/pic.png\" alt=\"Photo\"]", "Image with alt text"),
        EmmetExample("CSS", "df", "display: flex;"),
        EmmetExample("CSS", "df!", "display: flex !important;"),
        EmmetExample("CSS", "p8 16", "padding: 8px 16px;"),
        EmmetExample("CSS", "m0 auto", "margin: 0 auto;"),
        EmmetExample("CSS", "b1px solid #ccc", "border: 1px solid #ccc;"),
        EmmetExample("CSS", "bgc#0A84FF", "background-color: #0A84FF;"),
        EmmetExample("CSS", "br12", "border-radius: 12px;")
    )

    /**
     * Extracts the candidate Emmet abbreviation immediately before the cursor,
     * preserving spaces inside [...], {...}, or multi-value CSS shorthands like "p8 16".
     */
    fun extractTokenBeforeCursor(text: String, cursorIndex: Int): String {
        val safeCursor = cursorIndex.coerceIn(0, text.length)
        if (safeCursor == 0) return ""
        val lineStart = text.lastIndexOf('\n', safeCursor - 1).let { if (it < 0) 0 else it + 1 }
        val lineSlice = text.substring(lineStart, safeCursor)

        // Check for multi-value CSS shorthand at end of line (e.g. "p8 16", "m0 auto", "b1px solid #ccc")
        val trimmedLine = lineSlice.trimStart()
        if (isCssMultiValueCandidate(trimmedLine)) {
            return trimmedLine
        }

        var i = safeCursor - 1
        var bracketDepth = 0
        var braceDepth = 0
        var parenDepth = 0
        while (i >= lineStart) {
            val ch = text[i]
            when (ch) {
                ']' -> bracketDepth++
                '[' -> if (bracketDepth > 0) bracketDepth-- else break
                '}' -> braceDepth++
                '{' -> if (braceDepth > 0) braceDepth-- else break
                ')' -> parenDepth++
                '(' -> if (parenDepth > 0) parenDepth-- else break
                '\n', '\r', '\t' -> break
                ' ' -> if (bracketDepth == 0 && braceDepth == 0 && parenDepth == 0) break
            }
            i--
        }
        return text.substring(i + 1, safeCursor)
    }

    private fun isCssMultiValueCandidate(s: String): Boolean {
        if (s.isEmpty() || !s.contains(' ')) return false
        return Regex("""^(?:p|m|br|g|gap|b|bd)(?:-?\d|\d+\s).*$""").matches(s)
    }

    fun expand(
        abbreviation: String,
        language: String,
        indentUnit: String = "  "
    ): EmmetExpansion? {
        val abbr = abbreviation.trim()
        if (abbr.isEmpty()) return null

        val lang = language.lowercase()
        val isCss = lang == "css" || lang == "scss"

        if (isCss) {
            val cssOut = expandCss(abbr) ?: return null
            val cursor = cssOut.indexOf(':').takeIf { it >= 0 }?.let {
                if (cssOut.endsWith(": ;")) it + 2 else cssOut.length
            } ?: cssOut.length
            return EmmetExpansion(abbr, abbreviation.length, cssOut, cursor)
        }

        if (abbr == "!") {
            val bodyCursor = HTML5_BOILERPLATE.indexOf("<body>") + 9
            return EmmetExpansion(abbr, abbreviation.length, HTML5_BOILERPLATE, bodyCursor)
        }

        val looksLikePureCssShorthand = !abbr.contains('>') && !abbr.contains('+') &&
            !abbr.contains('^') && !abbr.contains('(') && !abbr.contains('*') &&
            !abbr.contains('.') && !abbr.contains('[') && !abbr.contains('{')
        if (looksLikePureCssShorthand && expandCssExactOrImportant(abbr) != null) {
            val cssOut = expandCssExactOrImportant(abbr)!!
            return EmmetExpansion(abbr, abbreviation.length, cssOut, cssOut.length)
        }

        val expanded = runCatching { expandHtml(abbr, indentUnit) }.getOrNull() ?: return null
        val cursor = findBestHtmlCursorOffset(expanded)
        return EmmetExpansion(abbr, abbreviation.length, expanded, cursor)
    }

    private fun expandCssExactOrImportant(abbr: String): String? {
        val isImportant = abbr.endsWith("!") && abbr.length > 1
        val base = if (isImportant) abbr.dropLast(1) else abbr
        val expanded = expandCssExactOnly(base) ?: return null
        return if (isImportant) expanded.removeSuffix(";") + " !important;" else expanded
    }

    private fun expandCssExactOnly(abbr: String): String? = when (abbr) {
        "df" -> "display: flex;"
        "dg" -> "display: grid;"
        "db" -> "display: block;"
        "di" -> "display: inline;"
        "dib" -> "display: inline-block;"
        "dn" -> "display: none;"
        "jcc" -> "justify-content: center;"
        "jcsb" -> "justify-content: space-between;"
        "jcsa" -> "justify-content: space-around;"
        "jcfs" -> "justify-content: flex-start;"
        "jcfe" -> "justify-content: flex-end;"
        "aic" -> "align-items: center;"
        "aifs" -> "align-items: flex-start;"
        "aife" -> "align-items: flex-end;"
        "fdc" -> "flex-direction: column;"
        "fdr" -> "flex-direction: row;"
        "fw" -> "flex-wrap: wrap;"
        "posr" -> "position: relative;"
        "posa" -> "position: absolute;"
        "posf" -> "position: fixed;"
        "poss" -> "position: sticky;"
        "tac" -> "text-align: center;"
        "tal" -> "text-align: left;"
        "tar" -> "text-align: right;"
        "tdu" -> "text-decoration: underline;"
        "tdn" -> "text-decoration: none;"
        "curp" -> "cursor: pointer;"
        "oh" -> "overflow: hidden;"
        "oa" -> "overflow: auto;"
        "m0a" -> "margin: 0 auto;"
        "bsbb" -> "box-sizing: border-box;"
        else -> null
    }

    private fun expandCss(abbr: String): String? {
        val isImportant = abbr.endsWith("!") && abbr.length > 1
        val core = if (isImportant) abbr.dropLast(1).trimEnd() else abbr
        val suffix = if (isImportant) " !important;" else ";"

        expandCssExactOnly(core)?.let { return it.removeSuffix(";") + suffix }

        // Color shorthands: bgc#fff, bg#0a84ff, c#333
        Regex("""^(bgc|bg|c)(#[0-9a-fA-F]{3,8})$""").matchEntire(core)?.let { m ->
            val prop = when (m.groupValues[1]) {
                "bgc" -> "background-color"
                "bg" -> "background"
                else -> "color"
            }
            return "$prop: ${m.groupValues[2]}$suffix"
        }

        // Border shorthand: b1px solid #ccc or bd1 solid #000 or b2 dashed red
        Regex("""^(b|bd)(-?\d+(?:\.\d+)?)(px|rem|em)?\s+(solid|dashed|dotted|double|none)\s+([^\s!;]+)$""", RegexOption.IGNORE_CASE).matchEntire(core)?.let { m ->
            val num = m.groupValues[2]
            val unit = m.groupValues[3].ifEmpty { if (num == "0") "" else "px" }
            val style = m.groupValues[4].lowercase()
            val color = m.groupValues[5]
            return "border: $num$unit $style $color$suffix"
        }

        // Multi-value shorthands: p8 16, m0 auto, m10 20 30, br8 12, g8 16
        Regex("""^(p|m|br|g|gap)\s*(-?\d+(?:\.\d+)?(?:p|px|rem|em|vh|vw|%)?(?:\s+(?:auto|-?\d+(?:\.\d+)?(?:p|px|rem|em|vh|vw|%)?))+)$""").matchEntire(core)?.let { m ->
            val prop = when (m.groupValues[1]) {
                "p" -> "padding"
                "m" -> "margin"
                "br" -> "border-radius"
                else -> "gap"
            }
            val values = m.groupValues[2].trim().split(Regex("""\s+""")).joinToString(" ") { rawVal ->
                normalizeCssLength(rawVal)
            }
            return "$prop: $values$suffix"
        }

        // Single numeric shorthand: p16, m8, pt12, br8, fz18, w100p, h50vh, g12, op0.5, z10, fw700, lh1.5
        Regex("""^(p|pt|pr|pb|pl|m|mt|mr|mb|ml|w|h|maw|miw|mah|mih|fz|br|g|gap|top|left|right|bottom|fw|lh|op|z)(-?\d+(?:\.\d+)?)(p|px|rem|em|vh|vw|%)?$""").matchEntire(core)?.let { m ->
            val key = m.groupValues[1]
            val num = m.groupValues[2]
            val rawUnit = m.groupValues[3]
            val prop = when (key) {
                "p" -> "padding"
                "pt" -> "padding-top"
                "pr" -> "padding-right"
                "pb" -> "padding-bottom"
                "pl" -> "padding-left"
                "m" -> "margin"
                "mt" -> "margin-top"
                "mr" -> "margin-right"
                "mb" -> "margin-bottom"
                "ml" -> "margin-left"
                "w" -> "width"
                "h" -> "height"
                "maw" -> "max-width"
                "miw" -> "min-width"
                "mah" -> "max-height"
                "mih" -> "min-height"
                "fz" -> "font-size"
                "br" -> "border-radius"
                "g", "gap" -> "gap"
                "fw" -> "font-weight"
                "lh" -> "line-height"
                "op" -> "opacity"
                "z" -> "z-index"
                else -> key
            }
            val unitless = key in setOf("fw", "lh", "op", "z")
            val unit = when {
                rawUnit == "p" -> "%"
                rawUnit.isNotEmpty() -> rawUnit
                unitless || num == "0" -> ""
                else -> "px"
            }
            return "$prop: $num$unit$suffix"
        }
        return null
    }

    private fun normalizeCssLength(rawVal: String): String {
        if (rawVal.equals("auto", ignoreCase = true)) return "auto"
        val m = Regex("""^(-?\d+(?:\.\d+)?)(p|px|rem|em|vh|vw|%)?$""").matchEntire(rawVal) ?: return rawVal
        val num = m.groupValues[1]
        val rawUnit = m.groupValues[2]
        val unit = when {
            rawUnit == "p" -> "%"
            rawUnit.isNotEmpty() -> rawUnit
            num == "0" -> ""
            else -> "px"
        }
        return "$num$unit"
    }

    // --- HTML Emmet Parser with >, +, ^, and (...) Grouping ---
    private data class HtmlNode(
        val tag: String,
        val id: String?,
        val classes: List<String>,
        val attrs: List<Pair<String, String?>>,
        val text: String?,
        val count: Int,
        val children: MutableList<HtmlNode> = mutableListOf()
    )

    private sealed class EmmetOp {
        data object Child : EmmetOp()       // >
        data object Sibling : EmmetOp()     // +
        data class Climb(val levels: Int) : EmmetOp() // ^, ^^, ...
    }

    private fun expandHtml(abbr: String, indentUnit: String): String? {
        if (!Regex("""^[a-zA-Z.#(][a-zA-Z0-9._#\-+>^*\[\]{}="'\s$:;/(),!?]*$""").matches(abbr)) return null
        val rootNodes = parseExpression(abbr) ?: return null
        if (rootNodes.isEmpty()) return null
        val lines = mutableListOf<String>()
        rootNodes.forEach { renderNode(it, 0, indentUnit, 1, lines) }
        return lines.joinToString("\n")
    }

    private fun parseExpression(expr: String): List<HtmlNode>? {
        val s = expr.trim()
        if (s.isEmpty()) return null

        val roots = mutableListOf<HtmlNode>()
        val parentStack = ArrayDeque<HtmlNode>()
        var currentSiblings = roots
        var lastNode: HtmlNode? = null

        var i = 0
        while (i < s.length) {
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length) break

            val nodesForAtom: List<HtmlNode>
            if (s[i] == '(') {
                val closeIdx = findMatchingParen(s, i)
                if (closeIdx < 0) return null
                val inner = s.substring(i + 1, closeIdx)
                val parsedInner = parseExpression(inner) ?: return null
                i = closeIdx + 1
                // Optional *N after group
                val groupCount = if (i < s.length && s[i] == '*') {
                    val startNum = i + 1
                    var endNum = startNum
                    while (endNum < s.length && s[endNum].isDigit()) endNum++
                    val parsed = s.substring(startNum, endNum).toIntOrNull() ?: return null
                    i = endNum
                    parsed.coerceIn(1, 50)
                } else 1
                nodesForAtom = if (groupCount == 1) parsedInner else {
                    (1..groupCount).flatMap { idx -> parsedInner.map { cloneNodeWithCounter(it, idx) } }
                }
            } else {
                val atomEnd = findAtomEnd(s, i)
                val atomStr = s.substring(i, atomEnd)
                val single = parseSingleNode(atomStr) ?: return null
                nodesForAtom = listOf(single)
                i = atomEnd
            }

            currentSiblings.addAll(nodesForAtom)
            lastNode = nodesForAtom.lastOrNull()

            // Parse operator if more input remains
            if (i < s.length) {
                val op = when (s[i]) {
                    '>' -> { i++; EmmetOp.Child }
                    '+' -> { i++; EmmetOp.Sibling }
                    '^' -> {
                        var levels = 0
                        while (i < s.length && s[i] == '^') { levels++; i++ }
                        EmmetOp.Climb(levels)
                    }
                    else -> return null
                }
                when (op) {
                    EmmetOp.Child -> {
                        val parent = lastNode ?: return null
                        parentStack.addLast(parent)
                        currentSiblings = parent.children
                    }
                    EmmetOp.Sibling -> {
                        // Stay on currentSiblings
                    }
                    is EmmetOp.Climb -> {
                        repeat(op.levels) {
                            if (parentStack.isNotEmpty()) parentStack.removeLast()
                        }
                        currentSiblings = parentStack.lastOrNull()?.children ?: roots
                    }
                }
            }
        }
        return roots
    }

    private fun cloneNodeWithCounter(node: HtmlNode, idx: Int): HtmlNode {
        val countStr = idx.toString()
        return HtmlNode(
            tag = node.tag,
            id = node.id?.replace("$", countStr),
            classes = node.classes.map { it.replace("$", countStr) },
            attrs = node.attrs.map { (k, v) -> k to v?.replace("$", countStr) },
            text = node.text?.replace("$", countStr),
            count = node.count,
            children = node.children.map { cloneNodeWithCounter(it, idx) }.toMutableList()
        )
    }

    private fun findMatchingParen(s: String, openIdx: Int): Int {
        var depth = 0
        var bracketDepth = 0
        var braceDepth = 0
        for (i in openIdx until s.length) {
            when (s[i]) {
                '[' -> bracketDepth++
                ']' -> if (bracketDepth > 0) bracketDepth--
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth--
                '(' -> if (bracketDepth == 0 && braceDepth == 0) depth++
                ')' -> if (bracketDepth == 0 && braceDepth == 0) {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun findAtomEnd(s: String, start: Int): Int {
        var bracketDepth = 0
        var braceDepth = 0
        var i = start
        while (i < s.length) {
            when (s[i]) {
                '[' -> bracketDepth++
                ']' -> if (bracketDepth > 0) bracketDepth--
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth--
                '>', '+', '^' -> if (bracketDepth == 0 && braceDepth == 0) return i
            }
            i++
        }
        return s.length
    }

    private fun parseSingleNode(raw: String): HtmlNode? {
        var s = raw.trim()
        if (s.isEmpty()) return null

        var count = 1
        val mulIdx = findOutsideBrackets(s, '*')
        if (mulIdx >= 0) {
            val numStr = s.substring(mulIdx + 1)
            val parsedCount = numStr.toIntOrNull() ?: return null
            count = parsedCount.coerceIn(1, 50)
            s = s.substring(0, mulIdx)
        }

        var text: String? = null
        val braceStart = s.indexOf('{')
        if (braceStart >= 0) {
            val braceEnd = s.lastIndexOf('}')
            if (braceEnd <= braceStart) return null
            text = s.substring(braceStart + 1, braceEnd)
            s = s.removeRange(braceStart, braceEnd + 1)
        }

        val attrs = mutableListOf<Pair<String, String?>>()
        var bracketStart = s.indexOf('[')
        while (bracketStart >= 0) {
            val bracketEnd = s.indexOf(']', bracketStart)
            if (bracketEnd < 0) return null
            val attrContent = s.substring(bracketStart + 1, bracketEnd).trim()
            parseAttributes(attrContent, attrs)
            s = s.removeRange(bracketStart, bracketEnd + 1)
            bracketStart = s.indexOf('[')
        }

        var tag = ""
        var id: String? = null
        val classes = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            when (s[i]) {
                '#' -> {
                    val start = i + 1
                    var end = start
                    while (end < s.length && s[end] != '.' && s[end] != '#') end++
                    val valStr = s.substring(start, end)
                    if (valStr.isNotEmpty()) id = valStr
                    i = end
                }
                '.' -> {
                    val start = i + 1
                    var end = start
                    while (end < s.length && s[end] != '.' && s[end] != '#') end++
                    val valStr = s.substring(start, end)
                    if (valStr.isNotEmpty()) classes.add(valStr)
                    i = end
                }
                else -> {
                    val start = i
                    var end = start
                    while (end < s.length && s[end] != '.' && s[end] != '#') end++
                    val token = s.substring(start, end)
                    if (tag.isEmpty()) tag = token else return null
                    i = end
                }
            }
        }
        val finalTag = tag.ifEmpty { "div" }
        if (!Regex("""^[a-zA-Z][a-zA-Z0-9-]*$""").matches(finalTag)) return null

        return HtmlNode(finalTag, id, classes, attrs, text, count)
    }

    private fun parseAttributes(content: String, out: MutableList<Pair<String, String?>>) {
        var i = 0
        while (i < content.length) {
            while (i < content.length && content[i].isWhitespace()) i++
            if (i >= content.length) break
            val nameStart = i
            while (i < content.length && !content[i].isWhitespace() && content[i] != '=') i++
            val name = content.substring(nameStart, i)
            if (name.isEmpty()) break
            while (i < content.length && content[i].isWhitespace()) i++
            if (i < content.length && content[i] == '=') {
                i++
                while (i < content.length && content[i].isWhitespace()) i++
                val value = if (i < content.length && (content[i] == '"' || content[i] == '\'')) {
                    val quote = content[i++]
                    val valStart = i
                    while (i < content.length && content[i] != quote) i++
                    val v = content.substring(valStart, i)
                    if (i < content.length) i++
                    v
                } else {
                    val valStart = i
                    while (i < content.length && !content[i].isWhitespace()) i++
                    content.substring(valStart, i)
                }
                out.add(name to value)
            } else {
                out.add(name to null)
            }
        }
    }

    private fun renderNode(
        node: HtmlNode,
        depth: Int,
        indentUnit: String,
        parentIndex: Int,
        out: MutableList<String>
    ) {
        val pad = indentUnit.repeat(depth)
        for (idx in 1..node.count) {
            val effIdx = if (node.count > 1) idx else parentIndex
            val attrParts = mutableListOf<String>()
            if (node.id != null) attrParts.add("""id="${applyCounter(node.id, effIdx)}"""")
            if (node.classes.isNotEmpty()) {
                val cls = node.classes.joinToString(" ") { applyCounter(it, effIdx) }
                attrParts.add("""class="$cls"""")
            }
            node.attrs.forEach { (k, v) ->
                if (v == null) attrParts.add(k)
                else attrParts.add("""$k="${applyCounter(v, effIdx)}"""")
            }
            if (node.tag == "a" && node.attrs.none { it.first == "href" }) {
                attrParts.add("""href=""""")
            }
            if (node.tag == "img" && node.attrs.none { it.first == "src" }) {
                attrParts.add("""src="" alt=""""")
            }
            val attrStr = if (attrParts.isNotEmpty()) " " + attrParts.joinToString(" ") else ""
            val txt = node.text?.let { applyCounter(it, effIdx) }

            if (node.tag in SELF_CLOSING_TAGS) {
                out.add("$pad<${node.tag}$attrStr />")
            } else if (node.children.isEmpty()) {
                out.add("$pad<${node.tag}$attrStr>${txt.orEmpty()}</${node.tag}>")
            } else {
                out.add("$pad<${node.tag}$attrStr>${txt.orEmpty()}")
                node.children.forEach { child ->
                    renderNode(child, depth + 1, indentUnit, effIdx, out)
                }
                out.add("$pad</${node.tag}>")
            }
        }
    }

    private fun applyCounter(template: String, index: Int): String =
        template.replace("$", index.toString())

    private fun findOutsideBrackets(input: String, target: Char): Int {
        var bracketDepth = 0
        var braceDepth = 0
        for (i in input.lastIndex downTo 0) {
            when (input[i]) {
                ']' -> bracketDepth++
                '[' -> if (bracketDepth > 0) bracketDepth--
                '}' -> braceDepth++
                '{' -> if (braceDepth > 0) braceDepth--
                target -> if (bracketDepth == 0 && braceDepth == 0) return i
            }
        }
        return -1
    }

    private fun findBestHtmlCursorOffset(expanded: String): Int {
        val emptyAttr = expanded.indexOf("\"\"")
        if (emptyAttr >= 0) return emptyAttr + 1
        val emptyTag = expanded.indexOf("></")
        if (emptyTag >= 0) return emptyTag + 1
        return expanded.length
    }
}
