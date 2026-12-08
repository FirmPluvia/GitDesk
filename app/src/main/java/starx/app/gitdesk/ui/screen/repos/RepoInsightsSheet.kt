package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import starx.app.gitdesk.domain.model.RepoContributor
import starx.app.gitdesk.domain.model.RepoLanguageStat
import starx.app.gitdesk.domain.model.RepoWeeklyCommitStat
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import javax.inject.Inject

data class RepoInsightsUiState(
    val isLoading: Boolean = false,
    val languages: List<RepoLanguageStat> = emptyList(),
    val weeklyCommits: List<RepoWeeklyCommitStat> = emptyList(),
    val contributors: List<RepoContributor> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class RepoInsightsViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RepoInsightsUiState())
    val uiState: StateFlow<RepoInsightsUiState> = _uiState.asStateFlow()

    fun load(owner: String, repo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val langs = gitHubRepository.getRepoLanguages(owner, repo).getOrDefault(emptyList())
            val activity = gitHubRepository.getRepoCommitActivity(owner, repo).getOrDefault(emptyList())
            val contribs = gitHubRepository.listRepoContributors(owner, repo).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    isLoading = false,
                    languages = langs,
                    weeklyCommits = activity,
                    contributors = contribs
                )
            }
        }
    }
}

private fun languageColor(name: String): Color = when (name.lowercase()) {
    "kotlin" -> Color(0xFFA97BFF)
    "java" -> Color(0xFFB07219)
    "python" -> Color(0xFF3572A5)
    "typescript" -> Color(0xFF3178C6)
    "javascript" -> Color(0xFFF1E05A)
    "go" -> Color(0xFF00ADD8)
    "rust" -> Color(0xFFDEA584)
    "c++" -> Color(0xFFF34B7D)
    "c" -> Color(0xFF555555)
    "swift" -> Color(0xFFF05138)
    "dart" -> Color(0xFF00B4AB)
    "shell" -> Color(0xFF89E051)
    "html" -> Color(0xFFE34C26)
    "css" -> Color(0xFF563D7C)
    else -> Color(0xFF6E7781)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RepoInsightsSheet(
    owner: String,
    repoName: String,
    onDismiss: () -> Unit,
    viewModel: RepoInsightsViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(owner, repoName) {
        viewModel.load(owner, repoName)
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
                        Text(_i18n.t("仓库洞察 · Insights"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("$owner/$repoName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.load(owner, repoName) }) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Language breakdown
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(_i18n.t("语言占比"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (state.languages.isEmpty()) {
                                Text(_i18n.t("暂无语言统计数据"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                ) {
                                    state.languages.forEach { lang ->
                                        val w = lang.percentage.coerceAtLeast(1f)
                                        Box(
                                            modifier = Modifier
                                                .weight(w)
                                                .fillMaxHeight()
                                                .background(languageColor(lang.name))
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.languages.take(10).forEach { lang ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(languageColor(lang.name))
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "${lang.name} ${String.format("%.1f%%", lang.percentage)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Commit Activity (Last 16 weeks)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val recentWeeks = state.weeklyCommits.takeLast(16)
                            val totalRecent = recentWeeks.sumOf { it.total }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(_i18n.t("近 16 周提交活跃度"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "$totalRecent commits",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (recentWeeks.isEmpty()) {
                                Text(
                                    text = _i18n.t("GitHub 正在后台统计提交数据，请稍后点击右上角刷新"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val maxVal = (recentWeeks.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                                val barColor = MaterialTheme.colorScheme.primary
                                val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                ) {
                                    val count = recentWeeks.size
                                    val gap = 6.dp.toPx()
                                    val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
                                    recentWeeks.forEachIndexed { idx, week ->
                                        val ratio = week.total.toFloat() / maxVal.toFloat()
                                        val barH = if (week.total == 0) 6.dp.toPx() else (size.height * ratio).coerceAtLeast(10.dp.toPx())
                                        val x = idx * (barWidth + gap)
                                        val y = size.height - barH
                                        drawRoundRect(
                                            color = if (week.total == 0) emptyBarColor else barColor,
                                            topLeft = Offset(x, y),
                                            size = Size(barWidth, barH),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(_i18n.t("16 周前"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(_i18n.t("单周最高 $maxVal 次", "Peak $maxVal/wk"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(_i18n.t("本周"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // 3. Top Contributors
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(_i18n.t("Top 贡献者 (${state.contributors.size})", "Top Contributors (${state.contributors.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (state.contributors.isEmpty()) {
                                Text(_i18n.t("暂无贡献者数据"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                val topList = state.contributors.take(8)
                                val maxContrib = (topList.maxOfOrNull { it.contributions } ?: 1).coerceAtLeast(1)
                                topList.forEach { c ->
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(c.login, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text("${c.contributions} commits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (c.contributions.toFloat() / maxContrib.toFloat()).coerceIn(0.05f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
