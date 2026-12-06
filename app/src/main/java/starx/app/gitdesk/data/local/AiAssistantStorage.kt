package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class AiAssistantConfig(
    val enabled: Boolean = false,
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKey: String = "",
    val model: String = "gpt-4o-mini"
) {
    val isReady: Boolean
        get() = enabled && baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

@Serializable
data class SavedAiPreset(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

@Singleton
class AiAssistantStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<AiAssistantConfig> = _config.asStateFlow()

    private val _presets = MutableStateFlow(readPresets())
    val presets: StateFlow<List<SavedAiPreset>> = _presets.asStateFlow()

    fun saveConfig(newConfig: AiAssistantConfig) {
        val cleaned = newConfig.copy(
            baseUrl = newConfig.baseUrl.trim(),
            apiKey = newConfig.apiKey.trim(),
            model = newConfig.model.trim()
        )
        prefs.edit()
            .putBoolean(KEY_ENABLED, cleaned.enabled)
            .putString(KEY_BASE_URL, cleaned.baseUrl)
            .putString(KEY_API_KEY, cleaned.apiKey)
            .putString(KEY_MODEL, cleaned.model)
            .apply()
        _config.value = cleaned
    }

    fun savePreset(name: String, baseUrl: String, apiKey: String, model: String) {
        val cleanName = name.trim().ifBlank { model.trim().ifBlank { "未命名预设" } }
        val item = SavedAiPreset(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            baseUrl = baseUrl.trim(),
            apiKey = apiKey.trim(),
            model = model.trim()
        )
        val next = (_presets.value.filterNot { it.name.equals(cleanName, ignoreCase = true) } + item)
        persistPresets(next)
    }

    fun applyPreset(presetId: String): SavedAiPreset? {
        val target = _presets.value.firstOrNull { it.id == presetId } ?: return null
        saveConfig(
            AiAssistantConfig(
                enabled = true,
                baseUrl = target.baseUrl,
                apiKey = target.apiKey,
                model = target.model
            )
        )
        return target
    }

    fun deletePreset(presetId: String) {
        val next = _presets.value.filterNot { it.id == presetId }
        persistPresets(next)
    }

    private fun persistPresets(list: List<SavedAiPreset>) {
        prefs.edit().putString(KEY_PRESETS_JSON, json.encodeToString(list)).apply()
        _presets.value = list
    }

    private fun readPresets(): List<SavedAiPreset> {
        val raw = prefs.getString(KEY_PRESETS_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SavedAiPreset>>(raw) }.getOrDefault(emptyList())
    }

    private fun readConfig(): AiAssistantConfig = AiAssistantConfig(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        baseUrl = prefs.getString(KEY_BASE_URL, "https://api.openai.com/v1").orEmpty()
            .ifBlank { "https://api.openai.com/v1" },
        apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
        model = prefs.getString(KEY_MODEL, "gpt-4o-mini").orEmpty()
            .ifBlank { "gpt-4o-mini" }
    )

    companion object {
        private const val KEY_ENABLED = "ai_assistant_enabled"
        private const val KEY_BASE_URL = "ai_assistant_base_url"
        private const val KEY_API_KEY = "ai_assistant_api_key"
        private const val KEY_MODEL = "ai_assistant_model"
        private const val KEY_PRESETS_JSON = "ai_assistant_presets_json"
    }
}
