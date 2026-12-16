package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import starx.app.gitdesk.domain.model.BottomTabId
import starx.app.gitdesk.domain.model.OverviewItemId
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.domain.model.ReposTopBarActionId
import starx.app.gitdesk.domain.model.SyncStrategy
import starx.app.gitdesk.domain.model.ThemeMode
import starx.app.gitdesk.domain.model.UiCustomizationConfig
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
        val topBarOrder = (cfg.reposTopBarActionOrder + ReposTopBarActionId.DEFAULT_ORDER).distinct()
        val visibleTopBar = topBarOrder.filter { it !in cfg.hiddenReposTopBarActions }
        val safeHiddenTopBar = if (visibleTopBar.size > ReposTopBarActionId.MAX_VISIBLE_COUNT) {
            cfg.hiddenReposTopBarActions + visibleTopBar.drop(ReposTopBarActionId.MAX_VISIBLE_COUNT)
        } else {
            cfg.hiddenReposTopBarActions
        }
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
            reposTopBarActionOrder = topBarOrder,
            hiddenReposTopBarActions = safeHiddenTopBar,
            codeFontSizeSp = cfg.codeFontSizeSp.coerceIn(10, 20)
        )
    }

    companion object {
        private const val KEY_UI_CONFIG = "ui_customization_config_json"
    }
}
