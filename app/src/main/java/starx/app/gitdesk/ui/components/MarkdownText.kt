package starx.app.gitdesk.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberParsedMarkdown(
    markdown: String,
    rawBaseUrl: String? = null,
    repoWebBaseUrl: String? = null
): Pair<List<MdBlock>, Boolean> {
    val fastBlocks = remember(markdown, rawBaseUrl, repoWebBaseUrl) {
        if (markdown.length <= 16_000) parseBlocks(markdown, rawBaseUrl, repoWebBaseUrl) else null
    }
    if (fastBlocks != null) return fastBlocks to false

    val asyncState by produceState<Pair<List<MdBlock>, Boolean>>(
        initialValue = emptyList<MdBlock>() to true,
        key1 = markdown,
        key2 = rawBaseUrl,
        key3 = repoWebBaseUrl
    ) {
        val parsed = withContext(Dispatchers.Default) {
            parseBlocks(markdown, rawBaseUrl, repoWebBaseUrl)
        }
        value = parsed to false
    }
    return asyncState
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    rawBaseUrl: String? = null,
    repoWebBaseUrl: String? = null
) {
    val (blocks, isParsing) = rememberParsedMarkdown(markdown, rawBaseUrl, repoWebBaseUrl)
    if (isParsing) {
        Box(modifier = modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Table -> MarkdownTable(block = block, repoWebBaseUrl = repoWebBaseUrl)
                else -> MarkdownSimpleBlock(block = block, repoWebBaseUrl = repoWebBaseUrl)
            }
        }
    }
}

fun LazyListScope.markdownReadmeItems(
    blocks: List<MdBlock>,
    repoWebBaseUrl: String? = null
) {
    blocks.forEachIndexed { blockIdx, block ->
        when (block) {
            is MdBlock.Table -> {
                item(key = "tbl_hdr_$blockIdx") {
                    VirtualTableHeader(block = block, repoWebBaseUrl = repoWebBaseUrl)
                }
                itemsIndexed(
                    items = block.rows,
                    key = { rowIdx, _ -> "tbl_${blockIdx}_r_$rowIdx" }
                ) { rowIdx, row ->
                    VirtualTableRow(
                        block = block,
                        row = row,
                        rowIdx = rowIdx,
                        isLast = rowIdx == block.rows.lastIndex,
                        repoWebBaseUrl = repoWebBaseUrl
                    )
                }
                item(key = "tbl_sp_$blockIdx") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            else -> {
                item(key = "blk_$blockIdx") {
                    Box(modifier = Modifier.padding(bottom = 8.dp)) {
                        MarkdownSimpleBlock(block = block, repoWebBaseUrl = repoWebBaseUrl)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownSimpleBlock(
    block: MdBlock,
    repoWebBaseUrl: String?
) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    when (block) {
        is MdBlock.Heading -> {
            val style = when (block.level) {
                1 -> MaterialTheme.typography.titleLarge
                2 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = parseInline(block.text, primaryColor, codeBg, repoWebBaseUrl),
                    style = style,
                    fontWeight = FontWeight.Bold
                )
                if (block.level <= 2) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        is MdBlock.Image -> {
            val clickableMod = if (!block.linkUrl.isNullOrBlank()) {
                Modifier.clickable { openExternalUrl(context, block.linkUrl) }
            } else Modifier
            AsyncImage(
                model = block.url,
                contentDescription = block.alt.ifBlank { null },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .then(clickableMod)
            )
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
                        .background(primaryColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = parseInline(block.text, primaryColor, codeBg, repoWebBaseUrl),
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
                    color = primaryColor
                )
                Text(
                    text = parseInline(block.text, primaryColor, codeBg, repoWebBaseUrl),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        is MdBlock.Paragraph -> {
            Text(
                text = parseInline(block.text, primaryColor, codeBg, repoWebBaseUrl),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 21.sp
                )
            )
        }
        is MdBlock.Table -> Unit
    }
}

@Composable
private fun rememberTableScrollState(tableId: Int): ScrollState {
    return remember(tableId) { ScrollState(0) }
}

@Composable
private fun VirtualTableHeader(
    block: MdBlock.Table,
    repoWebBaseUrl: String?
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val scrollState = rememberTableScrollState(block.tableId)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .width(block.totalWidthDp.dp)
                .border(1.dp, borderColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(headerBg)
            ) {
                for (colIdx in 0 until block.colCount) {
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
                            .width(block.colWidthsDp[colIdx].dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = parseInline(headerText, primaryColor, codeBg, repoWebBaseUrl),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualTableRow(
    block: MdBlock.Table,
    row: List<String>,
    rowIdx: Int,
    isLast: Boolean,
    repoWebBaseUrl: String?
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val scrollState = rememberTableScrollState(block.tableId)
    val rowShape = if (isLast) {
        RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .width(block.totalWidthDp.dp)
                .border(1.dp, borderColor, rowShape)
                .clip(rowShape)
        ) {
            val rowBg = if (rowIdx % 2 == 1) zebraBg else Color.Transparent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(rowBg)
            ) {
                for (colIdx in 0 until block.colCount) {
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
                            .width(block.colWidthsDp[colIdx].dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = parseInline(cellText, primaryColor, codeBg, repoWebBaseUrl),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    block: MdBlock.Table,
    repoWebBaseUrl: String?
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .width(block.totalWidthDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(headerBg)
            ) {
                for (colIdx in 0 until block.colCount) {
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
                            .width(block.colWidthsDp[colIdx].dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = parseInline(headerText, primaryColor, codeBg, repoWebBaseUrl),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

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
                    for (colIdx in 0 until block.colCount) {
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
                                .width(block.colWidthsDp[colIdx].dp)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = parseInline(cellText, primaryColor, codeBg, repoWebBaseUrl),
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

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Image(val alt: String, val url: String, val linkUrl: String? = null) : MdBlock
    data class Table(
        val tableId: Int,
        val headers: List<String>,
        val rows: List<List<String>>,
        val colCount: Int,
        val colWidthsDp: List<Float>,
        val totalWidthDp: Float
    ) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(val bullet: String, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data object Divider : MdBlock
}

private val mdLinkDisplayRegex = Regex("""!?\[([^\]]*)\]\([^)]+\)""")
private val mdBadgeLinkRegex = Regex("""^\[!\[([^\]]*)\]\(([^)\s]+)(?:\s+"[^"]*")?\)\]\(([^)\s]+)(?:\s+"[^"]*")?\)$""")
private val mdImageLineRegex = Regex("""^!\[([^\]]*)\]\(([^)\s]+)(?:\s+"[^"]*")?\)$""")
private val htmlImgRegex = Regex("""<img\s+[^>]*src=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
private val htmlAnchorRegex = Regex("""<a\s+[^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val htmlTagRegex = Regex("""</?(?:p|div|span|center|br|a|strong|em|b|i|details|summary|h[1-6]|sub|sup|hr)[^>]*>""", RegexOption.IGNORE_CASE)
private val tableSepRegex = Regex("""^\|?(\s*:?-{2,}:?\s*\|)+\s*:?-{2,}:?\s*\|?$""")
private val tableCellLinkSplitRegex = Regex("""\\\|""")

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}

private fun resolveImageUrl(rawUrl: String, rawBaseUrl: String?): String {
    val trimmed = rawUrl.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (rawBaseUrl.isNullOrBlank()) return trimmed
    val cleanRel = trimmed.removePrefix("./").removePrefix("/")
    return rawBaseUrl.trimEnd('/') + "/" + cleanRel
}

private fun resolveLinkUrl(rawUrl: String, repoWebBaseUrl: String?): String {
    val trimmed = rawUrl.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("mailto:")) {
        return trimmed
    }
    if (trimmed.startsWith("#")) {
        return if (!repoWebBaseUrl.isNullOrBlank()) {
            repoWebBaseUrl.substringBefore("/blob/").trimEnd('/') + trimmed
        } else trimmed
    }
    if (repoWebBaseUrl.isNullOrBlank()) return trimmed
    val cleanRel = trimmed.removePrefix("./").removePrefix("/")
    return repoWebBaseUrl.trimEnd('/') + "/" + cleanRel
}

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

private fun splitTableRow(line: String): List<String> {
    val escaped = line.trim().removePrefix("|").removeSuffix("|").replace("\\|", "\u0000")
    return escaped.split("|").map { it.replace("\u0000", "|").trim() }
}

private fun buildTableBlock(
    tableId: Int,
    headers: List<String>,
    rows: List<List<String>>
): MdBlock.Table {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val colWidthsDp = (0 until colCount).map { colIdx ->
        var maxUnits = estimateDisplayUnits(headers.getOrElse(colIdx) { "" })
        val sampleLimit = minOf(rows.size, 80)
        for (r in 0 until sampleLimit) {
            val units = estimateDisplayUnits(rows[r].getOrElse(colIdx) { "" })
            if (units > maxUnits) maxUnits = units
        }
        (maxUnits * 7.5f + 22f).coerceIn(72f, 200f)
    }
    val totalWidthDp = colWidthsDp.sum() + (colCount - 1).toFloat()
    return MdBlock.Table(
        tableId = tableId,
        headers = headers,
        rows = rows,
        colCount = colCount,
        colWidthsDp = colWidthsDp,
        totalWidthDp = totalWidthDp
    )
}

private fun parseBlocks(
    md: String,
    rawBaseUrl: String?,
    repoWebBaseUrl: String?
): List<MdBlock> {
    val lines = md.lines()
    val result = mutableListOf<MdBlock>()
    var i = 0
    var nextTableId = 0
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

        val badgeMatch = mdBadgeLinkRegex.find(trimmed)
        if (badgeMatch != null) {
            flushParagraph()
            result.add(
                MdBlock.Image(
                    alt = badgeMatch.groupValues[1],
                    url = resolveImageUrl(badgeMatch.groupValues[2], rawBaseUrl),
                    linkUrl = resolveLinkUrl(badgeMatch.groupValues[3], repoWebBaseUrl)
                )
            )
            i++
            continue
        }

        val mdImg = mdImageLineRegex.find(trimmed)
        if (mdImg != null) {
            flushParagraph()
            result.add(MdBlock.Image(mdImg.groupValues[1], resolveImageUrl(mdImg.groupValues[2], rawBaseUrl)))
            i++
            continue
        }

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
            result.add(buildTableBlock(nextTableId++, headers, rows))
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

        val withLinks = htmlAnchorRegex.replace(trimmed) { m ->
            val href = m.groupValues[1]
            val label = htmlTagRegex.replace(m.groupValues[2], "").trim().ifBlank { href }
            "[$label]($href)"
        }
        val cleaned = htmlTagRegex.replace(withLinks, "").trim()
        if (cleaned.isNotEmpty()) {
            paraBuf.add(cleaned)
        }
        i++
    }
    flushParagraph()
    return result
}

private val inlineRegex = Regex(
    """(\[!\[[^\]]*\]\([^)]+\)\]\([^)]+\)|!?\[[^\]]*\]\([^)]+\)|`[^`]+`|\*\*[^*]+\*\*|\*[^*]+\*|https?://[^\s<>()]+)"""
)

private fun parseInline(
    text: String,
    linkColor: Color,
    codeBg: Color,
    repoWebBaseUrl: String?
): AnnotatedString {
    val normalized = htmlAnchorRegex.replace(text) { m ->
        val href = m.groupValues[1]
        val label = htmlTagRegex.replace(m.groupValues[2], "").trim().ifBlank { href }
        "[$label]($href)"
    }
    val cleanText = htmlTagRegex.replace(normalized, "")
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    )

    return buildAnnotatedString {
        var cursor = 0
        for (match in inlineRegex.findAll(cleanText)) {
            if (match.range.first > cursor) {
                append(cleanText.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("[![") -> {
                    val alt = token.substringAfter("[![").substringBefore("]").ifBlank { "Badge" }
                    val rawLink = token.substringAfterLast("](").substringBeforeLast(")")
                    val url = resolveLinkUrl(rawLink, repoWebBaseUrl)
                    pushLink(LinkAnnotation.Url(url = url, styles = linkStyles))
                    append(alt)
                    pop()
                }
                token.startsWith("![") -> {
                    val alt = token.substringAfter("![").substringBefore("]")
                    if (alt.isNotBlank()) append("[$alt]")
                }
                token.startsWith("[") -> {
                    val label = token.substringAfter("[").substringBefore("]")
                    val rawUrl = token.substringAfter("](").substringBeforeLast(")").substringBefore(" \"").trim()
                    val url = resolveLinkUrl(rawUrl, repoWebBaseUrl)
                    pushLink(LinkAnnotation.Url(url = url, styles = linkStyles))
                    append(label)
                    pop()
                }
                token.startsWith("http://") || token.startsWith("https://") -> {
                    pushLink(LinkAnnotation.Url(url = token, styles = linkStyles))
                    append(token)
                    pop()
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
        if (cursor < cleanText.length) {
            append(cleanText.substring(cursor))
        }
    }
}
