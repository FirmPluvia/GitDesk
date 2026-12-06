package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomTranslationStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val _overrides = MutableStateFlow(load())
    val overrides: StateFlow<Map<String, String>> = _overrides.asStateFlow()

    fun importFromJson(rawJson: String): Result<Int> {
        return runCatching {
            val element = json.parseToJsonElement(rawJson)
            if (element !is JsonObject) {
                throw IllegalArgumentException("JSON 根节点必须是键值对对象 { \"key\": \"value\" }")
            }
            val parsed = linkedMapOf<String, String>()
            element.forEach { (k, v) ->
                if (v is JsonPrimitive && v.isString && k.isNotBlank() && v.content.isNotBlank()) {
                    parsed[k.trim()] = v.content
                }
            }
            if (parsed.isEmpty()) {
                throw IllegalArgumentException("未在 JSON 中找到有效的字符串翻译条目")
            }
            save(parsed)
            parsed.size
        }
    }

    fun exportAsJson(entries: Map<String, String>): String {
        val sorted = entries.toSortedMap()
        return prettyJson.encodeToString(sorted)
    }

    fun clear() {
        prefs.edit().remove(KEY_CUSTOM_I18N_JSON).apply()
        _overrides.value = emptyMap()
    }

    private fun save(map: Map<String, String>) {
        prefs.edit().putString(KEY_CUSTOM_I18N_JSON, json.encodeToString(map)).apply()
        _overrides.value = map
    }

    private fun load(): Map<String, String> {
        val raw = prefs.getString(KEY_CUSTOM_I18N_JSON, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    companion object {
        private const val KEY_CUSTOM_I18N_JSON = "custom_i18n_overrides_json"
    }
}
