package starx.app.gitdesk.ui.screen.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.GitHubRepoDetail
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoCommitSummary
import starx.app.gitdesk.domain.model.RepoFilter
import starx.app.gitdesk.domain.model.UpdateRepoParams
import starx.app.gitdesk.domain.repository.AuthRepository
import starx.app.gitdesk.domain.repository.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReposUiState(
    val repos: List<GitHubRepo> = emptyList(),
    val filteredRepos: List<GitHubRepo> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: RepoFilter = RepoFilter.ALL,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedRepo: GitHubRepo? = null,
    val selectedRepoBranches: List<RepoBranch> = emptyList(),
    val selectedRepoCommits: List<RepoCommitSummary> = emptyList(),
    val isLoadingDetails: Boolean = false,
    // Create repo dialog
    val showCreateDialog: Boolean = false,
    val isCreatingRepo: Boolean = false,
    val createRepoError: String? = null,
    // Repo settings sheet
    val showSettingsSheet: Boolean = false,
    val repoDetail: GitHubRepoDetail? = null,
    val isSavingSettings: Boolean = false,
    val settingsMessage: String? = null
)

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReposUiState())
    val uiState: StateFlow<ReposUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.activeAccount.collect { account ->
                if (account != null) {
                    loadRepos()
                } else {
                    _uiState.update { ReposUiState() }
                }
            }
        }
    }

    fun loadRepos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.listRepositories(page = 1, perPage = 100).fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            repos = list,
                            filteredRepos = applyFilters(list, state.searchQuery, state.selectedFilter),
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "加载仓库失败")
                    }
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredRepos = applyFilters(state.repos, query, state.selectedFilter)
            )
        }
    }

    fun selectFilter(filter: RepoFilter) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = filter,
                filteredRepos = applyFilters(state.repos, state.searchQuery, filter)
            )
        }
    }

    fun openRepoDetails(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = repo,
                selectedRepoBranches = emptyList(),
                selectedRepoCommits = emptyList(),
                isLoadingDetails = true
            )
        }
        viewModelScope.launch {
            val branches = gitHubRepository.listBranches(repo.ownerLogin, repo.name).getOrDefault(emptyList())
            val commits = gitHubRepository.listCommits(repo.ownerLogin, repo.name, repo.defaultBranch).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    selectedRepoBranches = branches,
                    selectedRepoCommits = commits,
                    isLoadingDetails = false
                )
            }
        }
    }

    fun dismissRepoDetails() {
        _uiState.update { it.copy(selectedRepo = null, selectedRepoBranches = emptyList(), selectedRepoCommits = emptyList()) }
    }

    fun openCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = true, createRepoError = null) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = false, createRepoError = null) }
    }

    fun createRepository(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?,
        licenseTemplate: String?
    ) {
        if (name.isBlank()) {
            _uiState.update { it.copy(createRepoError = "请输入仓库名称") }
            return
        }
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
                onSuccess = {
                    _uiState.update { it.copy(isCreatingRepo = false, showCreateDialog = false) }
                    loadRepos()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isCreatingRepo = false, createRepoError = err.message ?: "创建失败") }
                }
            )
        }
    }

    fun openRepoSettings(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = null,
                showSettingsSheet = true,
                repoDetail = null,
                isSavingSettings = true,
                settingsMessage = null
            )
        }
        viewModelScope.launch {
            val branches = gitHubRepository.listBranches(repo.ownerLogin, repo.name).getOrDefault(emptyList())
            gitHubRepository.getRepositoryDetail(repo.ownerLogin, repo.name).fold(
                onSuccess = { detail ->
                    _uiState.update {
                        it.copy(
                            repoDetail = detail,
                            selectedRepoBranches = branches,
                            isSavingSettings = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: "加载设置失败")
                    }
                }
            )
        }
    }

    fun dismissRepoSettings() {
        _uiState.update { it.copy(showSettingsSheet = false, repoDetail = null, settingsMessage = null) }
    }

    fun saveRepoSettings(params: UpdateRepoParams) {
        val current = _uiState.value.repoDetail ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSettings = true, settingsMessage = null) }
            gitHubRepository.updateRepository(current.ownerLogin, current.name, params).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            repoDetail = updated,
                            isSavingSettings = false,
                            settingsMessage = "仓库设置已保存"
                        )
                    }
                    loadRepos()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: "保存失败")
                    }
                }
            )
        }
    }

    fun deleteCurrentRepository() {
        val current = _uiState.value.repoDetail ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSettings = true, settingsMessage = null) }
            gitHubRepository.deleteRepository(current.ownerLogin, current.name).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSavingSettings = false, showSettingsSheet = false, repoDetail = null)
                    }
                    loadRepos()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: "删除失败")
                    }
                }
            )
        }
    }

    private fun applyFilters(
        repos: List<GitHubRepo>,
        query: String,
        filter: RepoFilter
    ): List<GitHubRepo> {
        return repos.filter { repo ->
            val matchesFilter = when (filter) {
                RepoFilter.ALL -> true
                RepoFilter.PUBLIC -> !repo.isPrivate
                RepoFilter.PRIVATE -> repo.isPrivate
                RepoFilter.FORK -> repo.isFork
            }
            val matchesQuery = query.isBlank() ||
                repo.fullName.contains(query, ignoreCase = true) ||
                (repo.description?.contains(query, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }
}
