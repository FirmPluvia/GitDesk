package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import starx.app.gitdesk.domain.model.AppLanguage
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LanguageSettingsSheet(
    config: UiCustomizationConfig,
    customOverridesCount: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleFullChineseTerms: (Boolean) -> Unit,
    onImportCustomJson: (String) -> Result<Int>,
    onExportTemplateJson: (Map<String, String>) -> String,
    onClearCustomOverrides: () -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    val strings = LocalStrings.current
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error(_i18n.t("无法读取所选 JSON 文件"))
                onImportCustomJson(raw).getOrThrow()
            }.onSuccess { count ->
                isError = false
                feedbackMessage = I18nCatalog.t("已成功导入 $count 条自定义翻译并实时生效", "Imported $count custom translations and applied")
            }.onFailure { err ->
                isError = true
                feedbackMessage = I18nCatalog.t("导入失败：${err.message ?: "JSON 格式错误"}", "Import failed: ${err.message ?: "Invalid JSON"}")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val jsonText = onExportTemplateJson(strings.entries)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(jsonText)
                } ?: error(_i18n.t("无法写入目标文件"))
            }.onSuccess {
                isError = false
                feedbackMessage = I18nCatalog.t("已导出翻译模板（共 ${strings.entries.size} 项键名），编辑任意键值后即可导入覆盖", "Exported translation template (${strings.entries.size} keys)")
            }.onFailure { err ->
                isError = true
                feedbackMessage = I18nCatalog.t("导出失败：${err.message ?: "写入异常"}", "Export failed: ${err.message ?: "Write error"}")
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
                title = { Text(strings["settings.language_title"], fontWeight = FontWeight.SemiBold) },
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
                Text(_i18n.t("基础语言"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectLanguage(lang) }
                            ) {
                                RadioButton(
                                    selected = config.appLanguage == lang,
                                    onClick = { onSelectLanguage(lang) }
                                )
                                Text(lang.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Text(_i18n.t("专业术语翻译模式"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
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
                                Text(_i18n.t("全量翻译为中文"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = _i18n.t("关闭时保留 Actions、Issues、PR、Secrets、Fork 等开发术语；开启后全部替换为中文译名"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = config.fullChineseTerms,
                                onCheckedChange = onToggleFullChineseTerms
                            )
                        }

                        HorizontalDivider()

                        Text(_i18n.t("当前生效术语预览"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            I18nCatalog.termKeys.take(12).forEach { key ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(strings[key], style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Text(_i18n.t("自定义翻译配置文件 (JSON)"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (customOverridesCount > 0) {
                                _i18n.t("当前已加载 $customOverridesCount 条自定义翻译覆盖（优先级最高，实时生效）", "$customOverridesCount custom translation overrides loaded (highest priority)")
                            } else {
                                _i18n.t("支持局部覆盖：导出模板 JSON 后，只保留并修改你想替换的词汇再导入即可，也支持导入完整第三方语言包。")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(_i18n.t("导入自定义翻译 (.json)"))
                        }

                        OutlinedButton(
                            onClick = { exportLauncher.launch("gitdesk_i18n.json") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(_i18n.t("导出当前翻译模板 (.json)"))
                        }

                        if (customOverridesCount > 0) {
                            OutlinedButton(
                                onClick = {
                                    onClearCustomOverrides()
                                    isError = false
                                    feedbackMessage = _i18n.t("已清空自定义翻译，恢复为内置词表")
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("清空自定义翻译覆盖"))
                            }
                        }
                    }
                }

                if (!feedbackMessage.isNullOrBlank()) {
                    Text(
                        text = feedbackMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
