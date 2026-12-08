package starx.app.gitdesk.ui.components

import starx.app.gitdesk.ui.i18n.LocalStrings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun MarkdownEditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 4,
    maxLines: Int = 8
) {
    val _i18n = LocalStrings.current
    var previewMode by remember { mutableStateOf(false) }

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
                    label = { Text(_i18n.t("编辑")) }
                )
                FilterChip(
                    selected = previewMode,
                    onClick = { previewMode = true },
                    label = { Text(_i18n.t("预览")) }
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
                val snippets = listOf(
                    "H2" to "\n## ",
                    "B" to _i18n.t("**粗体**"),
                    "I" to _i18n.t("*斜体*"),
                    "`Code`" to "`code`",
                    _i18n.t("代码块") to "\n```\n\n```\n",
                    _i18n.t("清单") to "\n- [ ] ",
                    _i18n.t("引用") to "\n> ",
                    _i18n.t("链接") to _i18n.t("[标题](https://)"),
                    _i18n.t("表格") to _i18n.t("\n| 列1 | 列2 |\n| --- | --- |\n| 内容 | 内容 |\n"),
                    _i18n.t("折叠块") to _i18n.t("\n<details>\n<summary>点击展开</summary>\n\n</details>\n")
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
                        text = _i18n.t("暂无预览内容"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MarkdownText(markdown = value, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
