package starx.app.gitdesk.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import starx.app.gitdesk.data.local.ApkInstallerHelper
import starx.app.gitdesk.data.local.AppLockManager
import starx.app.gitdesk.data.local.GitHubDeepLinkTarget
import starx.app.gitdesk.data.local.IncomingIntentAction
import starx.app.gitdesk.data.local.IncomingIntentBus
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoTabId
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
import starx.app.gitdesk.ui.screen.repos.RepoAccessWebhooksSheet
import starx.app.gitdesk.ui.screen.repos.RepoAccessWebhooksViewModel
import starx.app.gitdesk.ui.screen.repos.RepoDetailScreen
import starx.app.gitdesk.ui.screen.repos.RepoDetailViewModel
import starx.app.gitdesk.ui.screen.repos.RepoSecretsSheet
import starx.app.gitdesk.ui.screen.repos.RepoSettingsSheet
import starx.app.gitdesk.ui.screen.repos.ReposScreen
import starx.app.gitdesk.ui.screen.repos.ReposViewModel
import starx.app.gitdesk.ui.screen.repos.SecretsViewModel
import starx.app.gitdesk.ui.screen.settings.SettingsScreen
import starx.app.gitdesk.ui.screen.settings.UpdateAvailableDialog
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.roundToInt
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.ui.components.LiquidGlassBackdropState
import starx.app.gitdesk.ui.components.LiquidGlassSurface
import starx.app.gitdesk.ui.components.liquidGlassBackdrop
import starx.app.gitdesk.ui.components.rememberLiquidGlassBackdropState
import starx.app.gitdesk.ui.components.rememberPredictiveBackModifier
import starx.app.gitdesk.ui.i18n.AppStrings
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import starx.app.gitdesk.ui.theme.LocalFloatingBottomBarPadding
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme
import starx.app.gitdesk.ui.theme.LocalIsMiuixStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class DeepLinkOverlay {
    CODE,
    SECRETS,
    ACCESS_WEBHOOKS
}

private fun BottomTabId.icon(): ImageVector = when (this) {
    BottomTabId.REPOS -> Icons.Default.Folder
    BottomTabId.EXPLORE -> Icons.Default.Explore
    BottomTabId.PUSH -> Icons.Default.CloudUpload
    BottomTabId.SETTINGS -> Icons.Default.Settings
}

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository,
    uiPreferencesStorage: UiPreferencesStorage,
    val appLockManager: AppLockManager,
    private val appUpdateChecker: AppUpdateChecker,
    private val incomingIntentBus: IncomingIntentBus,
    private val gitHubRepository: GitHubRepository
) : ViewModel() {
    val pendingIntentAction: StateFlow<IncomingIntentAction?> = incomingIntentBus.pendingAction

    private val _deepLinkRepo = MutableStateFlow<GitHubRepo?>(null)
    val deepLinkRepo: StateFlow<GitHubRepo?> = _deepLinkRepo.asStateFlow()

    private val _deepLinkTarget = MutableStateFlow<GitHubDeepLinkTarget>(GitHubDeepLinkTarget.Overview)
    val deepLinkTarget: StateFlow<GitHubDeepLinkTarget> = _deepLinkTarget.asStateFlow()

    private val _pendingSharedFileUri = MutableStateFlow<Uri?>(null)
    val pendingSharedFileUri: StateFlow<Uri?> = _pendingSharedFileUri.asStateFlow()

    fun openRepo(repo: GitHubRepo) {
        _deepLinkTarget.value = GitHubDeepLinkTarget.Overview
        _deepLinkRepo.value = repo
    }

    fun handleIncomingAction(action: IncomingIntentAction, onSwitchTab: (BottomTabId) -> Unit) {
        incomingIntentBus.consume()
        when (action) {
            is IncomingIntentAction.SwitchBottomTab -> {
                onSwitchTab(action.tab)
            }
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
                    _deepLinkTarget.value = action.target
                    _deepLinkRepo.value = repo
                }
            }
            is IncomingIntentAction.ImportSharedFile -> {
                _pendingSharedFileUri.value = action.uri
                onSwitchTab(BottomTabId.PUSH)
            }
        }
    }

    fun closeDeepLinkRepo() {
        _deepLinkRepo.value = null
        _deepLinkTarget.value = GitHubDeepLinkTarget.Overview
    }

    fun consumeSharedFileUri() {
        _pendingSharedFileUri.value = null
    }

    val activeAccount: StateFlow<GitHubAccount?> = authRepository.activeAccount
    val uiConfig: StateFlow<UiCustomizationConfig> = uiPreferencesStorage.config

    private val _startupUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val startupUpdate: StateFlow<AppUpdateInfo?> = _startupUpdate.asStateFlow()

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateDownloadProgress = MutableStateFlow<Float?>(null)
    val updateDownloadProgress: StateFlow<Float?> = _updateDownloadProgress.asStateFlow()

    private val _updateDownloadProgressText = MutableStateFlow<String?>(null)
    val updateDownloadProgressText: StateFlow<String?> = _updateDownloadProgressText.asStateFlow()

    private val _updateDownloadError = MutableStateFlow<String?>(null)
    val updateDownloadError: StateFlow<String?> = _updateDownloadError.asStateFlow()

    private var updateDownloadJob: Job? = null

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

    fun downloadAndInstallStartupUpdate(onApkReady: (File) -> Unit) {
        val info = _startupUpdate.value ?: return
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

    fun cancelStartupUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _isDownloadingUpdate.value = false
        _updateDownloadProgress.value = null
        _updateDownloadProgressText.value = null
    }

    fun reportStartupUpdateError(msg: String) {
        _updateDownloadError.value = msg
    }

    fun dismissStartupUpdate() {
        cancelStartupUpdateDownload()
        _updateDownloadError.value = null
        _startupUpdate.value = null
    }
}

@Composable
fun GitDeskRoot(
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val activeAccount by rootViewModel.activeAccount.collectAsStateWithLifecycle()
    val isAppLockEnabled by rootViewModel.appLockManager.isEnabled.collectAsStateWithLifecycle()
    val isAppUnlocked by rootViewModel.appLockManager.isUnlocked.collectAsStateWithLifecycle()
    val uiConfig by rootViewModel.uiConfig.collectAsStateWithLifecycle()
    val startupUpdate by rootViewModel.startupUpdate.collectAsStateWithLifecycle()
    val isDownloadingUpdate by rootViewModel.isDownloadingUpdate.collectAsStateWithLifecycle()
    val updateDownloadProgress by rootViewModel.updateDownloadProgress.collectAsStateWithLifecycle()
    val updateDownloadProgressText by rootViewModel.updateDownloadProgressText.collectAsStateWithLifecycle()
    val updateDownloadError by rootViewModel.updateDownloadError.collectAsStateWithLifecycle()
    val rootContext = LocalContext.current
    val pendingIntentAction by rootViewModel.pendingIntentAction.collectAsStateWithLifecycle()
    val deepLinkRepo by rootViewModel.deepLinkRepo.collectAsStateWithLifecycle()
    val deepLinkTarget by rootViewModel.deepLinkTarget.collectAsStateWithLifecycle()
    val pendingSharedFileUri by rootViewModel.pendingSharedFileUri.collectAsStateWithLifecycle()
    val deepLinkDetailVm: RepoDetailViewModel = hiltViewModel()
    val deepLinkCodeVm: CodeBrowserViewModel = hiltViewModel()
    val deepLinkSecretsVm: SecretsViewModel = hiltViewModel()
    val deepLinkReposVm: ReposViewModel = hiltViewModel()
    val deepLinkReposState by deepLinkReposVm.uiState.collectAsStateWithLifecycle()
    val deepLinkAccessVm: RepoAccessWebhooksViewModel = hiltViewModel()
    val deepLinkOverlays = rememberOverlayBackStack<DeepLinkOverlay>()
    val isMiuix = LocalIsMiuixStyle.current
    val strings = LocalStrings.current
    var showAddAccount by remember { mutableStateOf(false) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    if (isAppLockEnabled && !isAppUnlocked) {
        var lockError by remember { mutableStateOf<String?>(null) }
        val triggerUnlock = {
            lockError = null
            rootViewModel.appLockManager.authenticate(
                context = rootContext,
                onSuccess = { lockError = null },
                onError = { msg -> lockError = msg }
            )
        }
        LaunchedEffect(Unit) { triggerUnlock() }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(_i18n.t("GitDesk 已锁定"), style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = _i18n.t("请使用指纹、面容或设备密码解锁"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!lockError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = lockError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = triggerUnlock) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(_i18n.t("立即验证解锁"))
                }
            }
        }
        return
    }

    if ((activeAccount == null && !isGuestMode) || showAddAccount) {
        val canDismissLogin = showAddAccount
        val loginBackMod = rememberPredictiveBackModifier(
            canGoBack = canDismissLogin,
            onBack = { showAddAccount = false }
        )
        Box(modifier = Modifier.fillMaxSize().then(loginBackMod)) {
            LoginScreen(
                onLoginSuccess = {
                    showAddAccount = false
                    isGuestMode = false
                },
                onCancel = if (canDismissLogin) ({ showAddAccount = false }) else null,
                onSkipLogin = if (activeAccount == null && !showAddAccount) ({ isGuestMode = true }) else null
            )
        }
        return
    }

    val tabs = uiConfig.bottomTabOrder
    val effectiveStartTab = if (activeAccount == null && isGuestMode && tabs.contains(BottomTabId.EXPLORE)) {
        BottomTabId.EXPLORE
    } else {
        uiConfig.startTab
    }
    val startIdx = remember(effectiveStartTab, tabs) {
        tabs.indexOf(effectiveStartTab).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startIdx, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    val rootTabBackModifier = rememberPredictiveBackModifier(
        canGoBack = pagerState.currentPage != startIdx,
        onBack = { scope.launch { pagerState.animateScrollToPage(startIdx) } }
    )

    LaunchedEffect(activeAccount?.id) {
        if (activeAccount != null) {
            rootViewModel.checkUpdateOnStartup()
        }
    }

    LaunchedEffect(pendingIntentAction, activeAccount?.id) {
        val action = pendingIntentAction
        if (action != null && activeAccount != null) {
            rootViewModel.handleIncomingAction(action) { targetTab ->
                val idx = tabs.indexOf(targetTab)
                if (idx >= 0) scope.launch { pagerState.animateScrollToPage(idx) }
            }
        }
    }

    LaunchedEffect(deepLinkRepo, deepLinkTarget) {
        val repo = deepLinkRepo ?: return@LaunchedEffect
        deepLinkDetailVm.openRepo(repo)
        when (val target = deepLinkTarget) {
            GitHubDeepLinkTarget.Overview -> Unit
            is GitHubDeepLinkTarget.Issues,
            is GitHubDeepLinkTarget.PullRequests,
            is GitHubDeepLinkTarget.Actions,
            is GitHubDeepLinkTarget.Releases,
            is GitHubDeepLinkTarget.Commits -> deepLinkDetailVm.openDeepLinkTarget(target)
            is GitHubDeepLinkTarget.Code -> {
                val targetBranch = target.ref?.takeIf { it.isNotBlank() } ?: repo.defaultBranch
                deepLinkCodeVm.openRepository(
                    owner = repo.ownerLogin,
                    repoName = repo.name,
                    branch = targetBranch,
                    branches = emptyList(),
                    initialPath = target.path,
                    openAsFile = target.isFile,
                    initialLine = target.lineNumber
                )
                deepLinkOverlays.push(DeepLinkOverlay.CODE)
            }
        }
    }

    LaunchedEffect(uiConfig.startTab) {
        val target = tabs.indexOf(uiConfig.startTab).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val liquidGlassMode = uiConfig.liquidGlassMode
    val backdropState = rememberLiquidGlassBackdropState()

    if (liquidGlassMode == LiquidGlassMode.OFF) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = if (isMiuix) 0.dp else 3.dp
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == idx,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            icon = { Icon(tab.icon(), contentDescription = strings.bottomTabLabel(tab)) },
                            label = { Text(strings.bottomTabLabel(tab)) },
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
                    .then(rootTabBackModifier)
            ) { page ->
                Box(modifier = Modifier.fillMaxSize()) {
                    when (tabs[page]) {
                        BottomTabId.REPOS -> ReposScreen(
                            isLoggedIn = activeAccount != null,
                            onLoginClick = { showAddAccount = true }
                        )
                        BottomTabId.EXPLORE -> ExploreScreen()
                        BottomTabId.PUSH -> PushScreen(
                            incomingFileUri = pendingSharedFileUri,
                            onIncomingFileConsumed = rootViewModel::consumeSharedFileUri,
                            isLoggedIn = activeAccount != null,
                            onLoginClick = { showAddAccount = true }
                        )
                        BottomTabId.SETTINGS -> SettingsScreen(onAddAccountClick = { showAddAccount = true }, onOpenRepo = rootViewModel::openRepo)
                    }
                }
            }
        }
    } else {
        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val density = LocalDensity.current
        var measuredBottomBarHeightPx by remember { mutableStateOf(0) }
        val floatingBottomBarPadding = if (measuredBottomBarHeightPx > 0) {
            with(density) { measuredBottomBarHeightPx.toDp() } + 16.dp
        } else {
            108.dp + navBarBottomPadding
        }
        CompositionLocalProvider(LocalFloatingBottomBarPadding provides floatingBottomBarPadding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = uiConfig.enableBottomBarSwipe,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(rootTabBackModifier)
                        .liquidGlassBackdrop(
                            state = backdropState,
                            backgroundColor = MaterialTheme.colorScheme.background
                        )
                ) { page ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (tabs[page]) {
                            BottomTabId.REPOS -> ReposScreen(
                                isLoggedIn = activeAccount != null,
                                onLoginClick = { showAddAccount = true }
                            )
                            BottomTabId.EXPLORE -> ExploreScreen()
                            BottomTabId.PUSH -> PushScreen(
                                incomingFileUri = pendingSharedFileUri,
                                onIncomingFileConsumed = rootViewModel::consumeSharedFileUri,
                                isLoggedIn = activeAccount != null,
                                onLoginClick = { showAddAccount = true }
                            )
                            BottomTabId.SETTINGS -> SettingsScreen(onAddAccountClick = { showAddAccount = true }, onOpenRepo = rootViewModel::openRepo)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { measuredBottomBarHeightPx = it.height }
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    LiquidGlassBottomBar(
                        tabs = tabs,
                        currentPage = pagerState.currentPage,
                        pageOffsetFraction = pagerState.currentPageOffsetFraction,
                        backdropState = backdropState,
                        mode = liquidGlassMode,
                        strings = strings,
                        onSelectTab = { idx ->
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (deepLinkRepo != null) {
        RepoDetailScreen(
            onBack = {
                deepLinkOverlays.clear()
                rootViewModel.closeDeepLinkRepo()
            },
            onOpenCodeBrowser = { repo, branch, branches, initialPath, openAsFile ->
                deepLinkCodeVm.openRepository(repo.ownerLogin, repo.name, branch, branches, initialPath, openAsFile)
                deepLinkOverlays.push(DeepLinkOverlay.CODE)
            },
            onOpenSettings = { repo ->
                deepLinkReposVm.openRepoSettings(repo)
            },
            onOpenSecrets = { repo ->
                deepLinkSecretsVm.openRepo(repo.ownerLogin, repo.name)
                deepLinkOverlays.push(DeepLinkOverlay.SECRETS)
            },
            viewModel = deepLinkDetailVm
        )
    }

    when (deepLinkOverlays.current) {
        DeepLinkOverlay.CODE -> CodeBrowserSheet(onDismiss = { deepLinkOverlays.pop() }, viewModel = deepLinkCodeVm)
        DeepLinkOverlay.SECRETS -> RepoSecretsSheet(viewModel = deepLinkSecretsVm, onDismiss = { deepLinkOverlays.pop() })
        DeepLinkOverlay.ACCESS_WEBHOOKS -> RepoAccessWebhooksSheet(viewModel = deepLinkAccessVm, onDismiss = { deepLinkOverlays.pop() })
        null -> Unit
    }

    if (deepLinkReposState.showSettingsSheet) {
        RepoSettingsSheet(
            detail = deepLinkReposState.repoDetail,
            branches = deepLinkReposState.selectedRepoBranches,
            isLoading = deepLinkReposState.isSavingSettings,
            statusMessage = deepLinkReposState.settingsMessage,
            onSave = deepLinkReposVm::saveRepoSettings,
            onOpenSecrets = { detail ->
                deepLinkReposVm.dismissRepoSettings()
                deepLinkSecretsVm.openRepo(detail.ownerLogin, detail.name)
                deepLinkOverlays.push(DeepLinkOverlay.SECRETS)
            },
            onOpenAccessWebhooks = { detail ->
                deepLinkReposVm.dismissRepoSettings()
                deepLinkAccessVm.openRepo(detail.ownerLogin, detail.name)
                deepLinkOverlays.push(DeepLinkOverlay.ACCESS_WEBHOOKS)
            },
            onDelete = {
                deepLinkReposVm.deleteCurrentRepository()
                deepLinkOverlays.clear()
                rootViewModel.closeDeepLinkRepo()
            },
            onDismiss = deepLinkReposVm::dismissRepoSettings
        )
    }

    startupUpdate?.let { info ->
        UpdateAvailableDialog(
            updateInfo = info,
            isDownloading = isDownloadingUpdate,
            downloadProgress = updateDownloadProgress,
            downloadProgressText = updateDownloadProgressText,
            downloadError = updateDownloadError,
            onDownloadAndInstall = {
                rootViewModel.downloadAndInstallStartupUpdate { apkFile ->
                    val err = ApkInstallerHelper.installApk(rootContext, apkFile)
                    if (err != null) rootViewModel.reportStartupUpdateError(err)
                    else rootViewModel.dismissStartupUpdate()
                }
            },
            onCancelDownload = rootViewModel::cancelStartupUpdateDownload,
            onDismiss = rootViewModel::dismissStartupUpdate
        )
    }
}

@Composable
private fun LiquidGlassBottomBar(
    tabs: List<BottomTabId>,
    currentPage: Int,
    pageOffsetFraction: Float,
    backdropState: LiquidGlassBackdropState,
    mode: LiquidGlassMode,
    strings: AppStrings,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val innerPadDp = 6.dp
    val innerPadPx = with(density) { innerPadDp.toPx() }

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var lastHapticIndex by remember { mutableStateOf(currentPage) }

    val pagerFraction = (currentPage + pageOffsetFraction).coerceIn(0f, (tabs.size - 1).toFloat())
    val targetFraction = dragFraction ?: pagerFraction
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = if (dragFraction != null) Spring.DampingRatioNoBouncy else 0.72f,
            stiffness = if (dragFraction != null) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "liquidPillFraction"
    )

    val isInteracting = dragFraction != null || abs(pageOffsetFraction) > 0.02f
    val pillScaleX by animateFloatAsState(
        targetValue = if (dragFraction != null) 1.07f else if (isInteracting) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "liquidPillScaleX"
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (dragFraction != null) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "liquidPillScaleY"
    )
    val lensBoost by animateFloatAsState(
        targetValue = if (dragFraction != null) 1.0f else if (isInteracting) 0.65f else 0.30f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "liquidLensBoost"
    )

    val tabWidthPx = if (rowSize.width > 0) rowSize.width.toFloat() / tabs.size else 0f
    val pillHeightPx = rowSize.height.toFloat()
    val lensCenterPx = if (tabWidthPx > 1f && pillHeightPx > 1f) {
        Offset(
            x = innerPadPx + (animatedFraction + 0.5f) * tabWidthPx,
            y = innerPadPx + pillHeightPx * 0.5f
        )
    } else {
        Offset.Unspecified
    }
    val lensSizePx = if (tabWidthPx > 1f && pillHeightPx > 1f) {
        Size(width = tabWidthPx * pillScaleX, height = pillHeightPx * pillScaleY)
    } else {
        Size.Zero
    }

    val activePillFill = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val activePillRim = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.80f),
                    Color.White.copy(alpha = 0.18f)
                )
            )
        }
    }

    LiquidGlassSurface(
        backdropState = backdropState,
        mode = mode,
        cornerRadius = 30.dp,
        lensCenterPx = lensCenterPx,
        lensSizePx = lensSizePx,
        lensBoost = lensBoost,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadDp)
                .onSizeChanged { rowSize = it }
                .pointerInput(tabs.size, rowSize.width) {
                    if (rowSize.width <= 0 || tabs.size <= 1) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            val w = rowSize.width.toFloat() / tabs.size
                            val frac = ((startOffset.x / w) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                            dragFraction = frac
                            lastHapticIndex = frac.roundToInt()
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val w = rowSize.width.toFloat() / tabs.size
                            val frac = ((change.position.x / w) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                            dragFraction = frac
                            val idx = frac.roundToInt()
                            if (idx != lastHapticIndex) {
                                lastHapticIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val target = (dragFraction ?: pagerFraction).roundToInt().coerceIn(0, tabs.size - 1)
                            dragFraction = null
                            onSelectTab(target)
                        },
                        onDragCancel = {
                            dragFraction = null
                        }
                    )
                }
        ) {
            if (tabWidthPx > 0f && pillHeightPx > 0f) {
                val pillWidthDp = with(density) { tabWidthPx.toDp() }
                val pillHeightDp = with(density) { pillHeightPx.toDp() }
                val pillShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .size(width = pillWidthDp, height = pillHeightDp)
                        .graphicsLayer {
                            translationX = animatedFraction * tabWidthPx
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .clip(pillShape)
                        .background(activePillFill)
                        .border(BorderStroke(0.75.dp, activePillRim), pillShape)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val highlightedIdx = animatedFraction.roundToInt().coerceIn(0, tabs.size - 1)
                tabs.forEachIndexed { idx, tab ->
                    val selected = highlightedIdx == idx
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else if (isDark) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                        },
                        label = "liquidTabColor"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSelectTab(idx)
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon(),
                            contentDescription = strings.bottomTabLabel(tab),
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.bottomTabLabel(tab),
                            color = contentColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
