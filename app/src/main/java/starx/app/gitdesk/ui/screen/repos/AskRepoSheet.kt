package starx.app.gitdesk.ui.screen.repos

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.AiTranslationCache
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.data.remote.AiChatMessage
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.components.MarkdownText
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import javax.inject.Inject

data class AskRepoUiState(
    val repoKey: String = "",
    val messages: List<AiChatMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val availableFiles: List<String> = emptyList(),
    val isLoadingFiles: Boolean = false,
    val attachedFiles: Map<String, String> = emptyMap(),
    val loadingFilePath: String? = null
)

@HiltViewModel
class AskRepoViewModel @Inject constructor(
    private val aiClient: AiAssistantClient,
    private val gitHubRepository: GitHubRepository,
    private val aiCache: AiTranslationCache
) : ViewModel() {

    private val _uiState = MutableStateFlow(AskRepoUiState())
    val uiState: StateFlow<AskRepoUiState> = _uiState.asStateFlow()
    private var streamJob: Job? = null

    fun bindRepo(repoKey: String) {
        if (_uiState.value.repoKey != repoKey) {
            streamJob?.cancel()
            val savedMessages = aiCache.loadAskHistory(repoKey)
            _uiState.value = AskRepoUiState(repoKey = repoKey, messages = savedMessages)
        }
    }

    fun loadFileTreeIfNeeded(owner: String, repo: String, branch: String) {
        if (_uiState.value.availableFiles.isNotEmpty() || _uiState.value.isLoadingFiles) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFiles = true) }
            gitHubRepository.listAllFilePaths(owner, repo, branch)
                .onSuccess { items ->
                    val paths = items
                        .filter { !it.isDirectory }
                        .map { it.path }
                        .filter { path ->
                            val ext = path.substringAfterLast('.', "").lowercase()
                            ext !in setOf("png", "jpg", "jpeg", "gif", "webp", "ico", "apk", "jar", "zip", "pdf", "so", "ttf", "otf")
                        }
                        .take(500)
                    _uiState.update { it.copy(availableFiles = paths, isLoadingFiles = false) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingFiles = false, errorMessage = err.message ?: I18nCatalog.t("加载文件列表失败", "Failed to load file list")) }
                }
        }
    }

    fun toggleAttachFile(owner: String, repo: String, branch: String, path: String) {
        val current = _uiState.value.attachedFiles
        if (current.containsKey(path)) {
            _uiState.update { it.copy(attachedFiles = current - path) }
            return
        }
        if (current.size >= 3 || _uiState.value.loadingFilePath != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingFilePath = path, errorMessage = null) }
            gitHubRepository.getFileContent(owner, repo, path, branch)
                .onSuccess { file ->
                    _uiState.update {
                        it.copy(
                            attachedFiles = it.attachedFiles + (path to file.textContent.orEmpty().take(4_000)),
                            loadingFilePath = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            loadingFilePath = null,
                            errorMessage = err.message ?: I18nCatalog.t("读取文件失败：$path", "Failed to read file: $path")
                        )
                    }
                }
        }
    }

    fun removeAttachedFile(path: String) {
        _uiState.update { it.copy(attachedFiles = it.attachedFiles - path) }
    }

    fun ask(question: String, repoContext: String) {
        val clean = question.trim()
        if (clean.isBlank() || _uiState.value.isStreaming) return
        val updatedHistory = _uiState.value.messages + AiChatMessage("user", clean)
        startStream(updatedHistory, repoContext)
    }

    fun retryLast(repoContext: String) {
        if (_uiState.value.isStreaming) return
        val current = _uiState.value.messages
        val lastUserIdx = current.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val historyUpToUser = current.subList(0, lastUserIdx + 1)
        startStream(historyUpToUser, repoContext)
    }

    private fun startStream(historyWithUser: List<AiChatMessage>, repoContext: String) {
        val placeholderIndex = historyWithUser.size
        _uiState.update {
            it.copy(
                messages = historyWithUser + AiChatMessage("assistant", ""),
                isStreaming = true,
                errorMessage = null
            )
        }
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            aiClient.askRepoStream(
                repoContext = repoContext,
                conversation = historyWithUser,
                onDelta = { chunk ->
                    _uiState.update { s ->
                        val mutable = s.messages.toMutableList()
                        if (placeholderIndex in mutable.indices) {
                            val cur = mutable[placeholderIndex]
                            mutable[placeholderIndex] = cur.copy(content = cur.content + chunk)
                        }
                        s.copy(messages = mutable)
                    }
                }
            ).fold(
                onSuccess = { full ->
                    _uiState.update { s ->
                        val mutable = s.messages.toMutableList()
                        if (placeholderIndex in mutable.indices && mutable[placeholderIndex].content.isBlank()) {
                            mutable[placeholderIndex] = AiChatMessage("assistant", full)
                        }
                        aiCache.saveAskHistory(s.repoKey, mutable)
                        s.copy(messages = mutable, isStreaming = false)
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _uiState.update { s ->
                        val mutable = s.messages.toMutableList()
                        if (placeholderIndex in mutable.indices && mutable[placeholderIndex].content.isBlank()) {
                            mutable.removeAt(placeholderIndex)
                        }
                        s.copy(
                            messages = mutable,
                            isStreaming = false,
                            errorMessage = err.message ?: I18nCatalog.t("AI 问答失败")
                        )
                    }
                }
            )
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _uiState.update { s ->
            val mutable = s.messages.toMutableList()
            if (mutable.isNotEmpty() && mutable.last().role == "assistant" && mutable.last().content.isBlank()) {
                mutable.removeAt(mutable.lastIndex)
            }
            aiCache.saveAskHistory(s.repoKey, mutable)
            s.copy(messages = mutable, isStreaming = false)
        }
    }

    fun clearChat() {
        streamJob?.cancel()
        streamJob = null
        aiCache.clearAskHistory(_uiState.value.repoKey)
        _uiState.update { it.copy(messages = emptyList(), isStreaming = false, errorMessage = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AskRepoSheet(
    repoFullName: String,
    branch: String,
    description: String?,
    readmeText: String?,
    onDismiss: () -> Unit,
    viewModel: AskRepoViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    var copiedIndex by remember { mutableIntStateOf(-1) }
    var showFilePickerDialog by remember { mutableStateOf(false) }
    var filePickerQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val owner = remember(repoFullName) { repoFullName.substringBefore('/') }
    val repoName = remember(repoFullName) { repoFullName.substringAfter('/') }

    val repoContext = remember(repoFullName, branch, description, readmeText, state.attachedFiles) {
        buildString {
            appendLine("仓库：$repoFullName（当前分支：$branch）")
            if (!description.isNullOrBlank()) appendLine("简介：$description")
            if (!readmeText.isNullOrBlank()) {
                appendLine(_i18n.t("\nREADME 节选："))
                appendLine(readmeText.take(5_000))
            }
            if (state.attachedFiles.isNotEmpty()) {
                appendLine(_i18n.t("\n用户附加的仓库源码文件："))
                state.attachedFiles.forEach { (path, content) ->
                    appendLine("\n--- 文件：$path ---")
                    appendLine("```")
                    appendLine(content)
                    appendLine("```")
                }
            }
        }
    }

    LaunchedEffect(repoFullName) {
        viewModel.bindRepo(repoFullName)
    }

    val lastContentLen = state.messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(state.messages.size, lastContentLen) {
        if (state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    LaunchedEffect(copiedIndex) {
        if (copiedIndex >= 0) {
            delay(1500)
            copiedIndex = -1
        }
    }

    val submitCurrentInput = {
        val q = input.trim()
        if (q.isNotBlank() && !state.isStreaming) {
            input = ""
            viewModel.ask(q, repoContext)
        }
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent
                        ),
                        title = {
                            Column {
                                Text(
                                    LocalStrings.current["repo.ask_ai_title"],
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    repoFullName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                viewModel.loadFileTreeIfNeeded(owner, repoName, branch)
                                showFilePickerDialog = true
                            }) {
                                Icon(
                                    Icons.Default.AttachFile,
                                    contentDescription = _i18n.t("附加源码文件"),
                                    tint = if (state.attachedFiles.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (state.messages.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearChat) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = _i18n.t("清空对话"))
                                }
                            }
                        }
                    )
                    if (state.isStreaming) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            bottomBar = {
                Surface(
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider()
                        if (state.attachedFiles.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(state.attachedFiles.keys.toList(), key = { it }) { path ->
                                    InputChip(
                                        selected = true,
                                        onClick = { viewModel.removeAttachedFile(path) },
                                        label = {
                                            Text(
                                                path.substringAfterLast('/'),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(Icons.Default.Close, contentDescription = _i18n.t("移除文件"), modifier = Modifier.size(14.dp))
                                        }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                placeholder = {
                                    Text(
                                        _i18n.t("输入关于该仓库的问题…"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                maxLines = 4,
                                shape = RoundedCornerShape(22.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitCurrentInput() }),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            if (state.isStreaming) {
                                IconButton(onClick = viewModel::stopStreaming) {
                                    Icon(
                                        Icons.Default.StopCircle,
                                        contentDescription = _i18n.t("停止生成"),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = submitCurrentInput,
                                    enabled = input.isNotBlank()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = _i18n.t("发送"),
                                        tint = if (input.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.errorMessage!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.messages.any { it.role == "user" } && !state.isStreaming) {
                                TextButton(onClick = { viewModel.retryLast(repoContext) }) {
                                    Text(_i18n.t("重试"))
                                }
                            }
                        }
                    }
                }

                if (state.messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                _i18n.t("围绕当前仓库自由提问"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (!readmeText.isNullOrBlank()) {
                                    _i18n.t("已载入 $branch 分支 README 上下文", "Loaded README context for $branch")
                                } else {
                                    _i18n.t("已载入仓库基础信息（当前分支：$branch）", "Loaded repository info (branch: $branch)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(_i18n.t("这个项目的核心架构是什么？"), _i18n.t("如何快速编译和运行？"), _i18n.t("有哪些关键功能亮点？")).forEach { prompt ->
                                    AssistChip(
                                        onClick = { viewModel.ask(prompt, repoContext) },
                                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(state.messages) { index, msg ->
                            val isUser = msg.role == "user"
                            val isGeneratingThis = !isUser && state.isStreaming && index == state.messages.lastIndex
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isUser) _i18n.t("你") else _i18n.t("AI 助手"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!isUser && msg.content.isNotBlank() && !isGeneratingThis) {
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(msg.content))
                                                    copiedIndex = index
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (copiedIndex == index) Icons.Default.Check else Icons.Default.ContentCopy,
                                                    contentDescription = _i18n.t("复制回答"),
                                                    modifier = Modifier.size(16.dp),
                                                    tint = if (copiedIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (isUser) {
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                                    } else if (msg.content.isBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text(
                                                _i18n.t("思考中…"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        MarkdownText(markdown = msg.content, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilePickerDialog) {
        val filteredFiles = remember(state.availableFiles, filePickerQuery) {
            val q = filePickerQuery.trim()
            if (q.isBlank()) state.availableFiles.take(80)
            else state.availableFiles.filter { it.contains(q, ignoreCase = true) }.take(80)
        }
        AlertDialog(
            onDismissRequest = { showFilePickerDialog = false },
            title = { Text(_i18n.t("附加源码上下文（${state.attachedFiles.size}/3）", "Attach Source Context (${state.attachedFiles.size}/3)")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filePickerQuery,
                        onValueChange = { filePickerQuery = it },
                        placeholder = { Text(_i18n.t("搜索仓库文件路径…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.isLoadingFiles) {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    } else if (filteredFiles.isEmpty()) {
                        Text(_i18n.t("未找到匹配的源码文件"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(filteredFiles, key = { it }) { path ->
                                val attached = state.attachedFiles.containsKey(path)
                                val isLoadingThis = state.loadingFilePath == path
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isLoadingThis && (attached || state.attachedFiles.size < 3)) {
                                            viewModel.toggleAttachFile(owner, repoName, branch, path)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = path,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (attached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isLoadingThis) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else if (attached) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilePickerDialog = false }) { Text(_i18n.t("完成")) }
            }
        )
    }
}
