package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.domain.model.RepoCollaborator
import starx.app.gitdesk.domain.model.RepoWebhook
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import javax.inject.Inject

data class RepoAccessWebhooksUiState(
    val owner: String = "",
    val repo: String = "",
    val collaborators: List<RepoCollaborator> = emptyList(),
    val webhooks: List<RepoWebhook> = emptyList(),
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class RepoAccessWebhooksViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RepoAccessWebhooksUiState())
    val uiState: StateFlow<RepoAccessWebhooksUiState> = _uiState.asStateFlow()

    fun openRepo(owner: String, repo: String) {
        _uiState.value = RepoAccessWebhooksUiState(owner = owner, repo = repo, isLoading = true)
        refresh()
    }

    fun refresh() {
        val s = _uiState.value
        if (s.owner.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val collabRes = gitHubRepository.listCollaborators(s.owner, s.repo)
            val hookRes = gitHubRepository.listWebhooks(s.owner, s.repo)
            val err = collabRes.exceptionOrNull()?.message ?: hookRes.exceptionOrNull()?.message
            _uiState.update {
                it.copy(
                    collaborators = collabRes.getOrDefault(emptyList()),
                    webhooks = hookRes.getOrDefault(emptyList()),
                    isLoading = false,
                    errorMessage = err
                )
            }
        }
    }

    fun addCollaborator(username: String, permission: String) {
        val s = _uiState.value
        if (username.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            gitHubRepository.addCollaborator(s.owner, s.repo, username.trim(), permission).fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = I18nCatalog.t("已发送协作者邀请给 @${username.trim()}", "Invited @${username.trim()} as collaborator")) }
                    refresh()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: I18nCatalog.t("添加协作者失败", "Failed to add collaborator")) } }
            )
        }
    }

    fun removeCollaborator(username: String) {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            gitHubRepository.removeCollaborator(s.owner, s.repo, username).fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = I18nCatalog.t("已移除协作者 @$username", "Removed collaborator @$username")) }
                    refresh()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: I18nCatalog.t("移除协作者失败", "Failed to remove collaborator")) } }
            )
        }
    }

    fun createWebhook(url: String, events: List<String>) {
        val s = _uiState.value
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            gitHubRepository.createWebhook(s.owner, s.repo, url.trim(), events.ifEmpty { listOf("push") }).fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = I18nCatalog.t("已创建 Webhook", "Webhook created")) }
                    refresh()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: I18nCatalog.t("创建 Webhook 失败", "Failed to create webhook")) } }
            )
        }
    }

    fun deleteWebhook(hookId: Long) {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            gitHubRepository.deleteWebhook(s.owner, s.repo, hookId).fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = I18nCatalog.t("已删除 Webhook", "Webhook deleted")) }
                    refresh()
                },
                onFailure = { e -> _uiState.update { it.copy(errorMessage = e.message ?: I18nCatalog.t("删除 Webhook 失败", "Failed to delete webhook")) } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoAccessWebhooksSheet(
    viewModel: RepoAccessWebhooksViewModel,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddCollab by remember { mutableStateOf(false) }
    var showAddHook by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            ),
            title = {
                Column {
                    Text(_i18n.t("协作者与 Webhooks"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${state.owner}/${state.repo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(_i18n.t("协作者 (${state.collaborators.size})", "Collaborators (${state.collaborators.size})")) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Webhooks (${state.webhooks.size})") })
        }

        if (!state.statusMessage.isNullOrBlank()) {
            Text(state.statusMessage!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        if (!state.errorMessage.isNullOrBlank()) {
            Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (selectedTab == 0) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedButton(onClick = { showAddCollab = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(_i18n.t("邀请协作者"))
                    }
                }
                if (state.collaborators.isEmpty()) {
                    item { Text(_i18n.t("暂无协作者或缺少管理权限"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(state.collaborators, key = { it.id }) { collab ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(model = collab.avatarUrl, contentDescription = null, modifier = Modifier.size(36.dp).clip(CircleShape))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(collab.login, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(_i18n.t("权限：${collab.roleName}", "Role: ${collab.roleName}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.removeCollaborator(collab.login) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("移除"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedButton(onClick = { showAddHook = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(_i18n.t("新建 Webhook"))
                    }
                }
                if (state.webhooks.isEmpty()) {
                    item { Text(_i18n.t("暂无 Webhook 配置"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(state.webhooks, key = { it.id }) { hook ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(hook.url.ifBlank { hook.name }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        _i18n.t("${if (hook.active) "已启用" else "已停用"} • 事件: ${hook.events.joinToString(", ")}", "${if (hook.active) "Active" else "Inactive"} • Events: ${hook.events.joinToString(", ")}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteWebhook(hook.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("删除"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCollab) {
        var username by remember { mutableStateOf("") }
        var permission by remember { mutableStateOf("push") }
        AlertDialog(
            onDismissRequest = { showAddCollab = false },
            title = { Text(_i18n.t("邀请协作者")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(_i18n.t("GitHub 用户名")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("pull", "push", "admin").forEach { perm ->
                            FilterChip(selected = permission == perm, onClick = { permission = perm }, label = { Text(perm) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAddCollab = false
                        viewModel.addCollaborator(username, permission)
                    },
                    enabled = username.isNotBlank()
                ) { Text(_i18n.t("邀请")) }
            },
            dismissButton = { TextButton(onClick = { showAddCollab = false }) { Text(_i18n.t("取消")) } }
        )
    }

    if (showAddHook) {
        var hookUrl by remember { mutableStateOf("") }
        var selectedEvents by remember { mutableStateOf(setOf("push")) }
        AlertDialog(
            onDismissRequest = { showAddHook = false },
            title = { Text(_i18n.t("新建 Webhook")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hookUrl, onValueChange = { hookUrl = it }, label = { Text("Payload URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("push", "issues", "pull_request", "release").forEach { ev ->
                            val picked = ev in selectedEvents
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedEvents = if (picked) selectedEvents - ev else selectedEvents + ev
                                },
                                label = { Text(ev) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAddHook = false
                        viewModel.createWebhook(hookUrl, selectedEvents.toList())
                    },
                    enabled = hookUrl.startsWith("http")
                ) { Text(_i18n.t("创建")) }
            },
            dismissButton = { TextButton(onClick = { showAddHook = false }) { Text(_i18n.t("取消")) } }
        )
    }
}
