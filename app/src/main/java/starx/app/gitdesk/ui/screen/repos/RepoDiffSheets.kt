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
internal fun CommitDetailSheet(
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
internal fun ChangedFileDiffCard(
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

