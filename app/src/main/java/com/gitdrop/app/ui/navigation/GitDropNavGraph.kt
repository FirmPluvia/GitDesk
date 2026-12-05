package com.gitdrop.app.ui.navigation

import androidx.compose.foundation.layout.Box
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
import com.gitdrop.app.domain.model.GitHubAccount
import com.gitdrop.app.domain.repository.AuthRepository
import com.gitdrop.app.ui.screen.auth.LoginScreen
import com.gitdrop.app.ui.screen.push.PushScreen
import com.gitdrop.app.ui.screen.repos.ReposScreen
import com.gitdrop.app.ui.screen.settings.SettingsScreen
import com.gitdrop.app.ui.screen.tasks.TasksScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

enum class MainTab(val label: String, val icon: ImageVector) {
    REPOS("仓库", Icons.Default.Folder),
    PUSH("推送", Icons.Default.CloudUpload),
    TASKS("任务", Icons.Default.TaskAlt),
    SETTINGS("设置", Icons.Default.Settings)
}

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
}

@Composable
fun GitDropRoot(
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val activeAccount by rootViewModel.activeAccount.collectAsStateWithLifecycle()
    var showAddAccount by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(MainTab.REPOS) }

    if (activeAccount == null || showAddAccount) {
        LoginScreen(
            onLoginSuccess = { showAddAccount = false },
            onCancel = if (activeAccount != null) ({ showAddAccount = false }) else null
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                MainTab.REPOS -> ReposScreen()
                MainTab.PUSH -> PushScreen(onNavigateToTasks = { selectedTab = MainTab.TASKS })
                MainTab.TASKS -> TasksScreen()
                MainTab.SETTINGS -> SettingsScreen(onAddAccountClick = { showAddAccount = true })
            }
        }
    }
}
