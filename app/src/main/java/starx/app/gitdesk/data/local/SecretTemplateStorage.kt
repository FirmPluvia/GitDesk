package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import starx.app.gitdesk.domain.model.SecretMappingPreview
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecretTemplateStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _templates = MutableStateFlow(load())
    val templates: StateFlow<List<SigningSecretTemplate>> = _templates.asStateFlow()

    fun upsertTemplate(template: SigningSecretTemplate) {
        val list = _templates.value.toMutableList()
        val idx = list.indexOfFirst { it.id == template.id }
        if (idx >= 0) {
            list[idx] = template
        } else {
            list.add(0, template)
        }
        save(list)
    }

    fun deleteTemplate(id: String) {
        save(_templates.value.filterNot { it.id == id })
    }

    /**
     * Match existing repository secret names by suffix (e.g. RELEASE_KEYSTORE_PASSWORD -> KEYSTORE_PASSWORD)
     * and collect optional prefixes so the user can filter or select candidates cleanly.
     */
    fun matchSecretNames(existingNames: List<String>, preferredPrefix: String? = null): SecretMappingPreview {
        val suffixes = listOf("KEYSTORE_BASE64", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
        val prefixes = mutableSetOf<String>()

        for (name in existingNames) {
            for (suffix in suffixes) {
                if (name.endsWith(suffix) && name.length > suffix.length) {
                    prefixes.add(name.removeSuffix(suffix))
                }
            }
        }

        fun resolve(suffix: String): String {
            if (!preferredPrefix.isNullOrEmpty()) {
                val candidate = "$preferredPrefix$suffix"
                if (existingNames.contains(candidate)) return candidate
                return candidate
            }
            if (existingNames.contains(suffix)) return suffix
            return existingNames.firstOrNull { it.endsWith(suffix) } ?: suffix
        }

        return SecretMappingPreview(
            keystoreBase64Name = resolve("KEYSTORE_BASE64"),
            keystorePasswordName = resolve("KEYSTORE_PASSWORD"),
            keyAliasName = resolve("KEY_ALIAS"),
            keyPasswordName = resolve("KEY_PASSWORD"),
            detectedPrefixes = prefixes.sorted()
        )
    }

    private fun save(list: List<SigningSecretTemplate>) {
        prefs.edit().putString(KEY_TEMPLATES_JSON, json.encodeToString(list)).apply()
        _templates.value = list
    }

    private fun load(): List<SigningSecretTemplate> {
        val raw = prefs.getString(KEY_TEMPLATES_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SigningSecretTemplate>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_TEMPLATES_JSON = "signing_secret_templates_json"
    }
}
