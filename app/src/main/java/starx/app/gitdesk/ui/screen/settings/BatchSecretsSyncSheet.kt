package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import javax.inject.Inject

data class BatchSecretsSyncUiState(
    val isLoadingRepos: Boolean = false,
    val repos: List<GitHubRepo> = emptyList(),
    val isSyncing: Boolean = false,
    val progressLogs: List<String> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class BatchSecretsSyncViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BatchSecretsSyncUiState())
    val uiState: StateFlow<BatchSecretsSyncUiState> = _uiState.asStateFlow()

    fun loadRepos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRepos = true, errorMessage = null) }
            val allRepos = mutableListOf<GitHubRepo>()
            var page = 1
            var firstError: Throwable? = null
            while (page <= 10) {
                val res = gitHubRepository.listRepositories(page = page, perPage = 100)
                if (res.isFailure) {
                    if (allRepos.isEmpty()) firstError = res.exceptionOrNull()
                    break
                }
                val batch = res.getOrDefault(emptyList())
                allRepos.addAll(batch)
                if (batch.size < 100) break
                page++
            }
            if (firstError != null) {
                _uiState.update { it.copy(isLoadingRepos = false, errorMessage = firstError.message ?: I18nCatalog.t("加载仓库列表失败", "Failed to load repositories")) }
            } else {
                _uiState.update { it.copy(isLoadingRepos = false, repos = allRepos.distinctBy { r -> r.id }) }
            }
        }
    }

    fun syncTemplateToRepos(
        template: SigningSecretTemplate,
        targets: List<GitHubRepo>,
        secretPrefix: String
    ) {
        if (targets.isEmpty()) return
        val prefix = secretPrefix.trim().uppercase()
        val pairs = listOf(
            "${prefix}KEYSTORE_BASE64" to template.keystoreBase64,
            "${prefix}KEYSTORE_PASSWORD" to template.keystorePassword,
            "${prefix}KEY_ALIAS" to template.keyAlias,
            "${prefix}KEY_PASSWORD" to template.keyPassword
        ).filter { it.second.isNotBlank() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    progressLogs = listOf(I18nCatalog.t("开始向 ${targets.size} 个仓库同步 ${pairs.size} 项签名 Secrets…", "Syncing ${pairs.size} signing secrets to ${targets.size} repos…")),
                    errorMessage = null
                )
            }
            var okRepos = 0
            for (repo in targets) {
                var allOk = true
                for ((name, plain) in pairs) {
                    val res = gitHubRepository.upsertRepoSecret(repo.ownerLogin, repo.name, name, plain)
                    if (res.isFailure) {
                        allOk = false
                        val errMsg = res.exceptionOrNull()?.message ?: I18nCatalog.t("写入失败", "Write failed")
                        _uiState.update { s -> s.copy(progressLogs = s.progressLogs + "✗ ${repo.fullName} / $name：$errMsg") }
                    }
                }
                if (allOk) {
                    okRepos++
                    _uiState.update { s -> s.copy(progressLogs = s.progressLogs + I18nCatalog.t("✓ ${repo.fullName} 同步完成", "✓ ${repo.fullName} synced")) }
                }
            }
            _uiState.update { s ->
                s.copy(
                    isSyncing = false,
                    progressLogs = s.progressLogs + I18nCatalog.t("批量同步结束：成功 $okRepos / ${targets.size} 个仓库", "Batch sync finished: $okRepos / ${targets.size} repos succeeded")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchSecretsSyncSheet(
    template: SigningSecretTemplate,
    onDismiss: () -> Unit,
    viewModel: BatchSecretsSyncViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    LaunchedEffect(template.id) {
        viewModel.loadRepos()
    }

    val filteredRepos = remember(state.repos, query) {
        val q = query.trim()
        if (q.isEmpty()) state.repos
        else state.repos.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(_i18n.t("多仓库批量同步 Secrets"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(_i18n.t("模板：${template.title}", "Template: ${template.title}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                }
            )

            if (state.isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it },
                    label = { Text(_i18n.t("Secret 名称前缀（可选，如 ANDROID_）")) },
                    singleLine = true,
                    enabled = !state.isSyncing,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(_i18n.t("搜索仓库名称…")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val targets = state.repos.filter { it.id in selectedIds }
                        viewModel.syncTemplateToRepos(template, targets, prefix)
                    },
                    enabled = !state.isSyncing && selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isSyncing) _i18n.t("正在批量加密写入…") else _i18n.t("同步到已选 ${selectedIds.size} 个仓库", "Sync to ${selectedIds.size} selected repos"))
                }
            }

            if (state.progressLogs.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        state.progressLogs.takeLast(6).forEach { line ->
                            Text(line, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (state.isLoadingRepos) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (!state.errorMessage.isNullOrBlank()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredRepos, key = { it.id }) { repo ->
                        val checked = repo.id in selectedIds
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.isSyncing) {
                                    selectedIds = if (checked) selectedIds - repo.id else selectedIds + repo.id
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = !state.isSyncing,
                                    onCheckedChange = { isChecked ->
                                        selectedIds = if (isChecked) selectedIds + repo.id else selectedIds - repo.id
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(repo.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (repo.isPrivate) _i18n.t("私有仓库") else _i18n.t("公开仓库"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
