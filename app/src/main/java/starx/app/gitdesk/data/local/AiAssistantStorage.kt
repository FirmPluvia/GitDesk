package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@Singleton
class AiAssistantStorage @Inject constructor(
    private val prefs: SharedPreferences
) {
    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<AiAssistantConfig> = _config.asStateFlow()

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
    }
}
