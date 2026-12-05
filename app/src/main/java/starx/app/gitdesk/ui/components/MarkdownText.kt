package starx.app.gitdesk.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blocks = remember(markdown) { parseBlocks(markdown) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant),
                        style = style,
                        fontWeight = FontWeight.Bold
                    )
                    if (block.level <= 2) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                is MdBlock.CodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        )
                    }
                }
                is MdBlock.Quote -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is MdBlock.Divider -> {
                    HorizontalDivider(thickness = 1.dp)
                }
                is MdBlock.ListItem -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${block.bullet} ",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val annotated = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant)
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = annotated,
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                            onClick = { offset ->
                                annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it.item))) }
                                }
                            }
                        )
                    }
                }
                is MdBlock.Paragraph -> {
                    val annotated = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant)
                    @Suppress("DEPRECATION")
                    ClickableText(
                        text = annotated,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        ),
                        onClick = { offset ->
                            annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it.item))) }
                            }
                        }
                    )
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(val bullet: String, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data object Divider : MdBlock
}

private fun parseBlocks(md: String): List<MdBlock> {
    val lines = md.lines()
    val result = mutableListOf<MdBlock>()
    var i = 0
    val paraBuf = mutableListOf<String>()

    fun flushParagraph() {
        if (paraBuf.isNotEmpty()) {
            val joined = paraBuf.joinToString(" ").trim()
            if (joined.isNotEmpty()) result.add(MdBlock.Paragraph(joined))
            paraBuf.clear()
        }
    }

    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            result.add(MdBlock.CodeBlock(codeLines.joinToString("\n")))
            i++
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        if (trimmed.startsWith("<") && trimmed.endsWith(">")) {
            // Skip raw HTML tags like <p align="center"> or <img> badges
            i++
            continue
        }

        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            result.add(MdBlock.Divider)
            i++
            continue
        }

        val headingMatch = Regex("^(#{1,6})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        if (trimmed.startsWith("> ")) {
            flushParagraph()
            result.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
            i++
            continue
        }

        val ulMatch = Regex("^[-*+]\\s+(.+)$").find(trimmed)
        if (ulMatch != null) {
            flushParagraph()
            result.add(MdBlock.ListItem("•", ulMatch.groupValues[1]))
            i++
            continue
        }

        val olMatch = Regex("^(\\d+\\.)\\s+(.+)$").find(trimmed)
        if (olMatch != null) {
            flushParagraph()
            result.add(MdBlock.ListItem(olMatch.groupValues[1], olMatch.groupValues[2]))
            i++
            continue
        }

        paraBuf.add(trimmed)
        i++
    }
    flushParagraph()
    return result
}

private val inlineRegex = Regex(
    """(!?\[[^\]]*\]\([^)]+\)|`[^`]+`|\*\*[^*]+\*\*|\*[^*]+\*)"""
)

private fun parseInline(
    text: String,
    linkColor: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color
): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        for (match in inlineRegex.findAll(text)) {
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("![") -> {
                    val alt = token.substringAfter("![").substringBefore("]")
                    if (alt.isNotBlank()) append("[$alt]")
                }
                token.startsWith("[") -> {
                    val label = token.substringAfter("[").substringBefore("]")
                    val url = token.substringAfter("](").substringBeforeLast(")")
                    val start = length
                    append(label)
                    addStyle(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        start,
                        length
                    )
                    addStringAnnotation("URL", url, start, length)
                }
                token.startsWith("`") -> {
                    val code = token.removeSurrounding("`")
                    val start = length
                    append(" $code ")
                    addStyle(
                        SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg.copy(alpha = 0.7f)),
                        start,
                        length
                    )
                }
                token.startsWith("**") -> {
                    val inner = token.removeSurrounding("**")
                    val start = length
                    append(inner)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                }
                token.startsWith("*") -> {
                    val inner = token.removeSurrounding("*")
                    val start = length
                    append(inner)
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
