package starx.app.gitdesk.ui.screen.push

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.BuiltInFileBrowserRepository
import starx.app.gitdesk.data.local.RecentSourceStorage
import starx.app.gitdesk.data.local.StagingWorkspaceManager
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.data.repository.GitSyncEngine
import starx.app.gitdesk.domain.model.BrowserEntry
import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.FileSortOrder
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.PickerMode
import starx.app.gitdesk.domain.model.PreparedWorkspace
import starx.app.gitdesk.domain.model.PushDiffSummary
import starx.app.gitdesk.domain.model.PushRequest
import starx.app.gitdesk.domain.model.RecentSourceRecord
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.service.PushTaskManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class PushWizardStep {
    SOURCE_AND_PREVIEW,
    TARGET_AND_DIFF
}

data class PushUiState(
    val wizardStep: PushWizardStep = PushWizardStep.SOURCE_AND_PREVIEW,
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
    val isRootEnabled: Boolean = false,
    // Target repo & sync config (Stage 3 + 4)
    val repos: List<GitHubRepo> = emptyList(),
    val isLoadingRepos: Boolean = false,
    val selectedRepo: GitHubRepo? = null,
    val branches: List<RepoBranch> = emptyList(),
    val baseBranch: String = "main",
    val createNewBranch: Boolean = false,
    val newBranchName: String = "",
    val strategy: SyncStrategy = SyncStrategy.MERGE_UPDATE,
    val subdirectoryPrefix: String = "",
    val commitMessage: String = "feat: sync files via GitDesk",
    val isAnalyzingDiff: Boolean = false,
    val diffSummary: PushDiffSummary? = null,
    // Create new repo inline
    val showCreateRepoDialog: Boolean = false,
    val isCreatingRepo: Boolean = false,
    val createRepoError: String? = null
)

@HiltViewModel
class PushViewModel @Inject constructor(
    private val stagingManager: StagingWorkspaceManager,
    private val browserRepo: BuiltInFileBrowserRepository,
    private val tokenStorage: TokenStorage,
    private val gitHubRepository: GitHubRepository,
    private val syncEngine: GitSyncEngine,
    private val pushTaskManager: PushTaskManager,
    uiPreferencesStorage: UiPreferencesStorage,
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
            isRootEnabled = tokenStorage.isRootEnabled(),
            strategy = uiPreferencesStorage.getDefaultSyncStrategy()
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
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws, diffSummary = null) } },
                onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "读取文件夹失败") } }
            )
        }
    }

    fun onSafArchiveSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparing = true, errorMessage = null) }
            stagingManager.prepareFromSafArchive(uri).fold(
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws, diffSummary = null) } },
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
                onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws, diffSummary = null) } },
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
                    onSuccess = { ws -> _uiState.update { it.copy(isPreparing = false, workspace = ws, diffSummary = null) } },
                    onFailure = { e -> _uiState.update { it.copy(isPreparing = false, errorMessage = e.message ?: "读取失败") } }
                )
            }
        }
    }

    fun updateStripRoot(enabled: Boolean) = reprocess { it.copy(stripRootFolder = enabled) }
    fun updateApplyGitignore(enabled: Boolean) = reprocess { it.copy(applyGitignore = enabled) }
    fun updateDefaultExcludes(enabled: Boolean) = reprocess { it.copy(useDefaultExcludes = enabled) }
    fun updateCustomExcludes(text: String) = reprocess { it.copy(customExcludesText = text) }

    private fun reprocess(transform: (PreparedWorkspace) -> PreparedWorkspace) {
        val ws = _uiState.value.workspace ?: return
        val updatedParams = transform(ws)
        val result = stagingManager.reprocessWorkspace(
            ws,
            stripRootFolder = updatedParams.stripRootFolder,
            applyGitignore = updatedParams.applyGitignore,
            useDefaultExcludes = updatedParams.useDefaultExcludes,
            customExcludesText = updatedParams.customExcludesText
        )
        _uiState.update { it.copy(workspace = result, diffSummary = null) }
    }

    fun proceedToTargetSelection() {
        _uiState.update { it.copy(wizardStep = PushWizardStep.TARGET_AND_DIFF, errorMessage = null) }
        if (_uiState.value.repos.isEmpty()) {
            loadTargetRepos()
        }
    }

    fun backToPreview() {
        _uiState.update { it.copy(wizardStep = PushWizardStep.SOURCE_AND_PREVIEW, errorMessage = null) }
    }

    fun loadTargetRepos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRepos = true, errorMessage = null) }
            gitHubRepository.listRepositories(page = 1, perPage = 100).fold(
                onSuccess = { list ->
                    val firstRepo = _uiState.value.selectedRepo ?: list.firstOrNull()
                    _uiState.update { it.copy(repos = list, isLoadingRepos = false, selectedRepo = firstRepo) }
                    firstRepo?.let { loadBranchesForRepo(it) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoadingRepos = false, errorMessage = err.message ?: "获取仓库列表失败") }
                }
            )
        }
    }

    fun openCreateRepoDialog() {
        _uiState.update { it.copy(showCreateRepoDialog = true, createRepoError = null) }
    }

    fun dismissCreateRepoDialog() {
        _uiState.update { it.copy(showCreateRepoDialog = false, createRepoError = null) }
    }

    fun createRepoAndSelect(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?,
        licenseTemplate: String?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingRepo = true, createRepoError = null) }
            gitHubRepository.createRepository(
                CreateRepoParams(
                    name = name,
                    description = description,
                    isPrivate = isPrivate,
                    autoInit = autoInit,
                    gitignoreTemplate = gitignoreTemplate,
                    licenseTemplate = licenseTemplate
                )
            ).fold(
                onSuccess = { newRepo ->
                    _uiState.update { state ->
                        state.copy(
                            isCreatingRepo = false,
                            showCreateRepoDialog = false,
                            repos = listOf(newRepo) + state.repos,
                            selectedRepo = newRepo,
                            baseBranch = newRepo.defaultBranch,
                            branches = emptyList(),
                            diffSummary = null
                        )
                    }
                    loadBranchesForRepo(newRepo)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isCreatingRepo = false, createRepoError = err.message ?: "创建失败") }
                }
            )
        }
    }

    fun selectRepo(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = repo,
                baseBranch = repo.defaultBranch,
                diffSummary = null,
                errorMessage = null
            )
        }
        loadBranchesForRepo(repo)
    }

    private fun loadBranchesForRepo(repo: GitHubRepo) {
        viewModelScope.launch {
            gitHubRepository.listBranches(repo.ownerLogin, repo.name).fold(
                onSuccess = { branches ->
                    val defaultBranch = branches.firstOrNull { it.name == repo.defaultBranch }?.name
                        ?: branches.firstOrNull()?.name
                        ?: repo.defaultBranch
                    _uiState.update { it.copy(branches = branches, baseBranch = defaultBranch) }
                },
                onFailure = {
                    _uiState.update { it.copy(branches = emptyList(), baseBranch = repo.defaultBranch) }
                }
            )
        }
    }

    fun selectBaseBranch(branch: String) {
        _uiState.update { it.copy(baseBranch = branch, diffSummary = null) }
    }

    fun setCreateNewBranch(enabled: Boolean) {
        _uiState.update { it.copy(createNewBranch = enabled, diffSummary = null) }
    }

    fun updateNewBranchName(name: String) {
        _uiState.update { it.copy(newBranchName = name, diffSummary = null) }
    }

    fun selectStrategy(strategy: SyncStrategy) {
        _uiState.update { it.copy(strategy = strategy, diffSummary = null) }
    }

    fun updateSubdirectoryPrefix(prefix: String) {
        _uiState.update { it.copy(subdirectoryPrefix = prefix, diffSummary = null) }
    }

    fun updateCommitMessage(message: String) {
        _uiState.update { it.copy(commitMessage = message) }
    }

    fun analyzeDiff() {
        val state = _uiState.value
        val repo = state.selectedRepo ?: return
        val ws = state.workspace ?: return
        val targetBranch = if (state.createNewBranch) state.newBranchName.trim() else state.baseBranch
        if (targetBranch.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入目标分支名") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingDiff = true, errorMessage = null, diffSummary = null) }
            syncEngine.analyzeDiff(
                owner = repo.ownerLogin,
                repoName = repo.name,
                baseBranch = state.baseBranch,
                targetBranch = targetBranch,
                createNewBranch = state.createNewBranch,
                strategy = state.strategy,
                subdirectoryPrefix = state.subdirectoryPrefix,
                workspace = ws
            ).fold(
                onSuccess = { diff -> _uiState.update { it.copy(isAnalyzingDiff = false, diffSummary = diff) } },
                onFailure = { err -> _uiState.update { it.copy(isAnalyzingDiff = false, errorMessage = err.message ?: "Diff 分析失败") } }
            )
        }
    }

    fun startAtomicPush(onStarted: () -> Unit) {
        val state = _uiState.value
        val repo = state.selectedRepo ?: return
        val ws = state.workspace ?: return
        val targetBranch = if (state.createNewBranch) state.newBranchName.trim() else state.baseBranch
        if (targetBranch.isBlank()) {
            _uiState.update { it.copy(errorMessage = "请输入目标分支名") }
            return
        }
        val commitMsg = state.commitMessage.trim().ifBlank { "feat: sync files via GitDesk" }

        val request = PushRequest(
            taskId = UUID.randomUUID().toString(),
            owner = repo.ownerLogin,
            repoName = repo.name,
            targetBranch = targetBranch,
            baseBranch = state.baseBranch,
            createNewBranch = state.createNewBranch,
            strategy = state.strategy,
            subdirectoryPrefix = state.subdirectoryPrefix,
            commitMessage = commitMsg,
            workspace = ws
        )
        pushTaskManager.enqueueAndStart(request)
        _uiState.update {
            it.copy(
                wizardStep = PushWizardStep.SOURCE_AND_PREVIEW,
                workspace = null,
                diffSummary = null,
                errorMessage = null
            )
        }
        onStarted()
    }

    fun clearWorkspace() {
        _uiState.update {
            it.copy(
                wizardStep = PushWizardStep.SOURCE_AND_PREVIEW,
                workspace = null,
                diffSummary = null,
                errorMessage = null
            )
        }
    }
}
