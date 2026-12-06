package starx.app.gitdesk.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
                    label = { Text("编辑") }
                )
                FilterChip(
                    selected = previewMode,
                    onClick = { previewMode = true },
                    label = { Text("预览") }
                )
            }
        }

        if (!previewMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val snippets = listOf(
                    "B" to "**粗体**",
                    "`Code`" to "`code`",
                    "```" to "\n```\n\n```\n",
                    "链接" to "[标题](https://)",
                    "清单" to "\n- [ ] ",
                    "引用" to "\n> "
                )
                snippets.forEach { (btnLabel, snippet) ->
                    TextButton(
                        onClick = { onValueChange(value + snippet) }
                    ) {
                        Text(btnLabel, style = MaterialTheme.typography.labelMedium)
                    }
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
                        text = "暂无预览内容",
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
