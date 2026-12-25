package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.FileNode
import com.example.ui.theme.FileTypeChip
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusError
import java.io.File

private val EXTRA_ASSET_EXTENSIONS = setOf(
    "css", "js", "svg", "mp3", "wav", "ogg", "mp4", "webm", "json", "xml"
)

private fun computeRelativeAssetPath(fromFilePath: String?, targetAssetPath: String): String {
    if (fromFilePath.isNullOrBlank()) return targetAssetPath
    val fromParts = fromFilePath.trimStart('/').split('/').dropLast(1)
    val toParts = targetAssetPath.trimStart('/').split('/')
    var common = 0
    while (common < fromParts.size && common < toParts.size && fromParts[common] == toParts[common]) {
        common++
    }
    val up = List(fromParts.size - common) { ".." }
    val down = toParts.drop(common)
    return (up + down).joinToString("/").ifEmpty { targetAssetPath }
}

@Composable
fun AssetManagerPanel(
    projectRoot: File?,
    files: List<FileNode>,
    onPickImage: (String) -> Unit,
    onPickFile: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeFilePath: String? = null
) {
    val glass = LocalGlassConfig.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var renameNode by remember { mutableStateOf<FileNode?>(null) }
    var deleteNode by remember { mutableStateOf<FileNode?>(null) }

    val assets = remember(files) {
        files.filter { !it.isDirectory && (it.isImage || it.isFont || it.extension in EXTRA_ASSET_EXTENSIONS) }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onPickImage("assets/images") },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                modifier = Modifier
                    .weight(1f)
                    .testTag("asset_import_image_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Image")
            }
            OutlinedButton(
                onClick = { onPickFile("assets/fonts") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("asset_import_font_button")
            ) {
                Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Font / File")
            }
        }

        if (assets.isEmpty()) {
            LiquidGlassCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No assets yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Import images with Android Photo Picker or add local fonts, stylesheets, and scripts into assets/.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(assets, key = { it.relativePath }) { asset ->
                    LiquidGlassCard(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (asset.isImage && projectRoot != null) {
                                val file = File(projectRoot, asset.relativePath)
                                val cacheKey = "${file.absolutePath}_${asset.lastModified}_${asset.sizeBytes}"
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(file)
                                        .memoryCacheKey(cacheKey)
                                        .diskCacheKey(cacheKey)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = asset.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else if (asset.isFont) {
                                Icon(
                                    Icons.Rounded.FontDownload,
                                    contentDescription = "Font asset",
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(32.dp)
                                )
                            } else {
                                FileTypeChip(asset.extension)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${asset.relativePath} • ${formatBytes(asset.sizeBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                val relPath = computeRelativeAssetPath(activeFilePath, asset.relativePath)
                                val snippet = when {
                                    asset.isImage -> """<img src="$relPath" alt="${asset.name.substringBeforeLast('.')}" />"""
                                    asset.extension.equals("css", true) -> """<link rel="stylesheet" href="$relPath" />"""
                                    asset.extension.equals("js", true) -> """<script src="$relPath"></script>"""
                                    asset.extension in setOf("mp3", "wav", "ogg") -> """<audio controls src="$relPath"></audio>"""
                                    asset.extension in setOf("mp4", "webm") -> """<video controls src="$relPath"></video>"""
                                    else -> relPath
                                }
                                clipboard.setText(AnnotatedString(snippet))
                                Toast.makeText(context, "Copied: $snippet", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HTML path snippet")
                            }
                            IconButton(onClick = { renameNode = asset }) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename asset")
                            }
                            IconButton(onClick = { deleteNode = asset }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete asset", tint = StatusError)
                            }
                        }
                    }
                }
            }
        }
    }

    renameNode?.let { node ->
        TextInputDialog(
            title = "Rename Asset Path",
            initialValue = node.relativePath,
            confirmLabel = "Rename",
            onDismiss = { renameNode = null },
            onConfirm = { newPath ->
                renameNode = null
                onRename(node.relativePath, newPath)
            }
        )
    }

    deleteNode?.let { node ->
        AlertDialog(
            onDismissRequest = { deleteNode = null },
            title = { Text("Delete \"${node.name}\"?") },
            text = { Text("This action removes \"${node.relativePath}\" permanently from this project.") },
            confirmButton = {
                TextButton(onClick = {
                    val path = node.relativePath
                    deleteNode = null
                    onDelete(path)
                }) {
                    Text("Delete", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteNode = null }) { Text("Cancel") }
            }
        )
    }
}
