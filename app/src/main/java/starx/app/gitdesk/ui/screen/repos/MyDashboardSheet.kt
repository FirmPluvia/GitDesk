package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.domain.model.ActivityFeedItem
import starx.app.gitdesk.domain.model.DashboardIssueItem
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.repository.AuthRepository
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import javax.inject.Inject

enum class DashboardTab(val label: String) {
    ASSIGNED_ISSUES("指派给我"),
    REVIEW_REQUESTED("待我 Review"),
    MENTIONED("提及我"),
    MY_PRS("我发起的 PR"),
    ACTIVITY_FEED("动态流")
}

data class MyDashboardUiState(
    val selectedTab: DashboardTab = DashboardTab.ASSIGNED_ISSUES,
    val items: List<DashboardIssueItem> = emptyList(),
    val activities: List<ActivityFeedItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class MyDashboardViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyDashboardUiState())
    val uiState: StateFlow<MyDashboardUiState> = _uiState.asStateFlow()

    fun selectTab(tab: DashboardTab) {
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null) }
        loadCurrentTab()
    }

    fun loadCurrentTab() {
        val tab = _uiState.value.selectedTab
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (tab) {
                DashboardTab.ASSIGNED_ISSUES -> loadSearch("is:open is:issue assignee:@me")
                DashboardTab.REVIEW_REQUESTED -> loadSearch("is:open is:pr review-requested:@me")
                DashboardTab.MENTIONED -> loadSearch("is:open mentions:@me")
                DashboardTab.MY_PRS -> loadSearch("is:open is:pr author:@me")
                DashboardTab.ACTIVITY_FEED -> {
                    val login = authRepository.activeAccount.firstOrNull()?.login
                    if (login.isNullOrBlank()) {
                        _uiState.update { it.copy(isLoading = false, errorMessage = I18nCatalog.t("请先登录 GitHub 账号", "Please sign in to GitHub first")) }
                        return@launch
                    }
                    gitHubRepository.listReceivedEvents(login).fold(
                        onSuccess = { list ->
                            _uiState.update { it.copy(activities = list, isLoading = false) }
                        },
                        onFailure = { err ->
                            _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: I18nCatalog.t("加载动态流失败", "Failed to load activity feed")) }
                        }
                    )
                }
            }
        }
    }

    private suspend fun loadSearch(query: String) {
        gitHubRepository.searchDashboardIssues(query).fold(
            onSuccess = { list ->
                _uiState.update { it.copy(items = list, isLoading = false) }
            },
            onFailure = { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: I18nCatalog.t("加载待办失败", "Failed to load items")) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDashboardSheet(
    onOpenRepo: (owner: String, repoName: String, initialTab: RepoTabId) -> Unit,
    onDismiss: () -> Unit,
    viewModel: MyDashboardViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadCurrentTab()
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(_i18n.t("个人工作台"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::loadCurrentTab) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DashboardTab.entries) { tab ->
                    FilterChip(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(_i18n.t(tab.label)) }
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.selectedTab == DashboardTab.ACTIVITY_FEED -> {
                    if (state.activities.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(_i18n.t("暂无最近动态"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.activities, key = { it.id }) { ev ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val parts = ev.repoFullName.split("/")
                                            if (parts.size == 2) {
                                                onOpenRepo(parts[0], parts[1], RepoTabId.OVERVIEW)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!ev.actorAvatarUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = ev.actorAvatarUrl,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ev.actorLogin,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = ev.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = ev.createdAt.take(10),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.items.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(_i18n.t("当前分类暂无待办条目"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.items, key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val parts = item.repoFullName.split("/")
                                            if (parts.size == 2) {
                                                val targetTab = if (item.isPullRequest) RepoTabId.PULL_REQUESTS else RepoTabId.ISSUES
                                                onOpenRepo(parts[0], parts[1], targetTab)
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${item.repoFullName} #${item.number}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = _i18n.t("@${item.authorLogin} • 评论 ${item.commentsCount} • 更新于 ${item.updatedAt.take(10)}", "@${item.authorLogin} • ${item.commentsCount} comments • Updated ${item.updatedAt.take(10)}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
