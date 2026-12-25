package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassConfig

private data class QuickSymbol(val label: String, val insert: String, val cursorOffset: Int? = null)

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

private val HTML_SNIPPETS = listOf(
    QuickSymbol("<", "<"),
    QuickSymbol(">", ">"),
    QuickSymbol("/", "/"),
    QuickSymbol("=", "="),
    QuickSymbol("\"\"", "\"\"", 1),
    QuickSymbol("''", "''", 1),
    QuickSymbol("!", HTML5_BOILERPLATE, HTML5_BOILERPLATE.indexOf("<body>") + 9),
    QuickSymbol("div", "<div></div>", 5),
    QuickSymbol("a", "<a href=\"\"></a>", 9),
    QuickSymbol("img", "<img src=\"\" alt=\"\" />", 10),
    QuickSymbol("cl", "class=\"\"", 7),
    QuickSymbol("style", "<style>\n  \n</style>", 10),
    QuickSymbol("script", "<script>\n  \n</script>", 11),
    QuickSymbol("{}", "{}", 1),
    QuickSymbol("()", "()", 1),
    QuickSymbol("[]", "[]", 1),
    QuickSymbol(";", ";"),
    QuickSymbol(":", ":"),
    QuickSymbol("#", "#"),
    QuickSymbol(".", "."),
    QuickSymbol("-", "-")
)

private val CSS_SNIPPETS = listOf(
    QuickSymbol(":", ":"),
    QuickSymbol(";", ";"),
    QuickSymbol("{}", "{}", 1),
    QuickSymbol("#", "#"),
    QuickSymbol(".", "."),
    QuickSymbol("-", "-"),
    QuickSymbol("()", "()", 1),
    QuickSymbol("flex", "display: flex;\n", 15),
    QuickSymbol("grid", "display: grid;\n", 15),
    QuickSymbol("px", "px"),
    QuickSymbol("rem", "rem"),
    QuickSymbol("%", "%"),
    QuickSymbol("var", "var(--)", 6),
    QuickSymbol("rgba", "rgba(0, 0, 0, 0.5)", 5),
    QuickSymbol("\"\"", "\"\"", 1),
    QuickSymbol("''", "''", 1),
    QuickSymbol("/", "/"),
    QuickSymbol("=", "=")
)

private val JS_SNIPPETS = listOf(
    QuickSymbol("()", "()", 1),
    QuickSymbol("{}", "{}", 1),
    QuickSymbol("[]", "[]", 1),
    QuickSymbol("=>", " => "),
    QuickSymbol(";", ";"),
    QuickSymbol("=", "="),
    QuickSymbol("''", "''", 1),
    QuickSymbol("\"\"", "\"\"", 1),
    QuickSymbol("``", "``", 1),
    QuickSymbol("fn", "function () {\n  \n}", 9),
    QuickSymbol("log", "console.log();", 12),
    QuickSymbol("const", "const  = ;", 6),
    QuickSymbol("let", "let  = ;", 4),
    QuickSymbol("qs", "document.querySelector('')", 24),
    QuickSymbol(":", ":"),
    QuickSymbol(".", "."),
    QuickSymbol("-", "-"),
    QuickSymbol("<", "<"),
    QuickSymbol(">", ">")
)

private val JSON_SNIPPETS = listOf(
    QuickSymbol("{}", "{}", 1),
    QuickSymbol("[]", "[]", 1),
    QuickSymbol("\"\"", "\"\"", 1),
    QuickSymbol(":", ": "),
    QuickSymbol(",", ","),
    QuickSymbol("true", "true"),
    QuickSymbol("false", "false"),
    QuickSymbol("null", "null")
)

private fun snippetsForLanguage(language: String, tabInsert: String): List<QuickSymbol> {
    val tab = QuickSymbol("TAB", tabInsert)
    val rest = when (language.lowercase()) {
        "css" -> CSS_SNIPPETS
        "js", "javascript", "mjs", "ts", "jsx" -> JS_SNIPPETS
        "json" -> JSON_SNIPPETS
        else -> HTML_SNIPPETS
    }
    return listOf(tab) + rest
}

private fun commentBadgeForLanguage(language: String): String = when (language.lowercase()) {
    "html", "htm", "svg", "xml", "md", "markdown" -> "<!--"
    "css" -> "/*"
    else -> "//"
}

/**
 * Top editor action bar placed above the code canvas for document-level editing commands.
 */
@Composable
fun EditorTopActionBar(
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFind: () -> Unit,
    onFormat: () -> Unit,
    onExpandEmmet: () -> Unit,
    onOpenColorPicker: () -> Unit,
    onToggleComment: () -> Unit,
    language: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val commentBadge = commentBadgeForLanguage(language)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF8FAFC))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = onUndo,
                modifier = Modifier.testTag("editor_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    modifier = Modifier.size(20.dp),
                    tint = Color(0xFF0F172A)
                )
            }
            IconButton(
                onClick = onRedo,
                modifier = Modifier.testTag("editor_redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    modifier = Modifier.size(20.dp),
                    tint = Color(0xFF0F172A)
                )
            }
            IconButton(
                onClick = onFind,
                modifier = Modifier.testTag("editor_find_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Find and replace",
                    modifier = Modifier.size(20.dp),
                    tint = Color(0xFF0F172A)
                )
            }
            IconButton(
                onClick = onFormat,
                modifier = Modifier.testTag("editor_format_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = "Format code",
                    modifier = Modifier.size(20.dp),
                    tint = glass.accentColor
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(0.75.dp)
                    .height(20.dp)
                    .background(Color(0xFFCBD5E1))
            )
            Surface(
                onClick = onExpandEmmet,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("editor_emmet_button"),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFEDE9FE),
                border = BorderStroke(0.75.dp, Color(0xFFC4B5FD))
            ) {
                Text(
                    text = "Em",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6D28D9),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
            IconButton(
                onClick = onOpenColorPicker,
                modifier = Modifier.testTag("editor_color_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "CSS Color Picker",
                    tint = Color(0xFFEC4899),
                    modifier = Modifier.size(20.dp)
                )
            }
            Surface(
                onClick = onToggleComment,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("editor_comment_button"),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFE0F2FE),
                border = BorderStroke(0.75.dp, Color(0xFF7DD3FC))
            ) {
                Text(
                    text = commentBadge,
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF0369A1),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
    }
}

/**
 * Bottom Gboard-friendly coding bar with pinned sticky Ctrl/Alt toggles and scrollable code keys.
 */
@Composable
fun EditorBottomCodingBar(
    onInsert: (String, Int?) -> Unit,
    onMoveCursor: (Int) -> Unit,
    language: String,
    tabSize: Int,
    useTabs: Boolean,
    ctrlArmed: Boolean,
    altArmed: Boolean,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabInsert = if (useTabs) "\t" else " ".repeat(tabSize.coerceIn(2, 8))
    val quickSymbols = remember(language, tabInsert) {
        snippetsForLanguage(language, tabInsert)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF8FAFC))
    ) {
        HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            // Pinned sticky modifiers remain reachable even after scrolling through snippets
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StickyModifierPill(
                    label = "Ctrl",
                    armed = ctrlArmed,
                    onClick = onToggleCtrl,
                    modifier = Modifier.testTag("editor_ctrl_button")
                )
                StickyModifierPill(
                    label = "Alt",
                    armed = altArmed,
                    onClick = onToggleAlt,
                    modifier = Modifier.testTag("editor_alt_button")
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .width(0.75.dp)
                    .height(22.dp)
                    .background(Color(0xFFCBD5E1))
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 4.dp)
            ) {
                IconButton(
                    onClick = { onMoveCursor(-1) },
                    modifier = Modifier.testTag("editor_cursor_left_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Move cursor left",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onMoveCursor(1) },
                    modifier = Modifier.testTag("editor_cursor_right_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Move cursor right",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(20.dp)
                    )
                }
                quickSymbols.forEach { sym ->
                    Surface(
                        onClick = { onInsert(sym.insert, sym.cursorOffset) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFEFF3F8),
                        border = BorderStroke(0.75.dp, Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = sym.label,
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyModifierPill(
    label: String,
    armed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (armed) glass.accentColor else Color(0xFFE2E8F0),
        border = BorderStroke(
            width = if (armed) 1.dp else 0.75.dp,
            color = if (armed) glass.accentColor else Color(0xFFCBD5E1)
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.labelSmall,
            color = if (armed) Color.White else Color(0xFF0F172A),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
        )
    }
}
