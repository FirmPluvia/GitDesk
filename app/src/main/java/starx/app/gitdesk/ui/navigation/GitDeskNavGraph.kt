package starx.app.gitdesk.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import starx.app.gitdesk.data.local.IncomingIntentAction
import starx.app.gitdesk.data.local.IncomingIntentBus
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.data.remote.AppUpdateChecker
import starx.app.gitdesk.data.remote.AppUpdateInfo
import starx.app.gitdesk.domain.model.BottomTabId
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import starx.app.gitdesk.domain.repository.AuthRepository
import starx.app.gitdesk.ui.screen.auth.LoginScreen
import starx.app.gitdesk.ui.screen.explore.ExploreScreen
import starx.app.gitdesk.ui.screen.push.PushScreen
import starx.app.gitdesk.ui.screen.repos.CodeBrowserSheet
import starx.app.gitdesk.ui.screen.repos.CodeBrowserViewModel
import starx.app.gitdesk.ui.screen.repos.RepoDetailScreen
import starx.app.gitdesk.ui.screen.repos.RepoDetailViewModel
import starx.app.gitdesk.ui.screen.repos.RepoSecretsSheet
import starx.app.gitdesk.ui.screen.repos.ReposScreen
import starx.app.gitdesk.ui.screen.repos.SecretsViewModel
import starx.app.gitdesk.ui.screen.settings.SettingsScreen
import starx.app.gitdesk.ui.screen.settings.UpdateAvailableDialog
import starx.app.gitdesk.ui.screen.tasks.TasksScreen
import starx.app.gitdesk.ui.theme.LocalIsMiuixStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private fun BottomTabId.icon(): ImageVector = when (this) {
    BottomTabId.REPOS -> Icons.Default.Folder
    BottomTabId.EXPLORE -> Icons.Default.Explore
    BottomTabId.PUSH -> Icons.Default.CloudUpload
    BottomTabId.TASKS -> Icons.Default.TaskAlt
    BottomTabId.SETTINGS -> Icons.Default.Settings
}

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository,
    uiPreferencesStorage: UiPreferencesStorage,
    private val appUpdateChecker: AppUpdateChecker,
    private val incomingIntentBus: IncomingIntentBus,
    private val gitHubRepository: GitHubRepository
) : ViewModel() {
    val pendingIntentAction: StateFlow<IncomingIntentAction?> = incomingIntentBus.pendingAction

    private val _deepLinkRepo = MutableStateFlow<GitHubRepo?>(null)
    val deepLinkRepo: StateFlow<GitHubRepo?> = _deepLinkRepo.asStateFlow()

    private val _pendingSharedFileUri = MutableStateFlow<Uri?>(null)
    val pendingSharedFileUri: StateFlow<Uri?> = _pendingSharedFileUri.asStateFlow()

    fun handleIncomingAction(action: IncomingIntentAction, onSwitchToPush: () -> Unit) {
        incomingIntentBus.consume()
        when (action) {
            is IncomingIntentAction.OpenGitHubRepo -> {
                viewModelScope.launch {
                    val detail = gitHubRepository.getRepositoryDetail(action.owner, action.repo).getOrNull()
                    val repo = if (detail != null) {
                        GitHubRepo(
                            id = detail.id,
                            name = detail.name,
                            fullName = detail.fullName,
                            ownerLogin = detail.ownerLogin,
                            description = detail.description,
                            isPrivate = detail.isPrivate,
                            isFork = false,
                            isArchived = detail.isArchived,
                            defaultBranch = detail.defaultBranch,
                            language = null,
                            stargazersCount = 0,
                            updatedAt = "",
                            htmlUrl = "https://github.com/${detail.fullName}"
                        )
                    } else {
                        GitHubRepo(
                            id = "${action.owner}/${action.repo}".hashCode().toLong(),
                            name = action.repo,
                            fullName = "${action.owner}/${action.repo}",
                            ownerLogin = action.owner,
                            description = null,
                            isPrivate = false,
                            isFork = false,
                            isArchived = false,
                            defaultBranch = "main",
                            language = null,
                            stargazersCount = 0,
                            updatedAt = "",
                            htmlUrl = "https://github.com/${action.owner}/${action.repo}"
                        )
                    }
                    _deepLinkRepo.value = repo
                }
            }
            is IncomingIntentAction.ImportSharedFile -> {
                _pendingSharedFileUri.value = action.uri
                onSwitchToPush()
            }
        }
    }

    fun closeDeepLinkRepo() {
        _deepLinkRepo.value = null
    }

    fun consumeSharedFileUri() {
        _pendingSharedFileUri.value = null
    }

    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _startupUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val startupUpdate: StateFlow<AppUpdateInfo?> = _startupUpdate.asStateFlow()

    private var hasCheckedStartupUpdate = false

    fun checkUpdateOnStartup() {
        if (hasCheckedStartupUpdate) return
        hasCheckedStartupUpdate = true
        viewModelScope.launch {
            appUpdateChecker.checkForUpdate().onSuccess { info ->
                if (info.hasUpdate) {
                    _startupUpdate.value = info
                }
            }
        }
    }

    fun dismissStartupUpdate() {
        _startupUpdate.value = null
    }
}

@Composable
fun GitDeskRoot(
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val activeAccount by rootViewModel.activeAccount.collectAsStateWithLifecycle()
    val uiConfig by rootViewModel.uiConfig.collectAsStateWithLifecycle()
    val startupUpdate by rootViewModel.startupUpdate.collectAsStateWithLifecycle()
    val pendingIntentAction by rootViewModel.pendingIntentAction.collectAsStateWithLifecycle()
    val deepLinkRepo by rootViewModel.deepLinkRepo.collectAsStateWithLifecycle()
    val pendingSharedFileUri by rootViewModel.pendingSharedFileUri.collectAsStateWithLifecycle()
    val deepLinkDetailVm: RepoDetailViewModel = hiltViewModel()
    val deepLinkCodeVm: CodeBrowserViewModel = hiltViewModel()
    val deepLinkSecretsVm: SecretsViewModel = hiltViewModel()
    var showDeepLinkCode by remember { mutableStateOf(false) }
    var showDeepLinkSecrets by remember { mutableStateOf(false) }
    val isMiuix = LocalIsMiuixStyle.current
    var showAddAccount by remember { mutableStateOf(false) }

    if (activeAccount == null || showAddAccount) {
        if (activeAccount != null && showAddAccount) {
            BackHandler { showAddAccount = false }
        }
        LoginScreen(
            onLoginSuccess = { showAddAccount = false },
            onCancel = if (activeAccount != null) ({ showAddAccount = false }) else null
        )
        return
    }

    val tabs = uiConfig.bottomTabOrder
    val startIdx = remember(uiConfig.startTab, tabs) {
        tabs.indexOf(uiConfig.startTab).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startIdx, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    BackHandler(enabled = pagerState.currentPage != startIdx) {
        scope.launch { pagerState.animateScrollToPage(startIdx) }
    }

    LaunchedEffect(activeAccount?.id) {
        if (activeAccount != null) {
            rootViewModel.checkUpdateOnStartup()
        }
    }

    LaunchedEffect(pendingIntentAction, activeAccount?.id) {
        val action = pendingIntentAction
        if (action != null && activeAccount != null) {
            rootViewModel.handleIncomingAction(action) {
                val pushIdx = tabs.indexOf(BottomTabId.PUSH)
                if (pushIdx >= 0) scope.launch { pagerState.animateScrollToPage(pushIdx) }
            }
        }
    }

    LaunchedEffect(deepLinkRepo) {
        deepLinkRepo?.let { deepLinkDetailVm.openRepo(it) }
    }

    LaunchedEffect(uiConfig.startTab) {
        val target = tabs.indexOf(uiConfig.startTab).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = if (isMiuix) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = if (isMiuix) 0.dp else 3.dp
            ) {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = pagerState.currentPage == idx,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        icon = { Icon(tab.icon(), contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = if (isMiuix) {
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        } else {
                            NavigationBarItemDefaults.colors()
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = uiConfig.enableBottomBarSwipe,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (tabs[page]) {
                    BottomTabId.REPOS -> ReposScreen()
                    BottomTabId.EXPLORE -> ExploreScreen()
                    BottomTabId.PUSH -> PushScreen(
                        incomingFileUri = pendingSharedFileUri,
                        onIncomingFileConsumed = rootViewModel::consumeSharedFileUri,
                        onNavigateToTasks = {
                            val tasksIdx = tabs.indexOf(BottomTabId.TASKS)
                            if (tasksIdx >= 0) scope.launch { pagerState.animateScrollToPage(tasksIdx) }
                        }
                    )
                    BottomTabId.TASKS -> TasksScreen()
                    BottomTabId.SETTINGS -> SettingsScreen(onAddAccountClick = { showAddAccount = true })
                }
            }
        }
    }

    if (deepLinkRepo != null) {
        RepoDetailScreen(
            onBack = rootViewModel::closeDeepLinkRepo,
            onOpenCodeBrowser = { repo, branch, branches ->
                deepLinkCodeVm.openRepository(repo.ownerLogin, repo.name, branch, branches)
                showDeepLinkCode = true
            },
            onOpenSettings = {},
            onOpenSecrets = { repo ->
                deepLinkSecretsVm.openRepo(repo.ownerLogin, repo.name)
                showDeepLinkSecrets = true
            },
            viewModel = deepLinkDetailVm
        )
    }

    if (showDeepLinkCode) {
        CodeBrowserSheet(onDismiss = { showDeepLinkCode = false }, viewModel = deepLinkCodeVm)
    }

    if (showDeepLinkSecrets) {
        RepoSecretsSheet(viewModel = deepLinkSecretsVm, onDismiss = { showDeepLinkSecrets = false })
    }

    startupUpdate?.let { info ->
        UpdateAvailableDialog(
            updateInfo = info,
            onDismiss = rootViewModel::dismissStartupUpdate
        )
    }
}
