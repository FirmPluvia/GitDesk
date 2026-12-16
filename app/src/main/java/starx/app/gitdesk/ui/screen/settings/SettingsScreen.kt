package starx.app.gitdesk.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.FilterChip
import starx.app.gitdesk.service.BackgroundMonitorScheduler
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import starx.app.gitdesk.BuildConfig
import androidx.compose.ui.platform.LocalContext
import starx.app.gitdesk.data.local.ApkInstallerHelper
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.ui.screen.repos.OrganizationsSheet
import starx.app.gitdesk.ui.screen.repos.OrganizationsViewModel
import starx.app.gitdesk.ui.components.DownloadManagerSheet
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.screen.push.formatBytes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onAddAccountClick: () -> Unit,
    onOpenRepo: (GitHubRepo) -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    gistsViewModel: GistsViewModel = hiltViewModel(),
    organizationsViewModel: OrganizationsViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val pickerMode by viewModel.pickerMode.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val offlineCacheSizeBytes by viewModel.offlineCacheSizeBytes.collectAsStateWithLifecycle()
    val offlineCacheFileCount by viewModel.offlineCacheFileCount.collectAsStateWithLifecycle()
    val rateLimitSnapshot by viewModel.rateLimitSnapshot.collectAsStateWithLifecycle()
    val isCheckingRateLimit by viewModel.isCheckingRateLimit.collectAsStateWithLifecycle()
    val rateLimitError by viewModel.rateLimitError.collectAsStateWithLifecycle()
    val secretTemplates by viewModel.secretTemplates.collectAsStateWithLifecycle()

    var showCustomizationSheet by remember { mutableStateOf(false) }
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isLoadingProfile by viewModel.isLoadingProfile.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val profileStatusMessage by viewModel.profileStatusMessage.collectAsStateWithLifecycle()
    val profileErrorMessage by viewModel.profileErrorMessage.collectAsStateWithLifecycle()

    var showSecretTemplatesSheet by remember { mutableStateOf(false) }
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val pendingUpdate by viewModel.pendingUpdate.collectAsStateWithLifecycle()
    val isDownloadingUpdate by viewModel.isDownloadingUpdate.collectAsStateWithLifecycle()
    val updateDownloadProgress by viewModel.updateDownloadProgress.collectAsStateWithLifecycle()
    val updateDownloadProgressText by viewModel.updateDownloadProgressText.collectAsStateWithLifecycle()
    val updateDownloadError by viewModel.updateDownloadError.collectAsStateWithLifecycle()
    val settingsContext = LocalContext.current

    var showProfileSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    val customTranslations by viewModel.customTranslations.collectAsStateWithLifecycle()
    val strings = LocalStrings.current

    var showGistsSheet by remember { mutableStateOf(false) }
    var showOrganizationsSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showDownloadManagerSheet by remember { mutableStateOf(false) }
    var showAiSettingsSheet by remember { mutableStateOf(false) }
    var showSecurityBackupSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(strings["settings.title"], fontWeight = FontWeight.SemiBold) })

        val floatingBottomPadding = LocalFloatingBottomBarPadding.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + floatingBottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(strings["settings.section_account"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            if (accounts.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = _i18n.t("当前为访客模式", "Browsing as Guest"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = _i18n.t("登录后可管理个人仓库、推送文件与同步通知", "Sign in to manage repos, push files, and sync notifications"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            accounts.forEach { account ->
                val isActive = account.id == activeAccount?.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.switchAccount(account.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = account.avatarUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.name ?: account.login,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            val scopeSummary = when {
                                account.scopes.isEmpty() -> _i18n.t("Fine-grained / 默认")
                                account.scopes.size <= 2 -> account.scopes.joinToString(", ")
                                else -> _i18n.t("${account.scopes.take(2).joinToString(", ")} 等 ${account.scopes.size} 项", "${account.scopes.take(2).joinToString(", ")} +${account.scopes.size - 2} more")
                            }
                            Text(
                                text = _i18n.t("@${account.login} • 权限: $scopeSummary", "@${account.login} • Scopes: $scopeSummary"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = _i18n.t("当前账号"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.removeAccount(account.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("移除账号"))
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAddAccountClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings["settings.add_account"])
            }

            if (activeAccount != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.loadProfile()
                            showProfileSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings["settings.profile_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = _i18n.t("查看/编辑昵称、简介、公司、地区、博客、头像入口与完整 Token 权限"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                TokenQuotaDashboardCard(
                    snapshot = rateLimitSnapshot,
                    accountScopes = activeAccount!!.scopes,
                    isChecking = isCheckingRateLimit,
                    errorMessage = rateLimitError,
                    onCheckNow = { viewModel.checkRateLimitNow() }
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            gistsViewModel.loadGists()
                            showGistsSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings["settings.gists_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = _i18n.t("查看、新建、编辑与删除公开或私密 Gist 代码片段"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            organizationsViewModel.loadOrganizations()
                            showOrganizationsSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(_i18n.t("我的组织", "My Organizations"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = _i18n.t("查看已加入的组织并浏览组织下的公开或私有仓库", "Browse your organizations and their repositories"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text(strings["settings.section_ui"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAiSettingsSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("AI 辅助设置"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("配置自定义 OpenAI / DeepSeek / Gemini API：日志诊断、README 摘要翻译、Commit 与 PR 总结"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSecurityBackupSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("应用锁与加密备份"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("生物识别启动解锁，以及 AES-256-GCM 口令加密配置导出与换机一键恢复"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCustomizationSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings["settings.custom_ui_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("顶栏/底栏/概览顺序、显隐开关、主题与代码字号 (${uiConfig.themeMode.label})", "Top/bottom/overview order, visibility, theme & code font (${_i18n.t(uiConfig.themeMode.label)})"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLanguageSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings["settings.language_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val modeDesc = buildString {
                            append(uiConfig.appLanguage.label)
                            if (uiConfig.fullChineseTerms) append(_i18n.t(" • 全量中文"))
                            if (customTranslations.isNotEmpty()) append(_i18n.t(" • 自定义 ${customTranslations.size} 项", " • ${customTranslations.size} custom"))
                        }
                        Text(
                            text = modeDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(strings["settings.section_secrets"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSecretTemplatesSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings["settings.secret_templates_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("已保存 ${secretTemplates.size} 套 .jks/.keystore 签名模板，可在仓库一键加密写入", "${secretTemplates.size} saved .jks/.keystore signing templates"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(strings["settings.section_file"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDownloadSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings["settings.download_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val proxyTag = if (uiConfig.enableDownloadProxy) _i18n.t("加速已开启") else _i18n.t("直连")
                        Text(
                            text = "${uiConfig.downloadDirDisplayName.ifBlank { "Download/GitDesk" }} • ${_i18n.t(uiConfig.releaseApkBehavior.label)} • $proxyTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDownloadManagerSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("下载管理中心", "Download Manager"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("查看已下载的 APK、构建产物与源码包，支持快捷打开、分享与清理", "View, open, share, or clear downloaded APKs, artifacts, and archives"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(strings["settings.cache_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("当前占用：${formatBytes(cacheSizeBytes)}", "Used: ${formatBytes(cacheSizeBytes)}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = viewModel::clearCache) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings["settings.clear_cache"])
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(_i18n.t("离线数据缓存", "Offline Cache"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t(
                                "已缓存 $offlineCacheFileCount 项 · 占用 ${formatBytes(offlineCacheSizeBytes)}",
                                "$offlineCacheFileCount cached items · ${formatBytes(offlineCacheSizeBytes)}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = viewModel::clearOfflineCache,
                        enabled = offlineCacheFileCount > 0
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(_i18n.t("清理", "Clear"))
                    }
                }
            }

            Text(strings["settings.section_notifications"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(strings["settings.bg_notify_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = _i18n.t("通过 WorkManager 定期检查未读通知与最近仓库 Actions 构建结果"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiConfig.enableBackgroundNotifications,
                            onCheckedChange = { enabled ->
                                viewModel.updateUiConfig { it.copy(enableBackgroundNotifications = enabled) }
                                BackgroundMonitorScheduler.syncSchedule(
                                    settingsContext,
                                    enabled,
                                    uiConfig.backgroundCheckIntervalMinutes
                                )
                            }
                        )
                    }
                    if (uiConfig.enableBackgroundNotifications) {
                        var customIntervalText by remember(uiConfig.backgroundCheckIntervalMinutes) {
                            mutableStateOf(uiConfig.backgroundCheckIntervalMinutes.toString())
                        }
                        val parsedCustomMins = customIntervalText.toIntOrNull()
                        val isCustomValid = parsedCustomMins != null && parsedCustomMins in 15..1440
                        val hasCustomChanged = isCustomValid && parsedCustomMins != uiConfig.backgroundCheckIntervalMinutes

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = uiConfig.backgroundCheckIntervalMinutes == mins,
                                    onClick = {
                                        customIntervalText = mins.toString()
                                        viewModel.updateUiConfig { it.copy(backgroundCheckIntervalMinutes = mins) }
                                        BackgroundMonitorScheduler.syncSchedule(settingsContext, true, mins)
                                    },
                                    label = { Text(_i18n.t("${mins} 分钟", "${mins}m")) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customIntervalText,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(4)
                                    customIntervalText = digits
                                },
                                label = { Text(_i18n.t("自定义检查间隔（分钟）", "Custom interval (minutes)")) },
                                suffix = { Text(_i18n.t("分钟", "min")) },
                                singleLine = true,
                                isError = customIntervalText.isNotEmpty() && !isCustomValid,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val safeMins = (parsedCustomMins ?: 30).coerceIn(15, 1440)
                                    customIntervalText = safeMins.toString()
                                    viewModel.updateUiConfig { it.copy(backgroundCheckIntervalMinutes = safeMins) }
                                    BackgroundMonitorScheduler.syncSchedule(settingsContext, true, safeMins)
                                },
                                enabled = hasCustomChanged
                            ) {
                                Text(_i18n.t("应用", "Apply"))
                            }
                        }
                        Text(
                            text = if (customIntervalText.isNotEmpty() && !isCustomValid) {
                                _i18n.t("请输入 15 ~ 1440 之间的整数（Android WorkManager 最低 15 分钟）", "Enter an integer between 15 and 1440 (Android WorkManager min: 15m)")
                            } else {
                                _i18n.t("当前轮询间隔：每 ${uiConfig.backgroundCheckIntervalMinutes} 分钟检查一次（最低 15 分钟）", "Current interval: every ${uiConfig.backgroundCheckIntervalMinutes} min (min 15 min)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (customIntervalText.isNotEmpty() && !isCustomValid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiConfig.notifyUnreadInbox,
                                onClick = { viewModel.updateUiConfig { it.copy(notifyUnreadInbox = !it.notifyUnreadInbox) } },
                                label = { Text(_i18n.t("未读通知提醒", "Inbox Alerts"), style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = uiConfig.notifyActionsOnlyFailures,
                                onClick = { viewModel.updateUiConfig { it.copy(notifyActionsOnlyFailures = !it.notifyActionsOnlyFailures) } },
                                label = { Text(_i18n.t("Actions 仅失败提醒", "Failed Actions Only"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { BackgroundMonitorScheduler.runOnceNow(settingsContext) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(_i18n.t("立即后台检查一次通知并刷新桌面小组件"))
                    }
                }
            }

            Text(strings["settings.section_about"], style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAboutSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings["settings.about_title"], style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = _i18n.t("v${BuildConfig.VERSION_NAME} · FirmPluvia · 检查更新与项目地址", "v${BuildConfig.VERSION_NAME} · FirmPluvia · Check updates & repo"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showCustomizationSheet) {
        CustomizationSheet(
            config = uiConfig,
            onUpdateConfig = viewModel::updateUiConfig,
            onReset = viewModel::resetUiConfig,
            onDismiss = { showCustomizationSheet = false }
        )
    }

    if (showSecretTemplatesSheet) {
        SecretTemplatesSheet(
            templates = secretTemplates,
            onSaveTemplate = viewModel::saveSecretTemplate,
            onDeleteTemplate = viewModel::deleteSecretTemplate,
            onDismiss = { showSecretTemplatesSheet = false }
        )
    }

    if (showProfileSheet) {
        ProfileSettingsSheet(
            account = activeAccount,
            profile = userProfile,
            isLoading = isLoadingProfile,
            isSaving = isSavingProfile,
            statusMessage = profileStatusMessage,
            errorMessage = profileErrorMessage,
            onRefresh = viewModel::loadProfile,
            onSave = viewModel::saveProfile,
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showLanguageSheet) {
        LanguageSettingsSheet(
            config = uiConfig,
            customOverridesCount = customTranslations.size,
            onSelectLanguage = { lang -> viewModel.updateUiConfig { it.copy(appLanguage = lang) } },
            onToggleFullChineseTerms = { enabled -> viewModel.updateUiConfig { it.copy(fullChineseTerms = enabled) } },
            onImportCustomJson = viewModel::importCustomTranslationJson,
            onExportTemplateJson = viewModel::exportTranslationTemplateJson,
            onClearCustomOverrides = viewModel::clearCustomTranslations,
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showDownloadSheet) {
        DownloadSettingsSheet(
            config = uiConfig,
            onUpdateConfig = viewModel::updateUiConfig,
            onDismiss = { showDownloadSheet = false }
        )
    }

    if (showDownloadManagerSheet) {
        DownloadManagerSheet(onDismiss = { showDownloadManagerSheet = false })
    }

    if (showGistsSheet) {
        GistsSheet(
            viewModel = gistsViewModel,
            onDismiss = { showGistsSheet = false }
        )
    }

    if (showOrganizationsSheet) {
        OrganizationsSheet(
            viewModel = organizationsViewModel,
            onOpenRepo = { repo ->
                showOrganizationsSheet = false
                onOpenRepo(repo)
            },
            onDismiss = { showOrganizationsSheet = false }
        )
    }

    if (showAiSettingsSheet) {
        AiSettingsSheet(onDismiss = { showAiSettingsSheet = false })
    }

    if (showSecurityBackupSheet) {
        SecurityBackupSheet(onDismiss = { showSecurityBackupSheet = false })
    }

    if (showAboutSheet) {
        AboutSheet(
            isCheckingUpdate = isCheckingUpdate,
            updateStatusMessage = updateStatusMessage,
            onCheckUpdate = viewModel::checkForUpdate,
            onDismiss = { showAboutSheet = false }
        )
    }

    pendingUpdate?.let { info ->
        UpdateAvailableDialog(
            updateInfo = info,
            isDownloading = isDownloadingUpdate,
            downloadProgress = updateDownloadProgress,
            downloadProgressText = updateDownloadProgressText,
            downloadError = updateDownloadError,
            onDownloadAndInstall = {
                viewModel.downloadAndInstallPendingUpdate { apkFile ->
                    val err = ApkInstallerHelper.installApk(settingsContext, apkFile)
                    if (err != null) viewModel.reportUpdateDownloadError(err)
                    else viewModel.dismissPendingUpdate()
                }
            },
            onCancelDownload = viewModel::cancelUpdateDownload,
            onDismiss = viewModel::dismissPendingUpdate
        )
    }
}
