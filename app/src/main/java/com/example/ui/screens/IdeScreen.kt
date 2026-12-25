package com.example.ui.screens

import android.content.Intent
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowLeft
import androidx.compose.material.icons.automirrored.rounded.ArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ViewportPreset
import com.example.data.prefs.StudioSettings
import com.example.data.security.PathSecurity
import com.example.ui.editor.CodeMirrorView
import com.example.ui.editor.ColorPickerDialog
import com.example.ui.editor.EditorBottomCodingBar
import com.example.ui.editor.EditorTopActionBar
import com.example.ui.editor.EmmetGuideDialog
import com.example.ui.editor.PreviewWebView
import com.example.ui.theme.BadgeAsset
import com.example.ui.theme.BadgeCss
import com.example.ui.theme.BadgeHtml
import com.example.ui.theme.BadgeJs
import com.example.ui.theme.BadgeJson
import com.example.ui.theme.BadgeMd
import com.example.ui.theme.GlassBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.PureLightIdeTheme
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.EditorCommand
import com.example.ui.viewmodel.EditorEngineType
import com.example.ui.viewmodel.IdePaneTab
import com.example.ui.viewmodel.IdeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeScreen(
    viewModel: IdeViewModel,
    settings: StudioSettings,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAdjustFontSize: (Int) -> Unit = {}
) {
    PureLightIdeTheme {
        IdeScreenContent(
            viewModel = viewModel,
            settings = settings,
            onNavigateBack = onNavigateBack,
            onAdjustFontSize = onAdjustFontSize,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IdeScreenContent(
    viewModel: IdeViewModel,
    settings: StudioSettings,
    onNavigateBack: () -> Unit,
    onAdjustFontSize: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val glass = LocalGlassConfig.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showExplorerSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showViewportDialog by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var showEmmetGuideDialog by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var renameTabTarget by remember { mutableStateOf<String?>(null) }
    var pendingAssetFolder by remember { mutableStateOf("assets/images") }
    var splitFraction by remember { mutableFloatStateOf(0.52f) }
    var ctrlArmed by remember { mutableStateOf(false) }
    var altArmed by remember { mutableStateOf(false) }

    val currentState = rememberUpdatedState(state)
    val currentSettings = rememberUpdatedState(settings)

    val handleStickyShortcut: (String, Boolean, Boolean, Boolean) -> Unit = { key, ctrl, alt, shift ->
        ctrlArmed = false
        altArmed = false
        val lower = key.lowercase()
        when {
            ctrl && shift && lower == "s" -> viewModel.saveAllFiles()
            ctrl && lower == "s" -> viewModel.saveActiveFile()
            ctrl && lower == "enter" -> {
                if (currentState.value.activePane == IdePaneTab.PREVIEW) viewModel.triggerPreviewRefresh()
                else viewModel.setActivePane(IdePaneTab.PREVIEW)
            }
            ctrl && lower == "e" -> viewModel.sendEditorCommand(EditorCommand.ExpandEmmet)
            ctrl && lower == "f" -> showFindBar = !showFindBar
            ctrl && lower == "g" -> showGoToLineDialog = true
            ctrl && lower == "z" -> viewModel.sendEditorCommand(EditorCommand.Undo)
            ctrl && lower == "y" -> viewModel.sendEditorCommand(EditorCommand.Redo)
            ctrl && lower == "a" -> viewModel.sendEditorCommand(EditorCommand.SelectAll)
            ctrl && lower == "/" -> viewModel.sendEditorCommand(EditorCommand.ToggleComment)
            alt && lower == "d" -> viewModel.sendEditorCommand(EditorCommand.AddCursorBelow)
        }
    }

    // Single keep-alive movable PreviewWebView instance so fullscreen preserves REPL JS state!
    val sharedPreview = remember(viewModel) {
        movableContentOf { isVisible: Boolean ->
            val st = currentState.value
            val cfg = currentSettings.value
            PreviewWebView(
                entryFile = st.activePreviewEntry,
                reloadToken = st.previewReloadToken,
                viewportPreset = st.viewportPreset,
                customWidthDp = st.customWidthDp,
                customHeightDp = st.customHeightDp,
                allowExternalCdn = cfg.allowExternalCdn,
                projectRootProvider = viewModel::projectRootFile,
                unsavedOverridesProvider = viewModel::unsavedOverrides,
                onConsoleMessage = viewModel::onConsoleMessage,
                onExternalCdnNotice = viewModel::onExternalCdnNotice,
                isVisible = isVisible,
                replEvalRequests = viewModel.replEvalRequests,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    LaunchedEffect(settings) {
        viewModel.updateSettings(settings)
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(3000)
            viewModel.clearBanner()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importAsset(pendingAssetFolder, uri)
    }

    val assetFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importAsset(pendingAssetFolder, uri)
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) viewModel.exportActiveFileToUri(uri)
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportProjectZipToUri(uri)
    }

    BackHandler {
        when {
            state.isFullscreenPreview -> viewModel.toggleFullscreenPreview()
            state.hasUnsavedChanges -> showUnsavedExitDialog = true
            else -> onNavigateBack()
        }
    }

    val requestSmartColorPicker: () -> Unit = {
        viewModel.sendEditorCommand(EditorCommand.RequestColorAtCursor)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .onPreviewKeyEvent { keyEvt ->
                if (keyEvt.type == KeyEventType.KeyDown) {
                    val native = keyEvt.nativeKeyEvent
                    val effCtrl = keyEvt.isCtrlPressed || ctrlArmed
                    val effAlt = keyEvt.isAltPressed || altArmed
                    val isModifierOnly = native.keyCode == KeyEvent.KEYCODE_CTRL_LEFT ||
                        native.keyCode == KeyEvent.KEYCODE_CTRL_RIGHT ||
                        native.keyCode == KeyEvent.KEYCODE_ALT_LEFT ||
                        native.keyCode == KeyEvent.KEYCODE_ALT_RIGHT ||
                        native.keyCode == KeyEvent.KEYCODE_SHIFT_LEFT ||
                        native.keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT
                    if (isModifierOnly) return@onPreviewKeyEvent false
                    val handled = when {
                        effCtrl && keyEvt.isShiftPressed && native.keyCode == KeyEvent.KEYCODE_S -> {
                            viewModel.saveAllFiles()
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_S -> {
                            viewModel.saveActiveFile()
                            true
                        }
                        effCtrl && (native.keyCode == KeyEvent.KEYCODE_ENTER || native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) -> {
                            if (state.activePane == IdePaneTab.PREVIEW) viewModel.triggerPreviewRefresh()
                            else viewModel.setActivePane(IdePaneTab.PREVIEW)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_E -> {
                            viewModel.sendEditorCommand(EditorCommand.ExpandEmmet)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_F -> {
                            showFindBar = !showFindBar
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_Z -> {
                            viewModel.sendEditorCommand(EditorCommand.Undo)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_Y -> {
                            viewModel.sendEditorCommand(EditorCommand.Redo)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_A -> {
                            viewModel.sendEditorCommand(EditorCommand.SelectAll)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_SLASH -> {
                            viewModel.sendEditorCommand(EditorCommand.ToggleComment)
                            true
                        }
                        effAlt && native.keyCode == KeyEvent.KEYCODE_D -> {
                            viewModel.sendEditorCommand(EditorCommand.AddCursorBelow)
                            true
                        }
                        effCtrl && native.keyCode == KeyEvent.KEYCODE_G -> {
                            showGoToLineDialog = true
                            true
                        }
                        else -> false
                    }
                    if (handled || ctrlArmed || altArmed) {
                        ctrlArmed = false
                        altArmed = false
                    }
                    handled
                } else false
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (!state.isFullscreenPreview) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(0.75.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (state.hasUnsavedChanges) showUnsavedExitDialog = true else onNavigateBack()
                            },
                            modifier = Modifier.testTag("ide_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F172A))
                        }
                        val fileCount = state.files.count { !it.isDirectory }
                        Surface(
                            onClick = { showExplorerSheet = true },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9),
                            border = BorderStroke(0.75.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(end = 8.dp)
                                .testTag("ide_explorer_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FolderOpen,
                                    contentDescription = "Open files and folders",
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Files",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showExplorerSheet = true }
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = state.project?.name ?: "Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.hasUnsavedChanges) {
                                    "Unsaved • $fileCount files"
                                } else {
                                    "$fileCount ${if (fileCount == 1) "file" else "files"} • Saved"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.hasUnsavedChanges) StatusWarning else Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (state.activePane == IdePaneTab.PREVIEW) {
                                    viewModel.triggerPreviewRefresh()
                                } else {
                                    viewModel.setActivePane(IdePaneTab.PREVIEW)
                                }
                            },
                            modifier = Modifier.testTag("ide_run_preview_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run preview", tint = glass.accentColor)
                        }
                        IconButton(
                            onClick = { viewModel.saveActiveFile() },
                            modifier = Modifier.testTag("ide_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = "Save file", tint = Color(0xFF0F172A))
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("ide_more_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = Color(0xFF0F172A))
                            }
                            DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Save All") },
                                    leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                    onClick = { showOverflowMenu = false; viewModel.saveAllFiles() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save As Copy…") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    enabled = state.activeTab != null,
                                    onClick = { showOverflowMenu = false; showSaveAsDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Go to Line…") },
                                    leadingIcon = { Icon(Icons.Rounded.MyLocation, null) },
                                    onClick = { showOverflowMenu = false; showGoToLineDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Font Size + (${settings.editorFontSize}sp)") },
                                    leadingIcon = { Icon(Icons.Rounded.FormatSize, null) },
                                    onClick = { onAdjustFontSize(1) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Font Size − (${settings.editorFontSize}sp)") },
                                    leadingIcon = { Icon(Icons.Rounded.FormatSize, null) },
                                    onClick = { onAdjustFontSize(-1) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Viewport: ${state.viewportPreset.label}") },
                                    leadingIcon = { Icon(Icons.Rounded.Devices, null) },
                                    onClick = { showOverflowMenu = false; showViewportDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share Active File") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    enabled = state.activeTab != null,
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.shareActiveFile(context) { chooser ->
                                            context.startActivity(chooser)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Active File") },
                                    leadingIcon = { Icon(Icons.Rounded.FileDownload, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        exportFileLauncher.launch(state.activeTab?.name ?: "index.html")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Project ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderZip, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val name = PathSecurity.sanitizeFileName(state.project?.name ?: "project")
                                        exportZipLauncher.launch("$name.zip")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share Project ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        scope.launch {
                                            val zipFile = viewModel.exportZipForShare() ?: return@launch
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                zipFile
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/zip"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share HTML Studio Project"))
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add Multi-Cursor Below") },
                                    leadingIcon = { Icon(Icons.Rounded.Code, null) },
                                    enabled = state.activeEngine == EditorEngineType.CM6,
                                    onClick = { showOverflowMenu = false; viewModel.sendEditorCommand(EditorCommand.AddCursorBelow) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
                }
            }

            if (state.hasRecoveryDrafts && !state.isFullscreenPreview) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(0.75.dp, Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Found ${state.recoveryCount} unsaved recovery draft(s).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF78350F),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::dismissRecoveryDrafts) {
                            Text("Discard", color = Color(0xFF92400E))
                        }
                        Button(onClick = viewModel::restoreRecoveryDrafts) { Text("Restore") }
                    }
                }
            }

            val showGlobalCdnBanner = state.externalCdnNotice != null &&
                (state.isFullscreenPreview || state.activePane == IdePaneTab.PREVIEW)
            if (showGlobalCdnBanner) {
                val extraCount = (state.externalCdnHosts.size - 4).coerceAtLeast(0)
                Surface(
                    color = Color(0xFFE0F2FE),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "External CDN (${state.externalCdnNotice}${if (extraCount > 0) " +$extraCount more" else ""}) — internet required for external resources.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF0C4A6E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            val bannerMsg = state.errorMessage ?: state.toastMessage
            if (bannerMsg != null) {
                Surface(
                    color = if (state.errorMessage != null) Color(0xFFFEE2E2) else Color(0xFFEFF6FF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.clearBanner() }
                ) {
                    Text(
                        text = bannerMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.errorMessage != null) Color(0xFF991B1B) else Color(0xFF1E3A8A),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Flush VS Code / browser-style editor tab rail
            if (state.tabs.isNotEmpty() && !state.isFullscreenPreview) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 6.dp, end = 8.dp, top = 4.dp)
                    ) {
                        state.tabs.forEachIndexed { idx, tab ->
                            val active = tab.relativePath == state.activeTabPath
                            var tabMenuOpen by remember(tab.relativePath) { mutableStateOf(false) }
                            val dotColor = remember(tab.language) { tabLanguageDotColor(tab.language) }
                            Surface(
                                onClick = { viewModel.openFile(tab.relativePath) },
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                                color = if (active) Color.White else Color.Transparent,
                                border = if (active) BorderStroke(0.75.dp, Color(0xFFE2E8F0)) else null,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Box {
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .align(Alignment.TopCenter)
                                                    .background(glass.accentColor)
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (tab.isDirty) StatusWarning else dotColor)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = tab.name,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) Color(0xFF0F172A) else Color(0xFF475569),
                                            maxLines = 1
                                        )
                                        if (active) {
                                            Box {
                                                IconButton(
                                                    onClick = { tabMenuOpen = true },
                                                    modifier = Modifier.testTag("tab_options_${tab.name}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.MoreVert,
                                                        contentDescription = "Tab actions",
                                                        tint = Color(0xFF64748B),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                DropdownMenu(expanded = tabMenuOpen, onDismissRequest = { tabMenuOpen = false }) {
                                                    DropdownMenuItem(
                                                        text = { Text("Move Left") },
                                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowLeft, null) },
                                                        enabled = idx > 0,
                                                        onClick = { tabMenuOpen = false; viewModel.moveTab(tab.relativePath, -1) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Move Right") },
                                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowRight, null) },
                                                        enabled = idx < state.tabs.lastIndex,
                                                        onClick = { tabMenuOpen = false; viewModel.moveTab(tab.relativePath, 1) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Rename…") },
                                                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                                                        onClick = { tabMenuOpen = false; renameTabTarget = tab.relativePath }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Save As Copy…") },
                                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                                        onClick = { tabMenuOpen = false; showSaveAsDialog = true }
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.closeTab(tab.relativePath) },
                                            modifier = Modifier.testTag("close_tab_${tab.name}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Close tab",
                                                tint = Color(0xFF64748B),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            onClick = { showExplorerSheet = true },
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(bottom = 2.dp)
                                .testTag("tab_bar_open_explorer")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Open or create file",
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Files",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = glass.accentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
                }
            }

            // Main Adaptive Workspace using single keep-alive PreviewWebView
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 700.dp && !state.isFullscreenPreview

                if (state.isFullscreenPreview) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        sharedPreview(true)
                        Surface(
                            onClick = viewModel::toggleFullscreenPreview,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen preview",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(splitFraction.coerceIn(0.28f, 0.72f))
                                .fillMaxHeight()
                        ) {
                            CodeEditorPane(
                                state = state,
                                settings = settings,
                                showFindBar = showFindBar,
                                onToggleFindBar = { showFindBar = !showFindBar },
                                onOpenColorPicker = requestSmartColorPicker,
                                onEmmetNotFound = { showEmmetGuideDialog = true },
                                ctrlArmed = ctrlArmed,
                                altArmed = altArmed,
                                onToggleCtrl = { ctrlArmed = !ctrlArmed; if (ctrlArmed) altArmed = false },
                                onToggleAlt = { altArmed = !altArmed; if (altArmed) ctrlArmed = false },
                                onStickyShortcut = handleStickyShortcut,
                                viewModel = viewModel,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val totalWidthDp = this@BoxWithConstraints.maxWidth
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(14.dp)
                                .fillMaxHeight()
                                .pointerInput(totalWidthDp) {
                                    val totalPx = totalWidthDp.toPx().coerceAtLeast(1f)
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        splitFraction = (splitFraction + dragAmount / totalPx).coerceIn(0.28f, 0.72f)
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFCBD5E1))
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight((1f - splitFraction).coerceIn(0.28f, 0.72f))
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp)
                                ) {
                                    IdePanePill("Preview", state.activePane != IdePaneTab.CONSOLE && state.activePane != IdePaneTab.CHECKS, { viewModel.setActivePane(IdePaneTab.PREVIEW) })
                                    IdePanePill("Console (${state.consoleLogs.size})", state.activePane == IdePaneTab.CONSOLE, { viewModel.setActivePane(IdePaneTab.CONSOLE) })
                                    IdePanePill("Checks (${state.diagnostics.size})", state.activePane == IdePaneTab.CHECKS, { viewModel.setActivePane(IdePaneTab.CHECKS) })
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { showViewportDialog = true }) {
                                        Icon(Icons.Rounded.Devices, contentDescription = "Viewport presets", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = viewModel::triggerPreviewRefresh) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh preview", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = viewModel::toggleFullscreenPreview) {
                                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen preview", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
                            }
                            val showPreviewWide = state.activePane != IdePaneTab.CONSOLE && state.activePane != IdePaneTab.CHECKS
                            if (showPreviewWide && state.externalCdnNotice != null && !showGlobalCdnBanner) {
                                val extraCount = (state.externalCdnHosts.size - 4).coerceAtLeast(0)
                                Surface(
                                    color = Color(0xFFE0F2FE),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "External CDN (${state.externalCdnNotice}${if (extraCount > 0) " +$extraCount more" else ""}) — internet required for external resources.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF0C4A6E),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (showPreviewWide) 2f else 0f)
                                        .alpha(if (showPreviewWide) 1f else 0f)
                                ) {
                                    sharedPreview(showPreviewWide)
                                }
                                when (state.activePane) {
                                    IdePaneTab.CONSOLE -> ConsolePanel(
                                        logs = state.consoleLogs,
                                        onClear = viewModel::clearConsole,
                                        onReloadPreview = {
                                            viewModel.triggerPreviewRefresh()
                                            viewModel.setActivePane(IdePaneTab.PREVIEW)
                                        },
                                        replInput = state.replInput,
                                        hasHistory = state.replHistory.isNotEmpty(),
                                        onReplInputChange = viewModel::updateReplInput,
                                        onReplSubmit = { viewModel.submitReplCommand() },
                                        onHistoryNavigate = viewModel::navigateReplHistory,
                                        modifier = Modifier.fillMaxSize().zIndex(3f)
                                    )
                                    IdePaneTab.CHECKS -> DiagnosticsPanel(
                                        diagnostics = state.diagnostics,
                                        onRefresh = viewModel::runDiagnostics,
                                        onJumpToItem = viewModel::jumpToDiagnostic,
                                        modifier = Modifier.fillMaxSize().zIndex(3f)
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp)
                            ) {
                                IdePanePill("Code", state.activePane == IdePaneTab.CODE, { viewModel.setActivePane(IdePaneTab.CODE) }, Icons.Rounded.Code)
                                IdePanePill("Preview", state.activePane == IdePaneTab.PREVIEW, { viewModel.setActivePane(IdePaneTab.PREVIEW) }, Icons.Rounded.PlayArrow)
                                IdePanePill(
                                    "Console${if (state.consoleLogs.isNotEmpty()) " (${state.consoleLogs.size})" else ""}",
                                    state.activePane == IdePaneTab.CONSOLE,
                                    { viewModel.setActivePane(IdePaneTab.CONSOLE) },
                                    Icons.Rounded.BugReport
                                )
                                IdePanePill(
                                    "Checks${if (state.diagnostics.isNotEmpty()) " (${state.diagnostics.size})" else ""}",
                                    state.activePane == IdePaneTab.CHECKS,
                                    { viewModel.setActivePane(IdePaneTab.CHECKS) },
                                    Icons.Rounded.Verified
                                )
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val showPreviewCompact = state.activePane == IdePaneTab.PREVIEW
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (showPreviewCompact) 2f else 0f)
                                    .alpha(if (showPreviewCompact) 1f else 0f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC))
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        GlassBadge(text = state.viewportPreset.label, accent = glass.accentColor)
                                        Text(
                                            text = state.activePreviewEntry,
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF475569),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { showViewportDialog = true }) {
                                            Icon(Icons.Rounded.Devices, contentDescription = "Viewport presets", tint = Color(0xFF0F172A))
                                        }
                                        IconButton(onClick = viewModel::triggerPreviewRefresh) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh preview", tint = Color(0xFF0F172A))
                                        }
                                        IconButton(onClick = viewModel::toggleFullscreenPreview) {
                                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen preview", tint = Color(0xFF0F172A))
                                        }
                                    }
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    sharedPreview(showPreviewCompact)
                                }
                            }
                            when (state.activePane) {
                                IdePaneTab.CODE -> CodeEditorPane(
                                    state = state,
                                    settings = settings,
                                    showFindBar = showFindBar,
                                    onToggleFindBar = { showFindBar = !showFindBar },
                                    onOpenColorPicker = requestSmartColorPicker,
                                    onEmmetNotFound = { showEmmetGuideDialog = true },
                                    ctrlArmed = ctrlArmed,
                                    altArmed = altArmed,
                                    onToggleCtrl = { ctrlArmed = !ctrlArmed; if (ctrlArmed) altArmed = false },
                                    onToggleAlt = { altArmed = !altArmed; if (altArmed) ctrlArmed = false },
                                    onStickyShortcut = handleStickyShortcut,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize().zIndex(3f)
                                )
                                IdePaneTab.CONSOLE -> ConsolePanel(
                                    logs = state.consoleLogs,
                                    onClear = viewModel::clearConsole,
                                    onReloadPreview = {
                                        viewModel.triggerPreviewRefresh()
                                        viewModel.setActivePane(IdePaneTab.PREVIEW)
                                    },
                                    replInput = state.replInput,
                                    hasHistory = state.replHistory.isNotEmpty(),
                                    onReplInputChange = viewModel::updateReplInput,
                                    onReplSubmit = { viewModel.submitReplCommand() },
                                    onHistoryNavigate = viewModel::navigateReplHistory,
                                    modifier = Modifier.fillMaxSize().zIndex(3f)
                                )
                                IdePaneTab.CHECKS -> DiagnosticsPanel(
                                    diagnostics = state.diagnostics,
                                    onRefresh = viewModel::runDiagnostics,
                                    onJumpToItem = viewModel::jumpToDiagnostic,
                                    modifier = Modifier.fillMaxSize().zIndex(3f)
                                )
                                IdePaneTab.PREVIEW -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExplorerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExplorerSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            contentColor = Color(0xFF0F172A)
        ) {
            FileExplorerContent(
                projectRoot = viewModel.projectRootFile(),
                files = state.files,
                activeTabPath = state.activeTabPath,
                dirtyPaths = state.tabs.filter { it.isDirty }.map { it.relativePath }.toSet(),
                onOpenFile = { path ->
                    showExplorerSheet = false
                    viewModel.openFile(path)
                },
                onCreateFile = viewModel::createNewFile,
                onCreateFolder = viewModel::createNewFolder,
                onRenameOrMove = viewModel::renameOrMoveEntry,
                onCopy = viewModel::copyEntry,
                onDelete = viewModel::deleteEntry,
                onDeleteMultiple = viewModel::deleteEntries,
                onPickImageAsset = { folder ->
                    pendingAssetFolder = folder
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickGenericAsset = { folder ->
                    pendingAssetFolder = folder
                    assetFilePicker.launch(arrayOf("*/*"))
                }
            )
        }
    }

    state.pendingAssetConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = viewModel::dismissAssetConflict,
            title = { Text("Asset Already Exists") },
            text = {
                Text("\"${conflict.existingPath}\" already exists in this project. Do you want to replace it or keep both as \"${conflict.suggestedName}\"?")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::resolveAssetConflictKeepBoth) {
                        Text("Keep Both")
                    }
                    Button(onClick = viewModel::resolveAssetConflictReplace) {
                        Text("Replace")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissAssetConflict) {
                    Text("Cancel")
                }
            }
        )
    }

    LaunchedEffect(state.activeTab, showSaveAsDialog) {
        if (showSaveAsDialog && state.activeTab == null) {
            showSaveAsDialog = false
        }
    }

    if (showSaveAsDialog) {
        state.activeTab?.let { tab ->
            val dot = tab.relativePath.lastIndexOf('.')
            val defaultCopy = if (dot > 0) {
                "${tab.relativePath.substring(0, dot)}_copy${tab.relativePath.substring(dot)}"
            } else "${tab.relativePath}_copy"
            TextInputDialog(
                title = "Save As Copy",
                initialValue = defaultCopy,
                confirmLabel = "Save Copy",
                onDismiss = { showSaveAsDialog = false },
                onConfirm = { dst ->
                    showSaveAsDialog = false
                    viewModel.saveActiveTabAsCopy(dst)
                }
            )
        }
    }

    renameTabTarget?.let { path ->
        TextInputDialog(
            title = "Rename or Move File",
            initialValue = path,
            confirmLabel = "Apply",
            onDismiss = { renameTabTarget = null },
            onConfirm = { next ->
                renameTabTarget = null
                viewModel.renameOrMoveEntry(path, next)
            }
        )
    }

    if (showViewportDialog) {
        ViewportPresetDialog(
            current = state.viewportPreset,
            customW = state.customWidthDp,
            customH = state.customHeightDp,
            onDismiss = { showViewportDialog = false },
            onSelect = { preset ->
                viewModel.setViewportPreset(preset)
                showViewportDialog = false
            },
            onCustom = { w, h ->
                viewModel.setCustomViewport(w, h)
                showViewportDialog = false
            }
        )
    }

    if (showUnsavedExitDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedExitDialog = false },
            title = { Text("Unsaved Changes") },
            text = { Text("Save your changes before leaving the workspace?") },
            confirmButton = {
                Button(onClick = {
                    showUnsavedExitDialog = false
                    viewModel.saveAllFilesAndWait(onNavigateBack)
                }) { Text("Save & Exit") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUnsavedExitDialog = false
                    onNavigateBack()
                }) { Text("Discard") }
            }
        )
    }

    if (showGoToLineDialog) {
        var lineStr by remember { mutableStateOf((state.activeTab?.cursorLine ?: 1).toString()) }
        AlertDialog(
            onDismissRequest = { showGoToLineDialog = false },
            title = { Text("Go to Line") },
            text = {
                OutlinedTextField(
                    value = lineStr,
                    onValueChange = { lineStr = it.filter(Char::isDigit) },
                    label = { Text("Line number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            val target = lineStr.toIntOrNull() ?: 1
                            showGoToLineDialog = false
                            viewModel.sendEditorCommand(EditorCommand.GoToLine(target))
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = lineStr.toIntOrNull() ?: 1
                    showGoToLineDialog = false
                    viewModel.sendEditorCommand(EditorCommand.GoToLine(target))
                }) { Text("Jump") }
            },
            dismissButton = {
                TextButton(onClick = { showGoToLineDialog = false }) { Text("Cancel") }
            }
        )
    }

    state.pendingColorTarget?.let { target ->
        ColorPickerDialog(
            initialHex = target.initialHex,
            initialFormatMode = target.formatMode,
            isReplacing = target.canReplaceInPlace,
            onDismiss = viewModel::dismissColorPicker,
            onInsert = viewModel::applyPickedColor
        )
    }

    if (showEmmetGuideDialog) {
        val indentUnit = if (settings.useTabs) "\t" else " ".repeat(settings.tabSize.coerceIn(2, 8))
        EmmetGuideDialog(
            language = state.activeTab?.language ?: "html",
            indentUnit = indentUnit,
            onDismiss = { showEmmetGuideDialog = false },
            onInsertExpanded = { expanded, offset ->
                viewModel.sendEditorCommand(EditorCommand.InsertText(expanded, offset))
            }
        )
    }
}

@Composable
private fun CodeEditorPane(
    state: com.example.ui.viewmodel.IdeUiState,
    settings: StudioSettings,
    showFindBar: Boolean,
    onToggleFindBar: () -> Unit,
    onOpenColorPicker: () -> Unit,
    onEmmetNotFound: () -> Unit,
    ctrlArmed: Boolean,
    altArmed: Boolean,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onStickyShortcut: (String, Boolean, Boolean, Boolean) -> Unit,
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val activeTab = state.activeTab
    val findQuery = state.findQuery
    val replaceText = state.replaceText
    val caseSensitive = state.caseSensitive

    LaunchedEffect(showFindBar, findQuery, caseSensitive, state.loadVersion) {
        if (showFindBar) {
            if (findQuery.isEmpty()) {
                viewModel.onFindStatsChanged(0, 0)
            } else {
                viewModel.sendEditorCommand(EditorCommand.RefreshFindStats(findQuery, caseSensitive))
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth().background(Color.White)) {
        if (activeTab == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().background(Color.White).padding(24.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("No file open", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                        Text("Open the file explorer to select or create a file.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))
                    }
                }
            }
        } else {
            EditorTopActionBar(
                onUndo = { viewModel.sendEditorCommand(EditorCommand.Undo) },
                onRedo = { viewModel.sendEditorCommand(EditorCommand.Redo) },
                onFind = onToggleFindBar,
                onFormat = viewModel::formatActiveFile,
                onExpandEmmet = { viewModel.sendEditorCommand(EditorCommand.ExpandEmmet) },
                onOpenColorPicker = onOpenColorPicker,
                onToggleComment = {
                    if (ctrlArmed || altArmed) {
                        onStickyShortcut("/", ctrlArmed, altArmed, false)
                    } else {
                        viewModel.sendEditorCommand(EditorCommand.ToggleComment)
                    }
                },
                language = activeTab.language
            )
            CodeMirrorView(
                content = activeTab.content,
                language = activeTab.language,
                loadVersion = state.loadVersion,
                isDark = false,
                accentHex = glass.accentHex,
                settings = settings,
                commands = viewModel.commands,
                onContentChanged = viewModel::onEditorContentChanged,
                onCursorChanged = viewModel::onCursorChanged,
                fileKey = activeTab.relativePath,
                pendingGoToLine = state.pendingGoToLine,
                onGoToLineConsumed = viewModel::consumePendingGoToLine,
                onEmmetNotFound = onEmmetNotFound,
                onEngineChanged = viewModel::onEngineChanged,
                onFindStatsChanged = viewModel::onFindStatsChanged,
                onColorTokenDetected = { token, docFrom, docTo ->
                    viewModel.onColorTokenDetected(token, docFrom, docTo, glass.accentHex)
                },
                onContentFlushed = viewModel::onContentFlushed,
                ctrlArmed = ctrlArmed,
                altArmed = altArmed,
                onStickyShortcut = onStickyShortcut,
                modifier = Modifier.weight(1f).fillMaxWidth().background(Color.White)
            )
            if (showFindBar) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(0.75.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val lightFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedBorderColor = glass.accentColor,
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        cursorColor = glass.accentColor,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = viewModel::updateFindQuery,
                                placeholder = { Text("Find…", color = Color(0xFF64748B)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "next"))
                                    }
                                ),
                                colors = lightFieldColors,
                                modifier = Modifier.weight(1f).testTag("find_query_input")
                            )
                            Surface(
                                onClick = viewModel::toggleCaseSensitive,
                                shape = RoundedCornerShape(8.dp),
                                color = if (caseSensitive) glass.accentColor.copy(alpha = 0.16f) else Color.White,
                                border = BorderStroke(1.dp, if (caseSensitive) glass.accentColor else Color(0xFFCBD5E1)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("find_case_sensitive_toggle")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Aa",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (caseSensitive) glass.accentColor else Color(0xFF475569)
                                    )
                                }
                            }
                            if (findQuery.isNotEmpty()) {
                                Text(
                                    text = "${state.findMatchCurrent}/${state.findMatchTotal}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.findMatchTotal == 0) Color(0xFFDC2626) else Color(0xFF475569),
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .testTag("find_match_counter")
                                )
                            }
                            IconButton(onClick = {
                                viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "prev"))
                            }) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match", tint = Color(0xFF0F172A))
                            }
                            IconButton(onClick = {
                                viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "next"))
                            }) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match", tint = Color(0xFF0F172A))
                            }
                            IconButton(onClick = onToggleFindBar) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close find bar", tint = Color(0xFF475569))
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = replaceText,
                                onValueChange = viewModel::updateReplaceText,
                                placeholder = { Text("Replace with…", color = Color(0xFF64748B)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "replace"))
                                    }
                                ),
                                colors = lightFieldColors,
                                modifier = Modifier.weight(1f).testTag("replace_query_input")
                            )
                            TextButton(onClick = {
                                viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "replace"))
                            }) {
                                Text("Replace", color = glass.accentColor)
                            }
                            TextButton(onClick = {
                                viewModel.sendEditorCommand(EditorCommand.FindQuery(findQuery, replaceText, caseSensitive, "replaceAll"))
                            }) {
                                Text("All", color = glass.accentColor)
                            }
                        }
                    }
                }
            }
            // Minimal monospace IDE status bar with top hairline
            HorizontalDivider(thickness = 0.75.dp, color = Color(0xFFE2E8F0))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.activeEngine.badge,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.activeEngine == EditorEngineType.CM6) Color(0xFF0369A1) else Color(0xFFB45309),
                        modifier = Modifier.testTag("editor_engine_badge")
                    )
                    if (ctrlArmed || altArmed) {
                        Text(
                            text = if (ctrlArmed) "CTRL+" else "ALT+",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentColor,
                            modifier = Modifier.testTag("editor_modifier_status")
                        )
                    }
                    Text(
                        text = "• ${activeTab.language.uppercase()} • Ln ${activeTab.cursorLine}, Col ${activeTab.cursorCol}${if (activeTab.selectionCount > 1) " • ${activeTab.selectionCount} cursors" else ""}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569)
                    )
                }
                Text(
                    text = if (activeTab.isDirty) "Modified" else "Clean",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeTab.isDirty) StatusWarning else Color(0xFF64748B)
                )
            }
            EditorBottomCodingBar(
                onInsert = { text, offset -> viewModel.sendEditorCommand(EditorCommand.InsertText(text, offset)) },
                onMoveCursor = { delta -> viewModel.sendEditorCommand(EditorCommand.MoveCursor(delta)) },
                language = activeTab.language,
                tabSize = settings.tabSize,
                useTabs = settings.useTabs,
                ctrlArmed = ctrlArmed,
                altArmed = altArmed,
                onToggleCtrl = onToggleCtrl,
                onToggleAlt = onToggleAlt
            )
        }
    }
}

private fun tabLanguageDotColor(language: String): Color = when (language.lowercase()) {
    "html", "htm" -> BadgeHtml
    "css" -> BadgeCss
    "js", "mjs", "javascript" -> BadgeJs
    "json" -> BadgeJson
    "md", "markdown" -> BadgeMd
    else -> BadgeAsset
}

@Composable
private fun IdePanePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val glass = LocalGlassConfig.current
    val contentColor = if (selected) glass.accentColor else Color(0xFF475569)
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("ide_pane_${label.substringBefore(' ').lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = contentColor, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) glass.accentColor else Color.Transparent)
        )
    }
}

@Composable
private fun ViewportPresetDialog(
    current: ViewportPreset,
    customW: Int,
    customH: Int,
    onDismiss: () -> Unit,
    onSelect: (ViewportPreset) -> Unit,
    onCustom: (Int, Int) -> Unit
) {
    var widthStr by remember { mutableStateOf(customW.toString()) }
    var heightStr by remember { mutableStateOf(customH.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preview Viewport") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ViewportPreset.FULL, ViewportPreset.MOBILE, ViewportPreset.TABLET, ViewportPreset.DESKTOP).forEach { preset ->
                    TextButton(
                        onClick = { onSelect(preset) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (preset == current) "● ${preset.label}" else preset.label,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = widthStr,
                        onValueChange = { widthStr = it.filter(Char::isDigit) },
                        label = { Text("Width (dp)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.filter(Char::isDigit) },
                        label = { Text("Height (dp)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val w = widthStr.toIntOrNull() ?: customW
                val h = heightStr.toIntOrNull() ?: customH
                onCustom(w, h)
            }) { Text("Apply Custom") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
