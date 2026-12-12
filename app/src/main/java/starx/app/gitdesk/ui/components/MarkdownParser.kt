package starx.app.gitdesk.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import starx.app.gitdesk.domain.model.RepoTabId

sealed interface MdBlock {
    data class Heading(
        val level: Int,
        val text: String,
        val anchorSlug: String = toHeadingSlug(text),
        val centered: Boolean = false
    ) : MdBlock
    data class Image(
        val alt: String,
        val url: String,
        val linkUrl: String? = null,
        val centered: Boolean = false
    ) : MdBlock
    data class BadgeRow(
        val items: List<Image>,
        val centered: Boolean = false
    ) : MdBlock
    data class Table(
        val tableId: Int,
        val headers: List<String>,
        val rows: List<List<String>>,
        val colCount: Int,
        val colWidthsDp: List<Float>,
        val totalWidthDp: Float
    ) : MdBlock
    data class CodeBlock(val code: String, val language: String = "") : MdBlock
    data class Details(val summary: String, val body: String) : MdBlock
    data class TaskItem(val checked: Boolean, val text: String, val indentLevel: Int = 0) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(val bullet: String, val text: String, val indentLevel: Int = 0) : MdBlock
    data class Paragraph(val text: String, val centered: Boolean = false) : MdBlock
    data object Divider : MdBlock
}

fun toHeadingSlug(rawHeading: String): String {
    val plain = mdLinkDisplayRegex.replace(rawHeading, "$1")
        .replace("`", "")
        .replace("**", "")
        .replace("*", "")
        .trim()
        .lowercase()
    val sb = StringBuilder()
    var lastWasDash = false
    for (ch in plain) {
        when {
            ch.isLetterOrDigit() || ch.code > 0x2E7F -> {
                sb.append(ch)
                lastWasDash = false
            }
            ch == ' ' || ch == '-' || ch == '_' -> {
                if (sb.isNotEmpty() && !lastWasDash) {
                    sb.append('-')
                    lastWasDash = true
                }
            }
        }
    }
    return sb.toString().trimEnd('-')
}

private fun isBadgeUrl(url: String): Boolean {
    val l = url.lowercase()
    return l.contains("shields.io") || l.contains("badge") || l.contains("badgen.net") ||
        l.contains("travis-ci") || l.contains("codecov.io") || l.contains("/actions/workflows/")
}

private const val BALANCED_URL_PATTERN = """(?:[^()\s]+|\([^()\s]*\))+"""
private val mdLinkDisplayRegex = Regex("""!?\[([^\]]*)\]\((?:[^()]+|\([^()]*\))+\)""")
private val mdBadgeLinkRegex = Regex("""^\[!\[([^\]]*)\]\(($BALANCED_URL_PATTERN)(?:\s+"[^"]*")?\)\]\(($BALANCED_URL_PATTERN)(?:\s+"[^"]*")?\)$""")
private val mdImageLineRegex = Regex("""^!\[([^\]]*)\]\(($BALANCED_URL_PATTERN)(?:\s+"[^"]*")?\)$""")
private val htmlImgRegex = Regex("""<img\s+[^>]*src=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
private val htmlAnchorRegex = Regex("""<a\s+[^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val htmlTagRegex = Regex("""</?(?:p|div|span|center|br|a|strong|em|b|i|details|summary|h[1-6]|sub|sup|hr)[^>]*>""", RegexOption.IGNORE_CASE)
private val alignCenterOpenRegex = Regex("""^<(?:div|p)\b[^>]*\balign\s*=\s*["']?center["']?[^>]*>|^<center\b[^>]*>""", RegexOption.IGNORE_CASE)
private val alignCenterCloseRegex = Regex("""^</(?:div|p|center)\s*>""", RegexOption.IGNORE_CASE)
private val tableSepRegex = Regex("""^\|?(\s*:?-{2,}:?\s*\|)+\s*:?-{2,}:?\s*\|?$""")
private val tableCellLinkSplitRegex = Regex("""\\\|""")

internal fun openExternalUrl(context: Context, url: String) {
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
        val maxColWidth = if (colCount <= 2) 280f else 240f
        (maxUnits * 7.5f + 22f).coerceIn(72f, maxColWidth)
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

internal fun parseBlocks(
    md: String,
    rawBaseUrl: String?,
    repoWebBaseUrl: String?
): List<MdBlock> {
    val lines = md.lines()
    val result = mutableListOf<MdBlock>()
    var i = 0
    var nextTableId = 0
    var alignCenterDepth = 0
    val paraBuf = mutableListOf<String>()
    val badgeBuf = mutableListOf<MdBlock.Image>()

    fun flushBadges() {
        if (badgeBuf.isNotEmpty()) {
            result.add(MdBlock.BadgeRow(badgeBuf.toList(), centered = alignCenterDepth > 0))
            badgeBuf.clear()
        }
    }

    fun flushParagraph() {
        flushBadges()
        if (paraBuf.isNotEmpty()) {
            val joined = paraBuf.joinToString(" ").trim()
            if (joined.isNotEmpty()) result.add(MdBlock.Paragraph(joined, centered = alignCenterDepth > 0))
            paraBuf.clear()
        }
    }

    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()
        val leadingSpaces = raw.takeWhile { it == ' ' || it == '\t' }.fold(0) { acc, ch -> acc + if (ch == '\t') 4 else 1 }
        val indentLevel = (leadingSpaces / 2).coerceIn(0, 4)

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim().substringBefore(" ")
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            result.add(MdBlock.CodeBlock(codeLines.joinToString("\n"), lang))
            i++
            continue
        }

        if (trimmed.startsWith("<details", ignoreCase = true)) {
            flushParagraph()
            val detailLines = mutableListOf<String>()
            var summary = ""
            if (trimmed.contains("</details>", ignoreCase = true)) {
                val sumMatch = Regex("""<summary[^>]*>(.*?)</summary>""", RegexOption.IGNORE_CASE).find(trimmed)
                summary = sumMatch?.groupValues?.get(1)?.let { htmlTagRegex.replace(it, "").trim() }.orEmpty()
                val body = trimmed.replace(Regex("""<details[^>]*>""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""</details>""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""<summary[^>]*>.*?</summary>""", RegexOption.IGNORE_CASE), "")
                    .trim()
                result.add(MdBlock.Details(summary, body))
                i++
                continue
            }
            i++
            while (i < lines.size && !lines[i].trim().startsWith("</details>", ignoreCase = true)) {
                val cur = lines[i].trim()
                val sumMatch = Regex("""<summary[^>]*>(.*?)</summary>""", RegexOption.IGNORE_CASE).find(cur)
                if (sumMatch != null && summary.isEmpty()) {
                    summary = htmlTagRegex.replace(sumMatch.groupValues[1], "").trim()
                } else if (!cur.startsWith("<summary", ignoreCase = true) && !cur.startsWith("</summary>", ignoreCase = true)) {
                    detailLines.add(lines[i])
                }
                i++
            }
            result.add(MdBlock.Details(summary, detailLines.joinToString("\n").trim()))
            i++
            continue
        }

        if (alignCenterOpenRegex.containsMatchIn(trimmed) &&
            htmlTagRegex.replace(trimmed, "").trim().isEmpty()
        ) {
            flushParagraph()
            if (!alignCenterCloseRegex.containsMatchIn(trimmed)) {
                alignCenterDepth++
            }
            i++
            continue
        }

        if (alignCenterCloseRegex.matches(trimmed)) {
            flushParagraph()
            if (alignCenterDepth > 0) alignCenterDepth--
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
            if (paraBuf.isNotEmpty()) flushParagraph()
            val img = MdBlock.Image(
                alt = badgeMatch.groupValues[1],
                url = resolveImageUrl(badgeMatch.groupValues[2], rawBaseUrl),
                linkUrl = resolveLinkUrl(badgeMatch.groupValues[3], repoWebBaseUrl),
                centered = alignCenterDepth > 0
            )
            badgeBuf.add(img)
            i++
            continue
        }

        val mdImg = mdImageLineRegex.find(trimmed)
        if (mdImg != null) {
            val resolved = resolveImageUrl(mdImg.groupValues[2], rawBaseUrl)
            if (isBadgeUrl(resolved)) {
                if (paraBuf.isNotEmpty()) flushParagraph()
                badgeBuf.add(MdBlock.Image(mdImg.groupValues[1], resolved, centered = alignCenterDepth > 0))
            } else {
                flushParagraph()
                result.add(MdBlock.Image(mdImg.groupValues[1], resolved, centered = alignCenterDepth > 0))
            }
            i++
            continue
        }

        val htmlImgs = htmlImgRegex.findAll(trimmed).toList()
        if (htmlImgs.isNotEmpty()) {
            val isCenteredLine = alignCenterDepth > 0 || alignCenterOpenRegex.containsMatchIn(trimmed)
            val resolvedImgs = htmlImgs.map { m ->
                MdBlock.Image("", resolveImageUrl(m.groupValues[1], rawBaseUrl), centered = isCenteredLine)
            }
            if (resolvedImgs.all { isBadgeUrl(it.url) }) {
                if (paraBuf.isNotEmpty()) flushParagraph()
                badgeBuf.addAll(resolvedImgs)
            } else {
                flushParagraph()
                result.addAll(resolvedImgs)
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
            val hText = headingMatch.groupValues[2]
            result.add(
                MdBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = hText,
                    anchorSlug = toHeadingSlug(hText),
                    centered = alignCenterDepth > 0
                )
            )
            i++
            continue
        }

        if (trimmed.startsWith("> ")) {
            flushParagraph()
            result.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
            i++
            continue
        }

        val taskMatch = Regex("""^[-*+]\s+\[([ xX])\]\s+(.+)$""").find(trimmed)
        if (taskMatch != null) {
            flushParagraph()
            val checked = taskMatch.groupValues[1].equals("x", ignoreCase = true)
            result.add(MdBlock.TaskItem(checked, taskMatch.groupValues[2], indentLevel = indentLevel))
            i++
            continue
        }

        val ulMatch = Regex("^[-*+]\\s+(.+)$").find(trimmed)
        if (ulMatch != null) {
            flushParagraph()
            val bullet = when (indentLevel) {
                0 -> "•"
                1 -> "◦"
                else -> "▪"
            }
            result.add(MdBlock.ListItem(bullet, ulMatch.groupValues[1], indentLevel = indentLevel))
            i++
            continue
        }

        val olMatch = Regex("^(\\d+\\.)\\s+(.+)$").find(trimmed)
        if (olMatch != null) {
            flushParagraph()
            result.add(MdBlock.ListItem(olMatch.groupValues[1], olMatch.groupValues[2], indentLevel = indentLevel))
            i++
            continue
        }

        flushBadges()
        val withLinks = htmlAnchorRegex.replace(trimmed) { m ->
            val href = m.groupValues[1]
            val label = htmlTagRegex.replace(m.groupValues[2], "").trim().ifBlank { href }
            "[$label]($href)"
        }
        val lineCenteredHere = alignCenterOpenRegex.containsMatchIn(trimmed) && alignCenterCloseRegex.containsMatchIn(trimmed)
        val cleaned = htmlTagRegex.replace(withLinks, "").trim()
        if (cleaned.isNotEmpty()) {
            if (lineCenteredHere && alignCenterDepth == 0) {
                flushParagraph()
                result.add(MdBlock.Paragraph(cleaned, centered = true))
            } else {
                paraBuf.add(cleaned)
            }
        }
        i++
    }
    flushParagraph()
    return result
}

private val inlineRegex = Regex(
    """(\[!\[[^\]]*\]\($BALANCED_URL_PATTERN\)\]\($BALANCED_URL_PATTERN\)|!?\[[^\]]*\]\($BALANCED_URL_PATTERN(?:\s+"[^"]*")?\)|`[^`]+`|\*\*[^*]+\*\*|~~[^~]+~~|\*[^*\n]+\*|https?://[^\s<>]+|(?<![A-Za-z0-9_#/])#\d{1,7}\b)"""
)

private fun AnnotatedString.Builder.pushResolvedLink(
    url: String,
    linkStyles: TextLinkStyles,
    onLinkClick: ((String) -> Boolean)?,
    onExternalFallback: ((String) -> Unit)?
) {
    if (onLinkClick != null) {
        pushLink(
            LinkAnnotation.Clickable(tag = url, styles = linkStyles) {
                if (!onLinkClick(url)) {
                    onExternalFallback?.invoke(url)
                }
            }
        )
    } else {
        pushLink(LinkAnnotation.Url(url = url, styles = linkStyles))
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    linkStyles: TextLinkStyles,
    codeBg: Color,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)?,
    onLinkClick: ((String) -> Boolean)?,
    onExternalFallback: ((String) -> Unit)?
) {
    var cursor = 0
    for (match in inlineRegex.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("[![") -> {
                val alt = token.substringAfter("[![").substringBefore("]").ifBlank { "Badge" }
                val rawLink = token.substringAfterLast("](").substringBeforeLast(")")
                val url = resolveLinkUrl(rawLink, repoWebBaseUrl)
                pushResolvedLink(url, linkStyles, onLinkClick, onExternalFallback)
                append(alt)
                pop()
            }
            token.startsWith("![") -> {
                val alt = token.substringAfter("![").substringBefore("]")
                if (alt.isNotBlank()) append("[$alt]")
            }
            token.startsWith("[") -> {
                val label = token.substringAfter("[").substringBefore("](")
                val rawUrl = token.substringAfter("](").substringBeforeLast(")").substringBefore(" \"").trim()
                if (rawUrl.startsWith("#") && onAnchorClick != null) {
                    val rawSlug = rawUrl.removePrefix("#")
                    val decodedSlug = runCatching {
                        java.net.URLDecoder.decode(rawSlug, "UTF-8")
                    }.getOrDefault(rawSlug).trim().lowercase()
                    pushLink(
                        LinkAnnotation.Clickable(tag = decodedSlug, styles = linkStyles) {
                            onAnchorClick(decodedSlug)
                        }
                    )
                    appendInlineMarkdown(label, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
                    pop()
                } else {
                    val url = resolveLinkUrl(rawUrl, repoWebBaseUrl)
                    pushResolvedLink(url, linkStyles, onLinkClick, onExternalFallback)
                    appendInlineMarkdown(label, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
                    pop()
                }
            }
            token.startsWith("http://") || token.startsWith("https://") -> {
                pushResolvedLink(token, linkStyles, onLinkClick, onExternalFallback)
                append(token)
                pop()
            }
            token.startsWith("#") && repoWebBaseUrl != null -> {
                val repoRoot = repoWebBaseUrl.substringBefore("/blob/").trimEnd('/')
                val issueUrl = "$repoRoot/issues/${token.removePrefix("#")}"
                pushResolvedLink(issueUrl, linkStyles, onLinkClick, onExternalFallback)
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
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                appendInlineMarkdown(inner, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
                pop()
            }
            token.startsWith("~~") -> {
                val inner = token.removeSurrounding("~~")
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                appendInlineMarkdown(inner, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
                pop()
            }
            token.startsWith("*") -> {
                val inner = token.removeSurrounding("*")
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                appendInlineMarkdown(inner, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
                pop()
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

internal fun parseInline(
    text: String,
    linkColor: Color,
    codeBg: Color,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null,
    onExternalFallback: ((String) -> Unit)? = null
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
        appendInlineMarkdown(cleanText, linkStyles, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, onExternalFallback)
    }
}

sealed interface RepoInAppTarget {
    data class Tab(val tab: RepoTabId) : RepoInAppTarget
    data class ReleaseTag(val tag: String) : RepoInAppTarget
    data class IssueDetail(val number: Int) : RepoInAppTarget
    data class PullRequestDetail(val number: Int) : RepoInAppTarget
    data object Discussions : RepoInAppTarget
    data class CodePath(val branch: String, val path: String, val isFile: Boolean) : RepoInAppTarget
    data class Commit(val sha: String) : RepoInAppTarget
    data class Compare(val base: String, val head: String) : RepoInAppTarget
    data class ExternalRepo(val owner: String, val repo: String, val tab: RepoTabId = RepoTabId.OVERVIEW) : RepoInAppTarget
    data class UserProfile(val username: String) : RepoInAppTarget
}

private val githubReservedRoots = setOf(
    "settings", "notifications", "explore", "login", "signup", "join",
    "search", "marketplace", "sponsors", "issues", "pulls", "topics",
    "trending", "orgs", "features", "pricing", "about", "enterprise",
    "collections", "events", "codespaces", "copilot", "security", "apps",
    "new", "gist", "stars"
)

fun parseRepoInAppTarget(
    url: String,
    owner: String,
    repoName: String,
    activeBranch: String
): RepoInAppTarget? {
    val parsed = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return null
    val host = parsed.host?.lowercase() ?: return null
    if (host != "github.com" && host != "www.github.com") return null
    val rawPath = parsed.path?.trimStart('/') ?: return null
    val segments = rawPath.split('/').filter { it.isNotEmpty() }
    if (segments.size < 2) return null
    if (!segments[0].equals(owner, ignoreCase = true) || !segments[1].removeSuffix(".git").equals(repoName, ignoreCase = true)) {
        return null
    }
    val rest = segments.drop(2)
    if (rest.isEmpty()) return RepoInAppTarget.Tab(RepoTabId.OVERVIEW)
    return when (rest[0].lowercase()) {
        "releases" -> {
            val sub = rest.getOrNull(1)
            when {
                sub.equals("download", ignoreCase = true) -> null
                sub.equals("tag", ignoreCase = true) && !rest.getOrNull(2).isNullOrBlank() -> {
                    val decodedTag = runCatching { java.net.URLDecoder.decode(rest[2], "UTF-8") }.getOrDefault(rest[2])
                    RepoInAppTarget.ReleaseTag(decodedTag)
                }
                else -> RepoInAppTarget.Tab(RepoTabId.RELEASES)
            }
        }
        "actions" -> RepoInAppTarget.Tab(RepoTabId.ACTIONS)
        "issues" -> {
            val num = rest.getOrNull(1)?.toIntOrNull()
            if (num != null) RepoInAppTarget.IssueDetail(num) else RepoInAppTarget.Tab(RepoTabId.ISSUES)
        }
        "pulls", "pull" -> {
            val num = rest.getOrNull(1)?.toIntOrNull()
            if (num != null) RepoInAppTarget.PullRequestDetail(num) else RepoInAppTarget.Tab(RepoTabId.PULL_REQUESTS)
        }
        "commits" -> RepoInAppTarget.Tab(RepoTabId.COMMITS)
        "commit" -> {
            val sha = rest.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return RepoInAppTarget.Tab(RepoTabId.COMMITS)
            RepoInAppTarget.Commit(sha)
        }
        "compare" -> {
            val spec = rest.drop(1).joinToString("/")
            val sep = if (spec.contains("...")) "..." else if (spec.contains("..")) ".." else return null
            val base = spec.substringBefore(sep).trim()
            val head = spec.substringAfter(sep).trim()
            if (base.isNotEmpty() && head.isNotEmpty()) RepoInAppTarget.Compare(base, head) else null
        }
        "discussions" -> RepoInAppTarget.Discussions
        "blob", "tree" -> {
            val isFile = rest[0].equals("blob", ignoreCase = true)
            if (rest.size < 2) return RepoInAppTarget.CodePath(activeBranch, "", false)
            val afterRefType = rest.drop(1).joinToString("/")
            val (branch, path) = if (afterRefType == activeBranch || afterRefType.startsWith("$activeBranch/")) {
                activeBranch to afterRefType.removePrefix(activeBranch).removePrefix("/")
            } else {
                rest[1] to rest.drop(2).joinToString("/")
            }
            val decodedPath = runCatching { java.net.URLDecoder.decode(path, "UTF-8") }.getOrDefault(path)
            RepoInAppTarget.CodePath(branch = branch, path = decodedPath, isFile = isFile && decodedPath.isNotEmpty())
        }
        else -> null
    }
}

fun parseGitHubInAppTarget(
    url: String,
    currentOwner: String,
    currentRepoName: String,
    activeBranch: String
): RepoInAppTarget? {
    parseRepoInAppTarget(url, currentOwner, currentRepoName, activeBranch)?.let { return it }
    val parsed = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return null
    val host = parsed.host?.lowercase() ?: return null
    if (host != "github.com" && host != "www.github.com") return null
    val rawPath = parsed.path?.trimStart('/') ?: return null
    val segments = rawPath.split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty()) return null
    val first = segments[0]
    if (first.lowercase() in githubReservedRoots) return null
    if (segments.size == 1) {
        return RepoInAppTarget.UserProfile(first)
    }
    val repoName = segments[1].removeSuffix(".git")
    if (repoName.isBlank()) return null
    val section = segments.getOrNull(2)?.lowercase()
    if (section == "releases" && segments.getOrNull(3).equals("download", ignoreCase = true)) return null
    if (section == "archive" || section == "raw" || section == "settings") return null
    val targetTab = when (section) {
        "releases" -> RepoTabId.RELEASES
        "actions" -> RepoTabId.ACTIONS
        "issues" -> RepoTabId.ISSUES
        "pulls", "pull" -> RepoTabId.PULL_REQUESTS
        "commits", "commit" -> RepoTabId.COMMITS
        else -> RepoTabId.OVERVIEW
    }
    return RepoInAppTarget.ExternalRepo(owner = first, repo = repoName, tab = targetTab)
}
