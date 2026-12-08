package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import starx.app.gitdesk.data.local.AppLockManager
import starx.app.gitdesk.data.local.ConfigBackupManager
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SecurityBackupViewModel @Inject constructor(
    val appLockManager: AppLockManager,
    private val backupManager: ConfigBackupManager
) : ViewModel() {

    val isAppLockEnabled: StateFlow<Boolean> = appLockManager.isEnabled

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    fun setAppLockEnabled(enabled: Boolean) {
        appLockManager.setEnabled(enabled)
        _isError.value = false
        _statusMessage.value = if (enabled) I18nCatalog.t("已开启生物识别应用锁", "Biometric app lock enabled") else I18nCatalog.t("已关闭应用安全锁", "App lock disabled")
    }

    fun reportError(msg: String) {
        _isError.value = true
        _statusMessage.value = msg
    }

    fun exportBackupToUri(context: Context, uri: Uri, passphrase: String) {
        backupManager.exportEncryptedBackup(passphrase).fold(
            onSuccess = { encrypted ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(encrypted.toByteArray(Charsets.UTF_8))
                    } ?: error(I18nCatalog.t("无法写入目标文件", "Cannot write target file"))
                }.fold(
                    onSuccess = {
                        _isError.value = false
                        _statusMessage.value = I18nCatalog.t("加密配置备份导出成功！", "Encrypted backup exported!")
                    },
                    onFailure = { e ->
                        _isError.value = true
                        _statusMessage.value = I18nCatalog.t("保存备份失败：${e.message}", "Failed to save backup: ${e.message}")
                    }
                )
            },
            onFailure = { e ->
                _isError.value = true
                _statusMessage.value = e.message ?: I18nCatalog.t("生成加密备份失败", "Failed to generate backup")
            }
        )
    }

    fun importBackupFromUri(context: Context, uri: Uri, passphrase: String) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error(I18nCatalog.t("无法读取备份文件", "Cannot read backup file"))
        }.getOrElse { e ->
            _isError.value = true
            _statusMessage.value = I18nCatalog.t("读取文件失败：${e.message}", "Failed to read file: ${e.message}")
            return
        }

        backupManager.importEncryptedBackup(raw, passphrase).fold(
            onSuccess = { summary ->
                _isError.value = false
                _statusMessage.value = I18nCatalog.t("恢复成功！已还原 UI 配置、${summary.restoredPresets} 个推送预设、${summary.restoredTemplates} 个签名模板、${summary.restoredPinnedRepos} 个置顶仓库${if (summary.restoredAiConfig) " 及 AI 配置" else ""}。", "Restored UI config, ${summary.restoredPresets} presets, ${summary.restoredTemplates} templates, ${summary.restoredPinnedRepos} pinned repos${if (summary.restoredAiConfig) " & AI config" else ""}.")
            },
            onFailure = { e ->
                _isError.value = true
                _statusMessage.value = e.message ?: I18nCatalog.t("解密或恢复失败", "Decryption or restore failed")
            }
        )
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityBackupSheet(
    onDismiss: () -> Unit,
    viewModel: SecurityBackupViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    val isLockEnabled by viewModel.isAppLockEnabled.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isError by viewModel.isError.collectAsStateWithLifecycle()

    var pendingExportPassphrase by remember { mutableStateOf("") }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && pendingExportPassphrase.isNotBlank()) {
            viewModel.exportBackupToUri(context, uri, pendingExportPassphrase)
            pendingExportPassphrase = ""
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    AppModalBottomSheet(onDismissRequest = {
        viewModel.clearStatus()
        onDismiss()
    }) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(_i18n.t("应用锁与加密备份"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.clearStatus()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(_i18n.t("生物识别应用锁"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = _i18n.t("启动 GitDesk 时验证指纹、面容或设备锁屏密码，保护 Token、签名密钥与 AI Key"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isLockEnabled,
                            onCheckedChange = { target ->
                                if (target) {
                                    if (!viewModel.appLockManager.canAuthenticate(context)) {
                                        viewModel.reportError(_i18n.t("当前设备未设置指纹、面容或锁屏密码，无法开启应用锁"))
                                    } else {
                                        viewModel.appLockManager.authenticate(
                                            context = context,
                                            title = _i18n.t("开启 GitDesk 应用锁"),
                                            subtitle = _i18n.t("验证通过后将在启动时要求解锁"),
                                            onSuccess = { viewModel.setAppLockEnabled(true) },
                                            onError = { msg -> viewModel.reportError(msg) }
                                        )
                                    }
                                } else {
                                    viewModel.appLockManager.authenticate(
                                        context = context,
                                        title = _i18n.t("关闭 GitDesk 应用锁"),
                                        subtitle = _i18n.t("请验证身份以关闭应用锁"),
                                        onSuccess = { viewModel.setAppLockEnabled(false) },
                                        onError = { msg -> viewModel.reportError(msg) }
                                    )
                                }
                            }
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(_i18n.t("口令加密配置备份与恢复"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = _i18n.t("使用 PBKDF2-SHA256 + AES-256-GCM 加密导出您的主题/布局定制、推送预设、签名密钥模板、置顶仓库与 AI 配置，换机时一键恢复。"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showExportDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("导出备份"))
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("导入恢复"))
                            }
                        }
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showExportDialog) {
        var pass by remember { mutableStateOf("") }
        var passConfirm by remember { mutableStateOf("") }
        val valid = pass.length >= 4 && pass == passConfirm
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(_i18n.t("设置备份加密口令")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text(_i18n.t("加密口令（至少 4 位）")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passConfirm,
                        onValueChange = { passConfirm = it },
                        label = { Text(_i18n.t("确认加密口令")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (passConfirm.isNotEmpty() && pass != passConfirm) {
                        Text(_i18n.t("两次输入的口令不一致"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExportPassphrase = pass
                        showExportDialog = false
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        exportLauncher.launch("gitdesk-backup-$stamp.gitdesk")
                    },
                    enabled = valid
                ) { Text(_i18n.t("选择保存位置")) }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }

    pendingImportUri?.let { importUri ->
        var pass by remember(importUri) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text(_i18n.t("输入备份解密口令")) },
            text = {
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(_i18n.t("解密口令")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importBackupFromUri(context, importUri, pass)
                        pendingImportUri = null
                    },
                    enabled = pass.isNotBlank()
                ) { Text(_i18n.t("解密并恢复")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text(_i18n.t("取消")) }
            }
        )
    }
}
