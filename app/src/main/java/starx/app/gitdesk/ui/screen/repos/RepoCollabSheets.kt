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


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IssuesTabContent(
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
internal fun PullRequestsTabContent(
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
internal fun IssueDetailSheet(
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
internal fun PullRequestDetailSheet(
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

            val mergeReadiness = remember(pr, checkRuns) {
                PrMergeReadinessEvaluator.evaluate(pr, checkRuns)
            }
            if (pr.state == "open" && !pr.isMerged) {
                val readinessBg = when (mergeReadiness.level) {
                    PrMergeReadinessLevel.READY -> Color(0x1F2EA043)
                    PrMergeReadinessLevel.WARNING -> Color(0x1FD97706)
                    PrMergeReadinessLevel.BLOCKED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    PrMergeReadinessLevel.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                }
                val readinessTitleColor = when (mergeReadiness.level) {
                    PrMergeReadinessLevel.READY -> Color(0xFF238636)
                    PrMergeReadinessLevel.WARNING -> Color(0xFFB45309)
                    PrMergeReadinessLevel.BLOCKED -> MaterialTheme.colorScheme.error
                    PrMergeReadinessLevel.NEUTRAL -> MaterialTheme.colorScheme.onSurface
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = readinessBg)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = _i18n.t(mergeReadiness.titleZh, mergeReadiness.titleEn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = readinessTitleColor
                        )
                        Text(
                            text = _i18n.t(mergeReadiness.detailZh, mergeReadiness.detailEn),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("merge" to "Merge", "squash" to "Squash", "rebase" to "Rebase").forEach { (key, label) ->
                        FilterChip(
                            selected = mergeMethod == key,
                            onClick = { mergeMethod = key },
                            enabled = key != "rebase" || pr.rebaseable != false,
                            label = { Text(label) }
                        )
                    }
                }
                Button(
                    onClick = { onMerge(mergeMethod) },
                    enabled = mergeReadiness.canAttemptMerge,
                    modifier = Modifier.fillMaxWidth()
                ) {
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


