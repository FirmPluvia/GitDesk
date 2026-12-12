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
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.MergeType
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
import starx.app.gitdesk.data.remote.ReadmeAiMode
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
import starx.app.gitdesk.ui.components.RepoInAppTarget
import starx.app.gitdesk.ui.components.parseRepoInAppTarget
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.screen.explore.UserProfileSheet
import starx.app.gitdesk.ui.screen.explore.UserProfileViewModel
import starx.app.gitdesk.ui.screen.settings.CustomizationSheet


@Composable
internal fun OverviewTabContent(
    repo: GitHubRepo,
    activeBranch: String,
    uiConfig: UiCustomizationConfig,
    readmeText: String?,
    isLoading: Boolean,
    onOpenCode: () -> Unit,
    onOpenCodePath: (branch: String, path: String, openAsFile: Boolean) -> Unit = { _, _, _ -> },
    onSelectTab: (RepoTabId) -> Unit,
    onOpenCommunity: (Int) -> Unit,
    isDownloadingSourceZip: Boolean,
    onDownloadSourceZip: () -> Unit,
    onOpenDiscussions: () -> Unit,
    onAiReadme: (ReadmeAiMode) -> Unit = {},
    onOpenAskRepo: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onLinkClick: ((String) -> Boolean)? = null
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

    val listState = rememberLazyListState()
    val scrollScope = rememberCoroutineScope()
    val readmePrefixItems = remember(repo.description, visibleItems.size) {
        (if (!repo.description.isNullOrBlank()) 1 else 0) +
            1 + // ov_chips
            (if (visibleItems.isNotEmpty()) 1 else 0) +
            1 // ov_readme_header
    }

    val floatingBottomPadding = LocalFloatingBottomBarPadding.current
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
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
                AssistChip(
                    onClick = onOpenAskRepo,
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(LocalStrings.current["repo.ask_ai"]) }
                )
                AssistChip(
                    onClick = onOpenInsights,
                    leadingIcon = { Icon(Icons.Default.Insights, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(LocalStrings.current["overview.insights"]) }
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isLoading && !isParsingReadme && !readmeText.isNullOrBlank()) {
                            TextButton(
                                onClick = { onAiReadme(ReadmeAiMode.SUMMARIZE) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(LocalStrings.current["overview.ai_summary"], style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = { onAiReadme(ReadmeAiMode.TRANSLATE_ZH) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(LocalStrings.current["overview.ai_translate"], style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (isLoading || isParsingReadme) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
            if (!isLoading && !isParsingReadme) {
                if (readmeText.isNullOrBlank()) {
                    item(key = "ov_readme_empty") {
                        Text(
                            LocalStrings.current["overview.no_readme"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    markdownReadmeItems(
                        blocks = parsedReadmeBlocks,
                        rawBaseUrl = rawBaseUrl,
                        repoWebBaseUrl = repoWebBaseUrl,
                        onAnchorClick = { slug ->
                            val targetIdx = parsedReadmeBlocks.indexOfFirst {
                                it is MdBlock.Heading && it.anchorSlug == slug
                            }.takeIf { it >= 0 } ?: parsedReadmeBlocks.indexOfFirst {
                                it is MdBlock.Heading && it.anchorSlug.contains(slug)
                            }
                            if (targetIdx >= 0) {
                                scrollScope.launch {
                                    listState.animateScrollToItem(readmePrefixItems + targetIdx)
                                }
                            }
                        },
                        onLinkClick = { url ->
                            if (onLinkClick != null) {
                                onLinkClick(url)
                            } else {
                                when (val target = parseRepoInAppTarget(url, repo.ownerLogin, repo.name, activeBranch)) {
                                    is RepoInAppTarget.Tab -> {
                                        onSelectTab(target.tab)
                                        true
                                    }
                                    RepoInAppTarget.Discussions -> {
                                        onOpenDiscussions()
                                        true
                                    }
                                    is RepoInAppTarget.CodePath -> {
                                        onOpenCodePath(target.branch, target.path, target.isFile)
                                        true
                                    }
                                    else -> false
                                }
                            }
                        }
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
    OverviewItemId.PULL_REQUESTS -> Icons.AutoMirrored.Filled.MergeType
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
internal fun CompactRepoActionChip(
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
