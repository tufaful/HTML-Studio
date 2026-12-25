package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FileNode
import com.example.ui.theme.FileTypeChip
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusError
import java.io.File

@Composable
fun FileExplorerContent(
    projectRoot: File?,
    files: List<FileNode>,
    activeTabPath: String?,
    dirtyPaths: Set<String>,
    onOpenFile: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameOrMove: (String, String) -> Unit,
    onCopy: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDeleteMultiple: (List<String>) -> Unit = { paths -> paths.forEach(onDelete) },
    onPickImageAsset: (String) -> Unit,
    onPickGenericAsset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Files, 1 = Assets
    var search by remember { mutableStateOf("") }
    var collapsedFolders by remember { mutableStateOf(setOf<String>()) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(setOf<String>()) }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }
    var copyTarget by remember { mutableStateOf<FileNode?>(null) }
    var deleteTarget by remember { mutableStateOf<FileNode?>(null) }

    val visibleFiles = remember(files, search, collapsedFolders) {
        if (search.isNotBlank()) {
            files.filter { it.relativePath.contains(search, ignoreCase = true) }
        } else {
            files.filter { node ->
                collapsedFolders.none { folder ->
                    node.relativePath.startsWith("$folder/")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        TabRow(
            selectedTabIndex = sectionTab,
            containerColor = Color(0xFFF8FAFC),
            contentColor = glass.accentColor
        ) {
            Tab(selected = sectionTab == 0, onClick = { sectionTab = 0 }, text = { Text("Files") })
            Tab(selected = sectionTab == 1, onClick = { sectionTab = 1 }, text = { Text("Assets") })
        }

        if (sectionTab == 1) {
            AssetManagerPanel(
                projectRoot = projectRoot,
                files = files,
                onPickImage = onPickImageAsset,
                onPickFile = onPickGenericAsset,
                onRename = { old, newPath -> onRenameOrMove(old, newPath) },
                onDelete = onDelete,
                activeFilePath = activeTabPath,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
            return@Column
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter files…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (search.isNotEmpty()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear filter", modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    multiSelectMode = !multiSelectMode
                    if (!multiSelectMode) selectedPaths = emptySet()
                },
                modifier = Modifier.testTag("explorer_multiselect_button")
            ) {
                Icon(
                    Icons.Rounded.Checklist,
                    contentDescription = "Select multiple files",
                    tint = if (multiSelectMode) glass.accentColor else Color(0xFF475569)
                )
            }
            IconButton(
                onClick = { showNewFileDialog = true },
                modifier = Modifier.testTag("explorer_new_file_button")
            ) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "New file", tint = glass.accentColor)
            }
            IconButton(
                onClick = { showNewFolderDialog = true },
                modifier = Modifier.testTag("explorer_new_folder_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = glass.accentColor)
            }
        }

        AnimatedVisibility(visible = multiSelectMode) {
            Surface(
                color = Color(0xFFF1F5F9),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${selectedPaths.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            selectedPaths = if (selectedPaths.size == visibleFiles.size) {
                                emptySet()
                            } else {
                                visibleFiles.map { it.relativePath }.toSet()
                            }
                        }
                    ) {
                        Text(if (selectedPaths.size == visibleFiles.size && visibleFiles.isNotEmpty()) "None" else "All")
                    }
                    Button(
                        enabled = selectedPaths.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                        onClick = { showBatchDeleteConfirm = true },
                        modifier = Modifier.testTag("explorer_batch_delete_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(visibleFiles, key = { it.relativePath }) { node ->
                val isActive = node.relativePath == activeTabPath
                val isDirty = node.relativePath in dirtyPaths
                val isCollapsed = node.isDirectory && node.relativePath in collapsedFolders
                val isSelected = node.relativePath in selectedPaths
                var menuOpen by remember { mutableStateOf(false) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) glass.accentColor.copy(alpha = 0.10f)
                            else if (isActive) glass.accentColor.copy(alpha = 0.08f)
                            else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            if (multiSelectMode) {
                                selectedPaths = if (isSelected) {
                                    selectedPaths - node.relativePath
                                } else {
                                    selectedPaths + node.relativePath
                                }
                            } else if (node.isDirectory) {
                                collapsedFolders = if (isCollapsed) {
                                    collapsedFolders - node.relativePath
                                } else {
                                    collapsedFolders + node.relativePath
                                }
                            } else if (node.isEditableText) {
                                onOpenFile(node.relativePath)
                            } else {
                                sectionTab = 1
                            }
                        }
                        .padding(
                            start = (8 + node.depth * 14).dp,
                            end = 4.dp,
                            top = 4.dp,
                            bottom = 4.dp
                        )
                ) {
                    if (multiSelectMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selectedPaths = if (checked) {
                                    selectedPaths + node.relativePath
                                } else {
                                    selectedPaths - node.relativePath
                                }
                            }
                        )
                    }
                    if (node.isDirectory) {
                        Icon(
                            imageVector = if (isCollapsed) Icons.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (isCollapsed) "Expand folder" else "Collapse folder",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = if (isCollapsed) Icons.Rounded.Folder else Icons.Rounded.FolderOpen,
                            contentDescription = "Folder",
                            tint = glass.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        FileTypeChip(node.extension)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDirty) "● ${node.name}" else node.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isActive) glass.accentColor else Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!node.isDirectory) {
                            Text(
                                text = formatBytes(node.sizeBytes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                    if (!multiSelectMode) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "File actions", tint = Color(0xFF475569))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Rename / Move") },
                                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                                    onClick = { menuOpen = false; renameTarget = node }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy") },
                                    leadingIcon = { Icon(Icons.Rounded.FileCopy, null) },
                                    onClick = { menuOpen = false; copyTarget = node }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = StatusError) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = StatusError) },
                                    onClick = { menuOpen = false; deleteTarget = node }
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showNewFileDialog) {
        TextInputDialog(
            title = "New File (e.g. about.html or js/util.js)",
            initialValue = "page.html",
            confirmLabel = "Create",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { path -> showNewFileDialog = false; onCreateFile(path) }
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New Folder (e.g. assets/images)",
            initialValue = "assets",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { path -> showNewFolderDialog = false; onCreateFolder(path) }
        )
    }

    renameTarget?.let { node ->
        TextInputDialog(
            title = "Rename or Move Path",
            initialValue = node.relativePath,
            confirmLabel = "Apply",
            onDismiss = { renameTarget = null },
            onConfirm = { next -> renameTarget = null; onRenameOrMove(node.relativePath, next) }
        )
    }

    copyTarget?.let { node ->
        TextInputDialog(
            title = "Copy to Path",
            initialValue = "${node.relativePath}.copy",
            confirmLabel = "Copy",
            onDismiss = { copyTarget = null },
            onConfirm = { dst -> copyTarget = null; onCopy(node.relativePath, dst) }
        )
    }

    deleteTarget?.let { node ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${node.name}\"?") },
            text = { Text("This action removes \"${node.relativePath}\" permanently from this project.") },
            confirmButton = {
                TextButton(onClick = { deleteTarget = null; onDelete(node.relativePath) }) {
                    Text("Delete", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Delete ${selectedPaths.size} selected item(s)?") },
            text = { Text("All selected files and folders will be permanently removed from this project.") },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = selectedPaths.toList()
                    showBatchDeleteConfirm = false
                    multiSelectMode = false
                    selectedPaths = emptySet()
                    onDeleteMultiple(toDelete)
                }) {
                    Text("Delete All", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
