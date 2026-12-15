package starx.app.gitdesk.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

data class ApiRateLimitSnapshot(
    val limit: Int = 0,
    val remaining: Int = 0,
    val resetEpochSeconds: Long = 0L,
    val scopes: List<String> = emptyList(),
    val hasScopesHeader: Boolean = false,
    val resource: String = "core",
    val lastUpdatedEpochMs: Long = 0L
) {
    val hasData: Boolean
        get() = limit > 0 && lastUpdatedEpochMs > 0L

    val remainingFraction: Float
        get() = if (limit <= 0) 0f else (remaining.toFloat() / limit.toFloat()).coerceIn(0f, 1f)

    val isLowQuota: Boolean
        get() = hasData && remainingFraction < 0.2f

    val isCriticalQuota: Boolean
        get() = hasData && remainingFraction < 0.1f
}

data class ScopeRequirement(
    val scope: String,
    val titleZh: String,
    val titleEn: String,
    val descZh: String,
    val descEn: String
)

object ApiRateLimitParser {

    val RECOMMENDED_SCOPES: List<ScopeRequirement> = listOf(
        ScopeRequirement(
            scope = "repo",
            titleZh = "仓库读写",
            titleEn = "Repo Access",
            descZh = "私有仓库、代码编辑与提交",
            descEn = "Private repos, code edits & commits"
        ),
        ScopeRequirement(
            scope = "workflow",
            titleZh = "工作流",
            titleEn = "Workflows",
            descZh = "触发与管理 GitHub Actions",
            descEn = "Trigger & manage GitHub Actions"
        ),
        ScopeRequirement(
            scope = "notifications",
            titleZh = "通知收件箱",
            titleEn = "Notifications",
            descZh = "查看与标记站内通知",
            descEn = "Read & mark inbox notifications"
        ),
        ScopeRequirement(
            scope = "gist",
            titleZh = "Gist 片段",
            titleEn = "Gists",
            descZh = "创建与编辑代码片段",
            descEn = "Create & edit Gist snippets"
        ),
        ScopeRequirement(
            scope = "security_events",
            titleZh = "安全告警",
            titleEn = "Security Alerts",
            descZh = "查看 Dependabot 漏洞告警",
            descEn = "View Dependabot security alerts"
        )
    )

    fun parseScopesHeader(header: String?): List<String> {
        if (header.isNullOrBlank()) return emptyList()
        return header
            .split(',', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun hasScopeSatisfied(grantedScopes: List<String>, requiredScope: String): Boolean {
        val normalized = grantedScopes.map { it.lowercase() }.toSet()
        val target = requiredScope.lowercase()
        if (target in normalized) return true
        if (target == "public_repo" && "repo" in normalized) return true
        if (target == "read:user" && "user" in normalized) return true
        return false
    }

    fun parseHeaders(
        limitHeader: String?,
        remainingHeader: String?,
        resetHeader: String?,
        scopesHeader: String?,
        resourceHeader: String? = null,
        previous: ApiRateLimitSnapshot = ApiRateLimitSnapshot(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): ApiRateLimitSnapshot? {
        val resource = resourceHeader?.trim()?.lowercase().orEmpty().ifBlank { "core" }
        val parsedLimit = limitHeader?.trim()?.toIntOrNull()
        val parsedRemaining = remainingHeader?.trim()?.toIntOrNull()
        val parsedReset = resetHeader?.trim()?.toLongOrNull()
        val hasScopes = scopesHeader != null
        val parsedScopes = if (hasScopes) parseScopesHeader(scopesHeader) else previous.scopes

        val shouldUpdateQuota = resource == "core" && parsedLimit != null && parsedRemaining != null && parsedReset != null
        if (!shouldUpdateQuota && !hasScopes) return null

        return ApiRateLimitSnapshot(
            limit = if (shouldUpdateQuota) parsedLimit!! else previous.limit,
            remaining = if (shouldUpdateQuota) parsedRemaining!! else previous.remaining,
            resetEpochSeconds = if (shouldUpdateQuota) parsedReset!! else previous.resetEpochSeconds,
            scopes = parsedScopes,
            hasScopesHeader = hasScopes || previous.hasScopesHeader,
            resource = if (shouldUpdateQuota) resource else previous.resource,
            lastUpdatedEpochMs = nowEpochMs
        )
    }

    fun formatResetCountdown(
        resetEpochSeconds: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        isEnglish: Boolean = false
    ): String {
        if (resetEpochSeconds <= 0L) {
            return if (isEnglish) "Unknown" else "未知"
        }
        val diffSeconds = resetEpochSeconds - (nowEpochMs / 1000L)
        if (diffSeconds <= 0L) {
            return if (isEnglish) "Resetting now" else "即将重置"
        }
        val hours = diffSeconds / 3600L
        val minutes = (diffSeconds % 3600L) / 60L
        val seconds = diffSeconds % 60L
        return when {
            hours > 0L -> if (isEnglish) "${hours}h ${minutes}m" else "${hours} 小时 ${minutes} 分钟后"
            minutes > 0L -> if (isEnglish) "${minutes}m ${seconds}s" else "${minutes} 分钟 ${seconds} 秒后"
            else -> if (isEnglish) "${seconds}s" else "${seconds} 秒后"
        }
    }
}

@Singleton
class ApiRateLimitTracker @Inject constructor() {

    private val _snapshot = MutableStateFlow(ApiRateLimitSnapshot())
    val snapshot: StateFlow<ApiRateLimitSnapshot> = _snapshot.asStateFlow()

    fun recordResponse(response: Response) {
        val next = ApiRateLimitParser.parseHeaders(
            limitHeader = response.header("X-RateLimit-Limit"),
            remainingHeader = response.header("X-RateLimit-Remaining"),
            resetHeader = response.header("X-RateLimit-Reset"),
            scopesHeader = response.header("X-OAuth-Scopes"),
            resourceHeader = response.header("X-RateLimit-Resource"),
            previous = _snapshot.value
        )
        if (next != null) {
            _snapshot.value = next
        }
    }

    fun reset() {
        _snapshot.value = ApiRateLimitSnapshot()
    }
}
