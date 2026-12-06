package starx.app.gitdesk.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    rawBaseUrl: String? = null
) {
    val context = LocalContext.current
    val blocks = remember(markdown, rawBaseUrl) { parseBlocks(markdown, rawBaseUrl) }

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
                is MdBlock.Image -> {
                    AsyncImage(
                        model = block.url,
                        contentDescription = block.alt.ifBlank { null },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                is MdBlock.Table -> {
                    MarkdownTable(block = block)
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .heightIn(min = 18.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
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
                is MdBlock.Paragraph -> {
                    val annotated = parseInline(block.text, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant)
                    @Suppress("DEPRECATION")
                    ClickableText(
                        text = annotated,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 21.sp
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

@Composable
private fun MarkdownTable(block: MdBlock.Table) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant

    val colCount = remember(block) {
        maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    }
    val colWidths: List<Dp> = remember(block, colCount) {
        (0 until colCount).map { colIdx ->
            var maxUnits = estimateDisplayUnits(block.headers.getOrElse(colIdx) { "" })
            block.rows.forEach { row ->
                val units = estimateDisplayUnits(row.getOrElse(colIdx) { "" })
                if (units > maxUnits) maxUnits = units
            }
            (maxUnits * 7.8f + 24f).coerceIn(76f, 220f).dp
        }
    }
    val totalWidth = remember(colWidths, colCount) {
        colWidths.fold(0.dp) { acc, w -> acc + w } + (colCount - 1).dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .width(totalWidth)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(headerBg)
            ) {
                for (colIdx in 0 until colCount) {
                    if (colIdx > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(borderColor)
                        )
                    }
                    val headerText = block.headers.getOrElse(colIdx) { "" }
                    Box(
                        modifier = Modifier
                            .width(colWidths[colIdx])
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = parseInline(headerText, primaryColor, codeBg),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Body rows
            block.rows.forEachIndexed { rowIdx, row ->
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = borderColor
                )
                val rowBg = if (rowIdx % 2 == 1) zebraBg else Color.Transparent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(rowBg)
                ) {
                    for (colIdx in 0 until colCount) {
                        if (colIdx > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(borderColor)
                            )
                        }
                        val cellText = row.getOrElse(colIdx) { "" }
                        Box(
                            modifier = Modifier
                                .width(colWidths[colIdx])
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = parseInline(cellText, primaryColor, codeBg),
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private val mdLinkDisplayRegex = Regex("""!?\[([^\]]*)\]\([^)]+\)""")

private fun estimateDisplayUnits(raw: String): Float {
    val visible = mdLinkDisplayRegex.replace(raw, "$1")
        .replace("`", "")
        .replace("**", "")
        .replace("*", "")
        .trim()
    var units = 0f
    for (ch in visible) {
        units += if (ch.code > 0x2E7F) 1.85f else 1.0f
    }
    return units.coerceAtLeast(3f)
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Image(val alt: String, val url: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(val bullet: String, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data object Divider : MdBlock
}

private val mdImageLineRegex = Regex("""^!\[([^\]]*)\]\(([^)\s]+)(?:\s+"[^"]*")?\)$""")
private val htmlImgRegex = Regex("""<img\s+[^>]*src=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
private val htmlTagRegex = Regex("""</?(?:p|div|span|center|br|a|strong|em|b|i|details|summary|h[1-6]|sub|sup|hr)[^>]*>""", RegexOption.IGNORE_CASE)
private val tableSepRegex = Regex("""^\|?(\s*:?-{2,}:?\s*\|)+\s*:?-{2,}:?\s*\|?$""")

private fun resolveImageUrl(rawUrl: String, rawBaseUrl: String?): String {
    val trimmed = rawUrl.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (rawBaseUrl.isNullOrBlank()) return trimmed
    val cleanRel = trimmed.removePrefix("./").removePrefix("/")
    return rawBaseUrl.trimEnd('/') + "/" + cleanRel
}

private fun splitTableRow(line: String): List<String> {
    val escaped = line.trim().removePrefix("|").removeSuffix("|").replace("\\|", "\u0000")
    return escaped.split("|").map { it.replace("\u0000", "|").trim() }
}

private fun parseBlocks(md: String, rawBaseUrl: String?): List<MdBlock> {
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

        // Markdown standalone image
        val mdImg = mdImageLineRegex.find(trimmed)
        if (mdImg != null) {
            flushParagraph()
            result.add(MdBlock.Image(mdImg.groupValues[1], resolveImageUrl(mdImg.groupValues[2], rawBaseUrl)))
            i++
            continue
        }

        // HTML <img> tags
        val htmlImgs = htmlImgRegex.findAll(trimmed).toList()
        if (htmlImgs.isNotEmpty()) {
            flushParagraph()
            htmlImgs.forEach { m ->
                result.add(MdBlock.Image("", resolveImageUrl(m.groupValues[1], rawBaseUrl)))
            }
            val leftover = htmlTagRegex.replace(htmlImgRegex.replace(trimmed, ""), "").trim()
            if (leftover.isNotEmpty()) paraBuf.add(leftover)
            i++
            continue
        }

        // Markdown Table
        if (trimmed.contains("|") && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
            flushParagraph()
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|") && lines[i].trim().isNotEmpty()) {
                rows.add(splitTableRow(lines[i]))
                i++
            }
            result.add(MdBlock.Table(headers, rows))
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

        // Strip wrapper HTML tags while keeping inner text
        val cleaned = htmlTagRegex.replace(trimmed, "").trim()
        if (cleaned.isNotEmpty()) {
            paraBuf.add(cleaned)
        }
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
