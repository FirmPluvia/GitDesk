package starx.app.gitdesk.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import starx.app.gitdesk.data.remote.AiChatMessage
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CachedAiEntry(
    val key: String,
    val content: String,
    val updatedAtMs: Long
)

@Serializable
private data class CachedAskMessage(
    val role: String,
    val content: String
)

@Serializable
private data class CachedAskConversation(
    val repoKey: String,
    val messages: List<CachedAskMessage>,
    val updatedAtMs: Long
)

@Singleton
class AiTranslationCache @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun buildKey(scope: String, mode: String, sourceText: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(sourceText.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return "$scope|$mode|$digest"
    }

    fun get(key: String): String? {
        return loadEntries().firstOrNull { it.key == key }?.content
    }

    fun put(key: String, content: String) {
        if (content.isBlank()) return
        val updated = (listOf(CachedAiEntry(key, content, System.currentTimeMillis())) +
            loadEntries().filterNot { it.key == key }).take(MAX_RESULT_ENTRIES)
        runCatching {
            prefs.edit().putString(KEY_RESULTS, json.encodeToString(updated)).apply()
        }
    }

    fun loadAskHistory(repoKey: String): List<AiChatMessage> {
        if (repoKey.isBlank()) return emptyList()
        return loadAskConversations()
            .firstOrNull { it.repoKey == repoKey }
            ?.messages
            ?.map { AiChatMessage(it.role, it.content) }
            .orEmpty()
    }

    fun saveAskHistory(repoKey: String, messages: List<AiChatMessage>) {
        if (repoKey.isBlank()) return
        val clean = messages
            .filter { it.content.isNotBlank() }
            .takeLast(MAX_MESSAGES_PER_REPO)
            .map { CachedAskMessage(it.role, it.content) }
        val others = loadAskConversations().filterNot { it.repoKey == repoKey }
        val updated = if (clean.isEmpty()) {
            others
        } else {
            (listOf(CachedAskConversation(repoKey, clean, System.currentTimeMillis())) + others)
                .take(MAX_ASK_REPOS)
        }
        runCatching {
            prefs.edit().putString(KEY_ASK_HISTORY, json.encodeToString(updated)).apply()
        }
    }

    fun clearAskHistory(repoKey: String) {
        saveAskHistory(repoKey, emptyList())
    }

    private fun loadEntries(): List<CachedAiEntry> {
        val raw = prefs.getString(KEY_RESULTS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<CachedAiEntry>>(raw) }.getOrDefault(emptyList())
    }

    private fun loadAskConversations(): List<CachedAskConversation> {
        val raw = prefs.getString(KEY_ASK_HISTORY, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<CachedAskConversation>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "gitdesk_ai_cache"
        private const val KEY_RESULTS = "ai_results_v1"
        private const val KEY_ASK_HISTORY = "ask_repo_history_v1"
        private const val MAX_RESULT_ENTRIES = 30
        private const val MAX_ASK_REPOS = 20
        private const val MAX_MESSAGES_PER_REPO = 24
    }
}
