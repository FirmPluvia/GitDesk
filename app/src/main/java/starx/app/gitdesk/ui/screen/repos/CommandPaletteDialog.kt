package starx.app.gitdesk.ui.screen.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.ui.i18n.LocalStrings

private data class PaletteAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun CommandPaletteDialog(
    repos: List<GitHubRepo>,
    onOpenRepo: (owner: String, repoName: String, initialTab: RepoTabId) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOrganizations: () -> Unit,
    onCreateRepo: () -> Unit,
    onRefreshRepos: () -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var query by remember { mutableStateOf("") }

    val directTarget = remember(query) {
        CommandPaletteEngine.parseDirectTarget(query)
    }

    val quickActions = remember(onOpenDashboard, onOpenNotifications, onOpenOrganizations, onCreateRepo, onRefreshRepos) {
        listOf(
            PaletteAction(
                id = "dashboard",
                title = _i18n.t("打开个人工作台", "Open My Dashboard"),
                subtitle = _i18n.t("待办 Issue、待 Review PR 与 @提及我", "Assigned issues, review requests & @mentions"),
                keywords = "dashboard workbench todo review mention 工作台 待办 提及",
                icon = Icons.Default.Dashboard,
                onClick = { onDismiss(); onOpenDashboard() }
            ),
            PaletteAction(
                id = "notifications",
                title = _i18n.t("通知中心", "Notifications Inbox"),
                subtitle = _i18n.t("查看未读与全部 GitHub 通知", "View unread and all GitHub notifications"),
                keywords = "notifications inbox unread 通知 收件箱 未读",
                icon = Icons.Default.Notifications,
                onClick = { onDismiss(); onOpenNotifications() }
            ),
            PaletteAction(
                id = "orgs",
                title = _i18n.t("我的组织", "My Organizations"),
                subtitle = _i18n.t("浏览已加入的组织与团队仓库", "Browse joined organizations and repos"),
                keywords = "organizations org team 组织 团队",
                icon = Icons.Default.Groups,
                onClick = { onDismiss(); onOpenOrganizations() }
            ),
            PaletteAction(
                id = "create_repo",
                title = _i18n.t("新建 GitHub 仓库", "Create New Repository"),
                subtitle = _i18n.t("快速创建公开或私有仓库", "Create a new public or private repo"),
                keywords = "create new repository repo 新建 创建 仓库",
                icon = Icons.Default.Add,
                onClick = { onDismiss(); onCreateRepo() }
            ),
            PaletteAction(
                id = "refresh",
                title = _i18n.t("刷新仓库列表", "Refresh Repositories"),
                subtitle = _i18n.t("同步最新仓库与 Star 状态", "Sync latest repositories and stars"),
                keywords = "refresh sync reload 刷新 同步",
                icon = Icons.Default.Refresh,
                onClick = { onDismiss(); onRefreshRepos() }
            )
        )
    }

    val matchedActions = remember(query, quickActions) {
        if (query.isBlank()) quickActions
        else quickActions
            .map { action ->
                val score = maxOf(
                    CommandPaletteEngine.fuzzyScore(query, action.title),
                    CommandPaletteEngine.fuzzyScore(query, action.keywords)
                )
                action to score
            }
            .filter { it.second >= 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    val matchedRepos = remember(query, repos) {
        val uniqueRepos = repos.distinctBy { it.fullName.lowercase() }
        if (query.isBlank()) uniqueRepos.take(6)
        else uniqueRepos
            .map { repo ->
                val score = maxOf(
                    CommandPaletteEngine.fuzzyScore(query, repo.name),
                    CommandPaletteEngine.fuzzyScore(query, repo.fullName),
                    repo.description?.let { CommandPaletteEngine.fuzzyScore(query, it) / 2 } ?: -1
                )
                repo to score
            }
            .filter { it.second >= 0 }
            .sortedByDescending { it.second }
            .take(12)
            .map { it.first }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = _i18n.t("快捷命令面板", "Command Palette"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            _i18n.t("搜仓库、命令，或输入 owner/repo、GitHub 链接...", "Search repos, commands, owner/repo or URL..."),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (directTarget != null) {
                        item(key = "direct_jump") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onOpenRepo(directTarget.owner, directTarget.repoName, directTarget.initialTab)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = _i18n.t("直达 ${directTarget.label}", "Jump to ${directTarget.label}"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = _i18n.t("直接打开目标仓库与对应模块", "Open repository and target section directly"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchedRepos.isNotEmpty()) {
                        item(key = "header_repos") {
                            Text(
                                text = _i18n.t("仓库快速跳转", "Repositories"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(matchedRepos, key = { "repo_${it.fullName}" }) { repo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onOpenRepo(repo.ownerLogin, repo.name, RepoTabId.OVERVIEW)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = repo.fullName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!repo.language.isNullOrBlank()) {
                                        Text(
                                            text = repo.language,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    QuickTabBadge("PR") {
                                        onDismiss()
                                        onOpenRepo(repo.ownerLogin, repo.name, RepoTabId.PULLS)
                                    }
                                    QuickTabBadge("CI") {
                                        onDismiss()
                                        onOpenRepo(repo.ownerLogin, repo.name, RepoTabId.ACTIONS)
                                    }
                                }
                            }
                        }
                    }

                    if (matchedActions.isNotEmpty()) {
                        if (matchedRepos.isNotEmpty() || directTarget != null) {
                            item(key = "divider_actions") {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                        item(key = "header_actions") {
                            Text(
                                text = _i18n.t("快捷命令", "Quick Commands"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        items(matchedActions, key = { "act_${it.id}" }) { action ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = action.onClick)
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = action.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (directTarget == null && matchedRepos.isEmpty() && matchedActions.isEmpty()) {
                        item(key = "empty_palette") {
                            Text(
                                text = _i18n.t("未找到匹配的仓库或命令，可直接输入 owner/repo 跳转。", "No matching repos or commands. Type owner/repo to jump directly."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(_i18n.t("关闭", "Close"))
            }
        }
    )
}

@Composable
private fun QuickTabBadge(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
