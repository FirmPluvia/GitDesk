package starx.app.gitdesk.ui.screen.settings

import starx.app.gitdesk.ui.i18n.LocalStrings

import starx.app.gitdesk.ui.components.AppModalBottomSheet
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.model.GitHubUserProfile

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsSheet(
    account: GitHubAccount?,
    profile: GitHubUserProfile?,
    isLoading: Boolean,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onSave: (name: String, bio: String, company: String, location: String, blog: String) -> Unit,
    onDismiss: () -> Unit
) {
    val _i18n = LocalStrings.current
    val context = LocalContext.current

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = { Text(_i18n.t("个人资料与账号权限"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = _i18n.t("关闭"))
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = _i18n.t("刷新"))
                    }
                }
            )

            if (isLoading || isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (isLoading && profile == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                var name by remember(profile?.id, profile?.name) { mutableStateOf(profile?.name ?: account?.name.orEmpty()) }
                var bio by remember(profile?.id, profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
                var company by remember(profile?.id, profile?.company) { mutableStateOf(profile?.company.orEmpty()) }
                var location by remember(profile?.id, profile?.location) { mutableStateOf(profile?.location.orEmpty()) }
                var blog by remember(profile?.id, profile?.blog) { mutableStateOf(profile?.blog.orEmpty()) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 头像与账号概览
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = profile?.avatarUrl ?: account?.avatarUrl,
                                    contentDescription = _i18n.t("头像"),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (profile?.name?.ifBlank { null } ?: account?.name ?: account?.login).orEmpty(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "@${profile?.login ?: account?.login.orEmpty()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (profile != null) {
                                        Text(
                                            text = _i18n.t("关注者 ${profile.followers} • 正在关注 ${profile.following} • 公开仓库 ${profile.publicRepos}", "Followers ${profile.followers} • Following ${profile.following} • Public repos ${profile.publicRepos}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/settings/profile"))
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(_i18n.t("前往 GitHub 网页修改头像"))
                            }
                            Text(
                                text = _i18n.t("注：GitHub REST API 暂不支持第三方客户端直接上传头像文件，点击上方按钮可在官方网页更换头像。"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (statusMessage != null) {
                        Text(statusMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }

                    Text(_i18n.t("可编辑个人资料"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(_i18n.t("显示名称 (Name)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(_i18n.t("个人简介 (Bio)")) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text(_i18n.t("公司 / 组织 (Company)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(_i18n.t("所在地 (Location)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = blog,
                        onValueChange = { blog = it },
                        label = { Text(_i18n.t("个人主页 / 博客 (Blog)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val emailText = profile?.email?.ifBlank { null } ?: account?.email
                    if (!emailText.isNullOrBlank()) {
                        Text(
                            text = _i18n.t("公开邮箱：$emailText", "Public email: $emailText"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onSave(name, bio, company, location, blog) },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isSaving) _i18n.t("保存中…") else _i18n.t("保存个人资料"))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(_i18n.t("当前 Token 权限详情"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    val scopes = account?.scopes.orEmpty()
                    if (scopes.isEmpty()) {
                        Text(
                            text = _i18n.t("Fine-grained PAT 或默认权限（未返回 X-OAuth-Scopes 头）"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            scopes.forEach { scope ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(scope, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
