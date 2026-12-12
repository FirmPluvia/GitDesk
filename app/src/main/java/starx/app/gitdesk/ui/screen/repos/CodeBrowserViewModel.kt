package starx.app.gitdesk.ui.screen.repos

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.OfflineCacheStorage
import starx.app.gitdesk.data.local.SavedDownloadFile
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoCommitSummary
import starx.app.gitdesk.domain.model.RepoFileContent
import starx.app.gitdesk.domain.model.RepoTreeItem
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.GitHubRepository
import javax.inject.Inject
import starx.app.gitdesk.ui.i18n.I18nCatalog

data class CodeBrowserUiState(
    val owner: String = "",
    val repoName: String = "",
    val branch: String = "main",
    val branches: List<RepoBranch> = emptyList(),
    val currentPath: String = "",
    val entries: List<RepoTreeItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    // Global Jump-to-File search
    val isGlobalSearchOpen: Boolean = false,
    val globalSearchQuery: String = "",
    val allFilePaths: List<RepoTreeItem> = emptyList(),
    val isLoadingTree: Boolean = false,
    // File viewer & editor
    val openFile: RepoFileContent? = null,
    val preferMarkdownPreview: Boolean = false,
    val editedContent: String = "",
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val isEditMode: Boolean = false,
    val isInFileSearchOpen: Boolean = false,
    val inFileSearchQuery: String = "",
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val showFileHistory: Boolean = false,
    val isLoadingFileHistory: Boolean = false,
    val fileHistory: List<RepoCommitSummary> = emptyList(),
    val isDownloadingFile: Boolean = false,
    val downloadProgress: Float? = null,
    val completedDownload: SavedDownloadFile? = null,
    val recentFiles: List<String> = emptyList(),
    val initialLine: Int? = null
) {
    val hasUnsavedChanges: Boolean
        get() = openFile != null && isEditMode && editedContent != (openFile.textContent ?: "")

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    val filteredGlobalFiles: List<RepoTreeItem>
        get() {
            val q = globalSearchQuery.trim()
            if (q.isBlank()) return allFilePaths.take(60)
            val terms = q.lowercase().split(" ").filter { it.isNotBlank() }
            return allFilePaths
                .filter { item ->
                    val lower = item.path.lowercase()
                    terms.all { lower.contains(it) }
                }
                .sortedBy { !it.name.lowercase().contains(q.lowercase()) }
                .take(80)
        }
}

@HiltViewModel
class CodeBrowserViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val offlineCacheStorage: OfflineCacheStorage,
    private val aiAssistantClient: AiAssistantClient
) : ViewModel() {

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _uiState = MutableStateFlow(CodeBrowserUiState())
    val uiState: StateFlow<CodeBrowserUiState> = _uiState.asStateFlow()

    fun openRepository(
        owner: String,
        repoName: String,
        branch: String,
        branches: List<RepoBranch>,
        initialPath: String = "",
        openAsFile: Boolean = false,
        initialLine: Int? = null
    ) {
        val dirPath = if (openAsFile) initialPath.substringBeforeLast('/', "") else initialPath
        val isMdTarget = openAsFile && (
            initialPath.endsWith(".md", ignoreCase = true) ||
                initialPath.endsWith(".markdown", ignoreCase = true)
            )
        _uiState.value = CodeBrowserUiState(
            owner = owner,
            repoName = repoName,
            branch = branch,
            branches = branches,
            currentPath = dirPath,
            preferMarkdownPreview = isMdTarget,
            initialLine = initialLine
        )
        loadDirectory(dirPath)
        if (openAsFile && initialPath.isNotBlank()) {
            openFilePath(initialPath)
        }
    }

    fun switchBranch(branch: String) {
        _uiState.update {
            it.copy(
                branch = branch,
                openFile = null,
                isEditMode = false,
                isGlobalSearchOpen = false,
                allFilePaths = emptyList(),
                statusMessage = null
            )
        }
        loadDirectory("")
    }

    fun openFileHistory() {
        val s = _uiState.value
        val file = s.openFile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(showFileHistory = true, isLoadingFileHistory = true, fileHistory = emptyList(), errorMessage = null) }
            gitHubRepository.listFileCommits(s.owner, s.repoName, s.branch, file.path).fold(
                onSuccess = { list -> _uiState.update { it.copy(fileHistory = list, isLoadingFileHistory = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoadingFileHistory = false, errorMessage = e.message ?: I18nCatalog.t("获取文件历史失败", "Failed to load file history")) } }
            )
        }
    }

    fun dismissFileHistory() {
        _uiState.update { it.copy(showFileHistory = false) }
    }

    fun toggleSoftWrap() {
        uiPreferencesStorage.update { it.copy(codeSoftWrap = !it.codeSoftWrap) }
    }

    fun uploadFileToCurrentDir(fileUri: Uri, fileName: String, commitMessage: String) {
        val s = _uiState.value
        val cleanName = fileName.trim()
        if (s.owner.isBlank() || cleanName.isBlank()) return
        val fullPath = if (s.currentPath.isBlank()) cleanName else "${s.currentPath.trim('/')}/$cleanName"
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            gitHubRepository.uploadLocalFile(
                owner = s.owner,
                repo = s.repoName,
                path = fullPath,
                branch = s.branch,
                fileUri = fileUri,
                message = commitMessage
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, statusMessage = I18nCatalog.t("已上传并提交 $fullPath", "Uploaded & committed $fullPath"))
                    }
                    loadDirectory(s.currentPath)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = e.message ?: I18nCatalog.t("上传文件失败", "Failed to upload file"))
                    }
                }
            )
        }
    }

    fun renameOrMoveOpenFile(newPath: String, commitMessage: String) {
        val s = _uiState.value
        val file = s.openFile ?: return
        val cleanNew = newPath.trim().trim('/')
        if (cleanNew.isBlank() || cleanNew == file.path) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            gitHubRepository.renameOrMoveFile(
                owner = s.owner,
                repo = s.repoName,
                oldPath = file.path,
                newPath = cleanNew,
                branch = s.branch,
                oldSha = file.sha,
                message = commitMessage
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            openFile = null,
                            isEditMode = false,
                            statusMessage = I18nCatalog.t("已移动/重命名为 $cleanNew", "Moved/renamed to $cleanNew")
                        )
                    }
                    loadDirectory(s.currentPath)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = e.message ?: I18nCatalog.t("重命名/移动失败", "Failed to rename/move"))
                    }
                }
            )
        }
    }

    fun toggleGlobalSearch(open: Boolean) {
        _uiState.update {
            it.copy(
                isGlobalSearchOpen = open,
                globalSearchQuery = if (open) it.globalSearchQuery else ""
            )
        }
        if (open && _uiState.value.allFilePaths.isEmpty()) {
            loadAllFilePaths()
        }
    }

    fun updateGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
    }

    private fun loadAllFilePaths() {
        val state = _uiState.value
        if (state.owner.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true) }
            gitHubRepository.listAllFilePaths(state.owner, state.repoName, state.branch).fold(
                onSuccess = { files ->
                    _uiState.update { it.copy(allFilePaths = files, isLoadingTree = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoadingTree = false, errorMessage = err.message ?: I18nCatalog.t("加载文件索引失败", "Failed to load file index"))
                    }
                }
            )
        }
    }

    fun loadDirectory(path: String) {
        val state = _uiState.value
        if (state.owner.isBlank()) return
        val cached = offlineCacheStorage.loadDirectoryEntries(state.owner, state.repoName, state.branch, path)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentPath = path,
                    openFile = null,
                    isEditMode = false,
                    isGlobalSearchOpen = false,
                    isInFileSearchOpen = false,
                    inFileSearchQuery = "",
                    isLoading = true,
                    entries = if (cached.isNotEmpty()) cached else it.entries,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            gitHubRepository.listDirectoryContents(state.owner, state.repoName, path, state.branch).fold(
                onSuccess = { list ->
                    offlineCacheStorage.saveDirectoryEntries(state.owner, state.repoName, state.branch, path, list)
                    _uiState.update { it.copy(entries = list, isLoading = false, statusMessage = null) }
                },
                onFailure = { err ->
                    if (cached.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                entries = cached,
                                isLoading = false,
                                statusMessage = I18nCatalog.t("当前为离线缓存目录（网络不可用）", "Showing offline cached directory (network unavailable)")
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(entries = emptyList(), isLoading = false, errorMessage = err.message ?: I18nCatalog.t("加载目录失败", "Failed to load directory"))
                        }
                    }
                }
            )
        }
    }

    fun openFile(item: RepoTreeItem) {
        if (item.isDirectory) {
            loadDirectory(item.path)
            return
        }
        openFilePath(item.path)
    }

    fun openFilePath(path: String) {
        val state = _uiState.value
        val updatedRecent = (listOf(path) + state.recentFiles.filterNot { it == path }).take(8)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    recentFiles = updatedRecent,
                    isGlobalSearchOpen = false,
                    isInFileSearchOpen = false,
                    inFileSearchQuery = "",
                    errorMessage = null,
                    statusMessage = null
                )
            }
            gitHubRepository.getFileContent(state.owner, state.repoName, path, state.branch).fold(
                onSuccess = { file ->
                    offlineCacheStorage.saveFileContent(state.owner, state.repoName, state.branch, file)
                    _uiState.update {
                        it.copy(
                            openFile = file,
                            editedContent = file.textContent ?: "",
                            undoStack = emptyList(),
                            redoStack = emptyList(),
                            isEditMode = false,
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    val cachedFile = offlineCacheStorage.loadFileContent(state.owner, state.repoName, state.branch, path)
                    if (cachedFile != null) {
                        _uiState.update {
                            it.copy(
                                openFile = cachedFile,
                                editedContent = cachedFile.textContent ?: "",
                                undoStack = emptyList(),
                                redoStack = emptyList(),
                                isEditMode = false,
                                isLoading = false,
                                statusMessage = I18nCatalog.t("当前为离线缓存文件（网络不可用）", "Showing offline cached file (network unavailable)")
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: I18nCatalog.t("读取文件失败", "Failed to read file")) }
                    }
                }
            )
        }
    }

    fun closeOpenFile() {
        _uiState.update {
            it.copy(
                openFile = null,
                isEditMode = false,
                isInFileSearchOpen = false,
                inFileSearchQuery = "",
                undoStack = emptyList(),
                redoStack = emptyList(),
                statusMessage = null
            )
        }
    }

    fun toggleInFileSearch(open: Boolean) {
        _uiState.update {
            it.copy(
                isInFileSearchOpen = open,
                inFileSearchQuery = if (open) it.inFileSearchQuery else ""
            )
        }
    }

    fun updateInFileSearchQuery(query: String) {
        _uiState.update { it.copy(inFileSearchQuery = query) }
    }

    fun toggleEditMode(enabled: Boolean) {
        _uiState.update { it.copy(isEditMode = enabled, statusMessage = null) }
    }

    fun updateEditedContent(text: String) {
        _uiState.update { state ->
            if (text == state.editedContent) return@update state
            val nextUndo = (state.undoStack + state.editedContent).takeLast(40)
            state.copy(
                editedContent = text,
                undoStack = nextUndo,
                redoStack = emptyList()
            )
        }
    }

    fun undo() {
        _uiState.update { state ->
            if (state.undoStack.isEmpty()) return@update state
            val previous = state.undoStack.last()
            state.copy(
                editedContent = previous,
                undoStack = state.undoStack.dropLast(1),
                redoStack = (state.redoStack + state.editedContent).takeLast(40)
            )
        }
    }

    fun redo() {
        _uiState.update { state ->
            if (state.redoStack.isEmpty()) return@update state
            val next = state.redoStack.last()
            state.copy(
                editedContent = next,
                redoStack = state.redoStack.dropLast(1),
                undoStack = (state.undoStack + state.editedContent).takeLast(40)
            )
        }
    }

    fun appendIndent() {
        updateEditedContent(_uiState.value.editedContent + "    ")
    }

    fun generateAiCommitMessage(onResult: (Result<String>) -> Unit) {
        val state = _uiState.value
        val file = state.openFile ?: return
        viewModelScope.launch {
            val res = aiAssistantClient.generateCommitMessage(
                filePath = file.path,
                oldContent = file.textContent.orEmpty(),
                newContent = state.editedContent
            )
            onResult(res)
        }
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
                            undoStack = emptyList(),
                            redoStack = emptyList(),
                            statusMessage = I18nCatalog.t("已提交更改 (${sha.take(7)})", "Committed changes (${sha.take(7)})")
                        )
                    }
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
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: I18nCatalog.t("提交失败", "Failed to commit")) }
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
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            allFilePaths = emptyList(),
                            statusMessage = I18nCatalog.t("已创建 $cleanName", "Created $cleanName")
                        )
                    }
                    loadDirectory(state.currentPath)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: I18nCatalog.t("创建文件失败", "Failed to create file")) }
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
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            openFile = null,
                            isEditMode = false,
                            allFilePaths = emptyList(),
                            statusMessage = I18nCatalog.t("已删除 ${file.name}", "Deleted ${file.name}")
                        )
                    }
                    loadDirectory(state.currentPath)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSaving = false, errorMessage = err.message ?: I18nCatalog.t("删除文件失败", "Failed to delete file")) }
                }
            )
        }
    }

    fun downloadOpenFile() {
        val file = _uiState.value.openFile ?: return
        val url = file.downloadUrl?.takeIf { it.isNotBlank() } ?: run {
            _uiState.update { it.copy(errorMessage = I18nCatalog.t("该文件暂无可下载链接", "No download URL available for this file")) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingFile = true,
                    downloadProgress = null,
                    completedDownload = null,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            gitHubRepository.downloadReleaseAssetToDownloads(
                downloadUrl = url,
                fileName = file.name,
                onProgress = { read, total ->
                    val ratio = if (total > 0L) (read.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                    _uiState.update { it.copy(downloadProgress = ratio) }
                }
            ).fold(
                onSuccess = { saved ->
                    _uiState.update {
                        it.copy(
                            isDownloadingFile = false,
                            downloadProgress = null,
                            completedDownload = saved
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isDownloadingFile = false,
                            downloadProgress = null,
                            errorMessage = e.message ?: I18nCatalog.t("下载文件失败", "Failed to download file")
                        )
                    }
                }
            )
        }
    }

    fun dismissCompletedDownload() {
        _uiState.update { it.copy(completedDownload = null) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

}
