package com.gitdrop.app.ui.screen.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.domain.model.GitHubRepo
import com.gitdrop.app.domain.model.GitHubRepoDetail
import com.gitdrop.app.domain.model.RepoBranch
import com.gitdrop.app.domain.model.RepoFilter
import com.gitdrop.app.domain.model.UpdateRepoParams

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReposScreen(
    viewModel: ReposViewModel = hiltViewModel(),
    codeBrowserViewModel: CodeBrowserViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCodeBrowser by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("GitHub 仓库", fontWeight = FontWeight.SemiBold) },
            actions = {
                IconButton(onClick = viewModel::openCreateDialog) {
                    Icon(Icons.Default.Add, contentDescription = "新建仓库")
                }
                IconButton(onClick = viewModel::loadRepos) {
                    Icon(Icons.Default.Refresh, contentDescription = "刷新")
                }
            }
        )

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::updateSearchQuery,
            placeholder = { Text("搜索仓库名称或简介…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(RepoFilter.entries) { filter ->
                FilterChip(
                    selected = state.selectedFilter == filter,
                    onClick = { viewModel.selectFilter(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = viewModel::loadRepos,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.errorMessage != null && state.repos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = state.errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                state.filteredRepos.isEmpty() && !state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无匹配的仓库", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.filteredRepos, key = { it.id }) { repo ->
                            RepoCard(repo = repo, onClick = { viewModel.openRepoDetails(repo) })
                        }
                    }
                }
            }
        }
    }

    state.selectedRepo?.let { repo ->
        ModalBottomSheet(onDismissRequest = viewModel::dismissRepoDetails) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = repo.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (!repo.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = repo.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val branches = state.selectedRepoBranches
                            viewModel.dismissRepoDetails()
                            codeBrowserViewModel.openRepository(
                                owner = repo.ownerLogin,
                                repoName = repo.name,
                                branch = repo.defaultBranch,
                                branches = branches
                            )
                            showCodeBrowser = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("浏览与编辑代码")
                    }
                    OutlinedButton(
                        onClick = { viewModel.openRepoSettings(repo) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("仓库设置")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("分支列表", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                if (state.isLoadingDetails) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.selectedRepoBranches.forEach { branch ->
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        if (branch.name == repo.defaultBranch) "${branch.name} (默认)" else branch.name
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("最近提交记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.selectedRepoCommits.isEmpty()) {
                        Text("暂无提交记录", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.selectedRepoCommits.take(8).forEachIndexed { idx, commit ->
                            if (idx > 0) HorizontalDivider(thickness = 0.5.dp)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(
                                    text = commit.message.lines().firstOrNull().orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${commit.sha.take(7)} • ${commit.authorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCodeBrowser) {
        CodeBrowserSheet(
            onDismiss = { showCodeBrowser = false },
            viewModel = codeBrowserViewModel
        )
    }

    if (state.showCreateDialog) {
        CreateRepositoryDialog(
            isLoading = state.isCreatingRepo,
            errorMessage = state.createRepoError,
            onDismiss = viewModel::dismissCreateDialog,
            onCreate = viewModel::createRepository
        )
    }

    if (state.showSettingsSheet) {
        RepoSettingsSheet(
            detail = state.repoDetail,
            branches = state.selectedRepoBranches,
            isLoading = state.isSavingSettings,
            statusMessage = state.settingsMessage,
            onSave = viewModel::saveRepoSettings,
            onDelete = viewModel::deleteCurrentRepository,
            onDismiss = viewModel::dismissRepoSettings
        )
    }
}

@Composable
fun CreateRepositoryDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, isPrivate: Boolean, autoInit: Boolean, gitignore: String?, license: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var autoInit by remember { mutableStateOf(false) }
    var gitignore by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("新建 GitHub 仓库") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("仓库名称 *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("简介（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("私有仓库 (Private)")
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("初始化 README")
                    Switch(checked = autoInit, onCheckedChange = { autoInit = it })
                }
                OutlinedTextField(
                    value = gitignore,
                    onValueChange = { gitignore = it },
                    label = { Text(".gitignore 模板（如 Android / Python）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it },
                    label = { Text("开源协议（如 mit / apache-2.0）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        description,
                        isPrivate,
                        autoInit,
                        gitignore.trim().ifBlank { null },
                        license.trim().ifBlank { null }
                    )
                },
                enabled = !isLoading && name.isNotBlank()
            ) {
                Text(if (isLoading) "创建中…" else "创建")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepoSettingsSheet(
    detail: GitHubRepoDetail?,
    branches: List<RepoBranch>,
    isLoading: Boolean,
    statusMessage: String?,
    onSave: (UpdateRepoParams) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                if (statusMessage != null) {
                    Text(statusMessage, color = MaterialTheme.colorScheme.error)
                } else {
                    CircularProgressIndicator()
                }
            }
        } else {
            var name by remember(detail.id) { mutableStateOf(detail.name) }
            var description by remember(detail.id) { mutableStateOf(detail.description.orEmpty()) }
            var homepage by remember(detail.id) { mutableStateOf(detail.homepage.orEmpty()) }
            var topicsText by remember(detail.id) { mutableStateOf(detail.topics.joinToString(", ")) }
            var isPrivate by remember(detail.id) { mutableStateOf(detail.isPrivate) }
            var defaultBranch by remember(detail.id) { mutableStateOf(detail.defaultBranch) }
            var isArchived by remember(detail.id) { mutableStateOf(detail.isArchived) }
            var hasIssues by remember(detail.id) { mutableStateOf(detail.hasIssues) }
            var hasWiki by remember(detail.id) { mutableStateOf(detail.hasWiki) }
            var hasProjects by remember(detail.id) { mutableStateOf(detail.hasProjects) }
            var hasDiscussions by remember(detail.id) { mutableStateOf(detail.hasDiscussions) }
            var branchMenuExpanded by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("仓库设置: ${detail.fullName}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("仓库名称") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("描述") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = homepage, onValueChange = { homepage = it }, label = { Text("Homepage URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topicsText, onValueChange = { topicsText = it }, label = { Text("Topics（逗号分隔）") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (branches.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { branchMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("默认分支: $defaultBranch", modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                            branches.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.name) },
                                    onClick = {
                                        defaultBranch = b.name
                                        branchMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                SettingSwitchRow("私有仓库 (Private)", isPrivate) { isPrivate = it }
                SettingSwitchRow("开启 Issues", hasIssues) { hasIssues = it }
                SettingSwitchRow("开启 Wiki", hasWiki) { hasWiki = it }
                SettingSwitchRow("开启 Projects", hasProjects) { hasProjects = it }
                SettingSwitchRow("开启 Discussions", hasDiscussions) { hasDiscussions = it }
                SettingSwitchRow("归档仓库 (Archived)", isArchived) { isArchived = it }

                if (statusMessage != null) {
                    Text(
                        text = statusMessage,
                        color = if (statusMessage.contains("已保存")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        onSave(
                            UpdateRepoParams(
                                name = name,
                                description = description,
                                homepage = homepage,
                                isPrivate = isPrivate,
                                defaultBranch = defaultBranch,
                                isArchived = isArchived,
                                hasIssues = hasIssues,
                                hasWiki = hasWiki,
                                hasProjects = hasProjects,
                                hasDiscussions = hasDiscussions,
                                topics = topicsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        )
                    },
                    enabled = !isLoading && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isLoading) "保存中…" else "保存设置")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("删除此仓库")
                }
            }

            if (showDeleteConfirm) {
                var confirmInput by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("确认删除仓库") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("此操作不可逆！请输入完整仓库名 ${detail.fullName} 以确认删除：")
                            OutlinedTextField(
                                value = confirmInput,
                                onValueChange = { confirmInput = it },
                                placeholder = { Text(detail.fullName) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            enabled = confirmInput.trim() == detail.fullName,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("确认永久删除")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RepoCard(
    repo: GitHubRepo,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (repo.isPrivate) Icons.Default.Lock else Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = repo.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!repo.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!repo.language.isNullOrBlank()) {
                    Text(
                        text = repo.language,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = repo.stargazersCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "默认分支: ${repo.defaultBranch}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
