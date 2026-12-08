package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import starx.app.gitdesk.data.local.AiAssistantConfig
import starx.app.gitdesk.data.local.AiAssistantStorage
import starx.app.gitdesk.data.local.SavedAiPreset
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import javax.inject.Inject

@HiltViewModel
class AiSettingsViewModel @Inject constructor(
    private val storage: AiAssistantStorage,
    private val client: AiAssistantClient
) : ViewModel() {

    val config: StateFlow<AiAssistantConfig> = storage.config
    val savedPresets: StateFlow<List<SavedAiPreset>> = storage.presets

    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    fun save(config: AiAssistantConfig) {
        storage.saveConfig(config)
        _isError.value = false
        _statusMessage.value = I18nCatalog.t("AI 配置已加密保存", "AI settings encrypted & saved")
    }

    fun saveAsPreset(name: String, baseUrl: String, apiKey: String, model: String) {
        storage.savePreset(name, baseUrl, apiKey, model)
        _isError.value = false
        _statusMessage.value = I18nCatalog.t("已保存预设「${name.trim().ifBlank { model }}」", "Saved preset \"${name.trim().ifBlank { model }}\"")
    }

    fun applyPreset(presetId: String) {
        val applied = storage.applyPreset(presetId) ?: return
        _isError.value = false
        _statusMessage.value = I18nCatalog.t("已切换至预设「${applied.name}」", "Switched to preset \"${applied.name}\"")
    }

    fun deletePreset(presetId: String) {
        storage.deletePreset(presetId)
    }

    fun testConnection(draftConfig: AiAssistantConfig) {
        viewModelScope.launch {
            _isTesting.value = true
            _statusMessage.value = null
            _isError.value = false
            client.testConnection(draftConfig).fold(
                onSuccess = { reply ->
                    _isTesting.value = false
                    _isError.value = false
                    _statusMessage.value = I18nCatalog.t("连接成功！模型响应：$reply", "Connected! Model reply: $reply")
                },
                onFailure = { err ->
                    _isTesting.value = false
                    _isError.value = true
                    _statusMessage.value = err.message ?: I18nCatalog.t("连接失败", "Connection failed")
                }
            )
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}

private data class AiProviderPreset(
    val label: String,
    val baseUrl: String,
    val model: String
)

private val aiPresets = listOf(
    AiProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    AiProviderPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    AiProviderPreset("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash"),
    AiProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiSettingsSheet(
    onDismiss: () -> Unit,
    viewModel: AiSettingsViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val savedConfig by viewModel.config.collectAsStateWithLifecycle()
    val savedPresets by viewModel.savedPresets.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTesting.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isError by viewModel.isError.collectAsStateWithLifecycle()

    var enabled by remember(savedConfig) { mutableStateOf(savedConfig.enabled) }
    var baseUrl by remember(savedConfig) { mutableStateOf(savedConfig.baseUrl) }
    var apiKey by remember(savedConfig) { mutableStateOf(savedConfig.apiKey) }
    var model by remember(savedConfig) { mutableStateOf(savedConfig.model) }
    var showKey by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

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
                title = {
                    Text(
                        text = _i18n.t("AI 辅助设置"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(_i18n.t("启用 AI 辅助工作流"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = _i18n.t("支持 Actions 报错诊断、README 摘要/翻译、Commit Message 生成与 PR Diff 总结"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }

                Text(_i18n.t("快捷预设（OpenAI 兼容接口）"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    aiPresets.forEach { preset ->
                        AssistChip(
                            onClick = {
                                baseUrl = preset.baseUrl
                                model = preset.model
                                enabled = true
                            },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API Base URL") },
                    placeholder = { Text("https://api.openai.com/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(_i18n.t("API Key（本地 AES-256 加密存储）")) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showKey) _i18n.t("隐藏密钥") else _i18n.t("显示密钥")
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(_i18n.t("模型名称 (Model)")) },
                    placeholder = { Text("gpt-4o-mini / deepseek-chat / gemini-2.5-flash") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.testConnection(
                                AiAssistantConfig(
                                    enabled = true,
                                    baseUrl = baseUrl,
                                    apiKey = apiKey,
                                    model = model
                                )
                            )
                        },
                        enabled = !isTesting && baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (isTesting) _i18n.t("测试中…") else _i18n.t("测试连接"))
                    }

                    Button(
                        onClick = {
                            viewModel.save(
                                AiAssistantConfig(
                                    enabled = enabled,
                                    baseUrl = baseUrl,
                                    apiKey = apiKey,
                                    model = model
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(_i18n.t("保存配置"))
                    }
                }

                OutlinedButton(
                    onClick = { showSavePresetDialog = true },
                    enabled = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(_i18n.t("将当前配置存为模型预设"))
                }

                if (savedPresets.isNotEmpty()) {
                    Text(
                        _i18n.t("我的已保存预设（点击一键切换）"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    savedPresets.forEach { preset ->
                        val isActive = preset.baseUrl == savedConfig.baseUrl && preset.model == savedConfig.model
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.applyPreset(preset.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isActive) _i18n.t("${preset.name}（当前）", "${preset.name} (Active)") else preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${preset.model} • ${preset.baseUrl}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = _i18n.t("删除预设"),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = _i18n.t("提示：所有 AI 请求直接由本机发往你填写的 API 端点，不会附带 GitHub Token。"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf(model.substringAfterLast('/').ifBlank { _i18n.t("我的模型") }) }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(_i18n.t("保存模型预设")) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text(_i18n.t("预设名称（如 DeepSeek / 本地 Ollama）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSavePresetDialog = false
                        viewModel.saveAsPreset(presetName, baseUrl, apiKey, model)
                    },
                    enabled = presetName.isNotBlank()
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text(_i18n.t("取消")) }
            }
        )
    }
}
