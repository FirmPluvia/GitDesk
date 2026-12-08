package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretTemplatesSheet(
    templates: List<SigningSecretTemplate>,
    onSaveTemplate: (SigningSecretTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    var editingTemplate by remember { mutableStateOf<SigningSecretTemplate?>(null) }
    var syncingTemplate by remember { mutableStateOf<SigningSecretTemplate?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(_i18n.t("签名密钥模板"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = _i18n.t("新建模板"))
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = _i18n.t("导入 .jks / .keystore 文件并加密保存于本机，可在任意仓库的 Actions Secrets 中一键匹配后缀并批量写入。"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (templates.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(_i18n.t("暂无签名密钥模板"), style = MaterialTheme.typography.titleSmall)
                                Button(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(_i18n.t("导入 .jks / .keystore"))
                                }
                            }
                        }
                    }
                } else {
                    items(templates, key = { it.id }) { tpl ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = _i18n.t("文件: ${tpl.keystoreFileName.ifBlank { "未命名" }} • Alias: ${tpl.keyAlias}", "File: ${tpl.keystoreFileName.ifBlank { "Untitled" }} • Alias: ${tpl.keyAlias}"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = _i18n.t("Base64 长度: ${tpl.keystoreBase64.length} 字符", "Base64 length: ${tpl.keystoreBase64.length} chars"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { syncingTemplate = tpl }) {
                                    Icon(Icons.Default.Sync, contentDescription = _i18n.t("批量同步到多仓库"), tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { editingTemplate = tpl }) {
                                    Icon(Icons.Default.Edit, contentDescription = _i18n.t("编辑"))
                                }
                                IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = _i18n.t("删除"),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showCreateDialog || editingTemplate != null) {
        TemplateEditorDialog(
            initial = editingTemplate,
            onDismiss = {
                showCreateDialog = false
                editingTemplate = null
            },
            onSave = { tpl ->
                onSaveTemplate(tpl)
                showCreateDialog = false
                editingTemplate = null
            }
        )
    }

    syncingTemplate?.let { tpl ->
        BatchSecretsSyncSheet(
            template = tpl,
            onDismiss = { syncingTemplate = null }
        )
    }
}

@Composable
private fun TemplateEditorDialog(
    initial: SigningSecretTemplate?,
    onDismiss: () -> Unit,
    onSave: (SigningSecretTemplate) -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var fileName by remember(initial?.id) { mutableStateOf(initial?.keystoreFileName ?: "") }
    var keystoreBase64 by remember(initial?.id) { mutableStateOf(initial?.keystoreBase64 ?: "") }
    var keystorePassword by remember(initial?.id) { mutableStateOf(initial?.keystorePassword ?: "") }
    var keyAlias by remember(initial?.id) { mutableStateOf(initial?.keyAlias ?: "") }
    var keyPassword by remember(initial?.id) { mutableStateOf(initial?.keyPassword ?: "") }
    var fileError by remember { mutableStateOf<String?>(null) }

    val jksPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error(_i18n.t("无法读取所选文件"))
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val resolvedName = resolveFileName(context, uri)
                keystoreBase64 = b64
                fileName = resolvedName
                if (title.isBlank()) {
                    title = resolvedName.substringBeforeLast('.')
                }
                fileError = null
            }.onFailure {
                fileError = it.message ?: _i18n.t("读取文件失败")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) _i18n.t("新建签名密钥模板") else _i18n.t("编辑签名密钥模板")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(_i18n.t("模板名称（例如：GitDesk 正式签名）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { jksPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (fileName.isNotBlank()) _i18n.t("已选择: $fileName", "Selected: $fileName") else _i18n.t("选择 .jks / .keystore 文件")
                    )
                }
                if (fileError != null) {
                    Text(fileError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(
                    value = keystorePassword,
                    onValueChange = { keystorePassword = it },
                    label = { Text(_i18n.t("Keystore 密码 (KEYSTORE_PASSWORD)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyAlias,
                    onValueChange = { keyAlias = it },
                    label = { Text("Key Alias (KEY_ALIAS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyPassword,
                    onValueChange = { keyPassword = it },
                    label = { Text(_i18n.t("Key 密码 (KEY_PASSWORD)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        SigningSecretTemplate(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            title = title.trim().ifBlank { fileName.ifBlank { _i18n.t("签名模板") } },
                            keystoreFileName = fileName,
                            keystoreBase64 = keystoreBase64,
                            keystorePassword = keystorePassword,
                            keyAlias = keyAlias.trim(),
                            keyPassword = keyPassword
                        )
                    )
                },
                enabled = keystoreBase64.isNotBlank() && keyAlias.isNotBlank()
            ) {
                Text(_i18n.t("保存模板"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(_i18n.t("取消")) }
        }
    )
}

private fun resolveFileName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx) ?: "keystore.jks"
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "keystore.jks"
}
