package starx.app.gitdesk.ui.screen.push

import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.PreparedWorkspace

@Composable
fun FileTreePreviewSection(
    workspace: PreparedWorkspace,
    onToggleStripRoot: (Boolean) -> Unit,
    onToggleGitignore: (Boolean) -> Unit,
    onToggleDefaultExcludes: (Boolean) -> Unit,
    onCustomExcludesChange: (String) -> Unit
) {
    val _i18n = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = _i18n.t("来源: ${workspace.sourceName} (${workspace.sourceType.label})", "Source: ${workspace.sourceName} (${_i18n.t(workspace.sourceType.label)})"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(_i18n.t("待推送: ${workspace.includedFiles.size} 个", "To push: ${workspace.includedFiles.size}"), style = MaterialTheme.typography.bodySmall)
                    Text(_i18n.t("已排除: ${workspace.excludedFiles.size} 个", "Excluded: ${workspace.excludedFiles.size}"), style = MaterialTheme.typography.bodySmall)
                    Text(_i18n.t("总大小: ${formatBytes(workspace.totalIncludedBytes)}", "Total size: ${formatBytes(workspace.totalIncludedBytes)}"), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (workspace.oversizedFiles.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = _i18n.t("已拦截 ${workspace.oversizedFiles.size} 个超过 GitHub 单文件 100MB 限制的文件，上传时将自动跳过。", "Blocked ${workspace.oversizedFiles.size} file(s) exceeding GitHub's 100MB limit; they will be skipped."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(_i18n.t("预处理与排除规则"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

                if (workspace.canStripRootFolder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(_i18n.t("去除顶层冗余文件夹"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                _i18n.t("剥离顶层目录 \"${workspace.detectedRootFolderName}/\"", "Strip top-level folder \"${workspace.detectedRootFolderName}/\""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = workspace.stripRootFolder,
                            onCheckedChange = onToggleStripRoot
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(_i18n.t("应用 .gitignore 规则"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = workspace.applyGitignore, onCheckedChange = onToggleGitignore)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("默认排除常见缓存"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            ".git/, build/, node_modules/, .DS_Store",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = workspace.useDefaultExcludes, onCheckedChange = onToggleDefaultExcludes)
                }

                OutlinedTextField(
                    value = workspace.customExcludesText,
                    onValueChange = onCustomExcludesChange,
                    label = { Text(_i18n.t("自定义排除规则（逗号分隔）")) },
                    placeholder = { Text(_i18n.t("例如: *.log, dist/, *.tmp")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        var isTreeExpanded by remember(workspace.sourceName) { mutableStateOf(false) }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isTreeExpanded = !isTreeExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = _i18n.t("目录树预览 (${workspace.processedFiles.size} 项)", "Tree Preview (${workspace.processedFiles.size} items)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isTreeExpanded) _i18n.t("点击收起文件列表", "Tap to collapse file list")
                            else _i18n.t("默认已折叠，点击展开查看文件明细", "Collapsed by default, tap to expand"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isTreeExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isTreeExpanded) _i18n.t("收起") else _i18n.t("展开"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = isTreeExpanded) {
                    Column {
                Spacer(modifier = Modifier.height(8.dp))
                workspace.processedFiles.take(200).forEachIndexed { idx, entry ->
                    if (idx > 0) HorizontalDivider(thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = when {
                                entry.isOversized -> MaterialTheme.colorScheme.error
                                entry.isExcluded -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = entry.relativePath,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (entry.isExcluded || entry.isOversized) TextDecoration.LineThrough else TextDecoration.None,
                            color = when {
                                entry.isOversized -> MaterialTheme.colorScheme.error
                                entry.isExcluded -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                entry.isOversized -> _i18n.t(">100MB 已拦截")
                                entry.isExcluded -> entry.excludeReason ?: _i18n.t("已排除")
                                else -> formatBytes(entry.sizeBytes)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.isOversized) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (workspace.processedFiles.size > 200) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = _i18n.t("… 还有 ${workspace.processedFiles.size - 200} 个文件未展开显示", "… ${workspace.processedFiles.size - 200} more files not shown"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                    }
                }
            }
        }
    }
}
