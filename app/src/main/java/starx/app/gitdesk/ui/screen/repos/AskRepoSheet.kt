package starx.app.gitdesk.ui.screen.repos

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.data.remote.AiChatMessage
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.components.MarkdownText
import javax.inject.Inject

data class AskRepoUiState(
    val repoKey: String = "",
    val messages: List<AiChatMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AskRepoViewModel @Inject constructor(
    private val aiClient: AiAssistantClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AskRepoUiState())
    val uiState: StateFlow<AskRepoUiState> = _uiState.asStateFlow()
    private var streamJob: Job? = null

    fun bindRepo(repoKey: String) {
        if (_uiState.value.repoKey != repoKey) {
            streamJob?.cancel()
            _uiState.value = AskRepoUiState(repoKey = repoKey)
        }
    }

    fun ask(question: String, repoContext: String) {
        val clean = question.trim()
        if (clean.isBlank() || _uiState.value.isStreaming) return
        val updatedHistory = _uiState.value.messages + AiChatMessage("user", clean)
        val placeholderIndex = updatedHistory.size
        _uiState.update {
            it.copy(
                messages = updatedHistory + AiChatMessage("assistant", ""),
                isStreaming = true,
                errorMessage = null
            )
        }
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            aiClient.askRepoStream(
                repoContext = repoContext,
                conversation = updatedHistory,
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
                        s.copy(messages = mutable, isStreaming = false)
                    }
                },
                onFailure = { err ->
                    _uiState.update { s ->
                        val mutable = s.messages.toMutableList()
                        if (placeholderIndex in mutable.indices && mutable[placeholderIndex].content.isBlank()) {
                            mutable.removeAt(placeholderIndex)
                        }
                        s.copy(
                            messages = mutable,
                            isStreaming = false,
                            errorMessage = err.message ?: "AI 问答失败"
                        )
                    }
                }
            )
        }
    }

    fun clearChat() {
        streamJob?.cancel()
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val repoContext = remember(repoFullName, branch, description, readmeText) {
        buildString {
            appendLine("仓库：$repoFullName（当前分支：$branch）")
            if (!description.isNullOrBlank()) appendLine("简介：$description")
            if (!readmeText.isNullOrBlank()) {
                appendLine("\nREADME 节选：")
                appendLine(readmeText.take(6_500))
            }
        }
    }

    LaunchedEffect(repoFullName) {
        viewModel.bindRepo(repoFullName)
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text("Ask Repo · AI 问答", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(repoFullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                },
                actions = {
                    if (state.messages.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearChat) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "清空对话")
                        }
                    }
                }
            )

            if (state.isStreaming) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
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
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text("围绕当前仓库自由提问", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("这个项目的核心架构是什么？", "如何快速编译和运行？", "有哪些关键功能亮点？").forEach { prompt ->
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
                    itemsIndexed(state.messages) { _, msg ->
                        val isUser = msg.role == "user"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isUser) "你" else "AI 助手",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isUser) {
                                    Text(msg.content, style = MaterialTheme.typography.bodySmall)
                                } else if (msg.content.isBlank()) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    MarkdownText(markdown = msg.content, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("输入关于该仓库的问题…") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val q = input
                        input = ""
                        viewModel.ask(q, repoContext)
                    },
                    enabled = input.isNotBlank() && !state.isStreaming
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "发送",
                        tint = if (input.isNotBlank() && !state.isStreaming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
