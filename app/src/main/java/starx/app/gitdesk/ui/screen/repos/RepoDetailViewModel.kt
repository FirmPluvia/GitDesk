package starx.app.gitdesk.ui.screen.repos

import android.net.Uri
import java.io.File
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.data.local.OfflineCacheStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoContributor
import starx.app.gitdesk.domain.model.ReleaseApkBehavior
import starx.app.gitdesk.domain.model.PrReviewInlineComment
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoComment
import starx.app.gitdesk.domain.model.RepoCompareResult
import starx.app.gitdesk.domain.model.RepoCommitDetail
import starx.app.gitdesk.domain.model.RepoCommitSummary
import starx.app.gitdesk.domain.model.RepoIssue
import starx.app.gitdesk.domain.model.RepoPullRequest
import starx.app.gitdesk.domain.model.RepoRelease
import starx.app.gitdesk.domain.model.RepoReleaseAsset
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.RepoTag
import starx.app.gitdesk.domain.model.RepoWorkflow
import starx.app.gitdesk.domain.model.RepoWorkflowArtifact
import starx.app.gitdesk.domain.model.RepoWorkflowJob
import starx.app.gitdesk.domain.model.RepoWorkflowRun
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.AuthRepository
import starx.app.gitdesk.domain.repository.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkflowDispatchInput(
    val name: String,
    val description: String = "",
    val required: Boolean = false,
    val defaultValue: String = "",
    val type: String = "string",
    val options: List<String> = emptyList()
)

internal fun parseWorkflowDispatchInputs(yaml: String): List<WorkflowDispatchInput> {
    val lines = yaml.lines()
    var dispatchIndent = -1
    var inputsIndent = -1
    var currentInputName: String? = null
    var currentInputIndent = -1
    var inOptions = false
    var optionsIndent = -1

    var desc = ""
    var required = false
    var defaultVal = ""
    var type = "string"
    val options = mutableListOf<String>()
    val result = mutableListOf<WorkflowDispatchInput>()

    fun flushCurrent() {
        val name = currentInputName ?: return
        result.add(
            WorkflowDispatchInput(
                name = name,
                description = desc,
                required = required,
                defaultValue = defaultVal,
                type = type,
                options = options.toList()
            )
        )
        currentInputName = null
        desc = ""
        required = false
        defaultVal = ""
        type = "string"
        options.clear()
        inOptions = false
        optionsIndent = -1
    }

    for (raw in lines) {
        val noComment = raw.substringBefore('#').trimEnd()
        if (noComment.isBlank()) continue
        val indent = noComment.takeWhile { it == ' ' }.length
        val trimmed = noComment.trim()

        if (dispatchIndent < 0) {
            if (trimmed.startsWith("workflow_dispatch:")) {
                dispatchIndent = indent
            }
            continue
        }
        if (indent <= dispatchIndent) break

        if (inputsIndent < 0) {
            if (trimmed == "inputs:" && indent > dispatchIndent) {
                inputsIndent = indent
            }
            continue
        }
        if (indent <= inputsIndent) break

        if (currentInputName == null || indent <= currentInputIndent) {
            flushCurrent()
            if (trimmed.endsWith(":") && !trimmed.startsWith("-")) {
                currentInputName = trimmed.removeSuffix(":").trim().trim('\"', '\'')
                currentInputIndent = indent
            }
            continue
        }

        if (inOptions) {
            if (indent > optionsIndent && trimmed.startsWith("-")) {
                val opt = trimmed.removePrefix("-").trim().trim('\"', '\'')
                if (opt.isNotEmpty()) options.add(opt)
                continue
            } else {
                inOptions = false
            }
        }

        val key = trimmed.substringBefore(":").trim()
        val value = trimmed.substringAfter(":", "").trim().trim('\"', '\'')
        when (key) {
            "description" -> desc = value
            "required" -> required = value.equals("true", ignoreCase = true)
            "default" -> defaultVal = value
            "type" -> type = value.lowercase().ifBlank { "string" }
            "options" -> {
                inOptions = true
                optionsIndent = indent
                if (value.startsWith("[") && value.endsWith("]")) {
                    value.removeSurrounding("[", "]").split(",")
                        .map { it.trim().trim('\"', '\'') }
                        .filter { it.isNotEmpty() }
                        .forEach { options.add(it) }
                    inOptions = false
                }
            }
        }
    }
    flushCurrent()
    return result
}

data class RepoDetailUiState(
    val repo: GitHubRepo? = null,
    val isOwner: Boolean = false,
    val currentUserLogin: String = "",
    val selectedTab: RepoTabId = RepoTabId.OVERVIEW,
    val loadedTabs: Set<RepoTabId> = emptySet(),
    val activeBranch: String = "main",
    val branches: List<RepoBranch> = emptyList(),
    val tags: List<RepoTag> = emptyList(),
    val isLoadingBranchesTags: Boolean = false,
    val isSyncingFork: Boolean = false,
    val compareResult: RepoCompareResult? = null,
    val isComparing: Boolean = false,
    val compareError: String? = null,
    val isStarred: Boolean = false,
    val isForking: Boolean = false,
    val readmeText: String? = null,
    val isLoadingOverview: Boolean = false,
    // Community
    val contributors: List<RepoContributor> = emptyList(),
    val stargazers: List<ExploreUserItem> = emptyList(),
    val forks: List<GitHubRepo> = emptyList(),
    val isLoadingCommunity: Boolean = false,
    val contributorsError: String? = null,
    val stargazersError: String? = null,
    val forksError: String? = null,
    // Commits
    val commits: List<RepoCommitSummary> = emptyList(),
    val isLoadingCommits: Boolean = false,
    val commitsPage: Int = 1,
    val hasMoreCommits: Boolean = true,
    val isLoadingMoreCommits: Boolean = false,
    val selectedCommitDetail: RepoCommitDetail? = null,
    val isLoadingCommitDetail: Boolean = false,
    // Issues
    val issueFilterState: String = "open",
    val issues: List<RepoIssue> = emptyList(),
    val isLoadingIssues: Boolean = false,
    val issuesPage: Int = 1,
    val hasMoreIssues: Boolean = true,
    val isLoadingMoreIssues: Boolean = false,
    val selectedIssue: RepoIssue? = null,
    val issueComments: List<RepoComment> = emptyList(),
    // Pull Requests
    val prFilterState: String = "open",
    val pullRequests: List<RepoPullRequest> = emptyList(),
    val repoLabels: List<String> = emptyList(),
    val isLoadingPrs: Boolean = false,
    val prsPage: Int = 1,
    val hasMorePrs: Boolean = true,
    val isLoadingMorePrs: Boolean = false,
    val selectedPr: RepoPullRequest? = null,
    val prComments: List<RepoComment> = emptyList(),
    val prFiles: List<RepoChangedFile> = emptyList(),
    val prInlineComments: List<PrReviewInlineComment> = emptyList(),
    // Actions
    val workflows: List<RepoWorkflow> = emptyList(),
    val workflowRuns: List<RepoWorkflowRun> = emptyList(),
    val isLoadingActions: Boolean = false,
    val actionsPage: Int = 1,
    val hasMoreActions: Boolean = false,
    val isLoadingMoreActions: Boolean = false,
    val selectedRun: RepoWorkflowRun? = null,
    val selectedRunJobs: List<RepoWorkflowJob> = emptyList(),
    val selectedRunArtifacts: List<RepoWorkflowArtifact> = emptyList(),
    val isLoadingJobs: Boolean = false,
    val downloadingArtifactId: Long? = null,
    val viewingJobLogTitle: String? = null,
    val viewingJobFullLog: String? = null,
    val isLoadingJobFullLog: Boolean = false,
    val isDownloadingSourceZip: Boolean = false,
    // Actions Dispatch
    val dispatchingWorkflow: RepoWorkflow? = null,
    val dispatchInputs: List<WorkflowDispatchInput> = emptyList(),
    val isLoadingDispatchInputs: Boolean = false,
    // Releases
    val releases: List<RepoRelease> = emptyList(),
    val isLoadingReleases: Boolean = false,
    val releasesPage: Int = 1,
    val hasMoreReleases: Boolean = false,
    val isLoadingMoreReleases: Boolean = false,
    val highlightedReleaseTag: String? = null,
    val uploadingReleaseId: Long? = null,
    val downloadingAssetId: Long? = null,
    val activeDownloadLabel: String? = null,
    val downloadProgress: Float? = null,
    val downloadProgressText: String? = null,
    // Global feedback
    val actionMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class RepoDetailViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val authRepository: AuthRepository,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val offlineCacheStorage: OfflineCacheStorage
) : ViewModel() {

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _uiState = MutableStateFlow(RepoDetailUiState())
    private var activeDownloadJob: Job? = null
    val uiState: StateFlow<RepoDetailUiState> = _uiState.asStateFlow()

    fun updateUiConfig(transform: (UiCustomizationConfig) -> UiCustomizationConfig) {
        uiPreferencesStorage.update(transform)
    }

    fun resetUiConfig() {
        uiPreferencesStorage.resetToDefault()
    }

    fun openRepo(repo: GitHubRepo, initialTab: RepoTabId? = null) {
        val cfg = uiPreferencesStorage.getConfigSync()
        val firstVisibleTab = initialTab
            ?: cfg.repoTabOrder.firstOrNull { !cfg.hiddenRepoTabs.contains(it) }
            ?: RepoTabId.OVERVIEW
        val currentLogin = authRepository.activeAccount.value?.login
        val ownerMatch = !currentLogin.isNullOrBlank() && repo.ownerLogin.equals(currentLogin, ignoreCase = true)
        val writeAccess = ownerMatch || repo.canPush || repo.canAdmin
        _uiState.value = RepoDetailUiState(
            repo = repo,
            isOwner = writeAccess,
            currentUserLogin = currentLogin.orEmpty(),
            selectedTab = firstVisibleTab,
            activeBranch = repo.defaultBranch,
            isLoadingOverview = true
        )
        loadOverview(repo, repo.defaultBranch)
        if (initialTab != null && initialTab != RepoTabId.OVERVIEW) {
            selectTab(initialTab)
        }
    }

    fun openExternalRepo(owner: String, repoName: String, initialTab: RepoTabId = RepoTabId.OVERVIEW) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionMessage = "正在打开 $owner/$repoName…") }
            gitHubRepository.getRepositoryDetail(owner, repoName).fold(
                onSuccess = { detail ->
                    val targetRepo = GitHubRepo(
                        id = detail.id,
                        name = detail.name,
                        fullName = detail.fullName,
                        ownerLogin = detail.ownerLogin,
                        description = detail.description,
                        isPrivate = detail.isPrivate,
                        isFork = false,
                        isArchived = detail.isArchived,
                        defaultBranch = detail.defaultBranch,
                        language = null,
                        stargazersCount = 0,
                        updatedAt = "",
                        htmlUrl = "https://github.com/${detail.ownerLogin}/${detail.name}"
                    )
                    openRepo(targetRepo, initialTab)
                },
                onFailure = { e ->
                    _uiState.update { it.copy(actionMessage = null, errorMessage = "无法打开 $owner/$repoName: ${e.message}") }
                }
            )
        }
    }

    fun selectTab(tab: RepoTabId) {
        _uiState.update { it.copy(selectedTab = tab, actionMessage = null, errorMessage = null) }
        val st = _uiState.value
        val repo = st.repo ?: return
        val branch = st.activeBranch
        if (tab in st.loadedTabs) return
        when (tab) {
            RepoTabId.OVERVIEW -> if (st.readmeText == null) loadOverview(repo, branch)
            RepoTabId.COMMITS -> loadCommits(repo, branch)
            RepoTabId.ISSUES -> loadIssues()
            RepoTabId.PULL_REQUESTS -> loadPullRequests()
            RepoTabId.ACTIONS -> loadActions()
            RepoTabId.RELEASES -> loadReleases()
        }
    }

    fun refreshCommits() {
        val st = _uiState.value
        val repo = st.repo ?: return
        loadCommits(repo, st.activeBranch)
    }

    fun switchBranch(branch: String) {
        val repo = _uiState.value.repo ?: return
        _uiState.update { it.copy(activeBranch = branch, commits = emptyList(), loadedTabs = it.loadedTabs - RepoTabId.COMMITS - RepoTabId.OVERVIEW) }
        loadOverview(repo, branch)
        if (_uiState.value.selectedTab == RepoTabId.COMMITS) {
            loadCommits(repo, branch)
        }
    }

    fun forkRepository() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isForking = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.forkRepository(repo.ownerLogin, repo.name).fold(
                onSuccess = { forked ->
                    _uiState.update {
                        it.copy(isForking = false, actionMessage = "已 Fork 至 ${forked.fullName}")
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(isForking = false, errorMessage = e.message ?: "Fork 失败")
                    }
                }
            )
        }
    }

    fun toggleStar() {
        val repo = _uiState.value.repo ?: return
        val next = !_uiState.value.isStarred
        viewModelScope.launch {
            gitHubRepository.setStarred(repo.ownerLogin, repo.name, next).fold(
                onSuccess = { _uiState.update { it.copy(isStarred = next) } },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    private fun loadOverview(repo: GitHubRepo, branch: String) {
        viewModelScope.launch {
            val cachedReadme = offlineCacheStorage.loadReadme(repo.ownerLogin, repo.name, branch)
            _uiState.update {
                it.copy(
                    readmeText = cachedReadme ?: it.readmeText,
                    isLoadingOverview = cachedReadme == null
                )
            }
            val branches = gitHubRepository.listBranches(repo.ownerLogin, repo.name).getOrDefault(emptyList())
            val starred = gitHubRepository.isStarred(repo.ownerLogin, repo.name)
            val detail = gitHubRepository.getRepositoryDetail(repo.ownerLogin, repo.name).getOrNull()
            val readme = gitHubRepository.getReadmeText(repo.ownerLogin, repo.name, branch).getOrNull()
            if (!readme.isNullOrBlank()) {
                offlineCacheStorage.saveReadme(repo.ownerLogin, repo.name, branch, readme)
            }
            _uiState.update { st ->
                val hasWrite = st.isOwner || (detail?.canPush == true) || (detail?.canAdmin == true)
                st.copy(
                    isOwner = hasWrite,
                    branches = branches,
                    isStarred = starred,
                    readmeText = readme ?: cachedReadme,
                    isLoadingOverview = false
                )
            }
        }
    }

    private fun loadCommits(repo: GitHubRepo, branch: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCommits = true) }
            val commits = gitHubRepository.listCommits(repo.ownerLogin, repo.name, branch).getOrDefault(emptyList())
            _uiState.update { it.copy(commits = commits, isLoadingCommits = false, loadedTabs = it.loadedTabs + RepoTabId.COMMITS) }
        }
    }

    fun openCommitDetail(sha: String) {
        val repo = _uiState.value.repo ?: return
        _uiState.update { it.copy(isLoadingCommitDetail = true, selectedCommitDetail = null) }
        viewModelScope.launch {
            gitHubRepository.getCommitDetail(repo.ownerLogin, repo.name, sha).fold(
                onSuccess = { detail -> _uiState.update { it.copy(selectedCommitDetail = detail, isLoadingCommitDetail = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoadingCommitDetail = false, errorMessage = e.message) } }
            )
        }
    }

    fun dismissCommitDetail() {
        _uiState.update { it.copy(selectedCommitDetail = null, isLoadingCommitDetail = false) }
    }

    fun setIssueFilter(state: String) {
        _uiState.update { it.copy(issueFilterState = state) }
        loadIssues()
    }

    fun loadIssues() {
        val repo = _uiState.value.repo ?: return
        val filter = _uiState.value.issueFilterState
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingIssues = true, errorMessage = null) }
            gitHubRepository.listIssues(repo.ownerLogin, repo.name, filter).fold(
                onSuccess = { list -> _uiState.update { it.copy(issues = list, issuesPage = 1, hasMoreIssues = list.size >= 30, isLoadingIssues = false, loadedTabs = it.loadedTabs + RepoTabId.ISSUES) } },
                onFailure = { e -> _uiState.update { it.copy(isLoadingIssues = false, errorMessage = e.message) } }
            )
        }
    }

    fun createIssue(title: String, body: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.createIssue(repo.ownerLogin, repo.name, title, body).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已创建 Issue") }
                    loadIssues()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun openIssueDetail(issue: RepoIssue) {
        val repo = _uiState.value.repo ?: return
        _uiState.update { it.copy(selectedIssue = issue, issueComments = emptyList()) }
        viewModelScope.launch {
            val comments = gitHubRepository.listIssueComments(repo.ownerLogin, repo.name, issue.number).getOrDefault(emptyList())
            _uiState.update { it.copy(issueComments = comments) }
        }
    }

    fun dismissIssueDetail() {
        _uiState.update { it.copy(selectedIssue = null, issueComments = emptyList()) }
    }

    fun addIssueComment(body: String) {
        val repo = _uiState.value.repo ?: return
        val issue = _uiState.value.selectedIssue ?: return
        viewModelScope.launch {
            gitHubRepository.addIssueComment(repo.ownerLogin, repo.name, issue.number, body).fold(
                onSuccess = { comment ->
                    _uiState.update { it.copy(issueComments = it.issueComments + comment) }
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun editIssue(issue: RepoIssue, newTitle: String, newBody: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.updateIssue(repo.ownerLogin, repo.name, issue.number, newTitle, newBody, null).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedIssue = updated, actionMessage = "已更新 Issue #${issue.number}") }
                    loadIssues()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun toggleIssueState(issue: RepoIssue) {
        val repo = _uiState.value.repo ?: return
        val nextState = if (issue.state == "open") "closed" else "open"
        viewModelScope.launch {
            gitHubRepository.updateIssue(repo.ownerLogin, repo.name, issue.number, null, null, nextState).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedIssue = updated) }
                    loadIssues()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun setPrFilter(state: String) {
        _uiState.update { it.copy(prFilterState = state) }
        loadPullRequests()
    }

    fun loadPullRequests() {
        val repo = _uiState.value.repo ?: return
        val filter = _uiState.value.prFilterState
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPrs = true, errorMessage = null) }
            gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, filter).fold(
                onSuccess = { list -> _uiState.update { it.copy(pullRequests = list, prsPage = 1, hasMorePrs = list.size >= 30, isLoadingPrs = false, loadedTabs = it.loadedTabs + RepoTabId.PULL_REQUESTS) } },
                onFailure = { e -> _uiState.update { it.copy(isLoadingPrs = false, errorMessage = e.message) } }
            )
        }
    }

    fun openPrDetail(pr: RepoPullRequest) {
        val repo = _uiState.value.repo ?: return
        _uiState.update { it.copy(selectedPr = pr, prComments = emptyList(), prFiles = emptyList(), prInlineComments = emptyList()) }
        viewModelScope.launch {
            val detail = gitHubRepository.getPullRequestDetail(repo.ownerLogin, repo.name, pr.number).getOrDefault(pr)
            val comments = gitHubRepository.listIssueComments(repo.ownerLogin, repo.name, pr.number).getOrDefault(emptyList())
            val files = gitHubRepository.listPullRequestFiles(repo.ownerLogin, repo.name, pr.number).getOrDefault(emptyList())
            val inlineComments = gitHubRepository.listPullRequestReviewComments(repo.ownerLogin, repo.name, pr.number).getOrDefault(emptyList())
            _uiState.update { it.copy(selectedPr = detail, prComments = comments, prFiles = files, prInlineComments = inlineComments) }
        }
    }

    fun addPrInlineReviewComment(path: String, line: Int, body: String) {
        val repo = _uiState.value.repo ?: return
        val pr = _uiState.value.selectedPr ?: return
        if (body.isBlank() || line <= 0) return
        viewModelScope.launch {
            gitHubRepository.createPullRequestReviewComment(
                owner = repo.ownerLogin,
                repo = repo.name,
                pullNumber = pr.number,
                path = path,
                line = line,
                body = body.trim()
            ).fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            prInlineComments = it.prInlineComments + created,
                            actionMessage = "已在 $path:L$line 发表行内评审评论"
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "发表行内评论失败") }
                }
            )
        }
    }

    fun dismissPrDetail() {
        _uiState.update { it.copy(selectedPr = null, prComments = emptyList(), prFiles = emptyList(), prInlineComments = emptyList()) }
    }

    fun addPrComment(body: String) {
        val repo = _uiState.value.repo ?: return
        val pr = _uiState.value.selectedPr ?: return
        viewModelScope.launch {
            gitHubRepository.addIssueComment(repo.ownerLogin, repo.name, pr.number, body).fold(
                onSuccess = { comment ->
                    _uiState.update { it.copy(prComments = it.prComments + comment) }
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun mergePr(pr: RepoPullRequest, mergeMethod: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.mergePullRequest(repo.ownerLogin, repo.name, pr.number, "Merge pull request #${pr.number}", mergeMethod).fold(
                onSuccess = {
                    _uiState.update { it.copy(selectedPr = null, actionMessage = "PR #${pr.number} 已合并 ($mergeMethod)") }
                    loadPullRequests()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun loadActions() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingActions = true, actionsPage = 1, hasMoreActions = false, errorMessage = null) }
            val workflows = gitHubRepository.listWorkflows(repo.ownerLogin, repo.name).getOrDefault(emptyList())
            gitHubRepository.listWorkflowRuns(repo.ownerLogin, repo.name, page = 1).fold(
                onSuccess = { runs ->
                    _uiState.update {
                        it.copy(
                            workflows = workflows,
                            workflowRuns = runs,
                            actionsPage = 1,
                            hasMoreActions = runs.size >= 25,
                            isLoadingActions = false,
                            loadedTabs = it.loadedTabs + RepoTabId.ACTIONS
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingActions = false, errorMessage = e.message) }
                }
            )
        }
    }

    fun loadMoreActions() {
        val st = _uiState.value
        val repo = st.repo ?: return
        if (st.isLoadingActions || st.isLoadingMoreActions || !st.hasMoreActions) return
        val nextPage = st.actionsPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreActions = true) }
            gitHubRepository.listWorkflowRuns(repo.ownerLogin, repo.name, page = nextPage).fold(
                onSuccess = { more ->
                    _uiState.update { cur ->
                        cur.copy(
                            workflowRuns = (cur.workflowRuns + more).distinctBy { it.id },
                            actionsPage = nextPage,
                            hasMoreActions = more.size >= 25,
                            isLoadingMoreActions = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingMoreActions = false, errorMessage = e.message) }
                }
            )
        }
    }

    fun openRunDetail(run: RepoWorkflowRun) {
        val repo = _uiState.value.repo ?: return
        _uiState.update {
            it.copy(
                selectedRun = run,
                selectedRunJobs = emptyList(),
                selectedRunArtifacts = emptyList(),
                isLoadingJobs = true
            )
        }
        viewModelScope.launch {
            val jobs = gitHubRepository.listWorkflowJobs(repo.ownerLogin, repo.name, run.id).getOrDefault(emptyList())
            val artifacts = gitHubRepository.listWorkflowArtifacts(repo.ownerLogin, repo.name, run.id).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    selectedRunJobs = jobs,
                    selectedRunArtifacts = artifacts,
                    isLoadingJobs = false
                )
            }
        }
    }

    fun cancelActiveDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _uiState.update {
            it.copy(
                downloadingArtifactId = null,
                downloadingAssetId = null,
                isDownloadingSourceZip = false,
                activeDownloadLabel = null,
                downloadProgress = null,
                downloadProgressText = null,
                actionMessage = "已取消下载"
            )
        }
    }

    private fun updateDownloadProgress(label: String, readBytes: Long, totalBytes: Long) {
        val ratio = if (totalBytes > 0L) (readBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
        val text = if (totalBytes > 0L) {
            val pct = ((ratio ?: 0f) * 100).toInt()
            "${formatSizeShort(readBytes)} / ${formatSizeShort(totalBytes)} ($pct%)"
        } else {
            "已下载 ${formatSizeShort(readBytes)}"
        }
        _uiState.update {
            it.copy(activeDownloadLabel = label, downloadProgress = ratio, downloadProgressText = text)
        }
    }

    private fun formatSizeShort(bytes: Long): String {
        return when {
            bytes < 1024L -> "${bytes}B"
            bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
            else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun downloadArtifact(artifact: RepoWorkflowArtifact) {
        val repo = _uiState.value.repo ?: return
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingArtifactId = artifact.id,
                    activeDownloadLabel = artifact.name,
                    downloadProgress = null,
                    downloadProgressText = "准备下载…",
                    errorMessage = null,
                    actionMessage = null
                )
            }
            gitHubRepository.downloadWorkflowArtifactToDownloads(
                owner = repo.ownerLogin,
                repo = repo.name,
                artifactId = artifact.id,
                artifactName = artifact.name,
                onProgress = { read, total -> updateDownloadProgress(artifact.name, read, total) }
            ).fold(
                onSuccess = { savedPath ->
                    _uiState.update {
                        it.copy(
                            downloadingArtifactId = null,
                            activeDownloadLabel = null,
                            downloadProgress = null,
                            downloadProgressText = null,
                            actionMessage = "已下载构建产物到 $savedPath"
                        )
                    }
                },
                onFailure = { e ->
                    if (e is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            downloadingArtifactId = null,
                            activeDownloadLabel = null,
                            downloadProgress = null,
                            downloadProgressText = null,
                            errorMessage = e.message ?: "下载构建产物失败"
                        )
                    }
                }
            )
        }
    }

    fun dismissRunDetail() {
        _uiState.update { it.copy(selectedRun = null, selectedRunJobs = emptyList(), selectedRunArtifacts = emptyList()) }
    }

    fun rerunWorkflow(runId: Long) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.rerunWorkflowRun(repo.ownerLogin, repo.name, runId).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已触发重新运行", selectedRun = null) }
                    loadActions()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun cancelWorkflow(runId: Long) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.cancelWorkflowRun(repo.ownerLogin, repo.name, runId).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已发送取消请求", selectedRun = null) }
                    loadActions()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun requestDispatchWorkflow(workflow: RepoWorkflow) {
        val st = _uiState.value
        val repo = st.repo ?: return
        val ref = st.activeBranch
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDispatchInputs = true, errorMessage = null) }
            val file = gitHubRepository.getFileContent(repo.ownerLogin, repo.name, workflow.path, ref).getOrNull()
            val inputs = file?.textContent?.let(::parseWorkflowDispatchInputs).orEmpty()
            if (inputs.isEmpty()) {
                _uiState.update { it.copy(isLoadingDispatchInputs = false) }
                dispatchWorkflow(workflow, ref, emptyMap())
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingDispatchInputs = false,
                        dispatchingWorkflow = workflow,
                        dispatchInputs = inputs
                    )
                }
            }
        }
    }

    fun dismissDispatchDialog() {
        _uiState.update { it.copy(dispatchingWorkflow = null, dispatchInputs = emptyList()) }
    }

    fun dispatchWorkflow(
        workflow: RepoWorkflow,
        ref: String = _uiState.value.activeBranch,
        inputs: Map<String, String> = emptyMap()
    ) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(dispatchingWorkflow = null, dispatchInputs = emptyList()) }
            gitHubRepository.dispatchWorkflow(repo.ownerLogin, repo.name, workflow.id, ref, inputs).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已触发工作流 ${workflow.name} ($ref)") }
                    loadActions()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun loadReleases() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReleases = true, releasesPage = 1, hasMoreReleases = false, errorMessage = null) }
            gitHubRepository.listReleases(repo.ownerLogin, repo.name, page = 1).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            releases = list,
                            releasesPage = 1,
                            hasMoreReleases = list.size >= 20,
                            isLoadingReleases = false,
                            loadedTabs = it.loadedTabs + RepoTabId.RELEASES
                        )
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(isLoadingReleases = false, errorMessage = e.message) } }
            )
        }
    }

    fun loadMoreReleases() {
        val st = _uiState.value
        val repo = st.repo ?: return
        if (st.isLoadingReleases || st.isLoadingMoreReleases || !st.hasMoreReleases) return
        val nextPage = st.releasesPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreReleases = true) }
            gitHubRepository.listReleases(repo.ownerLogin, repo.name, page = nextPage).fold(
                onSuccess = { more ->
                    _uiState.update { cur ->
                        cur.copy(
                            releases = (cur.releases + more).distinctBy { it.id },
                            releasesPage = nextPage,
                            hasMoreReleases = more.size >= 20,
                            isLoadingMoreReleases = false
                        )
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(isLoadingMoreReleases = false, errorMessage = e.message) } }
            )
        }
    }

    fun focusReleaseTag(tag: String) {
        _uiState.update { it.copy(highlightedReleaseTag = tag) }
        selectTab(RepoTabId.RELEASES)
    }

    fun openIssueByNumber(number: Int) {
        val st = _uiState.value
        val repo = st.repo ?: return
        val existing = st.issues.firstOrNull { it.number == number }
        if (existing != null) {
            openIssueDetail(existing)
            return
        }
        viewModelScope.launch {
            val openList = gitHubRepository.listIssues(repo.ownerLogin, repo.name, "open", page = 1).getOrDefault(emptyList())
            val found = openList.firstOrNull { it.number == number }
                ?: gitHubRepository.listIssues(repo.ownerLogin, repo.name, "closed", page = 1).getOrDefault(emptyList())
                    .firstOrNull { it.number == number }
            if (found != null) {
                openIssueDetail(found)
            } else {
                val prFound = st.pullRequests.firstOrNull { it.number == number }
                    ?: gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, "open", page = 1).getOrDefault(emptyList())
                        .firstOrNull { it.number == number }
                    ?: gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, "closed", page = 1).getOrDefault(emptyList())
                        .firstOrNull { it.number == number }
                if (prFound != null) {
                    openPrDetail(prFound)
                } else {
                    selectTab(RepoTabId.ISSUES)
                }
            }
        }
    }

    fun openPrByNumber(number: Int) {
        val st = _uiState.value
        val repo = st.repo ?: return
        val existing = st.pullRequests.firstOrNull { it.number == number }
        if (existing != null) {
            openPrDetail(existing)
            return
        }
        viewModelScope.launch {
            val openList = gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, "open", page = 1).getOrDefault(emptyList())
            val found = openList.firstOrNull { it.number == number }
                ?: gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, "closed", page = 1).getOrDefault(emptyList())
                    .firstOrNull { it.number == number }
            if (found != null) {
                openPrDetail(found)
            } else {
                selectTab(RepoTabId.PULL_REQUESTS)
            }
        }
    }

    fun createRelease(tagName: String, name: String, body: String, isPrerelease: Boolean) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.createRelease(repo.ownerLogin, repo.name, tagName, name, body, isPrerelease).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已发布 Release $tagName") }
                    loadReleases()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun updateRelease(releaseId: Long, tagName: String, name: String, body: String, isPrerelease: Boolean) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.updateRelease(repo.ownerLogin, repo.name, releaseId, tagName, name, body, isPrerelease).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已更新 Release $tagName") }
                    loadReleases()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun deleteRelease(releaseId: Long, tagName: String = "", deleteTag: Boolean = false) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.deleteRelease(repo.ownerLogin, repo.name, releaseId).fold(
                onSuccess = {
                    if (deleteTag && tagName.isNotBlank()) {
                        gitHubRepository.deleteTag(repo.ownerLogin, repo.name, tagName).fold(
                            onSuccess = {
                                _uiState.update { it.copy(actionMessage = "已删除 Release 与 Tag $tagName") }
                                loadBranchesAndTags()
                            },
                            onFailure = { e ->
                                _uiState.update { it.copy(errorMessage = "已删除 Release，但删除 Tag 失败: ${e.message}") }
                            }
                        )
                    } else {
                        _uiState.update { it.copy(actionMessage = "已删除 Release") }
                    }
                    loadReleases()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            )
        }
    }

    fun loadBranchesAndTags() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null) }
            val branches = gitHubRepository.listBranches(repo.ownerLogin, repo.name).getOrDefault(_uiState.value.branches)
            val tags = gitHubRepository.listTags(repo.ownerLogin, repo.name).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    branches = branches,
                    tags = tags,
                    isLoadingBranchesTags = false
                )
            }
        }
    }

    fun createBranch(newBranchName: String, fromCommitSha: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.createBranch(repo.ownerLogin, repo.name, newBranchName, fromCommitSha).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已创建分支 $newBranchName") }
                    loadBranchesAndTags()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, errorMessage = e.message ?: "创建分支失败") }
                }
            )
        }
    }

    fun mergeBranches(base: String, head: String, commitMessage: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.mergeBranches(
                owner = repo.ownerLogin,
                repo = repo.name,
                base = base,
                head = head,
                commitMessage = commitMessage.trim().ifBlank { null }
            ).fold(
                onSuccess = { msg ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, actionMessage = msg) }
                    loadBranchesAndTags()
                    loadCommits(repo, _uiState.value.activeBranch)
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, errorMessage = e.message ?: "合并分支失败") }
                }
            )
        }
    }

    fun deleteBranch(branchName: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.deleteBranch(repo.ownerLogin, repo.name, branchName).fold(
                onSuccess = {
                    val fallbackBranch = if (_uiState.value.activeBranch == branchName) repo.defaultBranch else _uiState.value.activeBranch
                    _uiState.update { it.copy(activeBranch = fallbackBranch, actionMessage = "已删除分支 $branchName") }
                    loadBranchesAndTags()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, errorMessage = e.message ?: "删除分支失败") }
                }
            )
        }
    }

    fun createTag(tagName: String, commitSha: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.createTag(repo.ownerLogin, repo.name, tagName, commitSha).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已创建标签 $tagName") }
                    loadBranchesAndTags()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, errorMessage = e.message ?: "创建标签失败") }
                }
            )
        }
    }

    fun deleteTag(tagName: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranchesTags = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.deleteTag(repo.ownerLogin, repo.name, tagName).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已删除标签 $tagName") }
                    loadBranchesAndTags()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingBranchesTags = false, errorMessage = e.message ?: "删除标签失败") }
                }
            )
        }
    }

    fun syncFork(branch: String = _uiState.value.activeBranch) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingFork = true, errorMessage = null, actionMessage = null) }
            gitHubRepository.syncFork(repo.ownerLogin, repo.name, branch).fold(
                onSuccess = { res ->
                    _uiState.update { it.copy(isSyncingFork = false, actionMessage = res.message) }
                    loadBranchesAndTags()
                    if (_uiState.value.selectedTab == RepoTabId.COMMITS) {
                        loadCommits(repo, branch)
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isSyncingFork = false, errorMessage = e.message ?: "同步上游失败") }
                }
            )
        }
    }

    fun uploadReleaseAsset(releaseId: Long, fileUri: Uri, fileName: String, mimeType: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(uploadingReleaseId = releaseId, errorMessage = null, actionMessage = null) }
            gitHubRepository.uploadReleaseAsset(repo.ownerLogin, repo.name, releaseId, fileUri, fileName, mimeType).fold(
                onSuccess = {
                    _uiState.update { it.copy(uploadingReleaseId = null, actionMessage = "已上传附件 $fileName") }
                    loadReleases()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(uploadingReleaseId = null, errorMessage = e.message ?: "上传附件失败") }
                }
            )
        }
    }

    fun deleteReleaseAsset(assetId: Long, assetName: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.deleteReleaseAsset(repo.ownerLogin, repo.name, assetId).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已删除附件 $assetName") }
                    loadReleases()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "删除附件失败") }
                }
            )
        }
    }

    fun compareRefs(base: String, head: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isComparing = true, compareError = null, compareResult = null) }
            gitHubRepository.compareCommits(repo.ownerLogin, repo.name, base, head).fold(
                onSuccess = { res -> _uiState.update { it.copy(compareResult = res, isComparing = false) } },
                onFailure = { e -> _uiState.update { it.copy(isComparing = false, compareError = e.message ?: "对比失败") } }
            )
        }
    }

    fun editComment(commentId: Long, newBody: String, isPr: Boolean) {
        val repo = _uiState.value.repo ?: return
        if (newBody.isBlank()) return
        viewModelScope.launch {
            gitHubRepository.updateIssueComment(repo.ownerLogin, repo.name, commentId, newBody).fold(
                onSuccess = { updated ->
                    _uiState.update { st ->
                        if (isPr) st.copy(prComments = st.prComments.map { if (it.id == commentId) updated else it }, actionMessage = "评论已更新")
                        else st.copy(issueComments = st.issueComments.map { if (it.id == commentId) updated else it }, actionMessage = "评论已更新")
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: "更新评论失败") } }
            )
        }
    }

    fun deleteComment(commentId: Long, isPr: Boolean) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.deleteIssueComment(repo.ownerLogin, repo.name, commentId).fold(
                onSuccess = {
                    _uiState.update { st ->
                        if (isPr) st.copy(prComments = st.prComments.filterNot { it.id == commentId }, actionMessage = "评论已删除")
                        else st.copy(issueComments = st.issueComments.filterNot { it.id == commentId }, actionMessage = "评论已删除")
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: "删除评论失败") } }
            )
        }
    }

    fun addCommentReaction(commentId: Long, content: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.addIssueCommentReaction(repo.ownerLogin, repo.name, commentId, content).fold(
                onSuccess = { _uiState.update { it.copy(actionMessage = "已添加表情回应") } },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: "添加表情回应失败") } }
            )
        }
    }

    fun togglePrState(pr: RepoPullRequest) {
        val repo = _uiState.value.repo ?: return
        val nextState = if (pr.state == "open") "closed" else "open"
        viewModelScope.launch {
            gitHubRepository.updatePullRequestState(repo.ownerLogin, repo.name, pr.number, nextState).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            selectedPr = updated,
                            actionMessage = if (nextState == "closed") "已关闭 PR #${pr.number}" else "已重新打开 PR #${pr.number}"
                        )
                    }
                    loadPullRequests()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: "更新 PR 状态失败") } }
            )
        }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun downloadReleaseAsset(
        asset: RepoReleaseAsset,
        onApkReadyToInstall: (File) -> Unit,
        onOpenInBrowser: (String) -> Unit
    ) {
        val cfg = uiPreferencesStorage.getConfigSync()
        val isApk = asset.name.endsWith(".apk", ignoreCase = true)
        if (isApk && cfg.releaseApkBehavior == ReleaseApkBehavior.OPEN_IN_BROWSER) {
            val targetUrl = DownloadProxyHelper.applyProxyIfEnabled(asset.downloadUrl, cfg)
            _uiState.update { it.copy(errorMessage = null, actionMessage = "正在通过浏览器打开下载链接…") }
            onOpenInBrowser(targetUrl)
            return
        }

        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingAssetId = asset.id,
                    activeDownloadLabel = asset.name,
                    downloadProgress = null,
                    downloadProgressText = "准备下载…",
                    errorMessage = null,
                    actionMessage = null
                )
            }
            if (isApk && cfg.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_AND_INSTALL) {
                gitHubRepository.downloadReleaseApkToCache(
                    downloadUrl = asset.downloadUrl,
                    fileName = asset.name,
                    onProgress = { read, total -> updateDownloadProgress(asset.name, read, total) }
                ).fold(
                    onSuccess = { apkFile ->
                        _uiState.update {
                            it.copy(
                                downloadingAssetId = null,
                                activeDownloadLabel = null,
                                downloadProgress = null,
                                downloadProgressText = null,
                                actionMessage = "APK 下载完成，正在调起默认安装器…"
                            )
                        }
                        onApkReadyToInstall(apkFile)
                    },
                    onFailure = { e ->
                        if (e is CancellationException) return@fold
                        _uiState.update {
                            it.copy(
                                downloadingAssetId = null,
                                activeDownloadLabel = null,
                                downloadProgress = null,
                                downloadProgressText = null,
                                errorMessage = e.message ?: "下载 APK 失败"
                            )
                        }
                    }
                )
            } else {
                gitHubRepository.downloadReleaseAssetToDownloads(
                    downloadUrl = asset.downloadUrl,
                    fileName = asset.name,
                    onProgress = { read, total -> updateDownloadProgress(asset.name, read, total) }
                ).fold(
                    onSuccess = { savedPath ->
                        _uiState.update {
                            it.copy(
                                downloadingAssetId = null,
                                activeDownloadLabel = null,
                                downloadProgress = null,
                                downloadProgressText = null,
                                actionMessage = "已下载文件至 $savedPath"
                            )
                        }
                    },
                    onFailure = { e ->
                        if (e is CancellationException) return@fold
                        _uiState.update {
                            it.copy(
                                downloadingAssetId = null,
                                activeDownloadLabel = null,
                                downloadProgress = null,
                                downloadProgressText = null,
                                errorMessage = e.message ?: "下载附件失败"
                            )
                        }
                    }
                )
            }
        }
    }

    fun loadMoreCommits() {
        val s = _uiState.value
        val repo = s.repo ?: return
        if (s.isLoadingCommits || s.isLoadingMoreCommits || !s.hasMoreCommits) return
        val nextPage = s.commitsPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreCommits = true) }
            gitHubRepository.listCommits(repo.ownerLogin, repo.name, s.activeBranch, page = nextPage).fold(
                onSuccess = { more ->
                    _uiState.update { st ->
                        st.copy(
                            commits = (st.commits + more).distinctBy { it.sha },
                            commitsPage = nextPage,
                            hasMoreCommits = more.size >= 25,
                            isLoadingMoreCommits = false
                        )
                    }
                },
                onFailure = { _uiState.update { it.copy(isLoadingMoreCommits = false) } }
            )
        }
    }

    fun loadMoreIssues() {
        val s = _uiState.value
        val repo = s.repo ?: return
        if (s.isLoadingIssues || s.isLoadingMoreIssues || !s.hasMoreIssues) return
        val nextPage = s.issuesPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreIssues = true) }
            gitHubRepository.listIssues(repo.ownerLogin, repo.name, s.issueFilterState, page = nextPage).fold(
                onSuccess = { more ->
                    _uiState.update { st ->
                        st.copy(
                            issues = (st.issues + more).distinctBy { it.id },
                            issuesPage = nextPage,
                            hasMoreIssues = more.size >= 30,
                            isLoadingMoreIssues = false
                        )
                    }
                },
                onFailure = { _uiState.update { it.copy(isLoadingMoreIssues = false) } }
            )
        }
    }

    fun loadMorePrs() {
        val s = _uiState.value
        val repo = s.repo ?: return
        if (s.isLoadingPrs || s.isLoadingMorePrs || !s.hasMorePrs) return
        val nextPage = s.prsPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMorePrs = true) }
            gitHubRepository.listPullRequests(repo.ownerLogin, repo.name, s.prFilterState, page = nextPage).fold(
                onSuccess = { more ->
                    _uiState.update { st ->
                        st.copy(
                            pullRequests = (st.pullRequests + more).distinctBy { it.id },
                            prsPage = nextPage,
                            hasMorePrs = more.size >= 30,
                            isLoadingMorePrs = false
                        )
                    }
                },
                onFailure = { _uiState.update { it.copy(isLoadingMorePrs = false) } }
            )
        }
    }

    fun loadCommunity() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingCommunity = true,
                    contributorsError = null,
                    stargazersError = null,
                    forksError = null
                )
            }
            val contribRes = gitHubRepository.listRepoContributors(repo.ownerLogin, repo.name)
            val starRes = gitHubRepository.listRepoStargazers(repo.ownerLogin, repo.name)
            val forkRes = gitHubRepository.listRepoForks(repo.ownerLogin, repo.name)

            fun formatErr(e: Throwable?, target: String): String? {
                val msg = e?.message ?: return null
                return if (msg.contains("403") || msg.contains("Resource not accessible", ignoreCase = true)) {
                    "当前 Token 权限受限（HTTP 403），无法读取该仓库的$target。改用 Classic PAT / OAuth 登录，或在 Fine-grained PAT 中开启 Public Repositories 只读权限即可查看。"
                } else {
                    msg
                }
            }

            _uiState.update {
                it.copy(
                    contributors = contribRes.getOrDefault(emptyList()),
                    stargazers = starRes.getOrDefault(emptyList()),
                    forks = forkRes.getOrDefault(emptyList()),
                    contributorsError = formatErr(contribRes.exceptionOrNull(), "贡献者列表"),
                    stargazersError = formatErr(starRes.exceptionOrNull(), "Star 用户列表"),
                    forksError = formatErr(forkRes.exceptionOrNull(), "Forks 列表"),
                    isLoadingCommunity = false
                )
            }
        }
    }

    fun loadRepoLabels() {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.listRepoLabels(repo.ownerLogin, repo.name).onSuccess { labels ->
                _uiState.update { it.copy(repoLabels = labels) }
            }
        }
    }

    fun createPullRequest(title: String, body: String, head: String, base: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.createPullRequest(repo.ownerLogin, repo.name, title, body, head, base).fold(
                onSuccess = { pr ->
                    _uiState.update { it.copy(actionMessage = "已发起 Pull Request #${pr.number}") }
                    loadPullRequests()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "发起 PR 失败") }
                }
            )
        }
    }

    fun submitPrReview(pullNumber: Int, event: String, body: String) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.submitPullRequestReview(repo.ownerLogin, repo.name, pullNumber, event, body).fold(
                onSuccess = {
                    val label = when (event) {
                        "APPROVE" -> "已批准 (Approve)"
                        "REQUEST_CHANGES" -> "已请求修改"
                        else -> "已提交审查评论"
                    }
                    _uiState.update { it.copy(actionMessage = "PR #$pullNumber $label") }
                    _uiState.value.selectedPr?.let { openPrDetail(it) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "提交 PR 审查失败") }
                }
            )
        }
    }

    fun updateLabelsAndAssignees(number: Int, labels: List<String>, assignees: List<String>, isPr: Boolean) {
        val repo = _uiState.value.repo ?: return
        viewModelScope.launch {
            gitHubRepository.updateIssueLabelsAndAssignees(repo.ownerLogin, repo.name, number, labels, assignees).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionMessage = "已更新 #$number 的标签与指派人") }
                    if (isPr) loadPullRequests() else loadIssues()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "更新标签与指派人失败") }
                }
            )
        }
    }

    fun openJobFullLog(job: RepoWorkflowJob) {
        val repo = _uiState.value.repo ?: return
        _uiState.update {
            it.copy(
                viewingJobLogTitle = job.name,
                viewingJobFullLog = null,
                isLoadingJobFullLog = true
            )
        }
        viewModelScope.launch {
            gitHubRepository.getWorkflowJobFullLog(repo.ownerLogin, repo.name, job.id).fold(
                onSuccess = { text ->
                    _uiState.update { it.copy(viewingJobFullLog = text, isLoadingJobFullLog = false) }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            viewingJobFullLog = "读取日志失败: ${e.message ?: "未知错误"}",
                            isLoadingJobFullLog = false
                        )
                    }
                }
            )
        }
    }

    fun closeJobFullLog() {
        _uiState.update { it.copy(viewingJobLogTitle = null, viewingJobFullLog = null, isLoadingJobFullLog = false) }
    }

    fun downloadSourceZip() {
        val repo = _uiState.value.repo ?: return
        val branch = _uiState.value.activeBranch
        val label = "${repo.name}-$branch.zip"
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingSourceZip = true,
                    activeDownloadLabel = label,
                    downloadProgress = null,
                    downloadProgressText = "准备下载…",
                    errorMessage = null,
                    actionMessage = null
                )
            }
            gitHubRepository.downloadRepoSourceZip(
                owner = repo.ownerLogin,
                repo = repo.name,
                branch = branch,
                onProgress = { read, total -> updateDownloadProgress(label, read, total) }
            ).fold(
                onSuccess = { savedPath ->
                    _uiState.update {
                        it.copy(
                            isDownloadingSourceZip = false,
                            activeDownloadLabel = null,
                            downloadProgress = null,
                            downloadProgressText = null,
                            actionMessage = "源码已下载至 $savedPath"
                        )
                    }
                },
                onFailure = { e ->
                    if (e is CancellationException) return@fold
                    _uiState.update {
                        it.copy(
                            isDownloadingSourceZip = false,
                            activeDownloadLabel = null,
                            downloadProgress = null,
                            downloadProgressText = null,
                            errorMessage = e.message ?: "下载源码 ZIP 失败"
                        )
                    }
                }
            )
        }
    }
}
