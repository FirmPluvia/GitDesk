package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.components.RepoListSkeleton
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
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.material3.Checkbox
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
import starx.app.gitdesk.ui.components.MdBlock
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.screen.explore.UserProfileSheet
import starx.app.gitdesk.ui.screen.explore.UserProfileViewModel
import starx.app.gitdesk.ui.screen.settings.CustomizationSheet


@Composable
internal fun ReleasesTabContent(
    state: RepoDetailUiState,
    uiConfig: UiCustomizationConfig,
    onOpenCreate: () -> Unit,
    onOpenWizard: () -> Unit = {},
    onEditRelease: (RepoRelease) -> Unit,
    onDeleteRelease: (releaseId: Long, tagName: String, deleteTag: Boolean) -> Unit = { _, _, _ -> },
    onOpenTagCode: (String) -> Unit,
    onUploadAsset: (releaseId: Long, uri: Uri, fileName: String, mimeType: String) -> Unit,
    onDeleteAsset: (assetId: Long, assetName: String) -> Unit,
    onDownloadAsset: (starx.app.gitdesk.domain.model.RepoReleaseAsset, (java.io.File) -> Unit, (String) -> Unit) -> Unit,
    onReportError: (String) -> Unit,
    onLinkClick: (String) -> Boolean = { false },
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val context = LocalContext.current
    var pendingUploadReleaseId by remember { mutableStateOf<Long?>(null) }
    var deletingAsset by remember { mutableStateOf<starx.app.gitdesk.domain.model.RepoReleaseAsset?>(null) }
    var deletingRelease by remember { mutableStateOf<RepoRelease?>(null) }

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
            Text("${LocalStrings.current["releases.title"]} (${state.releases.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (state.isOwner) {
                    OutlinedButton(
                        onClick = onOpenWizard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(LocalStrings.current["releases.one_click"], style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onOpenCreate,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(LocalStrings.current["repo.new_release"], style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isLoadingReleases,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = LocalStrings.current["common.refresh"], modifier = Modifier.size(18.dp))
                }
            }
        }
        if (state.isLoadingReleases && state.releases.isEmpty()) {
            RepoListSkeleton(count = 5)
        } else if (state.releases.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(LocalStrings.current["releases.empty"]) }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(state.highlightedReleaseTag, state.releases.size) {
                val targetTag = state.highlightedReleaseTag
                if (!targetTag.isNullOrBlank()) {
                    val idx = state.releases.indexOfFirst { it.tagName.equals(targetTag, ignoreCase = true) }
                    if (idx >= 0) {
                        listState.animateScrollToItem(idx)
                    }
                }
            }
            val floatingBottomPadding = LocalFloatingBottomBarPadding.current
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.releases, key = { it.id }) { rel ->
                    val isHighlighted = !state.highlightedReleaseTag.isNullOrBlank() &&
                        rel.tagName.equals(state.highlightedReleaseTag, ignoreCase = true)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = if (isHighlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = rel.name.ifBlank { rel.tagName },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.isOwner) {
                                    IconButton(
                                        onClick = {
                                            pendingUploadReleaseId = rel.id
                                            assetPicker.launch(arrayOf("*/*"))
                                        },
                                        enabled = state.uploadingReleaseId == null,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        if (state.uploadingReleaseId == rel.id) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Upload, contentDescription = LocalStrings.current["releases.upload_asset"], modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onEditRelease(rel) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = LocalStrings.current["releases.edit"], modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { deletingRelease = rel },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = LocalStrings.current["releases.delete"],
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { if (rel.tagName.isNotBlank()) onOpenTagCode(rel.tagName) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Code,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = rel.tagName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (rel.isPrerelease) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "Pre-release",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (rel.createdAt.isNotBlank()) {
                                    Text(
                                        text = rel.createdAt.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (rel.body.isNotBlank()) {
                                val repo = state.repo
                                val refName = rel.tagName.ifBlank { state.activeBranch }
                                val rawBaseUrl = remember(repo?.ownerLogin, repo?.name, refName, uiConfig.enableDownloadProxy, uiConfig.downloadProxyBaseUrl) {
                                    repo?.let {
                                        DownloadProxyHelper.applyProxyIfEnabled(
                                            "https://raw.githubusercontent.com/${it.ownerLogin}/${it.name}/$refName/",
                                            uiConfig
                                        )
                                    }
                                }
                                val repoWebBaseUrl = remember(repo?.ownerLogin, repo?.name, refName) {
                                    repo?.let { "https://github.com/${it.ownerLogin}/${it.name}/blob/$refName/" }
                                }
                                MarkdownText(
                                    markdown = rel.body,
                                    modifier = Modifier.fillMaxWidth(),
                                    rawBaseUrl = rawBaseUrl,
                                    repoWebBaseUrl = repoWebBaseUrl,
                                    onLinkClick = onLinkClick
                                )
                            }
                            rel.assets.forEach { asset ->
                                val isApk = asset.name.endsWith(".apk", ignoreCase = true)
                                val isDownloading = state.downloadingAssetId == asset.id
                                val actionLabel = when {
                                    isDownloading -> LocalStrings.current["common.downloading"]
                                    !isApk -> LocalStrings.current["releases.download_asset"]
                                    uiConfig.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_AND_INSTALL -> LocalStrings.current["releases.install_apk"]
                                    uiConfig.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_ONLY -> LocalStrings.current["releases.download_apk"]
                                    else -> LocalStrings.current["releases.download_browser"]
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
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
                                                        onReportError(I18nCatalog.t("无法打开浏览器下载：$url", "Unable to open browser download: $url"))
                                                    }
                                                }
                                            )
                                        },
                                        enabled = state.downloadingAssetId == null,
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isDownloading) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = asset.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "$actionLabel · ${formatBytes(asset.sizeBytes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isDownloading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (state.isOwner) {
                                        IconButton(
                                            onClick = { deletingAsset = asset },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = LocalStrings.current["releases.delete_asset_title"],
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
                if (state.hasMoreReleases) {
                    item(key = "releases_load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMoreReleases
                            ) {
                                if (state.isLoadingMoreReleases) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(LocalStrings.current["common.loading"])
                                } else {
                                    Text(LocalStrings.current["releases.load_more"])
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
            title = { Text(LocalStrings.current["releases.delete_asset_title"]) },
            text = { Text("${LocalStrings.current["releases.delete_asset_confirm"]}: ${target.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAsset(target.id, target.name)
                        deletingAsset = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(LocalStrings.current["common.delete"]) }
            },
            dismissButton = {
                TextButton(onClick = { deletingAsset = null }) { Text(LocalStrings.current["common.cancel"]) }
            }
        )
    }

    if (deletingRelease != null) {
        val target = deletingRelease!!
        var alsoDeleteTag by remember(target.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { deletingRelease = null },
            title = { Text(LocalStrings.current["releases.delete_title"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${LocalStrings.current["releases.delete_confirm"]}: ${target.name.ifBlank { target.tagName }}?")
                    if (target.tagName.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { alsoDeleteTag = !alsoDeleteTag },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alsoDeleteTag,
                                onCheckedChange = { alsoDeleteTag = it }
                            )
                            Text(
                                text = "${LocalStrings.current["releases.also_delete_tag"]} (${target.tagName})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRelease(target.id, target.tagName, alsoDeleteTag)
                        deletingRelease = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(LocalStrings.current["common.delete"]) }
            },
            dismissButton = {
                TextButton(onClick = { deletingRelease = null }) { Text(LocalStrings.current["common.cancel"]) }
            }
        )
    }
}

@Composable
internal fun UpsertReleaseDialog(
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
        title = { Text(if (initialRelease == null) LocalStrings.current["repo.new_release"] else LocalStrings.current["releases.edit"]) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tagName,
                    onValueChange = { tagName = it },
                    label = { Text(LocalStrings.current["releases.tag_hint"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(LocalStrings.current["releases.title_hint"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MarkdownEditorField(
                    value = body,
                    onValueChange = { body = it },
                    label = LocalStrings.current["releases.body_hint"],
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(LocalStrings.current["releases.prerelease_label"])
                    Switch(checked = isPrerelease, onCheckedChange = { isPrerelease = it })
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(LocalStrings.current["releases.delete_this"])
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(tagName, title, body, isPrerelease) },
                enabled = tagName.isNotBlank()
            ) {
                Text(LocalStrings.current["common.save"])
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalStrings.current["common.cancel"]) }
        }
    )
}

