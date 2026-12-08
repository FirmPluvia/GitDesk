package starx.app.gitdesk.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.screen.repos.CodeHighlighter
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme

private const val DEFAULT_TABLE_PREVIEW_ROWS = 25
private const val TABLE_LOAD_MORE_STEP = 50

@Composable
fun rememberParsedMarkdown(
    markdown: String,
    rawBaseUrl: String? = null,
    repoWebBaseUrl: String? = null
): Pair<List<MdBlock>, Boolean> {
    val fastBlocks = remember(markdown, rawBaseUrl, repoWebBaseUrl) {
        if (markdown.length <= 4_000) parseBlocks(markdown, rawBaseUrl, repoWebBaseUrl) else null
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
    repoWebBaseUrl: String? = null,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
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
                is MdBlock.Table -> MarkdownTable(
                    block = block,
                    repoWebBaseUrl = repoWebBaseUrl,
                    onAnchorClick = onAnchorClick,
                    onLinkClick = onLinkClick
                )
                else -> MarkdownSimpleBlock(
                    block = block,
                    rawBaseUrl = rawBaseUrl,
                    repoWebBaseUrl = repoWebBaseUrl,
                    onAnchorClick = onAnchorClick,
                    onLinkClick = onLinkClick
                )
            }
        }
    }
}

fun LazyListScope.markdownReadmeItems(
    blocks: List<MdBlock>,
    rawBaseUrl: String? = null,
    repoWebBaseUrl: String? = null,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
) {
    blocks.forEachIndexed { blockIdx, block ->
        when (block) {
            is MdBlock.Table -> {
                item(key = "tbl_$blockIdx") {
                    MarkdownTable(
                        block = block,
                        repoWebBaseUrl = repoWebBaseUrl,
                        onAnchorClick = onAnchorClick,
                        onLinkClick = onLinkClick
                    )
                }
            }
            else -> {
                item(key = "blk_$blockIdx") {
                    MarkdownSimpleBlock(
                        block = block,
                        rawBaseUrl = rawBaseUrl,
                        repoWebBaseUrl = repoWebBaseUrl,
                        onAnchorClick = onAnchorClick,
                        onLinkClick = onLinkClick
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberInlineAnnotated(
    text: String,
    primaryColor: Color,
    codeBg: Color,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
): AnnotatedString {
    val context = LocalContext.current
    return remember(text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick, context) {
        parseInline(
            text = text,
            linkColor = primaryColor,
            codeBg = codeBg,
            repoWebBaseUrl = repoWebBaseUrl,
            onAnchorClick = onAnchorClick,
            onLinkClick = onLinkClick,
            onExternalFallback = { url -> openExternalUrl(context, url) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkdownSimpleBlock(
    block: MdBlock,
    rawBaseUrl: String?,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isDark = LocalIsDarkTheme.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    when (block) {
        is MdBlock.Heading -> {
            val style = when (block.level) {
                1 -> MaterialTheme.typography.titleLarge
                2 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (block.centered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = rememberInlineAnnotated(block.text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                    style = style,
                    fontWeight = FontWeight.Bold,
                    textAlign = if (block.centered) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
                if (block.level <= 2) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        is MdBlock.BadgeRow -> {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    6.dp,
                    if (block.centered) Alignment.CenterHorizontally else Alignment.Start
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                block.items.forEach { badge ->
                    val clickMod = if (!badge.linkUrl.isNullOrBlank()) {
                        Modifier.clickable {
                            if (onLinkClick?.invoke(badge.linkUrl) != true) {
                                openExternalUrl(context, badge.linkUrl)
                            }
                        }
                    } else Modifier
                    val isLikelySvg = remember(badge.url) {
                        val u = badge.url.lowercase()
                        u.contains("img.shields.io") || u.contains("badgen.net") || u.substringBefore('?').endsWith(".svg")
                    }
                    var imageFailed by remember(badge.url) { mutableStateOf(false) }
                    if (isLikelySvg || imageFailed) {
                        NativeShieldBadge(
                            badge = badge,
                            modifier = clickMod
                        )
                    } else {
                        AsyncImage(
                            model = badge.url,
                            contentDescription = badge.alt.ifBlank { null },
                            contentScale = ContentScale.Fit,
                            onError = { imageFailed = true },
                            modifier = Modifier
                                .heightIn(min = 18.dp, max = 26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .then(clickMod)
                        )
                    }
                }
            }
        }
        is MdBlock.Image -> {
            var showFullPreview by remember(block.url) { mutableStateOf(false) }
            val clickableMod = if (!block.linkUrl.isNullOrBlank()) {
                Modifier.clickable {
                    if (onLinkClick?.invoke(block.linkUrl) != true) {
                        openExternalUrl(context, block.linkUrl)
                    }
                }
            } else {
                Modifier.clickable { showFullPreview = true }
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = if (block.centered) Alignment.Center else Alignment.CenterStart
            ) {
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
            if (showFullPreview) {
                FullScreenImagePreviewSheet(
                    imageUrl = block.url,
                    alt = block.alt,
                    onDismiss = { showFullPreview = false }
                )
            }
        }
        is MdBlock.CodeBlock -> {
            if (block.language.equals("mermaid", ignoreCase = true)) {
                MermaidDiagramBlock(
                    code = block.code,
                    isDark = isDark,
                    primaryColor = primaryColor,
                    onCopy = { clipboard.setText(AnnotatedString(block.code)) }
                )
            } else {
                var copied by remember(block.code) { mutableStateOf(false) }
                val highlighted = remember(block.code, block.language, isDark) {
                    val hintFile = if (block.language.isNotBlank()) "snippet.${block.language}" else ""
                    CodeHighlighter.highlight(block.code, isDark, hintFile)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = block.language.ifBlank { "code" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(block.code))
                                copied = true
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = _i18n.t("复制代码块"),
                                tint = if (copied) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        )
                    }
                }
            }
        }
        is MdBlock.Details -> {
            var expanded by remember(block.summary) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = rememberInlineAnnotated(block.summary.ifBlank { _i18n.t("详情") }, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (expanded && block.body.isNotBlank()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    MarkdownText(
                        markdown = block.body,
                        rawBaseUrl = rawBaseUrl,
                        repoWebBaseUrl = repoWebBaseUrl,
                        onAnchorClick = onAnchorClick,
                        onLinkClick = onLinkClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
        is MdBlock.TaskItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (block.indentLevel * 16).dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (block.checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (block.checked) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Text(
                    text = rememberInlineAnnotated(block.text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (block.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                        lineHeight = 20.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        is MdBlock.Quote -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .heightIn(min = 18.dp)
                        .background(primaryColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = rememberInlineAnnotated(block.text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (block.indentLevel * 16).dp)
            ) {
                Text(
                    text = "${block.bullet} ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = rememberInlineAnnotated(block.text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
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
                text = rememberInlineAnnotated(block.text, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 21.sp
                ),
                textAlign = if (block.centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
        is MdBlock.Table -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenImagePreviewSheet(
    imageUrl: String,
    alt: String,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    var imgScale by remember(imageUrl) { mutableFloatStateOf(1f) }
    var imgOffset by remember(imageUrl) { mutableStateOf(Offset.Zero) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = alt.ifBlank { _i18n.t("图片预览") },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.close"])
                    }
                },
                actions = {
                    IconButton(onClick = { openExternalUrl(context, imageUrl) }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = _i18n.t("浏览器查看原图"))
                    }
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                    .pointerInput(imageUrl) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (imgScale * zoom).coerceIn(1f, 5f)
                            imgScale = nextScale
                            imgOffset = if (nextScale > 1f) imgOffset + pan else Offset.Zero
                        }
                    }
                    .pointerInput(imageUrl) {
                        detectTapGestures(onDoubleTap = {
                            if (imgScale > 1f) {
                                imgScale = 1f
                                imgOffset = Offset.Zero
                            } else {
                                imgScale = 2.5f
                            }
                        })
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = alt.ifBlank { null },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer(
                            scaleX = imgScale,
                            scaleY = imgScale,
                            translationX = imgOffset.x,
                            translationY = imgOffset.y
                        )
                )
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    block: MdBlock.Table,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
) {
    val totalRows = block.rows.size
    var visibleCount by remember(block.tableId, totalRows) {
        mutableIntStateOf(minOf(totalRows, DEFAULT_TABLE_PREVIEW_ROWS))
    }
    var showFullScreen by remember(block.tableId) { mutableStateOf(false) }

    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
    val footerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val _i18n = LocalStrings.current
    val showToolbar = totalRows > DEFAULT_TABLE_PREVIEW_ROWS || block.colCount >= 3

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val containerWidthDp = maxWidth.value
            val effectiveColWidths = remember(block.colWidthsDp, block.totalWidthDp, containerWidthDp) {
                val baseTotal = block.totalWidthDp
                val dividersWidth = (block.colCount - 1).coerceAtLeast(0).toFloat()
                val availableContentWidth = (containerWidthDp - dividersWidth).coerceAtLeast(0f)
                val baseContentSum = block.colWidthsDp.sum().coerceAtLeast(1f)
                if (baseTotal < containerWidthDp && availableContentWidth > baseContentSum) {
                    val extra = availableContentWidth - baseContentSum
                    block.colWidthsDp.map { w -> w + extra * (w / baseContentSum) }
                } else {
                    block.colWidthsDp
                }
            }
            val effectiveTotalWidthDp = (effectiveColWidths.sum() + (block.colCount - 1).coerceAtLeast(0)).coerceAtLeast(containerWidthDp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Column(modifier = Modifier.width(effectiveTotalWidthDp.dp)) {
                    MarkdownTableHeaderRow(
                        block = block,
                        colWidthsDp = effectiveColWidths,
                        borderColor = borderColor,
                        headerBg = headerBg,
                        primaryColor = primaryColor,
                        codeBg = codeBg,
                        repoWebBaseUrl = repoWebBaseUrl,
                        onAnchorClick = onAnchorClick,
                        onLinkClick = onLinkClick
                    )

                    val limit = visibleCount.coerceAtMost(totalRows)
                    for (rowIdx in 0 until limit) {
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            thickness = 1.dp,
                            color = borderColor
                        )
                        MarkdownTableDataRow(
                            block = block,
                            colWidthsDp = effectiveColWidths,
                            row = block.rows[rowIdx],
                            rowBg = if (rowIdx % 2 == 1) zebraBg else Color.Transparent,
                            borderColor = borderColor,
                            primaryColor = primaryColor,
                            codeBg = codeBg,
                            repoWebBaseUrl = repoWebBaseUrl,
                            onAnchorClick = onAnchorClick
                        )
                    }
                }
            }
        }

        if (showToolbar) {
            HorizontalDivider(thickness = 1.dp, color = borderColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(footerBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (visibleCount < totalRows) {
                        _i18n.t("已显示 $visibleCount / $totalRows 行", "Showing $visibleCount / $totalRows rows")
                    } else {
                        _i18n.t("共 $totalRows 行 · ${block.colCount} 列", "$totalRows rows · ${block.colCount} cols")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (visibleCount < totalRows) {
                        val remaining = totalRows - visibleCount
                        val step = minOf(remaining, TABLE_LOAD_MORE_STEP)
                        TextButton(
                            onClick = { visibleCount = (visibleCount + TABLE_LOAD_MORE_STEP).coerceAtMost(totalRows) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (remaining <= TABLE_LOAD_MORE_STEP) _i18n.t("展开剩余 $remaining 行", "Show remaining $remaining rows") else _i18n.t("加载更多 +$step", "Load more +$step"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    TextButton(
                        onClick = { showFullScreen = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(LocalStrings.current["table.fullscreen_search"], style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showFullScreen) {
        FullScreenTableSheet(
            block = block,
            repoWebBaseUrl = repoWebBaseUrl,
            onAnchorClick = onAnchorClick,
            onLinkClick = onLinkClick,
            onDismiss = { showFullScreen = false }
        )
    }
}

@Composable
private fun MarkdownTableHeaderRow(
    block: MdBlock.Table,
    colWidthsDp: List<Float> = block.colWidthsDp,
    borderColor: Color,
    headerBg: Color,
    primaryColor: Color,
    codeBg: Color,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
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
                    .width(colWidthsDp.getOrElse(colIdx) { 120f }.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = rememberInlineAnnotated(headerText, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableDataRow(
    block: MdBlock.Table,
    colWidthsDp: List<Float> = block.colWidthsDp,
    row: List<String>,
    rowBg: Color,
    borderColor: Color,
    primaryColor: Color,
    codeBg: Color,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null
) {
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
                    .width(colWidthsDp.getOrElse(colIdx) { 120f }.dp)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = rememberInlineAnnotated(cellText, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenTableSheet(
    block: MdBlock.Table,
    repoWebBaseUrl: String?,
    onAnchorClick: ((String) -> Unit)? = null,
    onLinkClick: ((String) -> Boolean)? = null,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var cardViewMode by remember { mutableStateOf(block.colCount >= 3) }
    var tableRenderLimit by remember(query) { mutableIntStateOf(100) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)

    val filteredRows = remember(block.rows, query) {
        val q = query.trim()
        if (q.isEmpty()) block.rows
        else block.rows.filter { row -> row.any { it.contains(q, ignoreCase = true) } }
    }

    val strings = LocalStrings.current

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(
                            text = strings["table.viewer_title"],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = _i18n.t("${filteredRows.size} / ${block.rows.size} 行 · ${block.colCount} 列", "${filteredRows.size} / ${block.rows.size} rows · ${block.colCount} cols"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings["common.close"])
                    }
                },
                actions = {
                    IconButton(onClick = { cardViewMode = !cardViewMode }) {
                        Icon(
                            imageVector = if (cardViewMode) Icons.Default.TableChart else Icons.Default.ViewAgenda,
                            contentDescription = if (cardViewMode) _i18n.t("切换表格视图") else _i18n.t("切换卡片视图")
                        )
                    }
                }
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings["table.search_hint"]) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings["common.clear"])
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (filteredRows.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings["table.empty"],
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (cardViewMode) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = filteredRows,
                        key = { idx, _ -> "fs_card_${block.tableId}_$idx" }
                    ) { rowIdx, row ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (colIdx in 0 until block.colCount) {
                                    val cell = row.getOrElse(colIdx) { "" }
                                    if (cell.isBlank() && colIdx > 0) continue
                                    val header = block.headers.getOrElse(colIdx) { _i18n.t("列 ${colIdx + 1}", "Col ${colIdx + 1}") }
                                    if (colIdx == 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rememberInlineAnnotated(cell, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "#${rowIdx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "$header:",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = rememberInlineAnnotated(cell, primaryColor, codeBg, repoWebBaseUrl, onAnchorClick, onLinkClick),
                                                style = MaterialTheme.typography.bodySmall,
                                                lineHeight = 18.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val displayLimit = tableRenderLimit.coerceAtMost(filteredRows.size)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "fs_tbl_${block.tableId}") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(modifier = Modifier.width(block.totalWidthDp.dp)) {
                                MarkdownTableHeaderRow(
                                    block = block,
                                    borderColor = borderColor,
                                    headerBg = headerBg,
                                    primaryColor = primaryColor,
                                    codeBg = codeBg,
                                    repoWebBaseUrl = repoWebBaseUrl,
                                    onAnchorClick = onAnchorClick,
                                    onLinkClick = onLinkClick
                                )
                                for (rowIdx in 0 until displayLimit) {
                                    HorizontalDivider(
                                        modifier = Modifier.fillMaxWidth(),
                                        thickness = 1.dp,
                                        color = borderColor
                                    )
                                    MarkdownTableDataRow(
                                        block = block,
                                        row = filteredRows[rowIdx],
                                        rowBg = if (rowIdx % 2 == 1) zebraBg else Color.Transparent,
                                        borderColor = borderColor,
                                        primaryColor = primaryColor,
                                        codeBg = codeBg,
                                        repoWebBaseUrl = repoWebBaseUrl,
                                        onAnchorClick = onAnchorClick,
                                        onLinkClick = onLinkClick
                                    )
                                }
                            }
                        }
                    }
                    if (displayLimit < filteredRows.size) {
                        item(key = "fs_tbl_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(onClick = { tableRenderLimit += 100 }) {
                                    Text(_i18n.t("继续加载更多行（当前 $displayLimit / ${filteredRows.size}）", "Load more rows ($displayLimit / ${filteredRows.size})"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ParsedShieldBadge(
    val left: String,
    val right: String?,
    val accentColor: Color?,
    val flatSquare: Boolean = false
)

private fun parseHexColorOrNull(raw: String?): Color? {
    val clean = raw?.trim()?.removePrefix("#") ?: return null
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val hex = if (clean.length == 6) "FF$clean" else clean
        Color(hex.toLong(16))
    }.getOrNull()
}

private fun decodeBadgeSegment(raw: String): String {
    return runCatching {
        java.net.URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
    }.getOrDefault(raw)
        .replace("--", "-")
        .replace("__", "_")
        .replace("_", " ")
        .trim()
}

private fun parseShieldBadge(badge: MdBlock.Image): ParsedShieldBadge {
    val url = badge.url
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    val queryColor = parseHexColorOrNull(uri?.getQueryParameter("color"))
    val queryLabel = uri?.getQueryParameter("label")?.takeIf { it.isNotBlank() }?.let { decodeBadgeSegment(it) }
    val flatSquare = uri?.getQueryParameter("style")?.equals("flat-square", ignoreCase = true) == true

    val badgeMarker = "/badge/"
    val markerIdx = url.indexOf(badgeMarker, ignoreCase = true)
    if (markerIdx >= 0) {
        val spec = url.substring(markerIdx + badgeMarker.length).substringBefore('?').substringBefore(".svg")
        // Split on single hyphen (not double hyphen --)
        val placeholder = "\u0000"
        val parts = spec.replace("--", placeholder).split("-")
            .map { decodeBadgeSegment(it.replace(placeholder, "--")) }
        if (parts.size >= 3) {
            val color = parseHexColorOrNull(parts.last()) ?: queryColor
            val left = queryLabel ?: parts.first()
            val right = parts.subList(1, parts.lastIndex).joinToString("-")
            return ParsedShieldBadge(left = left, right = right, accentColor = color, flatSquare = flatSquare)
        } else if (parts.size == 2) {
            return ParsedShieldBadge(left = queryLabel ?: parts[0], right = parts[1], accentColor = queryColor, flatSquare = flatSquare)
        }
    }

    val label = queryLabel ?: badge.alt.ifBlank { "Badge" }
    val rightHint = when {
        url.contains("/v/release", ignoreCase = true) -> "latest"
        url.contains("/actions/workflow/status", ignoreCase = true) -> "passing"
        url.contains("/downloads/", ignoreCase = true) -> "GitHub"
        else -> null
    }
    val defaultAccent = when {
        queryColor != null -> queryColor
        url.contains("/actions/workflow/status", ignoreCase = true) -> Color(0xFF16A34A)
        else -> null
    }
    return ParsedShieldBadge(left = label, right = rightHint, accentColor = defaultAccent, flatSquare = flatSquare)
}

@Composable
private fun NativeShieldBadge(
    badge: MdBlock.Image,
    modifier: Modifier = Modifier
) {
    val parsed = remember(badge.url, badge.alt) { parseShieldBadge(badge) }
    val accent = parsed.accentColor ?: MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(if (parsed.flatSquare) 3.dp else 5.dp)
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    val rightTextColor = if (luminance > 0.65f) Color(0xFF0F172A) else Color.White
    Row(
        modifier = modifier
            .clip(shape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = parsed.left,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier
                .background(Color(0xFF475569))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        )
        if (!parsed.right.isNullOrBlank()) {
            Text(
                text = parsed.right,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = rightTextColor,
                modifier = Modifier
                    .background(accent)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

internal data class MermaidFlowGraph(
    val layers: List<List<Pair<String, String>>>
)

private val mermaidEdgeRegex = Regex("""^\s*([A-Za-z0-9_]+)(?:\["([^"]+)"\]|\[([^\]]+)\]|\("([^"]+)"\)|\(([^)]+)\)|\{"([^"]+)"\}|\{([^}]+)\})?\s*(?:--+>?|-.+?>|==+>?)(?:\|[^|]*\|)?\s*([A-Za-z0-9_]+)(?:\["([^"]+)"\]|\[([^\]]+)\]|\("([^"]+)"\)|\(([^)]+)\)|\{"([^"]+)"\}|\{([^}]+)\})?""")

internal fun parseMermaidFlowchart(code: String): MermaidFlowGraph? {
    val labels = linkedMapOf<String, String>()
    val adj = linkedMapOf<String, MutableList<String>>()
    val inDegree = linkedMapOf<String, Int>()

    code.lines().forEach { line ->
        val m = mermaidEdgeRegex.find(line) ?: return@forEach
        val fromId = m.groupValues[1]
        val fromLabel = (2..7).firstNotNullOfOrNull { idx -> m.groupValues[idx].takeIf { it.isNotBlank() } }.orEmpty().trim()
        val toId = m.groupValues[8]
        val toLabel = (9..14).firstNotNullOfOrNull { idx -> m.groupValues[idx].takeIf { it.isNotBlank() } }.orEmpty().trim()
        if (fromLabel.isNotBlank()) labels[fromId] = fromLabel else labels.putIfAbsent(fromId, fromId)
        if (toLabel.isNotBlank()) labels[toId] = toLabel else labels.putIfAbsent(toId, toId)
        adj.getOrPut(fromId) { mutableListOf() }.add(toId)
        inDegree.putIfAbsent(fromId, 0)
        inDegree[toId] = (inDegree[toId] ?: 0) + 1
    }
    if (labels.isEmpty()) return null

    val layers = mutableListOf<List<Pair<String, String>>>()
    val visited = mutableSetOf<String>()
    var frontier = inDegree.filterValues { it == 0 }.keys.toList().ifEmpty { listOf(labels.keys.first()) }
    while (frontier.isNotEmpty() && layers.size < 12) {
        val currentLayer = frontier.filter { visited.add(it) }
        if (currentLayer.isEmpty()) break
        layers.add(currentLayer.map { id ->
            val raw = (labels[id] ?: id)
                .replace("<br/>", "\n", ignoreCase = true)
                .replace("<br>", "\n", ignoreCase = true)
                .replace("\\n", "\n")
            val firstLine = raw.substringBefore("\n").trim()
            val rest = raw.substringAfter("\n", "").trim()
            firstLine to rest
        })
        frontier = currentLayer.flatMap { adj[it].orEmpty() }.distinct().filter { it !in visited }
    }
    val remaining = labels.keys.filter { it !in visited }
    if (remaining.isNotEmpty()) {
        layers.add(remaining.map { id ->
            val raw = (labels[id] ?: id)
                .replace("<br/>", "\n", ignoreCase = true)
                .replace("<br>", "\n", ignoreCase = true)
                .replace("\\n", "\n")
            raw.substringBefore("\n").trim() to raw.substringAfter("\n", "").trim()
        })
    }
    return if (layers.isEmpty()) null else MermaidFlowGraph(layers)
}

@Composable
private fun MermaidNodeCard(
    title: String,
    subtitle: String,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = primaryColor,
            textAlign = TextAlign.Center
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MermaidDiagramBlock(
    code: String,
    isDark: Boolean,
    primaryColor: Color,
    onCopy: () -> Unit
) {
    val _i18n = LocalStrings.current
    var showSource by remember(code) { mutableStateOf(false) }
    var copied by remember(code) { mutableStateOf(false) }
    val parsedGraph = remember(code) { parseMermaidFlowchart(code) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (parsedGraph != null && !showSource) _i18n.t("mermaid · 架构流程图") else "mermaid",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (parsedGraph != null) {
                    TextButton(
                        onClick = { showSource = !showSource },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(if (showSource) _i18n.t("图表") else _i18n.t("源码"), style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = {
                        onCopy()
                        copied = true
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = _i18n.t("复制 Mermaid"),
                        tint = if (copied) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (parsedGraph != null && !showSource) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                parsedGraph.layers.forEachIndexed { idx, nodes ->
                    if (idx > 0) {
                        Text(
                            text = "↓",
                            style = MaterialTheme.typography.titleMedium,
                            color = primaryColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (nodes.size <= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            nodes.forEach { (title, subtitle) ->
                                MermaidNodeCard(
                                    title = title,
                                    subtitle = subtitle,
                                    primaryColor = primaryColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            nodes.forEach { (title, subtitle) ->
                                MermaidNodeCard(
                                    title = title,
                                    subtitle = subtitle,
                                    primaryColor = primaryColor,
                                    modifier = Modifier.widthIn(min = 136.dp, max = 165.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val highlighted = remember(code, isDark) { CodeHighlighter.highlight(code, isDark, "diagram.mmd") }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                )
            }
        }
    }
}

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

private fun parseInline(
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
