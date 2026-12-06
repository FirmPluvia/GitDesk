package starx.app.gitdesk.ui.screen.repos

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starx.app.gitdesk.domain.model.RepoDiscussion
import starx.app.gitdesk.domain.model.RepoDiscussionComment
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.components.MarkdownText
import starx.app.gitdesk.ui.i18n.LocalStrings
import javax.inject.Inject

data class RepoDiscussionsUiState(
    val owner: String = "",
    val repo: String = "",
    val discussions: List<RepoDiscussion> = emptyList(),
    val selectedDiscussion: RepoDiscussion? = null,
    val comments: List<RepoDiscussionComment> = emptyList(),
    val isLoading: Boolean = false,
    val isReplying: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class RepoDiscussionsViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RepoDiscussionsUiState())
    val uiState: StateFlow<RepoDiscussionsUiState> = _uiState.asStateFlow()

    fun openRepo(owner: String, repo: String) {
        _uiState.value = RepoDiscussionsUiState(owner = owner, repo = repo, isLoading = true)
        viewModelScope.launch {
            gitHubRepository.listRepoDiscussions(owner, repo).fold(
                onSuccess = { list -> _uiState.update { it.copy(discussions = list, isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "获取 Discussions 失败") } }
            )
        }
    }

    fun selectDiscussion(discussion: RepoDiscussion) {
        val s = _uiState.value
        _uiState.update { it.copy(selectedDiscussion = discussion, comments = emptyList(), isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            gitHubRepository.listDiscussionComments(s.owner, s.repo, discussion.number).fold(
                onSuccess = { list -> _uiState.update { it.copy(comments = list, isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "获取评论失败") } }
            )
        }
    }

    fun backToList() {
        _uiState.update { it.copy(selectedDiscussion = null, comments = emptyList(), errorMessage = null) }
    }

    fun addReply(body: String) {
        val disc = _uiState.value.selectedDiscussion ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isReplying = true, errorMessage = null) }
            gitHubRepository.addDiscussionComment(disc.id, body.trim()).fold(
                onSuccess = { comment ->
                    _uiState.update { it.copy(comments = it.comments + comment, isReplying = false) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isReplying = false, errorMessage = e.message ?: "发表回复失败") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDiscussionsSheet(
    viewModel: RepoDiscussionsViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            ),
            title = {
                val discLabel = LocalStrings.current["term.discussions"]
                Text(
                    text = state.selectedDiscussion?.let { "$discLabel #${it.number}" } ?: "$discLabel (${state.discussions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            navigationIcon = {
                if (state.selectedDiscussion != null) {
                    IconButton(onClick = viewModel::backToList) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回列表")
                    }
                } else {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }
            }
        )

        if (!state.errorMessage.isNullOrBlank()) {
            Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        val active = state.selectedDiscussion
        if (active == null) {
            var selectedCategory by remember { mutableStateOf<String?>(null) }
            val displayedDiscussions = remember(state.discussions, selectedCategory) {
                val cat = selectedCategory
                if (cat.isNullOrBlank()) state.discussions
                else state.discussions.filter { it.categoryName.equals(cat, ignoreCase = true) }
            }
            when {
                state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.discussions.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("该仓库暂无 Discussions（或未开启讨论区）", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    selectedCategory?.let { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedCategory = null },
                                label = { Text("分类: $cat") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "清除筛选", modifier = Modifier.size(14.dp)) }
                            )
                            Text(
                                text = "${displayedDiscussions.size} 条",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(displayedDiscussions, key = { it.id }) { disc ->
                            Card(onClick = { viewModel.selectDiscussion(disc) }, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("#${disc.number} ${disc.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        if (disc.categoryName.isNotBlank()) {
                                            val isPicked = selectedCategory.equals(disc.categoryName, ignoreCase = true)
                                            FilterChip(
                                                selected = isPicked,
                                                onClick = { selectedCategory = if (isPicked) null else disc.categoryName },
                                                label = { Text(disc.categoryName, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    Text("${disc.authorLogin} • ${disc.commentsCount} 条回复 • ${disc.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var replyText by remember(active.id) { mutableStateOf("") }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(active.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${active.authorLogin} • ${active.categoryName} • ${active.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (active.body.isNotBlank()) {
                    MarkdownText(markdown = active.body, modifier = Modifier.fillMaxWidth())
                }
                HorizontalDivider()
                Text("回复 (${state.comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    state.comments.forEach { c ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${c.authorLogin} • ${c.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                MarkdownText(markdown = c.body, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("发表回复（支持 Markdown）") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val content = replyText
                        replyText = ""
                        viewModel.addReply(content)
                    },
                    enabled = !state.isReplying && replyText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isReplying) "发送中…" else "发表回复")
                }
            }
        }
    }
}
