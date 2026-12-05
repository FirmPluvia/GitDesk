package com.gitdrop.app.data.local

import android.content.SharedPreferences
import com.gitdrop.app.domain.model.BottomTabId
import com.gitdrop.app.domain.model.OverviewItemId
import com.gitdrop.app.domain.model.RepoTabId
import com.gitdrop.app.domain.model.SyncStrategy
import com.gitdrop.app.domain.model.ThemeMode
import com.gitdrop.app.domain.model.UiCustomizationConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UiPreferencesStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _config = MutableStateFlow(load())
    val config: StateFlow<UiCustomizationConfig> = _config.asStateFlow()

    fun getConfigSync(): UiCustomizationConfig = _config.value

    fun update(transform: (UiCustomizationConfig) -> UiCustomizationConfig) {
        val next = normalize(transform(_config.value))
        prefs.edit().putString(KEY_UI_CONFIG, json.encodeToString(next)).apply()
        _config.value = next
    }

    fun resetToDefault() {
        val def = UiCustomizationConfig()
        prefs.edit().putString(KEY_UI_CONFIG, json.encodeToString(def)).apply()
        _config.value = def
    }

    fun getDefaultSyncStrategy(): SyncStrategy {
        return runCatching { SyncStrategy.valueOf(_config.value.defaultSyncStrategyName) }
            .getOrDefault(SyncStrategy.MERGE_UPDATE)
    }

    private fun load(): UiCustomizationConfig {
        val raw = prefs.getString(KEY_UI_CONFIG, null) ?: return UiCustomizationConfig()
        val parsed = runCatching { json.decodeFromString<UiCustomizationConfig>(raw) }
            .getOrDefault(UiCustomizationConfig())
        return normalize(parsed)
    }

    private fun normalize(cfg: UiCustomizationConfig): UiCustomizationConfig {
        val bottomOrder = (cfg.bottomTabOrder + BottomTabId.entries).distinct()
        val repoOrder = (cfg.repoTabOrder + RepoTabId.entries).distinct()
        val overviewOrder = (cfg.overviewItemOrder + OverviewItemId.entries).distinct()
        val safeHiddenRepo = if (cfg.hiddenRepoTabs.size >= repoOrder.size) {
            cfg.hiddenRepoTabs - RepoTabId.OVERVIEW
        } else {
            cfg.hiddenRepoTabs
        }
        return cfg.copy(
            bottomTabOrder = bottomOrder,
            repoTabOrder = repoOrder,
            hiddenRepoTabs = safeHiddenRepo,
            overviewItemOrder = overviewOrder,
            codeFontSizeSp = cfg.codeFontSizeSp.coerceIn(10, 20)
        )
    }

    companion object {
        private const val KEY_UI_CONFIG = "ui_customization_config_json"
    }
}
