package starx.app.gitdesk.ui.screen.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import starx.app.gitdesk.BuildConfig
import starx.app.gitdesk.domain.model.DeviceFlowState
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import starx.app.gitdesk.ui.i18n.I18nCatalog

data class LoginUiState(
    val selectedTab: Int = 0,
    val patToken: String = "",
    val apiBaseUrl: String = GitHubAccount.DEFAULT_API_BASE_URL,
    val showAdvanced: Boolean = false,
    val oauthClientId: String = BuildConfig.GITHUB_OAUTH_CLIENT_ID,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val deviceFlowState: DeviceFlowState = DeviceFlowState.Idle,
    val loginSuccess: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var deviceFlowJob: Job? = null

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index, errorMessage = null) }
    }

    fun updatePatToken(value: String) {
        _uiState.update { it.copy(patToken = value, errorMessage = null) }
    }

    fun updateApiBaseUrl(value: String) {
        _uiState.update { it.copy(apiBaseUrl = value, errorMessage = null) }
    }

    fun updateOAuthClientId(value: String) {
        _uiState.update { it.copy(oauthClientId = value, errorMessage = null) }
    }

    fun toggleAdvanced() {
        _uiState.update { it.copy(showAdvanced = !it.showAdvanced) }
    }

    fun submitPatLogin() {
        val state = _uiState.value
        if (state.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.loginWithPat(state.patToken, state.apiBaseUrl)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, loginSuccess = true) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: I18nCatalog.t("登录失败", "Sign-in failed"))
                    }
                }
            )
        }
    }

    fun startOAuthDeviceFlow() {
        deviceFlowJob?.cancel()
        val state = _uiState.value
        deviceFlowJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.startDeviceFlow(state.oauthClientId, state.apiBaseUrl).collect { flowState ->
                when (flowState) {
                    is DeviceFlowState.Authenticated -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                deviceFlowState = flowState,
                                loginSuccess = true
                            )
                        }
                    }
                    is DeviceFlowState.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                deviceFlowState = flowState,
                                errorMessage = flowState.message
                            )
                        }
                    }
                    else -> {
                        _uiState.update {
                            it.copy(isLoading = false, deviceFlowState = flowState)
                        }
                    }
                }
            }
        }
    }
}
