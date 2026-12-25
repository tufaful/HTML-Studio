package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.ProjectEntity
import com.example.data.db.RecentFileEntity
import com.example.data.model.AccentPreset
import com.example.data.model.AppThemeMode
import com.example.data.model.ProjectMode
import com.example.data.model.ProjectTemplates
import com.example.data.model.StorageStats
import com.example.data.model.TemplateSpec
import com.example.data.prefs.StudioPreferences
import com.example.data.prefs.StudioSettings
import com.example.data.repo.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class StudioUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val recentFiles: List<RecentFileEntity> = emptyList(),
    val searchQuery: String = "",
    val storageStats: StorageStats = StorageStats(),
    val selectedTemplateCategory: String = "All",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
)

class StudioViewModel(
    private val repository: ProjectRepository,
    private val preferences: StudioPreferences
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("All")
    private val _storageStats = MutableStateFlow(StorageStats())
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    val settings: StateFlow<StudioSettings> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioSettings()
    )

    val templates: List<TemplateSpec> = ProjectTemplates.all

    val uiState: StateFlow<StudioUiState> = combine(
        repository.projects,
        repository.recentFiles,
        _searchQuery,
        _selectedCategory,
        _storageStats
    ) { projects, recent, query, cat, stats ->
        val filtered = if (query.isBlank()) projects else {
            projects.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
            }
        }
        StudioUiState(
            projects = filtered,
            recentFiles = recent,
            searchQuery = query,
            storageStats = stats,
            selectedTemplateCategory = cat
        )
    }.combine(_statusMessage) { state, msg ->
        state.copy(statusMessage = msg)
    }.combine(_errorMessage) { state, err ->
        state.copy(errorMessage = err)
    }.combine(_isBusy) { state, busy ->
        state.copy(isBusy = busy)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedWelcomeProjectIfEmpty()
            refreshStorageStats()
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun selectTemplateCategory(category: String) {
        _selectedCategory.value = category
    }

    fun clearBanner() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.computeStorageStats()
        }
    }

    fun clearExportCache() {
        viewModelScope.launch {
            repository.clearExportCache()
            refreshStorageStats()
            _statusMessage.value = "Export cache cleared."
        }
    }

    fun createProject(name: String, mode: ProjectMode, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                _isBusy.value = true
                repository.createBlankProject(name, mode)
            }.onSuccess { entity ->
                refreshStorageStats()
                onCreated(entity.id)
            }.onFailure {
                _errorMessage.value = it.message ?: "Failed to create project."
            }
            _isBusy.value = false
        }
    }

    fun createFromTemplate(template: TemplateSpec, customName: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                _isBusy.value = true
                repository.createProjectFromTemplate(customName.ifBlank { template.title }, template)
            }.onSuccess { entity ->
                refreshStorageStats()
                onCreated(entity.id)
            }.onFailure {
                _errorMessage.value = it.message ?: "Failed to create project from template."
            }
            _isBusy.value = false
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch {
            runCatching {
                repository.renameProject(projectId, newName)
            }.onSuccess {
                _statusMessage.value = "Project renamed."
            }.onFailure {
                _errorMessage.value = it.message ?: "Rename failed."
            }
        }
    }

    fun duplicateProject(projectId: String, newName: String) {
        viewModelScope.launch {
            runCatching {
                repository.duplicateProjectAs(projectId, newName)
            }.onSuccess {
                refreshStorageStats()
                _statusMessage.value = "Project duplicated."
            }.onFailure {
                _errorMessage.value = it.message ?: "Duplicate failed."
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteProject(projectId)
            }.onSuccess {
                refreshStorageStats()
                _statusMessage.value = "Project deleted."
            }.onFailure {
                _errorMessage.value = it.message ?: "Delete failed."
            }
        }
    }

    fun importHtml(uri: Uri, onImported: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                repository.importHtmlFromUri(uri)
            }.onSuccess { entity ->
                refreshStorageStats()
                _statusMessage.value = "Imported ${entity.name}"
                onImported(entity.id)
            }.onFailure {
                _errorMessage.value = it.message ?: "Could not import HTML file."
            }
            _isBusy.value = false
        }
    }

    fun importZip(uri: Uri, onImported: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                repository.importZipFromUri(uri)
            }.onSuccess { entity ->
                refreshStorageStats()
                _statusMessage.value = "Extracted ${entity.name}"
                onImported(entity.id)
            }.onFailure {
                _errorMessage.value = it.message ?: "Could not safely extract ZIP archive."
            }
            _isBusy.value = false
        }
    }

    fun exportProjectZipToUri(projectId: String, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.exportZipToUri(projectId, uri)
            }.onSuccess {
                _statusMessage.value = "Project exported as ZIP."
            }.onFailure {
                _errorMessage.value = it.message ?: "ZIP export failed."
            }
        }
    }

    suspend fun exportZipForShare(project: ProjectEntity): File? {
        return runCatching { repository.exportProjectZipToCache(project) }
            .onFailure { _errorMessage.value = it.message ?: "Could not prepare ZIP for sharing." }
            .getOrNull()
    }

    // Settings updates
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { preferences.updateThemeMode(mode) }
    fun setAccent(preset: AccentPreset) = viewModelScope.launch { preferences.updateAccent(preset) }
    fun setGlassTransparency(value: Float) = viewModelScope.launch { preferences.updateGlassTransparency(value) }
    fun setFontSize(size: Int) = viewModelScope.launch { preferences.updateEditorFontSize(size) }
    fun setTabSize(size: Int) = viewModelScope.launch { preferences.updateTabSize(size) }
    fun setUseTabs(value: Boolean) = viewModelScope.launch { preferences.updateUseTabs(value) }
    fun setWordWrap(value: Boolean) = viewModelScope.launch { preferences.updateWordWrap(value) }
    fun setShowLineNumbers(value: Boolean) = viewModelScope.launch { preferences.updateShowLineNumbers(value) }
    fun setAutoSave(value: Boolean) = viewModelScope.launch { preferences.updateAutoSave(value) }
    fun setAutoFormat(value: Boolean) = viewModelScope.launch { preferences.updateAutoFormatOnSave(value) }
    fun setLivePreviewAuto(value: Boolean) = viewModelScope.launch { preferences.updateLivePreviewAutoRefresh(value) }
    fun setPreviewDebounce(ms: Int) = viewModelScope.launch { preferences.updatePreviewDebounce(ms) }
    fun setAllowExternalCdn(value: Boolean) = viewModelScope.launch { preferences.updateAllowExternalCdn(value) }

    class Factory(
        private val repository: ProjectRepository,
        private val preferences: StudioPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioViewModel(repository, preferences) as T
        }
    }
}
