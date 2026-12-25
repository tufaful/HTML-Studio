package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ProjectEntity
import com.example.data.model.ProjectMode
import com.example.ui.theme.FileTypeChip
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusError
import com.example.ui.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: StudioUiState,
    onSearchChange: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenRecentFile: (String, String) -> Unit,
    onCreateProject: (String, ProjectMode) -> Unit,
    onQuickScratch: () -> Unit,
    onImportHtml: () -> Unit,
    onImportZip: () -> Unit,
    onBrowseTemplates: () -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String, String) -> Unit,
    onExportZip: (ProjectEntity) -> Unit,
    onShareZip: (ProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var duplicateTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Workspace Header with direct New Project CTA
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Workspace",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.storageStats.projectCount} projects • ${uiState.storageStats.totalFiles} files",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("new_project_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("New", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Compact Utility Strip (Quick HTML, Import HTML, Import ZIP, Templates)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Bolt,
                        label = "Scratch",
                        onClick = onQuickScratch,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_scratch_button")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.FileOpen,
                        label = "HTML",
                        onClick = onImportHtml,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_html_button")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.FolderZip,
                        label = "ZIP",
                        onClick = onImportZip,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_zip_button")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Code,
                        label = "Templates",
                        onClick = onBrowseTemplates,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browse_templates_button")
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search projects…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("project_search_clear_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (glass.isDark) glass.cardFill else Color.White.copy(alpha = 0.92f),
                        unfocusedContainerColor = if (glass.isDark) glass.cardFill.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f),
                        focusedBorderColor = glass.accentColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_search_input")
                )
            }

            // Recently Modified Files Strip
            if (uiState.recentFiles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "RECENT FILES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.recentFiles, key = { it.compositeKey }) { recent ->
                                LiquidGlassCard(
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                                    onClick = { onOpenRecentFile(recent.projectId, recent.relativePath) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FileTypeChip(recent.fileName.substringAfterLast('.', ""))
                                        Column {
                                            Text(
                                                text = recent.fileName,
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = recent.projectName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Projects Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PROJECTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${uiState.projects.size} total • ${formatBytes(uiState.storageStats.totalBytes)}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.projects.isEmpty()) {
                item {
                    val isSearching = uiState.searchQuery.isNotBlank()
                    LiquidGlassCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = glass.accentColor,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (isSearching) "No matching projects" else "No projects yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isSearching) {
                                    "Clear the filter to see all local projects."
                                } else {
                                    "Tap New, Scratch, or Templates above to begin."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isSearching) {
                                Spacer(Modifier.height(2.dp))
                                TextButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("empty_search_clear_button")
                                ) {
                                    Text("Clear Search", color = glass.accentColor)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    LiquidGlassCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        uiState.projects.forEachIndexed { index, project ->
                            ProjectRowCard(
                                project = project,
                                onOpen = { onOpenProject(project.id) },
                                onRename = { renameTarget = project },
                                onDuplicate = { duplicateTarget = project },
                                onExportZip = { onExportZip(project) },
                                onShareZip = { onShareZip(project) },
                                onDelete = { deleteTarget = project }
                            )
                            if (index < uiState.projects.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(start = 58.dp, end = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Subtle metadata footer
            item {
                Text(
                    text = "Local storage: ${formatBytes(uiState.storageStats.totalBytes)} files • ${formatBytes(uiState.storageStats.databaseBytes)} DB",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, mode ->
                showCreateDialog = false
                onCreateProject(name, mode)
            }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename Project",
            initialValue = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                onRenameProject(target.id, newName)
            }
        )
    }

    duplicateTarget?.let { target ->
        TextInputDialog(
            title = "Save Project As",
            initialValue = "${target.name} Copy",
            confirmLabel = "Duplicate",
            onDismiss = { duplicateTarget = null },
            onConfirm = { newName ->
                duplicateTarget = null
                onDuplicateProject(target.id, newName)
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This removes all project files and recovery drafts from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    onDeleteProject(target.id)
                }) { Text("Delete", color = StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    LiquidGlassCard(
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(icon, contentDescription = label, tint = glass.accentColor, modifier = Modifier.size(19.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProjectRowCard(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportZip: () -> Unit,
    onShareZip: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateLabel = remember(project.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 4.dp)
            .testTag("project_card_${project.id}")
    ) {
        FileTypeChip(
            extension = if (project.mode == ProjectMode.SINGLE_FILE.name) "html" else "js"
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${if (project.mode == ProjectMode.SINGLE_FILE.name) "Single HTML" else project.entryFile} • $dateLabel",
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Project options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                    onClick = { menuExpanded = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text("Save As Copy") },
                    leadingIcon = { Icon(Icons.Rounded.FileCopy, null) },
                    onClick = { menuExpanded = false; onDuplicate() }
                )
                DropdownMenuItem(
                    text = { Text("Export ZIP") },
                    leadingIcon = { Icon(Icons.Rounded.FolderZip, null) },
                    onClick = { menuExpanded = false; onExportZip() }
                )
                DropdownMenuItem(
                    text = { Text("Share ZIP") },
                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                    onClick = { menuExpanded = false; onShareZip() }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = StatusError) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = StatusError) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, ProjectMode) -> Unit
) {
    var name by remember { mutableStateOf("My Website") }
    var mode by remember { mutableStateOf(ProjectMode.MULTI_FILE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirm(name.trim().ifEmpty { "Untitled" }, mode) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_name_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mode = ProjectMode.MULTI_FILE }
                ) {
                    RadioButton(selected = mode == ProjectMode.MULTI_FILE, onClick = { mode = ProjectMode.MULTI_FILE })
                    Column {
                        Text("Multi-File Project", style = MaterialTheme.typography.titleMedium)
                        Text("HTML + CSS + JS folder structure", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mode = ProjectMode.SINGLE_FILE }
                ) {
                    RadioButton(selected = mode == ProjectMode.SINGLE_FILE, onClick = { mode = ProjectMode.SINGLE_FILE })
                    Column {
                        Text("Single HTML File", style = MaterialTheme.typography.titleMedium)
                        Text("Self-contained index.html", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().ifEmpty { "Untitled" }, mode) },
                modifier = Modifier.testTag("create_project_confirm_button")
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { if (value.trim().isNotEmpty()) onConfirm(value.trim()) }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_input_dialog_field")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value.trim()) },
                enabled = value.trim().isNotEmpty(),
                modifier = Modifier.testTag("text_input_dialog_confirm")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
