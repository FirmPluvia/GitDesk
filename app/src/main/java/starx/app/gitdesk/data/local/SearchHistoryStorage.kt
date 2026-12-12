package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchHistoryStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _exploreHistory = MutableStateFlow(loadList(KEY_EXPLORE_HISTORY, MAX_EXPLORE_ITEMS))
    val exploreHistory: StateFlow<List<String>> = _exploreHistory.asStateFlow()

    private val _repoHistory = MutableStateFlow(loadList(KEY_REPO_HISTORY, MAX_REPO_ITEMS))
    val repoHistory: StateFlow<List<String>> = _repoHistory.asStateFlow()

    fun addExploreQuery(query: String) {
        val updated = recordQuery(_exploreHistory.value, query, MAX_EXPLORE_ITEMS)
        if (updated != _exploreHistory.value) {
            saveList(KEY_EXPLORE_HISTORY, updated)
            _exploreHistory.value = updated
        }
    }

    fun removeExploreQuery(query: String) {
        val updated = removeQuery(_exploreHistory.value, query)
        if (updated != _exploreHistory.value) {
            saveList(KEY_EXPLORE_HISTORY, updated)
            _exploreHistory.value = updated
        }
    }

    fun clearExploreHistory() {
        if (_exploreHistory.value.isNotEmpty()) {
            prefs.edit().remove(KEY_EXPLORE_HISTORY).apply()
            _exploreHistory.value = emptyList()
        }
    }

    fun addRepoQuery(query: String) {
        val updated = recordQuery(_repoHistory.value, query, MAX_REPO_ITEMS)
        if (updated != _repoHistory.value) {
            saveList(KEY_REPO_HISTORY, updated)
            _repoHistory.value = updated
        }
    }

    fun removeRepoQuery(query: String) {
        val updated = removeQuery(_repoHistory.value, query)
        if (updated != _repoHistory.value) {
            saveList(KEY_REPO_HISTORY, updated)
            _repoHistory.value = updated
        }
    }

    fun clearRepoHistory() {
        if (_repoHistory.value.isNotEmpty()) {
            prefs.edit().remove(KEY_REPO_HISTORY).apply()
            _repoHistory.value = emptyList()
        }
    }

    private fun loadList(key: String, maxItems: Int): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val parsed = runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
        return parsed.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.take(maxItems)
    }

    private fun saveList(key: String, list: List<String>) {
        prefs.edit().putString(key, json.encodeToString(list)).apply()
    }

    companion object {
        private const val KEY_EXPLORE_HISTORY = "search_history_explore_json"
        private const val KEY_REPO_HISTORY = "search_history_repos_json"
        const val MAX_EXPLORE_ITEMS = 15
        const val MAX_REPO_ITEMS = 12

        fun recordQuery(current: List<String>, rawQuery: String, maxItems: Int): List<String> {
            val trimmed = rawQuery.trim()
            if (trimmed.isBlank()) return current
            val filtered = current.filterNot { it.equals(trimmed, ignoreCase = true) }
            return (listOf(trimmed) + filtered).take(maxItems.coerceAtLeast(1))
        }

        fun removeQuery(current: List<String>, target: String): List<String> {
            return current.filterNot { it.equals(target, ignoreCase = true) }
        }

        fun filterSuggestions(history: List<String>, input: String): List<String> {
            val trimmed = input.trim()
            if (trimmed.isBlank()) return history
            return history.filter { it.contains(trimmed, ignoreCase = true) && !it.equals(trimmed, ignoreCase = true) }
        }
    }
}
