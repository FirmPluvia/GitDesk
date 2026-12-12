package starx.app.gitdesk.ui.screen.explore

import starx.app.gitdesk.ui.components.FriendlyErrorCard
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmark
import starx.app.gitdesk.ui.components.RepoListSkeleton
import starx.app.gitdesk.ui.components.CompactSearchBar
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import starx.app.gitdesk.domain.model.ExploreCodeItem
import starx.app.gitdesk.domain.model.ExploreSearchType
import starx.app.gitdesk.domain.model.ExploreSortOrder
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.TrendingRange
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.SearchHistoryStorage
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.ui.components.LiquidGlassPillButton
import starx.app.gitdesk.ui.components.SearchHistoryRow
import starx.app.gitdesk.ui.components.liquidGlassBackdrop
import starx.app.gitdesk.ui.components.rememberLiquidGlassBackdropState
import starx.app.gitdesk.ui.components.rememberPredictiveBackModifier
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.theme.LocalLiquidGlassMode
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.screen.repos.CodeBrowserSheet
import starx.app.gitdesk.ui.screen.repos.CodeBrowserViewModel
import starx.app.gitdesk.ui.screen.repos.RepoDetailScreen
import starx.app.gitdesk.ui.screen.repos.RepoDetailViewModel
import starx.app.gitdesk.ui.screen.repos.RepoSecretsSheet
import starx.app.gitdesk.ui.screen.repos.SecretsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel = hiltViewModel(),
    detailViewModel: RepoDetailViewModel = hiltViewModel(),
    codeBrowserViewModel: CodeBrowserViewModel = hiltViewModel(),
    secretsViewModel: SecretsViewModel = hiltViewModel(),
    userProfileViewModel: UserProfileViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    var activeRepoDetail by remember { mutableStateOf<GitHubRepo?>(null) }
    var showCodeBrowser by remember { mutableStateOf(false) }
    var showRepoSecrets by remember { mutableStateOf(false) }
    var showUserProfileSheet by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val floatingBottomPadding = LocalFloatingBottomBarPadding.current
    val liquidGlassMode = LocalLiquidGlassMode.current
    val reposListState = rememberLazyListState()
    val scrollScope = rememberCoroutineScope()
    val showScrollToTop by remember(state.searchType) {
        derivedStateOf {
            (state.searchType == ExploreSearchType.REPOS || state.searchType == ExploreSearchType.TRENDING) &&
                reposListState.firstVisibleItemIndex >= 4
        }
    }
    val scrollFabBackdrop = rememberLiquidGlassBackdropState()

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
                // 探索页打开第三方公开仓库时不展示仓库删除/管理员设置
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl)))
                }
            },
            onOpenSecrets = { repo ->
                secretsViewModel.openRepo(repo.ownerLogin, repo.name)
                showRepoSecrets = true
            },
            viewModel = detailViewModel
        )
    } else if (state.selectedUser != null) {
        val user = state.selectedUser!!
        val userBackMod = rememberPredictiveBackModifier(onBack = viewModel::closeUserRepos)
        Column(modifier = Modifier.fillMaxSize().then(userBackMod)) {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(user.login, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = viewModel::closeUserRepos) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = _i18n.t("返回"))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(user.htmlUrl)))
                        }
                    }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = _i18n.t("在浏览器打开"))
                    }
                }
            )

            if (state.isLoadingUserRepos) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (state.selectedUserRepos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(_i18n.t("该用户暂无公开仓库"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.selectedUserRepos, key = { it.id }) { repo ->
                        ExploreRepoCard(
                            repo = repo,
                            isStarred = repo.fullName in state.starredRepoNames,
                            isForking = state.forkingRepoFullName == repo.fullName,
                            onClick = {
                                detailViewModel.openRepo(repo)
                                activeRepoDetail = repo
                            },
                            onStar = { viewModel.toggleStar(repo) },
                            onFork = { viewModel.forkRepository(repo) },
                            onCopyClone = {
                                clipboard.setText(AnnotatedString("https://github.com/${repo.fullName}.git"))
                            },
                            onOpenBrowser = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl)))
                                }
                            }
                        )
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(strings["explore.title"], fontWeight = FontWeight.SemiBold) },
                actions = {
                    if (state.searchType == ExploreSearchType.REPOS) {
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = _i18n.t("排序"))
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                ExploreSortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(_i18n.t(order.label)) },
                                        onClick = {
                                            sortMenuExpanded = false
                                            viewModel.selectSortOrder(order)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = viewModel::search) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            CompactSearchBar(
                value = state.searchQuery,
                onValueChange = viewModel::updateQuery,
                placeholder = when (state.searchType) {
                    ExploreSearchType.REPOS -> strings["explore.search_repos_hint"]
                    ExploreSearchType.TRENDING -> _i18n.t("筛选热门趋势关键词（可选）…")
                    ExploreSearchType.USERS -> strings["explore.search_users_hint"]
                    ExploreSearchType.CODE -> strings["explore.search_code_hint"]
                },
                onClear = {
                    viewModel.updateQuery("")
                    if (state.searchType == ExploreSearchType.REPOS || state.searchType == ExploreSearchType.TRENDING) viewModel.search()
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                trailingActions = {
                    IconButton(
                        onClick = viewModel::search,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = _i18n.t("搜索"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            val historySuggestions = remember(state.searchHistory, state.searchQuery) {
                SearchHistoryStorage.filterSuggestions(state.searchHistory, state.searchQuery)
            }
            SearchHistoryRow(
                history = historySuggestions,
                onSelect = viewModel::applyHistoryQuery,
                onRemove = viewModel::removeHistoryQuery,
                onClearAll = viewModel::clearSearchHistory
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ExploreSearchType.entries) { type ->
                    FilterChip(
                        selected = state.searchType == type,
                        onClick = { viewModel.selectSearchType(type) },
                        label = { Text(_i18n.t(type.label)) }
                    )
                }
            }

            if (state.searchType == ExploreSearchType.TRENDING) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TrendingRange.entries) { range ->
                        FilterChip(
                            selected = state.trendingRange == range,
                            onClick = { viewModel.selectTrendingRange(range) },
                            label = { Text(_i18n.t("${range.label}热门", "${_i18n.t(range.label)} Trending")) }
                        )
                    }
                }
            }

            if (state.searchType == ExploreSearchType.REPOS || state.searchType == ExploreSearchType.TRENDING) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.languages) { lang ->
                        FilterChip(
                            selected = state.selectedLanguage == lang,
                            onClick = { viewModel.selectLanguage(lang) },
                            label = { Text(if (lang == "全部") _i18n.t("全部") else lang) }
                        )
                    }
                }
            }

            if (state.statusMessage != null || state.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.errorMessage != null) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage ?: state.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.errorMessage != null) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (state.forkedRepo != null) {
                            TextButton(onClick = {
                                val target = state.forkedRepo!!
                                viewModel.dismissBanner()
                                detailViewModel.openRepo(target)
                                activeRepoDetail = target
                            }) {
                                Text(_i18n.t("打开 Fork"))
                            }
                        } else {
                            TextButton(onClick = viewModel::dismissBanner) {
                                Text(_i18n.t("关闭"))
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = viewModel::search,
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassBackdrop(
                        state = scrollFabBackdrop,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        enabled = liquidGlassMode != LiquidGlassMode.OFF && showScrollToTop
                    )
            ) {
                when (state.searchType) {
                    ExploreSearchType.REPOS, ExploreSearchType.TRENDING -> {
                        if (state.repos.isEmpty() && state.isLoading) {
                            RepoListSkeleton(
                                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding)
                            )
                        } else if (state.repos.isEmpty() && !state.isLoading && state.errorMessage != null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                FriendlyErrorCard(
                                    errorMessage = state.errorMessage!!,
                                    onRetry = viewModel::search
                                )
                            }
                        } else if (state.repos.isEmpty() && !state.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("暂无匹配的公开仓库"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                state = reposListState,
                                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.repos, key = { it.id }) { repo ->
                                    ExploreRepoCard(
                                        repo = repo,
                                        isStarred = repo.fullName in state.starredRepoNames,
                                        isBookmarked = repo.fullName in state.localBookmarkedNames,
                                        isForking = state.forkingRepoFullName == repo.fullName,
                                        onToggleBookmark = { viewModel.toggleLocalBookmark(repo) },
                                        onClick = {
                                            detailViewModel.openRepo(repo)
                                            activeRepoDetail = repo
                                        },
                                        onStar = { viewModel.toggleStar(repo) },
                                        onFork = { viewModel.forkRepository(repo) },
                                        onCopyClone = {
                                            clipboard.setText(AnnotatedString("https://github.com/${repo.fullName}.git"))
                                        },
                                        onOpenBrowser = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.htmlUrl)))
                                            }
                                        }
                                    )
                                }
                                if (state.hasMore) {
                                    item {
                                        OutlinedButton(
                                            onClick = viewModel::loadMore,
                                            enabled = !state.isLoadingMore,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (state.isLoadingMore) strings["repos.loading_more"] else strings["explore.load_more"])
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ExploreSearchType.USERS -> {
                        if (state.users.isEmpty() && !state.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("暂无匹配的用户或组织"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.users, key = { it.id }) { user ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { userProfileViewModel.loadUser(user.login); showUserProfileSheet = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = user.avatarUrl,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = user.login,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (user.type.equals("Organization", ignoreCase = true)) _i18n.t("组织 (Organization)") else _i18n.t("开发者 (User)"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            AssistChip(
                                                onClick = { userProfileViewModel.loadUser(user.login); showUserProfileSheet = true },
                                                label = { Text(strings["explore.view_profile"]) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ExploreSearchType.CODE -> {
                        if (state.codeResults.isEmpty() && !state.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("输入关键词以搜索 GitHub 公开代码"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.codeResults, key = { "${it.repo.fullName}/${it.path}/${it.sha}" }) { codeItem ->
                                    ExploreCodeCard(
                                        item = codeItem,
                                        onOpenRepo = {
                                            detailViewModel.openRepo(codeItem.repo)
                                            activeRepoDetail = codeItem.repo
                                        },
                                        onOpenCode = {
                                            codeBrowserViewModel.openRepository(
                                                owner = codeItem.repo.ownerLogin,
                                                repoName = codeItem.repo.name,
                                                branch = codeItem.repo.defaultBranch,
                                                branches = emptyList()
                                            )
                                            showCodeBrowser = true
                                        },
                                        onFork = { viewModel.forkRepository(codeItem.repo) }
                                    )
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

    if (showCodeBrowser) {
        CodeBrowserSheet(
            onDismiss = { showCodeBrowser = false },
            viewModel = codeBrowserViewModel
        )
    }

    if (showRepoSecrets) {
        RepoSecretsSheet(
            viewModel = secretsViewModel,
            onDismiss = { showRepoSecrets = false }
        )
    }

    if (showUserProfileSheet) {
        UserProfileSheet(
            viewModel = userProfileViewModel,
            onOpenRepo = { repo ->
                detailViewModel.openRepo(repo)
                activeRepoDetail = repo
            },
            onDismiss = { showUserProfileSheet = false }
        )
    }
}

@Composable
private fun ExploreRepoCard(
    repo: GitHubRepo,
    isStarred: Boolean,
    isBookmarked: Boolean = false,
    isForking: Boolean,
    onToggleBookmark: () -> Unit = {},
    onClick: () -> Unit,
    onStar: () -> Unit,
    onFork: () -> Unit,
    onCopyClone: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    val _i18n = LocalStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = repo.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (repo.isFork) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "Fork",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = _i18n.t("本地收藏", "Bookmark locally"),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!repo.description.isNullOrBlank()) {
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!repo.language.isNullOrBlank()) {
                        Text(
                            text = repo.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFE3B341),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onStar, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star",
                            tint = if (isStarred) Color(0xFFE3B341) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onFork, enabled = !isForking, modifier = Modifier.size(34.dp)) {
                        if (isForking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallSplit,
                                contentDescription = "Fork",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onCopyClone, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = _i18n.t("复制克隆链接"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onOpenBrowser, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = _i18n.t("在浏览器打开"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreCodeCard(
    item: ExploreCodeItem,
    onOpenRepo: () -> Unit,
    onOpenCode: () -> Unit,
    onFork: () -> Unit
) {
    val _i18n = LocalStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRepo)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "${item.repo.fullName} • ${item.path}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = onOpenCode, label = { Text(_i18n.t("浏览代码")) })
                AssistChip(onClick = onFork, label = { Text(_i18n.t("Fork 仓库")) })
            }
        }
    }
}
