package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.BottomTabId
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.domain.model.LiquidGlassStyle
import starx.app.gitdesk.domain.model.OverviewItemId
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.ReposTopBarActionId
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.domain.model.ThemeMode
import starx.app.gitdesk.domain.model.ThemeStyle
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.ui.i18n.LocalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationSheet(
    config: UiCustomizationConfig,
    onUpdateConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text(_i18n.t("界面与布局自定义"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    TextButton(onClick = onReset) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(_i18n.t("恢复默认"))
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. 底部导航栏顺序 & 默认启动页
                Text(_i18n.t("底部导航栏顺序与启动页"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        config.bottomTabOrder.forEachIndexed { idx, tab ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${LocalStrings.current.bottomTabLabel(tab)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(bottomTabOrder = moveItem(it.bottomTabOrder, idx, idx - 1)) }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = _i18n.t("上移"), modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(bottomTabOrder = moveItem(it.bottomTabOrder, idx, idx + 1)) }
                                    },
                                    enabled = idx < config.bottomTabOrder.lastIndex
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = _i18n.t("下移"), modifier = Modifier.size(18.dp)) }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(_i18n.t("默认启动页面"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BottomTabId.entries.forEach { tab ->
                                FilterChip(
                                    selected = config.startTab == tab,
                                    onClick = { onUpdateConfig { it.copy(startTab = tab) } },
                                    label = { Text(LocalStrings.current.bottomTabLabel(tab)) }
                                )
                            }
                        }
                    }
                }

                // 1.5 首页右上角顶栏图标数量与顺序（最多 5 个）
                val visibleTopBarCount = config.reposTopBarActionOrder.count { it !in config.hiddenReposTopBarActions }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        _i18n.t("首页顶栏图标数量与顺序", "Home Top Bar Icons"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$visibleTopBarCount/${ReposTopBarActionId.MAX_VISIBLE_COUNT}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = _i18n.t(
                                "最多可启用 5 个顶栏图标，确保标题完整显示；未放在顶栏的「我的组织」可从设置页进入。",
                                "Up to 5 icons can be shown so the title stays uncovered; Organizations is also available in Settings."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        config.reposTopBarActionOrder.forEachIndexed { idx, action ->
                            val isVisible = action !in config.hiddenReposTopBarActions
                            val canEnable = visibleTopBarCount < ReposTopBarActionId.MAX_VISIBLE_COUNT
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Switch(
                                    checked = isVisible,
                                    enabled = isVisible || canEnable,
                                    onCheckedChange = { checked ->
                                        if (!checked || canEnable) {
                                            onUpdateConfig { cfg ->
                                                val nextHidden = if (checked) {
                                                    cfg.hiddenReposTopBarActions - action
                                                } else {
                                                    cfg.hiddenReposTopBarActions + action
                                                }
                                                cfg.copy(hiddenReposTopBarActions = nextHidden)
                                            }
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = _i18n.t(action.labelZh, action.labelEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(reposTopBarActionOrder = moveItem(it.reposTopBarActionOrder, idx, idx - 1))
                                        }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = _i18n.t("上移"), modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(reposTopBarActionOrder = moveItem(it.reposTopBarActionOrder, idx, idx + 1))
                                        }
                                    },
                                    enabled = idx < config.reposTopBarActionOrder.lastIndex
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = _i18n.t("下移"), modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }

                // 2. 仓库详情页顶栏 Tab 顺序与显隐
                Text(_i18n.t("仓库详情顶栏顺序与显示"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        config.repoTabOrder.forEachIndexed { idx, tab ->
                            val isVisible = !config.hiddenRepoTabs.contains(tab)
                            val canHide = isVisible && (config.repoTabOrder.size - config.hiddenRepoTabs.size > 1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { checked ->
                                        if (checked || canHide) {
                                            onUpdateConfig { cfg ->
                                                val nextHidden = if (checked) cfg.hiddenRepoTabs - tab else cfg.hiddenRepoTabs + tab
                                                cfg.copy(hiddenRepoTabs = nextHidden)
                                            }
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(LocalStrings.current.repoTabLabel(tab), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(repoTabOrder = moveItem(it.repoTabOrder, idx, idx - 1)) }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = _i18n.t("上移"), modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(repoTabOrder = moveItem(it.repoTabOrder, idx, idx + 1)) }
                                    },
                                    enabled = idx < config.repoTabOrder.lastIndex
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = _i18n.t("下移"), modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }

                // 3. 仓库概览页菜单顺序与显隐
                Text(_i18n.t("仓库概览页菜单顺序与显示"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        config.overviewItemOrder.forEachIndexed { idx, item ->
                            val isVisible = !config.hiddenOverviewItems.contains(item)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig { cfg ->
                                            val nextHidden = if (checked) cfg.hiddenOverviewItems - item else cfg.hiddenOverviewItems + item
                                            cfg.copy(hiddenOverviewItems = nextHidden)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(LocalStrings.current.overviewItemTitle(item), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(overviewItemOrder = moveItem(it.overviewItemOrder, idx, idx - 1)) }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = _i18n.t("上移"), modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig { it.copy(overviewItemOrder = moveItem(it.overviewItemOrder, idx, idx + 1)) }
                                    },
                                    enabled = idx < config.overviewItemOrder.lastIndex
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = _i18n.t("下移"), modifier = Modifier.size(18.dp)) }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(_i18n.t("在概览页底部显示 README.md"), style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = config.showReadmeInOverview,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(showReadmeInOverview = checked) }
                                }
                            )
                        }
                    }
                }

                // 4. 外观与编辑器偏好
                // 手势交互开关
                Text(_i18n.t("手势与切换交互"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("底部主栏左右滑动切换"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    _i18n.t("开启后可在仓库/探索/推送/设置页面间左右滑动"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enableBottomBarSwipe,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(enableBottomBarSwipe = checked) }
                                }
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("仓库详情顶栏左右滑动切换"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    _i18n.t("开启后可在概览/提交/Issues/PR/Actions/Releases 间左右滑动"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enableRepoTopBarSwipe,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(enableRepoTopBarSwipe = checked) }
                                }
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("启用下拉关闭二级界面"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    _i18n.t("默认关闭，关闭后将禁止通过下拉手势关闭工作流、代码浏览/编辑等二级界面"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.allowSheetSwipeToDismiss,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(allowSheetSwipeToDismiss = checked) }
                                }
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("启用预测性返回手势 (Android 14+)"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    _i18n.t("开启后支持系统预测性返回手势预览；关闭后使用传统即时返回退出"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enablePredictiveBack,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(enablePredictiveBack = checked) }
                                }
                            )
                        }
                    }
                }

                Text(_i18n.t("外观主题与编辑器设置"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(_i18n.t("界面风格"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = config.themeStyle == style,
                                    onClick = { onUpdateConfig { it.copy(themeStyle = style) } },
                                    label = { Text(_i18n.t(style.label)) }
                                )
                            }
                        }
                        Text(_i18n.t("深浅模式"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.themeMode == mode,
                                    onClick = { onUpdateConfig { it.copy(themeMode = mode) } },
                                    label = { Text(_i18n.t(mode.label)) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(_i18n.t("Material You 动态取色 (Android 12+)"), style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = config.dynamicColor,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(dynamicColor = checked) }
                                }
                            )
                        }
                        Text(
                            _i18n.t("底栏液态玻璃效果（实验性）", "Bottom Bar Liquid Glass (Experimental)"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.liquidGlassMode == mode,
                                    onClick = { onUpdateConfig { it.copy(liquidGlassMode = mode) } },
                                    label = {
                                        Text(
                                            when (mode) {
                                                LiquidGlassMode.OFF -> _i18n.t("关闭", "Off")
                                                LiquidGlassMode.FROSTED -> _i18n.t("轻量磨砂", "Frosted")
                                                LiquidGlassMode.LIQUID -> _i18n.t("液态玻璃", "Liquid Glass")
                                            }
                                        )
                                    }
                                )
                            }
                        }
                        if (config.liquidGlassMode != LiquidGlassMode.OFF) {
                            Text(
                                _i18n.t("液态玻璃通透度", "Liquid Glass Clarity"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassStyle.entries.forEach { glassStyle ->
                                    FilterChip(
                                        selected = config.liquidGlassStyle == glassStyle,
                                        onClick = { onUpdateConfig { it.copy(liquidGlassStyle = glassStyle) } },
                                        label = {
                                            Text(
                                                when (glassStyle) {
                                                    LiquidGlassStyle.CRYSTAL -> _i18n.t("通透晶莹", "Crystal")
                                                    LiquidGlassStyle.BALANCED -> _i18n.t("均衡标准", "Balanced")
                                                    LiquidGlassStyle.HIGH_CONTRAST -> _i18n.t("高对比护眼", "High Contrast")
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            _i18n.t(
                                "Android 13+ 启用 AGSL 透镜折射与液滴滑动特效，支持底栏按住滑动切页；Android 12 自动降级为磨砂模糊",
                                "Android 13+ uses AGSL lens refraction & sliding droplet effects with drag-to-scrub tabs; Android 12 uses blur"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("代码阅读器自动换行（软换行）"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    _i18n.t("开启后长代码行将自动折行，关闭时支持横向滚动"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.codeSoftWrap,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(codeSoftWrap = checked) }
                                }
                            )
                        }
                        Text(_i18n.t("代码阅读器字体大小: ${config.codeFontSizeSp} sp", "Code viewer font size: ${config.codeFontSizeSp} sp"), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = config.codeFontSizeSp.toFloat(),
                            onValueChange = { value ->
                                onUpdateConfig { it.copy(codeFontSizeSp = value.toInt()) }
                            },
                            valueRange = 10f..20f,
                            steps = 9
                        )
                    }
                }

            }
        }
    }
}

private fun <T> moveItem(list: List<T>, from: Int, to: Int): List<T> {
    if (from !in list.indices || to !in list.indices || from == to) return list
    val mutable = list.toMutableList()
    val item = mutable.removeAt(from)
    mutable.add(to, item)
    return mutable
}
