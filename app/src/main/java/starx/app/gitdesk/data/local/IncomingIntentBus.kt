package starx.app.gitdesk.data.local

import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface IncomingIntentAction {
    data class OpenGitHubRepo(val owner: String, val repo: String) : IncomingIntentAction
    data class ImportSharedFile(val uri: Uri) : IncomingIntentAction
}

@Singleton
class IncomingIntentBus @Inject constructor() {

    private val _pendingAction = MutableStateFlow<IncomingIntentAction?>(null)
    val pendingAction: StateFlow<IncomingIntentAction?> = _pendingAction.asStateFlow()

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                parseGitHubRepoUrl(uri)?.let { (owner, repo) ->
                    _pendingAction.value = IncomingIntentAction.OpenGitHubRepo(owner, repo)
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
                val urlMatch = Regex("https?://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+").find(sharedText)?.value
                if (urlMatch != null) {
                    parseGitHubRepoUrl(Uri.parse(urlMatch))?.let { (owner, repo) ->
                        _pendingAction.value = IncomingIntentAction.OpenGitHubRepo(owner, repo)
                    }
                }
            }
        }
    }

    fun consume() {
        _pendingAction.value = null
    }

    private fun parseGitHubRepoUrl(uri: Uri): Pair<String, String>? {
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
        return owner to repo
    }
}
