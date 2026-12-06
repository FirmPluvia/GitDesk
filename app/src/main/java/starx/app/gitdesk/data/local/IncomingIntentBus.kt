package starx.app.gitdesk.data.local

import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import starx.app.gitdesk.domain.model.BottomTabId
import javax.inject.Inject
import javax.inject.Singleton

sealed interface GitHubDeepLinkTarget {
    data object Overview : GitHubDeepLinkTarget
    data class Issues(val number: Int? = null) : GitHubDeepLinkTarget
    data class PullRequests(val number: Int? = null) : GitHubDeepLinkTarget
    data object Actions : GitHubDeepLinkTarget
    data class Releases(val tag: String? = null) : GitHubDeepLinkTarget
    data class Commits(val ref: String? = null) : GitHubDeepLinkTarget
    data class Code(val ref: String? = null, val path: String = "", val isFile: Boolean = false) : GitHubDeepLinkTarget
}

sealed interface IncomingIntentAction {
    data class OpenGitHubRepo(
        val owner: String,
        val repo: String,
        val target: GitHubDeepLinkTarget = GitHubDeepLinkTarget.Overview
    ) : IncomingIntentAction
    data class ImportSharedFile(val uri: Uri) : IncomingIntentAction
    data class SwitchBottomTab(val tab: BottomTabId) : IncomingIntentAction
}

@Singleton
class IncomingIntentBus @Inject constructor() {

    companion object {
        const val EXTRA_OPEN_TAB = "starx.app.gitdesk.EXTRA_OPEN_TAB"
    }

    private val _pendingAction = MutableStateFlow<IncomingIntentAction?>(null)
    val pendingAction: StateFlow<IncomingIntentAction?> = _pendingAction.asStateFlow()

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val tabExtra = intent.getStringExtra(EXTRA_OPEN_TAB)
        if (!tabExtra.isNullOrBlank()) {
            val targetTab = BottomTabId.entries.firstOrNull { it.name.equals(tabExtra, ignoreCase = true) }
            if (targetTab != null) {
                _pendingAction.value = IncomingIntentAction.SwitchBottomTab(targetTab)
                return
            }
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                parseGitHubRepoUrl(uri)?.let { action ->
                    _pendingAction.value = action
                }
            }
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) {
                    _pendingAction.value = IncomingIntentAction.ImportSharedFile(streamUri)
                    return
                }
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                val urlMatch = Regex("""https?://(?:www\.)?github\.com/[^\s<>()]+""").find(sharedText)?.value
                if (urlMatch != null) {
                    parseGitHubRepoUrl(Uri.parse(urlMatch.trimEnd('.', ',', ';', ')', ']')))?.let { action ->
                        _pendingAction.value = action
                    }
                }
            }
        }
    }

    fun consume() {
        _pendingAction.value = null
    }

    private fun parseGitHubRepoUrl(uri: Uri): IncomingIntentAction.OpenGitHubRepo? {
        val host = uri.host?.lowercase() ?: return null
        if (host != "github.com" && host != "www.github.com") return null
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        val reserved = setOf(
            "settings", "notifications", "explore", "login", "signup", "join",
            "search", "marketplace", "sponsors", "issues", "pulls", "topics", "trending", "orgs"
        )
        if (owner.lowercase() in reserved) return null

        val target = when (segments.getOrNull(2)?.lowercase()) {
            "issues" -> GitHubDeepLinkTarget.Issues(segments.getOrNull(3)?.toIntOrNull())
            "pull", "pulls" -> GitHubDeepLinkTarget.PullRequests(segments.getOrNull(3)?.toIntOrNull())
            "actions" -> GitHubDeepLinkTarget.Actions
            "releases" -> {
                val tag = if (segments.getOrNull(3).equals("tag", ignoreCase = true)) {
                    segments.getOrNull(4)
                } else null
                GitHubDeepLinkTarget.Releases(tag)
            }
            "commits", "commit" -> GitHubDeepLinkTarget.Commits(segments.getOrNull(3))
            "blob" -> {
                val ref = segments.getOrNull(3)
                val path = if (segments.size > 4) segments.drop(4).joinToString("/") else ""
                GitHubDeepLinkTarget.Code(ref = ref, path = path, isFile = path.isNotEmpty())
            }
            "tree" -> {
                val ref = segments.getOrNull(3)
                val path = if (segments.size > 4) segments.drop(4).joinToString("/") else ""
                GitHubDeepLinkTarget.Code(ref = ref, path = path, isFile = false)
            }
            else -> GitHubDeepLinkTarget.Overview
        }
        return IncomingIntentAction.OpenGitHubRepo(owner, repo, target)
    }
}
