package starx.app.gitdesk.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.data.remote.ReadmeAiMode
import javax.inject.Inject

data class AiTaskUiState(
    val visible: Boolean = false,
    val title: String = "",
    val isLoading: Boolean = false,
    val resultMarkdown: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class AiTaskViewModel @Inject constructor(
    private val aiClient: AiAssistantClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiTaskUiState())
    val uiState: StateFlow<AiTaskUiState> = _uiState.asStateFlow()

    fun diagnoseActionsLog(jobTitle: String, fullLog: String) {
        runAiTask("AI 日志诊断 · $jobTitle") {
            aiClient.diagnoseActionsLog(jobTitle, fullLog)
        }
    }

    fun processReadme(repoName: String, readmeText: String, mode: ReadmeAiMode) {
        val label = if (mode == ReadmeAiMode.SUMMARIZE) "AI 摘要" else "AI 翻译"
        runAiTask("$label · $repoName") {
            aiClient.processReadme(repoName, readmeText, mode)
        }
    }

    fun summarizePrDiff(prTitle: String, filesSummary: String) {
        runAiTask("AI PR 总结 · $prTitle") {
            aiClient.summarizePrDiff(prTitle, filesSummary)
        }
    }

    fun dismiss() {
        _uiState.value = AiTaskUiState()
    }

    private fun runAiTask(title: String, block: suspend () -> Result<String>) {
        viewModelScope.launch {
            _uiState.value = AiTaskUiState(visible = true, title = title, isLoading = true)
            block().fold(
                onSuccess = { md ->
                    _uiState.value = AiTaskUiState(
                        visible = true,
                        title = title,
                        isLoading = false,
                        resultMarkdown = md
                    )
                },
                onFailure = { err ->
                    _uiState.value = AiTaskUiState(
                        visible = true,
                        title = title,
                        isLoading = false,
                        errorMessage = err.message ?: "AI 请求失败"
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiResultSheet(
    state: AiTaskUiState,
    onDismiss: () -> Unit
) {
    if (!state.visible) return
    val clipboard = LocalClipboardManager.current

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                },
                actions = {
                    if (state.resultMarkdown.isNotBlank()) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(state.resultMarkdown)) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "复制内容")
                        }
                    }
                }
            )

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "AI 正在分析生成中…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                !state.errorMessage.isNullOrBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .padding(bottom = 32.dp)
                    ) {
                        MarkdownText(
                            markdown = state.resultMarkdown,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
