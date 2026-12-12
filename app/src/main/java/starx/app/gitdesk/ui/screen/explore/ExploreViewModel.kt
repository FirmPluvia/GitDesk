package starx.app.gitdesk.ui.screen.explore

import starx.app.gitdesk.data.local.LocalBookmarkStorage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.SearchHistoryStorage
import starx.app.gitdesk.domain.model.ExploreCodeItem
import starx.app.gitdesk.domain.model.ExploreSearchType
import starx.app.gitdesk.domain.model.ExploreSortOrder
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.TrendingRange
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.i18n.I18nCatalog
import java.time.LocalDate
import javax.inject.Inject

data class ExploreUiState(
    val searchQuery: String = "",
    val searchHistory: List<String> = emptyList(),
    val searchType: ExploreSearchType = ExploreSearchType.REPOS,
    val sortOrder: ExploreSortOrder = ExploreSortOrder.STARS,
    val trendingRange: TrendingRange = TrendingRange.WEEKLY,
    val selectedLanguage: String = "全部",
    val repos: List<GitHubRepo> = emptyList(),
    val users: List<ExploreUserItem> = emptyList(),
    val codeResults: List<ExploreCodeItem> = emptyList(),
    val selectedUser: ExploreUserItem? = null,
    val selectedUserRepos: List<GitHubRepo> = emptyList(),
    val isLoadingUserRepos: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val forkingRepoFullName: String? = null,
    val forkedRepo: GitHubRepo? = null,
    val starredRepoNames: Set<String> = emptySet(),
    val localBookmarkedNames: Set<String> = emptySet(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val searchHistoryStorage: SearchHistoryStorage,
    private val localBookmarkStorage: LocalBookmarkStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    val languages = listOf("全部", "Kotlin", "Java", "Python", "TypeScript", "Go", "Rust", "C++")

    init {
        viewModelScope.launch {
            localBookmarkStorage.bookmarks.collect { list ->
                _uiState.update { it.copy(localBookmarkedNames = list.map { r -> r.fullName }.toSet()) }
            }
        }
        viewModelScope.launch {
            searchHistoryStorage.exploreHistory.collect { history ->
                _uiState.update { it.copy(searchHistory = history) }
            }
        }
        search()
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun applyHistoryQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        search()
    }

    fun removeHistoryQuery(query: String) {
        searchHistoryStorage.removeExploreQuery(query)
    }

    fun clearSearchHistory() {
        searchHistoryStorage.clearExploreHistory()
    }

    fun selectSearchType(type: ExploreSearchType) {
        _uiState.update {
            it.copy(
                searchType = type,
                selectedUser = null,
                errorMessage = null,
                statusMessage = null
            )
        }
        if (type == ExploreSearchType.REPOS || type == ExploreSearchType.TRENDING || _uiState.value.searchQuery.isNotBlank()) {
            search()
        }
    }

    fun selectTrendingRange(range: TrendingRange) {
        _uiState.update { it.copy(trendingRange = range) }
        if (_uiState.value.searchType == ExploreSearchType.TRENDING) {
            search()
        }
    }

    fun selectSortOrder(order: ExploreSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
        if (_uiState.value.searchType == ExploreSearchType.REPOS) {
            search()
        }
    }

    fun selectLanguage(language: String) {
        _uiState.update { it.copy(selectedLanguage = language) }
        if (_uiState.value.searchType == ExploreSearchType.REPOS || _uiState.value.searchType == ExploreSearchType.TRENDING) {
            search()
        }
    }

    fun search() {
        val s = _uiState.value
        val rawQuery = s.searchQuery.trim()
        if (rawQuery.isNotBlank()) {
            searchHistoryStorage.addExploreQuery(rawQuery)
        }

        when (s.searchType) {
            ExploreSearchType.TRENDING -> {
                val since = LocalDate.now().minusDays(s.trendingRange.days).toString()
                val langClause = if (s.selectedLanguage != "全部") " language:${s.selectedLanguage}" else ""
                val kwPrefix = if (rawQuery.isNotBlank()) "$rawQuery " else ""
                val finalQuery = "${kwPrefix}created:>$since$langClause".trim()
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    gitHubRepository.searchRepositories(finalQuery, sort = "stars")
                        .onSuccess { list ->
                            _uiState.update { it.copy(repos = list, currentPage = 1, hasMore = list.size >= 30, isLoading = false) }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("加载热门趋势失败", "Failed to load trending"))
                            }
                        }
                }
            }
            ExploreSearchType.REPOS -> {
                val base = if (rawQuery.isBlank()) "stars:>500" else rawQuery
                val langClause = if (s.selectedLanguage != "全部") " language:${s.selectedLanguage}" else ""
                val finalQuery = "$base$langClause".trim()
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    gitHubRepository.searchRepositories(finalQuery, s.sortOrder.apiSort)
                        .onSuccess { list ->
                            _uiState.update { it.copy(repos = list, currentPage = 1, hasMore = list.size >= 30, isLoading = false) }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("搜索仓库失败", "Failed to search repositories"))
                            }
                        }
                }
            }
            ExploreSearchType.USERS -> {
                val finalQuery = if (rawQuery.isBlank()) "followers:>1000" else rawQuery
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    gitHubRepository.searchUsers(finalQuery)
                        .onSuccess { list ->
                            _uiState.update { it.copy(users = list, currentPage = 1, hasMore = list.size >= 30, isLoading = false) }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("搜索用户失败", "Failed to search users"))
                            }
                        }
                }
            }
            ExploreSearchType.CODE -> {
                if (rawQuery.isBlank()) {
                    _uiState.update {
                        it.copy(
                            codeResults = emptyList(),
                            isLoading = false,
                            errorMessage = I18nCatalog.t("请输入代码关键词（如 Jetpack Compose、Retrofit）", "Enter code keywords (e.g. Jetpack Compose, Retrofit)")
                        )
                    }
                    return
                }
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    gitHubRepository.searchCode(rawQuery)
                        .onSuccess { list ->
                            _uiState.update { it.copy(codeResults = list, currentPage = 1, hasMore = list.size >= 30, isLoading = false) }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("搜索代码失败", "Failed to search code"))
                            }
                        }
                }
            }
        }
    }


    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        val nextPage = s.currentPage + 1
        val rawQuery = s.searchQuery.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            when (s.searchType) {
                ExploreSearchType.TRENDING -> {
                    val since = LocalDate.now().minusDays(s.trendingRange.days).toString()
                    val langClause = if (s.selectedLanguage != "全部") " language:${s.selectedLanguage}" else ""
                    val kwPrefix = if (rawQuery.isNotBlank()) "$rawQuery " else ""
                    gitHubRepository.searchRepositories("${kwPrefix}created:>$since$langClause".trim(), sort = "stars", page = nextPage).fold(
                        onSuccess = { more ->
                            _uiState.update { st ->
                                st.copy(
                                    repos = (st.repos + more).distinctBy { it.id },
                                    currentPage = nextPage,
                                    hasMore = more.size >= 30,
                                    isLoadingMore = false
                                )
                            }
                        },
                        onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                    )
                }
                ExploreSearchType.REPOS -> {
                    val base = if (rawQuery.isBlank()) "stars:>500" else rawQuery
                    val langClause = if (s.selectedLanguage != "全部") " language:${s.selectedLanguage}" else ""
                    gitHubRepository.searchRepositories("$base$langClause".trim(), s.sortOrder.apiSort, page = nextPage).fold(
                        onSuccess = { more ->
                            _uiState.update { st ->
                                st.copy(
                                    repos = (st.repos + more).distinctBy { it.id },
                                    currentPage = nextPage,
                                    hasMore = more.size >= 30,
                                    isLoadingMore = false
                                )
                            }
                        },
                        onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                    )
                }
                ExploreSearchType.USERS -> {
                    val finalQuery = if (rawQuery.isBlank()) "followers:>1000" else rawQuery
                    gitHubRepository.searchUsers(finalQuery, page = nextPage).fold(
                        onSuccess = { more ->
                            _uiState.update { st ->
                                st.copy(
                                    users = (st.users + more).distinctBy { it.id },
                                    currentPage = nextPage,
                                    hasMore = more.size >= 30,
                                    isLoadingMore = false
                                )
                            }
                        },
                        onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                    )
                }
                ExploreSearchType.CODE -> {
                    if (rawQuery.isBlank()) {
                        _uiState.update { it.copy(isLoadingMore = false) }
                        return@launch
                    }
                    gitHubRepository.searchCode(rawQuery, page = nextPage).fold(
                        onSuccess = { more ->
                            _uiState.update { st ->
                                st.copy(
                                    codeResults = (st.codeResults + more).distinctBy { "${it.repo.fullName}/${it.path}/${it.sha}" },
                                    currentPage = nextPage,
                                    hasMore = more.size >= 30,
                                    isLoadingMore = false
                                )
                            }
                        },
                        onFailure = { _uiState.update { it.copy(isLoadingMore = false) } }
                    )
                }
            }
        }
    }

    fun openUserRepos(user: ExploreUserItem) {
        _uiState.update {
            it.copy(
                selectedUser = user,
                selectedUserRepos = emptyList(),
                isLoadingUserRepos = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            gitHubRepository.listUserPublicRepos(user.login)
                .onSuccess { list ->
                    _uiState.update { it.copy(selectedUserRepos = list, isLoadingUserRepos = false) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoadingUserRepos = false, errorMessage = e.message ?: I18nCatalog.t("加载用户仓库失败", "Failed to load user repositories"))
                    }
                }
        }
    }

    fun closeUserRepos() {
        _uiState.update { it.copy(selectedUser = null, selectedUserRepos = emptyList()) }
    }

    fun forkRepository(repo: GitHubRepo) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    forkingRepoFullName = repo.fullName,
                    statusMessage = null,
                    errorMessage = null
                )
            }
            gitHubRepository.forkRepository(repo.ownerLogin, repo.name)
                .onSuccess { forked ->
                    _uiState.update {
                        it.copy(
                            forkingRepoFullName = null,
                            forkedRepo = forked,
                            statusMessage = I18nCatalog.t("已 Fork 至 ${forked.fullName}", "Forked to ${forked.fullName}")
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            forkingRepoFullName = null,
                            errorMessage = e.message ?: I18nCatalog.t("Fork 失败", "Fork failed")
                        )
                    }
                }
        }
    }

    fun toggleStar(repo: GitHubRepo) {
        val currentlyStarred = repo.fullName in _uiState.value.starredRepoNames
        viewModelScope.launch {
            gitHubRepository.setStarred(repo.ownerLogin, repo.name, !currentlyStarred)
                .onSuccess {
                    _uiState.update { s ->
                        val nextSet = if (currentlyStarred) {
                            s.starredRepoNames - repo.fullName
                        } else {
                            s.starredRepoNames + repo.fullName
                        }
                        s.copy(
                            starredRepoNames = nextSet,
                            statusMessage = if (currentlyStarred) I18nCatalog.t("已取消 Star ${repo.fullName}", "Unstarred ${repo.fullName}") else I18nCatalog.t("已 Star ${repo.fullName}", "Starred ${repo.fullName}")
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: I18nCatalog.t("Star 操作失败", "Star action failed")) }
                }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null, forkedRepo = null) }
    }

    fun toggleLocalBookmark(repo: GitHubRepo) {
        val added = localBookmarkStorage.toggleBookmark(repo)
        _uiState.update {
            it.copy(
                statusMessage = if (added) {
                    I18nCatalog.t("已加入本地收藏夹：${repo.name}", "Bookmarked locally: ${repo.name}")
                } else {
                    I18nCatalog.t("已移出本地收藏夹：${repo.name}", "Removed local bookmark: ${repo.name}")
                }
            )
        }
    }
}
