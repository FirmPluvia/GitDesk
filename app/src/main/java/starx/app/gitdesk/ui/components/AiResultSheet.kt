package starx.app.gitdesk.ui.components

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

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
import androidx.compose.material3.LinearProgressIndicator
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.data.remote.ReadmeAiMode
import javax.inject.Inject

data class AiTaskUiState(
    val visible: Boolean = false,
    val title: String = "",
    val isLoading: Boolean = false,
    val isStreaming: Boolean = false,
    val resultMarkdown: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class AiTaskViewModel @Inject constructor(
    private val aiClient: AiAssistantClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiTaskUiState())
    val uiState: StateFlow<AiTaskUiState> = _uiState.asStateFlow()
    private var activeJob: Job? = null

    fun diagnoseActionsLog(jobTitle: String, fullLog: String) {
        runAiStreamTask(I18nCatalog.t("AI 日志诊断 · $jobTitle", "AI Log Diagnosis · $jobTitle")) { onDelta ->
            aiClient.diagnoseActionsLog(jobTitle, fullLog, onDelta = onDelta)
        }
    }

    fun processReadme(repoName: String, readmeText: String, mode: ReadmeAiMode) {
        val label = if (mode == ReadmeAiMode.SUMMARIZE) I18nCatalog.t("AI 摘要") else I18nCatalog.t("AI 翻译")
        runAiStreamTask("$label · $repoName") { onDelta ->
            aiClient.processReadme(repoName, readmeText, mode, onDelta = onDelta)
        }
    }

    fun summarizePrDiff(prTitle: String, filesSummary: String) {
        runAiStreamTask(I18nCatalog.t("AI PR 总结 · $prTitle", "AI PR Summary · $prTitle")) { onDelta ->
            aiClient.summarizePrDiff(prTitle, filesSummary, onDelta = onDelta)
        }
    }

    fun explainCodeFile(filePath: String, content: String) {
        val shortName = filePath.substringAfterLast('/')
        runAiStreamTask(I18nCatalog.t("AI 代码解读 · $shortName", "AI Code Review · $shortName")) { onDelta ->
            aiClient.explainCodeFile(filePath, content, onDelta = onDelta)
        }
    }

    fun draftIssueOrPr(
        repoName: String,
        isPr: Boolean,
        title: String,
        briefNote: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            aiClient.draftIssueOrPr(repoName, isPr, title, briefNote).fold(
                onSuccess = onSuccess,
                onFailure = { err -> onError(err.message ?: I18nCatalog.t("AI 起草失败")) }
            )
        }
    }

    fun dismiss() {
        activeJob?.cancel()
        _uiState.value = AiTaskUiState()
    }

    private fun runAiStreamTask(title: String, block: suspend ((String) -> Unit) -> Result<String>) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = AiTaskUiState(visible = true, title = title, isLoading = true, isStreaming = true)
            block { chunk ->
                _uiState.update { cur ->
                    cur.copy(
                        isLoading = false,
                        isStreaming = true,
                        resultMarkdown = cur.resultMarkdown + chunk
                    )
                }
            }.fold(
                onSuccess = { fullMd ->
                    _uiState.update { cur ->
                        cur.copy(
                            isLoading = false,
                            isStreaming = false,
                            resultMarkdown = cur.resultMarkdown.ifBlank { fullMd }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { cur ->
                        cur.copy(
                            isLoading = false,
                            isStreaming = false,
                            errorMessage = err.message ?: I18nCatalog.t("AI 请求失败")
                        )
                    }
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
    val _i18n = LocalStrings.current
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
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    if (state.resultMarkdown.isNotBlank()) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(state.resultMarkdown)) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = _i18n.t("复制内容"))
                        }
                    }
                }
            )

            if (state.isStreaming && !state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = _i18n.t("AI 正在分析生成中…"),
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
