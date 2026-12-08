package starx.app.gitdesk.ui.screen.explore

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import starx.app.gitdesk.domain.model.ContributionDay
import starx.app.gitdesk.domain.model.ExploreUserItem
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.GitHubUserProfile
import starx.app.gitdesk.domain.repository.GitHubRepository
import javax.inject.Inject

data class UserProfileUiState(
    val username: String = "",
    val profile: GitHubUserProfile? = null,
    val isFollowing: Boolean = false,
    val isTogglingFollow: Boolean = false,
    val repos: List<GitHubRepo> = emptyList(),
    val followers: List<ExploreUserItem> = emptyList(),
    val following: List<ExploreUserItem> = emptyList(),
    val heatmap: List<ContributionDay> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserProfileUiState())
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    fun loadUser(username: String) {
        _uiState.value = UserProfileUiState(username = username, isLoading = true)
        viewModelScope.launch {
            val profileRes = gitHubRepository.getUserProfile(username)
            val isFollow = gitHubRepository.isFollowingUser(username)
            val repos = gitHubRepository.listUserPublicRepos(username).getOrDefault(emptyList())
            val followers = gitHubRepository.listUserFollowers(username).getOrDefault(emptyList())
            val following = gitHubRepository.listUserFollowing(username).getOrDefault(emptyList())
            val heatmap = gitHubRepository.getUserContributionHeatmap(username).getOrDefault(emptyList())
            profileRes.fold(
                onSuccess = { p ->
                    _uiState.update {
                        it.copy(
                            profile = p,
                            isFollowing = isFollow,
                            repos = repos,
                            followers = followers,
                            following = following,
                            heatmap = heatmap,
                            isLoading = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            repos = repos,
                            isLoading = false,
                            errorMessage = e.message ?: I18nCatalog.t("加载用户主页失败", "Failed to load profile")
                        )
                    }
                }
            )
        }
    }

    fun toggleFollow() {
        val s = _uiState.value
        if (s.username.isBlank() || s.isTogglingFollow) return
        val next = !s.isFollowing
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingFollow = true, errorMessage = null) }
            gitHubRepository.setFollowUser(s.username, next).fold(
                onSuccess = {
                    _uiState.update { st ->
                        st.copy(
                            isFollowing = next,
                            isTogglingFollow = false,
                            profile = st.profile?.copy(
                                followers = (st.profile.followers + if (next) 1 else -1).coerceAtLeast(0)
                            )
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isTogglingFollow = false, errorMessage = e.message ?: I18nCatalog.t("操作失败", "Action failed")) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileSheet(
    viewModel: UserProfileViewModel,
    onOpenRepo: (GitHubRepo) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by remember(state.username) { mutableIntStateOf(0) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = state.profile?.login ?: state.username,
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
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${state.username}"))
                            )
                        }
                    }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = _i18n.t("在浏览器打开"))
                    }
                }
            )

            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.isLoading && state.profile == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.errorMessage != null) {
                        item {
                            Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    state.profile?.let { profile ->
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AsyncImage(
                                            model = profile.avatarUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = profile.name.ifBlank { profile.login },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "@${profile.login}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = _i18n.t("关注者 ${profile.followers} • 关注中 ${profile.following} • 仓库 ${profile.publicRepos}", "Followers ${profile.followers} • Following ${profile.following} • Repos ${profile.publicRepos}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    if (profile.bio.isNotBlank()) {
                                        Text(profile.bio, style = MaterialTheme.typography.bodySmall)
                                    }

                                    if (profile.company.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(profile.company, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (profile.location.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(profile.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (profile.blog.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.clickable {
                                                val url = if (profile.blog.startsWith("http")) profile.blog else "https://${profile.blog}"
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            }
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text(profile.blog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    if (state.isFollowing) {
                                        OutlinedButton(
                                            onClick = viewModel::toggleFollow,
                                            enabled = !state.isTogglingFollow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(_i18n.t("已关注（点击取消）"))
                                        }
                                    } else {
                                        Button(
                                            onClick = viewModel::toggleFollow,
                                            enabled = !state.isTogglingFollow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(_i18n.t("关注 (Follow)"))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 12-week Contribution Heatmap
                    if (state.heatmap.isNotEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val totalEvents = remember(state.heatmap) { state.heatmap.sumOf { it.count } }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(_i18n.t("近 12 周公开活跃度"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(_i18n.t("$totalEvents 次事件", "$totalEvents events"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    val weeks = remember(state.heatmap) { state.heatmap.chunked(7) }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        weeks.forEach { week ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                week.forEach { day ->
                                                    val cellColor = when {
                                                        day.count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                                        day.count <= 2 -> Color(0xFF9BE9A8)
                                                        day.count <= 5 -> Color(0xFF40C463)
                                                        day.count <= 9 -> Color(0xFF30A14E)
                                                        else -> Color(0xFF216E39)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(cellColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tabs: Repos / Followers / Following
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf(_i18n.t("仓库 (${state.repos.size})", "Repos (${state.repos.size})"), _i18n.t("关注者 (${state.followers.size})", "Followers (${state.followers.size})"), _i18n.t("关注中 (${state.following.size})", "Following (${state.following.size})"))
                                .forEachIndexed { idx, label ->
                                    SegmentedButton(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        shape = SegmentedButtonDefaults.itemShape(idx, 3)
                                    ) {
                                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            if (state.repos.isEmpty()) {
                                item { Text(_i18n.t("暂无公开仓库"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                            } else {
                                items(state.repos, key = { it.id }) { repo ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onOpenRepo(repo)
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(repo.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            if (!repo.description.isNullOrBlank()) {
                                                Text(repo.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (!repo.language.isNullOrBlank()) {
                                                    Text(repo.language, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFE3B341), modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text("${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            items(state.followers, key = { it.id }) { u ->
                                SimpleUserRow(user = u, onClick = { viewModel.loadUser(u.login) })
                            }
                        }
                        else -> {
                            items(state.following, key = { it.id }) { u ->
                                SimpleUserRow(user = u, onClick = { viewModel.loadUser(u.login) })
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SimpleUserRow(
    user: ExploreUserItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = user.avatarUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(user.login, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
