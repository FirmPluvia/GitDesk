package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class PushPreset(
    val id: String,
    val name: String,
    val localTreeUri: String = "",
    val localDisplayName: String = "",
    val repoOwner: String,
    val repoName: String,
    val repoFullName: String,
    val baseBranch: String,
    val strategyName: String,
    val subdirectoryPrefix: String = "",
    val commitMessage: String = "feat: sync files via GitDesk",
    val updatedAt: Long = System.currentTimeMillis()
)

@Singleton
class PushPresetStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _presets = MutableStateFlow(load())
    val presets: StateFlow<List<PushPreset>> = _presets.asStateFlow()

    fun upsert(preset: PushPreset) {
        val next = (_presets.value.filterNot { it.id == preset.id } + preset)
            .sortedByDescending { it.updatedAt }
        save(next)
    }

    fun delete(id: String) {
        save(_presets.value.filterNot { it.id == id })
    }

    private fun save(list: List<PushPreset>) {
        prefs.edit().putString(KEY_PRESETS, json.encodeToString(list)).apply()
        _presets.value = list
    }

    private fun load(): List<PushPreset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PushPreset>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_PRESETS = "push_presets_json"
    }
}
