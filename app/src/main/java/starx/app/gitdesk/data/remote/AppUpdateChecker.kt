package starx.app.gitdesk.data.remote

import starx.app.gitdesk.BuildConfig
import starx.app.gitdesk.data.local.DownloadProxyHelper
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.repository.GitHubRepository
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val hasUpdate: Boolean
)

@Singleton
class AppUpdateChecker @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val uiPreferencesStorage: UiPreferencesStorage
) {
    suspend fun checkForUpdate(): Result<AppUpdateInfo> {
        return gitHubRepository.listReleases(REPO_OWNER, REPO_NAME).map { releases ->
            val current = BuildConfig.VERSION_NAME
            val latest = releases.firstOrNull { !it.isPrerelease } ?: releases.firstOrNull()
            if (latest == null) {
                return@map AppUpdateInfo(
                    currentVersion = current,
                    latestVersion = current,
                    releaseTitle = "GitDesk v$current",
                    releaseNotes = "",
                    downloadUrl = RELEASES_URL,
                    releasePageUrl = RELEASES_URL,
                    hasUpdate = false
                )
            }
            val latestVer = latest.tagName.trim().removePrefix("v").removePrefix("V")
            val apkAssetUrl = latest.assets
                .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?.downloadUrl
                ?.takeIf { it.isNotBlank() }
            val pageUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/${latest.tagName}"
            val cfg = uiPreferencesStorage.getConfigSync()
            val effectiveDownloadUrl = if (apkAssetUrl != null) {
                DownloadProxyHelper.applyProxyIfEnabled(apkAssetUrl, cfg)
            } else {
                pageUrl
            }
            AppUpdateInfo(
                currentVersion = current,
                latestVersion = latestVer,
                releaseTitle = latest.name.ifBlank { "GitDesk ${latest.tagName}" },
                releaseNotes = latest.body.ifBlank { "包含功能增强与体验优化。" },
                downloadUrl = effectiveDownloadUrl,
                releasePageUrl = pageUrl,
                hasUpdate = compareSemVer(latestVer, current) > 0
            )
        }
    }

    private fun compareSemVer(remote: String, local: String): Int {
        val rParts = remote.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val lParts = local.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    companion object {
        const val REPO_OWNER = "FirmPluvia"
        const val REPO_NAME = "GitDesk"
        const val REPO_URL = "https://github.com/FirmPluvia/GitDesk"
        const val RELEASES_URL = "https://github.com/FirmPluvia/GitDesk/releases"
    }
}
