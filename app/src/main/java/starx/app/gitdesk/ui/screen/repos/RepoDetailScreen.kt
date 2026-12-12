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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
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
import starx.app.gitdesk.data.local.DownloadedFileOpener
import starx.app.gitdesk.ui.components.DownloadCompletedCard
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.data.local.DraftStorage
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.ReleaseApkBehavior
import starx.app.gitdesk.domain.model.OverviewItemId
import starx.app.gitdesk.domain.model.PrCheckRun
import starx.app.gitdesk.domain.model.PrReviewInlineComment
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoCommitDetail
import starx.app.gitdesk.domain.model.RepoIssue
import starx.app.gitdesk.domain.model.RepoPullRequest
import starx.app.gitdesk.domain.model.RepoRelease
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.RepoWorkflowRun
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.ui.components.AiResultSheet
import starx.app.gitdesk.ui.components.AiTaskViewModel
import starx.app.gitdesk.ui.components.MarkdownEditorField
import starx.app.gitdesk.ui.components.MarkdownText
import starx.app.gitdesk.ui.components.MdBlock
import starx.app.gitdesk.ui.components.RepoInAppTarget
import starx.app.gitdesk.ui.components.parseGitHubInAppTarget
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.components.rememberPredictiveBackModifier
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.screen.explore.UserProfileSheet
import starx.app.gitdesk.ui.screen.explore.UserProfileViewModel
import starx.app.gitdesk.ui.screen.settings.CustomizationSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    onBack: () -> Unit,
    onOpenCodeBrowser: (repo: GitHubRepo, branch: String, branches: List<RepoBranch>, initialPath: String, openAsFile: Boolean) -> Unit,
    onOpenSettings: (repo: GitHubRepo) -> Unit,
    onOpenSecrets: (repo: GitHubRepo) -> Unit = {},
    viewModel: RepoDetailViewModel = hiltViewModel(),
    userProfileViewModel: UserProfileViewModel = hiltViewModel(),
    discussionsViewModel: RepoDiscussionsViewModel = hiltViewModel(),
    aiTaskViewModel: AiTaskViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val aiState by aiTaskViewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val repo = state.repo ?: return
    var branchMenuExpanded by remember { mutableStateOf(false) }
    var showCreateIssueDialog by remember { mutableStateOf(false) }
    var showCreatePrDialog by remember { mutableStateOf(false) }
    var showCustomizationSheet by remember { mutableStateOf(false) }
    var showCreateReleaseDialog by remember { mutableStateOf(false) }
    var showReleaseWizard by remember { mutableStateOf(false) }
    var showAskRepoSheet by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var pendingAiPrReviewBody by remember { mutableStateOf<String?>(null) }
    var isAiPrReviewTask by remember { mutableStateOf(false) }
    val markdownReferenceItems = remember(state.issues, state.pullRequests) {
        (state.issues.map { it.number to it.title } + state.pullRequests.map { it.number to it.title })
            .distinctBy { it.first }
            .sortedByDescending { it.first }
    }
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

    val predictiveBackModifier = rememberPredictiveBackModifier(
        onBack = {
            if (isActiveTabHiddenInTopBar) {
                viewModel.selectTab(visibleTabs.first())
            } else {
                onBack()
            }
        }
    )

    val handleGitHubLink: (String) -> Boolean = { url ->
        when (val target = parseGitHubInAppTarget(url, repo.ownerLogin, repo.name, state.activeBranch)) {
            is RepoInAppTarget.Tab -> {
                viewModel.selectTab(target.tab)
                true
            }
            is RepoInAppTarget.ReleaseTag -> {
                viewModel.focusReleaseTag(target.tag)
                true
            }
            is RepoInAppTarget.IssueDetail -> {
                viewModel.openIssueByNumber(target.number)
                true
            }
            is RepoInAppTarget.PullRequestDetail -> {
                viewModel.openPrByNumber(target.number)
                true
            }
            RepoInAppTarget.Discussions -> {
                discussionsViewModel.openRepo(repo.ownerLogin, repo.name)
                showDiscussionsSheet = true
                true
            }
            is RepoInAppTarget.CodePath -> {
                onOpenCodeBrowser(repo, target.branch, state.branches, target.path, target.isFile)
                true
            }
            is RepoInAppTarget.Commit -> {
                viewModel.openCommitDetail(target.sha)
                true
            }
            is RepoInAppTarget.Compare -> {
                viewModel.loadBranchesAndTags()
                viewModel.compareRefs(target.base, target.head)
                showCompareSheet = true
                true
            }
            is RepoInAppTarget.ExternalRepo -> {
                viewModel.openExternalRepo(target.owner, target.repo, target.tab)
                true
            }
            is RepoInAppTarget.UserProfile -> {
                userProfileViewModel.loadUser(target.username)
                showUserProfileSheet = true
                true
            }
            null -> false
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
        modifier = Modifier
            .then(predictiveBackModifier)
            .nestedScroll(blockOuterHorizontalSwipe),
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
                            contentDescription = _i18n.t("返回"),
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
                                Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = "Fork", modifier = Modifier.size(23.dp))
                            }
                        }
                        if (state.isOwner) {
                            IconButton(onClick = { onOpenSecrets(repo) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Key, contentDescription = "Secrets & Variables", modifier = Modifier.size(23.dp))
                            }
                            IconButton(onClick = { onOpenSettings(repo) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Settings, contentDescription = _i18n.t("仓库设置"), modifier = Modifier.size(23.dp))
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
                        leadingIcon = Icons.AutoMirrored.Filled.CompareArrows,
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
                        text = _i18n.t("当前查看: ${activeTab.label}", "Current tab: ${strings.repoTabLabel(activeTab)}"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.selectTab(visibleTabs.first()) }) {
                        Text(_i18n.t("返回${visibleTabs.first().label}", "Back to ${strings.repoTabLabel(visibleTabs.first())}"))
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
                                    text = _i18n.t("正在下载：${state.activeDownloadLabel}", "Downloading: ${state.activeDownloadLabel}"),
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
                                Text(_i18n.t("取消"))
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
            state.completedDownload?.let { savedFile ->
                val downloadOpenContext = LocalContext.current
                DownloadCompletedCard(
                    file = savedFile,
                    onOpen = {
                        val err = DownloadedFileOpener.openFile(downloadOpenContext, savedFile)
                        if (err != null) viewModel.reportError(err)
                    },
                    onDismiss = viewModel::dismissCompletedDownload,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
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
                        onOpenCode = { onOpenCodeBrowser(repo, state.activeBranch, state.branches, "", false) },
                        onOpenCodePath = { targetBranch, path, openAsFile -> onOpenCodeBrowser(repo, targetBranch, state.branches, path, openAsFile) },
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
                        },
                        onAiReadme = { mode ->
                            state.readmeText?.takeIf { it.isNotBlank() }?.let { md ->
                                aiTaskViewModel.processReadme(repo.fullName, md, mode)
                            }
                        },
                        onOpenAskRepo = { showAskRepoSheet = true },
                        onOpenInsights = { showInsightsSheet = true },
                        onLinkClick = handleGitHubLink
                    )
                    RepoTabId.COMMITS -> CommitsTabContent(
                        commits = state.commits,
                        isLoading = state.isLoadingCommits,
                        hasMore = state.hasMoreCommits,
                        isLoadingMore = state.isLoadingMoreCommits,
                        onRefresh = viewModel::refreshCommits,
                        onLoadMore = viewModel::loadMoreCommits,
                        onClickCommit = { viewModel.openCommitDetail(it.sha) }
                    )
                    RepoTabId.ISSUES -> IssuesTabContent(
                        state = state,
                        onFilterChange = viewModel::setIssueFilter,
                        onRefresh = viewModel::loadIssues,
                        onOpenCreate = { showCreateIssueDialog = true },
                        onSelectIssue = viewModel::openIssueDetail,
                        onLoadMore = viewModel::loadMoreIssues
                    )
                    RepoTabId.PULL_REQUESTS -> PullRequestsTabContent(
                        state = state,
                        onFilterChange = viewModel::setPrFilter,
                        onRefresh = viewModel::loadPullRequests,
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
                        onDispatchWorkflow = viewModel::requestDispatchWorkflow,
                        onSelectRun = viewModel::openRunDetail,
                        onOpenSecrets = { onOpenSecrets(repo) },
                        onLoadMore = viewModel::loadMoreActions
                    )
                    RepoTabId.RELEASES -> ReleasesTabContent(
                        state = state,
                        uiConfig = uiConfig,
                        onOpenCreate = { showCreateReleaseDialog = true },
                        onOpenWizard = { showReleaseWizard = true },
                        onEditRelease = { editingRelease = it },
                        onDeleteRelease = viewModel::deleteRelease,
                        onOpenTagCode = { tag -> onOpenCodeBrowser(repo, tag, state.branches, "", false) },
                        onUploadAsset = viewModel::uploadReleaseAsset,
                        onDeleteAsset = viewModel::deleteReleaseAsset,
                        onDownloadAsset = viewModel::downloadReleaseAsset,
                        onReportError = viewModel::reportError,
                        onLinkClick = handleGitHubLink,
                        onRefresh = viewModel::loadReleases,
                        onLoadMore = viewModel::loadMoreReleases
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
                            onOpenCode = { onOpenCodeBrowser(repo, state.activeBranch, state.branches, "", false) },
                        onOpenCodePath = { targetBranch, path, openAsFile -> onOpenCodeBrowser(repo, targetBranch, state.branches, path, openAsFile) },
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
                            },
                            onAiReadme = { mode ->
                                state.readmeText?.takeIf { it.isNotBlank() }?.let { md ->
                                    aiTaskViewModel.processReadme(repo.fullName, md, mode)
                                }
                            },
                            onOpenAskRepo = { showAskRepoSheet = true },
                            onOpenInsights = { showInsightsSheet = true },
                            onLinkClick = handleGitHubLink
                        )
                        RepoTabId.COMMITS -> CommitsTabContent(
                            commits = state.commits,
                            isLoading = state.isLoadingCommits,
                            hasMore = state.hasMoreCommits,
                            isLoadingMore = state.isLoadingMoreCommits,
                            onRefresh = viewModel::refreshCommits,
                            onLoadMore = viewModel::loadMoreCommits,
                            onClickCommit = { viewModel.openCommitDetail(it.sha) }
                        )
                        RepoTabId.ISSUES -> IssuesTabContent(
                            state = state,
                            onFilterChange = viewModel::setIssueFilter,
                        onRefresh = viewModel::loadIssues,
                            onOpenCreate = { showCreateIssueDialog = true },
                            onSelectIssue = viewModel::openIssueDetail,
                            onLoadMore = viewModel::loadMoreIssues
                        )
                        RepoTabId.PULL_REQUESTS -> PullRequestsTabContent(
                            state = state,
                            onFilterChange = viewModel::setPrFilter,
                        onRefresh = viewModel::loadPullRequests,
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
                            onDispatchWorkflow = viewModel::requestDispatchWorkflow,
                            onSelectRun = viewModel::openRunDetail,
                            onOpenSecrets = { onOpenSecrets(repo) },
                            onLoadMore = viewModel::loadMoreActions
                        )
                        RepoTabId.RELEASES -> ReleasesTabContent(
                            state = state,
                            uiConfig = uiConfig,
                            onOpenCreate = { showCreateReleaseDialog = true },
                            onOpenWizard = { showReleaseWizard = true },
                            onEditRelease = { editingRelease = it },
                        onDeleteRelease = viewModel::deleteRelease,
                            onOpenTagCode = { tag -> onOpenCodeBrowser(repo, tag, state.branches, "", false) },
                            onUploadAsset = viewModel::uploadReleaseAsset,
                            onDeleteAsset = viewModel::deleteReleaseAsset,
                            onDownloadAsset = viewModel::downloadReleaseAsset,
                            onReportError = viewModel::reportError,
                            onLinkClick = handleGitHubLink,
                            onRefresh = viewModel::loadReleases,
                            onLoadMore = viewModel::loadMoreReleases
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
            onMergeBranches = viewModel::mergeBranches,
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
        var isDraftingAi by remember { mutableStateOf(false) }
        var aiDraftError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateIssueDialog = false },
            title = { Text(_i18n.t("新建 Issue")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(_i18n.t("标题")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = title.isNotBlank() && !isDraftingAi,
                            onClick = {
                                isDraftingAi = true
                                aiDraftError = null
                                aiTaskViewModel.draftIssueOrPr(
                                    repoName = repo.fullName,
                                    isPr = false,
                                    title = title,
                                    briefNote = body,
                                    onSuccess = { drafted ->
                                        body = drafted
                                        isDraftingAi = false
                                    },
                                    onError = { err ->
                                        aiDraftError = err
                                        isDraftingAi = false
                                    }
                                )
                            }
                        ) {
                            if (isDraftingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("AI 起草中…"))
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(_i18n.t("AI 一键起草正文"))
                            }
                        }
                    }
                    if (!aiDraftError.isNullOrBlank()) {
                        Text(aiDraftError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                    MarkdownEditorField(value = body, onValueChange = { body = it }, label = _i18n.t("详细说明 (支持 Markdown)"), minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateIssueDialog = false
                        viewModel.createIssue(title, body)
                    },
                    enabled = title.isNotBlank()
                ) { Text(_i18n.t("提交")) }
            },
            dismissButton = { TextButton(onClick = { showCreateIssueDialog = false }) { Text(_i18n.t("取消")) } }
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
        var isDraftingPrAi by remember { mutableStateOf(false) }
        var prAiDraftError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreatePrDialog = false },
            title = { Text(_i18n.t("发起 Pull Request")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { headExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(_i18n.t("源: $headBranch", "Source: $headBranch"), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                Text(_i18n.t("目标: $baseBranch", "Target: $baseBranch"), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        label = { Text(_i18n.t("PR 标题")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = prTitle.isNotBlank() && !isDraftingPrAi,
                            onClick = {
                                isDraftingPrAi = true
                                prAiDraftError = null
                                aiTaskViewModel.draftIssueOrPr(
                                    repoName = repo.fullName,
                                    isPr = true,
                                    title = prTitle,
                                    briefNote = "分支合并：$headBranch -> $baseBranch\n$prBody",
                                    onSuccess = { drafted ->
                                        prBody = drafted
                                        isDraftingPrAi = false
                                    },
                                    onError = { err ->
                                        prAiDraftError = err
                                        isDraftingPrAi = false
                                    }
                                )
                            }
                        ) {
                            if (isDraftingPrAi) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("AI 起草中…"))
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(_i18n.t("AI 一键起草 PR 说明"))
                            }
                        }
                    }
                    if (!prAiDraftError.isNullOrBlank()) {
                        Text(prAiDraftError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                    MarkdownEditorField(
                        value = prBody,
                        onValueChange = { prBody = it },
                        label = _i18n.t("变更说明 (支持 Markdown)"),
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
                ) { Text(_i18n.t("发起 PR")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePrDialog = false }) { Text(_i18n.t("取消")) }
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

    state.dispatchingWorkflow?.let { wf ->
        WorkflowDispatchDialog(
            workflow = wf,
            defaultBranch = state.activeBranch,
            branches = state.branches,
            inputs = state.dispatchInputs,
            onConfirm = { ref, values -> viewModel.dispatchWorkflow(wf, ref, values) },
            onDismiss = viewModel::dismissDispatchDialog
        )
    }

    if (state.isLoadingCommitDetail || state.selectedCommitDetail != null) {
        CommitDetailSheet(
            detail = state.selectedCommitDetail,
            isLoading = state.isLoadingCommitDetail,
            onCreateBranchFromCommit = viewModel::createBranch,
            onCreateTagFromCommit = viewModel::createTag,
            onAiReviewCommit = { commit ->
                isAiPrReviewTask = false
                val summary = commit.files.joinToString("\n\n") { f ->
                    "File: ${f.filename} (+${f.additions}/-${f.deletions})\n${f.patch.orEmpty().take(1500)}"
                }
                aiTaskViewModel.reviewCommitDiff(commit.sha.take(7) + " " + commit.message.lines().firstOrNull().orEmpty(), summary)
            },
            onDismiss = viewModel::dismissCommitDetail
        )
    }

    state.selectedIssue?.let { issue ->
        IssueDetailSheet(
            issue = issue,
            repoWebBaseUrl = "https://github.com/${repo.ownerLogin}/${repo.name}/blob/${state.activeBranch}/",
            onLinkClick = handleGitHubLink,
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
            repoWebBaseUrl = "https://github.com/${repo.ownerLogin}/${repo.name}/blob/${state.activeBranch}/",
            onLinkClick = handleGitHubLink,
            currentUserLogin = state.currentUserLogin,
            files = state.prFiles,
            checkRuns = state.prCheckRuns,
            comments = state.prComments,
            inlineComments = state.prInlineComments,
            referenceItems = markdownReferenceItems,
            pendingReviewBody = pendingAiPrReviewBody,
            onConsumePendingReviewBody = { pendingAiPrReviewBody = null },
            onAddInlineComment = viewModel::addPrInlineReviewComment,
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
            onAiSummarizePr = { targetPr, files ->
                isAiPrReviewTask = true
                val summary = files.joinToString("\n\n") { f ->
                    "File: ${f.filename} (+${f.additions}/-${f.deletions})\n${f.patch.orEmpty().take(1500)}"
                }
                aiTaskViewModel.summarizePrDiff("#${targetPr.number} ${targetPr.title}", summary)
            },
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
            onAiDiagnoseJob = { job ->
                viewModel.diagnoseJobLogWithAi(job) { title, fullLog ->
                    isAiPrReviewTask = false
                    aiTaskViewModel.diagnoseActionsLog(title, fullLog)
                }
            },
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
                                text = state.viewingJobLogTitle ?: _i18n.t("Job 日志"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = _i18n.t("${logLines.size} 行日志", "${logLines.size} log lines"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = viewModel::closeJobFullLog) {
                            Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                aiTaskViewModel.diagnoseActionsLog(
                                    jobTitle = state.viewingJobLogTitle ?: "Job",
                                    fullLog = state.viewingJobFullLog.orEmpty()
                                )
                            },
                            enabled = !state.isLoadingJobFullLog && !state.viewingJobFullLog.isNullOrBlank()
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = _i18n.t("AI 诊断日志"), tint = MaterialTheme.colorScheme.primary)
                        }
                        val logShareContext = LocalContext.current
                        IconButton(
                            onClick = {
                                val text = logLines.joinToString("\n")
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, state.viewingJobLogTitle ?: "Actions Log")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                runCatching {
                                    logShareContext.startActivity(Intent.createChooser(sendIntent, _i18n.t("分享/导出日志")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            enabled = !state.isLoadingJobFullLog && logLines.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = LocalStrings.current["actions.share_log"])
                        }
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(logLines.joinToString("\n"))) },
                            enabled = !state.isLoadingJobFullLog && logLines.isNotEmpty()
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = _i18n.t("复制日志"))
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
                        placeholder = { Text(_i18n.t("过滤日志关键词（如 error / warning）…")) },
                        singleLine = true,
                        trailingIcon = {
                            if (logQuery.isNotEmpty()) {
                                IconButton(onClick = { logQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = _i18n.t("清除"))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlyErrorsAndWarnings,
                            onClick = { onlyErrorsAndWarnings = false },
                            label = { Text(_i18n.t("全部日志")) }
                        )
                        FilterChip(
                            selected = onlyErrorsAndWarnings,
                            onClick = { onlyErrorsAndWarnings = !onlyErrorsAndWarnings },
                            label = { Text(_i18n.t("仅错误 / 警告")) }
                        )
                    }
                }

                if (state.isLoadingJobFullLog) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (logLines.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(_i18n.t("无匹配日志行"), color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    AiResultSheet(
        state = aiState,
        onDismiss = {
            isAiPrReviewTask = false
            aiTaskViewModel.dismiss()
        },
        onStop = aiTaskViewModel::stopStreaming,
        onRegenerate = aiTaskViewModel::regenerate,
        primaryActionLabel = if (isAiPrReviewTask && state.selectedPr != null) _i18n.t("填入审核意见", "Use in Review") else null,
        onPrimaryAction = if (isAiPrReviewTask && state.selectedPr != null) { md ->
            pendingAiPrReviewBody = md
            isAiPrReviewTask = false
            aiTaskViewModel.dismiss()
        } else null
    )

    if (showReleaseWizard) {
        ReleaseWizardSheet(
            owner = repo.ownerLogin,
            repoName = repo.name,
            branch = state.activeBranch,
            onReleaseDone = { viewModel.selectTab(RepoTabId.RELEASES) },
            onDismiss = { showReleaseWizard = false }
        )
    }

    if (showAskRepoSheet) {
        AskRepoSheet(
            repoFullName = repo.fullName,
            branch = state.activeBranch,
            description = repo.description,
            readmeText = state.readmeText,
            onDismiss = { showAskRepoSheet = false }
        )
    }

    if (showInsightsSheet) {
        RepoInsightsSheet(
            owner = repo.ownerLogin,
            repoName = repo.name,
            onDismiss = { showInsightsSheet = false }
        )
    }
}


@Composable
private fun CommitsTabContent(
    commits: List<starx.app.gitdesk.domain.model.RepoCommitSummary>,
    isLoading: Boolean,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onClickCommit: (starx.app.gitdesk.domain.model.RepoCommitSummary) -> Unit
) {
    val _i18n = LocalStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${LocalStrings.current["commits.title"]} (${commits.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"), modifier = Modifier.size(18.dp))
            }
        }
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return
        }
        if (commits.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(LocalStrings.current["commits.empty"]) }
            return
        }
        val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text(if (isLoadingMore) _i18n.t("正在加载更多…") else LocalStrings.current["commits.load_more"])
                }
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
    onCreateBranchFromCommit: (branchName: String, sha: String) -> Unit,
    onCreateTagFromCommit: (tagName: String, sha: String) -> Unit,
    onAiReviewCommit: ((RepoCommitDetail) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    var showBranchDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text(_i18n.t("提交详情"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭")) } }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { showBranchDialog = true },
                        label = { Text(_i18n.t("从此提交建分支"), style = MaterialTheme.typography.labelSmall) }
                    )
                    AssistChip(
                        onClick = { showTagDialog = true },
                        label = { Text(_i18n.t("从此提交打 Tag"), style = MaterialTheme.typography.labelSmall) }
                    )
                    if (onAiReviewCommit != null && detail.files.isNotEmpty()) {
                        AssistChip(
                            onClick = { onAiReviewCommit(detail) },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(_i18n.t("AI 审查", "AI Review"), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = _i18n.t("变更 ${detail.files.size} 个文件：+${detail.additions} / -${detail.deletions}", "${detail.files.size} changed files: +${detail.additions} / -${detail.deletions}"),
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

    if (showBranchDialog && detail != null) {
        var newBranch by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBranchDialog = false },
            title = { Text(_i18n.t("从此提交新建分支")) },
            text = {
                OutlinedTextField(
                    value = newBranch,
                    onValueChange = { newBranch = it },
                    label = { Text(_i18n.t("新分支名称")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBranchDialog = false
                        onCreateBranchFromCommit(newBranch.trim(), detail.sha)
                    },
                    enabled = newBranch.isNotBlank()
                ) { Text(_i18n.t("创建")) }
            },
            dismissButton = { TextButton(onClick = { showBranchDialog = false }) { Text(_i18n.t("取消")) } }
        )
    }

    if (showTagDialog && detail != null) {
        var newTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text(_i18n.t("从此提交创建 Tag")) },
            text = {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    label = { Text(_i18n.t("Tag 名称（如 v1.0.0）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showTagDialog = false
                        onCreateTagFromCommit(newTag.trim(), detail.sha)
                    },
                    enabled = newTag.isNotBlank()
                ) { Text(_i18n.t("创建")) }
            },
            dismissButton = { TextButton(onClick = { showTagDialog = false }) { Text(_i18n.t("取消")) } }
        )
    }
}

private val hunkHeaderRegex = Regex("""^@@ -\d+(?:,\d+)? \+(\d+)(?:,\d+)? @@""")

@Composable
private fun ChangedFileDiffCard(
    file: RepoChangedFile,
    inlineComments: List<PrReviewInlineComment> = emptyList(),
    isViewed: Boolean = false,
    onToggleViewed: (() -> Unit)? = null,
    onClickDiffLine: ((path: String, line: Int, codeLine: String) -> Unit)? = null
) {
    val _i18n = LocalStrings.current
    var expanded by remember(file.filename) { mutableStateOf(false) }
    LaunchedEffect(isViewed) {
        if (isViewed) expanded = false
    }
    val cardShape = RoundedCornerShape(14.dp)
    val bgColor = if (file.patch != null) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }
    val commentsByLine = remember(inlineComments) { inlineComments.groupBy { it.line } }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = buildString {
                            append("${file.status} +${file.additions}/-${file.deletions}")
                            if (inlineComments.isNotEmpty()) append(_i18n.t(" • ${inlineComments.size}评", " • ${inlineComments.size}c"))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onToggleViewed != null) {
                        FilterChip(
                            selected = isViewed,
                            onClick = onToggleViewed,
                            label = {
                                Text(
                                    if (isViewed) _i18n.t("已阅", "Viewed") else _i18n.t("标记已阅", "View"),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
            if (expanded && !file.patch.isNullOrBlank()) {
                var changesOnly by remember(file.filename) { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onClickDiffLine != null) {
                        Text(
                            text = _i18n.t("点击代码行可发表行内评审", "Tap a line to add inline review"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    FilterChip(
                        selected = changesOnly,
                        onClick = { changesOnly = !changesOnly },
                        label = {
                            Text(
                                text = if (changesOnly) _i18n.t("已折叠上下文", "Changes only") else _i18n.t("仅看变更行", "Collapse context"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
                val parsedPatchLines = remember(file.patch) {
                    var currentNewLine = 0
                    file.patch.lines().take(160).map { line ->
                        val hunk = hunkHeaderRegex.find(line)
                        when {
                            hunk != null -> {
                                currentNewLine = hunk.groupValues[1].toIntOrNull() ?: 0
                                line to null
                            }
                            line.startsWith("-") && !line.startsWith("---") -> line to null
                            line.startsWith("+") && !line.startsWith("+++") -> {
                                val lineNo = currentNewLine
                                currentNewLine++
                                line to lineNo
                            }
                            line.startsWith("\\") -> line to null
                            else -> {
                                val lineNo = if (currentNewLine > 0) currentNewLine else null
                                if (currentNewLine > 0) currentNewLine++
                                line to lineNo
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    val isDarkTheme = LocalIsDarkTheme.current
                    Column {
                        val visiblePatchLines = remember(parsedPatchLines, changesOnly) {
                            if (!changesOnly) parsedPatchLines
                            else parsedPatchLines.filter { (l, _) ->
                                (l.startsWith("+") && !l.startsWith("+++")) ||
                                    (l.startsWith("-") && !l.startsWith("---")) ||
                                    l.startsWith("@@")
                            }
                        }
                        visiblePatchLines.forEach { (line, newLineNo) ->
                            val isAdded = line.startsWith("+") && !line.startsWith("+++")
                            val isRemoved = line.startsWith("-") && !line.startsWith("---")
                            val isHunk = line.startsWith("@@")
                            val bg = when {
                                isAdded -> Color(0xFF2EA043).copy(alpha = 0.2f)
                                isRemoved -> Color(0xFFF85149).copy(alpha = 0.2f)
                                isHunk -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                            val rowClickMod = if (onClickDiffLine != null && newLineNo != null && newLineNo > 0) {
                                Modifier.clickable { onClickDiffLine(file.filename, newLineNo, line) }
                            } else Modifier
                            val prefixText = if (newLineNo != null && newLineNo > 0) "${newLineNo.toString().padStart(4, ' ')} " else "     "
                            val markerChar = if (isAdded || isRemoved || line.startsWith(" ")) line.take(1) else ""
                            val codeBody = if (markerChar.isNotEmpty() && !isHunk) line.drop(1) else line
                            val highlightedCode = remember(codeBody, file.filename, isDarkTheme, isHunk) {
                                if (isHunk) AnnotatedString(codeBody)
                                else CodeHighlighter.highlight(codeBody, isDarkTheme, file.filename)
                            }
                            Row(
                                modifier = Modifier
                                    .background(bg)
                                    .then(rowClickMod)
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prefixText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                )
                                if (markerChar.isNotEmpty() && !isHunk) {
                                    Text(
                                        text = markerChar,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isAdded -> Color(0xFF2EA043)
                                                isRemoved -> Color(0xFFF85149)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    )
                                }
                                Text(
                                    text = highlightedCode,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = if (isHunk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                            if (newLineNo != null) {
                                commentsByLine[newLineNo].orEmpty().forEach { ic ->
                                    Column(
                                        modifier = Modifier
                                            .padding(start = 24.dp, top = 2.dp, bottom = 4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "@${ic.authorLogin} · L${ic.line}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(text = ic.body, style = MaterialTheme.typography.bodySmall)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IssuesTabContent(
    state: RepoDetailUiState,
    onFilterChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenCreate: () -> Unit,
    onSelectIssue: (RepoIssue) -> Unit,
    onLoadMore: () -> Unit
) {
    val _i18n = LocalStrings.current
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenCreate,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(LocalStrings.current["repo.new_issue"], style = MaterialTheme.typography.labelMedium)
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isLoadingIssues,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"), modifier = Modifier.size(18.dp))
                }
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
                    label = { Text(_i18n.t("标签: $activeLabel", "Label: $activeLabel")) },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = _i18n.t("清除筛选"), modifier = Modifier.size(14.dp)) }
                )
                Text(
                    text = _i18n.t("${displayedIssues.size} 条", "${displayedIssues.size} items"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.isLoadingIssues) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (displayedIssues.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(_i18n.t("暂无 Issues")) }
        } else {
            val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Text(_i18n.t("${issue.authorLogin} • ${issue.commentsCount} 条评论 • ${issue.createdAt.take(10)}", "${issue.authorLogin} • ${issue.commentsCount} comments • ${issue.createdAt.take(10)}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text(if (state.isLoadingMoreIssues) _i18n.t("正在加载更多…") else _i18n.t("加载更多 Issues"))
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
    onRefresh: () -> Unit,
    onOpenCreatePr: () -> Unit,
    onSelectPr: (RepoPullRequest) -> Unit,
    onLoadMore: () -> Unit
) {
    val _i18n = LocalStrings.current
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenCreatePr,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(LocalStrings.current["repo.new_pr"], style = MaterialTheme.typography.labelMedium)
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isLoadingPrs,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"), modifier = Modifier.size(18.dp))
                }
            }
        }
        if (state.isLoadingPrs) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.pullRequests.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(LocalStrings.current["pr.empty"]) }
        } else {
            val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pullRequests, key = { it.id }) { pr ->
                    Card(onClick = { onSelectPr(pr) }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${pr.number} ${pr.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                val (badgeLabel, badgeColor) = when {
                                    pr.isMerged -> "Merged" to Color(0xFF8B5CF6)
                                    pr.state == "closed" -> "Closed" to Color(0xFFEF4444)
                                    pr.isDraft -> "Draft" to Color(0xFF64748B)
                                    else -> "Open" to Color(0xFF16A34A)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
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
                            Text(if (state.isLoadingMorePrs) _i18n.t("正在加载更多…") else LocalStrings.current["pr.load_more"])
                        }
                    }
                }
            }
        }
    }

}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IssueDetailSheet(
    issue: RepoIssue,
    repoWebBaseUrl: String? = null,
    onLinkClick: ((String) -> Boolean)? = null,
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
    val _i18n = LocalStrings.current
    val draftContext = LocalContext.current
    val draftKey = "issue_reply_${issue.id}"
    var replyText by remember(draftKey) { mutableStateOf(DraftStorage.load(draftContext, draftKey)) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Issue #${issue.number}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭")) } }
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
            Text(_i18n.t("状态: ${issue.state} • 作者: ${issue.authorLogin}", "State: ${issue.state} • Author: ${issue.authorLogin}"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (issue.body.isNotBlank()) MarkdownText(markdown = issue.body, repoWebBaseUrl = repoWebBaseUrl, onLinkClick = onLinkClick, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onToggleState) {
                    Text(if (issue.state == "open") LocalStrings.current["issues.close"] else LocalStrings.current["issues.reopen"])
                }
                OutlinedButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(LocalStrings.current["common.edit"])
                }
                OutlinedButton(onClick = {
                    onLoadLabels()
                    showMetaDialog = true
                }) {
                    Text(_i18n.t("标签/指派"))
                }
            }
            HorizontalDivider()
            Text(_i18n.t("评论 (${comments.size})", "Comments (${comments.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            comments.forEach { c ->
                EnhancedCommentCard(
                    comment = c,
                    repoWebBaseUrl = repoWebBaseUrl,
                    onLinkClick = onLinkClick,
                    isAuthor = currentUserLogin.isNotBlank() && c.authorLogin.equals(currentUserLogin, ignoreCase = true),
                    onEdit = { newBody -> onEditComment(c.id, newBody) },
                    onDelete = { onDeleteComment(c.id) },
                    onReact = { emoji -> onReactComment(c.id, emoji) }
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DraftStorage.quickReplyTemplates) { tpl ->
                    AssistChip(
                        onClick = {
                            replyText = if (replyText.isBlank()) tpl else "$replyText\n$tpl"
                            DraftStorage.save(draftContext, draftKey, replyText)
                        },
                        label = { Text(tpl, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = replyText,
                onValueChange = {
                    replyText = it
                    DraftStorage.save(draftContext, draftKey, it)
                },
                label = { Text(_i18n.t("添加评论（草稿自动保存）")) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onAddComment(replyText)
                    replyText = ""
                    DraftStorage.clear(draftContext, draftKey)
                },
                enabled = replyText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(_i18n.t("发送评论")) }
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
            title = { Text(_i18n.t("编辑 Issue #${issue.number}", "Edit Issue #${issue.number}")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(_i18n.t("标题")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(_i18n.t("正文")) }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        onEditIssue(title, body)
                    },
                    enabled = title.isNotBlank()
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(_i18n.t("取消")) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullRequestDetailSheet(
    pr: RepoPullRequest,
    repoWebBaseUrl: String? = null,
    onLinkClick: ((String) -> Boolean)? = null,
    currentUserLogin: String,
    files: List<RepoChangedFile>,
    checkRuns: List<PrCheckRun> = emptyList(),
    comments: List<starx.app.gitdesk.domain.model.RepoComment>,
    inlineComments: List<PrReviewInlineComment> = emptyList(),
    referenceItems: List<Pair<Int, String>> = emptyList(),
    pendingReviewBody: String? = null,
    onConsumePendingReviewBody: () -> Unit = {},
    onAddInlineComment: (path: String, line: Int, body: String) -> Unit = { _, _, _ -> },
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
    onAiSummarizePr: (RepoPullRequest, List<RepoChangedFile>) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var replyText by remember { mutableStateOf("") }
    var mergeMethod by remember { mutableStateOf("merge") }
    var showReviewDialog by remember { mutableStateOf(false) }
    var reviewEvent by remember(pr.id) { mutableStateOf("APPROVE") }
    var reviewBody by remember(pr.id) { mutableStateOf("") }
    var showMetaDialog by remember { mutableStateOf(false) }
    var inlineCommentTarget by remember { mutableStateOf<Triple<String, Int, String>?>(null) }
    var viewedFiles by remember(pr.id) { mutableStateOf(emptySet<String>()) }
    var checksExpanded by remember(pr.id) { mutableStateOf(false) }

    LaunchedEffect(pendingReviewBody) {
        if (!pendingReviewBody.isNullOrBlank()) {
            reviewBody = pendingReviewBody
            reviewEvent = "COMMENT"
            showReviewDialog = true
            onConsumePendingReviewBody()
        }
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Pull Request #${pr.number}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭")) } }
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
            Text(_i18n.t("${pr.headBranch} → ${pr.baseBranch} • +${pr.additions} / -${pr.deletions} (${pr.changedFiles} 文件)", "${pr.headBranch} → ${pr.baseBranch} • +${pr.additions} / -${pr.deletions} (${pr.changedFiles} files)"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (pr.body.isNotBlank()) MarkdownText(markdown = pr.body, repoWebBaseUrl = repoWebBaseUrl, onLinkClick = onLinkClick, modifier = Modifier.fillMaxWidth())

            if (checkRuns.isNotEmpty()) {
                val passed = checkRuns.count { it.status == "completed" && (it.conclusion == "success" || it.conclusion == "neutral" || it.conclusion == "skipped") }
                val failed = checkRuns.count { it.status == "completed" && it.conclusion != "success" && it.conclusion != "neutral" && it.conclusion != "skipped" }
                val pending = checkRuns.size - passed - failed
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { checksExpanded = !checksExpanded },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            failed > 0 -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            pending > 0 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = _i18n.t(
                                    "CI 检查汇总：通过 $passed • 失败 $failed • 进行中 $pending",
                                    "CI Checks: $passed passed • $failed failed • $pending pending"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (failed > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (checksExpanded) _i18n.t("收起", "Hide") else _i18n.t("详情", "Details"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (checksExpanded) {
                            checkRuns.forEach { chk ->
                                val chkFail = chk.status == "completed" && chk.conclusion != "success" && chk.conclusion != "neutral" && chk.conclusion != "skipped"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = chk.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = chk.conclusion ?: chk.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chkFail) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
                    Icon(Icons.AutoMirrored.Filled.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(_i18n.t("合并 Pull Request ($mergeMethod)", "Merge Pull Request ($mergeMethod)"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showReviewDialog = true }, modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("提交 Review 审查"))
                    }
                    OutlinedButton(
                        onClick = {
                            onLoadLabels()
                            showMetaDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(_i18n.t("标签与指派"))
                    }
                }
            }
            if (!pr.isMerged) {
                OutlinedButton(onClick = onTogglePrState, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pr.state == "open") _i18n.t("关闭 Pull Request") else _i18n.t("重新打开 Pull Request"))
                }
            }

            if (files.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(_i18n.t("变更文件 (${files.size})", "Changed Files (${files.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (viewedFiles.isNotEmpty()) {
                            Text(
                                text = _i18n.t("已阅 ${viewedFiles.size}/${files.size}", "Viewed ${viewedFiles.size}/${files.size}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    TextButton(
                        onClick = { onAiSummarizePr(pr, files) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(_i18n.t("AI 总结 Diff"), style = MaterialTheme.typography.labelSmall)
                    }
                }
                files.forEach { file ->
                    val fileInlineComments = inlineComments.filter { it.path == file.filename }
                    val isFileViewed = file.filename in viewedFiles
                    ChangedFileDiffCard(
                        file = file,
                        inlineComments = fileInlineComments,
                        isViewed = isFileViewed,
                        onToggleViewed = {
                            viewedFiles = if (isFileViewed) viewedFiles - file.filename else viewedFiles + file.filename
                        },
                        onClickDiffLine = { path, line, codeLine ->
                            inlineCommentTarget = Triple(path, line, codeLine)
                        }
                    )
                }
            }

            HorizontalDivider()
            Text(_i18n.t("评论 (${comments.size})", "Comments (${comments.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            comments.forEach { c ->
                EnhancedCommentCard(
                    comment = c,
                    repoWebBaseUrl = repoWebBaseUrl,
                    onLinkClick = onLinkClick,
                    isAuthor = currentUserLogin.isNotBlank() && c.authorLogin.equals(currentUserLogin, ignoreCase = true),
                    onEdit = { newBody -> onEditComment(c.id, newBody) },
                    onDelete = { onDeleteComment(c.id) },
                    onReact = { emoji -> onReactComment(c.id, emoji) }
                )
            }
            val prDraftContext = LocalContext.current
            val prDraftKey = "pr_reply_${pr.id}"
            LaunchedEffect(prDraftKey) {
                if (replyText.isBlank()) {
                    val saved = DraftStorage.load(prDraftContext, prDraftKey)
                    if (saved.isNotBlank()) replyText = saved
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DraftStorage.quickReplyTemplates) { tpl ->
                    AssistChip(
                        onClick = {
                            replyText = if (replyText.isBlank()) tpl else "$replyText\n$tpl"
                            DraftStorage.save(prDraftContext, prDraftKey, replyText)
                        },
                        label = { Text(tpl, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = replyText,
                onValueChange = {
                    replyText = it
                    DraftStorage.save(prDraftContext, prDraftKey, it)
                },
                label = { Text(_i18n.t("添加 PR 评论（草稿自动保存）")) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onAddComment(replyText)
                    replyText = ""
                    DraftStorage.clear(prDraftContext, prDraftKey)
                },
                enabled = replyText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(_i18n.t("发送评论")) }
        }
        }
    }

    inlineCommentTarget?.let { (path, line, codeLine) ->
        var inlineBody by remember(path, line) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { inlineCommentTarget = null },
            title = { Text(_i18n.t("行内评审评论")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$path : L$line",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = codeLine.trim(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = inlineBody,
                        onValueChange = { inlineBody = it },
                        label = { Text(_i18n.t("评审评论内容")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddInlineComment(path, line, inlineBody)
                        inlineCommentTarget = null
                    },
                    enabled = inlineBody.isNotBlank()
                ) { Text(_i18n.t("发表")) }
            },
            dismissButton = {
                TextButton(onClick = { inlineCommentTarget = null }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(_i18n.t("PR #${pr.number} 代码审查 (Review)", "PR #${pr.number} Review")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("APPROVE" to _i18n.t("批准"), "REQUEST_CHANGES" to _i18n.t("请求修改"), "COMMENT" to _i18n.t("仅评论")).forEach { (ev, label) ->
                            FilterChip(
                                selected = reviewEvent == ev,
                                onClick = { reviewEvent = ev },
                                label = { Text(label) }
                            )
                        }
                    }
                    MarkdownEditorField(
                        value = reviewBody,
                        onValueChange = { reviewBody = it },
                        label = _i18n.t("审查意见（请求修改/仅评论时必填）", "Review comment (required for changes/comment)"),
                        minLines = 3,
                        maxLines = 7,
                        referenceItems = referenceItems
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReviewDialog = false
                        onSubmitReview(reviewEvent, reviewBody)
                        reviewBody = ""
                    },
                    enabled = reviewEvent == "APPROVE" || reviewBody.isNotBlank()
                ) { Text(_i18n.t("提交审查")) }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text(_i18n.t("取消")) }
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
    val _i18n = LocalStrings.current
    var selectedLabels by remember { mutableStateOf(initialLabels.toSet()) }
    var customLabelsInput by remember { mutableStateOf("") }
    var assigneesInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(_i18n.t("管理标签与指派人")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (availableLabels.isNotEmpty()) {
                    Text(_i18n.t("仓库已有标签（点击多选）"), style = MaterialTheme.typography.labelMedium)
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
                    label = { Text(_i18n.t("额外标签（逗号分隔，可选）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assigneesInput,
                    onValueChange = { assigneesInput = it },
                    label = { Text(_i18n.t("指派人 GitHub 用户名（逗号分隔，可选）")) },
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
            }) { Text(_i18n.t("保存")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(_i18n.t("取消")) }
        }
    )
}


@Composable
private fun EnhancedCommentCard(
    comment: starx.app.gitdesk.domain.model.RepoComment,
    repoWebBaseUrl: String? = null,
    onLinkClick: ((String) -> Boolean)? = null,
    isAuthor: Boolean,
    onEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onReact: (String) -> Unit
) {
    val _i18n = LocalStrings.current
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
                            Icon(Icons.Default.Edit, contentDescription = _i18n.t("编辑评论"), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { showDelete = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("删除评论"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            MarkdownText(markdown = comment.body, repoWebBaseUrl = repoWebBaseUrl, onLinkClick = onLinkClick, modifier = Modifier.fillMaxWidth())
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
            title = { Text(_i18n.t("编辑评论")) },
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
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text(_i18n.t("取消")) } }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(_i18n.t("删除评论")) },
            text = { Text(_i18n.t("确认删除这条评论吗？")) },
            confirmButton = {
                Button(
                    onClick = {
                        showDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(_i18n.t("删除")) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(_i18n.t("取消")) } }
        )
    }
}


