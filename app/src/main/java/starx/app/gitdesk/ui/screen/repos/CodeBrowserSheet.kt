package starx.app.gitdesk.ui.screen.repos

import androidx.compose.material3.Surface
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Link
import android.widget.Toast
import starx.app.gitdesk.ui.components.CompactSearchBar
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.data.local.DownloadedFileOpener
import starx.app.gitdesk.ui.components.DownloadCompletedCard
import starx.app.gitdesk.ui.components.AiResultSheet
import starx.app.gitdesk.ui.components.AiTaskViewModel
import starx.app.gitdesk.ui.components.MdBlock
import starx.app.gitdesk.ui.components.RepoInAppTarget
import starx.app.gitdesk.ui.components.markdownReadmeItems
import starx.app.gitdesk.ui.components.parseRepoInAppTarget
import starx.app.gitdesk.ui.components.rememberParsedMarkdown
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.screen.push.formatBytes
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeBrowserSheet(
    onDismiss: () -> Unit,
    viewModel: CodeBrowserViewModel = hiltViewModel(),
    aiTaskViewModel: AiTaskViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val aiTaskState by aiTaskViewModel.uiState.collectAsStateWithLifecycle()
    val codeSize = uiConfig.codeFontSizeSp.sp
    val codeLineHeight = (uiConfig.codeFontSizeSp + 7).sp
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val strings = LocalStrings.current

    var branchMenuExpanded by remember { mutableStateOf(false) }
    var fileMoreMenuExpanded by remember { mutableStateOf(false) }
    var isMarkdownPreview by remember(state.openFile?.path) { mutableStateOf(state.preferMarkdownPreview) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showOutlineDialog by remember { mutableStateOf(false) }
    var highlightedLine by remember(state.openFile?.path, state.initialLine) { mutableStateOf(state.initialLine) }
    val codeListState = rememberLazyListState()
    LaunchedEffect(state.openFile?.path, state.initialLine) {
        val targetLine = state.initialLine
        if (targetLine != null && targetLine > 0 && state.openFile != null) {
            highlightedLine = targetLine
            codeListState.animateScrollToItem((targetLine - 1).coerceAtLeast(0))
        }
    }
    val codeScope = rememberCoroutineScope()
    var showCommitDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUploadName by remember { mutableStateOf("") }

    val uploadFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = uri.lastPathSegment?.substringAfterLast('/') ?: "upload.bin"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx) ?: name
                }
            }
            pendingUploadName = name
            pendingUploadUri = uri
        }
    }
    var showDiffPreviewDialog by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 4.dp)
                    ) {
                        Text(
                            text = state.openFile?.name ?: "${state.owner}/${state.repoName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.openFile != null) state.openFile!!.path else _i18n.t("分支: ${state.branch}", "Branch: ${state.branch}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                state.openFile != null -> viewModel.closeOpenFile()
                                state.currentPath.isNotEmpty() -> {
                                    val parent = state.currentPath.substringBeforeLast('/', "")
                                    viewModel.loadDirectory(parent)
                                }
                                else -> onDismiss()
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (state.openFile != null || state.currentPath.isNotEmpty()) {
                                Icons.AutoMirrored.Filled.ArrowBack
                            } else {
                                Icons.Default.Close
                            },
                            contentDescription = _i18n.t("返回"),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                actions = {
                    val file = state.openFile
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        if (file == null) {
                            Box(modifier = Modifier.padding(end = 4.dp)) {
                                AssistChip(
                                    onClick = { branchMenuExpanded = true },
                                    modifier = Modifier.height(32.dp),
                                    label = {
                                        Text(
                                            text = state.branch,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 88.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                                DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                                    val list = if (state.branches.isEmpty()) listOf(state.branch) else state.branches.map { it.name }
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
                            IconButton(
                                onClick = { viewModel.toggleGlobalSearch(!state.isGlobalSearchOpen) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = _i18n.t("全局搜索文件"),
                                    tint = if (state.isGlobalSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = { uploadFilePicker.launch(arrayOf("*/*")) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Default.UploadFile,
                                    contentDescription = _i18n.t("上传本地文件"),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = { showNewFolderDialog = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Default.CreateNewFolder,
                                    contentDescription = LocalStrings.current["code.new_folder"],
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = { showNewFileDialog = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = _i18n.t("新建文件"),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            val isEditableText = !file.isBinaryOrTooLarge && !file.isImage
                            val isMarkdownFile = file.name.endsWith(".md", ignoreCase = true) ||
                                file.name.endsWith(".markdown", ignoreCase = true)
                            if (isEditableText) {
                                if (!state.isEditMode && isMarkdownFile) {
                                    IconButton(
                                        onClick = { isMarkdownPreview = !isMarkdownPreview },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isMarkdownPreview) Icons.Default.Code else Icons.AutoMirrored.Filled.Article,
                                            contentDescription = if (isMarkdownPreview) _i18n.t("查看源码") else _i18n.t("Markdown 渲染预览"),
                                            tint = if (isMarkdownPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                if (!state.isEditMode && !isMarkdownPreview) {
                                    IconButton(
                                        onClick = { showOutlineDialog = true },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Toc,
                                            contentDescription = _i18n.t("代码大纲", "Code Outline"),
                                            tint = if (showOutlineDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleInFileSearch(!state.isInFileSearchOpen) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = _i18n.t("文件内查找"),
                                            tint = if (state.isInFileSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleEditMode(!state.isEditMode) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                                        contentDescription = if (state.isEditMode) _i18n.t("切换只读预览") else _i18n.t("编辑代码"),
                                        tint = if (state.isEditMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (state.hasUnsavedChanges) {
                                    IconButton(
                                        onClick = { showCommitDialog = true },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Save,
                                            contentDescription = _i18n.t("提交更改"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { fileMoreMenuExpanded = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = _i18n.t("更多操作"),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = fileMoreMenuExpanded,
                                    onDismissRequest = { fileMoreMenuExpanded = false }
                                ) {
                                    if (isEditableText && !state.isEditMode && !isMarkdownPreview) {
                                        DropdownMenuItem(
                                            text = { Text(_i18n.t("AI 解释与审查此文件")) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            onClick = {
                                                fileMoreMenuExpanded = false
                                                val f = state.openFile
                                                if (f != null) {
                                                    aiTaskViewModel.explainCodeFile(f.path, state.editedContent.ifBlank { f.textContent.orEmpty() })
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(_i18n.t("代码大纲 / 函数跳转", "Code Outline")) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Toc, contentDescription = null) },
                                            onClick = {
                                                fileMoreMenuExpanded = false
                                                showOutlineDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(_i18n.t("跳转到行号")) },
                                            leadingIcon = { Icon(Icons.Default.FormatListNumbered, contentDescription = null) },
                                            onClick = {
                                                fileMoreMenuExpanded = false
                                                showGoToLineDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings["code.soft_wrap"]) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.WrapText,
                                                    contentDescription = null,
                                                    tint = if (uiConfig.codeSoftWrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            trailingIcon = if (uiConfig.codeSoftWrap) {
                                                {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                fileMoreMenuExpanded = false
                                                viewModel.toggleSoftWrap()
                                            }
                                        )
                                    }
                                    if (isEditableText) {
                                        DropdownMenuItem(
                                            text = { Text(strings["code.copy"]) },
                                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                fileMoreMenuExpanded = false
                                                clipboard.setText(AnnotatedString(if (state.isEditMode) state.editedContent else (file.textContent ?: "")))
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(strings["code.rename_move"]) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                                        onClick = {
                                            fileMoreMenuExpanded = false
                                            showRenameDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings["code.history"]) },
                                        leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                                        onClick = {
                                            fileMoreMenuExpanded = false
                                            viewModel.openFileHistory()
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text(strings["code.delete"], color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            fileMoreMenuExpanded = false
                                            showDeleteFileDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )

            if (state.isLoading || state.isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (state.statusMessage != null) {
                Text(
                    text = state.statusMessage!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            val openFile = state.openFile
            if (openFile == null) {
                if (state.isGlobalSearchOpen) {
                    CompactSearchBar(
                        value = state.globalSearchQuery,
                        onValueChange = viewModel::updateGlobalSearchQuery,
                        placeholder = _i18n.t("全局搜索仓库内任意文件路径…"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    if (state.isLoadingTree) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val matches = state.filteredGlobalFiles
                        if (matches.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("未找到匹配文件"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(matches, key = { it.path }) { item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.openFile(item) }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.path,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HorizontalDivider(thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                } else {
                // Breadcrumbs
                CodeBreadcrumbBar(
                    currentPath = state.currentPath,
                    onNavigate = viewModel::loadDirectory
                )
                HorizontalDivider()

                if (state.isLoading && state.entries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (state.entries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(_i18n.t("目录为空"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.entries, key = { it.path }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openFile(item) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.isDirectory) FontWeight.Medium else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.isDirectory) {
                                    Text(
                                        text = formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
                }
            } else {
                val isWideScreen = LocalConfiguration.current.screenWidthDp >= 720
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen && state.entries.isNotEmpty()) {
                        LazyColumn(
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier
                                .width(260.dp)
                                .fillMaxHeight()
                        ) {
                            items(state.entries, key = { "side_${it.path}" }) { item ->
                                val isCurrent = item.path == openFile.path
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                                        .clickable { viewModel.openFile(item) }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (item.isDirectory || isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isCurrent || item.isDirectory) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        VerticalDivider()
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Code Viewer / Editor
                if (openFile.isImage && !openFile.downloadUrl.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        var imgScale by remember(openFile.sha) { mutableFloatStateOf(1f) }
                        var imgOffset by remember(openFile.sha) { mutableStateOf(Offset.Zero) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .pointerInput(openFile.sha) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (imgScale * zoom).coerceIn(1f, 4f)
                                        imgScale = nextScale
                                        imgOffset = if (nextScale > 1f) imgOffset + pan else Offset.Zero
                                    }
                                }
                                .pointerInput(openFile.sha) {
                                    detectTapGestures(onDoubleTap = {
                                        if (imgScale > 1f) {
                                            imgScale = 1f
                                            imgOffset = Offset.Zero
                                        } else {
                                            imgScale = 2.5f
                                        }
                                    })
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val effectiveImageUrl = remember(openFile.downloadUrl, uiConfig) {
                                DownloadProxyHelper.applyProxyIfEnabled(openFile.downloadUrl, uiConfig)
                            }
                            AsyncImage(
                                model = effectiveImageUrl,
                                contentDescription = openFile.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = imgScale,
                                        scaleY = imgScale,
                                        translationX = imgOffset.x,
                                        translationY = imgOffset.y
                                    )
                            )
                        }
                        Text(
                            text = _i18n.t("支持双指缩放与双击放大/还原"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${openFile.name} • ${formatBytes(openFile.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.isDownloadingFile) {
                            state.downloadProgress?.let { p ->
                                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                            } ?: LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        state.completedDownload?.let { savedFile ->
                            DownloadCompletedCard(
                                file = savedFile,
                                onOpen = {
                                    val err = DownloadedFileOpener.openFile(context, savedFile)
                                    if (err != null) viewModel.reportError(err)
                                },
                                onDismiss = viewModel::dismissCompletedDownload
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = viewModel::downloadOpenFile,
                                enabled = !state.isDownloadingFile
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isDownloadingFile) _i18n.t("下载中…", "Downloading…") else _i18n.t("下载原图", "Download"))
                            }
                            OutlinedButton(
                                onClick = {
                                    val effectiveUrl = DownloadProxyHelper.applyProxyIfEnabled(openFile.downloadUrl, uiConfig)
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effectiveUrl)))
                                    }
                                }
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("浏览器查看", "Open in browser"))
                            }
                        }
                    }
                } else if (openFile.isBinaryOrTooLarge) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        Text(
                            text = _i18n.t("该文件为二进制文件或超过 512 KB，暂不支持在线文本预览与编辑。"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${openFile.name} • ${formatBytes(openFile.sizeBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.isDownloadingFile) {
                            state.downloadProgress?.let { p ->
                                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                            } ?: LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        state.completedDownload?.let { savedFile ->
                            DownloadCompletedCard(
                                file = savedFile,
                                onOpen = {
                                    val err = DownloadedFileOpener.openFile(context, savedFile)
                                    if (err != null) viewModel.reportError(err)
                                },
                                onDismiss = viewModel::dismissCompletedDownload
                            )
                        }
                        if (!openFile.downloadUrl.isNullOrBlank()) {
                            Button(
                                onClick = viewModel::downloadOpenFile,
                                enabled = !state.isDownloadingFile
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isDownloadingFile) _i18n.t("正在下载…", "Downloading…") else _i18n.t("下载到本地", "Download file"))
                            }
                        }
                    }
                } else if (state.isEditMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = viewModel::undo, enabled = state.canUndo, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = _i18n.t("撤销"), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = viewModel::redo, enabled = state.canRedo, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = _i18n.t("重做"), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = viewModel::appendIndent, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardTab, contentDescription = _i18n.t("插入缩进"), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { showDiffPreviewDialog = true },
                                    enabled = state.hasUnsavedChanges,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = _i18n.t("预览 Diff"), modifier = Modifier.size(18.dp))
                                }
                            }
                            Button(
                                onClick = { showCommitDialog = true },
                                enabled = state.hasUnsavedChanges && !state.isSaving
                            ) {
                                Text(_i18n.t("提交更改"))
                            }
                        }

                        val editLineCount = remember(state.editedContent) {
                            state.editedContent.count { it == '\n' } + 1
                        }
                        val editLineNumbers = remember(editLineCount) {
                            (1..editLineCount).joinToString("\n")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = editLineNumbers,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = codeSize,
                                    lineHeight = codeLineHeight,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                BasicTextField(
                                    value = state.editedContent,
                                    onValueChange = viewModel::updateEditedContent,
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = codeSize,
                                        lineHeight = codeLineHeight,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    val rawText = openFile.textContent ?: ""
                    val isMarkdownFile = openFile.name.endsWith(".md", ignoreCase = true) ||
                        openFile.name.endsWith(".markdown", ignoreCase = true)

                    if (isMarkdownFile && isMarkdownPreview) {
                        val mdDirPath = openFile.path.substringBeforeLast('/', "")
                        val rawBaseUrl = remember(state.owner, state.repoName, state.branch, mdDirPath, uiConfig) {
                            val dirSuffix = if (mdDirPath.isNotEmpty()) "$mdDirPath/" else ""
                            DownloadProxyHelper.applyProxyIfEnabled(
                                "https://raw.githubusercontent.com/${state.owner}/${state.repoName}/${state.branch}/$dirSuffix",
                                uiConfig
                            )
                        }
                        val repoWebBaseUrl = remember(state.owner, state.repoName, state.branch, mdDirPath) {
                            val dirSuffix = if (mdDirPath.isNotEmpty()) "$mdDirPath/" else ""
                            "https://github.com/${state.owner}/${state.repoName}/blob/${state.branch}/$dirSuffix"
                        }
                        val (mdBlocks, isParsingMd) = rememberParsedMarkdown(rawText, rawBaseUrl, repoWebBaseUrl)
                        val mdListState = rememberLazyListState()
                        if (isParsingMd) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            LazyColumn(
                                state = mdListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                markdownReadmeItems(
                                    blocks = mdBlocks,
                                    rawBaseUrl = rawBaseUrl,
                                    repoWebBaseUrl = repoWebBaseUrl,
                                    onAnchorClick = { slug ->
                                        val targetIdx = mdBlocks.indexOfFirst {
                                            it is MdBlock.Heading && it.anchorSlug == slug
                                        }.takeIf { it >= 0 } ?: mdBlocks.indexOfFirst {
                                            it is MdBlock.Heading && it.anchorSlug.contains(slug)
                                        }
                                        if (targetIdx >= 0) {
                                            codeScope.launch { mdListState.animateScrollToItem(targetIdx) }
                                        }
                                    },
                                    onLinkClick = { url ->
                                        val target = parseRepoInAppTarget(url, state.owner, state.repoName, state.branch)
                                        if (target is RepoInAppTarget.CodePath) {
                                            if (target.branch != state.branch) {
                                                viewModel.openRepository(
                                                    owner = state.owner,
                                                    repoName = state.repoName,
                                                    branch = target.branch,
                                                    branches = state.branches,
                                                    initialPath = target.path,
                                                    openAsFile = target.isFile
                                                )
                                            } else if (target.isFile) {
                                                viewModel.openFilePath(target.path)
                                            } else {
                                                viewModel.closeOpenFile()
                                                viewModel.loadDirectory(target.path)
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        val lines = remember(rawText) { rawText.lines() }
                        val lineNumDigits = remember(lines.size) { lines.size.toString().length.coerceAtLeast(2) }
                        val matchingLineIndices = remember(lines, state.inFileSearchQuery) {
                            val q = state.inFileSearchQuery.trim()
                            if (q.isEmpty()) emptyList()
                            else lines.mapIndexedNotNull { idx, line ->
                                if (line.contains(q, ignoreCase = true)) idx + 1 else null
                            }
                        }
                        val matchingSet = remember(matchingLineIndices) { matchingLineIndices.toHashSet() }
                        val codeFontSp = uiConfig.codeFontSizeSp.sp
                        val codeLineHeightSp = (uiConfig.codeFontSizeSp + 7).sp
                        val lineNumFontSp = (uiConfig.codeFontSizeSp - 1).coerceAtLeast(10).sp
                        val hScrollState = rememberScrollState()

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (state.recentFiles.size > 1) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(state.recentFiles) { recentPath ->
                                        val isCurrent = recentPath == openFile.path
                                        FilterChip(
                                            selected = isCurrent,
                                            onClick = { if (!isCurrent) viewModel.openFilePath(recentPath) },
                                            label = {
                                                Text(
                                                    text = recentPath.substringAfterLast('/'),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            if (highlightedLine != null) {
                                val selLine = highlightedLine!!
                                val permalink = "https://github.com/${state.owner}/${state.repoName}/blob/${state.branch}/${openFile.path}#L$selLine"
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = _i18n.t("已选中第 $selLine 行", "Selected line L$selLine"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(permalink))
                                                    Toast.makeText(
                                                        context,
                                                        _i18n.t("已复制永久链接 #L$selLine", "Copied permalink #L$selLine"),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            ) {
                                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(_i18n.t("复制 #L$selLine 链接", "Copy #L$selLine"), style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(
                                                onClick = { highlightedLine = null },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = _i18n.t("取消选中", "Clear"), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.isInFileSearchOpen) {
                                var matchCursor by remember(state.inFileSearchQuery, matchingLineIndices.size) {
                                    mutableStateOf(if (matchingLineIndices.isNotEmpty()) 0 else -1)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CompactSearchBar(
                                        value = state.inFileSearchQuery,
                                        onValueChange = viewModel::updateInFileSearchQuery,
                                        placeholder = _i18n.t("在当前文件中查找…"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when {
                                            state.inFileSearchQuery.isBlank() -> ""
                                            matchingLineIndices.isEmpty() -> "0/0"
                                            else -> "${(matchCursor + 1).coerceIn(1, matchingLineIndices.size)}/${matchingLineIndices.size}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        enabled = matchingLineIndices.isNotEmpty(),
                                        onClick = {
                                            val next = if (matchCursor <= 0) matchingLineIndices.lastIndex else matchCursor - 1
                                            matchCursor = next
                                            val lineNo = matchingLineIndices[next]
                                            highlightedLine = lineNo
                                            codeScope.launch {
                                                codeListState.animateScrollToItem((lineNo - 1).coerceAtLeast(0))
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = _i18n.t("上一处匹配"), modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        enabled = matchingLineIndices.isNotEmpty(),
                                        onClick = {
                                            val next = (matchCursor + 1) % matchingLineIndices.size
                                            matchCursor = next
                                            val lineNo = matchingLineIndices[next]
                                            highlightedLine = lineNo
                                            codeScope.launch {
                                                codeListState.animateScrollToItem((lineNo - 1).coerceAtLeast(0))
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = _i18n.t("下一处匹配"), modifier = Modifier.size(20.dp))
                                    }
                                }
                                if (matchingLineIndices.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(matchingLineIndices.take(40)) { lineNo ->
                                            AssistChip(
                                                onClick = {
                                                    highlightedLine = lineNo
                                                    codeScope.launch {
                                                        codeListState.animateScrollToItem((lineNo - 1).coerceAtLeast(0))
                                                    }
                                                },
                                                modifier = Modifier.height(28.dp),
                                                label = { Text("L$lineNo", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }

                            val listMod = if (uiConfig.codeSoftWrap) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(hScrollState)
                            }
                            LazyColumn(
                                state = codeListState,
                                modifier = listMod,
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                items(lines.size, key = { it }) { idx ->
                                    val lineNo = idx + 1
                                    val lineText = lines[idx]
                                    val isTarget = highlightedLine == lineNo
                                    val isMatched = lineNo in matchingSet
                                    val rowBg = when {
                                        isTarget -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        isMatched -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                        else -> Color.Transparent
                                    }
                                    val highlightedLineText = remember(lineText, openFile.name, isDark) {
                                        CodeHighlighter.highlight(lineText, isDark, openFile.name)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .then(if (uiConfig.codeSoftWrap) Modifier.fillMaxWidth() else Modifier)
                                            .background(rowBg)
                                            .padding(vertical = 1.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = lineNo.toString().padStart(lineNumDigits, ' '),
                                            style = TextStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = lineNumFontSp,
                                                lineHeight = codeLineHeightSp,
                                                color = if (isTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            ),
                                            modifier = Modifier
                                                .clickable { highlightedLine = if (isTarget) null else lineNo }
                                                .padding(end = 12.dp)
                                        )
                                        Text(
                                            text = highlightedLineText,
                                            softWrap = uiConfig.codeSoftWrap,
                                            style = TextStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = codeFontSp,
                                                lineHeight = codeLineHeightSp
                                            ),
                                            modifier = if (uiConfig.codeSoftWrap) Modifier.weight(1f) else Modifier
                                        )
                                    }
                                }
                            }
                        }

                        if (showGoToLineDialog) {
                            var lineInput by remember { mutableStateOf(highlightedLine?.toString().orEmpty()) }
                            AlertDialog(
                                onDismissRequest = { showGoToLineDialog = false },
                                title = { Text(_i18n.t("跳转到行号")) },
                                text = {
                                    OutlinedTextField(
                                        value = lineInput,
                                        onValueChange = { s -> lineInput = s.filter { it.isDigit() } },
                                        label = { Text(_i18n.t("行号 (1 ~ ${lines.size})", "Line (1 ~ ${lines.size})")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            val target = lineInput.toIntOrNull()?.coerceIn(1, lines.size.coerceAtLeast(1))
                                            if (target != null) {
                                                highlightedLine = target
                                                showGoToLineDialog = false
                                                codeScope.launch {
                                                    codeListState.animateScrollToItem(target - 1)
                                                }
                                            }
                                        },
                                        enabled = lineInput.toIntOrNull() != null
                                    ) { Text(_i18n.t("跳转")) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showGoToLineDialog = false }) { Text(_i18n.t("取消")) }
                                }
                            )
                        }

                        if (showOutlineDialog) {
                            CodeOutlineDialog(
                                fileName = openFile.name,
                                content = rawText,
                                onJumpToLine = { lineNum ->
                                    val clamped = lineNum.coerceIn(1, lines.size.coerceAtLeast(1))
                                    highlightedLine = clamped
                                    showOutlineDialog = false
                                    codeScope.launch {
                                        codeListState.animateScrollToItem(clamped - 1)
                                    }
                                },
                                onDismiss = { showOutlineDialog = false }
                            )
                        }
                    }
                }
                    }
                }
            }
        }
    }

    if (showDiffPreviewDialog && state.openFile != null) {
        val diffLines = remember(state.openFile?.textContent, state.editedContent) {
            buildSimpleLineDiff(state.openFile?.textContent.orEmpty(), state.editedContent)
        }
        AlertDialog(
            onDismissRequest = { showDiffPreviewDialog = false },
            title = { Text(_i18n.t("修改对比 (Diff 预览)")) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (diffLines.isEmpty()) {
                        Text(_i18n.t("内容未发生变化"), style = MaterialTheme.typography.bodySmall)
                    } else {
                        diffLines.forEach { (prefix, line) ->
                            val bg = when (prefix) {
                                '+' -> Color(0x282EA043)
                                '-' -> Color(0x28F85149)
                                else -> Color.Transparent
                            }
                            val fg = when (prefix) {
                                '+' -> Color(0xFF238636)
                                '-' -> Color(0xFFDA3633)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = "$prefix $line",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = fg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bg)
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDiffPreviewDialog = false
                    showCommitDialog = true
                }) {
                    Text(_i18n.t("确认并提交"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiffPreviewDialog = false }) {
                    Text(_i18n.t("返回编辑"))
                }
            }
        )
    }

    if (showCommitDialog && state.openFile != null) {
        var msg by remember { mutableStateOf("chore: update ${state.openFile!!.name}") }
        var isGeneratingAiMsg by remember { mutableStateOf(false) }
        var aiMsgError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCommitDialog = false },
            title = { Text(_i18n.t("提交文件更改")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = msg,
                        onValueChange = { msg = it },
                        label = { Text("Commit Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                isGeneratingAiMsg = true
                                aiMsgError = null
                                viewModel.generateAiCommitMessage { res ->
                                    isGeneratingAiMsg = false
                                    res.fold(
                                        onSuccess = { generated -> msg = generated },
                                        onFailure = { err -> aiMsgError = err.message ?: _i18n.t("生成失败") }
                                    )
                                }
                            },
                            enabled = !isGeneratingAiMsg
                        ) {
                            if (isGeneratingAiMsg) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("AI 生成中…"))
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(_i18n.t("AI 生成提交信息"))
                            }
                        }
                    }
                    if (!aiMsgError.isNullOrBlank()) {
                        Text(
                            text = aiMsgError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showCommitDialog = false
                    viewModel.commitFileChanges(msg)
                }) {
                    Text(_i18n.t("提交到 ${state.branch}", "Commit to ${state.branch}"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCommitDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("") }
        var fileContent by remember { mutableStateOf("") }
        var commitMsg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text(_i18n.t("在当前目录新建文件")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text(_i18n.t("文件名（支持子路径如 src/Test.kt）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fileContent,
                        onValueChange = { fileContent = it },
                        label = { Text(_i18n.t("文件内容")) },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        label = { Text(_i18n.t("Commit Message（可选）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewFileDialog = false
                        viewModel.createNewFile(fileName, fileContent, commitMsg)
                    },
                    enabled = fileName.isNotBlank()
                ) {
                    Text(LocalStrings.current["code.create_commit"])
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        var commitMsg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text(LocalStrings.current["code.new_folder_title"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text(LocalStrings.current["code.new_folder_hint"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        label = { Text(_i18n.t("Commit Message（可选）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanFolder = folderName.trim().trim('/')
                        showNewFolderDialog = false
                        val msg = commitMsg.trim().ifBlank { "chore: create folder $cleanFolder" }
                        viewModel.createNewFile("$cleanFolder/.gitkeep", "", msg)
                    },
                    enabled = folderName.trim().trim('/').isNotEmpty()
                ) {
                    Text(LocalStrings.current["code.create_commit"])
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (state.showFileHistory && state.openFile != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissFileHistory,
            title = { Text(_i18n.t("提交历史: ${state.openFile!!.name}", "History: ${state.openFile!!.name}"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                when {
                    state.isLoadingFileHistory -> Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    state.fileHistory.isEmpty() -> Text(_i18n.t("暂无该文件的提交记录"))
                    else -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.fileHistory.forEach { c ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(c.message.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${c.sha.take(7)} • ${c.authorName} • ${c.date.take(10)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(c.sha)) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = _i18n.t("复制 SHA"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissFileHistory) { Text(_i18n.t("关闭")) }
            }
        )
    }

    if (pendingUploadUri != null) {
        val uri = pendingUploadUri!!
        var targetName by remember(uri) { mutableStateOf(pendingUploadName) }
        var commitMsg by remember(uri) { mutableStateOf("feat: upload $pendingUploadName") }
        AlertDialog(
            onDismissRequest = { pendingUploadUri = null },
            title = { Text(_i18n.t("上传文件到当前目录")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = _i18n.t("目标目录：/${state.currentPath}", "Target dir: /${state.currentPath}"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = { targetName = it },
                        label = { Text(_i18n.t("保存文件名")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        label = { Text("Commit Message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUploadUri = null
                        viewModel.uploadFileToCurrentDir(uri, targetName, commitMsg)
                    },
                    enabled = targetName.isNotBlank()
                ) { Text(_i18n.t("上传并提交")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUploadUri = null }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showRenameDialog && state.openFile != null) {
        val current = state.openFile!!
        var newPath by remember(current.path) { mutableStateOf(current.path) }
        var commitMsg by remember(current.path) { mutableStateOf("refactor: move ${current.name}") }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(_i18n.t("重命名或移动文件")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPath,
                        onValueChange = { newPath = it },
                        label = { Text(_i18n.t("目标完整路径（含文件名）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        label = { Text("Commit Message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRenameDialog = false
                        viewModel.renameOrMoveOpenFile(newPath, commitMsg)
                    },
                    enabled = newPath.isNotBlank() && newPath.trim().trim('/') != current.path
                ) { Text(_i18n.t("确认移动")) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showDeleteFileDialog && state.openFile != null) {
        var msg by remember { mutableStateOf("chore: delete ${state.openFile!!.name}") }
        AlertDialog(
            onDismissRequest = { showDeleteFileDialog = false },
            title = { Text(_i18n.t("删除文件 ${state.openFile!!.name}", "Delete ${state.openFile!!.name}")) },
            text = {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    label = { Text("Commit Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteFileDialog = false
                        viewModel.deleteOpenFile(msg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(_i18n.t("确认删除"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFileDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    AiResultSheet(
        state = aiTaskState,
        onDismiss = aiTaskViewModel::dismiss,
        onStop = aiTaskViewModel::stopStreaming,
        onRegenerate = aiTaskViewModel::regenerate
    )
}
