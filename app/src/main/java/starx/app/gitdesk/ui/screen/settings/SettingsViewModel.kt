package starx.app.gitdesk.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.StagingWorkspaceManager
import starx.app.gitdesk.data.local.CustomTranslationStorage
import starx.app.gitdesk.data.local.SecretTemplateStorage
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.data.remote.AppUpdateChecker
import starx.app.gitdesk.data.remote.AppUpdateInfo
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.model.GitHubUserProfile
import starx.app.gitdesk.domain.model.SigningSecretTemplate
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.AuthRepository
import starx.app.gitdesk.domain.repository.GitHubRepository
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
    private val stagingManager: StagingWorkspaceManager,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val secretTemplateStorage: SecretTemplateStorage,
    private val gitHubRepository: GitHubRepository,
    private val appUpdateChecker: AppUpdateChecker,
    private val customTranslationStorage: CustomTranslationStorage
) : ViewModel() {

    val accounts: StateFlow<List<GitHubAccount>> = authRepository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config
    val secretTemplates: StateFlow<List<SigningSecretTemplate>> = secretTemplateStorage.templates
    val customTranslations: StateFlow<Map<String, String>> = customTranslationStorage.overrides

    private val _pickerMode = MutableStateFlow(tokenStorage.getDefaultPickerMode())
    val pickerMode: StateFlow<String> = _pickerMode.asStateFlow()


    private val _cacheSizeBytes = MutableStateFlow(stagingManager.getCacheSizeBytes())
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _userProfile = MutableStateFlow<GitHubUserProfile?>(null)
    val userProfile: StateFlow<GitHubUserProfile?> = _userProfile.asStateFlow()

    private val _isLoadingProfile = MutableStateFlow(false)
    val isLoadingProfile: StateFlow<Boolean> = _isLoadingProfile.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _profileStatusMessage = MutableStateFlow<String?>(null)
    val profileStatusMessage: StateFlow<String?> = _profileStatusMessage.asStateFlow()

    private val _profileErrorMessage = MutableStateFlow<String?>(null)
    val profileErrorMessage: StateFlow<String?> = _profileErrorMessage.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _pendingUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val pendingUpdate: StateFlow<AppUpdateInfo?> = _pendingUpdate.asStateFlow()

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

    fun loadProfile() {
        viewModelScope.launch {
            _isLoadingProfile.value = true
            _profileStatusMessage.value = null
            _profileErrorMessage.value = null
            gitHubRepository.getMyProfile()
                .onSuccess { p ->
                    _userProfile.value = p
                    _isLoadingProfile.value = false
                }
                .onFailure { e ->
                    _isLoadingProfile.value = false
                    _profileErrorMessage.value = e.message ?: "获取个人资料失败"
                }
        }
    }

    fun saveProfile(name: String, bio: String, company: String, location: String, blog: String) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileStatusMessage.value = null
            _profileErrorMessage.value = null
            gitHubRepository.updateMyProfile(name, bio, company, location, blog)
                .onSuccess { p ->
                    _userProfile.value = p
                    _isSavingProfile.value = false
                    _profileStatusMessage.value = "个人资料已更新"
                    authRepository.refreshActiveAccount()
                }
                .onFailure { e ->
                    _isSavingProfile.value = false
                    _profileErrorMessage.value = e.message ?: "保存个人资料失败"
                }
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateStatusMessage.value = null
            appUpdateChecker.checkForUpdate()
                .onSuccess { info ->
                    _isCheckingUpdate.value = false
                    if (info.hasUpdate) {
                        _pendingUpdate.value = info
                        _updateStatusMessage.value = "发现新版本 v${info.latestVersion}"
                    } else {
                        _updateStatusMessage.value = "当前已是最新版本 (v${info.currentVersion})"
                    }
                }
                .onFailure { e ->
                    _isCheckingUpdate.value = false
                    _updateStatusMessage.value = "检查更新失败: ${e.message ?: "网络异常"}"
                }
        }
    }

    fun dismissPendingUpdate() {
        _pendingUpdate.value = null
    }

    fun importCustomTranslationJson(rawJson: String): Result<Int> =
        customTranslationStorage.importFromJson(rawJson)

    fun exportTranslationTemplateJson(entries: Map<String, String>): String =
        customTranslationStorage.exportAsJson(entries)

    fun clearCustomTranslations() {
        customTranslationStorage.clear()
    }
}
