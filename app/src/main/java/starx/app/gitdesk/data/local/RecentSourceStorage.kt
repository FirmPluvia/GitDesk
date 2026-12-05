package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import starx.app.gitdesk.domain.model.RecentSourceRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentSourceStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _recentSources = MutableStateFlow(load())
    val recentSources: StateFlow<List<RecentSourceRecord>> = _recentSources.asStateFlow()

    fun addRecord(record: RecentSourceRecord) {
        val updated = (_recentSources.value.filterNot { it.uriOrPath == record.uriOrPath })
            .toMutableList()
            .apply { add(0, record) }
            .take(10)
        prefs.edit().putString(KEY_RECENT_SOURCES, json.encodeToString(updated)).apply()
        _recentSources.value = updated
    }

    fun removeRecord(uriOrPath: String) {
        val updated = _recentSources.value.filterNot { it.uriOrPath == uriOrPath }
        prefs.edit().putString(KEY_RECENT_SOURCES, json.encodeToString(updated)).apply()
        _recentSources.value = updated
    }

    private fun load(): List<RecentSourceRecord> {
        val raw = prefs.getString(KEY_RECENT_SOURCES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<RecentSourceRecord>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_RECENT_SOURCES = "recent_sources_json"
    }
}
