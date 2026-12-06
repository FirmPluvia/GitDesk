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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.ui.screen.push.formatBytes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onAddAccountClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    gistsViewModel: GistsViewModel = hiltViewModel()
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val uiConfig by viewModel.uiConfig.collectAsStateWithLifecycle()
    val pickerMode by viewModel.pickerMode.collectAsStateWithLifecycle()
    val rootEnabled by viewModel.rootEnabled.collectAsStateWithLifecycle()
    val rootStatusMessage by viewModel.rootStatusMessage.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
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

    var showProfileSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showGistsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("设置", fontWeight = FontWeight.SemiBold) })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("GitHub 账号", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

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
                                account.scopes.isEmpty() -> "Fine-grained / 默认"
                                account.scopes.size <= 2 -> account.scopes.joinToString(", ")
                                else -> "${account.scopes.take(2).joinToString(", ")} 等 ${account.scopes.size} 项"
                            }
                            Text(
                                text = "@${account.login} • 权限: $scopeSummary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "当前账号",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.removeAccount(account.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "移除账号")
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
                Text("添加或切换 GitHub 账号")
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
                            Text("个人资料与账号权限", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "查看/编辑昵称、简介、公司、地区、博客、头像入口与完整 Token 权限",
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
                            Text("我的 Gists (代码片段)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "查看、新建、编辑与删除公开或私密 Gist 代码片段",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("界面与交互自定义", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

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
                        Text("界面与布局自定义", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "顶栏/底栏/概览顺序、显隐开关、主题与代码字号 (${uiConfig.themeMode.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("签名与密钥管理", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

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
                        Text("签名密钥模板 (Actions Secrets)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "已保存 ${secretTemplates.size} 套 .jks/.keystore 签名模板，可在仓库一键加密写入",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("默认推送同步策略", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SyncStrategy.entries.forEach { strategy ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateUiConfig { it.copy(defaultSyncStrategyName = strategy.name) }
                                }
                        ) {
                            RadioButton(
                                selected = uiConfig.defaultSyncStrategyName == strategy.name,
                                onClick = {
                                    viewModel.updateUiConfig { it.copy(defaultSyncStrategyName = strategy.name) }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strategy.label, style = MaterialTheme.typography.bodyMedium)
                                Text(strategy.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Text("文件选择与 Root", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("默认文件选择器", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setPickerMode(TokenStorage.PICKER_SAF) }
                    ) {
                        RadioButton(
                            selected = pickerMode == TokenStorage.PICKER_SAF,
                            onClick = { viewModel.setPickerMode(TokenStorage.PICKER_SAF) }
                        )
                        Text("系统文件选择器 (SAF)")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setPickerMode(TokenStorage.PICKER_BUILTIN) }
                    ) {
                        RadioButton(
                            selected = pickerMode == TokenStorage.PICKER_BUILTIN,
                            onClick = { viewModel.setPickerMode(TokenStorage.PICKER_BUILTIN) }
                        )
                        Text("App 内置文件管理器")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("启用 Root 文件访问 (libsu)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = rootStatusMessage ?: "开启后可读取 /data/data 等受限路径",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rootEnabled,
                            onCheckedChange = viewModel::setRootEnabled
                        )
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
                    Column {
                        Text("临时解压与工作区缓存", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "当前占用：${formatBytes(cacheSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = viewModel::clearCache) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("清理")
                    }
                }
            }

            Text("关于", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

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
                        Text("关于 GitDesk", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • FirmPluvia 开发 • 检查更新与项目地址",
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

    if (showGistsSheet) {
        GistsSheet(
            viewModel = gistsViewModel,
            onDismiss = { showGistsSheet = false }
        )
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
            onDismiss = viewModel::dismissPendingUpdate
        )
    }
}
