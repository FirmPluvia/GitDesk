package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.domain.model.GitHubGist
import starx.app.gitdesk.domain.repository.GitHubRepository
import javax.inject.Inject

data class GistsUiState(
    val gists: List<GitHubGist> = emptyList(),
    val selectedGist: GitHubGist? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class GistsViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GistsUiState())
    val uiState: StateFlow<GistsUiState> = _uiState.asStateFlow()

    fun loadGists() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.listMyGists().fold(
                onSuccess = { list -> _uiState.update { it.copy(gists = list, isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("加载 Gists 失败", "Failed to load Gists")) } }
            )
        }
    }

    fun openGist(gist: GitHubGist) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            gitHubRepository.getGistDetail(gist.id).fold(
                onSuccess = { detail -> _uiState.update { it.copy(selectedGist = detail, isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("读取 Gist 失败", "Failed to read Gist")) } }
            )
        }
    }

    fun closeSelectedGist() {
        _uiState.update { it.copy(selectedGist = null) }
    }

    fun createGist(description: String, filename: String, content: String, isPublic: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.createGist(description, filename, content, isPublic).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmitting = false, statusMessage = I18nCatalog.t("已创建 Gist", "Gist created")) }
                    loadGists()
                },
                onFailure = { e -> _uiState.update { it.copy(isSubmitting = false, errorMessage = e.message ?: I18nCatalog.t("创建 Gist 失败", "Failed to create Gist")) } }
            )
        }
    }

    fun updateGist(gistId: String, description: String, filename: String, content: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.updateGist(gistId, description, filename, content).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(isSubmitting = false, selectedGist = updated, statusMessage = I18nCatalog.t("已更新 Gist", "Gist updated")) }
                    loadGists()
                },
                onFailure = { e -> _uiState.update { it.copy(isSubmitting = false, errorMessage = e.message ?: I18nCatalog.t("更新 Gist 失败", "Failed to update Gist")) } }
            )
        }
    }

    fun deleteGist(gistId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, statusMessage = null, errorMessage = null) }
            gitHubRepository.deleteGist(gistId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmitting = false, selectedGist = null, statusMessage = I18nCatalog.t("已删除 Gist", "Gist deleted")) }
                    loadGists()
                },
                onFailure = { e -> _uiState.update { it.copy(isSubmitting = false, errorMessage = e.message ?: I18nCatalog.t("删除 Gist 失败", "Failed to delete Gist")) } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GistsSheet(
    viewModel: GistsViewModel,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGist by remember { mutableStateOf<GitHubGist?>(null) }
    var deletingGist by remember { mutableStateOf<GitHubGist?>(null) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(LocalStrings.current["settings.gists_title"], fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = _i18n.t("新建 Gist"))
                    }
                    IconButton(onClick = viewModel::loadGists) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            if (state.isLoading || state.isSubmitting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            if (state.statusMessage != null) {
                Text(
                    text = state.statusMessage!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (state.isLoading && state.gists.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (state.gists.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(_i18n.t("暂无 Gist，点击右上角 + 新建代码片段"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.gists, key = { it.id }) { gist ->
                        val primaryFile = gist.files.firstOrNull()?.filename ?: _i18n.t("未命名片段")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openGist(gist) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (gist.isPublic) Icons.Default.Public else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(primaryFile, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (gist.description.isNotBlank()) {
                                        Text(gist.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        text = _i18n.t("${gist.files.size} 个文件 • 更新于 ${gist.updatedAt.take(10)}", "${gist.files.size} file(s) • Updated ${gist.updatedAt.take(10)}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { deletingGist = gist }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("删除"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }

    // View Gist detail dialog
    state.selectedGist?.let { detail ->
        val firstFile = detail.files.firstOrNull()
        AlertDialog(
            onDismissRequest = viewModel::closeSelectedGist,
            title = { Text(firstFile?.filename ?: _i18n.t("Gist 详情")) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (detail.description.isNotBlank()) {
                        Text(detail.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    detail.files.forEach { f ->
                        Text(f.filename, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Text(
                                text = f.content.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(firstFile?.content.orEmpty()))
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(_i18n.t("复制"))
                    }
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(detail.htmlUrl))) }
                    }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Button(onClick = { editingGist = detail }) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(_i18n.t("编辑"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeSelectedGist) { Text(_i18n.t("关闭")) }
            }
        )
    }

    // Create / Edit Gist dialog
    if (showCreateDialog || editingGist != null) {
        val target = editingGist
        val firstFile = target?.files?.firstOrNull()
        var desc by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var filename by remember(target?.id) { mutableStateOf(firstFile?.filename ?: "") }
        var content by remember(target?.id) { mutableStateOf(firstFile?.content ?: "") }
        var isPublic by remember(target?.id) { mutableStateOf(target?.isPublic ?: false) }

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingGist = null
            },
            title = { Text(if (target == null) _i18n.t("新建 Gist") else _i18n.t("编辑 Gist")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filename,
                        onValueChange = { filename = it },
                        label = { Text(_i18n.t("文件名（例如 build.sh / note.md）")) },
                        enabled = target == null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(_i18n.t("描述（可选）")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text(_i18n.t("代码 / 文本内容")) },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (target == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(_i18n.t("公开 Gist (Public)"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == null) {
                            viewModel.createGist(desc, filename, content, isPublic)
                        } else {
                            viewModel.updateGist(target.id, desc, filename, content)
                        }
                        showCreateDialog = false
                        editingGist = null
                    },
                    enabled = filename.isNotBlank() && content.isNotEmpty()
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    editingGist = null
                }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (deletingGist != null) {
        val target = deletingGist!!
        AlertDialog(
            onDismissRequest = { deletingGist = null },
            title = { Text(_i18n.t("删除 Gist")) },
            text = { Text(_i18n.t("确认删除该 Gist（${target.files.firstOrNull()?.filename ?: target.id}）吗？", "Delete Gist (${target.files.firstOrNull()?.filename ?: target.id})?")) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteGist(target.id)
                        deletingGist = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(_i18n.t("删除")) }
            },
            dismissButton = {
                TextButton(onClick = { deletingGist = null }) { Text(_i18n.t("取消")) }
            }
        )
    }
}
