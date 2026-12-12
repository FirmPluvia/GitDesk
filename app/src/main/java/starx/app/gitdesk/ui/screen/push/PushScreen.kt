package starx.app.gitdesk.ui.screen.push

import java.io.File
import starx.app.gitdesk.domain.model.DiffFileItem
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.heightIn
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.AlertDialog
import starx.app.gitdesk.data.local.PushPreset
import starx.app.gitdesk.domain.model.DiffChangeType
import starx.app.gitdesk.domain.model.PickerMode
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.ui.components.rememberPredictiveBackModifier
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.screen.repos.CreateRepositoryDialog
import starx.app.gitdesk.ui.screen.tasks.TasksContent
import starx.app.gitdesk.ui.screen.tasks.TasksViewModel
import androidx.compose.runtime.mutableIntStateOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PushScreen(
    incomingFileUri: Uri? = null,
    onIncomingFileConsumed: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    isLoggedIn: Boolean = true,
    onLoginClick: () -> Unit = {},
    viewModel: PushViewModel = hiltViewModel(),
    tasksViewModel: TasksViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    var showSavePresetDialog by remember { mutableStateOf(false) }
    val strings = LocalStrings.current
    var pushSectionTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(incomingFileUri) {
        if (incomingFileUri != null) {
            viewModel.onSafArchiveSelected(incomingFileUri)
            onIncomingFileConsumed()
        }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.onSafTreeSelected(uri)
    }

    val safArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onSafArchiveSelected(uri)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.startAtomicPush(onStarted = { pushSectionTab = 1; onNavigateToTasks() })
    }

    val pushBackModifier = rememberPredictiveBackModifier(
        canGoBack = pushSectionTab == 1 || state.wizardStep == PushWizardStep.TARGET_AND_DIFF,
        onBack = {
            if (pushSectionTab == 1) {
                pushSectionTab = 0
            } else {
                viewModel.backToPreview()
            }
        }
    )

    Column(modifier = Modifier.fillMaxSize().then(pushBackModifier)) {
        TopAppBar(
            title = {
                Text(
                    text = when { pushSectionTab == 1 -> strings["push.tasks_title"]; state.wizardStep == PushWizardStep.SOURCE_AND_PREVIEW -> strings["push.title"]; else -> strings["push.target_title"] },
                    fontWeight = FontWeight.SemiBold
                )
            },
            navigationIcon = {
                if (state.wizardStep == PushWizardStep.TARGET_AND_DIFF) {
                    IconButton(onClick = viewModel::backToPreview) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = _i18n.t("返回上一步"))
                    }
                }
            },
            actions = {
                if (state.workspace != null) {
                    IconButton(onClick = viewModel::clearWorkspace) {
                        Icon(Icons.Default.Clear, contentDescription = _i18n.t("清空重选"))
                    }
                }
            }
        )

        if (!isLoggedIn) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = _i18n.t("访客模式：推送代码需先登录 GitHub 账号", "Guest mode: sign in to GitHub to push files"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onLoginClick) {
                        Text(_i18n.t("去登录", "Sign In"))
                    }
                }
            }
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            SegmentedButton(
                selected = pushSectionTab == 0,
                onClick = { pushSectionTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text(strings["push.title"])
            }
            SegmentedButton(
                selected = pushSectionTab == 1,
                onClick = { pushSectionTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text(strings["push.tasks_title"])
            }
        }

        if (state.isPreparing || state.isAnalyzingDiff) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        if (pushSectionTab == 1) {
            TasksContent(viewModel = tasksViewModel)
        } else
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (state.wizardStep == PushWizardStep.SOURCE_AND_PREVIEW) {
                if (state.workspace == null) {
                    Text(strings["push.picker_mode"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PickerMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.pickerMode == mode,
                                onClick = { viewModel.setPickerMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, PickerMode.entries.size)
                            ) {
                                Text(_i18n.t(mode.label), maxLines = 1)
                            }
                        }
                    }

                    if (state.pickerMode == PickerMode.SAF) {
                        Button(
                            onClick = { safFolderLauncher.launch(null) },
                            enabled = !state.isPreparing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings["push.choose_folder"])
                        }
                        OutlinedButton(
                            onClick = { safArchiveLauncher.launch(arrayOf("*/*")) },
                            enabled = !state.isPreparing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings["push.choose_archive"])
                        }
                    } else {
                        Button(
                            onClick = viewModel::openBuiltInBrowser,
                            enabled = !state.isPreparing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings["push.open_builtin_browser"])
                        }
                    }

                    if (presets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(_i18n.t("常用推送方案收藏"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        presets.forEach { preset ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.applyPreset(preset) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${preset.repoFullName} (${preset.baseBranch}) • ${preset.localDisplayName.ifBlank { "未绑定目录" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("删除方案"), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                } else {
                    FileTreePreviewSection(
                        workspace = state.workspace!!,
                        onToggleStripRoot = viewModel::updateStripRoot,
                        onToggleGitignore = viewModel::updateApplyGitignore,
                        onToggleDefaultExcludes = viewModel::updateDefaultExcludes,
                        onCustomExcludesChange = viewModel::updateCustomExcludes
                    )

                    Button(
                        onClick = viewModel::proceedToTargetSelection,
                        enabled = state.workspace!!.includedFiles.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings["push.next_step"])
                    }
                }
            } else {
                TargetAndDiffSection(
                    state = state,
                    onSelectRepo = viewModel::selectRepo,
                    onOpenCreateRepo = viewModel::openCreateRepoDialog,
                    onSelectBaseBranch = viewModel::selectBaseBranch,
                    onToggleNewBranch = viewModel::setCreateNewBranch,
                    onNewBranchChange = viewModel::updateNewBranchName,
                    onSelectStrategy = viewModel::selectStrategy,
                    onSubdirChange = viewModel::updateSubdirectoryPrefix,
                    onCommitMsgChange = viewModel::updateCommitMessage,
                    onGenerateAiCommitMsg = viewModel::generateAiCommitMessage,
                    onAnalyzeDiff = viewModel::analyzeDiff,
                    onSavePreset = { showSavePresetDialog = true },
                    onStartPush = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.startAtomicPush(onStarted = { pushSectionTab = 1; onNavigateToTasks() })
                        }
                    }
                )
            }
        }
    }

    if (state.showBrowserSheet) {
        BuiltInFileBrowserSheet(
            currentPath = state.browserPath,
            entries = state.browserEntries,
            selectedPaths = state.selectedBrowserPaths,
            showHidden = state.showHiddenFiles,
            sortOrder = state.sortOrder,
            searchQuery = state.browserSearchQuery,
            isLoading = state.isLoadingBrowser,
            errorMessage = state.browserError,
            internalStoragePath = viewModel.internalStoragePath,
            downloadPath = viewModel.downloadPath,
            onNavigate = viewModel::loadBrowserDirectory,
            onToggleSelect = viewModel::toggleBrowserSelection,
            onToggleHidden = viewModel::toggleShowHidden,
            onSortChange = viewModel::updateSortOrder,
            onSearchChange = viewModel::updateBrowserSearch,
            onConfirmSelection = viewModel::confirmBuiltInSelection,
            onDismiss = viewModel::closeBuiltInBrowser
        )
    }

    if (state.showCreateRepoDialog) {
        CreateRepositoryDialog(
            isLoading = state.isCreatingRepo,
            errorMessage = state.createRepoError,
            onDismiss = viewModel::dismissCreateRepoDialog,
            onCreate = viewModel::createRepoAndSelect
        )
    }

    if (showSavePresetDialog) {
        var presetName by remember(state.selectedRepo?.id) {
            mutableStateOf(state.selectedRepo?.name ?: _i18n.t("常用方案"))
        }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(_i18n.t("收藏推送方案")) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text(_i18n.t("方案名称")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSavePresetDialog = false
                        viewModel.saveCurrentAsPreset(presetName)
                    },
                    enabled = presetName.isNotBlank()
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }
}

@Composable
private fun TargetAndDiffSection(
    state: PushUiState,
    onSelectRepo: (starx.app.gitdesk.domain.model.GitHubRepo) -> Unit,
    onOpenCreateRepo: () -> Unit,
    onSelectBaseBranch: (String) -> Unit,
    onToggleNewBranch: (Boolean) -> Unit,
    onNewBranchChange: (String) -> Unit,
    onSelectStrategy: (SyncStrategy) -> Unit,
    onSubdirChange: (String) -> Unit,
    onCommitMsgChange: (String) -> Unit,
    onGenerateAiCommitMsg: () -> Unit,
    onAnalyzeDiff: () -> Unit,
    onSavePreset: () -> Unit,
    onStartPush: () -> Unit
) {
    val _i18n = LocalStrings.current
    var repoMenuExpanded by remember { mutableStateOf(false) }
    var branchMenuExpanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(_i18n.t("目标仓库与分支"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onOpenCreateRepo) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(_i18n.t("新建仓库"))
                }
            }

            if (state.isLoadingRepos) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Box {
                    OutlinedButton(
                        onClick = { repoMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.selectedRepo?.fullName ?: _i18n.t("选择目标仓库"),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = repoMenuExpanded,
                        onDismissRequest = { repoMenuExpanded = false }
                    ) {
                        state.repos.forEach { repo ->
                            DropdownMenuItem(
                                text = { Text(repo.fullName) },
                                onClick = {
                                    repoMenuExpanded = false
                                    onSelectRepo(repo)
                                }
                            )
                        }
                    }
                }
            }

            Box {
                OutlinedButton(
                    onClick = { branchMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = _i18n.t("基准分支: ${state.baseBranch}", "Base branch: ${state.baseBranch}"),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(
                    expanded = branchMenuExpanded,
                    onDismissRequest = { branchMenuExpanded = false }
                ) {
                    val branchList = if (state.branches.isEmpty()) listOf(state.baseBranch) else state.branches.map { it.name }
                    branchList.forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b) },
                            onClick = {
                                branchMenuExpanded = false
                                onSelectBaseBranch(b)
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(_i18n.t("基于当前分支新建分支推送"), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.createNewBranch, onCheckedChange = onToggleNewBranch)
            }

            if (state.createNewBranch) {
                OutlinedTextField(
                    value = state.newBranchName,
                    onValueChange = onNewBranchChange,
                    label = { Text(_i18n.t("新分支名称")) },
                    placeholder = { Text(_i18n.t("例如: feat/sync-update")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(_i18n.t("同步策略"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            SyncStrategy.entries.forEach { strategy ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectStrategy(strategy) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = state.strategy == strategy,
                        onClick = { onSelectStrategy(strategy) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t(strategy.label), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(_i18n.t(strategy.description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (state.strategy == SyncStrategy.SUBDIRECTORY) {
                OutlinedTextField(
                    value = state.subdirectoryPrefix,
                    onValueChange = onSubdirChange,
                    label = { Text(_i18n.t("远程子目录路径")) },
                    placeholder = { Text(_i18n.t("例如: packages/app")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = state.commitMessage,
                onValueChange = onCommitMsgChange,
                label = { Text("Commit Message") },
                singleLine = false,
                maxLines = 3,
                trailingIcon = {
                    IconButton(
                        onClick = onGenerateAiCommitMsg,
                        enabled = !state.isGeneratingCommitMsg
                    ) {
                        if (state.isGeneratingCommitMsg) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = _i18n.t("AI 生成提交信息"), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    OutlinedButton(
        onClick = onAnalyzeDiff,
        enabled = state.selectedRepo != null && !state.isAnalyzingDiff,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (state.isAnalyzingDiff) _i18n.t("正在计算 SHA-1 并比对远程目录…") else _i18n.t("分析变更并预览 Diff"))
    }

    state.diffSummary?.let { diff ->
        var showChangedDetails by remember(diff) { mutableStateOf(true) }
        var previewItem by remember(diff) { mutableStateOf<DiffFileItem?>(null) }
        val changedItems = remember(diff) {
            diff.items.filter { it.changeType != DiffChangeType.UNCHANGED }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(_i18n.t("变更预览 (Diff Summary)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (changedItems.isNotEmpty()) {
                        TextButton(onClick = { showChangedDetails = !showChangedDetails }) {
                            Text(if (showChangedDetails) _i18n.t("收起明细") else _i18n.t("展开明细 (${changedItems.size})", "Show details (${changedItems.size})"))
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(_i18n.t("新增: ${diff.addedCount}", "Added: ${diff.addedCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(_i18n.t("修改: ${diff.modifiedCount}", "Modified: ${diff.modifiedCount}"), style = MaterialTheme.typography.bodySmall)
                    Text(_i18n.t("删除: ${diff.deletedCount}", "Deleted: ${diff.deletedCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Text(_i18n.t("未变: ${diff.unchangedCount}", "Unchanged: ${diff.unchangedCount}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = _i18n.t("需上传 ${diff.uploadItems.size} 个 Blob（共 ${formatBytes(diff.totalUploadBytes)}）", "${diff.uploadItems.size} blob(s) to upload (${formatBytes(diff.totalUploadBytes)})"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showChangedDetails && changedItems.isNotEmpty()) {
                    changedItems.take(80).forEach { item ->
                        val (prefix, color) = when (item.changeType) {
                            DiffChangeType.ADD -> "+" to MaterialTheme.colorScheme.primary
                            DiffChangeType.MODIFY -> "~" to MaterialTheme.colorScheme.tertiary
                            DiffChangeType.DELETE -> "-" to MaterialTheme.colorScheme.error
                            DiffChangeType.UNCHANGED -> "=" to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val canPreview = item.localAbsolutePath != null && item.changeType != DiffChangeType.DELETE
                        Text(
                            text = "$prefix ${item.remotePath}${if (canPreview) _i18n.t("  [预览]", "  [Preview]") else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (canPreview) Modifier.clickable { previewItem = item } else Modifier)
                                .padding(vertical = 2.dp)
                        )
                    }
                    if (changedItems.size > 80) {
                        Text(
                            text = _i18n.t("…其余 ${changedItems.size - 80} 个变更文件已折叠", "… ${changedItems.size - 80} more changed files collapsed"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        previewItem?.let { item ->
            val previewText = remember(item.localAbsolutePath) {
                runCatching {
                    val file = File(item.localAbsolutePath ?: return@runCatching "")
                    if (!file.exists()) return@runCatching _i18n.t("文件不存在", "File not found")
                    if (file.length() > 512 * 1024L) {
                        return@runCatching _i18n.t("文件超过 512KB，跳过全文预览", "File exceeds 512KB; preview skipped")
                    }
                    val bytes = file.inputStream().use { inp ->
                        val buf = ByteArray(12_000)
                        val n = inp.read(buf)
                        if (n <= 0) ByteArray(0) else buf.copyOf(n)
                    }
                    if (bytes.any { it == 0.toByte() }) {
                        _i18n.t("检测到二进制文件，暂不支持文本预览", "Binary file detected; text preview unavailable")
                    } else {
                        String(bytes, Charsets.UTF_8)
                    }
                }.getOrElse { _i18n.t("读取预览失败", "Failed to load preview") }
            }
            AlertDialog(
                onDismissRequest = { previewItem = null },
                title = {
                    Text(
                        text = item.remotePath.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${item.changeType.name} • ${item.remotePath}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = previewText.ifBlank { _i18n.t("（空文件）", "(Empty file)") },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { previewItem = null }) {
                        Text(_i18n.t("关闭", "Close"))
                    }
                }
            )
        }
    }

    OutlinedButton(
        onClick = onSavePreset,
        enabled = state.selectedRepo != null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(_i18n.t("收藏为常用推送方案"))
    }

    Button(
        onClick = onStartPush,
        enabled = state.selectedRepo != null && !state.isAnalyzingDiff,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(_i18n.t("开始原子 Commit 推送"))
    }
}
