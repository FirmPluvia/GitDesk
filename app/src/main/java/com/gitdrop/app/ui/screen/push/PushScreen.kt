package com.gitdrop.app.ui.screen.push

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.domain.model.PickerMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PushScreen(
    viewModel: PushViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recentSources by viewModel.recentSources.collectAsStateWithLifecycle()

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

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("发布与同步", fontWeight = FontWeight.SemiBold) },
            actions = {
                if (state.workspace != null) {
                    IconButton(onClick = viewModel::clearWorkspace) {
                        Icon(Icons.Default.Clear, contentDescription = "清空重选")
                    }
                }
            }
        )

        if (state.isPreparing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (state.workspace == null) {
                Text("选择文件方式", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PickerMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.pickerMode == mode,
                            onClick = { viewModel.setPickerMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, PickerMode.entries.size)
                        ) {
                            Text(mode.label, maxLines = 1)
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
                        Text("选择本地文件夹 (SAF)")
                    }
                    OutlinedButton(
                        onClick = { safArchiveLauncher.launch(arrayOf("*/*")) },
                        enabled = !state.isPreparing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("选择压缩包 (.zip / .tar.gz / .7z)")
                    }
                } else {
                    Button(
                        onClick = viewModel::openBuiltInBrowser,
                        enabled = !state.isPreparing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("打开内置文件管理器（支持多选 / Root）")
                    }
                }

                if (recentSources.isNotEmpty()) {
                    Text("最近选择", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    recentSources.forEach { record ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openRecentSource(record) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(record.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = if (record.isSafUri) "SAF 持久化路径" else record.uriOrPath,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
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

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("下一步：选择目标仓库与原子提交（阶段 3 接入）")
                }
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
            isRootEnabled = state.isRootEnabled,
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
}
