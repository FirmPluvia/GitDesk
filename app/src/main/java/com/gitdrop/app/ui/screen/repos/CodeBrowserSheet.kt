package com.gitdrop.app.ui.screen.repos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.ui.screen.push.formatBytes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeBrowserSheet(
    onDismiss: () -> Unit,
    viewModel: CodeBrowserViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val codeSize = uiConfig.codeFontSizeSp.sp
    val codeLineHeight = (uiConfig.codeFontSizeSp + 7).sp
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val isDark = isSystemInDarkTheme()

    var branchMenuExpanded by remember { mutableStateOf(false) }
    var showCommitDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = {
                    Column {
                        Text(
                            text = state.openFile?.name ?: "${state.owner}/${state.repoName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.openFile != null) state.openFile!!.path else "分支: ${state.branch}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            state.openFile != null -> viewModel.closeOpenFile()
                            state.currentPath.isNotEmpty() -> {
                                val parent = state.currentPath.substringBeforeLast('/', "")
                                viewModel.loadDirectory(parent)
                            }
                            else -> onDismiss()
                        }
                    }) {
                        Icon(
                            imageVector = if (state.openFile != null || state.currentPath.isNotEmpty()) {
                                Icons.AutoMirrored.Filled.ArrowBack
                            } else {
                                Icons.Default.Close
                            },
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    val file = state.openFile
                    if (file == null) {
                        Box {
                            AssistChip(
                                onClick = { branchMenuExpanded = true },
                                label = { Text(state.branch, maxLines = 1) },
                                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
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
                        IconButton(onClick = { showNewFileDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "新建文件")
                        }
                    } else {
                        if (!file.isBinaryOrTooLarge) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(if (state.isEditMode) state.editedContent else (file.textContent ?: "")))
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "复制代码")
                            }
                            IconButton(onClick = { viewModel.toggleEditMode(!state.isEditMode) }) {
                                Icon(
                                    imageVector = if (state.isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                                    contentDescription = if (state.isEditMode) "切换只读预览" else "编辑代码"
                                )
                            }
                            if (state.hasUnsavedChanges) {
                                IconButton(onClick = { showCommitDialog = true }) {
                                    Icon(Icons.Default.Save, contentDescription = "提交更改", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        IconButton(onClick = { showDeleteFileDialog = true }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "删除文件", tint = MaterialTheme.colorScheme.error)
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
                        Text("目录为空", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            } else {
                // Code Viewer / Editor
                if (openFile.isBinaryOrTooLarge) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "该文件为二进制文件或超过 512 KB，暂不支持在线文本预览与编辑。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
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
                            Text(
                                text = if (state.hasUnsavedChanges) "编辑模式 • 有未提交的更改" else "编辑模式",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showCommitDialog = true },
                                enabled = state.hasUnsavedChanges && !state.isSaving
                            ) {
                                Text("提交更改")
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
                    val lines = remember(rawText) { rawText.lines() }
                    val highlighted = remember(rawText, isDark) { CodeHighlighter.highlight(rawText, isDark) }
                    val lineNumberText = remember(lines.size) {
                        (1..lines.size).joinToString("\n")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = lineNumberText,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Text(
                                text = highlighted,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCommitDialog && state.openFile != null) {
        var msg by remember { mutableStateOf("chore: update ${state.openFile!!.name}") }
        AlertDialog(
            onDismissRequest = { showCommitDialog = false },
            title = { Text("提交文件更改") },
            text = {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    label = { Text("Commit Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCommitDialog = false
                    viewModel.commitFileChanges(msg)
                }) {
                    Text("提交到 ${state.branch}")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCommitDialog = false }) { Text("取消") }
            }
        )
    }

    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("") }
        var fileContent by remember { mutableStateOf("") }
        var commitMsg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("在当前目录新建文件") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("文件名（支持子路径如 src/Test.kt）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fileContent,
                        onValueChange = { fileContent = it },
                        label = { Text("文件内容") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        label = { Text("Commit Message（可选）") },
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
                    Text("创建并提交")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("取消") }
            }
        )
    }

    if (showDeleteFileDialog && state.openFile != null) {
        var msg by remember { mutableStateOf("chore: delete ${state.openFile!!.name}") }
        AlertDialog(
            onDismissRequest = { showDeleteFileDialog = false },
            title = { Text("删除文件 ${state.openFile!!.name}") },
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
                    Text("确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFileDialog = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CodeBreadcrumbBar(
    currentPath: String,
    onNavigate: (String) -> Unit
) {
    val parts = currentPath.split("/").filter { it.isNotEmpty() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "root",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickable { onNavigate("") }
                .padding(horizontal = 4.dp)
        )
        var accum = ""
        parts.forEach { part ->
            accum = if (accum.isEmpty()) part else "$accum/$part"
            val target = accum
            Text(" / ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = part,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onNavigate(target) }
                    .padding(horizontal = 4.dp)
            )
        }
    }
}
