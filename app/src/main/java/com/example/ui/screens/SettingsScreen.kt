package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AccentPreset
import com.example.data.model.AppThemeMode
import com.example.data.model.StorageStats
import com.example.data.prefs.StudioSettings
import com.example.ui.theme.GlassActionPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalGlassConfig
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    storageStats: StorageStats,
    onThemeMode: (AppThemeMode) -> Unit,
    onAccent: (AccentPreset) -> Unit,
    onTransparency: (Float) -> Unit,
    onFontSize: (Int) -> Unit,
    onTabSize: (Int) -> Unit,
    onUseTabs: (Boolean) -> Unit,
    onWordWrap: (Boolean) -> Unit,
    onShowLineNumbers: (Boolean) -> Unit,
    onAutoSave: (Boolean) -> Unit,
    onAutoFormat: (Boolean) -> Unit,
    onLivePreviewAuto: (Boolean) -> Unit,
    onPreviewDebounce: (Int) -> Unit,
    onAllowExternalCdn: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showShortcuts by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 2.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Theme, editor & preview behavior",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Appearance group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("APPEARANCE")
                    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Theme Mode", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppThemeMode.entries.forEach { mode ->
                                    GlassActionPill(
                                        text = when (mode) {
                                            AppThemeMode.SYSTEM -> "System"
                                            AppThemeMode.LIGHT -> "Light"
                                            AppThemeMode.DARK -> "Dark"
                                        },
                                        selected = settings.themeMode == mode,
                                        onClick = { onThemeMode(mode) },
                                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Accent Color", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(AccentPreset.entries) { preset ->
                                    val selected = preset == settings.accentPreset
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.colorLong))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                                shape = CircleShape
                                            )
                                            .clickable { onAccent(preset) }
                                            .testTag("accent_${preset.name.lowercase()}")
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Surface Opacity", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${(settings.glassTransparency * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = settings.glassTransparency,
                                onValueChange = onTransparency,
                                valueRange = 0.50f..0.96f
                            )
                        }
                    }
                }
            }

            // Editor Preferences group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("EDITOR")
                    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Font Size", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${settings.editorFontSize}sp",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = settings.editorFontSize.toFloat(),
                                onValueChange = { onFontSize(it.roundToInt()) },
                                valueRange = 10f..26f,
                                steps = 15
                            )
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Indent Width", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 4, 8).forEach { sz ->
                                    GlassActionPill(
                                        text = "$sz spaces",
                                        selected = settings.tabSize == sz,
                                        onClick = { onTabSize(sz) },
                                        modifier = Modifier.testTag("tab_size_$sz")
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        ToggleRow("Use Tab Character", "Indent with \\t instead of spaces", settings.useTabs, onUseTabs)
                        SettingsDivider()
                        ToggleRow("Word Wrap", "Wrap long lines inside the editor", settings.wordWrap, onWordWrap)
                        SettingsDivider()
                        ToggleRow("Line Numbers", "Show line gutter alongside code", settings.showLineNumbers, onShowLineNumbers)
                        SettingsDivider()
                        ToggleRow("Auto Save", "Debounced background save while typing", settings.autoSave, onAutoSave)
                        SettingsDivider()
                        ToggleRow("Format on Save", "Auto-indent HTML/CSS/JS/JSON on save", settings.autoFormatOnSave, onAutoFormat)
                    }
                }
            }

            // Live Preview group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("PREVIEW")
                    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(0.dp)) {
                        ToggleRow("Auto Refresh Preview", "Update rendered output while typing", settings.livePreviewAutoRefresh, onLivePreviewAuto)
                        SettingsDivider()
                        ToggleRow("Allow External CDNs", "Permit internet CDN links in preview", settings.allowExternalCdn, onAllowExternalCdn)
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Refresh Delay", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${settings.previewDebounceMs} ms",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = settings.previewDebounceMs.toFloat(),
                                onValueChange = { onPreviewDebounce((it / 50f).roundToInt() * 50) },
                                valueRange = 200f..2000f
                            )
                        }
                    }
                }
            }

            // Storage & Shortcuts group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("STORAGE & SHORTCUTS")
                    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "${storageStats.projectCount} projects • ${storageStats.totalFiles} files • ${formatBytes(storageStats.totalBytes)}\nDB & drafts: ${formatBytes(storageStats.databaseBytes)} • Export cache: ${formatBytes(storageStats.cacheBytes)}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onClearCache,
                                enabled = storageStats.cacheBytes > 0L,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_clear_cache_button")
                            ) {
                                Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Clear Cache")
                            }
                            OutlinedButton(
                                onClick = { showShortcuts = true },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Keyboard, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Shortcuts")
                            }
                        }
                    }
                }
            }

            // About & Privacy group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("ABOUT")
                    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Local Sandbox", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Projects and assets stay strictly on-device. Preview runs over an isolated virtual origin without unrestricted file:// access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("HTML Studio v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${BuildConfig.APPLICATION_ID} • Min SDK 24 • CodeMirror 6",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShortcuts) {
        AlertDialog(
            onDismissRequest = { showShortcuts = false },
            title = { Text("Hardware Keyboard Shortcuts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShortcutRow("Ctrl + S", "Save active file")
                    ShortcutRow("Ctrl + Shift + S", "Save all files")
                    ShortcutRow("Ctrl + Enter", "Run / refresh preview")
                    ShortcutRow("Ctrl + F", "Find and replace")
                    ShortcutRow("Ctrl + G", "Go to line")
                    ShortcutRow("Ctrl + E", "Expand Emmet abbreviation")
                    ShortcutRow("Ctrl + Z / Y", "Undo / Redo")
                    ShortcutRow("Ctrl + /", "Toggle line comment")
                    ShortcutRow("Alt + D", "Add cursor below")
                    ShortcutRow("Tab / Shift+Tab", "Indent / Outdent")
                }
            },
            confirmButton = {
                TextButton(onClick = { showShortcuts = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShortcutRow(keys: String, action: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(action, style = MaterialTheme.typography.bodyMedium)
        Text(keys, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = LocalGlassConfig.current.accentColor)
    }
}
