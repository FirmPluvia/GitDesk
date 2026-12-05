package com.gitdrop.app.ui.screen.push

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitdrop.app.data.local.BuiltInFileBrowserRepository
import com.gitdrop.app.data.local.RecentSourceStorage
import com.gitdrop.app.data.local.StagingWorkspaceManager
import com.gitdrop.app.data.local.TokenStorage
import com.gitdrop.app.domain.model.BrowserEntry
import com.gitdrop.app.domain.model.FileSortOrder
import com.gitdrop.app.domain.model.PickerMode
import com.gitdrop.app.domain.model.PreparedWorkspace
import com.gitdrop.app.domain.model.RecentSourceRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PushUiState(
    val pickerMode: PickerMode = PickerMode.SAF,
    val isPreparing: Boolean = false,
    val errorMessage: String? = null,
    val workspace: PreparedWorkspace? = null,
    // Built-in browser state
    val showBrowserSheet: Boolean = false,
    val browserPath: String = "",
    val browserEntries: List<BrowserEntry> = emptyList(),
    val selectedBrowserPaths: Set<String> = emptySet(),
    val showHiddenFiles: Boolean = true,
    val sortOrder: FileSortOrder = FileSortOrder.NAME_ASC,
    val browserSearchQuery: String = "",
    val isLoadingBrowser: Boolean = false,
    val browserError: String? = null,
    val isRootEnabled: Boolean = false
)

@HiltViewModel
class PushViewModel @Inject constructor(
    private val stagingManager: StagingWorkspaceManager,
    private val browserRepo: BuiltInFileBrowserRepository,
    private val tokenStorage: TokenStorage,
    recentSourceStorage: RecentSourceStorage
) : ViewModel() {

    val recentSources: StateFlow<List<RecentSourceRecord>> = recentSourceStorage.recentSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val internalStoragePath: String = browserRepo.getInternalStoragePath()
    val downloadPath: String = browserRepo.getDownloadPath()

    private val _uiState = MutableStateFlow(
        PushUiState(
            pickerMode = if (tokenStorage.getDefaultPickerMode() == TokenStorage.PICKER_BUILTIN) {
                PickerMode.BUILTIN
            } else {
                PickerMode.SAF
            },
            browserPath = browserRepo.getInternalStoragePath(),
            isRootEnabled = tokenStorage.isRootEnabled()
        )
    )
    val uiState: StateFlow<PushUiState> = _uiState.asStateFlow()

    fun setPickerMode(mode: PickerMode) {
        _uiState.update { it.copy(pickerMode = mode, errorMessage = null) }
    }

    fun onSafTreeSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparing = true, errorMessage = null) }
            stagingManager.prepareFromSafTree(uri).fold(
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws) } },
                onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "读取文件夹失败") } }
            )
        }
    }

    fun onSafArchiveSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparing = true, errorMessage = null) }
            stagingManager.prepareFromSafArchive(uri).fold(
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws) } },
                onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "解压失败") } }
            )
        }
    }

    fun openBuiltInBrowser() {
        val rootEnabled = tokenStorage.isRootEnabled()
        _uiState.update {
            it.copy(
                showBrowserSheet = true,
                selectedBrowserPaths = emptySet(),
                isRootEnabled = rootEnabled
            )
        }
        loadBrowserDirectory(_uiState.value.browserPath)
    }

    fun closeBuiltInBrowser() {
        _uiState.update { it.copy(showBrowserSheet = false) }
    }

    fun loadBrowserDirectory(path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(browserPath = path, isLoadingBrowser = true, browserError = null) }
            val state = _uiState.value
            browserRepo.listDirectory(
                path = path,
                useRoot = state.isRootEnabled,
                showHidden = state.showHiddenFiles,
                sortOrder = state.sortOrder,
                query = state.browserSearchQuery
            ).fold(
                onSuccess = { entries ->
                    _uiState.update { it.copy(browserEntries = entries, isLoadingBrowser = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(browserEntries = emptyList(), isLoadingBrowser = false, browserError = err.message) }
                }
            )
        }
    }

    fun toggleBrowserSelection(path: String) {
        _uiState.update { state ->
            val next = state.selectedBrowserPaths.toMutableSet()
            if (!next.add(path)) next.remove(path)
            state.copy(selectedBrowserPaths = next)
        }
    }

    fun toggleShowHidden() {
        _uiState.update { it.copy(showHiddenFiles = !it.showHiddenFiles) }
        loadBrowserDirectory(_uiState.value.browserPath)
    }

    fun updateSortOrder(order: FileSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
        loadBrowserDirectory(_uiState.value.browserPath)
    }

    fun updateBrowserSearch(query: String) {
        _uiState.update { it.copy(browserSearchQuery = query) }
        loadBrowserDirectory(_uiState.value.browserPath)
    }

    fun confirmBuiltInSelection() {
        val paths = _uiState.value.selectedBrowserPaths.toList()
        val useRoot = _uiState.value.isRootEnabled
        _uiState.update { it.copy(showBrowserSheet = false, isPreparing = true, errorMessage = null) }
        viewModelScope.launch {
            stagingManager.prepareFromBuiltInPaths(paths, useRoot).fold(
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws) } },
                onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "读取失败") } }
            )
        }
    }

    fun openRecentSource(record: RecentSourceRecord) {
        if (record.isSafUri) {
            val uri = Uri.parse(record.uriOrPath)
            if (record.isArchive) onSafArchiveSelected(uri) else onSafTreeSelected(uri)
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(isPreparing = true, errorMessage = null) }
                stagingManager.prepareFromBuiltInPaths(
                    paths = listOf(record.uriOrPath),
                    useRoot = tokenStorage.isRootEnabled()
                ).fold(
                    onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws) } },
                    onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "读取失败") } }
                )
            }
        }
    }

    fun updateStripRoot(enabled: Boolean) {
        val ws = _uiState.value.workspace ?: return
        _uiState.update {
            it.copy(
                workspace = stagingManager.reprocessWorkspace(
                    ws,
                    stripRootFolder = enabled,
                    applyGitignore = ws.applyGitignore,
                    useDefaultExcludes = ws.useDefaultExcludes,
                    customExcludesText = ws.customExcludesText
                )
            )
        }
    }

    fun updateApplyGitignore(enabled: Boolean) {
        val ws = _uiState.value.workspace ?: return
        _uiState.update {
            it.copy(
                workspace = stagingManager.reprocessWorkspace(
                    ws,
                    stripRootFolder = ws.stripRootFolder,
                    applyGitignore = enabled,
                    useDefaultExcludes = ws.useDefaultExcludes,
                    customExcludesText = ws.customExcludesText
                )
            )
        }
    }

    fun updateDefaultExcludes(enabled: Boolean) {
        val ws = _uiState.value.workspace ?: return
        _uiState.update {
            it.copy(
                workspace = stagingManager.reprocessWorkspace(
                    ws,
                    stripRootFolder = ws.stripRootFolder,
                    applyGitignore = ws.applyGitignore,
                    useDefaultExcludes = enabled,
                    customExcludesText = ws.customExcludesText
                )
            )
        }
    }

    fun updateCustomExcludes(text: String) {
        val ws = _uiState.value.workspace ?: return
        _uiState.update {
            it.copy(
                workspace = stagingManager.reprocessWorkspace(
                    ws,
                    stripRootFolder = ws.stripRootFolder,
                    applyGitignore = ws.applyGitignore,
                    useDefaultExcludes = ws.useDefaultExcludes,
                    customExcludesText = text
                )
            )
        }
    }

    fun clearWorkspace() {
        _uiState.update { it.copy(workspace = null, errorMessage = null) }
    }
}
