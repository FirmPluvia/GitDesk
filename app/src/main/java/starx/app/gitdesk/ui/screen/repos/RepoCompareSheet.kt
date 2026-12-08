package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import starx.app.gitdesk.domain.model.RepoBranch
import starx.app.gitdesk.domain.model.RepoChangedFile
import starx.app.gitdesk.domain.model.RepoCompareResult
import starx.app.gitdesk.domain.model.RepoTag
import starx.app.gitdesk.ui.components.AppModalBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoCompareSheet(
    repoFullName: String,
    activeBranch: String,
    defaultBranch: String,
    branches: List<RepoBranch>,
    tags: List<RepoTag>,
    compareResult: RepoCompareResult?,
    isComparing: Boolean,
    errorMessage: String?,
    onCompare: (base: String, head: String) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val refOptions = remember(branches, tags, activeBranch, defaultBranch) {
        (branches.map { it.name } + tags.map { it.name } + listOf(defaultBranch, activeBranch))
            .filter { it.isNotBlank() }
            .distinct()
    }
    var baseRef by remember(defaultBranch, refOptions) {
        mutableStateOf(defaultBranch.ifBlank { refOptions.firstOrNull().orEmpty() })
    }
    var headRef by remember(activeBranch, refOptions) {
        mutableStateOf(
            if (activeBranch != baseRef) activeBranch
            else refOptions.firstOrNull { it != baseRef } ?: activeBranch
        )
    }
    var baseExpanded by remember { mutableStateOf(false) }
    var headExpanded by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            ),
            title = {
                Column {
                    Text(_i18n.t("分支 / Tag 对比"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(repoFullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { baseExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Base: $baseRef", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = baseExpanded, onDismissRequest = { baseExpanded = false }) {
                        refOptions.forEach { ref ->
                            DropdownMenuItem(text = { Text(ref) }, onClick = { baseRef = ref; baseExpanded = false })
                        }
                    }
                }
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { headExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Head: $headRef", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = headExpanded, onDismissRequest = { headExpanded = false }) {
                        refOptions.forEach { ref ->
                            DropdownMenuItem(text = { Text(ref) }, onClick = { headRef = ref; headExpanded = false })
                        }
                    }
                }
            }

            Button(
                onClick = { onCompare(baseRef, headRef) },
                enabled = !isComparing && baseRef.isNotBlank() && headRef.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isComparing) _i18n.t("对比中…") else _i18n.t("开始对比 ($baseRef ... $headRef)", "Compare ($baseRef ... $headRef)"))
            }

            if (isComparing) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (compareResult != null && !isComparing) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = _i18n.t("状态：${compareResult.status}（领先 ${compareResult.aheadBy} / 落后 ${compareResult.behindBy}）", "Status: ${compareResult.status} (ahead ${compareResult.aheadBy} / behind ${compareResult.behindBy})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = _i18n.t("共 ${compareResult.totalCommits} 次提交 • ${compareResult.files.size} 个变更文件", "${compareResult.totalCommits} commits • ${compareResult.files.size} changed files"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (compareResult.commits.isNotEmpty()) {
                    Text(_i18n.t("提交记录 (${compareResult.commits.size})", "Commits (${compareResult.commits.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    compareResult.commits.take(30).forEach { c ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.message.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(
                                    "${c.sha.take(7)} • ${c.authorName} • ${c.date.take(10)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (compareResult.files.isNotEmpty()) {
                    HorizontalDivider()
                    Text(_i18n.t("变更文件 (${compareResult.files.size})", "Changed Files (${compareResult.files.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    compareResult.files.forEach { file ->
                        CompareDiffCard(file = file)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareDiffCard(file: RepoChangedFile) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(enabled = !file.patch.isNullOrBlank()) { expanded = !expanded }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(file.filename, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.width(8.dp))
            Text("+${file.additions}/-${file.deletions}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
        }
        if (expanded && !file.patch.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                Column {
                    file.patch.lines().take(120).forEach { line ->
                        val bg = when {
                            line.startsWith("+") && !line.startsWith("+++") -> Color(0xFF2EA043).copy(alpha = 0.2f)
                            line.startsWith("-") && !line.startsWith("---") -> Color(0xFFF85149).copy(alpha = 0.2f)
                            else -> Color.Transparent
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            modifier = Modifier.background(bg)
                        )
                    }
                }
            }
        }
    }
}
