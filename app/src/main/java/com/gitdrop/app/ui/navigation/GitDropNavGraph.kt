package com.gitdrop.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.data.local.UiPreferencesStorage
import com.gitdrop.app.domain.model.BottomTabId
import com.gitdrop.app.domain.model.GitHubAccount
import com.gitdrop.app.domain.model.UiCustomizationConfig
import com.gitdrop.app.domain.repository.AuthRepository
import com.gitdrop.app.ui.screen.auth.LoginScreen
import com.gitdrop.app.ui.screen.push.PushScreen
import com.gitdrop.app.ui.screen.repos.ReposScreen
import com.gitdrop.app.ui.screen.settings.SettingsScreen
import com.gitdrop.app.ui.screen.tasks.TasksScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

private fun BottomTabId.icon(): ImageVector = when (this) {
    BottomTabId.REPOS -> Icons.Default.Folder
    BottomTabId.PUSH -> Icons.Default.CloudUpload
    BottomTabId.TASKS -> Icons.Default.TaskAlt
    BottomTabId.SETTINGS -> Icons.Default.Settings
}

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository,
    uiPreferencesStorage: UiPreferencesStorage
) : ViewModel() {
    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config
}

@Composable
fun GitDropRoot(
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val activeAccount by rootViewModel.activeAccount.collectAsStateWithLifecycle()
    val uiConfig by rootViewModel.uiConfig.collectAsStateWithLifecycle()
    var showAddAccount by remember { mutableStateOf(false) }
    var selectedTab by remember(uiConfig.startTab) { mutableStateOf(uiConfig.startTab) }

    if (activeAccount == null || showAddAccount) {
        LoginScreen(
            onLoginSuccess = { showAddAccount = false },
            onCancel = if (activeAccount != null) ({ showAddAccount = false }) else null
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                uiConfig.bottomTabOrder.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon(), contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                BottomTabId.REPOS -> ReposScreen()
                BottomTabId.PUSH -> PushScreen(onNavigateToTasks = { selectedTab = BottomTabId.TASKS })
                BottomTabId.TASKS -> TasksScreen()
                BottomTabId.SETTINGS -> SettingsScreen(onAddAccountClick = { showAddAccount = true })
            }
        }
    }
}
