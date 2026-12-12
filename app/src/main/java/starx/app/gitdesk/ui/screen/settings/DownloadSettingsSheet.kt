package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.domain.model.ReleaseApkBehavior
import starx.app.gitdesk.domain.model.UiCustomizationConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadSettingsSheet(
    config: UiCustomizationConfig,
    onUpdateConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    var proxyInput by remember(config.downloadProxyBaseUrl) { mutableStateOf(config.downloadProxyBaseUrl) }

    val dirPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val displayName = DocumentFile.fromTreeUri(context, uri)?.name
                ?: uri.lastPathSegment?.substringAfterLast(':')
                ?: _i18n.t("自定义目录")
            onUpdateConfig {
                it.copy(
                    downloadDirUri = uri.toString(),
                    downloadDirDisplayName = displayName
                )
            }
        }
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(_i18n.t("下载与加速设置"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Custom Download Directory
                Text(_i18n.t("文件下载保存目录"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = _i18n.t("当前目录：${config.downloadDirDisplayName.ifBlank { "Download/GitDesk" }}", "Current folder: ${config.downloadDirDisplayName.ifBlank { "Download/GitDesk" }}"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = _i18n.t("统一适用于所有可下载资源：Release 附件、源码 ZIP、Actions 构建产物、代码浏览器文件与发版向导 APK。", "Applies to all downloadable resources: Release assets, source ZIPs, Actions artifacts, Code Browser files, and Release Wizard APKs."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { dirPicker.launch(null) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("修改下载目录"))
                            }
                            if (config.downloadDirUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(downloadDirUri = "", downloadDirDisplayName = "Download/GitDesk")
                                        }
                                    }
                                ) {
                                    Text(_i18n.t("恢复默认"))
                                }
                            }
                        }
                    }
                }

                // 2. Release APK Action Behavior
                Text(_i18n.t("Release APK 点击行为"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        ReleaseApkBehavior.entries.forEach { mode ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateConfig { it.copy(releaseApkBehavior = mode) }
                                    }
                            ) {
                                RadioButton(
                                    selected = config.releaseApkBehavior == mode,
                                    onClick = { onUpdateConfig { it.copy(releaseApkBehavior = mode) } }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(_i18n.t(mode.label), style = MaterialTheme.typography.bodyMedium)
                                    Text(_i18n.t(mode.description), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // 3. GitHub Download Acceleration Proxy
                Text(_i18n.t("GitHub 下载加速代理"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(_i18n.t("开启下载加速代理"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = _i18n.t("加速 Release 文件、分支源码 ZIP、Raw 文件与更新包下载（默认 https://gh.dpik.top/）"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = config.enableDownloadProxy,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(enableDownloadProxy = enabled) }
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
                                Text(_i18n.t("GitHub API 同步走代理"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = _i18n.t("将 api.github.com 请求转发至下方代理节点；注意第三方代理会经手请求头，仅建议直连受限时开启"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = config.enableApiProxy,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(enableApiProxy = enabled) }
                                }
                            )
                        }

                        HorizontalDivider()

                        OutlinedTextField(
                            value = proxyInput,
                            onValueChange = { proxyInput = it },
                            label = { Text(_i18n.t("代理节点地址（以 / 结尾）")) },
                            placeholder = { Text(DownloadProxyHelper.DEFAULT_PROXY_URL) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val clean = proxyInput.trim().let {
                                        if (it.isBlank()) DownloadProxyHelper.DEFAULT_PROXY_URL
                                        else if (it.endsWith("/")) it else "$it/"
                                    }
                                    proxyInput = clean
                                    onUpdateConfig { it.copy(downloadProxyBaseUrl = clean) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(_i18n.t("保存加速节点"))
                            }
                            OutlinedButton(
                                onClick = {
                                    proxyInput = DownloadProxyHelper.DEFAULT_PROXY_URL
                                    onUpdateConfig { it.copy(downloadProxyBaseUrl = DownloadProxyHelper.DEFAULT_PROXY_URL) }
                                }
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(_i18n.t("默认节点"))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
