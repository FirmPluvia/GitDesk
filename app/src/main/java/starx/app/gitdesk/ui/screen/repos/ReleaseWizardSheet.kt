package starx.app.gitdesk.ui.screen.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.content.Intent
import android.net.Uri
import starx.app.gitdesk.data.local.ApkInstallerHelper
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.data.local.DownloadedFileOpener
import starx.app.gitdesk.data.local.SavedDownloadFile
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.ReleaseApkBehavior
import starx.app.gitdesk.ui.components.DownloadCompletedCard
import starx.app.gitdesk.data.local.DetectedProjectVersion
import starx.app.gitdesk.data.local.VersionBumpHelper
import starx.app.gitdesk.data.remote.AiAssistantClient
import starx.app.gitdesk.domain.model.RepoReleaseAsset
import starx.app.gitdesk.domain.repository.GitHubRepository
import starx.app.gitdesk.ui.components.AppModalBottomSheet
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
import java.io.File
import javax.inject.Inject

data class ReleaseWizardUiState(
    val isDetecting: Boolean = false,
    val detected: DetectedProjectVersion? = null,
    val isRunning: Boolean = false,
    val currentStage: String = "",
    val logs: List<String> = emptyList(),
    val errorMessage: String? = null,
    val readyApkAsset: RepoReleaseAsset? = null,
    val isDownloadingApk: Boolean = false,
    val apkDownloadProgress: Float? = null,
    val completedDownload: SavedDownloadFile? = null,
    val finished: Boolean = false,
    val isGeneratingNotes: Boolean = false,
    val generatedReleaseNotes: String = ""
)

@HiltViewModel
class ReleaseWizardViewModel @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val aiAssistantClient: AiAssistantClient,
    private val uiPreferencesStorage: UiPreferencesStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReleaseWizardUiState())
    val uiState: StateFlow<ReleaseWizardUiState> = _uiState.asStateFlow()

    private var wizardJob: Job? = null

    fun detectProjectVersion(owner: String, repo: String, branch: String) {
        wizardJob?.cancel()
        viewModelScope.launch {
            _uiState.value = ReleaseWizardUiState(isDetecting = true)
            val gradleFile = gitHubRepository.getFileContent(owner, repo, "app/build.gradle.kts", branch).getOrNull()
            val detected = if (gradleFile != null && !gradleFile.textContent.isNullOrBlank()) {
                VersionBumpHelper.detectFromGradleKts(gradleFile.path, gradleFile.sha, gradleFile.textContent)
            } else {
                val pkgFile = gitHubRepository.getFileContent(owner, repo, "package.json", branch).getOrNull()
                if (pkgFile != null && !pkgFile.textContent.isNullOrBlank()) {
                    VersionBumpHelper.detectFromPackageJson(pkgFile.path, pkgFile.sha, pkgFile.textContent)
                } else null
            }
            _uiState.update { it.copy(isDetecting = false, detected = detected) }
        }
    }

    fun startReleasePipeline(
        owner: String,
        repo: String,
        branch: String,
        versionName: String,
        versionCode: Int?,
        shouldBumpFile: Boolean,
        createTag: Boolean = true,
        trackActionsAndApk: Boolean,
        isPrerelease: Boolean = false
    ) {
        val cleanVer = versionName.trim().removePrefix("v").removePrefix("V")
        if (cleanVer.isBlank()) return
        val tagName = "v$cleanVer"

        wizardJob?.cancel()
        wizardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    currentStage = I18nCatalog.t("准备发版 $tagName…", "Preparing release $tagName…"),
                    logs = listOf(I18nCatalog.t("开始一键发版流程：$owner/$repo ($branch) -> $tagName", "Starting release wizard: $owner/$repo ($branch) -> $tagName")),
                    errorMessage = null,
                    readyApkAsset = null,
                    finished = false
                )
            }

            fun appendLog(msg: String, stage: String? = null) {
                _uiState.update { s ->
                    s.copy(
                        currentStage = stage ?: s.currentStage,
                        logs = s.logs + msg
                    )
                }
            }

            // 1. Optional version bump commit
            var targetCommitSha: String? = null
            val detected = _uiState.value.detected
            if (shouldBumpFile && detected != null) {
                appendLog(I18nCatalog.t("1/4 更新 ${detected.filePath} 至 $cleanVer…", "1/4 Updating ${detected.filePath} to $cleanVer…"), I18nCatalog.t("1/4 提交版本升级"))
                val updatedContent = VersionBumpHelper.applyVersionBump(
                    filePath = detected.filePath,
                    content = detected.rawContent,
                    newVersionName = cleanVer,
                    newVersionCode = versionCode
                )
                val commitMsg = if (versionCode != null) {
                    "chore: bump version to $tagName ($versionCode)"
                } else {
                    "chore: bump version to $tagName"
                }
                val saveRes = gitHubRepository.saveFileContent(
                    owner = owner,
                    repo = repo,
                    path = detected.filePath,
                    branch = branch,
                    content = updatedContent,
                    message = commitMsg,
                    sha = detected.fileSha
                )
                val newSha = saveRes.getOrElse { err ->
                    _uiState.update { it.copy(isRunning = false, errorMessage = I18nCatalog.t("更新版本文件失败：${err.message}", "Failed to update version file: ${err.message}")) }
                    return@launch
                }
                targetCommitSha = newSha
                appendLog(I18nCatalog.t("✓ 版本文件已提交 (${newSha.take(7)})", "✓ Version file committed (${newSha.take(7)})"))
            } else {
                appendLog(I18nCatalog.t("1/4 获取分支 $branch 最新提交…", "1/4 Fetching latest commit on $branch…"), I18nCatalog.t("1/4 获取最新提交"))
                val commits = gitHubRepository.listCommits(owner, repo, branch, page = 1).getOrElse { err ->
                    _uiState.update { it.copy(isRunning = false, errorMessage = I18nCatalog.t("获取最新提交失败：${err.message}", "Failed to fetch latest commit: ${err.message}")) }
                    return@launch
                }
                targetCommitSha = commits.firstOrNull()?.sha
                if (targetCommitSha.isNullOrBlank()) {
                    _uiState.update { it.copy(isRunning = false, errorMessage = I18nCatalog.t("未找到分支 $branch 的提交记录", "No commits found on branch $branch")) }
                    return@launch
                }
                appendLog(I18nCatalog.t("✓ 使用当前提交 (${targetCommitSha.take(7)})", "✓ Using current commit (${targetCommitSha.take(7)})"))
            }

            if (!createTag) {
                appendLog(I18nCatalog.t("已跳过自动打标签，版本流程完成", "Skipped auto-tagging; release flow complete"))
                _uiState.update { it.copy(isRunning = false, currentStage = I18nCatalog.t("已完成版本提交", "Version bump committed"), finished = true) }
                return@launch
            }

            // 2. Create tag
            appendLog(I18nCatalog.t("2/4 创建标签 $tagName…", "2/4 Creating tag $tagName…"), I18nCatalog.t("2/4 推送标签 $tagName", "2/4 Pushing tag $tagName"))
            gitHubRepository.createTag(owner, repo, tagName, targetCommitSha).onFailure { err ->
                _uiState.update { it.copy(isRunning = false, errorMessage = I18nCatalog.t("创建标签 $tagName 失败：${err.message}", "Failed to create tag $tagName: ${err.message}")) }
                return@launch
            }
            appendLog(I18nCatalog.t("✓ 标签 $tagName 已推送，正在触发 GitHub Actions", "✓ Tag $tagName pushed; triggering GitHub Actions"))

            if (!trackActionsAndApk) {
                if (isPrerelease) {
                    gitHubRepository.createRelease(
                        owner = owner,
                        repo = repo,
                        tagName = tagName,
                        name = tagName,
                        body = _uiState.value.generatedReleaseNotes,
                        isPrerelease = true
                    ).onSuccess {
                        appendLog(I18nCatalog.t("✓ 已创建预览发布 Release $tagName", "✓ Created pre-release $tagName"))
                    }.onFailure { err ->
                        appendLog(I18nCatalog.t("⚠ 创建预览发布失败：${err.message}", "⚠ Failed to create pre-release: ${err.message}"))
                    }
                }
                _uiState.update { it.copy(isRunning = false, currentStage = I18nCatalog.t("标签 $tagName 已发布", "Tag $tagName published"), finished = true) }
                return@launch
            }

            // 3. Poll Actions run for tag
            appendLog(I18nCatalog.t("3/4 正在等待 GitHub Actions 构建完成（约 2~5 分钟）…"), I18nCatalog.t("3/4 追踪 Actions 构建"))
            var buildSucceeded = false
            for (attempt in 1..40) {
                delay(10_000)
                val runs = gitHubRepository.listWorkflowRuns(owner, repo).getOrNull().orEmpty()
                val tagRun = runs.firstOrNull { it.branch == tagName }
                if (tagRun != null) {
                    if (tagRun.status == "completed") {
                        if (tagRun.conclusion == "success") {
                            appendLog(I18nCatalog.t("✓ Actions 构建成功 (#${tagRun.runNumber})", "✓ Actions build succeeded (#${tagRun.runNumber})"))
                            buildSucceeded = true
                            break
                        } else {
                            _uiState.update {
                                it.copy(
                                    isRunning = false,
                                    errorMessage = I18nCatalog.t("Actions 构建结束但未成功：${tagRun.conclusion ?: "unknown"}", "Actions build finished with: ${tagRun.conclusion ?: "unknown"}")
                                )
                            }
                            return@launch
                        }
                    } else {
                        _uiState.update { it.copy(currentStage = I18nCatalog.t("3/4 构建中 (${tagRun.status})… 第 ${attempt * 10}s", "3/4 Building (${tagRun.status})… ${attempt * 10}s")) }
                    }
                }
            }

            if (!buildSucceeded) {
                appendLog(I18nCatalog.t("⚠ 追踪超时，构建可能仍在云端运行，可稍后在 Actions / Releases 页面查看", "⚠ Tracking timed out; check Actions / Releases later"))
                _uiState.update { it.copy(isRunning = false, currentStage = I18nCatalog.t("构建追踪超时", "Build tracking timed out"), finished = true) }
                return@launch
            }

            // 4. Fetch release APK asset
            appendLog(I18nCatalog.t("4/4 检查 Release $tagName 的 APK 产物…", "4/4 Checking APK assets in Release $tagName…"), I18nCatalog.t("4/4 获取 Release APK"))
            delay(3_000)
            val releases = gitHubRepository.listReleases(owner, repo).getOrNull().orEmpty()
            val targetRel = releases.firstOrNull { it.tagName == tagName }
            val aiNotes = _uiState.value.generatedReleaseNotes.trim()
            if (targetRel != null) {
                val needPrereleaseUpdate = isPrerelease && !targetRel.isPrerelease
                val needNotesUpdate = aiNotes.isNotBlank() && aiNotes != targetRel.body.trim()
                if (needPrereleaseUpdate || needNotesUpdate) {
                    val nextBody = if (needNotesUpdate) {
                        if (targetRel.body.isBlank()) aiNotes else "$aiNotes\n\n---\n\n${targetRel.body}"
                    } else targetRel.body
                    gitHubRepository.updateRelease(
                        owner = owner,
                        repo = repo,
                        releaseId = targetRel.id,
                        tagName = tagName,
                        name = targetRel.name.ifBlank { tagName },
                        body = nextBody,
                        isPrerelease = if (isPrerelease) true else targetRel.isPrerelease
                    ).onSuccess {
                        if (needNotesUpdate) appendLog(I18nCatalog.t("✓ 已将 AI Release Notes 写入 Release $tagName", "✓ Saved AI Release Notes to Release $tagName"))
                        if (needPrereleaseUpdate) appendLog(I18nCatalog.t("✓ 已将 Release $tagName 设为预览发布 (Pre-release)", "✓ Marked Release $tagName as Pre-release"))
                    }.onFailure { err ->
                        appendLog(I18nCatalog.t("⚠ 更新 Release 信息失败：${err.message}", "⚠ Failed to update Release: ${err.message}"))
                    }
                }
            } else if (isPrerelease || aiNotes.isNotBlank()) {
                gitHubRepository.createRelease(
                    owner = owner,
                    repo = repo,
                    tagName = tagName,
                    name = tagName,
                    body = aiNotes,
                    isPrerelease = isPrerelease
                ).onSuccess {
                    appendLog(I18nCatalog.t("✓ 已创建 Release $tagName", "✓ Created Release $tagName") + if (isPrerelease) " (Pre-release)" else "")
                }.onFailure { err ->
                    appendLog(I18nCatalog.t("⚠ 创建 Release 失败：${err.message}", "⚠ Failed to create Release: ${err.message}"))
                }
            }
            val apkAsset = targetRel?.assets?.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            if (apkAsset != null) {
                appendLog(I18nCatalog.t("✓ 已就绪：${apkAsset.name}，点击下方按钮一键下载安装", "✓ Ready: ${apkAsset.name}; tap below to download & install"))
            } else {
                appendLog(I18nCatalog.t("✓ Release $tagName 已发布（未检测到 .apk 附件）", "✓ Release $tagName published (no .apk asset found)"))
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    currentStage = I18nCatalog.t("发版 $tagName 完成！", "Release $tagName complete!"),
                    readyApkAsset = apkAsset,
                    finished = true
                )
            }
        }
    }

    fun dismissCompletedDownload() {
        _uiState.update { it.copy(completedDownload = null) }
    }

    fun setCompletedDownload(file: SavedDownloadFile) {
        _uiState.update { it.copy(completedDownload = file) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun downloadAndInstallApk(
        asset: RepoReleaseAsset,
        onApkReady: (File) -> Unit,
        onOpenInBrowser: (String) -> Unit
    ) {
        val cfg = uiPreferencesStorage.getConfigSync()
        if (cfg.releaseApkBehavior == ReleaseApkBehavior.OPEN_IN_BROWSER) {
            val targetUrl = DownloadProxyHelper.applyProxyIfEnabled(asset.downloadUrl, cfg)
            onOpenInBrowser(targetUrl)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingApk = true, apkDownloadProgress = 0f, completedDownload = null, errorMessage = null) }
            if (cfg.releaseApkBehavior == ReleaseApkBehavior.DOWNLOAD_ONLY) {
                gitHubRepository.downloadReleaseAssetToDownloads(
                    downloadUrl = asset.downloadUrl,
                    fileName = asset.name,
                    onProgress = { read, total ->
                        if (total > 0L) {
                            _uiState.update { it.copy(apkDownloadProgress = (read.toFloat() / total.toFloat()).coerceIn(0f, 1f)) }
                        }
                    }
                ).fold(
                    onSuccess = { saved ->
                        _uiState.update {
                            it.copy(
                                isDownloadingApk = false,
                                apkDownloadProgress = null,
                                completedDownload = saved
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isDownloadingApk = false,
                                apkDownloadProgress = null,
                                errorMessage = err.message ?: I18nCatalog.t("下载 APK 失败", "Failed to download APK")
                            )
                        }
                    }
                )
            } else {
                gitHubRepository.downloadReleaseApkToCache(
                    downloadUrl = asset.downloadUrl,
                    fileName = asset.name,
                    onProgress = { read, total ->
                        if (total > 0L) {
                            _uiState.update { it.copy(apkDownloadProgress = (read.toFloat() / total.toFloat()).coerceIn(0f, 1f)) }
                        }
                    }
                ).fold(
                    onSuccess = { file ->
                        _uiState.update { it.copy(isDownloadingApk = false, apkDownloadProgress = null) }
                        onApkReady(file)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isDownloadingApk = false,
                                apkDownloadProgress = null,
                                errorMessage = err.message ?: I18nCatalog.t("下载 APK 失败", "Failed to download APK")
                            )
                        }
                    }
                )
            }
        }
    }

    fun generateAiReleaseNotes(owner: String, repo: String, branch: String, versionName: String) {
        val tagName = "v${versionName.trim().removePrefix("v").removePrefix("V")}"
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingNotes = true, generatedReleaseNotes = "", errorMessage = null) }
            val commits = gitHubRepository.listCommits(owner, repo, branch, page = 1).getOrElse { err ->
                _uiState.update { it.copy(isGeneratingNotes = false, errorMessage = I18nCatalog.t("获取提交记录失败：${err.message}", "Failed to load commits: ${err.message}")) }
                return@launch
            }
            val summary = commits.take(25).joinToString("\n") { c ->
                "- ${c.sha.take(7)} ${c.message.lines().firstOrNull().orEmpty()}"
            }
            if (summary.isBlank()) {
                _uiState.update { it.copy(isGeneratingNotes = false, errorMessage = I18nCatalog.t("暂无可用于生成更新日志的提交记录", "No commits available to generate release notes")) }
                return@launch
            }
            aiAssistantClient.generateReleaseNotes(
                repoName = "$owner/$repo",
                tagName = tagName,
                commitsText = summary,
                onDelta = { chunk ->
                    _uiState.update { s -> s.copy(generatedReleaseNotes = s.generatedReleaseNotes + chunk) }
                }
            ).fold(
                onSuccess = { full ->
                    _uiState.update { s ->
                        s.copy(
                            isGeneratingNotes = false,
                            generatedReleaseNotes = s.generatedReleaseNotes.ifBlank { full }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isGeneratingNotes = false, errorMessage = err.message ?: I18nCatalog.t("AI 生成更新日志失败")) }
                }
            )
        }
    }

    fun cancelAndReset() {
        wizardJob?.cancel()
        _uiState.value = ReleaseWizardUiState()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseWizardSheet(
    owner: String,
    repoName: String,
    branch: String,
    onReleaseDone: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: ReleaseWizardViewModel = hiltViewModel()
) {
    val _i18n = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(owner, repoName, branch) {
        viewModel.detectProjectVersion(owner, repoName, branch)
    }

    var versionName by remember(state.detected) {
        mutableStateOf(state.detected?.suggestedVersionName ?: "1.0.0")
    }
    var versionCodeText by remember(state.detected) {
        mutableStateOf(state.detected?.suggestedVersionCode?.toString().orEmpty())
    }
    var createTagEnabled by remember { mutableStateOf(true) }
    var bumpVersionFile by remember(state.detected) { mutableStateOf(state.detected != null) }
    var trackActions by remember { mutableStateOf(true) }
    var isPrerelease by remember { mutableStateOf(false) }

    AppModalBottomSheet(onDismissRequest = {
        viewModel.cancelAndReset()
        onDismiss()
    }) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(LocalStrings.current["wizard.title"], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("$owner/$repoName · $branch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.cancelAndReset()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = LocalStrings.current["common.close"])
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isDetecting) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val det = state.detected
                            if (det != null) {
                                Text("${LocalStrings.current["wizard.detected_file"]}: ${det.filePath}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${LocalStrings.current["wizard.current_version"]}: ${det.currentVersionName}" + (det.currentVersionCode?.let { " (versionCode $it)" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(LocalStrings.current["wizard.no_version_file"], style = MaterialTheme.typography.titleSmall)
                                Text(LocalStrings.current["wizard.no_version_file_sub"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        label = { Text("${LocalStrings.current["wizard.target_version"]} (v${versionName.trim().removePrefix("v")})") },
                        singleLine = true,
                        enabled = !state.isRunning,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.detected?.currentVersionCode != null) {
                        OutlinedTextField(
                            value = versionCodeText,
                            onValueChange = { s -> versionCodeText = s.filter { it.isDigit() } },
                            label = { Text("Android versionCode") },
                            singleLine = true,
                            enabled = !state.isRunning && bumpVersionFile,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WizardCheckboxRow(
                            checked = createTagEnabled,
                            onCheckedChange = { createTagEnabled = it },
                            enabled = !state.isRunning,
                            label = "${LocalStrings.current["wizard.auto_tag"]} (v${versionName.trim().removePrefix("v").removePrefix("V")})"
                        )
                        if (state.detected != null) {
                            WizardCheckboxRow(
                                checked = bumpVersionFile,
                                onCheckedChange = { bumpVersionFile = it },
                                enabled = !state.isRunning,
                                label = _i18n.t("自动修改并提交 ${state.detected!!.filePath}", "Auto-bump & commit ${state.detected!!.filePath}")
                            )
                        }
                        WizardCheckboxRow(
                            checked = trackActions,
                            onCheckedChange = { trackActions = it },
                            enabled = !state.isRunning && createTagEnabled,
                            label = LocalStrings.current["wizard.track_actions"]
                        )
                        WizardCheckboxRow(
                            checked = isPrerelease,
                            onCheckedChange = { isPrerelease = it },
                            enabled = !state.isRunning && createTagEnabled,
                            label = LocalStrings.current["wizard.prerelease"]
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.generateAiReleaseNotes(owner, repoName, branch, versionName) },
                        enabled = !state.isGeneratingNotes && versionName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isGeneratingNotes) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalStrings.current["wizard.ai_generating"])
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalStrings.current["wizard.ai_notes"])
                        }
                    }

                    if (state.generatedReleaseNotes.isNotBlank()) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(LocalStrings.current["wizard.ai_result_title"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    TextButton(
                                        onClick = { clipboard.setText(AnnotatedString(state.generatedReleaseNotes)) }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(LocalStrings.current["common.copy"], style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = state.generatedReleaseNotes,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.startReleasePipeline(
                                owner = owner,
                                repo = repoName,
                                branch = branch,
                                versionName = versionName,
                                versionCode = versionCodeText.toIntOrNull(),
                                shouldBumpFile = bumpVersionFile,
                                createTag = createTagEnabled,
                                trackActionsAndApk = trackActions,
                                isPrerelease = isPrerelease
                            )
                        },
                        enabled = !state.isRunning && versionName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(state.currentStage.ifBlank { LocalStrings.current["wizard.running"] })
                        } else {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalStrings.current["wizard.start"])
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    if (state.logs.isNotEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(LocalStrings.current["wizard.logs_title"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                state.logs.forEach { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                        }
                    }

                    state.readyApkAsset?.let { asset ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(_i18n.t("正式包已就绪：${asset.name}", "APK Ready: ${asset.name}"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                                if (state.isDownloadingApk) {
                                    state.apkDownloadProgress?.let { p ->
                                        LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                                    } ?: LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                                state.completedDownload?.let { savedFile ->
                                    DownloadCompletedCard(
                                        file = savedFile,
                                        onOpen = {
                                            val err = DownloadedFileOpener.openFile(context, savedFile)
                                            if (err != null) viewModel.reportError(err)
                                        },
                                        onDismiss = viewModel::dismissCompletedDownload
                                    )
                                }
                                Button(
                                    onClick = {
                                        viewModel.downloadAndInstallApk(
                                            asset = asset,
                                            onApkReady = { apkFile ->
                                                viewModel.setCompletedDownload(ApkInstallerHelper.buildSavedApkFile(context, apkFile))
                                                val err = ApkInstallerHelper.installApk(context, apkFile)
                                                if (err != null) viewModel.reportError(err)
                                            },
                                            onOpenInBrowser = { url ->
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            }
                                        )
                                    },
                                    enabled = !state.isDownloadingApk,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (state.isDownloadingApk) _i18n.t("正在下载 APK…") else _i18n.t("一键下载并安装 APK"))
                                }
                            }
                        }
                    }

                    if (state.finished) {
                        LaunchedEffect(state.finished) { onReleaseDone() }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
