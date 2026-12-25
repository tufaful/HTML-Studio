package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.repo.EmmetExpander
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassConfig

/**
 * Quick Emmet reference shown when the user taps Emmet with no valid shortcut before cursor.
 * Tapping any example expands and inserts it directly at the active cursor position.
 */
@Composable
fun EmmetGuideDialog(
    language: String,
    indentUnit: String,
    onDismiss: () -> Unit,
    onInsertExpanded: (String, Int) -> Unit
) {
    val glass = LocalGlassConfig.current
    val preferCss = language.equals("css", ignoreCase = true)
    val orderedExamples = androidx.compose.runtime.remember(preferCss) {
        EmmetExpander.EXAMPLES.sortedByDescending { item ->
            if (preferCss) item.category == "CSS" else item.category != "CSS"
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = "Emmet Quick Expand",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Type a shortcut before the cursor and tap Em, or tap an example below to insert it right away.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF475569)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(orderedExamples) { item ->
                        val targetLang = if (item.category == "CSS") "css" else "html"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val expanded = EmmetExpander.expand(item.abbr, targetLang, indentUnit)
                                    if (expanded != null) {
                                        onInsertExpanded(expanded.expandedText, expanded.cursorOffset)
                                    }
                                    onDismiss()
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (item.category == "CSS") Color(0xFFE0F2FE) else Color(0xFFF3E8FF)
                                ) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.category == "CSS") Color(0xFF0369A1) else Color(0xFF6D28D9),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.abbr,
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.accentColor
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFF0F172A))
                    }
                }
            }
        }
    }
}
