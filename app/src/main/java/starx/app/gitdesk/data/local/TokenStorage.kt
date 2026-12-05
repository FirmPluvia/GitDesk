package starx.app.gitdesk.data.local

import android.content.SharedPreferences
import starx.app.gitdesk.domain.model.GitHubAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStorage @Inject constructor(
    private val prefs: SharedPreferences,
    private val json: Json
) {
    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: StateFlow<List<GitHubAccount>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow(resolveActiveAccount(_accounts.value))
    val activeAccount: StateFlow<GitHubAccount?> = _activeAccount.asStateFlow()

    fun getActiveAccountSync(): GitHubAccount? = _activeAccount.value

    fun upsertAccount(account: GitHubAccount) {
        val current = _accounts.value.toMutableList()
        val index = current.indexOfFirst { it.id == account.id && it.apiBaseUrl == account.apiBaseUrl }
        if (index >= 0) {
            current[index] = account
        } else {
            current.add(0, account)
        }
        saveAccounts(current, account.id)
    }

    fun setActiveAccount(accountId: Long) {
        val list = _accounts.value
        if (list.any { it.id == accountId }) {
            prefs.edit().putLong(KEY_ACTIVE_ACCOUNT_ID, accountId).apply()
            _activeAccount.value = list.firstOrNull { it.id == accountId }
        }
    }

    fun removeAccount(accountId: Long) {
        val remaining = _accounts.value.filterNot { it.id == accountId }
        val nextActiveId = if (_activeAccount.value?.id == accountId) {
            remaining.firstOrNull()?.id ?: -1L
        } else {
            _activeAccount.value?.id ?: -1L
        }
        saveAccounts(remaining, nextActiveId)
    }

    fun getDefaultPickerMode(): String = prefs.getString(KEY_PICKER_MODE, PICKER_SAF) ?: PICKER_SAF

    fun setDefaultPickerMode(mode: String) {
        prefs.edit().putString(KEY_PICKER_MODE, mode).apply()
    }

    fun isRootEnabled(): Boolean = prefs.getBoolean(KEY_ROOT_ENABLED, false)

    fun setRootEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ROOT_ENABLED, enabled).apply()
    }

    private fun saveAccounts(list: List<GitHubAccount>, activeId: Long) {
        val encoded = json.encodeToString(list)
        prefs.edit()
            .putString(KEY_ACCOUNTS_JSON, encoded)
            .putLong(KEY_ACTIVE_ACCOUNT_ID, activeId)
            .apply()
        _accounts.value = list
        _activeAccount.value = list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }

    private fun loadAccounts(): List<GitHubAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<GitHubAccount>>(raw) }.getOrDefault(emptyList())
    }

    private fun resolveActiveAccount(list: List<GitHubAccount>): GitHubAccount? {
        val activeId = prefs.getLong(KEY_ACTIVE_ACCOUNT_ID, -1L)
        return list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }

    companion object {
        private const val KEY_ACCOUNTS_JSON = "accounts_json"
        private const val KEY_ACTIVE_ACCOUNT_ID = "active_account_id"
        private const val KEY_PICKER_MODE = "default_picker_mode"
        private const val KEY_ROOT_ENABLED = "root_enabled"
        const val PICKER_SAF = "SAF"
        const val PICKER_BUILTIN = "BUILTIN"
    }
}
