package starx.app.gitdesk.ui.screen.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun CodeBreadcrumbBar(
    currentPath: String,
    onNavigate: (String) -> Unit
) {
    val parts = currentPath.split("/").filter { it.isNotEmpty() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "root",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickable { onNavigate("") }
                .padding(horizontal = 4.dp)
        )
        var accum = ""
        parts.forEach { part ->
            accum = if (accum.isEmpty()) part else "$accum/$part"
            val target = accum
            Text(" / ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = part,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onNavigate(target) }
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

internal fun buildSimpleLineDiff(original: String, edited: String): List<Pair<Char, String>> {
    val oldLines = original.lines()
    val newLines = edited.lines()
    val result = mutableListOf<Pair<Char, String>>()
    val maxLen = maxOf(oldLines.size, newLines.size)
    for (i in 0 until maxLen) {
        val o = oldLines.getOrNull(i)
        val n = newLines.getOrNull(i)
        when {
            o == n -> if (o != null && (i > 0 && oldLines.getOrNull(i - 1) != newLines.getOrNull(i - 1) || i + 1 < maxLen && oldLines.getOrNull(i + 1) != newLines.getOrNull(i + 1))) {
                result.add(' ' to o)
            }
            o != null && n != null -> {
                result.add('-' to o)
                result.add('+' to n)
            }
            o != null -> result.add('-' to o)
            n != null -> result.add('+' to n)
        }
    }
    return result
}
