package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoTag

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchTagManagerSheet(
    repo: GitHubRepo,
    activeBranch: String,
    branches: List<RepoBranch>,
    tags: List<RepoTag>,
    isLoading: Boolean,
    isSyncingFork: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSelectBranch: (String) -> Unit,
    onCreateBranch: (newBranchName: String, sourceSha: String) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onCreateTag: (tagName: String, commitSha: String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onSyncFork: (String) -> Unit,
    onMergeBranches: (base: String, head: String, message: String) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var showTagsTab by remember { mutableStateOf(false) }
    var showCreateBranchDialog by remember { mutableStateOf(false) }
    var showCreateTagDialog by remember { mutableStateOf(false) }
    var showMergeBranchDialog by remember { mutableStateOf(false) }
    var deletingBranch by remember { mutableStateOf<RepoBranch?>(null) }
    var deletingTag by remember { mutableStateOf<RepoTag?>(null) }

    val activeBranchObj = branches.firstOrNull { it.name == activeBranch } ?: branches.firstOrNull()

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(_i18n.t("分支与标签管理"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(repo.fullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (showTagsTab) showCreateTagDialog = true else showCreateBranchDialog = true
                        },
                        enabled = activeBranchObj != null
                    ) {
                        Icon(Icons.Default.Add, contentDescription = if (showTagsTab) _i18n.t("新建标签") else _i18n.t("新建分支"))
                    }
                }
            )

            if (isLoading || isSyncingFork) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showTagsTab,
                        onClick = { showTagsTab = false },
                        label = { Text(_i18n.t("分支 (${branches.size})", "Branches (${branches.size})")) }
                    )
                    FilterChip(
                        selected = showTagsTab,
                        onClick = { showTagsTab = true },
                        label = { Text(_i18n.t("标签 (${tags.size})", "Tags (${tags.size})")) }
                    )
                }

                if (!showTagsTab && branches.size >= 2) {
                    OutlinedButton(
                        onClick = { showMergeBranchDialog = true },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(_i18n.t("合并分支（将某分支直接合并到目标分支）"))
                    }
                }

                if (repo.isFork) {
                    OutlinedButton(
                        onClick = { onSyncFork(activeBranch) },
                        enabled = !isSyncingFork,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSyncingFork) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(_i18n.t("Sync Fork：同步上游到 $activeBranch", "Sync Fork: sync upstream to $activeBranch"))
                    }
                }

                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (statusMessage != null) {
                    Text(statusMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!showTagsTab) {
                    if (branches.isEmpty() && !isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("暂无分支"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(branches, key = { it.name }) { branch ->
                            val isDefault = branch.name == repo.defaultBranch
                            val isActive = branch.name == activeBranch
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectBranch(branch.name)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(branch.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            if (isDefault) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = MaterialTheme.shapes.extraSmall
                                                ) {
                                                    Text(
                                                        _i18n.t("默认"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            if (branch.isProtected) {
                                                Icon(
                                                    Icons.Default.Lock,
                                                    contentDescription = _i18n.t("受保护"),
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "SHA: ${branch.commitSha.take(7)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActive) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = _i18n.t("当前分支"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (!isDefault && !branch.isProtected) {
                                        IconButton(onClick = { deletingBranch = branch }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = _i18n.t("删除分支"),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (tags.isEmpty() && !isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text(_i18n.t("暂无标签 (Tags)"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(tags, key = { it.name }) { tag ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tag.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "Commit: ${tag.commitSha.take(7)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { deletingTag = tag }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = _i18n.t("删除标签"),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (showMergeBranchDialog && branches.size >= 2) {
        val branchNames = branches.map { it.name }
        var baseBranch by remember { mutableStateOf(activeBranch.takeIf { it in branchNames } ?: branchNames.first()) }
        var headBranch by remember { mutableStateOf(branchNames.firstOrNull { it != baseBranch } ?: branchNames.last()) }
        var mergeMsg by remember { mutableStateOf("") }
        var headMenu by remember { mutableStateOf(false) }
        var baseMenu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showMergeBranchDialog = false },
            title = { Text(_i18n.t("合并分支")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { headMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(_i18n.t("源: $headBranch", "Source: $headBranch"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            androidx.compose.material3.DropdownMenu(expanded = headMenu, onDismissRequest = { headMenu = false }) {
                                branchNames.forEach { b ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(b) },
                                        onClick = { headBranch = b; headMenu = false }
                                    )
                                }
                            }
                        }
                        Text("→")
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { baseMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(_i18n.t("目标: $baseBranch", "Target: $baseBranch"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            androidx.compose.material3.DropdownMenu(expanded = baseMenu, onDismissRequest = { baseMenu = false }) {
                                branchNames.forEach { b ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(b) },
                                        onClick = { baseBranch = b; baseMenu = false }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = mergeMsg,
                        onValueChange = { mergeMsg = it },
                        label = { Text(_i18n.t("合并提交信息（可选）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMergeBranchDialog = false
                        onMergeBranches(baseBranch, headBranch, mergeMsg)
                    },
                    enabled = headBranch != baseBranch
                ) { Text(_i18n.t("确认合并")) }
            },
            dismissButton = {
                TextButton(onClick = { showMergeBranchDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showCreateBranchDialog && activeBranchObj != null) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateBranchDialog = false },
            title = { Text(_i18n.t("新建分支")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = _i18n.t("基于当前分支 ${activeBranchObj.name} (${activeBranchObj.commitSha.take(7)}) 创建新分支：", "Create branch from ${activeBranchObj.name} (${activeBranchObj.commitSha.take(7)}):"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.replace(" ", "-") },
                        label = { Text(_i18n.t("新分支名称（例如 feature/xxx）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateBranch(newName, activeBranchObj.commitSha)
                        showCreateBranchDialog = false
                    },
                    enabled = newName.isNotBlank()
                ) { Text(_i18n.t("创建")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBranchDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showCreateTagDialog && activeBranchObj != null) {
        var newTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateTagDialog = false },
            title = { Text(_i18n.t("新建标签 (Tag)")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = _i18n.t("在当前分支 ${activeBranchObj.name} 最新提交 (${activeBranchObj.commitSha.take(7)}) 上创建标签：", "Create tag at ${activeBranchObj.name} (${activeBranchObj.commitSha.take(7)}):"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newTag,
                        onValueChange = { newTag = it.replace(" ", "") },
                        label = { Text(_i18n.t("标签名（例如 v2.3.0）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTag(newTag, activeBranchObj.commitSha)
                        showCreateTagDialog = false
                    },
                    enabled = newTag.isNotBlank()
                ) { Text(_i18n.t("创建")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTagDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (deletingBranch != null) {
        val target = deletingBranch!!
        AlertDialog(
            onDismissRequest = { deletingBranch = null },
            title = { Text(_i18n.t("删除分支")) },
            text = { Text(_i18n.t("确认删除远端分支「${target.name}」吗？", "Delete remote branch \"${target.name}\"?")) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBranch(target.name)
                        deletingBranch = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(_i18n.t("删除")) }
            },
            dismissButton = {
                TextButton(onClick = { deletingBranch = null }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (deletingTag != null) {
        val target = deletingTag!!
        AlertDialog(
            onDismissRequest = { deletingTag = null },
            title = { Text(_i18n.t("删除标签")) },
            text = { Text(_i18n.t("确认删除标签「${target.name}」吗？", "Delete tag \"${target.name}\"?")) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTag(target.name)
                        deletingTag = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(_i18n.t("删除")) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTag = null }) { Text(_i18n.t("取消")) }
            }
        )
    }
}
