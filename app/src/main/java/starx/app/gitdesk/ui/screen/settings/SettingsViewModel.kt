package starx.app.gitdesk.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.data.local.OfflineCacheStorage
import starx.app.gitdesk.data.local.StagingWorkspaceManager
import starx.app.gitdesk.data.local.CustomTranslationStorage
import starx.app.gitdesk.data.local.SecretTemplateStorage
import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.data.remote.ApiRateLimitSnapshot
import starx.app.gitdesk.data.remote.ApiRateLimitTracker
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
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import starx.app.gitdesk.ui.i18n.I18nCatalog

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenStorage: TokenStorage,
    private val stagingManager: StagingWorkspaceManager,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val secretTemplateStorage: SecretTemplateStorage,
    private val gitHubRepository: GitHubRepository,
    private val appUpdateChecker: AppUpdateChecker,
    private val customTranslationStorage: CustomTranslationStorage,
    private val offlineCacheStorage: OfflineCacheStorage,
    private val apiRateLimitTracker: ApiRateLimitTracker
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

    private val _offlineCacheSizeBytes = MutableStateFlow(offlineCacheStorage.getCacheSizeBytes())
    val offlineCacheSizeBytes: StateFlow<Long> = _offlineCacheSizeBytes.asStateFlow()

    private val _offlineCacheFileCount = MutableStateFlow(offlineCacheStorage.getCachedFileCount())
    val offlineCacheFileCount: StateFlow<Int> = _offlineCacheFileCount.asStateFlow()

    val rateLimitSnapshot: StateFlow<ApiRateLimitSnapshot> = apiRateLimitTracker.snapshot

    private val _isCheckingRateLimit = MutableStateFlow(false)
    val isCheckingRateLimit: StateFlow<Boolean> = _isCheckingRateLimit.asStateFlow()

    private val _rateLimitError = MutableStateFlow<String?>(null)
    val rateLimitError: StateFlow<String?> = _rateLimitError.asStateFlow()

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

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateDownloadProgress = MutableStateFlow<Float?>(null)
    val updateDownloadProgress: StateFlow<Float?> = _updateDownloadProgress.asStateFlow()

    private val _updateDownloadProgressText = MutableStateFlow<String?>(null)
    val updateDownloadProgressText: StateFlow<String?> = _updateDownloadProgressText.asStateFlow()

    private val _updateDownloadError = MutableStateFlow<String?>(null)
    val updateDownloadError: StateFlow<String?> = _updateDownloadError.asStateFlow()

    private var updateDownloadJob: Job? = null

    fun switchAccount(accountId: Long) {
        apiRateLimitTracker.reset()
        viewModelScope.launch { authRepository.switchAccount(accountId) }
    }

    fun checkRateLimitNow() {
        viewModelScope.launch {
            _isCheckingRateLimit.value = true
            _rateLimitError.value = null
            gitHubRepository.getMyProfile()
                .onSuccess {
                    _isCheckingRateLimit.value = false
                }
                .onFailure { e ->
                    _isCheckingRateLimit.value = false
                    _rateLimitError.value = e.message ?: I18nCatalog.t("检测 API 配额失败", "Failed to check API quota")
                }
        }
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
        _offlineCacheSizeBytes.value = offlineCacheStorage.getCacheSizeBytes()
        _offlineCacheFileCount.value = offlineCacheStorage.getCachedFileCount()
    }

    fun clearCache() {
        stagingManager.clearStagingCache()
        _cacheSizeBytes.value = stagingManager.getCacheSizeBytes()
    }

    fun clearOfflineCache() {
        offlineCacheStorage.clearOfflineCache()
        _offlineCacheSizeBytes.value = offlineCacheStorage.getCacheSizeBytes()
        _offlineCacheFileCount.value = offlineCacheStorage.getCachedFileCount()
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
                    _profileErrorMessage.value = e.message ?: I18nCatalog.t("获取个人资料失败", "Failed to fetch profile")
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
                    _profileStatusMessage.value = I18nCatalog.t("个人资料已更新", "Profile updated")
                    authRepository.refreshActiveAccount()
                }
                .onFailure { e ->
                    _isSavingProfile.value = false
                    _profileErrorMessage.value = e.message ?: I18nCatalog.t("保存个人资料失败", "Failed to save profile")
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
                        _updateStatusMessage.value = I18nCatalog.t("发现新版本 v${info.latestVersion}", "New version v${info.latestVersion} available")
                    } else {
                        _updateStatusMessage.value = I18nCatalog.t("当前已是最新版本 (v${info.currentVersion})", "Already on latest version (v${info.currentVersion})")
                    }
                }
                .onFailure { e ->
                    _isCheckingUpdate.value = false
                    _updateStatusMessage.value = I18nCatalog.t("检查更新失败: ${e.message ?: "网络异常"}", "Update check failed: ${e.message ?: "Network error"}")
                }
        }
    }

    fun downloadAndInstallPendingUpdate(onApkReady: (File) -> Unit) {
        val info = _pendingUpdate.value ?: return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _isDownloadingUpdate.value = true
            _updateDownloadProgress.value = null
            _updateDownloadProgressText.value = I18nCatalog.t("正在连接下载…", "Connecting to download…")
            _updateDownloadError.value = null
            val fileName = "GitDesk-v${info.latestVersion}.apk"
            gitHubRepository.downloadReleaseApkToCache(
                downloadUrl = info.downloadUrl,
                fileName = fileName,
                onProgress = { read, total ->
                    val ratio = if (total > 0L) (read.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                    _updateDownloadProgress.value = ratio
                    _updateDownloadProgressText.value = if (total > 0L) {
                        val pct = ((ratio ?: 0f) * 100).toInt()
                        String.format("%.2f MB / %.2f MB (%d%%)", read / 1048576.0, total / 1048576.0, pct)
                    } else {
                        String.format(I18nCatalog.t("已下载 %.2f MB", "Downloaded %.2f MB"), read / 1048576.0)
                    }
                }
            ).fold(
                onSuccess = { file ->
                    _isDownloadingUpdate.value = false
                    _updateDownloadProgress.value = null
                    _updateDownloadProgressText.value = null
                    onApkReady(file)
                },
                onFailure = { e ->
                    if (e is CancellationException) return@fold
                    _isDownloadingUpdate.value = false
                    _updateDownloadError.value = e.message ?: I18nCatalog.t("下载更新失败", "Failed to download update")
                }
            )
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _isDownloadingUpdate.value = false
        _updateDownloadProgress.value = null
        _updateDownloadProgressText.value = null
    }

    fun reportUpdateDownloadError(msg: String) {
        _updateDownloadError.value = msg
    }

    fun dismissPendingUpdate() {
        cancelUpdateDownload()
        _updateDownloadError.value = null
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
