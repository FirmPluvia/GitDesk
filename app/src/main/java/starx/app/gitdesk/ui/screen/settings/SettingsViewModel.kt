package starx.app.gitdesk.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.RootFileManager
import starx.app.gitdesk.data.local.StagingWorkspaceManager
import starx.app.gitdesk.data.local.SecretTemplateStorage
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenStorage: TokenStorage,
    private val rootFileManager: RootFileManager,
    private val stagingManager: StagingWorkspaceManager,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val secretTemplateStorage: SecretTemplateStorage
) : ViewModel() {

    val accounts: StateFlow<List<GitHubAccount>> = authRepository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config
    val secretTemplates: StateFlow<List<SigningSecretTemplate>> = secretTemplateStorage.templates

    private val _pickerMode = MutableStateFlow(tokenStorage.getDefaultPickerMode())
    val pickerMode: StateFlow<String> = _pickerMode.asStateFlow()

    private val _rootEnabled = MutableStateFlow(tokenStorage.isRootEnabled())
    val rootEnabled: StateFlow<Boolean> = _rootEnabled.asStateFlow()

    private val _rootStatusMessage = MutableStateFlow<String?>(null)
    val rootStatusMessage: StateFlow<String?> = _rootStatusMessage.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(stagingManager.getCacheSizeBytes())
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    fun switchAccount(accountId: Long) {
        viewModelScope.launch { authRepository.switchAccount(accountId) }
    }

    fun removeAccount(accountId: Long) {
        viewModelScope.launch { authRepository.removeAccount(accountId) }
    }

    fun setPickerMode(mode: String) {
        tokenStorage.setDefaultPickerMode(mode)
        _pickerMode.value = mode
    }

    fun setRootEnabled(enabled: Boolean) {
        if (!enabled) {
            tokenStorage.setRootEnabled(false)
            _rootEnabled.value = false
            _rootStatusMessage.value = null
            return
        }
        viewModelScope.launch {
            _rootStatusMessage.value = "正在检测 Root 权限…"
            val granted = rootFileManager.checkRootAccess()
            tokenStorage.setRootEnabled(granted)
            _rootEnabled.value = granted
            _rootStatusMessage.value = if (granted) "已获得 Root 权限 (libsu)" else "未检测到 Root 权限或被拒绝"
        }
    }

    fun refreshCacheSize() {
        _cacheSizeBytes.value = stagingManager.getCacheSizeBytes()
    }

    fun clearCache() {
        stagingManager.clearStagingCache()
        _cacheSizeBytes.value = stagingManager.getCacheSizeBytes()
    }

    fun updateUiConfig(transform: (UiCustomizationConfig) -> UiCustomizationConfig) {
        uiPreferencesStorage.update(transform)
    }

    fun resetUiConfig() {
        uiPreferencesStorage.resetToDefault()
    }

    fun saveSecretTemplate(template: SigningSecretTemplate) {
        secretTemplateStorage.upsertTemplate(template)
    }

    fun deleteSecretTemplate(id: String) {
        secretTemplateStorage.deleteTemplate(id)
    }
}
