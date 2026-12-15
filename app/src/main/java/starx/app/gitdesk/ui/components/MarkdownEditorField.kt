package starx.app.gitdesk.ui.components

import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun MarkdownEditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 4,
    maxLines: Int = 8,
    referenceItems: List<Pair<Int, String>> = emptyList()
) {
    val _i18n = LocalStrings.current
    var previewMode by remember { mutableStateOf(false) }
    var showRefPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !previewMode,
                    onClick = { previewMode = false },
                    label = { Text(_i18n.t("编辑", "Edit")) }
                )
                FilterChip(
                    selected = previewMode,
                    onClick = { previewMode = true },
                    label = { Text(_i18n.t("预览", "Preview")) }
                )
            }
            Text(
                text = _i18n.t("${value.length} 字", "${value.length} chars"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!previewMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (referenceItems.isNotEmpty()) {
                    AssistChip(
                        onClick = { showRefPicker = true },
                        modifier = Modifier.height(30.dp),
                        label = { Text(_i18n.t("# 引用", "# Ref"), style = MaterialTheme.typography.labelSmall) }
                    )
                }
                val snippets = listOf(
                    "H2" to "\n## ",
                    "B" to _i18n.t("**粗体**", "**bold**"),
                    "I" to _i18n.t("*斜体*", "*italic*"),
                    "`Code`" to "`code`",
                    _i18n.t("代码块", "Block") to "\n```\n\n```\n",
                    _i18n.t("清单", "Task") to "\n- [ ] ",
                    _i18n.t("引用", "Quote") to "\n> ",
                    _i18n.t("链接", "Link") to _i18n.t("[标题](https://)", "[title](https://)"),
                    _i18n.t("表格", "Table") to _i18n.t("\n| 列1 | 列2 |\n| --- | --- |\n| 内容 | 内容 |\n", "\n| Col1 | Col2 |\n| --- | --- |\n| Val | Val |\n"),
                    _i18n.t("折叠块", "Details") to _i18n.t("\n<details>\n<summary>点击展开</summary>\n\n</details>\n", "\n<details>\n<summary>Details</summary>\n\n</details>\n")
                )
                snippets.forEach { (btnLabel, snippet) ->
                    AssistChip(
                        onClick = { onValueChange(value + snippet) },
                        modifier = Modifier.height(30.dp),
                        label = { Text(btnLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                minLines = minLines,
                maxLines = maxLines,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 260.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                if (value.isBlank()) {
                    Text(
                        text = _i18n.t("暂无预览内容", "Nothing to preview"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MarkdownText(markdown = value, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showRefPicker) {
        AlertDialog(
            onDismissRequest = { showRefPicker = false },
            title = { Text(_i18n.t("快捷引用 Issue / PR", "Reference Issue / PR")) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    referenceItems.take(40).forEachIndexed { idx, (num, title) ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val prefix = if (value.isNotEmpty() && !value.endsWith(" ") && !value.endsWith("\n")) " " else ""
                                    onValueChange("$value$prefix#$num ")
                                    showRefPicker = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#$num",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRefPicker = false }) {
                    Text(_i18n.t("关闭", "Close"))
                }
            }
        )
    }
}
