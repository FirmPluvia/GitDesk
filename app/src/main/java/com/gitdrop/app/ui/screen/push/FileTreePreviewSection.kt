package com.gitdrop.app.ui.screen.push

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gitdrop.app.domain.model.PreparedWorkspace

@Composable
fun FileTreePreviewSection(
    workspace: PreparedWorkspace,
    onToggleStripRoot: (Boolean) -> Unit,
    onToggleGitignore: (Boolean) -> Unit,
    onToggleDefaultExcludes: (Boolean) -> Unit,
    onCustomExcludesChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Stats Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "来源: ${workspace.sourceName} (${workspace.sourceType.label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("待推送: ${workspace.includedFiles.size} 个", style = MaterialTheme.typography.bodySmall)
                    Text("已排除: ${workspace.excludedFiles.size} 个", style = MaterialTheme.typography.bodySmall)
                    Text("总大小: ${formatBytes(workspace.totalIncludedBytes)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Oversized (>100MB) warning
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
                        text = "已拦截 ${workspace.oversizedFiles.size} 个超过 GitHub 单文件 100MB 限制的文件，上传时将自动跳过。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Preprocessing rules
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("预处理与排除规则", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

                if (workspace.canStripRootFolder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("去除顶层冗余文件夹", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "剥离顶层目录 "${workspace.detectedRootFolderName}/"",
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
                    Text("应用 .gitignore 规则", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = workspace.applyGitignore, onCheckedChange = onToggleGitignore)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("默认排除常见缓存", style = MaterialTheme.typography.bodyMedium)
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
                    label = { Text("自定义排除规则（逗号分隔）") },
                    placeholder = { Text("例如: *.log, dist/, *.tmp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // File tree preview list (showing up to 200 entries for smooth scrolling inside Column)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "目录树预览 (${workspace.processedFiles.size} 项)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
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
                                entry.isOversized -> ">100MB 已拦截"
                                entry.isExcluded -> entry.excludeReason ?: "已排除"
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
                        text = "… 还有 ${workspace.processedFiles.size - 200} 个文件未展开显示",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
