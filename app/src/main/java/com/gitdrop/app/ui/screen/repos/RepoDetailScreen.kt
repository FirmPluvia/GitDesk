package com.gitdrop.app.ui.screen.repos

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.OverviewItemId
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoIssue
import com.gitdrop.app.domain.model.RepoPullRequest
import com.gitdrop.app.domain.model.RepoRelease
import com.gitdrop.app.domain.model.RepoTabId
import com.gitdrop.app.domain.model.RepoWorkflowRun
import com.gitdrop.app.domain.model.UiCustomizationConfig
import com.gitdrop.app.ui.components.MarkdownText
import com.gitdrop.app.ui.screen.push.formatBytes
import com.gitdrop.app.ui.screen.settings.CustomizationSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    onBack: () -> Unit,
    onOpenCodeBrowser: (repo: GitHubRepo, branch: String, branches: List<RepoBranch>) -> Unit,
    onOpenSettings: (repo: GitHubRepo) -> Unit,
    viewModel: RepoDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val repo = state.repo ?: return
    var branchMenuExpanded by remember { mutableStateOf(false) }
    var showCreateIssueDialog by remember { mutableStateOf(false) }
    var showCustomizationSheet by remember { mutableStateOf(false) }
    var showCreateReleaseDialog by remember { mutableStateOf(false) }
    var editingRelease by remember { mutableStateOf<RepoRelease?>(null) }

    val visibleTabs = remember(uiConfig.repoTabOrder, uiConfig.hiddenRepoTabs) {
        uiConfig.repoTabOrder.filter { !uiConfig.hiddenRepoTabs.contains(it) }
            .ifEmpty { listOf(RepoTabId.OVERVIEW) }
    }
    // Keep state.selectedTab even if hidden from top bar so Overview clicks always work!
    val activeTab = state.selectedTab
    val isActiveTabHiddenInTopBar = activeTab !in visibleTabs

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isActiveTabHiddenInTopBar) {
                            viewModel.selectTab(visibleTabs.first())
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleStar) {
                        Icon(
                            imageVector = if (state.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star",
                            tint = if (state.isStarred) Color(0xFFE3B341) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showCustomizationSheet = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "自定义布局")
                    }
                    IconButton(onClick = { onOpenSettings(repo) }) {
                        Icon(Icons.Default.Settings, contentDescription = "仓库设置")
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    AssistChip(
                        onClick = { branchMenuExpanded = true },
                        label = { Text(state.activeBranch, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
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
                Text(
                    text = "${if (repo.isPrivate) "私有" else "公开"} • ★ ${repo.stargazersCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isActiveTabHiddenInTopBar) {
                ScrollableTabRow(
                    selectedTabIndex = visibleTabs.indexOf(activeTab).coerceAtLeast(0),
                    edgePadding = 12.dp
                ) {
                    visibleTabs.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(tab.label) }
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

            when (activeTab) {
                RepoTabId.OVERVIEW -> OverviewTabContent(
                    repo = repo,
                    uiConfig = uiConfig,
                    readmeText = state.readmeText,
                    isLoading = state.isLoadingOverview,
                    onOpenCode = { onOpenCodeBrowser(repo, state.activeBranch, state.branches) },
                    onSelectTab = viewModel::selectTab
                )
                RepoTabId.COMMITS -> CommitsTabContent(
                    commits = state.commits,
                    isLoading = state.isLoadingCommits
                )
                RepoTabId.ISSUES -> IssuesTabContent(
                    state = state,
                    onFilterChange = viewModel::setIssueFilter,
                    onOpenCreate = { showCreateIssueDialog = true },
                    onSelectIssue = viewModel::openIssueDetail
                )
                RepoTabId.PULL_REQUESTS -> PullRequestsTabContent(
                    state = state,
                    onFilterChange = viewModel::setPrFilter,
                    onSelectPr = viewModel::openPrDetail
                )
                RepoTabId.ACTIONS -> ActionsTabContent(
                    state = state,
                    onRefresh = viewModel::loadActions,
                    onDispatchWorkflow = viewModel::dispatchWorkflow,
                    onSelectRun = viewModel::openRunDetail
                )
                RepoTabId.RELEASES -> ReleasesTabContent(
                    state = state,
                    onOpenCreate = { showCreateReleaseDialog = true },
                    onEditRelease = { editingRelease = it }
                )
            }
        }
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
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("详细说明") }, minLines = 3, modifier = Modifier.fillMaxWidth())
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

    state.selectedIssue?.let { issue ->
        IssueDetailSheet(
            issue = issue,
            comments = state.issueComments,
            onToggleState = { viewModel.toggleIssueState(issue) },
            onAddComment = viewModel::addIssueComment,
            onDismiss = viewModel::dismissIssueDetail
        )
    }

    state.selectedPr?.let { pr ->
        PullRequestDetailSheet(
            pr = pr,
            comments = state.prComments,
            onMerge = { viewModel.mergePr(pr) },
            onDismiss = viewModel::dismissPrDetail
        )
    }

    state.selectedRun?.let { run ->
        WorkflowRunDetailSheet(
            run = run,
            jobs = state.selectedRunJobs,
            isLoading = state.isLoadingJobs,
            onRerun = { viewModel.rerunWorkflow(run.id) },
            onCancel = { viewModel.cancelWorkflow(run.id) },
            onDismiss = viewModel::dismissRunDetail
        )
    }
}

@Composable
private fun OverviewTabContent(
    repo: GitHubRepo,
    uiConfig: UiCustomizationConfig,
    readmeText: String?,
    isLoading: Boolean,
    onOpenCode: () -> Unit,
    onSelectTab: (RepoTabId) -> Unit
) {
    val visibleItems = remember(uiConfig.overviewItemOrder, uiConfig.hiddenOverviewItems) {
        uiConfig.overviewItemOrder.filter { !uiConfig.hiddenOverviewItems.contains(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!repo.description.isNullOrBlank()) {
            Text(text = repo.description, style = MaterialTheme.typography.bodyMedium)
        }

        if (visibleItems.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    visibleItems.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(thickness = 0.5.dp)
                        OverviewMenuRow(
                            icon = item.icon(),
                            title = item.title,
                            subtitle = item.subtitle,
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

        if (uiConfig.showReadmeInOverview) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("README.md", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else if (readmeText.isNullOrBlank()) {
                        Text("该仓库暂无 README 文件", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        MarkdownText(markdown = readmeText, modifier = Modifier.fillMaxWidth())
                    }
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
    commits: List<com.gitdrop.app.domain.model.RepoCommitSummary>,
    isLoading: Boolean
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(commits, key = { it.sha }) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(c.message.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${c.sha.take(7)} • ${c.authorName}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun IssuesTabContent(
    state: RepoDetailUiState,
    onFilterChange: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onSelectIssue: (RepoIssue) -> Unit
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
                FilterChip(selected = state.issueFilterState == "open", onClick = { onFilterChange("open") }, label = { Text("Open") })
                FilterChip(selected = state.issueFilterState == "closed", onClick = { onFilterChange("closed") }, label = { Text("Closed") })
            }
            OutlinedButton(onClick = onOpenCreate) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("新建")
            }
        }
        if (state.isLoadingIssues) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.issues.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无 Issues") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.issues, key = { it.id }) { issue ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onSelectIssue(issue) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("#${issue.number} ${issue.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${issue.authorLogin} • ${issue.commentsCount} 条评论", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    onSelectPr: (RepoPullRequest) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = state.prFilterState == "open", onClick = { onFilterChange("open") }, label = { Text("Open") })
            FilterChip(selected = state.prFilterState == "closed", onClick = { onFilterChange("closed") }, label = { Text("Closed") })
        }
        if (state.isLoadingPrs) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.pullRequests.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无 Pull Requests") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pullRequests, key = { it.id }) { pr ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onSelectPr(pr) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("#${pr.number} ${pr.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${pr.headBranch} → ${pr.baseBranch} • ${pr.authorLogin}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    onDispatchWorkflow: (com.gitdrop.app.domain.model.RepoWorkflow) -> Unit,
    onSelectRun: (RepoWorkflowRun) -> Unit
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
                Card(modifier = Modifier.fillMaxWidth().clickable { onSelectRun(run) }) {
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
    onOpenCreate: () -> Unit,
    onEditRelease: (RepoRelease) -> Unit
) {
    val context = LocalContext.current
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
                Text("新建 Release")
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    AssistChip(onClick = {}, label = { Text(rel.tagName) })
                                }
                                IconButton(onClick = { onEditRelease(rel) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑 Release", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (rel.body.isNotBlank()) {
                                MarkdownText(markdown = rel.body, modifier = Modifier.fillMaxWidth())
                            }
                            rel.assets.forEach { asset ->
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(asset.downloadUrl)))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${asset.name} (${formatBytes(asset.sizeBytes)})", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("更新说明 (支持 Markdown)") },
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
    comments: List<com.gitdrop.app.domain.model.RepoComment>,
    onToggleState: () -> Unit,
    onAddComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("#${issue.number} ${issue.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("状态: ${issue.state} • 作者: ${issue.authorLogin}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (issue.body.isNotBlank()) MarkdownText(markdown = issue.body, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = onToggleState) {
                Text(if (issue.state == "open") "关闭 Issue" else "重新打开 Issue")
            }
            HorizontalDivider()
            Text("评论 (${comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            comments.forEach { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(c.authorLogin, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(c.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullRequestDetailSheet(
    pr: RepoPullRequest,
    comments: List<com.gitdrop.app.domain.model.RepoComment>,
    onMerge: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("#${pr.number} ${pr.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${pr.headBranch} → ${pr.baseBranch} • +${pr.additions} / -${pr.deletions} (${pr.changedFiles} 文件)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (pr.body.isNotBlank()) MarkdownText(markdown = pr.body, modifier = Modifier.fillMaxWidth())
            if (pr.state == "open" && !pr.isMerged) {
                Button(onClick = onMerge, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("合并 Pull Request")
                }
            }
            if (comments.isNotEmpty()) {
                HorizontalDivider()
                comments.forEach { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(c.authorLogin, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(c.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowRunDetailSheet(
    run: RepoWorkflowRun,
    jobs: List<com.gitdrop.app.domain.model.RepoWorkflowJob>,
    isLoading: Boolean,
    onRerun: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
            HorizontalDivider()
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                jobs.forEach { job ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RunStatusIcon(job.status, job.conclusion)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(job.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            job.steps.forEach { step ->
                                Text(
                                    text = "  ${step.number}. ${step.name} (${step.conclusion ?: step.status})",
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
