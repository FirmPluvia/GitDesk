package starx.app.gitdesk.ui.screen.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoFileContent
import starx.app.gitdesk.domain.model.RepoTreeItem
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CodeBrowserUiState(
    val owner: String = "",
    val repoName: String = "",
    val branch: String = "main",
    val branches: List<RepoBranch> = emptyList(),
    val currentPath: String = "",
    val entries: List<RepoTreeItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    // File viewer & editor
    val openFile: RepoFileContent? = null,
    val editedContent: String = "",
    val isEditMode: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null
) {
    val hasUnsavedChanges: Boolean
        get() = openFile != null && isEditMode && editedContent != (openFile.textContent ?: "")
}

@HiltViewModel
class CodeBrowserViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    uiPreferencesStorage: UiPreferencesStorage
) : ViewModel() {

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _uiState = MutableStateFlow(CodeBrowserUiState())
    val uiState: StateFlow<CodeBrowserUiState> = _uiState.asStateFlow()

    fun openRepository(owner: String, repoName: String, branch: String, branches: List<RepoBranch>) {
        _uiState.value = CodeBrowserUiState(
            owner = owner,
            repoName = repoName,
            branch = branch,
            branches = branches,
            currentPath = ""
        )
        loadDirectory("")
    }

    fun switchBranch(branch: String) {
        _uiState.update { it.copy(branch = branch, openFile = null, isEditMode = false, statusMessage = null) }
        loadDirectory("")
    }

    fun loadDirectory(path: String) {
        val state = _uiState.value
        if (state.owner.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentPath = path,
                    openFile = null,
                    isEditMode = false,
                    isLoading = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            gitHubRepository.listDirectoryContents(state.owner, state.repoName, path, state.branch).fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(entries = list, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(entries = emptyList(), isLoading = false, errorMessage = err.message ?: "加载目录失败") }
                }
            )
        }
    }

    fun openFile(item: RepoTreeItem) {
        if (item.isDirectory) {
            loadDirectory(item.path)
            return
        }
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            gitHubRepository.getFileContent(state.owner, state.repoName, item.path, state.branch).fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            openFile = file,
                            editedContent = file.textContent ?: "",
                            isEditMode = false,
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "读取文件失败") }
                }
            )
        }
    }

    fun closeOpenFile() {
        _uiState.update { it.copy(openFile = null, isEditMode = false, statusMessage = null) }
    }

    fun toggleEditMode(enabled: Boolean) {
        _uiState.update { it.copy(isEditMode = enabled, statusMessage = null) }
    }

    fun updateEditedContent(text: String) {
        _uiState.update { it.copy(editedContent = text) }
    }

    fun commitFileChanges(commitMessage: String) {
        val state = _uiState.value
        val file = state.openFile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            gitHubRepository.saveFileContent(
                owner = state.owner,
                repo = state.repoName,
                path = file.path,
                branch = state.branch,
                content = state.editedContent,
                message = commitMessage,
                sha = file.sha
            ).fold(
                onSuccess = { sha ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isEditMode = false,
                            statusMessage = "已提交更改 (${sha.take(7)})"
                        )
                    }
                    // Refresh file SHA so consecutive edits work seamlessly
                    gitHubRepository.getFileContent(state.owner, state.repoName, file.path, state.branch)
                        .onSuccess { refreshed ->
                            _uiState.update {
                                it.copy(
                                    openFile = refreshed,
                                    editedContent = refreshed.textContent ?: it.editedContent
                                )
                            }
                        }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: "提交失败") }
                }
            )
        }
    }

    fun createNewFile(fileName: String, initialContent: String, commitMessage: String) {
        val state = _uiState.value
        val cleanName = fileName.trim().trimStart('/')
        if (cleanName.isBlank()) return
        val fullPath = if (state.currentPath.isBlank()) cleanName else "${state.currentPath}/$cleanName"
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            gitHubRepository.saveFileContent(
                owner = state.owner,
                repo = state.repoName,
                path = fullPath,
                branch = state.branch,
                content = initialContent,
                message = commitMessage.ifBlank { "chore: create $cleanName" },
                sha = null
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, statusMessage = "已创建 $cleanName") }
                    loadDirectory(state.currentPath)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: "创建文件失败") }
                }
            )
        }
    }

    fun deleteOpenFile(commitMessage: String) {
        val state = _uiState.value
        val file = state.openFile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            gitHubRepository.deleteFile(
                owner = state.owner,
                repo = state.repoName,
                path = file.path,
                branch = state.branch,
                sha = file.sha,
                message = commitMessage.ifBlank { "chore: delete ${file.name}" }
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, openFile = null, isEditMode = false) }
                    loadDirectory(state.currentPath)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: "删除失败") }
                }
            )
        }
    }
}
