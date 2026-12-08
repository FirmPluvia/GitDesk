package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import starx.app.gitdesk.domain.model.RepoSecret
import starx.app.gitdesk.domain.model.RepoVariable
import starx.app.gitdesk.ui.screen.settings.SecretTemplatesSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoSecretsSheet(
    viewModel: SecretsViewModel,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()

    var showTemplatesManager by remember { mutableStateOf(false) }
    var editingSecretName by remember { mutableStateOf<String?>(null) }
    var showCreateSecretDialog by remember { mutableStateOf(false) }
    var deletingSecret by remember { mutableStateOf<RepoSecret?>(null) }
    var showVariablesTab by remember { mutableStateOf(false) }
    var showCreateVarDialog by remember { mutableStateOf(false) }
    var editingVariable by remember { mutableStateOf<RepoVariable?>(null) }
    var deletingVariable by remember { mutableStateOf<RepoVariable?>(null) }
    val clipboard = LocalClipboardManager.current

    val existingNames = remember(state.secrets) { state.secrets.map { it.name }.toSet() }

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
                            text = "Secrets & Variables",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${state.owner}/${state.repoName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (showVariablesTab) showCreateVarDialog = true else showCreateSecretDialog = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = if (showVariablesTab) _i18n.t("新建 Variable") else _i18n.t("新建 Secret"))
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            if (state.isLoading || state.isSubmitting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = !showVariablesTab,
                    onClick = { showVariablesTab = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("Secrets (${state.secrets.size})")
                }
                SegmentedButton(
                    selected = showVariablesTab,
                    onClick = { showVariablesTab = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("Variables (${state.variables.size})")
                }
            }

            if (showVariablesTab) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.errorMessage != null) {
                        item { Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                    if (state.statusMessage != null) {
                        item { Text(state.statusMessage!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) }
                    }
                    if (state.variables.isEmpty()) {
                        item {
                            Text(
                                text = _i18n.t("该仓库暂无 Actions Variables（明文环境变量），可点击右上角 + 新建。"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.variables, key = { it.name }) { variable ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(variable.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = variable.value,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(variable.value)) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = _i18n.t("复制值"), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { editingVariable = variable }) {
                                        Icon(Icons.Default.Edit, contentDescription = _i18n.t("编辑"), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deletingVariable = variable }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = _i18n.t("删除"), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            } else
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.errorMessage != null) {
                    item {
                        Text(
                            text = state.errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (state.statusMessage != null) {
                    item {
                        Text(
                            text = state.statusMessage!!,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 1. 签名模板一键匹配与批量写入
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = _i18n.t("本地签名模板一键写入"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { showTemplatesManager = true }) {
                            Text(_i18n.t("管理模板"))
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (templates.isEmpty()) {
                                Text(
                                    text = _i18n.t("尚未导入签名密钥模板。可导入 .jks / .keystore 文件并自动匹配仓库 Secret 名称（支持前缀过滤）。"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { showTemplatesManager = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(_i18n.t("导入签名模板 (.jks / .keystore)"))
                                }
                            } else {
                                Text(_i18n.t("选择签名模板"), style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(templates, key = { it.id }) { tpl ->
                                        FilterChip(
                                            selected = state.selectedTemplateId == tpl.id,
                                            onClick = { viewModel.selectTemplate(tpl.id) },
                                            label = { Text(tpl.title) }
                                        )
                                    }
                                }

                                if (state.mappingPreview.detectedPrefixes.isNotEmpty()) {
                                    Text(_i18n.t("检测到命名缀（点击过滤）"), style = MaterialTheme.typography.labelMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = state.selectedPrefix == null,
                                                onClick = { viewModel.selectPrefix(null) },
                                                label = { Text(_i18n.t("自动匹配")) }
                                            )
                                        }
                                        items(state.mappingPreview.detectedPrefixes) { prefix ->
                                            FilterChip(
                                                selected = state.selectedPrefix == prefix,
                                                onClick = { viewModel.selectPrefix(prefix) },
                                                label = { Text(prefix) }
                                            )
                                        }
                                    }
                                }

                                Text(_i18n.t("目标 Secret 名称映射"), style = MaterialTheme.typography.labelMedium)
                                SecretMappingField(
                                    label = "Keystore Base64",
                                    value = state.customKeystoreBase64Name,
                                    existsInRepo = state.customKeystoreBase64Name.trim() in existingNames,
                                    onValueChange = {
                                        viewModel.updateMappingNames(
                                            it,
                                            state.customKeystorePasswordName,
                                            state.customKeyAliasName,
                                            state.customKeyPasswordName
                                        )
                                    }
                                )
                                SecretMappingField(
                                    label = "Store Password",
                                    value = state.customKeystorePasswordName,
                                    existsInRepo = state.customKeystorePasswordName.trim() in existingNames,
                                    onValueChange = {
                                        viewModel.updateMappingNames(
                                            state.customKeystoreBase64Name,
                                            it,
                                            state.customKeyAliasName,
                                            state.customKeyPasswordName
                                        )
                                    }
                                )
                                SecretMappingField(
                                    label = "Key Alias",
                                    value = state.customKeyAliasName,
                                    existsInRepo = state.customKeyAliasName.trim() in existingNames,
                                    onValueChange = {
                                        viewModel.updateMappingNames(
                                            state.customKeystoreBase64Name,
                                            state.customKeystorePasswordName,
                                            it,
                                            state.customKeyPasswordName
                                        )
                                    }
                                )
                                SecretMappingField(
                                    label = "Key Password",
                                    value = state.customKeyPasswordName,
                                    existsInRepo = state.customKeyPasswordName.trim() in existingNames,
                                    onValueChange = {
                                        viewModel.updateMappingNames(
                                            state.customKeystoreBase64Name,
                                            state.customKeystorePasswordName,
                                            state.customKeyAliasName,
                                            it
                                        )
                                    }
                                )

                                Button(
                                    onClick = viewModel::applySelectedTemplate,
                                    enabled = !state.isSubmitting,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (state.isSubmitting) _i18n.t("正在加密写入…") else _i18n.t("一键加密并写入 4 项签名密钥"))
                                }
                            }
                        }
                    }
                }

                // 2. 仓库现有 Secrets 列表
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = _i18n.t("仓库现有 Secrets (${state.secrets.size})", "Repository Secrets (${state.secrets.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (state.isLoading && state.secrets.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (state.secrets.isEmpty()) {
                    item {
                        Text(
                            text = _i18n.t("该仓库暂无 Actions Secrets"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.secrets, key = { it.name }) { secret ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = secret.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (secret.updatedAt.isNotBlank()) {
                                        Text(
                                            text = _i18n.t("更新于 ${secret.updatedAt.take(10)}", "Updated ${secret.updatedAt.take(10)}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { editingSecretName = secret.name }) {
                                    Icon(Icons.Default.Edit, contentDescription = _i18n.t("更新值"))
                                }
                                IconButton(onClick = { deletingSecret = secret }) {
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

    if (showCreateSecretDialog || editingSecretName != null) {
        val isEdit = editingSecretName != null
        var nameInput by remember(editingSecretName) { mutableStateOf(editingSecretName ?: "") }
        var valueInput by remember(editingSecretName) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = {
                showCreateSecretDialog = false
                editingSecretName = null
            },
            title = { Text(if (isEdit) _i18n.t("更新 Secret: $editingSecretName", "Update Secret: $editingSecretName") else _i18n.t("新建 Repository Secret")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.uppercase().replace(" ", "_") },
                        label = { Text(_i18n.t("Secret 名称")) },
                        enabled = !isEdit,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = valueInput,
                        onValueChange = { valueInput = it },
                        label = { Text(_i18n.t("Secret 明文值（将在本地加密后上传）")) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.upsertSingleSecret(nameInput, valueInput)
                        showCreateSecretDialog = false
                        editingSecretName = null
                    },
                    enabled = nameInput.isNotBlank() && valueInput.isNotEmpty()
                ) {
                    Text(_i18n.t("加密保存"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateSecretDialog = false
                        editingSecretName = null
                    }
                ) {
                    Text(_i18n.t("取消"))
                }
            }
        )
    }

    if (deletingSecret != null) {
        val target = deletingSecret!!
        AlertDialog(
            onDismissRequest = { deletingSecret = null },
            title = { Text(_i18n.t("删除 Secret")) },
            text = { Text(_i18n.t("确认删除仓库 Secret「${target.name}」吗？相关 Workflow 将无法读取该密钥。", "Delete repository secret \"${target.name}\"? Workflows will no longer be able to read it.")) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSecret(target.name)
                        deletingSecret = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(_i18n.t("删除"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSecret = null }) {
                    Text(_i18n.t("取消"))
                }
            }
        )
    }

    if (showCreateVarDialog || editingVariable != null) {
        val isEdit = editingVariable != null
        var varName by remember(editingVariable?.name) { mutableStateOf(editingVariable?.name ?: "") }
        var varVal by remember(editingVariable?.name) { mutableStateOf(editingVariable?.value ?: "") }

        AlertDialog(
            onDismissRequest = {
                showCreateVarDialog = false
                editingVariable = null
            },
            title = { Text(if (isEdit) _i18n.t("编辑 Variable: ${editingVariable?.name}", "Edit Variable: ${editingVariable?.name}") else _i18n.t("新建 Actions Variable")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = varName,
                        onValueChange = { varName = it.uppercase().replace(" ", "_") },
                        label = { Text(_i18n.t("变量名称 (Name)")) },
                        enabled = !isEdit,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = varVal,
                        onValueChange = { varVal = it },
                        label = { Text(_i18n.t("变量值 (Value)")) },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.upsertVariable(varName, varVal, isEdit)
                        showCreateVarDialog = false
                        editingVariable = null
                    },
                    enabled = varName.isNotBlank()
                ) { Text(_i18n.t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateVarDialog = false
                    editingVariable = null
                }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (deletingVariable != null) {
        val target = deletingVariable!!
        AlertDialog(
            onDismissRequest = { deletingVariable = null },
            title = { Text(_i18n.t("删除 Variable")) },
            text = { Text(_i18n.t("确认删除环境变量「${target.name}」吗？", "Delete variable \"${target.name}\"?")) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteVariable(target.name)
                        deletingVariable = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(_i18n.t("删除")) }
            },
            dismissButton = {
                TextButton(onClick = { deletingVariable = null }) { Text(_i18n.t("取消")) }
            }
        )
    }

    if (showTemplatesManager) {
        SecretTemplatesSheet(
            templates = templates,
            onSaveTemplate = viewModel::saveTemplate,
            onDeleteTemplate = viewModel::deleteTemplate,
            onDismiss = { showTemplatesManager = false }
        )
    }
}

@Composable
private fun SecretMappingField(
    label: String,
    value: String,
    existsInRepo: Boolean,
    onValueChange: (String) -> Unit
) {
    val _i18n = LocalStrings.current
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.uppercase().replace(" ", "_")) },
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            Surface(
                color = if (existsInRepo) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = if (existsInRepo) _i18n.t("覆盖") else _i18n.t("新建"),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    color = if (existsInRepo) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}
