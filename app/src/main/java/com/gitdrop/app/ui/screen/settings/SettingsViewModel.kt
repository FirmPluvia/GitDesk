package com.gitdrop.app.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitdrop.app.data.local.TokenStorage
import com.gitdrop.app.domain.model.GitHubAccount
import com.gitdrop.app.domain.repository.AuthRepository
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
    private val tokenStorage: TokenStorage
) : ViewModel() {

    val accounts: StateFlow<List<GitHubAccount>> = authRepository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _pickerMode = MutableStateFlow(tokenStorage.getDefaultPickerMode())
    val pickerMode: StateFlow<String> = _pickerMode.asStateFlow()

    private val _rootEnabled = MutableStateFlow(tokenStorage.isRootEnabled())
    val rootEnabled: StateFlow<Boolean> = _rootEnabled.asStateFlow()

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
        tokenStorage.setRootEnabled(enabled)
        _rootEnabled.value = enabled
    }
}
