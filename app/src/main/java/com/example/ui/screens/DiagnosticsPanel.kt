package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.ConsoleEntry
import com.example.data.model.ConsoleLevel
import com.example.data.model.DiagnosticItem
import com.example.data.model.DiagnosticSeverity
import com.example.ui.theme.GlassBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsolePanel(
    logs: List<ConsoleEntry>,
    onClear: () -> Unit,
    onReloadPreview: () -> Unit,
    modifier: Modifier = Modifier,
    replInput: String = "",
    hasHistory: Boolean = false,
    onReplInputChange: (String) -> Unit = {},
    onReplSubmit: () -> Unit = {},
    onHistoryNavigate: (Int) -> Unit = {}
) {
    val glass = LocalGlassConfig.current
    val inkPrimary = Color(0xFF0F172A)
    val inkSecondary = Color(0xFF475569)
    val cardBg = Color(0xFFF8FAFC)
    val cardBorder = Color(0xFFE2E8F0)
    val listState = rememberLazyListState()
    val timeFormatter = androidx.compose.runtime.remember {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
        ) {
            Text(
                text = "JS Console (${logs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = inkPrimary
            )
            Row {
                IconButton(
                    onClick = onReloadPreview,
                    modifier = Modifier.testTag("console_reload_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload preview", tint = glass.accentColor)
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("console_clear_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear console", tint = inkPrimary)
                }
            }
        }

        // Scrollable console output
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Console is quiet",
                            style = MaterialTheme.typography.titleMedium,
                            color = inkPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "console.log, warnings, errors, and interactive REPL results appear here. Try running document.title below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = inkSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(logs, key = { it.id }) { entry ->
                        val (tint, icon) = when (entry.level) {
                            ConsoleLevel.ERROR -> StatusError to Icons.Rounded.ErrorOutline
                            ConsoleLevel.WARN -> StatusWarning to Icons.Rounded.WarningAmber
                            ConsoleLevel.INFO -> StatusInfo to Icons.Rounded.Info
                            ConsoleLevel.LOG -> glass.accentColor to Icons.Rounded.Info
                            ConsoleLevel.COMMAND -> Color(0xFF0369A1) to Icons.AutoMirrored.Rounded.KeyboardArrowRight
                            ConsoleLevel.RESULT -> Color(0xFF15803D) to Icons.AutoMirrored.Rounded.KeyboardReturn
                        }
                        val rowBg = when (entry.level) {
                            ConsoleLevel.ERROR -> StatusError.copy(alpha = 0.08f)
                            ConsoleLevel.COMMAND -> Color(0xFFE0F2FE).copy(alpha = 0.55f)
                            ConsoleLevel.RESULT -> Color(0xFFDCFCE7).copy(alpha = 0.55f)
                            else -> cardBg
                        }
                        val rowBorder = when (entry.level) {
                            ConsoleLevel.ERROR -> StatusError.copy(alpha = 0.35f)
                            ConsoleLevel.COMMAND -> Color(0xFF7DD3FC)
                            ConsoleLevel.RESULT -> Color(0xFF86EFAC)
                            else -> cardBorder
                        }
                        val textColor = when (entry.level) {
                            ConsoleLevel.ERROR -> Color(0xFFB91C1C)
                            ConsoleLevel.COMMAND -> Color(0xFF0C4A6E)
                            ConsoleLevel.RESULT -> Color(0xFF14532D)
                            else -> inkPrimary
                        }
                        val time = timeFormatter.format(Date(entry.timestampMs))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = rowBg,
                            border = BorderStroke(1.dp, rowBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(10.dp)) {
                                Icon(icon, contentDescription = entry.level.name, tint = tint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.message,
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                    val meta = buildString {
                                        append(time)
                                        if (entry.source.isNotBlank()) append(" • ${entry.source.substringAfterLast('/')}")
                                        if (entry.line > 0) append(":${entry.line}")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive JS REPL Input Bar with Command History
        Surface(
            color = cardBg,
            border = BorderStroke(0.75.dp, Color(0xFFCBD5E1)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = { onHistoryNavigate(-1) },
                    enabled = hasHistory,
                    modifier = Modifier.testTag("repl_history_prev_button")
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Previous command",
                        tint = if (hasHistory) inkPrimary else Color(0xFF94A3B8)
                    )
                }
                IconButton(
                    onClick = { onHistoryNavigate(1) },
                    enabled = hasHistory,
                    modifier = Modifier.testTag("repl_history_next_button")
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Next command",
                        tint = if (hasHistory) inkPrimary else Color(0xFF94A3B8)
                    )
                }
                OutlinedTextField(
                    value = replInput,
                    onValueChange = onReplInputChange,
                    placeholder = {
                        Text(
                            "> Run JS (e.g. document.title)",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMono,
                        color = inkPrimary,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(onSend = { onReplSubmit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = inkPrimary,
                        unfocusedTextColor = inkPrimary,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = glass.accentColor,
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        cursorColor = glass.accentColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("repl_input_field")
                )
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onReplSubmit,
                    enabled = replInput.isNotBlank(),
                    modifier = Modifier.testTag("repl_run_button")
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Run JS command",
                        tint = if (replInput.isNotBlank()) glass.accentColor else Color(0xFF94A3B8)
                    )
                }
            }
        }
    }
}

@Composable
fun DiagnosticsPanel(
    diagnostics: List<DiagnosticItem>,
    onRefresh: () -> Unit,
    onJumpToItem: (DiagnosticItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val inkPrimary = Color(0xFF0F172A)
    val inkSecondary = Color(0xFF475569)
    val cardBg = Color(0xFFF8FAFC)
    val cardBorder = Color(0xFFE2E8F0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Project Checks (${diagnostics.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = inkPrimary
                )
                Text(
                    text = "Offline heuristic syntax, accessibility & broken asset check (not a full W3C validator).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkSecondary
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("checks_refresh_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Run checks", tint = glass.accentColor)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (diagnostics.isEmpty()) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = cardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                    Column {
                        Text("No issues detected", style = MaterialTheme.typography.titleMedium, color = inkPrimary)
                        Text(
                            "All HTML/CSS/JS syntax, accessibility checks, and relative asset paths look healthy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = inkSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    diagnostics,
                    key = { "${it.filePath}:${it.line}:${it.column}:${it.category}:${it.message}" }
                ) { item ->
                    val (tint, icon) = when (item.severity) {
                        DiagnosticSeverity.ERROR -> StatusError to Icons.Rounded.ErrorOutline
                        DiagnosticSeverity.WARNING -> StatusWarning to Icons.Rounded.WarningAmber
                        DiagnosticSeverity.INFO -> StatusInfo to Icons.Rounded.Info
                    }
                    Surface(
                        onClick = { onJumpToItem(item) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(12.dp)) {
                            Icon(icon, contentDescription = item.severity.name, tint = tint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GlassBadge(text = item.category.label, accent = tint)
                                    Text(
                                        text = "${item.filePath}:${item.line}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkSecondary
                                    )
                                }
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = inkPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
