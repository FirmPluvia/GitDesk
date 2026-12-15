package starx.app.gitdesk.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import starx.app.gitdesk.data.remote.ApiRateLimitParser
import starx.app.gitdesk.data.remote.ApiRateLimitSnapshot
import starx.app.gitdesk.ui.i18n.LocalStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TokenQuotaDashboardCard(
    snapshot: ApiRateLimitSnapshot,
    accountScopes: List<String>,
    isChecking: Boolean,
    errorMessage: String?,
    onCheckNow: () -> Unit
) {
    val _i18n = LocalStrings.current
    val isEnglish = _i18n.t("zh", "en") == "en"
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(snapshot.resetEpochSeconds, snapshot.hasData) {
        if (!snapshot.hasData) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val effectiveScopes = remember(snapshot.scopes, snapshot.hasScopesHeader, accountScopes) {
        if (snapshot.hasScopesHeader) {
            snapshot.scopes
        } else {
            accountScopes.flatMap { ApiRateLimitParser.parseScopesHeader(it) }.distinct()
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = _i18n.t("Token 权限与 API 配额", "Token Scopes & API Quota"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = _i18n.t("实时追踪每小时 API 限额、重置倒计时与推荐权限", "Live hourly API quota, reset countdown & scopes"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onCheckNow,
                    enabled = !isChecking
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(_i18n.t("立即检测", "Check"))
                }
            }

            if (snapshot.hasData) {
                val quotaColor = when {
                    snapshot.isCriticalQuota -> MaterialTheme.colorScheme.error
                    snapshot.isLowQuota -> Color(0xFFD97706)
                    else -> MaterialTheme.colorScheme.primary
                }
                val countdown = ApiRateLimitParser.formatResetCountdown(
                    resetEpochSeconds = snapshot.resetEpochSeconds,
                    nowEpochMs = nowMs,
                    isEnglish = isEnglish
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = _i18n.t(
                            "剩余 ${snapshot.remaining} / ${snapshot.limit}",
                            "${snapshot.remaining} / ${snapshot.limit} left"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = quotaColor
                    )
                    Text(
                        text = _i18n.t("重置: $countdown", "Resets: $countdown"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { snapshot.remainingFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = quotaColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            } else {
                Text(
                    text = _i18n.t(
                        "尚未捕获 API 配额，点击右上角「立即检测」或在任意页面刷新数据即可自动更新。",
                        "No API quota captured yet. Tap Check above or refresh any page to update automatically."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (effectiveScopes.isNotEmpty()) {
                Text(
                    text = _i18n.t("推荐权限自检", "Recommended Scopes Check"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ApiRateLimitParser.RECOMMENDED_SCOPES.forEach { req ->
                        val granted = ApiRateLimitParser.hasScopeSatisfied(effectiveScopes, req.scope)
                        val bg = if (granted) {
                            Color(0x1F2EA043)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                        val fg = if (granted) {
                            Color(0xFF238636)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = req.scope,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = fg
                                )
                            }
                        }
                    }
                }
                val extraScopes = effectiveScopes.filter { granted ->
                    ApiRateLimitParser.RECOMMENDED_SCOPES.none { it.scope.equals(granted, ignoreCase = true) }
                }
                if (extraScopes.isNotEmpty()) {
                    Text(
                        text = _i18n.t(
                            "已附带其他权限: ${extraScopes.joinToString(", ")}",
                            "Other scopes: ${extraScopes.joinToString(", ")}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (snapshot.hasData && !snapshot.hasScopesHeader) {
                Text(
                    text = _i18n.t(
                        "当前为 Fine-grained PAT（细粒度令牌），GitHub 不返回 X-OAuth-Scopes 响应头，具体权限以令牌配置为准。",
                        "Fine-grained PAT detected: GitHub omits X-OAuth-Scopes headers; permissions follow your token configuration."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
