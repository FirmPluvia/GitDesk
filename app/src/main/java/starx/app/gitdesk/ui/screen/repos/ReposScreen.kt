package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.components.FriendlyErrorCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Bookmark
import starx.app.gitdesk.ui.components.RepoListSkeleton
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.GitHubRepoDetail
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoFilter
import starx.app.gitdesk.domain.model.RepoListScope
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.ReposTopBarActionId
import starx.app.gitdesk.domain.model.UpdateRepoParams
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.SearchHistoryStorage
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.ui.components.CompactSearchBar
import starx.app.gitdesk.ui.components.LiquidGlassPillButton
import starx.app.gitdesk.ui.components.SearchHistoryRow
import starx.app.gitdesk.ui.components.liquidGlassBackdrop
import starx.app.gitdesk.ui.components.rememberLiquidGlassBackdropState
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.theme.LocalLiquidGlassMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReposScreen(
    isLoggedIn: Boolean = true,
    onLoginClick: () -> Unit = {},
    viewModel: ReposViewModel = hiltViewModel(),
    detailViewModel: RepoDetailViewModel = hiltViewModel(),
    codeBrowserViewModel: CodeBrowserViewModel = hiltViewModel(),
    secretsViewModel: SecretsViewModel = hiltViewModel(),
    organizationsViewModel: OrganizationsViewModel = hiltViewModel(),
    accessWebhooksViewModel: RepoAccessWebhooksViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    var activeRepoDetail by remember { mutableStateOf<GitHubRepo?>(null) }
    var showCodeBrowser by remember { mutableStateOf(false) }
    var showRepoSecrets by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showOrganizationsSheet by remember { mutableStateOf(false) }
    var showAccessWebhooksSheet by remember { mutableStateOf(false) }
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    var showDashboardSheet by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 720

    if (!isLoggedIn && activeRepoDetail == null) {
        val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = strings["repos.title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "guest_signin_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = _i18n.t("当前为访客模式", "Browsing as Guest"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = _i18n.t(
                                    "可在「探索」页收藏感兴趣的公开仓库到本地，登录后可一键同步为 GitHub Star",
                                    "Bookmark public repos locally from Explore, and sync them to GitHub Stars anytime after signing in"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onLoginClick) {
                                Text(_i18n.t("登录 GitHub 账号", "Sign In to GitHub"))
                            }
                        }
                    }
                }
                if (state.localBookmarks.isNotEmpty()) {
                    item(key = "guest_bookmarks_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = _i18n.t("本地收藏夹 (${state.localBookmarks.size})", "Local Bookmarks (${state.localBookmarks.size})"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    items(state.localBookmarks, key = { "bm_${it.fullName}" }) { repo ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    detailViewModel.openRepo(repo)
                                    activeRepoDetail = repo
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = repo.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!repo.description.isNullOrBlank()) {
                                        Text(
                                            text = repo.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.removeLocalBookmark(repo.fullName) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = _i18n.t("移除收藏", "Remove bookmark"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val repoListContent: @Composable (Modifier) -> Unit = { listModifier ->
        Column(modifier = listModifier) {
            val visibleTopBarActions = remember(uiConfig.reposTopBarActionOrder, uiConfig.hiddenReposTopBarActions) {
                uiConfig.visibleReposTopBarActions()
            }
            TopAppBar(
                title = {
                    Text(
                        text = strings["repos.title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        visibleTopBarActions.forEach { action ->
                            when (action) {
                                ReposTopBarActionId.COMMAND_PALETTE -> IconButton(
                                    onClick = { showCommandPalette = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Bolt,
                                        contentDescription = _i18n.t("快捷命令面板", "Command Palette"),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                ReposTopBarActionId.DASHBOARD -> IconButton(
                                    onClick = { showDashboardSheet = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Dashboard,
                                        contentDescription = _i18n.t("个人工作台"),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                ReposTopBarActionId.NOTIFICATIONS -> IconButton(
                                    onClick = {
                                        viewModel.loadNotifications()
                                        showNotificationsSheet = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.unreadNotificationCount > 0) {
                                                Badge {
                                                    Text(
                                                        text = if (state.unreadNotificationCount > 99) "99+" else "${state.unreadNotificationCount}"
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = _i18n.t("通知中心"),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                ReposTopBarActionId.ORGANIZATIONS -> IconButton(
                                    onClick = {
                                        organizationsViewModel.loadOrganizations()
                                        showOrganizationsSheet = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Groups,
                                        contentDescription = _i18n.t("我的组织"),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                ReposTopBarActionId.CREATE_REPO -> IconButton(
                                    onClick = viewModel::openCreateDialog,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = _i18n.t("新建仓库"),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                ReposTopBarActionId.REFRESH -> IconButton(
                                    onClick = viewModel::refreshCurrentScope,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = _i18n.t("刷新"),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            )

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                RepoListScope.entries.forEachIndexed { idx, scope ->
                    SegmentedButton(
                        selected = state.listScope == scope,
                        onClick = { viewModel.selectListScope(scope) },
                        shape = SegmentedButtonDefaults.itemShape(idx, RepoListScope.entries.size)
                    ) {
                        Text(strings.repoScopeLabel(scope))
                    }
                }
            }

            CompactSearchBar(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = strings["repos.search_hint"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.commitSearchHistory() }),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            val repoHistorySuggestions = remember(state.searchHistory, state.searchQuery) {
                SearchHistoryStorage.filterSuggestions(state.searchHistory, state.searchQuery)
            }
            SearchHistoryRow(
                history = repoHistorySuggestions,
                onSelect = viewModel::applyHistoryQuery,
                onRemove = viewModel::removeHistoryQuery,
                onClearAll = viewModel::clearSearchHistory
            )

            val availableLanguages = remember(state.repos, state.starredRepos, state.listScope) {
                val src = if (state.listScope == RepoListScope.MY_REPOS) state.repos else state.starredRepos
                src.mapNotNull { it.language?.takeIf { l -> l.isNotBlank() } }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(8)
                    .map { it.key }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RepoFilter.entries) { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        label = { Text(strings.repoFilterLabel(filter)) }
                    )
                }
                items(availableLanguages) { lang ->
                    FilterChip(
                        selected = state.selectedLanguage == lang,
                        onClick = { viewModel.selectLanguage(lang) },
                        label = { Text(lang) }
                    )
                }
            }

            if (state.isShowingOfflineCache && state.filteredRepos.isNotEmpty()) {
                val timeLabel = remember(state.offlineCacheTimestampMs) {
                    state.offlineCacheTimestampMs?.let { ts ->
                        java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ts))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (timeLabel != null) {
                                _i18n.t("当前显示离线缓存 · 更新于 $timeLabel", "Showing offline cache · Updated $timeLabel")
                            } else {
                                _i18n.t("当前显示离线缓存数据", "Showing offline cached data")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = viewModel::refreshCurrentScope,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(_i18n.t("刷新", "Refresh"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            val floatingBottomPadding = LocalFloatingBottomBarPadding.current
            val liquidGlassMode = LocalLiquidGlassMode.current
            val reposListState = rememberLazyListState()
            val scrollScope = rememberCoroutineScope()
            val showScrollToTop by remember {
                derivedStateOf { reposListState.firstVisibleItemIndex >= 4 }
            }
            val scrollFabBackdrop = rememberLiquidGlassBackdropState()

            Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = viewModel::refreshCurrentScope,
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassBackdrop(
                        state = scrollFabBackdrop,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        enabled = liquidGlassMode != LiquidGlassMode.OFF && showScrollToTop
                    )
            ) {
                when {
                    state.isLoading && state.filteredRepos.isEmpty() -> {
                        RepoListSkeleton(
                            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding)
                        )
                    }
                    state.errorMessage != null && state.repos.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            FriendlyErrorCard(
                                errorMessage = state.errorMessage!!,
                                onRetry = viewModel::refreshCurrentScope,
                                onLoginClick = onLoginClick
                            )
                        }
                    }
                    state.filteredRepos.isEmpty() && !state.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(strings["repos.empty"], color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            state = reposListState,
                            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (state.localBookmarks.isNotEmpty()) {
                                item(key = "sync_local_bookmarks_banner") {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = _i18n.t(
                                                    "本地收藏夹有 ${state.localBookmarks.size} 个仓库",
                                                    "${state.localBookmarks.size} local bookmarks waiting"
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = viewModel::syncLocalBookmarksToStars,
                                                enabled = !state.isSyncingBookmarks
                                            ) {
                                                Text(
                                                    if (state.isSyncingBookmarks) _i18n.t("同步中…", "Syncing…")
                                                    else _i18n.t("一键转为 Star", "Sync to Stars")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            items(state.filteredRepos, key = { it.id }) { repo ->
                                RepoCard(
                                    repo = repo,
                                    isPinned = repo.id in state.pinnedRepoIds,
                                    onTogglePin = { viewModel.togglePinRepo(repo.id) },
                                    onClick = {
                                        viewModel.commitSearchHistory()
                                        detailViewModel.openRepo(repo)
                                        activeRepoDetail = repo
                                    }
                                )
                            }
                            val hasMore = if (state.listScope == RepoListScope.MY_REPOS) state.hasMoreMyRepos else state.hasMoreStarred
                            if (hasMore && state.searchQuery.isBlank()) {
                                item {
                                    OutlinedButton(
                                        onClick = viewModel::loadMoreCurrentScope,
                                        enabled = !state.isLoadingMore,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (state.isLoadingMore) strings["repos.loading_more"] else strings["repos.load_more"])
                                    }
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToTop,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp + floatingBottomPadding)
            ) {
                LiquidGlassPillButton(
                    backdropState = scrollFabBackdrop,
                    mode = liquidGlassMode,
                    onClick = { scrollScope.launch { reposListState.animateScrollToItem(0) } }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = _i18n.t("回到顶部", "Back to top"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = _i18n.t("顶部", "Top"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            }
        }
    }

    if (isWideScreen) {
        Row(modifier = Modifier.fillMaxSize()) {
            repoListContent(Modifier.width(360.dp).fillMaxHeight())
            VerticalDivider()
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (activeRepoDetail != null) {
                    RepoDetailScreen(
                        onBack = { activeRepoDetail = null },
                        onOpenCodeBrowser = { repo, branch, branches, initialPath, openAsFile ->
                            codeBrowserViewModel.openRepository(
                                owner = repo.ownerLogin,
                                repoName = repo.name,
                                branch = branch,
                                branches = branches,
                                initialPath = initialPath,
                                openAsFile = openAsFile
                            )
                            showCodeBrowser = true
                        },
                        onOpenSettings = { repo ->
                            viewModel.openRepoSettings(repo)
                        },
                        onOpenSecrets = { repo ->
                            secretsViewModel.openRepo(repo.ownerLogin, repo.name)
                            showRepoSecrets = true
                        },
                        viewModel = detailViewModel
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = _i18n.t("在左侧选择一个仓库以查看详情"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            repoListContent(Modifier.fillMaxSize())
            if (activeRepoDetail != null) {
                RepoDetailScreen(
                    onBack = { activeRepoDetail = null },
                    onOpenCodeBrowser = { repo, branch, branches, initialPath, openAsFile ->
                        codeBrowserViewModel.openRepository(
                            owner = repo.ownerLogin,
                            repoName = repo.name,
                            branch = branch,
                            branches = branches,
                            initialPath = initialPath,
                            openAsFile = openAsFile
                        )
                        showCodeBrowser = true
                    },
                    onOpenSettings = { repo ->
                        viewModel.openRepoSettings(repo)
                    },
                    onOpenSecrets = { repo ->
                        secretsViewModel.openRepo(repo.ownerLogin, repo.name)
                        showRepoSecrets = true
                    },
                    viewModel = detailViewModel
                )
            }
        }
    }

    if (showOrganizationsSheet) {
        OrganizationsSheet(
            viewModel = organizationsViewModel,
            onOpenRepo = { repo ->
                detailViewModel.openRepo(repo)
                activeRepoDetail = repo
            },
            onDismiss = { showOrganizationsSheet = false }
        )
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            repos = state.repos + state.starredRepos,
            onOpenRepo = { owner, repoName, initialTab ->
                showCommandPalette = false
                val existing = (state.repos + state.starredRepos).firstOrNull {
                    it.ownerLogin.equals(owner, ignoreCase = true) && it.name.equals(repoName, ignoreCase = true)
                }
                val targetRepo = existing ?: GitHubRepo(
                    id = "$owner/$repoName".hashCode().toLong(),
                    name = repoName,
                    fullName = "$owner/$repoName",
                    ownerLogin = owner,
                    description = null,
                    isPrivate = false,
                    isFork = false,
                    isArchived = false,
                    defaultBranch = "main",
                    language = null,
                    stargazersCount = 0,
                    updatedAt = "",
                    htmlUrl = "https://github.com/$owner/$repoName"
                )
                detailViewModel.openRepo(targetRepo)
                detailViewModel.selectTab(initialTab)
                activeRepoDetail = targetRepo
            },
            onOpenDashboard = { showDashboardSheet = true },
            onOpenNotifications = {
                viewModel.loadNotifications()
                showNotificationsSheet = true
            },
            onOpenOrganizations = {
                organizationsViewModel.loadOrganizations()
                showOrganizationsSheet = true
            },
            onCreateRepo = viewModel::openCreateDialog,
            onRefreshRepos = viewModel::refreshCurrentScope,
            onDismiss = { showCommandPalette = false }
        )
    }

    if (showDashboardSheet) {
        MyDashboardSheet(
            onOpenRepo = { owner, repoName, initialTab ->
                showDashboardSheet = false
                val existing = (state.repos + state.starredRepos).firstOrNull {
                    it.ownerLogin.equals(owner, ignoreCase = true) && it.name.equals(repoName, ignoreCase = true)
                }
                val targetRepo = existing ?: GitHubRepo(
                    id = "$owner/$repoName".hashCode().toLong(),
                    name = repoName,
                    fullName = "$owner/$repoName",
                    ownerLogin = owner,
                    description = null,
                    isPrivate = false,
                    isFork = false,
                    isArchived = false,
                    defaultBranch = "main",
                    language = null,
                    stargazersCount = 0,
                    updatedAt = "",
                    htmlUrl = "https://github.com/$owner/$repoName"
                )
                detailViewModel.openRepo(targetRepo)
                detailViewModel.selectTab(initialTab)
                activeRepoDetail = targetRepo
            },
            onDismiss = { showDashboardSheet = false }
        )
    }

    if (showAccessWebhooksSheet) {
        RepoAccessWebhooksSheet(
            viewModel = accessWebhooksViewModel,
            onDismiss = { showAccessWebhooksSheet = false }
        )
    }

    if (showCodeBrowser) {
        CodeBrowserSheet(
            onDismiss = { showCodeBrowser = false },
            viewModel = codeBrowserViewModel
        )
    }

    if (state.showCreateDialog) {
        CreateRepositoryDialog(
            isLoading = state.isCreatingRepo,
            errorMessage = state.createRepoError,
            onDismiss = viewModel::dismissCreateDialog,
            onCreate = viewModel::createRepository
        )
    }

    if (state.showSettingsSheet) {
        RepoSettingsSheet(
            detail = state.repoDetail,
            branches = state.selectedRepoBranches,
            isLoading = state.isSavingSettings,
            statusMessage = state.settingsMessage,
            onSave = viewModel::saveRepoSettings,
            onOpenSecrets = { detail ->
                viewModel.dismissRepoSettings()
                secretsViewModel.openRepo(detail.ownerLogin, detail.name)
                showRepoSecrets = true
            },
            onOpenAccessWebhooks = { detail ->
                viewModel.dismissRepoSettings()
                accessWebhooksViewModel.openRepo(detail.ownerLogin, detail.name)
                showAccessWebhooksSheet = true
            },
            onDelete = {
                viewModel.deleteCurrentRepository()
                activeRepoDetail = null
            },
            onDismiss = viewModel::dismissRepoSettings
        )
    }

    if (showRepoSecrets) {
        RepoSecretsSheet(
            viewModel = secretsViewModel,
            onDismiss = { showRepoSecrets = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = state.notifications,
            includeRead = state.includeReadNotifications,
            isLoading = state.isLoadingNotifications,
            errorMessage = state.notificationsError,
            onToggleIncludeRead = { include -> viewModel.loadNotifications(include) },
            onRefresh = { viewModel.loadNotifications() },
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onMarkRead = viewModel::markNotificationRead,
            onOpenNotification = { item ->
                viewModel.markNotificationRead(item)
                showNotificationsSheet = false
                val targetTab = when (item.subjectType) {
                    "PullRequest" -> RepoTabId.PULL_REQUESTS
                    "Release" -> RepoTabId.RELEASES
                    "Commit" -> RepoTabId.COMMITS
                    "Issue" -> RepoTabId.ISSUES
                    else -> null
                }
                detailViewModel.openRepo(item.repo, initialTab = targetTab)
                activeRepoDetail = item.repo
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
fun CreateRepositoryDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, isPrivate: Boolean, autoInit: Boolean, gitignore: String?, license: String?) -> Unit
) {
    val _i18n = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var autoInit by remember { mutableStateOf(false) }
    var gitignore by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(_i18n.t("新建 GitHub 仓库")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(_i18n.t("仓库名称 *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(_i18n.t("简介（可选）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(_i18n.t("私有仓库 (Private)"))
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(_i18n.t("初始化 README"))
                    Switch(checked = autoInit, onCheckedChange = { autoInit = it })
                }
                OutlinedTextField(
                    value = gitignore,
                    onValueChange = { gitignore = it },
                    label = { Text(_i18n.t(".gitignore 模板（如 Android / Python）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it },
                    label = { Text(_i18n.t("开源协议（如 mit / apache-2.0）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        description,
                        isPrivate,
                        autoInit,
                        gitignore.trim().ifBlank { null },
                        license.trim().ifBlank { null }
                    )
                },
                enabled = !isLoading && name.isNotBlank()
            ) {
                Text(if (isLoading) _i18n.t("创建中…") else _i18n.t("创建"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(_i18n.t("取消"))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoSettingsSheet(
    detail: GitHubRepoDetail?,
    branches: List<RepoBranch>,
    isLoading: Boolean,
    statusMessage: String?,
    onSave: (UpdateRepoParams) -> Unit,
    onOpenSecrets: (GitHubRepoDetail) -> Unit,
    onOpenAccessWebhooks: (GitHubRepoDetail) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                if (statusMessage != null) {
                    Text(statusMessage, color = MaterialTheme.colorScheme.error)
                } else {
                    CircularProgressIndicator()
                }
            }
        } else {
            var name by remember(detail.id) { mutableStateOf(detail.name) }
            var description by remember(detail.id) { mutableStateOf(detail.description.orEmpty()) }
            var homepage by remember(detail.id) { mutableStateOf(detail.homepage.orEmpty()) }
            var topicsText by remember(detail.id) { mutableStateOf(detail.topics.joinToString(", ")) }
            var isPrivate by remember(detail.id) { mutableStateOf(detail.isPrivate) }
            var defaultBranch by remember(detail.id) { mutableStateOf(detail.defaultBranch) }
            var isArchived by remember(detail.id) { mutableStateOf(detail.isArchived) }
            var hasIssues by remember(detail.id) { mutableStateOf(detail.hasIssues) }
            var hasWiki by remember(detail.id) { mutableStateOf(detail.hasWiki) }
            var hasProjects by remember(detail.id) { mutableStateOf(detail.hasProjects) }
            var hasDiscussions by remember(detail.id) { mutableStateOf(detail.hasDiscussions) }
            var branchMenuExpanded by remember { mutableStateOf(false) }

            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    ),
                    title = {
                        Column {
                            Text(_i18n.t("仓库设置"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(detail.fullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                        }
                    }
                )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(_i18n.t("仓库名称")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(_i18n.t("描述")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = homepage, onValueChange = { homepage = it }, label = { Text("Homepage URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topicsText, onValueChange = { topicsText = it }, label = { Text(_i18n.t("Topics（逗号分隔）")) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (branches.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { branchMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(_i18n.t("默认分支: $defaultBranch", "Default branch: $defaultBranch"), modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                            branches.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.name) },
                                    onClick = {
                                        defaultBranch = b.name
                                        branchMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                SettingSwitchRow(_i18n.t("私有仓库 (Private)"), isPrivate) { isPrivate = it }
                SettingSwitchRow(_i18n.t("开启 Issues"), hasIssues) { hasIssues = it }
                SettingSwitchRow(_i18n.t("开启 Wiki"), hasWiki) { hasWiki = it }
                SettingSwitchRow(_i18n.t("开启 Projects"), hasProjects) { hasProjects = it }
                SettingSwitchRow(_i18n.t("开启 Discussions"), hasDiscussions) { hasDiscussions = it }
                SettingSwitchRow(_i18n.t("归档仓库 (Archived)"), isArchived) { isArchived = it }

                if (statusMessage != null) {
                    Text(
                        text = statusMessage,
                        color = if (statusMessage.contains(_i18n.t("已保存"))) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        onSave(
                            UpdateRepoParams(
                                name = name,
                                description = description,
                                homepage = homepage,
                                isPrivate = isPrivate,
                                defaultBranch = defaultBranch,
                                isArchived = isArchived,
                                hasIssues = hasIssues,
                                hasWiki = hasWiki,
                                hasProjects = hasProjects,
                                hasDiscussions = hasDiscussions,
                                topics = topicsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        )
                    },
                    enabled = !isLoading && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isLoading) _i18n.t("保存中…") else _i18n.t("保存设置"))
                }

                OutlinedButton(
                    onClick = { onOpenSecrets(detail) },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(_i18n.t("管理仓库 Secrets & Variables"))
                }

                OutlinedButton(
                    onClick = { onOpenAccessWebhooks(detail) },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(LocalStrings.current["repo.manage_access_webhooks"])
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(_i18n.t("删除此仓库"))
                }
            }
            }

            if (showDeleteConfirm) {
                var confirmInput by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text(_i18n.t("确认删除仓库")) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(_i18n.t("此操作不可逆！请输入仓库名 ${detail.name} 以确认删除（不区分大小写）：", "This action cannot be undone! Enter repo name ${detail.name} to confirm (case-insensitive):"))
                            OutlinedTextField(
                                value = confirmInput,
                                onValueChange = { confirmInput = it },
                                placeholder = { Text(detail.name) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            enabled = confirmInput.trim().equals(detail.name, ignoreCase = true) ||
                                confirmInput.trim().equals(detail.fullName, ignoreCase = true),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(_i18n.t("确认永久删除"))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text(_i18n.t("取消"))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RepoCard(
    repo: GitHubRepo,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit
) {
    val _i18n = LocalStrings.current
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (repo.isPrivate) Icons.Default.Lock else Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = repo.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) _i18n.t("取消置顶") else _i18n.t("置顶仓库"),
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            if (!repo.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!repo.language.isNullOrBlank()) {
                    Text(
                        text = repo.language,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = repo.stargazersCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = _i18n.t("默认分支: ${repo.defaultBranch}", "Default branch: ${repo.defaultBranch}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
