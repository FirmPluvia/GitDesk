package starx.app.gitdesk.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.ui.i18n.LocalStrings

internal enum class FriendlyErrorKind {
    RATE_LIMIT,
    AUTH_INVALID,
    NETWORK,
    GENERIC
}

internal fun classifyGitHubError(message: String): FriendlyErrorKind {
    val lower = message.lowercase()
    return when {
        "rate limit" in lower || "403" in lower && "limit" in lower || "限流" in lower -> FriendlyErrorKind.RATE_LIMIT
        "401" in lower || "bad credentials" in lower || "unauthorized" in lower || "token" in lower && "invalid" in lower -> FriendlyErrorKind.AUTH_INVALID
        "timeout" in lower || "timed out" in lower || "unable to resolve" in lower ||
            "failed to connect" in lower || "connectexception" in lower || "ssl" in lower ||
            "eof" in lower || "network" in lower || "网络" in lower || "超时" in lower -> FriendlyErrorKind.NETWORK
        else -> FriendlyErrorKind.GENERIC
    }
}

@Composable
fun FriendlyErrorCard(
    errorMessage: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onLoginClick: (() -> Unit)? = null
) {
    val _i18n = LocalStrings.current
    val kind = classifyGitHubError(errorMessage)

    val (icon, title, hint) = when (kind) {
        FriendlyErrorKind.RATE_LIMIT -> Triple(
            Icons.Default.Speed,
            _i18n.t("触发 GitHub API 频率限制", "GitHub API Rate Limit Reached"),
            _i18n.t(
                "未登录访客每小时仅限 60 次请求，登录 GitHub 账号后可提升至 5,000 次/小时。",
                "Unauthenticated requests are limited to 60/hour. Sign in to raise the quota to 5,000/hour."
            )
        )
        FriendlyErrorKind.AUTH_INVALID -> Triple(
            Icons.Default.Key,
            _i18n.t("登录凭据已失效或权限不足", "Credentials Expired or Unauthorized"),
            _i18n.t(
                "请检查 Personal Access Token 是否过期，或前往设置重新登录账号。",
                "Your Personal Access Token may be expired or revoked. Please sign in again."
            )
        )
        FriendlyErrorKind.NETWORK -> Triple(
            Icons.Default.CloudOff,
            _i18n.t("网络连接异常或超时", "Network Connection Failed"),
            _i18n.t(
                "无法稳定访问 GitHub API，可在「设置 → 下载与网络加速」中开启 API 加速代理后重试。",
                "Unable to reach GitHub API. Try enabling API proxy acceleration in Settings or check your network."
            )
        )
        FriendlyErrorKind.GENERIC -> Triple(
            Icons.Default.WarningAmber,
            _i18n.t("加载失败", "Failed to Load"),
            _i18n.t("请稍后重试，或检查当前网络与仓库权限。", "Please retry in a moment or verify network and repository permissions.")
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 3
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onRetry != null) {
                    Button(onClick = onRetry) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(_i18n.t("重试", "Retry"))
                    }
                }
                if ((kind == FriendlyErrorKind.RATE_LIMIT || kind == FriendlyErrorKind.AUTH_INVALID) && onLoginClick != null) {
                    OutlinedButton(onClick = onLoginClick) {
                        Text(_i18n.t("去登录", "Sign In"))
                    }
                }
            }
        }
    }
}
