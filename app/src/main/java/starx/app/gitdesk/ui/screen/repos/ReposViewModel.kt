package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.data.local.LocalBookmarkStorage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.OfflineCacheStorage
import starx.app.gitdesk.data.local.SearchHistoryStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.model.CreateRepoParams
import starx.app.gitdesk.domain.model.GitHubNotification
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoListScope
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
import starx.app.gitdesk.ui.i18n.I18nCatalog

data class ReposUiState(
    val listScope: RepoListScope = RepoListScope.MY_REPOS,
    val repos: List<GitHubRepo> = emptyList(),
    val starredRepos: List<GitHubRepo> = emptyList(),
    val filteredRepos: List<GitHubRepo> = emptyList(),
    val pinnedRepoIds: Set<Long> = emptySet(),
    val searchQuery: String = "",
    val searchHistory: List<String> = emptyList(),
    val selectedFilter: RepoFilter = RepoFilter.ALL,
    val selectedLanguage: String? = null,
    // Notifications
    val notifications: List<GitHubNotification> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val includeReadNotifications: Boolean = false,
    val isLoadingNotifications: Boolean = false,
    val notificationsError: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val myReposPage: Int = 1,
    val hasMoreMyRepos: Boolean = true,
    val starredPage: Int = 1,
    val hasMoreStarred: Boolean = true,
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
    val settingsMessage: String? = null,
    val localBookmarks: List<GitHubRepo> = emptyList(),
    val isSyncingBookmarks: Boolean = false,
    val bookmarkSyncMessage: String? = null,
    val isShowingOfflineCache: Boolean = false,
    val offlineCacheTimestampMs: Long? = null
)

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val authRepository: AuthRepository,
    private val offlineCacheStorage: OfflineCacheStorage,
    private val searchHistoryStorage: SearchHistoryStorage,
    private val localBookmarkStorage: LocalBookmarkStorage,
    private val uiPreferencesStorage: UiPreferencesStorage
) : ViewModel() {

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _uiState = MutableStateFlow(
        ReposUiState(pinnedRepoIds = offlineCacheStorage.loadPinnedRepoIds())
    )
    val uiState: StateFlow<ReposUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            localBookmarkStorage.bookmarks.collect { bookmarks ->
                _uiState.update { it.copy(localBookmarks = bookmarks) }
            }
        }
        viewModelScope.launch {
            searchHistoryStorage.repoHistory.collect { history ->
                _uiState.update { it.copy(searchHistory = history) }
            }
        }
        viewModelScope.launch {
            authRepository.activeAccount.collect { account ->
                if (account != null) {
                    val cachedMy = offlineCacheStorage.loadRepos("my_${account.id}")
                    val cachedStarred = offlineCacheStorage.loadRepos("starred_${account.id}")
                    if (cachedMy.isNotEmpty() || cachedStarred.isNotEmpty()) {
                        val ts = offlineCacheStorage.getReposCacheTimestamp("my_${account.id}")
                            ?: offlineCacheStorage.getReposCacheTimestamp("starred_${account.id}")
                        _uiState.update { st ->
                            val activeList = if (st.listScope == RepoListScope.MY_REPOS) cachedMy else cachedStarred
                            st.copy(
                                repos = cachedMy,
                                starredRepos = cachedStarred,
                                filteredRepos = applyFilters(activeList, st.searchQuery, st.selectedFilter),
                                isShowingOfflineCache = true,
                                offlineCacheTimestampMs = ts
                            )
                        }
                    }
                    loadRepos()
                    loadNotifications(includeRead = false)
                } else {
                    _uiState.update { ReposUiState() }
                }
            }
        }
    }

    fun selectListScope(scope: RepoListScope) {
        _uiState.update { state ->
            val source = if (scope == RepoListScope.MY_REPOS) state.repos else state.starredRepos
            state.copy(
                listScope = scope,
                filteredRepos = applyFilters(source, state.searchQuery, state.selectedFilter),
                errorMessage = null
            )
        }
        if (scope == RepoListScope.STARRED && _uiState.value.starredRepos.isEmpty()) {
            loadStarredRepos()
        }
    }

    fun refreshCurrentScope() {
        if (_uiState.value.listScope == RepoListScope.STARRED) {
            loadStarredRepos()
        } else {
            loadRepos()
        }
    }


    fun loadMoreCurrentScope() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore) return
        if (s.listScope == RepoListScope.MY_REPOS) {
            if (!s.hasMoreMyRepos) return
            val nextPage = s.myReposPage + 1
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                gitHubRepository.listRepositories(page = nextPage, perPage = 100).fold(
                    onSuccess = { more ->
                        _uiState.update { st ->
                            val merged = (st.repos + more).distinctBy { it.id }
                            st.copy(
                                repos = merged,
                                myReposPage = nextPage,
                                hasMoreMyRepos = more.size >= 100,
                                filteredRepos = applyFilters(merged, st.searchQuery, st.selectedFilter),
                                isLoadingMore = false
                            )
                        }
                    },
                    onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                )
            }
        } else {
            if (!s.hasMoreStarred) return
            val nextPage = s.starredPage + 1
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                gitHubRepository.listStarredRepositories(page = nextPage, perPage = 100).fold(
                    onSuccess = { more ->
                        _uiState.update { st ->
                            val merged = (st.starredRepos + more).distinctBy { it.id }
                            st.copy(
                                starredRepos = merged,
                                starredPage = nextPage,
                                hasMoreStarred = more.size >= 100,
                                filteredRepos = applyFilters(merged, st.searchQuery, st.selectedFilter),
                                isLoadingMore = false
                            )
                        }
                    },
                    onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                )
            }
        }
    }

    fun loadRepos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.listRepositories(page = 1, perPage = 100).fold(
                onSuccess = { list ->
                    authRepository.activeAccount.value?.let { acc ->
                        offlineCacheStorage.saveRepos("my_${acc.id}", list)
                    }
                    _uiState.update { state ->
                        val activeList = if (state.listScope == RepoListScope.MY_REPOS) list else state.starredRepos
                        state.copy(
                            repos = list,
                            myReposPage = 1,
                            hasMoreMyRepos = list.size >= 100,
                            filteredRepos = applyFilters(activeList, state.searchQuery, state.selectedFilter),
                            isLoading = false,
                            isShowingOfflineCache = false,
                            offlineCacheTimestampMs = null
                        )
                    }
                },
                onFailure = { err ->
                    val accId = authRepository.activeAccount.value?.id
                    val ts = accId?.let { offlineCacheStorage.getReposCacheTimestamp("my_$it") }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isShowingOfflineCache = it.repos.isNotEmpty(),
                            offlineCacheTimestampMs = ts ?: it.offlineCacheTimestampMs,
                            errorMessage = err.message ?: I18nCatalog.t("加载仓库失败", "Failed to load repositories")
                        )
                    }
                }
            )
        }
    }

    fun loadStarredRepos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.listStarredRepositories(page = 1, perPage = 100).fold(
                onSuccess = { list ->
                    authRepository.activeAccount.value?.let { acc ->
                        offlineCacheStorage.saveRepos("starred_${acc.id}", list)
                    }
                    _uiState.update { state ->
                        val activeList = if (state.listScope == RepoListScope.STARRED) list else state.repos
                        state.copy(
                            starredRepos = list,
                            starredPage = 1,
                            hasMoreStarred = list.size >= 100,
                            filteredRepos = applyFilters(activeList, state.searchQuery, state.selectedFilter),
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: I18nCatalog.t("加载 Starred 仓库失败", "Failed to load starred repositories"))
                    }
                }
            )
        }
    }

    fun loadNotifications(includeRead: Boolean = _uiState.value.includeReadNotifications) {
        viewModelScope.launch {
            val accKey = authRepository.activeAccount.value?.id?.toString() ?: "default"
            val cached = offlineCacheStorage.loadNotifications(accKey, includeRead)
            _uiState.update {
                it.copy(
                    includeReadNotifications = includeRead,
                    isLoadingNotifications = true,
                    notifications = if (cached.isNotEmpty() && it.notifications.isEmpty()) cached else it.notifications,
                    notificationsError = null
                )
            }
            gitHubRepository.listNotifications(includeRead = includeRead).fold(
                onSuccess = { list ->
                    offlineCacheStorage.saveNotifications(accKey, includeRead, list)
                    _uiState.update {
                        it.copy(
                            notifications = list,
                            unreadNotificationCount = list.count { n -> n.unread },
                            isLoadingNotifications = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingNotifications = false,
                            notifications = if (it.notifications.isEmpty() && cached.isNotEmpty()) cached else it.notifications,
                            notificationsError = if (cached.isNotEmpty()) I18nCatalog.t("网络不可用，已展示离线缓存通知", "Network unavailable; showing cached notifications") else (err.message ?: I18nCatalog.t("获取通知失败", "Failed to load notifications"))
                        )
                    }
                }
            )
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            gitHubRepository.markAllNotificationsRead().onSuccess {
                loadNotifications(_uiState.value.includeReadNotifications)
            }.onFailure { err ->
                _uiState.update { it.copy(notificationsError = err.message) }
            }
        }
    }

    fun markNotificationRead(notification: GitHubNotification) {
        if (!notification.unread) return
        viewModelScope.launch {
            gitHubRepository.markNotificationRead(notification.id).onSuccess {
                _uiState.update { state ->
                    val updated = state.notifications.map {
                        if (it.id == notification.id) it.copy(unread = false) else it
                    }.let { list ->
                        if (state.includeReadNotifications) list else list.filter { it.unread }
                    }
                    state.copy(
                        notifications = updated,
                        unreadNotificationCount = updated.count { it.unread }
                    )
                }
            }
        }
    }

    fun commitSearchHistory() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isNotBlank()) {
            searchHistoryStorage.addRepoQuery(q)
        }
    }

    fun applyHistoryQuery(query: String) {
        updateSearchQuery(query)
        searchHistoryStorage.addRepoQuery(query)
    }

    fun removeHistoryQuery(query: String) {
        searchHistoryStorage.removeRepoQuery(query)
    }

    fun clearSearchHistory() {
        searchHistoryStorage.clearRepoHistory()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val source = if (state.listScope == RepoListScope.MY_REPOS) state.repos else state.starredRepos
            state.copy(
                searchQuery = query,
                filteredRepos = applyFilters(source, query, state.selectedFilter)
            )
        }
    }

    fun selectFilter(filter: RepoFilter) {
        _uiState.update { state ->
            val source = if (state.listScope == RepoListScope.MY_REPOS) state.repos else state.starredRepos
            state.copy(
                selectedFilter = filter,
                filteredRepos = applyFilters(source, state.searchQuery, filter)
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
            _uiState.update { it.copy(createRepoError = I18nCatalog.t("请输入仓库名称", "Please enter repository name")) }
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
                    _uiState.update { it.copy(isCreatingRepo = false, createRepoError = err.message ?: I18nCatalog.t("创建失败", "Failed to create repository")) }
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
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: I18nCatalog.t("加载设置失败", "Failed to load settings"))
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
                            settingsMessage = I18nCatalog.t("仓库设置已保存", "Repository settings saved")
                        )
                    }
                    loadRepos()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: I18nCatalog.t("保存失败", "Failed to save"))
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
                        it.copy(isSavingSettings = false, settingsMessage = err.message ?: I18nCatalog.t("删除失败", "Failed to delete"))
                    }
                }
            )
        }
    }

    fun selectLanguage(language: String?) {
        _uiState.update { s ->
            val nextLang = if (s.selectedLanguage == language) null else language
            val source = if (s.listScope == RepoListScope.MY_REPOS) s.repos else s.starredRepos
            s.copy(
                selectedLanguage = nextLang,
                filteredRepos = applyFilters(source, s.searchQuery, s.selectedFilter, s.pinnedRepoIds, nextLang)
            )
        }
    }

    fun togglePinRepo(repoId: Long) {
        _uiState.update { s ->
            val nextPinned = if (repoId in s.pinnedRepoIds) s.pinnedRepoIds - repoId else s.pinnedRepoIds + repoId
            offlineCacheStorage.savePinnedRepoIds(nextPinned)
            val source = if (s.listScope == RepoListScope.MY_REPOS) s.repos else s.starredRepos
            s.copy(
                pinnedRepoIds = nextPinned,
                filteredRepos = applyFilters(source, s.searchQuery, s.selectedFilter, nextPinned, s.selectedLanguage)
            )
        }
    }

    private fun applyFilters(
        repos: List<GitHubRepo>,
        query: String,
        filter: RepoFilter,
        pinnedIds: Set<Long> = _uiState.value.pinnedRepoIds,
        selectedLanguage: String? = _uiState.value.selectedLanguage
    ): List<GitHubRepo> {
        return repos.filter { repo ->
            val matchesFilter = when (filter) {
                RepoFilter.ALL -> true
                RepoFilter.PUBLIC -> !repo.isPrivate
                RepoFilter.PRIVATE -> repo.isPrivate
                RepoFilter.FORK -> repo.isFork
            }
            val matchesLanguage = selectedLanguage.isNullOrBlank() ||
                repo.language.equals(selectedLanguage, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                repo.fullName.contains(query, ignoreCase = true) ||
                (repo.description?.contains(query, ignoreCase = true) == true) ||
                (repo.language?.contains(query, ignoreCase = true) == true)
            matchesFilter && matchesLanguage && matchesQuery
        }.sortedByDescending { it.id in pinnedIds }
    }

    fun removeLocalBookmark(fullName: String) {
        localBookmarkStorage.removeBookmark(fullName)
    }

    fun syncLocalBookmarksToStars() {
        val list = _uiState.value.localBookmarks
        if (list.isEmpty() || _uiState.value.isSyncingBookmarks) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingBookmarks = true, bookmarkSyncMessage = null) }
            var synced = 0
            list.forEach { repo ->
                if (gitHubRepository.setStarred(repo.ownerLogin, repo.name, true).isSuccess) {
                    localBookmarkStorage.removeBookmark(repo.fullName)
                    synced++
                }
            }
            _uiState.update {
                it.copy(
                    isSyncingBookmarks = false,
                    bookmarkSyncMessage = I18nCatalog.t(
                        "已将 $synced 个本地收藏同步为 GitHub Star",
                        "Synced $synced local bookmarks to GitHub Stars"
                    )
                )
            }
        }
    }
}
