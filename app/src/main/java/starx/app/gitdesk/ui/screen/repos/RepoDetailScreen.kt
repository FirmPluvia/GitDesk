package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import starx.app.gitdesk.data.local.ApkInstallerHelper
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.ReleaseApkBehavior
import starx.app.gitdesk.domain.model.OverviewItemId
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoCommitDetail
import starx.app.gitdesk.domain.model.RepoIssue
import starx.app.gitdesk.domain.model.RepoPullRequest
import starx.app.gitdesk.domain.model.RepoRelease
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.RepoWorkflowRun
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.ui.components.MarkdownEditorField
import starx.app.gitdesk.ui.components.MarkdownText
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.screen.explore.UserProfileSheet
import starx.app.gitdesk.ui.screen.explore.UserProfileViewModel
import starx.app.gitdesk.ui.screen.settings.CustomizationSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    onBack: () -> Unit,
    onOpenCodeBrowser: (repo: GitHubRepo, branch: String, branches: List<RepoBranch>) -> Unit,
    onOpenSettings: (repo: GitHubRepo) -> Unit,
    onOpenSecrets: (repo: GitHubRepo) -> Unit = {},
    viewModel: RepoDetailViewModel = hiltViewModel(),
    userProfileViewModel: UserProfileViewModel = hiltViewModel(),
    discussionsViewModel: RepoDiscussionsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val repo = state.repo ?: return
    var branchMenuExpanded by remember { mutableStateOf(false) }
    var showCreateIssueDialog by remember { mutableStateOf(false) }
    var showCreatePrDialog by remember { mutableStateOf(false) }
    var showCustomizationSheet by remember { mutableStateOf(false) }
    var showCreateReleaseDialog by remember { mutableStateOf(false) }
    var editingRelease by remember { mutableStateOf<RepoRelease?>(null) }
    var showBranchTagManager by remember { mutableStateOf(false) }
    var showCompareSheet by remember { mutableStateOf(false) }
    var showDiscussionsSheet by remember { mutableStateOf(false) }
    var communityInitialTab by remember { mutableStateOf<Int?>(null) }
    var showUserProfileSheet by remember { mutableStateOf(false) }

    val visibleTabs = remember(uiConfig.repoTabOrder, uiConfig.hiddenRepoTabs) {
        uiConfig.repoTabOrder.filter { !uiConfig.hiddenRepoTabs.contains(it) }
            .ifEmpty { listOf(RepoTabId.OVERVIEW) }
    }
    val activeTab = state.selectedTab
    val isActiveTabHiddenInTopBar = activeTab !in visibleTabs

    BackHandler {
        if (isActiveTabHiddenInTopBar) {
            viewModel.selectTab(visibleTabs.first())
        } else {
            onBack()
        }
    }

    val blockOuterHorizontalSwipe = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(x = available.x, y = 0f)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(x = available.x, y = 0f)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(blockOuterHorizontalSwipe),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column(modifier = Modifier.fillMaxWidth().padding(end = 4.dp)) {
                        Text(
                            text = repo.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = repo.ownerLogin,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                userProfileViewModel.loadUser(repo.ownerLogin)
                                showUserProfileSheet = true
                            }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isActiveTabHiddenInTopBar) {
                                viewModel.selectTab(visibleTabs.first())
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        IconButton(onClick = viewModel::toggleStar, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = if (state.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Star",
                                tint = if (state.isStarred) Color(0xFFE3B341) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        IconButton(onClick = viewModel::forkRepository, enabled = !state.isForking, modifier = Modifier.size(38.dp)) {
                            if (state.isForking) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CallSplit, contentDescription = "Fork", modifier = Modifier.size(23.dp))
                            }
                        }
                        if (state.isOwner) {
                            IconButton(onClick = { onOpenSecrets(repo) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Key, contentDescription = "Secrets & Variables", modifier = Modifier.size(23.dp))
                            }
                            IconButton(onClick = { onOpenSettings(repo) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Settings, contentDescription = "仓库设置", modifier = Modifier.size(23.dp))
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        CompactRepoActionChip(
                            label = state.activeBranch,
                            trailingIcon = Icons.Default.ArrowDropDown,
                            onClick = { branchMenuExpanded = true }
                        )
                        DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                            val list = if (state.branches.isEmpty()) listOf(state.activeBranch) else state.branches.map { it.name }
                            list.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b) },
                                    onClick = {
                                        branchMenuExpanded = false
                                        viewModel.switchBranch(b)
                                    }
                                )
                            }
                        }
                    }
                    CompactRepoActionChip(
                        label = strings["repo.branch_tag"],
                        onClick = {
                            viewModel.loadBranchesAndTags()
                            showBranchTagManager = true
                        }
                    )
                    CompactRepoActionChip(
                        label = strings["term.compare"],
                        leadingIcon = Icons.Default.CompareArrows,
                        onClick = {
                            viewModel.loadBranchesAndTags()
                            showCompareSheet = true
                        }
                    )
                    if (repo.isFork) {
                        CompactRepoActionChip(
                            label = strings["repo.sync_fork"],
                            leadingIcon = if (state.isSyncingFork) null else Icons.Default.Sync,
                            isLoading = state.isSyncingFork,
                            onClick = { if (!state.isSyncingFork) viewModel.syncFork(state.activeBranch) }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${if (repo.isPrivate) "私有" else "公开"} ★${repo.stargazersCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            val pagerState = rememberPagerState(
                initialPage = visibleTabs.indexOf(activeTab).coerceAtLeast(0),
                pageCount = { visibleTabs.size }
            )
            val pagerScope = rememberCoroutineScope()

            LaunchedEffect(activeTab, visibleTabs) {
                val idx = visibleTabs.indexOf(activeTab)
                if (idx >= 0 && pagerState.currentPage != idx) {
                    pagerState.animateScrollToPage(idx)
                }
            }
            LaunchedEffect(pagerState, visibleTabs) {
                snapshotFlow { pagerState.settledPage }.collect { settled ->
                    val swipedTab = visibleTabs.getOrNull(settled)
                    if (swipedTab != null && swipedTab != activeTab && !pagerState.isScrollInProgress) {
                        viewModel.selectTab(swipedTab)
                    }
                }
            }

            if (!isActiveTabHiddenInTopBar) {
                val safeSelectedIndex = pagerState.currentPage.coerceIn(0, visibleTabs.lastIndex.coerceAtLeast(0))
                ScrollableTabRow(
                    selectedTabIndex = safeSelectedIndex,
                    edgePadding = 12.dp
                ) {
                    visibleTabs.forEachIndexed { idx, tab ->
                        Tab(
                            selected = safeSelectedIndex == idx,
                            onClick = {
                                pagerScope.launch { pagerState.animateScrollToPage(idx) }
                                viewModel.selectTab(tab)
                            },
                            text = { Text(strings.repoTabLabel(tab)) }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "当前查看: ${activeTab.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.selectTab(visibleTabs.first()) }) {
                        Text("返回${visibleTabs.first().label}")
                    }
                }
                HorizontalDivider()
            }

            if (state.activeDownloadLabel != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "正在下载：${state.activeDownloadLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!state.downloadProgressText.isNullOrBlank()) {
                                    Text(
                                        text = state.downloadProgressText!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = viewModel::cancelActiveDownload) {
                                Text("取消")
                            }
                        }
                        val progress = state.downloadProgress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            if (state.actionMessage != null) {
                Text(
                    text = state.actionMessage!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (isActiveTabHiddenInTopBar) {
                when (activeTab) {
                    RepoTabId.OVERVIEW -> OverviewTabContent(
                        repo = repo,
                        activeBranch = state.activeBranch,
                        uiConfig = uiConfig,
                        readmeText = state.readmeText,
                        isLoading = state.isLoadingOverview,
                        onOpenCode = { onOpenCodeBrowser(repo, state.activeBranch, state.branches) },
                        onSelectTab = { targetTab ->
                            val idx = visibleTabs.indexOf(targetTab)
                            if (idx >= 0) {
                                pagerScope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            viewModel.selectTab(targetTab)
                        },
                        onOpenCommunity = { tabIdx ->
                            viewModel.loadCommunity()
                            communityInitialTab = tabIdx
                        },
                        isDownloadingSourceZip = state.isDownloadingSourceZip,
                        onDownloadSourceZip = viewModel::downloadSourceZip,
                        onOpenDiscussions = {
                            discussionsViewModel.openRepo(repo.ownerLogin, repo.name)
                            showDiscussionsSheet = true
                        }
                    )
                    RepoTabId.COMMITS -> CommitsTabContent(
                        commits = state.commits,
                        isLoading = state.isLoadingCommits,
                        hasMore = state.hasMoreCommits,
                        isLoadingMore = state.isLoadingMoreCommits,
                        onLoadMore = viewModel::loadMoreCommits,
                        onClickCommit = { viewModel.openCommitDetail(it.sha) }
                    )
                    RepoTabId.ISSUES -> IssuesTabContent(
                        state = state,
                        onFilterChange = viewModel::setIssueFilter,
                        onOpenCreate = { showCreateIssueDialog = true },
                        onSelectIssue = viewModel::openIssueDetail,
                        onLoadMore = viewModel::loadMoreIssues
                    )
                    RepoTabId.PULL_REQUESTS -> PullRequestsTabContent(
                        state = state,
                        onFilterChange = viewModel::setPrFilter,
                        onOpenCreatePr = {
                            viewModel.loadBranchesAndTags()
                            showCreatePrDialog = true
                        },
                        onSelectPr = viewModel::openPrDetail,
                        onLoadMore = viewModel::loadMorePrs
                    )
                    RepoTabId.ACTIONS -> ActionsTabContent(
                        state = state,
                        onRefresh = viewModel::loadActions,
                        onDispatchWorkflow = viewModel::dispatchWorkflow,
                        onSelectRun = viewModel::openRunDetail,
                        onOpenSecrets = { onOpenSecrets(repo) }
                    )
                    RepoTabId.RELEASES -> ReleasesTabContent(
                        state = state,
                        uiConfig = uiConfig,
                        onOpenCreate = { showCreateReleaseDialog = true },
                        onEditRelease = { editingRelease = it },
                        onOpenTagCode = { tag -> onOpenCodeBrowser(repo, tag, state.branches) },
                        onUploadAsset = viewModel::uploadReleaseAsset,
                        onDeleteAsset = viewModel::deleteReleaseAsset,
                        onDownloadAsset = viewModel::downloadReleaseAsset,
                        onReportError = viewModel::reportError
                    )
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = uiConfig.enableRepoTopBarSwipe,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (visibleTabs[page]) {
                        RepoTabId.OVERVIEW -> OverviewTabContent(
                            repo = repo,
                            activeBranch = state.activeBranch,
                            uiConfig = uiConfig,
                            readmeText = state.readmeText,
                            isLoading = state.isLoadingOverview,
                            onOpenCode = { onOpenCodeBrowser(repo, state.activeBranch, state.branches) },
                            onSelectTab = { targetTab ->
                            val idx = visibleTabs.indexOf(targetTab)
                            if (idx >= 0) {
                                pagerScope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            viewModel.selectTab(targetTab)
                        },
                            onOpenCommunity = { tabIdx ->
                                viewModel.loadCommunity()
                                communityInitialTab = tabIdx
                            },
                            isDownloadingSourceZip = state.isDownloadingSourceZip,
                            onDownloadSourceZip = viewModel::downloadSourceZip,
                            onOpenDiscussions = {
                                discussionsViewModel.openRepo(repo.ownerLogin, repo.name)
                                showDiscussionsSheet = true
                            }
                        )
                        RepoTabId.COMMITS -> CommitsTabContent(
                            commits = state.commits,
                            isLoading = state.isLoadingCommits,
                            hasMore = state.hasMoreCommits,
                            isLoadingMore = state.isLoadingMoreCommits,
                            onLoadMore = viewModel::loadMoreCommits,
                            onClickCommit = { viewModel.openCommitDetail(it.sha) }
                        )
                        RepoTabId.ISSUES -> IssuesTabContent(
                            state = state,
                            onFilterChange = viewModel::setIssueFilter,
                            onOpenCreate = { showCreateIssueDialog = true },
                            onSelectIssue = viewModel::openIssueDetail,
                            onLoadMore = viewModel::loadMoreIssues
                        )
                        RepoTabId.PULL_REQUESTS -> PullRequestsTabContent(
                            state = state,
                            onFilterChange = viewModel::setPrFilter,
                            onOpenCreatePr = {
                                viewModel.loadBranchesAndTags()
                                showCreatePrDialog = true
                            },
                            onSelectPr = viewModel::openPrDetail,
                            onLoadMore = viewModel::loadMorePrs
                        )
                        RepoTabId.ACTIONS -> ActionsTabContent(
                            state = state,
                            onRefresh = viewModel::loadActions,
                            onDispatchWorkflow = viewModel::dispatchWorkflow,
                            onSelectRun = viewModel::openRunDetail,
                            onOpenSecrets = { onOpenSecrets(repo) }
                        )
                        RepoTabId.RELEASES -> ReleasesTabContent(
                            state = state,
                            uiConfig = uiConfig,
                            onOpenCreate = { showCreateReleaseDialog = true },
                            onEditRelease = { editingRelease = it },
                            onOpenTagCode = { tag -> onOpenCodeBrowser(repo, tag, state.branches) },
                            onUploadAsset = viewModel::uploadReleaseAsset,
                            onDeleteAsset = viewModel::deleteReleaseAsset,
                            onDownloadAsset = viewModel::downloadReleaseAsset,
                            onReportError = viewModel::reportError
                        )
                    }
                }
            }
        }
    }

    communityInitialTab?.let { tabIdx ->
        RepoCommunitySheet(
            repoFullName = repo.fullName,
            initialTab = tabIdx,
            contributors = state.contributors,
            stargazers = state.stargazers,
            forks = state.forks,
            contributorsError = state.contributorsError,
            stargazersError = state.stargazersError,
            forksError = state.forksError,
            isLoading = state.isLoadingCommunity,
            onSelectUser = { username ->
                userProfileViewModel.loadUser(username)
                showUserProfileSheet = true
            },
            onSelectForkRepo = { forkRepo ->
                viewModel.openRepo(forkRepo)
            },
            onDismiss = { communityInitialTab = null }
        )
    }

    if (showUserProfileSheet) {
        UserProfileSheet(
            viewModel = userProfileViewModel,
            onOpenRepo = { targetRepo ->
                viewModel.openRepo(targetRepo)
            },
            onDismiss = { showUserProfileSheet = false }
        )
    }

    if (showCompareSheet) {
        RepoCompareSheet(
            repoFullName = repo.fullName,
            activeBranch = state.activeBranch,
            defaultBranch = repo.defaultBranch,
            branches = state.branches,
            tags = state.tags,
            compareResult = state.compareResult,
            isComparing = state.isComparing,
            errorMessage = state.compareError,
            onCompare = viewModel::compareRefs,
            onDismiss = { showCompareSheet = false }
        )
    }

    if (showDiscussionsSheet) {
        RepoDiscussionsSheet(
            viewModel = discussionsViewModel,
            onDismiss = { showDiscussionsSheet = false }
        )
    }

    if (showBranchTagManager) {
        BranchTagManagerSheet(
            repo = repo,
            activeBranch = state.activeBranch,
            branches = state.branches,
            tags = state.tags,
            isLoading = state.isLoadingBranchesTags,
            isSyncingFork = state.isSyncingFork,
            statusMessage = state.actionMessage,
            errorMessage = state.errorMessage,
            onSelectBranch = viewModel::switchBranch,
            onCreateBranch = viewModel::createBranch,
            onDeleteBranch = viewModel::deleteBranch,
            onCreateTag = viewModel::createTag,
            onDeleteTag = viewModel::deleteTag,
            onSyncFork = viewModel::syncFork,
            onDismiss = { showBranchTagManager = false }
        )
    }

    if (showCustomizationSheet) {
        CustomizationSheet(
            config = uiConfig,
            onUpdateConfig = viewModel::updateUiConfig,
            onReset = viewModel::resetUiConfig,
            onDismiss = { showCustomizationSheet = false }
        )
    }

    if (showCreateIssueDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateIssueDialog = false },
            title = { Text("新建 Issue") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    MarkdownEditorField(value = body, onValueChange = { body = it }, label = "详细说明 (支持 Markdown)", minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateIssueDialog = false
                        viewModel.createIssue(title, body)
                    },
                    enabled = title.isNotBlank()
                ) { Text("提交") }
            },
            dismissButton = { TextButton(onClick = { showCreateIssueDialog = false }) { Text("取消") } }
        )
    }

    if (showCreatePrDialog) {
        val branchNames = remember(state.branches, state.activeBranch, repo.defaultBranch) {
            state.branches.map { it.name }.ifEmpty { listOf(state.activeBranch, repo.defaultBranch).distinct() }
        }
        var prTitle by remember { mutableStateOf("") }
        var prBody by remember { mutableStateOf("") }
        var headBranch by remember(branchNames) { mutableStateOf(state.activeBranch) }
        var baseBranch by remember(branchNames) { mutableStateOf(repo.defaultBranch) }
        var headExpanded by remember { mutableStateOf(false) }
        var baseExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreatePrDialog = false },
            title = { Text("发起 Pull Request") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { headExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("源: $headBranch", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = headExpanded, onDismissRequest = { headExpanded = false }) {
                                branchNames.forEach { b ->
                                    DropdownMenuItem(text = { Text(b) }, onClick = { headBranch = b; headExpanded = false })
                                }
                            }
                        }
                        Text("→")
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { baseExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("目标: $baseBranch", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = baseExpanded, onDismissRequest = { baseExpanded = false }) {
                                branchNames.forEach { b ->
                                    DropdownMenuItem(text = { Text(b) }, onClick = { baseBranch = b; baseExpanded = false })
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = prTitle,
                        onValueChange = { prTitle = it },
                        label = { Text("PR 标题") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MarkdownEditorField(
                        value = prBody,
                        onValueChange = { prBody = it },
                        label = "变更说明 (支持 Markdown)",
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreatePrDialog = false
                        viewModel.createPullRequest(prTitle, prBody, headBranch, baseBranch)
                    },
                    enabled = prTitle.isNotBlank() && headBranch.isNotBlank() && baseBranch.isNotBlank()
                ) { Text("发起 PR") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePrDialog = false }) { Text("取消") }
            }
        )
    }

    if (showCreateReleaseDialog) {
        UpsertReleaseDialog(
            initialRelease = null,
            onSave = { tag, title, body, prerelease ->
                showCreateReleaseDialog = false
                viewModel.createRelease(tag, title, body, prerelease)
            },
            onDelete = null,
            onDismiss = { showCreateReleaseDialog = false }
        )
    }

    editingRelease?.let { rel ->
        UpsertReleaseDialog(
            initialRelease = rel,
            onSave = { tag, title, body, prerelease ->
                editingRelease = null
                viewModel.updateRelease(rel.id, tag, title, body, prerelease)
            },
            onDelete = {
                editingRelease = null
                viewModel.deleteRelease(rel.id)
            },
            onDismiss = { editingRelease = null }
        )
    }

    if (state.isLoadingCommitDetail || state.selectedCommitDetail != null) {
        CommitDetailSheet(
            detail = state.selectedCommitDetail,
            isLoading = state.isLoadingCommitDetail,
            onDismiss = viewModel::dismissCommitDetail
        )
    }

    state.selectedIssue?.let { issue ->
        IssueDetailSheet(
            issue = issue,
            currentUserLogin = state.currentUserLogin,
            comments = state.issueComments,
            availableLabels = state.repoLabels,
            onLoadLabels = viewModel::loadRepoLabels,
            onUpdateLabelsAssignees = { labels, assignees ->
                viewModel.updateLabelsAndAssignees(issue.number, labels, assignees, isPr = false)
            },
            onToggleState = { viewModel.toggleIssueState(issue) },
            onEditIssue = { newTitle, newBody -> viewModel.editIssue(issue, newTitle, newBody) },
            onAddComment = viewModel::addIssueComment,
            onEditComment = { cid, body -> viewModel.editComment(cid, body, isPr = false) },
            onDeleteComment = { cid -> viewModel.deleteComment(cid, isPr = false) },
            onReactComment = viewModel::addCommentReaction,
            onDismiss = viewModel::dismissIssueDetail
        )
    }

    state.selectedPr?.let { pr ->
        PullRequestDetailSheet(
            pr = pr,
            currentUserLogin = state.currentUserLogin,
            files = state.prFiles,
            comments = state.prComments,
            availableLabels = state.repoLabels,
            onLoadLabels = viewModel::loadRepoLabels,
            onUpdateLabelsAssignees = { labels, assignees ->
                viewModel.updateLabelsAndAssignees(pr.number, labels, assignees, isPr = true)
            },
            onSubmitReview = { event, body -> viewModel.submitPrReview(pr.number, event, body) },
            onAddComment = viewModel::addPrComment,
            onEditComment = { cid, body -> viewModel.editComment(cid, body, isPr = true) },
            onDeleteComment = { cid -> viewModel.deleteComment(cid, isPr = true) },
            onReactComment = viewModel::addCommentReaction,
            onTogglePrState = { viewModel.togglePrState(pr) },
            onMerge = { method -> viewModel.mergePr(pr, method) },
            onDismiss = viewModel::dismissPrDetail
        )
    }

    state.selectedRun?.let { run ->
        WorkflowRunDetailSheet(
            run = run,
            jobs = state.selectedRunJobs,
            artifacts = state.selectedRunArtifacts,
            isLoading = state.isLoadingJobs,
            downloadingArtifactId = state.downloadingArtifactId,
            actionMessage = state.actionMessage,
            errorMessage = state.errorMessage,
            onDownloadArtifact = viewModel::downloadArtifact,
            onOpenFullLog = viewModel::openJobFullLog,
            onRerun = { viewModel.rerunWorkflow(run.id) },
            onCancel = { viewModel.cancelWorkflow(run.id) },
            onDismiss = viewModel::dismissRunDetail
        )
    }

    if (state.viewingJobLogTitle != null) {
        val clipboard = LocalClipboardManager.current
        var logQuery by remember(state.viewingJobLogTitle) { mutableStateOf("") }
        var onlyErrorsAndWarnings by remember(state.viewingJobLogTitle) { mutableStateOf(false) }
        val logLines = remember(state.viewingJobFullLog, logQuery, onlyErrorsAndWarnings) {
            val allLines = state.viewingJobFullLog.orEmpty().lines()
            val q = logQuery.trim()
            allLines.filter { line ->
                val matchesQuery = q.isEmpty() || line.contains(q, ignoreCase = true)
                val matchesLevel = !onlyErrorsAndWarnings || isLogErrorLine(line) || isLogWarningLine(line)
                matchesQuery && matchesLevel
            }
        }
        AppModalBottomSheet(onDismissRequest = viewModel::closeJobFullLog) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    ),
                    title = {
                        Column {
                            Text(
                                text = state.viewingJobLogTitle ?: "Job 日志",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${logLines.size} 行日志",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = viewModel::closeJobFullLog) {
                            Icon(Icons.Default.Close, contentDescription = "关闭")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(logLines.joinToString("\n"))) },
                            enabled = !state.isLoadingJobFullLog && logLines.isNotEmpty()
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "复制日志")
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = logQuery,
                        onValueChange = { logQuery = it },
                        placeholder = { Text("过滤日志关键词（如 error / warning）…") },
                        singleLine = true,
                        trailingIcon = {
                            if (logQuery.isNotEmpty()) {
                                IconButton(onClick = { logQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "清除")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlyErrorsAndWarnings,
                            onClick = { onlyErrorsAndWarnings = false },
                            label = { Text("全部日志") }
                        )
                        FilterChip(
                            selected = onlyErrorsAndWarnings,
                            onClick = { onlyErrorsAndWarnings = !onlyErrorsAndWarnings },
                            label = { Text("仅错误 / 警告") }
                        )
                    }
                }

                if (state.isLoadingJobFullLog) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (logLines.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("无匹配日志行", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val hScroll = rememberScrollState()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .horizontalScroll(hScroll),
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(logLines.size) { idx ->
                            val line = logLines[idx]
                            val isErr = isLogErrorLine(line)
                            val isWarn = !isErr && isLogWarningLine(line)
                            val lineBg = when {
                                isErr -> Color(0xFFF85149).copy(alpha = 0.16f)
                                isWarn -> Color(0xFFD29922).copy(alpha = 0.16f)
                                else -> Color.Transparent
                            }
                            val lineColor = when {
                                isErr -> MaterialTheme.colorScheme.error
                                isWarn -> Color(0xFFB57614)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = line,
                                color = lineColor,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                modifier = Modifier
                                    .background(lineBg)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isLogErrorLine(line: String): Boolean {
    val l = line.lowercase()
    return l.contains("error:") || l.contains("##[error]") || l.contains("exception") ||
        l.contains("failed") || l.contains("fatal:") || l.contains("e: ")
}

private fun isLogWarningLine(line: String): Boolean {
    val l = line.lowercase()
    return l.contains("warning:") || l.contains("##[warning]") || l.contains("w: ") || l.contains("deprecated")
}

@Composable
private fun OverviewTabContent(
    repo: GitHubRepo,
    activeBranch: String,
    uiConfig: UiCustomizationConfig,
    readmeText: String?,
    isLoading: Boolean,
    onOpenCode: () -> Unit,
    onSelectTab: (RepoTabId) -> Unit,
    onOpenCommunity: (Int) -> Unit,
    isDownloadingSourceZip: Boolean,
    onDownloadSourceZip: () -> Unit,
    onOpenDiscussions: () -> Unit
) {
    val visibleItems = remember(uiConfig.overviewItemOrder, uiConfig.hiddenOverviewItems) {
        uiConfig.overviewItemOrder.filter { !uiConfig.hiddenOverviewItems.contains(it) }
    }
    val rawBaseUrl = remember(repo.ownerLogin, repo.name, activeBranch, uiConfig.enableDownloadProxy, uiConfig.downloadProxyBaseUrl) {
        DownloadProxyHelper.applyProxyIfEnabled(
            "https://raw.githubusercontent.com/${repo.ownerLogin}/${repo.name}/$activeBranch/",
            uiConfig
        )
    }
    val repoWebBaseUrl = remember(repo.ownerLogin, repo.name, activeBranch) {
        "https://github.com/${repo.ownerLogin}/${repo.name}/blob/$activeBranch/"
    }
    val (parsedReadmeBlocks, isParsingReadme) = rememberParsedMarkdown(
        markdown = if (uiConfig.showReadmeInOverview) readmeText.orEmpty() else "",
        rawBaseUrl = rawBaseUrl,
        repoWebBaseUrl = repoWebBaseUrl
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!repo.description.isNullOrBlank()) {
            item(key = "ov_desc") {
                Text(text = repo.description, style = MaterialTheme.typography.bodyMedium)
            }
        }

        item(key = "ov_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { onOpenCommunity(0) },
                    leadingIcon = { Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(LocalStrings.current["repo.community"]) }
                )
                AssistChip(
                    onClick = onDownloadSourceZip,
                    enabled = !isDownloadingSourceZip,
                    leadingIcon = {
                        if (isDownloadingSourceZip) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    },
                    label = { Text(if (isDownloadingSourceZip) "…" else LocalStrings.current["repo.source_zip"]) }
                )
                AssistChip(
                    onClick = onOpenDiscussions,
                    leadingIcon = { Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(LocalStrings.current["term.discussions"]) }
                )
            }
        }

        if (visibleItems.isNotEmpty()) {
            item(key = "ov_menu") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        visibleItems.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(thickness = 0.5.dp)
                            OverviewMenuRow(
                                icon = item.icon(),
                                title = LocalStrings.current.overviewItemTitle(item),
                                subtitle = LocalStrings.current.overviewItemSubtitle(item),
                                onClick = {
                                    when (item) {
                                        OverviewItemId.CODE -> onOpenCode()
                                        OverviewItemId.COMMITS -> onSelectTab(RepoTabId.COMMITS)
                                        OverviewItemId.ISSUES -> onSelectTab(RepoTabId.ISSUES)
                                        OverviewItemId.PULL_REQUESTS -> onSelectTab(RepoTabId.PULL_REQUESTS)
                                        OverviewItemId.ACTIONS -> onSelectTab(RepoTabId.ACTIONS)
                                        OverviewItemId.RELEASES -> onSelectTab(RepoTabId.RELEASES)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiConfig.showReadmeInOverview) {
            item(key = "ov_readme_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("README.md", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (isLoading || isParsingReadme) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }
            if (!isLoading && !isParsingReadme) {
                if (readmeText.isNullOrBlank()) {
                    item(key = "ov_readme_empty") {
                        Text(
                            "该仓库暂无 README 文件",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    markdownReadmeItems(
                        blocks = parsedReadmeBlocks,
                        repoWebBaseUrl = repoWebBaseUrl
                    )
                }
            }
        }
    }
}

private fun OverviewItemId.icon(): ImageVector = when (this) {
    OverviewItemId.CODE -> Icons.Default.Code
    OverviewItemId.COMMITS -> Icons.Default.Commit
    OverviewItemId.ISSUES -> Icons.Default.Error
    OverviewItemId.PULL_REQUESTS -> Icons.Default.MergeType
    OverviewItemId.ACTIONS -> Icons.Default.PlayArrow
    OverviewItemId.RELEASES -> Icons.Default.NewReleases
}

@Composable
private fun OverviewMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CommitsTabContent(
    commits: List<starx.app.gitdesk.domain.model.RepoCommitSummary>,
    isLoading: Boolean,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onClickCommit: (starx.app.gitdesk.domain.model.RepoCommitSummary) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (commits.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无提交记录") }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(commits, key = { it.sha }) { c ->
            Card(onClick = { onClickCommit(c) }, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(c.message.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${c.sha.take(7)} • ${c.authorName} • ${c.date.take(10)}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (hasMore) {
            item {
                OutlinedButton(
                    onClick = onLoadMore,
                    enabled = !isLoadingMore,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isLoadingMore) "正在加载更多…" else "加载更多提交")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommitDetailSheet(
    detail: RepoCommitDetail?,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("提交详情", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "关闭") } }
            )
        if (isLoading || detail == null) {
            Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(detail.message, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("${detail.authorName} • ${detail.date.take(10)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { clipboard.setText(AnnotatedString(detail.sha)) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(detail.sha.take(7), fontFamily = FontFamily.Monospace)
                    }
                }
                Text(
                    text = "变更 ${detail.files.size} 个文件：+${detail.additions} / -${detail.deletions}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider()
                detail.files.forEach { file ->
                    ChangedFileDiffCard(file = file)
                }
            }
        }
        }
    }
}

@Composable
private fun ChangedFileDiffCard(file: RepoChangedFile) {
    var expanded by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(14.dp)
    val bgColor = if (file.patch != null) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(bgColor)
            .then(
                if (file.patch != null) {
                    Modifier.clickable { expanded = !expanded }
                } else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = file.filename,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${file.status} +${file.additions}/-${file.deletions}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded && !file.patch.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    Column {
                        file.patch.lines().take(120).forEach { line ->
                            val bg = when {
                                line.startsWith("+") && !line.startsWith("+++") -> Color(0xFF2EA043).copy(alpha = 0.2f)
                                line.startsWith("-") && !line.startsWith("---") -> Color(0xFFF85149).copy(alpha = 0.2f)
                                else -> Color.Transparent
                            }
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                modifier = Modifier.background(bg)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IssuesTabContent(
    state: RepoDetailUiState,
    onFilterChange: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onSelectIssue: (RepoIssue) -> Unit,
    onLoadMore: () -> Unit
) {
    var selectedLabel by remember(state.issueFilterState) { mutableStateOf<String?>(null) }
    val displayedIssues = remember(state.issues, selectedLabel) {
        val lbl = selectedLabel
        if (lbl.isNullOrBlank()) state.issues
        else state.issues.filter { it.labels.any { l -> l.equals(lbl, ignoreCase = true) } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.issueFilterState == "open", onClick = { onFilterChange("open") }, label = { Text("Open") })
                FilterChip(selected = state.issueFilterState == "closed", onClick = { onFilterChange("closed") }, label = { Text("Closed") })
            }
            OutlinedButton(onClick = onOpenCreate) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("新建")
            }
        }
        selectedLabel?.let { activeLabel ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = true,
                    onClick = { selectedLabel = null },
                    label = { Text("标签: $activeLabel") },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "清除筛选", modifier = Modifier.size(14.dp)) }
                )
                Text(
                    text = "${displayedIssues.size} 条",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.isLoadingIssues) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (displayedIssues.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无 Issues") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(displayedIssues, key = { it.id }) { issue ->
                    Card(onClick = { onSelectIssue(issue) }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("#${issue.number} ${issue.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (issue.labels.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    issue.labels.forEach { label ->
                                        val isPicked = selectedLabel.equals(label, ignoreCase = true)
                                        FilterChip(
                                            selected = isPicked,
                                            onClick = { selectedLabel = if (isPicked) null else label },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                            Text("${issue.authorLogin} • ${issue.commentsCount} 条评论 • ${issue.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.hasMoreIssues) {
                    item {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMoreIssues,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (state.isLoadingMoreIssues) "正在加载更多…" else "加载更多 Issues")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PullRequestsTabContent(
    state: RepoDetailUiState,
    onFilterChange: (String) -> Unit,
    onOpenCreatePr: () -> Unit,
    onSelectPr: (RepoPullRequest) -> Unit,
    onLoadMore: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.prFilterState == "open", onClick = { onFilterChange("open") }, label = { Text("Open") })
                FilterChip(selected = state.prFilterState == "closed", onClick = { onFilterChange("closed") }, label = { Text("Closed") })
            }
            OutlinedButton(onClick = onOpenCreatePr) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(LocalStrings.current["repo.new_pr"])
            }
        }
        if (state.isLoadingPrs) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.pullRequests.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无 Pull Requests") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pullRequests, key = { it.id }) { pr ->
                    Card(onClick = { onSelectPr(pr) }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("#${pr.number} ${pr.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${pr.headBranch} → ${pr.baseBranch} • ${pr.authorLogin} • ${pr.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.hasMorePrs) {
                    item {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMorePrs,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (state.isLoadingMorePrs) "正在加载更多…" else "加载更多 PR")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionsTabContent(
    state: RepoDetailUiState,
    onRefresh: () -> Unit,
    onDispatchWorkflow: (starx.app.gitdesk.domain.model.RepoWorkflow) -> Unit,
    onSelectRun: (RepoWorkflowRun) -> Unit,
    onOpenSecrets: () -> Unit
) {
    if (state.isLoadingActions) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.isOwner) {
            item {
                OutlinedButton(
                    onClick = onOpenSecrets,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(LocalStrings.current["repo.manage_secrets_vars"])
                }
            }
        }
        if (state.workflows.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("工作流 (Workflows)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "刷新") }
                }
            }
            items(state.workflows, key = { it.id }) { wf ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(wf.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(wf.path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { onDispatchWorkflow(wf) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("运行")
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("最近运行记录 (${state.workflowRuns.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }

        if (state.workflowRuns.isEmpty()) {
            item { Text("暂无 Actions 运行记录", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(state.workflowRuns, key = { it.id }) { run ->
                Card(onClick = { onSelectRun(run) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RunStatusIcon(status = run.status, conclusion = run.conclusion)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(run.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${run.runNumber} • ${run.branch} • ${run.event} • ${run.actorLogin}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RunStatusIcon(status: String, conclusion: String?) {
    val (icon, tint) = when {
        status != "completed" -> Icons.Default.Schedule to Color(0xFFD29922)
        conclusion == "success" -> Icons.Default.CheckCircle to Color(0xFF3FB950)
        conclusion == "cancelled" -> Icons.Default.Cancel to Color(0xFF8B949E)
        else -> Icons.Default.Error to Color(0xFFF85149)
    }
    Icon(icon, contentDescription = conclusion ?: status, tint = tint, modifier = Modifier.size(22.dp))
}

@Composable
private fun ReleasesTabContent(
    state: RepoDetailUiState,
    uiConfig: UiCustomizationConfig,
    onOpenCreate: () -> Unit,
    onEditRelease: (RepoRelease) -> Unit,
    onOpenTagCode: (String) -> Unit,
    onUploadAsset: (releaseId: Long, uri: Uri, fileName: String, mimeType: String) -> Unit,
    onDeleteAsset: (assetId: Long, assetName: String) -> Unit,
    onDownloadAsset: (starx.app.gitdesk.domain.model.RepoReleaseAsset, (java.io.File) -> Unit, (String) -> Unit) -> Unit,
    onReportError: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingUploadReleaseId by remember { mutableStateOf<Long?>(null) }
    var deletingAsset by remember { mutableStateOf<starx.app.gitdesk.domain.model.RepoReleaseAsset?>(null) }

    val assetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val relId = pendingUploadReleaseId
        if (uri != null && relId != null) {
            var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "asset.bin"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx) ?: displayName
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            onUploadAsset(relId, uri, displayName, mime)
        }
        pendingUploadReleaseId = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("版本发布 (${state.releases.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = onOpenCreate) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(LocalStrings.current["repo.new_release"])
            }
        }
        if (state.isLoadingReleases) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.releases.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无 Release 发版") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.releases, key = { it.id }) { rel ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(rel.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    AssistChip(
                                        onClick = { if (rel.tagName.isNotBlank()) onOpenTagCode(rel.tagName) },
                                        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        label = { Text(rel.tagName) }
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        pendingUploadReleaseId = rel.id
                                        assetPicker.launch(arrayOf("*/*"))
                                    },
                                    enabled = state.uploadingReleaseId == null
                                ) {
                                    if (state.uploadingReleaseId == rel.id) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Upload, contentDescription = "上传附件", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onEditRelease(rel) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑 Release", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (rel.body.isNotBlank()) {
                                MarkdownText(markdown = rel.body, modifier = Modifier.fillMaxWidth())
                            }
                            rel.assets.forEach { asset ->
                                val isApk = asset.name.endsWith(".apk", ignoreCase = true)
                                val isDownloading = state.downloadingAssetId == asset.id
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onDownloadAsset(
                                                asset,
                                                { apkFile ->
                                                    ApkInstallerHelper.installApk(context, apkFile)?.let(onReportError)
                                                },
                                                { url ->
                                                    val opened = runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                        )
                                                        true
                                                    }.getOrDefault(false)
                                                    if (!opened) {
                                                        onReportError("无法打开浏览器下载：$url")
                                                    }
                                                }
                                            )
                                        },
                                        enabled = state.downloadingAssetId == null,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isDownloading) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val actionPrefix = when {
                                            !isApk -> "下载 "
                                            uiConfig.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_AND_INSTALL -> "安装 "
                                            uiConfig.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_ONLY -> "下载 "
                                            else -> "浏览器下载 "
                                        }
                                        Text(
                                            text = if (isDownloading) "下载中…" else "$actionPrefix${asset.name} (${formatBytes(asset.sizeBytes)})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingAsset = asset },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "删除附件",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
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

    if (deletingAsset != null) {
        val target = deletingAsset!!
        AlertDialog(
            onDismissRequest = { deletingAsset = null },
            title = { Text("删除 Release 附件") },
            text = { Text("确认删除附件「${target.name}」吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAsset(target.id, target.name)
                        deletingAsset = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingAsset = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun UpsertReleaseDialog(
    initialRelease: RepoRelease?,
    onSave: (tagName: String, name: String, body: String, isPrerelease: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var tagName by remember { mutableStateOf(initialRelease?.tagName ?: "") }
    var title by remember { mutableStateOf(initialRelease?.name ?: "") }
    var body by remember { mutableStateOf(initialRelease?.body ?: "") }
    var isPrerelease by remember { mutableStateOf(initialRelease?.isPrerelease ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRelease == null) "新建 Release" else "编辑 Release") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tagName,
                    onValueChange = { tagName = it },
                    label = { Text("Tag 标签 (如 v1.4.0)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("发布标题") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MarkdownEditorField(
                    value = body,
                    onValueChange = { body = it },
                    label = "更新说明 (支持 Markdown)",
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("标记为预发布 (Pre-release)")
                    Switch(checked = isPrerelease, onCheckedChange = { isPrerelease = it })
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("删除此 Release")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(tagName, title, body, isPrerelease) },
                enabled = tagName.isNotBlank()
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IssueDetailSheet(
    issue: RepoIssue,
    currentUserLogin: String,
    comments: List<starx.app.gitdesk.domain.model.RepoComment>,
    availableLabels: List<String>,
    onLoadLabels: () -> Unit,
    onUpdateLabelsAssignees: (List<String>, List<String>) -> Unit,
    onToggleState: () -> Unit,
    onEditIssue: (String, String) -> Unit,
    onAddComment: (String) -> Unit,
    onEditComment: (Long, String) -> Unit,
    onDeleteComment: (Long) -> Unit,
    onReactComment: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Issue #${issue.number}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "关闭") } }
            )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("#${issue.number} ${issue.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("状态: ${issue.state} • 作者: ${issue.authorLogin}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (issue.body.isNotBlank()) MarkdownText(markdown = issue.body, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onToggleState) {
                    Text(if (issue.state == "open") "关闭 Issue" else "重新打开 Issue")
                }
                OutlinedButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("编辑")
                }
                OutlinedButton(onClick = {
                    onLoadLabels()
                    showMetaDialog = true
                }) {
                    Text("标签/指派")
                }
            }
            HorizontalDivider()
            Text("评论 (${comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            comments.forEach { c ->
                EnhancedCommentCard(
                    comment = c,
                    isAuthor = currentUserLogin.isNotBlank() && c.authorLogin.equals(currentUserLogin, ignoreCase = true),
                    onEdit = { newBody -> onEditComment(c.id, newBody) },
                    onDelete = { onDeleteComment(c.id) },
                    onReact = { emoji -> onReactComment(c.id, emoji) }
                )
            }
            OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("添加评论") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onAddComment(replyText)
                    replyText = ""
                },
                enabled = replyText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("发送评论") }
        }
        }
    }

    if (showMetaDialog) {
        LabelsAssigneesDialog(
            initialLabels = issue.labels,
            availableLabels = availableLabels,
            onSave = { labels, assignees ->
                showMetaDialog = false
                onUpdateLabelsAssignees(labels, assignees)
            },
            onDismiss = { showMetaDialog = false }
        )
    }

    if (showEditDialog) {
        var title by remember { mutableStateOf(issue.title) }
        var body by remember { mutableStateOf(issue.body) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("编辑 Issue #${issue.number}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("正文") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        onEditIssue(title, body)
                    },
                    enabled = title.isNotBlank()
                ) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("取消") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullRequestDetailSheet(
    pr: RepoPullRequest,
    currentUserLogin: String,
    files: List<RepoChangedFile>,
    comments: List<starx.app.gitdesk.domain.model.RepoComment>,
    availableLabels: List<String>,
    onLoadLabels: () -> Unit,
    onUpdateLabelsAssignees: (List<String>, List<String>) -> Unit,
    onSubmitReview: (event: String, body: String) -> Unit,
    onAddComment: (String) -> Unit,
    onEditComment: (Long, String) -> Unit,
    onDeleteComment: (Long) -> Unit,
    onReactComment: (Long, String) -> Unit,
    onTogglePrState: () -> Unit,
    onMerge: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    var mergeMethod by remember { mutableStateOf("merge") }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Pull Request #${pr.number}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "关闭") } }
            )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("#${pr.number} ${pr.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${pr.headBranch} → ${pr.baseBranch} • +${pr.additions} / -${pr.deletions} (${pr.changedFiles} 文件)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (pr.body.isNotBlank()) MarkdownText(markdown = pr.body, modifier = Modifier.fillMaxWidth())

            if (pr.state == "open" && !pr.isMerged) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("merge" to "Merge", "squash" to "Squash", "rebase" to "Rebase").forEach { (key, label) ->
                        FilterChip(
                            selected = mergeMethod == key,
                            onClick = { mergeMethod = key },
                            label = { Text(label) }
                        )
                    }
                }
                Button(onClick = { onMerge(mergeMethod) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("合并 Pull Request ($mergeMethod)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showReviewDialog = true }, modifier = Modifier.weight(1f)) {
                        Text("提交 Review 审查")
                    }
                    OutlinedButton(
                        onClick = {
                            onLoadLabels()
                            showMetaDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("标签与指派")
                    }
                }
            }
            if (!pr.isMerged) {
                OutlinedButton(onClick = onTogglePrState, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pr.state == "open") "关闭 Pull Request" else "重新打开 Pull Request")
                }
            }

            if (files.isNotEmpty()) {
                HorizontalDivider()
                Text("变更文件 (${files.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                files.forEach { file ->
                    ChangedFileDiffCard(file = file)
                }
            }

            HorizontalDivider()
            Text("评论 (${comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            comments.forEach { c ->
                EnhancedCommentCard(
                    comment = c,
                    isAuthor = currentUserLogin.isNotBlank() && c.authorLogin.equals(currentUserLogin, ignoreCase = true),
                    onEdit = { newBody -> onEditComment(c.id, newBody) },
                    onDelete = { onDeleteComment(c.id) },
                    onReact = { emoji -> onReactComment(c.id, emoji) }
                )
            }
            OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("添加 PR 评论") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onAddComment(replyText)
                    replyText = ""
                },
                enabled = replyText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("发送评论") }
        }
        }
    }

    if (showReviewDialog) {
        var reviewEvent by remember { mutableStateOf("APPROVE") }
        var reviewBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("PR #${pr.number} 代码审查 (Review)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("APPROVE" to "批准", "REQUEST_CHANGES" to "请求修改", "COMMENT" to "仅评论").forEach { (ev, label) ->
                            FilterChip(
                                selected = reviewEvent == ev,
                                onClick = { reviewEvent = ev },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reviewBody,
                        onValueChange = { reviewBody = it },
                        label = { Text("审查意见（请求修改/仅评论时必填）") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReviewDialog = false
                        onSubmitReview(reviewEvent, reviewBody)
                    },
                    enabled = reviewEvent == "APPROVE" || reviewBody.isNotBlank()
                ) { Text("提交审查") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("取消") }
            }
        )
    }

    if (showMetaDialog) {
        LabelsAssigneesDialog(
            initialLabels = emptyList(),
            availableLabels = availableLabels,
            onSave = { labels, assignees ->
                showMetaDialog = false
                onUpdateLabelsAssignees(labels, assignees)
            },
            onDismiss = { showMetaDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelsAssigneesDialog(
    initialLabels: List<String>,
    availableLabels: List<String>,
    onSave: (labels: List<String>, assignees: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedLabels by remember { mutableStateOf(initialLabels.toSet()) }
    var customLabelsInput by remember { mutableStateOf("") }
    var assigneesInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("管理标签与指派人") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (availableLabels.isNotEmpty()) {
                    Text("仓库已有标签（点击多选）", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        availableLabels.forEach { label ->
                            val picked = label in selectedLabels
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedLabels = if (picked) selectedLabels - label else selectedLabels + label
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customLabelsInput,
                    onValueChange = { customLabelsInput = it },
                    label = { Text("额外标签（逗号分隔，可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assigneesInput,
                    onValueChange = { assigneesInput = it },
                    label = { Text("指派人 GitHub 用户名（逗号分隔，可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val extra = customLabelsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val finalLabels = (selectedLabels + extra).toList()
                val assignees = assigneesInput.split(",").map { it.trim().removePrefix("@") }.filter { it.isNotEmpty() }
                onSave(finalLabels, assignees)
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowRunDetailSheet(
    run: RepoWorkflowRun,
    jobs: List<starx.app.gitdesk.domain.model.RepoWorkflowJob>,
    artifacts: List<starx.app.gitdesk.domain.model.RepoWorkflowArtifact>,
    isLoading: Boolean,
    downloadingArtifactId: Long?,
    actionMessage: String?,
    errorMessage: String?,
    onDownloadArtifact: (starx.app.gitdesk.domain.model.RepoWorkflowArtifact) -> Unit,
    onOpenFullLog: (starx.app.gitdesk.domain.model.RepoWorkflowJob) -> Unit,
    onRerun: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Workflow #${run.runNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "关闭") } }
            )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(run.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("#${run.runNumber} • 状态: ${run.conclusion ?: run.status} • 分支: ${run.branch}", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (run.status == "completed") {
                    Button(onClick = onRerun, modifier = Modifier.weight(1f)) { Text("重新运行 (Re-run)") }
                } else {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("取消运行") }
                }
            }
            if (errorMessage != null) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (actionMessage != null) {
                Text(actionMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            }
            if (artifacts.isNotEmpty()) {
                HorizontalDivider()
                Text("构建产物 (Artifacts • ${artifacts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                artifacts.forEach { artifact ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artifact.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (artifact.expired) "${formatBytes(artifact.sizeBytes)} • 已过期" else "${formatBytes(artifact.sizeBytes)} • ZIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (artifact.expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { onDownloadArtifact(artifact) },
                                enabled = !artifact.expired && downloadingArtifactId == null
                            ) {
                                if (downloadingArtifactId == artifact.id) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (downloadingArtifactId == artifact.id) "下载中…" else "下载")
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                jobs.forEach { job ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    RunStatusIcon(job.status, job.conclusion)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(job.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { onOpenFullLog(job) }) {
                                    Text("全文日志", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            job.steps.forEach { step ->
                                val stepFailed = step.status == "completed" && step.conclusion != "success" && step.conclusion != "skipped"
                                Text(
                                    text = "  ${step.number}. ${step.name} (${step.conclusion ?: step.status})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (stepFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (stepFailed) FontWeight.Bold else FontWeight.Normal
                                )
                            }

                            if (job.annotations.isNotEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("错误注解 (Annotations)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                        job.annotations.forEach { ann ->
                                            Text(
                                                text = "${ann.path}:${ann.startLine} — ${ann.message}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }

                            if (!job.errorLogExcerpt.isNullOrBlank()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("失败日志摘录", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                            IconButton(
                                                onClick = { clipboard.setText(AnnotatedString(job.errorLogExcerpt)) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "复制失败日志", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                            Text(
                                                text = job.errorLogExcerpt,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    lineHeight = 16.sp
                                                )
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
    }
}


@Composable
private fun EnhancedCommentCard(
    comment: starx.app.gitdesk.domain.model.RepoComment,
    isAuthor: Boolean,
    onEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onReact: (String) -> Unit
) {
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${comment.authorLogin} • ${comment.createdAt.take(10)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isAuthor) {
                    Row {
                        IconButton(onClick = { showEdit = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "编辑评论", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { showDelete = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "删除评论", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            MarkdownText(markdown = comment.body, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("+1" to "👍", "heart" to "❤️", "hooray" to "🎉", "rocket" to "🚀").forEach { (key, emoji) ->
                    AssistChip(
                        onClick = { onReact(key) },
                        label = { Text(emoji, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }

    if (showEdit) {
        var draft by remember(comment.id) { mutableStateOf(comment.body) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("编辑评论") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEdit = false
                        onEdit(draft)
                    },
                    enabled = draft.isNotBlank()
                ) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("取消") } }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除评论") },
            text = { Text("确认删除这条评论吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        showDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } }
        )
    }
}


@Composable
private fun CompactRepoActionChip(
    label: String,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.height(28.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
