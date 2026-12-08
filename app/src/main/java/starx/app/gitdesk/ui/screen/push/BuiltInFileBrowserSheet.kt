package starx.app.gitdesk.ui.screen.push

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import starx.app.gitdesk.domain.model.BrowserEntry
import starx.app.gitdesk.domain.model.FileSortOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuiltInFileBrowserSheet(
    currentPath: String,
    entries: List<BrowserEntry>,
    selectedPaths: Set<String>,
    showHidden: Boolean,
    sortOrder: FileSortOrder,
    searchQuery: String,
    isLoading: Boolean,
    errorMessage: String?,
    internalStoragePath: String,
    downloadPath: String,
    onNavigate: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleHidden: () -> Unit,
    onSortChange: (FileSortOrder) -> Unit,
    onSearchChange: (String) -> Unit,
    onConfirmSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var hasStoragePerm by remember { mutableStateOf(checkStoragePermission(context)) }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasStoragePerm = granted
        if (granted) onNavigate(currentPath)
    }


    LaunchedEffect(Unit) {
        hasStoragePerm = checkStoragePermission(context)
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp)
        ) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title = { Text(_i18n.t("内置文件管理器"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = {
                        val rootNorm = internalStoragePath.trimEnd('/')
                        val curNorm = currentPath.trimEnd('/')
                        val parent = java.io.File(curNorm).parent?.trimEnd('/')
                        if (parent != null && curNorm != rootNorm && (parent == rootNorm || parent.startsWith("$rootNorm/"))) {
                            onNavigate(parent)
                        } else {
                            onDismiss()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = _i18n.t("返回上一级"))
                    }
                },
                actions = {
                    IconButton(onClick = onToggleHidden) {
                        Icon(
                            imageVector = if (showHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = _i18n.t("显示/隐藏 . 文件")
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = _i18n.t("排序"))
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            FileSortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(_i18n.t(order.label)) },
                                    trailingIcon = {
                                        if (sortOrder == order) {
                                            Icon(Icons.Default.Check, contentDescription = null)
                                        }
                                    },
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSortChange(order)
                                    }
                                )
                            }
                        }
                    }
                }
            )

            if (!hasStoragePerm) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = _i18n.t("需要存储访问权限以浏览本地文件夹"),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            } else {
                                legacyPermLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                        }) {
                            Text(_i18n.t("去授权"))
                        }
                    }
                }
            }

            // Quick jump chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(onClick = { onNavigate(internalStoragePath) }, label = { Text(_i18n.t("内部存储")) })
                AssistChip(onClick = { onNavigate(downloadPath) }, label = { Text("Download") })

            }

            // Breadcrumbs
            BreadcrumbBar(currentPath = currentPath, rootPath = internalStoragePath, onNavigate = onNavigate)

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(_i18n.t("过滤当前目录文件…")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    errorMessage != null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                    entries.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(_i18n.t("目录为空"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(entries, key = { it.path }) { entry ->
                                val isSelected = selectedPaths.contains(entry.path)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (entry.isDirectory) {
                                                onNavigate(entry.path)
                                            } else {
                                                onToggleSelect(entry.path)
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { onToggleSelect(entry.path) }
                                    )
                                    Icon(
                                        imageVector = when {
                                            entry.isDirectory -> Icons.Default.Folder
                                            isArchiveName(entry.name) -> Icons.Default.Archive
                                            else -> Icons.Default.Description
                                        },
                                        contentDescription = null,
                                        tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (entry.isDirectory) FontWeight.Medium else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!entry.isDirectory) {
                                            Text(
                                                text = formatBytes(entry.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(_i18n.t("取消"))
                }
                Button(
                    onClick = onConfirmSelection,
                    enabled = selectedPaths.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(_i18n.t("确认选择 (${selectedPaths.size})", "Confirm (${selectedPaths.size})"))
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    currentPath: String,
    rootPath: String,
    onNavigate: (String) -> Unit
) {
    val _i18n = LocalStrings.current
    val rootNorm = rootPath.trimEnd('/')
    val curNorm = currentPath.trimEnd('/')
    val relative = if (curNorm.startsWith(rootNorm)) curNorm.removePrefix(rootNorm).trimStart('/') else ""
    val parts = relative.split("/").filter { it.isNotEmpty() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = _i18n.t("内部存储"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickable { onNavigate(rootNorm) }
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )
        var acc = rootNorm
        parts.forEach { part ->
            acc = "$acc/$part"
            val target = acc
            Text(" / ", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = part,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onNavigate(target) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

private fun checkStoragePermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

private fun isArchiveName(name: String): Boolean {
    val l = name.lowercase()
    return l.endsWith(".zip") || l.endsWith(".tar") || l.endsWith(".tar.gz") || l.endsWith(".tgz") || l.endsWith(".7z")
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.2f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
