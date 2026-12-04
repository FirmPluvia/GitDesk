package com.gitdrop.app.ui.screen.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoFilter
import com.gitdrop.app.domain.repository.AuthRepository
import com.gitdrop.app.domain.repository.GitHubRepository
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
    val isLoadingBranches: Boolean = false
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
            gitHubRepository.listRepositories().fold(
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
            it.copy(selectedRepo = repo, selectedRepoBranches = emptyList(), isLoadingBranches = true)
        }
        viewModelScope.launch {
            gitHubRepository.listBranches(repo.ownerLogin, repo.name).fold(
                onSuccess = { branches ->
                    _uiState.update { it.copy(selectedRepoBranches = branches, isLoadingBranches = false) }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingBranches = false) }
                }
            )
        }
    }

    fun dismissRepoDetails() {
        _uiState.update { it.copy(selectedRepo = null, selectedRepoBranches = emptyList()) }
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
