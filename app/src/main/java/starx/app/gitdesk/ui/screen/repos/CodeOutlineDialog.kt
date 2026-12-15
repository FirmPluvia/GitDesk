package starx.app.gitdesk.ui.screen.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.ui.i18n.LocalStrings

@Composable
fun CodeOutlineDialog(
    fileName: String,
    content: String,
    onJumpToLine: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val allSymbols = remember(fileName, content) {
        CodeOutlineExtractor.extract(fileName, content)
    }
    var query by remember { mutableStateOf("") }
    val filtered = remember(allSymbols, query) {
        val q = query.trim()
        if (q.isEmpty()) allSymbols
        else allSymbols.filter { it.name.contains(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = _i18n.t(
                    "代码大纲 (${allSymbols.size})",
                    "Code Outline (${allSymbols.size})"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (allSymbols.isNotEmpty()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                _i18n.t("过滤函数、类或标题...", "Filter functions, classes or headings..."),
                                style = MaterialTheme.typography.bodySmall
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
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (allSymbols.isEmpty()) {
                            _i18n.t("当前文件未识别到类、函数或标题大纲。", "No classes, functions, or headings detected in this file.")
                        } else {
                            _i18n.t("没有匹配的符号", "No matching symbols")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filtered, key = { "${it.lineNumber}:${it.kind}:${it.name}" }) { sym ->
                            val (badgeBg, badgeFg) = when (sym.kind) {
                                CodeSymbolKind.CLASS -> Color(0x223B82F6) to Color(0xFF2563EB)
                                CodeSymbolKind.INTERFACE -> Color(0x228B5CF6) to Color(0xFF7C3AED)
                                CodeSymbolKind.OBJECT -> Color(0x22F59E0B) to Color(0xFFD97706)
                                CodeSymbolKind.FUNCTION -> Color(0x2210B981) to Color(0xFF059669)
                                CodeSymbolKind.HEADING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpToLine(sym.lineNumber) }
                                    .padding(
                                        start = (sym.depth.coerceAtMost(3) * 12).dp,
                                        end = 4.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = badgeBg
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sym.kind.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = sym.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = if (sym.kind == CodeSymbolKind.HEADING) FontFamily.Default else FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "L${sym.lineNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
