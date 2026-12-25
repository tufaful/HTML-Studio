package com.example.ui.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import com.example.data.model.ProjectMode
import com.example.data.security.PathSecurity
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IdeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.StatusError
import com.example.ui.viewmodel.IdeViewModel
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.net.URLEncoder

object Routes {
    const val DASHBOARD = "dashboard"
    const val TEMPLATES = "templates"
    const val SETTINGS = "settings"
    const val IDE = "ide/{projectId}?file={file}"
    fun ideRoute(projectId: String, initialFile: String? = null): String {
        val enc = initialFile?.let { URLEncoder.encode(it, "UTF-8") } ?: ""
        return "ide/$projectId?file=$enc"
    }
}

private data class TopDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopDest(Routes.DASHBOARD, "Studio", Icons.Rounded.Home, Icons.Outlined.Home),
    TopDest(Routes.TEMPLATES, "Templates", Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
    TopDest(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun HtmlStudioApp(container: AppContainer) {
    val studioVm: StudioViewModel = viewModel(
        factory = StudioViewModel.Factory(container.repository, container.preferences)
    )
    val settings by studioVm.settings.collectAsStateWithLifecycle()
    val studioState by studioVm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DASHBOARD
    val isInIde = currentRoute.startsWith("ide/")

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportProjectId by remember { mutableStateOf<String?>(null) }

    // SAF launchers on dashboard
    val importHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            studioVm.importHtml(uri) { id ->
                navController.navigate(Routes.ideRoute(id))
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            studioVm.importZip(uri) { id ->
                navController.navigate(Routes.ideRoute(id))
            }
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val pid = exportProjectId
        if (uri != null && pid != null) {
            studioVm.exportProjectZipToUri(pid, uri)
        }
        exportProjectId = null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isInIde
        val glass = LocalGlassConfig.current

        LiquidGlassBackdrop(showArtwork = !isInIde) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    Surface(
                        color = glass.cardFill.copy(alpha = (glass.transparency + 0.08f).coerceAtMost(0.95f)),
                        border = BorderStroke(0.75.dp, glass.cardRimTop.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRail(
                            containerColor = Color.Transparent,
                            modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                        ) {
                            TOP_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .let { if (!isInIde) it.statusBarsPadding() else it }
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                uiState = studioState,
                                onSearchChange = studioVm::updateSearch,
                                onOpenProject = { id -> navController.navigate(Routes.ideRoute(id)) },
                                onOpenRecentFile = { pid, file -> navController.navigate(Routes.ideRoute(pid, file)) },
                                onCreateProject = { name, mode ->
                                    studioVm.createProject(name, mode) { id ->
                                        navController.navigate(Routes.ideRoute(id))
                                    }
                                },
                                onQuickScratch = {
                                    studioVm.createProject("Quick Scratch", ProjectMode.SINGLE_FILE) { id ->
                                        navController.navigate(Routes.ideRoute(id))
                                    }
                                },
                                onImportHtml = {
                                    importHtmlLauncher.launch(arrayOf("text/html", "text/plain", "*/*"))
                                },
                                onImportZip = {
                                    importZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                },
                                onBrowseTemplates = {
                                    navController.navigate(Routes.TEMPLATES) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onRenameProject = studioVm::renameProject,
                                onDuplicateProject = studioVm::duplicateProject,
                                onExportZip = { project ->
                                    exportProjectId = project.id
                                    val safe = PathSecurity.sanitizeFileName(project.name)
                                    exportZipLauncher.launch("$safe.zip")
                                },
                                onShareZip = { project ->
                                    scope.launch {
                                        val file = studioVm.exportZipForShare(project) ?: return@launch
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/zip"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Project ZIP"))
                                    }
                                },
                                onDeleteProject = studioVm::deleteProject
                            )
                        }

                        composable(Routes.TEMPLATES) {
                            TemplatesScreen(
                                templates = studioVm.templates,
                                selectedCategory = studioState.selectedTemplateCategory,
                                onSelectCategory = studioVm::selectTemplateCategory,
                                onCreateFromTemplate = { tpl, name ->
                                    studioVm.createFromTemplate(tpl, name) { id ->
                                        navController.navigate(Routes.ideRoute(id))
                                    }
                                }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                storageStats = studioState.storageStats,
                                onThemeMode = studioVm::setThemeMode,
                                onAccent = studioVm::setAccent,
                                onTransparency = studioVm::setGlassTransparency,
                                onFontSize = studioVm::setFontSize,
                                onTabSize = studioVm::setTabSize,
                                onUseTabs = studioVm::setUseTabs,
                                onWordWrap = studioVm::setWordWrap,
                                onShowLineNumbers = studioVm::setShowLineNumbers,
                                onAutoSave = studioVm::setAutoSave,
                                onAutoFormat = studioVm::setAutoFormat,
                                onLivePreviewAuto = studioVm::setLivePreviewAuto,
                                onPreviewDebounce = studioVm::setPreviewDebounce,
                                onAllowExternalCdn = studioVm::setAllowExternalCdn,
                                onClearCache = studioVm::clearExportCache
                            )
                        }

                        composable(
                            route = Routes.IDE,
                            arguments = listOf(
                                navArgument("projectId") { type = NavType.StringType },
                                navArgument("file") { type = NavType.StringType; defaultValue = "" }
                            )
                        ) { entry ->
                            val projectId = entry.arguments?.getString("projectId") ?: return@composable
                            val rawFile = entry.arguments?.getString("file").orEmpty()
                            val decodedFile = remember(rawFile) {
                                if (rawFile.isBlank()) null else runCatching { URLDecoder.decode(rawFile, "UTF-8") }.getOrNull()
                            }
                            val ideVm: IdeViewModel = viewModel(
                                key = "ide_$projectId",
                                factory = IdeViewModel.Factory(projectId, container.repository, decodedFile)
                            )
                            androidx.compose.runtime.LaunchedEffect(decodedFile) {
                                if (!decodedFile.isNullOrBlank() && ideVm.uiState.value.files.isNotEmpty()) {
                                    ideVm.openFile(decodedFile)
                                }
                            }
                            IdeScreen(
                                viewModel = ideVm,
                                settings = settings,
                                onAdjustFontSize = { delta ->
                                    studioVm.setFontSize((settings.editorFontSize + delta).coerceIn(10, 26))
                                },
                                onNavigateBack = {
                                    studioVm.refreshStorageStats()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // Status / error floating toast above bottom nav
                    val banner = studioState.errorMessage ?: studioState.statusMessage
                    if (banner != null && !isInIde) {
                        Surface(
                            color = if (studioState.errorMessage != null) StatusError.copy(alpha = 0.90f) else glass.cardFill.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, glass.cardRimTop),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (useNavRail) 20.dp else 94.dp, start = 20.dp, end = 20.dp)
                                .clickable { studioVm.clearBanner() }
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (studioState.errorMessage != null) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Compact Floating Liquid Glass Bottom Navigation Bar
                    if (!useNavRail && !isInIde) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = glass.cardFill.copy(alpha = (glass.transparency + 0.12f).coerceAtMost(0.95f)),
                            border = BorderStroke(1.dp, glass.cardRimTop),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                                .fillMaxWidth()
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                TOP_DESTINATIONS.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(Routes.DASHBOARD) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
