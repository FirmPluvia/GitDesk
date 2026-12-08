package starx.app.gitdesk.ui.screen.repos

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import starx.app.gitdesk.domain.model.RepoDiscussionCategory
import starx.app.gitdesk.domain.model.RepoDiscussionComment
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.components.MarkdownEditorField
import starx.app.gitdesk.ui.components.MarkdownText
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import javax.inject.Inject

data class RepoDiscussionsUiState(
    val owner: String = "",
    val repo: String = "",
    val repositoryId: String = "",
    val categories: List<RepoDiscussionCategory> = emptyList(),
    val discussions: List<RepoDiscussion> = emptyList(),
    val endCursor: String? = null,
    val hasNextPage: Boolean = false,
    val selectedDiscussion: RepoDiscussion? = null,
    val comments: List<RepoDiscussionComment> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isCreating: Boolean = false,
    val isReplying: Boolean = false,
    val isUpdatingState: Boolean = false,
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
            gitHubRepository.listRepoDiscussionsPage(owner, repo, afterCursor = null).fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            repositoryId = page.repositoryId,
                            categories = page.categories,
                            discussions = page.discussions,
                            endCursor = page.endCursor,
                            hasNextPage = page.hasNextPage,
                            isLoading = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("获取 Discussions 失败", "Failed to load discussions")) }
                }
            )
        }
    }

    fun refresh() {
        val s = _uiState.value
        if (s.owner.isBlank() || s.repo.isBlank()) return
        openRepo(s.owner, s.repo)
    }

    fun loadMoreDiscussions() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasNextPage || s.endCursor.isNullOrBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            gitHubRepository.listRepoDiscussionsPage(s.owner, s.repo, afterCursor = s.endCursor).fold(
                onSuccess = { page ->
                    _uiState.update { cur ->
                        cur.copy(
                            discussions = (cur.discussions + page.discussions).distinctBy { it.id },
                            endCursor = page.endCursor,
                            hasNextPage = page.hasNextPage,
                            isLoadingMore = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoadingMore = false, errorMessage = e.message ?: I18nCatalog.t("加载更多失败", "Failed to load more")) }
                }
            )
        }
    }

    fun createDiscussion(
        categoryId: String,
        title: String,
        body: String,
        onCreated: () -> Unit = {}
    ) {
        val s = _uiState.value
        if (s.repositoryId.isBlank() || categoryId.isBlank() || title.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true, errorMessage = null) }
            gitHubRepository.createDiscussion(s.repositoryId, categoryId, title.trim(), body.trim()).fold(
                onSuccess = { created ->
                    _uiState.update { cur ->
                        cur.copy(
                            discussions = listOf(created) + cur.discussions,
                            isCreating = false
                        )
                    }
                    onCreated()
                    selectDiscussion(created)
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isCreating = false, errorMessage = e.message ?: I18nCatalog.t("发布讨论失败", "Failed to publish discussion")) }
                }
            )
        }
    }

    fun selectDiscussion(discussion: RepoDiscussion) {
        val s = _uiState.value
        _uiState.update { it.copy(selectedDiscussion = discussion, comments = emptyList(), isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            gitHubRepository.listDiscussionComments(s.owner, s.repo, discussion.number).fold(
                onSuccess = { list -> _uiState.update { it.copy(comments = list, isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: I18nCatalog.t("获取评论失败", "Failed to load comments")) } }
            )
        }
    }

    fun backToList() {
        _uiState.update { it.copy(selectedDiscussion = null, comments = emptyList(), errorMessage = null) }
    }

    fun addReply(body: String, replyToCommentId: String? = null) {
        val disc = _uiState.value.selectedDiscussion ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isReplying = true, errorMessage = null) }
            gitHubRepository.addDiscussionComment(disc.id, body.trim(), replyToCommentId).fold(
                onSuccess = { comment ->
                    _uiState.update { cur ->
                        val updatedComments = if (replyToCommentId == null) {
                            cur.comments + comment
                        } else {
                            cur.comments.map { parent ->
                                if (parent.id == replyToCommentId) {
                                    parent.copy(replies = parent.replies + comment)
                                } else parent
                            }
                        }
                        val updatedDisc = disc.copy(commentsCount = disc.commentsCount + 1)
                        cur.copy(
                            comments = updatedComments,
                            selectedDiscussion = updatedDisc,
                            discussions = cur.discussions.map { if (it.id == updatedDisc.id) updatedDisc else it },
                            isReplying = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isReplying = false, errorMessage = e.message ?: I18nCatalog.t("发表回复失败", "Failed to post reply")) }
                }
            )
        }
    }

    fun toggleCommentAsAnswer(comment: RepoDiscussionComment) {
        val s = _uiState.value
        val disc = s.selectedDiscussion ?: return
        val nextIsAnswer = !comment.isAnswer
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingState = true, errorMessage = null) }
            gitHubRepository.markDiscussionCommentAsAnswer(comment.id, nextIsAnswer).fold(
                onSuccess = {
                    val updatedComments = s.comments.map { item ->
                        when {
                            item.id == comment.id -> item.copy(
                                isAnswer = nextIsAnswer,
                                viewerCanMarkAsAnswer = !nextIsAnswer,
                                viewerCanUnmarkAsAnswer = nextIsAnswer
                            )
                            nextIsAnswer && item.isAnswer -> item.copy(
                                isAnswer = false,
                                viewerCanMarkAsAnswer = true,
                                viewerCanUnmarkAsAnswer = false
                            )
                            else -> item
                        }
                    }
                    val updatedDisc = disc.copy(isAnswered = updatedComments.any { it.isAnswer })
                    _uiState.update { cur ->
                        cur.copy(
                            comments = updatedComments,
                            selectedDiscussion = updatedDisc,
                            discussions = cur.discussions.map { if (it.id == updatedDisc.id) updatedDisc else it },
                            isUpdatingState = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isUpdatingState = false, errorMessage = e.message ?: I18nCatalog.t("更新答案状态失败", "Failed to update answer status")) }
                }
            )
        }
    }

    fun toggleDiscussionClosed() {
        val disc = _uiState.value.selectedDiscussion ?: return
        val nextClosed = !disc.isClosed
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingState = true, errorMessage = null) }
            gitHubRepository.setDiscussionClosed(disc.id, nextClosed).fold(
                onSuccess = {
                    val updated = disc.copy(
                        isClosed = nextClosed,
                        viewerCanClose = !nextClosed,
                        viewerCanReopen = nextClosed
                    )
                    _uiState.update { cur ->
                        cur.copy(
                            selectedDiscussion = updated,
                            discussions = cur.discussions.map { if (it.id == updated.id) updated else it },
                            isUpdatingState = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isUpdatingState = false, errorMessage = e.message ?: I18nCatalog.t("更新讨论状态失败", "Failed to update discussion status")) }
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
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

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
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (state.selectedDiscussion != null) {
                    IconButton(onClick = viewModel::backToList) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocalStrings.current["common.back_list"])
                    }
                } else {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.close"])
                    }
                }
            },
            actions = {
                val active = state.selectedDiscussion
                if (active == null) {
                    if (state.repositoryId.isNotBlank() && state.categories.isNotEmpty()) {
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = _i18n.t("新建讨论"))
                        }
                    }
                    IconButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                        Icon(Icons.Default.Refresh, contentDescription = LocalStrings.current["common.refresh"])
                    }
                } else {
                    if (active.viewerCanClose || active.viewerCanReopen) {
                        TextButton(
                            onClick = viewModel::toggleDiscussionClosed,
                            enabled = !state.isUpdatingState
                        ) {
                            Text(if (active.isClosed) LocalStrings.current["disc.reopen"] else LocalStrings.current["disc.close"])
                        }
                    }
                    if (active.url.isNotBlank()) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(active.url)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = LocalStrings.current["common.open_browser"])
                        }
                    }
                }
            }
        )

        if (!state.errorMessage.isNullOrBlank()) {
            Text(
                text = state.errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        val active = state.selectedDiscussion
        if (active == null) {
            var selectedCategory by remember { mutableStateOf<String?>(null) }
            var searchQuery by remember { mutableStateOf("") }
            val availableCategories = remember(state.categories, state.discussions) {
                state.categories.map { it.name }.ifEmpty {
                    state.discussions.map { it.categoryName }.filter { it.isNotBlank() }.distinct()
                }
            }
            val displayedDiscussions = remember(state.discussions, selectedCategory, searchQuery) {
                val cat = selectedCategory
                val q = searchQuery.trim()
                state.discussions.filter { disc ->
                    val matchCat = cat.isNullOrBlank() || disc.categoryName.equals(cat, ignoreCase = true)
                    val matchQuery = q.isBlank() ||
                        disc.title.contains(q, ignoreCase = true) ||
                        disc.body.contains(q, ignoreCase = true) ||
                        disc.authorLogin.contains(q, ignoreCase = true)
                    matchCat && matchQuery
                }
            }

            when {
                state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.discussions.isEmpty() && state.categories.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(LocalStrings.current["disc.empty"], color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(LocalStrings.current["disc.search_hint"]) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.clear"])
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    if (availableCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(LocalStrings.current["disc.all"]) }
                            )
                            availableCategories.forEach { catName ->
                                val isPicked = selectedCategory.equals(catName, ignoreCase = true)
                                FilterChip(
                                    selected = isPicked,
                                    onClick = { selectedCategory = if (isPicked) null else catName },
                                    label = { Text(catName) }
                                )
                            }
                        }
                    }

                    if (displayedDiscussions.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(LocalStrings.current["disc.no_match"], color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (state.repositoryId.isNotBlank() && state.categories.isNotEmpty()) {
                                    OutlinedButton(onClick = { showCreateDialog = true }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(LocalStrings.current["disc.new"])
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(displayedDiscussions, key = { it.id }) { disc ->
                                Card(onClick = { viewModel.selectDiscussion(disc) }, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "#${disc.number} ${disc.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (disc.categoryName.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = disc.categoryName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (disc.isAnswered || disc.isClosed) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (disc.isAnswered) {
                                                    DiscussionStatusBadge(
                                                        text = LocalStrings.current["disc.answered"],
                                                        bgColor = Color(0xFF16A34A).copy(alpha = 0.14f),
                                                        contentColor = Color(0xFF16A34A)
                                                    )
                                                }
                                                if (disc.isClosed) {
                                                    DiscussionStatusBadge(
                                                        text = LocalStrings.current["disc.closed"],
                                                        bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${disc.authorLogin} • ${disc.commentsCount} ${LocalStrings.current["disc.replies_count"]} • ${disc.createdAt.take(10)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (state.hasNextPage) {
                                item(key = "disc_load_more") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = viewModel::loadMoreDiscussions,
                                            enabled = !state.isLoadingMore
                                        ) {
                                            if (state.isLoadingMore) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(LocalStrings.current["common.loading"])
                                            } else {
                                                Text(LocalStrings.current["disc.load_more"])
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var replyText by remember(active.id) { mutableStateOf("") }
            var replyingToComment by remember(active.id) { mutableStateOf<RepoDiscussionComment?>(null) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(active.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${active.authorLogin} • ${active.categoryName} • ${active.createdAt.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (active.isAnswered) {
                        DiscussionStatusBadge(
                            text = LocalStrings.current["disc.answered"],
                            bgColor = Color(0xFF16A34A).copy(alpha = 0.14f),
                            contentColor = Color(0xFF16A34A)
                        )
                    }
                    if (active.isClosed) {
                        DiscussionStatusBadge(
                            text = LocalStrings.current["disc.closed"],
                            bgColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (active.body.isNotBlank()) {
                    MarkdownText(markdown = active.body, modifier = Modifier.fillMaxWidth())
                }
                HorizontalDivider()
                Text("${LocalStrings.current["disc.reply"]} (${state.comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                } else if (state.comments.isEmpty()) {
                    Text(LocalStrings.current["disc.no_comments"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.comments.forEach { c ->
                        val cardBorder = if (c.isAnswer) BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.6f)) else null
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = cardBorder,
                            colors = if (c.isAnswer) {
                                CardDefaults.cardColors(containerColor = Color(0xFF16A34A).copy(alpha = 0.06f))
                            } else {
                                CardDefaults.cardColors()
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${c.authorLogin} • ${c.createdAt.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (c.isAnswer) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF16A34A),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = LocalStrings.current["disc.accepted_answer"],
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF16A34A),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                MarkdownText(markdown = c.body, modifier = Modifier.fillMaxWidth())
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (c.viewerCanMarkAsAnswer || c.viewerCanUnmarkAsAnswer) {
                                        TextButton(
                                            onClick = { viewModel.toggleCommentAsAnswer(c) },
                                            enabled = !state.isUpdatingState,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (c.isAnswer) LocalStrings.current["disc.unmark_answer"] else LocalStrings.current["disc.mark_answer"],
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { replyingToComment = c },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(LocalStrings.current["disc.reply"], style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (c.replies.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp)
                                    Column(
                                        modifier = Modifier.padding(start = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        c.replies.forEach { reply ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${reply.authorLogin} • ${reply.createdAt.take(10)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                MarkdownText(markdown = reply.body, modifier = Modifier.fillMaxWidth())
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                replyingToComment?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${LocalStrings.current["disc.replying_to"]} @${target.authorLogin}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            IconButton(
                                onClick = { replyingToComment = null },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = _i18n.t("取消回复"), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                MarkdownEditorField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = if (replyingToComment != null) "${LocalStrings.current["disc.reply"]} @${replyingToComment!!.authorLogin}" else LocalStrings.current["disc.reply_hint"],
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val content = replyText
                        val targetId = replyingToComment?.id
                        replyText = ""
                        replyingToComment = null
                        viewModel.addReply(content, targetId)
                    },
                    enabled = !state.isReplying && replyText.isNotBlank() && !active.isClosed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            active.isClosed -> LocalStrings.current["disc.is_closed_btn"]
                            state.isReplying -> LocalStrings.current["disc.sending"]
                            replyingToComment != null -> LocalStrings.current["disc.send_nested"]
                            else -> LocalStrings.current["disc.send_reply"]
                        }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var pickedCategoryId by remember(state.categories) {
            mutableStateOf(state.categories.firstOrNull()?.id.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { if (!state.isCreating) showCreateDialog = false },
            title = { Text(LocalStrings.current["disc.new"]) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.categories.isNotEmpty()) {
                        Text(LocalStrings.current["disc.pick_category"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.categories.forEach { cat ->
                                FilterChip(
                                    selected = pickedCategoryId == cat.id,
                                    onClick = { pickedCategoryId = cat.id },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(LocalStrings.current["disc.title_hint"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MarkdownEditorField(
                        value = body,
                        onValueChange = { body = it },
                        label = LocalStrings.current["disc.body_hint"],
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createDiscussion(pickedCategoryId, title, body) {
                            showCreateDialog = false
                        }
                    },
                    enabled = !state.isCreating && title.isNotBlank() && pickedCategoryId.isNotBlank()
                ) {
                    Text(if (state.isCreating) LocalStrings.current["disc.publishing"] else LocalStrings.current["disc.publish"])
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false },
                    enabled = !state.isCreating
                ) { Text(LocalStrings.current["common.cancel"]) }
            }
        )
    }
}

@Composable
private fun DiscussionStatusBadge(
    text: String,
    bgColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
