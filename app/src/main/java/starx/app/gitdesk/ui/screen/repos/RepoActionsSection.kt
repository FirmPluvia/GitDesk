package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.SolidColor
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
import starx.app.gitdesk.ui.components.MdBlock
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.screen.explore.UserProfileSheet
import starx.app.gitdesk.ui.screen.explore.UserProfileViewModel
import starx.app.gitdesk.ui.screen.settings.CustomizationSheet


internal fun isLogErrorLine(line: String): Boolean {
    val l = line.lowercase()
    return l.contains("error:") || l.contains("##[error]") || l.contains("exception") ||
        l.contains("failed") || l.contains("fatal:") || l.contains("e: ")
}

internal fun isLogWarningLine(line: String): Boolean {
    val l = line.lowercase()
    return l.contains("warning:") || l.contains("##[warning]") || l.contains("w: ") || l.contains("deprecated")
}


private enum class ActionRunFilter {
    ALL, IN_PROGRESS, SUCCESS, FAILED
}

@Composable
internal fun ActionsTabContent(
    state: RepoDetailUiState,
    onRefresh: () -> Unit,
    onDispatchWorkflow: (starx.app.gitdesk.domain.model.RepoWorkflow) -> Unit,
    onSelectRun: (RepoWorkflowRun) -> Unit,
    onOpenSecrets: () -> Unit,
    onLoadMore: () -> Unit = {}
) {
    val strings = LocalStrings.current
    var selectedFilter by remember(state.repo?.fullName) { mutableStateOf(ActionRunFilter.ALL) }
    var runSearchQuery by remember(state.repo?.fullName) { mutableStateOf("") }
    var showAllWorkflowsSheet by remember { mutableStateOf(false) }
    val filteredRuns = remember(state.workflowRuns, selectedFilter, runSearchQuery) {
        val statusFiltered = when (selectedFilter) {
            ActionRunFilter.ALL -> state.workflowRuns
            ActionRunFilter.IN_PROGRESS -> state.workflowRuns.filter { it.status != "completed" }
            ActionRunFilter.SUCCESS -> state.workflowRuns.filter { it.status == "completed" && it.conclusion == "success" }
            ActionRunFilter.FAILED -> state.workflowRuns.filter { it.status == "completed" && it.conclusion != "success" }
        }
        val q = runSearchQuery.trim()
        if (q.isEmpty()) statusFiltered
        else statusFiltered.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.branch.contains(q, ignoreCase = true) ||
                it.actorLogin.contains(q, ignoreCase = true)
        }
    }
    if (state.isLoadingActions) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val floatingBottomPadding = LocalFloatingBottomBarPadding.current
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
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
            val previewWorkflows = state.workflows.take(3)
            item(key = "actions_wf_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${strings["actions.workflows"]} (${state.workflows.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (state.workflows.size > 3) {
                            TextButton(
                                onClick = { showAllWorkflowsSheet = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("${strings["actions.view_all"]} (${state.workflows.size})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = strings["common.refresh"], modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            items(previewWorkflows, key = { it.id }) { wf ->
                WorkflowSummaryCard(wf = wf, onDispatch = { onDispatchWorkflow(wf) })
            }
            if (state.workflows.size > 3) {
                item(key = "actions_wf_view_all") {
                    OutlinedButton(
                        onClick = { showAllWorkflowsSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings["actions.view_all_workflows"]} (${state.workflows.size})")
                    }
                }
            }
        }

        item(key = "actions_runs_header") {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${strings["actions.recent_runs"]} (${filteredRuns.size}/${state.workflowRuns.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (state.workflows.isEmpty()) {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = strings["common.refresh"], modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (state.workflowRuns.isNotEmpty()) {
            item(key = "actions_runs_search") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (runSearchQuery.isEmpty()) {
                                Text(
                                    text = strings["actions.search_runs"],
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = runSearchQuery,
                                onValueChange = { runSearchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (runSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { runSearchQuery = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings["common.clear"],
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "actions_runs_filter") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allCount = state.workflowRuns.size
                val inProgressCount = state.workflowRuns.count { it.status != "completed" }
                val successCount = state.workflowRuns.count { it.status == "completed" && it.conclusion == "success" }
                val failedCount = state.workflowRuns.count { it.status == "completed" && it.conclusion != "success" }
                listOf(
                    ActionRunFilter.ALL to "${strings["actions.filter_all"]} $allCount",
                    ActionRunFilter.IN_PROGRESS to "${strings["actions.filter_running"]} $inProgressCount",
                    ActionRunFilter.SUCCESS to "${strings["actions.filter_success"]} $successCount",
                    ActionRunFilter.FAILED to "${strings["actions.filter_failed"]} $failedCount"
                ).forEach { (filter, label) ->
                    val selected = selectedFilter == filter
                    Surface(
                        onClick = { selectedFilter = filter },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (state.workflowRuns.isEmpty()) {
            item { Text(strings["actions.no_runs"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else if (filteredRuns.isEmpty()) {
            item(key = "actions_filtered_empty") {
                Text(strings["actions.no_matching_runs"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.hasMoreActions) {
                item(key = "actions_load_more_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMoreActions
                        ) {
                            if (state.isLoadingMoreActions) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings["common.loading"])
                            } else {
                                Text(strings["actions.load_more_runs"])
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredRuns, key = { it.id }) { run ->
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
            if (state.hasMoreActions) {
                item(key = "actions_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMoreActions
                        ) {
                            if (state.isLoadingMoreActions) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings["common.loading"])
                            } else {
                                Text(strings["actions.load_more_runs"])
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllWorkflowsSheet) {
        AllWorkflowsSheet(
            workflows = state.workflows,
            onRefresh = onRefresh,
            onDispatchWorkflow = onDispatchWorkflow,
            onDismiss = { showAllWorkflowsSheet = false }
        )
    }
}

@Composable
private fun WorkflowSummaryCard(
    wf: starx.app.gitdesk.domain.model.RepoWorkflow,
    onDispatch: () -> Unit
) {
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
            OutlinedButton(onClick = onDispatch) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(LocalStrings.current["actions.run"])
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllWorkflowsSheet(
    workflows: List<starx.app.gitdesk.domain.model.RepoWorkflow>,
    onRefresh: () -> Unit,
    onDispatchWorkflow: (starx.app.gitdesk.domain.model.RepoWorkflow) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(workflows, query) {
        val q = query.trim()
        if (q.isEmpty()) workflows
        else workflows.filter { it.name.contains(q, ignoreCase = true) || it.path.contains(q, ignoreCase = true) }
    }
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = "${LocalStrings.current["actions.all_workflows"]} (${workflows.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.close"])
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = LocalStrings.current["common.refresh"])
                    }
                }
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(LocalStrings.current["actions.search_workflows"]) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.clear"])
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { wf ->
                    WorkflowSummaryCard(wf = wf, onDispatch = { onDispatchWorkflow(wf) })
                }
            }
        }
    }
}

@Composable
internal fun RunStatusIcon(status: String, conclusion: String?) {
    val (icon, tint) = when {
        status != "completed" -> Icons.Default.Schedule to Color(0xFFD29922)
        conclusion == "success" -> Icons.Default.CheckCircle to Color(0xFF3FB950)
        conclusion == "cancelled" -> Icons.Default.Cancel to Color(0xFF8B949E)
        else -> Icons.Default.Error to Color(0xFFF85149)
    }
    Icon(icon, contentDescription = conclusion ?: status, tint = tint, modifier = Modifier.size(22.dp))
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkflowRunDetailSheet(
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
    val _i18n = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text("Workflow #${run.runNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.close"]) } }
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
            Text("#${run.runNumber} • ${LocalStrings.current["common.status"]}: ${run.conclusion ?: run.status} • ${LocalStrings.current["common.branch"]}: ${run.branch}", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (run.status == "completed") {
                    Button(onClick = onRerun, modifier = Modifier.weight(1f)) { Text(LocalStrings.current["actions.rerun"]) }
                } else {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(LocalStrings.current["actions.cancel_run"]) }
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
                Text("${LocalStrings.current["actions.artifacts"]} (${artifacts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                                    text = if (artifact.expired) "${formatBytes(artifact.sizeBytes)} • ${LocalStrings.current["actions.expired"]}" else "${formatBytes(artifact.sizeBytes)} • ZIP",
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
                                Text(if (downloadingArtifactId == artifact.id) LocalStrings.current["common.downloading"] else LocalStrings.current["common.download"])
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
                                    Text(LocalStrings.current["actions.full_log"], style = MaterialTheme.typography.labelMedium)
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
                                        Text(LocalStrings.current["actions.annotations"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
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
                                            Text(LocalStrings.current["actions.error_excerpt"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                            IconButton(
                                                onClick = { clipboard.setText(AnnotatedString(job.errorLogExcerpt)) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = _i18n.t("复制失败日志"), modifier = Modifier.size(16.dp))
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
internal fun WorkflowDispatchDialog(
    workflow: starx.app.gitdesk.domain.model.RepoWorkflow,
    defaultBranch: String,
    branches: List<RepoBranch>,
    inputs: List<WorkflowDispatchInput>,
    onConfirm: (ref: String, values: Map<String, String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedRef by remember(defaultBranch) { mutableStateOf(defaultBranch) }
    val values = remember(workflow.id, inputs) {
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply {
            inputs.forEach { inp ->
                put(inp.name, inp.defaultValue.ifBlank {
                    when (inp.type) {
                        "boolean" -> "false"
                        "choice" -> inp.options.firstOrNull().orEmpty()
                        else -> ""
                    }
                })
            }
        }
    }
    var branchMenuExpanded by remember { mutableStateOf(false) }
    val allValid = inputs.all { !it.required || !values[it.name].isNullOrBlank() } && selectedRef.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${LocalStrings.current["actions.dispatch_title"]} · ${workflow.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { branchMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${LocalStrings.current["common.branch"]}: $selectedRef", modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = branchMenuExpanded,
                        onDismissRequest = { branchMenuExpanded = false }
                    ) {
                        val branchNames = (listOf(defaultBranch) + branches.map { it.name }).distinct()
                        branchNames.forEach { br ->
                            DropdownMenuItem(
                                text = { Text(br) },
                                onClick = {
                                    selectedRef = br
                                    branchMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                inputs.forEach { inp ->
                    val labelText = inp.name + if (inp.required) " *" else ""
                    when (inp.type) {
                        "boolean" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(labelText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    if (inp.description.isNotBlank()) {
                                        Text(inp.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = values[inp.name].equals("true", ignoreCase = true),
                                    onCheckedChange = { values[inp.name] = it.toString() }
                                )
                            }
                        }
                        "choice" -> if (inp.options.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(labelText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                if (inp.description.isNotBlank()) {
                                    Text(inp.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    inp.options.forEach { opt ->
                                        FilterChip(
                                            selected = values[inp.name] == opt,
                                            onClick = { values[inp.name] = opt },
                                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = values[inp.name].orEmpty(),
                                onValueChange = { values[inp.name] = it },
                                label = { Text(labelText) },
                                supportingText = if (inp.description.isNotBlank()) {
                                    { Text(inp.description) }
                                } else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            OutlinedTextField(
                                value = values[inp.name].orEmpty(),
                                onValueChange = { values[inp.name] = it },
                                label = { Text(labelText) },
                                supportingText = if (inp.description.isNotBlank()) {
                                    { Text(inp.description) }
                                } else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedRef, values.toMap()) },
                enabled = allValid
            ) { Text(LocalStrings.current["actions.run"]) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalStrings.current["common.cancel"]) }
        }
    )
}
